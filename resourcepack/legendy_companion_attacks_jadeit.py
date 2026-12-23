"""Shapes of the companions 105 to 119, from the jade temples. See `legendy_companion_attacks.py`."""

import math
import random

import numpy as np

from legendy_attack_kit import (TURN, UPRIGHT, alongside, blur, box, crossed, drawn, facing, fbm, flat, grid, halo, lying, mirrored, noise, over,
                                paint, pen, plane, puff, recolored, ribbon, sheet_of, shining, soft, standing, star, strip, swatches, swath,
                                swept, tilted, tone)

# From the faint outer edge to the hot core.
JADE = ((0, 2, 40, 34, 0), (.12, 6, 58, 48, .55), (.32, 14, 124, 92, .92), (.54, 46, 196, 142, 1), (.74, 130, 238, 188, 1), (.9, 220, 255, 234, 1), (1, 255, 255, 255, 1))
BAMBOO = ((0, 24, 60, 18, 0), (.12, 34, 78, 24, .55), (.34, 74, 146, 44, .92), (.56, 130, 202, 70, 1), (.76, 190, 236, 112, 1), (.92, 238, 255, 186, 1), (1, 255, 255, 240, 1))
GOLD = ((0, 110, 58, 6, 0), (.14, 146, 82, 12, .55), (.36, 208, 134, 28, .95), (.6, 250, 192, 62, 1), (.84, 255, 234, 142, 1), (1, 255, 252, 226, 1))
PEACH = ((0, 132, 24, 74, 0), (.12, 164, 40, 94, .55), (.32, 232, 92, 140, .92), (.56, 255, 150, 182, 1), (.78, 255, 206, 218, 1), (1, 255, 252, 246, 1))

WATER = ((0, 4, 58, 76, 0), (.12, 8, 86, 108, .6), (.34, 24, 144, 160, .95), (.58, 84, 206, 208, 1), (.8, 186, 248, 238, 1), (1, 255, 255, 255, 1))
IVORY_RAMP = ((0, 96, 84, 62, 1), (.4, 176, 160, 126, 1), (.7, 232, 222, 196, 1), (.88, 250, 246, 230, 1), (1, 255, 255, 252, 1))
PETAL = ((0, 112, 18, 66, 1), (.14, 178, 44, 102, 1), (.34, 238, 104, 152, 1), (.54, 255, 158, 188, 1), (.74, 255, 206, 218, 1), (.9, 255, 240, 226, 1), (1, 255, 253, 238, 1))

# What the solid shapes are made of: bamboo in the first row and a half, then gold, lacquer, ivory and jade.
STALK, STALK_LIGHT, STALK_DARK, RING, NODE, CUT, GILT, GILT_LIGHT, LACQUER, LACQUER_DARK, IVORY, IVORY_DARK, NAVY, STONE, STONE_LIGHT, STONE_DARK = range(16)
MATTER = ((104, 172, 62), (146, 208, 88), (66, 124, 46), (206, 232, 132), (40, 86, 34), (236, 242, 196), (226, 166, 46), (255, 222, 122),
          (198, 40, 44), (126, 20, 30), (242, 234, 212), (204, 190, 156), (24, 30, 52), (34, 138, 100), (108, 208, 158), (18, 82, 66))
# What is alive or eaten: the golden dragon, the emerald one, their faces, and nuts.
KOI, KOI_LIGHT, KOI_DARK, FLAME, SCALE, SCALE_LIGHT, SCALE_DARK, MOSS, EYE, PUPIL, TONGUE, MOUTH, NUT, NUT_LIGHT, NUT_DARK, SHELL = range(16)
SKINS = ((250, 184, 62), (255, 224, 128), (206, 130, 34), (246, 104, 40), (36, 168, 118), (126, 232, 182), (16, 104, 82), (140, 206, 84),
         (255, 250, 200), (34, 16, 24), (236, 96, 100), (112, 22, 36), (200, 126, 60), (242, 186, 112), (142, 80, 38), (100, 66, 40))


# ---------------------------------------------------------------- bamboo, for everyone here who plants, cuts or eats it

def stalk(y0, y1, half=1.3, joints=4):
    """A stalk of bamboo that stands from `y0` to `y1`, with a pale ring at every joint."""
    parts, step = [], (y1 - y0) / joints
    for k in range(joints):
        low = y0 + k * step
        parts += [box((8 - half, low, 8 - half), (8 + half, low + step - .9, 8 + half), STALK),
                  box((8 - half - .12, low + .3, 8 - half - .12), (8 - half * .35, low + step - 1.2, 8 - half * .35), STALK_LIGHT),
                  box((8 + half * .4, low + .3, 8 + half * .4), (8 + half + .12, low + step - 1.2, 8 + half + .12), STALK_DARK),
                  box((8 - half - .1, low + step - 1.3, 8 - half - .1), (8 + half + .1, low + step - .9, 8 + half + .1), NODE),
                  box((8 - half - .45, low + step - .9, 8 - half - .45), (8 + half + .45, low + step, 8 + half + .45), RING)]
    return parts


def side(texture, wide, high, part, mirror=False):
    """Like `strip`, but only a part of the picture (its left and right end, 0 to 16), or all of it seen in a mirror."""
    x0, x1 = 8 - 8 * wide + wide * part[0], 8 - 8 * wide + wide * part[1]
    a, b = (part[1], part[0]) if mirror else part
    return standing(texture, x0, x1, 8 - 8 * high, 8 + 8 * high, (a, 0, b, 16), (b, 16, a, 0))


def sprig(y, wide=9.0, texture="l"):
    """Four bunches of leaves around a stalk, one for each side it can be seen from, all in full light."""
    return [lying(texture, 8 - wide, 8 + wide, 8 - wide * .75, 8 + wide * .75, y, (0, 0, 16, 16), (axis, angle))
            for axis, angle in (("x", 40), ("x", -40), ("z", 40), ("z", -40))]


def smaller(parts, k, x=0.0, y=0.0):
    """The parts of a drawing, `k` times as large and moved a little."""
    out = []
    for colour, shape, *how in parts:
        if isinstance(shape[0], (int, float)):
            shape = (shape[0] * k + x, shape[1] * k + y, shape[2] * k, shape[3] * k, *shape[4:])
        else:
            shape = [(a * k + x, b * k + y) for a, b in shape]
        if how and how[0] != "soft":
            how = [tuple(w * k for w in how[0]) if isinstance(how[0], tuple) else how[0] * k]
        out.append((colour, shape, *how))
    return out


LEAF, LEAF_LIGHT, LEAF_DARK = (92, 176, 60), (166, 224, 96), (52, 116, 44)


def blade(x, y, angle, long, wide, colour, rib=.045):
    """One narrow leaf of bamboo with its rib, from (x, y) into the direction `angle` (0 up, degrees to the right)."""
    c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
    at = lambda along, across: (x + along * long * s + across * wide * c, y - along * long * c + across * wide * s)
    return [(colour, [at(0, 0), at(.25, .8), at(.55, .9), at(1, 0), at(.55, -.9), at(.25, -.8)], "soft"),
            (LEAF_LIGHT, [at(.1, 0), at(.86, 0)], (rib, rib * .5))]


def jadeit_liscie():
    """A bunch of leaves on a thin twig."""
    parts = [(LEAF_DARK, [(-.7, .22), (0, .02), (.7, .2)], .05)]
    for x, y, angle, long, wide, colour in ((-.5, .14, -118, .5, .13, LEAF_DARK), (.5, .14, 118, .5, .13, LEAF_DARK), (-.42, .1, -64, .62, .13, LEAF), (.42, .1, 64, .62, .13, LEAF),
                                            (-.2, .06, -150, .5, .12, LEAF), (.24, .06, 152, .5, .12, LEAF_DARK), (-.1, .04, -28, .66, .13, LEAF), (.14, .04, 30, .62, .13, LEAF)):
        parts += blade(x, y, angle, long, wide, colour)
    return drawn(48, parts, h=48, line=.45)


def jadeit_listek():
    """One leaf of bamboo, its point at the top."""
    return drawn(16, blade(0, 1.85, 0, 3.7, .7, LEAF, .22), h=32, line=.45)


# ---------------------------------------------------------------- 105 the bamboo panda: kung fu, then lunch

def jadeit_mlynek():
    """The whirl of a staff seen from above: two arms of green streaks with the gilded ends in front."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.degrees(np.arctan2(-u, -v)) % 180) / 180
    lanes = np.random.default_rng(3).random(13)[np.clip((r * 13).astype(int), 0, 12)]
    body = np.where((r > .16) & (r < .93), (1 - a) ** 1.1 * (.24 + .62 * lanes) * soft(r, .1, .5), 0)
    ring = np.where(np.abs(r - .92) < .022 + .03 * (1 - a), (1 - a) ** .7, 0)
    staff = np.where((a < .035) & (r < .93), 1, 0)
    green = paint(np.maximum(np.where(body > .09, body, 0), staff), BAMBOO)
    return over(paint(np.where(ring > .12, ring, 0), GOLD), green)


def staff():
    """His staff: a stalk with gilded ends that lies across the way, three blocks long."""
    parts = []
    for k in range(6):
        x = -14 + k * 7.4
        parts += [box((x, 6.9, 6.9), (x + 6.6, 9.1, 9.1), STALK), box((x + .3, 8.2, 6.8), (x + 6.3, 9.2, 7.8), STALK_LIGHT), box((x + 6.6, 6.6, 6.6), (x + 7.4, 9.4, 9.4), RING)]
    for x in (-15.6, 28.8):
        parts += [box((x, 6.4, 6.4), (x + 2.8, 9.6, 9.6), GILT), box((x + .9, 6.2, 6.2), (x + 1.9, 9.8, 9.8), GILT_LIGHT)]
    return parts


def jadeit_guzik():
    """A star that dances around a head that was sat on."""
    corner = lambda k: (math.sin(TURN * k / 10) * (.92 if k % 2 == 0 else .42), .06 - math.cos(TURN * k / 10) * (.92 if k % 2 == 0 else .42))
    return drawn(32, [((255, 206, 66), [corner(k) for k in range(10)]), ((255, 240, 170), (-.12, -.1, .16, .12)),
                      ((60, 40, 20), (-.17, .06, .07, .11)), ((60, 40, 20), (.17, .06, .07, .11))])


# ---------------------------------------------------------------- 106 the bamboo mantis: nothing moves, then everything is cut

def jadeit_kreska():
    """All one sees of his cut: a line, as thin as it is long."""
    w, h = 128, 16
    u, v = plane(w, h)
    thin = .34 * np.clip(1 - np.abs(u), 0, 1) ** .7
    heat = np.where(np.abs(v) < thin, 1, 0) + np.where(np.abs(v) < thin * 2.6, .42, 0)
    return paint(np.clip(heat, 0, 1), JADE)


def jadeit_sierp():
    """The raised leg of a mantis as large as a house: a blade of jade, saw teeth on its inner edge, a gilded joint."""
    body, light, dark, edge = (38, 158, 114), (112, 222, 168), (16, 92, 76), (226, 255, 238)
    outer = [(-.3, 1.62), (-.62, 1.05), (-.74, .3), (-.64, -.5), (-.28, -1.24), (.52, -1.92)]
    inner = [(.3, -1.22), (.1, -.62), (.04, .1), (.12, .85), (.2, 1.62)]
    teeth = [(light, [(x - .3, y - .17), (x + .3, y - .1), (x - .26, y + .17)]) for x, y in ((.3, -1.02), (.18, -.66), (.1, -.3), (.07, .06), (.1, .42), (.14, .78), (.19, 1.12))]
    return drawn(64, [*teeth, (body, outer + inner, "soft"),
                      (light, [(-.62, .3), (-.52, -.5), (-.18, -1.14), (.46, -1.86), (.06, -1.0), (-.26, -.4), (-.36, .3), (-.4, .95)], "soft"),
                      (dark, [(-.12, 1.3), (-.16, .4), (-.06, -.5), (.24, -1.3)], (.07, .03)),
                      (edge, [(-.36, 1.4), (-.66, .84), (-.72, .2), (-.6, -.56), (-.22, -1.3), (.5, -1.9)], (.08, .05)),
                      ((226, 166, 46), [(-.46, 1.42), (.34, 1.42), (.3, 1.66), (-.42, 1.66)]), ((255, 222, 122), [(-.42, 1.5), (.3, 1.5)], .06),
                      ((36, 122, 96), (-.06, 1.8, .34, .18)), ((198, 40, 44), (-.06, 1.8, .12, .1))], h=128, glow=(edge,))


def jadeit_rozciecie():
    """Four cuts that cross on the ground and still shine."""
    n = 64

    def draw(d, at, unit):
        for angle, x, y, long in ((18, .06, -.24, .86), (-32, -.1, .16, .9), (74, .24, .06, .84), (-66, -.22, -.06, .78)):
            c, s = math.cos(math.radians(angle)) * long, math.sin(math.radians(angle)) * long
            nx, ny = -s * .045 / long, c * .045 / long
            d.polygon([at(x - c, y - s), at(x + nx, y + ny), at(x + c, y + s), at(x - nx, y - ny)], fill=255)
    line = pen(n, draw)
    return paint(np.maximum(line * .98, blur(line, 1.8) * .55), JADE)


def slice_():
    """One piece of the stout bamboo he cuts, not much higher than wide; the cut faces are pale."""
    return [box((3.4, .3, 3.4), (12.6, 13, 12.6), STALK), box((3.1, .9, 3.1), (6.4, 12.4, 6.4), STALK_LIGHT), box((10.2, .9, 10.2), (12.9, 12.4, 12.9), STALK_DARK),
            box((3, 12.4, 3), (13, 13, 13), NODE), box((2.6, 13, 2.6), (13.4, 14.8, 13.4), RING), box((3.5, 14.8, 3.5), (12.5, 15.6, 12.5), STALK_LIGHT),
            box((4.6, 15.6, 4.6), (11.4, 15.8, 11.4), CUT), box((4.6, .1, 4.6), (11.4, .3, 11.4), CUT)]


# ---------------------------------------------------------------- 107 the koi that wants to be a dragon

def jadeit_wodospad(phase):
    """Water that comes over a ledge, falls in strands and boils where it lands."""
    w, h = 48, 96
    u, v = plane(w, h)
    down = (v + 1) / 2
    strands = fbm((h, w), (3, 9), 21, phase)
    thread = np.random.default_rng(8).random(24)[np.clip(((u + 1) * 12).astype(int), 0, 23)]
    wobble = .12 * noise((h, w), (8, 1), 5, phase) + .05 * noise((h, w), (24, 1), 6, phase)
    main = np.abs(u + .04) + wobble < .7
    aside = (np.abs(np.abs(u) - .82) + wobble * .5 < .11) & (down > .05 + .1 * (u > 0)) & (strands + thread * .5 > .5)
    heat = np.where(main, .26 + .3 * strands + .34 * thread * (strands > .42) + .12 * (np.abs(u + .04) + wobble > .58), 0)
    heat = np.where(aside, .5 + .4 * thread, heat)
    heat = np.where(main & (down < .1 - .07 * u ** 2), .7 + .25 * thread, heat)
    for k in range(9):
        x, size = -.84 + k * .21, .13 + .05 * math.sin(k * 2.4 + phase * TURN)
        lump = np.hypot((u - x) * .5, down - .985 + .035 * math.sin(k * 1.7 + phase * TURN)) < size * .72
        heat = np.where(lump, .8 + .2 * (down < .95), heat)
    return paint(np.clip(heat, 0, 1), WATER)


def gate():
    """The dragon gate: red pillars on stone feet, gilded beams with a sign, and a golden roof with raised corners."""
    parts = []
    for x in (-10, 26):
        parts += [box((x - 3.4, -16, 4.4), (x + 3.4, -13.4, 11.6), STONE_DARK), box((x - 2.7, -13.4, 5.2), (x + 2.7, -11.6, 10.8), GILT),
                  box((x - 1.9, -11.6, 6), (x + 1.9, 15.6, 10), LACQUER), box((x - 2.1, -11.6, 5.8), (x - .9, 15.6, 7), LACQUER_DARK),
                  box((x - 2.3, 5.4, 5.6), (x + 2.3, 6.6, 10.4), GILT), box((x - 2.3, 14.4, 5.6), (x + 2.3, 15.6, 10.4), GILT)]
    parts += [box((-14, 8.6, 6.4), (30, 11.4, 9.6), LACQUER), box((-14.4, 11.4, 6.2), (30.4, 12.2, 9.8), GILT), box((-14.4, 7.8, 6.2), (30.4, 8.6, 9.8), GILT),
              box((-12, 12.2, 6.8), (28, 15.6, 9.2), STONE), box((-14.6, 15.6, 6), (30.6, 17.4, 10), LACQUER), box((-14.8, 17.4, 5.6), (30.8, 18.2, 10.4), GILT_LIGHT),
              box((2.4, 7.2, 5), (13.6, 16.2, 11), GILT), box((3.4, 8.2, 4.7), (12.6, 15.2, 11.3), NAVY),
              *(box((8 - r, 11.7 - r, 4.6 - r / 9), (8 + r, 11.7 + r, 11.4 + r / 9), patch, ("z", 45), origin=(8, 11.7, 8)) for r, patch in ((2.3, GILT_LIGHT), (1.4, LACQUER)))]
    parts += [box((x, 12.6, 5.6), (x + 1.6, 15.2, 10.4), GILT) for x in (-7, -2.4, 16.8, 21.4)]
    parts += [box((-15.6, 18.2, 2.4), (31.6, 19.8, 13.6), KOI, texture="b"), box((-15.8, 17.6, 1.8), (31.8, 18.6, 14.2), KOI_DARK, texture="b"),
              box((-12.8, 19.8, 4), (28.8, 21.6, 12), KOI, texture="b"), box((-9.4, 21.6, 5.4), (25.4, 23.4, 10.6), KOI_LIGHT, texture="b"),
              box((-6.8, 23.4, 6.6), (22.8, 25.2, 9.4), STONE_LIGHT), box((6.4, 25.2, 6.4), (9.6, 28.4, 9.6), GILT_LIGHT), box((7.2, 28.4, 7.2), (8.8, 30, 8.8), LACQUER)]
    for x, way in ((-15.4, -1), (31.4, 1)):
        parts += [box((min(x, x - way * 6), 18.8, 2.8), (max(x, x - way * 6), 20.6, 13.2), KOI_LIGHT, ("z", way * 26), texture="b", origin=(x - way * 6, 19.6, 8)),
                  box((x - way * 6.4 - 1.2, 23.2, 6.2), (x - way * 6.4 + 1.2, 27.4, 9.8), GILT, ("z", -way * 18), origin=(x - way * 6.4, 23, 8))]
    return parts


def dragon(skin, light, dark, mane, gape=20):
    """The head of a dragon of the temples that looks ahead: a long snout with a round nose, antlers, whiskers, a mane."""
    def of(frm, to, patch, turn=None, origin=(8, 8, 8), glow=False):
        return box(frm, to, patch, turn, glow, "b", origin)

    def both(frm, to, patch, turn=None, origin=(8, 8, 8), glow=False, texture="b"):
        return [box(frm, to, patch, turn, glow, texture, origin), *mirrored([box(frm, to, patch, turn, glow, texture, origin)])]
    jaw, hinge = ("x", -gape), (8, 5, 6)
    head = [of((3, 5, 4), (13, 14, 17), skin), of((4.2, 14, 6), (11.8, 15.2, 16), light), of((4, 6.2, -8), (12, 11, 5), skin), of((6.4, 11, -5.6), (9.6, 12.6, 5), light),
            of((3.4, 9.4, -10), (12.6, 13, -5.8), light), of((3.7, 5, -8.6), (12.3, 6.5, 4), dark),
            of((4.6, 2, -7), (11.4, 4, 7), skin, jaw, hinge), of((5.2, 4, -6), (10.8, 4.7, 6), MOUTH, jaw, hinge), of((6.6, 4.7, -6.4), (9.4, 5.4, 4), TONGUE, jaw, hinge),
            box((6.2, -1.6, -5.4), (9.8, 2, -1), IVORY, jaw, origin=hinge), box((4.4, 1, 2), (11.6, 2, 9), IVORY, jaw, origin=hinge)]
    head += both((4.4, 11, -10.3), (6.2, 12.4, -9.4), dark)
    head += both((3.9, 2.4, -8), (5.3, 5.2, -6.4), IVORY, texture="s") + both((4, 3.6, -4), (5, 5.2, -2.8), IVORY, texture="s") + both((4, 3.8, -.6), (5, 5.2, .6), IVORY, texture="s")
    head += both((4.8, 4, -6.4), (5.8, 6.4, -5.2), IVORY, jaw, hinge, texture="s")
    head += both((2.4, 9.8, 3.2), (4, 12.8, 7), EYE, glow=True) + both((2.2, 10.4, 3), (3.5, 12.2, 4.8), PUPIL) + both((1.8, 12.6, 1.4), (5.4, 15, 8.4), mane, ("x", -14), (3, 13, 5))
    head += both((3.6, 14.6, 11), (5.4, 23.6, 12.8), GILT, ("x", 34), (4.5, 14.6, 12), texture="s") + both((3.8, 19, 11.4), (5.2, 26, 12.6), GILT_LIGHT, ("x", 66), (4.5, 19.6, 12.6), texture="s")
    head += both((3.9, 19.4, 7.4), (5.1, 20.6, 12), GILT_LIGHT, ("x", 34), (4.5, 14.6, 12), texture="s")
    head += [of((2, 3, 15), (14, 15, 20), mane), of((5.6, 13, 14), (10.4, 16, 27), mane, ("x", 34), (8, 14, 14), glow=True), of((6, 2, 14), (10, 4.4, 24), mane, ("x", -26), (8, 3, 14))]
    for y, long, angle, high in ((13.2, 11, 44, 3.2), (9.8, 13, 32, 3), (6.4, 11, 42, 3), (3.4, 9, 30, 2.6)):  # locks that blow back on both sides
        head += both((1.8, y - 2, 13), (3.8, y - 2 + high, 13 + long), mane, ("y", -angle), (3, y, 13), glow=high > 3)
    head += both((3.6, 12.6, 14), (6, 15.4, 25), mane, ("x", 22), (5, 14, 14))
    head += both((-7.4, 8.6, -7.4), (4, 9.6, -6.4), GILT_LIGHT, ("y", 34), (4, 9, -7), texture="s") + both((-8, 6.6, -5.6), (4, 7.4, -4.8), GILT, ("y", 52), (4, 7, -5), texture="s")
    return head


def dragon_body(skin, light, belly, mane):
    """One block of its body: overlapping scales, a ribbed belly and the crest along the back."""
    def of(frm, to, patch, texture="b"):
        return box(frm, to, patch, texture=texture)
    parts = [of((3.2, 3.6, 0), (12.8, 12.6, 16), skin), of((4.4, 2.6, 0), (11.6, 3.8, 16), belly, "s")]
    for z in (0, 5.4, 10.8):
        parts += [box((2.6, 5, z), (13.4, 12.2, z + 3), light, glow=True, texture="b"), box((4.4, 12.2, z), (11.6, 13.4, z + 3), light, glow=True, texture="b"),
                  of((4, 2.2, z + .6), (12, 3, z + 2.4), IVORY_DARK, "s"), of((7, 13, z + .6), (9, 17.4, z + 4.2), mane)]
    return parts


def koi_tail():
    """The tail of the dragon is still the tail of a fish: two flame-coloured lobes."""
    parts = [box((4.6, 5, 0), (11.4, 11.4, 5), KOI, texture="b"), box((6, 6.4, 5), (10, 10, 9), KOI_LIGHT, texture="b")]
    for angle, long, patch in ((54, 16, KOI_DARK), (43, 19, FLAME), (32, 17, FLAME), (21, 13, KOI_LIGHT), (10, 9, FLAME)):
        for way in (1, -1):
            parts.append(box((7.1 + angle / 100, 6.3, 6), (8.9 - angle / 100, 10, 6 + long), patch, ("x", way * angle), glow=patch == KOI_LIGHT, texture="b", origin=(8, 8.2, 6)))
    return parts


def jadeit_rybia_luska():
    """One golden scale."""
    return drawn(16, [((236, 150, 40), [(-.7, -.5), (0, -.86), (.7, -.5), (.72, .1), (0, .88), (-.72, .1)], "soft"), ((255, 226, 128), [(-.4, -.4), (0, -.62), (.4, -.4), (.34, .06), (0, .42), (-.34, .06)], "soft")])


# ---------------------------------------------------------------- 108 the lotus sprite: petal by petal, then the whole flower

def jadeit_platek():
    """One petal of the lotus, its point at the top: pale at the root, deep pink at the tip, with veins."""
    w, h = 48, 64
    u, v = plane(w, h)
    up = (1 - v) / 2
    wide = 1.62 * np.clip(up + .02, 0, 1) ** .42 * np.clip(.97 - up, 0, 1) ** .72
    d = np.abs(u) / np.maximum(wide, 1e-3)
    heat = .9 - .5 * up ** 1.5 + .07 * (u / np.maximum(wide, 1e-3) < -.2) - .1 * d ** 3
    fan = np.abs(u / np.maximum(wide, 1e-3)) * 4
    heat = np.where((np.abs(fan - np.round(fan)) < .11) & (up > .08) & (up < .9), heat - .12, heat)
    heat = np.where(d > .84, heat + .1, heat)
    body = d < 1
    out = paint(np.where(body, np.clip(heat, .2, 1), 0), PETAL, 12)
    out[..., 3] = np.where(body, 1, 0)
    rim = np.zeros_like(body)
    for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        rim |= np.roll(body, (dy, dx), (0, 1))
    rim[0] = False
    return over(out, tone(rim & ~body, (124, 24, 74)))


def jadeit_lotos():
    """The open lotus seen from above, made of light: three wreaths of petals around a golden heart."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(u, -v) / TURN
    out = np.zeros((n, n, 4))
    for count, reach, inner, shift, base in ((10, .97, .3, 0, .46), (9, .74, .2, .5, .62), (7, .5, .1, .2, .78)):
        turn = (a * count + shift) % 1 - .5
        s = np.clip((r - inner * .4) / (reach - inner * .4), 0, 1)
        half = .5 * np.clip(s + .1, 0, 1) ** .3 * np.clip(1 - s, 0, 1) ** .5 * 1.5
        d = np.abs(turn) / np.maximum(half, 1e-3)
        body = (d < 1) & (r < reach) & (r > inner * .4)
        heat = np.where(body, base + .34 * (1 - s) - .16 * d ** 3 + .08 * (np.abs(turn) < .03), 0)
        layer = paint(np.clip(heat, 0, 1), PETAL, 12)
        layer[..., 3] = np.where(body, 1, 0)
        out = over(layer, over(tone(blur(body.astype(float), 1.2) * (r < reach + .04), (120, 24, 74), .75), out))
    heart = np.where(r < .17, 1 - r * 2.2, 0) + np.where((r > .17) & (r < .25) & (np.abs((a * 18) % 1 - .5) < .24), .8, 0)
    return halo(over(paint(np.clip(heart, 0, 1), GOLD), out), (255, 176, 206), 4, .5)


def jadeit_lisc_lotosu():
    """A leaf of the lotus as it lies on water: round, with a cut and veins that run to its rim."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, v)) % 360
    rim = .93 + .025 * np.sin(np.radians(a * 9))
    body = (r < rim) & ~((np.abs((a + 180) % 360 - 180) < 13) & (r > .1))
    vein = np.minimum(np.abs((a / 30) % 1 - .5) * 30, 99) * r < 1.5
    heat = np.where(body, .42 + .1 * noise((n, n), (6, 6), 4) + .08 * (v < 0) + .22 * vein + .2 * (r > rim - .07) - .1 * ((r > .55) & (r < .6)), 0)
    out = paint(np.clip(heat, 0, 1), JADE)
    return over(out, tone(np.clip(blur(body.astype(float), .7) * 1.6, 0, 1), (8, 52, 44)))


# ---------------------------------------------------------------- 109 the jade crane: a bow, a spear, and folded paper

PAPER, PAPER_LIGHT, PAPER_DARK, PAPER_BACK, PAPER_SHADE, PAPER_EDGE = (44, 176, 130), (104, 224, 176), (18, 104, 84), (246, 244, 226), (206, 214, 190), (236, 255, 240)


def printed(pixels, step=9):
    """Little golden waves on jade paper, wherever the picture shows its green side."""
    h, w = pixels.shape[:2]
    y, x = np.mgrid[0:h, 0:w]
    green = (pixels[..., 1] > pixels[..., 0] * 1.35) & (pixels[..., 3] > .9) & (pixels[..., 1] > .3)
    row = y // (step // 2)
    away = np.hypot((x + row % 2 * step / 2) % step - step / 2, (y % (step // 2)) - step // 2 + 1)
    wave = green & ((np.abs(away - step * .42) < .55) | (away < .8))
    out = pixels.copy()
    out[wave, :3] = out[wave, :3] * .35 + np.array((255, 214, 104)) / 255 * .65
    return out


def jadeit_zurawik(phase):
    """A crane folded from printed paper, seen from the side, its wings up and half way down."""
    high = -.94 if phase < .5 else -.42
    near, far = (-.3 if phase < .5 else -.62, high), (.36 if phase < .5 else .5, high + .1)
    parts = [(PAPER_DARK, [(-.12, .2), (.3, .12), far]), ((12, 78, 66), [(.1, .16), (.3, .12), far]),
             (PAPER, [(-.2, .3), (-.04, .08), (-.94, -.4)]), (PAPER_DARK, [(-.2, .3), (-.3, .1), (-.94, -.4)]),
             (PAPER, [(.02, .3), (.2, .08), (.66, -.56)]), (PAPER_LIGHT, [(.02, .1), (.2, .08), (.66, -.56)]),
             (PAPER_BACK, [(.56, -.42), (.66, -.58), (.76, -.46)]), ((216, 54, 50), [(.58, -.5), (.66, -.6), (.72, -.52)]), ((250, 192, 62), [(.68, -.54), (.76, -.44), (.98, -.3)]),
             (PAPER, [(-.34, .1), (0, .62), (0, -.02)]), (PAPER_DARK, [(.32, .1), (0, .62), (0, -.02)]), (PAPER_LIGHT, [(-.34, .1), (0, -.02), (.32, .1), (0, .22)]),
             (PAPER_LIGHT, [(-.36, .14), (-.02, .16), near]), (PAPER, [(-.02, .16), (.26, .1), near]),
             (PAPER_EDGE, [(-.36, .14), near], .03), (PAPER_EDGE, [(.26, .1), near], .025), (PAPER_EDGE, [(-.02, .16), near], .018)]
    return printed(drawn(96, parts, line=.4))


def paper(stage):
    """The sheet the great crane is folded from: a square, folded once, folded to a kite."""
    if stage == 0:
        parts = [(PAPER, [(0, -.94), (.94, 0), (0, .94), (-.94, 0)]), (PAPER_LIGHT, [(0, -.94), (0, .0), (-.94, 0)]), (PAPER_LIGHT, [(0, .94), (0, 0), (.94, 0)]),
                 (PAPER_EDGE, [(0, -.94), (0, .94)], .035), (PAPER_EDGE, [(-.94, 0), (.94, 0)], .035)]
    elif stage == 1:
        parts = [(PAPER_BACK, [(-.96, .34), (.9, .34), (.1, -.72)]), (PAPER_LIGHT, [(-.94, .42), (-.04, .42), (-.04, -.62)]), (PAPER, [(.9, .42), (-.04, .42), (-.04, -.62)]),
                 (PAPER_EDGE, [(-.94, .42), (-.04, -.62), (.9, .42)], .03)]
    else:
        parts = [(PAPER_DARK, [(-.2, .1), (-.12, .92), (.02, .1)]), (PAPER, [(.2, .1), (.12, .92), (-.02, .1)]),
                 (PAPER_LIGHT, [(0, -.94), (-.46, .02), (0, .3)]), (PAPER, [(0, -.94), (.46, .02), (0, .3)]), (PAPER_BACK, [(-.46, .02), (0, .3), (0, .06)]), (PAPER_SHADE, [(.46, .02), (0, .3), (0, .06)]),
                 (PAPER_EDGE, [(0, -.94), (-.46, .02)], .03), (PAPER_EDGE, [(0, -.94), (0, .06)], .025)]
    return printed(drawn(64, parts, line=.4))


def jadeit_skrzydlo():
    """The way of a wing that cuts: long feathers side by side, ivory at their ends, thinning out behind."""
    n = 96
    u, v, r, late = swept(n, 165)
    out = np.zeros((n, n, 4))
    count = 11
    lane = np.clip((late * count).astype(int), 0, count - 1)
    inside = np.abs(late * count - lane - .5) * 2
    tip = .97 - .03 * lane - .1 * inside ** 2.4
    root = .3 + .014 * lane
    body = (late < 1) & (r < tip) & (r > root)
    along = np.clip((r - root) / np.maximum(tip - root, .01), 0, 1)
    feather = np.where(along > .66, 0, 1)
    green = paint(np.where(body, .8 - .34 * along - .12 * (inside > .8) + .12 * (inside < .14), 0), JADE)
    pale = paint(np.where(body, .72 + .25 * soft(along, .6, 1) - .16 * (inside > .84), 0), IVORY_RAMP)
    out = np.where((feather == 1)[..., None], green, pale)
    out[..., 3] = np.where(body, np.where(along > .97, .9, 1) * np.clip(1.25 - late * 1.1, 0, 1), 0)
    edge = np.where((np.abs(r - .965) < .018) & (late < .8), np.clip(1 - late, 0, 1) ** .8, 0)
    return over(paint(edge, GOLD), out)


# ---------------------------------------------------------------- 110 the fox with nine fires

def jadeit_ognik(phase):
    """A fox fire: a round flame with a curl at its tip, and two eyes shut in a smile."""
    n = 48
    u, v = grid(n)
    up = soft(-v, -.12, .96)
    x = u - .2 * np.sin(TURN * (phase + v * .4)) * up - .08 * up
    round_ = np.sqrt(np.clip(.37 - (v - .3) ** 2 * .9, 0, 1))
    wide = np.where(v > .12, round_, .592 * np.clip(1 - up, 0, 1) ** .74 * (1 + .34 * up * np.sin(TURN * (phase * 2 + v * 1.2))))
    d = np.abs(x) / np.maximum(wide, 1e-3)
    heat = np.where((d < 1) & (v < .94), 1.02 - .66 * d ** 1.5 - .3 * up, 0)
    for k in range(3):  # sparks that leave its tip
        t = (phase + k / 3) % 1
        heat = np.where(np.hypot(u - .36 * math.sin(k * 2.2 + 1), v + .3 + t * .6) < .1 * (1 - t) + .02, .72, heat)
    out = paint(np.clip(np.maximum(heat, blur(heat, 2.2) * .3), 0, 1), JADE)
    for way in (-1, 1):
        lid = (np.abs(np.hypot(u - way * .22, v - .42) - .13) < .045) & (v < .42)
        out = over(tone(lid, (10, 70, 58)), out)
    return out


def mask(wink):
    """The mask of a fox: ivory lacquer, red strokes, golden eyes that know something. One of them can wink."""
    ivory, shade, red, dark, gold, jade = (246, 238, 218), (214, 198, 170), (206, 40, 44), (40, 16, 26), (250, 190, 60), (60, 214, 158)
    fire = []
    for way in (-1, 1):  # jade flames that lick around it
        for x, y, tall, lean, colour in ((.6, .5, .5, .36, (18, 120, 96)), (.78, .3, .72, .22, (30, 160, 120)), (.66, .1, .84, .3, (18, 120, 96)), (.34, .74, .3, .34, (30, 160, 120))):
            fire.append((colour, [(way * (x - .2), y), (way * (x + .02), y + .16), (way * (x + .24), y - tall * .2), (way * (x + lean), y - tall), (way * (x + .06), y - tall * .5)], "soft"))
    parts = fire + [
        (ivory, [(-.9, -.99), (-.26, -.5), (-.8, -.1)]), (red, [(-.82, -.86), (-.4, -.52), (-.74, -.26)]), (dark, [(-.76, -.7), (-.5, -.5), (-.7, -.36)]),
        (ivory, [(.9, -.99), (.26, -.5), (.8, -.1)]), (red, [(.82, -.86), (.4, -.52), (.74, -.26)]), (dark, [(.76, -.7), (.5, -.5), (.7, -.36)]),
        (shade, [(-.72, -.1), (-.97, .22), (-.56, .34)]), (shade, [(.72, -.1), (.97, .22), (.56, .34)]),
        (ivory, [(0, -.62), (.5, -.56), (.82, -.16), (.68, .3), (.34, .62), (.14, .96), (-.14, .96), (-.34, .62), (-.68, .3), (-.82, -.16), (-.5, -.56)], "soft"),
        (shade, [(-.2, .3), (.2, .3), (.3, .66), (0, .92), (-.3, .66)], "soft"), (ivory, [(-.16, .02), (.16, .02), (.2, .5), (0, .62), (-.2, .5)], "soft"),
        (red, [(0, -.58), (.12, -.34), (0, -.16), (-.12, -.34)], "soft"), (gold, (0, -.36, .05, .07)),
        (red, [(-.2, -.5), (-.34, -.3), (-.42, -.34)], (.08, .02)), (red, [(.2, -.5), (.34, -.3), (.42, -.34)], (.08, .02)),
        (dark, [(-.12, .5), (.12, .5), (0, .64)], "soft"), (dark, [(0, .6), (0, .7)], .035),
        (dark, [(0, .7), (-.16, .78), (-.36, .66), (-.46, .5)], .045), (dark, [(0, .7), (.16, .78), (.36, .66), (.46, .5)], .045)]
    for way in (-1, 1):
        parts += [(red, [(way * .6, .2), (way * .92, .14)], (.05, .02)), (red, [(way * .58, .3), (way * .9, .3)], (.05, .02)), (red, [(way * .54, .4), (way * .8, .46)], (.05, .02))]
        if wink and way == 1:
            parts += [(red, [(.12, .1), (.36, -.2), (.68, -.06)], .07), (dark, [(.16, .1), (.38, -.1), (.62, .06)], .08)]
            continue
        parts += [(red, [(way * .08, .2), (way * .3, -.24), (way * .76, -.34), (way * .62, .1), (way * .3, .22)], "soft"),
                  (dark, [(way * .13, .15), (way * .34, -.16), (way * .7, -.27), (way * .56, .06), (way * .3, .17)], "soft"),
                  (gold, [(way * .24, .08), (way * .38, -.12), (way * .6, -.18), (way * .5, .03), (way * .34, .1)], "soft"), (dark, (way * .42, -.05, .045, .12)), ((255, 255, 244), (way * .38, -.1, .035, .035))]
    parts += [(jade, (0, -.74, .09, .09)), (gold, [(-.12, -.7), (0, -.6), (.12, -.7)], .05)]
    return halo(drawn(96, smaller(parts, .89), glow=(gold,)), (96, 255, 204), 4, .55)


# ---------------------------------------------------------------- 111 the bamboo pangolin: a ball, a volley of scales, a saw

def jadeit_luska():
    """One scale of his armour: a ridged shield with a gilded edge."""
    outline = [(0, -.95), (.46, -.52), (.64, .08), (.4, .68), (0, .94), (-.4, .68), (-.64, .08), (-.46, -.52)]
    return drawn(32, [((232, 172, 50), outline, "soft"), ((112, 188, 70), [(x * .74, y * .78 + .02) for x, y in outline], "soft"),
                      ((58, 134, 62), [(x * .4 + .2, y * .7 + .06) for x, y in outline], "soft"), ((198, 236, 120), [(-.02, -.62), (-.04, .0), (0, .62)], (.12, .05))])


def jadeit_pila(phase):
    """A saw of scales that turns clockwise: two wreaths of twelve, their points ahead, and a hole for the one who rolls."""
    n, teeth = 96, 12
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(u, -v) / TURN - phase / teeth) % 1
    out = np.zeros((n, n, 4))
    rows = ((.56, .985, 0, ((24, 112, 80), (44, 168, 116), (112, 222, 164)), .85), (.42, .8, .5, ((78, 150, 52), (128, 200, 76), (204, 242, 128)), .7), (.3, .6, 0, ((30, 128, 88), (60, 186, 128), (150, 236, 184)), .5))
    for low, high, shift, (dark, mid, light), lean in rows:
        s = np.clip((r - low) / (high - low), 0, 1)
        t = (a * teeth + shift - s ** 1.4 * lean) % 1 - .5
        half = .54 * np.clip(1 - s, 0, 1) ** .5
        body = (r > low) & (r < high) & (np.abs(t) < half)
        side = t / np.maximum(half, 1e-3)
        colour = np.where((side < -.12)[..., None], np.array(mid), np.array(dark)) / 255.
        colour = np.where((np.abs(side + .16) < .16)[..., None], np.array(light) / 255., colour)
        colour = np.where((np.abs(side) > .74)[..., None], np.array((246, 190, 64)) / 255., colour)
        layer = np.concatenate([colour, body[..., None].astype(float)], axis=-1)
        out = over(layer, over(tone(np.clip(blur(body.astype(float), .8) * 1.8, 0, 1) * (r > low - .03), (10, 44, 34)), out))
    hub = (r > .3) & (r < .37)
    out = over(tone(hub, (250, 200, 84)), over(tone((r > .28) & (r < .39), (84, 48, 10)), out))
    streak = np.where((r > .86) & (r < .9), soft((a * 3 + .1) % 1, .35, 1), 0)
    return over(paint(streak * .9, JADE), out)


# ---------------------------------------------------------------- 112 the imperial centipede: a procession that closes its ring

def jadeit_slady():
    """The marks of a hundred feet: two rows of little dashes."""
    n = 32
    u, v = grid(n)
    row = (np.abs(np.abs(u) - .52 - .06 * np.sin(v * 9)) < .17) & (np.abs((v * 4) % 1 - .5) < .2)
    inner = (np.abs(np.abs(u) - .5) < .08) & (np.abs((v * 4) % 1 - .5) < .1)
    return paint(np.where(row, .55, 0) + np.where(inner, .35, 0), GOLD)


def lantern(x=8.0, y=8.0, k=1.0):
    """A red paper lantern that shines, hung from (x, y); `k` is its size."""
    def at(frm, to, patch, glow=False):
        return box(tuple(o + c * k for o, c in zip((x, y, 8), frm)), tuple(o + c * k for o, c in zip((x, y, 8), to)), patch, glow=glow)
    return [at((-2.6, -1, -2.6), (2.6, 0, 2.6), GILT), at((-3.6, -7, -3.6), (3.6, -1, 3.6), LACQUER, True), at((-4.2, -5.8, -3), (4.2, -2.2, 3), LACQUER, True), at((-3, -5.8, -4.2), (3, -2.2, 4.2), LACQUER, True),
            at((-1.2, -5.6, -4.4), (1.2, -2.4, 4.4), GILT_LIGHT, True), at((-4.4, -5.6, -1.2), (4.4, -2.4, 1.2), GILT_LIGHT, True), at((-2.6, -8, -2.6), (2.6, -7, 2.6), GILT), at((-.7, -11.5, -.7), (.7, -8, .7), LACQUER_DARK)]


def segment(lit):
    """A ring of the imperial centipede that walks ahead: a gilded jade plate, a navy body, four golden legs, and a lantern on every other one."""
    parts = [box((3.4, 2, .6), (12.6, 7, 15.4), NAVY), box((2.4, 6, 0), (13.6, 9, 14.6), STONE), box((3.6, 9, .8), (12.4, 11, 13.8), MOSS, glow=True, texture="b"), box((5.4, 11, 2), (10.6, 12.2, 12.6), SCALE_LIGHT, glow=True, texture="b"),
             box((2.1, 6.2, 13.8), (13.9, 9.4, 15.2), GILT_LIGHT, glow=True), box((3.4, 9.2, 13), (12.6, 11.3, 14.2), GILT)]
    for z in (3.6, 10.4):
        for leg in (box((-4, 4.6, z), (3.4, 6.2, z + 1.8), GILT, ("z", 16), origin=(3.4, 5.4, 8)), box((-5, -1.6, z + .2), (-3.4, 4.2, z + 1.6), GILT_LIGHT, ("z", -10), origin=(-4, 4, 8))):
            parts += [leg, *mirrored([leg])]
    if lit:
        parts += [box((7.3, 12, 7.3), (8.7, 26, 8.7), GILT), box((3.6, 25, 7.4), (8.7, 26.2, 8.6), GILT), *lantern(4.2, 25, 1.05)]
    return parts


def centipede():
    """Its head: a crown with a red stone, long feelers, and jaws like a pair of sickles."""
    parts = [box((1.6, 2, 0), (14.4, 10, 14), NAVY), box((.8, 8.6, -1), (15.2, 12.4, 14.6), STONE), box((2.8, 12.4, 1), (13.2, 14.6, 13), MOSS, glow=True, texture="b"),
             box((.4, 8, -2), (15.6, 10, 0), GILT_LIGHT, glow=True), box((5, 14.6, 1.6), (11, 17, 5), GILT), box((6.6, 17, 1.8), (9.4, 21, 4.6), GILT_LIGHT), box((6.8, 15.6, .8), (9.2, 19, 2), LACQUER, glow=True)]
    side = [box((1.8, 5, -1.2), (5.2, 8, .4), EYE, glow=True, texture="b"), box((3.4, 5.2, -1.6), (4.8, 7.2, -.6), PUPIL, texture="b"),
            box((3.6, 15, 1.8), (5.4, 20, 4.4), GILT, ("z", 14), origin=(5, 15, 3)),
            box((.6, 1.6, -6), (3.4, 4, 2), IVORY, ("y", -24), origin=(2, 3, 2)), box((3, 1.8, -11), (4.8, 3.8, -5), IVORY, ("y", 20), origin=(3.6, 3, -5)),
            box((3.6, 13, -9), (4.6, 14, 1), GILT_LIGHT, ("x", 24), origin=(4, 13.4, 1)), box((2.6, 17, -15), (3.8, 18.2, -7), GILT, ("x", -8), origin=(3.2, 17.4, -8)),
            box((-4.4, 3.4, 5), (1.6, 5.2, 7), GILT, ("z", 18), origin=(1.6, 4.4, 6)), box((-4.4, 3.4, 10), (1.6, 5.2, 12), GILT, ("z", 18), origin=(1.6, 4.4, 11))]
    return parts + side + mirrored(side)


# ---------------------------------------------------------------- 113 the flying squirrel: nuts from above, the last one as large as a house

def acorn():
    """An acorn with its point down, a rough cap and a leaf on the stalk; 34 pixels high."""
    parts = []

    def round_(y0, y1, r, patch, glow=False):  # a slice of the nut: two boxes make eight corners
        parts.extend([box((8 - r, y0, 8 - r * .72), (8 + r, y1, 8 + r * .72), patch, glow=glow, texture="b"), box((8 - r * .72, y0, 8 - r), (8 + r * .72, y1, 8 + r), patch, glow=glow, texture="b")])
    for y0, y1, r, patch in ((-9.6, -7.4, 1.6, NUT_DARK), (-7.4, -5, 4.2, NUT), (-5, -1, 7, NUT), (-1, 6, 8.6, NUT), (5, 8.6, 10.4, SHELL), (8.6, 11.8, 9.2, NUT_DARK), (11.8, 14, 6, SHELL), (14, 15, 3, NUT_DARK)):
        round_(y0, y1, r, patch)
    for angle in (0, 90, 180, 270):  # light on its shell, whichever side one looks at
        parts += [box((1.4, -.6, -.8), (4.4, 4.8, 1), NUT_LIGHT, ("y", angle), glow=True, texture="b"), box((2.4, -4.2, .8), (4.8, -.6, 2.4), NUT_LIGHT, ("y", angle), glow=True, texture="b")]
    parts += [
              box((7, 14.6, 7), (9, 21, 9), SHELL, ("z", -14), texture="b", origin=(8, 15, 8)), box((9, 17.4, 5.8), (18, 18.6, 10.2), MOSS, ("z", 24), glow=True, texture="b", origin=(9, 18, 8)),
              box((9.4, 18.5, 7.4), (18.4, 19.1, 8.6), STALK_LIGHT, ("z", 24), origin=(9, 18, 8))]
    for k in range(8):  # knobs on the cap
        parts.append(box((7, 6.4, -3.2), (9, 8, -2), NUT, ("y", 45 * k + 12), texture="b"))
    return parts


def jadeit_guz():
    """The bump on a head that a nut has met, with a plaster on it."""
    return drawn(32, [((238, 92, 108), [(-.86, .92), (-.84, .2), (-.5, -.5), (0, -.74), (.5, -.5), (.84, .2), (.86, .92)], "soft"), ((255, 176, 176), (-.36, -.2, .2, .26, 24)),
                      ((248, 222, 176), [(-.5, .46), (.5, .02)], .42), ((216, 178, 126), [(-.12, .3), (.12, .19)], .4), ((168, 122, 84), (-.4, .42, .05, .05)), ((168, 122, 84), (.4, .06, .05, .05))])


def jadeit_cien():
    """The shadow of something large that is on its way down."""
    u, v = grid(32)
    return tone(np.where(np.hypot(u, v) < .95, np.round(soft(np.hypot(u, v), 1.02, .5) * 4) / 4, 0), (8, 18, 12), .62)


def jadeit_drzewo_widmo():
    """A tree nobody else can see: only a dashed line around it, and the nuts it is full of."""
    n = 96
    u, v = grid(n)
    crown = np.zeros((n, n), bool)
    for x, y, r in ((0, -.5, .42), (-.44, -.3, .36), (.44, -.3, .36), (-.24, -.04, .36), (.26, -.04, .36), (-.62, -.02, .24), (.62, -.02, .24)):
        crown |= np.hypot(u - x, v - y) < r
    trunk = (np.abs(u) < .1 + .16 * soft(v, .62, 1) ** 2) & (v > .2) & (v < .97)
    whole = (crown | trunk).astype(float)
    edge = (blur(whole, 1.6) > .3) & (blur(whole, 1.6) < .72)
    dash = (np.arctan2(v + .2, u) / TURN * 34) % 1 < .62
    dash = np.where(trunk | (v > .34), (v * 9) % 1 < .62, dash)
    heat = np.where(whole > .5, .2 + .07 * noise((n, n), (8, 8), 3), 0)
    heat = np.where(edge & dash, .93, heat)
    out = paint(heat, BAMBOO)
    out[..., 3] = np.where(edge & dash, 1, np.where(whole > .5, .42, 0))
    nut = lambda x, y: [((236, 178, 104), [(x - .07, y), (x + .07, y), (x, y + .16)], "soft"), ((150, 96, 52), [(x - .09, y - .05), (x + .09, y - .05), (x + .07, y + .03), (x - .07, y + .03)])]
    nuts = drawn(n, [part for x, y in ((-.4, -.3), (.02, -.56), (.42, -.34), (-.14, -.1), (.24, .02), (-.56, .02), (.6, -.02)) for part in nut(x, y)])
    return over(nuts, out)


# ---------------------------------------------------------------- 114 the guardian of the pagoda: bows, a gong, a tower, a bell

def jadeit_dlonie():
    """Two open hands of stone that push, with a golden ring in each palm."""
    stone, light, dark = (58, 150, 112), (120, 212, 162), (26, 92, 72)
    hand = [(stone, [(.14, .34), (-.02, .1)], .17), (light, [(.13, .3), (0, .1)], .05)]
    for x0, x1, top in ((.3, .24, -.56), (.45, .44, -.76), (.6, .63, -.7), (.74, .82, -.46)):
        hand += [(stone, [(x0, .1), (x1, top)], .15), (light, [(x0 - .03, 0), (x1 - .03, top + .02)], .045)]
    hand += [(stone, [(.2, 0), (.82, 0), (.8, .5), (.68, .64), (.34, .64), (.2, .44)], "soft"), (dark, [(.3, .5), (.5, .44), (.72, .5)], .035),
             ((250, 196, 70), [(.28, .64), (.74, .64), (.78, .86), (.24, .86)]), ((206, 44, 46), [(.27, .72), (.755, .72), (.765, .78), (.26, .78)]),
             ((255, 214, 96), (.5, .22, .17, .17)), (dark, (.5, .22, .1, .1)), ((255, 214, 96), (.5, .22, .045, .045))]
    return drawn(64, hand, mirror=True, glow=((255, 214, 96),))


def jadeit_gong():
    """The gong he carries on his chest."""
    n = 64
    u, v = grid(n)
    r = np.hypot(u, v)
    lit = .5 + .26 * np.clip(-(u * .5 + v * .8), -1, 1)
    heat = np.where(r < .92, lit, 0)
    for at, wide, change in ((.86, .06, .22), (.72, .02, -.22), (.5, .02, -.2), (.44, .03, .16), (.3, .02, -.24)):
        heat = np.where((np.abs(r - at) < wide), heat + change, heat)
    heat = np.where(r < .27, .7 + .3 * np.clip(-(u + v) * 2.2, -1, 1), heat)
    knob = (np.abs(r - .61) < .05) & (np.abs((np.arctan2(v, u) / TURN * 12) % 1 - .5) < .2)
    heat = np.where(knob, .96, heat)
    out = paint(np.clip(heat, 0, 1), ((0, 92, 48, 8, 0), (.12, 120, 62, 12, 1), (.4, 186, 112, 28, 1), (.62, 236, 170, 54, 1), (.84, 255, 226, 124, 1), (1, 255, 250, 216, 1)), 12)
    return over(out, tone(r < .97, (70, 34, 8)))


def jadeit_fala():
    """The voice of the bell as it runs along the ground: two rings with little clouds between them."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(u, -v) / TURN) % 1
    heat = np.where(np.abs(r - .93) < .035, 1, 0) + np.where(np.abs(r - .62) < .014, .66, 0)
    t = (a * 16) % 1 - .5
    x, y = t * 2 * math.pi * .78 / 16, r - .76
    curl = np.hypot(x - .02, y - .01)
    heat = np.maximum(heat, np.where((np.abs(curl - .075) < .02) & ~((x > .02) & (y < -.01)), .82, 0))
    heat = np.maximum(heat, np.where((np.abs(curl - .028) < .018), .82, 0))
    heat = np.maximum(heat, np.where((np.abs(y + .07) < .014) & (x > -.02), .74, 0))
    return paint(np.maximum(heat, blur(np.clip(heat, 0, 1), 2) * .5), GOLD)


def storey():
    """One floor of a pagoda: red pillars, ivory walls with golden windows, a jade roof with raised corners and bells."""
    parts = [box((-5.5, 8, -5.5), (21.5, 9.6, 21.5), STONE_DARK), box((-3.4, 9.6, -3.4), (19.4, 19, 19.4), IVORY)]
    for x in (-4.6, 18.2):
        for z in (-4.6, 18.2):
            parts.append(box((x, 9.6, z), (x + 2.4, 19, z + 2.4), LACQUER))
    parts += [box((1.6, 10.6, -4), (14.4, 17.6, 20), GILT), box((2.6, 11.4, -4.2), (13.4, 16.8, 20.2), NAVY), box((-4, 10.6, 1.6), (20, 17.6, 14.4), GILT), box((-4.2, 11.4, 2.6), (20.2, 16.8, 13.4), NAVY)]
    for c in (5.4, 9.4):  # the lattice of the windows
        parts += [box((c, 11.4, -4.4), (c + 1.2, 16.8, 20.4), GILT_LIGHT, glow=True), box((-4.4, 11.4, c), (20.4, 16.8, c + 1.2), GILT_LIGHT, glow=True)]
    for y in (12.8, 14.6):
        parts += [box((2.6, y, -4.4), (13.4, y + .8, 20.4), GILT_LIGHT, glow=True), box((-4.4, y, 2.6), (20.4, y + .8, 13.4), GILT_LIGHT, glow=True)]
    parts += [
              box((-5.4, 18, -5.4), (21.4, 20, 21.4), LACQUER), box((-12.6, 19.6, -12.6), (28.6, 20.8, 28.6), LACQUER_DARK),
              box((-14, 20.8, -14), (30, 22.4, 30), STONE), box((-14.4, 20.4, -14.4), (30.4, 21.2, 30.4), GILT_LIGHT), box((-10.4, 22.4, -10.4), (26.4, 24.2, 26.4), STONE), box((-7, 24.2, -7), (23, 26, 23), STONE_LIGHT)]
    for x in (-16, 27.6):
        for z in (-16, 27.6):
            inner = lambda c: c + (3.4 if c < 8 else -3.4)
            parts += [box((x, 21.6, z), (x + 4.4, 24.6, z + 4.4), GILT), box((inner(x), 22, inner(z)), (inner(x) + 4.4, 24, inner(z) + 4.4), STONE_LIGHT),
                      box((x + 1, 16.6, z + 1), (x + 3.4, 19.6, z + 3.4), GILT_LIGHT, glow=True)]
    return parts


def spire():
    """What crowns the pagoda: rings of gold that grow smaller, and a red pearl."""
    return [box((8 - r, y, 8 - r), (8 + r, y + h, 8 + r), patch, glow=patch == GILT_LIGHT) for y, h, r, patch in (
        (8, 2, 5, STONE), (10, 1.6, 3.4, GILT), (11.6, 12, .9, GILT), (12.6, 1.6, 3.4, GILT_LIGHT), (15.4, 1.5, 2.9, GILT), (18, 1.4, 2.4, GILT_LIGHT), (20.4, 1.3, 1.9, GILT), (23.4, 3.4, 1.8, LACQUER), (26.8, 2.6, .8, GILT_LIGHT))]


def bell():
    """A temple bell, 3 blocks high and hollow for the eye: eight-sided, bronze gone green, gilded bands, rows of studs."""
    parts = []

    def ring_(y0, y1, r, patch, texture="b"):
        parts.extend(box((8 - r, y0, 8 - r * .414), (8 + r, y1, 8 + r * .414), patch, ("y", angle) if angle else None, texture=texture) for angle in (0, 45, 90, 135))
    for y0, y1, r, patch, texture in ((-16, -12.6, 20.4, GILT, "s"), (-12.6, -9.6, 19, SCALE_DARK, "b"), (-9.6, 9, 18, SCALE, "b"), (-1.6, .6, 18.7, GILT, "s"), (9, 17, 17, SCALE, "b"), (8.4, 9.8, 17.7, GILT, "s"),
                                      (17, 21, 15, SCALE_DARK, "b"), (21, 24, 11, SCALE, "b"), (24, 26, 6.4, GILT, "s")):
        ring_(y0, y1, r, patch, texture)
    for angle in range(0, 360, 45):
        for y in (11.4, 14.2):
            for x in (4.4, 10):
                parts.append(box((x, y, -10.2), (x + 1.7, y + 1.7, -8.6), GILT_LIGHT, ("y", angle), glow=True))
    parts += [box((-11.6, -8.6, 4), (-8, -.6 - 1.6, 12), GILT_LIGHT, glow=True), box((-12, -7, 5.6), (-8, -3.8, 10.4), GILT),
              box((3.6, 26, 6.8), (5.8, 31, 9.2), GILT), box((10.2, 26, 6.8), (12.4, 31, 9.2), GILT), box((3.6, 29.6, 6.8), (12.4, 32, 9.2), GILT_LIGHT)]
    return parts


def log():
    """The beam that strikes the bell, on two ropes."""
    parts = [box((-16, 4.6, 4.6), (30, 11.4, 11.4), NUT, texture="b"), box((-14, 11, 5.6), (28, 12, 10.4), NUT_LIGHT, texture="b"), box((28, 4, 4), (32, 12, 12), GILT), box((-16, 4.2, 4.2), (-13.6, 11.8, 11.8), GILT)]
    for x in (-6, 18):
        parts += [box((x, 4, 4), (x + 2.6, 12, 12), LACQUER), box((x + .7, 12, 7.4), (x + 1.9, 32, 8.6), IVORY_DARK)]
    return parts


# ---------------------------------------------------------------- 115 the ronin: one breath, one stroke of the brush, one sign

def bristles(lane, seed, count=14, least=.35):
    """How far each hair of a dry brush still paints, `least` to 1; `lane` 0..1 runs across the brush."""
    return np.random.default_rng(seed).uniform(least, 1, count)[np.clip((lane * count).astype(int), 0, count - 1)]


def jadeit_fala_ciecia():
    """His cut as it runs along the ground, seen from the side: a standing crescent with its edge ahead, torn behind."""
    w, h = 64, 96
    u, v = plane(w, h)
    span = np.clip(1 - v ** 2, 0, 1)
    front = -.5 + 1.44 * span ** .8
    reach = (.34 + 1.5 * bristles((v + 1) / 2, 4, 26, .1)) * span ** .7 + .01
    late = (front - u) / reach
    heat = np.where((late > 0) & (late < 1), .74 - .56 * late, 0)
    heat = np.where((late > 0) & (front - u < .2 * span ** .6), 1, heat)
    ink = tone(np.clip(blur((heat > 0).astype(float), .8) * 1.7, 0, 1), (4, 44, 38), .8)
    return over(paint(heat, JADE), ink)


def jadeit_zamach():
    """His flat cut, a stroke of the same brush: white at the edge, ragged at its end."""
    n = 96
    u, v, r, late = swept(n, 205)
    lane = soft(r, .5, .97)
    s = late / (bristles(lane, 11, 13, .3) * (.45 + .55 * lane))
    heat = np.where((s < 1) & (r > .5 + .16 * late) & (r < .97), (.86 - .6 * s) * (.6 + .4 * lane) + .1 * bristles(lane, 5, 13, 0), 0)
    heat = np.where((np.abs(r - .945) < .03 * np.clip(1.1 - late, 0, 1)) & (late < 1), 1 - .3 * late, heat)
    ink = tone(np.clip(blur((heat > 0).astype(float), .8) * 1.6, 0, 1), (4, 44, 38), .75)
    return over(paint(heat, JADE), ink)


def cut_stalk(part):
    """A stalk of bamboo: whole, or cut at a slant, low on the left. "low" is what stays in the ground, "high" the crown that slides off."""
    half, middle, rise = 1.7, 15.0, 1.5
    long, angle = 2 * math.hypot(half, rise) + .3, math.degrees(math.atan2(rise, half))
    high, parts = part == "high", []
    if part != "whole":
        parts.append(box((8 - long / 2, middle - (.1 if high else .5), 8 - half - .1), (8 + long / 2, middle + (.5 if high else .1), 8 + half + .1), CUT, ("z", angle), True, origin=(8, middle, 8)))
        for k in range(4):
            x, edge = 8 - half + k * half / 2, middle - rise + (k + .5) * rise / 2
            shape = ((x, edge + .3, 8 - half), (x + half / 2, middle + rise + .4, 8 + half)) if high else ((x, middle - rise - 1.2, 8 - half), (x + half / 2, edge - .3, 8 + half))
            parts.append(box(*shape, (STALK_LIGHT, STALK, STALK, STALK_DARK)[k]))
    for foot, top in {"low": ((8, 11.2), (11.2, 13.1)), "high": ((16.9, 21.6), (21.6, 26.6), (26.6, 32)), "whole": ((8, 11.2), (11.2, 21.6), (21.6, 26.6), (26.6, 32))}[part]:
        parts += [box((8 - half, foot, 8 - half), (8 + half, top - .7, 8 + half), STALK), box((8 - half - .1, foot + .2, 8 - half - .1), (7.2, top - .9, 7.2), STALK_LIGHT),
                  box((8.8, foot + .2, 8.8), (8 + half + .1, top - .9, 8 + half + .1), STALK_DARK)]
        if top not in (13.1, 32):
            parts += [box((8 - half - .15, top - 1, 8 - half - .15), (8 + half + .15, top - .7, 8 + half + .15), NODE), box((8 - half - .5, top - .7, 8 - half - .5), (8 + half + .5, top, 8 + half + .5), RING)]
    return parts + (sprig(22.4) + sprig(27.4, 8) + sprig(31.6, 6) if part != "low" else [])


# His sign: a curved sword between two leaves, in seven strokes: three points each, half the width, and whether it ends in a point on both sides.
SIGN = ((((-.3, .3), (.2, -.36), (.9, -.86)), .1, False), (((-.52, .16), (-.24, .36), (-.06, .64)), .075, True), (((-.16, .42), (.42, -.12), (.92, -.8)), .08, False),
        (((-.36, .46), (-.58, .66), (-.86, .86)), .1, False), (((-.92, -.02), (-.6, -.42), (-.1, -.62)), .1, True), (((.12, .7), (.6, .52), (.9, .1)), .1, True),
        (((-.84, .8), (-.4, .98), (.06, .86)), .05, False))
SIGN_SIZE, SIGN_WIDE = 96, 176  # the sign is drawn that large; the picture its strokes share is that wide


def stroke(points, half, pointed, seed):
    """One stroke of a wide brush through three points."""
    (ax, ay), (bx, by), (cx, cy) = points
    mx, my = 2 * bx - (ax + cx) / 2, 2 * by - (ay + cy) / 2
    curve = lambda t: ((1 - t) ** 2 * ax + 2 * t * (1 - t) * mx + t ** 2 * cx, (1 - t) ** 2 * ay + 2 * t * (1 - t) * my + t ** 2 * cy)
    wide = (lambda t: half * np.sin(np.pi * np.clip(t, .02, .98)) ** .75) if pointed else (lambda t: half * np.clip(t * 9 + .55, 0, 1) * np.clip(1.02 - t, 0, 1) ** .42)
    there, along, across = ribbon(SIGN_SIZE, curve, wide)
    there &= along < bristles((across + 1) / 2, seed, 7, .74)
    heat = np.where(there, .98 - .5 * np.abs(across) ** 1.6 - .22 * along * (np.sin(across * 11 + seed) > .1), 0)
    return over(paint(heat, JADE), tone(np.clip(blur(there.astype(float), .9) * 2, 0, 1), (4, 48, 42), .95))


def sign():
    """The strokes cut out and laid on shelves of one picture: that picture, and for each stroke where it lies there and where in the sign."""
    pieces = []
    for k, (points, half, pointed) in enumerate(SIGN):
        pixels = stroke(points, half, pointed, k + 3)
        rows, cols = (np.where((pixels[..., 3] > .02).any(axis))[0] for axis in (1, 0))
        pieces.append((k, pixels[rows[0]:rows[-1] + 1, cols[0]:cols[-1] + 1], cols[0], rows[0]))
    atlas, places, x, y, shelf = np.zeros((SIGN_SIZE, SIGN_WIDE, 4)), {}, 0, 0, 0
    for k, piece, left, top in sorted(pieces, key=lambda p: -p[1].shape[0]):
        h, w = piece.shape[:2]
        if x + w > SIGN_WIDE:
            x, y, shelf = 0, y + shelf + 1, 0
        atlas[y:y + h, x:x + w] = piece
        places[k] = (x, y, w, h, left, top)
        x, shelf = x + w + 1, max(shelf, h)
    return atlas, places


def sign_sheets(strokes):
    """The model of some strokes, or of all of them, each where it belongs."""
    places, out = sign()[1], []
    for k in strokes:
        x, y, w, h, left, top = places[k]
        a, b, c, d = x / SIGN_WIDE * 16, y / SIGN_SIZE * 16, (x + w) / SIGN_WIDE * 16, (y + h) / SIGN_SIZE * 16
        unit = 16 / SIGN_SIZE
        x0, x1, tall = left * unit, (left + w) * unit, (16 - (top + h) * unit, 16 - top * unit)
        behind, _ = standing("t", x0, x1, *tall, (a, b, c, d), (c, d, a, b))
        _, front = standing("t", 16 - x1, 16 - x0, *tall, (a, b, c, d), (c, d, a, b))  # from the front its right side is on the left
        out += [behind, front]
    return out


# ---------------------------------------------------------------- 116 the dancer of the lotus: two fans with edges, and one as large as a house

def fan():
    """Her fan: nine blades around a pin, jade and gold in turn, and a red tassel."""
    parts = []
    for k in range(-4, 5):
        gold, z = k % 2 == 0, 8 + .22 * (k % 2) - .11
        for r0, r1, w, patch in ((-.6, 6.4, .5, IVORY), (6, 14.6, 1.75, GILT if gold else STONE), (6.8, 13.8, .5, GILT_LIGHT if gold else STONE_LIGHT), (14.4, 15.8, 1.9, GILT_LIGHT)):
            thin = .5 if patch in (GILT_LIGHT, STONE_LIGHT) else .36
            parts.append(box((8 - w, 1 + r0, z - thin), (8 + w, 1 + r1, z + thin), patch, ("z", 17 * k), True, origin=(8, 1, 8)))
    return parts + [box((7, 0, 7), (9, 2, 9), LACQUER), box((7.6, -4.4, 7.6), (8.4, 0, 8.4), LACQUER), box((7.1, -8, 7.1), (8.9, -4.2, 8.9), LACQUER, glow=True)]


def jadeit_pliski():
    """The way of a fan that cuts: its pleats, gold and jade, that come apart behind it."""
    n = 96
    u, v, r, late = swept(n, 176)
    count = 13
    fold = np.clip((late * count).astype(int), 0, count - 1)
    s = late * count - fold
    left = 1 - fold / count
    body = (late < 1) & (r > .4 + .24 * fold / count) & (r < .97 - .03 * (np.abs(s - .5) > .32)) & (s < .3 + .7 * left ** .7)
    heat = np.where(body, .5 + .2 * soft(r, .4, .97) + .2 * (s < .42) - .14 * (s > .8), 0)
    out = np.where((fold % 2 == 0)[..., None], paint(heat, JADE), paint(heat + .02, GOLD))
    trim = body & (r > .87)
    out = over(paint(np.where(trim, .98 - .3 * (s > .5), 0), GOLD), out)
    out = over(paint(np.where((late < .035) & (r > .36) & (r < .985), 1, 0), JADE), out)
    out[..., 3] *= np.clip(1.5 - late * 1.1, 0, 1)
    return over(out, tone(np.clip(blur(out[..., 3], .8) * 1.5, 0, 1), (8, 40, 40), .8))


def silk():
    """What is painted on her great fan: a lotus before the moon, buds and leaves over golden water. Its top is the rim of the fan."""
    pink, light, deep, leaf, vein, gold = (255, 150, 184), (255, 214, 222), (226, 84, 134), (18, 100, 76), (84, 190, 122), (250, 196, 70)
    parts = [((34, 142, 116), [(-1, -.3), (1, -.3), (1, .3), (-1, .3)]), ((52, 170, 136), [(-1, -.3), (1, -.3), (1, -.1), (-1, -.1)]), ((255, 226, 140), (0, -.05, .235, .235)), ((255, 242, 196), (0, -.05, .19, .19))]
    for x, y, rx, ry in ((-.36, .13, .17, .07), (.38, .12, .18, .075), (-.74, .1, .15, .07), (.76, .12, .14, .065)):
        parts += [(leaf, (x, y, rx, ry)), (vein, (x, y - ry * .24, rx * .62, ry * .4))]
    for x, top, lean in ((-.56, -.12, -.04), (.58, -.14, .05), (.9, -.04, .03), (-.9, -.06, -.02)):
        parts += [(leaf, [(x - lean, .24), (x, top + .06)], .02), (deep, [(x - .055, top), (x, top - .12), (x + .055, top), (x, top + .07)], "soft"), (pink, [(x - .025, top), (x, top - .11), (x + .03, top), (x, top + .05)], "soft")]
    for reach, wide, lift, colour in ((.25, .07, .02, deep), (.21, .07, -.08, pink), (.13, .075, -.15, deep), (.07, .08, -.2, pink), (.0, .085, -.22, light)):
        for way in (-1, 1) if reach else (1,):
            tip, foot = (way * reach, lift), (way * reach * .16, .13)
            mx, my = (tip[0] + foot[0]) / 2, (tip[1] + foot[1]) / 2
            dx, dy = tip[0] - foot[0], tip[1] - foot[1]
            size = math.hypot(dx, dy)
            nx, ny = -dy / size * wide, dx / size * wide
            parts += [(colour, [foot, (mx + nx, my + ny), tip, (mx - nx, my - ny)], "soft"), (light, [foot, tip], (.018, .008))]
    parts += [(gold, [(-.09, .1), (.09, .1), (.06, .17), (-.06, .17)], "soft")]
    for k in range(11):  # waves of gold
        x = -1 + k * .2
        parts.append((gold, [(x - .1, .25), (x, .19), (x + .1, .25)], .03))
    return drawn(320, parts, h=88, glow=(gold, (255, 226, 140), (255, 242, 196)), line=.4)


FAN_WIDE = (32, 64, 112, 128)  # the pictures of the great fan, from shut to open, all 80 high


def great_fan(stage):
    """The great fan, `stage` 0 shut to 3 open: ivory sticks, painted silk in pleats, red guards and a golden rim."""
    w, h = FAN_WIDE[stage], 80
    y, x = np.mgrid[0:h, 0:w]
    u, v = (x + .5 - w / 2) / 64, (y + .5) / 64 - .625 - .47
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v))
    half, count = (5.5, 27, 56, 80)[stage], 16
    t = (a / half + 1) / 2
    fold = np.clip(t, 0, .9999) * count
    s = fold % 1
    bright = np.where(s < .5, 1.1, .84)
    picture = silk()
    rim, foot = .985 - .02 * np.abs(s - .5) * 2, .4
    down = np.clip((rim - r) / (rim - foot), 0, .999)
    rgb = picture[(down * picture.shape[0]).astype(int), np.clip(t * picture.shape[1], 0, picture.shape[1] - 1).astype(int), :3]
    out = np.zeros((h, w, 4))
    fan_ = (np.abs(a) < half) & (v < .02)
    sticks = fan_ & (r < foot + .03) & (r > .03) & ((np.abs(s - .5) * half * 2 / count * r < .52) | (stage == 0))
    out[sticks, :3] = np.where((np.floor(fold) % 2 == 0)[..., None], np.array((250, 240, 214)), np.array((222, 180, 96)))[sticks] / 255
    cloth = fan_ & (r >= foot) & (r < rim)
    out[cloth, :3] = np.clip(rgb * bright[..., None], 0, 1)[cloth]
    edge = cloth & ((r > rim - .05) | (r < foot + .035))
    out[edge, :3] = (np.array((255, 206, 88)) / 255 * bright[..., None])[edge]
    wide = .036 if stage else .05
    guard = (np.abs(np.abs(a) - half) * np.pi / 180 * r < wide) & (r < .97) & (r > .02) & (v < .02)
    out[guard, :3] = np.where(((r * 9) % 1 < .16)[..., None], np.array((255, 214, 104)), np.array((206, 44, 48)))[guard] / 255
    out[fan_ & (sticks | cloth) | guard, 3] = 1
    pin = np.hypot(u, v) < .05
    out[pin] = (1, .84, .4, 1)
    tassel = ((np.abs(u) < .016) & (v > 0) & (v < .07)) | ((np.abs(u) < .035) & (v >= .06) & (v < .145))
    out[tassel] = (.84, .16, .2, 1)
    whole = out[..., 3] > 0
    near = np.zeros_like(whole)
    near[1:] |= whole[:-1]
    near[:-1] |= whole[1:]
    near[:, 1:] |= whole[:, :-1]
    near[:, :-1] |= whole[:, 1:]
    return over(out, tone(near & ~whole, (10, 46, 44)))


def jadeit_wir_lotosu():
    """Petals and ribbons that turn around her, seen from above."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(u, -v) / TURN
    band = (a * 3 - r * 2.1) % 1
    ribbon_ = np.where((np.abs(band - .5) < .07 + .05 * r) & (r > .16) & (r < .96), .5 + .4 * (band < .5) + .1 * r, 0)
    out = over(paint(ribbon_ * np.clip(1.25 - np.abs(r - .6) * 1.2, 0, 1), JADE), tone(np.clip(blur((ribbon_ > 0).astype(float), 1) * 1.4, 0, 1), (8, 60, 54), .6))
    parts = []
    for arm in range(3):
        for k in range(7):
            away = .2 + k * .115
            angle = TURN * (arm / 3 + away * .7 + .02)
            x, y, size = math.sin(angle) * away, -math.cos(angle) * away, .07 + .013 * k
            turn = angle + math.pi / 2 + .5
            c, s_ = math.cos(turn), math.sin(turn)
            at = lambda p, q: (x + size * (p * c - q * s_), y + size * (p * s_ + q * c))
            parts += [((255, 150, 184) if k % 2 else (255, 184, 204), [at(-1.5, 0), at(-.2, -.8), at(1.2, -.3), at(1.5, 0), at(1.2, .3), at(-.2, .8)], "soft"), ((255, 232, 232), [at(-1, 0), at(1, 0)], (size * .3, size * .1))]
    return over(drawn(n, parts), out)


# ---------------------------------------------------------------- 117 the monk of the green dragon: a cane, a whirl of leaves, a dragon that breathes

def cane():
    """The cane he pretends to need: dark wood, a ring of jade and gold around a red stone, and two rings that jingle."""
    parts = [box((6.8, -16, 6.8), (9.2, 18, 9.2), SHELL, texture="b"), box((6.6, -13, 6.6), (7.6, 14, 7.6), NUT_DARK, texture="b"), box((6.2, -16, 6.2), (9.8, -13.6, 9.8), GILT),
             box((6.2, 13.8, 6.2), (9.8, 15.2, 9.8), GILT), box((6, 16.6, 6), (10, 18.4, 10), GILT_LIGHT, glow=True), box((5.7, 21.8, 6.2), (10.3, 27.4, 9.8), LACQUER, glow=True),
             box((6.6, 20.4, 6.8), (9.4, 28.8, 9.2), LACQUER, glow=True), box((6.3, 24.4, 5.9), (7.8, 26.6, 10.1), TONGUE, glow=True, texture="b")]
    for k in range(8):
        gold = k % 4 == 2
        parts.append(box((5, 28.9, 6.6 - gold * .3), (11, 31.6, 9.4 + gold * .3), GILT_LIGHT if gold else SCALE_LIGHT, ("z", 45 * k), True, "s" if gold else "b", (8, 24.6, 8)))
    side = [box((-1.6, 15.2, 7.5), (-.6, 20.4, 8.5), GILT, glow=True), box((1.8, 15.2, 7.5), (2.8, 20.4, 8.5), GILT, glow=True), box((-1.6, 14.4, 7.5), (2.8, 15.4, 8.5), GILT_LIGHT, glow=True), box((-1.6, 20, 7.5), (2.8, 21, 8.5), GILT_LIGHT, glow=True)]
    return parts + side + mirrored(side)


def dragon_tail(skin, light, mane):
    """The end of its body, thinning out into a tuft that blows back."""
    parts = [box((4.2, 4, 0), (11.8, 11.6, 6), skin, texture="b"), box((5.2, 5, 6), (10.8, 10.6, 11), light, glow=True, texture="b"), box((6.2, 6, 11), (9.8, 9.6, 16), skin, texture="b"),
             box((7, 11.6, .6), (9, 15.4, 5), mane, texture="b"), box((7.1, 10.6, 6.6), (8.9, 13.6, 10.4), mane, texture="b")]
    for angle, long, glow in ((0, 15, True), (24, 12, False), (-24, 12, False), (46, 8, False), (-46, 8, False)):
        parts += [box((7, 6.4, 15), (9, 9.2, 15 + long), mane, ("x", angle), glow, "b", (8, 7.8, 15)), box((6.6, 7, 15), (9.4, 8.6, 15 + long * .8), mane, ("y", angle), glow, "b", (8, 7.8, 15))]
    return parts


def curl(x, y, size, turns=1.5, way=1, start=0.0, end=.24):
    """A spiral line from its rim inwards."""
    at = lambda t: start + way * TURN * turns * t
    return [(x + size * (1 - (1 - end) * t) * math.sin(at(t)), y - size * (1 - (1 - end) * t) * math.cos(at(t))) for t in np.linspace(0, 1, 13)]


MIST, MIST_LIGHT, MIST_DARK, MIST_INK = (150, 232, 194), (218, 252, 234), (78, 190, 148), (22, 112, 88)


def jadeit_oblok():
    """A cloud as the temples paint it: round lumps, each rolled up into itself, and a tail that blows away to the left."""
    parts = [(MIST_DARK, [(-.98, .56), (-.5, .44), (.2, .5), (.86, .42), (.8, .7), (.2, .74), (-.46, .66)], "soft"), (MIST_DARK, (-.44, .3, .36, .32)), (MIST_DARK, (.6, .3, .34, .32)),
             (MIST, (-.42, .22, .32, .3)), (MIST, (.6, .24, .3, .28)), (MIST, (.1, -.02, .52, .5)), (MIST_LIGHT, (.06, -.12, .4, .36)), (MIST_LIGHT, (-.46, .14, .22, .18)), (MIST_LIGHT, (.58, .16, .2, .17)),
             (MIST, [(-.7, .5), (0, .42), (.76, .46), (.3, .62), (-.3, .6)], "soft")]
    for x, y, size, way in ((.1, .0, .37, 1), (-.42, .24, .21, -1), (.6, .26, .2, 1)):
        parts.append((MIST_INK, curl(x, y, size, 1.4, way, way * .3), (.075 if size > .3 else .06, .05)))
    return drawn(64, parts + [((250, 200, 84), [(-.86, .6), (-.4, .56), (.1, .62)], (.03, .05))], line=.4)


def jadeit_wir_lisci(phase):
    """A whirlwind of bamboo leaves, narrow at its foot. One frame is a ninth of a turn on from the last."""
    w, h, arms = 64, 96, 3
    u, v = plane(w, h)
    up = (1 - v) / 2
    wide = .13 + .62 * np.clip(up, 0, 1) ** .85
    side = np.degrees(np.arcsin(np.clip(u / wide, -1, 1))) / 360
    inside = (np.abs(u) < wide) & (up > .02) & (up < .97)
    out = np.zeros((h, w, 4))
    for front in (False, True):
        turn = side if front else .5 - side
        band = (turn * arms + up * 4.4 - phase) % 1
        thick = .3 - .1 * up
        heat = np.where(inside & (band < thick), (.82 if front else .36) + (.18 if front else .06) * (band < thick * .4) - .22 * (band > thick * .78), 0)
        out = over(paint(heat, BAMBOO), out)
        parts = []
        for level in range(5):
            for k in range(arms):
                angle = TURN * ((k + phase) / arms + level * .13)
                if (math.cos(angle) > 0) != front:
                    continue
                height = .1 + .19 * level
                long = .4 + .07 * level
                x, y = (.16 + .56 * height ** .85) * math.sin(angle) - long / 2, 1.54 - 3 * height - .1 * math.cos(angle)
                parts += blade(x, y, 78 + 16 * math.sin(angle * 2 + level), long, .1 + .012 * level, LEAF if front else LEAF_DARK, .05)
        if parts:
            out = over(drawn(w, parts, h=h, line=.4), out)
    return out


def jadeit_oddech():
    """The dragon's breath as it rolls away over the ground: a wreath of curled clouds, the rolled heads outside."""
    parts, count = [], 9
    for k in range(count):
        c, s = math.cos(TURN * k / count), math.sin(TURN * k / count)
        at = lambda x, y: (x * c - y * s, x * s + y * c)
        parts.append((MIST_DARK, [at(-.3, -.62), at(-.12, -.84), at(.14, -.92), at(.32, -.74), at(.24, -.56), at(0, -.5)], "soft"))
    for k in range(count):
        c, s = math.cos(TURN * k / count), math.sin(TURN * k / count)
        at = lambda x, y: (x * c - y * s, x * s + y * c)
        parts += [(MIST, [at(-.24, -.62), at(-.08, -.82), at(.13, -.88), at(.27, -.73), at(.18, -.6), at(0, -.55)], "soft"), (MIST_LIGHT, [at(-.1, -.7), at(.02, -.83), at(.15, -.83), at(.17, -.72), at(.02, -.66)], "soft"),
                  (MIST_INK, [at(x, y) for x, y in curl(.08, -.73, .105, 1.25, 1, -1.2)], (.03, .025)), (MIST_INK, [at(-.24, -.55), at(-.1, -.5), at(.1, -.5)], (.016, .03))]
    return drawn(96, parts, line=.4)


# ---------------------------------------------------------------- 118 the huntress of jade: a bolt nobody hears, a ring of needles, a seal that calls them back

def bolt():
    """Her bolt: a cut point of jade in a gilded socket, a dark shaft and three red feathers. It flies ahead with its point."""
    parts = [box((7.1, 7.1, -16), (8.9, 8.9, -12), SCALE_LIGHT, ("z", 45), True, "b"), box((6.3, 6.3, -12.4), (9.7, 9.7, -5), SCALE_LIGHT, ("z", 45), True, "b"), box((6.7, 6.1, -11.4), (9.3, 7.4, -5.4), SCALE, texture="b"),
             box((5.7, 5.7, -5), (10.3, 10.3, -3.2), GILT_LIGHT, ("z", 45), True), box((6.5, 6.5, -3.2), (9.5, 9.5, -1), GILT, ("z", 45)), box((7.1, 7.1, -1), (8.9, 8.9, 24), SHELL, texture="b"),
             box((6.8, 6.8, 9.6), (9.2, 9.2, 11.4), GILT_LIGHT, glow=True), box((6.7, 6.7, 23), (9.3, 9.3, 25), GILT)]
    for angle in (0, 120, 240):
        parts += [box((7.6, 8.8, 12.4), (8.4, 11.4, 23), LACQUER, ("z", angle)), box((7.6, 11.4, 15.6), (8.4, 13.4, 24.6), TONGUE, ("z", angle), True, "b")]
    return parts


def needle():
    """A needle of jade, three blocks long: four faces that run out into a point, a gilded eye with a red stone, and a tassel."""
    parts = [box((8 - half, 8 - half, z0), (8 + half, 8 + half, z1), patch, ("z", 45), glow, "b")
             for half, z0, z1, patch, glow in ((.55, -16, -12.5, SCALE_LIGHT, True), (1.0, -12.5, -8, SCALE_LIGHT, True), (1.5, -8, -2, SCALE, False), (1.9, -2, 7, SCALE, False), (1.35, 7, 12, SCALE, False))]
    # the two faces that catch the light
    parts += [box((8 - half * 1.02, 8, z0), (8, 8 + half * 1.02, z1), SCALE_LIGHT, ("z", 45), True, "b") for half, z0, z1 in ((1.5, -8, -2), (1.9, -2, 7), (1.35, 7, 12))]
    parts += [box((5.6, 5.6, 11.6), (10.4, 10.4, 13), GILT_LIGHT, ("z", 45), True), box((6.4, 6.4, 13), (9.6, 9.6, 15.6), LACQUER, ("z", 45), True), box((5.9, 5.9, 15.6), (10.1, 10.1, 17), GILT, ("z", 45)),
              box((7.4, 7.4, 17), (8.6, 8.6, 21), LACQUER_DARK), box((6.6, 6.6, 20.4), (9.4, 9.4, 22.4), GILT_LIGHT, glow=True), box((6.8, 6.8, 22.4), (9.2, 9.2, 29), LACQUER),
              box((6.3, 7.2, 22.6), (7.1, 8.8, 31), TONGUE, texture="b"), box((8.9, 7.2, 22.6), (9.7, 8.8, 30), TONGUE, texture="b"), box((7.2, 6.3, 22.6), (8.8, 7.1, 30.4), LACQUER), box((7.2, 8.9, 22.6), (8.8, 9.7, 31.4), LACQUER)]
    return parts


def thorns():
    """Jade that shoots up out of the ground where her bolts have been: one tall crystal and five that lean away from it."""
    parts = []

    def crystal(x, z, wide, tall, turn=None):
        at = (x, 8, z)
        for half, y0, y1, patch, glow in ((wide, 5, 8 + tall * .55, SCALE, False), (wide * .7, 8 + tall * .55, 8 + tall * .82, SCALE_LIGHT, True), (wide * .36, 8 + tall * .82, 8 + tall, SCALE_LIGHT, True)):
            parts.append(box((x - half, y0, z - half), (x + half, y1, z + half), patch, turn, glow, "b", at))
        parts.append(box((x - wide * 1.05, 6, z - wide * 1.05), (x - wide * .1, 8 + tall * .5, z + wide * .1), SCALE_LIGHT, turn, True, "b", at))
        parts.append(box((x + wide * .1, 5, z - wide * .2), (x + wide * 1.05, 8 + tall * .42, z + wide * 1.05), SCALE_DARK, turn, texture="b", origin=at))
    crystal(8, 8, 2.1, 20)
    for x, z, wide, tall, axis, angle in ((4.6, 7, 1.6, 13, "z", 24), (11.6, 8.6, 1.7, 15, "z", -22), (8.6, 4.4, 1.5, 12, "x", -26), (7.2, 11.8, 1.6, 14, "x", 24), (12.4, 5, 1.1, 8, "z", -40)):
        crystal(x, z, wide, tall, (axis, angle))
    return parts


SMOKE, SMOKE_DARK, SMOKE_LIGHT, SMOKE_RIM = (40, 92, 84), (22, 54, 58), (78, 150, 126), (150, 222, 184)


def jadeit_dym():
    """The smoke she steps into: dark and heavy at its foot, its lumps lit from above."""
    parts = [(SMOKE_DARK, (x, y, rx, ry)) for x, y, rx, ry in ((-.6, .52, .36, .34), (.58, .5, .38, .36), (0, .56, .5, .36), (-.86, .72, .14, .12), (.88, .74, .11, .1))]
    for x, y, r in ((-.52, .22, .36), (.5, .16, .38), (-.06, .3, .4), (-.26, -.3, .38), (.3, -.36, .34), (.02, -.62, .26), (-.62, -.1, .22), (.7, -.2, .18)):
        parts += [(SMOKE, (x, y, r, r * .96)), (SMOKE_LIGHT, (x - r * .16, y - r * .22, r * .68, r * .6)), (SMOKE_RIM, (x - r * .26, y - r * .44, r * .4, r * .28))]
    parts += [(SMOKE_DARK, curl(-.06, .3, .22, 1.2, 1, .8), (.07, .04)), (SMOKE_DARK, curl(.5, .18, .2, 1.1, -1, .3), (.06, .04)), (SMOKE_DARK, curl(-.28, -.24, .2, 1.1, -1, -.4), (.06, .04))]
    return drawn(64, parts, line=.4)


def jadeit_oczy():
    """Her eyes, all one can see of her: two narrow slits under hard brows."""
    parts = []
    for way in (-1, 1):
        at = lambda x, y: (way * x, y)
        parts += [((16, 34, 40), [at(.1, .16), at(.14, -.14), at(.52, -.36), at(.92, -.34), at(.9, .1), at(.5, .34), at(.2, .32)], "soft"),
                  ((255, 246, 176), [at(.2, .16), at(.5, -.04), at(.84, -.12), at(.72, .12), at(.46, .24)], "soft"), ((20, 60, 52), (way * .52, .08, .07, .13)), ((8, 22, 30), [at(.1, .04), at(.5, -.16), at(.92, -.3)], (.16, .09))]
    return drawn(32, parts, h=16, glow=((255, 246, 176),), line=None)


def jadeit_pieczec():
    """Her seal: a disc of jade with a hole, as the temples cut them. Eight gilded darts in its rim point to the middle."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(u, -v) / TURN) % 1
    out = tone((r > .5) & (r < .985), (10, 62, 52))
    disc = (r > .53) & (r < .955)
    lit = .5 + .5 * np.clip((-u - v) * .7, -1, 1)
    out = over(paint(np.where(disc, .36 + .2 * lit + .06 * (fbm((n, n), (10, 10), 31) - .5), 0), JADE, 12), out)
    # a band of square hooks, sixteen of them, between two lines of light
    cell = (a * 16 + .5) % 1
    hook = ((np.abs(r - .8) < .012) | ((np.abs(r - .68) < .012) & (cell > .3) & (cell < .86)) | ((np.abs(cell - .3) < .05) & (r > .68) & (r < .8)) | ((np.abs(cell - .86) < .05) & (r > .68) & (r < .75))
            | ((np.abs(r - .745) < .012) & (cell > .56) & (cell < .86)))
    out = over(tone(hook & disc, (222, 255, 232)), out)
    for low, high, colour in ((.505, .55, (255, 226, 130)), (.93, .985, (250, 200, 84))):
        out = over(tone((r > low) & (r < high), colour), over(tone((r > low - .02) & (r < high + .02), (92, 56, 12)), out))
    for k in range(8):
        c, s = math.cos(TURN * k / 8), math.sin(TURN * k / 8)
        across, along = u * c + v * s, u * s - v * c  # `along` grows outwards
        dart = (along > .42) & (along < .92) & (np.abs(across) < np.minimum((along - .42) * .55, .105)) & ~((along > .8) & (np.abs(across) < (along - .8) * .8))
        edge = (along > .385) & (along < .945) & (np.abs(across) < np.minimum((along - .385) * .6, .14)) & ~((along > .86) & (np.abs(across) < (along - .86) * .7))
        out = over(tone(dart, (255, 214, 96)), over(tone(edge, (80, 44, 8)), out))
        out = over(tone(dart & (across < 0) & (along < .78), (255, 246, 190)), out)
        out = over(tone(np.hypot(across, along - .72) < .045, (226, 48, 54)), out)
    return halo(out, (96, 255, 196), 3, .55)


def jadeit_odlamki():
    """All her needles break at once: long splinters fly out from an empty middle, every one with a light and a dark face."""
    n = 96
    rng = random.Random(21)
    parts, count = [], 22
    for k in range(count):
        angle = 360 * (k + rng.uniform(-.24, .24)) / count
        inner, outer = rng.uniform(.2, .34), (rng.uniform(.84, .99) if k % 2 else rng.uniform(.5, .74))
        wide = (.075 if k % 2 else .06) * rng.uniform(.8, 1.2)
        c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
        at = lambda along, across: (along * s + across * c, -along * c + across * s)
        middle = inner + (outer - inner) * .42
        parts += [((30, 158, 116), [at(inner, 0), at(middle, wide), at(outer, 0), at(middle, -wide)]), ((214, 255, 232), [at(inner, 0), at(middle, -wide), at(outer, 0), at(middle, -wide * .1)])]
        if k % 3 == 0:
            away = min(.97, outer + .02)
            parts.append(((236, 72, 74), [at(away * .5, wide * 1.7), at(away * .62, wide * 2.4), at(away * .7, wide * 1.6)], .025))
    return halo(drawn(n, parts, glow=((214, 255, 232),), line=.35), (90, 255, 196), 3, .5)


# ---------------------------------------------------------------- 119 the master of the tiger: a spear, four claws, a roar, and the tiger itself

def spear():
    """His spear, three blocks long, its point ahead: a broad leaf of jade with a gilded spine, a tassel and a shaft with red wraps."""
    parts = [box((7.4, 7.3, -16), (8.6, 8.7, -14), SCALE_LIGHT, None, True, "b"), box((7.3, 6.4, -14), (8.7, 9.6, -11.6), SCALE_LIGHT, None, True, "b"), box((7.2, 5.4, -11.6), (8.8, 10.6, -4), SCALE_LIGHT, None, True, "b"),
             box((7.3, 4.6, -9.6), (8.7, 5.4, -5), SCALE, texture="b"), box((7.3, 10.6, -9.6), (8.7, 11.4, -5), SCALE, texture="b"), box((7.2, 6.3, -4), (8.8, 9.7, -1.4), SCALE, texture="b"), box((6.9, 7.5, -13), (9.1, 8.5, -1.4), GILT_LIGHT, glow=True),
             box((6.7, 6.7, -1.4), (9.3, 9.3, 2.4), GILT), box((6.1, 6.1, -.4), (9.9, 9.9, 1), GILT_LIGHT, glow=True), box((7.1, 7.1, 2.4), (8.9, 8.9, 31), SHELL, texture="b"), box((6.7, 6.7, 30), (9.3, 9.3, 32), GILT)]
    parts += [box((6.8, 6.8, z), (9.2, 9.2, z + 1.8), LACQUER) for z in (8, 11.4, 14.8)]
    for angle in (150, 180, 210):
        parts += [box((7.2, 9, 1.4), (8.8, 15, 3), LACQUER, ("z", angle)), box((7.4, 14, 1.6), (8.6, 17, 2.8), TONGUE, ("z", angle), True, "b")]
    return parts


def tiger(pose):
    """The tiger of jade itself, three blocks long with its tail: "zryw" gathers for the leap, "skok" is stretched in the air, "ryk" has landed and roars."""
    gape = {"zryw": 16, "skok": 34, "ryk": 50}[pose]
    jaw, hinge = ("x", -gape), (8, 10.6, -6)

    def of(frm, to, patch, turn=None, origin=(8, 8, 8), glow=False, texture="b"):
        return box(frm, to, patch, turn, glow, texture, origin)

    def both(*what, **how):
        one = of(*what, **how)
        return [one, *mirrored([one])]
    # the body: a deep chest, a narrow waist, a pale belly, and dark stripes that thin out downwards
    parts = [of((2.6, 5, -4), (13.4, 15.4, 8), SCALE), of((3.5, 6.2, 8), (12.5, 15, 15), SCALE), of((2.9, 5.4, 14), (13.1, 15.4, 23), SCALE), of((4.4, 15, -3.4), (11.6, 16.2, 22), SCALE_LIGHT, glow=True),
             of((4, 4.2, -3.4), (12, 5.6, 8), IVORY, texture="s"), of((4.6, 5.4, 8), (11.4, 6.6, 15), IVORY, texture="s"), of((4.2, 4.6, 15), (11.8, 5.8, 22), IVORY, texture="s")]
    for k, z in enumerate((-2.6, .9, 4.4, 8.4, 11.6, 15.2, 18.6)):
        x = 2.6 if z < 7 else 3.5 if z < 14 else 2.9
        low = 7.4 if k % 2 else 9.8
        parts += [of((5.2, 16, z), (10.8, 16.7, z + 1.5), NAVY, texture="s"), *both((x - .35, low, z), (x + .5, 15.7, z + 1.5), NAVY, ("x", 9), (x, 15.6, z), texture="s"), *both((x - .1, 15, z), (6, 16.4, z + 1.5), NAVY, texture="s")]
    # the head
    parts += [of((3.3, 9.6, -11), (12.7, 18, -2.6), SCALE), of((4.6, 17.8, -10), (11.4, 19, -3.4), SCALE_LIGHT, glow=True), of((4.9, 10.2, -15), (11.1, 14, -10.4), IVORY, texture="s"), of((6.3, 13.8, -14.4), (9.7, 15.4, -10.6), SCALE_LIGHT, glow=True),
              of((6.5, 13, -15.7), (9.5, 14.8, -14.4), TONGUE), of((5.4, 9.8, -14.4), (10.6, 10.4, -8), MOUTH), of((5.2, 7.8, -14.2), (10.8, 9.6, -6), IVORY, jaw, hinge, texture="s"), of((5.7, 9.6, -13.6), (10.3, 10.2, -6.4), MOUTH, jaw, hinge),
              of((6.7, 10, -13.2), (9.3, 10.8, -7), TONGUE, jaw, hinge, glow=True), of((6.6, 5.8, -13), (9.4, 7.8, -9), IVORY_DARK, jaw, hinge, texture="s")]
    parts += both((5, 7.6, -14.9), (6.3, 10.4, -13.6), IVORY, glow=True, texture="s") + both((5.6, 9.4, -14), (6.6, 12, -13), IVORY, jaw, hinge, glow=True, texture="s")
    parts += both((4, 14.4, -11.5), (6.5, 16.2, -10.6), GILT_LIGHT, glow=True, texture="s") + both((5.1, 14.4, -11.8), (5.9, 16, -11.2), PUPIL) + both((3, 15.3, -12), (7.1, 16.9, -10.4), NAVY, ("z", -19), (7.1, 16.1, -11), texture="s")
    parts += both((2.2, 17, -6.4), (6.2, 20.2, -4.2), SCALE, ("z", 14), (4.4, 17.4, -5)) + both((3, 17.4, -6.8), (5.4, 19.4, -6.2), IVORY, ("z", 14), (4.4, 17.4, -5), texture="s") + both((2.8, 20, -6.5), (5.6, 21, -4.1), NAVY, ("z", 14), (4.4, 17.4, -5), texture="s")
    parts += both((1.6, 8.8, -7), (3.8, 15.4, -2.4), IVORY, ("y", 14), (3.6, 12, -7), texture="s") + both((1.2, 7.2, -5.4), (3.6, 10.4, -1.8), IVORY_DARK, ("y", 14), (3.6, 12, -7), texture="s")
    parts += both((1.35, 13, -6.4), (3.4, 14, -2.6), NAVY, ("y", 14), (3.6, 12, -7), texture="s") + both((1.35, 10.8, -6), (3.4, 11.8, -2.4), NAVY, ("y", 14), (3.6, 12, -7), texture="s")
    parts += [of((6.3, 17.2, -11.4), (9.7, 17.9, -10.7), NAVY, texture="s"), of((6.7, 16, -11.4), (9.3, 16.6, -10.7), NAVY, texture="s"), of((5.4, 18.9, -9.2), (10.6, 19.4, -8), NAVY, texture="s"), of((5, 18.9, -6.4), (11, 19.4, -5.2), NAVY, texture="s")]

    def leg(x0, x1, joints, claws):
        """One leg from boxes: (frm y z, to y z, angle, origin y z, kind) for the thigh, the shin and the paw."""
        out = []
        for (y0, z0), (y1, z1), angle, (oy, oz), kind in joints:
            wide = {"thigh": 0, "shin": .5, "paw": -.2}[kind]
            at = (4, oy, oz)
            patch, texture = {"thigh": (SCALE, "b"), "shin": (SCALE, "b"), "paw": (IVORY, "s")}[kind]
            out += both((x0 + wide, y0, z0), (x1 - wide, y1, z1), patch, ("x", angle), at, texture=texture)
            if kind != "paw":
                for part in (.3, .66):  # two dark bands on every piece, across its longer side
                    if y1 - y0 > z1 - z0:
                        y = y0 + (y1 - y0) * part
                        out += both((x0 + wide - .25, y, z0 - .25), (x1 - wide + .1, y + 1.1, z1 + .25), NAVY, ("x", angle), at, texture="s")
                    else:
                        z = z0 + (z1 - z0) * part
                        out += both((x0 + wide - .25, y0 + .6, z), (x1 - wide + .1, y1 + .25, z + 1.2), NAVY, ("x", angle), at, texture="s")
            else:
                for k in range(3):
                    x = x0 + .3 + k * (x1 - x0 - 1.4) / 2
                    out += both((x, claws[0], claws[1]), (x + .8, claws[2], claws[3]), GILT_LIGHT, ("x", angle), at, glow=True, texture="s")
        return out
    if pose == "skok":
        parts += leg(2.1, 6.1, [((5.4, -5), (10.6, 3), -16, (8, 2), "thigh"), ((5.8, -12), (9.6, -4.6), -16, (8, 2), "shin"), ((5.2, -15), (9.6, -11.4), -16, (8, 2), "paw")], (4.6, -16, 7, -14.8))
        parts += leg(2, 6.4, [((4.2, 15), (13.4, 23), 16, (10, 18), "thigh"), ((5.4, 21), (9.4, 28), 24, (8, 20), "shin"), ((4.8, 27), (9.4, 30.6), 24, (8, 20), "paw")], (3.8, 30, 6, 31))
        parts += [of((7, 13.4, 22), (9, 15.4, 27.4), SCALE, ("x", -26), (8, 14, 22)), of((7.1, 13.5, 27.2), (8.9, 15.3, 32), NAVY, ("x", -26), (8, 14, 22), texture="s"), of((6.9, 13.3, 24.4), (9.1, 15.5, 25.6), NAVY, ("x", -26), (8, 14, 22), texture="s")]
    else:
        reach = -26 if pose == "ryk" else 10
        parts += leg(2, 6.2, [((3.4, -3.6), (11.4, 2.4), reach, (9, -.4), "thigh"), ((-3.4, -3), (3.8, 1.2), reach, (9, -.4), "shin"), ((-5.6, -5.4), (-3, 1.4), reach, (9, -.4), "paw")], (-5.8, -6.6, -4.2, -5.2))
        parts += leg(1.9, 6.4, [((1.6, 13.4), (13, 22.6), 0, (8, 18), "thigh"), ((-3.4, 17.4), (3.4, 21.6), 14, (3, 20), "shin"), ((-5.6, 12.6), (-3, 20.6), 0, (-4, 18), "paw")], (-5.8, 11.4, -4.2, 12.8))
        parts += [of((7, 13.4, 22), (9, 15.4, 27.4), SCALE, ("x", -52), (8, 14, 22)), of((7.1, 13.5, 27.2), (8.9, 15.3, 32), NAVY, ("x", -52), (8, 14, 22), texture="s"), of((6.9, 13.3, 24.4), (9.1, 15.5, 25.6), NAVY, ("x", -52), (8, 14, 22), texture="s")]
    return parts


def jadeit_pazury():
    """Four claws through the air, from the top right to the bottom left: jade edges, a white-hot middle, torn ends."""
    n = 96
    out = np.zeros((n, n, 4))
    torn = fbm((n, n), (14, 14), 44)
    for x, y, long, wide in ((-.5, -.16, 1.24, .085), (-.17, -.06, 1.62, .115), (.18, .06, 1.6, .11), (.52, .2, 1.18, .08)):
        def curve(s):
            a = (s - .5) * long
            return x - a * .5 + .22 * (a * a) - .02, y + a * 1.02 + .1 * a * a
        band, along, across = ribbon(n, curve, lambda s: wide * np.clip(np.minimum(s * 3.4, (1 - s) * 1.9), 0, 1) ** .7)
        edge = np.abs(across) + .5 * (torn - .5) * (1.6 - np.clip(along * 3, 0, 1))
        out = over(paint(np.where(band, np.clip(1.12 - .74 * np.clip(edge, 0, 1) ** 1.5, .3, 1), 0), JADE, 8), out)
    return halo(out, (255, 188, 74), 3, .75)


def jadeit_pysk():
    """The face of the tiger as it roars: striped jade, an ivory muzzle, amber eyes, and a mouth one could stand in."""
    jade, light, dark, stripe, ivory, shade = (38, 170, 120), (126, 232, 182), (18, 106, 84), (14, 34, 44), (244, 238, 216), (204, 206, 178)
    amber, mouth, deep, tongue, fang = (255, 196, 62), (138, 24, 40), (62, 8, 22), (238, 100, 104), (255, 253, 240)
    parts = [(dark, [(0, -.62), (.52, -.66), (.9, -.36), (.99, -.04), (.86, .02), (.98, .3), (.82, .34), (.88, .62), (.66, .64), (.56, .9), (.34, .84), (.18, .99), (0, .96)]),
             (dark, (.6, -.7, .25, .24)), (jade, (.6, -.7, .2, .19)), (shade, (.59, -.66, .11, .12)),
             (jade, [(0, -.76), (.4, -.74), (.74, -.4), (.82, .06), (.66, .5), (.4, .74), (0, .8)], "soft"), (light, [(0, -.72), (.22, -.68), (.3, -.36), (.14, -.06), (0, -.04)], "soft"),
             (shade, [(.34, .04), (.72, .04), (.84, .3), (.68, .58), (.44, .7)], "soft"), (ivory, [(.36, .0), (.68, .0), (.77, .24), (.62, .48), (.44, .54)], "soft"), (ivory, [(.14, -.32), (.46, -.52), (.66, -.44), (.52, -.24)], "soft"),
             (ivory, [(0, .99), (.24, .95), (.48, .74), (.5, .5), (.3, .6), (0, .8)], "soft"),
             (stripe, [(.98, -.1), (.66, -.08), (.94, .02)]), (stripe, [(.98, .2), (.62, .18), (.92, .32)]), (stripe, [(.86, .52), (.62, .38), (.78, .62)]), (stripe, [(.84, -.44), (.6, -.3), (.92, -.3)]), (stripe, [(.62, -.72), (.4, -.52), (.54, -.76)]),
             (stripe, [(.36, -.78), (.26, -.56), (.24, -.78)]),
             (stripe, [(.1, -.08), (.24, -.34), (.64, -.44), (.6, -.12), (.34, -.02)], "soft"), (amber, [(.18, -.1), (.29, -.27), (.56, -.35), (.52, -.15), (.33, -.06)], "soft"), (stripe, (.38, -.19, .038, .1)), ((255, 255, 240), (.33, -.24, .035, .03)),
             (stripe, [(.08, -.24), (.32, -.45), (.66, -.5)], (.11, .05)),
             (stripe, [(0, -.67), (.17, -.69)], .05), (stripe, [(0, -.56), (.2, -.59)], .05), (stripe, [(0, -.45), (.15, -.47)], .05), (stripe, [(0, -.7), (0, -.36)], .055),
             (ivory, [(0, -.06), (.18, -.04), (.42, .12), (.46, .28), (.24, .34), (0, .28)], "soft"), (light, [(0, -.38), (.1, -.32), (.13, -.02), (0, .02)], "soft"),
             (mouth, [(0, .22), (.22, .3), (.44, .24), (.47, .5), (.32, .8), (0, .9)], "soft"), (deep, [(0, .34), (.2, .38), (.34, .36), (.36, .54), (.22, .7), (0, .74)], "soft"), (tongue, [(0, .62), (.14, .58), (.21, .7), (.14, .84), (0, .87)], "soft"),
             ((226, 92, 108), [(0, -.02), (.15, -.03), (.11, .08), (0, .14)], "soft"), (stripe, [(0, .12), (0, .24)], .03), (stripe, (.24, .13, .018, .018)), (stripe, (.31, .18, .018, .018)), (stripe, (.22, .21, .018, .018)),
             (fang, [(.18, .26), (.34, .27), (.27, .58)]), (fang, [(.03, .24), (.1, .26), (.065, .37)]), (fang, [(.11, .26), (.17, .27), (.14, .38)]), (fang, [(.18, .82), (.31, .74), (.27, .54)]), (fang, [(.03, .88), (.09, .87), (.06, .77)]), (fang, [(.1, .87), (.16, .84), (.13, .75)])]
    return halo(drawn(96, smaller(parts, .93, 0, .02), mirror=True, glow=(amber, fang)), (255, 190, 76), 4, .6)


PICTURES = {
    "jadeit_materia": (lambda: swatches(MATTER, rough=.05, seed=5), 1, 0),
    "jadeit_liscie": (jadeit_liscie, 1, 0),
    "jadeit_listek": (jadeit_listek, 1, 0),
    "jadeit_mlynek": (jadeit_mlynek, 1, 0),
    "jadeit_guzik": (jadeit_guzik, 1, 0),
    "jadeit_kreska": (jadeit_kreska, 1, 0),
    "jadeit_sierp": (jadeit_sierp, 1, 0),
    "jadeit_rozciecie": (jadeit_rozciecie, 1, 0),
    "jadeit_barwy": (lambda: swatches(SKINS, rough=.05, seed=9), 1, 0),
    "jadeit_wodospad": (jadeit_wodospad, 3, 2),
    "jadeit_rybia_luska": (jadeit_rybia_luska, 1, 0),
    "jadeit_platek": (jadeit_platek, 1, 0),
    "jadeit_lotos": (jadeit_lotos, 1, 0),
    "jadeit_lisc_lotosu": (jadeit_lisc_lotosu, 1, 0),
    "jadeit_zurawik": (jadeit_zurawik, 2, 4),
    "jadeit_papier_a": (lambda: paper(0), 1, 0),
    "jadeit_papier_b": (lambda: paper(1), 1, 0),
    "jadeit_papier_c": (lambda: paper(2), 1, 0),
    "jadeit_skrzydlo": (jadeit_skrzydlo, 1, 0),
    "jadeit_ognik": (jadeit_ognik, 4, 2),
    "jadeit_maska": (lambda: mask(False), 1, 0),
    "jadeit_maska_mrug": (lambda: mask(True), 1, 0),
    "jadeit_luska": (jadeit_luska, 1, 0),
    "jadeit_pila": (jadeit_pila, 3, 1),
    "jadeit_slady": (jadeit_slady, 1, 0),
    "jadeit_guz": (jadeit_guz, 1, 0),
    "jadeit_cien": (jadeit_cien, 1, 0),
    "jadeit_drzewo_widmo": (jadeit_drzewo_widmo, 1, 0),
    "jadeit_dlonie": (jadeit_dlonie, 1, 0),
    "jadeit_gong": (jadeit_gong, 1, 0),
    "jadeit_fala": (jadeit_fala, 1, 0),
    "jadeit_fala_ciecia": (jadeit_fala_ciecia, 1, 0),
    "jadeit_zamach": (jadeit_zamach, 1, 0),
    "jadeit_znak": (lambda: sign()[0], 1, 0),
    "jadeit_pliski": (jadeit_pliski, 1, 0),
    **{f"jadeit_wielki_wachlarz_{letter}": ((lambda k=k: great_fan(k)), 1, 0) for k, letter in enumerate("abcd")},
    "jadeit_wir_lotosu": (jadeit_wir_lotosu, 1, 0),
    "jadeit_oblok": (jadeit_oblok, 1, 0),
    "jadeit_wir_lisci": (jadeit_wir_lisci, 3, 1),
    "jadeit_oddech": (jadeit_oddech, 1, 0),
    "jadeit_dym": (jadeit_dym, 1, 0),
    "jadeit_oczy": (jadeit_oczy, 1, 0),
    "jadeit_pieczec": (jadeit_pieczec, 1, 0),
    "jadeit_odlamki": (jadeit_odlamki, 1, 0),
    "jadeit_pazury": (jadeit_pazury, 1, 0),
    "jadeit_pysk": (jadeit_pysk, 1, 0),
}


def models():
    solid = {"s": "jadeit_materia"}
    painted = {**solid, "b": "jadeit_barwy"}
    leafy = {**solid, "l": "jadeit_liscie"}
    made = {name: ({"t": name}, flat("t")) for name in ("jadeit_rozciecie", "jadeit_lotos", "jadeit_lisc_lotosu", "jadeit_slady", "jadeit_cien", "jadeit_fala", "jadeit_wir_lotosu", "jadeit_oddech")}
    for name in ("jadeit_guzik", "jadeit_rybia_luska", "jadeit_zurawik", "jadeit_papier_a", "jadeit_papier_b", "jadeit_papier_c", "jadeit_ognik", "jadeit_maska", "jadeit_maska_mrug", "jadeit_guz", "jadeit_dlonie", "jadeit_gong", "jadeit_oblok"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    # bamboo
    made["jadeit_bambus"] = (leafy, stalk(8, 32) + sprig(24) + sprig(31, 7))
    made["jadeit_listek"] = ({"t": "jadeit_listek"}, crossed("t", .5))
    made["jadeit_listek_p"] = ({"t": "jadeit_listek"}, strip("t", .5, 1), UPRIGHT)
    # 105
    made["jadeit_mlynek"] = ({"t": "jadeit_mlynek"}, swath("t"))
    made["jadeit_kij"] = (solid, staff())
    # 106
    made["jadeit_kreska"] = ({"t": "jadeit_kreska"}, strip("t", 1, .125), UPRIGHT)
    made["jadeit_sierp_p"] = ({"t": "jadeit_sierp"}, strip("t", .5, 1), UPRIGHT)
    made["jadeit_sierp_l"] = ({"t": "jadeit_sierp"}, side("t", .5, 1, (0, 16), mirror=True), UPRIGHT)
    made["jadeit_polowka_l"] = ({"t": "jadeit_listek"}, side("t", .5, 1, (0, 8)), UPRIGHT)
    made["jadeit_polowka_p"] = ({"t": "jadeit_listek"}, side("t", .5, 1, (8, 16)), UPRIGHT)
    made["jadeit_plaster"] = (solid, slice_())
    # 107
    made["jadeit_wodospad"] = ({"t": "jadeit_wodospad"}, standing("t", 4, 12, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["jadeit_brama"] = (painted, gate())
    made["jadeit_smok_zloty"] = (painted, dragon(KOI, KOI_LIGHT, KOI_DARK, FLAME))
    made["jadeit_smok_zloty_cialo"] = (painted, dragon_body(KOI, KOI_LIGHT, IVORY, FLAME))
    made["jadeit_smok_zloty_ogon"] = (painted, koi_tail())
    # 108
    made["jadeit_platek"] = ({"t": "jadeit_platek"}, crossed("t", .75))
    made["jadeit_platek_p"] = ({"t": "jadeit_platek"}, strip("t", .75, 1), UPRIGHT)
    made["jadeit_platek_b"] = ({"t": "jadeit_platek"}, *alongside("t", .75, 1))
    # 109
    made["jadeit_skrzydlo"] = ({"t": "jadeit_skrzydlo"}, swath("t"))
    # 111
    made["jadeit_luska"] = ({"t": "jadeit_luska"}, crossed("t", 1))
    made["jadeit_luska_p"] = ({"t": "jadeit_luska"}, shining("t"), UPRIGHT)
    made["jadeit_pila_p"] = ({"t": "jadeit_pila"}, shining("t"), UPRIGHT)
    made["jadeit_pila_l"] = ({"t": "jadeit_pila"}, side("t", 1, 1, (0, 16), mirror=True), UPRIGHT)
    # 112
    made["jadeit_lampion"] = (solid, lantern(8, 13))
    made["jadeit_czlon"] = (painted, segment(False))
    made["jadeit_czlon_l"] = (painted, segment(True))
    made["jadeit_stonoga"] = (painted, centipede())
    # 113
    made["jadeit_orzech"] = (painted, acorn())
    made["jadeit_drzewo_widmo"] = ({"t": "jadeit_drzewo_widmo"}, standing("t", 0, 16, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # 114
    made["jadeit_pietro"] = (solid, storey())
    made["jadeit_szczyt"] = (solid, spire())
    made["jadeit_dzwon"] = (painted, bell())
    made["jadeit_kloda"] = (painted, log())
    # 115
    made["jadeit_fala_ciecia"] = ({"t": "jadeit_fala_ciecia"}, *alongside("t", .667, 1))
    made["jadeit_zamach"] = ({"t": "jadeit_zamach"}, swath("t"))
    made["jadeit_bambus_caly"] = (leafy, cut_stalk("whole"))
    made["jadeit_bambus_dol"] = (solid, cut_stalk("low"))
    made["jadeit_bambus_gora"] = (leafy, cut_stalk("high"))
    made["jadeit_znak"] = ({"t": "jadeit_znak"}, sign_sheets(range(len(SIGN))), UPRIGHT)
    for k, letter in enumerate("abcdefg"):  # no numbers: those are the steps of fading
        made[f"jadeit_znak_{letter}"] = ({"t": "jadeit_znak"}, sign_sheets((k,)), UPRIGHT)
    # 116
    made["jadeit_wachlarz"] = (solid, fan())
    made["jadeit_pliski"] = ({"t": "jadeit_pliski"}, swath("t"))
    for letter, w in zip("abcd", FAN_WIDE):
        made[f"jadeit_wielki_wachlarz_{letter}"] = ({"t": f"jadeit_wielki_wachlarz_{letter}"}, standing("t", 8 - w / 10, 8 + w / 10, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # 117
    made["jadeit_laska"] = (painted, cane())
    made["jadeit_wir_lisci"] = ({"t": "jadeit_wir_lisci"}, standing("t", 2.667, 13.333, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    for name, gape in (("", 24), ("_ryk", 46), ("_klap", 2)):
        made["jadeit_smok_zielony" + name] = (painted, dragon(SCALE, SCALE_LIGHT, SCALE_DARK, MOSS, gape))
    made["jadeit_smok_zielony_cialo"] = (painted, dragon_body(SCALE, SCALE_LIGHT, IVORY, MOSS))
    made["jadeit_smok_zielony_ogon"] = (painted, dragon_tail(SCALE, SCALE_LIGHT, MOSS))
    # 118
    made["jadeit_belt"] = (painted, bolt())
    made["jadeit_igla"] = (painted, needle())
    made["jadeit_kolce"] = (painted, thorns())
    made["jadeit_dym"] = ({"t": "jadeit_dym"}, shining("t"), UPRIGHT)
    made["jadeit_oczy"] = ({"t": "jadeit_oczy"}, strip("t", 1, .5), UPRIGHT)
    made["jadeit_pieczec"] = ({"t": "jadeit_pieczec"}, flat("t"))
    made["jadeit_pieczec_p"] = ({"t": "jadeit_pieczec"}, shining("t"), UPRIGHT)
    made["jadeit_odlamki"] = ({"t": "jadeit_odlamki"}, shining("t"), UPRIGHT)
    # 119
    made["jadeit_wlocznia"] = (painted, spear())
    for pose in ("zryw", "skok", "ryk"):
        made["jadeit_tygrys_" + pose] = (painted, tiger(pose))
    made["jadeit_pazury"] = ({"t": "jadeit_pazury"}, flat("t"))
    made["jadeit_pazury_p"] = ({"t": "jadeit_pazury"}, shining("t"), UPRIGHT)
    made["jadeit_pysk"] = ({"t": "jadeit_pysk"}, shining("t"), UPRIGHT)
    return made
