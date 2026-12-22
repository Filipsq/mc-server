"""Shapes of the wind katana (Kazen). See `legendy_attacks.py`.

The idea: the blade is so thin that the cut is a white line at first. A moment later the line opens and the wind comes
out of it. So everything here is lines and gaps, hardly any body: air is what is seen between them.
"""

import math
import random

import numpy as np

from legendy_attack_kit import (UPRIGHT, blur, box, crescent, facing, fbm, flat, glint, grid, noise, paint, pen, plane,
                                puff, ribbon, shining, soft, strip, swatches, swath, swept, tilted)

# From the air around a line to the line itself.
WIND = ((0, 40, 150, 150, 0), (.14, 52, 176, 168, .26), (.34, 96, 220, 196, .52), (.56, 158, 244, 218, .78),
        (.78, 222, 255, 242, .95), (1, 255, 255, 255, 1))
HAZE = ((0, 120, 200, 190, 0), (.3, 150, 218, 204, .22), (.7, 196, 238, 226, .4), (1, 236, 252, 246, .6))


def lanes(across, along, count, seed, rough=.5):
    """Streams of air side by side, each of its own strength and length: heat for `across` 0..1 and `along` 0..1."""
    rng = np.random.default_rng(seed)
    k = np.clip((across * count).astype(int), 0, count - 1)
    middle = (np.arange(count) + rng.uniform(.3, .7, count)) / count
    wide = rng.uniform(.1, .26, count) / count
    start, end = rng.uniform(0, .22, count), 1 - rng.uniform(0, rough, count)
    s = np.clip((along - start[k]) / (end[k] - start[k]), 0, 1)
    thin = wide[k] * np.sin(s * math.pi) ** .5
    return soft(thin - np.abs(across - middle[k]), 0, .012) * rng.uniform(.5, 1, count)[k] * (s > 0) * (s < 1)


def wiatr_linia():
    """The cut at the moment it is made: nothing but a line, thickest where the blade was fastest."""
    n = 160
    u, v, r, t = swept(n, 168)
    alive = (t > 0) & (t < 1)
    s = np.sin(np.clip(t, 0, 1) * math.pi) ** .7
    heat = np.where(alive, soft(.004 + .02 * s - np.abs(r - .93), 0, .012), 0)
    second = np.where(alive & (t > .12) & (t < .7), soft(.007 - np.abs(r - .872), 0, .008) * .6, 0)
    return paint(np.maximum(np.maximum(heat, second), blur(heat, 2.6) * .62), WIND, 10)


def wiatr_rozciecie():
    """The same cut a moment later: it has opened, and air pours through it."""
    n = 160
    u, v, r, t = swept(n, 168)
    s = np.sin(np.clip(t, 0, 1) * math.pi)
    alive = (t > 0) & (t < 1)
    outer, inner = .93 + .045 * s, .93 - .36 * s ** 1.3
    across = (r - inner) / np.maximum(outer - inner, 1e-3)
    inside = alive & (across > 0) & (across < 1)
    streams = np.where(inside, lanes(across, t, 8, 6), 0)
    body = np.where(inside, .2 + .2 * fbm((n, n), (6, 6), 5), 0) * soft(across, 0, .3)
    thick = .008 + .016 * s
    rim = np.where(alive, np.maximum(soft(thick - np.abs(r - outer + .01), 0, .012), .8 * soft(thick * .7 - np.abs(r - inner), 0, .012)), 0)
    return paint(np.maximum(np.maximum(rim, streams * .82), body), WIND, 10)


def wiatr_kreska():
    """A straight cut seen from the front, at the moment it is made."""
    u, v = plane(128, 32)
    thin = .16 * np.clip(1 - np.abs(u), 0, 1) ** .8
    line = soft(thin - np.abs(v), -.02, .06) * (np.abs(u) < .99)
    halo = np.clip(1 - np.abs(v) / (.75 * np.clip(1 - np.abs(u), .01, 1) ** .7), 0, 1) ** 1.6 * .6
    return paint(np.maximum(line, halo), WIND, 9)


def wiatr_szpara():
    """The same cut a moment later, open: two bright lips and the wind between them."""
    u, v = plane(144, 48)
    half = .94 * np.clip(1 - np.abs(u) ** 1.7, 0, 1) ** 1.25
    across = (v / np.maximum(half, 1e-3) + 1) / 2
    inside = np.abs(v) < half
    streams = np.where(inside, lanes(across, (u + 1) / 2, 7, 23, .35), 0)
    body = np.where(inside, .2 + .2 * np.abs(across - .5) * 2, 0)
    lip = soft(.1 + .06 * (1 - np.abs(u)) - np.abs(np.abs(v) - half), 0, .09) * (np.abs(u) < .985)
    return paint(np.maximum(np.maximum(lip, streams * .85), body), WIND, 9)


def wiatr_smuga():
    """The way of a blade that keeps turning: fine lines of air behind a bright edge."""
    n = 176
    u, v, r, t = swept(n, 200)
    alive = (t >= 0) & (t < 1)
    age = np.clip(1 - t, 0, 1)
    across = (r - .5) / .47
    streams = np.where(alive & (across > 0) & (across < 1), lanes(across, t, 11, 12, .75) * age ** .7, 0)
    haze = np.where(alive & (across > 0) & (across < 1), .3 * age * across, 0)
    edge = np.where(alive, soft(.004 + .02 * age - np.abs(r - .955), 0, .012) * (.35 + .65 * age), 0)
    head = np.where(alive & (across > -.4) & (across < 1), soft(.03 - t, 0, .03), 0)
    return paint(np.maximum(np.maximum(streams * .85, edge), np.maximum(haze, head)), WIND, 10)


def wiatr_wir():
    """A whirl of air seen from above: arms that run together towards a calm eye."""
    n = 160
    u, v = grid(n)
    r = np.hypot(u, v)
    a = np.degrees(np.arctan2(v, u))
    heat = np.zeros((n, n))
    rng = random.Random(5)
    for k in range(9):
        big = k % 3 == 0
        turn = (a - k * 40 - 250 * np.sqrt(np.clip(r, 0, 1)) + 360) % 360 - 180
        lo, hi = (.2, .98) if big else (rng.uniform(.3, .5), rng.uniform(.74, .95))
        s = np.clip((r - lo) / (hi - lo), 0, 1)
        wide = (15 if big else 5) * np.sin(s * math.pi) ** .6
        off = np.abs(turn)
        arm = np.where((r > lo) & (r < hi), soft(wide - off, 0, 3), 0)
        # The outer side of an arm is bright, the inner side is only air.
        heat = np.maximum(heat, arm * np.where(big, .34 + .66 * soft(turn, 0, wide * .7 + 1), .8))
    return paint(heat, WIND, 9)


def wiatr_wiertlo(phase=0.0):
    """Wind wound around a thrust: threads that run together to a tip in front. They run on, frame by frame."""
    n = 96
    u, v = grid(n)
    up = (1 - v) / 2  # 0 at the wide end, 1 at the tip
    wide = .16 + .78 * np.clip(1 - up, 0, 1) ** 1.35
    x = u / wide
    inside = np.abs(x) < 1
    front = np.sqrt(np.clip(1 - x * x, 0, 1))
    heat = np.zeros((n, n))
    for turns, start, thick, bright in ((2.6, 0, .13, 1), (2.6, .5, .05, .7), (2.6, .27, .03, .5), (2.6, .76, .03, .5)):
        lead = (turns * up ** 1.3 + np.arcsin(np.clip(x, -1, 1)) / (2 * math.pi) + start - phase) % 1
        off = np.abs(lead - .25)
        heat = np.maximum(heat, np.where(inside, soft(thick * (.35 + .65 * front) - off, 0, thick * .6), 0) * bright * (.3 + .7 * front))
    air = np.where(inside, .2 * front * (.6 + .4 * noise((n, n), (7, 5), 4, phase)), 0)
    heat = np.maximum(heat, air) * soft(up, 0, .22) * soft(1.0 - up, 0, .04)
    return paint(heat, WIND, 9)


def wiatr_sierp():
    """The blade of air: clear as glass, with a white cutting edge and streams that bend around it."""
    n = 144
    u, v, along, across, inside = crescent(n, -.92, -.3, .42)
    tips = soft(1 - np.abs(along), 0, .3)
    streams = np.where(inside, lanes(across, (along + 1) / 2, 8, 3, .3), 0) * tips
    body = np.where(inside, .2 + .24 * across ** 2, 0)
    edge = np.where(inside, soft(across, .8, .93), 0)
    back = np.where(inside, soft(.07 - across, 0, .07), 0) * .6
    heat = np.maximum(np.maximum(streams * .85, body), np.maximum(edge, back))
    return paint(np.maximum(heat, blur(edge, 2) * .6), WIND, 10)


def wiatr_lejek(phase=0.0):
    """The funnel of a tornado from the side: narrow foot, wide mouth, bands of wind running round and up."""
    n = 128
    u, v = grid(n)
    up = (1 - v) / 2
    sway = .09 * np.sin(2 * math.pi * (up * .8 + phase)) * (1 - up) + .05 * np.sin(2 * math.pi * (up * 1.7 - phase))
    wide = .13 + .74 * up ** 1.25 + .06 * soft(.12 - up, 0, .12)
    x = (u - sway) / wide
    inside = np.abs(x) < 1
    round_ = np.arcsin(np.clip(x, -1, 1)) / math.pi  # -.5 .. .5 around the visible half
    band = (up * 6.5 + round_ * 1.5 - phase) % 1
    strong = (np.floor(up * 6.5 + round_ * 1.5 - phase).astype(int) * 7) % 5 / 5
    streams = np.where(inside, soft(.2 - np.abs(band - .5), 0, .16) * (.45 + .5 * strong), 0)
    fine = np.where(inside, soft(.07 - np.abs((up * 13 + round_ * 2.6 - 2 * phase) % 1 - .5), 0, .07) * .55, 0)
    depth = .25 + .3 * np.abs(x) ** 2.5
    torn = noise((n, n), (9, 7), 14, phase)
    body = np.where(inside, depth * (.7 + .5 * torn), 0)
    rim = np.where(inside, soft(np.abs(x), .88, .97) * (.5 + .5 * torn), 0)
    heat = np.maximum(np.maximum(streams, fine), np.maximum(body * .8, rim * .8))
    heat = heat * soft(.985 - up, 0, .1) * (torn > soft(up, .8, 1.02) * .7)
    bits = (noise((n, n), (24, 24), 31, phase) > .88) & (np.abs(x) < 1.5) & (np.abs(x) > .7) & (up < .9)
    return paint(np.where(bits, .75, heat), WIND, 8)


def wiatr_smuzka():
    """A wisp of wind: one curl, the size of a leaf."""
    curve = lambda t: (-.75 + 1.35 * t - .35 * np.clip(t - .6, 0, 1) ** 2 * 6, .35 - .95 * np.sin(t * 2.5) * t ** .6 + .9 * np.clip(t - .62, 0, 1))
    band, t, side = ribbon(40, curve, lambda t: .025 + .1 * np.sin(np.clip(t, 0, 1) * math.pi) ** .8, 48)
    return paint(np.where(band, .55 + .45 * (1 - np.abs(side)), 0), WIND, 6)


def wiatr_podmuch():
    """A gust that hits: curls of wind thrown outwards around an empty middle."""
    n = 128
    heat = np.zeros((n, n))
    rng = random.Random(3)
    for k in range(11):
        a = 2 * math.pi * (k + rng.uniform(-.2, .2)) / 11
        near, far, bend = rng.uniform(.16, .3), rng.uniform(.68, .97), rng.uniform(.5, .95)

        def curve(t, a=a, near=near, far=far, bend=bend):
            r = near + (far - near) * t
            return np.cos(a + bend * t ** 1.5) * r, np.sin(a + bend * t ** 1.5) * r
        band, t, side = ribbon(n, curve, lambda t, w=rng.uniform(.03, .055): w * np.sin(np.clip(t * .96 + .04, 0, 1) * math.pi) ** .7 + .002, 40)
        heat = np.maximum(heat, np.where(band, (.5 + .5 * soft(side, -.3, .8)) * (1 - .35 * t), 0))
    r = np.hypot(*grid(n))
    ring = soft(.03 - np.abs(r - .4), 0, .03) * .55 * (noise((n, n), (9, 9), 6) > .35)
    return paint(np.maximum(heat, ring), WIND, 9)


def wiatr_krag():
    """The sign of the wind on the ground: two thin rings and hooks between them that all lean one way."""
    def draw(d, at, unit):
        for radius, width in ((.96, .016), (.9, .008), (.5, .014)):
            x0, y0 = at(-radius, -radius)
            x1, y1 = at(radius, radius)
            d.ellipse([x0, y0, x1, y1], outline=255, width=max(1, int(width * unit)))
        for k in range(8):
            a = 2 * math.pi * k / 8
            points = []
            for i in range(26):  # a hook that grows out of the inner ring and curls up under the outer one
                t = i / 25
                r = .5 + .33 * math.sin(min(1, t * 1.25) * math.pi / 2) - .12 * max(0, t - .7) * 3
                b = a + t * .95 - max(0, t - .72) * 1.6
                points.append(at(math.cos(b) * r, math.sin(b) * r))
            for i, (p, q) in enumerate(zip(points, points[1:])):
                d.line([p, q], fill=255, width=max(1, int((.012 + .034 * math.sin((i + 1) / 26 * math.pi)) * unit)))
        for k in range(3):  # three blades of wind in the middle
            a = 2 * math.pi * k / 3
            points = [at(math.cos(a + t / 20 * 1.7) * (.08 + .34 * t / 20), math.sin(a + t / 20 * 1.7) * (.08 + .34 * t / 20)) for t in range(21)]
            for i, (p, q) in enumerate(zip(points, points[1:])):
                d.line([p, q], fill=255, width=max(1, int((.014 + .05 * math.sin((i + 1) / 21 * math.pi)) * unit)))
    line = pen(160, draw)
    return paint(np.maximum(line * .95, blur(line, 2.4) * .42), WIND, 9)


def wiatr_ped():
    """Speed itself: streaks of a body too fast to see, thick at the front (top) and torn off behind."""
    n = 128
    u, v = grid(n)
    along = (v + 1) / 2
    rng = np.random.default_rng(19)
    count = 17
    k = np.clip(((u + 1) / 2 * count).astype(int), 0, count - 1)
    x = (u + 1) / 2 * count % 1 - .5
    middle = np.abs((k + .5) / count * 2 - 1)
    start = rng.uniform(0, .25, count)[k] + .3 * middle ** 2
    length = rng.uniform(.4, 1, count)[k] * (1 - .5 * middle)
    s = np.clip((along - start) / length, 0, 1)
    wide = rng.uniform(.1, .42, count)[k] * (1 - s) ** .6 * soft(s, 0, .05)
    heat = np.where((s > 0) & (s < 1), soft(wide - np.abs(x), 0, .1) * (1 - .55 * s) * rng.uniform(.55, 1, count)[k], 0)
    return paint(heat, WIND, 8)


def wiatr_kurz():
    return puff(48, 21, HAZE, 10)


def wiatr_stal():
    """Swatches of the blades that ride in the storm: clear air, white edge, the guard of the real katana."""
    return swatches(((206, 250, 236, .82), (255, 255, 255, 1), (112, 226, 200, .8), (47, 196, 192, .9), (236, 252, 246, .9), (150, 240, 214, .7)),
                    .04, 5, glow=(1,))


def blade_of_wind():
    """A katana made of wind, lying forward (towards -z): one of many, so only a few boxes."""
    parts = []
    for k, (z0, z1, dx) in enumerate(((3, 8.4, 0), (-3, 3, .35), (-9, -3, 1.0), (-14, -9, 1.9))):
        parts.append(box((7.1 - dx, 7.7, z0), (8.7 - dx, 8.3, z1), 0, glow=True))
        parts.append(box((8.7 - dx, 7.78, z0), (9.5 - dx, 8.22, z1), 1, glow=True))
        parts.append(box((6.5 - dx, 7.74, z0), (7.1 - dx, 8.26, z1), 2, glow=True))
    parts.append(box((6.0, 7.75, -16), (7.0, 8.25, -14), 1, glow=True))
    parts.append(box((5.4, 6.9, 8.4), (10.6, 9.1, 9.3), 3, glow=True))
    parts.append(box((7.3, 7.4, 9.3), (8.7, 8.6, 16), 4, glow=True))
    return parts


PICTURES = {
    "wiatr_linia": (wiatr_linia, 1, 0),
    "wiatr_rozciecie": (wiatr_rozciecie, 1, 0),
    "wiatr_kreska": (wiatr_kreska, 1, 0),
    "wiatr_szpara": (wiatr_szpara, 1, 0),
    "wiatr_smuga": (wiatr_smuga, 1, 0),
    "wiatr_wir": (wiatr_wir, 1, 0),
    "wiatr_wiertlo": (wiatr_wiertlo, 4, 1),
    "wiatr_sierp": (wiatr_sierp, 1, 0),
    "wiatr_lejek": (wiatr_lejek, 6, 1),
    "wiatr_smuzka": (wiatr_smuzka, 1, 0),
    "wiatr_podmuch": (wiatr_podmuch, 1, 0),
    "wiatr_krag": (wiatr_krag, 1, 0),
    "wiatr_ped": (wiatr_ped, 1, 0),
    "wiatr_blysk": (lambda: glint(96, WIND), 1, 0),
    "wiatr_kurz": (wiatr_kurz, 1, 0),
    "wiatr_stal": (wiatr_stal, 1, 0),
}


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("wiatr_wir", "wiatr_wiertlo", "wiatr_krag", "wiatr_ped")}
    for name in ("wiatr_linia", "wiatr_rozciecie", "wiatr_smuga"):
        made[name] = ({"t": name}, swath("t"))
    made["wiatr_sierp"] = ({"t": "wiatr_sierp"}, tilted("t"))
    made["wiatr_kurz"] = ({"t": "wiatr_kurz"}, facing("t"))
    for name in ("wiatr_blysk", "wiatr_smuzka", "wiatr_podmuch"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["wiatr_kreska"] = ({"t": "wiatr_kreska"}, strip("t"), UPRIGHT)
    made["wiatr_szpara"] = ({"t": "wiatr_szpara"}, strip("t", 2, .667), UPRIGHT)
    # The whirl once more, standing across the way of a thrust.
    made["wiatr_kolo"] = ({"t": "wiatr_wir"}, shining("t"), UPRIGHT)
    made["wiatr_lejek"] = ({"t": "wiatr_lejek"}, shining("t", 8), UPRIGHT)
    made["wiatr_katana"] = ({"s": "wiatr_stal"}, blade_of_wind())
    return made
