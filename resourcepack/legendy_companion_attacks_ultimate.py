"""Shapes of the ultimate companions of the rainbow egg (165 to 174). See `legendy_companion_attacks.py`.

These ten are the largest and rarest companions, each with a world of its own, so each gets two or three big shapes: things
one could touch are built from boxes in the colours of the companion, light, water and fire are drawn.
"""

import math
import random

import numpy as np

from legendy_attack_kit import (TURN, UPRIGHT, blur, box, cracks, crossed, drawn, face, fbm, flat, grid, halo, noise, over, paint, plane, recolored, shining,
                                soft, standing, strip, swatches, tone)

WHITE, BLACK = (255, 255, 255), (24, 22, 30)


# ---------------------------------------------------------------- brushes of this file

def ramp(*stops):
    """The colours heat runs through, for `paint`: (heat, (red, green, blue, how solid 0..255)), ..."""
    return tuple((at, *colour[:3], colour[3] / 255) for at, colour in stops)


def ball(x, y, z, r, patch, glow=False):
    """A round thing made of three boxes, as the planets and lanterns of the companions are."""
    s = r * .72
    return [box((x - a, y - b, z - c), (x + a, y + b, z + c), patch, glow=glow) for a, b, c in ((r, s, s), (s, r, s), (s, s, r))]


def burst(n, rays, seed, near, far, thin=.03, bead=.05):
    """Heat of a firework: rays of different length that end in a bead."""
    u, v = grid(n)
    rng = random.Random(seed)
    heat = np.zeros((n, n))
    for k in range(rays):
        a = TURN * (k + rng.uniform(-.2, .2)) / rays
        reach = rng.uniform(near, far)
        along, side = u * math.cos(a) + v * math.sin(a), np.abs(v * math.cos(a) - u * math.sin(a))
        s = np.clip(along / reach, 0, 1)
        heat = np.maximum(heat, np.where((along > .06) & (along < reach) & (side < thin * (.4 + s)), .25 + .65 * s, 0))
        x, y = math.cos(a) * reach, math.sin(a) * reach
        heat = np.maximum(heat, np.clip(1.3 - np.hypot(u - x, v - y) / bead, 0, 1))
    return heat


def rays_of(w, h, seed, stripes, phase=0.0):
    """How bright the hanging threads of a curtain of light are, for every column and row."""
    x = np.arange(w) / w
    out = np.zeros((h, w))
    rng = random.Random(seed)
    for _ in range(stripes):
        at, wide, turns = rng.random(), rng.uniform(.02, .07), rng.choice((-1, 1))
        d = np.abs((x - at - turns * phase / stripes * 2 + .5) % 1 - .5)
        out = np.maximum(out, np.clip(1 - d / wide, 0, 1)[None, :] * rng.uniform(.6, 1))
    return out


# ---------------------------------------------------------------- 165 Walgar, the wandering island

DEEP, SEA, SURF, SPRAY, FOAM = (22, 58, 134), (38, 112, 200), (92, 190, 240), (186, 236, 255), (246, 253, 255)


def ultimate_fala():
    """A breaking wave seen from its side, running to the right: the crest curls over and claws at what is before it."""
    crest = [(-.1, -.36), (.04, -.47), (.2, -.53), (.38, -.53), (.55, -.47), (.69, -.35), (.77, -.2), (.79, -.06)]
    return drawn(128, [
        (DEEP, [(-1, .62), (-.84, .45), (-.58, .16), (-.3, -.2), (0, -.45), (.32, -.52), (.62, -.4), (.77, -.12), (.62, -.24), (.44, -.24), (.3, -.08), (.27, .16),
                (.38, .4), (.62, .56), (.86, .62)], "soft"),
        (SEA, [(-.86, .58), (-.52, .24), (-.22, -.12), (.08, -.35), (.38, -.42), (.6, -.32)], (.05, .15)),
        (SURF, [(-.6, .58), (-.28, .22), (-.04, -.1), (.18, -.29), (.42, -.33)], (.03, .08)),
        (SPRAY, [(-.32, .58), (-.08, .28), (.06, .02), (.2, -.17)], (.02, .05)),
        (SURF, [(.02, .58), (.1, .38), (.14, .14), (.2, -.02)], (.02, .05)),
        *((FOAM, [(x, y), (x + .06, y + .1), (x + .02, y + .19)], (.07, .02)) for x, y in ((.44, -.36), (.58, -.3), (.69, -.18), (.76, -.04))),
        *((FOAM, (x, y, .1 - .006 * k, .075 - .004 * k)) for k, (x, y) in enumerate(crest)),
        *((SPRAY, (x, y + .035, .055, .03)) for x, y in crest[1:-1]),
        *((FOAM, (x, y, rx, .055)) for x, y, rx in ((.3, .53, .1), (.48, .56, .13), (.7, .57, .14), (.9, .59, .08), (-.92, .59, .08))),
        *((FOAM, (x, y, r, r)) for x, y, r in ((.86, -.3, .03), (.93, -.14, .022), (.6, -.6, .025), (.9, .06, .026), (.3, -.61, .02)))], h=80, line=.25)


def ultimate_morze(phase=0.0):
    """The sea seen from above: rings of foam that run outwards over deep water."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    wavy = r + .035 * np.sin(a * 7 + phase * TURN) + .05 * (fbm((n, n), (6, 6), 4, phase) - .5)
    water = np.where(wavy < .96, .34 + .22 * fbm((n, n), (9, 9), 7, phase), 0)
    foam = np.zeros((n, n))
    for ring in (.3, .62, .94):
        at = (ring + phase / 3) if ring < .9 else ring - .02
        foam = np.maximum(foam, np.clip(1 - np.abs(wavy - at) / (.035 + .03 * ring), 0, 1) * (.75 + .25 * np.sin(a * 11 + ring * 9)))
    heat = np.maximum(water, foam * np.where(wavy < .99, 1, 0))
    return paint(heat, ramp((0, (*DEEP, 0)), (.2, (*DEEP, 150)), (.42, (*SEA, 190)), (.6, (*SURF, 220)), (.8, (*SPRAY, 240)), (1, (*FOAM, 255))), 8)


def palm(phase):
    """Heat of what shoots up from the ground: a narrow column that opens into a palm of falling streams."""
    w, h = 64, 96
    u, v = plane(w, h)
    up = (1 - v) / 2
    heat = np.where((np.abs(u) < .17 + .07 * up) & (up < .84), 1 - .5 * np.abs(u) / .24, 0)
    for side in (-1, 1):
        for k, (reach, top, drop) in enumerate(((.34, .97, .62), (.62, .9, .42), (.86, .76, .2))):
            x = np.clip(u * side / reach, 0, 1)
            line = .74 + (top - .74) * np.sin(np.minimum(x, .5) * math.pi) - (top - drop) * np.clip(x - .45, 0, 1) ** 1.6 * 2.1
            beads = .72 + .28 * np.sin((x * 9 - phase * 2 + k * .3) * TURN)
            heat = np.maximum(heat, np.where((u * side > 0) & (u * side < reach), np.clip(1.25 - np.abs(up - line) / (.085 - .03 * x), 0, 1) * beads, 0))
    heat *= .8 + .2 * np.sin((up * 5 - phase * 3) * TURN)
    return np.maximum(heat, blur(heat, 2) * .5)


def ultimate_fontanna(phase=0.0):
    """Water from the blow-hole of a whale."""
    return paint(palm(phase), ramp((0, (*SEA, 0)), (.25, (*SEA, 130)), (.5, (*SURF, 210)), (.75, (*SPRAY, 240)), (1, (*FOAM, 255))), 8)


ISLE = ((112, 190, 74), (146, 216, 92), (134, 92, 60), (98, 66, 46), (116, 118, 130), (82, 84, 98), (240, 228, 202), (206, 188, 156),
        (176, 66, 52), (250, 170, 206), (255, 206, 228), (94, 62, 48), (246, 240, 226), (112, 78, 56), (255, 214, 92), (74, 58, 60))


def island():
    """The island the whale carries: grass over earth and rock, a windmill without its sails and a cherry tree in blossom."""
    rock = [box((5.6, -4, 5.4), (10, 0, 10.2), 5), box((3.4, -1, 3.6), (12.6, 3, 12.4), 4), box((1.4, 2, 1.8), (14.6, 6, 14.2), 2), box((2.6, 1, .9), (13, 5, 15.2), 3)]
    grass = [box((.4, 5.6, 1.2), (15.6, 7.6, 14.8), 0), box((1.4, 5.7, .2), (14.4, 7.5, 15.8), 0), box((2, 7.4, 2), (13.6, 8.1, 13.4), 1)]
    drops = [box((x, 3.6, z), (x + 1.6, 5.7, z + 1.4), 0) for x, z in ((.2, 3), (14.4, 8), (4, -.1), (9.6, 14.7), (.3, 10.5))]
    mill = [box((8.4, 8, 5.4), (13.4, 14.6, 10.4), 6), box((8.9, 14.6, 5.9), (12.9, 18, 9.9), 6), box((8.3, 11.2, 5.3), (13.5, 12, 10.5), 7), box((8.2, 18, 5.2), (13.6, 19.8, 10.6), 8),
            box((9.2, 19.8, 6.2), (12.6, 21.4, 9.6), 8), box((10.2, 21.4, 7.2), (11.6, 22.6, 8.6), 14, glow=True), box((10, 8, 5), (11.8, 11, 5.6), 13),
            box((10.2, 13, 5.1), (11.6, 14.4, 5.5), 14, glow=True)]
    tree = [box((3.4, 8, 9), (4.8, 13.4, 10.4), 11), box((1.2, 12.4, 6.6), (7.2, 15.6, 12.8), 9), box((.4, 13.2, 7.6), (8, 15, 11.8), 10), box((2.2, 15.4, 7.6), (6.2, 17.4, 11.8), 10),
            box((2.6, 13, 5.8), (6, 15.2, 13.6), 9)]
    return rock + grass + drops + mill + tree


def mill_sails():
    """The four sails of the windmill, around the middle."""
    made = [box((7, 7, 7.2), (9, 9, 8.8), 14)]
    for turn in range(4):
        made += [box((7.6, 8, 7.7), (8.4, 17.4, 8.3), 13, turn=("z", 90 * turn)), box((8.4, 10, 7.8), (11.2, 17, 8.2), 12, turn=("z", 90 * turn))]
    return made


# ---------------------------------------------------------------- 166 Kairon, the deer of the northern lights

AURORA = ((255, 150, 226), (176, 122, 255), (92, 170, 255), (78, 246, 214), (150, 255, 170))


def aurora(high, bright):
    """Colours of the northern lights: green at the hem, over teal and blue to pink; `high` 0..1 from the hem up."""
    at = np.clip(1 - high, 0, 1) * (len(AURORA) - 1)
    low = np.clip(at.astype(int), 0, len(AURORA) - 2)
    ramp = np.array(AURORA, float) / 255
    mix = ramp[low] * (1 - (at - low))[..., None] + ramp[low + 1] * (at - low)[..., None]
    out = np.zeros((*high.shape, 4))
    lit = np.round(np.clip(bright, 0, 1) * 8) / 8
    out[..., :3] = np.clip(mix * (.62 + .5 * lit[..., None]) + np.clip(lit - .72, 0, 1)[..., None] * 1.1, 0, 1)
    out[..., 3] = np.clip(lit * 1.15, 0, 1) * (lit > .1)
    return out


def ultimate_zorza(phase=0.0):
    """A curtain of northern lights: a bright wavy hem below, threads of light that fade upwards."""
    w, h = 64, 96
    x = np.arange(w) / w
    y = (np.arange(h)[::-1] / h)[:, None]
    hem = .1 + .05 * np.sin(TURN * (x * 2 + phase)) + .025 * np.sin(TURN * (x * 3 - phase))
    up = (y - hem[None, :]) / (.98 - hem[None, :])
    threads = .42 + .58 * rays_of(w, h, 12, 11, phase)
    bright = np.where(up > 0, (1 - np.clip(up, 0, 1)) ** .75 * threads + .7 * np.exp(-(up / .045) ** 2), 0)
    return aurora(np.clip(up, 0, 1), bright)


def ultimate_wstega():
    """A ribbon of the same light that flies: pointed at the head, torn into threads at its tail."""
    w, h = 48, 128
    u, v = plane(w, h)
    along = (1 - v) / 2
    sway = .3 * np.sin(TURN * along * 1.4) * np.clip((1 - along) * 1.6, 0, 1)
    wide = .52 * np.clip((1 - along) / .16, 0, 1) ** .7 * np.clip(along / .5, 0, 1) ** .5
    across = (u - sway) / np.maximum(wide, .02)
    inside = np.abs(across) < 1
    torn = fbm((h, w), (10, 3), 5)
    bright = np.where(inside, (1 - np.abs(across) ** 2.2) * (.55 + .45 * np.clip(along * 1.4, 0, 1)) + .5 * np.exp(-((np.abs(across) - .82) / .1) ** 2), 0)
    bright *= np.where(along < .45, np.where(torn > .5 - along * .5, 1, .25), 1)
    return aurora(np.clip((across + 1) / 2, 0, 1) * .9, bright)


def ultimate_poroze():
    """Antlers of light with a star between them, as wide as the hall: his own, seen from the front."""
    bone, tip = (150, 255, 226), (255, 255, 255)
    half = [((104, 214, 236), [(.07, .62), (.12, .4), (.26, .2), (.36, -.02), (.4, -.28), (.34, -.6)], (.11, .035)),
            ((104, 214, 236), [(.3, .13), (.46, .06), (.62, -.12), (.7, -.4)], (.075, .025)),
            ((104, 214, 236), [(.56, -.04), (.74, -.06), (.88, -.2)], (.055, .02)),
            ((104, 214, 236), [(.38, -.14), (.52, -.3), (.55, -.52)], (.055, .02)),
            ((104, 214, 236), [(.39, -.3), (.26, -.42), (.2, -.62)], (.05, .02)),
            ((104, 214, 236), [(.17, .34), (.3, .36), (.42, .28)], (.05, .02)),
            (bone, [(.08, .6), (.13, .4), (.27, .18), (.36, -.04), (.39, -.28), (.34, -.56)], (.05, .015)),
            (bone, [(.32, .11), (.47, .04), (.62, -.14), (.69, -.38)], (.035, .012)),
            *((tip, (x, y, .032, .032)) for x, y in ((.34, -.6), (.7, -.4), (.88, -.2), (.55, -.52), (.2, -.62), (.42, .28)))]
    antlers = drawn(128, half, h=96, mirror=True, glow=((104, 214, 236), bone, tip), line=None)
    high = np.linspace(1, 0, 96)[:, None] * np.ones((1, 128))
    lit = antlers[..., :3].mean(axis=-1) * antlers[..., 3]
    return halo(np.where(antlers[..., 3:] > 0, aurora(high * .8, np.clip(lit * 1.15, .55, 1)), 0), (92, 226, 236), 3, .6)


def ultimate_polarna():
    """The star over the antlers: eight thin rays, four of them long."""
    n = 64
    u, v = grid(n)
    a, b = np.abs(u), np.abs(v)
    c, d = np.abs(u + v) / math.sqrt(2), np.abs(u - v) / math.sqrt(2)
    heat = np.zeros((n, n))
    for along, side, reach, thin in ((a, b, .97, .07), (b, a, .97, .07), (c, d, .56, .055), (d, c, .56, .055)):
        heat = np.maximum(heat, np.where(side < thin * np.clip(1 - along / reach, 0, 1), 1.1 - .5 * along / reach, 0))
    heat = np.maximum(heat, np.clip(1.3 - np.hypot(u, v) / .2, 0, 1))
    return paint(np.maximum(heat, blur(heat, 3) * .7), ramp((0, (78, 200, 236, 0)), (.2, (92, 190, 255, 110)), (.45, (120, 246, 226, 220)), (.7, (214, 255, 244, 250)), (1, (255, 255, 255, 255))), 9)


FROST = ((96, 214, 226), (128, 246, 214), (150, 160, 255), (214, 150, 255), (226, 252, 255), (255, 255, 255), (72, 150, 220), (178, 255, 220))


def aurora_ice():
    """Ice that has caught the northern lights: a tall prism between two leaning ones, each in another colour."""
    made = []
    for x, z, tall, wide, turn, patch in ((8, 8, 17, 2.3, None, 1), (4.6, 7, 11, 1.7, ("z", 16), 2), (11.6, 9, 12.5, 1.8, ("z", -14), 0), (7.2, 11.6, 8.5, 1.4, ("x", -18), 3),
                                           (9.4, 4.6, 7.5, 1.3, ("x", 20), 7)):
        pin = (x, 0, z)
        made += [box((x - wide, -1, z - wide * .8), (x + wide, tall * .74, z + wide * .8), patch, turn=turn, glow=True, origin=pin),
                 box((x - wide * .62, tall * .74, z - wide * .5), (x + wide * .62, tall * .92, z + wide * .5), 4, turn=turn, glow=True, origin=pin),
                 box((x - wide * .26, tall * .92, z - wide * .2), (x + wide * .26, tall, z + wide * .2), 5, turn=turn, glow=True, origin=pin)]
    return made


def ultimate_szron():
    """What his hooves leave: a frosty hoof print in a ring of light."""
    n = 64
    u, v = grid(n)
    r = np.hypot(u, v)
    heat = np.clip(1 - np.abs(r - .78) / .07, 0, 1) * .7
    for side in (-1, 1):
        d = ((u * side - .2) / .17) ** 2 + ((v + .04 + .12 * (u * side)) / .4) ** 2
        heat = np.maximum(heat, np.where(d < 1, 1 - .35 * d, 0))
    needles = np.where(fbm((n, n), (14, 14), 8) > .56, 1, 0) * np.clip(1 - np.abs(r - .6) / .3, 0, 1) * .5
    return aurora(np.clip(.25 + .3 * v, 0, 1), np.maximum(np.maximum(heat, needles), blur(heat, 3) * .5))


# ---------------------------------------------------------------- 167 Karmelo, the dragon of lanterns

PAPER = ((226, 44, 46), (255, 96, 58), (250, 190, 72), (255, 226, 132), (150, 22, 40), (255, 246, 206), (120, 72, 30), (255, 150, 60),
         (244, 176, 58), (255, 214, 104), (206, 122, 40), (255, 238, 170), (116, 214, 196), (226, 255, 246), (160, 40, 70), (255, 70, 90))
SPARK = ramp((0, (255, 60, 40, 0)), (.2, (226, 40, 60, 140)), (.42, (255, 110, 50, 225)), (.62, (255, 190, 70, 250)), (.82, (255, 240, 170, 255)), (1, (255, 255, 246, 255)))


def lantern(paper=0, light=1):
    """A paper lantern: glowing ribs between two golden caps, with a tassel."""
    made = [box((3.4, 4.6, 3.4), (12.6, 11.4, 12.6), light, glow=True), box((2.4, 5.6, 4.2), (13.6, 10.4, 11.8), paper, glow=True), box((4.2, 5.6, 2.4), (11.8, 10.4, 13.6), paper, glow=True),
            box((4.6, 3.4, 4.6), (11.4, 12.6, 11.4), light, glow=True), box((5, 12.4, 5), (11, 13.8, 11), 2), box((6.6, 13.8, 6.6), (9.4, 14.8, 9.4), 3), box((5, 2.2, 5), (11, 3.6, 11), 2),
            box((7.4, -1.6, 7.4), (8.6, 2.2, 8.6), 4 if paper != 4 else 0), box((7, -.4, 7), (9, .6, 9), 3)]
    return made + [box((x, 5.2, z), (x + .9, 10.8, z + .9), 3, glow=True) for x, z in ((2.2, 7.5), (12.9, 7.5), (7.5, 2.2), (7.5, 12.9))]


def ultimate_fajerwerk():
    """A chrysanthemum firework: golden threads that end in red and white beads, a second, shorter burst inside."""
    heat = np.maximum(burst(96, 22, 3, .74, .96, .022, .05), burst(96, 14, 9, .36, .54, .03, .045))
    u, v = grid(96)
    heat = np.maximum(heat, np.clip(1.2 - np.hypot(u, v) / .16, 0, 1))
    return paint(np.maximum(heat, blur(heat, 2) * .45), SPARK, 10)


def ultimate_fajerwerk_t():
    """The same in turquoise and white, smaller."""
    heat = burst(64, 16, 5, .7, .95, .035, .075)
    return paint(np.maximum(heat, blur(heat, 2) * .45), ramp((0, (40, 160, 170, 0)), (.2, (50, 170, 180, 130)), (.5, (110, 236, 214, 235)), (.8, (220, 255, 244, 255)), (1, (255, 255, 255, 255))), 9)


def ultimate_zar():
    """Sparks that trickle down from a firework, thinner towards the ground."""
    w, h = 64, 64
    rng = random.Random(6)
    heat = np.zeros((h, w))
    y = np.arange(h)[:, None]
    x = np.arange(w)[None, :]
    for _ in range(17):
        at, top, long = rng.uniform(3, 61), rng.uniform(0, 30), rng.uniform(14, 34)
        s = (y - top) / long
        lean = (at - 32) * .22 * s
        heat = np.maximum(heat, np.where((s > 0) & (s < 1), np.clip(1.1 - np.abs(x - at - lean) / 1.3, 0, 1) * (.35 + .65 * s), 0))
    return paint(np.maximum(heat, blur(heat, 1) * .5), SPARK, 8)


def ultimate_platek_ognia():
    """A torn petal of lantern paper with a glowing edge."""
    return drawn(32, [(PAPER[0], [(-.7, .6), (-.86, -.1), (-.3, -.78), (.4, -.7), (.8, -.06), (.44, .7)], "soft"), (PAPER[1], [(-.4, .4), (-.44, -.1), (0, -.46), (.4, -.3), (.42, .2)], "soft"),
                      (PAPER[3], [(-.66, .56), (-.2, .74), (.42, .66)], .12), (PAPER[3], [(-.1, .5), (0, -.5)], .07)], glow=(PAPER[3], PAPER[1]))


# ---------------------------------------------------------------- 168 Rechot, the toad with the cauldron

IRON = ((58, 60, 76), (84, 88, 108), (40, 40, 54), (226, 172, 58), (255, 214, 104), (92, 168, 74), (250, 200, 60), (26, 24, 30),
        (206, 232, 240), (240, 252, 255), (150, 98, 58), (186, 128, 78))
INK, SHADE, GREY, PALE, BRIGHT = (96, 96, 96), (134, 134, 134), (176, 176, 176), (216, 216, 216), (252, 252, 252)


def cauldron():
    """A wide iron cauldron one can stand in: eight walls, a golden rim and two eyes that look over it."""
    made = []
    for low, high, away, deep, patch in ((0, 3, 5.6, 1.4, 2), (2.6, 7, 6.9, 1.2, 0), (6.6, 8.6, 7.4, 1.5, 3)):
        half = away * math.tan(math.pi / 8) + deep * .45
        for k in range(8):
            made.append(box((8 - half, low, 8 - away - deep / 2), (8 + half, high, 8 - away + deep / 2), patch if k % 2 or patch == 3 else patch + 1 - (patch == 2) * 2, turn=("y", 45 * k)))
    for x in (4.6, 11.4):
        made += [box((x - 1.5, 8, 14), (x + 1.5, 11, 16.6), 5), box((x - 1, 8.7, 13.7), (x + 1, 10.5, 16.9), 6, glow=True), box((x - .35, 8.6, 13.5), (x + .35, 10.6, 17.1), 7)]
    for x in (-.4, 14.4):
        made += [box((x, 4.4, 6), (x + 2, 5.4, 10), 3), box((x + (.0 if x < 0 else 1.2), 2.6, 6.6), (x + (.8 if x < 0 else 2), 4.6, 9.4), 4)]
    return made


def ultimate_zupa(phase=0.0):
    """What boils in it, white to be coloured: light swirls and bubbles that grow and burst."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    swirl = .5 + .5 * np.sin(a * 3 + r * 7 - phase * TURN)
    heat = np.where(r < .97, .45 + .22 * swirl + .14 * fbm((n, n), (8, 8), 5, phase), 0)
    rng = random.Random(8)
    for _ in range(13):
        away, turn, born = rng.uniform(.1, .82), rng.uniform(0, TURN), rng.random()
        grown = (phase + born) % 1
        d = np.hypot(u - math.cos(turn) * away, v - math.sin(turn) * away)
        size = .04 + .11 * grown
        heat = np.where(d < size, np.where(d > size - .035, 1, .62), heat)
    heat = np.maximum(heat, np.clip(1 - np.abs(r - .94) / .04, 0, 1))
    return paint(heat, ramp((0, (*INK, 0)), (.2, (*SHADE, 255)), (.5, (*GREY, 255)), (.75, (*PALE, 255)), (1, (255, 255, 255, 255))), 7)


def ultimate_ropucha():
    """The face of a grinning toad made of steam, white to be coloured by the potion."""
    puffs = [(PALE, (x, y, r, r)) for x, y, r in ((.0, .3, .5), (.44, .34, .36), (.7, .5, .24), (.3, .56, .3), (.84, .3, .16))]
    return drawn(96, [*puffs, (GREY, [(0, -.2), (.3, -.28), (.62, -.16), (.8, .12), (.76, .38), (.5, .56), (0, .62)], "soft"),
                      (GREY, [(0, .62), (0, -.2), (.3, -.24), (.3, .5)]),
                      (GREY, (.42, -.36, .3, .28)), (BRIGHT, (.42, -.38, .22, .2)), (INK, [(.22, -.38), (.42, -.46), (.62, -.38), (.42, -.3)], "soft"),
                      (SHADE, [(0, .3), (.3, .27), (.6, .1)], (.07, .05)), (SHADE, [(.6, .1), (.68, .0)], .05), (INK, (.1, .02, .035, .025)),
                      (BRIGHT, [(.0, .34), (.0, .42), (.2, .4), (.42, .3), (.3, .3)]), (SHADE, (.54, .3, .07, .04)), (SHADE, (.2, .52, .06, .035))],
                 h=80, mirror=True, line=.45)


def ultimate_jezyk():
    """A long sticky tongue: narrow at the mouth, a round pad at its tip (up)."""
    pink, dark, light = (242, 112, 142), (196, 64, 108), (255, 178, 190)
    return drawn(32, [(dark, [(0, 2.9), (0, -2.2)], (.62, .5)), (pink, [(0, 2.9), (0, -2.2)], (.44, .34)), (light, [(-.1, 2.8), (-.1, -1.9)], (.1, .08)),
                      (dark, (0, -2.3, .78, .62)), (pink, (0, -2.36, .62, .48)), (light, (-.2, -2.5, .2, .13))], h=96, line=.45)


def ultimate_chlust():
    """A crown of thrown-up liquid, white to be coloured."""
    parts = [(SHADE, [(-.62, .66), (-.5, .3), (0, .2), (.5, .3), (.62, .66)], "soft")]
    for x, tip, top, wide in ((.0, .0, -.6, .15), (.24, .34, -.42, .14), (.44, .66, -.2, .12), (.56, .88, .1, .1)):
        parts += [(GREY, [(x, .6), (x + (tip - x) * .3, .2), (tip, top)], (wide * 1.7, .05)), (BRIGHT, (tip, top - .04, .055, .06)),
                  (PALE, [(x, .5), (x + (tip - x) * .35, .16), (tip, top + .1)], (wide * .6, .03))]
    parts += [(BRIGHT, (x, y, r, r)) for x, y, r in ((.16, -.62, .03), (.52, -.48, .035), (.8, -.24, .03))]
    return drawn(96, parts + [(PALE, (0, .58, .56, .08))], h=64, mirror=True, line=.5)


def ultimate_babel():
    """A bubble with a light on it."""
    n = 32
    u, v = grid(n)
    r = np.hypot(u, v)
    heat = np.where(r < .92, .24, 0) + np.clip(1 - np.abs(r - .82) / .13, 0, 1) * .55
    heat = np.maximum(heat, np.where(np.hypot(u + .34, v + .36) < .2, 1, 0))
    return paint(np.clip(heat, 0, 1), ramp((0, (200, 200, 200, 0)), (.2, (200, 200, 200, 70)), (.5, (226, 226, 226, 190)), (.8, (244, 244, 244, 240)), (1, (255, 255, 255, 255))), 8)


def flask():
    """A round bottle, its neck and cork; what is in it is a shape of its own, to be coloured."""
    return [box((5.4, 11.4, 5.4), (10.6, 12.6, 10.6), 8), box((6.6, 12.4, 6.6), (9.4, 15.6, 9.4), 9), box((6.1, 15.2, 6.1), (9.9, 16, 9.9), 8), box((6.8, 15.8, 6.8), (9.2, 18, 9.2), 10),
            box((3.2, 6.5, 6.8), (3.8, 9.5, 9.2), 9, glow=True), box((12.3, 5, 6.2), (12.9, 9.8, 7), 9, glow=True)]


# ---------------------------------------------------------------- 169 Arlekin, the master of masks

CLOTH = ((38, 168, 150), (206, 44, 96), (92, 46, 142), (255, 206, 72), (255, 240, 190), (62, 30, 96), (240, 240, 250), (176, 122, 36),
         (24, 116, 112), (150, 26, 72), (255, 120, 170), (120, 220, 255))


def _mask(skin, shade, light, rim, parts):
    """A theatre mask on a golden rim; `parts` are its eyes and mouth."""
    edge = [(0, -.84), (.42, -.8), (.74, -.6), (.8, -.1), (.66, .4), (.36, .76), (0, .88)]
    inner = [(x * .87, y * .87) for x, y in edge]
    return drawn(64, [(rim, edge + [(0, 0)], "soft"), (rim, [(0, -.84), (.3, -.82), (.3, .8), (0, .88)]), (skin, inner + [(0, 0)], "soft"), (skin, [(0, -.73), (.26, -.7), (.26, .68), (0, .765)]),
                      (light, (.3, -.5, .22, .08)), (shade, [(.56, .1), (.44, .44), (.2, .64)], (.06, .03)), *parts], mirror=True, line=.28)


def ultimate_maska_w():
    """The merry mask."""
    dark = (96, 44, 20)
    return _mask((255, 208, 64), (222, 150, 34), (255, 240, 170), (206, 92, 170),
                 [(dark, [(.16, -.14), (.32, -.34), (.52, -.32), (.62, -.12)], (.12, .1)), ((255, 128, 110), (.56, .08, .12, .08)),
                  (dark, [(0, .52), (.24, .46), (.46, .26), (.54, .1), (.3, .2), (0, .24)], "soft"), (dark, [(0, .24), (.12, .23), (.12, .51), (0, .52)]),
                  (WHITE, [(0, .25), (.28, .22), (.3, .32), (0, .36)]), ((226, 60, 70), (0, .47, .16, .05))])


def ultimate_maska_s():
    """The sad mask, with a tear."""
    dark = (22, 40, 92)
    return _mask((120, 190, 250), (74, 134, 214), (206, 236, 255), (70, 84, 190),
                 [(dark, [(.14, -.3), (.36, -.16), (.6, -.14)], (.11, .08)), (dark, [(.18, -.02), (.4, .06), (.58, .0)], (.07, .06)), (dark, [(.1, -.52), (.34, -.4), (.6, -.36)], (.05, .04)),
                  ((214, 246, 255), [(.4, .12), (.5, .34), (.4, .46), (.3, .34)], "soft"), (WHITE, (.38, .34, .03, .05)),
                  (dark, [(0, .3), (.2, .34), (.36, .56)], (.12, .07))])


def ultimate_maska_z():
    """The angry mask, with teeth."""
    dark = (66, 8, 16)
    return _mask((236, 62, 52), (170, 26, 40), (255, 150, 110), (255, 176, 48),
                 [(dark, [(.08, -.1), (.36, -.24), (.66, -.46)], (.15, .1)), ((255, 226, 96), [(.16, .04), (.34, -.1), (.58, -.14), (.42, .06)], "soft"), (dark, (.38, -.03, .05, .06)),
                  (dark, [(0, .24), (.3, .22), (.52, .32), (.46, .56), (.24, .62), (0, .6)], "soft"), (dark, [(0, .24), (.2, .23), (.2, .61), (0, .6)]),
                  (WHITE, [(.02, .26), (.14, .26), (.08, .4)]), (WHITE, [(.2, .25), (.34, .26), (.27, .42)]), (WHITE, [(.1, .59), (.22, .6), (.16, .46)]), (WHITE, [(.3, .58), (.42, .54), (.34, .44)]),
                  (dark, [(.02, -.44), (.1, -.24)], .05)])


def ultimate_karta():
    """A playing card with his diamond on it."""
    cream, red = (252, 246, 230), (214, 40, 80)
    return drawn(32, [(cream, [(-.8, -1.36), (.8, -1.36), (.8, 1.36), (-.8, 1.36)]), ((236, 196, 90), [(-.62, -1.16), (.62, -1.16), (.62, 1.16), (-.62, 1.16)]), (cream, [(-.5, -1.02), (.5, -1.02), (.5, 1.02), (-.5, 1.02)]),
                      (red, [(0, -.72), (.42, 0), (0, .72), (-.42, 0)]), ((255, 130, 150), [(0, -.44), (.14, -.14), (0, .1), (-.18, -.1)]),
                      ((44, 160, 146), (-.34, -.84, .1, .12)), ((44, 160, 146), (.34, .84, .1, .12))], h=48, line=.4)


def ultimate_kurtyna():
    """One half of a velvet curtain, gathered at its outer (left) side by a golden cord."""
    red, dark, light = (186, 26, 52), (118, 12, 40), (232, 74, 84)
    parts = [(red, [(-.96, -1.46), (.94, -1.46), (.82, -.5), (.3, .3), (-.06, .7), (.12, 1.42), (-.96, 1.42)], "soft"), (red, [(-.96, -1.46), (.94, -1.46), (.9, -1.1), (-.96, -1.0)])]
    for x, end in ((.66, .02), (.3, -.2), (-.08, -.4), (-.46, -.62)):
        parts += [(dark, [(x, -1.44), (x - .02, -.5), (end + .12, .56)], (.1, .04)), (light, [(x + .12, -1.44), (x + .08, -.6), (end + .2, .4)], (.05, .03)),
                  (dark, [(end + .1, .8), (end + .16, 1.4)], (.05, .09))]
    return drawn(64, parts + [((255, 204, 74), [(-.98, .58), (-.4, .74), (.02, .62)], (.13, .11)), ((255, 238, 160), (-.02, .68, .1, .13)), ((255, 204, 74), [(-.94, 1.4), (.1, 1.4)], .09)], h=96, line=.35)


def ultimate_lambrekin():
    """The valance over the stage: swags of velvet with golden tassels under a carved ledge."""
    red, dark, gold = (186, 26, 52), (118, 12, 40), (255, 204, 74)
    parts = []
    for x in (.0, .4, .8):
        parts += [(red, (x, -.08, .23, .24)), (dark, [(x - .17, -.06), (x, .08), (x + .17, -.06)], .03), ((232, 74, 84), [(x - .12, -.16), (x, -.05), (x + .12, -.16)], .025), (gold, [(x - .2, -.04), (x, .15), (x + .2, -.04)], .025)]
    parts += [(gold, [(x, -.1), (x, .16)], (.045, .07)) for x in (.2, .6, .98)]
    return drawn(128, parts + [((206, 146, 44), [(0, -.24), (1, -.24), (1, -.1), (0, -.1)]), ((255, 226, 124), [(0, -.24), (1, -.24), (1, -.2), (0, -.2)]),
                               ((255, 240, 180), (0, -.165, .07, .045)), ((255, 120, 170), (0, -.165, .035, .025))], h=32, mirror=True, line=.35)


def ultimate_scena():
    """The boards of his stage: a harlequin pattern in a golden ring, a light in the middle."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u, v)
    a, b = np.floor((u + v * .62) * 3.4), np.floor((u - v * .62) * 3.4)
    pick = ((a * 2 + b) % 3).astype(int)
    colours = np.array(((206, 44, 96), (92, 46, 142), (38, 168, 150))) / 255
    out = np.zeros((n, n, 4))
    seam = np.minimum(np.abs(((u + v * .62) * 3.4 + .5) % 1 - .5), np.abs(((u - v * .62) * 3.4 + .5) % 1 - .5)) < .07
    out[..., :3] = colours[pick] * np.where(seam, .55, 1)[..., None] * (.72 + .5 * np.clip(1 - r, 0, 1))[..., None]
    out[..., 3] = np.where(r < .86, 1, 0)
    ring = (r >= .86) & (r < .98)
    bulbs = np.abs((np.arctan2(v, u) / TURN * 20) % 1 - .5) < .22
    out[ring] = np.where(bulbs[ring][:, None], (1, .96, .74, 1), (.78, .52, .14, 1))
    return np.clip(out, 0, 1)


def jack_box():
    """A box for a jack: harlequin panels in golden frames, a crank at its side; it is open at the top."""
    made = [box((1, 0, 1), (15, 1, 15), 3), box((.6, 12, .6), (15.4, 13.4, 2.4), 3), box((.6, 12, 13.6), (15.4, 13.4, 15.4), 3), box((.6, 12, 2.4), (2.4, 13.4, 13.6), 3), box((13.6, 12, 2.4), (15.4, 13.4, 13.6), 3),
            box((1.8, 10.6, 1.8), (14.2, 11.2, 14.2), 5)]
    for turn, patch in ((0, 1), (90, 0), (180, 1), (270, 0)):
        made += [box((1.4, 1, 1.4), (14.6, 12, 2.2), patch, turn=("y", turn)), box((5.6, 4.2, 1.1), (10.4, 9, 1.5), 3, turn=("y", turn)), box((6.6, 5.2, .8), (9.4, 8, 1.2), 4, turn=("y", turn), glow=True),
                 box((.8, 0, .8), (2.2, 13, 2.2), 7, turn=("y", turn))]
    return made + [box((14.4, 6, 7.4), (17.4, 7.2, 8.6), 3), box((16.6, 6, 7.4), (17.8, 10.4, 8.6), 3), box((16.4, 10, 7), (19.6, 11.6, 9), 10)]


def coil():
    """The spring in it, 32 high: square rings that lean to and fro."""
    made = []
    for k in range(9):
        y, lean = -7 + k * 3.6, 11 if k % 2 else -11
        for turn in (0, 90, 180, 270):
            made.append(box((4.4, y, 4.4), (11.6, y + 1.3, 5.5), 6 if turn % 180 else 3, turn=("y", turn)))
        made.append(box((7.2, y + 1, 4.4), (8.8, y + 3.8, 5.4) if k % 2 else (8.8, y + 3.8, 5.4), 3, turn=("z", lean), origin=(8, y + 2, 8)))
    return made


def ultimate_reflektor():
    """The light of a spotlight from above: narrow at its lamp, wide on the stage; white to be coloured."""
    u, v = plane(48, 64)
    wide = .2 + .74 * (v + 1) / 2
    edge = np.abs(u) / wide
    heat = np.where(edge < 1, .3 + .28 * (edge < .62) + .24 * (edge < .3), 0) * (1 - .45 * (v + 1) / 2)
    return paint(heat, ramp((0, (255, 255, 255, 0)), (.15, (255, 255, 255, 34)), (.5, (255, 255, 255, 84)), (.9, (255, 255, 255, 140)), (1, (255, 255, 255, 150))), 8)


def confetti():
    """A handful of paper scraps in all his colours."""
    rng = random.Random(169)
    made = []
    for k in range(11):
        x, y, z = (rng.uniform(1, 15) for _ in range(3))
        a, b = rng.uniform(.9, 1.6), rng.uniform(.6, 1.1)
        made.append(box((x - a, y - .12, z - b), (x + a, y + .12, z + b), (3, 1, 0, 10, 11, 2, 6)[k % 7], turn=(rng.choice("xz"), rng.choice((-45, -22.5, 22.5, 45))), origin=(x, y, z), glow=k % 2 == 0))
    return made


# ---------------------------------------------------------------- 170 Hetman, the royal gryphon

REGAL = ((244, 190, 66), (255, 224, 120), (178, 118, 34), (255, 248, 214), (222, 34, 56), (250, 250, 252), (150, 96, 52), (196, 134, 74),
         (110, 68, 40), (168, 20, 44), (226, 228, 240), (92, 150, 230))
GLORY = ramp((0, (196, 112, 10, 0)), (.16, (206, 122, 18, 130)), (.4, (246, 176, 48, 235)), (.65, (255, 216, 96, 255)), (.86, (255, 242, 184, 255)), (1, (255, 255, 246, 255)))


def lance():
    """The lance of a winged hussar, point down: a striped shaft, a golden point and a red and white pennant."""
    made = [box((7.3, -8, 7.3), (8.7, 32, 8.7), 10), box((7.1, 27, 7.1), (8.9, 29, 8.9), 0), box((7.2, 18, 7.2), (8.8, 20, 8.8), 4), box((7.2, 8, 7.2), (8.8, 10, 8.8), 4), box((7.2, -2, 7.2), (8.8, 0, 8.8), 4),
            box((6.6, -9.4, 6.6), (9.4, -7.6, 9.4), 0), box((6.9, -13, 7.3), (9.1, -9.4, 8.7), 1, glow=True), box((7.4, -16, 7.6), (8.6, -13, 8.4), 3, glow=True)]
    for low, patch, steps in ((24.4, 5, ((8.7, 13), (13, 16.4), (16.4, 19))), (21, 4, ((8.7, 13), (13, 16.4), (16.4, 19)))):
        for k, (x0, x1) in enumerate(steps):
            sink = k * .9
            cut = k * .75
            y0, y1 = (low - sink + cut * (patch == 5), low + 3.4 - sink - cut * (patch == 4) * .4)
            made.append(box((x0, y0, 7.75), (x1, y1, 8.25), patch))
    return made


def ultimate_zlote_pioro():
    """A golden feather that flies point first."""
    gold, light, dark = (246, 190, 62), (255, 236, 160), (186, 116, 26)
    parts = [(gold, [(0, -1.86), (.42, -1.1), (.52, 0), (.34, 1.0), (0, 1.36), (-.34, 1.0), (-.52, 0), (-.42, -1.1)], "soft"), (light, [(0, -1.8), (.2, -1.0), (.26, 0), (.12, .9), (0, 1.2)], "soft"),
             (dark, [(.1, .2), (.5, .5)], .08), (dark, [(-.1, .5), (-.46, .8)], .08), (dark, [(.08, -.5), (.46, -.26)], .07), (dark, [(-.08, -.2), (-.5, .1)], .07), (WHITE, [(0, 1.9), (0, -1.6)], (.12, .05))]
    return drawn(32, parts, h=64, glow=(light, WHITE), line=.4)


def _feather(x, y, angle, long, wide, colours):
    """One feather of a wing, from its root to its round tip: a rim, its vane, and the light along its quill."""
    a = math.radians(angle)
    long = min(long, (y + .7) / max(-math.sin(a), .01))  # it stays in the picture
    along, across = (math.cos(a), math.sin(a)), (-math.sin(a), math.cos(a))

    def at(far, side):
        return x + along[0] * long * far + across[0] * side, y + along[1] * long * far + across[1] * side

    def vane(w, end):
        return [at(0, w * .4), at(.4, w * .9), at(.8, w), at(end, w * .35), at(end, -w * .35), at(.8, -w), at(.4, -w * .9), at(0, -w * .4)]
    rim, vane_colour, quill = colours
    return [(rim, vane(wide, 1), "soft"), (vane_colour, vane(wide * .68, .95), "soft"), (quill, [at(.05, 0), at(.9, 0)], (.035, .012))]


def ultimate_skrzydla():
    """A pair of wings of golden light that opens behind the enemies, feather by feather."""
    deep, gold, pale = ((176, 104, 18), (244, 178, 50), (255, 240, 180)), ((204, 132, 28), (255, 208, 86), (255, 248, 214)), ((226, 164, 52), (255, 232, 146), (255, 255, 240))
    parts = []
    for k, (angle, long) in enumerate(((38, .5), (24, .66), (10, .8), (-4, .9), (-18, .94), (-32, .96), (-46, .98), (-60, 1.0), (-74, .98))):
        parts += _feather(.1 + .012 * k, .36 - .03 * k, angle, long, .098, deep)
    for k, (angle, long) in enumerate(((30, .36), (12, .5), (-6, .6), (-24, .64), (-42, .66), (-60, .68), (-76, .66))):
        parts += _feather(.08 + .012 * k, .34 - .03 * k, angle, long, .088, gold)
    for k, (angle, long) in enumerate(((20, .24), (-6, .34), (-32, .38), (-58, .4), (-78, .4))):
        parts += _feather(.06 + .012 * k, .3 - .03 * k, angle, long, .075, pale)
    return halo(drawn(128, parts, h=96, mirror=True, line=.45), (255, 196, 70), 3, .7)


def ultimate_cien():
    """The shadow of a gryphon far above, growing on the ground."""
    dark = (18, 14, 22)
    return drawn(64, [(dark, [(0, -.62), (.12, -.42), (.14, .3), (.05, .8), (0, .84)], "soft"), (dark, [(0, -.5), (.1, -.4), (.1, .6), (0, .8)]), (dark, [(.08, -.3), (.5, -.52), (.96, -.24), (.8, -.1), (.66, .04), (.5, .1), (.36, .2), (.1, .16)], "soft"),
                      (dark, (0, -.62, .13, .15)), (dark, [(0, .7), (.02, .94)], (.08, .03))], mirror=True, glow=(dark,), line=None) * np.array((1, 1, 1, .72))


def ultimate_szpony():
    """Where he strikes: six gouges in a sunburst of gold."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    rays = np.abs((a * 24) % 1 - .5) < .5 * np.clip(1.05 - r, 0, 1) ** .8 * (.55 + .45 * ((np.floor(a * 24) % 2) == 0))
    heat = np.where(rays & (r < .97) & (r > .2), .34 + .3 * (1 - r), 0)
    heat = np.maximum(heat, np.clip(1 - np.abs(r - .72) / .035, 0, 1) * .6)
    out = paint(heat, GLORY, 8)
    marks = np.zeros((n, n))
    for side in (-1, 1):
        for k in (-1, 0, 1):
            x = side * .34 + k * .17
            d = np.abs(u - x - .12 * k * v + .05 * np.sin(v * 5))
            marks = np.maximum(marks, np.clip(1.4 - d / (.055 * np.clip(1 - ((v + .06 * abs(k)) / (.62 - .1 * abs(k))) ** 2, 0, 1) + 1e-3), 0, 1))
    return over(tone(marks > .75, (58, 34, 22), 1), over(paint(marks * .9, GLORY, 6), out))


# ---------------------------------------------------------------- 171 Kapitan Orbit, the octopus from the stars

SPACE = ((206, 108, 84), (168, 80, 68), (238, 156, 124), (255, 212, 186), (255, 236, 150), (236, 176, 66), (58, 112, 220), (92, 190, 92),
         (244, 250, 255), (236, 142, 62), (252, 222, 164), (196, 92, 48), (142, 98, 220), (196, 160, 255), (98, 62, 170), (120, 240, 232))


def tentacle():
    """An arm of the octopus that grows out of the ground and bends over to the right, its suckers on the inside."""
    made, x, y = [], 8.0, -14.0
    for k in range(12):
        s = k / 11
        lean, long, wide = -14 + 150 * s ** 2.1, 5 - 1.6 * s, 6.6 - 4.8 * s
        a = math.radians(lean)
        cx, cy = x + math.sin(a) * long / 2, y + math.cos(a) * long / 2
        turn, pin = ("z", -lean), (cx, cy, 8)
        made.append(box((cx - wide / 2, cy - long / 2 - .5, 8 - wide / 2), (cx + wide / 2, cy + long / 2 + .5, 8 + wide / 2), k % 2, turn=turn, origin=pin))
        made.append(box((cx + wide / 2 - .3, cy - long * .24, 8 - wide * .3), (cx + wide / 2 + .6, cy + long * .24, 8 + wide * .3), 3, turn=turn, origin=pin))
        if k in (3, 6, 8):
            made.append(box((cx - wide / 2 - .3, cy - .7, 8 - .7), (cx - wide / 2 + .3, cy + .7, 8 + .7), 4, turn=turn, origin=pin, glow=True))
        if k == 2:
            made.append(box((cx - wide / 2 - .6, cy - .8, 8 - wide / 2 - .6), (cx + wide / 2 + .6, cy + .8, 8 + wide / 2 + .6), 5, turn=turn, origin=pin))
        x, y = x + math.sin(a) * long, y + math.cos(a) * long
    return made


def planet_sea():
    """A blue planet with green land and a white cap."""
    land = (((4.6, 8.6, 1.6), (9.2, 11.6, 2.6)), ((9.6, 4.4, 1.7), (12.2, 7.8, 2.6)), ((1.6, 5, 5), (2.6, 9.2, 9.8)), ((13.4, 7, 4), (14.4, 11.2, 8.4)), ((4.8, 5, 13.4), (9.8, 9.8, 14.4)))
    return ball(8, 8, 8, 6, 6) + [box(a, b, 7) for a, b in land] + [box((5, 13.5, 5), (10.8, 14.5, 10.4), 8)]


def planet_ring():
    """A striped giant in a golden ring."""
    made = []
    for low, high, r, patch in ((2.2, 4.2, 3.4, 11), (4.2, 6, 5, 9), (6, 7.4, 5.8, 10), (7.4, 9, 6.1, 9), (9, 10.4, 5.7, 11), (10.4, 12, 4.9, 10), (12, 13.8, 3.3, 9)):
        s = r * .72
        made += [box((8 - r, low, 8 - s), (8 + r, high, 8 + s), patch), box((8 - s, low, 8 - r), (8 + s, high, 8 + r), patch)]
    for k in range(8):
        made += [box((4, 7.8, -2.6), (12, 8.3, -.2), 4, turn=("y", 45 * k), glow=True), box((3.4, 7.9, -4.2), (12.6, 8.2, -3.2), 5, turn=("y", 45 * k), glow=True)]
    return made


def planet_ice():
    """A small violet planet with pale craters and a moon."""
    craters = (((4.4, 9, 2.6), (7, 11.6, 3.4)), ((9, 5, 2.7), (11, 7, 3.4)), ((2.6, 5, 7), (3.4, 8, 10)), ((12.6, 8, 6), (13.4, 11, 9)), ((6, 5, 12.6), (9.4, 8.4, 13.4)))
    return ball(8, 8, 8, 5, 12) + [box(a, b, 13) for a, b in craters] + ball(15.4, 13, 4, 1.7, 8) + [box((5.4, 2.4, 5.4), (10.6, 3.4, 10.6), 14)]


SUNNY = ramp((0, (220, 70, 20, 0)), (.16, (236, 96, 26, 110)), (.38, (250, 146, 38, 225)), (.6, (255, 200, 72, 255)), (.82, (255, 240, 170, 255)), (1, (255, 255, 246, 255)))


def ultimate_slonko(phase=0.0):
    """A sun: a boiling disc with tongues of light around it."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    boil = fbm((n, n), (7, 7), 11, phase)
    tongue = .66 + .14 * np.sin(a * 9 + phase * TURN) + .1 * np.sin(a * 14 - phase * TURN)
    heat = np.where(r < .56, .74 + .34 * boil - .12 * (r / .56) ** 3, 0)
    heat = np.maximum(heat, np.where((r >= .54) & (r < tongue + .18), .62 * np.clip((tongue + .18 - r) / .34, 0, 1) + .1, 0))
    return paint(np.maximum(heat, np.clip(1 - r, 0, 1) * .34), SUNNY, 9)


def ultimate_orbity():
    """The ways of three planets around a sun, dotted, and a few stars between them; white to be coloured."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    heat = np.zeros((n, n))
    for ring, dots in ((.4, 26), (.67, 42), (.94, 58)):
        heat = np.maximum(heat, np.clip(1.2 - np.abs(r - ring) / .022, 0, 1) * np.where((a * dots) % 1 < .62, .95, .22))
    rng = random.Random(21)
    for _ in range(26):
        away, turn = rng.uniform(.12, .9), rng.uniform(0, TURN)
        heat = np.maximum(heat, np.clip(1.4 - (np.abs(u - math.cos(turn) * away) + np.abs(v - math.sin(turn) * away)) / .03, 0, 1) * rng.uniform(.5, 1))
    heat = np.maximum(heat, blur(heat, 2) * .6)
    return paint(heat, ramp((0, (255, 255, 255, 0)), (.2, (255, 255, 255, 90)), (.6, (255, 255, 255, 220)), (1, (255, 255, 255, 255))), 8)


def ultimate_portal():
    """A hole in the floor with the night sky in it and a bright rim."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    arms = .5 + .5 * np.sin(a * 2 + np.log(r + .08) * 5)
    out = paint(np.where(r < .9, .1 + .5 * arms * np.clip(r / .8, 0, 1) + .12 * fbm((n, n), (6, 6), 3), 0),
                ramp((0, (18, 12, 46, 0)), (.08, (18, 12, 46, 255)), (.3, (58, 30, 122, 255)), (.6, (142, 90, 230, 255)), (1, (214, 190, 255, 255))), 7)
    rng = random.Random(5)
    for _ in range(16):
        away, turn = rng.uniform(.05, .8), rng.uniform(0, TURN)
        out = over(tone(np.hypot(u - math.cos(turn) * away, v - math.sin(turn) * away) < rng.choice((.03, .045)), (255, 246, 214)), out)
    rim = np.clip(1.2 - np.abs(r - .9) / .06, 0, 1)
    return over(paint(rim, ramp((0, (70, 220, 226, 0)), (.3, (70, 220, 226, 170)), (.7, (150, 250, 240, 255)), (1, (240, 255, 255, 255))), 6), out)


# ---------------------------------------------------------------- 172 Trójpysk, the wolf of three fires

BLAZE = ramp((0, (120, 14, 10, 0)), (.14, (150, 22, 12, 190)), (.36, (222, 66, 20, 245)), (.6, (255, 142, 40, 255)), (.82, (255, 218, 110, 255)), (1, (255, 252, 226, 255)))
RIME = ramp((0, (16, 40, 120, 0)), (.14, (24, 60, 150, 190)), (.36, (38, 116, 216, 245)), (.6, (84, 196, 250, 255)), (.82, (190, 242, 255, 255)), (1, (250, 255, 255, 255)))
VOLT = ramp((0, (54, 12, 110, 0)), (.14, (74, 22, 146, 190)), (.36, (128, 52, 220, 245)), (.6, (190, 120, 255, 255)), (.82, (236, 208, 255, 255)), (1, (255, 252, 255, 255)))


def _wolf(bites):
    """The head of a wolf with a mane of fire, from its side, looking right; `bites` closes its jaws."""
    dark, mid, fur, lit, tooth = (44, 44, 44), (92, 92, 92), (138, 138, 138), (184, 184, 184), (250, 250, 250)
    tongues = ((-.98, .34), (-.94, -.1), (-.86, -.52), (-.6, -.82), (-.26, -.95))
    parts = []
    for k, (x, y) in enumerate(tongues):
        parts.append((mid if k % 2 else fur, [(-.1, .5 - .1 * k), (x * .55 - .1, y * .5 + .16), (x, y), (x * .5 + .1, y * .62 - .06), (.05, -.1)], "soft"))
    parts += [(lit, [(-.3, .3), (x * .5, y * .5), (x * .82, y * .82)], (.12, .02)) for x, y in tongues]
    parts += [(fur, [(-.5, .95), (-.62, .4), (-.4, 0), (0, .1), (.06, .5), (-.06, .95)], "soft"), (mid, [(-.36, -.22), (-.3, -.8), (-.02, -.42)]), (dark, [(-.28, -.34), (-.25, -.62), (-.12, -.4)])]
    if bites:
        parts += [(fur, [(-.3, .3), (.1, .24), (.5, .2), (.86, .14), (.86, .28), (.5, .4), (0, .5)], "soft"), (mid, [(-.2, .42), (.3, .4), (.8, .28)], (.07, .03))]
    else:
        parts += [(dark, [(-.1, .22), (.5, .1), (.56, .3), (.4, .62), (-.05, .5)]), (fur, [(-.3, .34), (0, .44), (.3, .6), (.62, .82), (.56, .94), (.2, .84), (-.2, .66)], "soft"),
                  *((tooth, [(x, y), (x + .1, y + .07), (x + .09, y - .13)]) for x, y in ((.12, .53), (.28, .62), (.44, .74)))]
    parts += [(fur, [(-.46, .24), (-.44, -.24), (-.14, -.48), (.16, -.44), (.4, -.24), (.8, -.18), (.95, -.06), (.92, .08), (.5, .14), (.1, .24), (-.16, .4)], "soft"),
              (lit, [(-.3, -.24), (-.06, -.38), (.16, -.34), (.4, -.16), (.8, -.1)], (.1, .05)), (dark, (.9, -.08, .07, .06)), (mid, [(.1, .2), (.5, .1), (.88, .05)], .045)]
    parts += [(tooth, [(x, y), (x + .11, y - .02), (x + .05, y + (.12 if bites else .2))]) for x, y in ((.76, .07), (.56, .1), (.36, .13))]
    parts += [(dark, [(.02, -.24), (.2, -.14), (.34, -.1)], (.07, .05)), (WHITE, [(.04, -.14), (.24, -.1), (.12, -.01)])]
    return drawn(64, parts, glow=(WHITE, tooth), line=.4)


def _spirit(bites, colours, light):
    """That head as a ghost of one element: its neck goes over into flames and is gone."""
    head = recolored(_wolf(bites), colours, 10)
    u, v = grid(64)
    tongues = .62 + .2 * np.sin(u * 17 + 1) * np.sin(u * 7) + .16 * (fbm((64, 64), (9, 9), 6) - .5)
    head[..., 3] *= np.where(v < tongues, 1, np.where(v < tongues + .14, .45, 0))
    return halo(head, light, 3, .8)


def _fireball(colours, seed):
    """A ball of flames; it looks the same from all sides."""
    n = 48
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    torn = fbm((n, n), (7, 7), seed)
    edge = .7 + .07 * np.sin(a * 9 + r * 5 + seed) + .05 * np.sin(a * 15 - r * 4) + .24 * (torn - .5)
    heat = np.where(r < edge, 1.18 - .95 * (r / edge) ** 2 + .3 * (torn - .5), 0)
    return paint(np.maximum(np.clip(heat, 0, 1), np.clip(1 - r, 0, 1) * .3), colours, 8)


def _column(colours, seed, phase):
    """A column of fire with torn edges that rises for ever."""
    w, h = 32, 96
    u, v = plane(w, h)
    up = (1 - v) / 2
    torn = fbm((h, w), (8, 3), seed, phase)
    wide = (.82 + .1 * np.sin((up * 3 - phase) * TURN)) * np.clip((1 - up) * 3, 0, 1) ** .6
    d = np.abs(u + .12 * np.sin((up * 2 - phase) * TURN)) / np.maximum(wide * (.62 + .6 * torn), 1e-3)
    return paint(np.where(d < 1, np.clip(1.15 - d, 0, 1) * (.62 + .6 * torn), 0), colours, 8)


def ultimate_trzy_ognie():
    """The ground after him: a ring of fire around a ring of frost around lightning."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    torn = fbm((n, n), (12, 12), 31)
    licks = .06 * np.sin(a * 13) + .05 * np.sin(a * 21 + 1) + .1 * (torn - .5)

    def band(low, high):
        inside = np.minimum(r - low, high + licks - r) / ((high - low) / 2)
        return np.where(inside > 0, .28 + .72 * np.clip(inside, 0, 1) * (.5 + .9 * torn), 0)
    fire = paint(band(.62, .88), BLAZE, 8)
    ice = paint(np.where(band(.34, .62) > 0, .3 + .7 * np.abs(np.sin(a * 11 + np.floor(r * 9) * 1.7)) * (.4 + torn), 0), RIME, 6)
    crown = np.zeros((n, n))
    for k in range(7):
        turn = TURN * k / 7 + .2
        along, side = u * math.cos(turn) + v * math.sin(turn), v * math.cos(turn) - u * math.sin(turn)
        zig = .05 * np.sign(np.sin(along * 34 + k))
        crown = np.maximum(crown, np.where((along > .02) & (along < .4), np.clip(1.2 - np.abs(side - zig) / .035, 0, 1), 0))
    volt = paint(np.maximum(np.maximum(crown, blur(crown, 2) * .8), np.clip(1 - r / .3, 0, 1) * .7), VOLT, 8)
    return over(volt, over(ice, fire))


# ---------------------------------------------------------------- 173 Żarogrzyw, the lion of the volcano

MAGMA = ramp((0, (90, 10, 8, 0)), (.18, (150, 24, 10, 180)), (.4, (232, 74, 18, 245)), (.62, (255, 150, 36, 255)), (.82, (255, 222, 104, 255)), (1, (255, 252, 220, 255)))
CRUST = ((44, 34, 40), (62, 46, 50), (255, 126, 30), (255, 206, 80), (255, 246, 196), (226, 58, 20), (30, 24, 30), (120, 66, 48))


def ultimate_gejzer(phase=0.0):
    """Lava that shoots out of the ground, with a dark crust on its drops."""
    heat = palm(phase)
    return paint(np.where(fbm((96, 64), (12, 8), 17, phase) > .64, heat * .55, heat), MAGMA, 8)


def ultimate_lawa():
    """Broken ground with lava in its cracks, black around them."""
    lines = cracks(96, 173, 1.5)
    u, v = grid(96)
    burnt = tone(np.clip(blur(lines, 3) * 2.4, 0, 1) * (np.hypot(u, v) < .97), (30, 20, 24), .82)
    return over(paint(np.maximum(lines, blur(lines, 1) * .7), MAGMA, 8), burnt)


def lava_hoop():
    """A hoop of black rock and lava, standing, big enough to jump through."""
    rng = random.Random(12)
    made = []
    for k in range(16):
        turn = ("z", 22.5 * k)
        made.append(box((5.4, 17.6, 6.6), (10.6, 20.4, 9.4), k % 2, turn=turn))
        made.append(box((6.2, 17.3, 6.2), (9.8, 18.3, 9.8), 2 if k % 2 else 3, turn=turn, glow=True))
        tall = rng.uniform(1.4, 4.2)
        made.append(box((7, 20.2, 7.2), (9.2, 20.2 + tall, 8.8), 5, turn=turn, glow=True))
        made.append(box((7.5, 20.2, 7.5), (8.7, 20.2 + tall + rng.uniform(.8, 2), 8.5), 3, turn=turn, glow=True))
    return made


def _lion(roars):
    """The face of the lion of lava from the front, in its mane of flames."""
    rust, skin, warm, pale, soot, gum, glowing = (158, 58, 26), (222, 106, 34), (246, 152, 58), (255, 206, 130), (62, 24, 24), (122, 14, 20), (255, 250, 190)
    parts = []
    rng = random.Random(4)
    for colour, root, tip, count, turn in (((176, 30, 14), .5, .98, 9, 0), ((236, 84, 22), .44, .86, 8, 8), ((255, 158, 44), .38, .72, 8, 0), ((255, 224, 110), .34, .58, 7, 6)):
        for k in range(count + 1):
            a = math.radians(-90 + turn + 180 * k / count)
            far, wide = tip * rng.uniform(.9, 1), .2 * (1 + root)
            x, y = math.cos(a), math.sin(a) * .88
            left, right = a - wide, a + wide
            parts.append((colour, [(math.cos(left) * root, math.sin(left) * root * .88), (math.cos(a - .12) * (root + far) / 2, math.sin(a - .12) * (root + far) / 2 * .88), (x * far, y * far),
                                   (math.cos(a + .16) * (root + far) / 2, math.sin(a + .16) * (root + far) / 2 * .88), (math.cos(right) * root, math.sin(right) * root * .88), (0, 0)], "soft"))
    parts += [(rust, (.37, -.42, .13, .13)), (warm, (.37, -.41, .075, .08)),
              (skin, [(0, -.48), (.2, -.47), (.38, -.3), (.42, -.04), (.35, .24), (.3, .46), (.14, .6 if roars else .52), (0, .62 if roars else .54)], "soft"), (skin, [(0, -.48), (.12, -.47), (.12, .5), (0, .5)]),
              (warm, [(0, -.44), (.09, -.42), (.07, -.1), (.1, .06), (0, .1)]), (rust, [(.3, .02), (.24, .2), (.27, .4)], (.05, .02)), (rust, [(.02, -.32), (.05, -.22)], .03)]
    if roars:
        parts += [(gum, [(0, .16), (.16, .17), (.29, .24), (.28, .44), (.15, .56), (0, .58)], "soft"), (gum, [(0, .16), (.1, .165), (.1, .57), (0, .58)]), ((255, 126, 30), (0, .42, .16, .13)), (glowing, (0, .44, .09, .07)),
                  (WHITE, [(.09, .17), (.2, .18), (.155, .38)]), (WHITE, [(.23, .21), (.29, .25), (.25, .32)]), (WHITE, [(.08, .575), (.18, .54), (.125, .42)])]
    else:
        parts += [(soot, [(0, .2), (.09, .28), (.23, .24), (.3, .16)], (.035, .025)), (WHITE, [(.12, .27), (.19, .27), (.155, .36)]), (rust, [(0, .42), (.12, .4)], .03)]
    parts += [(pale, (.12, .11, .15, .095)), (soot, [(0, -.05), (.13, -.07), (.1, .04), (0, .1)]), (rust, (.1, .11, .012, .014)), (rust, (.17, .1, .012, .014)),
              (soot, [(.06, -.13), (.2, -.2), (.37, -.31)], (.09, .06)), (glowing, [(.1, -.1), (.2, -.16), (.33, -.19), (.27, -.07), (.17, -.05)], "soft"), (soot, (.23, -.12, .025, .04))]
    return halo(drawn(112, parts, h=96, mirror=True, glow=(glowing, (255, 224, 110), (255, 126, 30)), line=.35), (255, 120, 30), 3, .6)


# ---------------------------------------------------------------- 174 Giewont, the golem of the mountains

TATRA = ((125, 140, 190), (91, 105, 156), (64, 74, 116), (248, 251, 255), (208, 224, 246), (176, 234, 252), (47, 210, 236), (27, 98, 220),
         (255, 132, 32), (255, 200, 104), (126, 208, 76), (84, 160, 62), (30, 92, 68), (50, 128, 88), (104, 72, 52), (24, 26, 40))

LAKE = ((0, 20, 70, 170, 0), (.12, 24, 84, 200, .92), (.4, 34, 128, 232, .95), (.62, 47, 210, 236, .97), (.82, 168, 242, 252, 1), (1, 255, 255, 255, 1))


def crag():
    """A granite peak that breaks out of the ground, with snow on top and icicles under it."""
    made = [box((1.6, -4, 2.8), (14.2, 6, 13), 1), box((3.2, 5, 3.8), (12.4, 12.6, 12), 0, turn=("y", 22.5)), box((4.8, 11.6, 5), (11, 18, 10.8), 0), box((10.6, -4, 5.6), (17, 8, 12.4), 2, turn=("z", -8)),
            box((-.6, -4, 6), (4.4, 4.6, 11.8), 2, turn=("z", 10)), box((3.8, 17.2, 4.2), (11.8, 19.8, 11.6), 3), box((5.6, 19.4, 6), (10.2, 22.4, 10), 3), box((6.8, 22, 7.2), (9, 24.4, 9), 4),
            box((10.8, 7.6, 5.4), (17, 9.6, 12.4), 3, turn=("z", -8)), box((-1, 4.2, 5.6), (4.4, 6, 12), 3, turn=("z", 10)), box((2.6, 5.4, 3), (7, 6.8, 6), 10)]
    return made + [box((x, 17.4 - long, z), (x + .9, 17.4, z + .9), 5, glow=True) for x, z, long in ((4, 4.4, 3.4), (5.8, 4.2, 2.2), (7.8, 4.2, 3), (10.6, 5, 2.4), (11, 8, 3.2), (4, 8.6, 2.6), (7, 10.9, 3))]


def snowball():
    """A huge ball of snow with stones and a spruce twig rolled up in it. It lights itself, so its underside is not grey."""
    r, parts = 7.4, []
    for a, b, c in ((1, .56, .56), (.56, 1, .56), (.56, .56, 1), (.84, .84, .5), (.84, .5, .84), (.5, .84, .84)):
        parts.append(box((8 - r * a, 8 - r * b, 8 - r * c), (8 + r * a, 8 + r * b, 8 + r * c), 4, glow=True))
    for x, y, z in ((1, 0, 0), (0, 1, 0), (0, 0, 1)):  # lighter plates, one on each side
        for way in (-1, 1):
            at, half = [8 + way * r * c * 1.02 for c in (x, y, z)], [.4 if c else r * .4 for c in (x, y, z)]
            parts.append(box([p - q for p, q in zip(at, half)], [p + q for p, q in zip(at, half)], 3, glow=True))
    return parts + [box((3.1, 3.1, 3.1), (12.9, 12.9, 12.9), 3, turn=("y", 45), glow=True), box((11, 11, 2.6), (13.6, 13.4, 5), 1), box((2.2, 3.8, 11), (4.8, 6.4, 13.6), 0), box((1.4, 10.6, 4), (3.4, 12.8, 6.4), 2),
                    box((7.4, 14.6, 7), (8.6, 18.4, 8.2), 14), box((6, 16.4, 5.8), (10, 18, 9.6), 12)]


def spruce():
    """A mountain spruce with snow on its branches."""
    made = [box((7, -2, 7), (9, 4, 9), 14)]
    for k, (y, r) in enumerate(((2.4, 6.6), (6.6, 5.5), (10.6, 4.4), (14.4, 3.2), (17.8, 2))):
        turn = ("y", 22.5) if k % 2 else None
        made += [box((8 - r, y, 8 - r), (8 + r, y + 2.4, 8 + r), 12 + k % 2, turn=turn), box((8 - r * .74, y + 2.2, 8 - r * .74), (8 + r * .74, y + 4.2, 8 + r * .74), 13 - k % 2, turn=turn),
                 box((8 - r * .9, y + 2.2, 8 - r * .2), (8 + r * .5, y + 2.9, 8 + r * .9), 3, turn=turn)]
    return made + [box((7.2, 21.4, 7.2), (8.8, 24, 8.8), 3)]


def fish():
    """One of the orange fish from the lake in his belly, its nose to the left."""
    return [box((3, 6, 6.6), (11.4, 10.4, 9.4), 8), box((2, 7, 7), (3.4, 9.4, 9), 8), box((4, 5.4, 6.9), (10, 6.4, 9.1), 9), box((11.2, 7.2, 7.4), (13, 9.4, 8.6), 8), box((12.8, 5.8, 7.6), (14.6, 11, 8.4), 9),
            box((5.4, 10.2, 7.5), (9, 12, 8.5), 9), box((6.6, 5.9, 6.4), (7.8, 10.5, 9.6), 3), box((3.8, 8.2, 6.3), (5, 9.4, 9.7), 15)]


def ultimate_struga():
    """The lake pouring out of his belly, a piece of its way: a ribbon of water with light lanes and drops beside it."""
    w, h = 32, 64
    u, v = plane(w, h)
    t = (v + 1) / 2
    side, wide = u - .14 * np.sin(TURN * t), .56 + .1 * np.sin(TURN * (t * 2 + .3))
    d = np.abs(side) / wide
    heat = np.where(d < 1, .3 + .3 * noise((h, w), (4, 9), 27) + .34 * (np.abs(side + .2) < .07) + .3 * (np.abs(side - .22) < .05), 0)
    heat = np.where((d > .8) & (d < 1), .92, heat)
    out, rng = paint(heat, LAKE, 9), random.Random(26)
    for _ in range(9):
        x, y, r = rng.choice((-1, 1)) * rng.uniform(.72, .92), rng.uniform(-.95, .95), rng.uniform(.05, .1)
        out = over(out, tone(np.hypot(u - x, (v - y) * 2) < r, (200, 246, 255)))
    return out


def drift():
    """What an avalanche leaves: a heap of snow with stones and the top of a spruce in it."""
    return [box((-1, -2, 1), (17, 1.6, 15), 3), box((1, -2, -1), (15, 1.2, 17), 4), box((1.6, 1, 2.4), (13.8, 3.8, 13), 3, turn=("y", 22.5)), box((3.6, 3.4, 4.6), (11, 5.8, 11), 3), box((5, 5.4, 6), (9.4, 7, 9.8), 4),
            box((12, 1, 3), (15, 3.4, 6), 1), box((1, 1, 10.6), (3.6, 2.8, 13), 0), box((11.4, 2.6, 10), (13, 6.4, 11.6), 12), box((10.6, 1.4, 9.2), (13.8, 4.2, 12.4), 13), box((11.8, 6.2, 10.4), (12.6, 7.6, 11.2), 3)]


def ultimate_gory():
    """The whole massif behind the enemies: it opens its eyes, and under them hangs a moustache of snow."""
    far, rock, dark, lit, snow, shade, eye = (92, 112, 176), TATRA[1], TATRA[2], TATRA[0], TATRA[3], TATRA[4], (92, 236, 255)
    parts = [(far, [(-1, .5), (-1, .06), (-.86, -.1), (-.72, .02), (-.56, -.2), (-.4, 0), (.4, 0), (.6, -.24), (.74, -.04), (.88, -.14), (1, .04), (1, .5)]),
             (snow, [(-.92, -.03), (-.86, -.1), (-.78, -.03), (-.86, .02)]), (snow, [(-.64, -.1), (-.56, -.2), (-.47, -.09), (-.56, -.04)]), (snow, [(.51, -.12), (.6, -.24), (.68, -.12), (.6, -.06)]), (snow, [(.82, -.08), (.88, -.14), (.95, -.05), (.88, 0)]),
             (rock, [(-.94, .5), (-.74, .2), (-.62, .24), (-.44, -.08), (-.34, -.04), (-.14, -.4), (-.04, -.34), (.1, -.47), (.24, -.3), (.32, -.34), (.46, -.02), (.58, .02), (.72, .26), (.96, .5)]),
             (lit, [(-.44, -.08), (-.14, -.4), (-.2, -.1), (-.36, .3), (-.6, .5), (-.8, .5), (-.62, .24)]), (lit, [(.1, -.47), (.0, -.2), (.06, .1), (-.04, .3), (-.1, -.2)]),
             (dark, [(.24, -.3), (.32, -.34), (.46, -.02), (.58, .02), (.72, .26), (.96, .5), (.6, .5), (.5, .2), (.3, 0)]),
             (snow, [(-.5, .03), (-.44, -.08), (-.34, -.04), (-.14, -.4), (-.04, -.34), (.1, -.47), (.24, -.3), (.32, -.34), (.44, -.07), (.34, -.12), (.28, -.02), (.2, -.16), (.1, -.06), (.02, -.18), (-.08, -.06), (-.16, -.16), (-.24, .02), (-.34, .06), (-.42, .02)]),
             (shade, [(.1, -.47), (.24, -.3), (.32, -.34), (.44, -.07), (.34, -.12), (.28, -.02), (.2, -.16), (.14, -.3)])]
    for side in (-1, 1):
        at = lambda x, y: (.02 + side * x, y)
        parts += [((20, 24, 44), [at(.07, .06), at(.27, .02), at(.29, .15), at(.09, .17)], "soft"), (eye, [at(.11, .08), at(.25, .055), at(.26, .13), at(.12, .15)]), (WHITE, [at(.17, .07), at(.22, .06), at(.22, .11), at(.17, .115)]),
                  (snow, [at(.04, .07), at(.16, -.01), at(.34, -.02)], (.07, .04)), (snow, [at(0, .27), at(.12, .24), at(.28, .29), at(.42, .42), at(.24, .41), at(.08, .36), at(0, .33)], "soft"), (shade, [at(.06, .33), at(.22, .37), at(.38, .42)], .03)]
    parts += [(lit, [(-.02, .1), (.06, .1), (.08, .24), (-.04, .24)]), (snow, (-.82, .47, .16, .05)), (snow, (.84, .48, .15, .05)), (snow, (-.4, .49, .14, .04)), (snow, (.46, .49, .16, .04))]
    return drawn(128, parts, h=64, glow=(eye, WHITE), line=.4)


def ultimate_lawina():
    """The front of an avalanche that comes straight on: rolling snow with stones and spruces in it."""
    rng = random.Random(174)
    snow, shade, deep = TATRA[3], TATRA[4], (160, 184, 226)
    parts = [(deep, (x, .2 + .1 * math.cos(x * 3), .2, .3)) for x in (-.8, -.5, -.2, .1, .4, .7)]
    for row, (y, r, colour) in enumerate(((-.12, .15, shade), (.06, .16, snow), (.22, .15, shade), (.36, .14, snow))):
        for k in range(8):
            x = -.88 + .25 * k + (.12 if row % 2 else 0)
            high = y + .16 * abs(x) ** 2 + rng.uniform(-.05, .05)
            size = r * rng.uniform(.85, 1.15)
            parts += [(deep, (x + .02, high + .035, size, size * .9)), (colour, (x, high, size, size * .88))]
            if (row, k) in ((0, 2), (1, 5), (2, 1), (2, 6)):
                parts += [(TATRA[2], (x + .1, high - .08, .085, .07)), (TATRA[0], (x + .08, high - .1, .06, .045))]
            if (row, k) in ((0, 5), (1, 1), (1, 7)):
                lean = .12 if k % 2 else -.12
                parts += [(TATRA[14], [(x, high), (x + lean * .5, high - .12)], .03), (TATRA[12], [(x - .11, high - .06), (x + .11, high - .06 + lean * .3), (x + lean * 1.3, high - .32)]), (snow, [(x + lean * .7, high - .2), (x + lean * 1.3, high - .32)], (.05, .02))]
    parts += [(snow, (rng.uniform(-.95, .95), rng.uniform(-.46, -.2), s, s)) for s in (.02, .03, .025, .02, .035, .02, .028)]
    return drawn(128, parts, h=64, line=.55)


PICTURES = {
    "ultimate_fala": (ultimate_fala, 1, 0), "ultimate_morze": (ultimate_morze, 3, 3), "ultimate_fontanna": (ultimate_fontanna, 3, 2),
    "ultimate_wyspa_s": (lambda: swatches(ISLE, .08, 3, glow=(14,)), 1, 0),
    "ultimate_zorza": (ultimate_zorza, 3, 3), "ultimate_wstega": (ultimate_wstega, 1, 0), "ultimate_poroze": (ultimate_poroze, 1, 0), "ultimate_polarna": (ultimate_polarna, 1, 0),
    "ultimate_szron": (ultimate_szron, 1, 0), "ultimate_lod_s": (lambda: swatches(FROST, .05, 4, glow=(4, 5)), 1, 0),
    "ultimate_papier_s": (lambda: swatches(PAPER, .05, 5, glow=(1, 3, 5, 11, 13)), 1, 0), "ultimate_fajerwerk": (ultimate_fajerwerk, 1, 0), "ultimate_fajerwerk_t": (ultimate_fajerwerk_t, 1, 0),
    "ultimate_zar": (ultimate_zar, 1, 0), "ultimate_platek_ognia": (ultimate_platek_ognia, 1, 0),
    "ultimate_kociol_s": (lambda: swatches(IRON, .07, 6, glow=(4, 6, 9)), 1, 0), "ultimate_zupa": (ultimate_zupa, 3, 3), "ultimate_ropucha": (ultimate_ropucha, 1, 0),
    "ultimate_jezyk": (ultimate_jezyk, 1, 0), "ultimate_chlust": (ultimate_chlust, 1, 0), "ultimate_babel": (ultimate_babel, 1, 0), "ultimate_bialy_s": (lambda: swatches(((236, 236, 236), (255, 255, 255)), .04, 7), 1, 0),
    "ultimate_strojny_s": (lambda: swatches(CLOTH, .06, 8, glow=(4,)), 1, 0), "ultimate_maska_w": (ultimate_maska_w, 1, 0), "ultimate_maska_s": (ultimate_maska_s, 1, 0), "ultimate_maska_z": (ultimate_maska_z, 1, 0),
    "ultimate_karta": (ultimate_karta, 1, 0), "ultimate_kurtyna": (ultimate_kurtyna, 1, 0), "ultimate_lambrekin": (ultimate_lambrekin, 1, 0), "ultimate_scena": (ultimate_scena, 1, 0), "ultimate_reflektor": (ultimate_reflektor, 1, 0),
    "ultimate_krolewski_s": (lambda: swatches(REGAL, .06, 9, glow=(1, 3)), 1, 0), "ultimate_zlote_pioro": (ultimate_zlote_pioro, 1, 0), "ultimate_skrzydla": (ultimate_skrzydla, 1, 0),
    "ultimate_cien": (ultimate_cien, 1, 0), "ultimate_szpony": (ultimate_szpony, 1, 0),
    "ultimate_kosmos_s": (lambda: swatches(SPACE, .06, 10, glow=(4, 15)), 1, 0), "ultimate_slonko": (ultimate_slonko, 2, 4), "ultimate_orbity": (ultimate_orbity, 1, 0), "ultimate_portal": (ultimate_portal, 1, 0),
    **{f"ultimate_leb_{name}{'_k' if bites else ''}": (lambda bites=bites, colours=colours, light=light: _spirit(bites, colours, light), 1, 0)
       for name, colours, light in (("ognia", BLAZE, (255, 110, 30)), ("lodu", RIME, (70, 170, 255)), ("gromu", VOLT, (170, 90, 255))) for bites in (False, True)},
    **{f"ultimate_kula_{name}": (lambda colours=colours, seed=seed: _fireball(colours, seed), 1, 0) for name, colours, seed in (("ognia", BLAZE, 3), ("lodu", RIME, 8), ("gromu", VOLT, 14))},
    **{f"ultimate_slup_{name}": (lambda phase, colours=colours, seed=seed: _column(colours, seed, phase), 3, 2) for name, colours, seed in (("ognia", BLAZE, 3), ("lodu", RIME, 8), ("gromu", VOLT, 14))},
    "ultimate_trzy_ognie": (ultimate_trzy_ognie, 1, 0),
    "ultimate_gejzer": (ultimate_gejzer, 2, 3), "ultimate_lawa": (ultimate_lawa, 1, 0), "ultimate_wulkan_s": (lambda: swatches(CRUST, .08, 11, glow=(2, 3, 4)), 1, 0),
    "ultimate_lew": (lambda: _lion(True), 1, 0), "ultimate_lew_z": (lambda: _lion(False), 1, 0),
    "ultimate_tatry_s": (lambda: swatches(TATRA, .06, 12, glow=(5,)), 1, 0), "ultimate_struga": (ultimate_struga, 1, 0), "ultimate_gory": (ultimate_gory, 1, 0), "ultimate_lawina": (ultimate_lawina, 1, 0),
}


def models():
    """Model name -> (its pictures, its elements) or (its pictures, its elements, its transform)."""
    made = {name: ({"t": name}, flat("t")) for name in ("ultimate_morze", "ultimate_szron", "ultimate_platek_ognia")}
    for name in ("ultimate_polarna", "ultimate_fajerwerk", "ultimate_fajerwerk_t"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    # 1.6 wide and 1 high, its foot on the ground; the second one runs to the left.
    made["ultimate_fala"] = ({"t": "ultimate_fala"}, standing("t", -4.8, 20.8, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["ultimate_fala_l"] = ({"t": "ultimate_fala"}, standing("t", -4.8, 20.8, 8, 24, (16, 0, 0, 16), (0, 16, 16, 0)), UPRIGHT)
    made["ultimate_fontanna"] = ({"t": "ultimate_fontanna"}, standing("t", 2.667, 13.333, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    for name, parts in (("ultimate_wyspa", island()), ("ultimate_smigla", mill_sails())):
        made[name] = ({"s": "ultimate_wyspa_s"}, parts)
    made["ultimate_zorza"] = ({"t": "ultimate_zorza"}, standing("t", 2.667, 13.333, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["ultimate_wstega"] = ({"t": "ultimate_wstega"}, crossed("t", .375))
    made["ultimate_poroze"] = ({"t": "ultimate_poroze"}, standing("t", -2.667, 18.667, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["ultimate_lod_zorzy"] = ({"s": "ultimate_lod_s"}, aurora_ice())
    for name, parts in (("ultimate_lampion", lantern()), ("ultimate_lampion_z", lantern(8, 9))):
        made[name] = ({"s": "ultimate_papier_s"}, parts)
    made["ultimate_zar"] = ({"t": "ultimate_zar"}, shining("t"), UPRIGHT)
    made["ultimate_kociol"] = ({"s": "ultimate_kociol_s"}, cauldron())
    made["ultimate_flaszka"] = ({"s": "ultimate_kociol_s"}, flask())
    made["ultimate_plyn"] = ({"s": "ultimate_bialy_s"}, ball(8, 7.4, 8, 4.6, 0, glow=True))
    for name in ("ultimate_zupa", "ultimate_scena", "ultimate_cien", "ultimate_szpony"):
        made[name] = ({"t": name}, flat("t"))
    made["ultimate_ropucha"] = ({"t": "ultimate_ropucha"}, standing("t", -1.6, 17.6, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["ultimate_chlust"] = ({"t": "ultimate_chlust"}, standing("t", -4, 20, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["ultimate_jezyk"] = ({"t": "ultimate_jezyk"}, crossed("t", .5))
    for name in ("ultimate_babel", "ultimate_maska_w", "ultimate_maska_s", "ultimate_maska_z"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["ultimate_karta"] = ({"t": "ultimate_karta"}, [e for turn in (None, ("x", 22.5)) for e in (dict(flat("t")[0], **{"from": [2.667, 8, 0], "to": [13.333, 8, 16]}, **({"rotation": {"axis": turn[0], "angle": turn[1], "origin": [8, 8, 8]}} if turn else {})),)])
    made["ultimate_karta_stoi"] = ({"t": "ultimate_karta"}, standing("t", 2.667, 13.333, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # The halves of the curtain hang at the outer ends of the stage and are 1 wide and 1.5 high.
    made["ultimate_kurtyna_l"] = ({"t": "ultimate_kurtyna"}, standing("t", 0, 16, 8, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["ultimate_kurtyna_p"] = ({"t": "ultimate_kurtyna"}, standing("t", 0, 16, 8, 32, (16, 0, 0, 16), (0, 16, 16, 0)), UPRIGHT)
    made["ultimate_lambrekin"] = ({"t": "ultimate_lambrekin"}, strip("t", 2, .5), UPRIGHT)
    made["ultimate_reflektor"] = ({"t": "ultimate_reflektor"}, standing("t", -1, 17, 8, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    for name, parts in (("ultimate_pudelko", jack_box()), ("ultimate_sprezyna", coil()), ("ultimate_konfetti", confetti())):
        made[name] = ({"s": "ultimate_strojny_s"}, parts)
    made["ultimate_kopia"] = ({"s": "ultimate_krolewski_s"}, lance())
    made["ultimate_zlote_pioro"] = ({"t": "ultimate_zlote_pioro"}, crossed("t", .5))
    made["ultimate_skrzydla"] = ({"t": "ultimate_skrzydla"}, standing("t", -2.667, 18.667, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    for name, parts in (("ultimate_macka", tentacle()), ("ultimate_planeta_morska", planet_sea()), ("ultimate_planeta_z_kregiem", planet_ring()), ("ultimate_planeta_lodowa", planet_ice())):
        made[name] = ({"s": "ultimate_kosmos_s"}, parts)
    for name in ("ultimate_orbity", "ultimate_portal", "ultimate_trzy_ognie", "ultimate_lawa"):
        made[name] = ({"t": name}, flat("t"))
    for name in ("ultimate_slonko", *(name for name in PICTURES if name.startswith(("ultimate_leb_", "ultimate_kula_")))):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    for name in ("ultimate_leb_lodu", "ultimate_leb_lodu_k"):  # this one comes from the right and looks left
        made[name] = ({"t": name}, standing("t", 0, 16, 0, 16, (16, 0, 0, 16), (0, 16, 16, 0)), UPRIGHT)
    for name in (name for name in PICTURES if name.startswith("ultimate_slup_")):
        made[name] = ({"t": name}, standing("t", 0, 16, 8, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["ultimate_gejzer"] = ({"t": "ultimate_gejzer"}, standing("t", 0, 16, 8, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["ultimate_obrecz"] = ({"s": "ultimate_wulkan_s"}, lava_hoop())
    for name in ("ultimate_lew", "ultimate_lew_z"):
        made[name] = ({"t": name}, standing("t", -1.333, 17.333, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    for name, parts in (("ultimate_turnia", crag()), ("ultimate_sniezka", snowball()), ("ultimate_swierk", spruce()), ("ultimate_rybka", fish()), ("ultimate_zaspa", drift())):
        made[name] = ({"s": "ultimate_tatry_s"}, parts)
    made["ultimate_struga"] = ({"t": "ultimate_struga"}, crossed("t", .5))
    for name in ("ultimate_gory", "ultimate_lawina"):
        made[name] = ({"t": name}, standing("t", -8, 24, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    return made
