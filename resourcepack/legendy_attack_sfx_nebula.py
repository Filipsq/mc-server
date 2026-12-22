"""NEBULA, the Sword of the Galaxy: things so large that they are heard as low, slow air.

A planet hums and its tone falls as it goes by, gas unfolds with a chord that climbs, and stars are small clear notes, always the
same five, that stay behind when the noise is over. The black hole is a tone that rises and never arrives (every octave that leaves
at the top comes in again at the bottom), it breaks off, and what follows two breaths of silence is the loudest thing this blade does.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

from legendy_attack_sfx import at_peak, bend, drive, dull, eq, even, flip, piece, rise, rubble, slam, slash, snap, stack, take, theirs, thud, tick
from legendy_sfx import clock, cut, decay, grains, length, noise, pitched, ring, rng, shape, sweep, tail, tone

TAKES = {
    "nebula_ciecie": (0.8, "Sword slash dragging a soft shimmering tail behind it, wide airy whoosh with sparkling particles, close, dry", (0, 1, 2)),
    "nebula_przelot": (1.1, "Large round stone flying past the ear very fast, deep doppler whoosh, close, dry", (0, 1)),
    "nebula_gaz": (1.6, "Cloud of glowing gas unfolding quickly, soft swelling whoosh with a bright hiss, close", (0, 1)),
    "nebula_zaplon": (0.6, "Small gas flame igniting with a bright pop and a short sparkle, close, dry", (0, 1)),
    "nebula_nova": (1.6, "Star exploding, bright powerful blast with shimmering glassy debris, close", (0, 1)),
    "nebula_kometa": (1.6, "Burning icy rock rushing past, roaring whoosh with crackling ice, bright, close", (0, 1)),
    "nebula_skala": (1.3, "Huge boulder smashing into a stone floor, cracking rock and flying gravel, bright, close", (0, 1)),
    "nebula_glazy": (3.0, "Heavy stones circling through the air around the listener, steady rotating whooshes, no music", (0,)),
    "nebula_stuk": (0.5, "Rock hitting rock hard, one dry solid knock with small chips, close", (0, 1, 2)),
    "nebula_ssanie": (3.0, "Enormous suction, air and debris pulled into a hole, roaring inward wind that rises, no music", (0,)),
    "nebula_dziura": (3.0, "Deep humming energy vortex spinning, resonant metallic drone, steady, no music", (0,)),
    "nebula_wybuch": (2.6, "Colossal explosion with a bright crack, flying debris and a long rolling echo", (0, 1)),
    "nebula_trafienie": (0.5, "Heavy sword hit on armor with a small electric sparkle, solid quick thud, dry", (0, 1, 2)),
}

NOTES = (587.33, 659.26, 739.99, 880.0, 987.77)  # D E F# A B: nothing in it wants to go anywhere
AIR = ((60, -18), (150, -5), (400, 2), (1200, 5), (4000, 3), (9000, -2), (14000, -12))
DEEP = ((45, -10), (100, -2), (250, 3), (700, 7), (2000, 7), (5000, 2), (11000, -8))
ROCK = ((60, -12), (160, -1), (600, 3), (2500, 4), (7000, -3), (12000, -14))
SHINE = ((300, -24), (900, -6), (2500, 1), (6000, 3), (11000, -1), (15000, -12))


def star(k, seconds=0.5, high=1, time=0.12):
    """One star: a clear note with a slow shimmer, because it is two notes that are almost the same."""
    f = NOTES[k % 5] * high * (1 + k // 5)
    return ring(seconds, [(f, 1), (f * 1.004, 0.8), (f * 2.003, 0.35), (f * 3.01, 0.14)], time) * shape(length(seconds), 0.004, 0.2, max(0.0, seconds - 0.21))


def stars(seconds, count, high=2, bunch=1.0, time=0.07):
    """A sky that lights up: many of them, at moments nobody can guess."""
    return grains(seconds, count, lambda k: star(3 * k, 5 * time, high * (1 + k % 2), time) * rng.uniform(0.3, 1), bunch)


def hum(seconds, freq, last=None, by=None, fall=0.16):
    """Something huge that turns. `last` is where its pitch ends; `by` is the moment it goes past, when its pitch falls."""
    t = clock(seconds)
    way = freq * ((last or freq) / freq) ** (t / seconds)
    if by is not None:
        way = way * (1 - fall * np.tanh((t - by) / 0.05))
    return drive(sum(a * tone(way * r) for r, a in ((1, 1), (1.008, 0.8), (1.5, 0.6), (2.003, 0.5), (3.01, 0.3), (4.02, 0.18))), 1.7)


def endless(seconds, turns):
    """A tone that rises for ever: octaves stacked on each other, faded out at the top and in at the bottom."""
    t = clock(seconds)
    out = np.zeros(len(t))
    for k in range(6):
        place = (k + turns * t / seconds) % 6
        out += tone(55 * 2 ** place) * np.sin(np.pi * place / 6) ** 2
    return out


def swing(k, peak, pitch=1.0):
    """The blade and the dust of stars behind it."""
    air = at_peak(eq(pitched(take("nebula_ciecie", k % 3), pitch), *SHINE), peak)
    body = at_peak(eq(pitched(piece(take("nebula_gaz", 0), 0.02, 0.8), 1.35 * pitch), *DEEP), peak)
    return stack((air, 0, -3), (body, 0, 0), (rise(sweep(noise(peak + 0.3), 260 * pitch, 1500 * pitch, 0.5), peak, 0.16, 1.7), 0, -3), (at_peak(slash(k % 3, 0.12), peak), 0, -7))


def passing(k, peak, pitch=1.0, seconds=0.6):
    """A world that flies past the ear."""
    wind = at_peak(eq(pitched(take("nebula_przelot", k % 2), pitch), *DEEP), peak)
    near = at_peak(eq(bend(piece(take("nebula_kometa", 1), 0.02, 0.8), 1.5 * pitch, 1.0 * pitch), *AIR), peak)
    voice = hum(seconds, 98 * pitch, by=peak) * rise(np.ones(length(seconds)), peak, 0.3, 1.6)
    return cut(stack((wind, 0, 0), (near, 0, -3), (rise(sweep(noise(seconds), 1900 * pitch, 420 * pitch, 0.5), peak, 0.14, 1.8), 0, -5), (voice, 0, -4)), seconds, 0.4)


def nebula_ogon(i):
    """A cut that drags a tail of gas, and a few stars that stay in the air behind it."""
    pitch = (1.0, 0.93, 1.07)[i]
    return cut(tail(stack((swing(i, 0.1, pitch), 0, 0), (hum(0.5, 110 * pitch, 146.8 * pitch) * rise(np.ones(length(0.5)), 0.1, 0.4, 1.4), 0, -7), (thud((92, 86, 98)[i], 0.06), 0.1, -5), (stars(0.55, 7, 2, 1.3), 0.12, -13), (star(3 * i, 0.5, 2), 0.11, -13)), 0.3, 0.1), 0.8, 0.5)


def nebula_planeta(i):
    """Played twice for the two planets, the second time a little higher."""
    return cut(stack((passing(i, 0.15, (1.0, 0.95)[i]), 0, 0), (thud((78, 74)[i], 0.07), 0.145, -5), (star(3 + i, 0.4, 1), 0.15, -15)), 0.6, 0.45)


def nebula_skrzydla(i):
    """Two arms of a galaxy open: the gas swells, and under it a chord climbs by a fifth."""
    gas = at_peak(eq(pitched(take("nebula_gaz", 0), (1.12, 1.04)[i]), *DEEP), 0.15)
    hiss = at_peak(eq(pitched(take("nebula_gaz", 1), 1.5), *AIR), 0.18)
    climb = np.zeros(length(0.95))
    for n, f in enumerate((73.42, 110.0, 146.83, 220.0)):
        climb += hum(0.95, f, f * 1.498) * (1, 0.8, 0.6, 0.4)[n]
    climb = climb * rise(np.ones(len(climb)), 0.16, 0.7, 1.2)
    return cut(tail(stack((gas, 0, 0), (hiss, 0, -4), (swing(i + 1, 0.15, 0.82), 0, -1), (climb, 0, -4), (thud((64, 60)[i], 0.11), 0.15, -1), (stars(0.9, 12, 1, 0.9), 0.16, -12)), 0.4, 0.12), 1.2, 0.5)


def nebula_zaplon(i):
    """One of five stars is lit. The pitch of each comes from dzwieki.yml, so that together they are a chord."""
    pop = eq(take("nebula_zaplon", i), (90, -10), (250, 0), (1200, 4), (5000, 4), (11000, -3))[: length(0.22)]
    return cut(stack((pop, 0, 0), (tick(2500, 11000, 0.003), 0.008, -8), (star(0, 0.42, 1), 0.012, -3), (star(0, 0.42, 4, 0.06), 0.012, -12)), 0.45, 0.5)


def nebula_nowa(i):
    """All five of them burst at once, and their light flies apart."""
    burst = eq(take("nebula_nova", i), (60, -6), (160, 0), (700, 5), (2500, 4), (7000, 0), (13000, -8))
    ring_ = stack(*[(star(k, 0.9, 1, 0.3), 0.012 * k, -k) for k in range(5)])
    return cut(tail(stack((rise(sweep(noise(0.05), 700, 5000, 0.5), 0.05, 0.01, 2), 0, -9), (tick(1500, 9000, 0.006), 0.05, 1), (at_peak(burst, 0.02), 0.035, 2), (slam(0.6), 0.03, -4), (thud((62, 57)[i], 0.1), 0.045, 1),
                          (at_peak(eq(take("nebula_wybuch", 1), *ROCK), 0.02)[: length(0.8)], 0.035, -6), (ring_, 0.06, -8), (stars(0.9, 16, 2, 0.8), 0.12, -13)), 0.45, 0.12), 1.45, 0.55)


def nebula_kometa(i):
    """A rock that leaves: it roars past, drags its tone down behind it, and its ice crackles."""
    roar = at_peak(eq(pitched(take("nebula_kometa", i), (1.3, 1.1)[i]), *DEEP), 0.15)
    away = dull(roar, 9000, 700, 0.8)
    ice = grains(0.8, 26, lambda k: tick(2800 + 400 * (k % 5), 9000 + 900 * (k % 4), 0.002 + 0.001 * (k % 3)) * rng.uniform(0.2, 1) ** 2, 1.2)
    return cut(stack((away, 0, 0), (at_peak(slash(2, 0.14), 0.15), 0, -5), (hum(0.95, 116, 70, by=0.17, fall=0.12) * rise(np.ones(length(0.95)), 0.15, 0.7, 1.5), 0, -5), (thud(66, 0.09), 0.145, -1), (rise(sweep(noise(0.7), 2600, 300, 0.5), 0.15, 0.4, 1.8), 0, -5), (ice, 0.12, -12), (stars(0.7, 7, 2), 0.2, -15)), 0.98, 0.55)


def nebula_krater(i):
    """The comet comes down: stone on stone, ice that breaks, and the hole it leaves."""
    rock = at_peak(eq(take("nebula_skala", i), *ROCK), 0.02)
    ice = grains(0.7, 14, lambda k: ring(0.16, [(2300 + 370 * (k % 6), 1), (4900 + 610 * (k % 5), 0.6), (8100 + 500 * (k % 3), 0.3)], 0.02) * rng.uniform(0.3, 1), 1.5)
    return cut(tail(stack((tick(900, 7000, 0.006), 0, -2), (rock, 0, 0), (slam(0.8), 0, 0), (thud((46, 43)[i], 0.19), 0, 2), (snap(i, 0.8), 0, -2), (at_peak(eq(take("nebula_wybuch", i), *ROCK), 0.03)[: length(1.2)], 0, -2), (ice, 0.03, -9), (rubble(i, 0.1, 1.3, 2), 0.2, -9), (star(1, 0.9, 1, 0.3), 0.02, -15)), 0.5, 0.12), 1.7, 0.5)


def nebula_gasnie(i):
    """The comet burns up in the air because it met nothing."""
    puff = dull(eq(piece(take("nebula_gaz", 1), 0.26, 0.9), *AIR), 7000, 900)
    return cut(stack((puff, 0, 0), (star(4, 0.4, 2, 0.1), 0, -10), (star(2, 0.4, 2, 0.1), 0.09, -12), (star(0, 0.5, 2, 0.12), 0.18, -13)), 0.62, 0.5)


def nebula_pas(i):
    """The whole belt: six rounds of heavy stones, each loudest when a boulder goes past, with the air they push ahead of them."""
    seconds = 1.72
    t = clock(seconds)
    rounds = np.clip((t - 0.02) / 0.08, 0, 1) * np.where(t < 1.4, 1, np.exp(-(t - 1.4) / 0.1))
    beat = 0.45 + 0.55 * np.cos(np.pi * (t - 0.1) / 0.25) ** 4
    stones = even(eq(pitched(take("nebula_glazy", 0), 1.35), (60, -14), (150, -2), (500, 4), (2000, 6), (6000, 0), (12000, -12)), 0.12)[: len(t)]
    turning = np.pad(stones, (0, len(t) - len(stones))) * beat * rounds
    winds = stack(*[(passing(k, 0.12, (1.0, 1.12, 0.94, 1.2, 0.9, 1.06)[k], 0.34), max(0.0, 0.25 * k - 0.02), -1.2 * (k % 2)) for k in range(6)])
    low = hum(seconds, 82.4, 92.5) * beat * rounds
    dust = grains(1.5, 40, lambda k: tick(1500 + 300 * (k % 5), 6000 + 700 * (k % 4), 0.002 + 0.001 * (k % 3)) * rng.uniform(0.2, 1) ** 2)
    return cut(stack((turning, 0, 0), (winds, 0, 0), (low, 0, -5), (dust, 0.05, -14)), seconds, 0.2)


def nebula_stuk(i):
    """A boulder hits somebody, or only the ground."""
    knock = eq(pitched(take("nebula_stuk", (0, 2, 0)[i]), (0.8, 0.7, 0.95)[i]), (80, -6), (250, 2), (1200, 5), (4000, 5), (10000, -4))[: length(0.13)]
    chips = eq(piece(take("nebula_stuk", 1), 0.05, 0.3), (400, -20), (1500, -2), (5000, 0), (10000, -8))
    return cut(stack((tick(900, 6000, 0.004), 0, -4), (at_peak(knock, 0.008), 0, 0), (snap(i, (0.9, 0.8, 1.05)[i], 6), 0, -2), (thud((88, 80, 96)[i], 0.06), 0, 0), (chips, 0.02, -13)), 0.34, 0.5)


def nebula_dziura(i):
    """The hole opens with a gulp, pulls for two seconds with a tone that rises for ever, swallows itself and is gone in the middle of it."""
    seconds, gulp, shut = 2.76, 0.65, 2.76
    t = clock(seconds)
    pull = even(eq(bend(piece(take("nebula_ssanie", 0), 0.1, 1.98, 0.02), 0.62, 0.86), (70, -12), (200, 0), (700, 5), (2500, 5), (7000, 1), (12000, -8)), 0.2)
    pull = np.pad(pull, (0, max(0, len(t) - len(pull))))[: len(t)]
    drone = even(eq(bend(piece(take("nebula_dziura", 0), 0.25, 1.95, 0.02), 0.55, 0.75), *DEEP), 0.2)
    drone = np.pad(drone, (0, max(0, len(t) - len(drone))))[: len(t)]
    beat = 1 - 0.32 * np.abs(np.sin(np.pi * (t - gulp) / 0.2)) * (t > gulp)
    grow = np.interp(t, (0, 0.2, gulp - 0.03, gulp + 0.08, 2.3, 2.62, shut - 0.03, shut), (0, 0.12, 0.5, 0.72, 0.86, 1.0, 1.0, 0))
    open_ = stack((slam(0.7), 0, 0), (thud(40, 0.26), 0, 2), (flip(eq(take("nebula_wybuch", 1), *ROCK))[-length(0.4):], -0.0, -20), (hum(0.8, 73.4, 49) * decay(length(0.8), 0.25), 0, -1))
    last = rise(sweep(noise(0.5), 500, 5200, 0.35), 0.47, 0.02, 2.2)
    return cut(stack((pull * beat * grow, 0, 1), (drone * beat * grow, 0, -1), (endless(seconds, 2.4) * grow, 0, -5), (hum(seconds, 55, 82.4) * beat * grow, 0, -3), (rise(sweep(noise(0.65), 300, 2600, 0.4), 0.62, 0.02, 2.4), 0, -4),
                      (open_, gulp, 1), (last, shut - 0.5, -1), (stars(1.9, 14, 2), 0.7, -17)), seconds, 0.006)


def nebula_galaktyka(i):
    """Two breaths of nothing with one point of light in them, and then a galaxy is born."""
    point = star(4, 0.2, 4, 0.5) * np.interp(clock(0.2), (0, 0.02, 0.17, 0.2), (0, 1, 0.7, 0))
    blast = stack((tick(700, 9000, 0.007), 0, 0), (slam(1.3), 0, 2), (thud(38, 0.32), 0, 3), (drive(thud(76, 0.2), 2.2), 0, 0), (at_peak(eq(take("nebula_wybuch", 0), (50, -4), (200, 2), (900, 6), (4000, 5), (10000, -3)), 0.03), 0, 1), (at_peak(eq(take("nebula_wybuch", 1), (50, -2), (200, 2), (900, 6), (4000, 5)), 0.02), 0, 0),
                  (at_peak(eq(take("nebula_nova", 1), *AIR), 0.02), 0, -1), (snap(1, 0.7), 0, -2), (at_peak(eq(take("nebula_skala", 0), *ROCK), 0.03), 0.02, -4), (rise(sweep(noise(1.4), 3800, 160, 0.5), 0.03, 1.2, 1), 0, -3))
    t = clock(2.7)
    sky = sum(tone(np.full(len(t), f) * (1 + d)) * a * np.exp(-t / fade) for f, a, fade in ((146.83, 1, 1.0), (220.0, 0.8, 1.0), (293.66, 0.7, 0.9), (440.0, 0.5, 0.8), (739.99, 0.35, 0.7), (987.77, 0.25, 0.6)) for d in (0, 0.0035)) * shape(len(t), 0.06, 0.9, 1.8)
    return cut(tail(stack((point, 0, -16), (blast, 0.2, 0), (sky, 0.22, -6), (stars(2.3, 40, 2, 0.8, 0.09), 0.3, -11)), 0.7, 0.12), 3.0, 0.45)


def nebula_trafienie(i):
    """Steel, and through the cut one hears how much room there is behind it."""
    body = eq(take("nebula_trafienie", i), (90, -8), (260, 2), (900, 5), (3500, 1), (9000, -5))[: length(0.24)]
    fist = eq(theirs("punch", 0, 0.22, 0.01), (50, -8), (130, 0), (2000, -1), (8000, -14))
    return cut(stack((tick(800, 7000, 0.004), 0, -4), (at_peak(body, 0.012), 0, 0), (fist, 0, -3), (thud((92, 84, 102)[i], 0.06), 0, 1), (star((3, 1, 4)[i], 0.36, 2, 0.09), 0.01, -9), (eq(sweep(noise(0.25), 1800, 400, 0.5) * decay(length(0.25), 0.07), *AIR), 0.02, -9)), 0.4, 0.5)


SWINGS = {"nebula_ogon": 0.1, "nebula_planeta": 0.15, "nebula_skrzydla": 0.15, "nebula_nowa": 0.05, "nebula_kometa": 0.15, "nebula_galaktyka": 0.2}
FILES = {nebula_ogon: 3, nebula_planeta: 2, nebula_skrzydla: 2, nebula_zaplon: 2, nebula_nowa: 2, nebula_kometa: 2, nebula_krater: 2, nebula_gasnie: 1, nebula_pas: 1, nebula_stuk: 3, nebula_dziura: 1, nebula_galaktyka: 1, nebula_trafienie: 3}
