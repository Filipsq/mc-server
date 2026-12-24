"""Puts the 3D things players wear (gear3d.py) into the pack, and tells the plugin where their parts belong.

What the game can do with a model decides how a thing is worn:

    head     the item in the head slot is the model itself; it turns with the head
    body     an item display that rides the player; the wearer has a copy (_own) without the sides that look at their eyes
    arm, leg the game swings them and tells nobody when, so a model stays on them only while the player stands. On the
             run they show the painted layer alone, which is a picture of the same model from its four sides
    cape     three displays, one under the other, each hanging on the last one
    winged   a flying pet: its body and two wings that beat

    cd resourcepack && python3 -c "import generator, gear3d_pack; gear3d_pack.build(generator)"
"""

import functools
import math
import os
import sys

import numpy as np
from PIL import Image

import cores
import gear3d
import gear3d_kit as tools
import render3d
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


def _eyes(place):
    """Where the wearer's eyes are for a part of theirs: when they stand and when they sneak (the trunk leans half a radian
    then and the arms swing back a little). An arm is also raised a little with something in the hand."""
    if place == "body":
        return [[np.array((0, 27.65, 0))], [np.array((0, 26.64, 1.44))]]
    out = []
    for eye, joint, back in ((27.65, 22.0, 0.0), (21.68, 16.67, 0.4)):
        turns = [render3d.rotation("z", math.degrees(0.05)) @ render3d.rotation("x", math.degrees(raised - back)) for raised in (0.0, math.pi / 10)]
        out.append([m.T @ np.array((-5.0, eye - joint, 0)) for m in turns])
    return out


# How far the picture of somebody who walks swings away from their eyes: to both sides and up.
SWING = [np.array(way) for way in ((0, 0, 0), (0.9, 0, 0), (-0.9, 0, 0), (0, 1.7, 0))]


def for_wearer(piece, *eyes):
    """What the wearer may have around them: no side that looks at one of these eyes, so nothing covers their view, and for
    everybody else, themselves in the third person included, hardly anything is missing. A feather that stands edgewise to
    the eyes keeps both its sides, but no thickness; one that loses a broad side loses its thin edge too, or lines would be
    left of it. Returns the faces and the boxes without thickness, as Baked.model takes them."""
    seen, walking = [], []
    for middle, normal in map(piece.place, piece.faces):
        seen.append(max(normal @ (eye - middle) for eye in eyes))
        walking.append(seen[-1] + max(normal @ way for way in SWING))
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


# From where a thing is shown in the shop and in menus: its best side.
VIEWS = {"head": (145, 22), "body": (155, 14), "arm": (145, 18), "leg": (145, 18), "cape": (205, 10), "winged": (145, 24)}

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
        kit.save(piece.still, *folder, name + "_3d.png")
        refs[0] = f"mchosting:{FOLDER}{name}_3d"
    if piece.live:
        side = piece.live[0].width
        strip = Image.new("RGBA", (side, side * len(piece.live)))
        for i, frame in enumerate(piece.live):
            strip.paste(frame, (0, i * side))
        kit.save(strip, *folder, name + "_3d_live.png")
        kit.write_json({"animation": {"frametime": 3}}, *folder, name + "_3d_live.png.mcmeta")
        refs[1] = f"mchosting:{FOLDER}{name}_3d_live"
    return refs


def item(kit, name, model, picture=None):
    """An item of the pack: the model, and in menus a flat picture of it."""
    ref = {"type": "minecraft:model", "model": f"mchosting:{FOLDER}{name}"}
    kit.write_json(model, "models", "item", "kosmetyki", name + ".json", compact=True)
    if picture is not None:
        kit.save(picture, "textures", "item", "kosmetyki", name + "_ikona.png")
        flat = {"gui_light": "front", "textures": {"a": f"mchosting:{FOLDER}{name}_ikona", "particle": "#a"},
                "elements": [{"from": [0, 0, 8], "to": [16, 16, 8], "faces": {"south": {"uv": [0, 0, 16, 16], "texture": "#a"}}}]}
        kit.write_json(flat, "models", "item", "kosmetyki", name + "_ikona.json", compact=True)
        ref = {"type": "minecraft:select", "property": "minecraft:display_context",
               "cases": [{"when": "gui", "model": {"type": "minecraft:model", "model": f"mchosting:{FOLDER}{name}_ikona"}}], "fallback": ref}
    kit.write_json({"model": ref}, "items", "kosmetyki", name + ".json")


def portrait(name, size, margin=0.02, oversample=2):
    """A product as the shop shows it, and the parts of the picture that give light: a glove or a boot as a pair."""
    place, piece = gear3d.PIECES[name][1], gear3d.baked(name)
    if place in APART:
        faces = faces_of(piece, name, at=(APART[place], 0, 0)) + faces_of(piece, name, left=True, at=(-APART[place], 0, 0))
    else:
        faces = faces_of(piece, name)
    return render3d.render(faces, size, *VIEWS[place], margin, oversample, lamp=(0.62, 0.46))


def icon(name, size=128):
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


def _extent(boxes):
    low, high = np.full(3, 1e9), np.full(3, -1e9)
    for b in boxes:
        low, high = np.minimum(low, b.at - b.half), np.maximum(high, b.at + b.half)
    return low, high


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
    if place == "winged":
        body, wing, joint = gear3d.baked(name + ":body"), gear3d.baked(name + ":wing"), np.array(gear3d.JOINTS[name], float)
        refs, wing_refs = pictures(kit, body, name), pictures(kit, wing, name + "_skrzydlo")
        at = body.fit()
        item(kit, name, body.model(*refs, at), icon(name))
        lines.append(line(name, name, "pet", *at))
        at = wing.fit()
        for side, model in (("p", wing.model(*wing_refs, at)), ("l", left_model(wing, *wing_refs, at))):
            s = 1 if side == "p" else -1
            item(kit, f"{name}_skrzydlo_{side}", model)
            lines.append(line(name, f"{name}_skrzydlo_{side}", "wing_" + side, at[0] * (s, 1, 1), at[1], joint=joint * (s, 1, 1)))
        return lines
    piece = gear3d.baked(name)
    refs = pictures(kit, piece, name)
    at = piece.fit()
    if place == "head":
        model = piece.model(*refs, at)
        model["display"] = {"head": {"translation": rounded(1.6 * (at[0] - (0, 4, 0))), "scale": rounded([1.6 / at[1]] * 3, 4)}}
        item(kit, name, model, icon(name))
    elif place == "body":
        item(kit, name, piece.model(*refs, at), icon(name))
        for suffix, eyes in zip(("_own", "_own_low"), _eyes(place)):
            item(kit, name + suffix, piece.model(*refs, at, *for_wearer(piece, *eyes)))
        lines.append(line(name, name, "body", *at, own=True))
        top, low = gear3d.COATS[name](Coat)
        kit.save(top.picture(), "textures", "entity", "equipment", "humanoid", "kosmetyki", name + ".png")
        kit.save(low.picture(), "textures", "entity", "equipment", "humanoid_leggings", "kosmetyki", name + ".png")
        texture = [{"texture": "mchosting:kosmetyki/" + name}]
        kit.write_json({"layers": {"humanoid": texture, "humanoid_leggings": texture}}, "equipment", "kosmetyki", name + ".json")
    elif place in ("arm", "leg"):
        item(kit, name, pair_model(piece, refs, APART[place]), icon(name))
        own = for_wearer(piece, *sum(_eyes(place), [])) if place == "arm" else None
        for side, make, s in (("p", piece.model, 1), ("l", lambda *a: left_model(piece, *a), -1)):
            item(kit, f"{name}_{side}", make(*refs, at))
            if own:
                item(kit, f"{name}_{side}_own", make(*refs, at, *own))
            lines.append(line(name, f"{name}_{side}", f"{place}_{side}", at[0] * (s, 1, 1), at[1], own=bool(own)))
        kit.save(limb_layer(faces_of(piece, name), place), "textures", "entity", "equipment", "humanoid", "kosmetyki", name + ".png")
        kit.write_json({"layers": {"humanoid": [{"texture": "mchosting:kosmetyki/" + name}]}}, "equipment", "kosmetyki", name + ".json")
    elif place == "cape":
        joints = [np.array(j, float) for j in gear3d.JOINTS[name]]
        whole = piece.model(*refs, at)
        # For players whom nothing can ride the cape hangs in one piece, its hem half a block over the middle of the display
        # (Wearers.CAPE_HALF_HEIGHT).
        whole["display"] = {"fixed": {"translation": rounded((0, 8, 0) - (joints[0] - at[0]) * 0.9375),
                                      "scale": rounded([0.9375 / at[1]] * 3, 4)}}
        item(kit, name, whole, icon(name))
        edges = [1e9, *(j[1] for j in joints[1:]), -1e9]
        for i, joint in enumerate(joints):
            part = hidden_parts(piece, lambda b, i=i: edges[i + 1] < b.at[1] <= edges[i])
            at = part.fit()
            item(kit, f"{name}_{i + 1}", part.model(*refs, at))
            lines.append(line(name, f"{name}_{i + 1}", "cape", at[0] - joint, at[1], joint=joint))
    return lines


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
    """One item on the chest shows armour, gloves and a cloak at once: an equipment file for every choice of them (Pack.layers;
    gloves with a cloak are in backwear.py). The gloves lie over the sleeves of the armour."""
    import backwear
    import wearables
    import wings3d

    gloves = [name for name, _, boot in wearables.names() if not boot]
    cloaks = [name for name in backwear.WINGS if name not in wings3d.WINGS]
    for armour in (name for name, (_, place) in gear3d.PIECES.items() if place == "body"):
        for glove in (None, *gloves):
            for cloak in (None, *cloaks):
                worn = [name for name in (armour, glove, cloak) if name]
                if len(worn) == 1:
                    continue
                layers = {"humanoid": [{"texture": "mchosting:kosmetyki/" + name} for name in (armour, glove) if name]}
                if cloak:
                    layers["wings"] = [{"texture": "mchosting:kosmetyki/" + cloak}]
                kit.write_json({"layers": layers}, "equipment", "kosmetyki", "zestaw", "__".join(worn) + ".json")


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
