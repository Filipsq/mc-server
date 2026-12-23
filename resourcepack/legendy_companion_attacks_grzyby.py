"""Shapes of the attacks of the mushroom caves (companions 75 to 89); see `legendy_companion_attacks.py`.

Everything here is round, soft and a little silly: caps, puffs and spores instead of sparks. Mushrooms with a body are
boxes, two palettes (`grzyby_kapelusze`, `grzyby_rzeczy`) are enough for all of them.
"""

import math
import random

import numpy as np

from legendy_attack_kit import (TURN, UPRIGHT, alongside, bands, blur, box, crossed, drawn, facing, fbm, flat, grid, halo, mirrored, noise,
                                over, paint, pen, plane, puff, recolored, ribbon, shining, soft, standing, strip, swatches, tilted, tone)

WHITE = ((0, 120, 120, 120, 0), (.12, 132, 132, 132, .5), (.32, 176, 176, 176, .88), (.55, 218, 218, 218, 1), (.8, 246, 246, 246, 1), (1, 255, 255, 255, 1))

RED, WINE, CREAM, SHADE = (214, 46, 54), (146, 26, 48), (253, 243, 220), (222, 200, 164)
VIOLET, PLUM, PINK, NIGHT = (134, 70, 178), (66, 34, 96), (255, 142, 190), (32, 24, 40)
TEAL, GLOW, BROWN, BARK = (22, 120, 130), (104, 246, 224), (156, 96, 52), (98, 58, 36)
GOLD, OCHRE, GREEN, MOSS = (252, 204, 78), (190, 130, 38), (134, 184, 62), (74, 112, 50)

# Patches of the boxes; the numbers are the ones `box` takes.
CAPS = (RED, WINE, (242, 88, 78), CREAM, SHADE, (238, 190, 172), BROWN, BARK, (198, 138, 82), (236, 204, 110), VIOLET, PLUM, GLOW, TEAL, PINK, NIGHT)
THINGS = ((112, 158, 66), MOSS, (222, 238, 198), (162, 190, 142), GOLD, OCHRE, (255, 242, 168), (50, 46, 64), (88, 86, 112), (146, 98, 58),
          (100, 64, 40), (188, 138, 86), (255, 228, 124), (122, 204, 255), (248, 152, 52), (252, 252, 252))


# ---------------------------------------------------------------- mushrooms made of boxes

def disc(y0, y1, r, patch, x=8, z=8, **how):
    """A round slab: three boxes that cross, each a hair thinner than the last, so that their tops do not flicker."""
    return [box((x - r * a, y0 + .06 * k, z - r * b), (x + r * a, y1 - .06 * k, z + r * b), patch, **how)
            for k, (a, b) in enumerate(((1, .44), (.44, 1), (.78, .78)))]


def spots(y, r, size, patch=3, x=8, z=8, shift=0.0, **how):
    """White spots on the four sides of a round slab of radius `r`."""
    s, out = size / 2, []
    for side, (dx, dz) in enumerate(((0, 1), (1, 0), (0, -1), (-1, 0))):
        along = shift * (1 if side % 2 else -1)
        cx, cz = x + dx * r + dz * along, z + dz * r + dx * along
        a, b = (s, .45) if dz else (.45, s)
        out.append(box((cx - a, y - s * .8, cz - b), (cx + a, y + s * .8, cz + b), patch, **how))
    return out


def dome(y, r, tall, patch, light=None, dots=2.6, x=8, z=8, gills=None):
    """A cap with white spots, its rim at height `y`: four round slabs that get smaller."""
    out = []
    for k, (wide, low, high) in enumerate(((1, 0, .34), (.93, .3, .62), (.72, .58, .85), (.42, .82, 1))):
        out += disc(y + low * tall, y + high * tall, r * wide, light if light is not None and k > 1 else patch, x, z)
    if gills is not None:
        out += disc(y - .06 * tall, y + .05 * tall, r * .86, gills, x, z)
    if dots:
        out += spots(y + .4 * tall, r * .93, dots, x=x, z=z, shift=r * .2)
        out += spots(y + .7 * tall, r * .72, dots * .7, x=x, z=z, shift=-r * .22)
        s = dots * .6
        out += [box((x - s, y + tall - .2, z - s * .8), (x + s * .7, y + tall + .35, z + s), 3)]
    return out


# ---------------------------------------------------------------- shared by the group: puffs, spores and their ring

def grzyby_chmurka():
    """A puff of spores: a soft cloud with grains in it."""
    n = 64
    u, v = grid(n)
    cloud = puff(n, 12, WHITE, 10)
    rng = random.Random(3)
    grains = np.zeros((n, n))
    for _ in range(26):
        a, away = rng.uniform(0, TURN), rng.uniform(.1, .92)
        size = rng.uniform(.03, .065)
        grains = np.maximum(grains, np.where(np.hypot(u - math.cos(a) * away, v - math.sin(a) * away * .9) < size, rng.uniform(.8, 1), 0))
    return over(paint(grains, WHITE), cloud)


def grzyby_rozprysk():
    """Spores that burst apart: round drops, the smaller the further, on short tails."""
    n = 64
    u, v = grid(n)
    rng = random.Random(17)
    heat = np.clip(1.15 - np.hypot(u, v) / .3, 0, 1)
    for k in range(15):
        a = TURN * (k + rng.uniform(-.3, .3)) / 15
        far = rng.uniform(.62, .9) if k % 2 else rng.uniform(.38, .6)
        size = .12 - .06 * far + rng.uniform(0, .03)
        x, y = math.cos(a) * far, math.sin(a) * far
        heat = np.maximum(heat, np.where(np.hypot(u - x, v - y) < size, 1 - .35 * np.hypot(u - x + .03, v - y + .03) / size, 0))
        s = np.clip((u * math.cos(a) + v * math.sin(a)) / far, 0, 1)
        off = np.abs(-u * math.sin(a) + v * math.cos(a))
        heat = np.maximum(heat, np.where((s > .3) & (s < 1) & (u * math.cos(a) + v * math.sin(a) < far) & (off < size * .5 * s), .32 + .2 * s, 0))
    return paint(heat, WHITE)


def grzyby_kolo():
    """A ring of spores on the ground: two soft scalloped lines with round grains between them."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / TURN % 1
    edge = .88 + .045 * np.abs(np.sin(a * 11 * math.pi))
    heat = soft(.035 - np.abs(r - edge), 0, .02) * .95
    heat = np.maximum(heat, np.where((r < edge) & (r > .6), .34 * soft(r, .6, .9), 0))
    rng = random.Random(8)
    for k in range(30):
        b, away, size = TURN * (k + rng.uniform(-.4, .4)) / 30, rng.uniform(.6, .82), rng.uniform(.02, .045)
        heat = np.maximum(heat, np.where(np.hypot(u - math.cos(b) * away, v - math.sin(b) * away) < size, rng.uniform(.7, 1), 0))
    return paint(heat, WHITE)


def billow(n, lumps, seed, ramp, rough=.3):
    """A cloud of the lumps it is given, each (x, y, size), the last in front: every lump lit from above."""
    u, v = grid(n)
    heat = np.zeros((n, n))
    for x, y, size in lumps:
        d = np.hypot(u - x, v - y) / size
        lit = .6 + .4 * np.clip((y - v) * .9 / size + (x - u) * .35 / size, -1, 1)
        heat = np.where(d < 1, lit - .16 * (d > .86), heat)
    grain = fbm((n, n), (9, 9), seed)
    return paint(np.where(heat > 0, np.clip(heat - rough * soft(grain, .5, .85), .13, 1), 0), ramp, 8)


def toadstool():
    """A small red toadstool that shoots up from the ground."""
    return [box((6.5, 8, 6.5), (9.5, 13.4, 9.5), 3), box((6, 8, 6), (10, 9.4, 10), 4), box((5.9, 11.4, 5.9), (10.1, 12.2, 10.1), 4)] + dome(13, 5.4, 6, 0, 2, 2.2, gills=5)


def grzyby_cien():
    """The shadow of something large that is about to come down."""
    u, v = grid(64)
    r = np.hypot(u, v)
    return tone(bands(soft(.96 - r, 0, .5), 4), (20, 12, 28), .66)


# ---------------------------------------------------------------- 75 the badger: digs, throws dirt, and what he finds is a puffball

def clod():
    """Earth with roots in it and a toadstool that did not ask to be thrown."""
    return [box((3.4, 3, 4), (12.6, 10, 12), 7), box((2, 4.4, 5.4), (14, 8.6, 10.8), 7), box((4.6, 1.8, 3), (11, 4, 11.4), 7), box((4, 9.6, 4.8), (12, 10.8, 11.4), 6),
            box((11.4, 1, 6), (12.4, 4.6, 7), 8), box((4.4, .6, 8), (5.2, 3.4, 8.8), 8),
            box((6.6, 10.4, 6.8), (9, 14, 9.2), 3), box((4.4, 13.4, 4.8), (11.2, 15.6, 11.2), 0), box((5.4, 15.4, 5.8), (10.2, 17, 10.2), 2),
            box((5.2, 14.2, 11), (7, 15.4, 11.5), 3), box((9, 14.4, 11), (10.4, 15.4, 11.5), 3), box((10.9, 14, 7), (11.5, 15.4, 9), 3), box((6.6, 16.8, 7), (8.4, 17.4, 8.8), 3)]


def molehill():
    """Earth pushed up from below while he runs under it."""
    heap = disc(8, 10.6, 7.4, 7) + disc(10.4, 13, 5.4, 7) + disc(12.8, 15, 3.4, 6) + disc(14.8, 16, 1.8, 7)
    return heap + [box((12, 8, 1.4), (15.4, 10.4, 5), 6), box((.8, 8, 9.6), (4, 10.8, 13), 6), box((10.4, 12, 11), (12.8, 14, 13), 8), box((3.2, 11.6, 4.4), (5.4, 13.4, 6.8), 8),
                   box((9.6, 14.4, 6), (10.4, 17.4, 6.8), 8, ("z", -24), origin=(10, 15, 6.4)), box((4.6, 12.6, 10), (5.4, 15.6, 10.8), 8, ("z", 30), origin=(5, 13, 10.4))]


def bouncer():
    """The mushroom he uses as a trampoline: a wide flat cap on a stem like a spring."""
    stem = []
    for k in range(4):
        stem += disc(2 * k + 8, 2 * k + 9.3, 5 if k % 2 else 4, 3 if k % 2 else 14)
        stem += disc(2 * k + 9.2, 2 * k + 10.1, 2.8, 4)
    top = disc(16, 18, 13.6, 11) + disc(17.6, 20, 14.6, 10) + disc(19.8, 21, 12.4, 14)
    return stem + top + spots(18.8, 14.6, 3, 12, shift=4, glow=True) + spots(18.8, 14.6, 2.2, 12, shift=-6, glow=True) + [
        box((3, 20.9, 4), (7, 21.4, 8), 12, glow=True), box((10, 20.9, 9), (13, 21.4, 12), 12, glow=True), box((10.4, 20.9, 2.6), (12.4, 21.4, 4.6), 12, glow=True)]


SPORES = ((0, 46, 20, 70, 0), (.13, 66, 30, 92, .8), (.35, 124, 58, 150, .96), (.58, 206, 98, 176, 1), (.78, 255, 160, 190, 1), (.92, 255, 220, 190, 1), (1, 255, 248, 224, 1))


def grzyby_wybuch():
    """What was in the puffball: a cloud of spores in the shape of a mushroom."""
    rng = random.Random(6)
    lumps = [(x, .84 + .05 * abs(x), .13 + .04 * (1 - abs(x))) for x in (-.72, .72, -.5, .5, -.26, .26, 0)]
    lumps += [(rng.uniform(-.09, .09), y, .2) for y in (.66, .5, .32, .16)]
    lumps += [(-.66, -.12, .22), (.66, -.12, .22), (-.4, -.04, .2), (.4, -.04, .2), (0, 0, .2)]
    lumps += [(-.62, -.34, .27), (.62, -.34, .27), (-.34, -.56, .3), (.34, -.56, .3), (0, -.66, .31), (-.28, -.28, .27), (.28, -.28, .27), (0, -.36, .3)]
    cloud = billow(96, lumps, 21, SPORES)
    u, v = grid(96)
    grains = np.zeros((96, 96))
    for _ in range(46):
        x, y, size = rng.uniform(-.92, .92), rng.uniform(-.95, .6), rng.uniform(.014, .032)
        grains = np.maximum(grains, np.where(np.hypot(u - x, v - y) < size, 1, 0))
    return over(paint(grains, ((0, 255, 220, 120, 0), (.5, 255, 226, 140, 1), (1, 255, 248, 200, 1))), cloud)


def puffball(torn=False):
    """The big puffball. It holds its breath, and that does not end well."""
    skin, dent, inside = (246, 230, 202), (206, 176, 142), (92, 44, 82)
    if torn:
        rim = [(-.86, .2), (-.94, -.1), (-.7, .02), (-.62, -.24), (-.4, .04), (-.2, -.16), (0, .1), (.2, -.2), (.38, .04), (.6, -.26), (.7, .02), (.95, -.12), (.86, .2)]
        return drawn(96, [
            (SHADE, [(-.28, .6), (-.36, 1), (.36, 1), (.28, .6)]),
            (inside, (0, .16, .84, .26)), ((150, 82, 130), (0, .1, .6, .15)), ((255, 214, 150), (0, .08, .34, .08)),
            (skin, rim + [(.8, .52), (.5, .8), (0, .9), (-.5, .8), (-.8, .52)]),
            (dent, (-.5, .42, .1, .07)), (dent, (.1, .5, .12, .08)), (dent, (.56, .36, .09, .07)), (dent, (-.16, .74, .1, .05)),
            (NIGHT, [(-.4, .42), (-.24, .5), (-.1, .42)], .05), (NIGHT, [(.12, .42), (.26, .5), (.42, .42)], .05), (NIGHT, (.01, .64, .1, .06)), (PINK, (-.5, .6, .1, .05)), (PINK, (.5, .6, .1, .05))])
    warts = [(-.6, -.38, .1), (-.34, -.6, .09), (.3, -.62, .1), (.62, -.34, .09), (-.76, -.04, .08), (.78, .02, .08), (0, -.42, .08), (-.62, .52, .08), (.6, .5, .09), (0, .66, .08), (-.3, -.3, .06), (.34, -.26, .06)]
    return drawn(96, [
        (SHADE, [(-.3, .6), (-.4, 1), (.4, 1), (.3, .6)]), (BARK, [(-.4, .98), (-.62, .9)], (.06, .02)), (BARK, [(.4, .98), (.66, .92)], (.06, .02)),
        (skin, [(-.9, .1), (-.74, -.5), (-.24, -.8), (.24, -.8), (.74, -.5), (.9, .1), (.7, .62), (.2, .82), (-.2, .82), (-.7, .62)], "soft"),
        *[(dent, (x, y, s, s * .78)) for x, y, s in warts], (inside, (0, -.78, .17, .07)), ((255, 214, 150), (0, -.79, .09, .03)),
        (PINK, (-.52, .22, .2, .16)), (PINK, (.52, .22, .2, .16)),                                    # cheeks full of air
        (NIGHT, [(-.52, -.12), (-.26, 0), (-.52, .1)], .06), (NIGHT, [(.52, -.12), (.26, 0), (.52, .1)], .06), (NIGHT, (0, .26, .075, .06)), (NIGHT, [(-.16, .16), (0, .2), (.16, .16)], .035)])


# ---------------------------------------------------------------- 76 the ladybird: her dots bring luck, though not to everyone

def grzyby_kropka():
    """A dot from her back, glad to be of use."""
    ink = (44, 34, 52)
    return halo(drawn(48, [
        (ink, (0, 0, .78, .78)), ((92, 78, 112), (-.3, -.42, .22, .13, -30)),
        ((255, 255, 255), (-.26, -.04, .13, .18)), ((255, 255, 255), (.26, -.04, .13, .18)), (ink, (-.22, 0, .06, .1)), (ink, (.3, 0, .06, .1)),
        (PINK, (-.46, .22, .1, .07)), (PINK, (.46, .22, .1, .07)), ((255, 255, 255), [(-.2, .26), (0, .4), (.2, .26)], .08)], line=None), (255, 150, 140), 2.4, .95)


def grzyby_koniczyna():
    """A four-leaved clover, flat on the ground."""
    leaf, light, vein = (70, 172, 72), (128, 220, 104), (196, 250, 160)
    parts = [((56, 132, 60), [(.05, .1), (.2, .55), (.46, .92)], (.07, .1))]
    for k in range(4):
        a = TURN * (k + .5) / 4
        c, s = math.cos(a), math.sin(a)
        at = lambda along, side: (c * along - s * side, s * along + c * side)
        parts += [(leaf, [at(.04, 0), at(.4, .4), at(.76, .42), at(.9, .2), at(.78, 0), at(.9, -.2), at(.76, -.42), at(.4, -.4)], "soft"),
                  (light, [at(.3, 0), at(.52, .22), at(.72, .22), at(.66, 0), at(.72, -.22), at(.52, -.22)], "soft"), (vein, [at(.1, 0), at(.6, 0)], (.06, .02))]
    return halo(drawn(64, parts, light=.12), (150, 255, 120), 3, .6)


def ladybird():
    """All her dots together: a ladybird as round as a ball, her face on two sides so that she can roll."""
    ball = []
    for y0, y1, r in ((-3.4, -.6, 6), (-1, 3, 9.6), (2.6, 13.4, 11.4), (13, 17, 9.6), (16.6, 19.4, 6)):
        ball += disc(y0, y1, r, 0) + [box((7.3, y0 - .3, 7.7 - r), (8.7, y1 + .3, 8.3 + r), 15)]  # and the line between the wings
    for z0, z1, out in ((18.6, 19.9, 1), (-3.9, -2.6, -1)):  # the face
        ball += [box((3.4, 1.6, z0), (12.6, 13, z1), 15)]
        front = (z1, z1 + .4) if out > 0 else (z0 - .4, z0)
        more = (z1 + .4, z1 + .7) if out > 0 else (z0 - .7, z0 - .4)
        ball += [box((4.3, 6.6, front[0]), (7.2, 11.2, front[1]), 3), box((8.8, 6.6, front[0]), (11.7, 11.2, front[1]), 3),
                 box((5.6, 7, more[0]), (7, 9.6, more[1]), 15), box((9, 7, more[0]), (10.4, 9.6, more[1]), 15), box((6, 3.4, front[0]), (10, 4.8, front[1]), 14)]
    for x0, x1 in ((18.9, 19.8), (-3.8, -2.9)):  # dots on both sides
        ball += [box((x0, 9.4, 3), (x1, 13, 6.6), 15), box((x0, 4, 8.6), (x1, 8, 12.6), 15)]
    ball += [box((12.4, 16, 4), (16.4, 17.5, 8), 15), box((1, 16, 9), (4.6, 17.5, 12.6), 15), box((11.6, -1.5, 8), (15.4, 0, 11.8), 15), box((1.4, -1.5, 3.6), (4.8, 0, 7.4), 15),
             box((14.2, 13.6, 11.6), (16.6, 15.6, 15.2), 15), box((-.4, 1.4, 11.6), (1.8, 3.6, 15), 15)]
    return ball


# ---------------------------------------------------------------- 77 the toad: lazy, hungry, loud

def grzyby_jezyk():
    """A piece of her tongue; it is repeated all along it."""
    w, h = 16, 32
    u, v = plane(w, h)
    out = np.zeros((h, w, 4))
    half = .74
    lit = 1 - .28 * soft(u, .1, .8) + .2 * soft(-u - .25, 0, .25) - .22 * (np.abs(u) < .1)
    out[..., :3] = np.clip(np.array((240, 104, 138)) / 255 * lit[..., None], 0, 1)
    edge = np.abs(np.abs(u) - half) < .13
    out[edge, :3] = np.array((132, 32, 70)) / 255
    out[..., 3] = np.abs(u) < half + .1
    return out


def grzyby_jezyk_koniec():
    """Its sticky end."""
    p = (240, 104, 138)
    return drawn(32, [(p, [(-.72, -.1), (-.44, -.66), (.1, -.76), (.64, -.5), (.78, .1), (.5, .66), (-.1, .78), (-.62, .5)], "soft"), ((255, 176, 196), (-.24, -.3, .26, .17, -30)),
                      ((196, 60, 104), [(-.1, .62), (.06, .1), (.14, -.36)], (.1, .06)), ((228, 255, 170), (.5, .56, .16, .2)), ((228, 255, 170), (-.6, .46, .12, .16))])


def grzyby_kum():
    """What she has to say."""
    ink, word = (38, 70, 30), (120, 190, 48)
    edge = []
    for k in range(18):
        a, r = TURN * k / 18, 1 if k % 2 == 0 else .76
        edge.append((math.sin(a) * .97 * r, -math.cos(a) * .63 * r))
    strokes = [[(-.6, -.27), (-.6, .27)], [(-.56, .02), (-.36, -.27)], [(-.54, -.02), (-.34, .27)], [(-.2, -.27), (-.2, .1), (-.06, .27), (.08, .1), (.08, -.27)],
               [(.22, .27), (.25, -.27)], [(.25, -.25), (.38, .08)], [(.38, .08), (.51, -.25)], [(.51, -.27), (.54, .27)], [(.68, -.27), (.67, .08)], [(.665, .245), (.67, .25)]]
    return drawn(96, [((255, 252, 232), edge), *[(ink, s, .19) for s in strokes], *[(word, s, .1) for s in strokes]], h=64, light=.12)


def grzyby_odcisk():
    """What stays in the ground where she landed on her belly: a dent in the shape of a toad."""
    n = 96

    def draw(d, at, unit):
        d.ellipse([*at(-.4, -.44), *at(.4, .5)], fill=255)
        d.ellipse([*at(-.33, -.72), *at(.33, -.16)], fill=255)
        for s in (-1, 1):
            d.ellipse([*at(s * .24 - .11, -.8), *at(s * .24 + .11, -.58)], fill=255)
            d.line([at(s * .3, -.18), at(s * .62, -.3), at(s * .78, -.56)], fill=255, width=int(.15 * unit), joint="curve")
            d.line([at(s * .3, .3), at(s * .72, .2), at(s * .56, .62), at(s * .84, .74)], fill=255, width=int(.18 * unit), joint="curve")
            for x, y, tx, ty in ((.78, -.56, .66, -.8), (.78, -.56, .82, -.84), (.78, -.56, .95, -.72), (.84, .74, .74, .94), (.84, .74, .92, .95), (.84, .74, .98, .8)):
                d.line([at(s * x, y), at(s * tx, ty)], fill=255, width=int(.075 * unit))
                d.ellipse([*at(s * tx - .055, ty - .055), *at(s * tx + .055, ty + .055)], fill=255)
    shape = pen(n, draw)
    u, v = grid(n)
    grain = fbm((n, n), (10, 10), 5)
    dent = tone(np.where(shape > .5, 1, 0), (52, 38, 34), .86)
    dent[..., :3] *= (1 - .35 * soft(np.roll(1 - shape, 3, axis=0), 0, 1) + .3 * (grain - .5))[..., None]
    rim = np.clip(blur(shape, 2.6) * 2.2, 0, 1) * (shape < .5)
    slime = paint(np.maximum(rim * .8, np.where((shape > .5) & (grain > .64), .55, 0)), ((0, 40, 90, 20, 0), (.3, 84, 140, 40, .6), (.6, 150, 206, 70, .95), (1, 226, 255, 150, 1)), 7)
    return over(slime, dent)


# ---------------------------------------------------------------- 78 the little toadstool: small, rude, and he jumps with his hat first

def grzyby_kapelusz():
    """The stamp of his hat, seen from above."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    edge = .93 + .02 * np.sin(a * 14)
    out = tone(np.where(r < edge, 1, 0), RED, .95)
    shade = 1 + .2 * soft(-u - v, -.4, 1.2) - .3 * soft(r, .6, .95) - .1 * (np.sin(a * 22) > .3) * (r > .3)
    for x, y, size in ((-.02, -.04, .2), (-.5, -.28, .15), (.42, -.46, .17), (.56, .2, .13), (-.3, .52, .17), (.22, .6, .11), (-.68, .2, .09), (-.08, -.66, .11), (.1, .3, .07)):
        inside = np.hypot(u - x, v - y) < size * (1 + .08 * np.sin(5 * np.arctan2(v - y, u - x) + x * 9))
        out[inside, :3] = np.array(CREAM) / 255
        shade = np.where(inside, 1 - .16 * soft(u - x + v - y, 0, size * 1.4), shade)
    out[..., :3] = np.clip(out[..., :3] * shade[..., None], 0, 1)
    rim = (r < edge) & (r > edge - .06)
    out[rim, :3] = np.array(WINE) / 255
    return halo(out, (255, 120, 100), 3, .5)


def grzyby_tancerz(phase=0.0):
    """One of the toadstools that dance around whoever stands in a fairy ring."""
    k = 1 if phase < .5 else -1
    at = lambda points: [(x * k, y) for x, y in points]
    return drawn(48, [
        (SHADE, at([(-.12, .56), (-.3, .8), (-.26, .96)]), (.17, .13)), (SHADE, at([(.14, .56), (.42, .66), (.6, .56)]), (.17, .13)),   # one leg up
        (CREAM, at([(-.26, .24), (-.62, .1), (-.74, -.2)]), (.13, .1)), (CREAM, at([(.26, .26), (.6, .34), (.8, .14)]), (.13, .1)),
        (CREAM, [(-.24, -.06), (-.32, .62), (.32, .62), (.24, -.06)], "soft"),
        (RED, at([(-.8, -.06), (-.66, -.56), (-.06, -.92), (.56, -.7), (.78, -.18), (0, .06)]), "soft"),
        (CREAM, at([(-.46, -.5), (-.3, -.62), (-.2, -.44), (-.38, -.34)]), "soft"), (CREAM, at([(.2, -.72), (.42, -.66), (.36, -.46), (.16, -.52)]), "soft"), (CREAM, at([(.44, -.24), (.6, -.3), (.6, -.12)]), "soft"),
        (NIGHT, (-.13 * k + .02, .22, .055, .09)), (NIGHT, (.15 * k + .02, .22, .055, .09)), (NIGHT, [(-.1, .4), (.02, .47), (.14, .4)], .06), (PINK, (-.24, .36, .06, .045)), (PINK, (.26, .36, .06, .045))])


def grzyby_czarci_krag():
    """A fairy ring: dark lush grass where they dance, with light in it."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / TURN % 1
    lanes = noise((n, n), (12, 12), 4)
    band = np.clip(1 - np.abs(r - .74) / (.17 + .06 * lanes), 0, 1)
    heat = np.where(band > .12, .2 + .5 * band + .3 * (lanes - .5), 0)
    for k in range(26):  # blades of grass
        b = TURN * (k + .3 * math.sin(k * 5)) / 26
        x, y = math.cos(b), math.sin(b)
        s, off = u * x + v * y, np.abs(-u * y + v * x)
        heat = np.maximum(heat, np.where((s > .84) & (s < .98) & (off < .03 * (1 - (s - .84) / .14)), .6, 0))
    for k in range(13):
        b = TURN * (k + .5) / 13
        heat = np.maximum(heat, np.where(np.hypot(u - .74 * math.cos(b), v - .74 * math.sin(b)) < .05, 1, 0))
    heat = np.maximum(heat, .22 * soft(.62 - r, 0, .5))
    return paint(heat, ((0, 16, 60, 40, 0), (.14, 22, 78, 50, .55), (.36, 40, 120, 62, .9), (.6, 110, 190, 84, 1), (.82, 210, 250, 150, 1), (1, 255, 255, 226, 1)), 8)


# ---------------------------------------------------------------- 79 the hoopoe: a conductor, in his own opinion

def plume(turn, long, foot=(0, .78), wide=.15):
    """One feather of his crest: gold, a white band and a black tip; `turn` in degrees to the right."""
    c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
    at = lambda points: [(foot[0] + s * y + c * x, foot[1] - c * y + s * x) for x, y in points]
    return [((244, 148, 48), at([(-.03, .1), (-wide * .8, long * .5), (-wide, long * .8), (0, long), (wide, long * .8), (wide * .8, long * .5), (.03, .1)]), "soft"),
            ((255, 244, 214), at([(-wide * .96, long * .72), (-wide, long * .8), (wide, long * .8), (wide * .96, long * .72)])),
            (NIGHT, at([(-wide, long * .8), (-wide * .74, long * .93), (0, long * 1.01), (wide * .74, long * .93), (wide, long * .8)]), "soft"),
            ((255, 206, 110), at([(0, .14), (0, long * .72)]), (.045, .02))]


def grzyby_czub():
    """His crest, opened like a fan."""
    parts = []
    for turn in (-82, 82, -62, 62, -42, 42, -21, 21, 0):
        parts += plume(turn, 1.0 if abs(turn) > 70 else 1.24 if abs(turn) > 50 else 1.42 if abs(turn) > 30 else 1.6)
    return drawn(96, parts + [((206, 44, 60), (0, .8, .2, .16)), ((255, 206, 110), (0, .78, .09, .07))])


def grzyby_piorko():
    """A feather of it, for throwing: the tip at the top."""
    return drawn(32, [((244, 148, 48), [(-.05, 1.7), (-.52, .7), (-.7, -.6), (0, -1.8), (.7, -.6), (.52, .7), (.05, 1.7)], "soft"),
                      ((255, 244, 214), [(-.66, -.36), (-.7, -.76), (.7, -.76), (.66, -.36)]), (NIGHT, [(-.7, -.74), (-.5, -1.3), (0, -1.9), (.5, -1.3), (.7, -.74)], "soft"),
                      ((255, 206, 110), [(0, 1.9), (0, -.4)], (.2, .1))], h=64)


def drum():
    """The drum he taps his beak on: a toadstool with its top cut off."""
    out = disc(8, 9.6, 12.6, 4) + disc(9.4, 15, 12, 0) + disc(14.6, 16.4, 12.8, 9) + disc(16.2, 17, 11.6, 3) + disc(7.9, 8.9, 13, 9)
    for side in range(4):  # the cords
        for k, x in enumerate((-4, 0, 4)):
            lean = 18 if (k + side) % 2 else -18
            one = box((8 + x - .4, 9.6, 19.6), (8 + x + .4, 14.8, 20.4), 3, ("z", lean), origin=(8 + x, 12.2, 20))
            if side == 1:
                one = box((19.6, 9.6, 8 + x - .4), (20.4, 14.8, 8 + x + .4), 3, ("x", lean), origin=(20, 12.2, 8 + x))
            elif side == 2:
                one = box((8 + x - .4, 9.6, -4.4), (8 + x + .4, 14.8, -3.6), 3, ("z", lean), origin=(8 + x, 12.2, -4))
            elif side == 3:
                one = box((-4.4, 9.6, 8 + x - .4), (-3.6, 14.8, 8 + x + .4), 3, ("x", lean), origin=(-4, 12.2, 8 + x))
            out.append(one)
    return out


def grzyby_parasolka():
    """A spore with a parasol of down; it drifts and bursts in the colour it is tinted with."""
    n = 64
    u, v = grid(n)
    r = np.hypot(u / .96, (v + .06) / .84)
    a = np.arctan2(u, -(v + .06))
    rib = np.abs(np.sin(a * 4.5))
    hem = -.06 + .11 * np.abs(np.cos(u * math.pi * 2.6))  # the scallops it ends in
    heat = np.where((r < 1) & (v < hem), .5 + .34 * rib + .22 * soft(-u - v, -.3, 1) - .2 * (r > .9), 0)
    heat = np.where((r < 1) & (v < hem) & (v > hem - .09), 1, heat)
    for x, long in ((-.8, .2), (-.5, .34), (.5, .34), (.8, .2)):  # spores hang on threads
        heat = np.maximum(heat, np.where((np.abs(u - x) < .02) & (v > 0) & (v < long), .5, 0))
        heat = np.maximum(heat, np.where(np.hypot(u - x, v - long - .05) < .075, 1, 0))
    heat = np.maximum(heat, np.where((np.abs(u) < .045) & (v > -.05) & (v < .72), .72, 0))
    heat = np.maximum(heat, np.where((u / .15) ** 2 + ((v - .78) / .18) ** 2 < 1, 1 - .35 * (u > .02), 0))
    return paint(np.maximum(heat, np.where(np.hypot(u, v + .93) < .07, 1, 0)), WHITE)


def grzyby_pieciolinia():
    """His score, laid around the audience: five lines in a ring, and the notes on them."""
    n = 96

    def draw(d, at, unit):
        for k in range(5):
            r = .5 + .1 * k
            d.ellipse([*at(-r, -r), *at(r, r)], outline=170, width=int(.018 * unit))
        for k, (line, pair) in enumerate(((1, 0), (3, 1), (2, 0), (4, 0), (0, 1), (3, 0), (1, 1), (2, 0))):
            a, r = TURN * k / 8, .5 + .1 * line
            x, y, ox, oy = math.sin(a), -math.cos(a), math.cos(a), math.sin(a)
            place = lambda side, out: at(x * (r + out) + ox * side, y * (r + out) + oy * side)
            for s in ((0, .17) if pair else (0,)):
                cx, cy = place(s, 0)
                d.ellipse([cx - .062 * unit, cy - .05 * unit, cx + .062 * unit, cy + .05 * unit], fill=255)
                d.line([place(s + .05, 0), place(s + .05, .27)], fill=255, width=int(.026 * unit))
            d.line([place(.05, .27), place(.22 if pair else .14, .27 if pair else .18)], fill=255, width=int(.05 * unit))
    line = pen(n, draw)
    return paint(np.maximum(line * .96, blur(line, 1.8) * .5), ((0, 120, 60, 10, 0), (.16, 170, 92, 20, .55), (.42, 236, 160, 50, .95), (.7, 255, 214, 110, 1), (1, 255, 250, 220, 1)))


# ---------------------------------------------------------------- 80 the rabbit: afraid of everything, until there is no way out

FUR, FLUFF = (240, 228, 204), (206, 184, 156)


def grzyby_stopy():
    """The last thing one sees of him: the soles of both his feet."""
    foot = [((x * .9 + .45), y) for x, y in ((-.3, .86), (-.4, .3), (-.42, -.4), (-.2, -.88), (.2, -.88), (.42, -.4), (.4, .3), (.3, .86))]
    return drawn(64, [(FUR, foot, "soft"), (PINK, (.45, .46, .23, .3)), (PINK, (.24, -.28, .085, .13)), (PINK, (.45, -.44, .09, .14)), (PINK, (.66, -.28, .085, .13))], mirror=True)


def grzyby_krolik(phase=0.0):
    """One of the herd, on the run to the right, a toadstool on its back."""
    far = phase < .5
    legs = ([[(-.42, .3), (-.78, .5), (-.96, .74)], [(.4, .34), (.72, .5), (.94, .7)]] if far else [[(-.4, .34), (-.2, .66), (.14, .82)], [(.36, .36), (.2, .62), (.0, .74)]])
    return drawn(64, [
        *[(FLUFF, [(x + .08, y - .04) for x, y in leg], (.2, .12)) for leg in legs],
        (FLUFF, [(.44, -.3), (.2, -.62), (-.1, -.84)] if far else [(.44, -.3), (.34, -.7), (.2, -.96)], (.17, .11)),
        (CREAM, (-.84, .12, .13, .13)),
        (FUR, [(-.78, .2), (-.6, -.14), (-.1, -.2), (.4, -.1), (.56, .16), (.3, .46), (-.4, .5)], "soft"),
        *[(FUR, leg, (.22, .13)) for leg in legs],
        (SHADE, [(-.36, -.14), (-.34, -.36)], .14), (RED, [(-.74, -.3), (-.6, -.6), (-.32, -.72), (-.06, -.58), (.06, -.3), (-.34, -.22)], "soft"), (CREAM, (-.48, -.48, .08, .06)), (CREAM, (-.18, -.44, .07, .06)),
        (FUR, [(.52, -.3), (.36, -.66), (.1, -.92)] if far else [(.54, -.3), (.5, -.7), (.42, -.98)], (.18, .11)), (PINK, [(.45, -.44), (.3, -.7)] if far else [(.52, -.48), (.47, -.8)], .06),
        (FUR, [(.34, .02), (.42, -.32), (.72, -.4), (.96, -.14), (.9, .08), (.6, .2)], "soft"),
        (NIGHT, (.7, -.14, .065, .09)), (PINK, (.95, -.06, .055, .045)), (PINK, (.68, .04, .08, .045))])


def burrow():
    """A toadstool he can hide in: a door on every side, and nobody knows out of which he comes."""
    out = disc(8, 17, 5.6, 3) + disc(8, 9.4, 6.6, 4) + dome(16, 11, 8.6, 0, 2, 4, gills=5)
    for z0, z1 in ((13.5, 13.9), (2.1, 2.5)):
        out += [box((5.4, 8, z0), (10.6, 13.4, z1), 15), box((6.2, 13.2, z0), (9.8, 14.4, z1), 15)]
    for x0, x1 in ((13.5, 13.9), (2.1, 2.5)):
        out += [box((x0, 8, 5.4), (x1, 13.4, 10.6), 15), box((x0, 13.2, 6.2), (x1, 14.4, 9.8), 15)]
    return out


def top_hat():
    """A magician's hat made of a toadstool. It stands on its crown; laid on its side, everything falls out."""
    out = disc(-1, .6, 8.8, 1) + disc(.4, 15, 8.4, 0) + disc(12.4, 15.2, 8.8, 4) + disc(15, 16.4, 13.6, 0) + disc(16.2, 16.9, 12.6, 2) + disc(16.7, 17.2, 7.8, 15)
    return out + spots(5.4, 8.4, 3.4, shift=1.8) + spots(9.4, 8.4, 2.2, shift=-3) + spots(15.7, 13.6, 1.6, shift=4) + spots(15.7, 13.6, 1.6, shift=-5)


# ---------------------------------------------------------------- 81 the snail: the slowest ram there is, and the surest

def grzyby_sluz():
    """A puddle of the slime he glides on; whatever is on it comes back the same way."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    edge = .76 + .09 * np.sin(a * 3 + .6) + .07 * np.sin(a * 5 + 2) + .04 * np.sin(a * 9)
    heat = np.where(r < edge, .36 + .1 * (np.hypot(u - .1, v - .08) < edge - .3), 0)
    heat = np.where((r < edge) & (r > edge - .1), .24, heat)
    heat = np.where((r < edge - .16) & (r > edge - .25) & (np.abs(a + 2.2) < .85), .96, heat)  # its wet shine
    for x, y, size in ((-.3, .3, .14), (.3, -.24, .17), (.2, .42, .09), (-.4, -.1, .07)):
        ball = np.hypot(u - x, v - y)
        heat = np.where(np.abs(ball - size) < .035, .8, np.where(ball < size, .5, heat))
    return paint(heat, ((0, 110, 60, 10, 0), (.16, 158, 96, 24, .6), (.3, 204, 146, 50, .62), (.5, 238, 196, 96, .7), (.8, 255, 238, 170, .92), (1, 255, 255, 240, 1)), 8)


def grzyby_tarcza():
    """The house of a curling rink, as the caves have it: the rings of a cap."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u, v)
    out = np.zeros((n, n, 4))
    grain = fbm((n, n), (10, 10), 9)
    for edge, colour in ((.96, BARK), (.9, BROWN), (.66, CREAM), (.44, (206, 60, 52)), (.2, CREAM)):
        inside = r < edge
        out[inside, :3] = np.array(colour) / 255
        out[inside, 3] = .92
    for x in (np.abs(u), np.abs(v)):
        out[(x < .014) & (r < .9), :3] = np.array(BARK) / 255
    out[..., :3] = np.clip(out[..., :3] * (1 + .24 * (grain - .5) + .1 * soft(-u - v, -1, 1))[..., None], 0, 1)
    return out


def grzyby_muszla(phase=0.0):
    """His shell on its edge, rolling: whorls with cream dots, and out of its mouth he watches the world go round.

    A picture that is turned by the effect goes dark on its way (the light goes by the top of the model), so it is drawn turning.
    """
    n = 64
    u, v = grid(n)
    now = phase * TURN
    r, a = np.hypot(u, v), ((np.arctan2(v, u) - now) / TURN - .08) % 1
    edge = .93 * .52 ** (a * .36)  # it grows on its way round
    part = (np.log(np.maximum(r, .02) / .93) / math.log(.52) - a * .36) % 1  # across a whorl, from its outer side in
    shell = np.array((222, 62, 56)) * (1.16 - 1.0 * np.abs(part - .4))[..., None]
    gold = (part > .56) & (part < .74)
    shell = np.where(gold[..., None], np.array((246, 192, 90)), shell)
    shell = np.where(((part < .08) | (part > .92))[..., None], np.array((90, 18, 42)), shell)
    for k in range(8):  # the dots of a toadstool on the outer whorl
        turn = .12 + k * .105
        far, at = .93 * .52 ** (turn * .36 + .3), (turn + .08) * TURN + now
        shell = np.where((np.hypot(u - far * math.cos(at), v - far * math.sin(at)) < .075)[..., None], np.array(CREAM), shell)
    inside = r < edge
    out = tone(np.where(inside, 1, 0), WINE)
    out[inside, :3] = np.clip(shell / 255 * (1.08 - .3 * soft(u + v, .1, 1.3))[..., None], 0, 1)[inside]
    out[inside & (r > edge - .05), :3] = np.array((90, 18, 42)) / 255
    c, s = math.cos(now), math.sin(now)
    at = lambda x, y: (x * c - y * s, x * s + y * c)
    dot = lambda colour, x, y, rx, ry: (colour, (*at(x, y), rx, ry, 24 + math.degrees(now)))
    face = drawn(n, [dot((255, 230, 160), .7, .3, .25, .31), dot((56, 22, 46), .7, .3, .18, .24),
                     ((232, 166, 96), [at(*p) for p in ((.58, .5), (.58, .3), (.72, .2), (.86, .34), (.82, .5))], "soft"),
                     dot((255, 255, 255), .59, .08, .1, .11), dot((255, 255, 255), .86, .1, .1, .11), dot((30, 20, 40), .61, .1, .045, .06), dot((30, 20, 40), .84, .12, .045, .06)])
    return halo(over(face, out), (255, 180, 90), 2, .5)


def house():
    """Where he lives: a boletus with a door, windows and a chimney. He looks out of one window to see what he hit."""
    wall, plank, glass = 3, 6, 9
    out = disc(8, 10, 9, 4) + disc(9.6, 19, 7.6, wall) + disc(18.6, 20, 8.4, 4)
    out += disc(19.6, 21.6, 14.6, 9) + disc(21.4, 24.6, 15.6, 6) + disc(24.4, 27.4, 13.6, 6) + disc(27.2, 29.6, 10, 8) + disc(29.4, 31, 5.4, 8)
    out += [box((12.6, 26, 2), (16, 31.6, 5.4), 7), box((12.2, 31, 1.6), (16.4, 31.9, 5.8), 4)]
    for x, s in ((15.6, 1), (.4, -1)):  # a door on both sides
        thick = lambda a, b: (x + a * s, x + b * s) if s > 0 else (x + b * s, x + a * s)
        at = lambda z0, y0, z1, y1, a, b, patch: box((thick(a, b)[0], y0, z0), (thick(a, b)[1], y1, z1), patch)
        out += [at(5.6, 8, 10.4, 14.6, -.4, .3, 7), at(6.2, 8, 9.8, 14, 0, .6, plank), at(9, 10.4, 9.5, 11.1, .3, .9, 9)]
    for z, s in ((15.6, 1), (.4, -1)):  # and in front and behind a window with light in it, and him in the window
        thick = lambda a, b: (z + a * s, z + b * s) if s > 0 else (z + b * s, z + a * s)
        at = lambda x0, y0, x1, y1, a, b, patch, **how: box((x0, y0, thick(a, b)[0]), (x1, y1, thick(a, b)[1]), patch, **how)
        out += [at(4, 11.4, 12, 18, -.3, .3, 7), at(4.8, 12.1, 11.2, 17.3, 0, .5, glass, glow=True), at(5.6, 12.1, 10.4, 15.2, .2, 1.6, 8),
                at(6, 13.3, 7.2, 14.6, 1.4, 1.9, 15), at(8.8, 13.3, 10, 14.6, 1.4, 1.9, 15), at(6.2, 15.2, 7, 17.4, .5, 1.2, 9), at(9, 15.2, 9.8, 17.4, .5, 1.2, 9), at(7.4, 12.6, 8.6, 13, 1.4, 1.8, 1),
                at(3.4, 10.8, 12.6, 11.6, -.2, 2, 7)]
    for x, z, s in ((2, 21.4, 2.6), (12, 21.6, 1.8), (6, -5.6, 2.4)):  # lighter patches on the roof
        out.append(box((x, 22, z), (x + s, 24, z + .5), 8))
    return out


# ---------------------------------------------------------------- 82 the weaver: threads of mycelium that glow, run and close

MYCEL = ((0, 6, 40, 52, 0), (.12, 8, 54, 66, .62), (.3, 20, 112, 122, .85), (.52, 72, 206, 196, 1), (.76, 176, 252, 232, 1), (1, 250, 255, 246, 1))


def grzyby_nic():
    """A piece of thread on the ground: two strands that wind around each other, with fine roots to both sides."""
    n = 32
    u, v = grid(n)
    turn = (v + 1) * math.pi
    heat = np.maximum(soft(.17 - np.abs(u - .2 * np.sin(turn)), 0, .1), soft(.17 - np.abs(u + .2 * np.sin(turn)), 0, .1) * .8)
    for y, side in ((-.72, 1), (-.2, -1), (.3, 1), (.78, -1)):
        s = np.clip(u * side / .86, 0, 1)
        heat = np.maximum(heat, np.where((u * side > .1) & (u * side < .86) & (np.abs(v - y - .16 * np.sin(s * 5)) < .09 * (1.2 - s)), .62 - .2 * s, 0))
    return paint(np.maximum(heat, blur(heat, 2) * .5), MYCEL)


def spike():
    """What comes up under an enemy: three strands twisted to a point, with small lights on them."""
    out = [box((5.4, 8, 5.4), (10.6, 9.6, 10.6), 3), box((6.6, 9, 6.6), (9.4, 24, 9.4), 3)]
    for k in range(11):
        y, far, wide = 8.4 + 2.1 * k, 3.6 * (1 - k / 11.5), 3.1 * (1 - k / 13)
        for j in range(3):
            a = math.radians(120 * j + 31 * k)
            x, z = 8 + math.cos(a) * far, 8 + math.sin(a) * far
            out.append(box((x - wide / 2, y, z - wide / 2), (x + wide / 2, y + 2.5, z + wide / 2), 2 if j else 15))
        if k in (2, 5, 8):
            a = math.radians(31 * k + 60)
            x, z = 8 + math.cos(a) * (far + 1.4), 8 + math.sin(a) * (far + 1.4)
            out.append(box((x - 1, y + .4, z - 1), (x + 1, y + 2.2, z + 1), 12, glow=True, texture="k"))
    return out + [box((7.3, 30.6, 7.3), (8.7, 32, 8.7), 15)]


def glowcaps():
    """Three thin mushrooms with bells that glow."""
    out = []
    for x, z, y, r in ((7.4, 8, 16, 3.6), (11.6, 9.6, 12.4, 2.7), (5, 11.6, 11, 2.2)):
        out += [box((x - .8, 8, z - .8), (x + .8, y, z + .8), 3), box((x - r * .5, y - 1.2, z - r * .5), (x + r * .5, y, z + r * .5), 4)]
        out += disc(y - .4, y + r * .7, r, 13, x, z) + disc(y + r * .6, y + r * 1.3, r * .74, 13, x, z) + disc(y + r * 1.2, y + r * 1.75, r * .4, 12, x, z, glow=True)
        out += disc(y - .9, y - .2, r * 1.04, 12, x, z, glow=True)
    return out


def grzyby_grzybnia():
    """The whole net under the enemies: threads that fork on their way out, and lights where they meet."""
    n = 128
    rng = random.Random(41)
    lines, knots = [], []

    def grow(x, y, a, long, wide, left):
        path = [(x, y)]
        for _ in range(6):
            a += rng.uniform(-.2, .2)
            x, y = x + math.cos(a) * long / 6, y + math.sin(a) * long / 6
            path.append((x, y))
        lines.append((path, wide))
        knots.append((x, y, wide))
        if left:
            for side in (-1, 1):
                grow(x, y, a + side * rng.uniform(.3, .62), long * rng.uniform(.62, .82), wide * .68, left - 1)

    for k in range(8):
        grow(0, 0, TURN * (k + rng.uniform(-.12, .12)) / 8, .42, .066, 2)

    def draw(d, at, unit):
        for path, wide in lines:
            for p, q in zip(path, path[1:]):
                d.line([at(*p), at(*q)], fill=235, width=max(1, int(wide * unit)))
    heat = pen(n, draw)
    u, v = grid(n)
    for ring, wobble in ((.42, .03), (.74, .05)):  # threads that go around
        a = np.arctan2(v, u)
        heat = np.maximum(heat, soft(.016 - np.abs(np.hypot(u, v) - ring - wobble * np.sin(a * 5 + ring * 9)), 0, .01) * .62)
    for x, y, wide in knots:
        d = np.hypot(u - x, v - y)
        heat = np.maximum(heat, np.where(d < wide * 1.15, 1, 0))
    heat = np.maximum(heat, np.clip(1.2 - np.hypot(u, v) / .1, 0, 1))
    return paint(np.maximum(heat, blur(heat, 2.4) * .72), MYCEL)


def grzyby_platek():
    """One petal of the net that folds up around the enemies: a leaf of threads, its foot at the bottom."""
    n = 64
    u, v = grid(n)
    up = (1 - v) / 2
    wide = .97 * np.sin(np.clip(up * .86 + .13, 0, 1) * math.pi) ** .8
    across = u / np.maximum(wide, 1e-3)
    inside = np.abs(across) < 1
    heat = np.where(inside, .17, 0)
    lengthwise = np.abs((across * 2.5 + .5) % 1 - .5)
    around = np.abs((up * 6 + .35 * across ** 2) % 1 - .5)
    heat = np.where(inside & ((lengthwise < .085) | (around < .075)), .66, heat)
    heat = np.where(inside & (lengthwise < .16) & (around < .15), 1, heat)
    heat = np.where(inside & (np.abs(across) > .86), .84, heat)
    return paint(np.maximum(heat, blur(heat, 1.6) * .5), MYCEL)


def sack():
    """The net drawn shut: a round bag of glowing threads, tied at the neck."""
    out, rings = [], ((8, 10, 7), (9.8, 13, 10), (12.8, 20, 12), (19.8, 23.4, 10.6), (23.2, 26, 7.6), (25.8, 28, 4.4))
    for y0, y1, r in rings:
        out += disc(y0, y1, r, 13, texture="k")
    for y, r in ((10.6, 10.4), (16.4, 12.5), (22.6, 11), (25.4, 8)):  # the threads that go around it, and those that go up
        out += disc(y - .4, y + .4, r, 12, glow=True, texture="k")
    for a in range(8):
        for y0, y1, r in rings[1:5]:
            x, z = 8 + math.cos(a * TURN / 8) * r * 1.02, 8 + math.sin(a * TURN / 8) * r * 1.02
            out.append(box((x - .5, y0 - .2, z - .5), (x + .5, y1 + .2, z + .5), 12, glow=True, texture="k"))
    out += disc(27.6, 29, 3, 4) + disc(28.8, 31.4, 5, 2) + disc(31.2, 32, 3.6, 15)
    for x, y, z, r in ((4, 14, 19.4, 1.5), (11.4, 19, 19.6, 1.9), (13.4, 13.4, 18.2, 1.1), (19.6, 16, 9.4, 1.6), (-3.6, 18.6, 6.6, 1.6)):  # spores that want out
        out.append(box((x - r, y - r, z - r), (x + r, y + r, z + r), 15))
    return out


def grzyby_zarodnia():
    """The bag bursts: spores fly out on fine hairs, like the clock of a dandelion."""
    n = 96
    u, v = grid(n)
    rng = random.Random(5)
    heat = np.clip(1.25 - np.hypot(u, v) / .26, 0, 1)
    for k in range(34):
        a = TURN * (k + rng.uniform(-.3, .3)) / 34
        far = (.88, .62, .75)[k % 3] * rng.uniform(.94, 1.04)
        along, off = u * math.cos(a) + v * math.sin(a), np.abs(-u * math.sin(a) + v * math.cos(a))
        heat = np.maximum(heat, np.where((along > .1) & (along < far) & (off < .013), .5 + .2 * along, 0))
        x, y, size = math.cos(a) * far, math.sin(a) * far, .05 + .015 * (k % 3)
        heat = np.maximum(heat, np.where(np.hypot(u - x, v - y) < size, 1, 0))
        for side in (-.5, 0, .5):  # the hair it flies with
            b = a + side
            s = np.clip((u - x) * math.cos(b) + (v - y) * math.sin(b), 0, .1)
            heat = np.maximum(heat, np.where(np.hypot(u - x - math.cos(b) * s, v - y - math.sin(b) * s) < .012, .62, 0))
    return paint(np.maximum(heat, blur(heat, 2.2) * .62), MYCEL)


# ---------------------------------------------------------------- 83 the moth: dust that makes you sleep

LILAC, DUSK, ROSE = (196, 156, 236), (124, 84, 176), (255, 186, 226)
DREAM = ((0, 70, 24, 110, 0), (.14, 88, 36, 132, .5), (.34, 150, 78, 190, .88), (.56, 224, 132, 226, 1), (.78, 255, 196, 236, 1), (1, 255, 250, 240, 1))


def grzyby_pyl_snu():
    """A veil of dust that sinks: soft streaks, and small moons and stars in them."""
    n = 64
    u, v = grid(n)
    wide = .3 + .32 * (v + 1)  # it spreads on its way down
    across = u / wide
    streak = .5 + .5 * np.sin(across * 9 + 1.2 * np.sin(v * 2.2)) * np.cos(across * 4.2 + 1)
    hem = .74 + .2 * np.sin(across * 5 + 1)
    fall = soft(v, -1, -.6) * (1 - soft(v, hem - .34, hem + .06)) * (1 - soft(np.abs(across), .62, 1))
    heat = np.where(fall > 0, fall * (.3 + .3 * (streak > .55) + .14 * streak), 0)
    rng = random.Random(9)
    for k in range(18):
        y = rng.uniform(-.8, .86)
        x = rng.uniform(-1, 1) * (.26 + .3 * (y + 1))
        d = np.abs(u - x) ** .6 + np.abs(v - y) ** .6
        heat = np.maximum(heat, np.where(d < rng.uniform(.26, .42), 1, 0))
    for x, y, size in ((-.45, -.25, .17), (.4, .22, .2), (.1, -.62, .13)):
        moon = (np.hypot(u - x, v - y) < size) & (np.hypot(u - x - size * .5, v - y + size * .25) > size * .86)
        heat = np.where(moon, 1, heat)
    return paint(heat, DREAM)


def grzyby_zzz():
    letter = [(-.56, -.58), (.56, -.58), (-.56, .58), (.56, .58)]
    return drawn(32, [(VIOLET, letter, .46), ((255, 236, 252), letter, .24)], light=.1)


def grzyby_spirala():
    """The way she flew, on the ground: dust in two arms that close to the middle."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / TURN
    arm = np.abs((a * 2 + r * 2.1) % 1 - .5) * 2  # 0 in the middle of an arm
    heat = np.where(r < .95, np.clip(1 - arm * 1.5, 0, 1) * (.95 - .45 * r), 0)
    rng = random.Random(6)
    for _ in range(30):
        b, far = rng.uniform(0, TURN), rng.uniform(.15, .95)
        heat = np.maximum(heat, np.where(np.hypot(u - math.cos(b) * far, v - math.sin(b) * far) < rng.uniform(.02, .045), 1, 0))
    return paint(np.maximum(heat, np.clip(1.2 - r / .16, 0, 1)), DREAM)


def dreamer(yawns):
    """A cloud in a nightcap. It gets tired of the enemies, yawns, and they fall asleep."""
    cloud, low = (240, 214, 248), (206, 168, 230)
    parts = [(low, (-.6, .32, .36, .3)), (low, (.6, .34, .36, .28)), (low, (0, .5, .56, .28)), (cloud, (-.62, .16, .33, .3)), (cloud, (.62, .18, .33, .29)),
             (cloud, (-.3, -.06, .42, .42)), (cloud, (.32, -.04, .42, .42)), (cloud, (0, .2, .62, .42)),
             # the nightcap
             ((108, 84, 190), [(-.5, -.34), (-.34, -.78), (.12, -.96), (.6, -.72), (.86, -.34), (.7, -.26), (.44, -.5), (.4, -.28)], "soft"),
             ((255, 214, 120), [(-.3, -.52), (.04, -.6), (.42, -.44)], .07), ((255, 214, 120), [(-.08, -.86), (.2, -.78), (.5, -.62)], .06),
             ((250, 240, 252), [(-.56, -.3), (-.1, -.42), (.46, -.26)], .17), ((255, 236, 170), (.84, -.24, .13, .13))]
    dark, blush = (92, 46, 112), (255, 160, 206)
    if yawns:
        parts += [(dark, (0, .32, .27, .34)), ((255, 122, 160), (0, .52, .19, .15)), (dark, [(-.52, .0), (-.36, -.09), (-.2, .02)], .06), (dark, [(.52, .0), (.36, -.09), (.2, .02)], .06),
                  ((150, 220, 255), (.58, .1, .05, .08))]
    else:
        parts += [(dark, [(-.5, .04), (-.35, .14), (-.18, .04)], .06), (dark, [(.5, .04), (.35, .14), (.18, .04)], .06), (dark, (0, .32, .07, .08))]
    return halo(drawn(96, parts + [(blush, (-.56, .24, .1, .06)), (blush, (.56, .24, .1, .06))], light=.12), (214, 130, 250), 4, .6)


def wing(open_):
    """Her wing as light, the right one, its root on the left; the eye on it is shut, or it is not."""
    parts = [(PLUM, [(-.98, .1), (-.7, .16), (-.2, .3), (.3, .56), (.42, .9), (.1, .96), (-.5, .72), (-.96, .24)], "soft"),
             (LILAC, [(-.86, .2), (-.3, .4), (.18, .62), (.2, .84), (-.3, .7)], "soft"),
             (VIOLET, [(-.99, .12), (-.8, -.3), (-.3, -.78), (.5, -.96), (.96, -.86), (.98, -.4), (.72, .1), (.3, .34), (-.4, .26)], "soft"),
             (ROSE, [(-.84, .02), (-.62, -.32), (-.2, -.66), (.5, -.84), (.86, -.74), (.84, -.4), (.58, .02), (.2, .2), (-.4, .16)], "soft"),
             (LILAC, [(-.7, -.02), (-.44, -.34), (.0, -.58), (.5, -.68), (.72, -.6), (.68, -.34), (.44, -.02), (.1, .1), (-.4, .08)], "soft")]
    for tip in ((.86, -.7), (.8, -.36), (.6, -.02)):
        parts.append((VIOLET, [(-.92, .08), tip], (.035, .02)))
    parts += [(PLUM, (.04, .62, .15, .13)), ((255, 236, 190), (.04, .62, .08, .07))]
    if open_:
        parts += [((44, 18, 72), (.24, -.3, .36, .27)), ((255, 252, 236), (.24, -.3, .3, .21)), ((255, 146, 60), (.24, -.3, .2, .2)), ((255, 214, 100), (.24, -.3, .14, .14)),
                  ((36, 14, 56), (.24, -.3, .06, .17)), ((255, 255, 255), (.31, -.38, .05, .05))]
    else:
        parts += [((44, 18, 72), [(-.1, -.3), (.08, -.17), (.3, -.13), (.56, -.24)], .07)] + [((44, 18, 72), [(x, y), (x + dx, y + .13)], .045) for x, y, dx in ((.0, -.2, -.07), (.16, -.14, -.02), (.32, -.13, .03), (.47, -.18, .08))]
    return halo(drawn(96, parts, light=.2), (255, 170, 240) if open_ else (190, 110, 240), 5, .75 if open_ else .5)


def pair(texture):
    """Two wings from one picture: they meet in the middle of the model, so a width that grows opens them."""
    return standing(texture, 8, 24, 0, 16, (0, 0, 16, 16), (16, 16, 0, 0)) + standing(texture, -8, 8, 0, 16, (16, 0, 0, 16), (0, 16, 16, 0))


def grzyby_pekniete():
    """The air has been stared at for too long: it breaks like a window, and its panes come apart."""
    n = 96
    u, v = grid(n)
    rng = random.Random(23)
    seeds = [(0.0, 0.0)]
    for ring, (away, count) in enumerate(((.3, 6), (.62, 10), (.98, 14))):
        turn = rng.uniform(0, 1)
        for k in range(count):
            a = TURN * (k + turn + rng.uniform(-.26, .26)) / count
            seeds.append((math.cos(a) * away * rng.uniform(.86, 1.1), math.sin(a) * away * rng.uniform(.86, 1.1)))
    far = np.stack([np.hypot(u - x, v - y) * (1 if k else 1.25) for k, (x, y) in enumerate(seeds)], axis=-1)
    near = np.sort(far, axis=-1)
    pane, gap = far.argmin(axis=-1), near[..., 1] - near[..., 0]
    light = np.array([1] + [rng.choice((.3, .44, .58, .72, .9)) for _ in seeds[1:]])[pane]
    kept = np.array([k < 17 or rng.random() < .42 for k in range(len(seeds))])[pane] & (np.hypot(u, v) < .97)
    slant = np.abs((u + v * .8 + light * 3) % .5 - .25) < .05  # the light on the glass
    heat = np.where(kept & (gap > .05), np.clip(light + .24 * slant, 0, .92), 0)
    heat = np.where(kept & (gap > .05) & (gap < .085), 1, heat)
    return paint(np.maximum(heat, np.clip(1.4 - np.hypot(u, v) / .14, 0, 1)), DREAM)


# ---------------------------------------------------------------- 84 the bracket giant: kind, slow, and very heavy

def shelf(y, r, x=8.0, z=8.0):
    """One bracket fungus: bands of brown, a pale rim and pores below."""
    return disc(y, y + .7, r * .9, 9, x, z) + disc(y + .5, y + 1.3, r, 3, x, z) + disc(y + 1.1, y + 2.1, r * .95, 6, x, z) + disc(y + 1.9, y + 2.7, r * .74, 8, x, z) + disc(y + 2.5, y + 3.2, r * .46, 7, x, z)


def bracket_stump():
    """What grows where his fist came down: a stump with brackets on all sides."""
    out = disc(8, 11, 4.6, 7) + disc(10.6, 25, 3.2, 7) + disc(24.6, 26.4, 2.2, 8)
    for y, r, turn in ((9.6, 6.6, .06), (13.4, 6, .4), (17, 5.4, .72), (20.4, 4.8, .1), (23.6, 3.6, .5)):
        out += shelf(y, r, 8 + math.cos(turn * TURN) * 3.4, 8 + math.sin(turn * TURN) * 3.4)
    return out


def popper():
    """A wide cap on a thick stem that hits an enemy from below."""
    return disc(8, 18.6, 4.6, 3) + disc(8, 10, 6, 4) + disc(12.6, 13.6, 5.2, 4) + [b for y, r in ((17, 13.4), (20.2, 9.4)) for b in shelf(y, r)] + disc(23, 24, 5, 6)


def great_hat():
    """The hat of the giant, large enough for everyone: moss and small mushrooms live on it."""
    out = disc(8, 9.4, 14, 9) + disc(9, 11, 16, 3) + disc(10.6, 13, 15.4, 6) + disc(12.8, 14.6, 13, 8) + disc(14.2, 17, 11.4, 6) + disc(16.8, 19.4, 10.2, 7)
    out += disc(19.2, 22, 9, 6) + disc(21.8, 24, 6.8, 8) + disc(23.8, 25.2, 4, 6)
    out += disc(14.4, 16.6, 11.9, 1) + [box((5.4, 13.8, 19.2), (10.6, 17.2, 20.4), 9), box((6.6, 14.8, 19.6), (9.4, 16.2, 20.8), 7)]  # a ribbon and its buckle
    for x, z, y, r in ((14, 13, 21, 2.2), (2.6, 11, 21, 1.7), (17.6, 4, 12.8, 2)):  # his lodgers
        out += [box((x - .7, y, z - .7), (x + .7, y + 2.6, z + .7), 3), box((x - r, y + 2.2, z - r), (x + r, y + 3.6, z + r), 0), box((x - r * .6, y + 3.4, z - r * .6), (x + r * .6, y + 4.6, z + r * .6), 2)]
    return out


def grzyby_sloje():
    """Ripples of his blow: the bands of a bracket, seen from above."""
    n = 64
    u, v = grid(n)
    a = np.arctan2(v, u)
    r = np.hypot(u, v) * (1 + .035 * np.sin(a * 5 + 1) + .025 * np.sin(a * 9))
    out = np.zeros((n, n, 4))
    for edge, colour, alpha in ((.95, BARK, .75), (.88, CREAM, .95), (.8, BROWN, .92), (.62, (198, 138, 82), .9), (.5, BARK, .85), (.4, (222, 176, 112), .9), (.26, BROWN, .9), (.13, CREAM, 1)):
        inside = r < edge
        out[inside, :3], out[inside, 3] = np.array(colour) / 255, alpha
    grain = fbm((n, n), (8, 8), 31)
    out[..., :3] = np.clip(out[..., :3] * (1 + .34 * (grain - .5))[..., None], 0, 1)
    out[..., 3] *= 1 - .75 * (soft(.3 - r, 0, .3))
    return out


# ---------------------------------------------------------------- 85 the ronin: looks one way, cuts the other, and what he leaves in the air goes off

SPORE_INK = ((0, 90, 20, 70, 0), (.14, 112, 28, 86, .7), (.36, 176, 58, 122, 1), (.6, 244, 138, 178, 1), (.82, 255, 214, 214, 1), (1, 255, 252, 236, 1))


def inked(strokes, seed, n=64, grains=70):
    """Strokes of a brush full of spores: each a curve through points and its width at both ends."""
    u, v = grid(n)
    heat = np.zeros((n, n))
    rng = random.Random(seed)
    for points, wide, thin in strokes:
        p = np.array(points, dtype=float)
        t = np.linspace(0, len(p) - 1, 60)
        k = np.minimum(t.astype(int), len(p) - 2)
        f = (t - k)[:, None]
        q = np.stack([p[np.clip(k + i, 0, len(p) - 1)] for i in (-1, 0, 1, 2)])
        line = .5 * (2 * q[1] + (q[2] - q[0]) * f + (2 * q[0] - 5 * q[1] + 4 * q[2] - q[3]) * f ** 2 + (3 * q[1] - q[0] - 3 * q[2] + q[3]) * f ** 3)
        size = np.linspace(wide, thin, 60) * (.86 + .14 * np.sin(np.linspace(0, 9, 60)))
        for (x, y), w in zip(line, size):
            heat = np.maximum(heat, np.clip(1.5 * (1 - np.hypot(u - x, v - y) / w), 0, .86))
        for _ in range(int(grains * len(p) / 3)):  # grains fly off the stroke
            i = rng.randrange(60)
            x, y = line[i][0] + rng.gauss(0, size[i] * .9), line[i][1] + rng.gauss(0, size[i] * .9)
            heat = np.maximum(heat, np.where(np.hypot(u - x, v - y) < rng.uniform(.016, .04), rng.uniform(.6, 1), 0))
    dry = noise((n, n), (24, 9), seed)
    heat = np.where((heat > .2) & (heat < .8) & (dry > .72), heat * .5, heat)
    return paint(np.maximum(heat, blur(heat, 1.6) * .5), SPORE_INK)


def grzyby_linia():
    """The line his hook leaves in the air."""
    return inked([([(-.94, .5), (-.4, -.06), (.2, -.24), (.94, -.3)], .13, .05)], 4)


def grzyby_znak(part):
    """The great sign of the mushroom, in the order in which it is written: the cap, what is under it, the stem."""
    strokes = {1: [([(-.92, .06), (-.72, -.52), (0, -.86), (.72, -.52), (.92, .04)], .13, .1)],
               2: [([(-.86, .1), (-.3, .19), (.34, .18), (.9, .08)], .11, .07), ([(-.42, -.34), (-.36, -.3)], .1, .08), ([(.1, -.5), (.16, -.46)], .12, .1), ([(.5, -.2), (.54, -.17)], .08, .07)],
               3: [([(-.2, .2), (-.18, .56), (-.34, .9)], .09, .11), ([(.22, .2), (.2, .56), (.36, .9)], .09, .11), ([(-.42, .92), (.0, .86), (.46, .92)], .06, .05)]}
    return inked(strokes[part], 10 + part, grains=46)


# ---------------------------------------------------------------- 86 the witch: stirs whatever is at hand, and giggles

BREW = ((0, 90, 10, 80, 0), (.14, 112, 22, 100, .85), (.36, 176, 44, 150, 1), (.6, 232, 96, 200, 1), (.82, 255, 176, 230, 1), (1, 255, 250, 240, 1))


def bubbles(u, v, heat, spots):
    """Bubbles laid over a picture: a rim of light, a darker heart and a glint."""
    for x, y, size in spots:
        d = np.hypot(u - x, v - y) / size
        heat = np.where(d < 1, np.where(d > .74, .86, .46), heat)
        heat = np.where(np.hypot(u - x + size * .34, v - y + size * .34) < size * .24, 1, heat)
    return heat


def grzyby_chlust():
    """A spoonful of brew on its way: a fat drop with drops around it."""
    n = 64
    u, v = grid(n)
    a, r = np.arctan2(v, u), np.hypot(u * 1.02, v * 1.12)
    edge = .58 + .1 * np.sin(a * 5 + 1) + .06 * np.sin(a * 3)
    heat = np.where(r < edge, .74 - .34 * soft(u + v, -.5, .8), 0)
    heat = np.where((r < edge) & (r > edge - .09), .28, heat)
    for x, y, size in ((-.82, .1, .12), (.78, -.42, .14), (.62, .7, .11), (-.52, -.74, .13), (-.7, .62, .09), (.1, -.9, .08)):
        heat = np.maximum(heat, np.where(np.hypot(u - x, v - y) < size, .7 - .3 * soft(np.hypot(u - x, v - y), size * .5, size), 0))
    return paint(bubbles(u, v, heat, ((-.2, -.16, .19), (.22, .1, .14), (-.06, .3, .1), (.24, -.26, .08))), BREW)


def grzyby_plama():
    """What she spilled: it boils on the ground."""
    n = 64
    u, v = grid(n)
    a, r = np.arctan2(v, u), np.hypot(u, v)
    edge = .74 + .1 * np.sin(a * 3 + 1.2) + .08 * np.sin(a * 7) + .04 * np.sin(a * 11 + 2)
    heat = np.where(r < edge, .52 - .14 * soft(r, 0, edge) + .12 * (np.sin(r * 17 - a) > .55), 0)
    heat = np.where((r < edge) & (r > edge - .1), .24, heat)
    heat = np.where((r < edge - .1) & (r > edge - .16), .78, heat)
    return paint(bubbles(u, v, heat, ((-.32, -.22, .17), (.3, -.3, .12), (.1, .24, .2), (-.42, .3, .1), (.5, .18, .09), (.0, -.52, .09))), BREW)


def grzyby_babel():
    n = 32
    u, v = grid(n)
    r = np.hypot(u, v)
    heat = np.where(r < .86, np.where(r > .66, .8, .3), 0)
    heat = np.where((r < .6) & (r > .42) & (u < -.05) & (v < -.05), 1, heat)
    return paint(np.where(np.hypot(u - .34, v - .36) < .13, .9, heat), WHITE)


def flask(patch, light):
    """A potion: a round flask with a cork, the brew in it glows."""
    out = disc(3, 5, 3.6, 13) + disc(4.6, 9.4, 5.2, patch, glow=True, texture="k") + disc(9.2, 11, 3.8, 13) + disc(10.8, 14, 1.7, 13) + disc(13.6, 14.6, 2.4, 13) + disc(14.4, 16.4, 1.5, 11)
    return out + [box((4, 6.4, 12.7), (6, 9, 13.5), 15), box((9.4, 5.2, 12.7), (10.8, 6.4, 13.4), light, glow=True, texture="k"), box((12.7, 7, 6), (13.4, 8.6, 7.6), light, glow=True, texture="k")]


def cauldron():
    """Her pot, large enough for a crowd: iron, two rings to carry it, and what boils in it glows."""
    out = disc(8, 10, 10, 7) + disc(9.6, 13, 12.6, 7) + disc(12.6, 18.4, 13.8, 8) + disc(18, 20, 12.8, 7)
    for k in range(12):  # the rim is a ring, so that one sees the brew
        a = TURN * k / 12
        x, z = 8 + math.cos(a) * 13.2, 8 + math.sin(a) * 13.2
        out.append(box((x - 3.6, 19.6, z - 1.5), (x + 3.6, 22.6 + .02 * (k % 2), z + 1.5), 8 if k % 2 else 7, ("y", round(90 - math.degrees(a), 2)), origin=(round(x, 3), 8, round(z, 3))))
    out += disc(19.8, 20.8, 12.4, 14, glow=True, texture="k")
    for x, z, r in ((3, 5, 2), (12.6, 11.4, 2.4), (6.4, 13.6, 1.5), (13.4, 3.4, 1.6), (-1.4, 10, 1.4)):
        out.append(box((x - r, 20.4, z - r), (x + r, 21 + r * .5, z + r), 5, glow=True, texture="k"))
    for side in (-1, 1):  # two handles, and below them on the front her sign
        x = 8 + side * 15
        out += [box((x - 1, 13.6, 5.4), (x + 1, 18, 7), 5), box((x - 1, 13.6, 9), (x + 1, 18, 10.6), 5), box((x - 1, 12.4, 5.4), (x + 1, 14, 10.6), 5)]
    return out + [box((3.6, 14.6, 21.4), (12.4, 17.6, 22.2), 0, texture="k"), box((5, 17.2, 21.4), (11, 18.8, 22.2), 0, texture="k"), box((6.8, 11.6, 21.4), (9.2, 14.8, 22.2), 3, texture="k"),
                  box((5, 15.6, 21.9), (6.4, 17, 22.6), 3, texture="k"), box((9.2, 16.2, 21.9), (10.8, 17.8, 22.6), 3, texture="k")]


def spoon():
    """The spoon that stirs on its own; its bowl is at the bottom."""
    return [box((7.2, 4, 7.2), (8.8, 31, 8.8), 9), box((6.9, 28, 6.9), (9.1, 32, 9.1), 10), box((5, -3, 6.6), (11, 5, 9.4), 9), box((5.8, -2.2, 9.2), (10.2, 4.2, 10), 11), box((6, -4, 6.8), (10, -2.6, 9.2), 10)]


def laugher():
    """What comes out of the pot: a toadstool that has seen the enemies and cannot stop laughing."""
    out = disc(8, 11, 6.6, 4) + disc(10.6, 21, 5.6, 3) + dome(20, 13, 11.6, 0, 2, 4.4, gills=5)
    face = [box((3.8, 16.4, 13.2), (6.6, 17.5, 14.1), 15), box((9.4, 16.4, 13.2), (12.2, 17.5, 14.1), 15), box((3.8, 15.6, 13.2), (4.7, 16.6, 14.1), 15), box((5.8, 15.6, 13.2), (6.6, 16.6, 14.1), 15),
            box((9.4, 15.6, 13.2), (10.2, 16.6, 14.1), 15), box((11.3, 15.6, 13.2), (12.2, 16.6, 14.1), 15),  # eyes shut with laughter
            box((4.8, 11, 13.2), (11.2, 14.6, 14), 15), box((5.2, 13.6, 13.4), (10.8, 14.5, 14.3), 3), box((6.2, 11.1, 13.4), (9.8, 12.4, 14.3), 14),
            box((2.6, 13.6, 12.6), (4.2, 14.8, 13.8), 14), box((11.8, 13.6, 12.6), (13.4, 14.8, 13.8), 14)]
    return out + face


# ---------------------------------------------------------------- 87 the keeper: lays his hand on the ground, and the ground answers

def roots(x, z, y0, y1, r, seed, patch=2):
    """Strands that wind up from the ground: the arm of whatever comes out of it."""
    out = []
    steps = max(2, round((y1 - y0) / 2.4))
    for k in range(steps):
        y = y0 + (y1 - y0) * k / steps
        for j in range(4):
            a = math.radians(90 * j + 26 * k + seed)
            cx, cz = x + math.cos(a) * r * .56, z + math.sin(a) * r * .56
            w = r * .5
            out.append(box((cx - w, y, cz - w), (cx + w, y + (y1 - y0) / steps + .5, cz + w), (patch, 3, patch, 1)[j]))
    return out


def fist():
    """A fist of mycelium that comes out of the ground, its knuckles on top; moss and a toadstool grow on it."""
    out = roots(8, 8, 8, 20, 5, 10) + [box((1.6, 19, 3), (14.4, 29, 13), 2), box((2.4, 28.6, 3.8), (13.6, 30, 12.2), 3)]
    for k in range(4):  # the fingers, bent to the front
        x = 1.8 + 3.15 * k
        out += [box((x, 23.4, 12.4), (x + 2.8, 30.6 - .5 * abs(k - 1), 16.2), 2), box((x + .2, 20, 12.6), (x + 2.6, 23.8, 15.4), 3), box((x + .1, 29.4 - .5 * abs(k - 1), 6), (x + 2.7, 31.2 - .5 * abs(k - 1), 13.2), 2)]
    out += [box((-.8, 20.6, 8), (2.2, 24.6, 15.4), 3), box((.6, 21, 14.6), (7, 24.2, 17.4), 2)]  # the thumb across them
    out += [box((9.4, 29.4, 2.6), (14.8, 31, 7), 0), box((1, 24, 2.4), (6, 29.8, 3.6), 0), box((12.6, 20, 3), (15, 25, 8), 1)]
    return out + [box((11, 30.8, 4), (12.2, 33 - 1.2, 5.2), 3, texture="k"), box((9.8, 31, 2.8), (13.4, 31.9, 6.4), 0, texture="k")]


def hand():
    """An open hand of mycelium, the right one, its palm to the left (-x): it closes from the side."""
    out = roots(10.6, 8, 8, 15, 4.6, 40) + [box((8.4, 13.2, 1.6), (13, 24.2, 14.4), 2), box((7.8, 14.2, 3), (8.8, 22.2, 13), 3)]
    for k in range(4):
        z = 1.4 + 3.4 * k
        tall = (4.6, 5.8, 5.4, 4)[k]
        out += [box((8.6, 23.6, z), (12.4, 24 + tall, z + 2.9), 2), box((5.2, 22.8 + tall, z + .1), (10.6, 25.4 + tall, z + 2.7), 3), box((3.6, 20.6 + tall, z + .3), (6.4, 24.2 + tall, z + 2.5), 2)]
    out += [box((4.4, 15.6, 14), (10.6, 19.2, 17.4), 2), box((2, 16.4, 14.6), (5, 21.6, 17.2), 3)]  # the thumb
    return out + [box((12.4, 15.2, 3), (13.8, 21.2, 10), 0), box((12.6, 21.2, 6), (13.6, 24.6, 12.6), 1), box((13.4, 17.8, 10), (15.2, 19, 11.2), 3, texture="k"), box((14.8, 16.4, 8.8), (16, 20.4, 12.4), 0, texture="k")]


def tower():
    """The mushroom of the whole cave: a stem like a tree and a cap like a roof. It is squeezed and stretched to its height."""
    out = disc(8, 10, 6.4, 1) + disc(9.6, 24, 4.4, 2)
    for k in range(6):
        a = TURN * k / 6 + .3
        out.append(box((8 + math.cos(a) * 4.2 - 1, 8, 8 + math.sin(a) * 4.2 - 1), (8 + math.cos(a) * 4.2 + 1, 23, 8 + math.sin(a) * 4.2 + 1), 3 if k % 2 else 2))
    return out + disc(21, 22, 6, 2) + disc(23.4, 24.6, 13, 2) + disc(24.2, 26.6, 15.4, 0) + disc(26.4, 28.6, 13.4, 0) + disc(28.4, 30.2, 10, 1) + disc(30, 31.4, 5.6, 0) + [
        box((-6, 24.6, 4), (-5, 26.4, 8), 6, glow=True), box((9, 24.6, 23), (13, 26.2, 24), 6, glow=True), box((2, 25, 23), (5, 26.4, 23.8), 6, glow=True), box((22.6, 24.8, 9), (23.8, 26.4, 12.4), 6, glow=True),
        box((3, 28.4, 18), (6.4, 29.4, 21.6), 6, glow=True), box((12, 30, 8), (14.6, 31, 11), 6, glow=True)]


def grzyby_korzenie():
    """Roots that run through the ground around his blow, moss between them."""
    n = 64
    u, v = grid(n)
    rng = random.Random(12)
    shade, line = np.zeros((n, n)), np.zeros((n, n))

    def draw(d, at, unit):
        for k in range(9):
            a, x, y, wide = TURN * (k + rng.uniform(-.25, .25)) / 9, 0.0, 0.0, .1
            for j in range(7):
                a += rng.uniform(-.42, .42)
                p, q = x + math.cos(a) * .135, y + math.sin(a) * .135
                d.line([at(x, y), at(p, q)], fill=255, width=max(2, int(wide * unit)))
                if j in (2, 4):
                    b = a + rng.choice((-.8, .8))
                    d.line([at(p, q), at(p + math.cos(b) * .2, q + math.sin(b) * .2)], fill=255, width=max(2, int(wide * .6 * unit)))
                x, y, wide = p, q, wide * .82
    line = pen(n, draw)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    moss = soft(.84 + .1 * np.sin(a * 5) + .06 * np.sin(a * 9 + 1) - r, 0, .06) * (fbm((n, n), (9, 9), 8) > .38)
    out = tone(moss, (74, 112, 50), .8)
    out[..., :3] = np.where((noise((n, n), (15, 15), 3) > .6)[..., None], np.array((112, 158, 66)) / 255, out[..., :3])
    edge = np.clip(blur(line, 1.1) * 2.2, 0, 1)
    return over(tone((line > .5) * 1.0, (226, 240, 204)), over(tone((edge > .4) * 1.0, (52, 66, 40), .9), out))


# ---------------------------------------------------------------- 88 the tinkerer: goggles, a bow, and no two arrows alike

def arrow(cap, light, **how):
    """An arrow with a toadstool instead of a point. It stands upright; `rot: [0, -90, 0]` lays it on its way."""
    out = [box((7.2, -11, 7.2), (8.8, 19, 8.8), 11), box((6.2, 16, 6.2), (9.8, 21.4, 9.8), 15), box((6.7, 13.6, 6.7), (9.3, 15, 9.3), 4)]
    for y0, y1, r in ((20.6, 23.6, 6.4), (23.4, 26.4, 5.4), (26.2, 28.4, 3.4)):
        out += disc(y0, y1, r, cap, **how)
    out += spots(22.6, 6.3, 2.4, 15, shift=1.6) + spots(25.4, 5.2, 1.6, 15, shift=-1.4) + [box((6.8, 28.2, 6.8), (9.2, 28.9, 9.2), light)]
    for k, patch in enumerate((14, 13, 14, 13)):  # the feathers in her colours
        out.append(box((7.7, -12, 8.6), (8.3, -4 + .01 * k, 12.4), patch, ("y", 90 * k + .01)))
    return out


PUFF_RED = ((0, 120, 20, 30, 0), (.12, 132, 26, 40, .9), (.36, 178, 40, 48, 1), (.6, 226, 72, 66, 1), (.82, 250, 124, 104, 1), (1, 255, 190, 166, 1))
PUFF_CREAM = ((0, 150, 122, 96, 0), (.12, 164, 136, 106, .9), (.36, 208, 182, 146, 1), (.6, 240, 222, 188, 1), (.82, 255, 244, 220, 1), (1, 255, 255, 246, 1))


def grzyby_puf():
    """The surprise: a puff in the shape of a toadstool, and it is just as surprised itself."""
    n = 64
    stem = billow(n, [(-.2, .8, .17), (.2, .8, .17), (0, .8, .2), (-.17, .24, .2), (.17, .24, .2), (-.13, .5, .24), (.13, .5, .24), (0, .42, .3)], 21, PUFF_CREAM, .08)
    cap = billow(n, [(-.72, .02, .2), (.72, .02, .2), (-.4, .06, .22), (.4, .06, .22), (0, .07, .24), (-.56, -.2, .27), (.56, -.2, .27), (-.3, -.42, .32), (.3, -.42, .32), (0, -.56, .32), (0, -.2, .4)], 9, PUFF_RED, .1)
    spots_ = billow(n, [(-.46, -.18, .13), (.44, -.24, .14), (.02, -.46, .17), (-.1, -.02, .1), (.76, -.02, .08), (-.76, .02, .07)], 5, PUFF_CREAM, 0)

    face, shine = np.zeros((n, n)), np.zeros((n, n))
    for x in (25, 36):  # eyes wide open, then the mouth
        face[40:46, x:x + 3] = face[41:45, x - 1:x + 4] = 1
        shine[41:43, x:x + 2] = 1
    face[49:54, 31:33] = face[50:53, 30:34] = 1
    return over(tone(shine, (255, 255, 255)), over(tone(face, (70, 36, 34)), over(over(spots_, cap), stem)))


def firework(cap, spot, stem):
    """A firework that bursts into a toadstool: every spark on its outline has flown there from the middle."""
    n = 96
    u, v = grid(n)
    rng = random.Random(4)
    sparks = {cap: [], spot: [], stem: []}
    for k in range(19):  # the cap, an arch of sparks and a second one inside it
        a = math.pi * k / 18
        sparks[cap].append((math.cos(a) * .9, .06 - math.sin(a) * .92, .062))
        if 0 < k < 18 and k % 2:
            sparks[cap].append((math.cos(a) * .58, -.02 - math.sin(a) * .56, .046))
    for k in range(9):  # its rim, and under it the stem
        sparks[cap].append((-.78 + 1.56 * k / 8, .1 + .05 * math.sin(math.pi * k / 8), .05))
    sparks[spot] += [(-.42, -.24, .115), (.02, -.6, .12), (.45, -.3, .11), (0, -.18, .085), (-.66, -.02, .07), (.68, -.04, .07)]
    for k in range(5):
        y = .28 + .155 * k
        sparks[stem] += [(-.2 - .05 * (k / 4) ** 2, y, .048), (.2 + .05 * (k / 4) ** 2, y, .048)]
    sparks[stem] += [(-.1, .93, .045), (.1, .93, .045), (0, .5, .04), (0, .72, .036)]
    out = None
    for ramp, points in sparks.items():
        heat = np.zeros((n, n))
        for x, y, size in points:
            x, y = x + rng.uniform(-.012, .012), y + rng.uniform(-.012, .012)
            dx, dy = x, y - .1
            far = max(.01, math.hypot(dx, dy))
            s = np.clip((u * dx + (v - .1) * dy) / far ** 2, 0, 1)
            off = np.abs(-u * dy + (v - .1) * dx) / far
            tail = np.where((s > .62) & (s < 1) & (off < size * .42 * (s - .5) * 2), .3 + .42 * (s - .62) / .38, 0)
            d = np.hypot(u - x, v - y) / size
            star_ = np.where((np.minimum(np.abs(u - x), np.abs(v - y)) < size * .22) & (d < 1.75), .8, 0) if size < .08 else 0
            heat = np.maximum(heat, np.maximum(np.maximum(tail, star_), np.where(d < 1, 1.06 - .3 * d ** 2, 0)))
        layer = paint(np.clip(heat, 0, 1), ramp)
        out = layer if out is None else over(layer, out)
    return out


RED_SPARKS = ((0, 120, 10, 20, 0), (.14, 140, 14, 26, .7), (.36, 206, 30, 40, .95), (.6, 250, 74, 62, 1), (.84, 255, 150, 110, 1), (1, 255, 226, 190, 1))
CREAM_SPARKS = ((0, 150, 110, 60, 0), (.14, 170, 128, 74, .7), (.36, 226, 184, 116, .95), (.6, 252, 228, 170, 1), (.84, 255, 246, 214, 1), (1, 255, 255, 250, 1))
WHITE_SPARKS = ((0, 160, 160, 170, 0), (.14, 190, 190, 200, .7), (.36, 230, 230, 236, .95), (.6, 250, 250, 252, 1), (1, 255, 255, 255, 1))


def balloon():
    """A toadstool blown up like a balloon. Its ropes hold on to whatever stands below, and it has been mended before."""
    out = disc(3, 8, 3.4, 4) + disc(7.6, 12.4, 5, 3) + disc(11.8, 13.2, 10.6, 5)
    for y0, y1, r, patch in ((12.8, 16.6, 12.8, 0), (16.4, 21.4, 13.6, 0), (21.2, 25.2, 12, 0), (25, 28.2, 9, 2), (28, 30.4, 5, 2)):
        out += disc(y0, y1, r, patch)
    out += spots(18.6, 13.5, 5.4, shift=3) + spots(23.4, 11.9, 3.8, shift=-4) + [box((5.6, 30, 5.8), (10.2, 31, 10), 3)]
    # the patch she sewed on, and the tap at the bottom
    out += [box((8.4, 13.6, 20.9), (13.4, 17.8, 21.3), 12), box((10.6, 14, 21.2), (11.2, 17.4, 21.6), 3), box((8.8, 15.4, 21.2), (13, 16, 21.6), 3), box((6.4, 1.6, 6.4), (9.6, 3.4, 9.6), 9), box((9, 1.8, 7.2), (12, 3, 8.8), 9)]
    for x, z in ((-1, 8), (17, 8), (8, -1), (8, 17)):  # ropes with hooks
        out += [box((x - .5, -4, z - .5), (x + .5, 12.6, z + .5), 8), box((x - 1.1, -6, z - 1.1), (x + 1.1, -3.6, z + 1.1), 15)]
        dx, dz = (8 - x) * .16, (8 - z) * .16
        out.append(box((min(x, x + dx) - .6, -7.2, min(z, z + dz) - .6), (max(x, x + dx) + .6, -5.8, max(z, z + dz) + .6), 15))
    return out


def scrap():
    """What is left of it: a piece of red rubber with a white spot."""
    return [box((3.4, 7, 4.6), (12.4, 8.6, 11.4), 0), box((5, 7.1, 3), (10.8, 8.5, 13), 0), box((6, 8.4, 6.2), (9.8, 9.2, 9.8), 3), box((11.8, 6.4, 6), (14, 7.8, 9.4), 1)]


def pump():
    """The pump she blows it up with."""
    return [box((1, 8, 3.6), (15, 9.4, 12.4), 7), box((0, 8, 6.4), (16, 9, 9.6), 8)] + disc(9.2, 11, 3.8, 4) + disc(10.8, 19, 3.1, 13) + disc(18.8, 20.2, 3.7, 4) + [box((6.9, 11.4, 2.6), (9.1, 13.6, 5.6), 8)]


def plunger():
    """Its handle; pushing it down is a matter of `scale`."""
    return [box((7.2, 8, 7.2), (8.8, 28, 8.8), 8), box((1.4, 27, 6.8), (14.6, 29.8, 9.2), 9), box((.6, 26.8, 6.6), (3, 30, 9.4), 14), box((13, 26.8, 6.6), (15.4, 30, 9.4), 14)]


def hose():
    """The hose from the pump to the balloon, for a `beam`: ribs all along."""
    return [box((7.1, 7.1, 0), (8.9, 8.9, 16), 14)] + [box((6.6, 6.6, 1 + 4 * k), (9.4, 9.4, 2.6 + 4 * k), 7) for k in range(4)]


def crate():
    """Her crate of fireworks without its lid: boards, iron corners and the warning she painted herself."""
    out = [box((-4, 8, 0), (20, 9.4, 16), 10)]
    for k, patch in enumerate((9, 11, 9)):
        y = 8.6 + 3.7 * k
        out += [box((-4, y, 14.6 + .1 * k), (20, y + 3.5, 16), patch), box((-4, y, 0), (20, y + 3.5, 1.4 - .1 * k), patch), box((-4 + .02 * k, y, 1), (-2.6, y + 3.5, 15), patch), box((18.6, y, 1), (20 - .02 * k, y + 3.5, 15), patch)]
    for x in (-4.6, 17.8):
        out += [box((x, 8, 15.2), (x + 2.8, 20.2, 16.7), 7), box((x, 8, -.7), (x + 2.8, 20.2, .8), 7)]
    out += [box((3.4, 13.6, 15.8), (12.6, 16.4, 16.8), 0, texture="k"), box((5, 16.2, 15.8), (11, 18.2, 16.8), 0, texture="k"), box((6.6, 9.8, 15.8), (9.4, 13.8, 16.7), 3, texture="k"),
            box((4.8, 14.4, 16.6), (6.4, 15.8, 17.1), 15), box((9.2, 15, 16.6), (10.8, 16.6, 17.1), 15), box((7, 16.4, 16.6), (8.2, 17.6, 17.1), 15)]
    return out + [box((-2.4, 9.2, 1.6), (18.4, 13, 14.4), 5)]  # straw


def lid():
    """The lid of the crate, which is not needed any more."""
    return [box((-4, 7, 0), (20, 8.4, 5), 9), box((-4, 7.1, 5.2), (20, 8.5, 10.6), 11), box((-4, 7, 10.8), (20, 8.4, 16), 9), box((-1, 8.2, -.4), (1.6, 9.2, 16.4), 7), box((14.4, 8.2, -.4), (17, 9.2, 16.4), 7)]


def rocket(cap, **how):
    """A firework with a toadstool for a head; it stands upright, its fire below."""
    out = [box((7.4, -14, 11), (8.6, 12, 12), 11)] + disc(2, 7, 3.6, 15) + disc(6.8, 9.4, 3.7, 14) + disc(9.2, 14, 3.6, 15) + disc(13.8, 16, 3.7, 14)
    for y0, y1, r in ((15.8, 19.4, 7), (19.2, 22.4, 6), (22.2, 24.8, 3.8)):
        out += disc(y0, y1, r, cap, **how)
    out += spots(17.8, 6.9, 2.8, 15, shift=1.8) + spots(21.2, 5.8, 1.8, 15, shift=-1.4) + [box((6.6, 24.6, 6.6), (9.4, 25.4, 9.4), 15)]
    return out + [box((6.2, -1.6, 6.2), (9.8, 2.2, 9.8), 6, glow=True), box((6.9, -5.6, 6.9), (9.1, -1.4, 9.1), 12, glow=True), box((7.5, -9, 7.5), (8.5, -5.4, 8.5), 14, glow=True)]


# ---------------------------------------------------------------- 89 the king of the boletes: taps with his staff, and his court does the rest

def knight():
    """A bolete in armour, his front to +z: the cap is his helmet, and his lance is longer than he is. Drawn left-handed, used mirrored."""
    out = [box((4.4, 7, 5.6), (7.4, 11, 10.8), 7), box((8.6, 7, 5.6), (11.6, 11, 10.8), 7), box((4.2, 7, 9.6), (7.6, 8.6, 12.4), 8), box((8.4, 7, 9.6), (11.8, 8.6, 12.4), 8)]
    out += disc(10, 14.4, 5.4, 4, texture="k") + disc(14, 19, 4.6, 3, texture="k") + [box((3.8, 11, 11.2), (12.2, 17.6, 13.4), 8), box((5.2, 14.4, 13.2), (10.8, 15.8, 13.9), 4), box((6.2, 15.6, 13.2), (9.8, 16.8, 13.9), 4), box((7.2, 12, 13.2), (8.8, 14.6, 13.9), 4)]
    out += disc(18.4, 22.8, 4.8, 8) + [box((4, 19.6, 12), (12, 21.8, 13.6), 7), box((5, 20.2, 13.4), (6.8, 21.4, 14), 12, glow=True), box((9.2, 20.2, 13.4), (11, 21.4, 14), 12, glow=True), box((7.4, 17.8, 12.6), (8.6, 22.6, 14.2), 8)]
    out += disc(22, 23, 7.4, 9, texture="k") + disc(22.8, 25.4, 8.6, 7, texture="k") + disc(25.2, 27.4, 7, 6, texture="k") + disc(27.2, 28.6, 4.2, 6, texture="k")
    out += [box((7.3, 27, 1.6), (8.7, 31.4, 8), 0, texture="k"), box((7.3, 25, -.6), (8.7, 29.6, 2.4), 0, texture="k")]  # the crest
    out += [box((-1.2, 14, 6), (3.2, 17.4, 9.6), 8), box((-3.4, 9.6, 10), (4, 18, 11.6), 0, texture="k"), box((-2.6, 13.4, 11.2), (3.2, 15.2, 12.2), 4), box((-1.5, 15, 11.2), (2.1, 16.6, 12.2), 4), box((-.6, 10.4, 11.2), (1.2, 13.6, 12.2), 4), box((-2, 7.6, 10), (2.6, 9.8, 11.6), 0, texture="k")]
    out += [box((12.6, 14, 6), (16.4, 17.4, 12), 8)]
    return out + [box((14, 13.8, -4), (15.6, 15.4, 24), 9), box((13.4, 13.2, 23.6), (16.2, 16, 27), 8), box((14.1, 13.9, 26.8), (15.5, 15.3, 31.8), 15), box((12.6, 12.4, 12), (17, 16.8, 13.8), 4),
                  box((14.4, 15.2, 18.4), (15.2, 20, 23.4), 0, texture="k"), box((14.4, 16.4, 16), (15.2, 18.8, 18.6), 0, texture="k")]


def crown():
    """His crown, wide enough for a crowd: a band with gems, and on every point a small bolete."""
    out = []
    for k in range(12):
        a = TURN * k / 12
        x, z = 8 + math.cos(a) * 14, 8 + math.sin(a) * 14
        how = dict(turn=("y", round(90 - math.degrees(a), 2)), origin=(round(x, 3), 8, round(z, 3)))
        e = .02 * (k % 2)
        out += [box((x - 3.9, 8, z - 1.2), (x + 3.9, 10 + e, z + 1.6), 5, **how), box((x - 3.8, 9.8, z - 1), (x + 3.8, 15 + e, z + 1), 4, **how), box((x - 3.9, 14.8, z - 1.3), (x + 3.9, 16.4 + e, z + 1.5), 5, **how)]
        if k % 2:
            out += [box((x - 1.5, 10.8, z + .8), (x + 1.5, 14, z + 2), 0, texture="k", glow=True, **how), box((x - 1.5, 16.2, z - .8), (x + 1.5, 18.6, z + .8), 4, **how)]
        else:
            out += [box((x - 2.6, 16.2, z - .9), (x + 2.6, 19.4, z + .9), 4, **how), box((x - 1.6, 19.2, z - .8), (x + 1.6, 23, z + .8), 4, **how), box((x - 1, 22.8, z - .7), (x + 1, 25, z + .7), 3, texture="k", **how),
                    box((x - 2.4, 24.8, z - 1.9), (x + 2.4, 27, z + 1.9), 6, texture="k", **how), box((x - 1.4, 26.8, z - 1.2), (x + 1.4, 28, z + 1.2), 8, texture="k", **how), box((x - 1, 11.4, z + .8), (x + 1, 13.4, z + 1.7), 13, glow=True, **how)]
    return out


def throne():
    """A bolete as large as a house, cut into a throne: he sits in it with his face to the player (+z)."""
    k = dict(texture="k")
    out = disc(8, 9.6, 14.6, 4, z=7, **k) + disc(9.4, 11, 13.2, 3, z=7, **k)  # the foot of the bolete
    out += [box((-1.4, 10.8, -4), (17.4, 12.6, 14), 3, **k), box((-1.8, 12.2, -3), (17.8, 13.2, 14.6), 4), box((.4, 13, -2), (15.6, 14, 13.8), 0, **k), box((2, 9, 14), (14, 12.8, 15.4), 0, **k), box((3.2, 9.8, 15.2), (12.8, 10.8, 16), 4)]
    out += [box((-2.6, 12, -8), (18.6, 24.4, -4), 3, **k), box((-.6, 13.6, -4.2), (16.6, 23.4, -3.4), 1, **k), box((.6, 14.4, -3.6), (15.4, 22.8, -2.8), 0, **k)]  # the back and its cushion
    out += [box((4.6, 18.2, -3), (11.4, 20, -2.2), 4), box((6, 19.8, -3), (10, 21.4, -2.2), 4), box((7, 15.4, -3), (9, 18.4, -2.2), 4)]
    for x in (-5.4, 17):  # arms, each a bolete lying on its side
        out += [box((x, 11, -5), (x + 4.4, 16.6, 11.6), 4, **k), box((x - .5, 16.2, -5), (x + 4.9, 17.6, 12.2), 4), box((x - 1.3, 12.4, 11.2), (x + 5.7, 18.6, 14.2), 6, **k), box((x - .3, 13.4, 14), (x + 4.7, 17.6, 15.8), 8, **k)]
        out += [box((x + .6, 17, -8), (x + 3.8, 24, -4.6), 4)]
    out += disc(23.2, 24.4, 13.4, 9, z=0, **k) + disc(24.2, 26.6, 15, 7, z=0, **k) + disc(26.4, 28.4, 12.8, 6, z=0, **k) + disc(28.2, 29.6, 9, 8, z=0, **k)
    for x, y, z, tall in ((-2.2, 25, 11.4, 28.4), (2.4, 25, 13.6, 30), (6.7, 25, 13.8, 31.8), (11, 25, 13.6, 30), (15.6, 25, 11.4, 28.4)):  # golden points along the brim
        out += [box((x, y, z), (x + 2.6, tall - 1.4, z + 1.8), 4), box((x + .6, tall - 1.6, z + .2), (x + 2, tall, z + 1.6), 4), box((x + .5, y + .6, z + 1.6), (x + 2.1, y + 2.2, z + 2.3), 0, glow=True, **k)]
    return out + [box((-1.6, 24.6, 13.4), (17.6, 25.6, 15), 5)]


def grzyby_pieczec():
    """The royal seal: red wax, pressed flat, with a crowned bolete in it."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    edge = .88 + .045 * np.sin(a * 5 + .6) + .03 * np.sin(a * 9 + 2)
    wax = (r < edge) * 1.0
    lit = np.clip(.5 + .5 * (-u - v) * .7, 0, 1)
    rgb = np.stack([np.full((n, n), c / 255) for c in (206, 40, 46)], -1)
    rim = (r > .68) & (r < edge)
    rgb = np.where(rim[..., None], np.where((np.floor(bands(lit, 3) * 3) > 1)[..., None], np.array((238, 84, 74)) / 255, np.array((168, 24, 42)) / 255), rgb)
    rgb = np.where((((r > .64) & (r < .7)) | (r > edge - .055))[..., None], np.array((122, 16, 38)) / 255, rgb)
    out = np.dstack([rgb, wax * .96])

    def mark(d, at, unit):
        d.pieslice([at(-.42, -.24), at(.42, .44)], 180, 360, fill=255)
        d.rounded_rectangle([at(-.46, .06), at(.46, .17)], radius=int(.05 * unit), fill=255)
        d.polygon([at(-.15, .16), at(.15, .16), at(.21, .5), at(-.21, .5)], fill=255)
        d.polygon([at(-.3, -.22), at(-.36, -.5), at(-.17, -.36), at(0, -.58), at(.17, -.36), at(.36, -.5), at(.3, -.22)], fill=255)

    shape = pen(n, mark)
    dark = np.clip(np.roll(np.roll(shape, 1, 0), 1, 1) * 1.0, 0, 1)
    return over(tone((shape > .5) * 1.0, (255, 214, 104)), over(tone((dark > .5) * 1.0, (110, 14, 34), .9), out))


PICTURES = {
    "grzyby_kapelusze": (lambda: swatches(CAPS, glow=(12,)), 1, 0),
    "grzyby_rzeczy": (lambda: swatches(THINGS, glow=(6, 12)), 1, 0),
    "grzyby_chmurka": (grzyby_chmurka, 1, 0),
    "grzyby_rozprysk": (grzyby_rozprysk, 1, 0),
    "grzyby_kolo": (grzyby_kolo, 1, 0),
    "grzyby_cien": (grzyby_cien, 1, 0),
    "grzyby_wybuch": (grzyby_wybuch, 1, 0),
    "grzyby_purchawka": (puffball, 1, 0),
    "grzyby_purchawka_pek": (lambda: puffball(True), 1, 0),
    "grzyby_kropka": (grzyby_kropka, 1, 0),
    "grzyby_koniczyna": (grzyby_koniczyna, 1, 0),
    "grzyby_jezyk": (grzyby_jezyk, 1, 0),
    "grzyby_jezyk_koniec": (grzyby_jezyk_koniec, 1, 0),
    "grzyby_kum": (grzyby_kum, 1, 0),
    "grzyby_odcisk": (grzyby_odcisk, 1, 0),
    "grzyby_kapelusz": (grzyby_kapelusz, 1, 0),
    "grzyby_tancerz": (grzyby_tancerz, 2, 4),
    "grzyby_czarci_krag": (grzyby_czarci_krag, 1, 0),
    "grzyby_czub": (grzyby_czub, 1, 0),
    "grzyby_piorko": (grzyby_piorko, 1, 0),
    "grzyby_parasolka": (grzyby_parasolka, 1, 0),
    "grzyby_pieciolinia": (grzyby_pieciolinia, 1, 0),
    "grzyby_stopy": (grzyby_stopy, 1, 0),
    "grzyby_krolik": (grzyby_krolik, 2, 3),
    "grzyby_sluz": (grzyby_sluz, 1, 0),
    "grzyby_tarcza": (grzyby_tarcza, 1, 0),
    "grzyby_muszla": (grzyby_muszla, 8, 1),
    "grzyby_nic": (grzyby_nic, 1, 0),
    "grzyby_grzybnia": (grzyby_grzybnia, 1, 0),
    "grzyby_platek": (grzyby_platek, 1, 0),
    "grzyby_zarodnia": (grzyby_zarodnia, 1, 0),
    "grzyby_pyl_snu": (grzyby_pyl_snu, 1, 0),
    "grzyby_zzz": (grzyby_zzz, 1, 0),
    "grzyby_spirala": (grzyby_spirala, 1, 0),
    "grzyby_chmura_snu": (lambda: dreamer(False), 1, 0),
    "grzyby_chmura_ziewa": (lambda: dreamer(True), 1, 0),
    "grzyby_skrzydla_spia": (lambda: wing(False), 1, 0),
    "grzyby_skrzydla_patrza": (lambda: wing(True), 1, 0),
    "grzyby_pekniete": (grzyby_pekniete, 1, 0),
    "grzyby_sloje": (grzyby_sloje, 1, 0),
    "grzyby_linia": (grzyby_linia, 1, 0),
    "grzyby_znak_1": (lambda: grzyby_znak(1), 1, 0),
    "grzyby_znak_2": (lambda: grzyby_znak(2), 1, 0),
    "grzyby_znak_3": (lambda: grzyby_znak(3), 1, 0),
    "grzyby_chlust": (grzyby_chlust, 1, 0),
    "grzyby_plama": (grzyby_plama, 1, 0),
    "grzyby_babel": (grzyby_babel, 1, 0),
    "grzyby_korzenie": (grzyby_korzenie, 1, 0),
    "grzyby_puf": (grzyby_puf, 1, 0),
    "grzyby_fajerwerk": (lambda: firework(RED_SPARKS, WHITE_SPARKS, CREAM_SPARKS), 1, 0),
    "grzyby_fajerwerk_maly": (lambda: firework(WHITE, WHITE, WHITE), 1, 0),
    "grzyby_pieczec": (grzyby_pieczec, 1, 0),
}


def models():
    made = {}
    # On the ground.
    for name in ("grzyby_kolo", "grzyby_cien", "grzyby_koniczyna", "grzyby_odcisk", "grzyby_kapelusz", "grzyby_czarci_krag", "grzyby_pieciolinia", "grzyby_sluz",
                 "grzyby_tarcza", "grzyby_nic", "grzyby_grzybnia", "grzyby_spirala", "grzyby_sloje", "grzyby_plama",
                 "grzyby_korzenie", "grzyby_pieczec"):
        made[name] = ({"t": name}, flat("t"))
    # Pictures that turn to the viewer.
    for name in ("grzyby_chmurka", "grzyby_rozprysk", "grzyby_kropka", "grzyby_jezyk_koniec", "grzyby_czub", "grzyby_parasolka", "grzyby_stopy", "grzyby_muszla",
                 "grzyby_zarodnia", "grzyby_pyl_snu", "grzyby_zzz", "grzyby_chmura_snu", "grzyby_chmura_ziewa", "grzyby_pekniete",
                 "grzyby_linia", "grzyby_znak_1", "grzyby_znak_2", "grzyby_znak_3", "grzyby_chlust", "grzyby_babel", "grzyby_puf",
                 "grzyby_fajerwerk", "grzyby_fajerwerk_maly"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    # Pictures that stand on the ground.
    for name in ("grzyby_purchawka", "grzyby_purchawka_pek", "grzyby_wybuch", "grzyby_tancerz", "grzyby_krolik", "grzyby_platek"):
        made[name] = ({"t": name}, shining("t", 8), UPRIGHT)
    # What flies or runs along its way.
    made["grzyby_piorko"] = ({"t": "grzyby_piorko"}, crossed("t", .5))

    made["grzyby_kum"] = ({"t": "grzyby_kum"}, strip("t", 1.5, 1), UPRIGHT)
    made["grzyby_jezyk"] = ({"t": "grzyby_jezyk"}, crossed("t", .5))
    for name in ("grzyby_skrzydla_spia", "grzyby_skrzydla_patrza"):
        made[name] = ({"t": name}, pair("t"), UPRIGHT)
    # Boxes.
    for name, boxes in (("grzyby_maly", toadstool()), ("grzyby_gruda", clod()), ("grzyby_kopczyk", molehill()), ("grzyby_trampolina", bouncer()), ("grzyby_biedronka", ladybird()),
                        ("grzyby_beben", drum()), ("grzyby_norka", burrow()), ("grzyby_cylinder", top_hat()), ("grzyby_dom", house()),
                        ("grzyby_swietlik", glowcaps()), ("grzyby_huby", bracket_stump()), ("grzyby_dysk", shelf(6.6, 7.8)), ("grzyby_podbicie", popper()),
                        ("grzyby_wielki_kapelusz", great_hat()), ("grzyby_smieszek", laugher()),
                        ("grzyby_balon", balloon()), ("grzyby_skrawek", scrap())):
        made[name] = ({"s": "grzyby_kapelusze"}, boxes)
    for name, boxes in (("grzyby_kolec", spike()), ("grzyby_worek", sack()), ("grzyby_flaszka_r", flask(14, 5)), ("grzyby_flaszka_t", flask(12, 3)), ("grzyby_flaszka_z", flask(9, 3)),
                        ("grzyby_kociol", cauldron()), ("grzyby_lyzka", spoon()), ("grzyby_piesc", fist()), ("grzyby_dlon_p", hand()), ("grzyby_dlon_l", mirrored(hand())),
                        ("grzyby_wieza", tower()), ("grzyby_strzala", arrow(0, 15, texture="k")), ("grzyby_strzala_klej", arrow(0, 2)), ("grzyby_strzala_dym", arrow(11, 2, texture="k")),
                        ("grzyby_strzala_iskra", arrow(4, 6)), ("grzyby_pompka", pump()), ("grzyby_tlok", plunger()), ("grzyby_waz", hose()), ("grzyby_skrzynka", crate()),
                        ("grzyby_wieko", lid()), ("grzyby_rakieta", rocket(0, texture="k")), ("grzyby_rakieta_z", rocket(4)), ("grzyby_rycerz", mirrored(knight())),
                        ("grzyby_korona", crown()), ("grzyby_tron", throne())):
        made[name] = ({"s": "grzyby_rzeczy", "k": "grzyby_kapelusze"}, boxes)
    return made
