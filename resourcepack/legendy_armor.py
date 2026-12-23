"""Armour sets of Legendy (proposal, Fiq 2026-12-23): six sets that take over from the weapon paths Sila and Skupienie.

The first drawings were pictures on the player's skin and Fiq found them flat. A resource pack cannot give the game new
armour shapes, but it can put models on a player in four places, and together they make a whole suit:

    head     the item in the head slot: a helmet that turns with the head
    arms     both hands: the item model of the weapon gets a second part, drawn only when others look at the player (or the
             player at themselves with F5). It hangs on the arm, so shoulder plates and gauntlets swing with it exactly
    body     an item display that rides on the player like the backpacks do: breastplate, collar, hips and the back
    legs     nothing can be hung there, so trousers and boots stay pictures of the armour layers (two depths)

Pictures of the lights and lava move by themselves (.mcmeta), parts that float are displays of their own.

    python3 resourcepack/legendy_armor.py <folder>      writes models, pictures and layers of all sets as a small pack

Nothing here is part of the pack yet. Shapes: legendy_armor_sets.py, tools: legendy_armor_kit.py.
"""

import json
import math
import os
import random
import sys

import numpy as np
from PIL import Image

import legendy_armor_kit as kit
import legendy_armor_sets as sculptures

# Bonuses of the proposal. A full set is worth about as much as Sila was (+15% damage).
SETS = {
    "goblin": {"name": "Zbroja Króla Goblinów", "from": "za darmo po wygraniu lochu 1", "style": "NA START",
               "color": "#8ED35A", "piece": "+2% obrażeń, +1 HP", "total": "8% i 4", "full": "kolejne +2% obrażeń"},
    "skeld": {"name": "Łuski Skelda", "from": "Kraina Lodu • lochy 11–15", "style": "SKUPIENIE",
              "color": "#8FDCFF", "piece": "+6% mocy umiejętności i ULT", "total": "24%",
              "full": "odnowienie umiejętności −20%"},
    "zarodnik": {"name": "Szata Matki Zarodników", "from": "Grzybowy Las • lochy 21–25", "style": "ŻYCIE",
                 "color": "#FF8A7A", "piece": "+4 HP", "total": "16", "full": "+8 HP po każdej wygranej sali"},
    "kragor": {"name": "Pancerz Kragora", "from": "Kuźnia Magmy • lochy 26–30", "style": "SIŁA",
               "color": "#FF9A3A", "piece": "+3% obrażeń", "total": "12%", "full": "kolejne +3% obrażeń"},
    "veyra": {"name": "Szaty Veyry", "from": "Wyspy Burz • lochy 41–45", "style": "SZYBKOŚĆ",
              "color": "#FFD84A", "piece": "+2,5% szybkości", "total": "10%", "full": "unik wraca 20% szybciej"},
    "nox": {"name": "Całun Noxa", "from": "Astralne Ruiny • lochy 46–50", "style": "KRYTYKI",
            "color": "#C79BFF", "piece": "+4% szansy na krytyk", "total": "16%", "full": "krytyk bije ×2 zamiast ×1,6"},
}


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


# ---- the small pack --------------------------------------------------------------------------------

ROOT = "item/legendy/zbroja/"
BODY = {                   # what is worn under a piece: it hides sides and throws shade
    "head": [((0, 4, 0), (8, 8, 8))], "body": [((0, 18, 0), (8, 12, 4)), ((0, 28, 0), (8, 8, 8))],
    "arm_r": [((1, -4, 0), (4, 12, 4))], "arm_l": [((-1, -4, 0), (4, 12, 4))]}


def pieces(name):
    """All models of a set: place or name of a moving part -> its boxes."""
    s = sculptures.SETS[name]()
    left = s.arm_l
    if left is None:
        left = kit.Piece()
        left.boxes = [b.mirrored() for b in s.arm.boxes]
    else:
        left = left.moved()
    parts = {k: v[0] for k, v in s.floats.items() if k not in ["spark%d" % i for i in range(4, 11)]}     # three bolts repeat
    return {"head": s.head, "body": s.body, "arm_r": s.arm, "arm_l": left, **parts}


def fit(piece):
    """The middle of a piece and the units for one pixel of the skin, so that every box stays in the -16..32 of a model."""
    low = np.min([b.at - b.half for b in piece.boxes], 0)
    high = np.max([b.at + b.half for b in piece.boxes], 0)
    return (low + high) / 2, min(kit.UNIT, 23.9 / float(np.max(high - low) / 2 + .01))


def _hand(middle, size, left):
    """The display settings that hang a model on an arm, its zero being the shoulder joint. The game brings an item in the
    hand to its place with Rx(-90) Ry(180) and a small shift, and mirrors the settings of the left hand; this undoes it."""
    s = -1 if left else 1
    chain = kit._axis("x", -90) @ kit._axis("y", 180)
    want = chain.T @ np.diag([-1., -1., 1.])           # the figure of the game hangs head down
    y = math.asin(max(-1, min(1, want[0][2])))         # the angles of Rx Ry Rz, the order of display settings
    x, z = math.atan2(-want[1][2], want[2][2]), math.atan2(-want[0][1], want[0][0])
    move = want @ middle - np.array([s * 1., 2., -10.])
    return {"rotation": _round((math.degrees(x), s * math.degrees(y), s * math.degrees(z))),
            "translation": _round((s * move[0], move[1], move[2])), "scale": _round([1 / size] * 3)}


def _round(values, n=3):
    return [round(float(v), n) + 0. for v in values]


def model(place, piece, quads, picture):
    """A Minecraft model of a baked piece."""
    middle, size = fit(piece)
    names, faces = {"all": picture}, {}
    for _, uv, _, mat, _, (i, side) in quads:
        if mat:
            names[mat] = "mchosting:" + ROOT + mat
        faces.setdefault(i, {})[side] = {"uv": _round([k * 16 for k in (*uv[0], *uv[2])], 4), "texture": "#" + (mat or "all")}
    out = []
    for i, sides in sorted(faces.items()):
        b = piece.boxes[i]
        at = 8 + (b.at - middle) * size
        e = {"from": _round(at - b.half * size), "to": _round(at + b.half * size)}
        turn = _round(kit.angles(b.m))
        if any(turn):
            e["rotation"] = {"origin": _round(at), **dict(zip("xyz", turn))}
        if b.glow:
            e["light_emission"] = 15
        out.append({**e, "faces": sides})
    show = {}
    if place == "head":
        show = {"head": {"translation": _round(1.6 * (middle - (0, 4, 0))), "scale": _round([1.6 / size] * 3)}}
    elif place in ("arm_r", "arm_l"):
        left = place == "arm_l"
        show = {"thirdperson_%shand" % ("left" if left else "right"): _hand(middle, size, left)}
    return {"textures": {**names, "particle": picture}, "display": show, "elements": out}


def write(folder, names=tuple(SETS)):
    """Everything a set needs, in the layout of the pack. mounts.json tells the plugin where a model on the body belongs:
    its middle in pixels of the skin above the feet and the scale of its display."""
    base = os.path.join(folder, "assets", "mchosting")

    def path(*parts):
        f = os.path.join(base, *parts)
        os.makedirs(os.path.dirname(f), exist_ok=True)
        return f

    def dump(data, *parts):
        with open(path(*parts), "w") as f:
            json.dump(data, f, separators=(",", ":"))
    mounts, used = {}, set()
    for name in names:
        for place, piece in pieces(name).items():
            solid = [kit.Box("black", at, size, np.eye(3)) for at, size in BODY.get(place, ())]
            quads, picture = kit.bake(piece, solid)
            ref = ROOT + name + "_" + place
            picture.save(path("textures", *ref.split("/")) + ".png")
            dump(model(place, piece, quads, "mchosting:" + ref), "models", *(ref + ".json").split("/"))
            dump({"model": {"type": "minecraft:model", "model": "mchosting:" + ref}}, "items", *(ref[5:] + ".json").split("/"))
            used |= {q[3] for q in quads if q[3]}
            if place not in ("head", "arm_r", "arm_l"):
                middle, size = fit(piece)
                mounts[name + "_" + place] = {"middle": _round(middle), "scale": round(.9375 / size, 5)}
        for part, im in zip(("humanoid", "humanoid_leggings"), layers(name)):
            im.save(path("textures", "entity", "equipment", part, "legendy_" + name + ".png"))
        ref = [{"texture": "mchosting:legendy_" + name}]
        dump({"layers": {"humanoid": ref, "humanoid_leggings": ref}}, "equipment", "legendy_" + name + ".json")
    for mat in sorted(used):
        f = path("textures", *(ROOT + mat).split("/")) + ".png"
        if mat in kit.MOVING:
            frames, ticks = kit.MOVING[mat]
            Image.fromarray(np.concatenate(frames)).save(f)
            with open(f + ".mcmeta", "w") as m:
                json.dump({"animation": {"frametime": ticks}}, m)
        else:
            Image.fromarray(kit.paint(mat, 16, 16, "north", 1, np.ones((2, 2)))).save(f)
    dump(mounts, "legendy_zbroje_mounts.json")
    return mounts


if __name__ == "__main__":
    print(len(write(sys.argv[1])), "models on the body,", len(SETS), "sets")
