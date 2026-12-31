"""Sounds of Wielkie Łowisko (Java: lowisko/Sounds.java): one catch from the cast to the fish, the sea and the music.

Everything is computed here with numpy from a fixed seed: no recordings, and a second run gives the same files.
All that has a pitch is in D major (the music too), and the tune of a catch is the first bar of the music, so
nothing clashes when sounds meet. docs/lowisko-dzwieki.md tells what there is and how to change it.

    python3 resourcepack/lowisko_sfx.py                    # audio/lowisko/*.ogg and the `lowisko.` events in sounds.json
    python3 resourcepack/lowisko_sfx.py --measure          # the same, and a table measured on the written files
    python3 resourcepack/lowisko_sfx.py --demo <folder>    # the same, and three mp3 to listen to with their pictures

Needs ffmpeg (libvorbis; libmp3lame and Pillow only for --demo).
"""
import json
import os
import subprocess
import sys
import tempfile
import zlib

import numpy as np

import lowisko_engines

SR = 44100
SEED = 2026
TAU = 2 * np.pi
ROOT = os.path.dirname(os.path.abspath(__file__))
AUDIO = os.path.join(ROOT, "audio")
HOME = os.path.join(AUDIO, "lowisko")
BOOK = os.path.join(AUDIO, "sounds.json")

LOUD = -18.0            # A-weighted level of the loudest 0.1 s of a short sound, dB below full scale
LOUD_REEL = -26.0       # the clicks of the reel: 0.1 s holds one click and a pause
LOUD_SEA = -22.0
PEAK = 10 ** (-1 / 20)  # nothing passes -1 dB

SEA = 48.0              # seconds after which the game starts the sea again (Sounds.SEA_SECONDS)
MUSIC = 72.0            # and the music (Sounds.MUSIC_SECONDS)
MUSIC_FILES = ("muzyka", "muzyka_dzien", "muzyka_noc")
MOST_KB = 2048          # all files together; the same limit as in SoundsTest
OVERLAP = 3.0           # the files are this much longer: the old run fades under the new one

# How loud the game plays each event, the same numbers as in Sounds.java; here only for the demo.
GAME = {"rzut": .5, "plusk": .55, "podplywa": .4, "branie": .9, "zaciecie": .7, "szybkie": .5, "kolowrotek": .5,
        "luz": .38, "ucieka": .45, "wraca": .45, "skok": .55, "zerwana": .7, "wyskok": .6, "szamotanie": .22,
        "zlowiona.zwykla": .55, "zlowiona.niezwykla": .62, "zlowiona.rzadka": .69, "zlowiona.bardzo_rzadka": .76,
        "zlowiona.epicka": .83, "zlowiona.legendarna": .9, "zlowiona.mityczna": .97, "zlowiona.pradawna": 1.,
        "zlowiona.sekretna": 1., "mutacja": .6, "nowa": .6, "idealny": .6,
        "budowa": .7, "zloto": .7, "lod": .28, "lawa": .28, "glebia": .28, "muzyka_dzien": .2, "muzyka_noc": .2,
        "morze": .3, "muzyka": .2,
        "lodka_ponton": .43, "lodka_skuter": .42, "lodka_motorowka": .45, "lodka_diesel": .45, "lodka_para": .58, "lodka_sruba": .44,
        "lodka_zagle": .44, "lodka_kadlub": .2}
RANKS = ("zwykla", "niezwykla", "rzadka", "bardzo_rzadka", "epicka", "legendarna", "mityczna", "pradawna", "sekretna")


# ---- tools ----------------------------------------------------------------------------------------


def clock(d):
    return np.arange(int(round(d * SR))) / SR


def hz(note):
    return 440 * 2 ** ((note - 69) / 12)


def dice(name):
    """Every sound has its own dice, so a change of one sound leaves the others as they were."""
    return np.random.default_rng([SEED, zlib.crc32(name.encode())])


def shaped(x, low=0, high=0, steep=2):
    """Keeps what lies between ``low`` and ``high`` Hz. Done on the spectrum, so it goes around the end: fine for
    noise that gets its envelope afterwards, and it makes the sea a loop by construction."""
    f = np.fft.rfftfreq(len(x), 1 / SR)
    gain = np.ones(len(f))
    if low:
        gain /= np.sqrt(1 + (low / np.maximum(f, 1e-9)) ** (2 * steep))
    if high:
        gain /= np.sqrt(1 + (f / high) ** (2 * steep))
    return np.fft.irfft(np.fft.rfft(x) * gain, len(x))


def hiss(r, d, low=0, high=0, steep=2):
    x = shaped(r.standard_normal(int(round(d * SR))), low, high, steep)
    return x / np.sqrt(np.mean(x * x))


def struck(d, fall, rise=.002):
    """An envelope that is up at once and dies in ``fall`` seconds."""
    t = clock(d)
    return np.minimum(1, t / rise) * np.exp(-t / fall)


class Track:
    def __init__(self, d):
        self.mix = np.zeros(int(round(d * SR)))

    def put(self, sound, at=0., gain=1.):
        start = int(round(at * SR))
        end = min(len(self.mix), start + len(sound))
        if end > start:
            self.mix[start:end] += sound[:end - start] * gain
        return self


def room(x, r, d=1.1, wet=.2, dark=3000):
    """A small hall: the sound folded with dying noise. The result is ``d`` seconds longer."""
    echo = hiss(r, d, 200, dark) * np.exp(-clock(d) * 6.9 / d)
    echo[:int(.012 * SR)] = 0
    echo /= np.sqrt(np.sum(echo ** 2))
    n = len(x) + len(echo)
    out = wet * np.fft.irfft(np.fft.rfft(x, n) * np.fft.rfft(echo, n), n)
    out[:len(x)] += x
    return out


# ---- instruments ----------------------------------------------------------------------------------


def drop(d, start, end):
    """A bubble or a drop: a sine that slides while it dies."""
    t = clock(d)
    f = start + (end - start) * (t / d) ** .6
    return np.sin(TAU * np.cumsum(f) / SR) * np.exp(-t * 6 / d) * np.minimum(1, t / .0015)


def mallet(note, d=.45, hard=.14):
    """A wooden bar: the note and a short knock two octaves above."""
    t, f = clock(d), hz(note)
    return (np.sin(TAU * f * t) * np.exp(-t * 9)
            + hard * np.sin(TAU * 4 * f * t) * np.exp(-t * 40)) * np.minimum(1, t / .0015)


def bell(note, d=1., ring=4., glass=.22):
    """A small glass bell; ``glass`` is how much of its high overtones it has (little for the highest notes)."""
    t, f = clock(d), hz(note)
    return (np.sin(TAU * f * t) * np.exp(-t * ring) + glass * np.sin(TAU * 2.756 * f * t) * np.exp(-t * ring * 2.2)
            + glass * .27 * np.sin(TAU * 5.404 * f * t) * np.exp(-t * ring * 4)) * np.minimum(1, t / .002)


def string(note, d=1.2, start=None, slide=.03, damp=3.):
    """A plucked string; with ``start`` it slides from that note, like a line that goes taut or slack."""
    t = clock(d)
    f = hz(note) * (np.ones(len(t)) if start is None else 2 ** ((start - note) / 12 * np.exp(-t / slide)))
    phase = TAU * np.cumsum(f) / SR
    return sum(a * np.sin(k * phase) * np.exp(-t * (damp + 1.5 * k))
               for k, a in ((1, 1), (2, .45), (3, .22), (4, .1), (5, .05))) * np.minimum(1, t / .002)


def reed(note, d):
    """An accordion: two reeds a little apart, a soft start and a soft end (0.3 s longer than ``d``)."""
    t = clock(d + .3)
    out = np.zeros(len(t))
    for cents, depth in ((-4, .9), (5, 1.)):
        f = hz(note) * 2 ** (cents / 1200) * (1 + .003 * np.sin(TAU * 4.6 * t + cents))
        phase = TAU * np.cumsum(f) / SR
        out += depth * sum(np.sin(k * phase) / k ** 1.5 for k in range(1, 9))
    return out * np.minimum(1, t / .07) * np.clip((d + .3 - t) / .3, 0, 1) * .3


def tooth(r, high=1.):
    """One tooth of the reel: three very short rings of a small wheel and a softer body. No note of its own,
    because the game raises its pitch with the progress."""
    t = clock(.045)
    k = high * (1 + r.uniform(-.05, .05))
    return (np.sin(TAU * 820 * k * t) * np.exp(-t / .0045) + .6 * np.sin(TAU * 1370 * k * t + .6) * np.exp(-t / .0028)
            + .25 * np.sin(TAU * 2150 * k * t + 1.1) * np.exp(-t / .0014)
            + .5 * np.sin(TAU * 300 * k * t) * np.exp(-t / .009)) * np.minimum(1, t / .0004)


def thump(d, start, end, fall):
    t = clock(d)
    return np.sin(TAU * np.cumsum(end + (start - end) * np.exp(-t / (fall * .6))) / SR) * np.exp(-t / fall)


# ---- one catch ------------------------------------------------------------------------------------


def cast(r):
    """The rod cuts the air and the line runs out; the game's own throw plays under it."""
    s = Track(.5)
    t = clock(.5)
    s.put(tooth(r, 1.3), 0, .5)
    s.put(hiss(r, .5, 450, 1700) * np.exp(-((t - .08) / .05) ** 2), 0, .9)
    s.put(hiss(r, .5, 4200, 9000, 1) * np.minimum(1, t / .06) * np.exp(-t / .16), 0, .1)
    at, gap = .05, .008
    while at < .47:
        s.put(tooth(r, 1.4), at, .32 * np.exp(-at / .25) * r.uniform(.7, 1))
        gap *= 1.09
        at += gap
    return s.mix


def land(r):
    """The float falls into the water."""
    s = Track(.5)
    high = r.uniform(.85, 1.2)
    s.put(drop(.09, 330 * high, 640 * high), 0, 1.)
    s.put(hiss(r, .12, 250, 900) * struck(.12, .02), 0, .5)
    s.put(hiss(r, .3, 1200, 4500, 1) * struck(.3, .055, .004), .003, .32)
    for _ in range(r.integers(3, 6)):
        f = r.uniform(700, 1700)
        s.put(drop(r.uniform(.03, .05), f, f * 1.5), r.uniform(.09, .36), r.uniform(.1, .22))
    return s.mix


def trail(r):
    """A fish comes near: a few bubbles over moving water."""
    s = Track(1.)
    s.put(hiss(r, 1., 110, 420) * np.sin(np.pi * clock(1.) / 1.) ** 1.5, 0, .22)
    for at in np.concatenate([[0], np.sort(r.uniform(.06, .82, 7))]):
        f = r.uniform(520, 1250)
        s.put(drop(r.uniform(.03, .06), f, f * r.uniform(1.3, 1.7)), at, r.uniform(.45, 1.))
    return s.mix


def bite(r, strikes):
    """The bell on the tip of the rod: the same note struck quickly, and the float going under. The note is A,
    the fifth of the key, so it asks for an answer; the hook and the catch give it with D."""
    s = Track(.62)
    s.put(drop(.12, 540, 230), 0, .7)
    for at, gain in strikes:
        s.put(mallet(81, .4, .16), at, .8 * gain)
        s.put(bell(81, .5, 7), at, .55 * gain)
    return room(s.mix, r, .35, .08)[:len(s.mix)]


def hook(r):
    """The hook sits: a knock in the rod and the line going taut, up to D."""
    s = Track(.42)
    s.put(thump(.2, 180, 95, .04), 0, .5)
    s.put(hiss(r, .05, 300, 1500) * struck(.05, .008), 0, .35)
    s.put(string(62, .42, start=57 - r.uniform(0, 1), slide=.035, damp=5), 0, .8)
    s.put(string(74, .3, start=69, slide=.03, damp=9), 0, .3)
    return s.mix


QUICK = (((90, 0, 1.), (93, .055, .9), (98, .11, .45)), ((93, 0, .95), (90, .055, .9), (98, .11, .4)),
         ((86, 0, 1.), (90, .05, .9), (93, .105, .6)), ((90, 0, 1.), (98, .065, .5), (93, .12, .55)))


def quick(r, notes):
    """On top of the hook for a quick hand: with its D this makes a bright D major. It comes with nearly every hook,
    so the three notes change places."""
    s = Track(.5)
    for note, at, gain in notes:
        s.put(bell(note, .45, 8), at, gain)
    return room(s.mix, r, .3, .12)[:len(s.mix)]


def click(r, high):
    return Track(.05).put(tooth(r, high)).mix


def slack(r):
    """The line hangs loose: dull and soft, the opposite of the click."""
    t = clock(.14)
    return hiss(r, .14, 90, 520) * struck(.14, .03, .003) * .8 + thump(.14, 240, 150, .035) * .7


def away(r, slide=.06, low=.4):
    """The fish has left the field: the line slides down from D to A and stays open."""
    s = Track(.4)
    s.put(string(69, .4, start=74, slide=slide, damp=5), 0, 1.)
    s.put(string(57, .4, start=62, slide=slide, damp=6), 0, low)
    s.put(hiss(r, .3, 200, 700) * np.sin(np.pi * clock(.3) / .3) ** 2, 0, .12)
    return s.mix


def back(r, slide=.025, tip=86, late=.03):
    """It is in the field again: up from A to D, home."""
    s = Track(.36)
    s.put(string(74, .36, start=69, slide=slide, damp=6), 0, 1.)
    s.put(mallet(tip, .2, .1), late, .22)
    return s.mix


def warn(r):
    """The tail beats the water faster and faster: the fish is about to dash."""
    s = Track(.3)
    for at, gain in ((0, .6), (.075, .8), (.13, 1.)):
        s.put(hiss(r, .08, 500, 1800) * struck(.08, .014), at, gain)
    s.put(drop(.05, 420, 900), .15, .5)
    s.put(hiss(r, .16, 1500, 5000, 1) * struck(.16, .04, .004), .135, .08)
    return s.mix


def lost(r):
    """The line snaps and falls slack; then one low note of B minor, the sad side of the key."""
    s = Track(.72)
    s.put(hiss(r, .03, 800, 3200) * struck(.03, .004, .0005), 0, .5)
    s.put(string(57, .3, start=81 + r.uniform(-2, 2), slide=.022, damp=9), 0, .9)
    s.put(mallet(59, .55, .04), .16, .8)
    s.put(string(66, .5, damp=4), .16, .3)
    return s.mix


def leap(r):
    """The fish jumps out of the water: the water goes up, the spray falls back."""
    s = Track(.85)
    t = clock(.3)
    up = np.clip(t / .11, 0, 1)
    s.put((hiss(r, .3, 250, 1100) * (1 - .7 * up) + hiss(r, .3, 900, 3600, 1) * up * .7) * struck(.3, .085, .012), 0, 1.)
    s.put(thump(.2, 150, 70, .05), 0, .8)
    s.put(hiss(r, .7, 1800, 7000, 1) * struck(.7, .19, .03), .05, .2)
    for i in range(9):
        f = r.uniform(600, 1900)
        at = r.uniform(.24, .78)
        s.put(drop(r.uniform(.03, .05), f, f * 1.5), at, .28 * (1 - at) * r.uniform(.5, 1))
    return s.mix


MOTIF = (74, 76, 78, 81)    # D E F# A: the first bar of the music


def tune(s, note, at, gain=1., shine=0., d=.5):
    s.put(mallet(note, d), at, .9 * gain)
    s.put(string(note, d, damp=5), at, .35 * gain)
    if shine:
        # The glint is an octave above only where that stays below the band in which the ear hurts first.
        s.put(bell(note + 12 if note <= 81 else note, d + .4, 5), at, shine * gain)


def pad(s, notes, at, d, gain):
    for note in notes:
        s.put(reed(note, d), at, gain)


def sparks(s, r, start, end, count, gain, notes=(86, 88, 90, 93, 95, 98)):
    for at in np.sort(r.uniform(start, end, count)):
        s.put(bell(notes[r.integers(len(notes))], .4, 9, .08), at, gain * r.uniform(.5, 1))


# The two ranks that make up three quarters of all fish: the same two or three steps of the motif in other orders.
COMMON = ((74, 81), (78, 81), (74, 78), (81, 86), (76, 81))
UNUSUAL = ((74, 78, 81), (78, 76, 81), (74, 81, 78), (76, 78, 86))
RARE = ((74, 76, 78, 81), (78, 76, 74, 81), (74, 78, 76, 81))


def caught(r, rank, i=0):
    """Nine catches from one motif. A common fish gets its two ends, a mythical one the whole of it twice, with
    chords under it; each rank holds what the rank before it had. The two above it begin with something of their own."""
    if rank == 0:
        s = Track(.5)
        tune(s, COMMON[i][0], 0)
        tune(s, COMMON[i][1], .085, 1.05)
        return s.mix
    if rank == 1:
        s = Track(.8)
        for k, note in enumerate(UNUSUAL[i]):
            tune(s, note, .085 * k, 1, .16 if k == 2 else 0, .6)
        return s.mix
    if rank == 2:
        s = Track(.85)
        s.put(string(62, .8, damp=3), 0, .5)
        for k, note in enumerate(RARE[i]):
            tune(s, note, .085 * k, 1, .22 if k == 3 else 0, .6)
        return room(s.mix, r, .25, .1)
    if rank == 3:
        s = Track(1.)
        s.put(string(50, .9, damp=2.8), 0, .5)
        pad(s, (62, 69), 0, .5, .16)
        for i, note in enumerate(MOTIF):
            tune(s, note, .088 * i, 1, .24 if i == 3 else .06, .6)
        s.put(bell(86, .6, 6), .37, .3)
        return room(s.mix, r, .3, .12)
    if rank == 4:
        s = Track(1.2)
        s.put(string(50, 1.1, damp=2.5), 0, .5)
        pad(s, (62, 69), 0, .8, .22)
        for i, note in enumerate(MOTIF):
            tune(s, note, .09 * i, 1, .12, .6)
        tune(s, 86, .41, 1.1, .35, .7)
        sparks(s, r, .55, .95, 4, .1)
        return room(s.mix, r, .4, .15)
    if rank == 5:
        s = Track(1.75)
        for note in (50, 57):
            s.put(string(note, 1.6, damp=2), 0, .5)
        pad(s, (55, 59, 62), 0, .3, .2)             # G: the fourth, which leans home
        pad(s, (57, 62, 66), .42, 1., .24)          # D
        for i, note in enumerate(MOTIF):
            tune(s, note, .095 * i, 1, .12, .6)
        for note, at in ((86, .42), (90, .55), (93, .7)):
            tune(s, note, at, 1.05, .3, .8)
        sparks(s, r, .85, 1.5, 8, .11)
        return room(s.mix, r, .65, .22)
    if rank == 7:
        # Older than the tune: a gong far below, the motif in the deep, and only then all of it in the light.
        s = Track(3.5)
        t = clock(3.2)
        s.put(np.sin(TAU * hz(26) * t) * np.minimum(1, t / .02) * np.exp(-t / 1.2), 0, .5)
        for note, loud in ((38, .6), (45, .34), (50, .2)):
            s.put(bell(note, 2.8, 1.3), 0, loud)
        for i, note in enumerate(MOTIF):
            s.put(string(note - 24, 1.1, damp=2), .16 + .15 * i, .5)
        s.put(whole(r), .86, .9)
        return room(s.mix, r, .9, .32)
    if rank == 8:
        # Somebody squeezes a rubber duck, twice before the tune and once more when all is over.
        s = Track(3.1)
        for at, high in ((0, 1.), (.2, 1.12), (2.72, 1.3)):
            s.put(squeak(high), at, .5)
        s.put(whole(r), .46, .95)
        return room(s.mix, r, .6, .26)
    return room(whole(r), r, .7, .28)


def whole(r):
    """The motif twice with its chords, for a mythic fish."""
    s = Track(2.3)
    t = clock(2.2)
    s.put(np.sin(TAU * hz(38) * t) * np.minimum(1, t / .3) * np.exp(-t / .9), 0, .32)
    for note in (50, 57):
        s.put(string(note, 2., damp=1.6), 0, .5)
    pad(s, (55, 59, 62), 0, .36, .2)                # G
    pad(s, (57, 61, 64), .5, .36, .2)               # A
    pad(s, (50, 57, 62, 66), 1., 1., .22)           # D
    for i, note in enumerate(MOTIF):
        tune(s, note, .1 * i, 1, .14, .6)
    for i, note in enumerate((86, 90, 93, 98)):     # the motif again, climbing the chord to the top D
        tune(s, note, .52 + .105 * i, 1.05, .3, .7)
    for note in (62, 66, 69, 74):
        s.put(string(note, 1.2, damp=2), 1., .4)
    s.put(bell(86, 1.2, 3), 1., .6)
    for i, note in enumerate((98, 95, 93, 90, 86)):
        s.put(bell(note, .6, 6), 1.16 + .1 * i, .24 - .025 * i)
    sparks(s, r, 1.6, 2.2, 7, .08)
    return s.mix


def squeak(high):
    """The whistle in a toy of rubber: up when it is squeezed and down when it breathes in again."""
    t = clock(.17)
    place = t / .17
    f = high * (720 + 620 * np.sin(np.pi * np.minimum(1, place * 1.25)) ** .7)
    phase = TAU * np.cumsum(f) / SR
    wave = sum(a * np.sin(k * phase) for k, a in ((1, 1), (2, .5), (3, .42), (4, .16), (5, .2)))
    return wave * np.minimum(1, t / .006) * np.minimum(1, (.17 - t) / .03) * .5


def shimmer(r):
    """On top of a catch with a mutation: glass that glitters, no rhythm of its own."""
    s = Track(1.)
    notes = (86, 88, 90, 93, 95, 98)
    for i in range(16):
        at = 0 if i == 0 else r.uniform(0, .75)
        s.put(bell(notes[r.integers(len(notes))], .4, 9, .08), at, r.uniform(.3, .8) * (1 - at / 1.1))
    return room(s.mix, r, .35, .3)


def first(r):
    """The first fish of its kind: a wide open chord, D A E."""
    s = Track(.8)
    pad(s, (62, 69), 0, .35, .2)
    for i, note in enumerate((74, 81, 88)):
        s.put(string(note, .7, damp=4), .07 * i, .8)
        s.put(bell(note, .7, 5), .07 * i, .35)
    return room(s.mix, r, .25, .15)


def perfect(r, top=(93, 98), glints=(90, 93, 98)):
    """A perfect fight: two bright notes on the very top, A and D, or F sharp and A."""
    s = Track(.6)
    for note, at, gain in ((top[0], 0, 1.), (top[1], .07, .5)):
        s.put(bell(note, .55, 5, .08), at, gain)
        s.put(mallet(note, .3, .05), at, .3 * gain)
    for note, at in zip(glints, (.2, .28, .36)):
        s.put(bell(note, .3, 9, .08), at, .12)
    return room(s.mix, r, .25, .2)


# ---- what is built, and the waters far from the port --------------------------------------------------


def built(r, i):
    """A part of a boat is nailed on: blows of a hammer on a plank, and two warm notes when it sits."""
    s = Track(1.5)
    for at, gain in (((0, .8), (.2, .9), (.4, 1.)), ((0, .7), (.13, .8), (.4, 1.)))[i]:
        high = r.uniform(.96, 1.05)
        s.put(thump(.16, 210 * high, 120 * high, .035), at, .9 * gain)
        for f, fall, much in ((410, .03, .5), (690, .018, .35), (1120, .01, .18)):
            t = clock(.12)
            s.put(np.sin(TAU * f * high * t) * np.exp(-t / fall) * np.minimum(1, t / .0008), at, much * gain)
        s.put(hiss(r, .05, 500, 2200) * struck(.05, .007), at, .22 * gain)
    for note, at in ((62, .66), (69, .66), (74, .78)):
        s.put(string(note, .8, damp=3.5), at, .5)
    s.put(mallet(78, .5, .1), .9, .4)
    return room(s.mix, r, .35, .14)


def gold(r):
    """A rod turns to gold: the light runs along it from the handle to the tip, and it stays warm."""
    s = Track(2.1)
    pad(s, (50, 57, 62, 66), .1, 1.2, .16)
    for i, note in enumerate((62, 66, 69, 74, 78, 81, 86, 90)):
        s.put(bell(note, 1.1, 4, .14), .07 * i, .3 + .05 * i)
        s.put(string(note, .7, damp=4), .07 * i, .28)
    s.put(bell(74, 1.4, 2.4, .1), .6, .5)
    sparks(s, r, .7, 1.6, 7, .1, (86, 90, 93))
    return room(s.mix, r, .8, .26)


def swell(d, top, sharp=1.5):
    """From nothing to nothing with the highest point at ``top`` (0 to 1)."""
    u = clock(d) / d
    return np.sin(np.pi * u ** (np.log(.5) / np.log(top))) ** sharp


def ice(r, i):
    """The fjord: wind over the snow, and the ice that sings far away when it cracks: high tones run ahead of the low ones."""
    d = r.uniform(4.2, 5.2)
    s = Track(d)
    s.put(hiss(r, d, 260, 620) * swell(d, r.uniform(.4, .6)), 0, .08)
    s.put(hiss(r, d, 700, 1100, 3) * swell(d, r.uniform(.35, .65), 3), 0, .05)
    for _ in range((1, 2, 1, 2)[i]):
        long = r.uniform(.5, .8)
        t = clock(long)
        f = r.uniform(170, 210) + r.uniform(700, 1000) * np.exp(-t / r.uniform(.05, .08))
        s.put(np.sin(TAU * np.cumsum(f) / SR) * np.exp(-t / .16) * np.minimum(1, t / .01), r.uniform(.8, 2.6), .5)
    for note in r.choice((74, 78, 81, 86), 2):
        s.put(bell(note, 1.2, 4), r.uniform(1.8, 3.2), .12)
    return room(s.mix, r, 1.4, .8, 1800)


def lava(r, i):
    """The volcano: a deep rumble under the water and slow, heavy bubbles that open."""
    d = r.uniform(3.6, 4.6)
    s = Track(d)
    s.put(hiss(r, d, 45, 130) * swell(d, r.uniform(.35, .6)), 0, .13)
    s.put(hiss(r, d, 250, 800, 1) * swell(d, .55, 2), 0, .05)
    for at in np.sort(r.uniform(.4, d - .8, 4 + i % 3)):
        f = r.uniform(95, 190)
        much = r.uniform(.35, .8)
        s.put(drop(r.uniform(.14, .26), f, f * r.uniform(1.6, 2.2)), at, much)
        s.put(hiss(r, .2, 300, 1100) * struck(.2, .04, .01), at + .12, .12 * much)
    return room(s.mix, r, .8, .35, 1200)


def deep(r, i):
    """The city below and the Abyss: a bell that the current moves, a voice without words, or something big that calls. In the
    key of the music, all of it as if through water."""
    s = Track(5.)
    if i in (0, 1):
        for note, at, gain in (((50, .1, 1.), (57, 1.9, .55)), ((54, .1, .9), (50, 1.5, .7)))[i]:
            s.put(bell(note, 3.4, 1.1, .3), at, .5 * gain)
            s.put(bell(note + .12, 3.4, 1.2, .1), at, .25 * gain)
    elif i == 2:
        for notes, at, gain in (((69, 66), .2, 1.), ((74, 69), 1.9, .7)):
            t = clock(2.2)
            f = hz(notes[1]) + (hz(notes[0]) - hz(notes[1])) / (1 + np.exp((t - 1.) / .16))
            f = f * (1 + .006 * np.sin(TAU * 4.4 * t) * np.minimum(1, t))
            phase = TAU * np.cumsum(f) / SR
            s.put((np.sin(phase) + .22 * np.sin(2 * phase)) * swell(2.2, .45, 1.6), at, .3 * gain)
    else:
        t = clock(3.4)
        f = hz(45) + (hz(50) - hz(45)) * swell(3.4, .4, 1) - 14 * np.maximum(0, t - 2.4)
        phase = TAU * np.cumsum(f * (1 + .004 * np.sin(TAU * 3.1 * t))) / SR
        s.put(sum(a * np.sin(k * phase) for k, a in ((1, 1), (2, .5), (3, .28), (4, .12))) * swell(3.4, .4, 1.3), .2, .4)
    for at in r.uniform(.5, 4., 4):
        f = r.uniform(240, 520)
        s.put(drop(r.uniform(.05, .09), f, f * 1.5), at, r.uniform(.04, .09))
    return room(shaped(s.mix, 0, 1300, 1), r, 1.8, .7, 1100)


# ---- the sea --------------------------------------------------------------------------------------


def gull(r, cries):
    """A gull far away: every cry climbs quickly and falls."""
    s = Track(cries * .5 + .3)
    at = 0
    for i in range(cries):
        d = r.uniform(.26, .4)
        u = clock(d) / d
        f = r.uniform(1250, 1450) * (1 + .55 * np.exp(-((u - .28) / .24) ** 2))
        phase = TAU * np.cumsum(f) / SR
        cry = (np.sin(phase) + .35 * np.sin(2 * phase) + .12 * np.sin(3 * phase)) * np.sin(np.pi * u) ** .7
        s.put(cry * (1 + .25 * np.sin(TAU * 47 * u * d)), at, 1 - .12 * i)
        at += d + r.uniform(.05, .14)
    return room(shaped(s.mix, 0, 2600, 1), r, .9, .6, 2200)


def creak(r, d):
    """Wood under load: it sticks and slips many times a second and rings in the plank."""
    t = clock(d)
    rate = 15 + 24 * np.sin(np.pi * t / d) ** 2 * r.uniform(.8, 1.2)
    steps = np.floor(np.cumsum(rate) / SR)
    slips = np.zeros(len(t))
    edge = np.flatnonzero(np.diff(steps, prepend=steps[0]) > 0)
    slips[edge] = r.uniform(.5, 1, len(edge))
    k = clock(.06)
    plank = sum(a * np.sin(TAU * f * k) * np.exp(-k / fall)
                for f, fall, a in ((290, .012, 1), (520, .009, .7), (860, .006, .4), (1340, .004, .15)))
    return np.convolve(slips, plank)[:len(t)] * np.sin(np.pi * t / d) ** .8


def sea(r):
    """Waves against a wooden pier, wind, a gull now and then, wood that creaks. Every part repeats after SEA
    seconds, so the end runs into the start; the file is OVERLAP longer and fades at both ends, because the game
    starts the next run by hand and is never exact."""
    n = int(SEA * SR)
    t = np.arange(n) / SR

    def since(at):
        """Seconds since ``at``, counted around the loop."""
        return (t - at + SEA / 2) % SEA - SEA / 2

    def noise(low, high, steep=2):
        x = shaped(r.standard_normal(n), low, high, steep)
        return x / np.sqrt(np.mean(x * x))

    def surge(d, fall):
        """Nothing before the moment, the top ``fall`` seconds after it, then a long way down."""
        d = np.maximum(d, 0)
        return d / fall * np.exp(1 - d / fall)

    def lay(side, sound, at, gain, where):
        index = (int(at * SR) + np.arange(len(sound))) % n
        for ear, share in ((0, np.sqrt(1 - where)), (1, np.sqrt(where))):
            side[ear][index] += sound * gain * share

    # (the moment it breaks, strength, where between the left ear 0 and the right ear 1)
    waves = ((3.9, .75, .4), (10.6, 1., .65), (17., .6, .3), (23.8, .9, .55), (30.1, .7, .75), (37., 1., .35),
             (43.4, .55, .6))
    swell = [np.zeros(n), np.zeros(n)]
    crash = [np.zeros(n), np.zeros(n)]
    foam = [np.zeros(n), np.zeros(n)]
    for at, strength, where in waves:
        for ear in (0, 1):
            # A wave runs along the pier: it reaches the nearer ear first and louder.
            near = where if ear else 1 - where
            d = since(at + (.5 - near) * .5)
            gain = strength * (.55 + .9 * near)
            swell[ear] += gain * np.exp(-(np.minimum(d, 0) / 1.6) ** 2) * np.exp(-np.maximum(d, 0) / 1.8)
            crash[ear] += gain * surge(d, .3)
            foam[ear] += gain * surge(d - .15, 1.1)
    rumble = noise(35, 220)
    body = noise(180, 900)
    wind = noise(220, 650)
    gust = .5 + .28 * np.sin(TAU * 2 * t / SEA + 1.) + .17 * np.sin(TAU * 3 * t / SEA + 4.) + .1 * np.sin(TAU * 5 * t / SEA)
    side = []
    for ear in (0, 1):
        own = .75 * noise(180, 900) + .65 * body
        side.append(.32 * rumble * (.3 + .8 * swell[ear])
                    + own * (.1 + .45 * swell[ear] + .5 * crash[ear])
                    + noise(500, 2600, 1) * crash[ear] * .5
                    + noise(2400, 9000, 1) * (.012 + .15 * foam[ear])
                    + (.6 * wind + .8 * noise(220, 650)) * gust * .07
                    + noise(900, 1500) * gust ** 2 * .012)
    for _ in range(14):     # small water against the posts
        lap = hiss(r, .16, 250, 1100) * struck(.16, .045, .015)
        f = r.uniform(300, 650)
        lap[int(.02 * SR):int(.02 * SR) + int(.05 * SR)] += drop(.05, f, f * 1.5) * .7
        lay(side, lap, r.uniform(0, SEA), r.uniform(.07, .14), r.uniform(.15, .85))
    for at, where, gain, d in ((7.2, .25, .07, .8), (21.3, .7, .05, 1.1), (34.2, .4, .06, .7), (41., .8, .045, .9)):
        lay(side, shaped(creak(r, d), 0, 1500, 1), at, gain, where)
    for at, where in ((14.9, .3), (28.4, .6)):      # a boat touches the pier
        lay(side, thump(.3, 140, 85, .06) + hiss(r, .3, 200, 600) * struck(.3, .02) * .4, at, .1, where)
    for at, where, gain, cries in ((14.1, .2, .034, 3), (33.3, .8, .024, 4)):
        lay(side, gull(r, cries), at, gain, where)
    more = int(OVERLAP * SR)
    fade = np.sin(np.linspace(0, np.pi / 2, more))
    out = np.stack([np.concatenate([x, x[:more]]) for x in side], axis=1)
    out[:more] *= fade[:, None]
    out[-more:] *= fade[::-1, None]
    return out


# ---- the music ------------------------------------------------------------------------------------

BAR = 2.
BEAT = BAR / 3
# The six plucked notes of a bar for every chord, the lowest first.
CHORDS = {"D": (50, 57, 62, 66, 69, 66), "G": (43, 50, 55, 59, 62, 59), "Bm": (47, 54, 59, 62, 66, 62),
          "Em": (40, 47, 52, 55, 59, 55), "A": (45, 52, 57, 61, 64, 61)}
FORM = ("D D G D Bm G A A " "D D G D Bm Em A D " "G G D D Em Em A A " "D D G D Bm Em A D " "D G D A").split()
# The tune, a bar in a line: (note, beats). Our own; its first bar is the motif of every catch.
TUNE = (
    ((74, 1), (76, 1), (78, 1)), ((81, 2), (78, 1)), ((83, 2), (81, 1)), ((78, 3),),
    ((74, 1), (76, 1), (78, 1)), ((79, 2), (76, 1)), ((76, 2), (73, 1)), ((76, 3),),
    ((74, 1), (76, 1), (78, 1)), ((81, 2), (78, 1)), ((83, 2), (86, 1)), ((81, 3),),
    ((78, 1), (79, 1), (81, 1)), ((79, 2), (76, 1)), ((73, 2), (76, 1)), ((74, 3),),
    ((83, 1), (81, 1), (79, 1)), ((83, 2), (86, 1)), ((81, 1), (78, 1), (74, 1)), ((81, 3),),
    ((79, 1), (78, 1), (76, 1)), ((79, 2), (83, 1)), ((81, 2), (85, 1)), ((88, 1), (85, 1), (81, 1)),
    ((74, 1), (76, 1), (78, 1)), ((81, 2), (78, 1)), ((83, 2), (86, 1)), ((81, 3),),
    ((78, 1), (79, 1), (81, 1)), ((79, 2), (76, 1)), ((73, 2), (76, 1)), ((74, 3),),
    (), (), (), ())
# Four bars of rest for the tune before it starts again: a bell answers, the last one leads back to D.
BRIDGE = (86, 83, 81, 85)


def music(r):
    """A slow waltz for the port at dusk: a plucked string under an accordion. It starts on the first beat and the
    last notes ring OVERLAP seconds over the start of the next run."""
    s = Track(MUSIC + OVERLAP)
    for bar, (chord, line) in enumerate(zip(FORM, TUNE)):
        start = bar * BAR
        for i, note in enumerate(CHORDS[chord]):
            at = start + i * BEAT / 2 + (r.normal(0, .005) if i else 0)
            s.put(string(note, 3. if i == 0 else 1.8, damp=.9 if i == 0 else 1.6), at,
                  (.8 if i == 0 else .34) * r.uniform(.88, 1.08))
        at = start
        for note, beats in line:
            s.put(reed(note, beats * BEAT - .04), at + r.normal(0, .004) * (at > 0), .42 * r.uniform(.92, 1.05))
            if bar >= 24:
                s.put(bell(note + 12, 1.2, 3.5), at, .07)
            at += beats * BEAT
        if bar >= 32:
            s.put(bell(BRIDGE[bar - 32], 2., 2.2), start, .2)
    return room(s.mix, r, 1.6, .22, 2800)[:len(s.mix)]


# ---- the other two tunes: same instruments, same seven notes, both shorter than MUSIC so that one place in Java serves all three
# The bay at noon: G and A under a marimba, four beats to a bar, light and a little lazy.
DAY_BEAT = .56
DAY_FORM = "G A D Bm G A D D  G A Bm Em G A D D  Em A D G Em A D D".split()
ROOTS = {"G": (43, 59, 62, 67), "A": (45, 57, 61, 64), "D": (50, 57, 62, 66), "Bm": (47, 59, 62, 66),
         "Em": (40, 59, 64, 67)}
DAY_TUNE = (                      # (beat, note)
    ((0, 74), (1.5, 71), (2, 74), (3, 79)), ((0, 76), (1.5, 73), (2, 76)), ((0, 78), (1, 76), (2, 74)), ((0, 74), (2, 71)),
    ((0, 74), (1.5, 71), (2, 74), (3, 79)), ((0, 81), (1.5, 79), (2, 76)), ((0, 78), (1.5, 76), (2, 74)), (),
    ((0, 79), (1.5, 78), (2, 74), (3, 71)), ((0, 76), (1.5, 73), (2, 69)), ((0, 74), (1, 78), (2, 83)), ((0, 79), (2, 76)),
    ((0, 74), (1.5, 71), (2, 74), (3, 79)), ((0, 81), (1.5, 79), (2, 76)), ((0, 74),), (),
    ((0, 71), (1, 76), (2, 79)), ((0, 81), (1.5, 79), (2, 76)), ((0, 78), (2, 81)), ((0, 83), (1.5, 81), (2, 79)),
    ((0, 79), (1, 76), (2, 71)), ((0, 73), (1, 76), (2, 81)), ((0, 78), (1.5, 76), (2, 74)), ())


def day(r):
    bar_long = 4 * DAY_BEAT
    s = Track(len(DAY_FORM) * bar_long + 4)
    for bar, (chord, line) in enumerate(zip(DAY_FORM, DAY_TUNE)):
        start, notes = bar * bar_long, ROOTS[chord]
        s.put(string(notes[0], 2.2, damp=1.1), start, .7)
        for beat, note in ((.5, 1), (1, 2), (1.5, 3), (2.5, 1), (3, 3), (3.5, 2)):
            s.put(string(notes[note], 1.2, damp=2.2), start + beat * DAY_BEAT + r.normal(0, .005),
                  .26 * r.uniform(.85, 1.1))
        for beat, note in line:
            at = start + beat * DAY_BEAT + r.normal(0, .004) * (bar + beat > 0)
            # The low octave leads: a loud A on top would be the bell of a bite (``bite``) and send every hand to the rod.
            s.put(mallet(note - 12, .9, .12), at, .75 * r.uniform(.9, 1.05))
            s.put(string(note, .8, damp=5), at, .2)
            if bar >= 16:
                s.put(bell(note + 12, 1., 4), at, .04)
    return room(s.mix, r, 1.4, .2, 3200)[:len(s.mix)]


# The dark waters: B minor, very slow, single bells over long soft chords.
NIGHT_BAR = 3.4
NIGHT_FORM = "Bm G D A  Bm G Em A  G D Em Bm  G A Bm Bm".split()
LOW = {"Bm": (47, 54, 62), "G": (43, 50, 59), "D": (50, 57, 66), "A": (45, 52, 61), "Em": (40, 52, 59)}
NIGHT_TUNE = (                    # (part of the bar, note)
    ((0, 78), (.5, 74)), ((0, 79), (.62, 78)), ((0, 74), (.5, 81)), ((0, 76),),
    ((0, 78), (.5, 83)), ((0, 83), (.5, 79)), ((0, 79), (.5, 76)), ((0, 73),),
    ((0, 74), (.5, 79)), ((0, 81), (.5, 78)), ((0, 76), (.5, 79)), ((0, 78),),
    ((0, 74), (.25, 79), (.5, 83)), ((0, 81), (.5, 76)), ((0, 74), (.5, 71)), ())


def night(r):
    s = Track(len(NIGHT_FORM) * NIGHT_BAR + 5)
    for bar, (chord, line) in enumerate(zip(NIGHT_FORM, NIGHT_TUNE)):
        start, notes = bar * NIGHT_BAR, LOW[chord]
        for i, note in enumerate(notes):
            s.put(string(note, 3.6, damp=.55), start + i * .42 + r.normal(0, .01) * (bar + i > 0), .5 if i == 0 else .28)
        for note in notes[1:]:
            tone = reed(note, NIGHT_BAR - .3)
            s.put(tone * np.sin(np.pi * np.linspace(0, 1, len(tone))) ** 1.2, start, .16)
        for part, note in line:
            s.put(bell(note, 3.2, 1.1), start + part * NIGHT_BAR, .55 * r.uniform(.9, 1.05))
    return room(s.mix, r, 2.6, .34, 2600)[:len(s.mix)]


# ---- measuring and writing ------------------------------------------------------------------------


def a_curve(f):
    f2 = f * f
    return 1.2589 * 12194 ** 2 * f2 ** 2 / ((f2 + 20.6 ** 2) * np.sqrt((f2 + 107.7 ** 2) * (f2 + 737.9 ** 2))
                                             * (f2 + 12194 ** 2))


def power(x, rate=SR):
    """The A-weighted power of every sample; two channels are added, as two speakers add in a room."""
    if x.ndim == 2:
        return power(x[:, 0], rate) + power(x[:, 1], rate)
    wide = np.concatenate([np.zeros(2048), x, np.zeros(2048)])
    heard = np.fft.irfft(np.fft.rfft(wide) * a_curve(np.fft.rfftfreq(len(wide), 1 / rate)), len(wide))
    return heard[2048:2048 + len(x)] ** 2


def levels(x, rate=SR, window=.1):
    """The A-weighted level of every stretch of ``window`` seconds, in dB below full scale."""
    n = int(window * rate)
    p = power(x, rate)
    if len(p) < n:
        p = np.concatenate([p, np.zeros(n - len(p))])
    total = np.concatenate([[0], np.cumsum(p)])
    return 10 * np.log10(np.maximum((total[n:] - total[:-n]) / n, 1e-12))


def loudest(x, rate=SR):
    return levels(x, rate).max()


def soft(x, knee=.7):
    """Peaks above the knee are bent, so that nothing passes -1 dB."""
    over = np.abs(x) > knee
    out = x.copy()
    out[over] = np.sign(x[over]) * (knee + (PEAK - knee) * np.tanh((np.abs(x[over]) - knee) / (PEAK - knee)))
    return out


def finish(x, target=LOUD, fade=.02):
    """Ready for the game: no click at either end, as loud as the others, no clipping."""
    x = np.array(x, float)
    x[:32] *= np.linspace(0, 1, 32)[:, None] if x.ndim == 2 else np.linspace(0, 1, 32)
    n = min(len(x), int(fade * SR))
    if n:
        ramp = np.linspace(1, 0, n) ** 2
        x[-n:] *= ramp[:, None] if x.ndim == 2 else ramp
    for _ in range(3):
        x = soft(x * 10 ** ((target - loudest(x)) / 20))
    return x


def events():
    """Every event with its files: (event, [(file, sound, quality, sample rate)])."""
    def many(event, count, make, target=LOUD):
        files = []
        for i in range(count):
            name = event.replace(".", "_") + (str(i + 1) if count > 1 else "")
            files.append((name, finish(make(dice(name), i), target), 3, SR))
        return event, files

    yield many("rzut", 3, lambda r, i: cast(r))
    yield many("plusk", 3, lambda r, i: land(r))
    yield many("podplywa", 3, lambda r, i: trail(r))
    strikes = (((0, 1.), (.085, .7), (.17, .85)), ((0, 1.), (.09, .75), (.185, .8)), ((0, 1.), (.08, .8), (.165, .7)),
               ((0, .8), (.095, 1.), (.19, .75)), ((0, 1.), (.1, .85)))
    yield many("branie", 5, lambda r, i: bite(r, strikes[i]))
    yield many("zaciecie", 3, lambda r, i: hook(r))
    yield many("szybkie", 4, lambda r, i: quick(r, QUICK[i]))
    yield many("kolowrotek", 5, lambda r, i: click(r, (1., 1.05, .96, 1.02, .93)[i]), LOUD_REEL)
    yield many("luz", 3, lambda r, i: slack(r), LOUD_REEL)
    yield many("ucieka", 3, lambda r, i: away(r, (.06, .08, .045)[i], (.4, .55, .3)[i]))
    yield many("wraca", 3, lambda r, i: back(r, (.025, .035, .02)[i], (86, 90, 81)[i], (.03, .05, .04)[i]))
    yield many("skok", 3, lambda r, i: warn(r))
    yield many("zerwana", 2, lambda r, i: lost(r))
    yield many("wyskok", 3, lambda r, i: leap(r))
    for rank, name in enumerate(RANKS):
        yield many("zlowiona." + name, (5, 4, 3)[rank] if rank < 3 else 1, lambda r, i: caught(r, rank, i))
    yield many("mutacja", 1, lambda r, i: shimmer(r))
    yield many("nowa", 1, lambda r, i: first(r))
    tops = (((93, 98), (90, 93, 98)), ((90, 93), (93, 98, 90)), ((93, 90), (98, 93, 90)), ((86, 93), (90, 98, 93)))
    yield many("idealny", 4, lambda r, i: perfect(r, *tops[i]))
    yield many("budowa", 2, built)
    yield many("zloto", 1, lambda r, i: gold(r))
    # Nothing in them is higher than 2 kHz, so half the samples are enough.
    for event, make in (("lod", ice), ("lawa", lava), ("glebia", deep)):
        yield event, [(name, sound, 1, SR // 2) for name, sound, _, _ in many(event, 4, make, LOUD - 2)[1]]
    # The boats: each file runs over into itself, so nothing is cut off at its end.
    for boat in lowisko_engines.MAKERS:
        name = "lodka_" + boat
        yield name, [(name, finish(lowisko_engines.run(boat, dice(name)), LOUD, 0), 1, SR // 2)]
    yield "morze", [("morze", finish(sea(dice("morze")), LOUD_SEA, 0), 1, 32000)]
    # As loud over their whole length as the waltz, whose accordion never pauses; measured with ebur128, not at the loudest note.
    for name, make, target in (("muzyka", music, LOUD), ("muzyka_dzien", day, LOUD + 1.5), ("muzyka_noc", night, LOUD + 3.5)):
        yield name, [(name, finish(make(dice(name)), target, .5), 2, 32000)]


def write(name, sound, quality, rate):
    path = os.path.join(HOME, name + ".ogg")
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", str(sound.ndim), "-i",
                    "-", "-ar", str(rate), "-c:a", "libvorbis", "-q:a", str(quality), "-map_metadata", "-1",
                    "-fflags", "+bitexact", "-flags:a", "+bitexact", path],
                   input=(np.clip(sound, -1, 1) * 32767).round().astype("<i2").tobytes(), check=True)
    return path


def read(path):
    """A written file as the game will play it: (samples, sample rate)."""
    probe = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "stream=channels,sample_rate", "-of", "json",
                            path], capture_output=True, check=True)
    stream = json.loads(probe.stdout)["streams"][0]
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", path, "-f", "f32le", "-"], capture_output=True,
                         check=True).stdout
    x = np.frombuffer(raw, "<f4").astype(float)
    return (x.reshape(-1, 2) if stream["channels"] == 2 else x), int(stream["sample_rate"])


def band_share(x, rate, low=2000, high=5000):
    """How much of the energy lies in the band where the ear is most easily hurt."""
    mono = x.mean(axis=1) if x.ndim == 2 else x
    spectrum = np.abs(np.fft.rfft(mono)) ** 2
    f = np.fft.rfftfreq(len(mono), 1 / rate)
    return spectrum[(f >= low) & (f < high)].sum() / max(spectrum.sum(), 1e-20)


def measure(name, path):
    x, rate = read(path)
    mono = np.abs(x).max(axis=1) if x.ndim == 2 else np.abs(x)
    peak = mono.max()
    return {"plik": name, "s": len(x) / rate, "kanały": x.ndim, "szczyt dB": 20 * np.log10(peak),
            "głośność dBA": loudest(x, rate), "atak ms": np.argmax(mono >= .1 * peak) / rate * 1000,
            "2-5 kHz %": 100 * band_share(x, rate), "początek": mono[0], "koniec": mono[-1],
            "KB": os.path.getsize(path) / 1024}


def build(show):
    os.makedirs(HOME, exist_ok=True)
    with open(BOOK, encoding="utf-8") as f:
        book = {key: value for key, value in json.load(f).items() if not key.startswith("lowisko.")}
    kept, rows = set(), []
    for event, files in events():
        entries = []
        for name, sound, quality, rate in files:
            path = write(name, sound, quality, rate)
            kept.add(os.path.basename(path))
            rows.append((event, measure(name, path)))
            entry = {"name": f"mchosting:lowisko/{name}"}
            if event == "morze" or event in MUSIC_FILES:
                entry["stream"] = True
            entries.append(entry)
        book[f"lowisko.{event}"] = {"sounds": entries}
    for name in os.listdir(HOME):
        if name not in kept:
            os.remove(os.path.join(HOME, name))
    with open(BOOK, "w", encoding="utf-8") as f:
        json.dump(book, f, ensure_ascii=False, indent=2)
        f.write("\n")
    total = sum(row["KB"] for _, row in rows)
    if show:
        print("| zdarzenie | plik | długość s | szczyt dB | głośność 0,1 s dBA | atak ms | 2-5 kHz % | KB |")
        print("|---|---|---|---|---|---|---|---|")
        for event, row in rows:
            print(f"| {event} | {row['plik']} | {row['s']:.2f} | {row['szczyt dB']:.1f} | {row['głośność dBA']:.1f} | "
                  f"{row['atak ms']:.1f} | {row['2-5 kHz %']:.0f} | {row['KB']:.1f} |")
    print(f"{len(rows)} plików, {total:.0f} KB razem")
    # What must hold by construction: a file that breaks it would be heard as a click, a hole or a shout.
    for event, row in rows:
        long = event == "morze" or event in MUSIC_FILES
        assert row["szczyt dB"] <= -.3, (row["plik"], "peak", row["szczyt dB"])
        assert row["początek"] < .03 and row["koniec"] < .005, (row["plik"], "click at an end")
        slow = event in ("lod", "lawa", "glebia") or event.startswith("lodka_")
        assert long or slow or row["atak ms"] <= 12, (row["plik"], "attack", row["atak ms"])
    assert total < MOST_KB, total
    return rows


# ---- the demo for listening -----------------------------------------------------------------------


def demo(folder):
    from PIL import Image

    def take(name):
        path = os.path.join(HOME, name + ".ogg")
        x, rate = read(path if os.path.exists(path) else path[:-4] + "1.ogg")
        if rate != SR:      # the long ones are written at a lower rate
            at = np.arange(0, len(x) - 1, rate / SR)
            x = np.stack([np.interp(at, np.arange(len(x)), x[:, ear]) for ear in (0, 1)], axis=1) if x.ndim == 2 \
                else np.interp(at, np.arange(len(x)), x)
        return x

    def lay(mix, name, at, event, pitch=1., gain=1.):
        x = take(name)
        if pitch != 1:
            x = np.interp(np.arange(0, len(x) - 1, pitch), np.arange(len(x)), x)
        if x.ndim == 1:
            x = np.stack([x, x], axis=1) * np.sqrt(.5)
        start = int(at * SR)
        end = min(len(mix), start + len(x))
        mix[start:end] += x[:end - start] * GAME[event] * gain

    def save(mix, name, lift):
        mix = soft(mix * 10 ** (lift / 20))
        path = os.path.join(folder, name + ".mp3")
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "2", "-i", "-",
                        "-c:a", "libmp3lame", "-b:a", "160k", "-map_metadata", "-1", path],
                       input=(mix * 32767).round().astype("<i2").tobytes(), check=True)
        back, _ = read(path)
        per_second = levels(back, SR, 1.)[::SR]
        print(f"{name}.mp3: {len(back) / SR:.1f} s, szczyt {20 * np.log10(np.abs(back).max()):.1f} dB, "
              f"najgłośniejsze 0,1 s {loudest(back):.1f} dBA, co sekundę: "
              + " ".join(f"{level:.0f}" for level in per_second))
        picture(back, os.path.join(PICTURES, name + ".png"))

    def picture(x, path):
        """Time to the right, 60 Hz to 16 kHz upwards, brighter is louder; the lines mark 2 and 5 kHz."""
        mono = x.mean(axis=1)
        size, hop = 2048, max(441, len(mono) // 1500)
        frames = np.lib.stride_tricks.sliding_window_view(mono, size)[::hop] * np.hanning(size)
        level = 20 * np.log10(np.abs(np.fft.rfft(frames, axis=1)) / (size / 4) + 1e-9)
        f = 60 * (16000 / 60) ** (np.arange(360) / 359)
        rows = level[:, np.clip((f / SR * size).round().astype(int), 1, size // 2)].T[::-1]
        shade = np.clip((rows + 82) / 70, 0, 1)
        colour = np.stack([np.clip(shade * 3, 0, 1), np.clip(shade * 3 - 1, 0, 1), np.clip(shade * 3 - 2, 0, 1)],
                          axis=2)
        for mark in (2000, 5000):
            colour[359 - int(np.argmin(np.abs(f - mark))), ::6] = (.3, .6, 1)
        for second in range(int(len(mono) / SR) + 1):
            colour[-8:, min(int(second * SR / hop), colour.shape[1] - 1)] = (1, 1, 1)
        Image.fromarray((colour * 255).astype(np.uint8)).save(path)

    os.makedirs(folder, exist_ok=True)
    os.makedirs(PICTURES, exist_ok=True)

    # One whole catch, in the timing of the game (20 ticks a second).
    mix = np.zeros((int(22.5 * SR), 2))
    waves = take("morze")[int(6 * SR):int(6 * SR) + len(mix)] * GAME["morze"]
    waves[:SR] *= np.linspace(0, 1, SR)[:, None]
    waves[-3 * SR:] *= np.linspace(1, 0, 3 * SR)[:, None]
    mix += waves
    lay(mix, "rzut2", 2., "rzut")
    lay(mix, "plusk1", 2.9, "plusk")
    lay(mix, "podplywa2", 4.5, "podplywa")           # the wait is 3 s here, in the game 3 to 8
    lay(mix, "branie1", 5.9, "branie")
    lay(mix, "zaciecie2", 6.45, "zaciecie")          # 11 ticks later: a quick hand
    lay(mix, "szybkie", 6.45, "szybkie")
    r = dice("demo")
    progress, at, tick = .12, 6.6, 0
    while at < 13.75:
        outside = 9.3 <= at < 10.6
        if tick % 14 == 0:
            lay(mix, f"podplywa{1 + tick // 14 % 3}", at, "szamotanie", r.uniform(1.1, 1.3))
        if abs(at - 9.) < .02 or abs(at - 12.15) < .02:
            lay(mix, "skok1" if at < 10 else "skok3", at, "skok", r.uniform(.96, 1.04))
        if abs(at - 9.3) < .02:
            lay(mix, "ucieka", at, "ucieka")
        elif abs(at - 10.6) < .02:
            lay(mix, "wraca", at, "wraca")
        elif outside and tick % 6 == 0:
            lay(mix, f"luz{1 + r.integers(3)}", at, "luz", r.uniform(.94, 1.06))
        elif not outside and tick % 3 == 0:
            lay(mix, f"kolowrotek{1 + r.integers(5)}", at, "kolowrotek", (.9 + progress) * r.uniform(.985, 1.015))
        progress = max(0, progress - .004) if outside else min(1, progress + .0075)
        at, tick = at + .05, tick + 1
    lay(mix, "wyskok2", 13.8, "wyskok")
    lay(mix, "zlowiona_legendarna", 13.8, "zlowiona.legendarna")
    save(mix, "jeden-polow", 6)

    mix = np.zeros((int(24 * SR), 2))
    at = .3
    for name in RANKS:
        lay(mix, "zlowiona_" + name, at, "zlowiona." + name)
        at += len(take("zlowiona_" + name)) / SR + .7
    save(mix[:int((at - .2) * SR)], "wszystkie-ryby", 6)

    # The music once and the start of the second run, so that the place where it repeats can be heard.
    mix = np.zeros((int((MUSIC + 14) * SR), 2))
    lay(mix, "muzyka", 0, "muzyka", gain=5)
    lay(mix, "muzyka", MUSIC, "muzyka", gain=5)
    mix[-3 * SR:] *= np.linspace(1, 0, 3 * SR)[:, None]
    save(mix, "muzyka-portu", 0)

    # The sea where it repeats: the level of every quarter of a second around the join against the same place
    # in the middle of an endless sea.
    waves = take("morze")
    run = int(SEA * SR)
    joined = np.zeros((run * 2 + len(waves) + SR, 2))
    for start in (0, run, 2 * run + int(.05 * SR)):      # the third run comes a tick late
        joined[start:start + len(waves)] += waves
    quarter = levels(joined, SR, .25)[::SR // 4]
    for label, join in (("na czas", run), ("spóźnione o tick", 2 * run)):
        here = quarter[join // (SR // 4) - 8:join // (SR // 4) + 20]
        calm = quarter[join // (SR // 4) - 4 * 30:join // (SR // 4) - 4 * 30 + 28]
        print(f"morze, powtórzenie {label}: poziom wokół łączenia {here.min():.1f}..{here.max():.1f} dBA, "
              f"w środku pętli {calm.min():.1f}..{calm.max():.1f} dBA; największy skok między ćwiartkami sekundy "
              f"{np.abs(np.diff(here)).max():.1f} dB (w środku {np.abs(np.diff(calm)).max():.1f} dB)")
    picture(joined[run - 6 * SR:run + 9 * SR], os.path.join(PICTURES, "morze-laczenie.png"))
    picture(waves, os.path.join(PICTURES, "morze.png"))


PICTURES = os.path.join(tempfile.gettempdir(), "lowisko-sfx")

if __name__ == "__main__":
    build("--measure" in sys.argv)
    if "--demo" in sys.argv:
        demo(sys.argv[sys.argv.index("--demo") + 1])
