"""Pets that walk behind their player: animals out of a fairy tale whose legs, heads and tails move (PetPose.java). An animal
looks towards -z, its zero is on the ground between its feet. Tools: gear3d_beasts.py, gear3d_form.py."""

import math

import numpy as np

import wings3d_kit
from gear3d_beasts import coat_of, ear, eyes, gaze, limb, lock, orb, paw, snout, tube, whiskers
from gear3d_cloaks import WHITE, lantern
from gear3d_form import around, rope, skin, solid, squircle, thick_star
from gear3d_galaxy import MATERIALS
from gear3d_hats import moon, sewn_star
from gear3d_hoods import bamboo, fox_fire
from gear3d_kit import Piece, along, turned, unit
from gear3d_parts import glow_lines, outlined
from gear3d_perched import bell


def collar(p, mat, at, r, m, wide=0.8, thick=0.45, n=14, long=1.0):
    """A band around a neck, its height along y of m. Returns the place in front."""
    ring = [np.array(at, float) + m @ np.array((r * math.sin(a), 0, -r * long * math.cos(a))) for a in np.linspace(0, 2 * math.pi, n + 1)[:-1]]
    rope(p, mat, ring, wide, thick, m @ (0, 1, 0), closed=True, edge=0.4)
    return ring[0]


def pointed_hat(p, at, r, tones, spine, stars, m=None):
    """A small wizard's hat: a brim that waves, a cone along `spine`, stars that glow on it. stars: (row, column, size)."""
    at, m = np.array(at, float), np.eye(3) if m is None else m
    cloth, under, band = tones

    def ring(k, y, n=16):
        return [at + m @ np.array((x, y + 0.45 * k * math.sin(math.radians(2 * g + 30)), z)) for g, (x, _, z) in zip(np.arange(n) * 360 / n, around(0, r * (1 + 0.75 * k), 2.4, n))]

    skin(p, cloth, [ring(1, -0.1), ring(0, 0.25)], span=(0.72, 0.6))
    skin(p, under, [ring(0, 0.1), ring(1, -0.2)], span=(0.4, 0.35))
    rope(p, band, ring(1, -0.12), 0.42, 0.42, m @ (0, 1, 0), closed=True, edge=0.4)
    line = [at + m @ np.array(q, float) for q in spine]
    wide = [r * 0.98 * (1 - i / (len(line) - 1)) ** 0.9 + 0.22 for i in range(len(line))]
    rings = tube(p, cloth, line, wide, 9, m @ (0, 0, -1), 2.3, "z", span=(0.62, 0.62), tone=lambda i, j: 0.08 * (-1) ** i)
    rope(p, band, [q + m @ (0, 0.35, 0) for q in tube_ring(rings[0], 1.05)], 0.75, 0.4, m @ (0, 1, 0), closed=True, edge=0.4)
    sewn = sewn_star()
    for i, j, size in stars:
        a, b = rings[i][j], rings[i + 1][j]
        c, d = rings[i][(j + 1) % 9], rings[i + 1][(j + 1) % 9]
        middle, way = (a + b + c + d) / 4, unit(b + d - a - c)
        out = unit(np.cross(c - a, b - a))
        out = out if out @ (middle - (line[i] + line[i + 1]) / 2) > 0 else -out
        p.picture(sewn, middle + out * 0.14, (size, size, 0.0), along(way, -out), sides="n", light=13)
    return line[-1]


def tube_ring(ring, k):
    middle = sum(ring) / len(ring)
    return [middle + (q - middle) * k for q in ring]


# Cats by their fur: the fur of their muzzle, their eyes and how bright they shine, the hair in their ears and on their cheeks.
CATS = {
    "ginger": ("snowy", "#58e838", 7, ("#ffd8a8", "#fff0d8", "#ffffff"), ("#f08c28", "#ffb85c", "#fff0d8")),
    "inky": ("inky", "#c0ff30", 13, ("#50507c", "#8484b4", "#c0c0e8"), ("#1a1a28", "#30304a", "#5c5c88")),
}


def cat_head(p, head, fur="ginger"):
    """The head of a cat; a ginger one has stripes and a white muzzle."""
    muzzle, iris, shine, tuft, cheek = CATS[fur]
    face = [("#ffffff", lambda x, y, z: ((y < head[1] - 0.5 - 0.3 * np.abs(x)) & (z < head[2] - 0.8)) * 1.0),
            ("#ffffff", lambda x, y, z: ((np.abs(x) < 0.45 + 0.12 * (head[1] + 0.8 - y)) & (z < head[2] - 1.5) & (y < head[1] + 1.4)) * 1.0),
            ("#a84408", lambda x, y, z: ((y > head[1] + 0.9) & (np.abs(np.abs(x) - 0.9) < 0.28)) * 0.9),
            ("#a84408", lambda x, y, z: ((np.abs(x) > 2.0) & (np.abs(np.abs(y - head[1] + 0.1) - 0.6) < 0.22) & (z < head[2] + 1.2)) * 0.8)]
    orb(p, fur, head, (3.2, 2.7, 2.7), 12, 6, 2.8, paint=coat_of(face, 135) if fur == "ginger" else None)
    snout(p, muzzle, head + (0, -1.05, -2.5), (1.0, 0.76, 0.66), "rosy", (0.85, 0.55, 0.5))
    eyes(p, head + (1.5, 0.3, -2.52), 1.7, gaze(7, 8, iris, slit=True), (0, -16, 0), light=shine)
    whiskers(p, head + (1.6, -1.05, -2.8), 2.8)
    ear(p, fur, "rosy", head + (2.1, 1.6, 0.1), (0.75, 1, 0.05), 2.4, 2.8, 0.9, (-0.12, 0, -1), 0.42, True, tuft=tuft)
    for way, at in (((1, -0.55, -0.1), (2.9, -0.7, 0.0)), ((1, -0.95, -0.1), (2.6, -1.5, -0.1))):
        p.slice(lock(1.8, 2.0, cheek), head + at, way, (0, 0, -1), 0.0, sides="ns", pair=True)


def wizard_cat():
    """A ginger kitten that studies magic: a pointed hat with stars that glow, a collar with a crystal, and at the end of its
    striped tail a star that it caught."""
    p = Piece(701, "#3c1404")
    white = ("#ffffff", lambda x, y, z: np.clip((3.9 - y) * 2.5, 0, 1) + (z < -3.4) * np.clip((6.4 - y) * 2, 0, 1))
    bars = ("#a84408", lambda x, y, z: ((np.sin(z * 2.3 + 0.5 * np.abs(x)) > 0.4) & (y > 4.9)) * 0.85)
    tube(p, "ginger", [(0, 5.6, -4.3), (0, 5.4, -3.0), (0, 5.1, -1.0), (0, 5.0, 1.2), (0, 5.2, 3.0), (0, 5.4, 4.0)],
         [(1.3, 1.4), (1.95, 2.1), (2.0, 2.0), (2.1, 2.0), (1.95, 1.95), (1.1, 1.2)], 10, k=2.3, paint=coat_of([white, bars], 135))
    solid(p, (0, 5.2, -0.4), (2.8, 2.8, 6.4))
    for x, y, turn in ((0, 5.4, 0), (0.95, 5.7, 0.35)):  # a shirt front of fur
        p.slice(lock(2.0, 2.6, ("#d8dcf0", "#ffffff", "#ffffff")), (x, y + 0.6, -4.0), (turn, -1, -0.35), (turn, 0.2, -1), 0.0, sides="ns", pair=x > 0)
    socks = ("#ffffff", lambda x, y, z: np.clip((2.0 - y) * 4, 0, 1))
    rings = ("#a84408", lambda x, y, z: ((np.sin(y * 3.4) > 0.5) & (y > 2.4)) * 0.8)
    limb(p, "przod_p", "ginger", [(1.25, 5.2, -2.8), (1.35, 3.2, -3.0), (1.35, 1.2, -2.9)], [(0.95, 1.2), (0.8, 0.85), (0.72, 0.75)], "snowy", (0.92, 0.62, 1.15), paint=coat_of([rings, socks], 135))
    limb(p, "tyl_p", "ginger", [(1.4, 5.6, 2.2), (1.75, 4.2, 2.3), (1.6, 2.6, 3.0), (1.5, 1.1, 2.6)], [(0.8, 1.3), (1.0, 1.5), (0.75, 0.9), (0.62, 0.66)], "snowy", (0.92, 0.62, 1.15), paint=coat_of([rings, socks], 135))
    # the tail
    p.part = "ogon"
    tail = p.path(((0, 6.0, 3.4), (0.2, 5.8, 7.2), (0.4, 9.6, 9.2), (-0.2, 13.4, 8.0), (-0.4, 13.6, 5.4)), 10)
    tube(p, lambda r, i: "snowy" if r > 7 else "ginger", tail, [0.75, 0.85, 0.9, 0.92, 0.95, 0.95, 0.95, 0.92, 0.85, 0.7, 0.35], 7, (0, 0, -1), tone=lambda r, i: -0.26 * (r % 2) * (r < 8))
    for turn in (0, 180):
        thick_star(p, tail[-1] + (0, 0.9, -1.0), 2.0, turned(-14, 20 + turn, 0), deep=0.7, light=14)
    # the head
    p.part = "glowa"
    head = np.array((0, 9.0, -4.9))
    cat_head(p, head)
    m = np.eye(3)
    tip = pointed_hat(p, head + (0, 2.35, -0.1), 2.35, ("velvet", "dark", "gold"), ((0, 0.1, 0), (0, 1.5, 0), (0, 2.9, 0.1), (0.2, 4.2, 0.6), (0.7, 5.3, 1.6), (1.3, 5.6, 2.8), (1.6, 5.0, 3.8)),
                      ((0, 0, 1.5), (1, 6, 1.2), (0, 3, 1.4), (2, 1, 1.0), (1, 4, 1.1), (3, 7, 0.9)), m)
    p.box("bloom", tip + (0, -0.35, 0.1), (0.8, 0.8, 0.8), (20, 30, 40), light=12)
    p.part = ""
    front = collar(p, "velvet", (0, 6.9, -4.2), 1.95, along((0, 1, -0.45)))
    p.gem(front + (0, -0.35, -0.35), 1.25, (18, 0, 0), "sapphire", light=13)
    light = wings3d_kit.sparkle("#ffffff", "#8ad4ff")
    p.part = "glowa"
    for i, at in enumerate(((3.6, 4.6, 1.0), (-3.2, 5.6, 1.6))):
        p.picture(light[i * 4 :] + light[: i * 4], head + at, (1.4, 1.4, 0.0), (0, 30 * i, 0), light=15)
    return p


def over(z, y, a, b, reach=104, n=8, wave=0.0):
    """Half of a ring over the back of an animal, from its left side to its right one. a, b: how wide it is and how high over
    y; reach: how far it goes down, in degrees; wave: folds of a cloth."""
    out = []
    for g in np.linspace(-reach, reach, n + 1):
        x, up = squircle(g, 1, 2.3)
        k = 1 + wave * math.cos(math.radians(g * 6))
        out.append(np.array((x * a * k, y - up * b * k, z + 0.5 * wave * math.sin(math.radians(g * 5)))))
    return out


def mantle(p, outer, inner, edge, rows, light=0, **more):
    """A cloth over a back, its rows from the neck to the hem, with a border of metal."""
    skin(p, outer, rows, False, span=(0.62, 0.7), tone=lambda r, i: 0.07 * (-1) ** i, light=light, **more)
    skin(p, inner, [[q * (0.955, 0.965, 1) for q in ring][::-1] for ring in rows], False, span=(0.5, 0.5))
    rope(p, edge, rows[-1], 0.5, 0.42, (0, 0, 1), edge=0.6)
    for side in (0, -1):
        rope(p, edge, [r[side] for r in rows], 0.42, 0.42, (1, 0, 0), edge=0.6)


def on_the(rows, r, i, off=0.16):
    """The middle of a plate of a mantle and the way it looks to."""
    a, b, c, d = rows[r][i], rows[r + 1][i], rows[r + 1][i + 1], rows[r][i + 1]
    out = unit(np.cross(b - a, d - a))
    return (a + b + c + d) / 4 + out * off, out


def fires(p, frames, spots, size, joint=(0, 0, 0)):
    """Small flames in the air, each two pictures that cross. spots: (direction in degrees, how far away, height)."""
    for i, (g, r, y) in enumerate(spots):
        x, z = r * math.sin(math.radians(g)), -r * math.cos(math.radians(g))
        k = size * (1 - 0.13 * i)
        for turn in (0, 90):
            p.picture(frames[i * 5 :] + frames[: i * 5], np.array(joint, float) + (x, y, z), (k, k * frames[0].height / frames[0].width, 0.0), (0, g + 45 + turn, 0), light=15)


def fox_head(p, head):
    """The head of a fox with a red mark on its brow."""
    face = [("#ffffff", lambda x, y, z: ((y < head[1] - 0.2 - 0.28 * np.abs(x)) & (z < head[2] - 0.2)) * 1.0),
            ("#e0183c", lambda x, y, z: ((np.abs(x) < 0.62 * (1 - np.abs(y - head[1] - 1.35) / 1.15)) & (z < head[2] - 0.6)) * 1.0),
            ("#e0183c", lambda x, y, z: ((np.abs(np.abs(x) - 1.05) < 0.4 * (1 - np.abs(y - head[1] - 1.6) / 0.6)) & (z < head[2] - 0.6)) * 1.0)]
    orb(p, "ginger", head, (2.9, 2.35, 2.5), 12, 6, 2.7, paint=coat_of(face, 135))
    top = ("#e8781c", lambda x, y, z: ((y > head[1] - 0.62 + 0.18 * (z - head[2] + 2) - 0.3 * np.abs(x))) * 0.95)
    tube(p, "snowy", [head + (0, -0.6, -1.9), head + (0, -0.8, -3.0), head + (0, -0.95, -3.9), head + (0, -0.98, -4.35)], [(1.45, 1.0), (1.0, 0.76), (0.68, 0.54), (0.42, 0.34)], 8, k=2.5, paint=coat_of([top], 215))
    orb(p, "inkblack", head + (0, -0.68, -4.4), (0.5, 0.4, 0.38), 6, 3, 2.3)
    p.box("inkblack", head + (0, -1.52, -3.6), (0.9, 0.16, 0.9), (6, 0, 0), edge=0)
    eyes(p, head + (1.42, 0.3, -2.36), 1.6, gaze(7, 8, "#38c8ff"), (0, -20, 0), light=8)
    ear(p, "inky", "rosy", head + (1.75, 1.45, 0.3), (0.4, 1, 0.05), 2.7, 3.7, 0.9, (-0.1, 0, -1), 0.42, True, tuft=("#ffd8c0", "#fff4ec", "#ffffff"))
    for way, at, long in (((1, -0.35, 0.05), (2.5, -0.4, -0.5), 2.4), ((1, -0.8, 0.0), (2.2, -1.2, -0.7), 2.2)):
        p.slice(lock(2.1, long, ("#d8dcf0", "#ffffff", "#ffffff")), head + at, way, (0.2, 0, -1), 0.0, sides="ns", pair=True)


def little_fox():
    """A young fox that already has five tails: blue fire burns at their tips and flies around it. A red cord with a bell, a
    red mark on its brow, black ears and socks."""
    p = Piece(703, "#3c1404")
    white = ("#ffffff", lambda x, y, z: np.clip((4.5 - y) * 2.5, 0, 1) + (z < -3.2) * np.clip((6.9 - y) * 2, 0, 1))
    dusk = ("#a03c08", lambda x, y, z: np.clip((y - 6.9) * 1.8, 0, 1) * 0.5)
    tube(p, "ginger", [(0, 6.4, -4.2), (0, 6.1, -3.0), (0, 5.8, -1.0), (0, 5.7, 1.2), (0, 5.9, 2.9), (0, 6.1, 3.9)],
         [(1.2, 1.4), (1.8, 2.1), (1.75, 1.85), (1.8, 1.8), (1.75, 1.85), (1.0, 1.1)], 10, k=2.3, paint=coat_of([dusk, white], 135))
    solid(p, (0, 5.9, -0.3), (2.5, 2.6, 6.4))
    for x, y, turn in ((0, 5.6, 0), (0.9, 6.0, 0.4), (0.5, 4.8, 0.2)):  # a shirt front of fur
        p.slice(lock(2.0, 2.8, ("#d8dcf0", "#ffffff", "#ffffff")), (x, y + 0.8, -4.1 + 0.25 * (y < 5)), (turn, -1, -0.4), (turn, 0.2, -1), 0.0, sides="ns", pair=x > 0)
    socks = ("#2c1420", lambda x, y, z: np.clip((3.1 - y + 0.5 * np.sin(x * 9)) * 3, 0, 1))
    limb(p, "przod_p", "ginger", [(1.15, 5.8, -2.8), (1.25, 3.4, -3.0), (1.2, 1.0, -2.9)], [(0.9, 1.25), (0.7, 0.76), (0.6, 0.64)], "inky", (0.8, 0.55, 1.1), toes="#5c4058", paint=coat_of([socks], 135))
    limb(p, "tyl_p", "ginger", [(1.3, 6.1, 2.2), (1.65, 4.6, 2.2), (1.45, 2.8, 3.1), (1.35, 1.0, 2.6)], [(0.8, 1.3), (0.95, 1.5), (0.66, 0.8), (0.55, 0.6)], "inky", (0.8, 0.55, 1.1), toes="#5c4058", paint=coat_of([socks], 135))
    # the tails, a fan of five
    fire = fox_fire()
    root = np.array((0, 6.5, 3.4))
    bend = ((0, 0, 0), (0, 0.6, 3.4), (0, 4.6, 6.0), (0, 8.8, 5.4), (0, 11.4, 3.6))
    for a, k, part in ((0, 1.08, "ogon"), (27, 1.0, "ogon_p"), (56, 0.86, "ogon_p")):
        p.part = part
        m = turned(0, 0, -a) @ turned(0, a * 0.32, 0)
        line = p.path([root + (0.16 * (a > 0), 0, 0) + m @ np.array(q) * k for q in bend], 9)
        half = [q * k for q in (0.5, 0.85, 1.25, 1.55, 1.7, 1.62, 1.35, 1.0, 0.62)]
        up = m @ (0, 0, -1)
        tube(p, lambda r, i: "snowy" if r > 4 else "ginger", line[:-1], half, 7, up, tone=lambda r, i: 0.05 * (-1) ** (r + i), lids="a", pair=a > 0)
        tube(p, "glare", line[-2:], [half[-1], 0.12], 7, up, light=13, lids="", pair=a > 0)
        if a < 40:
            way = unit(line[-1] - line[-2])
            for turn in (0, 90):
                p.picture(fire[int(a / 9) * 2 :] + fire[: int(a / 9) * 2], line[-1] + way * 0.7, (2.2 * k, 3.3 * k, 0.0), along(way, up) @ turned(0, turn, 0), light=15, pair=a > 0)
    # the head
    p.part = "glowa"
    head = np.array((0, 9.9, -5.0))
    fox_head(p, head)
    p.part = ""
    front = collar(p, "cherryred", (0, 7.6, -4.3), 1.8, along((0, 1, -0.45)), 0.75, 0.5)
    bell(p, front + (0, -0.75, -0.45), 0.8)
    for s in (-1, 1):
        rope(p, "cherryred", (front + (s * 0.3, 0, -0.2), front + (s * 1.1, -0.9, -0.5)), 0.3, 0.3, (0, 0, -1))
        p.slice(lock(1.0, 1.7, ("#8c0c24", "#e0203c", "#ff7888"), 3), front + (s * 1.1, -0.8, -0.5), (s * 0.25, -1, 0), (0, 0, -1), 0.0, sides="ns")
    p.part = "krag"
    fires(p, fire, ((60, 6.4, 0), (180, 6.8, 2.2), (300, 6.2, -1.6)), 1.9, (0, 8.4, -0.4))
    return p


def rune_wolf():
    """A wolf pup of the northern smiths: steel over its shoulders, a blue stone on its chest, runes that burn in its fur."""
    p = Piece(705, "#101c3c")
    white = ("#f4f8ff", lambda x, y, z: np.clip((4.6 - y) * 2.2, 0, 1) + (z < -3.0) * np.clip((6.6 - y) * 2, 0, 1))
    tube(p, "wolf", [(0, 6.6, -4.2), (0, 6.2, -3.0), (0, 5.9, -1.0), (0, 5.8, 1.2), (0, 6.0, 3.0), (0, 6.2, 4.0)],
         [(1.5, 1.6), (2.1, 2.3), (2.0, 2.05), (1.95, 1.95), (1.9, 1.95), (1.1, 1.2)], 10, k=2.3, paint=coat_of([white], 70))
    solid(p, (0, 6.0, -0.2), (2.8, 2.8, 6.4))
    pale = ("#f4f8ff", lambda x, y, z: np.clip((2.8 - y) * 2, 0, 1))
    limb(p, "przod_p", "wolf", [(1.35, 6.0, -2.7), (1.5, 3.6, -2.9), (1.45, 1.2, -2.8)], [(1.05, 1.35), (0.86, 0.9), (0.76, 0.8)], "wolfwhite", (1.0, 0.68, 1.25), toes="#5c6c90", paint=coat_of([pale], 70))
    limb(p, "tyl_p", "wolf", [(1.45, 6.2, 2.3), (1.85, 4.7, 2.3), (1.65, 2.9, 3.2), (1.55, 1.1, 2.7)], [(0.9, 1.4), (1.05, 1.55), (0.78, 0.95), (0.66, 0.7)], "wolfwhite", (1.0, 0.68, 1.25), toes="#5c6c90", paint=coat_of([pale], 70))
    # bracers with a rim of gold
    p.part = "przod_p"
    for y, r in ((2.1, 1.06), (3.4, 1.12)):
        p.round("silver", (1.47, y, -2.86), r, 1.15, pair=True, edge=0.8)
    for y in (1.45, 2.75, 4.05):
        p.round("gold", (1.47, y, -2.86), 1.18, 0.3, pair=True)
    p.box("neon", (1.47, 2.75, -4.0), (0.62, 0.62, 0.4), (0, 0, 45), True, light=15, edge=0.3)
    # the plate over its shoulders
    p.part = ""

    plates = ((-3.9, 6.5, 2.05, 2.3), (-2.6, 6.3, 2.62, 2.85), (-1.0, 6.1, 2.6, 2.7), (0.7, 5.95, 2.5, 2.5))
    rings = [over(*q) for q in plates]
    for a, b in zip(rings, rings[1:]):  # every plate reaches over the next one
        low = [np.array(q) * (0.95, 1, 1) + (0, -0.12, 0.35) for q in b]
        skin(p, "silver", [a, low], False, span=(0.6, 0.74), tone=lambda r, k: 0.07 * (-1) ** k)
        rope(p, "gold", low, 0.42, 0.4, (0, 0, 1), edge=0.6, ghost=True)
    rope(p, "gold", rings[0], 0.5, 0.42, (0, 0, -1), edge=0.6, ghost=True)
    for s in (-1, 1):
        rope(p, "gold", [np.array(r[0 if s < 0 else -1]) * (0.98, 1, 1) for r in rings], 0.42, 0.42, (s, 0, 0), edge=0.6, ghost=True)
    for z, y, h in ((-3.0, 9.1, 1.9), (-1.4, 8.9, 1.6), (0.2, 8.5, 1.2)):  # a crest of blue crystals
        p.horn("ice", ((0, y - 0.3, z), (0, y + h * 0.6, z + 0.35), (0, y + h, z + 1.0)), 0.95, 0.3, 3, flat=0.55, face=(1, 0, 0), light=11)
    rope(p, "leather", over(-0.2, 5.8, 2.15, 2.15, 178, 14)[9:] + over(-0.2, 5.8, 2.15, 2.15, 178, 14)[:6], 0.7, 0.3, (0, 0, 1), edge=0.4)
    runes = glow_lines(12, 10, [[(1, 8), (4, 1), (7, 8)], [(2, 5), (6, 5)], [(9, 1), (9, 8), (11, 6)]], ("#14b4e0", "#40f0f0", "#f0ffff"))
    p.picture(runes, (1.93, 5.9, 2.35), (3.0, 2.5, 0.0), along((0, 1, 0), (1, 0.05, 0)), sides="s", light=15, pair=True)
    p.picture(runes, (2.72, 6.5, -0.9), (3.0, 2.5, 0.0), along((0, 1, 0.0), (1, 0.12, 0)), sides="s", light=15, pair=True)
    # the ruff and the stone
    for r, n, y, long in ((1.75, 9, 7.1, 2.6), (1.5, 8, 7.7, 2.2)):
        m = along((0, 1, -0.5))
        for i in range(n):
            g = 360 * i / n + (20 if n == 8 else 0)
            if min(g, 360 - g) < 30:
                continue  # the stone hangs there
            out = m @ np.array((math.sin(math.radians(g)), 0, -math.cos(math.radians(g))))
            p.slice(lock(1.9, long, WHITE), np.array((0, y, -4.1)) + out * r, out * 0.75 + (0, -0.75, 0.1), out + (0, 0.6, 0), 0.0, sides="ns")
    chest = np.array((0, 6.3, -5.35))
    skin(p, "silver", [[chest + (x, y, z) for x, y, z in row] for row in (((-1.5, 1.2, 0.55), (0, 1.35, -0.1), (1.5, 1.2, 0.55)), ((-1.25, -0.4, 0.7), (0, -0.5, 0.0), (1.25, -0.4, 0.7)), ((-0.05, -2.1, 0.95), (0, -2.15, 0.9), (0.05, -2.1, 0.95)))], False, span=(0.8, 0.5))
    rope(p, "gold", [chest + q for q in ((-1.5, 1.2, 0.5), (0, 1.35, -0.16), (1.5, 1.2, 0.5), (1.25, -0.4, 0.65), (0, -2.15, 0.85), (-1.25, -0.4, 0.65))], 0.36, 0.36, (0, 0, -1), True, edge=0.6)
    p.gem(chest + (0, 0.1, -0.25), 1.7, (6, 0, 0), "sapphire", light=15)
    # the tail
    p.part = "ogon"
    tail = p.path(((0, 6.6, 3.5), (0, 6.9, 6.4), (0, 9.4, 8.6), (0, 12.4, 7.8), (0, 13.6, 6.2)), 8)
    tube(p, lambda r, i: "wolfwhite" if r > 4 else "wolf", tail, [0.7, 1.0, 1.35, 1.55, 1.6, 1.45, 1.15, 0.75, 0.2], 8, (0, 0, -1), tone=lambda r, i: 0.05 * (-1) ** (r + i))
    # the head
    p.part = "glowa"
    head = np.array((0, 10.3, -5.0))
    face = [("#f4f8ff", lambda x, y, z: ((y < head[1] - 0.1 - 0.15 * np.abs(x)) & (z < head[2] + 0.4)) * 1.0),
            ("#f4f8ff", lambda x, y, z: ((np.hypot((np.abs(x) - 1.3) / 0.95, (y - head[1] - 1.2) / 0.42) < 1) & (z < head[2] - 1.0)) * 1.0)]
    orb(p, "wolf", head, (3.1, 2.6, 2.6), 12, 6, 2.7, paint=coat_of(face, 70))
    tube(p, "wolfwhite", [head + (0, -0.75, -2.0), head + (0, -0.9, -3.1), head + (0, -1.0, -4.0)], [(1.5, 1.1), (1.2, 0.95), (0.95, 0.74)], 8, k=2.7, paint=coat_of([("#33486c", lambda x, y, z: ((y > head[1] - 0.35 + 0.2 * (z - head[2] + 2) - 0.5 * np.abs(x))) * 0.9)], 225))
    orb(p, "inkblack", head + (0, -0.55, -4.05), (0.72, 0.5, 0.45), 6, 3, 2.4)
    p.box("inkblack", head + (0, -1.5, -3.95), (0.9, 0.5, 0.3), (0, 0, 0), edge=0)
    p.box("rosy", head + (0.1, -1.75, -4.0), (0.62, 0.85, 0.3), (16, 0, 0), edge=0.3)
    p.horn("ivory", (head + (0.72, -1.2, -3.85), head + (0.74, -1.95, -3.9)), 0.36, 0.16, 1, True)
    eyes(p, head + (1.5, 0.35, -2.44), 1.7, gaze(7, 8, "#20e0ff"), (0, -18, 0), light=11)
    ear(p, "wolf", "rosy", head + (1.95, 1.6, 0.3), (0.32, 1, 0.08), 2.5, 3.3, 0.95, (-0.1, 0, -1), 0.45, True, tuft=("#b8cae8", "#ffffff", "#ffffff"))
    for way, at, long in (((1, -0.3, 0.05), (2.75, -0.3, -0.2), 2.2), ((1, -0.75, 0.0), (2.5, -1.2, -0.4), 2.3), ((0.6, -1, 0.0), (1.8, -1.9, -0.5), 1.8)):
        p.slice(lock(2.0, long, WHITE), head + at, way, (0.2, 0, -1), 0.0, sides="ns", pair=True)
    marks = glow_lines(9, 11, [[(4, 10), (4, 0)], [(1, 7), (1, 3), (4, 0)], [(7, 7), (7, 3), (4, 0)]], ("#0c6c8c", "#40f0f0", "#f0ffff"))
    p.picture(marks, head + (0, 1.5, -2.36), (1.9, 2.3, 0.0), turned(-24, 0, 0), sides="n", light=15)
    return p


MATERIALS["dusk"] = (("#0c1450", "#142488", "#2440c0", "#4470ec", "#88b0ff", "#e8f4ff"), "cloth", 0.2, 0.4)


def rabbit_head(p, head, iris="#9a5cff"):
    """The head of a white rabbit, without its ears."""
    face = [("#ffd0e4", lambda x, y, z: np.clip(1.4 - np.hypot((np.abs(x) - 1.9) / 0.8, (y - head[1] + 0.75) / 0.5), 0, 1) * (z < head[2] - 1) * 0.9)]
    orb(p, "snowy", head, (2.75, 2.45, 2.4), 12, 6, 2.6, paint=coat_of(face, 215))
    snout(p, "snowy", head + (0, -0.95, -2.2), (0.9, 0.72, 0.62), "rosy", (0.8, 0.5, 0.45))
    p.box("ivory", head + (0, -1.75, -2.5), (0.62, 0.6, 0.3), edge=0.3)
    eyes(p, head + (1.35, 0.25, -2.24), 1.6, gaze(7, 8, iris), (0, -18, 0), light=9)
    whiskers(p, head + (1.5, -0.95, -2.4), 2.0)


def moon_rabbit():
    """The rabbit from the moon: ears that fade into the night sky, a crescent on its brow, a mantle sewn with stars and small
    stars that fly around it."""
    p = Piece(707, "#1c1c4c")
    warm = ("#d4d8f4", lambda x, y, z: np.clip((3.2 - y) * 1.2, 0, 1) * 0.8)
    tube(p, "snowy", [(0, 5.6, -3.7), (0, 5.2, -2.6), (0, 4.8, -0.8), (0, 4.6, 1.2), (0, 4.4, 2.9), (0, 4.2, 3.9)],
         [(1.4, 1.5), (2.1, 2.2), (2.5, 2.45), (2.85, 2.75), (2.6, 2.5), (1.5, 1.4)], 10, k=2.2, paint=coat_of([warm], 215))
    solid(p, (0, 4.8, 0.0), (3.4, 3.4, 6.0))
    p.part = "przod_p"
    tube(p, "snowy", [(1.2, 4.6, -2.5), (1.3, 2.6, -2.9), (1.25, 0.9, -2.9)], [(0.95, 1.15), (0.74, 0.8), (0.64, 0.7)], 7, (0, 0, -1), 2.3, "a", pair=True)
    paw(p, "snowy", (1.25, 0.6, -3.3), (0.85, 0.6, 1.2), toes="#a0a8d8", pair=True)
    p.part = "tyl_p"
    orb(p, "snowy", (2.1, 3.5, 2.0), (1.35, 2.1, 2.3), 10, 5, 2.3, turned(-14, 0, 0), pair=True, paint=coat_of([warm], 215))
    orb(p, "snowy", (2.1, 0.62, 0.9), (0.95, 0.62, 2.3), 8, 3, 2.8, pair=True, span=(0.78, 0.5))
    # a tail like a small cloud with star dust
    p.part = "ogon"
    for at, r in (((0, 5.0, 4.4), 1.35), ((0.7, 5.6, 4.7), 0.9), ((-0.75, 5.3, 4.9), 0.85), ((0.1, 4.5, 5.2), 0.85)):
        orb(p, "snowfur", at, (r, r, r), 7, 3, 2.1)
    dust = wings3d_kit.sparkle("#ffffff", "#b0a0ff")
    for i, at in enumerate(((1.7, 6.4, 5.6), (-1.6, 4.4, 6.2), (0.4, 7.0, 6.4))):
        p.picture(dust[i * 3 :] + dust[: i * 3], at, (1.5 - 0.2 * i, 1.5 - 0.2 * i, 0.0), (0, 40 * i, 0), light=15)
    # the mantle
    p.part = ""

    rows = [over(z, y, a, b, reach, 12, wave) for z, y, a, b, reach, wave in ((-3.5, 5.6, 2.0, 2.15, 118, 0), (-2.2, 5.1, 2.62, 2.75, 104, 0), (0.2, 4.7, 3.16, 3.05, 92, 0), (2.6, 4.6, 3.3, 3.0, 84, 0.05), (4.6, 4.6, 3.3, 2.7, 80, 0.1))]
    mantle(p, "dusk", "cosmos", "gold", rows)
    sewn = sewn_star()
    for r, i, size in ((1, 6, 1.7), (2, 3, 1.5), (2, 8, 1.7), (3, 5, 1.6), (1, 2, 1.2), (3, 10, 1.4), (1, 9, 1.2), (3, 1, 1.4)):
        at, out = on_the(rows, r, i)
        p.picture(sewn, at, (size, size, 0.0), along((0, 0.3, -1), out), sides="s", light=14)
    ring = [(squircle(g, 1, 2.3)[0] * 2.1, 6.9 - 0.9 * math.cos(math.radians(g)), -3.6 + squircle(g, 1, 2.3)[1] * 1.7) for g in np.linspace(0, 360, 15)[:-1]]
    rope(p, "gold", ring, 0.75, 0.5, (0, 1, -0.3), closed=True, edge=0.6)
    p.gem((0, 5.7, -5.45), 1.5, (14, 0, 0), "amethyst", light=14)
    # the head
    p.part = "glowa"
    head = np.array((0, 8.9, -4.3))
    rabbit_head(p, head)
    for s in (-1, 1):  # the ears: white at the root, the night sky at the tip
        line = [head + (s * x, y, z) for x, y, z in ((1.15, 1.9, 0.3), (1.5, 3.7, 0.35), (1.95, 5.6, 0.55), (2.5, 7.4, 1.0), (3.1, 8.9, 1.9), (3.5, 9.7, 2.9))]
        wide = [0.75, 1.0, 1.15, 1.1, 0.75, 0.12]
        tube(p, lambda r, i: "snowy" if r < 1 else "dusk" if r < 2 else "cosmos", line, [(w, w * 0.5) for w in wide], 8, (0, 0.1, -1), 2.2, "a", tone=lambda r, i: 0.05 * (-1) ** i, light=6)
        for i, (a, b) in enumerate(zip(line[:4], line[1:5])):
            way = unit(b - a)
            out = unit(np.array((0, 0.1, -1)) - way * (way @ (0, 0.1, -1)))
            p.box(("rosy", "blush", "nova", "nova")[i], (a + b) / 2 + out * (wide[i] + wide[i + 1]) * 0.25, ((wide[i] + wide[i + 1]) * 0.62, float(np.linalg.norm(b - a)) + 0.1, 0.24), along(way, out), light=(3, 6, 10, 12)[i], edge=0.2)
        p.picture(sewn, line[3] + (0, 0.2, -0.82), (0.9, 0.9, 0.0), along(line[4] - line[2], (0, 0, 1)), sides="n", light=15)
    crescent = moon(13)
    outlined(p, crescent, head + (0, 3.5, -1.9), 3.3, turned(-6, 0, 0) @ turned(0, 0, 62), 0.6, light=14)
    rope(p, "gold", [head + (squircle(g, 2.55, 2.6)[0], 1.55 - 0.1 * abs(g) / 90, squircle(g, 2.3, 2.6)[1]) for g in np.linspace(-90, 90, 9)], 0.42, 0.42, (0, 1, 0), edge=0.6)
    p.part = "krag"
    for i, (g, r, y) in enumerate(((30, 6.0, 0.4), (150, 6.3, 2.0), (270, 6.1, -1.0))):
        at = np.array((r * math.sin(math.radians(g)), 7.6 + y, -r * math.cos(math.radians(g))))
        for turn in (0, 180):
            thick_star(p, at, 1.15 - 0.15 * i, turned(0, g + turn, 0), deep=0.45, light=14)
    return p


def panda_head(p, head, ears=(2.35, 2.35, 0.7)):
    """The head of a panda that chews on a stalk of bamboo. ears: the place of the right one."""
    patch = lambda x, y, z: ((((np.abs(x) - 1.45) * 0.8 + (y - head[1] - 0.1) * 0.5) / 1.15) ** 2 + (((np.abs(x) - 1.45) * 0.5 - (y - head[1] - 0.1) * 0.85) / 0.9) ** 2 < 1) * (z < head[2] - 1.0) * 1.0  # noqa: E731
    orb(p, "plush", head, (3.4, 2.8, 2.75), 12, 6, 2.6, paint=coat_of([("#1a1a26", patch)], 215))
    snout(p, "plush", head + (0, -1.05, -2.5), (1.05, 0.82, 0.72), "inkblack", (1.05, 0.62, 0.5))
    eyes(p, head + (1.42, 0.15, -2.6), 1.45, gaze(6, 7, "#a06830"), (0, -16, 0), light=6)
    for s in (-1, 1):
        orb(p, "inky", head + (s * ears[0], *ears[1:]), (1.25, 1.25, 0.75), 9, 4, 2.2, along((s * 0.6, 1, 0.1), (0, 0, -1)))
    leaf = lock(0.8, 2.4, ("#2c7c18", "#58b030", "#b4f068"), 1)
    stalk = [head + q for q in ((-1.7, -1.75, -3.3), (1.9, -1.55, -3.4))]
    rope(p, "bamboo", stalk, 0.45, 0.45, (0, 0, -1), edge=0.5)
    for way in ((1, 0.5, -0.2), (1, -0.4, -0.1), (0.7, 1, 0)):
        p.slice(leaf, stalk[1], way, (0, 0, -1), 0.0, sides="ns")


def panda_master():
    """A small master of the bamboo forest: a hat of straw, a red scarf, over its back a staff with a lantern and a bundle."""
    p = Piece(709, "#1c1824")
    black = ("#1a1a26", lambda x, y, z: ((z < -0.9 - 0.15 * np.abs(x))) * 1.0)
    tube(p, "plush", [(0, 6.2, -4.0), (0, 6.0, -2.8), (0, 5.8, -0.8), (0, 5.6, 1.4), (0, 5.4, 3.3), (0, 5.4, 4.4)],
         [(1.6, 1.8), (2.6, 2.6), (3.0, 2.8), (3.15, 2.95), (2.8, 2.7), (1.6, 1.6)], 12, k=2.4, paint=coat_of([black], 215))
    solid(p, (0, 5.8, 0.0), (3.8, 3.8, 6.8))
    limb(p, "przod_p", "inky", [(1.75, 5.4, -2.6), (1.95, 3.2, -2.9), (1.9, 1.3, -2.8)], [(1.35, 1.5), (1.15, 1.2), (1.05, 1.1)], "inky", (1.2, 0.8, 1.35), toes="#6c6c8c")
    limb(p, "tyl_p", "inky", [(1.9, 5.0, 2.6), (2.1, 3.0, 2.7), (2.0, 1.3, 2.6)], [(1.4, 1.7), (1.25, 1.35), (1.1, 1.15)], "inky", (1.2, 0.8, 1.35), toes="#6c6c8c")
    p.part = "ogon"
    orb(p, "plush", (0, 6.0, 4.9), (0.95, 0.9, 0.9), 8, 4, 2.2)
    # the head
    p.part = "glowa"
    head = np.array((0, 9.9, -4.9))
    panda_head(p, head, (2.7, 3.35, 0.9))  # its ears look out through the hat
    # the hat
    brim = [around(1.05 + 0.18 * math.cos(math.radians(0)), 4.7, 2.2, 16), around(1.95, 3.0, 2.2, 16), around(2.95, 1.45, 2.2, 16), around(3.75, 0.25, 2.2, 16)]
    place = lambda ring, up=0.0: [head + turned(9, 0, 5) @ (np.array(q) + (0, up + 1.0, 0.3)) for q in ring]  # noqa: E731
    skin(p, "straw", [place(r) for r in brim], span=(0.62, 0.86), tone=lambda r, i: 0.09 * (-1) ** (i + r))
    skin(p, "straw", [place(r, -0.28) for r in brim[:2]][::-1], span=(0.3, 0.36))
    rope(p, "straw", place(brim[0], -0.1), 0.5, 0.5, (0, 1, 0), closed=True, edge=0.6)
    rope(p, "cherrywool", place(around(2.12, 2.72, 2.2, 12)), 0.65, 0.35, (0, 1, 0), closed=True, edge=0.4)
    p.round("cherrywool", head + turned(9, 0, 5) @ (0, 4.85, 0.3), 0.5, 0.5, edge=0.4)
    for s in (-1, 1):
        rope(p, "cherrywool", [head + q for q in ((s * 3.0, 1.1, -0.4), (s * 2.9, -1.2, -1.3), (s * 1.2, -2.7, -2.0))], 0.34, 0.3, (s, 0, 0), edge=0.4)
    # the scarf, its ends in the wind
    p.part = ""
    for r, y, w in ((2.45, 7.3, 1.25), (2.6, 6.5, 1.1)):
        ring = [(squircle(g, r, 2.3)[0], y - 0.5 * math.cos(math.radians(g)), -3.7 + squircle(g, r * 0.86, 2.3)[1]) for g in np.linspace(0, 360, 13)[:-1]]
        rope(p, "cherrywool", ring, w, 0.7, (0, 1, -0.2), closed=True, edge=0.5)
    p.box("cherrywool", (1.4, 6.3, -5.6), (1.3, 1.5, 0.9), (0, -30, 14), edge=0.6)
    for start, line in enumerate((((1.5, 6.1, -5.6), (2.6, 4.6, -5.4), (3.6, 3.6, -4.2), (4.6, 3.6, -2.6)), ((1.3, 6.0, -5.8), (1.5, 4.4, -6.2), (1.7, 3.4, -5.6), (2.4, 2.6, -5.0)))):
        path = p.path(line, 5)
        for i, (a, b) in enumerate(zip(path, path[1:])):
            p.box("cherrywool", (a + b) / 2, (1.3, float(np.linalg.norm(b - a)) + 0.12, 0.3), along(b - a, (0.6 - start, 0.2, -1)), tone=0.06 * (-1) ** i, edge=0.4)
        p.box("gold", path[-1], (1.4, 0.35, 0.36), along(path[-1] - path[-2], (0.6 - start, 0.2, -1)), edge=0.6)
    # the staff
    a, b = np.array((-6.2, 11.6, 2.6)), np.array((6.0, 6.4, -0.4))
    bamboo(p, [a + (b - a) * t for t in np.linspace(0, 1, 6)], 0.48, ((b + (0, 0.2, 0), (1, 0.7, 0)), (b, (1, -0.3, 0.2)), (a + (b - a) * 0.8, (0.3, 1, 0))))
    lantern(p, a + (b - a) * 0.05, 1.05)
    sack = a + (b - a) * 0.3 + (0, -0.1, 0.4)
    orb(p, "cherrywool", sack + (0, -1.35, 0.5), (1.5, 1.35, 1.35), 9, 5, 2.3, paint=coat_of([("#ffe8c0", lambda x, y, z: (np.sin(x * 4) * np.sin(z * 4) * np.cos(y * 4) > 0.45) * 0.9)], 135))
    for s in (-1, 1):
        p.slice(lock(1.0, 1.6, ("#a01024", "#d02438", "#ff8080"), 1), sack + (0, -0.2, 0.4), (s, 0.7, 0.2), (0, 0.4, 1), 0.3, sides="nsew")
    return p


PIECES = {
    "pet_kotek": (wizard_cat, "pet"),
    "pet_lisek": (little_fox, "pet"),
    "pet_wilczek": (rune_wolf, "pet"),
    "pet_krolik": (moon_rabbit, "pet"),
    "pet_panda": (panda_master, "pet"),
}
JOINTS = {
    "pet_kotek": {"glowa": ("head", (0, 7.0, -3.9)), "przod_p": ("front_p", (1.3, 4.7, -2.8)), "tyl_p": ("back_p", (1.5, 4.9, 2.4)), "ogon": ("tail", (0, 6.0, 3.7))},
    "pet_lisek": {"glowa": ("head", (0, 7.7, -4.0)), "przod_p": ("front_p", (1.2, 5.2, -2.8)), "tyl_p": ("back_p", (1.4, 5.4, 2.4)), "ogon": ("tail", (0, 6.5, 3.6)),
                  "ogon_p": ("tail_p", (0.2, 6.5, 3.6)), "krag": ("orbit", (0, 8.4, -0.4))},
    "pet_wilczek": {"glowa": ("head", (0, 7.9, -4.0)), "przod_p": ("front_p", (1.4, 5.4, -2.8)), "tyl_p": ("back_p", (1.6, 5.6, 2.5)), "ogon": ("tail", (0, 6.6, 3.7))},
    "pet_krolik": {"glowa": ("head", (0, 7.0, -3.4)), "przod_p": ("front_p", (1.2, 4.2, -2.5)), "tyl_p": ("back_p", (2.0, 3.8, 2.2)), "ogon": ("tail", (0, 4.8, 3.6)), "krag": ("orbit", (0, 7.6, -0.4))},
    "pet_panda": {"glowa": ("head", (0, 7.6, -3.8)), "przod_p": ("front_p", (1.8, 4.8, -2.6)), "tyl_p": ("back_p", (2.0, 4.6, 2.6)), "ogon": ("tail", (0, 5.9, 4.1))},
}
SIZES = {"pet_kotek": 0.8, "pet_lisek": 0.78, "pet_wilczek": 0.82, "pet_krolik": 0.74, "pet_panda": 0.86}
