"""ETERNUM, the Blade of the Creator: one pure tone, then two, then a whole chord, and at the end everything sings.

Everything here is in C major, because the recorded choir is: a cut adds a note, never a wrong one. So the three cuts of the combo
build the chord that the great attacks then sing out loud, and any two sounds of this blade may overlap.

One weapon of legendy_attack_sfx.py, which explains the parts of such a file and builds it."""

import numpy as np

from legendy_attack_sfx import at_peak, bend, drive, dull, eq, even, flip, piece, rise, rubble, slam, slash, snap, stack, take, theirs, thud, tick
from legendy_sfx import SR, clock, cut, decay, grains, length, noise, pitched, ring, rng, shape, sweep, tail, tone

TAKES = {
    "eternum_ciecie": (0.7, "Holy sword slash, clean bright whoosh with a short glassy ring, close, dry", (0, 1, 2)),
    "eternum_dzwon": (2.0, "Small bright tubular bell struck once, pure long ring, close, dry", (0, 1)),
    "eternum_chor": (3.0, "Angelic choir singing one long bright sustained chord, ahh, women and children, close", (0, 1, 2)),
    "eternum_glos": (1.6, "Choir singing one sudden bright ahh, short chord with a strong start, close", (0, 1)),
    "eternum_promien": (1.4, "Beam of pure light firing, bright sustained energy hiss with shimmering overtones, close", (0, 1)),
    "eternum_rosnie": (1.4, "Plants growing very fast, stems stretching, leaves rustling and flowers popping open, close, dry", (0, 1)),
    "eternum_krysztal": (1.2, "Crystals growing out of the ground, glassy crackle and bright chimes, close", (0, 1)),
    "eternum_rozdarcie": (1.2, "Thick fabric ripped apart, bright tearing with airy wind behind it, close, dry", (0, 1)),
    "eternum_galezie": (1.4, "Electric light branching over a stone floor, crackling lines running apart, bright, close", (0, 1)),
    "eternum_slup": (2.0, "Enormous column of light striking the ground, bright powerful blast with cracking stone and a ringing tail", (0, 1)),
    "eternum_brama": (2.6, "Giant golden gate opening, heavy metal doors swinging on huge hinges, bright and grand, close", (0, 1)),
    "eternum_fala": (2.4, "Huge wave of energy spreading outward, bright rushing whoosh with birds and wind at the end", (0, 1)),
    "eternum_skrzydla": (1.0, "Huge feathered wings beating once, soft powerful flap, close, dry", (0, 1)),
    "eternum_trafienie": (0.5, "Heavy sword hit on armor with a clear small bell in it, solid quick thud, dry", (0, 1, 2)),
}

C, D, E, G, A = 261.63, 293.66, 329.63, 392.0, 440.0
SCALE = (C, D, E, G, A)
AIR = ((60, -20), (200, -6), (700, 2), (2500, 3), (7000, 1), (12000, -4), (16000, -14))
GROUND = ((50, -6), (150, 1), (500, 4), (2000, 5), (6000, 1), (12000, -10))
VOICE = ((90, -20), (250, 0), (900, 3), (3000, 5), (8000, 0), (14000, -12))
METAL = ((60, -8), (150, 0), (500, 5), (2000, 7), (6000, 3), (12000, -8))


def pure(freq, seconds=0.7, time=0.25):
    """One clean tone: struck glass, with nothing rough in it."""
    return ring(seconds, [(freq, 1), (freq * 1.0025, 0.7), (freq * 2, 0.4), (freq * 3, 0.16), (freq * 4.02, 0.07)], time) * shape(length(seconds), 0.005, 0.2, max(0.0, seconds - 0.21))


def strum(notes, seconds, time, gap):
    """A chord whose notes come one after another, each a little softer than the one before."""
    return stack(*[(pure(f, seconds, time), gap * k, -1.2 * k) for k, f in enumerate(notes)])


def choir(k, seconds, first=9000, last=9000, start=0.1):
    """The recorded singers, evened out. From a low `first` to a high `last` a door seems to open in front of them."""
    x = even(eq(piece(take("eternum_chor", k), start, start + seconds, 0.05), *VOICE), 0.15)
    return x if first == last else dull(x, first, last, 0.6)


def organ(freq, seconds):
    """The long, full tone under the singers."""
    t = clock(seconds)
    return sum(tone(np.full(len(t), freq * k * d)) * a for k, a in ((1, 1), (2, 0.6), (3, 0.35), (4, 0.22), (6, 0.1)) for d in (1, 1.0035))


def swing(k, peak, pitch=1.0):
    """The blade: bright air with a glassy edge, and steel under it."""
    air = at_peak(eq(pitched(take("eternum_ciecie", k % 3), pitch), *AIR), peak)
    return stack((air, 0, 0), (rise(sweep(noise(peak + 0.25), 500 * pitch, 4200 * pitch, 0.5), peak, 0.12, 1.8), 0, -5), (at_peak(slash(k % 3, 0.12), peak), 0, -6))


def flaps(seconds, beats):
    """Great wings: soft bursts of air, low at first and then brighter, at the given moments."""
    x = np.zeros(length(seconds))
    for at in beats:
        puff = rise(sweep(noise(0.34), 160, 900, 0.7), 0.13, 0.2, 1.5)
        x[length(at):length(at) + len(puff)] += puff[: len(x) - length(at)]
    return x


def eternum_ton(i):
    """The first cut is one single tone."""
    return cut(tail(stack((swing(i, 0.1, (1.0, 0.94, 1.06)[i]), 0, 0), (thud((104, 98, 110)[i], 0.05), 0.1, -7), (pure(2 * C, 0.85, 0.3), 0.1, -6), (pure(4 * C, 0.6, 0.2), 0.1, -14)), 0.35, 0.14), 0.98, 0.55)


def eternum_dwa(i):
    """The second one adds the fifth, the most open sound two notes can make."""
    return cut(tail(stack((swing(i + 1, 0.1, (1.12, 1.2)[i]), 0, 0), (thud((112, 106)[i], 0.05), 0.1, -7), (strum((2 * C, 2 * G), 0.85, 0.3, 0.045), 0.085, -5), (pure(4 * G, 0.5, 0.16), 0.13, -15)), 0.35, 0.14), 1.0, 0.55)


def eternum_akord(i):
    """The third one is the whole chord, a ray of light, and everything that starts to grow where it went."""
    ray = dull(at_peak(eq(take("eternum_promien", 1), *AIR), 0.15)[: length(0.7)], 12000, 900)
    ray = ray * decay(len(ray), 0.3)
    grow = eq(take("eternum_rosnie", i), (200, -20), (700, 0), (2500, 5), (7000, 0), (13000, -10))
    pops = grains(0.9, 11, lambda k: pure(4 * SCALE[(3 * k) % 5], 0.22, 0.05) * rng.uniform(0.3, 1), 0.8)
    singers = at_peak(eq(take("eternum_glos", 1), *VOICE), 0.24)[: length(0.95)]
    return cut(tail(stack((swing(2 - i, 0.15, (0.86, 0.9)[i]), 0, 0), (ray, 0, -4), (thud((82, 78)[i], 0.08), 0.145, -2), (pure(C / 2, 0.9, 0.3), 0.15, -7), (strum((2 * C, 2 * E, 2 * G, 4 * C), 1.1, 0.4, 0.035), 0.12, -4),
                          (singers, 0, -10), (grow, 0.16, -13), (pops, 0.3, -17)), 0.45, 0.16), 1.5, 0.55)


def eternum_korzen(i):
    """A blow into the floor, and from it two rows of bells run apart like branches: one climbs, one goes down."""
    blow = stack((tick(1200, 9000, 0.005), 0, -2), (slam(0.7), 0, 0), (thud((58, 54)[i], 0.14), 0, 1), (at_peak(eq(take("eternum_slup", i), *GROUND), 0.03)[: length(0.8)], 0, -2), (snap(i, 0.95), 0, -5))
    climbs = stack(*[(pure(f, 0.6, 0.2), 0.07 * k, -1.0 * k) for k, f in enumerate((2 * C, 2 * E, 2 * G, 4 * C, 4 * E, 4 * G))])
    falls = stack(*[(pure(f, 0.7, 0.24), 0.035 + 0.07 * k, -0.6 * k) for k, f in enumerate((2 * G, 2 * E, 2 * C, G, E, C))])
    runs = eq(take("eternum_galezie", 1), (300, -20), (1200, -2), (4000, 2), (9000, -4), (14000, -14))
    return cut(tail(stack((rise(sweep(noise(0.05), 700, 4000, 0.5), 0.05, 0.01, 2), 0, -9), (blow, 0.045, 0), (climbs, 0.09, -8), (falls, 0.09, -8), (runs, 0.06, -10), (rubble(i, 0.1, 1.0, 5), 0.1, -13)), 0.45, 0.13), 1.5, 0.5)


def eternum_rozdarcie(i):
    """The air is torn like cloth, and through the tear one hears the singers behind it."""
    rip = at_peak(eq(bend(piece(take("eternum_rozdarcie", 1 - i), (0.4, 0.62)[i], (0.8, 1.0)[i], 0.03), 0.8, 1.35), (100, -14), (400, 2), (1500, 5), (5000, 2), (12000, -8)), 0.14)
    behind = choir((0, 2)[i], 1.25, 900, 7000)
    behind = behind * np.interp(clock(len(behind) / SR), (0, 0.05, 0.4, 1.25), (0, 1, 0.8, 0))
    wind = rise(sweep(noise(1.2), 700, 3200, 0.5), 0.2, 0.9, 1)
    return cut(tail(stack((swing(i, 0.15, 0.92), 0, -1), (rip, 0, 0), (thud((88, 84)[i], 0.07), 0.145, -3), (behind, 0.13, -5), (pure(C, 0.9, 0.35), 0.15, -10), (wind, 0.1, -12)), 0.45, 0.16), 1.45, 0.5)


def eternum_gasnie(i):
    """A sickle comes apart into feathers: three notes on their way home."""
    puff = dull(eq(piece(take("eternum_ciecie", 1), 0.05, 0.5), *AIR), 9000, 1200)
    return cut(stack((tick(2500, 11000, 0.003), 0, -12), (puff, 0, -6), (pure(4 * G, 0.5, 0.14), 0, -6), (pure(4 * E, 0.5, 0.14), 0.08, -7), (pure(4 * C, 0.6, 0.18), 0.16, -7)), 0.8, 0.5)


def eternum_sad(i):
    """A held breath, the blow, and then only wings."""
    seconds = 2.5
    breath = flip(eq(take("eternum_glos", 0), *VOICE)[: length(0.3)])[-length(0.17):]
    blow = stack((tick(800, 9000, 0.006), 0, -1), (slam(1.1), 0, 1), (thud(43, 0.28), 0, 2), (drive(thud(82, 0.16), 2.0), 0, -1), (at_peak(eq(take("eternum_slup", 1), *GROUND), 0.03), 0, 0), (at_peak(eq(take("eternum_slup", 0), *AIR), 0.03), 0, -4), (snap(1, 0.75), 0, -4))
    singers = eq(take("eternum_glos", 0), *VOICE)
    low = sum(organ(f, 2.0) * a for f, a in ((C / 4, 1), (G / 4, 0.7), (C / 2, 0.7), (E, 0.25), (G, 0.2))) * shape(length(2.0), 0.02, 0.9, 1.05)
    return cut(tail(stack((breath, 0, -15), (blow, 0.19, 0), (singers, 0.19, -4), (low, 0.2, -6), (strum((2 * C, 2 * G, 4 * C, 4 * E), 1.6, 0.6, 0.0), 0.2, -9), (flaps(1.6, (0.0, 0.55)), 0.5, -9), (rubble(0, 0.1, 1.3, 6), 0.25, -13)), 0.6, 0.15), seconds, 0.45)


def eternum_dzwon(i):
    """One of the twelve bells that let the small blades go. dzwieki.yml gives each its own note."""
    struck = eq(pitched(take("eternum_dzwon", 0), 0.50875), (200, -20), (900, 0), (3000, 0), (8000, -4))
    return cut(stack((struck, 0, 0), (pure(4 * C, 1.0, 0.3), 0.012, -5), (pure(2 * C, 0.9, 0.35), 0.012, -10)), 1.1, 0.5)


def eternum_brama(i):
    """The gate comes up out of the floor, its bolt springs back, both wings swing open, and a chord grows until it fills the hall."""
    seconds, open_ = 1.75, 0.65
    t = clock(seconds)
    risen = np.clip((0.45 - t) / 0.05, 0, 1) * np.clip(t / 0.06, 0, 1)
    stone = even(np.pad(rubble(1, 0.1, 0.8, 4), (0, length(seconds)))[: len(t)], 0.1) * risen
    groan = np.pad(eq(take("eternum_brama", 1), *METAL), (0, length(seconds)))[: len(t)] * np.interp(t, (0, 0.05, 0.5, 0.8), (0, 1, 1, 0))
    grows = sum(organ(f, seconds) * a * np.interp(t, (k * 0.09, k * 0.09 + 0.16, open_, 1.1, seconds), (0, 0.35, 1, 0.7, 0)) for k, (f, a) in enumerate(((C / 2, 1), (G / 2, 0.7), (C, 0.6), (E, 0.4), (G, 0.35), (2 * C, 0.3))))
    singers = choir(2, seconds - 0.3, 300, 9000)
    singers = singers * np.interp(clock(len(singers) / SR), (0, 0.36, 0.8, seconds - 0.3), (0, 1, 0.75, 0))
    bolt = stack((tick(600, 5000, 0.006), 0, 0), (eq(theirs("metallic-impact", 0, 0.5, 0.01), *METAL), 0, 0), (thud(96, 0.05), 0, 0))
    swings = stack((at_peak(eq(take("eternum_brama", 0), *METAL), 0.06), 0, 0), (at_peak(eq(take("eternum_slup", 1), *GROUND), 0.05), 0, 0), (thud(50, 0.22), 0.03, 2), (slam(0.8), 0.03, -1))
    flood = at_peak(eq(take("eternum_fala", 1), *AIR), 0.12)[: length(1.0)]
    return cut(tail(stack((stone, 0, -8), (groan, 0, -4), (bolt, 0.47, -5), (swings, open_ - 0.05, 4), (grows, 0, -5), (singers, 0.3, -5), (flood, open_ - 0.12, -6)), 0.5, 0.12), seconds, 0.4)


def eternum_fala(i):
    """The world is made: the light flows together, and then everything sings at once and does not stop for a long time."""
    seconds, blow_at = 3.4, 0.5
    before = choir(0, 0.5, 400, 6000)
    before = rise(before, 0.48, 0.02, 2.0)
    pull = rise(sweep(noise(0.5), 400, 5200, 0.4), 0.48, 0.02, 2.4)
    blow = stack((tick(700, 9000, 0.007), 0, 0), (slam(1.3), 0, 1), (thud(41, 0.32), 0, 3), (drive(thud(82, 0.2), 2.2), 0, 0), (at_peak(eq(take("eternum_slup", 0), *GROUND), 0.03), 0, 0), (at_peak(eq(take("eternum_slup", 1), *AIR), 0.03), 0, -3))
    singers = choir(2, 2.0)
    singers = singers * np.interp(clock(len(singers) / SR), (0, 0.03, 0.9, 2.0), (0, 1, 0.75, 0))
    high = eq(take("eternum_glos", 0), *VOICE)
    t = clock(2.6)
    full = sum(organ(f, 2.6) * a for f, a in ((C / 4, 1), (G / 4, 0.8), (C / 2, 0.9), (G / 2, 0.6), (C, 0.5), (E, 0.4), (G, 0.35), (2 * C, 0.25))) * np.interp(t, (0, 0.03, 1.0, 2.6), (0, 1, 0.65, 0))
    wave = at_peak(eq(take("eternum_fala", 0), *AIR), 0.12)
    outward = rise(sweep(noise(1.9), 5200, 260, 0.5), 0.04, 1.7, 1)
    bells = stack(*[(pure(f, 0.9, 0.3), 0.1 * k, -0.7 * k) for k, f in enumerate((2 * C, 2 * E, 2 * G, 4 * C, 4 * D, 4 * E, 4 * G, 8 * C, 4 * A, 4 * G, 8 * C))])
    birds = grains(1.8, 22, lambda k: pure(8 * SCALE[(2 * k) % 5], 0.2, 0.04) * rng.uniform(0.2, 1), 1.1)
    return cut(tail(stack((before, 0, -8), (pull, 0, -8), (blow, blow_at - 0.01, 0), (singers, blow_at, -3), (high, blow_at, -6), (full, blow_at, -4), (wave, blow_at - 0.1, -4), (outward, blow_at, -7), (bells, blow_at + 0.15, -11), (birds, blow_at + 0.6, -19)), 0.7, 0.16), seconds, 0.45)


def eternum_trafienie(i):
    """Steel on armour, and one clear note of the chord in it."""
    body = eq(take("eternum_trafienie", 0), (90, -8), (260, 2), (900, 5), (3500, 1), (9000, -5))[: length(0.24)]
    fist = eq(theirs("punch", 0, 0.22, 0.01), (50, -8), (130, 0), (2000, -1), (8000, -14))
    iron = eq(theirs("metallic-impact", 0, 0.3, 0.01), (120, -14), (400, 0), (2500, 3), (8000, -6))
    return cut(stack((tick(900, 8000, 0.004), 0, -4), (at_peak(pitched(body, (1.0, 0.93, 1.07)[i]), 0.01), 0, -4), (fist, 0, 0), (iron, 0, -7), (thud((96, 88, 104)[i], 0.06), 0, 1), (pure((4 * C, 4 * E, 4 * G)[i], 0.42, 0.12), 0.008, -8)), 0.45, 0.5)


SWINGS = {"eternum_ton": 0.1, "eternum_dwa": 0.1, "eternum_akord": 0.15, "eternum_korzen": 0.05, "eternum_rozdarcie": 0.15, "eternum_sad": 0.2, "eternum_brama": 0.65, "eternum_fala": 0.5}
FILES = {eternum_ton: 3, eternum_dwa: 2, eternum_akord: 2, eternum_korzen: 2, eternum_rozdarcie: 2, eternum_gasnie: 1, eternum_sad: 1, eternum_dzwon: 1, eternum_brama: 1, eternum_fala: 1, eternum_trafienie: 3}
