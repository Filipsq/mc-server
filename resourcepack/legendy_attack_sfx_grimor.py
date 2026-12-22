"""GRIMOR, the Book of Spells: paper that cuts, a quill that scratches, a stamp as heavy as a tombstone and whispers.

What glows sings: a rune is a thin glassy voice, always in A minor, the chord the chime of Fiq's recordings stands in.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

import legendy_sfx as sfx
from legendy_attack_sfx import at_peak, drive, dull, eq, even, piece, rise, soft, stack, take, theirs, thud, tick
from legendy_sfx import SR, band, clock, creak, cut, decay, flutter, length, noise, pitched, shape, sweep, tail, tone

TAKES = {
    "grimor_wyrwanie": (0.5, "One page ripped out of an old book, quick paper tear, close, dry", (0, 1, 2)),
    "grimor_swist": (0.6, "Sheet of thick paper whipping through the air like a blade, fast papery flutter whoosh, close", (0, 1, 2)),
    "grimor_skladanie": (0.7, "Thick paper being folded quickly and crisply, origami, several sharp folds, close, dry", (0, 1)),
    "grimor_trzepot": (0.9, "Paper bird flapping its wings fast while flying past, light paper flutter, close", (0, 1)),
    "grimor_pioro": (0.8, "Quill pen scratching fast on parchment, quick writing strokes, close, dry", (0, 1, 2)),
    "grimor_trafienie": (0.5, "Thick heavy book slapped hard on a wooden table, short sharp papery smack, close, dry", (0, 1, 2)),
    "grimor_stempel": (0.9, "Giant heavy stone stamp slammed down on parchment, deep solid thud, dry", (0, 1, 2)),
    "grimor_magia": (1.2, "Arcane spell bursting, deep magical pulse with a sparkling purple energy burst, no music", (0, 1, 2)),
    "grimor_lancuchy": (1.2, "Heavy iron chains shooting out and wrapping tight, fast rattling metal, close, dry", (0, 1, 2)),
    "grimor_szepty": (2.2, "Many ghostly voices whispering an ancient spell at once, unintelligible, eerie, close, no music", (0, 1, 2)),
    "grimor_karty": (0.8, "Deck of large cards fanned out and snapped open, five quick papery snaps, close, dry", (0, 1)),
    "grimor_ksiega": (1.4, "Enormous old book opening, heavy leather cover creak and thick pages turning", (0, 1)),
    "grimor_zatrzask": (1.6, "Gigantic ancient book slammed shut, huge booming papery thud with echo of a great hall", (0, 1, 2)),
}

A, C, D, E, G = 880.0, 1046.5, 1174.66, 1318.51, 1567.98
PAPER = ((60, -36), (200, -18), (500, -2), (1500, 3), (4000, 2), (8000, -4), (13000, -14))
VOICES = ((80, -36), (300, -16), (700, 0), (2500, 4), (6000, 1), (11000, -8))
STAMP = ((35, -12), (70, 0), (200, 2), (700, 4), (3000, 2), (9000, -10))
IRON = ((80, -30), (300, -8), (900, 0), (2500, 2), (6000, 0), (12000, -10))
SNAPS = (("grimor_karty", 0, 0.0, 0.11), ("grimor_karty", 1, 0.135, 0.27), ("grimor_karty", 0, 0.13, 0.24), ("grimor_karty", 0, 0.355, 0.45), ("grimor_karty", 1, 0.05, 0.13))


# ---------------------------------------------------------------- what the book is made of

def slap(k, pitch=1.0, seconds=0.12):
    """One sheet of thick paper snaps flat."""
    name, number, start, end = SNAPS[k % 5]
    return cut(eq(pitched(piece(take(name, number), start, end, 0.04), pitch), *PAPER), seconds, 0.4)


def tear(k, seconds=0.2, pitch=1.0):
    """A page is ripped out: it starts slowly and ends with a jerk."""
    rip = eq(pitched(take("grimor_wyrwanie", k % 3), pitch), *PAPER)[length((0.06, 0.02, 0.1)[k % 3]):][: length(seconds)]
    return soft(rip * np.linspace(0.3, 1, len(rip)) ** 1.5, 0.003, 0.02)


def swish(k, peak, pitch=1.0):
    """A sheet flies past."""
    return at_peak(eq(pitched(take("grimor_swist", k % 3), pitch), *PAPER), peak)


def wings(k, seconds, pitch=1.0):
    """Paper wings: every beat a soft clap."""
    beat = eq(pitched(piece(take("grimor_trzepot", k % 2), (0.2, 0.13)[k % 2], (0.36, 0.3)[k % 2], 0.05), pitch), *PAPER)
    step = 0.075 / pitch
    return cut(stack(*[(beat, step * n, -2.5 * n) for n in range(int(seconds / step))]), seconds, 0.3)


def rustle(seconds, rate=34):
    """Loose pages."""
    return band(noise(seconds), 1200, 6800) * flutter(seconds, rate, 0.016)


def writes(start, seconds, pitch=1.15):
    """The quill in a hurry."""
    return soft(eq(pitched(take("grimor_pioro", 2), pitch), (80, -30), (300, -8), (900, 2), (2500, 5), (7000, 2), (12000, -10))[length(start):length(start + seconds)], 0.004, 0.02)


def rune(note, seconds, time=0.18):
    """A rune lights up: a thin voice of glass with a breath in it, sliding the last bit up to its note."""
    t = clock(seconds)
    way = note * (1 - 0.035 * np.exp(-t / 0.018))
    sung = np.zeros(len(t))
    for ratio, loud in ((1, 1), (1.004, 0.8), (2.0, 0.22), (3.01, 0.2), (5.19, 0.07)):
        sung += loud * np.exp(-t * (0.7 + 0.3 * ratio) / time) * np.sin(2 * np.pi * np.cumsum(way * ratio) / SR + sfx.rng.uniform(0, 6))
    breath = band(noise(seconds), note * 0.94, note * 1.06) * decay(len(t), time * 1.3)
    return cut(stack((sung * np.minimum(1, t / 0.006), 0, 0), (breath, 0, -5)), seconds, 0.5)


def chime(seconds, pitch=1.0):
    """The sparkle of Fiq's magic recording, C E G over the A of the runes."""
    return cut(pitched(theirs("sfx-magic", 0.04, 1.3), pitch), seconds, 0.6)


def whispers(k, start, seconds, up=0.1, down=0.4):
    """Voices that read the spell."""
    voices = eq(take("grimor_szepty", k), *VOICES)[length(start):length(start + seconds)]
    return voices * shape(len(voices), up, down, max(0.0, seconds - up - down), 1.5)


def pressed(k, size=1.0, seconds=0.5):
    """A seal comes down on parchment: weight, wood and paper at once."""
    stone = eq(pitched(take("grimor_stempel", k % 3), size), *STAMP)
    stone = stone[length((0.1, 0.0, 0.03)[k % 3] / size):]
    knock = band(noise(0.08), 260 * size, 900 * size) * decay(length(0.08), 0.014)
    return cut(stack((tick(500, 5200, 0.004), 0, -2), (stone, 0, 0), (thud(74 * size, 0.07), 0, 0), (knock, 0, -2), (slap(k, 0.6), 0, -5)), seconds, 0.5)


def spell(seconds, dark=0.0):
    """Arcane power that bursts: a short dark pulse with fizz on top."""
    pulse = eq(take("grimor_magia", 0), (40, -20), (90, -7), (250, 2), (1000, 8), (4000, 6), (10000, -8 - dark))
    fizz = theirs("elemental-magic", 0.04, 0.04 + seconds)
    return cut(stack((pulse[length(0.12):], 0, 0), (eq(fizz, (60, -24), (200, -8), (900, 2), (4000, 2), (10000, -10 - dark)), 0, -4)), seconds, 0.6)


# ---------------------------------------------------------------- the attacks

def grimor_kartka(i):
    """A page rips itself out and flies off like a blade."""
    away = dull(stack((swish(i, 0.2, (1.0, 1.08, 0.94)[i]), 0, 0), (rustle(0.5) * rise(np.ones(length(0.5)), 0.2, 0.5, 2), 0, -7)), 15000, 2200)
    return cut(stack((tear(i, 0.19), 0, -4), (away, 0, 0), (slap(i, 1.1), 0.19, 0), (rune((2 * A, 2 * C, 2 * E)[i], 0.4, 0.1), 0.19, -10)), 0.62, 0.4)


def grimor_ptak(i):
    """Three quick folds, and the sheet is a bird."""
    folds = stack(*[(slap(k + i, 1.5 + 0.2 * k, 0.07), 0.055 * k, -4 + k) for k in range(3)])
    bird = dull(stack((wings(i, 0.42, (1.0, 1.12)[i]), 0, 0), (swish(1 + i, 0.03, 1.15), 0, -2)), 14000, 2600)
    song = stack((rune(2 * A, 0.3, 0.06), 0, 0), (rune((2 * C, 2 * E)[i], 0.4, 0.09), 0.06, -1))
    return cut(stack((tear(i + 1, 0.12, 1.2), 0, -8), (folds, 0.02, -2), (bird, 0.17, 0), (song, 0.18, -9)), 0.68, 0.4)


def grimor_trojkat(i):
    """Three sheets land, ink runs from one to the next, and the triangle flares up."""
    sheets = stack(*[(slap(k, 0.8 + 0.12 * k), 0.055 * k, -2 + k) for k in range(3)])
    ink = writes(0.22, 0.3) * np.linspace(0.4, 1, length(0.3))[: len(writes(0.22, 0.3))]
    flare = stack((tick(700, 7000, 0.005), 0, 0), (spell(0.7), 0, 0), (thud(92, 0.06), 0, 0), (rune(A, 0.8, 0.22), 0, -5), (rune(C, 0.8, 0.2), 0.012, -6), (rune(E, 0.8, 0.18), 0.024, -7), (chime(0.8), 0, -9))
    return cut(stack((sheets, 0, -5), (ink, 0, -5), (flare, 0.25, 0)), 1.0, 0.45)


def grimor_trafienie(i):
    """A spell of paper and ink strikes home."""
    ink = band(noise(0.16), 380, 1500) * decay(length(0.16), 0.03)
    zap = eq(theirs("dark-magic", 0.03, 0.3), (80, -20), (200, -2), (800, 6), (4000, 4), (10000, -8))
    return cut(stack((tick(900, 7000, 0.003), 0, 0), (slap((1, 0, 3)[i], (0.8, 0.74, 0.88)[i]), 0, 0), (thud((104, 92, 116)[i], 0.034), 0, 0), (ink, 0.004, -4), (zap, 0, -5),
                     (rune((E, G, A)[i], 0.26, 0.05), 0, -9)), 0.32, 0.5)


def grimor_stempel(i):
    """The great stamp falls, wind first, and presses its mark into the floor."""
    wind = at_peak(eq(pitched(take("grimor_swist", 0), 0.55), (60, -20), (150, -2), (500, 3), (2000, 0), (7000, -14)), 0.27)
    falling = at_peak(sweep(noise(0.4), 1500, 260, 0.5, 1.2) * shape(length(0.4), 0.27, 0.1), 0.27)
    blow = stack((pressed(0, 0.8, 0.8), 0, 0), (pressed(1, 0.62, 0.7), 0, -3), (thud(50, 0.16), 0, 1), (slap(1, 0.5), 0.01, -5), (creak(0.2, 40, 24), 0.12, -14))
    return cut(stack((wind, 0, -7), (falling, 0, -8), (blow, 0.3, 0)), 1.0, 0.45)


def grimor_odcisk(i):
    """The mark that was pressed into the floor goes off."""
    voice = stack(*[(rune(note, 1.0, 0.26), 0.014 * k, -5 - k) for k, note in enumerate((A / 2, A, C, E))])
    up = sweep(noise(0.5), 500, 3600, 0.5, 0.6) * shape(length(0.5), 0.01, 0.45)
    return cut(stack((tick(500, 6500, 0.007), 0, 0), (spell(1.0), 0, 1), (thud(64, 0.12), 0, 1), (voice, 0, 0), (chime(1.0), 0, -7), (up, 0, -5)), 1.05, 0.5)


def grimor_otwarcie(i):
    """The book falls open."""
    cover = eq(take("grimor_ksiega", 0), *PAPER)[length(0.12):length(0.5)]
    return cut(stack((creak(0.22, 30, 60), 0, -8), (rise(even(cover), 0.26, 0.1, 1.4), 0, -2), (slap(1, 0.55), 0.24, 0), (thud(96, 0.03), 0.24, -5), (rustle(0.4, 60), 0, -7), (rune(A, 0.3, 0.1), 0.24, -10)), 0.46, 0.35)


def grimor_lancuchy(i):
    """Chains of letters shoot out of the book and pull tight; somebody reads them aloud."""
    shoot = eq(take("grimor_lancuchy", 1), *IRON)
    wrap = eq(take("grimor_lancuchy", 0), *IRON)[length(0.3):length(0.95)]
    lock = eq(pitched(take("grimor_lancuchy", 2), 0.8), *IRON)[length(0.06):length(0.3)]
    toll = stack((rune(A / 2, 1.0, 0.3), 0, 0), (rune(E / 2, 0.9, 0.26), 0.01, -3))
    return cut(stack((thud(88, 0.06), 0, 1), (shoot, 0, 0), (wrap, 0.1, -4), (lock, 0.3, 0), (thud(120, 0.03), 0.3, -4), (whispers(0, 0.75, 1.0, 0.05, 0.6), 0, -2), (toll, 0, -4)), 1.15, 0.45)


def grimor_karty(i):
    """Five pages open like a hand of cards."""
    fan = stack(*[(slap(k, 0.86 + 0.09 * k), 0.038 * k, -3 + 0.7 * k) for k in range(5)])
    return cut(stack((fan, 0, 0), (rustle(0.26, 80), 0, -8), (stack(*[(rune(note, 0.2, 0.04), 0.038 * k, 0) for k, note in enumerate((A, C, D, E, G))]), 0, -11)), 0.34, 0.35)


def grimor_piec(i):
    """The five of them are off, one after another."""
    flight = stack(*[(swish(k, 0.05, 1.0 + 0.06 * k), 0.04 * k, -0.8 * k) for k in range(5)])
    song = stack(*[(rune(2 * note, 0.36, 0.09), 0.04 * k, -k) for k, note in enumerate((A, C, D, E, G))])
    return cut(stack((slap(1, 0.9), 0.04, 0), (dull(flight, 15000, 2600), 0, 0), (dull(stack((wings(0, 0.5, 1.1), 0, 0), (rustle(0.6), 0, -3)), 12000, 2200), 0.06, -6), (song, 0.04, -9)), 0.75, 0.45)


def grimor_przebudzenie(i):
    """A book as large as a house opens overhead."""
    pages = eq(take("grimor_ksiega", 0), *PAPER)[: length(1.0)]
    cover = eq(pitched(take("grimor_ksiega", 1), 0.6), (50, -14), (120, 0), (500, 4), (2500, 2), (8000, -10))[length(0.8):length(1.8)]
    n = length(1.05)
    drone = sum(tone(np.geomspace(f * 0.94, f, n)) * loud for f, loud in ((55, 1), (110, 0.8), (164.8, 0.4), (220, 0.35), (440, 0.12)))
    opening = stack((even(pages, 0.2), 0, -4), (even(cover, 0.2), 0, 0), (creak(0.9, 9, 22), 0, -6), (drive(drone, 1.5), 0, -2), (even(whispers(1, 0.0, 1.05, 0.5, 0.1)), 0, -3))
    return cut(stack((rise(opening, 0.95, 0.12, 1.7), 0, 0), (slap(1, 0.42), 0.93, 0)), 1.05, 0.2)


def grimor_pieczec(i):
    """One of the seven seals."""
    return cut(stack((pressed(i, (0.9, 0.84, 0.96)[i], 0.45), 0, 0), (spell(0.3, 4), 0, -8), (band(noise(0.22), 900, 3800) * decay(length(0.22), 0.05), 0, -10)), 0.46, 0.45)


def grimor_runa(i):
    """The rune of a seal lights up; dzwieki.yml gives each its own note, always a higher one."""
    return cut(stack((rune(A / 2, 1.0, 0.32), 0, 0), (rune(A, 0.7, 0.2), 0, -5), (rune(2 * A, 0.5, 0.12), 0.01, -9)), 0.95, 0.5)


def grimor_szepty(i):
    """The whole hall reads along while the seals fall, louder and louder."""
    voices = stack((whispers(0, 0.0, 1.85, 0.5, 0.2), 0, 0), (whispers(2, 0.2, 1.8, 0.8, 0.2), 0, -2), (whispers(1, 0.2, 1.8, 1.2, 0.2), 0, -1))
    return cut(voices * np.linspace(0.35, 1, len(voices)) ** 1.2, 1.8, 0.12)


def grimor_zatrzask(i):
    """The book is slammed shut over all of them, and the hall answers."""
    boom = eq(take("grimor_zatrzask", 0), (35, -8), (80, 0), (250, 5), (900, 8), (3000, 4), (9000, -8))
    clap = stack((slap(1, 0.45), 0, 0), (slap(0, 0.5), 0.006, -2), (pressed(1, 0.55, 0.8), 0, 0))
    air = sweep(noise(0.9), 1800, 240, 0.6, 0.5) * shape(length(0.9), 0.01, 0.85)
    chord = stack(*[(rune(note, 1.9, 0.55), 0.01 * k, -4 - 1.5 * k) for k, note in enumerate((A / 4, A / 2, E / 2, A, C))])
    dust = band(noise(1.2), 1500, 6000) * decay(length(1.2), 0.3) * flutter(1.2, 70, 0.01)
    return cut(tail(stack((tick(300, 5600, 0.01), 0, 0), (boom, 0, 2), (thud(44, 0.24), 0, 3), (thud(82, 0.09), 0, 1), (clap, 0, 1), (air, 0, -5), (spell(1.2, 3), 0, -4), (chord, 0.01, -4), (dust, 0.08, -13)), 0.6, 0.16), 2.3, 0.6)


def grimor_wbita(i):
    """A page sticks in a wall and trembles."""
    trembling = band(noise(0.26), 1400, 6000) * decay(length(0.26), 0.07) * (0.5 + 0.5 * np.sin(2 * np.pi * (46, 52)[i] * clock(0.26)))
    return cut(stack((tick(1200, 8000, 0.003), 0, -6), (slap((0, 2)[i], 1.2), 0, 0), (thud(180, 0.02), 0, -1), (trembling, 0.01, -4)), 0.3, 0.45)


def grimor_rozsyp(i):
    """A page that found nobody falls apart into letters."""
    return cut(stack((rustle(0.42, 90) * decay(length(0.42), 0.14), 0, 0), (whispers(2, 0.42, 0.45, 0.03, 0.35), 0, -6), (rune(2 * A, 0.4, 0.1), 0, -12)), 0.45, 0.5)


SWINGS = {"grimor_kartka": 0.2, "grimor_ptak": 0.2, "grimor_przebudzenie": 0.95}
FILES = {grimor_kartka: 3, grimor_ptak: 2, grimor_trojkat: 1, grimor_trafienie: 3, grimor_stempel: 1, grimor_odcisk: 1, grimor_otwarcie: 1, grimor_lancuchy: 1, grimor_karty: 1,
         grimor_piec: 1, grimor_przebudzenie: 1, grimor_pieczec: 3, grimor_runa: 1, grimor_szepty: 1, grimor_zatrzask: 1, grimor_wbita: 2, grimor_rozsyp: 1}
