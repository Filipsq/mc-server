"""SOLARIS, the Spear of Light: bells, a clean thrust and a choir that opens like a sun.

Everything that rings is in C major, the chord the choir of the takes sings, so attacks that overlap stay in tune.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

import legendy_sfx as sfx
from legendy_attack_sfx import at_peak, drive, dull, eq, even, piece, rise, slash, soft, stack, take, theirs, thud, tick
from legendy_sfx import SR, band, clock, cut, decay, length, noise, pitched, shape, sweep, tail, tone

TAKES = {
    "solaris_dzwon": (1.2, "Small bright church bell struck once, clear pure ring, close, dry", (0, 1, 2)),
    "solaris_swist": (0.6, "Long spear thrust through the air, quick clean whoosh, close, dry", (0, 1, 2)),
    "solaris_zamach": (0.7, "Wide heavy spear sweep, broad airy whoosh, close, dry", (0, 1)),
    "solaris_promien": (0.9, "Holy light beam firing, bright shimmering burst of energy, short, magical, no music", (0, 1, 2)),
    "solaris_trafienie": (0.5, "Spear tip hitting golden armor, short bright metallic clang, close, dry", (0, 1, 2)),
    "solaris_szarza": (1.4, "Magical energy charge building up with a rising bright tone, ending in a powerful hit", (0, 1)),
    "solaris_rzut": (0.9, "Javelin thrown very hard, strong whoosh flying away, with a light metallic shimmer", (0, 1)),
    "solaris_wbicie": (0.8, "Spear stabbing into a stone floor and vibrating, hard thunk with ringing shaft, close, dry", (0, 1, 2)),
    "solaris_chor": (2.6, "Angelic choir singing one warm sustained major chord, ahh, soft, church reverb", (0, 1, 2)),
    "solaris_tarcza": (1.0, "Magic shield dome appearing, warm glowing hum swelling up, short", (0, 1)),
    "solaris_rozblysk": (1.2, "Bright burst of holy light, sparkling explosion of energy with a soft low boom, no music", (0, 1, 2)),
    "solaris_slonce": (2.0, "The sun opening in the sky, deep warm radiant hum growing with shimmering light, magical", (0, 1)),
}

C, D, E, G, A = 523.25, 587.33, 659.26, 783.99, 880.0  # the octave the choir stands in
SHAFT = ((60, -30), (150, -14), (350, 0), (1200, 4), (3500, 1), (8000, -8), (14000, -20))  # the takes of the air are mostly rumble
GOLD = ((80, -26), (200, -8), (500, 1), (1500, 4), (4000, 1), (8000, -6), (13000, -18))
BELL = ((0.5, 0.22), (1, 1), (2, 0.55), (3, 0.36), (4.17, 0.22), (5.43, 0.12))


def bell(note, seconds, time=0.3):
    """A small bell cast without the sad minor third that church bells have. Two strikes of each partial, a hair
    apart, make it shimmer; under it lies a real bell, brought to the same note."""
    t = clock(seconds)
    sung = np.zeros(len(t))
    for k, (ratio, loud) in enumerate(BELL):
        fade = np.exp(-t * (1 + 0.75 * k) / time)
        for detune in (1, 1.003):
            sung += loud * fade * np.sin(2 * np.pi * note * ratio * detune * t + sfx.rng.uniform(0, 6))
    struck = eq(pitched(take("solaris_dzwon", 0), note / 1428 * (2 if note < 800 else 1)), (150, -20), (500, 0), (9000, -6), (14000, -18))
    return cut(stack((sung, 0, 0), (struck[: len(t)], 0, -7), (tick(1500, 8000, 0.002), 0, -9)), seconds, 0.5)


def notes(*tones, step=0.03, time=0.16):
    """Bells one right after another: rays that open like a fan."""
    return stack(*[(bell(note, time * 3.4, time), step * k, -0.7 * k) for k, note in enumerate(tones)])


def thrust(k, peak, pitch=1.0):
    """The spear goes forward: one quick clean swish with a little steel in it."""
    air = at_peak(eq(pitched(take("solaris_swist", k % 3), pitch), *SHAFT), peak)
    steel = at_peak(eq(pitched(slash(k % 3, 0.15), pitch), (200, -20), (700, -2), (2500, 2), (7000, -5), (13000, -18)), peak)
    return stack((air, 0, 0), (steel, 0, -3))


def ray(seconds, bright=1.0):
    """Light that shoots out of the tip: glassy, with a G in it."""
    glow = eq(take("solaris_promien", 0), (200, -18), (600, 0), (2000, 3), (6000, -2), (12000, -14))[: length(seconds)]
    fizz = band(noise(seconds), 2200, 6400) * decay(length(seconds), 0.05 * bright)
    return cut(stack((glow, 0, 0), (fizz, 0, -9)), seconds, 0.5)


def tip(k, seconds=0.3):
    """Steel on gilded armour."""
    clang = eq(piece(take("solaris_trafienie", (1, 2, 1)[k % 3]), (0.03, 0.045, 0.06)[k % 3], 0.42), *GOLD)
    return cut(stack((tick(1200, 8000, 0.003), 0, -1), (clang, 0, 0)), seconds, 0.5)


def stab(k, pitch=1.0, seconds=0.5):
    """The point goes into stone and the shaft hums."""
    hit = eq(pitched(piece(take("solaris_wbicie", k % 3), (0.04, 0.205, 0.0)[k % 3], 0.75), pitch), (60, -16), (150, -2), (500, 3), (2000, 3), (6000, -3), (12000, -16))
    t = clock(seconds)
    hum = drive(np.sin(2 * np.pi * 196 * pitch * t) * (0.55 + 0.45 * np.cos(2 * np.pi * 31 * t)), 1.8) * np.exp(-t / 0.11)
    return cut(stack((tick(600, 5200, 0.004), 0, -1), (hit, 0, 0), (thud(118 * pitch, 0.04), 0, -1), (hum, 0.004, -8)), seconds, 0.5)


def choir(k, start, seconds, up=0.12, down=0.8):
    """The choir on its chord, brought down the few cents it stands above the bells."""
    voices = eq(pitched(take("solaris_chor", k), 0.9942), (150, -10), (300, 0), (1200, 3), (4000, 0), (9000, -10))[length(start):length(start + seconds)]
    return voices * shape(len(voices), up, down, max(0.0, seconds - up - down), 1.4)


def solaris_promien(i):
    return cut(stack((thrust(i, 0.1), 0, 0), (thud(150, 0.024), 0.09, -9), (ray(0.42), 0.1, -4), (bell((2 * C, 2 * E, 2 * G)[i], 0.65, 0.2), 0.1, -4)), 0.7, 0.45)


def solaris_wachlarz(i):
    wide = at_peak(eq(pitched(take("solaris_zamach", i), 1.1), *SHAFT), 0.15)
    air = at_peak(sweep(noise(0.42), 420, 1700, 0.5, 0.7) * shape(length(0.42), 0.15, 0.24), 0.15)
    fan = notes(*((2 * C, 2 * D, 2 * E, 2 * G, 2 * A), (2 * G, 2 * E, 2 * D, 2 * C, G))[i], step=0.026, time=0.12)
    return cut(stack((wide, 0, 0), (air, 0, -2), (thrust(1 + i, 0.15, 0.82), 0, -5), (bell((G, C)[i], 0.7, 0.24), 0.14, -4), (fan, 0.12, -8), (ray(0.3), 0.14, -10)), 0.82, 0.45)


def solaris_dwa(i):
    """Two thrusts, one right behind the other."""
    return cut(stack((thrust(0, 0.1, 1.1), 0, 0), (thrust(2, 0.1, 1.25), 0.15, -2)), 0.42, 0.4)


def solaris_pchniecie(i):
    """One of the two knocks; the second is played a third higher."""
    return cut(stack((tip((1, 2)[i], 0.24), 0, 0), (thud((132, 120)[i], 0.035), 0, -1), (ray(0.26), 0, -5), (bell(2 * C, 0.6, 0.2), 0, -2)), 0.6, 0.5)


def solaris_trafienie(i):
    glint = bell((4 * C, 4 * G / 2, 4 * E)[i], 0.24, 0.05)
    return cut(stack((tip(i, 0.26), 0, 0), (thud((112, 100, 124)[i], 0.038), 0, 0), (eq(theirs("punch", 0, 0.2, 0.01), (60, -10), (200, 2), (2000, 0), (8000, -12)), 0, -5), (glint, 0.004, -11)), 0.3, 0.5)


def solaris_rozped(i):
    """The light gathers in the head of the spear while the runner leans forward."""
    grow = rise(even(eq(take("solaris_szarza", 1), (150, -16), (400, 0), (1500, 4), (5000, 0), (11000, -14))), 0.3, 0.14, 1.6)
    n = length(0.5)
    voice = sum(tone(np.geomspace(note * 0.75, note, n)) * loud for note, loud in ((C, 1), (G, 0.7), (2 * C, 0.5), (2 * E, 0.25)))
    return cut(stack((grow, 0, 0), (rise(voice, 0.3, 0.14, 1.8), 0, -4), (rise(sweep(noise(0.5), 500, 2600, 0.5), 0.3, 0.12, 2), 0, -5)), 0.46, 0.35)


def solaris_uderzenie(i):
    """The great head of light runs into them."""
    burst = eq(take("solaris_rozblysk", 1), *GOLD)
    rush = dull(eq(take("solaris_rzut", 1), *SHAFT)[length(0.12):], 14000, 1800)
    toll = stack((bell(C, 1.1, 0.34), 0, 0), (bell(G, 0.9, 0.28), 0.008, -3), (bell(2 * E, 0.7, 0.2), 0.016, -7))
    return cut(stack((tip(1, 0.3), 0, 0), (thud(82, 0.075), 0, 1), (burst, 0, -1), (rush, 0, -3), (toll, 0, -2)), 1.0, 0.5)


def solaris_rzut(i):
    """The spear leaves the hand; its note goes with it, further and further away."""
    throw = at_peak(eq(take("solaris_rzut", 0), *SHAFT), 0.05)
    t = clock(0.8)
    note = sum(loud * np.sin(2 * np.pi * f * t + 0.8 * np.sin(2 * np.pi * 6.5 * t)) for f, loud in ((G, 1), (2 * C, 0.6), (2 * G, 0.4), (4 * E, 0.12)))
    return cut(stack((thrust(1, 0.05, 1.1), 0, 0), (throw, 0, -1), (thud(120, 0.035), 0.03, -4), (dull(note * shape(len(t), 0.05, 0.7, 0.05, 1.3), 12000, 1300), 0.02, -5),
                     (dull(ray(0.6), 14000, 2000), 0.03, -5)), 0.85, 0.45)


def solaris_wbicie(i):
    """It sticks at the end of its flight and goes out."""
    return cut(stack((stab(i, (1, 0.94, 1.06)[i], 0.6), 0, 0), (bell((C, E, G)[i], 0.8, 0.26), 0, -8), (ray(0.4), 0, -12)), 0.8, 0.5)


def solaris_krag(i):
    """Six spears stand in a ring, one after another, and a dome closes over them."""
    ring_ = stack(*[(stab(k, 1.0 + 0.05 * k, 0.3), 0.045 * k, -0.4 * k) for k in range(6)])
    scale = notes(C, D, E, G, A, 2 * C, step=0.045, time=0.22)
    dome = eq(take("solaris_tarcza", 1), (80, -12), (200, 0), (900, 3), (4000, 0), (9000, -10))
    return cut(stack((ring_, 0, 0), (scale, 0, -4), (choir(1, 0.35, 1.25, 0.28, 0.8), 0.1, -4), (dome[: length(0.9)] * shape(length(0.9), 0.3, 0.5), 0.05, -8)), 1.3, 0.45)


def solaris_rozblysk(i):
    """The ring falls outwards and the light it held goes with it."""
    low, mid, high = (eq(take("solaris_rozblysk", k), *part) for k, part in enumerate((((40, -14), (90, -2), (300, 2), (2000, 2), (9000, -8)), GOLD, GOLD)))
    toll = stack(*[(bell(note, 1.0, 0.3), 0.006 * k, -1.5 * k) for k, note in enumerate((C, E, G, 2 * C))])
    air = sweep(noise(0.6), 2400, 420, 0.6, 0.6) * shape(length(0.6), 0.01, 0.55)
    return cut(stack((tick(500, 6000, 0.006), 0, 0), (thud(72, 0.09), 0, 1), (low, 0, 0), (mid, 0, -2), (high, 0.01, -5), (toll, 0, -4), (air, 0, -4), (choir(0, 0.3, 1.0, 0.02, 0.9), 0, -7)), 1.15, 0.5)


def solaris_slonce(i):
    """A sun opens overhead."""
    warm = eq(take("solaris_slonce", 0), (50, -12), (120, 0), (600, 4), (3000, 2), (9000, -10))[: length(1.0)]
    n = length(1.0)
    chord = sum(tone(np.geomspace(f / 2, f, n)) * loud for f, loud in ((C / 2, 1), (G / 2, 0.8), (C, 0.6), (E, 0.4), (G, 0.3)))
    voices = choir(2, 0.0, 1.0, 0.6, 0.3)
    shine = rise(band(noise(1.0), 2600, 7600), 0.65, 0.2, 3)
    return cut(stack((rise(even(warm), 0.65, 0.28, 1.6), 0, 0), (rise(chord, 0.65, 0.28, 1.8), 0, -3), (rise(even(voices), 0.65, 0.28, 1.7), 0, -2), (shine, 0, -13),
                     (rise(band(noise(1.0), 60, 180), 0.65, 0.25, 1.4), 0, -7)), 0.98, 0.3)


def solaris_dzwonek(i):
    """The bell of one falling spear; dzwieki.yml gives every spear its own note, always a higher one."""
    return cut(stack((bell(G, 0.9, 0.3), 0, 0), (bell(2 * G, 0.6, 0.16), 0, -9)), 0.85, 0.5)


def solaris_spadek(i):
    """A spear of light stands in the floor, and the next one is already on its way."""
    falling = at_peak(sweep(noise(0.24), 3200, 900, 0.45, 0.8) * shape(length(0.24), 0.16, 0.06), 0.17)
    return cut(stack((stab(i, (0.9, 0.84, 0.96)[i], 0.4), 0, 0), (eq(take("solaris_rozblysk", 1), *GOLD)[: length(0.35)] * decay(length(0.35), 0.09), 0, -4), (falling, 0, -9)), 0.42, 0.45)


def solaris_chor(i):
    """The last and largest spear: a great bell, the ground, and the choir over all of it."""
    big = stack((bell(C / 2, 2.4, 0.9), 0, 0), (bell(C, 2.2, 0.7), 0.01, -3), (bell(G, 1.8, 0.5), 0.02, -6), (bell(2 * C, 1.4, 0.4), 0.03, -8))
    boom = eq(take("solaris_rozblysk", 0), (40, -12), (90, 0), (300, 2), (2000, 2), (9000, -8))
    blow = stack((tick(300, 5200, 0.01), 0, 0), (thud(52, 0.2), 0, 2), (thud(86, 0.08), 0, 0), (stab(1, 0.7, 0.7), 0, -2), (boom, 0, 0), (eq(take("solaris_rozblysk", 2), *GOLD), 0, -4))
    sing = stack((choir(0, 0.25, 2.1, 0.06, 1.5), 0, 0), (choir(1, 0.25, 2.1, 0.12, 1.5), 0, -3))
    return cut(tail(stack((blow, 0, 1), (big, 0, -3), (sing, 0.02, -2)), 0.5, 0.12), 2.5, 0.6)


SWINGS = {"solaris_promien": 0.1, "solaris_wachlarz": 0.15, "solaris_dwa": 0.1, "solaris_rozped": 0.3, "solaris_slonce": 0.65}
FILES = {solaris_promien: 3, solaris_wachlarz: 2, solaris_dwa: 1, solaris_pchniecie: 2, solaris_trafienie: 3, solaris_rozped: 1, solaris_uderzenie: 1, solaris_rzut: 1,
         solaris_wbicie: 3, solaris_krag: 1, solaris_rozblysk: 1, solaris_slonce: 1, solaris_dzwonek: 1, solaris_spadek: 3, solaris_chor: 1}
