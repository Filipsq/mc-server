"""KAZEN, the Katana of Wind: thin steel first, and a moment later the air it cut open.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

from legendy_attack_sfx import AIR, at_peak, dull, eq, piece, rise, slash, stack, take, theirs, thud, tick, wander
from legendy_sfx import SR, band, clock, cut, decay, length, noise, pitched, ring, shape, sweep, tone

TAKES = {
    "kazen_swist": (0.5, "Thin razor sharp katana slicing the air very fast, high airy steel swish, single swing, close, dry", (0, 1, 2)),
    "kazen_wiertlo": (0.9, "Wind spinning faster and faster like a small drill of air, rising pitch, ends with a sharp puff, close", (0, 1)),
    "kazen_smiglo": (0.7, "One single heavy propeller blade passing very close by, deep whup of air, dry", (0, 1, 2)),
    "kazen_odlot": (1.6, "Blade of wind launched forward, sharp slice then airy whoosh flying away into the distance", (0, 1)),
    "kazen_doskok": (0.8, "Extremely fast ninja dash, sharp rush of air passing by, close, dry, no voice", (0, 1)),
    "kazen_trzask": (0.7, "Crisp sharp air crack like a whip snap with a thin steel ring, single, dry", (0, 1)),
    "kazen_wycie": (3.0, "Howling tornado wind, strong whistling gusts spinning around, loud, no thunder, no rain", (0, 1)),
    "kazen_opada": (1.8, "Tornado dying down, wind slowing and fading away, dry leaves falling", (0,)),
    "kazen_tnie": (0.5, "Clean katana cut through a rolled straw target, crisp slice, very short, close, dry", (0, 1, 2)),
    "kazen_stal": (0.7, "Katana drawn quickly from its scabbard, thin bright steel ring, close, dry", (0, 1)),
}

STEEL = ((150, -30), (500, -10), (1200, 0), (3000, 0), (7000, -6), (13000, -18))


def swish(i, peak, pitch=1.0):
    """The edge of a katana: one of Fiq's sword recordings, played higher, and the hiss of a cut on top."""
    edge = at_peak(eq(pitched(slash(i, 0.15), 1.24 * pitch), *STEEL), peak)
    hiss = at_peak(eq(pitched(take("kazen_swist", (0, 2, 1)[i]), pitch), *STEEL), peak)
    straw = at_peak(eq(pitched(piece(take("kazen_tnie", i), 0, 0.2), 1.1 * pitch), *STEEL), peak + 0.01)
    return stack((edge, 0, 0), (hiss, 0, -4), (straw, 0, -9))


def gust(seconds, peak, lo=260, hi=1100):
    """Air that rushes out of a cut: it opens quickly and is gone just as fast."""
    out = at_peak(sweep(noise(seconds), lo, hi, 0.6) * shape(length(seconds), peak * 0.7, seconds - peak * 0.7), peak)
    back = at_peak(sweep(noise(seconds), hi, lo * 0.8, 0.5, 0.6) * shape(length(seconds), peak * 0.8, seconds - peak * 0.8), peak + 0.02)
    theirs_ = at_peak(eq(theirs("wind-magic-5", 0.08, 0.08 + seconds), (60, -22), (160, -6), (500, 2), (2500, 2), (7000, -8)), peak)
    return stack((out, 0, 0), (back, 0, -2), (theirs_, 0, -4))


def howl(seconds, whistle=0.0):
    """The wind of a tornado: two recordings laid over each other, going round about three times a second."""
    n = length(seconds)
    low = np.resize(eq(pitched(take("kazen_wycie", 1)[: length(2.6)], 0.62), (80, -14), (200, 0), (900, 4), (2500, 0), (6000, -10)), n)
    high = np.resize(eq(take("kazen_wycie", 0)[: length(2.6)], (200, -20), (900, 0), (2500, 0), (6000, -8)), n)
    t = clock(seconds)
    around = 0.62 + 0.38 * np.sin(2 * np.pi * 3.1 * t[:n])
    air = band(noise(seconds), 160, 900) * (0.55 + 0.45 * np.sin(2 * np.pi * 3.1 * t + 1.9))
    return stack((wander(low, 0.09, 2.6) * around, 0, 0), (air, 0, 0), (wander(high, 0.12, 3.4) * around[::-1], 0, -10 + whistle))


def kazen_ciecie(i):
    return cut(stack((swish(i, 0.1), 0, 0), (gust(0.36, 0.09), 0.1, -4), (thud(150, 0.025), 0.17, -12)), 0.5, 0.4)


def kazen_trafienie(i):
    slice_ = eq(piece(take("kazen_tnie", (1, 0, 2)[i]), 0.0, 0.19), (200, -16), (900, -2), (3000, 0), (12000, -8))
    fibre = band(noise(0.1), 700, 5200) * decay(length(0.1), 0.018)
    sing = ring(0.3, [((2637, 2349, 2794)[i], 1), (4190, 0.6), (6100, 0.3)], 0.12)
    return cut(stack((tick(1500, 9000, 0.003), 0, -3), (slice_, 0, 0), (fibre, 0, -3), (thud((168, 156, 180)[i], 0.026), 0, -5),
                     (gust(0.2, 0.03, 400, 900), 0.02, -10), (sing, 0.004, -17)), 0.3, 0.5)


def kazen_wiertlo(i):
    n = length(0.5)
    t = np.arange(n) / SR
    turns = np.cumsum(np.interp(t, (0, 0.15, 0.5), (16, 46, 30))) / SR  # the drill turns faster until it hits
    whirl = sweep(noise(0.5), 420, 3400, 0.4, 0.45) * (0.6 + 0.4 * np.sin(2 * np.pi * turns))
    take_ = eq(pitched(piece(take("kazen_wiertlo", i % 2), 0.0, 0.7), 1.5), (200, -18), (800, 0), (4000, -2), (9000, -12))
    whine = tone(np.interp(t, (0, 0.15, 0.5), (520, 1680, 900)))
    push = stack((gust(0.34, 0.05, 300, 800), 0, 0), (thud(118, 0.045), 0.035, -4))
    return cut(stack((rise(whirl, 0.15, 0.22, 1.1), 0, 0), (rise(take_, 0.15, 0.2, 1.1), 0, -5), (rise(whine, 0.15, 0.12, 1.4), 0, -17),
                     (swish(0, 0.14, 1.15), 0, -5), (push, 0.13, -2)), 0.55, 0.4)


def kazen_smiglo(i):
    whup = at_peak(sweep(noise(0.36), 170, 620 + 70 * i, 0.55, 0.8) * shape(length(0.36), 0.1, 0.24), 0.11)
    body = at_peak(eq(pitched(take("kazen_smiglo", (0, 1)[i]), 1.7), (60, -10), (130, 0), (400, 3), (2000, 0)), 0.11)
    return cut(stack((whup, 0, 0), (body, 0, -4), (thud((92, 84)[i], 0.05), 0.095, -5), (swish((1, 2)[i], 0.12, 0.9), 0, -9)), 0.36, 0.45)


def kazen_ostrze(i):
    away = eq(take("kazen_odlot", 1), (150, -20), (500, -4), (1500, 0), (5000, -3), (12000, -12))[length(0.3):]
    wind = eq(theirs("wind-magic-5", 0.1, 1.0), (60, -20), (180, -4), (600, 2), (2500, 0))
    trail = sweep(noise(1.2), 1700, 330, 0.55, 0.6) * shape(length(1.2), 0.06, 1.1)
    blow = stack((swish(0, 0.1, 0.86), 0, 0), (gust(0.5, 0.1, 320, 1300), 0.08, -2), (thud(110, 0.05), 0.1, -7), (trail, 0.1, -3), (away, 0.1, -6),
                 (wind, 0.08, -5))
    return cut(dull(blow, 17000, 1500, 1.1), 1.25, 0.5)


def kazen_doskok(i):
    rush = eq(pitched(take("kazen_doskok", 0), 1.15), (80, -14), (250, 0), (1500, 2), (7000, -6))
    air = sweep(noise(0.24), 600, 3000, 0.5, 0.6) * shape(length(0.24), 0.09, 0.09)
    leap = stack((rush, 0, 0), (air, 0, -1), (swish(1, 0.09, 1.1), 0, -6))
    return cut(leap, 0.2, 0.25)  # what follows is a moment of silence, then `kazen_trzask`


def kazen_trzask(i):
    whip = eq(piece(take("kazen_trzask", 1), 0.135, 0.3), (150, -10), (500, 0), (9000, 2))
    other = piece(take("kazen_trzask", 0), 0.31, 0.42)
    cross = [(swish(k, 0.02, 1.0 + 0.12 * k), 0.035 * k, -3 - k) for k in range(2)]
    sing = ring(0.7, [(1975, 1), (2960, 0.7), (4440, 0.4), (5920, 0.25)], 0.4)
    return cut(stack((tick(1200, 11000, 0.004), 0, 1), (whip, 0, 0), (other, 0, -6), *cross, (gust(0.45, 0.06, 280, 1200), 0.01, -3),
                     (thud(98, 0.06), 0, -4), (sing, 0.005, -17)), 0.7, 0.5)


def kazen_wzbicie(i):
    up = rise(sweep(noise(1.0), 190, 1500, 0.5, 0.8), 0.62, 0.25, 1.4)
    storm = rise(howl(1.0, 3), 0.62, 0.35, 1.8)
    laps = [(swish(k % 3, 0.06, 0.8 + 0.09 * k), at, -11 + 1.7 * k) for k, at in enumerate((0.0, 0.17, 0.31, 0.42, 0.51))]
    steel = eq(take("kazen_stal", 1), (400, -20), (1500, 0), (8000, -4))
    return cut(stack((up, 0, 0), (storm, 0, -2), *laps, (steel, 0, -12)), 0.95, 0.3)


def kazen_tornado(i):
    storm = howl(2.7) * shape(length(2.7), 0.05, 0.7, 1.9, 1.2)
    roar = band(noise(2.7), 70, 260) * shape(length(2.7), 0.06, 0.8, 1.8, 1.2)
    return cut(stack((storm, 0, 0), (roar, 0, -4), (thud(64, 0.12), 0, -2), (gust(0.6, 0.06, 240, 900), 0, -1)), 2.7, 0.25)


def kazen_ostrza(i):
    fly = at_peak(sweep(noise(0.24), (1500, 1800, 1300)[i], (700, 820, 600)[i], 0.45) * shape(length(0.24), 0.05, 0.17), 0.06)
    return cut(stack((swish(i, 0.06, (1, 1.12, 0.92)[i]), 0, 0), (fly, 0, -4), (thud(150 + 12 * i, 0.02), 0.05, -9)), 0.26, 0.45)


def kazen_opada(i):
    wind = eq(take("kazen_opada", 0), (100, -10), (300, 0), (1500, 4), (8000, 2))
    fall = dull(howl(1.7) * shape(length(1.7), 0.03, 1.6, 0, 1.4), 9000, 700)
    return cut(stack((kazen_trzask(0), 0, 0), (gust(0.8, 0.08, 220, 1000), 0, 0), (thud(70, 0.12), 0, -2), (fall, 0, -4), (wind, 0.1, -7)), 1.6, 0.6)


SWINGS = {"kazen_ciecie": 0.1, "kazen_wiertlo": 0.15, "kazen_smiglo": 0.11, "kazen_ostrze": 0.1, "kazen_wzbicie": 0.62, "kazen_ostrza": 0.06}
FILES = {kazen_ciecie: 3, kazen_trafienie: 3, kazen_wiertlo: 1, kazen_smiglo: 2, kazen_ostrze: 1, kazen_doskok: 1, kazen_trzask: 1,
         kazen_wzbicie: 1, kazen_tornado: 1, kazen_ostrza: 3, kazen_opada: 1}
