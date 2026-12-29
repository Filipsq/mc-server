"""Armour sets of Legendy (Fiq 2026-12-23): six sets that took over from the weapon paths Sila and Skupienie. What a set
gives is in ArmorSet.java, this is what it looks like.

The first drawings were pictures on the player's skin and Fiq found them flat. A resource pack cannot give the game new
armour shapes, but it can put models on a player in four places, and together they make a whole suit:

    head     the item in the head slot: a helmet that turns with the head
    arms     both hands: whatever the player holds has a second part (sleeve()), drawn only when others look at the player,
             or the player at themselves with F5. It hangs on the arm, so shoulder plates and gauntlets swing with it.
             The player sees the gauntlet alone, where the game would draw a bare hand (own_hand.py)
    body     item displays that ride on the player like the backpacks do: the front, the back, and what flies or floats
             around (ArmorLook.java)
    legs     nothing can be hung there, so trousers and boots stay pictures of the armour layers (two depths)

What hangs on the body is right below, beside and behind the eyes of its wearer, and with a wide view (Fiq plays at 110
degrees) a collar fills a quarter of their screen. So they get a copy of every part (_own) without the sides that ever look
at their eyes: nothing is in their way wherever they turn, yet with F5 the suit is whole.

Shapes: legendy_armor_sets.py, tools: legendy_armor_kit.py, icons and the figure of the armour window:
legendy_armor_icons.py. Build only this part:

    cd resourcepack && python3 -c "import generator, legendy_armor; legendy_armor.build(generator)"
"""

import math
import os
import random
import re

import numpy as np
from PIL import Image

import legendy_armor_kit as kit
import legendy_armor_sets as sculptures
import own_hand

SETS = tuple(sculptures.SETS)           # in the order of ArmorSet.java


# ---- the layers on the skin ------------------------------------------------------------------------

LIMBS = {"leg": (0, 16, 4), "chest": (16, 16, 8), "arm": (40, 16, 4)}      # place in the 64x32 picture and width
SIDES = "ofib"                                                              # outer, front, inner, back


class Coat:
    """One 64x32 armour picture, twice as large, painted with the materials of the models. Measures are skin pixels from
    the upper left corner of a side; a limb is 12 high."""

    def __init__(self, seed):
        self.im = Image.new("RGBA", (128, 64))
        self.rnd = random.Random(seed)

    def put(self, limb, sides, x, y, w, h, mat, dark=0., soft=False):
        """A plate or a piece of cloth; dark: how much of the light is lost at its upper end (under a skirt)."""
        u, v, wide = LIMBS[limb]
        for i, side in enumerate(SIDES):
            if side not in sides:
                continue
            left = u + (0, 4, 4 + wide, 8 + wide)[i]
            size = 4 if side in "oi" else wide
            ww = min(w, size - x)
            sky = np.linspace(1 - dark, 1, 4)[:, None].repeat(4, 1) * .95
            p = kit.paint(mat, round(ww * 2), round(h * 2), "north", self.rnd.randrange(9999), sky, 1., soft)
            self.im.paste(Image.fromarray(p).convert("RGBA"), (round((left + x) * 2), round((v + 4 + y) * 2)))
        return self

    def all(self, limb, y, h, mat, **more):
        return self.put(limb, SIDES, 0, y, 8, h, mat, **more)

    def ends(self, limb, top, bottom):
        """The upper and the lower end of a limb."""
        u, v, wide = LIMBS[limb]
        for i, mat in enumerate((top, bottom)):
            if mat:
                p = kit.paint(mat, wide * 2, 8, "up", 5, np.ones((2, 2)), .95 if i == 0 else .6)
                self.im.paste(Image.fromarray(p).convert("RGBA"), ((u + 4 + i * wide) * 2, v * 2))
        return self


def layers(name):
    """The two pictures of a set: (humanoid: chest and boots, humanoid_leggings: trousers). The arms stay empty, because
    the models cover them from the shoulder to the hand."""
    top, low = Coat(name), Coat(name + "2")
    globals()["_" + name](top, low)
    return top.im, low.im


def _goblin(top, low):
    top.all("chest", 0, 12, "leaf").put("chest", "fb", 1, 1, 6, 11, "leather")
    low.all("leg", 0, 12, "leather", dark=.45)
    low.put("leg", "fo", .5, 4.5, 2.5, 3, "leaf").put("leg", "b", 1, 2.5, 2.5, 2.5, "linen_d")
    top.all("leg", 7.5, 4.5, "leather").all("leg", 6.5, 2, "fur").all("leg", 9.5, .5, "linen_d").all("leg", 11.5, .5, "claw")
    top.put("leg", "f", .5, 10, 3, 1.5, "scrap").put("leg", "o", 1.5, 9, 1, 1.5, "brass").ends("leg", None, "claw")


def _skeld(top, low):
    top.all("chest", 0, 12, "scale_d")
    low.all("leg", 0, 12, "scale_d", dark=.45)
    low.put("leg", "fo", .5, 1, 3, 3, "scale")
    top.put("leg", "fo", 0, 3.5, 4, 2.5, "scale").put("leg", "fo", 0, 5.5, 4, .5, "frost").put("leg", "f", 1, 3, 2, 2, "frost")
    top.all("leg", 7.5, 4.5, "scale").all("leg", 6.5, 1.5, "fluff").put("leg", "f", 1, 8, 2, 3, "frost")
    top.put("leg", "f", 1.5, 8.5, 1, 1.5, "cryst")
    for x in (0, 1.5, 3):
        top.put("leg", "f", x, 11, 1, 1, "cryst_l")
    top.ends("leg", None, "scale_d")


def _zarodnik(top, low):
    top.all("chest", 0, 12, "bark")
    low.all("leg", 0, 12, "linen_d", dark=.5)
    low.put("leg", "fo", 1, 4, 1.5, 1.5, "moss").put("leg", "b", 2, 6, 1.5, 1.5, "moss")
    top.all("leg", 7, 5, "bark_l").all("leg", 6, 1.5, "moss").all("leg", 9.5, 1, "bark").all("leg", 11.5, .5, "bark")
    top.put("leg", "o", 1, 8, 2, 1, "cap_r").put("leg", "o", 1.5, 9, 1, .5, "stalk").put("leg", "f", .5, 8.5, 1.5, 1, "cap_o")
    top.put("leg", "f", 1, 9.5, .5, .5, "stalk").put("leg", "fo", 3, 10.5, .5, .5, "spore").put("leg", "ib", 1, 8.5, .5, .5, "spore")
    top.ends("leg", None, "bark")


def _kragor(top, low):
    top.all("chest", 0, 12, "rock_kd")
    low.all("leg", 0, 12, "magma", dark=.55)
    low.all("leg", .5, 3, "rock_kd", dark=.45).all("leg", 4, 2.5, "rock_kd")
    top.all("leg", 3.5, 2.5, "rock_k").put("leg", "fo", .5, 3, 3, 2, "rock_k").put("leg", "f", 1, 5, 2, 1, "steel")
    top.all("leg", 6.5, 3, "rock_k").put("leg", "f", 1, 7, 2, 2, "steel_d").all("leg", 10, 2, "rock_kd")
    top.put("leg", "f", 0, 10, 4, 2, "steel").all("leg", 11.5, .5, "steel_d").ends("leg", None, "steel_d")


def _veyra(top, low):
    top.all("chest", 0, 12, "silk_n").put("chest", "f", 2, 0, 4, 12, "silk_w")
    low.all("leg", 0, 12, "silk_w", dark=.4)
    low.put("leg", "o", 1, 0, 2, 12, "silk_n", dark=.4).put("leg", "o", 1, 0, .5, 12, "silk_y", dark=.4).put("leg", "o", 2.5, 0, .5, 12, "silk_y", dark=.4)
    top.all("leg", 7, 5, "silk_n").all("leg", 6.5, .5, "silk_y").all("leg", 11.5, .5, "silk_w").put("leg", "fi", 0, 8.5, 4, .5, "silk_w")
    top.put("leg", "fi", 0, 10, 4, .5, "silk_w").put("leg", "f", .5, 10.5, 3, 1, "silk_d")
    for x, y, w, h in ((2, 7.5, 1, 1), (1.5, 8.5, 1, .5), (1, 9, 2, .5), (1.5, 9.5, 1, .5), (1, 10, 1, 1)):       # a bolt
        top.put("leg", "o", x, y, w, h, "silk_y", soft=True)
    top.ends("leg", None, "silk_w")


def _nox(top, low):
    top.all("chest", 0, 12, "night_d")
    low.all("leg", 0, 12, "void_d", dark=.4)
    low.put("leg", "fo", .5, .5, 3, 4, "night").put("leg", "fo", .5, 4, 3, .5, "silver")
    top.put("leg", "fo", 0, 4.5, 4, 1.5, "night").put("leg", "fo", 1, 3.5, 2, 1, "night").put("leg", "fo", 0, 6, 4, .5, "silver")
    top.all("leg", 7, 5, "night").all("leg", 7, .5, "silver").put("leg", "f", 1.5, 7.5, 1, 3.5, "silver").all("leg", 10.5, 1.5, "night_d")
    top.put("leg", "o", 1.5, 8, 1, 2, "glow_v")
    for x in (0, 1.5, 3):
        top.put("leg", "f", x, 11, 1, 1, "silver")
    top.ends("leg", None, "night_d")


# ---- the models ------------------------------------------------------------------------------------

ROOT = "item/legendy/zbroja/"
MOUNTS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "legendy", "src", "main", "resources", "zbroja",
                      "modele.txt")
SHORT = "_krotki"               # an arm without its gauntlet, for players who bought gloves
# Where the eyes of the wearer can be, in pixels of the skin: standing, sneaking (seen from the body, which leans then), and
# shaken by their steps.
EYES = np.array([(0, 27.65, 0), (0, 26.63, 1.44), (.85, 28.5, 0), (-.85, 28.5, 0), (0, 29.35, 0), (0, 28.85, 1.2), (0, 28.85, -1.2)])
HEAD, TRUNK, ARM = ((0, 4, 0), (8, 8, 8)), ((0, 18, 0), (8, 12, 4)), ((1, -4, 0), (4, 12, 4))


def _body(*boxes):
    """What is worn under a piece: it hides sides and throws shade."""
    return [kit.Box("black", at, size, np.eye(3)) for at, size in boxes]


def _chosen(piece, wanted):
    out = kit.Piece()
    out.boxes = [b for b in piece.boxes if wanted(b)]
    return out


def _left(boxes):
    """The same for the other hand."""
    out = kit.Piece()
    out.boxes = [b.mirrored() for b in boxes]
    return out


def pieces(name):
    """All models of a set: the place or the name of a moving part -> its boxes and what is under them."""
    s = sculptures.SETS[name]()
    front, back = (_chosen(s.body, lambda b: (b.at[2] > 2.9) == behind) for behind in (False, True))
    trunk = _body(TRUNK, ((0, 28, 0), HEAD[1]))
    out = {"head": (s.head, _body(HEAD)), "front": (front, trunk), "back": (back, trunk + front.boxes)}
    for side, arm, hand, cuff in (("r", s.arm, s.hand, s.cuff), ("l", s.arm_l or s.arm, s.hand_l or s.hand, s.cuff_l or s.cuff)):
        short, bare = kit.Piece(), _body(ARM)
        short.boxes = arm.boxes[:cuff]
        own = kit.Piece().box(s.sleeve, (1, -5.5, 0), (4.2, 7, 4.2)).extend(hand)
        if side == "l":
            arm, short, own, bare = _left(arm.boxes), _left(short.boxes), _left(own.boxes), _left(bare).boxes
        out["arm_" + side], out["arm_" + side + SHORT], out["hand_" + side] = (arm, bare), (short, bare), (own, [])
    return {**out, **{k: (v, []) for k, v in s.floats.items()}}


BEHIND = {"back", "tails", "ribbon", "ends", "cape", "blade"}   # gives way to a cape, wings or a backpack


def moves(part):
    """Everywhere the wearer's copy of a part goes, as (its turn, the point of the figure it turns about, where that point
    is then, its size). ArmorMotion.java moves it, and ArmorMotionTest looks whether that ever brings a side before the eyes."""
    def turn(x=0., y=0., z=0.):                                 # radians, the order of Outfit.Pose
        return kit._axis("x", math.degrees(x)) @ kit._axis("y", math.degrees(y)) @ kit._axis("z", math.degrees(z))
    if part in ("tails", "cape", "ends"):
        y, z, reach = {"tails": (12.8, 3.4, .15), "cape": (23.4, 3.6, .36), "ends": (22, 6, 1.1)}[part]
        return [(turn(-reach * i / 12), (0, y, z), (0, y, z), 1) for i in range(-1 if part == "ends" else 0, 13)]
    if part == "ribbon":
        return [(turn(x), (0, 0, 0), (0, y, 0), 1) for x in (-.03, .03) for y in (-.45, .45)]
    if part == "heart":
        return [(turn(), (0, 19.7, -4), (0, 19.7, -4), size) for size in (1, 1.45)]
    if part == "crystals":
        return [(turn(0, g * math.pi / 60), (0, 14, 0), (0, 14 + up, 0), size)
                for g in range(40) for up in (-.8, 1.5, 3.8) for size in (1, 1.35)]
    if part.startswith("spores"):
        return [(turn(0, g * math.pi / 30), (0, 0, 0), (0, 2 + 15 * way, 0), size * math.sin(way * math.pi) ** .6)
                for g in range(60) for way in (.02, .1, .3, .5, .7, .9, .98) for size in (1, 1.3)]
    if part == "blade":
        return [(turn(-.1, 0, -k * (.2 + .21 * out)), (0, -8.2 - 3.4 * out + up, 0), (0, 19, 7.4 - .5 * abs(k)), 1)
                for k in (-2.5, -1.5, -.5, .5, 1.5, 2.5) for out in (.3, .65, 1) for up in (-.5, .5)]
    return [(turn(), (0, 0, 0), (0, 0, 0), 1)]


def fit(piece):
    """The middle of a piece and the units for one pixel of the skin, so that every box stays in the -16..32 of a model."""
    low = np.min([b.at - b.half for b in piece.boxes], 0)
    high = np.max([b.at + b.half for b in piece.boxes], 0)
    return (low + high) / 2, min(kit.UNIT, 23.9 / float(np.max(high - low) / 2 + .01))


def on_arm(middle, size, left):
    """The display settings that hang a model on an arm, its zero being the shoulder joint. The game brings an item in the
    hand to its place with Rx(-90) Ry(180) and a small shift, and mirrors the settings of the left hand; this undoes it."""
    s = -1 if left else 1
    chain = kit._axis("x", -90) @ kit._axis("y", 180)
    want = chain.T @ np.diag([-1., -1., 1.])           # the figure of the game hangs head down
    y = math.asin(max(-1, min(1, want[0][2])))         # the angles of Rx Ry Rz, the order of display settings
    x, z = math.atan2(-want[1][2], want[2][2]), math.atan2(-want[0][1], want[0][0])
    move = want @ middle - np.array([s * 1., 2., -10.])
    return {"rotation": rounded((math.degrees(x), s * math.degrees(y), s * math.degrees(z))),
            "translation": rounded((s * move[0], move[1], move[2])), "scale": rounded([1 / size] * 3)}


def rounded(values, n=3):
    return [round(float(v), n) + 0. for v in values]


def _pose(place, middle, size):
    """The display settings of a worn model; parts of the body need none, the plugin puts them in their place."""
    if place == "head":
        return {"head": {"translation": rounded(1.6 * (middle - (0, 4, 0))), "scale": rounded([1.6 / size] * 3)}}
    if place.startswith("hand"):
        return own_hand.display(middle, size, place == "hand_l")
    if place.startswith("arm"):
        left = place.startswith("arm_l")
        return {"thirdperson_%shand" % ("left" if left else "right"): on_arm(middle, size, left)}
    return {}


def _in_the_way(box, side, places):
    """Whether a side of a box that hangs on the body ever looks at the eyes of its wearer."""
    middle, normal, _ = box.side(side, own=True)
    return any((m @ normal @ (EYES - m @ (middle - about) * size - to).T).max() > -.05 for m, about, to, size in places)


def model(place, piece, quads, picture, own=False, at=None):
    """A Minecraft model of a baked piece. own: the copy for the wearer's eyes; at: its middle and the units for one pixel,
    where the piece turns about a point."""
    middle, size = at or fit(piece)
    names, faces, places = {"all": picture, "particle": picture}, {}, moves(place) if own else ()
    for _, uv, _, mat, _, (i, side) in quads:
        if own and _in_the_way(piece.boxes[i], side, places):
            continue
        if mat:
            names[mat] = "mchosting:" + ROOT + mat
        faces.setdefault(i, {})[side] = {"uv": rounded([k * 16 for k in (*uv[0], *uv[2])], 4), "texture": "#" + (mat or "all")}
    out = []
    for i, sides in sorted(faces.items()):
        b = piece.boxes[i]
        at = 8 + (b.at - middle) * size
        e = {"from": rounded(at - b.half * size), "to": rounded(at + b.half * size)}
        turn = rounded(kit.angles(b.own if own else b.m))
        if any(turn):
            e["rotation"] = {"origin": rounded(at), **dict(zip("xyz", turn))}
        if b.glow:
            e["light_emission"] = 15
        out.append({**e, "faces": sides})
    return {"textures": names, "display": _pose(place, middle, size), "elements": out}


# ---- items in the hands ----------------------------------------------------------------------------

EMPTY = {"type": "minecraft:empty"}


def plain(name):
    return {"type": "minecraft:model", "model": name if ":" in name else "mchosting:" + name}


def select(property, cases, fallback=EMPTY, **more):
    return {"type": "minecraft:select", "property": "minecraft:" + property, **more,
            "cases": [{"when": when, "model": m} for when, m in cases], "fallback": fallback}


def looks(index, cases, fallback=EMPTY):
    """A choice by one of the names the plugin writes on the item (LegendStyle.looks)."""
    return select("custom_model_data", cases, fallback, index=index)


def composite(*models):
    return {"type": "minecraft:composite", "models": list(models)}


def sleeve():
    """The second part of everything a player of Legendy holds: the arm of the set named first on the item. Seen on the
    figure of the player only, never by themselves in the first person nor in a menu."""
    def arm(side):
        return looks(0, [(name + short, plain(ROOT + name + "_arm_" + side + short)) for name in SETS for short in ("", SHORT)])
    return select("display_context", [("thirdperson_righthand", arm("r")), ("thirdperson_lefthand", arm("l"))])


def own():
    """The hand that only its player sees, looking out of their own eyes: in the bought gloves named third on the item, or
    in the gauntlet of the set."""
    def hand(side):
        gauntlets = [(name + short, plain(ROOT + name + "_hand_" + side)) for name in SETS for short in ("", SHORT)]
        gloves = [("kosmetyki/" + name, plain(own_hand.FOLDER + name + "_" + side)) for name in own_hand.gloves()]
        return looks(2, gloves, looks(0, gauntlets))
    return select("display_context", [("firstperson_righthand", hand("r")), ("firstperson_lefthand", hand("l"))])


def hands(g):
    """Items for hands that would be empty, and for the ones that hold something else than a weapon.

    legendy/zbroja/rekaw is in the other hand: the armour's icon next to the hotbar. legendy/pasek is anything on the
    hotbar but the weapon; the second name says what it is: a companion (as in the folder items/legendy), "kompas",
    "gwiazda", "szmaragd", "sight_…" (whom the player sees), or nothing at all for a slot that looks empty. There the players see their own hand, and a companion stands
    on it (HELD in v2/build.py); the others are held like any item of the game."""
    icon = looks(0, [(name + short, plain(ROOT + "ikona/" + name + "_chest")) for name in SETS for short in ("", SHORT)])
    g.write_json({"model": composite(select("display_context", [("gui", icon)]), sleeve())},
                 "items", "legendy", "zbroja", "rekaw.json", compact=True)
    folder = os.path.join(g.NS, "items", "legendy")
    companions = sorted(f[:-5] for f in os.listdir(folder) if re.fullmatch(r"h\d+(_s\d)?\.json", f))
    items = [("kompas", plain("item/legendy/ui/menu/compass")), ("gwiazda", plain("minecraft:item/nether_star")),
             ("szmaragd", plain("minecraft:item/emerald"))]
    items += [(name, plain("item/legendy/ui/menu/" + name)) for name in ("sight_all", "sight_players", "sight_nobody")]
    things = [(name, plain("item/legendy/" + name)) for name in companions] + items
    g.write_json({"model": composite(looks(1, things), looks(1, [(name, EMPTY) for name, _ in items], own()), sleeve())},
                 "items", "legendy", "pasek.json", compact=True)


# ---- the pack --------------------------------------------------------------------------------------


def build(g):
    """Everything the sets need in the pack, and for the plugin where the models on the body belong."""
    mounts = ["# Generated by resourcepack/legendy_armor.py - models that hang on the body (ArmorLook.java).",
              "# set part x y z scale [own] [behind]   (middle of the model in pixels of the skin: x to the right hand, y up",
              "# from the ground, z to the back; scale of its display; own: the wearer has a copy <part>_own; behind: on the back)"]
    used, baked = set(), {}
    for name in SETS:
        for place, (piece, under) in pieces(name).items():
            quads, picture = kit.bake(piece, under)
            baked[name, place] = piece, quads, picture
            used |= {q[3] for q in quads if q[3]}
            ref = ROOT + name + "_" + place
            g.save(picture, "textures", *(ref + ".png").split("/"))
            g.write_json(model(place, piece, quads, "mchosting:" + ref), "models", *(ref + ".json").split("/"), compact=True)
            if place.startswith(("arm", "hand")):
                continue            # part of what the hand holds
            item = plain(ref)
            if place == "head":
                item = select("display_context", [("gui", plain(ROOT + "ikona/" + name + "_head"))], item)
            g.write_json({"model": item}, "items", *(ref[5:] + ".json").split("/"))
            if place != "head":
                middle, size = fit(piece)
                own = not place.startswith("spark")         # they turn their only side to whoever looks at them from outside
                flags = ["own"] * own + ["behind"] * (place in BEHIND)
                mounts.append(" ".join([name, place, *("%.3f" % (v + 0.) for v in middle), "%.5f" % (.9375 / size), *flags]))
                if own:
                    g.write_json(model(place, piece, quads, "mchosting:" + ref, True), "models", *(ref + "_own.json").split("/"),
                                 compact=True)
                    g.write_json({"model": plain(ref + "_own")}, "items", *(ref[5:] + "_own.json").split("/"))
        for part, im in zip(("humanoid", "humanoid_leggings"), layers(name)):
            g.save(im, "textures", "entity", "equipment", part, "legendy_" + name + ".png")
        ref = [{"texture": "mchosting:legendy_" + name}]
        g.write_json({"layers": {"humanoid": ref, "humanoid_leggings": ref}}, "equipment", "legendy_" + name + ".json")
    import legendy_armorer
    import legendy_alchemist
    import legendy_loot
    used |= legendy_armorer.build(g) | legendy_alchemist.build(g) | legendy_loot.build(g)
    for mat in sorted(used):
        file = "textures", *(ROOT + mat + ".png").split("/")
        frames, ticks = kit.MOVING.get(mat, (None, 0))
        if frames is None:
            g.save(Image.fromarray(kit.paint(mat, 16, 16, "north", 1, np.ones((2, 2)))), *file)
        else:
            g.save(Image.fromarray(np.concatenate(frames)), *file)
            g.write_json({"animation": {"frametime": ticks}}, *file[:-1], mat + ".png.mcmeta", compact=True)
    own_hand.build(g)
    hands(g)
    import legendy_armor_icons
    legendy_armor_icons.build(g, baked)
    os.makedirs(os.path.dirname(MOUNTS), exist_ok=True)
    with open(MOUNTS, "w", encoding="utf-8") as f:
        f.write("\n".join(mounts) + "\n")
