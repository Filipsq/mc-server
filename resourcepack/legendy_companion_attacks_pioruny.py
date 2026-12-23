"""Shapes of the companions of the storm peaks (135 to 149). See `legendy_companion_attacks.py`.

Their lightning is that of the storm blade (`Current` and `STORM` of `legendy_attacks_raigen.py`): white in the middle,
yellow around it, blue where it meets the air. Creatures and things are drawn in the colours of the companion they
belong to: storm blue, violet, copper and gold.
"""

import math
import random

import numpy as np

from legendy_attack_kit import (GLIDING, LEAN, OVER, PULL, TURN, UPRIGHT, blur, box, cracks, crossed, drawn, face, fbm, flat, grid, halo, lying, mirrored, over, paint,
                                recolored, shining, soft, standing, strip, swatches, tone)
from legendy_attacks_raigen import STORM, Current
from legendy_companion_attacks_wspolne import wspolne_szczeki

NIGHT, NAVY, STEEL, SKY, PALE = (20, 22, 58), (38, 52, 128), (70, 116, 214), (126, 186, 255), (214, 236, 255)
GOLD, COPPER, CREAM, WHITE = (255, 204, 66), (214, 128, 48), (255, 238, 188), (255, 255, 255)
BRASS_LINE = (150, 88, 22)


# ---------------------------------------------------------------- brushes of this file

def charged(w, strokes, h=None, seed=1, core=0.0, rim=1.6, glow=3.0, haze=5.0):
    """Lightning along lines. Places are those of `drawn` (x -1..1, y from the top down in the same measure); a stroke is
    (points, thick, thin) in pixels, and with (points, thick, thin, steps, swing) it jumps to and fro on its way."""
    h = h or w
    c = Current(w, h, seed)
    for points, thick, thin, *wild in strokes:
        way = [((x + 1) * w / 2, (y + h / w) * w / 2) for x, y in points]
        if wild:
            steps, swing = wild
            way = [p for a, b in zip(way, way[1:]) for p in c.zig(a, b, steps, swing)[:-1]] + [way[-1]]
        c.line(way, thick, thin)
    return paint(c.heat(core, rim, glow, haze), STORM, 20)


def spikes(x, y, count, long, short, turn=0.0, lean=0.0, flat_=1.0):
    """The outline of a mane or a burst: `count` points around (x, y), `lean` sweeps them to one side."""
    out = []
    for k in range(count * 2):
        a, r = TURN * (k / (count * 2) + turn), (long if k % 2 == 0 else short)
        a += lean if k % 2 == 0 else 0
        out.append((x + math.sin(a) * r, y - math.cos(a) * r * flat_))
    return out


def fitted(parts, by, dx=0.0, dy=0.0):
    """The parts of `drawn` a little smaller, so that a halo has room around them."""
    out = []
    for colour, shape, *how in parts:
        if isinstance(shape[0], (int, float)):
            shape = (shape[0] * by + dx, shape[1] * by + dy, shape[2] * by, shape[3] * by, *shape[4:])
        else:
            shape = [(x * by + dx, y * by + dy) for x, y in shape]
        if how and how[0] != "soft":
            how = [tuple(r * by for r in how[0]) if isinstance(how[0], tuple) else how[0] * by]
        out.append((colour, shape, *how))
    return out


# ---------------------------------------------------------------- 135 the lion: his roar, his mane, his jaws in the sky

def pioruny_szpony():
    """Four claws that struck with current in them."""
    strokes = []
    for k, (x, top, tall) in enumerate(((-.62, -.5, 1.16), (-.2, -.84, 1.62), (.24, -.8, 1.56), (.64, -.42, 1.1))):
        points = [(x + .3 - .52 * t + (.055 if i % 2 else -.055), top + tall * t) for i, t in enumerate((0, .16, .34, .5, .7, 1))]
        strokes.append((points[:4], 1, 5.4))
        strokes.append((points[3:], 5.4, .4))
    return charged(64, strokes, glow=3.2, haze=5.4)


def pioruny_grzywa():
    """His mane when it stands on end: long and short flashes around an empty middle, seen from the front."""
    rng = random.Random(4)
    strokes = []
    for k in range(26):
        a = TURN * (k + rng.uniform(-.2, .2)) / 26
        near, far = rng.uniform(.34, .42), (rng.uniform(.84, .97) if k % 2 == 0 else rng.uniform(.58, .7))
        strokes.append(([(math.sin(a) * near, -math.cos(a) * near), (math.sin(a + .16) * far, -math.cos(a + .16) * far)], 5 if k % 2 == 0 else 3.4, .4, 2, 3))
    ring = [(math.sin(TURN * k / 22) * (.36 + .05 * (k % 2)), -math.cos(TURN * k / 22) * (.36 + .05 * (k % 2))) for k in range(23)]
    return charged(96, strokes + [(ring, 2.4, 2.4)], seed=8, glow=3.4, haze=6)


def pioruny_ryk():
    """The wall of a roar: air pressed into folds, a flash runs along its upper edge. It stands on the ground."""
    w, h = 96, 48
    x, y = np.meshgrid(np.arange(w) + .5, np.arange(h) + .5)
    top = 11 + 5 * np.sin(x / w * TURN) + 3 * np.sin(x / w * 3 * TURN + 1)
    down = np.clip((y - top) / (h - top), 0, 1)
    folds = .5 + .5 * np.sin(x / w * 13 * TURN + 2.2 * np.sin(down * 4))
    air = np.where(y > top, (.78 - .62 * down) * (.35 + .65 * (folds > .55)), 0)
    c = Current(w, h, 12)
    edge = [(i * w / 24, float(np.interp(i * w / 24, x[0], top[0])) + (2.6 if i % 2 else -2.6)) for i in range(25)]
    c.line(edge, 3.4, 3.4)
    for i in range(3, 24, 5):
        c.line(c.zig(edge[i], (edge[i][0] + 3, edge[i][1] + 22), 2, 3), 2, .3, .4)
    return over(paint(c.heat(0, 1.6, 3, 5), STORM, 20), tone(np.round(air * 6) / 6, (96, 140, 255)))


def pioruny_lew():
    """The head of a lion of lightning from the front, his mouth torn open; the lower jaw is a picture of its own."""
    dark, blue, light, fur, shade, mouth = (30, 44, 150), (58, 112, 246), (150, 208, 255), (255, 190, 56), (226, 134, 34), (34, 14, 62)
    face = drawn(128, fitted([
        (dark, spikes(0, -.02, 19, .97, .66, .012, .1, .9)),
        (blue, spikes(0, -.03, 17, .84, .56, .03, -.08, .9)),
        (light, spikes(0, -.04, 15, .66, .5, 0, .06, .92)),
        (shade, [(.26, -.44), (.36, -.74), (.56, -.66), (.56, -.38)], "soft"), (dark, [(.36, -.48), (.41, -.64), (.5, -.58), (.49, -.42)], "soft"),
        (fur, [(-.2, -.6), (.2, -.6), (.46, -.36), (.5, -.02), (.4, .22), (.42, .58), (.26, .74), (-.26, .74), (-.42, .58), (-.4, .22), (-.5, -.02), (-.46, -.36)], "soft"),
        (shade, [(.1, -.42), (.46, -.36), (.5, -.2), (.16, -.2)]),                                     # brows
        (mouth, [(-.3, .2), (.3, .2), (.34, .56), (.18, .78), (-.18, .78), (-.34, .56)], "soft"),      # the open mouth
        ((236, 88, 120), [(-.13, .6), (0, .5), (.13, .6), (.12, .78), (-.12, .78)], "soft"),
        (CREAM, [(0, .02), (.24, .0), (.36, .14), (.3, .29), (.06, .27), (0, .24)], "soft"),           # the muzzle
        (shade, [(-.1, -.4), (.1, -.4), (.13, .02), (-.13, .02)]),
        (NIGHT, [(-.15, -.02), (.15, -.02), (.07, .12), (-.07, .12)], "soft"), (NIGHT, [(0, .1), (0, .22)], .035),
        (WHITE, [(.17, .24), (.29, .24), (.225, .56)]), (WHITE, [(.02, .25), (.09, .25), (.055, .36)]), (WHITE, [(.09, .25), (.16, .25), (.125, .37)]),
        (NIGHT, [(.13, -.24), (.4, -.3), (.42, -.12), (.2, -.09)]),
        (PALE, [(.17, -.21), (.38, -.265), (.36, -.14), (.22, -.12)]), (WHITE, [(.25, -.22), (.33, -.24), (.31, -.15), (.25, -.14)]),
        (NIGHT, [(.22, .12), (.24, .12)], .03), (NIGHT, [(.27, .16), (.29, .16)], .03),
        (light, [(0, -.6), (.09, -.5), (0, -.36)]),
    ], .93), h=112, mirror=True, glow=(PALE, WHITE))
    rays = []
    for k in range(-8, 9):
        a = k * .3
        s, c = math.sin(a), -math.cos(a)
        long = .92 if k % 2 == 0 else .74
        rays.append(([(s * .52, c * .47 - .03), (s * long * .93, c * long * .82 - .03)], 3.4 if k % 2 == 0 else 2.2, .4, 2, 4))
    return halo(over(charged(128, rays, h=112, seed=21, rim=1.3, glow=2.4, haze=3.6), face), (72, 112, 255), 5, .75)


def pioruny_zuchwa():
    """The lower jaw to `pioruny_lew`: fangs that point up, a chin and a beard of lightning."""
    return halo(drawn(64, fitted([
        ((30, 44, 150), [(-.94, -.36), (-.8, .22), (-.6, .06), (-.42, .62), (-.2, .3), (0, .74), (.2, .3), (.42, .62), (.6, .06), (.8, .22), (.94, -.36)]),
        ((58, 112, 246), [(-.84, -.38), (-.66, .06), (-.5, -.06), (-.34, .4), (-.16, .14), (0, .5), (.16, .14), (.34, .4), (.5, -.06), (.66, .06), (.84, -.38)]),
        (WHITE, [(.36, -.22), (.58, -.22), (.5, -.74)]), (WHITE, [(.05, -.24), (.17, -.24), (.11, -.46)]), (WHITE, [(.2, -.24), (.32, -.24), (.26, -.48)]),
        ((255, 190, 56), [(-.82, -.42), (-.62, -.3), (0, -.24), (.62, -.3), (.82, -.42), (.66, .02), (.3, .2), (-.3, .2), (-.66, .02)], "soft"),
        (CREAM, [(-.4, -.2), (.4, -.2), (.28, .1), (-.28, .1)], "soft"),
    ], .93), h=48, mirror=True, glow=(WHITE,)), (72, 112, 255), 4, .7)


# ---------------------------------------------------------------- 136 the shy firefly: it lights up when it blushes

def pioruny_swietlik():
    """One of the swarm, seen from above, its head at the top and its tail alight."""
    blue, wing = (52, 58, 190), (196, 240, 255)
    return halo(drawn(48, [
        (wing, [(.08, -.12), (.86, -.62), (.96, -.2), (.3, .12)], "soft"), ((120, 214, 232), [(.1, .02), (.72, .1), (.62, .42), (.14, .18)], "soft"),
        (NIGHT, [(.08, -.52), (.26, -.86)], .09), (GOLD, (.28, -.86, .1, .1)),
        ((255, 236, 120), [(-.26, .1), (.26, .1), (.22, .68), (0, .9), (-.22, .68)], "soft"), (WHITE, (0, .5, .13, .2)),
        (blue, [(-.24, -.2), (.24, -.2), (.26, .2), (-.26, .2)], "soft"), (blue, (0, -.42, .28, .24)),
        (WHITE, (.13, -.5, .06, .07)),
    ], mirror=True, glow=(WHITE, (255, 236, 120))), (255, 226, 96), 4, .8)


def pioruny_spiecie():
    """A short circuit: a white flash that spits seven sparks, long and short, each of them bent its own way."""
    strokes = []
    for k, (far, side) in enumerate(((.95, .13), (.66, -.17), (.86, -.12), (.6, .15), (.93, .16), (.7, .12), (.8, -.16))):
        a = TURN * k / 7 - 1.1
        spot = lambda r, off: (math.cos(a) * r - math.sin(a) * off, math.sin(a) * r + math.cos(a) * off)
        strokes.append(([(0, 0), spot(far * .55, side), spot(far * .5, -side * .8), spot(far, side * .3)], 4.6, .4))
    u, v = grid(64)
    heart = paint(np.clip(1.2 - np.hypot(u, v) * 2.4, 0, 1), ((0, 255, 210, 90, 0), (.25, 255, 214, 90, .5), (.55, 255, 246, 190, 1), (1, 255, 255, 255, 1)), 6)
    return over(heart, charged(64, strokes, glow=3.2, haze=5.4))


def pioruny_obwod():
    """The current that runs from firefly to firefly: eight corners, each a small flash; it faces the viewer."""
    rng = random.Random(3)
    ends = [(math.sin(TURN * k / 8) * .84, -math.cos(TURN * k / 8) * .84) for k in range(9)]
    strokes = [([a, b], 2.6, 2.6, 2, 3.4) for a, b in zip(ends, ends[1:])]
    inner = charged(96, [([ends[k], ends[(k + 3) % 8]], 1, 1, 3, 2) for k in range(8)], seed=6, rim=1, glow=1.8, haze=2.8)
    for x, y in ends[:8]:
        for _ in range(4):
            a = rng.uniform(0, TURN)
            strokes.append(([(x, y), (x + math.cos(a) * .14, y + math.sin(a) * .14)], 4.4, .4))
    return over(charged(96, strokes, seed=5, glow=3, haze=5), inner)


def pioruny_olsnienie():
    """All the light it gathered, let go at once: the firefly itself, made of light, its eyes shut and its cheeks red."""
    light, warm, wing, line = (255, 250, 224), (255, 222, 104), (206, 244, 255), (150, 92, 30)
    bug = drawn(96, fitted([
        (wing, [(.2, .1), (.62, -.5), (.96, -.62), (.98, -.24), (.7, .16), (.3, .3)], "soft"), ((150, 222, 246), [(.24, .22), (.8, .2), (.86, .46), (.54, .56), (.26, .4)], "soft"),
        (warm, [(.5, -.36), (.86, -.44)], .05), (warm, [(.4, -.06), (.84, -.16)], .05), (warm, [(.38, .3), (.74, .36)], .04),
        (warm, [(.16, -.44), (.3, -.74)], (.09, .06)), ((255, 178, 60), (.34, -.8, .12, .12)),
        (warm, [(-.3, .3), (.3, .3), (.26, .74), (0, .95), (-.26, .74)], "soft"), (light, [(-.16, .42), (.16, .42), (.12, .7), (0, .82), (-.12, .7)], "soft"),
        (light, [(-.34, -.46), (.34, -.46), (.5, -.24), (.5, .22), (.32, .42), (-.32, .42), (-.5, .22), (-.5, -.24)], "soft"),
        (line, [(.15, -.1), (.29, -.02), (.15, .06)], .055),                              # eyes pressed shut
        (line, [(-.07, .16), (0, .21), (.07, .16)], .05), ((255, 138, 128), (.36, .15, .1, .065)),
    ], .88), mirror=True, glow=(light, warm, (255, 138, 128)), line=.55)
    return halo(bug, (255, 216, 90), 6, .95)


# ---------------------------------------------------------------- 137 the eel: it winds around its prey and becomes a coil

# The colours of everything with a body, four in a row; numbers 4 and 14 shine.
BODY = ((24, 74, 132), (46, 114, 184), (132, 200, 228), (240, 212, 70),
        (255, 242, 150), (204, 234, 255), (244, 252, 255), (138, 192, 236),
        (92, 68, 190), (46, 36, 108), (236, 180, 54), (190, 108, 52),
        (176, 186, 212), (78, 86, 118), (126, 242, 255), (20, 20, 44))
EEL, EEL_LIGHT, BELLY, FIN, GLOW, ICE, SNOW, FROST, VIOLET, PLUM, BRASS, BRONZE, IRON, SLATE, VOLT, INK = range(16)


def around(boxes_at):
    """Eight pieces of a ring: `boxes_at(wide, near)` makes the piece in front, `near` is its distance from the middle in
    the given direction. Pieces at the corners are turned by 45 degrees."""
    parts = []
    for back in (False, True):
        for turn in (0, 45, -45):
            parts += boxes_at("z", back, turn)
    for back in (False, True):
        parts += boxes_at("x", back, 0)
    return parts


def coil(half=6.1, thick=1.55, high=1.5):
    """One winding of the eel, one block wide: its back with yellow fins on it, a pale belly on the inside."""
    long = half * math.tan(math.radians(22.5)) + .55

    def piece(axis, back, turn):
        def at(lo, hi, y0, y1, patch, wide=long, glow=False):
            near, far = (8 + lo, 8 + hi) if back else (8 - hi, 8 - lo)
            frm, to = ((8 - wide, 8 + y0, near), (8 + wide, 8 + y1, far)) if axis == "z" else ((near, 8 + y0, 8 - wide), (far, 8 + y1, 8 + wide))
            return box(frm, to, patch, ("y", turn) if turn else None, glow)
        skin = [at(half - thick, half + thick, -high, high, EEL), at(half - thick - .25, half - thick + .4, -high * .7, high * .7, BELLY, long * .92),
                at(half + thick - .4, half + thick + .3, -.45, .45, GLOW, long * .96, True)]
        if turn:  # the corners are turned already, so their fins stay blunt and low
            return skin + [at(half - .4, half + .4, high, high + .7, FIN, .6)]
        fins, spot = [], 8 + half if back else 8 - half
        for side in (-1.7, 1.7):  # a cube on its edge is a spike
            c = (8 + side, 8 + high + .15, spot) if axis == "z" else (spot, 8 + high + .15, 8 + side)
            fins.append(box([v - .8 for v in c], [v + .8 for v in c], FIN, (axis, 45), origin=c))
        return skin + fins
    return around(piece)


def pioruny_porazenie(phase=0.0):
    """What an electric shock looks like in a comic: two bursts in each other, and they change places."""
    k = round(phase * 2)
    rng = random.Random(30 + k)

    def burst(count, long, short, turn):
        return [(math.sin(TURN * (i / (2 * count) + turn)) * r, -math.cos(TURN * (i / (2 * count) + turn)) * r)
                for i in range(2 * count) for r in ((long if i % 2 == 0 else short) * rng.uniform(.86, 1.06),)]
    outer, inner = ((255, 214, 60), (255, 255, 255)) if k == 0 else ((118, 216, 255), (255, 246, 170))
    return halo(drawn(64, [
        (NAVY, burst(12, .92, .56, 0)), (outer, burst(12, .8, .47, 0)), (NAVY, burst(10, .56, .34, .04)), (inner, burst(10, .47, .27, .04)),
    ], glow=(outer, inner), line=.5), (90, 130, 255), 3, .7)


def pioruny_wyladowanie(phase=0.0):
    """The coil lets go: from its top the current bends over to the ground on all sides."""
    n, seed = 96, 60 + round(phase * 2)
    c = Current(n, n, seed)
    place = lambda x, y: ((x + 1) * n / 2, (y + 1) * n / 2)
    for k, (far, high) in enumerate(((.92, .3), (.66, .24), (.4, .12), (-.9, .26), (-.62, .28), (-.36, .1))):
        way = [place(far * (1 - (1 - t) ** 2), -.52 - high * 4 * t * (1 - t) + 1.48 * t ** 2.6) for t in np.linspace(0, 1, 7)]
        points = [q for a, b in zip(way, way[1:]) for q in c.zig(a, b, 1, 3.4)[:-1]] + [way[-1]]
        c.line(points, 4.6 if k % 3 == 0 else 3.2, 1.4)
        x, y = way[-1]
        for side in (-7, 7):
            c.line([(x, y - 2), (x + side, y - 5)], 1.6, .3)
    for far, high in ((.5, -.95), (-.46, -.97), (.06, -.99)):
        c.bolt(place(0, -.52), place(far, high), 3, 2, 3, 1, .4, .5)
    out = paint(c.heat(0, 1.6, 3, 5), STORM, 20)
    u, v = grid(n)
    r = np.hypot(u, v + .52)
    return over(paint(np.clip(1.15 - r / .17, 0, 1), ((0, 255, 220, 110, 0), (.2, 255, 224, 120, .8), (.6, 255, 250, 210, 1), (1, 255, 255, 255, 1)), 5), out)


# ---------------------------------------------------------------- 138 the hail cloud: offended, crying, relieved

def hail():
    """A hailstone."""
    return [box((3.6, 3.6, 3.6), (12.4, 12.4, 12.4), ICE), box((4.8, 2.2, 4.8), (11.2, 13.8, 11.2), SNOW), box((2.2, 4.8, 4.8), (13.8, 11.2, 11.2), FROST),
            box((4.8, 4.8, 2.2), (11.2, 11.2, 13.8), ICE), box((5.4, 13.4, 5.6), (8.4, 14.3, 8.6), SNOW)]


def boulder():
    """The hailstone that is larger than the cloud itself: a rough lump of ice that sulks just like she does."""
    parts = [box((1.4, 1.4, 1.4), (14.6, 14.6, 14.6), ICE), box((.2, 3.2, 3.2), (15.8, 12.8, 12.8), FROST), box((3.2, .2, 3.2), (12.8, 15.8, 12.8), SNOW),
             box((3.2, 3.2, .2), (12.8, 12.8, 15.8), ICE), box((3, 3, 3), (13, 13, 13), FROST, ("y", 45)), box((2, 2.6, 2), (14, 12.6, 14), SNOW, ("x", 22.5)),
             box((9.6, 14.4, 4.4), (13.4, 17, 8.2), SNOW, ("z", -14)), box((2.4, 14, 8), (6, 16.4, 11.4), ICE, ("z", 12)), box((14.6, 9, 8.6), (16.8, 12.6, 12), SNOW)]
    for back in (False, True):  # her face, in front and behind
        z0, z1 = (15.2, 16.5) if back else (-.5, .8)
        for side in (-1, 1):
            x = 8 + side * 3
            parts += [box((x - 1.1, 7.4, z0), (x + 1.1, 9.6, z1), INK), box((x - 1.9, 10.2, z0), (x + 1.9, 11.4, z1 + (.2 if back else 0)), PLUM, ("z", side * 20), origin=(x, 10.8, 8))]
        parts += [box((6, 4.6, z0), (10, 5.6, z1), INK), box((5, 3.8, z0), (6.2, 4.9, z1), INK), box((9.8, 3.8, z0), (11, 4.9, z1), INK)]
    return parts


def pioruny_piorunek():
    """The little flash she throws in, straight out of a comic."""
    return halo(drawn(32, [
        ((255, 206, 48), [(.24, -1.38), (-.72, .14), (-.12, .14), (-.36, 1.36), (.74, -.34), (.1, -.34), (.56, -1.38)]),
        ((255, 246, 176), [(.24, -1.22), (-.46, .0), (-.28, .0), (.4, -1.22)]),
    ], h=48, glow=((255, 246, 176),), line=.35), (110, 150, 255), 2.4, .8)


def lumps(colour, puffs, scale=1.0):
    return [(colour, (x, y, r * scale, r * scale * .92)) for x, y, r in puffs]


SULK = ((-.62, .1, .3), (.62, .1, .3), (-.36, -.2, .3), (.36, -.2, .3), (0, -.3, .34), (-.32, .22, .34), (.32, .22, .34), (0, .2, .4))


def pioruny_foch():
    """A cloud that has had enough: dark, its brows drawn together, and it bawls."""
    dark, body, light, tear = (44, 42, 92), (84, 82, 150), (120, 122, 196), (142, 222, 255)
    return halo(drawn(96, lumps(dark, SULK, 1.06) + lumps(body, SULK, .94) + [
        (light, (-.36, -.3, .16, .1)), (light, (.02, -.44, .2, .1)), (light, (.4, -.3, .14, .09)), (light, (-.66, 0, .1, .08)),
        (NIGHT, [(.1, -.1), (.42, -.24), (.44, -.14), (.14, .0)]), (NIGHT, [(-.1, -.1), (-.42, -.24), (-.44, -.14), (-.14, .0)]),      # brows
        (WHITE, (.27, .02, .1, .09)), (WHITE, (-.27, .02, .1, .09)), (NIGHT, (.25, .04, .055, .065)), (NIGHT, (-.25, .04, .055, .065)),
        (NIGHT, [(-.17, .34), (-.1, .2), (.1, .2), (.17, .34), (.1, .42), (-.1, .42)], "soft"), ((230, 96, 130), (0, .37, .08, .04)),
        (tear, [(.27, .08), (.34, .3), (.33, .6)], (.09, .13)), (tear, [(-.27, .08), (-.34, .3), (-.33, .6)], (.09, .13)),
        (WHITE, [(.3, .16), (.33, .34)], .035), (WHITE, [(-.3, .16), (-.33, .34)], .035),
        ((214, 110, 150), (.46, .14, .07, .045)), ((214, 110, 150), (-.46, .14, .07, .045)),
    ], h=64, glow=(WHITE, tear)), (92, 110, 230), 4, .6)


def pioruny_ulga():
    """The same cloud a moment later: white and light, eyes closed, a small sigh leaves its mouth."""
    shade, body, light = (150, 176, 220), (232, 242, 255), (255, 255, 255)
    return halo(drawn(96, lumps(shade, SULK, 1.0) + lumps(body, SULK, .9) + [
        (light, (-.36, -.3, .18, .11)), (light, (.02, -.44, .22, .11)), (light, (.4, -.3, .16, .1)),
        (NAVY, [(.16, .0), (.25, .07), (.36, .0)], .05), (NAVY, [(-.16, .0), (-.25, .07), (-.36, .0)], .05),
        (NAVY, (0, .24, .075, .085)), ((236, 120, 140), (0, .27, .045, .04)),
        ((255, 170, 180), (.44, .16, .08, .05)), ((255, 170, 180), (-.44, .16, .08, .05)),
        (light, (.72, .42, .07, .06)), (light, (.86, .5, .045, .04)),
    ], h=64, glow=(light,)), (255, 240, 190), 5, .7)


def pioruny_lzy():
    """Tears that shoot out of both eyes in an arc, as only an offended cloud can cry."""
    tear, light = (92, 186, 255), (222, 246, 255)
    arc = lambda lift, far, till: [(.1 + far * t, .1 - lift * 4 * t * (1 - t) + .72 * t * t) for t in np.linspace(0, till, 7)]
    drops = [(.8, .5, .055, .09), (.9, .74, .06, .1), (.7, .8, .045, .08), (.56, .28, .045, .07), (.6, .56, .05, .09)]
    return drawn(64, [
        (tear, arc(.86, .74, .82), (.07, .17)), (light, [(x, y - .02) for x, y in arc(.86, .74, .78)], (.025, .06)),
        (tear, arc(.56, .5, .72), (.05, .12)), (light, [(x, y - .015) for x, y in arc(.56, .5, .68)], (.02, .04)),
        *[(tear, d) for d in drops], *[(light, (x - .012, y - .03, rx * .4, ry * .4)) for x, y, rx, ry in drops],
        (tear, (.78, .95, .16, .035)), (light, (.76, .94, .07, .02)),
    ], mirror=True, glow=(light,), line=.45)


def pioruny_bazgrol():
    """The scribble over the head of someone who is cross: a pencil gone round and round, wider and wider."""
    way = [((.1 + .037 * k) * math.cos(.62 * k + .4), (.1 + .035 * k) * math.sin(.62 * k + .4) + .02 * (k % 3) - .04) for k in range(20)]
    way += [(.78, -.62), (.6, -.7), (.88, -.86)]
    return drawn(48, [((214, 206, 255), way, .16), (NIGHT, way, .085)], line=None)


def pioruny_ulewa(phase=0.0):
    """A downpour: thick slanting threads of water that fall by a third of the picture from frame to frame."""
    rng = random.Random(9)
    deep, water, light = (64, 126, 224), (134, 200, 255), (232, 248, 255)
    parts = []
    for k in range(34):
        x, y, long = -.95 + 1.9 * (k + rng.uniform(.1, .9)) / 34, k * 1.236 % 2, rng.uniform(.34, .62)
        top = -1 - long + (y + phase * 2) % 2
        for lift in (0, -2):  # what leaves below comes back at the top
            way = [(x + .1 - .07 * (top + lift + 1), top + lift), (x + .1 - .07 * (top + lift + long + 1), top + lift + long)]
            if way[1][1] > -1 and way[0][1] < 1:
                parts += [(deep if k % 3 else water, way, (.02, .055)), (water if k % 3 else light, way, (.008, .026))]
    return drawn(64, parts, glow=(light, water), line=None)


# ---------------------------------------------------------------- 139 the eagle: feathers like lightning rods, a bird of the whole sky

def rod():
    """A feather of the eagle that stuck in the ground: a brass quill, a vane in steps, a point that waits for lightning."""
    parts = [box((7.5, 5.5, 7.5), (8.5, 29.5, 8.5), BRASS), box((7.2, 29, 7.2), (8.8, 31.6, 8.8), GLOW, glow=True)]
    for k, wide in enumerate((1.6, 2.6, 3.3, 3.7, 3.7, 3.3, 2.6, 1.6)):
        y = 12.4 + k * 2.05
        for side in (-1, 1):
            tip = wide + (.5 if side > 0 else 0)
            x = sorted((8 + side * .5, 8 + side * tip))
            parts.append(box((x[0], y, 7.65), (x[1], y + 2.05, 8.35), (VIOLET, PLUM)[(k + (side > 0)) % 2], ("z", side * 14), origin=(8, y, 8)))
        if k % 2:
            edge = 8 + wide
            parts.append(box((edge - .3, y + .3, 7.55), (edge + .5, y + 1.8, 8.45), BRASS, ("z", 14), origin=(8, y, 8)))
    return parts


def pioruny_ptak(phase=0.0):
    """The sky folds into an eagle that comes straight at you, wings spread, talons first. Its wings beat once a loop."""
    lift = .2 if phase else -.04
    night, dark, wing, edge, light = (22, 22, 74), (44, 42, 138), (92, 80, 214), (255, 200, 60), (170, 214, 255)
    bend = lambda points, by=1.0: [(x, y + lift * by * (max(x - .1, 0) / .85) ** 1.4) for x, y in points]
    tips = ((.99, -.3), (.98, -.06), (.9, .14), (.78, .3), (.64, .4), (.5, .44), (.36, .42), (.24, .34))

    def vane(reach, wide):  # a row of feathers under the bone of the wing: each tip, and the notch before the next
        bone, out = [(.08, -.06), (.24, -.36), (.44, -.52), (.66, -.56), (.86, -.5)], []
        for k, (x, y) in enumerate(tips):
            root = (.88 - .1 * k, -.42 + .02 * k)
            out.append((root[0] + (x - root[0]) * reach, root[1] + (y - root[1]) * reach))
            if k < len(tips) - 1:
                nx, ny = (x + tips[k + 1][0]) / 2, (y + tips[k + 1][1]) / 2
                out.append((root[0] - .05 + (nx - root[0] + .05) * (reach - wide), root[1] + (ny - root[1]) * (reach - wide)))
        return bend(bone + out + [(.1, .2)])
    parts = [
        (dark, [(-.2, .24), (.2, .24), (.34, .66), (.22, .6), (.12, .73), (0, .66), (-.12, .73), (-.22, .6), (-.34, .66)]), (edge, [(.1, .5), (.24, .62), (.12, .68)]),
        (night, vane(1, .3)), (dark, vane(.86, .26)), (wing, vane(.62, .16)), (light, vane(.38, .1)),
        (edge, bend([(.06, -.02), (.22, -.38), (.43, -.56), (.66, -.62), (.9, -.56), (1.0, -.4), (.86, -.48), (.66, -.5), (.46, -.44), (.28, -.26), (.12, .04)])),
        (dark, [(-.21, -.22), (.21, -.22), (.25, .08), (.14, .4), (-.14, .4), (-.25, .08)], "soft"),
        (wing, [(-.16, -.16), (.16, -.16), (.19, .06), (.1, .32), (-.1, .32), (-.19, .06)], "soft"),
        *[(light, [(x - .05, y), (x + .05, y), (x, y + .08)]) for y in (-.06, .06, .18) for x in (0, .1 - .1 * (y > .1))],
        (edge, [(.13, .3), (.2, .46)], .09), *[(edge, [(.2, .46), (x, y)], (.075, .02)) for x, y in ((.1, .6), (.2, .66), (.31, .58))],
        (night, [(-.2, -.46), (.2, -.46), (.24, -.24), (.12, -.04), (-.12, -.04), (-.24, -.24)], "soft"),
        (wing, [(-.17, -.46), (.17, -.46), (.2, -.26), (.1, -.08), (-.1, -.08), (-.2, -.26)], "soft"), (light, [(.03, -.3), (.19, -.42), (.19, -.22), (.06, -.17)]),
        (edge, [(.05, -.42), (.27, -.64), (.19, -.36)]), (edge, [(-.05, -.46), (0, -.7), (.05, -.46)]),
        (edge, [(-.09, -.3), (.09, -.3), (.06, -.13), (0, -.0), (-.06, -.13)]), (BRASS_LINE, [(0, -.24), (0, -.08)], .03),
        (WHITE, [(.07, -.27), (.18, -.35), (.17, -.255)]),
    ]
    fly = drawn(128, fitted(parts, .95), h=96, mirror=True, glow=(WHITE,))
    live = []
    for side in (-1, 1):
        live.append(([(side * x * .95, y * .95) for x, y in bend([(.14, -.1), (.3, -.36), (.5, -.52), (.74, -.56), (.97, -.42)])], 3.4, 1, 2, 2.6))
        for k in (0, 1, 2, 3, 5):
            (x, y), = bend([tips[k]])
            (x0, y0), = bend([(.86 - .1 * k, -.4)])
            live.append(([(side * x0 * .95, y0 * .95), (side * x * .93, y * .93)], 2, .4, 2, 2))
    return halo(over(charged(128, live, h=96, seed=70 + round(phase * 2), rim=1.2, glow=2, haze=3), fly), (84, 124, 255), 4, .85)


# ---------------------------------------------------------------- 140 the steed: horseshoes and a herd of lightning

def pioruny_podkowa():
    """The print of his hoof: a golden horseshoe, open towards him."""
    way = [(math.sin(a) * .56, -math.cos(a) * .62 + .04) for a in np.linspace(-2.45, 2.45, 13)]
    nails = [(math.sin(a) * .56, -math.cos(a) * .62 + .04) for a in (-1.9, -1.25, -.6, .6, 1.25, 1.9)]
    return halo(drawn(48, [((255, 206, 70), way, .4), ((255, 240, 168), [(x * .86, y * .86) for x, y in way], .07), (BRASS_LINE, way, .13)]
                      + [(NIGHT, (x, y, .055, .055)) for x, y in nails], glow=((255, 240, 168),)), (255, 220, 90), 4, .8)


def pioruny_kon(phase=0.0):
    """One of the herd at full gallop, from the side: stretched out, landing, gathered. Mane and tail are lightning."""
    k = round(phase * 3) % 3
    coat, light, far, hoof = (44, 58, 150), (96, 138, 240), (24, 30, 88), (255, 204, 66)
    lift = (-.05, .03, -.01)[k]
    front = (([(.3, .02), (.6, .1), (.9, .16)], [(.28, .02), (.52, .24), (.8, .34)]),
             ([(.3, .04), (.44, .3), (.4, .58)], [(.28, .02), (.56, .18), (.56, .4)]),
             ([(.3, .04), (.38, .3), (.14, .44)], [(.28, .02), (.5, .22), (.3, .36)]))[k]
    hind = (([(-.4, .0), (-.6, .18), (-.94, .28)], [(-.36, .02), (-.52, .28), (-.8, .44)]),
            ([(-.4, .0), (-.36, .3), (-.6, .46)], [(-.36, .02), (-.5, .24), (-.78, .32)]),
            ([(-.4, .0), (-.16, .22), (-.06, .54)], [(-.36, .02), (-.3, .28), (-.3, .56)]))[k]
    leg = lambda way, colour: [(colour, [(x, y + lift) for x, y in way], (.17, .075)), (hoof, (way[-1][0], way[-1][1] + lift + .02, .06, .05))]
    flow = (.03, -.03, 0)[k]
    mane = [(.6, -.6), (.34, -.62 + flow), (.4, -.52), (.12, -.52 + flow), (.24, -.42), (-.02, -.38 - flow), (.18, -.3), (.1, -.22), (.36, -.24), (.52, -.44)]
    tail = [(-.42, -.2), (-.66, -.36 + flow), (-.62, -.24), (-.96, -.3 - flow), (-.74, -.14), (-.98, -.06 + flow), (-.62, -.06), (-.46, -.04)]
    shift = lambda points: [(x, y + lift) for x, y in points]
    parts = [
        *leg(front[1], far), *leg(hind[1], far), ((255, 214, 70), shift(tail)), ((255, 250, 214), shift([(-.44, -.16), (-.72, -.26), (-.64, -.16), (-.86, -.12), (-.5, -.08)])),
        (coat, shift([(-.52, -.14), (-.32, -.25), (.04, -.2), (.32, -.27), (.45, -.06), (.32, .13), (.02, .1), (-.28, .13), (-.5, .06)]), "soft"),
        (coat, shift([(.18, -.2), (.4, -.52), (.56, -.56), (.58, -.34), (.46, -.02), (.26, .02)]), "soft"),
        (light, shift([(-.44, -.16), (-.28, -.22), (.04, -.17), (.26, -.2), (.1, -.12), (-.3, -.12)]), "soft"),
        *leg(front[0], coat), *leg(hind[0], coat),
        ((255, 214, 70), shift(mane)), ((255, 250, 214), shift([(.52, -.54), (.34, -.55), (.38, -.47), (.2, -.45), (.28, -.37), (.14, -.33), (.34, -.31), (.46, -.42)])),
        (coat, shift([(.48, -.6), (.62, -.62), (.75, -.5), (.92, -.32), (.88, -.22), (.74, -.25), (.58, -.34), (.46, -.44)]), "soft"),
        (light, shift([(.6, -.56), (.7, -.48), (.84, -.33), (.78, -.32), (.62, -.44)])), (coat, shift([(.48, -.56), (.47, -.68), (.58, -.6)])),
        (WHITE, shift([(.64, -.5), (.71, -.47), (.65, -.43)])), (NIGHT, (.87, -.27 + lift, .02, .02)),
    ]
    beast = drawn(96, fitted(parts, .88, dy=.045), h=64, glow=(WHITE, (255, 250, 214), (255, 214, 70)))
    small = lambda points: [(x * .88, (y + lift) * .88 + .045) for x, y in points]
    live = [(small(way), 2, .5, 1, 2) for way in (front[0], hind[0])] + [(small([(-.46, -.14), (0, -.2), (.42, -.12)]), 1.8, .6, 2, 2.4)]
    return halo(over(charged(96, live, h=64, seed=40 + k, rim=1, glow=1.6, haze=2.4), beast), (96, 140, 255), 4, .8)


# ---------------------------------------------------------------- 141 the ankylosaur: his club, and the mill of the storm

def club():
    """The end of his tail: a lump of bone with spikes on it. It points ahead, the tail leads back to him."""
    parts = [box((3, 4, 1.5), (13, 12, 11.5), EEL_LIGHT), box((4.4, 2.8, 2.8), (11.6, 13.2, 10.4), FROST), box((2, 5.2, 3.4), (14, 10.8, 9.6), EEL),
             box((4.6, 5.4, .2), (11.4, 10.6, 1.8), EEL), box((2.6, 7.2, 1.2), (13.4, 8.8, 11.8), BRASS)]
    for x, y, z, axis in ((8, 14, 6.6, "z"), (8, 2, 6.6, "z"), (1.4, 8, 4.4, "y"), (14.6, 8, 4.4, "y"), (1.4, 8, 8.8, "y"), (14.6, 8, 8.8, "y"), (4.6, 8, -.2, "y"), (11.4, 8, -.2, "y")):
        parts.append(box((x - 1.7, y - 1.7, z - 1.7), (x + 1.7, y + 1.7, z + 1.7), FIN, (axis, 45), origin=(x, y, z)))
        parts.append(box((x - 1, y - 1, z - 1), (x + 1, y + 1, z + 1), GLOW, (axis, 45), glow=True, origin=(x, y, z)))
    for k, thick in enumerate((2.7, 2.4, 2.1, 1.8, 1.5)):
        z = 11 + k * 4
        parts += [box((8 - thick, 8 - thick, z), (8 + thick, 8 + thick, z + 4.2), FROST if k % 2 else EEL_LIGHT), box((7.4, 8 + thick - .2, z + 1.2), (8.6, 8 + thick + 1, z + 3), BRASS)]
    return parts


def pioruny_mlyn():
    """The storm he winds up around himself, from above: four arms of cloud, each with current along its front."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    arm = np.cos(4 * a - 5.2 * r)
    body = soft(arm, -.1, .55) * soft(r, .2, .34) * (1 - soft(r, .84, .97))
    rough = fbm((n, n), (5, 9), 7)
    shade = np.clip(.25 + .6 * soft(arm, 0, 1) + .5 * (rough - .5) + .2 * (r - .5), 0, 1) * (body > .3)
    cloud = paint(shade, ((0, 34, 36, 92, 0), (.12, 40, 42, 104, .9), (.45, 74, 80, 166, .95), (.75, 122, 138, 214, 1), (1, 196, 214, 250, 1)), 7)
    strokes = []
    for k in range(4):
        way = []
        for t in np.linspace(.26, .95, 9):
            angle = (5.2 * t + 1.15 + TURN * k) / 4
            way.append((math.cos(angle) * t, math.sin(angle) * t))
        strokes.append((way, 1.6, 4.6, 1, 2.6))
        strokes.append(([way[5], (way[5][0] * 1.1 + way[5][1] * .22, way[5][1] * 1.1 - way[5][0] * .22)], 2.4, .4, 2, 2))
    return over(charged(n, strokes, seed=15, glow=2.6, haze=4.4), cloud)


# ---------------------------------------------------------------- 142 the spider: an idea, a thread, a web with current in it

def pioruny_zarowka():
    """An idea, and a bad one: a light bulb with lightning for a filament."""
    glass, shine, metal, dark = (255, 238, 140), (255, 254, 232), (176, 186, 212), (92, 102, 140)
    rays = [((255, 214, 70), [(math.sin(a) * .66, -math.cos(a) * .66 - .14), (math.sin(a) * .9, -math.cos(a) * .9 - .06)], (.12, .05)) for a in (-1.75, -1.15, -.55, .55, 1.15, 1.75)]
    return halo(drawn(48, rays + [
        (glass, [(0, -.74), (.34, -.62), (.47, -.3), (.36, -.02), (.2, .2), (.18, .36), (-.18, .36), (-.2, .2), (-.36, -.02), (-.47, -.3), (-.34, -.62)], "soft"),
        (shine, [(-.3, -.34), (-.22, -.54), (-.08, -.62)], .09),
        ((255, 130, 30), [(.08, -.56), (-.2, -.16), (.0, -.18), (-.1, .16), (.22, -.26), (.03, -.24), (.2, -.56)]),
        (metal, [(-.2, .36), (.2, .36), (.2, .7), (-.2, .7)]), (dark, [(-.2, .46), (.2, .42)], .06), (dark, [(-.2, .6), (.2, .56)], .06), (dark, (0, .78, .11, .08)),
    ], glow=(shine, glass)), (255, 226, 96), 4, .8)


def pioruny_nic():
    """His thread along its way: silk with current around it and a drop of light at every knot."""
    w, h = 16, 64
    x, y = np.meshgrid(np.arange(w) + .5, np.arange(h) + .5)
    c = Current(w, h, 5)
    for turn in (0, math.pi):
        c.line([(8 + 4.6 * math.sin(TURN * k / 16 + turn), k * 4) for k in range(17)], 1, 1)
    silk = tone((np.abs(x - 8) < 1.1).astype(float), (255, 255, 255))
    knots = np.zeros((h, w))
    for k in range(5):
        knots = np.maximum(knots, np.clip(1.3 - np.hypot(x - 8, y - k * 16) / 3.6, 0, 1))
    drops = paint(knots, ((0, 126, 242, 255, 0), (.2, 126, 242, 255, .8), (.6, 224, 252, 255, 1), (1, 255, 255, 255, 1)), 4)
    return over(drops, over(silk, paint(c.heat(0, 1, 1.6, 2.6), STORM, 14)))


def pioruny_siec():
    """The web he has thought out: every thread a wire, with a spark at every crossing."""
    n = 96
    rng = random.Random(17)
    angles = [TURN * (k + rng.uniform(-.16, .16)) / 9 for k in range(9)]
    spot = lambda k, r: (math.cos(angles[k % 9]) * r, math.sin(angles[k % 9]) * r)
    c = Current(n, n, 17)
    at = lambda p: ((p[0] + 1) * n / 2, (p[1] + 1) * n / 2)
    for k in range(9):
        c.line([at((0, 0)), at(spot(k, .5)), at(spot(k, .98 if k % 2 else .9))], 3.6, 1.6)
    knots = []
    for ring, r in enumerate((.2, .38, .58, .8)):
        for k in range(9):
            a, b = spot(k, r * rng.uniform(.95, 1.05)), spot(k + 1, r * rng.uniform(.95, 1.05))
            knots.append(a)
            middle = ((a[0] + b[0]) * .455, (a[1] + b[1]) * .455)  # the threads sag towards the middle
            c.line([at(a), at(middle), at(b)], 2.2, 2.2)
    net = paint(c.heat(0, 1.3, 2.4, 4), ((0, 30, 60, 190, 0), (.14, 40, 84, 226, .5), (.34, 74, 168, 255, .9), (.6, 150, 236, 255, 1), (.8, 236, 252, 255, 1), (1, 255, 255, 255, 1)), 16)
    u, v = grid(n)
    drops = np.zeros((n, n))
    for x, y in knots + [(0, 0)]:
        drops = np.maximum(drops, np.clip(1.25 - np.hypot(u - x, v - y) / (.11 if (x, y) == (0, 0) else .042), 0, 1))
    return over(paint(drops, ((0, 255, 220, 90, 0), (.15, 255, 214, 80, .9), (.55, 255, 244, 180, 1), (1, 255, 255, 255, 1)), 4), net)


# ---------------------------------------------------------------- 143 the bat: a squeak, a stolen flash, a hundred cousins

def pioruny_pisk():
    """A squeak one can see: three rings of sound, each trembling against the next, it flies with its face ahead."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    out = np.zeros((n, n, 4))
    for k, (edge, wide, wave) in enumerate(((.38, .07, .03), (.6, .09, -.035), (.83, .12, .04))):
        ring = np.clip(1 - np.abs(r - edge - wave * np.sin(a * 8)) / wide, 0, 1)
        out = over(out, paint(ring, ((0, 90, 70, 230, 0), (.25, 104, 96, 246, .75), (.55, 132, 176, 255, 1), (.8, 226, 244, 255, 1), (1, 255, 255, 255, 1)), 6))
    return out


def bat(x, y, size, lift, turn=0.0):
    """A small bat for `drawn`, wings, ears and all, `size` from the middle to the tip of a wing."""
    c, s = math.cos(turn), math.sin(turn)
    at = lambda points: [(x + (px * c - py * s) * size, y + (px * s + py * c) * size) for px, py in points]
    wing = [(.1, -.04), (.42, -.3 - lift), (1, -.2 - lift * 1.6), (.84, .1 - lift), (.64, .0 - lift * .5), (.52, .2 - lift * .4), (.34, .08), (.18, .24)]
    flip = lambda points: [(-px, py) for px, py in points]
    ear = [(.03, -.16), (.2, -.46), (.24, -.08)]
    return at(wing), at(flip(wing)), at(ear), at(flip(ear)), at([(0, -.24), (.22, -.12), (.22, .14), (0, .3), (-.22, .14), (-.22, -.12)])


def pioruny_gacek(phase=0.0):
    """One of the hundred, grinning, its eyes looking two ways."""
    violet, dark, gold = (112, 100, 224), (62, 52, 160), (255, 200, 64)
    right, left, ear, ear2, body = bat(0, .04, .93, .24 if phase else -.16)
    small = lambda points, by=.62: [(sum(x for x, _ in points) / len(points) * (1 - by) + x * by, sum(y for _, y in points) / len(points) * (1 - by) + y * by) for x, y in points]
    return halo(drawn(48, [
        (dark, right), (dark, left), (violet, small(right, .6)), (violet, small(left, .6)), (violet, ear), (violet, ear2), (gold, small(ear)), (gold, small(ear2)), (violet, body, "soft"),
        (WHITE, (-.09, -.03, .085, .1)), (WHITE, (.1, -.02, .065, .075)), (NIGHT, (-.06, -.01, .035, .045)), (NIGHT, (.08, -.04, .03, .035)),
        (NIGHT, [(-.13, .1), (.13, .1), (.06, .2), (-.06, .2)], "soft"), (WHITE, [(-.09, .1), (-.03, .1), (-.06, .17)]), (WHITE, [(.03, .1), (.09, .1), (.06, .17)]),
    ], h=32, glow=(WHITE,)), (130, 150, 255), 3, .7)


def pioruny_chmara(phase=0.0):
    """A piece of the swarm: nine bats, large ones in front, sparks for eyes."""
    rng = random.Random(23)
    parts, eyes = [], []
    spots = ((-.62, -.6, .24), (.1, -.74, .2), (.66, -.5, .26), (-.2, -.24, .34), (.5, .06, .4), (-.7, .1, .32), (-.1, .42, .46), (.72, .62, .28), (-.64, .72, .26))
    for k, (x, y, size) in enumerate(spots):
        lift = .22 if (k + round(phase * 2)) % 2 else -.16
        shade = (54 + 8 * k, 46 + 7 * k, 150 + 9 * k)
        parts += [(shade, part) for part in bat(x, y, size, lift, rng.uniform(-.5, .5))]
        eyes += [(GOLD, (x + side * (.03 + size * .06), y - size * .03, .018, .024)) for side in (-1, 1)]
    return halo(drawn(64, parts + eyes, glow=(GOLD,), line=.35), (120, 140, 255), 3, .7)


# ---------------------------------------------------------------- 144 the robot: fist, screens, antennas, plasma

def fist():
    """His fist on a piston, knuckles ahead."""
    parts = [box((3, 4, 2), (13, 12.4, 9.4), VIOLET), box((2.6, 3.4, 8.6), (13.4, 13, 10.6), BRASS), box((6.2, 6.2, 10.6), (9.8, 9.8, 30), IRON), box((5.4, 5.4, 13), (10.6, 10.6, 15), SLATE),
             box((5.4, 5.4, 19), (10.6, 10.6, 21), SLATE), box((5.4, 5.4, 25), (10.6, 10.6, 27), SLATE), box((13, 5, 3.4), (14.8, 9, 8), PLUM, ("y", 14))]
    for k in range(4):
        y = 4.2 + k * 2.1
        parts.append(box((3.4, y, -.8), (12.6, y + 1.7, 2.6), VIOLET if k % 2 else PLUM))
        parts.append(box((4.2, y + .3, -1.4), (6, y + 1.4, 0), BRASS))
        parts.append(box((10, y + .3, -1.4), (11.8, y + 1.4, 0), BRASS))
    return parts + [box((7.2, 12.2, 3.4), (8.8, 12.9, 8), VOLT, glow=True), box((5.7, 12.2, 4.9), (10.3, 12.9, 6.5), VOLT, glow=True)]


def antenna():
    """What slides out of his shoulders: a rod with three plates and a light that waits."""
    return [box((6, 0, 6), (10, 2, 10), BRASS), box((7.3, 2, 7.3), (8.7, 13.6, 8.7), IRON), box((4.6, 5, 7.6), (11.4, 6, 8.4), SLATE), box((5.4, 8, 7.6), (10.6, 9, 8.4), SLATE), box((6.2, 11, 7.6), (9.8, 12, 8.4), SLATE),
            box((6.4, 13, 6.4), (9.6, 16.2, 9.6), VOLT, ("y", 45), True), box((6.9, 12.6, 6.9), (9.1, 16.8, 9.1), GLOW, glow=True)]


FONT = {"B": "110 101 110 101 110", "U": "101 101 101 101 111", "R": "110 101 110 101 101", "Z": "111 001 010 100 111", "A": "010 101 111 101 101",
        "!": "1 1 1 0 1", "O": "111 101 101 101 111", "K": "101 110 100 110 101", "4": "101 101 111 001 001", "0": "111 101 101 101 111", "9": "111 101 111 001 111", "%": "101 001 010 100 101"}


def screen(words, full, line):
    """One of his holograms: what he does in a word, and a bar that tells how far he is."""
    n, h = 64, 32
    glass, light = (28, 120, 176), tuple(line)
    out = drawn(n, [(glass, [(-.94, -.44), (.94, -.44), (.94, .44), (-.94, .44)])], h=h, line=None)
    out[..., 3] *= .55
    ink = np.zeros((h, n))
    for box_ in ((1, 1, 63, 2), (1, 30, 63, 31), (1, 1, 2, 31), (62, 1, 63, 31), (6, 22, 58, 23), (6, 27, 58, 28), (6, 22, 7, 28), (57, 22, 58, 28)):
        x0, y0, x1, y1 = box_
        ink[y0:y1, x0:x1] = 1
    ink[24:26, 8:8 + round(48 * full)] = 1
    wide = sum(len(FONT[c].split()[0]) * 2 + 2 for c in words) - 2
    x = (n - wide) // 2
    for c in words:
        rows = FONT[c].split()
        for j, row in enumerate(rows):
            for i, dot in enumerate(row):
                if dot == "1":
                    ink[7 + j * 2:9 + j * 2, x + i * 2:x + i * 2 + 2] = 1
        x += len(rows[0]) * 2 + 2
    return halo(over(tone(ink, light), out), (80, 220, 255), 3, .55)


def pioruny_wiazka():
    """The beam between his antennas and the enemy: a straight core with rings of current around it."""
    w, h = 16, 48
    x, y = np.meshgrid(np.arange(w) + .5, np.arange(h) + .5)
    away = np.abs(x - 8)
    heat = np.clip(1.25 - away / 3.1, 0, 1)
    rings = np.clip(1 - np.abs(((y - (away * .5)) % 12) - 6) / 1.7, 0, 1) * (away < 7)
    return over(paint(heat, ((0, 60, 190, 255, 0), (.2, 70, 200, 255, .7), (.55, 156, 244, 255, 1), (.85, 255, 255, 255, 1)), 6),
                paint(rings * .9, ((0, 120, 90, 240, 0), (.3, 124, 100, 246, .85), (.8, 172, 236, 255, 1)), 4))


def pioruny_plazma(phase=0.0):
    """The ball of plasma he loads: a glass of violet, a white heart, threads of current that feel for its edge."""
    n, k = 96, round(phase * 2)
    u, v = grid(n)
    r = np.hypot(u, v)
    ball = np.clip(1 - (r / .84) ** 6, 0, 1) * (r < .84)
    shade = paint(np.clip(.2 + .8 * np.clip(1 - r / .84, 0, 1) ** 1.4 + .16 * np.clip(-(u + v), 0, 1), 0, 1) * (ball > 0),
                  ((0, 40, 26, 120, 0), (.1, 58, 40, 168, .82), (.3, 96, 70, 226, .88), (.55, 150, 120, 255, .94), (.8, 226, 206, 255, 1), (1, 255, 255, 255, 1)), 8)
    rim = paint(np.clip(1 - np.abs(r - .82) / .055, 0, 1), ((0, 90, 220, 255, 0), (.3, 100, 226, 255, .9), (1, 230, 255, 255, 1)), 4)
    rng = random.Random(80 + k)
    strokes = []
    for j in range(9):
        a = TURN * (j + rng.uniform(-.3, .3)) / 9
        b = a + rng.uniform(-.35, .35)
        strokes.append(([(0, 0), (math.cos(a) * .44, math.sin(a) * .44), (math.cos(b) * .8, math.sin(b) * .8)], 4, 1.2, 2, 4))
    shineon = tone((np.hypot(u + .36, v + .42) < .13).astype(float) + (np.hypot(u + .2, v + .6) < .06), (255, 255, 255), .95)
    out = over(shineon, over(rim, over(charged(n, strokes, seed=90 + k, glow=2.6, haze=4), shade)))
    return halo(out, (120, 150, 255), 5, .85)


# ---------------------------------------------------------------- 145 the ronin: a cut that shows late, the way he took

def pioruny_mgnienie():
    """The cut itself: a hair of light, thickest where it went through, with the air still torn beside it."""
    w, h = 96, 24
    x, y = np.meshgrid((np.arange(w) + .5) / w * 2 - 1, (np.arange(h) + .5) / h * 2 - 1)
    thick = np.clip(1 - np.abs(x), 0, 1) ** .7
    bow = y + .16 * (1 - x ** 2) - .1
    core = np.clip(1.15 - np.abs(bow) / (.05 + .3 * thick), 0, 1) * (np.abs(x) < .985)
    torn = np.clip(1 - np.abs(bow - .5 * np.sin(x * 9) * .5 - .3) / .1, 0, 1) * (np.abs(np.sin(x * 14 + 1)) > .72) * (np.abs(x) < .8)
    ramp = ((0, 36, 60, 200, 0), (.12, 44, 78, 226, .7), (.34, 255, 214, 66, 1), (.62, 255, 246, 186, 1), (.86, 255, 255, 255, 1))
    return over(paint(core, ramp, 8), paint(torn * .7, ramp, 5))


def pioruny_powidok():
    """Where he stood a blink ago: the ronin in his run, blade back, already nothing but light. He looks to the right."""
    hair, cloth, skin, steel, strap = (150, 226, 236), (70, 74, 178), (190, 214, 240), (250, 252, 255), (255, 214, 90)
    man = drawn(48, fitted([
        (steel, [(-.1, .04), (-.62, .36), (-.98, .7)], (.1, .03)), (strap, [(-.02, -.02), (-.18, .1)], .1),                       # the blade behind him
        (cloth, [(-.12, .3), (-.42, .72), (-.7, .98)], (.3, .13)), (cloth, [(.08, .3), (.36, .62), (.3, 1.06)], (.3, .13)),        # legs in full stride
        (cloth, [(-.28, -.3), (.24, -.34), (.3, .1), (.16, .42), (-.22, .42), (-.34, .04)], "soft"), (strap, [(-.26, .2), (.24, .14)], .09),
        (cloth, [(.14, -.2), (.44, .02), (.62, -.12)], (.2, .1)), (skin, (.64, -.14, .08, .08)),
        (hair, [(-.42, -.9), (-.1, -1.14), (.34, -1.04), (.46, -.74), (.2, -.56), (-.2, -.5), (-.52, -.42), (-.4, -.62), (-.66, -.66)], "soft"),
        (skin, [(.04, -.8), (.42, -.8), (.44, -.5), (.26, -.38), (.04, -.44)], "soft"), (strap, [(-.24, -.86), (.44, -.78)], .1), (steel, (.32, -.79, .13, .1)),
    ], .84), h=64, glow=(steel,), line=.6)
    ghost = recolored(man, ((0, 20, 34, 120, .9), (.35, 62, 104, 236, .9), (.65, 146, 214, 255, .95), (.9, 240, 250, 255, 1)))
    return halo(ghost, (90, 150, 255), 4, .8)


def pioruny_siedem():
    """The way he took, drawn by the flash that could not keep up: seven cuts from corner to corner."""
    ends = [(math.sin(TURN * k / 7) * .9, -math.cos(TURN * k / 7) * .9) for k in range(7)]
    order = [k * 3 % 7 for k in range(8)]
    strokes = [([ends[a], ends[b]], 3.2, 1.3, 2, 2.6) for a, b in zip(order, order[1:])]
    for x, y in ends:
        strokes += [([(x, y), (x * 1.07 + dx, y * 1.07 + dy)], 3, .4) for dx, dy in ((.05, -.04), (-.05, .04))]
    return charged(96, strokes, seed=77, rim=1.4, glow=2.6, haze=4.4)


# ---------------------------------------------------------------- 146 the caller of clouds: any weather you like, even a hard rainbow

# More colours for things with a body, four in a row; numbers 14 and 15 shine. Boxes with `texture="f"` use them.
PAINTS = ((242, 86, 100), (255, 156, 62), (255, 222, 88), (108, 216, 128),
          (84, 172, 255), (172, 118, 248), (112, 68, 46), (250, 252, 255),
          (200, 172, 242), (94, 190, 180), (58, 48, 134), (36, 28, 84),
          (214, 226, 248), (136, 156, 204), (186, 238, 255), (255, 244, 180))
RED, ORANGE, YELLOW, GREEN, BLUE, PURPLE, WOOD, CLOUD, LILAC, TEAL, STORMY, MIDNIGHT, SILVER, PEWTER, COOL, WARM = range(16)


def dyed(frm, to, patch, turn=None, glow=False, origin=(8, 8, 8)):
    return box(frm, to, patch, turn, glow, "f", origin)


def rainbow():
    """Half a ring of glazed bricks, five colours deep: a rainbow that is as hard as it looks."""
    parts = []
    for k in range(8):
        a = -90 + 180 * (k + .5) / 8  # 0 is the top, the right side counts up
        for band, patch in enumerate((RED, YELLOW, GREEN, BLUE, PURPLE)):
            far, deep = 22.2 - band * 2.25, 2.6 + .45 * (band % 2)
            near, long = far - 2.25, far * math.tan(math.radians(11.25)) + .06
            if abs(a) < 45:
                parts.append(dyed((8 - long, 8 + near, 8 - deep), (8 + long, 8 + far, 8 + deep), patch, ("z", -a)))
            else:  # the steep ones are pieces of the sides that lean in
                side = 1 if a > 0 else -1
                x = sorted((8 + side * near, 8 + side * far))
                parts.append(dyed((x[0], 8 - long, 8 - deep), (x[1], 8 + long, 8 + deep), patch, ("z", side * 90 - a)))
    return parts


def chip():
    """A piece of the rainbow once it is broken: every colour is still in it."""
    return [dyed((2.4 + k, 3 + k * 2.1, 5), (13.6 - k, 5.1 + k * 2.1, 11), patch, ("z", 8)) for k, patch in enumerate((PURPLE, BLUE, GREEN, YELLOW, RED))]


def parasol():
    """Her umbrella, open: eight corners in two colours, a brass bead on each, a hook to hold it by."""
    parts = [dyed((7.4, 3, 7.4), (8.6, 24, 8.6), WOOD), dyed((7.3, 1.8, 7.4), (8.7, 3.2, 11.8), WOOD), dyed((7.3, 2, 10.6), (8.7, 5, 11.9), WOOD),
             box((7.4, 27.4, 7.4), (8.6, 31, 8.6), BRASS)]
    for k, (wide, low, high) in enumerate(((11.6, 20.2, 22.3), (9.5, 22, 24.2), (6.8, 24, 26), (3.6, 25.8, 27.6))):
        parts.append(dyed((8 - wide, low, 8 - wide), (8 + wide, high, 8 + wide), CLOUD if k % 2 else LILAC))
        parts.append(dyed((8 - wide, low + .25, 8 - wide), (8 + wide, high + .25, 8 + wide), BLUE if k % 2 else PURPLE, ("y", 45)))
    for x in (-3.4, 19.4):
        for z in (-3.4, 19.4):
            for turn in (None, ("y", 45)):
                parts.append(box((x - .9, 18.8, z - .9), (x + .9, 20.6, z + .9), BRASS, turn))
    return parts


def pioruny_chmurka():
    """The cloud she asked for: round, white and in a good mood, the sun has left a golden rim on it."""
    puffs = ((-.6, .16, .27), (.62, .16, .26), (-.3, -.1, .33), (.3, -.06, .32), (.02, -.24, .33), (0, .16, .36), (-.32, .2, .3), (.34, .2, .28))
    gold, shade, body = (255, 206, 92), (146, 172, 234), (226, 236, 255)
    top = [(x - .03, y - .05, r) for x, y, r in puffs]
    return halo(drawn(96, lumps(gold, [(x + .02, y - .035, r * 1.05) for x, y, r in puffs]) + lumps(shade, puffs) + lumps(body, top, .88)
                      + [(WHITE, (-.36, -.24, .17, .11)), (WHITE, (.0, -.42, .19, .1)), (WHITE, (.36, -.22, .14, .09)), (WHITE, (-.68, .04, .1, .07)),
                         (shade, [(-.5, .3), (-.2, .36), (.1, .3)], .05), (shade, [(.2, .32), (.42, .35), (.6, .28)], .05)],
                      h=64, glow=(WHITE, gold)), (190, 214, 255), 4, .6)


def pioruny_wichura():
    """A gust one can see: long strokes that curl over at their end, and rain that has no time to fall. It blows to the right."""
    line, air, light = (72, 104, 214), (190, 216, 255), (250, 253, 255)

    def curl(x, y, long, size, down=1):
        way = [(x - long, y + .03), (x - long * .55, y - .025), (x - long * .2, y + .01), (x, y)]
        for k in range(1, 9):
            a, r = -math.pi / 2 + k * .62, size * (1 - k * .085)
            way.append((x + math.cos(a) * r, y + down * (size + math.sin(a) * r)))
        return way
    strokes = [(curl(.1, -.46, .95, .15), .12), (curl(.66, -.02, 1.58, .2, -1), .17), (curl(.7, .16, 1.3, .16), .14)]
    parts = [(line, way, (wide * .5, wide + .06)) for way, wide in strokes] + [(air, way, (wide * .3, wide)) for way, wide in strokes]
    parts += [(light, [(px, py - .02) for px, py in way], (.02, wide * .5)) for way, wide in strokes]
    for k in range(11):
        x, y, long = -.95 + 1.7 * (k * .618 % 1), -.56 + 1.12 * (k + .5) / 11, .16 + .06 * (k % 3)
        parts += [(BLUE_RAIN, [(x, y), (x + long, y + long * .34)], (.02, .06))]
    return drawn(96, parts, h=64, glow=(light, air, BLUE_RAIN), line=None)


BLUE_RAIN = (98, 176, 255)


def pioruny_cyklon():
    """The whole storm from above, as one sees it in the weather forecast: arms of cloud around a quiet, golden eye."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    rough = fbm((n, n), (7, 7), 31)
    phase = 3 * a - 8.4 * np.log(r + .09)
    arm = np.cos(phase)
    torn = arm + 1.7 * (rough - .5) - 1.3 * soft(r, .7, 1) + 1.8 * (1 - soft(r, .3, .5))
    body = (torn > -.42) & (r > .2) & (r < .97)
    inside = body.copy()
    for shift, axis in ((1, 0), (-1, 0), (1, 1), (-1, 1)):
        inside &= np.roll(body, shift, axis)
    light = np.clip(.42 + .34 * np.sin(phase + .7) + .5 * (rough - .5) * 2 + .22 * (1 - r), 0, 1)
    ramp = ((0, 74, 104, 206, 1), (.3, 116, 154, 236, 1), (.55, 178, 206, 255, 1), (.8, 232, 242, 255, 1), (1, 255, 255, 255, 1))
    cloud = paint(np.where(inside, np.maximum(light, .08), 0), ramp, 7)
    cloud[..., 3] = np.where(inside, .97, 0)
    edge = tone((body & ~inside).astype(float), (36, 54, 142))
    veil = tone(np.where((r > .2) & (r < .93), .34 * (1 - soft(r, .6, .93)), 0), (86, 122, 226))
    sun = paint(np.clip(1.12 - np.abs(r - .205) / .05, 0, 1) * (r < .27), ((0, 255, 190, 60, 0), (.25, 255, 186, 54, .9), (.6, 255, 226, 120, 1), (1, 255, 252, 226, 1)), 6)
    c = Current(n, n, 46)
    for k in range(3):  # flashes run along the hollow side of each arm
        way = [((1 + math.cos(t) * q) * n / 2, (1 + math.sin(t) * q) * n / 2) for q in np.linspace(.4, .78, 6)
               for t in ((8.4 * math.log(q + .09) + math.pi + .15 + TURN * k) / 3,)]
        c.line([p for s, e in zip(way, way[1:]) for p in c.zig(s, e, 1, 2.2)[:-1]] + [way[-1]], .6, 2.4)
    return over(sun, over(paint(c.heat(0, 1.2, 2, 3), STORM, 20), over(cloud, over(edge, veil))))


def pioruny_grom():
    """The one flash that is meant: as thick as a tree, with side branches, from the cloud down to the ground."""
    c = Current(64, 128, 9)
    way = [(43, -2), (21, 35), (38, 38), (17, 75), (41, 79), (26, 104), (35, 107), (31, 126)]
    c.line(way, 8.6, 6)
    for k, (x, y), bend in ((1, (4, 60), 4), (3, (4, 104), -4), (4, (60, 108), 4), (2, (60, 66), -4), (0, (60, 26), 3)):
        c.line(c.zig(way[k], (x, y), 2, bend), 4.4, .4)
    for far in (-19, -9, 10, 21):  # where it meets the ground it runs off to the sides
        c.line([(32, 122), (32 + far * .6, 121 - abs(far) * .3), (32 + far, 126)], 3, .5)
    return paint(c.heat(0, 1.9, 4.2, 7), STORM, 20)


# ---------------------------------------------------------------- 147 the monk: iron hands, one of them as large as a house

# Where his fingers begin, how long they are and how far they are spread: from the forefinger to the little one.
FINGERS = ((1.8, 14, 17), (5.9, 16, 5), (10.1, 14.8, -6), (14.2, 11.4, -19))


def gauntlet():
    """His iron hand, open: palm down, fingers ahead, a flash of brass light in the palm. A right one, see `mirrored`."""
    parts = [box((.2, 6, 3.6), (15.8, 10.6, 18), PLUM), box((1.4, 10, 6), (14.6, 11.8, 16.6), VIOLET), box((-.3, 5.6, 2.6), (16.3, 11.3, 4.8), BRASS),
             box((1.6, 5.4, 5.6), (14.4, 6.4, 17), SLATE), box((4.4, 11.2, 7.6), (11.6, 12.6, 14.6), BRASS), box((5.6, 11.6, 8.8), (10.4, 13.2, 13.4), GLOW, glow=True)]
    for x, z, wide, long, turn in ((8.6, 8.4, 1.1, 4.2, -41), (8.3, 11.2, 3.3, 1, 9), (8.1, 13.9, 1, 4.2, -40)):  # the flash in his palm
        parts.append(box((x - wide, 4.9, z - long), (x + wide, 5.8, z + long), GLOW, ("y", turn), True, origin=(x, 5, z)))
    for x, long, turn in FINGERS:
        for a, b, wide, high in ((0, .4, 1.9, 2.2), (.43, .74, 1.7, 2), (.77, 1, 1.5, 1.75)):
            z0, z1, how = 4 - long * b, 4 - long * a, {"turn": ("y", turn), "origin": (x, 8, 4)}
            parts.append(box((x - wide, 8.2 - high, z0), (x + wide, 8.2 + high, z1), PLUM, **how))
            parts.append(box((x - wide + .35, 8 + high, z0 + .5), (x + wide - .35, 9 + high, z1 - .2), IRON, **how))
            parts.append(box((x - wide + .5, 7.5 - high, z0 + .5), (x + wide - .5, 8.4 - high, z1 - .4), IRON, **how))
    for z0, z1, wide in ((8, 15.4, 2.3), (2.4, 7.8, 2)):  # the thumb
        how = {"turn": ("y", 58), "origin": (1, 8, 14.6)}
        parts += [box((1 - wide, 6, z0), (1 + wide, 10.2, z1), PLUM, **how), box((1.4 - wide, 9.8, z0 + .5), (.6 + wide, 11, z1 - .4), IRON, **how)]
    parts += [box((-.8, 4.4, 17.4), (16.8, 12.8, 20.4), BRASS), box((.8, 5.2, 20), (15.2, 12, 27), PLUM), box((3, 11.6, 20.6), (13, 13.2, 26.6), IRON),
              box((-.4, 4.6, 26.6), (16.4, 12.6, 29.4), BRASS), box((2, 6.4, 29), (14, 10.8, 30), VOLT, glow=True)]
    return parts


def spectre():
    """What the eye still sees of his hand when it has long struck again: the same shape without its iron."""
    parts = [box((.2, 6, 3.4), (15.8, 10.6, 18), VIOLET, glow=True), box((1.6, 6.6, 18.2), (14.4, 10, 25), PLUM, glow=True)]
    for x, long, turn in FINGERS:
        for a, b, patch in ((.04, .7, VIOLET), (.72, 1, GLOW)):
            parts.append(box((x - 1.6, 6.4, 3.2 - long * b), (x + 1.6, 10, 3.2 - long * a), patch, ("y", turn), True, origin=(x, 8, 4)))
    return parts + [box((-1.1, 6.4, 3), (3.1, 10, 15), VIOLET, ("y", 58), True, origin=(1, 8, 14.6))]


def palm(n):
    """The outline of `gauntlet` from above, as a mask; 44 parts of the model fill the picture."""
    at = lambda x, z: ((x - 8) / 22, (z - 9.4) / 22)

    def bar(x, z0, z1, wide, turn, ox, oz):
        a = math.radians(turn)
        turned = lambda px, pz: at(ox + (px - ox) * math.cos(a) + (pz - oz) * math.sin(a), oz - (px - ox) * math.sin(a) + (pz - oz) * math.cos(a))
        return [turned(x - wide, z0), turned(x + wide, z0), turned(x + wide, z1), turned(x - wide, z1)]
    parts = [(WHITE, [at(0, 3), at(16, 3), at(16.2, 20), at(-.2, 20)]), (WHITE, [at(1, 19), at(15, 19), at(15, 29.4), at(1, 29.4)])]
    parts += [(WHITE, bar(x, 4 - long, 5, 1.5, turn, x, 4)) for x, long, turn in FINGERS]
    return drawn(n, parts + [(WHITE, bar(1, 2.4, 15.4, 2, 58, 1, 14.6))], line=None)[..., 3] > .5


def pioruny_cien_dloni():
    """The shadow of the hand that comes out of the clouds: those who see it have a second left."""
    return tone(np.round(np.clip(blur(palm(64).astype(float), 2) * 1.5, 0, 1) * 4) / 4, (14, 12, 40), .82)


def pioruny_odcisk():
    """What it leaves in the ground: its whole shape pressed in, current along the edge, cracks all around."""
    n = 96
    hand = palm(n)

    def grown(mask, by=1):
        for _ in range(abs(by)):
            near = [np.roll(mask, shift, axis) for shift, axis in ((1, 0), (-1, 0), (1, 1), (-1, 1))]
            mask = mask | np.logical_or.reduce(near) if by > 0 else mask & np.logical_and.reduce(near)
        return mask
    edge = hand & ~grown(hand, -1)
    rim = np.select([edge, grown(edge), grown(edge, 2), grown(edge, 4)], [1, .5, .22, .11], 0)
    outside, inside = Current(n, n, 17), Current(n, n, 5)
    for x, y in ((-.86, -.5), (.9, -.3), (-.8, .62), (.84, .5), (-.24, -.98), (.62, -.86), (.1, .97)):
        outside.bolt(((x * .5 + 1) * n / 2, (y * .55 + 1) * n / 2), ((x + 1) * n / 2, (y + 1) * n / 2), 3, 3, 4, 1, .4, .5)
    inside.line([(52.6, 41), (41.6, 52), (51.6, 50.4), (42, 62.5)], 2.6, 1.2)
    broken = tone(np.clip(cracks(n, 21, 1.1, .98) * 1.4, 0, 1), (20, 18, 34), .85)
    dent = tone(hand.astype(float), (24, 20, 54), .92)
    lights = paint(np.maximum(rim, inside.heat(0, 1.4, 2.4, 3.6)), STORM, 20)
    return over(lights, over(dent, over(paint(outside.heat(0, 1.2, 2, 3), STORM, 20), broken)))


# ---------------------------------------------------------------- 148 the huntress: bolts with wind around them, whirlwinds that grow out of them

def quarrel():
    """The bolt of her crossbow: a gilded head with four edges, lilac feathers. It points ahead."""
    parts = [dyed((7, 7, -2), (9, 9, 20), WOOD), box((6.5, 6.5, 1), (9.5, 9.5, 2.8), BRASS), box((6.5, 6.5, 13.4), (9.5, 9.5, 14.8), BRASS),
             box((6.9, 6.9, -9.4), (9.1, 9.1, -5), GLOW, glow=True)]
    for turned in (lambda a, b, z: ((a, 7.1, z[0]), (b, 8.9, z[1])), lambda a, b, z: ((7.1, a, z[0]), (8.9, b, z[1]))):
        parts += [box(*turned(4.4, 11.6, (-1.6, .4)), BRASS), box(*turned(5.2, 10.8, (-3.6, -1.4)), FIN), box(*turned(6, 10, (-5.4, -3.2)), FIN)]
    for a, b, patch in ((2.6, 13.4, LILAC), (3.4, 12.6, CLOUD)):
        long = (15.8, 21.4) if patch == LILAC else (14.8, 16.2)
        parts += [dyed((a, 7.5, long[0]), (b, 8.5, long[1]), patch), dyed((7.5, a, long[0]), (8.5, b, long[1]), patch)]
    return parts


def pioruny_owijka():
    """The wind around her bolt: a corkscrew that opens up to the back, thin where it passes behind the shaft."""
    dark, mid, light = (92, 70, 196), (196, 172, 255), (255, 255, 255)
    way = []
    for k in range(121):
        t = k / 120
        a = TURN * 4.2 * t ** .8
        way.append(((.14 + .72 * t) * math.sin(a), -1.88 + 3.7 * t - .1 * math.cos(a), math.cos(a), t))
    parts = []
    for front in (False, True):  # first what is behind the shaft
        runs, run = [], []
        for x, y, near, t in way:
            if (near > -.15) == front:
                run.append((x, y, t))
            elif run:
                runs.append(run)
                run = []
        for run in [*runs, run]:
            if len(run) < 3:
                continue
            line = [(x, y) for x, y, _ in run][::2]
            thick = (.12 + .14 * run[0][2], .12 + .14 * run[-1][2])
            for colour, by in (((dark, 1.9), (mid, 1.3), (light, .7)) if front else ((dark, 1.1), (mid, .6))):
                parts.append((colour, line, tuple(v * by for v in thick)))
    return halo(drawn(32, parts, h=64, glow=(dark, mid, light), line=None), (150, 120, 255), 2, .5)


def funnel(w, h, phase, seed, foot, top, sway, collars=5, bend=.62):
    """A whirlwind: a wall of wind that turns around a bent stem, open at the top, rings of air around it, dust at its foot."""
    x, y = np.meshgrid((np.arange(w) + .5) / w * 2 - 1, (np.arange(h) + .5) / h)
    t, brim, lip = 1 - y / .97, .9, .055  # height, that of the opening and half its depth
    middle = lambda t: sway * np.sin(TURN * (bend * t + .08)) * (.45 + .55 * t)
    half = lambda t: (foot + (top - foot) * np.clip(t / brim, 0, 1) ** 1.5) * (1 + .06 * np.sin(TURN * (3.3 * t - phase)))
    s = (x - middle(t)) / half(t)
    bow = np.sqrt(np.clip(1 - s * s, 0, 1))
    # Three times the same wind around the stem: after a third of a turn the pictures begin again.
    wind = fbm((96, 96), (13, 3), seed)
    turn = np.arcsin(np.clip(s, -1, 1)) / TURN * 3 + phase + 2.1 * t
    streak = wind[np.clip((np.clip(t, 0, 1) * 95).astype(int), 0, 95), (turn * 96).astype(int) % 96]
    inside = (np.abs(s) < 1) & (t > .015) & (t < brim - lip * bow)
    light = np.clip(.5 + 1.6 * (streak - .5) + .32 * bow - .24 * s - .12, .02, 1)
    ramp = ((0, 78, 58, 172, 1), (.25, 122, 96, 216, 1), (.5, 172, 150, 246, 1), (.72, 218, 206, 255, 1), (1, 255, 255, 255, 1))
    body = paint(np.where(inside, light, 0), ramp, 7)
    body[..., 3] = np.where(inside, .95, 0)
    rim = tone((inside & (np.abs(s) > 1 - 2.2 / w / half(t))).astype(float), (46, 32, 110))
    # One looks into it from the edge: dark, with a bright brim that is thicker in front.
    around_ = np.arctan2((t - brim) / lip, (x - middle(brim)) / half(brim))
    q = np.hypot((x - middle(brim)) / half(brim), (t - brim) / lip) * (1.02 + .11 * np.sin(3 * around_ + TURN * phase) + .07 * np.sin(5 * around_ - 1))
    mouth = over(tone((q < 1.12) & (q > .84 - .16 * (t < brim)), (240, 234, 255)), over(tone((q < .5), (40, 26, 98)), tone(q < 1, (78, 56, 168))))
    # Rings of air that have come loose, open where they pass behind the stem.
    air = np.zeros((h, w))
    for k in range(collars):
        at = .1 + .72 * k / (collars - 1)
        wide = half(at) * 1.25 + .06
        u = (x - middle(at)) / wide
        low = at - .5 * wide * w / h * .3 * np.sqrt(np.clip(1 - u * u, 0, 1))
        gap = np.abs(((u * .5 + .5) - (phase + k * .37) % 1 + .5) % 1 - .5) > .13
        air = np.maximum(air, np.clip(1.6 - np.abs(t - low) * h / 1.25, 0, 1) * (np.abs(u) < 1) * gap)
    rings = over(tone((air > .55).astype(float), (255, 255, 255)), tone((air > .05).astype(float), (112, 84, 206), .9))
    rng, foot_ = random.Random(seed + round(phase * 6)), float(middle(.03))
    dust = drawn(w, [(shade, (foot_ + side * rng.uniform(.1, .34), h / w - .09 - lift + rng.uniform(-.02, .02), size, size * .66))
                     for shade, lift, size in (((150, 136, 208), .02, .12), ((202, 192, 240), .06, .1), ((238, 234, 255), .08, .06)) for side in (-1, 1, -.4)], h=h, line=.5)
    return halo(over(dust, over(rings, over(mouth, over(rim, body)))), (170, 150, 255), 3, .5)


def pioruny_traba(phase=0.0):
    """The whirlwind that grows out of one of her bolts."""
    return funnel(64, 96, phase, 4, .1, .7, .3, 5, .74)


def pioruny_wielka_traba(phase=0.0):
    """Three of them in one: as high as a house, with current in it."""
    w, h, k = 96, 128, round(phase * 2)
    c = Current(w, h, 70 + k)
    for a, b in (((18, 20), (58, 44)), ((70, 44), (40, 68)), ((36, 74), (57, 96))):
        shift = 5 * k
        c.line(c.zig((a[0] + shift, a[1]), (b[0] - shift, b[1]), 2, 4), 2.2, .6)
    return over(paint(c.heat(0, 1.4, 2.6, 4), STORM, 20), funnel(w, h, phase, 11, .085, .78, .25, 6, .9))


# ---------------------------------------------------------------- 149 the master of the typhoon: a hammer, a wall of wind and the quiet in its middle

def hammer():
    """His hammer: a violet block with gilded ends and a gem, standing on its head, the handle up. The middle of the
    model is where the handle begins, the head reaches 14.4 parts below it."""
    parts = [box((-1, -5, 1.6), (17, 7, 14.4), VIOLET), box((2.6, -5.8, .8), (13.4, 7.8, 15.2), PLUM), box((4.2, -2.8, -.2), (11.8, 4.8, 16.2), BRASS),
             box((5.4, -1.6, -1), (10.6, 3.6, 17), GLOW, glow=True), box((4.6, 7.4, 4.6), (11.4, 9.6, 11.4), BRASS)]
    for side in (-1, 1):  # a cap at each end, with light in the joint
        def across(a, b, y0, y1, z0, z1, patch, **more):
            x = sorted((8 + side * a, 8 + side * b))
            return box((x[0], y0, z0), (x[1], y1, z1), patch, **more)
        parts += [across(8.4, 13, -6.4, 8.4, .2, 15.8, BRASS), across(12.6, 14, -5, 7, 1.6, 14.4, VIOLET), across(13.4, 14.8, -2.6, 4.6, 4.4, 11.6, IRON),
                  across(7.4, 8.6, -5.7, 7.7, .9, 15.1, VOLT, glow=True), across(9.6, 11.6, -7, 9, 4.6, 11.4, BRONZE), across(9.6, 11.6, -2.4, 4.4, -.6, 16.6, BRONZE)]
    parts += [dyed((6.5, 9, 6.5), (9.5, 29, 9.5), WOOD), box((6, 16.4, 6), (10, 17.8, 10), BRASS), box((5.6, 28.6, 5.6), (10.4, 31.8, 10.4), BRASS)]
    return parts + [dyed((6.2, 19 + k * 2.6, 6.2), (9.8, 20.4 + k * 2.6, 9.8), MIDNIGHT) for k in range(4)]


STORMWIND = ((0, 40, 32, 104, 1), (.24, 66, 54, 160, 1), (.48, 112, 100, 220, 1), (.7, 170, 170, 250, 1), (.88, 224, 232, 255, 1), (1, 255, 255, 255, 1))


def pioruny_tajfun():
    """The typhoon from above: thin arms of dark wind with light on their front, open in the middle."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    rough = fbm((n, n), (6, 6), 52)
    out = np.zeros((n, n, 4))
    for arms, wind, start, thick, bright in ((5, 11, .4, .5, .06), (3, 13, 1.9, .1, .75)):
        phase = arms * a - wind * np.log(r + .16) + start + 1.6 * (rough - .5)
        band = np.cos(phase) - (1 - thick) + .5 * soft(r, .3, .5) - 1.6 * soft(r, .76, .98)
        light = np.clip(bright + .5 * band + .42 * np.clip(np.sin(phase), 0, 1) + .5 * (rough - .4), .04, 1)
        layer = paint(np.where((band > 0) & (r > .24) & (r < .97), light, 0), STORMWIND, 7)
        layer[..., 3] = np.where((band > 0) & (r > .24) & (r < .97), .95, 0)
        out = over(layer, out)
    veil = tone(np.where((r > .24) & (r < .95), .42 * (1 - soft(r, .55, .95)), 0), (38, 30, 100))
    return over(out, veil)


def pioruny_sciana(phase=0.0):
    """A piece of the wall around the eye. Pieces side by side make one curtain, and the wind in it runs to the left. Its
    dark parts are thin air: whoever looks through it from the other side still sees the enemies."""
    w, h = 64, 96
    x, y = np.meshgrid(np.arange(w), np.arange(h))
    x = (x + phase * w) % w
    column = lambda table, row: table[np.clip(row, 0, h - 1).astype(int), x.astype(int) % w]
    streak, cloud = fbm((h, w), (24, 2), 8), fbm((h, w), (7, 3), 19)
    bent = y + 3 * np.sin(x / w * TURN) + 1.5 * np.sin(x / w * 2 * TURN + 1)
    body = .62 * column(streak, bent) + .38 * column(cloud, bent)
    torn = 9 + 7 * np.sin(x / w * TURN + 1) + 4 * np.sin(x / w * 3 * TURN)
    inside = y > torn
    light = np.clip(.5 + 2.4 * (body - .52) - .16 * (y / h - .4), .03, 1)
    out = paint(np.where(inside, light, 0), STORMWIND, 7)
    out[..., 3] = np.where(inside, np.select([light > .72, light > .5, light > .3], [.8, .52, .36], .26) * soft(y - torn, 0, 10), 0)
    lines = np.zeros((h, w))
    for at, high, start, long in ((20, 3, .1, .6), (34, 2.4, .5, .5), (47, 3, .85, .62), (60, 2, .3, .5), (72, 2.6, .66, .58), (84, 1.6, .02, .5)):
        u = (x / w - start) % 1
        lines = np.maximum(lines, np.clip(1.7 - np.abs(y - at - high * np.sin(u * TURN)) / (.6 + 1.1 * np.sin(np.clip(u / long, 0, 1) * math.pi)), 0, 1) * (u < long))
    return over(tone((lines > .5).astype(float), (255, 255, 255)), over(tone((lines > .05).astype(float), (150, 150, 246), .9), out))


def pioruny_oko():
    """The eye itself: still blue light like water without wind, a thin golden edge."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u, v)
    calm = paint(np.clip(1.02 - r / .92, 0, 1) * (r < .9), ((0, 40, 104, 206, .5), (.2, 58, 136, 232, .62), (.45, 92, 176, 250, .74), (.7, 150, 214, 255, .84), (.9, 214, 242, 255, .92), (1, 244, 252, 255, .95)), 6)
    calm[..., 3] *= r < .9
    still = sum(np.clip(1.2 - np.abs(r - at) / .013, 0, 1) * by for at, by in ((.34, .8), (.56, .6), (.76, .45)))
    edge = paint(np.clip(1.15 - np.abs(r - .88) / .05, 0, 1), ((0, 255, 206, 92, 0), (.3, 255, 206, 92, .9), (.7, 255, 244, 196, 1), (1, 255, 255, 255, 1)), 5)
    return over(edge, over(tone(still, (255, 255, 255), .9), calm))


# ---------------------------------------------------------------- what the pictures are drawn on

PICTURES = {
    "pioruny_szpony": (pioruny_szpony, 1, 0),
    "pioruny_grzywa": (pioruny_grzywa, 1, 0),
    "pioruny_ryk": (pioruny_ryk, 1, 0),
    "pioruny_lew": (pioruny_lew, 1, 0),
    "pioruny_zuchwa": (pioruny_zuchwa, 1, 0),
    "pioruny_swietlik": (pioruny_swietlik, 1, 0),
    "pioruny_spiecie": (pioruny_spiecie, 1, 0),
    "pioruny_obwod": (pioruny_obwod, 1, 0),
    "pioruny_olsnienie": (pioruny_olsnienie, 1, 0),
    "pioruny_barwy": (lambda: swatches(BODY, glow=(GLOW, VOLT)), 1, 0),
    "pioruny_porazenie": (pioruny_porazenie, 2, 1),
    "pioruny_wyladowanie": (pioruny_wyladowanie, 2, 2),
    "pioruny_piorunek": (pioruny_piorunek, 1, 0),
    "pioruny_foch": (pioruny_foch, 1, 0),
    "pioruny_ulga": (pioruny_ulga, 1, 0),
    "pioruny_lzy": (pioruny_lzy, 1, 0),
    "pioruny_bazgrol": (pioruny_bazgrol, 1, 0),
    "pioruny_ulewa": (pioruny_ulewa, 3, 1),
    "pioruny_ptak": (pioruny_ptak, 2, 3),
    "pioruny_podkowa": (pioruny_podkowa, 1, 0),
    "pioruny_kon": (pioruny_kon, 3, 2),
    "pioruny_mlyn": (pioruny_mlyn, 1, 0),
    "pioruny_zarowka": (pioruny_zarowka, 1, 0),
    "pioruny_nic": (pioruny_nic, 1, 0),
    "pioruny_siec": (pioruny_siec, 1, 0),
    "pioruny_pisk": (pioruny_pisk, 1, 0),
    "pioruny_gacek": (pioruny_gacek, 2, 2),
    "pioruny_dolne_zeby": (lambda: wspolne_szczeki()[::-1], 1, 0),  # a picture that is turned over loses its light
    "pioruny_chmara": (pioruny_chmara, 2, 2),
    "pioruny_ekran_burza": (lambda: screen("BURZA", .12, (150, 240, 255)), 1, 0),
    "pioruny_ekran_moc": (lambda: screen("40%", .42, (255, 226, 96)), 1, 0),
    "pioruny_ekran_prawie": (lambda: screen("99%", .92, (255, 160, 70)), 1, 0),
    "pioruny_ekran_gotowe": (lambda: screen("OK!", 1, (150, 255, 170)), 1, 0),
    "pioruny_wiazka": (pioruny_wiazka, 1, 0),
    "pioruny_plazma": (pioruny_plazma, 2, 2),
    "pioruny_mgnienie": (pioruny_mgnienie, 1, 0),
    "pioruny_powidok": (pioruny_powidok, 1, 0),
    "pioruny_siedem": (pioruny_siedem, 1, 0),
    "pioruny_farby": (lambda: swatches(PAINTS, seed=5, glow=(COOL, WARM)), 1, 0),
    "pioruny_chmurka": (pioruny_chmurka, 1, 0),
    "pioruny_wichura": (pioruny_wichura, 1, 0),
    "pioruny_cyklon": (pioruny_cyklon, 1, 0),
    "pioruny_grom": (pioruny_grom, 1, 0),
    "pioruny_mary": (lambda: swatches([{PLUM: (132, 98, 255, .6), GLOW: (255, 244, 190, .9)}.get(k, (196, 156, 255, .72)) for k in range(16)], glow=range(16)), 1, 0),
    "pioruny_cien_dloni": (pioruny_cien_dloni, 1, 0),
    "pioruny_odcisk": (pioruny_odcisk, 1, 0),
    "pioruny_owijka": (pioruny_owijka, 1, 0),
    "pioruny_traba": (pioruny_traba, 3, 1),
    "pioruny_wielka_traba": (pioruny_wielka_traba, 2, 2),
    "pioruny_tajfun": (pioruny_tajfun, 1, 0),
    "pioruny_sciana": (pioruny_sciana, 3, 1),
    "pioruny_oko": (pioruny_oko, 1, 0),
}


def upright(texture, wide, high, foot=8.0):
    """A picture `wide` x `high` blocks that stands on the ground."""
    return standing(texture, 8 - 8 * wide, 8 + 8 * wide, foot, foot + 16 * high, (0, 0, 16, 16), (16, 16, 0, 0))


def overhead(texture):
    """A flat picture high above everyone: in full light from below too. The same trick as `gliding`, so it has to be
    pressed flat by the effect: `scale: [3, 0.06, 3]`."""
    lean, over_ = math.radians(LEAN), math.radians(OVER)
    sheets = []
    for angle in (-LEAN, LEAN):
        pull = math.cos(over_) * math.cos(lean) - math.sin(over_) * PULL * math.sin(math.copysign(lean, angle))
        half = 8 / abs(pull)
        sheets.append(lying(texture, 8 - half, 8 + half, 0, 16, 8, (0, 0, 16, 16) if pull > 0 else (16, 0, 0, 16), ("z", angle)))
    return sheets


def falling(texture, wide):
    """A long picture along the way of something that comes down steeply, `wide` in blocks. Returns the sheets and the transform.

    Sheets along a steep way get hardly any light. These two, one for each side, lean back far enough to count as facing the tail, and the tail
    points up by then (compare `standing` in the kit); the transform presses them flat. Two layers, one of them with `rot: [0, 0, 90]`, make a cross.
    """
    return [{"from": [8 - 8 * wide, 0, 8], "to": [8 + 8 * wide, 16, 8], "shade": False, "light_emission": 15, "faces": {"south": face(texture, uv)},
             "rotation": {"axis": "x", "angle": lean, "origin": [8, 8, 8]}} for lean, uv in ((-LEAN, (0, 0, 16, 16)), (LEAN, (0, 16, 16, 0)))], {
                 "fixed": {"scale": [1, .001, round(1 / math.sin(math.radians(LEAN)), 4)]}}


def level(texture, wide):
    """A long picture along the way of something that flies past above everyone, `wide` in blocks. Returns the sheets and the transform.

    Seen from below, sheets like `crossed` show their dark side. This one stands upright along the way, in full light from the left and from the
    right, like `alongside` in the kit, whose pictures run across.
    """
    return [lying(texture, 8 - 8 * wide, 8 + 8 * wide, 0, 16, 8, uv, ("z", lean)) for lean, uv in ((LEAN, (0, 0, 16, 16)), (-LEAN, (16, 0, 0, 16)))], {
        "fixed": {"scale": [.001, round(1 / math.sin(math.radians(LEAN)), 4), 1]}}


def models():
    made = {}
    # Pictures that turn to the viewer (face: true).
    for name in ("pioruny_szpony", "pioruny_grzywa", "pioruny_swietlik", "pioruny_spiecie", "pioruny_obwod", "pioruny_olsnienie", "pioruny_porazenie",
                 "pioruny_lzy", "pioruny_bazgrol", "pioruny_zarowka", "pioruny_pisk", "pioruny_chmara", "pioruny_plazma"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    for name, high in (("pioruny_piorunek", 1.5), ("pioruny_foch", .667), ("pioruny_ulga", .667), ("pioruny_ptak", .75), ("pioruny_kon", .667),
                       ("pioruny_gacek", .667), ("pioruny_mgnienie", .25), ("pioruny_powidok", 1.333), *(("pioruny_ekran_" + word, .5) for word in ("burza", "moc", "prawie", "gotowe")),
                       ("pioruny_chmurka", .667), ("pioruny_wichura", .667), ("pioruny_dolne_zeby", .5)):  # one block wide
        made[name] = ({"t": name}, strip("t", 1, high), UPRIGHT)
    # Things with a body.
    for name, parts in (("pioruny_zwoj", coil()), ("pioruny_grad", hail()), ("pioruny_bryla", boulder()), ("pioruny_pioro", rod()), ("pioruny_maczuga", club()),
                        ("pioruny_piesc", fist()), ("pioruny_antena", antenna()),
                        ("pioruny_prawica", gauntlet()), ("pioruny_lewica", mirrored(gauntlet()))):
        made[name] = ({"s": "pioruny_barwy"}, parts)
    for name, parts in (("pioruny_tecza", rainbow()), ("pioruny_kawalek", chip()), ("pioruny_parasol", parasol()), ("pioruny_belt", quarrel()),
                        ("pioruny_mlot", hammer())):
        made[name] = ({"s": "pioruny_barwy", "f": "pioruny_farby"}, parts)
    for name, parts in (("pioruny_mara", spectre()), ("pioruny_mara_l", mirrored(spectre()))):
        made[name] = ({"s": "pioruny_mary"}, parts)
    # Pictures that lie on the ground, some of them stand up as well.
    for name in ("pioruny_mlyn", "pioruny_podkowa", "pioruny_siec", "pioruny_siedem", "pioruny_cien_dloni", "pioruny_odcisk",
                 "pioruny_tajfun", "pioruny_oko"):
        made[name] = ({"t": name}, flat("t"))
    for name in ("pioruny_podkowa", "pioruny_siec"):
        made[name + "_p"] = ({"t": name}, shining("t"), UPRIGHT)
    for name, wide in (("pioruny_nic", .25), ("pioruny_wiazka", .34), ("pioruny_owijka", .5)):  # along the way
        made[name] = ({"t": name}, crossed("t", wide))
    made["pioruny_spad"] = ({"t": "piorun_lacze"}, *falling("t", .5))
    made["pioruny_poziom"] = ({"t": "piorun_lacze"}, *level("t", .5))
    made["pioruny_promien"] = ({"t": "pioruny_wiazka"}, *falling("t", .34))
    # Head and jaw of the lion belong together: one scale fits both.
    made["pioruny_lew"] = ({"t": "pioruny_lew"}, strip("t", 1, .875), UPRIGHT)
    made["pioruny_zuchwa"] = ({"t": "pioruny_zuchwa"}, strip("t", .5, .375), UPRIGHT)
    made["pioruny_ryk"] = ({"t": "pioruny_ryk"}, upright("t", 1, .5), UPRIGHT)
    made["pioruny_grom"] = ({"t": "pioruny_grom"}, upright("t", .5, 1), UPRIGHT)
    made["pioruny_traba"] = ({"t": "pioruny_traba"}, upright("t", 1, 1.5), UPRIGHT)
    made["pioruny_sciana"] = ({"t": "pioruny_sciana"}, upright("t", 1, 1.5), UPRIGHT)
    made["pioruny_wielka_traba"] = ({"t": "pioruny_wielka_traba"}, upright("t", 1, 1.333), UPRIGHT)
    made["pioruny_cyklon"] = ({"t": "pioruny_cyklon"}, overhead("t"), GLIDING)
    for name in ("pioruny_wyladowanie", "pioruny_ulewa"):  # they stand on the ground
        made[name] = ({"t": name}, shining("t", 8), UPRIGHT)
    return made
