"""NOCTIS, the Scythe of the Abyss: a long blade that is drawn in, a chain, and something that breathes in.

A sword's cut flies away from the player; this one comes back. So the breath in front of every blow is backwards: it grows,
it is loudest where the blade closes, and it stops there as if a mouth had shut. The steel is long and low and scrapes, and
the chain on the shaft rattles after it. Souls are the only bright thing here. They all sing on C sharp, E and G sharp.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

import legendy_sfx as sfx
from legendy_attack_sfx import at_peak, drive, dull, eq, even, flip, piece, rise, slam, slash, stack, take, theirs, thud, tick, wander
from legendy_sfx import SR, clock, cut, decay, echo, length, noise, pitched, ring, shape, sweep, tail

TAKES = {
    "noctis_kosa": (0.9, "Huge farming scythe swung through the air, long heavy metallic blade whoosh, close, dry", (0, 1, 2)),
    "noctis_zgrzyt": (0.8, "Whetstone dragged once along a long steel scythe blade, bright metallic scrape, close, dry", (0, 1)),
    "noctis_lancuch": (0.6, "Short thin chain rattling once, light metal links, close, dry", (0, 1)),
    "noctis_wdech": (1.2, "Huge creature breathing in deeply, long airy suction that ends abruptly, no voice, no growl", (0, 1)),
    "noctis_westchnienie": (1.0, "Soft ghostly sigh of relief, breathy airy exhale, close, dry", (0, 1)),
    "noctis_trafienie": (0.6, "Heavy curved blade hooking into thick leather armor, deep solid slice, close, dry", (0, 1, 2)),
    "noctis_wir": (1.6, "Large heavy blade spinning fast through the air like a propeller, rhythmic whooshes", (0, 1)),
    "noctis_lapanie": (0.6, "Catching a heavy wooden pole with metal fittings in the hand, solid grab and short metal rattle, close, dry", (0, 1)),
    "noctis_oko": (1.2, "Ancient stone lid sliding open, short grinding, then a hollow resonant hum, eerie, close", (0, 1)),
    "noctis_rozdarcie": (1.4, "Thick canvas ripped open by a long blade in one pull, then a hollow roar of wind from the hole", (0, 1)),
    "noctis_otchlan": (3.0, "Many ghosts whispering at the same time in a cave, hissing breathy whispers without words, airy, bright, no music", (0, 1)),
    "noctis_zatrzask": (1.0, "Two thick stone slabs slammed together once, hard loud clack, close, dry", (0,)),
}

CIS, E, GIS = 277.18, 329.63, 415.3
LONG = ((50, -22), (110, -10), (250, 0), (900, 4), (3000, 4), (8000, -2), (14000, -12))  # a blade as long as a man
STEEL = ((200, -26), (700, -8), (1600, 0), (4500, 2), (9000, -4), (14000, -14))
AIR = ((60, -20), (150, -6), (400, 2), (1500, 7), (4000, 4), (10000, -4))
GHOST = ((150, -22), (500, -4), (1500, 2), (5000, 0), (10000, -8))


def blade(k, peak, pitch=1.0):
    """The scythe on its way: thick air, and the edge above it."""
    ours = at_peak(eq(pitched(take("noctis_kosa", k % 3), pitch), *LONG), peak)
    edge = at_peak(eq(pitched(slash((1, 0, 2)[k % 3], 0.2), 0.72 * pitch), (100, -22), (400, -3), (1500, 2), (5000, 0), (12000, -10)), peak)
    return stack((ours, 0, 0), (edge, 0, -2))


def scrape(k, peak, pitch=1.0):
    """The edge itself: long steel that is drawn, not struck. It gets louder up to the blow."""
    raw = even(eq(pitched(take("noctis_zgrzyt", k % 2), pitch), *STEEL), 0.06)[length(0.15):]
    return cut(rise(raw, peak, 0.12, 1.4), peak + 0.16, 0.4)


def chain(count, seconds, first=0.0):
    """Links that knock against one another, fewer and fewer."""
    links = [(ring(0.07, [(sfx.rng.uniform(2100, 3900), 1), (sfx.rng.uniform(4300, 6800), 0.7)], 0.014), first + seconds * (k / count) ** 1.25, -0.9 * k) for k in range(count)]
    return stack(*links, (eq(take("noctis_lancuch", 0), (1500, -30), (4000, -6), (9000, -10))[: length(seconds)] * decay(length(min(seconds, 0.6)), seconds / 2.5)[: length(seconds)], first, -12))


def inhale(k, seconds, first=260, last=1500):
    """Breath that is drawn in, and stops at once at the end of `seconds`."""
    voice = even(eq(take("noctis_wdech", k % 2), *AIR), 0.12)[: length(seconds + 0.03)]
    air = sweep(noise(seconds + 0.03), first, last, 0.5)
    return stack((rise(voice, seconds, 0.03, 1.5), 0, 0), (rise(air, seconds, 0.03, 1.8), 0, -1))


def sigh(k, seconds, pitch=1.0):
    voice = eq(pitched(take("noctis_westchnienie", k % 2), pitch), *GHOST)
    return voice[: length(seconds)] * shape(min(len(voice), length(seconds)), 0.04, seconds - 0.05, 0, 1.4)


def soul(note, seconds=0.5, up=1.12, delay=0.0):
    """A small light that sings: a pure note with breath around it, and it flies upwards."""
    n = length(seconds)
    way = note * np.linspace(1, up, n) * (1 + 0.012 * np.sin(2 * np.pi * 6.5 * clock(seconds)))
    voice = np.sin(2 * np.pi * np.cumsum(way) / SR) + 0.32 * np.sin(4 * np.pi * np.cumsum(way) / SR) + 0.1 * np.sin(6 * np.pi * np.cumsum(way) / SR)
    air = sweep(noise(seconds), note * 3, note * 4.6, 0.16)
    env = shape(n, 0.05, seconds - 0.06, 0, 1.6)
    return stack((voice * env, delay, 0), (air * env, delay, -7))


def void(freq, seconds, attack=0.04):
    """Where nothing is: two low notes that rub against each other, with overtones for small speakers."""
    t = clock(seconds)
    body = np.sin(2 * np.pi * freq * t) + np.sin(2 * np.pi * freq * 1.059 * t)
    return drive(body, 3) * shape(length(seconds), attack, seconds - attack, 0, 1.5)


def noctis_ciecie(i):
    """The wide cut. It starts far outside and closes in front of the player."""
    hum = ring(0.5, [((554, 494, 622)[i], 1), ((1409, 1290, 1533)[i], 0.5), (2950, 0.25)], 0.16)
    return cut(stack((inhale(i, 0.15), 0, -5), (blade(i, 0.13, (1.0, 0.95, 1.08)[i]), 0, 0), (scrape(i, 0.14, (1.1, 1.0, 1.2)[i]), 0, -7), (hum, 0.13, -14),
                      (chain(5, 0.17), 0.16, -10)), 0.52, 0.45)


def noctis_powrot(i):
    """The same blade on its way back, lower, and the floor comes with it."""
    drag = even(eq(take("noctis_zgrzyt", 1), (80, -20), (250, 0), (900, 3), (3000, -6), (9000, -18)), 0.06)[: length(0.4)]
    pull = at_peak(flip(sweep(noise(0.36), 1500, 240, 0.5) * shape(length(0.36), 0.03, 0.32)), 0.3)
    return cut(stack((blade(1 + i, 0.15, (0.82, 0.76)[i]), 0, 0), (scrape(1, 0.16, 0.74), 0, -6), (rise(pitched(drag, 0.8), 0.3, 0.05, 0.8), 0.02, -7), (pull, 0, -5), (thud(74, 0.05), 0.15, -5),
                      (chain(6, 0.22), 0.19, -13)), 0.6, 0.4)


def noctis_zniwa(i):
    """The harvest: once all the way round, and the hall breathes out."""
    whirl = sweep(noise(0.5), 300, 1100, 0.5) * shape(length(0.5), 0.16, 0.3)
    after = blade(2, 0.13, 0.78) * np.linspace(1, 0.5, len(blade(2, 0.13, 0.78)))
    return cut(tail(stack((inhale(0, 0.17, 200, 1100), 0, -4), (blade(0, 0.16, 0.86), 0, 0), (after, 0.13, -4), (scrape(0, 0.17, 0.8), 0, -7), (whirl, 0.02, -2), (thud(62, 0.1), 0.16, -1),
                           (void(CIS / 4, 0.6), 0.16, -9), (sigh(0, 0.9, 0.8), 0.26, -6), (chain(7, 0.3), 0.24, -14)), 0.3, 0.12), 1.25, 0.45)


def noctis_dusza(i):
    """What a struck enemy loses."""
    note = (CIS, E, GIS)[i] * 2
    return cut(tail(stack((soul(note, 0.5), 0, 0), (soul(note * 1.5, 0.4, 1.12, 0.05), 0, -9), (sigh(1, 0.4, 1.3), 0, -8)), 0.25, 0.14), 0.62, 0.5)


def noctis_trafienie(i):
    """The hook catches: a dull hole of a blow, and steel that is pulled out of it."""
    hook = eq(take("noctis_trafienie", i), (60, -14), (140, -2), (500, 4), (2500, 5), (8000, -4))[: length(0.28)]
    fist = eq(theirs("punch", 0, 0.24, 0.01), (50, -8), (120, 0), (2000, 0), (8000, -14))
    out = flip(sweep(noise(0.12), 2600, 700, 0.4) * shape(length(0.12), 0.01, 0.1))
    return cut(stack((tick(700, 5000, 0.004), 0, -3), (at_peak(hook, 0.012), 0, 0), (thud((96, 88, 108)[i], 0.05), 0, 0), (fist, 0, -4), (out, 0.05, -8), (ring(0.2, [((831, 740, 932)[i], 1), (2210, 0.5)], 0.05), 0, -15)), 0.32, 0.5)


def noctis_rzut(i):
    """It leaves the hand and goes round and round, further and further away."""
    turns = np.concatenate([[0], np.cumsum(np.full(7, 0.105))])
    away = [(dull(blade(k, 0.05, 1.0 - 0.02 * k)[: length(0.2)], 9000 - 1000 * k, 3000), 0.02 + at, -1.7 * k) for k, at in enumerate(turns)]
    spun = even(eq(take("noctis_wir", 1), *LONG), 0.1)[length(0.1):length(0.9)]
    return cut(stack((blade(2, 0.05, 0.95), 0.0, 1), (tick(400, 3000, 0.006), 0.05, -6), *away, (spun * shape(len(spun), 0.04, 0.7, 0, 1.3), 0.03, -6), (chain(5, 0.2), 0.08, -13)), 0.86, 0.4)


def noctis_zawrot(i):
    """Out there it stops, hangs for a moment, and comes back."""
    stop = eq(flip(eq(theirs("wind-magic-5", 0, 0.5, 0.05), *AIR)), (80, -12), (400, 0), (6000, -6))[-length(0.24):]
    near = [(dull(blade(k, 0.05, 0.9 + 0.03 * k)[: length(0.18)], 2600 + 1400 * k, 6000), 0.08 + 0.105 * k, -7 + 2 * k) for k in range(4)]
    return cut(stack((rise(stop, 0.08, 0.14, 1.2), 0, -4), (ring(0.4, [(554, 1), (1380, 0.6), (2790, 0.4)], 0.12), 0.05, -9), *near), 0.6, 0.35)


def noctis_lapie(i):
    """Back in the hand; dzwieki.yml starts it 0.2 s before the catch."""
    grab = eq(take("noctis_lapanie", 1), (60, -8), (150, 2), (800, 4), (4000, 4), (10000, -6))
    return cut(stack((rise(blade(1, 0.2, 1.05), 0.2, 0.04, 1.6), 0, -1), (at_peak(grab, 0.03)[: length(0.26)], 0.17, 0), (thud(120, 0.03), 0.2, -1), (tick(900, 6000, 0.003), 0.2, -4), (chain(8, 0.28), 0.22, -7)), 0.62, 0.4)


def noctis_oko(i):
    """A lid of stone, and behind it something looks."""
    lid = even(eq(take("noctis_oko", 1), (60, -14), (150, -2), (500, 4), (2500, 4), (8000, -6)), 0.1)[: length(0.5)]
    look = stack((void(CIS / 2, 0.8, 0.2), 0, 0), (soul(CIS * 2, 0.6, 0.94), 0.12, -10))
    return cut(stack((rise(lid, 0.2, 0.3, 1.1), 0, 0), (look, 0.12, -4), (thud(70, 0.07), 0.2, -4)), 0.86, 0.5)


def noctis_wdech(i):
    """One pull of the black hole: everything rushes in, and at the end it is swallowed."""
    peak = 0.2
    dust = rise(sfx.grains(0.24, 26, lambda k: tick(900 + 200 * (k % 5), 6000, 0.0016), 0.5), peak, 0.03, 1.2)
    gulp = stack((thud((58, 50)[i], 0.09), 0, 0), (tick(200, 1800, 0.01), 0, -5))
    return cut(stack((inhale(i, peak, (240, 190)[i], (1900, 1600)[i]), 0, 0), (dust, 0, -9), (rise(void(CIS / 4, 0.3, 0.1), peak, 0.04, 1.4), 0, -6), (gulp, peak, 0)), 0.52, 0.5)


def noctis_szczeki(i):
    """Two sickles shut like a jaw."""
    shut = eq(piece(take("noctis_zatrzask", 0), 0.13, 0.3), (60, -10), (150, 0), (700, 4), (4000, 5), (10000, -4))
    steel = stack((ring(0.45, [(554, 1), (587, 0.9), (1480, 0.6), (2960, 0.4)], 0.12), 0, 0))
    return cut(stack((blade(0, 0.13, 1.02), 0, -1), (blade(2, 0.13, 0.84), 0.01, -1), (scrape(0, 0.15, 1.05), 0, -5), (scrape(1, 0.15, 0.8), 0, -6), (inhale(1, 0.15, 260, 1800), 0, -5),
                      (at_peak(shut, 0.01), 0.14, 1), (thud(72, 0.09), 0.15, 1), (steel, 0.15, -9), (chain(5, 0.18), 0.2, -14)), 0.72, 0.5)


def noctis_wysysanie(i):
    """The stolen strength runs along its threads to the player: a chord that climbs, and a breath that is let out."""
    notes = [(soul(note * 2, 0.45, 1.06), 0.07 * k, -3 + 0.7 * k) for k, note in enumerate((CIS, E, GIS, CIS * 2, E * 2))]
    stream = at_peak(sweep(noise(0.7), 500, 2600, 0.4) * shape(length(0.7), 0.3, 0.38), 0.32)
    return cut(tail(stack(*notes, (stream, 0, -4), (sigh(0, 0.8, 1.1), 0.34, -8)), 0.3, 0.16), 1.15, 0.45)


def noctis_rozdarcie(i):
    """The world is cut like cloth, and behind it is wind."""
    rip = eq(take("noctis_rozdarcie", 0), (80, -16), (250, 0), (1200, 4), (5000, 2), (11000, -6))[length(0.1):length(0.9)]
    rip = rip * np.linspace(0.45, 1, len(rip)) ** 1.5
    hole = even(eq(take("noctis_rozdarcie", 1), (80, -10), (250, 2), (1200, 3), (5000, -5), (11000, -14)), 0.1)[length(0.55):length(1.05)]
    return cut(stack((blade(0, 0.1, 0.7), 0, -2), (scrape(1, 0.12, 0.66), 0, -8), (soft_end(rip), 0.06, 0), (hole * shape(len(hole), 0.05, 0.42), 0.7, -4), (void(CIS / 4, 0.9, 0.3), 0.3, -6), (thud(54, 0.12), 0.72, 0),
                      (ring(0.6, [(1109, 1), (1661, 0.6), (3322, 0.4)], 0.2), 0.72, -13)), 1.3, 0.35)


def soft_end(x):
    x[-length(0.02):] *= np.linspace(1, 0, length(0.02))
    return x


def noctis_szepty(i):
    """What lives behind the rift. It breaks off in the middle of a word."""
    seconds = 1.95
    crowd = even(eq(take("noctis_otchlan", 0), *GHOST), 0.3)[length(0.35):length(0.35 + seconds)]
    near = eq(take("noctis_otchlan", 1), *GHOST)[length(0.4):length(0.4 + seconds)] * (0.6 + 0.4 * np.sin(2 * np.pi * 1.9 * clock(seconds)))
    low = wander(void(CIS / 4, seconds, 0.1), 0.05, 2)
    voices = [(soul(note, 0.7, bend), at, -4) for note, bend, at in ((CIS * 2, 0.94, 0.1), (E * 2, 0.94, 0.55), (CIS * 2.12, 0.92, 0.95), (GIS * 2, 0.94, 1.3))]
    all_ = stack((crowd, 0, 0), (near, 0, -5), (low, 0, -7), *[(v, at, db - 8) for v, at, db in voices])[: length(seconds)]
    return all_ * shape(len(all_), 0.12, 0.03, seconds - 0.16, 1.0)


def noctis_szczelina(i):
    """The blade comes out of the rift: first the breath of the hole, then the edge, already loud."""
    gap = inhale(i, 0.09, 500, 2400)
    edge = ring(0.25, [((740, 659, 831)[i], 1), ((1870, 1700, 2090)[i], 0.6)], 0.07)
    return cut(stack((gap, 0, -4), (blade(i, 0.09, (1.12, 1.0, 1.24)[i]), 0, 0), (scrape(i, 0.09, (1.3, 1.15, 1.45)[i]), 0, -7), (thud((84, 78, 92)[i], 0.035), 0.09, -4), (edge, 0.09, -13)), 0.3, 0.45)


def noctis_zatrzask(i):
    """It shuts. After that there is nothing but the note that was always there."""
    pull = rise(stack((inhale(1, 0.24, 300, 2600), 0, 0), (rise(sweep(noise(0.27), 3000, 500, 0.4), 0.24, 0.03, 1.2), 0, -3)), 0.24, 0.02, 1.2)
    slab = eq(piece(take("noctis_zatrzask", 0), 0.13, 0.34), (50, -6), (120, 2), (600, 5), (3500, 5), (10000, -5))
    dead = stack((soul(CIS, 1.1, 0.98), 0.1, 0), (soul(CIS * 1.5, 0.9, 0.98), 0.14, -6))
    return cut(tail(stack((pull, 0, -2), (at_peak(slab, 0.01), 0.23, 2), (slam(0.6), 0.24, 0), (thud(46, 0.2), 0.24, 1), (dead, 0.3, -15), (dull(echo(sigh(1, 0.5, 0.7), 0.2, 0.5, 3), 5000, 900), 0.4, -13)), 0.4, 0.14), 1.7, 0.5)


SWINGS = {"noctis_ciecie": 0.13, "noctis_powrot": 0.15, "noctis_zniwa": 0.16, "noctis_rzut": 0.05, "noctis_lapie": 0.2, "noctis_oko": 0.2, "noctis_wdech": 0.2, "noctis_szczeki": 0.15,
          "noctis_wysysanie": 0.3, "noctis_rozdarcie": 0.72, "noctis_szczelina": 0.09, "noctis_zatrzask": 0.24, "noctis_dusza": 0.05}
FILES = {noctis_ciecie: 3, noctis_powrot: 2, noctis_zniwa: 1, noctis_dusza: 3, noctis_trafienie: 3, noctis_rzut: 1, noctis_zawrot: 1, noctis_lapie: 1, noctis_oko: 1, noctis_wdech: 2,
         noctis_szczeki: 1, noctis_wysysanie: 1, noctis_rozdarcie: 1, noctis_szepty: 1, noctis_szczelina: 3, noctis_zatrzask: 1}
