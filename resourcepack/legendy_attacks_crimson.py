"""Shapes of the ruby sword (Crimson): silk that follows the blade, crystals
that grow out of a cut, and light that runs back to the sword. Everything is crystal and light, nothing bleeds. See `legendy_attacks.py`.

What stands on the floor (crystals, the crest of the wave) is a picture with sharp points that turns towards the viewer,
like the plants and the amethyst of the game itself.
"""

import math

import numpy as np

from legendy_attack_kit import (UPRIGHT, blur, crossed, fbm, flat, grid, noise, over, paint, pen, plane, sheet_of, shining, soft,
                                standing, swath, swept)

RUBY = [(0, 38, 0, 12, 0), (.1, 78, 4, 24, .75), (.28, 142, 10, 36, .95), (.48, 206, 24, 54, 1), (.68, 246, 78, 98, 1), (.86, 255, 172, 180, 1), (1, 255, 246, 242, 1)]
SILK = [(0, 96, 6, 28, 0), (.25, 150, 14, 44, .5), (.55, 226, 40, 70, .82), (.8, 255, 128, 142, .95), (1, 255, 240, 236, 1)]
DEEP = [(0, 24, 0, 10, 0), (.2, 44, 2, 18, .8), (.5, 104, 8, 32, .92), (.75, 188, 24, 52, .96), (1, 255, 110, 122, 1)]
LIGHT = [(0, 200, 20, 50, 0), (.3, 236, 50, 76, .35), (.65, 255, 136, 146, .75), (1, 255, 248, 244, 1)]
ARC = 118  # degrees of the way that the pictures of a cut show


def around(r, t, long=ARC):
    """Where a point of a swing lies on its picture: `r` from the hand, `t` 0 at the blade to 1 at the end of its trail."""
    b = math.radians(t * long)
    return -r * math.sin(b), -r * math.cos(b)


def shard(d, at, x, y, lean, long, wide, light=1.0):
    """A long crystal with four faces, its root at x, y; `lean` degrees to the right."""
    a = math.radians(lean)
    ax, ay, px, py = math.sin(a), -math.cos(a), math.cos(a), math.sin(a)
    p = lambda along, side: at(x + ax * long * along + px * wide * side, y + ay * long * along + py * wide * side)
    tip, ridge, root = p(1, 0), p(.7, -.22), p(-.04, -.1)
    for points, heat in (([p(-.04, -.55), p(.64, -1), tip, ridge, root], .56), ([root, ridge, tip, p(.72, .92), p(-.04, .55)], .3), ([ridge, tip, p(.72, .92)], .42), ([p(.1, -.6), p(.64, -1), tip, p(.62, -.62)], .92)):
        d.polygon(points, fill=int(255 * min(1, heat * light)))


# ---------------------------------------------------------------- the cut, and what it turns into

def strands(t, r, count, first, spread, seed=0.0):
    """Silk: strands that leave the edge of the blade together and flutter apart behind it."""
    heat = np.zeros(t.shape)
    for k in range(count):
        s = k / max(1, count - 1)
        way = first - spread * s * np.clip(t, 0, 1) ** .7 + .035 * np.clip(t, 0, 1) * np.sin(t * (7 + 2 * k) + k * 1.9 + seed)
        wide = (.034 - .012 * s) * np.clip(1 - t, 0, 1) ** .6 + .002
        heat = np.maximum(heat, np.clip(1.15 - np.abs(r - way) / wide * .8, 0, 1) * (1 - .5 * t) * (1 - .3 * s))
    return heat


def rubin_smuga():
    """The way of the blade: loose red silk."""
    n = 192
    u, v, r, t = swept(n, ARC)
    alive = (t >= 0) & (t < 1)
    line = np.where(alive, strands(t, r, 6, .9, .44), 0)
    veil = np.where(alive & (r < .91) & (r > .9 - .42 * np.clip(t, 0, 1) ** .7), .34 * (1 - t) * (.7 + .6 * noise((n, n), (5, 5), 4)), 0)
    return over(paint(line, SILK, 9), paint(veil, SILK, 7))


def rubin_szpon():
    """The hook: a claw of ruby that comes down from the right, its point ahead, with splinters flying off its root."""
    n = 128
    root, over_the_top, bend, tip = (.8, .1), (.62, -1.1), (-.98, -1.04), (-.8, .86)

    def middle(s):
        a, b, c, d = (1 - s) ** 3, 3 * s * (1 - s) ** 2, 3 * s * s * (1 - s), s ** 3
        return tuple(a * p + b * q + c * r + d * t for p, q, r, t in zip(root, over_the_top, bend, tip))

    points = [middle(k / 48) for k in range(49)]

    def edge(k, wide):
        k = min(48, max(0, k))
        (px, py), (qx, qy) = points[max(0, k - 1)], points[min(48, k + 1)]
        dx, dy = qx - px, qy - py
        size = math.hypot(dx, dy)
        x, y = points[k]
        return x - dy / size * wide, y + dx / size * wide  # to the outside of the bend

    half = lambda k: .23 * math.sin(math.pi * min(48, max(0, k)) / 48) ** .62 * (1.06 - .22 * k / 48)

    def draw(d, at, unit):
        for k, long in ((5, .16), (12, .26), (19, .2), (26, .24), (33, .14)):  # thorns along its back
            a, b, c = edge(k - 2, half(k) * .8), edge(k + 3, half(k) * .8), edge(k - 4, half(k) + long)
            d.polygon([at(*a), at(*c), at(*b)], fill=int(255 * .46))
            d.polygon([at((a[0] + b[0]) / 2, (a[1] + b[1]) / 2), at(*c), at(*b)], fill=int(255 * .9))
        out, inner, ridge = [edge(k, half(k)) for k in range(49)], [edge(k, -half(k)) for k in range(49)], [edge(k, half(k) * .1) for k in range(49)]
        d.polygon([at(*q) for q in out + inner[::-1]], fill=int(255 * .42))
        rng = np.random.default_rng(3)
        for k in range(0, 48, 6):  # facets: pointed ones, like a cut stone
            for face, heat in (([out[k], out[min(48, k + 6)], ridge[min(48, k + 4)]], .68), ([out[k], ridge[min(48, k + 4)], ridge[max(0, k - 2)]], .56), ([inner[k], inner[min(48, k + 6)], ridge[min(48, k + 4)]], .26)):
                d.polygon([at(*q) for q in face], fill=int(255 * heat * rng.uniform(.93, 1.08)))
        d.line([at(*q) for q in ridge], fill=int(255 * .84), width=max(1, int(.016 * unit)))
        d.line([at(*q) for q in out], fill=255, width=max(2, int(.032 * unit)))
        for x, y, lean, long in ((.9, .3, 150, .34), (.72, .42, 172, .26), (.94, .02, 118, .16), (.6, .3, 190, .2)):
            shard(d, at, x, y, lean, long, .05, 1.0)
    line = pen(n, draw)
    glow = blur(line, 5) * .5
    return over(paint(line, RUBY, 10), paint(np.where(glow > .1, glow, 0), LIGHT, 5))


def rubin_linia():
    """The thin line a cut leaves before it opens; its ends run out into nothing."""
    u, v = plane(96, 32)
    heat = np.clip(1.25 - np.abs(v) / (.3 * np.clip(1 - np.abs(u), 0, 1) ** .7 + .001), 0, 1)
    return paint(heat, LIGHT, 7)


def rubin_rana():
    """The line has widened: ruby grows out of it, upwards and downwards, the longest crystals in the middle."""
    w, h = 144, 48

    def draw(d, at, unit):
        rng = np.random.default_rng(6)
        for k in range(27):
            s = (k - 13) / 13
            up = k % 2 == 0
            shard(d, at, .93 * s, .012 if up else -.012, (0 if up else 180) + (24 if up else -24) * s + rng.uniform(-7, 7), (.31 * (1 - s * s) ** .8 + .03) * rng.uniform(.72, 1), .034 * (1.1 - .5 * abs(s)), rng.uniform(.9, 1.1))
        d.polygon([at(-.99, 0), at(0, -.02), at(.99, 0), at(0, .02)], fill=255)
    line = pen(w, draw)[(w - h) // 2:(w + h) // 2]
    glow = blur(line, 3) * .5
    return over(paint(line, RUBY, 9), paint(np.where(glow > .1, glow, 0), LIGHT, 5))


# ---------------------------------------------------------------- crystals

def druse(seed, count, lean, tall):
    def drawing():
        rng = np.random.default_rng(seed)

        def draw(d, at, unit):
            order = sorted(range(count), key=lambda k: -abs(k - (count - 1) / 2))
            for k in order:
                s = 0 if count == 1 else 2 * k / (count - 1) - 1
                long = tall * (1 - .52 * abs(s)) * rng.uniform(.84, 1.05)
                shard(d, at, .34 * s, .98, lean * s + rng.uniform(-5, 5), long, rng.uniform(.095, .125) * (1.15 - .3 * abs(s)), rng.uniform(.88, 1.1))
        line = pen(96, draw)
        u, v = grid(96)
        line = line * (.72 + .36 * (1 - v) / 2)  # dark at the root, light in the points
        glow = blur(line, 3) * .4
        return over(paint(line, RUBY, 10), paint(np.where(glow > .1, glow, 0), LIGHT, 4))
    return drawing


def rubin_ciern():
    """A piece of the hedge: two stems that arch over one another, full of thorns."""
    w, h = 128, 64

    def draw(d, at, unit):
        for shift, high, heat in ((.22, .84, .72), (-.12, 1.06, 1.0)):
            stem = lambda s: (-1.02 + 2.04 * s, 1.0 - high * 1.5 * math.sin(math.pi * s) ** .8 + shift * .4)
            for k in range(11):
                s = .05 + k * .09
                (x, y), (a, b) = stem(s), stem(s + .035)
                nx, ny = (b - y), -(a - x)
                size, out = math.hypot(nx, ny), (.42 if k % 2 == 0 else -.34)
                tip = (x + nx / size * out * .55 + (a - x) * 1.6, y + ny / size * out * 1.2)
                d.polygon([at(x, y), at(a, b), at(*tip)], fill=int(255 * .55 * heat))
                d.polygon([at(x, y), at((x + a) / 2, (y + b) / 2), at(*tip)], fill=int(255 * .95 * heat))
            points = [stem(k / 40) for k in range(41)]
            for lift, shade, wide in ((0, .34, .1), (-.03, .64, .055), (-.05, 1, .02)):
                d.line([at(x, y + lift) for x, y in points], fill=int(255 * shade * heat), width=max(2, int(wide * unit)))
    return paint(pen(w, draw)[::w // h], RUBY, 9)  # drawn on a square, used at half its height


def rubin_ostrze():
    """One of the ten blades that circle: the sword itself, cut out of light. Its point is at the top."""
    w, h = 32, 112

    def draw(d, at, unit):
        x = lambda v: v * .28
        for points, heat in (([(x(-.62), .5), (x(-.72), -.62), (0, -1), (0, .5)], .74), ([(0, .5), (0, -1), (x(.72), -.62), (x(.62), .5)], .4), ([(x(-.62), .5), (x(-.72), -.62), (0, -1), (x(-.4), -.6), (x(-.36), .5)], 1),
                             ([(x(-.62), .2), (x(-1), .04), (x(-.64), .02)], .8), ([(x(.62), .2), (x(1), .04), (x(.64), .02)], .55), ([(x(-1), .5), (x(1), .5), (x(.8), .6), (x(-.8), .6)], .6), ([(x(-.24), .6), (x(.24), .6), (x(.2), .94), (x(-.2), .94)], .45)):
            d.polygon([at(a, b) for a, b in points], fill=int(255 * heat))
    line = pen(112, draw)[:, 40:72]
    glow = blur(line, 3) * .6
    return over(paint(line, RUBY, 9), paint(np.where(glow > .1, glow, 0), LIGHT, 5))


def rubin_okruch():
    """A splinter of ruby."""
    def draw(d, at, unit):
        shard(d, at, .1, .7, -12, 1.5, .34)
    return paint(pen(32, draw), RUBY, 7)


# ---------------------------------------------------------------- light

def rubin_blysk():
    """The moment of a hit: a four-pointed light with a heart of ruby."""
    n = 64
    u, v = grid(n)
    a, r = np.arctan2(v, u), np.hypot(u, v)
    ray = np.maximum(np.clip(1 - np.abs(v) / (.13 * np.clip(1 - np.abs(u), 0, 1) ** 1.6 + .001), 0, 1), np.clip(1 - np.abs(u) / (.13 * np.clip(1 - np.abs(v), 0, 1) ** 1.6 + .001), 0, 1))
    disc = np.clip(1.25 - r / .42, 0, 1)
    return paint(np.maximum(ray, disc), [(0, 220, 20, 60, 0), (.25, 246, 62, 88, .8), (.6, 255, 160, 168, 1), (1, 255, 252, 248, 1)], 7)


def rubin_szrama():
    """What a hit leaves on an enemy: a cut that is filled with crystal at once."""
    n = 96

    def draw(d, at, unit):
        for k in range(9):
            s = k / 4 - 1
            shard(d, at, .74 * s, .74 * s * -1 + .02, (-34 if k % 2 else 118) + 9 * math.sin(k * 2.3), (.46 if k % 2 else .4) * (1.05 - .6 * abs(s)), .075 * (1.1 - .5 * abs(s)), 1.05)
        d.line([at(-.86, .86), at(.86, -.86)], fill=255, width=int(.035 * unit))
    line = pen(n, draw)
    glow = blur(line, 4) * .5
    return over(paint(line, RUBY, 9), paint(np.where(glow > .1, glow, 0), LIGHT, 5))


def rubin_kropla(phase):
    """A drop of light on its way back to the sword."""
    n = 32
    u, v = grid(n)
    r = np.hypot(u, v + .1)
    drop = np.where(v < 0, np.abs(u) / np.maximum(.46 * np.clip(1 + v * .95, 0, 1), 1e-3) < 1, np.hypot(u, v) < .46)
    heat = np.where(drop, .62 + .3 * np.clip(-u - v * .5, -1, 1) + .08 * math.sin(phase * math.tau), 0)
    heat = np.where(np.hypot(u + .16, v - .04) < .13, 1, heat)
    glow = np.clip(1 - np.hypot(u, v * .8) / .95, 0, 1) * (.6 + .1 * math.sin(phase * math.tau))
    return over(paint(heat, RUBY, 7), paint(glow, LIGHT, 5))


def rubin_nic(phase):
    """A thread: two strands around each other, with light running along them. One block, it can be laid end to end."""
    w, h = 32, 64
    u, v = plane(w, h)
    y = (v + 1) / 2
    heat = np.zeros((h, w))
    for k in range(2):
        x = .42 * np.sin(math.tau * (y + k / 2))
        run = .5 + .5 * np.cos(math.tau * (y * 2 - phase * 2 + k * .25))
        heat = np.maximum(heat, np.clip(1 - np.abs(u - x) / .3, 0, 1) * (.5 + .5 * run))
    heat = np.maximum(heat, np.clip(1 - np.abs(u) / .16, 0, 1) * .6)
    return paint(heat, LIGHT, 7)


def rubin_puls():
    """A heartbeat that runs over the floor: two rings, the second one close behind the first."""
    n = 160
    u, v = grid(n)
    r = np.hypot(u, v)
    a = np.arctan2(v, u)
    rough = .02 * np.sin(a * 9) + .012 * np.sin(a * 23 + 1)
    line = lambda at, wide, heat: np.clip(1 - np.abs(r - at - rough) / wide, 0, 1) * heat
    haze = np.where((r < .92) & (r > .4), .3 * soft(r, .4, .92), 0)
    return over(paint(np.maximum(line(.92, .05, 1), line(.76, .035, .7)), SILK, 7), paint(haze, SILK, 5))


def rubin_dech(phase):
    """Soft red light."""
    n = 48
    u, v = grid(n)
    heat = np.clip(1 - np.hypot(u, v) / .95, 0, 1) ** 1.2 * (.72 + .5 * (fbm((n, n), (5, 5), 9, phase) - .5))
    return paint(heat * .85, SILK, 6)


# ---------------------------------------------------------------- the lance, the wave and the whirl

def rubin_pchniecie():
    """The thrust seen from above: a needle of light in a sleeve of silk that winds around it. The point is at the top."""
    w, h = 64, 160
    u, v = plane(w, h)
    y = (1 - v) / 2  # 0 at the hand, 1 at the point
    sleeve = .74 * np.clip(y / .1, 0, 1) ** .6 * np.clip(1 - y, 0, 1) ** .55
    needle = np.clip(1.2 - np.abs(u) / (.2 * np.clip((1.0 - y) * 1.4, 0, 1) ** .6 + .001), 0, 1) * np.clip(y / .12, 0, 1)
    heat = needle
    for k in range(3):
        x = sleeve * np.sin(y * 13 + k * math.tau / 3)
        wide = .1 * np.clip(1 - y, .15, 1)
        heat = np.maximum(heat, np.clip(1 - np.abs(u - x) / wide, 0, 1) * (.62 + .3 * np.cos(y * 13 + k * math.tau / 3)) * np.clip(y / .1, 0, 1) * np.clip((1 - y) / .1, 0, 1))
    return paint(heat, SILK, 9)


def rubin_fala(phase):
    """The crest of the wave from the front: it curls over, and crystals stand in it. Its foot is the lower edge."""
    w, h = 160, 80
    u, v = plane(w, h)
    y = (1 - v) / 2
    grain = fbm((h, w), (4, 10), 12, phase)
    top = (.52 + .1 * np.sin(u * 7 + phase * math.tau) + .1 * (grain - .5)) * np.clip(1 - np.abs(u) ** 3.2, 0, 1) ** .6
    s = y / np.maximum(top, 1e-3)
    inside = s < 1
    folds = .5 + .5 * np.sin(u * 17 + s * 5 + 4 * grain)
    body = np.where(inside, .16 + .3 * s + .24 * folds * s + .1 * grain, 0)
    foam = np.where(inside & (s > .8), .72 + 1.2 * (s - .8) + .25 * (grain - .5), 0)
    n = 160

    def draw(d, at, unit):
        for x, lean, long, wide in ((-.74, -26, .5, .045), (-.52, -10, .76, .06), (-.3, -16, .62, .05), (-.06, 3, .94, .075), (.2, 12, .74, .055), (.42, 6, .84, .06), (.62, 20, .6, .05), (.8, 30, .42, .04)):
            shard(d, at, x, .98, lean, long * .92, wide)
    spikes = pen(n, draw)[n - h:, :] * (.6 + .5 * y)
    return over(paint(foam, RUBY, 9), over(paint(np.where(s > .62, spikes, 0), RUBY, 9), paint(np.maximum(body, np.where(inside, .12, 0)), DEEP, 9)))


def rubin_wir():
    """The whirl under the player's feet: arms of silk that sink into a dark middle."""
    n = 256
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    turn = a - 2.6 * np.log(np.maximum(r, .03))
    wave = .5 + .5 * np.sin(turn * 5 + 1.6 * (fbm((n, n), (6, 6), 3) - .5) * 2)
    fine = .5 + .5 * np.sin(turn * 15 + 2.2)
    edge = .95 - .05 * (.5 + .5 * np.sin(turn * 5 + 1.2))
    inside = r < edge
    heat = np.where(inside, (.2 + .5 * wave ** 2 + .16 * fine * wave) * soft(r, .04, .5) * (1 - .25 * soft(r, .7, .95)) + .17, 0)
    line = np.where(inside, np.clip((wave - .93) / .07, 0, 1) * soft(r, .12, .4), 0)
    rim = np.clip(1 - np.abs(r - edge + .015) / .014, 0, 1) * .8
    return over(paint(np.maximum(line * .85, rim), SILK, 8), paint(heat, DEEP, 9))


# ---------------------------------------------------------------- light on the sword

def rubin_blask(phase):
    """Light that stands around the blade; the middle stays free for the blade itself."""
    w, h = 48, 96
    u, v = plane(w, h)
    y = (1 - v) / 2
    body = np.abs(u) / .3
    lick = fbm((h, w), (8, 4), 21, phase)
    reach = np.clip(y / .1, 0, 1) * np.clip((1.02 - y) / .3, 0, 1)
    heat = np.where(body > .55, np.clip(1.15 - (body - .55) / (1.7 * np.maximum(reach, 1e-3)), 0, 1) * (.72 + .7 * (lick - .5)), 0) * (reach > 0)
    return paint(heat, LIGHT, 7)


def grown(level):
    """Crystal that has grown on the blade: rows of thorns on both edges, larger with every level."""
    def drawing():
        def draw(d, at, unit):
            for k in range(5 + 2 * level):
                s = k / (4 + 2 * level)
                y, long = .62 - 1.28 * s, (.2 + .15 * level) * (1 - .35 * s)
                for side in (-1, 1):
                    shard(d, at, side * .1, y, side * (62 - 26 * s), long, .05 + .014 * level, 1.05)
            for side in (-1, 1):
                shard(d, at, side * .05, .5, side * 6, 1.36 + .06 * level, .06 + .012 * level, 1.0)
            shard(d, at, 0, .62, 0, 1.58, .075 + .02 * level, 1.12)
        line = pen(128, draw)
        glow = blur(line, 4) * .5
        return over(paint(line, RUBY, 9), paint(np.where(glow > .1, glow, 0), LIGHT, 5))
    return drawing


# ---------------------------------------------------------------- models

def looks():
    """The blade begins at (16, 14) of the sprite, which is (8, -2) of the model, and is 30 long."""
    light = [sheet_of("o", "z", -2, 18, -4, 32, at=8), sheet_of("o", "x", -2, 18, -4, 32, at=8)]
    made = {"reka_crimson_blask": ({"o": "rubin_blask"}, light)}
    for level, half, top in ((1, 15, 31), (2, 16, 32)):
        made[f"reka_crimson_{level}"] = ({"o": f"rubin_narost_{level}"}, [sheet_of("o", "z", 8 - half, 8 + half, -6, top, at=8), sheet_of("o", "x", 8 - half, 8 + half, -6, top, at=8)])
    return made


def models():
    made = {}
    for name in ("rubin_puls", "rubin_wir"):
        made[name] = ({"t": name}, flat("t"))
    made["rubin_smuga"] = ({"t": "rubin_smuga"}, swath("t"))
    for name in ("rubin_blysk", "rubin_szrama", "rubin_kropla", "rubin_okruch", "rubin_dech"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    # Three blocks wide and one high, their middle in the middle of the model.
    for name in ("rubin_linia", "rubin_rana"):
        made[name] = ({"t": name}, standing("t", -16, 32, 0, 16, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    for k in (1, 2, 3):
        made[f"rubin_druza_{k}"] = ({"t": f"rubin_druza_{k}"}, standing("t", 0, 16, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["rubin_szpon"] = ({"t": "rubin_szpon"}, standing("t", -8, 24, -8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)  # two by two blocks
    # Two blocks wide and one high, the foot in the middle of the model.
    for name in ("rubin_ciern", "rubin_fala"):
        made[name] = ({"t": name}, standing("t", -8, 24, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["rubin_ostrze"] = ({"t": "rubin_ostrze"}, crossed("t", .3))
    made["rubin_ostrze_k"] = ({"t": "rubin_ostrze"}, crossed("t", .3), {"fixed": {"rotation": [0, -90, 0]}})  # circles with its point first
    made["rubin_pchniecie"] = ({"t": "rubin_pchniecie"}, crossed("t", .4))
    made["rubin_nic"] = ({"t": "rubin_nic"}, crossed("t", .5))
    return made


PICTURES = {
    "rubin_smuga": (rubin_smuga, 1, 1), "rubin_szpon": (rubin_szpon, 1, 1), "rubin_linia": (rubin_linia, 1, 1), "rubin_rana": (rubin_rana, 1, 1),
    "rubin_druza_1": (druse(5, 7, 52, 1.8), 1, 1), "rubin_druza_2": (druse(11, 5, 40, 1.75), 1, 1), "rubin_druza_3": (druse(23, 3, 26, 1.9), 1, 1), "rubin_ciern": (rubin_ciern, 1, 1),
    "rubin_ostrze": (rubin_ostrze, 1, 1), "rubin_okruch": (rubin_okruch, 1, 1), "rubin_blysk": (rubin_blysk, 1, 1), "rubin_szrama": (rubin_szrama, 1, 1), "rubin_kropla": (rubin_kropla, 4, 2),
    "rubin_nic": (rubin_nic, 4, 1), "rubin_puls": (rubin_puls, 1, 1), "rubin_dech": (rubin_dech, 4, 2), "rubin_pchniecie": (rubin_pchniecie, 1, 1), "rubin_fala": (rubin_fala, 4, 1), "rubin_wir": (rubin_wir, 1, 1),
    "rubin_blask": (rubin_blask, 4, 1), "rubin_narost_1": (grown(1), 1, 1), "rubin_narost_2": (grown(2), 1, 1),
}
