"""Pets that fly beside their player: a bat of old nobility, the queen of the bees, a pirate's macaw, a spirit of light, a
golden fish in its bowl (part two: gear3d_skies.py). They look towards -z, their zero is the middle of the body. Tools:
gear3d_beasts.py, gear3d_form.py; how their parts move: PetPose.java."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_beasts import coat_of, ear, eyes, gaze, lock, orb, tube
from gear3d_cloaks import lantern
from gear3d_form import around, glass, plate, rope, skin, solid, thick_star
from gear3d_hats import SKULL, pixels
from gear3d_kit import MATERIALS, Piece, along, mix, rgb, turned, unit
from gear3d_parts import outlined, plume, shard, wing

MATERIALS.update({
    "batfur": (("#180c2c", "#2c1a48", "#442c68", "#62448c", "#8864b0", "#ccb0e8"), "fur", 0.2, 0.3),
    "bumble": (("#a85c04", "#dc8c08", "#ffb81c", "#ffd448", "#ffec8c", "#ffffff"), "fur", 0.2, 0.3),
    "macaw": (("#6c0810", "#a41018", "#e02828", "#ff4c3c", "#ff8c6c", "#ffdcc0"), "fur", 0.2, 0.3),
    "crock": (("#6c2c10", "#9c4818", "#cc6c28", "#ec9444", "#ffbc74", "#ffe8c4"), "plain", 0.24, 0.6),
    "parchment": (("#a07838", "#ccA45c", "#ecc884", "#fce4b0", "#fff4d8", "#ffffff"), "cloth", 0.2, 0.4),
    "spirit": (("#2488d8", "#48b4f4", "#7cd8ff", "#b0ecff", "#e0fbff", "#ffffff"), "plain", 0.12, 0.2),
    "sand": (("#a87830", "#d0a050", "#ecc878", "#fce4a4", "#fff6d0", "#ffffff"), "stone", 0.2, 0.2),
    "koi": (("#c03c04", "#ec6408", "#ff8c18", "#ffb03c", "#ffd888", "#ffffff"), "scales", 0.16, 0.3),
    "coral": (("#a81c4c", "#dc3c6c", "#ff6c90", "#ff9cb4", "#ffccd8", "#ffffff"), "plain", 0.2, 0.3),
    "seaweed": (("#04543c", "#088058", "#14b07c", "#48dca4", "#a0ffd4", "#ffffff"), "leafy", 0.2, 0.2),
})
MEMBRANE = ("#2c0c3c", "#6c1450", "#b8204c", "#ff5c5c")


def vampire_bat():
    """A bat of old nobility: a high collar lined with blood red, a ruby at its throat, two small fangs."""
    p = Piece(731, "#14041c")
    fluff = ("#d8c4ec", lambda x, y, z: ((z < -0.7) & (np.abs(x) < 1.35) & (y < 0.9) & (y > -2.1)) * 0.9)
    orb(p, "batfur", (0, -0.7, 0), (2.1, 2.4, 1.9), 10, 6, 2.3, paint=coat_of([fluff], 80))
    for x in (-0.5, 0, 0.5):  # a shirt with a lace front
        p.slice(lock(1.3, 2.2, ("#b0a8d0", "#ffffff", "#ffffff"), 2), (x, 1.2 - 0.2 * abs(x), -2.0), (x * 0.5, -1, -0.25), (0, 0.2, -1), 0.0, sides="ns")
    p.gem((0, 1.0, -2.45), 1.35, (8, 0, 0), "ruby", light=13)
    for s in (-1, 1):
        tube(p, "batfur", [(s * 0.9, -2.7, 0.1), (s * 0.95, -3.5, -0.2)], [0.5, 0.36], 6, (0, 0, -1), lids="z")
        for i in (-1, 0, 1):
            p.horn("gold", ((s * 0.95 + i * 0.3, -3.5, -0.3), (s * 0.95 + i * 0.42, -4.0, -0.8)), 0.32, 0.16, 1)
    # the collar and its short cape
    high = lambda g: 5.2 - 1.2 * abs(math.cos(math.radians(g))) ** 3 + (0.9 if abs(abs(g - 180) - 118) < 14 else 0)  # noqa: E731
    rows = [around(1.0, 1.75, 2.3, 10, (0, 0.2), part=(50, 310)), around(2.6, 2.7, 2.4, 10, (0, 0.5), part=(52, 308)), around(high, 3.75, 2.6, 10, (0, 0.8), part=(58, 302))]
    skin(p, "nightcloth", rows, False, span=(0.62, 0.7), tone=lambda r, i: 0.08 * (-1) ** i)
    skin(p, "cherry", [[(x * 0.96, y, z * 0.96) for x, y, z in ring][::-1] for ring in rows], False, span=(0.8, 0.5), light=3)
    rope(p, "gold", rows[-1], 0.36, 0.36, (0, 1, 0), edge=0.6)
    for s in (0, -1):
        rope(p, "gold", [r[s] for r in rows], 0.34, 0.34, (0, 0, -1), edge=0.6)
    tail = [around(1.2, 1.7, 2.3, 8, (0, 0.5), part=(100, 260)), around(-1.2, 2.5, 2.3, 8, (0, 0.7), part=(100, 260)), around(lambda g: -3.9 + 1.1 * (round((g - 100) / 20) % 2), 3.1, 2.3, 8, (0, 1.2), part=(100, 260))]
    skin(p, "nightcloth", [[q for q in ring] for ring in tail[::-1]], False, span=(0.7, 0.5), tone=lambda r, i: 0.08 * (-1) ** i)
    skin(p, "cherry", [[(x * 0.96, y, z * 0.96) for x, y, z in ring] for ring in tail], False, span=(0.5, 0.5))
    # the head
    p.part = "glowa"
    head = np.array((0, 3.7, -0.5))
    face = [("#a888c8", lambda x, y, z: ((np.hypot((np.abs(x) - 0.95) / 1.15, (y - head[1] - 0.1) / 1.25) < 1) & (z < head[2] - 0.9)) * 0.9), ("#a888c8", lambda x, y, z: ((y < head[1] - 0.6) & (np.abs(x) < 1.6) & (z < head[2] - 0.9)) * 0.9)]
    orb(p, "batfur", head, (2.55, 2.2, 2.2), 12, 6, 2.5, paint=coat_of(face, 80))
    eyes(p, head + (1.2, 0.15, -2.08), 1.5, gaze(7, 7, "#ff2848"), (0, -18, 0), light=12)
    p.box("rosy", head + (0, -0.55, -2.3), (0.75, 0.5, 0.45), (14, 0, 0), light=3)
    rope(p, "inkblack", [head + (x, -1.15 + 0.12 * abs(x), -2.12 + 0.12 * abs(x)) for x in (-0.8, -0.4, 0, 0.4, 0.8)], 0.18, 0.16, (0, 0, -1), edge=0)
    p.horn("ivory", (head + (0.5, -1.15, -2.2), head + (0.48, -1.95, -2.22)), 0.4, 0.14, 1, True)
    ear(p, "batfur", "rosy", head + (1.45, 1.45, 0.3), (0.5, 1, 0.05), 2.5, 3.6, 0.8, (0, 0, -1), 0.36, True, tuft=("#8864b0", "#ccb0e8", "#ffffff"))
    for x, lean in ((-0.5, -0.5), (0.1, 0.1), (0.6, 0.5)):
        p.slice(lock(1.0, 1.5, ("#2c1a48", "#62448c", "#ccb0e8"), 1), head + (x, 1.9, -1.0), (lean, 1, -0.5), (0, 0.4, -1), 0.0, sides="ns")
    # the wings
    p.part = "skrzydlo_p"
    shoulder, wrist = (1.6, 0.8, 0.5), (4.6, 3.6, 0.9)
    p.horn("batfur", (shoulder, (2.9, 1.7, 0.8), wrist), 1.0, 0.7, 3, True, tip=False)
    wing(p, wrist, ((10.4, 4.6, 0.9), (10.6, -0.4, 1.5), (7.4, -3.6, 1.6), (4.0, -3.4, 1.3)), MEMBRANE, "batfur", "ivory", 0.62, (1.5, -1.6, 0.7), 0.3, "#ff7c70", bend=0.35)
    p.horn(["batfur", "ivory"], (wrist, (4.9, 4.7, 0.5), (4.5, 5.4, 0.2)), 0.6, 0.2, 2, True)
    return p


def honeycomb_wing(w=26, h=14):
    """A wing of clear gold with cells like a honeycomb, its root at the left."""
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y in range(h):
        for x in range(w):
            u, v = x / (w - 1), (y + 0.5 - h / 2) / (h / 2)
            half = math.sin(math.pi * min(1, 0.1 + u * 0.92)) ** 0.6 * (0.55 + 0.45 * u)
            if abs(v) <= half:
                rim = abs(v) > half - 0.16 or u > 0.95
                vein = (x + (y // 4 % 2) * 3) % 6 == 0 or y % 4 == 0
                c = "#f0a81c" if rim else "#ffd86c" if vein else mix("#e0f8ff", "#ffffff", 0.5 + 0.5 * math.sin(x * 0.7 + y))
                image.putpixel((x, y), tuple(int(q) for q in (rgb(c) if isinstance(c, str) else c)) + (255,))
    return image


def bee_queen():
    """The queen of the bees: a crown, a collar of white fur, wings of golden cells, in her arms a pot of honey."""
    p = Piece(733, "#3c1c04")
    orb(p, "bumble", (0, 0.5, -1.0), (2.2, 2.1, 1.9), 10, 5, 2.3)
    rows = [(0, 0.6, 0.3), (0, 0.5, 1.3), (0, 0.2, 2.4), (0, -0.2, 3.5), (0, -0.8, 4.6), (0, -1.6, 5.5), (0, -2.4, 6.1)]
    tube(p, lambda r, i: "bumble" if r % 2 else "inky", rows, [(1.7, 1.7), (2.35, 2.3), (2.6, 2.5), (2.5, 2.4), (2.05, 1.95), (1.35, 1.3), (0.5, 0.5)], 10, k=2.2)
    p.horn(["gold", "bloom"], ((0, -2.3, 6.0), (0, -2.9, 6.7), (0, -3.2, 7.4)), 0.7, 0.18, 2, light=9)
    # the ruff
    for r, n, long, tones in ((1.7, 11, 1.9, ("#c8c4dc", "#f4f2ff", "#ffffff")), (1.45, 9, 1.5, ("#e4e0f0", "#ffffff", "#ffffff"))):
        for i in range(n):
            a = 2 * math.pi * (i + 0.5 * (n == 9)) / n
            out = np.array((math.sin(a), math.cos(a), 0.0))
            p.slice(lock(1.4, long, tones), np.array((0, 0.6, -2.5 - 0.15 * (n == 9))) + out * r, out + (0, 0, -0.55), (0, 0, -1), 0.0, sides="ns")
    # legs, two of them hold the pot
    for x, y, z, side in ((1.3, -1.2, 0.2, 1.0), (1.2, -1.4, 1.2, 0.9)):
        rope(p, "inkblack", ((x, y, z), (x + side, y - 0.9, z + 0.2), (x + side * 0.7, y - 2.0, z + 0.4)), 0.36, 0.36, (0, 0, -1), pair=True, edge=0.3)
        p.box("bloom", (x + side * 0.7, y - 2.1, z + 0.4), (0.62, 0.62, 0.62), (20, 30, 0), True, light=4)
    pot = np.array((0, -3.9, -2.0))
    p.part = "wisi"
    rope(p, "inkblack", ((1.5, -0.9, -1.4), (2.0, -2.0, -2.1), (1.5, -2.9, -2.1)), 0.42, 0.42, (0, 0, -1), pair=True, edge=0.3)
    jar = [around(pot[1] + y, r, 2.2, 10, (pot[0], pot[2])) for y, r in ((-1.9, 1.0), (-1.3, 1.65), (-0.2, 1.9), (0.8, 1.55), (1.15, 1.25))]
    skin(p, "crock", jar, lids="a", span=(0.8, 0.4))
    rope(p, "crock", around(pot[1] + 1.25, 1.38, 2.2, 10, (pot[0], pot[2])), 0.5, 0.5, (0, 1, 0), closed=True, edge=0.8)
    plate(p, "honey", around(pot[1] + 1.32, 1.3, 2.2, 10, (pot[0], pot[2])), light=11)
    for g, long in ((0, 1.7), (40, 0.9), (-52, 1.3), (150, 1.2), (-130, 0.8)):
        k = np.array((math.sin(math.radians(g)), 0, -math.cos(math.radians(g))))
        rope(p, "honey", (pot + k * 1.5 + (0, 1.45, 0), pot + k * 1.85 + (0, 0.9, 0), pot + k * 2.0 + (0, 1.0 - long, 0)), 0.62, 0.42, k, light=11, edge=0.3)
        p.box("honey", pot + k * 2.02 + (0, 0.9 - long, 0), (0.8, 0.8, 0.5), along((0, 1, 0), k) @ turned(0, 0, 45), light=12, edge=0.2)
    label = pixels(("..xxx..", ".xhhhx.", "xhhhhhx", "xhhhhhx", ".xhhhx.", "..xxx.."), {"x": "#a85408", "h": "#ffc02c"})
    p.picture(label, pot + (0, -0.35, -1.97), (1.6, 1.4, 0.0), sides="n", light=9)
    # the head with its crown
    p.part = "glowa"
    head = np.array((0, 1.1, -3.9))
    face = [("#fff0c0", lambda x, y, z: ((np.hypot(x / 1.75, (y - head[1] + 0.25) / 1.35) < 1) & (z < head[2] - 0.7)) * 1.0),
            ("#ff9c9c", lambda x, y, z: np.clip(1.5 - np.hypot((np.abs(x) - 1.35) / 0.5, (y - head[1] + 0.72) / 0.34), 0, 1) * (z < head[2] - 0.7))]
    orb(p, "bumble", head, (2.2, 2.0, 1.8), 12, 6, 2.5, paint=coat_of(face, 190))
    eyes(p, head + (0.98, 0.1, -1.74), 1.35, gaze(6, 7, "#8c4c10"), (0, -18, 0), light=5)
    rope(p, "inkblack", [head + (0.55 * math.sin(a), -0.72 - 0.26 * math.cos(a), -1.86) for a in np.linspace(-1.2, 1.2, 5)], 0.18, 0.16, (0, 0, -1), edge=0)
    for s in (-1, 1):
        stalk = [head + (s * x, y, z) for x, y, z in ((0.9, 1.5, -0.9), (1.4, 2.7, -1.6), (2.2, 3.3, -2.3))]
        rope(p, "inkblack", stalk, 0.26, 0.26, (0, 0, -1), edge=0.3)
        orb(p, "bloom", stalk[-1], (0.45, 0.45, 0.45), 6, 3, 2.0, light=14)
    at = head + (0, 1.65, 0.1)
    ring = lambda r, y, n=12: [at + np.array(q) for q in around(y, r, 2.0, n)]  # noqa: E731
    skin(p, "gold", [ring(1.3, 0), ring(1.38, 0.8)], span=(0.84, 0.5), sides="ns", thick=0.2)
    rope(p, "gold", ring(1.42, 0.05), 0.34, 0.34, closed=True, edge=0.7)
    for i, g in enumerate(range(0, 360, 60)):
        spots = [at + (math.sin(math.radians(g + d)) * r, y, -math.cos(math.radians(g + d)) * r) for d, r, y in ((27, 1.4, 0.7), (-27, 1.4, 0.7), (0, 1.62, 2.2))]
        plate(p, "gold", spots, 0.08 * (-1) ** i, (0.9, 0.55), sides="ns", thick=0.26)
        p.box("snowball", spots[2] + (0, -0.3, 0), (0.44,) * 3, (45, g, 45), light=6, edge=0)
        if i % 2 == 0:
            p.box("ruby", at + (math.sin(math.radians(g)) * 1.48, 0.55, -math.cos(math.radians(g)) * 1.48), (0.55, 0.55, 0.3), turned(0, -g, 0) @ turned(0, 0, 45), light=12, edge=0.3)
    # the wings
    p.part = "skrzydlo_p"
    leaf = honeycomb_wing()
    for way, long, z, root in (((1, 0.62, 0.12), 8.2, 0.0, (0.9, 2.3, -0.6)), ((1, 0.12, 0.5), 5.8, 0.5, (1.0, 2.0, 0.2))):
        m = np.stack([unit(way), unit(np.cross((-0.1, 0.35, 1.0), way)), np.cross(unit(way), unit(np.cross((-0.1, 0.35, 1.0), way)))], 1)
        p.picture(leaf, np.array(root) + m @ (long / 2, 0, z), (long, long * 0.54, 0.0), m, True, "ns", 10)
    return p


def pirate_macaw():
    """A macaw that has sailed all the seas: the hat of a captain, a patch over one eye, a golden ring, a map in its claws."""
    p = Piece(735, "#2c0408")
    rnd = p.rnd
    warm = ("#ffb040", lambda x, y, z: ((z < -0.2) & (np.abs(x) < 1.2) & (y < 0.9)) * 0.75)
    tube(p, "macaw", [(0, 3.4, -1.6), (0, 2.2, -1.3), (0, 0.4, -0.5), (0, -1.6, 0.9), (0, -3.2, 2.4)], [(1.55, 1.55), (1.95, 1.95), (2.3, 2.2), (1.9, 1.75), (0.8, 0.75)], 10, (0, 0.6, 1), 2.2, paint=coat_of([warm], 100))
    solid(p, (0, 0.4, -0.4), (2.8, 3.6, 2.6), turned(-30, 0, 0))
    p.part = "ogon"
    for i, (x, long, tones, tip) in enumerate(((0, 9.0, ("#a41018", "#e02828", "#ff6c50"), "#ffc030"), (0.55, 8.2, ("#0c3498", "#1c5cd8", "#68b0ff"), "#a0e8ff"), (1.0, 6.8, ("#a41018", "#e02828", "#ff6c50"), "#1c5cd8"), (1.35, 5.2, ("#0c3498", "#1c5cd8", "#68b0ff"), "#ffc030"))):
        for s in (-1, 1) if x else (1,):
            p.slice(plume(rnd, long, 1.35, tones, "#300810", "#ffffff", tip=tip, tip_at=0.8, slits=0), (s * x * 0.5, -2.8 + 0.12 * i, 2.0), (s * x * 0.18, -0.72, 0.78), (0, 0.6, 0.6), 0.3, lift=8, curve=s * 2 * i)
    p.part = ""
    # its claws hold a map
    for s in (-1, 1):
        tube(p, "macaw", [(s * 0.9, -1.6, -0.6), (s * 0.95, -2.7, -1.0)], [0.75, 0.42], 6, (0, 0, -1), lids="z")
        for i in (-1, 0, 1):
            rope(p, "coal", ((s * 0.95 + i * 0.36, -2.8, -1.0), (s * 0.95 + i * 0.42, -3.2, -1.75), (s * 0.95 + i * 0.4, -3.9, -1.7)), 0.34, 0.34, (0, 0, -1), edge=0.4)
    scroll = np.array((0, -3.55, -1.1))
    p.round("parchment", scroll, 0.62, 5.2, (0, 0, 90))
    for s in (-1, 1):
        p.round("sand", scroll + (s * 2.6, 0, 0), 0.4, 0.3, (0, 0, 90))
    p.box("cherry", scroll, (0.8, 1.42, 1.42), edge=0.4)
    p.round("ruby", scroll + (0, -0.15, -0.75), 0.46, 0.3, (90, 0, 0), light=6)
    leaf = pixels(("xxxxxxxxx", "xhhohhhhx", "xhoohhrhx", "xhhhohrhx", "xhohhohhx", "xhhhhohhx", ".xxxxxxx."), {"x": "#a07838", "h": "#fce4b0", "o": "#a86820", "r": "#d82028"})
    p.picture(leaf, scroll + (1.35, -1.35, -0.35), (2.3, 1.8, 0.0), (-10, 0, 0))
    # the head
    p.part = "glowa"
    head = np.array((0, 4.6, -1.9))
    face = [("#fff4ec", lambda x, y, z: ((np.hypot((y - head[1] + 0.25) / 1.15, (z - head[2] + 1.0) / 1.15) < 1) & (np.abs(x) > 0.8)) * 1.0)]
    orb(p, "macaw", head, (1.85, 1.85, 2.0), 10, 6, 2.4, paint=coat_of(face, 100))
    tube(p, "ivory", [head + (0, 0.55, -1.5), head + (0, 0.45, -2.6), head + (0, -0.35, -3.4), head + (0, -1.35, -3.3)], [(0.9, 0.9), (0.82, 0.78), (0.6, 0.55), (0.12, 0.12)], 8, (0, 1, 0.1), 2.3)
    tube(p, "coal", [head + (0, -0.75, -1.5), head + (0, -1.1, -2.2), head + (0, -1.0, -2.75)], [(0.68, 0.5), (0.5, 0.36), (0.2, 0.14)], 7, k=2.3)
    p.picture(gaze(6, 6, "#ffd030"), head + (1.72, 0.2, -1.05), (1.15, 1.15, 0.35), (0, -72, 0), sides="n", light=8)
    p.box("coal", head + (-1.8, 0.15, -1.0), (0.3, 1.35, 1.4), (0, 18, 0), edge=0.6)
    rope(p, "coal", [head + 1.97 * np.array((math.cos(a), math.sin(a) * 0.98, -0.32 - 0.12 * math.cos(a))) * (1, 1, 1) for a in np.linspace(math.pi * 0.94, math.pi * 0.05, 8)], 0.3, 0.2, (0, 0, -1), edge=0.4)
    ring = [head + (2.05, -1.35 + 0.55 * math.cos(a), 0.1 + 0.55 * math.sin(a)) for a in np.linspace(0, 2 * math.pi, 9)[:-1]]
    rope(p, "gold", ring, 0.26, 0.26, (1, 0, 0), closed=True, edge=0.6)
    # the hat of a captain
    at = head + (0, 1.25, 0.2)
    m = turned(-6, 0, 7)
    steps = np.linspace(0, 360, 18, False)

    def rim(k):
        out = []
        for g in steps:
            a = abs((g + 180) % 360 - 180)
            up = 2.7 - 1.0 * min(1, a / 62) ** 2 if a <= 62 else 1.7 + 0.5 * math.sin(math.pi * (a - 62) / 118)
            r = 2.15 + (1.35 * math.exp(-(((a - 66) / 22) ** 2)) + 1.1 * math.exp(-(((a - 180) / 32) ** 2)) + 0.25) * k
            out.append(at + m @ np.array((math.sin(math.radians(g)) * r, up * k, -math.cos(math.radians(g)) * r)))
        return out

    skin(p, "coal", [[at + m @ np.array(q) for q in around(y, r, 2.4, 12)] for y, r in ((0, 2.0), (1.5, 1.85), (2.3, 1.2), (2.6, 0.3))], span=(0.8, 0.5))
    skin(p, "coal", [rim(0), rim(0.55), rim(1)], span=(0.72, 0.5))
    skin(p, "satin", [[at + (q - at) * (0.96, 1, 0.96) for q in rim(k)] for k in (1, 0.55, 0)], span=(0.5, 0.6))
    rope(p, "gold", rim(1), 0.4, 0.5, closed=True, edge=0.8)
    outlined(p, pixels(SKULL, {"x": "#8c7c60", "h": "#ffffff", "o": "#ece2cc", "d": "#a89878"}), at + m @ (0, 1.5, -2.72), 2.5, m @ turned(-4, 0, 0), 0.35, light=5, step=2)
    for way, long, tones in (((0.4, 1, 0.5), 4.6, ("#e4dcd0", "#ffffff", "#ffffff")), ((0.75, 0.6, 0.9), 4.2, ("#0c3498", "#1c5cd8", "#68b0ff"))):
        p.slice(plume(rnd, long, 1.4, tones, "#5c5068", "#ffffff", slits=1), at + m @ (2.4, 1.0, 0.9), way, (1, -0.3, -0.4), 0.3, sides="nsewu", curve=-26)
    # the wings: red, yellow and blue
    p.part = "skrzydlo_p"
    joint = np.array((1.7, 2.2, -0.4))
    orb(p, "macaw", joint + (1.5, 0.35, 0.1), (1.9, 1.0, 0.8), 9, 4, 2.3, turned(0, 0, 14), pair=True)
    for i, (a, long) in enumerate(((14, 8.6), (2, 8.8), (-11, 8.4), (-25, 7.6), (-41, 6.6), (-60, 5.6), (-80, 4.8))):
        m = turned(0, 0, a) @ turned(0, -14, 0)
        root = joint + turned(0, 0, 10) @ np.array((2.6 - 0.42 * i, 0.25 - 0.1 * i, 0.12 * i))
        p.slice(plume(rnd, long, 1.7, ("#0c3498", "#1c5cd8", "#68b0ff"), "#081c5c", "#e0f8ff", slits=1, blunt=1.2), root, m @ (1, 0, 0), m @ (0, 0, 1), 0.3, pair=True, sides="nsewu" if i < 4 else "ns", curve=5)
    for i, (a, long) in enumerate(((10, 5.0), (-6, 5.0), (-24, 4.7), (-44, 4.2), (-66, 3.6))):
        m = turned(0, 0, a) @ turned(0, -12, 0)
        for z in (-0.62, 0.95):
            p.slice(plume(rnd, long, 1.7, ("#d88c0c", "#ffc428", "#fff08c"), "#8c4c04", "#ffffff", slits=0, blunt=1.2), joint + turned(0, 0, 10) @ np.array((2.2 - 0.5 * i, 0.2 - 0.05 * i, z + 0.06 * i)), m @ (1, 0, 0), (0, 0, 1), 0.0, pair=True, sides="s" if z > 0 else "n")
    for i, (a, long) in enumerate(((4, 3.4), (-20, 3.2), (-48, 2.9))):
        m = turned(0, 0, a) @ turned(0, -10, 0)
        for z in (-0.8, 1.15):
            p.slice(plume(rnd, long, 1.8, ("#a41018", "#e02828", "#ff6c50"), "#5c0810", "#ffd0b0", slits=0, blunt=1.3), joint + turned(0, 0, 10) @ np.array((1.6 - 0.6 * i, 0.2, z)), m @ (1, 0, 0), (0, 0, 1), 0.0, pair=True, sides="s" if z > 0 else "n")
    return p


def light_spirit():
    """A spirit of light: wings cut from crystal, a dress of petals, in its hands a lantern with a star."""
    p = Piece(737, "#0c3878")
    # the dress
    rows = [around(y, r, 2.1, 12) for y, r in ((1.2, 0.85), (0.4, 1.2), (-1.0, 1.7), (-2.6, 2.5))]
    skin(p, "azurite", rows[::-1], span=(0.7, 0.5), tone=lambda r, i: 0.08 * (-1) ** i)
    solid(p, (0, -0.6, 0), (2.0, 3.0, 2.0))
    for n, r, y, long, tones, lean in ((8, 1.9, -1.4, 3.6, ("#1c78e0", "#58b8ff", "#e0f8ff"), 0.42), (8, 1.25, 0.3, 2.6, ("#48c0f0", "#a0e8ff", "#ffffff"), 0.62)):
        for i in range(n):
            a = 2 * math.pi * (i + 0.5 * (n == 8 and r < 1.5)) / n
            out = np.array((math.sin(a), 0, -math.cos(a)))
            p.slice(plume(p.rnd, long, 1.7, tones, "#0c3498", "#ffffff", slits=0, blunt=1.0), out * r * 0.8 + (0, y + 0.5, 0), out * lean + (0, -1, 0), out + (0, lean, 0), 0.0, sides="ns", light=8, lift=16)
    rope(p, "gold", around(0.75, 1.12, 2.0, 10), 0.36, 0.36, closed=True, edge=0.6)
    p.gem((0, 0.8, -1.2), 1.0, (0, 0, 0), "azurite", light=15)
    # a tail of light
    p.part = "ogon"
    for i, (y, r) in enumerate(((-2.4, 1.3), (-3.6, 1.0), (-4.7, 0.68), (-5.6, 0.4))):
        orb(p, "glare" if i % 2 else "spirit", (0.25 * math.sin(i * 1.7), y, 0.3 + 0.35 * i), (r, r * 0.8, r), 7, 3, 2.1, light=9 + i)
    # the head
    p.part = "glowa"
    head = np.array((0, 3.4, -0.1))
    blush = [("#ff9cc8", lambda x, y, z: np.clip(1.5 - np.hypot((np.abs(x) - 1.35) / 0.5, (y - head[1] + 0.75) / 0.36), 0, 1) * (z < head[2] - 0.9) * 0.9)]
    orb(p, "spirit", head, (2.25, 2.1, 2.1), 12, 6, 2.4, paint=coat_of(blush, 220), light=6)
    eyes(p, head + (0.98, 0.0, -2.0), 1.35, gaze(7, 9, "#48b0ff", "#0c1c5c"), (0, -14, 0), light=9)
    rope(p, "sapphire", [head + (0.42 * math.sin(a), -0.95 - 0.2 * math.cos(a), -2.02) for a in np.linspace(-1.2, 1.2, 5)], 0.16, 0.14, (0, 0, -1), edge=0)
    ear(p, "spirit", "blush", head + (1.9, 0.1, 0.1), (1, 0.55, 0.25), 1.2, 2.3, 0.4, (0, -0.2, -1), 0.26, True)
    for i, (x, y, z, way, long) in enumerate(((0, 1.9, -1.2, (0.1, 0.9, 0.6), 3.4), (0.75, 1.8, -0.9, (0.45, 0.8, 0.7), 3.2), (1.35, 1.3, -0.4, (0.8, 0.45, 0.8), 3.0), (1.7, 0.5, 0.4, (0.75, -0.1, 0.9), 2.8), (0.5, 1.7, 0.6, (0.2, 0.55, 1), 3.4), (1.2, 0.9, 1.1, (0.5, 0.1, 1), 3.0), (0, 1.0, 1.6, (0, 0.05, 1), 3.2), (0.7, -0.1, 1.6, (0.3, -0.5, 1), 2.8))):
        p.slice(plume(p.rnd, long, 1.7, ("#2c90e8", "#7cd4ff", "#ffffff"), "#1454b0", "#ffffff", slits=0, blunt=0.9), head + (x, y, z), way, np.array((x * 0.6, 1.0, -0.5)), 0.0, pair=x > 0, sides="ns", light=9, lift=-18, curve=6 * x)
    band = [head + (2.32 * math.sin(a), 0.95, -2.2 * math.cos(a)) for a in np.linspace(-1.7, 1.7, 11)]
    rope(p, "gold", band, 0.34, 0.3, (0, 1, 0), edge=0.7)
    for x, long in ((0, 1.6), (0.62, 1.15), (1.2, 0.8)):
        shard(p, head + (x, 1.05, -2.1 + 0.28 * x * x), (x * 0.25, 1, -0.05), long, 0.7, ("#2c90e8", "#a0e8ff", "#ffffff", "#ffffff"), (0, 0, 1), light=13, core=False, pair=x > 0, thick=0.4)
    # arms, the lantern
    p.part = "wisi"
    rope(p, "spirit", ((1.0, 0.7, -0.5), (1.6, -0.3, -1.4), (0.5, -0.6, -2.6)), 0.55, 0.55, (0, 0, -1), pair=True, light=6, edge=0.2)
    lantern(p, (0, -0.4, -2.8), 1.15)
    for turn in (0, 180):
        thick_star(p, (0, -2.25, -2.8 - (0.62 if turn == 0 else -0.62)), 0.85, turned(0, turn, 0), ("bloom", "sun"), deep=0.3, light=15)
    # the wings
    p.part = "skrzydlo_p"
    tones = ("#1c78e0", "#68d0ff", "#e0fbff", "#ffffff")
    for a, long, wide in ((58, 7.2, 1.9), (30, 7.8, 2.1), (2, 6.4, 1.9), (-26, 5.0, 1.6), (-50, 3.8, 1.3)):
        way = turned(0, 0, a) @ np.array((1.0, 0, 0)) + (0, 0, 0.32)
        shard(p, np.array((0.9, 0.9, 1.2)) + unit(way) * 0.5, way, long, wide, tones, (0, 0, 1), light=12, pair=True, core=a in (30, 58), thick=0.35)
    p.gem((0.95, 0.9, 1.35), 1.1, (0, 180, 0), "azurite", pair=True, light=14)
    p.part = "krag"
    light = wings3d_kit.sparkle("#ffffff", "#8ae0ff")
    for i, (g, r, y) in enumerate(((20, 4.6, 2.6), (110, 5.2, -0.6), (200, 4.8, 4.2), (290, 5.0, 0.8))):
        for turn in (0, 90):
            p.picture(light[i * 2 :] + light[: i * 2], (r * math.sin(math.radians(g)), y, -r * math.cos(math.radians(g))), (1.6, 1.6, 0.0), (0, turn + 45, 0), light=15)
    return p


def wishing_fish():
    """A golden fish with a crown that looks towards -z, its zero is its middle."""
    p = Piece(741, "#4c1404")
    white = ("#ffffff", lambda x, y, z: ((y < -0.25) | (np.abs(np.sin(z * 1.5 + 0.6)) < 0.22)) * 1.0)
    fins = ("#ff7c10", "#ffb84c", "#ffffff")
    tube(p, "koi", [(0, 0, -1.7), (0, 0, -1.2), (0, 0.05, -0.2), (0, 0, 0.8), (0, 0, 1.5)], [(0.4, 0.45), (0.7, 0.85), (0.8, 1.05), (0.5, 0.65), (0.2, 0.36)], 9, k=2.1, paint=coat_of([white], 190), light=5)
    for up, long in ((0.6, 2.2), (-0.6, 2.0), (0.0, 1.6)):
        p.slice(plume(p.rnd, long, 1.2, fins, "#c03c04", "#ffffff", slits=2), (0, up * 0.3, 1.3), (0, up, 1), (1, 0, 0), 0.0, sides="ns", light=6, curve=9)
    p.slice(plume(p.rnd, 1.8, 1.3, fins, "#c03c04", "#ffffff", slits=1), (0, 0.8, -0.2), (0, 0.8, 0.9), (1, 0, 0), 0.0, sides="ns", light=6)
    for s in (-1, 1):
        p.slice(plume(p.rnd, 1.3, 0.8, fins, "#c03c04", "#ffffff", slits=1), (s * 0.65, -0.25, -0.4), (s * 0.8, -0.4, 0.8), (s * 0.4, 1, 0), 0.0, sides="ns", light=6)
        p.picture(gaze(5, 5, "#28a0ff"), (s * 0.66, 0.25, -1.2), (0.8, 0.8, 0.2), (0, s * -58, 0), sides="n", light=8)
    crown = [(math.sin(a) * 0.46, 0.95, -0.95 - math.cos(a) * 0.46) for a in np.linspace(0, 2 * math.pi, 7)[:-1]]
    rope(p, "gold", crown, 0.34, 0.34, (0, 1, 0), closed=True, edge=0.7, light=5)
    for q in crown:
        p.box("bloom", np.array(q) + (0, 0.36, 0), (0.28, 0.56, 0.28), edge=0.2, light=12)
    return p


def golden_fish():
    """The golden fish that makes wishes come true, in its bowl: a castle on the sand, corals, a chest full of gold; the bowl
    stands on a golden base with small wings."""
    p = Piece(739, "#0c2c54")
    gold = lambda y, r, n=14: around(y, r, 2.0, n)  # noqa: E731
    # sand, water plants, a castle, a chest
    skin(p, "sand", [gold(-3.3, 2.0), gold(-2.5, 3.0), gold(-2.1, 2.6), gold(-1.8, 1.2)], lids="z", span=(0.9, 0.6))
    solid(p, (0, -2.7, 0), (4.0, 1.0, 4.0))
    k, c = np.array((1.75, -2.1, 1.75)), 0.55  # the castle stands at the edge: the fish needs the middle
    for x, z, high, r in ((0, 0, 3.0, 0.75), (-1.15, 0.35, 2.0, 0.55), (0.95, -0.5, 1.7, 0.5)):
        tower = lambda y, q: [k + (x * c + a, y * c, z * c + b) for a, _, b in around(0, q * c, 2.2, 8)]  # noqa: B023, E731
        skin(p, "pearl", [tower(0, r), tower(high, r * 0.92)], span=(0.8, 0.5))
        skin(p, "coral", [tower(high - 0.1, r * 1.35), tower(high + 1.3, 0.06)], span=(0.9, 0.6))
        p.box("inkblack", k + np.array((x, high * 0.62, z - r)) * c, (0.25, 0.4, 0.2), edge=0)
    p.box("pearl", k + np.array((-0.55, 0.6, 0.15)) * c, (0.75, 0.7, 0.45), edge=0.7)
    p.box("inkblack", k + np.array((-0.55, 0.45, -0.3)) * c, (0.35, 0.5, 0.2), edge=0)
    chest = np.array((-1.3, -1.72, -1.7))
    m = turned(0, 24, 0)
    p.box("timber", chest, (1.5, 0.8, 1.0), m)
    p.box("timber", chest + m @ (0, 0.75, 0.42), (1.5, 0.45, 1.0), m @ turned(52, 0, 0))
    p.box("bloom", chest + m @ (0, 0.42, 0), (1.2, 0.3, 0.8), m, light=14, edge=0.6)
    for x in (-0.62, 0.62):
        p.box("gold", chest + m @ (x, 0, 0), (0.24, 0.9, 1.1), m, edge=0.6)
    for x, z, high, bend in ((-2.7, 1.0, 3.2, 0.3), (-1.6, 2.4, 2.5, 0.3), (2.7, -0.7, 2.1, -0.4), (0.1, 2.9, 2.9, 0.2)):
        for spin in (20, 110):
            p.slice(plume(p.rnd, high, 0.9, ("#0c8058", "#28c88c", "#a0ffd4"), "#04402c", "#e0fff4", slits=2), (x, -2.2, z), (bend * 0.3, 1, 0), turned(0, spin, 0) @ (0, 0, 1), 0.0, sides="ns", curve=bend * 24, light=3)
    for x, z, way in ((1.5, -2.2, (0.3, 1, 0.1)), (1.5, -2.2, (-0.5, 1, 0.3)), (1.5, -2.2, (0.9, 0.7, 0.2)), (-2.8, -0.4, (-0.1, 1, 0)), (-2.8, -0.4, (0.4, 1, -0.3))):
        foot = np.array((x, -2.3, z))
        p.horn("coral", (foot, foot + unit(way) * 0.8, foot + unit(way) * 1.5 + (0, 0.2, 0)), 0.5, 0.32, 2, light=4)
    # the bowl with its water
    glass(p, [gold(-3.5, 2.0, 16), gold(-2.3, 3.45, 16), gold(-0.4, 4.1, 16), gold(1.5, 3.7, 16), gold(2.7, 2.9, 16)], clear=58, frames=8)
    rope(p, "gold", gold(2.75, 2.95), 0.36, 0.4, closed=True, edge=0.8)
    water = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
    for y in range(24):
        for x in range(24):
            d = math.hypot(x - 11.5, y - 11.5)
            if d < 11.9:
                wave = math.sin(x * 0.9 + 1.7 * math.sin(y * 0.6)) > 0.72
                water.putpixel((x, y), rgb("#ffffff" if d > 11 else "#d8f8ff" if wave else "#58c0ff") + (200 if d > 11 or wave else 110,))
    p.picture([water, water.transpose(Image.FLIP_LEFT_RIGHT)] * 4, (0, 2.05, 0), (6.4, 6.4, 0.0), (90, 0, 0), sides="ns", light=8)
    # the base
    skin(p, "gold", [gold(-4.7, 2.5), gold(-4.2, 2.6), gold(-3.6, 1.95), gold(-3.1, 2.75)], lids="a", span=(0.9, 0.45), tone=lambda r, i: 0.05 * (-1) ** i)
    rope(p, "gold", gold(-3.15, 2.85), 0.5, 0.5, closed=True, edge=0.8)
    for i, g in enumerate(range(0, 360, 45)):
        a = math.radians(g)
        out = np.array((math.sin(a), 0, -math.cos(a)))
        if i % 2 == 0:
            p.gem(out * 2.55 + (0, -4.35, 0), 0.95, along((0, 1, 0), -out), ("ruby", "sapphire")[i // 2 % 2], light=11)
        p.horn("gold", (out * 2.3 + (0, -4.6, 0), out * 2.9 + (0, -5.2, 0), out * 2.7 + (0, -5.7, 0)), 0.5, 0.3, 2)
    # small wings
    p.part = "skrzydlo_p"
    for i, (a, long) in enumerate(((38, 4.6), (16, 4.4), (-6, 3.8), (-28, 3.0))):
        way = turned(0, 0, a) @ np.array((1.0, 0, 0)) + (0, 0, 0.2)
        p.slice(plume(p.rnd, long, 1.4, ("#d8d0e8", "#ffffff", "#ffffff"), "#8c80a8", "#ffffff", tip="#ffc83c", tip_at=0.78, slits=0), (2.7, -3.9 - 0.12 * i, 0.1 * i), way, (0, 0, 1), 0.3, pair=True, sides="nsewu", curve=8)
    p.round("gold", (2.8, -3.95, 0), 0.62, 0.9, (90, 0, 0), True)
    p.part = "krag"  # the fish swims in a circle and looks along the way it goes
    p.put(wishing_fish(), (0, 0.25, -1.15), turned(0, 90, 0), size=0.98)
    return p


PIECES = {
    "latajacy_nietoperz": (vampire_bat, "pet"),
    "latajacy_pszczolka": (bee_queen, "pet"),
    "latajacy_papuga": (pirate_macaw, "pet"),
    "latajacy_allay": (light_spirit, "pet"),
    "latajacy_akwarium": (golden_fish, "pet"),
}
JOINTS = {
    "latajacy_nietoperz": {"glowa": ("head", (0, 1.9, -0.2)), "skrzydlo_p": ("wing_p", (1.6, 0.8, 0.5))},
    "latajacy_pszczolka": {"glowa": ("head", (0, 0.8, -2.6)), "skrzydlo_p": ("wing_p", (0.9, 2.1, 0.0)), "wisi": ("swing", (0, -0.9, -1.6))},
    "latajacy_papuga": {"glowa": ("head", (0, 3.4, -1.6)), "skrzydlo_p": ("wing_p", (1.7, 2.2, -0.4)), "ogon": ("tail", (0, -2.6, 1.8))},
    "latajacy_allay": {"glowa": ("head", (0, 1.5, 0)), "skrzydlo_p": ("wing_p", (0.9, 0.9, 1.2)), "ogon": ("tail", (0, -1.8, 0.2)), "wisi": ("swing", (0, 0.7, -0.5)), "krag": ("orbit", (0, 1.0, 0))},
    "latajacy_akwarium": {"skrzydlo_p": ("wing_p", (2.6, -3.9, 0)), "krag": ("orbit", (0, 0, 0))},
}
SIZES = {"latajacy_nietoperz": 0.8, "latajacy_pszczolka": 0.78, "latajacy_papuga": 0.8, "latajacy_allay": 0.84, "latajacy_akwarium": 0.95}
