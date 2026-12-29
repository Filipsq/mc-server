"""The set of the heavens: white enamel and gold, the rays of a sun behind the head, white feathers and long cloth."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_kit import MATERIALS, Piece, ramp, rgb, turned, unit
from gear3d_parts import CAPE_JOINTS, drape, fan, gilded, plume

MATERIALS.update({
    "pearl": (("#8a7e74", "#bab0a6", "#dcd4cc", "#f0eae4", "#fcf8f4", "#ffffff"), "enamel", 0.2, 0.9),
    "linen": (("#8a7a64", "#b8a688", "#dccdb0", "#f0e6d0", "#faf4e6", "#ffffff"), "cloth", 0.2, 0.5),
    "sun": (("#e08a08", "#ffae18", "#ffc83c", "#ffdc68", "#ffeea4", "#ffffff"), "plain", 0.0, 0.3),
    "azure": (("#04508c", "#0a80c8", "#18b0f0", "#48d4ff", "#8cecff", "#e8fcff"), "cut", 0.2, 0.25),
})
DARK = "#6e5844"
SNOW = ("#dcd8e2", "#f4f2f8", "#ffffff")


def quill(rnd, length, width, tip=True, **more):
    """A white feather with a golden end."""
    look = {"tip": "#ffc93c" if tip else None, "tip_at": 0.84, "skew": 0.45, "slant": 0.4, "power": 1.6, "blunt": 1.3, "contrast": 0.7, "slits": 1,
            "root": 0.2, "shaft": "#ffe8a8"}
    return plume(rnd, length, width, SNOW, "#8c86a4", "#ffffff", **{**look, **more})


def ray(rnd, length, width, bright=False):
    """A blade of light with a ridge."""
    return plume(rnd, length, width, ("#ffb01c", "#ffd040", "#fff0a0") if bright else ("#a8640c", "#e8a020", "#ffd450"), "#5a2c04", "#fffbe0", blunt=2.6, power=1.1,
                 slits=0, root=0.15, skew=0, contrast=1.1, barb=9, neck=0.7)


def sun_disc(p, at, m, inner, outer, rays, long, short, thick=0.6, wide=2.0, light=15):
    """A sun that looks along -z of m: a golden ring between two sizes, and rays around it, long and short by turns."""
    rnd = p.rnd
    at = np.array(at, float)
    n = 16
    r, deep = (inner + outer) / 2, outer - inner
    piece = 2 * outer * math.tan(math.pi / n) + 0.02
    for i in range(n):
        k = m @ turned(0, 0, 360 / n * i)
        p.box("gold", at + k @ (0, r, 0), (piece, deep, thick), k, sides="nsud", edge=0.7)
    for i in range(rays):
        k = m @ turned(0, 0, 360 / rays * i)
        far = i % 2 == 0
        p.slice(ray(rnd, long if far else short, wide if far else wide * 0.8, far), at + k @ (0, outer - 0.35, 0.05 * (i % 2)), k @ (0, 1, 0), k @ (0, 0, 1), 0.5,
                sides="nsewu", light=light if far else light // 2, m=k)


def heaven_helm():
    """An open white helmet with golden rims and laurel, wings of feathers at the temples and the sun behind the head."""
    p = Piece(161, DARK)
    rnd = p.rnd
    # the skull
    p.box("pearl", (0, 9.4, 0.6), (5.4, 1.4, 7.8))
    p.box("pearl", (3.9, 8.5, 0.6), (3.6, 1.2, 8.0), (0, 0, -38), True)
    p.box("pearl", (0, 8.4, 4.7), (6.8, 1.2, 3.0), (42, 0, 0))
    p.box("pearl", (0, 8.6, -4.0), (6.6, 1.2, 3.0), (-36, 0, 0))
    p.box("pearl", (0, 4.8, 5.1), (7.4, 7.2, 1.0), rim=("gold", "d", 1))
    p.box("pearl", (4.45, 4.8, 4.45), (1.9, 7.2, 1.0), (0, 45, 0), True, rim=("gold", "d", 1))
    p.box("pearl", (5.05, 5.1, 1.2), (1.0, 6.6, 5.8), (0, 0, 0), True, rim=("gold", "d", 1))
    p.box("gold", (0, 10.0, 0.4), (1.2, 1.1, 8.0))
    p.box("gold", (0, 8.8, 5.2), (1.2, 1.1, 3.2), (48, 0, 0))
    p.box("gold", (0, 9.1, -4.6), (1.2, 1.1, 2.6), (-38, 0, 0))
    # the brow and the cheeks
    p.box("gold", (0, 7.2, -4.95), (8.8, 1.2, 1.0), (-4, 0, 0))
    p.box("gold", (2.6, 6.6, -5.15), (4.8, 0.9, 0.9), (0, -6, 12), True)
    p.box("gold", (5.4, 7.2, 0.2), (0.8, 1.2, 9.2), (0, 0, 0), True)
    p.box("gold", (0, 5.3, -5.2), (0.9, 3.2, 0.9), (-4, 0, 0))
    p.box("pearl", (5.0, 3.0, -2.6), (1.0, 5.4, 3.6), (0, 0, 0), True, rim=("gold", "dw", 1))
    p.box("pearl", (4.7, 1.6, -4.4), (0.9, 4.0, 2.2), (0, 28, 0), True, rim=("gold", "udew", 1))
    p.gem((0, 7.5, -5.6), 3.0, (0, 0, 0), "azure", light=15)
    # laurel along the brow
    for i in range(6):
        t = i / 5
        at = (1.9 + 3.7 * min(1, t * 1.6), 7.9 + 0.5 * t, -5.5 + 5.6 * max(0, t - 0.35) * 1.35)
        out = unit((0.25 + t, 0.1, -1 + t * 0.9))
        for s in (-1, 1):
            p.slice(gilded(rnd, 2.3, 1.1, barb=6), at, (0.6 + 0.1 * t, 0.7 * s + 0.2, 0.15 + t), out, 0.3, pair=True, sides="ns")
    # wings at the temples
    for i, (way, long, wide) in enumerate((((0.34, 1.0, 0.36), 9.6, 2.3), ((0.4, 0.78, 0.7), 9.4, 2.4), ((0.44, 0.48, 0.95), 8.2, 2.3), ((0.44, 0.16, 1.0), 6.6, 2.1))):
        p.slice(quill(rnd, long, wide), (5.8 + i * 0.12, 6.9 - i * 0.6, -1.0 + i * 0.35), way, (1, -0.2, -0.35), 0.4, curve=-12, pair=True, lift=6)
    for i, (way, long) in enumerate((((0.38, 0.95, 0.6), 5.0), ((0.42, 0.6, 0.9), 5.0), ((0.44, 0.25, 1.0), 4.2))):
        p.slice(quill(rnd, long, 2.0, False), (6.3 + i * 0.1, 6.7 - i * 0.55, -1.1 + i * 0.3), way, (1, -0.2, -0.35), 0.4, curve=-8, pair=True, sides="ns", lift=6)
    p.gem((6.2, 6.3, -1.6), 2.6, (0, -90, 0), "azure", pair=True)
    # the sun behind the head
    m = turned(8, 0, 0)
    sun_disc(p, (0, 9.4, 6.9), m, 5.9, 7.3, 24, 6.0, 3.6, 0.6, 1.9)
    for i in range(8):
        k = m @ turned(0, 0, 22.5 + 45 * i)
        p.box("sun", np.array((0, 9.4, 6.9)) + k @ (0, 6.6, 0), (0.9, 0.9, 1.0), k @ turned(0, 0, 45), light=15)
    return p


def heaven_armour():
    """A white cuirass with a golden sun, round shoulders with golden rims over white feathers, a long tabard."""
    p = Piece(163, DARK)
    rnd = p.rnd
    p.box("pearl", (0, 18.4, -2.6), (8.4, 11.0, 1.0))
    p.box("pearl", (2.25, 20.9, -3.5), (4.6, 5.2, 1.5), (9, -15, 0), True, rim=("gold", "ud", 1))
    p.box("gold", (0, 20.6, -4.3), (0.9, 6.4, 0.9), (7, 0, 0))
    p.box("gold", (2.4, 18.1, -3.7), (4.9, 0.8, 1.1), (8, -14, 14), True)
    for y, wide in ((16.4, 3.7), (14.6, 3.5)):
        p.box("pearl", (wide / 2 + 0.1, y, -3.35), (wide, 1.8, 1.0), (8, -8, 6), True)
    p.box("gold", (0, 15.6, -3.75), (0.8, 4.4, 0.7))
    # the sun over the heart
    m = turned(7, 0, 0)
    middle = np.array((0, 20.5, -4.75))
    for i in range(16):
        k = m @ turned(0, 0, 22.5 * i)
        p.slice(ray(rnd, 2.7 if i % 2 == 0 else 1.7, 1.2, i % 2 == 0), middle + k @ (0, 1.1, 0.05 * (i % 2)), k @ (0, 1, 0), k @ (0, 0, -1), 0.4, sides="ns", light=12, m=k)
    p.round("gold", middle - (0, 0, 0.1), 1.7, 0.9, m @ turned(90, 0, 0))
    p.round("sun", middle - (0, 0.05, 0.5), 1.15, 0.6, m @ turned(90, 0, 0), light=15)
    # the gorget
    p.box("gold", (2.35, 24.0, -3.5), (4.9, 1.2, 1.0), (22, -16, 8), True)
    p.box("pearl", (4.7, 24.7, 0), (1.0, 1.9, 6.4), (0, 0, -22), True, rim=("gold", "u", 1))
    p.box("pearl", (0, 24.4, 2.5), (8.6, 1.7, 0.8), (-12, 0, 0), rim=("gold", "u", 1))
    p.gem((0, 23.4, -4.4), 1.9, (14, 0, 0), "azure", light=12)
    # shoulders: domes of three rings, a sun on each
    arms = len(p.boxes)
    for at, size, z in (((6.3, 25.4, 0), (4.0, 1.4, 6.0), -20), ((8.2, 24.4, 0), (3.6, 1.4, 7.4), -44), ((9.5, 22.4, 0), (3.6, 1.3, 7.6), -72)):
        k = turned(0, 0, z)
        p.box("pearl", at, size, (0, 0, z), True)
        p.box("gold", np.array(at) + k @ (size[0] / 2 - 0.1, 0.1, 0), (0.7, 1.55, size[2] + 0.4), (0, 0, z), True)
        for s in (-1, 1):
            p.box("pearl", np.array(at) + k @ (0, -0.5, s * (size[2] / 2 + 0.25)), (size[0], 1.4, 1.2), k @ turned(-s * 38, 0, 0), True)
    p.round("gold", (8.5, 25.4, 0), 1.8, 0.8, (0, 0, -40), True)
    p.gem((8.95, 25.95, 0), 1.9, turned(0, 0, -40) @ turned(-90, 0, 0), "azure", pair=True, light=12)
    fan(p, (6.2, 25.6, 1.6), ((0.3, 1, 0), (0.62, 0.86, 0), (0.92, 0.56, 0)), [quill(rnd, long, 2.2) for long in (7.0, 7.0, 6.0)], curve=-12)
    for i, z in enumerate((-3.0, -1.0, 1.0, 3.0)):
        p.slice(quill(rnd, 6.2 - abs(z) * 0.3, 2.4), (9.9, 21.6, z), (0.2, -1, z * 0.05), (1, 0.2, z * 0.05), 0.4, pair=True, lift=5)
    for z in (-2.0, 0.0, 2.0):
        p.slice(quill(rnd, 4.0, 2.3, False), (10.2, 21.7, z), (0.26, -1, z * 0.05), (1, 0.25, z * 0.05), 0.4, pair=True, sides="ns", lift=5)
    p.shoulders(arms)
    # the belt and the tabard with its golden border
    p.box("gold", (0, 12.8, 0), (9.7, 1.4, 6.3))
    p.box("pearl", (0, 12.8, 0), (9.85, 0.6, 6.45))
    p.round("gold", (0, 12.8, -3.5), 1.9, 0.9, (90, 0, 0))
    p.gem((0, 12.8, -4.0), 2.0, (0, 0, 0), "azure", light=15)
    cloth = len(p.boxes)
    for x, y, z in ((-1.55, -14, 0.15), (0, 0, 0), (1.55, 14, 0.15)):
        p.picture(tabard(rnd, round((x + 2.3) / 4.6 * 18.4 - 3.07), 6), (x, 7.7, -4.1 + z), (1.62, 8.4, 0.5), (4, y, 0), sides="nsew")
    for z in (-1.9, 0.0, 1.9):
        p.slice(quill(rnd, 7.0, 2.6), (4.9, 12.2, z), (0.2, -1, z * 0.05), (1, 0.2, z * 0.06), 0.45, pair=True, lift=4)
    p.slice(quill(rnd, 5.6, 2.4), (3.9, 12.1, -3.1), (0.14, -1, -0.1), (0.2, 0.1, -1), 0.45, pair=True, lift=4)
    for x, long in ((1.2, 6.4), (3.4, 5.8)):
        p.slice(quill(rnd, long, 2.5), (x, 12.1, 3.2), (0.06, -1, 0.06), (x * 0.05, 0.1, 1), 0.45, pair=True)
    p.skirt(cloth)
    # the back lies flat, so that a cape and wings fit over it
    p.box("pearl", (0, 18.4, 2.35), (8.2, 10.4, 0.7))
    p.box("pearl", (2.2, 19.4, 2.62), (3.7, 7.0, 0.6), (0, 0, 0), True, rim=("gold", "udew", 1))
    p.box("gold", (0, 18.4, 2.72), (0.9, 9.6, 0.6))
    return p


def tabard(rnd, left, width, w=18, h=34):
    """A strip of the cloth that hangs from the belt: golden border and a small sun with rays."""
    image = Image.new("RGBA", (w, h))
    for y in range(h):
        for x in range(w):
            c = ramp(("#d8c8ac", "#f4ead4", "#ffffff"), 0.7 - 0.4 * y / h + rnd.uniform(-0.05, 0.05))
            d = min(x, w - 1 - x, h - 1 - y)
            r, a = math.hypot(x - 8.5, y - 21), math.atan2(y - 21, x - 8.5)
            if d == 1 or d == 0 or r < 2.4 or 3.2 < r < 6.6 and abs((a / (2 * math.pi) * 8) % 1 - 0.5) < 0.2:
                c = ramp(("#a8640c", "#e8a422", "#ffe070"), 0.2 if d == 0 else 0.9 - 0.5 * y / h)
            image.putpixel((x, y), tuple(int(v) for v in c) + (255,))
    left = max(0, min(w - width, left))
    return image.crop((left, 0, left + width, h))


def heaven_gauntlet():
    """White enamel with golden rims, a sun on the back of the hand and feathers along the forearm."""
    p = Piece(167, DARK)
    rnd = p.rnd
    p.box("pearl", (1.3, -6.7, 0), (5.8, 4.8, 6.5))
    for s in (-1, 1):
        p.box("pearl", (1.5, -6.6, s * 3.4), (4.4, 3.8, 0.8), rim=("gold", "udew", 1))
        p.gem((1.5, -6.6, s * 3.85), 1.7, (0, 0 if s < 0 else 180, 0), "azure")
    p.box("pearl", (4.4, -6.6, 0), (1.0, 4.0, 5.6), (0, 0, 3), rim=("gold", "udew", 1))
    m = turned(0, -90, 3)
    for i in range(8):
        k = m @ turned(0, 0, 45 * i)
        p.slice(ray(rnd, 1.7, 1.1, True), np.array((5.0, -6.6, 0)) + k @ (0, 0.9, 0), k @ (0, 1, 0), k @ (0, 0, -1), 0.35, sides="ns", light=12, m=k)
    p.round("gold", (5.1, -6.6, 0), 1.3, 0.8, (0, 0, 93))
    p.round("sun", (5.4, -6.6, 0), 0.85, 0.6, (0, 0, 93), light=15)
    # the cuff
    p.box("pearl", (4.6, -4.0, 0), (0.8, 2.6, 7.0), (0, 0, -18), rim=("gold", "ud", 1))
    for s in (-1, 1):
        p.box("pearl", (1.4, -4.0, s * 3.65), (6.0, 2.6, 0.8), (s * 16, 0, 0), rim=("gold", "ud", 1))
    for z, y, long, out in ((-2.2, -4.6, 5.0, 0.5), (-0.7, -4.4, 6.4, 0.55), (0.8, -4.4, 6.6, 0.55), (2.3, -4.6, 5.4, 0.5)):
        p.slice(quill(rnd, long, 2.2), (5.0, y, z), (out, 1, z * 0.12 + 0.1), (1, -0.5, z * 0.1), 0.4, lift=6)
    for z, long in ((-1.4, 3.6), (0.1, 4.2), (1.6, 3.8)):
        p.slice(quill(rnd, long, 2.0, False), (5.3, -4.6, z), (0.72, 1, z * 0.12 + 0.1), (1, -0.6, z * 0.1), 0.4, sides="ns", lift=6)
    # the wrist and the hand
    p.box("gold", (1.3, -8.95, 0), (6.2, 0.8, 6.9))
    p.box("pearl", (1.25, -10.3, 0), (5.7, 2.3, 6.4))
    p.box("gold", (4.2, -10.1, 0), (0.8, 1.0, 5.8), (0, 0, 3))
    for z in (-2.3, -0.77, 0.77, 2.3):
        p.box("gold", (4.0, -11.3, z), (1.0, 1.4, 1.3), (0, 0, 8))
        p.box("pearl", (3.6, -12.4, z), (1.1, 1.3, 1.15), (0, 0, -12), rim=("gold", "d", 1))
    p.box("gold", (0.4, -11.4, -3.4), (1.2, 1.4, 1.1), (12, 0, 0))
    return p


def heaven_boot():
    """A white boot with a golden toe, laurel around its collar, a buckle with a stone and a wing at the ankle."""
    p = Piece(169, DARK)
    rnd = p.rnd
    p.box("gold", (0.7, 0.55, -0.9), (5.5, 1.1, 8.3))
    p.box("pearl", (0.65, 2.4, 0.1), (5.3, 2.7, 6.5))
    p.box("gold", (0.65, 2.0, -4.0), (5.2, 1.9, 2.4), (-6, 0, 0))
    p.box("pearl", (0.65, 3.2, -3.4), (4.7, 1.1, 3.2), (-24, 0, 0), rim=("gold", "d", 1))
    p.horn("gold", ((0.65, 2.6, -4.8), (0.65, 3.0, -6.0), (0.65, 4.2, -6.4)), 1.7, 0.5, 3)
    p.box("pearl", (0.6, 6.0, 0), (5.2, 5.0, 6.4))
    p.box("pearl", (0.65, 6.2, -3.45), (3.9, 4.4, 0.9), (-4, 0, 0), rim=("gold", "udew", 1))
    p.box("gold", (0.65, 6.2, -4.0), (0.8, 4.0, 0.5), (-4, 0, 0))
    p.gem((0.65, 6.6, -4.25), 2.2, (-4, 0, 0), "azure", light=12)
    p.box("gold", (0.65, 3.85, 0.3), (5.5, 0.7, 6.3))
    # the buckle on the outer side
    p.round("gold", (3.5, 5.5, -1.5), 1.5, 0.6, (0, 0, 90))
    p.gem((3.85, 5.5, -1.5), 1.6, (0, -90, 0), "azure")
    p.box("pearl", (0.65, 5.8, 3.45), (4.0, 3.8, 0.8), rim=("gold", "udew", 1))
    # laurel over the collar
    p.box("pearl", (0.65, 8.7, 0), (5.7, 1.7, 7.0), rim=("gold", "u", 1))
    for z in (-2.7, -0.9, 0.9, 2.7):
        for s in (-1, 1):
            p.slice(gilded(rnd, 2.2, 1.2, barb=6), (3.7, 8.7, z), (0.12, 0.8 * s, 0.75), (1, 0, 0), 0.3, sides="ns")
    for x in (0.65, 2.3):
        for s in (-1, 1):
            p.slice(gilded(rnd, 2.2, 1.2, barb=6), (x, 8.7, -3.75), (0.75, 0.8 * s, -0.05), (0, 0, -1), 0.3, sides="ns")
            p.slice(gilded(rnd, 2.2, 1.2, barb=6), (x, 8.7, 3.75), (0.75, 0.8 * s, 0.05), (0, 0, 1), 0.3, sides="ns")
    # the wing
    for i, (way, long) in enumerate((((0.42, 1.0, 0.55), 8.0), ((0.46, 0.72, 0.85), 7.8), ((0.48, 0.4, 1.0), 6.8), ((0.45, 0.08, 1.0), 5.4))):
        p.slice(quill(rnd, long, 2.1), (3.6 + i * 0.1, 5.4 - i * 0.55, 0.6 + i * 0.1), way, (1, -0.3, -0.35), 0.4, curve=-12, lift=5)
    for i, (way, long) in enumerate((((0.46, 0.9, 0.7), 4.2), ((0.5, 0.5, 1.0), 4.0))):
        p.slice(quill(rnd, long, 1.9, False), (3.95 + i * 0.1, 5.2 - i * 0.6, 0.6), way, (1, -0.3, -0.35), 0.4, curve=-8, sides="ns", lift=5)
    p.round("gold", (3.95, 4.8, 0.5), 1.0, 0.7, (0, 0, 90))
    return p


def white_cloth(rnd, w, h):
    """Ivory cloth with a wide golden border at its sides and golden thread over the hem."""
    image = Image.new("RGBA", (w, h))
    px = image.load()
    grain = {(x // 2, y // 3): rnd.uniform(-1, 1) for x in range(w) for y in range(h)}
    for y in range(h):
        t = y / (h - 1)
        for x in range(w):
            c = ramp(("#ffffff", "#faf4e8", "#efe2ca", "#dcc8a4"), t)
            f = 1 + 0.05 * grain[x // 2, y // 3]
            d = min(x, w - 1 - x)
            wave = h - 9 + 3.4 * math.cos(x / w * 2 * math.pi * 3)
            u = abs(x - (w - 1) / 2) / w
            gold = d in (1, 2) or abs(y - wave) < 1 or abs(y - wave + 5) < 0.6 or (abs(u - 0.17) + abs(t - 0.86) * 1.3 < 0.035) or y >= h - 2
            if gold:
                c, f = ramp(("#fff0a0", "#f0b430", "#b87414"), 0.25 + 0.4 * t + 0.25 * (d == 2) + 0.15 * grain[x // 2, y // 3]), 1
            elif d in (0, 3):
                c, f = rgb("#8a500c" if d == 0 else "#c4b08c"), 1
            px[x, y] = tuple(int(max(0, min(255, v * f))) for v in c[:3]) + (255,)
    return image


def heaven_cape():
    """White cloth with golden borders, on it the sun with all its rays; feathers hang from the hem."""
    p = Piece(171, DARK)
    rnd = p.rnd
    place, at = drape(p, white_cloth(rnd, 60, 80))
    for i in range(9):
        u = 0.055 + 0.89 * i / 8
        spot, out = place(u, 0.955, -0.35 + 0.25 * (i % 2))
        side = u * 2 - 1
        p.slice(quill(rnd, (5.2, 4.4)[i % 2] * (1.14 - 0.3 * abs(side)), 2.4), spot, (side * 0.24, -1, 0.25), (side * 0.12, 0.3, 1), 0.4, lift=-6)
    middle, out = at(0, 9.4, 1.0)
    m = turned(-math.degrees(math.atan2(out[1], out[2])), 0, 0) @ turned(0, 180, 0)
    for i in range(24):
        k = m @ turned(0, 0, 15 * i)
        far = i % 3 == 0
        long = 5.4 if far else 3.6 if i % 3 == 1 else 3.2
        p.slice(ray(rnd, long, 1.6 if far else 1.2, far), middle + k @ (0, 1.9, 0.12 * (i % 3)), k @ (0, 1, 0), k @ (0, 0, -1), 0.5, sides="nsewu" if far else "ns", light=15 if far else 9, m=k)
    p.round("gold", middle, 2.9, 1.0, m @ turned(90, 0, 0))
    p.round("sun", middle + out * 0.45, 2.2, 0.7, m @ turned(90, 0, 0), light=15)
    p.box("gold", middle + out * 0.85, (1.5, 1.5, 0.5), m)
    p.box("sun", middle + out * 1.0, (1.4, 1.4, 0.5), m @ turned(0, 0, 45), light=15)
    # the yoke
    p.horn("linen", ((-5.3, 0.2, 0.7), (-2.6, -1.4, 1.8), (2.6, -1.4, 1.8), (5.3, 0.2, 0.7)), 2.1, 2.1, 7, tip=False, flat=0.7)
    p.horn("gold", ((-4.7, -0.6, 1.8), (-2.0, -3.2, 2.4), (2.0, -3.2, 2.4), (4.7, -0.6, 1.8)), 0.6, 0.6, 9, tip=False)
    p.round("gold", (4.9, 0.2, 1.5), 1.9, 1.0, (90, 0, 0), True)
    p.gem((4.9, 0.2, 2.1), 2.0, (0, 180, 0), "azure", pair=True, light=12)
    p.gem((0, -2.6, 2.7), 1.9, (0, 180, 0), "azure", light=12)
    light = wings3d_kit.sparkle("#ffffff", "#ffd84a")
    for i, (x, y) in enumerate(((-4.4, 4.0), (4.6, 5.4), (-5.2, 14.6), (4.4, 15.4), (0, 16.6))):
        p.picture(light[i * 3 % 8 :] + light[: i * 3 % 8], at(x, y, 1.3)[0], (1.7, 1.7, 0.0), sides="ns", light=15)
    return p


def heaven_coat(coat):
    """Under the plates: white cloth on the arms with a golden band, white trousers with golden knees."""
    top, low = coat(5), coat(6)
    top.sleeve("linen", 7, "pearl")
    low.all("chest", 0, 12, "linen").all("leg", 0, 12, "linen")
    low.put("leg", "front", 0.5, 2, 3, 4, "pearl", rim=("gold", "udew", 1)).put("leg", "outer", 1, 0, 2, 7, "pearl", rim=("gold", "ew", 1))
    return top, low


PIECES = {
    "glowa_helm_niebios": (heaven_helm, "head"),
    "zbroja_niebios": (heaven_armour, "body"),
    "rekawice_niebios": (heaven_gauntlet, "arm"),
    "buty_niebios": (heaven_boot, "leg"),
    "peleryna_niebios": (heaven_cape, "cape"),
}
JOINTS = {"peleryna_niebios": CAPE_JOINTS}
COATS = {"zbroja_niebios": heaven_coat}
