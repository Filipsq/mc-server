"""Shapes of the first fifteen companions. See `legendy_companion_attacks.py`."""

import math
import random

import numpy as np

from legendy_attack_kit import (HIGHEST, LOWEST, TURN, UPRIGHT, alongside, bands, blur, bolt, box, cracks, crossed, drawn, face, fbm, flame, flat, grid, halo, mirrored, noise,
                                over, paint, pen, plane, recolored, sheet_of, shining, soft, spline, standing, star, swatches, tilted, tone)

# From the faint outer edge to the hot core.
RUNE = ((0, 28, 92, 6, 0), (.14, 44, 128, 12, .55), (.36, 92, 184, 26, .92), (.6, 150, 226, 58, 1), (.82, 208, 252, 140, 1), (1, 246, 255, 226, 1))
SAPPHIRE = ((0, 10, 30, 120, 0), (.12, 14, 44, 150, .55), (.32, 22, 88, 214, .92), (.54, 40, 160, 248, 1), (.74, 120, 218, 255, 1), (.9, 214, 246, 255, 1), (1, 255, 255, 255, 1))
IMPERIAL = ((0, 110, 8, 10, 0), (.12, 142, 14, 14, .55), (.3, 206, 34, 18, .92), (.5, 248, 98, 20, 1), (.7, 255, 178, 40, 1), (.87, 255, 230, 112, 1), (1, 255, 252, 220, 1))
GOLD = ((0, 120, 66, 6, 0), (.14, 150, 86, 10, .6), (.38, 214, 140, 26, .95), (.64, 252, 200, 64, 1), (.86, 255, 238, 150, 1), (1, 255, 253, 230, 1))
STARS = ((0, 92, 20, 110, 0), (.12, 122, 34, 150, .45), (.32, 214, 76, 176, .88), (.54, 255, 142, 196, 1), (.74, 255, 214, 150, 1), (.9, 255, 244, 196, 1), (1, 255, 255, 255, 1))


# ---------------------------------------------------------------- 0 the stone guardian: his hands come out of the ground

def klasyka_pekniecia():
    """Broken ground with the light of his runes in it."""
    n = 96
    dark = tone(np.round(np.clip(cracks(n, width=2.6, cells=(4, 7, 9, 11)), 0, 1) * 4) / 4, (22, 24, 26), .92)
    line = cracks(n, width=1.15, cells=(4, 7, 9, 11))
    return over(paint(np.maximum(line * .95, blur(cracks(n, width=1.7, cells=(4, 7, 9, 11)), 2) * .5), RUNE, 10), dark)


def klasyka_runa():
    """The cross on his chest, in a ring."""
    n = 64

    def draw(d, at, unit):
        d.ellipse([*at(-.93, -.93), *at(.93, .93)], outline=255, width=int(.07 * unit))
        d.rectangle([*at(-.16, -.58), *at(.16, .58)], fill=255)
        d.rectangle([*at(-.58, -.16), *at(.58, .16)], fill=255)
        for k in range(4):
            a = TURN * (k + .5) / 4
            x, y = math.cos(a) * .52, math.sin(a) * .52
            d.rectangle([*at(x - .1, y - .1), *at(x + .1, y + .1)], outline=210, width=int(.055 * unit))
    line = pen(n, draw)
    return paint(np.maximum(line * .86, blur(line, 2.4) * .55), RUNE)


GREYS = ((104, 102, 112), (134, 132, 142), (80, 78, 88), (58, 56, 66), (146, 224, 56), (212, 255, 150), (92, 118, 60), (118, 116, 126))


def hand():
    """A right hand of stone that reaches out of the ground, its palm ahead."""
    def finger(x, lean, tall, wide=2.5):
        # Two joints that bend ahead, over what the hand grips.
        return [box((x, 20.5, 6.4), (x + wide, 20.5 + tall, 9.2), 1, ("x", -9), origin=(8, 20.5, 8)),
                box((x + .1, 20.3 + tall, 5.2), (x + wide - .1, 22.8 + tall, 8.2), 7, ("x", -22.5), origin=(8, 20.5 + tall, 8)),
                box((x + .5, 20.6 + tall * .4, 9.1), (x + wide - .5, 21.4 + tall * .4, 9.6), 4, ("x", -9), glow=True, origin=(8, 20.5, 8))]
    parts = [box((3.4, 8, 5.4), (12.4, 13, 10.6), 2), box((2.8, 8, 4.8), (13, 9.6, 11.2), 3), box((2.4, 13, 5.6), (13.6, 20.6, 10.2), 0),
             box((3, 12.4, 5.2), (13, 13.6, 10.8), 3), box((6.9, 14.2, 5.2), (9.1, 19.4, 5.7), 4, glow=True), box((5.4, 15.7, 5.2), (10.6, 17.9, 5.7), 4, glow=True),
             box((3.4, 10.4, 10.5), (12.4, 11.2, 10.9), 4, glow=True), box((13.2, 13.6, 5.6), (15.6, 18.2, 9.4), 1, ("z", -20), origin=(13.4, 14, 8)),
             box((14.6, 17.6, 5.2), (16.8, 21, 8.4), 7, ("z", -10), origin=(15, 18, 8)), box((2.2, 18.6, 9.4), (6, 20.9, 10.6), 6)]
    for x, tall in ((2.5, 4.2), (5.35, 5.6), (8.2, 5.4), (11.05, 4.4)):
        parts += finger(x, 0, tall)
    return parts


def fist():
    """A fist of stone that comes down with its knuckles first."""
    parts = [box((1.6, 1, 2.6), (14.4, 11, 13.4), 0), box((4, 11, 4.6), (12, 24, 11.4), 2), box((3.2, 21, 3.8), (12.8, 25, 12.2), 3), box((3.4, 11, 4), (12.6, 12.6, 12), 3),
             box((13.2, 2.6, 4), (16.4, 7.4, 11), 1, ("x", 22.5)), box((3.6, 16, 4.2), (12.4, 17.2, 11.8), 4, glow=True), box((6.9, 1.2, 2), (9.1, 8.4, 2.7), 4, glow=True),
             box((5, 3.6, 2), (11, 5.8, 2.7), 4, glow=True), box((2, 9.4, 9), (7, 11.6, 13.8), 6)]
    for x in (1.4, 4.8, 8.2, 11.6):
        parts += [box((x, -1.6, 2.2), (x + 3, 1.6, 8.6), 1), box((x + .3, -1.9, 8.2), (x + 2.7, 1.4, 13.2), 7), box((x + .9, -2.1, 3.4), (x + 2.1, -1.5, 4.8), 5, glow=True)]
    return parts


# ---------------------------------------------------------------- 10 the sapphire phoenix

def klasyka_ptak(phase=0.0):
    """The phoenix of blue fire around him, seen from above, his beak ahead."""
    n = 96
    u, v = grid(n)
    heat = np.zeros((n, n))
    side = np.abs(u)
    for k in range(11):  # the feathers of both wings, the longest at the tips
        s = k / 10
        x0, y0 = .1 + .62 * s, -.2 - .26 * math.sin(s * 2.2)
        angle, long, wide = math.radians(88 - 64 * s ** 1.3), .42 + .3 * s ** .8, .07
        c, z = math.cos(angle), math.sin(angle)
        along, across = (side - x0) * c + (v - y0) * z, -(side - x0) * z + (v - y0) * c
        t = along / long
        inside = (t > 0) & (t < 1) & (np.abs(across) < wide * np.where(t < .6, 1, np.clip((1 - t) / .4, 0, 1) ** .7))
        heat = np.where(inside, np.clip(.9 - .62 * t + .12 * (np.abs(across) < .02), .14, 1), heat)
    bone = np.abs(v - (-.2 - .26 * np.sin(np.clip((side - .1) / .62, 0, 1) * 2.2))) < .05
    heat = np.where(bone & (side < .74), 1, heat)
    for lean, long in ((0, .98), (.2, .86), (.42, .7)):  # the tail streams behind him
        t = (v - .1) / long
        off = np.abs(side - lean * np.clip(t, 0, 1) ** 1.4 - .03 * np.sin(TURN * (t * 1.4 - phase)) * t)
        heat = np.maximum(heat, np.where((t > 0) & (t < 1) & (off < .07 * np.clip(1 - t, 0, 1) ** .5), .86 - .6 * t, 0))
    body = (u / .13) ** 2 + ((v + .16) / .4) ** 2 < 1
    head = (u / .1) ** 2 + ((v + .6) / .13) ** 2 < 1
    beak = (v < -.68) & (side < (v + .9) * .35)
    return paint(np.where(body | head | beak, 1, heat) * (.92 + .08 * math.sin(phase * TURN)), SAPPHIRE, 10)


def klasyka_plomien(phase=0.0):
    """Blue fire that stands on the ground."""
    shape = (64, 48)
    heat = np.maximum(flame(shape, 3, phase), .82 * np.roll(flame(shape, 8, (phase + .4) % 1, .34, .1), 9, axis=1))
    return paint(np.maximum(heat, .8 * np.roll(flame(shape, 13, (phase + .7) % 1, .3, -.1), -10, axis=1)), SAPPHIRE, 7)


def klasyka_piorko():
    """A feather of blue fire."""
    n = 32
    u, v = grid(n)
    up = (1 - v) / 2
    x = u - .2 * (v * v - .3)
    wide = .52 * np.clip(np.sin(np.clip(up * 1.02 + .02, 0, 1) * math.pi), 0, 1) ** .55 * (1 - .3 * up)
    heat = np.where((np.abs(x) < wide) & (up > .1), .36 + .42 * (1 - up) + .1 * np.sin((v + np.abs(x) * .9) * 26), 0)
    return paint(np.where((np.abs(x) < .07) & (up < .82), 1, heat), SAPPHIRE, 8)


def klasyka_odrodzenie():
    """Where he falls, blue fire bursts into a flower."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / TURN % 1
    heat = np.zeros((n, n))
    for count, tall, wide, base in ((8, .96, .3, .5), (8, .68, .34, .78), (6, .4, .4, 1)):
        off = np.abs((a * count + (.5 if tall == .68 else 0)) % 1 - .5) / count * TURN * np.maximum(r, .05)
        s = r / tall
        edge = wide * np.sin(np.pi * np.clip(s, 0, 1) ** .8) * .62 + .02
        inside = (s < 1) & (off < edge)
        heat = np.where(inside, base - .32 * s + .18 * (off < .02) - .2 * off / edge, heat)
    return paint(heat, SAPPHIRE, 9)


# ---------------------------------------------------------------- 11 the dragon emperor

def klasyka_ognista_kula(phase=0.0):
    """A ball of the emperor's fire; it spins and licks backwards."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    rough = noise((n, n), (6, 6), 4, phase)
    edge = .62 + .22 * rough + .06 * np.sin(5 * a + phase * TURN)
    heat = np.where(r < edge, 1.12 - .85 * (r / edge) ** 1.8 + .25 * (rough - .5), 0)
    return paint(heat, IMPERIAL, 8)


def klasyka_dech(phase=0.0):
    """His breath: a stream of fire along the way, repeated for as long as it is."""
    w, h = 64, 96
    u, v = plane(w, h)
    lanes = noise((h, w), (3, 9), 5, 1 - phase)
    edge = .5 + .42 * noise((h, w), (5, 3), 9, 1 - phase)
    d = np.abs(u + .12 * np.sin(TURN * (v * .5 - phase))) / edge
    heat = np.where(d < 1, (1 - d ** 1.6) * (.5 + .75 * lanes) + .1, 0)
    return paint(heat, IMPERIAL, 9)


def klasyka_korona():
    """The emperor's seal: a crown over crossed claws in a ring of scales."""
    n = 96

    def draw(d, at, unit):
        for r, wide in ((.95, .045), (.72, .03)):
            d.ellipse([*at(-r, -r), *at(r, r)], outline=255, width=int(wide * unit))
        for k in range(18):
            a = TURN * k / 18
            x, y = math.cos(a) * .835, math.sin(a) * .835
            d.pieslice([*at(x - .1, y - .1), *at(x + .1, y + .1)], math.degrees(a) - 100, math.degrees(a) + 100, outline=220, width=int(.026 * unit))
        d.polygon([at(-.46, .2), at(-.54, -.3), at(-.27, -.06), at(0, -.46), at(.27, -.06), at(.54, -.3), at(.46, .2)], outline=255, width=int(.05 * unit))
        d.line([at(-.46, .32), at(.46, .32)], fill=255, width=int(.055 * unit))
        for x, y in ((-.54, -.34), (0, -.5), (.54, -.34)):
            d.ellipse([*at(x - .06, y - .06), *at(x + .06, y + .06)], fill=255)
        d.polygon([at(0, -.12), at(.09, .03), at(0, .15), at(-.09, .03)], fill=255)
    line = pen(n, draw)
    return paint(np.maximum(line * .9, blur(line, 2.2) * .5), GOLD)


def klasyka_smok():
    """The head of a dragon of fire from the side, its jaws open to the right."""
    n = 96

    def draw(d, at, unit):
        d.polygon([at(-.95, .34), at(-.62, -.02), at(-.3, -.3), at(.06, -.36), at(.3, -.2), at(.94, -.16), at(.98, -.02), at(.66, .06), at(.28, .1),
                   at(.16, .22), at(.36, .34), at(.84, .4), at(.8, .52), at(.3, .56), at(-.08, .5), at(-.4, .62), at(-.8, .86)], fill=150)
        for x, y in ((.8, .04), (.62, .08), (.44, .1)):  # teeth
            d.polygon([at(x - .06, y - .02), at(x + .06, y - .03), at(x, y + .16)], fill=255)
        for x, y in ((.72, .42), (.52, .4)):
            d.polygon([at(x - .05, y + .02), at(x + .05, y + .02), at(x, y - .13)], fill=255)
        for x, y, tx, ty in ((-.12, -.34, -.62, -.94), (-.3, -.24, -.86, -.62)):  # horns
            d.polygon([at(x - .1, y + .08), at(x + .12, y), at(tx, ty)], fill=225)
        for k in range(5):  # the mane
            y = .02 + k * .17
            d.polygon([at(-.44 - k * .04, y - .12), at(-.36 - k * .05, y + .14), at(-.98, y - .16 + k * .06)], fill=195)
        d.line([at(.92, -.18), at(1.0, -.46), at(.8, -.6)], fill=235, width=int(.05 * unit))
        d.polygon([at(-.02, -.18), at(.2, -.12), at(.02, -.05)], fill=255)
        d.line([at(-.1, -.27), at(.22, -.2)], fill=225, width=int(.05 * unit))
        d.line([at(-.3, .3), at(.14, .28)], fill=205, width=int(.04 * unit))
    line = pen(n, draw)
    shade = fbm((n, n), (8, 8), 6)
    return paint(np.where(line > .1, np.clip(line - .24 * (shade - .3) * (line < .9), .14, 1), blur(line, 3) * .4), IMPERIAL, 10)


# ---------------------------------------------------------------- 12 the queen of stars

def star_points(u, v, x, y, size, points=5, turn=0.0, deep=.44):
    """A star with straight edges: 1 in its middle, 0 on its edge and beyond."""
    dx, dy = (u - x) / size, (v - y) / size
    r, a = np.hypot(dx, dy), (np.arctan2(dx, -dy) / TURN * points + turn) % 1
    a = np.abs(a - .5) * 2  # 0 between two points, 1 at a point
    angle = math.pi / points
    # The edge runs from the point (radius 1) to the notch (radius `deep`).
    off = (1 - a) * angle
    edge = deep * math.sin(angle) / (np.sin(off) * (1 - deep * math.cos(angle)) + deep * math.sin(angle) * np.cos(off))
    return np.clip(1 - r / edge, 0, 1)


def klasyka_gwiazdka():
    """The queen's star: five points, pink with a warm heart."""
    n = 64
    u, v = grid(n)
    body = star_points(u, v, 0, .04, .92)
    heat = np.where(body > 0, .4 + .66 * body ** .7, 0)
    heat = np.where((body > 0) & (body < .1), .98, heat)
    return paint(np.maximum(heat, blur(np.where(body > 0, 1, 0), 3) * .3), STARS, 11)


def klasyka_ogon():
    """What a falling star draws behind it; the star is at the top."""
    w, h = 32, 96
    u, v = plane(w, h)
    up = (1 - v) / 2
    rng = random.Random(9)
    heat = np.where(np.abs(u) < .5 * up ** .8, up ** 1.3 * (1.05 - np.abs(u) / np.maximum(.5 * up ** .8, 1e-3) * .8), 0)
    for k in range(9):
        x, y, size = rng.uniform(-.8, .8), rng.uniform(.05, .8), rng.uniform(.06, .12)
        heat = np.maximum(heat, np.where(np.abs(u - x) + np.abs(up - y) * 6 < size * 2, .5 + .5 * y, 0))
    return paint(heat, STARS, 10)


def klasyka_diadem():
    """A crown made of a constellation, lying flat: her star, drawn from star to star."""
    n = 128
    u, v = grid(n)

    def draw(d, at, unit):
        ends = [(math.sin(TURN * k / 10) * (.86 if k % 2 == 0 else .42), -math.cos(TURN * k / 10) * (.86 if k % 2 == 0 else .42)) for k in range(10)]
        for a, b in zip(ends, ends[1:] + ends[:1]):
            d.line([at(*a), at(*b)], fill=170, width=int(.022 * unit))
        for r in (.86, .93):
            d.ellipse([*at(-r, -r), *at(r, r)], outline=130, width=int(.016 * unit))
    heat = pen(n, draw) * .85
    heat = np.maximum(heat, blur(heat, 1.6) * .6)
    for k in range(10):
        a, big = TURN * k / 10, k % 2 == 0
        body = star_points(u, v, math.sin(a) * (.86 if big else .42), -math.cos(a) * (.86 if big else .42), .13 if big else .08, 4, deep=.32)
        heat = np.maximum(heat, np.where(body > 0, .7 + .4 * body, 0))
    return paint(heat, STARS, 11)


# 0-2 the night of her dress, 3 and 4 her pink, 5 the edge of a star, 6 and 7 gold, 8 and 9 light
SPARKLE = ((34, 30, 92), (64, 56, 160), (104, 92, 214), (255, 128, 194), (255, 190, 226), (190, 52, 134), (250, 190, 74), (255, 232, 150), (255, 252, 240), (255, 214, 240))


def star_arm(angle=0.0, centre=(8, 8), size=1.0, rim=True):
    """An arm of her star, seen from the front (+z): thick at the heart, sharp at its end, a ridge of gold along it."""
    made = []
    for inner, outer, half, deep, patch in ((0, 6.4, 4.4, 1.3, 5), (5.8, 10.6, 3.1, 1.15, 5), (10, 14, 1.9, 1, 5), (13.4, 16, .8, .85, 5))[:4 if rim else 0] + (
            (0, 6, 3.4, 2.5, 3), (5.4, 9.8, 2.2, 2.05, 3), (9.2, 12.8, 1.1, 1.6, 4), (0, 5.2, 1.6, 3.2, 6), (4.6, 8.4, .8, 2.6, 7)):
        made.append(spoke(angle, inner * size, outer * size, half * size, 8 - deep * size, 8 + deep * size, patch, centre, patch in (4, 7)))
    return made


def great_star():
    """The star she keeps for the end, with a body and a heart of light. It looks back (+z)."""
    return [part for k in range(5) for part in star_arm(72 * k)] + [box((5.9, 5.9, 4.2), (10.1, 10.1, 11.8), 8, ("z", 45), True)]


def star_crown():
    """The crown that comes down around her enemies: a band of night between golden rims, five high points and five low ones.
    It stands on the middle of the model."""
    made = hoop(13.2, 14.8, 8, 12.4, (0, 1), 20) + hoop(12.9, 15.2, 7.98, 9, (6, 7), 20) + hoop(12.9, 15.2, 11.7, 12.7, (7, 6), 20)
    for k in range(10):
        high, steps = k % 2 == 0, ((12.6, 16.4, 2.7), (16.2, 19.6, 1.8), (19.4, 22.4, 1)) if k % 2 == 0 else ((12.6, 15, 1.7), (14.8, 16.8, .9))
        for y0, y1, half in steps:
            made += [radial(36 * k, 13.7, 14.5, half, y0, y1, 2 if high else 1), radial(36 * k, 13.2, 14.1, half + .7, y0, y1 + .5, 6)]
        made.append(radial(36 * k, 14.4, 15.8, 1.2 if high else .8, 9.4, 11.4, 3 if high else 8, True))
    return made


# ---------------------------------------------------------------- pieces with a body, for the eleven below

def limb(points, wide, patches, bend="z", at=8.0, flat=1.0, steps=3, glow=False, texture="s"):
    """Boxes one behind the other along a smooth line, thick at its start and thin at its end: roots, branches, claws.
    `points` are (x, y) for a limb that bends around the z axis and (z, y) for one around x; `at` is its place on the
    third axis, `flat` how deep it is compared to its width, `patches` one swatch or several that take turns."""
    way = spline(points, closed=False, steps=steps)
    patches = patches if isinstance(patches, (tuple, list)) else (patches,)
    made = []
    for k, ((a0, y0), (a1, y1)) in enumerate(zip(way, way[1:])):
        t = k / max(len(way) - 2, 1)
        half, a, y = (wide[0] + (wide[1] - wide[0]) * t) / 2, (a0 + a1) / 2, (y0 + y1) / 2
        long = math.hypot(a1 - a0, y1 - y0) / 2 + half * .35
        angle = math.degrees(math.atan2(a1 - a0, y1 - y0))  # 0 straight up, 90 along the axis
        angle = (angle + 90) % 180 - 90
        lies = abs(angle) > 45
        if lies:
            angle -= math.copysign(90, angle)
        ha, hy, deep = (long, half, half * flat) if lies else (half, long, half * flat)
        middle, size = ((a, y, at), (ha, hy, deep)) if bend == "z" else ((at, y, a), (deep, hy, ha))
        made.append(box([max(m - h, LOWEST) for m, h in zip(middle, size)], [min(m + h, HIGHEST) for m, h in zip(middle, size)],
                        patches[k % len(patches)], (bend, round(-angle if bend == "z" else angle, 2)), glow, texture, middle))
    return made


def clumps(cells, side, spot, texture="l", corner=(8, 8, 8)):
    """Cubes on a grid, only with the faces one can see: crowns of trees, clouds. `cells` are places on the grid and
    `spot(cell)` the corner of the picture a cell is cut from (0..16, a quarter of the picture is as wide as a cube)."""
    sides = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}
    made = []
    for cell in sorted(cells):
        faces = {}
        for name, way in sides.items():
            if tuple(c + w for c, w in zip(cell, way)) not in cells:
                u, v = spot(cell)
                faces[name] = face(texture, (u, v, u + 4, v + 4))
        frm = [c * side + o for c, o in zip(cell, corner)]
        if faces:
            made.append({"from": frm, "to": [c + side for c in frm], "faces": faces})
    return made


# ---------------------------------------------------------------- 1 the druid of the forest: he knocks, and the grove wakes up

# 0-2 bark, 3 moss, 4-6 leaves, 7 the light in his eyes, 8 young shoots, 9 and 10 blossoms, 11 the dark inside a tree, 12-14 roots, 15 old moss
GROVE = ((98, 68, 48), (128, 92, 62), (70, 46, 34), (92, 126, 54), (88, 150, 60), (140, 200, 88), (52, 104, 46), (198, 255, 130), (176, 226, 100),
         (244, 160, 196), (252, 246, 226), (34, 24, 22), (112, 80, 52), (142, 106, 68), (84, 58, 40), (116, 150, 72))


def klasyka_listowie():
    """Leaves of the old tree from outside, a quarter each: in the shade, in the light, on top, in blossom."""
    n = 32
    rng = np.random.default_rng(4)
    out = np.zeros((n, n, 4))
    looks = (((36, 78, 38), (52, 104, 46), (70, 126, 52)), ((58, 112, 48), (84, 146, 58), (112, 174, 70)),
             ((88, 150, 60), (124, 186, 78), (164, 214, 104)), ((84, 146, 58), (118, 178, 72), (246, 172, 204)))
    for k, (low, middle, high) in enumerate(looks):
        grain = .45 * noise((16, 16), (6, 6), 20 + k) + .55 * rng.random((16, 16))
        part = np.where((grain > .62)[..., None], high, np.where((grain > .4)[..., None], middle, low)) / 255
        y, x = k // 2 * 16, k % 2 * 16
        out[y:y + 16, x:x + 16, :3] = part
        out[y:y + 16, x:x + 16, 3] = 1
    return out


def old_tree():
    """The oldest tree of the grove, with the face of someone just woken up. It stands on the lowest edge of its space
    (pivot: [0, -1.5, 0]) and looks at whoever called it."""
    parts = [box((1, -16, 1.6), (15, -10.4, 13.6), 2), box((1.8, -11, 2.4), (14.2, 1, 13), 0), box((2.4, 0, 3), (13.6, 12, 12.6), 1), box((3.4, 11, 4), (12.6, 18, 12), 0),
             box((1.2, -8, 4.4), (2, 6, 9), 2), box((14, -9, 5), (14.8, 8, 9.6), 2), box((2.4, -15, 12.4), (4.4, -2, 13.8), 14), box((11.6, -14, 12.4), (13.4, -3, 13.8), 14)]
    for points in (((3, -8), (-1, -12), (-7, -14.4), (-14, -15.4)), ((13, -9), (17.4, -12.6), (23, -14.2), (30, -15.4))):
        parts += limb(points, (6, 2), (12, 14), at=8.6)
    for points in (((12, -9), (16, -12.8), (21.4, -15)), ((4, -9), (0, -13), (-5.4, -15))):
        parts += limb(points, (5, 2.2), (14, 12), bend="x", at=1.6) + limb(points, (4.6, 1.8), (12, 14), bend="x", at=14, steps=2)
    # the face, high enough to look over those who stand before it: deep eyes under heavy brows of moss, a nose like a
    # broken branch, a long beard
    for x in (3.2, 8.8):
        parts += [box((x, 4.2, 11.8), (x + 4, 9, 12.9), 11), box((x + .7, 4.8, 12.4), (x + 3.3, 7.7, 13.3), 7, glow=True),
                  box((x + 1.5, 5, 12.8), (x + 2.5, 7.1, 13.6), 11)]
    parts += [box((1.8, 8.4, 12), (7.4, 10.9, 15), 3, ("z", -14), origin=(4.6, 9.6, 12)), box((8.6, 8.4, 12), (14.2, 10.9, 15), 3, ("z", 14), origin=(11.4, 9.6, 12)),
              box((6.5, 1.6, 12.2), (9.5, 7.8, 15.2), 13, ("x", 9), origin=(8, 7.8, 12)), box((5.9, .6, 12.4), (10.1, 3.2, 16), 12),
              box((5, -2.4, 12.6), (11, -.6, 13.6), 11)]
    for x, low, patch in ((1.8, -3.6, 15), (3.5, -6.8, 3), (5.1, -10.6, 15), (6.8, -8.8, 3), (8.4, -11.6, 15), (10.1, -7.4, 3), (11.7, -4, 15)):
        parts.append(box((x, low, 13), (x + 2, -2 if 5 < x < 10 else 1, 15.4 if 5 < x < 10 else 14.6), patch))
    for x, turn in ((2.6, 17), (8.2, -17)):  # the moustache
        parts.append(box((x, -1, 13.4), (x + 5.2, 1.2, 15.8), 3, ("z", turn), origin=(x + (5.2 if turn > 0 else 0), .4, 13)))
    # two arms with crooked fingers
    left = ((3.4, 5), (-2, 5.4), (-8, 9), (-12, 14.6))
    right = ((12.6, 6), (18.6, 5.6), (24, 8.4), (27.4, 13.4))
    for way, sign in ((left, -1), (right, 1)):
        parts += limb(way, (5, 2.8), (0, 1), at=9.4)
        x, y = way[-1]
        for far, up in ((3.4, .6), (3, 4.4), (-.6, 5.6)):
            parts += limb(((x, y - .4), (x + sign * far * .6, y + up * .6), (x + sign * far, y + up)), (1.9, .8), 12, at=9.4, steps=1)
    # the crown
    rng = np.random.default_rng(8)
    cells = set()
    for layer, (wide, deep) in enumerate(((3.6, 2.9), (4.9, 3.6), (4.2, 3.2), (2.6, 2.2))):
        for i in range(-6, 6):
            for k in range(-5, 5):
                away = math.hypot((i + .5) / wide, (k + .5) / deep) + rng.uniform(-.2, .2)
                if away < 1 and not (layer == 0 and (away < .42 or k > 1)):
                    cells.add((i, layer, k))
    for i, layer, k in ((-5, 0, 1), (4, 0, 0), (-4, 0, 2), (3, 0, 2), (-6, 1, 0), (5, 1, 1), (1, 1, 4), (-3, 1, 3), (-2, 2, 3)):  # some that stick out
        cells.add((i, layer, k))

    def spot(cell):
        shade = min(cell[1], 2)
        if rng.random() < .16:
            shade = 3
        return shade % 2 * 8 + float(rng.integers(0, 9)) / 2, shade // 2 * 8 + float(rng.integers(0, 9)) / 2
    return parts + clumps(cells, 4, spot, corner=(8, 16, 7))


def leaves(limb_, wide, places, light=5, shade=4):
    """Leaves on a limb: `places` are (how far up, on which side, how large)."""
    made = []
    for t, side, size in places:
        x, y, z = limb_[min(int(t * len(limb_)), len(limb_) - 1)]["rotation"]["origin"]
        near = x + side * (wide[0] + (wide[1] - wide[0]) * t) * .4
        for lift, half, patch in ((0, size * .42, light), (.5, size * .22, shade)):
            ends = sorted((near, near + side * size * (1 if not lift else .7)))
            made.append(box((ends[0], y - .35 + lift, z - half), (ends[1], y + .35 + lift, z + half), patch, ("z", 26 * side), origin=(near, y, z)))
    return made


def root():
    """A root of the old tree that comes out of the ground and bends over to the left; its foot is the origin."""
    made = limb(((8, 6.4), (10, 13.4), (9, 19), (5.4, 22.4), (2.6, 20)), (4.4, 1.2), (12, 14, 13), flat=.9)
    return made + leaves(made, (4.4, 1.2), ((.35, 1, 2.2), (.7, 1, 1.8)))


def vine():
    """A green vine that winds itself up at its tip, bent over to the left."""
    wide = (2.9, .9)
    made = limb(((8, 6.4), (9.8, 12.6), (8.8, 19.4), (5.4, 23.6), (1.8, 22.6), (1.6, 19.4), (4, 18.8), (4.6, 20.6)), wide, (8, 5, 4), flat=.9)
    for k, side, patch in ((5, 1, 10), (12, 1, 9), (16, -1, 10)):  # blossoms
        x, y, z = made[k]["rotation"]["origin"]
        made.append(box((x + side * 1.6 - .9, y - .9, z - .9), (x + side * 1.6 + .9, y + .9, z + .9), patch))
    return made + leaves(made[:22], wide, ((.12, -1, 2.8), (.34, -1, 2.6), (.5, 1, 2.6)), 8, 5)


def whip():
    """The arm of the forest: a vine as thick as a trunk, with thorns, that comes down on whoever stands in its way."""
    wide = (6.4, 1.6)
    made = limb(((8, 5), (11.4, 12), (10.6, 20), (7.4, 26.6), (3.4, 30.4), (-.6, 29.6), (-1.4, 26.4)), wide, (14, 12, 3, 12, 14, 13), flat=.92)
    for t, side in ((.2, -1), (.38, 1), (.55, -1), (.7, 1)):  # thorns
        x, y, z = made[int(t * len(made))]["rotation"]["origin"]
        near = x + side * (wide[0] + (wide[1] - wide[0]) * t) * .42
        made.append(box((min(near, near + side * 2.4), y - .5, z - .5), (max(near, near + side * 2.4), y + .5, z + .5), 13, ("z", 34 * side), origin=(near, y, z)))
    return made + leaves(made, wide, ((.1, 1, 3.4), (.28, -1, 3.2), (.46, 1, 3), (.62, -1, 2.6)))


# The light the stag is made of.
SPIRIT = ((0, 20, 74, 40, 0), (.1, 26, 92, 50, .95), (.3, 58, 156, 74, .96), (.5, 122, 214, 104, .97), (.7, 196, 248, 150, .98), (.88, 244, 255, 206, 1), (1, 255, 255, 244, 1))


def klasyka_wieniec():
    """A wreath of leaves with a sprout in it: it lights up on the ground where he knocks."""
    n = 64

    def draw(d, at, unit):
        def leaf(x, y, angle, long, wide, light):
            c, z = math.cos(angle), math.sin(angle)
            edge = [(long * t, wide * math.sin(math.pi * abs(t)) ** .8 * side) for side in (1, -1) for t in (np.linspace(0, 1, 9) if side > 0 else np.linspace(1, 0, 9))]
            d.polygon([at(x + a * c - b * z, y + a * z + b * c) for a, b in edge], fill=light)
            d.line([at(x, y), at(x + long * .8 * c, y + long * .8 * z)], fill=60, width=int(.025 * unit))
        d.ellipse([*at(-.74, -.74), *at(.74, .74)], outline=170, width=int(.05 * unit))
        for k in range(14):
            a = TURN * k / 14
            leaf(math.cos(a) * .74, math.sin(a) * .74, a + (1.05 if k % 2 else 2.15), .33, .1, 255 if k % 2 else 200)
        d.line([at(0, .34), at(.02, .02)], fill=230, width=int(.07 * unit))
        leaf(.02, .06, -.62, .42, .15, 255)
        leaf(.02, .06, math.pi + .62, .42, .15, 215)
    line = pen(n, draw)
    return paint(np.maximum(line * .9, blur(line, 2.4) * .5), SPIRIT)


def klasyka_jelen(phase=0.0):
    """The stag of light, his antlers as wide as a treetop: stretched in his leap, then with all legs under him."""
    far, coat, bright, horn, dark = (96, 96, 96), (150, 150, 150), (196, 196, 196), (236, 236, 236), (44, 44, 44)
    if phase < .5:
        behind = [((.2, .2), (.36, .5), (.62, .5)), ((.62, .5), (.7, .57)), ((-.44, .2), (-.5, .52), (-.74, .7)), ((-.72, .69), (-.84, .84))]
        front = [((-.52, .16), (-.68, .4), (-.84, .54)), ((-.83, .53), (-.94, .68)), ((.26, .2), (.54, .34), (.78, .3)), ((.78, .3), (.92, .38))]
    else:
        behind = [((.22, .2), (.42, .42), (.44, .62)), ((.44, .62), (.34, .72)), ((-.4, .2), (-.12, .44), (-.1, .66)), ((-.1, .66), (.02, .76))]
        front = [((-.5, .16), (-.3, .46), (-.34, .7)), ((-.34, .7), (-.22, .82)), ((.28, .2), (.36, .48), (.14, .6)), ((.14, .6), (.06, .74))]
    legs = lambda colour, ways, thick: [(colour, way, (wide, .065)) for way, wide in zip(ways, (thick, .07, thick, .07))]
    parts = legs(far, behind, .15) + [
        (coat, [(-.66, .02), (-.5, -.12), (-.1, -.06), (.22, -.14), (.42, .02), (.4, .22), (.2, .34), (-.1, .26), (-.42, .32), (-.62, .22)], "soft"),
        (coat, [(.12, .1), (.2, -.16), (.4, -.42), (.56, -.44), (.56, -.22), (.42, .14), (.26, .28)], "soft"),  # the neck
        (bright, [(.3, .24), (.38, -.04), (.52, -.2), (.54, -.04), (.44, .16), (.34, .32)], "soft"),  # his mane
        *legs(coat, front, .2), (bright, [(-.62, .02), (-.76, -.08), (-.8, .04), (-.66, .14)], "soft"),
        (coat, [(.4, -.44), (.5, -.55), (.64, -.53), (.86, -.38), (.87, -.29), (.74, -.27), (.56, -.27), (.44, -.32)], "soft"),  # the head
        (bright, [(.72, -.37), (.87, -.35), (.86, -.28), (.72, -.28)], "soft"), (dark, (.87, -.35, .035, .03)), (dark, (.62, -.43, .035, .035)),
        (coat, [(.45, -.5), (.28, -.56), (.3, -.47), (.42, -.42)]),
        (horn, [(.5, -.52), (.42, -.68), (.2, -.76), (.08, -.91)], (.07, .03)), (horn, [(.56, -.53), (.66, -.68), (.6, -.82), (.73, -.91)], (.07, .03)),
        (horn, [(.36, -.72), (.35, -.9)], (.05, .02)), (horn, [(.2, -.75), (.02, -.72)], (.05, .02)), (horn, [(.47, -.61), (.3, -.6)], (.045, .02)),
        (horn, [(.64, -.7), (.82, -.75)], (.05, .02)), (horn, [(.61, -.8), (.49, -.91)], (.045, .02)), (horn, [(.6, -.59), (.74, -.59)], (.045, .02))]
    for x, y in ((-.4, .02), (-.24, .08), (-.08, .02), (-.3, .18), (-.12, .16)):
        parts.append((horn, (x, y, .035, .035)))
    return halo(recolored(drawn(96, parts, light=.3, line=.45), SPIRIT), (150, 255, 140), 5, .55)


# ---------------------------------------------------------------- 2 the ice mage: a trick with a hat

# 0 snow, 1-5 ice from its tip down to its dark root, 6 light in it, 7 and 8 the shade and the light of his hat, 9 its
# middle, 10 the inside, 11 and 12 its gold, 13 the crystal, 14 the shade of snow
TRICK = ((250, 254, 255), (224, 246, 255), (176, 226, 255), (124, 194, 250), (80, 150, 236), (52, 104, 204), (206, 250, 255), (34, 84, 190), (92, 164, 246),
         (58, 124, 226), (18, 30, 82), (232, 168, 52), (255, 220, 120), (96, 236, 246), (206, 226, 244))


def icicle():
    """A long icicle that flies: its tip lies ahead, snow sticks to its root."""
    made = []
    for z0, z1, wide, patch in ((13, 20, 7.4, 5), (6, 14, 6.2, 4), (-2, 7, 4.8, 3), (-9, -1, 3.4, 2), (-15.6, -8, 1.8, 0)):
        made.append(box((8 - wide / 2, 8 - wide / 2, z0), (8 + wide / 2, 8 + wide / 2, z1), patch, ("z", 45)))
    made += [box((4.4, 9.2, 0), (6.4, 11.2, 15), 1, ("z", 45), origin=(5.4, 10.2, 8)), box((9.4, 9, 3), (11, 10.6, 14), 2, ("z", 45), origin=(10.2, 9.8, 8)),
             box((3.4, 3.4, 18.6), (12.6, 12.6, 21.4), 0, ("z", 18)), box((4.6, 4.6, 21), (11.4, 11.4, 22.6), 14, ("z", 40))]
    for x, y, turn in ((13, 6, 24), (3.4, 11, -28), (9, 14, 12)):  # small ones grown to its side
        made.append(box((x - 1, y - 1, 8), (x + 1, y + 1, 17), 2, ("z", turn), origin=(x, y, 8)))
    return made


def big_hat():
    """The hat of the mage, large enough for a trick: a wide brim, steps like his own, and a tip that nods to one side."""
    made = [box((-16, -15.7, -16), (32, -12.4, 32), 0), box((-13.6, -12.6, -13.6), (29.6, -11.2, 29.6), 14), box((-9, -16, -9), (25, -15.5, 25), 10)]
    for half, y0, y1, patch, x in ((14.4, -11.6, -3, 9, 8), (11.8, -3, 5, 8, 8), (9, 5, 12.4, 9, 8.4), (6.4, 12.4, 19, 8, 9.4)):
        made += [box((x - half, y0, 8 - half), (x + half, y1, 8 + half), patch), box((x - half - .3, y0, 8 - half - .3), (x + half + .3, y0 + 1.6, 8 + half + .3), 7)]
    for (x, y), half, long, patch, turn in (((12, 20.4), 4.6, 3.4, 9, -24), ((16.6, 23.4), 3.4, 3.2, 8, -52), ((20.8, 23.6), 2.4, 2.6, 9, -84)):
        lies = abs(turn) > 45
        ha, hy = (long, half) if lies else (half, long)
        made.append(box((x - ha, y - hy, 8 - half), (x + ha, y + hy, 8 + half), patch, ("z", turn + (90 if lies else 0)), origin=(x, y, 8)))
    made += [box((21.4, 18.4, 4.8), (27.8, 24.8, 11.2), 0, ("z", 18), origin=(24.6, 21.6, 8)), box((-7, -11.4, -7), (23, -7.6, 23), 11)]  # a ball of snow, the band
    for z0, z1 in ((22.8, 24.8), (-8.8, -6.8)):  # a buckle with a crystal, before and behind
        made += [box((3.2, -12.6, z0), (12.8, -3.6, z1), 12), box((5.2, -10.8, z0 - .5), (10.8, -5.4, z1 + .5), 13, glow=True)]
    return made


def klasyka_szyba(broken=False):
    """Clear ice, the side of a block: bright edges, light lying across it, frost that climbs from below. The upper
    quarter is its top."""
    w, h = 32, 64
    out = np.zeros((h, w, 4))
    for y0, y1 in ((0, 16), (16, 64)):
        tall = y1 - y0
        u, v = plane(w, tall)
        x, y = np.meshgrid(np.arange(w), np.arange(tall))
        edge = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, tall - 1 - y))
        grain = noise((tall, w), (7, 7), 3)
        lit = np.where(edge < 1, 1, np.where(edge < 2, .8, .34 + .16 * grain))
        clear = np.where(edge < 1, .96, np.where(edge < 2, .74, .4))
        across = (x * 1.0 + y * .9 + 2 * grain) % 46
        shine = ((across > 14) & (across < 20)) | ((across > 23) & (across < 25))
        lit, clear = np.where(shine & (edge > 1), .82, lit), np.where(shine & (edge > 1), .62, clear)
        if tall > 20:
            frost = tall - y < 5 + 12 * fbm((tall, w), (4, 5), 9)
            lit, clear = np.where(frost, .9 - .22 * grain, lit), np.where(frost, .9, clear)
        if broken:
            line = cracks(64, 5, 1.5, 1.35, (4, 7, 9, 9))[:tall, ::2] if tall > 20 else cracks(32, 5, 1.6, 1.4, (3, 6, 8, 8))[8:8 + tall]
            line = line[:tall, :w] > .3
            lit, clear = np.where(line, 1, lit), np.where(line, 1, clear)
        ramp = ((0, 40, 96, 200, 1), (.3, 92, 176, 246, 1), (.55, 150, 214, 255, 1), (.8, 216, 242, 255, 1), (1, 255, 255, 255, 1))
        part = paint(np.maximum(lit, .02), ramp, 12)
        part[..., 3] = clear
        out[y0:y1] = part
    return out


def ice_block():
    """A block of clear ice around those who stood under the hat, with snow on top and at its foot."""
    def clear(frm, to, turn=None):
        sides = {side: face("i", (0, 4, 16, 16)) for side in ("north", "south", "east", "west")}
        made = {"from": list(frm), "to": list(to), "faces": {**sides, "up": face("i", (0, 0, 16, 4))}, "shade": False, "light_emission": 11}
        if turn:
            made["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": [(a + b) / 2 for a, b in zip(frm, to)]}
        return made
    parts = [box((-7.4, 25.4, -7.4), (23.4, 28.6, 23.4), 0), box((-4, 28, -5), (18, 30.6, 19), 0), box((1, 30, 0), (14, 31.8, 13), 14)]
    for x, z, long in ((-7, -7.2, 6), (-2, -7.6, 3.4), (5, -7.6, 7), (11, -7.6, 4), (18, -7.2, 7.6), (-7, 21.2, 7.4), (0, 21.6, 4), (7, 21.6, 8), (13, 21.6, 3.6),
                       (18.6, 21.2, 6)):
        parts.append(box((x, 25.6 - long, z), (x + 2.6, 26, z + 2.2), 1))  # icicles under the edge of the snow
    for z, x, long in ((-2, -7.6, 5), (5, -7.6, 8), (13, -7.6, 4), (0, 21.4, 7), (8, 21.4, 4), (15, 21.4, 6)):
        parts.append(box((x, 25.6 - long, z), (x + 2.2, 26, z + 2.6), 1))
    parts += [box((-10, -16, -10), (26, -13.6, 26), 0), box((-13, -16, -4), (-7, -11, 9), 14, ("y", 14), origin=(-10, -14, 2)),
              box((21, -16, 4), (28, -10.6, 17), 0, ("y", -12), origin=(24, -14, 10)),
              box((2, -16, 21), (16, -11.4, 27), 14, ("y", 9), origin=(9, -14, 24))]
    return parts + [clear((-10.6, -16, 12), (.6, 0, 23.4), ("y", 20)), clear((17, -16, -8), (27, 5, 3), ("y", -24)), clear((-6, -15.8, -6), (22, 25.6, 22))]


def ice_piece():
    """A piece of the broken block."""
    return [{"from": [3, 4, 4], "to": [13, 14, 11], "shade": False, "light_emission": 11, "rotation": {"axis": "z", "angle": 20, "origin": [8, 8, 8]},
             "faces": {side: face("i", (0, 6, 9, 14)) for side in ("north", "south", "east", "west", "up", "down")}},
            box((2.6, 3.4, 3.6), (6, 6.4, 8), 1, ("z", 20)), box((9.6, 10.8, 6), (13.6, 14.4, 11.4), 0, ("z", 20)), box((8, 2.6, 7), (11.4, 6, 11.6), 2, ("z", 20))]


def klasyka_sniezynka():
    """The snowflake his trick ends with: six arms like feathers, round at their ends, with a dark cold rim."""
    n = 96

    def draw(d, at, unit):
        def stroke(x, y, a, long, thick):
            ex, ey = x + long * math.cos(a), y + long * math.sin(a)
            r = thick * unit / 2
            d.line([at(x, y), at(ex, ey)], fill=255, width=max(1, int(2 * r)))
            for px, py in (at(x, y), at(ex, ey)):
                d.ellipse([px - r, py - r, px + r, py + r], fill=255)
            return ex, ey
        for k in range(6):
            a = TURN * (k + .5) / 6
            stroke(0, 0, a, .8, .1)
            for far, long, thick in ((.3, .17, .07), (.47, .3, .075), (.66, .2, .065)):
                for side in (-1, 1):
                    x, y = far * math.cos(a), far * math.sin(a)
                    ex, ey = stroke(x, y, a + side * math.radians(56), long, thick)
            px, py = at(.86 * math.cos(a), .86 * math.sin(a))
            r = .065 * unit
            d.ellipse([px - r, py - r, px + r, py + r], fill=255)
            b = a + TURN / 12  # short ones between the arms
            stroke(0, 0, b, .2, .07)
            px, py = at(.29 * math.cos(b), .29 * math.sin(b))
            d.ellipse([px - .05 * unit, py - .05 * unit, px + .05 * unit, py + .05 * unit], fill=255)
    line = pen(n, draw)
    u, v = grid(n)
    r = np.hypot(u, v)
    solid = line > .5
    inner = blur(solid.astype(float), 1.6)
    shade = np.where(solid, .52 + .5 * soft(inner, .5, .92) - .16 * soft(r, .2, .95) * (noise((n, n), (24, 24), 5) > .55), 0)
    shade = np.where(solid & (r < .16), 1, shade)
    ramp = ((0, 60, 140, 240, 0), (.4, 70, 158, 246, 1), (.6, 140, 214, 255, 1), (.8, 214, 244, 255, 1), (1, 255, 255, 255, 1))
    rim = (blur(solid.astype(float), 1.2) > .16) & ~solid
    out = over(paint(shade, ramp, 9), tone(rim, (24, 62, 168), .92))
    return halo(out, (120, 214, 255), 5, .6)


# ---------------------------------------------------------------- 3 the spark: a firework who cannot sit still

PINK, LEMON, AQUA, FLAME_ = (255, 86, 156), (255, 226, 84), (86, 232, 255), (255, 142, 36)
# 0 paper, 1 its shade, 2 lemon, 3 pink, 4 aqua, 5 white, 6 wood, 7 the shade of wood, 8 rope, 9 the shade of rope, 10 a glowing end, 11 soot
PARTY = ((226, 48, 34), (168, 28, 30), LEMON, PINK, AQUA, (255, 250, 240), (150, 104, 62), (112, 74, 44), (226, 214, 190), (166, 148, 124), (255, 244, 170), (44, 36, 40))


def klasyka_fajerwerk():
    """A firework that has just opened: rays with a bead at every end, each in its own colour."""
    parts = []
    rng = np.random.default_rng(5)
    for count, near, far, thick, shift in ((9, .1, .46, .05, .5), (13, .2, .82, .06, 0)):
        for k in range(count):
            a = TURN * (k + shift + rng.uniform(-.16, .16)) / count - .3
            long = far * rng.uniform(.86, 1)
            colour = (LEMON, PINK, AQUA, FLAME_)[k % 4]
            way = [(math.cos(a) * r, math.sin(a) * r + .08 * r * r) for r in np.linspace(near, long, 4)]
            parts.append((colour, way, (.02, thick)))
            x, y = way[-1]
            parts += [(colour, (x, y, .075, .075)), ((255, 255, 255), (x, y, .036, .036))]
    parts += [(LEMON, (0, 0, .2, .2)), ((255, 255, 255), (0, 0, .12, .12))]
    return halo(drawn(64, parts, glow=(PINK, LEMON, AQUA, FLAME_, (255, 255, 255)), line=None), (255, 176, 90), 3, .5)


def klasyka_wirek():
    """The wheel of sparks around him when he spins, seen from above: it turns to the right."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / TURN
    heat = np.zeros((n, n))
    for k in range(5):
        behind = (a - k / 5 + .34 * r) % 1  # how far behind the arm
        wide = .17 * np.clip(1.08 - r, 0, 1) ** .5
        heat = np.maximum(heat, np.where((behind < wide) & (r > .2) & (r < .97), 1.05 - .9 * behind / np.maximum(wide, 1e-3) - .25 * r, 0))
    out = paint(heat, IMPERIAL, 8)
    rng = random.Random(4)
    for k in range(20):
        far, b = rng.uniform(.5, .94), rng.random() * TURN
        spot = np.hypot(u - far * math.cos(b), v - far * math.sin(b)) < rng.uniform(.03, .055)
        out = over(tone(spot, (LEMON, PINK, AQUA, (255, 255, 255))[k % 4]), out)
    return out


def klasyka_huk():
    """BANG: he goes off like a firecracker, in rough bright layers with streamers that fly out."""
    rng = np.random.default_rng(12)
    parts = []
    for k in range(12):  # streamers
        a = TURN * (k + rng.uniform(-.2, .2)) / 12
        bend, far = rng.uniform(-.3, .3), rng.uniform(.84, .97)
        way = [(math.cos(a + bend * t * t) * (.4 + (far - .4) * t), math.sin(a + bend * t * t) * (.4 + (far - .4) * t)) for t in (0, .35, .7, 1)]
        colour = (PINK, AQUA, LEMON)[k % 3]
        parts += [(colour, way, (.035, .06)), (colour, (*way[-1], .05, .05))]
    for colour, reach, notch, count, turn in (((150, 22, 26), .84, .5, 12, 0), ((236, 74, 24), .76, .47, 12, .04), ((255, 156, 34), .62, .42, 11, .3),
                                              ((255, 226, 90), .47, .33, 10, .1),
                                              ((255, 255, 240), .32, .23, 9, .5)):
        edge = []
        for k in range(count * 2):
            r = (reach * rng.uniform(.84, 1.06) if k % 2 == 0 else notch * rng.uniform(.92, 1.08))
            a = turn + TURN * k / (count * 2)
            edge.append((math.cos(a) * r, math.sin(a) * r))
        parts.append((colour, edge))
    out = drawn(96, parts, glow=((255, 255, 240), (255, 226, 90), PINK, AQUA, LEMON), light=.16, line=.5)
    return halo(out, (255, 120, 40), 4, .5)


def klasyka_buzka():
    """The smile the last rocket paints on the sky: every line of it is made of sparks."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u, v)
    night = tone(soft(.99 - r, 0, .3), (38, 20, 74), .62)
    sparks, glow = [], (PINK, LEMON, AQUA, FLAME_, (255, 255, 255))
    for k in range(28):  # the round of the face, every spark with its tail outwards
        a = TURN * k / 28
        x, y = math.cos(a), math.sin(a)
        colour = (LEMON, FLAME_)[k % 2]
        sparks += [(colour, [(x * .76, y * .76), (x * .95, y * .95 + .03)], (.055, .015)), (colour, (x * .76, y * .76, .06, .06)),
                   ((255, 255, 255), (x * .755, y * .755, .028, .028))]
    for side in (-1, 1):  # eyes, brows that dance, cheeks
        sparks += [(AQUA, (side * .27, -.2, .105, .17)), ((255, 255, 255), (side * .27, -.22, .06, .11)),
                   (LEMON, [(side * .13, -.49), (side * .28, -.55), (side * .42, -.46)], .055)]
        sparks += [(PINK, (side * (.47 + .09 * k), .1 + .05 * (k % 2), .034, .034)) for k in (-1, 0, 1)]
    mouth = [(-.44, .2), (-.3, .43), (0, .54), (.3, .43), (.44, .2)]
    sparks += [(PINK, mouth, .12), ((255, 255, 255), [(-.38, .27), (-.26, .4), (0, .48), (.26, .4), (.38, .27)], .04), (PINK, (-.46, .18, .09, .07)),
               (PINK, (.46, .18, .09, .07))]
    return over(halo(drawn(n, sparks, glow=glow, line=None), (255, 150, 70), 3, .6), night)


def party_rocket():
    """The rocket he rides: striped paper, a blue tip, a long stick."""
    made = [box((3.6, -15.5, 7.2), (5.2, 12, 8.8), 6), box((3.5, -15.8, 7.1), (5.3, -11, 8.9), 7)]
    for k in range(6):  # the tube, eight-sided, in stripes
        y, patch = 2 + 3.4 * k, (0, 5, 2)[k % 3]
        made += [box((5, y, 5), (11, y + 3.4, 11), patch), box((5, y, 5), (11, y + 3.4, 11), patch, ("y", 45))]
    made += [box((4.4, 1, 4.4), (11.6, 2.4, 11.6), 1), box((4.4, 22, 4.4), (11.6, 23.6, 11.6), 2), box((6.2, -.6, 6.2), (9.8, 1.4, 9.8), 11)]
    for k, half in enumerate((4, 3, 2, 1)):
        made.append(box((8 - half, 23.4 + 2 * k, 8 - half), (8 + half, 25.6 + 2 * k, 8 + half), (4, 4, 3, 5)[k]))
    for turn in (0, 90):  # fins
        made.append(box((2 if not turn else 7.4, 1, 7.4 if not turn else 2), (14 if not turn else 8.6, 6, 8.6 if not turn else 14), 3))
    return made


def fuse():
    """The fuse on his head: a curl of rope. It starts in the middle of the model."""
    return limb(((8, 7.6), (8.6, 11), (7, 14.4), (8.8, 17.6), (12, 18.6)), (2.6, 1.8), (8, 9), steps=3) + [box((11, 17, 6.6), (13.8, 19.8, 9.4), 10, glow=True)]


# ---------------------------------------------------------------- 4 the storm hunter: bolts with a wire, and a storm that lands where he planned

VOLT = ((0, 14, 40, 170, 0), (.12, 22, 62, 206, .5), (.32, 34, 130, 244, .9), (.54, 84, 222, 255, 1), (.78, 190, 248, 255, 1), (1, 255, 255, 255, 1))
# 0-2 gold, 3 copper, 4 and 5 dark steel, 6 porcelain, 7 current, 8 his indigo, 9 leather, 10 black, 11 bright current
TOOLS = ((238, 182, 60), (255, 226, 120), (176, 118, 34), (206, 112, 62), (52, 54, 84), (104, 112, 148), (240, 240, 248), (84, 222, 255), (76, 62, 190), (112, 74, 50),
         (22, 20, 36), (206, 250, 255))


def jagged(points, seed, rough=.12, steps=3):
    """A lightning's way through `points`: every step breaks each piece in two and throws its middle aside."""
    rng = np.random.default_rng(seed)
    for _ in range(steps):
        way = [points[0]]
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            long, off = math.hypot(x1 - x0, y1 - y0), rng.uniform(-1, 1)
            off = (off + math.copysign(.35, off)) * rough * math.hypot(x1 - x0, y1 - y0)
            way += [((x0 + x1) / 2 - (y1 - y0) / max(long, 1e-6) * off, (y0 + y1) / 2 + (x1 - x0) / max(long, 1e-6) * off), (x1, y1)]
        points, rough = way, rough * .9
    return points


def rod_bolt():
    """The bolt of his crossbow, its point ahead: copper windings, a glass heart with current in it, golden feathers."""
    made = [box((7, 7, -4), (9, 9, 22), 5), box((5.6, 5.6, 4), (10.4, 10.4, 10), 7, ("z", 45), glow=True)]
    made += [box((5.2, 5.2, z), (10.8, 10.8, z + 1.5), 3, ("z", 45)) for z in (2.8, 5.4, 8, 10.6)]
    for z0, z1, wide in ((-4, 0, 5.4), (-8, -3, 4), (-11.4, -7, 2.4), (-14, -11, 1.2)):  # the point
        made.append(box((8 - wide / 2, 8 - wide / 2, z0), (8 + wide / 2, 8 + wide / 2, z1), 1 if wide < 3 else 0, ("z", 45)))
    for turn in (0, 90):
        made.append(box((3.4, 7.5, 16) if not turn else (7.5, 3.4, 16), (12.6, 8.5, 23) if not turn else (8.5, 12.6, 23), 0))
    return made + [box((6.4, 6.4, 21.4), (9.6, 9.6, 23.4), 9)]


def lightning_rod():
    """A mast that unfolds from a bolt: three feet, windings, porcelain rings, a golden ball with a spike. It stands on
    the middle of the model."""
    made = [box((7, 9, 7), (9, 27, 9), 5), box((5.4, 7.6, 5.4), (10.6, 9.6, 10.6), 4), box((6, 9.4, 6), (10, 11, 10), 0)]
    for x, z in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        long, turn = 5.2, ("z", -28 * x) if x else ("x", 28 * z)
        made.append(box((8 + min(0, x * long) - (.8 if z else 0), 8.4, 8 + min(0, z * long) - (.8 if x else 0)),
                        (8 + max(0, x * long) + (.8 if z else 0), 9.8, 8 + max(0, z * long) + (.8 if x else 0)), 0, turn, origin=(8, 9.6, 8)))
    for k in range(4):
        made.append(box((6.2, 11.6 + 1.7 * k, 6.2), (9.8, 12.6 + 1.7 * k, 9.8), 3, ("y", 22)))
    for k, half in enumerate((3, 2.6, 2.2)):
        y = 19 + 2 * k
        made += [box((8 - half, y, 8 - half), (8 + half, y + 1, 8 + half), 6), box((8 - half * .6, y + 1, 8 - half * .6), (8 + half * .6, y + 2, 8 + half * .6), 7, glow=True)]
    return made + [box((5.8, 25.4, 5.8), (10.2, 29.4, 10.2), 0), box((6.4, 25, 6.4), (9.6, 29.8, 9.6), 1), box((7.5, 29.4, 7.5), (8.5, 32, 8.5), 1)]


def klasyka_prad(phase=0.0):
    """Current that runs along a wire of copper; the way goes up the picture."""
    n, w = 64, 32
    u, v = plane(w, n)
    seed = 3 if phase < .5 else 11
    heat = np.zeros((n, n))
    for k, wide in enumerate((.06, .042)):
        side = .2 if (k == 0) == (phase < .5) else -.2
        points = [(side * (1 if j % 2 else -1) * (0 if j in (0, 6) else 1), 1.02 - j * .34) for j in range(7)]
        heat = np.maximum(heat, bolt(n, jagged(points, seed + k, .2, 2), wide / (1 if k else .8)))
    heat = heat[:, 16:48]
    wire = tone(np.abs(u) < .07, (214, 122, 66))
    return over(paint(np.maximum(heat, blur(heat, 1.8) * .6), VOLT, 8), wire)


def klasyka_plot(phase=0.0):
    """A fence between two masts: three wires that glow, with current jumping from one to the next."""
    w, h, n = 64, 48, 64
    u, v = plane(w, h)
    x, y = np.meshgrid(np.arange(w), np.arange(h))
    seed = 5 if phase < .5 else 21
    heat = np.zeros((n, n))
    rows = (-.56, -.08, .4)
    for k, row in enumerate(rows):  # rows of the square picture; its lower quarter falls away
        points = [(-1.02 + .34 * j, row + (.05 if (j + k) % 2 else -.05) * (phase < .5 or -1)) for j in range(7)]
        heat = np.maximum(heat, bolt(n, jagged(points, seed + k, .26, 2), .075)[:, ::(1 if k % 2 else -1)])
    rng = np.random.default_rng(seed)
    for k in range(4):  # sparks that jump across
        a, at = rows[k % 2], rng.uniform(-.8, .8)
        heat = np.maximum(heat, .9 * bolt(n, jagged([(at, a), (at + rng.uniform(-.2, .2), a + .48)], seed + 9 + k, .3, 2), .05))
    heat = heat[:h]
    veil = .2 + .1 * (((x // 2 + y // 2 + (0 if phase < .5 else 2)) % 5) == 0)
    veil = np.where((y > 4) & (y < 46), veil * soft(1 - np.abs(v), 0, .3), 0)
    return over(paint(np.maximum(heat, blur(heat, 1.8) * .62), VOLT, 9), tone(veil, (60, 170, 255)))


def klasyka_schemat():
    """His plan, drawn on the ground before he builds it: three masts, their wires, distances and angles."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u, v)
    x, y = np.meshgrid(np.arange(n), np.arange(n))
    corners = [(math.sin(TURN * k / 3) * .74, -math.cos(TURN * k / 3) * .74) for k in range(3)]

    def draw(d, at, unit):
        line = lambda a, b, light, wide: d.line([at(*a), at(*b)], fill=light, width=max(1, int(wide * unit)))
        ring = lambda a, far, light, wide: d.ellipse([*at(a[0] - far, a[1] - far), *at(a[0] + far, a[1] + far)], outline=light, width=max(1, int(wide * unit)))
        ring((0, 0), .95, 220, .03)
        ring((0, 0), .87, 120, .02)
        for k in range(48):
            a = TURN * k / 48
            line((math.cos(a) * .87, math.sin(a) * .87), (math.cos(a) * (.94 if k % 4 else .8), math.sin(a) * (.94 if k % 4 else .8)), 170, .018)
        for a, b in zip(corners, corners[1:] + corners[:1]):
            for t in (-.03, .03):
                off = (b[1] - a[1]) * t, (a[0] - b[0]) * t
                line((a[0] + off[0], a[1] + off[1]), (b[0] + off[0], b[1] + off[1]), 235, .025)
        for a in corners:
            d.ellipse([*at(a[0] - .15, a[1] - .15), *at(a[0] + .15, a[1] + .15)], fill=0)
            ring(a, .15, 255, .035)
            line((a[0] - .2, a[1]), (a[0] + .2, a[1]), 190, .02)
            line((a[0], a[1] - .2), (a[0], a[1] + .2), 190, .02)
    line = pen(n, draw)
    out = tone(soft(.97 - r, 0, .02) * np.where((x % 8 == 0) | (y % 8 == 0), .52, .34), (24, 74, 190))
    out = over(paint(np.maximum(line, blur(line, 1.6) * .5), VOLT, 9), out)
    for cx, cy in corners:
        out = over(tone(np.hypot(u - cx, v - cy) < .075, (255, 216, 90)), out)
    sign = [(.07, -.3), (-.17, .06), (-.02, .06), (-.08, .32), (.17, -.06), (.02, -.06)]  # the sign for high voltage
    return over(drawn(n, [((255, 216, 90), sign)], glow=((255, 216, 90),), line=.35), out)


def klasyka_grom(phase=0.0):
    """The bolt he waited for: one trunk out of the cloud that parts into three, one for every mast."""
    n = 96
    seed = 2 if phase < .5 else 31
    knee = (.03, -.42) if phase < .5 else (-.06, -.36)
    heat = bolt(n, jagged([(-.04, -1.02), (.09, -.74), knee], seed, .2), .13)
    ends = ((-.55, 1.0), (0, 1.0), (.55, 1.0))
    for k, (x, y) in enumerate(ends):
        way = jagged([knee, (knee[0] + (x - knee[0]) * .62 + .03, .1 + .06 * k), (x, y)], seed + 3 + k, .2)
        heat = np.maximum(heat, bolt(n, way, .1 if k == 1 else .088) ** .8)
        for j in (3, 9):  # twigs
            a = way[j]
            side = math.copysign(1, x or (j - 6))
            heat = np.maximum(heat, .8 * bolt(n, jagged([a, (a[0] + side * .15, a[1] + .16), (a[0] + side * .17, a[1] + .32)], seed + 20 + j + k, .24, 2), .035))
    heat = heat[:, 16:80]
    return paint(np.maximum(heat, blur(heat, 3) * .72), VOLT, 9)


# ---------------------------------------------------------------- 5 the night raven: he falls apart into feathers, and the moon goes out

# 0 and 1 the dark of his feathers, 2 and 3 their light, 4 an edge in moonlight, 5 and 6 his eyes, 7-9 the beak, 10 black
NIGHT = ((40, 32, 84), (58, 46, 124), (82, 68, 176), (112, 98, 226), (164, 156, 255), (96, 240, 236), (222, 255, 252), (104, 104, 124), (150, 150, 170), (62, 60, 80),
         (16, 12, 30))


def knife_feather():
    """A feather as sharp as a knife; its point is ahead, the light of the moon on its edge."""
    made = [box((7.5, 7.3, 0), (8.5, 8.7, 23), 4), box((5.6, 7.6, 2), (7.6, 8.4, 16), 1), box((8.4, 7.6, 2), (10.4, 8.4, 16), 2),
            box((5.1, 7.7, 5), (5.7, 8.3, 13), 5, glow=True), box((10.3, 7.7, 5), (10.9, 8.3, 13), 4)]
    return made + [box((6.4, 7.5, -3), (9.6, 8.5, 2.4), 3), box((7, 7.4, -6), (9, 8.6, -2.6), 5, glow=True), box((7.5, 7.5, -8), (8.5, 8.5, -5.6), 6, glow=True),
                   box((6.2, 7.6, 15.6), (9.8, 8.4, 18), 0)]


def little_raven():
    """A raven of shadow without his wings, which beat on their own; he flies ahead."""
    made = [box((5.4, 6, 3), (10.6, 10.4, 14), 1), box((5.8, 5.4, 4.4), (10.2, 6.2, 12.6), 0), box((5.2, 6.8, -2.6), (10.8, 12, 3.6), 2),
            box((6.2, 11.6, -1.6), (9.8, 12.8, 5), 3),
            box((6.7, 7.4, -6.4), (9.3, 9.6, -2.2), 7), box((7.2, 7, -9), (8.8, 8.8, -6), 8), box((6.2, 7.4, 13), (9.8, 9.2, 21), 0, ("x", 8)),
            box((5, 7.6, 17), (11, 8.6, 23.6), 1, ("x", 8))]
    for x in (4.8, 10.4):
        made.append(box((x, 9, -1.8), (x + .8, 10.8, .4), 5, glow=True))
    return made + [box((7.3, 10.8, -3), (8.7, 12.2, -2.4), 5, glow=True)]


def little_wing():
    """His right wing, hinged at the middle of the model."""
    made = [box((8, 7.4, 2.4), (17, 8.8, 6), 3), box((16.4, 7.6, 1), (25, 8.6, 4.4), 3)]
    for k in range(6):
        x = 8.4 + 2.9 * k
        long = (8, 9.4, 10.4, 11, 9.8, 7.4)[k]
        made.append(box((x, 7.5 + .12 * (k % 2), 4.6 - .5 * k), (x + 2.8, 8.2 + .12 * (k % 2), 4.6 + long - .5 * k), (1, 2)[k % 2]))
        made.append(box((x + .3, 7.45, 4 + long - .5 * k), (x + 2.5, 8.25, 5.4 + long - .5 * k), 4 if k % 2 else 0))
    return made


def great_raven():
    """The raven made of night, his head and breast: he stands on the lowest edge of his space and looks at whoever called him."""
    made = [box((-4, -16, 1), (20, 2, 13), 0), box((-2, 0, 2), (18, 9, 13.6), 1), box((1.6, 8, 3), (14.4, 25, 15), 1), box((2.6, 24, 4), (13.4, 27.6, 14), 2),
            box((4.4, 27, 5), (11.6, 29.6, 13), 3)]
    rng = np.random.default_rng(3)
    for row, (y, wide, z) in enumerate(((-10, 12, 13), (-4, 11, 13.4), (2, 9.6, 14), (7.4, 7.6, 14.8))):  # rows of feathers on his breast
        count = 7 - row
        for k in range(count):
            x = 8 - wide + 2 * wide * k / count
            made.append(box((x + .2, max(y - 5 - rng.uniform(0, 1.6), LOWEST), z - 1), (x + 2 * wide / count - .2, y + 2.4, z + .9 + .4 * (k % 2)), (1, 2, 1, 0)[(k + row) % 4],
                            ("x", -7), origin=(8, y + 2, z)))
    for side in (-1, 1):  # eyes under heavy brows
        x = 8 + side * 4
        made += [box((x - 2, 15.6, 14.4), (x + 2, 19.6, 15.8), 10), box((x - 1.5, 16, 15), (x + 1.5, 19, 16.3), 5, glow=True),
                 box((x - .5, 16.4, 15.4), (x + .7, 18, 16.7), 6, glow=True),
                 box((x - 3, 18.8, 13.6), (x + 3, 21.2, 17.4), 3, ("z", 20 * side), origin=(x, 20, 15)), box((x + side * 2.6 - 1.2, 10, 8), (x + side * 2.6 + 1.2, 20, 14.6), 2)]
    made += [box((5.2, 11.4, 14), (10.8, 16.4, 20), 7), box((5.8, 10.6, 19.4), (10.2, 15, 24), 8), box((6.4, 9.2, 23), (9.6, 13.4, 27), 7),
             box((7, 7.6, 25.6), (9, 11.4, 28.4), 9),
             box((5.8, 8.6, 14), (10.2, 10.8, 22), 9, ("x", 10), origin=(8, 10, 14))]  # the beak, a little open
    made += [box((6.6, 22.4, 14.4), (9.4, 25.2, 15.4), 5, ("z", 45), glow=True, origin=(8, 23.8, 15))]  # the mark on his forehead
    for k, (x, y, turn) in enumerate(((3, 27, 24), (8, 29, 0), (12, 27, -24))):  # ruffled feathers
        made.append(box((x - 1, y - 1, 6), (x + 1.4, y + 3, 9), 3, ("z", turn), origin=(x, y, 8)))
    return made


def great_wing():
    """His right wing, wide enough for all of them, hinged at the middle of the model: the arm goes up to the wrist and
    out, the feathers hang from it and spread towards the tip."""
    arm = spline(((7, 13), (13, 19.4), (20.4, 24.6), (27, 24), (31, 19.4)), closed=False, steps=4)
    made = []
    for k in range(11):
        t = k / 10
        x, y = arm[min(int(t * (len(arm) - 1) + .5), len(arm) - 1)]
        turn, long, wide = 4 + 36 * t ** 1.6, (17, 21, 25, 28.5, 31, 32.4, 32, 30, 26.6, 22.6, 18)[k], 3.5 - .8 * t
        z, foot = 7 + .8 * (k % 2), max(y - long, LOWEST)
        x = min(x, 32 - wide / 2)
        for y0, y1, half, patch in ((foot + 3, y, wide / 2, (0, 1, 2)[k % 3]), (foot + .8, foot + 3.4, wide / 2 - .5, (3, 4)[k % 2]),
                                    (max(foot - .8, LOWEST), foot + 1.2, wide / 2 - 1, 4)):
            made.append(box((x - half, y0, z), (x + half, y1, z + 1.5), patch, ("z", turn), origin=(x, y, z)))
        made.append(box((x - wide / 2 + .2, y - long * .42, z + .9), (x + wide / 2 - .2, y + .6, z + 2.2), (2, 3)[k % 2], ("z", turn * .8),
                        origin=(x, y, z)))  # the short ones on top
        if k % 3 == 1:  # stars in them
            for face_z in (z - .4, z + 1.9):
                made.append(box((x - .8, y - long * .6, face_z), (x + .8, y - long * .6 + 1.6, face_z + .4), 6, ("z", turn), glow=True, origin=(x, y, z)))
    return made + limb(((6.6, 12.6), (13, 19.4), (20.4, 24.6), (27, 24), (31, 19)), (6, 3.4), (3, 2), at=8, flat=.9, steps=4)


def klasyka_zacmienie():
    """The moon that has gone out: black, with cold light breaking out all around it."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / TURN % 1
    fringe = np.zeros((n, n))
    for k, (count, seed) in enumerate(((9, 3), (17, 8), (31, 5))):
        table = np.random.default_rng(seed).random(count)
        at = a * count
        low = np.floor(at).astype(int) % count
        f = at - np.floor(at)
        f = f * f * (3 - 2 * f)
        fringe = fringe + (table[low] * (1 - f) + table[(low + 1) % count] * f) * (.5, .32, .18)[k]
    ring = .6
    reach = ring + .12 + .27 * fringe
    light = np.where(r > ring, np.clip(1 - (r - ring) / (reach - ring), 0, 1) ** 1.25, 0)
    ramp = ((0, 52, 34, 140, 0), (.14, 66, 48, 176, .6), (.36, 98, 92, 236, .9), (.62, 120, 206, 255, 1), (.84, 206, 250, 255, 1), (1, 255, 255, 255, 1))
    out = paint(light, ramp, 9)
    craters = fbm((n, n), (7, 7), 12)
    disc = np.where(craters > .56, 1.0, np.where(craters > .42, .72, .5))[..., None] * np.array((40, 32, 78)) / 255
    face_ = np.concatenate([disc, np.ones((n, n, 1))], axis=-1)
    face_[..., 3] = r <= ring
    out = over(face_, out)
    edge = (r > ring - .035) & (r < ring + .03)
    out = over(tone(edge, (226, 252, 255)), out)
    flash = np.maximum(1 - np.hypot(u - .44, v + .44) / .17, 0)  # the last light of it
    return over(tone(bands(np.clip(flash * 1.7, 0, 1), 5), (255, 255, 255)), out)


# ---------------------------------------------------------------- 6 the keeper of the springs: a bowl of water that blossoms

SPRING = ((0, 6, 84, 128, 0), (.1, 8, 96, 146, .88), (.3, 18, 150, 190, .9), (.52, 66, 214, 232, .92), (.72, 150, 246, 250, .96), (.88, 226, 255, 255, 1), (1, 255, 255, 255, 1))
CORAL, BLUSH = (255, 128, 160), (255, 200, 214)
# 0 clear water, 1 its shade, 2 its light, 3 foam, 4 coral, 5 blush, 6 gold, 7 a glow inside, 8 deep water
WELL = ((92, 226, 240, .72), (30, 164, 204, .8), (176, 250, 252, .86), (255, 255, 255), CORAL, BLUSH, (242, 190, 84), (206, 255, 252), (16, 112, 160, .86))


def klasyka_struga():
    """Water thrown out of her bowl, a piece of its way; pearls swim in it."""
    w, h = 32, 64
    u, v = plane(w, h)
    t = (v + 1) / 2
    side = u - .16 * np.sin(TURN * t)
    wide = .5 + .1 * np.sin(TURN * (t * 2 + .2))
    d = np.abs(side) / wide
    lanes = noise((h, w), (4, 9), 7)
    heat = np.where(d < 1, .5 + .34 * (lanes - .4) + .5 * (np.abs(side + .16) < .07), 0)
    heat = np.where((d > .8) & (d < 1), .95, heat)
    rng = random.Random(6)
    out = paint(heat, SPRING, 9)
    for _ in range(9):  # drops beside it
        x, y, r = rng.choice((-1, 1)) * rng.uniform(.66, .9), rng.uniform(-.95, .95), rng.uniform(.05, .1)
        out = over(out, tone(np.hypot(u - x, (v - y) * 2) < r, (190, 252, 255)))
    for x, y in ((.12, -.6), (-.16, .1), (.1, .62)):
        out = over(tone(np.hypot(u - x, (v - y) * 2) < .19, CORAL), out)
        out = over(tone(np.hypot(u - x + .05, (v - y) * 2 + .06) < .08, (255, 236, 240)), out)
    return out


def klasyka_platek():
    """A petal of water: a rim of foam, veins that shine, a tip that blushes."""
    w, h = 32, 64
    u, v = plane(w, h)
    up = (1 - v) / 2
    wide = .94 * np.clip(np.sin(np.pi * np.clip(up, 0, 1) ** .82), 0, 1) ** .7 * (1 - .16 * up) + .1 * (up < .12)
    d = np.abs(u) / np.maximum(wide, 1e-3)
    inside = (d < 1) & (up < .985)
    vein = np.minimum(np.abs(u), np.abs(np.abs(u) - wide * (.5 + .12 * np.sin(up * 5)))) < .05
    grain = fbm((h, w), (9, 5), 14)
    heat = np.where(inside, .46 + .24 * up + .16 * (grain - .5) + .3 * vein, 0)
    heat = np.where(inside & (d > .8), 1, np.where(inside & (d > .66), .86, heat))
    out = paint(heat, SPRING, 10)
    blush = inside & (d <= .8) & (up > .62 + .06 * np.cos(u * 6))
    mix = np.clip((up - .6) * 2.4, 0, .82)[..., None]
    out[..., :3] = np.where(blush[..., None], out[..., :3] * (1 - mix) + np.array(CORAL) / 255 * mix, out[..., :3])
    out[..., 3] = np.where(inside & (d <= .66) & ~vein, .86, out[..., 3])
    return out


def petal(wide=11.0):
    """A petal that starts in the middle of the model and climbs ahead, half steep. The game takes the light of a face
    from the axis next to it: with a sheet for each side, one a little flatter and one a little steeper than the
    diagonal, the inside counts as facing up and the outside as facing ahead, so both shine."""
    made = []
    for side, angle in (("up", 44.6), ("down", 45.4)):
        sheet = sheet_of("t", "y", 8 - wide / 2, 8 + wide / 2, -16, 8, turn=("x", angle))
        sheet["faces"] = {side: sheet["faces"][side]}
        made.append(sheet)
    return made


def klasyka_fontanna(phase=0.0):
    """The spring that breaks out of the ground: a jet that opens at its top and falls down on both sides."""
    deep, water, light, foam, shade = (16, 128, 178), (44, 190, 218), (134, 242, 248), (255, 255, 255), (202, 244, 250)
    rng = random.Random(3 if phase < .5 else 8)
    sway = .03 if phase < .5 else -.03
    parts = [(deep, (0, 1.36, .97, .13))]
    strands = []
    for side in (-1, 1):
        for far, top, wide, colour in ((.84, -1.3, (.3, .13), deep), (.62, -1.36, (.28, .12), water), (.36, -1.3, (.22, .1), light)):
            way = [(0, -.95), (side * far * .42, top), (side * (far * .8 + sway), -.86), (side * (far - sway), -.1), (side * (far + .04), .7), (side * (far + .05), 1.32)]
            parts.append((colour, way, wide))
            strands.append(way)
    parts += [(water, [(0, 1.36), (sway, .3), (0, -1.05)], (.52, .34)), (light, [(-.05, 1.3), (sway - .05, .3), (-.04, -1.0)], (.24, .16))]
    for way in strands + [[(.13, 1.2), (.12, 0), (.1, -.9)], [(-.05, 1.3), (sway - .05, .3), (-.04, -1.1)]]:  # light that runs along the water
        line = spline(way, closed=False)
        for k in range(3):
            at = int((k + .1 + phase) / 3 % 1 * len(line) * .9)
            piece = line[at:at + 7:3]
            if len(piece) > 1:
                parts.append((foam, piece, (.07, .04)))
    for x, y, r in ((0, -1.24, .2), (-.2, -1.2, .13), (.21, -1.21, .14), (.06, -1.36, .11), (-.1, -1.35, .1)):
        parts.append((foam if r > .12 else shade, (x + sway, y, r, r * .8)))
    for k in range(13):  # the foam it falls into
        x = -.88 + 1.76 * k / 12
        r = rng.uniform(.12, .19) + (.05 if abs(x) < .3 or abs(x) > .7 else 0)
        parts.append((foam if k % 2 else shade, (x, 1.36 - r * .3, r, r * .9)))
    for k in range(14):  # drops and pearls in the air
        x, y, r = rng.uniform(-.93, .93), rng.uniform(-1.3, .7), rng.uniform(.035, .06)
        parts.append((CORAL if k % 3 == 0 else shade, (x, y, r, r * 1.2)))
    return drawn(64, parts, h=96, glow=(foam, CORAL), light=.2, line=.42)


def water_bell():
    """A drop that rings: a little bell of clear water with a pearl for a clapper. It hangs from the middle of the model."""
    return [box((7.4, 7, 7.4), (8.6, 9, 8.6), 6), box((6.4, 5.4, 6.4), (9.6, 7.4, 9.6), 2), box((5.4, 1.8, 5.4), (10.6, 5.8, 10.6), 0), box((4.4, .2, 4.4), (11.6, 2.2, 11.6), 2),
            box((4, -.8, 4), (12, .4, 12), 3), box((6.8, -2.4, 6.8), (9.2, 0, 9.2), 4), box((5.2, 3, 5), (6.4, 5.6, 5.5), 3)]


def flower_heart():
    """The middle of the flower: a pearl on a ring of golden stamens."""
    made = [box((5, 8, 5), (11, 12.6, 11), 7, ("y", 45), glow=True), box((5.6, 12, 5.6), (10.4, 14.4, 10.4), 5), box((4, 7, 4), (12, 9.4, 12), 5)]
    for x, z in ((2.6, 8), (13.4, 8), (8, 2.6), (8, 13.4), (4.2, 4.2), (11.8, 4.2), (4.2, 11.8), (11.8, 11.8)):
        lean = ("z", 16 if x < 7 else -16) if abs(x - 8) > .1 else ("x", -16 if z < 8 else 16)
        made += [box((x - .5, 7, z - .5), (x + .5, 14, z + .5), 5, lean, origin=(x, 7, z)), box((x - 1, 13.4, z - 1), (x + 1, 15.4, z + 1), 6, lean, origin=(x, 7, z))]
    return made


# ---------------------------------------------------------------- 7 the djinn: three wishes, all of them made of sand

# 0-3 sand from light to dark, 4 and 5 gold, 6 and 7 his eyes and stones, 8 cloth, 9 its shade, 10 the dark of a mouth, 11 brows and beard, 12 and 13 skin, 14 a gap in the shade
DUNES = ((250, 226, 156), (238, 204, 124), (212, 170, 92), (170, 128, 66), (240, 184, 58), (255, 228, 128), (60, 226, 206), (206, 255, 246), (250, 246, 234), (218, 206, 184),
         (54, 34, 30), (112, 74, 44), (228, 178, 104), (246, 204, 134), (116, 82, 44))


def sand_fist():
    """A clenched fist of sand, its knuckles ahead and its fingers folded on the right, where one sees them when it comes
    from the left. A golden bracelet; the arm behind it falls apart into grains."""
    made = [box((1.6, .6, -2), (13, 15.4, 12), 1), box((.2, 1.6, -3), (2.4, 14.4, 10.4), 2), box((2, .5, -8.4), (15, 15.5, 2), 14), box((3, 2, 11), (12.4, 14, 15), 2)]
    for k in range(4):  # four fingers, each bent twice, with a dark gap between them
        y, short = k * 4, (1.4, .4, 0, .8)[k]
        made += [box((1, y + .3, -9.6 + short), (13.4, y + 3.7, -2), (1, 0)[k % 2]), box((.4, y + .7, -8.6 + short), (4, y + 3.3, -4), 0),
                 box((12.6, y + .3, -9 + short), (17, y + 3.7, 2.4 - short), (0, 13)[k % 2])]
    made += [box((8.6, 13.6, .6), (17, 18.4, 9.6), 13, ("x", -14), origin=(13, 15, 6)), box((15.4, 6.4, -2.6), (19.6, 15.8, 2.4), 0, ("x", 24), origin=(17, 14, 1)),
             box((17.6, 6.8, -2), (20, 9.8, 1.6), 5, ("x", 24), origin=(17, 14, 1))]  # the thumb over them, and its nail
    made += [box((1, .4, 13.6), (14.6, 15.6, 18.4), 4), box((.5, 0, 14.9), (15.1, 16, 17.1), 5), box((14, 5, 13.9), (16.4, 11, 18.1), 6, glow=True),
             box((5, 15, 13.9), (10.6, 17.2, 18.1), 6, glow=True)]
    rng = np.random.default_rng(6)
    for k in range(18):  # the arm
        z, half = 18 + k * .7, 5.6 - k * .14
        a, size = k * 2.4, 3.3 - k * .1
        x, y = 7.6 + math.cos(a) * half * .7, 8 + math.sin(a) * half * .7
        made.append(box((x - size, y - size, min(z, 29)), (x + size, y + size, min(z + rng.uniform(1.6, 3), 32)), int(rng.integers(0, 4))))
    return made


def magic_lamp():
    """The lamp he lives in, its spout to the right. It stands on the middle of the model."""
    return [box((5, 8, 5), (11, 9.2, 11), 5), box((6.4, 9, 6.4), (9.6, 10.4, 9.6), 4), box((3, 10.2, 4), (13, 13.6, 12), 4), box((4.2, 13.4, 5), (11.8, 14.8, 11), 5),
            box((5.6, 14.6, 6), (10.4, 16, 10), 4),
            box((7.2, 15.8, 7.2), (8.8, 17.6, 8.8), 6, glow=True), box((12, 11.4, 6.4), (17, 13.6, 9.6), 4, ("z", 24), origin=(12.4, 12, 8)),
            box((16, 13.6, 6.8), (19, 15.6, 9.2), 5, ("z", 40), origin=(16.4, 14, 8)),
            box((-1.6, 14, 7.2), (3.6, 15.4, 8.8), 5), box((-2, 10.4, 7.2), (-.6, 15.2, 8.8), 4), box((-1.6, 10.2, 7.2), (3.4, 11.6, 8.8), 4),
            box((6.6, 11, 11.6), (9.4, 13, 12.4), 6, glow=True)]


def funnel(strands=3, turns=1.9, foot=1.6, top=13.0, steps=26, low=-16.0, high=31.0):
    """A whirl of sand that one can walk around: strands of boxes that wind up from a point into a wide mouth. It turns
    to the right when it is spun."""
    made = []
    for strand in range(strands):
        for k in range(steps):
            t = k / (steps - 1)
            a = TURN * (strand / strands + turns * t)
            r = foot + (top - foot) * t ** 1.35
            x, z, y = 8 + math.cos(a) * r, 8 + math.sin(a) * r, low + (high - low - 3) * t
            long, tall, deep = 1.6 + r * .42, 1.5 + 1.5 * t, .8 + .7 * t
            angle = (-math.degrees(a) + 90) % 180 - 90
            if abs(angle) > 45:  # the other side of the box is the long one
                angle, long, deep = angle - math.copysign(90, angle), deep, long
            made.append(box((max(x - deep, LOWEST), y, max(z - long, LOWEST)), (min(x + deep, HIGHEST), min(y + tall, HIGHEST), min(z + long, HIGHEST)),
                            (0, 1, 2, 1, 3)[(k + strand * 2) % 5], ("y", round(angle, 2)), origin=(x, y, z)))
    return made


def djinn(blows=False):
    """His face, as large as a house and made of sand: narrow eyes, a moustache with curls, a turban with a stone. His
    neck is a whirl. With `blows` his cheeks are full of wind and his mouth is round. He looks at whoever called him."""
    made = funnel(3, 1.1, 1.4, 7.4, 14, -16, 3)
    made += [box((-1, 0, 1), (17, 19, 15), 12), box((0, -3, 2.4), (16, 1, 14.6), 13), box((2.4, -5.4, 4), (13.6, -2.4, 14), 12), box((-3, 7, 5), (-.6, 13, 10), 2),
             box((16.6, 7, 5), (19, 13, 10), 2),
             box((-3.2, 5, 6.4), (-1.4, 7.4, 9), 5), box((17.4, 5, 6.4), (19.2, 7.4, 9), 5)]
    for side in (-1, 1):  # eyes and brows
        x = 8 + side * 4.4
        made += [box((x - 3, 11, 14.6), (x + 3, 14.2, 15.4), 10), box((x - 2.6, 11.7, 14.8), (x + 2.6, 13.3, 15.9), 6, ("z", 9 * side), glow=True, origin=(x, 12.5, 15)),
                 box((x - .8, 11.6, 15), (x + .8, 13.4, 16.1), 7, ("z", 9 * side), glow=True, origin=(x, 12.5, 15)),
                 box((x - 3.6, 14.6, 14), (x + 3.6, 16.8, 17), 11, ("z", 17 * side), origin=(x, 15.6, 15))]
    made += [box((6.2, 6, 14.4), (9.8, 13.4, 18), 13, ("x", 8), origin=(8, 13, 15)), box((5.2, 5.6, 14.6), (10.8, 8, 18.4), 12)]  # the nose
    if blows:
        for side in (-1, 1):
            x = 8 + side * 7.4
            made += [box((x - 4, -1, 9), (x + 4, 7.6, 17.6), 13), box((x - 3, .2, 17), (x + 3, 6.4, 18.8), 0)]
        made += [box((4.4, -1.4, 14.6), (11.6, 5, 19), 12), box((5.6, -.4, 18.4), (10.4, 4, 19.6), 10)]
    else:
        made += [box((4, .6, 14.6), (12, 2.6, 16), 10), box((4.8, 1.8, 15.4), (11.2, 2.8, 16.2), 8)]
    for side in (-1, 1):  # the moustache, up on both sides
        x, y = 8 + side * 1, 4.8 if not blows else 5.8
        made += limb(((x, y), (x + side * 5, y - 1.2), (x + side * 9, y + .6), (x + side * 10, y + 4)), (2.8, 1.2), 11, at=17 if not blows else 19.2, steps=2)
    made += [box((6, -9, 11), (10, -4, 15), 11), box((6.8, -12.4, 11.8), (9.2, -8.6, 14.6), 11), box((6.4, -6.8, 10.8), (9.6, -5.6, 15.4), 5)]  # the beard, held by a ring
    for y, half, patch in ((18, 11.4, 8), (21, 12.2, 9), (24, 11.4, 8), (27, 8.8, 9)):  # the turban
        made.append(box((8 - half, y, 8 - half * .86), (8 + half, y + 3.4, 8 + half * .86), patch, ("y", 4 if patch == 8 else -4)))
    made += [box((4.4, 29.8, 4.6), (11.6, 32, 11.4), 4), box((-3.8, 17.4, -1.8), (19.8, 19, 17.8), 5)]
    made += [box((4.8, 19.4, 17.4), (11.2, 27, 19.6), 4, ("z", 0)), box((6, 20.6, 18.6), (10, 25.6, 20.6), 6, glow=True)]
    for k, (y, wide) in enumerate(((26.4, 1.2), (28.4, 1.8), (30.2, 1.4))):  # a plume over the stone
        made.append(box((8 - wide, y, 17.8 + .3 * k), (8 + wide, min(y + 2.4, 32), 19 + .3 * k), 7 if k == 1 else 6, glow=True))
    return made


def coin():
    """A coin from his treasure."""
    return [box((3, 5, 7.2), (13, 11, 8.8), 4), box((5, 3, 7.2), (11, 13, 8.8), 4), box((4, 4, 7.25), (12, 12, 8.75), 4), box((5.4, 5.4, 6.9), (10.6, 10.6, 9.1), 5),
            box((7.2, 6.2, 6.7), (8.8, 9.8, 9.3), 3)]


def klasyka_lotne_piaski():
    """Quicksand: the ground turns and pulls everything to its middle."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / TURN
    lanes = (a * 5 + 1.5 * r ** .6 + .12 * noise((n, n), (6, 6), 4)) % 1
    grain = noise((n, n), (24, 24), 8)
    heat = .5 + .34 * np.sin(TURN * lanes) + .22 * (grain - .5) - .42 * soft(.36 - r, 0, .3)
    heat = np.where(r < .95 - .06 * noise((n, n), (7, 7), 3), np.clip(heat, .12, 1), 0)
    ramp = ((0, 120, 84, 44, 0), (.1, 124, 88, 46, .96), (.3, 170, 128, 66, .98), (.52, 214, 172, 94, 1), (.74, 240, 208, 130, 1), (1, 255, 238, 180, 1))
    return paint(heat, ramp, 8)


def klasyka_podmuch(phase=0.0):
    """The breath of the djinn: it leaves his mouth on the left, spreads to the right, and its streams curl."""
    n = 64
    u, v = grid(n)
    up = (1 - v) / 2
    wide = .09 + .74 * up ** .8
    d = np.hypot(u / wide, soft(up - .62, 0, .36)) + .34 * (noise((n, n), (7, 6), 4, phase) - .5) * soft(up, .1, .5)
    heat = np.where(d < 1, .2 + .34 * noise((n, n), (4, 13), 6, phase) + .16 * (1 - d), 0)
    for k, (end, far, bend, size) in enumerate(((-.6, -.3, -1, .17), (.02, -.62, 1, .2), (.62, -.4, 1, .16))):  # three streams with a curl at the end
        far += .05 * math.sin(TURN * (phase + k / 3))
        way = [(end * .12, .98), (end * .4, .55), (end * .8, .12), (end, far + .2)]
        for turn in range(9):
            a, r = turn * .72, size * (1 - turn / 12)
            way.append((end + bend * (size - math.cos(a) * r), far - math.sin(a) * r))
        way = spline(way, closed=False, steps=6)

        def stream(draw, at, unit, way=way):
            for i, (x, y) in enumerate(way):
                half = (.018 + .034 * math.sin(math.pi * min(i / len(way) * 1.2, 1))) * unit
                a, b = at(x, y)
                draw.ellipse((a - half, b - half, a + half, b + half), fill=255)
            draw.line([at(x, y) for x, y in way], fill=255, width=int(.035 * unit))
        line = pen(n, stream)
        heat = np.where(blur(line, .03) > .12, np.maximum(heat, .34), heat)
        heat = np.where(line > .4, .7 + .3 * line, heat)
    ramp = ((0, 150, 110, 58, 0), (.1, 168, 124, 64, .7), (.3, 214, 170, 94, .84), (.55, 246, 216, 142, .95), (.8, 255, 240, 190, 1), (1, 255, 252, 232, 1))
    return np.rot90(paint(np.clip(heat, 0, 1), ramp, 8), -1)  # drawn upwards, blown to the right


# ---------------------------------------------------------------- 8 the daughter of the sun: she dances, and the sun joins in

# 0-2 gold from light to dark, 3 and 4 red, 5 orange, 6 her skin, 7 her hair, 8 and 9 light, 10 cheeks, 11 ink, 12 and 13 a ray one can look through, 14 and 15 the face of the sun
DANCE = ((255, 206, 66), (255, 236, 140), (206, 128, 26), (216, 44, 40), (150, 24, 36), (250, 134, 32), (250, 222, 180), (88, 22, 32), (255, 252, 226), (255, 232, 120),
         (244, 130, 96),
         (44, 20, 26), (255, 214, 80, .5), (255, 240, 170, .8), (255, 196, 52), (255, 220, 96))


def spoke(angle, inner, outer, half, z0, z1, patch, centre=(8, 8), glow=False, texture="s"):
    """A box that points away from `centre` like the hand of a clock seen from the front (+z): 0 up, 90 to the right."""
    quarters = round(angle / 90)
    lean, side, (x, y) = angle - 90 * quarters, quarters % 4, centre
    frm, to = ((x - half, y + inner), (x + half, y + outer)) if side == 0 else ((x + inner, y - half), (x + outer, y + half)) if side == 1 else (
        (x - half, y - outer), (x + half, y - inner)) if side == 2 else ((x - outer, y - half), (x - inner, y + half))
    return box((*frm, z0), (*to, z1), patch, ("z", round(-lean, 2)), glow, texture, (x, y, (z0 + z1) / 2))


def disc(radius, z0, z1, patches, centre=(8, 8), step=2.0, glow=False, above=-99.0):
    """A round plate of rows, its `patches` from top to bottom; only what is higher than `above`."""
    rows, made = int(math.ceil(radius / step)) * 2, []
    for k in range(rows):
        low = -radius + 2 * radius * k / rows
        middle = low + radius / rows
        if middle >= above:
            wide = math.sqrt(max(radius ** 2 - middle ** 2, 1))
            made.append(box((centre[0] - wide, centre[1] + low, z0), (centre[0] + wide, centre[1] + low + 2 * radius / rows, z1),
                            patches[int((rows - 1 - k) / rows * len(patches))], None, glow))
    return made


def quarter(elements):
    """The same boxes after a quarter turn: what looked back (+z) now looks to the right (+x)."""
    sides = {"south": "east", "east": "north", "north": "west", "west": "south"}
    made = []
    for e in elements:
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        one = dict(e, **{"from": [z0, y0, round(16 - x1, 3)], "to": [z1, y1, round(16 - x0, 3)]}, faces={sides.get(k, k): f for k, f in e["faces"].items()})
        if "rotation" in e:
            r = e["rotation"]
            x, y, z = r["origin"]
            one["rotation"] = dict(r, axis={"z": "x", "x": "z", "y": "y"}[r["axis"]], angle=-r["angle"] if r["axis"] == "x" else r["angle"], origin=[z, y, round(16 - x, 3)])
        made.append(one)
    return made


def hand_fan(blades=9, spread=152, centre=(8, 2.6), long=13.0):
    """Her fan, red and golden stripes with a golden edge, open and seen from the front."""
    made, gap = [], spread / (blades - 1)
    for k in range(blades):
        a, z, red = -spread / 2 + gap * k, 8 + (.5 if k % 2 else -.2), k % 2 == 0
        for t0, t1, patch in ((.12, .5, 4 if red else 2), (.46, .86, 3 if red else 0), (.82, 1, 0 if red else 1)):
            made.append(spoke(a, long * t0, long * t1, max(long * (t0 + t1) / 2 * math.radians(gap) * .56, .5), z - .7, z + .7, patch, centre))
    return made + [box((centre[0] - 1.6, centre[1] - 1.6, 6.7), (centre[0] + 1.6, centre[1] + 1.6, 9.5), 1, ("z", 45), origin=(*centre, 8)),
                   box((7.5, centre[1] - 5.4, 7.5), (8.5, centre[1] - 1, 8.5), 3),
                   box((7, centre[1] - 6.6, 7), (9, centre[1] - 4.8, 9), 0)]


def sun_fan(blades=15, centre=(8, -13)):
    """Half a sun made of her fan: fifteen folds out of a glowing half disc, flames at their ends, a band of gold across."""
    made, gap = disc(6.4, 5.4, 10.8, (9, 14), centre, 1.6, True, 0) + disc(8, 6, 10, (2, 2), centre, 2, above=0), 180 / (blades - 1)
    for k in range(blades):
        a, red = -90 + gap * k, k % 2 == 0
        z, wide = 8 + (.7 if red else -.7), math.radians(gap) * .55
        for t0, t1, patch in ((7, 12.4, 4 if red else 2), (12, 17.4, 3 if red else 0), (18.4, 21.4, 3 if red else 14)):
            made.append(spoke(a, t0, t1, (t0 + t1) / 2 * wide, z - 1.1, z + 1.1, patch, centre))
        made += [spoke(a, 17, 18.8, 18 * wide, z - 1.5, z + 1.5, 1, centre), spoke(a, 21, 23.4, 1.9, z - .8, z + .8, 0 if red else 5, centre, not red)]
    return made


def sun_face(winks=False):
    """The sun itself, a golden mask with the smile and the stone of the dancer. With `winks` it closes one eye."""
    made = disc(12, 5.4, 9, (2, 2, 2), step=1.8) + disc(11, 6, 11, (1, 15, 14, 14, 0), step=1.7)
    for x, shut in ((3.6, False), (12.4, winks)):  # brows and eyes
        made.append(box((x - 2.6, 13.2, 10.8), (x + 2.6, 14.4, 12.4), 2, ("z", 12 if x < 8 else -12), origin=(x, 13.8, 11.6)))
        if shut:
            made += [box((x - 1.6, 9.8, 10.8), (x + 1.6, 11, 12.2), 11), box((x - 2.8, 8.8, 10.8), (x - 1.2, 10.2, 12.2), 11),
                     box((x + 1.2, 8.8, 10.8), (x + 2.8, 10.2, 12.2), 11)]
        else:
            made += [box((x - 2, 7.4, 10.8), (x + 2, 12.4, 11.6), 8), box((x - 1.3, 7.4, 11.2), (x + 1.3, 12, 12), 11), box((x - .9, 8.2, 11.6), (x + .5, 9.6, 12.3), 5),
                     box((x - 1.2, 10.4, 11.6), (x, 11.6, 12.4), 8, glow=True)]
        side = -1 if x < 8 else 1
        made.append(box((8 + side * 5.6 - 1.7, 4, 10.6), (8 + side * 5.6 + 1.7, 5.8, 11.5), 10))
    made += [box((7.2, 6.4, 10.8), (8.8, 9, 12.6), 1), box((4.8, 2, 10.8), (11.2, 4, 11.7), 11), box((5.8, .8, 10.8), (10.2, 2.6, 11.7), 4),
             box((5.4, 3.2, 11), (10.6, 4.1, 12), 8), box((6.6, .9, 11), (9.4, 1.9, 12), 10),
             box((3.8, 3.4, 10.8), (5.2, 4.8, 11.8), 11), box((10.8, 3.4, 10.8), (12.2, 4.8, 11.8), 11)]  # nose and a wide smile
    return made + [box((6, 14.4, 10.4), (10, 18.4, 12.6), 0, ("z", 45), origin=(8, 16.4, 11)), box((6.9, 15.3, 11.6), (9.1, 17.5, 13.2), 3, ("z", 45), True,
                                                                                                   origin=(8, 16.4, 12))]


def sun_rays():
    """The wreath of the sun, long golden flames and short red ones. It turns behind the face."""
    made = []
    for k in range(16):
        a, long = k * 22.5, k % 2 == 0
        reach, warm = 23.6 if long else 18.6, (0, 1, 9) if long else (3, 5, 0)
        for t0, t1, half, patch in ((0, .4, 3, warm[0]), (.34, .72, 2.2, warm[1]), (.66, 1, 1.2, warm[2])):
            made.append(spoke(a + 5 * t0, 10.5 + (reach - 10.5) * t0, 10.5 + (reach - 10.5) * t1, half, 7 - .4 * long, 8.6 - .4 * long, patch, glow=patch == 9))
    return made


def ribbon_of_gold():
    """A piece of the ribbon that her fan pulls along."""
    return [box((5.4, 7.7, 0), (10.6, 8.3, 16), 3), box((4, 7.5, 0), (5.8, 8.5, 16), 0), box((10.2, 7.5, 0), (12, 8.5, 16), 0)]


def sunbeam():
    """A broad ray along the way ahead: two veils of gold around a white core."""
    return [box((6.4, 6.4, 0), (9.6, 9.6, 16), 8, glow=True), box((4.4, 4.4, 0), (11.6, 11.6, 16), 13, glow=True), box((2, 2, 0), (14, 14, 16), 12, glow=True)]


def klasyka_mozaika():
    """A sun laid in red and golden tiles, for the ground under her pirouette."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(u, -v) / TURN) % 1
    out = np.zeros((n, n, 4))

    def lay(where, colour, edge=.72):
        rim = where & ~(np.roll(where, 1, 0) & np.roll(where, -1, 0) & np.roll(where, 1, 1) & np.roll(where, -1, 1))
        for mask, light in ((where, 1), (rim, edge)):
            out[mask, :3], out[mask, 3] = np.array(colour) / 255 * light, 1
    lay((r < .97) & (r > .86), DANCE[2])
    lay((r < .95) & (r > .88), DANCE[0], 1)
    for k in range(32):  # pearls on the rim
        x, y = math.sin(TURN * k / 32) * .915, -math.cos(TURN * k / 32) * .915
        lay(np.hypot(u - x, v - y) < .028, DANCE[8] if k % 2 else DANCE[3], 1)
    for shift, reach, wide, colour in ((.5, .84, .42, DANCE[3]), (0, .84, .3, DANCE[0])):  # sixteen flames
        t = np.clip((r - .34) / (reach - .34), 0, 1)
        near = np.abs((a * 8 + shift + .16 * t) % 1 - .5) * 2
        lay((r > .34) & (r < reach) & (near < wide * 2 * (1 - t) ** .7), colour)
        lay((r > .4) & (r < reach - .16) & (near < wide * .8 * (1 - t) ** .9), DANCE[5] if shift else DANCE[1], 1)
    lay(r < .36, DANCE[4])
    lay(r < .32, DANCE[14])
    lay((r < .25) & (r > .2), DANCE[3], 1)
    lay(r < .13, DANCE[8], 1)
    out[..., :3] *= (1 + .1 * (noise((n, n), (24, 24), 6) - .5))[..., None]
    return np.clip(out, 0, 1)


# ---------------------------------------------------------------- 9 the lord of thunder: an old king in a rage, and the sky obeys

# 0-2 gold and white light, 3 royal blue, 4 indigo, 5 sky, 6-9 a storm cloud from its top to its belly, 10 violet, 11 light, 12 amber
WRATH = ((255, 214, 90), (255, 246, 190), (255, 255, 246), (58, 76, 220), (38, 36, 112), (105, 202, 255), (164, 172, 218), (108, 112, 170), (66, 66, 116), (40, 38, 80),
         (124, 92, 226), (255, 210, 66),
         (232, 164, 40))


def thunderbolt():
    """Lightning as heavy as an anvil: three thick strokes, golden in a blue rim. It stands on its tip."""
    made = []
    for x, y, half, long in ((9.6, 22.6, 4, 9.2), (9.2, 7.2, 3.1, 8.6), (9.4, -4.6, 2.2, 6), (7.4, -12.4, 1.1, 3.4)):
        turn, middle = ("z", -22.4), (x, y, 8)
        for grow, deep, patch, glow in ((1.4, 1.9, 3, False), (0, 2.5, 11, True), (-.64 * half, 2.8, 2, True)):
            made.append(box((x - half - grow, max(y - long - grow * .6, LOWEST), 8 - deep), (x + half + grow, min(y + long + grow * .6, HIGHEST), 8 + deep), patch, turn, glow,
                            origin=middle))
    return made


def storm_cloud():
    """A heavy cloud, light on its top and dark below."""
    return [box((a, b, c), (d, e, f), patch) for a, b, c, d, e, f, patch in (
        (-9, 2, 0, 25, 9, 16, 8), (-15, 5, 3, -2, 12.6, 13, 7), (18, 4.6, 2, 31, 12, 14, 7), (-7, 7, -3, 8, 15, 15, 7), (6, 7.4, 1, 21, 17, 19, 6), (-3, 13, 2, 12, 20.4, 12, 6),
                                                                             (-5, -1.4, 3, 19, 3, 13, 9),
        (9, 1, -4, 22, 10, 4, 8), (-12, 1.4, 9, 2, 8.6, 18, 8))]


def thunder_ball():
    """A whole storm pressed into one ball: clods of cloud around a light that wants out."""
    made = []
    for k in range(5):  # the light
        low = -10 + 4 * k
        wide = math.sqrt(max(100 - (low + 2) ** 2, 9)) * .84
        made += [box((8 - wide, 8 + low, 8 - wide), (8 + wide, 12 + low, 8 + wide), 11 if k % 2 else 1, None, True),
                 box((8 - wide, 8.2 + low, 8 - wide), (8 + wide, 11.8 + low, 8 + wide), 11, ("y", 45), True)]
    rng = np.random.default_rng(3)
    for k in range(38):  # the clods
        y = 1 - 2 * (k + .5) / 38
        a, flat_ = k * 2.39996, math.sqrt(1 - y * y)
        x, y, z = (8 + 11.6 * c for c in (math.cos(a) * flat_, y, math.sin(a) * flat_))
        size = rng.uniform(2.2, 3.3)
        made.append(box((x - size, y - size, z - size), (x + size, y + size, z + size), (8, 9, 4, 7, 9, 10)[k % 6], ("xyz"[k % 3], float(rng.choice([-22.5, 0, 22.5]))),
                        origin=(x, y, z)))
    return made


def klasyka_gniew_ziemi():
    """What his wrath leaves on the ground: lightning burnt into it from the middle outwards, gold in blue."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u, v)

    def draw(d, at, unit):
        rng = random.Random(9)
        for k in range(9):
            a, far = TURN * (k + rng.uniform(-.12, .12)) / 9, (.97, .74, .88)[k % 3]
            way = jagged([(0, 0), (math.cos(a) * far, math.sin(a) * far)], 40 + k, .26, 3)
            for i, (p, q) in enumerate(zip(way, way[1:])):
                d.line((*at(*p), *at(*q)), fill=255, width=max(int(unit * .085 * (1 - i / len(way)) + 3), 3))
            for i in (len(way) // 3, len(way) * 2 // 3):  # side branches
                x, y = way[i]
                b = a + rng.choice((-1, 1)) * rng.uniform(.5, 1)
                twig = jagged([(x, y), (x + math.cos(b) * .28, y + math.sin(b) * .28)], 90 + k + i, .25, 2)
                for p, q in zip(twig, twig[1:]):
                    d.line((*at(*p), *at(*q)), fill=220, width=max(int(unit * .024), 1))
    line = pen(n, draw)
    glow = blur(line, 2.2)
    heat = np.maximum(np.clip(glow * 1.5, 0, .46), np.where(line > .3, .52 + .2 * line + .34 * soft(.62 - r, 0, .6), 0))
    heat = np.maximum(heat, np.where(r < .09 + .06 * noise((n, n), (8, 8), 3), 1, 0))
    scorch = np.where(glow > .05, .13, 0)
    ramp = ((0, 24, 22, 60, 0), (.12, 30, 28, 78, .8), (.28, 48, 56, 180, .92), (.46, 88, 140, 255, 1), (.62, 255, 206, 84, 1), (.84, 255, 238, 160, 1), (1, 255, 255, 246, 1))
    return paint(np.maximum(heat, scorch) * (r < .99), ramp, 12)


# ---------------------------------------------------------------- 13 the demon of the abyss: silent, in steel, and he brought the door with him

# 0-2 steel, 3-5 crimson, 6 and 7 the cold light of his eyes, 8 black, 9 the edge of a plate, 10 light of the abyss
ABYSS = ((64, 50, 94), (98, 80, 132), (38, 29, 60), (206, 28, 72), (255, 74, 108), (122, 14, 50), (64, 236, 240), (216, 255, 255), (15, 11, 26), (134, 114, 168), (255, 56, 96))


def radial(angle, inner, outer, half, y0, y1, patch, glow=False, texture="s", centre=(8, 8)):
    """Like `spoke`, but lying on the ground: 0 ahead (-z), 90 to the right, away from `centre` (x and z)."""
    quarters = round(angle / 90)
    lean, side, (x, z) = angle - 90 * quarters, quarters % 4, centre
    (x0, z0), (x1, z1) = ((x - half, z - outer), (x + half, z - inner)) if side == 0 else ((x + inner, z - half), (x + outer, z + half)) if side == 1 else (
        (x - half, z + inner), (x + half, z + outer)) if side == 2 else ((x - outer, z - half), (x - inner, z + half))
    return box((x0, y0, z0), (x1, y1, z1), patch, ("y", round(-lean, 2)), glow, texture, (x, (y0 + y1) / 2, z))


def hoop(inner, outer, y0, y1, patches, count=16, glow=False, centre=(8, 8)):
    """A ring that lies on the ground."""
    return [radial(k * 360 / count, inner, outer, outer * math.tan(math.pi / count), y0, y1 + .06 * (k % 2), patches[k % len(patches)], glow, "s", centre) for k in range(count)]


def chain():
    """A block of heavy chain along the way ahead, its links crosswise in turn."""
    made = []
    for k in range(4):
        z, patch = k * 4, (0, 1, 2, 1)[k]
        a = [((4.8, 7.1, z - .6), (6.7, 8.9, z + 5)), ((9.3, 7.1, z - .6), (11.2, 8.9, z + 5)), ((4.8, 7.1, z - .8), (11.2, 8.9, z + 1)),
             ((4.8, 7.1, z + 3.4), (11.2, 8.9, z + 5.2))]
        for frm, to in a:
            made.append(box(frm, to, patch) if k % 2 else box((frm[1], frm[0], frm[2]), (to[1], to[0], to[2]), patch))
    return made


def grapple():
    """The claw at the end of his chain, four crimson hooks around a steel fist."""
    made = [box((5, 5, 2), (11, 11, 11), 0), box((4.4, 4.4, 4), (11.6, 11.6, 6.4), 9), box((6.6, 6.6, .6), (9.4, 9.4, 2.4), 6, glow=True)]
    for x, y in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        for near, far, half, z0, z1, patch in ((3, 7, 1.3, -1.4, 4, 2), (4.6, 7.2, 1.1, -5.6, -.6, 3), (2.6, 5.6, .8, -9, -4.8, 4)):
            a, b = sorted((8 + near * (x or y), 8 + far * (x or y)))
            made.append(box((a, 8 - half, z0), (b, 8 + half, z1), patch) if x else box((8 - half, a, z0), (8 + half, b, z1), patch))
    return made


def gate_frame():
    """The rim of the gate on the ground: steel with crimson runes of light and eight horns that lean inwards."""
    made = hoop(18.6, 23.4, 7, 9.6, (0, 2, 0, 1)) + hoop(17.4, 18.8, 7.2, 8.8, (10,), glow=True)
    for k in range(8):
        a = 22.5 + k * 45
        made += [radial(a, 19.4, 23.8, 2.6, 8.6, 12.4, 1), radial(a, 20, 23, 1.8, 12, 15.4, 3), radial(a, 19, 21.6, 1.1, 14.8, 18, 4)]
        made.append(radial(a + 22.5, 20.2, 22, 1.1, 9.4, 10.3, 6, True))
    return made


def gate_door(teeth=1):
    """The left half of the gate, shut: half a steel plate with ribs, a crimson band and teeth that grip the other half,
    whose own `teeth` sit in the gaps."""
    made = []
    for k in range(9):
        z = -18 + 4 * k
        wide = math.sqrt(18.4 ** 2 - max(abs(z), abs(z + 4)) ** 2) if k not in (0, 8) else 6
        made.append(box((8 - wide, 6.6, 8 + z), (8 - (0 if k % 2 else 1.6), 9.2 + .06 * (k % 2), 12 + z), (0, 2, 0, 1)[k % 4]))
        if k % 2 == teeth:
            made.append(box((5.4, 6.9, 8.6 + z), (9.5, 10.2, 11.4 + z), 4))  # the teeth
    for a, patch in ((-135, 9), (-112.5, 5), (-90, 9), (-67.5, 5), (-45, 9)):  # ribs
        made.append(radial(a, 5.4, 16.6, .9, 9, 10.6, patch))
    for a in (-157.5, -135, -112.5, -90, -67.5, -45, -22.5):  # a ring of crimson, and the half of an eye in its middle
        made.append(radial(a, 9.6, 11.4, 2.3, 9, 11.2, 3))
    return made + [radial(a, 2.4, 4.4, 1.5, 9, 11, 6, True) for a in (-150, -120, -90, -60, -30)]


def abyss_hand(shut=False):
    """The hand from below in armour like his own, palm to whoever watches: open with bent claws, or closed to a fist."""
    made = [box((1, -16, 3), (15, -5, 13), 0), box((2.6, -15.4, 12.6), (13.4, -6, 14), 2), box((6.8, -14.4, 13.6), (9.2, -7, 14.6), 6, glow=True),
            box((-1, -6.4, 1.2), (17, -3, 14.8), 3), box((.2, -3.4, 2.4), (15.8, -.6, 13.6), 2),
            box((-1.4, -1, 4), (17.4, 11.6, 12), 0), box((-.4, 0, 2.8), (16.4, 10.6, 4.4), 1), box((1, .8, 11.4), (15, 9.4, 13), 2), box((2.4, 6.4, 12.6), (13.6, 8.6, 13.5), 5)]
    for k, x in enumerate((-.6, 4.2, 9, 13.8)):
        lean = (-7, -2, 3, 8)[k]
        long = (0, 1.6, 1.2, -.6)[k]
        if shut:
            made += [box((x - .3, 9.6, 5), (x + 3.7, 15, 19.4), 0), box((x + .1, 14.4, 7), (x + 3.3, 16, 18), 9), box((x - .3, 1.6, 15.6), (x + 3.7, 13.4, 20.6), 1),
                     box((x + .3, 3, 20), (x + 3.1, 11, 21.4), 2),
                     box((x + .3, -2.4, 13.4), (x + 3.1, 2.6, 18), 3), box((x + .8, -5, 12.6), (x + 2.6, -1.6, 15), 4)]
        else:
            turn = {"turn": ("z", -lean), "origin": (x + 1.7, 11, 8)}
            made += [box((x - .3, 10.6, 5.4), (x + 3.7, 19 + long, 10.8), 0, **turn), box((x + .2, 12, 4.4), (x + 3.2, 18 + long, 6), 9, **turn)]
            shift = math.tan(math.radians(lean)) * 9
            for y, z, half, tall, bend, patch in ((21 + long, 9.6, 1.8, 3.6, 24, 1), (25.4 + long, 12.6, 1.5, 3, 44, 3), (28 + long, 16.4, 1, 2.6, 44, 4)):
                middle = (x + 1.7 + shift * (y - 11) / 9, y, z)
                made.append(box([m - h for m, h in zip(middle, (half, tall, half * 1.2))], [min(m + h, HIGHEST) for m, h in zip(middle, (half, tall, half * 1.2))], patch,
                                ("x", bend), origin=middle))
    if shut:
        return made + [box((13.4, 1.4, 12), (19, 7, 21), 0), box((2.6, .2, 20.4), (17.6, 5, 24), 1), box((-.6, .8, 20.8), (3.4, 4.4, 23.4), 3)]
    return made + limb(((16, 3), (21.6, 7), (25.4, 12.4), (26.6, 17.6)), (6, 2.6), (0, 1), steps=2) + [box((25, 17, 6.4), (27.8, 22.4, 9.6), 3, ("z", 10), origin=(26.4, 18, 8)),
                                                                                                       box((24.6, 21.6, 7), (26.6, 26, 9), 4, ("z", 18), origin=(25.6, 22, 8))]


def klasyka_szramy():
    """Three wounds in the air itself, black inside and crimson at their torn edges: the claws of his wings."""
    n = 64
    u, v = grid(n)
    a, b = (u + v) / math.sqrt(2), (u - v) / math.sqrt(2)  # along the wounds from the upper left, and across them
    heat = np.zeros((n, n))
    for k, (shift, long) in enumerate(((-.44, .78), (0, 1.06), (.44, .8))):
        t = np.clip(a / long, -1, 1)
        half = .19 * (1 - np.abs(t)) ** .62 * (1 + .5 * (noise((n, n), (13, 13), 20 + k) - .5))
        side = np.abs(b - shift - .2 * t * t + .1) / np.maximum(half, 1e-3)
        heat = np.maximum(heat, np.where((side < 1) & (np.abs(a) < long), np.where(side < .56, .16, .42 + .58 * soft(side, .56, .92)), 0))
    glow = np.clip(blur(np.where(heat > .4, 1.0, 0), 1.6) * .5, 0, .3)
    ramp = ((0, 60, 4, 34, 0), (.07, 70, 6, 40, .5), (.1, 18, 8, 30, 1), (.22, 26, 10, 40, 1), (.42, 150, 14, 58, 1), (.7, 232, 40, 84, 1), (.9, 255, 112, 132, 1),
            (1, 255, 206, 206, 1))
    out = paint(heat, ramp, 14)
    halo_ = np.zeros((n, n, 4))
    halo_[..., :3], halo_[..., 3] = np.array((176, 18, 66)) / 255, np.where(heat > 0, 0, glow)
    return np.where(out[..., 3:] > 0, out, halo_)


def klasyka_otchlan():
    """What one sees through the open gate: a black whirl with crimson light far below."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / TURN
    lanes = .5 + .5 * np.sin(TURN * (a * 4 + 1.9 * r ** .55 + .1 * noise((n, n), (6, 6), 4)))
    heat = .1 + .46 * lanes * soft(r, .08, .5) + .5 * soft(r, .72, 1) + .14 * (noise((n, n), (20, 20), 8) - .5)
    ramp = ((0, 12, 8, 24, 1), (.2, 22, 10, 40, 1), (.42, 74, 12, 62, 1), (.64, 158, 18, 70, 1), (.84, 240, 52, 92, 1), (1, 255, 150, 150, 1))
    out = paint(np.clip(heat, 0, 1), ramp, 9)
    out[..., 3] = np.where(r < .98, 1, 0)
    return out


def klasyka_oko():
    """The eye that looks out of the abyss: cold and round in a crimson lid, with a slit in the middle."""
    n = 96
    u, v = grid(n)
    lid = .56 * (1 - np.clip(np.abs(u) / .97, 0, 1) ** 1.9)  # half the height of the open eye
    inside, edge = np.abs(v) < lid, np.abs(v) / np.maximum(lid, 1e-3)
    out = np.zeros((n, n, 4))

    def lay(where, colour, light=None):
        out[where, :3], out[where, 3] = np.array(colour) / 255, 1
        if light is not None:
            out[..., :3] = np.where(where[..., None], out[..., :3] * np.clip(light, 0, 1.4)[..., None], out[..., :3])
    rim = (np.abs(v) < lid + .13 * (1 - np.abs(u)) ** .5 + .03) & (np.abs(u) < .985)
    lay(rim, (26, 10, 34))
    lay(rim & (np.abs(v) < lid + .08 * (1 - np.abs(u)) ** .5), (214, 30, 76), 1.12 - .5 * soft(v, -.5, .5))
    for k in range(9):  # lashes of light on the lids
        x = -.72 + .18 * k
        for up in (-1, 1):
            foot = .56 * (1 - abs(x) ** 1.9) + .06
            t = (up * v - foot) / (.3 - .16 * abs(x))
            lay((t > 0) & (t < 1) & (np.abs(u - x * (1 + .24 * t)) < .05 * (1 - t) + .008) & ~inside, (255, 84, 112))
    r, a = np.hypot(u, v), np.arctan2(v, u) / TURN
    lay(inside, (92, 10, 48), 1.25 - .7 * edge ** 2 + .3 * (noise((n, n), (15, 15), 3) - .5))
    veins = np.abs(((a * 13 + .3 * noise((n, n), (9, 9), 5)) % 1) - .5) < .07
    lay(inside & veins & (r > .5), (190, 24, 70))
    lay(inside & (r < .5), (8, 34, 60))
    fibre = .74 + .4 * noise((n, n), (4, 4), 6) + .24 * np.sin(TURN * a * 21)
    lay(inside & (r < .46), (52, 214, 226), fibre * (1.12 - .5 * soft(np.abs(r - .32), .05, .2)))
    lay(inside & (r < .2 + .04 * np.sin(TURN * a * 9)), (190, 255, 252))
    slit = np.abs(u) < .1 * (1 - np.clip(np.abs(v) / .47, 0, 1) ** 1.6)
    lay(inside & slit, (8, 8, 20))
    lay(inside & (np.hypot(u + .2, v + .22) < .085), (255, 255, 255))
    return halo(np.clip(out, 0, 1), (232, 40, 88), 4, .55)


# ---------------------------------------------------------------- 14 the god of time: calm as a pendulum, white, gold and the black of his face

# 0-2 gold, 3 and 4 marble, 5 black, 6-8 light: white, gold and pale blue, 9 wood, 10 bronze, 11 and 12 what an echo is made of
HOURS = ((242, 186, 66), (255, 228, 136), (170, 110, 36), (248, 244, 234), (212, 204, 192), (28, 26, 48), (255, 255, 246), (255, 220, 104), (190, 232, 255), (112, 66, 40),
         (202, 142, 58),
         (226, 240, 255, .5), (255, 228, 146, .56))


def clock_hand(gold=0, light=1, dark=2, inlay=3, glow=False, slim=False):
    """A hand of a great clock, lying, its tip ahead: a boss to turn on, a ring half way and a tip like a spade. The slim
    one counts the minutes."""
    made = [box((3.6, 6, 17.6), (12.4, 10, 26.4), gold, None, glow, origin=(8, 8, 22)), box((3.6, 6.1, 17.6), (12.4, 9.9, 26.4), dark, ("y", 45), glow, origin=(8, 8, 22)),
            box((5.8, 9.8, 19.8), (10.2, 11.4, 24.2), inlay, ("y", 45), glow, origin=(8, 8, 22)),
            box((6.6, 6.8, 25), (9.4, 9.2, 29), dark, None, glow), box((5, 6.6, 28.4), (11, 9.4, 31.6), gold, None, glow)]
    if slim:
        for z0, z1, half, patch in ((8, 18.4, 1.3, gold), (-4, 8.4, 1, light), (-10, -3.6, .8, gold), (-15.6, -9.6, .45, light)):
            made.append(box((8 - half, 6.8, z0), (8 + half, 9.2, z1), patch, None, glow))
        return made + [box((5.8, 6.4, 5.8), (10.2, 9.6, 10.2), dark, ("y", 45), glow, origin=(8, 8, 8)),
                       box((6.8, 9.5, 6.8), (9.2, 10.4, 9.2), inlay, ("y", 45), glow, origin=(8, 8, 8))]
    made += [box((6.4, 6.6, 8.4), (9.6, 9.4, 18.4), gold, None, glow), box((7.3, 9.2, 9), (8.7, 10, 17.6), inlay, None, glow)]
    made += hoop(3.2, 5.6, 6.5, 9.5, (gold, light), 8, glow, (8, 4))
    for z0, z1, half, patch in ((-3.6, -1, 2, dark), (-6, -3.2, 4.4, gold), (-8.6, -5.6, 3.3, light), (-11.4, -8.2, 2.2, gold), (-15.8, -11, 1.1, light)):
        made.append(box((8 - half, 6.7, z0), (8 + half, 9.3, z1), patch, None, glow))
    return made + [box((7.3, 9.2, -10.6), (8.7, 10, -3.8), inlay, None, glow)]


def hour_mark():
    """One of the golden bars that float over his hood, with its light on. It stands on the middle of the model."""
    return [box((6.2, 8, 6.2), (9.8, 9.6, 9.8), 2), box((6.7, 9.4, 6.7), (9.3, 17.6, 9.3), 0), box((6.2, 13, 6.2), (9.8, 14.4, 9.8), 1),
            box((7, 17.4, 7), (9, 19.6, 9), 6, glow=True)]


def cog():
    """A wheel out of the works of time, eight teeth, lying."""
    return hoop(4.6, 7.4, 6.6, 9.4, (0, 10), 8) + [radial(22.5 + k * 45, 6.8, 9.8, 1.7, 6.8, 9.2, (1, 0)[k % 2]) for k in range(8)] + [radial(k * 90, 1, 5.4, .9, 7.1, 8.9,
                                                                                                                                              2) for k in range(4)] + [
        box((5.8, 6.2, 5.8), (10.2, 9.8, 10.2), 1, ("y", 45))]


def clock_frame():
    """The rim of the great clock, lying like its dial: gold, a lamp at every hour and a crown over the twelfth."""
    made = hoop(20, 23.2, 7.2, 10.6, (0, 1, 0, 10), 24) + hoop(18.6, 20.4, 7.6, 9.4, (2,), 24)
    for k in range(12):
        big = k % 3 == 0
        made.append(radial(k * 30, 20.4, 23.8, 1.9 if big else 1.3, 9, 12 if big else 11.4, 3 if big else 1))
    return made + [box((4.6, 7.6, -15.9), (11.4, 12.6, -13.4), 0), box((6, 8, -16), (10, 13.4, -14), 6, glow=True)]


def pendulum():
    """A heavy golden pendulum that hangs from the top of the model, with the slot of his hood in the middle of its bob."""
    low = (8, -5.6)
    made = [box((4.4, 28, 5.4), (11.6, 32, 10.6), 2), box((7, 2, 7), (9, 29, 9), 0), box((5.8, 16.6, 6), (10.2, 19, 10), 1), box((6.2, 4, 6.2), (9.8, 6.4, 9.8), 2)]
    made += disc(10, 6.2, 9.8, (1, 0, 0, 10, 2), low, 2) + disc(7.6, 5.5, 10.5, (5, 5), low, 1.9)
    made += [spoke(k * 30, 5.6, 7.2, .7, 5.2, 10.8, 1, low) for k in range(12)] + [box((4.8, -9.4, 5), (11.2, -1.8, 11), 0), box((6, -8.4, 4.6), (10, -2.8, 11.4), 5)]
    return made + [box((7.1, -7.6, 4.3), (8.9, -3.6, 11.7), 7, glow=True)]


ROMAN = ("XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI")


def klasyka_cyferblat():
    """The dial of the last hour, as large as a yard: marble with black numerals, a night full of small stars inside."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(u, -v) / TURN) % 1
    out = np.zeros((n, n, 4))
    grain = 1 + .07 * (noise((n, n), (30, 30), 4) - .5) + .1 * (fbm((n, n), (5, 5), 9) - .5)

    def lay(where, colour, light=1.0):
        out[where, :3], out[where, 3] = np.array(colour[:3]) / 255 * (light if np.isscalar(light) else light[where][:, None]), 1
    lay(r < .985, HOURS[2])
    lay((r < .965) & (r > .88), HOURS[0], grain)
    lay((r < .945) & (r > .925), HOURS[1])
    lay(r < .87, HOURS[3], grain)
    lay((r < .86) & (r > .79) & (np.abs((a * 60 + .5) % 1 - .5) < .16), HOURS[5])  # the minutes
    lay((r < .86) & (r > .77) & (np.abs((a * 12 + .5) % 1 - .5) < .055), HOURS[2])

    def numerals(d, at, unit):
        high, thick = .2, int(.034 * unit)
        for hour, word in enumerate(ROMAN):
            turn, wide = TURN * hour / 12, {"I": .055, "V": .125, "X": .125}
            x = -sum(wide[c] for c in word) / 2

            def put(px, py):  # from the letter to the dial, its foot towards the middle
                away = .52 + py * high
                return at(math.sin(turn) * away + math.cos(turn) * px, -math.cos(turn) * away + math.sin(turn) * px)
            for c in word:
                w = wide[c]
                for (x0, y0), (x1, y1), t in {"I": (((.5, 0), (.5, 1), 1.3),), "V": (((.08, 1), (.5, 0), 1.4), ((.92, 1), (.5, 0), .8)),
                                              "X": (((.08, 1), (.92, 0), 1.4), ((.92, 1), (.08, 0), .8))}[c]:
                    d.line((*put(x + x0 * w, y0), *put(x + x1 * w, y1)), fill=255, width=int(thick * t))
                x += w
    ink = pen(n, numerals)
    out[..., :3] = out[..., :3] * (1 - ink[..., None]) + np.array(HOURS[5]) / 255 * ink[..., None]
    lay(r < .5, HOURS[2])
    lay(r < .48, HOURS[0], grain)
    lay(r < .45, HOURS[5], 1 + .5 * soft(r, .1, .45))
    lay((r < .37) & (r > .355), HOURS[0])
    rng = np.random.default_rng(5)
    for k in range(26):  # stars, larger ones with rays
        x, y, big = *(rng.uniform(-.42, .42, 2)), k % 4 == 0
        if math.hypot(x, y) < .42:
            lay((np.abs(u - x) + np.abs(v - y) * (1 if big else 1.4) < (.03 if big else .014)) & (r < .44), HOURS[6] if big else HOURS[1])
    flames = np.abs((a * 12 + .5) % 1 - .5) * 2
    lay((r < .3) & (flames < .62 * (1 - r / .3)), HOURS[0])
    lay((r < .2) & (flames < .4 * (1 - r / .2)), HOURS[1])
    lay(r < .09, HOURS[3])
    return np.clip(out, 0, 1)


def klasyka_echo():
    """His echo: himself, one second ago, pale and thin as breath on a window."""
    ink, robe, shade, gold, pale = (28, 26, 48), (246, 242, 232), (206, 200, 192), (242, 186, 66), (255, 232, 150)
    body = [(shade, [(-.34, .12), (.34, .12), (.2, .62), (.02, .98), (-.2, .62)], "soft"), (robe, [(-.26, .12), (.26, .12), (.12, .6), (.0, .86), (-.13, .6)], "soft"),
            (gold, [(-.05, .1), (.05, .1), (.02, .7), (-.02, .7)]),
            (ink, [(-.62, .06), (-.3, -.04), (-.28, .22), (-.56, .36)], "soft"), (gold, [(-.6, .22), (-.32, .12), (-.3, .2), (-.57, .31)]),
            (ink, [(.62, .06), (.3, -.04), (.28, .22), (.56, .36)], "soft"),
            (gold, [(.6, .22), (.32, .12), (.3, .2), (.57, .31)]), (robe, [(-.44, .06), (-.46, -.44), (-.34, -.6), (-.2, -.7), (.2, -.7), (.34, -.6), (.46, -.44), (.44, .06)],
                                                                    "soft"), (gold, [(-.4, -.36), (.4, -.36), (.4, -.26), (-.4, -.26)]),
            (ink, [(-.34, -.28), (.34, -.28), (.32, .04), (-.32, .04)], "soft"), (gold, [(-.1, -.24), (.1, -.24), (.1, .02), (-.1, .02)]),
            (pale, [(-.04, -.2), (.04, -.2), (.04, -.02), (-.04, -.02)]),
            ((112, 66, 40), [(.66, -.2), (.74, -.2), (.74, .96), (.66, .96)]), (gold, (.7, -.34, .25, .165)), (robe, (.7, -.34, .17, .11)),
            (ink, [(.68, -.42), (.72, -.42), (.72, -.32), (.82, -.31), (.82, -.28), (.68, -.29)])]
    out = drawn(64, body, 96, glow=(pale,))
    light = out[..., :3].mean(axis=-1, keepdims=True)
    out[..., :3] = np.clip((out[..., :3] * .55 + light * np.array((.8, .92, 1.0)) * .45) * 1.12 + .06, 0, 1)
    lines = .8 + .2 * (np.arange(96) % 6 > 1)
    out[..., 3] *= .84 * lines[:, None]
    return halo(out, (206, 236, 255), 3, .5)


PICTURES = {
    "klasyka_pekniecia": (klasyka_pekniecia, 1, 0),
    "klasyka_runa": (klasyka_runa, 1, 0),
    "klasyka_kamien": (lambda: swatches(GREYS, glow=(4, 5)), 1, 0),
    "klasyka_ptak": (klasyka_ptak, 3, 2),
    "klasyka_plomien": (klasyka_plomien, 4, 2),
    "klasyka_piorko": (klasyka_piorko, 1, 0),
    "klasyka_odrodzenie": (klasyka_odrodzenie, 1, 0),
    "klasyka_ognista_kula": (klasyka_ognista_kula, 3, 2),
    "klasyka_dech": (klasyka_dech, 3, 2),
    "klasyka_korona": (klasyka_korona, 1, 0),
    "klasyka_smok": (klasyka_smok, 1, 0),
    "klasyka_wybuch": (lambda: star(IMPERIAL, 7, 9, 64), 1, 0),
    "klasyka_gwiazdka": (klasyka_gwiazdka, 1, 0),
    "klasyka_ogon": (klasyka_ogon, 1, 0),
    "klasyka_diadem": (klasyka_diadem, 1, 0),
    "klasyka_skarb": (lambda: swatches(SPARKLE, .05, 16, glow=(4, 7, 8, 9)), 1, 0),
    "klasyka_gaj": (lambda: swatches(GROVE, .09, 5, glow=(7,)), 1, 0),
    "klasyka_listowie": (klasyka_listowie, 1, 0),
    "klasyka_wieniec": (klasyka_wieniec, 1, 0),
    "klasyka_jelen": (klasyka_jelen, 2, 4),
    "klasyka_sztuczka": (lambda: swatches(TRICK, .05, 6, glow=(6, 13)), 1, 0),
    "klasyka_szyba": (klasyka_szyba, 1, 0),
    "klasyka_szyba_pek": (lambda: klasyka_szyba(True), 1, 0),
    "klasyka_sniezynka": (klasyka_sniezynka, 1, 0),
    "klasyka_petardy": (lambda: swatches(PARTY, .05, 7, glow=(10,)), 1, 0),
    "klasyka_fajerwerk": (klasyka_fajerwerk, 1, 0),
    "klasyka_wirek": (klasyka_wirek, 1, 0),
    "klasyka_huk": (klasyka_huk, 1, 0),
    "klasyka_buzka": (klasyka_buzka, 1, 0),
    "klasyka_warsztat": (lambda: swatches(TOOLS, .06, 8, glow=(7, 11)), 1, 0),
    "klasyka_prad": (klasyka_prad, 2, 2),
    "klasyka_plot": (klasyka_plot, 2, 2),
    "klasyka_schemat": (klasyka_schemat, 1, 0),
    "klasyka_grom": (klasyka_grom, 2, 2),
    "klasyka_noc": (lambda: swatches(NIGHT, .07, 9, glow=(5, 6)), 1, 0),
    "klasyka_zacmienie": (klasyka_zacmienie, 1, 0),
    "klasyka_zrodlo": (lambda: swatches(WELL, .05, 10, glow=(7,)), 1, 0),
    "klasyka_struga": (klasyka_struga, 1, 0),
    "klasyka_platek": (klasyka_platek, 1, 0),
    "klasyka_fontanna": (klasyka_fontanna, 2, 3),
    "klasyka_wydmy": (lambda: swatches(DUNES, .08, 11, glow=(6, 7)), 1, 0),
    "klasyka_lotne_piaski": (klasyka_lotne_piaski, 1, 0),
    "klasyka_podmuch": (klasyka_podmuch, 2, 2),
    "klasyka_taniec": (lambda: swatches(DANCE, .06, 12, glow=(8, 9, 12, 13)), 1, 0),
    "klasyka_mozaika": (klasyka_mozaika, 1, 0),
    "klasyka_burzowe": (lambda: swatches(WRATH, .06, 13, glow=(1, 2, 11)), 1, 0),
    "klasyka_gniew_ziemi": (klasyka_gniew_ziemi, 1, 0),
    "klasyka_pancerz": (lambda: swatches(ABYSS, .08, 14, glow=(6, 7, 10)), 1, 0),
    "klasyka_szramy": (klasyka_szramy, 1, 0),
    "klasyka_otchlan": (klasyka_otchlan, 1, 0),
    "klasyka_oko": (klasyka_oko, 1, 0),
    "klasyka_godziny": (lambda: swatches(HOURS, .05, 15, glow=(6, 7, 8, 11, 12)), 1, 0),
    "klasyka_cyferblat": (klasyka_cyferblat, 1, 0),
    "klasyka_echo": (klasyka_echo, 1, 0),
}


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("klasyka_pekniecia", "klasyka_runa", "klasyka_odrodzenie", "klasyka_korona", "klasyka_diadem")}
    made["klasyka_ptak"] = ({"t": "klasyka_ptak"}, tilted("t"))
    made["klasyka_dlon_p"] = ({"s": "klasyka_kamien"}, hand())
    made["klasyka_dlon_l"] = ({"s": "klasyka_kamien"}, mirrored(hand()))
    made["klasyka_piesc"] = ({"s": "klasyka_kamien"}, fist())
    for name in ("klasyka_ognista_kula", "klasyka_wybuch", "klasyka_gwiazdka"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["klasyka_runa_p"] = ({"t": "klasyka_runa"}, shining("t"), UPRIGHT)
    made["klasyka_plomien"] = ({"t": "klasyka_plomien"}, shining("t", 8), UPRIGHT)
    made["klasyka_dech"] = ({"t": "klasyka_dech"}, crossed("t", 1))
    made["klasyka_ogon"] = ({"t": "klasyka_ogon"}, crossed("t", .333))
    made["klasyka_piorko"] = ({"t": "klasyka_piorko"}, tilted("t"))
    made["klasyka_smok"] = ({"t": "klasyka_smok"}, *alongside("t"))
    for name, parts in (("klasyka_gwiazda", great_star()), ("klasyka_ramie", star_arm()), ("klasyka_korona_gwiazd", star_crown())):
        made[name] = ({"s": "klasyka_skarb"}, parts)
    made["klasyka_drzewo"] = ({"s": "klasyka_gaj", "l": "klasyka_listowie"}, old_tree())
    made["klasyka_wieniec"] = ({"t": "klasyka_wieniec"}, flat("t"))
    made["klasyka_jelen"] = ({"t": "klasyka_jelen"}, shining("t", 8), UPRIGHT)
    for name, maker in (("klasyka_korzen", root), ("klasyka_pnacze", vine), ("klasyka_bicz", whip)):
        made[name] = ({"s": "klasyka_gaj"}, maker())
    for name, maker in (("klasyka_sopel", icicle), ("klasyka_czapka", big_hat)):
        made[name] = ({"s": "klasyka_sztuczka"}, maker())
    for name, picture, maker in (("klasyka_bryla", "klasyka_szyba", ice_block), ("klasyka_bryla_pek", "klasyka_szyba_pek", ice_block),
                                 ("klasyka_kawal", "klasyka_szyba", ice_piece)):
        made[name] = ({"s": "klasyka_sztuczka", "i": picture}, maker())
    for name in ("klasyka_sniezynka", "klasyka_fajerwerk", "klasyka_huk", "klasyka_buzka"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["klasyka_wirek"] = ({"t": "klasyka_wirek"}, tilted("t"))
    made["klasyka_rakieta"] = ({"s": "klasyka_petardy"}, party_rocket())
    made["klasyka_lont"] = ({"s": "klasyka_petardy"}, fuse())
    for name, parts in (("klasyka_belt", rod_bolt()), ("klasyka_maszt", lightning_rod()), ("klasyka_drut", [box((7.5, 7.5, 0), (8.5, 8.5, 16), 3)])):
        made[name] = ({"s": "klasyka_warsztat"}, parts)
    for name, parts in (("klasyka_noz", knife_feather()), ("klasyka_kruczek", little_raven()), ("klasyka_kruczek_p", little_wing()),
                        ("klasyka_kruczek_l", mirrored(little_wing())),
                        ("klasyka_kruk", great_raven()), ("klasyka_kruk_p", great_wing()), ("klasyka_kruk_l", mirrored(great_wing()))):
        made[name] = ({"s": "klasyka_noc"}, parts)
    made["klasyka_zacmienie"] = ({"t": "klasyka_zacmienie"}, shining("t"), UPRIGHT)
    made["klasyka_struga"] = ({"t": "klasyka_struga"}, crossed("t", .5))
    made["klasyka_platek"] = ({"t": "klasyka_platek"}, petal())
    made["klasyka_fontanna"] = ({"t": "klasyka_fontanna"}, standing("t", 2.667, 13.333, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    for name, parts in (("klasyka_piasek", sand_fist()), ("klasyka_lampa", magic_lamp()), ("klasyka_traba", funnel()), ("klasyka_dzin", djinn()),
                        ("klasyka_dzin_dmucha", djinn(True)),
                        ("klasyka_moneta", coin())):
        made[name] = ({"s": "klasyka_wydmy"}, parts)
    made["klasyka_lotne_piaski"] = ({"t": "klasyka_lotne_piaski"}, flat("t"))
    made["klasyka_podmuch"] = ({"t": "klasyka_podmuch"}, shining("t"), UPRIGHT)
    for name, parts in (("klasyka_dzwonek", water_bell()), ("klasyka_srodek", flower_heart())):
        made[name] = ({"s": "klasyka_zrodlo"}, parts)
    for name, parts in (("klasyka_wachlarz", hand_fan()), ("klasyka_polslonce", quarter(sun_fan())), ("klasyka_slonce", sun_face()), ("klasyka_slonce_mruga", sun_face(True)),
                        ("klasyka_promienie", sun_rays()),
                        ("klasyka_wstega", ribbon_of_gold()), ("klasyka_wiazka", sunbeam())):
        made[name] = ({"s": "klasyka_taniec"}, parts)
    for name in ("klasyka_mozaika", "klasyka_gniew_ziemi", "klasyka_otchlan", "klasyka_cyferblat"):
        made[name] = ({"t": name}, flat("t"))
    for name in ("klasyka_szramy", "klasyka_oko"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["klasyka_echo"] = ({"t": "klasyka_echo"}, standing("t", 2.667, 13.333, 0, 16, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    for name, parts in (("klasyka_wskazowka", clock_hand()), ("klasyka_wskazowka_m", clock_hand(slim=True)), ("klasyka_wskazowka_echo", clock_hand(12, 12, 11, 11, True)),
                        ("klasyka_godzina", hour_mark()), ("klasyka_tryb", cog()),
                        ("klasyka_zegar", clock_frame()), ("klasyka_wahadlo", pendulum())):
        made[name] = ({"s": "klasyka_godziny"}, parts)
    for name, parts in (("klasyka_lancuch", chain()), ("klasyka_hak", grapple()), ("klasyka_brama", gate_frame()), ("klasyka_wrota_l", gate_door()),
                        ("klasyka_wrota_p", mirrored(gate_door(0))),
                        ("klasyka_reka", abyss_hand()), ("klasyka_reka_piesc", abyss_hand(True))):
        made[name] = ({"s": "klasyka_pancerz"}, parts)
    for name, parts in (("klasyka_gniew", thunderbolt()), ("klasyka_burza", storm_cloud()), ("klasyka_kula_gromu", thunder_ball())):
        made[name] = ({"s": "klasyka_burzowe"}, parts)
    made["klasyka_prad"] = ({"t": "klasyka_prad"}, crossed("t", .5))
    made["klasyka_plot"] = ({"t": "klasyka_plot"}, standing("t", 0, 16, 8, 20, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["klasyka_schemat"] = ({"t": "klasyka_schemat"}, flat("t"))
    made["klasyka_grom"] = ({"t": "klasyka_grom"}, standing("t", 2.667, 13.333, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    return made
