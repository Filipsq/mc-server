"""Shapes the attacks of all companions share: claws, jaws, arrows, feathers, webs. See `legendy_companion_attacks.py`.

They are white and grey, and `tint: main` or `second` gives them the colours of the companion that uses them. What only
one companion does belongs into the file of its group, in colours of its own.
"""

import math
import random

import numpy as np

from legendy_attack_kit import (TURN, UPRIGHT, blur, box, crossed, facing, fbm, flat, grid, noise, paint, pen, plane, ribbon,
                                shining, soft, star, strip, swatches, swath, swept, tilted)

WHITE = ((0, 120, 120, 120, 0), (.12, 128, 128, 128, .5), (.32, 170, 170, 170, .88), (.55, 214, 214, 214, 1), (.8, 246, 246, 246, 1), (1, 255, 255, 255, 1))


def wspolne_pazury():
    """Three scratches from the upper right to the lower left."""
    n = 64
    heat = np.zeros((n, n))
    for k, (wide, late) in enumerate(((.1, .1), (.13, 0), (.095, .14))):
        side = (k - 1) * .46
        inside, along, across = ribbon(n, lambda t: (.72 - 1.36 * (late / 2 + t * (1 - late)) + side * .55 + .16 * np.sin(np.pi * t),
                                                     -.86 + 1.72 * (late / 2 + t * (1 - late)) + side * .3), lambda t: wide * np.sin(np.pi * np.clip(t * .94 + .05, 0, 1)) ** .7)
        heat = np.maximum(heat, np.where(inside, 1.05 - .62 * np.abs(across) - .25 * along, 0))
    return paint(np.maximum(heat, blur(heat, 1.6) * .4), WHITE)


def wspolne_szczeki():
    """The upper half of a bite: pointed teeth under a gum. Turned over it is the lower half."""
    w, h = 64, 32
    u, v = plane(w, h)
    heat = np.where((v < -.72) & (np.abs(u) < .97), .45, 0)
    for x, wide, long in ((-.84, .11, .7), (-.6, .17, 1.5), (-.31, .13, .95), (0, .15, 1.1), (.31, .13, .95), (.6, .17, 1.5), (.84, .11, .7)):
        down = (v + .78) / long
        off = np.abs(u - x) / np.maximum(wide * np.clip(1 - down, 0, 1) ** .8, 1e-3)
        heat = np.maximum(heat, np.where((down > 0) & (down < 1) & (off < 1), .98 - .34 * off * (u > x) - .2 * off - .12 * down, 0))
    return paint(heat, WHITE)


def wspolne_ciecie():
    """The way of a blade: a bright edge and streaks that thin out behind."""
    n = 96
    u, v, r, t = swept(n, 165)
    alive = (t >= 0) & (t < 1)
    age = np.clip(1 - t, 0, 1)
    inner = .5 + .4 * np.clip(t, 0, 1) ** .9
    across = (r - inner) / np.maximum(.96 - inner, 1e-3)
    inside = alive & (across > 0) & (r < .96)
    lanes = np.random.default_rng(6).random(9)[np.clip((across * 9).astype(int), 0, 8)]
    body = np.where(inside, age ** .8 * (.2 + .55 * lanes * across), 0)
    edge = np.where(alive, soft(.02 + .05 * age - np.abs(r - .93), 0, .03) * (.4 + .6 * age), 0)
    return paint(np.maximum(np.where(body > .1, body, 0), edge), WHITE)


def wspolne_pchniecie():
    """A thrust: a needle of light, its point at the top."""
    w, h = 32, 96
    u, v = plane(w, h)
    up = (1 - v) / 2
    wide = .5 * np.clip(up / .72, 0, 1) ** .8 * np.clip((1 - up) / .28, 0, 1) ** .8
    core = np.where(np.abs(u) < wide, 1.05 - .75 * np.abs(u) / np.maximum(wide, 1e-3), 0) * (.45 + .55 * up)
    for x, low, high in ((-.66, .2, .66), (.7, .3, .74), (-.86, .42, .8), (.46, .04, .4)):
        s = (up - low) / (high - low)
        core = np.maximum(core, np.where((s > 0) & (s < 1) & (np.abs(u - x) < .07 * np.sin(np.pi * np.clip(s, 0, 1)) + .01), .55, 0))
    return paint(core, WHITE)


def wspolne_kropla():
    """A drop in flight, its round head at the top."""
    n = 32
    u, v = grid(n)
    r = np.hypot(u, v + .34)
    tail = np.clip((v + .34) / 1.26, 0, 1)
    inside = np.where(v < -.34, r < .56, np.abs(u) < .56 * (1 - tail) ** .8)
    heat = np.where(inside, .5 + .28 * soft(-u - v * .4, -.7, .5), 0)
    heat = np.where(inside & (np.hypot(u + .2, v + .5) < .17), 1, heat)
    return paint(heat, WHITE)


def wspolne_plusk():
    """A crown of splashes, thrown up from the ground."""
    n = 64
    u, v = grid(n)
    up = (1 - v) / 2
    heat = np.zeros((n, n))
    rng = random.Random(5)
    for k in range(9):
        x = (k - 4) * .19
        tall, lean = (.86 - .11 * abs(k - 4)) * rng.uniform(.8, 1.08), x * .5
        s = up / tall
        off = np.abs(u - x * .72 - lean * np.clip(s, 0, 1) ** 1.6)
        wide = .1 * np.clip(1 - s, 0, 1) ** .6 + .012
        heat = np.maximum(heat, np.where((s < 1) & (off < wide), 1 - .5 * s - .3 * off / wide, 0))
        ball = np.hypot(u - x * .72 - lean * 1.15, up * 2 - tall * 2 - .08)
        heat = np.maximum(heat, np.where(ball < rng.uniform(.04, .075), .9, 0))
    base = np.where((np.abs(u) < .8) & (up < .1 * np.sqrt(np.clip(1 - (u / .8) ** 2, 0, 1)) + .02), .8, 0)
    return paint(np.maximum(heat, base), WHITE)


def wspolne_kolec():
    """A sting, a needle, a spike of ice: the point is at the top."""
    w, h = 16, 64
    u, v = plane(w, h)
    up = (1 - v) / 2
    wide = np.where(up < .12, .4 + 3 * up, .76 * np.clip((1 - up) / .88, 0, 1) ** .85)
    return paint(np.where(np.abs(u) < wide, .95 - .5 * soft(u, -.2, .8) - .2 * (up < .14), 0), WHITE)


def wspolne_pioro():
    """A feather, its tip at the top."""
    n = 32
    u, v = grid(n)
    up = (1 - v) / 2
    x = u - .18 * (v * v - .3)
    wide = .5 * np.clip(np.sin(np.clip(up * 1.02 + .02, 0, 1) * math.pi), 0, 1) ** .55 * (1 - .3 * up)
    notch = (np.abs(v - .1 - np.abs(x) * .8) < .06) & (x > .08) | (np.abs(v + .38 - np.abs(x) * .8) < .06) & (x < -.1)
    heat = np.where((np.abs(x) < wide) & (up > .1) & ~notch, .5 + .18 * (x < 0) + .1 * np.sin((v + np.abs(x) * .9) * 24), 0)
    return paint(np.where((np.abs(x) < .06) & (up < .84), 1, heat), WHITE)


def wspolne_siec():
    """A cobweb."""
    n = 96
    u, v = grid(n)
    r, a = np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1
    heat = np.zeros((n, n))
    spokes = 9
    off = np.abs((a * spokes + .5) % 1 - .5) / spokes * TURN * r
    heat = np.where((off < .022) & (r < .96), .95, 0)
    sag = np.cos((a * spokes % 1 - .5) * math.pi)  # the threads hang in between the spokes
    for k, away in enumerate((.2, .38, .57, .76, .93)):
        heat = np.maximum(heat, np.where(np.abs(r - away * (1 - .13 * sag)) < .02, .8 - .05 * k, 0))
    return paint(np.maximum(heat, np.where(r < .06, 1, 0)), WHITE)


def wspolne_glos():
    """A cry, a howl, a song: arcs that spread towards the top of the picture."""
    n = 64
    u, v = grid(n)
    r, off = np.hypot(u, v - .95), np.abs(np.degrees(np.arctan2(u, .95 - v)))
    heat = np.zeros((n, n))
    for away, half, wide in ((.55, 34, .05), (1.0, 40, .065), (1.5, 44, .08)):
        heat = np.maximum(heat, soft(wide - np.abs(r - away), 0, .035) * soft(half - off, 0, 9) * (.55 + .45 * away / 1.5))
    return paint(heat, WHITE)


def wspolne_pylki():
    """Motes: pollen, spores, sand, snow."""
    n = 64
    u, v = grid(n)
    rng = random.Random(21)
    heat = np.zeros((n, n))
    for k in range(20):
        a, away, size = rng.uniform(0, TURN), rng.uniform(.05, .88), rng.uniform(.035, .1)
        x, y = math.cos(a) * away, math.sin(a) * away
        heat = np.maximum(heat, np.where(np.abs(u - x) + np.abs(v - y) < size * 1.3, rng.uniform(.6, 1), 0))
    return paint(heat, WHITE)


def wspolne_kula(phase=0.0):
    """A ball of magic with a stream turning in it."""
    n = 48
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    swirl = .5 + .5 * np.sin(2 * a + 5 * r - phase * TURN)
    heat = np.where(r < .7, .42 + .4 * swirl * (1 - r / .9) + .5 * soft(.32 - r, 0, .3), 0)
    heat = np.maximum(heat, np.where(np.abs(r - .7) < .06, .95, 0))
    return paint(np.maximum(heat, soft(.98 - r, 0, .3) * .3), WHITE)


def wspolne_strzala():
    """An arrow, its head at the top."""
    w, h = 16, 64
    u, v = plane(w, h)
    up = (1 - v) / 2
    heat = np.where((np.abs(u) < .16) & (up < .86), .62, 0)
    head = (up > .78) & (np.abs(u) < .85 * np.clip((1 - up) / .22, 0, 1))
    heat = np.where(head, 1 - .3 * (u > 0), heat)
    vane = (up < .24) & (np.abs(u) < .8) & (np.abs(u) < .22 + 3.2 * (.27 - up)) & (up > .05 * np.abs(u))
    return paint(np.where(vane & (np.abs(u) > .16), .8 - .25 * (u > 0), heat), WHITE)


def wspolne_lapa():
    """The print of a paw, the toes at the top."""
    n = 48
    u, v = grid(n)
    heat = np.where((u / .46) ** 2 + ((v - .34) / .38) ** 2 < 1, .9, 0)
    heat = np.where((u / .2) ** 2 + ((v - .78) / .2) ** 2 < 1, 0, heat)
    for x, y, a, b in ((-.62, -.06, .17, .25), (-.24, -.42, .18, .28), (.24, -.42, .18, .28), (.62, -.06, .17, .25)):
        heat = np.maximum(heat, np.where(((u - x) / a) ** 2 + ((v - y) / b) ** 2 < 1, .9, 0))
        heat = np.maximum(heat, np.where((np.abs(u - x * 1.06) < .05 * np.clip((v - y + b + .24) / .2, 0, 1)) & (v < y - b + .04), 1, 0))
    return paint(np.maximum(heat, blur(heat, 1.4) * .4), WHITE)


def wspolne_dlon():
    """The palm of a hand that strikes."""
    n = 64

    def draw(d, at, unit):
        d.rounded_rectangle([*at(-.42, -.1), *at(.42, .74)], int(.16 * unit), fill=235)
        for x, top in ((-.32, -.72), (-.105, -.9), (.11, -.84), (.325, -.62)):
            d.rounded_rectangle([*at(x - .09, top), *at(x + .09, .1)], int(.09 * unit), fill=235)
        d.line([at(-.4, .42), at(-.72, .06), at(-.76, -.12)], fill=235, width=int(.19 * unit), joint="curve")
        d.arc([*at(-.36, .14), *at(.3, .66)], 190, 320, fill=130, width=int(.045 * unit))
        d.line([at(-.3, .1), at(.34, .06)], fill=140, width=int(.04 * unit))
    line = pen(n, draw)
    return paint(np.maximum(line, blur(line, 2) * .45), WHITE)


def wspolne_nuta():
    """Two notes with a beam between them."""
    n = 32

    def draw(d, at, unit):
        for x in (-.42, .5):
            d.ellipse([*at(x - .34, .42), *at(x + .1, .82)], fill=255)
            d.line([at(x + .03, .6), at(x + .03, -.62 - .12 * (x > 0))], fill=255, width=int(.13 * unit))
        d.polygon([at(-.46, -.7), at(.6, -.86), at(.6, -.56), at(-.46, -.4)], fill=255)
    return paint(pen(n, draw) * .95, WHITE)


def wspolne_serce():
    n = 32
    u, v = grid(n)
    x, y = np.abs(u) * 1.18, -v * 1.2 + .12
    inside = (x ** 2 + y ** 2 - .72) ** 3 - 1.5 * x ** 2 * y ** 3 < 0
    return paint(np.where(inside, .62 + .3 * soft(-u - v, -.6, .8), 0), WHITE)


def wspolne_ped():
    """Strokes of speed along the way."""
    w, h = 48, 96
    u, v = plane(w, h)
    up = (1 - v) / 2
    rng = random.Random(4)
    heat = np.zeros((h, w))
    for k in range(9):
        x, low, long = -.86 + k * .215, rng.uniform(0, .4), rng.uniform(.35, .6)
        s = (up - low) / long
        heat = np.maximum(heat, np.where((s > 0) & (s < 1) & (np.abs(u - x) < .06 * np.clip(s * 1.2, 0, 1) + .01), .35 + .65 * s, 0))
    return paint(heat, WHITE)


def wspolne_pnacze(phase=0.0):
    """A vine or a tentacle that rises from the ground and curls at its end."""
    n = 96
    bend = .09 * math.sin(phase * TURN)

    def curve(t):
        rise, curl = np.minimum(t / .58, 1), np.clip((t - .58) / .42, 0, 1)
        x, y = -.12 + .2 * np.sin(rise * 4.4) + bend * rise, .98 - 1.36 * rise
        r, a = .34 * (1 - .72 * curl), math.pi * (1 - 1.75 * curl)
        end = -.12 + .2 * math.sin(4.4) + bend
        return np.where(curl > 0, end + .34 + r * np.cos(a), x), np.where(curl > 0, -.38 - r * np.sin(a), y)
    inside, along, across = ribbon(n, curve, lambda t: .17 * (1 - t) ** .7 + .03, 160)
    heat = np.where(inside, .92 - .3 * np.abs(across + .3) - .12 * along, 0)
    dots = inside & (across < -.35) & (np.abs(along * 15 % 1 - .5) < .24) & (along < .85)
    return paint(np.where(dots, 1, heat), WHITE)


def wspolne_grzbiet():
    """The crest of a wave of water, sand or snow that comes towards the viewer; it stands on the ground."""
    w, h = 96, 48
    u, v = plane(w, h)
    up = (1 - v) / 2
    top = .66 + .13 * np.sin(u * 5.2 + .7) + .07 * np.sin(u * 12.5) - .5 * np.abs(u) ** 5
    depth = (top - up) / np.maximum(top, .05)
    streaks = noise((h, w), (2, 14), 7)
    heat = np.where(depth > 0, .42 + .3 * streaks - .16 * depth, 0)
    heat = np.where((depth > 0) & (depth < .2 + .12 * streaks), 1, heat)
    rng = random.Random(8)
    for k in range(16):
        x, y, size = rng.uniform(-.85, .85), rng.uniform(.74, .97), rng.uniform(.012, .03)
        heat = np.maximum(heat, np.where((np.abs(u - x) < size) & (np.abs(up - y) < size), .9, 0))
    return paint(heat * soft(1 - np.abs(u), 0, .12), WHITE)


def wspolne_lejek(phase=0.0):
    """A whirl that stands on its point: wind, sand, snow, petals."""
    n = 64
    u, v = grid(n)
    up = (1 - v) / 2
    wide = .1 + .78 * up ** 1.25
    sway = .07 * np.sin(up * 7 + phase * TURN)
    x = (u - sway) / wide
    inside = (np.abs(x) < 1) & (up < .97)
    turns = .5 + .5 * np.sin(TURN * (up * 4.2 + phase) + 2.1 * np.arcsin(np.clip(x, -1, 1)))
    heat = np.where(inside, soft(turns, .35, 1) * (.95 - .35 * np.abs(x)), 0)
    rim = inside & (np.abs(x) > .9)
    return paint(np.maximum(np.where(heat > .16, heat, 0), np.where(rim, .5, 0)), WHITE)


def rock():
    return [box((3.5, 4.5, 4), (12.5, 12, 12), 0), box((5, 2.8, 5.4), (11.4, 4.5, 11), 2), box((4.6, 12, 5), (10.6, 13.8, 10.8), 1),
            box((1.8, 6, 5.6), (3.5, 10.6, 10.2), 2), box((12.5, 5.6, 5), (14.3, 10, 10), 3), box((5.4, 6, 2.4), (11.2, 10.8, 4), 1), box((5, 5.4, 12), (10.4, 10.4, 13.8), 3)]


PICTURES = {
    "wspolne_pazury": (wspolne_pazury, 1, 0),
    "wspolne_szczeki": (wspolne_szczeki, 1, 0),
    "wspolne_ciecie": (wspolne_ciecie, 1, 0),
    "wspolne_pchniecie": (wspolne_pchniecie, 1, 0),
    "wspolne_cios": (lambda: star(WHITE, 5, 7, 64), 1, 0),
    "wspolne_kropla": (wspolne_kropla, 1, 0),
    "wspolne_plusk": (wspolne_plusk, 1, 0),
    "wspolne_kolec": (wspolne_kolec, 1, 0),
    "wspolne_pioro": (wspolne_pioro, 1, 0),
    "wspolne_siec": (wspolne_siec, 1, 0),
    "wspolne_glos": (wspolne_glos, 1, 0),
    "wspolne_pylki": (wspolne_pylki, 1, 0),
    "wspolne_kula": (wspolne_kula, 4, 2),
    "wspolne_strzala": (wspolne_strzala, 1, 0),
    "wspolne_lapa": (wspolne_lapa, 1, 0),
    "wspolne_dlon": (wspolne_dlon, 1, 0),
    "wspolne_nuta": (wspolne_nuta, 1, 0),
    "wspolne_serce": (wspolne_serce, 1, 0),
    "wspolne_ped": (wspolne_ped, 1, 0),
    "wspolne_pnacze": (wspolne_pnacze, 3, 3),
    "wspolne_grzbiet": (wspolne_grzbiet, 1, 0),
    "wspolne_lejek": (wspolne_lejek, 4, 2),
    "wspolne_skala": (lambda: swatches(((214, 214, 214), (244, 244, 244), (164, 164, 164), (192, 192, 192))), 1, 0),
}


def models():
    # On the ground, the top of the picture ahead.
    made = {name: ({"t": name}, flat("t")) for name in ("wspolne_siec", "wspolne_lapa")}
    # What flies: a second sheet shows it from the side too.
    made.update({name: ({"t": name}, tilted("t")) for name in ("wspolne_glos",)})
    for name, wide in (("wspolne_pchniecie", .333), ("wspolne_kropla", 1), ("wspolne_kolec", .25), ("wspolne_pioro", 1), ("wspolne_strzala", .25), ("wspolne_ped", .5)):
        made[name] = ({"t": name}, crossed("t", wide))
    made["wspolne_ciecie"] = ({"t": "wspolne_ciecie"}, swath("t"))
    # Pictures that turn to the viewer (face: true), and those that stand on the ground (face: upright).
    for name in ("wspolne_pazury", "wspolne_cios", "wspolne_pylki", "wspolne_kula", "wspolne_dlon", "wspolne_nuta", "wspolne_serce"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["wspolne_siec_p"] = ({"t": "wspolne_siec"}, shining("t"), UPRIGHT)
    made["wspolne_lapa_p"] = ({"t": "wspolne_lapa"}, shining("t"), UPRIGHT)
    for name in ("wspolne_plusk", "wspolne_pnacze", "wspolne_lejek"):
        made[name] = ({"t": name}, shining("t", 8), UPRIGHT)
    made["wspolne_szczeki"] = ({"t": "wspolne_szczeki"}, strip("t", 1, .5), UPRIGHT)
    made["wspolne_grzbiet"] = ({"t": "wspolne_grzbiet"}, strip("t", 1.5, .75), UPRIGHT)
    made["wspolne_kamyk"] = ({"s": "wspolne_skala"}, rock())
    return made
