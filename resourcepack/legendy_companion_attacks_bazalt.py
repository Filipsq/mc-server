"""Shapes of the companions of the basalt rifts: black rock and what glows inside it. See `legendy_companion_attacks.py`.

Whatever is hard here (heads, anvils, columns, meteors) is made of boxes in the colours of one picture, `bazalt_skala`;
fire, lava, ash and signs are pictures.
"""

import math
import random

import numpy as np

from legendy_attack_kit import (LEAN, TURN, UPRIGHT, alongside, blur, box, cracks, crescent, crossed, drawn, fbm, flame, flat, grid, halo, mirrored,
                                noise, over, paint, pen, plane, puff, recolored, ribbon, sheet_of, shining, soft, spline, standing, star, strip, swatches,
                                swath, swept, tilted, tone)

# From the faint outer edge to the hot core.
EMBER = ((0, 96, 8, 6, 0), (.12, 124, 14, 8, .55), (.3, 192, 34, 10, .92), (.5, 246, 100, 20, 1), (.7, 255, 178, 46, 1), (.87, 255, 230, 120, 1), (1, 255, 252, 224, 1))
BLOOD = ((0, 70, 2, 10, 0), (.12, 96, 6, 14, .55), (.32, 160, 12, 22, .92), (.55, 226, 34, 26, 1), (.76, 255, 110, 54, 1), (.9, 255, 206, 140, 1), (1, 255, 250, 232, 1))
ASHES = ((0, 26, 23, 27, 0), (.14, 36, 32, 38, .7), (.36, 58, 52, 60, .94), (.6, 92, 84, 92, 1), (.82, 142, 132, 136, 1), (1, 198, 188, 186, 1))
STEAM = ((0, 150, 146, 160, 0), (.14, 160, 156, 170, .45), (.4, 196, 192, 204, .8), (.7, 232, 230, 236, .95), (1, 255, 255, 255, 1))

# The swatches of `bazalt_skala`, in this order.
ROCK = ((60, 53, 68), (90, 81, 100), (40, 35, 47), (71, 57, 87), (255, 130, 30), (255, 216, 96), (208, 46, 24), (255, 247, 212),
        (142, 32, 38), (240, 231, 212), (126, 124, 138), (226, 168, 52), (92, 24, 34), (118, 110, 112), (24, 21, 29), (104, 64, 40))
BASALT, PALE, DEEP, VIOLET, ORANGE, YELLOW, RED, HOT, CRIMSON, BONE, IRON, GOLD, WINE, ASH, INK, WOOD = range(16)
SHINING = (ORANGE, YELLOW, RED, HOT)


def bazalt_skala():
    """The colours of all the boxes. Every patch is lighter along its upper and left edge, where a box begins, so that even
    what shines, and gets no light from the game, still shows its edges."""
    out = swatches(ROCK, glow=SHINING)
    for k in range(16):
        x, y = k % 4 * 8, k // 4 * 8
        shade = np.ones((8, 8))
        if k == BONE:  # smoother than stone
            patch = out[y:y + 8, x:x + 8, :3]
            patch[:] = patch * .4 + patch.mean((0, 1)) * .6
        if k in SHINING:
            shade -= np.linspace(0, .2, 8)[:, None]
        shade[0], shade[1:, 0] = 1.2, shade[1:, 0] * 1.08
        rgb = out[y:y + 8, x:x + 8, :3] * shade[..., None]
        out[y:y + 8, x:x + 8, :3] = np.clip(rgb + np.maximum(rgb - 1, 0).sum(-1, keepdims=True) * .5 + (shade[..., None] > 1.1) * .05, 0, 1)
    return out


# ---------------------------------------------------------------- boxes

def b(frm, to, patch, turn=None, origin=None):
    """A box; the glowing colours of the rock shine by themselves, and it turns around its middle unless told otherwise."""
    middle = tuple((p + q) / 2 for p, q in zip(frm, to))
    return box(frm, to, patch, turn, glow=patch in SHINING, origin=origin or middle)


def both(half):
    """One half of a thing and its mirror image."""
    return half + mirrored(half)


def sideways(elements):
    """The same boxes looking to the right instead of ahead, so that `swing` opens jaws and lets hammers fall."""
    way = {"north": "east", "east": "south", "south": "west", "west": "north", "up": "up", "down": "down"}
    out = []
    for e in elements:
        (x, y, z), (x1, y1, z1) = e["from"], e["to"]
        one = dict(e, **{"from": [round(16 - z1, 3), y, x], "to": [round(16 - z, 3), y1, x1]})
        one["faces"] = {way[side]: f for side, f in e["faces"].items()}
        if "rotation" in e:
            r = e["rotation"]
            axis, angle = {"x": ("z", r["angle"]), "z": ("x", -r["angle"]), "y": ("y", r["angle"])}[r["axis"]]
            ox, oy, oz = r["origin"]
            one["rotation"] = {"axis": axis, "angle": angle, "origin": [round(16 - oz, 3), oy, ox]}
        out.append(one)
    return out


def upright(texture, wide, high=1.0, left=False):
    """A picture that stands on the ground, `wide` x `high` blocks, in full light (needs `UPRIGHT`); `left` turns it round."""
    seen, other = ((16, 0, 0, 16), (0, 16, 16, 0)) if left else ((0, 0, 16, 16), (16, 16, 0, 0))
    return standing(texture, 8 - 8 * wide, 8 + 8 * wide, 8, 8 + 16 * high, seen, other)


def sign(texture, wide, high, uv=(0, 0, 16, 16)):
    """A picture, or the part `uv` of one, that faces the viewer, `wide` x `high` blocks around the middle (needs `UPRIGHT`)."""
    u0, v0, u1, v1 = uv
    return standing(texture, 8 - 8 * wide, 8 + 8 * wide, 8 - 8 * high, 8 + 8 * high, uv, (u1, v1, u0, v0))


def part(texture, wide, high, uv):
    """Only the part `uv` of a sign, at the place it has in the whole one, so that a sign can appear or break piece by piece."""
    u0, v0, u1, v1 = uv
    x, top = lambda u: 8 + (u - 8) * wide, 8 + (8 - v0) * high
    foot = 8 + (8 - v1) * high
    return [standing(texture, x(u0), x(u1), foot, top, uv, uv)[0], standing(texture, x(16 - u1), x(16 - u0), foot, top, uv, (u1, v1, u0, v0))[1]]


def raised(elements, by=8):
    """The same boxes higher up. A model's middle is at 8, so what is drawn from 0 up stands on the ground only when raised."""
    lift = lambda at: [at[0], round(at[1] + by, 3), at[2]]
    return [dict(e, **{"from": lift(e["from"]), "to": lift(e["to"])}, **({"rotation": dict(e["rotation"], origin=lift(e["rotation"]["origin"]))} if "rotation" in e else {}))
            for e in elements]


def limb(points, sizes, patch, wide, axis="x", middle=8, over=.3):
    """Boxes along a bent line: claws, horns, handles, curls. The points are (z, y) for the axis "x" and (x, y) for "z";
    `sizes` is how thick it is at each point, `wide` how far it reaches along the axis (one number, or one for each point)."""
    out = []
    for k, ((a0, y0), (a1, y1)) in enumerate(zip(points, points[1:])):
        long, thick = math.hypot(a1 - a0, y1 - y0) / 2 + over, (sizes[k] + sizes[k + 1]) / 4
        half = (wide[k] + wide[k + 1]) / 4 if isinstance(wide, (list, tuple)) else wide / 2
        a, y, low, high = (a0 + a1) / 2, (y0 + y1) / 2, middle - half, middle + half
        angle = math.degrees(math.atan2(a1 - a0 if axis == "x" else a0 - a1, y1 - y0))
        frm, to = ((low, y - long, a - thick), (high, y + long, a + thick)) if axis == "x" else ((a - thick, y - long, low), (a + thick, y + long, high))
        out.append(b(frm, to, patch[k] if isinstance(patch, (list, tuple)) else patch, (axis, round(angle, 2))))
    return out


def tipped(elements, axis, angle, origin):
    """Straight boxes tipped over together, as one piece."""
    return [dict(e, rotation={"axis": axis, "angle": angle, "origin": list(origin)}) for e in elements]


def post(x, z, r, y0, y1, patch):
    """A post with its corners cut off, made of straight boxes only, so that it can be `tipped`."""
    return [b((x - r, y0, z - r * .56), (x + r, y1, z + r * .56), patch), b((x - r * .56, y0, z - r), (x + r * .56, y1 - .04, z + r), patch)]


def column(x, z, r, y0, y1, patch, top=None):
    """A six-sided column of basalt, `r` from its middle to a side, with a cap of another colour."""
    out = []
    for low, high, size, colour in ((y0, y1, r, patch), (y1 - .4, y1 + .45, r * .72, top)):
        if colour is not None:
            half = size / math.sqrt(3)
            out += [b((x - size, low, z - half), (x + size, high, z + half), colour),
                    b((x - half, low, z - size), (x + half, high - .03, z + size), colour, ("y", 30)),
                    b((x - half, low, z - size), (x + half, high - .06, z + size), colour, ("y", -30))]
    return out


# ---------------------------------------------------------------- the ground of the rifts

def bazalt_rysy():
    """Broken basalt with lava in the cracks."""
    n, cells = 96, (4, 7, 10, 12)
    dark = tone(np.round(np.clip(cracks(n, 21, 2.9, cells=cells), 0, 1) * 4) / 4, (22, 18, 24), .95)
    line = cracks(n, 21, 1.2, cells=cells)
    return over(paint(np.maximum(line * .96, blur(cracks(n, 21, 1.8, cells=cells), 2) * .5), EMBER, 10), dark)


def gash(h, seed, ends):
    """A crack in the ground from above, lava deep in it; `ends` lets it run out to points, otherwise it goes on and on."""
    w = 32
    u, v = plane(w, h)
    rows = (h, 1)
    jag = noise(rows, (h // 8, 1), seed) * .6 + noise(rows, (h // 4, 1), seed + 1) * .4
    x = u - (jag - .5) * .62
    wide = (.3 + .26 * noise(rows, (h // 8, 1), seed + 2)) * (np.clip(1 - np.abs(v) ** 2.2, 0, 1) ** .7 if ends else 1)
    d = np.abs(x) / np.maximum(wide, 1e-3)
    heat = np.where(d < 1, 1.08 - .78 * d ** 1.3 - .2 * (noise((h, w), (h // 8, 4), seed + 3) > .62), 0)
    return over(paint(heat, EMBER, 9), over(tone((d < 1.7) & (wide > .05), (26, 21, 28)), tone(blur(np.where(d < 1.7, 1, 0), 2.5) * soft(1 - np.abs(u), 0, .3), (255, 90, 20), .4)))


# ---------------------------------------------------------------- 90 the hellhound

def hound():
    """A second head of his, made of fire, without the lower jaw; the jaws hinge on (8, 6, 9)."""
    half = [b((8, 6.6, 3), (13, 15, 13), RED), b((8, 14.6, 4.6), (12, 16.2, 12), ORANGE), b((8, 6.2, -5), (11.4, 10.4, 3.2), ORANGE), b((8, 9.8, -6), (10, 11.8, -3), INK),
            b((9, 10.9, 2.2), (12.8, 13, 3.3), HOT, ("z", 18)), b((8.6, 12.9, 1.8), (13.5, 14.3, 4.2), WINE, ("z", 18)),
            b((10, 14.6, 7), (13.4, 23.4, 10), RED, ("z", -14)), b((10.9, 15.6, 6.7), (12.7, 21, 7.4), YELLOW, ("z", -14)),
            b((9.4, .8, -4.4), (11.1, 6.6, -2.6), HOT), b((10, 4.2, -1.2), (11.1, 6.4, .2), HOT), b((10, 4.6, 1.2), (11.1, 6.4, 2.4), HOT),
            b((12.2, 8, 9), (13.8, 11.6, 19), ORANGE, ("y", -12)), b((12, 12, 10), (13.4, 15, 17.6), YELLOW, ("y", -9)), b((8, 14.4, 11), (10.2, 17.4, 19), YELLOW, ("x", -20)), b((8, 7, 12.6), (12, 13.6, 18), RED)]
    return both(half)


def hound_jaw():
    half = [b((8, 2.6, -4), (10.9, 5.4, 10), ORANGE), b((9.6, 5.2, -3.6), (10.9, 8.4, -2.2), HOT), b((9.9, 5.2, 0), (10.8, 7, 1.2), HOT), b((9.9, 5.2, 2.8), (10.8, 6.8, 4), HOT),
            b((8, 1.4, -1), (10, 2.8, 7), RED), b((10.2, 2.2, 8), (12.8, 6.4, 14), RED, ("y", -10))]
    return both(half) + [b((6.6, 5.2, -3), (9.4, 6.1, 7), WINE)]


def bazalt_ogar(phase=0.0):
    """A hound of flames from the side, at a gallop to the right."""
    far, body, lit, hot = (74,) * 3, (128,) * 3, (182,) * 3, (255,) * 3
    if phase < .5:  # stretched out
        fore, fore2, hind, hind2 = [(.24, .08), (.5, .26), (.84, .38)], [(.2, .1), (.38, .38), (.64, .54)], [(-.48, .06), (-.68, .28), (-.94, .4)], [(-.42, .1), (-.5, .4), (-.76, .58)]
        tail = [(-.54, -.06), (-.76, -.24), (-.97, -.2)]
    else:  # all four legs under him
        fore, fore2, hind, hind2 = [(.26, .08), (.32, .38), (.02, .58)], [(.22, .1), (.12, .34), (-.16, .44)], [(-.48, .06), (-.46, .38), (-.16, .58)], [(-.42, .1), (-.22, .36), (.08, .48)]
        tail = [(-.54, -.06), (-.78, -.14), (-.97, -.4)]
    parts = [(far, fore2, (.15, .07)), (far, hind2, (.19, .07)), (lit, tail, (.18, .03)),
             (body, [(-.62, -.12), (-.24, -.2), (.14, -.24), (.38, -.18), (.38, .12), (.06, .18), (-.26, .08), (-.56, .18)], "soft"),
             (lit, [(-.52, -.1), (-.66, -.36), (-.34, -.18), (-.38, -.44), (-.1, -.2), (-.12, -.52), (.1, -.24), (.1, -.6), (.36, -.34), (.3, -.06)]),
             (body, [(.1, -.22), (.36, -.46), (.56, -.24), (.4, .1), (.24, .14)], "soft"),
             (far, [(.3, -.42), (.22, -.64), (.44, -.52)]),
             ((110,) * 3, [(.52, -.16), (.88, -.08), (.86, .02), (.52, -.04)], "soft"),
             (body, [(.32, -.44), (.46, -.55), (.62, -.5), (.72, -.38), (.96, -.33), (.97, -.2), (.7, -.16), (.42, -.18)], "soft"),
             (far, (.93, -.32, .045, .04)), (lit, [(.4, -.46), (.42, -.65), (.56, -.5)]),
             (hot, [(.84, -.2), (.91, -.21), (.89, -.06)]), (hot, [(.7, -.18), (.76, -.18), (.74, -.09)]), (hot, [(.54, -.4), (.68, -.37), (.58, -.31)]),
             (body, fore, (.17, .08)), (body, hind, (.23, .08)), (lit, fore[-1] + (.08, .045)), (lit, hind[-1] + (.08, .045))]
    return halo(recolored(drawn(96, parts, h=64, glow=(hot,), line=.42), EMBER), (255, 110, 20), 3, .55)


# ---------------------------------------------------------------- 91 the lava hornet

def sting():
    """The end of a hornet, its needle ahead."""
    out = [b((4.6, 4.6, 14), (11.4, 11.4, 18), INK), b((3.8, 3.8, 10.4), (12.2, 12.2, 14), ORANGE), b((4.5, 4.5, 7.2), (11.5, 11.5, 10.4), INK), b((5.3, 5.3, 4.4), (10.7, 10.7, 7.2), GOLD),
           b((6.3, 6.3, -2.4), (9.7, 9.7, 4.4), ORANGE), b((6.9, 6.9, -8.4), (9.1, 9.1, -2.4), YELLOW), b((7.4, 7.4, -14), (8.6, 8.6, -8.4), HOT)]
    return out + [b((7.4, 9, -2), (8.6, 12, 1.4), RED, ("x", 30)), b((7.4, 4, -2), (8.6, 7, 1.4), RED, ("x", -30)), b((9, 7.4, -2), (12, 8.6, 1.4), RED, ("y", -30)), b((4, 7.4, -2), (7, 8.6, 1.4), RED, ("y", 30))]


def bazalt_osa(phase=0.0):
    """One of her swarm."""
    wing, up = (255, 226, 150), phase < .5
    wings = [[(-.12, -.2), (-.5, -.86), (-.05, -.8)], [(.06, -.2), (.2, -.9), (.5, -.62)]] if up else [[(-.12, -.16), (-.8, -.5), (-.46, -.74)], [(.06, -.18), (.62, -.62), (.72, -.32)]]
    return halo(drawn(32, [(wing, wings[0], "soft"), (wing, wings[1], "soft"), ((255, 120, 24), (-.12, .14, .46, .34)), ((36, 28, 34), [(-.2, -.18), (-.06, -.2), (-.06, .5), (-.2, .46)]),
                           ((36, 28, 34), [(-.46, -.04), (-.36, -.12), (-.36, .4), (-.46, .32)]), ((255, 226, 110), [(-.52, .06), (-.96, .22), (-.52, .3)]), ((255, 120, 24), (.44, .06, .26, .26)),
                           ((28, 22, 28), (.54, .02, .09, .12)), ((28, 22, 28), [(.52, -.18), (.7, -.44)], .09)], glow=(wing,)), (255, 120, 20), 2, .6)


def bazalt_plaster():
    """The cells of her nest, drawn by the glow that runs outward."""
    n = 64
    u, v = grid(n)
    r, size = np.hypot(u, v), .19
    q, p_ = u / (size * 1.732), v / (size * 1.5)
    row = np.round(p_)
    best = np.full((n, n), 9.0)
    for dy in (-1, 0, 1):  # the nearest cell and how far its border is
        for dx in (-1, 0, 1):
            cy = row + dy
            cx = np.round(q - .5 * (cy % 2)) + dx + .5 * (cy % 2)
            x, y = np.abs(u - cx * size * 1.732), np.abs(v - cy * size * 1.5)
            best = np.minimum(best, np.maximum(x, x * .5 + y * .866))
    line = soft(best / size, .74, .82)
    drawn_ = (r < .9 + .08 * np.sin(np.arctan2(v, u) * 7)) & (r > .1)
    heat = np.where(drawn_, np.maximum(line * (.62 + .4 * np.cos(r * 9 - 1.4)), .16 * (r > .3) * (noise((n, n), (6, 6), 4) > .5)), 0)
    return paint(heat, EMBER, 9)


def spear():
    """What the swarm becomes: a spear in the stripes of a hornet, its point down, her wings at its end."""
    out = []
    for y0, y1, wide, colour in ((-16, -12.6, 1, HOT), (-12.6, -8.6, 2, HOT), (-8.6, -4.6, 3.4, YELLOW), (-4.6, -.6, 5, YELLOW), (-.6, 3.4, 6.6, ORANGE), (3.4, 6.4, 5, ORANGE), (6.4, 8.6, 3, RED)):
        out += [b((8 - wide, y0, 7), (8 + wide, y1, 9), colour), b((7.02, y0, 8 - wide), (8.98, y1 - .02, 8 + wide), colour)]
    for y0, y1, wide, colour in ((8.6, 11, 2.7, INK), (11, 14, 2.4, ORANGE), (14, 17, 2.1, INK), (17, 20, 2.3, ORANGE), (20, 23, 2.1, INK), (23, 26, 2.3, ORANGE), (26, 29, 1.9, INK), (29, 31.4, 1.2, GOLD)):
        out.append(b((8 - wide, y0, 8 - wide), (8 + wide, y1, 8 + wide), colour))
    for s in (-1, 1):
        for y, tilt, long in ((23, 34, 14), (18.6, 14, 11)):
            x0, x1 = (9.6, 9.6 + long) if s > 0 else (6.4 - long, 6.4)
            x2, x3 = (12, 8 + long) if s > 0 else (8 - long, 4)
            turn = ("z", s * tilt)
            out += [b((x0, y, 7.6), (x1, y + 3.6, 8.4), YELLOW, turn, (8 + s * 1.6, y, 8)), b((x2, y + .8, 7.4), (x3, y + 2.6, 8.6), ORANGE, turn, (8 + s * 1.6, y, 8))]
    return out


# ---------------------------------------------------------------- 92 the lava salamander

def bazalt_kropla():
    """A splash of lava in flight, its thick end ahead."""
    dark, body, lit, hot = (150, 26, 12), (246, 98, 20), (255, 178, 48), (255, 240, 170)
    return halo(drawn(32, [(dark, [(0, -.9), (.5, -.62), (.56, -.1), (.3, .34), (.1, .94), (-.12, .5), (-.34, .3), (-.56, -.12), (-.48, -.64)], "soft"), (body, [(0, -.8), (.4, -.5), (.4, -.06), (.1, .5), (-.24, .16), (-.42, -.2), (-.36, -.56)], "soft"),
                           (lit, (-.04, -.4, .28, .28)), (hot, (-.1, -.5, .13, .12)), (body, (.34, .62, .1, .12)), (body, (-.36, .72, .07, .09))], glow=(body, lit, hot), line=.5), (255, 100, 20), 2, .5)


def molten(n, phase, seed=4, edge=.9, wobble=.09):
    """A pool of lava from above: a bright rim, black crusts that drift, light in between."""
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    rim = edge + wobble * (np.sin(3 * a + seed) * .5 + np.sin(5 * a + 2.3 * seed) * .35 + np.sin(9 * a + seed) * .15) - wobble
    drift = .06 * np.array([math.cos(phase * TURN), math.sin(phase * TURN)])
    x, y = u + drift[0] + .05 * np.sin(v * 7 + phase * TURN), v + drift[1] + .05 * np.sin(u * 6 - phase * TURN)
    rng = np.random.default_rng(seed)
    points = rng.uniform(-1.05, 1.05, (34, 2))
    far = np.sort(np.stack([np.hypot(x - px, y - py) for px, py in points]), axis=0)
    seam = far[1] - far[0]
    heat = np.where(seam < .075, 1 - seam * 4.5, .56 - .5 * soft(seam, .075, .24))
    heat = np.where(seam > .2, .24, heat)
    heat = np.maximum(heat, soft(r, rim - .16, rim - .02) * .95)
    return np.where(r < rim, np.clip(heat, .2, 1), 0), r / rim


CRUST = ((0, 60, 8, 8, 0), (.1, 60, 14, 14, .9), (.26, 66, 34, 40, 1), (.42, 150, 30, 14, 1), (.6, 240, 92, 18, 1), (.8, 255, 176, 46, 1), (.93, 255, 232, 128, 1), (1, 255, 250, 214, 1))


def bazalt_jezioro(phase=0.0):
    """A lake of lava."""
    heat, _ = molten(96, phase)
    return over(paint(heat, CRUST, 12), tone(blur(np.where(heat > 0, 1, 0), 4), (255, 90, 16), .45))


def wave():
    """A wave of lava that rolls ahead and is about to break: a steep back with plates of crust, a hollow front, a crest that
    curls over and drips."""
    out, rng = [], random.Random(8)
    skins = ((CRIMSON, RED, ORANGE, YELLOW, YELLOW, HOT, HOT), (RED, RED, RED, ORANGE, YELLOW, YELLOW, HOT), (CRIMSON, CRIMSON, RED, ORANGE, ORANGE, YELLOW, HOT))
    for k in range(8):
        x0, x1 = -16 + 6 * k, -10 + 6 * k
        up, lip = 1.6 * math.sin(k * 1.9), 1.4 * math.sin(k * 2.7 + 1)
        curl = [(29, 1), (23, 8), (16.5, 15 + up * .5), (8.5, 20.6 + up), (0, 22.4 + up), (-7, 19.8 + up + lip * .4), (-10.4, 14.6 + up + lip), (-9.4, 10.4 + up + lip)]
        out += limb(curl, (4, 5, 5.6, 6, 5.6, 4.6, 3.2, 1.4), skins[(k * 2) % 3], x1 - x0, middle=(x0 + x1) / 2)
        # what is under the skin, deep red below and glowing where the wave hollows out
        out += [b((x0, 0, -1 + lip), (x1, 4, 27), WINE), b((x0, 4, 2 + lip * .6), (x1, 8.4, 22), CRIMSON), b((x0, 8.4, 4), (x1, 13 + up * .5, 17), RED),
                b((x0, 13 + up * .5, 3), (x1, 18.4 + up, 9.6), ORANGE), b((x0 + .8, 3.6, .8 + lip * .6), (x1 - .8, 5, 3), ORANGE), b((x0 + 1, 8, 2.8), (x1 - 1, 9.6, 5), YELLOW)]
        if k % 2:
            out.append(b((x0 + 1.6, 4.2 + up + lip, -10.6), (x1 - 2, 7.4 + up + lip, -8.6), HOT, ("y", 20)))
    for x, z, y, size, turn in ((-9, 24.8, 9.6, 4.4, 47), (4, 21, 12.8, 3.4, 44), (13, 25.6, 8.4, 5, 48), (25, 20.4, 13.6, 4, 43), (-2, 13.2, 21.2, 3, 32), (18, 12, 22.4, 3.6, 30)):
        out.append(b((x - size, y - 1, z - size * .8), (x + size, y + 1, z + size * .8), DEEP if x % 2 else BASALT, ("x", turn)))
    return out


def bazalt_kolo():
    """A salamander that chases her own tail: from above, a wheel of lava."""
    n = 96

    def ring(t):
        a = TURN * (.03 + .86 * t) - math.pi / 2
        return np.cos(a) * .66, np.sin(a) * .66
    inside, along, across = ribbon(n, ring, lambda t: .05 + .2 * np.clip(t * 1.5, 0, 1) ** .8 - .07 * np.clip((t - .8) / .2, 0, 1), 200)
    heat = np.where(inside, .56 - .26 * np.abs(across) + .16 * along, 0)
    crest = inside & (across > -.2) & (across < .28) & (np.abs(along * 26 % 1 - .5) < .3) & (along > .12) & (along < .86)
    heat = np.where(crest, .92, heat)
    u, v = grid(n)
    for t, out in ((.42, 1), (.42, -1), (.72, 1), (.72, -1)):  # legs
        a = TURN * (.03 + .86 * t) - math.pi / 2
        for k in range(9):
            away, turn = .66 + out * (.16 + .026 * k), a + .02 * k
            heat = np.maximum(heat, np.where(np.hypot(u - math.cos(turn) * away, v - math.sin(turn) * away) < .06 - .002 * k, .5, 0))
    a = TURN * .925 - math.pi / 2  # the head at the end of the ring
    hx, hy = math.cos(a) * .66, math.sin(a) * .66
    along2, off = (u - hx) * -math.sin(a) + (v - hy) * math.cos(a), (u - hx) * math.cos(a) + (v - hy) * math.sin(a)
    heat = np.where((along2 / .19) ** 2 + (off / .17) ** 2 < 1, .62 - .2 * soft(along2, 0, .2), heat)
    for s in (-1, 1):
        heat = np.where(np.hypot(along2 - .04, off - s * .09) < .036, 1, heat)
        for k in range(3):  # the gills of an axolotl
            q = (along2 + .1 + .05 * k) * .7 - (np.abs(off) - .16) * .7
            heat = np.where((np.abs(q) < .02) & (np.abs(off) > .13) & (np.abs(off) < .29 - .02 * k) & (off * s > 0) & (along2 < .1), .86, heat)
    return over(paint(heat, EMBER, 11), tone(np.clip(blur(np.where(heat > 0, 1, 0), 2.4) * 1.3, 0, 1), (90, 10, 8), .8))


# ---------------------------------------------------------------- 93 the little volcano

def octagon(r, y0, y1, patch, x=8, z=8):
    """One step of a round hill."""
    s = r * math.tan(math.pi / 8)
    out = []
    for k, turn in enumerate((None, None, ("y", 45), ("y", -45))):
        a, c = (s, r) if k == 1 else (r, s)
        out.append(b((x - a, y0, z - c), (x + a, y1 - .03 * k, z + c), patch, turn))
    return out


def cone():
    """The volcano he becomes: black steps, a red top like his own hat, lava down its sides."""
    out = []
    for r, y0, y1, colour in ((22, 0, 3.4, DEEP), (18.6, 3.4, 7, BASALT), (15.4, 7, 10.6, PALE), (12.6, 10.6, 14, BASALT), (10.2, 14, 17.4, CRIMSON), (8, 17.4, 21, RED)):
        out += octagon(r, y0, y1, colour)
        if colour in (DEEP, PALE):
            out += octagon(r - 1.2, y1 - .3, y1 + .25, WINE)
    out += octagon(5.6, 20.6, 21.4, YELLOW)
    for turn, long in ((20, 0), (-65, 1), (115, 0), (200, 1)):  # lava runs down over the steps
        a, steps = math.radians(turn), ((8, 14.6, 21.6), (10.2, 11.4, 17.9), (12.6, 7.4, 14.5), (15.4, 3.8, 11), (18.6, 0, 7.4))
        for k, (r, y0, y1) in enumerate(steps[:5 - long]):
            x, z = 8 + math.sin(a) * r, 8 + math.cos(a) * r
            wide = 1.5 + .35 * k
            out.append(b((x - wide, y0, z - .9), (x + wide, y1, z + .9), (YELLOW, ORANGE, ORANGE, RED, RED)[k], ("y", turn)))
            x, z = 8 + math.sin(a) * (r - 1.6), 8 + math.cos(a) * (r - 1.6)
            out.append(b((x - wide, y1 - .5, z - 1.9), (x + wide, y1 + .1, z + 1.9), (YELLOW, YELLOW, ORANGE, ORANGE, RED)[k], ("y", turn)))
    return out


def bomb():
    """A lump of lava that has begun to harden: dark plates, light between them."""
    return [b((3, 3, 3), (13, 13, 13), ORANGE), b((5.2, 5.2, 5.2), (10.8, 13.8, 10.8), YELLOW), b((2, 4.4, 4), (14, 11.4, 9), DEEP), b((4.6, 2, 6), (11.4, 10, 14), BASALT), b((4, 7.4, 2), (10, 14.2, 7), BASALT),
            b((9, 5, 3), (14.4, 10, 12), PALE), b((5, 10, 8), (12.4, 14.4, 12.6), DEEP), b((2.2, 3, 9.6), (6, 8, 13.6), PALE)]


def bazalt_bum():
    """His BOOM: a burst like in a comic."""
    def burst(points, far, near, seed, turn=0.0):
        rng = random.Random(seed)
        ends = []
        for k in range(points * 2):
            a, away = TURN * (k + turn) / points / 2, (far * rng.uniform(.84, 1.03) if k % 2 == 0 else near * rng.uniform(.9, 1.08))
            ends.append((math.sin(a) * away, -math.cos(a) * away))
        return ends
    parts = [((196, 36, 18), burst(13, .97, .6, 3)), ((255, 122, 22), burst(12, .76, .48, 5, .4)), ((255, 212, 84), burst(11, .57, .36, 8, .2)), ((255, 250, 226), burst(9, .36, .24, 2, .6))]
    for x, y, r in ((-.72, -.62, .09), (.78, -.5, .075), (.66, .72, .1), (-.8, .5, .07)):
        parts.append(((92, 84, 92), (x, y, r, r)))
    return drawn(96, parts, glow=((255, 212, 84), (255, 250, 226)), light=.1, line=.34)


def bazalt_wytrysk(phase=0.0):
    """A fountain of lava: a stream that breaks up at its top and rains down on both sides."""
    w, h = 64, 96
    u, v = plane(w, h)
    up = (1 - v) / 2
    x = u * .667  # in the measure of the height
    lanes = noise((h, w), (4, 7), 5, (1 - phase) % 1)
    wide = .13 + .06 * np.clip(1 - up * 4, 0, 1) + .05 * np.sin(up * 9 - phase * TURN) * up
    d = np.abs(x - .02 * np.sin(up * 12 - phase * TURN)) / wide
    heat = np.where((d < 1) & (up < .8), 1.12 - .62 * d + .3 * (lanes - .5), 0)
    rng = random.Random(4)
    for k in range(9):  # lumps where the stream turns over
        a, away, size = rng.uniform(0, TURN), rng.uniform(.03, .16), rng.uniform(.07, .12)
        cx, cy = math.cos(a + phase * TURN * (1 if k % 2 else -1)) * away * 1.3, .8 + math.sin(a) * away * .6
        q = np.hypot(x - cx, (up - cy) * 1.0) / size
        heat = np.where(q < 1, np.maximum(heat, 1.05 - .5 * q), heat)
    for side in (-1, 1):  # drops on their way down
        for k in range(8):
            t = (k / 8 + phase / 8 * 3 + (.06 if side > 0 else 0)) % 1
            reach = .34 + .22 * ((k * 5) % 8) / 8
            cx, cy, size = side * (.05 + reach * t), .8 + .42 * t - 1.05 * t * t, .058 - .03 * t
            heat = np.where(np.abs(x - cx) + np.abs(up - cy) * .8 < size * 1.3, np.maximum(heat, .95 - .45 * t), heat)
    return paint(np.maximum(heat, blur(np.clip(heat, 0, 1), 1.5) * .3), EMBER, 9)


# ---------------------------------------------------------------- 94 the vulture of ashes

def bazalt_popiol(seed=6):
    """A cloud of ash with sparks in it."""
    n = 64
    cloud = puff(n, seed, ASHES)
    u, v = grid(n)
    rng = random.Random(seed)
    for _ in range(7):
        x, y, size = rng.uniform(-.5, .5), rng.uniform(-.4, .5), rng.uniform(.03, .055)
        spot = (np.abs(u - x) + np.abs(v - y) < size) & (cloud[..., 3] > .5)
        cloud[spot] = (1, .55, .16, 1)
    return cloud


def bazalt_krag(phase=0.0):
    """A ring of ash that turns, seen from above."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) / TURN % 1
    twist = (a + .28 * r) % 1
    lumps = fbm((n, n), (6, 6), 9)
    heat = np.zeros((n, n))
    for k in range(7):
        t = (twist * 7 - k) % 7 / 7 * 7  # how far behind the head of its wisp
        t = np.clip(((twist - k / 7) % 1) * 7 / 1.6, 0, 9)
        middle, wide = .8 - .1 * t, .15 * np.clip(1 - t, 0, 1) ** .8 * (.8 + .5 * lumps)
        heat = np.maximum(heat, np.where((t < 1) & (np.abs(r - middle) < wide), .9 - .55 * t - .25 * np.abs(r - middle) / np.maximum(wide, 1e-3) + .3 * (lumps - .5), 0))
    out = paint(np.where(heat > .1, heat, 0), ASHES, 8)
    rng = random.Random(3)
    for _ in range(26):
        q, away, size = rng.uniform(0, TURN), rng.uniform(.62, .93), rng.uniform(.018, .034)
        out[(np.abs(u - math.cos(q) * away) + np.abs(v - math.sin(q) * away) < size)] = (1, .5, .14, 1)
    return out


def bazalt_pioro():
    """A long feather like a knife, black with a glowing edge and torn barbs; the point is at the top."""
    w, h = 32, 64
    dark, mid, hot, quill = (46, 40, 50), (92, 80, 94), (255, 142, 40), (255, 224, 130)
    right, left = [(.26, -1.3), (.42, -.62), (.45, -.1), (.2, .02), (.46, .16), (.42, .72), (.18, .74), (.36, .92), (.12, 1.34)], [(-.1, 1.34), (-.3, .98), (-.34, .44), (-.16, .4), (-.36, .2), (-.34, -.5), (-.2, -1.3)]
    small = lambda points, by: [(x * by, (y + .2) * .9 - .2) for x, y in points]
    parts = [(hot, [(0, -1.94)] + right + left), (dark, [(0, -1.7)] + small(right, .7) + [(0, 1.1)]), (mid, [(0, -1.7), (0, 1.1)] + small(left, .7)),
             (quill, [(0, -1.8), (.02, 0), (-.04, 1.9)], (.05, .13))]
    return halo(drawn(w, parts, h=h, glow=(hot, quill), line=.6), (255, 100, 20), 2, .5)


def bazalt_traba(phase=0.0):
    """A whirl of ash that stands on its point, embers running round in it."""
    n = 96
    u, v = grid(n)
    up = (1 - v) / 2
    wide = .13 + .72 * up ** 1.5
    sway = .08 * np.sin(up * 6 + phase * TURN)
    x = (u - sway) / wide
    torn = fbm((n, n), (7, 5), 11, phase)
    inside = (np.abs(x) < .92 + .22 * (torn - .5)) & (up < .965 - .05 * np.sin(u * 9 + phase * TURN))
    around = 2.1 * np.arcsin(np.clip(x, -1, 1))
    turns = .5 + .5 * np.sin(TURN * (up * 3.4 + phase) + around)
    heat = np.where(inside, .2 + .62 * turns * (1 - .35 * np.abs(x)) + .3 * (torn - .5), 0)
    out = paint(np.clip(heat, 0, 1) * (heat > 0), ASHES, 8)
    hot = inside & (np.abs((TURN * (up * 3.4 + phase) + around) % TURN - 2.2) < .2) & (noise((n, n), (4, 9), 2, phase) > .46) & (np.abs(x) < .86)
    embers = paint(np.where(hot, .8 - .4 * np.abs(x), 0), EMBER, 8)
    return over(embers, out)


def bazalt_oczy():
    """The eyes that look out of the ash."""
    glow, core = (255, 150, 40), (255, 244, 196)
    eye = [(.2, -.02), (.52, -.26), (.9, -.36), (.78, .04), (.5, .2), (.28, .16)]
    small = [(.34, .02), (.56, -.12), (.78, -.2), (.7, 0), (.52, .1), (.4, .1)]
    return halo(drawn(64, [(glow, eye), (core, small), ((60, 20, 16), [(.58, -.16), (.64, -.18), (.62, .08), (.56, .08)])], h=32, mirror=True, glow=(glow, core), line=.4), (255, 110, 20), 3, .8)


# ---------------------------------------------------------------- 95 the old hunter

def fang():
    """One sabre of his, bent back, its point down; the root still glows."""
    way, thick = [(2, 31), (2.6, 24), (4.4, 16), (7.4, 8), (11.6, .6), (16.6, -6), (20.4, -10.4)], (10, 10, 9, 7.6, 6, 4, 1.4)
    out = limb(way, thick, (YELLOW, BONE, BONE, BONE, BONE, HOT), (9, 9, 8.2, 7, 5.4, 3.6, 1.2))
    out += limb([(-2.2, 26), (-.6, 17), (2.8, 8.6), (7, 1.6)], (2.6, 2.4, 2, 1.4), (PALE, PALE, PALE), (4.6, 4, 3.2, 2))  # the ridge in front
    return out + [b((2.4, 27.6, -4.4), (13.6, 31.6, 8.6), RED), b((3.4, 25.4, -3.6), (12.6, 27.8, 7.6), ORANGE)]


def rock_fangs():
    """Three spikes of basalt that burst out of the ground like teeth, lava in their seams."""
    out = []
    for x, z, r, top, lean in ((8, 8, 5, 31, -5), (.6, 10.4, 3.8, 23, 15), (15.6, 9, 3.4, 19.6, -19)):
        spike = post(x, z, r, 5, top - 10, DEEP) + post(x, z, r * .78, top - 10.3, top - 5.4, BASALT) + post(x, z, r * .52, top - 5.7, top - 2, VIOLET) + post(x, z, r * .26, top - 2.2, top + .4, PALE)
        for dx, dz, high, colour in ((-.3, -1, 12, ORANGE), (.36, 1, 14, RED), (-1, .2, 15, YELLOW), (1, -.24, 13, ORANGE)):
            spike.append(b((x + r * dx - .7, 5, z + r * dz - .7), (x + r * dx + .7, top - high + 4, z + r * dz + .7), colour))
        out += tipped(spike, "z", lean, (x, 8, z))
    return out


def skull():
    """The skull of his ancestor without the lower jaw, a mane of fire behind it; the jaws hinge on (8, 12, 15)."""
    half = [b((8, 15, 7), (16, 25.4, 22), BONE), b((8, 17, 21), (14.6, 24, 25), BONE), b((8, 24.6, 9), (13.4, 27, 20), BONE), b((8, 26.4, 11), (9.4, 28.6, 21), BONE),
            b((8, 19, 2), (15.4, 23.6, 8), BONE, ("x", 14)), b((8, 12.6, -13), (12.6, 19.4, 5), BONE), b((8, 18, -8), (11.2, 21, 4), BONE, ("x", 9)), b((11.8, 12, -12), (14, 16, 2), BONE),
            b((8, 15.8, -13.7), (10.4, 19.2, -10), INK), b((12.8, 15.2, 2.4), (16.6, 20.4, 8.6), INK), b((14.6, 16.6, 4), (17.2, 19, 6.8), HOT), b((13.6, 20.2, 1.4), (17, 22, 9.4), BONE, ("x", -16)),
            b((15, 12, 5), (17.4, 15, 18), BONE, ("y", 5)), b((14, 11, 14), (16.6, 16, 18), BONE), b((11.6, 13.4, 9), (15.2, 15.6, 14), INK),
            b((11, 8.8, -4), (13.2, 12.6, -1.4), BONE), b((11.2, 9.6, -.6), (13.2, 12.6, 1.6), BONE), b((11.4, 10.4, 2.4), (13.2, 12.6, 4.4), BONE), b((8.2, 10.4, -13.2), (10.6, 12.8, -11.6), BONE)]
    half += limb([(-9.6, 15), (-10.4, 7), (-9, -1), (-5.4, -8), (-.6, -13.4)], (6.2, 5.8, 4.8, 3.4, 1), (BONE, BONE, BONE, HOT), (4.6, 4.4, 3.6, 2.6, .9), middle=12.6)
    for x, y, long, up, colour in ((10, 24, 9, 5, ORANGE), (13.6, 22.6, 8, 4, RED), (15.6, 18.6, 9, 3, ORANGE), (15, 14, 8, .6, RED), (9.6, 20.4, 10, 3, YELLOW)):
        half += limb([(20, y), (20 + long * .55, y + up * .5), (min(20 + long, 31.4), y + up)], (5, 3.6, 1), (colour, YELLOW if colour != YELLOW else HOT), (3.6, 2.6, .8), middle=x)
    return both(half)


def skull_jaw():
    half = [b((8, 3.4, -11), (12.6, 7, 8), BONE), b((8.8, 2.4, -9), (11.6, 4, 4), BONE), b((12, 4, 2), (15.4, 9, 14), BONE, ("y", -8)), b((13.4, 7, 12), (15.8, 14.4, 17), BONE, ("x", -8)),
            b((10.2, 6.6, -10.4), (12.4, 11.4, -8), BONE), b((11, 6.6, -5), (12.8, 9.2, -3), BONE), b((11.2, 6.6, -1.6), (13, 9.6, .6), BONE), b((11.6, 6.6, 2), (13.4, 9.4, 4), BONE), b((8, 6.4, -9), (10.4, 7.4, 6), RED)]
    return both(half)


# ---------------------------------------------------------------- 96 the sleeping volcano

def boulder():
    """A rock out of his shell: terraces of black and orange, like the shell itself."""
    out = octagon(8.4, 4, 8, DEEP) + octagon(9.2, 8, 9.6, ORANGE) + octagon(8, 9.6, 13, BASALT) + octagon(6.4, 13, 14.2, ORANGE) + octagon(5.2, 14.2, 16.6, PALE)
    return out + octagon(6.6, .6, 4, BASALT) + octagon(5, -.6, .7, RED) + [b((6, 16, 5), (10, 18, 9), YELLOW)]


def rampart():
    """A piece of the ring of lava that closes in: a black wall on this side, lava pouring over it."""
    out, rng = [], random.Random(5)
    for k in range(5):
        x, high = -8 + 8 * k, rng.uniform(19, 25)
        out += column(x, 8 + rng.uniform(-1, 1), 5.2, 6, high, (DEEP, BASALT, VIOLET)[k % 3], (ORANGE, YELLOW)[k % 2])
        out += [b((x - 1.7, 9 + rng.uniform(0, 4), z0), (x + 1.7, high + .7, z1), (ORANGE, RED)[k % 2]) for z0, z1 in ((1.6, 4), (12, 14.4))]
        out.append(b((x - 1.5, high - .2, 3), (x + 1.5, high + .9, 13), YELLOW))
    for k in range(4):
        x = -4 + 8 * k
        out += column(x, 8, 3.6, 6, rng.uniform(12, 16), PALE, RED)
    return out


def bazalt_erupcja(phase=0.0):
    """A pillar of fire that a volcano blows out: it widens at the foot, rushes up in strands and ends in a cloud of ash
    that glows from below; lumps of lava fly off its sides."""
    w, h = 64, 128
    u, v = plane(w, h)
    up = (1 - v) / 2
    dark, mid, pale, lit = (50, 44, 53), (76, 68, 78), (112, 102, 110), (176, 62, 28)
    swell = lambda k: .04 * math.sin(phase * TURN + k * 1.7)
    cloud = []
    for k, (x, y, r) in enumerate(((-.58, -.8, .3), (.6, -.86, .31), (-.54, -1.22, .38), (.56, -1.28, .37), (0, -1.52, .42), (-.3, -1.5, .34), (.34, -1.56, .33))):
        cloud += [(dark, (x + swell(k), y, r + swell(k + 2) * .5, r * .9)), (mid, (x - .05 + swell(k), y - .06, r * .8, r * .7)), (pale, (x - .12 + swell(k), y - .15, r * .44, r * .34))]
    cloud += [(lit, (-.36, -.68, .2, .13)), (lit, (.38, -.72, .2, .13)), (lit, (-.2, -1.02, .24, .16)), (lit, (.24, -1.06, .22, .16))]
    wide = .4 - .19 * soft(up, 0, .2) + .1 * soft(up, .3, .72) + .025 * np.sin(up * 22 - phase * TURN)
    d = np.abs(u - .05 * np.sin(up * 9 - phase * TURN)) / wide
    strands, torn = noise((h, w), (4, 13), 23, (1 - phase) % 1), noise((h, w), (9, 9), 31, (1 - phase) % 1)
    heat = np.where(d < 1 + .3 * (torn - .5), 1.06 - .62 * d ** 1.3 - .3 * soft(strands, .5, .7) - .55 * soft(up, .62, .84), 0) * (up < .8 + .06 * torn)
    fire = paint(np.maximum(heat, blur(np.clip(heat, 0, 1), 2) * .35), EMBER, 9)
    lumps = []
    for k in range(6):  # lumps of lava on their way out
        t = (k / 6 + phase / 3) % 1
        side = -1 if k % 2 else 1
        x, y, r = side * (.3 + .56 * t), .7 - 2.1 * t + 1.5 * t * t + .1 * (k % 3), .1 - .035 * t
        rock = [(x + r * 1.5 * math.cos(q + k), y + r * 1.35 * math.sin(q + k)) for q in (0, 1.1, 2.3, 3.6, 4.9)]
        lumps += [((255, 120, 26), [(x - side * .3, y + .3 - .42 * t), (x - side * .1, y + .1 - .12 * t), (x, y)], (.01, r * 2)), ((255, 214, 96), [(x - side * .12, y + .11 - .14 * t), (x, y)], (.01, r)), ((52, 44, 52), rock)]
    return over(drawn(w, lumps, h=h, glow=((255, 120, 26), (255, 214, 96)), light=.5), over(fire, drawn(w, cloud, h=h, light=.14)))


# ---------------------------------------------------------------- 97 the spider

def fang_of_embers():
    """One of the two fangs of a spider, as big as an enemy: hinged at its top, its point bent in to the right."""
    way, thick = [(9, 30), (4.4, 25), (2, 18), (2.6, 10), (6, 3), (12, -2.4)], (9, 10, 9, 7.4, 5, 1.6)
    out = limb(way, thick, (DEEP, BASALT, RED, ORANGE, HOT), (10, 10, 9, 7.4, 5, 1.4), axis="z")
    return out + limb([(.4, 27), (-2.2, 18), (-1, 9.6)], (2, 2.6, 1.4), (VIOLET, CRIMSON), (5, 5, 3), axis="z") + [b((5.6, 27, 2.6), (12.6, 31.8, 13.4), PALE), b((6.4, 25.6, 3.4), (11, 27.2, 12.6), ORANGE)]


def cage_leg():
    """A leg of basalt that comes out of the ground and bends over to the right, glowing in its joints."""
    way, thick = [(12, 4), (6.6, 12.6), (3.4, 21.2), (9.4, 26.6), (17.8, 27.2), (24.8, 23.4), (29.4, 16.4)], (6.4, 5.6, 6.6, 5.4, 4.8, 3.8, 1)
    out = limb(way, thick, (DEEP, BASALT, DEEP, BASALT, RED, HOT), (6.4, 5.6, 6.6, 5.4, 4.8, 3.6, 1), axis="z")
    for (x, y), size in ((way[1], 3), (way[2], 3.9), (way[3], 3.2), (way[4], 2.9)):
        out.append(b((x - size, y - 1, 8 - size), (x + size, y + 1.2, 8 + size), ORANGE, ("z", 30)))
    for x, y, turn in ((3.6, 15, 30), (1, 19.4, 24), (5, 26, -40), (12.6, 29.4, -80)):  # bristles
        out.append(b((x - .6, y - 2.4, 7.4), (x + .6, y + 1.6, 8.6), CRIMSON, ("z", turn)))
    return out


def bazalt_nic():
    """A thread of lava that goes on and on, with drops hanging on it."""
    w, h = 16, 64
    u, v = plane(w, h)
    t = (v + 1) / 2
    thick = .24 + .3 * np.clip(np.sin(t * TURN * 3), 0, 1) ** 4 + .12 * np.sin(t * TURN * 2 + 1)
    d = np.abs(u - .22 * np.sin(t * TURN)) / thick
    return paint(np.maximum(np.where(d < 1, 1.05 - .55 * d ** 1.6, 0), .3 * np.clip(1.9 - d, 0, 1)), EMBER, 9)


def bazalt_siec():
    """A web of lava on the ground, spun by hand: uneven spokes, threads that sag, drops where they meet."""
    n = 128
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u) % TURN
    rng = random.Random(12)
    spokes = [TURN * (k + rng.uniform(-.22, .22)) / 9 for k in range(9)]
    ends = [rng.uniform(.84, .98) for _ in spokes]
    heat = np.zeros((n, n))
    for angle, end in zip(spokes, ends):
        along, off = u * math.cos(angle) + v * math.sin(angle), np.abs(-u * math.sin(angle) + v * math.cos(angle))
        heat = np.maximum(heat, np.where((along > 0) & (along < end), np.clip(1.12 - off / (.034 - .014 * along), 0, 1) ** .6, 0))
    for k, (a0, end0) in enumerate(zip(spokes, ends)):
        a1, end1 = spokes[(k + 1) % 9] + (TURN if k == 8 else 0), ends[(k + 1) % 9]
        f = ((a - a0) % TURN) / (a1 - a0)
        for j in range(6):
            size = .16 + .145 * j + rng.uniform(-.02, .02)
            line = size * (end0 + (end1 - end0) * f) * (1 - (.17 - .01 * j) * np.sin(math.pi * np.clip(f, 0, 1)))
            heat = np.maximum(heat, np.where((f >= 0) & (f <= 1), np.clip(1.1 - np.abs(r - line) / (.024 - .001 * j), 0, 1) ** .6 * (.92 - .05 * j), 0))
            x, y = math.cos(a0) * size * end0, math.sin(a0) * size * end0
            heat = np.where(np.hypot(u - x, v - y) < .036 - .003 * j, 1, heat)
    heat = np.where(r < .07, 1, heat)
    glow = blur(heat, 3)
    return over(paint(np.maximum(heat, np.clip(glow, 0, .5) * .62), EMBER, 9), tone(soft(blur(heat, 5), .06, .3), (24, 18, 24), .55))


# ---------------------------------------------------------------- 98 the wyvern

def talons():
    """Her foot: three talons in front and one behind, closed around whatever is between them; the leg at the top."""
    out = [b((4.6, 24, 4.6), (11.4, 32, 11.4), WINE), b((3.6, 20.6, 3.6), (12.4, 25, 12.4), CRIMSON), b((5.4, 19.4, 5.4), (10.6, 21, 10.6), ORANGE)]
    for turn, middle in ((-1, 2.4), (0, 8), (1, 13.6)):
        out += limb([(6, 22), (-1.6, 22.6), (-6.6, 17), (-7.6, 9), (-3.6, 1.6)], (6, 6, 5.6, 4.4, 1.4), (CRIMSON, CRIMSON, GOLD, BONE), (5, 5, 4.6, 3.6, 1.2), middle=middle + turn * 1.4)
        out.append(b((middle + turn * 1.4 - 1, 23.4, -3), (middle + turn * 1.4 + 1, 25.4, 5), YELLOW, ("x", -10)))
    return out + limb([(10, 22), (17.4, 21), (21.4, 14), (20, 6), (15.6, .6)], (6, 6, 5, 3.8, 1.2), (CRIMSON, CRIMSON, GOLD, BONE), (5.4, 5.4, 4.6, 3.4, 1.2))


def wyvern_tail():
    """Her tail, stretched out ahead from its root: burgundy scales, an orange belly, yellow spikes and a fin like a blade."""
    way = [(29.6, 9), (23, 7.6), (17, 7), (10.6, 7.4), (3.8, 8.6), (-3, 9.6)]
    out = limb(way, (11, 9.6, 8.2, 6.8, 5.4, 4), (WINE, CRIMSON, WINE, CRIMSON, WINE), (12, 10.4, 8.8, 7.2, 5.6, 4))
    out += limb([(z, y - t * .42) for (z, y), t in zip(way, (11, 9.6, 8.2, 6.8, 5.4, 4))], (3, 2.8, 2.4, 2, 1.8, 1.4), ORANGE, (8, 7, 6, 5, 4, 3))
    for (z, y), size in zip(way[:5], (5, 4.6, 4, 3.4, 2.8)):
        out.append(b((7.2, y + size * .7, z - 1.6), (8.8, y + size * .7 + size, z + 1.6), GOLD, ("x", 34)))
    fin = [b((8, 9, -12), (16, 10.4, -3), YELLOW, ("y", 28), origin=(8, 9.6, -3)), b((8, 9.2, -13), (13.6, 10.2, -4), GOLD, ("y", 8), origin=(8, 9.6, -3)), b((8, 8.8, -15.6), (10, 10.6, -2), HOT)]
    return out + both(fin)


def bazalt_dech(phase=0.0):
    """Fire breathed straight down: a jet that comes out of a point at the top and spreads over the ground."""
    w, h = 64, 96
    u, v = plane(w, h)
    down = (v + 1) / 2
    wide = .06 + .62 * down ** 1.25 + .3 * soft(down, .84, 1)
    lanes = noise((h, w), (5, 9), 13, phase)
    x = u / wide
    # the strands spread with the jet
    fan = np.interp(((x + 1) / 2 * 11 + .4 * np.sin(down * 9 - phase * TURN)) % 11, np.arange(12), [.2, .9, .4, 1, .1, .7, .95, .3, .8, .15, 1, .2])
    d = np.abs(x) + .22 * (lanes - .5)
    heat = np.where(d < 1, 1.1 - .62 * np.abs(d) ** 1.8 - .34 * fan * soft(down, .12, .4) - .3 * soft(down, .62, 1) * lanes, 0)
    return paint(np.maximum(heat, blur(np.clip(heat, 0, 1), 1.5) * .32), EMBER, 9)


def bazalt_sciana(phase=0.0):
    """A piece of a wall of fire; its left side goes on where its right side ends."""
    n = 64
    u, v = grid(n)
    up = (1 - v) / 2
    torn = fbm((n, n), (5, 6), 19, (1 - phase) % 1)
    heat = np.where(up < .2 + .1 * torn, 1.02 - 1.3 * up, 0)
    for k, (x, tall, wide) in enumerate(((-.74, .72, .36), (-.3, .97, .34), (.1, .66, .3), (.5, .9, .36), (.9, .6, .28))):
        q = up / tall
        d = np.abs((u - x - .13 * up * np.sin(TURN * (up * 1.2 - phase) + k * 2) + 1) % 2 - 1) / np.maximum(wide * np.clip(1 - q, 0, 1) ** .7 * (.7 + .6 * torn), 1e-3)
        heat = np.maximum(heat, np.where((d < 1) & (q < 1), np.clip(1 - d, 0, 1) ** .5 * (1.2 - .78 * q), 0))
    return paint(np.maximum(heat, blur(np.clip(heat, 0, 1), 1.5) * .3), EMBER, 9)


# ---------------------------------------------------------------- 99 the furnace

def furnace_door():
    """The little door on his chest, seen from inside and out, hinged on its left: a red plate, three slots, a handle."""
    out = [b((3, 1, 7), (14, 15, 9), WINE), b((3, 1, 6.6), (4.4, 15, 9.4), RED), b((12.6, 1, 6.6), (14, 15, 9.4), RED), b((3, 13.6, 6.6), (14, 15, 9.4), RED), b((3, 1, 6.6), (14, 2.4, 9.4), RED)]
    out += [b((5.4, y, 6.5), (10.8, y + 1.3, 9.5), YELLOW) for y in (4, 7.2, 10.4)]
    return out + [b((11.2, 6, 4.8), (12.4, 11, 6.8), GOLD), b((2, 10.4, 6), (4, 13, 10), IRON), b((2, 3, 6), (4, 5.6, 10), IRON)]


def furnace_mouth():
    """What is behind the door: a frame of iron, bars, and white heat."""
    out = [b((3.6, 1.6, 7), (13.4, 14.4, 8), YELLOW), b((5.4, 3, 6.7), (11.6, 11.6, 8), HOT)]
    out += [b((2, 0, 6), (15, 2, 9), INK), b((2, 14, 6), (15, 16, 9), INK), b((2, 0, 6), (4, 16, 9), INK), b((13, 0, 6), (15, 16, 9), INK)]
    return out + [b((x, 1, 6.2), (x + .9, 15, 7), IRON) for x in (6, 8.1, 10.2)]


def shovel():
    """A coal shovel, its blade to the right and full of coal, its handle up to the left."""
    out = limb([(-14, 23), (-6, 18.4), (2, 13.4), (8.4, 9)], (2.4, 2.2, 2.2, 3), (WOOD, WOOD, IRON), (2.4, 2.4, 2.2, 3), axis="z")
    out += [b((-15.4, 21.4, 3.4), (-13, 24.4, 12.6), GOLD, ("z", 30)), b((6.6, 5, 0), (9, 14, 16), DEEP), b((8, 4.6, 0), (27, 6.4, 16), IRON), b((8, 6.2, 0), (25, 11, 1.8), BASALT), b((8, 6.2, 14.2), (25, 11, 16), BASALT),
            b((26, 4.8, .6), (29.6, 6, 15.4), PALE), b((8, 10.8, -.3), (25, 11.8, 2), GOLD), b((8, 10.8, 14), (25, 11.8, 16.3), GOLD)]
    for x, z, y, size, colour, turn in ((12, 5, 8.6, 3.4, INK, 20), (12.6, 11, 8.4, 3.2, DEEP, -30), (18, 7.6, 8.8, 3.6, INK, 40), (22.4, 4.6, 7.6, 2.4, DEEP, 10), (21.8, 11.4, 7.8, 2.8, INK, -15), (15, 8.4, 12, 2.8, DEEP, 33)):
        out.append(b((x - size, y - size * .8, z - size), (x + size, y + size * .8, z + size), colour, ("y", turn)))
    return out + [b((9, 6.3, 2), (25, 8, 14), RED), b((14, 8.4, 9), (17, 11, 13), ORANGE, ("y", 25)), b((18.6, 7.6, 2.4), (21, 10, 6), ORANGE, ("y", -20))]


def coal():
    """A lump of coal that has caught fire."""
    return [b((3, 4, 4), (12.4, 12, 13), INK, ("y", 18)), b((4.4, 2.4, 3), (13, 9, 11), DEEP, ("y", -14)), b((5, 8, 5), (11, 14, 11.6), DEEP, ("y", 32)), b((8.6, 4, 2), (14, 10.4, 7.6), INK, ("y", 40)),
            b((5, 3.6, 2), (10.6, 7.4, 4), ORANGE), b((3.4, 5.6, 2.7), (7, 10.8, 5), YELLOW, ("y", 18)), b((8.6, 9.6, 5), (12.8, 13, 9), YELLOW, ("y", 32)), b((2, 4.6, 6), (4, 9, 11), ORANGE, ("y", 18)), b((6, 1.6, 6), (11, 3, 11), RED), b((10, 5, 9), (14, 8, 12.4), ORANGE, ("y", -14)), b((5, 8, 11), (9.6, 11.4, 13.8), RED, ("y", 18))]


def bazalt_palnik():
    """A hot plate from above: a coil that glows on a black plate with a steel rim."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    plate = over(tone((r > .87) & (r < .97), (150, 146, 160)), tone(r < .97, (34, 29, 38)))
    turn = (r - .1) / .19 - a
    off = np.abs(turn - np.round(turn)) * .19 / .062
    coil = np.where((off < 1) & (turn > -.3) & (turn < 3.6), 1.04 - .5 * off ** 1.6 - .1 * (r > .6), 0)
    glow = blur(np.where(coil > 0, 1, 0), 2.4)
    return over(paint(coil, EMBER, 9), over(tone(glow * (r < .87), (214, 40, 14), .72), plate))


def bazalt_manometr():
    """The gauge that shows how hot he is: brass, a scale from green to red, and his own little face, very worried."""
    arc = lambda a0, a1, r: [(math.sin(math.radians(a)) * r, -math.cos(math.radians(a)) * r) for a in np.linspace(a0, a1, 9)]
    parts = [((112, 70, 34), [(-.16, .8), (.16, .8), (.2, .98), (-.2, .98)]), ((226, 168, 52), (0, -.02, .93, .93)), ((150, 98, 34), (0, -.02, .8, .8)), ((244, 236, 218), (0, -.02, .75, .75)),
             ((96, 170, 78), arc(-118, -42, .59), .17), ((242, 192, 58), arc(-38, 36, .59), .17), ((222, 48, 24), arc(40, 118, .59), .17)]
    parts += [((60, 50, 60), [(math.sin(math.radians(a)) * q, -.02 - math.cos(math.radians(a)) * q) for q in (.5, .69)], .035) for a in range(-120, 121, 40)]
    parts += [((255, 200, 60), [(-.36, .18), (-.18, .18), (-.18, .42), (-.36, .42)]), ((255, 200, 60), [(.18, .18), (.36, .18), (.36, .42), (.18, .42)]), ((150, 40, 30), [(-.42, .13), (-.16, .06)], .06), ((150, 40, 30), [(.42, .13), (.16, .06)], .06),
              ((60, 50, 60), (0, .5, .1, .075)), ((255, 255, 255), [(-.6, -.42), (-.44, -.58), (-.4, -.54), (-.56, -.38)])]
    return drawn(96, parts, light=.18)


def bazalt_wskazowka():
    """The hand of the gauge; it turns around its lower end."""
    return drawn(16, [((206, 30, 20), [(-.5, 3.1), (-.16, -3.7), (.16, -3.7), (.5, 3.1)]), ((52, 44, 54), (0, 3.06, .8, .8)), ((226, 168, 52), (0, 3.06, .36, .36))], h=64, light=.1)


def bazalt_para(phase=0.0):
    """Steam that shoots up: a white jet below, then clouds that tumble over each other, larger and larger."""
    w, h = 64, 96
    u, v = plane(w, h)
    y = v * h / w
    heat, solid = np.zeros((h, w)), np.zeros((h, w))
    rng = random.Random(4)
    lumps = [(k, side, rng.uniform(-.12, .12), rng.uniform(.8, 1.25)) for k in range(7) for side in (-1, 1, 0)]
    for k, side, off, much in sorted(lumps, key=lambda one: -one[0] - .4 * one[2]):
        t = (k + phase + 2 * off) / 7
        if t < 0:
            continue
        r = (.06 + .44 * t ** .9) * much * (.86 if side else .72)
        x0, y0 = side * (.02 + .46 * t ** .9) + off * 1.4 * t, 1.44 - 2.7 * t
        d = np.hypot(u - x0, y - y0) / r
        lit = .72 + .34 * np.clip((y0 - y) / r * .8 + (x0 - u) / r * .45, -1, 1)
        here = d < 1
        heat = np.where(here, np.where(d > .84, lit * .8, lit), heat)
        solid = np.where(here, np.maximum(solid, 1 - soft(t, .74, 1) ** 2), solid)
    jet = np.abs(u) < .05 + .1 * soft(y, 1.5, .9)
    heat, solid = np.where(jet & (y > .86), 1, heat), np.where(jet & (y > .86), 1, solid)
    out = paint(np.where(solid > 0, np.clip(heat, .3, 1), 0), ((0, 150, 142, 160, 1), (.4, 162, 154, 172, 1), (.6, 206, 200, 212, 1), (.8, 240, 238, 243, 1), (1, 255, 255, 255, 1)), 8)
    out[..., 3] = np.round(solid * 5) / 5
    return out


def ladle():
    """A pot of iron full of molten metal, its lip to the right; it hangs in a yoke and tips over."""
    out = octagon(8.6, 0, 3, INK) + octagon(10.4, 3, 9, DEEP) + octagon(11.2, 9, 15, BASALT) + octagon(11.9, 14.6, 16.8, GOLD) + octagon(9.8, 16, 17.2, YELLOW) + octagon(6.6, 16.4, 17.6, HOT) + octagon(11.5, 6, 7.4, RED)
    out += [b((17, 12.6, 4.6), (23.4, 16.4, 11.4), GOLD), b((17, 14, 5.6), (24, 17, 10.4), YELLOW), b((18, 15, 6.6), (24.6, 17.4, 9.4), HOT)]
    out += [b((6, 9, -6.4), (10, 13, 22.4), IRON), b((6.8, 9.6, -6.6), (9.2, 30, -4.4), PALE), b((6.8, 9.6, 20.4), (9.2, 30, 22.6), PALE), b((6.4, 28, -7), (9.6, 31.4, 23), IRON)]
    return out + [b((13, 6.4, 5), (19.6, 9.6, 7), YELLOW, ("y", 0)), b((-4, 10, 6), (-2.8, 13, 10), YELLOW)]


def bazalt_struga(phase=0.0):
    """Molten metal that pours: a smooth white core, gold at its edges, swellings that run down."""
    w, h = 32, 96
    u, v = plane(w, h)
    down = (v + 1) / 2
    wide = .56 + .1 * np.sin(TURN * (down * 3 - phase)) + .3 * soft(down, .9, 1)
    d = np.abs(u - .07 * np.sin(TURN * (down * 2 - phase))) / wide
    runs = noise((h, w), (4, 5), 3, (1 - phase) % 1)
    heat = np.where(d < 1, 1.05 - .5 * d ** 2.4 - .22 * soft(runs, .55, .75), 0)
    return paint(np.maximum(heat, blur(np.clip(heat, 0, 1), 1.5) * .3), EMBER, 9)


def bazalt_odlew():
    """Molten metal poured out on the ground: a smooth disc with ripples and splashes at its edge."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    rim = .84 + .06 * np.sin(5 * a + 1) + .05 * np.sin(8 * a + 2) + .03 * np.sin(13 * a)
    heat = np.where(r < rim, .86 + .14 * np.sin(r * 21 - 1), 0)
    heat = np.where((r < rim) & (r > rim - .11), .62, heat)
    return over(paint(np.maximum(heat, blur(np.where(r < rim, 1, 0), 2) * .34), EMBER, 9), tone(blur(np.where(r < rim, 1, 0), 3), (120, 20, 8), .5))


def stamp():
    """A stamp as big as a house: a knob, a neck, and a block with his own face on every side."""
    out = octagon(4.6, 25.4, 31.4, WOOD) + octagon(3.4, 30.6, 32, GOLD) + octagon(2.8, 19, 25.6, IRON) + octagon(6.6, 17.6, 20, DEEP)
    out += [b((-4, 9.4, -4), (20, 18, 20), BASALT), b((-5, 16.6, -5), (21, 18.6, 21), DEEP), b((-5, 8, -5), (21, 10.4, 21), GOLD), b((-3.4, 7.8, -3.4), (19.4, 8.6, 19.4), ORANGE)]
    for x in (1, 11):  # eyes, brows and mouth, ahead and behind; the same across on the other two sides
        out += [b((x, 12, -4.5), (x + 4, 15, 20.5), YELLOW), b((x - .5, 15.2, -4.7), (x + 4.5, 16.4, 20.7), RED), b((-4.5, 12, x), (20.5, 15, x + 4), YELLOW), b((-4.7, 15.2, x - .5), (20.7, 16.4, x + 4.5), RED)]
    return out + [b((6, 11, -4.5), (10, 12.4, 20.5), ORANGE), b((-4.5, 11, 6), (20.5, 12.4, 10), ORANGE)]


def bazalt_odcisk():
    """What the stamp leaves in the metal: a coin with his face, still glowing in its lines."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    square = np.maximum(np.abs(u), np.abs(v))
    cold, edge = (62, 52, 64), (104, 92, 104)
    spill = .9 + .05 * np.sin(6 * a + 1) + .04 * np.sin(11 * a)
    out = over(paint(np.where((r < spill) & (square > .62), .92 - .42 * soft(r, .6, .95), 0), EMBER, 9), tone(blur(np.where(r < .92, 1, 0), 3), (255, 96, 20), .5))
    out = over(tone(square < .7, (150, 26, 12)), out)
    out = over(tone(square < .64, cold), out)
    out = over(tone((square < .64) & ((u < -.59) | (v < -.59)), edge), out)
    out = over(tone((np.abs(square - .54) < .02), (255, 140, 36)), out)
    lines = np.zeros((n, n))
    for x in (-.24, .24):
        lines = np.where((np.abs(u - x) < .11) & (np.abs(v + .02) < .13), 1, lines)
        lines = np.where((np.abs(u - x) < .14) & (np.abs(v + .22) < .035), .55, lines)
    lines = np.where((np.abs(u) < .1) & (np.abs(v - .3) < .04), .8, lines)
    return over(paint(lines, EMBER, 9), over(tone(np.clip(blur(lines, 2.5) * 1.6, 0, 1), (255, 90, 20), .7), out))


# ---------------------------------------------------------------- 100 the ronin

def along(points, n=120):
    """A smooth way through points for `ribbon`."""
    way = np.array(spline(points, closed=False))
    at = np.linspace(0, 1, len(way))
    return lambda t: (np.interp(t, at, way[:, 0]), np.interp(t, at, way[:, 1]))


def bazalt_hak():
    """His cut: it swings over the enemy and comes back in a barbed hook; hot at its edge, torn into ash inside."""
    n = 96
    swing = along([(-.9, .74), (-.84, .06), (-.48, -.56), (.12, -.78), (.64, -.5), (.76, .08), (.46, .5), (.12, .42), (-.02, .16)])
    inside, t, side = ribbon(n, swing, lambda t: .012 + .24 * np.sin(math.pi * np.clip(t, 0, 1) ** .8) ** .9)
    q = (side + 1) / 2  # 0 at the cutting edge, 1 at the hollow side
    streaks = noise((n, 40), (22, 1), 7)[np.clip((q * n).astype(int), 0, n - 1), 0]
    torn = fbm((n, n), (10, 10), 14)
    fire = np.where(inside & (q < .34 + .3 * torn), 1.1 - 1.4 * q - .25 * soft(streaks, .5, .8) * (q > .12), 0)
    ash = np.where(inside & (q > .2) & (torn + .2 * streaks < .98 - .5 * q), .82 - .6 * q + .3 * (streaks - .5), 0)
    barb = pen(n, lambda d, at, unit: d.polygon([at(*p) for p in ((-.13, .2), (-.02, -.1), (.36, .14), (.12, .2), (.1, .36))], fill=255))
    u, v = grid(n)
    hot = np.maximum(fire, np.where(barb > .5, np.clip(.86 - 1.1 * (v - .06) - .5 * (u - .08), .5, 1), 0))
    return over(paint(np.maximum(hot, blur(np.clip(hot, 0, 1), 2) * .34), BLOOD, 9), paint(ash, ASHES, 7))


def bazalt_rana():
    """A wound that stays in the air: a black slit with red edges, sewn up with crooked stitches."""
    w, h = 96, 32
    slit = [(-.97, .03), (-.6, -.1), (-.2, -.15), (.24, -.12), (.62, -.13), (.97, -.02), (.6, .1), (.2, .16), (-.18, .12), (-.58, .11)]
    parts = [((206, 30, 22), slit, "soft"), ((255, 120, 52), [(x * .94, y * .74) for x, y in slit], "soft"), ((26, 14, 22), [(x * .86, y * .5) for x, y in slit], "soft")]
    for x, lean in ((-.62, .05), (-.36, -.06), (-.06, .04), (.24, -.05), (.52, .07)):
        parts.append(((236, 222, 196), [(x - lean, -.27), (x + lean, .27)], .05))
    return halo(drawn(w, parts, h=h, glow=((206, 30, 22), (255, 120, 52)), line=.4), (230, 30, 20), 2.4, .7)


def bazalt_rana_ogien():
    """The same wound when it catches fire: the stitches are gone, flames tear out of it."""
    w, h = 96, 64
    u, v = plane(w, h)
    y = v * h / w
    slit = np.clip(1 - np.abs(u) ** 2.2, 0, 1) ** .8 * .17
    d = np.abs(y - .3) / np.maximum(slit, 1e-3)
    torn = fbm((h, w), (6, 9), 8)
    heat = np.where(d < 1, 1.1 - .62 * d ** 1.4 - .2 * (torn - .4), 0)
    for k, (x, tall, lean) in enumerate(((-.78, .4, -.12), (-.54, .74, -.08), (-.27, .56, .04), (.02, .92, .05), (.3, .62, .1), (.56, .8, .14), (.8, .42, .16))):
        up = (.34 - y) / tall
        off = np.abs(u - x - lean * up - .05 * np.sin(up * 7 + k * 2)) / np.maximum(.22 * np.clip(1 - up, 0, 1) ** .75 * (.66 + .7 * torn), 1e-3)
        heat = np.maximum(heat, np.where((up > 0) & (up < 1) & (off < 1), np.clip(1 - off, 0, 1) ** .55 * (1.12 - .7 * up), 0))
    return paint(np.maximum(heat, blur(np.clip(heat, 0, 1), 2) * .34), BLOOD, 9)


def bazalt_luk():
    """The last blow: one huge red arc that flies towards the top of the picture, black inside, white at its edge."""
    n = 128
    u, v, along_, q, inside = crescent(n, top=-.94, hollow=-.3, tips=.62, reach=.97)
    fan = noise((48, 1), (34, 1), 5)[np.clip(((along_ + 1) * 23.5).astype(int), 0, 47), 0]  # tears that run back from the edge
    q = np.where(inside, q, 0)
    heat = np.where(inside & (q > .34 + .3 * fan * (1 - np.abs(along_))), np.clip(1.5 * q - .42 - .24 * fan * (q < .84), .16, 1.05), 0)
    core = inside & (q > .06 + .4 * fan) & (heat == 0)
    out = over(paint(np.maximum(heat, blur(np.clip(heat, 0, 1), 3) * .4), BLOOD, 10), tone(core, (30, 14, 22), .94))
    rng = random.Random(11)
    for _ in range(34):  # embers left behind
        a, far, size = rng.uniform(-.8, .8), rng.uniform(.02, .5), rng.uniform(.012, .026)
        x, y = a, -.36 + .75 * a * a + far
        out[np.abs(u - x) + np.abs(v - y) < size] = (1, .42, .14, 1)
    return out


def katana(hot):
    """A katana that lies ahead, its edge down; `hot` is the moment before it breaks."""
    way = [(16, 10.4), (6, 9.6), (-4, 8.4), (-12, 6.6), (-15.6, 5.2)]
    if hot:
        out = limb(way, (4.4, 4.4, 4.2, 3.6, 1), (ORANGE, YELLOW, ORANGE, YELLOW), 1.8) + limb([(z, y - 1.5) for z, y in way], (1.6, 1.6, 1.6, 1.4, .6), HOT, 1.2)
        out += [b((6.7, y - 2.6, z - .4), (9.3, y + 2.6, z + .5), INK, ("x", turn)) for z, y, turn in ((11, 10, 24), (5.4, 9.5, -30), (.6, 9, 18), (-5.4, 8.1, -22), (-9.6, 7.2, 30))]
    else:
        out = limb(way, (4.4, 4.4, 4.2, 3.6, 1), BONE, 1.4) + limb([(z, y + 1.4) for z, y in way], (1.7, 1.7, 1.6, 1.4, .6), IRON, 1.9)
    out += [b((4.4, 5.6, 15.6), (11.6, 14.6, 17.2), GOLD), b((6.2, 7.6, 17), (9.8, 12.4, 18.6), CRIMSON), b((6.4, 8.6, 18.4), (9.6, 12.6, 30), WINE), b((6, 8.2, 29.6), (10, 13, 31.6), GOLD)]
    return out + [b((6.1, 9.6, z), (9.9, 11.6, z + 1.2), GOLD, ("x", 45)) for z in (20, 23, 26)]


def splinter():
    """A piece of the broken blade."""
    return [b((5.6, 3, 7), (10.4, 13, 9), ORANGE, ("z", 12)), b((4.4, 5, 7.3), (6.6, 12.6, 8.7), HOT, ("z", 12)), b((6.6, 11.6, 7.2), (10.4, 15, 8.8), YELLOW, ("z", 40)), b((6.4, .8, 7.2), (9.4, 4.4, 8.8), RED, ("z", -24))]


def rift():
    """The ground cut in two: plates lean away on both sides, lava stands between them; it runs along the way ahead."""
    out, rng = [], random.Random(3)
    out += [b((6.2, 6.4, -11), (9.8, 8.9, 27), RED), b((6.8, 7, -13), (9.2, 9.3, 29), ORANGE), b((7.4, 7.4, -8), (8.6, 9.6, 24), HOT)]
    for k in range(9):
        z = -15 + 5 * k
        size = math.sin(math.pi * (k + .8) / 9.6)
        for side in (-1, 1):
            tall, turn = (3 + 4.4 * size) * rng.uniform(.8, 1.2), side * -rng.uniform(26, 52)
            x = 8 + side * (1.2 + 1.2 * size)
            out.append(b((min(x, x + side * tall), 7, z + rng.uniform(-.4, .4)), (max(x, x + side * tall), 9.2, z + 5 + rng.uniform(-.6, .6)), rng.choice((DEEP, BASALT, PALE, BASALT)), ("z", -turn), origin=(x, 8, z)))
            out.append(b((min(x, x + side * .9), 7.2, z + .4), (max(x, x + side * .9), 9.4, z + 4.4), (YELLOW, ORANGE)[k % 2], ("z", -turn), origin=(x, 8, z)))
    return out


# ---------------------------------------------------------------- 101 the fortune teller

def bazalt_znak():
    """The sign of embers she draws in the air: a flame that looks at you, in a circle that is not closed."""
    n = 96

    def strokes(d, at, unit):
        def line(points, thick):
            way = spline(points, closed=False)
            for k, (x, y) in enumerate(way):
                r = thick * (.45 + .55 * math.sin(math.pi * (k + 1) / (len(way) + 1))) * unit
                cx, cy = at(x, y)
                d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=255)
        line([(math.sin(a) * .84, -math.cos(a) * .84) for a in np.linspace(.32, TURN - .32, 26)], .062)  # the circle
        line([(.02, -.92), (.3, -.42), (.46, .02), (.34, .42), (0, .56)], .062)  # the flame, right side and left side
        line([(.02, -.92), (-.12, -.48), (-.4, -.16), (-.42, .24), (0, .56)], .062)
        line([(-.27, .12), (0, -.1), (.27, .12)], .042)  # the eye in it
        line([(-.27, .12), (0, .32), (.27, .12)], .042)
        x, y = at(0, .11)
        d.ellipse([x - .085 * unit, y - .1 * unit, x + .085 * unit, y + .1 * unit], fill=255)
    lines = pen(n, strokes)
    grain = fbm((n, n), (12, 12), 6)
    return over(paint(np.where(lines > .3, .72 + .34 * soft(blur(lines, 1.4), .45, .95) - .26 * (grain - .4), 0), EMBER, 9), tone(np.clip(blur(lines, 3) * 1.5, 0, 1), (226, 44, 14), .8))


CARD = ((36, 28, 40), (226, 168, 52), (120, 24, 30))


def card(w, h, picture):
    """One of her cards: a black face in a golden frame, with a picture on it (parts for `drawn`)."""
    k = h / w
    black, gold, wine = CARD
    corner = lambda x, y, c=.14: [(-x + c, -y), (x - c, -y), (x, -y + c), (x, y - c), (x - c, y), (-x + c, y), (-x, y - c), (-x, -y + c)]
    return [(gold, corner(.97, k - .03)), (black, corner(.85, k - .15)), (wine, corner(.76, k - .24, .1)), (black, corner(.7, k - .3, .1))] + picture


def bazalt_karty():
    """Four faces on one sheet: the flame, the volcano, the eye, and the back of every card."""
    fire, hot, light, rock, pale = (232, 74, 20), (255, 164, 40), (255, 236, 150), (92, 80, 98), (132, 118, 138)
    gold = CARD[1]
    flame_ = [(fire, [(.05, -1.0), (.34, -.4), (.5, .16), (.36, .68), (0, .86), (-.38, .68), (-.5, .2), (-.26, -.2), (-.14, .02)], "soft"), (hot, [(.02, -.34), (.26, .16), (.22, .6), (0, .74), (-.24, .56), (-.22, .24), (-.08, .22)], "soft"), (light, [(0, .14), (.12, .42), (0, .64), (-.12, .42)], "soft")]
    hill = [(rock, [(-.6, .84), (-.2, -.06), (.22, -.06), (.62, .84)]), (pale, [(-.6, .84), (-.2, -.06), (-.06, -.06), (-.26, .84)]), (fire, [(-.2, -.06), (.22, -.06), (.3, .16), (.1, .12), (.14, .5), (.02, .2), (-.1, .3), (-.12, .1), (-.26, .1)]),
            (fire, [(0, -.12), (-.3, -.62), (-.08, -.44), (.04, -.94), (.16, -.46), (.38, -.66), (.12, -.12)]), (light, [(.02, -.14), (-.06, -.4), (.05, -.62), (.12, -.38), (.08, -.14)]), (hot, (-.46, -.5, .08, .08)), (hot, (.46, -.4, .07, .07))]
    eye = [(hot, [(-.62, 0), (0, -.48), (.62, 0), (0, .48)], "soft"), (CARD[0], [(-.5, 0), (0, -.36), (.5, 0), (0, .36)], "soft"), (fire, (0, 0, .27, .29)), (light, (0, 0, .16, .18)), (CARD[0], (0, 0, .05, .2))]
    eye += [(gold, [(x * .8, y), (x * 1.1, y * 1.55)], .07) for x, y in ((0, -.62), (-.34, -.5), (.34, -.5), (0, .62), (-.34, .5), (.34, .5))]
    back = [(gold, [(0, -.96), (.5, 0), (0, .96), (-.5, 0)]), (CARD[2], [(0, -.76), (.38, 0), (0, .76), (-.38, 0)]), (gold, [(0, -.4), (.2, 0), (0, .4), (-.2, 0)]), (light, (0, 0, .09, .11))]
    sheets = [drawn(32, card(32, 48, one), h=48, glow=(fire, hot, light), light=.16, line=.3) for one in (flame_, hill, eye, back)]
    return np.concatenate([np.concatenate(sheets[:2], axis=1), np.concatenate(sheets[2:], axis=1)], axis=0)


def bazalt_karta():
    """The last card: a meteor over a burning horizon."""
    fire, hot, light, rock = (232, 74, 20), (255, 164, 40), (255, 236, 150), (84, 72, 90)
    parts = [((70, 22, 34), [(-.66, .5), (.66, .34), (.66, 1.14), (-.66, 1.14)]), ((150, 34, 24), [(-.66, .82), (-.3, .7), (.1, .8), (.66, .62), (.66, 1.14), (-.66, 1.14)])]
    parts += [(CARD[0], [(-.66, 1.14), (-.62, .92), (-.4, .98), (-.3, .86), (-.1, 1.0), (.14, .9), (.3, 1.0), (.5, .88), (.66, 1.0), (.66, 1.14)])]
    parts += [(fire, [(-.64, -1.16), (-.1, -.66), (.5, -.12), (.42, .42), (-.12, .4), (-.4, -.1), (-.66, -.72)], "soft"), (hot, [(-.5, -.9), (.0, -.44), (.44, -.02), (.3, .34), (-.08, .28), (-.3, -.1)], "soft"), (light, [(-.24, -.52), (.2, -.2), (.4, .06), (.2, .26), (-.04, .16)], "soft")]
    parts += [((52, 42, 56), (.17, .1, .3, .3)), (rock, (.12, .04, .22, .22)), (hot, [(-.02, .12), (.16, .18), (.3, .04)], .06), (hot, [(.16, .18), (.2, .36)], .05)]
    parts += [(light, (x, y, r, r)) for x, y, r in ((.5, -.86, .035), (.3, -1.04, .025), (.56, -.5, .025), (-.5, .2, .03), (-.56, -.1, .02))]
    parts += [(hot, [(.0, .7), (.06, .56)], .03), (hot, [(.34, .62), (.4, .5)], .03), (hot, [(-.3, .62), (-.34, .48)], .03)]
    return drawn(64, card(64, 96, parts), h=96, glow=(fire, hot, light), light=.16, line=.3)


def bazalt_oko():
    """An eye of lava in the ground: lids of broken crust, a burning iris, and a slit that sees everything."""
    w, h = 128, 64
    u, v = plane(w, h)
    lid = lambda much: much * (1 - np.abs(u / .97) ** 2.1)  # how high the opening is at each place
    torn = fbm((h, w), (6, 12), 5)
    r = np.hypot(u * 2, v) / .92
    a = np.arctan2(v, u * 2)
    white = np.abs(v) < lid(.68)
    strands = noise((48, 1), (24, 1), 9)[(((a / TURN) % 1) * 48).astype(int) % 48, 0]
    iris = r < .74
    heat = np.where(white, .5 + .24 * torn - .2 * np.abs(u), 0)
    heat = np.where(white & iris, .66 + .34 * soft(r, .7, .2) + .22 * (strands - .5), heat)
    heat = np.where(white & (np.abs(r - .74) < .06), .3, heat)
    heat = np.where(white & (np.abs(u * 2) < .23 * np.clip(1 - np.abs(v / .66), 0, 1) ** .6), 1.05, heat)
    slit = white & (np.abs(u * 2) < .13 * np.clip(1 - np.abs(v / .6), 0, 1) ** .6)
    crust = np.abs(v) < lid(.84) * (.92 + .3 * torn)
    seams = cracks(w, 31, 1.5)[w // 2 - h // 2:w // 2 + h // 2]
    out = tone(crust, (46, 38, 50), 1)
    out = over(tone(crust & ~white & (torn > .52), (84, 72, 88)), out)
    out = over(paint(np.where(crust & ~white, np.maximum(seams * .9, soft(.12 - np.abs(np.abs(v) - lid(.68)), 0, .12) * .8), 0), EMBER, 9), out)
    out = over(paint(heat, EMBER, 10), out)
    out = over(tone(slit, (18, 8, 14)), out)
    out = over(tone(np.hypot((u + .16) * 2, v + .3) < .1, (255, 252, 236)), out)
    return over(out, tone(blur(np.where(crust, 1, 0), 4), (255, 80, 16), .5))


def meteor():
    """A meteor that flies ahead: black rock, split all over, white-hot in front, fire streaming back from it."""
    rock = [((1.6, 1.6, -1), (14.4, 14.4, 12), BASALT, None), ((3.4, -.4, 1), (12.6, 16.4, 10), DEEP, None), ((-.4, 3.4, 1), (16.4, 12.6, 10), DEEP, None),
            ((.4, 6, -2.8), (5, 14, 5), VIOLET, ("y", 20)), ((11, 1.6, -3), (15.6, 8.4, 5), PALE, ("y", -24)), ((3, 9, 3), (13, 15.6, 11), DEEP, ("z", 22)), ((8.4, 11, -3), (13.4, 15, 4), DEEP, ("z", -20)), ((2, 1, -2.6), (7.4, 4.6, 4), BASALT, ("z", 24))]
    out = [b(*one[:3], one[3]) for one in rock]
    out += [b((1, 6.8, -3.4), (15, 9, 11), ORANGE, ("z", 14)), b((6.8, .4, -3.4), (9, 15.8, 11), ORANGE, ("z", 20)), b((3.2, 3.2, -3.6), (12.8, 12.8, -1), RED, ("z", 8)), b((4.2, 4.2, -5), (11.8, 11.8, -3), ORANGE, ("z", 30)),
            b((5.2, 5.2, -6.2), (10.8, 10.8, -4), YELLOW, ("z", 12)), b((6.4, 6.4, -7), (9.6, 9.6, -5), HOT)]
    for size, z0, z1, colour in ((5.6, 11, 17, YELLOW), (4.6, 14, 22, ORANGE), (3.2, 18, 27, RED), (1.8, 23, 31.6, CRIMSON)):
        out.append(b((8 - size, 8 - size, z0), (8 + size, 8 + size, z1), colour, ("z", 18 * size)))
    for x, y, z, long, colour in ((2, 12, 11, 9, ORANGE), (13, 13, 10, 12, RED), (12.6, 3, 11, 8, YELLOW), (3, 3.4, 10, 13, RED)):
        out.append(b((x - 1.3, y - 1.3, z), (x + 1.3, y + 1.3, z + long), colour))
    return out


# ---------------------------------------------------------------- 102 the smith

def hammer(fiery):
    """His hammer, the handle to the left and the head at the right end, its faces up and down: the red one with golden
    caps he carries, or the great one of iron with fire inside."""
    out = [b((-14, 6.9, 6.9), (17, 9.1, 9.1), WOOD), b((-15.6, 6.4, 6.4), (-12.6, 9.6, 9.6), GOLD), b((-4, 6.6, 6.6), (-2.6, 9.4, 9.4), GOLD), b((13, 6.2, 6.2), (17, 9.8, 9.8), IRON)]
    if not fiery:
        return out + [b((16.4, -.6, 2.4), (27.6, 16.6, 13.6), CRIMSON), b((15.8, -2.6, 1.8), (28.2, 1.4, 14.2), GOLD), b((15.8, 14.6, 1.8), (28.2, 18.6, 14.2), GOLD), b((19.6, 5.6, 1.6), (24.4, 10.4, 14.4), GOLD), b((17.4, -3.2, 3.4), (26.6, -2.4, 12.6), YELLOW)]
    out += [b((15.4, -1, .6), (29, 17, 15.4), DEEP), b((14.6, -4, -.4), (29.8, 1, 16.4), IRON), b((14.6, 15, -.4), (29.8, 20, 16.4), IRON), b((16, -5.4, 1), (28.4, -3.6, 15), YELLOW), b((17.6, -6, 2.6), (26.8, -5, 13.4), HOT)]
    out += [b((x, 2, -.2), (x + 1.8, 14, 16.2), ORANGE, ("z", turn)) for x, turn in ((17.4, 14), (21.6, -10), (25.6, 12))] + [b((15, 7, -.1), (29.4, 8.6, 16.1), YELLOW, ("z", 6)), b((14.4, 5, 3), (30, 11, 13), RED)]
    for x, z, tall, colour in ((16.6, 3, 5, ORANGE), (20, 10, 8, RED), (22.6, 4.6, 7, YELLOW), (25.4, 11, 6, ORANGE), (27, 4, 9, RED), (18.6, 13, 6, YELLOW)):
        out.append(b((x - 1.3, 19, z - 1.3), (x + 1.3, 20 + tall, z + 1.3), colour, ("z", 8 if x < 22 else -10)))
    return out


def anvil():
    """An anvil on the ground, its horn to the left, a bar of hot iron on top."""
    out = [b((-1, 8, 1.6), (19, 10.6, 14.4), BASALT), b((1.4, 10.4, 2.8), (16.6, 12.2, 13.2), DEEP), b((4, 12, 4.4), (14, 17.6, 11.6), IRON), b((1, 16.6, 3.4), (17, 18.6, 12.6), DEEP),
           b((-3, 18.2, 2.8), (21, 23, 13.2), IRON), b((20.6, 19.4, 3.8), (26, 22.8, 12.2), DEEP), b((-3.4, 21.8, 2.4), (21.4, 23.4, 13.6), PALE)]
    out += limb([(-2.4, 20.6), (-7, 20.9), (-11.4, 21.6), (-14.4, 22.6)], (5.4, 4.2, 2.6, .8), (IRON, IRON, PALE), (10, 7.4, 4.6, 1.2), axis="z")
    return out + [b((2.6, 23, 6), (16, 24.6, 10), ORANGE), b((4.6, 23.4, 6.6), (12.6, 25, 9.4), YELLOW), b((6.6, 23.6, 7.2), (10.4, 25.3, 8.8), HOT), b((-.6, 12.8, 7), (3.6, 14.4, 9), ORANGE), b((14.6, 12.8, 7), (18.4, 14.4, 9), ORANGE)]


def bazalt_snop(phase=0.0):
    """Sparks that spray from under a hammer: long curved streaks, bright at their heads."""
    n = 64
    u, v = grid(n)
    heat = np.zeros((n, n))
    rng = random.Random(16)
    for k in range(27):
        angle, far = math.radians(-80 + 160 * k / 26 + rng.uniform(-4, 4)), rng.uniform(1.1, 2.1)
        t1 = .4 + .6 * ((k * .37 + phase * .5) % 1)
        for j in range(24):
            t = t1 * (.5 + .5 * j / 23)
            x, y = math.sin(angle) * far * t, .98 - math.cos(angle) * far * t + .6 * t * t * abs(math.sin(angle))
            size = .016 + .018 * (j > 18)
            heat = np.maximum(heat, np.where(np.abs(u - x) + np.abs(v - y) < size * 1.5, .34 + .72 * j / 23, 0))
    r = np.hypot(u, (v - 1) * 1.2)
    heat = np.maximum(heat, np.clip(1.25 - r / .24, 0, 1))
    return paint(np.maximum(heat, blur(np.clip(heat, 0, 1), 1.6) * .42), EMBER, 9)


def bazalt_dzwiek():
    """The sound of the anvil on the ground: three rings that tremble like strings."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    heat = np.zeros((n, n))
    for away, waves, wide, much in ((.9, 16, .04, 1), (.68, 12, .034, .8), (.47, 9, .03, .6)):
        heat = np.maximum(heat, np.where(np.abs(r - away - .035 * np.sin(waves * a)) < wide, much, 0))
    return paint(np.maximum(heat, blur(heat, 1.6) * .42), ((0, 120, 60, 10, 0), (.12, 150, 80, 16, .4), (.35, 210, 130, 32, .85), (.6, 246, 190, 70, 1), (.8, 255, 232, 140, 1), (1, 255, 253, 232, 1)), 8)


def blade():
    """A blade straight from the fire, still without a handle: white-hot at its point, dull red at the tang."""
    out = [b((5.4, 6.9, 17), (10.6, 9.1, 25), WINE), b((6.4, 7.2, 24), (9.6, 8.8, 30), INK), b((3, 6.6, 14), (13, 9.4, 18), CRIMSON)]
    for z0, z1, half, colour in ((8, 15, 4.4, RED), (0, 8.6, 4.2, ORANGE), (-8, .6, 3.8, YELLOW)):
        out += [b((8 - half, 7.1, z0), (8 + half, 8.9, z1), colour), b((8 - half - .9, 7.6, z0), (8 - half + .4, 8.4, z1), HOT), b((8 + half - .4, 7.6, z0), (8 + half + .9, 8.4, z1), HOT)]
    out += [b((5, 7.2, -11), (11, 8.8, -7), YELLOW), b((5.6, 7, -13), (10.4, 9, -7), HOT, ("y", 45)), b((6.9, 6.4, -9), (9.1, 9.6, 15), HOT)]
    return out + [b((x, 9, z), (x + 2, 9.6, z + 1.6), DEEP) for x, z in ((4.6, 10), (9.6, 5.4), (5.2, 1), (9, 13))]


# ---------------------------------------------------------------- 103 the huntress

def bazalt_szakal():
    """Her sign in the sky: the head of a jackal with a mane of fire, its mouth open."""
    fur, lit, dark, muzzle = (58, 49, 66), (88, 76, 98), (30, 25, 36), (226, 120, 42)
    red, orange, yellow, light = (196, 40, 18), (250, 116, 26), (255, 190, 62), (255, 240, 176)

    def mane(points, far, near, seed):
        rng = random.Random(seed)
        ends = []
        for k in range(3, points * 2 + 1):  # from beside the ear down one side; `mirror` makes the other
            a = math.pi * k / (points * 2)
            away = far * rng.uniform(.86, 1.04) if k % 2 == 0 else near * rng.uniform(.92, 1.06)
            ends.append((math.sin(a + .16 * (k % 2 == 0)) * away * .98, -math.cos(a + .16 * (k % 2 == 0)) * away * .94 + .03))
        return ends + [(0, .3), (0, -.3)]
    parts = [(red, mane(7, .98, .66, 4)), (orange, mane(7, .82, .56, 9)), (yellow, mane(6, .66, .46, 2))]
    parts += [(fur, [(.1, -.36), (.3, -.98), (.42, -.9), (.56, -.16), (.36, .02)]), (muzzle, [(.24, -.4), (.34, -.8), (.46, -.22), (.34, -.16)]), (lit, [(.1, -.36), (.3, -.98), (.32, -.84), (.2, -.36)])]
    parts += [(fur, [(0, -.5), (.32, -.42), (.52, -.12), (.5, .14), (.3, .34), (.24, .62), (0, .7)], "soft"), (lit, [(0, -.48), (.22, -.42), (.36, -.22), (.12, -.12), (0, -.04)], "soft"), (dark, [(.5, .1), (.3, .32), (.26, .5), (.24, .22)])]
    parts += [((226, 168, 52), [(0, -.5), (.09, -.38), (0, -.2)]), (light, (0, -.36, .035, .05))]
    parts += [(dark, [(.1, -.06), (.42, -.2), (.38, .06), (.16, .08)]), (light, [(.15, -.03), (.38, -.14), (.34, .03), (.19, .05)]), (dark, [(.25, -.09), (.3, -.1), (.28, .04), (.25, .04)])]
    parts += [(muzzle, [(0, .06), (.13, .1), (.2, .34), (.14, .44), (0, .46)], "soft"), (dark, [(0, .12), (.1, .14), (.06, .25), (0, .27)]), (red, [(0, .44), (.17, .42), (.15, .74), (0, .84)], "soft"), (yellow, [(0, .56), (.09, .56), (.08, .74), (0, .78)], "soft")]
    parts += [((244, 236, 218), [(.08, .42), (.16, .42), (.125, .58)]), ((244, 236, 218), [(.07, .8), (.14, .74), (.11, .62)])]
    return drawn(96, parts, mirror=True, glow=(red, orange, yellow, light), light=.2, line=.3)


def bazalt_lapa():
    """The print of her paw, burning: a pad, four toes and claws; the toes point ahead."""
    hot, rim = (255, 214, 110), (238, 78, 20)
    pads = [(0, .36, .4, .32), (-.62, -.12, .19, .25, -24), (-.23, -.5, .19, .27, -8), (.23, -.5, .19, .27, 8), (.62, -.12, .19, .25, 24)]
    parts = [((60, 20, 16), (p[0], p[1], p[2] + .11, p[3] + .11, *p[4:])) for p in pads] + [(rim, p) for p in pads] + [(hot, (p[0], p[1] + .03, p[2] * .58, p[3] * .58, *p[4:])) for p in pads]
    parts += [(rim, [(x - .07, y), (x + d, y - .24), (x + .07, y)]) for x, y, d in ((-.7, -.38, -.1), (-.25, -.8, -.03), (.25, -.8, .03), (.7, -.38, .1))]
    return halo(drawn(32, parts, glow=(hot, rim), light=.1, line=None), (255, 80, 16), 2.4, .7)


def bazalt_trop():
    """A burning trail on the ground that goes on and on: embers in the middle, tongues licking out to both sides."""
    w, h = 32, 64
    u, v = plane(w, h)
    t = (v + 1) / 2
    heat = np.clip(1.05 - np.abs(u - .1 * np.sin(TURN * t)) / .26, 0, 1) ** .7
    for k in range(8):
        for side in (-1, 1):
            at, long = (k + .5 * (side > 0)) / 8, .62 + .3 * math.sin(k * 2.3 + side)
            s = np.clip(side * u / long, 0, 1)
            off = np.abs((t - at + .07 * s + .5) % 1 - .5) / (.062 * (1 - s) + 1e-3)
            heat = np.maximum(heat, np.where((side * u > 0) & (s < 1), np.clip(1 - off, 0, 1) ** .5 * (1 - .66 * s), 0))
    wrapped = np.concatenate([heat] * 3)
    return over(paint(np.maximum(heat, blur(wrapped, 2)[h:2 * h] * .4), EMBER, 9), tone(np.clip(1.3 - np.abs(u) / .5, 0, 1), (34, 20, 20), .7))


def bazalt_cel():
    """The mark of the hunted, on the ground: a broken ring and three arrowheads that point at the prey."""
    n = 64
    u, v = grid(n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 360
    heat = np.where((np.abs(r - .84) < .055) & ((a + 14) % 40 < 27), .9, 0)
    heat = np.maximum(heat, np.where((np.abs(r - .38) < .035), .7, 0))
    for turn in (60, 180, 300):
        q = math.radians(turn)
        along_, side = u * math.sin(q) - v * math.cos(q), u * math.cos(q) + v * math.sin(q)  # `along_` runs outwards
        heat = np.maximum(heat, np.where((along_ > .46) & (along_ < .74) & (np.abs(side) < (along_ - .46) * .72) & (along_ < .66 + .3 * np.abs(side) + .02), 1, 0))
        heat = np.maximum(heat, np.where((along_ > .66) & (along_ < .98) & (np.abs(side) < .035), .92, 0))
    return paint(np.maximum(heat, blur(heat, 1.8) * .5), EMBER, 9)


def arrow():
    """A burning arrow that flies ahead."""
    out = [b((7.1, 7.1, -6), (8.9, 8.9, 23), WOOD), b((5, 6.4, -9.4), (11, 9.6, -5.6), ORANGE), b((6.4, 5, -9.6), (9.6, 11, -5.8), ORANGE), b((6, 6.2, -12.6), (10, 9.8, -9), YELLOW), b((7, 7, -15.6), (9, 9, -12), HOT)]
    out += [b((x - .9, y - .9, z), (x + .9, y + .9, z + long), colour) for x, y, z, long, colour in ((5.4, 9, -6, 8, YELLOW), (10.4, 9.4, -6, 6, RED), (10, 6, -6, 9, ORANGE), (6, 5.8, -6, 5, RED), (8, 10.6, -5, 10, ORANGE))]
    for turn, colour in ((90, GOLD), (-30, CRIMSON), (-150, CRIMSON)):
        out.append(b((8, 7.6, 16), (12.8, 8.4, 24.4), colour, ("z", turn), origin=(8, 8, 20)))
    return out


def bow():
    """A bow of fire, drawn, its arrow pointing ahead."""
    half = [(15, 26.6), (8.4, 22.8), (3, 16.4), (1.4, 8)]
    out = limb(half, (1.4, 2.4, 3.2, 3.4), (YELLOW, ORANGE, RED), (1.6, 2.2, 2.6, 2.8)) + limb([(z, 16 - y) for z, y in half], (1.4, 2.4, 3.2, 3.4), (YELLOW, ORANGE, RED), (1.6, 2.2, 2.6, 2.8))
    out += limb([(15, 26.6), (24, 8)], (.8, .8), HOT, .8) + limb([(15, -10.6), (24, 8)], (.8, .8), HOT, .8)
    out += [b((6.2, 5, -.6), (9.8, 11, 3.6), GOLD), b((6.8, 24.4, 14), (9.2, 29.6, 17), RED, ("x", 24)), b((6.8, -13.6, 14), (9.2, -8.4, 17), RED, ("x", -24))]
    return out + [b((7.3, 7.3, -8), (8.7, 8.7, 24), WOOD), b((6, 6.4, -12), (10, 9.6, -7.6), YELLOW), b((7, 7, -15), (9, 9, -11.6), HOT)]


# ---------------------------------------------------------------- 104 the master of slag

def trident():
    """His trident, as tall as a gate, its points down."""
    out = [b((6.9, 4, 6.9), (9.1, 32, 9.1), WOOD), b((5.4, 1, 5.4), (10.6, 6, 10.6), GOLD), b((6.2, 14, 6.2), (9.8, 16, 9.8), GOLD), b((6.2, 24, 6.2), (9.8, 26, 9.8), GOLD), b((-3, -1, 6.2), (19, 2.4, 9.8), GOLD)]
    out += [b((6.2, -13, 6.4), (9.8, .4, 9.6), ORANGE), b((7, -16, 7), (9, -12.8, 9), HOT)]
    for x in (-3, 16):
        out += [b((x, -9, 6.6), (x + 3, .6, 9.4), YELLOW), b((x + .7, -12.4, 7.1), (x + 2.3, -8.8, 8.9), HOT)]
    return out + [b((x, 1.6, 6.8), (x + 2, 5.4, 9.2), RED) for x in (-2.4, 16.4)]


def bazalt_morze():
    """The sea of stone from above: six-sided heads of columns, lava in the seams, brighter towards the middle."""
    n = 96
    u, v = grid(n)
    size = .17
    x, y = u / size, v / size / (math.sqrt(3) / 2)  # rows of a honeycomb
    best, second, own = np.full((n, n), 9.0), np.full((n, n), 9.0), np.zeros((n, n))
    for row in range(-8, 9):
        for col in range(-8, 9):
            cx, cy = (col + .5 * (row % 2)) * size, row * size * math.sqrt(3) / 2
            d = np.hypot(u - cx, v - cy)
            near = d < best
            second = np.where(near, best, np.minimum(second, d))
            own = np.where(near, (row * 31 + col * 17) % 7, own)
            best = np.where(near, d, best)
    seam, r = second - best, np.hypot(u, v)
    alive = r < .92 - .035 * (own % 4)
    shade = np.array((40, 58, 74, 50, 66, 46, 82))[own.astype(int)] / 255 * (1.12 - .35 * soft(v - (v // .1) * .1, 0, .1))
    stone = np.stack([shade, shade * .9, shade * 1.1, np.where(alive, 1, 0)], axis=-1)
    line = np.where(alive, np.clip(1.15 - seam / .05, 0, 1) * (1.05 - .55 * r), 0)
    return over(paint(np.maximum(line, blur(line, 2) * .5), EMBER, 9), stone)


def pillar(short):
    """One column of basalt that comes out of the ground."""
    if short:
        return column(8, 8, 6, 8, 20, DEEP, RED) + [b((1.4, 12, 6.6), (2.6, 16, 9.4), ORANGE), b((13.4, 11, 5), (14.6, 14, 8), ORANGE)]
    out = column(8, 8, 5.4, 8, 31, BASALT, YELLOW) + column(8, 8, 6, 8, 14, DEEP) + column(8, 8, 5.9, 19, 21, VIOLET)
    return out + [b((2, 15, 7), (3.2, 22, 9), ORANGE), b((6, 22, 2.2), (8, 28, 3.6), RED), b((12.6, 16, 6), (14, 24, 8.4), RED), b((7, 14, 12.6), (9.4, 21, 13.9), ORANGE)]


def pillars():
    """Seven columns grown together, the middle one the highest."""
    out = column(8, 8, 5.6, 8, 31.4, BASALT, HOT)
    for k, (high, colour, top) in enumerate(((23, DEEP, ORANGE), (27, VIOLET, YELLOW), (20, PALE, RED), (25, DEEP, ORANGE), (18, BASALT, RED), (22, PALE, YELLOW))):
        a = math.radians(60 * k + 30)
        out += column(8 + math.sin(a) * 11.2, 8 + math.cos(a) * 11.2, 5.4, 8, high, colour, top)
    return out + [b((8 + math.sin(a) * 5.6 - 1, 8, 8 + math.cos(a) * 5.6 - 1), (8 + math.sin(a) * 5.6 + 1, 24, 8 + math.cos(a) * 5.6 + 1), ORANGE, ("y", 30)) for a in (0, TURN / 3, TURN * 2 / 3)]


def organ():
    """A row of the great organ: seven pipes of basalt with golden rims and glowing mouths, on one plinth."""
    out = [b((-15, 8, 1.6), (31, 11.4, 14.4), DEEP), b((-15.6, 10.8, 1), (31.6, 12.4, 15), GOLD)]
    for k, high in enumerate((20, 24, 28, 31, 28, 24, 20)):
        x = -10.6 + 6.2 * k
        out += column(x, 8, 2.9, 12, high, (BASALT, VIOLET, PALE, BASALT)[min(k, 6 - k)], INK) + octagon(3.3, high - 1.6, high - .4, GOLD, x=x)
        out += [b((x - 1.5, 14.6, 4.3), (x + 1.5, 17.6, 11.7), YELLOW), b((x - 2, 17.4, 4), (x + 2, 18.4, 12), INK), b((x - 1, 14, 4.2), (x + 1, 15, 11.8), HOT)]
    return out


def island():
    """A piece of the sea of stone in the air: heads of columns on top, their broken roots below, and his one eye in front."""
    rng = random.Random(9)
    out = column(8, 8, 6.4, -15, 27, BASALT, ORANGE)
    for count, away, r, low, high in ((6, 11.6, 5.6, -8, 25), (12, 20, 4.2, 3, 21)):
        for k in range(count == 12, count):  # none where the face is
            a = TURN * (k + .5 * (count == 6)) / count
            x, z = 8 + math.sin(a) * away * (.96 if count == 12 else 1), 8 + math.cos(a) * away * (.96 if count == 12 else 1)
            y0, y1 = low + rng.uniform(-3, 4), high + rng.uniform(-3, 2)
            out += column(x, z, min(r, 28.4 - z, 31.9 - x, min(x, z) + 15.9), y0, y1, rng.choice((BASALT, DEEP, VIOLET, PALE)), rng.choice((None, None, RED, ORANGE)))
            if k % 2:
                out.append(b((x - .9, y0 - rng.uniform(2, 5), z - .9), (x + .9, y0 + .4, z + .9), rng.choice((ORANGE, YELLOW, RED))))
    out += octagon(16.4, 10.4, 12, ORANGE) + octagon(9, -3, -1.4, RED)
    face = [b((-2, 4, 29), (18, 20.4, 30.6), INK), b((-3.4, 3, 28.6), (-1, 21.6, 31.4), GOLD), b((17, 3, 28.6), (19.4, 21.6, 31.4), GOLD), b((-3.4, 19.4, 28.6), (19.4, 21.8, 31.4), GOLD), b((-3.4, 2.6, 28.6), (19.4, 5, 31.4), GOLD),
            b((3.4, 7, 30), (12.6, 17.4, 31.2), YELLOW), b((4.8, 8.6, 30.4), (11.2, 15.8, 31.6), HOT), b((6.8, 8, 30.8), (9.2, 16.4, 31.9), INK)]
    return out + face


PICTURES = {
    "bazalt_skala": (bazalt_skala, 1, 0),
    "bazalt_rysy": (bazalt_rysy, 1, 0),
    "bazalt_szczelina": (lambda: gash(64, 5, True), 1, 0),
    "bazalt_smuga_lawy": (lambda: gash(64, 9, False), 1, 0),
    "bazalt_ogar": (bazalt_ogar, 2, 2),
    "bazalt_osa": (bazalt_osa, 2, 1),
    "bazalt_plaster": (bazalt_plaster, 1, 0),
    "bazalt_kropla": (bazalt_kropla, 1, 0),
    "bazalt_jezioro": (bazalt_jezioro, 3, 3),
    "bazalt_kolo": (bazalt_kolo, 1, 0),
    "bazalt_bum": (bazalt_bum, 1, 0),
    "bazalt_wytrysk": (bazalt_wytrysk, 3, 2),
    "bazalt_popiol": (bazalt_popiol, 1, 0),
    "bazalt_krag": (bazalt_krag, 1, 0),
    "bazalt_pioro": (bazalt_pioro, 1, 0),
    "bazalt_traba": (bazalt_traba, 4, 2),
    "bazalt_oczy": (bazalt_oczy, 1, 0),
    "bazalt_erupcja": (bazalt_erupcja, 3, 2),
    "bazalt_nic": (bazalt_nic, 1, 0),
    "bazalt_siec": (bazalt_siec, 1, 0),
    "bazalt_dech": (bazalt_dech, 3, 1),
    "bazalt_sciana": (bazalt_sciana, 3, 2),
    "bazalt_palnik": (bazalt_palnik, 1, 0),
    "bazalt_manometr": (bazalt_manometr, 1, 0),
    "bazalt_wskazowka": (bazalt_wskazowka, 1, 0),
    "bazalt_para": (bazalt_para, 2, 2),
    "bazalt_struga": (bazalt_struga, 2, 2),
    "bazalt_odlew": (bazalt_odlew, 1, 0),
    "bazalt_odcisk": (bazalt_odcisk, 1, 0),
    "bazalt_hak": (bazalt_hak, 1, 0),
    "bazalt_rana": (bazalt_rana, 1, 0),
    "bazalt_rana_ogien": (bazalt_rana_ogien, 1, 0),
    "bazalt_luk": (bazalt_luk, 1, 0),
    "bazalt_znak": (bazalt_znak, 1, 0),
    "bazalt_karty": (bazalt_karty, 1, 0),
    "bazalt_karta": (bazalt_karta, 1, 0),
    "bazalt_oko": (bazalt_oko, 1, 0),
    "bazalt_snop": (bazalt_snop, 2, 2),
    "bazalt_dzwiek": (bazalt_dzwiek, 1, 0),
    "bazalt_szakal": (bazalt_szakal, 1, 0),
    "bazalt_lapa": (bazalt_lapa, 1, 0),
    "bazalt_trop": (bazalt_trop, 1, 0),
    "bazalt_cel": (bazalt_cel, 1, 0),
    "bazalt_morze": (bazalt_morze, 1, 0),
}


def models():
    solid = {"bazalt_leb_g": sideways(hound()), "bazalt_leb_d": sideways(hound_jaw()), "bazalt_zadlo": sting(), "bazalt_wlocznia": spear(), "bazalt_przyboj": wave(),
             "bazalt_stozek": raised(cone()), "bazalt_bomba": bomb(),
             "bazalt_szabla": fang(), "bazalt_kly": rock_fangs(), "bazalt_czaszka_g": sideways(skull()), "bazalt_czaszka_d": sideways(skull_jaw()), "bazalt_glaz": boulder(), "bazalt_mur": rampart(),
             "bazalt_kiel": fang_of_embers(), "bazalt_odnoze": cage_leg(), "bazalt_szpony": talons(), "bazalt_ogon": sideways(wyvern_tail()),
             "bazalt_drzwiczki": furnace_door(), "bazalt_palenisko": furnace_mouth(), "bazalt_szufla": shovel(), "bazalt_wegiel": coal(), "bazalt_kadz": ladle(), "bazalt_stempel": stamp(),
             "bazalt_katana": sideways(katana(False)), "bazalt_katana_zar": sideways(katana(True)), "bazalt_ulamek": splinter(), "bazalt_rozpadlina": rift(),
             "bazalt_meteor": meteor(), "bazalt_mlot": hammer(False), "bazalt_mlot_zar": hammer(True), "bazalt_kowadlo": anvil(), "bazalt_ostrze": blade(),
             "bazalt_strzala": arrow(), "bazalt_luk_ognia": bow(), "bazalt_trojzab": trident(), "bazalt_slup": pillar(False), "bazalt_slup_n": pillar(True), "bazalt_slupy": pillars(),
             "bazalt_organy": organ(), "bazalt_wyspa": island()}
    made = {name: ({"s": "bazalt_skala"}, elements) for name, elements in solid.items()}
    made.update({name: ({"t": name}, flat("t")) for name in ("bazalt_rysy", "bazalt_jezioro", "bazalt_kolo", "bazalt_krag", "bazalt_plaster", "bazalt_siec",
                                                                "bazalt_palnik", "bazalt_odlew", "bazalt_odcisk", "bazalt_dzwiek", "bazalt_lapa", "bazalt_cel", "bazalt_morze")})
    # Half as wide as they are long.
    made.update({name: ({"t": name}, [sheet_of("t", "y", 4, 12, 0, 16)]) for name in ("bazalt_szczelina", "bazalt_smuga_lawy", "bazalt_trop")})
    # Pictures that turn to the viewer, and those that stand on the ground.
    made.update({name: ({"t": name}, shining("t"), UPRIGHT) for name in ("bazalt_osa", "bazalt_bum", "bazalt_popiol", "bazalt_hak", "bazalt_luk", "bazalt_znak", "bazalt_szakal")})
    made["bazalt_snop"] = ({"t": "bazalt_snop"}, upright("t", 1), UPRIGHT)
    made["bazalt_oczy"] = ({"t": "bazalt_oczy"}, strip("t", 1, .5), UPRIGHT)
    made["bazalt_wytrysk"] = ({"t": "bazalt_wytrysk"}, upright("t", .667), UPRIGHT)
    made["bazalt_dech"] = ({"t": "bazalt_dech"}, upright("t", .667), UPRIGHT)
    made["bazalt_sciana"] = ({"t": "bazalt_sciana"}, upright("t", 1), UPRIGHT)
    made["bazalt_nic"] = ({"t": "bazalt_nic"}, crossed("t", .25))
    made["bazalt_para"] = ({"t": "bazalt_para"}, upright("t", .667), UPRIGHT)
    made["bazalt_struga"] = ({"t": "bazalt_struga"}, upright("t", .333), UPRIGHT)
    made["bazalt_rana"] = ({"t": "bazalt_rana"}, strip("t", 1, .333), UPRIGHT)
    made["bazalt_rana_ogien"] = ({"t": "bazalt_rana_ogien"}, strip("t", 1, .667), UPRIGHT)
    made["bazalt_manometr"] = ({"t": "bazalt_manometr"}, shining("t"), UPRIGHT)
    made["bazalt_wskazowka"] = ({"t": "bazalt_wskazowka"}, strip("t", .25, 1), UPRIGHT)
    # The sign lies on the ground too, and is drawn one quarter after another, clockwise from the top.
    made["bazalt_znak_p"] = ({"t": "bazalt_znak"}, flat("t"))
    made.update({"bazalt_znak_" + k: ({"t": "bazalt_znak"}, part("t", 1, 1, uv), UPRIGHT) for k, uv in zip("abcd", ((8, 0, 16, 8), (8, 8, 16, 16), (0, 8, 8, 16), (0, 0, 8, 8)))})
    # The cards on the sheet: the flame, the volcano, the eye, their back; and the large one, whole and torn in two.
    made.update({f"bazalt_karta_{k + 1}": ({"t": "bazalt_karty"}, sign("t", .667, 1, uv), UPRIGHT) for k, uv in enumerate(((0, 0, 8, 8), (8, 0, 16, 8), (0, 8, 8, 16), (8, 8, 16, 16)))})
    made["bazalt_karta_6"] = ({"t": "bazalt_karta"}, sign("t", .667, 1), UPRIGHT)
    made["bazalt_karta_6l"], made["bazalt_karta_6p"] = (({"t": "bazalt_karta"}, part("t", .667, 1, uv), UPRIGHT) for uv in ((0, 0, 8, 16), (8, 0, 16, 16)))
    made["bazalt_oko"] = ({"t": "bazalt_oko"}, [sheet_of("t", "y", 0, 16, 4, 12)])
    # The breath of the wyvern along a way, its narrow end at the one who breathes.
    made["bazalt_buch"] = ({"t": "bazalt_dech"}, [sheet_of("t", "y", 0, 16, 0, 16, uv=(0, 16, 16, 0), turn=("z", a)) for a in (LEAN, -LEAN)])
    made["bazalt_erupcja"] = ({"t": "bazalt_erupcja"}, upright("t", .5), UPRIGHT)
    made["bazalt_traba"] = ({"t": "bazalt_traba"}, upright("t", 1), UPRIGHT)
    made["bazalt_pioro"] = ({"t": "bazalt_pioro"}, crossed("t", .5))
    made["bazalt_kropla"] = ({"t": "bazalt_kropla"}, crossed("t", 1))
    # The hounds stand on the ground and run to the right, or to the left.
    made["bazalt_ogar"] = ({"t": "bazalt_ogar"}, upright("t", 1.5), UPRIGHT)
    made["bazalt_ogar_l"] = ({"t": "bazalt_ogar"}, upright("t", 1.5, left=True), UPRIGHT)
    return made
