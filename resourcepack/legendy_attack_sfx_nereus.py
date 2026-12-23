"""NEREUS, the Trident of the Ocean: water with weight in it, and steel that rings as if it hung under the surface.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

import legendy_sfx as sfx
from legendy_attack_sfx import at_peak, bend, drive, dull, eq, even, flip, piece, rise, stack, take, thud, tick
from legendy_sfx import SR, band, cut, decay, length, noise, pitched, ring, shape, sweep, tail, tone

TAKES = {
    "nereus_strumien": (0.6, "Short powerful water jet spray burst, close, dry", (0, 1, 2)),
    "nereus_metal": (0.6, "Metal spear tip struck under water, muffled ringing clang with bubbles", (0, 1)),
    "nereus_plask": (0.5, "Wet slap of water hitting a body, short heavy splat, close, dry", (0, 1, 2)),
    "nereus_chlust": (1.1, "Big bucket of water thrown across a stone floor, heavy splash, close", (0, 1, 2)),
    "nereus_wir": (1.4, "Fast whirlpool spinning, gurgling and rushing water, close", (1,)),
    "nereus_bable": (0.9, "Strong bubbles boiling up through water, gurgling, close", (0, 1)),
    "nereus_gejzer": (1.2, "Geyser erupting, sudden powerful column of water shooting up and splashing back down", (0, 1, 2)),
    "nereus_rzut": (0.8, "Heavy spear thrown hard, whoosh with water spray trailing behind it", (0, 1)),
    "nereus_lina": (0.7, "Thick wet rope pulled tight suddenly, creak and snap, close, dry", (0, 1)),
    "nereus_przyplyw": (2.2, "Ocean wave washing over a stone beach and then pulling back with foam hiss, close", (0, 1)),
    "nereus_huk": (1.6, "Huge tidal wave approaching, deep rumbling roar of water growing louder and louder", (0, 1)),
    "nereus_wieloryb": (2.4, "Humpback whale song, one long mournful call underwater", (0, 1, 2)),
    "nereus_fala": (1.8, "Massive ocean wave crashing down, enormous heavy splash", (0, 1, 2)),
    "nereus_piana": (1.8, "Sea foam fizzing and small streams of water draining away over stones", (0,)),
}

WATER = ((50, -20), (120, -6), (300, 1), (900, 4), (3000, 0), (7000, -7), (13000, -18))  # thick water: little hiss on top


def deep(freq, seconds, time):
    """Steel under water: the note bends a little and the high partials are gone at once."""
    n = length(seconds)
    t = np.arange(n) / SR
    bend_ = 1 + 0.02 * np.exp(-t / 0.05) + 0.006 * np.sin(2 * np.pi * 5.5 * t)
    return sum(level * tone(freq * ratio * bend_) * np.exp(-t / (time / (1 + 1.3 * k))) for k, (ratio, level) in
               enumerate(((1, 1), (1.51, 0.6), (2.27, 0.35), (3.1, 0.2))))


def drops(seconds, count, bunch=1.4):
    """Single drops: each one a tiny note that jumps up."""
    out, rng = np.zeros(length(seconds)), sfx.rng
    for _ in range(count):
        size = rng.uniform(0.012, 0.03)
        freq = rng.uniform(900, 2600)
        drop = tone(np.geomspace(freq, freq * rng.uniform(1.3, 1.9), length(size))) * decay(length(size), size / 3)
        at = int(rng.random() ** bunch * (len(out) - len(drop)))
        out[at:at + len(drop)] += drop * rng.uniform(0.2, 1)
    return out


def jet(k, seconds, pitch=1.0):
    """A stream under pressure."""
    return eq(pitched(take("nereus_strumien", k), pitch), (150, -14), (500, 0), (1500, 3), (4000, -1), (8000, -10), (13000, -20))[: length(seconds)]


def splash(k, seconds=1.0):
    return eq(take("nereus_chlust", k), *WATER)[: length(seconds)]


def nereus_strumienie(i):
    streams = [(jet((i + k) % 3, 0.26, 0.92 + 0.1 * k) * shape(length(0.26), 0.015, 0.22), 0.028 * k, -1 - 0.5 * k) for k in range(3)]
    metal = eq(take("nereus_metal", i % 2), (80, -14), (200, 0), (900, 4))
    return cut(stack((tick(500, 4000, 0.004), 0, -4), *streams, (metal, 0, -3), (deep((523, 494, 587)[i], 0.5, 0.14), 0, -9), (thud(104, 0.04), 0, -3),
                     (splash(i, 0.4), 0.03, -4), (drops(0.4, 9), 0.08, -13)), 0.5, 0.5)


def nereus_trafienie(i):
    slap = eq(take("nereus_plask", (0, 1, 0)[i]), (50, -20), (120, -5), (400, 4), (1500, 6), (6000, -2))
    wet = band(noise(0.16), 500, 3600) * decay(length(0.16), 0.03)
    return cut(stack((tick(500, 4200, 0.004), 0, -2), (pitched(slap, (1, 1, 1.12)[i]), 0, 0), (wet, 0, -3), (thud((98, 88, 108)[i], 0.045), 0, -1),
                     (deep((784, 698, 880)[i], 0.25, 0.07), 0, -12), (drops(0.3, 7), 0.03, -10)), 0.34, 0.5)


def nereus_chlust(i):
    swing = at_peak(sweep(noise(0.34), 240, 900, 0.55, 0.7) * shape(length(0.34), 0.12, 0.2), 0.12)
    sheet = splash((0, 2)[i], 0.9)
    return cut(stack((swing, 0, -2), (eq(pitched(take("nereus_rzut", 1), 1.2), *WATER), 0, -4), (sheet, 0.1, 0), (jet(1, 0.3) * shape(length(0.3), 0.05, 0.24), 0.06, -7),
                     (thud(82, 0.06), 0.11, -3), (drops(0.7, 22, 1.0), 0.25, -13)), 0.95, 0.5)


def nereus_wir(i):
    n = length(1.15)
    t = np.arange(n) / SR
    turn = 0.6 + 0.4 * np.sin(2 * np.pi * np.cumsum(np.interp(t, (0, 1.15), (4.5, 8))) / SR)
    rush = eq(take("nereus_wir", 1), *WATER)[:n]
    roll = sweep(noise(1.15), 280, 760, 0.5) * turn
    gurgle = eq(np.concatenate([take("nereus_bable", 0)[: length(0.75)], take("nereus_bable", 1)[: length(0.6)]]), (150, -10), (400, 0), (2500, 0))[:n]
    return cut(stack((rush * turn[: len(rush)], 0, 0), (roll, 0, -2), (gurgle, 0, -4), (splash(1, 0.5), 0, -4), (thud(76, 0.08), 0, -2),
                     (drops(1.0, 26, 0.9), 0.1, -13)), 1.12, 0.45)


def nereus_bable(i):
    boil = np.concatenate([pitched(take("nereus_bable", 1)[: length(0.6)], 1.25), pitched(take("nereus_bable", 0)[: length(0.6)], 1.7)])
    press = rise(band(noise(0.6), 60, 320), 0.4, 0.1, 1.6)
    return cut(stack((rise(even(eq(boil, (120, -8), (300, 0), (2500, 2))), 0.4, 0.12, 1.8), 0, 0), (press, 0, -3), (rise(drops(0.5, 26, 0.6), 0.4, 0.1), 0, -8)), 0.5, 0.2)


def nereus_gejzer(i):
    column = eq(take("nereus_gejzer", i), *WATER)
    shoot = sweep(noise(0.5), 260, 1500, 0.5, 0.45) * shape(length(0.5), 0.02, 0.42)
    blow = stack((tick(300, 3600, 0.007), 0, -1), (thud((72, 66, 78)[i], 0.09), 0, 1), (column, 0, 0), (shoot, 0, -1), (jet(i, 0.42) * shape(length(0.42), 0.01, 0.38), 0, -5),
                 (splash((2, 0, 1)[i], 0.7), 0.22, -6), (drops(0.7, 20, 0.9), 0.25, -13))
    return cut(blow, 1.0, 0.5)


def nereus_rzut(i):
    throw = eq(take("nereus_rzut", 1), *WATER)
    fly = sweep(noise(0.6), 1300, 330, 0.5, 0.5) * shape(length(0.6), 0.04, 0.5)
    rope = eq(piece(take("nereus_lina", 1), 0.0, 0.34), (200, -16), (600, 0), (2500, 0), (7000, -10))
    taut = drive(tone(np.geomspace(150, 235, length(0.34))) * shape(length(0.34), 0.2, 0.12), 2.4)
    blow = stack((thud(96, 0.05), 0, -2), (throw, 0, -1), (fly, 0, 0), (jet(0, 0.3), 0, -5), (deep(440, 0.5, 0.16), 0, -10))
    return cut(stack((dull(blow, 14000, 1600), 0, 0), (rope, 0.2, -12), (taut, 0.22, -15), (drops(0.5, 12), 0.1, -13)), 0.75, 0.5)


def nereus_powrot(i):
    come = rise(flip(eq(piece(take("nereus_chlust", 0), 0, 0.4), *WATER)), 0.2, 0.1, 1.2)
    catch = stack((tick(700, 6000, 0.003), 0, 0), (deep(587, 0.5, 0.2), 0, -3), (ring(0.4, [(1175, 1), (1760, 0.6), (2637, 0.3)], 0.12), 0, -8), (thud(108, 0.04), 0, -1))
    return cut(stack((come, 0, 0), (catch, 0.2, 1), (splash(2, 0.55), 0.2, -2), (drops(0.4, 10), 0.28, -12)), 0.8, 0.5)


def nereus_przyplyw(i):
    come = eq(take("nereus_przyplyw", 1), *WATER)[length(0.35):]
    front = splash(1, 0.8)
    back = eq(flip(piece(take("nereus_przyplyw", 0), 0.3, 1.3)), *WATER)
    foam = eq(take("nereus_piana", 0), (300, -14), (900, 0), (4000, -6), (9000, -18))[: length(1.0)]
    return cut(stack((front, 0, 0), (thud(66, 0.12), 0, -1), (come, 0, -1), (splash(0, 0.8), 0.2, -2), (thud(72, 0.1), 0.2, -3), (rise(back, 0.6, 0.6, 0.8), 0.85, -7),
                     (foam * shape(len(foam), 0.3, 0.6), 0.9, -11), (drops(1.4, 26, 0.8), 0.3, -15)), 1.95, 0.4)


def nereus_huk(i):
    come = np.concatenate([eq(take("nereus_huk", 0), *WATER)[: length(0.8)], np.zeros(length(0.5))])
    wall = eq(take("nereus_huk", 1), *WATER)
    water = rise(sweep(noise(1.2), 170, 950, 0.55, 0.8), 0.85, 0.3, 2.2)
    return cut(stack((rise(even(wall), 0.85, 0.35, 2.4), 0, 0), (rise(even(come), 0.85, 0.3, 2.0), 0, -3), (water, 0, -1), (rise(band(noise(1.2), 45, 150), 0.85, 0.3, 1.4), 0, -4)), 1.2, 0.3)


def nereus_wieloryb(i):
    low = drive(eq(pitched(take("nereus_wieloryb", 0), 1.18), (150, -8), (300, 0), (900, 6), (3000, 6)), 2.2)
    high = drive(eq(bend(take("nereus_wieloryb", 2), 1.9, 1.5), (200, -8), (500, 0), (2000, 5)), 1.8)
    call = stack((low, 0, 0), (high, 0.35, -5))
    return cut(tail(call, 0.6, 0.35), 2.2, 0.45)


def nereus_fala(i):
    wave = eq(take("nereus_fala", i), *WATER)
    other = splash((1, 0, 2)[i], 1.0)
    roll = dull(noise(1.3) * shape(length(1.3), 0.02, 1.2), 5200, 420, 0.7)
    blow = stack((tick(200, 3000, 0.01), 0, -2), (thud((50, 46, 42)[i], 0.24), 0, 2), (thud(62, 0.12), 0.05, -2), (wave, 0, 0), (other, 0, -2), (roll, 0, -3),
                 (drops(1.0, 30, 0.8), 0.3, -15))
    return cut(tail(blow, 0.4, 0.12), 1.5, 0.5)


def nereus_odplyw(i):
    run = eq(flip(piece(take("nereus_przyplyw", 1), 0.4, 1.7)), *WATER)
    foam = eq(take("nereus_piana", 0), (300, -12), (900, 0), (4000, -5), (9000, -16))
    return cut(stack((run * shape(len(run), 0.25, 1.0), 0, 0), (foam * shape(len(foam), 0.4, 1.3), 0.1, -4), (drops(1.6, 34, 0.7), 0.2, -9)), 1.8, 0.5)


SWINGS = {"nereus_chlust": 0.12, "nereus_bable": 0.4, "nereus_powrot": 0.2, "nereus_huk": 0.85}
FILES = {nereus_strumienie: 3, nereus_trafienie: 3, nereus_chlust: 2, nereus_wir: 1, nereus_bable: 1, nereus_gejzer: 3, nereus_rzut: 1,
         nereus_powrot: 1, nereus_przyplyw: 1, nereus_huk: 1, nereus_wieloryb: 1, nereus_fala: 3, nereus_odplyw: 1}
