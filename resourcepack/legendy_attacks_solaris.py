"""Shapes of the spear of light (Solaris): straight clean rays, halos, a sun sign and spears made of nothing but light.
See `legendy_attacks.py`.

Light has hard edges, only white and gold in it, and it never flickers: everything that burns belongs to the phoenix
blade.
"""

import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

from legendy_attack_kit import (TURN, UPRIGHT, alongside, blur, crossed, flat, grid, over, paint, pen, plane, sheet_of, shining, soft,
                                standing, swath, swept)

LIGHT = ((0, 196, 112, 8, 0), (.12, 220, 142, 22, .42), (.3, 243, 180, 44, .78), (.5, 255, 212, 88, .9), (.72, 255, 237, 156, .96),
         (.88, 255, 250, 220, 1), (1, 255, 255, 255, 1))
HAZE = ((0, 240, 176, 56, 0), (.25, 248, 200, 90, .2), (.6, 255, 228, 146, .36), (1, 255, 250, 224, .55))


def polar(n):
    u, v = grid(n)
    return u, v, np.hypot(u, v), (np.arctan2(v, u) / TURN) % 1


def rays(r, a, count, inner, outer, wide, turn=0.0):
    """Straight slim rays around the middle; `a` and `turn` are parts of a full turn, `wide` is half a ray at its foot."""
    off = np.abs(((a - turn) * count + .5) % 1 - .5) / count * TURN * r
    s = (r - inner) / (outer - inner)
    return np.where((s >= 0) & (s < 1) & (off < wide * (1 - s)), 1 - .55 * np.clip(s, 0, 1), 0)


def swiatlo_slonce():
    """The sun: a white disc in a ring, long rays with short ones between them."""
    u, v, r, a = polar(128)
    heat = np.maximum(rays(r, a, 8, .31, .98, .085), rays(r, a, 8, .31, .66, .06, 1 / 16) * .82)
    heat = np.maximum(heat, rays(r, a, 16, .3, .5, .03, 1 / 32) * .6)
    disc = np.where(r < .22, 1, np.where((r > .245) & (r < .29), .74, 0))
    haze = np.where(r < .97, .16 * np.clip(1 - r / .97, 0, 1) ** .7 + .2 * (r < .3), 0)
    return over(paint(np.maximum(heat, disc), LIGHT, 11), paint(haze * 2, HAZE, 6))


def swiatlo_znak():
    """The sun as a sign, in thin lines: straight rays and wavy ones by turns, a star inside."""
    def draw(d, at, unit):
        line = lambda points, wide, shade=255: d.line([at(*p) for p in points], fill=shade, width=max(1, int(wide * unit)), joint="curve")
        for r, wide in ((.4, .035), (.33, .018)):
            d.ellipse([at(-r, -r), at(r, r)], outline=255, width=int(wide * unit))
        for k in range(2):
            corner = [(.29 * math.cos(math.radians(45 * k + 90 * i)), .29 * math.sin(math.radians(45 * k + 90 * i))) for i in range(5)]
            line(corner, .02, 220)
        for k in range(16):
            c, s = math.cos(math.radians(22.5 * k)), math.sin(math.radians(22.5 * k))
            place = lambda along, side: (along * c - side * s, along * s + side * c)
            if k % 2 == 0:
                line([place(.47, .1), place(.96, 0), place(.47, -.1), place(.47, .1)], .026)
            else:
                for i in range(12):
                    t = i / 12
                    wave = lambda q: place(.47 + .34 * q, .035 * math.sin(q * 9) * (1 - .3 * q))
                    line([wave(t), wave(t + 1 / 12 + .01)], .05 * (1 - .75 * t), 235)
    line = pen(160, draw)
    return paint(np.maximum(line, np.clip(blur(line, 3) * 1.1, 0, .34)), LIGHT, 9)


def swiatlo_tarcza():
    """The sun of the ultimate in its full power: the sign with the white disc in its middle. One picture, because two
    in the same place would flicker through each other."""
    out = swiatlo_znak()
    u, v, r, a = polar(len(out))
    heat = np.where(r < .27, 1, np.where((r > .29) & (r < .325), .7, 0))
    heat = np.maximum(heat, rays(r, a, 16, .33, .47, .03, 1 / 32) * .8)
    inside = np.where((r < .47), .8, np.where(r < .97, .35 * np.clip(1 - r, 0, 1), 0))
    return over(paint(heat, LIGHT, 9), over(out, paint(inside, HAZE, 6)))


def swiatlo_wachlarz():
    """Half a sun drawn by the spear: a rim, and slim rays that stand off it like the sticks of a fan."""
    n = 192
    u, v, r, t = swept(n, 158)
    alive = (t >= 0) & (t < 1)
    heat, count = np.zeros((n, n)), 15
    for k in range(count):
        middle, tall = (k + .3) / count, (.98, .78, .88, .74)[k % 4]
        off = np.abs(t - middle) * math.radians(158) * r
        s = np.clip((r - .47) / (tall - .47), 0, 1)
        wide = (.012 + .03 * np.sin(math.pi * np.clip(s, 0, 1) ** .7)) * (1 - .6 * middle)
        ray = np.where((r > .47) & (r < tall) & (off < wide * (1 - s) ** .5 + .002), (1.1 - .4 * s) * (1 - .66 * middle), 0)
        heat = np.maximum(heat, ray)
    age = np.clip(1 - t, 0, 1)
    rim = np.where(alive & (np.abs(r - .44) < .016), .5 + .5 * age, np.where(alive & (np.abs(r - .39) < .007), .5 * age + .2, 0))
    arc = np.where(alive & (np.abs(r - .69) < .004 + .006 * age), .28 + .5 * age, 0)
    haze = np.where(alive & (r > .45) & (r < .92), (.06 + .4 * age ** 2) * np.clip(1.2 - r, 0, 1), 0)
    return over(paint(np.maximum(np.maximum(heat, rim), arc), LIGHT, 10), paint(haze, HAZE, 6))


def swiatlo_smuga():
    """The way of the spearhead: three clean lines, the outer one white."""
    u, v, r, t = swept(192, 118)
    age = np.where((t >= 0) & (t < 1), np.clip(1 - t, 0, 1), 0)
    heat = np.zeros_like(r)
    for at, wide, bright in ((.93, .024, 1.1), (.86, .016, .78), (.78, .011, .6), (.68, .007, .45)):
        heat = np.maximum(heat, np.where(np.abs(r - at) < wide * age ** .6, bright * (.35 + .65 * age), 0))
    haze = np.where((r > .66) & (r < .95), .8 * age ** 1.5 * soft(r, .6, .95), 0)
    return over(paint(heat, LIGHT, 10), paint(haze, HAZE, 6))


def swiatlo_promien(phase=0.0):
    """A ray that shoots towards the top of the picture: white inside, gold outside, pointed at its end."""
    u, v = plane(48, 96)
    along = (1 - v) / 2
    half = .46 * soft(along, -.01, .06) * np.clip((1 - along) / .5, 0, 1) ** .55 * (1 - .25 * along)
    off = np.abs(u)
    inside = off < half
    pulse = ((along * 3 - phase) % 1 > .72) * .14
    heat = np.where(inside, .4 + pulse, 0)
    heat = np.where(off < half * .62, .72 + pulse, heat)
    heat = np.where(off < half * .32, 1, heat)
    for x, low, high in ((.62, .06, .5), (.84, .22, .72), (-.62, .16, .62), (-.86, .02, .4)):  # thin rays beside it
        heat = np.maximum(heat, np.where((np.abs(u - x) < .05) & (along > low) & (along < high), .62 * np.sin(math.pi * np.clip((along - low) / (high - low), 0, 1)) ** .5, 0))
    return paint(heat, LIGHT, 9)


def swiatlo_linia():
    """A piece of the straight line a thrown spear leaves behind; the pieces join end to end."""
    u, v = plane(32, 96)
    off = np.abs(u)
    beads = np.abs((v * 3 + .5) % 1 - .5) < .12
    heat = np.where(off < .34, .5, 0)
    heat = np.where(off < .2, 1, heat)
    heat = np.maximum(heat, np.where((np.abs(off - .72) < .07) & ~beads, .5, 0))
    return paint(np.maximum(heat, np.where(beads & (off < .5), .82, 0)), LIGHT, 8)


def swiatlo_halo():
    """A halo: one ring with small rays standing on it."""
    u, v, r, a = polar(128)
    ring = np.where(np.abs(r - .74) < .035, 1, np.where(np.abs(r - .74) < .062, .55, 0))
    crown = np.maximum(rays(r, a, 24, .8, .97, .034), rays(r, a, 24, .8, .89, .03, 1 / 48))
    inner = np.where(np.abs(r - .62) < .012, .45, 0)
    haze = np.where((r > .5) & (r < .74), soft(r, .5, .74) * .7, 0)
    return over(paint(np.maximum(np.maximum(ring, crown * .85), inner), LIGHT, 9), paint(haze, HAZE, 6))


def swiatlo_blysk():
    """The flash of a hit: a cross of long rays, a smaller one between, a white heart."""
    u, v, r, a = polar(96)
    heat = np.maximum(rays(r, a, 4, 0, .99, .11) * 1.15, rays(r, a, 4, 0, .62, .1, 1 / 8))
    heat = np.maximum(heat, rays(r, a, 8, 0, .42, .07, 1 / 16) * .8)
    heat = np.maximum(heat, np.clip(1.4 - r / .2, 0, 1))
    return paint(np.clip(heat, 0, 1), LIGHT, 8)


def swiatlo_iskra():
    """A mote of light with four points."""
    u, v = grid(32)
    edge = np.sqrt(np.abs(u)) + np.sqrt(np.abs(v))
    return paint(np.clip(np.where(edge < 1.02, 1.55 - edge, 0), 0, 1), LIGHT, 6)


def swiatlo_slad():
    """Light left on the floor by the runner: an arrow that points the way."""
    u, v = grid(96)
    off = v + .55 - 1.05 * np.abs(u)
    wing = np.clip(1 - np.abs(u) / .92, 0, 1)
    heat = np.where(np.abs(off) < .17 * wing ** .7, .5 + .5 * wing, 0)
    heat = np.maximum(heat, np.where(np.abs(off - .34) < .06 * wing, .55 * wing + .1, 0))
    heat = np.maximum(heat, np.where((np.abs(u) < .05 * np.clip(1 - v, 0, 1)) & (v > -.5), .9 - .4 * v, 0))
    haze = np.clip(1 - np.hypot(u, v * .8) / .95, 0, 1) * .9
    return over(paint(heat, LIGHT, 8), paint(haze, HAZE, 6))


def swiatlo_grot():
    """The great spearhead, one of its flat sides: outlined in white, lit from inside, its light streaming back."""
    n = 192
    leaf = [(0, .98), (.1, .66), (.2, .36), (.29, .08), (.34, -.14), (.31, -.26), (.2, -.38), (.07, -.48)]
    wings = [(.12, -.4), (.36, -.44), (.62, -.86), (.4, -.68), (.12, -.56)], [(.08, -.6), (.24, -.7), (.38, -.98), (.22, -.86), (.08, -.76)]

    def draw(filled):
        def one(d, at, unit):
            for side in (1, -1):
                for shape in (leaf, *wings):
                    points = [at(side * x, -y) for x, y in shape]
                    if filled:
                        d.polygon(points + ([at(0, .48), at(0, -.98)] if shape is leaf else []), fill=255)
                    else:
                        d.line(points + ([points[0]] if shape is not leaf else []), fill=255, width=int(.034 * unit), joint="curve")
        return one
    line, inside = pen(n, draw(False)), pen(n, draw(True)) > .5
    u, v = grid(n)
    x, y = np.abs(u), -v
    heat = np.where(inside & (np.abs((y * 5 - x * 3.4) % 1 - .5) < .09), .5, 0)  # veins
    heat = np.maximum(heat, np.where((x < .03 * np.clip((.95 - y) / .5, 0, 1) + .006) & (y > -.5) & (y < .93), .95, 0))
    heat = np.maximum(heat, line)
    for at, high, long in ((.03, -.5, .46), (.16, -.76, .2), (.3, -.74, .24), (.46, -.78, .2)):  # rays that stay behind
        heat = np.maximum(heat, np.where((np.abs(x - at) < .014) & (y < high) & (y > high - long), .85 * np.clip(1 - (high - y) / long, 0, 1) ** .6, 0))
    fill = np.where(inside, .5 + .5 * soft(y, -.4, .9), 0)
    return over(paint(heat, LIGHT, 9), paint(fill, HAZE, 7))[:, 32:160]


def swiatlo_panel():
    """One side of the dome between two spears: a pointed arch of light, almost clear in the middle."""
    u, v = plane(96, 96)
    y, x = (1 - v) / 2, np.abs(u)
    half = .97 * np.clip(1 - np.clip((y - .35) / .63, 0, 1) ** 1.9, 0, 1)
    inside = (x < half) & (y < .98)
    rim = inside & ((x > half - .05 - .05 * y) | (y < .03))
    second = inside & (np.abs(x - (half - .19)) < .018) & (y > .06)
    fall = inside & (np.abs((u * 6) % 1 - .5) < .05) & (y < .5 + .3 * np.cos(u * 9))
    heat = np.where(rim, 1 - .35 * (1 - y), np.where(second, .55, np.where(fall, .34, 0)))
    out = over(paint(heat, LIGHT, 8), paint(np.where(inside, .28 + .5 * soft(x, half - .5, half), 0), HAZE, 6))
    sign = np.zeros_like(out)
    sign[10:90, 8:88] = swiatlo_znak()[::2, ::2]  # the sun sign in its middle, small
    sign[..., 3] *= .75
    return over(sign, out)


def swiatlo_slup(phase=0.0):
    """A pillar of light: bright at its foot, its rays run up and thin out."""
    u, v = plane(48, 96)
    y = (1 - v) / 2
    half = .5 - .1 * y
    off = np.abs(u)
    heat = np.where(off < half, .42, 0)
    heat = np.where(off < half * .66, .7, heat)
    heat = np.where(off < half * .34, 1, heat)
    lift = ((y * 2 + np.round(u * 6) * .37 - phase) % 1 > .62)
    heat = heat + np.where((off < half) & lift, .12, 0)
    heat = np.maximum(heat, np.where((off < .95) & (np.abs((off * 7) % 1 - .5) < .14) & lift, .5 * (1 - off), 0))
    out = paint(heat, LIGHT, 9)
    out[..., 3] *= np.round(np.clip((1 - y) / .55, 0, 1) * 6) / 6
    return out


def swiatlo_snop():
    """Light that falls from the sun above to the floor, in straight shafts; almost nothing of it hides the room."""
    u, v = plane(96, 96)
    y = (1 - v) / 2
    lane = u / (.24 + .76 * (1 - y))  # shafts that spread downwards
    inside = np.abs(lane) < 1
    shaft = np.maximum(np.where(np.abs((lane * 3.5) % 1 - .5) < .2, .75, 0), np.where(np.abs((lane * 2 + .3) % 1 - .5) < .12, 1, 0))
    out = paint(np.where(inside, np.maximum(.34, shaft) * (1 - .35 * np.abs(lane)), 0), HAZE, 7)
    out[..., 3] *= .8 * soft(y, 0, .12) * (.55 + .45 * y)
    return out


def swiatlo_wlocznia():
    """A spear made of light, its point down: it stands where it fell and always turns its side to the viewer."""
    w, h, big = 64, 160, 4
    gold, pale, dark = (255, 206, 78, 255), (255, 240, 170, 255), (206, 124, 22, 255)
    image = Image.new("RGBA", (w * big, h * big), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)

    def shape(points, fill, mirrored=False):
        for side in (1, -1) if mirrored else (1,):
            d.polygon([((32 + side * x) * big, y * big) for x, y in points], fill=fill)

    def round_(r, fill, y=100):
        d.ellipse([((32 - r) * big), (y - r) * big, (32 + r) * big, (y + r) * big], fill=fill)
    shape([(-3.4, 4), (3.4, 4), (3.4, 92), (-3.4, 92)], dark)  # the shaft
    shape([(-2.4, 5), (2.4, 5), (2.4, 92), (-2.4, 92)], pale)
    shape([(-1, 5), (.6, 5), (.6, 92), (-1, 92)], (255, 255, 255, 255))
    for y in (4, 30, 58):
        shape([(-5, y), (5, y), (5, y + 5), (-5, y + 5)], dark)
        shape([(-4, y + 1), (4, y + 1), (4, y + 4), (-4, y + 4)], gold)
    for wing, inner in (([(8, 101), (17, 88), (30, 62), (25, 84), (15, 104)], [(11, 99), (18, 89), (27, 70), (23, 84), (14, 101)]),
                        ([(7, 108), (17, 102), (28, 84), (24, 100), (12, 113)], [(10, 108), (18, 103), (25, 91), (22, 101), (12, 110)])):  # wings that point up
        shape(wing, dark, True)
        shape(inner, pale, True)
    for k in range(8):  # the sun behind the socket
        c, s = math.cos(k * TURN / 8), math.sin(k * TURN / 8)
        shape([(15 * c, 100 + 15 * s), (8 * c - 3 * s, 100 + 8 * s + 3 * c), (8 * c + 3 * s, 100 + 8 * s - 3 * c)], gold)
    for r, fill in ((10, dark), (9, gold), (6.4, dark), (5.4, (255, 255, 255, 255))):
        round_(r, fill)
    shape([(-5, 108), (5, 108), (9.6, 120), (0, 159), (-9.6, 120)], dark)  # the head
    shape([(-3.8, 109.5), (3.8, 109.5), (8, 120.4), (0, 155), (-8, 120.4)], gold)
    shape([(-2.4, 110), (2.4, 110), (5, 120.6), (0, 150), (-5, 120.6)], pale)
    shape([(-1, 110), (1, 110), (2, 121), (0, 146), (-2, 121)], (255, 255, 255, 255))
    out = np.asarray(image.resize((w, h), Image.BOX)).astype(float) / 255
    out[..., 3] = np.where(out[..., 3] > .5, 1, 0)
    glow = np.asarray(Image.fromarray((out[..., 3] * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(4))) / 255
    return over(out, paint(np.where(glow > .08, .3 + glow, 0), HAZE, 6))


PICTURES = {
    "swiatlo_slonce": (swiatlo_slonce, 1, 0),
    "swiatlo_znak": (swiatlo_znak, 1, 0),
    "swiatlo_tarcza": (swiatlo_tarcza, 1, 0),
    "swiatlo_wachlarz": (swiatlo_wachlarz, 1, 0),
    "swiatlo_smuga": (swiatlo_smuga, 1, 0),
    "swiatlo_promien": (swiatlo_promien, 3, 1),
    "swiatlo_linia": (swiatlo_linia, 1, 0),
    "swiatlo_halo": (swiatlo_halo, 1, 0),
    "swiatlo_blysk": (swiatlo_blysk, 1, 0),
    "swiatlo_iskra": (swiatlo_iskra, 1, 0),
    "swiatlo_slad": (swiatlo_slad, 1, 0),
    "swiatlo_grot": (swiatlo_grot, 1, 0),
    "swiatlo_grot_b": (lambda: np.rot90(swiatlo_grot(), -1), 1, 0),
    "swiatlo_panel": (swiatlo_panel, 1, 0),
    "swiatlo_slup": (swiatlo_slup, 3, 1),
    "swiatlo_snop": (swiatlo_snop, 1, 0),
    "swiatlo_wlocznia": (swiatlo_wlocznia, 1, 0),
}


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("swiatlo_znak", "swiatlo_halo", "swiatlo_slad")}
    for name in ("swiatlo_wachlarz", "swiatlo_smuga"):
        made[name] = ({"t": name}, swath("t"))
    for name in ("swiatlo_slonce", "swiatlo_tarcza", "swiatlo_blysk", "swiatlo_iskra"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["swiatlo_znak_p"] = ({"t": "swiatlo_znak"}, shining("t"), UPRIGHT)  # the sign on an enemy
    made["swiatlo_promien"] = ({"t": "swiatlo_promien"}, crossed("t", .25))
    made["swiatlo_linia"] = ({"t": "swiatlo_linia"}, crossed("t", .25))
    # The great spearhead has a flat side for those above it and an upright one for those beside it.
    made["swiatlo_grot"] = ({"t": "swiatlo_grot"}, [sheet_of("t", "y", 2.67, 13.33, 0, 16)])
    made["swiatlo_grot_b"] = ({"t": "swiatlo_grot_b"}, *alongside("t", 1, 2 / 3))
    # These stand on the ground.
    made["swiatlo_panel"] = ({"t": "swiatlo_panel"}, standing("t", 0, 16, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["swiatlo_slup"] = ({"t": "swiatlo_slup"}, standing("t", 4, 12, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["swiatlo_snop"] = ({"t": "swiatlo_snop"}, standing("t", 0, 16, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    made["swiatlo_wlocznia"] = ({"t": "swiatlo_wlocznia"}, standing("t", 4.8, 11.2, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    return made
