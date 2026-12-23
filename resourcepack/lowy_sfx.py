"""Sounds of the attacks in Łowcy Okazów: every weapon has its own (LassoShot, YewShot, ... in the plugin).

An attack has up to six moments (`naciag` the string is pulled, `strzal` the shot, then what happens at the animal),
each one file and one event `lowy.bron.<weapon>.<moment>`. A sound starts at the tick the plugin draws the moment,
so whatever has to fall together with a picture sits at that time in the file: 0.05 s is a tick. The extras of the
shop have three moments of their own (`lowy.bron.dodatki.<pattern>.<moment>`), which are heard on top.

Every sound is mixed from layers. Layers are recordings of single things (a rope, a bear trap, a shark) in a folder
that is not part of the repository, sounds of Legends from audio/legendy, and tones synthesised here. What a weapon is
made of decides what is heard first: wood and string for bows, a crank and an iron latch for crossbows, a bang for
guns, a heavy throw for tridents; its magic only comes on top.

    python3 lowy_sfx.py <folder with layers> [weapon ...]     build all files, or only those of some weapons
                                                              (dodatki_sakura, ... for the extras)

Files go to audio/lowy/*.ogg (the pack build copies them to assets/mchosting/sounds/lowy); the events are merged into
audio/sounds.json, where everything that is not `lowy.bron.` is left alone.
"""

import glob
import json
import os
import subprocess
import sys
import zlib
from concurrent.futures import ThreadPoolExecutor

import numpy as np

import legendy_sfx as base
from legendy_sfx import (SR, band, chord, click, cut, decay, echo, finish, glide, grains, length, loudest, mix, noise,
                         pitched, ring, steel, sweep, swell, tail, tone, whoosh)

ROOT = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(ROOT, "audio", "lowy")
EVENTS = os.path.join(ROOT, "audio", "sounds.json")

# How loud a moment is, against the loudness all combat sounds of Legends have.
BLOW, SHOT, LEAD, PULL, SMALL = 1.35, 1.05, .75, .5, .7

LAYERS = {}

# The magic of Legends gathers before it is let go; a shot needs it from the moment it is let go (in seconds).
LET_GO = {"el_cosmos_cast1": .42, "el_cosmos_cast2": .42, "el_cosmos_big": .725, "el_light_cast1": .175, "el_tech_cast1": .235,
          "el_tech_big": .445, "el_nature_cast1": .12, "el_nature_big": .13, "el_dark_cast1": .2, "el_dark_cast2": .2,
          "el_earth_cast1": .145, "el_fire_cast2": .12, "el_ice_cast1": .05}


# ---------------------------------------------------------------- layers

def decoded(path):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", path, "-f", "s16le", "-ac", "1", "-ar", str(SR), "-"],
                         capture_output=True, check=True).stdout
    sound = np.frombuffer(raw, dtype="<i2").astype(float) / 32768
    return sound / max(1e-6, np.max(np.abs(sound)))


def load(folder):
    paths = glob.glob(os.path.join(folder, "*.wav")) + glob.glob(os.path.join(folder, "*.mp3"))
    paths += glob.glob(os.path.join(ROOT, "audio", "legendy", "el_*.ogg"))
    with ThreadPoolExecutor(4) as pool:
        for path, sound in zip(paths, pool.map(decoded, paths)):
            LAYERS[os.path.splitext(os.path.basename(path))[0]] = sound


def piece(name, start=0.0, end=None, rise=.004, fall=.05):
    """A layer from `start` to `end` seconds, with a soft edge on both sides."""
    sound = LAYERS[name][length(start):length(end) if end else None].copy()
    a, b = min(len(sound), max(1, length(rise))), min(len(sound), max(1, length(fall)))
    sound[:a] *= np.linspace(0, 1, a)
    sound[-b:] *= np.linspace(1, 0, b) ** 1.5
    return sound


def magic(name):
    return piece(name, LET_GO.get(name, 0), None, .002)


def bent(sound, first, last):
    """Played with a speed that glides from `first` to `last`."""
    speed = np.linspace(first, last, int(2 * len(sound) / (first + last)))
    places = np.cumsum(speed) - speed[0]
    return np.interp(places[places < len(sound) - 1], np.arange(len(sound)), sound)


def grow(sound, power=1.5):
    return sound * np.linspace(0, 1, len(sound)) ** power


def dying(sound, speed, hold=.05):
    """Whole for `hold` seconds, then dying away."""
    return sound * np.exp(-np.maximum(0, np.arange(len(sound)) / SR - hold) * speed)


# ---------------------------------------------------------------- tones

def boom(seconds, high, low):
    """The low thump under a blow."""
    n = length(seconds)
    t = np.arange(n) / SR
    return tone(low + (high - low) * np.exp(-t * 9)) * np.exp(-t * 5.4 / seconds)


def bell(freq, time=.35, seconds=None):
    """A small glass bell, for stars, runes and light."""
    return ring(seconds or time * 4, [(freq, 1), (freq * 2.76, .45), (freq * 5.4, .2)], time)


def bells(notes, step, time=.35, start=0.0):
    """Bells one after another."""
    return mix(*[(bell(note, time), start + i * step, 1 - .3 * i / len(notes)) for i, note in enumerate(notes)])


def beep(freq, seconds=.06):
    n = length(seconds)
    edge = np.minimum(1, np.minimum(np.arange(n), np.arange(n)[::-1]) / length(.004))
    return (tone(np.full(n, float(freq))) + .3 * tone(np.full(n, freq * 2.0))) * edge


def casing(freq):
    """An empty cartridge that hits stone."""
    return ring(.4, [(freq, 1), (freq * 1.52, .8), (freq * 2.31, .5), (freq * 3.3, .25)], .1)


def rattle(seconds, count, low=1700, high=3400):
    """Links of a chain."""
    return grains(seconds, count, lambda k: steel(base.rng.uniform(low, high), .025, .12))


def rumble(seconds, low=60, high=260):
    """The ground shakes, more and more, and calms down in the last quarter."""
    n = length(seconds)
    return band(noise(seconds), low, high) * np.interp(np.arange(n), [0, n * .75, n], [.2, 1, 0])


# ---------------------------------------------------------------- what weapons of one kind share

def bow_pull(pitch=1.0, level=1.0):
    """Wood and string of a bow: a second until it is drawn."""
    wood = pitched(piece("bow_draw", 0, 1.1 * pitch), pitch)
    string = pitched(piece("bow_draw2", .45, .97, .05, .03), pitch)
    return mix((wood, 0, .8 * level), (grow(string, 1), .55, .55 * level))


def bow_shot(pitch=1.0):
    """The string snaps two hundredths of a second after the arrow leaves."""
    return pitched(piece("bow_release", .06, .6, .002), pitch) * 1.2


def crank():
    """A crossbow is cranked for a second and a quarter, until the latch clacks."""
    clicks = pitched(piece("xbow_crank", .08, .62, .005, .03), .55)
    latch = piece("bow_draw2", 1.0, 1.09, .002, .04)
    return mix((clicks, .1, 1.3), (latch, 1.24, .9), (pitched(latch, .7), 1.26, .7))


def bolt_shot():
    return dying(piece("xbow_shot"), 4, .04) * 1.2


def throw(pitch=1.0):
    """A heavy trident leaves the hand."""
    return mix((whoosh(.45, 450 * pitch, 1900 * pitch, peak=.09), 0, 1), (steel(1150 * pitch, .14), 0, .12))


# ---------------------------------------------------------------- weapons

def luk_mysliwego():
    whirl = piece("rope_whirl", 0, 1.12)
    return {
        "naciag": (mix(bow_pull(), (pitched(piece("rope_tight", 0, .7), .8), .2, .35)), PULL),
        "strzal": (mix(bow_shot(), (piece("rope_whirl", .3, .78), .02, .6), (whoosh(.4, 500, 1500), 0, .3)), SHOT),
        # The loop turns three times in 0.4 s and pulls itself tight.
        "lina": (mix((cut(pitched(whirl, 1.7), .52, .15), 0, 1), (whoosh(.5, 400, 1700, peak=.35), 0, .35)), LEAD),
        "zacisk": (mix((click(700, 5200, .012), 0, .9), (pitched(piece("rope_tight", .05, .7), .72), 0, .85),
                       (piece("universfield_punch", .15, .55), 0, .7), (boom(.4, 125, 52), 0, .8)), BLOW * .9),
    }


def luk_cisowy():
    return {
        "naciag": (mix(bow_pull(.9), (base.creak(1.0, 9, 32), .05, .5), (piece("el_nature_tail1"), .5, .3)), PULL),
        "strzal": (mix(bow_shot(.9), (magic("el_nature_cast1"), 0, .5), (whoosh(.45, 900, 320), 0, .4)), SHOT),
        "korzenie": (mix((piece("roots_grow", 0, 1.0), 0, 1), (piece("roots_grow", .28, .8), .18, .8),
                         (grains(.6, 16, lambda k: click(300, 2600, .012), .8), 0, .7),
                         (rumble(.75), 0, .8), (magic("el_earth_cast1"), 0, .35)), LEAD),
        "drzewo": (mix((piece("tree_crunch"), 0, 1.1), (boom(.6, 112, 44), 0, .9),
                       (grains(.35, 7, lambda k: click(250, 1900, .02), 1.6), 0, .8),
                       (magic("el_nature_big"), .03, .3)), BLOW),
    }


def kusza_traperska():
    snap = piece("trap_snap", 0, .7)
    return {
        "naciag": (mix(crank(), (rattle(1.1, 16), .1, .3)), PULL),
        "strzal": (mix(bolt_shot(), (whoosh(.4, 700, 2300), 0, .35), (rattle(.35, 9), .03, .4)), SHOT),
        "pulapka": (mix((piece("trap_open"), .02, 1), (boom(.25, 130, 60), .02, .6), (rattle(.4, 8), .06, .3)), LEAD),
        "zatrzask": (mix((snap, 0, 1.2), (pitched(snap, .7), 0, .55), (steel(1900, .22), 0, .22),
                         (boom(.45, 135, 48), 0, .8), (rattle(.5, 11), .1, .35)), BLOW),
    }


def luk_elfi():
    rising = [1319, 1568, 1760, 2093, 2349, 2637]
    return {
        "naciag": (mix(bow_pull(1.15, .75), (cut(grow(bells([1319, 1568, 2093, 2637], .24, .3), .5), 1.15, .15), .05, .4)), PULL),
        "strzal": (mix(bow_shot(1.15), *[(whoosh(.35, 1100 + 500 * i, 3000 + 500 * i), i * .045, .35) for i in range(3)],
                       (magic("el_light_cast1"), 0, .4)), SHOT),
        "runy": (mix((piece("elf_runes", 0, 1.0), 0, .8), (bells(rising, .075, .28), 0, .4)), LEAD),
        "rozkwit": (mix((piece("elf_bloom", .17), 0, 1.1), (boom(.45, 95, 50), .02, .5),
                        (bells([1047, 1319, 1568, 2093], .02, .5), .03, .32), (magic("el_nature_sig1"), 0, .35)), BLOW * .9),
    }


def kusza_straznika():
    shield = piece("shield_slam", 0, .6)
    return {
        "naciag": (mix(crank(), (steel(880, .2, .6), 1.24, .35)), PULL),
        "strzal": (mix(bolt_shot(), (steel(720, .2), .01, .22), (whoosh(.45, 500, 1600), 0, .4)), SHOT),
        "tarcza": (mix((shield, 0, 1), (boom(.25, 125, 58), 0, .6)), SMALL),
        "miecz": (mix((piece("great_sword"), 0, 1), (pitched(shield, .68), 0, .8), (steel(610, .5), 0, .25),
                      (boom(.8, 100, 38), 0, 1)), BLOW),
    }


def embers(seconds, count):
    return grains(seconds, count, lambda k: click(1500, 7500, .004), .7)


def luk_plomieni():
    return {
        "naciag": (mix(bow_pull(.95), (grow(piece("fire_whirl", .1, .95), 1), .2, .4), (embers(1.0, 12), .1, .25)), PULL),
        "strzal": (mix(bow_shot(.95), (dying(piece("yodguard_fire_magic_3", .2, 1.1, .01, .4), 2), 0, .7)), SHOT),
        # Flames climb around the animal for 0.55 s; they are the loudest just before the burst.
        "wir": (mix((piece("fire_whirl", .02, .8, .02, .15), 0, 1), (sweep(noise(.6), 180, 1500) * swell(.6), 0, .35)), LEAD),
        "wybuch": (mix((piece("fire_burst"), 0, 1), (boom(1.0, 108, 36), 0, 1), (click(300, 4000, .02), 0, .5),
                       (dying(piece("yodguard_fire_magic_5", .2, 1.2, .01, .5), 2), .02, .45), (embers(1.4, 28), .15, .28)), BLOW),
    }


def luk_mrozu():
    glassy = [(1890, 1), (2930, .7), (4410, .45), (6100, .25)]
    crash = piece("ice_shatter")
    return {
        "naciag": (mix(bow_pull(1.05), (grow(piece("ice_freeze", 0, .95)), .1, .45)), PULL),
        "strzal": (mix(bow_shot(1.05), (magic("el_ice_cast1"), 0, .5), (whoosh(.5, 2600, 900), 0, .3)), SHOT),
        "zamarza": (mix((piece("ice_freeze", 0, .75), 0, 1), (ring(.8, glassy, .22), .08, .14)), LEAD),
        "pekniecie": (mix((piece("ice_crack", .3, .58, .002, .1), 0, 1), (click(600, 6500, .012), .03, .6)), SMALL),
        "rozbicie": (mix((crash, 0, 1), (pitched(crash, 1.35), .03, .4), (boom(.6, 125, 44), 0, .9),
                         (ring(1.2, glassy, .3), .01, .22), (magic("el_ice_big"), 0, .3)), BLOW),
    }


def luk_dusz():
    return {
        "naciag": (mix(bow_pull(.88), (grow(pitched(piece("ghost_rise", 0, 1.0), .95), 1), .1, .4)), PULL),
        "strzal": (mix(bow_shot(.9), (pitched(piece("ghost_rise", .15, 1.1, .02, .4), 1.6), 0, .65),
                       (magic("el_dark_cast1"), 0, .3)), SHOT),
        "dlonie": (mix((piece("ghost_rise", .1, 1.1, .02, .3), 0, 1), (piece("roots_grow", 0, .45), 0, .45),
                       (rumble(.75), 0, .7)), LEAD),
        # The hands close; a quarter of a second later the skull laughs.
        "pochwycenie": (mix((boom(.8, 98, 34), 0, 1.1), (piece("universfield_punch", .15, .6), 0, .6),
                            (magic("el_dark_big"), 0, .5),
                            (tail(pitched(piece("skull_laugh", 0, 1.1), .88), .4, .3), .2, 1)), BLOW * .95),
    }


def kusza_endu():
    portal = band(piece("portal_open", 0, .55, .004, .2), 80, 6500)
    return {
        "naciag": (mix(crank(), (grow(pitched(piece("portal_open", 0, .8), .62)), .1, .5)), PULL),
        "strzal": (mix(bolt_shot(), (piece("portal_zip", 0, .4), .01, .6), (magic("el_arcane_cast1"), 0, .3)), SHOT),
        "portal": (mix((portal, 0, 1), (glide(240, 620, .35) * swell(.35, .5)[::-1], 0, .4)), SMALL),
        "przebicie": (mix((piece("portal_zip", 0, .36), 0, 1), (click(1200, 7000, .008), .05, .4)), SMALL),
        "uderzenie": (mix((piece("ender_hit"), 0, 1), (cut(pitched(piece("ice_shatter"), 1.3), .9), 0, .5),
                          (boom(.8, 104, 36), 0, .9), (magic("el_arcane_big"), 0, .3)), BLOW),
    }


def luk_smoka():
    flap = band(piece("dragon_wings", .28, .62, .02, .12), 20, 5000)
    growl, roar = piece("dragon_growl"), piece("dragon_roar")
    return {
        "naciag": (mix(bow_pull(), (grow(pitched(growl, .85)[length(.1):length(1.2)]), 0, .9),
                       (grow(piece("yodguard_dark_magic_6", .1, .95, .2)), .3, .35)), PULL * 1.1),
        "strzal": (mix(bow_shot(), (dying(cut(pitched(roar, 1.3), .92), 3.2, .12), .05, .5),
                       (dying(piece("yodguard_fire_magic_3", .2, 1.1, .01, .4), 2), 0, .5)), SHOT),
        "lot": (mix((flap, 0, .9), (pitched(flap, 1.12), .24, .7),
                    (piece("yodguard_fire_magic_5", .1, .75, .1, .3), 0, .4)), SMALL),
        "krag": (mix((bent(piece("yodguard_dark_magic_6", .03, 1.0, .01, .1), .95, 1.5), 0, .95), (flap, .12, .45),
                     (pitched(flap, 1.2), .4, .4), (pitched(growl, 1.25)[length(.3):length(1.0)], .05, .35)), LEAD),
        "wybuch": (mix((dying(piece("dragon_blast"), 1.5, .08), 0, 1),
                       (dying(piece("rescopicsound_elemental_magic", .16, 2.1, .003, .8), 1.8), 0, .55),
                       (dying(piece("yodguard_fire_magic_5", .2, 1.2, .01, .5), 2), .02, .5),
                       (dying(cut(pitched(roar, .8), 1.2), 2.6, .15), .08, .3), (boom(.9, 110, 38), 0, .9)), BLOW),
    }


def luk_gwiazd():
    sky = [1047, 1175, 1319, 1568, 1760, 2093, 2349, 2637]
    return {
        "naciag": (mix(bow_pull(1.1, .75), (grains(1.0, 12, lambda k: bell(sky[k % 8] * 2, .12), .8), .1, .25)), PULL),
        "strzal": (mix(bow_shot(1.1), (magic("el_cosmos_cast1"), 0, .5), (whoosh(.6, 3200, 1100), 0, .35),
                       (bells(sky[::-2], .05, .2), .02, .2)), SHOT),
        "konstelacja": (mix((bells(sky, .04, .4), 0, .6), (piece("star_chimes", 0, 1.0), .02, .5)), LEAD),
        "spadanie": (mix((piece("star_fall", 0, .42, .002, .2), 0, 1), (click(1500, 8000, .008), 0, .3)), SMALL * .85),
        "final": (mix((piece("star_big"), 0, 1), (boom(1.1, 104, 34), 0, 1), (bells(sky[::2], .012, .8), .02, .3),
                      (magic("el_cosmos_big"), 0, .35)), BLOW),
    }


def pistolet():
    return {
        "strzal": (mix((piece("pistol_shot"), 0, 1), (click(1500, 8000, .004), 0, .6), (boom(.2, 165, 60), 0, .7)), SHOT * 1.1),
        "cel": (mix((piece("target_lock"), 0, 1), (steel(2400, .05), .2, .25)), LEAD * .8),
        "trafienie": (mix((piece("bullet_hit"), 0, 1), (piece("universfield_punch", .15, .55), 0, .5),
                          (pitched(piece("shield_slam", 0, .4), 1.5), 0, .35), (boom(.35, 135, 52), 0, .8)), BLOW * .95),
        # Three casings fall one after another and jump on the stone.
        "luska": (mix(*[(casing(freq), start, level) for freq, start, level in (
            (3650, 0, 1), (4120, .09, .9), (3350, .17, .8), (3700, .24, .5), (4180, .31, .42), (3390, .36, .35),
            (3720, .4, .22))]), SMALL * .7),
    }


def rewolwer():
    bang = cut(dying(band(piece("revolver_shot"), 60, 15000), 2, .12), 1.1)
    volley = [(cut(pitched(bang, 1.06 - .025 * i), .2, .6), i * .05, .85 + .03 * i) for i in range(6)]
    return {
        "strzal": (mix((bang, 0, 1), (boom(.35, 125, 45), 0, .8), (click(1200, 7000, .004), 0, .5)), SHOT * 1.1),
        "bebenek": (mix((cut(band(pitched(piece("cylinder_spin", .04), 1.25), 300, 8000), .32, .2), 0, 1)), LEAD),
        "seria": (mix(*volley, (bang[length(.08):], .26, .5), (boom(.4, 120, 45), 0, .7)), BLOW * .9),
        "gwiazda": (mix((piece("sheriff_star"), 0, 1), (boom(.7, 110, 40), 0, .9),
                        (ring(1.5, [(620, 1), (985, .7), (1530, .5), (2280, .3)], .5), 0, .35),
                        (grains(.5, 8, lambda k: casing(base.rng.uniform(4800, 6400)), .8), .12, .16)), BLOW),
    }


def karabin():
    crack = piece("rifle_shot", 0, .2, .001, .12)
    ping = echo(beep(1480, .07) * decay(length(.07), .03), .09, .5, 3)
    return {
        "strzal": (mix((piece("rifle_shot"), 0, 1), (click(1800, 9000, .003), 0, .5), (boom(.2, 150, 55), 0, .7),
                       (magic("el_tech_cast1"), 0, .22)), SHOT * 1.1),
        "trop": (mix((piece("drone_scan", 0, .85, .02, .2), 0, .6), (ping, 0, .8), (ping, .2, .8)), LEAD * .85),
        "namierzony": (mix((beep(1760, .055), 0, 1), (beep(2349, .1), .07, 1), (piece("target_lock", 0, .06), 0, .5)), SMALL),
        "kula": (mix((crack, 0, .9), (piece("bullet_zip", 0, .3), 0, .5), (click(900, 6000, .006), 0, .6)), SMALL * 1.1),
        "trafienie": (mix((piece("rifle_impact"), 0, 1), (crack, 0, .6), (boom(.6, 115, 42), 0, .9),
                          (magic("el_tech_sig1"), .02, .35)), BLOW),
    }


def snajperka():
    aims = [(beep(1900 + 60 * i, .035), at, .5) for i, at in enumerate((0, .13, .23, .31, .37, .42))]
    return {
        "strzal": (mix((piece("laser_shot"), 0, 1), (glide(3600, 260, .28, .08), 0, .3), (boom(.45, 115, 40), 0, .9)), SHOT * 1.1),
        "namiar": (mix((piece("satellite_aim", .62, 1.15, .05, .06), 0, .7), *aims), LEAD * .85),
        "orbita": (mix((piece("orbital_beam"), 0, 1), (boom(1.3, 92, 29), 0, 1.1), (glide(2600, 180, .5, .16), 0, .22),
                       (magic("el_tech_big"), 0, .25)), BLOW),
    }


def strzelba_burzy():
    zap = piece("zap_hit", .03, .8, .001, .4)
    return {
        "strzal": (mix((pitched(piece("pistol_shot"), .72), 0, 1), (piece("tesla_shotgun", 0, .2, .001, .08), 0, .8),
                       (zap, .01, .5), (boom(.4, 125, 44), 0, .9)), SHOT * 1.15),
        # The charge gathers for half a second.
        "kule": (mix((grow(band(piece("tesla_coils", 0, .75, .01, .12), 150, 7000), .7), 0, 1),
                     (grow(bent(piece("zap_charge", 0, .8), .9, 1.7)), 0, .4)), LEAD),
        "implozja": (mix((piece("tesla_implode"), 0, 1), (dying(piece("thunder"), 1.6, .1), 0, .55), (zap, 0, .5),
                         (boom(1.0, 104, 33), 0, 1)), BLOW),
    }


def luk_feniksa():
    flap = band(piece("dragon_wings", .28, .62, .02, .12), 20, 6000)
    return {
        "naciag": (mix(bow_pull(.92), (grow(piece("fire_whirl", .1, .95), 1), .2, .4),
                       (grow(piece("phoenix_cry", 0, .6)), .55, .14)), PULL),
        "strzal": (mix(bow_shot(.95), (piece("phoenix_cry", 0, 1.1, .01, .4), .02, .75), (flap, 0, .45),
                       (magic("el_fire_cast2"), 0, .3)), SHOT * 1.05),
        # Two beats of the wings, then the dive; it is the loudest at 0.42 s.
        "nurkowanie": (mix((flap, 0, .6), (pitched(flap, 1.15), .15, .55), (piece("phoenix_dive", .02, .62), .18, 1)), LEAD),
        "wybuch": (mix((pitched(piece("fire_burst"), .9), 0, 1), (boom(1.1, 106, 33), 0, 1.1),
                       (dying(piece("rescopicsound_elemental_magic", .16, 2.0, .003, .8), 2), 0, .45), (embers(1.5, 32), .15, .3)), BLOW),
        "odrodzenie": (mix((piece("phoenix_rebirth"), 0, .8), (pitched(piece("phoenix_cry"), 1.08), .18, .75),
                           (flap, .12, .45), (bells([1047, 1319, 1568, 2093], .07, .6), .1, .16)), BLOW * .85),
    }


def kusza_otchlani():
    return {
        "naciag": (mix(crank(), (grow(pitched(piece("yodguard_dark_magic_6", .1, .95, .1), .75)), .1, .55)), PULL),
        "strzal": (mix(bolt_shot(), (magic("el_dark_cast2"), 0, .45), (pitched(piece("abyss_rise", .1, .7), 1.35), .02, .5)), SHOT),
        "macki": (mix((piece("abyss_rise", 0, 1.1, .004, .3), 0, 1), (piece("roots_grow", 0, .5), 0, .3),
                      (pitched(piece("dragon_growl", .2, 1.0, .05, .2), .75), 0, .35)), LEAD),
        "zamkniecie": (mix((piece("abyss_slam"), 0, 1), (boom(1.1, 90, 29), 0, 1.2), (magic("el_dark_big"), 0, .35),
                           (pitched(piece("abyss_rise", .1, .8), .8), .05, .4)), BLOW),
    }


def dzialo_gwiezdne():
    return {
        "strzal": (mix((piece("nova_shot"), 0, 1), (boom(.7, 112, 35), 0, 1), (magic("el_cosmos_cast2"), 0, .35),
                       (click(400, 5000, .01), 0, .4)), SHOT * 1.15),
        # The star falls into itself and is gone after half a second, right when it blows up.
        "zapadanie": (mix((band(piece("star_collapse", .47, 1.0, .03, .01), 80, 7500), 0, 1), (glide(180, 1500, .5) * swell(.5), 0, .3)), LEAD),
        "supernowa": (mix((piece("supernova"), 0, 1), (boom(1.8, 96, 26), 0, 1.2), (piece("star_big"), 0, .4),
                          (bells([523, 784, 1047, 1568], .03, 1.1), .05, .2)), BLOW),
    }


def trojzab_glebin():
    jaws = pitched(piece("trap_snap", 0, .3, .001, .15), .52)
    return {
        "naciag": (mix((piece("water_draw", 0, .7, .01, .15), 0, 1), (steel(1150, .1), .42, .12)), PULL),
        "strzal": (mix(throw(), (piece("trident_water"), 0, 1)), SHOT),
        "pletwa": (mix((piece("shark_fin", 0, .9, .01, .3), 0, 1), (boom(.22, 72, 44), .02, .5), (boom(.22, 78, 46), .2, .6)), LEAD),
        # It leaps at 0 and bites two ticks later.
        "rekin": (mix((piece("shark_bite"), 0, 1), (jaws, .1, .7), (piece("universfield_punch", .15, .5), .1, .4),
                      (boom(.6, 104, 38), .1, .9)), BLOW),
        "plusk": (mix((piece("big_splash", .1, 1.5), 0, 1), (boom(.4, 92, 40), 0, .6)), LEAD * 1.1),
    }


def trojzab_sztormu():
    zap = piece("zap_hit", .02, .9, .001, .5)
    sparks = grains(.55, 9, lambda k: click(2500, 9500, .004))
    return {
        "naciag": (mix((grow(piece("wind_draw", 0, .65, .01, .08), .6), 0, 1), (sparks, .05, .35)), PULL),
        "strzal": (mix(throw(1.1), (piece("yodguard_wind_magic_5", .25, .9, .005, .3), 0, .6),
                       (dying(piece("zap_fly", .2, .8), 4), 0, .4)), SHOT),
        "wir": (mix((piece("tornado", 0, 1.35, .05, .5), 0, 1), (sweep(noise(.7), 160, 900) * swell(.7, 1), 0, .4)), LEAD),
        "iskra": (mix((cut(pitched(zap, 1.45), .42), 0, 1), (cut(pitched(piece("thunder", 0, .6), 1.7), .35), 0, .5)), SMALL),
        "piorun": (mix((dying(piece("thunder"), 1.1, .12), 0, 1), (dying(zap, 4, .08), 0, .6), (boom(1.3, 96, 30), .01, 1),
                       (dying(piece("tornado", .3, 1.5), 1.5), 0, .35)), BLOW),
    }


def kusza_burzy():
    zap, charge = piece("zap_hit", .02, .9, .001, .5), piece("zap_charge", 0, .9)
    buzz = bent(piece("zap_fly", .2, 1.1, .02, .1), 1.35, 1.0)[:length(.6)]
    buzz = buzz * (.65 + .35 * np.sign(np.sin(2 * np.pi * 22 * np.arange(len(buzz)) / SR)))
    return {
        "naciag": (mix(crank(), (grow(bent(charge, .6, 1.25), 1.4), .35, .38), (grow(piece("zap_fly", 0, 1.1, .2, .1)), .4, .5)), PULL * 1.1),
        "strzal": (mix(bolt_shot(), (dying(pitched(zap, 1.25), 4), .01, .5), (piece("yodguard_wind_magic_5", .25, .8, .005, .3), 0, .35)), SHOT),
        "lot": (mix((buzz, 0, 1), (band(piece("zap_charge", .1, .65, .03, .2), 1500, 9000), 0, .25)), SMALL),
        "trafienie": (mix((dying(piece("universfield_punch", .15, .6, .002, .2), 4), 0, .9), (dying(zap, 4), 0, .55),
                          (grow(bent(piece("zap_charge", 0, .5, .02, .03), .8, 1.6), 1.2), .02, .35)), LEAD),
        "piorun": (mix((dying(piece("thunder"), 1.1, .12), 0, 1), (dying(zap, 4, .08), 0, .6),
                       (dying(piece("rescopicsound_elemental_magic", .18, 2.3, .003, 1.0), 1.6), 0, .35), (boom(1.1, 95, 32), .01, .9)), BLOW),
        "iskra": (mix((cut(pitched(zap, 1.45), .42), 0, 1), (cut(pitched(piece("thunder", 0, .5), 1.7), .35), 0, .5)), SMALL),
    }


# ---------------------------------------------------------------- extras from the shop

# An extra sounds with any weapon and on top of its sounds, so it stays light: bells, air and silk, little bass. Every
# pattern has the same three moments: `zbiera` the string is pulled for a second, `wstega` the ribbon flies, `final`
# the show after the blow, two and a half seconds long (SparkExtra, RibbonExtra and the finales in the plugin).

def silk(seconds, low, high, waves=4.2):
    """Air that a long ribbon beats: it swells, waves and falls."""
    t = np.linspace(0, 1, length(seconds))
    return band(noise(seconds), low, high) * np.sin(np.pi * t ** .7) ** 2 * (1 + .35 * np.sin(2 * np.pi * waves * seconds * t))


def dodatki_sakura():
    spring = [1047, 1175, 1319, 1568, 1760, 2093, 2349, 2637]
    return {
        "zbiera": (mix((grow(bells(spring, .115, .3), .6), 0, .6), (piece("elf_runes", 0, 1.1, .1, .3), 0, .45),
                       (grow(silk(1.1, 1200, 5200)), 0, .25)), PULL),
        "wstega": (mix((silk(.95, 700, 3200), 0, 1), (piece("freesound_magic", 0, .8, .02, .3), .03, .5),
                       (bells(spring[::2], .09, .28), .06, .28)), SMALL * .85),
        # The blossom opens for 0.75 s; from 1.6 s its petals sail away.
        "final": (mix((piece("elf_bloom", .17), 0, 1), (piece("star_big", 0, 1.6, .01, .6), .1, .4), (boom(.5, 105, 50), 0, .55),
                      (bells([523, 784, 1047, 1319, 1568, 2093], .055, .75), .04, .42),
                      (piece("star_chimes", 0, 1.2, .1, .5), 1.3, .4), (bells(spring[::-1], .1, .35), 1.55, .22),
                      (silk(1.1, 900, 3800, 2.5), 1.45, .3)), BLOW * .85),
    }


def dodatki_galaktyka():
    sky = [659, 988, 1319, 1480, 1976, 2637]
    hum = cut(grow(glide(150, 330, 1.25) + .6 * glide(225, 495, 1.25), 1.2), 1.25, .3)
    pull = bent(piece("star_collapse", .1, 1.0, .1, .02), .8, 1.15)
    return {
        "zbiera": (mix((hum, 0, .16), (grow(bells(sky, .17, .35), .6), .05, .55), (grains(1.0, 12, lambda k: bell(sky[k % 6] * 2, .1)), .1, .16),
                       (grow(silk(1.2, 700, 3000)), 0, .4)), PULL),
        "wstega": (mix((piece("portal_zip", 0, .55, .01, .3), 0, .8), (silk(.95, 500, 2600, 3), 0, .7),
                       (bells(sky[::-1], .07, .3), .08, .26)), SMALL * .85),
        # The arms spin up in 0.6 s, fall in from 1.65 s and blow up at 2.05 s.
        "final": (mix((silk(1.5, 220, 1500, 2.2), 0, .55), (chord(1.9, [165, 247, 330, 494], 1.1), .05, .4),
                      (piece("star_chimes", 0, 1.3, .02, .5), .1, .45), (bells(sky, .1, .5), .1, .3),
                      (pull, 2.05 - len(pull) / SR, .65), (piece("star_big", 0, 1.3, .002, .6), 2.05, .9),
                      (boom(.8, 100, 36), 2.05, .8), (bells(sky[::-1], .03, .6), 2.08, .25)), BLOW * .85),
    }


def dodatki_feniks():
    flap = band(piece("dragon_wings", .28, .62, .02, .12), 20, 6000)
    return {
        "zbiera": (mix((grow(piece("fire_whirl", 0, .95, .05, .15)), .25, .8), (embers(1.1, 18), 0, .3),
                       (grow(bells([784, 988, 1175, 1568], .22, .4), .5), .05, .25)), PULL),
        "wstega": (mix((piece("phoenix_dive", .02, .85, .02, .35), 0, .8), (silk(.9, 350, 1900, 6), 0, .6),
                       (embers(.8, 12), .1, .25)), SMALL * .85),
        # The tail opens for 0.7 s, the bird calls, and from 1.55 s the feathers burn away.
        "final": (mix((flap, 0, .8), (pitched(flap, 1.1), .22, .6), (dying(piece("fire_burst"), 1.4, .1), .04, .75), (boom(.7, 108, 42), .04, .7),
                      (piece("phoenix_cry", 0, 1.35, .01, .4), .5, .7), (bells([784, 988, 1175, 1568, 1976], .07, .6), .3, .24),
                      (dying(piece("fire_whirl", .1, 1.2, .1, .5), 1.2, .3), 1.45, .55), (embers(1.2, 26), 1.4, .3)), BLOW * .85),
    }


def dodatki_zywiol():
    """The first pattern: every weapon has its own pieces, but they all come from rockets of a firework."""
    def burst(pitch):
        crack = mix((pitched(piece("bullet_hit", 0, .3, .001, .2), .8 * pitch), 0, .5), (click(500, 6500, .02), 0, .8),
                    (boom(.55, 150 * pitch, 48 * pitch), 0, 1))
        return mix((tail(crack, .5, .3), 0, 1), (embers(.9, 26), .12, .45), (bells([1568 * pitch, 2093 * pitch, 2637 * pitch], .05, .3), .05, .14))

    def rocket(pitch):
        return mix((glide(900 * pitch, 2500 * pitch, .3) * swell(.3, 1), 0, .3), (sweep(noise(.3), 900, 4200) * swell(.3, 1), 0, .6))

    return {
        "zbiera": (mix((grow(embers(1.1, 40), .8), 0, .8), (grow(bells([1175, 1480, 1760, 2349, 2960], .19, .3), .6), .05, .35),
                       (grow(silk(1.1, 900, 4200)), 0, .3)), PULL),
        "wstega": (mix((silk(.95, 600, 3400, 5), 0, 1), (piece("freesound_magic", 0, .8, .02, .3), .03, .35), (embers(.8, 16), .05, .4)),
                   SMALL * .85),
        # Three rockets start at 0, 0.25 and 0.55 s and climb for 0.3 s; the last one is the biggest.
        "final": (mix(*[(rocket(pitch), at, level) for pitch, at, level in ((1, 0, .8), (1.12, .25, .7), (.9, .55, .9))],
                      *[(burst(pitch), at + .3, level) for pitch, at, level in ((1.1, 0, .75), (1.22, .25, .7), (.85, .55, 1.1))]),
                  BLOW * .85),
    }


WEAPONS = (luk_mysliwego, luk_cisowy, kusza_traperska, luk_elfi, kusza_straznika, luk_plomieni, kusza_burzy, luk_mrozu,
           luk_dusz, kusza_endu, luk_smoka, luk_gwiazd, pistolet, rewolwer, karabin, snajperka, strzelba_burzy, luk_feniksa,
           kusza_otchlani, dzialo_gwiezdne, trojzab_glebin, trojzab_sztormu)
EXTRAS = (dodatki_sakura, dodatki_galaktyka, dodatki_feniks, dodatki_zywiol)


# ---------------------------------------------------------------- files and events

def mastered(sound, level):
    """Loudness is meant for the ear: bass that a phone or a laptop cannot play may not take the place of the rest."""
    edge = np.zeros(length(.1))
    sound = np.concatenate([edge, sound, edge])
    low, rest = band(sound, 36, 140), band(sound, 140, 16000)
    low *= min(1, 1.1 * loudest(rest, .1) / max(1e-9, loudest(low, .1)))
    return finish((low + rest)[len(edge):-len(edge)], level)


def encode(name, sound):
    data = (sound * 32767).astype("<i2").tobytes()
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "3", "-map_metadata", "-1", "-bitexact", os.path.join(OUT, name + ".ogg")],
                   input=data, check=True)


def event(name, moment):
    """The game picks one of the entries, so the same shot never sounds quite the same twice."""
    pitches = (1,) if moment in ("naciag", "zbiera") else (.97, 1, 1.03)
    return {"sounds": [{"name": "mchosting:lowy/" + name, "pitch": pitch} for pitch in pitches]}


def build(only=()):
    os.makedirs(OUT, exist_ok=True)
    made = {}
    for weapon in WEAPONS + EXTRAS:
        name = weapon.__name__
        if only and name not in only:
            continue
        base.rng = np.random.default_rng(zlib.crc32(name.encode()))
        for moment, (sound, level) in weapon().items():
            made[name, moment] = mastered(sound, level)
    with ThreadPoolExecutor(4) as pool:
        list(pool.map(lambda item: encode("_".join(item[0]), item[1]), made.items()))
    with open(EVENTS, encoding="utf-8") as f:
        events = json.load(f)
    if not only:
        events = {key: value for key, value in events.items() if not key.startswith("lowy.bron.")}
    for name, moment in made:
        events[f"lowy.bron.{name.replace('dodatki_', 'dodatki.')}.{moment}"] = event(f"{name}_{moment}", moment)
    with open(EVENTS, "w", encoding="utf-8") as f:
        json.dump(events, f, ensure_ascii=False, indent=2)
        f.write("\n")
    return made


if __name__ == "__main__":
    load(sys.argv[1])
    sounds = build(sys.argv[2:])
    size = sum(os.path.getsize(path) for path in glob.glob(os.path.join(OUT, "*.ogg")))
    print(len(sounds), "sounds,", size // 1024, "KB")
