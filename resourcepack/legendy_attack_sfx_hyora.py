"""HYORA, the Frozen Katana: thin cold steel, ice that creaks as it grows and glass that comes down in splinters.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

import legendy_sfx as sfx
from legendy_attack_sfx import at_peak, dull, eq, even, flip, piece, rise, slash, soft, stack, take, thud, tick
from legendy_sfx import SR, band, click, cut, decay, grains, length, noise, pitched, ring, shape, sweep, tail

TAKES = {
    "hyora_ciecie": (0.5, "Thin cold katana slash, high glassy steel swish, single fast swing, close, dry", (0, 1, 2)),
    "hyora_zamarza": (0.7, "Water freezing solid very fast, tight crackling ice forming, close, dry", (0, 1, 2)),
    "hyora_igly": (0.9, "Frost needles racing across a stone floor, quick crunchy ice crackle moving away, close", (0, 1)),
    "hyora_odlamki": (0.9, "Small ice shards and icicles falling and tinkling on a stone floor, delicate, close, dry", (0, 1, 2)),
    "hyora_szklo": (0.9, "Thick pane of ice smashed, sharp glassy shatter, close, dry", (0, 1, 2)),
    "hyora_bryla": (0.9, "Huge block of ice rising out of the ground, grinding and creaking ice growing fast, close", (0, 1)),
    "hyora_przeciecie": (0.7, "Katana cutting cleanly through a big block of ice, one crisp slice with a ringing crack", (0, 1)),
    "hyora_fala": (1.6, "Ice wave racing forward over the ground, loud cracking and creaking ice running away into the distance", (0, 1)),
    "hyora_kolec": (0.7, "One large ice spike bursting out of the ground, hard icy crunch, close, dry", (0, 1, 2)),
    "hyora_wiatr": (2.0, "Freezing arctic wind gust sweeping in, cold whistling, light snow, no music", (0, 1)),
    "hyora_lod": (1.6, "Frozen lake groaning, deep creaking ice singing with eerie high pings", (0, 1)),
    "hyora_rozpad": (2.6, "Enormous ice palace shattering all at once, giant glass explosion and thousands of falling shards", (0, 1, 2)),
    "hyora_trafienie": (0.5, "Blade hitting a body covered with ice, crisp icy crunch, very short, close, dry", (0, 1, 2)),
}

STEEL = ((150, -30), (600, -8), (1500, 0), (4000, 1), (8000, -5), (13000, -18))
ICE = ((60, -20), (160, -4), (500, 3), (1500, 4), (3500, 0), (7000, -7), (13000, -18))  # thick ice, with little hiss on top
SHARDS = ((200, -24), (700, -6), (1800, 2), (4000, 0), (8000, -6), (14000, -16))


def edge(i, peak, pitch=1.0):
    """Cold steel: one of Fiq's sword recordings, played high, with a thin swish over it."""
    steel = at_peak(eq(pitched(slash(i % 3, 0.15), 1.32 * pitch), *STEEL), peak)
    swish = at_peak(eq(pitched(take("hyora_ciecie", i % 2), pitch), (200, -14), (700, 0), (2500, 2), (8000, -4)), peak)
    return stack((steel, 0, 0), (swish, 0, -3))


def pings(seconds, count, low=1700, bunch=1.6, time=0.045):
    """Splinters that ring: glassy notes whose partials do not fit each other."""
    def one(_):
        f = low * sfx.rng.uniform(1, 2.8)
        return ring(0.24, [(f, 1), (f * 2.76, 0.45), (f * 5.4, 0.15)], time * sfx.rng.uniform(0.6, 1.8)) * sfx.rng.uniform(0.25, 1)
    return grains(seconds, count, one, bunch)


def setting(seconds, count, bunch=1.0, lo=700, hi=5200):
    """Ice that sets: many small dry cracks, no two of them alike."""
    return grains(seconds, count, lambda _: click(lo, hi, sfx.rng.uniform(0.0015, 0.006)) * sfx.rng.uniform(0.2, 1), bunch)


def freeze(k, seconds):
    """Something wet turns solid: the recording, and cracks that come closer and closer together."""
    return cut(stack((eq(take("hyora_zamarza", k), *ICE), 0, 0), (setting(seconds, int(60 * seconds), 0.8), 0, -5)), seconds, 0.4)


def shards(k, seconds, pitch=1.0):
    """Splinters on a stone floor."""
    fall = eq(pitched(take("hyora_odlamki", k), pitch), *SHARDS)
    return cut(stack((fall, 0, 0), (pings(seconds, int(14 * seconds) + 4), 0, -7)), seconds, 0.5)


def glass(k, seconds=0.5):
    """A thick pane that breaks."""
    pane = eq(piece(take("hyora_szklo", k), (0.02, 0.05, 0)[k], 0.7), *ICE)
    return cut(stack((tick(900, 7000, 0.004), 0, -2), (pane, 0, 0), (setting(seconds, int(50 * seconds), 2.2), 0, -8)), seconds, 0.5)


def hyora_ciecie(i):
    ice = freeze(i, 0.42) * shape(length(0.42), 0.05, 0.36)
    return cut(stack((edge(i, 0.1), 0, 0), (thud(150, 0.024), 0.09, -11), (ice, 0.13, -7), (ring(0.4, [((2093, 2349, 1975)[i], 1), (5770, 0.4)], 0.13), 0.12, -17)), 0.56, 0.4)


def hyora_pekniecie(i):
    """The cut that hung in the air comes down."""
    return cut(stack((glass((1, 2)[i], 0.3), 0, 0), (shards((0, 1)[i], 0.6), 0.03, -2), (thud(170, 0.02), 0, -12)), 0.62, 0.5)


def hyora_szron(i):
    crunch = eq(piece(take("hyora_kolec", (1, 2)[i]), (0.22, 0.24)[i], 0.45), *ICE)
    run = dull(stack((eq(take("hyora_igly", i), (150, -14), (400, 0), (2000, 2), (6000, -5), (12000, -16)), 0, 0), (setting(0.8, 60, 1.3), 0, -3)), 13000, 1500, 0.8)
    return cut(stack((edge(1 + i, 0.1, 0.92), 0, -2), (crunch, 0.09, 0), (thud((118, 108)[i], 0.035), 0.1, -4), (run, 0.1, -2), (pings(0.7, 9), 0.14, -14)), 0.9, 0.5)


def hyora_krzyz(i):
    cross = stack((edge(0, 0.05, 1.08), 0, -1), (edge(2, 0.15, 0.92), 0, 0))
    smash = stack((glass(0, 0.6), 0, 0), (glass(1, 0.5), 0.015, -3), (glass(2, 0.5), 0.03, -4), (thud(96, 0.05), 0, -2))
    return cut(stack((cross, 0, -1), (smash, 0.14, 0), (shards((2, 0)[i], 0.7, (1, 0.9)[i]), 0.2, -4)), 0.95, 0.5)


def hyora_trafienie(i):
    body = eq(piece(take("hyora_trafienie", (1, 0, 1)[i]), (0.01, 0.06, 0.08)[i], 0.3), (60, -16), (150, -2), (500, 3), (2500, 1), (8000, -8))
    crunch = eq(piece(take("hyora_kolec", (0, 1, 2)[i]), (0.11, 0.24, 0.25)[i], 0.32), *ICE)
    return cut(stack((tick(900, 7500, 0.003), 0, -1), (body, 0, 0), (crunch, 0.004, -2), (thud((126, 112, 138)[i], 0.034), 0, -2), (setting(0.16, 12, 1.8), 0.01, -8),
                     (pings(0.22, 4, 2300), 0.02, -14)), 0.3, 0.5)


def hyora_bryla(i):
    """A block of ice grows out of the floor while the blade is drawn back."""
    grow = eq(take("hyora_bryla", 1), (50, -16), (120, 0), (500, 4), (2000, 3), (8000, -6))
    push = rise(band(noise(0.55), 60, 240), 0.3, 0.12, 1.2)
    return cut(stack((rise(even(grow), 0.3, 0.2, 0.9), 0, 0), (push, 0, -4), (setting(0.5, 46, 0.7, 400, 4200), 0, -4), (eq(pitched(take("hyora_bryla", 0), 1.3), *ICE), 0.02, -6)), 0.5, 0.35)


def hyora_przeciecie(i):
    """One clean cut, a moment in which nothing happens, and the upper half slides down."""
    slice_ = eq(take("hyora_przeciecie", 0), (150, -18), (500, 0), (2500, 2), (9000, -4))[: length(0.16)]
    sing = ring(0.9, [(1661, 1), (2637, 0.6), (4186, 0.35), (6644, 0.2)], 0.4)
    slide = rise(band(noise(0.3), 260, 1500), 0.22, 0.05, 1.3)
    fall = stack((thud(74, 0.09), 0, 0), (glass(0, 0.6), 0, 0), (glass(2, 0.6), 0.04, -2), (eq(take("hyora_bryla", 0), *ICE)[: length(0.6)], 0, -4), (shards(2, 0.9, 0.86), 0.08, -5))
    return cut(stack((edge(2, 0.1, 0.84), 0, 1), (slice_, 0.08, 0), (thud(132, 0.03), 0.1, -7), (sing, 0.1, -13), (slide, 0.24, -13), (fall, 0.44, 0)), 1.45, 0.45)


def hyora_fala(i):
    """The floor freezes and stands up, further and further away."""
    run = eq(take("hyora_fala", 0), *ICE)
    other = eq(take("hyora_fala", 1), *ICE)[length(0.18):]
    burst = eq(take("hyora_kolec", 1), *ICE)[length(0.16):]
    low = sweep(noise(1.3), 150, 620, 0.6) * shape(length(1.3), 0.05, 1.2)
    away = stack((run, 0, 0), (other, 0, -2), (setting(1.3, 95, 1.4, 500, 4600), 0, -4), (low, 0, -5), (burst, 0, -3))
    return cut(stack((edge(0, 0.1, 0.88), 0, -1), (thud(88, 0.06), 0.1, -2), (dull(away, 15000, 900, 0.9), 0.08, 0), (pings(1.0, 16, 1500), 0.2, -15)), 1.4, 0.5)


def hyora_kolec(i):
    """A row of spikes bursts out of the floor."""
    spike = eq(piece(take("hyora_kolec", (1, 2, 0)[i]), (0.245, 0.25, 0.115)[i], 0.6), *ICE)
    tear = eq(take("hyora_bryla", i % 2), (50, -14), (120, 0), (500, 3), (2500, 0), (8000, -10))[: length(0.34)]
    return cut(stack((tick(500, 5200, 0.006), 0, -1), (thud((92, 84, 100)[i], 0.06), 0, 0), (spike, 0, 0), (tear * decay(len(tear), 0.12), 0, -2), (setting(0.4, 26, 1.8), 0, -6),
                     (pings(0.5, 8, 1500), 0.06, -13)), 0.6, 0.5)


def hyora_wiatr(i):
    """Winter comes in with the wind-up of the ultimate and is gone before the ice breaks: that silence belongs to it."""
    gust = eq(take("hyora_wiatr", 0), (200, -8), (500, 3), (1200, 4), (3500, -3), (8000, -14))[length(0.25):]
    whistle = band(noise(1.3), 1150, 1420) * (0.6 + 0.4 * np.sin(2 * np.pi * np.cumsum(np.linspace(2.2, 4.2, length(1.3))) / SR))
    low = sweep(noise(1.3), 130, 420, 0.7) * shape(length(1.3), 0.5, 0.7)
    blow = stack((gust[: length(1.3)], 0, 0), (whistle * shape(length(1.3), 0.45, 0.8), 0, -9), (low, 0, -2))
    return cut(blow * shape(len(blow), 0.42, 0.62, 0.1, 1.3), 1.15, 0.4)


def hyora_lustro(i):
    """The floor turns into a mirror: one crack that runs through all of it, and a long groan of the ice."""
    groan = eq(pitched(take("hyora_lod", 0), 0.55), (60, -10), (140, 0), (600, 5), (2500, 0), (7000, -12))[length(0.2):]
    run = [(eq(piece(take("hyora_igly", 1), 0, 0.5), *ICE), 0.02, -2), (freeze(0, 0.6), 0, -1), (freeze(2, 0.6), 0.12, -3)]
    bow = soft(ring(0.7, [(311, 1), (466, 0.7), (740, 0.5), (1245, 0.3)], 0.3), 0.004, 0.2)  # a sheet of ice that was struck
    return cut(stack((tick(400, 4200, 0.008), 0, 0), (thud(62, 0.11), 0, 1), (glass(0, 0.4), 0, -2), *run, (groan, 0.04, -5), (bow, 0, -9)), 0.72, 0.5)


def hyora_rozpad(i):
    """All of it breaks at once."""
    burst = eq(take("hyora_rozpad", 1), (40, -16), (90, -4), (300, 2), (1500, 5), (5000, 2), (12000, -10))
    deep = eq(take("hyora_rozpad", 0), (40, -14), (90, -2), (300, 2), (1500, 3), (5000, 0), (12000, -14))
    first = stack((tick(300, 6000, 0.012), 0, 1), (thud(48, 0.2), 0, 1), (thud(82, 0.09), 0.01, 0), (glass(0, 0.6), 0, 0), (glass(1, 0.5), 0.02, -2), (glass(2, 0.6), 0.03, -1))
    rain = stack((shards(0, 0.9), 0, 0), (shards(1, 0.9, 0.9), 0.24, 0), (shards(2, 0.9, 1.1), 0.5, -1), (pings(1.8, 60, 1500, 1.2, 0.07), 0, -3))
    back = rise(flip(eq(piece(take("hyora_szklo", 1), 0, 0.3), *SHARDS)), 0.1, 0.02, 2)
    return cut(tail(stack((back, 0, -12), (first, 0.1, 0), (burst, 0.1, 0), (deep, 0.1, -2), (rain, 0.35, -7)), 0.5, 0.14), 2.5, 0.55)


SWINGS = {"hyora_ciecie": 0.1, "hyora_szron": 0.1, "hyora_krzyz": 0.15, "hyora_bryla": 0.3, "hyora_przeciecie": 0.1, "hyora_fala": 0.12, "hyora_rozpad": 0.11}
FILES = {hyora_ciecie: 3, hyora_pekniecie: 2, hyora_szron: 2, hyora_krzyz: 2, hyora_trafienie: 3, hyora_bryla: 1, hyora_przeciecie: 1, hyora_fala: 1, hyora_kolec: 3,
         hyora_wiatr: 1, hyora_lustro: 1, hyora_rozpad: 1}
