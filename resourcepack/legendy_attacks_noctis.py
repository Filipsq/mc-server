"""NOCTIS, the Scythe of the Abyss: sickles that close, and the night behind everything they cut.

A sword's trail flies away from the player. Here all of it comes back: crescents start wide and shut, rings run together,
shadows are dragged along the floor. The bright edge is always the inner one, like that of the scythe itself, and what it
opens is a dark full of stars. One weapon of `legendy_attacks.py`; `PICTURES` and `models()` are what that file asks for.
"""

import math

import numpy as np

from legendy_attack_kit import (UPRIGHT, alongside, blur, crossed, fbm, flat, over, paint, plane, sheet_of, shining, soft, standing,
                                swath, swept, tone)

VIOLET = [(0, 46, 14, 104, 0), (.2, 70, 26, 150, .5), (.45, 118, 58, 224, .85), (.7, 182, 118, 255, 1), (.88, 228, 194, 255, 1), (1, 255, 246, 255, 1)]
PINK = [(0, 120, 20, 110, 0), (.3, 190, 40, 170, .7), (.6, 255, 90, 216, 1), (.85, 255, 176, 238, 1), (1, 255, 244, 252, 1)]
DEEP, NIGHT, HAZE = (9, 5, 25), (24, 13, 58), (62, 30, 118)


# ---------------------------------------------------------------- the night

def night(w, h, phase=0.0, seed=1, stars=1.0, drift=0.0):
    """What is behind the world: indigo dark, a little haze, and stars that twinkle and sink by `drift` turns per loop."""
    haze = fbm((h, w), (max(2, h // 32), max(2, w // 32)), seed, drift * phase)
    out = np.ones((h, w, 4))
    for least, colour in ((0, DEEP), (.5, NIGHT), (.64, HAZE)):
        out[haze >= least, :3] = np.array(colour) / 255
    rng = np.random.default_rng(seed + 7)
    for k in range(int(w * h / 46 * stars)):
        x, y = int(rng.integers(w)), int((rng.random() + drift * phase) % 1 * h)
        glow = .5 + .5 * math.sin(2 * math.pi * (phase + rng.random()))
        colour = ((255, 255, 255), (255, 150, 232), (196, 160, 255))[k % 3]
        big = k % 7 == 0
        bright = .45 + .55 * glow
        out[y, x, :3] = np.clip(np.array(colour) / 255 * bright + out[y, x, :3] * (1 - bright), 0, 1)
        if big and glow > .35:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                px, py = (x + dx) % w, (y + dy) % h
                out[py, px, :3] = out[py, px, :3] * .45 + np.array(colour) / 255 * .55
    return out


def cut_out(picture, mask):
    out = picture.copy()
    out[..., 3] = np.where(mask, out[..., 3], 0)
    return out


def rim(depth, bright, wide):
    """Light along an edge: `depth` is how far inside of it a pixel lies."""
    return np.where(depth >= 0, np.clip(1 - depth / wide, 0, 1) * bright, 0)


# ---------------------------------------------------------------- sickles

def sickle(n, reach, thick, spread, lean=0.0, phase=0.0, seed=3, wake=.0):
    """A crescent around the middle of the picture, `spread` degrees to each side of the top. Its outer edge is `reach`
    from the middle; it is thickest `lean` degrees to the right. `wake` is the haze it leaves outside while it closes."""
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v))
    t = np.where(a > lean, (a - lean) / (spread - lean), (a - lean) / (spread + lean))
    body = np.where(np.abs(t) < 1, np.cos(np.clip(t, -1, 1) * math.pi / 2) ** .75, 0) * thick
    inner = reach - body
    there = (np.abs(t) < 1) & (r < reach) & (r > inner)
    px = 2 / n
    out = cut_out(night(n, n, phase, seed), there)
    heat = np.where(there, np.maximum(rim(r - inner, 1.06, np.maximum(body * .34, 2.2 * px)), rim(reach - r, .62, 1.6 * px)), 0)
    out = over(paint(heat, VIOLET, 9), out)
    if wake:
        rng = np.random.default_rng(seed + 5)
        long, loud = rng.uniform(.25, 1, 90), rng.choice([0, .3, .55, .8], 90)
        thread = (np.floor((a + 7 * (r - reach) / wake) / 360 * 90).astype(int)) % 90
        away = (r - reach) / wake
        tail = np.where((np.abs(t) < .94) & (away > 0) & (away < long[thread]), (1 - away / long[thread]) * (1 - np.abs(t) ** 3) * loud[thread], 0)
        out = over(out, paint(tail, VIOLET, 6))
    return out


def kosa_sierp(phase):
    return sickle(160, .8, .3, 104, -14, phase, 3, .19)


def kosa_kleszcz(phase):
    """One of a pair of jaws: a sickle on the right side only, hooked at its front end."""
    n = 160
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v))
    t = (a + 6) / 104  # 0 at the point, in front; 1 behind the shoulder
    body = np.where((t > 0) & (t < 1), np.sin(np.clip(t, 0, 1) ** .8 * math.pi) ** .8, 0) * .3
    middle = .86 - .12 * np.clip(1 - t, 0, 1) ** 2
    outer, inner = middle + body * .32, middle - body * .68
    there = (body > 0) & (r < outer) & (r > inner)
    px = 2 / n
    heat = np.where(there, np.maximum(rim(r - inner, 1.06, np.maximum(body * .32, 2.2 * px)), rim(outer - r, .62, 1.6 * px)), 0)
    return over(paint(heat, VIOLET, 9), cut_out(night(n, n, phase, 6), there))


def kosa_smuga():
    """Where the blade has been. The edge of a scythe is on the inside, so that is where the light is."""
    n = 128
    u, v, r, t = swept(n, 118)
    there = (t < 1) & (r < .975) & (r > .5 + .3 * np.clip(t, 0, 1) ** 1.6)
    inner = .5 + .3 * np.clip(t, 0, 1) ** 1.6
    out = cut_out(night(n, n, .2, 9, .8), there)
    out[..., 3] *= np.clip(1.25 - 1.15 * t, 0, .92)
    streaks = soft(fbm((n, n), (4, 4), 12), .4, .8) * 0 + .5 + .5 * np.sin(r * 88)
    heat = np.where(there, np.maximum(rim(r - inner, 1.05, .1), rim(.975 - r, .55, .035)) * (1 - .55 * np.clip(t, 0, 1)) + .2 * streaks * (1 - np.clip(t, 0, 1)), 0)
    heat = np.maximum(heat, np.where(there, np.clip(1 - t / .07, 0, 1), 0))
    return over(paint(heat * np.where(t < 1, np.clip(1.5 - 1.5 * t, 0, 1), 0), VIOLET, 9), out)


def kosa_wir(phase):
    """The scythe while it spins through the hall: three sickles in one blur, seen from above."""
    n = 96
    u, v = plane(n, n)
    r, a = np.hypot(u, v), (np.degrees(np.arctan2(u, -v)) - 120 * phase) % 120
    t = a / 120
    inner = .5 + .34 * t
    there = (r < .96) & (r > inner)
    out = cut_out(night(n, n, phase, 14, .7), there)
    out[..., 3] *= .35 + .5 * (1 - t)
    heat = np.where(there, np.maximum(rim(r - inner, 1.0, .12), rim(.96 - r, .6, .05)) * (1 - .7 * t), 0)
    return over(paint(heat, VIOLET, 8), out)


def kosa_wahadlo(phase):
    """The blade that swings out of the rift, seen from the side: a sickle that hangs like a pendulum."""
    return sickle(160, .94, .4, 86, 24, phase, 21)[::-1]


def kosa_blysk():
    """The flash of a hit: two sickles that have just shut, and the light between them."""
    n = 96
    u, v = plane(n, n)
    heat = np.zeros((n, n))
    for turn, size in ((-38, 1.0), (142, .82)):
        c, s = math.cos(math.radians(turn)), math.sin(math.radians(turn))
        x, y = u * c + v * s, -u * s + v * c
        outer, inner = np.hypot(x, y - .1 * size), np.hypot(x, y - .34 * size)
        there = (outer < .8 * size) & (inner > .8 * size) & (y < .55 * size)
        heat = np.maximum(heat, np.where(there, .62 + .44 * np.clip(1 - (inner - .8 * size) / .16, 0, 1), 0))
    core = np.abs(u) / .56 + np.abs(v) / .13
    heat = np.maximum(heat, np.where(core < 1, 1.05 - .4 * core, 0))
    heat = np.maximum(heat, np.where(np.hypot(u, v) < .17, 1, 0))
    return paint(np.maximum(heat, blur(heat, 3.2) * .55), VIOLET, 9)


# ---------------------------------------------------------------- what is drawn in

def kosa_cien(phase):
    """Shadows on the floor in front of the player, on their way to them: long tongues with a light at the tip."""
    n = 160
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v))
    out = np.zeros((n, n, 4))
    heat, dark = np.zeros((n, n)), np.zeros((n, n))
    rng = np.random.default_rng(31)
    count = 21
    for k in range(count):
        middle = -88 + 176 * (k + .5) / count + rng.uniform(-3, 3)
        at = (rng.random() - phase) % 1  # the tip runs in from the rim
        tip, long = .16 + .8 * at, rng.uniform(.5, .8)
        s = (r - tip) / long
        wide = np.where((s > 0) & (s < 1), np.sin(np.clip(s, 0, 1) ** .5 * math.pi) ** .8, 0) * rng.uniform(.045, .075)
        off = np.abs(np.radians(a - middle - 7 * np.sin(6 * r + k))) * r
        there = (off < wide) & (r < .985)
        shown = min(1, at * 5, (1 - at) * 6)
        dark = np.maximum(dark, np.where(there, shown, 0))
        heat = np.maximum(heat, np.where(there, np.clip(1.1 - s * 3.2, 0, 1) * shown, 0))
        heat = np.maximum(heat, np.where(there & (off > wide * .62), .42 * shown, 0))
    out = over(tone(dark, DEEP, .86), out)
    return over(paint(heat, VIOLET, 8), out)


def kosa_obrecz():
    """A ring that runs together: eight small sickles hooked inwards on a thin line of light."""
    n = 192
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v)) % 360
    line = np.where(np.abs(r - .955) < .012, .95, 0)
    line = np.maximum(line, np.where(np.abs(r - .9) < .006, .55, 0))
    t = (a % 45) / 45
    body = np.where(t < .82, np.sin(np.clip(t / .82, 0, 1) ** .55 * math.pi) ** .8, 0) * .15
    mid = .93 - .2 * np.clip(t / .82, 0, 1) ** 1.8
    outer, inner = mid + body * .35, mid - body * .65
    there = (body > 0) & (r < outer) & (r > inner)
    out = cut_out(night(n, n, 0, 17), there)
    heat = np.where(there, np.maximum(rim(r - inner, 1.05, .03), rim(outer - r, .6, .014)), 0)
    return over(paint(np.maximum(heat, np.where(there, 0, line)), VIOLET, 9), out)


def kosa_wciaganie(phase):
    """The floor under the black hole: arms of light that turn and sink into it."""
    n = 160
    u, v = plane(n, n)
    r, a = np.maximum(np.hypot(u, v), 1e-3), np.arctan2(u, -v)
    way = a / (2 * math.pi) * 5 + 1.55 * np.log(r) * 1.35 + phase
    arm = np.abs((way % 1) - .5) * 2
    grain = fbm((n, n), (6, 6), 41)
    there = r < .97
    dark = np.where(there, soft(.97 - r, 0, .3) * (.45 + .45 * (arm < .55)), 0) * np.where(r > .5, 1, 1.1)
    out = tone(np.clip(dark, 0, .92), DEEP)
    heat = np.where(there, soft(1 - arm, .62, 1) * soft(.97 - r, 0, .22) * (.5 + .7 * grain), 0)
    heat = np.maximum(heat, np.where(np.abs(r - .2) < .02, .9, 0))
    return over(paint(heat, VIOLET, 8), out)


def kosa_dziura(phase):
    """The hole itself, from any side: black, a thin burning rim, and light that is bent around it."""
    n = 96
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.arctan2(u, -v) / (2 * math.pi)
    out = tone((r < .56).astype(float), (4, 2, 12))
    heat = np.where(np.abs(r - .57) < .045, 1.05 - np.abs(r - .57) * 9, 0)
    for k, (turns, reach) in enumerate(((3, .98), (2, .86))):
        way = (a * turns + (1.6 - k * .5) * r + phase * (1 if k == 0 else -1) * (1 if k == 0 else 1)) % 1
        arm = np.where((r > .6) & (r < reach), soft(way, .35, 1) * soft(reach - r, 0, .3) * (.95 - .25 * k), 0)
        heat = np.maximum(heat, arm)
    return over(paint(heat, VIOLET, 9), out)


def eye(n, size, awake):
    """The eye on the scythe, looking: `awake` 1 is wide open, 0 is a line of light between two lids."""
    u, v = plane(n, n)
    u, v = u / size, v / size
    px = 2 / n / size
    lid = (.03 + .5 * awake) * np.clip(1 - np.abs(u) ** 1.7, 0, 1) ** .9
    inside = np.abs(v) < lid
    out = np.zeros((n, n, 4))
    if awake > .1:
        r = np.hypot(u, v)
        out = tone(inside, (240, 214, 255))
        iris = np.where(inside & (r < .43), np.clip(1.05 - r / .43 * .75 + .16 * np.sin(np.arctan2(v, u) * 18), 0, 1), 0)
        out = over(paint(iris, PINK, 7), out)
        out = over(tone(inside & (r > .39) & (r < .45), (96, 14, 92)), out)
        out = over(tone(inside & (np.abs(u) / .085 + np.abs(v) / .42 < 1), (12, 4, 26)), out)
        out = over(tone(inside & (np.hypot(u + .13, v + .15) < .065), (255, 255, 255)), out)
    else:
        out = tone(inside, (255, 120, 224))
    edge = np.abs(np.abs(v) - lid)
    return over(tone((edge < 2.2 * px) & (np.abs(u) < .99), (214, 150, 255)), out)


def watching(awake):
    def draw(phase):
        return over(eye(96, .53, awake), kosa_dziura(phase))
    return draw


def kosa_dusza(phase):
    """The small light that leaves an enemy: a bright drop with a tail that flickers behind it."""
    n = 48
    u, v = plane(n, n)
    way = .16 * np.sin(4.2 * v + 2 * math.pi * phase) * np.clip(v + .35, 0, 1)
    x = np.abs(u - way)
    wide = np.where(v < -.2, np.sqrt(np.clip(.34 ** 2 - (v + .2) ** 2, 0, 1)), .34 * np.clip(1 - (v + .2) / 1.12, 0, 1) ** 1.25)
    heat = np.where(x < wide, .42 + .63 * np.clip(1 - x / np.maximum(wide, 1e-6), 0, 1), 0)
    heat = np.where(v > .1, heat * np.clip(1.25 - v, 0, 1), heat)
    glow = blur(heat, 3.5) * .55
    out = paint(np.maximum(heat, glow), VIOLET, 9)
    return over(tone(np.hypot(u - way, v + .22) < .13, (255, 255, 255)), out)


def kosa_pyl(phase):
    """Dust on its way into the dark."""
    n = 48
    rng = np.random.default_rng(51)
    u, v = plane(n, n)
    heat = np.zeros((n, n))
    for k in range(15):
        x, y, size = rng.uniform(-.85, .85), rng.uniform(-.85, .85), rng.uniform(.035, .085)
        lit = .5 + .5 * math.sin(2 * math.pi * (phase + rng.random()))
        turn = rng.uniform(0, math.pi)
        a, b = (u - x) * math.cos(turn) + (v - y) * math.sin(turn), -(u - x) * math.sin(turn) + (v - y) * math.cos(turn)
        heat = np.maximum(heat, np.where(np.abs(a) / (size * 1.9) + np.abs(b) / size < 1, .5 + .5 * lit, 0))
    return paint(heat, VIOLET, 7)


def kosa_nitka(phase):
    """A thread of stolen strength; it runs to the top of the picture, where the player is."""
    w, h = 32, 64
    u, v = plane(w, h)
    heat = np.zeros((h, w))
    for k, (deep, loud) in enumerate(((.42, 1.0), (.42, .8), (.2, .6))):
        x = deep * np.sin(2 * math.pi * (v / 2 * 2 + phase + k * .5))
        heat = np.maximum(heat, np.where(np.abs(u - x) < .17 - .03 * k, loud, 0))
    beads = ((v / 2 + phase) * 4) % 1
    heat = np.maximum(heat, np.where(np.hypot(u, (beads - .5) * 1.1) < .34, 1, 0))
    return paint(np.maximum(heat, blur(heat, 1.6) * .5), VIOLET, 8)


# ---------------------------------------------------------------- what is cut open

def torn(length, seed, rough):
    """An edge like torn cloth that repeats after `length` pixels."""
    rng = np.random.default_rng(seed)
    out = np.zeros(length)
    for waves in (2, 3, 5, 9, 14):
        out += np.sin(2 * math.pi * (np.arange(length) / length * waves + rng.random())) / waves ** .55
    out = out / np.abs(out).max()
    return np.round(out * rough * 4) / 4


def slit(w, h, half, phase, seed, rough=2.2, drift=1.0):
    """An opening `half` pixels wide to both sides (an array over the height), with the night in it."""
    x = np.arange(w) + .5 - w / 2
    left, right = half + torn(h, seed, rough), half + torn(h, seed + 3, rough)
    side = np.where(x[None, :] < 0, left[:, None], right[:, None]) - np.abs(x)[None, :]
    there = (side > 0) & (half[:, None] > .4)
    out = cut_out(night(w, h, phase, seed, 1.0, drift), there)
    heat = np.where(there, np.clip(1.1 - side / 3.4, 0, 1), np.where(half[:, None] > .4, np.clip(.62 + side / 5.5, 0, 1) * .75, 0))
    return over(paint(heat, VIOLET, 9), out)


def kosa_rysa(phase):
    """A stretch of the crack the thrown scythe leaves in the floor; the next one fits to it."""
    w, h = 48, 64
    return slit(w, h, 13 + torn(h, 61, 2.5), phase, 62, 2.0, 0)


def kosa_szrama(phase):
    """A single long cut in the floor, closed at both ends."""
    w, h = 48, 208
    t = np.linspace(-1, 1, h)
    return slit(w, h, 15.5 * np.clip(1 - np.abs(t) ** 2.4, 0, 1) ** .8 + torn(h, 71, 1.4) * (1 - np.abs(t)), phase, 72, 1.6, 0)


def kosa_szczelina(phase):
    """The rift: as tall as a house, torn edges, and stars that fall upwards behind it."""
    w, h = 80, 208
    t = np.linspace(-1, 1, h)
    half = 27 * np.clip(1 - np.abs(t) ** 1.9, 0, 1) ** .9
    return slit(w, h, half, phase, 82, 3.4, -1.0)


def kosa_glebia(phase):
    """The dark under the rift: a pool with a torn edge."""
    n = 160
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.arctan2(u, -v)
    edge = .84 + .05 * np.sin(5 * a + 1) + .04 * np.sin(9 * a + 2.2) + .025 * np.sin(17 * a)
    there = r < edge
    out = cut_out(night(n, n, phase, 91, 1.1), there)
    heat = np.where(there, rim(edge - r, 1.0, .05), np.clip(1 - (r - edge) / .1, 0, 1) * .5)
    return over(paint(heat, VIOLET, 9), out)


# ---------------------------------------------------------------- the scythe, awake

def kosa_widmo(phase):
    """The blade grown long: a sickle of night around the one of metal (in the plane of the weapon, 40 x 40 pixels)."""
    n = 80
    u, v = plane(n, n)
    r, a = np.hypot(u, v), np.degrees(np.arctan2(u, -v))  # 0 at the top, to the right
    t = np.clip((a + 20) / 196, 0, 1)
    body = np.where((a > -20) & (a < 176), np.sin(np.clip(t, 0, 1) ** .62 * math.pi) ** .7, 0) * .5
    outer, inner = .96 - .12 * t ** 3, .96 - .12 * t ** 3 - body
    there = (body > 0) & (r < outer) & (r > inner)
    out = cut_out(night(n, n, phase, 97, 1.3), there)
    out[..., 3] *= .8
    heat = np.where(there, np.maximum(rim(r - inner, 1.05, np.maximum(body * .26, .04)), rim(outer - r, .66, .045)), 0)
    return over(paint(heat, VIOLET, 9), out)


def looks():
    """The awake scythe: its blade is at (14, 28) of the sprite with a radius of 16, which is (6, 12) of the model."""
    x, y, half = 6, 12, 19.9
    around = [sheet_of("o", "z", x - half, x + half, y - half, y + half, at=z, uv=(0, 0, 16, 16)) for z in (7.4, 8.6)]
    # Thrown, it lies flat and turns around a point below its blade: (18.5, 29) of the sprite.
    thrown = {"fixed": {"rotation": [-90, 0, 0], "translation": [-2.5, 0, 5]}}
    return {"reka_noctis_otchlan": ({"o": "kosa_widmo"}, around), "reka_noctis_lot": ({"o": "kosa_widmo"}, around, thrown)}


def models():
    made = {}
    for name in ("kosa_cien", "kosa_obrecz", "kosa_wciaganie", "kosa_glebia"):
        made[name] = ({"t": name}, flat("t"))
    for name in ("kosa_sierp", "kosa_kleszcz", "kosa_smuga", "kosa_wir"):
        made[name] = ({"t": name}, swath("t"))
    # The other jaw is the same picture in a mirror.
    made["kosa_kleszcz_l"] = ({"t": "kosa_kleszcz"}, [sheet_of("t", "y", 0, 16, 0, 16, at=7.8, uv=(16, 0, 0, 16)), sheet_of("t", "y", .3, 15.7, .3, 15.7, at=8.3, uv=(16, 0, 0, 16))])
    for name in ("kosa_blysk", "kosa_dziura", "kosa_oko_0", "kosa_oko_1", "kosa_oko_2", "kosa_dusza", "kosa_pyl"):
        made[name] = ({"t": name}, shining("t"), UPRIGHT)
    sheets, turned = alongside("t")
    made["kosa_wahadlo"] = ({"t": "kosa_wahadlo"}, sheets, turned)
    made["kosa_rysa"] = ({"t": "kosa_rysa"}, [sheet_of("t", "y", 2, 14, 0, 16)])
    made["kosa_szrama"] = ({"t": "kosa_szrama"}, flat("t"))
    made["kosa_szczelina"] = ({"t": "kosa_szczelina"}, standing("t", 8 - 16 * 80 / 208 / 2, 8 + 16 * 80 / 208 / 2, 8, 24, (0, 0, 16, 16), (16, 16, 0, 0)), UPRIGHT)
    # The thread is one block long and lies along its way, on two sheets that cross.
    made["kosa_nitka"] = ({"t": "kosa_nitka"}, crossed("t", .5))
    return made


PICTURES = {
    "kosa_sierp": (kosa_sierp, 2, 2), "kosa_kleszcz": (kosa_kleszcz, 2, 2), "kosa_smuga": (kosa_smuga, 1, 1), "kosa_wir": (kosa_wir, 3, 1), "kosa_wahadlo": (kosa_wahadlo, 2, 2),
    "kosa_blysk": (kosa_blysk, 1, 1), "kosa_cien": (kosa_cien, 6, 1), "kosa_obrecz": (kosa_obrecz, 1, 1), "kosa_wciaganie": (kosa_wciaganie, 6, 1), "kosa_dziura": (kosa_dziura, 6, 1),
    "kosa_oko_0": (watching(0), 6, 1), "kosa_oko_1": (watching(.45), 6, 1), "kosa_oko_2": (watching(1), 6, 1), "kosa_dusza": (kosa_dusza, 4, 2), "kosa_pyl": (kosa_pyl, 3, 2), "kosa_nitka": (kosa_nitka, 4, 1), "kosa_rysa": (kosa_rysa, 2, 3),
    "kosa_szrama": (kosa_szrama, 2, 3), "kosa_szczelina": (kosa_szczelina, 6, 2), "kosa_glebia": (kosa_glebia, 3, 3), "kosa_widmo": (kosa_widmo, 3, 2),
}
