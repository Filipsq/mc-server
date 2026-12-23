"""Shapes of the frozen katana (Hyora): cuts that freeze and hang in the air, frost ferns, spikes and a floor like a
mirror. See `legendy_attacks.py`.

Ice that stands on the ground (spikes, clusters, the block, the wave) is built of boxes and rises from the middle of the
model, so that `rise` and `scale` let it grow out of the floor.
"""

import math

import numpy as np

from legendy_attack_kit import (TURN, UPRIGHT, blur, box, cracks, facing, fbm, flat, glint, grid, noise, over, paint, pen, puff,
                                shining, soft, standing, star, strip, swatches, swath, swept, tone)

ICE = ((0, 26, 62, 150, 0), (.1, 40, 92, 186, .5), (.26, 70, 142, 224, .82), (.46, 122, 194, 248, .9), (.68, 184, 230, 255, .96),
       (.86, 230, 248, 255, 1), (1, 255, 255, 255, 1))
COLD = ((0, 60, 120, 200, 0), (.3, 120, 186, 240, .45), (.7, 206, 238, 255, .8), (1, 255, 255, 255, 1))
MIST = ((0, 120, 170, 220, 0), (.25, 146, 196, 236, .34), (.6, 196, 228, 250, .5), (1, 246, 252, 255, .66))


def facets(x, y, count, seed, area=(-1, 1, -1, 1)):
    """Flat faces of a crystal: the shade of the nearest of `count` points, and how far the edge between two faces is."""
    rng = np.random.default_rng(seed)
    px, py = rng.uniform(area[0], area[1], count), rng.uniform(area[2], area[3], count)
    far = np.stack([np.hypot(x - a, y - b) for a, b in zip(px, py)])
    near = far.argmin(axis=0)
    two = np.sort(far, axis=0)[:2]
    return rng.random(count)[near], two[1] - two[0], near


def frozen(broken):
    """The way of the blade, frozen: a band of facets with a bright edge, icicles pulled off it by the swing."""
    n = 192
    u, v, r, t = swept(n, 160)
    age = np.clip(1 - t, 0, 1)
    alive = (t >= 0) & (t < 1)
    rng = np.random.default_rng(8)
    band = .3 * age ** .55 + .02
    heat = np.zeros((n, n))
    shade, edge, cell = facets(t * 2.4, r * 1.5, 74, 21, (0, 2.4, .4, 1.5))
    inside = alive & (r < .88) & (r > .88 - band)
    body = .3 + .44 * shade + .2 * soft(.035 - edge, 0, .03)
    if broken:  # the faces come apart, and some are gone
        gone = np.random.default_rng(4).random(74) < .3
        inside &= (edge > .055) & ~gone[cell]
        body = body + .12
    heat = np.where(inside, body, 0)
    for k in range(17):  # icicles: outwards behind the edge, and long ones towards the player
        root, out = (k + rng.uniform(.1, .8)) / 17, k % 2 == 0
        if broken and k % 3 == 0:
            continue
        long, wide = (rng.uniform(.06, .12) if out else rng.uniform(.14, .3)) * (1 - .55 * root), rng.uniform(.018, .03)
        start = .87 if out else .88 - (.3 * (1 - root) ** .55 + .02)
        s = (r - start) / long if out else (start - r) / long
        off = np.abs(t - root - .05 * np.clip(s, 0, 1))
        hit = alive & (s > -.15) & (s < 1) & (off < wide * np.clip(1 - s, 0, 1))
        heat = np.maximum(heat, np.where(hit, .9 - .34 * np.clip(s, 0, 1), 0))
    if not broken:
        heat = np.maximum(heat, np.where(alive & (np.abs(r - .87) < .016 + .012 * age), .8 + .3 * age, 0))
    return paint(heat, ICE, 11)


def lod_smuga(phase=0.0):
    """The swing itself, before it freezes: thin cold streaks with snow in them."""
    n = 192
    u, v, r, t = swept(n, 170)
    alive = (t >= 0) & (t < 1)
    lanes = noise((n, n), (3, 3), 5) * .1 + np.sin(r * 96 + 5 * noise((n, n), (4, 4), 9)) * .5 + .5
    streak = np.where(alive & (r < .95) & (r > .5), np.clip(1 - t, 0, 1) ** 1.2 * soft(r, .5, .92) * (.3 + .6 * (lanes > .72)), 0)
    specks = (noise((n, n), (46, 46), 31, phase) > .87) & alive & (r < .94) & (r > .42)
    rim = np.where(alive, soft(.02 * (1 - t) + .004 - np.abs(r - .94), 0, .008), 0)
    return paint(np.maximum(np.maximum(streak, np.where(specks, .8 * (1 - .7 * t), 0)), rim), COLD, 9)


def fern(at, d, unit, x, y, angle, length, wide, depth):
    """A frond of frost: a stem with side branches that carry branches of their own."""
    steps = max(4, int(length * 26))
    px, py, a = x, y, angle
    for k in range(steps):
        s = k / steps
        nx, ny = px + math.cos(a) * length / steps, py + math.sin(a) * length / steps
        d.line([at(px, py), at(nx, ny)], fill=int(255 - 70 * s), width=max(2, int(wide * (1 - .75 * s) * unit)))
        if depth and k % 2 == 1 and s < .92:
            for side in (-1, 1):
                fern(at, d, unit, nx, ny, a + side * math.radians(58), length * .42 * (1 - s) ** .8 + .02, wide * .55, depth - 1)
        px, py = nx, ny
        a += .012


def frosted(line, thick=2.6, glow=.5):
    grain = fbm(line.shape, (20, 20), 6)
    return np.maximum(line, np.where(blur(line, thick) > .1, blur(line, thick) * glow * (.6 + .7 * grain), 0))


def lod_paproc():
    """Frost that runs along the floor: one long fern, its root at the bottom of the picture."""
    line = pen(128, lambda d, at, unit: fern(at, d, unit, 0, .98, math.radians(-91), 1.9, .06, 2))
    return paint(frosted(line), ICE, 9)


def lod_szron():
    """Hoarfrost around a blow: ferns that grow out of the middle."""
    def draw(d, at, unit):
        for k in range(8):
            a = k * math.tau / 8 + (.2, -.12, .05)[k % 3]
            fern(at, d, unit, .06 * math.cos(a), .06 * math.sin(a), a, (.9, .66)[k % 2], .05, 2)
    line = pen(160, draw)
    u, v = grid(160)
    heart = np.clip(1.1 - np.hypot(u, v) / .22, 0, 1)
    return paint(np.maximum(frosted(line, 3, .45), heart * .8), ICE, 9)


def lod_platek():
    """A snowflake."""
    def draw(d, at, unit):
        for k in range(6):
            a = k * math.tau / 6 + .1
            d.line([at(0, 0), at(.86 * math.cos(a), .86 * math.sin(a))], fill=255, width=int(.11 * unit))
            for s, size in ((.42, .3), (.66, .2)):
                x, y = s * math.cos(a), s * math.sin(a)
                for side in (-1, 1):
                    b = a + side * math.radians(55)
                    d.line([at(x, y), at(x + size * math.cos(b), y + size * math.sin(b))], fill=235, width=int(.09 * unit))
    return paint(pen(32, draw), COLD, 6)


def mirror(broken):
    """The floor turned to ice: a dark clear sheet with light lying across it, frost along its edge."""
    n = 256
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    rim = .9 + .05 * np.sin(a * 7 + 1) * np.sin(a * 3) + .035 * (noise((n, n), (12, 12), 3) - .5)
    shade, edge, cell = facets(u, v, 90, 17)
    inside = r < rim
    lay = np.clip(np.sin((u * .8 + v) * 5.4 + 1.2 * noise((n, n), (4, 4), 2)) * 1.6 - .72, 0, 1)  # light on the ice
    heat = .3 + .1 * shade + .34 * lay * (.6 + .4 * shade)
    alpha = np.full((n, n), .82)
    if broken:
        gap = .028
        heat = np.where(edge < gap, 0, heat + .22 * soft(gap + .02 - edge, 0, .02) + .1)
        gone = np.random.default_rng(9).random(90)[cell] < .16 + .3 * (r > .7)
        alpha = np.where((edge < gap) | gone, 0, .9)
    line = cracks(n, 5, .55, .95) * .5
    out = paint(np.where(inside, np.maximum(heat, 0 if broken else line + heat * (line > 0)), 0), ICE, 12)
    out[..., 3] = np.where(inside, np.minimum(out[..., 3], alpha), 0)
    frost = soft(r, rim - .2, rim - .02) * inside * (.4 + .6 * fbm((n, n), (26, 26), 12))
    white = paint(np.where(frost > .4, .5 + .5 * frost, 0), ICE, 6)
    return out if broken else over(white, out)


def lod_ostrze():
    """A blade of ice thrown by a cut: long, pointed at both ends, one white edge and icicles that hang from the other."""
    n = 192
    u, v = grid(n)
    line = .16 * u ** 2 - .1  # a little curved
    half = .2 * np.clip(1 - (np.abs(u) / .97) ** 2.2, 0, 1) ** .8
    side = (v - line) / np.maximum(half, 1e-3)  # -1 at the edge, 1 at the back
    inside = (np.abs(side) < 1) & (np.abs(u) < .97)
    shade, edge, _ = facets(u * 1.4, v * 2, 60, 30, (-1.4, 1.4, -.9, .9))
    heat = np.where(inside, .3 + .44 * shade + .24 * soft(.05 - edge, 0, .04), 0)
    heat = np.maximum(heat, np.where(inside & (side < -.62), 1, 0))
    rng = np.random.default_rng(3)
    for k in range(11):
        x, tall, wide = -.78 + k * .156 + rng.uniform(-.03, .03), rng.uniform(.1, .26) * (1 - abs(k - 5) * .11), rng.uniform(.028, .045)
        s = (v - (.16 * x * x - .1 + .17 * (1 - abs(x)) ** .6)) / tall
        heat = np.maximum(heat, np.where((s > -.2) & (s < 1) & (np.abs(u - x) < wide * (1 - np.clip(s, 0, 1))), .92 - .4 * np.clip(s, 0, 1), 0))
    return paint(heat, ICE, 11)


def lod_szklo():
    """Everything breaks at once: splinters thrown out of a white heart."""
    n = 176
    u, v = grid(n)
    r = np.hypot(u, v)
    rng = np.random.default_rng(14)
    heat = np.clip(1.15 - r / (.34 + .1 * noise((n, n), (9, 9), 2)), 0, 1)
    for k in range(64):
        a, away, long, wide = rng.random() * math.tau, rng.uniform(.22, .8) ** .8, rng.uniform(.08, .26), rng.uniform(.018, .05)
        x, y = u * math.cos(a) + v * math.sin(a) - away, -u * math.sin(a) + v * math.cos(a)
        lean = rng.uniform(-.4, .4)
        x, y = x * math.cos(lean) + y * math.sin(lean), -x * math.sin(lean) + y * math.cos(lean)
        s = np.abs(x) / long + np.abs(y) / wide
        heat = np.maximum(heat, np.where(s < 1, np.where(y > 0, .95, .55) * (1 - .3 * away), 0))
    return paint(heat, ICE, 9)


def lod_mgla():
    return puff(64, 21, MIST, 12)


# 0 white, 1..5 from the tip of a crystal down to its dark root, 6 light inside, 7 snow
ICY = ((250, 254, 255), (222, 244, 255), (180, 224, 253), (134, 196, 247), (94, 158, 233), (64, 116, 204), (190, 246, 255), (234, 244, 252))


def spike(x, z, wide, tall, lean=None, foot=8.0, shades=(4, 3, 2, 0)):
    """A crystal of four boxes, each thinner and lighter than the one below; `lean` is (axis, angle)."""
    made = []
    for (low, high, k), patch in zip(((-.06, .42, 1), (.36, .7, .76), (.64, .9, .5), (.84, 1, .26)), shades):
        half = wide * k / 2
        made.append(box((x - half, foot + low * tall, z - half), (x + half, foot + high * tall, z + half), patch, lean, origin=(x, foot, z)))
    made.append(box((x - wide * .52, foot + tall * .06, z - wide * .2), (x - wide * .3, foot + tall * .5, z + wide * .2), 1, lean, origin=(x, foot, z)))  # light on its side
    return made


def lod_kolec():
    """One big spike with two small ones at its foot."""
    return spike(8, 8, 6.4, 24, ("y", 45)) + spike(4.4, 9.4, 3.6, 12.5, ("z", 21), shades=(5, 4, 3, 1)) + spike(11.8, 6.8, 3.2, 10, ("z", -25), shades=(5, 4, 2, 1))


def lod_krzak():
    """A cluster of crystals that leans to all sides."""
    return (spike(8, 8, 5.2, 20, ("y", 45)) + spike(4.8, 7, 4, 15.5, ("z", 27), shades=(5, 4, 2, 0)) + spike(11.4, 8.6, 4, 14, ("z", -31), shades=(5, 3, 2, 1))
            + spike(8.4, 4.4, 3.6, 12, ("x", -30), shades=(5, 4, 3, 1)) + spike(7.4, 11.6, 3.6, 11, ("x", 32), shades=(5, 4, 3, 1)))


def lod_odlamek():
    """A splinter, thin at both ends."""
    return [box((6.6, 5, 6.8), (9.4, 11, 9.2), 2, ("z", 15)), box((7.1, 10.4, 7.2), (8.9, 14, 8.8), 0, ("z", 15)), box((7.1, 2, 7.2), (8.9, 5.4, 8.8), 4, ("z", 15)),
            box((6.2, 6, 7.4), (7, 10, 8.6), 1, ("z", 15))]


def lod_tafla():
    """A flat piece of broken ice."""
    return [box((3, 7.2, 4), (12, 8.8, 11), 2, ("y", 20)), box((5, 7.1, 10), (13, 8.7, 13.4), 3, ("y", 20)), box((4, 8.8, 5), (9, 9.1, 8), 0, ("y", 20))]


def block(part):
    """The block of ice in front of the player, cut in two along a slope that falls to the left."""
    rng = np.random.default_rng(6)
    cut, top = (14.5, 17.5, 20.5, 23.5), (26, 31, 32, 27.5)
    made = []
    for k in range(4):
        x0, x1 = 1 + 3.5 * k, 4.5 + 3.5 * k
        for row, (z0, z1) in enumerate(((3.4, 8), (8, 12.6))):
            tall = top[k] - rng.uniform(0, 3) * row
            if part == "dol":
                made.append(box((x0, 7.5, z0), (x1, cut[k] - 1, z1), (3, 4, 3, 4)[(k + row) % 4]))
                made.append(box((x0, cut[k] - 1, z0), (x1, cut[k], z1), 0))
            else:
                made.append(box((x0, cut[k], z0), (x1, cut[k] + .8, z1), 0))
                made.append(box((x0, cut[k] + .8, z0), (x1, tall, z1), (2, 3, 2, 1)[(k + row) % 4]))
    if part == "dol":
        made += (spike(1.4, 8, 4, 11, ("z", 24), 8, (5, 4, 3, 1)) + spike(14.4, 6, 4.4, 13, ("z", -20), 8, (5, 4, 3, 1)) + spike(2.4, 13, 3, 7, ("z", 14), 8, (4, 3, 2, 1))
                 + spike(13.2, 12.6, 3.4, 9, ("z", -12), 8, (4, 3, 2, 1)))
    else:
        made += [box((4, 24, 3), (6, 32, 5), 0, ("z", 12)), box((10, 26, 11), (12.4, 32, 13), 0, ("z", -10))]
    return made


def lod_czolo():
    """The front of the freezing wave: a row of spikes bent forward, the tallest in the middle."""
    made = []
    for x, wide, tall, lean in ((-3, 3.8, 9, -26), (1.4, 4.4, 14, -31), (5.6, 4.8, 19, -34), (10.4, 5, 20, -33), (14.8, 4.4, 15, -30), (19, 3.8, 10, -27)):
        made += spike(x, 9, wide, tall, ("x", lean), 8)
    return made


def lod_grzbiet():
    """What the wave leaves: one ridge of a frozen sea, its crest hanging forward."""
    made = []
    for k, (x, tall) in enumerate(((-4, 3.4), (0, 5.6), (4, 7.6), (8, 6.4), (12, 8.2), (16, 5), (19.6, 3))):
        made += [box((x, 7.6, 5), (x + 4.2, 8 + tall * .55, 12), 4 if k % 2 else 5), box((x, 8 + tall * .5, 4), (x + 4.2, 8 + tall * .85, 9), 3 if k % 2 else 2),
                 box((x + .2, 8 + tall * .8, 2.4), (x + 4, 8 + tall, 6), 0 if k % 2 else 1)]
    return made


PICTURES = {
    "lod_luk": (lambda: frozen(False), 1, 0),
    "lod_luk_pek": (lambda: frozen(True), 1, 0),
    "lod_smuga": (lod_smuga, 1, 0),
    "lod_paproc": (lod_paproc, 1, 0),
    "lod_szron": (lod_szron, 1, 0),
    "lod_platek": (lod_platek, 1, 0),
    "lod_lustro": (lambda: mirror(False), 1, 0),
    "lod_lustro_pek": (lambda: mirror(True), 1, 0),
    "lod_ostrze": (lod_ostrze, 1, 0),
    "lod_szklo": (lod_szklo, 1, 0),
    "lod_mgla": (lod_mgla, 1, 0),
    "lod_blysk": (lambda: star(COLD, 12, 6), 1, 0),
    "lod_rysa": (lambda: glint(64, COLD, .1, .2), 1, 0),
    "lod_bryly": (lambda: swatches(ICY, .05, 4, glow=(6,)), 1, 0),
}


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("lod_paproc", "lod_szron", "lod_lustro", "lod_lustro_pek")}
    made["lod_smuga"] = ({"t": "lod_smuga"}, swath("t"))
    for name in ("lod_luk", "lod_luk_pek"):
        made[name] = ({"t": name}, swath("t"))
    for name in ("lod_platek", "lod_ostrze", "lod_szklo", "lod_blysk"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["lod_mgla"] = ({"t": "lod_mgla"}, facing("t"))
    made["lod_rysa"] = ({"t": "lod_rysa"}, strip("t", 2, .5), UPRIGHT)
    for name, parts in (("lod_kolec", lod_kolec()), ("lod_krzak", lod_krzak()), ("lod_odlamek", lod_odlamek()), ("lod_tafla", lod_tafla()), ("lod_bryla_dol", block("dol")),
                        ("lod_bryla_gora", block("gora")), ("lod_czolo", lod_czolo()), ("lod_grzbiet", lod_grzbiet())):
        made[name] = ({"s": "lod_bryly"}, parts)
    return made


def looks():
    """The blade grown over with ice: crystals along its back, a white edge."""
    ice = []
    for y, long, lean in ((12, 6.5, 32), (16, 8, 27), (20.5, 7, 30), (24.5, 5.4, 26)):
        ice += [box((2.6 - .3 * long, y, 6.6), (6.4, y + 3.2, 9.4), 3, ("z", lean), origin=(6, y, 8)), box((1.6 - .5 * long, y + .5, 7.1), (3.4, y + 2.4, 8.9), 1, ("z", lean), origin=(6, y, 8))]
    ice += [box((10.6, 11 + 5 * k, 7), (12 + .5 * (k % 2), 15 + 5 * k, 9), (0, 1)[k % 2]) for k in range(4)]
    return {"reka_hyora_lod": ({"s": "lod_bryly"}, ice)}
