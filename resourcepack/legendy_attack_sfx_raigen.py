"""RAIGEN, the Storm Blade: sparks, high voltage and thunder that is never far behind.

Lightning is a crack first and a rumble after it. The takes roll below 120 Hz, where small speakers play nothing, so
their middle is turned up, and every crack gets the flicker of a real one: a few strokes within a tenth of a second.
What buzzes stands on E, and the leaps of the chain climb the minor pentatonic above it.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

import legendy_sfx as sfx
from legendy_attack_sfx import at_peak, bend, drive, dull, eq, even, piece, rise, slash, stack, take, theirs, thud, tick
from legendy_sfx import SR, band, clock, cut, decay, length, noise, pitched, shape, sweep, tail, tone

TAKES = {
    "raigen_trzask": (0.5, "Single sharp electric spark snap, very short, crisp, close, dry", (0, 1, 2)),
    "raigen_luk": (0.8, "Electric arc zap from a tesla coil, short aggressive burst of high voltage, close, dry", (0, 1, 2)),
    "raigen_ciecie": (0.6, "Fast katana slash charged with electricity, quick sharp swish with a crackle, close, dry", (0, 1, 2)),
    "raigen_brzek": (1.4, "High voltage electric buzzing hum, steady, crackling, close", (0, 1)),
    "raigen_ladunek": (1.2, "Electric charge building up fast, rising crackling whine, ends abruptly", (0, 1)),
    "raigen_piorun": (2.6, "Lightning bolt striking the ground right next to the listener, deafening crack and a deep thunder roll", (0, 1, 2)),
    "raigen_uderzenie": (1.2, "Lightning strike impact, hard explosive crack, short, no long tail", (0, 1, 2)),
    "raigen_grzmot": (3.0, "Long deep thunder rolling far away in the mountains", (0, 1)),
    "raigen_doskok": (0.9, "Electric teleport, fast zipping crackle passing by, whoosh of high voltage", (0, 1)),
    "raigen_trafienie": (0.5, "Electric shock hit on a body, short buzzing zap with a dull punch, dry", (0, 1, 2)),
    "raigen_deszcz": (3.0, "Heavy storm rain with gusts of wind, steady, no thunder", (0,)),
    "raigen_chmura": (2.0, "Dark storm cloud gathering, deep low rumble swelling up, ominous, no music", (0, 1)),
}

E, G, A, B, D = 82.41, 98.0, 110.0, 123.47, 146.83
VOLT = ((80, -24), (200, -8), (600, 0), (2000, 4), (5000, 0), (9000, -7), (14000, -18))  # an arc without its needles of hiss
SKY = ((40, -20), (90, -7), (180, 1), (400, 6), (1200, 7), (4000, 5), (9000, -3))  # thunder that a phone still plays
EDGE = ((120, -22), (400, -6), (1200, 1), (3500, 3), (8000, -4), (14000, -16))


def arc(note, seconds, gaps=0.3, wild=0.25):
    """High voltage: a pulse on every swing of the current, each of another strength and some of them missing."""
    n = length(seconds)
    pulses = np.zeros(n)
    at = 0.0
    while at < seconds - 0.004:
        if sfx.rng.random() > gaps:
            pulses[int(at * SR)] = sfx.rng.uniform(0.35, 1)
        at += (1 + wild * sfx.rng.uniform(-1, 1)) / (2 * note)
    env = sfx.conv(pulses, decay(length(0.006), 0.0016))[:n]
    t = clock(seconds)
    hum = drive(2 * (t * note * 2 % 1) - 1, 1.5) * (0.35 + 0.65 * sfx.flutter(seconds, 60, 0.02))
    return stack((band(noise(seconds), 900, 7500)[:n] * env, 0, 0), (band(hum[:n], 120, 2600), 0, -5))


def snap(k):
    """One dry spark."""
    spark = piece(take("raigen_trzask", (1, 2, 1)[k % 3]), (0.055, 0.0, 0.02)[k % 3], (0.2, 0.13, 0.1)[k % 3])
    return stack((tick(1500, 9000, 0.0025), 0, 0), (eq(spark, *VOLT), 0, -2))


def zap(k, seconds, pitch=1.0):
    """An arc that jumps over, thick at first and gone at once."""
    wire = eq(pitched(take("raigen_luk", k % 3), pitch), *VOLT)[: length(seconds)]
    return wire * decay(len(wire), seconds * 0.3)


def crack(k, seconds, pitch=1.0, strokes=3):
    """The split second of a strike: its strokes flicker down the same channel, each weaker than the one before."""
    gaps = np.cumsum([0, *(0.024 + 0.014 * sfx.rng.random(strokes - 1))])
    flicker = stack(*[(tick(700 - 60 * n, 7000 - 900 * n, 0.006 + 0.003 * n), start, -2.2 * n) for n, start in enumerate(gaps)])
    blow = eq(pitched(piece(take("raigen_uderzenie", k % 3), (0.0, 0.0, 0.0)[k % 3], 1.0), pitch), *SKY)
    return cut(stack((flicker, 0, 0), (blow, 0, -1), (thud(78 * pitch, 0.06), 0, -1)), seconds, 0.6)


def roll(k, start, seconds, first=5000, last=420):
    """Thunder that moves off."""
    far = eq(take(("raigen_piorun", "raigen_grzmot")[k // 3], k % 3 % (3 if k < 3 else 2)), *SKY)[length(start):length(start + seconds)]
    return dull(far, first, last)


def blade(k, peak, pitch=1.0):
    """The katana, with the current running along it."""
    steel = at_peak(eq(pitched(slash(k % 3, 0.2), pitch), *EDGE), peak)
    live = at_peak(eq(pitched(take("raigen_ciecie", (0, 2, 1)[k % 3]), pitch), *EDGE), peak)
    return stack((steel, 0, 0), (live, 0, -2))


def raigen_iskra(i):
    fizz = arc((A, B, G)[i], 0.24) * shape(length(0.24), 0.01, 0.2)
    return cut(stack((blade(i, 0.05, (1.1, 1.2, 1.0)[i]), 0, 0), (snap(i), 0.05, -2), (fizz, 0.05, -5), (snap(i + 1), 0.115, -9)), 0.34, 0.5)


def raigen_blysk(i):
    """White light first, then the floor cracks and goes on humming."""
    burn = arc((E, G)[i], 0.5, 0.42) * shape(length(0.5), 0.02, 0.44)
    return cut(stack((blade(1 + i, 0.05, 0.92), 0, -2), (crack(1 + i, 0.4, 1.35, 2), 0.05, 0), (zap(i, 0.3, 1.1), 0.055, -3), (burn, 0.08, -8)), 0.62, 0.5)


def raigen_galaz(i):
    """One branch of the split bolt; dzwieki.yml plays the three of them, each lower than the last."""
    return cut(stack((snap(i), 0, 0), (zap(i, 0.26), 0, 0), (crack(i, 0.3, 1.5, 2), 0, -3), (arc(D, 0.2) * decay(length(0.2), 0.06), 0.01, -8)), 0.3, 0.5)


def raigen_rozped(i):
    """The current climbs the blade before it splits."""
    up = rise(even(eq(take("raigen_ladunek", 0)[length(0.35):], *VOLT)), 0.18, 0.05, 1.5)
    return cut(stack((up, 0, 0), (rise(bend(arc(E, 0.6, 0.15), 1, 2), 0.18, 0.05, 1.4), 0, -4), (blade(0, 0.18, 1.0), 0, -3)), 0.27, 0.35)


def raigen_trafienie(i):
    shock = eq(take("raigen_trafienie", i), (60, -14), (140, -2), (400, 2), (1500, 5), (5000, 1), (10000, -8))[: length(0.26)]
    return cut(stack((snap(i), 0, -1), (thud((104, 118, 96)[i], 0.036), 0, 0), (eq(theirs("punch", 0, 0.2, 0.01), (60, -10), (200, 2), (2000, 0), (8000, -12)), 0, -4),
                     (shock * decay(len(shock), 0.09), 0, -1), (arc((B, D, A)[i], 0.2) * decay(length(0.2), 0.05), 0.01, -7)), 0.28, 0.5)


def raigen_zbiera(i):
    """A cloud gathers over the enemy and the blade sings to it."""
    low = rise(even(eq(take("raigen_chmura", 0)[length(0.4):], (40, -14), (90, -2), (200, 6), (700, 12))), 0.3, 0.12, 1.2)
    whine = rise(even(eq(take("raigen_ladunek", 0)[length(0.25):], *VOLT)), 0.3, 0.05, 1.8)
    return cut(stack((low, 0, 0), (whine, 0, -2), (rise(arc(E, 0.5, 0.35), 0.3, 0.06, 1.5), 0, -4)), 0.42, 0.3)


def raigen_niebo(i):
    """The sword of lightning comes down: steel in front, then the sky."""
    sword = eq(pitched(theirs("metallic-impact", 0, 0.9, 0.004), 0.8), (120, -20), (400, -3), (1500, 2), (5000, 0), (12000, -14))
    return cut(tail(stack((tick(400, 8000, 0.008), 0, 1), (crack(i, 0.9, (0.92, 0.84)[i], 4), 0, 1), (thud(54, 0.14), 0, 1), (sword, 0, -7), (zap(2, 0.4, 0.8), 0, -3),
                          (roll(2 - i, 0.08, 1.7), 0.02, -1)), 0.3, 0.1), 1.7, 0.55)


def raigen_wyrzut(i):
    """The first bolt leaves the point of the blade."""
    return cut(stack((blade(2, 0.05, 1.05), 0, -3), (snap(0), 0.05, 0), (zap(0, 0.45, 0.9), 0.05, 0), (crack(1, 0.4, 1.2, 2), 0.05, -3), (arc(E, 0.4) * decay(length(0.4), 0.12), 0.05, -5)), 0.5, 0.5)


def raigen_skok(i):
    """It jumps to the next one; dzwieki.yml plays every leap higher."""
    return cut(stack((snap(i), 0, 0), (zap(1 + i, 0.2, 1.1), 0, 0), (arc(E * 2, 0.24, 0.1, 0.05) * decay(length(0.24), 0.07), 0, -1)), 0.24, 0.5)


def raigen_doskok(i):
    """A body turned into current: it rips past and the crack is where it stops."""
    rip = at_peak(eq(take("raigen_doskok", 1), *VOLT), 0.14)
    air = at_peak(sweep(noise(0.6), 900, 3400, 0.5) * shape(length(0.6), 0.14, 0.4), 0.14)
    turns = stack(*[(snap(k), 0.14 + 0.07 * k, -3 - k) for k in range(3)])
    return cut(stack((rip, 0, 0), (air, 0, -6), (blade(0, 0.14, 1.15), 0, -4), (turns, 0, -1), (crack(2, 0.7, 1.1, 3), 0.14, -1), (roll(4, 0.3, 1.0, 1600, 300), 0.28, -8)), 1.2, 0.55)


def raigen_wzywa(i):
    """The point goes up, and the sky over the hall answers."""
    low = rise(even(eq(take("raigen_chmura", 1), (40, -14), (90, -2), (200, 6), (700, 12))), 0.55, 0.3, 1.2)
    whine = rise(even(eq(take("raigen_ladunek", 0), *VOLT)), 0.55, 0.06, 1.8)
    up = rise(bend(arc(E, 1.4, 0.3), 0.8, 1.6), 0.55, 0.08, 1.5)
    return cut(stack((low, 0, 0), (whine, 0, -3), (up, 0, -4), (snap(1), 0.02, -9), (snap(2), 0.23, -8), (snap(0), 0.41, -6)), 0.8, 0.35)


def raigen_ulewa(i):
    """Rain and wind for as long as the bolts fall."""
    rain = eq(take("raigen_deszcz", 0), (60, -18), (200, -6), (700, 0), (3000, 5), (8000, 2), (13000, -8))[: length(2.7)]
    wind = sweep(noise(2.7), 320, 640, 0.5) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.8 * clock(2.7)) ** 2)
    n = min(len(rain), length(2.7))
    return cut(stack((rain[:n] * shape(n, 0.12, 0.7, 1.8, 1), 0, 0), (wind[:n] * shape(n, 0.2, 0.7, 1.7, 1), 0, -5)), 2.6, 0.3)


def raigen_uderzenie(i):
    """One of the ten: short, so that the next one still has room."""
    return cut(stack((tick(500, 8000, 0.005), 0, 0), (crack(i, 0.42, (1.12, 1.0, 1.24)[i], 3), 0, 1), (zap(i, 0.24), 0, -4), (roll(i, 0.1, 0.42, 3000, 500), 0.02, -6)), 0.46, 0.55)


def raigen_grzmot(i):
    """The last one splits the sky, and the thunder walks away over the hills."""
    first = stack((tick(300, 8000, 0.01), 0, 1), (crack(0, 1.1, 0.8, 5), 0, 1), (crack(2, 0.9, 0.66, 3), 0.05, 0), (thud(46, 0.24), 0, 2), (thud(70, 0.12), 0.01, 0))
    away = stack((roll(0, 0.05, 2.3, 7000, 500), 0, 0), (roll(3, 0.3, 2.6, 2200, 260), 0.35, -3), (roll(4, 0.4, 2.2, 1500, 220), 0.9, -7))
    buzz = arc(E, 0.9, 0.4) * decay(length(0.9), 0.25)
    return cut(tail(stack((first, 0, 1), (away, 0.03, 0), (buzz, 0.04, -9), (zap(2, 0.5, 0.7), 0, -5)), 0.5, 0.12), 3.2, 0.6)


SWINGS = {"raigen_iskra": 0.05, "raigen_blysk": 0.05, "raigen_rozped": 0.18, "raigen_zbiera": 0.3, "raigen_wyrzut": 0.05, "raigen_doskok": 0.14, "raigen_wzywa": 0.48}
FILES = {raigen_iskra: 3, raigen_blysk: 2, raigen_galaz: 3, raigen_rozped: 1, raigen_trafienie: 3, raigen_zbiera: 1, raigen_niebo: 2, raigen_wyrzut: 1, raigen_skok: 2,
         raigen_doskok: 1, raigen_wzywa: 1, raigen_ulewa: 1, raigen_uderzenie: 3, raigen_grzmot: 1}
