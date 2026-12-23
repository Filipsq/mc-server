"""Shapes of the fifteen companions of the deep sea. See `legendy_companion_attacks.py`.

Turquoise water, coral, pearl and gold. Whatever is hard (shells, corals, the anchor, the shark) is made of boxes in the
colours of `glebiny_rafa` and `glebiny_wrak`; water, glass and jelly are pictures.
"""

import math
import random

import numpy as np

from legendy_attack_kit import (TURN, UPRIGHT, alongside, blur, box, crossed, drawn, flat, grid, halo, mirrored, noise, over, paint,
                                plane, resized, sheet_of, shining, soft, spline, standing, strip, swatches, swath, swept, tilted)

# From the faint outer edge to the bright heart: water of the lagoon, light in coral, foam, mother of pearl, old gold.
LAGOON = ((0, 0, 58, 92, 0), (.14, 0, 92, 124, .5), (.34, 6, 146, 170, .84), (.56, 36, 204, 206, .93), (.78, 138, 244, 232, .98), (.9, 222, 255, 248, 1), (1, 255, 255, 255, 1))
ROSY = ((0, 118, 18, 82, 0), (.14, 158, 34, 104, .5), (.34, 226, 74, 138, .88), (.56, 255, 130, 176, .96), (.78, 255, 198, 214, 1), (1, 255, 252, 250, 1))
FOAM = ((0, 120, 196, 226, 0), (.2, 146, 214, 238, .55), (.45, 188, 234, 248, .85), (.7, 228, 250, 255, 1), (1, 255, 255, 255, 1))
NACRE = ((0, 108, 88, 152, 0), (.2, 146, 126, 190, .6), (.45, 208, 188, 226, .95), (.7, 246, 228, 240, 1), (.88, 255, 247, 243, 1), (1, 255, 255, 255, 1))
BRASS = ((0, 120, 66, 6, 0), (.14, 150, 86, 10, .6), (.38, 214, 140, 26, .95), (.64, 252, 200, 64, 1), (.86, 255, 238, 150, 1), (1, 255, 253, 230, 1))

CORAL, ROSE, WINE, CREAM, LILAC, GOLD, TURQ, AQUA, TEAL, NAVY, SAND, ORANGE, VIOLET, YELLOW, LIGHT, INK = range(16)
REEF = ((236, 88, 104), (255, 146, 150), (170, 48, 84), (252, 240, 226), (216, 190, 222), (240, 184, 66), (48, 200, 196), (150, 246, 234),
        (16, 128, 142), (24, 50, 100), (234, 206, 148), (252, 136, 58), (148, 92, 204), (254, 220, 92), (255, 255, 255), (18, 22, 42))


STEEL, SHINE, IRON, RUST, WOOD, PLANK, TAR, SAIL, ALGA, SHARK, SHARK_D, BELLY, GUM, TOOTH, LAVA, FIRE = range(16)
WRECK = ((104, 124, 150), (166, 188, 210), (62, 76, 104), (176, 98, 60), (124, 84, 56), (164, 118, 76), (78, 52, 40), (224, 214, 190),
         (78, 148, 96), (88, 118, 148), (56, 80, 110), (232, 238, 238), (196, 60, 74), (255, 253, 242), (255, 128, 30), (255, 226, 100))


# ---------------------------------------------------------------- pearls, the same for all of them

def pearl(n, seed=3, swirl=.5):
    """A pearl: lit from the top left, pink and sea green where its skin bends the light."""
    u, v = grid(n)
    x, y = u / .9, v / .9
    r = np.hypot(x, y)
    z = np.sqrt(np.clip(1 - r * r, 0, 1))
    light = np.clip(-.46 * x - .62 * y + .64 * z, 0, 1)
    wave = noise((n, n), (4, 4), seed) - .5
    band = np.round((light + swirl * .28 * np.sin(7 * (x * .5 + y) + 5 * wave)) * 6) / 6
    out = np.zeros((n, n, 4))
    at = (0, .3, .6, .85, 1)
    for i, line in enumerate(((146, 208, 240, 255, 255), (122, 180, 220, 248, 255), (184, 212, 230, 248, 255))):
        out[..., i] = np.interp(np.clip(band, 0, 1), at, line) / 255
    sea = soft(.62 * x + .5 * y, .38, .74) * (r < .93)
    out[..., :3] = out[..., :3] * (1 - .55 * sea[..., None]) + np.array((130, 236, 226)) / 255 * .55 * sea[..., None]
    spot = np.hypot((x + .36) * 1.1, y + .44) < .17
    out[spot, :3] = 1
    out[r >= .93, :3] = np.array((98, 74, 134)) / 255
    out[..., 3] = r < 1
    return out


def glebiny_perla():
    return pearl(48)


# ---------------------------------------------------------------- 60 the otter: shells

def fan(ribs, wide, segments, hinge, glow=False):
    """The ribs of a shell that spreads to the right (+x) from its hinge. Every segment is (from, to, half its width,
    low, high, colour of every rib in turn); lengths shrink a little towards the sides."""
    parts = []
    for k in range(ribs):
        angle = -wide + 2 * wide * k / (ribs - 1)
        short = 1 - .13 * abs(angle) / wide
        for a, b, half, low, high, colours in segments:
            lift = .04 * (k % 2)
            parts.append(box((hinge[0] + a * short, low + lift, hinge[2] - half), (hinge[0] + b * short, high + lift, hinge[2] + half), colours[k % len(colours)],
                             turn=("y", round(angle, 2)), glow=glow, origin=hinge))
    return parts


def shell():
    """A scallop to throw; its hinge is behind, its fan ahead."""
    hinge = (8, 8, 13.6)
    parts = [box((5.4, 6.8, 11.8), (10.6, 9.6, 14.4), GOLD), box((6.6, 7.4, 14), (9.4, 9.2, 15.2), SAND)]
    for k in range(7):
        angle = -66 + 22 * k
        long = 12.6 - .022 * abs(angle)
        light, dark = (CREAM, SAND) if k % 2 else (CORAL, WINE)
        parts += [box((6.9, 7.2 + .05 * (k % 2), 13 - long * .62), (9.1, 10.2 + .05 * (k % 2), 13), ROSE if light == CORAL else light, ("y", angle), origin=hinge),
                  box((6.2, 7 + .05 * (k % 2), 13 - long), (9.8, 9.5 + .05 * (k % 2), 13 - long * .55), light, ("y", angle), origin=hinge),
                  box((6.8, 7.1, 12.4 - long), (9.2, 8.7, 13.2 - long), dark, ("y", angle), origin=hinge)]
    return parts


HINGE = (-12, 8, 8)


def clam_lid():
    """The upper half of the giant shell, closed: a dome of ribs that opens around its hinge on the left. Mother of pearl
    shines inside."""
    outside = fan(9, 74, ((3, 12, 2.6, 9, 18, (ROSE, CORAL)), (10, 23, 4, 9.2, 24, (ROSE, CORAL)), (21.5, 33, 5.4, 9, 19.6, (ROSE, CORAL)), (32, 37.4, 4.6, 7.4, 13.4, (CREAM, SAND))), HINGE)
    inside = fan(9, 74, ((4, 13, 2.6, 8.4, 9, (LILAC,)), (12, 24, 4.2, 8.5, 9.1, (CREAM, LILAC)), (22.6, 32.4, 5.5, 8.3, 8.9, (LILAC, CREAM))), HINGE, glow=True)
    return outside + inside + [box((-15, 7, 2), (-9, 13.4, 14), GOLD), box((-14.4, 8, .4), (-10, 11, 15.6), SAND)]


def clam_bowl():
    """The lower half: mother of pearl to look into, with lips of coral around it."""
    inside = fan(9, 74, ((3, 14, 2.6, 4.6, 6, (LILAC,)), (12.6, 25, 4.2, 3, 4.4, (CREAM, LILAC)), (24, 33, 5.6, 4, 5.6, (LILAC, CREAM))), HINGE)
    lips = fan(9, 74, ((31.6, 37.4, 5.2, 2.6, 8.4, (CORAL, ROSE)), (36.6, 39.4, 3.9, 3.4, 9.6, (CREAM, SAND)), (13, 33, 4.4, .6, 3, (WINE,))), HINGE)
    return inside + lips + [box((-15, 3.4, 2), (-9, 8, 14), GOLD)]


# ---------------------------------------------------------------- 61 the dragonfly: glass wings

def iridescent(t, glow=0.0):
    """Colours that glass wings take on where they bend the light; `t` runs through them."""
    stops = np.array(((64, 226, 222), (120, 246, 214), (246, 240, 170), (255, 176, 196), (206, 150, 250), (104, 176, 255), (64, 226, 222))) / 255
    t = np.mod(t, 1) * (len(stops) - 1)
    k = np.minimum(t.astype(int), len(stops) - 2)
    f = (t - k)[..., None]
    rgb = stops[k] * (1 - f) + stops[k + 1] * f
    return rgb * (1 - glow) + glow


def wing_glass(u, v, x, y, angle, long, wide, seed):
    """One wing of glass from (x, y): straight in front, round behind, with veins. Returns colour, alpha."""
    c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
    t, side = ((u - x) * c + (v - y) * s) / long, (-(u - x) * s + (v - y) * c) / wide
    if math.cos(math.radians(angle)) < 0:
        side = -side
    lead = -.42 * np.sin(np.pi * np.clip(t, 0, 1) ** .55) ** .5
    trail = .6 * np.sin(np.pi * np.clip(t, 0, 1) ** 1.25) ** .62
    inside = (t > 0) & (t < 1) & (side > lead) & (side < trail)
    across = (side - lead) / np.maximum(trail - lead, 1e-3)
    rng = np.random.default_rng(seed)
    rows = 5
    row = np.clip((across * rows).astype(int), 0, rows - 1)
    step = rng.uniform(.055, .1, rows)[row]
    cell = np.mod(t + rng.random(rows)[row] * .1, step) / step
    vein = (np.abs(across * rows - np.round(across * rows)) < .13) | (cell < .14)
    edge = inside & ((across < .09) | (across > .93) | (t > .965))
    tile = np.random.default_rng(seed + 9).random((rows, 40))[row, np.clip((t / step).astype(int), 0, 39)]
    rgb = iridescent(t * .8 + across * .35 + .16 * tile + seed * .13)
    alpha = np.where(inside, .5 + .28 * tile, 0)
    rgb = np.where((inside & vein)[..., None], .35 * rgb + .65, rgb)
    alpha = np.where(inside & vein, .92, alpha)
    rgb = np.where(edge[..., None], np.array((236, 255, 252)) / 255, rgb)
    alpha = np.where(edge, 1, alpha)
    mark = inside & (t > .8) & (t < .9) & (across < .3)  # the dark spot every dragonfly has on its wings
    rgb = np.where(mark[..., None], np.array((255, 122, 150)) / 255, rgb)
    return np.concatenate([rgb, np.where(mark, 1, alpha)[..., None]], axis=-1)


def glebiny_iks():
    """An X of four glass wings that hangs in the air."""
    n = 128
    u, v = grid(n)
    out = np.zeros((n, n, 4))
    for angle, seed in ((-42, 1), (222, 2), (42, 3), (138, 4)):
        out = over(wing_glass(u, v, 0, 0, angle, 1.27, .5, seed), out)
    r = np.hypot(u, v)
    heart = paint(np.clip(1.3 - np.abs(u) / .2 - np.abs(v) / .2, 0, 1), LAGOON)
    return halo(over(heart, np.where((r < .02)[..., None], 1, out)), (120, 240, 232), 5, .5)


def broken(pixels, pieces, seed, away):
    """The same picture in splinters that have begun to fly apart."""
    n = pixels.shape[0]
    u, v = grid(n)
    rng = np.random.default_rng(seed)
    points = rng.uniform(-1, 1, (pieces, 2)) * .95
    out = np.zeros_like(pixels)
    for k, (px, py) in enumerate(points):
        far = math.hypot(px, py)
        dx, dy = px * away * rng.uniform(.6, 1.3) + rng.uniform(-.03, .03), py * away * rng.uniform(.6, 1.3) + rng.uniform(-.03, .03)
        x, y = u - dx, v - dy
        near = np.stack([np.hypot(x - a, y - b) for a, b in points])
        order = np.sort(near, axis=0)
        mine = (near.argmin(axis=0) == k) & (order[1] - order[0] > .02) & (np.abs(x) < 1) & (np.abs(y) < 1)
        i, j = np.clip(((y + 1) / 2 * n).astype(int), 0, n - 1), np.clip(((x + 1) / 2 * n).astype(int), 0, n - 1)
        out = np.where((mine & (pixels[i, j, 3] > .3))[..., None], pixels[i, j] * (1, 1, 1, 1 - .2 * far), out)
    return out


def glebiny_iks_pek():
    return broken(glebiny_iks(), 64, 5, .16)


def glebiny_igla():
    """A drop drawn out into a needle; its point is at the top."""
    w, h = 16, 48
    u, v = plane(w, h)
    up = (1 - v) / 2
    wide = np.where(up < .3, .9 * np.sqrt(np.clip(1 - ((.3 - up) / .3) ** 2, 0, 1)), .9 * np.clip((1 - up) / .7, 0, 1) ** 1.1)
    heat = np.where(np.abs(u) < wide, .5 + .3 * soft(-u, -.4, .7) + .2 * up, 0)
    heat = np.where((np.abs(u + .3) < .2) & (np.abs(up - .3) < .1), 1, heat)
    return paint(heat, LAGOON)


def glebiny_smuga():
    """The way of its flight: strokes of glass that thin out behind; its front is at the top."""
    w, h = 48, 96
    u, v = plane(w, h)
    up = (1 - v) / 2
    rng = random.Random(6)
    out = np.zeros((h, w, 4))
    for k in range(7):
        x, low, high, wide = -.78 + k * .26, rng.uniform(0, .4), rng.uniform(.8, 1), rng.uniform(.08, .15)
        s = (up - low) / (high - low)
        on = (s > 0) & (s < 1) & (np.abs(u - x) < wide * np.clip(np.minimum(s * 1.25, (1 - s) * 5), 0, 1) ** .7)
        out[on, :3] = iridescent(up * .7 + k * .17, .25)[on]
        out[on, 3] = np.clip(.2 + .8 * s[on], 0, 1)
    return out


def glebiny_ciecie():
    """The cut of a glass wing: a long bright edge with the veins of the wing behind it."""
    w, h = 128, 32
    u, v = plane(w, h)
    bend = v + .5 - .55 * (1 - u * u)
    wide = .62 * np.clip(1 - np.abs(u) ** 2.2, 0, 1) ** .8
    across = bend / np.maximum(wide, 1e-3)
    inside = (across > 0) & (across < 1) & (np.abs(u) < .99)
    vein = (np.mod(u * 9 + across * 1.2, 1) < .12) | (np.abs(across - .5) < .06)
    rgb = iridescent(.5 + .5 * u + .3 * across)
    alpha = np.where(inside, np.clip(.82 - .75 * across, .12, 1), 0)
    out = np.concatenate([np.where((inside & vein)[..., None], .3 * rgb + .7, rgb), np.where(inside & vein, np.maximum(alpha, .6), alpha)[..., None]], axis=-1)
    edge = np.abs(bend + .02) < .16 * np.clip(1 - np.abs(u) ** 2.2, 0, 1) ** .7 + .01
    out[edge & (np.abs(u) < .985)] = (1, 1, 1, 1)
    return out


def glebiny_szklo():
    """A splinter of her wings."""
    n = 32
    u, v = grid(n)
    inside = (v > -.95 + 1.1 * np.abs(u + .1)) & (v < .9 - .9 * np.abs(u - .35)) & (np.abs(u) < .8)
    rgb = iridescent(.2 + .3 * u + .35 * v)
    seam = np.abs(u * .7 - v * .4) < .07
    inner = blur(inside.astype(float), 1.4) > .8
    out = np.concatenate([np.where((seam | ~inner)[..., None], .2 * rgb + .8, rgb), np.where(inside, np.where(seam | ~inner, 1, .75), 0)[..., None]], axis=-1)
    return out


# ---------------------------------------------------------------- 62 the sea horse: a tournament

def glebiny_konik():
    """A sea horse of a merry-go-round, its head to the right, on its golden pole."""
    body, dark, belly, crest, gold = (30, 164, 172), (14, 104, 124), (248, 226, 150), (240, 84, 96), (250, 200, 80)
    return drawn(64, [
        (gold, [(-.06, -1), (-.06, 1)], .1), ((214, 150, 40), [(-.09, -.96), (-.03, -.86)], .05), ((214, 150, 40), [(-.09, .9), (-.03, 1)], .05),
        (crest, [(-.1, -.86), (-.42, -.62), (-.34, -.5), (-.62, -.3), (-.46, -.18), (-.66, .08), (-.44, .2), (-.24, .3), (-.1, -.2)]),
        (dark, [(-.2, .3), (-.2, .62), (.02, .86), (.34, .8), (.4, .56), (.22, .46), (.14, .6)], (.3, .1)),
        (body, [(.06, -.5), (-.2, -.2), (-.26, .14), (-.18, .44)], (.4, .36)),
        (belly, [(.16, -.3), (-.02, -.02), (-.02, .3), (-.08, .5)], (.18, .12)),
        (body, [(-.18, -.72), (.06, -.92), (.34, -.8), (.42, -.56), (.2, -.36), (-.1, -.4)], "soft"),
        (body, [(.3, -.62), (.6, -.52), (.8, -.46)], (.24, .16)), (crest, (.84, -.45, .09, .12)),
        (gold, [(.4, -.8), (.46, -.42)], .06), (gold, [(.42, -.52), (.02, -.28), (-.26, -.12)], .05),
        (crest, [(-.42, .02), (-.04, -.1), (.02, .1), (-.4, .22)], "soft"), (gold, [(-.4, .22), (.02, .11)], .06),
        ((255, 255, 255), (.18, -.66, .11, .12)), ((20, 24, 44), (.21, -.65, .07, .09)), ((255, 255, 255), (.18, -.7, .03, .03)),
        (gold, [(-.16, -.8), (-.12, -1), (.02, -.88), (.1, -1), (.18, -.86), (.3, -.96), (.28, -.76)])], glow=())


def lance():
    """The lance of the tournament: twisted coral on a golden guard, its point ahead, a small flag on it."""
    parts = [box((6.8, 6.8, 20), (9.2, 9.2, 31), WINE), box((6, 6, 29.6), (10, 10, 32), GOLD), box((3, 3, 19), (13, 13, 21), GOLD), box((4.2, 4.2, 17), (11.8, 11.8, 19.4), YELLOW),
             box((5, 5, 15), (11, 11, 17.4), GOLD)]
    for k in range(9):
        z, half = 15.4 - 3.1 * k, 2.7 - .23 * k
        parts.append(box((8 - half, 8 - half, z - 3.1), (8 + half, 8 + half, z), CREAM if k % 2 else CORAL, ("z", 20 * k)))
    parts += [box((7.4, 7.4, -15.6), (8.6, 8.6, -12.4), LIGHT, glow=True)]
    for k in range(5):  # the flag, forked at its end
        parts.append(box((7.8, 8.6 + 2.5 * k, -7.4 + .5 * k), (8.3, 11.2 + 2.5 * k, -.2 - .3 * k), TURQ if k % 2 else AQUA))
    return parts


def chip():
    """A broken piece of coral."""
    return [box((6, 5.5, 4.5), (10, 9.5, 11), CORAL), box((6.6, 6.2, 11), (9.2, 8.8, 13), CREAM), box((9, 8.4, 5.6), (12.4, 11, 8), ROSE, ("z", 24)), box((6.6, 6.2, 3), (9.2, 8.8, 4.5), CREAM)]


def canopy():
    """The roof of the merry-go-round: a striped tent with a golden ball; it hangs over the middle of the model."""
    parts = []
    for tier, (low, high, reach) in enumerate(((4, 7.4, 23), (7, 11, 16.6), (10.6, 15, 10.4), (14.6, 19, 5.2))):
        for k in range(12):
            half = reach * math.tan(math.pi / 12) + .15
            lift = .06 * (k % 2)
            parts.append(box((8 - half, low + lift, 8 - reach), (8 + half, high + lift, 8), (CREAM, CORAL)[k % 2], ("y", 30 * k)))
    for k in range(12):  # what hangs from its rim
        half = 23 * math.tan(math.pi / 12) - .5
        parts.append(box((8 - half, 1.4, -14.8), (8 + half, 4, -13.8), (TURQ, GOLD)[k % 2], ("y", 30 * k)))
    return parts + [box((6, 19, 6), (10, 23, 10), GOLD), box((7, 23, 7), (9, 26, 9), YELLOW)]


def coral_crown():
    """A crown: a band of gold with pearls, and points of branching coral."""
    parts = []
    for k in range(8):
        a = 45 * k
        parts += [box((4.4, 8, -.6), (11.6, 11.4, 1.2), GOLD, ("y", a)), box((4.6, 8.4, -.9), (11.4, 9.2, -.6), YELLOW, ("y", a)), box((7, 8.7, -1.5), (9, 10.7, -.5), CREAM, ("y", a))]
        tall = 21 if k % 2 == 0 else 17
        parts += [box((7.1, 11.4, -.4), (8.9, tall, 1), CORAL, ("y", a)), box((7.3, tall, -.2), (8.7, tall + 1.6, .8), CREAM, ("y", a)),
                  box((5.2, tall - 6, -.2), (7.2, tall - 4.6, .8), CORAL, ("y", a)), box((4.6, tall - 6, -.1), (6, tall - 1.8, .8), ROSE, ("y", a)),
                  box((8.8, tall - 4, -.2), (10.6, tall - 2.8, .8), CORAL, ("y", a)), box((9.8, tall - 4, -.1), (11.2, tall - .4, .8), ROSE, ("y", a))]
    return parts


def glebiny_traba(phase=0.0):
    """A waterspout, its foot at the bottom: bands of water that wind upwards, foam where they turn."""
    w, h = 64, 96
    u, v = plane(w, h)
    up = (1 - v) / 2
    sway = .1 * np.sin(up * 6 + phase * TURN)
    wide = .2 + .16 * np.clip(1 - up / .1, 0, 1) + .56 * up ** 1.3
    x = (u - sway * up) / wide
    inside = np.abs(x) < 1
    around = np.arcsin(np.clip(x, -1, 1))
    lane = np.mod(up * 3.4 - phase + around / TURN * .9, 1)
    heat = np.where(inside, .22 + .34 * lane + .14 * np.sqrt(np.clip(1 - x * x, 0, 1)), 0)
    foam = np.where(inside, soft(lane, .72, .9) * (.62 + .38 * noise((h, w), (20, 9), 7, phase)), 0)
    foam = np.maximum(foam, np.where(inside & (np.abs(x) > .9), .7, 0))
    drops = (np.abs(x) > 1.06) & (np.abs(x) < 1.5) & (noise((h, w), (26, 15), 4, phase) > .84)
    foam = np.maximum(foam, np.where(drops, .8, 0))
    return over(paint(foam, FOAM, 5), paint(heat, LAGOON, 9))


# ---------------------------------------------------------------- bubbles, for the fox, the crab and the siren

def bubble(n):
    """A soap bubble: hardly there in the middle, a rainbow at the rim, two windows of light."""
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    film = iridescent(a / TURN + .35 * r + .06 * np.sin(5 * a), .12)
    alpha = np.where(r < .95, .12 + .3 * soft(r, .5, .86) + .45 * soft(r, .8, .93), 0)
    out = np.concatenate([film, (np.round(alpha * 8) / 8)[..., None]], axis=-1)
    out[(r > .87) & (r < .95)] = (.9, 1, 1, .95)
    window = (r > .5) & (r < .74) & (np.abs(a + 2.35) < .42)
    out[window] = (1, 1, 1, .95)
    out[np.hypot(u + .2, v + .68) < .06] = (1, 1, 1, .95)
    out[(r > .62) & (r < .72) & (np.abs(a - .8) < .5)] = (1, 1, 1, .55)
    return out


def glebiny_banka():
    return bubble(64)


def glebiny_banka_p():
    """The same bubble a moment after it burst."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    film = iridescent(a / TURN * 2 + .35 * r, .3)
    piece = np.mod(a * 9 / TURN + .15 * np.sin(4 * a), 1)
    shred = (np.abs(r - .74 - .1 * np.sin(5 * a)) < .1 * np.sin(np.pi * piece) ** .8 - .02) & (piece > .12) & (piece < .82)
    out = np.concatenate([film, (shred * .92)[..., None]], axis=-1)
    for k in range(14):
        x, y = (.55 + .4 * (k % 3) / 2) * math.cos(k * 2.4), (.55 + .4 * (k % 3) / 2) * math.sin(k * 2.4)
        out[np.hypot(u - x, v - y) < .035 + .02 * (k % 2)] = (.92, 1, 1, 1)
    return out


# ---------------------------------------------------------------- 63 the jelly: a bell of jelly to walk into

# The bell from its crown to its rim and on to the ends of its tentacles: (distance from the middle, height), in pixels.
BELL = ((0, 28), (9, 26.4), (16, 22), (21, 14.6), (23.4, 6), (24, 0), (21.5, -7), (20.5, -15.5))
GORE = 24 * math.tan(math.pi / 8)


def bell_way():
    """How far down the unrolled bell every point of `BELL` lies, 0..1."""
    steps = [math.dist(a, b) for a, b in zip(BELL, BELL[1:])]
    return [sum(steps[:k]) / sum(steps) for k in range(len(BELL))]


def bell():
    """Four of the eight sides of the bell; the other four are the same model turned by 45 degrees."""
    way, parts = bell_way(), []
    for (r0, y0), (r1, y1), v0, v1 in zip(BELL, BELL[1:], way, way[1:]):
        long, r, y = math.dist((r0, y0), (r1, y1)), (r0 + r1) / 2, (y0 + y1) / 2
        lean = math.degrees(math.atan2(r1 - r0, y0 - y1))
        uv = (0, 16 * v0, 16, 16 * v1)
        for side in range(4):
            axis, sign = ("z", -1 if side == 0 else 1) if side < 2 else ("x", -1 if side == 2 else 1)
            at = 8 + sign * r
            middle = (8, y, at) if axis == "z" else (at, y, 8)
            parts.append(sheet_of("t", axis, 8 - GORE, 8 + GORE, y - long / 2, y + long / 2, at=at, uv=uv,
                                  turn=("x", round(-sign * lean, 2)) if axis == "z" else ("z", round(sign * lean, 2)), origin=middle))
    return parts


def glebiny_klosz():
    """One side of the bell, unrolled: jelly with light in it, a frilled rim, tentacles."""
    w, h = 48, 128
    u, v = plane(w, h)
    down = (v + 1) / 2
    way = np.array(bell_way())
    reach = np.interp(down, way, [max(r, .6) / 24 for r, _ in BELL])
    rim = way[5]
    x = u / reach
    skin = (np.abs(x) < 1.02) & (down < rim)
    t = down / rim
    out = np.zeros((h, w, 4))
    rosy = np.array(((255, 214, 232), (255, 164, 206), (255, 138, 192), (255, 118, 182))) / 255
    tone_at = np.clip(np.round((t + .05 * np.sin(9 * x)) * 7) / 7, 0, 1)
    for i in range(3):
        out[..., i] = np.interp(tone_at, (0, .3, .7, 1), rosy[:, i])
    out[..., 3] = np.where(skin, .5 + .2 * t, 0)
    petal = ((x / .62) ** 2 + ((t - .36) / .19) ** 2 < 1) & skin
    core = ((x / .4) ** 2 + ((t - .37) / .13) ** 2 < 1) & skin
    out[petal] = (1, .86, .62, .82)
    out[core] = (1, .98, .84, .95)
    dots = skin & (np.hypot(np.abs(x) - .5, (t - .72) * 3.2) < .17)
    out[dots] = (1, .84, .92, .9)
    out[skin & (np.hypot(x, (t - .84) * 3.2) < .12)] = (1, .84, .92, .9)
    out[skin & (np.abs(x) > .84)] = (1, .8, .9, .86)
    out[skin & (t < .09)] = (1, .95, .97, .95)
    # The rim: a cream frill in waves.
    frill = rim + .035 + .03 * np.cos(u * 3 * np.pi)
    band = (down > rim - .045 - .012 * np.cos(u * 3 * np.pi)) & (down < frill)
    out[band] = (1, .955, .87, 1)
    out[band & (down > frill - .014)] = (.93, .42, .62, 1)
    out[band & (np.mod(u * 1.5 + .5, 1) < .09)] = (.98, .78, .78, 1)
    for k, (at, long, wide, colour) in enumerate(((-.72, .96, .11, (255, 122, 178)), (-.36, .8, .09, (255, 226, 214)), (0, 1.0, .13, (255, 96, 160)),
                                                  (.36, .84, .09, (255, 226, 214)), (.72, .92, .11, (255, 122, 178)))):
        s = (down - rim) / (1 - rim) / long
        line = np.abs(u - at - .13 * np.sin(s * 7 + k * 1.7)) < wide * (1.15 - .75 * s)
        on = line & (s > 0) & (s < 1) & ~band
        out[on, :3] = np.array(colour) / 255
        out[on, 3] = np.clip(1.15 - .5 * s[on], 0, 1)
        knob = np.hypot(u - at - .13 * np.sin(7 + k * 1.7), (s - .97) * 1.3) < .13
        out[knob] = (1, .98, .8, 1)
    return out


def glebiny_klosz_s():
    """The same side of the bell when the light inside it goes on."""
    out = glebiny_klosz()
    down = (plane(48, 128)[1] + 1) / 2
    warm = np.stack([np.interp(down, (0, .3, .7, 1), line) for line in ((1, 1, 1, 1), (1, .95, .74, .6), (.9, .72, .82, .8))], axis=-1)
    out[..., :3] = np.clip(out[..., :3] * .45 + warm * .62, 0, 1)
    out[..., 3] = np.where(out[..., 3] > 0, np.clip(out[..., 3] + .22, 0, 1), 0)
    return out


def glebiny_meduzka():
    """A very small jelly that means no harm."""
    bell_, light, cream, arm = (255, 120, 178), (255, 178, 212), (255, 240, 222), (255, 150, 192)
    return drawn(64, [
        (arm, [(-.4, .2), (-.52, .5), (-.36, .7), (-.46, .94)], (.13, .07)), (arm, [(.4, .2), (.3, .5), (.46, .7), (.36, .94)], (.13, .07)),
        (light, [(-.13, .2), (-.2, .5), (-.05, .72), (-.14, .98)], (.13, .07)), (light, [(.14, .2), (.06, .5), (.2, .72), (.1, .98)], (.13, .07)),
        (bell_, [(-.86, .22), (-.8, -.34), (-.44, -.78), (0, -.9), (.44, -.78), (.8, -.34), (.86, .22), (.4, .3), (-.4, .3)], "soft"),
        (light, [(-.52, -.44), (-.3, -.68), (-.04, -.74), (-.1, -.58), (-.34, -.42)], "soft"),
        (cream, [(-.94, .16), (-.7, .1), (0, .17), (.7, .1), (.94, .16), (.84, .36), (.6, .28), (.42, .42), (.2, .3), (0, .43), (-.2, .3), (-.42, .42), (-.6, .28), (-.84, .36)]),
        ((62, 22, 62), (-.3, -.14, .1, .14)), ((62, 22, 62), (.3, -.14, .1, .14)), ((255, 255, 255), (-.33, -.2, .045, .05)), ((255, 255, 255), (.27, -.2, .045, .05)),
        ((255, 84, 138), (-.52, .02, .1, .055)), ((255, 84, 138), (.52, .02, .1, .055)), ((62, 22, 62), [(-.1, -.02), (0, .05), (.1, -.02)], .045)], glow=())


def glebiny_puls():
    """A pulse on the ground: the frilled rim of a bell with threads that reach inwards."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    edge = .84 + .09 * np.abs(np.cos(6 * a))
    rim = np.clip(1 - np.abs(r - edge + .05) / .07, 0, 1)
    second = np.clip(1 - np.abs(r - edge + .22) / .035, 0, 1) * .75
    thread = np.clip(1 - np.abs(np.mod(a * 12 / np.pi + .9 * np.sin(r * 11), 1) - .5) / .12, 0, 1) * soft(r, .3, .62) * (r < edge - .22) * .6
    glow = .3 * soft(r, .35, .9) * (r < edge)
    knob = np.zeros_like(r)
    for k in range(12):
        x, y = .9 * math.cos((k + .5) * TURN / 12), .9 * math.sin((k + .5) * TURN / 12)
        knob = np.maximum(knob, (np.hypot(u - x, v - y) < .045) * 1.0)
    return paint(np.maximum.reduce([rim, second, thread, glow, knob]), ROSY)


def glebiny_parzydelka():
    """Tentacles that hang down and sting: sparks sit on them."""
    w, h = 48, 64
    u, v = plane(w, h)
    down = (v + 1) / 2
    heat = np.zeros((h, w))
    for k in range(5):
        at, long = -.72 + .36 * k, (.95, .74, 1, .82, .9)[k]
        s = down / long
        line = np.abs(u - at - .15 * np.sin(s * 8 + k * 2.1))
        wide = .13 * (1.1 - .7 * s)
        heat = np.maximum(heat, np.where(s < 1, np.clip(1.25 - line / np.maximum(wide, .02) * .75, 0, 1) * (.95 - .3 * s), 0))
    out = paint(heat, ROSY)
    for x, y, size in ((-.6, .34, .2), (.1, -.1, .16), (.62, .4, .2), (-.2, .74, .24), (.4, .8, .15)):
        spark = (np.abs(u - x) / size + np.abs(v - y) / size * .75) < .62
        ray = ((np.abs(u - x) < .035) & (np.abs(v - y) < size * 1.1)) | ((np.abs(v - y) < .03) & (np.abs(u - x) < size * 1.3))
        out[ray] = (1, .93, .5, 1)
        out[spark] = (1, 1, .9, 1)
    return out


# ---------------------------------------------------------------- 64 the kingfisher: a pearl like the moon

def glebiny_ksiezyc():
    """The pearl when it has become a moon: seas and craters on it, a ring of light around."""
    n = 96
    u, v = grid(n)
    disc = pearl(n, 5, .3)
    ball = np.zeros((n, n, 4))
    inner = resized(disc, 76, 76)
    ball[10:86, 10:86] = inner
    r = np.hypot(u, v)
    body = r < .7
    for x, y, size in ((-.24, -.1, .19), (.2, -.32, .12), (.26, .2, .17), (-.12, .36, .11), (.02, .04, .08), (-.42, .22, .07), (.46, -.08, .07)):
        d = np.hypot((u - x), (v - y) * 1.08) / size
        hole = (d < 1) & body
        ball[hole, :3] *= np.array((.76, .78, .92))
        shade = (d < 1) & (d > .72) & ((u - x) + (v - y) < 0) & body
        ball[shade, :3] *= .84
        light = (d > .86) & (d < 1.16) & ((u - x) + (v - y) > .3 * size) & body
        ball[light, :3] = np.clip(ball[light, :3] * 1.12 + .08, 0, 1)
    glow = np.where(r >= .72, np.clip(1 - (r - .72) / .27, 0, 1) ** 1.6 * .62, 0)
    ray = np.where((r > .84) & (r < .88), .5, 0)
    return over(ball, paint(np.maximum(glow, ray), LAGOON))


def glebiny_nur(phase=0.0):
    """The splash of a perfect dive: one thin column, jets that bend evenly to both sides, drops at their ends."""
    w, h = 64, 96
    u, v = plane(w, h)
    x, y = np.abs(u) * w / h, (1 - v) / 2 * 2  # the same measure both ways; 0..2 upwards
    step = round(phase * 3) % 3
    heat = np.zeros((h, w))
    tall = (1.35, 1.92, 1.6)[step]
    neck = .035 + .1 * np.clip(1 - y / tall, 0, 1) ** 1.5 + .018 * np.sin(y * 14 + phase * TURN)
    heat = np.maximum(heat, np.where(y < tall, np.clip(1.25 - .8 * x / neck, 0, 1), 0))
    way = (.8, 1.0, 1.12)[step]
    for out_, high, wide in ((.16, 1.1, .06), (.3, .92, .075), (.46, .7, .08), (.62, .42, .075)):
        t = np.linspace(0, way, 60)
        px, py = out_ * t ** .85, high * (2.1 * t - 1.25 * t * t)
        far = np.sqrt((x[..., None] - px) ** 2 + (y[..., None] - py) ** 2)
        k = far.argmin(-1)
        thick = wide * (1 - .72 * t[k] / way) + .006
        heat = np.maximum(heat, np.clip(1.22 - .85 * far.min(-1) / thick, 0, 1) * (.98 - .18 * t[k]))
        drop = np.hypot(x - out_ * (way + .1), y - high * (2.1 * (way + .1) - 1.25 * (way + .1) ** 2) - .02) < wide * .42
        heat = np.maximum(heat, drop * .97)
    foot = np.clip(1.25 - np.hypot(x / .6, y / .13), 0, 1)
    top = np.hypot(x - .06, y - tall - .03) < .035
    return paint(np.maximum.reduce([heat, foot, top * 1.0]), LAGOON)


# ---------------------------------------------------------------- 65 the fox: a reef painted with a tail

def glebiny_luk():
    """The stroke his tail leaves: water like paint from a wide brush, with specks of coral in it."""
    n = 128
    u, v, r, t = swept(n, 205)
    hair = noise((n, n), (9, 9), 4)
    lane = (r - .5) / .42
    streak = .5 + .5 * np.sin(r * 74 + 5 * hair + t * 3)
    long = 1 - .55 * noise((n, n), (13, 3), 9) * np.abs(lane - .4)
    on = (r > .52 + .1 * t) & (r < .97 - .02 * np.sin(t * 9)) & (t < long * .97)
    heat = np.where(on, np.clip(.94 - .66 * t + .24 * (streak - .5) + .18 * soft(r, .84, .95), .2, 1), 0)
    out = paint(heat, LAGOON)
    rng = np.random.default_rng(4)
    for k in range(20):
        s, rr = rng.uniform(.03, .8), rng.uniform(.56, .95)
        a = -np.pi / 2 - s * math.radians(205)
        x, y = rr * math.cos(a), rr * math.sin(a)
        size = rng.uniform(.018, .042)
        dot = np.hypot(u - x, v - y) < size
        out[dot & (out[..., 3] > 0)] = ((1, .47, .46, 1), (1, .73, .68, 1), (1, .96, .88, 1))[k % 3]
    return out


def twig(x, z, low, tall, half, colour, tip, turn=None):
    """One stem of a coral with a light tip."""
    origin = (x, low, z)
    return [box((x - half, low, z - half), (x + half, low + tall, z + half), colour, turn, origin=origin),
            box((x - half * .8, low + tall, z - half * .8), (x + half * .8, low + tall + half * 1.3, z + half * .8), tip, turn, origin=origin)]


def coral_branch():
    """Staghorn coral: a stem that forks and forks again; it stands on the ground."""
    parts = twig(8, 8, 6, 15, 1.5, CORAL, ROSE) + twig(7.4, 8, 11, 9, 1.15, CORAL, ROSE, ("z", 38)) + twig(8.6, 8, 13, 10, 1.15, CORAL, ROSE, ("z", -34))
    parts += twig(8, 7.4, 9, 9, 1.1, CORAL, ROSE, ("x", -42)) + twig(8, 8.6, 14, 8, 1.1, CORAL, ROSE, ("x", 36))
    parts += twig(3.6, 8, 17, 6.4, .9, ROSE, CREAM, ("z", 6)) + twig(13, 8, 19, 6.6, .9, ROSE, CREAM, ("z", -4)) + twig(8, 2.6, 14.4, 6, .9, ROSE, CREAM, ("x", -6))
    parts += twig(8, 12.4, 19, 5, .9, ROSE, CREAM, ("x", 4)) + twig(8, 8, 21, 5, 1, ROSE, CREAM, ("z", 14))
    return parts + [box((5, 7, 5), (11, 9.4, 11), WINE), box((3.6, 7, 6.4), (12.4, 8.6, 9.6), WINE)]


def coral_tubes():
    """Organ pipes of turquoise, open and dark at the top."""
    parts = [box((3, 7, 3), (13, 9, 13), TEAL)]
    for x, z, tall, half in ((8, 8, 17, 2.4), (4.4, 6, 11, 1.9), (11.8, 6.6, 13, 1.9), (6, 11.8, 9, 1.8), (10.6, 11.4, 7.4, 1.7), (8.6, 3.6, 7, 1.6)):
        parts += [box((x - half, 8, z - half), (x + half, 8 + tall, z + half), TURQ), box((x - half - .5, 7 + tall, z - half - .5), (x + half + .5, 8.6 + tall, z + half + .5), AQUA),
                  box((x - half + .5, 8.61 + tall, z - half + .5), (x + half - .5, 8.7 + tall, z + half - .5), NAVY)]
    return parts


def coral_brain():
    """A round head of violet coral with yellow furrows."""
    parts = [box((2, 7, 2), (14, 13, 14), VIOLET), box((3.4, 7, 3.4), (12.6, 15.4, 12.6), VIOLET), box((1, 7, 4), (15, 11.4, 12), VIOLET), box((4, 7, 1), (12, 11.4, 15), VIOLET)]
    for k in range(3):
        parts += [box((4.4 + 2.8 * k, 15.4, 4), (5.8 + 2.8 * k, 15.9, 12), YELLOW), box((4 + 3 * k, 8.6, .7), (5.4 + 3 * k, 11, 1.1), YELLOW), box((4 + 3 * k, 8.6, 14.9), (5.4 + 3 * k, 11, 15.3), YELLOW),
                  box((.7, 8.6, 4.6 + 2.6 * k), (1.1, 11, 6 + 2.6 * k), YELLOW), box((14.9, 8.6, 4.6 + 2.6 * k), (15.3, 11, 6 + 2.6 * k), YELLOW)]
    return parts


def coral_fan():
    """A sea fan, orange with a yellow edge: a flat lattice on a short stem."""
    parts = [box((7, 7, 7), (9, 13, 9), WINE)]
    for k, angle in enumerate((-58, -34, -12, 12, 34, 58)):
        long = (12, 16, 18.4, 18.4, 16, 12)[k]
        parts += [box((7.2, 11, 7.4), (8.8, 11 + long, 8.6), ORANGE, ("z", angle), origin=(8, 11, 8)), box((7, 11 + long, 7.2), (9, 12.6 + long, 8.8), YELLOW, ("z", angle), origin=(8, 11, 8))]
        for step in (.45, .75):
            parts.append(box((5.4, 11 + long * step, 7.6), (10.6, 12.2 + long * step, 8.4), ORANGE, ("z", angle), origin=(8, 11, 8)))
    return parts


def glebiny_wybuch_rafy():
    """The reef bursts: a flower of all its colours."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    out = np.zeros((n, n, 4))
    colours = ((240, 88, 104), (255, 214, 86), (52, 210, 204), (160, 104, 220), (255, 146, 62))
    rng = np.random.default_rng(8)
    for layer, (count, reach, fat) in enumerate(((13, .97, .62), (11, .72, .7), (9, .46, .8))):
        for k in range(count):
            mid = (k + rng.uniform(-.2, .2)) * TURN / count + layer * .4
            long = reach * rng.uniform(.8, 1.02)
            off = np.angle(np.exp(1j * (a - mid)))
            s = r / long
            wide = fat * TURN / count * np.clip(np.sin(np.pi * np.clip(s, 0, 1) ** 1.5), 0, 1) ** .6
            on = (s < 1) & (np.abs(off) < wide * .62)
            if not on.any():
                continue
            c = np.array(colours[(k * 2 + layer) % 5]) / 255
            lit_ = np.clip(1.12 - .45 * s, 0, 1)[..., None]
            rgb = np.where((np.abs(off) < wide * .2)[..., None], c * .45 + .55, c)
            edge = on & (np.abs(off) > wide * .5)
            out[on] = np.concatenate([np.clip(rgb * lit_ + (1 - s[..., None]) * .15, 0, 1), np.ones((n, n, 1))], axis=-1)[on]
            out[edge, :3] *= .74
    heart = paint(np.clip(1.2 - r / .3, 0, 1), FOAM)
    return halo(over(heart, out), (255, 236, 190), 4, .5)


# ---------------------------------------------------------------- 66 the turtle: an island that wakes up

def glebiny_zolw_wir():
    """Water thrown round by a spinning shell: three arms of foam, spray at the edge."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    arm = np.mod(a * 3 / TURN + r * .9, 1)
    heat = np.where(r < .92, (.24 + .4 * arm) * soft(r, .2, .42), 0)
    foam = np.where((r < .97) & (r > .3), soft(arm, .74, .9) * (.62 + .38 * noise((n, n), (14, 14), 5)), 0)
    edge = np.clip(1 - np.abs(r - .88 - .05 * np.sin(9 * a + 4 * arm)) / .05, 0, 1) * .85
    spray = (r > .9) & (noise((n, n), (24, 24), 11) > .8) & (r < 1)
    foam = np.maximum.reduce([foam, edge, np.where(spray, .8, 0)])
    return over(paint(foam, FOAM, 5), paint(heat, LAGOON))


def coconut():
    """A coconut with its three dark eyes."""
    return [box((3.6, 3.6, 3), (12.4, 12.4, 13), WOOD, texture="w"), box((3, 4.4, 4), (13, 11.6, 12), WOOD, texture="w"), box((4.4, 3, 4), (11.6, 13, 12), WOOD, texture="w"),
            box((4.2, 4.2, 2.4), (11.8, 11.8, 13.6), PLANK, texture="w"), box((5.4, 8.6, 2.1), (7, 10.2, 2.5), TAR, texture="w"), box((9, 8.6, 2.1), (10.6, 10.2, 2.5), TAR, texture="w"),
            box((7.2, 5.8, 2.1), (8.8, 7.4, 2.5), TAR, texture="w")]


def coconut_half():
    """Half a coconut, open at the top: white flesh, milk in the middle."""
    return [box((3, 4, 3), (13, 8.4, 13), WOOD, texture="w"), box((4.4, 2.8, 4.4), (11.6, 4, 11.6), WOOD, texture="w"), box((3.7, 8.4, 3.7), (12.3, 8.7, 12.3), TOOTH, texture="w"),
            box((5.6, 8.7, 5.6), (10.4, 8.8, 10.4), BELLY, texture="w"), box((2.4, 5.4, 4.4), (13.6, 8.2, 11.6), WOOD, texture="w"), box((4.4, 5.4, 2.4), (11.6, 8.2, 13.6), WOOD, texture="w")]


def volcano():
    """A small volcano: steps of dark rock with sand and grass at its foot, lava in its mouth and down its sides."""
    parts = []
    for low, high, half, colour, tex in ((8, 10, 10.5, SAND, "s"), (9.6, 12.4, 9, ALGA, "w"), (12, 15.4, 7.4, IRON, "w"), (15, 18.6, 5.8, IRON, "w"), (18.2, 22, 4.4, IRON, "w")):
        parts += [box((8 - half, low, 8 - half * .72), (8 + half, high, 8 + half * .72), colour, texture=tex), box((8 - half * .72, low, 8 - half), (8 + half * .72, high, 8 + half), colour, texture=tex)]
    parts += [box((5, 22, 5), (11, 22.3, 11), FIRE, glow=True, texture="w"), box((4.2, 22, 4.2), (11.8, 23.4, 5.4), TAR, texture="w"), box((4.2, 22, 10.6), (11.8, 23.4, 11.8), TAR, texture="w"),
              box((4.2, 22, 5.4), (5.4, 23.4, 10.6), TAR, texture="w"), box((10.6, 22, 5.4), (11.8, 23.4, 10.6), TAR, texture="w")]
    for k in range(4):  # lava that runs down, one stream to each side
        a = ("y", 90 * k)
        parts += [box((6.8, 18, 3.2), (9.2, 23.6, 4.4), LAVA, a, True, "w"), box((6.4, 15, 1.9), (9, 19, 3), LAVA, a, True, "w"), box((7.2, 13.4, .3), (8.8, 16, 1.6), FIRE, a, True, "w")]
    return parts


def lava_bomb():
    """A lump of burning rock: dark plates that swim on the fire inside."""
    parts = [box((2.6, 4, 4), (13.4, 12, 12), FIRE, glow=True, texture="w"), box((4, 2.6, 4), (12, 13.4, 12), LAVA, glow=True, texture="w"), box((4, 4, 2.6), (12, 12, 13.4), FIRE, glow=True, texture="w"),
             box((3.2, 3.2, 3.2), (12.8, 12.8, 12.8), LAVA, glow=True, texture="w")]
    for x in (0, 1):
        for y in (0, 1):
            for z in (0, 1):
                a, b, c = 2.6 + 7 * x, 2.6 + 7 * y, 2.6 + 7 * z
                parts.append(box((a, b, c), (a + 3.8, b + 3.8, c + 3.8), TAR if (x + y + z) % 2 else IRON, texture="w"))
    return parts


# ---------------------------------------------------------------- 67 the crab: claws

KLAP = {"K": (((0, 0), (0, 1)), ((.62, 0), (.05, .5), (.66, 1))), "L": (((0, 0), (0, 1), (.6, 1)),), "A": (((0, 1), (.32, 0), (.64, 1)), ((.14, .64), (.5, .64))),
        "P": (((0, 1), (0, 0), (.5, .04), (.62, .27), (.5, .5), (0, .54)),), "!": (((.1, 0), (.1, .62)), ((.1, .93), (.1, 1)))}


def glebiny_klap():
    """What it sounds like, in the letters of a comic."""
    w, h = 96, 64
    u, v = plane(w, h)
    a, r = np.arctan2(v, u), np.hypot(u, v)
    spikes = np.abs(np.mod(a * 13 / TURN, 1) - .5) * 2
    long = .7 + .28 * spikes * (.8 + .2 * np.sin(a * 5 + 1))
    out = np.zeros((h, w, 4))
    for shrink, colour in ((1.0, (120, 24, 60)), (.93, (255, 214, 74)), (.8, (255, 246, 190))):
        out[r < long * shrink] = (*(c / 255 for c in colour), 1)
    letters = [np.zeros((h, w)), np.zeros((h, w))]
    x0 = -.75
    for k, sign in enumerate("KLAP!"):
        wide, tall, tilt = .24, .56, (-.05, .04, -.02, .06, 0)[k]
        for line in KLAP[sign]:
            points = [(x0 + x * wide / .64 + (.5 - y) * .06, -tall / 2 + y * tall + tilt) for x, y in line]
            for (ax, ay), (bx, by) in zip(points, points[1:]):
                dx, dy = bx - ax, by - ay
                t = np.clip(((u - ax) * dx + (v - ay) * dy) / max(dx * dx + dy * dy, 1e-6), 0, 1)
                far = np.hypot((u - ax - t * dx) * 1.5, v - ay - t * dy)
                letters[0] = np.maximum(letters[0], far < .15)
                letters[1] = np.maximum(letters[1], far < .078)
        x0 += .345 if sign != "L" else .315
    out[letters[0] > 0] = (.36, .06, .18, 1)
    out[letters[1] > 0] = (1, .36, .4, 1)
    return out


def claw(shut):
    """A giant claw on its arm that comes up from below: joints of gold, teeth of cream. Its inner side is on the right."""
    parts = [box((4.6, -16, 5), (11.4, -2, 11), TEAL), box((3.8, -9, 4.2), (12.2, -6.4, 11.8), GOLD), box((3.4, -3.4, 3.8), (12.6, .4, 12.2), GOLD),
             box((-.6, 0, 2.6), (16.6, 13, 13.4), CORAL), box((1.4, -1.6, 3.4), (14.6, 14.4, 12.6), CORAL), box((-2, 2, 4), (18, 11, 12), CORAL),
             box((2, 3, 1.8), (13, 10.6, 14.2), ROSE), box((4, 5, 1.2), (8, 8.6, 14.8), CREAM), box((9.6, 4.4, 1.4), (11.6, 6.4, 14.6), CREAM)]
    for frm, to, colour in (((-3.6, 11, 4), (4, 19, 12), CORAL), ((-4, 17, 4.6), (2.8, 25, 11.4), CORAL), ((-2.8, 24, 5.2), (3.4, 29, 10.8), ROSE), ((-.6, 28, 5.8), (4, 31.8, 10.2), CREAM)):
        parts.append(box(frm, to, colour))
    for y in (15, 19, 23):
        parts.append(box((2.6, y, 6.4), (5.2, y + 2.2, 9.6), CREAM))
    turn, hinge = ("z", 10 if shut else -34), (13, 12, 8)
    for frm, to, colour in (((9.6, 11, 4.4), (16.4, 19, 11.6), ROSE), ((9.4, 18, 5), (15, 24.6, 11), ROSE), ((8.4, 24, 5.6), (13, 28.4, 10.4), CORAL), ((7.4, 27.6, 6.2), (11, 30.6, 9.8), CREAM)):
        parts.append(box(frm, to, colour, turn, origin=hinge))
    for y in (15.4, 19.6, 23.4):
        parts.append(box((7.6, y, 6.6), (9.8, y + 2.2, 9.4), CREAM, turn, origin=hinge))
    return parts + [box((10.6, 9.6, 3.2), (15.4, 14.4, 12.8), GOLD)]


def crab_eyes():
    """Two eyes on stalks that look at whoever stands behind the companion, and are not pleased at all."""
    parts = []
    for side in (-1, 1):
        x = 8 + side * 9
        parts += [box((x - 2, -8, 6), (x + 2, 15, 10), TEAL), box((x - 2.6, 1, 5.4), (x + 2.6, 3, 10.6), GOLD), box((x - 5, 14, 3), (x + 5, 24, 13), CREAM), box((x - 4, 13, 4), (x + 4, 25, 12), CREAM),
                  box((x - 5.6, 15.4, 4), (x + 5.6, 22.6, 12), CREAM), box((x - 2.2 - side, 15.6, 12.6), (x + 2.2 - side, 21.6, 13.8), INK), box((x - 1.9 - side, 19.4, 13.7), (x - .3 - side, 21, 14), LIGHT, glow=True),
                  box((x - 6.8, 21.6, 2), (x + 6.8, 26.4, 14.6), CORAL, ("z", side * 17), origin=(x, 23, 8))]
    return parts


def sea_mine():
    """The thing the crab hides in his bubble: an old mine with blunt horns."""
    parts = [box((3, 4.4, 4.4), (13, 11.6, 11.6), IRON, texture="w"), box((4.4, 3, 4.4), (11.6, 13, 11.6), IRON, texture="w"), box((4.4, 4.4, 3), (11.6, 11.6, 13), IRON, texture="w"),
             box((3.7, 3.7, 3.7), (12.3, 12.3, 12.3), STEEL, texture="w"), box((2.7, 7.2, 4.1), (13.3, 8.8, 11.9), RUST, texture="w"), box((4.1, 7.2, 2.7), (11.9, 8.8, 13.3), RUST, texture="w")]
    for axis in range(3):
        for low, high in ((.6, 3), (13, 15.4)):
            a, b = [7, 7, 7], [9, 9, 9]
            a[axis], b[axis] = low, high
            parts.append(box(tuple(a), tuple(b), GUM, texture="w"))
    return parts


def glebiny_ton():
    """A hole of deep water in the ground: black in the middle, light and foam at the rim."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    rim = .9 + .035 * np.sin(5 * a + .6) + .02 * np.sin(11 * a)
    depth = np.clip(r / rim, 0, 1)
    out = np.zeros((n, n, 4))
    step = np.round((depth + .05 * np.sin(6 * a + 9 * r)) * 7) / 7
    for i, line in enumerate(((3, 6, 10, 20, 70), (8, 18, 48, 116, 214), (26, 50, 92, 160, 220))):
        out[..., i] = np.interp(np.clip(step, 0, 1), (0, .35, .62, .86, 1), line) / 255
    out[..., 3] = (r < rim) * .97
    foam = (np.abs(r - rim + .02) < .028 + .016 * np.sin(17 * a)) & (r < 1)
    out[foam] = (.92, 1, 1, 1)
    swirl = np.abs(np.mod(a * 3 / TURN + 1.4 * r, 1) - .5) < .035
    out[swirl & (r < rim - .1) & (r > .2)] = (.2, .62, .72, .9)
    return out


# ---------------------------------------------------------------- 68 the flying fish: a stone over the water

def glebiny_kregi():
    """Rings on the water where a stone has touched it."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    heat = np.zeros((n, n))
    for reach, strong in ((.22, 1), (.5, .85), (.8, .7)):
        heat = np.maximum(heat, np.clip(1 - np.abs(r - reach - .018 * np.sin(6 * a + reach * 20)) / .085, 0, 1) * strong)
    return paint(heat, LAGOON)


def number(strokes):
    """A number written in foam."""
    n = 32
    u, v = grid(n)
    far = np.full((n, n), 9.0)
    for line in strokes:
        for (ax, ay), (bx, by) in zip(line, line[1:]):
            dx, dy = bx - ax, by - ay
            t = np.clip(((u - ax) * dx + (v - ay) * dy) / max(dx * dx + dy * dy, 1e-6), 0, 1)
            far = np.minimum(far, np.hypot(u - ax - t * dx, v - ay - t * dy))
    out = np.zeros((n, n, 4))
    out[far < .32] = (.05, .3, .5, 1)
    out[far < .23] = (.42, .88, 1, 1)
    out[(far < .15)] = (1, 1, 1, 1)
    return out


ONE = (((-.3, -.32), (.06, -.66), (.06, .66)), ((-.28, .66), (.38, .66)))
TWO = (((-.4, -.36), (-.2, -.62), (.16, -.64), (.38, -.38), (.28, -.06), (-.4, .64), (.44, .64)),)
THREE = (((-.38, -.5), (-.1, -.66), (.24, -.58), (.36, -.32), (.2, -.06), (-.06, -.02)), ((.2, -.02), (.4, .26), (.26, .58), (-.08, .68), (-.42, .5)))


def flying_fish(w=64, h=48, dx=0.0, dy=0.0, size=1.0):
    """A flying fish on its way to the right; its wing is spread."""
    sea, dark, belly, fin, edge = (58, 142, 226), (30, 86, 176), (206, 242, 255), (255, 208, 70), (240, 150, 36)
    def at(points):
        return [(x * size + dx, y * size + dy) for x, y in points]
    return [
        (fin, at([(-.62, .08), (-.98, -.5), (-.8, -.02), (-.98, .62), (-.58, .2)])), (edge, at([(-.7, .06), (-.92, -.34)]), .035 * size), (edge, at([(-.7, .12), (-.92, .46)]), .035 * size),
        (sea, at([(-.7, .06), (-.3, -.22), (.3, -.3), (.78, -.12), (.95, .08), (.72, .26), (.2, .38), (-.35, .3)]), "soft"),
        (belly, at([(-.42, .2), (.1, .2), (.62, .16), (.74, .24), (.2, .37), (-.3, .3)]), "soft"),
        (dark, at([(-.4, -.17), (.24, -.27), (.1, -.42), (-.2, -.36)])),
        (fin, at([(.26, .04), (.14, -.42), (-.14, -.74), (-.66, -.92), (-.5, -.6), (-.3, -.3), (-.16, .1)])), (edge, at([(.14, 0), (0, -.42), (-.5, -.82)]), .04 * size), (edge, at([(.0, .02), (-.14, -.32), (-.46, -.64)]), .035 * size),
        ((255, 255, 255), (.62 * size + dx, -.02 * size + dy, .1 * size, .12 * size)), ((18, 24, 46), (.65 * size + dx, -.01 * size + dy, .055 * size, .075 * size)),
        (dark, at([(.94, .1), (.78, .14)]), .04 * size)]


def glebiny_latajaca():
    return drawn(64, flying_fish(), 48)


def glebiny_lawica():
    """A whole shoal of them, with a tail of spray."""
    w, h = 128, 64
    out = np.zeros((h, w, 4))
    small = resized(drawn(64, flying_fish(), 48), 36, 27)
    big = resized(drawn(64, flying_fish(), 48), 46, 34)
    u, v = plane(w, h)
    rng = random.Random(12)
    for _ in range(22):
        x, y, long = rng.uniform(-.95, .3), rng.uniform(-.8, .85), rng.uniform(.12, .34)
        on = (np.abs(v - y) < .028) & (u > x - long) & (u < x)
        out[on] = (.75, .95, 1, .65)
    for picture, spots in ((small, ((4, 2), (30, 34), (62, 3), (2, 33), (88, 34))), (big, ((34, 14), (78, 12)))):
        for x, y in spots:
            ph, pw = picture.shape[:2]
            ph, pw = min(ph, h - y), min(pw, w - x)
            out[y:y + ph, x:x + pw] = over(picture[:ph, :pw], out[y:y + ph, x:x + pw])
    return out


def glebiny_tecza():
    """Half a rainbow ring that stands in spray at both ends."""
    w, h = 128, 64
    u, v = plane(w, h)
    x, y = u, (1 - v) / 2
    r = np.hypot(x, y * 1.0)
    colours = ((236, 88, 104), (255, 150, 66), (255, 224, 96), (92, 220, 130), (70, 196, 240), (150, 110, 230))
    out = np.zeros((h, w, 4))
    band = (.96 - r) / .34
    on = (band > 0) & (band < 1)
    k = np.clip((band * 6).astype(int), 0, 5)
    out[..., :3] = np.array(colours)[k] / 255
    out[..., 3] = np.where(on, .84, 0)
    out[on & (np.mod(band * 6, 1) < .2), :3] *= .88
    out[on & (np.abs(np.arctan2(y, -x) - 1.05) < .1), :3] = np.clip(out[on & (np.abs(np.arctan2(y, -x) - 1.05) < .1), :3] * .5 + .5, 0, 1)
    spray = noise((h, w), (16, 30), 3)
    foam = (np.abs(np.abs(x) - .79) < .26 * np.clip(1 - y / .26, 0, 1) ** .6 + .02 * spray) & (y < .24 + .06 * spray)
    out[foam] = (.94, 1, 1, .96)
    out[foam & (spray < .42)] = (.62, .88, .98, .96)
    return out


def glebiny_chlup(phase=0.0):
    """The splash of a belly flop: a wide bowl of water with a ragged rim, and drops that fly far."""
    w, h = 96, 64
    u, v = plane(w, h)
    step = round(phase * 3) % 3
    y = (1 - v) / 2
    wide, tall = (.55, .74, .88)[step], (.62, .74, .6)[step]
    lean = np.clip(np.abs(u) / wide, 0, 1.2)
    top = tall * (.52 + .48 * lean ** 1.7) + .07 * np.sin(u * 23 + step) + .05 * np.sin(u * 51 + 2 * step)
    low = top * np.clip((lean - .2) / .84, 0, 1) ** 2.4
    inside = (y < top) & (y > low) & (lean < 1.04)
    t = np.clip((y - low) / np.maximum(top - low, .02), 0, 1)
    streak = .5 + .5 * np.sin(u / np.maximum(.3 + .7 * y / tall, .3) * 34)
    heat = np.where(inside, .26 + .3 * t + .22 * streak * (1 - .4 * t), 0)
    heat = np.where(inside & (t > .8), .93, heat)
    foot = np.clip(1.25 - np.hypot(u / (wide * .95), y / .1), 0, 1)
    out = paint(np.maximum(heat, foot * .96), LAGOON)
    rng = random.Random(21)
    for k in range(26):
        side = -1 if k % 2 else 1
        x, up, size = side * rng.uniform(.05, .97), rng.uniform(.5, .97), rng.uniform(.018, .045)
        x, up = x * (.6 + .2 * step), up * (.74 + .13 * step)
        out[np.hypot(u - x, (y - up) * 1.33) < size] = (.88, 1, 1, 1)
    return out


# ---------------------------------------------------------------- 69 the titan: an anchor and what it brings up

def anchor():
    """The anchor, its crown ahead: a shank of steel, a wooden stock behind, arms that bend back to flukes of rose metal."""
    parts = [box((6.4, 6.4, -10), (9.6, 9.6, 26), STEEL, texture="w"), box((7, 9.6, -8), (9, 10.2, 24), SHINE, texture="w"), box((5.6, 5.6, 22), (10.4, 10.4, 25), IRON, texture="w"),
             box((-3, 6.6, 18.6), (19, 9.4, 21.4), WOOD, texture="w"), box((-4.4, 6.2, 18.2), (-2, 9.8, 21.8), GOLD), box((18, 6.2, 18.2), (20.4, 9.8, 21.8), GOLD),
             box((4.8, 7, 27.8), (6.8, 9, 30), IRON, texture="w"), box((9.2, 7, 27.8), (11.2, 9, 30), IRON, texture="w"), box((4.8, 7.1, 26), (11.2, 8.9, 27.8), IRON, texture="w"), box((4.8, 7.1, 30), (11.2, 8.9, 32), IRON, texture="w"),
             box((4.6, 5.6, -13.4), (11.4, 10.4, -8), STEEL, texture="w"), box((6.4, 6.4, -16), (9.6, 9.6, -13), SHINE, texture="w")]
    for side in (-1, 1):
        def across(x0, x1):
            return (8 + x0, 8 + x1) if side > 0 else (8 - x1, 8 - x0)
        for (x0, x1), z0, z1, angle in (((2.6, 9.6), -12.6, -8.6, -16), ((8, 14.4), -10.6, -6.8, -40)):
            a, b = across(x0, x1)
            parts.append(box((a, 6.6, z0), (b, 9.4, z1), STEEL, ("y", side * angle), texture="w", origin=(8 + side * x0, 8, (z0 + z1) / 2)))
        tip = 8 + side * 14.6
        parts += [box((tip - 1.6, 6.3, -7), (tip + 1.6, 9.7, 3.4), STEEL, texture="w"), box((tip - 3.6, 5.2, -4.4), (tip + 3.6, 10.8, .4), ROSE), box((tip - 2.6, 5.6, .4), (tip + 2.6, 10.4, 3.6), CORAL),
                  box((tip - 1.5, 6.4, 3.4), (tip + 1.5, 9.6, 6.6), CREAM)]
    return parts


def chain():
    """Two links of a chain, one flat and one on its edge."""
    parts = []
    for low, high, upright in ((0, 9.4, False), (7.6, 17, True)):
        colour = IRON if upright else STEEL
        def link(a0, a1, z0, z1, shade):
            return box((7, a0, z0), (9, a1, z1), shade, texture="w") if upright else box((a0, 7, z0), (a1, 9, z1), shade, texture="w")
        parts += [link(3.4, 5.6, low + 2, high - 2, colour), link(10.4, 12.6, low + 2, high - 2, colour), link(3.4, 12.6, low, low + 2, SHINE), link(3.4, 12.6, high - 2, high, SHINE)]
    return parts


def glebiny_wir():
    """A whirlpool: arms of foam that run down into a black eye."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    twist = a * 4 / TURN - 1.5 * np.log(np.maximum(r, .05))
    arm = np.mod(twist, 1)
    fine = np.mod(twist * 3 + .4 * noise((n, n), (9, 9), 8), 1)
    edge = .95 + .03 * np.sin(8 * a)
    inside = r < edge
    heat = np.where(inside, .1 + .42 * soft(r, .08, .95) + .16 * arm, 0)
    out = paint(heat, LAGOON, 11)
    out[..., 3] = np.where(inside, np.maximum(out[..., 3], .94), 0)
    dark = np.clip(1 - r / .3, 0, 1)[..., None]
    out[..., :3] = out[..., :3] * (1 - dark) + np.array((3, 10, 30)) / 255 * dark
    foam = np.where(inside, np.maximum(soft(arm, .8, .93) * soft(r, .16, .4), soft(fine, .86, .95) * .7 * soft(r, .25, .6)), 0)
    foam = np.maximum(foam, np.clip(1 - np.abs(r - edge + .03) / .035, 0, 1) * .9)
    return over(paint(foam, FOAM, 5), out)


# The ship as it would lie in the water, from the broken end (0) to its nose: (how far along, keel, deck, half its width).
HULL = ((0, 0, 14, 8.6), (6, 0, 14.4, 8.8), (12, 0, 15, 8.4), (18, .8, 15.8, 7.4), (24, 3, 20, 6), (29, 6.4, 20.8, 4.4), (33.4, 11, 21.8, 2.8), (37, 15.6, 23, 1.6))


def ship():
    """The bow of a sunken ship, standing on its broken end: nose up, deck on the left, keel on the right. Planks run along
    it; it has ports for guns, a railing, a stump of a mast with a torn sail, and an eye painted on either side."""
    parts = []

    def part(along, height, across, colour, glow=False, tex="w"):  # from the ship's own measures to the model that stands on end
        (l0, l1), (h0, h1), (w0, w1) = along, height, across
        parts.append(box((13 - h1, l0 - 16, 8 + w0), (13 - h0, l1 - 16, 8 + w1), colour, glow=glow, texture=tex))

    rows = ((0, .16, .5, TAR), (.16, .36, .76, WOOD), (.36, .54, .92, PLANK), (.54, .7, 1, WOOD), (.7, .84, 1.03, PLANK), (.84, 1, 1.07, RUST))
    for k, ((l0, k0, d0, w0), (l1, k1, d1, w1)) in enumerate(zip(HULL, HULL[1:])):
        keel, deck, wide = (k0 + k1) / 2, max(d0, d1) if d1 - d0 > 2 else (d0 + d1) / 2, (w0 + w1) / 2
        ragged = (2.2, 0, 1.4, -.4, 2.6, .8) if k == 0 else (0,) * 6
        for i, (low, high, narrow, colour) in enumerate(rows):
            half = wide * narrow + .04 * (i % 2)
            part((l0 + max(ragged[i], 0), l1 + .03 * i), (keel + (deck - keel) * low, keel + (deck - keel) * high + .05), (-half, half), colour)
        part((l0, l1), (keel - 1, keel + .8), (-1.1, 1.1), IRON)
        part((l0, l1), (deck, deck + .7), (-wide * 1.1, -wide * 1.1 + 1), GOLD, tex="s")
        part((l0, l1), (deck, deck + .7), (wide * 1.1 - 1, wide * 1.1), GOLD, tex="s")
        for side in (-1, 1):
            edge = side * wide * 1.08
            part((l0 + 1, l0 + 2.2), (deck, deck + 3.4), tuple(sorted((edge, edge - side * .9))), PLANK)
            part((l0, l1), (deck + 3, deck + 3.8), tuple(sorted((edge, edge - side * 1))), RUST)
            if k < 4:
                part((l0 + 1.4, l0 + 4.8), (keel + (deck - keel) * .5, keel + (deck - keel) * .5 + 3.4), tuple(sorted((side * (wide + .5), side * (wide - .5)))), GOLD, tex="s")
                part((l0 + 2, l0 + 4.2), (keel + (deck - keel) * .5 + .6, keel + (deck - keel) * .5 + 2.8), tuple(sorted((side * (wide + .7), side * (wide - .5)))), INK, tex="s")
            if k == 5:
                part((l0 + .4, l0 + 4), (keel + 5.4, keel + 9), tuple(sorted((side * (wide + 1.3), side * (wide - .6)))), CREAM, tex="s")
                part((l0 + 1.8, l0 + 3.6), (keel + 6, keel + 8), tuple(sorted((side * (wide + 1.6), side * (wide - .6)))), INK, tex="s")
    for l0, l1, h, w in ((3, 12, 4, 8.2), (9, 15, 8.4, -8.6), (14, 21, 5, -6.6), (1, 6, 10, -9), (16, 24, 9, 6.9)):
        part((l0, l1), (h, h + 1.2), (w - .5, w + .5), ALGA)
    # The stump of the mast, a rag of sail, the bowsprit and the figurehead.
    part((7, 10), (14, 27), (-1.5, 1.5), PLANK)
    part((7.4, 9.6), (24.4, 26), (-8, 8), WOOD)
    for w0, w1, low in ((-7.4, -4, 17.4), (-4, -.6, 19.6), (-.6, 3.2, 16.8), (3.2, 7, 20.4)):
        part((6.2, 7), (low, 25), (w0, w1), SAIL)
    parts.append(box((-8.4, 17, 7), (-6.2, 32, 9), PLANK, ("z", 24), texture="w", origin=(-7, 18, 8)))
    part((35.6, 42), (17.4, 21), (-1.7, 1.7), GOLD, tex="s")
    part((41, 45), (18.4, 22.6), (-1.9, 1.9), YELLOW, tex="s")
    part((43.4, 46.4), (21.4, 23.6), (-3.4, 3.4), YELLOW, tex="s")
    return parts


def plank():
    """A broken plank with a nail in it."""
    return [box((6, 7, 1), (10, 8.6, 13), PLANK, texture="w"), box((6, 7, 13), (7.6, 8.6, 15.4), WOOD, texture="w"), box((8.4, 7, 13), (10, 8.6, 14.2), WOOD, texture="w"), box((7.4, 8.5, 3), (8.6, 9.3, 4.2), IRON, texture="w")]


# ---------------------------------------------------------------- 70 the ronin of the reef: a trident

def trident():
    """The trident, its points ahead: a dark shaft, a collar of gold, blades of water."""
    parts = [box((7.2, 7.2, 4), (8.8, 8.8, 32), WOOD, texture="w"), box((6.8, 6.8, 29.6), (9.2, 9.2, 32), GOLD), box((6.6, 6.6, 12), (9.4, 9.4, 14), CORAL), box((6.4, 6.4, 1), (9.6, 9.6, 5), GOLD),
             box((1.2, 6.8, -1.6), (14.8, 9.2, 1.4), TURQ), box((6.8, 6.9, -11), (9.2, 9.1, -1.6), AQUA, glow=True), box((7.3, 7.3, -15.6), (8.7, 8.7, -10.6), LIGHT, glow=True)]
    for x in (1.6, 12):
        parts += [box((x, 6.9, -8), (x + 2.4, 9.1, -1.6), AQUA, glow=True), box((x + .5, 7.3, -12), (x + 1.9, 8.7, -8), LIGHT, glow=True)]
    return parts


def glebiny_trzy():
    """Three thrusts at once: long streaks that end in points, the middle one ahead; they point to the top."""
    w, h = 48, 96
    u, v = plane(w, h)
    up = (1 - v) / 2
    heat = np.zeros((h, w))
    for x, high, wide in ((-.62, .86, .2), (0, .99, .24), (.62, .86, .2)):
        t = up / high
        body = wide * np.where(t > .78, np.clip((1 - t) / .22, 0, 1) ** .8, .35 + .65 * np.clip(t / .78, 0, 1) ** 1.3)
        far = np.abs(u - x) / np.maximum(body, 1e-3)
        heat = np.maximum(heat, np.where((t < 1) & (far < 1), np.clip(1.12 - .75 * far, 0, 1) * np.clip(t * 1.25, 0, 1), 0))
        barb = (np.abs(np.abs(u - x) - (.79 - t) * 1.1) < .07) & (t > .62) & (t < .79)
        heat = np.where(barb, np.maximum(heat, .8), heat)
    return paint(heat, LAGOON)


def glebiny_dysk():
    """A trident that turns so fast that only a shield of water is left of it."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    lane = np.mod(a * 3 / TURN + .5 * r, 1)
    heat = np.where(r < .93, .16 + .34 * lane ** 2 + .16 * soft(r, .3, .9), 0)
    out = paint(heat, LAGOON, 9)
    out[..., 3] *= np.where(r < .3, .8, .78)
    blade = np.where((r < .95) & (r > .12), soft(lane, .82, .97), 0)
    rim = np.clip(1 - np.abs(r - .9 - .02 * np.sin(14 * a)) / .05, 0, 1)
    ring = np.clip(1 - np.abs(r - .5) / .025, 0, 1) * .6
    hub = np.clip(1.3 - r / .13, 0, 1)
    return over(paint(np.maximum.reduce([blade, rim, ring, hub]), FOAM, 6), out)


def glebiny_murena(phase=0.0):
    """A moray made of water: a long body in waves, jaws wide open; it swims to the right."""
    w, h = 128, 64
    skin, light, dark, belly = (34, 170, 190), (118, 238, 228), (12, 92, 124), (206, 252, 242)
    swing = [(x, .16 * math.sin(3.4 * x + phase * TURN + .6) * (1 - .55 * max(0, x))) for x in np.linspace(-.94, .5, 15)]
    under = [(x, y + .16) for x, y in swing[4:]]
    fin = [(x, y - .3 - .1 * (k % 2)) for k, (x, y) in enumerate(swing[1:])] + [(x, y) for x, y in reversed(swing[1:])]
    hx, hy = swing[-1]
    def at(points):
        return [(hx + x, hy + y) for x, y in points]
    parts = [(light, fin), (skin, swing, (.12, .5)), (belly, under, (.03, .13)), (dark, [(x, y - .13) for x, y in swing[2:]], (.03, .06))]
    parts += [(dark, at([(.0, .1), (.28, .3), (.4, .5), (.2, .52), (-.02, .34)]), "soft"), (skin, at([(-.12, -.3), (.1, -.42), (.36, -.34), (.49, -.12), (.3, -.02), (.12, .08), (-.1, .22)]), "soft"),
              ((168, 40, 74), at([(.06, .06), (.32, -.02), (.3, .28), (.1, .26)])), (skin, at([(-.08, .16), (.12, .24), (.34, .36), (.4, .48), (.16, .5), (-.1, .36)]), "soft"),
              ((255, 255, 245), at([(.34, -.06), (.39, -.06), (.36, .13)])), ((255, 255, 245), at([(.23, -.02), (.28, -.03), (.25, .12)])), ((255, 255, 245), at([(.3, .36), (.35, .38), (.34, .2)])), ((255, 255, 245), at([(.19, .32), (.24, .33), (.22, .18)])),
              ((255, 226, 110), (hx + .2, hy - .22, .055, .1)), ((20, 24, 44), (hx + .21, hy - .22, .02, .07)), (light, at([(-.06, -.3), (.06, -.62), (.12, -.38)]))]
    return drawn(w, parts, h, glow=((255, 226, 110),))


# ---------------------------------------------------------------- 71 the siren: a song over the lagoon

def stroke(u, v, points, thick):
    """How far inside a line of changing thickness every pixel lies, 0..1; `thick` runs along the points."""
    out = np.zeros_like(u)
    for (ax, ay), (bx, by), ta, tb in zip(points, points[1:], thick, thick[1:]):
        dx, dy = bx - ax, by - ay
        t = np.clip(((u - ax) * dx + (v - ay) * dy) / max(dx * dx + dy * dy, 1e-9), 0, 1)
        out = np.maximum(out, 1 - np.hypot(u - ax - t * dx, v - ay - t * dy) / (ta + (tb - ta) * t))
    return np.clip(out, 0, 1)


def glebiny_nuta():
    """Two notes under one beam."""
    body, light = (44, 204, 204), (168, 250, 238)
    return halo(drawn(48, [(body, [(-.32, -.62), (-.32, .5)], .15), (body, [(.62, -.8), (.62, .32)], .15), (body, [(-.4, -.72), (.7, -.92), (.7, -.56), (-.4, -.36)]), (light, [(-.34, -.62), (.62, -.8)], .08),
                           (body, (-.5, .56, .33, .27)), (body, (.44, .38, .33, .27)), (light, (-.58, .48, .13, .08)), (light, (.36, .3, .13, .08))]), (120, 250, 240), 3, .5)


def glebiny_nuta_r():
    """One rosy note with its flag."""
    body, light = (255, 112, 168), (255, 206, 224)
    return halo(drawn(48, [(body, [(.12, -.84), (.12, .5)], .16), (body, [(.12, -.84), (.42, -.56), (.6, -.2), (.44, .1), (.42, -.2), (.12, -.4)]), (body, (-.12, .56, .38, .3)), (light, (-.22, .47, .14, .09)),
                           (light, [(.12, -.7), (.12, .3)], .06)]), (255, 170, 210), 3, .5)


def glebiny_serce():
    """A heart, glossy like a sweet."""
    red, light = (255, 92, 142), (255, 214, 226)
    return halo(drawn(48, [(red, [(0, .88), (-.6, .3), (-.9, -.12), (-.86, -.56), (-.5, -.8), (-.16, -.7), (0, -.42), (.16, -.7), (.5, -.8), (.86, -.56), (.9, -.12), (.6, .3)], "soft"),
                           (light, [(-.62, -.42), (-.44, -.62), (-.24, -.6), (-.4, -.44), (-.52, -.2)], "soft"), (light, (-.6, -.02, .07, .08))]), (255, 150, 190), 3, .45)


def glebiny_pieciolinia():
    """A round of music: five lines around the singer with notes on them."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    wave = .018 * np.sin(7 * a)
    lines = np.zeros((n, n))
    for k in range(5):
        lines = np.maximum(lines, np.clip(1.3 - np.abs(r - .54 - .095 * k - wave) / .024, 0, 1) * (.8 + .05 * k))
    for k in range(4):
        off = np.angle(np.exp(1j * (a - k * TURN / 4 - .2)))
        lines = np.maximum(lines, np.where((np.abs(off) * r < .014) & (r > .54) & (r < .93), .8, 0))
    out = paint(np.maximum(lines, .4 * soft(r, .36, .56) * (r < .95)), LAGOON)
    rng = random.Random(9)
    for k in range(12):
        at, line = (k + .5) * TURN / 12, .54 + .095 * rng.choice((0, 1, 1, 2, 3, 3, 4))
        x, y = line * math.cos(at), line * math.sin(at)
        ax, ay = math.cos(at), math.sin(at)
        head = np.hypot((u - x) * -ay + (v - y) * ax, ((u - x) * ax + (v - y) * ay) * 1.35) < .074
        stem = (np.abs((u - x) * -ay + (v - y) * ax - .06) < .019) & ((u - x) * ax + (v - y) * ay > 0) & ((u - x) * ax + (v - y) * ay < .24)
        flag = (np.abs(((u - x) * ax + (v - y) * ay - .2) + ((u - x) * -ay + (v - y) * ax - .06) * .9) < .036) & ((u - x) * -ay + (v - y) * ax > .06) & ((u - x) * -ay + (v - y) * ax < .17)
        out[(head | stem | flag) & (r < 1)] = (1, .5, .7, 1) if k % 2 else (1, .97, .8, 1)
    return out


def glebiny_laguna():
    """A lagoon seen from above: a rim of sand and foam, light that dances on the bottom, water lilies."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    rim = .93 + .04 * np.sin(4 * a + 1) + .02 * np.sin(9 * a)
    t = r / rim
    out = np.zeros((n, n, 4))
    step = np.round((t + .03 * np.sin(7 * a + 5 * r)) * 8) / 8
    for i, line in enumerate(((12, 24, 52, 150, 240), (128, 178, 220, 246, 214), (158, 190, 210, 232, 158))):
        out[..., i] = np.interp(np.clip(step, 0, 1), (0, .45, .75, .87, .95), line) / 255
    out[..., 3] = (t < 1) * .96
    points = np.random.default_rng(6).uniform(-1, 1, (34, 2))
    near = np.sort(np.stack([np.hypot(u - x, v - y) for x, y in points]), axis=0)
    out[(near[1] - near[0] < .035) & (t < .8)] = (.72, 1, .95, .96)
    out[(np.abs(t - .87) < .025 + .012 * np.sin(13 * a))] = (1, 1, 1, 1)
    for x, y, size in ((-.46, -.4, .17), (.52, -.2, .13), (.12, .56, .16), (-.55, .28, .11)):
        d, b = np.hypot(u - x, v - y) / size, np.arctan2(v - y, u - x)
        pad = (d < 1) & ~(np.abs(b - .7) < .28)
        out[pad] = (.2, .62, .38, 1)
        out[pad & (d > .84)] = (.13, .46, .32, 1)
        petal = d < .5 + .16 * np.cos(6 * b)
        out[petal] = (1, .62, .78, 1)
        out[petal & (d < .36)] = (1, .84, .9, 1)
        out[d < .16] = (1, .86, .36, 1)
    return out


CLEF = ((-.36, .8), (-.2, .95), (.08, .93), (.22, .76), (.18, .5), (.06, 0), (-.06, -.46), (-.02, -.8), (.18, -.95), (.32, -.78), (.24, -.5), (-.06, -.24), (-.44, .04), (-.6, .32), (-.44, .58),
        (-.04, .68), (.4, .58), (.56, .34), (.42, .12), (.12, .06), (-.14, .16), (-.22, .34), (-.1, .48))


def glebiny_klucz():
    """A treble clef of water with a rim of light."""
    w, h = 64, 96
    u, v = plane(w, h)
    x = u * w / h * 1.42
    points = spline([(.88 * x, .88 * y) for x, y in CLEF], closed=False, steps=6)
    s = np.linspace(0, 1, len(points))
    thick = [.055 + .055 * math.sin(math.pi * min(1, t * 1.15)) ** .8 + .02 * math.sin(t * 25) for t in s]
    inside = stroke(x, v, points, thick)
    dot = np.clip(1 - np.hypot(x + .28, v - .7) / .12, 0, 1)
    heat = np.maximum(inside, dot)
    out = paint(np.where(heat > 0, .4 + .55 * heat + .12 * np.where((x + v * .3) % .3 < .05, 1, 0), 0), LAGOON)
    dark = (blur((heat > 0).astype(float), 1.2) > .08) & (heat <= 0)
    out[dark] = (.02, .24, .38, .95)
    return halo(out, (150, 255, 244), 4, .55)


# ---------------------------------------------------------------- 72 the monk: pearls on a string

def glebiny_tarcza():
    """A shield of mother of pearl: ribs like a shell, a rim of small pearls, a large one in the middle."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    rib = np.abs(np.mod(a * 16 / TURN, 1) - .5) * 2
    light = np.clip(.62 - .3 * u - .36 * v + .22 * rib - .1 * np.cos(r * 24), 0, 1)
    out = paint(np.where(r < .84, .3 + .66 * np.round(light * 7) / 7, 0), NACRE)
    sheen = iridescent(a / TURN * 2 + r * .8)
    out[..., :3] = np.where((r < .84)[..., None], out[..., :3] * .74 + sheen * .26, out[..., :3])
    out[(np.abs(r - .8) < .045)] = (.96, .74, .3, 1)
    out[(np.abs(r - .8) < .014)] = (1, .94, .62, 1)
    out[(np.abs(r - .42) < .02)] = (.96, .74, .3, 1)
    small = resized(pearl(48, 4), 16, 16)
    for k in range(16):
        x, y = round((.885 * math.cos(k * TURN / 16) + 1) * n / 2 - 8), round((.885 * math.sin(k * TURN / 16) + 1) * n / 2 - 8)
        x, y = min(max(x, 0), n - 16), min(max(y, 0), n - 16)
        out[y:y + 16, x:x + 16] = over(small, out[y:y + 16, x:x + 16])
    middle = resized(pearl(48, 4), 32, 32)
    out[32:64, 32:64] = over(middle, out[32:64, 32:64])
    return out


def pearl_string():
    """A quarter of a string of pearls, 24 pixels from the middle of the model, a golden one at its end."""
    parts = []
    for k in range(6):
        angle = 7.5 + 15 * k
        x, z, half = 8 + 21 * math.sin(math.radians(angle)), 8 - 21 * math.cos(math.radians(angle)), 2.5
        first, second = (GOLD, YELLOW) if k == 5 else ((CREAM, LIGHT) if k % 2 else (LILAC, CREAM))
        turn = ("y", -angle)
        o = (x, 8, z)
        parts += [box((x - half, 8 - half + .5, z - half + .5), (x + half, 8 + half - .5, z + half - .5), first, turn, origin=o), box((x - half + .5, 8 - half, z - half + .5), (x + half - .5, 8 + half, z + half - .5), first, turn, origin=o),
                  box((x - half + .5, 8 - half + .5, z - half), (x + half - .5, 8 + half - .5, z + half), first, turn, origin=o), box((x - 1.4, 8 + half - .3, z - 1.4), (x + .4, 8 + half + .15, z + .4), second, turn, True, origin=o)]
    return parts


# ---------------------------------------------------------------- 73 the harpooner: a rope, a hook and what swims below

def harpoon():
    """A harpoon, its barbed point ahead, the rope tied behind the blade."""
    parts = [box((7.1, 7.1, -4), (8.9, 8.9, 32), WOOD, texture="w"), box((6.7, 6.7, 26), (9.3, 9.3, 28), RUST, texture="w"), box((6.5, 6.5, 2), (9.5, 9.5, 5), SAND), box((6.6, 6.6, 6), (9.4, 9.4, 8), SAND),
             box((6.6, 6.6, -7), (9.4, 9.4, -2), IRON, texture="w"), box((6.7, 7.2, -13), (9.3, 8.8, -6.6), TURQ), box((7.2, 7.4, -16), (8.8, 8.6, -12.6), LIGHT, glow=True)]
    for side in (-1, 1):
        parts += [box((8 + side * 2.2 - 1, 7.3, -9), (8 + side * 2.2 + 1, 8.7, -2.6), AQUA, ("y", side * 26), origin=(8 + side * 1.4, 8, -9)),
                  box((7.4, 8 + side * 2 - .8, -8), (8.6, 8 + side * 2 + .8, -3), TURQ, ("x", -side * 24), origin=(8, 8 + side * 1.2, -8))]
    return parts


def rope():
    """A piece of rope, twisted."""
    parts = [box((7.2, 7.2, 0), (8.8, 8.8, 16), SAND)]
    for k in range(4):
        parts.append(box((6.9, 6.9, 1 + 4 * k), (9.1, 9.1, 2.6 + 4 * k), WOOD, ("z", 22 * k), texture="w"))
    return parts


def fin():
    """The fin of a shark that swims just below the ground, the way ahead at the front, foam where it cuts the water."""
    parts = []
    for k, (y, front, back) in enumerate(((7, 0, 18), (10, 2, 17), (13, 4.6, 16.4), (16, 7.4, 16.2), (19, 10.2, 16.4), (22, 12.8, 17))):
        half = 1.9 - .2 * k
        parts += [box((8 - half, y, front), (8 + half, y + 3.1, back), SHARK, texture="w"), box((8 - half - .1, y, front - .6), (8 + half + .1, y + 3.1, front + 1.2), SHARK_D, texture="w")]
    return parts + [box((4.8, 7, -4), (11.2, 8.8, 2), LIGHT), box((3, 7, 0), (6.4, 8.6, 14), CREAM), box((9.6, 7, 0), (13, 8.6, 14), CREAM), box((1.4, 7, 10), (4, 8, 26), AQUA), box((12, 7, 10), (14.6, 8, 26), AQUA)]


def shark(gape):
    """A shark in the middle of its leap, its nose to the right; `gape` is how far its jaw hangs down."""
    parts = []
    for x0, x1, low, high, half in ((-10, -3, 6, 10.4, 1.9), (-4, 5, 4, 12.4, 3.3), (4, 14, 2, 14, 4.6), (13, 21, 2.6, 14.2, 4.7)):
        parts += [box((x0, low + (high - low) * .38, 8 - half), (x1, high, 8 + half), SHARK, texture="w"), box((x0, low, 8 - half + .5), (x1, low + (high - low) * .42, 8 + half - .5), BELLY, texture="w"),
                  box((x0, high - .6, 8 - half * .5), (x1, high + .5, 8 + half * .5), SHARK_D, texture="w")]
    # Head and nose, the gums and teeth of the upper jaw.
    parts += [box((20, 7.4, 3.6), (27, 14, 12.4), SHARK, texture="w"), box((26, 8.6, 4.8), (31, 12.8, 11.2), SHARK, texture="w"), box((20, 13.8, 5.6), (27.6, 14.6, 10.4), SHARK_D, texture="w"), box((19.6, 6.6, 4), (27.4, 7.8, 12), GUM, texture="w")]
    for k in range(4):
        for z in (4.1, 10.9):
            parts.append(box((20.6 + 1.8 * k, 5.2, z), (21.8 + 1.8 * k, 6.8, z + 1), TOOTH, texture="w"))
    for z in (5.6, 7.5, 9.4):
        parts.append(box((26.6, 5.2, z), (27.6, 6.8, z + 1.1), TOOTH, texture="w"))
    # The lower jaw on its hinge.
    turn, hinge = ("z", -gape), (19.6, 5.2, 8)
    parts += [box((17, 1.6, 4), (26, 4.2, 12), BELLY, turn, texture="w", origin=hinge), box((18.6, 4.1, 4.5), (25.6, 5, 11.5), GUM, turn, texture="w", origin=hinge)]
    for k in range(3):
        for z in (4.4, 10.6):
            parts.append(box((20.6 + 1.9 * k, 4.8, z), (21.7 + 1.9 * k, 6.4, z + 1), TOOTH, turn, texture="w", origin=hinge))
    for z in (6, 8.8):
        parts.append(box((24.6, 4.8, z), (25.6, 6.6, z + 1.1), TOOTH, turn, texture="w", origin=hinge))
    for side in (-1, 1):
        at = 8 + side * 4.4
        parts += [box((22.4, 10.2, at - .5), (24.6, 12.4, at + .5), INK), box((23.6, 11.4, at - .6), (24.4, 12.2, at + .6), LIGHT, glow=True)]
        parts += [box((14.4 + 2 * k, 5.6, 8 + side * 4.7 - .3), (15.2 + 2 * k, 10.6, 8 + side * 4.7 + .3), SHARK_D, texture="w") for k in range(3)]
        z0, z1 = (11.6, 21) if side > 0 else (-5, 4.4)
        parts.append(box((8, 3, z0), (13, 4.6, z1), SHARK_D, ("y", -side * 24), texture="w", origin=(10, 4, 8 + side * 4)))
    # Fins on its back and the tail.
    for k, (y, front, back) in enumerate(((14, 5, 14), (16.4, 4, 11.6), (18.8, 2.8, 9), (21, 1.8, 6.4))):
        parts.append(box((front, y, 7.1), (back, y + 2.6, 8.9), SHARK_D, texture="w"))
    return parts + [box((-14, 9, 7.1), (-9, 20, 8.9), SHARK_D, ("z", 24), texture="w", origin=(-10, 9, 8)), box((-13, 1, 7.2), (-9.4, 8, 8.8), SHARK_D, ("z", -26), texture="w", origin=(-10, 8, 8))]


# ---------------------------------------------------------------- 74 the king of the tide: the hand of the ocean

def glebiny_znak():
    """The seal of the king: a golden trident between two waves in a ring of water."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    heat = np.where(r < .95, .2 + .12 * soft(r, .2, .9), 0)
    for reach, wide, strong in ((.92, .035, .95), (.72, .022, .7)):
        heat = np.maximum(heat, np.clip(1 - np.abs(r - reach) / wide, 0, 1) * strong)
    crest = .82 + .055 * np.sin(12 * a) * np.cos(6 * a)
    heat = np.maximum(heat, np.clip(1 - np.abs(r - crest) / .03, 0, 1) * .8)
    for side in (-1, 1):
        for k in range(3):
            y = .02 + .2 * k + .05 * np.sin(u * 17 + k)
            heat = np.maximum(heat, np.where((side * u > .22) & (r < .66), np.clip(1 - np.abs(v - y) / .035, 0, 1) * .62, 0))
    out = paint(heat, LAGOON)
    gold = np.zeros((n, n))
    for points, thick in ((((0, .62), (0, -.52)), (.05, .05)), (((0, -.4), (0, -.66)), (.09, .01)), (((-.3, -.2), (0, -.14), (.3, -.2)), (.05, .055, .05)), (((-.3, -.2), (-.32, -.42), (-.27, -.62)), (.05, .06, .01)),
                          (((.3, -.2), (.32, -.42), (.27, -.62)), (.05, .06, .01)), (((-.1, .1), (.1, .1)), (.045, .045)), (((-.08, .6), (.08, .6)), (.05, .05))):
        gold = np.maximum(gold, stroke(u, v, points, thick))
    dark = (blur((gold > 0).astype(float), 1.3) > .06)
    out[dark] = (.05, .16, .34, 1)
    return over(paint(np.where(gold > 0, .5 + .5 * gold, 0), BRASS), out)


def hand(curl, thumb):
    """A hand of water on its wrist, the palm to whoever stands behind the companion. `curl` is how far each of the three
    parts of its fingers bends, from the palm to the tip."""
    parts = [box((1.4, -16, 3), (14.6, -5, 13), TEAL), box((-.4, -14.6, 1.6), (16.4, -11.6, 14.4), LIGHT), box((.6, -10, 2.4), (15.4, -7.6, 13.6), AQUA), box((-2.6, -6, 3.6), (18.6, 12, 12.4), TURQ), box((-1.6, -7, 4), (17.6, 13, 12), TURQ),
             box((-.6, -3.6, 12), (6.4, 6.4, 13), AQUA), box((8.6, 5, 12), (16.8, 10.6, 12.9), AQUA), box((1, 8.4, 3), (15, 10.4, 4), LIGHT)]
    for k, (x, long, spread) in enumerate(((-2.8, .84, 9), (2.7, .98, 3), (8.1, 1.01, -3), (13.5, .92, -9))):
        y, z, bend = 12.0, 8.0, 0.0
        for i, (length, half) in enumerate(((7.6, 2.1), (6.4, 2.1), (5.4, 2.0)) if thumb else ((7.6, 2.55), (6.4, 2.35), (5.4, 2.1))):
            bend += curl[i]
            length *= long
            lean = spread * (1 if curl[0] < 20 else 0) * (.35 + .3 * i)
            x0, x1 = x + 2.45 - half + lean * -.22, x + 2.45 + half + lean * -.22
            colour, wider = ((TURQ, AQUA, TEAL) if thumb else (TURQ, TURQ, AQUA))[i], .05 if thumb else .25
            turn = ("x", round(bend, 1))
            parts.append(box((x0, y - .8, z - half), (x1, y + length, z + half), colour, turn, origin=((x0 + x1) / 2, y, z)))
            parts.append(box((x0 - wider, y - 1, z - half - .25), (x1 + wider, y + .8, z + half + .25), LIGHT if i else TEAL, turn, origin=((x0 + x1) / 2, y, z)))
            y, z = y + length * math.cos(math.radians(bend)), z + length * math.sin(math.radians(bend))
    # The thumb: out to the side when the hand is open, across the fingers of a fist, which have the dark of the sea between them.
    if thumb:
        parts += [box((-2.3, 2, 12.2), (18.3, 12.9, 12.8), NAVY), box((-2.3, 12.4, 4.4), (18.3, 13.4, 12.8), NAVY), box((3.4, -1.4, 17), (18, 4, 21.6), AQUA), box((1.8, -.6, 17.4), (4.6, 3.4, 21.2), LIGHT), box((14, -2.4, 11), (19.4, 3.6, 20), TURQ)]
    else:
        parts += [box((16, -4.6, 5.4), (22, 5, 11.6), TURQ, ("z", -42), origin=(17, -3, 8.5)), box((20.8, 1.6, 6), (26, 9.6, 11), AQUA, ("z", -20), origin=(22, 2, 8.5))]
    return parts


PICTURES = {
    "glebiny_rafa": (lambda: swatches(REEF, .04, glow=(LIGHT,)), 1, 0),
    "glebiny_perla": (glebiny_perla, 1, 0),
    "glebiny_iks": (glebiny_iks, 1, 0),
    "glebiny_iks_pek": (glebiny_iks_pek, 1, 0),
    "glebiny_igla": (glebiny_igla, 1, 0),
    "glebiny_smuga": (glebiny_smuga, 1, 0),
    "glebiny_ciecie": (glebiny_ciecie, 1, 0),
    "glebiny_szklo": (glebiny_szklo, 1, 0),
    "glebiny_konik": (glebiny_konik, 1, 0),
    "glebiny_traba": (glebiny_traba, 3, 2),
    "glebiny_wrak": (lambda: swatches(WRECK, .05, 7, glow=(TOOTH, LAVA, FIRE)), 1, 0),
    "glebiny_banka": (glebiny_banka, 1, 0),
    "glebiny_banka_p": (glebiny_banka_p, 1, 0),
    "glebiny_klosz": (glebiny_klosz, 1, 0),
    "glebiny_klosz_s": (glebiny_klosz_s, 1, 0),
    "glebiny_meduzka": (glebiny_meduzka, 1, 0),
    "glebiny_puls": (glebiny_puls, 1, 0),
    "glebiny_parzydelka": (glebiny_parzydelka, 1, 0),
    "glebiny_ksiezyc": (glebiny_ksiezyc, 1, 0),
    "glebiny_nur": (glebiny_nur, 3, 2),
    "glebiny_luk": (glebiny_luk, 1, 0),
    "glebiny_wybuch_rafy": (glebiny_wybuch_rafy, 1, 0),
    "glebiny_zolw_wir": (glebiny_zolw_wir, 1, 0),
    "glebiny_klap": (glebiny_klap, 1, 0),
    "glebiny_ton": (glebiny_ton, 1, 0),
    "glebiny_kregi": (glebiny_kregi, 1, 0),
    "glebiny_raz": (lambda: number(ONE), 1, 0),
    "glebiny_dwa": (lambda: number(TWO), 1, 0),
    "glebiny_trzeci": (lambda: number(THREE), 1, 0),
    "glebiny_latajaca": (glebiny_latajaca, 1, 0),
    "glebiny_lawica": (glebiny_lawica, 1, 0),
    "glebiny_tecza": (glebiny_tecza, 1, 0),
    "glebiny_chlup": (glebiny_chlup, 3, 2),
    "glebiny_wir": (glebiny_wir, 1, 0),
    "glebiny_trzy": (glebiny_trzy, 1, 0),
    "glebiny_dysk": (glebiny_dysk, 1, 0),
    "glebiny_murena": (glebiny_murena, 3, 2),
    "glebiny_nuta": (glebiny_nuta, 1, 0),
    "glebiny_nuta_r": (glebiny_nuta_r, 1, 0),
    "glebiny_serce": (glebiny_serce, 1, 0),
    "glebiny_pieciolinia": (glebiny_pieciolinia, 1, 0),
    "glebiny_laguna": (glebiny_laguna, 1, 0),
    "glebiny_klucz": (glebiny_klucz, 1, 0),
    "glebiny_tarcza": (glebiny_tarcza, 1, 0),
    "glebiny_znak": (glebiny_znak, 1, 0),
}


def models():
    reef, both = {"s": "glebiny_rafa"}, {"s": "glebiny_rafa", "w": "glebiny_wrak"}
    made = {name: (reef, parts) for name, parts in (
        ("glebiny_muszla", shell()), ("glebiny_malz_g", clam_lid()), ("glebiny_malz_d", clam_bowl()),
        ("glebiny_kopia", lance()), ("glebiny_okruch", chip()), ("glebiny_daszek", canopy()), ("glebiny_korona", coral_crown()),
        ("glebiny_koral_a", coral_branch()), ("glebiny_koral_b", coral_tubes()), ("glebiny_koral_c", coral_brain()), ("glebiny_koral_d", coral_fan()))}
    made |= {name: (both, parts) for name, parts in (
        ("glebiny_kokos", coconut()), ("glebiny_lupina", coconut_half()), ("glebiny_wulkan", volcano()), ("glebiny_lawa", lava_bomb()),
        ("glebiny_szczypce_o", claw(False)), ("glebiny_szczypce_z", claw(True)), ("glebiny_szczypce_op", mirrored(claw(False))), ("glebiny_szczypce_zp", mirrored(claw(True))),
        ("glebiny_slepia", crab_eyes()), ("glebiny_mina", sea_mine()), ("glebiny_kotwica", anchor()), ("glebiny_lancuch", chain()), ("glebiny_dziob", ship()), ("glebiny_deska", plank()), ("glebiny_trojzab", trident()), ("glebiny_sznur", pearl_string()),
        ("glebiny_harpun", harpoon()), ("glebiny_lina", rope()), ("glebiny_pletwa", fin()), ("glebiny_rekin", shark(34)), ("glebiny_rekin_z", shark(2)),
        ("glebiny_dlon_a", hand((-4, 5, 7), False)), ("glebiny_dlon_b", hand((34, 36, 34), False)), ("glebiny_dlon_c", hand((84, 88, 74), True)))}
    # Pictures that turn to the viewer, and those that stand on the ground.
    for name in ("glebiny_perla", "glebiny_iks", "glebiny_iks_pek", "glebiny_meduzka", "glebiny_ksiezyc", "glebiny_wybuch_rafy",
                 "glebiny_banka", "glebiny_banka_p", "glebiny_raz", "glebiny_dwa", "glebiny_trzeci", "glebiny_dysk",
                 "glebiny_nuta", "glebiny_nuta_r", "glebiny_serce", "glebiny_tarcza"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["glebiny_igla"] = ({"t": "glebiny_igla"}, crossed("t", .333))
    made["glebiny_smuga"] = ({"t": "glebiny_smuga"}, crossed("t", .5))
    made["glebiny_ciecie"] = ({"t": "glebiny_ciecie"}, strip("t", 1, .25), UPRIGHT)
    made |= {name: ({"t": name}, bell()) for name in ("glebiny_klosz", "glebiny_klosz_s")}
    made["glebiny_puls"] = ({"t": "glebiny_puls"}, flat("t"))
    made["glebiny_parzydelka"] = ({"t": "glebiny_parzydelka"}, standing("t", 2, 14, 0, 16, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["glebiny_nur"] = ({"t": "glebiny_nur"}, standing("t", 0, 16, 8, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["glebiny_luk"] = ({"t": "glebiny_luk"}, swath("t"))
    for name in ("glebiny_zolw_wir", "glebiny_ton", "glebiny_kregi", "glebiny_wir", "glebiny_pieciolinia", "glebiny_laguna", "glebiny_znak"):
        made[name] = ({"t": name}, flat("t"))
    made["glebiny_klap"] = ({"t": "glebiny_klap"}, strip("t", 1.5, 1), UPRIGHT)
    made["glebiny_latajaca"] = ({"t": "glebiny_latajaca"}, strip("t", 1.333, 1), UPRIGHT)
    for name in ("glebiny_lawica", "glebiny_murena"):
        made[name] = ({"t": name}, strip("t", 2, 1), UPRIGHT)
    for name, wide, high in (("glebiny_tecza", 2, 1), ("glebiny_chlup", 1.5, 1)):
        made[name] = ({"t": name}, standing("t", 8 - 8 * wide, 8 + 8 * wide, 8, 8 + 16 * high, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["glebiny_klucz"] = ({"t": "glebiny_klucz"}, standing("t", 0, 16, 8, 32, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["glebiny_trzy"] = ({"t": "glebiny_trzy"}, crossed("t", .5))
    made["glebiny_szklo"] = ({"t": "glebiny_szklo"}, tilted("t"))
    made["glebiny_konik"] = ({"t": "glebiny_konik"}, *alongside("t"))
    made["glebiny_traba"] = ({"t": "glebiny_traba"}, standing("t", 2.67, 13.33, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    return made
