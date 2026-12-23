"""Shapes of the attacks of the companions of the group "kres", the edge of the universe; see `legendy_companion_attacks.py`.

Deep violet space, magenta gas, white and gold stars. What is far away is a window into space (`sky`), what is heavy is
made of boxes, and creatures are drawn with a bright rim, so that they stand out against a dark hall and a green meadow.
"""

import math
import random

import numpy as np

from legendy_attack_kit import (TURN, UPRIGHT, blur, box, crescent, crossed, drawn, face, fbm, flame, flat, grid, halo, mirrored,
                                noise, over, paint, pen, plane, ribbon, sheet_of, shining, soft, standing, swatches, tone)

# From the faint outer edge to the hot core.
MAGENTA = ((0, 34, 8, 78, 0), (.14, 60, 18, 128, .55), (.34, 128, 44, 200, .92), (.56, 226, 84, 214, 1), (.76, 255, 166, 236, 1), (.9, 255, 226, 248, 1), (1, 255, 255, 255, 1))
LILAC = ((0, 34, 30, 110, 0), (.14, 52, 46, 156, .55), (.34, 98, 84, 222, .92), (.56, 158, 138, 255, 1), (.76, 214, 200, 255, 1), (.9, 244, 238, 255, 1), (1, 255, 255, 255, 1))
GOLD = ((0, 120, 54, 10, 0), (.14, 158, 80, 16, .6), (.36, 224, 142, 34, .95), (.6, 255, 202, 74, 1), (.84, 255, 238, 150, 1), (1, 255, 255, 236, 1))
# Space itself, without holes.
SPACE = ((0, 10, 7, 32, 1), (.28, 24, 17, 74, 1), (.5, 58, 34, 136, 1), (.7, 138, 58, 190, 1), (.86, 230, 116, 214, 1), (1, 255, 214, 242, 1))
INK, NAVY, VIOLET, HAZE, ROSE, STAR, CREAM = (16, 11, 44), (44, 38, 118), (112, 74, 214), (190, 164, 255), (255, 150, 220), (255, 214, 96), (255, 248, 222)


# ---------------------------------------------------------------- brushes

def sky(w, h=None, seed=1, cloud=.55, stars=1.0):
    """A piece of space: a cloud of light in the dark and stars of a single pixel, some of them small crosses."""
    h = h or w
    mist = fbm((h, w), (3, 3), seed)
    out = paint(np.clip(.08 + cloud * 1.5 * soft(mist, .38, .86) + .1 * fbm((h, w), (7, 7), seed + 9), .04, 1), SPACE, 9)
    rng = random.Random(seed)
    for k in range(int(w * h / 62 * stars)):
        x, y, light = rng.randrange(w), rng.randrange(h), rng.choice((.4, .65, 1))
        ends = ((0, 0, 1), (1, 0, .5), (-1, 0, .5), (0, 1, .5), (0, -1, .5)) if k % 7 == 0 else ((0, 0, 1),)
        colour = np.array(rng.choice(((1, 1, 1), (1, .93, .72), (.86, .86, 1))))
        for dx, dy, part in ends:
            if 0 <= x + dx < w and 0 <= y + dy < h:
                out[y + dy, x + dx, :3] = out[y + dy, x + dx, :3] * (1 - light * part) + colour * light * part
    return out


def shrunk(mask, by=1):
    for _ in range(by):
        mask = mask & np.roll(mask, 1, 0) & np.roll(mask, -1, 0) & np.roll(mask, 1, 1) & np.roll(mask, -1, 1)
    return mask


def window(mask, seed, ramp=LILAC, edge=(1, .72), glow=3.0, cloud=.55, bright=.5):
    """A hole of this shape through which one sees space. Its edge burns in the colours of `ramp`, one pixel for each
    number of `edge`, and shines outside, `glow` pixels wide."""
    h, w = mask.shape
    inside = sky(w, h, seed, cloud)
    inside[..., 3] = mask
    heat = np.where(mask, 0, np.clip(blur(mask.astype(float), glow) * 2, 0, 1) * bright) if glow else np.zeros(mask.shape)
    rest = mask
    for light in edge:
        less = shrunk(rest)
        heat = np.where(rest & ~less, light, heat)
        rest = less
    return over(paint(heat, ramp, 10), inside)


def spread(pixels, seed, count, colours=((1, 1, 1), (1, .9, .62)), top=1.0):
    """The same picture with stars in its solid parts, for bodies made of space."""
    out = pixels.copy()
    rows, cols = np.nonzero(shrunk(pixels[..., 3] > .95, 2))
    rng = random.Random(seed)
    for k in range(count if len(rows) else 0):
        at = rng.randrange(len(rows))
        y, x, colour = rows[at], cols[at], np.array(rng.choice(colours))
        out[y, x, :3] = colour
        if k % 4 == 0:
            for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
                if 0 <= y + dy < out.shape[0] and 0 <= x + dx < out.shape[1] and out[y + dy, x + dx, 3] > .9:
                    out[y + dy, x + dx, :3] = out[y + dy, x + dx, :3] * .4 + colour * .6 * top
    return out


def sparkle(heat, u, v, x, y, size, light=1.0):
    """Adds a star with four thin points to a picture of heat."""
    a, b = np.abs(u - x) / size, np.abs(v - y) / size
    return np.maximum(heat, np.where(np.sqrt(np.minimum(a, 1)) + np.sqrt(np.minimum(b, 1)) < 1, light, 0))


# ---------------------------------------------------------------- bodies

ROUND = ((1, .56, .56), (.56, 1, .56), (.56, .56, 1), (.87, .87, .36), (.87, .36, .87), (.36, .87, .87), (.74, .74, .74))


def ball(texture="t", r=8.0, at=(8, 8, 8), glow=False, reach=8.0):
    """A round body out of seven boxes. The picture lies on every side of it, so its bands and lands go on around it;
    a smaller `reach` takes only the middle of the picture, `reach` of its 16 units to each side."""
    parts = []
    for size in ROUND:
        a, b, c = (reach * s for s in size)
        sides = {"north": (a, b), "south": (a, b), "east": (c, b), "west": (c, b), "up": (a, c), "down": (a, c)}
        part = {"from": [round(at[i] - r * size[i], 3) for i in range(3)], "to": [round(at[i] + r * size[i], 3) for i in range(3)],
                "faces": {side: face(texture, (8 - x, 8 - y, 8 + x, 8 + y)) for side, (x, y) in sides.items()}}
        if glow:
            part.update(light_emission=15, shade=False)
        parts.append(part)
    return parts


def limb(points, thick, patches, high, y=8.0, **more):
    """A bent bar that lies level: boxes from point to point, (x, z) in the plan of the model, `thick` and `high` one
    number for every piece."""
    parts = []
    for k, ((x0, z0), (x1, z1)) in enumerate(zip(points, points[1:])):
        long, x, z, w, h = math.hypot(x1 - x0, z1 - z0), (x0 + x1) / 2, (z0 + z1) / 2, thick[k] / 2, high[k] / 2
        parts.append(box((x - w, y - h, z - long / 2 - .3), (x + w, y + h, z + long / 2 + .3), patches[k],
                         ("y", math.degrees(math.atan2(x1 - x0, z1 - z0))), origin=(x, y, z), **more))
    return parts


# ---------------------------------------------------------------- what several of them share

def kres_promien():
    """A thin ray of light with beads in it; white, so that `tint` gives it the colour of whoever uses it."""
    n = 32
    u, v = grid(n)
    a = np.abs(u)
    heat = np.maximum(np.where(a < .2, 1, 0), .62 * np.clip(1 - a / .62, 0, 1))
    heat = np.maximum(heat, .8 * np.clip(1 - np.hypot(u, (np.abs(v) - .5) * 1.1) / .5, 0, 1))
    return paint(heat, ((0, 150, 150, 150, 0), (.2, 180, 180, 180, .4), (.5, 224, 224, 224, .85), (.8, 255, 255, 255, 1), (1, 255, 255, 255, 1)), 8)


def kres_mrok():
    """Darkness: a round piece of night that swallows the light. Its rim is frayed and shines faintly."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    ragged = noise((n, 256), (3, 22), 81)[np.clip((r * 40).astype(int), 0, n - 1), (a * 255).astype(int)]
    out = window(r < .84 + .09 * ragged, 83, MAGENTA, (.78, .5), 3.5, .34, .7)
    out[..., :3] *= np.where(r < .8, .62, 1)[..., None]
    return out


# ---------------------------------------------------------------- 150 the astral cat: its claws cut space, its paw is a nebula

def kres_rysy():
    """Three cuts of claws. Behind them is space."""
    n = 96
    out = np.zeros((n, n, 4))
    for k, (wide, late) in enumerate(((.155, .1), (.2, 0), (.15, .14))):
        side = (k - 1) * .56
        inside, along, across = ribbon(n, lambda t: (.6 - 1.14 * (late / 2 + t * (1 - late)) + side * .62 + .16 * np.sin(np.pi * t),
                                                     -.86 + 1.72 * (late / 2 + t * (1 - late)) + side * .26), lambda t: wide * np.sin(np.pi * np.clip(t * .94 + .05, 0, 1)) ** .8)
        out = over(window(inside, 31 + k, LILAC, (1, .74), 2.2, .7), out)
    return out


def kres_zrenica():
    """A slit in space, narrow like the eye of a cat: it goes in here and comes out there."""
    w, h = 64, 96
    u, v = plane(w, h)
    wide = .52 * np.clip(1 - np.abs(v / .93) ** 1.7, 0, 1) ** .9
    rim = window(np.abs(u) < wide, 41, GOLD, (1, .8, .55), 3, .8)
    return over(rim, window(np.abs(u) < wide * 1.34 + .02, 42, MAGENTA, (.7, .5), 3, .3))


def kres_nic():
    """The thread of star light it is wound from, lying on the ground."""
    w, h = 16, 64
    u, v = plane(w, h)
    way = .42 * np.sin(v * 5.4) * np.sin(v * 1.7 + .6)
    heat = np.where(np.abs(u - way) < .2, .82, np.where(np.abs(u - way) < .36, .45, 0))
    return paint(np.where((np.abs(u - way) < .2) & (np.abs(v * 5 % 1 - .5) < .14), 1, heat), MAGENTA, 10)


def kres_wloczka():
    """Yarn: threads wound this way and that, and a star caught in them here and there."""
    n = 32
    u, v = grid(n)
    a, b, c = u * .5 - v + .3 * u ** 2, u + v * .45 - .25 * v ** 2, u * .8 + v * .8
    strand = lambda x: np.sin(np.pi * (x * 2.9 % 1)) ** .6
    heat = np.where(np.abs(b + .28) < .44, .14 + .72 * strand(b), .1 + .56 * strand(a))
    heat = np.where((np.abs(c - .62) < .34), .12 + .64 * strand(c), heat)
    out = paint(np.clip(heat, .2, .86), ((0, 60, 30, 130, 1), (.3, 120, 60, 206, 1), (.55, 206, 96, 226, 1), (.8, 255, 176, 236, 1), (1, 255, 240, 252, 1)), 6)
    return spread(np.concatenate([out[..., :3], np.ones((n, n, 1))], axis=-1), 5, 9, ((1, 1, 1), (1, .92, .6)))


def kres_lapa():
    """The paw of the great cat: a nebula with claws tucked in, soft pads and stars in its fur. It fades into the sky."""
    w, h = 96, 160
    fur, dark, light, pad, blush = (78, 60, 176), (52, 42, 134), (120, 98, 226), (255, 150, 214), (255, 196, 236)
    paw = drawn(w, [
        (dark, [(-.5, -1.67), (-.56, -.6), (-.68, .5), (.68, .5), (.56, -.6), (.5, -1.67)]),
        (fur, [(-.36, -1.67), (-.42, -.6), (-.5, .5), (.36, .5), (.3, -.6), (.24, -1.67)]),
        (light, [(-.52, -.44), (0, -.3), (.52, -.44)], (.11, .11)), (light, [(-.5, -.92), (0, -.78), (.5, -.92)], (.09, .09)), (light, [(-.48, -1.36), (0, -1.24), (.48, -1.36)], (.07, .07)),
        (STAR, [(-.58, .02), (0, .2), (.58, .02)], (.12, .12)), (STAR, (0, .28, .13, .13)),
        (fur, [(-.8, .92), (-.72, .4), (-.36, .2), (.36, .2), (.72, .4), (.8, .92), (.5, 1.34), (-.5, 1.34)], "soft"),
        (light, (-.7, 1.1, .24, .32, 12)), (light, (-.26, 1.3, .25, .33)), (light, (.26, 1.3, .25, .33)), (light, (.7, 1.1, .24, .32, -12)),
        (pad, [(-.42, 1.02), (-.3, .66), (0, .54), (.3, .66), (.42, 1.02), (.18, .98), (0, 1.06), (-.18, .98)], "soft"), (blush, (-.1, .72, .12, .06, -20)),
        (pad, (-.7, 1.2, .12, .15, 12)), (pad, (-.26, 1.42, .13, .15)), (pad, (.26, 1.42, .13, .15)), (pad, (.7, 1.2, .12, .15, -12)),
    ], h=h, glow=(STAR,), light=.26)
    v, u = np.mgrid[0:h, 0:w] / np.array([h, w]).reshape(2, 1, 1)
    gas = fbm((h, w), (6, 4), 71)
    out = paw.copy()
    furry = (np.abs(paw[..., :3] - np.array(pad) / 255).sum(-1) > .5) & (paw[..., 3] > 0) & (paw[..., 2] > .3)
    lit = soft(gas, .52, .78)[..., None] * np.where(furry, 1, 0)[..., None] * np.clip(1.1 - v, .3, 1)[..., None]
    out[..., :3] = np.clip(out[..., :3] * (1 - .55 * lit) + np.array((.98, .42, .84)) * .55 * lit, 0, 1)
    out = spread(out, 11, 46, ((1, 1, 1), (1, .95, .75), (.9, .86, 1)))
    # Upwards it comes apart into gas and single stars.
    gone = np.random.default_rng(73).random((h // 2, w // 2)).repeat(2, 0).repeat(2, 1) * .55 + .45 * gas > soft(v, -.02, .2) ** .8
    out[..., 3] = np.where(gone, 0, out[..., 3])
    return halo(out, (206, 120, 255), 4, .75)


# ---------------------------------------------------------------- 151 the stag of stars: a beetle with the antlers of a deer

BEETLE = ((250, 206, 88), (255, 240, 176), (206, 144, 44), (92, 54, 178), (132, 84, 224), (255, 255, 246), (62, 36, 128), (226, 168, 58))


def mandible():
    """The left jaw of the beetle, lying level: it reaches ahead (-z), bends in and has a tooth. The hinge is at its root."""
    points = [(8, 20), (4.2, 13), (2.6, 5), (4.6, -3), (10.4, -9.5), (13.4, -11)]
    parts = limb(points, (5, 4.6, 4.2, 3.6, 2.6), (3, 0, 0, 0, 5), (5, 4.4, 4, 3.4, 2.4))
    parts += limb([(4.4, 9.4), (9.4, 5.6), (11.6, 5.4)], (3, 2), (7, 5), (2.8, 1.8))  # the tooth in the middle
    parts += limb([(3, 3), (-1.2, -1.6), (-1.6, -4.4)], (2.8, 1.9), (0, 5), (2.8, 1.8))  # and the branches of a deer
    parts += limb([(4.6, -2.6), (2, -8.6), (3, -11)], (2.4, 1.7), (0, 5), (2.4, 1.6))
    parts += limb([(6.6, 17.4), (4.8, 14.2)], (2,), (1,), (5.4,), glow=True) + limb([(3.6, 11.4), (3, 7.6)], (1.8,), (1,), (4.8,), glow=True)
    return parts


ANTLER = [((-.1, .9), (-.19, .6)), ((-.19, .6), (-.46, .4)), ((-.46, .4), (-.68, .06)), ((-.68, .06), (-.66, -.36)), ((-.66, -.36), (-.46, -.8)),
          ((-.19, .6), (-.13, .2)), ((-.46, .4), (-.32, -.06)), ((-.32, -.06), (-.34, -.46)), ((-.68, .06), (-.92, -.2)), ((-.66, -.36), (-.87, -.7))]


def kres_poroze():
    """A constellation in the shape of two antlers."""
    n = 96
    u, v = grid(n)

    def draw(d, at, unit):
        for side in (1, -1):
            for (x0, y0), (x1, y1) in ANTLER:
                d.line([at(x0 * side, y0), at(x1 * side, y1)], fill=190, width=int(.034 * unit))
    line = pen(n, draw)
    heat = np.maximum(line * .8, blur(line, 2) * .5)
    stars = {p for bone in ANTLER for p in bone}
    for x, y in sorted(stars):
        for side in (1, -1):
            big = .13 if y < -.2 else .09
            heat = np.maximum(heat, 1.1 * np.clip(1 - np.hypot(u - x * side, v - y) / (big * .62), 0, 1))
            heat = sparkle(heat, u, v, x * side, y, big * 1.6)
    return paint(heat, GOLD, 11)


def kres_jelen():
    """A great stag of stars, running to the right with its antlers down."""
    w, h = 128, 128
    fur, far, dark, horn, belly = (112, 86, 226), (66, 50, 158), (50, 36, 128), (255, 226, 132), (176, 150, 255)
    body = drawn(w, [
        # the legs on the far side
        (far, [(-.46, .3), (-.66, .5), (-.62, .72), (-.84, .92)], (.13, .06)), (far, [(.16, .34), (.36, .5), (.56, .5), (.68, .66)], (.12, .055)),
        # tail, body, neck
        (belly, [(-.7, -.04), (-.86, -.22), (-.78, .06)], "soft"),
        (fur, [(-.74, .08), (-.62, -.14), (-.3, -.16), (.06, -.2), (.3, -.24), (.38, .02), (.3, .28), (.04, .36), (-.3, .28), (-.56, .4), (-.74, .3)], "soft"),
        (fur, [(.06, -.18), (.3, -.36), (.54, -.34), (.62, -.16), (.42, .1), (.2, .24)], "soft"),
        (belly, [(-.28, .22), (.04, .3), (.26, .2), (.04, .37), (-.24, .31)], "soft"),
        # the legs on this side
        (fur, [(-.6, .22), (-.5, .46), (-.7, .62), (-.74, .84), (-.94, .9)], (.2, .07)), (fur, [(.22, .2), (.44, .4), (.72, .36), (.9, .5)], (.17, .065)),
        (dark, [(-.9, .84), (-1, .86), (-.96, .98), (-.86, .95)]), (dark, [(.84, .44), (.94, .42), (.98, .56), (.88, .58)]),
        # the head bows, the antlers go first
        (fur, [(.44, -.34), (.62, -.3), (.86, -.04), (.88, .08), (.76, .1), (.6, .04), (.46, -.08)], "soft"),
        (belly, [(.72, -.02), (.87, .02), (.87, .1), (.74, .09)], "soft"), (dark, (.86, .03, .035, .035)),
        (belly, [(.46, -.3), (.28, -.42), (.36, -.24)]),
        (horn, [(.56, -.28), (.5, -.52), (.62, -.76), (.84, -.86)], (.075, .03)), (horn, [(.52, -.5), (.32, -.62), (.24, -.82)], (.055, .025)),
        (horn, [(.58, -.7), (.5, -.86), (.52, -.98)], (.05, .02)), (horn, [(.54, -.6), (.74, -.6), (.86, -.68)], (.05, .02)),
        (horn, [(.62, -.26), (.78, -.42), (.96, -.44)], (.07, .03)), (horn, [(.78, -.42), (.84, -.58), (.98, -.62)], (.05, .02)), (horn, [(.8, -.42), (.92, -.3), (1.0, -.28)], (.05, .02)),
        (CREAM, (.64, -.14, .035, .04)),
    ], h=h, glow=(horn, CREAM), light=.2, line=.5)
    out = spread(body, 23, 44)
    # The lines of the constellation it was: from star to star.
    u, v = grid(w)
    joints = [(-.62, -.02), (-.3, -.04), (.08, -.06), (.34, -.2), (.56, -.2), (.8, .02)]
    more = [((-.62, -.02), (-.5, .46)), ((-.5, .46), (-.74, .8)), ((.08, -.06), (.24, .22)), ((.24, .22), (.7, .37)), ((-.3, -.04), (-.1, .2)), ((-.1, .2), (.24, .22))]

    def draw(d, at, unit):
        for a, b in list(zip(joints, joints[1:])) + more:
            d.line([at(*a), at(*b)], fill=200, width=int(.022 * unit))
    heat = pen(w, draw) * .74
    for x, y in {*joints, *(p for pair in more for p in pair)}:
        heat = sparkle(np.maximum(heat, .9 * np.clip(1 - np.hypot(u - x, v - y) / .045, 0, 1)), u, v, x, y, .12)
    heat = np.where(out[..., 3] > .9, heat, 0)
    return halo(over(paint(heat, GOLD, 11), out), (150, 120, 255), 4, .8)


# ---------------------------------------------------------------- 152 the leviathan: it swallows stars

HIDE, BACK, GUM, TOOTH, FIN = (52, 46, 150), (34, 28, 104), (150, 60, 160), (255, 246, 222), (150, 96, 232)


def kres_leb():
    """The upper half of its head, from the front: crest, gills, small angry eyes and a row of fangs."""
    w, h = 128, 96
    parts = [
        # gills like feathers on both sides
        (FIN, [(.5, -.28), (.78, -.52), (.98, -.7)], (.13, .05)), (FIN, [(.56, -.1), (.84, -.22), (.99, -.34)], (.13, .05)), (FIN, [(.56, .06), (.82, .06), (.98, .02)], (.12, .05)),
        (ROSE, [(.62, -.38), (.8, -.54), (.95, -.68)], (.04, .02)), (ROSE, [(.66, -.15), (.84, -.22), (.96, -.32)], (.04, .02)), (ROSE, [(.66, .06), (.82, .06), (.95, .02)], (.04, .02)),
        # the crest
        (STAR, [(-.09, -.4), (0, -.75), (.09, -.4)]), (STAR, [(.16, -.42), (.27, -.68), (.34, -.4)]), (STAR, [(.4, -.38), (.52, -.56), (.55, -.3)]),
        # skull and snout
        (HIDE, [(-.3, -.5), (0, -.53), (.3, -.5), (.58, -.36), (.7, -.08), (.68, .2), (.4, .27), (0, .29), (-.4, .27), (-.68, .2), (-.7, -.08), (-.58, -.36)], "soft"),
        (BACK, [(0, -.52), (.13, -.4), (.1, -.05), (.17, .1), (0, .16)], "soft"),
        ((92, 84, 206), [(.2, .02), (.44, -.02), (.6, .1), (.42, .2), (.2, .17)], "soft"),
        (INK, (.12, .08, .04, .028)),
        # brows and eyes
        (INK, [(.17, -.2), (.5, -.35), (.55, -.16), (.3, -.1)]), (STAR, [(.22, -.18), (.48, -.29), (.5, -.18), (.3, -.13)]), (INK, [(.375, -.27), (.4, -.27), (.395, -.14), (.375, -.14)]),
        (STAR, [(.13, -.24), (.34, -.36), (.58, -.42)], (.05, .03)),
        # gum and teeth
        (GUM, [(-.66, .17), (0, .23), (.66, .17), (.62, .31), (0, .34), (-.62, .31)]),
        (TOOTH, [(.46, .26), (.62, .26), (.55, .72)]), (TOOTH, [(.3, .28), (.44, .28), (.37, .5)]), (TOOTH, [(.15, .29), (.29, .29), (.22, .62)]), (TOOTH, [(.01, .3), (.13, .3), (.07, .47)]),
    ]
    return halo(spread(drawn(w, parts, h=h, mirror=True, glow=(STAR,), light=.24), 19, 40), (150, 110, 255), 4, .75)


def kres_zuchwa():
    """The lower half: a jaw that rises from the ground, its teeth up."""
    w, h = 128, 64
    parts = [
        (GUM, [(-.6, -.06), (0, .02), (.6, -.06), (.5, .22), (0, .3), (-.5, .22)]),
        (TOOTH, [(.4, .02), (.56, .02), (.5, -.44)]), (TOOTH, [(.22, .06), (.37, .05), (.3, -.24)]), (TOOTH, [(.04, .08), (.19, .07), (.12, -.36)]),
        (HIDE, [(-.68, -.12), (-.56, .06), (-.3, .14), (0, .16), (.3, .14), (.56, .06), (.68, -.12), (.66, .3), (.46, .5), (0, .5), (-.46, .5), (-.66, .3)]),
        (FIN, [(-.4, .3), (0, .36), (.4, .3)], (.06, .06)), (FIN, [(-.34, .42), (0, .47), (.34, .42)], (.05, .05)), (STAR, [(.5, .02), (.62, -.04), (.66, .1), (.56, .16)]),
    ]
    return halo(spread(drawn(w, parts, h=h, mirror=True, glow=(STAR,), light=.24), 29, 24), (150, 110, 255), 4, .75)


def kres_ton():
    """A pool of space in the ground, with rings on it as if something had just gone under."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    out = window(r < .84 + .05 * np.sin(5 * a + 1) + .035 * np.sin(9 * a), 37, LILAC, (1, .8, .5), 4, .8)
    rings = np.maximum(soft(.035 - np.abs(r - .58 - .02 * np.sin(6 * a)), 0, .02) * .5, soft(.035 - np.abs(r - .3 - .02 * np.sin(4 * a + 2)), 0, .02) * .7)
    return over(paint(np.where(r < .8, rings, 0), LILAC, 8), out)


def kres_wdech(phase=0.0):
    """What it breathes in: threads of light that run together. The mouth is at the bottom of the picture."""
    n = 64
    u, v = grid(n)
    up = (1 - v) / 2
    wide = .1 + .88 * up ** 1.15
    x = u / wide
    lanes = noise((n, n), (4, 1), 45, (1 - phase) % 1)
    way = np.sin(np.pi * 3.5 * (x + .35 * np.sin(up * 5 - phase * TURN)))
    heat = np.where(np.abs(x) < 1, soft(way, .25, 1) * (.35 + .7 * lanes) * (1.1 - .55 * up) + .14 * (1 - np.abs(x)), 0)
    bits = random.Random(3)
    for k in range(9):
        t, side = (bits.random() - phase) % 1, bits.uniform(-.8, .8)
        heat = np.where(np.hypot(u - side * (.1 + .88 * t ** 1.15), (up - t) * 2) < .05, 1, heat)
    return paint(heat, MAGENTA, 9)


# ---------------------------------------------------------------- 153 the little black hole: always hungry

DARK, RIM, SWIRL = (22, 16, 54), (250, 184, 66), (168, 104, 236)


def glutton(face_, wide=0.0):
    """The black hole as big as it feels: a ball of darkness with a hat of violet gas and a ring of gold light."""
    n = 96
    hat = [(SWIRL, [(-.42, -.5), (-.4, -.72), (0, -.8), (.4, -.72), (.42, -.5), (0, -.4)], "soft"), ((198, 144, 252), [(-.24, -.74), (-.18, -.92), (.16, -.96), (.27, -.76), (0, -.68)], "soft"),
           ((120, 66, 200), [(-.4, -.56), (0, -.48), (.4, -.6)], (.05, .05)), ((226, 186, 255), (.02, -.9, .1, .045, -14))]
    back = [(RIM, [(-.6, -.24), (0, -.36), (.6, -.24)], (.1, .1))]
    front = [((206, 128, 40), [(-.96, -.07), (-.6, .1), (0, .17), (.6, .1), (.96, -.07)], (.1, .1)), (RIM, [(-.97, -.12), (-.6, .04), (0, .11), (.6, .04), (.97, -.12)], (.12, .12)),
             (CREAM, [(-.72, -.02), (-.3, .07), (.1, .09)], (.035, .02))]
    ball_ = [((66, 48, 150), (0, .1, .74 + wide, .74)), (DARK, (0, .1, .69 + wide, .69))]
    return halo(drawn(n, back + hat + ball_ + face_[0] + front + face_[1], glow=(CREAM, (255, 255, 255)), light=.24), (206, 110, 255), 5, .85)


def kres_zarlok():
    """It opens its mouth, and in it turns a galaxy."""
    n = 96
    eyes = [part for x in (-.3, .3) for part in (((255, 255, 255), (x, -.13, .15, .17)), (INK, (x + .015, -.11, .1, .12)), ((255, 255, 255), (x - .03, -.17, .045, .05)), ((255, 255, 255), (x + .05, -.05, .02, .025)))]
    cheeks = [(ROSE, (x, .13, .1, .05)) for x in (-.55, .55)]
    mouth = [((255, 130, 190), (0, .5, .46, .3)), ((60, 20, 90), (0, .49, .41, .255)), ((255, 120, 170), [(-.24, .68), (0, .58), (.24, .68), (0, .75)], "soft"),
             (CREAM, [(-.22, .245), (-.08, .235), (-.15, .34)]), (CREAM, [(.22, .245), (.08, .235), (.15, .34)])]
    u, v = grid(n)
    x, y = u / .3, (v - .46) / .17
    r, a = np.hypot(x, y), np.arctan2(y, x)
    arms = np.where(r < 1, soft(np.sin(2 * a + 6 * r), .1, .9) * (1.05 - r) + .9 * np.clip(1 - r / .3, 0, 1), 0)
    return over(paint(arms, MAGENTA, 8), glutton((mouth, [*eyes, *cheeks])))


def kres_pelna():
    """Full: cheeks blown up, eyes squeezed shut, and something wants to come out again."""
    eyes = [((255, 255, 255), [(x - .13 * s, -.2), (x + .1 * s, -.11), (x - .13 * s, -.02)], (.05, .05)) for x, s in ((-.3, 1), (.3, -1))]
    cheeks = [((74, 54, 160), (-.62, .3, .34, .3)), ((74, 54, 160), (.62, .3, .34, .3)), (DARK, (-.61, .3, .29, .25)), (DARK, (.61, .3, .29, .25))]
    blush = [(ROSE, (x, .3, .15, .09)) for x in (-.6, .6)]
    lips = [((255, 130, 190), (0, .42, .1, .075)), (INK, (0, .42, .05, .035))]
    return glutton((cheeks + blush, eyes + lips), .08)


def kres_buchniecie():
    """What comes out: a burst like in a comic, all gas and stars."""
    n = 96

    def burst(size, seed, points=13):
        rng = random.Random(seed)
        ends = []
        for k in range(points * 2):
            a, r = TURN * k / (points * 2) + rng.uniform(-.05, .05), size * (rng.uniform(.88, 1) if k % 2 == 0 else rng.uniform(.6, .7))
            ends.append((math.cos(a) * r, math.sin(a) * r))
        return ends
    out = drawn(n, [((112, 52, 196), burst(.97, 3)), ((232, 88, 206), burst(.8, 5)), ((255, 186, 120), burst(.6, 7)), (CREAM, burst(.42, 9)), ((255, 255, 255), (0, 0, .2, .2))], glow=(CREAM, (255, 255, 255)), light=.1)
    return halo(spread(out, 47, 34), (255, 120, 220), 4, .7)


# ---------------------------------------------------------------- planets, for whoever carries or throws them

def skin(colours, seed, waves=0.0, spots=0, stripes=5.0, n=32):
    """The surface of a planet: bands with a wavy edge (`stripes` of them) or, with `stripes` 0, lands in a sea; `spots`
    craters or storms."""
    u, v = grid(n)
    rough = fbm((n, n), (4, 4), seed)
    at = (v * stripes / 2 + waves * (rough - .5) * 4) % 1 if stripes else soft(rough, .28, .74)
    pick = np.clip((at * len(colours)).astype(int), 0, len(colours) - 1)
    out = np.ones((n, n, 4))
    out[..., :3] = np.array(colours)[pick] / 255 * (1 + .12 * (noise((n, n), (16, 16), seed + 5)[..., None] - .5))
    rng = random.Random(seed)
    for k in range(spots):
        x, y, size = rng.uniform(-.8, .8), rng.uniform(-.8, .8), rng.uniform(.1, .2)
        off = np.hypot(u - x, v - y)
        out[..., :3] = np.where((off < size)[..., None], out[..., :3] * (.62 if k % 2 == 0 else 1.24), out[..., :3])
        out[..., :3] = np.where(((off >= size) & (off < size + .07) & (v > y))[..., None], np.minimum(out[..., :3] * 1.3, 1), out[..., :3])
    return np.clip(out, 0, 1)


def hoop(r, wide, high, patch, at=(8, 8, 8), sides=8, **more):
    """A ring around a planet: boxes in a circle."""
    parts, long = [], 2 * (r + wide / 2) * math.tan(math.pi / sides)
    for k in range(sides // 2):  # one box on either side of the middle, turned together
        for side in (-1, 1):
            z = at[2] + side * r
            parts.append(box((at[0] - long / 2, at[1] - high / 2, z - wide / 2), (at[0] + long / 2, at[1] + high / 2, z + wide / 2), patch, ("y", 360 * k / sides), origin=at, **more))
    return parts


RINGS = ((255, 214, 96), (255, 246, 200), (196, 130, 255), (255, 150, 220), (120, 224, 255), (60, 44, 140), (214, 150, 52), (92, 76, 190))


# ---------------------------------------------------------------- 154 the peacock of the cosmos: a hundred eyes

BARB, BARB_LIT, AQUA, PUPIL = (92, 62, 196), (66, 116, 226), (74, 226, 220), (22, 16, 66)


def eye_of(x, y, size, turn=0):
    """The eye on a feather: gold, aqua and a pupil with a glint, so that it looks at one."""
    return [(STAR, (x, y, size, size * 1.18, turn)), ((150, 84, 226), (x, y + size * .06, size * .8, size * .94, turn)), (AQUA, (x, y + size * .1, size * .64, size * .74, turn)),
            (PUPIL, (x, y + size * .16, size * .4, size * .5, turn)), ((255, 255, 255), (x - size * .14, y - size * .06, size * .15, size * .15))]


def kres_pioro():
    """One feather, its eye at the upper end."""
    w, h = 32, 96
    parts = [(BARB, [(-.1, 2.3), (-.66, 1.5), (-.9, .2), (-.94, -1.1), (-.72, -2.3), (0, -2.9), (.72, -2.3), (.94, -1.1), (.9, .2), (.66, 1.5), (.1, 2.3)], "soft"),
             (BARB_LIT, [(0, 1.6), (-.44, .4), (-.6, -1), (0, -1.3), (.6, -1), (.44, .4)], "soft")]
    for k in range(5):
        y = 1.5 - .56 * k
        parts += [((58, 40, 140), [(side * .12, y), (side * .74, y - .5)], (.07, .05)) for side in (-1, 1)]
    parts += [(STAR, [(0, 2.95), (0, -.7)], (.17, .08)), *eye_of(0, -1.75, .7)]
    return halo(drawn(w, parts, h=h, glow=(STAR, AQUA, (255, 255, 255)), light=.22), (150, 120, 255), 2.4, .7)


FAN = [(math.sin(math.radians(a)) * .86, .7 - 1.28 * math.cos(math.radians(a))) for a in range(-80, 81, 20)]  # where its eyes are


def kres_ogon():
    """The whole tail, spread like half the sky. Every feather has an eye, and all of them look at the same one."""
    w, h, foot = 128, 96, .72
    parts = []
    for a, long, colour, eye, size in [*((a, 1, BARB, 1, .1) for a in range(-80, 81, 20)), *((a, .72, BARB_LIT, 1, .078) for a in range(-70, 71, 20)), *((a, .44, (124, 84, 232), 0, 0) for a in range(-80, 81, 20))]:
        x, y = math.sin(math.radians(a)) * .98 * long, -math.cos(math.radians(a)) * 1.42 * long
        across, wide = np.array((-y, x)) / math.hypot(x, y), .15 * long + .02
        at = lambda t, side: (x * t + across[0] * wide * side, foot + y * t + across[1] * wide * side)
        parts.append((colour, [at(0, 0), at(.4, .5), at(.74, 1), at(.94, .8), at(1, 0), at(.94, -.8), at(.74, -1), at(.4, -.5)], "soft"))
        parts.append(((232, 196, 110) if eye else STAR, [at(.1, 0), at(.8, 0)], (.02, .014)))
        if eye:
            parts += eye_of(x * .88, foot + y * .88, size)
    parts += [((40, 30, 112), [(-.34, .75), (-.26, .5), (0, .4), (.26, .5), (.34, .75)], "soft"), (STAR, [(-.27, .72), (-.2, .56), (0, .48), (.2, .56), (.27, .72)], (.035, .035))]
    return halo(spread(drawn(w, parts, h=h, glow=(STAR, AQUA, (255, 255, 255)), light=.2, line=.6), 61, 30), (150, 120, 255), 4, .8)


def kres_oko():
    """A single eye of a feather, as large as one likes; the barbs around it are like lashes."""
    n = 64
    lashes = [(BARB if k % 2 else BARB_LIT, [(.5 * math.cos(a), .5 * math.sin(a)), (.97 * math.cos(a), .97 * math.sin(a))], (.3, .06)) for k, a in enumerate(np.linspace(0, TURN, 16, endpoint=False))]
    return halo(drawn(n, [*lashes, *eye_of(0, -.04, .6)], glow=(STAR, AQUA, (255, 255, 255)), light=.18), (150, 120, 255), 3, .8)


# ---------------------------------------------------------------- 155 the unicorn of the nebulas: rainbow, portal, horn

BOWS = ((255, 120, 190), (255, 170, 96), (255, 232, 120), (140, 240, 190), (120, 206, 255), (190, 150, 255))


def rainbow(at):
    """The colours of the rainbow for a picture of numbers from 0 to 1."""
    return np.array(BOWS)[np.clip((at * 6).astype(int), 0, 5)] / 255


def kres_tecza():
    """A step of the rainbow it gallops on: six bands along the way, with stars on them and a bright edge."""
    n = 32
    u, v = grid(n)
    out = np.ones((n, n, 4))
    out[..., :3] = rainbow((u / .94 + 1) / 2)
    out[..., :3] = np.where((np.abs(u) > .8)[..., None], 1, out[..., :3] * (1 + .1 * (noise((n, n), (6, 12), 91)[..., None] - .5)))
    out[..., 3] = np.where(np.abs(u) < .94, .96, 0) * np.where(np.abs(v) > .9, .6, 1)
    out = np.clip(out, 0, 1)
    for x, y in ((-.5, -.4), (.36, .1), (-.1, .62), (.62, -.7)):
        out = over(paint(sparkle(np.zeros((n, n)), u, v, x, y, .26), ((0, 255, 255, 255, 0), (1, 255, 255, 255, 1)), 4), out)
    return out


def kres_luk():
    """The rainbow it jumps along: a bow of six bands that stands on two clouds."""
    w, h = 128, 64
    u, v = plane(w, h)
    v = v * h / w
    t = (np.hypot(u, v - .42) - .52) / .38
    out = np.zeros((h, w, 4))
    out[..., :3] = rainbow(np.clip(1 - t, 0, .999)) * (1 + .12 * (noise((h, w), (10, 5), 93)[..., None] - .5))
    out[..., :3] = np.where(((t > .94) | (t < .06))[..., None], 1, out[..., :3])
    out[..., 3] = (t > 0) & (t < 1) & (v < .4)
    out = np.clip(out, 0, 1)
    for x, y in ((-.66, .1), (-.44, -.16), (.04, -.3), (.5, -.08), (.7, .22)):
        out = over(paint(sparkle(np.zeros((h, w)), u, v, x, y, .1), ((0, 255, 255, 255, 0), (1, 255, 255, 255, 1)), 4), out)
    cloud = drawn(w, [((206, 176, 255), (x, .38 + dy, rx, ry)) if k % 2 else ((250, 238, 255), (x, .38 + dy, rx, ry)) for x0 in (-.74, .74) for k, (x, dy, rx, ry) in enumerate(
        ((x0 - .13, .02, .1, .07), (x0 + .14, .03, .1, .06), (x0 - .05, -.04, .11, .09), (x0 + .06, -.01, .12, .09)))], h=h, light=.16, line=.6)
    return over(cloud, halo(out, (255, 190, 250), 3, .6))


def kres_tecza_krag():
    """What is left where it lands: a rainbow that runs outwards on the ground, scalloped like a flower."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    edge = .92 + .05 * np.cos(12 * a)
    t = (r / edge - .58) / .42
    out = np.zeros((n, n, 4))
    out[..., :3] = rainbow(np.clip(1 - t, 0, .999))
    out[..., :3] = np.where(((t > .94) | ((t > 0) & (t < .06)))[..., None], 1, out[..., :3])
    out[..., 3] = np.where((t > 0) & (t < 1), .55 + .45 * np.clip(t * 1.6, 0, 1), 0)
    return over(paint(np.where(t < 0, .5 * np.clip(1 + t * 1.6, 0, 1), 0), LILAC, 7), out)


def kres_portal():
    """The circle it draws with its horn: a rim of pearl, gold and stars; inside turns a nebula."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    out = window(r < .74, 97, MAGENTA, (.9, .6), 0, .85)
    arms = soft(np.sin(3 * a + 9 * r), .1, 1) * np.clip(1.05 - r / .74, 0, 1) * .85
    out = over(paint(np.where(r < .7, np.maximum(arms, np.clip(1 - r / .2, 0, 1)), 0), MAGENTA, 8), out)
    rim = (r > .72) & (r < .88)
    pearl = np.ones((n, n, 4))
    pearl[..., :3] = np.array((1, .93, .99)) * (1 - .24 * soft(np.sin(12 * a + 8 * r), .2, 1))[..., None]
    pearl[..., :3] = np.where(((r < .755) | (r > .85))[..., None], np.array(STAR) / 255, pearl[..., :3])
    pearl[..., 3] = rim
    out = over(pearl, out)
    heat = .55 * np.clip(1 - np.abs(r - .8) / .2, 0, 1) * (~rim)
    for k in range(8):
        x, y = .8 * math.cos(TURN * k / 8), .8 * math.sin(TURN * k / 8)
        heat = sparkle(heat, u, v, x, y, .19)
    return over(paint(np.where(heat > .98, 1, 0), GOLD, 9), over(out, paint(np.where(heat < .98, heat, 0), MAGENTA, 9)))


def kres_podkowa():
    """The print of a hoof: a horseshoe of gold light."""
    n = 32
    shoe = drawn(n, [((250, 190, 70), [(-.52, .8), (-.78, .1), (-.6, -.55), (0, -.86), (.6, -.55), (.78, .1), (.52, .8)], (.38, .38)),
                     (CREAM, [(-.56, .7), (-.78, .1), (-.58, -.52), (0, -.82), (.5, -.62)], (.1, .1)), *((INK, (x, y, .07, .07)) for x, y in ((-.7, .36), (-.72, -.14), (-.42, -.62), (.42, -.62), (.72, -.14), (.7, .36)))], glow=(CREAM,))
    return halo(shoe, (255, 214, 96), 2.5, .8)


HORN_SKIN = ((255, 214, 104), (255, 250, 226), (232, 168, 66), (255, 190, 232), (200, 160, 255), (255, 255, 255), (180, 118, 40), (255, 236, 170))


def horn():
    """A long horn that points ahead (-z), wound like a screw: gold and pearl by turns."""
    parts, z = [], 24.0
    for k in range(11):
        size, long = 5.6 * (1 - k / 11.4), 4.2 - .1 * k
        parts.append(box((8 - size / 2, 8 - size / 2, z - long), (8 + size / 2, 8 + size / 2, z), (0, 1)[k % 2], ("z", (k * 22.5) % 90), origin=(8, 8, z), glow=k % 2 == 0))
        z -= long - .15
    return parts


# ---------------------------------------------------------------- 156 the atlas: everything is heavy, most of all the world

def kres_ciezar():
    """A ring of weight, to lie level and come down: a thick band with arrows that press inwards."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    band = (r > .6) & (r < .9)
    heat = np.where(band, .3, 0)
    k = (a * 12) % 1 - .5
    chevron = np.abs((r - .66) * 3.4 - np.abs(k) * 1.5 - .1) < .15
    heat = np.where(band & chevron & (np.abs(k) < .4), .95, heat)
    heat = np.where((r > .86) & (r < .93), .8, np.where((r > .93) & (r < .97), .45, heat))
    heat = np.where((r > .55) & (r < .6), 1, heat)
    heat = np.where(r < .55, .3 * np.clip(1 - (.55 - r) / .3, 0, 1), heat)
    return paint(heat, LILAC, 9)


SEA, SHALLOW, LAND, HILL, SAND, ICE = (50, 72, 206), (78, 122, 240), (96, 206, 132), (58, 160, 112), (246, 214, 128), (250, 250, 255)


def kres_swiat():
    """The world it carries, seen from afar: seas, lands with sandy shores, ice, clouds and their shadows, air around it
    and the lights of towns where it is night."""
    n, size = 96, .84
    u, v = grid(n)
    x, y = u / size, -v / size
    inside = np.hypot(x, y) < 1
    z = np.sqrt(np.clip(1 - x ** 2 - y ** 2, 0, 1))
    y, z = y * .94 - z * .34, y * .34 + z * .94  # seen a little from above
    east, north = np.arctan2(x, z) / TURN * 2 + .5, (np.arcsin(np.clip(y, -1, 1)) / np.pi + .5)
    at = lambda picture: picture[np.clip(((1 - north) * 127).astype(int), 0, 127), np.clip((east * 255).astype(int), 0, 255)]
    high = at(fbm((128, 256), (4, 5), 206) + .08 * noise((128, 256), (26, 44), 139))
    out = np.zeros((n, n, 4))
    out[..., :3] = np.array((SEA, SHALLOW, SAND, LAND, HILL))[np.digitize(high, (.5, .545, .57, .66))] / 255
    out[..., :3] = np.where((np.abs(north - .5) > .4 - .03 * at(noise((128, 256), (4, 30), 143)))[..., None], np.array(ICE) / 255, out[..., :3])
    clouds = at(fbm((128, 256), (11, 7), 158))
    shadow = np.roll(np.roll(clouds, 2, 0), 2, 1)
    out[..., :3] = np.where((shadow > .6)[..., None], out[..., :3] * .74, out[..., :3])
    light = np.clip(-(u * .5 + v * .75) / size + .42 * np.sqrt(np.clip(1 - (u ** 2 + v ** 2) / size ** 2, 0, 1)) + .3, 0, 1)
    out[..., :3] = np.where((clouds > .6)[..., None], 1, out[..., :3])
    night = light < .16
    out[..., :3] *= np.select([night, light < .34, light < .62], (.34, .6, .84), 1.04)[..., None]
    towns = night & (high > .57) & (np.random.default_rng(7).random((n, n)) > .8) & (clouds < .6)
    out[..., :3] = np.where(towns[..., None], np.array((1, .86, .46)), out[..., :3])
    out[..., 3] = inside
    out = np.clip(out, 0, 1)
    r = np.hypot(u, v)
    rim = inside & (r > size - .035)
    out[..., :3] = np.where(rim[..., None], out[..., :3] * .5 + np.array((.55, .8, 1)) * .5 * np.where(night, .6, 1)[..., None], out[..., :3])
    air = np.where(inside, 0, np.clip(1 - (r - size) / .15, 0, 1) * .6)
    return over(out, paint(air, CYAN, 7))


# ---------------------------------------------------------------- 157 the spider in orbit: it measures, then it presses the key

CYAN = ((0, 16, 40, 110, 0), (.14, 26, 62, 150, .55), (.34, 60, 128, 226, .92), (.58, 120, 206, 255, 1), (.8, 206, 244, 255, 1), (1, 255, 255, 255, 1))
ALARM = ((0, 90, 10, 60, 0), (.14, 130, 16, 80, .55), (.36, 214, 34, 116, .95), (.6, 255, 92, 160, 1), (.84, 255, 196, 224, 1), (1, 255, 255, 255, 1))


def kres_miara():
    """The thread it throws: a line with marks like a ruler, every fourth one long."""
    n = 32
    u, v = grid(n)
    a, k = np.abs(u), np.arange(n)[:, None] % 32
    heat = np.where(a < .1, 1, np.where(a < .2, .55, 0))
    marks = ((k % 8 < 2) & (a < .42)) | ((k % 32 < 2) & (a < .85))
    return paint(np.where(marks, .82, np.maximum(heat, .3 * np.clip(1 - a / .5, 0, 1))), CYAN, 8)


def kres_orbita():
    """The way of a satellite: a thin circle with marks and two bodies on it."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    heat = np.where(np.abs(r - .84) < .035, .95, .4 * np.clip(1 - np.abs(r - .84) / .1, 0, 1))
    heat = np.where((np.abs(r - .73) < .05) & ((a * 36) % 1 < .22), .7, heat)
    heat = np.where((np.abs(r - .6) < .02) & ((a * 9) % 1 < .6), .5, heat)
    for k in (.1, .6):
        x, y = .84 * math.cos(TURN * k), .84 * math.sin(TURN * k)
        off = np.hypot(u - x, v - y)
        heat = np.where(off < .1, 1, np.where((off > .1) & (off < .15), .3, heat))
    return paint(heat, CYAN, 9)


def kres_celownik():
    """The sight on the ground: rings, four arms and four corners that close in."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    x, y = np.abs(u), np.abs(v)
    heat = .22 * (r < .82)
    heat = np.where(np.abs(r - .8) < .035, .95, heat)
    heat = np.where((np.abs(r - .69) < .045) & ((a * 48) % 1 < .3), .66, heat)
    heat = np.where((np.abs(r - .42) < .03) & ((a * 4 + .5) % 1 < .72), .9, heat)
    heat = np.where((np.minimum(x, y) < .032) & (r > .2) & (r < .97), .95, heat)
    heat = np.where((r < .09), 1, heat)
    corner = (np.maximum(x, y) < .96) & (np.minimum(x, y) > .66) & ((x > .9) | (y > .9))
    return paint(np.where(corner, 1, heat), ALARM, 9)


def kres_laser(phase=0.0):
    """The beam from orbit, as high as one likes: a white core, hot edges and rings that run down it."""
    w, h = 32, 64
    u, v = plane(w, h)
    a = np.abs(u)
    edge = .62 + .1 * np.sin(v * 9.4 - phase * TURN) * np.sin(v * 3.1 + 2)
    heat = np.where(a < .24, 1, np.where(a < edge * .72, .74, np.where(a < edge, .46, .3 * np.clip(1 - (a - edge) / .3, 0, 1))))
    ring = ((v * 3 - phase) % 1 < .16) & (a < edge + .14)
    return paint(np.where(ring, np.maximum(heat, .84), heat), ALARM, 10)


PROBE = ((244, 196, 92), (255, 236, 170), (62, 108, 226), (132, 190, 255), (232, 236, 250), (150, 156, 186), (255, 92, 160), (52, 44, 110))


def probe():
    """A satellite: a body in gold foil, two wings of blue cells, a dish that looks ahead and a red light."""
    parts = [box((5, 5.4, 5), (11, 10.6, 12), 0), box((5.8, 10.6, 6), (10.2, 11.6, 11), 5), box((5.8, 4.6, 6), (10.2, 5.4, 11), 5), box((4.6, 7.2, 7), (11.4, 8.8, 9), 1),
             box((-1, 7.6, 7.8), (17, 8.4, 9.2), 5)]
    for side in (-1, 1):
        for k in range(2):
            x = 8 + side * (6.6 + 5.4 * k)
            parts += [box((x - 2.5, 7.8, 4), (x + 2.5, 8.3, 13), 2, ("z", side * 8)), box((x - 1.9, 8.2, 4.8), (x - .3, 8.6, 12.2), 3, ("z", side * 8)), box((x + .3, 8.2, 4.8), (x + 1.9, 8.6, 12.2), 3, ("z", side * 8))]
    parts += [box((4.6, 4.6, 3), (11.4, 11.4, 3.8), 4), box((5.8, 5.8, 3.8), (10.2, 10.2, 5), 4), box((7.4, 7.4, .4), (8.6, 8.6, 3), 5), box((7, 7, -.8), (9, 9, .6), 6, glow=True), box((7.6, 11.6, 10), (8.4, 14.6, 10.8), 5), box((7.2, 14.4, 9.6), (8.8, 15.8, 11.2), 6, glow=True)]
    return parts


# ---------------------------------------------------------------- 158 the dragon of the eclipse: black fire with a burning edge

FIRE = ((0, 90, 14, 60, 0), (.14, 150, 30, 60, .6), (.34, 232, 84, 48, .95), (.56, 255, 166, 62, 1), (.78, 255, 226, 132, 1), (1, 255, 255, 240, 1))
# Fire turned inside out: bright at its edge, black at its heart.
BLACKFIRE = ((0, 90, 14, 60, 0), (.1, 170, 36, 60, .7), (.22, 246, 118, 48, 1), (.34, 255, 210, 110, 1), (.44, 255, 248, 214, 1), (.5, 92, 26, 74, 1), (.62, 34, 14, 58, 1), (1, 12, 7, 26, 1))


def kres_dech(phase=0.0):
    """Its breath: darkness that burns at the edge. The mouth is at the bottom of the picture."""
    n = 64
    u, v = grid(n)
    up = (1 - v) / 2
    wide = .12 + .84 * up ** .85
    torn = noise((n, n), (5, 4), 161, (1 - phase) % 1)
    r = np.abs(u) / wide + .42 * (torn - .5) * (.4 + up) + np.where(up > .8, (up - .8) * 2.2, 0)
    heat = np.clip(1.06 - r, 0, 1) * np.clip(up * 14, 0, 1)
    out = paint(heat, BLACKFIRE, 12)
    lanes = soft(np.sin(np.pi * 3 * (u / wide + .3 * np.sin(up * 6 - phase * TURN))), .7, 1) * (heat > .62)
    return over(paint(lanes * .4, MAGENTA, 6), out)


def kres_cien_smoka():
    """Its shadow on the ground, as it flies over: it burns at the edges and strikes on its own."""
    n = 96
    black = (12, 8, 30)
    shape = drawn(n, [
        (black, [(.04, -.22), (.3, -.5), (.58, -.6), (.86, -.34), (.78, -.22), (.8, .06), (.62, 0), (.54, .28), (.38, .14), (.26, .36), (.06, .24)]),
        (black, [(0, -.6), (.12, -.36), (.16, .1), (.09, .4), (0, .5)], "soft"), (black, [(0, -.86), (.13, -.74), (.16, -.6), (.08, -.44), (0, -.42)]),
        (black, [(.1, -.72), (.26, -.86)], (.07, .03)), (black, [(0, .4), (.06, .56), (-.06, .7), (.02, .82)], (.14, .06)), (black, [(0, .7), (.15, .8), (0, .9)]),
    ], mirror=True, light=0, line=None)
    out = window(shape[..., 3] > 0, 163, FIRE, (.96, .7, .46), 4, .16, .8)
    out[..., :3] *= np.where(shrunk(shape[..., 3] > 0, 3), .5, 1)[..., None]
    return out


def kres_zacmienie():
    """The eclipse: a black disc, the crown of light behind it and one bright spot where the sun looks out."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    size = .5
    rays = np.interp(a * 128, np.arange(129), np.append(*(lambda x: (x, x[:1]))(np.random.default_rng(31).random(128) * .5 + .5 * np.abs(np.sin(np.arange(128) / 128 * TURN * 4 + 1)))))
    long = .1 + .42 * rays ** 1.6
    crown = np.where(r > size, np.clip(1 - (r - size) / long, 0, 1) ** .8 * .92, 0)
    crown = np.where((r > size - .01) & (r < size + .05), 1, crown)
    out = paint(crown, FIRE, 11)
    disc = np.zeros((n, n, 4))
    disc[..., :3] = np.where((np.hypot(u + .1, v + .12) < .3)[..., None], np.array((20, 13, 46)), np.array((10, 6, 26))) / 255
    disc[..., 3] = r < size
    out = over(disc, out)
    x, y = size * .72, -size * .72
    heat = sparkle(np.where(np.hypot(u - x, v - y) < .085, 1, 0), u, v, x, y, .4)
    return over(paint(heat, FIRE, 6), out)


def kres_zar(phase=0.0):
    """One tongue of that fire: black inside, gold at the edge."""
    return paint(flame((64, 32), 171, phase, .8), BLACKFIRE, 12)


# ---------------------------------------------------------------- 159 the monolith: slabs that fall without a sound

SLAB = ((30, 27, 52), (44, 40, 76), (20, 18, 38), (62, 56, 108), (168, 132, 255), (232, 214, 255), (24, 21, 44), (90, 80, 150))
SIGNS = ((0, 110, 70, 240, 0), (.2, 110, 70, 240, .5), (.5, 164, 126, 255, .95), (.8, 226, 206, 255, 1), (1, 255, 255, 255, 1))


def sign(heat, u, v, x, y, size, kind):
    """One sign of a writing that nobody can read: dots, rings, arcs and strokes."""
    a, b = (u - x) / size, (v - y) / size
    r = np.hypot(a, b)
    line = lambda d: np.abs(d) < .17
    shape = [line(r - .7), line(r - .7) & (b < .2) | (r < .24), line(np.abs(a) + np.abs(b) - .8), line(np.abs(a) - .5) & (np.abs(b) < .9) | (r < .2),
             line(a - b) & (r < 1) | line(r - .85) & (a > .1), line(b) & (np.abs(a) < .9) | (np.hypot(a, np.abs(b) - .62) < .2), line(np.abs(a) + b * .8) & (np.abs(b) < .9), line(r - .85) & (np.abs(a) > .3) | line(a) & (np.abs(b) < .4)][kind]
    return np.where(shape, 1, heat)


def kres_znaki():
    """The front of a slab: two columns of glowing signs between thin lines."""
    w, h = 32, 80
    v, u = np.mgrid[0:h, 0:w]
    u, v = (u + .5) / w * 2 - 1, ((v + .5) - h / 2) / (w / 2)
    heat, rng = np.zeros((h, w)), random.Random(181)
    for row in range(5):
        for column in (-.42, .42):
            heat = sign(heat, u, v, column, -1.84 + .92 * row, .3, rng.randrange(8))
    glow = np.clip(blur(heat, 1.4) * .7, 0, .5)
    edge = (np.abs(np.abs(u) - .9) < .04) & (np.abs(v) < 2.4) | (np.abs(np.abs(v) - 2.36) < .04) & (np.abs(u) < .92)
    return paint(np.maximum(np.where(edge, .6, 0), np.maximum(heat, glow)), SIGNS, 8)


def slab():
    """A black slab, 9 : 24 : 3, that stands on the ground; its edges are cut and both its faces carry the signs."""
    parts = [box((3.6, 8, 6.5), (12.4, 31.6, 9.5), 0), box((3.2, 8.4, 6.9), (12.8, 31.2, 9.1), 1), box((4, 31.2, 6.9), (12, 32, 9.1), 3)]
    front = sheet_of("t", "z", 4, 12, 9.4, 30.4, 6.4)
    back = sheet_of("t", "z", 4, 12, 9.4, 30.4, 9.6)
    return [*parts, front, back]


def kres_krag_znakow():
    """The circle the stones stand on: signs between two lines, and lines from stone to stone."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u, v)
    heat, rng = .16 * (r < .92), random.Random(188)
    ends = [(math.cos(TURN * k / 7), math.sin(TURN * k / 7)) for k in range(7)]

    def draw(d, at, unit):
        for k in range(7):
            (x0, y0), (x1, y1) = ends[k], ends[(k + 1) % 7]
            d.line([at(x0 * .6, y0 * .6), at(x1 * .6, y1 * .6)], fill=255, width=int(.03 * unit))
            d.line([at(x0 * .6, y0 * .6), at(x0 * .24, y0 * .24)], fill=255, width=int(.022 * unit))
    heat = np.maximum(heat, pen(n, draw) * .55 * (r < .6))
    heat = np.where((np.abs(r - .92) < .03) | (np.abs(r - .62) < .02), .9, heat)
    for k in range(14):
        a = TURN * (k + .5) / 14
        heat = sign(heat, u, v, .77 * math.cos(a), .77 * math.sin(a), .1, rng.randrange(8))
    return paint(heat, SIGNS, 8)


def kres_pustka():
    """What is behind the gate: nothing, and it turns."""
    w, h = 64, 96
    u, v = plane(w, h)
    x, y = u, v * h / w
    r, a = np.hypot(x, y * .8), np.arctan2(y * .8, x)
    ragged = noise((h, w), (12, 8), 191)
    out = window((np.abs(u) < .84 + .12 * ragged) & (np.abs(v) < .9 + .08 * ragged), 193, LILAC, (.9, .5), 2.5, .3, .6)
    arms = soft(np.sin(2 * a + 7 * r ** .7), .15, 1) * np.clip(1.25 - r * .8, 0, 1) * .8
    out = over(paint(np.where(out[..., 3] > .95, arms, 0), LILAC, 8), out)
    hole = np.clip(1 - np.abs(r - .3) / .1, 0, 1) * .95
    out = over(paint(hole, MAGENTA, 8), out)
    out[..., :3] = np.where((r < .26)[..., None], np.array((8, 5, 20)) / 255, out[..., :3])
    return out


# ---------------------------------------------------------------- 160 the ronin: his cuts are phases of the moon

MOON = ((0, 60, 70, 170, 0), (.14, 84, 92, 206, .5), (.32, 140, 150, 246, .9), (.52, 206, 212, 255, 1), (.74, 255, 244, 214, 1), (1, 255, 255, 255, 1))


def kres_sierp():
    """One cut, and it is the young moon: thin, sharp at both ends, with the shadow of the whole moon in its hollow."""
    n = 96
    u, v, along, across, inside = crescent(n, -.84, -.46, .46, .87)
    heat = np.where(inside, .42 + .62 * across ** 1.6, 0)
    heat = np.maximum(heat, np.where(~inside, .55 * np.clip(blur(inside.astype(float), 3) * 1.6, 0, 1), 0))
    dust = np.random.default_rng(197).random((n, n))
    below = (v > -.5) & (v < .5) & (np.abs(u) < .85) & ~inside
    heat = np.where(below & (dust > .975 + .02 * np.clip(v + .4, 0, 1)), .6, heat)
    return paint(heat, MOON, 11)


def moon(n, lit, r=.8, seed=199):
    """The moon with its seas and craters. `lit` says where it is day (in x and y from -1 to 1); the rest is night."""
    u, v = grid(n)
    x, y = u / r, v / r
    d = np.hypot(x, y)
    seas = fbm((n, n), (4, 4), seed)
    out = np.ones((n, n, 4))
    out[..., :3] = np.array(((255, 250, 226), (236, 226, 206), (206, 198, 198)))[np.digitize(seas, (.52, .66))] / 255
    for cx, cy, size in ((-.35, .3, .2), (.4, -.36, .15), (.2, .46, .12), (-.5, -.2, .1), (.62, .16, .1), (-.06, -.6, .12), (.02, .06, .09)):
        off = np.hypot(x - cx, y - cy)
        out[..., :3] = np.where((off < size)[..., None], out[..., :3] * .82, out[..., :3])
        out[..., :3] = np.where(((off > size * .7) & (off < size) & (y > cy))[..., None], 1, out[..., :3])
    out[..., :3] *= np.where(d > .9, .9, 1)[..., None]
    day = lit(x, y)
    out[..., :3] = np.where(day[..., None], out[..., :3], np.array((36, 34, 84)) / 255 * (1 + .5 * (seas - .5))[..., None])
    out[..., 3] = d < 1
    glow = np.where(d < 1, 0, np.clip(blur((day & (d < 1)).astype(float), n / 16) * 1.7, 0, 1) * .62)
    return over(np.clip(out, 0, 1), paint(glow, MOON, 8))


def kres_polowa():
    """The moon with the shadow of the earth on it, the instant before the cut: dark red, a thin rim of light."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u, v)
    out = moon(n, lambda x, y: np.zeros(x.shape, bool), .84)
    out[..., :3] = np.where((r < .84)[..., None], out[..., :3] * np.array((1.15, .62, .8)) * .8, out[..., :3])
    rim = np.where((r > .8) & (r < .84), 1, np.where(r >= .84, .6 * np.clip(1 - (r - .84) / .14, 0, 1), 0))
    return over(paint(rim, MAGENTA, 9), out)


def kres_linia():
    """One line of light, thin at both ends."""
    w, h = 64, 16
    u, v = plane(w, h)
    a = np.abs(v) / np.maximum((1 - np.abs(u) ** 2.4) * .9, 1e-3)
    return paint(np.where(a < .34, 1, np.where(a < 1, .62 * (1 - a) + .1, 0)), MOON, 9)


def quarter(elements, turn=90):
    """The same sheets with the picture on them turned, so that it stays in full light (a turned sheet would not)."""
    return [dict(e, faces={side: dict(f, rotation=turn if k == 0 else (360 - turn) % 360) for side, f in e["faces"].items()}) for k, e in enumerate(elements)]


def half_moon(texture, upper):
    """The upper or the lower half of that picture, as a sheet of its own: so the moon can come apart."""
    sheets = standing(texture, 0, 16, 8, 16, (0, 0, 16, 8), (16, 8, 0, 0)) if upper else standing(texture, 0, 16, 0, 8, (0, 8, 16, 16), (16, 16, 0, 8))
    return sheets, UPRIGHT


# ---------------------------------------------------------------- 161 the charmer of comets: a comet with a braid, and she holds it by that

COMET = ((255, 146, 214), (255, 204, 240), (255, 206, 84), (255, 246, 214), (204, 78, 196), (196, 160, 255), (186, 230, 255), (150, 104, 240))
ICY = ((0, 150, 60, 200, 0), (.16, 176, 74, 214, .5), (.36, 236, 96, 208, .95), (.56, 255, 156, 230, 1), (.74, 255, 212, 244, 1), (.88, 206, 238, 255, 1), (1, 255, 255, 255, 1))
PALE_ROSE, FROST, FROST_DARK = (255, 206, 240), (190, 230, 255), (120, 178, 246)


def plait(way, count, thick, thin=.58):
    """A braid: boxes that lean to one side and to the other by turns, with a gold bow and a tuft of hair at its end.
    `way(t)` gives x, y, z and the heading in degrees at `t` 0..1 along it."""
    parts = []
    for k in range(count):
        t = k / count
        x, y, z, turn = way(t)
        s, side = thick * (1 - (1 - thin) * t), 1 if k % 2 else -1
        a = math.radians(turn)
        x, z = x + math.cos(a) * side * s * .3, z - math.sin(a) * side * s * .3
        parts.append(box((x - s * .42, y - s * .36, z - s * .51), (x + s * .42, y + s * .36, z + s * .51), (0, 1, 0, 1, 7, 1)[k % 6], ("y", turn + side * 27), origin=(x, y, z), glow=True))
    s = thick * thin
    for t, dx, w, h, d, patch, more in ((.965, 0, 1.1, 1.15, .7, 2, 0), (.965, -1.15, 1.3, .5, 1.1, 2, 14), (.965, 1.15, 1.3, .5, 1.1, 2, -14), (.965, 0, .5, 1.4, .5, 3, 0),
                                        (1, 0, .8, .6, 1.1, 0, 0), (1, -.42, .4, .4, .9, 1, 18), (1, .42, .4, .4, .9, 1, -18)):
        x, y, z, turn = way(t)
        parts.append(box((x + (dx - w / 2) * s, y - h * s / 2, z - d * s / 2), (x + (dx + w / 2) * s, y + h * s / 2, z + d * s / 2), patch, ("y", turn + more), origin=(x, y, z), glow=True))
    return parts


def comet_head(z, r, sides):
    """The head as a real ball, for the comet that flies in a circle: hair on top, and the face only on these sides."""
    parts, plain = ball("t", r, (8, 8, z), True, 5.1), {"up": 0, "down": 5}
    for part in parts:
        part["faces"] = {side: what if side in sides else box((0, 0, 0), (1, 1, 1), plain.get(side, 6))["faces"][side] for side, what in part["faces"].items()}
    return parts


def braid():
    """The braid alone, straight behind the comet, almost three blocks long: its thick end is ahead (-z)."""
    return plait(lambda t: (8, 8, -12.4 + 42 * t, 0), 13, 6.8)


def comet():
    """The whole comet, head ahead. The end of its braid, by which one can hold it, is a block and a half behind."""
    return comet_head(-7.4, 8.2, ("east", "west")) + plait(lambda t: (8, 8, 1 + 28.5 * t, 0), 9, 6.4)


def comet_round(r=17.0, over=246):
    """The same comet with its braid bent along a circle. Seen from above it runs to the right, `spin` turns it on its way
    in whatever plane the model lies."""
    def way(t):
        a = math.radians(-24 - over * t)
        return 8 + r * math.sin(a), 8, 8 - r * math.cos(a), 90 - math.degrees(a)
    return comet_head(8 - r, 6.8, ("north", "south")) + plait(way, 20, 5.4)


def spike():
    """A crystal of its ice, as it breaks out of the ground: it stands on the origin and leans ahead."""
    foot = lambda w, low, high, patch: box((8 - w / 2, 8 + low, 8 - w / 2), (8 + w / 2, 8 + high, 8 + w / 2), patch, ("x", -14), origin=(8, 8, 8), glow=True)
    parts = [foot(5.4, 0, 11, 7), foot(4.2, 10, 16, 5), foot(2.6, 15, 20, 1), foot(1.3, 19, 23, 6)]
    return parts + [box((4.2, 8, 7), (7, 14.5, 9.8), 0, ("z", 16), origin=(5.6, 8, 8), glow=True), box((9.4, 8, 6.4), (11.8, 12.6, 8.8), 5, ("z", -18), origin=(10.6, 8, 8), glow=True)]


def comet_face(y=0.0, size=1.0):
    """A ball of ice with a fringe of light. It has one eye wide open and winks with the other, like its mistress."""
    at = lambda points: [(px * size, y + py * size) for px, py in points]
    dot = lambda px, py, rx, ry: (px * size, y + py * size, rx * size, ry * size)
    line = lambda *wide: tuple(w * size for w in wide)
    white = (255, 255, 255)
    return [((116, 168, 246), dot(0, 0, .73, .72)), (FROST, dot(-.03, -.04, .66, .65)),
            ((150, 204, 255), at([(-.6, .18), (-.3, .36), (-.12, .62), (-.42, .5)])), ((150, 204, 255), at([(.34, .46), (.6, .14), (.62, .3), (.44, .52)])), (white, at([(-.5, -.22), (-.34, -.44), (-.28, -.34), (-.42, -.14)])),
            (FROST_DARK, dot(.5, -.22, .08, .07)), (FROST_DARK, dot(-.52, 0, .05, .06)), (FROST_DARK, dot(.2, .52, .07, .05)),
            (COMET[0], at([(-.6, -.32), (-.46, -.6), (0, -.78), (.46, -.6), (.6, -.32), (.4, -.44), (.3, -.3), (.14, -.48), (-.02, -.32), (-.2, -.48), (-.34, -.3), (-.42, -.44)])), (PALE_ROSE, at([(-.36, -.54), (0, -.7), (.3, -.58)]), line(.07, .04)),
            (white, dot(-.27, -.04, .17, .2)), (VIOLET, dot(-.25, -.01, .125, .155)), (INK, dot(-.24, 0, .08, .11)), (white, dot(-.3, -.09, .055, .06)), (white, dot(-.18, .08, .028, .03)),
            (INK, at([(-.46, -.12), (-.36, -.25), (-.2, -.27), (-.1, -.18)]), line(.05, .05)),
            (INK, at([(.12, .02), (.22, -.07), (.34, -.07), (.44, .02)]), line(.065, .065)), (INK, at([(.42, 0), (.52, -.06)]), line(.05, .03)), (INK, at([(.38, -.04), (.45, -.14)]), line(.045, .03)),
            (ROSE, dot(-.5, .2, .12, .07)), (ROSE, dot(.49, .18, .12, .07)),
            ((122, 36, 96), at([(-.2, .21), (.22, .19), (.16, .39), (0, .45), (-.14, .39)]), "soft"), (ROSE, dot(.01, .38, .1, .05)), (white, at([(-.12, .225), (.14, .215), (.11, .27), (-.09, .275)]))]


def kres_kometa_glowa():
    """The head of the comet in a crown of rose flames; the braid behind it is a model of its own."""
    rng = random.Random(267)

    def flames(size, low):
        ends = []
        for k in range(26):
            a, r = TURN * k / 26, size * (rng.uniform(.9, 1) if k % 2 == 0 else low)
            ends.append((math.cos(a) * r, math.sin(a) * r))
        return ends
    out = drawn(64, [(COMET[4], flames(.98, .8), "soft"), (COMET[0], flames(.88, .74), "soft"), (PALE_ROSE, (0, 0, .74, .74)), *comet_face(.02, .94)], glow=((255, 255, 255), COMET[4], COMET[0], PALE_ROSE), light=.16)
    return halo(out, (255, 130, 220), 3, .7)


def kres_rozblysk():
    """Where a comet lands: needles of ice around a white heart, rose at their ends."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    rng = np.random.default_rng(261)
    heat = np.clip(1.12 - r / .3, 0, 1)
    for k in range(13):
        middle, tall = (k + rng.uniform(-.25, .25)) / 13, rng.uniform(.62, .98) if k % 2 else rng.uniform(.42, .6)
        off = np.abs((a - middle + .5) % 1 - .5) * TURN * r
        s = r / tall
        wide = .085 * np.clip(np.minimum(s * 2.6, (1 - s) * 1.6), 0, 1)
        heat = np.where((s < 1) & (off < wide), np.maximum(heat, .9 - .5 * s), heat)
    dust = np.random.default_rng(263).random((n, n))
    return paint(np.where((heat == 0) & (r < .9) & (dust > .972), .7, heat), ICY, 10)


def kres_wieniec():
    """Her mark on the ground: a braid of light that closes to a ring, with a star in every other loop."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    out, best = np.zeros((n, n, 4)), np.full((n, n), -9.0)
    tones = np.array(((255, 146, 214), (255, 212, 242), (176, 112, 246))) / 255
    for k in range(3):
        at = 12 * a + k * TURN / 3
        off, high = np.abs(r - .78 - .105 * np.sin(at)) / .075, np.sin(2 * at + .6)
        here = (off < 1) & (high > best)
        shade = np.where(off > .7, .42, 1 + .22 * (.5 - off))[..., None]
        out[..., :3] = np.where(here[..., None], np.clip(tones[k] * shade, 0, 1), out[..., :3])
        out[..., 3] = np.where(here, 1, out[..., 3])
        best = np.where(here, high, best)
    heat = np.zeros((n, n))
    for k in range(0, 12, 2):
        x, y = .78 * math.cos(TURN * (k + .25) / 12), .78 * math.sin(TURN * (k + .25) / 12)
        heat = sparkle(np.where(np.hypot(u - x, v - y) < .045, 1, heat), u, v, x, y, .17)
    out = over(paint(heat, GOLD, 7), out)
    inside = np.where((out[..., 3] == 0) & (r < .9), .34 * np.clip(1 - np.abs(r - .78) / .34, 0, 1), 0)
    return over(out, paint(inside, MAGENTA, 8))


def kres_kometa_wielka():
    """The first comet of all, grown up and seen from below as it falls, flames of rose light around it and the braid with
    its bow above."""
    w, h = 96, 160
    rose, deep, lilac = COMET[0], COMET[4], COMET[7]
    flames = [(-.9, 1.2), (-.98, .62), (-.86, .7), (-.88, .16), (-.7, .36), (-.66, -.22), (-.47, .06), (-.3, -.42), (0, -.1), (.32, -.36), (.45, .1), (.68, -.16), (.7, .4), (.9, .2), (.86, .74), (.98, .7), (.9, 1.22), (.5, 1.54), (-.5, 1.54)]
    parts = [(deep, flames, "soft"), (rose, [(x * .88, .8 + (y - .8) * .84) for x, y in flames], "soft"), (PALE_ROSE, [(x * .8, .84 + (y - .84) * .64) for x, y in flames], "soft")]
    for k in range(11):  # the braid, from its thin end down to the head
        s, side = .66 + .05 * k, 1 if k % 2 else -1
        parts.append(((lilac, rose, PALE_ROSE, rose)[k % 4], (side * .11 * s, -1.3 + .142 * k, .26 * s, .16 * s, side * -38)))
    parts += [(rose, [(0, -1.36), (-.08, -1.5), (-.13, -1.64)], (.12, .04)), (PALE_ROSE, [(.01, -1.36), (.05, -1.5), (.03, -1.66)], (.12, .04)), (rose, [(.02, -1.36), (.12, -1.46), (.19, -1.58)], (.1, .04)),
              (STAR, [(-.05, -1.34), (-.33, -1.5), (-.36, -1.2)], "soft"), (STAR, [(.05, -1.34), (.33, -1.5), (.36, -1.2)], "soft"), (CREAM, (0, -1.34, .1, .09))]
    return halo(drawn(w, parts + comet_face(.84), h=h, glow=(CREAM, (255, 255, 255), STAR), light=.18), (255, 130, 220), 4, .8)


# ---------------------------------------------------------------- 162 the monk of the nebula: black hands that come out of nowhere

HAND = ((40, 32, 78), (64, 52, 118), (255, 204, 80), (206, 190, 255), (70, 62, 190), (142, 98, 246), (244, 134, 226), (255, 232, 252))
# A nebula, from its thin violet edge over rose to a golden heart.
NEBULA = ((0, 46, 22, 104, 0), (.12, 66, 34, 146, .5), (.3, 122, 62, 220, .92), (.5, 220, 92, 226, 1), (.68, 255, 150, 206, 1), (.84, 255, 214, 160, 1), (.94, 255, 244, 214, 1), (1, 255, 255, 255, 1))


def sleeve(along, start, end, thick):
    """An arm that thins out into light: a gold cuff, blue cloth, then violet and rose, and a few loose crumbs of it.
    `along(a, b, half, patch, off)` makes the box from `a` to `b` on the way of the arm."""
    long, parts = end - start, []
    for a, b, half, patch in ((0, .11, 1.1, 2), (.11, .36, .92, 4), (.36, .58, .76, 5), (.58, .78, .56, 6), (.78, .92, .34, 7)):
        parts.append(along(start + long * a, start + long * b, thick * half, patch, (0, 0)))
    for a, half, patch, off in ((.5, .16, 6, (.86, .5)), (.7, .14, 5, (-.8, .6)), (.82, .12, 6, (.62, -.6)), (.94, .12, 7, (-.4, -.3))):
        parts.append(along(start + long * a, start + long * a + thick * half * 2, thick * half, patch, (off[0] * thick, off[1] * thick)))
    return parts


def fist():
    """A black fist with lilac knuckles that strikes ahead (-z). It hangs on its far end, 18 pixels behind the middle:
    stretched from there it comes out of a portal."""
    parts = [box((1.4, 2.4, -9), (14.6, 13.6, 3), 0, glow=True)]
    for k in range(4):
        x = 8 + (k - 1.5) * 3.35
        parts.append(box((x - 1.5, 2.0, -13), (x + 1.5, 8.2, -7), 1, glow=True))       # the fingers, folded
        parts.append(box((x - 1.35, 8.4, -14.2), (x + 1.35, 13.2, -8), 3, glow=True))  # and the knuckles above them
    parts.append(box((1.6, .6, -14.6), (8.6, 4.4, -10.4), 1, ("z", -12), origin=(5, 2.5, -12), glow=True))  # the thumb across
    parts.append(box((0, 5.2, -7), (2.2, 10.4, 1.5), 1, glow=True))

    def along(a, b, half, patch, off):
        return box((8 + off[0] - half, 8 + off[1] - half, a), (8 + off[0] + half, 8 + off[1] + half, b), patch, glow=True)
    return parts + sleeve(along, 3, 26, 6.4)


def open_hand():
    """A right hand, open, as high as two men: its fingers point up, its palm looks ahead (-z)."""
    parts = [box((1.2, 2, 5.6), (14.8, 14, 10.6), 0, glow=True), box((3.4, 4.4, 5), (12.6, 11.8, 6), 1, glow=True)]
    for k, (x, high, turn) in enumerate(((2.9, 10, 9), (6.3, 13, 3), (9.8, 13.6, -2), (13.2, 11, -8))):
        about = (x, 14, 8)
        parts.append(box((x - 1.55, 13, 6), (x + 1.55, 13 + high, 10), 0, ("z", turn), origin=about, glow=True))
        parts.append(box((x - 1.3, 13 + high * .62, 5.4), (x + 1.3, 13 + high * .95, 6.4), 3, ("z", turn), origin=about, glow=True))   # the tips
        parts.append(box((x - 1.35, 10.6, 10.2), (x + 1.35, 14.6, 11.6), 3, glow=True))                                                # knuckles behind
    parts.append(box((-3.6, 5, 5.4), (0, 14.4, 9.4), 0, ("z", 34), origin=(1.4, 5, 7.4), glow=True))
    parts.append(box((-3.3, 11.6, 4.9), (-.3, 14.2, 5.8), 3, ("z", 34), origin=(1.4, 5, 7.4), glow=True))

    def along(a, b, half, patch, off):
        return box((8 + off[0] - half, 4 - b, 8 + off[1] * .6 - half * .6), (8 + off[0] + half, 4 - a, 8 + off[1] * .6 + half * .6), patch, glow=True)
    return parts + sleeve(along, 1.4, 19.4, 6.4)


def kres_przejscie():
    """His door: a ring of smoke that turns around a hole in space."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    swirl = fbm((n, n), (4, 5), 301)
    turned = (a + .42 * r) % 1
    arms = .5 + .5 * np.sin(TURN * (5 * turned) + 5 * swirl)
    edge = .6 + .07 * np.sin(TURN * 5 * turned + 1.4) + .05 * swirl
    out = window(r < edge, 303, NEBULA, (.95, .72), 0, .7)
    far = .72 + .26 * arms * (.6 + .6 * swirl)
    smoke = np.where((r >= edge - .02) & (r < far), .28 + .62 * np.clip((far - r) / (far - edge + .02), 0, 1) * (.55 + .6 * swirl), 0)
    return over(out, paint(np.clip(smoke, 0, .92), NEBULA, 9))


def kres_nowa_gwiazda():
    """A star an instant after its birth: a white heart in gold, small flames, and a glow of rose dust."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    flames = .5 + .055 * np.sin(9 * a + 1) + .035 * np.sin(14 * a + 2.4) + .02 * np.sin(5 * a)
    heat = np.maximum(.44 * np.clip(1 - (r - flames) / .4, 0, 1) * (.72 + .5 * fbm((n, n), (6, 6), 307)), np.where(r < flames, 1.12 - .66 * (r / flames) ** 1.5, 0))
    for k, tall in ((0, 1.0), (1, .8)):
        c, s = math.cos(k * TURN / 8), math.sin(k * TURN / 8)
        heat = np.maximum(heat, sparkle(np.zeros((n, n)), (u * c + v * s) * 1.0, (v * c - u * s) * 1.0, 0, 0, tall, 1) * np.clip(1.02 - .36 * r, 0, 1))
    return paint(np.clip(heat, 0, 1), NEBULA, 11)


def kres_rozkwit():
    """What becomes of that star: it opens like a flower, eight petals of nebula with stars in them and a clear middle."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    cloud, fine = fbm((n, n), (5, 5), 311), fbm((n, n), (11, 11), 313)
    heat, depth = np.zeros((n, n)), np.zeros((n, n))
    for ring, (count, off, reach, wide, light) in enumerate(((8, 0, .97, .3, .0), (8, .5, .74, .27, .16))):
        which = a * count / TURN + off
        aside = (which - np.round(which)) * TURN / count * r                        # distance from the middle of the nearest petal
        s = r / (reach * (1 + .1 * (cloud - .5)))
        half = wide * np.clip(np.sin(np.pi * np.clip(s, 0, 1) ** 1.25), 0, 1) ** .8 * (.86 + .3 * fine)
        inside = (np.abs(aside) < half) & (s < 1)
        rim = np.clip(1 - (half - np.abs(aside)) / .05, 0, 1)
        vein = np.clip(1 - np.abs(aside) / .02, 0, 1) * np.clip(1 - s, 0, 1)
        body = .26 + light + .34 * (1 - s) + .3 * (cloud - .35) + .22 * rim + .3 * vein
        heat = np.where(inside, np.maximum(body, .2), heat)
    heat = np.maximum(heat, np.where(r < .24, 1.02 - r * 1.5, 0))
    heat = np.where((heat == 0), .3 * np.clip(1 - np.abs(r - .5) / .46, 0, 1) * soft(cloud, .4, .8), heat)
    for k, tall in ((0, .46), (1, .34)):
        c, s = math.cos(k * TURN / 8), math.sin(k * TURN / 8)
        heat = np.maximum(heat, sparkle(np.zeros((n, n)), u * c + v * s, v * c - u * s, 0, 0, tall, 1) * np.clip(1.04 - .5 * r, 0, 1))
    out = spread(paint(np.clip(heat, 0, 1), NEBULA, 12), 317, 90)
    return halo(out, (190, 90, 255), 3, .5)


# ---------------------------------------------------------------- 163 the huntress of quasars: light that set out a million years ago

RAY = ((238, 252, 255), (118, 222, 255), (66, 128, 255), (156, 118, 255), (255, 208, 92), (255, 246, 214))
QUASAR = ((0, 40, 16, 96, 0), (.12, 62, 30, 142, .6), (.28, 104, 66, 226, .95), (.46, 76, 138, 255, 1), (.64, 104, 214, 255, 1), (.82, 206, 248, 255, 1), (1, 255, 255, 255, 1))


def ray_arrow():
    """Her arrow, tip ahead (-z): a crystal of blue light on a white shaft, with four fins."""
    at = lambda z0, z1, half, patch, turn=45: box((8 - half, 8 - half, z0), (8 + half, 8 + half, z1), patch, ("z", turn), glow=True)
    parts = [at(-15, -11.5, .8, 0), at(-11.5, -8, 1.7, 1), at(-8, -3.5, 2.7, 1), at(-3.5, -1, 1.9, 2), at(-1, .6, 2.6, 4, 0), at(.6, 27, .8, 0, 0), at(17.4, 18.8, 1.5, 4, 0)]
    for turn in (45, -45):  # two pairs of fins, longer and lower towards the end
        for z0, z1, reach, thin, patch in ((19.4, 25, 2.6, .36, 1), (22, 28, 4, .28, 2), (25.4, 30.6, 5.2, .2, 3)):
            parts.append(box((8 - reach, 8 - thin, z0), (8 + reach, 8 + thin, z1), patch, ("z", turn), glow=True))
    return parts


def kres_soczewka():
    """A lens of gravity: space is bent around a point, and one star shows in four places on its ring."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    off = np.abs((a / TURN * 4 - .5 + .5) % 1 - .5) * TURN / 4          # how far from the nearest of the four images
    heat = .58 * np.clip(1 - np.abs(r - .78) / .045, 0, 1) ** .5
    heat = np.maximum(heat, .3 * np.clip(1 - np.abs(r - .57) / .035, 0, 1))
    wide = .075 * np.clip(1 - (off / .36) ** 2, 0, 1)
    heat = np.where(np.abs(r - .78) < wide, np.maximum(heat, 1 - .4 * off / .36), heat)
    for k in range(4):
        x, y = .78 * math.cos(TURN * (k + .5) / 4), .78 * math.sin(TURN * (k + .5) / 4)
        heat = sparkle(heat, u, v, x, y, .26)
    out = paint(heat, CYAN, 9)
    return over(out, paint(np.where((heat == 0) & (r < .74), .16 * np.clip((r - .2) / .5, 0, 1), 0), CYAN, 12))


def kres_kwazar():
    """A quasar seen a little from below its edge: a whirl of blue light around a core that outshines whole galaxies."""
    w, h = 128, 64
    u, v = plane(w, h)
    flat_y = v * .5 / .3                                                # the disc is three times as wide as it looks high
    r, a = np.hypot(u, flat_y), np.arctan2(flat_y, u)
    cloud = fbm((h, w), (5, 9), 331)
    arms = .5 + .5 * np.sin(2 * a + 9 * np.log(np.maximum(r, .05)) + 2.2 * cloud)
    disc = np.where(r < .96, (.2 + .62 * arms * (.7 + .5 * cloud)) * np.clip((1 - r) * 2.6, 0, 1) ** .6 + .34 * np.clip(1 - r / .5, 0, 1), 0)
    disc *= np.where(v > 0, 1.12, .84)                                  # the near side is the brighter one
    gap = np.clip(1 - np.abs(r - .5 - .06 * np.sin(2 * a)) / .06, 0, 1)
    disc = np.where(disc > 0, np.maximum(disc * (1 - .72 * gap), .14), 0)
    core = np.hypot(u * 1.0, v * .5 * 1.0)
    heat = np.maximum(disc, 1.25 - core / .15)
    heat = np.maximum(heat, .98 * np.clip(1 - np.abs(u) / .98, 0, 1) ** .5 * (np.abs(v) < .05 * np.clip(1.15 - np.abs(u), 0, 1)))
    out = spread(paint(np.clip(heat, 0, 1), QUASAR, 12), 337, 34)
    return halo(out, (110, 150, 255), 3, .6)


def kres_struga(phase=0.0):
    """A jet of the quasar: thin where it leaves the core, at the top, with knots of light that run down along it."""
    w, h = 32, 96
    u, v = plane(w, h)
    t = (v + 1) / 2
    half = .2 + .62 * t ** .8
    wave = .1 * t * np.sin(TURN * (2.2 * t - phase))
    a = np.abs(u - wave) / half
    knots = .5 + .5 * np.cos(TURN * (3 * t ** .9 - phase))
    heat = np.where(a < 1, .24 + .3 * (1 - a) + .5 * np.clip(1 - a / (.3 + .22 * knots), 0, 1), 0)
    for turn in (0, .5):                                                # two threads that wind around it
        line = .8 * half * np.sin(TURN * (1.6 * t - phase + turn))
        heat = np.where(np.abs(u - wave - line) < .07, np.maximum(heat, .72), heat)
    return paint(np.clip(heat, 0, 1) * np.clip(1.12 - .3 * t, 0, 1) * np.clip((1 - t) * 9, 0, 1) ** .5, QUASAR, 10)


# ---------------------------------------------------------------- 164 the master of the singularity: space is a sheet of paper to him, and he folds it

# From violet dust over embers to white gold: light that something heavy has let go of.
LAST_LIGHT = ((0, 38, 14, 84, 0), (.12, 66, 26, 134, .6), (.28, 138, 52, 190, .95), (.44, 226, 92, 150, 1), (.6, 255, 158, 84, 1), (.76, 255, 214, 108, 1), (.9, 255, 246, 206, 1), (1, 255, 255, 255, 1))


def kres_osobliwosc():
    """The singularity: nothing at all, and around it the thin ring of light that could not get away."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    side = .5 + .5 * np.cos(a - 2.5)                                    # what comes towards us shines brighter
    ring = np.clip(1 - np.abs(r - .6) / (.05 + .045 * side), 0, 1) ** .6 * (.66 + .4 * side)
    second = .5 * np.clip(1 - np.abs(r - .8 - .03 * np.cos(2 * a + 1)) / .035, 0, 1) * (.4 + .6 * (1 - side))
    haze = .3 * np.clip(1 - (r - .6) / .38, 0, 1) * (r > .6)
    out = paint(np.maximum(np.maximum(ring, second), haze), LAST_LIGHT, 11)
    return over(out, tone(r < .62, (5, 2, 14)))


def kres_siatka():
    """Space as a net of lines that lies on the ground, drawn together and sagging where something heavy pulls at it."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u, v)
    pull = 1 + .5 / (r + .12) * np.exp(-2.2 * r)                        # the nearer to the middle, the more of the net has slid in
    x, y = u * pull, v * pull
    step = .29
    near = lambda c: np.abs((c / step + .5) % 1 - .5) * step / pull
    line = np.minimum(near(x), near(y))
    heat = np.where(line < .0125, .84, np.where(line < .03, .34, 0)) * np.clip((1 - r) * 3.4, 0, 1) ** .6
    knots = (near(x) < .024) & (near(y) < .024)
    heat = np.where(knots & (r < .93), np.clip(1.25 - r * .5, 0, 1), heat)
    heat = np.maximum(heat, .3 * np.clip(1 - r / .42, 0, 1) ** .8)
    out = paint(np.where(r < .97, heat, 0), LILAC, 9)
    out[..., 3] *= np.where(heat > .5, 1, .8)
    return over(out, tone(r < .16, (8, 4, 22), .85))


def kres_supernowa():
    """What the point lets go of again: a torn shell of golden light with knots in it, and violet dust running ahead."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    at = lambda table: table[np.clip((r * 95).astype(int), 0, 95), (a * 255).astype(int)]
    rough, threads = at(noise((96, 256), (4, 14), 341)), at(noise((96, 256), (3, 46), 347))
    edge = .76 + .17 * (rough - .45) + .07 * (threads - .5)
    shell = np.clip(1 - np.abs(r - edge) / (.1 + .07 * rough), 0, 1) ** .7
    heat = shell * (.62 + .5 * threads)
    rays = np.clip((threads - .56) * 4, 0, 1) * np.clip(1 - np.abs(r - .5) / .42, 0, 1)
    heat = np.where(r < edge, np.maximum(heat, .3 * rays + .3 * np.clip(1 - r / .7, 0, 1) + .12), heat)
    heat = np.maximum(heat, np.where((r >= edge) & (r < edge + .17), .26 * (1 - (r - edge) / .17) * (.6 + .8 * threads), 0))
    heat = np.maximum(heat, 1.14 - r / .2)
    for k, tall in ((0, .46), (1, .3)):
        c, s = math.cos((k + .3) * TURN / 8), math.sin((k + .3) * TURN / 8)
        heat = sparkle(heat, u * c + v * s, v * c - u * s, 0, 0, tall, .94)
    rng = random.Random(349)
    for _ in range(15):                                                 # knots of light in the shell, and sparks in front of it
        b, far = rng.uniform(0, TURN), rng.uniform(.66, .92)
        heat = sparkle(heat, u, v, far * math.cos(b), far * math.sin(b), rng.uniform(.06, .13))
    return paint(np.where(r < .99, np.clip(heat, 0, 1), 0), LAST_LIGHT, 12)


def kres_arkusz():
    """The upper side of the sheet: space with a net of light on it and a golden edge."""
    n = 64
    out = sky(n, n, 353, .7, 1.2)
    k = np.arange(n)
    for lines, colour, strength in (((k % 16 == 0), (150, 134, 255), .62), (np.isin(k, (1, 62)), (255, 196, 84), .8), (np.isin(k, (0, 63)), (255, 240, 180), 1)):
        mask = (lines[None, :] | lines[:, None])[..., None] * strength
        out[..., :3] = out[..., :3] * (1 - mask) + np.array(colour) / 255 * mask
    return out


def kres_papier():
    """Its back: white paper with a touch of lilac, the creases of older folds and faint notes about the stars."""
    n = 64
    u, v = grid(n)
    tone_ = .95 + .05 * noise((n, n), (6, 6), 359) - .05 * noise((n, n), (20, 20), 361)
    for a, off in ((.0, .0), (TURN / 4, .0), (TURN / 8, .0), (-TURN / 8, .0)):
        d = u * math.cos(a) + v * math.sin(a) - off
        tone_ = np.where((d > 0) & (d < .032), tone_ + .07, np.where((d <= 0) & (d > -.032), tone_ - .15, tone_))
        tone_ = tone_ + np.where(d > 0, .016, -.016)
    out = np.ones((n, n, 4))
    out[..., :3] = np.clip(tone_[..., None], 0, 1.03) * np.array((236, 228, 255)) / 255
    rng = random.Random(367)
    points = [(rng.uniform(-.8, .8), rng.uniform(-.8, .8)) for _ in range(6)]
    heat = np.zeros((n, n))
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        t = np.clip(((u - x0) * (x1 - x0) + (v - y0) * (y1 - y0)) / ((x1 - x0) ** 2 + (y1 - y0) ** 2), 0, 1)
        heat = np.where(np.hypot(u - x0 - t * (x1 - x0), v - y0 - t * (y1 - y0)) < .016, .5, heat)
    for x, y in points:
        heat = np.where(np.hypot(u - x, v - y) < .045, 1, heat)
    ink = np.where(heat > .7, .75, np.where(heat > 0, .4, 0))[..., None]
    out[..., :3] = np.clip(out[..., :3] * (1 - ink) + np.array((142, 104, 226)) / 255 * ink, 0, 1)
    return out


def sheet(x0, x1, z0, z1, uv):
    """A piece of the folding sheet: space above, paper below, a hair apart so that they never mix."""
    return [{"from": [round(x0, 3), y, round(z0, 3)], "to": [round(x1, 3), y, round(z1, 3)], "shade": False, "light_emission": 15, "faces": {side: face(picture, uv)}}
            for y, side, picture in ((8.07, "up", "t"), (7.93, "down", "p"))]


def corner_flap(rows=16, high=23.8, half=16):
    """A corner of the sheet, a triangle in steps with a golden edge. It is hinged on the middle of the model and points
    left (-x), so that `swing` folds it up and over; four of them in a ring with `rot: [90, 0, 0]` close to a tent."""
    parts, step = [], high / rows
    for k in range(rows):
        x1, wide = 8 - k * step, half * (1 - (k + .5) / rows)
        u0, u1, v = (x1 - step + 16) / 24 * 16, (x1 + 16) / 24 * 16, wide / half * 8
        parts += sheet(x1 - step, x1, 8 - wide, 8 + wide, (u0, 8 - v, u1, 8 + v))
        for side in (-1, 1):
            z = 8 + side * wide
            parts.append(box((x1 - step - .1, 7.75, min(z, z - side * 1.1)), (x1 + .1, 8.25, max(z, z - side * 1.1)), 0, glow=True))
    return parts


def halo_ring(r=20.0, sides=24):
    """The golden ring from behind his head, sharp enough to cut: beads by turns light and dark, and prongs outside."""
    parts, long = [], 2 * (r + 1) * math.tan(math.pi / sides)
    for k in range(sides // 2):
        for side in (-1, 1):
            z, a = 8 + side * r, 360 * k / sides
            parts.append(box((8 - long / 2, 7.1, z - .9), (8 + long / 2, 8.9, z + .9), 0 if k % 2 else 6, ("y", a), glow=True))
            if k % 3 == 0:
                z0, z1 = sorted((z + side * .8, z + side * 3.6))
                parts.append(box((7.2, 7.4, z0), (8.8, 8.6, z1), 1, ("y", a), glow=True))
    return parts


# name -> (maker, frames, ticks a frame)
PICTURES = {
    "kres_promien": (kres_promien, 1, 0),
    "kres_mrok": (kres_mrok, 1, 0),
    "kres_rysy": (kres_rysy, 1, 0),
    "kres_zrenica": (kres_zrenica, 1, 0),
    "kres_nic": (kres_nic, 1, 0),
    "kres_wloczka": (kres_wloczka, 1, 0),
    "kres_lapa": (kres_lapa, 1, 0),
    "kres_zuk": (lambda: swatches(BEETLE, glow=(1, 5)), 1, 0),
    "kres_poroze": (kres_poroze, 1, 0),
    "kres_jelen": (kres_jelen, 1, 0),
    "kres_leb": (kres_leb, 1, 0),
    "kres_zuchwa": (kres_zuchwa, 1, 0),
    "kres_ton": (kres_ton, 1, 0),
    "kres_wdech": (kres_wdech, 3, 2),
    "kres_zarlok": (kres_zarlok, 1, 0),
    "kres_pelna": (kres_pelna, 1, 0),
    "kres_buchniecie": (kres_buchniecie, 1, 0),
    "kres_skora_d": (lambda: skin(((206, 200, 226), (228, 224, 244), (170, 162, 204)), 21, 0, 9, 0), 1, 0),
    "kres_skora_e": (lambda: skin(((206, 74, 86), (232, 118, 92), (160, 46, 88), (244, 160, 110)), 27, .12, 3, 4), 1, 0),
    "kres_ciezar": (kres_ciezar, 1, 0),
    "kres_swiat": (kres_swiat, 1, 0),
    "kres_miara": (kres_miara, 1, 0),
    "kres_orbita": (kres_orbita, 1, 0),
    "kres_celownik": (kres_celownik, 1, 0),
    "kres_laser": (kres_laser, 2, 2),
    "kres_sonda": (lambda: swatches(PROBE, glow=(6,)), 1, 0),
    "kres_dech": (kres_dech, 2, 2),
    "kres_cien_smoka": (kres_cien_smoka, 1, 0),
    "kres_zacmienie": (kres_zacmienie, 1, 0),
    "kres_zar": (kres_zar, 2, 3),
    "kres_kamien": (lambda: swatches(SLAB, glow=(4, 5)), 1, 0),
    "kres_znaki": (kres_znaki, 1, 0),
    "kres_krag_znakow": (kres_krag_znakow, 1, 0),
    "kres_pustka": (kres_pustka, 1, 0),
    "kres_sierp": (kres_sierp, 1, 0),
    "kres_faza_1": (lambda: moon(48, lambda x, y: x > .5 * np.sqrt(np.clip(1 - y ** 2, 0, 1))), 1, 0),
    "kres_faza_2": (lambda: moon(48, lambda x, y: x > 0), 1, 0),
    "kres_faza_3": (lambda: moon(48, lambda x, y: x > -.6 * np.sqrt(np.clip(1 - y ** 2, 0, 1))), 1, 0),
    "kres_pelnia": (lambda: moon(96, lambda x, y: x > -2), 1, 0),
    "kres_polowa": (kres_polowa, 1, 0),
    "kres_linia": (kres_linia, 1, 0),
    "kres_pioro": (kres_pioro, 1, 0),
    "kres_ogon": (kres_ogon, 1, 0),
    "kres_tecza": (kres_tecza, 1, 0),
    "kres_luk": (kres_luk, 1, 0),
    "kres_tecza_krag": (kres_tecza_krag, 1, 0),
    "kres_portal": (kres_portal, 1, 0),
    "kres_oko": (kres_oko, 1, 0),
    "kres_podkowa": (kres_podkowa, 1, 0),
    "kres_rog_skora": (lambda: swatches(HORN_SKIN, glow=range(8)), 1, 0),
    "kres_obrecze": (lambda: swatches(RINGS, glow=(1,)), 1, 0),
    "kres_skora_a": (lambda: skin(((255, 150, 206), (255, 240, 248), (236, 96, 176)), 3, .1, 0, 4), 1, 0),
    "kres_skora_b": (lambda: skin(((46, 170, 190), (92, 224, 220), (30, 120, 160)), 8, 0, 6, 0), 1, 0),
    "kres_skora_c": (lambda: skin(((255, 176, 70), (255, 214, 120), (232, 120, 50), (255, 196, 92)), 12, .16, 2, 5), 1, 0),
    "kres_warkocz": (lambda: swatches(COMET, glow=range(8)), 1, 0),
    "kres_rozblysk": (kres_rozblysk, 1, 0),
    "kres_wieniec": (kres_wieniec, 1, 0),
    "kres_kometa_glowa": (kres_kometa_glowa, 1, 0),
    "kres_kometa_wielka": (kres_kometa_wielka, 1, 0),
    "kres_piesc": (lambda: swatches(HAND, glow=range(8)), 1, 0),
    "kres_przejscie": (kres_przejscie, 1, 0),
    "kres_nowa_gwiazda": (kres_nowa_gwiazda, 1, 0),
    "kres_rozkwit": (kres_rozkwit, 1, 0),
    "kres_strzala": (lambda: swatches(RAY, glow=range(8)), 1, 0),
    "kres_soczewka": (kres_soczewka, 1, 0),
    "kres_kwazar": (kres_kwazar, 1, 0),
    "kres_struga": (kres_struga, 2, 2),
    "kres_osobliwosc": (kres_osobliwosc, 1, 0),
    "kres_siatka": (kres_siatka, 1, 0),
    "kres_supernowa": (kres_supernowa, 1, 0),
    "kres_arkusz": (kres_arkusz, 1, 0),
    "kres_papier": (kres_papier, 1, 0),
}


def upright(texture, w, h, foot=8.0, turned=False):
    """A picture `w` x `h` blocks that turns to the viewer (face: upright), its lower edge at `foot`; 8 is the ground."""
    ways = ((0, 0, 16, 16), (16, 16, 0, 0))
    return standing(texture, 8 - 8 * w, 8 + 8 * w, foot, foot + 16 * h, *(reversed(ways) if turned else ways)), UPRIGHT


def models():
    made = {"kres_klebek": ({"t": "kres_wloczka"}, ball())}
    for name in ("kres_nic", "kres_ton", "kres_tecza_krag", "kres_podkowa", "kres_ciezar", "kres_orbita", "kres_celownik", "kres_cien_smoka",
                 "kres_krag_znakow"):
        made[name] = ({"t": name}, flat("t"))
    for name, wide in (("kres_promien", 1), ("kres_wdech", 1), ("kres_tecza", 1), ("kres_miara", 1), ("kres_dech", 1)):
        made[name] = ({"t": name}, crossed("t", wide))
    for name in ("kres_rysy", "kres_poroze", "kres_mrok", "kres_zarlok", "kres_pelna", "kres_buchniecie", "kres_portal", "kres_oko", "kres_swiat", "kres_zacmienie",
                 "kres_sierp", "kres_faza_1", "kres_faza_2", "kres_faza_3", "kres_pelnia", "kres_polowa"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["kres_planetka_a"] = ({"t": "kres_skora_a", "s": "kres_obrecze"}, ball(r=6) + hoop(10, 2.6, .8, 0))
    made["kres_planetka_b"] = ({"t": "kres_skora_b"}, ball(r=6.4))
    made["kres_planetka_c"] = ({"t": "kres_skora_c"}, ball(r=7))
    made["kres_ksiezyc"] = ({"t": "kres_skora_d"}, ball())
    made["kres_czerwona"] = ({"t": "kres_skora_e", "s": "kres_obrecze"}, ball(r=6.4) + hoop(10.4, 2.4, .8, 7))
    made["kres_satelita"] = ({"s": "kres_sonda"}, probe())
    made["kres_celownik_p"] = ({"t": "kres_celownik"}, shining("t"), UPRIGHT)
    made["kres_laser"] = ({"t": "kres_laser"}, *upright("t", .5, 1))
    made["kres_zar"] = ({"t": "kres_zar"}, *upright("t", .5, 1))
    made["kres_plyta"] = ({"s": "kres_kamien", "t": "kres_znaki"}, slab())
    made["kres_pustka"] = ({"t": "kres_pustka"}, *upright("t", 1, 1.5))
    made["kres_sierp_p"] = ({"t": "kres_sierp"}, quarter(shining("t"), 270), UPRIGHT)  # its edge to the right
    made["kres_linia"] = ({"t": "kres_linia"}, *upright("t", 2, .5, 4))
    made["kres_polowa_g"] = ({"t": "kres_polowa"}, *half_moon("t", True))
    made["kres_polowa_d"] = ({"t": "kres_polowa"}, *half_moon("t", False))
    made["kres_pioro"] = ({"t": "kres_pioro"}, *upright("t", .5, 1.5))
    made["kres_pioro_lot"] = ({"t": "kres_pioro"}, crossed("t", .34))
    made["kres_oko_p"] = ({"t": "kres_oko"}, flat("t"))
    made["kres_ogon"] = ({"t": "kres_ogon"}, *upright("t", 1, .75))
    made["kres_luk"] = ({"t": "kres_luk"}, *upright("t", 1, .5))
    made["kres_rog"] = ({"s": "kres_rog_skora"}, horn())
    made["kres_zrenica"] = ({"t": "kres_zrenica"}, *upright("t", 1, 1.5, -4))  # its middle on the origin
    made["kres_lapa"] = ({"t": "kres_lapa"}, *upright("t", 1, 1.667))
    made["kres_zuwaczka_l"] = ({"s": "kres_zuk"}, mandible())
    made["kres_zuwaczka_p"] = ({"s": "kres_zuk"}, mirrored(mandible()))
    made["kres_jelen"] = ({"t": "kres_jelen"}, *upright("t", 1, 1))
    made["kres_leb"] = ({"t": "kres_leb"}, *upright("t", 1, .75))
    made["kres_zuchwa"] = ({"t": "kres_zuchwa"}, *upright("t", 1, .5))
    made["kres_warkocz"] = ({"s": "kres_warkocz"}, braid())
    made["kres_kometa"] = ({"s": "kres_warkocz", "t": "kres_kometa_glowa"}, comet())
    made["kres_kometa_kolem"] = ({"s": "kres_warkocz", "t": "kres_kometa_glowa"}, comet_round())
    made["kres_sopel"] = ({"s": "kres_warkocz"}, spike())
    made["kres_kometa_glowa"] = ({"t": "kres_kometa_glowa"}, shining("t"), UPRIGHT)
    made["kres_rozblysk"] = ({"t": "kres_rozblysk"}, shining("t"), UPRIGHT)
    made["kres_wieniec"] = ({"t": "kres_wieniec"}, flat("t"))
    made["kres_kometa_wielka"] = ({"t": "kres_kometa_wielka"}, *upright("t", 1, 1.667))
    made["kres_piesc"] = ({"s": "kres_piesc"}, fist())
    made["kres_dlon_p"] = ({"s": "kres_piesc"}, open_hand())
    made["kres_dlon_l"] = ({"s": "kres_piesc"}, mirrored(open_hand()))
    for name in ("kres_przejscie", "kres_nowa_gwiazda", "kres_rozkwit"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    for name in ("kres_przejscie", "kres_rozkwit", "kres_soczewka"):  # the same, flat on the ground
        made[name + "_p"] = ({"t": name}, flat("t"))
    for name in ("kres_osobliwosc", "kres_supernowa"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["kres_siatka"] = ({"t": "kres_siatka"}, flat("t"))
    made["kres_arkusz"] = ({"t": "kres_arkusz", "p": "kres_papier"}, sheet(-8, 24, -8, 24, (0, 0, 16, 16)))
    made["kres_klapa"] = ({"t": "kres_arkusz", "p": "kres_papier", "s": "kres_obrecze"}, corner_flap())
    made["kres_aureola"] = ({"s": "kres_obrecze"}, halo_ring())
    made["kres_strzala"] = ({"s": "kres_strzala"}, ray_arrow())
    made["kres_soczewka"] = ({"t": "kres_soczewka"}, shining("t"), UPRIGHT)
    made["kres_kwazar"] = ({"t": "kres_kwazar"}, *upright("t", 2, 1, 0))  # its middle on the origin
    made["kres_struga_d"] = ({"t": "kres_struga"}, *upright("t", .5, 1.5, -16))  # down from the origin, and up from it
    made["kres_struga_g"] = ({"t": "kres_struga"}, *upright("t", .5, 1.5, 8, True))
    return made
