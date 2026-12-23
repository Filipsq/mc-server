"""VORTEX, the Mechanical Crossbow: a machine. Springs, dry shots, small motors, casings on the floor.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

from legendy_attack_sfx import STONE, at_peak, drive, dull, eq, piece, rise, stack, take, thud, tick
from legendy_sfx import SR, band, clock, cut, decay, length, noise, pitched, ring, shape, sweep, tail, tone

TAKES = {
    "vortex_strzal": (0.6, "Heavy mechanical crossbow firing one bolt, tight spring snap and hard clack, close, dry", (0, 1, 2)),
    "vortex_luska": (0.8, "One small brass shell casing dropping and bouncing on a stone floor, close, dry", (1,)),
    "vortex_ping": (0.6, "Single metallic bullet ricochet ping off steel, sharp and short, close, dry", (0, 1, 2)),
    "vortex_trafienie": (0.5, "Metal bolt striking an armor plate, hard short clank with a tiny electric spark, close, dry", (0, 1, 2)),
    "vortex_maszyna": (0.9, "Small machine unfolding quickly, servo motors, sliding metal plates and a final lock click, close, dry", (0, 1, 2)),
    "vortex_rakieta": (1.2, "Small rocket launching, sharp ignition burst and hissing jet rushing away, dry", (0, 1)),
    "vortex_wybuch": (1.3, "Small tinny explosion with metal scraps, screws and gears scattering on the floor, close, dry", (0, 1, 2)),
    "vortex_beben": (0.9, "Revolver style drum spinning up with fast metal ratchet clicks, close, dry", (0,)),
    "vortex_emp": (1.6, "Electromagnetic pulse discharge, electric burst then power shutting down with a falling hum", (0, 1, 2)),
    "vortex_przeladowanie": (1.0, "Heavy weapon reload, large metal magazine locking in place and bolt charging, close, dry", (0, 1)),
    "vortex_sprezyna": (0.5, "Tight steel spring released once, short twang, close, dry", (0, 1)),
}

BRIGHT = ((60, -24), (160, -8), (400, 0), (3000, 1), (8000, -3), (14000, -12))


def clack(freq, time=0.012, hard=1.0):
    """Two small steel parts that meet: a click with a short ring of its own."""
    body = ring(time * 8, [(freq, 1), (freq * 1.47, 0.7), (freq * 2.09, 0.5), (freq * 2.9, 0.3)], time * 1.6)
    return stack((tick(freq * 0.6, freq * 4, 0.002), 0, 2 * hard), (body, 0, -4))


def servo(seconds, first, last, level=1.0):
    """The whine of a small motor that changes its speed."""
    n = length(seconds)
    freq = np.geomspace(first, last, n)
    phase = 2 * np.pi * np.cumsum(freq) / SR
    whine = np.sin(phase) + 0.5 * np.sin(2.01 * phase) + 0.3 * np.sin(3.02 * phase)
    gears = band(noise(seconds), 900, 5200) * (0.55 + 0.45 * np.sign(np.sin(phase / 7)))
    return stack((whine, 0, -11), (gears, 0, 0)) * shape(n, 0.02, 0.04, max(0, seconds - 0.06)) * level


def zap(seconds, seed):
    """Electricity: short crackles, no tone."""
    n = length(seconds)
    gate = np.repeat(np.random.default_rng(seed).random(n // 180 + 1) > 0.55, 180)[:n]
    return band(noise(seconds), 1800, 9000) * gate * decay(n, seconds / 3)


def casing(k, pitch=1.0):
    """A brass casing: it bounces, and every bounce is shorter and weaker."""
    parts, at, gap = [], 0.0, 0.13
    for n in range(6):
        freq = pitch * (2700 + 330 * ((n * 7 + k * 3) % 5))
        ping = ring(0.16, [(freq, 1), (freq * 1.52, 0.6), (freq * 2.31, 0.35)], 0.05 - 0.005 * n)
        stone = band(noise(0.03), 700, 2600) * decay(length(0.03), 0.004)
        parts.append((stack((ping, 0, 0), (stone, 0, -3), (tick(2000, 7000, 0.0015), 0, -5)), at, -2.4 * n))
        at, gap = at + gap, gap * 0.62
    return stack(*parts)


def vortex_strzal(i):
    shot = eq(take("vortex_strzal", i), (50, -18), (120, -4), (400, 2), (2500, 4), (9000, -4))
    spring = eq(pitched(take("vortex_sprezyna", i % 2), (1.35, 1.2, 1.5)[i]), (150, -24), (400, -4), (1200, 0), (6000, -6))
    bolt = sweep(noise(0.22), 2600, 700, 0.4, 0.5) * shape(length(0.22), 0.01, 0.2)
    return cut(stack((tick(900, 7000, 0.003), 0, 0), (clack((1240, 1130, 1360)[i], 0.014), 0, -1), (shot, 0, 0), (thud((128, 118, 138)[i], 0.032), 0, -1),
                     (spring * decay(len(spring), 0.07), 0.004, -5), (bolt, 0.006, -7)), 0.36, 0.5)


def vortex_luska(i):
    real = eq(piece(take("vortex_luska", 1), 0.1, 0.5), (500, -20), (2000, 0), (9000, -3))
    return cut(stack((casing(i, (1, 1.13)[i]), 0, 0), (real, 0, -5)), 0.46, 0.4)


def vortex_ping(i):
    n = length(0.42)
    fly = tone(np.geomspace((3300, 2900, 3700)[i], (1500, 1250, 1750)[i], n)) * decay(n, 0.1)
    hit = eq(take("vortex_ping", i), (100, -26), (400, -8), (1200, 0), (8000, -2))
    return cut(stack((tick(1800, 9000, 0.002), 0, -1), (hit, 0, 0), (clack((2150, 1980, 2360)[i], 0.03), 0, -3), (fly, 0.006, -8), (zap(0.1, i), 0, -10)), 0.44, 0.55)


def vortex_trafienie(i):
    plate = eq(take("vortex_trafienie", i), *BRIGHT)
    return cut(stack((tick(1200, 7000, 0.003), 0, -2), (plate, 0, 0), (clack((820, 760, 900)[i], 0.018), 0, -2), (thud((112, 104, 122)[i], 0.034), 0, -1),
                     (zap(0.14, 10 + i), 0.008, -9)), 0.3, 0.5)


def vortex_namiar(i):
    beeps = []
    for k, (freq, at) in enumerate(((1568, 0.0), (2349, 0.085))):
        n = length(0.06)
        note = tone(np.full(n, float(freq))) + 0.35 * tone(np.full(n, freq * 2.0))
        beeps.append((drive(note, 1.6) * shape(n, 0.004, 0.02, 0.034), at, -1 + k))
    return cut(stack(*beeps, (clack(1900, 0.008), 0.085, -7)), 0.2, 0.2)


def vortex_rozkladanie(i):
    plates = eq(pitched(piece(take("vortex_maszyna", 1), 0.0, 0.58), 1.65), *BRIGHT)
    steps = [(clack(freq, 0.012), at, db) for freq, at, db in ((1500, 0.0, -6), (1250, 0.07, -5), (1720, 0.13, -5), (1100, 0.2, -3))]
    lock = stack((clack(760, 0.03), 0, 0), (thud(104, 0.04), 0, -1), (eq(piece(take("vortex_przeladowanie", 1), 0.62, 0.74), *BRIGHT), 0, -2))
    return cut(stack((servo(0.28, 420, 1180), 0, -3), (plates, 0, -4), *steps, (lock, 0.3, 2)), 0.5, 0.3)


def vortex_rakieta(i):
    jet = eq(take("vortex_rakieta", (1, 0)[i]), (60, -14), (150, -2), (500, 2), (2500, 2), (8000, -6))
    push = sweep(noise(0.9), 2400, 420, 0.5, 0.5) * shape(length(0.9), 0.015, 0.8)
    blow = stack((tick(500, 6000, 0.006), 0, 0), (thud((74, 82)[i], 0.08), 0, 0), (jet, 0, 0), (push, 0, -4), (vortex_strzal(i), 0, -5))
    return cut(dull(blow, 16000, 1500, 0.9), 0.85, 0.55)


def vortex_start(i):
    jet = eq(pitched(piece(take("vortex_rakieta", (0, 1, 1)[i]), 0.0, 0.42), (1.2, 1.1, 1.3)[i]), (80, -16), (200, -2), (600, 2), (3000, 2), (8000, -6))
    return cut(dull(stack((tick(700, 6000, 0.004), 0, -1), (thud((104, 96, 112)[i], 0.045), 0, 0), (jet, 0, 0), (clack((980, 900, 1080)[i], 0.014), 0, -5)), 15000, 2200), 0.32, 0.5)


def vortex_wybuch(i):
    burst = eq(take("vortex_wybuch", (0, 1, 2)[i]), *STONE)
    sheet = ring(0.5, [(f * (1, 0.93, 1.07)[i], 1 / (k + 1)) for k, f in enumerate((310, 470, 733, 1090, 1610, 2280))], 0.16)
    body = band(noise(0.5), 220, 2400) * decay(length(0.5), 0.075)
    screws = [(casing(k, 0.72 + 0.09 * k), 0.12 + 0.09 * k, -13 - 1.5 * k) for k in range(4)]
    blow = stack((tick(500, 7000, 0.006), 0, 0), (thud((64, 58, 70)[i], 0.11), 0, 1), (burst, 0, 0), (body, 0, -1), (sheet, 0.004, -8), *screws)
    return cut(tail(blow, 0.2, 0.1), 1.05, 0.5)


def vortex_beben(i):
    clicks, at, gap = [], 0.0, 0.075
    for k in range(17):  # winds up, then holds its speed while the bolts leave
        clicks.append((clack((1750, 1620)[k % 2], 0.007), at, -5 + min(k, 6) * 0.7))
        at, gap = at + gap, max(0.04, gap * 0.9)
    real = eq(take("vortex_beben", 0), (200, -20), (900, 0), (5000, -4), (11000, -12))
    return cut(stack(*clicks, (servo(0.85, 260, 640), 0, -9), (real, 0, -8)), 0.9, 0.3)


def vortex_pikanie(i):
    beeps, at, gap = [], 0.0, 0.1
    for k in range(5):
        n = length(0.03)
        note = drive(tone(np.full(n, 2093.0)) + 0.3 * tone(np.full(n, 4186.0)), 1.5) * shape(n, 0.002, 0.01, 0.018)
        beeps.append((note, at, -4 + k))
        at, gap = at + gap, gap * 0.72
    legs = [(clack(freq, 0.01), at, -5) for freq, at in ((1400, 0.02), (1650, 0.06), (1500, 0.11))]
    return cut(stack(*beeps, *legs, (servo(0.12, 500, 900), 0, -9)), 0.34, 0.12)


def vortex_emp(i):
    burst = eq(take("vortex_emp", 2), (60, -10), (150, 0), (600, 4), (2500, 3), (8000, -5))
    down = eq(take("vortex_emp", 1), (60, -8), (150, 0), (900, 4), (4000, 0))
    hiss = eq(take("vortex_emp", 0), (150, -20), (700, 0), (4000, -2), (9000, -14))
    n = length(1.2)
    hum = drive(tone(np.geomspace(420, 46, n)) + 0.4 * tone(np.geomspace(845, 92, n)), 2.2) * decay(n, 0.42)
    blow = stack((tick(700, 8000, 0.006), 0, 0), (thud(60, 0.14), 0, 1), (burst, 0, 0), (down, 0, -1), (hiss, 0, -7), (hum, 0.01, -3), (zap(0.9, 5), 0.02, -5))
    return cut(tail(blow, 0.2, 0.1), 1.4, 0.55)


def vortex_przeladowanie(i):
    slide = eq(pitched(piece(take("vortex_przeladowanie", 0), 0.0, 0.2), 1.1), *BRIGHT)
    lock = eq(piece(take("vortex_przeladowanie", 0), 0.6, 0.78), *BRIGHT)
    arms = [(servo(0.24, 300 + 60 * k, 860 + 90 * k), 0.05 * k, -4) for k in range(2)]
    steps = [(clack(freq, 0.014), at, db) for freq, at, db in ((1180, 0.04, -5), (1320, 0.16, -4), (980, 0.27, -3), (1130, 0.35, -3))]
    return cut(stack((slide, 0, -2), *arms, *steps, (lock, 0.44, 1), (clack(640, 0.04), 0.46, 1), (thud(88, 0.06), 0.46, 1)), 0.72, 0.3)


SWINGS = {"vortex_rozkladanie": 0.3, "vortex_przeladowanie": 0.46}
FILES = {vortex_strzal: 3, vortex_luska: 2, vortex_ping: 3, vortex_trafienie: 3, vortex_namiar: 1, vortex_rozkladanie: 1, vortex_rakieta: 2,
         vortex_start: 3, vortex_wybuch: 3, vortex_beben: 1, vortex_pikanie: 1, vortex_emp: 1, vortex_przeladowanie: 1}
