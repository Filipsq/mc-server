"""UMBRA, the Shadow Daggers: quiet blades, and a breath later the shadow repeats the cut.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

from legendy_attack_sfx import at_peak, drive, dull, eq, flip, piece, rise, slash, stack, take, theirs, thud, tick, wander
from legendy_sfx import SR, band, clock, cut, decay, echo, length, noise, pitched, ring, shape, sweep, tail

TAKES = {
    "umbra_ciecie": (0.5, "Small dagger slicing the air very fast, quiet thin swish, close, dry", (0, 1, 2)),
    "umbra_szept": (0.8, "Ghostly breathy whisper, one short unintelligible exhale, dark magic, close, dry", (0, 1, 2)),
    "umbra_klucie": (0.5, "Quick dagger stab, short dry thunk into leather, close, dry", (0, 1, 2)),
    "umbra_nozyce": (0.7, "Two long steel blades scraping shut like giant scissors, sharp metallic shear, close, dry", (0, 1, 2)),
    "umbra_syk": (0.9, "Dark energy sizzling and hissing, short, close, dry", (0, 1)),
    "umbra_zapad": (0.9, "Someone sinking into a pool of dark liquid shadow, soft reversed suction whoosh, ends abruptly", (0,)),
    "umbra_wylot": (0.6, "Shadow figure bursting out of darkness, quick airy dark whoosh, close, dry", (0, 1)),
    "umbra_serce": (1.2, "One slow deep heartbeat, two thumps, close, dry", (0,)),
    "umbra_ciemnosc": (2.4, "Dark shadow realm swelling, low breathy wind with distant whispers, eerie, no music", (0, 1)),
    "umbra_zamkniecie": (1.2, "Darkness collapsing into one point, reversed airy whoosh ending in a dull thump", (0, 1)),
}

BREATH = ((100, -24), (300, -8), (700, 0), (2500, 0), (6000, -8), (12000, -18))


def blade(i, peak, pitch=1.0):
    """The short thin cut of a dagger."""
    thin = at_peak(eq(pitched(take("umbra_ciecie", i), 1.25 * pitch), (150, -24), (600, -6), (1800, 0), (6000, -5), (12000, -16)), peak)
    edge = at_peak(eq(pitched(slash(i, 0.15), 1.5 * pitch), (300, -24), (1000, -4), (3000, 0), (9000, -6)), peak)
    return stack((thin, 0, 0), (cut(edge, peak + 0.1, 0.5), 0, -3), (thud(190 * pitch, 0.014), max(0, peak - 0.004), -9))


def whisper(k, seconds, pitch=1.0, top=0.1):
    """A breath without words."""
    voice = eq(pitched(take("umbra_szept", k), pitch), *BREATH)[: length(seconds)]
    return voice * shape(length(seconds), top, seconds - top, 0, 1.4)[: len(voice)]


def dark(x, first=2600, last=500):
    """The same sound as its shadow makes it: muffled, and further away with every moment."""
    return dull(x, first, last, 0.8)


def heart(second=0.7, gap=0.2):
    """Two beats, the second one weaker, with overtones so that a small speaker plays them too."""
    def beat(freq, time):
        skin = band(noise(0.1), 90, 420) * decay(length(0.1), 0.02)
        return stack((drive(thud(freq, time), 3), 0, 0), (skin, 0, -7))
    real = eq(take("umbra_serce", 0), (40, -4), (120, 4), (400, 6))[: length(0.5)]
    return stack((beat(56, 0.075), 0, 0), (beat(68, 0.055), gap, 20 * np.log10(second)), (real, 0, -9))


def umbra_ciecie(i):
    cloth = band(noise(0.2), 500, 2200) * shape(length(0.2), 0.05, 0.14)
    return cut(stack((blade(i, 0.07), 0, 0), (cloth, 0, -13), (whisper(i, 0.25, 1.3, 0.09), 0.02, -13)), 0.27, 0.45)


def umbra_echo(i):
    after = pitched(blade((2, 1)[i], 0.07, 1), 0.68)
    gap = sweep(noise(0.36), 700, 230, 0.55) * shape(length(0.36), 0.09, 0.26)
    return cut(stack((dark(after), 0, 0), (gap, 0, -3), (whisper((0, 2)[i], 0.42, 0.85, 0.12), 0.02, -4), (thud(102, 0.035), 0.1, -6)), 0.46, 0.5)


def umbra_trafienie(i):
    stab = eq(take("umbra_klucie", (0, 1, 0)[i]), (60, -20), (150, -4), (600, 2), (3000, 2), (9000, -6))
    steel = ring(0.18, [((2093, 1865, 2349)[i], 1), (3322, 0.6), (4978, 0.3)], 0.06)
    return cut(stack((tick(900, 6000, 0.0025), 0, -2), (pitched(stab, (1, 0.95, 1.12)[i]), 0, 0), (thud((136, 126, 148)[i], 0.028), 0, -2), (steel, 0, -15)), 0.22, 0.5)


def umbra_uklucie(i):
    away = rise(sweep(noise(0.12), 2200, 420, 0.45), 0.075, 0.03, 1.2)
    out = umbra_trafienie(1)
    slip = dark(sweep(noise(0.3), 900, 300, 0.5) * shape(length(0.3), 0.03, 0.26))
    return cut(stack((away, 0, -3), (blade(1, 0.05, 1.2), 0.05, 0), (out, 0.1, -1), (slip, 0.1, -6), (whisper(1, 0.3, 1.1, 0.05), 0.1, -9)), 0.42, 0.5)


def umbra_nozyce(i):
    shear = at_peak(eq(pitched(take("umbra_nozyce", (1, 2)[i]), 1.5), (200, -22), (700, -4), (2000, 0), (7000, -4), (13000, -14)), 0.12)
    teeth = [(tick(1500, 8000, 0.0016), 0.012 + 0.0105 * k, -9 + 0.6 * k) for k in range(10)]
    shut = stack((tick(1400, 9000, 0.003), 0, 0), (ring(0.3, [(1480, 1), (2217, 0.8), (3520, 0.6), (5274, 0.3)], 0.07), 0, -4), (thud(150, 0.03), 0, -3))
    return cut(stack((rise(shear, 0.12, 0.08, 0.9), 0, 0), *teeth, (shut, 0.13, 1), (dark(whisper(0, 0.4, 0.9)), 0.1, -9)), 0.44, 0.5)


def umbra_rozdarcie(i):
    hiss = eq(take("umbra_syk", 1), (200, -18), (900, 0), (4000, -3), (9000, -12))
    tear = sweep(noise(0.3), 3000, 520, 0.45) * shape(length(0.3), 0.02, 0.26)
    cross = stack((blade(0, 0.08, 0.86), 0, 0), (blade(2, 0.08, 0.76), 0.045, 1))
    return cut(stack((cross, 0, 0), (tear, 0.07, -3), (thud(92, 0.06), 0.08, -2), (umbra_trafienie(1), 0.08, -5), (hiss * shape(len(hiss), 0.1, 0.65), 0.13, -7),
                     (whisper(2, 0.6, 0.8, 0.15), 0.1, -7)), 0.8, 0.5)


def umbra_zapad(i):
    suck = eq(pitched(piece(take("umbra_zapad", 0), 0.2, 0.62), 2.1), (60, -12), (150, 0), (700, 4), (3000, 0))
    down = sweep(noise(0.2), 1500, 190, 0.5, 0.7) * rise(np.ones(length(0.2)), 0.13, 0.05, 1.2)
    drop = drive(np.sin(2 * np.pi * np.cumsum(np.geomspace(420, 90, length(0.18))) / SR), 1.6) * shape(length(0.18), 0.09, 0.08)
    return cut(stack((rise(suck, 0.14, 0.05, 1), 0, 0), (down, 0, -1), (drop, 0, -6)), 0.19, 0.12)


def umbra_wylot(i):
    out = eq(take("umbra_wylot", 0), (60, -16), (150, -3), (600, 5), (2500, 8), (8000, 0))
    fly = sweep(noise(0.36), 380, 1500, 0.5, 0.5) * shape(length(0.36), 0.03, 0.3)
    return cut(stack((tick(500, 5000, 0.004), 0, -4), (thud(84, 0.06), 0, -1), (out, 0, 0), (fly, 0, -2), (blade(0, 0.03, 0.9), 0, 0), (blade(2, 0.03, 1.05), 0.05, -2),
                     (whisper(2, 0.5, 0.9, 0.05), 0.03, -7)), 0.55, 0.5)


def umbra_klon(i):
    come = whisper(i, 0.46, (0.95, 0.88, 1.04)[i], 0.2)
    return cut(stack((come, 0, -3), (blade(i, 0.1, (0.95, 0.85, 1.05)[i]), 0.02, 1), (dark(pitched(blade((i + 1) % 3, 0.07), 0.7)), 0.06, -4), (thud(120, 0.028), 0.12, -4)), 0.42, 0.45)


def umbra_serce(i):
    swell = rise(eq(pitched(take("umbra_ciemnosc", 0), 1.7), (60, -8), (200, 0), (900, 7), (3000, 4)), 0.42, 0.35, 1.4)
    come = rise(eq(take("umbra_szept", 1), *BREATH), 0.42, 0.25, 1.2)
    return cut(stack((heart(0.8, 0.17), 0, 0), (swell, 0, -5), (come, 0, -7)), 0.85, 0.35)


def umbra_mrok(i):
    bed = eq(wander(np.resize(take("umbra_ciemnosc", 1)[length(0.7):length(2.2)], length(1.75)), 0.1, 2.5), (50, -10), (160, 0), (700, 8), (2500, 6), (8000, 0))
    breaths = [(whisper(k % 3, 0.5, 0.8 + 0.1 * k, 0.16), 0.22 * k, -7) for k in range(6)]
    beats = [(heart(0.75, 0.13), 0.35 * k, -1) for k in range(5)]
    return cut(stack((bed * shape(len(bed), 0.1, 0.5, 1.1), 0, -2), *breaths, *beats), 1.8, 0.25)


def umbra_taniec(i):
    fly = at_peak(sweep(noise(0.16), (1900, 1500, 2300)[i], (800, 640, 960)[i], 0.42) * shape(length(0.16), 0.04, 0.11), 0.05)
    return cut(stack((blade(i, 0.05, (1.05, 0.92, 1.18)[i]), 0, 0), (fly, 0, -3), (thud((150, 138, 162)[i], 0.018), 0.045, -6)), 0.18, 0.4)


def umbra_zamkniecie(i):
    pull = eq(take("umbra_zamkniecie", 0), (60, -12), (150, -2), (600, 6), (2500, 6), (8000, 0))[length(0.45):length(1.08)]
    fall = flip(sweep(noise(0.5), 1500, 240, 0.5) * shape(length(0.5), 0.02, 0.46))
    end = stack((tick(300, 4000, 0.006), 0, -3), (thud(50, 0.17), 0, 1), (heart(0.6, 0.24), 0, -2), (dark(echo(whisper(2, 0.5, 0.75, 0.08), 0.16, 0.5, 3)), 0.02, -7))
    return cut(tail(stack((rise(pull, 0.42, 0.06, 1.2), 0, 0), (rise(fall, 0.42, 0.06, 1.2), 0, -2), (end, 0.42, 2)), 0.3, 0.12), 1.35, 0.45)


SWINGS = {"umbra_ciecie": 0.07, "umbra_nozyce": 0.13, "umbra_taniec": 0.05, "umbra_klon": 0.12, "umbra_zamkniecie": 0.42}
FILES = {umbra_ciecie: 3, umbra_echo: 2, umbra_trafienie: 3, umbra_uklucie: 1, umbra_nozyce: 2, umbra_rozdarcie: 1, umbra_zapad: 1,
         umbra_wylot: 1, umbra_klon: 3, umbra_serce: 1, umbra_mrok: 1, umbra_taniec: 3, umbra_zamkniecie: 1}
