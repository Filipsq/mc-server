"""CHRONOS, the Katana of Time: clockwork that can stop.

Everything here jumps. A cut is a tick with an edge, the hands knock from mark to mark, and what the blade does to time is done to
the sound as well: it breaks off in the middle of a blow, it runs backwards, it comes back from the past with its echo in front of it.
Where nothing moves, one thin tone of glass is left. The tower bell is struck when the clock stops and rings out when it goes on.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

from legendy_attack_sfx import at_peak, bend, drive, eq, even, flip, piece, rise, slam, slash, snap, stack, take, theirs, thud, tick
from legendy_sfx import clock, cut, decay, length, noise, pitched, ring, shape, sweep, tail

TAKES = {
    "chronos_tik": (0.5, "One loud tick of a big antique wall clock, crisp wooden and metal click, close, dry", (0, 1, 2)),
    "chronos_ciecie": (0.6, "Thin katana slicing through the air, very fast bright whoosh, close, dry", (0, 1, 2)),
    "chronos_zebatka": (0.8, "Small brass gears turning a few notches, ratchet clicking, close, dry", (0, 1)),
    "chronos_sprezyna": (0.9, "Clockwork spring being wound up quickly, metal ratchet winding, close, dry", (0, 1)),
    "chronos_tasma": (1.2, "Cassette tape rewinding fast, squeaky high speed chatter, close, dry", (0, 1)),
    "chronos_szklo": (1.0, "Pane of thin glass cracking and shattering, bright tinkling shards, close, dry", (0, 1)),
    "chronos_dzwon": (2.6, "Big tower clock bell struck once, deep bright bronze toll, close", (0, 1)),
    "chronos_tykanie": (2.5, "Old pendulum clock ticking steadily, loud mechanical tick tock, close, dry", (0, 1)),
    "chronos_hamulec": (1.4, "Heavy clockwork machine slowing down and stopping, gears grinding to a halt, close", (0, 1)),
    "chronos_gruz": (1.0, "Stone blocks torn out of the ground, cracking rock and loose gravel, bright, close", (0, 1)),
    "chronos_trafienie": (0.5, "Thin sword slicing a leather armor, solid quick hit with small metal ping, dry", (0, 1, 2)),
    "chronos_piasek": (1.4, "Fine sand pouring through a narrow glass tube, soft steady hiss, close, dry", (0,)),
    "chronos_wybuch": (1.6, "Huge glass dome exploding outward, powerful bright shatter with flying gears and metal parts", (0, 1)),
}

E, G, B, D = 659.26, 783.99, 987.77, 1174.66
HOURS = (E, G, B, D, 2 * E, 2 * G, 2 * B, 2 * D, 4 * E)
BRASS = ((120, -20), (400, -4), (1500, 2), (5000, 3), (10000, -3), (15000, -14))
GLASS = ((250, -26), (800, -7), (2000, 1), (5500, 3), (10000, -2), (15000, -13))
EDGE = ((90, -20), (300, -4), (1000, 3), (4000, 4), (9000, -2), (14000, -13))
STONE = ((60, -12), (160, -1), (700, 3), (2500, 2), (7000, -6), (12000, -16))


def tok(k, pitch=1.0, body=0.0):
    """One jump of the second hand: a knock of wood, and a small click of brass on top of it."""
    at = (0.285, 0.825, 1.405, 1.955)[k % 4]
    brass = eq(pitched(piece(take("chronos_tykanie", 0), at, at + 0.13), pitch), *BRASS)
    wood = eq(drive(pitched(take("chronos_tik", 1), pitch), 1.6), (90, -8), (250, 2), (1200, 2), (5000, -4))[: length(0.13)]
    return stack((at_peak(brass, 0.006), 0, 0), (wood, 0.004, body - 1), (ring(0.14, [(4 * E * pitch, 1), (4 * E * pitch * 2.71, 0.5), (4 * E * pitch * 5.2, 0.2)], 0.018), 0.005, -11))


def blade(k, peak, pitch=1.0):
    """The katana: hardly any air, a thin edge, and it is over before one knows it."""
    air = at_peak(eq(pitched(take("chronos_ciecie", 1 + k % 2), pitch), *EDGE), peak)
    edge = at_peak(eq(pitched(slash(k % 3, 0.14), 1.05 * pitch), *EDGE), peak)
    return stack((air, 0, 0), (edge, 0, -3), (rise(sweep(noise(0.24), 900 * pitch, 3400 * pitch, 0.4), peak, 0.09, 1.7), 0, -7))


def hours(first, count, step, loud=0.0):
    """Numbers that light up one after another, each a little higher."""
    return stack(*[(ring(0.34, [(2 * HOURS[first + n], 1), (2 * HOURS[first + n] * 2.76, 0.45), (2 * HOURS[first + n] * 5.4, 0.18)], 0.06), step * n, loud - n) for n in range(count)])


def gears(k, start, seconds, first=1.0, last=1.0):
    """Small wheels that turn, faster or slower towards the end."""
    return eq(bend(piece(take("chronos_zebatka", k % 2), start, start + 1.7 * seconds), first, last), *BRASS)[: length(seconds)]


def tape(k, seconds, first, last):
    """The time that is wound back."""
    return eq(bend(even(take("chronos_tasma", k % 2), 0.1), first, last), (150, -20), (600, -2), (2000, 4), (6000, 2), (11000, -10))[: length(seconds)]


def glass(k, seconds, pitch=1.0):
    real = take("chronos_szklo", 0) if k % 2 == 0 else piece(take("chronos_szklo", 1), 0.09, 0.95)
    return eq(pitched(real, pitch), *GLASS)[: length(seconds)]


def knell(seconds, pitch=1.0):
    """The tower clock."""
    return eq(pitched(take("chronos_dzwon", 0), 1.006 * pitch), (80, -10), (200, 2), (700, 3), (2500, 1), (7000, -8))[: length(seconds)]


def frozen(seconds, loud=0.0):
    """A second that does not pass: a thin tone of glass that neither swells nor fades, until it is gone."""
    t = clock(seconds)
    x = sum(a * np.sin(2 * np.pi * f * (1 + d) * t) for f, a in ((4 * E, 1), (4 * B, 0.6), (8 * E, 0.35)) for d in (0, 0.0021))
    return x * shape(len(t), 0.03, 0.35 * seconds, 0.4, 1.5) * 10 ** (loud / 20)


def weight(k, freq=62):
    """What is under a blow: the hit of a big clockwork, not of a hammer."""
    return stack((slam(0.36), 0, -1), (thud(freq, 0.1), 0, 0), (tok(k, 0.62, 3), 0, -2), (eq(take("chronos_wybuch", 1), *STONE)[: length(0.3)], 0, -4))


def chronos_ciecie(i):
    """The blade is there at once, and then it jumps on: one, two, three."""
    pitch = (1.0, 0.94, 1.08)[i]
    return cut(stack((blade(i, 0.05, pitch), 0, 0), (thud((104, 96, 112)[i], 0.04), 0.05, -5), (tok(i, 1.0), 0.045, 0), (tok(i + 1, 0.9), 0.15, -5), (tok(i + 2, 0.9), 0.25, -10)), 0.42, 0.35)


def chronos_sekunda(i):
    """Three hours pass in one cut."""
    pitch = (1.14, 1.05)[i]
    return cut(stack((blade(i + 1, 0.05, pitch), 0, 0), (tok(i, 1.05), 0.045, -2), *[(tok(i + n, 0.95 + 0.1 * n), 0.1 + 0.1 * n, -3 - n) for n in range(3)], (hours(3 + i, 3, 0.1), 0.1, -8), (gears(i, 0.02, 0.36), 0.03, -9)), 0.62, 0.45)


def strike(k, pitch=1.0):
    """The blow of the third cut, loudest at a tenth of a second."""
    return stack((blade(k, 0.1, 0.82 * pitch), 0, 0), (at_peak(slash(2, 0.14), 0.1), 0, -5), (thud(76 * pitch, 0.075), 0.1, -1), (tok(k, 0.8 * pitch, 2), 0.095, -3))


def chronos_cios(i):
    return cut(stack((strike(i, (1.0, 0.94)[i]), 0, 0), (gears(i, 0.1, 0.2, 1.0, 0.7), 0.13, -11)), 0.42, 0.4)


def chronos_echo(i):
    """The same blow once more, but it comes from the past: first its echo, and only then the blow."""
    past = eq(strike(i, (1.0, 0.94)[i]), (180, -22), (600, -2), (1800, 2), (4500, -2), (9000, -18))
    room = tail(past, 0.9, 0.9)
    wet = room.copy()
    wet[: len(past)] -= past
    before = flip(wet[length(0.1): length(0.42)])[-length(0.2):]
    return cut(stack((rise(before, 0.2, 0.02, 1.8), 0, -1), (room, 0.1, 0), (hours(4 + i, 1, 1), 0.2, -14)), 1.15, 0.5)


def chronos_uderzenie(i):
    """The spring is wound, the clock strikes, and in the middle of the blow the sound itself stops."""
    wind = rise(eq(bend(piece(take("chronos_sprezyna", 1), 0.0, 0.5), 1.0, 1.7), *BRASS), 0.17, 0.03, 1.1)
    stones = at_peak(eq(take("chronos_gruz", 0), *STONE), 0.03)
    blow = stack((weight(i, (60, 56)[i]), 0, 0), (snap(i, 0.95), 0, -3), (stones, 0, -3), (knell(0.5, 0.75), 0, -7), (gears(0, 0.1, 0.3), 0, -10))
    held = blow[: length(0.19)] * np.interp(clock(0.19)[: length(0.19)], (0, 0.15, 0.19), (1, 0.9, 0))
    return cut(stack((wind, 0, -7), (blade(1, 0.2, 0.74), 0, -1), (held, 0.2, 0), (tick(2500, 11000, 0.003), 0.38, -10), (frozen(0.2), 0.36, -17)), 0.58, 0.2)


def chronos_przewiniecie(i):
    """The same blow from its end to its beginning, and the stones that fall back up into the floor."""
    blow = stack((weight(1, 58), 0, 0), (snap(1, 0.95), 0, -3), (blade(1, 0.02, 0.74), 0, -2), (knell(0.4, 0.75), 0, -8))[: length(0.34)]
    back = flip(blow)[-length(0.2):]
    stones = flip(eq(take("chronos_gruz", 0), *STONE)[length(0.18): length(0.6)])[-length(0.26):]
    after = gears(1, 0.0, 0.42, 1.25, 0.6) * decay(length(0.42), 0.2)
    return cut(stack((rise(tape(1, 0.4, 0.8, 1.7), 0.2, 0.12, 0.7), 0, -5), (back, 0, 0), (stones, 0.04, -4), (thud(64, 0.08), 0.2, -1), (blade(0, 0.02, 1.05), 0.18, -3), (tok(2, 0.7, 2), 0.3, -2), (after, 0.24, -9)), 0.78, 0.35)


def chronos_strefa(i):
    """The hands race, they stop, they creep on three times, and then the clock stands."""
    race = rise(eq(bend(take("chronos_sprezyna", 1), 1.7, 1.3), *BRASS)[: length(0.22)], 0.18, 0.03, 1.0)
    slower = eq(piece(take("chronos_hamulec", 0), 0.42, 1.12), *BRASS)
    sand = even(eq(take("chronos_piasek", 0), (800, -22), (3000, 0), (7000, 0), (13000, -10)), 0.15)[: length(0.9)]
    return cut(tail(stack((race, 0, -4), (rise(sweep(noise(0.3), 500, 2400, 0.4), 0.2, 0.08, 1.4), 0, -7), (weight(0, 60), 0.2, 2), (hours(2, 1, 1), 0.2, -7), (slower, 0, -5), (tok(1, 0.8, 2), 0.35, -4), (tok(2, 0.7, 2), 0.5, -4),
                          (weight(3, 52), 0.6, 0), (glass(0, 0.3, 1.3), 0.6, -12), (hours(0, 1, 1), 0.6, -8), (frozen(0.85), 0.62, -14), (sand * decay(len(sand), 0.4), 0.62, -15)), 0.3, 0.08), 1.6, 0.4)


def chronos_skok(i):
    """Heard where the player was: the time runs backwards, and somebody has never stood here."""
    suck = flip(eq(noise(0.2), (200, -12), (900, 0), (4000, 0), (12000, -14)) * decay(length(0.2), 0.05))[-length(0.12):]
    return cut(stack((rise(tape(0, 0.16, 0.9, 2.1), 0.12, 0.015, 0.8), 0, 0), (suck, 0, -5), (tok(1, 1.1), 0.12, -3), (frozen(0.5), 0.13, -15)), 0.62, 0.3)


def chronos_wyjscie(i):
    """Heard behind the enemy: the cut had already begun before the player was there."""
    return cut(stack((blade(i, 0.012, (1.0, 0.92)[i]), 0, 0), (at_peak(slash(i, 0.1), 0.012), 0, -3), (thud(80, 0.07), 0.01, -1), (tok(i, 0.9, 2), 0.008, -2), (glass(1, 0.26, 1.35), 0.15, -9), (hours(5 - i, 2, 0.05), 0.15, -13)), 0.52, 0.45)


def chronos_pekniecie(i):
    """The picture of the player breaks."""
    return cut(tail(stack((tick(2500, 12000, 0.003), 0, -5), (glass(i, 0.8, (1.0, 1.1)[i]), 0, 0), (hours(6, 2, 0.04), 0.01, -14)), 0.3, 0.1), 0.95, 0.45)


def chronos_stop(i):
    """The great clock runs down in less than half a second. Its bell is struck, and a hand closes around it."""
    run = eq(piece(take("chronos_hamulec", 1), 0.45, 1.11), *BRASS)
    run = bend(run, 1.9, 1.5)[: length(0.4)]
    t = clock(0.4)
    turns = np.abs(np.cos(np.pi * 3 * (1 - (1 - t / 0.4) ** 2)))
    hand_ = sweep(noise(0.4), 1600, 420, 0.5)[: len(t)] * (0.35 + 0.65 * turns) * np.interp(t, (0, 0.05, 0.36, 0.4), (0, 1, 0.8, 0.2))
    struck = stack((knell(0.5, 0.75), 0, 0), (knell(0.5, 1.0), 0, -4))[: length(0.17)] * np.interp(clock(0.17)[: length(0.17)], (0, 0.12, 0.17), (1, 0.85, 0))
    return cut(stack((run, 0, -3), (hand_, 0, -3), (weight(0, 52), 0.4, 2), (slam(0.5), 0.4, 0), (thud(46, 0.16), 0.4, 1), (struck, 0.4, 0), (tok(3, 0.5, 4), 0.4, 0), (frozen(1.0), 0.5, -15)), 1.5, 0.45)


def chronos_cykniecie(i):
    """A cut inside a second that stands still: no air, no steel, only a click."""
    thin = at_peak(eq(pitched(slash(i, 0.05), 1.5), *GLASS), 0.012)[: length(0.08)]
    return cut(stack((tok(i, (1.2, 1.3, 1.12)[i]), 0.004, 0), (thin * decay(len(thin), 0.025), 0, -5), (hours(4 + i, 1, 1), 0.006, -13)), 0.2, 0.5)


def chronos_uwolnienie(i):
    """The clock goes on. Ten cuts fall at once, and the bell that was held rings out."""
    before = flip(knell(0.7, 1.0))[-length(0.3):]
    start = eq(bend(take("chronos_sprezyna", 0), 0.7, 2.0), *BRASS)[: length(0.3)]
    cuts = stack(*[(at_peak(eq(pitched(slash(n % 3, 0.05), 0.8 + 0.07 * n), *EDGE), 0.012), 0.013 * n, -0.7 * n) for n in range(10)])
    blow = stack((tick(1300, 9000, 0.005), 0, -2), (slam(1.0), 0, 0), (thud(44, 0.24), 0, 2), (tok(0, 0.5, 4), 0, 0), (cuts, 0, -2), (at_peak(eq(take("chronos_wybuch", 1), (50, -4), (200, 2), (1500, 4), (6000, 2)), 0.02), 0, 0),
                 (glass(0, 1.0, 0.86), 0, 0), (glass(1, 0.9, 1.05), 0.05, -3), (eq(take("chronos_wybuch", 0), (80, -10), (400, 2), (2500, 5), (9000, 0)), 0.02, -3), (gears(0, 0.0, 0.46, 1.4, 0.7), 0.06, -8), (gears(1, 0.0, 0.46, 1.2, 0.6), 0.3, -12))
    toll = stack((knell(2.2, 0.75), 0, 0), (knell(2.0, 1.0), 0, -4), (hours(4, 4, 0.07), 0.05, -12))
    return cut(tail(stack((rise(before, 0.3, 0.02, 1.7), 0, -8), (rise(start, 0.28, 0.03, 1.2), 0, -8), (blow, 0.3, 0), (toll, 0.3, -2)), 0.5, 0.1), 2.5, 0.9)


def chronos_trafienie(i):
    """Steel in a coat, and inside it a watch that stops."""
    body = eq(take("chronos_trafienie", i), (80, -8), (250, 1), (900, 4), (4000, 3), (9000, -4))[: length(0.24)]
    fist = eq(theirs("punch", 0, 0.22, 0.01), (50, -8), (130, 0), (2000, -1), (8000, -14))
    return cut(stack((tick(800, 7000, 0.004), 0, -4), (at_peak(body, 0.012), 0, 0), (fist, 0, -4), (thud((98, 90, 108)[i], 0.05), 0, 0), (tok(i, (1.0, 0.92, 1.1)[i]), 0.012, -4)), 0.32, 0.5)


SWINGS = {"chronos_ciecie": 0.05, "chronos_sekunda": 0.05, "chronos_cios": 0.1, "chronos_echo": 0.2, "chronos_uderzenie": 0.2, "chronos_przewiniecie": 0.2, "chronos_strefa": 0.2, "chronos_stop": 0.4, "chronos_uwolnienie": 0.3}
FILES = {chronos_ciecie: 3, chronos_sekunda: 2, chronos_cios: 2, chronos_echo: 2, chronos_uderzenie: 2, chronos_przewiniecie: 1, chronos_strefa: 1, chronos_skok: 1, chronos_wyjscie: 2, chronos_pekniecie: 2, chronos_stop: 1,
         chronos_cykniecie: 3, chronos_uwolnienie: 1, chronos_trafienie: 3}
