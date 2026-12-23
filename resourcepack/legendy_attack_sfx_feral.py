"""FERAL, the Beast's Gauntlets: dull fists, claws and the voice of a large animal. No metal anywhere.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

from legendy_attack_sfx import STONE, at_peak, drive, eq, even, flip, piece, rise, rubble, slam, snap, stack, take, theirs, thud, tick
from legendy_sfx import SR, band, clock, cut, decay, length, noise, pitched, shape, sweep, tail

TAKES = {
    "feral_cios": (0.5, "One heavy punch hitting a leather punching bag, deep dull thump, close, dry", (0,)),
    "feral_pazury": (0.6, "Big wild cat claws ripping through thick fabric, three fast tearing scratches, close, dry", (0, 1, 2)),
    "feral_warkot": (1.0, "Short aggressive tiger snarl, close, dry, no background noise", (0, 1, 2)),
    "feral_szczeki": (0.5, "Large predator jaws snapping shut once, hard teeth clack, close, dry", (1,)),
    "feral_lupniecie": (1.0, "Two huge paws slamming into the ground at once, heavy double thump and cracking dirt, dry", (0,)),
    "feral_sapanie": (0.9, "Big predator panting and growling while running, close, dry", (0, 1)),
    "feral_ryk": (2.2, "Enormous lion roar, one full powerful long roar, close, no background noise", (0, 1, 2)),
    "feral_wdech": (0.8, "Huge beast taking one deep angry breath in, before a roar, close, dry", (0, 1)),
    "feral_bestia": (2.0, "Giant fantasy beast roar, deep and raspy with a low growl tail, close, no music", (0, 1)),
}

THROAT = ((60, -16), (120, -5), (250, 0), (600, 5), (1500, 8), (4000, 6), (9000, -4))  # a voice for small speakers


def fist(k, pitch=1.0):
    """A blow of a gloved fist: a slap of leather over a short deep body."""
    bag = eq(pitched(take("feral_cios", 0), pitch), (50, -10), (110, 0), (500, 5), (2000, 7), (6000, 0))
    punch = eq(theirs("universfield-punch", (0.17, 0.08, 0.17)[k], (0.42, 0.165, 0.42)[k]), (50, -12), (120, 0), (900, 4), (5000, -2))
    leather = band(noise(0.08), 260, 1900) * decay(length(0.08), 0.014)
    return stack((tick(400, 3200, 0.004), 0, -4), (bag, 0, 0), (pitched(punch, pitch), 0, -1), (leather, 0, -4), (thud(92 * pitch, 0.05), 0, -1))


def growl(k, seconds, pitch=1.0, top=0.12):
    """A short snarl; `top` is when it is loudest."""
    voice = eq(pitched(take("feral_warkot", k), pitch), *THROAT)[: length(seconds)]
    return voice * shape(length(seconds), top, seconds - top)[: len(voice)]


def paw(seconds, peak, lo=170, hi=760):
    """The air a heavy paw pushes aside."""
    return at_peak(sweep(noise(seconds), lo, hi, 0.55, 0.7) * shape(length(seconds), peak, seconds - peak), peak)


def feral_zamach(i):
    pitch = (1, 0.92, 1.1)[i]
    fur = band(noise(0.18), 1200, 4200) * shape(length(0.18), 0.06, 0.1)
    breath = growl(2, 0.18, 1.2 * pitch, 0.05)
    return cut(stack((paw(0.24, 0.08, 230 * pitch, 980 * pitch), 0, 0), (fur, 0, -10), (thud(128 * pitch, 0.03), 0.07, -5), (breath, 0, -8)), 0.24, 0.45)


def feral_trafienie(i):
    return cut(stack((fist(i, (1, 0.9, 1.08)[i]), 0, 0), (eq(theirs("designed-impact", 0.262, 0.5), (45, -16), (120, 0), (500, 3), (3000, 0)), 0, -9)), 0.32, 0.5)


def feral_pazury(i):
    cloth = eq(piece(take("feral_pazury", (1, 0)[i]), 0.03, 0.34), (150, -16), (500, -2), (1500, 2), (5000, -2), (10000, -12))
    lines = [(sweep(noise(0.17), 1500 + 260 * k, 520 + 90 * k, 0.3) * shape(length(0.17), 0.012, 0.11), 0.045 * k, 1 - 0.6 * k) for k in range(3)]
    scratch = [(tick(700, 4200, 0.004), 0.045 * k, -4) for k in range(3)]
    return cut(stack((at_peak(cloth, 0.07), 0, -1), *lines, *scratch, (growl((2, 1)[i], 0.42, 1.25, 0.12), 0.02, -9), (paw(0.26, 0.07, 260, 900), 0, -6)), 0.42, 0.45)


def feral_lapa(i):
    pull = flip(paw(0.26, 0.05, 260, 700))  # what follows the paw is dragged towards the player
    return cut(stack((paw(0.36, 0.1, 140, 640), 0, 0), (thud((78, 72)[i], 0.06), 0.09, -2), (pull, 0.14, -5), (growl((0, 2)[i], 0.42, 0.86, 0.12), 0, -4),
                     (eq(piece(take("feral_pazury", 2), 0, 0.2), (300, -14), (1000, 0), (6000, -8)), 0.03, -9)), 0.46, 0.45)


def feral_klapniecie(i):
    jaws = eq(piece(take("feral_szczeki", 1), 0.0, 0.05), (200, -12), (700, 0), (3000, 3), (9000, -4))
    bone = band(noise(0.08), 620, 2600) * decay(length(0.08), 0.012)
    return cut(stack((tick(700, 5200, 0.004), 0, 0), (jaws, 0, -1), (pitched(bone, (1, 0.9)[i]), 0, 0), (pitched(bone, 0.7), 0.012, -5),
                     (fist((0, 2)[i], (0.8, 0.86)[i]), 0.004, 0), (thud(66, 0.1), 0, -2), (growl((1, 2)[i], 0.36, 0.95, 0.05), 0.03, -7)), 0.46, 0.5)


def feral_mlot(i):
    ground = eq(take("feral_lupniecie", 0), *STONE)
    paws = [(stack((thud(62 - 8 * k, 0.12), 0, 0), (fist(2 * k, 0.72), 0, -2), (snap(k, 0.85), 0, -5)), 0.055 * k, 0) for k in range(2)]
    return cut(tail(stack(*paws, (ground, 0, -3), (slam(0.9), 0.05, -4), (snap(2, 0.8), 0.13, -8), (rubble(1, 0.05, 1.0, 3), 0.1, -13)), 0.2, 0.12), 1.05, 0.5)


def step(k):
    """One heavy paw on hard ground: pad, claws and a little dirt."""
    pad = band(noise(0.09), 140, 700) * decay(length(0.09), 0.02)
    dirt = band(noise(0.12), 900, 4200) * decay(length(0.12), 0.026)
    return stack((thud((84, 96, 78, 90)[k % 4], 0.035), 0, 0), (pad, 0, -1), (dirt, 0.004, -8), (tick(900, 4500, 0.003), 0, -9))


def feral_szarza(i):
    gallop = [(step(k), at, -4 + db) for k, (at, db) in enumerate(((0.0, 0), (0.07, 2), (0.19, 3), (0.26, 4), (0.38, 3), (0.45, 2), (0.58, -1), (0.65, -3)))]
    breath = eq(take("feral_sapanie", 1), *THROAT)
    rush = sweep(noise(0.8), 240, 900, 0.5, 0.5) * shape(length(0.8), 0.18, 0.55)
    return cut(stack(*gallop, (growl(0, 0.6, 0.9, 0.12), 0, -2), (breath, 0.05, -6), (rush, 0, -4)), 0.85, 0.4)


def roar(seconds, pitch=1.0):
    """The full voice: a lion, a second one lower, and something larger behind both. Driven a little, so it fills the room."""
    lion = eq(pitched(take("feral_ryk", 0), pitch), *THROAT)
    other = eq(pitched(take("feral_ryk", 2), 0.84 * pitch), *THROAT)
    giant = eq(pitched(take("feral_bestia", 0), 0.92 * pitch), *THROAT)
    rasp = band(noise(seconds), 700, 3800) * (0.6 + 0.4 * np.sign(np.sin(2 * np.pi * 27 * clock(seconds))))
    voice = stack((lion, 0, 0), (other, 0.02, -2), (giant, 0, -3), (rasp * shape(length(seconds), 0.12, seconds - 0.12), 0, -14))
    return drive(voice[: length(seconds)], 1.8) * shape(length(seconds), 0.05, seconds * 0.55, seconds * 0.4, 1.3)[: len(voice)]


def feral_ryk(i):
    return cut(tail(stack((roar(1.7), 0, 0), (thud(58, 0.12), 0, -5), (paw(0.7, 0.1, 160, 700), 0, -6)), 0.35, 0.14), 1.8, 0.45)


def feral_wdech(i):
    air = band(noise(0.34), 380, 2600) * rise(np.ones(length(0.34)), 0.24, 0.06, 1.3)
    chest = eq(flip(piece(take("feral_wdech", 1), 0.0, 0.34)), *THROAT)
    return cut(stack((air, 0, 0), (chest, 0, -1), (rise(growl(0, 0.34, 0.8, 0.2), 0.24, 0.06), 0, -7)), 0.32, 0.2)


def feral_furia_start(i):
    build = rise(even(eq(take("feral_warkot", 1), *THROAT)[: length(0.6)]), 0.34, 0.2, 1.6)
    return cut(stack((build, 0, 0), (rise(band(noise(0.5), 60, 240), 0.34, 0.12), 0, -5), (step(0), 0.02, -9), (step(1), 0.2, -8), (paw(0.5, 0.33), 0, -4)), 0.5, 0.3)


def feral_werbel(i):
    pitch = (1.06, 0.94, 1.15)[i]
    return cut(stack((paw(0.17, 0.05, 260 * pitch, 1100 * pitch), 0, 0), (thud(118 * pitch, 0.035), 0.045, -1), (tick(300, 2600, 0.005), 0.045, -5),
                     (piece(fist(i, 1.2 * pitch), 0, 0.1), 0.045, -4)), 0.19, 0.4)


def feral_fala(i):
    ground = eq(take("feral_lupniecie", 0), *STONE)
    breaks = [(snap(k, 0.82 - 0.03 * k, k), 0.05 * k + 0.01 * k * k, -3 - 1.5 * k) for k in range(6)]
    blow = stack((tick(600, 7000, 0.006), 0, -2), (thud(42, 0.3), 0, 2), (thud(54, 0.16), 0.05, 0), (fist(0, 0.6), 0, 0), (ground, 0, -3), (slam(1.5), 0, -2),
                 (roar(2.0, 0.9), 0.02, 0), *breaks, (rubble(0, 0.05, 1.6, 2), 0.15, -12))
    return cut(tail(blow, 0.5, 0.16), 2.2, 0.5)


SWINGS = {"feral_zamach": 0.08, "feral_pazury": 0.08, "feral_lapa": 0.1, "feral_wdech": 0.24, "feral_furia_start": 0.34, "feral_werbel": 0.05}
FILES = {feral_zamach: 3, feral_trafienie: 3, feral_pazury: 2, feral_lapa: 2, feral_klapniecie: 2, feral_mlot: 1, feral_szarza: 1,
         feral_ryk: 1, feral_wdech: 1, feral_furia_start: 1, feral_werbel: 3, feral_fala: 1}
