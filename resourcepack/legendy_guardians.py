"""The four monumental guardians on the Colosseum bastions (Legends 2026-12 rebuild).

Kamienny Kolos, Król Trolli, Lodowy Tytan and Władca Magmy, each ~25 blocks tall. Every guardian is a handful of
item displays that the plugin moves separately (Guardians.java, GuardianIdle.java): legs, torso, head, both arms,
the weapon and a glow layer (core, cracks, lava) whose models swap to make the energy pulse.

Design coordinates: one guardian space per guardian, feet on y = 0, face towards +z, +x is the guardian's left
(ItemDisplay turns models by 180 degrees). One unit is 1/16 block at display scale 1; the plugin scales the whole
guardian by SCALE (8: one unit is half a block). Each part is written around its joint (JOINTS, the same numbers
as GuardianIdle.java), so every model stays within 24 units of its joint.
"""
import math
import random
import zlib

from legendy_aurelion import Kit, write, _rgb, _mix

NS = "mchosting:item/legendy/guardian/"

# Joints in guardian space; keep in step with GuardianIdle.java.
JOINTS = {
    "kolos": dict(legs=(0, 17, 0), torso=(0, 20, 0), head=(0, 37, 1), arm_l=(15, 34, 0), arm_r=(-14, 32, 0),
                  hand=(0, 0, 0)),
    "troll": dict(legs=(0, 14, 0), torso=(0, 16, -1), head=(0, 32, 6), arm_l=(14, 28, 1), arm_r=(-14, 28, 1),
                  hand=(-1, -18, 4)),
    "tytan": dict(legs=(0, 16, 0), torso=(0, 19, 0), head=(0, 37, 1), arm_l=(15, 34, 0), arm_r=(-15, 34, 0),
                  hand=(-1, -21, 3)),
    "magma": dict(legs=(0, 16, 0), torso=(0, 19, 0), head=(0, 37, 1), arm_l=(14, 34, 0), arm_r=(-14, 34, 0),
                  hand=(-1, -21, 3)),
}


# ---------------------------------------------------------------------------------------------- textures

def _tile(base, seed, dark=None, light=None, size=16, alpha=255, bricks=False, cracks=0, speckle=.08, glow=False,
          veins=None):
    from PIL import Image
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    b = _rgb(base)
    d = _rgb(dark) if dark else _mix(b, (0, 0, 0), .4)
    l = _rgb(light) if light else _mix(b, (255, 255, 255), .3)
    for y in range(size):
        for x in range(size):
            c = b
            if bricks:
                row = y // 5
                bx = (x + (4 if row % 2 else 0)) % 8
                if y % 5 == 4 or bx == 7:
                    c = _mix(b, d, .55)
                elif y % 5 == 0 or bx == 0:
                    c = _mix(b, l, .35)
            if glow:
                r = math.hypot(x - 7.5, y - 7.5) / 10.6
                c = _mix(l, b, min(1, r * 1.3))
            n = rng.uniform(-speckle, speckle)
            c = _mix(c, (255, 255, 255) if n > 0 else (0, 0, 0), abs(n))
            img.putpixel((x, y), c + (alpha,))
    if cracks:
        vc = _rgb(veins) if veins else d
        for _ in range(cracks):
            x, y = rng.randrange(size), rng.randrange(size)
            for _ in range(rng.randrange(5, 11)):
                img.putpixel((x % size, y % size), vc + (alpha,))
                x += rng.choice((-1, 0, 1))
                y += rng.choice((0, 1, 1))
    return img


def _strands(top, bottom, seed, size=16):
    from PIL import Image
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    t, b = _rgb(top), _rgb(bottom)
    for x in range(size):
        k = .85 + .3 * rng.random()
        for y in range(size):
            c = _mix(t, b, y / (size - 1))
            img.putpixel((x, y), tuple(min(255, int(v * k)) for v in c) + (255,))
    return img


TEXTURES = {
    # Kamienny Kolos
    "stone": lambda: _tile("b8ad95", 1, "6f6656", "e6dcc4", bricks=True, cracks=2),
    "stone_dark": lambda: _tile("8c8371", 2, "4f483c", "b8ad95", bricks=True, cracks=3),
    "stone_smooth": lambda: _tile("cfc4aa", 3, "8c8371", "efe6d0", speckle=.05),
    "moss": lambda: _tile("4f8a2e", 4, "2f5a1c", "8cc85a", speckle=.18),
    "moss_hang": lambda: _strands("5f9a36", "2f5a1c", 5),
    "emerald": lambda: _tile("2fe0a0", 6, "0f8a5f", "d8fff0", glow=True, speckle=.03),
    "emerald_hot": lambda: _tile("7ffff0", 7, "2fe0a0", "ffffff", glow=True, speckle=.02),
    "gold": lambda: _tile("f6c453", 8, "a87a22", "fff2b8", speckle=.06),
    # Król Trolli
    "troll": lambda: _tile("6f9a4a", 9, "3f6a2a", "9cc472", speckle=.12, cracks=1),
    "troll_dark": lambda: _tile("4f7a34", 10, "2f4f1e", "7fa45a", speckle=.12),
    "fur": lambda: _strands("8a6a46", "4f3a24", 11),
    "fur_light": lambda: _strands("c8b08a", "8a6a46", 12),
    "iron": lambda: _tile("9aa4b0", 13, "5a6470", "e0e8f0", speckle=.05),
    "iron_dark": lambda: _tile("5a6470", 14, "343a44", "9aa4b0", speckle=.06),
    "leather": lambda: _tile("7a4e2a", 15, "4a2e16", "a87a4a", speckle=.08),
    "wood": lambda: _strands("8a5a2e", "6a4020", 16),
    "tusk": lambda: _tile("f3ead2", 17, "b9ab86", "ffffff", speckle=.04),
    "eye_yellow": lambda: _tile("ffd84a", 18, "c08a10", "fffbd0", glow=True, speckle=.02),
    "eye_yellow_hot": lambda: _tile("fff2a0", 19, "ffd84a", "ffffff", glow=True, speckle=.02),
    "rune": lambda: _tile("7fff6a", 20, "2f9a2a", "f0fff0", glow=True, speckle=.02),
    "rune_hot": lambda: _tile("d0ffc0", 21, "7fff6a", "ffffff", glow=True, speckle=.02),
    # Lodowy Tytan
    "ice": lambda: _tile("8fd8ff", 22, "3f8ad0", "e8faff", alpha=170, speckle=.06, cracks=2, veins="ffffff"),
    "ice_deep": lambda: _tile("4f9ad8", 23, "2a5aa0", "9fd8ff", alpha=200, speckle=.05, cracks=1, veins="c8f0ff"),
    "frost": lambda: _tile("e8f6ff", 24, "a8c8e0", "ffffff", speckle=.05),
    "glacier": lambda: _tile("5a6a84", 25, "343e52", "8a9ab4", bricks=True, cracks=2, veins="8fd8ff"),
    "glacier_dark": lambda: _tile("3e4a62", 26, "222a3a", "5a6a84", bricks=True, cracks=2, veins="8fd8ff"),
    "eye_blue": lambda: _tile("5fd0ff", 27, "1a6ad0", "f0ffff", glow=True, speckle=.02),
    "eye_blue_hot": lambda: _tile("c0f4ff", 28, "5fd0ff", "ffffff", glow=True, speckle=.02),
    # Władca Magmy
    "obsidian": lambda: _tile("2a1e3a", 29, "140c1e", "4a3a62", speckle=.1, cracks=2, veins="5a2a7a"),
    "obsidian_edge": lambda: _tile("4a3a62", 30, "2a1e3a", "7a64a0", speckle=.06),
    "basalt": lambda: _tile("3a3436", 31, "1e1a1c", "5a5254", bricks=True, cracks=2, veins="ff7a1a"),
    "lava": lambda: _tile("ff7a1a", 32, "c03a0a", "ffe14d", glow=True, speckle=.04),
    "lava_hot": lambda: _tile("ffd23a", 33, "ff7a1a", "fffbe0", glow=True, speckle=.03),
    "horn": lambda: _tile("2e2630", 34, "141014", "5a4a5a", speckle=.06),
    "horn_tip": lambda: _tile("c8a870", 35, "8a6a40", "f0e0b0", speckle=.05),
}


# ---------------------------------------------------------------------------------------------- helpers

class Body:
    """All parts of one guardian, each a Kit centred on its joint."""

    def __init__(self, name):
        self.name = name
        self.j = JOINTS[name]
        self.kits = {}

    def kit(self, part):
        if part not in self.kits:
            if part == "weapon":
                arm = self.j["arm_r"]
                h = self.j["hand"]
                pivot = (arm[0] + h[0], arm[1] + h[1], arm[2] + h[2])
            elif part.startswith("glow"):
                pivot = self.j["torso"]
            elif part.startswith("head"):
                pivot = self.j["head"]
            else:
                pivot = self.j[part]
            self.kits[part] = Kit(NS, zlib.crc32((self.name + part).encode()), centre=tuple(-v for v in pivot))
        return self.kits[part]

    def b(self, part, tex, a, b, **kw):
        return self.kit(part).box(tex, a, b, **kw)

    def p(self, part, tex, a, b, **kw):
        """A pair mirrored across x = 0 (both halves in the same part)."""
        return self.kit(part).pair(tex, a, b, **kw)

    def models(self):
        return {part: k.model() for part, k in self.kits.items()}


def rocks(body, part, tex, x0, x1, y0, y1, z0, z1, seed, step=3.0, bulge=.8):
    """A blocky mass with uneven bumps on its sides, like carved and weathered stone."""
    rng = random.Random(seed)
    body.b(part, tex, (x0, y0, z0), (x1, y1, z1))
    y = y0
    while y < y1 - .5:
        h = min(step, y1 - y)
        for side in (-1, 1):
            if rng.random() < .55:
                w = rng.uniform(.4, bulge)
                if side < 0:
                    body.b(part, tex, (x0 - w, y + .2, z0 + rng.uniform(0, 1.5)), (x0, y + h - .2, z1 - rng.uniform(0, 1.5)))
                else:
                    body.b(part, tex, (x1, y + .2, z0 + rng.uniform(0, 1.5)), (x1 + w, y + h - .2, z1 - rng.uniform(0, 1.5)))
        if rng.random() < .6:
            w = rng.uniform(.4, bulge)
            body.b(part, tex, (x0 + rng.uniform(0, 1.5), y + .2, z1), (x1 - rng.uniform(0, 1.5), y + h - .2, z1 + w))
        y += h


def hang(body, part, tex, x, y, z, length, width=1.2, depth=.6):
    """A strand of hanging moss, icicle or fur: a narrowing chain downwards."""
    steps = max(2, int(length / 1.5))
    for i in range(steps):
        f = i / steps
        w = width * (1 - f * .6)
        body.b(part, tex, (x - w / 2, y - (i + 1) * length / steps, z - depth / 2), (x + w / 2, y - i * length / steps, z + depth / 2))


def crystal(body, part, tex, x, y, z, h, w, lean=0, tip=None):
    """A tall pointed crystal: a stack of shrinking boxes, optionally leaning (22.5 steps)."""
    n = 4
    for i in range(n):
        f = i / n
        ww = w * (1 - f * .7)
        rot = ("z", lean, (x, y, z)) if lean else None
        body.b(part, tex if i < n - 1 or not tip else tip, (x - ww / 2, y + h * f, z - ww / 2),
               (x + ww / 2, y + h * (f + 1 / n), z + ww / 2), rot=rot)


# ---------------------------------------------------------------------------------------------- the guardians

def kolos():
    """Kamienny Kolos: a weathered sandstone giant with asymmetric boulder shoulders, moss and emerald cracks."""
    g = Body("kolos")
    # legs and hips
    for s in (1, -1):
        rocks(g, "legs", "stone_dark", s * 2.5 if s > 0 else -10.5, s * 10.5 if s > 0 else -2.5, 3, 16, -4.5, 5, 11 + s)
        g.b("legs", "stone", (s * 1.5 if s > 0 else -12, 0, -6), (s * 12 if s > 0 else -1.5, 3.5, 8.5))
        g.b("legs", "stone_smooth", (s * 2.5 if s > 0 else -11, 3.4, 6.4), (s * 11 if s > 0 else -2.5, 4.4, 8.6))
        g.b("legs", "stone", (s * 3 if s > 0 else -10, 8, 5), (s * 10 if s > 0 else -3, 11, 6.2))
        g.b("legs", "moss", (s * 2 if s > 0 else -11.4, 3.4, -6), (s * 6 if s > 0 else -7.4, 4.2, 2))
    g.b("legs", "stone", (-12, 14, -6), (12, 20, 6.5))
    g.b("legs", "gold", (-12.3, 17.4, -6.3), (12.3, 18.4, 6.8))
    g.b("legs", "stone_dark", (-3.5, 9, 4.5), (3.5, 15, 6.8))
    # torso: a stacked block chest with a sun emblem around the core
    rocks(g, "torso", "stone", -12, 12, 20, 37, -7, 7.5, 21, step=4)
    g.b("torso", "stone_dark", (-10, 19.5, -6), (10, 24, 7))
    g.b("torso", "stone_smooth", (-8, 26, 7.4), (8, 35, 8.6))
    g.b("torso", "gold", (-5, 29, 8.4), (5, 33, 9.2))
    for i in range(8):
        a = i * math.pi / 4
        x, y = 6.5 * math.cos(a), 31 + 6.5 * math.sin(a)
        g.b("torso", "gold", (x - 1, y - 1, 8.4), (x + 1, y + 1, 9.4), rot=("z", 45))
    g.b("torso", "stone_dark", (-13, 34, -6.5), (13, 38, 7.5))
    g.b("torso", "moss", (-12, 37.6, -6), (4, 38.6, 6))
    hang(g, "torso", "moss_hang", -9, 37.5, 7.7, 6)
    hang(g, "torso", "moss_hang", -6, 37.5, 7.9, 4)
    hang(g, "torso", "moss_hang", 9, 34, 7.7, 5)
    # glow: core and emerald cracks on the chest (models swap to pulse)
    for hot in (False, True):
        part = "glow_hot" if hot else "glow"
        tex = "emerald_hot" if hot else "emerald"
        grow = .4 if hot else 0
        g.b(part, tex, (-3 - grow, 28 - grow, 8.9), (3 + grow, 34 + grow, 10 + grow), light=15)
        g.b(part, tex, (-2 - grow, 27 - grow, 9.2), (2 + grow, 35 + grow, 9.8 + grow), light=15)
        for (x0, y0, x1, y1) in ((-11, 24, -7, 24.6), (-7.4, 24, -6.8, 28), (8, 21, 8.6, 26), (8.6, 25.4, 11, 26),
                                 (-4, 21, -3.4, 25), (3.5, 35, 4.1, 37.5)):
            g.b(part, tex, (x0, y0, 7.6), (x1, y1, 8.9), light=15)
    # head: small heavy head with a brow and emerald eyes
    g.b("head", "stone", (-5, 37, -4), (5, 46, 5))
    g.b("head", "stone_dark", (-5.6, 43, -4.5), (5.6, 46.6, 5.6))
    g.b("head", "stone_smooth", (-3, 38, 5), (3, 43, 6))
    g.b("head", "stone_dark", (-4.6, 41.6, 4.8), (4.6, 43, 6.4))
    g.p("head", "emerald", (1.2, 40, 5.4), (3.6, 41.4, 6.2), light=15)
    g.b("head", "moss", (-5.6, 46.4, -4.5), (2, 47.4, 4))
    g.b("head", "gold", (-1, 46, 5.2), (1, 49, 6))
    # arms: the left shoulder is a huge boulder, the right a smaller cut block; big blocky fists
    rocks(g, "arm_l", "stone", 11, 23, 28, 42, -7, 7, 31, step=3.5, bulge=1.2)
    g.b("arm_l", "moss", (11, 41.6, -7), (23, 42.8, 6))
    hang(g, "arm_l", "moss_hang", 22, 41, 4, 7)
    hang(g, "arm_l", "moss_hang", 23.3, 40, 0, 9)
    rocks(g, "arm_l", "stone_dark", 13, 21, 19, 29, -4.5, 4.5, 32)
    rocks(g, "arm_l", "stone", 12, 22, 11, 20, -5.5, 5.5, 33, bulge=1)
    g.b("arm_l", "gold", (11.6, 18, -5.8), (22.4, 19.4, 5.8))
    g.b("arm_l", "emerald", (21.9, 12, -1), (22.6, 17, -.4), light=15)
    rocks(g, "arm_r", "stone", -21, -10, 28, 38, -6, 6, 34, step=3.5)
    g.b("arm_r", "moss", (-21, 37.6, -6), (-14, 38.6, 3))
    rocks(g, "arm_r", "stone_dark", -19.5, -12.5, 19, 29, -4, 4, 35)
    rocks(g, "arm_r", "stone", -20.5, -11.5, 11, 20, -5, 5, 36, bulge=1)
    g.b("arm_r", "gold", (-21, 18, -5.4), (-11, 19.4, 5.4))
    g.b("arm_r", "emerald", (-21.1, 21, 1), (-20.4, 26, 1.6), light=15)
    for part, x0, x1 in (("arm_l", 12.5, 21.5), ("arm_r", -20, -12)):
        for i in range(4):
            x = x0 + (x1 - x0) * (i + .5) / 4
            g.b(part, "stone_dark", (x - 1, 10.2, 3), (x + 1, 12.4, 6.2))
    return g


def troll():
    """Król Trolli: a hunched green giant with tusks, a fur mantle, iron pauldrons and a spiked club."""
    g = Body("troll")
    for s in (1, -1):
        x0, x1 = (2, 10) if s > 0 else (-10, -2)
        g.b("legs", "troll", (x0, 2, -4), (x1, 10, 4.5))
        g.b("legs", "troll_dark", (x0 - .5, 0, -5), (x1 + .5, 3, 8))
        for i in range(3):
            x = x0 + 1 + i * 2.6
            g.b("legs", "tusk", (x, 0, 8), (x + 1.4, 1.4, 9.4))
        g.b("legs", "fur", (x0 - .6, 8, -5), (x1 + .6, 13, 5.5))
        g.b("legs", "leather", (x0 - .7, 5, -4.6), (x1 + .7, 6.2, 5))
    g.b("legs", "leather", (-11, 11, -6), (11, 16, 6))
    for i in range(7):
        x = -10 + i * 3.1
        g.b("legs", "fur", (x, 7 + (i % 2) * 1.5, 5.4), (x + 2.6, 13, 6.6))
        g.b("legs", "fur", (x, 7.5 + (i % 3), -6.6), (x + 2.6, 13, -5.4))
    g.b("legs", "iron", (-2, 12, 6), (2, 15.5, 7.2))
    # torso: big belly, leaning forward
    g.b("torso", "troll", (-12, 15, -7), (12, 28, 7))
    g.b("torso", "troll", (-11, 22, -5), (11, 32, 9))
    g.b("torso", "troll_dark", (-9, 15.5, 6.8), (9, 24, 9.6))
    g.b("torso", "troll_dark", (-13, 26, -9), (13, 34, 3))
    g.b("torso", "leather", (-12.4, 20, -7.4), (12.4, 21.6, 9.8))
    g.b("torso", "iron", (-2, 19.6, 9.6), (2, 22, 10.4))
    # fur mantle over the back and shoulders
    g.b("torso", "fur", (-14, 30, -10), (14, 35, 4))
    g.b("torso", "fur_light", (-13, 33.6, -9), (13, 36, 3))
    for i in range(9):
        x = -13 + i * 3.1
        g.b("torso", "fur", (x, 25 - (i % 3) * 1.5, -10.4), (x + 2.8, 31, -9.2))
    # amulet with a glowing rune (the glow layer)
    g.b("torso", "leather", (-5, 28, 8.4), (5, 29, 9.4))
    g.b("torso", "tusk", (-1.5, 24.4, 9.2), (1.5, 28, 10))
    for hot in (False, True):
        part = "glow_hot" if hot else "glow"
        tex = "rune_hot" if hot else "rune"
        grow = .3 if hot else 0
        g.b(part, tex, (-1 - grow, 25 - grow, 9.9), (1 + grow, 27.4 + grow, 10.6 + grow), light=15)
        g.b(part, tex, (-3 - grow, 31 - grow, 2.8), (3 + grow, 32 + grow, 4.6), light=15)
    # head: low and forward, big nose, heavy jaw with two great tusks, pointed ears, iron crown
    g.b("head", "troll", (-7, 29, 1), (7, 40, 13))
    g.b("head", "troll_dark", (-7.6, 37, 2), (7.6, 40.4, 13.6))
    g.b("head", "troll_dark", (-6, 35.6, 12.8), (6, 37.4, 14.4))
    g.b("head", "troll", (-2.2, 31.6, 13), (2.2, 36, 16.4))
    g.b("head", "troll_dark", (-1.8, 31.4, 15.6), (1.8, 33.4, 17))
    g.b("head", "troll", (-7.4, 26.4, 3), (7.4, 31.5, 14.4))
    g.b("head", "leather", (-5, 30.6, 14.3), (5, 31.4, 14.6))
    g.p("head", "tusk", (3.6, 29.6, 13.4), (5.6, 33.4, 15.2))
    g.p("head", "tusk", (3.9, 33.4, 13.8), (5.3, 35.6, 15))
    g.p("head", "tusk", (4.2, 35.6, 13.4), (5, 37, 14.4))
    g.p("head", "coal" if False else "troll_dark", (1.6, 34.4, 12.9), (4.8, 36.4, 13.3))
    g.p("head", "eye_yellow", (2, 34.8, 13.1), (4.2, 36, 13.8), light=15)
    g.p("head", "troll", (7, 33, 5), (11.4, 36, 7.4), rot=("z", -22.5))
    g.p("head", "troll_dark", (10.6, 34.6, 5.4), (13.4, 35.8, 7), rot=("z", -22.5))
    g.b("head", "fur", (-7, 39.6, 1), (7, 41.4, 11))
    g.b("head", "iron", (-5.6, 40.6, 2.4), (5.6, 42.2, 10))
    for i in range(5):
        x = -4.4 + i * 2.2
        g.b("head", "iron" if i % 2 else "gold", (x - .6, 42.2, 7.6), (x + .6, 44 + (i % 2) * 1.2 + (1.6 if i == 2 else 0), 9))
    for i in range(6):
        hang(g, "head", "fur", -6 + i * 2.4, 29.6, 2, 3 + (i % 2) * 2, width=2.2, depth=1.4)
    # arms: long, hanging forward, iron pauldrons with spikes
    for part, s in (("arm_l", 1), ("arm_r", -1)):
        def X(a, b):
            return (a, b) if s > 0 else (-b, -a)
        x0, x1 = X(9, 19)
        g.b(part, "iron", (x0, 28, -6), (x1, 34, 7))
        g.b(part, "iron_dark", (x0 - .4, 27.4, -6.4), (x1 + .4, 28.4, 7.4))
        for i in range(3):
            x = x0 + 2 + i * 3
            g.b(part, "iron", (x - .6, 34, -.6 - i), (x + .6, 37, .6 - i))
        a0, a1 = X(11, 18)
        g.b(part, "troll", (a0, 18, -3.4), (a1, 28, 4))
        g.b(part, "leather", (a0 - .3, 19, -3.7), (a1 + .3, 21, 4.3))
        f0, f1 = X(10.5, 18.5)
        g.b(part, "troll", (f0, 9, -3), (f1, 19, 5))
        g.b(part, "iron_dark", (f0 - .4, 13, -3.4), (f1 + .4, 16, 5.4))
        h0, h1 = X(10, 19)
        g.b(part, "troll_dark", (h0, 5, -2), (h1, 10, 7))
        for i in range(3):
            x = h0 + 1.5 + i * 2.8
            g.b(part, "tusk", (x, 5, 7), (x + 1, 6.2, 8))
    # club: a long knotted trunk from the right fist down to a fat iron-banded head resting on the ground
    w = g
    for i in range(9):
        y = 12 - i * 1.2
        z = 5 + i * .55
        r = 1.1 + i * .1
        w.b("weapon", "wood", (-15 - r, y - 1.3, z - r), (-15 + r, y, z + r))
    w.b("weapon", "wood", (-19.5, 0, 7), (-10.5, 7, 16))
    w.b("weapon", "wood", (-19, 1, 6.4), (-11, 6, 16.6))
    w.b("weapon", "iron_dark", (-19.9, 5.4, 6.6), (-10.1, 6.6, 16.4))
    w.b("weapon", "iron_dark", (-19.9, 1.2, 6.6), (-10.1, 2.4, 16.4))
    for (x, y, z) in ((-20.2, 3.8, 9), (-20.2, 3.8, 13.6), (-9.8, 3.8, 9.4), (-9.8, 3.8, 13.4), (-15, 7.4, 11.5),
                      (-12, 7.2, 9), (-18, 7.2, 14), (-15, 3.8, 16.9), (-12.4, 3.8, 16.9), (-17.6, 3.8, 16.9)):
        w.b("weapon", "iron", (x - .7, y - .7, z - .7), (x + .7, y + .7, z + .7))
    w.b("weapon", "leather", (-16.4, 10.6, 3.6), (-13.6, 13.2, 6.6))
    return g


def tytan():
    """Lodowy Tytan: a glacier-stone titan grown with translucent ice crystals, crystal crown and an ice hammer."""
    g = Body("tytan")
    for s in (1, -1):
        x0, x1 = (2.5, 11) if s > 0 else (-11, -2.5)
        rocks(g, "legs", "glacier_dark", x0, x1, 3, 15, -5, 5, 41 + s)
        g.b("legs", "glacier", (x0 - 1, 0, -6), (x1 + 1, 3.6, 8))
        g.b("legs", "frost", (x0 - 1.2, 3.4, -6.2), (x1 + 1.2, 4.2, 8.2))
        hang(g, "legs", "ice", x0 + 2, 15, 5.4, 4)
        hang(g, "legs", "ice", x1 - 2, 15, 5.4, 3)
        crystal(g, "legs", "ice", (x0 + x1) / 2 + s * 4, 1, -3, 7, 3, lean=s * -22.5)
    g.b("legs", "glacier", (-12, 13, -6), (12, 19.5, 6.5))
    g.b("legs", "frost", (-12.4, 18.6, -6.4), (12.4, 19.6, 6.9))
    g.b("legs", "glacier_dark", (-4, 8, 4), (4, 14, 7))
    # torso: armoured slabs with a carved meander and frost on top
    rocks(g, "torso", "glacier", -12.5, 12.5, 19, 37, -7, 7.5, 51, step=4)
    g.b("torso", "glacier_dark", (-9, 24, 7.4), (9, 33, 8.6))
    g.b("torso", "frost", (-6, 26, 8.4), (6, 31, 9.2))
    g.b("torso", "glacier_dark", (-3, 27.4, 9), (3, 29.6, 9.8))
    g.b("torso", "frost", (-13.4, 35, -7.5), (13.4, 37.6, 8))
    for i in range(8):
        hang(g, "torso", "ice", -12 + i * 3.4, 35, 8.2, 2.5 + (i * 3) % 4)
    for x, z, h, lean in ((-9, -4, 5.5, 22.5), (-5, -6, 6.8, 0), (0, -5.5, 5, 0), (5, -6, 6.8, -22.5), (9, -4, 5, -22.5)):
        crystal(g, "torso", "ice", x, 36, z, h, 3.4, lean=lean)
    # glow: a frozen heart of blue light
    for hot in (False, True):
        part = "glow_hot" if hot else "glow"
        tex = "eye_blue_hot" if hot else "eye_blue"
        grow = .4 if hot else 0
        g.b(part, tex, (-1.6 - grow, 27.6 - grow, 9.6), (1.6 + grow, 29.4 + grow, 10.4 + grow), light=15)
        for (x0, y0, x1, y1) in ((-10, 22, -9.4, 27), (-9.4, 26.4, -6, 27), (7, 20, 7.6, 24.6), (7.6, 24, 10.6, 24.6)):
            g.b(part, tex, (x0, y0, 7.6), (x1, y1, 8.9), light=15)
    # head: bearded with a crown of crystals
    g.b("head", "glacier", (-5, 37, -4), (5, 46, 5))
    g.b("head", "glacier_dark", (-5.6, 43.6, -4.6), (5.6, 46, 5.6))
    g.b("head", "glacier_dark", (-4.6, 41.6, 4.8), (4.6, 43, 6.2))
    g.p("head", "eye_blue", (1.2, 40.2, 5.1), (3.6, 41.4, 5.9), light=15)
    g.b("head", "frost", (-4.6, 35, 4.8), (4.6, 40, 6.2))
    for i in range(6):
        x = -4 + i * 1.6
        hang(g, "head", "frost", x, 36, 6, 5 + (i % 3) * 2.2, width=1.6, depth=1)
    g.b("head", "frost", (-5.4, 45.6, -4.4), (5.4, 46.6, 5.4))
    for x, z, h, lean in ((-4, 3.6, 5, 22.5), (0, 4, 7, 0), (4, 3.6, 5, -22.5), (-3, -2, 4, 22.5), (3, -2, 4, -22.5),
                          (0, -3, 5, 0)):
        crystal(g, "head", "ice", x, 46, z, h, 2.2, lean=lean)
    # arms: glacier shoulders crowned with crystal clusters
    for part, s in (("arm_l", 1), ("arm_r", -1)):
        def X(a, b):
            return (a, b) if s > 0 else (-b, -a)
        x0, x1 = X(11, 22)
        rocks(g, part, "glacier", x0, x1, 28, 40, -6.5, 6.5, 61 + s, step=3.5, bulge=1)
        g.b(part, "frost", (x0 - .3, 39.6, -6.6), (x1 + .3, 40.8, 6.6))
        for i, (dx, dz, h) in enumerate(((2, -3, 9), (5, 1, 12), (8, -2, 7), (4, 4, 6))):
            cx = x0 + dx if s > 0 else x1 - dx
            crystal(g, part, "ice", cx, 40.4, dz, h, 3, lean=-s * 22.5 if i % 2 else 0)
        a0, a1 = X(12.5, 20.5)
        rocks(g, part, "glacier_dark", a0, a1, 19, 29, -4, 4, 63 + s)
        hang(g, part, "ice", (a0 + a1) / 2, 28, 4.3, 4)
        f0, f1 = X(11.5, 21.5)
        rocks(g, part, "glacier", f0, f1, 10, 20, -5, 5, 65 + s, bulge=1)
        g.b(part, "frost", (f0 - .3, 18, -5.3), (f1 + .3, 19.4, 5.3))
    # hammer: a long handle in the right hand, its head a block of solid ice resting on the ground
    w = g
    w.b("weapon", "glacier_dark", (-16.6, 9, 3), (-14.4, 20, 5.2))
    w.b("weapon", "frost", (-17, 18.6, 2.6), (-14, 19.6, 5.6))
    w.b("weapon", "frost", (-17, 12, 2.6), (-14, 13, 5.6))
    w.b("weapon", "ice_deep", (-21, 0, -1), (-10, 10, 9.5))
    w.b("weapon", "ice", (-21.8, .6, -1.8), (-9.2, 9.4, 10.3))
    w.b("weapon", "frost", (-22.1, 4, -2.1), (-8.9, 5.6, 10.6))
    w.b("weapon", "frost", (-21.4, 9.8, -1.4), (-9.6, 10.6, 9.9))
    crystal(w, "weapon", "ice", -10.4, 10, 8.6, 4, 2, lean=-22.5)
    crystal(w, "weapon", "ice", -20.4, 10, -.6, 5, 2.4, lean=22.5)
    crystal(w, "weapon", "ice", -19.6, 10, 8.4, 3.4, 1.8, lean=22.5)
    return g


def magma():
    """Władca Magmy: obsidian plate armour split by glowing lava, great curved horns and a flaming sword."""
    g = Body("magma")
    for s in (1, -1):
        x0, x1 = (2.5, 10.5) if s > 0 else (-10.5, -2.5)
        g.b("legs", "basalt", (x0, 3, -4.5), (x1, 15, 5))
        g.b("legs", "obsidian", (x0 - .6, 9, -5), (x1 + .6, 12, 6.2))
        g.b("legs", "obsidian_edge", (x0 - .8, 11.6, -5.2), (x1 + .8, 12.4, 6.4))
        g.b("legs", "obsidian", (x0 - 1, 0, -6), (x1 + 1, 4, 8.4))
        g.b("legs", "obsidian_edge", (x0 - 1, 3.6, 7.6), (x1 + 1, 4.4, 8.6))
        g.b("legs", "lava", (x0 + 2, 5, 5), (x0 + 2.6, 9, 5.4), light=15)
        g.b("legs", "lava", (x1 - 3, 12.6, 5), (x1 - 2.4, 15, 5.4), light=15)
    g.b("legs", "obsidian", (-12, 13, -6), (12, 19.5, 6.5))
    g.b("legs", "obsidian_edge", (-12.4, 18.8, -6.4), (12.4, 19.7, 6.9))
    for i in range(5):
        x = -10 + i * 4.4
        g.b("legs", "obsidian", (x, 7, 6.6), (x + 3.6, 13, 7.6))
    # torso: plates with lava seams
    g.b("torso", "basalt", (-11.5, 19, -6.5), (11.5, 36, 7))
    g.b("torso", "obsidian", (-12.5, 25, -7.5), (12.5, 36, 8))
    g.b("torso", "obsidian", (-10, 19.5, -7), (10, 25, 7.6))
    g.b("torso", "obsidian_edge", (-8, 27, 7.8), (8, 34, 8.8))
    g.b("torso", "obsidian", (-6, 28, 8.6), (6, 33, 9.4))
    g.b("torso", "obsidian_edge", (-13, 35, -7.5), (13, 37.5, 8.5))
    for i in range(6):
        g.b("torso", "obsidian_edge", (-11 + i * 4, 37.4, -6), (-9 + i * 4, 39 + (i % 2), 5))
    for hot in (False, True):
        part = "glow_hot" if hot else "glow"
        tex = "lava_hot" if hot else "lava"
        grow = .35 if hot else 0
        # a burning diamond heart with rays of molten seams
        g.b(part, tex, (-2.2 - grow, 28.3 - grow, 9.2), (2.2 + grow, 32.7 + grow, 10 + grow), rot=("z", 45), light=15)
        g.b(part, "lava_hot", (-1, 29.5, 9.9), (1, 31.5, 10.4 + grow), rot=("z", 45), light=15)
        for (x0, y0, x1, y1) in ((-12.6, 26, -12, 33), (12, 27, 12.6, 31), (-10, 21, -3, 21.6), (4, 23, 10, 23.6),
                                 (-9, 33.4, -1, 34), (-4, 19.6, -3.4, 23)):
            g.b(part, tex, (x0, y0, 7.9), (x1, y1, 8.6), light=15)
    # head: horned helm with a burning visor
    g.b("head", "obsidian", (-5, 37, -4), (5, 46, 5.4))
    g.b("head", "obsidian_edge", (-5.4, 44.6, -4.4), (5.4, 46.4, 5.8))
    g.b("head", "obsidian", (-1, 37, 5.2), (1, 44, 6.4))
    g.p("head", "lava", (1.2, 40.6, 5.3), (4, 41.6, 6), light=15)
    g.b("head", "basalt", (-4, 37, 5.2), (4, 39.6, 6.2))
    horn = [(5, 43, 1), (8, 45, 0), (10.6, 48, -1), (11.6, 51.5, -2), (11, 54.5, -3), (9.6, 56.6, -2.6)]
    for i in range(len(horn) - 1):
        p, q = horn[i], horn[i + 1]
        th = 2.8 - i * .4
        for t in (0, .33, .66):
            at = [p[k] + (q[k] - p[k]) * t for k in range(3)]
            g.p("head", "horn" if i < 4 else "horn_tip", (at[0] - th / 2, at[1] - th / 2, at[2] - th / 2),
                (at[0] + th / 2, at[1] + th / 2, at[2] + th / 2))
    g.b("head", "obsidian_edge", (-.7, 46, -2), (.7, 49, 4))
    # arms: spiked pauldrons, gauntlets
    for part, s in (("arm_l", 1), ("arm_r", -1)):
        def X(a, b):
            return (a, b) if s > 0 else (-b, -a)
        x0, x1 = X(10, 21)
        g.b(part, "obsidian", (x0, 29, -7), (x1, 38, 7))
        g.b(part, "obsidian_edge", (x0 - .4, 28.4, -7.4), (x1 + .4, 29.4, 7.4))
        for i in range(3):
            x = x0 + 2.4 + i * 3
            g.b(part, "horn", (x - .8, 38, -1), (x + .8, 41 + (i == 1) * 2, 1))
            g.b(part, "horn_tip", (x - .5, 41 + (i == 1) * 2, -.6), (x + .5, 42 + (i == 1) * 2, .6))
        a0, a1 = X(12, 19.5)
        g.b(part, "basalt", (a0, 19, -3.6), (a1, 29, 3.6))
        g.b(part, "lava", ((a0 + a1) / 2 - .3, 21, 3.5), ((a0 + a1) / 2 + .3, 27, 3.9), light=15)
        f0, f1 = X(11, 20.5)
        g.b(part, "obsidian", (f0, 12, -4.6), (f1, 19.5, 4.6))
        g.b(part, "obsidian_edge", (f0 - .3, 17.6, -4.9), (f1 + .3, 19, 4.9))
        g.b(part, "basalt", (f0 + .5, 10, -3.5), (f1 - .5, 12.5, 5))
        g.b(part, "lava", (f0 - .1, 14, 4.5), (f1 + .1, 14.6, 4.8), light=15)
        g.b(part, "lava", ((f0 + f1) / 2 - .3, 12.4, 4.5), ((f0 + f1) / 2 + .3, 17.6, 4.8), light=15)
        g.b(part, "lava", (x0 + 1, 31, 7), (x1 - 1, 31.6, 7.3), light=15)
    # sword: held point-down in the right fist, a broad blade of molten fire reaching the ground
    w = g
    w.b("weapon", "obsidian_edge", (-15.8, 12.4, 2.4), (-14.2, 14.2, 4))
    w.b("weapon", "horn_tip", (-16.2, 14, 2.2), (-13.8, 15.2, 4.2))
    w.b("weapon", "obsidian", (-21, 8.6, 1.8), (-9, 10.4, 4.6))
    w.b("weapon", "horn_tip", (-21.8, 8.2, 1.6), (-20.4, 11.6, 4.8))
    w.b("weapon", "horn_tip", (-9.6, 8.2, 1.6), (-8.2, 11.6, 4.8))
    w.b("weapon", "lava", (-15.6, 9, 4.4), (-14.4, 10, 5), light=15)
    w.b("weapon", "obsidian", (-17.6, 1, 2.5), (-12.4, 8.6, 3.9))
    w.b("weapon", "lava", (-17.2, -1, 2.3), (-12.8, 8.6, 4.1), light=15)
    w.b("weapon", "lava_hot", (-16, -1.6, 2.1), (-14, 8.6, 4.3), light=15)
    for i in range(6):
        y = 1 + i * 1.3
        for x in (-17.9, -12.1):
            w.b("weapon", "lava_hot" if i % 2 else "lava", (x - .5, y, 2.6), (x + .5, y + .8 + (i % 3) * .3, 3.8), light=15)
    return g


GUARDIANS = {"kolos": kolos, "troll": troll, "tytan": tytan, "magma": magma}


def build(g):
    for name, make in TEXTURES.items():
        g.save(make(), "textures", "item", "legendy", "guardian", name + ".png")
    for name, make in GUARDIANS.items():
        for part, model in make().models().items():
            write(g, "guardian", name + "_" + part, model)
