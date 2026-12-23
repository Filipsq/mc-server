"""HANAMI, the Cherry Blade: silk, petals, bamboo and one plucked string.

Everything soft comes first here: cloth and petals carry the cuts, and the steel is only a thin line on top. What rings is
wood, never metal, and it stands on the open scale D E G A B, so that any two chimes fit together. Only the last cut of
the storm lets the steel ring out, because by then everything else has gone quiet.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

import legendy_sfx as sfx
from legendy_attack_sfx import at_peak, dull, eq, even, flip, piece, rise, slash, stack, take, theirs, thud, tick
from legendy_sfx import SR, band, clock, cut, decay, length, noise, pitched, shape, sweep, tail, tone

TAKES = {
    "hanami_ciecie": (0.6, "Light fast katana slash, thin elegant blade, soft quick swish, close, dry", (0, 1, 2)),
    "hanami_platki": (0.8, "Dry flower petals fluttering, short gentle rustle of thin paper, close, dry", (0, 1, 2)),
    "hanami_wachlarz": (0.7, "Wooden folding hand fan snapped open with one flick, close, dry", (0, 1, 2)),
    "hanami_powiew": (1.4, "Soft short gust of wind, airy, close, no voices, no music", (0, 1)),
    "hanami_jedwab": (0.6, "Fast airy whoosh of a thin silk scarf, bright and light, one quick pass right next to the ear", (0, 1, 2)),
    "hanami_dzwonki": (1.6, "Bamboo wind chimes, a few soft hollow wooden knocks, close, dry", (0, 1, 2)),
    "hanami_rozkwit": (1.0, "Flock of paper wings opening at once, bright quick flutter with a soft puff of air, close", (0, 1)),
    "hanami_rzeka": (2.4, "Long flowing gust of wind full of leaves rushing past the listener", (0, 1)),
    "hanami_drzewo": (1.6, "Tree growing out of the ground very fast, creaking wood and rustling branches, no music", (0, 1)),
    "hanami_wichura": (4.0, "Strong swirling whirlwind full of dry leaves, steady, no voices, no music", (0, 1)),
    "hanami_stal": (1.8, "Single very precise katana cut, thin clean steel, long quiet ring afterwards, dry", (0, 1)),
    "hanami_trafienie": (0.5, "Quick precise blade cut through thick cloth, short, muted, dry", (0, 1, 2)),
}

D, E, G, A, B = 293.66, 329.63, 392.0, 440.0, 493.88
THIN = ((120, -26), (400, -10), (1500, 0), (4500, 3), (9000, -2), (14000, -14))  # a blade without weight
SILK = ((100, -26), (300, -9), (900, 0), (3000, 2), (7000, -2), (13000, -14))
LEAF = ((150, -26), (500, -7), (1500, 2), (5000, 5), (11000, -5))
WOOD = ((60, -16), (180, -3), (600, 3), (2500, 4), (8000, -4))


def bamboo(note, seconds=0.5):
    """One hollow stick knocked by another: a round note that is gone at once."""
    t = clock(seconds)
    body = sum(loud * np.sin(2 * np.pi * note * part * t) * np.exp(-t / time) for part, loud, time in ((1, 1, 0.12), (2.71, 0.34, 0.05), (5.3, 0.15, 0.02)))
    return soft_start(stack((body, 0, 0), (band(noise(seconds), 900, 5200) * decay(length(seconds), 0.004), 0, -7)))


def soft_start(x):
    x[: length(0.001)] *= np.linspace(0, 1, length(0.001))
    return x


def koto(note, seconds=1.3, damp=0.994, dark=0.42):
    """A plucked silk string: noise that runs around a loop and loses its edge on every turn."""
    turn = int(SR / note)
    line = band(sfx.rng.uniform(-1, 1, turn * 4), 120, 6500)[:turn]
    line -= line.mean()
    out = []
    for _ in range(int(length(seconds) / turn) + 1):
        out.append(line)
        line = damp * ((1 - dark) * line + dark * np.roll(line, 1))
    string = pitched(np.concatenate(out), note * turn / SR)[: length(seconds)]
    pluck = band(noise(0.03), 700, 4200) * decay(length(0.03), 0.004)
    return soft_start(stack((string * shape(len(string), 0.001, seconds * 0.6, seconds * 0.4), 0, 0), (pluck, 0, -10)))


def silk(k, peak, pitch=1.0):
    """Cloth pulled through the air."""
    return at_peak(eq(pitched(take("hanami_jedwab", (1, 2)[k % 2]), pitch), *SILK), peak)


def petals(k, seconds, start=0.0):
    """Many small dry leaves."""
    source, first = (("hanami_platki", 0.02), ("hanami_platki", 0.2), ("hanami_rozkwit", 0.18), ("hanami_rozkwit", 0.24))[k % 4]
    dry = even(eq(take(source, k % 2), *LEAF), 0.12)[length(first + start):]
    return dry[: length(seconds)] * shape(min(len(dry), length(seconds)), 0.012, seconds * 0.8, 0)


def edge(k, peak, pitch=1.2):
    """The steel itself, thin and light."""
    ours = at_peak(eq(take("hanami_ciecie", k % 3), *THIN), peak)
    return stack((at_peak(eq(pitched(slash((0, 2, 1)[k % 3], 0.2), pitch), *THIN), peak), 0, 0), (ours, 0, -4))


def gust(seconds, first, last, attack, width=0.5):
    n = length(seconds)
    return sweep(noise(seconds), first, last, width) * shape(n, attack, seconds - attack - 0.01, 0, 1.6)


def hanami_ciecie(i):
    return cut(stack((edge(i, 0.05, (1.2, 1.3, 1.12)[i]), 0, 0), (silk(i, 0.05, (1.0, 1.0, 0.88)[i]), 0, -1), (petals(i, 0.34), 0.07, -10), (bamboo((A, B, G)[i] * 2), 0.05, -17)), 0.44, 0.55)


def hanami_powiew(i):
    """A fan snaps open, and the air it moves comes back towards the one who holds it."""
    ribs = stack(*[(tick(1300 + 150 * k, 6500, 0.0035), 0.011 * k, -6 + k) for k in range(6)])
    snap = eq(piece(take("hanami_wachlarz", 0), 0.0, 0.09), *WOOD)
    back = at_peak(flip(gust(0.42, 520, 2300, 0.05)), 0.4)
    return cut(stack((ribs, 0.0, -3), (snap, 0.065, -3), (silk(1, 0.075, 0.82), 0, 0), (gust(0.3, 700, 2400, 0.03), 0.045, -2), (back, 0.05, -5), (petals(1, 0.4), 0.08, -10)), 0.56, 0.35)


def hanami_wstega(i):
    """One turn of the ribbon."""
    whirl = at_peak(sweep(noise(0.3), (900, 1100, 1300)[i], (2600, 3000, 3500)[i], 0.42) * shape(length(0.3), 0.06, 0.2), 0.06)
    return cut(stack((silk(i, 0.05, (0.94, 1.0, 1.1)[i]), 0, 0), (whirl, 0, -3), (edge(1 + i, 0.05, 1.35), 0, -5), (petals(i + 1, 0.2), 0.05, -11)), 0.3, 0.5)


def hanami_dzwonek(i):
    """The bamboo chime on D; dzwieki.yml plays it higher and lower to make its little melodies."""
    real = eq(piece(take("hanami_dzwonki", (1, 2)[i]), (0.12, 0.06)[i], 0.3), *WOOD)
    return cut(tail(stack((bamboo(D * 2, 0.6), 0, 0), (bamboo(D, 0.6), 0.004, -7), (real, 0, -14)), 0.25, 0.12), 0.6, 0.5)


def hanami_trafienie(i):
    """The blade goes through as if through cloth: short and soft, with one dry knock inside."""
    cloth = eq(take("hanami_trafienie", (1, 0, 2)[i]), (80, -16), (200, 0), (800, 2), (3000, 3), (8000, -6))[: length(0.24)]
    fist = eq(theirs("punch", 0, 0.2, 0.01), (60, -10), (200, 2), (2000, 0), (8000, -12))
    return cut(stack((tick(1100, 7000, 0.003), 0, -2), (thud((126, 142, 116)[i], 0.034), 0, 0), (fist, 0, -5), (cloth * decay(len(cloth), 0.08), 0, 0), (petals(i, 0.2), 0.02, -10),
                      (bamboo((G, A, E)[i]), 0, -12)), 0.27, 0.5)


def hanami_paki(i):
    """Two buds swell on both sides."""
    twig = rise(even(eq(piece(take("hanami_drzewo", 1), 0.2, 0.7), *WOOD)), 0.25, 0.05, 1.3)
    full = rise(even(eq(piece(take("hanami_rozkwit", 1), 0.15, 0.7), *LEAF)), 0.25, 0.06, 1.6)
    return cut(stack((rise(sweep(noise(0.5), 320, 1500, 0.5), 0.25, 0.06, 1.6), 0, 0), (full, 0, -4), (twig, 0, -5)), 0.36, 0.3)


def hanami_kwiat(i):
    """A blossom as big as a man opens: a soft blow of air, and its petals are blades."""
    puff = stack((thud((74, 66)[i], 0.08), 0, 0), (gust(0.34, 420, 1300, 0.02, 0.6), 0, -1))
    opened = even(eq(take("hanami_rozkwit", i)[length(0.2):], *LEAF))[: length(0.5)]
    return cut(stack((puff, 0, 0), (opened * shape(len(opened), 0.01, 0.42), 0, -4), (edge(i, 0.05, 1.05), 0, -3), (bamboo((D, G)[i], 0.6), 0.02, -5), (bamboo((A, B)[i], 0.6), 0.05, -8),
                      (bamboo((D * 2, E * 2)[i], 0.5), 0.1, -12)), 0.66, 0.5)


def hanami_rzeka(i):
    """The river of petals: it sets out with a cut and flows away down the hall."""
    leaves = eq(take("hanami_rzeka", 1)[length(0.25):], *LEAF)[: length(1.6)]
    stream = stack((leaves * shape(len(leaves), 0.08, 1.2, 0.25), 0, 0), (sweep(noise(1.6), 1900, 620, 0.5) * shape(length(1.6), 0.07, 1.2, 0.25), 0, -2))
    chimes = stack(*[(bamboo(note * 2, 0.5), 0.12 + 0.13 * k + 0.03 * (k % 2), -1.6 * k) for k, note in enumerate((B, A, G, A, E, D))])
    return cut(stack((edge(0, 0.05, 1.1), 0, -2), (silk(1, 0.05, 0.8), 0, -1), (dull(stream, 9000, 2200), 0.02, 0), (chimes, 0, -9)), 1.6, 0.45)


def hanami_drzewo(i):
    """A cherry tree grows up in the time of a breath: wood first, then every branch at once."""
    trunk = even(eq(take("hanami_drzewo", 0), (60, -10), (150, 1), (600, 4), (2500, 5), (8000, -2)), 0.12)
    crown = even(eq(take("hanami_drzewo", 1)[length(0.3):], *LEAF), 0.12)[: length(0.9)]
    roots = tone(np.geomspace(62, 124, length(0.4))) * shape(length(0.4), 0.2, 0.18)
    return cut(stack((rise(trunk, 0.2, 0.5, 1.2), 0, 0), (crown * shape(len(crown), 0.08, 0.75), 0.14, -3), (roots, 0, -5), (gust(0.5, 380, 1700, 0.2), 0, -3), (thud(82, 0.06), 0.2, -3)), 1.1, 0.5)


def hanami_akord(i):
    """Warm strings for the one who stands under the tree."""
    strings = stack(*[(koto(note, 1.6), 0.045 * k, -0.6 * k) for k, note in enumerate((D / 2, A / 2, D, E, A, D * 2))])
    air = band(sum(tone(np.full(length(1.6), note)) for note in (D / 2, A / 2, D)), 100, 900) * shape(length(1.6), 0.25, 1.2)
    return cut(tail(stack((strings, 0, 0), (air, 0, -9), (petals(2, 0.5), 0.1, -16)), 0.4, 0.2), 1.9, 0.6)


def hanami_krag(i):
    """The fallen petals get up and cut, all around."""
    round_ = at_peak(sweep(noise(0.42), (800, 1000)[i], (2800, 3300)[i], 0.45) * shape(length(0.42), 0.08, 0.3), 0.06)
    return cut(stack((round_, 0, 0), (silk(i, 0.05, 0.86), 0, 0), (edge(2 - i, 0.05, 1.25), 0, -3), (petals(2 + i, 0.34), 0.03, -6), (bamboo((A, D * 2)[i], 0.5), 0.05, -11)), 0.44, 0.5)


def hanami_zrywa(i):
    """The wind gets up: every petal in the hall begins to move."""
    storm = even(eq(take("hanami_wichura", 1)[length(0.4):], (150, -20), (600, -2), (1500, 4), (5000, -2), (11000, -12)), 0.2)[: length(0.9)]
    trunk = even(eq(take("hanami_drzewo", 0), *WOOD), 0.12)[: length(0.9)]
    return cut(stack((rise(sweep(noise(0.9), 260, 1300, 0.5), 0.6, 0.12, 1.8), 0, 0), (rise(storm, 0.6, 0.12, 2.0), 0, -3), (rise(trunk, 0.6, 0.1, 1.2), 0, -3),
                      (stack(*[(bamboo(note * 2, 0.4), 0.06 + 0.12 * k, k) for k, note in enumerate((D, E, G, B))]), 0, -10)), 0.82, 0.25)


def hanami_burza(i):
    """The storm itself. It turns, and it stops in the middle of a breath, one moment before the last cut."""
    seconds = 1.93
    leaves = even(eq(take("hanami_wichura", 0)[length(0.7):], (150, -20), (600, -2), (1500, 4), (5000, -1), (11000, -10)), 0.3)[: length(seconds)]
    turning = 0.62 + 0.38 * np.sin(2 * np.pi * 3.3 * clock(seconds))
    low = sweep(noise(seconds), 340, 620, 0.55) * turning
    high = sweep(noise(seconds), 1300, 2600, 0.45) * (0.62 - 0.38 * np.sin(2 * np.pi * 3.3 * clock(seconds)))
    chimes = stack(*[(bamboo(note * 2, 0.4), at, -abs(k % 3)) for k, (at, note) in enumerate(((0.08, B), (0.31, A), (0.42, D * 2), (0.71, G), (0.86, E), (1.1, B), (1.22, A), (1.5, D * 2), (1.6, E * 2)))])
    all_ = stack((leaves, 0, 0), (low, 0, 0), (high, 0, -3), (chimes, 0, -9))[: length(seconds)]
    return all_ * shape(len(all_), 0.09, 0.1, seconds - 0.2, 1.2)


def hanami_platki(i):
    """One of the many cuts inside the storm."""
    return cut(stack((silk(i, 0.05, (1.06, 1.16, 0.96)[i]), 0, 0), (edge(i, 0.05, (1.4, 1.5, 1.3)[i]), 0, -4), (petals(i, 0.18), 0.03, -8)), 0.24, 0.5)


def hanami_ostatnie(i):
    """The last cut, alone in the silence: clean steel that goes on ringing, one string, and petals that come down."""
    steel = eq(theirs("metallic-impact", 0, 1.2, 0.004), (150, -30), (500, -10), (1800, 0), (6000, 2), (12000, -10))
    long = stack(*[(np.sin(2 * np.pi * note * clock(1.7)) * decay(length(1.7), time) * shape(length(1.7), 0.004, 1.6), 0, loud) for note, time, loud in ((D * 4, 0.5, 0), (A * 6.02, 0.3, -6), (D * 11.1, 0.16, -10))])
    real = at_peak(eq(piece(take("hanami_stal", 0), 0.0, 0.16), *THIN), 0.03)
    down = petals(2, 0.6)
    return cut(tail(stack((real, 0, 0), (at_peak(edge(0, 0.05, 1.0), 0.03), 0, 0), (steel, 0.03, -5), (long, 0.03, -9), (thud(88, 0.07), 0.03, -4), (koto(D / 2, 1.8), 0.05, -7), (koto(A / 2, 1.6), 0.11, -10),
                          (down, 0.5, -17), (bamboo(D * 2, 0.6), 0.95, -17)), 0.5, 0.14), 2.3, 0.5)


SWINGS = {"hanami_ciecie": 0.05, "hanami_powiew": 0.07, "hanami_wstega": 0.05, "hanami_paki": 0.25, "hanami_rzeka": 0.05, "hanami_drzewo": 0.2, "hanami_krag": 0.05, "hanami_zrywa": 0.6}
FILES = {hanami_ciecie: 3, hanami_powiew: 2, hanami_wstega: 3, hanami_dzwonek: 2, hanami_trafienie: 3, hanami_paki: 1, hanami_kwiat: 2, hanami_rzeka: 1, hanami_drzewo: 1, hanami_akord: 1,
         hanami_krag: 2, hanami_zrywa: 1, hanami_burza: 1, hanami_platki: 3, hanami_ostatnie: 1}
