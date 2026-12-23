"""Shapes of the attacks of the companions of the Eternal Winter (45 to 59); see `legendy_companion_attacks.py`.

The halls of this region are white and light blue, so its shapes carry dark blue outlines and shadows, strong turquoise
and a little gold: white alone would not be seen on the snow. What is hard (ice, snowmen, towers, hammers) is built of
boxes, all from one picture of swatches. Tall ones stand on the bottom of the model space and are held there with
`pivot: [0, -1.5, 0]`.
"""

import math
import random

import numpy as np

from legendy_attack_kit import (TURN, UPRIGHT, blur, box, cracks, crossed, drawn, fbm, flat, grid, halo, noise, over, paint,
                                 plane, puff, ribbon, shining, sheet_of, soft, standing, star, strip, swatches, swept, tone)

# From the faint outer edge to the bright core.
FROST = ((0, 10, 34, 110, 0), (.12, 18, 58, 156, .6), (.3, 34, 112, 216, .92), (.52, 66, 186, 250, 1), (.74, 150, 232, 255, 1), (.9, 226, 250, 255, 1), (1, 255, 255, 255, 1))
SNOWY = ((0, 70, 118, 190, 0), (.18, 104, 152, 214, .6), (.4, 150, 192, 236, .92), (.62, 198, 226, 250, 1), (.84, 236, 246, 255, 1), (1, 255, 255, 255, 1))
WARM = ((0, 150, 84, 10, 0), (.16, 186, 112, 20, .4), (.4, 238, 170, 46, .85), (.66, 255, 214, 98, 1), (.88, 255, 242, 178, 1), (1, 255, 255, 240, 1))

# The swatches of all boxes, by name.
SNOW, PALE, LIGHT, ICE, BLUE, DEEP, NAVY, GLOW, GOLD, AMBER, CARROT, COAL, SCARF, WOOD, WHITE, ROSE = range(16)
BLOCKS = ((250, 253, 255), (226, 239, 254), (190, 219, 254), (112, 190, 248), (70, 140, 226), (42, 92, 184), (24, 44, 104), (124, 246, 255),
          (250, 198, 70), (198, 134, 38), (252, 134, 36), (34, 36, 48), (58, 112, 208), (122, 80, 52), (255, 255, 255), (238, 98, 112))


def spike(x, z, wide, tall, lean=None, foot=8.0, shades=(BLUE, ICE, LIGHT, SNOW), down=False):
    """A crystal of four boxes, each thinner and lighter than the one before; `down` makes it an icicle."""
    made = []
    for (low, high, k), patch in zip(((-.05, .42, 1), (.36, .7, .74), (.64, .9, .48), (.84, 1, .24)), shades):
        half = wide * k / 2
        a, b = (foot - high * tall, foot - low * tall) if down else (foot + low * tall, foot + high * tall)
        made.append(box((x - half, a, z - half), (x + half, b, z + half), patch, lean, origin=(x, foot, z)))
    return made


def ball(x, y, z, r, shades=(SNOW, PALE, SNOW), core=PALE):
    """A round lump of snow: boxes of three lengths through each other."""
    a, b, c, d = r, r * .52, r * .85, r * .74
    return [box((x - a, y - b, z - b), (x + a, y + b, z + b), shades[0]), box((x - b, y - a, z - b), (x + b, y + a, z + b), shades[1]),
            box((x - b, y - b, z - a), (x + b, y + b, z + a), shades[2]), box((x - c, y - c, z - b), (x + c, y + c, z + b), core),
            box((x - c, y - b, z - c), (x + c, y + b, z + c), core), box((x - b, y - c, z - c), (x + b, y + c, z + c), core), box((x - d, y - d, z - d), (x + d, y + d, z + d), core)]


def shaded(parts):
    """Snow is white from above and turns bluer to its sides: there SNOW becomes PALE, and PALE becomes LIGHT."""
    for part in parts:
        for side, look in part["faces"].items():
            u0, v0, u1, v1 = look["uv"]
            if side != "up" and v0 < 4 and u0 < 8:
                look["uv"] = [round(u0 + 4, 3), v0, round(u1 + 4, 3), v1]
    return parts


def ahead(parts):
    """The same boxes turned around: what was built towards +z looks ahead in the game, where -z is the way forward."""
    for part in parts:
        (x0, y0, z0), (x1, y1, z1) = part["from"], part["to"]
        part["from"], part["to"] = [round(16 - x1, 3), y0, round(16 - z1, 3)], [round(16 - x0, 3), y1, round(16 - z0, 3)]
        look = part["faces"]
        part["faces"] = {{"north": "south", "south": "north", "east": "west", "west": "east"}.get(side, side): face_ for side, face_ in look.items()}
        turn = part.get("rotation")
        if turn:
            x, y, z = turn["origin"]
            part["rotation"] = {**turn, "origin": [round(16 - x, 3), y, round(16 - z, 3)], "angle": turn["angle"] if turn["axis"] == "y" else -turn["angle"]}
    return parts


# ---------------------------------------------------------------- snow, for everyone here

def zima_puch():
    """A puff of snow, blue in its shadows."""
    return puff(64, 31, SNOWY, 10)


# ---------------------------------------------------------------- 45 the polar bear: snow with paws

def zima_odcisk():
    """The print of his paw, pressed deep into the snow."""
    hole, rim = (58, 116, 206), (232, 244, 255)
    toes = ((-.62, -.24, .15, .2, -28), (-.33, -.52, .16, .21, -12), (0, -.62, .165, .22), (.33, -.52, .16, .21, 12), (.62, -.24, .15, .2, 28))
    parts = [(rim, (.03, .4, .66, .5))] + [(rim, (x + .03, y + .04, rx + .07, ry + .07, *turn)) for x, y, rx, ry, *turn in toes]
    parts += [(hole, [(-.52, .42), (-.34, .08), (0, -.06), (.34, .08), (.52, .42), (.32, .74), (0, .66), (-.32, .74)], "soft")]
    parts += [(hole, toe) for toe in toes]
    for x, y, rx, ry, *turn in toes:  # his claws
        a = math.radians(turn[0] if turn else 0)
        parts.append(((26, 50, 120), [(x + math.sin(a) * ry, y - math.cos(a) * ry), (x * 1.16 + math.sin(a) * (ry + .16), y - math.cos(a) * (ry + .17))], (.09, .03)))
    return drawn(64, parts, light=-.2)


def zima_lapa():
    """His paw, made of snow: it comes down with its pads and claws ahead."""
    fur, shade, pad, claw, mark = (247, 251, 255), (184, 212, 246), (255, 132, 158), (30, 56, 132), (72, 214, 244)
    # The arm ends in loose snow.
    parts = [(shade, (x, y, r, r)) for x, y, r in ((.42, -.76, .2), (.16, -.8, .17))] + [(fur, (x, y, r, r)) for x, y, r in ((.4, -.74, .155), (.13, -.78, .155), (.6, -.9, .05))]
    parts += [(shade, [(-.5, -.72), (-.5, -.6), (-.62, -.34), (-.5, -.2), (-.66, .1), (.66, .1), (.5, -.2), (.62, -.34), (.5, -.6), (.5, -.72)]),
              (fur, [(-.42, -.74), (-.41, -.6), (-.52, -.36), (-.4, -.2), (-.5, .1), (.5, .1), (.4, -.2), (.52, -.36), (.41, -.6), (.42, -.74)]),
              (mark, [(-.5, -.6), (-.2, -.5), (0, -.54), (.2, -.5), (.5, -.6), (.47, -.44), (.2, -.34), (0, -.38), (-.2, -.34), (-.47, -.44)])]
    for x, y, long in ((.7, .56, .3), (.24, .74, .24)):  # claws below the toes
        parts.append((claw, [(x - .1, y + .06), (x + .12, y + .06), (x + .05, y + long), (x + .02, y + long + .03)]))
    parts += [(shade, [(-.8, .34), (-.7, -.06), (-.3, -.22), (.3, -.22), (.7, -.06), (.8, .34), (.62, .6), (-.62, .6)], "soft"),
              (fur, [(-.74, .3), (-.64, -.04), (-.28, -.18), (.28, -.18), (.64, -.04), (.74, .3), (.58, .52), (-.58, .52)], "soft"),
              (fur, (.68, .48, .215, .24, -14)), (fur, (.24, .62, .225, .25)), (pad, (0, .22, .36, .25)), (pad, (.2, .3, .2, .18)), (pad, (.68, .5, .105, .13, -14)), (pad, (.24, .64, .115, .135))]
    return halo(drawn(96, parts, mirror=True), (70, 170, 250), 4, .35)


def zima_lawina():
    """The front of an avalanche: lumps of snow that roll over each other, crumbs thrown ahead."""
    rng = random.Random(14)
    parts = [((92, 146, 218), [(-1, .5), (-.97, .1), (-.7, -.12), (-.35, -.26), (0, -.3), (.35, -.26), (.7, -.12), (.97, .1), (1, .5)], "soft")]
    for tones, low, high, size, count in ((((150, 194, 238), (124, 174, 228)), -.3, -.1, (.13, .19), 13), (((198, 224, 250), (172, 208, 244)), -.16, .1, (.14, .22), 14),
                                         (((250, 253, 255), (226, 240, 254)), .04, .36, (.15, .25), 15)):
        for k in range(count):
            x = -.92 + 1.84 * (k + rng.uniform(.1, .9)) / count
            r = rng.uniform(*size)
            parts.append((rng.choice(tones), (x, rng.uniform(low, high) + .26 * x * x, r, r * .86)))
    for k in range(12):  # its foot
        x = -.95 + 1.9 * (k + rng.uniform(.2, .8)) / 12
        parts.append((rng.choice(((244, 250, 255), (214, 233, 252))), (x, .43, rng.uniform(.1, .15), .11)))
    for k in range(17):
        x, r = rng.uniform(-.9, .9), rng.uniform(.018, .05)
        parts.append((rng.choice(((250, 253, 255), (190, 220, 250))), (x, -.36 - rng.uniform(0, .11) + .22 * x * x, r, r)))
    return drawn(128, parts, h=64, line=.42)


def zima_pysk():
    """A bear's head of blown snow that roars at whoever looks at it."""
    fur, shade, dark, mouth, tongue, tooth, eye = (248, 252, 255), (178, 208, 246), (30, 52, 124), (92, 22, 60), (246, 104, 130), (255, 255, 246), (96, 240, 255)
    parts = [(shade, (.62, -.66, .26, .25)), (dark, (.6, -.63, .14, .13)), (shade, [(-.8, -.1), (-.62, -.66), (0, -.84), (.62, -.66), (.8, -.1), (.92, .3), (.72, .86), (0, .97), (-.72, .86), (-.92, .3)], "soft"),
             (fur, [(-.7, -.12), (-.54, -.62), (0, -.78), (.54, -.62), (.7, -.12), (.74, .3), (.56, .7), (0, .84), (-.56, .7), (-.74, .3)], "soft"),
             (dark, [(.18, -.26), (.56, -.44), (.5, -.16), (.3, -.1)]), (eye, [(.24, -.25), (.5, -.37), (.46, -.19), (.32, -.15)]), (shade, [(.12, -.36), (.6, -.62)], (.07, .1)),
             (shade, [(-.36, .1), (0, -.16), (.36, .1), (.3, .24), (-.3, .24)], "soft"), (dark, [(-.18, -.08), (.18, -.08), (.1, .06), (0, .11), (-.1, .06)], "soft"),
             (mouth, [(-.42, .22), (0, .16), (.42, .22), (.38, .62), (.2, .82), (-.2, .82), (-.38, .62)], "soft"), (tongue, (0, .72, .2, .11)),
             (tooth, [(.24, .2), (.38, .22), (.3, .46)]), (tooth, [(.06, .18), (.16, .19), (.11, .29)]), (tooth, [(.2, .78), (.32, .68), (.24, .54)])]
    return halo(drawn(64, parts, mirror=True, glow=(eye,)), (110, 200, 255), 4, .5)


def zima_kra_pek():
    """The floe under the enemies: white slabs that come apart, dark sea between them."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u, v)
    rng = np.random.default_rng(45)
    ring = [(0, 0)] + [(math.cos(TURN * (k + .3 * rng.random()) / c) * d, math.sin(TURN * (k + .3 * rng.random()) / c) * d) for c, d in ((5, .38), (9, .74)) for k in range(c)]
    far = np.stack([np.hypot(u - x + .05 * (fbm((n, n), (9, 9), 3) - .5), v - y) for x, y in ring])
    two = np.sort(far, axis=0)[:2]
    near, gap = far.argmin(axis=0), two[1] - two[0]
    rim = .93 + .05 * np.sin(np.arctan2(v, u) * 9 + 1)
    inside, open_ = r < rim, gap < .035 + .075 * r
    shade = rng.uniform(.86, 1, len(ring))[near]
    sea = np.where((gap < .012 + .03 * r)[..., None], np.array((14, 40, 108)), np.array((34, 88, 182))) / 255
    slab = np.array((236, 247, 255)) / 255 * shade[..., None]
    lip = (gap < .075 + .075 * r) & ~open_
    slab = np.where(lip[..., None], np.array((148, 202, 250)) / 255, slab)
    out = np.concatenate([np.where(open_[..., None], sea, slab), (inside & ~((r > .8) & open_))[..., None].astype(float)], axis=-1)
    edge = inside & (r > rim - .035)
    out[edge, :3] = np.array((96, 160, 232)) / 255
    return out


def floe():
    """A slab of ice with snow on it."""
    return [box((-1, 6.4, 1.4), (17, 8.6, 14.8), SNOW), box((1.6, 6.3, -1.2), (13.4, 8.4, 17.2), PALE), box((-.4, 3.4, 2), (16.4, 6.6, 14.2), ICE), box((2.2, 3.5, -.6), (12.8, 6.5, 16.6), ICE),
            box((2.6, 1.4, 3), (13.4, 3.6, 13), BLUE), box((3, 8.5, 4), (9, 9.4, 11), SNOW)]


# ---------------------------------------------------------------- 46 the snow moth

def zima_cma():
    """One pair of wings of the great moth of frost, its right side; the body is at the left edge of the picture."""
    edge, silver, blue, sky, dark, gold = (24, 176, 214), (240, 247, 255), (150, 196, 246), (92, 230, 255), (30, 56, 132), (255, 208, 96)
    parts = [
        # the long tail wing, then the lower and the upper one
        (blue, [(-.95, .3), (-.3, .34), (.22, .62), (.3, 1.0), (.12, 1.4), (-.16, 1.36), (-.3, 1.0), (-.8, .72)], "soft"),
        (silver, [(-.95, .32), (-.36, .4), (.08, .66), (.14, .94), (-.1, 1.08), (-.36, .88), (-.8, .62)], "soft"),
        (edge, [(-.98, .28), (-.7, -.5), (-.2, -1.12), (.42, -1.42), (.9, -1.36), (.97, -1.0), (.8, -.42), (.52, .1), (0, .42), (-.6, .46)], "soft"),
        (silver, [(-.98, .24), (-.66, -.44), (-.16, -.98), (.4, -1.24), (.78, -1.2), (.82, -.94), (.66, -.42), (.4, .02), (-.06, .3), (-.6, .36)], "soft"),
        (blue, [(-.98, .2), (-.6, -.28), (-.12, -.7), (.34, -.92), (.56, -.84), (.5, -.44), (.26, -.06), (-.14, .16), (-.62, .28)], "soft")]
    for x, y in ((.82, -1.3), (.7, -.62), (.48, -.1), (.02, .3), (-.52, -.5), (-.1, -.98), (.38, -1.32)):
        parts.append((silver, [(-.95, .22), (x * .92, y * .95)], (.05, .02)))
    # eyes on the wings
    parts += [(dark, (.2, -.5, .24, .25)), (gold, (.2, -.5, .17, .18)), (dark, (.2, -.5, .105, .11)), (sky, (.17, -.54, .05, .055)),
              (dark, (-.18, .8, .14, .15)), (sky, (-.18, .8, .085, .09)), (gold, (.74, -1.14, .07, .07)), (gold, (.66, -.86, .055, .055)), (gold, (.54, -.62, .045, .045))]
    return halo(drawn(64, parts, h=96, glow=(sky, gold)), (90, 214, 255), 3, .5)


def zima_cma_cialo():
    """The body of the great moth, from its feathered feelers to its tail."""
    fur, shade, gold, eye = (246, 250, 255), (176, 206, 246), (255, 206, 92), (26, 44, 104)
    parts = [(gold, [(.08, -.8), (.3, -1.3), (.72, -1.62)], (.1, .05))]
    parts += [(gold, [(.14 + .13 * k, -1.0 - .15 * k), (.36 + .14 * k, -.98 - .17 * k)], (.06, .03)) for k in range(4)]
    parts += [(shade, [(-.22, .1), (.22, .1), (.3, .7), (.16, 1.4), (0, 1.62), (-.16, 1.4), (-.3, .7)], "soft"), (fur, (0, -.12, .5, .46)), (fur, (0, .5, .27, .14)), (fur, (0, .84, .24, .13)),
              (fur, (0, 1.14, .17, .11)), (fur, (0, -.7, .36, .3)), (eye, (.2, -.72, .12, .15)), ((255, 255, 255), (.17, -.77, .045, .05)), ((255, 150, 176), (.27, -.56, .06, .04))]
    return drawn(32, parts, h=64, mirror=True)


def wings(texture, foot, top):
    """Both wings of a creature from one picture, hinged in the middle: a narrower scale folds them."""
    return (standing(texture, 8, 24, foot, top, (0, 0, 16, 16), (0, 16, 16, 0)) + standing(texture, -8, 8, foot, top, (16, 0, 0, 16), (16, 16, 0, 0)))


def zima_pyl():
    """Dust of frost that trickles down: crystals and the threads they draw."""
    w, h = 64, 96
    rng = random.Random(46)
    parts = []
    for k in range(13):
        x, y, long = -.84 + 1.68 * (k + rng.random()) / 13, rng.uniform(-.9, 1.1), rng.uniform(.35, .7)
        parts.append((((92, 200, 250), (164, 222, 254))[k % 2], [(x, y - long), (x, y)], (.02, .075)))
    for k in range(27):
        x, y = -.86 + 1.72 * ((k * 7) % 27 + rng.random()) / 27, -1.25 + 2.5 * (k + rng.random()) / 27
        r = rng.uniform(.08, .17)
        tone_ = ((250, 254, 255), (70, 214, 255), (196, 232, 255), (120, 170, 250))[k % 4]
        parts.append((tone_, [(x, y - r * 1.5), (x + r, y), (x, y + r * 1.5), (x - r, y)]))
    return drawn(w, parts, h=h, line=.36)


def zima_rozeta():
    """A flower of frost that spreads over the ground."""
    n = 64
    parts = []
    for count, long, wide, turn, body in ((7, .95, .3, .5, (52, 146, 236)), (7, .74, .27, 0, (132, 206, 252)), (7, .46, .2, .5, (226, 244, 255))):
        for k in range(count):
            a = TURN * (k + turn) / count
            c, s_ = math.cos(a), math.sin(a)
            shape = [(0, 0), (long * .4, wide * .62), (long * .72, wide * .55), (long, 0), (long * .72, -wide * .55), (long * .4, -wide * .62)]
            parts.append((body, [(x * c - y * s_, x * s_ + y * c) for x, y in shape], "soft"))
            parts.append(((250, 254, 255), [(c * .1, s_ * .1), (c * long * .8, s_ * long * .8)], (.05, .02)))
    parts.append(((255, 214, 110), (0, 0, .13, .13)))
    return drawn(n, parts, light=.12)


def zima_lampka():
    """The small warm light every moth flies to."""
    n = 48
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    heat = np.where(r < .3, 1, .8 * np.clip(1 - (r - .3) / .22, 0, 1)) + .3 * np.clip(1 - r / .95, 0, 1)
    rays = np.abs((a / TURN * 8) % 1 - .5) * 2
    return paint(np.maximum(heat, np.where((r < .92) & (r > .4), .75 * soft(rays, .86, 1) * (1 - r * .6), 0)), WARM, 8)


def zima_platek():
    """A petal of a flower of frost, its root at the bottom."""
    rim, body, vein = (36, 130, 226), (150, 214, 252), (250, 254, 255)
    parts = [(rim, [(-.3, 1.98), (-.72, 1.1), (-.86, .2), (-.6, -.9), (0, -1.96), (.6, -.9), (.86, .2), (.72, 1.1), (.3, 1.98)], "soft"),
             (body, [(-.22, 1.9), (-.56, 1.06), (-.66, .2), (-.44, -.8), (0, -1.6), (.44, -.8), (.66, .2), (.56, 1.06), (.22, 1.9)], "soft"), (vein, [(0, 1.9), (0, -1.3)], (.16, .05))]
    for y, long in ((1.2, .42), (.7, .5), (.2, .5), (-.3, .42), (-.75, .28)):
        parts += [(vein, [(0, y), (long, y - .42)], (.1, .04)), (vein, [(long * .5, y - .2), (long * .72, y - .1)], (.06, .03))]
    return drawn(32, parts, h=64, mirror=True)


# ---------------------------------------------------------------- 47 the narwhal: a small knight and his lance

def horn():
    """His horn as a lance of light: a twisted cone that points ahead."""
    parts, rows = [], 13
    for k in range(rows):
        s = k / rows
        half, z = 3.6 * (1 - s) ** .85 + .35, 24 - 39.4 * s
        parts.append(box((8 - half, 8 - half, z - 39.4 / rows - .3), (8 + half, 8 + half, z), (SNOW, GLOW)[k % 2], ("z", (k * 30) % 90 - 45), glow=True))
        parts.append(box((8 - half * 1.26, 8 - half * .46, z - 1.5), (8 + half * 1.26, 8 + half * .46, z - .4), BLUE, ("z", (k * 30) % 90 - 45)))
    parts += [box((3.2, 3.2, 23.6), (12.8, 12.8, 26), GOLD, glow=True), box((3.2, 3.2, 23.5), (12.8, 12.8, 26.1), AMBER, ("z", 45)), box((4.6, 4.6, 26), (11.4, 11.4, 28), BLUE)]
    return parts


def lighthouse():
    """His horn as large as a lighthouse: twisted stripes, a golden gallery and a lamp at the tip."""
    parts, rows = [], 9
    for k in range(rows):
        half, y = 9.6 - 5.6 * (k / rows) ** .8, -15.8 + 34.2 * k / rows
        turn_ = ("y", (k * 24) % 90 - 45)
        parts.append(box((8 - half, y - .2, 8 - half), (8 + half, y + 34.2 / rows, 8 + half), (DEEP, SNOW, ICE)[k % 3], turn_, glow=k % 3 == 1))
        parts.append(box((8 - half - .7, y + 34.2 / rows - .8, 8 - half - .7), (8 + half + .7, y + 34.2 / rows + .3, 8 + half + .7), (GLOW, BLUE, DEEP)[k % 3], turn_, glow=k % 3 == 0))
    parts += [box((1.6, 18.4, 1.6), (14.4, 20.2, 14.4), GOLD), box((3.4, 20, 3.4), (12.6, 21, 12.6), DEEP), box((4.8, 20.8, 4.8), (11.2, 26.6, 11.2), WHITE, glow=True), box((4.6, 22.4, 4.6), (11.4, 24.8, 11.4), GOLD, glow=True)]
    parts += [box((x - .7, 20, z - .7), (x + .7, 26.8, z + .7), AMBER) for x in (4, 12) for z in (4, 12)]
    return parts + [box((2.8, 26.4, 2.8), (13.2, 28, 13.2), BLUE), box((5, 27.8, 5), (11, 29.6, 11), DEEP), box((6.8, 29.4, 6.8), (9.2, 32, 9.2), GOLD, glow=True)]


def zima_przerebel():
    """The hole he dives into: black water in broken ice."""
    n = 96
    rng = random.Random(47)
    ice, shade, water, wave = (236, 247, 255), (120, 186, 242), (16, 44, 112), (64, 150, 232)
    parts = []
    for k in range(11):  # the broken rim
        a = TURN * (k + rng.uniform(-.2, .2)) / 11
        r = rng.uniform(.76, .92)
        side = rng.uniform(.2, .3)
        points = [(math.cos(a + d) * q, math.sin(a + d) * q) for d, q in ((-side, .56), (-side * .9, r * .94), (0, r), (side * .9, r * .9), (side, .56))]
        parts.append(((ice, shade, (196, 226, 250))[k % 3], points))
    parts.append((water, [(math.cos(TURN * k / 11 + .2) * (.6 + .08 * (k % 2)), math.sin(TURN * k / 11 + .2) * (.6 + .08 * (k % 2))) for k in range(11)]))
    parts += [(wave, [(-.38, .02), (-.2, -.1), (0, .02), (.2, -.1), (.38, .02)], .05), (wave, [(-.24, .26), (-.08, .16), (.08, .26), (.24, .16)], .045), (wave, [(-.18, -.26), (0, -.35), (.18, -.26)], .045),
              (ice, [(.2, .34), (.36, .22), (.46, .36), (.3, .46)]), (ice, [(-.46, -.2), (-.3, -.32), (-.24, -.18), (-.38, -.08)])]
    return drawn(n, parts)


def zima_fala():
    """A wave of the cold sea with floes on its back."""
    w, h = 96, 48
    deep, blue, light, foam, floe, under = (20, 60, 150), (40, 118, 214), (92, 194, 250), (246, 252, 255), (236, 247, 255), (112, 180, 240)
    crest = [(-1, .5), (-.96, .34), (-.84, .1), (-.66, -.04), (-.46, .0), (-.24, -.14), (.06, -.08), (.34, -.2), (.6, -.1), (.78, -.04), (.92, .16), (.97, .36), (1, .5)]
    parts = [(foam, [(x, y - .06) for x, y in crest], "soft"), (blue, [(x, y + .04) for x, y in crest], "soft"),
             (light, [(-.9, .32), (-.6, .16), (-.3, .2), (.04, .1), (.4, .06), (.7, .14), (.92, .3), (.7, .24), (.36, .18), (.04, .22), (-.3, .3), (-.6, .26)], "soft"),
             (deep, [(-1, .5), (-.8, .4), (-.4, .42), (0, .34), (.4, .38), (.8, .36), (1, .5)], "soft")]
    for x, y, wide, tall, lean in ((-.66, -.2, .2, .12, .05), (-.12, -.3, .25, .15, -.07), (.48, -.33, .22, .13, .06)):
        parts += [(under, [(x - wide, y + lean), (x + wide, y - lean), (x + wide * .72, y + tall - lean), (x - wide * .66, y + tall + lean)]),
                  (floe, [(x - wide, y + lean), (x - wide * .7, y - tall * .5 + lean), (x + wide * .74, y - tall * .5 - lean), (x + wide, y - lean), (x + wide * .9, y + tall * .3 - lean), (x - wide * .9, y + tall * .3 + lean)])]
    for x, y in ((-.86, -.12), (-.36, -.26), (.2, -.4), (.76, -.3), (.88, -.1)):
        parts.append((foam, (x, y, .035, .035)))
    return drawn(w, parts, h=h, line=.42)


def zima_snop():
    """A beam of the lighthouse: its lamp is at the bottom, it widens and fades to the top."""
    w, h = 48, 96
    u, v = plane(w, h)
    up = (1 - v) / 2
    wide = .1 + .86 * up
    d = np.abs(u) / wide
    heat = np.where(d < 1, (1 - .55 * d) * (1 - up) ** .8 * 1.1 + .06 * np.sin(u * 22 / wide) * (1 - up), 0)
    return paint(np.where(d < 1, np.maximum(heat, .1 * (1 - up)), 0), WARM, 9)


# ---------------------------------------------------------------- 48 the little snowman: the battle always starts with him

def snow_face(x, y, z, r, look=0.0, nose=1.0):
    """Eyes, carrot, cheeks and a smile on the side of a ball that looks back at the player."""
    f, k = z + r, r / 7
    parts = [box((x + s * 2.7 * k - 1.05 * k + look, y + .4 * k, f - .8 * k), (x + s * 2.7 * k + 1.05 * k + look, y + 3.6 * k, f + .5 * k), COAL) for s in (-1, 1)]
    parts += [box((x + s * 2.7 * k - .1 * k + look, y + 2.2 * k, f + .3 * k), (x + s * 2.7 * k + .8 * k + look, y + 3.3 * k, f + .7 * k), WHITE, glow=True) for s in (-1, 1)]
    parts += [box((x + s * 4.5 * k - .8 * k, y - 1.5 * k, f - 1.4 * k), (x + s * 4.5 * k + .7 * k, y - .4 * k, f + .1 * k), ROSE) for s in (-1, 1)]
    parts += [box((x + d * k - .45 * k, y - (2.9 - .16 * d * d) * k, f - .8 * k), (x + d * k + .45 * k, y - (2.0 - .16 * d * d) * k, f + .4 * k), COAL) for d in (-2.6, -1.35, 0, 1.35, 2.6)]
    return parts + [box((x - 1.1 * k, y - 1.1 * k, f - .4 * k), (x + 1.1 * k, y + 1 * k, f + 2 * k * nose), CARROT), box((x - .75 * k, y - .85 * k, f + 2 * k * nose), (x + .75 * k, y + .6 * k, f + 4 * k * nose), CARROT),
                    box((x - .4 * k, y - .6 * k, f + 4 * k * nose), (x + .4 * k, y + .2 * k, f + 5.6 * k * nose), AMBER)]


def snow_hat(x, y, z, r):
    """The blue hat with crystals on it, as the little one wears it."""
    k = r / 7
    return ([box((x - 6.4 * k, y, z - 6.4 * k), (x + 6.4 * k, y + 1.5 * k, z + 6.4 * k), SCARF), box((x - 4.6 * k, y + 1.4 * k, z - 4.6 * k), (x + 4.6 * k, y + 4.2 * k, z + 4.6 * k), SCARF),
             box((x - 4.8 * k, y + 1.4 * k, z - 4.8 * k), (x + 4.8 * k, y + 2.4 * k, z + 4.8 * k), GOLD)]
            + [part for dx, dz, tall in ((0, 0, 4.6), (-3, 1, 3), (3, -1, 3.2)) for part in spike(x + dx * k, z + dz * k, 2.2 * k, tall * k, foot=y + 4.1 * k, shades=(ICE, GLOW, GLOW, SNOW))])


def snow_head():
    """His own head, ready to be thrown."""
    return ball(8, 8, 8, 8) + snow_face(8, 8, 8, 8) + snow_hat(8, 15, 8, 6.6)


def zima_sniezka():
    """A snowball pressed by small hands: not quite round, with dents and a crumb flying off."""
    dark, mid, snow = (128, 180, 238), (204, 228, 252), (252, 254, 255)
    outline = [(math.cos(TURN * k / 9) * r, math.sin(TURN * k / 9) * r) for k, r in enumerate((.8, .86, .78, .84, .8, .87, .8, .84, .79))]
    parts = [(dark, outline, "soft"), (mid, [(x * .9 - .05, y * .9 - .06) for x, y in outline], "soft"), (snow, [(x * .7 - .12, y * .7 - .16) for x, y in outline], "soft")]
    parts += [(mid, (.2, -.1, .13, .09, 20)), (mid, (-.3, .12, .11, .08, -20)), (dark, (.36, .32, .12, .08, -30)), (dark, (-.1, .5, .13, .07)), (snow, (-.3, -.36, .16, .11, -20)), (mid, (.83, -.62, .08, .07)), (snow, (-.84, .56, .07, .06))]
    return drawn(48, parts)


def snowman():
    """A snowman as large as a house who lands on enemies, shrugs and looks as if it had not been him."""
    parts = ball(8, -5.6, 8, 10.4) + ball(8, 7.6, 8, 7.8) + ball(8, 18.6, 8, 6.6)
    parts += snow_face(8, 18.6, 8, 6.6, .5) + snow_hat(8, 23.8, 8, 5.4)
    parts += [box((1.4, 12, 1.4), (14.6, 14.6, 14.6), SCARF), box((10.4, 5.2, 13), (13.2, 13.4, 15.4), SCARF, ("z", 9), origin=(12, 13, 14)), box((10.2, 3.6, 12.9), (13.4, 5.4, 15.5), GOLD, ("z", 9), origin=(12, 13, 14))]
    parts += [box((7, y, 14.9 + d), (9, y + 2, 16.5 + d), COAL) for y, d in ((8.8, .2), (4.8, .4), (-2, 2.4))]
    for side in (-1, 1):  # the arms of a shrug: out, up, and three twigs for fingers
        x = 8 + side * 6.6
        lean = ("z", 22 * side)
        parts += [box((min(x, x + side * 9), 7.6, 7.2), (max(x, x + side * 9), 9.1, 8.8), WOOD, lean, origin=(x, 8.2, 8)), box((x + side * 7.9 - .8, 11, 7.2), (x + side * 7.9 + .8, 17.4, 8.8), WOOD),
                  box((x + side * 7.9 - .6, 16.4, 7.3), (x + side * 7.9 + .6, 21.4, 8.7), WOOD, ("z", 34), origin=(x + side * 7.9, 17, 8)),
                  box((x + side * 7.9 - .6, 16.4, 7.3), (x + side * 7.9 + .6, 21.4, 8.7), WOOD, ("z", -34), origin=(x + side * 7.9, 17, 8))]
    return parts


def drift():
    """The drift his snowballs leave: the enemy stands in it up to the waist, with a carrot and buttons on."""
    parts = []
    for r, low, high, patch in ((14.4, 7.6, 10.2, PALE), (12.4, 9.6, 13, SNOW), (9.4, 12.6, 15.8, SNOW), (6.2, 15.4, 18, SNOW)):
        parts += [box((8 - r, low, 8 - r * .62), (8 + r, high, 8 + r * .62), patch), box((8 - r * .62, low, 8 - r), (8 + r * .62, high, 8 + r), patch), box((8 - r * .86, low, 8 - r * .86), (8 + r * .86, high - .3, 8 + r * .86), patch)]
    parts += [box((x - 1, y, z), (x + 1, y + 1.9, z + 1.4), COAL) for x, y, z in ((7.6, 9.2, 20), (8.2, 12.8, 16.6))]
    return parts + [box((x - r, 7.8, z - r), (x + r, 7.8 + r * 1.5, z + r), SNOW, ("y", turn)) for x, z, r, turn in ((-4, -3, 2.6, 20), (21, 1, 3, -15), (-3.4, 18, 3, 30), (18.6, 19, 2.4, 10))]


def zima_cien():
    """The shadow of something large that falls."""
    n = 32
    u, v = grid(n)
    return tone(np.round(soft(1 - np.hypot(u, v), 0, .45) * 4) / 4, (20, 40, 108), .62)


def zima_plask():
    """A snowball that hit its mark: a splash of snow with crumbs around it."""
    rng = random.Random(48)
    dark, mid, snow = (112, 172, 236), (190, 222, 250), (252, 254, 255)
    outline = [(math.cos(TURN * k / 18) * r, math.sin(TURN * k / 18) * r) for k, r in enumerate(rng.uniform(.74, .95) if k % 2 else rng.uniform(.36, .46) for k in range(18))]
    parts = [(dark, outline, "soft"), (mid, [(x * .82 - .02, y * .82 - .03) for x, y in outline], "soft"), (snow, [(x * .62 - .04, y * .62 - .06) for x, y in outline], "soft"), (snow, (-.06, -.08, .32, .3))]
    for k in range(12):
        a, r, size = rng.uniform(0, TURN), rng.uniform(.76, .94), rng.uniform(.035, .075)
        parts.append((rng.choice((snow, mid)), (math.cos(a) * r, math.sin(a) * r, size, size)))
    return drawn(64, parts)


# ---------------------------------------------------------------- 49 the snowy owl: the silent guard of the night

def fan(count, first, last, long, wide, x=0.0, y=0.0, tones=((250, 253, 255), (206, 228, 252)), tip=(52, 96, 190)):
    """Feathers side by side like a fan, from the angle `first` to `last` (0 is to the right, 90 is up)."""
    parts = []
    for k in range(count):
        s = k / (count - 1)
        a, r = math.radians(first + (last - first) * s), long[0] + (long[1] - long[0]) * s
        c, q = math.cos(a), -math.sin(a)

        def at(along, across):
            return x + c * r * along - q * wide * across, y + q * r * along + c * wide * across
        parts += [(tones[k % len(tones)], [at(0, .5), at(.5, 1), at(.92, .8), at(1, 0), at(.92, -.8), at(.5, -1), at(0, -.5)], "soft"),
                  (tip, [at(.8, .86), at(.92, .8), at(1, 0), at(.92, -.8), at(.8, -.86), at(.86, 0)], "soft"), ((160, 196, 240), [at(.12, 0), at(.84, 0)], (.022, .012))]
    return parts


def zima_sowa():
    """The white owl with its wings up, just before it strikes. It does not look friendly."""
    white, shade, dark, gold, eye = (250, 253, 255), (190, 216, 248), (28, 44, 108), (252, 190, 60), (255, 236, 130)
    parts = fan(7, 6, 74, (.72, 1.0), .105, .14, -.02) + fan(5, -8, 40, (.42, .62), .1, .1, .04, ((226, 240, 254), (182, 212, 248)), (120, 166, 228))
    parts += [(shade, [(-.2, .6), (.2, .6), (.26, .96), (0, .9), (-.26, .96)]), (shade, (0, .22, .32, .5)), (white, (0, .2, .27, .45))]
    parts += [((120, 160, 220), (x, y, .035, .026)) for x, y in ((.08, .1), (.18, .2), (.06, .28), (.16, .38), (.05, .46), (0, .18), (0, .37))]
    parts += [(shade, (0, -.4, .35, .3)), (white, (0, -.42, .31, .27)), (shade, [(.1, -.6), (.36, -.84), (.31, -.52)]), (white, [(.14, -.6), (.32, -.76), (.28, -.52)]),
              (shade, (.14, -.4, .15, .155)), (gold, (.14, -.4, .115, .12)), (dark, (.13, -.395, .062, .07)), (eye, (.105, -.43, .026, .028)), (dark, [(.0, -.47), (.3, -.62), (.31, -.55), (.03, -.4)]),
              (gold, [(-.055, -.36), (.055, -.36), (0, -.2)])]
    parts += [(gold, [(.14, .62), (.16, .74)], .09)] + [(dark, [(.16 + d, .74), (.16 + d * 2.0, .92)], (.075, .02)) for d in (-.08, 0, .08)]
    return halo(drawn(96, parts, mirror=True, glow=(gold, eye)), (120, 206, 255), 4, .45)


def zima_szpony():
    """Its feet, talons first; the feathered legs come out of blown snow."""
    n = 64
    white, shade, gold, amber, claw, shine = (250, 253, 255), (176, 208, 246), (252, 194, 72), (206, 138, 40), (26, 42, 108), (116, 176, 246)
    parts = [(shade, (.5, -.52, .4, .3)), (shade, (.24, -.6, .24, .2)), (shade, (.78, -.62, .2, .2)), (white, (.5, -.56, .35, .27)), (white, (.24, -.64, .19, .15)), (white, (.78, -.66, .15, .15)), (white, (.5, -.8, .3, .17)),
             (shade, [(.4, -.56), (.44, -.4)], .05), (shade, [(.58, -.56), (.56, -.38)], .05)]
    for (x, y), (tx, ty) in (((.44, -.02), (.12, .34)), ((.52, .02), (.5, .5)), ((.6, -.02), (.88, .3))):
        dx = (tx - .5) * .34
        parts += [(amber, [(.5, -.26), (x, y + .02), (tx, ty)], (.2, .19)), (gold, [(.49, -.26), (x - .01, y), (tx - .01, ty - .02)], (.13, .12)),
                  (claw, [(tx - .13, ty - .05), (tx + .13, ty - .05), (tx + .1 + dx * .4, ty + .24), (tx - dx * .5, ty + .5), (tx - .08 + dx * .4, ty + .22)], "soft"), (shine, [(tx - .03, ty + .04), (tx - .01 + dx * .3, ty + .26)], (.06, .02))]
    return drawn(n, parts, mirror=True)


def zima_sopel():
    """A feather of ice: it falls point first and stays in the ground."""
    w, h = 32, 96
    rim, body, light, vein = (38, 110, 214), (128, 200, 252), (236, 249, 255), (255, 255, 255)
    right = [(0, 2.96), (.24, 2.3), (.6, 1.5), (.78, .5), (.74, -.6), (.52, -1.7), (.2, -2.6), (0, -2.94)]
    parts = [(rim, [(-x, y) for x, y in right[::-1]] + right), (body, [(-x * .74, y * .93) for x, y in right[::-1]] + [(x * .74, y * .93) for x, y in right])]
    parts += [(light, [(-x * .66, y * .88) for x, y in right[::-1]] + [(-.06, 2.4), (-.06, -2.5)])]
    for y in (1.6, 1.0, .4, -.2, -.8, -1.4):  # the barbs, and the notches between them
        parts += [(rim, [(.08, y + .3), (.62, y - .28)], (.05, .1)), (body, [(-.08, y + .3), (-.52, y - .2)], (.05, .1))]
    parts += [(rim, [(.95, .72), (.42, .98), (.92, 1.12)]), (vein, [(0, 2.7), (0, -2.6)], (.16, .1))]
    return drawn(w, parts, h=h)


def moon(n, state=0):
    """The moon of ice: whole, then full of cracks (1), at last in plates that drift apart (2)."""
    u, v = grid(n)
    r = np.hypot(u, v)
    rng = np.random.default_rng(49)
    parts = [((92, 142, 226), (0, 0, .84, .84)), ((168, 208, 250), (-.03, -.03, .79, .79)), ((222, 240, 255), (-.12, -.13, .66, .66)), ((248, 253, 255), (-.2, -.22, .48, .48))]
    for x, y, size in ((.3, -.3, .17), (-.34, .1, .2), (.12, .34, .15), (.5, .16, .1), (-.12, -.46, .1), (-.18, .56, .1), (-.56, -.26, .08), (.42, .52, .08)):
        parts += [((112, 162, 234), (x, y, size, size * .92)), ((152, 194, 246), (x + size * .16, y + size * .2, size * .74, size * .64))]
    disc = drawn(n, parts)
    if state == 0:
        return halo(disc, (120, 210, 255), 5, .6)
    seeds = [(0.05, .02)] + [(math.cos(TURN * (k + .35 * rng.random()) / c) * d, math.sin(TURN * (k + .35 * rng.random()) / c) * d) for c, d in ((5, .4), (8, .74)) for k in range(c)]

    def cells(x, y):
        # Ice breaks along jagged lines, and some of its cracks are only hairs.
        x, y = x + .3 * (fbm((n, n), (7, 7), 5) - .5) + .1 * (fbm((n, n), (19, 19), 6) - .5), y + .3 * (fbm((n, n), (7, 7), 7) - .5) + .1 * (fbm((n, n), (19, 19), 8) - .5)
        far = np.stack([np.hypot(x - a, y - b) for a, b in seeds])
        two, which = np.sort(far, axis=0)[:2], np.argsort(far, axis=0)[:2]
        return which[0], two[1] - two[0], (np.minimum(*which) * 37 + np.maximum(*which) * 11) % 5 / 4
    if state == 1:
        _, gap, weight = cells(u, v)
        deep = weight * soft(1 - r, 0, .9)
        disc[(gap < .02 + .09 * deep) & (r < .84)] = (.3, .56, .95, 1)
        disc[(gap < .004 + .05 * deep) & (r < .82)] = (.06, .15, .45, 1)
        return halo(disc, (120, 210, 255), 5, .6)
    out = np.zeros_like(disc)
    for a, b in seeds:  # every plate drifts away from the middle
        su, sv = u - a * .3, v - b * .3
        which, gap, _ = cells(su * 1.24, sv * 1.24)
        mine = (which == seeds.index((a, b))) & (gap > .035)
        x, y = np.clip(((su * 1.24 + 1) / 2 * n).astype(int), 0, n - 1), np.clip(((sv * 1.24 + 1) / 2 * n).astype(int), 0, n - 1)
        out[mine] = disc[y[mine], x[mine]]
    return halo(out, (120, 210, 255), 3, .5)


# ---------------------------------------------------------------- 50 the lynx: nobody sees it before its claws

def zima_zadymka():
    """A whirl of snow: three arms that wind into the middle, flakes between them."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    wind = (a / TURN * 3 + 1.5 * r ** .7) % 1
    arm = np.clip(1 - np.abs(wind - .5) / (.36 - .2 * r), 0, 1)
    heat = arm * soft(1.02 - r, 0, .3) * soft(r, .02, .16)
    rng = random.Random(50)
    for _ in range(26):
        t, q = rng.uniform(0, TURN), rng.uniform(.3, .95)
        heat = np.maximum(heat, (np.hypot(u - math.cos(t) * q, v - math.sin(t) * q) < rng.uniform(.025, .05)) * .95)
    return paint(heat, ((0, 40, 84, 176, 0), (.14, 52, 104, 204, .8), (.34, 116, 176, 242, .95), (.6, 206, 230, 252, 1), (.85, 250, 253, 255, 1), (1, 255, 255, 255, 1)), 7)


CLAW = (((20, 34, 96), .16), ((46, 112, 222), .12), ((124, 218, 255), .08), ((255, 255, 255), .042))


def slash(middle, long, bow, wide, turn, tone_wide):
    """One cut of a claw as an outline: thin at both ends, thickest where it went in."""
    tone_, k = tone_wide
    c, q = math.cos(math.radians(turn)), math.sin(math.radians(turn))
    points = []
    for side in (1, -1):
        for j in range(13)[::side]:
            t = -1 + j / 6
            x, y = t * long, middle + bow * (.5 - t * t) + side * k * wide * (1 - abs(t) ** 2.2) ** .8 * (1.15 if t < 0 else .95)
            points.append((x * c - y * q, x * q + y * c))
    return tone_, points


def zima_pazury():
    """Four claws through the air: ice in the middle, the dark of the storm at the edges."""
    cuts = ((-.555, .64, .2), (-.185, .86, .24), (.185, .83, .24), (.555, .58, .2))
    return drawn(96, [slash(middle, long, bow, 1, -44, tone_) for middle, long, bow in cuts for tone_ in CLAW], light=0, line=0)


def zima_krzyz():
    """The two last cuts of the great lynx, one across the other, with the light of the ice where they meet."""
    parts = [slash(middle, long, .1, wide, turn, tone_) for turn in (-45, 225) for middle, long, wide in ((-.25, 1.02, .8), (0, 1.3, 1.05), (.25, 1.02, .8)) for tone_ in CLAW]
    points = [(math.cos(TURN * k / 16) * r, math.sin(TURN * k / 16) * r) for k in range(16) for r in ((.42 if k % 4 == 0 else .25) if k % 2 == 0 else .13,)]
    return drawn(96, parts + [((124, 218, 255), points), ((255, 255, 255), [(x * .7, y * .7) for x, y in points])], light=0, line=0)


def zima_slepia():
    """The head of the great lynx in the dark of the blizzard: ears with brushes, two burning eyes."""
    night, edge, fur, gold, bright, white = (16, 24, 66), (58, 104, 200), (34, 54, 122), (255, 186, 40), (255, 240, 150), (238, 248, 255)
    head = [(0, -.42), (.22, -.44), (.42, -.62), (.56, -.98), (.68, -.5), (.72, -.12), (.94, .16), (.78, .2), (.88, .46), (.66, .42), (.66, .7), (.42, .62), (.2, .84), (0, .88)]
    parts = [(edge, [(x * 1.06, y * 1.04 - .01) for x, y in head] + [(-x * 1.06, y * 1.04 - .01) for x, y in head[::-1]]), (night, head + [(-x, y) for x, y in head[::-1]]),
             (edge, [(.54, -.84), (.6, -1)], (.07, .03)), (fur, [(.44, -.52), (.56, -.8), (.62, -.44)]), (fur, [(.1, -.3), (.16, -.06)], (.06, .02)), (fur, [(.7, .2), (.52, .3)], (.06, .02)), (fur, [(.64, .5), (.46, .46)], (.06, .02)),
             (gold, [(.12, .04), (.3, -.18), (.56, -.26), (.6, -.12), (.46, .08), (.26, .12)], "soft"), (bright, [(.2, .02), (.32, -.12), (.5, -.19), (.5, -.1), (.4, .04), (.28, .07)], "soft"), (night, (.37, -.05, .036, .13, 14)),
             (white, (.32, -.1, .025, .025)), (edge, [(-.1, .24), (.1, .24), (0, .36)]), (edge, [(0, .36), (.0, .46), (.2, .54)], (.05, .02)), (white, [(.13, .5), (.22, .52), (.175, .68)])]
    parts += [(white, [(.2, .36), (.62, y)], (.022, .012)) for y in (.3, .4)]
    return halo(drawn(96, parts, mirror=True, line=.3, glow=(gold, bright, white)), (90, 150, 240), 4, .5)


def zima_trop():
    """One print of its broad, soft paw; it glows before it bursts."""
    hole, glow_, rim = (40, 104, 214), (126, 240, 255), (240, 248, 255)
    toes = ((-.56, -.2, .19, .23, -24), (-.21, -.56, .19, .24, -8), (.21, -.56, .19, .24, 8), (.56, -.2, .19, .23, 24))
    parts = [(rim, (.02, .36, .56, .48))] + [(rim, (x, y, rx + .08, ry + .08, a)) for x, y, rx, ry, a in toes]
    parts += [(hole, [(-.44, .4), (-.2, .02), (.2, .02), (.44, .4), (.3, .7), (0, .6), (-.3, .7)], "soft")] + [(hole, toe) for toe in toes]
    parts += [(glow_, (0, .36, .2, .17))] + [(glow_, (x, y, rx * .5, ry * .5, a)) for x, y, rx, ry, a in toes]
    return drawn(48, parts, light=-.1, glow=(glow_,))


# ---------------------------------------------------------------- 51 the walrus: a great deal of happy weight

def zima_kly():
    """A walrus head of frost, seen from the front: small merry eyes, whiskers and two tusks longer than the head."""
    w, h = 64, 96
    skin, dark, pad, dot, ivory, shade, black, white = (118, 92, 134), (84, 64, 108), (214, 196, 222), (128, 104, 146), (255, 250, 232), (224, 208, 178), (24, 22, 40), (255, 255, 255)
    parts = [(dark, [(-.86, -.5), (-.74, -1.1), (-.36, -1.42), (.36, -1.42), (.74, -1.1), (.86, -.5), (.66, -.06), (-.66, -.06)], "soft"),
             (skin, [(-.76, -.54), (-.64, -1.08), (-.3, -1.34), (.3, -1.34), (.64, -1.08), (.76, -.54), (.58, -.2), (-.58, -.2)], "soft"),
             (shade, [(.1, -.3), (.5, -.3), (.48, .4), (.36, 1.0), (.24, 1.44), (.16, .9), (.12, .3)]), (ivory, [(.13, -.3), (.42, -.3), (.4, .36), (.3, .94), (.235, 1.3), (.19, .86), (.15, .3)]),
             (dark, [(.14, .02), (.46, .02)], .04), (black, (.36, -.98, .095, .115)), (white, (.33, -1.02, .035, .04)), (dark, [(.22, -1.2), (.42, -1.24), (.54, -1.14)], .05), ((240, 130, 150), (.6, -.78, .09, .06)),
             (pad, (.29, -.46, .37, .3)), (black, [(-.16, -.82), (.16, -.82), (.1, -.68), (0, -.62), (-.1, -.68)], "soft")]
    parts += [(dot, (x, y, .03, .03)) for x, y in ((.2, -.52), (.36, -.56), (.28, -.4), (.44, -.42), (.16, -.34), (.36, -.28))]
    parts += [(white, [(.5, y), (.97, y + d)], (.035, .015)) for y, d in ((-.56, -.12), (-.45, 0), (-.34, .12))]
    return halo(drawn(w, parts, h=h, mirror=True), (120, 200, 255), 3, .4)


def zima_slizg():
    """The track of his belly: shining ice between two banks of snow. Its ends fit together."""
    n = 32
    u, v = grid(n)
    d = np.abs(u) + .03 * np.sin(v * math.pi) + .02 * np.sin(v * math.pi * 3 + 1)
    out = np.zeros((n, n, 4))
    for low, high, colour in ((.0, .5, (74, 164, 244)), (.5, .6, (34, 92, 196)), (.6, .84, (244, 250, 255)), (.84, .93, (150, 194, 240))):
        out[(d >= low) & (d < high)] = np.array((*colour, 255)) / 255
    for x, wide in ((-.3, .05), (-.08, .09), (.22, .06), (.38, .03)):
        out[(np.abs(u - x - .02 * np.sin(v * math.pi)) < wide)] = np.array((196, 236, 255, 255)) / 255
    return out


def iceberg():
    """The iceberg he pushes: slabs that lean on each other, snow on their tops, blue where they stood in the water."""
    parts = [box((-13, -16, -11), (29, -8, 27), DEEP, ("y", 6)), box((-11, -9, -8), (27, -1, 24), BLUE, ("y", -9)), box((-11.4, -1.4, -8.4), (27.4, .4, 24.4), SNOW, ("y", -9))]
    for (x, z), (half_x, half_z), top, patch, turn in (((9, 9), (8.6, 8.6), 25, ICE, ("z", 5)), ((20, 8), (7, 7.4), 14, BLUE, ("z", -15)), ((-4, 5), (6.4, 6.6), 9, ICE, ("z", 17)), ((9, -2), (6.6, 6), 6, LIGHT, ("x", 15)), ((13, 19), (6.6, 6), 5, ICE, ("x", -16))):
        at = (x, -4, z)
        parts += [box((x - half_x, -6, z - half_z), (x + half_x, top * .5, z + half_z), patch, turn, origin=at), box((x - half_x * .8, top * .5 - 1, z - half_z * .8), (x + half_x * .8, top, z + half_z * .8), LIGHT if patch == ICE else ICE, turn, origin=at),
                  box((x - half_x * .9, top - .4, z - half_z * .9), (x + half_x * .9, top + 1.4, z + half_z * .9), SNOW, turn, origin=at), box((x - half_x - .3, top * .5 - .4, z - half_z - .3), (x + half_x + .3, top * .5 + .8, z + half_z + .3), SNOW, turn, origin=at)]
    return parts + spike(-8, 17, 6, 15, ("z", 12), foot=-2, shades=(BLUE, ICE, PALE, SNOW)) + spike(25, 18, 6, 13, ("z", -12), foot=-2, shades=(BLUE, ICE, PALE, SNOW))


def penguin():
    """The penguin that lives on the iceberg. It looks back at the player."""
    parts = [box((4.4, 8.8, 5), (11.6, 16.6, 11), COAL), box((5, 8.6, 5.6), (11, 9.6, 11.2), COAL), box((5.2, 9.2, 10.4), (10.8, 15.8, 11.5), WHITE), box((4.8, 16.2, 5.2), (11.2, 21.4, 10.8), COAL), box((5.6, 21, 6), (10.4, 22, 10), COAL),
             box((5.4, 17, 10.4), (10.6, 19.4, 11.3), WHITE), box((5.8, 18.6, 10.5), (7.4, 20.4, 11.4), WHITE), box((8.6, 18.6, 10.5), (10.2, 20.4, 11.4), WHITE), box((6.4, 18.8, 11.2), (7.3, 20, 11.7), COAL), box((8.7, 18.8, 11.2), (9.6, 20, 11.7), COAL),
             box((7, 17.4, 11), (9, 18.6, 13.4), CARROT), box((4.6, 15.6, 4.8), (11.4, 17, 11.4), ROSE), box((9.4, 12, 11), (11, 16, 12), ROSE)]
    parts += [box((x, 8, 8.4), (x + 2.6, 8.9, 12.8), CARROT) for x in (4.9, 8.5)]
    return parts + [box((3, 9.8, 6), (4.6, 16, 10), COAL, ("z", -28), origin=(4.6, 16, 8)), box((11.4, 9.8, 6), (13, 16, 10), COAL, ("z", 28), origin=(11.4, 16, 8))]


# ---------------------------------------------------------------- 52 the harvestman: a patient maker of lace

def zima_nic():
    """Two threads of frost twisted into one; the pattern repeats along it."""
    n = 32
    u, v = grid(n)
    out = np.zeros((n, n, 4))
    for wide, colours in ((.34, ((36, 92, 200), (36, 92, 200))), (.2, ((255, 255, 255), (140, 214, 255)))):
        for k in (0, 1):
            wave = .34 * np.sin(v * math.pi * 2 + k * math.pi)
            front = np.cos(v * math.pi * 2 + k * math.pi) > (0 if k else -2)
            out[(np.abs(u - wave) < wide) & front] = np.array((*colours[k], 255)) / 255
    return out


def zima_zwoj():
    """A loop of the thread around whoever stands inside, with frost that has grown on it."""
    n = 64
    parts = []
    for k, colour in ((0, (120, 200, 255)), (1, (180, 226, 255)), (2, (255, 255, 255))):
        points = [(math.cos(TURN * j / 60) * (.82 + .06 * math.sin(TURN * (j / 60 * 9 + k / 3))), math.sin(TURN * j / 60) * (.82 + .06 * math.sin(TURN * (j / 60 * 9 + k / 3)))) for j in range(61)]
        parts.append((colour, points, .05))
    for k in range(11):
        a = TURN * (k + .3) / 11
        x, y, r = math.cos(a) * .84, math.sin(a) * .84, (.09, .06)[k % 2]
        parts.append(((250, 254, 255), [(x + math.cos(TURN * j / 8) * (r if j % 2 == 0 else r * .45), y + math.sin(TURN * j / 8) * (r if j % 2 == 0 else r * .45)) for j in range(8)]))
    return drawn(n, parts, light=.05, line=.5)


def zima_koronka():
    """His lace: ten sectors of arches, a net, loops at the edge, and dew that shines like gold."""
    white, light, blue, gold = (253, 254, 255), (196, 230, 255), (96, 186, 255), (255, 212, 104)
    parts, many = [], 10

    def turned(points, k):
        c, q = math.cos(TURN * k / many), math.sin(TURN * k / many)
        return [(x * c - y * q, x * q + y * c) for x, y in points]

    def around(r, wave=0.0, count=80):
        return [(math.cos(TURN * j / count) * (r + wave * math.cos(TURN * j * many / count)), math.sin(TURN * j / count) * (r + wave * math.cos(TURN * j * many / count))) for j in range(count + 1)]
    for k in range(many):
        half = math.pi / many

        def at(r, side):
            return math.cos(half * side) * r, math.sin(half * side) * r
        parts += [(blue, turned([at(.62, 0), at(.8, .42), at(.62, .84)], k), .026), (blue, turned([at(.62, 0), at(.8, -.42), at(.62, -.84)], k), .026)]
        parts += [(light, turned([at(.1, 0), at(.32, .0)], k), .03), (white, turned([at(.33, -1), at(.45, -.72), at(.56, -.36), at(.62, 0), at(.56, .36), at(.45, .72), at(.33, 1)], k), .036)]
        parts += [(light, turned([at(.34, 0), at(.44, -.36), at(.54, 0), at(.44, .36), at(.34, 0)], k), .026)]
        loop = [(.84 + math.cos(TURN * j / 12) * .1, math.sin(TURN * j / 12) * .13) for j in range(13)]
        parts += [(white, turned(loop, k), .036), (light, turned([(.8, -.26), (.9, -.29), (.8, -.32)], k), .03)]
    parts += [(white, around(.62), .034), (white, around(.33), .034), (light, around(.75, .02), .03), (white, around(.16, .035, 60), .034)]
    for k in range(many):
        parts += [(gold, (*turned([(.965, 0)], k)[0], .024, .024)), (gold, (*turned([(.44, 0)], k)[0], .03, .03))]
    parts.append((gold, (0, 0, .06, .06)))
    u, v = grid(128)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    ice = tone(r < .8 + .07 * np.abs(np.cos(a * many / 2)), (34, 92, 200), .66)
    ice[r < .62, :3] = np.array((24, 66, 164)) / 255
    return over(drawn(128, parts, light=.04, line=.34), ice)


def octagon(radius, low, high, thick, patch, x=8.0, z=8.0, glow=False):
    """A ring of eight straight pieces that lies flat."""
    half = radius * .4142 + thick * .3
    long = [box((x - half, low, z + side * radius - thick / 2), (x + half, high, z + side * radius + thick / 2), patch, turn, glow, origin=(x, low, z)) for side in (-1, 1) for turn in (("y", -45), None, ("y", 45))]
    return long + [box((x + side * radius - thick / 2, low, z - half), (x + side * radius + thick / 2, high, z + half), patch, None, glow) for side in (-1, 1)]


def chandelier():
    """The chandelier of ice he hangs above the enemies: two rings of candles, icicles below them."""
    parts = [box((7.2, y, 7.2), (8.8, y + 2.2, 8.8), GOLD, ("y", 45 * (k % 2))) for k, y in enumerate((29.6, 27.4, 25.2))]
    parts += [box((5.2, 23.4, 5.2), (10.8, 25.4, 10.8), GOLD), box((6, 14, 6), (10, 23.6, 10), ICE), box((5.4, 17.4, 5.4), (10.6, 19.4, 10.6), GOLD)]
    parts += spike(8, 8, 7, 25, foot=14, shades=(BLUE, ICE, GLOW, SNOW), down=True)
    for radius, y, tall, drop, wide in ((14.6, 8.4, 5.4, 10, 3.2), (8.2, 17.6, 4.6, 7, 2.6)):
        parts += octagon(radius, y, y + 1.8, 2, GOLD) + octagon(radius, y - .9, y + .2, 1.2, BLUE)
        parts += [box((8 - radius, y + .3, 7.3), (8 + radius, y + 1.3, 8.7), LIGHT), box((7.3, y + .3, 8 - radius), (8.7, y + 1.3, 8 + radius), LIGHT)]
        for k in range(8):
            x, z = 8 + math.cos(TURN * k / 8) * radius, 8 + math.sin(TURN * k / 8) * radius
            parts += [box((x - 1, y + 1.6, z - 1), (x + 1, y + 1.6 + tall * .55, z + 1), SNOW), box((x - .8, y + 1.4 + tall * .55, z - .8), (x + .8, y + 1.6 + tall, z + .8), GLOW, ("y", 45), glow=True, origin=(x, y, z))]
            parts += [box((x - wide * .4, y - drop * .5, z - wide * .4), (x + wide * .4, y, z + wide * .4), ICE), box((x - wide * .2, y - drop, z - wide * .2), (x + wide * .2, y - drop * .45, z + wide * .2), SNOW)]
    return parts


# ---------------------------------------------------------------- 53 the little dragon that always has a cold

def zima_babel():
    """The bubble at its nose just before it sneezes."""
    n = 32
    u, v = grid(n)
    r = np.hypot(u, v)
    out = np.zeros((n, n, 4))
    out[r < .94] = np.array((60, 140, 240, 255)) / 255
    out[r < .8] = np.array((150, 224, 255, 150)) / 255
    out[(r < .8) & (np.hypot(u + .22, v + .25) > .82)] = np.array((104, 190, 252, 190)) / 255
    out[(np.hypot(u + .34, v + .36) < .2) | (np.hypot(u - .4, v - .36) < .09)] = 1
    return out


def zima_kichniecie():
    """A sneeze of ice: a burst of mist with drops and splinters flying out of it."""
    rng = random.Random(53)
    deep, blue, light, white = (30, 96, 208), (74, 182, 248), (176, 232, 255), (253, 254, 255)
    points = [(math.cos(TURN * (k + .3 * rng.random()) / 22) * r, math.sin(TURN * (k + .3 * rng.random()) / 22) * r) for k, r in enumerate(rng.uniform(.78, .96) if k % 2 else rng.uniform(.5, .6) for k in range(22))]
    parts = [(deep, points), (blue, [(x * .86, y * .86) for x, y in points]), (light, [(x * .7, y * .7) for x, y in points], "soft")]
    for k in range(9):
        a, r = TURN * k / 9 + .2, rng.uniform(.24, .4)
        parts.append((white, (math.cos(a) * r, math.sin(a) * r, .2, .18)))
    parts.append((white, (0, 0, .34, .3)))
    for k in range(14):
        a, r, size = TURN * (k + rng.random() * .6) / 14, rng.uniform(.74, .95), rng.uniform(.035, .075)
        x, y = math.cos(a) * r, math.sin(a) * r
        parts.append((white, [(x, y - size * 1.4), (x + size, y), (x, y + size * 1.4), (x - size, y)]))
    return drawn(64, parts)


def zima_dech(t=0.0):
    """A piece of its breath of ice, streaming; the pieces fit together."""
    n = 32
    u, v = grid(n)
    flow = fbm((n, n), (4, 6), 53, t)
    d = np.abs(u) + .3 * (flow - .5)
    heat = 1.02 * soft(1 - d, 0, .85) + .28 * (noise((n, n), (6, 9), 5, t) > .66) * soft(.95 - np.abs(u), 0, .3)
    return paint(heat * soft(1 - np.abs(u), .02, .16), FROST, 7)


def teeth(x, z, tall, wide, foot, down):
    """One tooth of two boxes, its point up or down."""
    a, b, c = (foot - tall, foot - tall * .5, foot + .3) if down else (foot + tall, foot + tall * .5, foot - .3)
    return [box((x - wide / 2, min(b, c), z - wide / 2), (x + wide / 2, max(b, c), z + wide / 2), SNOW), box((x - wide * .28, min(a, b), z - wide * .28), (x + wide * .28, max(a, b), z + wide * .28), WHITE)]


def maw():
    """The frozen head of a dragon in two parts that hang on one hinge (at the back, z 21): the upper one, then the lower one."""
    upper = [box((-3, 9.4, 5), (19, 20, 27), BLUE), box((-1.6, 19, 8), (17.6, 22, 25), ICE), box((0, 8.8, -13), (16, 15.4, 6), BLUE), box((1.4, 15, -11), (14.6, 17, 7), ICE), box((-1, 8.6, -4), (17, 11, 6), DEEP),
             box((2.6, 16.6, -12), (5.6, 18.6, -8), LIGHT), box((10.4, 16.6, -12), (13.4, 18.6, -8), LIGHT), box((3.4, 15.4, -13.4), (5.2, 17, -12.6), NAVY), box((10.8, 15.4, -13.4), (12.6, 17, -12.6), NAVY)]
    for side in (-1, 1):
        x = 8 + side * 10.2
        upper += [box((x - 1.4, 13, 7.6), (x + 1.4, 17.6, 13.6), GOLD, glow=True), box((x - 1.7, 13.2, 9.8), (x + 1.7, 17.4, 11.4), NAVY), box((x - 2.2, 17, 6.4), (x + 2.2, 19.4, 15.4), DEEP, ("x", -14), origin=(x, 18, 11))]
        upper += [box((x - 2.6, 18, 18), (x + 2.6, 23, 26), GLOW, ("x", -20), origin=(x, 20, 20)), box((x - 1.9, 20.4, 23.4), (x + 1.9, 24.2, 31), GLOW, ("x", -34), origin=(x, 22, 24))]
    upper += [part for z in range(-11, 6, 4) for x in (1.2, 14.8) for part in teeth(x, z, 8.6 if z < -8 else 5.2, 3, 8.9, True)] + [part for x in (4.8, 8, 11.2) for part in teeth(x, -11.8, 4.6, 2.4, 8.9, True)]
    upper += [box((6.4, 21, z), (9.6, 21.6 + tall, z + 3.6), GLOW, ("x", -16), origin=(8, 21, z)) for z, tall in ((9, 3.4), (14.6, 4.6), (20.2, 4))]
    lower = [box((-1.4, 1.6, 4), (17.4, 7.4, 26), DEEP), box((.8, 2.6, -11.6), (15.2, 7, 6), BLUE), box((2.4, 1.2, -9.6), (13.6, 3, 10), DEEP), box((3.6, 6.6, -8.6), (12.4, 8, 16), ROSE), box((5.4, 7.6, -9.8), (10.6, 8.6, 2), ROSE)]
    lower += [part for z in range(-9, 6, 4) for x in (1.8, 14.2) for part in teeth(x, z, 7.4 if z < -6 else 4.6, 2.8, 6.8, False)] + [part for x in (5.4, 10.6) for part in teeth(x, -10.4, 4, 2.2, 6.8, False)]
    return upper, lower + spike(8, -7, 4, 6, ("x", 24), foot=2.4, shades=(DEEP, ICE, GLOW, GLOW), down=True)


# ---------------------------------------------------------------- 54 the yeti: first it hits, then it thinks

def zima_stopa():
    """The print of a foot as large as a door."""
    n = 64
    hole, deep, rim = (70, 128, 216), (38, 78, 176), (240, 248, 255)
    sole = [(-.4, .92), (-.52, .5), (-.44, .1), (-.58, -.3), (-.4, -.5), (.44, -.5), (.6, -.28), (.42, .12), (.46, .52), (.36, .92), (0, .98)]
    toes = ((-.5, -.68, .16, .17), (-.2, -.78, .14, .17), (.07, -.8, .13, .16), (.32, -.76, .12, .15), (.55, -.66, .11, .13))
    parts = [(rim, [(x * 1.18 + .02, y * 1.06 + .02) for x, y in sole], "soft")] + [(rim, (x, y, a + .07, b + .07)) for x, y, a, b in toes]
    parts += [(hole, sole, "soft"), (deep, [(x * .62, y * .74 + .04) for x, y in sole], "soft")] + [(hole, toe) for toe in toes] + [(deep, (x, y + .02, a * .55, b * .55)) for x, y, a, b in toes]
    return drawn(n, parts, light=-.16)


def zima_pekniecia():
    """Ice that gave way under his fists: dark cracks with the light of the deep in them, broken white edges."""
    n = 96
    line = cracks(n, 54, 1.7, .97, (0, 7, 10, 13))
    out = tone(blur(line, 2.2) > .1, (238, 248, 255), 1.0)
    out = over(tone(blur(line, 1.1) > .2, (92, 170, 248)), out)
    out = over(tone(line > .3, (22, 58, 150)), out)
    u, v = grid(n)
    r = np.hypot(u, v)
    heart = tone(r < .26 + .05 * np.sin(np.arctan2(v, u) * 7), (30, 74, 176))
    return over(tone(r < .13 + .03 * np.sin(np.arctan2(v, u) * 5 + 1), (110, 236, 255)), over(heart, out))


def zima_kulisko():
    """The lump of snow he rolled up in a hurry, with everything that was lying in it: a ski, a branch, stones, somebody's hat."""
    dark, mid, snow, wood, red, stone = (122, 174, 236), (200, 226, 252), (252, 254, 255), (122, 82, 54), (232, 84, 96), (108, 118, 140)
    parts = [(red, [(.34, -.5), (.86, -.98), (.98, -.9), (.5, -.36)]), ((250, 214, 110), [(.74, -.86), (.86, -.76)], .06), (wood, [(-.5, -.42), (-.8, -.76), (-.98, -.8)], (.09, .05)), (wood, [(-.72, -.68), (-.76, -.92)], (.06, .03))]
    outline = [(math.cos(TURN * k / 13) * r, math.sin(TURN * k / 13) * r + .06) for k, r in enumerate((.84, .74, .86, .78, .88, .76, .84, .8, .88, .74, .82, .86, .76))]
    parts += [(dark, outline, "soft"), (mid, [(x * .9 - .05, y * .9 - .05) for x, y in outline], "soft"), (snow, [(x * .68 - .13, y * .68 - .15) for x, y in outline], "soft")]
    parts += [(stone, (.42, .34, .13, .1, 20)), (stone, (-.5, .4, .1, .08)), (stone, (.02, .66, .11, .08)), (mid, (-.1, .1, .16, .1)), (mid, (-.42, -.22, .12, .08)), (dark, (.2, -.2, .1, .07)), (dark, (.56, -.02, .1, .08)),
              ((58, 112, 208), [(-.2, -.88), (.16, -.9), (.24, -.62), (-.26, -.6)], "soft"), ((250, 198, 70), [(-.26, -.63), (.24, -.65)], .09)]
    return drawn(64, parts)


def cluster():
    """A lump of the ceiling with the icicles that hung on it."""
    parts = [box((0, 6, 1), (16, 10.4, 15), DEEP, ("y", 12)), box((2, 9.4, 3), (14.4, 12, 13), LIGHT, ("y", -8)), box((-1.4, 5, 4), (17, 8, 12), BLUE, ("y", -14))]
    for x, z, wide, tall in ((8, 8, 7, 23), (2, 5, 4.6, 15), (14, 6, 5, 17), (4.6, 12.6, 4.4, 12), (12.4, 12.8, 4.2, 14)):
        parts += spike(x, z, wide, tall, foot=7, shades=(BLUE, ICE, LIGHT, SNOW), down=True)
    return parts


def club():
    """A piece of the glacier torn out of the ground: thick and full of spikes at the top, narrow where he holds it."""
    parts = [box((5, -16, 5), (11, -4, 11), DEEP, ("y", 20)), box((4.2, -6, 4.2), (11.8, 6, 11.8), BLUE, ("y", -14)), box((2.6, 4, 2.6), (13.4, 16, 13.4), ICE, ("y", 16)), box((.6, 14, .6), (15.4, 29, 15.4), BLUE, ("y", -10)),
             box((2, 24, 2), (14, 31, 14), ICE, ("y", 30)), box((1.6, 28.4, 1.6), (14.4, 30, 14.4), SNOW, ("y", -10)), box((2, 15.4, 2), (14, 17, 14), SNOW, ("y", 16))]
    for y, low in ((25, 7), (18.4, 6)):  # spikes to four sides
        parts += [box((14, y - 2, 6), (14 + low, y + 2, 10), ICE), box((14, y - 1, 7), (17.6 + low, y + 1, 9), SNOW), box((2 - low, y - 2, 6), (2, y + 2, 10), ICE), box((-1.6 - low, y - 1, 7), (2, y + 1, 9), SNOW),
                  box((6, y - 2, 14), (10, y + 2, 14 + low), ICE), box((7, y - 1, 14), (9, y + 1, 17.6 + low), SNOW), box((6, y - 2, 2 - low), (10, y + 2, 2), ICE), box((7, y - 1, -1.6 - low), (9, y + 1, 2), SNOW)]
    return parts + [box((3, 7, 11.4), (7, 10, 14), COAL, ("y", 16)), box((9.6, 20, 14.4), (12.4, 22.6, 16.4), COAL, ("y", -10))]


# ---------------------------------------------------------------- 55 the ronin: he moves once

def zima_ciecie():
    """One cut, long and thin."""
    return drawn(128, [slash(.02, .98, .1, 1.25, 0, tone_) for tone_ in CLAW], h=32, light=0, line=0)


def zima_obrot():
    """The turn with a drawn sword: one stroke of a wide brush that thins out, snow thrown from its edge."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN + 1) % 1
    wide = .3 * (1 - a) ** .8 + .015
    d = np.abs(r - .86 + wide / 2) / (wide / 2)
    bristle = noise((n, n), (24, 24), 55)
    heat = np.where(d < 1, (1.04 - .62 * d) * (1 - .35 * (bristle > .62) * a), 0) * soft(a, 0, .015)
    rng = random.Random(55)
    for k in range(30):
        t = rng.uniform(.02, .8)
        q, size = rng.uniform(.88, .98), rng.uniform(.012, .034)
        heat = np.maximum(heat, .9 * (np.hypot(u - math.cos(t * TURN) * q, v - math.sin(t * TURN) * q) < size))
    return paint(heat, FROST, 8)


def zima_szczelina():
    """A piece of the crack that runs through the ice, its broken edges and the light far below; the pieces fit together."""
    n = 32
    u, v = grid(n)
    middle = .16 * np.sin(v * math.pi) + .1 * (np.abs(((v + 1) * 2) % 1 - .5) * 4 - 1)
    d = np.abs(u - middle)
    out = np.zeros((n, n, 4))
    for reach, colour in ((.66, (232, 245, 255)), (.5, (120, 188, 250)), (.38, (24, 62, 156)), (.17, (64, 190, 255)), (.07, (214, 250, 255))):
        out[d < reach + .05 * np.sin(v * math.pi * 3 + reach * 9)] = np.array((*colour, 255)) / 255
    return out


def ice_blade():
    """A blade of ice that shoots out of the crack, curved like his sword."""
    parts = []
    for k in range(6):
        y, x, half = 6 + k * 4.2, 8 + 3.2 * (k / 5) ** 2, 3.1 * (1 - (k / 6) ** 2.2)
        parts += [box((x - half, y, 6.9), (x + half, y + 4.6, 9.1), (BLUE, BLUE, ICE, ICE, LIGHT, SNOW)[k]), box((x - half - .7, y, 7.5), (x - half + 1, y + 4.6, 8.5), GLOW, glow=True)]
    return parts + [box((3, 5, 5.4), (12.6, 8, 10.6), DEEP, ("y", 12))]


def whiteness(upper):
    """Half of the great whiteness: above the horizon mountains, a pale sun and him, below it the snow with his prints."""
    snow, mist, far, sun, ink = (252, 254, 255), (226, 239, 252), (206, 226, 248), (255, 236, 196), (26, 40, 96)
    rng = random.Random(56 + upper)
    parts = []
    if upper:
        edge = [(-1, .375)] + [(x, y) for x, y in ((-.99, .1), (-.93, -.06), (-.84, -.2), (-.66, -.27), (-.5, -.33), (-.24, -.335), (0, -.36), (.26, -.34), (.5, -.35), (.7, -.27), (.86, -.2), (.95, -.02), (.99, .14))] + [(1, .375)]
        parts += [(snow, edge), (sun, (.5, -.08, .12, .12)), (far, [(-.5, .375), (-.2, .04), (-.08, .12), (.12, -.1), (.34, .14), (.46, .08), (.8, .375)]), (mist, [(-.86, .375), (-.66, .16), (-.5, .26), (-.3, .14), (0, .3), (.3, .2), (.6, .34), (.9, .25), (.96, .375)])]
        # the ronin: a coat, a head with horns, the sword held low along the horizon
        parts += [(ink, [(-.62, .38), (-.6, .16), (-.565, .05), (-.49, .05), (-.45, .16), (-.4, .38)]), (ink, (-.53, .0, .036, .04)), (ink, [(-.555, -.02), (-.59, -.085)], (.022, .01)), (ink, [(-.505, -.02), (-.47, -.085)], (.022, .01)), (ink, [(-.48, .12), (-.37, .23)], .04), (ink, [(-.39, .22), (.02, .345)], (.016, .008))]
    else:
        edge = [(-1, -.375), (1, -.375)] + [(.98, -.1), (.92, .04), (.8, .2), (.62, .25), (.4, .33), (.14, .32), (-.12, .36), (-.4, .33), (-.6, .28), (-.8, .19), (-.93, .05), (-.99, -.12)]
        parts += [(snow, edge), (mist, [(-.9, -.1), (-.5, -.18), (-.1, -.08), (.3, -.2), (.86, -.1), (.8, .06), (.3, -.02), (-.1, .08), (-.5, -.02), (-.84, .06)], "soft"), (mist, [(-.5, .22), (0, .16), (.5, .2), (.3, .28), (-.3, .3)], "soft")]
        parts += [(far, (-.53 - k * .022 - .012 * k * k, -.31 + k * .1, .018 + .003 * k, .014 + .003 * k)) for k in range(6)] + [(far, (-.5 - k * .022 - .012 * k * k, -.265 + k * .1, .018 + .003 * k, .014 + .003 * k)) for k in range(6)]
    for _ in range(22):
        x, y = rng.uniform(-.86, .86), rng.uniform(-.24, .24)
        parts.append((far, (x, y, .011, .011)))
    return drawn(128, parts, h=48, light=.03, line=.3)


# ---------------------------------------------------------------- 56 the sorceress: a queen of snow

def zima_sniezynka():
    """Her snowflake with eight arms, sharp as a throwing star."""
    dark, blue, ice, white, gold = (28, 74, 186), (74, 160, 244), (166, 224, 255), (253, 254, 255), (255, 214, 106)
    parts = []
    for k in range(8):
        a, long = TURN * k / 8, (.97, .74)[k % 2]
        c, q = math.cos(a), math.sin(a)

        def at(r, side):
            return c * r - q * side, q * r + c * side
        parts += [(blue, [at(.1, .1), at(long * .62, .125), at(long, 0), at(long * .62, -.125), at(.1, -.1)]), (white, [at(.1, .045), at(long * .6, .055), at(long * .92, 0), at(long * .6, -.055), at(.1, -.045)])]
        for r, out in ((.36, .17), (.55, .14))[:2 if k % 2 == 0 else 1]:
            parts += [(ice, [at(r, .05), at(r + out * .7, out + .06)], (.07, .02)), (ice, [at(r, -.05), at(r + out * .7, -out - .06)], (.07, .02))]
    star_ = [(math.cos(TURN * k / 16) * (.34 if k % 2 == 0 else .22), math.sin(TURN * k / 16) * (.34 if k % 2 == 0 else .22)) for k in range(16)]
    parts += [(dark, star_), (ice, [(x * .74, y * .74) for x, y in star_]), (white, (0, 0, .13, .13)), (gold, (0, 0, .07, .07))]
    return halo(drawn(96, parts, light=.1), (120, 210, 255), 3, .45)


def tower(x, z, half, foot, top, walls=(PALE, LIGHT), roof=BLUE, turn=None):
    """A round tower of ice: blue foot, light walls, glowing windows, a balcony and a pointed roof with a golden tip."""
    tall = top - foot
    body, eaves = foot + tall * .56, foot + tall * .62
    parts = [box((x - half * 1.16, foot, z - half * 1.16), (x + half * 1.16, foot + tall * .1, z + half * 1.16), DEEP, turn, origin=(x, foot, z)), box((x - half, foot, z - half), (x + half, body, z + half), walls[0], turn, origin=(x, foot, z)),
             box((x - half * .74, foot, z - half * 1.1), (x + half * .74, body, z + half * 1.1), walls[1], turn, origin=(x, foot, z)), box((x - half * 1.1, foot, z - half * .74), (x + half * 1.1, body, z + half * .74), walls[1], turn, origin=(x, foot, z)),
             box((x - half * 1.3, body - tall * .03, z - half * 1.3), (x + half * 1.3, body + tall * .035, z + half * 1.3), GOLD, turn, origin=(x, foot, z))]
    for low, high, k in ((0, .13, 1.18), (.1, .22, .84), (.19, .3, .5)):
        parts.append(box((x - half * k, eaves + tall * (low - .03), z - half * k), (x + half * k, eaves + tall * high, z + half * k), roof, turn, origin=(x, foot, z)))
    wide = max(half * .13, .35)
    parts.append(box((x - wide, eaves + tall * .29, z - wide), (x + wide, top, z + wide), GOLD, glow=True))
    for low in (.2, .38):
        parts += [box((x - half * .24, foot + tall * low, z - half * 1.16), (x + half * .24, foot + tall * (low + .1), z + half * 1.16), GLOW, turn, glow=True, origin=(x, foot, z)),
                  box((x - half * 1.16, foot + tall * low, z - half * .24), (x + half * 1.16, foot + tall * (low + .1), z + half * .24), GLOW, turn, glow=True, origin=(x, foot, z))]
    return parts


def palace():
    """Her palace of snow: a keep, four towers at the corners, walls with battlements and a gate on every side."""
    parts = tower(8, 8, 6.4, -16, 32) + [part for x in (-7.6, 23.6) for z in (-7.6, 23.6) for part in tower(x, z, 4.4, -16, 16, (LIGHT, PALE))]
    for side in (-7.6, 23.6):
        parts += [box((-6, -16, side - 1.6), (22, -5, side + 1.6), PALE), box((side - 1.6, -16, -6), (side + 1.6, -5, 22), PALE), box((-6, -16, side - 2.2), (22, -13.4, side + 2.2), DEEP), box((side - 2.2, -16, -6), (side + 2.2, -13.4, 22), DEEP)]
        parts += [box((x, -5.2, side - 1.8), (x + 2.4, -3, side + 1.8), LIGHT) for x in (-2.4, 2, 11.6, 16)] + [box((side - 1.8, -5.2, z), (side + 1.8, -3, z + 2.4), LIGHT) for z in (-2.4, 2, 11.6, 16)]
        parts += [box((5, -15.8, side - 2.4), (11, -7.6, side + 2.4), NAVY), box((side - 2.4, -15.8, 5), (side + 2.4, -7.6, 11), NAVY), box((4.2, -8, side - 2.6), (11.8, -6.4, side + 2.6), GOLD), box((side - 2.6, -8, 4.2), (side + 2.6, -6.4, 11.8), GOLD)]
    return parts


# ---------------------------------------------------------------- 57 the ascetic: one slow fist, and the cold goes ahead of it

def zima_chlod():
    """The cold itself: ferns of frost that grow from one point, like the ones on a window."""
    blue, ice, white = (52, 132, 240), (160, 222, 255), (252, 254, 255)
    under, over_ = [], []
    for k in range(10):
        a, long = TURN * k / 10, (.97, .68)[k % 2]
        way = [(math.cos(a + .75 * (j / 8) ** 2) * long * j / 8, math.sin(a + .75 * (j / 8) ** 2) * long * j / 8) for j in range(9)]
        under.append((blue, way, (.15, .05)))
        for j in range(2 if k % 2 else 3, 9):
            (x0, y0), (x, y) = way[j - 1], way[j]
            size = math.hypot(x - x0, y - y0)
            c, q, reach = (x - x0) / size, (y - y0) / size, .27 * (1 - j / 13) * long
            for side in (-1, 1):
                under.append((ice, [(x0, y0), (x0 + (c * .75 - q * side) * reach, y0 + (q * .75 + c * side) * reach)], (.06, .025)))
        over_.append((white, way, (.06, .02)))
    return halo(drawn(96, under + over_ + [(blue, (0, 0, .17, .17)), (white, (0, 0, .11, .11))], light=.06), (70, 160, 255), 3, .5)


def zima_krag():
    """The circle of ice that opens when he joins his hands: eight broad petals, eight narrow ones over them, points of gold."""
    navy, blue, ice, pale, white, gold = (20, 46, 140), (50, 124, 232), (112, 200, 255), (204, 236, 255), (253, 254, 255), (255, 210, 100)

    def petal(a, r0, r1, wide):
        c, q = math.cos(a), math.sin(a)
        side = [(r0 + (r1 - r0) * t, wide * w) for t, w in ((0, .3), (.22, .78), (.46, 1), (.72, .72), (.9, .28), (1, 0))]
        return [(c * r - q * w, q * r + c * w) for r, w in side + [(r, -w) for r, w in reversed(side)]]
    parts = []
    for k in range(8):
        a = TURN * (k + .5) / 8
        parts += [(navy, petal(a, .28, .98, .27)), (blue, petal(a, .33, .91, .21)), (ice, petal(a, .4, .8, .125)), (pale, petal(a, .5, .72, .05))]
    for k in range(8):
        a = TURN * k / 8
        parts += [(navy, petal(a, .14, .8, .185)), (ice, petal(a, .18, .73, .135)), (white, petal(a, .24, .63, .075)), (gold, (math.cos(a) * .9, math.sin(a) * .9, .036, .036))]
    parts += [(navy, (0, 0, .29, .29)), (blue, (0, 0, .24, .24))] + [(white, petal(TURN * k / 8 + .39, .03, .22, .05)) for k in range(8)]
    return drawn(128, parts + [(gold, (0, 0, .075, .075))], light=.06)


def pane(broken):
    """The air in front of him, frozen to a pane: clear in the middle, white frost at the edges; then with the star of his blow in it."""
    n = 96
    u, v = grid(n)
    r = (np.abs(u / .93) ** 5 + np.abs(v / .95) ** 5) ** .2 + (noise((n, n), (9, 9), 58) - .5) * .12
    frost = r + (fbm((n, n), (7, 7), 59) - .5) * .7
    out = np.zeros((n, n, 4))
    out[r < 1] = np.array((92, 178, 250, 150)) / 255
    slope = (u * .8 + v + 3) % 1.1
    out[(r < 1) & (((slope > .2) & (slope < .36)) | ((slope > .42) & (slope < .47)))] = np.array((214, 242, 255, 205)) / 255
    out[(r < 1) & (frost > .86)] = np.array((168, 220, 255, 235)) / 255
    out[(r < 1) & (frost > .98)] = np.array((250, 253, 255, 255)) / 255
    out[(r < 1) & (r > .93)] = np.array((30, 82, 190, 255)) / 255
    if broken:
        rng = random.Random(5)
        rays, ends = [], []
        for k in range(11):
            a, x, y = TURN * k / 11 + rng.uniform(-.14, .14), 0, 0
            way = [(x, y)]
            for j in range(5):
                a += rng.uniform(-.34, .34)
                x, y = x + math.cos(a) * .23, y + math.sin(a) * .23
                way.append((max(-.9, min(.9, x)), max(-.92, min(.92, y))))
            rays.append(((252, 254, 255), way, (.07, .025)))
            ends.append(way)
        for j in (1, 3):
            rays += [((226, 244, 255), [ends[k][j], ends[(k + 1) % 11][j]], .03) for k in range(11) if j == 1 or k % 3]
        out = over(drawn(n, rays, light=0, line=.22), out)
        hole = [(math.cos(TURN * k / 11) * q, math.sin(TURN * k / 11) * q) for k, q in enumerate((.17, .1, .19, .12, .16, .09, .18, .12, .2, .1, .15))]
        out = over(drawn(n, [((24, 60, 156), hole)], light=0), out)
    return out


def ice_fist():
    """A fist of ice, larger than his own, that grows over his hand; ahead of it are the knuckles."""
    parts = [box((3.8, 3.8, -8), (12.2, 12.2, 1), DEEP), box((2.8, 2.8, -4.4), (13.2, 13.2, -2), GOLD), box((2.4, 3, -.6), (13.6, 13.4, 9), ICE), box((3.2, 12.8, .4), (12.8, 14.6, 8.6), SNOW), box((2.8, 3.8, 8), (13.2, 12.4, 13), NAVY)]
    for k in range(4):
        x = 2 + k * 3.05
        parts += [box((x, 7.8, 8), (x + 2.75, 13, 14.8), (LIGHT, ICE)[k % 2]), box((x + .1, 3.4, 8.2), (x + 2.65, 7.4, 13.8), (ICE, BLUE)[k % 2]), box((x + .3, 12.2, 11.6), (x + 2.45, 13.8, 15.2), SNOW)]
    parts += [box((.6, 4.4, 2), (3.6, 8.6, 12), ICE), box((1.2, 3.2, 10.8), (9.4, 6.4, 15.2), LIGHT)]
    for x, z, tall, lean in ((5, 0, 8, -34), (11, 1, 7, -28), (8, -4, 10, -44)):  # crystals that grow back over the wrist
        parts += spike(x, z, 3.2, tall, ("x", lean), foot=12, shades=(BLUE, ICE, GLOW, SNOW))
    return parts


def ice_finger():
    """One finger of the hand of the glacier, bent inwards: three joints, snow on the knuckles, a shining nail outside."""
    y, z = 2 + 14 * math.cos(math.radians(22)), 8 - 14 * math.sin(math.radians(22))
    first, second = dict(turn=("x", -22), origin=(8, 2, 8)), dict(turn=("x", -52), origin=(8, y, z))
    parts = [box((.8, -16, .8), (15.2, -11.4, 15.2), DEEP, ("y", 16)), box((2.4, -14, 2.4), (13.6, 3.6, 13.6), BLUE), box((1.8, -1.2, 9), (14.2, 4.4, 15), LIGHT), box((3.2, 3.2, 12), (12.8, 5.4, 15.4), SNOW),
             box((2.9, 1, 2.9), (13.1, 16.6, 13.1), ICE, **first), box((2.4, 12.8, 8.6), (13.6, 17.4, 14.2), LIGHT, **first), box((3.6, 16.4, 9.4), (12.4, 18.4, 14.4), SNOW, **first),
             box((3.5, y - 1, z - 4.4), (12.5, y + 10.4, z + 4.4), ICE, **second), box((4.2, y + 9.6, z - 3.6), (11.8, y + 13, z + 3.6), LIGHT, **second), box((5, y + 4.6, z + 3.4), (11, y + 12.4, z + 5.4), GLOW, glow=True, **second)]
    return parts + spike(2.6, 12.6, 3.6, 11, ("x", 22), foot=-14, shades=(DEEP, BLUE, ICE, SNOW)) + spike(13, 11, 3, 8, ("z", -24), foot=-14, shades=(DEEP, BLUE, ICE, SNOW))


# ---------------------------------------------------------------- 58 the huntress: every arrow has its own colour of the northern lights

LIGHTS = {
    "z": ((0, 6, 96, 104, 0), (.14, 10, 128, 122, .5), (.36, 30, 206, 146, .88), (.66, 124, 252, 184, 1), (.88, 220, 255, 226, 1), (1, 255, 255, 255, 1)),
    "r": ((0, 96, 20, 128, 0), (.14, 146, 30, 160, .5), (.36, 236, 66, 172, .88), (.66, 255, 142, 208, 1), (.88, 255, 224, 242, 1), (1, 255, 255, 255, 1)),
    "b": ((0, 20, 40, 150, 0), (.14, 28, 66, 190, .5), (.36, 44, 134, 255, .88), (.66, 130, 214, 255, 1), (.88, 226, 246, 255, 1), (1, 255, 255, 255, 1)),
}


def northern(hue):
    """A piece of the ribbon behind an arrow; the pieces fit together. The bright hem is on the left, the rays reach to the right."""
    n = 32
    across, reach = (np.arange(n) + .5) / n, .3 + .5 * noise((n, 1), (8, 1), 58 + ord(hue))[:, 0]
    d = across[None, :] - .2
    rays = np.where(d > 0, np.clip(1 - d / reach[:, None], 0, 1) ** .8 * .74, np.clip(1 + d / .12, 0, 1) * .7)
    return paint(np.maximum(rays, np.exp(-(d / .055) ** 2)), LIGHTS[hue], 8)


def zima_kurtyna(t=0.0):
    """The northern lights let down like a curtain: a bright green hem in folds, rays that turn blue and pink on their way up."""
    h, w = 96, 64
    x, y = (np.arange(w) + .5) / w, (np.arange(h) + .5) / h
    hem = .84 + .07 * np.sin(TURN * (x * 1.5 + t)) + .035 * np.sin(TURN * (x * 4 - t))
    ray = .55 + .45 * noise((1, w), (1, 16), 61 + int(t * 3))[0]
    up = (hem[None, :] - y[:, None]) / .82
    side = soft(np.minimum(x, 1 - x), 0, .12)[None, :]
    light = np.where(up > 0, np.clip(1 - up, 0, 1) ** .7 * ray[None, :], np.clip(1 + up / .05, 0, 1) * .9) * side
    light = np.where((up > -.02) & (up < .05), 1, light) * (side > .15)
    steps = np.round(np.clip(light, 0, 1) * 7) / 7
    colours = np.array(((236, 255, 236), (88, 246, 164), (34, 206, 178), (62, 140, 250), (176, 86, 240), (250, 92, 190))) / 255
    place = np.clip(up * 5.4, 0, 4.999)
    low, part = place.astype(int), (np.round((place % 1) * 3) / 3)[..., None]
    out = np.zeros((h, w, 4))
    out[..., :3] = colours[low] * (1 - part) + colours[np.minimum(low + 1, 5)] * part
    out[..., 3] = np.clip(steps * 1.7, 0, 1) * (steps > .1)
    return out


def zima_renifer():
    """A reindeer made of the northern lights in the middle of its leap, to the right."""
    teal, light, belly, mane, leg, far, horn_, tip = (38, 196, 170), (120, 246, 200), (196, 255, 226), (244, 255, 250), (34, 146, 196), (32, 104, 176), (255, 104, 190), (255, 206, 238)
    parts = [(far, [(.2, .1), (.46, .27), (.72, .24)], (.1, .045)), (far, [(-.36, .1), (-.56, .33), (-.84, .47)], (.12, .045)), (horn_, [(.4, -.36), (.24, -.5), (.2, -.68)], (.05, .025)), (horn_, [(.25, -.5), (.1, -.55)], (.035, .02))]
    parts += [(mane, [(-.5, -.03), (-.68, -.16), (-.6, .04)], "soft"), (teal, [(-.56, .04), (-.42, -.12), (-.1, -.14), (.18, -.16), (.36, -.1), (.36, .1), (.12, .17), (-.14, .12), (-.36, .2), (-.52, .16)], "soft"), (light, [(-.46, -.02), (-.2, -.09), (.12, -.1), (.2, -.03), (-.1, -.01), (-.4, .06)], "soft"),
              (belly, [(-.24, .1), (0, .06), (.22, .08), (.1, .15), (-.1, .13)], "soft"), (teal, [(.14, -.1), (.3, -.32), (.46, -.42), (.52, -.3), (.42, -.08), (.34, .08)], "soft"), (mane, [(.3, -.04), (.42, -.26), (.5, -.28), (.47, -.06), (.38, .14), (.32, .16)], "soft")]
    parts += [(leg, [(.28, .08), (.56, .13), (.86, .02)], (.12, .05)), (mane, (.87, .01, .05, .04)), (leg, [(-.44, .1), (-.7, .2), (-.95, .2)], (.15, .05)), (mane, (-.94, .2, .045, .045)), (mane, (.73, .24, .045, .04)), (mane, (-.83, .47, .045, .045))]
    parts += [(teal, [(.36, -.42), (.5, -.5), (.66, -.44), (.84, -.32), (.83, -.23), (.64, -.24), (.46, -.28)], "soft"), (belly, [(.68, -.34), (.84, -.31), (.83, -.23), (.68, -.25)], "soft"), ((24, 40, 90), (.83, -.29, .032, .03)), ((24, 40, 90), (.6, -.385, .03, .036)), (mane, (.61, -.395, .012, .012)), (light, [(.4, -.42), (.24, -.4), (.38, -.32)], "soft")]
    # the near antler: a beam swept back, tines forward and up
    parts += [(horn_, [(.46, -.46), (.36, -.6), (.16, -.66), (.02, -.72)], (.065, .03)), (horn_, [(.44, -.5), (.54, -.62), (.52, -.71)], (.045, .02)), (horn_, [(.34, -.6), (.36, -.72)], (.04, .02)), (horn_, [(.18, -.65), (.17, -.735)], (.035, .02)), (tip, [(.42, -.54), (.35, -.61), (.17, -.665)], .02)]
    parts += [((255, 255, 255), (x, y, .02, .02)) for x, y in ((-.36, .0), (-.16, -.06), (.02, .02), (.2, -.06), (-.5, .06), (.34, -.2))]
    down = [(colour, (shape[0], shape[1] + .11, *shape[2:]) if isinstance(shape, tuple) else [(x, y + .11) for x, y in shape], *how) for colour, shape, *how in parts]
    return halo(drawn(128, down, h=96, light=.1), (70, 255, 190), 4, .5)


def bright_arrow():
    """Her arrow: a wooden shaft, a shining point, three coloured feathers."""
    parts = [box((7.4, 7.4, -6), (8.6, 8.6, 18), WOOD), box((6.4, 6.4, 17), (9.6, 9.6, 20), GOLD), box((5.6, 7, 19), (10.4, 9, 22), GLOW, glow=True), box((6.8, 7.2, 21.6), (9.2, 8.8, 25), WHITE, glow=True)]
    return parts + [box((8 - .4, 8, -8), (8 + .4, 11.4, 0), patch, ("z", a)) for patch, a in ((ROSE, 0), (GLOW, 120), (GOLD, -120))]


# ---------------------------------------------------------------- 59 the chief: his hammer is the drum of the whole tribe

def zima_beben():
    """The skin of the war drum: hide with the marks of the tribe, a mammoth in the middle."""
    hide, worn, navy, blue, red = (240, 230, 208), (222, 206, 176), (26, 48, 118), (52, 112, 214), (214, 74, 78)
    parts = [(navy, (0, 0, .98, .98)), (hide, (0, 0, .9, .9)), (worn, (-.3, .34, .3, .2)), (worn, (.42, -.36, .24, .16))]
    for k in range(18):
        a, w = TURN * k / 18, TURN / 40
        parts.append(((blue, red)[k % 3 == 0], [(math.cos(a - w) * .87, math.sin(a - w) * .87), (math.cos(a + w) * .87, math.sin(a + w) * .87), (math.cos(a) * .66, math.sin(a) * .66)]))
    parts += [(navy, [(math.cos(TURN * k / 40) * .6, math.sin(TURN * k / 40) * .6) for k in range(41)], .035)]
    parts += [(navy, [(-.44, .3), (-.44, -.06), (-.3, -.24), (-.06, -.22), (.06, -.34), (.26, -.34), (.38, -.16), (.42, .1), (.5, .24), (.4, .26), (.3, .08), (.2, .04), (.16, .3), (.02, .3), (0, .1), (-.2, .1), (-.24, .3)]), (hide, [(.3, .06), (.4, .16), (.54, .1)], (.05, .02)), (hide, (.24, -.16, .026, .026))]
    return drawn(96, parts, light=.05)


def zima_rytm():
    """One beat running over the snow: a ring of teeth, like the pattern on a drum."""
    navy, blue, ice = (22, 48, 136), (56, 132, 236), (176, 226, 255)
    parts = []
    for k in range(20):
        a, w = TURN * k / 20, TURN / 42
        parts += [(navy, [(math.cos(a - w * 1.1) * .74, math.sin(a - w * 1.1) * .74), (math.cos(a) * .98, math.sin(a) * .98), (math.cos(a + w * 1.1) * .74, math.sin(a + w * 1.1) * .74)]),
                  (ice, [(math.cos(a - w * .55) * .77, math.sin(a - w * .55) * .77), (math.cos(a) * .91, math.sin(a) * .91), (math.cos(a + w * .55) * .77, math.sin(a + w * .55) * .77)])]
    circle_ = [(math.cos(TURN * k / 48), math.sin(TURN * k / 48)) for k in range(49)]
    return drawn(96, parts + [(navy, [(x * .7, y * .7) for x, y in circle_], .1), (blue, [(x * .7, y * .7) for x, y in circle_], .05), (ice, [(x * .57, y * .57) for x, y in circle_], .025)], light=0, line=None)


def drum():
    """The drum under the snow, eight sided, its skin a little above the rim: ropes, golden rims. The ground is at y 8."""
    parts = []
    for a in (-45, 0, 45, 90):
        turn = ("y", a) if a else None
        parts += [box((-6, 7, 2.2), (22, 15, 13.8), DEEP, turn), box((-7, 12.6, 1.8), (23, 14.6, 14.2), GOLD, turn), box((-7, 7, 1.8), (23, 8.8, 14.2), GOLD, turn)]
    for k in range(8):  # the ropes between the rims
        a = math.radians(45 * k + 22.5)
        x, z = 8 + math.cos(a) * 15.4, 8 + math.sin(a) * 15.4
        parts.append(box((x - .6, 8, z - .6), (x + .6, 13, z + .6), SNOW, ("y", 45)))
    return parts


def mammoth(step):
    """The mammoth of the tribe, of ice and long blue hair, with a golden cloth on its back. It looks ahead; `step` 1 or -1 is which legs are in front."""
    parts = []
    for x, z, way in ((3.4, -7, step), (12.6, -7, -step), (3.6, 10, -step), (12.4, 10, step)):
        turn = dict(turn=("x", 24 * way), origin=(x, -2, z))
        parts += [box((x - 2.6, -15, z - 2.8), (x + 2.6, -1, z + 2.8), BLUE, **turn), box((x - 3, -8.4, z - 3.2), (x + 3, -3, z + 3.2), DEEP, **turn), box((x - 2.2, -15.2, z + 2.4), (x + 2.2, -13, z + 3.6), SNOW, **turn)]
    parts += [box((.4, -6, -12), (15.6, 9, 15), ICE), box((1.4, 8, 1), (14.6, 14, 15), LIGHT), box((1.6, 8, -11), (14.4, 11, 2), ICE), box((-.6, -9, -11), (1.6, 2, 14), BLUE), box((14.4, -9, -11), (16.6, 2, 14), BLUE), box((3, 13.6, 4), (13, 16, 13), SNOW),
              box((-.3, 1, -5), (16.3, 11.6, 3), DEEP), box((-.6, 1, -5.6), (16.6, 11.9, -4.2), GOLD, glow=True), box((-.6, 1, 2.2), (16.6, 11.9, 3.6), GOLD, glow=True), box((-.7, 4, -2.4), (16.7, 7, .4), GLOW, glow=True), box((6.8, 2, -14), (9.2, 8, -11.6), BLUE, ("x", 16))]
    parts += [box((2, 1, 14), (14, 17, 24.6), LIGHT), box((3.4, 16, 14.6), (12.6, 21.4, 22.6), SNOW), box((2.8, 13, 23.8), (13.2, 17.4, 25.6), BLUE)]
    for side in (-1, 1):
        x = 8 + side * 6.2
        parts += [box((x - .4, 9.4, 20), (x + .4, 12.6, 23.4), NAVY), box((x - .6, 10.2, 21.6), (x + .6, 12, 23), GLOW, glow=True), box((x - 1 + side, 3, 14.4), (x + 1 + side, 14, 19), BLUE, ("y", -18 * side)),
                  box((8 + side * 4.4 - 1.5, -4.6, 22), (8 + side * 4.4 + 1.5, 2.4, 25.4), WHITE, ("x", -18)), box((8 + side * 4.8 - 1.3, -7.4, 23.4), (8 + side * 4.8 + 1.3, -4.6, 30.4), WHITE), box((8 + side * 4.6 - 1.1, -6.6, 28.6), (8 + side * 4.6 + 1.1, .4, 31), SNOW, ("x", 14))]
    return parts + [box((5.4, -4, 23.4), (10.6, 10, 28), ICE), box((5.9, -10.6, 24.4), (10.1, -3.4, 28.4), BLUE), box((6.3, -13.4, 25.6), (9.7, -9.8, 31.4), ICE)] + spike(8, 9, 4, 7, foot=15, shades=(BLUE, ICE, GLOW, SNOW))


def war_hammer():
    """The hammer of the tribe, three blocks tall: it stands on its head, the handle up."""
    parts = [box((-5, -15, -1), (21, 1, 17), BLUE), box((-7.4, -16, -2), (-2.4, 2, 18), GOLD), box((18.4, -16, -2), (23.4, 2, 18), GOLD), box((-8.4, -13.4, .6), (24.4, -.6, 15.4), DEEP), box((1.4, -13, -2.2), (14.6, -1, 18.2), DEEP), box((4.4, -10.4, -3), (11.6, -3.6, 19), GLOW, glow=True),
             box((-3, .4, .4), (19, 2.6, 15.6), SNOW), box((3.8, 1, 3.8), (12.2, 6, 12.2), GOLD), box((5.6, 4, 5.6), (10.4, 32, 10.4), WOOD), box((5, 14, 5), (11, 16.4, 11), GOLD), box((4.6, 29, 4.6), (11.4, 32, 11.4), GOLD)]
    parts += [box((5, y, 5), (11, y + 1.4, 11), SCARF, ("y", 45)) for y in (18.4, 21, 23.6)]
    return parts + [part for x, z, tall in ((-1, 3, 7), (17, 13, 8), (2, 14, 5), (14.4, 2, 6)) for part in spike(x, z, 3.4, tall, ("z", 14 if x < 8 else -14), foot=1.6, shades=(BLUE, ICE, LIGHT, SNOW))]


def ice_columns():
    """A wall of the glacier that is pushed up: columns side by side like the pipes of an organ, the highest in the middle."""
    parts = []
    for x, z, half, top, turn, patch in ((8, 9, 4.6, 31, 20, ICE), (1, 8, 4, 20, -14, BLUE), (15, 8.6, 4, 23, 32, BLUE), (4.4, 3, 3.6, 12, 8, ICE), (12, 2.6, 3.6, 8, 40, LIGHT), (-4.6, 7, 3.4, 8, 24, ICE), (20.4, 7.4, 3.4, 11, -20, ICE), (-8.4, 9, 2.8, -3, 10, BLUE), (24.4, 8.6, 2.8, -1, 36, BLUE), (8, 15, 4, 17, -8, BLUE)):
        parts += [box((x - half, -16, z - half), (x + half, top - 1.2, z + half), patch, ("y", turn)), box((x - half - .3, top - 1.6, z - half - .3), (x + half + .3, top, z + half + .3), SNOW, ("y", turn)), box((x - half - .25, top - 8, z - half * .5), (x + half + .25, top - 6.6, z + half * .5), GLOW, ("y", turn), glow=True)]
    return parts


PICTURES = {
    "zima_bryly": (lambda: swatches(BLOCKS, .045, 45, glow=(GLOW, WHITE)), 1, 0),
    "zima_puch": (zima_puch, 1, 0),
    "zima_odcisk": (zima_odcisk, 1, 0),
    "zima_lapa": (zima_lapa, 1, 0),
    "zima_lawina": (zima_lawina, 1, 0),
    "zima_pysk": (zima_pysk, 1, 0),
    "zima_kra_pek": (zima_kra_pek, 1, 0),
    "zima_cma": (zima_cma, 1, 0),
    "zima_cma_cialo": (zima_cma_cialo, 1, 0),
    "zima_pyl": (zima_pyl, 1, 0),
    "zima_rozeta": (zima_rozeta, 1, 0),
    "zima_lampka": (zima_lampka, 1, 0),
    "zima_platek": (zima_platek, 1, 0),
    "zima_przerebel": (zima_przerebel, 1, 0),
    "zima_fala": (zima_fala, 1, 0),
    "zima_snop": (zima_snop, 1, 0),
    "zima_sniezka": (zima_sniezka, 1, 0),
    "zima_plask": (zima_plask, 1, 0),
    "zima_cien": (zima_cien, 1, 0),
    "zima_sowa": (zima_sowa, 1, 0),
    "zima_szpony": (zima_szpony, 1, 0),
    "zima_sopel": (zima_sopel, 1, 0),
    "zima_ksiezyc": (lambda: moon(96), 1, 0),
    "zima_ksiezyc_rys": (lambda: moon(96, 1), 1, 0),
    "zima_ksiezyc_pek": (lambda: moon(96, 2), 1, 0),
    "zima_zadymka": (zima_zadymka, 1, 0),
    "zima_pazury": (zima_pazury, 1, 0),
    "zima_krzyz": (zima_krzyz, 1, 0),
    "zima_slepia": (zima_slepia, 1, 0),
    "zima_trop": (zima_trop, 1, 0),
    "zima_kly": (zima_kly, 1, 0),
    "zima_slizg": (zima_slizg, 1, 0),
    "zima_nic": (zima_nic, 1, 0),
    "zima_zwoj": (zima_zwoj, 1, 0),
    "zima_koronka": (zima_koronka, 1, 0),
    "zima_babel": (zima_babel, 1, 0),
    "zima_kichniecie": (zima_kichniecie, 1, 0),
    "zima_dech": (zima_dech, 4, 1),
    "zima_stopa": (zima_stopa, 1, 0),
    "zima_pekniecia": (zima_pekniecia, 1, 0),
    "zima_kulisko": (zima_kulisko, 1, 0),
    "zima_ciecie": (zima_ciecie, 1, 0),
    "zima_obrot": (zima_obrot, 1, 0),
    "zima_szczelina": (zima_szczelina, 1, 0),
    "zima_biel_g": (lambda: whiteness(True), 1, 0),
    "zima_biel_d": (lambda: whiteness(False), 1, 0),
    "zima_sniezynka": (zima_sniezynka, 1, 0),
    "zima_chlod": (zima_chlod, 1, 0),
    "zima_krag": (zima_krag, 1, 0),
    "zima_tafla": (lambda: pane(False), 1, 0),
    "zima_tafla_pek": (lambda: pane(True), 1, 0),
    "zima_zorza_z": (lambda: northern("z"), 1, 0),
    "zima_zorza_r": (lambda: northern("r"), 1, 0),
    "zima_zorza_b": (lambda: northern("b"), 1, 0),
    "zima_kurtyna": (zima_kurtyna, 3, 2),
    "zima_renifer": (zima_renifer, 1, 0),
    "zima_beben": (zima_beben, 1, 0),
    "zima_rytm": (zima_rytm, 1, 0),
}


def models():
    # Flat on the ground, the top of the picture ahead.
    made = {name: ({"t": name}, flat("t")) for name in ("zima_odcisk", "zima_kra_pek", "zima_rozeta", "zima_przerebel", "zima_cien", "zima_trop", "zima_slizg", "zima_zwoj", "zima_koronka", "zima_stopa", "zima_pekniecia", "zima_obrot", "zima_szczelina",
                                                         "zima_chlod_z", "zima_krag", "zima_rytm")}
    made["zima_chlod_z"] = ({"t": "zima_chlod"}, flat("t"))
    # Pictures that turn to the viewer (face: true).
    # The paw raised, its claws up: a picture rolled over by more than 60 degrees would be dark.
    made["zima_lapa_w"] = ({"t": "zima_lapa"}, standing("t", 0, 16, 0, 16, (0, 16, 16, 0), (16, 0, 0, 16)), UPRIGHT)
    for name in ("zima_puch", "zima_lapa", "zima_pysk", "zima_lampka", "zima_sniezka", "zima_plask", "zima_sowa", "zima_szpony", "zima_ksiezyc", "zima_ksiezyc_rys", "zima_ksiezyc_pek", "zima_zadymka", "zima_pazury", "zima_krzyz", "zima_slepia", "zima_babel", "zima_kichniecie", "zima_kulisko", "zima_sniezynka",
                 "zima_chlod", "zima_tafla", "zima_tafla_pek"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    # The claws the other way round, and cut into the ground.
    made["zima_pazury_l"] = ({"t": "zima_pazury"}, standing("t", 0, 16, 0, 16, (16, 0, 0, 16), (0, 0, 16, 16)), UPRIGHT)
    made["zima_pazury_z"] = ({"t": "zima_pazury"}, flat("t"))
    # Pictures that stand on the ground (face: upright).
    made["zima_lawina"] = ({"t": "zima_lawina"}, standing("t", -8, 24, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["zima_fala"] = ({"t": "zima_fala"}, standing("t", -8, 24, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["zima_pyl"] = ({"t": "zima_pyl"}, standing("t", 0, 16, 8, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # The walrus stands on the points of its tusks.
    made["zima_kly"] = ({"t": "zima_kly"}, standing("t", 0, 16, 8, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["zima_nic"] = ({"t": "zima_nic"}, crossed("t", .4))
    made["zima_koronka_s"] = ({"t": "zima_koronka"}, shining("t"), UPRIGHT)
    made["zima_dech"] = ({"t": "zima_dech"}, crossed("t", 1))
    made["zima_ciecie"] = ({"t": "zima_ciecie"}, strip("t", 2, .5), UPRIGHT)
    # The two halves of the whiteness meet at the height where it is put.
    made["zima_biel_g"] = ({"t": "zima_biel_g"}, standing("t", -8, 24, 8, 20, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["zima_biel_d"] = ({"t": "zima_biel_d"}, standing("t", -8, 24, -4, 8, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["zima_sniezynka_z"] = ({"t": "zima_sniezynka"}, flat("t"))
    made["zima_krag_s"] = ({"t": "zima_krag"}, shining("t"), UPRIGHT)
    # The ribbon of an arrow, like a long tent: a bright hem below on both sides, the rays meet above. Its light sides are the outer ones.
    for hue in LIGHTS:
        made[f"zima_zorza_{hue}"] = ({"t": f"zima_zorza_{hue}"}, [sheet_of("t", "y", 4, 20, 0, 16, at=12.8, uv=(16, 0, 0, 16), turn=("z", -40)), sheet_of("t", "y", -4, 12, 0, 16, at=12.8, turn=("z", 40))])
    # Two blocks wide and three high, its foot at the bottom of the model space.
    made["zima_kurtyna"] = ({"t": "zima_kurtyna"}, standing("t", -8, 24, -16, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["zima_renifer"] = ({"t": "zima_renifer"}, standing("t", -8, 24, -4, 20, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # The drum has its skin as a picture on top.
    made["zima_beben"] = ({"s": "zima_bryly", "t": "zima_beben"}, shaded(drum()) + [sheet_of("t", "y", -6.4, 22.4, -6.4, 22.4, at=15.2)])
    # A feather of ice, half a block wide, its point on the ground.
    made["zima_sopel"] = ({"t": "zima_sopel"}, standing("t", 4, 12, 8, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # The petal lying on the ground with its root in the middle, and the same one standing: pictures that stand are dark when laid down.
    made["zima_platek_l"] = ({"t": "zima_platek"}, [sheet_of("t", "y", 2, 14, -16, 8)])
    made["zima_platek"] = ({"t": "zima_platek"}, standing("t", 2, 14, 8, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["zima_cma"] = ({"t": "zima_cma"}, wings("t", -4, 20), UPRIGHT)
    made["zima_cma_cialo"] = ({"t": "zima_cma_cialo"}, standing("t", 3, 13, -2, 18, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # The beam of the lighthouse starts in the middle and leads ahead.
    made["zima_snop"] = ({"t": "zima_snop"}, [sheet_of("t", "y", 0, 16, -16, 8, turn=("z", a)) for a in (38, -38)])
    for name, parts in (("zima_kra", floe()), ("zima_rog", horn()), ("zima_latarnia", lighthouse()), ("zima_glowa", snow_head()), ("zima_balwan", snowman()), ("zima_zaspa", drift()),
                        ("zima_gora", iceberg()), ("zima_pingwin", penguin()), ("zima_sopelek", spike(8, 8, 5, 20, down=True)), ("zima_zyrandol", chandelier()),
                        ("zima_paszcza_g", maw()[0]), ("zima_paszcza_d", maw()[1]), ("zima_kiscie", cluster()), ("zima_maczuga", club()),
                        ("zima_ostrze", ice_blade()), ("zima_wieza", tower(8, 8, 6.6, -16, 30, turn=("y", 20))), ("zima_palac", palace()),
                        ("zima_piesc", ahead(ice_fist())), ("zima_palec", ahead(ice_finger())), ("zima_strzala", ahead(bright_arrow())), ("zima_mamut", ahead(mammoth(1))), ("zima_mamut_b", ahead(mammoth(-1))), ("zima_mlot", war_hammer()), ("zima_slup", ice_columns())):
        made[name] = ({"s": "zima_bryly"}, shaded(parts))
    return made
