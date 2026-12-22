"""The druid and the stone guardian of the Green Valley, the pattern textures they use, and the build of every enemy
that is not built like a man (see the plugin's rig.Build): a wolf's arms are its front legs, a scorpion's head is its
tail, a floater has no legs. FAMILIES must agree with the plugin's Breed table; the build of every model goes to
moby/rigi.txt and a test compares the two.

Coordinates as in legendy_creatures: x and z centred, y from the feet, the face looks towards +z.
Colours named f_* are pattern textures (stone, bark, fur...) mapped one texel per model unit.
"""

import random

from PIL import Image

# ---------------------------------------------------------------- pattern textures


def _tile(name, seed, paint):
    rng = random.Random(seed)
    image = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), tuple(max(0, min(255, int(v))) for v in paint(x, y, rng)))
    return image


def _hex(value):
    return tuple(bytes.fromhex(value))


def _mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def _scale(c, k):
    return tuple(v * k for v in c)


def textures():
    """The pattern tiles: name -> 16x16 picture."""
    out = {}

    def stone(x, y, rng):
        base = _hex("8a8a86")
        row = y // 4
        joint = y % 4 == 3 or (x + (4 if row % 2 else 0)) % 8 == 7
        c = _scale(base, rng.uniform(.88, 1.08))
        if joint:
            c = _scale(base, .62)
        if (x * 7 + y * 3) % 23 == 0:
            c = _hex("5b8a3c")
        return c
    out["f_stone"] = _tile("f_stone", 11, stone)

    def moss(x, y, rng):
        c = _mix(_hex("4f7d2e"), _hex("7fae45"), rng.random())
        if rng.random() < .08:
            c = _hex("a8d83f")
        return c
    out["f_moss"] = _tile("f_moss", 12, moss)

    def bark(x, y, rng):
        c = _scale(_hex("6e4426"), rng.uniform(.9, 1.05))
        if x % 4 == 0:
            c = _scale(_hex("6e4426"), .7)
        return c
    out["f_bark"] = _tile("f_bark", 13, bark)

    def robe(x, y, rng):
        c = _hex("ded3b4") if (x + y) % 2 else _hex("d0c4a2")
        if y in (14, 15):
            c = _hex("5f8f3a")
        if rng.random() < .05:
            c = _hex("7aa64a")
        return c
    out["f_robe"] = _tile("f_robe", 14, robe)

    def fur(x, y, rng):
        c = _scale(_hex("eef3ff"), rng.uniform(.95, 1.02))
        if (x + 2 * y) % 7 == 0:
            c = _hex("d6e0f2")
        return c
    out["f_fur"] = _tile("f_fur", 15, fur)

    def crystal(x, y, rng):
        t = ((x + y) % 16) / 16
        c = _mix(_hex("7fe8ff"), _hex("c9a6ff"), t)
        if x == y or x + y == 15:
            c = _hex("f4fdff")
        return _scale(c, rng.uniform(.94, 1.04))
    out["f_crystal"] = _tile("f_crystal", 16, crystal)

    import math

    def magma(x, y, rng):
        c = _scale(_hex("3a2f33"), rng.uniform(.88, 1.08))
        crack = abs(y - (7 + 3 * math.sin(x * .7))) < .9 or y > 8 and abs(x - (4 + 2 * math.sin(y * .9))) < .7
        if crack or abs(x - 12 - 2 * math.sin(y * .5)) < .6 and y < 6:
            c = _hex("ff8a1e") if (x + y) % 3 else _hex("ffd04a")
        return c
    out["f_magma"] = _tile("f_magma", 17, magma)

    def chitin(x, y, rng):
        c = _scale(_hex("c98a3a"), rng.uniform(.92, 1.06))
        if y % 5 == 4:
            c = _hex("6b3d1a")
        if x in (0, 15):
            c = _scale(c, .8)
        return c
    out["f_chitin"] = _tile("f_chitin", 18, chitin)

    def void(x, y, rng):
        c = _scale(_hex("2a1b4a"), rng.uniform(.85, 1.1))
        if rng.random() < .04:
            c = _hex("d9c2ff")
        return c
    out["f_void"] = _tile("f_void", 19, void)

    def bandage(x, y, rng):
        c = _scale(_hex("e8dcbc"), rng.uniform(.92, 1.04))
        if (y + x // 5) % 4 == 0:
            c = _hex("b8a67e")
        return c
    out["f_bandage"] = _tile("f_bandage", 20, bandage)

    def wood(x, y, rng):
        c = _scale(_hex("8a5a2e"), rng.uniform(.9, 1.06))
        if x % 5 == 4:
            c = _hex("4e3018")
        return c
    out["f_wood"] = _tile("f_wood", 21, wood)
    return out


# ---------------------------------------------------------------- families

class Family:
    """A family of models: its build in the rig, and its drawing when the region's file does not have it."""

    def __init__(self, name, build="biped", draw=None):
        self.name = name
        self.build = build
        self.draw = draw          # draw(body, region, role): the whole creature with its gear


# ---- Green Valley: the forest druid and the stone guardian (the goblins are in legendy_goblins.py)

def druid(b, region, role):
    """Forest shaman: tall, a leafy robe to the floor, antlers through the hood and a living staff."""
    b.part("leg", (1.6, 5, 0))
    b.pair(.5, 0, -1.4, 2.2, 4.6, 2.6, "f_bark")
    b.pair(.4, 0, -1.2, 2.4, 1, 3.6, "c_brown")
    b.part("body")
    b.box(-3.8, 1.6, -2.8, 7.6, 3.6, 5.6, "f_robe")
    b.box(-3.4, 5.2, -2.4, 6.8, 4, 4.8, "f_robe")
    for i, dx in enumerate((-3.8, -2, -.2, 1.6)):
        b.box(dx, .9 + (i % 2) * .5, -2.8, 2.2, .9, 5.6, "c_leaf")
    b.box(-3, 9.2, -2, 6, 6, 4, "f_robe")
    b.box(-3.2, 9.2, -2.2, 6.4, 1, 4.4, "c_brown")
    b.box(-.5, 9.4, 2.2, 1, 1, .4, "gold")
    b.pair(.6, 2, 2.4, 1.4, 13, .5, "c_leaf")
    b.box(-2.6, 14.8, -2.4, 5.2, .9, 4.8, "moss")
    for x, z in ((-3, 1.6), (2.2, 1.4), (-2.6, -1.8), (2, -2)):
        b.box(x, 15.4, z, .9, .9, .9, "c_pink")
        b.box(x + .2, 15.7, z + .2, .5, .5, .9, "sun")
    b.part("arm", (3.9, 14.6, 0))
    b.pair(3, 8.6, -1.4, 2, 6.2, 2.8, "f_robe")
    b.pair(2.8, 8, -1.6, 2.4, 1.2, 3.2, "c_leaf")
    b.pair(3.3, 6.8, -.6, 1.4, 1.3, 1.4, "c_cream")
    # The staff in the right hand: a twisted branch with leaves and a glowing seed.
    b.box(3.5, 1.2, .2, 1, 19, 1, "f_bark")
    b.box(3.3, 4, .1, 1.4, .8, 1.2, "c_leaf")
    b.box(3.3, 12, .1, 1.4, .8, 1.2, "c_leaf")
    b.box(2.6, 20, .2, 1, 2.6, 1, "f_bark")
    b.box(4.4, 20, .2, 1, 3, 1, "f_bark")
    b.box(3.3, 20.6, -.1, 1.4, 1.8, 1.6, "c_lime")
    for dx, dy in ((1.6, 22.4), (5, 22.6), (2.2, 23.2), (4.6, 23.6)):
        b.box(dx, dy, .1, 1.4, .7, 1.2, "c_leaf")
    # A seed of light in the open left hand.
    b.box(-4.6, 7.8, .8, 1.4, 1.4, 1.4, "c_lime")
    b.box(-4.3, 9.4, 1.1, .8, .8, .8, "sun")
    b.part("head", (0, 15.4, 0))
    b.box(-2.3, 15.4, -1.9, 4.6, 4.6, 4.2, "c_cream")
    b.pair(.5, 17.4, 2.3, 1.2, .6, .3, "c_lime")
    b.box(-.4, 16.4, 2.3, .8, 1.4, .4, "c_shell")
    b.box(-1.8, 13.6, 2, 3.6, 2.6, 1, "c_white")
    b.box(-1, 12.6, 2.2, 2, 1.2, .8, "c_white")
    b.box(-2.9, 19.4, -2.6, 5.8, 1.6, 5.2, "moss")
    b.pair(2.3, 15.2, -2.6, .7, 4.4, 5.2, "moss")
    b.box(-2.9, 15.2, -2.7, 5.8, 4.4, .8, "moss")
    b.box(-2.5, 20.8, -1.4, 5, .8, 3, "c_leaf")
    b.pair(1.2, 20.8, -.4, .8, 3.2, .8, "c_brown")
    b.pair(1.9, 23, -.4, 2.2, .7, .8, "c_brown")
    b.pair(3.4, 23.6, -.4, .7, 2.2, .7, "c_brown")
    b.pair(1.4, 23.6, -.4, .6, 1.8, .7, "c_brown")
    b.pair(2.6, 22, -.4, .6, 1.6, .6, "c_brown")
    b.pair(3.6, 25.6, -.3, .7, .7, .7, "c_lime")


def stone_guardian(b, region, role):
    """A mossy stone guardian: broad shoulders over a narrow waist, a head low and forward, huge fists."""
    b.part("leg", (3, 5, 0))
    b.pair(1.2, 0, -2.4, 3.8, 5.4, 4.8, "f_stone")
    b.pair(1, 0, -2.6, 4.2, 1.2, 5.8, "steel")
    b.part("body")
    b.box(-4.4, 5, -3, 8.8, 4.4, 6, "f_stone")
    b.box(-4.6, 5, -3.2, 9.2, 1.4, 6.4, "c_brown")
    b.box(-.9, 5.2, 3.2, 1.8, 1, .4, "gold")
    b.box(-6.4, 9, -4, 12.8, 6.4, 8, "f_stone")
    b.box(-1.6, 10.4, 3.9, 3.2, 3.2, .5, "steel")
    b.box(-1, 11, 4.2, 2, 2, .4, "aqua")
    b.box(-5, 15.4, -3.6, 5.4, .8, 4.6, "f_moss")
    b.box(1.2, 15.4, -3.2, 3.4, .6, 3, "f_moss")
    for x, z, h in ((-3.6, -4.4, 2.2), (-.6, -4.8, 3.2), (2.4, -4.2, 2)):
        b.box(x, 13, z, 2, h, 1.4, "f_stone")
    b.part("head", (0, 13.4, 2.6))
    b.box(-3.2, 11.6, 3, 6.4, 5.4, 5.6, "f_stone")
    b.box(-3.5, 15.8, 2.8, 7, 1.4, 6.1, "steel")
    b.pair(.6, 13.8, 8.55, 2.4, 1.3, .3, "sun")
    b.pair(1.2, 14, 8.75, 1.2, .8, .3, "c_white")
    b.box(-2, 12.2, 8.55, 4, .7, .3, "black")
    b.box(-.9, 15.9, 8.85, 1.8, .9, .3, "aqua")
    b.box(-2.4, 17.2, 3.6, 4.8, .7, 4.4, "f_moss")
    b.box(-1, 17.9, 4.4, 2, .5, 2, "c_lime")
    b.part("arm", (7.4, 14, 0))
    b.pair(6, 12, -3.4, 5.2, 4.6, 6.8, "f_stone")
    b.pair(6.6, 16.6, -2.4, 3.6, .7, 4.2, "f_moss")
    b.pair(6.8, 8, -2.2, 3.6, 4, 4.4, "f_stone")
    b.pair(5.8, 1, -3.8, 6.6, 7, 7.6, "f_stone")
    b.pair(5.6, 1, 3.8, 7, 2.6, .6, "steel")
    b.pair(5.6, 7.6, -4, 7, .7, 8, "f_moss")


def grow(b, k):
    """Makes everything drawn so far k times bigger around the feet (models are drawn in units of a small creature)."""
    for part in b.parts:
        for key in ("from", "to"):
            x, y, z = part[key]
            part[key] = [round(8 + (x - 8) * k, 3), round(y * k, 3), round(8 + (z - 8) * k, 3)]
        for face in part["faces"].values():
            if not face["texture"].startswith("#f_"):
                continue
            u0, v0, u1, v1 = face["uv"]
            face["uv"] = [u0, v0, min(16, round(u0 + (u1 - u0) * k, 2)), min(16, round(v0 + (v1 - v0) * k, 2))]
    b.pivots = {name: tuple(v * k for v in pivot) for name, pivot in b.pivots.items()}


FAMILIES = {
    2: Family("druid", draw=druid),
    9: Family("stone_guardian", draw=stone_guardian),
    13: Family("scorpion", build="scorpion"),
    28: Family("ice_wolf", build="quadruped"),
    32: Family("jellyfish", build="floater"),
    39: Family("coral_crab", build="scorpion"),
    48: Family("moss_boar", build="quadruped"),
    52: Family("fire_spirit", build="floater"),
    57: Family("fire_spirit", build="floater"),
    58: Family("hell_hound", build="quadruped"),
    68: Family("jade_tiger", build="quadruped"),
    72: Family("prism", build="floater"),
    73: Family("crystal_spider", build="scorpion"),
    78: Family("crystal_wolf", build="quadruped"),
    82: Family("cloud", build="floater"),
    84: Family("cloud", build="floater"),
    88: Family("storm_griffin", build="quadruped"),
    90: Family("abyss_guardian"),
    93: Family("reaper"),
    95: Family("abyss_guardian"),
    98: Family("star_panther", build="quadruped"),
    99: Family("abyss_guardian"),
}


def build(g):
    """Pattern textures; the models themselves are written by legendy_creatures.foes (called by legendy.bosses)."""
    for name, image in textures().items():
        g.save(image, "textures", "item", "legendy", name + ".png")
