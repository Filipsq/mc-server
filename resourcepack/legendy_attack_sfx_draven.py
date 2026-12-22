"""DRAVEN, the Dragon Greatsword: the sword is heavy, and what answers it is an animal.

Nothing here is a spell. Wings are skin that snaps tight, the tail rattles, claws scratch, jaws creak open bone on bone and
shut with a clack. The fire is blown, not lit. Between two beats of the wings, before he lands, there is silence.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

import legendy_sfx as sfx
from legendy_attack_sfx import at_peak, dull, embers, eq, even, fire, rise, rubble, slam, slash, snap, stack, take, theirs, thud, tick, wander
from legendy_sfx import SR, clock, cut, length, noise, pitched, ring, shape, sweep, tail

TAKES = {
    "draven_zamach": (0.8, "Huge heavy two-handed sword swung slowly, deep steel whoosh, close, dry", (0, 1, 2)),
    "draven_skrzydla": (1.0, "One powerful flap of giant leather wings, deep whoosh with a sharp leathery snap, close, dry", (0, 1, 2)),
    "draven_warkot": (1.4, "Low menacing growl of a huge dragon, close, rough throat, dry", (0, 1)),
    "draven_ryk": (2.6, "Huge dragon roaring, powerful roar with a bright raspy top, close, dry", (0, 1)),
    "draven_ogien": (2.2, "Dragon breathing fire, strong steady roaring flame jet, bright crackle", (0, 1)),
    "draven_pazury": (0.9, "Giant claws ripping through a stone floor, sharp scratches and cracking rock, close", (0, 1)),
    "draven_lawa": (1.4, "Thick lava bubbling and hissing in cracked rock, close", (0,)),
    "draven_ogon": (0.9, "Heavy spiked tail whipping around fast, whoosh with rattling scales, close, dry", (0, 1)),
    "draven_rozbicie": (1.4, "Stone floor tiles smashed, heavy blocks flying and tumbling, powerful, bright debris", (0, 1)),
    "draven_klapniecie": (0.8, "Giant jaws snapping shut once, heavy bone teeth clack, close, dry", (0, 1)),
    "draven_ladowanie": (1.6, "Huge creature landing on a stone floor, heavy boom, cracking rock and bright debris", (0, 1)),
    "draven_trafienie": (0.5, "Heavy sword hitting an armored body, crunchy punch with a hot sizzle, dry", (0, 1, 2)),
    "draven_szczeka": (1.6, "Huge bone jaws creaking open slowly, grinding and clicking, close", (0, 1)),
}


HIDE = ((60, -16), (130, -4), (300, 2), (1200, 7), (4000, 7), (10000, -3))
STEEL = ((60, -16), (140, -3), (400, 3), (1500, 5), (5000, 3), (12000, -8))
THROAT = ((40, -20), (90, -7), (200, 0), (700, 6), (2500, 10), (6000, 4), (13000, -12))
JET = ((60, -22), (150, -10), (400, -1), (1500, 8), (4000, 9), (10000, -2))
BONE = ((80, -18), (200, -4), (700, 4), (2500, 7), (7000, 3), (13000, -10))
CLAWS = ((100, -20), (300, -4), (1000, 4), (3500, 7), (8000, 4), (14000, -6))


def blade(k, peak, pitch=1.0):
    """Two hands and a lot of steel: slow, deep, with only a little edge."""
    body = at_peak(eq(pitched(take("draven_zamach", k % 3), pitch), *STEEL), peak)
    edge = at_peak(eq(pitched(slash((2, 0, 1)[k % 3], 0.2), 0.66 * pitch), (100, -18), (400, 0), (1500, 3), (5000, 0), (12000, -12)), peak)
    return stack((body, 0, 0), (edge, 0, -3))


def flap(k, peak, pitch=1.0):
    """One beat of a leather wing: air that is pressed away, and the skin that snaps tight."""
    skin = at_peak(eq(pitched(take("draven_skrzydla", (1, 2)[k % 2]), pitch), *HIDE), peak)
    air = rise(sweep(noise(0.42), 260 * pitch, 1500 * pitch, 0.5), peak, 0.26, 1.6)
    tight = eq(noise(0.05), (200, -14), (700, 2), (2400, 6), (6000, -4), (12000, -16)) * shape(length(0.05), 0.002, 0.046, 0, 1.6)
    return stack((skin, 0, 0), (air, 0, -4), (tight, max(0, peak - 0.012), -5), (thud(88 * pitch, 0.05), peak, -4))


def growl(k, seconds, pitch=1.0, into=0.12):
    voice = even(eq(pitched(take("draven_warkot", k % 2), pitch), *THROAT), 0.12)[: length(seconds)]
    return wander(voice, 0.04, 5) * shape(len(voice), into, max(0.05, len(voice) / SR - into - 0.01), 0, 1.3)


def roar(k, seconds, pitch=1.0):
    voice = even(eq(pitched(take("draven_ryk", k % 2), pitch), *THROAT), 0.15)[length(0.05):length(0.05 + seconds)]
    return voice * shape(len(voice), 0.07, len(voice) / SR - 0.08, 0, 1.2)


def jet(seconds, pitch=1.0):
    """Fire that is blown, not fire that burns: a hoarse stream with crackle in it."""
    blown = even(eq(pitched(take("draven_ogien", 0), pitch), *JET), 0.1)[length(0.06):]
    loose = even(eq(pitched(take("draven_ogien", 1), pitch), *JET), 0.1)[length(0.1):]
    both = stack((blown[: length(seconds)], 0, 0), (loose[: length(seconds)], 0, -3), (fire(min(seconds, 1.9), 1, 1.1), 0, -4))
    return both[: length(seconds)]


def claws(k, start, end, pitch=1.0):
    return eq(pitched(take("draven_pazury", k % 2), pitch), *CLAWS)[length(start):length(end)]


def stones(k, seconds, pitch=1.0):
    return eq(pitched(take("draven_rozbicie", k % 2), pitch), (60, -14), (140, -2), (400, 3), (2000, 6), (6000, 3), (12000, -8))[: length(seconds)]


def creak(k, seconds, pitch=1.0):
    """Jaws that open: bone on bone, click after click."""
    return even(eq(pitched(take("draven_szczeka", k % 2), pitch), *BONE), 0.2)[length(0.08):length(0.08 + seconds)]


def draven_skrzydla(i):
    """The skin unfolds with a rustle, then wings and sword come down together."""
    unfold = rise(eq(pitched(take("draven_skrzydla", 2), 1.5), *HIDE)[: length(0.2)], 0.1, 0.1, 1.2)
    return cut(stack((unfold, 0, -8), (flap(i, 0.2, (1.0, 0.92, 1.08)[i]), 0, 0), (blade(i, 0.2, (1.0, 0.94, 1.06)[i]), 0, -1), (thud((72, 66, 78)[i], 0.07), 0.2, -1),
                      (dull(sweep(noise(0.4), 1300, 260, 0.5) * shape(length(0.4), 0.02, 0.36, 0, 1.5), 6000, 700), 0.2, -9)), 0.68, 0.45)


def draven_zagarniecie(i):
    """A single wing goes round like a sail; the throat behind it can be heard."""
    sail = rise(sweep(noise(0.62), 240, 1250, 0.45), 0.22, 0.42, 1.5)
    return cut(stack((blade(1, 0.2, (0.88, 0.82)[i]), 0, 0), (flap(1, 0.21, (0.78, 0.72)[i]), 0, 0), (sail, 0, -3), (growl(i, 0.6, (1.05, 0.96)[i], 0.16), 0.04, -7), (thud(64, 0.08), 0.2, -3)), 0.78, 0.45)


def draven_spadek(i):
    """Something large comes down out of the sky. What it hits is not here, but in draven_rozlam."""
    fall = rise(sweep(noise(0.3), 420, 1500, 0.4), 0.25, 0.03, 2)
    return cut(stack((fall, 0, 0), (rise(blade(2, 0.24, 0.9), 0.25, 0.05, 1), 0, 0), (rise(growl(0, 0.3, 1.2, 0.05), 0.25, 0.04, 1.2), 0, -5)), 0.32, 0.12)


def draven_rozlam(i):
    """The paw: a blow on stone, claws that are dragged through it, and what wells up in the marks."""
    lava = even(eq(take("draven_lawa", 0), (100, -12), (300, 1), (1200, 6), (4000, 4), (10000, -4)), 0.1)[length(0.1):length(1.0)]
    drag = claws(0, 0.02, 0.62, (1.0, 0.92)[i])
    return cut(tail(stack((slam(0.5), 0, 0), (snap(i, 0.9), 0, -2), (thud((56, 52)[i], 0.14), 0, 1), (stones(i, 0.8), 0, -3), (drag * np.linspace(1, 0.4, len(drag)), 0.03, 0), (claws(1, 0, 0.4, 0.8), 0.01, -5),
                           (rubble(i, 0.1, 0.9), 0.16, -9), (lava * shape(len(lava), 0.2, 0.65), 0.22, -8)), 0.3, 0.1), 1.25, 0.4)


def draven_ogon(i):
    """It goes round twice, and the scales rattle on the way."""
    whip = lambda k, peak, pitch: at_peak(eq(pitched(take("draven_ogon", k), pitch), (60, -12), (150, 0), (500, 4), (2000, 5), (6000, 4), (12000, -8)), peak)
    rattle = sfx.grains(0.6, 34, lambda k: ring(0.03, [(1500 + 260 * (k % 7), 1), (3900 + 330 * (k % 5), 0.6)], 0.006), 0.9)
    round_ = lambda peak, first: rise(sweep(noise(0.3), first, first * 3.4, 0.45), peak, 0.14, 1.5)
    return cut(stack((blade(0, 0.2, 0.84), 0, -1), (whip(0, 0.2, 0.86), 0, 0), (whip(1, 0.2, 0.74), 0.16, -3), (round_(0.2, 300), 0, -3), (round_(0.16, 260), 0.33, -6), (rattle * shape(len(rattle), 0.16, 0.42), 0, -10), (thud(60, 0.1), 0.2, -2)), 0.82, 0.4)


def draven_rozbicie(i):
    """What the tail sweeps off the floor."""
    return cut(tail(stack((slam(0.4), 0, 0), (stones(i, 1.0, 1.05), 0, 0), (thud(58, 0.12), 0, 0), (snap(1, 0.86), 0.01, -4), (rubble(1, 0, 0.9), 0.12, -6)), 0.25, 0.1), 1.05, 0.4)


def draven_trafienie(i):
    """Heavy steel into armour, and it is hot."""
    meat = eq(take("draven_trafienie", i), (60, -10), (140, 0), (500, 5), (2500, 6), (8000, -2))[: length(0.3)]
    fist = eq(theirs("punch", 0, 0.24, 0.01), (50, -6), (120, 1), (2000, 0), (8000, -14))
    hiss = eq(noise(0.24), (300, -26), (1500, -4), (4500, 4), (9000, -2), (14000, -14)) * shape(length(0.24), 0.008, 0.22, 0, 2.2)
    rip = claws(1, 0.02, 0.2, (1.5, 1.35, 1.7)[i])
    return cut(stack((tick(500, 4500, 0.004), 0, -2), (at_peak(meat, 0.012), 0, 0), (fist, 0, -2), (thud((84, 76, 94)[i], 0.06), 0, 0), (rip, 0.005, -5), (hiss, 0.02, -11)), 0.34, 0.5)


def draven_glowa(i):
    """The head comes out of the smoke. It breathes in, and the jaws open."""
    draw = rise(sweep(noise(0.4), 300, 1700, 0.4), 0.33, 0.05, 1.7)
    return cut(stack((growl(1, 0.5, 1.1, 0.2), 0, 0), (creak(1, 0.36, 1.3), 0.06, -5), (draw, 0, -6), (thud(80, 0.05), 0.02, -6)), 0.52, 0.35)


def draven_zianie(i):
    """Five waves out of one breath."""
    seconds = 1.05
    pump = 1 - 0.28 * np.abs(np.sin(np.pi * clock(seconds) / 0.15))  # each wave can be heard in it
    blow = jet(seconds)
    blow = blow * pump[: len(blow)] * shape(len(blow), 0.05, seconds - 0.4, 0, 1.2)
    return cut(tail(stack((blow, 0, 0), (roar(0, 0.9, 1.06), 0.01, -3), (thud(62, 0.12), 0.05, -2), (embers(0.9, 26), 0.1, -13)), 0.25, 0.08), 1.25, 0.35)


def draven_fala(i):
    """One wave of fire that leaves the mouth."""
    puff = jet(0.42, (1.2, 1.05, 1.34)[i]) * shape(length(0.42), 0.012, 0.4, 0, 2.0)
    return cut(stack((puff, 0, 0), (thud((92, 82, 104)[i], 0.05), 0, -2), (sweep(noise(0.3), 900, 2600, 0.5) * shape(length(0.3), 0.01, 0.28, 0, 2), 0, -7)), 0.4, 0.45)


def draven_wzlot(i):
    """Two beats of the wings, and then nothing at all: he is in the air."""
    return cut(stack((flap(0, 0.1, 1.06), 0, -1), (flap(1, 0.1, 0.94), 0.16, 0), (growl(0, 0.26, 1.2, 0.05), 0.04, -8), (rise(sweep(noise(0.12), 700, 2200, 0.3), 0.1, 0.02, 2), 0.28, -14)), 0.4, 0.2)


def draven_ladowanie(i):
    """Everything he weighs, at once."""
    low = eq(take("draven_ladowanie", 0), (40, -8), (90, 0), (300, 0), (1500, -4))[: length(0.8)]
    drag = claws(0, 0.05, 0.6, 0.86)
    return cut(tail(stack((slam(0.7), 0, 1), (low, 0, -3), (thud(46, 0.22), 0, 1), (snap(0, 0.76), 0, -1), (stones(0, 1.1, 0.9), 0.01, 0), (drag, 0.05, -2), (flap(0, 0.03, 0.8), 0, -4), (jet(0.7, 0.9) * shape(length(0.7), 0.05, 0.62, 0, 1.5), 0.04, -5),
                           (rubble(0, 0, 1.2, 4), 0.25, -8), (growl(1, 0.8, 0.9), 0.3, -10)), 0.4, 0.12), 1.6, 0.35)


def draven_paszcza(i):
    """The floor breaks, the lower jaw comes up, the upper one comes down, and the throat between them fills."""
    seconds = 0.95
    ground = eq(theirs("designed-impact", 0.262, 1.2), (45, -10), (100, 0), (300, 4), (2000, 7), (9000, 0))
    throat = growl(0, 1.0, 0.9, 0.5) * np.linspace(0.3, 1, len(growl(0, 1.0, 0.9, 0.5)))
    fall = rise(sweep(noise(0.5), 260, 1300, 0.4), 0.42, 0.05, 2)
    return cut(stack((ground * shape(len(ground), 0.02, 0.7), 0.2, -4), (stones(1, 0.9, 0.86), 0.2, -4), (rubble(2, 0, 0.8), 0.26, -8), (creak(0, 0.7, 0.9), 0.24, -5), (fall, 0.32, -5), (thud(52, 0.14), 0.74, 0), (snap(1, 0.7), 0.74, -5), (throat, 0, -1)), seconds + 0.12, 0.2)


def draven_ryk(i):
    """The mouth roars and burns until it shuts."""
    seconds = 1.42
    blow = jet(seconds, 0.88)
    pump = 1 - 0.25 * np.abs(np.sin(np.pi * clock(seconds) / 0.2))
    blow = blow * pump[: len(blow)] * shape(len(blow), 0.06, seconds - 0.1, 0, 0.5)
    return cut(stack((roar(1, 1.42, 0.86), 0, 1), (roar(0, 1.42, 0.74), 0.02, -4), (blow, 0, -1), (thud(50, 0.16), 0.05, 0), (embers(1.3, 34), 0.1, -13)), seconds, 0.12)


def draven_klapniecie(i):
    """Shut."""
    clack = eq(take("draven_klapniecie", 0), *BONE)
    small = eq(pitched(take("draven_klapniecie", 1), 0.8), *BONE)
    teeth = stack(*[(ring(0.12, [(620 + 90 * k, 1), (1710 + 230 * k, 0.6), (3900 + 300 * k, 0.25)], 0.02), 0.012 * k, -2 * k) for k in range(5)])
    return cut(tail(stack((at_peak(clack, 0.012), 0, 2), (at_peak(small, 0.012), 0.03, -2), (teeth, 0, -4), (slam(0.7), 0, 1), (thud(44, 0.24), 0, 2), (snap(1, 0.8), 0.01, -3), (rubble(2, 0, 1.0, 3), 0.2, -9),
                           (dull(jet(0.5, 0.8) * shape(length(0.5), 0.02, 0.46, 0, 1.6), 5000, 500), 0.03, -6), (growl(1, 0.9, 0.8, 0.3), 0.4, -12)), 0.45, 0.14), 1.6, 0.4)


SWINGS = {"draven_skrzydla": 0.2, "draven_zagarniecie": 0.2, "draven_spadek": 0.24, "draven_ogon": 0.2, "draven_glowa": 0.2, "draven_zianie": 0.1, "draven_wzlot": 0.26, "draven_paszcza": 0.8, "draven_ryk": 0.1}
FILES = {draven_skrzydla: 3, draven_zagarniecie: 2, draven_spadek: 1, draven_rozlam: 2, draven_ogon: 1, draven_rozbicie: 1, draven_trafienie: 3, draven_glowa: 1, draven_zianie: 1, draven_fala: 3,
         draven_wzlot: 1, draven_ladowanie: 1, draven_paszcza: 1, draven_ryk: 1, draven_klapniecie: 1}
