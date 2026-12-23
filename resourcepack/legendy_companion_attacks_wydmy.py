"""Shapes of the companions of the Sunny Dunes (30 to 44). See `legendy_companion_attacks.py`.

The halls of that region have a floor of pale sand. Sand that flies is therefore drawn darker than the floor, with brown
edges, and what has to stand out is turquoise, terracotta or deep gold with a dark line around it.
"""

import math
import random

import numpy as np

from legendy_attack_kit import (TURN, UPRIGHT, alongside, blur, box, cracks, crossed, drawn, face, fbm, flat, grid, halo, mirrored, noise,
                                over, paint, plane, puff, recolored, shining, soft, standing, strip, swatches, swath, swept, tone)

# From the faint outer edge to the hot core.
SAND = ((0, 96, 50, 14, 0), (.12, 112, 60, 18, .65), (.34, 160, 94, 34, .97), (.6, 210, 144, 62, 1), (.82, 240, 192, 106, 1), (1, 255, 234, 180, 1))
SUN = ((0, 150, 44, 0, 0), (.12, 176, 60, 4, .5), (.3, 226, 104, 10, .93), (.52, 252, 172, 32, 1), (.74, 255, 222, 96, 1), (.9, 255, 246, 190, 1), (1, 255, 255, 246, 1))
OASIS = ((0, 0, 52, 62, 0), (.12, 0, 70, 80, .55), (.32, 6, 128, 132, .93), (.55, 32, 200, 188, 1), (.78, 140, 244, 224, 1), (.92, 222, 255, 246, 1),
         (1, 255, 255, 255, 1))
# A creature made of sand, for `recolored`: no pale edges.
DUNE = ((0, 74, 38, 12, 1), (.22, 122, 70, 26, 1), (.45, 182, 118, 50, 1), (.7, 228, 174, 92, 1), (1, 255, 232, 176, 1))

# The same made of light, and the white of torn air.
LIGHT = ((0, 126, 46, 4, 1), (.2, 200, 88, 8, 1), (.42, 246, 154, 26, 1), (.66, 255, 208, 84, 1), (.86, 255, 240, 170, 1), (1, 255, 255, 240, 1))
VAPOUR = ((0, 70, 120, 140, 0), (.14, 84, 138, 158, .6), (.36, 140, 194, 208, .9), (.62, 214, 240, 246, 1), (1, 255, 255, 255, 1))

# The colours the companions of the region are made of.
FUR, FURS, CREAM, NIGHT, PINK = (224, 154, 86), (176, 108, 54), (248, 238, 214), (34, 26, 44), (238, 132, 148)
GOLD, TEAL, TEALS, CLAYS, DUNES = (246, 188, 58), (44, 206, 186), (16, 122, 124), (112, 50, 32), (206, 144, 66)

# Swatches of the solid shapes: 0-2 sandstone, 3-4 terracotta, 5-7 gold, 8-10 turquoise, 11 bone, 12 night, 13-14 light, 15 pink.
STONE = ((232, 202, 134), (206, 166, 96), (158, 114, 58), (178, 92, 52), (118, 54, 34), (244, 184, 54), (255, 226, 124), (178, 112, 26),
         (44, 206, 186), (150, 246, 228), (14, 120, 120), (242, 230, 200), (34, 26, 44), (255, 178, 46), (255, 244, 190), (240, 128, 146))

# Swatches of what grows: 0-2 cactus, 3 spines, 4-5 flower, 6 its heart, 7-9 wood, 10-11 leaves of a palm, 12 cheeks, 13 white, 14 night, 15 mouth.
GREEN = ((126, 190, 84), (86, 150, 66), (48, 98, 52), (250, 236, 190), (54, 206, 190), (168, 246, 228), (255, 200, 60), (190, 138, 82),
         (146, 96, 54), (98, 60, 36), (92, 168, 72), (52, 116, 58), (246, 130, 130), (255, 255, 255), (34, 26, 44), (176, 62, 74))


# ---------------------------------------------------------------- solid shapes

def rod(a, b, thick, patch, axis="x", glow=False, texture="s"):
    """A beam from `a` to `b`, two points of a plane across `axis`. `thick` is its width along the axis and across the
    beam."""
    i = "xyz".index(axis)
    j, k = (i + 1) % 3, (i + 2) % 3
    along, angle = j, (math.degrees(math.atan2(b[k] - a[k], b[j] - a[j])) + 90) % 180 - 90
    if abs(angle) > 45:
        along, angle = k, angle - math.copysign(90, angle)
    half = [thick[0] / 2, thick[1] / 2]
    size = [0, 0, 0]
    size[i], size[j + k - along], size[along] = half[0], half[1], math.dist(a, b) / 2
    middle = [(p + q) / 2 for p, q in zip(a, b)]
    return box([m - s for m, s in zip(middle, size)], [m + s for m, s in zip(middle, size)], patch,
               (axis, round(angle, 2)) if abs(angle) > .01 else None, glow, texture, [round(m, 3) for m in middle])


def coil(radius, y, thick, patches, turns=1.0, rise=0.0, parts=12):
    """A beam wound around the upright middle line, `rise` higher after every turn. `thick` is (height, depth)."""
    out = []
    for k in range(round(turns * parts)):
        a, b = k / parts * TURN, (k + 1) / parts * TURN
        high, wide = y + rise * (k + .5) / parts, radius / math.cos(TURN / parts / 2)
        out.append(rod((8 + math.cos(a) * wide, high, 8 + math.sin(a) * wide), (8 + math.cos(b) * wide, high, 8 + math.sin(b) * wide),
                       thick, patches[k % len(patches)], "y"))
    return out


def disc(low, high, half, patch, glow=False):
    """A round slab: two boxes laid across each other."""
    inner = half * .7
    return [box((8 - half, low, 8 - inner), (8 + half, high, 8 + inner), patch, glow=glow),
            box((8 - inner, low + .03, 8 - half), (8 + inner, high - .03, 8 + half), patch, glow=glow)]


def hanging(texture, wide=1.0, high=1.0):
    """A picture upside down. Turned over with the model it would go dark, so its two sheets change places instead."""
    return standing(texture, 8 - 8 * wide, 8 + 8 * wide, 8 - 8 * high, 8 + 8 * high, (16, 16, 0, 0), (0, 0, 16, 16))


# ---------------------------------------------------------------- sand

def wydmy_pyl():
    """A cloud of dust, browner than the floor."""
    return puff(48, 17, SAND, 8)


def wydmy_piach():
    """Sand thrown up from the ground in a fan, with clods in it."""
    n = 64
    u, v = grid(n)
    up = (1 - v) / 2
    heat = np.zeros((n, n))
    rng = random.Random(30)
    for k in range(15):
        x = (k - 7) / 7
        tall, lean = rng.uniform(.6, .95) * (1 - .42 * abs(x)), x * rng.uniform(.5, .72)
        s = up / tall
        off = np.abs(u - x * .3 - lean * np.clip(s, 0, 1) ** 1.5)
        wide = (.13 * (1 - s * .55) + .02) * np.clip((1 - s) * 3, 0, 1) ** .6
        heat = np.maximum(heat, np.where((s < 1) & (off < wide), .82 - .42 * s + .16 * (u < x * .3 + lean * s ** 1.5) - .2 * (k % 3 == 1), 0))
    for k in range(17):
        a, away, size = rng.gauss(0, .62), rng.uniform(.95, 1.8), rng.uniform(.03, .07)
        x, y = math.sin(a) * away * .62, 1 - math.cos(a) * away
        heat = np.where((np.abs(u - x) < size) & (np.abs(v - y) < size), np.where(u - x + v - y < 0, .85, .5), heat)
    return paint(heat, SAND, 7)


def wydmy_krag():
    """A ring of sand that is blown outwards along the ground."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    rough = noise((8, n * 4), (1, 26), 4)[0][(a * n * 4).astype(int) % (n * 4)]
    outer = .8 + .17 * rough
    body = soft(r, .42, .86) * (r < outer) * (.42 + .6 * fbm((n, n), (12, 12), 33))
    lines = (np.abs((a * 40 + 2.4 * r) % 1 - .5) < .2) * soft(r, .45, .7) * (r < outer - .05) * .2
    edge = (r < outer) & (r > outer - .07)
    return paint(np.where(edge, .7 + .3 * rough, np.where(body > .16, body + lines, 0)), SAND, 7)


def wydmy_blask():
    """Light that falls from above, narrow at its top: warm enough to be seen before pale sand."""
    n = 64
    u, v = grid(n)
    down = (1 + v) / 2
    wide = .3 + .66 * down
    x = u / wide
    lanes = noise((8, 256), (1, 13), 12)[0][np.clip(((x + 1) * 128).astype(int), 0, 255)]
    heat = np.where(np.abs(x) < 1, .3 + .5 * lanes - .12 * down, 0) * soft(1.02 - np.abs(x), 0, .2) * soft(1 - down, 0, .1)
    out = paint(heat, SUN, 7)
    out[..., 3] *= .62
    return out


# ---------------------------------------------------------------- 30 the fennec: burrows and very large ears

def wydmy_nora():
    """A burrow seen from above: a dark hole with what was dug out around it."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v * 1.06), (np.arctan2(v, u) / TURN) % 1
    rough = noise((8, n * 4), (1, 17), 9)[0][(a * n * 4).astype(int) % (n * 4)]
    outer, hole = .7 + .26 * rough, .44 + .06 * rough
    lit = .5 + .34 * np.clip((-u * .4 - v * .9) * np.where(r > (outer + hole) / 2, 1, -1.3), -1, 1)
    heat = np.where((r < outer) & (r >= hole), lit + .18 * (fbm((n, n), (9, 9), 8) - .5), 0)
    rng = random.Random(3)
    for k in range(14):
        b, away, size = rng.uniform(0, TURN), rng.uniform(.8, .95), rng.uniform(.03, .06)
        heat = np.where((np.abs(u - math.cos(b) * away) < size) & (np.abs(v - math.sin(b) * away) < size), .6, heat)
    out = paint(np.where((r < outer) & (r > outer - .05), .24, heat), SAND, 7)
    deep = np.where(r < hole, 1, 0)
    dark = tone(deep, (52, 28, 14))
    dark[..., :3] *= (1 - .75 * soft(v, -.35, .25))[..., None]
    return over(dark, out)


def wydmy_uszy():
    """What is to be seen of him while he waits in the sand: his ears, and two eyes."""
    return drawn(64, [
        ((188, 128, 62), [(-1, .99), (-.9, .84), (-.5, .7), (0, .62), (.5, .7), (.9, .84), (1, .99)], "soft"),
        (FUR, [(.08, .6), (.14, -.05), (.3, -.8), (.44, -.98), (.58, -.72), (.76, -.05), (.62, .6)], "soft"),
        (PINK, [(.25, .45), (.27, -.05), (.4, -.68), (.5, -.62), (.6, -.05), (.5, .45)], "soft"),
        (CREAM, [(.3, .5), (.33, .1), (.43, -.18), (.52, .1), (.5, .5)], "soft"),
        (FUR, [(-.62, .86), (-.58, .46), (-.3, .3), (.3, .3), (.58, .46), (.62, .86)], "soft"),
        (TEAL, [(-.1, .38), (0, .26), (.1, .38), (0, .52)]),
        (NIGHT, (.3, .64, .13, .15)), ((255, 255, 255), (.26, .58, .045, .05)),
        ((214, 154, 82), [(-1, .99), (-.7, .9), (-.2, .84), (.3, .9), (.8, .88), (1, .99)], "soft"),
    ], mirror=True)


def fennec():
    """The fennec in the middle of a leap to the right."""
    return drawn(96, [
        (FURS, [(-.3, .16), (-.5, .46), (-.52, .84)], (.2, .1)), (FURS, [(.2, .1), (.46, .4), (.6, .66)], (.16, .09)),
        (FUR, [(-.48, .14), (-.62, -.12), (-.8, -.44), (-.98, -.5), (-.98, -.14), (-.82, .12), (-.56, .3)], "soft"),
        (CREAM, [(-.84, -.42), (-.98, -.48), (-.98, -.12), (-.84, -.1), (-.76, -.24)], "soft"),
        (FURS, [(.42, -.38), (.26, -.78), (.36, -.99), (.56, -.86), (.68, -.34)]),
        (FUR, [(-.64, .12), (-.4, -.14), (.06, -.2), (.36, -.16), (.44, .08), (.2, .28), (-.22, .32), (-.54, .34)], "soft"),
        (CREAM, [(-.28, .24), (.1, .14), (.34, .12), (.18, .28), (-.14, .33)], "soft"),
        (FUR, [(-.46, .18), (-.66, .44), (-.84, .78)], (.24, .1)), (FUR, [(.32, .06), (.58, .26), (.84, .4)], (.18, .1)),
        (CREAM, (-.84, .8, .08, .06)), (CREAM, (.86, .41, .08, .06)),
        (TEAL, [(.2, .1), (.3, -.02), (.36, -.16)], .09),
        (FUR, [(.18, -.08), (.2, -.36), (.42, -.46), (.66, -.36), (.94, -.18), (.9, -.05), (.62, .02), (.34, .06)], "soft"),
        (CREAM, [(.46, -.06), (.68, -.16), (.93, -.14), (.88, -.04), (.62, .03)], "soft"),
        (FUR, [(.16, -.24), (-.2, -.66), (-.22, -.98), (.1, -.94), (.44, -.4)]), (CLAYS, [(.2, -.4), (-.08, -.7), (-.1, -.88), (.06, -.84), (.33, -.45)]),
        (NIGHT, (.95, -.15, .05, .05)), (NIGHT, (.62, -.22, .065, .075)), ((255, 255, 255), (.6, -.25, .025, .028))])


def wydmy_fenek():
    """One of the fennecs of sand that jump out of the burrows."""
    return recolored(fennec(), DUNE, 9)


def wydmy_echo():
    """What he hears: rings that run along the ground and come back."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    heat = np.zeros((n, n))
    for away, wide, count, turn in ((.24, .035, 3, .1), (.46, .045, 5, .4), (.69, .05, 7, 0), (.92, .055, 9, .3)):
        gap = np.abs((a * count + turn) % 1 - .5) < .4
        heat = np.maximum(heat, soft(wide - np.abs(r - away), 0, .03) * np.where(gap, .5 + .5 * away, .12))
    ticks = (np.abs((a * 36) % 1 - .5) < .12) & (r > .74) & (r < .84)
    return paint(np.maximum(heat, np.maximum(ticks * .5, blur(heat, 1.6) * .45)), OASIS)


# ---------------------------------------------------------------- 31 the scarab: his ball is the sun

def wydmy_slonko(phase=0.0):
    """The ball he rolls: a small sun. A picture and no solid shape, because the game keeps the sides of those in the
    dark; it turns in its frames and not with the model, or it would go dark upside down."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) - TURN / 3 * phase
    stream = .5 + .5 * np.sin(3 * a - 7 * r)
    heat = np.where(r < .68, 1.08 - .5 * (r / .68) ** 1.7 - .26 * stream * soft(r, .1, .4), 0)
    for k in range(3):
        for turn, away, size in ((.02, .4, .13), (.19, .5, .08)):
            b = (turn + (k + phase) / 3) * TURN
            heat = np.where(np.hypot(u - math.cos(b) * away, v - math.sin(b) * away) < size, .42, heat)
    heat = np.where((r < .68) & (r > .6), .34, heat)
    off = np.abs((a / TURN * 12) % 1 - .5) / 12 * TURN * r
    s = (r - .7) / .26
    heat = np.where((s > 0) & (s < 1) & (off < .1 * (1 - s)), .8 - .4 * s, heat)
    return over(paint(heat, SUN, 10), paint(np.where(r > .66, soft(.98 - r, 0, .3) * .26, 0), SUN, 10))


def wydmy_slonce():
    """The full sun: rays and tongues of fire by turns, and a face out of an old tale that looks down on everyone."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    heat = np.zeros((n, n))
    for k in range(20):
        long, wide, wave = ((.98, .115, 0), (.86, .07, .014))[k % 2]
        s = (r - .5) / (long - .5)
        middle = k / 20 + wave * np.sin(np.clip(s, 0, 1) * 6.4)
        off = np.abs((a - middle + .5) % 1 - .5) * TURN * r
        inside = (s > -.2) & (s < 1) & (off < wide * np.clip(1 - s, 0, 1) ** (.9 - .4 * (k % 2)))
        heat = np.where(inside, np.maximum(heat, (.66, .84)[k % 2] - .34 * np.clip(s, 0, 1)), heat)
    rays = np.clip(heat, 0, 1)
    under = paint(np.where(rays > 0, rays, blur(np.where(rays > 0, 1, 0), 2.4) * .26), SUN, 10)
    brown, warm = (150, 70, 14), (255, 214, 92)
    face = drawn(n, [
        ((236, 138, 22), (0, 0, .56, .56)), (warm, (0, 0, .5, .5)), ((255, 232, 140), (0, -.08, .4, .36)),
        ((255, 150, 60), (.29, .12, .09, .06)),
        (brown, [(.08, -.12), (.2, -.17), (.32, -.1)], (.05, .03)), (brown, [(.1, -.02), (.2, .03), (.31, -.03)], .045),
        ((240, 164, 44), [(0, -.06), (.05, .1), (0, .13)], .04), (brown, [(0, .24), (.09, .235), (.19, .17)], (.04, .025))], mirror=True, light=.14, line=.42)
    return over(face, under)


def wydmy_zar():
    """Where the sun touched the sand it melts: a glowing print with the rays still in it."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    heat = np.where(np.abs(r - .5) < .05, .95, np.where(r < .46, .3 + .42 * noise((n, n), (9, 9), 6), 0))
    for k in range(16):
        long = (.96, .74)[k % 2]
        s, off = (r - .58) / (long - .58), np.abs((a - k / 16 + .5) % 1 - .5) * TURN * r
        heat = np.where((s > 0) & (s < 1) & (off < .07 * (1 - s)), 1 - .55 * s, heat)
    return over(paint(heat, SUN, 9), tone(np.clip(soft(.95 - r, 0, .35), 0, 1), (110, 52, 8), .42))


# ---------------------------------------------------------------- 32 the cobra: her bite, her eyes, her coils

def wydmy_kobra_glowa():
    """Her head from the side at the moment of the bite: the hood spread, the jaws as wide as they go."""
    red = (206, 62, 74)
    return drawn(64, [
        (TEALS, [(-.98, .2), (-.86, -.5), (-.5, -.92), (-.16, -.6), (-.04, -.1), (-.2, .5), (-.5, .86), (-.84, .7)], "soft"),
        (TEAL, [(-.9, .1), (-.74, -.4), (-.48, -.72), (-.24, -.4), (-.2, .1), (-.34, .48), (-.56, .66), (-.8, .5)], "soft"),
        (GOLD, (-.52, -.08, .15, .26)), (NIGHT, (-.52, -.08, .07, .15)),
        ((120, 26, 50), [(-.2, .02), (.3, -.1), (.86, -.12), (.72, .52), (.3, .44), (-.1, .3)]),
        (red, [(-.04, .2), (.4, .2), (.72, .06), (.97, .12)], (.1, .05)), (red, [(.72, .06), (.96, -.04)], .045),
        (TEALS, [(-.36, .1), (-.06, .2), (.36, .42), (.76, .58), (.72, .74), (.3, .7), (-.12, .52), (-.38, .36)], "soft"),
        (CREAM, [(.52, .5), (.62, .53), (.6, .28)]), (CREAM, [(.66, .54), (.74, .56), (.73, .36)]),
        (CREAM, [(.6, -.12), (.76, -.14), (.74, .34)]), (CREAM, [(.36, -.1), (.48, -.12), (.46, .2)]),
        (TEAL, [(-.4, .06), (-.34, -.3), (0, -.52), (.4, -.5), (.78, -.38), (.96, -.24), (.92, -.1), (.5, -.06), (.1, .02), (-.16, .16)], "soft"),
        ((150, 246, 228), [(-.3, -.34), (0, -.54), (.36, -.52), (.1, -.44)]), (TEALS, [(.12, -.42), (.36, -.38), (.6, -.24)], (.09, .04)),
        (GOLD, [(.2, -.28), (.34, -.36), (.52, -.24), (.36, -.16)], "soft"), (NIGHT, (.37, -.26, .03, .09)), (NIGHT, (.86, -.26, .04, .03)),
    ], glow=(GOLD,))


def wydmy_kly():
    """The upper jaw from the front, two long fangs; upside down it is the lower one."""
    return drawn(64, [
        ((120, 26, 50), [(0, -.36), (.6, -.4), (.86, -.1), (.5, .1), (0, .06)], "soft"),
        (CREAM, [(.3, -.2), (.56, -.24), (.6, .2), (.44, .72), (.36, .2)]), (CREAM, [(.02, -.06), (.14, -.08), (.08, .16)]),
        (CREAM, [(.66, -.2), (.8, -.2), (.76, .1)]),
        (TEAL, [(0, -.72), (.6, -.68), (.94, -.36), (.96, .02), (.8, -.14), (.52, -.24), (0, -.2)], "soft"),
        ((150, 246, 228), [(0, -.66), (.5, -.62), (.8, -.42), (.4, -.52), (0, -.54)]),
    ], h=48, mirror=True)


def wydmy_oczy():
    """Two eyes with slits that look at nobody but you."""
    amber = (255, 206, 70)
    eyes = drawn(64, [
        ((8, 58, 66), [(.06, .14), (.3, -.28), (.7, -.42), (.98, -.36), (.92, .04), (.62, .32), (.3, .34)], "soft"),
        (TEAL, [(.12, .12), (.33, -.22), (.68, -.35), (.93, -.3), (.86, .02), (.6, .26), (.32, .28)], "soft"),
        (amber, [(.2, .1), (.36, -.14), (.66, -.26), (.84, -.22), (.78, .02), (.58, .19), (.36, .2)], "soft"),
        ((255, 246, 190), (.55, -.03, .15, .13)), (NIGHT, (.55, -.03, .05, .2, 8)), ((255, 255, 255), (.46, -.12, .035, .035)),
    ], h=32, mirror=True, glow=(amber, TEAL, (255, 246, 190)))
    return halo(eyes, TEAL, 3, .5)


def wydmy_hipnoza(phase=0.0):
    """A spiral that never ends: turquoise, gold and night by turns."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / TURN
    w = (a * 3 + 2.6 * r ** .8 - phase) % 1
    edge = r < .93 + .03 * np.sin(18 * TURN * a)
    lit = np.where(w < .44, .42 + .5 * soft(np.abs(w - .22), .24, 0), 0)
    out = paint(np.where(edge, lit, 0), OASIS, 8)
    out = over(out, tone(edge & (w >= .44) & (w < .56), GOLD))
    out = over(out, tone(edge & (w >= .56), (26, 18, 52), .72))
    ring_ = np.abs(r - .95) < .035
    return over(tone(ring_, (14, 92, 98)), out)


def serpent():
    """The giant cobra of the oasis: a coil on the ground, a swaying neck, the hood with two eyes on its back (that side is
    seen by the player) and open jaws."""
    out = coil(9.5, -13.4, (5, 5), (8, 8, 10), 1.1, 2, 14)
    spine = [(-13, 13), (-6, 17.5), (2, 17.6), (10, 14.4), (17, 11), (25, 9)]
    for k, ((y0, z0), (y1, z1)) in enumerate(zip(spine, spine[1:])):
        wide, deep = 7.4 - .5 * k, 6.6 - .35 * k
        for half, patch in ((0, 8), (1, (10, 8)[k % 2])):
            a, b = (y0 + (y1 - y0) * half / 2, z0 + (z1 - z0) * half / 2), (y0 + (y1 - y0) * (half + 1.1) / 2, z0 + (z1 - z0) * (half + 1.1) / 2)
            out.append(rod((8, *a), (8, *b), (wide, deep), patch))
            out.append(rod((8, a[0], a[1] - deep / 2 + .4), (8, b[0], b[1] - deep / 2 + .4), (wide * .66, 1.6), (6, 5)[half]))
    # The hood follows the neck; every step wider and narrower again, with a dark rim behind it.
    hood = [(3.5, 5), (6.5, 8.6), (9.5, 11), (12.5, 12), (15.5, 11.6), (18.5, 9.4), (21.5, 6.6)]
    at = lambda y: float(np.interp(y, [p[0] for p in spine], [p[1] for p in spine]))
    for (y, half) in hood:
        a, b = (8, y, at(y) + .4), (8, y + 3.2, at(y + 3.2) + .4)
        out.append(rod(a, b, (half * 2, 2.2), 8))
        out.append(rod(a, b, (half * 2 + 2, 1.5), 10))
        out.append(rod((8, a[1], a[2] - 1), (8, b[1], b[2] - 1), (half * 1.5, 1), 9))
    for side in (-1, 1):
        x = 8 + side * 6
        for (y0, y1, wide, patch, off) in ((9, 17, 6.4, 5, 1.5), (10.6, 15.4, 3.4, 12, 1.9)):
            out.append(rod((x, y0, at(y0) + off), (x, y1, at(y1) + off), (wide, 1.2), patch))
        out.append(rod((8 + side * 3, 7, at(7) + 1.5), (8 + side * 3, 9.6, at(9.6) + 1.5), (4, 1.2), 5))
    # The head, looking ahead.
    head = [box((3, 25, 2), (13, 30.4, 12), 8), box((3.8, 26, -8), (12.2, 29.6, 2.4), 8), box((4.6, 25.2, -7.4), (11.4, 26.2, 4), 15),
            box((5.4, 29.4, -7), (10.6, 30.2, 2), 9), rod((8, 24.4, 8), (8, 19.6, -5), (8, 2), 10), rod((8, 25.2, 7), (8, 20.8, -4.6), (6.4, .8), 15),
            rod((8, 24, 2), (8, 22.4, -7), (1.4, .8), 3), box((7.3, 30, 1), (8.7, 32, 11), 5)]
    for x in (4.2, 10.4):
        head += [box((x, 20.6, -7.6), (x + 1.4, 26, -6.2), 11), box((x + .3, 18.6, -7.2), (x + 1.1, 20.8, -6.4), 11), box((x + .2, 20.6, -4.6), (x + 1.2, 23, -3.6), 11)]
    for x0, x1, slit in ((2.4, 3.2, 2.2), (12.8, 13.6, 13.4)):
        head += [box((x0, 26.6, 3), (x1, 29.4, 7), 13, glow=True), box((slit, 26.6, 4.6), (slit + .4, 29.4, 5.4), 12)]
    head += [box((2.2, 29.2, 2), (5, 30.8, 8), 10), box((11, 29.2, 2), (13.8, 30.8, 8), 10)]
    return out + head


# ---------------------------------------------------------------- 33 the cactus bud: hugs hurt

def wydmy_serce():
    """A heart, and spines all around it: he means well."""
    spine, leaf = (250, 236, 190), (112, 184, 78)
    around = []
    for k in range(18):
        a = (k + .5) / 18 * TURN
        x, y = math.sin(a), -math.cos(a) * .9 + .02
        reach = (.98, .86)[k % 2]
        around.append((spine, [(x * .5 - y * .07, y * .5 + x * .07), (x * reach, y * reach), (x * .5 + y * .07, y * .5 - x * .07)]))
    heart = [(0, .78), (-.42, .4), (-.72, .0), (-.72, -.36), (-.46, -.58), (-.16, -.5), (0, -.28), (.16, -.5), (.46, -.58), (.72, -.36), (.72, 0), (.42, .4)]
    small = [(x * .62, y * .62 - .01) for x, y in heart]
    return drawn(64, [*around, (leaf, heart, "soft"), ((246, 120, 136), small, "soft"), ((255, 214, 214), (-.27, -.21, .09, .06, -30))])


def needle():
    """One spine, flying point first."""
    return [box((7.1, 7.1, 9), (8.9, 8.9, 16), 2, texture="g"), box((7.4, 7.4, 3), (8.6, 8.6, 9.2), 6, texture="g"), box((7.7, 7.7, -2), (8.3, 8.3, 3), 3, texture="g")]


def needles_out(count=14):
    """All of them at once, away from him: one model, so that the many spines cost the game no more than one."""
    out = []
    for k in range(count):
        a, high = (k + .5) / count * TURN, 8 + 1.6 * (k % 3 - 1)
        for near, far, wide, patch in ((9, 13.5, .95, 2), (13.5, 18, .7, 6), (18, 22, .4, 3)):
            out.append(rod((8 + math.cos(a) * near, high, 8 + math.sin(a) * near), (8 + math.cos(a) * far, high, 8 + math.sin(a) * far), (wide, wide), patch,
                           "y", texture="g"))
    return out


def needles_down(seed, count=17):
    """A handful of the rain, points down; half of them a little behind the others."""
    rng, out = random.Random(seed), []
    for k in range(count):
        a, away = k * 2.4 + rng.uniform(-.3, .3), 3 + 19 * ((k + .5) / count) ** .6
        x, z, y = 8 + math.cos(a) * away, 8 + math.sin(a) * away, -16 + 20 * rng.random() ** 1.6
        for low, high, wide, patch in ((0, 3.5, .22, 3), (3.5, 8, .4, 6), (8, 12, .58, 2)):
            out.append(box((x - wide, y + low, z - wide), (x + wide, y + high, z + wide), patch, texture="g"))
    return out


def cactus_ball():
    """A small round cactus with a flower."""
    g = lambda a, b, patch: box(a, b, patch, texture="g")
    out = [g((3, 0, 4), (13, 8, 12), 1), g((4, 0, 3), (12, 8, 13), 1), g((4.4, 8, 4.4), (11.6, 9.4, 11.6), 0)]
    for k in range(4):
        x = 4.2 + 2.2 * k
        out += [g((x, .6, 2.6), (x + 1, 8.4, 13.4), 0), g((2.6, .6, x), (13.4, 8.4, x + 1), 0)]
        out += [g((x + .2, (2, 5)[k % 2], 1.4), (x + .8, (2.6, 5.6)[k % 2], 14.6), 3), g((1.4, (5, 2)[k % 2], x + .2), (14.6, (5.6, 2.6)[k % 2], x + .8), 3)]
    return out + [g((6, 9.2, 4.6), (10, 10.8, 11.4), 4), g((4.6, 9.2, 6), (11.4, 10.8, 10), 4), g((6.8, 10.4, 6.8), (9.2, 11.8, 9.2), 6)]


def cactus():
    """What he dreams to be: a tall cactus with a blissful face (on the side of the player)."""
    g = lambda a, b, patch: box(a, b, patch, texture="g")
    out = [g((3, -16, 3), (13, 24, 13), 1), g((4, 24, 4), (12, 26.4, 12), 0)]
    for k in range(4):
        x = 3.6 + 2.4 * k
        out += [g((x, -16, 2.2), (x + 1.5, 24.8, 13.8), 0), g((2.2, -16, x), (13.8, 24.8, x + 1.5), 0)]
        for row in range(5):
            y = -13 + 7 * row + 3.4 * (k % 2)
            out += [g((1, y, x + .4), (15, y + .7, x + 1.1), 3)]
            if row < 3:
                out += [g((x + .4, y, 1), (x + 1.1, y + .7, 15), 3)]
    for x in (4.2, 9.2):  # eyes shut with joy, and cheeks
        out += [g((x, 17, 13.6), (x + .9, 18.2, 14.3), 14), g((x + .8, 17.9, 13.6), (x + 1.9, 19, 14.3), 14), g((x + 1.7, 17, 13.6), (x + 2.6, 18.2, 14.3), 14)]
    out += [g((3, 14, 13.6), (5, 15.6, 14.2), 12), g((11, 14, 13.6), (13, 15.6, 14.2), 12)]
    return out + [g((6.2, 13.4, 13.6), (9.8, 15.4, 14.4), 14), g((6.8, 13, 13.6), (9.2, 14, 14.4), 14), g((7, 13.2, 14.2), (9, 14.2, 14.7), 15)]


def cactus_arm():
    """His right arm, a flower in the hand; it hangs on the shoulder at the middle of the model."""
    g = lambda a, b, patch: box(a, b, patch, texture="g")
    out = [g((8, 5, 5), (22, 11, 11), 1), g((18, 6, 4.6), (24.6, 17, 11.4), 1), g((18.8, 17, 5.4), (23.8, 18.6, 10.6), 0)]
    for k in range(3):
        c = 5.3 + 2 * k
        out += [g((18.6 + 1.9 * k, 6.2, 4), (19.8 + 1.9 * k, 17.6, 12), 2), g((17.4, 6.2, c), (25.2, 17.6, c + 1.2), 2), g((8, 4.4, c), (20, 11.6, c + 1.2), 2)]
        out += [g((16.8, 8 + 3 * k, 7.7), (26, 8.6 + 3 * k, 8.3), 3), g((10 + 3.4 * k, 7.6, 4), (10.6 + 3.4 * k, 8.2, 12), 3)]
    return out + [g((19.2, 18.4, 7), (23.4, 20, 9), 4), g((20.2, 18.4, 6), (22.4, 20, 10), 4), g((20.6, 19.8, 7.2), (22, 20.8, 8.8), 6)]


def wydmy_kwiat():
    """The flower on his head, wide open."""
    parts = []
    for ring_, (count, reach, long, wide, colour) in enumerate(((9, .58, .4, .2, (18, 134, 136)), (9, .5, .38, .17, TEAL), (7, .32, .27, .13, (168, 246, 228)))):
        for k in range(count):
            a = (k + .5 * ring_) / count * TURN
            parts.append((colour, (math.sin(a) * reach, -math.cos(a) * reach, wide, long, math.degrees(a))))
    parts += [((255, 200, 60), (0, 0, .2, .2)), ((226, 140, 30), (.02, .04, .11, .1))]
    parts += [((255, 232, 140), (math.sin(k) * .15, -math.cos(k) * .15, .03, .03)) for k in np.arange(0, 6.2, .9)]
    return drawn(96, parts)


# ---------------------------------------------------------------- 34 the falcon: the sun aims, he falls

def wydmy_pioro():
    """A feather he loses at such a speed: brown, barred, turquoise at its tip."""
    return drawn(32, [
        (FURS, [(-.56, .66), (-.3, .02), (.3, -.7), (.84, -.92), (.74, -.42), (.34, .2), (-.2, .62)], "soft"),
        (TEAL, [(.24, -.62), (.84, -.92), (.72, -.36), (.52, -.16)], "soft"),
        (CREAM, [(-.36, .1), (.1, .34)], .09), (CREAM, [(-.12, -.22), (.32, .06)], .09),
        ((250, 236, 200), [(-.92, .94), (-.3, .3), (.6, -.66)], (.12, .06))])


def wydmy_celownik():
    """The sun aims: a ring, four wedges that point to the middle, and the mark of a hit in turquoise."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    heat = np.where(np.abs(r - .86) < .035, .8, 0)
    heat = np.maximum(heat, np.where((np.abs(r - .95) < .03) & ((a * 24) % 1 < .5), .5, 0))
    quarter = np.abs((a * 4 + .5) % 1 - .5) / 4 * TURN * r
    heat = np.maximum(heat, np.where((r > .36) & (r < .84) & (quarter < (r - .36) * .34), 1 - .5 * np.abs(quarter) / np.maximum((r - .36) * .34, .01), 0))
    heat = np.maximum(heat, np.where((np.abs(r - .6) < .02) & (np.abs((a * 4) % 1 - .5) < .3), .62, 0))
    cool = np.where((np.abs(r - .24) < .035) | (r < .08), .8, 0)
    out = over(paint(cool, OASIS), paint(heat, SUN, 9))
    return over(out, tone(blur(np.where(np.maximum(heat, cool) > 0, 1.0, 0), 1.7), (96, 40, 4), .6))


def wydmy_stozek():
    """The cone of vapour around whatever flies faster than sound, its point ahead."""
    n = 64
    u, v = grid(n)
    down = (1 + v) / 2
    wide = .06 + .88 * down ** .85
    x = np.abs(u) / wide
    heat = np.zeros((n, n))
    for middle, thick, power in ((.3, .1, 1), (.58, .13, .9), (.88, .11, .75)):
        bow = down + .16 * (1 - x ** 2) * middle
        heat = np.maximum(heat, np.where(x < 1, soft(thick - np.abs(bow - middle - .06), 0, thick * .7) * power, 0))
    torn = fbm((n, n), (7, 9), 12)
    heat = np.where(x < 1, np.maximum(heat, soft(x, .72, 1) * .8 * (1 - .4 * down)) * (.62 + .6 * torn), 0)
    heat = np.maximum(heat, np.where((down < .2) & (x < 1), .95 - 2 * down, 0))
    return paint(heat, VAPOUR, 7)


def wydmy_sokol():
    """The falcon the sun lets fall: wings thrown up, talons first."""
    dark, bird, pale, bright = (70, 62, 56), (150, 140, 130), (205, 200, 190), (255, 255, 255)
    parts = [(bird, [(0, -.1), (.07 + .1 * k, -.8 + .05 * k), (.2 + .12 * k, -.72 + .07 * k), (.14, -.06)]) for k in range(3)]
    parts += [(dark, [(.1, -.12), (.42, -.56), (.74, -.86), (.99, -.98), (.99, -.6), (.94, -.24), (.82, .06), (.62, .24), (.4, .3), (.2, .26)])]
    for k, (x, y, x1, y1) in enumerate(((.62, -.74, .97, -.62), (.58, -.66, .97, -.3), (.52, -.58, .9, .0), (.46, -.48, .78, .2), (.38, -.38, .6, .32),
                                        (.3, -.28, .42, .36))):
        parts.append(((bird, pale)[k % 2], [(x, y), (x1, y1)], (.2, .1)))
    parts += [(pale, [(.1, -.16), (.42, -.6), (.74, -.88), (.99, -.98), (.7, -.7), (.42, -.4), (.16, -.02)]),
              (bright, [(.12, -.14), (.44, -.6), (.74, -.87), (.96, -.96)], (.07, .03))]
    parts += [(bird, (0, .14, .24, .42)), (pale, (0, .2, .17, .34))]
    parts += [(dark, [(.02, .0 + .12 * k), (.1, -.04 + .12 * k)], .035) for k in range(4)]
    parts += [(bird, [(.1, .42), (.2, .6), (.26, .74)], (.13, .08))]
    for x, y in ((.12, .92), (.27, .99), (.42, .9)):
        parts.append((bright, [(.26, .72), ((.26 + x) / 2 + (x - .26) * .3, (.72 + y) / 2), (x, y)], (.07, .02)))
    parts += [(bird, (0, .44, .19, .18)), (pale, (0, .5, .13, .1)), (dark, [(.08, .46), (.17, .48), (.14, .66), (.07, .58)]),
              (bright, (.085, .41, .05, .035)), (dark, (.08, .415, .022, .03)), (bright, [(0, .48), (.055, .5), (.03, .6), (0, .7)])]
    bird_ = np.pad(drawn(116, parts, mirror=True, light=.3, line=.2), ((6, 6), (6, 6), (0, 0)))
    return halo(recolored(bird_, LIGHT, 11), (255, 176, 40), 4, .7)


# ---------------------------------------------------------------- 35 the jerboa: a boxer on springs

def feet():
    """The soles of both feet; they are nearly as long as he is."""
    return drawn(64, [
        (NIGHT, (.17, -.86, .05, .1)), (NIGHT, (.36, -.92, .05, .08)), (NIGHT, (.55, -.84, .05, .1)),
        (FUR, (.17, -.62, .11, .23)), (FUR, (.36, -.7, .11, .24)), (FUR, (.55, -.6, .11, .22)),
        (FUR, [(.08, .5), (.05, -.1), (.1, -.44), (.36, -.54), (.62, -.42), (.66, -.06), (.58, .5), (.46, .9), (.32, .98), (.18, .88)], "soft"),
        (CREAM, [(.17, .5), (.15, -.02), (.36, -.12), (.56, 0), (.49, .5), (.33, .88)], "soft"),
        (PINK, (.36, -.26, .18, .12)), (PINK, (.17, -.62, .055, .1)), (PINK, (.36, -.7, .055, .1)), (PINK, (.55, -.6, .055, .1)), (PINK, (.34, .66, .09, .14))],
        mirror=True)


def wydmy_lapy():
    """What the enemy sees last."""
    return halo(feet(), (255, 214, 120), 3, .55)


def wydmy_cien_lap():
    """The shadow of the same feet on the ground, while he is still falling."""
    return tone(np.where(feet()[..., 3] > .5, 1, 0), (58, 30, 12), .72)


def wydmy_fala():
    """A dune that rolls like a wave."""
    deep, sand, light, foam = (150, 88, 36), (206, 142, 72), (236, 186, 112), (255, 238, 190)
    return drawn(96, [
        (deep, [(-1, .5), (-.8, .24), (-.44, -.06), (-.08, -.34), (.3, -.46), (.66, -.4), (.88, -.2), (.94, .06), (.82, .16), (.76, 0), (.6, -.08), (.5, .06),
                (.56, .26), (.78, .5)], "soft"),
        (sand, [(-1, .5), (-.74, .26), (-.38, -.02), (-.04, -.26), (.28, -.36), (.5, -.3), (.36, -.12), (.32, .14), (.44, .5)], "soft"),
        (light, [(-.84, .44), (-.5, .12), (-.16, -.12), (.2, -.26)], (.05, .1)), (light, [(-.5, .46), (-.24, .16), (.02, -.02), (.2, -.1)], (.05, .08)),
        (light, [(-.1, .46), (.02, .22), (.16, .08)], (.05, .07)),
        (foam, [(.2, -.44), (.5, -.46), (.78, -.34), (.92, -.12), (.94, .06)], (.05, .12)),
        (foam, (.84, .18, .07, .06)), (foam, (.7, .1, .05, .05)), (foam, (.95, .24, .035, .035)), (foam, (.62, .02, .04, .04)), (foam, (.76, .3, .03, .03))], h=48)


def wydmy_lej():
    """The funnel he leaves: steps of sand that slide to its middle, and rays of what was thrown out."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    rough = noise((8, n * 4), (1, 22), 5)[0][(a * n * 4).astype(int) % (n * 4)]
    lit = np.clip((-u * .45 - v * .9) / np.maximum(r, .05), -1, 1)
    rim = .6 + .06 * rough
    step = np.floor(r / rim * 5) / 5
    heat = np.where(r < rim, np.maximum(.16 + .5 * step - .26 * lit * (r > .1), .2), 0)
    heat = np.where((r >= rim) & (r < rim + .12), .66 + .3 * lit, heat)
    for k in range(22):
        long = .8 + .19 * ((k * 7) % 5) / 4
        off = np.abs((a - (k + .3 * (k % 3)) / 22 + .5) % 1 - .5) * TURN * r
        s = (r - rim - .1) / (long - rim - .1)
        heat = np.where((s > 0) & (s < 1) & (off < .055 * (1 - s)), .62 - .2 * s, heat)
    return paint(heat, SAND, 8)


# ---------------------------------------------------------------- 36 the armadillo: his scales are the bricks of a pyramid

BRICKS = ((36, 178, 164), (214, 164, 92), (190, 104, 60), (232, 190, 118), (168, 86, 48), (240, 184, 58))


def wydmy_mur():
    """Courses of bricks, each four pixels high: glazed, sandstone, terracotta, pale, dark, gold. Below them slabs for the
    tops of the steps."""
    rng = np.random.default_rng(36)
    out = np.ones((32, 32, 4))
    for row, colour in enumerate(BRICKS):
        for col in range(5):
            x = col * 8 - row % 2 * 4
            shade = 1 + rng.uniform(-.09, .09)
            piece = np.array(colour) / 255 * shade
            for dy in range(4):
                line = np.array((1.16, 1, .92, .56))[dy]
                lo, hi = max(x, 0), min(x + 8, 32)
                if hi > lo:
                    out[row * 4 + dy, lo:hi, :3] = piece * line * (1 + rng.uniform(-.04, .04, (hi - lo, 1)))
                if 0 <= x < 32:
                    out[row * 4 + dy, x, :3] = piece * .56
    top = np.array((228, 192, 128)) / 255
    slab = np.ones((8, 32, 1)) * (1 + rng.choice([-.06, -.03, 0, 0, .03], (8, 32, 1)))
    slab[:, ::8], slab[3::4] = .74, .74
    out[24:, :, :3] = top * slab
    out[..., :3] = np.clip(out[..., :3], 0, 1)
    return out


def course(frm, to, row, scale=.18):
    """A layer of bricks around a box, its picture never stretched along the wall."""
    faces = {}
    for side in ("north", "south", "east", "west", "up", "down"):
        half = (to[0] - frm[0] if side in ("north", "south", "up", "down") else to[2] - frm[2]) * scale
        faces[side] = face("m", (8 - half, 12, 8 + half, 16) if side in ("up", "down") else (8 - half, row * 2, 8 + half, row * 2 + 2))
    return {"from": [round(c, 3) for c in frm], "to": [round(c, 3) for c in to], "faces": faces}


def pyramid():
    """Seven steps and a shining tip."""
    out = []
    for k, row in enumerate((4, 1, 0, 2, 3, 1, 0)):
        half = 22 - 3.05 * k
        out.append(course((8 - half, -12 + 3.7 * k, 8 - half), (8 + half, -12 + 3.7 * (k + 1), 8 + half), row))
    return out + [box((6.2, 13.8, 6.2), (9.8, 16, 9.8), 5, glow=True), box((7, 16, 7), (9, 18, 9), 14, glow=True)]


# ---------------------------------------------------------------- 37 the scorpion: patience, two claws, one sting

def sting():
    """The end of his tail, point ahead."""
    out = [box((5, 5.4, 9), (11, 11.4, 16), 3), box((4.4, 6, 10.2), (11.6, 10.8, 14.6), 4), box((5.8, 6.2, 15.4), (10.2, 10.6, 17.4), 5)]
    way = [(8.6, 10), (9.8, 4.6), (9.2, -1), (6.4, -5.6), (2.6, -8.2)]
    for k, ((y0, z0), (y1, z1)) in enumerate(zip(way, way[1:])):
        thick = (4.4, 3.2, 2.2, 1.3)[k]
        out.append(rod((8, y0, z0), (8, y1, z1), (thick, thick), (5, 12, 12, 9)[k], glow=k == 3))
    return out


def claw():
    """One half of a claw: the right one, hinged at the middle, closed when it points ahead."""
    way = [(8, 9), (13.5, 5), (17, -1), (17, -7.5), (13.4, -12.6), (9.2, -15)]
    out = [box((6, 5, 6), (13, 11, 12), 4), box((7, 4.4, 7), (11, 11.6, 11), 5)]
    for k, ((x0, z0), (x1, z1)) in enumerate(zip(way, way[1:])):
        high, deep = 6 - .7 * k, 6.4 - 1.05 * k
        out.append(rod((x0, 8, z0), (x1, 8, z1), (high, deep), (3, 3, 3, 5, 12)[k], "y"))
        out.append(rod((x0, 8.2 + high / 2, z0), (x1, 8.2 + high / 2, z1), (.8, deep * .5), (8, 5, 8, 6, 12)[k], "y"))
        if 0 < k < 4:  # teeth on the inner side
            x, z = (x0 + x1) / 2, (z0 + z1) / 2
            out.append(box((x - deep / 2 - 1.8, 7, z - 1), (x - deep / 2 + .6, 9, z + 1), 11))
    return out


def tail():
    """The tail of a scorpion as large as a house: it bends over from its root on the ground, the sting high above."""
    way = [(-13.4, 15), (-7.4, 17.8), (.6, 19.4), (9.4, 18.4), (17.4, 14), (22.6, 6.6), (23.4, -2)]
    out = [box((1, -16, 7), (15, -13.4, 21), 4)]
    for k, ((y0, z0), (y1, z1)) in enumerate(zip(way, way[1:])):
        wide, deep = 10.6 - .85 * k, 9 - .7 * k
        out.append(rod((8, y0, z0), (8, y1, z1), (wide, deep), (3, 5)[k % 2]))
        joint = (y0 + (y1 - y0) * .16, z0 + (z1 - z0) * .16)
        out.append(rod((8, y0, z0), (8, *joint), (wide + 1.8, deep + 1.8), 12))
        # A turquoise ridge along its back, plates on its sides.
        dy, dz = (y1 - y0) / math.dist((y0, z0), (y1, z1)), (z1 - z0) / math.dist((y0, z0), (y1, z1))
        back = deep / 2 + .5
        a, b = (y0 + (y1 - y0) * .3 - dz * back, z0 + (z1 - z0) * .3 + dy * back), (y0 + (y1 - y0) * .9 - dz * back, z0 + (z1 - z0) * .9 + dy * back)
        out.append(rod((8, *a), (8, *b), (wide * .36, 1.4), 8))
    out += [rod((8, 23.4, -1), (8, 18.4, -8.6), (9, 8.6), 3), rod((8, 22.6, -3.6), (8, 20.4, -6.8), (10, 9.8), 4), rod((8, 25.6, -4), (8, 20.4, -12), (3, 1.4), 8)]
    for (y0, z0), (y1, z1), thick, patch in (((19, -8), (12.4, -11.6), 5, 5), ((13, -11.4), (6.4, -12.2), 3.4, 12), ((7, -12.2), (1, -10.6), 2, 9)):
        out.append(rod((8, y0, z0), (8, y1, z1), (thick, thick), patch, glow=patch == 9))
    return out


def wydmy_jad(phase=0.0):
    """A pool of venom that boils."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    edge = .74 + .2 * noise((8, n * 4), (1, 9), 37)[0][(a * n * 4).astype(int) % (n * 4)]
    flow = fbm((n, n), (6, 6), 38)
    heat = np.where(r < edge, .3 + .32 * flow + .1 * np.sin(TURN * (r * 3 - phase)), 0)
    heat = np.where((r < edge) & (r > edge - .06), .2, heat)
    heat = np.where((r < edge - .06) & (r > edge - .12), .78, heat)
    rng = random.Random(7)
    for k in range(11):
        b, away, big = rng.uniform(0, TURN), rng.uniform(.05, .6), rng.uniform(.07, .16)
        age = (phase + k / 11 * 3) % 1
        d = np.hypot(u - math.cos(b) * away, v - math.sin(b) * away) / (big * (.35 + .65 * age))
        heat = np.where(d < 1, np.where(d > .68, .95, .5 if age < .75 else .3), heat)
    return paint(heat, OASIS, 9)


def wydmy_zyly():
    """Venom that runs through every crack of the ground."""
    n = 96
    u, v = grid(n)
    net = cracks(n, 41, 2.1, .99, (5, 9, 13, 17))
    heat = np.maximum(net * (1.05 - .45 * np.hypot(u, v)), np.where(np.hypot(u, v) < .1, 1, 0))
    return over(paint(heat, OASIS, 8), tone(blur(np.where(heat > .1, 1.0, 0), 2), (10, 52, 60), .85))


# ---------------------------------------------------------------- 38 the vulture: his shadow has a life of its own

INK, GLOOM, EMBER, RUFF, SKIN = (44, 24, 38), (86, 52, 60), (255, 156, 40), (206, 184, 168), (168, 92, 80)


def wydmy_cien():
    """The shadow of the vulture on the ground, wings spread, head ahead."""
    shape = drawn(64, [
        (INK, [(0, -.24), (.3, -.3), (.62, -.24), (.9, -.02), (.97, .14), (.74, .08), (.8, .28), (.6, .16), (.62, .38), (.44, .2), (.42, .42), (.24, .22), (0, .3)]),
        (INK, [(0, .1), (.14, .3), (.24, .68), (.12, .62), (.06, .76), (0, .66)]), (INK, (0, -.3, .13, .22)),
        (INK, (0, -.52, .09, .1)), (INK, [(0, -.56), (.05, -.6), (0, -.76)])], mirror=True, line=None)
    return tone(blur(shape[..., 3], .8), (48, 24, 26), .8)


def wydmy_sep_cien():
    """The same shadow when it has had enough of lying down: a hunched bird, wings like a cloak, eyes like embers."""
    parts = [(INK, [(0, -.12), (.2, -.4), (.48, -.7), (.8, -.9), (.98, -.93), (.99, -.5), (.95, 0), (.9, .42), (.79, .2), (.74, .66), (.6, .38), (.52, .84),
                    (.38, .52), (.26, .96), (.13, .62), (0, .8)])]
    for x, y, x1, y1 in ((.6, -.66, .93, -.1), (.52, -.6, .86, .3), (.44, -.52, .7, .5), (.34, -.42, .48, .7), (.24, -.3, .25, .8)):
        parts.append((GLOOM, [(x, y), ((x + x1) / 2 + .05, (y + y1) / 2), (x1, y1)], (.06, .025)))
    parts += [((214, 130, 56), [(.14, -.36), (.46, -.7), (.78, -.9), (.95, -.92)], (.05, .02)),
              (INK, (0, .1, .24, .5)), (GLOOM, (0, .16, .14, .38)),
              (RUFF, [(0, -.42), (.18, -.46), (.33, -.34), (.3, -.2), (.16, -.12), (0, -.1)], "soft"), (GLOOM, [(.08, -.34), (.12, -.18)], .03),
              (GLOOM, [(.2, -.36), (.22, -.22)], .03),
              (SKIN, [(0, -.3), (0, -.58)], .17), (SKIN, (0, -.62, .16, .14)), ((120, 60, 62), [(0, -.76), (.12, -.74), (.17, -.64), (.02, -.68)]),
              (EMBER, [(.03, -.62), (.14, -.69), (.13, -.6)]), ((240, 196, 120), [(0, -.6), (.07, -.55), (.04, -.4), (0, -.32)]),
              ((240, 196, 120), [(.1, .62), (.2, .78), (.16, .92)], (.07, .02)), ((240, 196, 120), [(.12, .64), (.3, .74), (.34, .86)], (.06, .02))]
    return halo(drawn(96, parts, mirror=True, glow=(EMBER,)), (70, 28, 62), 4, .7)


def wydmy_sep_nurek():
    """One of the shadows that fall: head first, wings pressed to its sides."""
    parts = [(INK, [(0, -.5), (.1, -1.3), (.26, -1.42), (.22, -.7), (.14, -.3)]),
             (INK, [(.06, .5), (.32, .24), (.56, -.3), (.78, -1.0), (.86, -1.44), (.62, -1.2), (.5, -.9), (.42, -1.1), (.3, -.6), (.12, -.3)])]
    parts += [(GLOOM, [(x, .2), (x1, y1)], (.06, .02)) for x, x1, y1 in ((.36, .76, -1.2), (.28, .56, -.96), (.2, .4, -.8))]
    parts += [((214, 130, 56), [(.24, .4), (.44, .06), (.62, -.4), (.82, -1.3)], (.05, .02)),
              (INK, (0, .2, .25, .56)), (GLOOM, (0, .16, .13, .4)),
              ((240, 196, 120), [(.14, .5), (.34, .78), (.32, 1.02)], (.08, .02)), ((240, 196, 120), [(.16, .52), (.44, .7), (.52, .9)], (.07, .02)),
              (RUFF, [(0, .58), (.18, .6), (.29, .74), (.16, .88), (0, .92)], "soft"), (GLOOM, [(.12, .66), (.1, .82)], .03),
              (SKIN, (0, .98, .16, .17)), (EMBER, [(.03, .98), (.14, .92), (.13, 1.03)]), ((240, 196, 120), [(0, 1.06), (.07, 1.1), (.03, 1.28), (0, 1.42)])]
    return halo(drawn(64, parts, h=96, mirror=True, glow=(EMBER,)), (70, 28, 62), 3, .7)


def wydmy_lotka():
    """A flight feather of the vulture: cream, its tip black."""
    return drawn(32, [
        ((240, 224, 192), [(-.56, .66), (-.3, .02), (.3, -.7), (.84, -.92), (.74, -.42), (.34, .2), (-.2, .62)], "soft"),
        (INK, [(.0, -.4), (.3, -.7), (.84, -.92), (.72, -.36), (.38, .12)], "soft"),
        ((132, 92, 70), [(-.92, .94), (-.3, .3), (.6, -.66)], (.12, .06))])


# ---------------------------------------------------------------- 39 the colossus: a core of light, and noon

def wydmy_rdzen():
    """The light in his breast: cut like a stone, turquoise and gold."""
    n = 64
    u, v = grid(n)
    cut = np.maximum(np.maximum(np.abs(u), np.abs(v)), (np.abs(u) + np.abs(v)) / 1.38)
    a = (np.arctan2(v, u) / TURN) % 1
    heat = np.where(cut < .34, 1.02 - .3 * cut, np.where((cut > .58) & (cut < .7), .62, 0))
    rays = (np.abs((a * 8 + .5) % 1 - .5) < .17) & (cut > .76) & (cut < np.where((a * 8 + .5) % 2 < 1, .98, .88))
    heat = np.where(rays, .8, heat)
    cool = np.where((cut > .4) & (cut < .52) & (np.abs((a * 4) % 1 - .5) < .4), .66, 0)
    cross = (np.minimum(np.abs(u), np.abs(v)) < .06) & (cut < .24)
    out = over(paint(np.where(cross, .6, 0), OASIS), over(paint(cool, OASIS), paint(heat, SUN, 9)))
    return over(out, tone(blur(np.where(out[..., 3] > 0, 1.0, 0), 1.6), (110, 46, 4), .75))


def wydmy_wiazka(phase=0.0):
    """A straight beam, as heavy as he is; rings of turquoise run along it."""
    u, v = plane(32, 64)
    side = np.abs(u)
    heat = np.where(side < .3, 1, np.where(side < .58, .76, np.where(side < .8, .46, np.where(side < .96, .16, 0))))
    ring_ = np.abs((v + 1) / 2 * 2 + side * .16 + phase) % 1
    out = paint(heat, SUN, 9)
    return np.where(((ring_ < .16) & (side < .9))[..., None], paint(.4 + .55 * (1 - side), OASIS, 8), out)


def glass():
    """Sand that has melted: crystals of green glass, still glowing at their feet."""
    out = [box((3, 0, 3), (13, 2, 13), 13, glow=True)]
    for x, z, lean_x, lean_z, tall, wide, patch in ((8, 8, 1, 0, 25, 5.2, 9), (3.6, 7, -5, 1, 17, 4, 8), (12.6, 9.4, 5, 2, 19, 4.2, 9),
                                                    (7, 13, 0, 5.4, 14, 3.6, 8), (9.6, 3, 1, -5, 15, 3.6, 10)):
        if abs(lean_x) >= abs(lean_z):
            out.append(rod((x, 0, z), (x + lean_x, tall, z), (wide, wide), patch, "z", glow=patch == 9))
            out.append(rod((x + lean_x * .7, tall * .7, z), (x + lean_x * 1.12, tall * 1.14, z), (wide * .55, wide * .55), 9, "z", glow=True))
        else:
            out.append(rod((x, 0, z), (x, tall, z + lean_z), (wide, wide), patch, "x", glow=patch == 9))
            out.append(rod((x, tall * .7, z + lean_z * .7), (x, tall * 1.14, z + lean_z * 1.12), (wide * .55, wide * .55), 9, "x", glow=True))
    return out


def wydmy_obrecz():
    """The hoop behind his head when it is lit: twelve tongues of light, a turquoise stone under every second one."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN + .25) % 1
    heat = np.where(np.abs(r - .56) < .06, .72, 0)
    heat = np.maximum(heat, np.where(np.abs(r - .56) < .022, 1, 0))
    for k in range(12):
        long = (.98, .84)[k % 2]
        s, off = (r - .65) / (long - .65), np.abs((a - k / 12 + .5) % 1 - .5) * TURN * r
        wide = (.085, .055)[k % 2] * np.sqrt(np.clip(1 - s, 0, 1)) * (1 + .5 * np.sin(np.clip(s, 0, 1) * 3))
        heat = np.where((s > 0) & (s < 1) & (off < wide), 1 - .55 * s, heat)
    stones = (np.abs((a * 6 + .5) % 1 - .5) / 6 * TURN * r < .06) & (np.abs(r - .56) < .065)
    out = over(paint(np.where(stones, .7, 0), OASIS), paint(heat, SUN, 9))
    return over(out, tone(blur(np.where(out[..., 3] > 0, 1.0, 0), 2), (120, 50, 4), .7))


def wydmy_tarcza_sl():
    """A sundial as wide as the fight; its noon is ahead."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(u, -v) / TURN) % 1
    heat = np.where(np.abs(r - .93) < .035, .74, np.where(np.abs(r - .7) < .02, .62, np.where(np.abs(r - .2) < .025, .8, 0)))
    for k in range(12):
        noon = k == 0
        off = np.abs((a - k / 12 + .5) % 1 - .5) * TURN * r
        heat = np.where((r > .74) & (r < .89) & (off < (.1 if noon else .05 if k % 3 == 0 else .025)), 1 if noon else .8, heat)
        heat = np.where((r > .24) & (r < .68) & (off < .012), .5, heat)
    ticks = (np.abs((a * 60 + .5) % 1 - .5) < .2) & (r > .64) & (r < .68)
    out = over(paint(np.where(ticks, .7, 0), OASIS), paint(heat, SUN, 9))
    ground = tone(np.where(r < .95, 1, 0), (150, 84, 26), .34)
    return over(over(out, tone(blur(np.where(out[..., 3] > 0, 1.0, 0), 1.2), (92, 40, 6), .6)), ground)


def wydmy_wskaznik():
    """The shadow on the sundial: it turns around the middle of the picture."""
    u, v = grid(64)
    along = -v
    return tone(np.where((along > -.12) & (along < .9) & (np.abs(u) < .13 * (1 - np.clip(along, 0, 1) * .9)), 1, 0), (58, 28, 20), .85)


def wydmy_slup(phase=0.0):
    """Noon itself: a pillar of light with the edges of a flame."""
    w, h = 48, 96
    u, v = plane(w, h)
    down = (1 + v) / 2
    wide = .74 + .24 * down ** 7 - .1 * (1 - down) ** 5
    x = np.abs(u) / wide
    lanes = noise((h, w), (5, 11), 62, 1 - phase)
    heat = np.where(x < .4, 1, np.where(x < .72, .62 + .34 * lanes, np.where(x < 1, .26 + .4 * lanes * (1 - x) / .28, 0)))
    ring_ = np.abs(((down + .06 * np.sqrt(np.clip(1 - x * x, 0, 1)) - phase / 3) * 3) % 1 - .5) < .07
    out = paint(heat, SUN, 10)
    out = np.where((ring_ & (x < .94))[..., None], paint(.55 + .4 * (1 - x), OASIS, 8), out)
    out[..., 3] *= soft(down, 0, .08)
    return out


# ---------------------------------------------------------------- 40 the swordsman: which of them is real

MIRAGE = ((0, 4, 66, 78, 1), (.2, 8, 104, 114, 1), (.45, 34, 176, 172, 1), (.7, 126, 234, 216, 1), (1, 246, 255, 250, 1))
RED = (222, 66, 52)


def wydmy_ciecie():
    """The way of his scimitar, and the red hem of the cloak that follows it."""
    n = 96
    u, v, r, behind = swept(n, 205)
    inside = behind < 1
    inner = .95 - .4 * np.clip(1 - behind, 0, 1) ** .55 * np.clip(behind * 9, 0, 1) ** .5
    across = (r - inner) / np.maximum(.95 - inner, 1e-3)
    heat = np.where(inside & (across > 0) & (r < .95), .3 + .74 * np.clip(across, 0, 1) ** 1.6 - .4 * behind, 0)
    heat = np.where(inside & (np.abs(r - .95) < .03) & (behind < .9), 1 - .5 * behind, heat)
    hem = inside & (behind < .8) & (np.abs(r - inner + .055 + .02 * np.sin(behind * 22)) < .032 * (1 - behind))
    return over(paint(heat, OASIS, 9), tone(hem, RED))


def wydmy_szermierz():
    """One of his mirages in the middle of a cut to the right."""
    cloak, cloth, pale = (70, 60, 60), (150, 130, 120), (236, 226, 214)
    figure = drawn(96, [
        (cloak, [(.02, -.4), (-.36, -.34), (-.72, -.16), (-.98, .06), (-.8, .12), (-.92, .36), (-.62, .3), (-.6, .54), (-.32, .4), (-.06, .3)], "soft"),
        (cloth, [(-.04, .26), (-.34, .52), (-.6, .92)], (.2, .1)), (cloth, [(.08, .26), (.42, .44), (.46, .92)], (.2, .1)),
        (cloak, [(-.72, .9), (-.5, .9), (-.46, .99), (-.7, .99)]), (cloak, [(.4, .88), (.6, .9), (.68, .99), (.4, .99)]),
        (pale, [(-.16, -.38), (.2, -.4), (.24, .02), (.18, .34), (-.16, .34), (-.2, 0)], "soft"), (cloak, [(-.2, .14), (.22, .1), (.22, .24), (-.18, .27)]),
        (cloth, [(-.1, -.3), (-.4, -.16), (-.58, -.3)], (.13, .09)),
        (cloth, [(.02, -.72), (-.22, -.74), (-.44, -.6), (-.6, -.64)], (.1, .04)),
        (pale, (.16, -.56, .14, .16)), (cloak, [(.03, -.54), (.3, -.56), (.3, -.42), (.16, -.34), (.04, -.4)]),
        (cloth, [(-.02, -.58), (-.02, -.78), (.14, -.9), (.32, -.8), (.36, -.64), (.18, -.66)], "soft"), (pale, [(0, -.68), (.16, -.8), (.33, -.7)], .05),
        ((255, 255, 255), (.24, -.585, .05, .025)),
        (cloth, [(.1, -.3), (.36, -.26), (.6, -.14)], (.14, .1)), (cloak, [(.54, -.2), (.68, .02)], .05),
        ((255, 255, 255), [(.6, -.12), (.78, -.3), (.87, -.58), (.82, -.94), (.95, -.72), (.99, -.42), (.9, -.12), (.68, .02)], "soft")])
    ghost = recolored(figure, MIRAGE, 10)
    ghost[..., 3] *= .92
    return halo(ghost, (60, 220, 206), 3, .5)


def wydmy_gwiazda():
    """The star his spinning blade draws: seven scimitars, red at the hilt."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    heat, hilt = np.zeros((n, n)), np.zeros((n, n), bool)
    for k in range(7):
        s = (r - .12) / .86
        middle = k / 7 + .075 * np.clip(s, 0, 1) ** 1.6
        off = ((a - middle + .5) % 1 - .5) * TURN * r
        wide = .115 * np.clip(s * 5, 0, 1) * np.clip(1 - s, 0, 1) ** .55
        blade = (s > .16) & (s < 1) & (off > -wide * .55) & (off < wide)
        heat = np.where(blade, np.maximum(heat, np.where(off > wide * .35, 1 - .25 * s, .62 - .2 * s)), heat)
        hilt |= (s > .02) & (s < .16) & (np.abs(off) < .05)
    thin = np.where((np.abs(r - .6) < .014) | (np.abs(r - .52) < .008), .4, 0)
    out = over(paint(np.maximum(heat, thin), OASIS, 9), tone(hilt, RED))
    return over(out, tone(blur(np.where(out[..., 3] > .5, 1.0, 0), 1.4), (4, 60, 72), .7))


def wydmy_rozciecie():
    """The one cut that five swords make: the air itself is open along a line."""
    w, h = 128, 32
    u, v = plane(w, h)
    wide = .62 * np.clip(1 - np.abs(u - .12) / np.where(u > .12, .86, 1.1), 0, 1) ** .72
    away = np.abs(v - .1 * u) / np.maximum(wide, .001)
    heat = np.where((wide > .03) & (away < 1), 1.05 - .72 * away ** 1.4, 0)
    rng = random.Random(40)
    for k in range(16):  # splinters of light along it
        x, side = rng.uniform(-.8, .8), rng.choice((-1, 1))
        y, long, thin = .1 * x + side * rng.uniform(.4, .86), rng.uniform(.05, .16), rng.uniform(.05, .09)
        heat = np.maximum(heat, np.where((np.abs(u - x) < long) & (np.abs(v - y - (u - x) * .5) < thin * (1 - np.abs(u - x) / long)), .62, 0))
    return over(paint(heat, OASIS, 9), tone((away > 1.16) & (away < 1.42) & (np.abs(u - .1) < .66), RED, .95))


# ---------------------------------------------------------------- 41 the priestess: fans, whirls and an hourglass

def wydmy_powiew():
    """A gust from her fan: golden sand that curls."""
    deep, gold, pale = (196, 120, 36), (242, 184, 72), (255, 230, 148)
    return drawn(96, [
        (deep, [(-.98, .2), (-.5, .02), (0, .1), (.5, .0), (.84, -.18), (.8, -.36), (.6, -.34)], (.03, .13)),
        (gold, [(-.9, -.06), (-.4, -.18), (.1, -.06), (.56, -.16), (.68, -.3)], (.03, .1)),
        (deep, [(-.7, .36), (-.2, .24), (.3, .34), (.74, .24), (.94, .08), (.82, -.02)], (.03, .12)),
        (gold, [(-.96, .1), (-.3, .1), (.2, .2), (.7, .12), (.8, .06)], (.03, .1)),
        (pale, [(-.6, -.3), (-.1, -.34), (.3, -.24), (.46, -.36), (.36, -.44)], (.03, .08)),
        (pale, [(-.8, .02), (-.2, -.04), (.3, .04), (.6, -.04)], (.02, .05)),
        *[((gold, pale)[k % 2], (x, y, .028, .028)) for k, (x, y) in enumerate(((.95, -.3), (.9, -.42), (.98, -.08), (.62, .42), (.86, .36), (.2, -.46),
                                                                                (-.3, .44), (-.5, -.42), (.98, .24)))]], h=48)


def wydmy_wachlarz():
    """Her fan, open: ribs of gold, a turquoise hem."""
    parts, foot = [], (0, .6)
    at = lambda deg, away: (foot[0] + math.sin(math.radians(deg)) * away, foot[1] - math.cos(math.radians(deg)) * away)
    for k in range(11):
        a, b = -82 + k * 14.9, -82 + (k + 1) * 14.9
        parts += [((TEAL, (30, 168, 160))[k % 2], [at(a, .2), at(a, 1.2), at((a + b) / 2, 1.25), at(b, 1.2), at(b, .2)]),
                  ((GOLD, (255, 222, 130))[k % 2], [at(a, .16), at(a, 1.02), at(b, 1.02), at(b, .16)]),
                  ((198, 122, 34), [at(a, .1), at(a, 1.06)], .035)]
    parts += [((255, 244, 200), [at(-80 + 16 * k, .72) for k in range(11)], .05), ((190, 70, 90), (*foot, .12, .12)), ((255, 226, 124), (*foot, .05, .05))]
    return drawn(64, parts, h=48)


def wydmy_wir(phase=0.0):
    """A whirl of sand, wide at its top."""
    w, h = 48, 64
    u, v = plane(w, h)
    up = (1 - v) / 2
    sway = .1 * np.sin(TURN * (up * .9 - phase)) * up
    wide = .16 + .74 * up ** 1.15
    x = (u - sway) / wide
    bands = .5 + .5 * np.sin(TURN * (up * 4.2 + x * .32 + phase))
    torn = fbm((h, w), (8, 5), 41, phase)
    heat = np.where(np.abs(x) < 1, .22 + .46 * bands + .3 * torn - .2 * np.abs(x) ** 3, 0)
    heat = np.where((np.abs(x) > .86) & (np.abs(x) < 1.0 + .12 * torn), np.where(bands > .5, .3, 0), heat)
    return paint(heat * soft(1 - up, 0, .06), SAND, 7)


def wydmy_struga(phase=0.0):
    """Sand that pours; the picture may be repeated along the stream."""
    w, h = 16, 64
    u, _ = plane(w, h)
    grains = noise((h, w), (12, 9), 43, phase)
    edge = noise((h, w), (7, 1), 44, phase)[:, :1] * .3 + .66
    return paint(np.where(np.abs(u) < edge, .4 + .55 * grains - .22 * (np.abs(u) / edge) ** 3, 0), SAND, 7)


def hourglass():
    """An hourglass as tall as a house: gold plates, ribs of glass, and glowing sand in full view."""
    out = []
    for end in (-1, 1):
        slab = lambda near, far, half, patch, glow=False: disc(min(8 + end * near, 8 + end * far), max(8 + end * near, 8 + end * far), half, patch, glow)
        out += slab(19, 21.6, 14, 5) + slab(21.6, 23.8, 10.6, 8) + slab(17.8, 19, 12.4, 7) + slab(2.4, 3.8, 3.6, 7)
        for near, far, half, patch in ((12.6, 17.8, 7.8, 13), (9, 12.6, 6.4, 5), (5.6, 9, 4.2, 13), (2.6, 5.6, 2.2, 5), (0, 2.6, 1, 14)):
            out += slab(near, far, half, patch, patch > 12)
        for k in range(8):  # the glass
            c, d = math.cos(k / 8 * TURN), math.sin(k / 8 * TURN)
            for (h0, r0), (h1, r1) in (((17.8, 10.6), (11.6, 10.6)), ((11.6, 10.6), (6.6, 7.4)), ((6.6, 7.4), (2.8, 3.2))):
                p, q = (8 + c * r0, 8 + end * h0, 8 + d * r0), (8 + c * r1, 8 + end * h1, 8 + d * r1)
                if abs(c) >= abs(d):
                    m = (p[2] + q[2]) / 2
                    out.append(rod((p[0], p[1], m), (q[0], q[1], m), (1.5, 1.1), 9, "z", glow=True))
                else:
                    m = (p[0] + q[0]) / 2
                    out.append(rod((m, p[1], p[2]), (m, q[1], q[2]), (1.5, 1.1), 9, "x", glow=True))
    return out + [box((x, -11, z), (x + 1.8, 27, z + 1.8), 5) for x in (-3, 17.2) for z in (-1, 15.2)]


def heap():
    """The dune that is left of it."""
    out = []
    for k, (half, patch) in enumerate(((22, 2), (18.4, 7), (14.6, 2), (11, 7), (7.4, 5), (4, 6))):
        out += disc(3 * k, 3 * k + 3, half, patch)
    return out


# ---------------------------------------------------------------- 42 the hermit: his urn and what he sees

def urn():
    """His golden urn: a turquoise band, two handles, dark inside."""
    out = disc(0, 1.8, 3.8, 7) + disc(1.8, 4, 5.4, 5) + disc(4, 10.4, 7.2, 5) + disc(5.2, 8.6, 7.5, 8) + disc(4.6, 5.2, 7.6, 11) + disc(8.6, 9.2, 7.6, 11)
    out += disc(10.4, 12.2, 5.8, 5) + disc(12.2, 14.4, 3.8, 7) + disc(14.4, 16, 5.2, 6) + disc(15.6, 16.1, 3.9, 12)
    for side in (-1, 1):
        ear = [(8 + side * x, y, 8) for x, y in ((3.6, 13.2), (9, 12.6), (9.8, 9), (7, 7))]
        out += [rod(a, b, (1.8, 1.5), 7, "z") for a, b in zip(ear, ear[1:])]
    return out


def sherd():
    """A piece of it."""
    return [box((3, 4.6, 7.2), (12.4, 12, 8.8), 5), box((5, 2.8, 7.2), (10, 4.6, 8.8), 5), box((4.6, 12, 7.2), (8.2, 13.6, 8.8), 5),
            box((2.8, 7, 7), (12.6, 10, 9), 8), box((2.8, 6.2, 7.1), (12.6, 7, 8.9), 11), box((2.8, 10, 7.1), (12.6, 10.8, 8.9), 11)]


def palm():
    """A palm of the oasis: a bent trunk with rings, eight leaves that hang, coconuts."""
    bends = ((6, 0), (6.2, 5), (7, 10), (8.4, 14.6), (10, 19))
    out = [rod((*bends[k], 8), (*bends[k + 1], 8), (3.4 - .4 * k, 3.4 - .4 * k), 7 + k % 2, "z", texture="g") for k in range(4)]
    out += [box((x - 1.2, 16.8, z - 1.2), (x + 1.2, 19.2, z + 1.2), 9, texture="g") for x, z in ((8.2, 8), (11.6, 9), (10.4, 6))]
    for k in range(8):
        a, green = k / 8 * TURN, 10 + k % 2
        c, d = round(math.cos(a), 3), round(math.sin(a), 3)
        if k % 2:  # between the others, flat
            out.append(rod((10, 19.8, 8), (10 + c * 11, 19.8, 8 + d * 11), (.9, 3.2), green, "y", texture="g"))
            continue
        leaf = [(10 + c * away, high, 8 + d * away) for away, high in ((0, 19.6), (5.4, 22), (10.4, 19.6), (12.4, 14.4))]
        for j, wide in enumerate((3.6, 3.2, 1.8)):
            out.append(rod(leaf[j], leaf[j + 1], (wide, .9), green, "z" if abs(c) > abs(d) else "x", texture="g"))
    return out


def wydmy_sadzawka():
    """The pool of the oasis from above: reeds around bright water."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v * 1.08), (np.arctan2(v, u) / TURN) % 1
    rough = noise((8, n * 4), (1, 9), 42)[0][(a * n * 4).astype(int) % (n * 4)]
    shore = .54 + .16 * rough
    blades = np.abs((a * 29) % 1 - .5) * 2
    reeds = (r > shore - .05) & (r < shore + .07 + .2 * blades * (.5 + .5 * np.sin(TURN * (a * 5 + .1))))
    waves = np.sin(TURN * (r * 4.6 - .16 * np.sin(TURN * (a * 3 + .2))))
    water = paint(np.where(r < shore, .36 + .16 * r / shore + .34 * (waves > .8) + .2 * (np.hypot(u + .16, v + .2) < .1), 0), OASIS, 9)
    return over(tone(reeds & (blades > .52), (110, 184, 78)), over(tone(reeds, (44, 104, 52)), over(water, tone(r < shore + .05, (112, 66, 24)))))


def wydmy_wieloryb():
    """The whale of the mirage: it swims through sand as others do through water. It looks to the right."""
    deep, side, pale, belly, line = (14, 104, 122), (36, 164, 170), (112, 222, 208), (232, 250, 232), (150, 206, 196)
    return drawn(96, [
        (deep, [(-.7, -.14), (-.86, -.3), (-.97, -.56), (-.72, -.5), (-.62, -.4), (-.44, -.56), (-.38, -.44), (-.52, -.24), (-.58, -.1)], "soft"),
        (side, [(-.72, -.24), (-.4, -.12), (-.1, -.32), (.3, -.42), (.68, -.34), (.88, -.12), (.88, .12), (.66, .32), (.24, .42), (-.18, .34), (-.5, .12),
                (-.76, -.12)], "soft"),
        (belly, [(.89, .08), (.7, .3), (.26, .41), (-.16, .33), (-.42, .15), (-.1, .16), (.3, .2), (.6, .1)], "soft"),
        *[(line, [(.8 - .1 * k, .13 + .012 * k), (.62 - .15 * k, .24 + .01 * k), (.42 - .17 * k, .3 - .02 * k)], .024) for k in range(5)],
        (pale, [(-.3, -.16), (.1, -.33), (.4, -.36), (.1, -.26)], "soft"),
        *[(pale, (x, y, .035, .025)) for x, y in ((-.22, -.02), (-.06, -.12), (-.36, -.04), (.04, -.02))],
        (deep, [(.86, .05), (.6, .1), (.44, .02)], .035),
        ((250, 255, 250), (.5, -.1, .075, .08)), (NIGHT, (.52, -.1, .045, .06)), ((255, 255, 255), (.535, -.125, .018, .02)),
        ((240, 150, 150), (.4, .05, .06, .03)),
        (deep, [(.2, .16), (.12, .5), (-.12, .64), (-.1, .42), (.0, .16)], "soft"), (side, [(.14, .2), (.08, .42), (-.03, .5), (.04, .2)], "soft"),
        (pale, [(.28, -.42), (.24, -.56), (.12, -.6)], (.05, .03)), (pale, [(.3, -.42), (.36, -.58), (.47, -.58)], (.05, .03)),
        *[(belly, (x, y, .025, .025)) for x, y in ((.06, -.54), (.53, -.5), (.29, -.62))],
        *[(DUNES, (x, y, .03, .03)) for x, y in ((-.3, .4), (-.44, .3), (-.2, .52), (.36, .54), (.5, .46), (-.62, .12), (.2, .6))]], h=64)


def wydmy_szyba():
    """The mirage breaks like a window pane: splinters with a piece of the oasis in each, apart where it was struck."""
    n = 96
    u, v = grid(n)
    rng = np.random.default_rng(42)
    places = [(math.cos(TURN * (k + .5 * rng.random()) / count) * r, math.sin(TURN * (k + .5 * rng.random()) / count) * r) for count, r in ((5, .2), (8, .52), (11, .86))
              for k in range(count)]
    far = np.stack([np.hypot(u - x, v - y) for x, y in places])
    two, mine = np.sort(far, axis=0)[:2], far.argmin(axis=0)
    r, inner = np.hypot(u, v), two[1] - two[0]
    reach = .82 + .16 * rng.random(len(places))[mine]
    glass = (inner > .045 - .015 * r) & (r < reach) & (r > .05)
    looks = np.array(((160, 240, 230), (74, 200, 196), (222, 252, 244), (108, 222, 212), (246, 222, 150), (52, 168, 176)))
    colour = looks[rng.integers(0, len(looks), len(places))][mine] / 255
    glint = np.sin(TURN * (u * .8 + v * 1.2) + mine) > .8
    out = np.zeros((n, n, 4))
    out[..., :3] = np.where(glint[..., None], 1, colour)
    out[..., 3] = np.where(glass, np.where(glint, .85, .66), 0)
    # Light runs along the broken edges.
    edge = glass & ~(np.roll(glass, 1, 0) & np.roll(glass, -1, 0) & np.roll(glass, 1, 1) & np.roll(glass, -1, 1))
    return over(tone(edge, (244, 255, 252)), out)


def _line(u, v, points, first, last):
    """Where a broken line runs, from thick to thin."""
    out, parts = np.zeros(u.shape), len(points) - 1
    for k, ((x0, y0), (x1, y1)) in enumerate(zip(points, points[1:])):
        long = max((x1 - x0) ** 2 + (y1 - y0) ** 2, 1e-6)
        t = np.clip(((u - x0) * (x1 - x0) + (v - y0) * (y1 - y0)) / long, 0, 1)
        wide = first + (last - first) * (k + t) / parts
        out = np.maximum(out, np.hypot(u - x0 - (x1 - x0) * t, v - y0 - (y1 - y0) * t) < wide)
    return out


# ---------------------------------------------------------------- 43 the huntress: her bolt and her beetles

def dart():
    """A bolt with a golden head."""
    return [box((7.2, 7.2, 1), (8.8, 8.8, 15), 11), box((6, 6, -2), (10, 10, 1.6), 5), box((6.8, 6.8, -4.6), (9.2, 9.2, -2), 6),
            box((7.4, 7.4, -7), (8.6, 8.6, -4.6), 14, glow=True),
            box((7.7, 4.6, 10.6), (8.3, 11.4, 16), 8), box((4.6, 7.7, 10.6), (11.4, 8.3, 16), 8), box((6.8, 6.8, 6), (9.2, 9.2, 8), 10)]


def beetle(flying=False):
    """A scarab of gold with a turquoise back. In flight its covers are lifted and glassy wings show."""
    out = [box((4.4, 4.6, 6), (11.6, 8.6, 15), 7), box((4.8, 5, 1.4), (11.2, 9.4, 6), 5), box((5.8, 5, -1.4), (10.2, 8, 1.4), 7), box((5.4, 9.2, 2), (10.6, 10, 5.4), 8),
           box((6.2, 5.2, -3), (7.4, 6.6, -1.2), 6), box((8.6, 5.2, -3), (9.8, 6.6, -1.2), 6)]
    for side in (-1, 1):
        x = lambda d: 8 + side * d
        out.append(box((min(x(1.3), x(2.6)), 7, -1.8), (max(x(1.3), x(2.6)), 8.7, -.2), 12))
        for z0, z1 in ((3, 1), (7.6, 7.6), (12, 14)):
            out += [rod((x(3.2), 5.4, z0), (x(6.4), 7, z0), (1, 1), 12, "z"), rod((x(6.4), 7.2, z1 / 2 + z0 / 2), (x(8), 3, z1 / 2 + z0 / 2), (.9, .9), 12, "z")]
        if flying:
            out += [rod((x(2), 10, 6.6), (x(9), 10, 13), (1.4, 4.6), 5, "y"), rod((x(2.6), 10.8, 6.6), (x(8), 10.8, 11.6), (.6, 1.4), 8, "y"),
                    rod((x(2), 9, 8), (x(12.6), 9, 12.4), (.4, 5.4), 9, "y", glow=True)]
        else:
            out += [box((min(x(.25), x(4.2)), 8.4, 6), (max(x(.25), x(4.2)), 10.6, 15.4), 5), box((min(x(1.4), x(2.6)), 10.5, 7), (max(x(1.4), x(2.6)), 11, 14), 6)]
    return out if flying else out + [box((7.75, 8.4, 6), (8.25, 10.8, 15.4), 10)]


def great_beetle():
    """The scarab they all become: horned, with a jewel on its back and covers ribbed with turquoise."""
    out = disc(4, 7.6, 11, 7) + disc(7.6, 9.6, 11.8, 5) + [box((-1.6, 5, -3.4), (17.6, 11.6, 2.6), 5), box((.6, 11.4, -2.8), (15.4, 12.8, 2), 7),
                                                           box((2.6, 4.4, -8.4), (13.4, 10.2, -3.2), 7),
                                                           box((4.4, 9.8, -8), (11.6, 11.4, -3.6), 5), box((7.1, 9, -11), (8.9, 11, -7.6), 6)]
    out += [rod((8, 10, -10.4), (8, 15.4, -12.4), (1.8, 1.8), 6, "x"), rod((8, 15, -12.4), (8, 17.4, -10.4), (1.4, 1.4), 14, "x", glow=True)]
    out += [box((5, 12.6, -2.2), (11, 13.8, 1.4), 11), box((6.2, 12.8, -1.6), (9.8, 15, .8), 8), box((6.8, 13, -1), (8, 15.3, 0), 9)]
    for side in (-1, 1):
        x = lambda d: 8 + side * d
        wide = lambda a, b: (min(x(a), x(b)), max(x(a), x(b)))
        def part(a, b, y0, y1, z0, z1, patch, glow=False):
            lo, hi = wide(a, b)
            return box((lo, y0, z0), (hi, y1, z1), patch, glow=glow)
        # the covers, higher towards the middle
        out += [part(.4, 11, 9, 12, 2.6, 19, 5), part(.4, 8.8, 12, 14, 3.4, 20.6, 5), part(.4, 5.4, 14, 15.4, 5, 19, 6)]
        out += [part(.3, 11.2, 9.4, 12.2, z, z + 1.2, 8) for z in (6.4, 11.4, 16.4)] + [part(.3, 9, 12.2, 14.2, z, z + 1.2, 8) for z in (6.4, 11.4, 16.4)]
        out += [part(2.4, 4.6, 7, 9.6, -9, -6.6, 13, True), part(3.2, 5.2, 4.8, 7, -11, -8, 6), part(1.2, 3.4, 4.8, 6.6, -12.6, -10.6, 6)]
        for z0, z1, long in ((-1, -5, 1), (7, 7, 1.1), (15, 20, 1.05)):
            z = (z0 + z1) / 2
            out += [rod((x(9), 6.6, z0), (x(15.6 * long), 10.4, z0), (2.2, 2.2), 12, "z"), rod((x(15.4 * long), 10.6, z), (x(18.6 * long), 0, z), (2, 2), 12, "z"),
                    rod((x(18.4 * long), .4, z), (x(21.4 * long), -.4, z), (1.6, 1.2), 6, "z")]
        # the wings that still show under them
        out += [rod((x(4), 12.4, 14), (x(17), 12.4, 22), (.5, 7), 9, "y", glow=True), rod((x(4), 12.8, 13.4), (x(17), 12.8, 20.4), (.6, 1), 8, "y")]
    return out


def wydmy_oczko():
    """The spark in the eye of one who winks."""
    points = [(math.sin(k / 10 * TURN) * (.92, .42)[k % 2], .04 - math.cos(k / 10 * TURN) * (.92, .42)[k % 2]) for k in range(10)]
    small = [(x * .52, .06 + (y - .04) * .52) for x, y in points]
    return drawn(32, [((255, 196, 52), points), ((255, 246, 200), small)], glow=((255, 246, 200),))


# ---------------------------------------------------------------- 44 the jackal: his eye, his scales, his bandages and his gate

def wydmy_oko():
    """The eye of the jackal: a slit in a green iris, a rim of gold, wrappings above it."""
    return drawn(96, [
        (NIGHT, [(-.98, .16), (-.74, -.1), (-.4, -.3), (0, -.38), (.42, -.32), (.8, -.14), (.98, -.02), (.7, .2), (.36, .34), (0, .38), (-.4, .32), (-.72, .2)], "soft"),
        (GOLD, [(-.86, .13), (-.62, -.1), (-.34, -.24), (0, -.31), (.38, -.26), (.72, -.1), (.86, -.01), (.62, .16), (.32, .28), (0, .31), (-.36, .26),
                (-.64, .17)], "soft"),
        (NIGHT, [(-.72, .09), (-.5, -.08), (-.28, -.18), (0, -.23), (.32, -.19), (.6, -.07), (.7, .0), (.5, .13), (.26, .21), (0, .24), (-.3, .2), (-.54, .12)], "soft"),
        ((232, 250, 226), [(-.6, .06), (-.42, -.07), (-.24, -.14), (0, -.18), (.28, -.14), (.5, -.05), (.58, .0), (.42, .1), (.22, .16), (0, .19), (-.26, .15),
                           (-.46, .1)], "soft"),
        ((22, 120, 84), (0, .0, .21, .21)), ((78, 214, 130), (0, .0, .17, .17)), ((190, 255, 186), (0, .06, .1, .09)), (NIGHT, (0, .0, .045, .19)),
        ((255, 255, 255), (-.07, -.09, .035, .035)),
        ((236, 222, 188), [(-.86, -.2), (-.44, -.42), (0, -.46), (.46, -.42), (.9, -.24)], (.07, .1)), ((190, 164, 116), [(-.6, -.36), (-.5, -.3)], .03),
        ((190, 164, 116), [(-.1, -.49), (-.04, -.41)], .03),
        ((190, 164, 116), [(.42, -.46), (.46, -.36)], .03)], h=48, glow=((78, 214, 130), (190, 255, 186), (255, 255, 255)))


def balance():
    """The beam of the golden scales, a jackal's ears above its jewel."""
    out = [box((-11, 7.2, 7.1), (27, 8.8, 8.9), 5), box((-12.4, 6.6, 6.6), (-9.8, 9.4, 9.4), 7), box((25.8, 6.6, 6.6), (28.4, 9.4, 9.4), 7),
           box((-4, 8.7, 7.4), (20, 9.7, 8.6), 6),
           box((4.4, 4.6, 6.5), (11.6, 11.8, 9.5), 5), box((5.6, 5.8, 6), (10.4, 10.6, 10), 8), box((6.6, 6.8, 5.8), (8.4, 8.6, 10.2), 9),
           box((7.2, 11.6, 7.2), (8.8, 23, 8.8), 7), box((6.2, 22.4, 6.2), (9.8, 25, 9.8), 6)]
    for x in (4.2, 9.4):
        out += [box((x, 11.6, 7), (x + 2.4, 14.4, 9), 12), box((x + .6, 14.4, 7.2), (x + 1.8, 16.6, 8.8), 12), box((x + .7, 12, 6.8), (x + 1.7, 14.2, 9.2), 5)]
    return out


def pan():
    """A pan of these scales on its chains. It hangs from the middle of the model."""
    out = disc(-9.4, -8, 6.6, 7) + disc(-8, -6.8, 8.4, 5) + disc(-6.8, -6, 9, 6) + disc(-6.4, -5.9, 7.2, 12)
    for end in (-1, 1):
        out += [rod((8, 8, 8), (8 + end * 8, -6.4, 8), (.9, .9), 7, "z"), rod((8, 8, 8), (8, -6.4, 8 + end * 8), (.9, .9), 7, "x")]
    return out + [box((6.8, 6.8, 6.8), (9.2, 9.6, 9.2), 6)]


def wrapping():
    """A bandage that reaches out of the ground, sways and curls over; a darker thread at every fold."""
    way = [(-8, 8.4), (-2.6, 10), (3, 10.2), (8.4, 8.8), (13, 6.6), (17, 3.2), (19.2, -1), (19, -5.4), (16.4, -8.8), (12.6, -10)]
    out = []
    for k, (a, b) in enumerate(zip(way, way[1:])):
        wide = 5 - .28 * k
        out.append(rod((8, *a), (8, *b), (wide, 1.2), 11, "x"))
        out.append(box((8 - wide / 2 - .15, b[0] - .5, b[1] - .8), (8 + wide / 2 + .15, b[0] + .5, b[1] + .8), 2))
    return out + [box((6.8, 9.6, -10.5), (7.7, 12.8, -9.7), 11), box((8.5, 10.6, -10.4), (9.3, 12.8, -9.6), 0)]


def gate():
    """The frame of the gate: two towers, a lintel with his jewel and ears. The way through is 18 wide and 28 high."""
    out = []
    for side in (-1, 1):
        def course_at(a, b, y0, y1, deep, row, scale=.14):
            lo, hi = min(8 + side * a, 8 + side * b), max(8 + side * a, 8 + side * b)
            return course((lo, y0, 8 - deep), (hi, y1, 8 + deep), row, scale)
        out += [course_at(9, 18, -8, 2, 5, 2), course_at(9, 17, 2, 13, 4.4, 1), course_at(9, 16.2, 13, 20, 4, 3), course_at(8.6, 18.4, -8, -5.4, 5.6, 4),
                course_at(8.8, 17.4, 1.4, 3, 4.8, 5),
                course_at(8.8, 16.8, 12.4, 13.8, 4.4, 0)]
        out += [box((8 + side * 5.4 - 1.6, 26.4, 6), (8 + side * 5.4 + 1.6, 29.6, 10), 12), box((8 + side * 5.8 - 1, 29.6, 6.6), (8 + side * 5.8 + 1, 32, 9.4), 12)]
    out += [course((-9.6, 20, 3.6), (25.6, 24, 12.4), 1, .14), course((-10.6, 24, 2.8), (26.6, 26.4, 13.2), 5, .14),
            course((-9.6, 19.4, 3.3), (25.6, 20.6, 12.7), 0, .14)]
    return out + [box((4.6, 19.8, 2.6), (11.4, 27.4, 13.4), 5), box((5.8, 21, 2.2), (10.2, 26, 13.8), 8), box((6.6, 23, 2), (8.4, 24.8, 14), 9)]


def leaf():
    """The right leaf of the gate, hinged in the middle of the model; half of a great seal is on it."""
    out = [box((-1, -8, 6.8), (8, 20, 9.2), 4), box((-.4, -7.4, 6.4), (7, 19.4, 9.6), 3)]
    out += [box((-1, y, 6.1), (8, y + 1.2, 9.9), 7) for y in (-6.6, 17.6)] + [box((5.6, y, 5.9), (7, y + 1.4, 10.1), 6) for y in (-3.4, 14.6)]
    for reach, patch, out_by in ((6.6, 5, 0), (5.2, 11, .3), (3.6, 10, .6), (2.4, 8, .9)):
        for k in range(-3, 3):  # half a circle in steps
            low, high = k * reach / 3, (k + 1) * reach / 3
            wide = math.sqrt(max(reach ** 2 - min(abs(low), abs(high)) ** 2, 0)) * (.98 if min(abs(low), abs(high)) else 1)
            half = math.sqrt(max(reach ** 2 - (abs(low + high) / 2) ** 2, 0))
            out.append(box((-1, 6 + low, 5.9 - out_by), (-1 + (wide + half) / 2, 6 + high, 10.1 + out_by), patch))
    return out


def wydmy_sad():
    """What waits behind the gate: a cold light, and before it the shadow of the judge with burning eyes."""
    w, h = 64, 96
    u, v = plane(w, h)
    y = v * 1.5
    a = np.arctan2(u, -(y - 1.0)) / TURN
    lanes = noise((8, 256), (1, 21), 44)[0][np.clip(((a + .5) * 256).astype(int), 0, 255)]
    away = np.hypot(u * 1.1, (y + .2) * .72)
    out = paint(np.clip(1.06 - .5 * away + .34 * (lanes - .5), .42, 1), OASIS, 9)
    dark, rim, eyes, gold = (8, 34, 44), (18, 98, 102), (250, 190, 70), (214, 150, 44)
    shade = drawn(64, [
        (dark, [(-1, 1.5), (-1, .42), (-.8, .2), (-.44, .1), (0, .1), (0, 1.5)]), (dark, [(-.34, -.4), (-.42, -.92), (-.34, -1.46), (-.19, -1.1), (-.08, -.8),
                                                                                          (0, -.78), (0, .1), (-.22, 0)]),
        (dark, [(-.35, -.6), (-.52, -.16), (-.57, .38), (-.26, .48), (0, -.1)]), *[(rim, [(-.41 - .03 * k, -.24 + .14 * k), (-.31 + .01 * k, -.2 + .14 * k)],
                                                                                    .04) for k in range(5)],
        (rim, [(-.98, .46), (-.8, .24), (-.58, .16)], .05), (rim, [(-.35, -1.3), (-.4, -.92), (-.34, -.62)], .045), (rim, [(-.14, -.3), (-.09, -.1), (-.075, .04)], .035),
        ((3, 14, 20), (0, .06, .09, .06)), (eyes, [(-.29, -.55), (-.11, -.43), (-.1, -.35), (-.24, -.4)]),
        (gold, [(-.26, .4), (0, .78)], .065), (gold, [(-.42, .5), (0, 1.06)], .055), (TEAL, (0, .8, .1, .11))],
        h=96, mirror=True, glow=(eyes, dark, (3, 14, 20)), line=.1)
    return over(shade, out)


def wydmy_wyrok():
    """The light that falls out of the gate, across the ground; its near edge is the top of the picture."""
    w, h = 48, 64
    u, v = plane(w, h)
    far = (1 - v) / 2
    x = u / (.46 + .52 * (1 - far))
    lanes = noise((8, 256), (1, 15), 45)[0][np.clip(((x + 1) * 128).astype(int), 0, 255)]
    heat = np.where(np.abs(x) < 1, .34 + .6 * lanes * (.5 + .5 * far) + .16 * (np.abs(x) < .5) * far, 0) * soft(1 - far, -.02, .1) ** .5
    heat = heat * soft(far, 0, .34)
    return np.where((np.abs(x) > .9)[..., None], paint(heat * .9, SUN, 7), paint(heat, OASIS, 9))


PICTURES = {
    "wydmy_kamien": (lambda: swatches(STONE, glow=(13, 14)), 1, 0),
    "wydmy_pyl": (wydmy_pyl, 1, 0),
    "wydmy_piach": (wydmy_piach, 1, 0),
    "wydmy_krag": (wydmy_krag, 1, 0),
    "wydmy_blask": (wydmy_blask, 1, 0),
    "wydmy_nora": (wydmy_nora, 1, 0),
    "wydmy_uszy": (wydmy_uszy, 1, 0),
    "wydmy_fenek": (wydmy_fenek, 1, 0),
    "wydmy_echo": (wydmy_echo, 1, 0),
    "wydmy_slonko": (wydmy_slonko, 4, 1),
    "wydmy_slonce": (wydmy_slonce, 1, 0),
    "wydmy_zar": (wydmy_zar, 1, 0),
    "wydmy_kobra_glowa": (wydmy_kobra_glowa, 1, 0),
    "wydmy_kly": (wydmy_kly, 1, 0),
    "wydmy_oczy": (wydmy_oczy, 1, 0),
    "wydmy_hipnoza": (wydmy_hipnoza, 4, 1),
    "wydmy_zielen": (lambda: swatches(GREEN, seed=5), 1, 0),
    "wydmy_serce": (wydmy_serce, 1, 0),
    "wydmy_kwiat": (wydmy_kwiat, 1, 0),
    "wydmy_pioro": (wydmy_pioro, 1, 0),
    "wydmy_celownik": (wydmy_celownik, 1, 0),
    "wydmy_stozek": (wydmy_stozek, 1, 0),
    "wydmy_sokol": (wydmy_sokol, 1, 0),
    "wydmy_lapy": (wydmy_lapy, 1, 0),
    "wydmy_cien_lap": (wydmy_cien_lap, 1, 0),
    "wydmy_fala": (wydmy_fala, 1, 0),
    "wydmy_lej": (wydmy_lej, 1, 0),
    "wydmy_mur": (wydmy_mur, 1, 0),
    "wydmy_jad": (wydmy_jad, 3, 3),
    "wydmy_zyly": (wydmy_zyly, 1, 0),
    "wydmy_cien": (wydmy_cien, 1, 0),
    "wydmy_sep_cien": (wydmy_sep_cien, 1, 0),
    "wydmy_sep_nurek": (wydmy_sep_nurek, 1, 0),
    "wydmy_lotka": (wydmy_lotka, 1, 0),
    "wydmy_rdzen": (wydmy_rdzen, 1, 0),
    "wydmy_wiazka": (wydmy_wiazka, 4, 1),
    "wydmy_obrecz": (wydmy_obrecz, 1, 0),
    "wydmy_tarcza_sl": (wydmy_tarcza_sl, 1, 0),
    "wydmy_wskaznik": (wydmy_wskaznik, 1, 0),
    "wydmy_slup": (wydmy_slup, 3, 2),
    "wydmy_ciecie": (wydmy_ciecie, 1, 0),
    "wydmy_szermierz": (wydmy_szermierz, 1, 0),
    "wydmy_gwiazda": (wydmy_gwiazda, 1, 0),
    "wydmy_powiew": (wydmy_powiew, 1, 0),
    "wydmy_wachlarz": (wydmy_wachlarz, 1, 0),
    "wydmy_wir": (wydmy_wir, 3, 2),
    "wydmy_struga": (wydmy_struga, 3, 2),
    "wydmy_rozciecie": (wydmy_rozciecie, 1, 0),
    "wydmy_sadzawka": (wydmy_sadzawka, 1, 0),
    "wydmy_wieloryb": (wydmy_wieloryb, 1, 0),
    "wydmy_szyba": (wydmy_szyba, 1, 0),
    "wydmy_oczko": (wydmy_oczko, 1, 0),
    "wydmy_oko": (wydmy_oko, 1, 0),
    "wydmy_sad": (wydmy_sad, 1, 0),
    "wydmy_wyrok": (wydmy_wyrok, 1, 0),
}


def models():
    solid, green, wall = {"s": "wydmy_kamien"}, {"g": "wydmy_zielen"}, {"m": "wydmy_mur"}
    # On the ground, the top of the picture ahead.
    made = {name: ({"t": name}, flat("t")) for name in (
        "wydmy_krag", "wydmy_nora", "wydmy_echo", "wydmy_zar", "wydmy_hipnoza", "wydmy_celownik", "wydmy_cien_lap", "wydmy_lej", "wydmy_jad", "wydmy_zyly",
        "wydmy_cien", "wydmy_tarcza_sl", "wydmy_wskaznik", "wydmy_gwiazda", "wydmy_sadzawka", "wydmy_wyrok")}
    # Pictures that turn to the viewer (face: true), and those that stand on the ground (face: upright).
    for name in ("wydmy_pyl", "wydmy_slonko", "wydmy_slonce", "wydmy_serce", "wydmy_kwiat", "wydmy_pioro", "wydmy_sokol", "wydmy_lapy", "wydmy_lotka", "wydmy_rdzen",
                 "wydmy_obrecz", "wydmy_szyba", "wydmy_oczko"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    for name in ("wydmy_piach", "wydmy_blask", "wydmy_uszy", "wydmy_fenek", "wydmy_sep_cien", "wydmy_szermierz"):
        made[name] = ({"t": name}, shining("t", 8), UPRIGHT)
    made["wydmy_echo_p"] = ({"t": "wydmy_echo"}, shining("t"), UPRIGHT)
    made["wydmy_szermierz_l"] = ({"t": "wydmy_szermierz"}, standing("t", 0, 16, 8, 24, (16, 0, 0, 16), (0, 16, 16, 0)), UPRIGHT)
    # The same one looking to the left.
    made["wydmy_fenek_l"] = ({"t": "wydmy_fenek"}, standing("t", 0, 16, 8, 24, (16, 0, 0, 16), (0, 16, 16, 0)), UPRIGHT)
    made["wydmy_hipnoza_p"] = ({"t": "wydmy_hipnoza"}, shining("t"), UPRIGHT)
    made["wydmy_kly"] = ({"t": "wydmy_kly"}, strip("t", 1, .75), UPRIGHT)
    made["wydmy_kly_d"] = ({"t": "wydmy_kly"}, hanging("t", 1, .75), UPRIGHT)
    made["wydmy_lapy_d"] = ({"t": "wydmy_lapy"}, hanging("t"), UPRIGHT)
    made["wydmy_oczy"] = ({"t": "wydmy_oczy"}, strip("t", 1, .5), UPRIGHT)
    made["wydmy_fala"] = ({"t": "wydmy_fala"}, standing("t", 0, 16, 8, 16, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["wydmy_stozek"] = ({"t": "wydmy_stozek"}, crossed("t", 1))
    made["wydmy_sep_nurek"] = ({"t": "wydmy_sep_nurek"}, strip("t", 1, 1.5), UPRIGHT)
    made["wydmy_slup"] = ({"t": "wydmy_slup"}, standing("t", 2, 14, 8, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["wydmy_wiazka"] = ({"t": "wydmy_wiazka"}, crossed("t", .5))
    made["wydmy_rozciecie"] = ({"t": "wydmy_rozciecie"}, strip("t", 1, .25), UPRIGHT)
    made["wydmy_wieloryb"] = ({"t": "wydmy_wieloryb"}, strip("t", 1, .667), UPRIGHT)
    made["wydmy_oko"] = ({"t": "wydmy_oko"}, strip("t", 1, .5), UPRIGHT)
    # In the middle of the gate, in the same measure as it.
    made["wydmy_sad"] = ({"t": "wydmy_sad"}, standing("t", -1, 17, -8, 20, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["wydmy_ciecie"] = ({"t": "wydmy_ciecie"}, swath("t"))
    made["wydmy_wachlarz"] = ({"t": "wydmy_wachlarz"}, strip("t", 1, .75), UPRIGHT)
    made["wydmy_wir"] = ({"t": "wydmy_wir"}, standing("t", 2, 14, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["wydmy_struga"] = ({"t": "wydmy_struga"}, crossed("t", .25))
    made["wydmy_struga_p"] = ({"t": "wydmy_struga"}, standing("t", 6, 10, 0, 16, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # What flies or runs, seen from the side.
    made["wydmy_powiew"] = ({"t": "wydmy_powiew"}, *alongside("t", 1, .5))
    made["wydmy_kobra_glowa"] = ({"t": "wydmy_kobra_glowa"}, *alongside("t"))
    # Solid things.
    made["wydmy_zwoj"] = (solid, coil(11, -4, (4, 4.4), (8, 8, 10, 8, 5, 8, 10), 2.6, 6, 14))
    made["wydmy_wielka_kobra"] = (solid, serpent())
    made["wydmy_klepsydra"] = (solid, hourglass())
    made["wydmy_kopiec"] = (solid, heap())
    made["wydmy_urna"] = (solid, urn())
    made["wydmy_skorupa"] = (solid, sherd())
    made["wydmy_palma"] = (green, palm())
    made["wydmy_belt"] = (solid, dart())
    made["wydmy_skarabeusz"] = (solid, beetle())
    made["wydmy_skarabeusz_lot"] = (solid, beetle(flying=True))
    made["wydmy_skarabeusz_w"] = (solid, great_beetle())
    made["wydmy_waga"] = (solid, balance())
    made["wydmy_szala"] = (solid, pan())
    made["wydmy_bandaz"] = (solid, wrapping())
    made["wydmy_zawoj"] = (solid, coil(8.6, -5, (3.2, 1.2), (11, 0, 11, 1), 3, 7, 12))
    made["wydmy_wrota"] = (solid | wall, gate())
    made["wydmy_skrzydlo_p"] = (solid, leaf())
    made["wydmy_skrzydlo_l"] = (solid, mirrored(leaf()))
    made["wydmy_szklo"] = (solid, glass())
    made["wydmy_cegla"] = (wall, [course((3, 5.2, 5.2), (13, 10.8, 10.8), 1, .4)])
    made["wydmy_cegla2"] = (wall, [course((3, 5.2, 5.2), (13, 10.8, 10.8), 2, .4)])
    made["wydmy_piramida"] = (solid | wall, pyramid())
    made["wydmy_zadlo"] = (solid, sting())
    made["wydmy_szczypiec_p"] = (solid, claw())
    made["wydmy_szczypiec_l"] = (solid, mirrored(claw()))
    made["wydmy_ogon"] = (solid, tail())
    made["wydmy_sprezyna"] = (solid, coil(6, -7, (2, 2), (5, 6, 5, 7), 4, 7, 12))
    made["wydmy_igla"] = (green, needle())
    made["wydmy_igly"] = (green, needles_out())
    made["wydmy_igly_deszcz"] = (green, needles_down(33))
    made["wydmy_igly_deszcz2"] = (green, needles_down(34))
    made["wydmy_kaktusik"] = (green, cactus_ball())
    made["wydmy_kaktus"] = (green, cactus())
    made["wydmy_kaktus_p"] = (green, cactus_arm())
    made["wydmy_kaktus_l"] = (green, mirrored(cactus_arm()))
    return made
