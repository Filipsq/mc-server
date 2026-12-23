"""Models of the extras for shots in Łowcy: sparks around the weapon, ribbons behind the shot and the finale.

A hunter buys them for mcoins and picks one pattern for all three: Sakura, Galaktyka, Feniks or the element of the
weapon. The plugin ({@code lowy/.../ExtraLook.java}) asks for {@code <look>_<piece>}. The pictures are drawn by
`lowy_extras_art.py`; here they are put on 3D shapes, which all looks share.

    python3 resourcepack/lowy_extras.py            writes mchosting:lowy/dodatki/<name>

How the game lights a model decides how the shapes are built. It looks up which of the six directions of the model a
side faces most, and lights the side as if it faced just there: the top is bright, everything else darker, the bottom
almost black. Silk has to be bright on both of its sides, so its shapes are leaned over by half a right angle, and each
side by a hair to a direction that is bright. The plugin turns them back ({@code ExtraLook.unlean}). An item display
also turns its item half around, so the front of a model is -z.
"""

import json
import math
import os
import shutil
import sys

import numpy as np

import lowy_extras_art as art
from legendy_armor_kit import angles, turned
from lowy_shots_kit import FADING, faded

FOLDER = ("item", "lowy", "dodatki")
PLACE = "mchosting:item/lowy/dodatki/"
SHAPES = "wzor/"  # models without a picture, from which the others take their shape
UP = np.array((0., 1, 0))
HALF_AROUND = turned(y=180)
HAIR = .1


# ---------------------------------------------------------------- shapes

def unit(v):
    v = np.array(v, float)
    return v / np.linalg.norm(v)


def side(turn, middle, along, facing, wide, long, uv, texture="#t"):
    """
    One side of a flat piece, seen from where {@code facing} points. Its picture runs down {@code along} it. All places
    and directions are as the plugin sees them, {@code turn} leads to the model.
    """
    z, y = turn @ unit(along), turn @ unit(facing)
    x, y0, z0 = angles(np.stack([np.cross(y, z), y, z], 1))
    at = turn @ np.array(middle, float) + 8
    low, high = at - (wide / 2, 0, long / 2), at + (wide / 2, 0, long / 2)
    if min(low) < -16 or max(high) > 32:
        raise ValueError(f"a piece reaches out of its model: {low} {high}")
    return {"from": [round(v, 3) for v in low], "to": [round(v, 3) for v in high], "light_emission": 15,
            "rotation": {"x": round(x, 3), "y": round(y0, 3), "z": round(z0, 3), "origin": [round(v, 3) for v in at]},
            "faces": {"up": {"uv": [round(v, 3) for v in uv], "texture": texture}}}


def cloth(middle, along, facing, wide, long, uv, first, second):
    """Both sides of a flat piece, each with its own turn. The picture is the same on both, as if printed through."""
    u0, v0, u1, v1 = uv
    back = [-v for v in facing]
    return [side(first, middle, along, facing, wide, long, (u0, v0, u1, v1)),
            side(second, middle, along, back, wide, long, (u1, v0, u0, v1))]


def leaned(hair):
    return HALF_AROUND @ turned(z=45 + hair)


def lying(quarter):
    """
    A whole block of picture that lies flat, for {@code ExtraLook.lit}: it is lit from its right hand side, so there
    are four of them, turned by {@code quarter} right angles.
    """
    around = turned(y=90 * quarter)
    return cloth((0, 0, 0), around @ (0, 0, -1), UP, 16, 16, (0, 0, 16, 16), leaned(-HAIR), leaned(HAIR))


def upright(middle, along, wide, long, uv):
    """A piece that stands on its edge along a way, for {@code ExtraLook.unlean}."""
    return cloth(middle, along, np.cross(UP, along), wide, long, uv, leaned(HAIR), leaned(-HAIR))


BAND = 5.3  # how wide the silk is
OUT = 8  # how far it is from the way
LONG = 46  # and how long one piece is


def ribbons(out=lambda s: OUT, wide=lambda s: BAND, count=10):
    """
    Two bands of silk that wind around the way, half a turn on one piece. The end of each fits the beginning of the
    other, so these pieces make ribbons of any length. {@code out} and {@code wide} may change along the way from 0 to 1.
    """
    made = []
    for band in (0, 1):
        def place(s):
            turn = math.pi * (s + band)
            return np.array((out(s) * math.cos(turn), out(s) * math.sin(turn), LONG * (s - .5)))

        for i in range(count):
            s0, s1 = i / count, (i + 1) / count
            way = place(s1) - place(s0)
            made += upright((place(s0) + place(s1)) / 2, way, wide((s0 + s1) / 2), np.linalg.norm(way) + .2,
                            (0, 16 * s0, 16, 16 * s1))
    return made


def coil(radius=16, climb=5, wide=5.2, count=10):
    """
    Half a turn of both bands around something that stands. One meets the outer side of the near half and the inner
    side of the far half, so these are two pieces that cross each other, and both look up a little more than aside.
    """
    made = []
    look_up = math.radians(47)
    for band in (0, 1):
        def place(s):
            turn = -math.pi * (s + band)
            return np.array((radius * math.cos(turn), climb * (s - .5), radius * math.sin(turn)))

        for i in range(count):
            s0, s1 = i / count, (i + 1) / count
            middle, way = (place(s0) + place(s1)) / 2, place(s1) - place(s0)
            away = unit((middle[0], 0, middle[2]))
            high = np.cross(unit(way), away)
            high = high if high[1] > 0 else -high
            for out, uv in ((away, (0, 16 * s0, 16, 16 * s1)), (-away, (16, 16 * s0, 0, 16 * s1))):
                facing = out * math.cos(look_up) + high * math.sin(look_up)
                made.append(side(HALF_AROUND, middle, way, facing, wide, np.linalg.norm(way) + .2, uv))
    return made


def bloom(count=30, radius=21, size=5.6):
    """
    A firework that has burst: pieces all around, each at the end of a line of light. The left half of the picture is
    the piece, the right half the line. Like in a coil every piece is two sides that cross and look up.
    """
    made = []

    def crossed(middle, down, out, wide, long, uv):
        """Two sides, one seen from where {@code out} points, one from behind it."""
        high = np.cross(out, unit(down))
        high = high if high[1] > 0 else -high
        for way in (out, -out):
            facing = way * math.cos(math.radians(47)) + high * math.sin(math.radians(47))
            # Down is across the side that the picture is on.
            made.append(side(HALF_AROUND, middle, down, facing, wide, long, uv))

    for i in range(count):
        y = 1 - (i + .5) * 2 / count
        turn = i * 2.399963
        way = np.array((math.sqrt(1 - y * y) * math.cos(turn), y, math.sqrt(1 - y * y) * math.sin(turn)))
        far = radius * (.62 if i % 3 == 0 else 1)
        out = unit((way[0], 0, way[2]))
        for look in (out, -out):
            # The upper edge leans away from the one who looks at it.
            facing = look * math.cos(math.radians(46)) + UP * math.sin(math.radians(46))
            down = look * math.sin(math.radians(46)) - UP * math.cos(math.radians(46))
            made.append(side(HALF_AROUND, way * far, down, facing, size, size * 1.3, (0, 0, 8, 16)))
        crossed(way * far * .56, -way, unit(np.cross(way, UP)), 1, far * .62, (8, 0, 16, 16))
    return made


def ease(t):
    t = min(1, max(0, t))
    return t * t * (3 - 2 * t)


def flat(x0, x1, y, z0, z1, uv, turn=None, tint=False):
    """A flat piece seen from above and below; the top of its picture is at the low z."""
    u0, v0, u1, v1 = uv
    faces = {"up": {"uv": [u0, v0, u1, v1], "texture": "#t"}, "down": {"uv": [u0, v1, u1, v0], "texture": "#t"}}
    out = {"from": [round(v, 3) for v in (x0, y, z0)], "to": [round(v, 3) for v in (x1, y, z1)], "faces": faces,
           "light_emission": 15}
    if tint:
        for face in faces.values():
            face["tintindex"] = 0
    if turn:
        axis, angle, origin = turn
        out["rotation"] = {"axis": axis, "angle": angle, "origin": [round(v, 3) for v in origin]}
    return out


def curved(slopes, wide):
    """A petal or a feather, one block long from the middle of the model to its front: every piece climbs by its slope."""
    y, z, step, out = 8.0, 8.0, 16 / len(slopes), []
    for i, slope in enumerate(slopes):
        v1, v0 = 16 - i * step, 16 - (i + 1) * step
        out.append(flat(8 - 8 * wide, 8 + 8 * wide, y, z - step, z, [0, v0, 16, v1], ("x", slope, (8, y, z))))
        y += step * math.sin(math.radians(slope))
        z -= step * math.cos(math.radians(slope))
    return out


def standing():
    """A picture that always turns to the player."""
    return [{"from": [0, 0, 8], "to": [16, 16, 8], "light_emission": 15,
             "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#t"} for f in ("north", "south")}}]


BIG_PETAL = art.petal(64, .67, .15, 3)

MODELS = {
    **{"lezy_" + "abcd"[k]: lying(k) for k in range(4)},
    "stoi": standing(),
    "krag": [flat(0, 16, 8, 0, 16, [0, 0, 16, 16])],
    "wstega": ribbons(),
    "poczatek": ribbons(lambda s: OUT * (.12 + .88 * ease(s * 1.15)), lambda s: BAND * (.3 + .7 * ease(s * 2))),
    # Its end is thin and close to the hunter's camera, its beginning runs into the shot.
    "ogon": ribbons(lambda s: OUT * (1 - .6 * ease(2.4 * s - 1.4)),
                    lambda s: BAND * (.1 + .9 * ease(s * 1.9)) * (1 - .4 * ease(3 * s - 2))),
    "zwoj": coil(),
    "kula": bloom(),
    "platek": curved([24, 13, 4, -5], 2 * BIG_PETAL.info["wide"]),
    "preciki": [flat(0, 16, 8.6, 0, 16, [0, 0, 16, 16]),
                flat(4, 12, 10.2, 4, 12, [0, 0, 16, 16], ("y", 24, (8, 8, 8)))],
    "lotka": curved([32, 20, 8, -5, -18], 1 / 3),
    # It stands on the ground across the way and shows its picture to the one who shot.
    "ptak": cloth((0, 0, 0), -UP, (-1, 0, 0), 16, 16, (0, 0, 16, 16), leaned(-HAIR), leaned(HAIR)),
}


# ---------------------------------------------------------------- sparks around a weapon in the hand

# They are a part of the weapon's model, so they stay with the hand and need no entities. Nothing in a model can move,
# but its pictures can: there is a small piece at every place of the way, and in each tick the picture shows only those
# that are there just then.
FRAMES = 20  # after so many ticks each piece is where the one before it was
PIECES = 3  # on each circle
CELLS = (5, 4)  # how the picture of one tick is divided: one part for each place
PIECE = 3.6
LINE = 74  # degrees of light behind each piece

# How a kind of weapon lies in its picture: which way it is long, and its two circles: how far from the middle of the
# picture along the weapon, and how big. The last one tells which directions of the model are bright for the hunter who
# holds it; for others who see them hold it, the first of the model's axes is always bright.
HELD = {"bow": ((1, 1, 0), ((1.6, 7.2), (-1.6, 6.2)), ((1, 0, 0), (0, 1, 0))),
        "crossbow": ((1, -1, 0), ((-3.4, 7), (.6, 5.6)), ((0, 0, 1),)),
        "gun": ((1, 1, 0), ((3.4, 5.4), (-.6, 6.2)), ((-1, 0, 0), (0, 1, 0))),
        "trident": ((1, 1, 0), ((4.4, 5.6), (-1, 4.6)), ((1, 0, 0), (0, 1, 0)))}
OWN_EYES, OTHERS = "1", "3"  # the first and the third person view
HANDS = {OWN_EYES: ["firstperson_righthand", "firstperson_lefthand"],
         OTHERS: ["thirdperson_righthand", "thirdperson_lefthand"]}

# The element of each weapon, like ExtraLook.element in the plugin.
ELEMENTS = {"luk_mysliwego": "liscie", "luk_cisowy": "liscie", "luk_elfi": "liscie", "kusza_traperska": "iskry",
            "pistolet": "iskry", "karabin": "iskry", "kusza_straznika": "blask", "rewolwer": "blask",
            "luk_plomieni": "ogien", "luk_feniksa": "ogien", "kusza_burzy": "burza", "strzelba_burzy": "burza",
            "trojzab_sztormu": "burza", "luk_mrozu": "lod", "luk_dusz": "dusze", "kusza_endu": "kres",
            "luk_smoka": "smok", "luk_gwiazd": "gwiazdy", "snajperka": "gwiazdy", "dzialo_gwiezdne": "gwiazdy",
            "kusza_otchlani": "otchlan", "trojzab_glebin": "woda"}
PATTERNS = ("sakura", "galaktyka", "feniks")


def brightest(facing, bright):
    """The direction leaned over until the game takes it for one of the bright ones."""
    towards = max(bright, key=lambda axis: np.dot(axis, facing))
    lean = 0
    while True:
        found = unit(np.array(facing) + lean * np.array(towards, float))
        rest = found - np.dot(found, towards) * np.array(towards, float)
        if np.dot(found, towards) > np.abs(rest).max() + .004:
            return found
        lean += .01


def held(kind, display, view, tumbles):
    """Two circles of small pieces around a weapon, one against the other, each with lines of light behind the pieces."""
    rotation = display["firstperson_righthand"]["rotation"]
    hand = turned(x=rotation[0]) @ turned(y=rotation[1]) @ turned(z=rotation[2])
    viewer, top = hand.T @ (0, 0, 1), hand.T @ (0, 1, 0)
    long, circles, bright = HELD[kind]
    long, across = unit(long), np.array((0., 0, 1))
    still = np.eye(3)
    made = []

    def piece(at, facing, down, wide, high, uv, texture="#t"):
        down = unit(np.array(down) - np.dot(down, facing) * np.array(facing))
        made.append(side(still, at, down, facing, wide, high, uv, texture))

    for tilt, (along, radius) in zip((1, -1), circles):
        axis = unit(long + tilt * .42 * across)
        right = unit(np.cross(axis, np.cross(long, across)))
        ahead = np.cross(axis, right) * tilt
        middle = along * long
        # The lines of light run at .453 of the width of their picture. It is printed on both sides.
        for face in (axis, -axis):
            seen = brightest(face, bright if view == OWN_EYES else ((1, 0, 0), (0, -1, 0)))
            printed = (0, 0, 16, 16) if np.dot(np.cross(seen, ahead), right) > 0 else (16, 0, 0, 16)
            piece(middle, seen, ahead, radius / .453, radius / .453, printed, "#l")
        for i in range(FRAMES * PIECES):
            turn = 2 * math.pi * i / (FRAMES * PIECES)
            at = middle + radius * (right * math.cos(turn) + ahead * math.sin(turn))
            column, row = i % FRAMES % CELLS[0], i % FRAMES // CELLS[0]
            wide, high = 16 / CELLS[0], 16 / CELLS[1]
            uv = column * wide, row * high, (column + 1) * wide, (row + 1) * high
            roll = turn * 2 if tumbles else 0
            if view == OWN_EYES:
                # They face the hunter. A petal that spins gets narrow now and then.
                facing = brightest(viewer, bright)
                down = np.cross(viewer, top) * math.sin(roll) - top * math.cos(roll)
                narrow = .72 + .28 * math.cos(turn * 5) if tumbles else 1
                piece(at, facing, down, PIECE * narrow, PIECE / np.dot(facing, viewer), uv)
                continue
            # Upright for those who stand around, so again two sides that cross; those that do not spin twice.
            up = np.array((1., 0, 0))
            for spin in [turn * 3] if tumbles else [0, math.pi / 2]:
                for look in (spin, spin + math.pi):
                    out = np.array((0, math.cos(look), math.sin(look)))
                    facing = out * math.cos(math.radians(46)) + up * math.sin(math.radians(46))
                    piece(at, facing, -up + .7 * math.sin(roll) * np.cross(out, up), PIECE, PIECE * 1.25, uv)
    return made


def pieces_picture(bit):
    """In every frame the piece is in the next part of the picture."""
    wide, high = CELLS[0] * 16, CELLS[1] * 16
    image = art.empty(wide, high * FRAMES)
    for frame in range(FRAMES):
        image.paste(bit, (frame % CELLS[0] * 16, frame * high + frame // CELLS[0] * 16))
    return image, {"animation": {"width": wide, "height": high, "frametime": 1}}


def lines_picture(look, size=64):
    image = art.empty(size, size * FRAMES)
    for frame in range(FRAMES):
        head = 360 / PIECES * frame / FRAMES
        image.paste(art.lines(look.pale, look.main, head, PIECES, LINE, size), (0, frame * size))
    return image, {"animation": {"frametime": 1}}


def with_sparks(definition, weapon, kind):
    """The item of a weapon with the sparks that its hunter wears: the plugin names their look on the item."""
    old = definition["model"]
    if old["type"] == "minecraft:composite":
        old = old["models"][0]  # it has them already
    looks = (*PATTERNS, ELEMENTS[weapon])
    nothing = {"type": "minecraft:empty"}

    def sparks(view):
        return {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": 0, "fallback": nothing,
                "cases": [{"when": look, "model": {"type": "minecraft:model",
                                                   "model": f"{PLACE}reka/{look}_{kind}_{view}"}} for look in looks]}

    in_hand = {"type": "minecraft:select", "property": "minecraft:display_context", "fallback": nothing,
               "cases": [{"when": contexts, "model": sparks(view)} for view, contexts in HANDS.items()]}
    # While the string is pulled the plugin draws them: they gather around the arrow.
    resting = {"type": "minecraft:condition", "property": "minecraft:using_item", "on_true": nothing,
               "on_false": in_hand}
    return {**definition, "model": {"type": "minecraft:composite", "models": [old, resting]}}


# ---------------------------------------------------------------- writing

def build(g):
    for kind, *folder in (("textures", *FOLDER), ("models", *FOLDER), ("items", *FOLDER[1:])):
        shutil.rmtree(os.path.join(g.NS, kind, *folder), ignore_errors=True)

    def image(name, drawn, animation=None):
        g.save(drawn, "textures", *FOLDER, name + ".png")
        if animation:
            g.write_json(animation, "textures", *FOLDER, name + ".png.mcmeta")

    def shape(name, elements, **more):
        g.write_json({"gui_light": "front", **more, "elements": elements},
                     "models", *FOLDER, *(SHAPES + name + ".json").split("/"), compact=True)

    def model(name, parent, **textures):
        pictures = {key: PLACE + file for key, file in textures.items()}
        g.write_json({"parent": PLACE + SHAPES + parent, "textures": {**pictures, "particle": pictures["t"]}},
                     "models", *FOLDER, *(name + ".json").split("/"), compact=True)

    def item(name, of=None):
        found = {"type": "minecraft:model", "model": of or PLACE + name}
        g.write_json({"model": found}, "items", *FOLDER[1:], name + ".json", compact=True)

    def fading(name, drawn, *shapes):
        """The picture in four steps from whole to nearly gone, on each of the shapes: pairs of a name and a shape."""
        for step, alpha in FADING.items():
            image(name + step, faded(drawn, alpha))
            for called, parent in shapes:
                model(called + step, parent, t=name + step)
                item(called + step)

    def turning(name, drawn):
        """A flat picture that is bright whichever way it is turned."""
        image(name, drawn)
        for way in "abcd":
            model(f"{name}_{way}", "lezy_" + way, t=name)
            item(f"{name}_{way}")

    for name, elements in MODELS.items():
        shape(name, elements)
    displays = {"bow": g.BOW_DISPLAY, "crossbow": g.CROSSBOW_DISPLAY, "gun": g.GUN_DISPLAY,
                "trident": g.HANDHELD_DISPLAY}
    for kind, display in displays.items():
        for view in HANDS:
            for tumbles in (True, False):
                shape(f"reka_{kind}_{view}_{'leci' if tumbles else 'stoi'}", held(kind, display, view, tumbles),
                      display={context: display[context] for context in HANDS[view]})

    used = {(look, kind) for weapon, kind, *_ in g.WEAPONS for look in (*PATTERNS, ELEMENTS[weapon])}
    for name, look in art.LOOKS.items():
        turning(name + "_luk", art.arc(look.pale, look.main))
        fading(name + "_wstega", look.silk, *((f"{name}_{part}", part) for part in ("wstega", "poczatek", "ogon", "zwoj")))
        if look.tumbles:
            turning(name + "_drobina", look.bit)
        else:
            image(name + "_drobina", look.bit)
            model(name + "_drobina", "stoi", t=name + "_drobina")
            item(name + "_drobina")
        if look.wreath:
            for step in FADING:
                item(name + "_krag" + step, of="mchosting:item/legendy/fx/" + look.wreath + step)
        else:
            fading(name + "_krag", art.ring(name), (name + "_krag", "krag"))
        image(name + "_reka", *pieces_picture(look.bit))
        image(name + "_reka_luk", *lines_picture(look))
        for kind in displays:
            for view in HANDS if (name, kind) in used else ():
                model(f"reka/{name}_{kind}_{view}", f"reka_{kind}_{view}_{'leci' if look.tumbles else 'stoi'}",
                      t=name + "_reka", l=name + "_reka_luk")

    fading("sakura_duzy", BIG_PETAL, ("sakura_duzy", "platek"))
    fading("sakura_preciki", art.stamens(), ("sakura_preciki", "preciki"))
    turning("galaktyka_dysk", art.galaxy())
    turning("galaktyka_gwiazdy", art.galaxy_stars())
    fading("feniks_lotka", art.feather(*art.FEATHER, 32, 96, art.FEATHER_EYE), ("feniks_lotka", "lotka"))
    for step in FADING:
        g.write_json({"parent": PLACE + SHAPES + "ptak",
                      "textures": {key: "mchosting:item/legendy/fx/feniks_znak" + step for key in ("t", "particle")}},
                     "models", *FOLDER, "feniks_ptak" + step + ".json", compact=True)
        item("feniks_ptak" + step)

    for name in sorted(set(ELEMENTS.values())):
        fading(name + "_kula", art.spark(art.LOOKS[name]), (name + "_kula", "kula"))

    for weapon, kind, *_ in g.WEAPONS:
        file = os.path.join(g.NS, "items", "lowy", weapon + ".json")
        with open(file, encoding="utf-8") as f:
            definition = json.load(f)
        g.write_json(with_sparks(definition, weapon, kind), "items", "lowy", weapon + ".json")


if __name__ == "__main__":
    import generator
    sys.exit(build(generator))
