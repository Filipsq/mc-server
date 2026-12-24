"""More pets that walk behind their player (gear3d_pets.py): a knight's hen, the king of the frogs, an axolotl that glows, an
armadillo with crystals in its shell, a dinosaur that has just hatched."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_beasts import coat_of, ear, eyes, gaze, orb, paw, tube
from gear3d_capes import lily, shield, trim
from gear3d_cloaks import crystal, sword
from gear3d_form import around, evenly, plate, rope, skin, solid, thick_star
from gear3d_kit import GRAINS, MATERIALS, Piece, along, mix, rgb, turned, unit
from gear3d_parts import flower, outlined, plume
from gear3d_pets import collar, mantle, on_the, over


def _damp(v, w, h, rnd, side):
    """Smooth skin with soft darker spots, a little wet."""
    y, x = np.mgrid[0:h, 0:w]
    for _ in range(max(1, w * h // 90)):
        cx, cy, r = rnd.uniform(0, w), rnd.uniform(0, h), rnd.uniform(1.0, 2.2)
        v = v - np.where(np.hypot(x - cx, y - cy) < r, 0.13, 0)
    return v + np.where((x + y * 0.8 + rnd.randrange(9)) % 17 < 1.2, 0.1, 0)


GRAINS["damp"] = _damp
MATERIALS.update({
    "frog": (("#0c5414", "#148c28", "#28bc40", "#5ce860", "#a8ff88", "#f4ffd8"), "damp", 0.2, 0.3),
    "frogbelly": (("#a89c40", "#d4c860", "#f0e88c", "#fff8b8", "#fffce0", "#ffffff"), "damp", 0.2, 0.3),
    "axolotl": (("#b84878", "#e07ca4", "#f8a4c4", "#ffc4dc", "#ffe0ee", "#ffffff"), "damp", 0.16, 0.3),
    "gill": (("#c01878", "#e8309c", "#ff58bc", "#ff90dc", "#ffc8f0", "#ffffff"), "plain", 0.0, 0.2),
    "shell": (("#2c1c1c", "#4c3430", "#745448", "#9c7860", "#c8a484", "#f0d8bc"), "stone", 0.22, 0.6),
    "dino": (("#0c4438", "#14705c", "#1ca084", "#3cccaa", "#80f0d0", "#e0fff4"), "scales", 0.2, 0.3),
    "eggshell": (("#a09888", "#ccc4b0", "#ece4d0", "#fcf8ec", "#ffffff", "#ffffff"), "plain", 0.2, 0.5),
    "talon": (("#a84c04", "#dc7408", "#ff9c1c", "#ffbc48", "#ffdc90", "#ffffff"), "plain", 0.2, 0.4),
})
DARK = "#0c0814"


def knight_hen():
    """A hen that has read too many tales of chivalry: a helmet with a red plume, a cape, a sword at one side and a shield at
    the other one."""
    p = Piece(711, "#301420")
    rnd = p.rnd
    warm = ("#d0c8e8", lambda x, y, z: np.clip((4.0 - y) * 0.8, 0, 1) * 0.7)
    tube(p, "snowy", [(0, 7.2, -3.0), (0, 6.5, -2.0), (0, 5.8, -0.4), (0, 5.7, 1.4), (0, 6.3, 2.9), (0, 7.3, 4.0)],
         [(1.5, 1.6), (2.3, 2.4), (2.75, 2.75), (2.7, 2.6), (2.0, 1.9), (1.0, 1.0)], 10, k=2.2, paint=coat_of([warm], 215))
    solid(p, (0, 6.0, 0.3), (3.4, 3.4, 5.2))
    # tail feathers
    p.part = "ogon"
    for i, (x, up, long) in enumerate(((0, 1.0, 5.6), (0.5, 0.86, 5.2), (0.95, 0.62, 4.6), (1.2, 0.35, 3.9))):
        for s in (-1, 1) if x else (1,):
            p.slice(plume(rnd, long, 1.9, ("#c8c8e0", "#f0f0ff", "#ffffff"), "#8c8cb4", "#ffffff", tip="#e02840" if i % 2 == 0 else "#f0a820", tip_at=0.72, slits=1),
                    (s * x * 0.6, 7.2 - 0.25 * i, 3.6 + 0.1 * i), (s * x * 0.9, up, 0.72), (s * 0.35, 0.5, -1), 0.3, curve=s * (4 + 5 * i), lift=16)
    # legs
    p.part = "tyl_p"
    tube(p, "snowy", [(1.15, 4.4, 0.4), (1.2, 3.1, 0.5)], [(1.05, 1.15), (0.6, 0.65)], 7, (0, 0, -1), 2.2, "z", pair=True)
    rope(p, "talon", ((1.2, 3.2, 0.5), (1.2, 1.8, 0.75), (1.2, 0.45, 0.35)), 0.55, 0.55, (0, 0, -1), pair=True)
    for x, z in ((-0.75, -1.35), (0, -1.6), (0.75, -1.35), (0, 1.0)):
        a, b = np.array((1.2, 0.35, 0.35)), np.array((1.2 + x, 0.28, 0.35 + z))
        rope(p, "talon", (a, b), 0.5, 0.46, (0, 1, 0), pair=True, edge=0.4)
        p.horn("ivory", (b, b + unit(b - a) * 0.5 + (0, -0.1, 0)), 0.36, 0.16, 1, True)
    p.part = ""
    # the cape
    rows = [over(z, y, a, b, reach, 10, wave) for z, y, a, b, reach, wave in ((-2.4, 6.9, 2.0, 2.1, 112, 0), (-1.2, 6.2, 2.75, 2.75, 98, 0), (0.8, 5.8, 3.15, 3.2, 86, 0.0), (2.7, 6.1, 3.2, 3.3, 78, 0.04), (4.6, 6.0, 3.4, 3.2, 74, 0.09))]
    mantle(p, "cherry", "cherrywool", "gold", rows)
    crest = lily()
    at, out = on_the(rows, 2, 4, 0.2)
    at2, out2 = on_the(rows, 2, 5, 0.2)
    outlined(p, crest, (at + at2) / 2 + (0, 0.05, 0), 2.3, along((0, 0.05, -1), unit(out + out2)), 0.3, light=5, step=2)
    for r, i in ((1, 1), (1, 8), (3, 1), (3, 8), (2, 2), (2, 7)):
        at, out = on_the(rows, r, i, 0.12)
        p.box("gold", at, (0.62, 0.62, 0.3), along((0, 0, -1), out) @ turned(0, 0, 45), edge=0.7)
    front = collar(p, "gold", (0, 7.35, -2.6), 1.62, along((0, 1, -0.3)), 0.7, 0.45, 12)
    p.gem(front + (0, -0.35, -0.25), 1.3, (12, 0, 0), "ruby", light=11)
    # a wing holds the shield, the other one lies over the sword
    for part, s in (("skrzydlo_p", 1), ("skrzydlo_l", -1)):
        p.part = part
        orb(p, "snowy", (s * 2.75, 6.6, 0.0), (0.55, 1.35, 1.75), 8, 4, 2.3, turned(-18, 0, s * -8))
        for i, (y, long) in enumerate(((7.4, 3.6), (6.6, 3.3), (5.8, 2.8))):
            p.slice(plume(rnd, long, 1.5, ("#c8c8e0", "#f0f0ff", "#ffffff"), "#8c8cb4", "#ffffff", slits=0, blunt=1.2), (s * 2.95, y, 0.4), (s * 0.14, -0.32 - 0.1 * i, 1), (s, 0.15, 0), 0.3, sides="nsewu")
    p.part = "skrzydlo_l"
    boss = shield(p, (-3.75, 6.3, 0.2), 1.75, turned(0, 90, 0), "cherry")
    thick_star(p, boss + (0.05, 0, 0), 0.95, turned(0, 90, 0), deep=0.35, light=8)
    p.part = "skrzydlo_p"
    q = Piece(7)
    sword(q, (0, 0, 0), (0, 13.0, 0), (0, 0, 1), 1.7)
    p.put(q, (3.75, 7.4, -3.4), along((0.06, -0.36, 1), (1, 0.1, 0)), size=0.62)
    # the head in its helmet
    p.part = "glowa"
    tube(p, "snowy", [(0, 7.2, -2.4), (0, 8.6, -2.9), (0, 9.8, -3.1)], [(1.55, 1.5), (1.3, 1.3), (1.4, 1.4)], 9, (0, 0, -1), 2.2, lids="")
    head = np.array((0, 10.7, -3.3))
    orb(p, "snowy", head, (1.85, 1.8, 1.85), 10, 6, 2.4)
    eyes(p, head + (0.98, 0.1, -1.62), 1.15, gaze(6, 7, "#d87c10"), (0, -26, 0), light=6)
    for s in (-1, 1):
        p.box("snowy", head + (s * 0.95, 0.98, -1.75), (1.15, 0.36, 0.42), (0, s * -26, s * -16), edge=0.3)
    tube(p, "talon", [head + (0, -0.35, -1.5), head + (0, -0.4, -2.4), head + (0, -0.75, -3.1)], [(0.75, 0.5), (0.55, 0.36), (0.12, 0.1)], 6, k=2.4)
    tube(p, "talon", [head + (0, -0.85, -1.5), head + (0, -1.0, -2.2), head + (0, -1.05, -2.6)], [(0.6, 0.3), (0.42, 0.22), (0.1, 0.08)], 6, span=(0.5, 0.4))
    orb(p, "cherryred", head + (0.42, -1.75, -1.7), (0.42, 0.75, 0.36), 6, 4, 2.2, pair=True)
    # helmet: a dome with a comb of gold, cheek guards, the visor up
    dome = [around(lambda g, y=y, dip=dip: y + dip * (1 + math.cos(math.radians(g))) / 2, r, 2.4, 14, (head[0], head[2] + 0.1)) for y, r, dip in ((head[1] - 1.5, 2.12, 2.35), (head[1] + 0.2, 2.22, 0.95), (head[1] + 1.3, 1.95, 0.35), (head[1] + 2.1, 1.25, 0.1), (head[1] + 2.45, 0.2, 0.0))]
    skin(p, "silver", dome, span=(0.86, 0.5), tone=lambda r, i: 0.06 * (-1) ** i)
    rope(p, "gold", dome[0], 0.5, 0.45, (0, 1, 0), closed=True, edge=0.7)
    for i, a in enumerate(np.linspace(-20, 118, 7)[:-1]):
        a, b = math.radians(a), math.radians(np.linspace(-20, 118, 7)[i + 1])
        spots = [head + (0, 0.5 + math.cos(k) * 2.15, 0.1 + math.sin(k) * 2.2) for k in (a, b)]
        rope(p, "gold", spots, 0.55, 0.5, (0, 0.3, 0.3), edge=0.7)
    visor = [[head + turned(58, 0, 0) @ np.array((x, y, z)) for x, y, z in ((-2.3, -0.7, 0.2), (-1.5, -0.8, -2.0), (0, -0.9, -2.9), (1.5, -0.8, -2.0), (2.3, -0.7, 0.2))],
             [head + turned(58, 0, 0) @ np.array((x, y, z)) for x, y, z in ((-2.2, 0.8, 0.2), (-1.4, 0.8, -1.9), (0, 0.8, -2.6), (1.4, 0.8, -1.9), (2.2, 0.8, 0.2))]]
    skin(p, "silver", visor, False, sides="ns", thick=0.25, span=(0.8, 0.6))
    for row in visor:
        rope(p, "gold", row, 0.36, 0.36, (0, 1, -0.6), edge=0.6)
    for t in (0.32, 0.66):
        rope(p, "black", [a + (b - a) * t + turned(58, 0, 0) @ np.array((0, 0, -0.16)) for a, b in zip(visor[0][1:4], visor[1][1:4])], 0.24, 0.12, (0, 0.6, -0.8), edge=0)
    p.round("gold", head + (2.25, 0.35, 0.2), 0.55, 0.4, (0, 0, 90), True)
    for i, (z, up, long) in enumerate(((-0.7, 1.0, 3.6), (0.1, 0.8, 4.4), (0.9, 0.45, 5.0), (1.6, 0.1, 4.8), (2.0, -0.25, 4.0))):
        p.slice(plume(rnd, long, 1.9, ("#a01024", "#e8283c", "#ff8078"), "#4c0410", "#ffd8d0", slits=1), head + (0, 2.3 - 0.45 * i, z), (0, up, 0.85), (1, 0, 0), 0.3, sides="nsewu", curve=-22)
    return p


def frog_head(p, head):
    """The head of a frog: a wide mouth, great eyes on top of it."""
    chin = ("#fff4a8", lambda x, y, z: ((z < head[2] - 0.2) & (y < head[1] - 0.35)) * 1.0)
    orb(p, "frog", head, (3.15, 1.95, 2.55), 12, 6, 2.5, paint=coat_of([chin], 105))
    smile = [head + (3.02 * math.sin(a), -0.42 + 0.55 * (1 - math.cos(a * 0.9)), -2.56 * math.cos(a) - 0.05) for a in np.linspace(-1.15, 1.15, 9)]
    rope(p, "inkblack", smile, 0.24, 0.2, (0, 0, -1), edge=0)
    for s in (-1, 1):
        orb(p, "frog", head + (s * 1.75, 1.9, -0.7), (1.3, 1.25, 1.25), 9, 5, 2.2)
        p.picture(gaze(7, 7, "#f0b020"), head + (s * 1.95, 2.05, -1.9), (1.75, 1.75, 0.4), (0, -20 * s, 0), sides="n", light=8)
        orb(p, "rosy", head + (s * 2.45, -0.15, -1.55), (0.42, 0.32, 0.3), 6, 3, 2.0)
        p.box("inkblack", head + (s * 0.42, 0.45, -2.5), (0.26, 0.26, 0.2), edge=0)


def frog_king():
    """The king of the pond: a golden crown, a purple robe with ermine and a sceptre with a lily of the water."""
    p = Piece(713, "#04240c")
    belly = ("#fff4a8", lambda x, y, z: ((z < -1.4) & (y < 4.4 + 0.12 * x * x) & (np.abs(x) < 2.9)) * 1.0 + (y < 1.6) * 1.0)
    tube(p, "frog", [(0, 4.6, -4.0), (0, 4.3, -3.0), (0, 3.7, -0.8), (0, 3.3, 1.4), (0, 3.0, 3.2), (0, 2.9, 4.2)],
         [(2.2, 1.6), (3.0, 2.3), (3.35, 2.6), (3.2, 2.45), (2.4, 1.9), (1.2, 1.0)], 12, k=2.3, paint=coat_of([belly], 105))
    solid(p, (0, 3.6, 0.0), (4.2, 3.2, 6.4))
    p.part = "przod_p"
    tube(p, "frog", [(2.3, 3.6, -2.6), (3.0, 2.2, -2.9), (2.7, 0.7, -3.3)], [(0.95, 1.0), (0.75, 0.8), (0.55, 0.6)], 7, (0, 0, -1), 2.3, "a", pair=True)
    for a in (-34, 0, 34):
        way = turned(0, a, 0) @ np.array((0.15, 0, -1))
        rope(p, "frog", ((2.7, 0.35, -3.2), np.array((2.7, 0.3, -3.2)) + way * 1.35), 0.55, 0.42, (0, 1, 0), pair=True, edge=0.3)
        p.box("frogbelly", np.array((2.7, 0.36, -3.2)) + way * 1.6, (0.8, 0.6, 0.8), (0, a + 45, 0), True, edge=0.6)
    p.part = "tyl_p"
    orb(p, "frog", (3.2, 2.7, 1.6), (1.15, 1.75, 2.35), 9, 5, 2.3, turned(-24, 12, 0), pair=True)
    tube(p, "frog", [(3.9, 1.7, 3.2), (4.3, 0.75, 1.6), (4.2, 0.55, 0.4)], [(0.85, 0.8), (0.75, 0.6), (0.7, 0.45)], 7, (0, 1, 0), 2.3, pair=True)
    for a in (-30, 0, 30):
        way = turned(0, a - 12, 0) @ np.array((0.1, 0, -1))
        rope(p, "frog", ((4.25, 0.32, 0.3), np.array((4.25, 0.28, 0.3)) + way * 1.7), 0.6, 0.4, (0, 1, 0), pair=True, edge=0.3)
        p.box("frogbelly", np.array((4.25, 0.34, 0.3)) + way * 1.95, (0.84, 0.6, 0.84), (0, a + 33, 0), True, edge=0.6)
    p.part = ""
    # the robe
    rows = [over(z, y, a, b, reach, 12, wave) for z, y, a, b, reach, wave in ((-2.5, 4.4, 3.0, 2.35, 100, 0), (-1.2, 4.0, 3.55, 2.95, 94, 0), (0.8, 3.6, 3.75, 3.2, 88, 0.0), (2.9, 3.2, 3.8, 3.1, 84, 0.05), (5.0, 2.7, 3.9, 2.9, 80, 0.1))]
    mantle(p, "royal", "cherry", "gold", rows)
    for r, i in ((1, 3), (1, 8), (2, 1), (2, 5), (2, 6), (2, 10), (3, 3), (3, 8)):
        at, out = on_the(rows, r, i, 0.14)
        p.box("gold", at, (0.7, 0.7, 0.24), along((0, 0, -1), out) @ turned(0, 0, 45), light=4, edge=0.6)
    ring = [(q, unit(q - np.array((0, 4.2, q[2] + 0.6)))) for q in over(-2.9, 4.5, 3.05, 2.5, 128, 12)]
    trim(p, ring, 1.3, 1.5, roll=0.85, layers=1)
    p.gem((0, 2.9, -4.35), 1.5, (-14, 0, 0), "sapphire", light=12)
    rope(p, "gold", [ring[0][0] + (0.3, 0, -0.6), (-1.2, 3.0, -4.0), (0, 2.95, -4.25), (1.2, 3.0, -4.0), ring[-1][0] + (-0.3, 0, -0.6)], 0.4, 0.4, (0, 0, -1), edge=0.6)
    p.part = "glowa"
    head = np.array((0, 6.0, -3.9))
    frog_head(p, head)
    # the crown between its eyes
    m = turned(-4, 0, 6)
    at = head + (0.1, 1.85, 0.35)
    ring = lambda r, y, n=16: [at + m @ np.array(q) for q in around(y, r, 2.0, n)]  # noqa: E731
    skin(p, "gold", [ring(1.75, 0), ring(1.85, 1.1)], span=(0.84, 0.5))
    skin(p, "gold", [ring(1.6, 1.1), ring(1.5, 0.2)], span=(0.4, 0.4))
    skin(p, "royal", [ring(1.62, 0.7), ring(1.4, 1.9), ring(0.5, 2.5)], lids="z", span=(0.9, 0.5))
    for y in (0.08, 1.1):
        rope(p, "gold", ring(1.88, y), 0.42, 0.42, m[:, 1], True, edge=0.8)
    for i, g in enumerate(range(0, 360, 45)):
        spots = [at + m @ np.array(q) for q in ((math.sin(math.radians(g + d)) * r, y, -math.cos(math.radians(g + d)) * r) for d, r, y in ((21, 1.86, 1.0), (-21, 1.86, 1.0), (0, 2.12, 3.0)))]
        plate(p, "gold", spots, 0.08 * (-1) ** i, (0.9, 0.55), sides="ns", thick=0.32)
        out = m @ np.array((math.sin(math.radians(g)), 0, -math.cos(math.radians(g))))
        k = np.stack([np.cross(m[:, 1], -out), m[:, 1], -out], 1)
        p.box("bloom", spots[2] - m @ (0, 0.45, 0), (0.55,) * 3, k @ turned(45, 0, 45), light=9, edge=0)
        if i % 2 == 0:
            p.gem(at + m @ (0, 0.62, 0) + out * 1.88, 1.05, k, ("ruby", "sapphire")[i // 2 % 2], light=12)
    # the sceptre in its hand
    p.part = "przod_p"
    low, high = np.array((3.5, 0.4, -4.4)), np.array((4.3, 9.4, -4.6))
    rope(p, "gold", (low, high), 0.5, 0.5, (0, 0, -1), edge=0.8)
    for t in (0.3, 0.6, 0.92):
        p.round("gold", low + (high - low) * t, 0.48, 0.4, along(high - low))
    flower(p, high + (0, 0.2, 0), 4.0, (0.1, 1, -0.25), ("#b01868", "#f04ca0", "#ff9cd0"), petals=8, cup=34, light=11)
    flower(p, high + (0, 0.45, 0), 2.8, (0.1, 1, -0.25), ("#e83c94", "#ff8cc8", "#ffe0f0"), petals=6, cup=58, spin=20, light=11)
    p.box("bloom", high + (0, 0.9, 0), (0.7, 0.7, 0.7), (20, 45, 20), light=15)
    return p


def frond(size=(9, 16), tones=("#ff2c9c", "#ff70cc", "#ffc8f4")):
    """A feathery gill that glows, its tip up."""
    w, h = size
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y in range(h):
        t = 1 - (y + 0.5) / h
        half = (w / 2) * math.sin(math.pi * min(1, t * 0.9 + 0.12)) ** 0.7
        for x in range(w):
            d = abs(x + 0.5 - w / 2)
            if d < 0.8 or d < half and (y + int(d)) % 3 != 2:
                image.putpixel((x, y), tuple(int(q) for q in mix(tones[0], tones[1], min(1, d / 3)) if t < 0.62) + (255,) if t < 0.62 else rgb(tones[2] if d > 1 else tones[1]) + (255,))
    return image


def bubble(size=9, frames=8):
    """A bubble with a light that runs around in it."""
    out = []
    c = (size - 1) / 2
    for i in range(frames):
        image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        for y in range(size):
            for x in range(size):
                r, a = math.hypot(x - c, y - c), math.atan2(y - c, x - c) / (2 * math.pi)
                if c - 0.75 < r < c + 0.35:
                    k = (a - i / frames) % 1
                    image.putpixel((x, y), rgb("#ffffff" if k < 0.16 else "#c0f0ff" if k < 0.5 else "#7cc8ff") + (255,))
        for x, y in ((2, 2), (3, 2), (2, 3)):
            image.putpixel((x, y), (255, 255, 255, 255))
        out.append(image)
    return out


def freckles(low):
    """Dark spots on an axolotl, over this height."""
    return "#e86ca8", lambda x, y, z: ((np.sin(x * 3.1 + z * 1.3) * np.sin(z * 2.7 - x) > 0.72) & (y > low)) * 0.8


def axolotl_head(p, head):
    """The head of an axolotl, its gills shine."""
    face = [("#fff0f8", lambda x, y, z: ((y < head[1] - 0.75) & (z < head[2] + 0.6)) * 1.0),
            ("#ff7cb4", lambda x, y, z: np.clip(1.5 - np.hypot((np.abs(x) - 2.3) / 0.75, (y - head[1] + 0.5) / 0.45), 0, 1) * (z < head[2] - 0.8))]
    orb(p, "axolotl", head, (3.3, 2.2, 2.6), 12, 6, 2.5, paint=coat_of([freckles(head[1] - 1.5), *face], 205))
    smile = [head + (1.9 * math.sin(a), -0.55 + 0.62 * (1 - math.cos(a)), -2.66 + 0.32 * abs(math.sin(a)) ** 2) for a in np.linspace(-1.2, 1.2, 9)]
    rope(p, "cherryred", smile, 0.26, 0.2, (0, 0, -1), edge=0)
    eyes(p, head + (2.0, 0.55, -2.2), 1.35, gaze(6, 7, "#ff50b0"), (0, -34, 0), light=8)
    leaf = frond()
    for i, (up, back, long) in enumerate(((0.9, 0.25, 4.6), (0.3, 0.45, 5.0), (-0.3, 0.55, 4.2))):
        root = head + (2.75, 0.95 - 0.75 * i, 1.0)
        way = np.array((1, up, back))
        tip = p.horn("axolotl", (root, root + unit(way) * 0.9, root + unit(way) * 1.7), 1.0, 0.55, 2, True, tip=False)[-1]
        for spin in (0, 62, -62):
            face_ = along(way, (0, 0.2, -1)) @ turned(0, spin, 0)
            p.picture(leaf, tip + unit(way) * (long / 2 - 1.2), (long * 0.6, long, 0.0), face_, True, "ns", 14)


def bright_axolotl():
    """An axolotl from a cave where everything glows: gills like fans of light, a fin along its back and its tail, a star of
    the sea on its head, pearls around its neck, bubbles that rise around it."""
    p = Piece(715, "#5c1840")
    belly = ("#fff0f8", lambda x, y, z: np.clip((2.4 - y) * 1.6, 0, 1))
    freckle = freckles(3.2)
    tube(p, "axolotl", [(0, 3.4, -3.6), (0, 3.2, -2.4), (0, 3.0, -0.6), (0, 2.9, 1.2), (0, 2.9, 3.0), (0, 3.0, 4.2)],
         [(1.6, 1.4), (2.2, 1.9), (2.35, 2.0), (2.25, 1.95), (1.8, 1.7), (1.2, 1.3)], 10, k=2.3, paint=coat_of([belly, freckle], 205))
    solid(p, (0, 3.0, 0.0), (3.0, 2.6, 6.6))
    for part, x, z in (("przod_p", 1.9, -2.2), ("tyl_p", 1.8, 2.4)):
        p.part = part
        tube(p, "axolotl", [(x, 2.8, z), (x + 0.75, 1.8, z - 0.1), (x + 0.8, 0.7, z - 0.4)], [(0.8, 0.85), (0.66, 0.7), (0.56, 0.6)], 7, (0, 0, -1), 2.3, "a", pair=True)
        orb(p, "axolotl", (x + 0.8, 0.42, z - 0.75), (0.72, 0.42, 0.9), 7, 3, 2.5, pair=True)
        for i in (-1, 0, 1):
            p.box("gill", (x + 0.8 + i * 0.45, 0.32, z - 1.65), (0.36, 0.34, 0.6), (0, -i * 16, 0), True, light=7, edge=0.3)
    # the fin: a sheet of light with ribs, over the back and around the tail
    p.part = ""

    def fin(spots, foot, k=0.0):
        for a, b, c, d in zip(spots, spots[1:], foot, foot[1:]):
            corners = [np.array(q, float) for q in (c, d, b, a)]
            plate(p, "gill", corners, k, (0.95, 0.35), light=12, sides="ns", thick=0.16)
        rope(p, "gill", spots, 0.34, 0.3, (1, 0, 0), light=14, edge=0.2, ghost=True)

    fin([(0, y, z) for y, z in ((5.0, -1.6), (6.3, 0.0), (6.6, 1.8), (6.2, 3.6))], [(0, y, z) for y, z in ((4.7, -1.6), (4.7, 0.0), (4.6, 1.8), (4.4, 3.6))])
    p.part = "ogon"
    line = [(0, 3.0, 3.6), (0, 3.1, 5.2), (0, 3.4, 6.8), (0, 3.9, 8.4), (0, 4.5, 10.0)]
    tube(p, "axolotl", line, [(1.35, 1.45), (1.0, 1.2), (0.7, 0.9), (0.45, 0.6), (0.12, 0.14)], 8, k=2.3, paint=coat_of([belly, freckle], 205))
    fin([(0, y, z) for y, z in ((6.2, 3.7), (6.3, 5.4), (6.7, 7.4), (6.7, 9.4), (5.6, 11.4))], [(0, y, z) for y, z in ((4.2, 3.7), (4.0, 5.4), (4.0, 7.2), (4.1, 8.8), (4.5, 10.0))])
    fin([(0, y, z) for y, z in ((1.3, 4.6), (0.9, 6.4), (1.5, 8.4), (3.0, 10.2), (5.6, 11.4))], [(0, y, z) for y, z in ((1.9, 4.4), (2.4, 6.0), (2.9, 7.4), (3.6, 8.8), (4.5, 10.0))])
    # the head
    p.part = "glowa"
    head = np.array((0, 4.7, -5.2))
    axolotl_head(p, head)
    thick_star(p, head + (-1.5, 2.15, -0.4), 1.7, along((0.25, 0.1, -1), (-0.35, 1, -0.2)) @ turned(0, 180, 0), ("talon", "bloom"), deep=0.6, light=6)
    # pearls and a shell
    p.part = ""
    m = along((0, 1, -0.35))
    ring = evenly([np.array((0, 3.55, -3.2)) + m @ np.array((math.sin(a) * 2.0, 0, -math.cos(a) * 1.75)) for a in np.linspace(0, 2 * math.pi, 24, False)], 16)
    for i, q in enumerate(ring):
        p.box("snowball" if i % 2 else "blush", q, (0.72, 0.72, 0.72), (45, 0, 45), light=5, edge=0.2)
    p.gem(ring[0] + (0, -0.55, -0.35), 1.25, (18, 0, 0), "azurite", light=14)
    p.part = "krag"
    bubbles = bubble()
    for i, (g, r, y, size) in enumerate(((40, 5.2, 5.6, 1.9), (135, 5.6, 8.0, 1.5), (220, 5.0, 6.6, 1.2), (310, 5.4, 9.2, 1.7))):
        at = (r * math.sin(math.radians(g)), y, -r * math.cos(math.radians(g)))
        for turn in (0, 90):
            p.picture(bubbles[i * 2 :] + bubbles[: i * 2], at, (size, size, 0.0), (0, turn + 45, 0), light=15)
    return p


def geode_armadillo():
    """An armadillo that slept in a cave of crystals: they grew through the bands of its shell, one even at the tip of its
    tail."""
    p = Piece(717, "#1c0c24")
    tube(p, "sandy", [(0, 4.6, -4.0), (0, 4.1, -2.6), (0, 3.7, -0.8), (0, 3.6, 1.4), (0, 3.8, 3.0), (0, 4.0, 4.2)],
         [(1.4, 1.4), (2.1, 1.9), (2.5, 2.0), (2.5, 2.0), (2.1, 1.9), (1.2, 1.2)], 10, k=2.3)
    solid(p, (0, 3.9, 0.0), (3.2, 2.8, 6.8))
    for part, x, z in (("przod_p", 1.5, -2.6), ("tyl_p", 1.6, 2.6)):
        p.part = part
        tube(p, "sandy", [(x, 3.6, z), (x + 0.25, 2.0, z - 0.1), (x + 0.2, 0.8, z - 0.1)], [(1.1, 1.2), (0.86, 0.9), (0.74, 0.78)], 7, (0, 0, -1), 2.3, "a", pair=True)
        paw(p, "sandy", (x + 0.2, 0.5, z - 0.5), (0.9, 0.5, 1.05), toes="#7c4c1c", pair=True)
        for i in (-1, 0, 1):
            p.horn("ivory", ((x + 0.2 + i * 0.52, 0.45, z - 1.35), (x + 0.2 + i * 0.56, 0.3, z - 2.0)), 0.42, 0.2, 1, True)
    # the shell: bands that lie over each other, between them the light of the stones inside
    p.part = ""
    bands = ((-3.7, 4.2, 2.35, 2.35), (-2.5, 4.0, 3.05, 3.3), (-1.2, 3.9, 3.4, 3.9), (0.1, 3.85, 3.5, 4.1), (1.4, 3.85, 3.45, 3.95), (2.7, 3.95, 3.1, 3.4), (4.0, 4.1, 2.4, 2.5), (4.9, 4.2, 1.2, 1.3))
    rings = [over(z, y, a, b, 100, 12) for z, y, a, b in bands]
    skin(p, "nova", [[q * (0.985, 0.995, 1) for q in ring] for ring in rings], False, light=14, span=(0.5, 0.5))
    for i, (a, b) in enumerate(zip(rings, rings[1:])):
        low = [q + (r - q) * 0.72 for q, r in zip(a, b)]
        lift = [(q - (0, 3.9, q[2])) * 0.05 for q in low]
        skin(p, "shell", [[q + v * 0.2 for q, v in zip(a, lift)], [q + v for q, v in zip(low, lift)]], False, span=(0.62, 0.74), tone=lambda r, k: 0.08 * (-1) ** k)
        if 0 < i < 6:
            rope(p, "shell", [q + v * 1.2 for q, v in zip(low, lift)], 0.36, 0.4, (0, 0, 1), edge=0.8, ghost=True)
    for s in (0, -1):
        rope(p, "shell", [r[s] for r in rings[:-1]], 0.6, 0.55, (1, 0, 0), edge=0.8)
    for x, z, r, long, lean, mat in ((0.1, 0.6, 1.0, 4.4, 0.0, "amethyst"), (1.5, -0.7, 0.75, 3.2, 0.5, "azurite"), (-1.4, -0.3, 0.8, 3.4, -0.45, "amethyst"), (-1.7, 1.8, 0.7, 2.7, -0.62, "azurite"),
                                     (1.6, 1.9, 0.75, 3.0, 0.55, "amethyst"), (0.1, -1.9, 0.7, 2.6, 0.05, "azurite"), (0.2, 3.0, 0.65, 2.4, 0.0, "amethyst"), (2.8, 0.6, 0.6, 2.2, 1.2, "amethyst"), (-2.8, 0.4, 0.6, 2.2, -1.2, "azurite"), (-0.6, -1.0, 0.5, 2.0, -0.2, "amethyst")):
        high = 3.85 + 3.95 * math.sqrt(max(0.05, 1 - (x / 3.5) ** 2)) - 0.09 * (z - 0.3) ** 2
        crystal(p, (x, high - 0.6, z), (lean, 1, 0.12 * (z - 0.4)), r, long, mat, (0, 0.2, -1), light=13, sides=5)
    # the tail
    p.part = "ogon"
    line = p.path(((0, 4.0, 4.2), (0, 3.6, 6.4), (0, 3.4, 8.2), (0, 4.6, 10.2)), 6)
    for i, (a, b) in enumerate(zip(line, line[1:])):
        r = 1.0 - 0.11 * i
        tube(p, "shell", [a, b], [r, r * 0.82], 8, (0, 1, 0), 2.2, "z" if i == 5 else "")
    end = line[-1]
    crystal(p, end - unit(line[-1] - line[-2]) * 0.3, line[-1] - line[-2], 0.75, 2.8, "amethyst", (0, 0.4, -1), light=14, sides=5)
    crystal(p, end + (0.2, 0.0, 0), line[-1] - line[-2] + (0.6, 0.1, 0), 0.4, 1.6, "azurite", (0, 0.4, -1), light=14, sides=5)
    # the head: a long nose, big ears, a plate of shell on its brow
    p.part = "glowa"
    head = np.array((0, 5.0, -5.0))
    orb(p, "sandy", head, (1.75, 1.65, 1.8), 10, 5, 2.4)
    tube(p, "sandy", [head + (0, -0.1, -1.2), head + (0, -0.35, -2.4), head + (0, -0.6, -3.5), head + (0, -0.65, -4.1)], [(1.25, 1.1), (0.9, 0.8), (0.62, 0.55), (0.42, 0.38)], 8, k=2.4)
    orb(p, "rosy", head + (0, -0.5, -4.15), (0.46, 0.36, 0.34), 6, 3, 2.3)
    rope(p, "inkblack", [head + q for q in ((-0.75, -1.0, -2.6), (-0.3, -1.12, -3.5), (0.3, -1.12, -3.5), (0.75, -1.0, -2.6))], 0.16, 0.14, (0, -0.5, -1), edge=0)
    eyes(p, head + (1.02, 0.25, -1.62), 1.2, gaze(6, 7, "#b060ff"), (0, -26, 0), light=9)
    hat = [over(z, y, a, b, 74, 8) for z, y, a, b in ((-6.9, 5.2, 0.7, 0.75), (-6.2, 5.0, 1.55, 1.75), (-5.0, 5.0, 1.95, 2.0), (-3.9, 5.0, 1.8, 1.9))]
    skin(p, "shell", hat, False, span=(0.6, 0.76), tone=lambda r, k: 0.08 * (-1) ** (k + r))
    rope(p, "shell", hat[-1], 0.42, 0.4, (0, 0, 1), edge=0.8)
    for s in (0, -1):
        rope(p, "shell", [r[s] for r in hat], 0.4, 0.36, (1, 0, 0), edge=0.8)
    crystal(p, head + (0, 1.7, -0.9), (0, 1, -0.35), 0.5, 1.9, "amethyst", (0, 0.3, -1), light=14, sides=5)
    crystal(p, head + (0.55, 1.6, -0.6), (0.5, 1, -0.2), 0.36, 1.2, "azurite", (0, 0.3, -1), light=14, sides=5)
    ear(p, "sandy", "rosy", head + (1.25, 1.3, 0.8), (0.55, 1, 0.25), 1.5, 2.6, 0.6, (0.1, 0.1, -1), 0.34, True)
    p.part = "krag"
    light = wings3d_kit.sparkle("#ffffff", "#d090ff")
    for i, (g, r, y) in enumerate(((20, 4.8, 8.4), (110, 5.0, 6.4), (200, 4.6, 9.4), (290, 5.0, 7.2))):
        for turn in (0, 90):
            p.picture(light[i * 2 :] + light[: i * 2], (r * math.sin(math.radians(g)), y, -r * math.cos(math.radians(g))), (1.7, 1.7, 0.0), (0, turn + 45, 0), light=15)
    return p


def hatched_dino():
    """A dinosaur that has just hatched: half of its egg is still its hat, embers glow in the spikes along its back."""
    p = Piece(719, "#04241c")
    cream = ("#fff0c0", lambda x, y, z: ((z < 0.4 - 0.55 * (y - 3.5)) & (np.abs(x) < 1.75) & (y < 9.2)) * 1.0)
    bars = ("#0c5c50", lambda x, y, z: ((np.sin(y * 1.7 + z * 1.5) > 0.5) & (np.abs(x) > 0.9)) * 0.75)
    spine = [(0, 9.4, -2.6), (0, 8.2, -2.0), (0, 6.6, -0.9), (0, 5.4, 0.7), (0, 5.0, 2.4)]
    tube(p, "dino", spine, [(1.5, 1.6), (1.95, 1.95), (2.5, 2.5), (2.65, 2.55), (1.9, 1.85)], 10, (0, 0, 1), 2.3, paint=coat_of([bars, cream], 118))
    solid(p, (0, 6.4, -0.3), (3.4, 4.4, 3.4), turned(-32, 0, 0))
    p.part = "tyl_p"
    orb(p, "dino", (2.0, 4.3, 0.9), (1.35, 2.0, 1.9), 9, 5, 2.3, turned(18, 0, 0), pair=True, paint=coat_of([bars], 150))
    tube(p, "dino", [(2.15, 3.0, 1.6), (2.2, 1.7, 1.9), (2.2, 0.8, 0.9)], [(0.95, 1.0), (0.75, 0.8), (0.72, 0.72)], 8, (0, 0, -1), 2.3, "a", pair=True)
    paw(p, "dino", (2.2, 0.62, 0.2), (1.05, 0.62, 1.55), toes="#0c4438", pair=True)
    for i in (-1, 0, 1):
        p.horn("ivory", ((2.2 + i * 0.62, 0.5, -1.05), (2.2 + i * 0.66, 0.45, -1.6), (2.2 + i * 0.68, 0.15, -2.0)), 0.55, 0.22, 2, True)
    p.part = "przod_p"
    tube(p, "dino", [(1.75, 7.2, -2.3), (2.2, 6.2, -3.1), (1.9, 5.9, -4.2)], [(0.62, 0.66), (0.5, 0.52), (0.42, 0.44)], 7, (0, 1, 0), 2.3, pair=True)
    for i in (-1, 1):
        p.horn("ivory", ((1.9 + i * 0.22, 5.85, -4.3), (1.85 + i * 0.26, 5.5, -4.85)), 0.32, 0.16, 1, True)
    p.part = "ogon"
    tail = p.path(((0, 5.0, 2.0), (0, 4.2, 5.0), (0, 3.4, 7.4), (0, 4.4, 10.4)), 7)
    tube(p, "dino", tail, [(1.8, 1.75), (1.55, 1.5), (1.3, 1.25), (1.05, 1.0), (0.8, 0.78), (0.55, 0.55), (0.34, 0.34), (0.1, 0.1)], 9, k=2.3, paint=coat_of([bars], 150))
    for i, r in ((1, 1.5), (2, 1.25), (3, 1.0), (4, 0.78), (5, 0.55)):
        way = unit(tail[i + 1] - tail[i - 1])
        up = unit(np.array((0, 1, 0)) - way * way[1])
        foot = tail[i] + up * (r - 0.15)
        p.horn(["ember", "sun"], (foot, foot + up * 0.7 * (1.4 - 0.12 * i) + way * 0.1, foot + up * 1.35 * (1.4 - 0.12 * i) + way * 0.45), 1.0 - 0.08 * i, 0.26, 2, flat=0.55, face=(1, 0, 0), light=12)
    # spikes on the back, in two rows that meet
    p.part = ""
    for i, (y, z, long) in enumerate(((10.0, -0.9, 1.7), (9.0, 0.3, 2.1), (7.9, 1.6, 2.3), (6.9, 2.7, 2.0))):
        out = unit((0, 0.75, 1.0))
        foot = np.array((0, y - 0.5, z - 0.35))
        p.horn(["ember", "ember", "sun"], (foot, foot + out * long * 0.6, foot + out * long + (0, 0.45, 0)), 1.35, 0.3, 3, flat=0.5, face=(1, 0, 0), light=12)
    # the head
    p.part = "glowa"
    head = np.array((0, 11.4, -3.6))
    snoot = [("#0c5c50", lambda x, y, z: ((np.sin(z * 2.2) > 0.55) & (y > head[1] + 0.4) & (np.abs(x) > 0.8)) * 0.7)]
    orb(p, "dino", head, (2.9, 2.35, 2.5), 12, 6, 2.6, paint=coat_of(snoot, 150))
    tube(p, "dino", [head + (0, -0.2, -1.7), head + (0, -0.35, -3.0), head + (0, -0.45, -4.2), head + (0, -0.5, -4.8)], [(2.3, 1.45), (2.1, 1.2), (1.75, 0.98), (1.2, 0.66)], 10, k=2.7)
    tube(p, "dino", [head + (0, -1.75, -1.2), head + (0, -2.05, -2.8), head + (0, -2.05, -4.2)], [(1.95, 0.62), (1.75, 0.52), (1.3, 0.4)], 9, k=2.6, tone=lambda r, i: -0.12)
    p.box("cherryred", head + (0, -1.5, -2.7), (2.9, 0.4, 2.8), (6, 0, 0), edge=0)
    p.box("rosy", head + (0, -1.55, -3.6), (1.2, 0.3, 1.6), (4, 0, 0), edge=0.3)
    for x, z in ((1.05, -4.55), (1.62, -3.8), (1.85, -3.0)):
        p.horn("ivory", (head + (x, -1.15, z), head + (x, -1.75, z)), 0.46, 0.2, 1, True)
    for x, z in ((0.55, -4.35), (1.25, -3.9)):
        p.horn("ivory", (head + (x, -1.75, z), head + (x, -1.25, z - 0.05)), 0.36, 0.18, 1, True)
    p.box("inkblack", head + (0.62, 0.22, -4.72), (0.36, 0.3, 0.3), (0, -10, 0), True, edge=0)
    eyes(p, head + (2.0, 0.55, -2.1), 1.75, gaze(7, 8, "#ffb020"), (0, -30, 0), light=9)
    for s in (-1, 1):
        orb(p, "rosy", head + (s * 2.25, -0.6, -2.35), (0.5, 0.36, 0.3), 6, 3, 2.0, turned(0, -30 * s, 0))
    # half of its egg
    m = turned(7, 0, -9)
    at = head + (0.15, 1.15, 0.45)
    rim = around(lambda g: 0.0 + 0.62 * (-1) ** round(g / 22.5), 3.05, 2.2, 16)
    shell = [rim, around(1.25, 2.95, 2.2, 16), around(2.3, 2.35, 2.2, 16), around(3.1, 1.4, 2.2, 16), around(3.5, 0.15, 2.2, 16)]
    dots = [("#38b49c", lambda x, y, z: ((np.sin(x * 2.3 + 1) * np.sin(z * 2.1) * np.cos(y * 1.6) > 0.42)) * 0.9), ("#ffb060", lambda x, y, z: ((np.sin(x * 2.9 - 1) * np.cos(z * 2.5 + 2) * np.sin(y * 2.4) > 0.55)) * 0.9)]
    skin(p, "eggshell", [[at + m @ np.array(q) for q in ring] for ring in shell], span=(0.86, 0.56), paint=coat_of(dots, 215))
    skin(p, "eggshell", [[at + m @ (np.array(q) * (0.94, 1, 0.94)) for q in ring][::-1] for ring in shell[:2]], span=(0.4, 0.3))
    rope(p, "eggshell", [at + m @ np.array(q) for q in rim], 0.34, 0.34, m[:, 1], True, edge=0.4, ghost=True)
    for i in range(3):  # a crest of small spikes that broke through it
        p.horn(["ember", "sun"], (at + m @ (0, 3.0 - 0.7 * i, 0.9 + 0.75 * i), at + m @ (0, 4.4 - 0.6 * i, 1.4 + 1.05 * i)), 0.95, 0.3, 2, flat=0.55, face=(1, 0, 0), light=12)
    return p


PIECES = {
    "pet_kurczak": (knight_hen, "pet"),
    "pet_zabka": (frog_king, "pet"),
    "pet_aksolotl": (bright_axolotl, "pet"),
    "pet_pancernik": (geode_armadillo, "pet"),
    "pet_dinozaur": (hatched_dino, "pet"),
}
JOINTS = {
    "pet_kurczak": {"glowa": ("head", (0, 7.6, -2.4)), "tyl_p": ("back_p", (1.15, 4.4, 0.4)), "ogon": ("tail", (0, 6.8, 3.2)), "skrzydlo_p": ("wing_p", (2.5, 7.4, -0.8))},
    "pet_zabka": {"glowa": ("head", (0, 5.2, -2.4)), "przod_p": ("front_p", (2.3, 3.6, -2.6)), "tyl_p": ("back_p", (3.2, 3.0, 2.2))},
    "pet_aksolotl": {"glowa": ("head", (0, 3.8, -3.4)), "przod_p": ("front_p", (1.9, 2.6, -2.2)), "tyl_p": ("back_p", (1.8, 2.6, 2.4)), "ogon": ("tail", (0, 3.0, 3.6)), "krag": ("orbit", (0, 6.0, 0))},
    "pet_pancernik": {"glowa": ("head", (0, 4.7, -3.8)), "przod_p": ("front_p", (1.6, 3.2, -2.6)), "tyl_p": ("back_p", (1.7, 3.2, 2.6)), "ogon": ("tail", (0, 4.0, 4.2)), "krag": ("orbit", (0, 7.0, 0))},
    "pet_dinozaur": {"glowa": ("head", (0, 9.8, -2.4)), "przod_p": ("front_p", (1.75, 7.2, -2.3)), "tyl_p": ("back_p", (2.0, 4.8, 0.9)), "ogon": ("tail", (0, 5.0, 2.2))},
}
SIZES = {"pet_kurczak": 0.72, "pet_zabka": 0.78, "pet_aksolotl": 0.9, "pet_pancernik": 0.88, "pet_dinozaur": 0.76}
