"""Shapes of the phoenix blade (Ignar): feathers, flames, wings and a whole phoenix. See `legendy_attacks.py`.

Shapes that stand on the ground (flames, pillars) rise from the origin and turn to the viewer (`face: upright`). Wings
are hinged at the origin and reach out to the side.
"""

import math

import numpy as np

from legendy_attack_kit import (GLIDING, TURN, UPRIGHT, blur, cracks, face, facing, fbm, flat, gliding, grid, noise, over,
                                paint, pen, plane, puff, sheet_of, shining, soft, standing, star, swath, swept, tilted)

# Colour ramps: (heat, red, green, blue, alpha), from the faint outer edge to the hot core.
FIRE = ((0, 120, 14, 8, 0), (.12, 150, 22, 10, .55), (.3, 214, 52, 14, .9), (.5, 255, 112, 22, 1),
        (.7, 255, 176, 44, 1), (.86, 255, 226, 110, 1), (1, 255, 252, 224, 1))
SMOKE = ((0, 30, 18, 18, 0), (.25, 44, 26, 24, .4), (.6, 78, 44, 36, .62), (.85, 150, 66, 36, .7), (1, 232, 120, 48, .8))


def feather_fan(n, reach, centre, feathers, longest, sweep, seed, phase=0.0):
    """Heat of a fan of burning feathers whose roots sit on an arc and whose tips trail inwards."""
    u, v = grid(n)
    d, phi = np.hypot(u, v - centre), np.arctan2(u, centre - v)
    half = math.asin(min(1, .98 / reach))
    depth = reach - d
    lean = phi + sweep * np.maximum(depth, 0) ** 1.3  # tips lag behind the cut
    rng = np.random.default_rng(seed)
    heat = np.zeros((n, n))
    for k in range(feathers):
        middle = (k + .5) / feathers * 2 - 1
        length = longest * (.45 + .55 * math.cos(middle * 1.35)) * rng.uniform(.82, 1.12)
        s = np.clip(depth / length, 0, 1)
        width = half / feathers * 1.25 * np.clip(1 - s, 0, 1) ** .55
        across = np.abs(lean - middle * half * .94)
        inside = (depth > 0) & (depth < length) & (across < width)
        rib = soft(width * .3 - across, 0, width * .3 + 1e-6)
        own = np.where(inside, (1 - s) ** .8 * .72 + .2 * rib * (1 - s), 0)
        heat = np.maximum(heat, own)
    flicker = noise((n, n), (8, 8), seed + 5, phase)
    heat = np.where(heat > 0, np.clip(heat + .22 * (flicker - .5), .06, 1), 0)
    rim = (depth >= 0) & (depth < .05) & (np.abs(phi) < half)
    return np.where(rim, 1, heat), depth, phi, half


def feniks_ciecie(phase=0.0):
    """The cut of the phoenix blade: a white-hot edge that trails a wing of burning feathers."""
    heat, depth, phi, half = feather_fan(128, 1.25, .35, 13, 1.02, .34, 9, phase)
    fade = soft(half - np.abs(phi), 0, .16)
    return paint(heat * fade, FIRE)


def feniks_smuga(phase=0.0):
    """The way the phoenix blade went: a white-hot edge that sheds burning feathers and thins out behind."""
    n = 192
    u, v, r, t = swept(n, 160)
    alive = (t >= 0) & (t < 1)
    age = np.clip(1 - t, 0, 1)
    rng = np.random.default_rng(15)
    heat = np.zeros((n, n))
    count = 15
    for k in range(count):  # feathers rooted on the edge, their tips lag behind and point inwards
        root = (k + .1) / count
        length = (.24 + .4 * (1 - root) ** .6) * rng.uniform(.85, 1.15)
        s = np.clip((.95 - r) / length, 0, 1)
        lag = root + .2 * s ** 1.25
        wide = .05 * (1 - s) ** .5
        off = np.abs(t - lag)
        inside = alive & (r < .95) & (r > .95 - length) & (off < wide)
        rib = soft(wide * .3 - off, 0, wide * .25 + 1e-6)
        own = np.where(inside, (.84 - .5 * s + .16 * rib) * (1 - .5 * root), 0)
        heat = np.maximum(heat, own)
    flicker = fbm((n, n), (11, 11), 7, phase)
    heat = np.where(heat > 0, np.clip(heat + .26 * (flicker - .5), .08, 1), 0)
    thick = .075 * age ** .7 + .008
    edge = np.where(alive, soft(thick - np.abs(r - (.95 - thick * .4)), 0, .03) * (.5 + .5 * age), 0)
    return paint(np.maximum(heat, edge), FIRE, 10)


def feniks_krag(phase=0.0):
    """A ring of flames licking outwards along the ground, no two tongues alike."""
    n = 160
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / (2 * math.pi)) % 1
    rng = np.random.default_rng(6)
    heat = np.zeros((n, n))
    root = .6 + .03 * (noise((n, n), (7, 7), 2) * 2 - 1)
    for k in range(34):
        middle, tall = (k + rng.uniform(-.3, .3)) / 34, rng.uniform(.12, .36)
        tall *= 1 + .16 * math.sin(phase + rng.random() * 6.3)
        lean, wide = rng.uniform(.012, .05), rng.uniform(.016, .03)
        s = np.clip((r - root + .04) / tall, 0, 1)
        off = np.abs((a - middle - lean * s ** 1.4 + .5) % 1 - .5)
        inside = (r > root - .04) & (r < root - .04 + tall) & (off < wide * (1 - s) ** .7)
        heat = np.maximum(heat, np.where(inside, .98 - .68 * s, 0))
    band = soft(.045 - np.abs(r - root), 0, .035)
    inner = soft(r, .34, .6) * (r < root) * .42 * (.25 + .75 * fbm((n, n), (12, 12), 3))
    return paint(np.maximum(np.maximum(heat, band), np.where(inner > .14, inner, 0)), FIRE)


def tongue(n, seed, phase, width=.62, lean=.0):
    """One standing flame, root at the bottom of the picture; `phase` 0..1 loops."""
    u, v = grid(n)
    up = (1 - v) / 2  # 0 at the root, 1 at the tip
    sway = .16 * up * np.sin(2 * math.pi * (up * 1.1 - phase) + seed) + lean * up
    wide = width * (np.clip(up * 6, 0, 1) ** .5) * np.clip(1 - up, 0, 1) ** .72
    torn = fbm((n, n), (5, 4), seed, phase)
    d = np.abs(u - sway) / np.maximum(wide * (.72 + .55 * torn), 1e-3)
    heat = np.where(d < 1, np.clip(1 - d, 0, 1) ** .6 * (1.12 - .72 * up), 0)
    lick = (torn > .62) & (up > .42) & (d < 1.45) & (up < .92)
    heat = np.maximum(heat, np.where(lick, .3, 0))
    return heat


def feniks_plomien(phase=0.0):
    heat = np.maximum(tongue(48, 3, phase), .82 * np.roll(tongue(48, 8, (phase + .4) % 1, .34, .1), 9, axis=1))
    heat = np.maximum(heat, .8 * np.roll(tongue(48, 13, (phase + .7) % 1, .3, -.1), -10, axis=1))
    return paint(heat, FIRE, 7)


def feniks_zar(phase=0.0):
    """Fire that runs along a blade from the guard (bottom) to the tip and is blown off its edges."""
    w, h = 48, 64
    u, v = plane(w, h)
    up = (1 - v) / 2
    edge = .2 + .05 * np.sin(up * 9)  # half as wide as the blade: the flames stand on its edges
    heat = np.zeros((h, w))
    rng = np.random.default_rng(12)
    for side in (-1, 1):
        for k in range(9):
            root = (k + rng.uniform(-.2, .2)) / 9 * .9
            tall, wide = rng.uniform(.2, .34), rng.uniform(.13, .2)
            beat = (phase + rng.random()) % 1
            s = (up - root) / (tall * (.75 + .5 * abs(2 * beat - 1)))  # along the tongue
            lean = edge + (.5 + .3 * rng.random()) * np.clip(s, 0, 1) ** 1.6 * (.7 + .5 * beat)
            off = np.abs(side * u - lean) / np.maximum(wide * (1 - np.clip(s, 0, 1)) ** .7, 1e-3)
            heat = np.maximum(heat, np.where((s > 0) & (s < 1) & (off < 1), (1 - .62 * s) * (1 - .45 * off), 0))
    veil = soft(edge + .1 - np.abs(u), 0, .1) * (.3 + .4 * noise((h, w), (9, 3), 4, phase)) * soft(up, 0, .12)
    return paint(np.maximum(heat, veil * .5) * soft(up, 0, .06), FIRE, 8)


def feniks_slup(phase=0.0):
    """A pillar of fire: twisted streams rushing up, torn off at the edges and at the top."""
    n = 96
    u, v = grid(n)
    up = (1 - v) / 2
    streams = noise((n, n), (3, 11), 4, phase) * .55 + noise((n, n), (5, 17), 7, phase) * .45
    edge = noise((n, n), (7, 5), 12, phase)
    sway = .07 * np.sin(2 * math.pi * (up * 1.3 - phase))
    wide = .3 + .34 * edge + .16 * (1 - up) ** 3
    d = np.abs(u - sway) / wide
    heat = np.where(d < 1, (1 - d ** 1.7) * (.36 + .95 * streams), 0)
    torn = noise((n, n), (6, 9), 20, phase)
    heat = heat * (torn > soft(up, .55, 1) * .92)
    bits = (fbm((n, n), (9, 12), 33, phase) > .7) & (np.abs(u) < .86) & (up > .2)
    return paint(np.maximum(heat, np.where(bits, .34, 0)), FIRE, 8)


def feniks_pioro():
    """A single burning feather, tip up."""
    n = 32
    u, v = grid(n)
    up = (1 - v) / 2
    x = u - .2 * (v * v - .3)
    wide = .56 * np.clip(np.sin(np.clip(up * 1.02 + .02, 0, 1) * math.pi), 0, 1) ** .55 * (1 - .3 * up)
    notch = (np.abs(v - .12 - np.abs(x) * .8) < .07) & (x > .1) | (np.abs(v + .36 - np.abs(x) * .8) < .06) & (x < -.12)
    inside = (np.abs(x) < wide) & (up > .1) & ~notch
    veins = .1 * np.sin((v + np.abs(x) * .9) * 26)
    heat = np.where(inside, .36 + .42 * (1 - up) + veins + .3 * soft(.2 - np.abs(x), 0, .18), 0)
    quill = (np.abs(x) < .065) & (up < .82)
    return paint(np.where(quill, np.where(up < .5, 1, .9), heat), FIRE, 8)


def wing_picture(n=96, phase=0.0):
    """A wing seen from above, hinge at the left edge, leading edge at the top: coverts, then long primaries."""
    u, v = grid(n)
    x, y = (u + 1) / 2, (v + 1) / 2
    heat = np.zeros((n, n))

    def feather(x0, y0, angle, length, width, base):
        nonlocal heat
        c, s = math.cos(angle), math.sin(angle)
        along, across = (x - x0) * c + (y - y0) * s, -(x - x0) * s + (y - y0) * c
        t = along / length
        half = width * np.where(t < .7, 1, np.clip((1 - t) / .3, 0, 1) ** .6)
        inside = (t > 0) & (t < 1) & (np.abs(across) < half)
        rib = soft(.22 * width - np.abs(across), 0, .2 * width)
        dark = soft(np.abs(across), .6 * width, width) * .16
        own = base - .5 * np.clip(t, 0, 1) ** 1.4 + .16 * rib - dark
        heat = np.where(inside, np.clip(own, .12, 1), heat)

    for k in range(9):  # primaries, longest at the tip of the wing
        s = k / 8
        feather(.1 + .62 * s, .24 - .06 * math.sin(s * math.pi), math.radians(82 - 74 * s ** 1.2), .52 + .22 * s ** .7 - .2 * (s > .95), .062, .74)
    for k in range(8):  # secondaries over them
        s = k / 7
        feather(.06 + .6 * s, .19 - .05 * math.sin(s * math.pi), math.radians(80 - 66 * s), .34 + .06 * s, .056, .88)
    for k in range(7):  # the short coverts by the bone
        s = k / 6
        feather(.03 + .58 * s, .15 - .04 * math.sin(s * math.pi), math.radians(76 - 58 * s), .19, .052, 1.0)
    bone = soft(.05 - np.abs(y - (.15 - .05 * np.sin(np.clip(x / .74, 0, 1) * math.pi) + .02 * x)), 0, .025) * (x < .74)
    heat = np.maximum(heat, bone)
    flicker = noise((n, n), (7, 7), 17, phase)
    edge = soft(np.hypot(x, y), .25, 1)
    return paint(np.where(heat > 0, np.clip(heat + .3 * (flicker - .5) * edge, .1, 1), 0), FIRE, 9)


def tail_picture(phase=0.0):
    """Three long tail feathers streaming down the picture, each ending in an eye of light."""
    n = 96
    u, v = grid(n)
    along = (v + 1) / 2
    heat = np.zeros((n, n))
    for side, length in ((-.42, .84), (.42, .84), (0, 1.0)):
        t = along / length
        middle = side * along ** .8 * 1.3 + .05 * np.sin(2 * math.pi * (along * 1.2 - phase) + side * 5)
        width = np.where(t < .74, .07 + .05 * t, .02 + .17 * np.sin(np.clip((t - .72) / .28, 0, 1) * math.pi) ** .7)
        inside = (t < 1) & (np.abs(u - middle) < width)
        own = .86 - .42 * t + .3 * soft(.03 - np.abs(u - middle), 0, .025)
        eye = np.hypot((u - middle) * 1.1, (t - .88) * 2.0) < .1
        heat = np.where(inside, np.where(eye, 1, own), heat)
    return paint(heat, FIRE, 8)


def feniks_znak():
    """The phoenix as a sign: wings raised, head turned, tail below. Flashes when it bursts, glows on the ground."""
    n = 160

    def draw(d, at, unit):
        def feather(x0, y0, x1, y1, wide, fill):
            dx, dy = x1 - x0, y1 - y0
            size = math.hypot(dx, dy)
            nx, ny = -dy / size * wide, dx / size * wide
            mx, my = x0 + dx * .62, y0 + dy * .62
            d.polygon([at(x0 + nx * .4, y0 + ny * .4), at(mx + nx, my + ny), at(x1, y1), at(mx - nx, my - ny), at(x0 - nx * .4, y0 - ny * .4)], fill=fill)

        for side in (-1, 1):
            for k in range(9):  # long feathers of a raised wing, from the tip down to the body
                s = k / 8
                x0, y0 = side * (.5 - .4 * s), -.3 + .24 * s
                angle = math.radians(-78 + 118 * s)
                length = .62 - .16 * s
                feather(x0, y0, x0 + side * math.cos(angle) * length, y0 + math.sin(angle) * length, .058, int(225 - 95 * s))
            for k in range(6):  # short feathers over their roots
                s = k / 5
                x0, y0 = side * (.46 - .36 * s), -.26 + .2 * s
                angle = math.radians(-70 + 100 * s)
                feather(x0, y0, x0 + side * math.cos(angle) * .3, y0 + math.sin(angle) * .3, .05, 255)
            d.line([at(side * .08, -.05), at(side * .3, -.2), at(side * .52, -.34)], fill=255, width=int(.07 * unit))  # bone
        for lean, length in ((-.44, .82), (.44, .82), (-.2, .95), (.2, .95), (0, 1.0)):  # tail with eyes of light
            feather(lean * .16, .26, lean, length * .92, .05, 215)
            x, y = at(lean * .93, length * .82)
            q = .05 * unit
            d.ellipse([x - q, y - q, x + q, y + q], fill=255)
        d.polygon([at(-.12, -.1), at(-.05, -.3), at(.07, -.32), at(.13, -.1), at(.1, .2), at(0, .38), at(-.1, .2)], fill=255)  # body
        d.polygon([at(-.05, -.28), at(-.07, -.44), at(.01, -.56), at(.1, -.55), at(.14, -.47), at(.3, -.42), at(.14, -.38), at(.07, -.28)], fill=255)  # head, beak to the right
        for tip, high in ((-.24, -.72), (-.12, -.82), (.02, -.84)):  # crest
            d.line([at(.02, -.54), at((.02 + tip) / 2 - .02, (high - .54) / 2 - .02), at(tip, high)], fill=235, width=int(.032 * unit))
            x, y = at(tip, high)
            q = .03 * unit
            d.ellipse([x - q, y - q, x + q, y + q], fill=255)
    line = pen(n, draw)
    up = (1 - grid(n)[1]) / 2
    return paint(np.maximum(line * (.62 + .38 * up), blur(line, 3.4) * .46), FIRE, 10)


def feniks_kwiat():
    """The bloom of a planted blade: petals of fire around a white heart, each with its own vein of light."""
    n = 160
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    out = np.zeros((n, n))
    ragged = noise((n, n), (13, 13), 41) - .5
    for petals, size, turn, power in ((8, .98, 0, .6), (8, .78, math.pi / 8, .74), (6, .56, .2, .9), (5, .34, 0, 1.05)):
        off = ((a + turn) * petals / (2 * math.pi) + .5) % 1 - .5
        shape = size * np.clip(np.cos(off * math.pi), 0, 1) ** .42 * (1 + .16 * ragged)
        s = r / np.maximum(shape, 1e-3)
        vein = soft(.07 - np.abs(off) * r / size * 1.6, 0, .05) * .2
        rim = soft(s, .8, 1) * .24
        out = np.where((s < 1) & (power - .3 * s > 0), np.clip(power - .34 * s + vein - rim, .12, 1), out)
    return paint(out, FIRE, 11)


def feniks_wybuch():
    """A burst of fire, torn and uneven: smoke at the rim, tongues thrown outwards, a white heart."""
    n = 160
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / (2 * math.pi)) % 1
    rng = np.random.default_rng(21)
    lumps = np.zeros((n, n))
    for k in range(26):
        angle, away, size = rng.random() * 6.3, rng.uniform(.34, .7), rng.uniform(.14, .27)
        d = np.hypot(u - math.cos(angle) * away, v - math.sin(angle) * away) / size
        lumps = np.maximum(lumps, np.where(d < 1, .3 + .28 * (1 - d) + .2 * (1 - away), 0))
    tongues = np.zeros((n, n))
    for k in range(21):
        middle, tall, wide = (k + rng.uniform(-.35, .35)) / 21, rng.uniform(.62, .99), rng.uniform(.016, .034)
        off = np.abs((a - middle + .5) % 1 - .5)
        s = r / tall
        tongues = np.maximum(tongues, np.where((s < 1) & (off < wide * np.clip(1 - s, 0, 1) ** .6 / np.maximum(r, .3) * .6), .96 - .62 * s, 0))
    core = np.clip(1.12 - r / (.5 + .16 * noise((n, n), (9, 9), 8)), 0, 1) ** .7
    grain = fbm((n, n), (12, 12), 50)
    heat = np.maximum(np.maximum(lumps - .16 * grain, tongues), core)
    smoke = puff(n, 77, SMOKE, 16)
    smoke[..., 3] *= (r < .9) * .8
    return over(paint(np.where(heat > .1, heat, 0), FIRE, 10), smoke)


def feniks_slad(phase=0.0):
    """Burnt ground: soot with embers still glowing in its cracks."""
    n = 128
    u, v = grid(n)
    r = np.hypot(u, v)
    rough = fbm((n, n), (9, 9), 14)
    soot = soft(1.02 - r - .45 * rough, 0, .35)
    out = np.zeros((n, n, 4))
    out[..., :3] = np.array([24, 14, 12]) / 255
    out[..., 3] = np.round(soot * 4) / 4 * .78
    embers = cracks(n, 23, .8, .9) * soft(.95 - r, 0, .4) * (.7 + .3 * np.sin(phase - 5 * r))
    return over(paint(embers, FIRE), out)


PLUME = 32


def plume_picture():
    """Patches of the phoenix's body, from red down to white heat, with feather-like steps inside each."""
    out = np.zeros((PLUME, PLUME, 4))
    patches = ((176, 30, 12), (222, 66, 16), (255, 118, 24), (255, 160, 36), (255, 200, 70), (255, 228, 128), (255, 250, 220), (74, 14, 10))
    for k, color in enumerate(patches):
        px, py = k % 4 * 8, k // 4 * 8
        for y in range(8):
            for x in range(8):
                scale = 1.08 if (x + (y // 2) * 2) % 4 < 2 else .92
                out[py + y, px + x] = (*[min(1, c / 255 * scale) for c in color], 1)
    out[16:, :, 3] = 0
    return out


def plume(frm, to, heat, turn=None, origin=(8, 8, 8)):
    px, py = heat % 4 * 4, heat // 4 * 4
    faces = {side: face("p", (px + .2, py + .2, px + 3.8, py + 3.8)) for side in ("north", "south", "east", "west", "up", "down")}
    element = {"from": list(frm), "to": list(to), "faces": faces, "shade": False, "light_emission": 15}
    if turn:
        element["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(origin)}
    return element


def phoenix_body():
    """The bird without its wings, flying forward (towards -z): beak, crest, neck, breast and a streaming tail."""
    return [
        plume((5.6, 5.2, 4), (10.4, 9.8, 10), 2), plume((6.1, 4.6, 3), (9.9, 8.6, 6.5), 4),  # back and breast
        plume((6.3, 6, 10), (9.7, 9.2, 14), 1), plume((6.9, 6.8, 14), (9.1, 8.8, 17), 0),  # rump
        plume((6.6, 6.6, -.5), (9.4, 10, 4.5), 3, ("x", 22.5), (8, 8, 4)),  # neck
        plume((6.2, 9.2, -4.6), (9.8, 12.6, -.6), 4), plume((6.6, 12.6, -4), (9.4, 13.3, -1), 5),  # head
        plume((7.2, 9.7, -7.2), (8.8, 11, -4.6), 6), plume((7.5, 9.1, -8), (8.5, 10, -6.2), 6),  # beak
        plume((5.9, 10.8, -3.8), (6.3, 11.8, -2.8), 6), plume((9.7, 10.8, -3.8), (10.1, 11.8, -2.8), 6),  # eyes
        plume((7.6, 12.4, -2.5), (8.4, 17.6, -1), 5, ("x", 45), (8, 12.6, -2)), plume((6.5, 12.2, -2), (7.1, 16.2, -.8), 3, ("x", 45), (8, 12.6, -2)),  # crest
        plume((8.9, 12.2, -2), (9.5, 16.2, -.8), 3, ("x", 45), (8, 12.6, -2)),
        plume((4.6, 7.4, 4.6), (5.6, 9.6, 8.4), 4), plume((10.4, 7.4, 4.6), (11.4, 9.6, 8.4), 4),  # shoulders
        plume((6.8, 3.4, 8.6), (7.5, 4.8, 12), 5), plume((8.5, 3.4, 8.6), (9.2, 4.8, 12), 5),  # legs drawn back
        sheet_of("o", "y", 0, 16, 14, 32, at=8.2), sheet_of("o", "x", 14, 32, 3, 13, at=8.0),
    ]


def tail_uv(element):
    """The tail picture runs from the body backwards: its top edge is the root on both sheets."""
    for side, data in element["faces"].items():
        if side in ("east", "west"):
            data["uv"] = [0, 0, 16, 16]
            data["rotation"] = 270 if side == "east" else 90
    return element


PICTURES = {
    "feniks_blysk": (lambda: star(FIRE, 9), 1, 0),
    "feniks_ciecie": (feniks_ciecie, 4, 2),
    "feniks_smuga": (feniks_smuga, 4, 2),
    "feniks_krag": (lambda p: feniks_krag(p * TURN), 4, 2),
    "feniks_plomien": (feniks_plomien, 6, 2),
    "feniks_slup": (feniks_slup, 6, 1),
    "feniks_zar": (feniks_zar, 6, 1),
    "feniks_pioro": (feniks_pioro, 1, 0),
    "feniks_skrzydlo": (lambda p: wing_picture(96, p), 4, 2),
    "feniks_ogon": (tail_picture, 6, 2),
    "feniks_znak": (feniks_znak, 1, 0),
    "feniks_kwiat": (feniks_kwiat, 1, 0),
    "feniks_wybuch": (feniks_wybuch, 1, 0),
    "feniks_dym": (lambda: puff(48, 9, SMOKE), 1, 0),
    "feniks_slad": (lambda p: feniks_slad(p * TURN), 4, 4),
    "feniks_piora": (plume_picture, 1, 0),
}


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("feniks_krag", "feniks_slad", "feniks_kwiat")}
    made["feniks_godlo"] = ({"t": "feniks_znak"}, flat("t"))
    made["feniks_smuga"] = ({"t": "feniks_smuga"}, swath("t"))
    made["feniks_ciecie"] = ({"t": "feniks_ciecie"}, tilted("t"))
    made["feniks_dym"] = ({"t": "feniks_dym"}, facing("t"))
    for name in ("feniks_blysk", "feniks_pioro", "feniks_wybuch", "feniks_znak"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    for name in ("feniks_plomien", "feniks_slup"):  # these stand on the ground
        made[name] = ({"t": name}, shining("t", 8), UPRIGHT)
    body = phoenix_body()
    made["feniks_cialo"] = ({"p": "feniks_piora", "o": "feniks_ogon"}, [tail_uv(e) if "west" in e["faces"] and len(e["faces"]) == 2 else e for e in body])
    # The wings, hinged at the middle: for a bird in flight, and standing upright with the leading edge up.
    for name, side in (("p", 1), ("l", -1)):
        made["feniks_skrzydlo_" + name] = ({"w": "feniks_skrzydlo"}, gliding("w", side, 24, 0, 24), GLIDING)
        x0, x1, uv = (8, 32, (0, 0, 16, 16)) if side > 0 else (-16, 8, (16, 0, 0, 16))
        made["feniks_wachlarz_" + name] = (
            {"w": "feniks_skrzydlo"}, standing("w", x0, x1, -8, 16, uv, (uv[0], 16, uv[2], 0)), UPRIGHT)
    return made


def looks():
    """The blade on fire: two sheets of flames that cross in it."""
    fire = [sheet_of("o", "z", -3, 19, 8.5, 32, at=8), sheet_of("o", "x", -1.5, 17.5, 9.5, 32, at=8)]
    return {"reka_ignar_ogien": ({"o": "feniks_zar"}, fire)}
