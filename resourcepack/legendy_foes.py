"""Enemy families of Legends (rebuild 2026-12): creatures of their own for some roles of some regions.

legendy_creatures.py draws every enemy as its region's creature (goblin, mummy, yeti...) carrying the gear of its
role (shield, bow, staff...). This module adds families with a silhouette and an attack of their own, after
Fiq's concept art: a goblin warrior with a round wooden shield, a hooded forest archer, a forest druid, a mossy
stone guardian, the pharaoh's jackal guards, a desert scorpion, sun mages, ice and crystal wolves, crystal knights,
a magma brute, fire spirits, a spectral reaper with sickles and the guardians of the abyss.

Every family is cut into the same six parts as the other enemies (body, head, arm_r, arm_l, leg_r, leg_l), so an
animated enemy never needs more displays. What the parts mean depends on the build (see the plugin's rig.Build):
a wolf's arms are its front legs, a scorpion's head is its tail. FAMILIES must agree with the plugin's Breed table;
the build of every model goes to moby/rigi.txt and a test compares the two.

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
    """A family of models: build in the rig, and either a whole drawing or a gear for the region's creature."""

    def __init__(self, name, build="biped", draw=None, gear=None):
        self.name = name
        self.build = build
        self.draw = draw          # draw(body, region, role): the whole creature with its gear
        self.gear = gear          # gear(body, anchors, metal, accent, gem): only a different gear


# ---- Green Valley: goblins, the forest druid and the stone guardian

def goblin_shield(b, a, metal, accent, gem):
    """Goblin warrior: a round wooden shield with an iron rim and a white V, a notched cleaver, a ragged hood."""
    x, y, z = a.hand
    front = max(a.face, z + 1.6)
    b.part("arm")
    sx, sy = -x - 4.6, y - 3.8
    b.box(sx, sy + 1, front, 8, 7, 1, "f_wood")
    b.box(sx + 1, sy, front, 6, 9, 1, "f_wood")
    for dx, dy, w, h in ((0, 1, .6, 7), (7.4, 1, .6, 7), (1, 0, 6, .6), (1, 8.4, 6, .6)):
        b.box(sx + dx - .05, sy + dy - .05, front - .05, w + .1, h + .1, 1.1, "steel")
    for i in range(4):
        b.box(sx + 1.4 + i * .7, sy + 6.6 - i * 1.4, front + 1, 1.2, 1.6, .3, "c_white")
        b.box(sx + 5.4 - i * .7, sy + 6.6 - i * 1.4, front + 1, 1.2, 1.6, .3, "c_white")
    b.box(sx + 3.4, sy + 3.8, front + 1.1, 1.2, 1.2, .5, "silver")
    b.box(x - .4, y - 1, z - .4, .8, 2.4, .8, "c_brown")
    b.box(x - .5, y + 1.4, z - 1, 1, 5.4, 3.2, "silver")
    b.box(x - .5, y + 1.6, z + 2.2, 1, 4.8, .5, "c_white")
    b.box(x - .55, y + 4.6, z + 1.6, 1.1, .8, .8, "red")
    b.part("head")
    hw, top, z0, z1 = a.head
    b.box(-hw - .4, top - 2.2, z0 - .4, 2 * hw + .8, 2.6, z1 - z0 + .2, "wine")
    b.box(-hw - .2, top + .4, z0 - .1, 2 * hw + .4, 1, z1 - z0 - 1.6, "wine")
    b.box(-1, top + 1.2, z0 - .4, 2, 1, 2, "wine")
    b.box(-hw - .5, top - 6, z0 - .6, 2 * hw + 1, 4, 1.4, "red")
    for i, dx in enumerate((-hw - .5, -1, hw - 1.4)):
        b.box(dx, top - 7.4 - (i % 2), z0 - .6, 1.8, 1.6, 1.2, "red")
    b.part("body")
    b.box(-3.4, a.shoulder[1] - 1.4, -2.4, 6.8, 1.6, 4.8, "c_brown")
    b.box(-1, a.shoulder[1] - 4.4, 2.1, 2, 2, .4, "silver")


def goblin_archer(b, a, metal, accent, gem):
    """Forest archer: a green hood with a leafy cape, a long recurved bow and a quiver of white-fletched arrows."""
    x, y, z = a.hand
    b.part("arm")
    for i, (dz, h) in enumerate(((-.4, 2.4), (.6, 2.4), (1.4, 2.6), (1.8, 2.4), (1.4, 2.6), (.6, 2.4), (-.4, 2.4))):
        b.box(x - .5, y - 8 + i * 2.3, z + dz, 1, h, 1, "f_wood" if i not in (0, 6) else "c_leaf")
    b.box(x - .55, y - 1.2, z + 1.6, 1.1, 2.4, 1.1, "c_leaf")
    b.box(x - .15, y - 7.6, z - .5, .3, 15.6, .3, "c_white")
    b.part("body")
    sy = a.shoulder[1]
    b.box(-3.6, sy - 7, a.back - 1, 7.2, 7.6, 1, "moss")
    for i, dx in enumerate((-3.6, -1.8, 0, 1.8)):
        b.box(dx, sy - 8.4 - (i % 2) * .8, a.back - 1, 1.8, 1.6, 1, "moss")
    b.box(.4, sy - 6, a.back - 2.8, 2.2, 6.4, 1.8, "c_brown")
    for i, dx in enumerate((.5, 1.2, 1.9)):
        b.box(dx, sy + .4, a.back - 2.5 + i * .2, .5, 1.8 + i * .3, .5, "c_white")
    b.box(-3.4, sy - 4.6, -2.2, 6.8, .8, 4.4, "c_brown")
    b.part("head")
    hw, top, z0, z1 = a.head
    b.box(-hw - .5, top - 2.6, z0 - .5, 2 * hw + 1, 3.1, z1 - z0 + .3, "moss")
    b.box(-hw - .5, top - 6.2, z0 - .5, .9, 3.6, z1 - z0 - .4, "moss")
    b.box(hw - .4, top - 6.2, z0 - .5, .9, 3.6, z1 - z0 - .4, "moss")
    b.box(-hw + .4, top + .5, z0, 2 * hw - .8, 1.2, z1 - z0 - 1.4, "moss")
    b.box(-1, top + 1.6, z0 - 1.2, 2, 1.2, 2.4, "moss")
    b.box(-.5, top + 2.6, z0 - 2.2, 1, 1, 1.6, "moss")
    b.box(-hw - .6, top - 1.4, z1 - .6, 2 * hw + 1.2, .9, 1.2, "c_leaf")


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


# ---- Golden Dunes: the pharaoh's jackal guards, the scorpion and the sun mages

def anubis(b, region, role):
    """A jackal-headed guard of the pharaoh: black fur, gold and lapis, a white kilt. Gear by role."""
    b.part("leg", (1.6, 7, 0))
    b.pair(.5, 0, -1.2, 2.2, 7, 2.4, "black")
    b.pair(.4, 1.2, -1.3, 2.4, .8, 2.6, "gold")
    b.pair(.4, 0, -1.3, 2.4, 1, 3.6, "black")
    b.part("body")
    b.box(-3.2, 5, -2.1, 6.4, 3.4, 4.2, "c_cream")
    b.box(-1.1, 3.4, 2.1, 2.2, 4.8, .4, "gold")
    b.box(-.6, 3.8, 2.5, 1.2, 3.6, .2, "lapis")
    b.box(-3, 8.4, -1.8, 6, 5.4, 3.6, "black")
    b.box(-3.4, 8.2, -2, 6.8, .9, 4, "gold")
    b.box(-3.7, 12.6, -2.3, 7.4, 1.6, 4.6, "gold")
    b.box(-3.75, 13, -2.35, 7.5, .5, 4.7, "lapis")
    b.box(-.7, 11.2, 1.85, 1.4, 1.4, .4, "aqua")
    b.box(-3.4, 2.4, -2.8, 6.8, 10.4, .6, "c_sand")
    b.part("head", (0, 14.2, 0))
    b.box(-2.2, 14.2, -2, 4.4, 4, 4, "black")
    b.box(-1.2, 14.4, 2, 2.4, 2, 3, "black")
    b.box(-.6, 15.6, 4.9, 1.2, .8, .4, "night")
    b.pair(.8, 16.8, 1.9, 1.2, .7, .3, "sun")
    b.pair(.8, 18.2, -.8, 1.4, 4, 1.2, "black")
    b.pair(1, 18.6, .4, 1, 3, .3, "gold")
    b.box(-2.7, 14.6, -2.5, 5.4, 3.8, 1, "gold")
    b.pair(2.1, 12.6, -1.8, .9, 5.6, 3.2, "gold")
    for y in (13.6, 15.2, 16.8):
        b.pair(2.15, y, -1.85, .95, .5, 3.3, "lapis")
    b.box(-2.3, 18.2, -2.1, 4.6, .6, 4.2, "gold")
    b.part("arm", (3.9, 13.2, 0))
    b.pair(3.1, 7.8, -.9, 1.7, 5.6, 1.8, "black")
    b.pair(3, 8.4, -1, 1.9, 1.4, 2, "gold")
    b.pair(2.8, 11.8, -1.5, 2.4, 1.8, 3, "gold")
    b.pair(2.85, 12.3, -1.55, 2.5, .5, 3.1, "lapis")
    hx, hy = 3.95, 8.2
    if role == 0:
        # A khopesh in the right hand and a round gold shield with a scarab on the left.
        b.box(hx - .4, hy - 1.4, -.4, .8, 2.4, .8, "lapis")
        b.box(hx - .3, hy + 1, -.4, .6, 4.4, 1, "silver")
        b.box(hx - .3, hy + 4.8, .4, .6, 1.2, 2.4, "silver")
        b.box(hx - .3, hy + 4, 2.6, .6, 1.4, 1, "c_white")
        b.box(-hx - 2.6, hy - 3.4, 1.4, 5.2, 7.2, .8, "gold")
        b.box(-hx - 3.2, hy - 2.4, 1.4, 6.4, 5.2, .8, "gold")
        b.box(-hx - 2.2, hy - 2.6, 2.1, 4.4, 6.4, .3, "lapis")
        b.box(-hx - .9, hy - 1.6, 2.4, 1.8, 3, .4, "aqua")
        b.box(-hx - 1.7, hy - .6, 2.4, 3.4, .6, .4, "aqua")
    elif role == 8:
        # A long spear with a gold head and red ribbons.
        b.box(hx - .4, 1, -.4, .8, 21, .8, "f_wood")
        b.box(hx - .6, 21.4, -.6, 1.2, .8, 1.2, "gold")
        b.box(hx - .7, 22.2, -.5, 1.4, 1.8, 1, "gold")
        b.box(hx - .4, 24, -.3, .8, 1.4, .6, "c_white")
        b.box(hx + .4, 18.2, -.3, .5, 3.4, .4, "red")
        b.box(hx + .4, 17, .1, .5, 1.6, .4, "red")
    else:
        # A was-sceptre glaive: a long staff with a wide crescent blade.
        b.box(hx - .4, 1, -.4, .8, 20, .8, "black")
        b.box(hx - .6, 19.4, -.6, 1.2, .8, 1.2, "gold")
        b.box(hx - .4, 20.2, -1.8, .8, 1.4, 4.6, "gold")
        b.box(hx - .4, 21.6, -2.6, .8, 2.4, 1.2, "gold")
        b.box(hx - .4, 21.6, 2, .8, 3.4, 1.2, "gold")
        b.box(hx - .3, 24.4, 2.2, .6, .9, .8, "c_white")
        b.box(hx - .5, 9, -.5, 1, .8, 1, "lapis")
    b.part("body")
    b.box(-3.5, 9, -2.8, 7, 4, .9, "red")


def scorpion(b, region, role):
    """Desert scorpion: low amber plates, big claws in front and a tail that arches over the back."""
    b.part("body")
    b.box(-3.2, 2, -4.4, 6.4, 3, 8.4, "f_chitin")
    b.box(-3.4, 4.6, -4, 6.8, .8, 7.6, "bronze")
    b.box(-2.6, 2.2, 3.8, 5.2, 2.6, 2.8, "f_chitin")
    b.pair(.5, 3.8, 6.5, 1, .8, .3, "black")
    b.pair(1.7, 3.4, 6.5, .6, .6, .3, "black")
    b.box(-1.6, 2.4, 6.6, 3.2, .8, .4, "bronze")
    b.part("head", (0, 4.4, -4.2))
    b.box(-1.3, 3.6, -7.4, 2.6, 2.4, 3.2, "f_chitin")
    b.box(-1.2, 5.6, -9, 2.4, 2.8, 2.4, "f_chitin")
    b.box(-1.1, 8.2, -9, 2.2, 2.6, 2.2, "f_chitin")
    b.box(-1, 10.4, -8, 2, 2.2, 2.4, "f_chitin")
    b.box(-.9, 11.6, -6, 1.8, 1.8, 2.4, "f_chitin")
    b.box(-1.1, 11.2, -3.8, 2.2, 2.2, 2.2, "gold")
    b.box(-.3, 10.4, -1.8, .6, 1.4, 1.8, "c_white")
    for y, z in ((5.6, -9.1), (8.2, -9.1), (10.4, -8.1)):
        b.box(-1.25, y, z, 2.5, .4, .4, "bronze")
    b.part("arm", (3, 3.6, 4))
    b.pair(2.6, 2.8, 4, 1.6, 1.6, 3.4, "f_chitin")
    b.pair(2.2, 2.2, 7.2, 3, 2.6, 2.8, "f_chitin")
    b.pair(2.2, 2.6, 10, 1.1, 1.8, 2.8, "bronze")
    b.pair(4, 2.4, 10, 1.1, 1.4, 2.2, "bronze")
    b.pair(2.3, 2.7, 12.6, .9, 1.2, .5, "c_white")
    b.part("leg", (3.2, 3.2, 0))
    for z in (-3.2, -.8, 1.6):
        b.pair(3.2, 2.8, z, 3.2, .9, .9, "f_chitin")
        b.pair(5.8, 0, z - .1, 1, 3.4, 1.1, "bronze")


def sun_mage(b, a, metal, accent, gem):
    """Mummy sun mage: a hood of bandages, a blue sash and a little sun burning over the hand."""
    x, y, z = a.hand
    b.part("arm")
    sx, sy, sz = -x - .2, y + 4.4, z + 1
    b.box(sx - 1.6, sy, sz - 1.6, 3.2, 3.2, 3.2, "sun")
    b.box(sx - 1, sy + .6, sz - 2, 2, 2, 4, "gold")
    b.box(sx - 2, sy + .6, sz - 1, 4, 2, 2, "gold")
    b.box(sx - 1, sy - .4, sz - 1, 2, 4, 2, "gold")
    for dx, dy in ((-3.2, 1.2), (2.4, 1.2), (-.4, 4), (-.4, -1.6)):
        b.box(sx + dx, sy + dy, sz - .4, .8, .8, .8, "sun")
    b.box(x - .4, y - 4, z - .4, .8, 13, .8, "gold")
    b.box(x - 1.2, y + 9, z - 1.2, 2.4, 2.4, 2.4, "sun")
    b.box(x - .5, y + 11.4, z - .5, 1, 1, 1, "c_white")
    b.part("head")
    hw, top, z0, z1 = a.head
    b.box(-hw - .5, top - 2.8, z0 - .5, 2 * hw + 1, 3.3, z1 - z0 + .2, "f_bandage")
    b.box(-hw + .2, top + .5, z0, 2 * hw - .4, 1.2, z1 - z0 - 1, "f_bandage")
    b.box(-1, top + 1.7, z0 + .3, 2, 1, 2, "f_bandage")
    b.box(-.7, top - .4, z1 - .2, 1.4, 1.4, .5, "aqua")
    b.part("body")
    sy2 = a.shoulder[1]
    b.box(-1.4, 2, 1.8, 2.8, sy2 - 3, .4, "blue")
    b.box(-1, 4, 2.15, 2, 1.4, .3, "gold")
    b.box(-3.4, sy2 - 1.6, -2.2, 6.8, 1.2, 4.4, "gold")


# ---- Ice and crystals: wolves and knights

def _wolf(b, fur, mane, glow, nose):
    b.part("body")
    b.box(-2.6, 5, -6.2, 5.2, 4.6, 12, fur)
    b.box(-2.9, 4.4, 2.6, 5.8, 5.8, 3.6, fur)
    b.box(-1.6, 4.2, -5, 3.2, 1, 7, "c_white" if fur != "c_lilac" else "frost")
    b.box(-.8, 7.6, -9.6, 1.6, 1.8, 3.6, fur)
    b.box(-.7, 8.6, -12, 1.4, 1.6, 2.6, mane)
    for x, z, h, c in ((-1, 3.4, 4, mane), (.2, 1.6, 3.4, glow), (-1.4, -.4, 3, mane), (.4, -2.4, 3.6, glow),
                       (-.8, -4.4, 2.6, mane), (1.4, 3.8, 2.2, "frost"), (-2.2, 1.2, 2, "frost")):
        b.box(x, 9.4, z, 1.4, h, 1.4, c)
        b.box(x + .35, 9.4 + h, z + .35, .7, h * .4, .7, "c_white")
    b.part("head", (0, 9, 5.4))
    b.box(-1.9, 7.2, 5.4, 3.8, 3.8, 2.6, fur)
    b.box(-2.3, 8, 7.6, 4.6, 3.8, 3.8, fur)
    b.box(-1.4, 8, 11.4, 2.8, 2, 2.8, fur)
    b.box(-.6, 9.3, 14, 1.2, .8, .4, nose)
    b.pair(.8, 10.4, 11.3, 1.2, .6, .3, glow)
    b.pair(.6, 7.6, 12, .5, .6, .5, "tooth")
    b.pair(.9, 11.6, 8, 1.3, 2, 1.1, fur)
    b.pair(1.1, 13.4, 8.2, .8, .8, .7, mane)
    b.box(-.6, 11.8, 7.8, 1.2, 1.6, 1.2, glow)
    b.part("arm", (1.8, 6.4, 4.2))
    b.pair(.9, .6, 3.2, 1.9, 6.4, 2.2, fur)
    b.pair(.8, 0, 3.6, 2.1, .9, 2.7, mane)
    b.part("leg", (1.8, 6.6, -4.4))
    b.pair(.9, 3, -5.8, 2.1, 4, 2.8, fur)
    b.pair(1, .6, -5.2, 1.8, 2.8, 1.9, fur)
    b.pair(.9, 0, -5, 2, .9, 2.6, mane)


def _grow(b, k):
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


def ice_wolf(b, region, role):
    """Ice wolf: white fur with a ridge of ice crystals along the back, glowing cyan eyes."""
    _wolf(b, "f_fur", "ice", "aqua", "black")
    _grow(b, 1.25)


def crystal_wolf(b, region, role):
    """Crystal wolf of the grottoes: a body of lilac crystal with cyan shards along the spine."""
    _wolf(b, "f_crystal", "c_lilac", "aqua", "violet")
    _grow(b, 1.25)


def crystal_knight(b, region, role):
    """Knight in crystal armour: a visor of light, a crest of shards, a crystal shield or glaive."""
    b.part("leg", (1.7, 6, 0))
    b.pair(.4, 0, -1.4, 2.5, 6, 2.8, "silver")
    b.pair(.3, 0, -1.5, 2.7, 1.2, 3.6, "steel")
    b.pair(.6, 3.4, 1.4, 2, 1.2, .5, "f_crystal")
    b.part("body")
    b.box(-3.4, 6, -2.1, 6.8, 7.2, 4.2, "silver")
    b.box(-1.6, 8.4, 2, 3.2, 3.4, .6, "f_crystal")
    b.box(-.8, 9.2, 2.5, 1.6, 1.8, .4, "c_white")
    b.box(-3.6, 6, -2.3, 7.2, 1, 4.6, "steel")
    b.box(-1.6, 3.4, 2, 3.2, 3.6, .4, "c_lilac")
    b.box(-3.6, 3.6, -2.6, 7.2, 9, .6, "violet")
    b.part("arm", (4.2, 12.4, 0))
    b.pair(3.4, 7.2, -1, 1.8, 5.4, 2, "silver")
    b.pair(3.3, 7, -1.1, 2, 1.6, 2.2, "c_lilac")
    b.pair(3, 11.6, -1.7, 2.8, 2, 3.4, "f_crystal")
    b.pair(3.6, 13.6, -.8, 1, 2.4, 1, "aqua")
    b.pair(4.8, 13.4, .2, .8, 1.6, .8, "c_white")
    b.pair(4.4, 13.4, -1.6, .8, 1.2, .8, "c_lilac")
    hx, hy = 4.3, 7.8
    if role == 0:
        b.box(hx - .4, hy - 1.2, -.4, .8, 2, .8, "steel")
        b.box(hx - 1.2, hy + .6, -.6, 2.4, .7, 1.2, "c_lilac")
        b.box(hx - .45, hy + 1.3, -.2, .9, 8.4, 1.2, "f_crystal")
        b.box(hx - .3, hy + 9.7, .05, .6, 1.2, .7, "c_white")
        b.box(-hx - 3, hy - 4.4, 1.6, 4.8, 9.6, .9, "f_crystal")
        b.box(-hx - 2.6, hy - 5.4, 1.6, 4, 1, .9, "f_crystal")
        b.box(-hx - 1.8, hy - 6.2, 1.6, 2.4, .8, .9, "f_crystal")
        b.box(-hx - 3.2, hy + 5, 1.5, 5.2, .7, 1.1, "silver")
        b.box(-hx - 1.3, hy - 2.6, 2.5, 1.6, 6, .4, "c_white")
        b.box(-hx - 2.4, hy + .8, 2.5, 3.8, 1.2, .4, "c_white")
    else:
        b.box(hx - .4, 1.6, -.4, .8, 19, .8, "steel")
        b.box(hx - .7, 20, -.7, 1.4, .8, 1.4, "c_lilac")
        b.box(hx - .5, 20.8, -1, 1, 5, 2.2, "f_crystal")
        b.box(hx - .5, 21.6, 1.2, 1, 3.4, 1.4, "f_crystal")
        b.box(hx - .5, 22.4, 2.6, 1, 1.6, .8, "c_white")
        b.box(hx - .3, 25.8, -.6, .6, 1.2, 1, "c_white")
    b.part("head", (0, 13.2, 0))
    b.box(-2.5, 13.2, -2.4, 5, 5, 4.8, "silver")
    b.box(-1.9, 15.4, 2.4, 3.8, .7, .3, "aqua")
    b.box(-.35, 14, 2.4, .7, 1.6, .3, "aqua")
    b.box(-2.6, 17.6, -2.5, 5.2, .6, 5, "c_lilac")
    b.box(-.5, 18.2, -.9, 1, 3.4, 1.2, "f_crystal")
    b.box(-.4, 18.2, 1, .8, 2.2, .8, "aqua")
    b.box(-.4, 18.2, -2.8, .8, 2.4, .8, "c_lilac")
    b.pair(1.2, 18.2, -.4, .7, 1.6, .7, "aqua")


# ---- Magma Forge: the brute and the fire spirits

def magma_brute(b, region, role):
    """Brute of cooling lava: black rock split by glowing veins, a horned head thrust forward, molten fists."""
    b.part("leg", (2.6, 4.6, 0))
    b.pair(1, 0, -2, 3.4, 4.8, 4, "f_magma")
    b.pair(.8, 0, -2.2, 3.8, 1.2, 4.8, "c_rock")
    b.part("body")
    b.box(-4.4, 4.4, -3, 8.8, 4, 6, "f_magma")
    b.box(-5.4, 8.2, -3.8, 10.8, 5.4, 7.4, "f_magma")
    b.box(-3, 8.8, 3.5, 6, 3.6, .5, "c_magma")
    b.box(-2, 9.6, 3.9, 4, 2, .4, "c_ember")
    for x, h in ((-3.4, 2), (-1, 2.8), (1.6, 2.2)):
        b.box(x, 13.4, -3.4, 1.6, h, 1.6, "c_rock")
        b.box(x + .4, 13.4 + h, -3, .8, .9, .8, "c_ember")
    b.box(-4.6, 4.4, -3.2, 9.2, 1, 6.4, "c_rock")
    b.part("head", (0, 12, 3))
    b.box(-2.8, 10.4, 3, 5.6, 4.6, 4.6, "c_rock")
    b.box(-3, 14, 2.8, 6, 1, 5, "black")
    b.pair(.5, 12.4, 7.55, 1.6, 1, .3, "sun")
    b.box(-2, 10.8, 7.55, 4, 1, .3, "c_magma")
    b.pair(.5, 10.3, 7.4, .7, 1, .5, "tooth")
    b.pair(2.6, 13.2, 4.2, 1.4, 1.4, 1.4, "black")
    b.pair(3.6, 14, 4.4, 1.1, 2.4, 1.1, "black")
    b.pair(3.8, 16.2, 4.5, .7, 1, .7, "c_ember")
    b.part("arm", (6.4, 12, 0))
    b.pair(5, 9, -2.4, 3.6, 4.4, 4.8, "f_magma")
    b.pair(5.2, 5.4, -1.8, 3, 3.8, 3.6, "f_magma")
    b.pair(4.8, .6, -2.8, 4.4, 5, 5.6, "c_magma")
    b.pair(4.6, .6, 2.8, 4.8, 1.6, .5, "c_ember")
    b.pair(4.6, 4.6, -3, 4.8, .9, 6, "c_rock")


def fire_spirit(b, region, role):
    """Living flame: a burning core over a tapering tail of fire, a crown of flames and arms of fire; no legs."""
    b.part("body")
    b.box(-.6, 0, -.6, 1.2, 1.6, 1.2, "sun")
    b.box(-1.2, 1.4, -1, 2.4, 2.2, 2.2, "c_ember")
    b.box(-1.9, 3.4, -1.8, 3.8, 2.6, 3.6, "c_magma")
    b.box(-2.6, 5.8, -2.4, 5.2, 2.6, 4.8, "c_magma")
    b.box(-3.2, 8.2, -2.8, 6.4, 5, 5.6, "c_magma")
    b.box(-2.4, 8.8, 2.7, 4.8, 3.6, .4, "c_ember")
    b.box(-1.2, 9.6, 3, 2.4, 2, .4, "sun")
    for x, y, z, w, h, c in ((2, 3, -.4, 1, 2.4, "c_ember"), (-3, 4.6, .2, 1, 2, "c_ember"),
                             (-.4, 2.4, 1.2, .9, 1.6, "sun"), (1.6, 6, -3, 1, 2.2, "sun")):
        b.box(x, y, z, w, h, w, c)
    for x, y, z in ((-5, 9, 1), (4.2, 6.4, -1.8), (-1.4, 5, 4)):
        b.box(x, y, z, 1.1, 1.1, 1.1, "c_rock")
    b.part("head", (0, 13, 0))
    b.box(-2.6, 13, -2.4, 5.2, 4.4, 4.8, "c_ember")
    b.pair(.5, 14.6, 2.35, 1.3, 1.4, .3, "black")
    b.pair(.8, 15.1, 2.5, .6, .6, .3, "c_white")
    b.box(-1, 13.6, 2.35, 2, .5, .3, "c_magma")
    for x, z, h, c in ((-2.4, -1.6, 3, "c_magma"), (-.9, -1.2, 5.2, "c_ember"), (.7, -1.8, 4, "c_magma"),
                       (1.6, -.2, 2.4, "c_ember"), (-1.6, .6, 2, "c_ember")):
        b.box(x, 17.4, z, 1.4, h, 2.2, c)
        b.box(x + .3, 17.4 + h, z + .4, .8, h * .45, 1.2, "sun")
    b.part("arm", (3.8, 12, 0))
    b.pair(3.2, 7.4, -1, 1.8, 4.8, 2, "c_magma")
    b.pair(3.3, 6, -.8, 1.6, 1.6, 1.6, "c_ember")
    b.pair(3.6, 5.2, -.4, .8, 1, .8, "sun")
    b.pair(4.9, 9.6, -.6, .8, 1.6, .8, "c_ember")
    if role == 2:
        # A staff of obsidian with a burning head.
        b.box(3.6, .6, .4, .9, 17, .9, "black")
        b.box(3.1, 17.4, -.1, 1.9, 1.9, 1.9, "c_ember")
        b.box(3.4, 19.2, .2, 1.3, 2.2, 1.3, "sun")
    else:
        # A fireball over the left hand.
        b.box(-6, 8, .2, 3, 3, 3, "c_ember")
        b.box(-5.6, 8.4, -.2, 2.2, 2.2, 3.8, "sun")
        b.box(-5.2, 11, .8, 1.4, 1.6, 1.4, "c_magma")


# ---- Astral Ruins: the reaper and the guardians of the abyss

def reaper(b, region, role):
    """Spectral reaper: a tall pointed hood with a glowing face, tattered robes and two long violet sickles."""
    b.part("leg", (1.4, 6, 0))
    b.pair(.4, 0, -1, 2, 6, 2, "night")
    b.pair(.3, 1.6, -1.1, 2.2, .6, 2.2, "violet")
    b.pair(.3, 3.6, -1.1, 2.2, .6, 2.2, "violet")
    b.pair(.3, 0, -1.1, 2.2, .9, 3, "black")
    b.part("body")
    b.box(-2.8, 6, -1.9, 5.6, 7.4, 3.8, "violet")
    b.box(-3, 7, -2.1, 6, .9, 4.2, "c_brown")
    b.box(-.5, 7.1, 2.1, 1, .8, .3, "c_lilac")
    b.box(-1.2, 8.6, 2, 2.4, 4.4, .3, "night")
    b.box(-3.4, 3, -2.9, 6.8, 10.6, .8, "f_void")
    for i, dx in enumerate((-3.4, -1.7, 0, 1.7)):
        b.box(dx, 1.2 + (i % 2) * 1, -2.9, 1.7, 1.8, .8, "f_void")
    b.box(-3, 3.2, -2.2, 6, 3, 4.4, "f_void")
    b.pair(1.2, 1.8, -2.2, 1.8, 1.4, 4.4, "f_void")
    b.part("head", (0, 13.4, 0))
    b.box(-2.7, 13.4, -2.7, 5.4, 5, 5.4, "violet")
    b.box(-1.9, 13.6, 2.6, 3.8, 3.4, .3, "black")
    b.pair(.5, 15.4, 2.8, 1, .6, .3, "c_pink")
    b.pair(.65, 15.55, 2.95, .5, .3, .3, "c_white")
    b.box(-2.2, 18.2, -2.4, 4.4, 1.4, 4, "violet")
    b.box(-1.5, 19.4, -2.6, 3, 1.4, 3, "violet")
    b.box(-.9, 20.6, -3.2, 1.8, 1.4, 2.2, "violet")
    b.box(-.5, 21.8, -3.8, 1, 1, 1.6, "violet")
    b.box(-2.9, 17.6, 2.2, 5.8, .8, 1, "night")
    b.pair(2.4, 13, -2.8, .8, 5, 5.2, "night")
    b.part("arm", (3.6, 13, 0))
    b.pair(2.8, 12, -1.4, 2.2, 1.8, 2.8, "night")
    b.pair(2.8, 6.6, -.8, 1.6, 5.6, 1.6, "violet")
    b.pair(2.7, 8.4, -.9, 1.8, .6, 1.8, "night")
    b.pair(2.7, 6.2, -.9, 1.8, 1, 1.8, "c_brown")
    # The sickle: a short grip in the fist and a curved blade reaching forward and down.
    b.pair(3.15, 4.2, -.4, .8, 3, .8, "night")
    b.pair(3.2, 3.6, -1, .7, .9, 5.4, "c_lilac")
    b.pair(3.2, 1.4, 3.8, .7, 2.4, 1.2, "c_lilac")
    b.pair(3.2, .4, 2.6, .7, 1.2, 1.4, "c_pink")
    b.pair(3.25, 4.5, 4.4, .6, .5, .4, "c_white")


def abyss_guardian(b, region, role):
    """Guardian of the abyss: a broad void knight with horns, a slit of light and a violet cape."""
    b.part("leg", (2, 6, 0))
    b.pair(.6, 0, -1.6, 2.8, 6, 3.2, "black")
    b.pair(.5, 0, -1.7, 3, 1.2, 4.2, "night")
    b.pair(1.2, 3.4, 1.6, 1.6, 1.6, .6, "c_lilac")
    b.part("body")
    b.box(-4, 6, -2.4, 8, 7.4, 4.8, "night")
    b.box(-4.2, 4.4, -2.6, 8.4, 2, 5.2, "black")
    b.box(-1.3, 8.4, 2.4, 2.6, 2.6, .4, "c_lilac")
    b.box(-.6, 9.1, 2.8, 1.2, 1.2, .3, "c_white")
    b.box(-4.2, 6, -2.6, 8.4, .8, 5.2, "gold")
    b.box(-3.6, 2.6, -3.3, 7.2, 10.4, .8, "violet")
    b.box(-3.2, 1.4, -3.3, 2, 1.2, .8, "violet")
    b.box(1.2, 1.4, -3.3, 2, 1.2, .8, "violet")
    b.part("arm", (5, 12.4, 0))
    b.pair(4.1, 7, -1.2, 2.2, 5.6, 2.4, "black")
    b.pair(4, 6.6, -1.4, 2.4, 1.6, 2.8, "violet")
    b.pair(3.6, 11.6, -2.4, 3.6, 2.4, 4.8, "night")
    b.pair(4.8, 14, -1, 1.1, 2.2, 1.1, "c_lilac")
    b.pair(5.6, 13.4, .6, .8, 1.4, .8, "violet")
    hx, hy = 5.2, 7.6
    if role == 0:
        b.box(hx - .4, hy - 1.2, -.4, .8, 2, .8, "gold")
        b.box(hx - 1.3, hy + .6, -.6, 2.6, .7, 1.2, "night")
        b.box(hx - .5, hy + 1.3, -.2, 1, 9.4, 1.4, "f_void")
        b.box(hx - .3, hy + 10.7, .1, .6, 1.4, .8, "c_lilac")
        b.box(-hx - 3.2, hy - 5, 1.8, 5.4, 11, 1, "black")
        b.box(-hx - 2.8, hy - 4.6, 2.7, 4.6, 10.2, .3, "f_void")
        b.box(-hx - 1.2, hy - 1.6, 2.9, 1.4, 4.4, .4, "c_lilac")
        b.box(-hx - 2.2, hy + 1.6, 2.9, 3.4, 1.2, .4, "c_lilac")
    else:
        b.box(hx - .45, 1, -.45, .9, 21, .9, "black")
        b.box(hx - .7, 21.6, -.7, 1.4, 1, 1.4, "gold")
        b.box(hx - .5, 22.2, -1.4, 1, 1.6, 5, "f_void")
        b.box(hx - .5, 23.4, 2.6, 1, 3, 1.4, "f_void")
        b.box(hx - .5, 23.6, -2.4, 1, 2.2, 1.2, "f_void")
        b.box(hx - .3, 26.2, 2.8, .6, 1, 1, "c_lilac")
    b.part("head", (0, 13.4, 0))
    b.box(-2.5, 13.4, -2.5, 5, 5, 5, "black")
    b.box(-1.7, 15.6, 2.45, 3.4, .6, .3, "aqua")
    b.box(-.3, 14.2, 2.45, .6, 1.8, .3, "aqua")
    b.pair(2.2, 16.4, -1, 1.2, 1.4, 1.4, "night")
    b.pair(3, 17.4, -.8, 1, 2.4, 1, "c_lilac")
    b.pair(3.2, 19.6, -.6, .6, 1, .6, "c_white")
    b.box(-2.7, 18.2, -2.7, 5.4, .6, 5.4, "night")


# ---- Coral Reef, Mushroom Forest, Bamboo Grove and Storm Isles: a heavy of their own

def coral_crab(b, region, role):
    """Coral crab: a wide shell grown over with coral, one huge crushing claw and one small one, eyes on stalks."""
    b.part("body")
    b.box(-5, 2.4, -3.6, 10, 3.6, 7.2, "c_coral")
    b.box(-4.4, 6, -3, 8.8, 1.2, 6, "c_coral")
    b.box(-4.6, 1.8, -3.2, 9.2, .8, 6.4, "c_pink")
    b.box(-3.6, 2.6, 3.5, 7.2, 2.4, .4, "c_pink")
    b.box(-1.6, 2.9, 3.85, 3.2, .6, .3, "black")
    for x, z, h, c in ((-3, -1.6, 2.4, "c_teal"), (-1.6, -2.4, 3.4, "c_coral"), (1.4, -1, 2, "c_pink"),
                       (2.6, -2.2, 3, "c_teal"), (-.2, .6, 1.6, "c_cloud")):
        b.box(x, 7.2, z, 1.2, h, 1.2, c)
        b.box(x - .6, 7.2 + h * .6, z + .1, 2.4, .7, 1, c)
    b.part("head", (0, 6, 3))
    b.pair(1, 5.6, 2.6, .8, 3, .8, "c_coral")
    b.pair(.8, 8.6, 2.4, 1.2, 1.2, 1.2, "c_white")
    b.pair(1.1, 8.9, 3.5, .6, .6, .3, "black")
    b.part("arm", (5, 4, 3))
    # The right claw is the big one.
    b.box(4.6, 3.2, 2.4, 2, 2, 3, "c_coral")
    b.box(4, 2.4, 5.2, 4.4, 3.8, 3.6, "c_coral")
    b.box(4.2, 2.8, 8.8, 1.6, 2.6, 3.2, "c_shell")
    b.box(6.6, 2.4, 8.8, 1.6, 1.8, 2.4, "c_shell")
    b.box(4.4, 3, 11.8, 1.2, 1.6, .6, "c_white")
    b.box(-6.2, 3.2, 2.4, 1.6, 1.6, 2.6, "c_coral")
    b.box(-6.6, 2.8, 4.8, 2.6, 2.4, 2.4, "c_coral")
    b.box(-6.5, 3, 7.2, .9, 1.6, 1.8, "c_shell")
    b.box(-5, 2.9, 7.2, .9, 1.2, 1.4, "c_shell")
    b.part("leg", (4.6, 3.6, -.4))
    for z in (-3, -1.2, .6):
        b.pair(4.6, 3, z, 2.8, .9, .9, "c_coral")
        b.pair(7, 0, z - .1, 1, 3.6, 1.1, "c_pink")
    _grow(b, 1.35)


def mushroom_giant(b, region, role):
    """Mushroom giant: a thick stalk with a scowl, a huge spotted cap, mossy fists that slam spores out."""
    b.part("leg", (2.4, 4, 0))
    b.pair(.8, 0, -2, 3.2, 4.4, 4, "c_cream")
    b.pair(.6, 0, -2.2, 3.6, 1, 4.6, "f_moss")
    b.part("body")
    b.box(-4, 4, -3.2, 8, 8, 6.4, "c_cream")
    b.box(-3, 4.6, 3.1, 6, 4, .4, "c_shell")
    b.box(-4.2, 4, -3.4, 8.4, 1.2, 6.8, "f_moss")
    b.part("head", (0, 12, 0))
    b.box(-3.6, 12, -3, 7.2, 3.4, 6.2, "c_cream")
    b.pair(.7, 13.4, 3.15, 1.6, 1.1, .3, "black")
    b.pair(1.1, 13.7, 3.3, .6, .5, .3, "c_lime")
    b.box(-2.2, 14.6, 3.15, 4.4, .6, .3, "c_brown")
    b.box(-1.4, 12.6, 3.15, 2.8, .5, .3, "c_brown")
    b.box(-8, 15.2, -8, 16, 1, 16, "c_pink")
    b.box(-8.6, 16.2, -8.6, 17.2, 3.2, 17.2, "red")
    b.box(-7, 19.4, -7, 14, 2, 14, "red")
    b.box(-4.4, 21.4, -4.4, 8.8, 1.4, 8.8, "red")
    for x, z, w in ((-7.4, 3.6, 2.4), (4, 5, 2), (5, -5.6, 2.6), (-5.4, -6, 2), (-1.4, -.8, 2.6), (1.6, 2.6, 1.6)):
        b.box(x, 19.3 if abs(x) > 4.5 or abs(z) > 4.5 else 22.7, z, w, .4, w, "c_white")
    for x in (-6.4, -1.2, 4):
        b.box(x, 16.8, 8.55, 2.2, 1.8, .4, "c_white")
        b.box(x + .4, 16.6, -8.95, 2.2, 1.8, .4, "c_white")
    b.part("arm", (5, 11.4, 0))
    b.pair(4, 7.4, -1.6, 2.4, 4.6, 3.2, "c_cream")
    b.pair(3.6, 2.6, -2.2, 3.4, 4.8, 4.4, "f_moss")
    b.pair(3.8, 2.4, 2.2, 3, 1.4, .4, "c_lime")


def bamboo_warden(b, region, role):
    """Bamboo warden: a panda monk in a red and gold robe swinging a long bamboo staff."""
    b.part("leg", (1.9, 5, 0))
    b.pair(.6, 0, -1.6, 2.6, 5, 3.2, "black")
    b.part("body")
    b.box(-3.8, 4.6, -2.6, 7.6, 7.4, 5.2, "c_white")
    b.box(-3.9, 4.4, -2.7, 7.8, 3.4, 5.4, "red")
    b.box(-4, 7.6, -2.8, 8, 1, 5.6, "gold")
    b.box(-.8, 7.4, 2.8, 1.6, 1.4, .3, "c_leaf")
    b.box(1.4, 8.6, -2.8, 1.6, 3.4, 5.6, "red")
    b.part("head", (0, 12, 0))
    b.box(-3, 12, -2.6, 6, 5, 5.2, "c_white")
    b.pair(.6, 13.6, 2.55, 1.8, 1.8, .3, "black")
    b.pair(1.2, 14.2, 2.7, .6, .6, .3, "c_white")
    b.box(-1.2, 12.4, 2.55, 2.4, 1.2, 1, "c_white")
    b.box(-.5, 13.2, 3.5, 1, .6, .3, "black")
    b.pair(2, 16.6, -.6, 1.6, 1.6, 1.2, "black")
    b.box(-3.1, 16.4, -2.7, 6.2, .5, 5.4, "red")
    b.part("arm", (4.4, 11.4, 0))
    b.pair(3.6, 6.6, -1.2, 2, 5.4, 2.4, "black")
    b.pair(3.4, 9.4, -1.4, 2.4, 2, 2.8, "red")
    # A long bamboo staff in the right hand, swept round in a wide arc.
    for i in range(6):
        b.box(4.2, .4 + i * 3.4, -.1, 1.2, 3.2, 1.2, "c_leaf")
        b.box(4.1, .4 + i * 3.4 + 3.1, -.2, 1.4, .4, 1.4, "moss")
    b.box(4, 20.6, -.3, 1.6, 1.4, 1.6, "gold")
    b.box(4.5, 22, .2, .6, 1.6, .6, "red")
    b.box(5.4, 17, .1, 2, .5, 1, "c_leaf")


def storm_griffin(b, region, role):
    """Storm griffin: an eagle's head and wings on a cloud-grey lion's body, crackling with lightning."""
    b.part("body")
    b.box(-2.8, 5, -6, 5.6, 4.6, 11, "c_storm")
    b.box(-3, 4.6, 2.4, 6, 5.6, 3.6, "c_cloud")
    b.box(-1.6, 4.2, -5, 3.2, 1, 7, "c_cloud")
    b.box(-.8, 7.6, -9, 1.6, 1.6, 3, "c_storm")
    b.box(-1, 7, -11, 2, 2.4, 2, "sun")
    b.pair(2.6, 8.6, -3.4, 1, 3.6, 6, "c_cloud")
    b.pair(3.4, 10.2, -4.6, 4.2, 1, 6.4, "c_cloud")
    b.pair(5.6, 9.2, -6.6, 2.2, .9, 4.4, "c_storm")
    b.pair(3.6, 11, -2.6, 1.4, .6, 3, "sun")
    b.part("head", (0, 9, 5.6))
    b.box(-1.8, 7.4, 5.4, 3.6, 3.6, 2.4, "c_cloud")
    b.box(-2, 8.6, 7.4, 4, 3.8, 3.4, "c_cloud")
    b.box(-.9, 9, 10.8, 1.8, 1.8, 1.8, "gold")
    b.box(-.6, 8.4, 12.4, 1.2, 1.2, .8, "gold")
    b.pair(.7, 10.8, 10.75, 1.1, .7, .3, "sun")
    b.pair(.6, 12.4, 7.6, 1, 1.6, 1.8, "c_storm")
    b.box(-.5, 12.4, 7.2, 1, 2, 1, "sun")
    b.part("arm", (1.8, 6.4, 4.2))
    b.pair(.9, 1, 3.2, 1.8, 6, 2.2, "c_cloud")
    b.pair(.7, 0, 3.4, 2.2, 1, 3, "gold")
    b.part("leg", (1.8, 6.6, -4.2))
    b.pair(.9, 3, -5.6, 2.1, 4, 2.8, "c_storm")
    b.pair(1, .6, -5, 1.8, 2.8, 1.9, "c_storm")
    b.pair(.9, 0, -5, 2, .9, 2.6, "black")
    _grow(b, 1.2)


FAMILIES = {
    0: Family("goblin_warrior", gear=goblin_shield),
    1: Family("forest_archer", gear=goblin_archer),
    2: Family("druid", draw=druid),
    9: Family("stone_guardian", draw=stone_guardian),
    10: Family("anubis", draw=anubis),
    12: Family("sun_mage", gear=sun_mage),
    13: Family("scorpion", build="scorpion", draw=scorpion),
    17: Family("sun_mage", gear=sun_mage),
    18: Family("anubis", draw=anubis),
    19: Family("anubis", draw=anubis),
    28: Family("ice_wolf", build="quadruped", draw=ice_wolf),
    39: Family("coral_crab", build="scorpion", draw=coral_crab),
    49: Family("mushroom_giant", draw=mushroom_giant),
    52: Family("fire_spirit", build="floater", draw=fire_spirit),
    55: Family("magma_brute", draw=magma_brute),
    57: Family("fire_spirit", build="floater", draw=fire_spirit),
    69: Family("bamboo_warden", draw=bamboo_warden),
    70: Family("crystal_knight", draw=crystal_knight),
    78: Family("crystal_wolf", build="quadruped", draw=crystal_wolf),
    79: Family("crystal_knight", draw=crystal_knight),
    88: Family("storm_griffin", build="quadruped", draw=storm_griffin),
    90: Family("abyss_guardian", draw=abyss_guardian),
    93: Family("reaper", draw=reaper),
    99: Family("abyss_guardian", draw=abyss_guardian),
}


def build(g):
    """Pattern textures; the models themselves are written by legendy_creatures.foes (called by legendy.bosses)."""
    for name, image in textures().items():
        g.save(image, "textures", "item", "legendy", name + ".png")
