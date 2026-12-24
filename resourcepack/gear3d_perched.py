"""Animals that sit on a player's head: a kitten, a puppy, a piglet and a bird in its nest (tools: gear3d_beasts.py)."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_beasts import butterfly, coat_of, ear, eyes, gaze, lock, orb, paw, snout, spot, tube, whiskers
from gear3d_form import around, rope, skin, solid
from gear3d_kit import MATERIALS, Piece, along, mix, rgb, turned, unit
from gear3d_parts import flower, outlined, plume, star

MATERIALS.update({
    "straw": (("#4a2c10", "#74481c", "#a06c30", "#c89450", "#e8bc78", "#fce4b0"), "wood", 0.2, 0.5),
    "bluefeather": (("#0c3478", "#1450b0", "#1c78e0", "#38a4ff", "#7cd0ff", "#d8f4ff"), "fur", 0.2, 0.3),
    "egg": (("#5cb0c0", "#84d0dc", "#a8e8ec", "#ccf8f8", "#f0ffff", "#ffffff"), "plain", 0.24, 0.3),
    "beak": (("#a04c04", "#d87c08", "#ffa818", "#ffc848", "#ffe488", "#ffffff"), "plain", 0.2, 0.4),
    "chick": (("#c88c10", "#ecb820", "#ffd840", "#ffec70", "#fff8b0", "#ffffff"), "fur", 0.2, 0.3),
    "berry": (("#700818", "#a01024", "#d02438", "#f04454", "#ff8080", "#ffd8d0"), "cloth", 0.2, 0.6),
    "hoof": (("#4c1c2c", "#6c2c40", "#8c4058", "#ac5870", "#cc7c90", "#ecb0bc"), "plain", 0.2, 0.5),
})


def bell(p, at, r=1.0, m=None):
    """A golden bell on a collar."""
    m = np.eye(3) if m is None else m
    at = np.array(at, float)
    p.round("gold", at, r, r * 1.5, m)
    p.box("gold", at + m @ (0, r * 0.75, 0), (r * 0.9, r * 0.5, r * 0.9), m)
    p.box("inkblack", at + m @ (0, -r * 0.35, -r * 0.92), (r * 0.3, r * 0.9, 0.2), m)
    p.box("inkblack", at + m @ (0, -r * 0.1, -r * 0.92), (r * 1.1, r * 0.25, 0.2), m)


def coins(size=13, frames=16):
    """A golden coin that turns on its edge."""
    out, c = [], (size - 1) / 2
    for i in range(frames):
        image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        open_ = max(0.16, abs(math.cos(math.pi * i / frames)))
        for y in range(size):
            for x in range(size):
                u, v = (x - c) / open_, y - c
                r = math.hypot(u, v) / (c + 0.3)
                if r <= 1 or abs(x - c) < 1.2 and abs(v) <= c:
                    shine = 0.5 - 0.35 * (x - c + v) / c + (0.35 if abs((x + y - 2 * c) - (i * 2 - frames)) < 2 else 0)
                    colour = mix(mix("#a85c08", "#ffc830", 0.4 + 0.6 * shine), "#fffbd0", max(0, shine - 0.75) * 2)
                    if r > 0.78:
                        colour = mix("#8a4a04", "#ffb01c", 0.35 + 0.5 * shine)
                    elif abs(u) < 1.3 and abs(v) < c * 0.5 or abs(v) < 1.2 and abs(u) < c * 0.42:
                        colour = mix(colour, "#a85808", 0.55)
                    image.putpixel((x, y), tuple(int(q) for q in colour) + (255,))
        out.append(image)
    return out


def kitten():
    """A ginger kitten that lies on the head, its paws over the brow, a bell on its collar; a butterfly sits by its ear."""
    p = Piece(311, "#3c1404")
    stripes = [("#ffffff", lambda x, y, z: np.where(y < 8.9, 1, 0)),
               ("#a84408", lambda x, y, z: ((np.sin(z * 2.1 + 0.3 * np.abs(x)) > 0.45) & (y > 9.6)) * 0.85)]
    orb(p, "ginger", (0, 10.0, 1.2), (3.3, 2.3, 4.2), 12, 6, 2.7, paint=coat_of(stripes))
    head = np.array((0, 11.7, -3.5))
    face = [("#ffffff", lambda x, y, z: ((y < 11.2 - 0.3 * np.abs(x)) & (z < -4.2)) * 1.0),
            ("#ffffff", lambda x, y, z: ((np.abs(x) < 0.45 + 0.12 * (12.5 - y)) & (z < -5) & (y < 13)) * 1.0),
            ("#a84408", lambda x, y, z: ((y > 12.6) & (np.abs(np.abs(x) - 0.9) < 0.28) & (z < -3)) * 0.9),
            ("#a84408", lambda x, y, z: ((np.abs(x) > 2.0) & (np.abs(np.abs(y - 11.6) - 0.6) < 0.22) & (z < -2.4)) * 0.8)]
    orb(p, "ginger", head, (3.1, 2.6, 2.6), 12, 6, 2.8, paint=coat_of(face))
    snout(p, "snowy", head + (0, -1.0, -2.45), (0.95, 0.72, 0.62), "rosy", (0.8, 0.5, 0.5))
    eyes(p, head + (1.45, 0.25, -2.42), 1.5, gaze(7, 8, "#58c838", slit=True), (0, -16, 0))
    whiskers(p, head + (1.5, -1.0, -2.7), 2.8)
    ear(p, "ginger", "rosy", head + (1.75, 1.9, 0.0), (0.42, 1, 0.05), 2.5, 2.6, 0.9, (-0.12, 0, -1), 0.4, True, tuft=("#ffd8a8", "#fff0d8", "#ffffff"))
    for way, at in (((1, -0.55, -0.1), (2.7, 11.0, -3.6)), ((1, -0.95, -0.1), (2.5, 10.3, -3.7))):
        p.slice(lock(1.7, 1.9, ("#f08c28", "#ffb85c", "#fff0d8")), at, way, (0, 0, -1), 0.0, sides="ns", pair=True)
    # the paws hang over the brow
    for s, low in ((1, 7.0), (-1, 7.6)):
        tube(p, "ginger", [(s * 1.9, 9.8, -2.6), (s * 2.0, 9.2, -4.5), (s * 2.05, low + 0.6, -5.2)], [1.1, 1.0, 0.85], 8, (0, 0, -1), lids="")
        paw(p, "snowy", (s * 2.05, low, -5.35), (1.05, 0.85, 0.85))
    orb(p, "ginger", (2.7, 9.6, 3.2), (1.35, 1.7, 2.1), 10, 4, 2.6, pair=True, paint=coat_of(stripes[1:]))
    paw(p, "snowy", (3.1, 8.5, 1.2), (0.85, 0.6, 1.2), pair=True)
    # the tail hangs down on the right
    tail = p.path(((0.6, 9.6, 4.8), (3.6, 10.6, 8.0), (7.6, 8.6, 5.0), (6.6, 3.6, 2.8), (6.4, 2.6, -1.0)), 9)
    tube(p, lambda r, i: "snowy" if r > 6 else "ginger", tail, [0.85, 0.95, 1.0, 1.05, 1.05, 1.05, 1.0, 1.0, 0.85, 0.45], 7, tone=lambda r, i: -0.24 * (r % 2) * (r < 7))
    # the collar
    rope(p, "berry", [(3.0 * math.sin(a), 9.95 - 0.55 * abs(math.cos(a)) * (math.cos(a) > 0), -2.6 - 2.5 * math.cos(a)) for a in np.linspace(-2.2, 2.2, 11)], 0.75, 0.4, edge=0.4)
    bell(p, (0, 9.05, -5.45), 0.85)
    wings = butterfly()
    p.picture(wings, (3.9, 15.6, -4.6), (3.6, 2.65, 0.0), along((0.3, 1, 0.7), (0.3, 0.5, -1)), light=12)
    return p


def puppy():
    """A corgi that lies on the head and shows its tongue: big ears, a white chest, a scarf with a golden tag."""
    p = Piece(313, "#3c1404")
    white = ("#ffffff", lambda x, y, z: ((y < 9.4) | (z > 4.4)) * 1.0)
    orb(p, "ginger", (0, 10.1, 1.4), (3.2, 2.4, 4.2), 12, 6, 2.8, paint=coat_of([white]))
    head = np.array((0, 12.3, -3.2))
    face = [("#ffffff", lambda x, y, z: ((np.abs(x) < 0.55 + 0.1 * np.clip(14 - y, 0, 9) ** 1.5) & (z < -4.0) & (y < 14.4)) * 1.0),
            ("#ffffff", lambda x, y, z: ((y < 11.5) & (z < -3.4)) * 1.0)]
    orb(p, "ginger", head, (3.0, 2.6, 2.5), 12, 6, 2.8, paint=coat_of(face))
    # the snout
    orb(p, "snowy", head + (0, -0.95, -2.7), (1.35, 1.0, 1.5), 10, 4, 2.7)
    p.box("inkblack", head + (0, -0.25, -4.1), (1.15, 0.8, 0.7), light=3)
    p.box("inkblack", head + (0, -1.45, -3.3), (1.9, 0.5, 1.7), (10, 0, 0))
    orb(p, "snowy", head + (0, -1.95, -2.6), (1.1, 0.45, 1.3), 8, 3, 2.7, turned(12, 0, 0))
    p.box("rosy", head + (0.25, -1.75, -4.1), (0.95, 0.3, 1.5), (34, 0, 0), edge=0.3)
    p.box("rosy", head + (0.25, -2.6, -4.85), (0.95, 1.3, 0.3), (12, 0, 0), edge=0.3)
    eyes(p, head + (1.35, 0.4, -2.42), 1.25, gaze(6, 7, "#7c3c10"), (0, -14, 0))
    for s in (-1, 1):
        p.box("snowy", head + (s * 1.35, 1.35, -2.35), (0.8, 0.4, 0.3), (0, -14 * s, 12 * s), edge=0)
    ear(p, "ginger", "rosy", head + (1.75, 1.7, 0.2), (0.38, 1, 0.1), 2.7, 3.7, 1.0, (-0.1, 0, -1), 0.45, True, tuft=("#ffe0c0", "#fff4e4", "#ffffff"))
    for way, at in (((1, -0.6, -0.1), (2.5, 11.6, -3.2)), ((0.9, -1.0, -0.1), (2.2, 10.8, -3.4))):
        p.slice(lock(1.9, 2.0, ("#f0a050", "#ffd8a8", "#ffffff")), at, way, (0, 0, -1), 0.0, sides="ns", pair=True)
    for s in (-1, 1):
        tube(p, "snowy", [(s * 1.8, 9.6, -2.4), (s * 1.9, 9.1, -4.4), (s * 1.95, 8.1, -5.3)], [1.1, 1.0, 0.9], 8, (0, 0, -1), lids="")
        paw(p, "snowy", (s * 1.95, 7.6, -5.45), (1.05, 0.85, 0.9))
    orb(p, "ginger", (2.6, 9.6, 3.4), (1.3, 1.7, 1.9), 10, 4, 2.6, pair=True, paint=coat_of([white]))
    paw(p, "snowy", (3.0, 8.5, 1.6), (0.8, 0.6, 1.2), pair=True)
    # a fluffy tail
    for i, a in enumerate((-50, -25, 0, 25, 50)):
        p.slice(lock(2.0, 2.6, ("#f08c28", "#ffb85c", "#fff0d8")), (0, 11.2, 5.2), (math.sin(math.radians(a)), 1.0 - abs(a) / 110, 0.7), (0, -0.6, 1), 0.0, sides="ns")
    # the scarf
    rope(p, "berry", [(2.9 * math.sin(a), 10.3, -2.6 - 2.4 * math.cos(a)) for a in np.linspace(-2.3, 2.3, 11)], 0.9, 0.45, edge=0.4)
    skin(p, "berry", [[(-1.9, 10.2, -5.0), (0, 10.2, -5.5), (1.9, 10.2, -5.0)], [(-0.9, 9.0, -5.3), (0, 8.9, -5.7), (0.9, 9.0, -5.3)], [(-0.05, 8.0, -5.4), (0, 7.9, -5.6), (0.05, 8.0, -5.4)]], False, thick=0.3, sides="ns")
    p.round("gold", (0, 9.2, -5.95), 0.75, 0.35, (90, 0, 0))
    outlined(p, star(7), (0, 9.2, -6.2), 1.0, np.eye(3), 0.2, light=8)
    return p


def piglet():
    """A piglet that is a money box: a wreath of flowers, a curly tail and a golden coin that turns over the slot."""
    p = Piece(317, "#641c34")
    belly = [("#ffd8e4", lambda x, y, z: (y < 9.2) * 0.8), ("#ff8cb0", spot((2.4, 11.0, -5.2), 0.75)), ("#ff8cb0", spot((-2.4, 11.0, -5.2), 0.75)),
             ("#a03860", lambda x, y, z: ((np.abs(y - 9.75 - 0.22 * x * x) < 0.14) & (np.abs(x) < 1.1) & (z < -4)) * 0.9)]
    orb(p, "piggy", (0, 10.7, 0.9), (3.5, 2.9, 4.1), 14, 7, 2.6, paint=coat_of(belly))
    head = np.array((0, 11.7, -3.4))
    orb(p, "piggy", head, (2.8, 2.5, 2.3), 12, 6, 2.7, paint=coat_of(belly))
    tube(p, "rosy", [head + (0, -0.55, z) for z in (-2.0, -3.0, -3.4)], [(1.4, 1.15), (1.5, 1.2), (1.3, 1.05)], 10, lids="z")
    p.box("hoof", head + (0.5, -0.5, -3.4), (0.42, 0.85, 0.2), pair=True)
    eyes(p, head + (1.5, 0.75, -2.12), 1.2, gaze(6, 7, "#5c2840"), (0, -18, 0))
    ear(p, "piggy", "rosy", head + (1.75, 1.7, -0.3), (0.85, 0.75, -0.4), 2.3, 2.7, 0.7, (0.15, -0.5, -1), 0.4, True)
    for x, z in ((1.9, -1.9), (1.9, 3.2)):
        tube(p, "piggy", [(x, 9.4, z), (x * 1.08, 8.2, z - 0.3)], [1.05, 0.9], 8, (0, 0, -1), lids="", pair=True)
        p.round("hoof", (x * 1.08, 8.0, z - 0.3), 0.95, 0.7, pair=True)
    # the curly tail
    rope(p, "rosy", [(0.75 * math.sin(t * 1.0), 11.4 + 0.75 * math.cos(t) - 0.6 + t * 0.08, 4.7 + t * 0.19) for t in np.linspace(0, 11, 18)], 0.5, 0.5, (0, 0, 1), edge=0.2)
    # the slot and the coin
    p.box("inkblack", (0, 13.55, 1.3), (0.6, 0.35, 2.8))
    rope(p, "gold", [(0.55, 13.6, -0.3), (0.55, 13.6, 2.9), (-0.55, 13.6, 2.9), (-0.55, 13.6, -0.3)], 0.45, 0.45, closed=True)
    p.picture(coins(), (0, 16.6, 1.3), (3.8, 3.8, 0.0), light=13)
    light = wings3d_kit.sparkle("#ffffff", "#ffd84a")
    for i, at in enumerate(((2.6, 18.2, 0.6), (-2.4, 15.4, 0.4))):
        p.picture(light[i * 4 :] + light[: i * 4], at, (1.7, 1.7, 0.0), light=15)
    # a wreath of flowers between the ears
    sorts = ((("#e06090", "#ff9cc0", "#ffe0ec"), 0), (("#f0f0ff", "#ffffff", "#ffffff"), 30), (("#7c5cf0", "#a88cff", "#e0d4ff"), 60))
    for i, a in enumerate(np.linspace(-1.5, 1.5, 7)):
        out = unit((math.sin(a) * 0.9, 0.75, -math.cos(a)))
        at = head + (math.sin(a) * 2.15, 2.0, -1.75 * math.cos(a))
        flower(p, at + out * 0.25, 2.1 if i % 2 else 2.6, out, sorts[i % 3][0], ("#ffd040", "#e08818"), 5, 20, spin=i * 31, light=3)
    for a in (-1.25, -0.75, -0.25, 0.25, 0.75, 1.25):
        way = (math.sin(a) * 1.2 + (0.6 if a > 0 else -0.6), 0.6, -0.4)
        p.slice(plume(p.rnd, 2.0, 1.2, ("#1c7a30", "#40b850", "#a0e868"), "#0c3414", "#f4ffb8", slits=0, blunt=1.1), head + (math.sin(a) * 2.15, 1.9, -1.8 * math.cos(a)), way, (math.sin(a), 0.4, -1), 0.0, sides="ns")
    return p


def notes(frames=16):
    """Notes of a song that rise and fade."""
    rows = (".xxx", ".x.x", ".x.x", "xx.x", "xxxx", "..xx")
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (18, 28), (0, 0, 0, 0))
        for k, colour in enumerate(("#ffe060", "#70e8ff", "#ff90d0")):
            t = (i / frames + k / 3) % 1
            x0, y0 = round(7 + 5 * math.sin(2 * math.pi * (t + k * 0.37))), round(22 - 22 * t)
            for y, row in enumerate(rows):
                for x, c in enumerate(row):
                    if c == "x" and (t < 0.7 or (x + y + i) % 2) and 0 <= y0 + y < 28 and 0 <= x0 + x < 18:
                        image.putpixel((x0 + x, y0 + y), rgb(mix(colour, "#ffffff", 0.2) if False else colour) + (255,))
        out.append(image)
    return out


def bird():
    """A blue bird that sings in its nest: two chicks with open beaks, an egg, leaves and berries between the twigs."""
    p = Piece(331, "#1c1008")
    rnd = p.rnd
    rows = [(7.7, 3.4, 2.4), (8.5, 4.9, 2.4), (9.9, 5.5, 2.4), (10.9, 5.2, 2.4), (10.7, 4.3, 2.4), (9.2, 3.0, 2.4)]
    skin(p, "straw", [around(y, r, k, 14) for y, r, k in rows], span=(0.7, 0.36), tone=lambda r, i: -0.3 * (r > 3) + 0.08 * (-1) ** (r + i))
    p.round("straw", (0, 9.2, 0), 3.4, 0.6, tone=-0.3)
    solid(p, (0, 9.2, 0), (8.4, 2.2, 8.4))
    for i in range(34):  # twigs
        g = rnd.uniform(0, 360)
        y = rnd.uniform(8.2, 11.0)
        r = 5.0 + 0.55 * math.sin((y - 7.6) / 3.6 * math.pi)
        out = turned(0, -g, 0) @ np.array((0, 0, -1.0))
        side = turned(0, -g, 0) @ np.array((1.0, 0, 0))
        way = unit(side * rnd.choice((-1, 1)) + np.array((0, rnd.uniform(-0.45, 0.5), 0)) + out * rnd.uniform(-0.05, 0.25))
        long = rnd.uniform(2.6, 4.8)
        p.box("straw", out * (r + 0.15) + (0, y, 0) + way * rnd.uniform(-0.6, 0.6), (0.42, long, 0.42), along(way, out), edge=0.4, tone=rnd.uniform(-0.12, 0.14))
    for g, y in ((20, 9.0), (28, 9.8), (150, 10.2), (215, 9.4), (300, 10.4), (307, 9.6)):
        out = turned(0, -g, 0) @ np.array((0, 0, -1.0))
        for turn in (-35, 30):
            p.slice(plume(rnd, 2.6, 1.6, ("#1c6c2c", "#38a040", "#90dc50"), "#0c3014", "#f0ffb0", slits=0, blunt=1.1), out * 5.4 + (0, y, 0), turned(0, -g, 0) @ (math.sin(math.radians(turn)), 0.7, -0.7), out + (0, 0.8, 0), 0.0, sides="ns", lift=14)
        p.box("berry", out * 5.7 + (0, y - 0.3, 0), (0.8, 0.8, 0.8), (20, g, 30), light=4)
    # the bird
    at = np.array((0.9, 12.7, 0.6))
    marks = [("#fff0d0", lambda x, y, z: ((z < -1.0) & (y < 13.2)) * 1.0), ("#ff9040", lambda x, y, z: ((z < -1.2) & (y > 11.9) & (y < 13.6)) * 1.0)]
    orb(p, "bluefeather", at, (2.2, 2.3, 2.8), 12, 6, 2.4, turned(-20, 0, 0), paint=coat_of(marks))
    head = at + (0, 3.0, -1.2)
    orb(p, "bluefeather", head, (1.95, 1.85, 1.9), 12, 6, 2.5, paint=coat_of([("#ffffff", lambda x, y, z: ((y < 15.8) & (z < -0.9) & (np.abs(x - 0.9) > 0.5)) * 1.0), ("#ff9040", lambda x, y, z: ((y < 14.9) & (z < -1.0)) * 1.0)]))
    eyes_at = head + (0, 0.25, 0)
    for s in (-1, 1):
        p.picture(gaze(6, 6, "#4c2c10"), eyes_at + (s * 1.3, 0, -1.45), (1.1, 1.1, 0.4), (0, -34 * s, 0), sides="n", light=4)
    tube(p, "beak", [head + (0, 0.1, -1.6), head + (0, 0.25, -2.5), head + (0, 0.1, -3.3)], [(0.75, 0.5), (0.5, 0.36), (0.1, 0.08)], 6, lids="")
    tube(p, "beak", [head + (0, -0.5, -1.6), head + (0, -0.75, -2.3), head + (0, -0.95, -2.8)], [(0.6, 0.3), (0.42, 0.24), (0.1, 0.08)], 6, lids="", span=(0.5, 0.4))
    for way in ((-0.4, 1, 0.9), (0, 1, 0.8), (0.4, 1, 0.9)):
        p.slice(plume(rnd, 2.6, 0.9, ("#1c78e0", "#38a4ff", "#c8f0ff"), "#0c3478", "#ffffff", slits=0), head + (way[0], 1.6, 0.2), way, (0, 0.4, -1), 0.0, sides="ns", lift=-24)
    for s in (-1, 1):  # wings a little open, the tail
        for i, (way, long) in enumerate((((0.9, 0.7, 0.8), 4.4), ((0.9, 0.3, 1.1), 4.2), ((0.8, -0.1, 1.2), 3.8))):
            p.slice(plume(rnd, long, 1.7, ("#1450b0", "#1c78e0", "#7cd0ff"), "#0c3478", "#ffffff", tip="#101840", tip_at=0.75), at + (s * 1.9, 0.9 - 0.3 * i, -0.2 + 0.2 * i), (way[0] * s, way[1], way[2]), (s, 0.6, -0.5), 0.3, curve=s * 16)
    for x in (-0.5, 0, 0.5):
        p.slice(plume(rnd, 4.4, 1.2, ("#1450b0", "#1c78e0", "#7cd0ff"), "#0c3478", "#ffffff", tip="#101840", tip_at=0.7), at + (x * 0.8, -0.6, 2.4), (x * 0.7, 0.35, 1), (0, 1, -0.3), 0.25)
    # chicks and an egg
    for x, z, turn, size in ((-2.7, -1.9, 12, 1.5), (-3.0, 1.2, 40, 1.35)):
        k = turned(0, turn, 0)
        c = np.array((x, 12.0, z))
        orb(p, "chick", c, (size, size, size), 8, 4, 2.4)
        for s in (-1, 1):
            p.picture(gaze(4, 4, "#40240c"), c + k @ (s * 0.68, 0.25, -size * 0.85), (0.62, 0.62, 0.3), k @ turned(0, -18 * s, 0), sides="n", light=3)
        tube(p, "beak", [c + k @ (0, 0.15, -size * 0.85), c + k @ (0, 0.85, -size * 1.5)], [(0.6, 0.22), (0.14, 0.1)], 6, lids="z")
        tube(p, "beak", [c + k @ (0, -0.2, -size * 0.85), c + k @ (0, -0.35, -size * 1.5)], [(0.6, 0.22), (0.14, 0.1)], 6, lids="z")
        p.slice(lock(0.9, 1.0, ("#ffd840", "#fff0a0", "#ffffff")), c + (0, size * 0.8, 0), (0.1, 1, 0.2), k @ (0, 0, -1), 0.0, sides="ns")
    orb(p, "egg", (2.6, 10.9, -2.4), (0.95, 1.25, 0.95), 8, 4, 2.2, turned(18, 0, -14), paint=coat_of([("#1c6c80", lambda x, y, z: (np.sin(x * 9 + y * 4) * np.sin(y * 8 - z * 7) > 0.62) * 0.9)]))
    p.picture(notes(), (-1.7, 19.0, -1.0), (4.5, 7.0, 0.0), (0, 18, 0), light=14)
    return p


PIECES = {
    "glowa_kotek": (kitten, "head"),
    "glowa_piesek": (puppy, "head"),
    "glowa_swinka": (piglet, "head"),
    "glowa_ptaszek": (bird, "head"),
}
