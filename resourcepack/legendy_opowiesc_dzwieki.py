"""Music and noises of the tales that open a region of Legends (Java: Tales, SfxPlan.TALE_*). All of it is made here, from
sines and noise. Four pieces, because a player may skip and because each has to begin in its own tick of the scene:

    wedrowiec   tick   0   a harp and a music box: the wanderer begins to tell
    cien        tick  60   the day ends, the Shadow comes with the crown, which lands in tick 121
    krol        tick 134   somebody grows in three jolts (134, 142, 150), bursts in 157, roars and raises his axe
    koniec      tick 213   the axe comes down in the dark, the day and the melody are back, the wanderer walks away

    cd resourcepack && python3 legendy_opowiesc_dzwieki.py [name...]

Stereo, because these sounds are in the player's ears and not at a place. Files go to audio/legendy/opowiesc_*.ogg, the
events are merged into audio/sounds.json (`legendy.opowiesc.`).
"""

import json
import os
import subprocess
import sys

import numpy as np

SR = 44100
ROOT = os.path.dirname(os.path.abspath(__file__))
BOOK = os.path.join(ROOT, "audio", "sounds.json")
PEAK, LOUD = .82, .8
rng = np.random.default_rng(23)

NAMES = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}


def hz(name):
    """"F#5" -> 740."""
    sharp = name.count("#") - name[1:].count("b")
    return 440 * 2 ** ((NAMES[name[0]] + sharp + 12 * (int(name[-1]) - 4) - 9) / 12)


def length(seconds):
    return int(round(SR * seconds))


def clock(seconds):
    return np.arange(length(seconds)) / SR


def line(seconds, *points):
    """A curve through (second, value) points."""
    return np.interp(clock(seconds), *zip(*points))


def noise(seconds):
    return rng.standard_normal(length(seconds))


def top(x):
    return x / np.abs(x).max()


# ---- sounds: their highest point is 1, for a chord the usual loudness is ------------------------------------------------------


def filtered(x, gain, size=1024):
    """Sends a sound through a filter that changes: ``gain(frequencies, second)``."""
    hop = size // 4
    window = np.hanning(size + 1)[:-1]
    padded = np.concatenate([np.zeros(size), x, np.zeros(size)])
    out = np.zeros(len(padded))
    freq = np.maximum(np.fft.rfftfreq(size, 1 / SR), 1)
    for at in range(0, len(padded) - size, hop):
        spec = np.fft.rfft(padded[at:at + size] * window)
        out[at:at + size] += np.fft.irfft(spec * gain(freq, max(0, (at - size / 2) / SR)), size) * window
    return out[size:size + len(x)] / 1.5


def band(x, low, high):
    return filtered(x, lambda f, t: 1 / (1 + (low / f) ** 6) / (1 + (f / high) ** 6))


def wind(seconds, points, width=.5, loud=None):
    """Noise whose middle frequency follows (second, Hz) points."""
    at, freq = zip(*points)
    x = filtered(noise(seconds), lambda f, t: np.exp(-.5 * (np.log(f / np.exp(np.interp(t, at, np.log(freq)))) / width) ** 2))
    return top(x * (line(seconds, *loud) if loud else 1))


def partials(freq, seconds, table, bend=0):
    """Something struck or plucked: (times the frequency, loudness, seconds until it is a third as loud)."""
    t = clock(seconds)
    out = np.zeros(len(t))
    for times, level, fades in table:
        if freq * times < 15000:
            out += level * np.sin(2 * np.pi * freq * times * (t + bend * np.exp(-t / .03) * .03) + rng.uniform(0, 6)) * np.exp(-t / fades)
    return out


def musicbox(name, cents=0, seconds=2.6):
    f = hz(name) * 2 ** (cents / 1200)
    out = partials(f, seconds, ((1, 1, .75), (2, .16, .4), (3.93, .2, .16), (6.27, .13, .08), (10.8, .06, .03)))
    tick = band(noise(.03), 3000, 9000) * np.exp(-clock(.03) / .004)
    out[:len(tick)] += .22 * tick
    return top(out * np.minimum(1, clock(seconds) / .002))


def harp(name, seconds=2.4):
    f = hz(name)
    where = .28     # of the string, from its end
    table = [(k * (1 + .00012 * k * k) ** .5, abs(np.sin(np.pi * k * where)) / k ** 1.15, 1.5 * (220 / f) ** .35 / (1 + (k / 5) ** 1.3))
             for k in range(1, 22)]
    out = partials(f, seconds, table)
    pluck = band(noise(.04), 500, 3500) * np.exp(-clock(.04) / .006)
    out[:len(pluck)] += .12 * pluck
    return top(out * np.minimum(1, clock(seconds) / .004))


def voices(names, seconds, attack, release, tone, count=5, wobble=.0035, slide=None, tremble=None):
    """Many players or singers on some notes. ``tone(frequency, second)``: how loud a part of their sound is, for arrays of
    seconds; ``slide``: (second, half-tones) points; ``tremble``: bow strokes per second."""
    t = clock(seconds)
    slope = 2 ** (line(seconds, *slide) / 12) if slide else 1
    out = np.zeros(len(t))
    slow = np.arange(0, len(t), 256)            # the loudness changes slowly, no need to count it for every sample
    for name in names:
        for _ in range(count):
            f = hz(name) * 2 ** (rng.normal(0, 5) / 1200)
            shake = 1 + wobble * np.sin(2 * np.pi * rng.uniform(4.6, 5.8) * t + rng.uniform(0, 6)) * np.minimum(1, t / .5)
            phase = 2 * np.pi * np.cumsum(f * slope * shake) / SR + rng.uniform(0, 6)
            one = np.zeros(len(t))
            for k in range(1, int(min(26, 9000 / f)) + 1):
                loud = tone(k * f, t[slow]) / k
                if np.max(loud) > 1e-3:
                    one += np.interp(t, t[slow], loud * np.ones(len(slow))) * np.sin(k * phase + k * k * .7)
            if tremble:
                one *= .55 + .45 * np.abs(np.sin(np.pi * tremble * rng.uniform(.96, 1.04) * t + rng.uniform(0, 3)))
            out += one
    env = np.minimum(1, t / attack) ** 1.4 * np.minimum(1, (seconds - t) / release) ** 1.4
    return out * env / np.sqrt((out ** 2).mean())


def strings(cutoff):
    """``cutoff``: Hz, or (second, Hz) points."""
    points = cutoff if isinstance(cutoff, tuple) else ((0, cutoff),)
    return lambda f, t: 1 / (1 + (f / np.interp(t, *zip(*points))) ** 2)


FORMANTS = {"u": ((330, 1, 90), (780, .3, 120), (2400, .05, 250)), "o": ((450, 1, 110), (850, .5, 140), (2500, .08, 300)),
            "a": ((720, 1, 150), (1150, .7, 180), (2700, .2, 350))}


def mouth(vowel, f):
    return .02 + sum(loud * np.exp(-((f - at) / (1.6 * wide)) ** 2) for at, loud, wide in FORMANTS[vowel])


def singers(vowel):
    return lambda f, t: mouth(vowel, f) * 2.2 * (f / 300) ** .5 * np.ones(len(t))


def drum(size, seconds=1.6):
    """A large drum; ``size`` 1 is as large as a person."""
    t = clock(seconds)
    skin = np.sin(2 * np.pi * np.cumsum(46 / size ** .5 * (1 + 1.3 * np.exp(-t / .035))) / SR) * np.exp(-t / (.32 * size ** .5))
    second = .35 * np.sin(2 * np.pi * np.cumsum(98 / size ** .5 * (1 + .7 * np.exp(-t / .03))) / SR) * np.exp(-t / .13)
    slap = band(noise(seconds), 180, 1500) * np.exp(-t / .03)
    return top(np.tanh(1.6 * (skin + second)) * np.minimum(1, t / .001) + .3 * slap)


def crash(seconds, bright=9000):
    t = clock(seconds)
    x = filtered(noise(seconds), lambda f, at: 1 / (1 + (2400 / f) ** 4) / (1 + (f / (bright * np.exp(-at / 1.1) + 1800)) ** 4))
    return top(x) * np.exp(-t / (seconds / 4)) * np.minimum(1, t / .004)


def throat(seconds, pitch, opened, rough=30, breath=.35):
    """The voice of something large. ``pitch``: (second, Hz), ``opened``: (second, 0 shut to 1 wide open)."""
    t = clock(seconds)
    jitter = np.interp(t, np.arange(0, seconds + .02, .011), rng.normal(0, .06, int(seconds / .011) + 3)[:len(np.arange(0, seconds + .02, .011))])
    f = np.exp(np.interp(t, *zip(*((a, np.log(b)) for a, b in pitch)))) * (1 + jitter)
    phase = np.cumsum(f) / SR
    cords = 2 * (phase % 1) - 1 + .6 * (2 * (phase * 1.498 % 1) - 1) + .7 * (2 * (phase * .5 % 1) - 1)
    flap = .5 + .5 * np.sin(2 * np.pi * np.cumsum(rough * (1 + 3 * jitter)) / SR) ** 3
    x = np.tanh(1.4 * cords * (.35 + flap)) + breath * noise(seconds) * (.4 + flap)
    at, wide = zip(*opened)

    def gain(freq, second):
        k = np.interp(second, at, wide)
        low, middle, high = 260 + 420 * k, 700 + 520 * k, 2300 + 500 * k
        return (np.exp(-((freq - low) / 190) ** 2) + (.3 + .5 * k) * np.exp(-((freq - middle) / 240) ** 2)
                + .28 * k * np.exp(-((freq - high) / 600) ** 2) + .25 * np.exp(-(freq / 150) ** 2)) * (.15 + .85 * k)
    return top(filtered(x, gain))


def metal(freq, seconds, fades, rough=0):
    x = partials(freq, seconds, ((1, 1, fades), (2.32, .7, fades * .7), (3.86, .55, fades * .5), (5.13, .4, fades * .35),
                                 (7.21, .3, fades * .22), (9.4, .2, fades * .14)))
    if rough:
        t = clock(seconds)
        x += rough * band(noise(seconds), 2500, 10000) * np.exp(-t / .03)
    return top(x * np.minimum(1, clock(seconds) / .001))


def bird(points, seconds):
    t = clock(seconds)
    f = np.interp(t, *zip(*points))
    return np.sin(2 * np.pi * np.cumsum(f * (1 + .02 * np.sin(2 * np.pi * 31 * t))) / SR) * np.sin(np.pi * t / seconds) ** .7


def foot(heavy=1.):
    """A step in the grass."""
    t = clock(.22)
    rustle = band(noise(.22), 900, 5200) * (np.exp(-((t - .03) / .018) ** 2) + .6 * np.exp(-((t - .09) / .03) ** 2))
    return top(.5 * rustle + heavy * np.sin(2 * np.pi * 74 * t) * np.exp(-t / .03) * np.minimum(1, t / .004))


# ---- the room it sounds in ------------------------------------------------------------------------------------------------------


class Score:
    """What sounds when, and where between the ears."""

    def __init__(self, seconds):
        self.dry = np.zeros((length(seconds), 2))
        self.far = np.zeros((length(seconds), 2))

    def add(self, sound, at=0., level=1., pan=0., room=.3):
        """``pan``: -1 left to 1 right, or (second, pan) points; ``room``: how much of it comes back from the hall."""
        begin = length(at)
        sound = sound[:len(self.dry) - begin] * level
        if isinstance(pan, tuple):
            pan = np.interp(np.arange(len(sound)) / SR, *zip(*pan))
        both = np.stack([sound * np.cos((1 + pan) * np.pi / 4), sound * np.sin((1 + pan) * np.pi / 4)], 1)
        self.dry[begin:begin + len(sound)] += both
        self.far[begin:begin + len(sound)] += both * room
        return self

    def render(self, hall=2.2):
        """Adds the hall: noise that dies away, its high parts first, a different one for each ear."""
        t = clock(hall)
        out = self.dry.copy()
        size = 1 << (len(self.dry) + len(t) - 1).bit_length()
        for ear in range(2):
            echo = np.zeros(len(t))
            for low, high, fades in ((120, 700, .30), (700, 2500, .22), (2500, 9000, .11)):
                echo += band(noise(hall), low, high) * np.exp(-t / (fades * hall / 1.6))
            echo *= np.minimum(1, t / .018)
            echo /= np.sqrt((echo ** 2).sum())
            send = .75 * self.far[:, ear] + .25 * self.far[:, 1 - ear]
            wet = np.fft.irfft(np.fft.rfft(send, size) * np.fft.rfft(echo, size), size)[:len(out)]
            out[:, ear] += wet
        return out


# ---- the pieces ----------------------------------------------------------------------------------------------------------------


def meadow(score, start, end):
    """A little wind and two birds."""
    seconds = end - start
    score.add(wind(seconds, ((0, 700), (seconds / 2, 1000), (seconds, 600)), .7,
                   ((0, 0), (min(.5, seconds / 3), 1), (seconds - .6, 1), (seconds, 0))), start, .035, 0, 0)
    for at, pan, notes in ((.35, .7, ((0, 3900), (.05, 4700), (.09, 4100), (.13, 4900))), (.56, .7, ((0, 4600), (.06, 3700))),
                           (1.9, -.65, ((0, 3300), (.08, 4100), (.12, 3500)))):
        if at < seconds - .5:
            score.add(bird(notes, notes[-1][0] + .03), start + at, .035, pan, .5)


def broken(score, start, gap, names):
    """A chord on the harp, note by note."""
    for i, name in enumerate(names):
        score.add(harp(name), start + gap * i, .30 if i % 3 == 0 else .2, .35 * np.sin(i * 1.3), .35)


def tune(score, *notes):
    for at, name, loud in notes:
        score.add(musicbox(name), at, .42 * loud, .15, .45)


def wedrowiec():
    score = Score(5.4)
    meadow(score, 0, 4.2)
    score.add(voices(("D3", "A3", "D4", "F#4"), 2.3, .7, .7, strings(900)), 0, .035, -.2, .5)
    score.add(voices(("G2", "D3", "B3", "D4", "G4"), 2.4, .5, 1.3, strings(950)), 1.75, .035, .2, .5)
    for i, name in enumerate(("D4", "F#4", "A4", "D5")):        # the curtain opens
        score.add(harp(name), .07 * i, .14, -.4 + .2 * i, .4)
    broken(score, .3, .28, ("D3", "A3", "D4", "F#4", "A4", "D5", "G3", "D4", "G4", "B4", "D5", "G5"))
    tune(score, (.3, "A5", 1), (.86, "F#5", .8), (1.14, "G5", .8), (1.42, "A5", .9), (1.98, "D6", 1), (2.54, "B5", .8),
         (2.82, "A5", .85), (3.38, "E5", .5))
    return score.render()


def cien():
    score = Score(5.8)
    # The camera flies up and comes down on the other side.
    score.add(wind(1.7, ((0, 260), (.45, 1500), (.9, 700), (1.35, 1300), (1.7, 300)), .45,
                   ((0, 0), (.4, .8), (.85, .35), (1.3, 1), (1.7, 0))), 0, .34, ((0, .8), (.8, -.7), (1.6, .5)), .3)
    score.add(voices(("D2", "A2", "D3"), 4.3, 1.1, .9, strings(((0, 160), (2.4, 420), (3.6, 900), (4.3, 300)))), .1, .08, 0, .25)
    score.add(voices(("D4", "F4", "G#4"), 3.3, 1., .7, singers("u"), 6, .006, ((0, 0), (1.9, 0), (2.8, 1), (3.3, 1))), .85, .06, -.15, .7)
    score.add(voices(("D5", "D#5"), 2.6, 1.1, .6, singers("u"), 4, .007, ((0, 0), (1.2, 0), (2.2, 1))), 1.4, .016, .4, .9)
    # The melody of the wanderer, but wrong.
    for at, name, loud in ((.55, "A5", .7), (1.15, "F5", .8), (1.5, "G5", .7), (1.85, "G#5", .9)):
        for echo in range(3):
            score.add(musicbox(name, -14 - 9 * echo), at + .31 * echo, .28 * loud * .5 ** echo, (-.4, .5, -.7)[echo], .7)
    # It comes out of the ground and breathes.
    score.add(wind(1.5, ((0, 180), (.8, 520), (1.5, 220)), .6, ((0, 0), (.7, 1), (1.5, 0))), 1., .3, ((0, -.5), (1.5, .5)), .4)
    score.add(wind(2., ((0, 2600), (1, 1700), (2, 3100)), .25, ((0, 0), (.5, .8), (.8, .3), (1.3, 1), (2, 0))), 1.3, .05,
              ((0, .9), (1, -.9), (2, .8)), .6)
    for at in (1.12, 1.72, 2.32):
        score.add(drum(1.5), at, .5, 0, .2).add(drum(1.2), at + .2, .3, 0, .2)
    # The crown shines, falls and is on a head.
    for i, name in enumerate(("A5", "D6", "F6", "A6", "D7")):
        score.add(musicbox(name), 2.05 + .055 * i, .16, .5 - .22 * i, .8)
    score.add(metal(1480, 2.4, .7, .5), 3.05, .34, .05, .8).add(metal(2217, 2., .5), 3.05, .14, -.2, .8)
    score.add(drum(.8), 3.05, .5, 0, .4)
    # Something begins.
    score.add(voices(("D3", "G#3", "D4"), .95, .8, .1, strings(((0, 500), (.95, 2600))), 5, tremble=13), 2.95, .07, 0, .3)
    return score.render()


def krol():
    score = Score(4.6)
    # Three jolts; with each the voice is deeper and the drum larger.
    for at, size, high, low, long in ((0, .8, 330, 235, .2), (.4, 1.1, 230, 160, .24), (.8, 1.5, 158, 98, .32)):
        score.add(drum(size), at, .7 + .15 * size, 0, .35)
        score.add(throat(long, ((0, high), (long, low)), ((0, .3), (long * .4, .9), (long, .1)), 24, .25)
                  * np.sin(np.pi * clock(long) / long) ** .5, at + .02, .42, 0, .35)
        score.add(metal(900 / size, .8, .12), at, .13, .3, .5)
    score.add(wind(1.15, ((0, 300), (1.15, 5200)), .5, ((0, 0), (1.1, 1), (1.15, 0))), 0, .3, ((0, -.8), (1.15, .3)), .2)
    score.add(voices(("D3", "A3", "D4"), 1.17, .7, .03, strings(((0, 700), (1.17, 4200))), 5, slide=((0, 0), (1.17, 12)), tremble=14),
              0, .07, 0, .2)
    # He is here.
    hit = 1.15
    t = clock(1.5)
    score.add(np.sin(2 * np.pi * np.cumsum(34 + 44 * np.exp(-t / .22)) / SR) * np.exp(-t / .5), hit, .6, 0, 0)
    score.add(drum(1.8, 2), hit, 1.1, 0, .35).add(crash(2.4), hit, .5, 0, .4)
    horns = strings(((0, 3200), (.2, 1700), (1.2, 700), (2.4, 500)))
    score.add(voices(("D2", "A2", "D3", "F3", "A3"), 1.45, .02, 1.1, horns, 4, .002), hit, .17, 0, .45)
    score.add(voices(("D4", "F4", "A4", "D5"), 1.5, .05, 1.1, singers("a"), 5, .006), hit, .06, 0, .7)
    score.add(throat(1.05, ((0, 92), (.2, 128), (.6, 112), (1.05, 66)), ((0, .1), (.18, 1), (.65, .9), (1.05, .15)), 31, .5)
              * line(1.05, (0, 0), (.08, 1), (.75, .9), (1.05, 0)), hit + .5, .8, 0, .4)
    # His march, and the melody of the wanderer belongs to him now.
    for i, (name, loud) in enumerate((("D2", 1), ("D2", .7), ("F2", .8), ("E2", .7), ("D2", 1), ("D2", .7), ("G#2", 1))):
        at = 1.75 + .3 * i
        score.add(voices((name, name[:-1] + "3"), .3, .015, .2, strings(1300), 4, .002), at, .12 * loud, -.2, .25)
        score.add(drum(1.1 if loud == 1 else .7, .8), at, .8 * loud ** 2, .15, .3)
    for at, name, long in ((2.35, "A3", .32), (2.65, "F3", .16), (2.8, "G3", .16), (2.95, "A3", .32), (3.25, "A#3", .7)):
        score.add(voices((name, name[:-1] + "4"), long, .03, .1, strings(((0, 1200), (.1, 2800), (long, 1500))), 4, .003), at, .11, .25, .4)
    # The axe goes up.
    score.add(metal(610, 1.2, .5) * line(1.2, (0, 0), (.5, .5), (1.2, .1)), 2.75, .3, .5, .5)
    score.add(wind(1.2, ((0, 350), (1.2, 3800)), .4, ((0, 0), (.6, .3), (1.17, 1), (1.2, 0))), 2.76, .45, ((0, -.5), (1.2, .4)), .15)
    score.add(voices(("D4", "G#4"), 1.2, .9, .03, strings(((0, 900), (1.2, 3800))), 5, slide=((0, 0), (1.2, 7)), tremble=15), 2.76, .06, 0, .2)
    # Nothing of it is left when the axe is down.
    return score.render(1.6) * line(4.6, (0, 1), (3.93, 1), (4.05, .12), (4.6, 0))[:, None]


def koniec():
    score = Score(6.4)
    t = clock(.5)
    score.add(wind(.12, ((0, 900), (.12, 2600)), .5, ((0, 0), (.08, 1), (.12, 0))), 0, .5, 0, .2)
    score.add(drum(1.9, 1.4), .05, 1.2, 0, .5)
    score.add(top(band(noise(.5), 250, 2600) * np.exp(-t / .05)), .05, .7, 0, .5)
    score.add(metal(430, 1.4, .32, .5), .05, .3, .1, .7)
    meadow(score, .7, 5.6)
    score.add(voices(("D3", "A3", "D4", "F#4"), 2.2, .8, .6, strings(900)), .55, .035, -.2, .5)
    score.add(voices(("G2", "D3", "B3", "E4"), 1.3, .4, .5, strings(1000)), 2.35, .035, .2, .5)
    score.add(voices(("D3", "A3", "D4", "F#4", "A4"), 2.9, .5, 1.9, strings(1300)), 3.25, .045, 0, .55)
    broken(score, .65, .28, ("D3", "A3", "D4", "F#4", "A4", "D5", "G3", "D4", "G4", "B4"))
    for i, name in enumerate(("D3", "A3", "D4", "F#4", "A4", "D5", "F#5", "A5")):
        score.add(harp(name, 3), 3.45 + .06 * i, .2, -.5 + .14 * i, .45)
    tune(score, (.65, "A5", .9), (1.21, "F#5", .8), (1.49, "G5", .8), (1.77, "A5", .9), (2.33, "D6", 1), (2.89, "C#6", .8),
         (3.17, "E6", .8), (3.45, "D6", 1), (3.75, "F#6", .5), (4., "A6", .4))
    # He walks away, the staff with every second step.
    for i in range(5):
        score.add(foot(.5), 3. + .3 * i, .2 * .8 ** i, .1 - .05 * i, .3)
        if i % 2 == 0:
            score.add(partials(310, .2, ((1, 1, .03), (2.7, .5, .015))), 3.02 + .3 * i, .12 * .8 ** i, .15, .4)
    return score.render(2.6)


PIECES = {"wedrowiec": wedrowiec, "cien": cien, "krol": krol, "koniec": koniec}


def finish(out):
    """Takes away what nobody hears, rounds the peaks off and fades out."""
    for ear in range(2):
        spec = np.fft.rfft(out[:, ear])
        freq = np.maximum(np.fft.rfftfreq(len(out), 1 / SR), .1)
        out[:, ear] = np.fft.irfft(spec / (1 + (26 / freq) ** 6), len(out))
    out = PEAK * np.tanh(LOUD * out)
    fade = length(.35)
    out[-fade:] *= (np.linspace(1, 0, fade) ** 1.5)[:, None]
    return out


def main(names):
    with open(BOOK, encoding="utf-8") as f:
        book = json.load(f)
    for name in names or PIECES:
        out = finish(PIECES[name]())
        path = os.path.join(ROOT, "audio", "legendy", f"opowiesc_{name}.ogg")
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "2", "-i", "-",
                        "-c:a", "libvorbis", "-q:a", "5", "-map_metadata", "-1", "-bitexact", path],
                       input=(out * 32767).round().astype(np.int16).tobytes(), check=True)
        book[f"legendy.opowiesc.{name}"] = {
            "sounds": [{"name": f"mchosting:legendy/opowiesc_{name}", "pitch": 1.0, "volume": 1.0}]}
        print(name, len(out) / SR, "s, peak", np.abs(out).max().round(2), "rms", np.sqrt((out ** 2).mean()).round(3), os.path.getsize(path))
    with open(BOOK, "w", encoding="utf-8") as f:
        json.dump(book, f, ensure_ascii=False, indent=2)
        f.write("\n")


if __name__ == "__main__":
    main(sys.argv[1:])
