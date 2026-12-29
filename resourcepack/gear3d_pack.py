"""Puts the 3D things players wear (gear3d.py) into the pack, and tells the plugin where their parts belong.

What the game can do with a model decides how a thing is worn:

    head     the item in the head slot is the model itself; it turns with the head
    body     an item display that rides the player, and one for the pauldron of either arm. The wearer has copies without
             the sides that look at their eyes: _own, and _own_low while they sneak. A pauldron has both once more for an arm
             that moves (_ruch): it comes nearer to the eyes, so less is left of it. A long skirt is a display of its own,
             which gathers up over legs that walk (_fartuch)
    arm, leg the game swings them and tells nobody when. What an arm wears hangs on the thing in its hand, so that everybody
             else sees it go along (dressed_hands.py); on a hand that holds something else, and for the wearer, the server
             moves it as well as it can guess. On the legs a model stays only while the player stands: on the run they show
             the painted layer alone, which is a picture of the same model from its four sides
    cape     three displays, one under the other, each hanging on the last one; a high collar is one more, so that it does
             not tip into the head when the cape flies (_kolnierz)
    pack     a pack on the back, and an animal's head, a tail or wings that move on it (PackFriend.java); the wearer has a
             copy (_own) of every part for when they look down
    ornament one display that floats over the head
    pet      a body, and legs, wings, a head or a tail that ride on it and move (PetMotion.java)

    cd resourcepack && python3 -c "import generator, gear3d_pack; gear3d_pack.build(generator)"
"""

import functools
import itertools
import math
import os
import sys

import numpy as np
from PIL import Image

import cores
import gear3d
import gear3d_kit as tools
import render3d
from fewer import fewer
from gear3d_kit import brightness, rounded

HD = 8  # texture pixels of an armour layer for one pixel of the skin
FOLDER = "item/kosmetyki/"
HERE = os.path.dirname(os.path.abspath(__file__))
PARTS = os.path.join(HERE, "..", "kosmetyki", "src", "main", "resources", "czesci3d.txt")

# What the armour layer of a limb shows of the drawing: the game wraps the layer one pixel of the skin around the limb.
# The drawings end a little short of the inner side, where the body or the other leg is, so the picture does too.
LIMBS = {"arm": ((-1.6, -11, -3.2), (4.2, 3, 3.2), 40), "leg": ((-2.05, -1, -3.2), (3.25, 13, 3.2), 0)}


# ---- the painted layers ----------------------------------------------------------------------------------


def seen(faces, low, high, side, size):
    """The model as seen straight from one side of a box, a picture of size (w, h). Sides that slant are painted as much
    darker or lighter as they would be in the game."""
    yaw, pitch, axis, normal = {
        "front": (180, 0, (0, 1), (0, 0, -1)), "back": (0, 0, (0, 1), (0, 0, 1)), "outer": (270, 0, (2, 1), (1, 0, 0)),
        "inner": (90, 0, (2, 1), (-1, 0, 0)), "bottom": (0, -90, (0, 2), (0, -1, 0))}[side]
    low, high = np.array(low, float), np.array(high, float)
    m = render3d.rotation("x", pitch) @ render3d.rotation("y", yaw)
    middle = m @ ((low + high) / 2)
    w, h = (high - low)[list(axis)]
    span = max(w, h) / 2
    big = 32 * int(round(span * 2))
    fit = np.array((middle[0] - span, middle[1] - span, 0)), np.array((middle[0] + span, middle[1] + span, 0))
    straight = brightness(np.array(normal, float))

    def shade(n):
        return min(1.12, brightness(n) / straight) if side != "bottom" else 1.0

    picture = render3d.render(faces, big, yaw, pitch, 0.0, 1, fit, shade)[0]
    x, y = big * (0.5 - w / span / 4), big * (0.5 - h / span / 4)
    picture = picture.crop((round(x), round(y), round(big - x), round(big - y)))
    # Colours are averaged only over the pixels that show something, or the edges would turn dark.
    p = np.asarray(picture).astype(float)
    p[..., :3] *= p[..., 3:] / 255
    small = np.asarray(Image.fromarray(np.clip(p, 0, 255).astype(np.uint8)).resize(size, Image.BOX)).astype(float)
    alpha = small[..., 3:] / 255
    rgb = np.where(alpha > 0.02, small[..., :3] / np.maximum(alpha, 0.02), 0)
    return np.concatenate([np.clip(rgb, 0, 255), np.where(alpha > 0.5, 255, 0)], 2).astype(np.uint8)


def limb_layer(faces, limb):
    """The 512x256 armour picture of a glove or a boot: the same thing on the arm or the leg that the model shows."""
    low, high, left = LIMBS[limb]
    out = np.zeros((32 * HD, 64 * HD, 4), np.uint8)
    for i, side in enumerate(("outer", "front", "inner", "back")):
        picture = seen(faces, low, high, side, (4 * HD, 12 * HD))
        for x in range(4 * HD):  # no holes under the upper edge: what is missing continues what is over it
            column = picture[:, x]
            rows = np.flatnonzero(column[:, 3])
            if len(rows):
                for y in range(rows[0], 12 * HD):
                    if not column[y, 3]:
                        column[y] = column[y - 1]
        out[20 * HD :, (left + 4 * i) * HD : (left + 4 * i + 4) * HD] = picture
    out[16 * HD : 20 * HD, (left + 8) * HD : (left + 12) * HD] = seen(faces, low, high, "bottom", (4 * HD, 4 * HD))
    return Image.fromarray(out)


class Coat:
    """One 64x32 armour picture painted with the materials of the models: what is worn under the plates. Measures are
    pixels of the skin from the upper left corner of a side; a limb is 12 high."""

    PLACES = {"leg": (0, 4), "chest": (16, 8), "arm": (40, 4)}
    SIDES = {"outer": 0, "front": 1, "inner": 2, "back": 3}

    def __init__(self, seed):
        self.im, self.rnd = np.zeros((32 * HD, 64 * HD, 4), np.uint8), __import__("random").Random(seed)

    def put(self, limb, sides, x, y, w, h, mat, rim=None, edge=1.0, tone=0.0):
        left, wide = self.PLACES[limb]
        for side in sides.split():
            i = self.SIDES[side]
            at = left + (0, 4, 4 + wide, 8 + wide)[i] + x
            a, b = round(w * tools.T), round(h * tools.T)
            picture = tools.dress(mat, a, b, "n", self.rnd, edge, tone)
            if rim:
                picture = tools.border(picture, rim, "n", self.rnd)
            picture = np.repeat(np.repeat(np.clip(picture, 0, 255), HD // tools.T, 0), HD // tools.T, 1)
            y0, x0 = round((20 + y) * HD), round(at * HD)
            self.im[y0 : y0 + picture.shape[0], x0 : x0 + picture.shape[1], :3] = picture
            self.im[y0 : y0 + picture.shape[0], x0 : x0 + picture.shape[1], 3] = 255
        return self

    def all(self, limb, y, h, mat, **more):
        for side in ("outer", "front", "inner", "back"):
            wide = self.PLACES[limb][1] if side in ("front", "back") else 4
            self.put(limb, side, 0, y, wide, h, mat, **more)
        return self

    def clear(self, limb, sides, x, y, w, h):
        """Takes the paint off again, where a plate of the model lies closer to the body than the layer."""
        left, wide = self.PLACES[limb]
        for side in sides.split():
            at = left + (0, 4, 4 + wide, 8 + wide)[self.SIDES[side]] + x
            self.im[round((20 + y) * HD) : round((20 + y + h) * HD), round(at * HD) : round((at + w) * HD)] = 0
        return self

    def sleeve(self, mat, end, hem=None, drop=(3.0, 1.8, 0.9, 0.3), trim="gold", **more):
        """A sleeve down to `end`, cut out under the shoulder plates: drop is how far down from the shoulder it starts at the
        outer side and in the columns of the front from there inwards."""
        self.all("arm", 0, end, mat, **more)
        if hem:
            self.all("arm", end - 1.5, 1.5, hem, rim=(trim, "ud", 1))
        self.clear("arm", "outer", 0, 0, 4, drop[0] + 1)
        for i, d in enumerate(drop):  # the front begins at the outer side, the back ends there
            self.clear("arm", "front", i, 0, 1, d).clear("arm", "back", 3 - i, 0, 1, d)
        return self

    def ends(self, limb, mat):
        """The upper and the lower end of a limb."""
        left, wide = self.PLACES[limb]
        for k in (0, 1):
            picture = np.repeat(np.repeat(tools.dress(mat, wide * tools.T, 4 * tools.T, "u", self.rnd), HD // tools.T, 0), HD // tools.T, 1)
            x = (left + 4 + k * wide) * HD
            self.im[16 * HD : 20 * HD, x : x + wide * HD, :3] = np.clip(picture, 0, 255)
            self.im[16 * HD : 20 * HD, x : x + wide * HD, 3] = 255
        return self

    def picture(self):
        return Image.fromarray(self.im)


# ---- models ----------------------------------------------------------------------------------------------


# How high the wearer's eyes and the joints of their arms are in pixels, and how far back the arms hang: when they stand and
# when they sneak.
UPRIGHT = (27.65, 22.0, 0.0), (21.68, 16.67, 0.4)


def _eyes(place):
    """Where the wearer's eyes are for a part of theirs: when they stand and when they sneak (the trunk leans half a radian
    then and the arms swing back a little). An arm is also raised a little with something in the hand."""
    if place == "body":
        return [[np.array((0, 27.65, 0))], [np.array((0, 26.64, 1.44))]]
    out = []
    for eye, joint, back in UPRIGHT:
        turns = [render3d.rotation("z", math.degrees(0.05)) @ render3d.rotation("x", math.degrees(raised - back)) for raised in (0.0, math.pi / 10)]
        out.append([m.T @ np.array((-5.0, eye - joint, 0)) for m in turns])
    return out


# The parts of an armour: its trunk, the pauldrons that go with the arms, and a skirt that some have. What each hangs on and
# where the zero of that is.
SHELL = (("", "body", np.zeros(3)), ("bark_p", "shoulder_p", np.array((5.0, 22, 0))), ("bark_l", "shoulder_l", np.array((-5.0, 22, 0))),
         ("fartuch", "skirt", np.zeros(3)))

# How high the belt is that a skirt hangs from, and how much of its length is left while the legs move (GearPose.java).
BELT, GATHERED = 12.3, 0.5


# The zero of the drawing of a pack (gear3d_packs.py) on the figure: the back, as high as the shoulders.
BACK = np.array((0.0, 24.0, 2.0))

# How far the parts of a pack move, in radians around x, y and z and in pixels up and down (PackFriend.java stays within this;
# the head also stays upright when its player leans in a sneak).
MOVES = {"pack": (0.0, 0.0, 0.0, ()), "friend": (0.8, 0.62, 0.24, (0.6, -2.5)), "wag": (0.36, 0.17, 0.18, ()), "flutter": (0.0, 0.21, 0.51, ())}


def _eyes_before(hold, joint):
    """Where the wearer's eyes are for a part of their backpack, wherever it is turned: standing and sneaking, with armour
    under the pack and without."""
    x, y, z, moved = MOVES[hold.split("_")[0]]
    out, aside = [], 1.0 if hold == "friend" else 0.0  # an animal keeps its head a little further back in a sneak
    for eye in ((0, 27.65, 0), (0, 26.64, 1.44 - aside), (0, 27.65, -0.85), (0, 26.64, 0.59 - aside)):
        for a, b, c, up in itertools.product((-x, 0, x), (-y, 0, y), (-z, 0, z), (0, *moved)):
            m = render3d.rotation("y", math.degrees(b)) @ render3d.rotation("x", math.degrees(a)) @ render3d.rotation("z", math.degrees(c))
            out.append(m.T @ (np.array(eye) - BACK - (0, up, 0) - joint) + joint)
    return np.unique(np.round(out, 4), axis=0)


# How far the picture of somebody who walks swings away from their eyes: to both sides and up.
SWING = [np.array(way) for way in ((0, 0, 0), (0.9, 0, 0), (-0.9, 0, 0), (0, 1.7, 0))]


def _turn(axis, angle):
    return render3d.rotation(axis, math.degrees(angle))


# Where the head of somebody who wears a pauldron may look, in degrees: how far it turns from the body, as when they walk
# sideways, and how far up and down. And how wide they see, up and down and to the sides.
TURNS, LOOKS = range(-50, 51, 10), range(-60, 91, 10)
WIDE = (math.tan(math.radians(40)), math.tan(math.radians(40)) * 16 / 9)

# How far the view of somebody who walks swings away from their eyes: to the right and up, as they look, in pixels.
BOBS = ((0, 0), (0, 1.7), (0.9, 0), (-0.9, 0), (0.64, 1.2), (-0.64, 1.2))


def _arm_poses(pitch):
    """How the right arm of somebody may be held who looks down by this much, and how far their trunk is turned
    (Posture.java): at rest, in all of a stride, with nothing in the hand and with something, and in a swing of either arm.
    Not the poses of somebody who aims: the wearer's own pauldrons rest then (Motion.java)."""
    strides = [-math.cos(i * math.pi / 6) for i in range(12)]
    out = [(0, x, 0, 0.05) for x in (0, *strides, *(x / 2 - math.pi / 10 for x in strides))]
    for over in (i / 12 for i in range(1, 12)):
        twist, up = math.sin(math.sqrt(over) * 2 * math.pi) * 0.2, math.sin(over * math.pi)
        down = math.sin((1 - (1 - over) ** 4) * math.pi) * 1.2 - up * (pitch - 0.7) * 0.75
        out += [(twist, -down, twist * 3, 0.05 - up * 0.4), (-twist, 0, -twist, 0.05)]
    return out


def swept(piece, sneaking, pick):
    """For every face of a right pauldron, whether the wearer would ever see it from its front; it looks only at those
    whose numbers are in pick."""
    eye, joint, back = UPRIGHT[sneaking]
    eye, joint = np.array((0, eye, 0)), np.array((5, joint, 0))
    spots, normals = [], []
    for face in (piece.faces[i] for i in pick):
        box, (n, u, v) = piece.boxes[face.box], (np.array(k, float) for k in tools.SIDES[face.side])
        middle, across, over = box.at + box.m @ (n * (np.abs(n) @ box.half)), box.m @ (u * (np.abs(u) @ box.half)), box.m @ (v * (np.abs(v) @ box.half))
        spots.append([middle + across * a + over * b for a in (-1, -0.5, 0, 0.5, 1) for b in (-1, -0.5, 0, 0.5, 1)])
        normals.append(box.m @ n)
    spots, normals = np.array(spots) - (5, 22, 0), np.array(normals)
    seen, done = np.zeros(len(pick), bool), {}
    for down in map(math.radians, LOOKS):
        for pose in _arm_poses(down):
            if pose not in done:
                twist, x, y, z = pose
                arm = _turn("z", z) @ _turn("y", -y) @ _turn("x", -x - back)
                way, front, done[pose] = spots @ arm.T + _turn("y", -twist) @ joint - eye, normals @ arm.T, []
                # What the eyes may see of it from its front, for every way the head may be turned: right, up and back of them.
                for turn in (_turn("y", -math.radians(yaw)) for yaw in TURNS):
                    for bob in BOBS:
                        from_eyes = way - turn @ (*bob, 0)
                        faces, spot = np.nonzero(np.einsum("fk,fsk->fs", front, from_eyes) < 0)
                        done[pose].append((faces, from_eyes[faces, spot] @ turn))
            for faces, at in done[pose]:
                at = at @ _turn("x", -down)
                ahead = -at[:, 2]
                seen[faces[(ahead > 0.8) & (np.abs(at[:, 1]) < ahead * WIDE[0]) & (np.abs(at[:, 0]) < ahead * WIDE[1])]] = True
    out = np.zeros(len(piece.faces), bool)
    out[pick] = seen
    return out


def for_wearer(piece, *eyes, never=None):
    """What the wearer may have around them: no side that looks at one of these eyes, so nothing covers their view, and for
    everybody else, themselves in the third person included, hardly anything is missing. A feather that stands edgewise to
    the eyes keeps both its sides, but no thickness; one that loses a broad side loses its thin edge too, or lines would be
    left of it. never: for every face, whether it must go in any case. Returns the faces and the boxes without thickness, as Baked.model takes them."""
    seen, walking = [], []
    for middle, normal in map(piece.place, piece.faces):
        seen.append(max(normal @ (eye - middle) for eye in eyes))
        walking.append(seen[-1] + max(normal @ way for way in SWING))
    if never is not None:
        seen, walking = np.where(never, 99, seen), np.where(never, 99, walking)
    lost, flat = set(), set()
    for face, near in zip(piece.faces, seen):
        box = piece.boxes[face.box]
        if box.card and box.ghost and near > 0:
            (flat if near < 0.3 else lost).add(box.card)
    kept = []
    for face, near, nearest in zip(piece.faces, seen, walking):
        box = piece.boxes[face.box]
        if near < 0.3 if box.card and box.ghost else nearest <= 0 and box.card not in lost:
            kept.append(face)
    return kept, {f.box for f in kept if piece.boxes[f.box].card in flat - lost}


def shoulders_for_wearer(piece, sneaking, left):
    """The same for a pauldron, which goes with an arm: what is left of it while the arm hangs still, and while it moves,
    when more of its sides would come into view."""
    joint = SHELL[2 if left else 1][2]
    eyes = [eye * ((-1, 1, 1) if left else (1, 1, 1)) + joint for eye in _eyes("arm")[sneaking]]
    still = for_wearer(piece, *eyes)
    rest = {id(face) for face in still[0]}
    pick = [i for i, face in enumerate(piece.faces) if id(face) in rest]
    return still, for_wearer(piece, *eyes, never=swept(mirrored(piece) if left else piece, sneaking, pick))


# From where a thing is shown in the shop and in menus: its best side.
VIEWS = {"head": (145, 22), "body": (155, 14), "arm": (145, 18), "leg": (145, 18), "cape": (332, 10), "pack": (335, 14),
         "ornament": (150, 16), "pet": (145, 20)}

# How far apart the two of a pair lie there, in pixels from the middle.
APART = {"arm": 5.2, "leg": 3.4}


def faces_of(piece, name, frame=0, left=False, at=(0, 0, 0)):
    """The faces of a baked drawing in its own pixels, ready for render3d."""
    import gear3d_view

    spot = np.array(at, float)
    gear3d_view.PLACES["none"] = (0, 0, 0)
    out = gear3d_view.worn(piece, "none", name, left, frame)
    return [([c + spot for c in corners], *rest) for corners, *rest in out]


def pictures(kit, piece, name):
    """Saves the sheets of a baked drawing; returns the names of the still one and of the live one."""
    folder, refs = ("textures", "item", "kosmetyki"), [None, None]
    if piece.still:
        kit.save(fewer(piece.still), *folder, name + "_3d.png")
        refs[0] = f"mchosting:{FOLDER}{name}_3d"
    if piece.live:
        side = piece.live[0].width
        strip = Image.new("RGBA", (side, side * len(piece.live)))
        for i, frame in enumerate(piece.live):
            strip.paste(frame, (0, i * side))
        kit.save(fewer(strip), *folder, name + "_3d_live.png")
        kit.write_json({"animation": {"frametime": 3}}, *folder, name + "_3d_live.png.mcmeta")
        refs[1] = f"mchosting:{FOLDER}{name}_3d_live"
    return refs


def item(kit, name, model, picture=None):
    """An item of the pack: the model, and in menus a flat picture of it."""
    ref = {"type": "minecraft:model", "model": f"mchosting:{FOLDER}{name}"}
    kit.write_json(model, "models", "item", "kosmetyki", name + ".json", compact=True)
    if picture is not None:
        kit.save(fewer(picture), "textures", "item", "kosmetyki", name + "_ikona.png")
        flat = {"gui_light": "front", "textures": {"a": f"mchosting:{FOLDER}{name}_ikona", "particle": "#a"},
                "elements": [{"from": [0, 0, 8], "to": [16, 16, 8], "faces": {"south": {"uv": [0, 0, 16, 16], "texture": "#a"}}}]}
        kit.write_json(flat, "models", "item", "kosmetyki", name + "_ikona.json", compact=True)
        ref = {"type": "minecraft:select", "property": "minecraft:display_context",
               "cases": [{"when": "gui", "model": {"type": "minecraft:model", "model": f"mchosting:{FOLDER}{name}_ikona"}}], "fallback": ref}
    kit.write_json({"model": ref}, "items", "kosmetyki", name + ".json")


def portrait(name, size, margin=0.02, oversample=2):
    """A product as the shop shows it, and the parts of the picture that give light: a glove or a boot as a pair."""
    place, piece = gear3d.PIECES[name][1], gear3d.baked(name)
    if place == "pack":  # without the straps, which would hang in the air
        piece = hidden_parts(piece, lambda b: b.at[2] > -1)
    if place in APART:
        faces = faces_of(piece, name, at=(APART[place], 0, 0)) + faces_of(piece, name, left=True, at=(-APART[place], 0, 0))
    else:
        faces = faces_of(piece, name)
    return render3d.render(faces, size, *VIEWS[place], margin, oversample, lamp=(0.62, 0.46))


def icon(name, size=64):
    picture = np.array(portrait(name, size, oversample=4)[0])
    picture[..., 3] = np.where(picture[..., 3] > 110, 255, 0)
    picture[picture[..., 3] == 0] = 0
    return Image.fromarray(picture)


def hidden_parts(piece, keep):
    """A copy of a baked drawing with some of its boxes only (they keep their pictures and their shade)."""
    import copy

    out = copy.copy(piece)
    out.faces = [f for f in piece.faces if keep(piece.boxes[f.box])]
    used = {f.box for f in out.faces}
    out.extent = lambda: _extent([b for i, b in enumerate(piece.boxes) if i in used])
    return out


def mirrored(piece):
    """The same faces on the other side, only for looking where they are."""
    import copy

    out = copy.copy(piece)
    out.boxes = [box.mirrored() if i in {f.box for f in piece.faces} else box for i, box in enumerate(piece.boxes)]
    out.faces = []
    for face in piece.faces:
        other = copy.copy(face)
        other.side = {"east": "west", "west": "east"}.get(face.side, face.side)
        out.faces.append(other)
    return out


def _extent(boxes):
    low, high = np.full(3, 1e9), np.full(3, -1e9)
    for b in boxes:
        low, high = np.minimum(low, b.at - b.half), np.maximum(high, b.at + b.half)
    return low, high


def in_hand(model, middle, size, left):
    """Hangs a model on the arm of a player who holds it: middle is its place in pixels of the skin from the shoulder joint.
    Such a model goes exactly where the arm goes (dressed_hands.py)."""
    from legendy_armor import on_arm

    model["display"] = {"thirdperson_%shand" % ("left" if left else "right"): on_arm(np.array(middle, float), size, left)}
    return model


def line(name, part, hold, middle, size, own=False, joint=None):
    """One line for the plugin: which model hangs where, in pixels of the skin, and how big its display is."""
    words = [name, part, hold, *("%.3f" % (v + 0.0) for v in middle), "%.5f" % (0.9375 / size)]
    if joint is not None:
        words += ["%.3f" % (v + 0.0) for v in joint]
    return " ".join(words + ["own"] * own)


def left_model(piece, still, live, at, wanted=None, flat=()):
    """The mirror image of a drawing."""
    model = piece.model(still, live, at, wanted, flat)
    for e in model["elements"]:
        e["from"][0], e["to"][0] = rounded((16 - e["to"][0], 16 - e["from"][0]))
        if "rotation" in e:
            r = e["rotation"]
            r["origin"][0] = rounded((16 - r["origin"][0],))[0]
            r["y"], r["z"] = -r["y"] + 0.0, -r["z"] + 0.0
        faces = {}
        for side, face in e["faces"].items():
            u0, v0, u1, v1 = face["uv"]
            face["uv"] = [u1, v0, u0, v1]
            faces[{"east": "west", "west": "east"}.get(side, side)] = face
        e["faces"] = faces
    return model


def build_one(kit, name):
    """Writes everything of one product; returns its lines for the plugin."""
    draw, place = gear3d.PIECES[name]
    lines = []
    piece = gear3d.baked(name)
    assert max(b.light for b in piece.boxes) <= 15, f"{name} shines brighter than the game can"
    refs = pictures(kit, piece, name)
    at = piece.fit()
    if place == "head":
        model = piece.model(*refs, at)
        model["display"] = {"head": {"translation": rounded(1.6 * (at[0] - (0, 4, 0))), "scale": rounded([1.6 / at[1]] * 3, 4)}}
        item(kit, name, model, icon(name))
    elif place == "body":
        item(kit, name, piece.model(*refs, at), icon(name))
        for part, hold, joint in SHELL:
            if part not in {b.part for b in piece.boxes}:
                continue
            some, arm = hidden_parts(piece, lambda b, part=part: b.part == part), part.startswith("bark")
            at, model = some.fit(), f"{name}_{part or 'tulow'}"
            shown = some.model(*refs, at)
            item(kit, model, in_hand(shown, at[0] - joint, at[1], part == "bark_l") if arm else shown)
            for low, suffix in enumerate(("_own", "_own_low")):
                eyes = _eyes("body")[low]
                if part == "fartuch":  # gathered up it is seen like the long one from further up
                    eyes = eyes + [eye * (1, 1 / GATHERED, 1) + (0, BELT - BELT / GATHERED, 0) for eye in eyes]
                own = shoulders_for_wearer(some, low, part == "bark_l") if arm else (for_wearer(some, *eyes),)
                for faces, moving in zip(own, ("", "_ruch")):
                    item(kit, model + suffix + moving, some.model(*refs, at, *faces))
            lines.append(line(name, model, hold, at[0] - joint, at[1], own=True))
        top, low = gear3d.COATS[name](Coat)
        kit.save(fewer(top.picture()), "textures", "entity", "equipment", "humanoid", "kosmetyki", name + ".png")
        kit.save(fewer(low.picture()), "textures", "entity", "equipment", "humanoid_leggings", "kosmetyki", name + ".png")
        texture = [{"texture": "mchosting:kosmetyki/" + name}]
        kit.write_json({"layers": {"humanoid": texture, "humanoid_leggings": texture}}, "equipment", "kosmetyki", name + ".json")
    elif place in ("arm", "leg"):
        item(kit, name, pair_model(piece, refs, APART[place]), icon(name))
        own = for_wearer(piece, *sum(_eyes(place), [])) if place == "arm" else None
        for side, make, s in (("p", piece.model, 1), ("l", lambda *a: left_model(piece, *a), -1)):
            item(kit, f"{name}_{side}", in_hand(make(*refs, at), at[0] * (s, 1, 1), at[1], s < 0))
            if own:
                item(kit, f"{name}_{side}_own", make(*refs, at, *own))
            lines.append(line(name, f"{name}_{side}", f"{place}_{side}", at[0] * (s, 1, 1), at[1], own=bool(own)))
        kit.save(fewer(limb_layer(faces_of(piece, name), place)), "textures", "entity", "equipment", "humanoid", "kosmetyki", name + ".png")
        kit.write_json({"layers": {"humanoid": [{"texture": "mchosting:kosmetyki/" + name}]}}, "equipment", "kosmetyki", name + ".json")
    elif place == "cape":
        joints = [np.array(j, float) for j in gear3d.JOINTS[name]]
        whole = piece.model(*refs, at)
        # For players whom nothing can ride the cape hangs in one piece, its hem half a block over the middle of the display
        # (Wearers.CAPE_HALF_HEIGHT).
        whole["display"] = {"fixed": fixed((0, 8, 0) + (at[0] - joints[0]) * 0.9375, at[1])}
        item(kit, name, whole, icon(name))
        # What is painted on the cloth is cut where the boards join. A thing on it that must not be cut names its board.
        edges = [1e9, *(j[1] for j in joints[1:]), -1e9]
        for i, joint in enumerate(joints):
            board = hidden_parts(piece, lambda b, i=i: b.part == str(i + 1) if b.part else edges[i + 1] < b.at[1] <= edges[i])
            at = board.fit()
            item(kit, f"{name}_{i + 1}", board.model(*refs, at))
            lines.append(line(name, f"{name}_{i + 1}", "cape", at[0] - joint, at[1], joint=joint))
        if any(b.part == "kolnierz" for b in piece.boxes):
            collar = hidden_parts(piece, lambda b: b.part == "kolnierz")
            at = collar.fit()
            item(kit, f"{name}_kolnierz", collar.model(*refs, at))
            lines.append(line(name, f"{name}_kolnierz", "collar", at[0] - joints[0], at[1], joint=joints[0]))
    elif place == "pack":
        whole = piece.model(*refs, at)
        # In one piece it hangs like a cape does, a little further from the back (Wearers.CAPE_TOP, CAPE_BEHIND, PACK_BEHIND).
        whole["display"] = {"fixed": fixed((0, 8, 0) + (at[0] - (0, 0.57, 1.5)) * 0.9375, at[1])}
        item(kit, name, whole, icon(name))
        for part, (hold, joint) in parts_of(piece, gear3d.JOINTS[name], "pack").items():
            some, joint = hidden_parts(piece, lambda b, part=part: b.part == part), np.array(joint)
            at, model = some.fit(), f"{name}_{part or 'plecy'}"
            item(kit, model, some.model(*refs, at))
            item(kit, model + "_own", some.model(*refs, at, *for_wearer(some, *_eyes_before(hold, joint))))
            lines.append(line(name, model, hold, at[0] - joint, at[1], own=True, joint=BACK + joint))
    elif place == "ornament":
        model = piece.model(*refs, at)
        model["display"] = {"fixed": fixed(at[0] * 0.9375, at[1])}
        item(kit, name, model, icon(name))
    elif place == "pet":
        big = gear3d.SIZES.get(name, 1.0)
        for part, (hold, joint) in parts_of(piece, gear3d.JOINTS[name], "pet").items():
            some = hidden_parts(piece, lambda b, part=part: b.part == part)
            at, model = some.fit(), f"{name}_{part}" if part else name
            item(kit, model, some.model(*refs, at), None if part else icon(name))
            lines.append(line(name, model, hold, (at[0] - joint) * big, at[1] / big, joint=np.array(joint) * big))
    return lines


def fixed(middle, size):
    """How a display without any transformation of its own shows a model: as big as it is drawn, its middle there."""
    return {"translation": rounded(middle), "scale": rounded([0.9375 / size] * 3, 4)}


def parts_of(piece, joints, trunk):
    """What the parts of a pet or a pack hang on and where, its trunk first. The left ones are the mirror images of the right
    ones."""
    out = {"": (trunk, (0.0, 0.0, 0.0))}
    for part, (hold, (x, y, z)) in joints.items():
        out[part] = hold, (x, y, z)
        if part.endswith("_p"):
            out[part[:-1] + "l"] = hold[:-1] + "l", (-x, y, z)
    used = {b.part for b in piece.boxes}
    assert used == set(out), f"parts without a joint, or joints without a part: {used ^ set(out)}"
    return out


def _build_one(kit, name):
    return build_one(sys.modules[kit], name)


def pair_model(piece, refs, apart):
    """Both gloves or boots beside each other: how the pair lies in the shop."""
    low, high = piece.extent()
    middle = np.array((0, (low[1] + high[1]) / 2, (low[2] + high[2]) / 2))
    size = min(2.0, 23.9 / max(apart + max(-low[0], high[0]) + 0.1, (high[1] - low[1]) / 2, (high[2] - low[2]) / 2))
    right = piece.model(*refs, (middle - (apart, 0, 0), size))
    left = left_model(piece, *refs, (middle - (apart, 0, 0), size))
    right["elements"] += left["elements"]
    return right


def together(kit):
    """One item on the chest shows armour and gloves at once: an equipment file for every pair of them (Pack.layers). The
    gloves lie over the sleeves of the armour."""
    worn = {at: [name for name, (_, place) in gear3d.PIECES.items() if place == at] for at in ("body", "arm")}
    for armour in worn["body"]:
        for glove in worn["arm"]:
            layers = {"humanoid": [{"texture": "mchosting:kosmetyki/" + name} for name in (armour, glove)]}
            kit.write_json({"layers": layers}, "equipment", "kosmetyki", "zestaw", f"{armour}__{glove}.json")


def build(kit, names=None):
    """names: only these products, the lines of the others stay as they are."""
    lines = ["# Generated by resourcepack/gear3d_pack.py: the 3D parts of cosmetics and where they belong (Gear.java).",
             "# cosmetic model hold x y z size [joint x y z] [own]",
             "# x y z: the middle of the model in pixels of the skin (x to the right hand, y up, z to the back) from the zero of its",
             "# hold, or from its joint if it has one; size: of its display; joint: the place it turns around, from the zero of",
             "# the hold; own: the wearer sees <model>_own instead"]
    old = {}
    if names is not None and os.path.exists(PARTS):
        with open(PARTS, encoding="utf-8") as f:
            for text in f.read().splitlines():
                if text and not text.startswith("#"):
                    old.setdefault(text.split()[0], []).append(text)
    todo = [name for name in gear3d.PIECES if names is None or name in names]
    made = dict(zip(todo, cores.each(functools.partial(_build_one, kit.__name__), todo)))
    for name in gear3d.PIECES:
        lines += made[name] if name in made else old.get(name, [])
    os.makedirs(os.path.dirname(PARTS), exist_ok=True)
    with open(PARTS, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    together(kit)
    import own_hand

    own_hand.build(kit)  # its models use the pictures of the gloves
