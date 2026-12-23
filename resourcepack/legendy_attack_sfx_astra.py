"""ASTRA, the Bow of Stars: a tight string, glass and one note for every star.

Each shot is a real bowstring with a glass note on top. All notes come from one bright chord (C, E, G, B), so an
attack always sounds in tune with the one before: the combo climbs it, the four homing stars play it one by one and
the great star is drawn to a melody of five. dzwieki.yml gives the notes their pitch, 1 is C.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

import legendy_sfx as sfx
from legendy_attack_sfx import at_peak, bend, dull, eq, even, piece, rise, stack, take, theirs, thud, tick
from legendy_sfx import SR, band, clock, cut, decay, length, noise, pitched, shape, sweep, tail

TAKES = {
    "astra_cieciwa": (0.6, "Bow string release, tight snappy twang with a quick arrow whoosh, close, dry", (0, 1, 2)),
    "astra_naciag": (1.0, "Wooden longbow being drawn, string tension creak, close, dry", (0, 1)),
    "astra_szklo": (1.0, "Single tiny crystal glass chime struck softly, pure high note, clean ringing tail", (0, 1, 2)),
    "astra_pyl": (1.6, "Fairy dust shimmer, tiny glass particles sparkling, delicate, airy", (0, 1)),
    "astra_ogon": (1.6, "Comet flying past, airy glassy whoosh with a long shimmering tail", (0, 1)),
    "astra_trafienie": (0.5, "Arrow hitting a body, short thud with a tiny glass sparkle, dry", (0, 1, 2)),
    "astra_promien": (1.4, "Beam of light fired from a bow, bright energy shot with a deep push and a crystalline ring", (0, 1)),
    "astra_deszcz": (1.6, "Many small crystal arrows raining down on stone, quick glassy patter", (0, 1)),
    "astra_otwarcie": (1.4, "Magical portal opening, soft deep swell with glass harmonics, no music", (0, 1)),
    "astra_rysa": (0.7, "Quick crystalline swipe, a line drawn fast on glass", (0, 1)),
    "astra_spadek": (1.4, "Meteor falling from the sky, rushing whoosh getting louder and closer, cut before impact", (0, 1)),
    "astra_wybuch": (3.0, "Falling star hits the earth, huge deep explosion, bright glass debris falling after it", (0, 1, 2)),
}

C, E, G, B = 1046.5, 1318.5, 1568.0, 1975.5
GLASS = ((1, 1.0, 1.0), (2.003, 0.3, 0.62), (2.76, 0.42, 0.4), (5.4, 0.2, 0.2), (8.93, 0.08, 0.1))  # partial, loudness, how long it rings
AIR = ((200, -20), (700, -6), (2500, 2), (7000, 3), (12000, -5), (16000, -16))  # shimmer without its hiss
WOOD = ((60, -16), (150, -3), (400, 3), (1500, 4), (5000, 1), (11000, -8))


def glass(note, seconds, rings=0.4):
    """A struck glass: a pure note whose upper partials die first, doubled a hair apart so that it glitters."""
    t = clock(seconds)
    out = np.zeros(len(t))
    for ratio, loud, long in GLASS:
        if note * ratio < 15000:
            phase = sfx.rng.uniform(0, 6)  # shared by the pair, so that the note is loudest when it is struck
            for off, part in ((1, 0.74), (1.0026, 0.26)):
                out += loud * part * np.sin(2 * np.pi * note * ratio * off * t + phase) * np.exp(-t / (rings * long))
    return out * np.minimum(1, t / 0.0012)


def ting(k):
    """The touch at the start of a note, from a real glass; its own pitch is cut away."""
    return eq(piece(take("astra_szklo", k % 3), 0, 0.09, 0.05), (2500, -30), (5000, -4), (9000, 2), (14000, -6))


def dust(k, start, seconds, into=0.05, out=0.3):
    """Tiny grains of glass in the air."""
    bits = eq(take("astra_pyl", k % 2)[length(start):length(start + seconds)], *AIR)
    return bits * shape(len(bits), into, min(out, seconds * 0.8))


def string(k, pitch=1.0):
    """The string lets go."""
    return at_peak(eq(pitched(take("astra_cieciwa", k % 3), pitch), *WOOD), 0.012)


def astra_naciag(i):
    """A quick pull: wood under tension, and a breath of glass that climbs with it."""
    wood = rise(even(eq(take("astra_naciag", 0)[length(0.15):], *WOOD)), 0.14, 0.03, 1.4)
    return cut(stack((wood, 0, 0), (rise(bend(glass(C / 2, 0.6, 2), 1, 1.5), 0.14, 0.05, 1.6), 0, -8)), 0.2, 0.3)


def astra_strzal(i):
    """String and arrow, without a note."""
    away = dull(eq(take("astra_ogon", i % 2)[length(0.25):length(0.85)], *AIR), 9000, 1500) * decay(length(0.6), 0.16)
    whip = sweep(noise(0.16), 1400, 5200, 0.7) * decay(length(0.16), 0.035)
    return cut(stack((tick(900, 7000, 0.0025), 0, -3), (string(i, (1, 1.07, 0.95)[i]), 0, 0), (whip, 0.004, -5), (thud(150, 0.03), 0, -5), (away, 0.01, -6)), 0.55, 0.5)


def astra_nuta(i):
    """One star: the note C. dzwieki.yml plays the others from it."""
    return cut(tail(stack((ting(0), 0, -3), (glass(C, 0.9, 0.3), 0, 0), (glass(C / 2, 0.6, 0.2), 0, -12), (dust(0, 0.2, 0.6), 0.03, -14)), 0.4, 0.14), 1.0, 0.5)


def astra_akord(i):
    """Three stars at once, a hair apart like a plucked chord."""
    notes = stack(*[(stack((ting(k), 0, -4), (glass(n, 1.0, 0.32), 0, 0)), 0.014 * k, -k) for k, n in enumerate((C, E, G, B))])
    return cut(tail(stack((notes, 0, 0), (dust(1, 0.1, 0.8), 0.04, -12)), 0.45, 0.16), 1.2, 0.5)


def astra_trafienie(i):
    hit = eq(take("astra_trafienie", i), *WOOD)[: length(0.3)]
    return cut(stack((tick(1200, 8000, 0.002), 0, -4), (thud((128, 142, 116)[i], 0.034), 0, 0), (hit * decay(len(hit), 0.1), 0, 0),
                     (eq(theirs("punch", 0, 0.18, 0.01), (60, -12), (200, 1), (2000, 0), (8000, -12)), 0, -6), (ting(i), 0.004, -7), (glass((G, B, E)[i] * 2, 0.24, 0.06), 0.004, -10)), 0.3, 0.5)


def astra_napiecie(i):
    """The great pull: the whole bow creaks and the notes of the chord come in one after another."""
    wood = rise(even(eq(take("astra_naciag", 1), *WOOD)), 0.38, 0.03, 2)
    stars = stack(*[(rise(glass(n, 0.7, 3), 0.38 - 0.08 * k, 0.04, 2.2), 0.08 * k, -1.5 * k) for k, n in enumerate((C / 2, G / 2, C, E))])
    air = rise(sweep(noise(0.6), 500, 4200, 0.5), 0.38, 0.04, 2)
    return cut(rise(even(stack((wood, 0, 0), (stars, 0, -4), (air, 0, -9))), 0.38, 0.04, 1.6), 0.46, 0.3)


def astra_promien(i):
    """The arrow that goes through the sky, and a long tail of glass behind it."""
    beam = eq(take("astra_promien", 0), (50, -16), (120, -2), (400, 3), (1500, 4), (6000, 2), (12000, -6))
    chord = stack(*[(glass(n, 1.6, 0.7), 0.01 * k, -1.5 * k) for k, n in enumerate((C / 2, G / 2, C, E, B))])
    far = dull(eq(take("astra_ogon", 1), *AIR), 10000, 900)
    return cut(tail(stack((tick(500, 8000, 0.004), 0, 0), (string(1, 0.72), 0, 1), (thud(72, 0.12), 0, 1), (beam, 0, 0), (chord, 0.006, -3), (far, 0.05, -4)), 0.6, 0.14), 1.9, 0.6)


def astra_orbita(i):
    """Four stars begin to circle."""
    around = stack(*[(glass(n / 2, 0.4, 0.12), 0.055 * k, 2 * k - 6) for k, n in enumerate((G, B, C * 2, E * 2))])
    air = eq(take("astra_ogon", 0)[length(0.1):length(0.5)], *AIR)
    return cut(stack((around, 0, 0), (rise(air, 0.2, 0.08, 1.4), 0, -5)), 0.34, 0.4)


def astra_otwarcie(i):
    """A round piece of the night sky opens over the hall."""
    swell = rise(even(eq(take("astra_otwarcie", 0), (50, -14), (110, 0), (300, 6), (1200, 8), (6000, 2), (12000, -8))), 0.3, 0.4, 1.3)
    high = rise(stack((glass(C / 2, 0.9, 2), 0, 0), (glass(G / 2, 0.9, 2), 0, -2), (glass(B / 2, 0.9, 2), 0, -4)), 0.3, 0.35, 1.4)
    return cut(tail(stack((swell, 0, 0), (high, 0, -4), (dust(0, 0.3, 0.6), 0.12, -9)), 0.3, 0.12), 0.9, 0.4)


def astra_ulewa(i):
    """One wave of the rain: a handful of arrows of glass on the stones."""
    bits = eq(take("astra_deszcz", i % 2)[length((0.0, 0.05, 0.62)[i]):], *AIR)[: length(0.42)]
    taps = [(stack((tick(1500, 9000, 0.0016), 0, 0), (glass(sfx.rng.choice((C, E, G, B)) * 2, 0.16, 0.035), 0, -5)), float(sfx.rng.uniform(0, 0.15)), float(sfx.rng.uniform(-8, -3))) for _ in range(7)]
    return cut(stack((tick(700, 7000, 0.003), 0, -1), (thud((132, 120, 146)[i], 0.03), 0, -2), (bits * decay(len(bits), 0.13), 0, 0), (stack(*taps), 0.004, -1)), 0.46, 0.5)


def astra_linia(i):
    """An arrow draws one line of the star over the floor."""
    line = at_peak(eq(take("astra_rysa", 0), *AIR), 0.03)
    run = sweep(noise(0.3), 1200, 6400, 0.6) * shape(length(0.3), 0.012, 0.24)
    return cut(stack((string(2, 1.2), 0, -4), (line, 0, 0), (run, 0, -4), (dust(1, 0.3, 0.3), 0.03, -8)), 0.36, 0.5)


def astra_spadek(i):
    """The star comes down: everything rushes together, then nothing."""
    fall = rise(even(eq(take("astra_spadek", 0), (50, -14), (120, 0), (500, 3), (2500, 2), (8000, -4), (13000, -14))), 0.62, 0.02, 1.8)
    sing = rise(bend(glass(C * 1.5, 1.2, 4), 1.2, 0.62), 0.62, 0.02, 1.6)
    return cut(rise(even(stack((fall, 0, 0), (sing, 0, -7))), 0.62, 0.02, 1.5), 0.66, 0.12)


def astra_wybuch(i):
    """The deep blow, the chord it was all leading to, and glass that keeps falling."""
    blow = eq(take("astra_wybuch", 0), (40, -14), (90, -1), (250, 4), (1000, 5), (4000, 4), (10000, -4))
    second = eq(take("astra_wybuch", 1), (40, -20), (90, -5), (250, 2), (1000, 5), (4000, 4), (10000, -4))
    chord = stack(*[(glass(n, 2.6, 1.0), 0.018 * k, -1.2 * k) for k, n in enumerate((C / 4, C / 2, G / 2, C, E, B, C * 2))])
    debris = eq(take("astra_wybuch", 2)[length(0.5):length(2.7)], *AIR)
    return cut(tail(stack((tick(250, 8000, 0.012), 0, 2), (thud(44, 0.3), 0, 2), (thud(66, 0.16), 0.012, 1), (blow, 0, 1), (second, 0.02, -3), (chord, 0.02, -4),
                          (debris * shape(len(debris), 0.3, 1.4), 0.4, -7), (dust(0, 0, 1.5), 0.9, -12)), 0.6, 0.14), 3.3, 0.6)


SWINGS = {"astra_naciag": 0.14, "astra_napiecie": 0.38, "astra_orbita": 0.2, "astra_otwarcie": 0.3, "astra_spadek": 0.62}
FILES = {astra_naciag: 1, astra_strzal: 3, astra_nuta: 1, astra_akord: 1, astra_trafienie: 3, astra_napiecie: 1, astra_promien: 1, astra_orbita: 1, astra_otwarcie: 1,
         astra_ulewa: 3, astra_linia: 1, astra_spadek: 1, astra_wybuch: 1}
