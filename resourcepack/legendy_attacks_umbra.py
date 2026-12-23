"""Shapes of the shadow daggers (Umbra). See `legendy_attacks.py`.

The idea: the daggers cut twice, once themselves and once as their shadow. Shadow is ink here, almost black, and only its
rim glows violet, so it stays readable on dark floors. It lies in pools a blade can dive into and come out of elsewhere,
and four of these pools hold figures with daggers of their own.
"""

import math
import random

import numpy as np
from PIL import Image

import legendy_weapons
from legendy_attack_kit import (TURN, UPRIGHT, blur, box, face, fbm, flat, glint, grid, noise, over, paint, pen, plane,
                                puff, ribbon, shining, soft, star, strip, swatches, swath, swept)

# The light along the rim of a shadow, and the shadow itself.
RIM = ((0, 44, 18, 92, 0), (.14, 70, 32, 146, .3), (.34, 112, 60, 216, .7), (.56, 168, 108, 255, .94),
       (.78, 218, 180, 255, 1), (1, 252, 245, 255, 1))
INK = ((0, 10, 6, 24, 0), (.2, 13, 8, 30, .7), (.5, 19, 11, 46, .9), (.8, 34, 19, 78, .96), (1, 66, 36, 138, 1))
SMOKE = ((0, 18, 10, 40, 0), (.2, 24, 14, 54, .6), (.5, 44, 26, 92, .74), (.8, 78, 48, 152, .82), (1, 136, 92, 222, .88))


def shade(ink, rim, halo=0.0):
    """Ink with a glowing rim; `halo` lets the rim shine a little beyond it."""
    light = np.maximum(rim, blur(rim, halo) * .5) if halo else rim
    return over(paint(light, RIM, 9), paint(ink, INK, 6))


def cien_ciecie():
    """The way of a dagger: a thin bright edge, behind it ink that frays into threads."""
    n = 160
    u, v, r, t = swept(n, 150)
    alive = (t > 0) & (t < 1)
    age = np.clip(1 - t, 0, 1)
    across = (.95 - r) / np.maximum(.5 * age ** .7, 1e-3)  # 0 at the edge of the blade, 1 where the ink ends
    lanes = noise((n, n), (4, 4), 9) * .3 + .7 * (np.sin(r * 60 + 5 * noise((n, n), (4, 4), 12)) * .5 + .5)
    inside = alive & (across > 0) & (across < 1)
    ink = np.where(inside & (across + t * .5 < .62 + .7 * lanes), .95 - .5 * across, 0)
    rim = np.where(alive, soft(.008 + .034 * age - np.abs(r - .925), 0, .016) * (.45 + .55 * age), 0)
    second = np.where(inside, soft(.045 - np.abs(across - .42), 0, .04) * .7 * age, 0)
    third = np.where(inside, soft(.03 - np.abs(across - .74), 0, .03) * .45 * age ** 2, 0)
    return shade(ink, np.maximum.reduce([rim, second, third]), 2.4)


def cien_echo():
    """The shadow of that cut: no light in it, torn edges, only a thin violet outline."""
    n = 160
    u, v, r, t = swept(n, 158)
    alive = (t > 0) & (t < 1)
    s = np.sin(np.clip(t * .94 + .06, 0, 1) * math.pi) ** .6
    torn = fbm((n, n), (13, 13), 21)
    outer, inner = .95 - .06 * torn, .95 - .42 * s * (.75 + .5 * torn)
    inside = alive & (r < outer) & (r > inner)
    ink = np.where(inside, .5 + .4 * soft(r, .6, .95), 0)
    body = inside.astype(float)
    rim = np.clip(blur(body, 1.1) * (1 - body) * 2.6 + np.clip(body - blur(body, 1.6), 0, 1) * 1.3, 0, .74)
    return shade(ink, rim, 2.2)


def cien_kreska():
    """A cut seen from the front: a slit into the dark with two bright lips."""
    u, v = plane(144, 48)
    half = .78 * np.clip(1 - np.abs(u) ** 1.5, 0, 1) ** 1.3
    inside = np.abs(v) < half
    ink = np.where(inside, .42 + .2 * np.abs(v) / np.maximum(half, 1e-3), 0)
    lip = soft(.14 + .07 * (1 - np.abs(u)) - np.abs(np.abs(v) - half), 0, .12) * (np.abs(u) < .985)
    halo = np.clip(1 - (np.abs(v) - half) / .5, 0, 1) ** 2 * .34 * (np.abs(u) < .96) * np.clip(1.4 - 1.4 * np.abs(u), 0, 1)
    return over(paint(np.maximum(lip, np.where(inside, 0, halo)), RIM, 9), paint(ink, INK, 6))


def cien_kaluza(phase=0.0):
    """A pool of shadow, deep enough to step into. Its edge never stands still."""
    n = 128
    u, v = grid(n)
    r, a, w = np.hypot(u, v), np.arctan2(v, u), phase * TURN
    edge = .8 + .05 * np.sin(3 * a + w) + .035 * np.sin(5 * a - w + 1) + .025 * np.sin(8 * a + 2 * w + 2)
    inside = r < edge
    turn = np.sin(2 * a + 10 * r - w) * .5 + .5
    ink = np.where(inside, .4 + .34 * soft(r / edge, .45, 1) + .2 * soft(turn, .7, 1) * soft(r, .12, .4), 0)
    rim = soft(.035 - np.abs(r - edge), 0, .028)
    inner = np.where(inside, soft(.016 - np.abs(r - edge + .13 + .02 * np.sin(4 * a - w)), 0, .014) * .55, 0)
    threads = np.where(inside & (r > .15), soft(turn, .93, 1) * .4 * soft(r, .1, .5), 0)
    return shade(ink, np.maximum(rim, np.maximum(inner, threads)), 2.6)


def cien_krag():
    """A ripple in the shadow: two thin rings that tremble."""
    n = 160
    u, v = grid(n)
    r, a = np.hypot(u, v), np.arctan2(v, u)
    out = .9 + .018 * np.sin(9 * a) + .012 * np.sin(14 * a + 1)
    into = .72 + .02 * np.sin(7 * a + 2)
    rim = np.maximum(soft(.032 - np.abs(r - out), 0, .024), soft(.016 - np.abs(r - into), 0, .014) * .6)
    ink = np.where((r < out) & (r > out - .15), .7 * soft(r, out - .15, out), 0)
    return shade(ink, rim, 2.6)


def cien_smuzka():
    """A wisp of shadow that curls up like smoke from a candle."""
    n = 48
    curve = lambda t: (.42 * np.sin(t * 5.4) * (.35 + .75 * t), .9 - 1.8 * t)
    band, t, side = ribbon(n, curve, lambda t: .04 + .24 * np.sin(np.clip(t * .9 + .02, 0, 1) * math.pi) ** .8 * (1 - .4 * t), 48)
    ink = np.where(band, .8 - .4 * t, 0)
    rim = np.where(band, soft(side, .1, .9) * (.85 - .45 * t), 0)
    return shade(ink, rim)


def cien_rysa():
    """The mark a deep cut leaves: a torn line that glows from inside, with a dark border."""
    n = 128
    rng = random.Random(4)
    points = [(.82 - 1.64 * k / 9 + (rng.uniform(-.06, .06) if 0 < k < 9 else 0), -.82 + 1.64 * k / 9 + (rng.uniform(-.06, .06) if 0 < k < 9 else 0)) for k in range(10)]
    at = np.linspace(0, 1, 10)
    curve = lambda t: (np.interp(t, at, [p[0] for p in points]), np.interp(t, at, [p[1] for p in points]))
    wide = lambda t: .012 + .11 * np.sin(np.clip(t, .01, .99) * math.pi) ** .9 * (1 + .25 * np.sin(t * 31))
    band, t, side = ribbon(n, curve, wide)
    outer, _, _ = ribbon(n, curve, lambda t: wide(t) + .05)
    rim = np.where(band, np.clip(1.25 - np.abs(side) * .8, 0, 1), 0)
    return over(paint(np.maximum(rim, blur(rim, 3) * .4), RIM, 9), paint(outer * .6, INK, 6))


def cien_zaslona(phase=0.0):
    """A curtain of darkness: black flames that lick upwards, violet only along their tips."""
    n = 96
    u, v = grid(n)
    up = (1 - v) / 2
    rng = np.random.default_rng(6)
    body = np.zeros((n, n))
    for k in range(13):
        middle, late = -.86 + 1.72 * k / 12 + rng.uniform(-.04, .04), rng.random()
        tall = (.95 if k % 3 == 1 else rng.uniform(.5, .74)) * (1 - .28 * abs(middle)) * (.9 + .1 * math.sin(TURN * (phase + late)))
        near = np.clip(up / tall, 0, 1)
        sway = .075 * near * np.sin(5.5 * up - TURN * (phase + late))
        body = np.maximum(body, (np.abs(u - middle - sway) < .15 * np.clip(1 - near, 0, 1) ** .62 * (1 - .3 * np.sin(near * 7 - TURN * phase + k))) & (up < tall))
    foot = soft(up + .22 * noise((n, n), (6, 9), 17, phase), .12, .42)  # it grows out of the floor instead of standing on it
    ink = body * (.84 - .42 * up) * foot
    rim = np.clip(body - blur(body, 1.6), 0, 1) * 1.8 * soft(up, .14, .5)
    return shade(ink, rim, 1.6)


def cien_tarcza():
    """The stage of the dance: a disc of darkness with fourteen marks around it, one for each dagger."""
    n = 224
    u, v = grid(n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(v, u)) % 360
    swirl = np.sin(np.radians(a) * 3 + 8 * r) * .5 + .5
    ink = np.where(r < .93, .34 + .3 * soft(r, .3, .93) + .16 * soft(swirl, .8, 1) * soft(r, .1, .4), 0)

    def marks(d, at, unit):
        for k in range(14):
            turn = math.radians(k * 360 / 14)
            c, s = math.cos(turn), math.sin(turn)
            tip = lambda along, side: at(c * along - s * side, s * along + c * side)
            d.polygon([tip(.52, 0), tip(.7, .03), tip(.76, .018), tip(.76, -.018), tip(.7, -.03)], fill=255)
            d.line([tip(.765, .05), tip(.765, -.05)], fill=255, width=int(.014 * unit))
            d.line([tip(.77, 0), tip(.83, 0)], fill=255, width=int(.018 * unit))
    lines = pen(n, marks)
    rings = np.maximum.reduce([soft(.022 - np.abs(r - .935), 0, .014), soft(.009 - np.abs(r - .87), 0, .008) * .7, soft(.009 - np.abs(r - .46), 0, .008) * .6])
    threads = np.where(r < .46, soft(np.sin(np.radians(a) * 2 + 13 * r) * .5 + .5, .93, 1) * .45 * soft(r, .05, .3), 0)
    return shade(ink, np.maximum.reduce([lines * .8, rings, threads]), 2.2)


def cien_smugi():
    """Strokes of speed, seen from above: dark threads with bright cores; they begin at the top."""
    n = 96
    u, v = grid(n)
    rng = np.random.default_rng(12)
    ink, rim = np.zeros((n, n)), np.zeros((n, n))
    for k in range(9):
        x, top, long = -.8 + .2 * k, rng.uniform(-.96, -.5), rng.uniform(.8, 1.4)
        s = (v - top) / long
        on = (s > 0) & (s < 1)
        ink = np.maximum(ink, np.where(on, soft(.07 * (1 - s) - np.abs(u - x), 0, .02) * .8, 0))
        rim = np.maximum(rim, np.where(on, soft(.026 * (1 - s) - np.abs(u - x), 0, .014) * (.9 - .6 * s), 0))
    return shade(ink, rim)


# ---------------------------------------------------------------- the dagger and the figure

def cien_stal():
    """The picture of the daggers themselves with the light taken out of it: only what glows on them still does."""
    drawn = legendy_weapons.finish("umbra", legendy_weapons.umbra()).texture()
    pixels = np.asarray(drawn.crop((0, 0, drawn.width, drawn.width)).convert("RGBA")).astype(float) / 255
    light = pixels[..., :3] @ np.array([.35, .4, .25])
    vivid = pixels[..., :3].max(axis=-1) - pixels[..., :3].min(axis=-1)
    glow = soft(light, .55, .8) * soft(vivid, .2, .45)
    dark = np.stack([np.interp(light, (0, .35, .7, 1), stops) for stops in ((.03, .08, .2, .5), (.02, .045, .11, .3), (.08, .19, .42, .86))], axis=-1)
    out = dark * (1 - glow[..., None]) + np.array([.8, .58, 1]) * glow[..., None]
    return np.concatenate([out, pixels[..., 3:]], axis=-1)


FIGURE = 128  # two pixels of the picture for every pixel of a figure


def cien_cialo():
    """Faces of the shadow figure: dark planes with a bright outline, so its shape can be read against anything."""
    out = np.zeros((FIGURE, FIGURE, 4))
    rng = np.random.default_rng(8)

    def panel(x, y, w, h):
        yy, xx = np.mgrid[0:h, 0:w]
        off = np.minimum(np.minimum(xx, w - 1 - xx), np.minimum(yy, h - 1 - yy))
        base = np.array([18, 11, 44]) * (1 + .25 * rng.choice([-1, 0, 0, 1], (h, w)))[..., None]
        color = np.where((off == 0)[..., None], np.array([186, 134, 255]), np.where((off == 1)[..., None], np.array([74, 42, 150]), base))
        out[y:y + h, x:x + w, :3], out[y:y + h, x:x + w, 3] = color / 255, 1
    for x, y, w, h in ((0, 0, 16, 16), (16, 0, 16, 16), (32, 0, 16, 24), (48, 0, 8, 24), (56, 0, 8, 24), (64, 0, 8, 8), (72, 0, 16, 8)):
        panel(x, y, w, h)
    for x in (3, 10):  # eyes
        out[7:9, x:x + 3, :3], out[6, x:x + 3, :3] = np.array([255, 240, 255]) / 255, np.array([168, 108, 255]) / 255
    out[32:48, :16] = (*(np.array([226, 190, 255]) / 255), 1)  # the edge of its dagger
    out[32:48, 16:32] = (*(np.array([96, 56, 190]) / 255), 1)
    return out


HEAD, SIDE, CHEST, FLANK, LIMB, CAP, WAIST, EDGE, BACK = ((0, 0, 16, 16), (16, 0, 16, 16), (32, 0, 16, 24), (48, 0, 8, 24), (56, 0, 8, 24),
                                                           (64, 0, 8, 8), (72, 0, 16, 8), (0, 32, 16, 16), (16, 32, 16, 16))


def part(frm, to, front, side, cap, turn, origin, back=None):
    """A box of the figure, each face with its whole panel."""
    uv = lambda p: tuple(c * 16 / FIGURE for c in (p[0], p[1], p[0] + p[2], p[1] + p[3]))
    faces = {"north": face("s", uv(front)), "south": face("s", uv(back or front)), "east": face("s", uv(side)), "west": face("s", uv(side)),
             "up": face("s", uv(cap)), "down": face("s", uv(cap))}
    return {"from": [round(c, 3) for c in frm], "to": [round(c, 3) for c in to], "faces": faces, "light_emission": 15, "shade": False,
            "rotation": {"axis": "x", "angle": turn, "origin": [round(c, 3) for c in origin]}}


def figure():
    """The shadow of the player in the middle of a lunge, looking ahead (-z), feet on the origin, one and a half blocks tall."""
    k = .74  # its pixels in pixels of the model
    lean, stride, hips = 24, (46, -40), 12 * k * math.cos(math.radians(43)) + 8

    def limb(x, y, z, turn, wide=4, long=12, looks=(LIMB, LIMB, CAP)):
        """Hangs from (x, y, z) and swings forward by `turn` degrees."""
        w = wide * k / 2
        return part((x - w, y - long * k, z - 2 * k), (x + w, y, z + 2 * k), *looks, turn, (x, y, z))
    parts = [limb(8 - 2 * k, hips, 8, stride[0]), limb(8 + 2 * k, hips, 8, stride[1]),
             part((8 - 4 * k, hips, 8 - 2 * k), (8 + 4 * k, hips + 12 * k, 8 + 2 * k), CHEST, FLANK, WAIST, -lean, (8, hips, 8))]
    a = math.radians(lean)
    up, ahead = lambda d: hips + d * k * math.cos(a), lambda d: 8 - d * k * math.sin(a)
    parts.append(part((8 - 4 * k, up(12), ahead(12) - 4.6 * k), (8 + 4 * k, up(12) + 8 * k, ahead(12) + 3.4 * k), HEAD, SIDE, SIDE, -8, (8, up(12), ahead(12)), SIDE))
    for side, swing in ((1, 84), (-1, -52)):  # the right arm strikes, the left one is drawn back
        x, y, z = 8 + side * 6 * k, up(10.4), ahead(10.4)
        parts.append(limb(x, y, z, swing))
        for wide, thin, first, last, look in ((2.2, .5, 11, 22, BACK), (.7, .8, 10, 24.4, EDGE), (4, 1.4, 11.2, 12.4, EDGE)):
            parts.append(part((x - thin * k / 2, y - last * k, z - wide * k / 2), (x + thin * k / 2, y - first * k, z + wide * k / 2), look, look, look, swing, (x, y, z)))
    return parts


def dagger():
    """The dagger lying flat with its tip ahead, its middle on the origin."""
    sprite = legendy_weapons.finish("umbra", legendy_weapons.umbra())
    x0, y0, x1, y1 = sprite.bounds()
    middle = sprite.base() + (y0 + y1) / 2 - 8
    return legendy_weapons.relief(sprite), {"fixed": {"rotation": [-90, 0, 0], "translation": [round(16 - sprite.grip_x, 3), 0, round(middle, 3)]}}


PICTURES = {
    "cien_ciecie": (cien_ciecie, 1, 0),
    "cien_echo": (cien_echo, 1, 0),
    "cien_kreska": (cien_kreska, 1, 0),
    "cien_kaluza": (cien_kaluza, 4, 2),
    "cien_krag": (cien_krag, 1, 0),
    "cien_smuzka": (cien_smuzka, 1, 0),
    "cien_rysa": (cien_rysa, 1, 0),
    "cien_zaslona": (cien_zaslona, 4, 2),
    "cien_tarcza": (cien_tarcza, 1, 0),
    "cien_smugi": (cien_smugi, 1, 0),
    "cien_dym": (lambda: puff(64, 9, SMOKE), 1, 0),
    "cien_blysk": (lambda: star(RIM, 23, 4), 1, 0),
    "cien_lsnienie": (lambda: glint(96, RIM, .06, .5), 1, 0),
    "cien_stal": (cien_stal, 1, 0),
    "cien_cialo": (cien_cialo, 1, 0),
}


def models():
    made = {name: ({"t": name}, flat("t")) for name in ("cien_kaluza", "cien_krag", "cien_tarcza", "cien_smugi")}
    for name in ("cien_ciecie", "cien_echo"):
        made[name] = ({"t": name}, swath("t"))
    for name in ("cien_smuzka", "cien_rysa", "cien_dym", "cien_blysk", "cien_lsnienie"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    made["cien_zaslona"] = ({"t": "cien_zaslona"}, shining("t", 8), UPRIGHT)  # stands on the ground
    made["cien_kreska"] = ({"t": "cien_kreska"}, strip("t", 1.6, .45), UPRIGHT)
    # The pool once more, standing: a door for a blade.
    made["cien_wrota"] = ({"t": "cien_kaluza"}, shining("t"), UPRIGHT)
    made["cien_klon"] = ({"s": "cien_cialo"}, figure())
    blade, pose = dagger()
    made["cien_sztylet"] = ({"t": "cien_stal"}, blade, pose)
    return made
