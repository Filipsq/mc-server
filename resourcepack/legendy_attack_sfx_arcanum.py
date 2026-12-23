"""ARCANUM, the Archmage's Staff: one note goes into the crystal and three come out.

White light is a single tone here and colours are a chord: the shot that is split starts in unison and spreads, the two
spirals start apart and meet, the ray opens into a fan of eight notes. Everything sings on D, F sharp, A and C sharp. The
gold around the crystal is a lock: it turns smoothly and falls into place with a click one can feel.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

import legendy_sfx as sfx
from legendy_attack_sfx import at_peak, eq, even, flip, piece, rise, slam, stack, take, theirs, thud, tick
from legendy_sfx import SR, clock, cut, decay, length, mix, noise, pitched, shape, sweep, tail

TAKES = {
    "arcanum_krysztal": (1.2, "Large quartz crystal struck once, clear hard mineral ring, close, dry", (0, 1, 2)),
    "arcanum_spiew": (2.4, "Crystal singing bowl rubbed at the rim, steady pure glassy tone, bright", (0, 1)),
    "arcanum_kostur": (0.8, "Wooden staff with metal rings swung forward, airy whoosh and a faint metallic rattle, close, dry", (0, 1)),
    "arcanum_iskra": (0.7, "Short magic bolt fired, crisp bright energy zap with an airy tail, dry", (0, 1, 2)),
    "arcanum_pekniecie": (0.8, "Thick block of ice cracking, sharp bright fracture, close, dry", (0, 1)),
    "arcanum_wybuch": (2.2, "Giant crystal exploding, deep blast and bright glass shards raining on stone", (0, 1)),
    "arcanum_zapadka": (0.6, "Heavy bank vault dial snapping into place once, solid precise metal clunk, close, dry", (0, 1, 2)),
    "arcanum_obrot": (1.0, "Large clockwork rings turning quickly, smooth ratcheting brass gears, close, dry", (0, 1)),
    "arcanum_promien": (3.0, "Continuous bright energy beam, steady electric crystalline buzz, high and airy, no music", (0, 1)),
    "arcanum_trafienie": (0.5, "Magic energy hitting armor, short punchy impact with a crystal sparkle, dry", (0, 1, 2)),
    "arcanum_chor": (3.0, "Many glass harmonicas swelling together slowly, ethereal bright shimmer, rising", (0, 1)),
    "arcanum_uderzenie": (1.6, "Pillar of light slamming into a stone floor, deep punch with a bright sizzling tail", (0, 1)),
}

D, FIS, A, CIS = 1174.7, 1480.0, 1760.0, 2217.5
SHARDS = ((250, -18), (900, -4), (2500, 3), (7000, 3), (12000, -4), (16000, -14))
SPARK = ((90, -16), (300, 0), (1200, 4), (5000, 2), (11000, -5), (16000, -14))
BRASS = ((60, -14), (180, 0), (700, 4), (2500, 5), (7000, 0), (12000, -8))
DEEP = ((40, -10), (80, 2), (250, 6), (1000, 6), (4000, 2), (10000, -8))


def voice(track):
    """A glass that is rubbed, not struck: almost a pure tone. `track` is its frequency in every sample."""
    turn = 2 * np.pi * np.cumsum(track) / SR
    return np.sin(turn) + 0.16 * np.sin(2.004 * turn + 1) + 0.1 * np.sin(3.02 * turn + 2) + 0.05 * np.sin(5.4 * turn)


def sung(note, seconds, beat=5.0):
    """One steady note; two glasses a hair apart make it shimmer."""
    t = clock(seconds)
    return 0.7 * voice(np.full(len(t), note)) + 0.35 * voice(np.full(len(t), note + beat))


def move(first, last, seconds, time):
    """A note that leaves `first` at once and settles on `last`."""
    return voice(first * (last / first) ** (1 - np.exp(-clock(seconds) / time)))


def struck(note, seconds, rings=0.3):
    """Quartz: a hard short ring, the high partials gone first."""
    t = clock(seconds)
    out = np.zeros(len(t))
    for ratio, loud, long in ((1, 1.0, 1.0), (2.41, 0.4, 0.5), (3.9, 0.3, 0.3), (6.2, 0.16, 0.16)):
        if note * ratio < 15000:
            out += loud * np.sin(2 * np.pi * note * ratio * t) * np.exp(-t / (rings * long))
    return out * np.minimum(1, t / 0.0008)


def quartz(k, pitch=1.0):
    """The recorded crystal, for the touch of it; its long ring is left to the notes."""
    knock = eq(pitched(take("arcanum_krysztal", k), pitch), *SHARDS)
    return knock * decay(len(knock), 0.09)


def bolt(k, pitch=1.0, seconds=0.5):
    """Light leaves the staff."""
    zap = eq(pitched(take("arcanum_iskra", k % 3), pitch), *SPARK)[: length(seconds)]
    return zap * decay(len(zap), seconds * 0.4)


def swung(k, top, pitch=1.0):
    """The staff goes through the air."""
    return at_peak(eq(pitched(take("arcanum_kostur", k % 2), pitch), (120, -14), (400, 0), (1500, 4), (5000, 0), (11000, -8)), top)


def glitter(seconds, count, low=1.0, bunch=1.4):
    """Bits of glass that fall on stone, each on a note of the chord."""
    return sfx.grains(seconds, count, lambda k: struck(low * (D, FIS, A, CIS)[k % 4] * (2 if k % 3 else 3), 0.16, 0.03 + 0.012 * (k % 3)) * sfx.rng.uniform(0.15, 1) ** 1.6, bunch)


def arcanum_luk(i):
    """A single tone enters the crystal and comes out as three."""
    fan = stack(*[(move(A, note, 0.5, 0.045) * decay(length(0.5), 0.15), 0, loud) for note, loud in ((A * 1.335, -2), (A, 0), (A * 0.667, -1))])
    return cut(tail(stack((swung(0, 0.12), 0, -5), (sung(A, 0.16) * shape(length(0.16), 0.12, 0.02), 0, -10), (tick(1200, 9000, 0.002), 0.15, -3), (bolt(0), 0.15, 0),
                          (quartz(1, 1.057), 0.15, -4), (thud(150, 0.03), 0.15, -5), (fan, 0.152, -3)), 0.3, 0.1), 0.75, 0.5)


def arcanum_spirala(i):
    """The note runs in circles while it flies away."""
    t = clock(0.55)
    round_ = voice(D * 2 ** (2.2 * np.sin(2 * np.pi * 9 * t) / 12)) * (0.65 + 0.35 * np.cos(2 * np.pi * 9 * t)) * decay(len(t), 0.18)
    return cut(tail(stack((swung(1, 0.12), 0, -5), (tick(1200, 9000, 0.002), 0.15, -3), (bolt(1), 0.15, 0), (quartz(0, 1.1), 0.15, -6), (thud(140, 0.03), 0.15, -5), (round_, 0.152, -3)), 0.3, 0.1), 0.78, 0.5)


def arcanum_helisa(i):
    """Two notes start far apart, go round each other and meet on one."""
    t = clock(0.62)
    apart = 7 * np.exp(-t / 0.2) * np.cos(2 * np.pi * 6.5 * t)
    both = (voice(A * 2 ** (apart / 12)) + voice(A * 2 ** (-apart / 12))) * np.where(t < 0.36, 1, np.exp(-(t - 0.36) / 0.07)) * np.exp(-t / 0.5)
    return cut(tail(stack((swung(0, 0.13, 0.86), 0, -4), (tick(900, 9000, 0.003), 0.15, -2), (bolt(2, 0.9), 0.15, 0), (bolt(0, 1.2), 0.17, -4), (thud(118, 0.045), 0.15, -2), (both, 0.152, -2), (quartz(2, 0.95), 0.15, -5)), 0.35, 0.12), 0.95, 0.5)


def arcanum_trafienie(i):
    """A hard bright blow and a splinter of glass."""
    hit = eq(take("arcanum_trafienie", i), *DEEP)[: length(0.3)]
    return cut(stack((tick(1400, 9000, 0.0018), 0, -3), (thud((136, 150, 124)[i], 0.034), 0, 0), (hit * decay(len(hit), 0.09), 0, -1),
                     (eq(theirs("punch", 0, 0.18, 0.01), (60, -12), (200, 1), (2000, 0), (8000, -12)), 0, -6), (quartz(i, (1.057, 0.94, 1.2)[i]), 0.002, -3), (struck((A, D, FIS)[i] * 2, 0.2, 0.05), 0.003, -9)), 0.3, 0.5)


def arcanum_rozprysk(i):
    """A shard breaks into colours."""
    crack = eq(piece(take("arcanum_pekniecie", 0), (0.0, 0.27)[i], (0.16, 0.45)[i]), *SHARDS)
    return cut(tail(stack((tick(1600, 9000, 0.002), 0, -4), (crack, 0, 0), (quartz(1 - i, 1.3), 0, -4), (glitter(0.45, 9, 1.0, 1.8), 0.02, -5)), 0.25, 0.12), 0.6, 0.5)


def arcanum_krysztal(i):
    """It grows out of the floor: ice that creaks faster and faster, and a note that climbs an octave."""
    t = clock(0.42)
    climb = voice(D / 4 * 2 ** (np.clip(t / 0.35, 0, 1) ** 1.4)) + 0.6 * voice(A / 4 * 2 ** (np.clip(t / 0.35, 0, 1) ** 1.4))
    cracks = [(quartz(int(k) % 3, 0.7 + 0.09 * k), 0.35 * (k / 9) ** 0.62, -9 + 0.9 * k) for k in range(1, 9)]
    ice = eq(flip(take("arcanum_pekniecie", 1)[length(0.08):length(0.5)]), *SHARDS)
    return cut(rise(stack((climb, 0, 0), (stack(*cracks), 0, -2), (ice, 0, -5), (rise(sweep(noise(0.42), 300, 3200, 0.6), 0.35, 0.03, 1.8), 0, -6)), 0.35, 0.05, 1.2), 0.42, 0.2)


def arcanum_pekniecie(i):
    """The great crystal splits."""
    split = eq(take("arcanum_pekniecie", 0), (90, -8), (300, 2), (1500, 5), (6000, 2), (12000, -6))
    low = eq(pitched(take("arcanum_pekniecie", 1)[length(0.09):], 0.6), (60, -8), (200, 3), (1200, 4), (5000, -2), (11000, -10))
    return cut(stack((tick(900, 9000, 0.004), 0, 2), (split, 0, 1), (low * decay(len(low), 0.14), 0, 0), (thud(96, 0.06), 0, 0), (quartz(1, 0.53), 0, -1), (struck(CIS / 2, 0.3, 0.06), 0, -8)), 0.42, 0.5)


def arcanum_wybuch(i):
    """It bursts: a blow with weight, the whole chord, and glass that comes down over the hall."""
    blast = eq(take("arcanum_wybuch", 0), (40, -12), (90, 0), (250, 5), (1000, 6), (4000, 4), (10000, -4))
    chord = stack(*[(struck(note, 1.6, 0.5), 0.006 * k, -1.4 * k) for k, note in enumerate((D / 4, A / 4, D / 2, FIS / 2, CIS, D * 2))])
    debris = eq(take("arcanum_wybuch", 0)[length(0.35):length(1.9)], *SHARDS)
    return cut(tail(stack((tick(300, 8000, 0.009), 0, 2), (thud(52, 0.2), 0, 2), (thud(84, 0.1), 0.006, 1), (blast, 0, 1), (slam(0.5), 0, -4), (chord, 0.004, -3), (debris * shape(len(debris), 0.12, 1.1), 0.2, -7), (glitter(1.3, 26, 1.0, 1.3), 0.12, -7)), 0.5, 0.14), 2.0, 0.6)


def arcanum_krag(i):
    """Gold rings begin to turn."""
    gears = rise(even(eq(take("arcanum_obrot", 0), *BRASS)), 0.25, 0.1, 1.5)
    return cut(stack((gears, 0, 0), (rise(sung(D / 4, 0.5, 2) + 0.7 * sung(A / 4, 0.5, 2), 0.25, 0.12, 1.4), 0, -4), (rise(sweep(noise(0.4), 400, 2600, 0.5), 0.25, 0.06, 1.6), 0, -8)), 0.42, 0.4)


def arcanum_zapadka(i):
    """A dial falls into place."""
    clunk = eq(take("arcanum_zapadka", (1, 2, 1)[i]), *BRASS)
    wheel = eq(piece(take("arcanum_obrot", 1), (0.1, 0.34, 0.56)[i], (0.3, 0.54, 0.76)[i], 0.12), *BRASS)
    return cut(tail(stack((tick(700, 8000, 0.003), 0, 0), (at_peak(clunk, 0.004), 0, 0), (pitched(at_peak(clunk, 0.004), 0.62), 0.002, -3), (thud(104, 0.05), 0, 0), (slam(0.2), 0, -7), (struck(D / 2, 0.6, 0.16), 0.002, -5), (struck(A, 0.4, 0.1), 0.004, -9), (wheel, 0.05, -11)), 0.3, 0.1), 0.62, 0.5)


def arcanum_promien(i):
    """White light: it hums, and it is still there when the last colour has come out."""
    n = length(1.75)
    hiss = even(eq(take("arcanum_promien", 0), (300, -14), (1000, -2), (3000, 2), (7000, -6), (12000, -16)))[length(0.3):length(2.05)]
    bowl = even(eq(pitched(take("arcanum_spiew", 1)[length(0.28):], 0.905), (150, -16), (290, 0), (900, 0), (4000, -6)))[: length(1.0)]
    bowl = bowl * np.minimum(1, np.minimum(np.arange(len(bowl)), np.arange(len(bowl))[::-1]) / length(0.25))
    bowl = mix((bowl, 0, 1), (bowl, 0.75, 1))[:n]
    t = clock(1.75)[:n]
    held = np.where(t < 0.2, (t / 0.2) ** 2 * 0.8, 1) * np.where(t < 1.4, 1, np.exp(-(t - 1.4) / 0.09))
    song = (sung(D / 2, 1.75, 7)[:n] + 0.6 * sung(A / 2, 1.75, 6)[:n]) * (0.8 + 0.2 * np.sin(2 * np.pi * 13.3 * t))
    return cut(stack((stack((hiss, 0, -4), (bowl, 0, -5), (song, 0, 0), (sweep(noise(1.75), 1400, 1700, 0.4)[:n], 0, -11)) * held, 0, 0), (bolt(1, 0.7), 0.2, 1), (tick(600, 9000, 0.004), 0.2, 0), (thud(92, 0.08), 0.2, 1)), 1.72, 0.2)


def arcanum_barwa(i):
    """One more colour comes out of the glass: the note D."""
    return cut(tail(stack((tick(1500, 9000, 0.002), 0, -4), (struck(D, 0.6, 0.18), 0, 0), (sung(D, 0.35, 6) * decay(length(0.35), 0.11), 0, -5), (bolt(1, 1.25, 0.25), 0, -5), (thud(170, 0.025), 0, -8)), 0.3, 0.12), 0.7, 0.5)


def arcanum_wyrok(i):
    """All the glass of the hall begins to sing; six crystals leave the claws one after another, and the seal closes."""
    choir = rise(even(eq(at_peak(take("arcanum_chor", 1), 1.0), (120, -12), (300, 0), (1200, 4), (5000, 2), (11000, -8))), 0.88, 0.05, 1.7)
    notes = stack(*[(rise(sung(note, 1.0, 4 + k), 0.88 - 0.1 * k, 0.05, 1.8), 0.1 * k, -1.5 * k) for k, note in enumerate((D / 4, A / 4, D / 2, FIS / 2, CIS / 2, D))])
    leave = [(stack((struck(note, 0.35, 0.1), 0, 0), (quartz(k % 3, 1.2), 0, -4)), 0.45 + 0.03 * k, -3 + 0.4 * k) for k, note in enumerate((D / 2, FIS / 2, A / 2, D, FIS, A))]
    lock = eq(take("arcanum_zapadka", 1), *BRASS)
    return cut(stack((choir, 0, -2), (notes, 0, 0), (stack(*leave), 0, -2), (at_peak(lock, 0.004), 0.795, -3), (rise(eq(take("arcanum_obrot", 1), *BRASS), 0.8, 0.05, 1.4), 0, -9)), 0.95, 0.08)


def arcanum_kolumna(i):
    """One crystal, one verdict: a ray that lands."""
    under = eq(take("arcanum_uderzenie", i % 2), (30, -16), (55, 0), (120, 4), (500, 8), (2500, 10), (9000, 4))
    ray = bolt(i, 0.62, 0.7)
    fry = eq(take("arcanum_promien", i % 2)[length(0.2 + 0.3 * i):length(0.9 + 0.3 * i)], (300, -12), (1000, 0), (3500, 2), (8000, -8), (13000, -18))
    return cut(tail(stack((tick(400, 9000, 0.006), 0, 1), (thud((66, 60, 72)[i], 0.14), 0, 2), (thud(110, 0.06), 0, 1), (under * decay(len(under), 0.3), 0, -3), (slam(0.4), 0, -3), (ray, 0, 0),
                          (stack((struck(D / 2, 0.9, 0.3), 0, 0), (struck(A / 2, 0.9, 0.24), 0.004, -2), (struck(FIS, 0.7, 0.16), 0.008, -5)), 0.002, -2), (quartz(i, 0.7), 0, -3), (fry * decay(len(fry), 0.2), 0.03, -8)), 0.4, 0.13), 1.0, 0.55)


def arcanum_zamkniecie(i):
    """The lock closes, and the chord it was all built on stands for a moment."""
    clunk = eq(take("arcanum_zapadka", 2), *BRASS)
    chord = stack(*[(struck(note, 1.8, 0.7), 0.012 * k, -1.2 * k) for k, note in enumerate((D / 4, A / 4, D / 2, FIS / 2, A / 2, D, FIS, D * 2))])
    return cut(tail(stack((tick(500, 8000, 0.004), 0, 0), (at_peak(clunk, 0.004), 0, 1), (pitched(at_peak(clunk, 0.004), 0.55), 0.002, 0), (thud(78, 0.09), 0, 1), (at_peak(eq(take("arcanum_zapadka", 1), *BRASS), 0.004), 0.09, -2),
                          (chord, 0.004, 0), (glitter(0.9, 12, 1.0, 1.2), 0.15, -12)), 0.5, 0.14), 1.7, 0.55)


SWINGS = {"arcanum_luk": 0.15, "arcanum_spirala": 0.15, "arcanum_helisa": 0.15, "arcanum_krysztal": 0.35, "arcanum_krag": 0.25, "arcanum_wyrok": 0.88}
FILES = {arcanum_luk: 1, arcanum_spirala: 1, arcanum_helisa: 1, arcanum_trafienie: 3, arcanum_rozprysk: 2, arcanum_krysztal: 1, arcanum_pekniecie: 1, arcanum_wybuch: 1, arcanum_krag: 1,
         arcanum_zapadka: 3, arcanum_promien: 1, arcanum_barwa: 1, arcanum_wyrok: 1, arcanum_kolumna: 3, arcanum_zamkniecie: 1}
