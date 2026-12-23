"""Shapes of the attacks of the companions of the wild forest, 15 to 29. See `legendy_companion_attacks.py`.

Everything here grows, rustles or runs: leaves, moss, bark, honey and forest light. Creatures are drawn with a dark line
around them, so that green stays readable on green grass.
"""

import math
import random

import numpy as np

from legendy_attack_kit import (TURN, UPRIGHT, bolt, box, crossed, drawn, face, fbm, flat, grid, halo, over, paint, plane, recolored,
                                sheet_of, soft, standing, swatches, tilted, tone)

BARK, BARK_LIGHT, BARK_DARK = (112, 76, 46), (152, 108, 66), (74, 49, 32)
LEAF, LEAF_LIGHT, LEAF_DARK = (92, 164, 58), (150, 214, 84), (52, 108, 46)
CREAM, GOLD, INK = (244, 234, 204), (250, 204, 84), (28, 24, 26)


# ---------------------------------------------------------------- brushes

def leaf(x, y, size, turn, wide=.42):
    """The outline of a pointed leaf, `turn` in degrees to the right of straight up."""
    c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
    points = [(0, -1), (wide * .8, -.42), (wide, .1), (wide * .6, .6), (0, 1), (-wide * .6, .6), (-wide, .1), (-wide * .8, -.42)]
    return [(x + size * (a * c - b * s), y + size * (a * s + b * c)) for a, b in points]


def coat(figure, colours, seed, size=.1, gap=.085, turn=(-96, 24), w=96, h=None):
    """Leaves that cover a figure like fur, as parts for `drawn`. `colours` go from the shaded belly to the lit back,
    `turn` is which way the leaves point and how unevenly."""
    pixels, rng = drawn(w, figure, h=h, line=None), random.Random(seed)
    h, solid = pixels.shape[0], pixels[..., 3] > 0
    parts = []
    step = max(1, round(gap * w / 2))
    for col in range(step // 2, w, step):  # from the tail to the head, so that every leaf lies over the one behind it
        rows = np.where(solid[:, col])[0]
        if not len(rows):
            continue
        for row in range(rows[0], rows[-1] + 1, step):
            r, c = row + rng.uniform(-.5, .5) * step, col + rng.uniform(-.5, .5) * step
            if not solid[min(h - 1, max(0, int(r))), min(w - 1, max(0, int(c)))]:
                continue
            up = 1 - (r - rows[0]) / max(rows[-1] - rows[0], 1)
            pick = min(len(colours) - 1, max(0, int((up + rng.uniform(-.28, .28)) * len(colours))))
            parts.append((colours[pick], leaf((c + .5) / w * 2 - 1, (r + .5 - h / 2) / w * 2, size * rng.uniform(.8, 1.2), turn[0] + rng.uniform(-1, 1) * turn[1])))
    return parts


# ---------------------------------------------------------------- 15 the wolf with antlers: he never hunts alone

FUR, FUR_DARK, HORN = (116, 98, 104), (78, 64, 74), (232, 214, 170)
GREENS = ((44, 92, 44), (62, 122, 48), (86, 156, 54), (122, 190, 66), (168, 220, 92))


def wolf(phase):
    """A wolf in full run to the right, his antlers laid back; two steps make a gallop. The body, and what lies over it."""
    if phase < .5:  # stretched out in the air
        legs = ([(.34, .04), (.5, .26), (.74, .44)], [(-.4, .02), (-.42, .26), (-.6, .36), (-.76, .54)],
                [(.36, .04), (.6, .2), (.93, .3)], [(-.42, .0), (-.5, .22), (-.74, .27), (-.95, .4)])
        lift, back, tail = -.02, -.13, [(-.5, -.06), (-.72, -.2), (-.98, -.26), (-.8, -.04), (-.54, .08)]
    else:  # gathered under himself
        legs = ([(.36, .08), (.44, .32), (.28, .52)], [(-.38, .04), (-.24, .28), (-.36, .42), (-.16, .56)],
                [(.32, .08), (.3, .34), (.04, .46)], [(-.42, .0), (-.16, .22), (-.24, .4), (.04, .52)])
        lift, back, tail = .02, -.2, [(-.5, -.08), (-.74, -.12), (-.98, .0), (-.78, .08), (-.54, .08)]
    up = lambda *points: [(x, y + lift) for x, y in points]
    far = [(FUR_DARK, up(*legs[0]), (.13, .07)), (FUR_DARK, up(*legs[1]), (.17, .07))]
    body = [(FUR, up(*tail), "soft"),
            (FUR, up((-.6, .02), (-.46, back), (-.06, back - .01), (.28, -.2), (.5, -.12), (.46, .12), (.22, .2), (-.1, .08), (-.36, .14), (-.56, .14)), "soft"),
            (FUR, up((.14, -.14), (.36, -.32), (.58, -.12), (.46, .14), (.26, .14)), "soft"), (FUR, up(*legs[2]), (.17, .075)), (FUR, up(*legs[3]), (.24, .075))]
    head = [(HORN, up((.5, -.32), (.36, -.44), (.08, -.46)), (.075, .03)), (HORN, up((.38, -.42), (.4, -.6)), (.05, .025)), (HORN, up((.24, -.45), (.2, -.6)), (.05, .025)),
            (FUR_DARK, up((.36, -.24), (.32, -.46), (.52, -.32))),
            ((132, 34, 44), up((.64, -.12), (.88, -.1), (.8, .02), (.62, .0)), "soft"),
            (FUR, up((.5, -.06), (.62, -.0), (.82, .04), (.76, .11), (.54, .1)), "soft"),
            (FUR, up((.34, -.24), (.5, -.35), (.68, -.3), (.96, -.17), (.95, -.09), (.72, -.07), (.5, -.02), (.36, -.06)), "soft"),
            (CREAM, up((.74, -.09), (.79, -.09), (.765, -.0))), (CREAM, up((.86, -.1), (.91, -.1), (.885, .0))), (CREAM, up((.7, .02), (.75, .03), (.73, -.05))),
            (INK, (.95, -.15 + lift, .04, .036)), (GOLD, up((.6, -.24), (.73, -.2), (.62, -.15)))]
    return far, body, head


def knieja_wilk(phase=0.0):
    """One of the two wolves of leaves that run beside him."""
    far, body, head = wolf(phase)
    dark = [(LEAF_DARK if colour == FUR_DARK else LEAF if colour == FUR else colour, *rest) for colour, *rest in far + body]
    face = [(LEAF_LIGHT if colour == FUR else LEAF_DARK if colour == FUR_DARK else colour, *rest) for colour, *rest in head]
    return drawn(96, dark + coat(body, GREENS, 5) + face, h=64, glow=(GOLD,))


# The light of the forest, from its faint outer edge to its hot core.
PALE = ((0, 16, 66, 34, 0), (.1, 24, 86, 44, .8), (.26, 62, 160, 78, 1), (.42, 128, 220, 108, 1), (.56, 190, 250, 148, 1), (.76, 236, 255, 204, 1), (1, 255, 255, 250, 1))


def knieja_wilk_swiatla(phase=0.0):
    """A wolf of the pack that comes when he howls."""
    far, body, head = wolf(phase)
    return halo(recolored(drawn(96, far + body + head, h=64, glow=(GOLD,), light=.4), PALE), (170, 255, 130), 4, .6)


def knieja_wycie():
    """The spirit of the forest howls with him: the head and the mane of a huge wolf, his snout to the sky."""
    mane = [(FUR_DARK, [(-.78, 1.1), (-.8, .5), (-.62, .06), (-.3, -.2), (.1, .1), (.4, .5), (.42, 1.1)], "soft")]
    for x, y, turn, size in ((-.74, .3, -128, .2), (-.8, .56, -122, .22), (-.78, .84, -118, .22), (-.56, .06, -132, .18), (-.5, .42, -150, .2), (-.46, .74, -148, .22),
                             (-.2, .3, -166, .18), (-.16, .62, -168, .22), (.12, .5, 172, .18), (.14, .8, 170, .22), (.34, .56, 156, .16), (.38, .84, 160, .2)):
        mane.append((FUR if x + y < .5 else FUR_DARK, leaf(x, y, size, turn, .5)))
    horns = [(HORN, [(-.2, -.24), (-.5, -.4), (-.7, -.68), (-.7, -.92)], (.1, .035)), (HORN, [(-.5, -.41), (-.8, -.46), (-.93, -.6)], (.065, .03)),
             (HORN, [(-.6, -.54), (-.46, -.7), (-.44, -.9)], (.06, .03)), (HORN, [(-.32, -.32), (-.26, -.5), (-.28, -.66)], (.055, .028))]
    head = [((132, 34, 44), [(.2, -.16), (.44, -.6), (.6, -.6), (.42, -.12)], "soft"),
            (FUR, [(.1, .14), (.3, -.06), (.52, -.42), (.68, -.6), (.74, -.5), (.62, -.2), (.44, .1), (.2, .3)], "soft"),
            (FUR, [(-.42, .02), (-.36, -.22), (-.14, -.36), (.08, -.46), (.3, -.84), (.42, -.95), (.52, -.9), (.5, -.72), (.34, -.34), (.2, -.08), (-.02, .14), (-.26, .2)], "soft"),
            (FUR_DARK, [(-.24, -.2), (-.62, -.2), (-.42, .06)]), (CREAM, [(.42, -.66), (.5, -.7), (.52, -.52)]), (CREAM, [(.34, -.44), (.42, -.5), (.43, -.34)]),
            (CREAM, [(.5, -.36), (.58, -.44), (.46, -.52)]), (INK, (.44, -.91, .075, .06, -40)), (INK, [(-.02, -.3), (.06, -.24), (.14, -.28)], .045)]
    return halo(recolored(drawn(96, mane + horns + head, light=.4), PALE), (170, 255, 130), 5, .6)


def knieja_poroze():
    """Antlers that burst out of the ground, with moss where they left it."""
    tines = [(HORN, [(.06, .7), (.3, .42), (.46, .02), (.4, -.5)], (.15, .035)), (HORN, [(.24, .48), (.1, .2), (.12, -.12)], (.09, .03)), (HORN, [(.42, .22), (.66, .06), (.72, -.26)], (.09, .03)),
             (HORN, [(.46, -.06), (.24, -.24), (.22, -.54)], (.07, .03)), (HORN, [(.34, .38), (.7, .34), (.9, .1)], (.08, .03))]
    moss = [(LEAF_DARK, [(.0, .5), (.34, .48), (.5, .7), (0, .7)], "soft"), (LEAF, leaf(.14, .5, .16, 30)), (LEAF_LIGHT, leaf(.36, .52, .14, 62)), (LEAF, leaf(.44, .14, .1, 70)),
            (LEAF_LIGHT, leaf(.3, .34, .1, -30)), (LEAF_LIGHT, leaf(.02, .5, .13, 0))]
    return drawn(96, tines + moss, h=64, mirror=True)


# ---------------------------------------------------------------- leaves that take the colours of whoever moves them (tint)

WHITE, GREY = (252, 252, 252), (190, 190, 190)
OAK = [(0, -.97), (.2, -.9), (.26, -.7), (.13, -.52), (.46, -.6), (.56, -.4), (.24, -.16), (.62, -.2), (.74, .04), (.28, .2), (.5, .26), (.5, .46), (.12, .56), (.06, .64), (.05, .97)]


def knieja_listek():
    """One leaf."""
    return drawn(32, [(WHITE, leaf(0, 0, .9, 24, .5)), (GREY, [(-.3, .66), (.28, -.6)], .1), (GREY, [(-.06, .12), (.3, .06)], .07), (GREY, [(-.06, .12), (-.3, -.22)], .07)])


def oak(x, y, size, turn):
    c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
    return [(x + size * (a * c - b * s), y + size * (a * s + b * c)) for a, b in OAK + [(-a, b) for a, b in reversed(OAK)]]


def knieja_lisc_debu():
    """One leaf of an oak."""
    return drawn(32, [(WHITE, oak(0, 0, 1, 14)), (GREY, [(-.2, .8), (.18, -.66)], .09), (GREY, [(-.06, .22), (.34, .08)], .07), (GREY, [(-.06, .22), (-.34, -.12)], .07)])


def scattered(shape, seed, rings, n=96):
    """Leaves that are blown apart from the middle, lying on the ground."""
    rng, parts = random.Random(seed), []
    for count, away, size in rings:
        for k in range(count):
            a = TURN * (k + rng.uniform(-.3, .3)) / count
            r = away * rng.uniform(.9, 1.08)
            grey = rng.choice((WHITE, (224, 224, 224), GREY))
            x, y, turn = math.sin(a) * r, -math.cos(a) * r, math.degrees(a) + rng.uniform(20, 70)
            long = size * rng.uniform(.8, 1.15)
            parts.append((grey, shape(x, y, long, turn)))
            c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
            parts.append((tuple(int(v * .76) for v in grey), [(x - s * long * -.7, y + c * long * .7 * 1), (x + s * long * .6, y - c * long * .6)], .03))
    return drawn(n, parts)


def knieja_liscie_krag():
    """A ring of leaves that a voice or a whirl pushes away over the ground."""
    return scattered(leaf, 3, ((17, .8, .16), (12, .56, .13)))


# ---------------------------------------------------------------- 16 the honey bee: she dances, she works, she stings

HONEY = ((0, 120, 58, 4, 0), (.12, 146, 74, 8, .7), (.32, 214, 124, 16, .96), (.54, 250, 178, 34, 1), (.76, 255, 222, 96, 1), (1, 255, 250, 214, 1))
YELLOW, AMBER, STRIPE = (252, 200, 52), (226, 142, 28), (58, 38, 30)


def knieja_pszczolka(phase=0.0):
    """One of the small bees of her swarm, on its way to the right."""
    wing = [(.02, -.2), (-.34, -.86), (-.02, -.96), (.24, -.3)] if phase < .5 else [(.02, -.16), (-.62, -.5), (-.5, -.12), (.1, .0)]
    return drawn(32, [(STRIPE, [(-.7, .1), (-.98, .16), (-.7, .28)]), (YELLOW, (-.08, .16, .68, .46)), (STRIPE, [(-.44, -.2), (-.28, -.27), (-.28, .59), (-.44, .52)]),
                      (STRIPE, [(-.1, -.3), (.08, -.3), (.08, .62), (-.1, .62)]), (YELLOW, (.48, .1, .38, .4)), (INK, (.62, .02, .1, .14)), ((255, 140, 130), (.52, .3, .12, .07)),
                      (STRIPE, [(.56, -.24), (.66, -.56), (.86, -.6)], .1), ((236, 246, 250), wing, "soft")])


def knieja_plaster():
    """A slab of honeycomb with honey in its cells; some of them are sealed with wax."""
    n = 96
    u, v = grid(n)
    size = .147  # half the width of a cell
    q, r = (u * math.sqrt(3) / 3 - v / 3) / (size * 1.1547), (v * 2 / 3) / (size * 1.1547)
    x, z = q, r
    y = -x - z
    rx, ry, rz = np.round(x), np.round(y), np.round(z)
    dx, dy, dz = np.abs(rx - x), np.abs(ry - y), np.abs(rz - z)
    rx = np.where((dx > dy) & (dx > dz), -ry - rz, rx)
    rz = np.where((dz >= dx) & (dz >= dy), -rx - ry, rz)
    cx, cy = size * 1.1547 * math.sqrt(3) * (rx + rz / 2), size * 1.1547 * 1.5 * rz
    a, b = np.abs(u - cx), np.abs(v - cy)
    edge = 1 - np.maximum(a, a * .5 + b * .8660) / size  # 0 on the wax walls, 1 in the middle of a cell
    ring = np.maximum(np.maximum(np.abs(rx), np.abs(rz)), np.abs(rx + rz)).astype(int)
    rng = np.random.default_rng(4)
    kind = rng.random((41, 41))[(rx + 20).astype(int), (rz + 20).astype(int)]
    there = (ring < 3) | (ring == 3) & (kind > .3)
    wall = edge < .2
    lit = (v - cy) * -.5 - (u - cx) * .35
    honey = .4 + .22 * (lit / size) + np.where((edge > .24) & (edge < .5) & (lit > .3 * size), .3, 0)
    wax = .72 + .16 * (lit / size)
    heat = np.where(wall, .82 + .16 * (lit > 0), np.where(kind > .72, wax, honey))
    rim = there & ~(np.roll(there, 1, 0) & np.roll(there, -1, 0) & np.roll(there, 1, 1) & np.roll(there, -1, 1))
    out = paint(np.where(there, heat, 0), HONEY, 11)
    out[rim & there, :3] = np.array((112, 58, 14)) / 255
    return out


def knieja_lep():
    """Honey that has caught somebody's feet: it pulls threads."""
    drip, shine = (250, 182, 38), (255, 236, 150)
    threads = [(drip, [(x, .5), (x * .9 + lean, .5 - tall * .55), (x * .72, .5 - tall)], (.13, .05)) for x, tall, lean in
               ((-.62, .62, .06), (-.36, .92, -.05), (-.06, .74, .05), (.24, 1.06, .04), (.5, .8, -.06), (.72, .5, .0))]
    return drawn(64, threads + [(drip, [(-.96, .7), (-.86, .42), (-.6, .3), (-.3, .34), (0, .24), (.32, .3), (.62, .28), (.88, .44), (.96, .7)], "soft"),
                                (AMBER, [(-.9, .74), (-.5, .56), (.1, .6), (.6, .54), (.92, .74)], "soft"),
                                (shine, [(-.66, .4), (-.44, .38)], .07), (shine, [(.1, .34), (.34, .38)], .07), (shine, (-.32, -.02, .03, .1)), (shine, (.27, -.1, .03, .12))], h=48)


def sting():
    """The great golden sting: rings of amber that get narrower and narrower, and a point that glows."""
    parts, y = [], 32.0
    for k, (wide, high) in enumerate(((7.6, 5), (6.6, 5), (5.6, 5.5), (4.6, 6), (3.6, 6.5), (2.6, 7), (1.6, 7))):
        y -= high
        for turn in (None, ("y", 45)):
            half = wide / 2 if turn is None else wide / 2 * .94
            parts.append(box((8 - half, y, 8 - half), (8 + half, y + high, 8 + half), (0, 1, 2)[k % 3] if k < 5 else 3, turn, glow=k > 3))
        if k < 5:
            band = wide / 2 + .5
            parts.append(box((8 - band, y + high - 1.2, 8 - band), (8 + band, y + high, 8 + band), 4))
    parts.append(box((7.5, y - 3.5, 7.5), (8.5, y, 8.5), 5, glow=True))
    return parts


# ---------------------------------------------------------------- 17 the rosy axolotl: everything is a game

ROSE, ROSE_LIGHT, ROSE_DEEP, ROSE_PALE = (246, 116, 160), (255, 170, 198), (206, 58, 112), (255, 222, 232)


def knieja_banka():
    """A bubble: hardly there, but its rim shines in many colours."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    out = np.zeros((n, n, 4))
    skin = np.array(((255, 150, 196), (255, 196, 170), (255, 232, 214), (232, 176, 246), (190, 196, 255), (255, 150, 196)), float)
    at = np.floor(((a + .16 * np.sin(TURN * a * 2)) % 1) * 15) / 3
    k = at.astype(int)
    hue = skin[k] * (1 - (at - k))[..., None] + skin[k + 1] * (at - k)[..., None]
    out[..., :3] = hue / 255
    out[..., 3] = np.where(r < .95, .26 + .3 * np.clip((r - .45) / .5, 0, 1) ** 2, 0)
    rim = (r > .84) & (r < .95)
    out[..., 3] = np.where(rim, .95, out[..., 3])
    out[..., :3] = np.where((rim & (r > .92))[..., None], hue / 255 * .72, out[..., :3])
    # The light of the sky at the top left and what it throws back at the bottom right.
    shine = (np.abs(r - .72) < .05) & (np.abs(a - .625) < .085) | (np.hypot(u + .22, v + .66) < .045)
    back = (np.abs(r - .76) < .028) & (np.abs(a - .125) < .07)
    out[shine] = (1, 1, 1, .95)
    out[back] = (1, .93, .96, .7)
    return out


def petal(x, y, size, turn, wide=.9):
    """The outline of a petal of a rose, its foot at (x, y)."""
    c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
    points = [(0, 0), (wide * .52, -.32), (wide * .6, -.74), (wide * .3, -1), (0, -.92), (-wide * .3, -1), (-wide * .6, -.74), (-wide * .52, -.32)]
    return [(x + size * (a * c - b * s), y + size * (a * s + b * c)) for a, b in points]


def knieja_platek():
    """One petal."""
    return drawn(32, [(ROSE, petal(-.1, .84, 1.66, 8, .8), "soft"), (ROSE_LIGHT, petal(-.06, .24, .92, 6, .8), "soft"), (ROSE_DEEP, [(-.08, .76), (.0, .1)], .1)])


def knieja_roza():
    """An open rose: three rounds of petals and a bud in the middle, on five leaves."""
    parts = [((74, 150, 70) if k % 2 else (56, 124, 60), leaf(math.sin(TURN * k / 5 + .6) * .66, -math.cos(TURN * k / 5 + .6) * .66, .34, math.degrees(TURN * k / 5 + .6), .5)) for k in range(5)]
    for count, reach, first, colours in ((6, .86, 0, (ROSE_DEEP, (222, 78, 128))), (6, .66, 30, (ROSE, (238, 98, 146))), (5, .47, 8, (ROSE_LIGHT, (252, 148, 184)))):
        for k in range(count):
            parts.append((colours[k % 2], petal(0, 0, reach, first + 360 * k / count, 1.0), "soft"))
    parts += [(ROSE, (0, 0, .23, .22)), (ROSE_PALE, [(-.15, .0), (-.06, -.14), (.1, -.1), (.13, .05), (.0, .11), (-.07, .02), (.03, -.03)], .055), (ROSE_DEEP, [(-.1, .06), (-.03, -.07), (.06, -.05), (.05, .04)], .04)]
    return drawn(96, parts)


def knieja_kaluza():
    """A puddle that is deeper than it looks."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    edge = .8 + .07 * np.sin(3 * a + .6) + .05 * np.sin(5 * a + 2) + .03 * np.sin(8 * a)
    d = r / edge
    water = ((0, 176, 44, 104, 0), (.2, 190, 56, 116, 1), (.45, 238, 104, 154, 1), (.7, 255, 164, 196, 1), (.9, 255, 222, 234, 1), (1, 255, 255, 255, 1))
    heat = np.where(d < 1, .3 + .22 * d ** 2, 0)
    heat = np.where((d < 1) & (d > .9), .92, heat)
    for ring in (.32, .62):
        heat = np.where((np.abs(d - ring) < .035) & (np.sin(a * 2 + ring * 9) > -.5), .74, heat)
    return paint(heat, water, 10)


def knieja_chlup():
    """The splash he comes out of: a crown of rosy water, drops, and petals that go with it."""
    parts = []
    for x, top, lean, wide in ((-.6, -.12, -.3, .1), (.6, -.16, .3, .1), (-.4, -.52, -.24, .13), (.42, -.46, .26, .13), (-.2, -.24, -.1, .13), (.2, -.3, .1, .13), (0, -.72, .02, .17)):
        parts.append((ROSE if abs(x) > .3 else ROSE_LIGHT, [(x * .8 - wide, .9), (x * .9 + lean * .3 - wide * .8, .3), (x + lean - .02, top), (x + lean + .03, top), (x * .9 + lean * .3 + wide * .8, .3), (x * .8 + wide, .9)], "soft"))
        parts.append((ROSE_PALE, (x + lean * 1.16, top - .1, wide * .5, wide * .56)))
    parts += [(ROSE_DEEP, [(-.86, .98), (-.72, .66), (-.3, .56), (0, .62), (.34, .56), (.72, .68), (.86, .98)], "soft"), (ROSE_LIGHT, [(-.62, .76), (-.3, .66), (-.06, .7)], .06), (ROSE_PALE, [(.16, .72), (.42, .68)], .05)]
    for x, y, turn in ((-.78, -.34, -40), (.8, -.42, 36), (.3, -.86, 70), (-.34, -.8, -64)):
        parts.append((ROSE_DEEP, petal(x, y, .2, turn, 1), "soft"))
    return drawn(96, parts)


# ---------------------------------------------------------------- 18 the fern sprout: a shy child that tries very hard

SPROUT, SPROUT_LIGHT, SPROUT_DARK, TIP = (124, 190, 60), (176, 226, 92), (70, 132, 52), (252, 222, 90)


def knieja_nasionko():
    """A seed with its first leaf."""
    return drawn(32, [(SPROUT, leaf(.2, -.58, .34, 40, .6)), (BARK_LIGHT, [(0, -.42), (.52, .1), (.4, .72), (0, .92), (-.4, .72), (-.52, .1)], "soft"), (BARK, [(-.02, -.3), (-.1, .3), (0, .86)], .1), (CREAM, (-.22, .1, .1, .16, 20))])


def knieja_ped():
    """What comes out of it: a shoot whose tip is still rolled up."""
    curl = [(.0, .98), (-.1, .5), (-.04, .02), (.14, -.36), (.1, -.7), (-.16, -.82), (-.36, -.64), (-.3, -.42), (-.12, -.42), (-.1, -.56)]
    parts = [(SPROUT_DARK, leaf(-.44, .42, .4, -62, .5)), (SPROUT, leaf(.42, .5, .4, 58, .5)), (SPROUT, leaf(-.36, .04, .28, -50, .5)), (SPROUT_LIGHT, leaf(.4, .0, .3, 48, .5)), (SPROUT_LIGHT, leaf(.44, -.36, .22, 40, .5)),
             (SPROUT_DARK, curl, (.24, .1)), (SPROUT, [(x - .02, y - .02) for x, y in curl], (.15, .06)), (TIP, (-.14, -.54, .08, .08))]
    return drawn(64, parts)


def knieja_pak():
    """He grew into a bud as large as the enemy, and still blushes."""
    sides = [(SPROUT_DARK, [(-.14, .96), (-.74, .72), (-.86, .2), (-.6, -.3), (-.2, -.66), (-.1, .1)], "soft"), (SPROUT_DARK, [(.14, .96), (.74, .72), (.86, .2), (.6, -.3), (.2, -.66), (.1, .1)], "soft")]
    inner = [(SPROUT, [(0, .98), (-.52, .84), (-.66, .3), (-.42, -.26), (0, -.78), (.42, -.26), (.66, .3), (.52, .84)], "soft"),
             (SPROUT_LIGHT, [(-.02, -.7), (-.3, -.24), (-.42, .1), (-.18, -.06), (0, -.3), (.18, -.06), (.42, .1), (.3, -.24)], "soft"),
             (TIP, [(0, -.98), (-.17, -.66), (0, -.5), (.17, -.66)], "soft"), (TIP, leaf(-.2, -.76, .2, -36, .5)), (TIP, leaf(.2, -.76, .2, 36, .5))]
    face = [(INK, [(-.36, .3), (-.27, .38), (-.17, .3)], .055), (INK, [(.17, .3), (.27, .38), (.36, .3)], .055), ((255, 150, 140), (-.42, .5, .1, .06)), ((255, 150, 140), (.42, .5, .1, .06)), (INK, [(-.08, .5), (0, .56), (.08, .5)], .05)]
    leaves = [(SPROUT_DARK, leaf(-.6, .84, .4, -78, .4)), (SPROUT_DARK, leaf(.6, .84, .4, 78, .4)), (SPROUT, leaf(-.34, .92, .3, -64, .4)), (SPROUT, leaf(.34, .92, .3, 64, .4))]
    return drawn(96, sides + inner + face + leaves)


def frond(w, h, seed, tip=TIP, colours=(SPROUT_DARK, SPROUT, SPROUT_LIGHT), pairs=15, bend=.1, reach=.95):
    """A leaf of a fern that stands upright, its foot at the bottom: close pairs of leaflets, the longest below the middle,
    and a tip that is still rolled up."""
    tall, rng = h / w, random.Random(seed)
    spine = lambda t: (bend * math.sin(t * 2.8), tall * (.99 - 1.84 * t))
    parts = [(colours[0], [spine(k / 12) for k in range(13)], (.12, .05))]
    for k in range(pairs - 1, -1, -1):  # from the tip down, so that every pair lies over the one above it
        t = .09 + .86 * k / pairs
        x, y = spine(t)
        long = reach * math.sin(math.pi * min(1, .2 + t * .8)) ** .75
        for side in (-1, 1):
            turn = side * (80 - 42 * t + rng.uniform(-3, 3))
            c, s = math.sin(math.radians(turn)), math.cos(math.radians(turn))
            half = long * .53
            parts.append((colours[1] if (k + (side > 0)) % 2 else colours[0], leaf(x + c * half * .94, y - s * half * .94, half, turn, max(.2, .085 / max(half, .05)))))
            parts.append((colours[2], [(x + c * .04, y - s * .04), (x + c * long * .74, y - s * long * .74)], .045))
    parts.append((colours[2], [spine(k / 12) for k in range(13)], (.06, .03)))
    x, y = spine(1)
    parts += [(colours[0], [(x, y + .1), (x + .03, y - .06), (x + .12, y - .1), (x + .15, y), (x + .08, y + .02)], (.09, .05)), (tip, (x + .09, y - .02, .045, .045))]
    return drawn(w, parts, h=h)


def knieja_lisc_olbrzym():
    """The leaf he hits with at the very end, as tall as a house."""
    return frond(64, 128, 8)


# ---------------------------------------------------------------- 19 the tawny owl of the oaks: nobody hears him come

FEATHER, DUSK = (206, 158, 84), (24, 28, 24)
LIGHT_CLAW = ((0, 110, 62, 10, 0), (.12, 156, 96, 24, .85), (.3, 244, 190, 84, 1), (.5, 255, 226, 150, 1), (.7, 255, 244, 208, 1), (1, 255, 255, 250, 1))


def knieja_cien_sowy():
    """All one sees of him before he strikes: his shadow on the ground, on its way up the picture."""
    wing = [(.0, -.26), (.22, -.36), (.5, -.46), (.78, -.4), (.97, -.18), (.99, .06), (.86, .0), (.88, .2), (.73, .12), (.73, .3), (.58, .2), (.56, .36), (.42, .24), (.36, .36), (.2, .26), (.0, .3)]
    out = drawn(64, [(DUSK, wing), (DUSK, [(.0, .1), (.12, .16), (.26, .7), (.17, .62), (.12, .74), (.05, .64), (.0, .76)]), (DUSK, (0, -.44, .27, .26))], mirror=True, line=None, light=0)
    out[..., 3] *= .62
    return out


def knieja_debowy_krag():
    """A ring of oak leaves that his voice pushes together."""
    return scattered(oak, 9, ((14, .8, .19), (10, .52, .16)))


def knieja_wir(phase=0.0):
    """A whirl of oak leaves he hides in: bands of leaves around a funnel that is wide at the top."""
    rng, back, front = random.Random(21), [], []
    for row, (y, wide) in enumerate(((-1.2, .84), (-.82, .72), (-.42, .6), (-.02, .48), (.36, .38), (.72, .28), (1.08, .18))):
        many = 7 - row // 2
        for k in range(many):
            a = TURN * ((k + phase + row * .37) / many) + rng.uniform(-.1, .1)
            x, z = math.sin(a) * wide, math.cos(a)
            grey = WHITE if z > .3 else (208, 208, 208) if z > -.3 else (150, 150, 150)
            size = (.25 if z > 0 else .19) * (1 - row * .05)
            one = (grey, oak(x, y + z * .13, size, 70 + 26 * math.sin(a) + rng.uniform(-24, 24)))
            (front if z > 0 else back).append(one)
    lines = [((232, 232, 232), [(-wide * .96, y + .02), (-wide * .5, y + .15), (wide * .3, y + .17), (wide * .9, y + .04)], (.02, .05)) for y, wide in ((-1.0, .8), (-.24, .56), (.54, .34))]
    return drawn(64, back + lines + front, h=96)


def owl_eyes(shut):
    parts = [((34, 26, 22), [(.06, -.12), (.2, -.4), (.52, -.47), (.86, -.32), (.97, -.02), (.9, .28), (.62, .46), (.28, .4), (.08, .18)], "soft")]
    if shut:
        parts += [((120, 78, 30), (.52, .0, .38, .36)), ((156, 104, 44), [(.16, -.02), (.3, -.28), (.56, -.36), (.82, -.2), (.9, .04), (.52, -.04)], "soft"),
                  ((255, 214, 90), [(.18, .06), (.36, .2), (.54, .24), (.72, .2), (.87, .06)], (.055, .04))]
    else:
        parts += [((226, 140, 26), (.52, .0, .38, .38)), ((255, 206, 58), (.52, .0, .33, .33)), ((255, 238, 140), (.52, .06, .25, .24)), ((255, 206, 58), (.52, -.02, .22, .22)),
                  (INK, (.52, -.01, .17, .19)), ((255, 255, 255), (.45, -.1, .05, .05))]
    parts += [(BARK, [(.04, -.16), (.3, -.38), (.64, -.46), (.96, -.41), (.7, -.31), (.36, -.21), (.1, .02)], "soft"), (BARK_LIGHT, [(.1, -.16), (.34, -.34), (.7, -.41)], (.05, .03)),
              ((240, 176, 60), [(.0, .1), (.09, .16), (.05, .36), (.0, .46)])]
    return halo(drawn(96, parts, h=48, mirror=True, glow=((226, 140, 26), (255, 206, 58), (255, 238, 140), (255, 255, 255), (255, 214, 90))), (255, 200, 70), 4, .55)


def knieja_oczy():
    """The eyes that light up in the crowns of the trees."""
    return owl_eyes(False)


def knieja_oczy_z():
    """The same eyes when they blink."""
    return owl_eyes(True)


def knieja_szpon():
    """A talon of light under a tuft of feathers, its root at the top, the point curved to the left."""
    claw = [(.26, -1.5), (.7, -1.2), (.86, -.5), (.72, .3), (.34, 1.06), (-.24, 1.62), (-.96, 1.94), (-.44, 1.3), (-.1, .6), (.06, -.1), (.02, -.8), (-.1, -1.3)]
    tuft = [(FEATHER, leaf(x, -1.44 + y, .52, 180 + turn, .4)) for x, y, turn in ((-.3, .0, 14), (.7, .02, -14), (.0, .14, 6), (.46, .14, -8), (.22, .24, 0))]
    body = drawn(48, [((190, 140, 80), claw, "soft"), ((255, 244, 210), [(.48, -.9), (.56, -.2), (.36, .5), (-.06, 1.16), (-.5, 1.6)], (.22, .04))] + tuft, h=96, light=.4)
    return halo(recolored(body, LIGHT_CLAW), (255, 226, 130), 4, .6)


# ---------------------------------------------------------------- 20 the fox with tails of leaves: do not believe what you see

FOX, FOX_LIGHT, FOX_DARK, WHISKER = (232, 116, 44), (250, 158, 70), (176, 74, 34), (250, 240, 218)
AUTUMN = ((150, 60, 30), (190, 80, 34), (226, 106, 40), (244, 140, 54), (252, 180, 82))


def knieja_ogon():
    """The tail he whips with: thick, its tip white, and leaves for fur."""
    way = [(-.92, .86), (-.5, .62), (-.12, .2), (.12, -.28), (.42, -.66), (.82, -.84)]
    brush = [(FOX, [(-.96, .8), (-.6, .4), (-.36, -.04), (-.2, -.5), (.14, -.86), (.52, -.98), (.94, -.9), (.8, -.6), (.62, -.26), (.42, .16), (.06, .56), (-.42, .84), (-.88, .96)], "soft")]
    tip = [(WHISKER, [(.18, -.9), (.54, -.99), (.97, -.93), (.82, -.6), (.68, -.34), (.5, -.5), (.44, -.36), (.34, -.6), (.22, -.52)], "soft"), (WHISKER, leaf(.66, -.36, .18, 160, .4)), (WHISKER, leaf(.3, -.52, .18, -170, .4))]
    fur = coat(brush, AUTUMN, 7, size=.15, gap=.13, turn=(48, 30), w=96)
    stray = [(LEAF, leaf(-.44, .04, .13, 20)), (LEAF_LIGHT, leaf(-.1, -.62, .12, -20)), (LEAF, leaf(.36, .42, .13, 120)), (AUTUMN[3], leaf(-.62, .3, .12, 70)), (LEAF_LIGHT, leaf(.02, .72, .11, 100))]
    return drawn(96, brush + fur + tip + [((226, 206, 176), way[3:], (.03, .05))] + stray)


def knieja_lis_z_lisci():
    """The fox who stays behind and lets himself be bitten: he is made of leaves, and he winks."""
    tail = [(FOX_DARK, [(.3, .92), (.74, .84), (.95, .4), (.84, -.1), (.66, .06), (.62, .4), (.4, .62)], "soft")]
    tip = [(WHISKER, [(.93, .1), (.86, -.18), (.72, -.2), (.68, .06), (.78, .14)], "soft")]
    body = [(FOX, [(-.36, .92), (-.4, .4), (-.24, .04), (.12, .02), (.4, .36), (.46, .92)], "soft")]
    chest = [(WHISKER, [(-.3, .56), (-.2, .16), (.0, .2), (.06, .5), (-.1, .84)], "soft"), (FOX_DARK, [(-.34, .94), (-.32, .7), (-.12, .7), (-.1, .94)]), (FOX_DARK, [(.02, .94), (.04, .72), (.24, .72), (.26, .94)])]
    ears = [(FOX, [(-.62, -.34), (-.6, -.94), (-.24, -.58)]), (FOX, [(.0, -.58), (.36, -.94), (.36, -.34)]), (INK, [(-.6, -.72), (-.6, -.96), (-.46, -.78)]), (INK, [(.22, -.78), (.36, -.96), (.36, -.72)])]
    head = [(FOX, [(-.72, -.14), (-.6, -.5), (-.14, -.64), (.32, -.5), (.46, -.14), (.22, .08), (-.12, .2), (-.48, .08)], "soft")]
    face = [(WHISKER, [(-.74, -.1), (-.46, -.12), (-.22, -.02), (-.12, .2), (-.42, .12)], "soft"), (WHISKER, [(.48, -.1), (.2, -.12), (-.02, -.02), (-.12, .2), (.18, .12)], "soft"),
            (INK, (-.13, .04, .085, .065)), (INK, [(-.46, -.24), (-.36, -.32), (-.26, -.24)], .06), (GOLD, (.16, -.24, .1, .09)), (INK, (.16, -.24, .045, .08)), (INK, [(-.3, .13), (-.14, .19), (.06, .1)], .035)]
    leaves = lambda parts, seed: parts + coat(parts, AUTUMN, seed, size=.12, gap=.12, turn=(180, 40), w=64)
    return drawn(64, leaves(tail, 1) + tip + leaves(body, 2) + chest + ears + leaves(head, 3) + face)


def fox_face(laughing):
    """The great face of a fox, all of leaves, from the front."""
    ears = [(FOX_DARK, [(.24, -.52), (.72, -.98), (.86, -.2)]), (INK, [(.5, -.78), (.72, -1.0), (.8, -.62)]), ((120, 44, 34), [(.42, -.5), (.68, -.78), (.74, -.3)])]
    skull = [(FOX, [(.0, -.56), (.36, -.54), (.72, -.3), (.88, .0), (.72, .14), (.4, .3), (.0, .36)], "soft"), (FOX, [(.0, -.56), (.3, -.5), (.3, .3), (.0, .3)])]
    parts = drawn_leaves(ears[:1], 4) + ears[1:]
    if laughing:
        jaw = [((112, 30, 40), [(.0, .16), (.34, .1), (.42, .3), (.26, .62), (.0, .74)], "soft"), ((236, 110, 116), [(.0, .5), (.2, .48), (.18, .64), (.0, .7)], "soft"),
               (WHISKER, [(.0, .96), (.2, .88), (.42, .56), (.52, .28), (.4, .3), (.26, .6), (.0, .74)], "soft")]
        eyes = [(INK, [(.24, -.02), (.42, -.2), (.62, -.04)], (.1, .08))]
        low = .0
    else:
        jaw = [((112, 30, 40), [(.0, .1), (.4, .1), (.5, .34), (.36, .72), (.0, .84)], "soft"), ((236, 110, 116), [(.0, .56), (.2, .56), (.22, .74), (.0, .8)], "soft"),
               (WHISKER, [(.0, .99), (.26, .94), (.54, .62), (.62, .24), (.48, .3), (.34, .7), (.0, .82)], "soft"),
               ((255, 255, 250), [(.2, .8), (.34, .76), (.3, .52)]), ((255, 255, 250), [(.04, .84), (.16, .83), (.1, .68)]), ((255, 255, 250), [(.38, .7), (.46, .6), (.4, .5)])]
        eyes = [((60, 24, 20), [(.18, -.02), (.34, -.2), (.68, -.24), (.56, .02), (.34, .08)], "soft"), (GOLD, [(.24, -.02), (.36, -.14), (.62, -.19), (.52, -.01), (.36, .04)], "soft"), (INK, [(.4, -.12), (.46, -.12), (.44, .02), (.4, .02)])]
        low = -.06
    muzzle = [(WHISKER, [(.88, .0), (.6, .06), (.32, .08), (.14, -.04), (.0, -.08), (.0, .3), (.2, .3), (.42, .26), (.7, .2)], "soft")]
    fur = [(WHISKER, leaf(x, y, size, turn, .4)) for x, y, size, turn in ((.86, .12, .2, 128), (.74, .24, .18, 146), (.56, .3, .16, 160))]
    nose = [(INK, [(.0, -.1 + low), (.15, -.08 + low), (.11, .06 + low), (.0, .12 + low)], "soft"), ((120, 110, 116), (.05, -.05 + low, .03, .02))]
    if not laughing:
        nose += [((255, 255, 250), [(.3, .22), (.42, .2), (.38, .46)]), ((255, 255, 250), [(.08, .24), (.2, .25), (.14, .4)])]
    brow = [(FOX_LIGHT, leaf(.3, -.34, .2, 62, .4)), (FOX_LIGHT, leaf(.5, -.36, .18, 80, .4)), (LEAF, leaf(.12, -.52, .16, 24, .45)), (LEAF_LIGHT, leaf(.0, -.6, .18, 0, .45)), (LEAF, leaf(.84, -.06, .13, 70, .45))]
    return drawn(96, parts + drawn_leaves(skull, 6) + jaw + fur + muzzle + nose + brow + eyes, mirror=True, glow=(GOLD,))


def drawn_leaves(parts, seed):
    return parts + coat(parts, AUTUMN, seed, size=.13, gap=.12, turn=(166, 30), w=96)


def knieja_lisi_pysk():
    """What the leaves turn into: jaws as wide as a gate."""
    return fox_face(False)


def knieja_lisi_smiech():
    """And right after the bite he laughs at them."""
    return fox_face(True)


# ---------------------------------------------------------------- 21 the turtle with an oak on his back, slow and patient

# The swatches of everything made of wood in this group, see `knieja_drewno`.
(BARK_1, BARK_2, BARK_3, WOOD_1, WOOD_2, WOOD_3, MOSS_1, MOSS_2, CROWN_1, CROWN_2, CROWN_3, CROWN_4, CUP, NUT, NUT_LIGHT, SAP) = range(16)


def knieja_drewno():
    return swatches(((82, 56, 40), (114, 80, 52), (148, 106, 66), (176, 126, 76), (206, 156, 98), (232, 190, 128), (70, 118, 44), (112, 164, 56),
                     (50, 108, 50), (68, 138, 56), (102, 174, 64), (152, 214, 84), (104, 70, 42), (196, 132, 58), (232, 178, 92), (255, 226, 120)), rough=.08, seed=5, glow=(SAP,))


def limb(way, wide, patches, deep=1.0, z=8.0):
    """A bough or a root: boxes along `way` (x, y), from thick to thin, `deep` times as thick the other way."""
    parts = []
    for k, ((x0, y0), (x1, y1)) in enumerate(zip(way, way[1:])):
        t = k / max(len(way) - 2, 1)
        half = (wide[0] + (wide[1] - wide[0]) * t) / 2
        long, x, y = math.hypot(x1 - x0, y1 - y0) / 2 + half * .5, (x0 + x1) / 2, (y0 + y1) / 2
        turn = math.degrees(math.atan2(x0 - x1, y1 - y0))
        patch = patches[k % len(patches)]
        if abs(turn) <= 45:
            frm, to = (x - half, y - long, z - half * deep), (x + half, y + long, z + half * deep)
        else:  # rather lying than standing: the game turns a box by 45 degrees at the most
            turn += -90 if turn > 0 else 90
            turn = turn - 180 if turn > 90 else turn + 180 if turn < -90 else turn
            frm, to = (x - long, y - half, z - half * deep), (x + long, y + half, z + half * deep)
        parts.append(box(frm, to, patch, ("z", round(turn, 2)), origin=(round(x, 3), round(y, 3), 8)))
    return parts


def acorn():
    """An acorn as big as a head, its cap on top."""
    parts = [box((7, 1, 7), (9, 3, 9), CUP), box((5.4, 2.4, 5.4), (10.6, 10, 10.6), NUT), box((5.4, 2.4, 5.4), (10.6, 10, 10.6), NUT_LIGHT, ("y", 45)), box((4.9, 4, 4.9), (11.1, 9.4, 11.1), NUT)]
    for y, half, high, patch in ((9.2, 4.0, 2.0, BARK_2), (11.2, 3.2, 1.4, CUP), (12.6, 1.9, 1.0, BARK_2)):
        parts += [box((8 - half, y, 8 - half), (8 + half, y + high, 8 + half), patch), box((8 - half, y, 8 - half), (8 + half, y + high, 8 + half), patch, ("y", 45))]
    return parts + [box((7.3, 13.4, 7.3), (8.7, 16.4, 8.7), BARK_1, ("z", 14), origin=(8, 13.4, 8))]


def root():
    """A finger of the oak: it comes out of the ground and hooks over to the right."""
    way = ((7.2, 2.0), (6.6, 9.0), (6.4, 15.0), (7.6, 20.4), (10.4, 24.2), (14.2, 25.6), (17.4, 24.2))
    return (limb(way, (4.6, 1.3), (BARK_2, BARK_3, BARK_2, BARK_1)) + limb(((6.2, 13.5), (3.4, 17.6), (2.8, 20.6)), (1.6, .8), (BARK_1, BARK_2))
            + limb(((7.4, 19.4), (5.6, 23.4)), (1.5, .8), (BARK_1,)) + [box((4.4, 9.6, 5.6), (7.2, 12.4, 10.4), MOSS_2), box((8.2, 21.6, 6.4), (11, 24.8, 9.6), MOSS_1, ("z", -40), origin=(9.6, 23.2, 8))])


def ancient_oak():
    """The oak on his back once it has grown to the sky; it stands on the point the attack names."""
    parts = [box((5.4, 7, 5.4), (10.6, 21, 10.6), BARK_2), box((5.5, 7, 5.5), (10.5, 20, 10.5), BARK_3, ("y", 45)), box((4.6, 7, 6.4), (11.4, 11, 9.6), BARK_1), box((6.4, 7, 4.6), (9.6, 11, 11.4), BARK_1)]
    for a, b in ((-1, 0), (1, 0), (0, -1), (0, 1)):
        x, z = 8 + a * 5.2, 8 + b * 5.2
        parts.append(box((x - 1.6, 7, z - 1.6), (x + 1.6, 9.4, z + 1.6), BARK_2))
    parts += limb(((8, 15), (3.4, 19.4), (1.0, 23)), (2.6, 1.8), (BARK_2, BARK_3)) + limb(((8, 14), (12.8, 18.6), (15, 23)), (2.6, 1.8), (BARK_2, BARK_3))
    parts += [box((6.4, 15.6, 5), (9.4, 18.8, 5.6), WOOD_1), box((7, 16.2, 4.8), (8.8, 18.2, 5.5), BARK_1)]
    for frm, to, patch, turn in (((-3, 19.6, .6), (19, 25, 15.4), CROWN_1, None), ((.6, 19.6, -3), (15.4, 25, 19), CROWN_1, None), ((-1.6, 20.6, -1.6), (17.6, 26.4, 17.6), CROWN_2, None),
                                 ((.4, 25.6, 1.4), (15.6, 29.4, 14.6), CROWN_3, None), ((1.4, 25.6, .4), (14.6, 29.4, 15.6), CROWN_2, None), ((3.4, 29, 3.4), (12.6, 32, 12.6), CROWN_4, None),
                                 ((-5.6, 21.4, 4.2), (-1.4, 25.4, 9.6), CROWN_3, None), ((16.8, 22, 7), (21.4, 25.8, 12.4), CROWN_3, None), ((5.4, 21.2, -6), (11, 25, -2), CROWN_3, None), ((3.6, 22, 17.8), (9.4, 25.6, 21.6), CROWN_3, None),
                                 ((-2.4, 25.8, 2.6), (2.4, 28.4, 7.6), CROWN_4, None), ((12.4, 25.8, 8), (17.4, 28.6, 13.2), CROWN_4, None), ((8.6, 26, -1.8), (13.6, 28.6, 2.6), CROWN_4, None), ((3, 26, 13.4), (7.6, 28.6, 17.6), CROWN_4, None)):
        parts.append(box(frm, to, patch, turn))
    for x, y, z in ((-1.4, 18, 3), (16.4, 18, 11.4), (11.6, 18, -1), (4, 18, 16)):
        parts += [box((x - 1, y - 1.6, z - 1), (x + 1, y + .6, z + 1), NUT_LIGHT), box((x - 1.3, y + .4, z - 1.3), (x + 1.3, y + 1.6, z + 1.3), CUP)]
    return parts


# ---------------------------------------------------------------- 22 the jumper of moss: curious, never on the ground for long

MOSS, MOSS_LIGHT, MOSS_DARK = (110, 158, 52), (166, 208, 78), (66, 104, 42)
POLLEN = ((0, 60, 104, 20, 0), (.12, 92, 142, 30, .5), (.36, 144, 196, 48, .85), (.6, 196, 232, 84, .95), (.8, 232, 250, 140, 1), (1, 255, 255, 224, 1))


def knieja_nic():
    """A piece of his thread, two strands of moss around each other; the pieces go on in one line. No outline: in the
    air it is seen from its dark side anyway."""
    parts = []
    for strand, colour in ((0, (176, 220, 96)), (math.pi, (224, 248, 160))):
        parts.append((colour, [(.3 * math.sin(TURN * k / 16 + strand), -2.2 + 4.4 * k / 20.48) for k in range(21)], .36))
    return drawn(16, parts + [(LEAF_LIGHT, leaf(.5, -1.0, .42, 60, .5)), (LEAF_LIGHT, leaf(-.5, .7, .42, -110, .5))], h=32, line=None)


def knieja_siec_mchu():
    """A net of mossy ropes, tied together with tufts of leaves; its edge hangs between eight ropes that hold it."""
    parts, step = [], .3
    turned = [((a - b) * step * .7071, (a + b) * step * .7071) for a in range(-2, 3) for b in range(-2, 3) if abs(a) + abs(b) < 4]
    for x, y in turned:
        for dx, dy in ((step * .7071, step * .7071), (-step * .7071, step * .7071)):
            if any(math.hypot(x + dx - i, y + dy - j) < .02 for i, j in turned):
                parts.append((MOSS if dx > 0 else MOSS_DARK, [(x, y), (x + dx * .5 + .012, y + dy * .5 + .03), (x + dx, y + dy)], .058))
    corner = lambda k: (math.sin(TURN * k / 8 + .39) * .72, -math.cos(TURN * k / 8 + .39) * .72)
    for k in range(8):
        (x0, y0), (x1, y1) = corner(k), corner(k + 1)
        near = min(turned, key=lambda q: math.hypot(q[0] - x0, q[1] - y0))
        parts += [(MOSS_DARK, [near, (x0, y0)], .055), (MOSS_LIGHT, [(x0, y0), ((x0 + x1) * .4, (y0 + y1) * .4), (x1, y1)], .06), (MOSS, [(x0, y0), (x0 * 1.33, y0 * 1.33)], (.08, .05))]
    for k, (x, y) in enumerate(turned):
        parts += [(LEAF_LIGHT if k % 3 else GOLD, (x, y, .052, .05))] + ([(LEAF, leaf(x + .05, y - .05, .1, 45, .5))] if k % 4 == 0 else [])
    return drawn(96, parts + [part for k in range(8) for x, y in (corner(k),) for part in ((LEAF_LIGHT, leaf(x, y, .12, 45 * k + 60, .5)), (GOLD, (x, y, .05, .05)))])


def knieja_kokon():
    """The net wound up around them: a cocoon of moss on a thread, with something in it that wants to get out."""
    wide = lambda y: .74 * math.sqrt(max(0, 1 - ((y - .08) / 1.24) ** 2)) ** .8
    rows = [-1.12 + 2.4 * k / 24 for k in range(25)]
    parts = [(MOSS_LIGHT, [(0, -1.5), (.03, -1.3), (0, -1.08)], (.07, .12)), (MOSS, [(-wide(y), y) for y in rows] + [(wide(y), y) for y in reversed(rows)])]
    parts += [(MOSS_DARK, [(wide(y) * .5, y) for y in rows[2:]] + [(wide(y) * .97, y) for y in reversed(rows[2:])])]
    for k in range(17):  # threads over and under, bent around the belly
        y, up = -1.0 + k * .135, (-1) ** k * .16
        left, right = (-wide(y - up) * .95, y - up), (wide(y + up) * .95, y + up)
        parts.append((((198, 214, 140), (150, 190, 84), (84, 126, 46), (176, 204, 110))[k % 4], [left, (left[0] * .45, y + .1 - up * .4), (right[0] * .45, y + .1 + up * .4), right], .052))
    glow_ = [((255, 246, 150), way, (.06, .03)) for way in ([(-.3, .2), (-.12, .02), (-.02, .2), (.16, .04), (.24, .16)], [(-.34, -.42), (-.18, -.34), (-.22, -.16)], [(.08, .66), (.24, .56), (.3, .74)])]
    tufts = [(LEAF_LIGHT, leaf(-.6, -.3, .2, -60, .5)), (LEAF, leaf(.66, .3, .2, 70, .5)), (LEAF_LIGHT, leaf(.46, -.66, .18, 40, .5)), (LEAF, leaf(-.56, .8, .2, -120, .5)), (LEAF_LIGHT, leaf(.12, -1.08, .22, 34, .5)), (LEAF, leaf(-.12, -1.08, .22, -34, .5)),
             (GOLD, (-.42, .46, .07, .07)), (GOLD, (.38, -.2, .07, .07)), (CREAM, (.0, .98, .07, .07))]
    return halo(drawn(64, parts + glow_ + tufts, h=96, glow=((255, 246, 150),)), (190, 240, 90), 3, .45)


def knieja_pylek():
    """A cloud of green pollen that has just burst: round lumps all around, grains that fly off."""
    n = 64
    u, v = grid(n)
    rng, heat = random.Random(3), np.zeros((n, n))
    lumps = [(math.sin(TURN * k / 9) * .54, math.cos(TURN * k / 9) * .5, .25 + .07 * (k % 2)) for k in range(9)] + [(-.2, .12, .34), (.24, .06, .34), (0, -.2, .36)]
    for x, y, size in lumps:
        d = np.hypot(u - x, v - y)
        lit = .58 + .36 * np.clip(((y - v) * .8 + (x - u) * .4) / size, -1, 1)
        heat = np.where(d < size, np.maximum(lit, heat * .3), heat)
    for k in range(16):
        a, away = TURN * k / 16 + rng.uniform(-.1, .1), rng.uniform(.82, .95)
        heat = np.maximum(heat, np.where(np.hypot(u - math.sin(a) * away, v - math.cos(a) * away) < rng.uniform(.03, .06), .8, 0))
    return paint(heat, POLLEN, 7)


# ---------------------------------------------------------------- 23 the bat of ivy: shy, happiest upside down

IVY, IVY_LIGHT, IVY_DARK, IVY_VEIN = (64, 146, 96), (112, 196, 128), (36, 96, 76), (196, 236, 188)
IVY_LEAF = [(0, -.98), (.2, -.56), (.3, -.36), (.66, -.5), (.96, -.36), (.72, -.04), (.6, .1), (.84, .42), (.5, .5), (.2, .52), (.08, .66)]


def ivy(x, y, size, turn):
    """The outline of a leaf of ivy with its five points."""
    c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
    return [(x + size * (a * c - b * s), y + size * (a * s + b * c)) for a, b in IVY_LEAF + [(-a, b) for a, b in reversed(IVY_LEAF)]]


def veined(x, y, size, turn, colour):
    """A leaf of ivy with its pale veins, as parts for `drawn`."""
    c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
    at = lambda a, b: (x + size * (a * c - b * s), y + size * (a * s + b * c))
    veins = [(IVY_VEIN, [at(0, .5), at(a, b)], size * .12) for a, b in ((0, -.7), (.6, -.28), (-.6, -.28), (.5, .3), (-.5, .3))] if size > .3 else [(IVY_VEIN, [at(0, .4), at(0, -.4)], size * .16)]
    return [(colour, ivy(x, y, size, turn))] + veins


def knieja_bluszcz():
    """One leaf of ivy."""
    return drawn(32, [(IVY_DARK, [(0, .4), (.06, .92)], .13)] + veined(0, -.04, .92, 8, IVY))


def knieja_pisk():
    """His squeak as one sees it: a ring that trembles, with small leaves caught in it."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    heat = np.zeros((n, n))
    for away, thick, hot in ((.86, .05, .95), (.68, .035, .7), (.53, .024, .5)):
        edge = away + .034 * np.sign(np.sin(a * 18 + away * 40)) * np.abs(np.sin(a * 18 + away * 40)) ** .6
        heat = np.maximum(heat, np.where(np.abs(r - edge) < thick, hot, 0))
    wave = paint(heat, ((0, 40, 110, 84, 0), (.3, 74, 172, 126, .55), (.6, 140, 226, 168, .9), (1, 236, 255, 226, 1)), 9)
    leaves = [part for k in range(6) for part in veined(math.sin(TURN * k / 6 + .3) * .84, -math.cos(TURN * k / 6 + .3) * .84, .13, 60 * k + 50, IVY_LIGHT if k % 2 else IVY)]
    return over(drawn(n, leaves), wave)


def knieja_pnacze_b():
    """A vine of ivy that hangs down."""
    stem = [(.0, -1.98), (.16, -1.5), (-.14, -1.0), (.16, -.4), (-.12, .2), (.14, .8), (-.06, 1.3), (.1, 1.7), (-.1, 1.86)]
    parts = [(BARK, stem, (.2, .09)), (BARK_LIGHT, [(x - .03, y) for x, y in stem], (.07, .03))]
    for k, (y, side) in enumerate(((-1.7, 1), (-1.36, -1), (-.98, 1), (-.62, -1), (-.24, 1), (.14, -1), (.5, 1), (.84, -1), (1.16, 1), (1.44, -1))):
        parts += veined(side * (.5 - k * .012), y, .4 - k * .017, 180 - side * 46, (IVY, IVY_LIGHT, IVY_DARK)[k % 3])
    return drawn(32, parts + veined(-.02, 1.74, .22, 180, IVY_LIGHT), h=64)


def knieja_klatka():
    """The cage the vines weave: a dome of bars, tied at the top, with leaves all over it."""
    dome = lambda t, side: (side * (.86 * math.sin(min(1, t * 1.7) * math.pi / 2) - .1 * max(0, t - .6) / .4), -.86 + 1.78 * t)
    parts = []
    for y, wide, sag in ((-.42, .62, .08), (.06, .82, .1), (.56, .82, .1)):  # the far half of the hoops
        parts.append(((60, 44, 34), [(-wide, y), (0, y - sag), (wide, y)], .05))
    for k, share in enumerate((-1, -.7, -.36, 0, .36, .7, 1)):
        way = [(dome(t, 1)[0] * share, dome(t, 1)[1]) for t in [j / 12 for j in range(13)]]
        parts.append((BARK if k % 2 else BARK_LIGHT, way, .075 if abs(share) == 1 else .06))
    for y, wide, sag in ((-.42, .62, .1), (.06, .84, .12), (.56, .84, .12), (.9, .76, .08)):
        parts.append((BARK_LIGHT, [(-wide, y), (0, y + sag), (wide, y)], .06))
    parts += [(BARK, [(0, -1), (.02, -.8)], (.1, .16)), (BARK_LIGHT, (0, -.82, .12, .1))]
    rng = random.Random(8)
    for k in range(26):
        t, side = rng.uniform(.1, 1), rng.choice((-1, -.7, -.36, 0, .36, .7, 1))
        x, y = dome(t, 1)
        parts += veined(x * side + rng.uniform(-.05, .05), min(y, .84), rng.uniform(.1, .15), rng.uniform(100, 260), rng.choice((IVY, IVY_LIGHT, IVY_DARK, IVY)))
    return drawn(96, parts)


def knieja_nietoperzyk(phase=0.0):
    """A small bat whose wings are leaves of ivy."""
    lift = -.3 if phase < .5 else .24
    wing = [(.12, -.06), (.4, -.22 + lift), (.62, -.5 + lift), (.98, -.3 + lift * 1.4), (.84, .0 + lift), (.92, .24 + lift * .6), (.62, .14 + lift * .5), (.5, .34 + lift * .3), (.3, .16), (.12, .26)]
    return drawn(32, [(IVY, wing), (IVY_VEIN, [(.14, .04), (.62, -.24 + lift), (.84, -.2 + lift * 1.2)], .07), (IVY_VEIN, [(.2, .08), (.62, .0 + lift * .7)], .06), ((96, 60, 70), (0, .08, .22, .3)),
                      ((96, 60, 70), [(.04, -.14), (.2, -.5), (.24, -.08)]), ((255, 226, 110), (.13, -.02, .04, .07))], mirror=True, glow=((255, 226, 110),))


# ---------------------------------------------------------------- 24 the ancient ent: patient, up to a point

def bough():
    """His arm as he means it: a bough as long as a cart, upright, its thick end on the point the attack names."""
    way = ((8, 6), (8.8, 13), (7.4, 20), (8.6, 25), (8, 28.6))
    parts = limb(way, (6.4, 3), (BARK_2, BARK_3, BARK_2, BARK_1))
    parts += limb(((9.4, 14), (15, 19), (18.6, 25)), (2.8, 1.6), (BARK_3, BARK_2)) + limb(((6.6, 19), (1.6, 24), (-.6, 29)), (2.6, 1.4), (BARK_2, BARK_3)) + limb(((8.8, 25), (13, 29.6)), (2, 1.2), (BARK_2,))
    for frm, to, patch in (((14.6, 21.6, 4.4), (22.6, 28.4, 11.6), CROWN_2), ((16, 25, 5.4), (21.4, 30.4, 10.6), CROWN_3), ((-5, 25, 4.6), (3.4, 31, 11.4), CROWN_2), ((-3.6, 28, 5.6), (2, 32, 10.4), CROWN_3), ((4, 27.6, 4), (12.6, 32, 12), CROWN_3),
                           ((10.6, 27.6, 5), (16, 31.4, 11), CROWN_4), ((4.6, 9, 4.2), (11.6, 11.4, 11.8), MOSS_2), ((5.2, 17.4, 4.6), (10.4, 19, 11.4), MOSS_1)):
        parts.append(box(frm, to, patch))
    return parts


def torn_trunk():
    """A tree trunk torn out of the ground: roots at one end, splinters at the other. It turns around its middle."""
    parts = [box((4, -3, 4), (12, 20, 12), BARK_2), box((4.2, -2, 4.2), (11.8, 19, 11.8), BARK_3, ("y", 45)), box((4.8, 19.6, 4.8), (11.2, 20.6, 11.2), WOOD_2), box((6.2, 20.2, 6.2), (9.8, 21.2, 9.8), WOOD_3)]
    for x, z, high, patch in ((4.4, 5, 24, WOOD_1), (10, 4.6, 26, WOOD_2), (9.6, 10, 23.4, WOOD_1), (5, 10, 25.4, WOOD_2)):
        parts.append(box((x, 18, z), (x + 1.8, high, z + 1.8), patch))
    parts += limb(((5.6, 0), (1, -5), (-3, -7.4)), (3.6, 1.6), (BARK_1, BARK_2)) + limb(((10.4, 0), (15, -4.4), (18.4, -9)), (3.6, 1.6), (BARK_1, BARK_2)) + limb(((8, -1), (7, -8), (9, -13)), (3.4, 1.4), (BARK_1, BARK_2))
    parts += [box((3.4, 5, 3.4), (12.6, 8, 12.6), MOSS_1), box((3.2, 6.6, 6), (12.8, 9.4, 10), MOSS_2), box((11.6, 11, 5.4), (15, 12.2, 9.8), WOOD_3), box((12, 9.4, 6.8), (13.4, 11, 8.4), WOOD_2), box((1.6, 14, 6), (4.4, 15, 9.6), WOOD_3)]
    return parts


def root_spike():
    """One root of the row that runs to the enemies: it leans to the right, where it is going."""
    parts = limb(((4.6, 4), (6, 11), (9, 17.4), (13.4, 22.6), (18.4, 26)), (7, 1.8), (BARK_1, BARK_2, BARK_3, BARK_2), deep=.9)
    parts += limb(((4, 6), (1.4, 12), (1.2, 16)), (3, 1.2), (BARK_2, BARK_3)) + limb(((9, 6), (13, 9.6), (15.6, 13.4)), (3, 1.2), (BARK_1, BARK_2))
    return parts + [box((2, 8.4, 3.6), (9.6, 11, 12.4), MOSS_2), box((6.4, 14, 5), (11, 16, 11), MOSS_1, ("z", -30), origin=(8.6, 15, 8))]


def fist_tree():
    """One of the trees that close around the enemies: a finger with a crown, it hooks over to the right."""
    way = ((5, 5), (3.4, 12), (3.6, 18.6), (6.4, 24), (11, 27))
    parts = limb(way, (6, 3.6), (BARK_1, BARK_2, BARK_3, BARK_2)) + limb(((4.4, 8), (9.6, 5.4)), (3, 1.6), (BARK_2,)) + limb(((4, 8), (-1, 5.6)), (3, 1.6), (BARK_1,))
    for frm, to, patch, turn in (((7, 21.6, 1), (20.4, 29, 15), CROWN_1, None), ((8.6, 20, 2.6), (22.4, 27.4, 13.4), CROWN_2, None), ((8, 27.4, 2.4), (18.8, 31.6, 13.6), CROWN_3, None), ((18, 21.4, 4.4), (25, 26, 11.6), CROWN_3, None),
                                 ((5, 25, 4.4), (9.4, 30, 11.6), CROWN_2, None), ((10.4, 24, -1.6), (17.4, 28.6, 3), CROWN_3, None), ((10.4, 24, 13), (17.4, 28.6, 17.6), CROWN_3, None), ((10, 30.6, 5), (15.6, 32, 11), CROWN_4, None)):
        parts.append(box(frm, to, patch, turn))
    return parts + [box((1, 11.4, 4.6), (6.2, 13.8, 11.4), MOSS_2)]


# ---------------------------------------------------------------- 25 the ronin of the maple leaves: one word, one cut

MAPLE, MAPLE_LIGHT, MAPLE_DARK = (214, 62, 40), (246, 122, 56), (150, 36, 38)
EDGE = ((0, 120, 24, 16, 0), (.1, 170, 40, 24, .7), (.3, 236, 92, 40, .95), (.52, 255, 168, 82, 1), (.72, 255, 236, 190, 1), (1, 255, 255, 252, 1))
# The right half of a leaf of the maple, from its tip down to the stem.
MAPLE_LEAF = [(0, -.98), (.164, -.664), (.208, -.651), (.369, -.744), (.269, -.226), (.324, -.198), (.532, -.421), (.584, -.3), (.62, -.281), (.887, -.337), (.795, -.056), (.812, -.017), (.916, .032),
              (.453, .407), (.443, .443), (.5, .601), (.077, .527), (.03, .575)]
MAPLE_VEINS = [(0, -.72), (.3, -.56), (.7, -.26), (.72, .02), (.38, .5)]


def knieja_klon():
    """A leaf of the maple, red as the end of autumn."""
    whole = MAPLE_LEAF + [(-x, y) for x, y in reversed(MAPLE_LEAF) if x]
    parts = [(MAPLE_DARK, [(0, .5), (.03, .76), (.1, .96)], (.09, .07)), (MAPLE, whole), (MAPLE_LIGHT, [(0, -.98), (-.164, -.664), (-.369, -.744), (-.27, -.226), (-.6, -.29), (-.86, -.32), (-.3, .1), (0, .4)])]
    for x, y in MAPLE_VEINS:
        parts += [((255, 196, 120), [(0, .5), (side * x, y)], (.075, .035)) for side in ((1, -1) if x else (1,))]
    return drawn(48, parts)


def cuts(w, h, strokes):
    """Heat of thin cuts of a blade, each (x0, y0, x1, y1, how thick), sharp at both ends."""
    v, u = np.mgrid[0:h, 0:w]
    u, v, heat = (u + .5) / w * 2 - 1, ((v + .5) - h / 2) / w * 2, np.zeros((h, w))
    for x0, y0, x1, y1, thick in strokes:
        dx, dy = x1 - x0, y1 - y0
        long = math.hypot(dx, dy)
        t = np.clip(((u - x0) * dx + (v - y0) * dy) / long ** 2, 0, 1)
        off = np.hypot(u - x0 - t * dx, v - y0 - t * dy)
        half = thick * np.clip(np.sin(math.pi * np.clip(t, .001, .999)), 0, 1)
        heat = np.maximum(heat, np.where(off < half, 1.08 - .92 * off / np.maximum(half, 1e-6), 0))
    return heat


def knieja_ciecie_r():
    """His cut: one straight line, sharp at both ends, and the air that moves with it."""
    return paint(cuts(128, 16, ((-1, .02, 1, -.02, .075), (-.34, -.075, .86, -.06, .014), (-.92, .07, .1, .075, .014))), EDGE, 9)


def knieja_klon_ciec():
    """The storm ends in one great leaf of the maple, and every line of it is a cut."""
    whole, strokes = MAPLE_LEAF + [(-x, y) for x, y in reversed(MAPLE_LEAF) if x], [(0, .1, .06, .98, .035)]
    corners = [whole[k] for k in range(len(whole)) if whole[k] not in ((.208, -.651), (.324, -.198), (.62, -.281), (.812, -.017), (.443, .443), (-.208, -.651), (-.324, -.198), (-.62, -.281), (-.812, -.017), (-.443, .443))]
    for (x0, y0), (x1, y1) in zip(corners, corners[1:] + corners[:1]):
        far = .16 if math.hypot(x1 - x0, y1 - y0) < .5 else .1  # every cut goes a little too far, as cuts do
        strokes.append((x0 - (x1 - x0) * far, y0 - (y1 - y0) * far, x1 + (x1 - x0) * far, y1 + (y1 - y0) * far, .034))
    for x, y in MAPLE_VEINS:
        strokes += [(-side * x * .12, .56, side * x * .96, y, .028) for side in ((1, -1) if x else (1,))]
    n = 96
    u, v = grid(n)
    inside = np.asarray(drawn(n, [(MAPLE, whole)], line=None))[..., 3] > 0
    return halo(over(paint(cuts(n, n, strokes), EDGE, 10), tone(inside.astype(float), (214, 62, 40), .55)), (255, 130, 60), 5, .7)


# ---------------------------------------------------------------- 26 the whisperer of the lilies of the valley: she talks to flowers

LILY, LILY_SHADE, STALK, BLADE, BLADE_LIGHT, BLADE_DARK = (252, 252, 244), (214, 232, 206), (124, 178, 84), (72, 152, 74), (124, 200, 98), (42, 106, 64)
def lily_bell(x, y, size):
    """A small bell of the flower, as parts for `drawn`; its top at (x, y)."""
    at = lambda *points: [(x + a * size, y + b * size) for a, b in points]
    return [(LILY, at((-.18, .0), (.18, .0), (.46, .34), (.5, .78), (.66, 1.0), (.3, .94), (.0, 1.08), (-.3, .94), (-.66, 1.0), (-.5, .78), (-.46, .34)), "soft"), (LILY_SHADE, at((.16, .1), (.44, .4), (.46, .8), (.2, .9)), "soft"),
            (GOLD, (x, y + size * 1.08, size * .13, size * .13))]

def knieja_dzwon():
    """One bell of the lily, grown as large as a church bell. It hangs from the upper edge, so that it can swing."""
    out = [(-.13, -.8), (-.42, -.66), (-.6, -.3), (-.64, .12), (-.74, .4), (-.94, .56), (-.72, .72), (-.46, .6), (-.26, .78), (.0, .64),
           (.26, .78), (.46, .6), (.72, .72), (.94, .56), (.74, .4), (.64, .12), (.6, -.3), (.42, -.66), (.13, -.8)]
    parts = [(BLADE_DARK, [(0, -.99), (0, -.7)], .16), ((96, 134, 84), (0, .6, .62, .16)), (GOLD, [(0, .4), (0, .74)], .09), (GOLD, (0, .84, .13, .13)), (LILY, out, "soft"),
             (LILY_SHADE, [(.3, -.66), (.52, -.3), (.56, .14), (.72, .5), (.46, .5), (.34, .1), (.28, -.3)], "soft"), (LILY_SHADE, [(-.3, -.5), (-.4, -.1), (-.42, .4)], (.05, .03)),
             (LILY_SHADE, [(-.03, -.56), (-.04, -.1), (-.02, .5)], (.05, .03))]
    parts += [(BLADE_LIGHT, leaf(x, -.76, .17, turn, .5)) for x, turn in ((-.16, 236), (.16, 124), (0, 180))]
    return drawn(64, parts, light=.15)


def knieja_dzwonnica():
    """Two lilies as tall as a house lean together and make a belfry; the bell that hangs in it is a picture of its own."""
    parts = [(BLADE_DARK, [(-.72, 1.32), (-.98, .8), (-.98, .1), (-.82, -.5), (-.68, .2), (-.6, .9)], "soft"), (BLADE_LIGHT, [(-.74, 1.2), (-.86, .5), (-.84, -.2)], (.06, .025)),
             (BLADE, [(-.66, 1.32), (-.44, .9), (-.38, .3), (-.52, -.12), (-.68, .4), (-.76, .9)], "soft"), (BLADE_LIGHT, [(-.66, 1.2), (-.54, .7), (-.5, .16)], (.05, .02))]
    stem = [(-.7, 1.3), (-.76, .5), (-.74, -.2), (-.62, -.74), (-.36, -1.04), (.0, -1.12)]
    parts += [(STALK, stem, (.13, .08)), (BLADE_LIGHT, [(x - .02, y - .015) for x, y in stem[1:]], (.035, .025))]
    for x, y, size, side in ((-.87, -.2, .16, -1), (-.52, -.26, .19, 1), (-.86, -.62, .19, -1), (-.42, -.8, .19, 1)):
        parts += [(STALK, [(x - side * .15, y - .06), (x - side * .03, y - .1), (x, y + .01)], .04)] + lily_bell(x, y, size)
    parts += [(BLADE, leaf(-.17, -1.17, .2, -58, .46)), (BLADE_LIGHT, leaf(-.07, -1.22, .15, -24, .46)), (GOLD, (0, -1.12, .07, .07))]
    return drawn(96, parts, h=128, mirror=True)


def knieja_konwalia():
    """A lily of the valley that has just opened: two leaves and a bent stem full of bells."""
    parts = [(BLADE_DARK, [(-.1, 1.46), (-.7, .7), (-.86, -.2), (-.62, -1.0), (-.26, -.2), (-.06, .7)], "soft"), (BLADE_LIGHT, [(-.12, 1.3), (-.5, .4), (-.62, -.72)], (.07, .03)),
             (BLADE, [(.06, 1.46), (.5, .9), (.8, .2), (.78, -.5), (.4, -.0), (.12, .6)], "soft"), (BLADE_LIGHT, [(.1, 1.3), (.46, .5), (.7, -.3)], (.07, .03))]
    stem = [(-.02, 1.4), (-.1, .5), (-.14, -.4), (-.02, -1.02), (.3, -1.3), (.62, -1.24), (.8, -1.0)]
    parts.append((STALK, stem, (.12, .06)))
    for x, y, size in ((-.36, .0, .26), (.1, -.3, .3), (-.42, -.62, .3), (.2, -.96, .34), (.56, -1.16, .32), (.84, -.98, .26)):
        parts += [(STALK, [(min(max(x * .5 - .04, -.12), .7), y - .2), (x, y + .02)], .05)] + lily_bell(x, y, size)
    return drawn(64, parts, h=96)


def knieja_konwalie_krag():
    """A wreath of lilies that every stroke of the bell opens on the ground."""
    parts = []
    for k in range(12):
        a = TURN * k / 12
        parts.append((BLADE if k % 2 else BLADE_DARK, leaf(math.sin(a) * .7, -math.cos(a) * .7, .27, math.degrees(a) + (24 if k % 2 else -20), .42)))
        parts.append((BLADE_LIGHT, [(math.sin(a) * .56, -math.cos(a) * .56), (math.sin(a) * .8, -math.cos(a) * .8)], .03))
    for k in range(12):
        a = TURN * (k + .5) / 12
        x, y, turn = math.sin(a) * .8, -math.cos(a) * .8, math.degrees(a)
        for j in range(3):
            parts.append((LILY, leaf(x + math.sin(a + (j - 1) * 1.1) * .06, y - math.cos(a + (j - 1) * 1.1) * .06, .1, turn + (j - 1) * 52, .5)))
        parts.append((GOLD, (x, y, .035, .035)))
    return drawn(96, parts)


# ---------------------------------------------------------------- 27 the monk of the oak circle: he laughs with his whole belly

GRAIN, GRAIN_LIGHT, GRAIN_DARK = (222, 170, 104), (246, 212, 150), (146, 92, 50)


def knieja_sloje():
    """The cut of an old oak, ring after ring; bark up to the edge, because the stump that wears it is round itself."""
    n = 96
    u, v = grid(n)
    a = np.arctan2(v, u)
    r = np.hypot(u, v) * (1 + .03 * np.sin(a * 3 + .6) + .022 * np.sin(a * 5 + 2) + .01 * np.sin(a * 11))
    wood, light = r < .87, 1 - .09 * (u + v) + .05 * (fbm((n, n), (10, 10), 8) - .5)
    lines, dark = np.zeros((n, n)), np.zeros((n, n))
    for k, at in enumerate((.08, .17, .27, .37, .46, .55, .63, .71, .78)):
        lines = np.maximum(lines, (np.abs(r - at) < .012 + .006 * (k % 3 == 1)).astype(float))
        dark = np.where((r > at) & (k % 2 == 0), 1, np.where(r > at, 0, dark))
    out = np.zeros((n, n, 4))
    out[..., 3] = 1
    heart = np.clip(r / .85, 0, 1)[..., None]
    out[..., :3] = (np.array((206, 132, 70)) * (1 - heart) + np.array((246, 212, 150)) * heart) / 255 * (1 - .07 * dark[..., None])
    out[..., :3] = np.where(wood[..., None], out[..., :3], np.array((98, 66, 44)) / 255 * (.8 + .5 * fbm((n, n), (14, 14), 3))[..., None])
    for mask, colour in ((lines * wood, GRAIN_DARK), ((np.abs(r - .87) < .02) * 1.0, (58, 38, 28)),
                         (np.maximum(bolt(n, [(.02, .0), (.3, .1), (.66, .16)], .05), bolt(n, [(.0, .02), (-.2, .24), (-.34, .56)], .045)) > .4, (112, 66, 38))):
        out = over(tone(np.asarray(mask, float), colour, .9), out)
    moss = (r > .84) & (np.sin(a * 4 + 1.1) + .8 * np.sin(a * 9) > .9)
    out = over(tone(moss.astype(float), MOSS_LIGHT, 1), out)
    out[..., :3] = np.clip(out[..., :3] * light[..., None], 0, 1)
    return out


def knieja_klaps():
    """The print of his open hand, with the rings of an oak in its palm."""
    parts = [(GRAIN, [(-.42, .42), (-.62, .22), (-.84, -.02)], (.24, .17))]
    for (x0, y0), (x1, y1), wide in (((-.32, .1), (-.46, -.58), .2), ((-.1, .0), (-.14, -.84), .21), ((.14, .0), (.2, -.76), .2), ((.36, .12), (.54, -.5), .17)):
        parts += [(GRAIN, [(x0, y0), (x1, y1)], (wide, wide * .86)), (GRAIN_LIGHT, [(x1 * .98, y1 + .02), (x1 * .98, y1 + .1)], wide * .5)]
    parts.append((GRAIN, [(-.48, .1), (-.1, -.06), (.3, -.02), (.5, .16), (.46, .6), (.22, .9), (-.18, .92), (-.44, .64)], "soft"))
    for k, size in enumerate((.36, .24, .12)):
        parts += [(GRAIN_DARK, (.02, .42, size * 1.08, size)), (GRAIN_LIGHT if k % 2 else GRAIN, (.02, .42, size * 1.08 - .05, size - .05))]
    return halo(drawn(64, parts, light=.16), (255, 214, 120), 3, .75)


def stump():
    """The cut as a body: a low round stump, its upper side at the point the attack names."""
    parts = []
    for k, (a, b) in enumerate(((8, 3), (7.3, 5), (6.2, 6.4), (5, 7.3), (3, 8))):
        one = box((8 - a, 1, 8 - b), (8 + a, 8 - .02 * k, 8 + b), (BARK_1, BARK_2, BARK_1, BARK_3, BARK_2)[k])
        one["faces"]["up"] = face("t", (8 - a, 8 - b, 8 + a, 8 + b))
        parts.append(one)
    for angle, wide in ((20, 1.3), (75, .9), (140, 1.2), (200, .8), (250, 1.3), (318, 1)):  # moss that hangs over the edge
        x, z = 8 + 7.5 * math.cos(math.radians(angle)), 8 + 7.5 * math.sin(math.radians(angle))
        parts.append(box((x - wide, 4.4, z - wide), (x + wide, 8.5, z + wide), MOSS_2 if angle % 4 else MOSS_1))
    return parts


def wooden_fist():
    """A fist cut from oak on its bough of an arm; it flies ahead of his own."""
    parts = [box((3, 3.4, 4), (13, 12.4, 12), WOOD_1), box((3.2, 3.2, 4.2), (12.8, 12.6, 11), WOOD_2, glow=True), box((5, 4.8, 11.6), (11, 11.2, 21), BARK_3), box((5.8, 5.6, 20), (10.2, 10.4, 29), BARK_2),
             box((3.9, 3.5, 12.2), (12.1, 12.5, 14.6), MOSS_2, glow=True), box((7, 10, 19), (9, 14.6, 21), BARK_2), box((5.8, 13.4, 17.6), (10.2, 16.4, 22), CROWN_4, glow=True)]
    for k in range(4):
        x = 3.1 + 2.5 * k
        parts += [box((x, 6.4, 2 + .3 * (k % 3 == 0)), (x + 2.3, 12.8, 5), WOOD_3 if k % 2 else WOOD_2, glow=True), box((x + .1, 4, 2.6), (x + 2.2, 6.8, 5), WOOD_1)]
    return parts + [box((4, 2.8, 2.2), (11, 5.2, 5.6), WOOD_3, ("z", 8), glow=True, origin=(8, 4, 4))]


def wooden_palm():
    """The open hand of the oak: its palm, cut like a trunk, looks at the viewer, its back wears the bark. The wrist is at
    the point the attack names."""
    parts = [box((3.6, 4, 5), (12.4, 10.4, 11), BARK_3), box((2.8, 8.6, 4.4), (13.2, 10.6, 11.7), MOSS_2, glow=True), box((.6, 10, 5.4), (15.4, 20.4, 10.8), WOOD_1), box((1.4, 9.8, 6), (14.6, 21, 11.3), WOOD_2, glow=True)]
    rings = box((2, 9.9, 11), (14, 20.7, 11.6), WOOD_3, glow=True)
    rings["faces"]["south"] = face("t", (2.6, 3.2, 13.4, 12.8))
    parts += [rings, box((1.6, 10.6, 4.2), (8.4, 19.6, 5.6), BARK_2), box((7.8, 11.4, 4.5), (14.6, 18.6, 5.6), BARK_3), box((3, 14.4, 3.8), (7, 17.6, 4.6), MOSS_2)]
    for x, knuckle, tip, turn in ((2.3, 25, 29.4, 9), (6.1, 26.2, 31.9, 2), (9.9, 25.8, 31, -3), (13.6, 24, 27.8, -11)):  # fingers a little apart
        for frm, to, patch, lit in (((x - 1.65, 19.4, 5.8), (x + 1.65, knuckle, 10.4), WOOD_1, False), ((x - 1.5, 19.8, 7), (x + 1.5, tip, 11), WOOD_2, True), ((x - 1.8, knuckle - 1, 5.5), (x + 1.8, knuckle + .1, 11.2), BARK_3, False),
                                    ((x - 1.1, tip - 1.8, 10.6), (x + 1.1, tip - .2, 11.3), WOOD_3, True)):
            parts.append(box(frm, to, patch, ("z", turn), glow=lit, origin=(x, 19.8, 8)))
    for frm, to, patch, lit in (((14, 11, 6), (18, 18.6, 10.6), WOOD_1, False), ((14.2, 11.6, 7), (17.8, 23, 11), WOOD_2, True), ((13.9, 17.4, 5.8), (18.1, 18.5, 11.2), BARK_3, False), ((14.8, 20.8, 10.6), (17.2, 22.6, 11.3), WOOD_3, True)):
        parts.append(box(frm, to, patch, ("z", -45), glow=lit, origin=(15, 12, 8)))
    return parts + [box((-1.4, 7.2, 6.8), (3.6, 8.4, 8.6), BARK_2, ("z", 22), origin=(3, 8, 8)), box((-3.4, 6.2, 6.2), (.4, 9, 9.2), CROWN_4, ("z", 22), glow=True, origin=(3, 8, 8))]


def forearm():
    """The arm that carries it: a young trunk with golden sap under its bark, the wrist at the point the attack names."""
    parts = [box((4.4, -15, 4.8), (11.6, 7, 11.2), BARK_2), box((3.8, -15.6, 5.8), (12.2, 1, 10.2), BARK_3), box((5.2, -15.4, 3.9), (10.8, 3, 12.1), BARK_3), box((3.4, -3.4, 4.4), (8.4, -.8, 12.3), MOSS_2), box((8, -9.6, 4.2), (12.6, -7.4, 12.3), MOSS_1)]
    for x, y0, y1 in ((5.8, -14, -4), (7.4, -6, 6.6), (9.6, -13, -1)):
        parts.append(box((x, y0, 11.4), (x + .7, y1, 12.3), SAP, glow=True))
    parts += limb(((11, -6), (15.4, -1.6), (16, 2.6)), (2.4, 1.4), (BARK_2, BARK_3))
    return parts + [box((13.4, 1.8, 5.6), (18.6, 5.8, 10.4), CROWN_3), box((14.6, 4.4, 6.6), (17.6, 7.4, 9.4), CROWN_4)]


def splinter():
    return [box((7.1, 2, 7.3), (8.9, 14, 8.7), WOOD_3), box((7.4, 3.4, 6.7), (9.4, 10, 7.7), BARK_3)]


# ---------------------------------------------------------------- 28 the huntress of the forest: she reads tracks and can wait

RED_LEAF, RED_LEAF_LIGHT = 6, 7  # swatches of `knieja_zlota`
TRACK, TRACK_HOT, TRACK_DARK, FEATHER, FEATHER_DARK = (190, 250, 110), (238, 255, 190), (52, 112, 44), (128, 140, 104), (74, 88, 66)


def knieja_trop():
    """The track of a paw that lights up in the grass, its claws ahead."""
    parts = [(TRACK, [(-.42, .34), (-.24, .0), (0, -.1), (.24, .0), (.42, .34), (.3, .66), (.0, .54), (-.3, .66)], "soft")]
    for x, y, turn in ((-.58, -.12, -18), (-.22, -.5, -6), (.22, -.5, 6), (.58, -.12, 18)):
        parts += [(TRACK, (x, y, .16, .23, turn)), (CREAM, [(x * 1.1 - .05, y - .26), (x * 1.16, y - .46), (x * 1.1 + .05, y - .26)])]
    return halo(drawn(32, parts, light=.1, line=.22), (150, 255, 90), 2, .8)


def knieja_trop_w():
    """The track of the oldest beast of the forest; five arrows draw it, one for each toe and one for the ball."""
    ball = [(-.44, .44), (-.36, .14), (-.14, -.06), (.14, -.06), (.36, .14), (.44, .44), (.34, .74), (.14, .66), (.0, .62), (-.14, .66), (-.34, .74)]
    toes = [(-.64, -.1, .19, .27, -20), (-.25, -.5, .19, .29, -7), (.25, -.5, .19, .29, 7), (.64, -.1, .19, .27, 20)]
    earth, light = [(BARK_DARK, [(x * 1.16, y * 1.16 - .05) for x, y in ball], "soft")], []
    for x, y, rx, ry, turn in toes:
        earth += [(BARK_DARK, (x, y, rx + .06, ry + .06, turn)), (BARK_DARK, [(x - .09, y - .24), (x * 1.14, y - .5), (x + .09, y - .24)])]
        light += [(TRACK_DARK, (x, y, rx, ry, turn)), (TRACK, (x, y + .02, rx - .05, ry - .06, turn)), (TRACK_HOT, (x, y + .05, rx - .11, ry - .14, turn)), (CREAM, [(x * 1.02 - .04, y - .29), (x * 1.12, y - .43), (x * 1.02 + .04, y - .29)])]
    light += [(TRACK_DARK, ball, "soft"), (TRACK, [(x * .84, y * .84 + .05) for x, y in ball], "soft"), (TRACK_HOT, [(x * .5, y * .46 + .17) for x, y in ball], "soft")]
    grass = [(LEAF if k % 2 else LEAF_LIGHT, leaf(math.sin(TURN * k / 17) * .86, .04 - math.cos(TURN * k / 17) * .86, .1, 360 * k / 17 + (k % 3 - 1) * 26, .34)) for k in range(17)]
    return halo(drawn(96, earth + light + grass, light=.12, glow=(TRACK, TRACK_HOT)), (150, 255, 90), 4, .5)


def hunting_arrow():
    """Her arrow: a straight twig, a point of amber, and leaves as red as her hair for feathers."""
    parts = [box((7.2, 7.2, -4), (8.8, 8.8, 21), WOOD_3, glow=True), box((6.2, 7.3, -7), (9.8, 8.7, -2.6), SAP, glow=True), box((7.3, 6.2, -7), (8.7, 9.8, -2.6), SAP, glow=True), box((7.1, 7.1, -10.4), (8.9, 8.9, -6.6), NUT_LIGHT, glow=True),
             box((7, 7, -2.8), (9, 9, -1.4), MOSS_1), box((7, 7, 13), (9, 9, 14), MOSS_2)]
    for half, z0, z1, patch in ((4, 14.4, 20.4, RED_LEAF), (2.8, 20, 23.4, RED_LEAF_LIGHT)):
        parts += [box((8 - half, 7.6, z0), (8 + half, 8.4, z1), patch, glow=True, texture="r"), box((7.6, 8 - half, z0), (8.4, 8 + half, z1), patch, glow=True, texture="r")]
    return parts


def smaller(part, size, down=0.0):
    """The same part of a drawing at another size, moved down."""
    colour, shape, *how = part
    if isinstance(shape[0], (int, float)):
        return colour, (shape[0] * size, shape[1] * size + down, shape[2] * size, shape[3] * size, *shape[4:])
    how = [h if isinstance(h, str) else tuple(w * size for w in h) if isinstance(h, tuple) else h * size for h in how]
    return colour, [(x * size, y * size + down) for x, y in shape], *how


def knieja_jastrzab(phase=0.0):
    """The last arrow turns into a hawk of green light: seen from the front, claws first; two beats of its wings."""
    up = phase < .5
    wrist, tip, root = ((-.56, -.5), (-.8, -.62), (-.12, -.1)) if up else ((-.62, -.14), (-.86, -.04), (-.12, -.08))
    parts = [(FEATHER_DARK, leaf(x, .5, .24, 180 + turn, .4)) for x, turn in ((-.13, 24), (0, 0), (.13, -24))]
    fan = (-14, -34, -54, -74, -94, -112) if up else (-52, -76, -98, -118, -138, -156)
    for k, turn in enumerate(fan):  # the long feathers of the hand, spread like fingers
        t, reach = k / 5, .33 - .03 * abs(k - 2)
        x, y = wrist[0] - .16 + .1 * t, wrist[1] + .06 * t
        parts.append((FEATHER if k % 2 else FEATHER_DARK, leaf(x + math.sin(math.radians(turn)) * reach * .72, y - math.cos(math.radians(turn)) * reach * .72, reach, turn, .24)))
    for k in range(7):  # the feathers of the arm, one beside the other
        t = k / 6
        x, y = wrist[0] + (root[0] - wrist[0]) * t, wrist[1] + (root[1] - wrist[1]) * t
        parts.append((FEATHER_DARK if k % 2 else FEATHER, leaf(x - .05 * (1 - t), y + .2, .25, 188 + 14 * (1 - t), .34)))
    for k in range(6):  # the small ones that cover them
        t = k / 5
        x, y = wrist[0] + (root[0] - wrist[0]) * t, wrist[1] + (root[1] - wrist[1]) * t
        parts.append((FEATHER, leaf(x, y + .07, .15, 190 + 10 * (1 - t), .5)))
    parts.append((CREAM, [root, ((root[0] + wrist[0]) / 2, (root[1] + wrist[1]) / 2 - .05), wrist, tip], (.13, .05)))
    parts += [(FEATHER, [(-.2, -.12), (-.22, .2), (-.1, .46), (.1, .46), (.22, .2), (.2, -.12)], "soft")]
    for k, y in enumerate((.0, .12, .24, .36)):  # the bars on its breast
        parts.append((CREAM, [(-.15 + .02 * k, y - .03), (0, y + .03), (.15 - .02 * k, y - .03)], .035))
    for x in (-.13,):  # legs and claws
        parts += [(FEATHER, (x, .42, .08, .13)), (GOLD, [(x, .5), (x - .02, .6)], .06)] + [(GOLD, [(x - .02, .6), (x - .02 + dx, .72)], (.05, .02)) for dx in (-.09, .0, .08)]
    parts += [(FEATHER, [(-.14, -.06), (-.16, -.24), (-.09, -.36), (.09, -.36), (.16, -.24), (.14, -.06)], "soft"), (CREAM, [(-.12, -.12), (-.13, -.2), (-.04, -.14)]),
              (GOLD, (-.082, -.225, .042, .034, 20)), (INK, (-.074, -.222, .02, .022)), (FEATHER_DARK, [(-.16, -.3), (-.03, -.215), (-.02, -.27), (-.1, -.34)]),
              (GOLD, [(-.045, -.21), (.045, -.21), (.03, -.1), (.0, -.03), (-.03, -.1)]), (INK, [(-.03, -.17), (.03, -.17)], .02)]
    return halo(recolored(drawn(128, [smaller(part, .78, .1) for part in parts], h=96, mirror=True, glow=(GOLD,), light=.3), PALE), (150, 255, 110), 5, .55)


# ---------------------------------------------------------------- 29 the master of the ferns: a very old spirit under a hood of moss

FERN, FERN_LIGHT, FERN_DARK, DEW = (44, 160, 108), (118, 226, 158), (20, 92, 72), (226, 255, 236)


def plume(x, y, turn, reach, bend=0.0, curl=0.0, wide=.2, colours=(FERN_DARK, FERN, FERN_LIGHT), steps=15):
    """One leaf of a fern as parts for `drawn`: it leaves (x, y) `turn` degrees to the right of straight up, bends by
    `bend` on its way, and its end is still rolled in by `curl` degrees."""
    spine, leaves, angle = [(x, y)], [], turn
    for k in range(steps):
        t = (k + 1) / steps
        tight = max(0.0, t - .5) / .5
        angle = turn + bend * t ** 1.4 + curl * tight ** 1.5
        step = reach / steps * (1 - .62 * tight * min(abs(curl) / 360, 1))
        x, y = x + math.sin(math.radians(angle)) * step, y - math.cos(math.radians(angle)) * step
        spine.append((x, y))
        size = wide * math.sin(math.pi * min(.16 + t * .84, 1)) ** .8 * (1 - .75 * tight * min(abs(curl) / 360, 1)) + .015
        for side in (-1, 1):
            if curl and tight > .55 and side == math.copysign(1, curl):
                continue  # no room inside the roll
            away = angle + side * 62
            leaves.append((colours[1 if side == math.copysign(1, turn or 1) else 0], leaf(x + math.sin(math.radians(away)) * size * .8, y - math.cos(math.radians(away)) * size * .8, size, away, .3)))
    return leaves + [(colours[2], spine, (.05, .025))]


def knieja_paproc():
    """A fern that has just unrolled: its leaves fall apart like a fountain."""
    parts = []
    for turn, reach, bend in ((-58, 1.02, -46), (58, 1.02, 46), (-34, 1.12, -40), (34, 1.12, 40), (-13, 1.18, -20), (13, 1.18, 24)):
        parts += plume(turn * .003, .62, turn, reach, bend, wide=.19, steps=9)
    return drawn(96, [smaller(part, .85, .09) for part in parts] + [(FERN_DARK, (0, .61, .14, .05))], h=64)


def crozier(x, y, turn, reach, side, size, colours=(FERN, FERN_LIGHT)):
    """A shoot of a fern that is still rolled in like a snail, as parts for `drawn`; `side` is where it rolls to."""
    a = math.radians(turn)
    top = (x + math.sin(a) * reach, y - math.cos(a) * reach)
    middle = (top[0] + side * size * math.cos(a), top[1] + side * size * math.sin(a))
    start = math.atan2(top[1] - middle[1], top[0] - middle[0])
    roll = [(middle[0] + math.cos(start + side * TURN * t * 1.55) * size * (1 - .86 * t), middle[1] + math.sin(start + side * TURN * t * 1.55) * size * (1 - .86 * t)) for t in np.linspace(0, 1, 20)]
    way = [(x, y), ((x + top[0]) / 2 - side * size * .12, (y + top[1]) / 2), top]
    leaves = []
    for k in range(7):  # small leaves along the outside of the roll
        px, py = roll[k * 2]
        away = math.degrees(math.atan2(px - middle[0], middle[1] - py))
        leaves.append((colours[0], leaf(px + (px - middle[0]) * .3, py + (py - middle[1]) * .3, size * .38, away + side * 24, .4)))
    dark = tuple(c * .5 for c in colours[0])
    return leaves + [(dark, (middle[0], middle[1], size * .9, size * .9)), (colours[0], way + roll[1:], (size * .62, size * .34)), (colours[1], [(px - size * .06, py - size * .08) for px, py in way + roll[1:]], (size * .22, size * .14))]


def knieja_paproc_z():
    """The same fern still rolled in, every leaf a small green snail."""
    parts = []
    for x, turn, reach, side, size in ((-.16, -16, 1.22, 1, .2), (.14, 14, 1.0, -1, .19), (-.2, -40, .74, -1, .2), (.2, 42, .62, 1, .19)):
        parts += crozier(x, .96, turn, reach, side, size)
    parts += [(FERN_DARK, leaf(x, .84, .24, turn, .5)) for x, turn in ((-.3, -52), (.0, 0), (.3, 52))]
    return drawn(64, [smaller(part, .9, .09) for part in parts])


def knieja_spirala():
    """The sign of the master: a leaf of a fern that rolls in towards the middle, drawn on the ground in dew."""
    turns, count = 2.35, 74
    spine, leaves = [], []
    for k in range(count + 1):
        t = k / count
        a, r = TURN * turns * t - 1.2, .76 * (1 - t) ** .9 + .06
        spine.append((math.cos(a) * r, math.sin(a) * r))
        if k % 2 == 0 and t < .97:
            for side, size in ((1, .115 * (1 - t) + .03), (-1, .07 * (1 - t) + .02)):  # longer on the outside
                away = math.degrees(a) + 90 + (0 if side > 0 else 180) + (34 if side > 0 else -34)
                leaves.append((FERN_LIGHT if side > 0 else FERN, leaf(spine[-1][0] + math.sin(math.radians(away)) * size * .9, spine[-1][1] - math.cos(math.radians(away)) * size * .9, size, away, .32)))
    parts = leaves + [(DEW, spine, (.075, .035)), (DEW, (spine[-1][0], spine[-1][1], .06, .06))]
    return halo(drawn(96, parts, light=.14, line=.25, glow=(DEW,)), (120, 255, 180), 3, .6)


def knieja_fala():
    """The green wave: ferns that rise, bend and break like water, and their rolled tips are its foam."""
    deep, body = (16, 74, 62), (30, 122, 90)
    parts = [(deep, [(-1.0, .5), (-.84, .18), (-.54, -.14), (-.14, -.36), (.28, -.42), (.6, -.3), (.8, -.06), (.62, -.14), (.42, -.12), (.26, .06), (.24, .3), (.36, .5)], "soft")]
    for k in range(9):  # the leaves on its back
        t = k / 8
        x, y = -.86 + 1.16 * t, .16 - .56 * math.sin(math.pi * .5 * t) ** 1.1
        parts.append((body if k % 2 else FERN, leaf(x - .02, y - .02, .17, -38 + 46 * t, .34)))
    for k in range(7):  # and the ribs that sweep up to its lip
        t = k / 6
        way = [(-.96 + 1.22 * t, .5), (-.74 + 1.0 * t, .12 + .12 * t), (-.3 + .62 * t, -.2 + .12 * t), (.2 + .28 * t, -.36 + .16 * t), (.56 + .06 * t, -.24 + .1 * t)]
        parts.append(((body, FERN, body)[k % 3], way, (.12, .05)))
        parts.append((FERN_LIGHT if k % 2 == 0 else (80, 196, 136), way, (.045, .02)))
    for x, y, turn, reach, side, size in ((.2, -.3, 8, .1, 1, .085), (.42, -.28, 40, .12, 1, .1), (.62, -.2, 78, .1, 1, .11), (.74, -.02, 118, .1, 1, .1), (.54, -.06, 150, .08, 1, .08)):
        parts += crozier(x, y, turn, reach, side, size, (FERN, DEW))
    for x, y, r in ((.5, -.44, .024), (.74, -.42, .03), (.92, -.22, .026), (.9, .2, .03), (.72, .24, .02), (.04, -.44, .02), (.6, .2, .024)):
        parts.append((DEW, (x, y, r, r)))
    return drawn(128, [smaller(part, .93, .035) for part in parts], h=64)


BLOOMS = (((255, 168, 206), (232, 104, 160)), ((255, 255, 246), (214, 226, 214)), ((255, 224, 104), (238, 172, 52)), ((166, 190, 255), (112, 130, 226)), ((255, 178, 116), (232, 116, 66)))


def bloom(x, y, size, turn, kind):
    """A flower seen from above, as parts for `drawn`."""
    light, dark = BLOOMS[kind]
    parts = []
    for k in range(5):
        a = math.radians(turn + 72 * k)
        parts.append((light if k % 2 else dark, (x + math.sin(a) * size * .56, y - math.cos(a) * size * .56, size * .5, size * .4, turn + 72 * k + 90)))
    return parts + [(GOLD if kind != 2 else (170, 96, 40), (x, y, size * .3, size * .3))]


def knieja_wiosna():
    """Spring on the ground: ferns and flowers of every colour, thickest around the middle."""
    rng, parts = random.Random(29), []
    for k in range(18):
        turn = 20 * k + rng.uniform(-6, 6)
        a = math.radians(turn)
        parts += plume(math.sin(a) * .2, -math.cos(a) * .2, turn, .7 + .1 * (k % 2), 26 * (1 if k % 2 else -1), wide=.1, steps=9)
    for ring, count, size in ((.88, 15, .075), (.68, 13, .095), (.46, 9, .11), (.22, 5, .12)):
        for k in range(count):
            a = TURN * (k + rng.uniform(-.25, .25)) / count
            r = ring + rng.uniform(-.05, .05)
            parts += bloom(math.sin(a) * r, -math.cos(a) * r, size * rng.uniform(.85, 1.15), rng.uniform(0, 72), (k * 2 + round(ring * 10)) % 5)
    return drawn(128, parts + bloom(0, 0, .15, 10, 0), light=.16)


def knieja_kwiaty():
    """A tuft of flowers that shoots up at the feet of the enemies."""
    parts = plume(-.1, .92, -34, .9, -30, wide=.16, steps=9) + plume(.12, .92, 36, .84, 30, wide=.16, steps=9)
    for x0, x, y, size, kind in ((-.1, -.36, -.18, .3, 1), (.1, .42, -.06, .27, 2), (0, .04, -.56, .36, 0)):
        parts += [(FERN, [(x0 * .5, .94), ((x0 + x) / 2, .4), (x, y)], .09)] + bloom(x, y, size, 12 * kind, kind)
    return drawn(32, parts)


def knieja_slup():
    """The pillar of spring: green light with leaves and petals that rise in it."""
    w, h = 64, 128
    u, v = plane(w, h)
    up = (1 - v) / 2
    streaks = fbm((h, w), (3, 10), 61)
    edge = .62 + .1 * np.sin(up * 9) + .22 * (1 - up) ** 3
    heat = np.clip(1.12 - np.abs(u) / edge, 0, 1) ** .7 * (.62 + .5 * streaks) * soft(1 - up, 0, .3) ** .8
    for k in range(5):  # two leaves of light that wind around it
        for side in (1, -1):
            heat = np.maximum(heat, np.where((np.abs(u - side * .52 * np.sin(up * 11)) < .07) & (up < .93), .95 - .3 * up, 0))
    light = paint(heat, ((0, 40, 160, 100, 0), (.2, 60, 190, 120, .35), (.45, 110, 230, 150, .6), (.7, 180, 255, 190, .82), (.9, 236, 255, 226, .95), (1, 255, 255, 250, 1)), 9)
    parts = []
    for k, (x, y) in enumerate(((-.3, 1.3), (.34, .9), (-.14, .5), (.4, .1), (-.42, -.2), (.1, -.6), (-.26, -1.0), (.24, -1.36))):
        parts += bloom(x, y, .15, 25 * k, k % 5) if k % 2 else [(FERN_LIGHT, leaf(x, y, .2, 40 * k - 60, .4)), (FERN, leaf(x + .1, y + .16, .14, 40 * k + 40, .4))]
    return over(drawn(w, parts, h=h), light)


PICTURES = {
    "knieja_wilk": (knieja_wilk, 2, 2),
    "knieja_wilk_swiatla": (knieja_wilk_swiatla, 2, 2),
    "knieja_wycie": (knieja_wycie, 1, 0),
    "knieja_poroze": (knieja_poroze, 1, 0),
    "knieja_listek": (knieja_listek, 1, 0),
    "knieja_lisc_debu": (knieja_lisc_debu, 1, 0),
    "knieja_liscie_krag": (knieja_liscie_krag, 1, 0),
    "knieja_pszczolka": (knieja_pszczolka, 2, 1),
    "knieja_plaster": (knieja_plaster, 1, 0),
    "knieja_lep": (knieja_lep, 1, 0),
    "knieja_banka": (knieja_banka, 1, 0),
    "knieja_platek": (knieja_platek, 1, 0),
    "knieja_roza": (knieja_roza, 1, 0),
    "knieja_kaluza": (knieja_kaluza, 1, 0),
    "knieja_chlup": (knieja_chlup, 1, 0),
    "knieja_nasionko": (knieja_nasionko, 1, 0),
    "knieja_ped": (knieja_ped, 1, 0),
    "knieja_pak": (knieja_pak, 1, 0),
    "knieja_lisc_olbrzym": (knieja_lisc_olbrzym, 1, 0),
    "knieja_cien_sowy": (knieja_cien_sowy, 1, 0),
    "knieja_debowy_krag": (knieja_debowy_krag, 1, 0),
    "knieja_wir": (knieja_wir, 2, 2),
    "knieja_oczy": (knieja_oczy, 1, 0),
    "knieja_oczy_z": (knieja_oczy_z, 1, 0),
    "knieja_szpon": (knieja_szpon, 1, 0),
    "knieja_ogon": (knieja_ogon, 1, 0),
    "knieja_lis_z_lisci": (knieja_lis_z_lisci, 1, 0),
    "knieja_lisi_pysk": (knieja_lisi_pysk, 1, 0),
    "knieja_lisi_smiech": (knieja_lisi_smiech, 1, 0),
    "knieja_drewno": (knieja_drewno, 1, 0),
    "knieja_nic": (knieja_nic, 1, 0),
    "knieja_siec_mchu": (knieja_siec_mchu, 1, 0),
    "knieja_kokon": (knieja_kokon, 1, 0),
    "knieja_pylek": (knieja_pylek, 1, 0),
    "knieja_bluszcz": (knieja_bluszcz, 1, 0),
    "knieja_pisk": (knieja_pisk, 1, 0),
    "knieja_pnacze_b": (knieja_pnacze_b, 1, 0),
    "knieja_klatka": (knieja_klatka, 1, 0),
    "knieja_nietoperzyk": (knieja_nietoperzyk, 2, 2),
    "knieja_klon": (knieja_klon, 1, 0),
    "knieja_ciecie_r": (knieja_ciecie_r, 1, 0),
    "knieja_klon_ciec": (knieja_klon_ciec, 1, 0),
    "knieja_dzwon": (knieja_dzwon, 1, 0),
    "knieja_dzwonnica": (knieja_dzwonnica, 1, 0),
    "knieja_konwalia": (knieja_konwalia, 1, 0),
    "knieja_konwalie_krag": (knieja_konwalie_krag, 1, 0),
    "knieja_sloje": (knieja_sloje, 1, 0),
    "knieja_klaps": (knieja_klaps, 1, 0),
    "knieja_trop": (knieja_trop, 1, 0),
    "knieja_trop_w": (knieja_trop_w, 1, 0),
    "knieja_jastrzab": (knieja_jastrzab, 2, 3),
    "knieja_paproc": (knieja_paproc, 1, 0),
    "knieja_paproc_z": (knieja_paproc_z, 1, 0),
    "knieja_spirala": (knieja_spirala, 1, 0),
    "knieja_fala": (knieja_fala, 1, 0),
    "knieja_wiosna": (knieja_wiosna, 1, 0),
    "knieja_kwiaty": (knieja_kwiaty, 1, 0),
    "knieja_slup": (knieja_slup, 1, 0),
    "knieja_zlota": (lambda: swatches(((244, 176, 40), (228, 146, 30), (252, 202, 74), (255, 226, 120), (150, 86, 26), (255, 252, 222), (226, 84, 40), (252, 146, 66)), glow=(3, 5)), 1, 0),
}


def sign(texture, wide=1.0, high=1.0, foot=8.0, left=False):
    """A picture like a sign, `wide` x `high` blocks, its foot at the height `foot` (8 is the ground); `left` is its mirror
    image, for what runs the other way."""
    seen, back = ((16, 0, 0, 16), (0, 16, 16, 0)) if left else ((0, 0, 16, 16), (16, 16, 0, 0))
    return standing(texture, 8 - 8 * wide, 8 + 8 * wide, foot, foot + 16 * high, seen, back), UPRIGHT


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("knieja_liscie_krag", "knieja_plaster", "knieja_kaluza", "knieja_cien_sowy", "knieja_debowy_krag",
                                                                  "knieja_siec_mchu", "knieja_konwalie_krag", "knieja_trop", "knieja_trop_w", "knieja_spirala", "knieja_wiosna")}
    made["knieja_klon_z"] = ({"t": "knieja_klon"}, flat("t"))  # the leaf once it has come down
    # What stands on the ground (face: upright); the name with _l looks to the left.
    for name in ("knieja_wilk", "knieja_wilk_swiatla"):
        made[name] = ({"t": name}, *sign("t", 1.5, 1))
        made[name + "_l"] = ({"t": name}, *sign("t", 1.5, 1, left=True))
    for name, wide, high in (("knieja_wycie", 1, 1), ("knieja_poroze", 1.5, 1), ("knieja_lep", 1.333, 1), ("knieja_chlup", 1, 1), ("knieja_ped", 1, 1), ("knieja_pak", 1, 1),
                             ("knieja_lisc_olbrzym", 1, 2), ("knieja_wir", 1, 1.5), ("knieja_lis_z_lisci", 1, 1), ("knieja_klatka", 1, 1), ("knieja_konwalia", 1, 1.5), ("knieja_dzwonnica", 1, 1.333), ("knieja_paproc", 1.5, 1),
                             ("knieja_paproc_z", 1, 1), ("knieja_fala", 2, 1), ("knieja_kwiaty", 1, 1), ("knieja_slup", 1, 2)):
        made[name] = ({"t": name}, *sign("t", wide, high))
    # What hangs in the air behind or over the enemies, its middle at the point the attack names.
    for name, wide, high in (("knieja_oczy", 2, 1), ("knieja_oczy_z", 2, 1), ("knieja_szpon", .5, 1), ("knieja_ogon", 1, 1), ("knieja_lisi_pysk", 1, 1), ("knieja_lisi_smiech", 1, 1),
                             ("knieja_kokon", 1, 1.5), ("knieja_pylek", 1, 1), ("knieja_ciecie_r", 3, .375), ("knieja_klon_ciec", 1, 1), ("knieja_jastrzab", 1.333, 1)):
        made[name] = ({"t": name}, *sign("t", wide, high, foot=8 - 8 * high))
    made["knieja_ogon_l"] = ({"t": "knieja_ogon"}, *sign("t", foot=0, left=True))
    # The lower half of the jaws everyone shares, as bright as the upper one: turned over in the attack it would be dark.
    made["knieja_szczeki_d"] = ({"t": "wspolne_szczeki"}, standing("t", 0, 16, 4, 12, (0, 16, 16, 0), (16, 0, 0, 16)), UPRIGHT)
    # The giant leaf once it lies on the enemies.
    made["knieja_lisc_olbrzym_z"] = ({"t": "knieja_lisc_olbrzym"}, [sheet_of("t", "y", 0, 16, -8, 24)])
    # Its foot is a hinge: slabs of honeycomb fold up around it.
    made["knieja_plaster_p"] = ({"t": "knieja_plaster"}, *sign("t"))
    # What hangs down from the point the attack names: a vine, and a bell that swings.
    made["knieja_pnacze_b"] = ({"t": "knieja_pnacze_b"}, *sign("t", .5, 1, foot=-8))
    made["knieja_dzwon"] = ({"t": "knieja_dzwon"}, *sign("t", foot=-8))
    # The net once it is pulled up in front of them, and the spiral while the master still draws it in the air.
    made["knieja_siec_mchu_p"] = ({"t": "knieja_siec_mchu"}, *sign("t"))
    made["knieja_spirala_p"] = ({"t": "knieja_spirala"}, *sign("t", foot=0))
    # What flies and turns to the viewer (face: true), and the same leaves loose in the air.
    for name in ("knieja_listek", "knieja_lisc_debu", "knieja_pszczolka", "knieja_banka", "knieja_platek", "knieja_roza", "knieja_nasionko",
                 "knieja_bluszcz", "knieja_pisk", "knieja_nietoperzyk", "knieja_klon", "knieja_klaps"):
        made[name] = ({"t": name}, *sign("t", foot=0))
    made["knieja_pszczolka_l"] = ({"t": "knieja_pszczolka"}, *sign("t", foot=0, left=True))
    for name in ("knieja_listek", "knieja_lisc_debu", "knieja_platek", "knieja_bluszcz", "knieja_klon"):
        made[name + "_w"] = ({"t": name}, tilted("t"))
    made["knieja_nic"] = ({"t": "knieja_nic"}, crossed("t", .25))
    for name, parts in (("knieja_zoladz", acorn()), ("knieja_korzen", root()), ("knieja_dab", ancient_oak()), ("knieja_konar", bough()),
                        ("knieja_pien", torn_trunk()), ("knieja_kolec_k", root_spike()), ("knieja_drzewo_p", fist_tree()), ("knieja_piesc", wooden_fist()),
                        ("knieja_ramie", forearm()), ("knieja_drzazga", splinter())):
        made[name] = ({"s": "knieja_drewno"}, parts)
    for name, parts in (("knieja_pieniek", stump()), ("knieja_dlon", wooden_palm())):
        made[name] = ({"s": "knieja_drewno", "t": "knieja_sloje"}, parts)
    made["knieja_zadlo"] = ({"s": "knieja_zlota"}, sting())
    made["knieja_strzala"] = ({"s": "knieja_drewno", "r": "knieja_zlota"}, hunting_arrow())
    return made
