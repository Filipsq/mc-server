"""Sounds of the crates of Łowcy: the board over a crate and the show of opening one (Java: CrateBoards, CrateOpening).

Everything is made of plucked strings, small bells, wood, wind and one low boom; only the moment a card is won borrows
the reveal of the eggs in Legendy (audio/legendy/scena_*.ogg). Stereo, because the sounds are in the player's ears and
not at a place.

    python3 resourcepack/lowy_skrzynki_sfx.py

Files go to audio/lowy/skrzynia_*.ogg, the events are merged into audio/sounds.json (`lowy.skrzynia.`).
"""
import functools
import json
import os
import subprocess

import numpy as np

SR = 44100
ROOT = os.path.dirname(os.path.abspath(__file__))
AUDIO = os.path.join(ROOT, "audio")
BOOK = os.path.join(AUDIO, "sounds.json")

rng = np.random.default_rng(5)


# ---- instruments: mono, seconds -------------------------------------------------------------------


def clock(d):
    return np.arange(int(d * SR)) / SR


def pitch(note):
    return 440 * 2 ** ((note - 69) / 12)


def ping(note, d=1.1, bright=.35):
    """A small bell."""
    t, f = clock(d), pitch(note)
    return (np.sin(2 * np.pi * f * t) * np.exp(-t * 5 / d)
            + bright * np.sin(2 * np.pi * f * 2.756 * t) * np.exp(-t * 9 / d)) * np.minimum(1, t / .003)


def pluck(note, d=1.4):
    """A soft string."""
    t, f = clock(d), pitch(note)
    return sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-t * (3.2 + k * 1.6))
               for k, a in ((1, 1), (2, .32), (3, .12), (4, .05))) * np.minimum(1, t / .004)


def noise(d, soft):
    """Noise through a moving mean over ``soft`` samples."""
    n = int(d * SR)
    total = np.cumsum(np.concatenate([[0], rng.normal(0, 1, n + soft)]))
    return ((total[soft:] - total[:-soft]) / soft)[:n] * np.sqrt(soft)


def tock(high=1., d=.09):
    """Wood on wood."""
    t = clock(d)
    return (rng.normal(0, .4, len(t)) * np.exp(-t * 90) + np.sin(2 * np.pi * 430 * high * t) * np.exp(-t * 55)) * .6


def whoosh(d=.35, soft=14):
    t = clock(d)
    return noise(d, soft) * np.sin(np.pi * t / d) ** 2 * .35


def boom():
    t = clock(1.1)
    f = 95 * np.exp(-t * 3) + 38
    return np.tanh(1.6 * np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 4.2)) + noise(1.1, 40) * np.exp(-t * 7) * .5


@functools.cache
def reveal(name):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", os.path.join(AUDIO, "legendy", f"scena_{name}.ogg"),
                          "-ac", "1", "-ar", str(SR), "-f", "s16le", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.int16).astype(float) / 32768


# ---- the sounds ------------------------------------------------------------------------------------


class Track:
    def __init__(self):
        self.parts = []

    def put(self, sound, at, gain, pan=0.):
        self.parts.append((sound, at, gain, pan))

    def chord(self, at, notes, gain, step=.045, d=2.):
        for i, note in enumerate(notes):
            self.put(pluck(note, d), at + i * step, gain, (i / max(1, len(notes) - 1) - .5) * .6)

    def bells(self, at, notes, step, gain, d, wide=.5):
        for i, note in enumerate(notes):
            self.put(ping(note, d, .5), at + step * i, gain, (-1) ** i * wide)

    def mixed(self):
        out = np.zeros((max(int(at * SR) + len(sound) for sound, at, _, _ in self.parts), 2))
        for sound, at, gain, pan in self.parts:
            i = int(at * SR)
            out[i:i + len(sound), 0] += sound * gain * np.sqrt(1 - pan)
            out[i:i + len(sound), 1] += sound * gain * np.sqrt(1 + pan)
        return out


# The chord of each rank, from CrateRank.
RANKS = {"zwykla": (64, 67, 71), "rzadka": (64, 68, 71, 76), "epicka": (62, 66, 69, 74, 78, 81),
         "legendarna": (60, 64, 67, 72, 76, 79, 84)}
LOUD = {"zwykla": .10, "rzadka": .13, "epicka": .15, "legendarna": .17}
REVEAL = {"zwykla": "odslona", "rzadka": "odslona_rzadka", "epicka": "odslona_rzadka", "legendarna": "odslona_ultimate"}


def shine(s, rank):
    if rank in ("epicka", "legendarna"):
        s.put(whoosh(.6, 10), 0, .45)
        s.bells(.35, (90, 95, 98, 102, 95, 100, 105), .07, .03, 1.4)


def won(rank):
    """The card of the one crate comes near."""
    s = Track()
    s.put(tock(1.4, .06), 0, .35)
    s.put(boom(), 0, .12 if rank == "zwykla" else .3)
    s.put(reveal(REVEAL[rank]), 0, .55)
    s.chord(.08, RANKS[rank], LOUD[rank], .05, 2.6)
    shine(s, rank)
    return s


def turned(rank):
    """One of several cards turns over."""
    s = Track()
    s.put(tock(1.4, .06), 0, .35)
    s.chord(.15, RANKS[rank], LOUD[rank] * (1 if rank in ("epicka", "legendarna") else .9), .05, 1.4)
    shine(s, rank)
    if rank == "epicka":
        s.put(reveal("odslona_rzadka"), .1, .35)
    return s


def sounds():
    s = Track()     # the board opens
    s.put(whoosh(.3), 0, .5)
    for i in range(7):
        s.put(tock(1.5 + .08 * i, .05), .18 + i * .035, .12)
    s.chord(.1, (76, 83), .09)
    yield "tablica", s

    s = Track()
    s.put(whoosh(.75, 20), 0, .35)
    for i, up in enumerate((0, 4, 7, 3, 9, 5)):
        s.put(ping(88 + up, .5, .5), .08 * i, .045, .4 - .1 * i)
    yield "klucz_leci", s

    s = Track()
    s.put(tock(2.2), 0, .8)
    s.put(tock(1.5), .05, .5)
    yield "klucz_wchodzi", s

    s = Track()
    for i in range(4):
        s.put(tock(2.8, .04), .05 * i, .35)
    s.put(tock(.7, .16), .24, 1.1)
    s.put(ping(79, .7), .24, .07)
    yield "klucz_obrot", s

    s = Track()
    s.put(tock(.45, .14), 0, .8)
    yield "drzenie", s

    s = Track()     # the crate bursts open
    s.put(boom(), 0, .34)
    s.put(whoosh(.7, 8), 0, .6)
    s.chord(.03, (60, 67, 72, 76, 79, 84), .12, .03)
    s.bells(.12, (91, 96, 98, 103, 96, 100), .05, .03, 1.2)
    yield "wybuch", s

    s = Track()     # a card runs by
    s.put(tock(1.9, .05), 0, 1.)
    s.put(ping(84, .14, .2), 0, .09)
    yield "tik", s

    s = Track()
    s.put(tock(.9, .14), 0, .9)
    s.chord(0, (67, 74), .09)
    yield "stop", s

    s = Track()     # it holds its breath
    s.put(pluck(52, .5), 0, .26)
    s.put(tock(.5, .12), 0, .8)
    yield "napiecie", s

    s = Track()     # a card flies out
    s.put(whoosh(.22, 8), 0, .4)
    yield "karta", s

    for rank in RANKS:
        yield "nagroda_" + rank, won(rank)
        yield "odkryj_" + rank, turned(rank)

    s = Track()     # all cards are open
    s.put(reveal("wynik"), 0, .6)
    s.chord(0, (67, 71, 74, 79), .08)
    yield "koniec", s


def main():
    mixed = {name: track.mixed() for name, track in sounds()}
    # As loud against each other as in the show, the loudest one just below full.
    peak = max(np.abs(sound).max() for sound in mixed.values())
    with open(BOOK, encoding="utf-8") as f:
        book = json.load(f)
    for name, sound in mixed.items():
        n = min(len(sound), int(.03 * SR))
        sound[-n:] *= np.linspace(1, 0, n)[:, None]
        loud = np.tanh(sound / peak * 1.9) / np.tanh(1.9) * .86
        path = os.path.join(AUDIO, "lowy", f"skrzynia_{name}.ogg")
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "2", "-i", "-",
                        "-c:a", "libvorbis", "-q:a", "5", "-map_metadata", "-1", "-bitexact", path],
                       input=(loud * 32767).round().astype(np.int16).tobytes(), check=True)
        book[f"lowy.skrzynia.{name}"] = {
            "sounds": [{"name": f"mchosting:lowy/skrzynia_{name}", "pitch": 1.0, "volume": 1.0}]}
        print(f"{name:20} {len(loud) / SR:5.2f} s  peak {np.abs(loud).max():.2f}  {os.path.getsize(path)} B")
    with open(BOOK, "w", encoding="utf-8") as f:
        json.dump(book, f, ensure_ascii=False, indent=2)
        f.write("\n")


if __name__ == "__main__":
    main()
