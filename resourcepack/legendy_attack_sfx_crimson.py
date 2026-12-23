"""CRIMSON, the Blood Blade: a crystal that has a heart.

Three things are heard: silk (the cut), glass (what the cut hardens into) and one heartbeat, always two thumps, never a drum:
it is dull, it has no tail, and something grows on it. What comes back to the sword is light and climbs, D, F, A. There are no
wet or painful sounds in any hit; only the wave is heavy like a liquid.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

import legendy_sfx as sfx
from legendy_attack_sfx import at_peak, bend, drive, dull, eq, even, flip, rise, slam, slash, snap, stack, take, theirs, thud, tick
from legendy_sfx import SR, clock, cut, decay, length, noise, pitched, ring, shape, sweep, tail

TAKES = {
    "crimson_ciecie": (0.6, "Thin crystal sword slicing through the air, silky fast whoosh with a glassy edge, close, dry", (0, 1, 2)),
    "crimson_krysztal": (0.8, "Liquid hardening into crystal, quick crackling glassy freeze, bright, close, dry", (0, 1)),
    "crimson_serce": (1.0, "One single heartbeat, deep double thump, lub dub, close, dry", (0, 1)),
    "crimson_bicz": (0.7, "Leather whip cracking once, sharp snap with a short whoosh, close, dry", (0, 1)),
    "crimson_szarpniecie": (0.6, "Thick rope pulled tight with one hard yank, short creak and snap, close, dry", (0,)),
    "crimson_krople": (0.9, "Several small drops of thick liquid falling into a crystal bowl, bright plinks, close, dry", (0, 1)),
    "crimson_pchniecie": (0.6, "Rapier thrust, sharp fast stab through the air with a ringing steel tip, close, dry", (0, 1)),
    "crimson_kolce": (0.9, "Crystal spikes bursting out of a stone floor one after another, glassy cracks, bright, close", (0, 1)),
    "crimson_fala": (1.6, "Wave of thick heavy liquid rolling over a floor, big splash and wet rush, bright, close", (0, 1)),
    "crimson_wysysanie": (1.6, "Thick liquid sucked up through a narrow tube, long slurping suction that rises, close, dry", (0, 1)),
    "crimson_wir": (3.0, "Whirlpool of thick liquid spinning, steady swirling water rush, close, no music", (0, 1)),
    "crimson_trafienie": (0.5, "Crystal blade stabbing into a padded body, solid dull thud with a small glass crack, dry", (0, 1, 2)),
    "crimson_rozbicie": (1.4, "Big crystal shattering into many pieces on a stone floor, powerful, bright", (0, 1)),
}

D, F, A = 293.66, 349.23, 440.0
CLIMB = (D, F, A, 2 * D, 2 * F, 2 * A, 4 * D)
GLASS = ((200, -26), (600, -9), (1500, 0), (4500, 3), (9000, 0), (15000, -12))
SILKY = ((80, -22), (250, -6), (900, 4), (3500, 5), (8000, 0), (14000, -12))
WET = ((50, -16), (120, -3), (400, 3), (1500, 6), (5000, 3), (11000, -8))


def blade(k, peak, pitch=1.0):
    """The cut: silk that is pulled through the air, and only a thin edge in it."""
    silk = at_peak(eq(pitched(take("crimson_ciecie", k % 3), pitch), *SILKY), peak)
    edge = at_peak(eq(pitched(slash(k % 3, 0.16), 0.92 * pitch), (120, -20), (500, -3), (2000, 3), (7000, -1), (14000, -12)), peak)
    air = rise(sweep(noise(0.34), 520 * pitch, 2500 * pitch, 0.45), peak, 0.14, 1.7)
    return stack((silk, 0, 0), (edge, 0, -4), (air, 0, -6))


def beat(freq, time, hard=2.6):
    """One thump: muscle under a skin. The overtones carry it on small speakers."""
    skin = eq(noise(0.07), (60, -8), (150, 0), (420, 3), (900, -5), (2500, -20)) * shape(length(0.07), 0.003, 0.065, 0, 2)
    return stack((drive(thud(freq, time), hard), 0, 0), (skin, 0, -6))


def heart(pitch=1.0, gap=0.16):
    """Lub, dub: the second one is shorter and a little higher."""
    real = eq(drive(take("crimson_serce", 0), 2.4), (40, -8), (90, 0), (200, 4), (600, 0), (2000, -16))[: length(0.6)]
    return stack((beat(60 * pitch, 0.075), 0, 0), (beat(77 * pitch, 0.05), gap, -3), (real, 0, -10))


def pings(count, seconds, first=0, up=True, loud=0.0):
    """Points of crystal that spring up, each with its own small note."""
    order = range(count) if up else range(count)[::-1]
    return stack(*[(ring(0.2, [(4 * CLIMB[(first + k) % 4], 1), (4 * CLIMB[(first + k) % 4] * 2.76, 0.5), (4 * CLIMB[(first + k) % 4] * 5.4, 0.2)], 0.035),
                    seconds * (n / count) ** 0.85, loud - 0.8 * n - 2.5 * (n % 2)) for n, k in enumerate(order)])


def harden(k, seconds, pitch=1.0):
    """Liquid that turns into crystal: it crackles, and the points ring."""
    frost = eq(pitched(take("crimson_krysztal", k % 2), pitch), *GLASS)[: length(seconds)]
    return stack((frost, 0, 0), (pings(6, seconds * 0.6, k), 0, -7))


def spikes(k, seconds, pitch=1.0):
    return eq(pitched(take("crimson_kolce", k % 2), pitch), *GLASS)[: length(seconds)]


def shatter(k, seconds, pitch=1.0):
    return eq(pitched(take("crimson_rozbicie", k % 2), pitch), *GLASS)[: length(seconds)]


def drops(count, seconds, first=0):
    """Light that runs back to the sword: round notes that climb, each a little closer."""
    def one(note):
        t = clock(0.16)
        way = note * (1 + 0.5 * np.exp(-t / 0.012))
        return (np.sin(2 * np.pi * np.cumsum(way) / SR) + 0.25 * np.sin(4 * np.pi * np.cumsum(way) / SR)) * shape(len(t), 0.004, 0.15, 0, 2.4)
    return stack(*[(one(2 * CLIMB[first + k]), seconds * (k / count) ** 0.8, -6 + 1.4 * k) for k in range(count)])


def crimson_krzyz(i):
    """Two ribbons cross, and a moment later the cross is made of glass."""
    pitch = (1.0, 0.94, 1.07)[i]
    grown = harden(i, 0.42, (1.1, 1.0, 1.2)[i])
    return cut(stack((blade(i, 0.1, pitch), 0, 0), (blade(i + 1, 0.1, 1.24 * pitch), 0.035, -4), (thud((92, 84, 100)[i], 0.05), 0.1, -3), (tick(2600, 11000, 0.003), 0.25, -8), (grown, 0.24, -3), (beat(74, 0.05), 0.25, -8)), 0.72, 0.45)


def crimson_rana(i):
    """A quiet cut. Then the heart beats once, and with each of its two thumps the crystals grow."""
    lub, dub = harden(i, 0.2, 1.3), harden(i + 1, 0.34, (1.05, 0.96)[i])
    return cut(stack((blade(2, 0.1, (1.12, 1.04)[i]), 0, -3), (beat(62, 0.08), 0.25, -1), (beat(78, 0.06), 0.45, 0), (lub, 0.25, -7), (dub, 0.45, -3), (thud(100, 0.03), 0.1, -8)), 0.95, 0.4)


def crimson_hak(i):
    """A whip with a claw at its end. It cracks, it holds, and then it is pulled."""
    crack = at_peak(eq(take("crimson_bicz", 0), (100, -16), (300, -2), (1200, 4), (5000, 5), (12000, -6)), 0.15)
    sail = rise(sweep(noise(0.44), 320, 1900, 0.45), 0.15, 0.2, 1.8)
    pull = eq(take("crimson_szarpniecie", 0), (80, -12), (250, 2), (1500, 5), (6000, 2), (12000, -10))[: length(0.36)]
    drag = eq(bend(spikes(0, 0.5), 0.7, 1.25), (200, -18), (900, 0), (4000, 0), (10000, -8))
    return cut(stack((blade(0, 0.15, 0.82), 0, 0), (crack, 0, 0), (sail, 0, -4), (thud(66, 0.09), 0.15, -1), (harden(1, 0.16, 1.2), 0.15, -6),
                     (pull, 0.34, -1), (beat(58, 0.09), 0.36, -1), (rise(sweep(noise(0.32), 1700, 420, 0.45), 0.08, 0.22, 1.2), 0.34, -6), (drag * shape(len(drag), 0.06, 0.3), 0.36, -9)), 0.82, 0.35)


def crimson_krople(i):
    """What the sword takes back."""
    real = eq(take("crimson_krople", i), (300, -20), (900, 0), (3000, 3), (9000, -4))[: length(0.36)]
    draw = rise(sweep(noise(0.44), 700, 2300, 0.3), 0.36, 0.06, 1.6)
    return cut(stack((drops(5, 0.34, i), 0, 0), (real, 0, -7), (draw, 0, -11), (ring(0.2, [(8 * D, 1), (8 * A, 0.6), (16 * F, 0.2)], 0.05), 0.36, -7)), 0.58, 0.35)


def crimson_serce(i):
    return cut(heart(), 0.42, 0.3)


def crimson_pchniecie(i):
    """One straight line through everything."""
    stab = at_peak(eq(take("crimson_pchniecie", 0), (70, -12), (200, 0), (900, 4), (4000, 5), (12000, -8)), 0.05)
    needle = at_peak(eq(pitched(slash(1, 0.08), 1.2), (200, -18), (800, 0), (4000, 4), (12000, -8)), 0.05)
    rush = dull(sweep(noise(0.34), 3200, 900, 0.5) * shape(length(0.34), 0.012, 0.32, 0, 2.2), 9000, 1200)
    return cut(stack((stab, 0, 0), (needle, 0, -2), (rush, 0.04, -4), (thud(70, 0.1), 0.05, 0), (ring(0.4, [(4 * D, 1), (4 * A * 1.01, 0.7), (12 * D, 0.3)], 0.09), 0.05, -11)), 0.5, 0.4)


def crimson_krysztaly(i):
    """Behind the enemy the floor opens and rubies stand up, the largest first."""
    pitch = (1.0, 0.9)[i]
    return cut(tail(stack((tick(1600, 9000, 0.004), 0, -4), (slam(0.4), 0, -3), (thud(54, 0.13), 0, 0), (snap(i, 0.95), 0, -4), (spikes(1, 0.8, 0.86 * pitch), 0, 0), (spikes(0, 0.7, 1.1 * pitch), 0.05, -4),
                          (shatter(i, 0.5, 1.15 * pitch), 0.02, -7), (pings(9, 0.42, i), 0.03, -6)), 0.3, 0.1), 1.15, 0.4)


def crimson_fala(i):
    """The sword tears a wave off the floor. It is heavy, it curls over, and it rolls away."""
    splash = at_peak(eq(take("crimson_fala", 0), *WET), 0.12)
    roll = even(eq(take("crimson_fala", 1), *WET), 0.12)
    away = dull(roll[: length(1.0)] * shape(min(len(roll), length(1.0)), 0.06, 0.92, 0, 1.3), 8000, 700, 0.8)
    curl = rise(sweep(noise(0.5), 260, 1300, 0.5), 0.1, 0.36, 1.4)
    return cut(tail(stack((blade(1, 0.1, 0.8), 0, -1), (splash, 0, 0), (away, 0.08, -3), (curl, 0, -4), (thud(58, 0.13), 0.1, 0), (pings(7, 0.6, 1), 0.2, -13), (harden(0, 0.5, 1.2), 0.3, -11)), 0.25, 0.08), 1.3, 0.4)


def crimson_krysztal(i):
    """The wave stops, and it is stone."""
    slap = eq(take("crimson_fala", 0), *WET)[: length(0.3)]
    return cut(tail(stack((slap * shape(len(slap), 0.004, 0.28), 0, -3), (thud((74, 68)[i], 0.08), 0, -1), (harden(i, 0.7, (0.95, 1.06)[i]), 0.05, 0), (spikes(1, 0.5, 1.15), 0.06, -5)), 0.25, 0.1), 0.9, 0.45)


def crimson_ciernie(i):
    """The sword goes into the floor, and the thorns come out of it, further and further away."""
    out = [(spikes(k, 0.3, 0.86 + 0.09 * k), 0.05 + 0.075 * k, -1.6 * k) for k in range(6)]
    wood = eq(sfx.creak(0.7, 34, 120), (150, -14), (500, 0), (1800, 3), (6000, -6)) * shape(length(0.7), 0.05, 0.6, 0, 1.4)
    return cut(tail(stack((snap(1, 0.9), 0.045, -2), (slam(0.3), 0.045, -3), (thud(56, 0.12), 0.05, 0), (ring(0.4, [(2 * A, 1), (2 * A * 2.7, 0.6), (2 * A * 5.2, 0.3)], 0.07), 0.05, -9), *out, (wood, 0.06, -9), (pings(8, 0.5, 2), 0.08, -10)), 0.25, 0.08), 1.05, 0.4)


def crimson_wysysanie(i):
    """The threads pull, and under them the heart becomes slower: it has what it wanted."""
    pull = even(eq(take("crimson_wysysanie", 0), (100, -18), (300, 0), (1200, 5), (4000, 2), (9000, -8)), 0.12)[: length(1.15)]
    air = rise(sweep(noise(1.1), 420, 1900, 0.32), 0.85, 0.16, 1.1)
    return cut(stack((bend(pull, 0.92, 1.14) * shape(len(bend(pull, 0.92, 1.14)), 0.12, 0.98, 0, 1.0), 0, -3), (air, 0, -6), (drops(6, 0.62, 1), 0.2, -5), (heart(1.0, 0.15), 0.08, 0), (heart(0.94, 0.18), 0.6, -1)), 1.3, 0.25)


def crimson_wir(i):
    """The whirl opens under the feet and turns faster and faster, until it stops all at once."""
    seconds = 2.05
    first, second = even(eq(take("crimson_wir", 0), *WET), 0.15), even(eq(take("crimson_wir", 1), *WET), 0.15)
    bed = stack((first[length(0.25):length(0.25 + seconds)], 0, 0), (pitched(second, 1.12)[length(0.2):length(0.2 + seconds)], 0, -3))
    bed = bend(bed, 0.8, 1.3)[: length(seconds)]
    speed = np.cumsum(np.geomspace(1.6, 6.5, len(bed))) / SR
    turning = 0.72 + 0.28 * np.sin(2 * np.pi * speed)
    grow = np.interp(clock(seconds)[: len(bed)], (0, 0.36, 0.5, 1.9, seconds), (0.1, 0.7, 0.62, 1.0, 0))
    air = even(sweep(noise(seconds), 240, 1500, 0.5), 0.1)[: len(bed)] * turning * grow
    hum = np.sin(2 * np.pi * np.cumsum(np.geomspace(D / 4, D / 2, len(bed))) / SR)
    return cut(stack((bed * turning * grow, 0, 0), (air, 0, -4), (drive(hum, 3) * grow, 0, -12), (snap(0, 0.9), 0.4, -4), (slam(0.4), 0.4, -3), (thud(52, 0.16), 0.4, 0), (harden(1, 0.5), 0.42, -8)), seconds, 0.05)


def crimson_ostrze(i):
    """One of the ten blades goes into the sword."""
    slide = rise(eq(pitched(take("crimson_ciecie", i), 1.35), *GLASS), 0.05, 0.12, 1.2)
    return cut(stack((slide, 0, -2), (tick(3000, 12000, 0.003), 0.045, -3), (ring(0.36, [(4 * F, 1), (4 * F * 2.76, 0.6), (4 * F * 5.4, 0.3)], 0.06), 0.045, 0), (shatter(i, 0.16, 1.5), 0.045, -7)), 0.4, 0.4)


def crimson_final(i):
    """The heart stops. Then everything the sword has taken comes out of the floor."""
    draw = rise(flip(shatter(0, 0.3, 1.3)), 0.12, 0.03, 1.6)
    blow = stack((tick(1300, 9000, 0.005), 0, -2), (slam(1.0), 0, 0), (thud(46, 0.24), 0, 2), (beat(52, 0.14, 3.2), 0, 1), (snap(0, 0.76), 0, -2), (snap(2, 0.7), 0.06, -5), (shatter(0, 1.3, 0.86), 0, 1), (shatter(1, 1.2, 1.05), 0.03, -2),
                 (spikes(1, 0.8, 0.8), 0.06, -2), (spikes(0, 0.7, 0.95), 0.16, -5), (pings(12, 0.8, 0, False), 0.05, -8), (eq(take("crimson_fala", 0), *WET)[: length(0.9)], 0, -5))
    return cut(tail(stack((draw, 0, -14), (blow, 0.25, 0)), 0.45, 0.13), 1.85, 0.35)


def crimson_trafienie(i):
    """Glass into a padded coat: a dull thump, and one crack in it."""
    body = eq(take("crimson_trafienie", i), (60, -10), (150, 0), (500, 4), (2500, 5), (9000, -3))[: length(0.28)]
    fist = eq(theirs("punch", 0, 0.24, 0.01), (50, -8), (120, 0), (2000, -1), (8000, -14))
    crack = eq(pitched(take("crimson_krysztal", i % 2), (1.5, 1.35, 1.7)[i]), *GLASS)[: length(0.16)]
    return cut(stack((tick(700, 6000, 0.004), 0, -3), (at_peak(body, 0.012), 0, 0), (fist, 0, -3), (thud((90, 82, 100)[i], 0.055), 0, 0), (crack * decay(len(crack), 0.05), 0.004, -4), (pings(2, 0.05, i), 0.01, -13)), 0.36, 0.5)


SWINGS = {"crimson_krzyz": 0.1, "crimson_hak": 0.15, "crimson_pchniecie": 0.05, "crimson_fala": 0.1, "crimson_ciernie": 0.05, "crimson_final": 0.25}
FILES = {crimson_krzyz: 3, crimson_rana: 2, crimson_hak: 1, crimson_krople: 2, crimson_serce: 1, crimson_pchniecie: 1, crimson_krysztaly: 2, crimson_fala: 1, crimson_krysztal: 2, crimson_ciernie: 1, crimson_wysysanie: 1,
         crimson_wir: 1, crimson_ostrze: 2, crimson_final: 1, crimson_trafienie: 3}
