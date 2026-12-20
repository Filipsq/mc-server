"""Sounds of Legends: weapon attacks in five layers, element signatures, shared accents and egg hatching.

Every attack is played by the plugin as up to five layers, each its own small file:

    1 prep      the wind-up (steel drawn back, a string creaking, magic gathering)
    2 motion    the weapon moving through air (whoosh by weight, bow release, staff cast)
    3 contact   the hit itself, by material and weight; its transient sits at 0 ms
    4 element   the signature of the weapon's element
    5 tail      a short, quiet ring-out of the element

Weapon families give layers 1-3, elements give layers 4-5 and the skill / ultimate sounds. Each weapon gets
its own sound events in sounds.json (`legendy.bron.<weapon>.<event>`) that point at these shared files with
the weapon's own pitch, so one weapon can later get unique recordings without touching the plugin. Events
that repeat often hold several files; the client picks one at random.

Everything is synthesised here (filtered noise, sweeps, ringing partials, FM tones, echoes). When a folder
with reference recordings is given, heavily processed cuts of them (re-pitched, band-limited, shortened) are
mixed in quietly under the synthesised body.

All files: mono OGG Vorbis, 44.1 kHz, normalised to the same loudness (loudest 50 ms at -13 dBFS, peaks
kept under -1 dBFS by a soft limiter, never clipped).

    python3 legendy_sfx.py [folder with reference .wav files]     build files and sounds.json
    python3 legendy_sfx.py --measure [folder]                     the same, plus a table of measurements

Files go to audio/legendy/*.ogg (the pack build copies them to assets/mchosting/sounds/legendy); the events
are merged into audio/sounds.json, where everything that is not `legendy.bron.`, `legendy.walka.` or
`legendy.jajko.` is left alone.
"""

import glob
import json
import os
import subprocess
import sys
import wave
import zlib

import numpy as np
import yaml

SR = 44100
ROOT = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(ROOT, "audio", "legendy")
WEAPONS = os.path.join(ROOT, "..", "legendy", "src", "main", "resources", "walka", "bronie.yml")
LOUDNESS = 10 ** (-13 / 20)  # the loudest 50 ms of every file
CEILING = 0.89  # -1 dBFS
rng = np.random.default_rng(7)


# ---------------------------------------------------------------- building blocks

def length(seconds):
    return int(SR * seconds)


def clock(seconds):
    return np.arange(length(seconds)) / SR


def noise(seconds):
    return rng.standard_normal(length(seconds))


def band(x, lo, hi, soft=0.25):
    """Keeps the frequencies between lo and hi; the edges roll off smoothly."""
    spec = np.fft.rfft(x)
    freq = np.fft.rfftfreq(len(x), 1 / SR)
    gain = 1 / (1 + (lo / np.maximum(freq, 1)) ** (2 / soft)) / (1 + (freq / hi) ** (2 / soft))
    return np.fft.irfft(spec * gain, len(x))


def sweep(x, f0, f1, width=0.6, curve=1.0):
    """A band-pass whose centre glides from f0 to f1: the heart of every whoosh."""
    size, hop = 1024, 256
    window = np.hanning(size)
    padded = np.concatenate([np.zeros(size), x, np.zeros(size)])
    out = np.zeros(len(padded))
    freq = np.fft.rfftfreq(size, 1 / SR)
    steps = max(1, (len(padded) - size) // hop)
    for i in range(steps):
        at = i * hop
        t = min(1, max(0, (at - size / 2) / max(1, len(x)))) ** curve
        centre = f0 * (f1 / f0) ** t
        gain = np.exp(-0.5 * (np.log(np.maximum(freq, 1) / centre) / width) ** 2)
        out[at:at + size] += np.fft.irfft(np.fft.rfft(padded[at:at + size] * window) * gain, size) * window
    return out[size:size + len(x)] / 1.5


def shape(n, attack, release, hold=0.0, power=2.0):
    """Envelope: rises in `attack` seconds, holds, then falls in `release` seconds."""
    a, h, r = length(attack), length(hold), length(release)
    env = np.concatenate([np.linspace(0, 1, max(a, 1)) ** 0.7, np.ones(h), np.linspace(1, 0, max(r, 1)) ** power])
    return np.pad(env, (0, max(0, n - len(env))))[:n]


def decay(n, time):
    return np.exp(-np.arange(n) / (SR * time))


def swell(seconds, power=2.0):
    """Envelope of a build-up: grows to its end."""
    return np.linspace(0, 1, length(seconds)) ** power


def tone(freq):
    """A sine whose pitch follows `freq` (an array in Hz)."""
    return np.sin(2 * np.pi * np.cumsum(freq) / SR)


def glide(f0, f1, seconds, time=None):
    """A sine gliding from f0 to f1; with `time` it also dies away."""
    n = length(seconds)
    out = tone(np.geomspace(f0, f1, n))
    return out * decay(n, time) if time else out


def fm(freq, ratio, index, seconds, time):
    """A bell-like FM tone: the modulator fades faster than the carrier, so it starts bright and ends pure."""
    n = length(seconds)
    t = np.arange(n) / SR
    return np.sin(2 * np.pi * freq * t + index * decay(n, time / 2) * np.sin(2 * np.pi * freq * ratio * t)) * decay(n, time)


def ring(seconds, partials, damping):
    """Struck metal or glass: inharmonic partials that die away, the high ones first."""
    t = clock(seconds)
    out = np.zeros(len(t))
    for i, (freq, level) in enumerate(partials):
        out += level * np.sin(2 * np.pi * freq * t + rng.uniform(0, 6)) * np.exp(-t / (damping / (1 + 0.6 * i)))
    return out


def chord(seconds, notes, time):
    n = length(seconds)
    return sum(tone(np.full(n, f)) for f in notes) * decay(n, time) / len(notes)


def click(lo, hi, time, seconds=None):
    """One dry crack: a burst of band-limited noise that dies in `time` seconds."""
    n = length(seconds or time * 7)
    return band(rng.standard_normal(n), lo, hi) * decay(n, time)


def grains(seconds, count, maker, bunch=1.0):
    """Scatters `count` small sounds over `seconds`; bunch > 1 crowds them towards the start."""
    out = np.zeros(length(seconds))
    for k in range(count):
        grain = maker(k)
        at = int(rng.random() ** bunch * max(1, len(out) - len(grain)))
        grain = grain[:len(out) - at]
        out[at:at + len(grain)] += grain * rng.uniform(0.45, 1)
    return out


def flutter(seconds, rate, smooth=0.012):
    """A restless envelope (leaves, flames): random pulses, `rate` per second, smoothed."""
    n = length(seconds)
    pulses = (rng.random(n) < rate / SR) * rng.uniform(0.3, 1, n)
    env = conv(pulses, np.hanning(max(8, length(smooth))))[:n]
    return env / max(1e-9, env.max())


def conv(x, h):
    n = len(x) + len(h) - 1
    size = 1 << (n - 1).bit_length()
    return np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(h, size), size)[:n]


def tail(x, seconds=0.25, amount=0.25):
    """A small room: the sound smeared through a short burst of dying noise."""
    impulse = noise(seconds) * decay(length(seconds), seconds / 4)
    wet = conv(x, impulse)[:len(x) + length(seconds)]
    wet *= amount * np.max(np.abs(x)) / max(1e-9, np.max(np.abs(wet)))
    wet[:len(x)] += x
    return wet


def echo(x, delay, feedback=0.45, taps=3):
    """Repeats that get quieter and duller: the "magic echo"."""
    step = length(delay)
    out = np.zeros(len(x) + step * taps)
    out[:len(x)] += x
    for k in range(1, taps + 1):
        out[step * k:step * k + len(x)] += band(x, 150, 7000 / k) * feedback ** k
    return out


def mix(*parts):
    """Adds layers; a layer may be (sound, start in seconds, level)."""
    placed = []
    for part in parts:
        sound, start, level = part if isinstance(part, tuple) else (part, 0, 1)
        placed.append((sound * level, length(start)))
    out = np.zeros(max(len(s) + at for s, at in placed))
    for s, at in placed:
        out[at:at + len(s)] += s
    return out


def pitched(x, factor):
    """Plays a sound faster and higher (factor > 1) or slower and lower."""
    positions = np.arange(0, len(x) - 1, factor)
    return np.interp(positions, np.arange(len(x)), x)


def cut(x, seconds, fade=0.3):
    """Shortens a sound to `seconds`; the last `fade` part of it dies away."""
    x = np.array(x[:length(seconds)], dtype=float)
    n = int(len(x) * fade)
    if n > 0:
        x[-n:] *= np.linspace(1, 0, n) ** 1.5
    return x


def loudest(x, window=0.05):
    """RMS of the loudest `window` seconds."""
    w = min(len(x), length(window))
    energy = np.cumsum(np.concatenate([[0.0], x * x]))
    return float(np.sqrt(np.max(energy[w:] - energy[:-w]) / w))


def finish(x, level=1.0, fade=0.012):
    """Same loudness for every file, peaks rounded off under the ceiling, clean start and end."""
    x = np.asarray(x, dtype=float)
    x = x - np.mean(x)
    n = min(len(x) // 2, length(fade))
    x[-n:] *= np.linspace(1, 0, n)
    x[:32] *= np.linspace(0, 1, 32)
    gain = LOUDNESS * level / max(1e-9, loudest(x))
    gain = min(gain, 1.7 / max(1e-9, np.max(np.abs(x))))  # a pure click is not pushed into the limiter
    x = x * gain
    knee = 0.6
    over = np.abs(x) > knee
    x[over] = np.sign(x[over]) * (knee + (CEILING - knee) * np.tanh((np.abs(x[over]) - knee) / (CEILING - knee)))
    return x


# ---------------------------------------------------------------- reference recordings

REFS = {}


def load_refs(folder):
    for path in glob.glob(os.path.join(folder, "*.wav")):
        with wave.open(path) as w:
            data = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(float) / 32768
            if w.getnchannels() == 2:
                data = data.reshape(-1, 2).mean(axis=1)
        REFS[os.path.basename(path)] = data


def ref(part, start=None, end=None, lead=0.004):
    """A cut of a reference recording, trimmed so that its onset sits right at the start. None when missing."""
    for name, data in REFS.items():
        if part in name:
            piece = data[length(start or 0):length(end) if end else len(data)]
            level = np.abs(piece)
            loud = np.nonzero(level > 0.06 * level.max())[0]
            if len(loud) == 0:
                return None
            piece = piece[max(0, loud[0] - length(lead)):loud[-1] + length(0.05)]
            return piece / max(1e-9, np.max(np.abs(piece)))
    return None


def grit(synth, recording, level=0.4, pitch=1.0, lo=200, hi=9000, seconds=0.4):
    """The synthesised body with a processed recording underneath: re-pitched, band-limited, cut short and quiet."""
    if recording is None:
        return synth
    under = cut(band(pitched(recording, pitch), lo, hi), seconds, 0.5)
    return mix((synth / max(1e-9, np.max(np.abs(synth))), 0, 1), (under / max(1e-9, np.max(np.abs(under))), 0, level))


# ---------------------------------------------------------------- weapon families: layers 1-3

def whoosh(seconds, f0, f1, peak=0.05, bright=0.5, width=0.55):
    """Air cut by a weapon. `peak` is when it is loudest: about 50 ms, the moment the hit lands."""
    n = length(seconds)
    body = sweep(noise(seconds), f0, f1, width) * shape(n, peak, seconds - peak, power=2.2)
    hiss = band(noise(seconds), 5000, 12000) * shape(n, peak * 0.8, seconds * 0.5, power=3) * bright
    return mix(body, hiss)


def air(seconds, f0, f1, level=1.0):
    """What is left of a swing that met nothing: soft, falling air with no transient at all."""
    n = length(seconds)
    return sweep(noise(seconds), f0, f1, 0.7) * shape(n, 0.05, seconds - 0.05, power=1.6) * level


def steel(freq, time, seconds=None):
    """The thin ring of a blade."""
    return ring(seconds or time * 4, [(freq, 1), (freq * 1.59, 0.7), (freq * 2.47, 0.5), (freq * 3.6, 0.3)], time)


class Family:
    """Layers 1-3 of one kind of weapon. `i` is the variant: every variant is a little different."""

    swings, heavies, hits, heavy_hits, misses = 3, 2, 3, 2, 2


class BladeLight(Family):  # katana, daggers: quick, thin, bright
    def prep(self):
        scrape = sweep(noise(0.3), 3200, 7800, 0.3) * swell(0.3, 1.6)
        return mix((scrape, 0, 0.7), (steel(5200, 0.05, 0.3) * swell(0.3, 1.2), 0, 0.3))

    def swing(self, i):
        body = mix(whoosh(0.2, 2100 + 350 * i, 6200, 0.045, 0.7), (steel(6100 + 500 * i, 0.03), 0.02, 0.12))
        return grit(body, ref("slashes-pack", *[(0.85, 1.35), (1.71, 2.3), (2.77, 3.4)][i]), 0.35, 1.12, 1200, 11000, 0.22)

    def heavy(self, i):
        return mix(whoosh(0.3, 1300, 5200 + 400 * i, 0.07, 0.6), (whoosh(0.2, 2600, 7000, 0.045, 0.6), 0.09, 0.8),
                   (steel(5600, 0.05), 0.07, 0.15))

    def hit(self, i):
        slice_ = click(2800, 11000, 0.007)
        body = mix((slice_, 0, 1), (steel(2500 + 260 * i, 0.045), 0, 0.45), (glide(210, 90, 0.09, 0.022), 0, 0.6))
        return grit(body, ref("metallic-impact", 0.02), 0.25, 1.25, 900, 10000, 0.16)

    def heavy_hit(self, i):
        return mix((click(2200, 10000, 0.01), 0, 1), (steel(2100 + 200 * i, 0.08), 0, 0.5),
                   (glide(180, 65, 0.14, 0.035), 0, 0.9), (click(3000, 12000, 0.006), 0.045, 0.6))

    def miss(self, i):
        return air(0.26, 3800 - 400 * i, 1500)

    def equip(self):
        scrape = sweep(noise(0.3), 2800, 7500, 0.3) * shape(length(0.3), 0.18, 0.12)
        return mix((scrape, 0, 0.6), (steel(3600, 0.11), 0.26, 0.5))


class Blade(Family):  # sword: fuller, a clear clang
    def prep(self):
        scrape = sweep(noise(0.3), 1800, 5200, 0.35) * swell(0.3, 1.6)
        return mix((scrape, 0, 0.7), (steel(3300, 0.06, 0.3) * swell(0.3, 1.2), 0, 0.3))

    def swing(self, i):
        body = mix(whoosh(0.27, 1250 + 220 * i, 4300, 0.055, 0.5), (steel(3900 + 300 * i, 0.035), 0.03, 0.1))
        return grit(body, ref("slashes-pack", *[(4.42, 5.2), (7.26, 8.1), (9.08, 9.9)][i]), 0.35, 1.0, 600, 9000, 0.28)

    def heavy(self, i):
        return mix(whoosh(0.36, 700, 3400 + 300 * i, 0.08, 0.4), (glide(150, 80, 0.3) * shape(length(0.3), 0.07, 0.23), 0, 0.35),
                   (steel(3300, 0.06), 0.06, 0.12))

    def hit(self, i):
        body = mix((click(1600, 9000, 0.008), 0, 1), (glide(190, 70, 0.12, 0.03), 0, 0.8),
                   (steel(1750 + 230 * i, 0.07), 0, 0.5))
        return grit(body, ref("designed-impact" if i == 0 else "metallic-impact", 0.02), 0.3, 1.0, 400, 9000, 0.25)

    def heavy_hit(self, i):
        return mix((click(1200, 8000, 0.012), 0, 1), (glide(160, 52, 0.2, 0.05), 0, 1), (steel(1500 + 180 * i, 0.11), 0, 0.55),
                   (click(500, 4000, 0.02), 0.01, 0.5))

    def miss(self, i):
        return air(0.3, 2600 - 300 * i, 900)

    def equip(self):
        scrape = sweep(noise(0.35), 2200, 6500, 0.3) * shape(length(0.35), 0.2, 0.15)
        return mix((scrape, 0, 0.6), (steel(2900, 0.13), 0.3, 0.5))


class BladeHeavy(Family):  # greatsword, scythe: slow, low, a chop with weight
    def prep(self):
        groan = glide(70, 130, 0.3) * swell(0.3, 1.5)
        return mix((sweep(noise(0.3), 500, 2200, 0.5) * swell(0.3, 1.8), 0, 0.8), (groan, 0, 0.5))

    def swing(self, i):
        low = glide(125 + 10 * i, 58, 0.3) * shape(length(0.3), 0.05, 0.25)
        body = mix(whoosh(0.38, 480 + 80 * i, 2500, 0.055, 0.25), (low, 0, 0.5))
        return grit(body, ref("slashes-pack", *[(10.31, 11.3), (11.81, 12.9), (13.42, 14.6)][i]), 0.3, 0.8, 250, 6000, 0.36)

    def heavy(self, i):
        low = glide(105, 44, 0.42) * shape(length(0.42), 0.09, 0.33)
        return mix(whoosh(0.46, 300, 1900 + 200 * i, 0.1, 0.15), (low, 0, 0.7))

    def hit(self, i):
        return mix((click(700, 6000, 0.014), 0, 1), (glide(135, 46, 0.2, 0.05), 0, 1),
                   (ring(0.3, [(880 + 90 * i, 1), (1420, 0.7), (2250, 0.4)], 0.09), 0, 0.35), (click(250, 2600, 0.03), 0.008, 0.6))

    def heavy_hit(self, i):
        return mix((click(500, 5000, 0.02), 0, 1), (glide(115, 36, 0.32, 0.08), 0, 1.1),
                   (ring(0.4, [(760 + 70 * i, 1), (1230, 0.7), (1980, 0.4)], 0.13), 0, 0.35), (click(200, 2000, 0.045), 0.012, 0.7))

    def miss(self, i):
        return air(0.36, 1500 - 200 * i, 450)

    def equip(self):
        scrape = sweep(noise(0.4), 1200, 4500, 0.35) * shape(length(0.4), 0.24, 0.16)
        return mix((scrape, 0, 0.6), (ring(0.5, [(1400, 1), (2260, 0.6), (3500, 0.4)], 0.16), 0.33, 0.5),
                   (glide(120, 70, 0.15, 0.05), 0.33, 0.5))


class Blunt(Family):  # hammer: no edge at all, air pushed aside and a stone-breaking thud
    def prep(self):
        rumble = band(noise(0.32), 40, 260) * swell(0.32, 1.6)
        return mix((rumble, 0, 1), (glide(48, 95, 0.32) * swell(0.32, 1.4), 0, 0.8))

    def swing(self, i):
        low = glide(92 + 9 * i, 44, 0.4) * shape(length(0.4), 0.05, 0.35)
        return mix(whoosh(0.42, 280, 1400 + 180 * i, 0.055, 0.1, 0.7), (low, 0, 0.75))

    def heavy(self, i):
        low = glide(84, 34, 0.5) * shape(length(0.5), 0.12, 0.38)
        return mix(whoosh(0.52, 200, 1100 + 150 * i, 0.13, 0.05, 0.8), (low, 0, 0.9))

    def hit(self, i):
        thud = glide(118 - 9 * i, 38, 0.26, 0.065)
        crunch = click(180, 2400, 0.028)
        knock = ring(0.16, [(176 + 12 * i, 1), (312, 0.6), (520, 0.3)], 0.04)
        return grit(mix((thud, 0, 1), (crunch, 0, 0.7), (knock, 0, 0.45)), ref("punch", 0), 0.3, 0.7, 60, 3000, 0.25)

    def heavy_hit(self, i):
        thud = glide(104 - 8 * i, 30, 0.42, 0.11)
        rubble = grains(0.4, 14, lambda k: click(200, 2600, 0.006), 2.0)
        return mix((thud, 0, 1.1), (click(120, 1800, 0.045), 0, 0.8), (rubble, 0.03, 0.45),
                   (ring(0.2, [(150, 1), (268, 0.6)], 0.06), 0, 0.5))

    def miss(self, i):
        return mix(air(0.4, 900 - 120 * i, 260), (glide(70, 42, 0.3) * shape(length(0.3), 0.05, 0.25), 0, 0.35))

    def equip(self):
        knock = glide(300, 120, 0.1, 0.025)
        return mix((knock, 0, 1), (glide(110, 55, 0.2, 0.06), 0.02, 0.8), (whoosh(0.3, 400, 1500, 0.12, 0.1), 0.02, 0.35))


class Pierce(Family):  # spear, trident: a narrow, fast hiss and a dry stab
    def prep(self):
        return mix((sweep(noise(0.28), 2400, 6800, 0.25) * swell(0.28, 2.2), 0, 0.8),
                   (glide(900, 1500, 0.28) * swell(0.28, 2.0), 0, 0.12))

    def swing(self, i):
        body = whoosh(0.18, 2700 + 250 * i, 7200 - 400 * i, 0.04, 0.8, 0.32)
        return grit(body, ref("sword-slash-476148", 0, 0.6) if i == 0 else None, 0.25, 1.3, 1500, 11000, 0.2)

    def heavy(self, i):
        return mix(whoosh(0.26, 1600, 6500 + 300 * i, 0.06, 0.7, 0.35), (glide(180, 95, 0.2) * shape(length(0.2), 0.05, 0.15), 0, 0.3))

    def hit(self, i):
        return mix((click(2600, 10000, 0.009), 0, 1), (glide(270, 92, 0.1, 0.024), 0, 0.75),
                   (ring(0.18, [(2700 + 320 * i, 1), (5300, 0.5)], 0.035), 0, 0.22))

    def heavy_hit(self, i):
        return mix((click(2000, 9000, 0.012), 0, 1), (glide(230, 70, 0.16, 0.04), 0, 0.95),
                   (ring(0.25, [(2300 + 250 * i, 1), (4600, 0.5)], 0.06), 0, 0.3), (click(700, 5000, 0.02), 0.012, 0.5))

    def miss(self, i):
        return air(0.22, 5200 - 500 * i, 2200, 0.9)

    def equip(self):
        knock = glide(380, 170, 0.07, 0.018)
        return mix((knock, 0, 0.8), (whoosh(0.22, 1800, 6000, 0.08, 0.5, 0.3), 0.03, 0.6), (steel(4100, 0.07), 0.2, 0.3))


def string(freq, seconds, time):
    """A plucked bowstring: a damped tone with a few harmonics and a slight wobble."""
    n = length(seconds)
    wobble = 1 + 0.02 * np.sin(np.arange(n) / 30)
    return sum(tone(np.full(n, freq * h) * wobble) / h for h in (1, 2, 3, 5)) * decay(n, time)


def creak(seconds, f0, f1):
    """Wood and string under growing tension: stick-slip ticks that come faster and faster."""
    n = length(seconds)
    phase = np.cumsum(np.geomspace(f0, f1, n)) / SR
    ticks = (np.diff(np.floor(phase), prepend=0) > 0).astype(float)
    return band(conv(ticks, click(500, 3500, 0.003))[:n], 300, 4000) * swell(seconds, 1.2)


class Bow(Family):  # bow: a creaking draw, a twang, an arrow's whistle, a wooden thunk
    def prep(self):
        return mix((creak(0.3, 26, 70), 0, 1), (glide(140, 215, 0.3) * swell(0.3, 2.0), 0, 0.25))

    def swing(self, i):
        snap = click(2000, 9000, 0.006)
        return mix((string(188 + 22 * i, 0.3, 0.05), 0, 0.6), (snap, 0, 0.8), (whoosh(0.26, 3000, 7200, 0.03, 0.7, 0.35), 0.01, 0.7))

    def heavy(self, i):
        snap = click(1500, 8000, 0.008)
        return mix((string(150 + 14 * i, 0.4, 0.08), 0, 0.8), (snap, 0, 0.9), (whoosh(0.36, 2200, 7800, 0.04, 0.8, 0.35), 0.01, 0.8),
                   (glide(120, 60, 0.15, 0.04), 0, 0.5))

    def hit(self, i):
        return mix((glide(330 + 28 * i, 112, 0.1, 0.022), 0, 1), (click(1500, 7000, 0.007), 0, 0.8),
                   (ring(0.12, [(640 + 50 * i, 1), (1130, 0.5)], 0.02), 0, 0.3))

    def heavy_hit(self, i):
        return mix((glide(280 + 22 * i, 80, 0.16, 0.04), 0, 1), (click(1100, 6500, 0.01), 0, 0.9),
                   (ring(0.16, [(520, 1), (940, 0.5)], 0.035), 0, 0.35), (click(2500, 9000, 0.005), 0.03, 0.4))

    def miss(self, i):
        return air(0.3, 6200 - 600 * i, 3000, 0.8)

    def equip(self):
        knock = glide(420, 180, 0.08, 0.02)
        return mix((knock, 0, 1), (string(210, 0.2, 0.04), 0.1, 0.5), (creak(0.18, 30, 50), 0.02, 0.4))


class Crossbow(Family):  # crossbow: a ratchet, a hard mechanical clack, a heavier bolt
    def ratchet(self, count, seconds):
        tick = ring(0.03, [(1900, 1), (3300, 0.6)], 0.004) + click(1500, 7000, 0.003, 0.03)
        return mix(*[(tick, seconds * (k / count) ** 0.8, 0.6 + 0.4 * k / count) for k in range(count)])

    def prep(self):
        return mix((self.ratchet(4, 0.27), 0, 1), (creak(0.3, 20, 45), 0, 0.4))

    def clack(self, i):
        return ring(0.08, [(900 + 70 * i, 1), (2300, 0.6), (3700, 0.4)], 0.012) + click(800, 5000, 0.008, 0.08)

    def swing(self, i):
        return mix((self.clack(i), 0, 0.9), (string(132 + 14 * i, 0.22, 0.03), 0.008, 0.5),
                   (whoosh(0.24, 2400, 6000, 0.03, 0.6, 0.35), 0.012, 0.6))

    def heavy(self, i):
        return mix((self.clack(i), 0, 1), (glide(140, 60, 0.18, 0.045), 0, 0.7), (string(110, 0.3, 0.05), 0.008, 0.5),
                   (whoosh(0.32, 1800, 6500, 0.035, 0.7, 0.35), 0.012, 0.7))

    def hit(self, i):
        return mix((glide(250 + 24 * i, 84, 0.12, 0.028), 0, 1), (click(1100, 6000, 0.008), 0, 0.85),
                   (ring(0.1, [(470 + 40 * i, 1), (1500, 0.4)], 0.018), 0, 0.35))

    def heavy_hit(self, i):
        return mix((glide(210 + 20 * i, 62, 0.2, 0.05), 0, 1), (click(800, 5500, 0.012), 0, 0.9),
                   (ring(0.14, [(400, 1), (1300, 0.4)], 0.03), 0, 0.4))

    def miss(self, i):
        return air(0.28, 4600 - 500 * i, 2200, 0.8)

    def equip(self):
        return mix((self.ratchet(3, 0.2), 0, 1), (glide(300, 140, 0.08, 0.02), 0.24, 0.8))


class Magic(Family):  # staff, tome: no steel and no weight, the cast itself is the "swing"
    def prep(self):
        n = length(0.3)
        rise = tone(np.geomspace(330, 880, n) * (1 + 0.03 * np.sin(2 * np.pi * 17 * np.arange(n) / SR))) * swell(0.3, 1.8)
        return mix((rise, 0, 0.7), (band(noise(0.3), 5000, 12000) * swell(0.3, 2.2), 0, 0.3))

    def swing(self, i):
        n = length(0.3)
        blip = tone(np.geomspace(520 + 90 * i, 1400 + 120 * i, n)) * shape(n, 0.03, 0.27, power=2.5)
        return mix((blip, 0, 0.45), (whoosh(0.3, 1500, 5000, 0.05, 0.6), 0, 0.6), (fm(1760 + 220 * i, 2.01, 2.5, 0.2, 0.05), 0.02, 0.2))

    def heavy(self, i):
        n = length(0.42)
        blip = tone(np.geomspace(300 + 40 * i, 1250, n)) * shape(n, 0.06, 0.36, power=2.2)
        return mix((blip, 0, 0.5), (whoosh(0.42, 900, 4600, 0.08, 0.5), 0, 0.7), (glide(140, 70, 0.3) * shape(length(0.3), 0.08, 0.22), 0, 0.35),
                   (fm(1320, 2.01, 3, 0.25, 0.07), 0.05, 0.2))

    def hit(self, i):
        pop = glide(900 + 200 * i, 180, 0.18, 0.04)
        sparkle = band(noise(0.22), 4000, 12000) * decay(length(0.22), 0.05)
        body = mix((pop, 0, 1), (sparkle, 0, 0.5), (fm(1175 + 130 * i, 3.01, 2, 0.2, 0.05), 0, 0.3))
        return grit(body, ref("spell-impact", 0, 0.9) if i == 0 else None, 0.25, 1.2, 300, 9000, 0.25)

    def heavy_hit(self, i):
        pop = glide(700 + 150 * i, 110, 0.26, 0.06)
        sparkle = band(noise(0.3), 3500, 12000) * decay(length(0.3), 0.07)
        return mix((pop, 0, 1), (sparkle, 0, 0.55), (glide(150, 55, 0.2, 0.05), 0, 0.7), (fm(880, 3.01, 3, 0.3, 0.08), 0, 0.3))

    def miss(self, i):
        fizz = band(noise(0.3), 4500, 12000) * shape(length(0.3), 0.04, 0.26, power=1.8)
        return mix((fizz, 0, 0.8), (glide(1300 - 150 * i, 700, 0.25) * shape(length(0.25), 0.03, 0.22), 0, 0.2))

    def equip(self):
        chime = sum(fm(f, 2.0, 1.2, 0.55, 0.16) for f in (660, 990, 1320)) / 3
        return mix((chime, 0, 0.7), (band(noise(0.45), 5000, 12000) * shape(length(0.45), 0.18, 0.27), 0, 0.25))


class Fist(Family):  # gauntlets: the shortest swing and a padded smack
    def prep(self):
        return mix((sweep(noise(0.25), 500, 1800, 0.5) * swell(0.25, 2.0), 0, 0.8), (glide(90, 150, 0.25) * swell(0.25, 1.6), 0, 0.5))

    def swing(self, i):
        return whoosh(0.15, 700 + 150 * i, 2600, 0.035, 0.25)

    def heavy(self, i):
        return mix(whoosh(0.24, 450, 2200 + 200 * i, 0.06, 0.2), (glide(130, 60, 0.2) * shape(length(0.2), 0.05, 0.15), 0, 0.5))

    def hit(self, i):
        smack = click(600, 5000, 0.011)
        thud = glide(172 + 20 * i, 60, 0.14, 0.035)
        return grit(mix((smack, 0, 1), (thud, 0, 0.9)), ref("punch", 0), 0.35, 1.0 + 0.1 * i, 100, 5000, 0.18)

    def heavy_hit(self, i):
        smack = click(450, 4500, 0.016)
        thud = glide(150 + 14 * i, 46, 0.22, 0.06)
        return grit(mix((smack, 0, 1), (thud, 0, 1.1), (click(1500, 8000, 0.005), 0, 0.4)), ref("punch", 0), 0.35, 0.85, 80, 4500, 0.25)

    def miss(self, i):
        return air(0.2, 1800 - 200 * i, 700)

    def equip(self):
        slap = click(500, 4500, 0.012)
        return mix((slap, 0, 1), (glide(200, 90, 0.1, 0.03), 0, 0.7), (slap, 0.13, 0.7), (glide(180, 80, 0.1, 0.03), 0.13, 0.5))


FAMILIES = {
    "blade_light": BladeLight(), "blade": Blade(), "blade_heavy": BladeHeavy(), "blunt": Blunt(), "pierce": Pierce(),
    "bow": Bow(), "xbow": Crossbow(), "magic": Magic(), "fist": Fist(),
}
KINDS = {  # weapon kind -> sound family and whether its critical accent is the heavy one
    "katana": ("blade_light", False), "daggers": ("blade_light", False), "sword": ("blade", False),
    "greatsword": ("blade_heavy", True), "scythe": ("blade_heavy", True), "hammer": ("blunt", True),
    "spear": ("pierce", False), "trident": ("pierce", False), "bow": ("bow", False), "crossbow": ("xbow", False),
    "staff": ("magic", False), "tome": ("magic", False), "gauntlets": ("fist", False),
}


# ---------------------------------------------------------------- elements: layers 4-5, skills and ultimates

class Element:
    """One element: `cast` (a skill, with a short build-up), `big` (the ultimate), `sig` (the signature on a hit,
    transient at 0 ms) and `tail` (a quiet ring-out)."""

    casts, sigs, tails = 2, 3, 2


class Wind(Element):  # a gust and a thin whistle
    def cast(self, i):
        gust = sweep(noise(0.75), 400, 3600 + 400 * i, 0.7, 0.6) * shape(length(0.75), 0.2, 0.55)
        whistle = tone(np.geomspace(900, 2100 + 300 * i, length(0.5))) * shape(length(0.5), 0.2, 0.3) * 0.12
        return grit(mix(gust, (whistle, 0.05, 1)), ref("wind-magic", 0.15, 1.3), 0.3, 1.15, 300, 8000, 0.7)

    def big(self):
        spin = sweep(noise(1.35), 250, 3000, 0.8) * shape(length(1.35), 0.45, 0.9) * (0.7 + 0.3 * np.sin(2 * np.pi * 7 * clock(1.35)))
        return mix(spin, (sweep(noise(1.2), 2000, 6500, 0.4) * shape(length(1.2), 0.5, 0.7), 0, 0.3), (glide(90, 45, 0.5, 0.15), 0.4, 0.5))

    def sig(self, i):
        return mix((sweep(noise(0.3), 3400 + 400 * i, 900, 0.6) * decay(length(0.3), 0.08), 0, 1),
                   (tone(np.geomspace(2400, 1300, length(0.2))) * decay(length(0.2), 0.06), 0, 0.1))

    def tail(self, i):
        return band(noise(0.7), 300, 1500 + 300 * i) * shape(length(0.7), 0.15, 0.55) * (0.7 + 0.3 * flutter(0.7, 14, 0.05))


def crackle(seconds, rate, lo=300, hi=4500):
    """Burning wood: irregular dry pops."""
    return grains(seconds, int(seconds * rate), lambda k: click(lo, hi, rng.uniform(0.002, 0.006)))


class Fire(Element):  # magma: a heavy bass hit, crumbling rock, crackling fire
    def cast(self, i):
        roar = sweep(noise(0.8), 200, 1800 + 200 * i, 0.9, 0.5) * shape(length(0.8), 0.14, 0.66) * (0.6 + 0.4 * flutter(0.8, 40))
        body = mix(roar, (crackle(0.7, 45) * shape(length(0.7), 0.1, 0.6), 0.05, 0.45), (glide(120, 48, 0.4, 0.1), 0.12, 0.7))
        return grit(body, ref("fire-magic-5", 0.1, 1.2), 0.3, 0.9, 150, 7000, 0.7)

    def big(self):
        boom = glide(110, 32, 0.9, 0.22)
        rock = grains(0.9, 26, lambda k: click(150, 2500, rng.uniform(0.004, 0.012)), 1.8)
        roar = sweep(noise(1.3), 150, 2500, 1.0) * shape(length(1.3), 0.08, 1.2) * (0.6 + 0.4 * flutter(1.3, 40))
        body = mix((boom, 0, 1), (roar, 0, 0.8), (rock, 0.04, 0.5), (crackle(1.0, 50) * shape(length(1.0), 0.05, 0.95), 0.2, 0.35))
        return grit(body, ref("fire-magic-3", 0.15, 1.6), 0.25, 0.85, 100, 6000, 1.2)

    def sig(self, i):
        bass = glide(150 - 12 * i, 46, 0.34, 0.085)
        rock = grains(0.3, 9, lambda k: click(200, 2600, 0.007), 2.0)
        return mix((bass, 0, 1), (band(noise(0.35), 700, 7000) * decay(length(0.35), 0.08) * (0.5 + 0.5 * flutter(0.35, 60)), 0, 0.9),
                   (rock, 0.02, 0.45), (crackle(0.32, 70, 800, 8000), 0.02, 0.7))

    def tail(self, i):
        embers = crackle(0.8, 28 + 8 * i) * shape(length(0.8), 0.02, 0.78, power=1.5)
        return mix((embers, 0, 1), (band(noise(0.8), 150, 900) * shape(length(0.8), 0.1, 0.7) * 0.5, 0, 1))


class Ice(Element):  # a high crystal tone, cracking ice, a short gust
    GLASS = [(2100, 1), (3350, 0.8), (4700, 0.6), (6900, 0.5), (9100, 0.3)]

    def tinkle(self, seconds, count):
        return grains(seconds, count, lambda k: ring(0.16, [(rng.uniform(2500, 8000), 1), (rng.uniform(5000, 11000), 0.5)], 0.028))

    def cracks(self, seconds, count):
        return grains(seconds, count, lambda k: click(2000, 12000, rng.uniform(0.002, 0.005)), 2.2)

    def cast(self, i):
        gust = sweep(noise(0.55), 6200, 2400 + 300 * i, 0.4) * shape(length(0.55), 0.1, 0.45)
        return mix((gust, 0, 0.6), (self.tinkle(0.6, 7), 0.06, 0.6), (fm(2093 + 370 * i, 2.76, 1.5, 0.5, 0.14), 0.1, 0.35),
                   (self.cracks(0.25, 5), 0.12, 0.5))

    def big(self):
        return mix((click(2000, 12000, 0.006), 0, 1), (ring(1.1, self.GLASS, 0.28), 0, 0.7), (self.tinkle(0.8, 12), 0.08, 0.7),
                   (self.cracks(0.5, 12), 0.02, 0.7), (glide(140, 50, 0.5, 0.12), 0, 0.8),
                   (sweep(noise(0.6), 7000, 2000, 0.4) * shape(length(0.6), 0.05, 0.55), 0.03, 0.4))

    def sig(self, i):
        glass = [(f * (1 + 0.07 * i), a) for f, a in self.GLASS]
        return mix((click(2200, 12000, 0.006), 0, 1), (ring(0.38, glass, 0.075), 0, 0.6), (self.cracks(0.16, 5), 0.01, 0.6),
                   (sweep(noise(0.22), 6500, 2600, 0.4) * decay(length(0.22), 0.06), 0, 0.3))

    def tail(self, i):
        return mix((self.tinkle(0.7, 6 + 2 * i) * shape(length(0.7), 0.01, 0.69, power=1.4), 0, 1),
                   (ring(0.7, [(1800 + 250 * i, 1), (2700, 0.6)], 0.25), 0, 0.25))


class Storm(Element):  # electric crackle, a short discharge, far thunder
    def zap(self, seconds, base):
        n = length(seconds)
        buzz = np.sign(tone(np.full(n, base) * (1 + 0.3 * rng.standard_normal(n).cumsum() / 200)))
        return band(buzz * (0.5 + 0.5 * rng.random(n)), 400, 9000) * shape(n, 0.005, seconds, power=1.5)

    def sparks(self, seconds, count):
        return grains(seconds, count, lambda k: click(1500, 14000, rng.uniform(0.001, 0.004)), 1.6)

    def thunder(self, seconds):
        return band(noise(seconds), 30, 220) * shape(length(seconds), 0.06, seconds - 0.06, power=1.6) * (0.6 + 0.4 * flutter(seconds, 9, 0.08))

    def cast(self, i):
        hum = self.zap(0.25, 60 + 10 * i) * swell(0.25, 1.5)
        return mix((hum, 0, 0.5), (click(1500, 14000, 0.004), 0.22, 1), (self.zap(0.35, 110 + 20 * i), 0.22, 0.8),
                   (self.sparks(0.4, 10), 0.22, 0.6), (self.thunder(0.6), 0.3, 0.5))

    def big(self):
        return mix((click(1500, 14000, 0.005), 0, 1), (self.zap(0.55, 70), 0, 0.8), (self.thunder(1.3), 0.04, 1.0),
                   (click(1500, 14000, 0.004), 0.13, 0.6), (self.sparks(0.7, 22), 0.02, 0.6), (glide(90, 34, 0.6, 0.16), 0, 0.7))

    def sig(self, i):
        return mix((click(1500, 14000, 0.004), 0, 1), (self.zap(0.16, 140 + 25 * i), 0, 0.7), (self.sparks(0.2, 6), 0.01, 0.6),
                   (self.thunder(0.35), 0.03, 0.35))

    def tail(self, i):
        return mix((self.thunder(0.9), 0, 1), (self.sparks(0.5, 4 + 2 * i) * 0.5, 0.05, 0.4))


class Dark(Element):  # a low drone, an inward breath, a drop into nothing
    def body(self, seconds, f):
        n = length(seconds)
        drone = (tone(np.geomspace(f, f * 0.63, n)) + 0.6 * tone(np.geomspace(f * 1.5, f * 0.93, n))) * shape(n, 0.1, seconds - 0.1)
        breath = sweep(noise(seconds), 1800, 300, 0.6) * shape(n, 0.2, seconds - 0.2)
        return mix(drone, (breath, 0, 0.6))

    def cast(self, i):
        suck = (sweep(noise(0.3), 300, 2400, 0.5) * swell(0.3, 2.5))
        body = mix((suck, 0, 0.6), (self.body(0.7, 95 + 12 * i), 0.2, 1))
        return grit(body, ref("dark-magic", 0.03, 1.2), 0.3, 0.8, 80, 5000, 0.8)

    def big(self):
        return mix((self.body(1.3, 62), 0, 1), (glide(70, 27, 1.2, 0.33), 0, 1), (sweep(noise(0.5), 300, 3000, 0.5) * swell(0.5, 2.5), 0, 0.4),
                   (echo(fm(196, 1.41, 3, 0.3, 0.09), 0.16, 0.5, 3), 0.5, 0.25))

    def sig(self, i):
        return mix((glide(225 - 20 * i, 58, 0.3, 0.07), 0, 1), (sweep(noise(0.3), 2600, 500, 0.5) * decay(length(0.3), 0.08), 0, 0.6),
                   (fm(147 + 10 * i, 1.41, 2, 0.25, 0.07), 0, 0.35))

    def tail(self, i):
        return mix((band(noise(0.8), 60, 400 + 80 * i) * shape(length(0.8), 0.12, 0.68), 0, 1),
                   (sweep(noise(0.6), 1500, 250, 0.5) * shape(length(0.6), 0.2, 0.4), 0.05, 0.4))


class Earth(Element):  # stone: a thump, a grinding push, falling rubble
    def rubble(self, seconds, count):
        return grains(seconds, count, lambda k: click(150, 2500, rng.uniform(0.004, 0.012)), 1.7)

    def cast(self, i):
        grind = band(noise(0.7), 60, 520 + 60 * i) * shape(length(0.7), 0.16, 0.5) * (0.6 + 0.4 * flutter(0.7, 30))
        return mix((grind, 0, 0.9), (self.rubble(0.6, 16), 0.08, 0.6), (glide(88, 34, 0.4, 0.1), 0.15, 0.8))

    def big(self):
        thump = glide(85, 30, 0.7, 0.16)
        return mix((thump, 0, 1), (pitched(thump, 0.7), 0.09, 0.7), (self.rubble(1.0, 34), 0, 0.8),
                   (band(noise(1.25), 40, 300) * shape(length(1.25), 0.05, 1.2), 0, 0.9))

    def sig(self, i):
        return mix((glide(96 - 8 * i, 31, 0.34, 0.08), 0, 1), (self.rubble(0.32, 9), 0, 0.7), (click(150, 1800, 0.03), 0, 0.6))

    def tail(self, i):
        return mix((self.rubble(0.75, 9 + 3 * i) * shape(length(0.75), 0.01, 0.74, power=1.3), 0, 1),
                   (band(noise(0.75), 40, 220) * shape(length(0.75), 0.1, 0.65), 0, 0.6))


class Light(Element):  # a bright chord and glitter
    def cast(self, i):
        notes = (880, 1108.7, 1318.5, 1760) if i == 0 else (987.8, 1244.5, 1480, 1975.5)
        rise = sweep(noise(0.25), 2500, 9000, 0.4) * swell(0.25, 2.0)
        return mix((rise, 0, 0.4), (chord(0.6, notes, 0.2), 0.18, 0.8),
                   (band(noise(0.6), 6000, 14000) * shape(length(0.6), 0.05, 0.55) * 0.35, 0.18, 1))

    def big(self):
        shimmer = band(noise(1.2), 6000, 14000) * shape(length(1.2), 0.3, 0.8) * 0.35
        return mix((chord(1.35, (440, 554.4, 659.3, 880, 1318.5), 0.5), 0, 0.9), (shimmer, 0, 1),
                   (sweep(noise(0.9), 800, 9000, 0.5) * shape(length(0.9), 0.55, 0.3), 0, 0.5), (glide(110, 55, 0.4, 0.1), 0, 0.4))

    def sig(self, i):
        notes = [(1318.5, 1760, 2217.5), (1480, 1975.5, 2489), (1174.7, 1568, 1975.5)][i]
        return mix((chord(0.38, notes, 0.085), 0, 0.8), (click(3000, 12000, 0.018), 0, 0.6))

    def tail(self, i):
        return mix((band(noise(0.7), 6000, 14000) * shape(length(0.7), 0.05, 0.65) * (0.5 + 0.5 * flutter(0.7, 30)), 0, 0.7),
                   (chord(0.7, (880 * (1 + 0.12 * i), 1320 * (1 + 0.12 * i)), 0.3), 0, 0.5))


class Cosmos(Element):  # astral: a rising tone, a cut through space, a magic echo
    def stars(self, seconds, count):
        return grains(seconds, count, lambda k: fm(rng.uniform(1800, 5200), 1.5, 1, 0.08, 0.02))

    def rip(self, seconds):
        """Space torn open: a fast falling sweep with a hollow, comb-filtered middle."""
        x = sweep(noise(seconds), 7000, 250, 0.45, 0.7) * shape(length(seconds), 0.01, seconds - 0.01, power=1.6)
        return x + 0.7 * np.concatenate([np.zeros(length(0.0021)), x])[:len(x)]

    def cast(self, i):
        n = length(0.45)
        rise = sum(tone(np.geomspace(f, f * 1.5, n)) for f in (220 + 20 * i, 331, 441.5)) / 3 * swell(0.45, 1.6)
        return mix((rise, 0, 0.8), (self.rip(0.3), 0.42, 0.9), (echo(self.stars(0.3, 6), 0.11, 0.5, 3), 0.42, 0.45))

    def big(self):
        n = length(0.75)
        rise = sum(tone(np.geomspace(f, f * 2, n)) for f in (110, 165.5, 220.7)) / 3 * swell(0.75, 1.8)
        return mix((rise, 0, 0.9), (self.rip(0.5), 0.72, 1), (glide(62, 26, 0.7, 0.2), 0.72, 1),
                   (echo(self.stars(0.3, 8), 0.14, 0.55, 3), 0.74, 0.45))

    def sig(self, i):
        return mix((self.rip(0.24), 0, 1), (glide(700 + 90 * i, 120, 0.28, 0.065), 0, 0.7), (echo(self.stars(0.12, 3), 0.09, 0.5, 2), 0.01, 0.45))

    def tail(self, i):
        n = length(0.5)
        pad = sum(tone(np.geomspace(f, f * 1.2, n)) for f in (331 + 30 * i, 441.5)) / 2 * shape(n, 0.1, 0.4)
        return mix((echo(self.stars(0.3, 5), 0.13, 0.6, 3), 0, 1), (pad, 0, 0.35))


class Arcane(Element):  # wobbling magic and a bell chord
    def wobble(self, seconds, f0, f1):
        n = length(seconds)
        return tone(np.geomspace(f0, f1, n) * (1 + 0.06 * np.sin(2 * np.pi * 22 * np.arange(n) / SR))) * shape(n, 0.06, seconds - 0.06)

    def cast(self, i):
        body = mix((self.wobble(0.65, 400 + 50 * i, 1250 + 100 * i), 0, 0.7), (band(noise(0.65), 4000, 12000) * shape(length(0.65), 0.2, 0.4), 0, 0.3),
                   (fm(932, 2.0, 2.5, 0.35, 0.1), 0.3, 0.3))
        return grit(body, ref("sfx-magic", 0, 1.1), 0.25, 1.1, 300, 9000, 0.6)

    def big(self):
        bells = sum(fm(f, 2.0, 2, 1.1, 0.4) for f in (311, 466, 622, 932)) / 4
        return mix((self.wobble(0.9, 200, 640), 0, 0.9), (bells, 0.25, 0.8), (glide(90, 40, 0.8, 0.22), 0.25, 0.9))

    def sig(self, i):
        return mix((glide(1100 + 150 * i, 220, 0.18, 0.04), 0, 1), (band(noise(0.22), 4000, 12000) * decay(length(0.22), 0.05), 0, 0.5),
                   (fm(622 * (1 + 0.12 * i), 2.0, 2.5, 0.3, 0.08), 0, 0.5))

    def tail(self, i):
        return echo(fm(466 * (1 + 0.19 * i), 2.0, 1.5, 0.3, 0.1), 0.12, 0.5, 3)


class Nature(Element):  # rustling leaves, air, a soft magic accent
    def leaves(self, seconds, rate=45):
        return band(noise(seconds), 2500, 9000) * (0.25 + 0.75 * flutter(seconds, rate, 0.01))

    def cast(self, i):
        gust = sweep(noise(0.75), 600, 3000 + 300 * i, 0.7) * shape(length(0.75), 0.2, 0.5)
        chime = sum(fm(f, 3.0, 0.8, 0.5, 0.14) for f in (1046.5, 1568, 2093)) / 3
        return mix((gust, 0, 0.7), (self.leaves(0.75) * shape(length(0.75), 0.15, 0.55), 0, 0.55), (chime, 0.12 + 0.04 * i, 0.4))

    def big(self):
        gust = sweep(noise(1.3), 350, 2200, 0.7) * shape(length(1.3), 0.35, 0.9)
        chime = sum(fm(f, 3.0, 0.8, 1.1, 0.4) for f in (523, 784, 1046.5, 1568)) / 4
        return mix((gust, 0, 0.9), (self.leaves(1.3, 60) * shape(length(1.3), 0.3, 0.95), 0, 0.6), (chime, 0.15, 0.55))

    def sig(self, i):
        chime = sum(fm(f * (1 + 0.12 * i), 3.0, 0.8, 0.28, 0.07) for f in (1046.5, 1568)) / 2
        return mix((self.leaves(0.26, 90) * decay(length(0.26), 0.07), 0, 1), (click(1500, 8000, 0.02), 0, 0.6), (chime, 0, 0.45))

    def tail(self, i):
        return mix((self.leaves(0.7, 30 + 10 * i) * shape(length(0.7), 0.05, 0.65, power=1.5), 0, 1),
                   (sweep(noise(0.7), 1500, 600, 0.7) * shape(length(0.7), 0.1, 0.6), 0, 0.4))


class Water(Element):  # a splash, bubbles and drops
    def splash(self, seconds, drops=22):
        n = length(seconds)
        body = sweep(noise(seconds), 3500, 500, 0.8, 0.6) * shape(n, 0.02, seconds - 0.02, power=1.8)
        blips = grains(seconds, int(seconds * drops),
                       lambda k: glide(rng.uniform(500, 1400), rng.uniform(900, 2600), 0.04, 0.012))
        return mix(body, (blips, 0, 0.35))

    def cast(self, i):
        surge = sweep(noise(0.3), 300, 2000 + 300 * i, 0.8) * swell(0.3, 1.8)
        return mix((surge, 0, 0.7), (self.splash(0.6), 0.25, 1))

    def big(self):
        surge = sweep(noise(0.75), 200, 2200, 0.9) * swell(0.75, 1.6)
        return mix((surge, 0, 1), (self.splash(0.7), 0.7, 0.9), (glide(80, 35, 0.7, 0.18), 0.7, 0.8))

    def sig(self, i):
        return mix((self.splash(0.3 + 0.03 * i), 0, 0.8), (click(800, 6000, 0.012), 0, 1.2), (glide(260, 110, 0.08, 0.02), 0, 0.5))

    def tail(self, i):
        drips = grains(0.75, 7 + 2 * i, lambda k: glide(rng.uniform(600, 1500), rng.uniform(1200, 2800), 0.05, 0.014))
        return mix((drips, 0, 1), (band(noise(0.75), 200, 1500) * shape(length(0.75), 0.05, 0.7, power=2.5), 0, 0.5))


class Tech(Element):  # square-wave blips, a servo, a burst of static
    def blip(self, f0, f1, seconds):
        n = length(seconds)
        return np.sign(tone(np.geomspace(f0, f1, n))) * shape(n, 0.004, seconds, power=1.2) * 0.5

    def servo(self, seconds, f0, f1):
        return band(np.sign(tone(np.geomspace(f0, f1, length(seconds)))), 300, 4000) * shape(length(seconds), seconds * 0.3, seconds * 0.6)

    def cast(self, i):
        return mix((self.servo(0.3, 140, 420 + 60 * i) * swell(0.3, 1.2), 0, 0.5), (self.blip(1800 + 200 * i, 600, 0.12), 0.24, 0.8),
                   (band(noise(0.2), 3000, 10000) * decay(length(0.2), 0.04), 0.24, 0.5))

    def big(self):
        return mix((self.servo(0.4, 140, 420), 0, 0.8), (self.servo(0.6, 70, 300), 0.1, 0.8), (self.blip(300, 60, 0.6), 0.45, 1),
                   (band(noise(0.9), 80, 6000) * decay(length(0.9), 0.2), 0.45, 1))

    def sig(self, i):
        return mix((self.blip(900 + 150 * i, 200, 0.1), 0, 0.8), (click(2000, 9000, 0.014), 0, 0.8),
                   (self.blip(2400, 2400, 0.03), 0.07, 0.3))

    def tail(self, i):
        down = band(np.sign(tone(np.geomspace(240 + 40 * i, 50, length(0.55)))), 100, 2500) * shape(length(0.55), 0.02, 0.53, power=1.5)
        return mix((down, 0, 0.8), (grains(0.5, 5, lambda k: self.blip(3000, 3000, 0.012)), 0, 0.3))


class Blood(Element):  # a wet tear and a heartbeat
    def squelch(self, seconds):
        return band(noise(seconds), 150, 1800) * shape(length(seconds), 0.01, seconds - 0.01, power=1.6) * (0.5 + 0.5 * np.sin(2 * np.pi * 38 * clock(seconds)))

    def pulse(self, f=75):
        return glide(f, f * 0.6, 0.25, 0.07)

    def cast(self, i):
        return mix((self.pulse(70), 0, 0.8), (self.pulse(82), 0.16, 1), (whoosh(0.25, 900 + 150 * i, 3500, 0.05, 0.4), 0.2, 0.8), (self.squelch(0.35), 0.24, 0.7))

    def big(self):
        return mix((self.pulse(), 0, 1), (self.pulse(), 0.32, 0.9), (self.pulse(), 0.6, 1), (pitched(self.squelch(0.35), 0.6), 0.6, 0.9),
                   (sweep(noise(1.0), 300, 2500, 0.8) * shape(length(1.0), 0.62, 0.36), 0, 0.5))

    def sig(self, i):
        return mix((self.squelch(0.2 + 0.03 * i), 0, 1), (self.pulse(80 - 6 * i), 0, 0.7), (click(900, 6000, 0.008), 0, 0.5))

    def tail(self, i):
        return mix((self.pulse(66), 0, 0.8), (self.pulse(60), 0.38 + 0.06 * i, 0.5), (self.squelch(0.3) * 0.6, 0.02, 1), (band(noise(0.5), 300, 2500) * shape(length(0.5), 0.02, 0.48, power=2), 0, 0.5))


class Time(Element):  # a clock, a swell played backwards, a gong
    def tick(self, f):
        return ring(0.05, [(f, 1), (f * 2.7, 0.5)], 0.008)

    def cast(self, i):
        ticks = mix(*[(self.tick(2600 if k % 2 else 2100), 0.1 * k, 1 - 0.08 * k) for k in range(5)])
        back = chord(0.55, (392 * (1 + 0.12 * i), 587.3, 784), 0.22)[::-1]
        return mix((ticks, 0, 0.8), (back, 0, 0.6), (self.tick(1500), 0.55, 1), (glide(400, 150, 0.2, 0.05), 0.55, 0.6))

    def big(self):
        ticks = mix(*[(self.tick(2600 if k % 2 else 2100), 0.5 * (k / 7) ** 0.7, 1) for k in range(7)])
        gong = ring(0.9, [(196, 1), (392.5, 0.7), (587, 0.5), (830, 0.4), (1175, 0.3)], 0.35)
        return mix((chord(0.55, (196, 293.7, 392), 0.25)[::-1], 0, 0.8), (ticks, 0, 0.5), (gong, 0.55, 1), (glide(90, 40, 0.5, 0.14), 0.55, 0.7))

    def sig(self, i):
        return mix((self.tick(1700 + 200 * i), 0, 1), (glide(400, 150, 0.2, 0.05), 0, 0.7), (self.tick(2500), 0.09, 0.5))

    def tail(self, i):
        return mix(*[(self.tick(2100 - 300 * i), 0.19 * k, 0.9 * 0.6 ** k) for k in range(4)],
                   (chord(0.6, (392, 587.3), 0.3) * 0.25, 0, 1))


ELEMENT_SOUNDS = {
    "wind": Wind(), "fire": Fire(), "ice": Ice(), "storm": Storm(), "dark": Dark(), "earth": Earth(), "light": Light(),
    "cosmos": Cosmos(), "arcane": Arcane(), "nature": Nature(), "water": Water(), "tech": Tech(), "blood": Blood(), "time": Time(),
}
ELEMENTS = {  # element of a weapon: sound family and pitch
    "wind": ("wind", 1), "fire": ("fire", 1), "ice": ("ice", 1), "storm": ("storm", 1), "dark": ("dark", 1),
    "shadow": ("dark", 1.2), "earth": ("earth", 1), "light": ("light", 1), "primal": ("light", 0.8),
    "cosmos": ("cosmos", 1), "arcane": ("arcane", 1), "rune": ("arcane", 0.85), "dragon": ("fire", 0.8),
    "nature": ("nature", 1), "water": ("water", 1), "tech": ("tech", 1), "energy": ("tech", 1.2),
    "blood": ("blood", 1), "time": ("time", 1),
}


# ---------------------------------------------------------------- shared sounds

FANFARE = (523, 659, 784, 1046.5)


def fanfare():
    return mix(*[(chord(0.5, (f, f * 1.5), 0.2), 0.09 * k, 1) for k, f in enumerate(FANFARE)])


def charge(seconds):
    """Energy gathering for an ultimate; its loudest moment is the very end, which the plugin lines up with the release."""
    rise = sweep(noise(seconds), 150, 5000, 0.6) * swell(seconds, 2.5)
    hum = tone(np.geomspace(80, 320, length(seconds))) * swell(seconds, 2.0) * 0.6
    pulse = 0.75 + 0.25 * np.sin(2 * np.pi * np.cumsum(np.geomspace(5, 16, length(seconds))) / SR)
    return mix(rise, hum) * pulse


def crit_bright(i):
    """The accent over a critical hit of a light weapon: a hard, glassy "ting"."""
    sting = sum(fm(f * (1 + 0.06 * i), 2.4, 1.5, 0.4, 0.085) for f in (1568, 2093, 2637)) / 3
    return mix((click(2500, 13000, 0.007), 0, 1), (sting, 0, 0.7), (glide(240, 70, 0.15, 0.035), 0, 0.8))


def crit_heavy(i):
    """The accent over a critical hit of a heavy weapon: a sub drop with a short metallic bark."""
    return mix((glide(130 - 10 * i, 30, 0.4, 0.1), 0, 1.1), (click(600, 7000, 0.016), 0, 1),
               (ring(0.3, [(620 + 60 * i, 1), (1040, 0.7), (1730, 0.5), (2600, 0.3)], 0.09), 0, 0.5))


def kill(i):
    """An enemy went down: a soft thump and two quick rising notes."""
    low, high = [(784, 1175), (880, 1318.5), (698.5, 1046.5)][i]
    return mix((glide(190, 62, 0.16, 0.04), 0, 0.9), (click(800, 6000, 0.03), 0, 0.6),
               (fm(low, 2.0, 1.2, 0.2, 0.06), 0.02, 0.5), (fm(high, 2.0, 1.2, 0.3, 0.09), 0.085, 0.6))


def companion(i):
    """A companion's shot landing: a small, soft pop that stays out of the way."""
    return mix((glide(760 + 110 * i, 300, 0.1, 0.025), 0, 1), (click(2500, 9000, 0.008), 0, 0.35))


def shared():
    low = glide(70, 30, 1.2, 0.35)
    return {
        "crit_bright1": lambda: crit_bright(0), "crit_bright2": lambda: crit_bright(1),
        "crit_heavy1": lambda: crit_heavy(0), "crit_heavy2": lambda: crit_heavy(1),
        "charge_s": lambda: charge(0.5), "charge_m": lambda: charge(0.8), "charge_l": lambda: charge(1.25),
        "ult_end": lambda: tail(mix((sweep(noise(0.8), 3000, 200, 0.7) * shape(length(0.8), 0.02, 0.78), 0, 0.7), (chord(0.8, (392, 587.3), 0.28), 0, 0.4)), 0.35, 0.3),
        "dash1": lambda: whoosh(0.2, 600, 3200, 0.04, 0.3), "dash2": lambda: whoosh(0.22, 750, 3600, 0.045, 0.35),
        "kill1": lambda: kill(0), "kill2": lambda: kill(1), "kill3": lambda: kill(2),
        "companion1": lambda: companion(0), "companion2": lambda: companion(1), "companion3": lambda: companion(2),
        "reakcja": lambda: mix((click(1500, 12000, 0.008), 0, 1), (low[:length(0.6)], 0, 1),
                               (chord(0.8, (659, 988, 1319), 0.25), 0.04, 0.6), (sweep(noise(0.7), 400, 5000, 0.7) * shape(length(0.7), 0.05, 0.6), 0, 0.6)),
        "poziom": fanfare,
        # The weapon reveal is a ceremony, not a fight: these three are allowed to be long.
        "odkrycie_start": lambda: tail(mix((sweep(noise(2.6), 150, 2500, 0.8) * swell(2.6, 2), 0, 0.7),
                                           (tone(np.linspace(55, 220, length(2.6))) * swell(2.6, 2), 0, 0.6),
                                           (chord(2.6, (220, 330), 2.0)[::-1], 0, 0.4)), 0.3, 0.2),
        "odkrycie_blysk": lambda: tail(mix((click(1500, 13000, 0.008), 0, 1), (low[:length(0.7)], 0, 0.9),
                                           (fanfare(), 0.05, 0.7), (band(noise(1.0), 5000, 13000) * decay(length(1.0), 0.3), 0, 0.3)), 0.5, 0.3),
        "odkrycie_wielkie": lambda: tail(mix((click(1000, 13000, 0.01), 0, 1), (low, 0, 1),
                                             (chord(2.2, (261.6, 392, 523.3, 784, 1046.5), 0.8), 0.04, 0.8), (fanfare(), 0.25, 0.6),
                                             (band(noise(2.0), 5000, 13000) * decay(length(2.0), 0.6), 0, 0.3),
                                             (sweep(noise(1.5), 6000, 300, 0.7) * shape(length(1.5), 0.02, 1.4), 0, 0.5)), 0.7, 0.3),
    }


# ---------------------------------------------------------------- egg hatching

def bell(freq, seconds, time, level=1.0):
    return fm(freq, 3.5, 0.9, seconds, time) * level


def shell_crack(time=0.004):
    """One crack of an egg shell: brittle and dry, with the short hollow knock of the shell itself."""
    f = rng.uniform(1100, 1700)
    return mix((click(1500, 9000, time), 0, 1), (ring(0.06, [(f, 1), (f * 2.3, 0.6), (f * 3.9, 0.3)], 0.012), 0, 0.5))


def egg_activate():
    """Phase 1: the egg lifts. A quiet, slow shimmer."""
    pad = sum(bell(f, 0.95, 0.5) for f in (880, 1108.7, 1318.5)) / 3 * shape(length(0.95), 0.25, 0.7, power=1.5)
    glitter = band(noise(0.95), 6000, 13000) * shape(length(0.95), 0.3, 0.65) * (0.4 + 0.6 * flutter(0.95, 25, 0.02))
    return mix((pad, 0, 1), (glitter, 0, 0.3), (bell(2637, 0.4, 0.12), 0.3, 0.25))


def egg_tension():
    """Phase 2: energy grows. A rising hum whose throbbing speeds up, with the first hairline cracks."""
    seconds = 1.4
    n = length(seconds)
    throb = 0.6 + 0.4 * np.sin(2 * np.pi * np.cumsum(np.geomspace(3.5, 13, n)) / SR)
    hum = (tone(np.geomspace(70, 190, n)) + 0.5 * tone(np.geomspace(140, 380, n))) * swell(seconds, 1.6) * throb
    air_ = sweep(noise(seconds), 300, 4500, 0.6) * swell(seconds, 2.4)
    hairline = grains(1.0, 5, lambda k: shell_crack(0.002))
    return mix((hum, 0, 1), (air_, 0, 0.6), (hairline, 0.4, 0.25))


def egg_wobble(i):
    """One rock of the egg to a side: a small hollow knock."""
    f = 560 + 70 * i
    return mix((ring(0.09, [(f, 1), (f * 2.6, 0.5)], 0.016), 0, 1), (click(1200, 6000, 0.003), 0, 0.4), (glide(210, 120, 0.05, 0.014), 0, 0.5))


def egg_crack(i):
    """Phase 3: the shell breaks. A few quick cracks, then a bright burst."""
    cracks = mix(*[(shell_crack(rng.uniform(0.003, 0.006)), at, level)
                   for at, level in zip(np.sort(rng.uniform(0, 0.11, 4 + i)), np.linspace(0.6, 1, 4 + i))])
    burst_at = 0.13
    burst = band(noise(0.4), 3000, 13000) * decay(length(0.4), 0.075)
    notes = [(1568, 2093, 2637), (1661, 2217.5, 2794), (1480, 1975.5, 2489)][i]
    sparkle = sum(bell(f, 0.45, 0.14) for f in notes) / 3
    return mix((cracks, 0, 1), (shell_crack(0.008), burst_at, 1), (burst, burst_at, 0.8), (sparkle, burst_at, 0.6),
               (glide(210, 80, 0.14, 0.035), burst_at, 0.7))


def egg_reveal(tier):
    """Phase 4: the companion appears. Tier 0 is two modest notes, tier 4 a full fanfare with a boom."""
    scale = (523.3, 659.3, 784, 1046.5, 1318.5, 1568)
    if tier == 0:
        return mix((bell(784, 0.45, 0.14), 0, 0.8), (bell(1046.5, 0.5, 0.16), 0.09, 1))
    if tier == 1:
        return mix(*[(bell(scale[k + 1], 0.5, 0.17), 0.08 * k, 1) for k in range(3)],
                   (band(noise(0.4), 6000, 13000) * decay(length(0.4), 0.1) * 0.15, 0.16, 1))
    if tier == 2:
        return mix(*[(bell(scale[k], 0.6, 0.2), 0.075 * k, 1) for k in range(4)],
                   (chord(0.6, (523.3, 784, 1046.5), 0.22), 0.3, 0.8),
                   (band(noise(0.7), 6000, 13000) * decay(length(0.7), 0.2) * 0.2, 0.2, 1))
    if tier == 3:
        return mix((glide(120, 45, 0.5, 0.13), 0, 0.9), (click(1500, 12000, 0.01), 0, 0.6),
                   *[(bell(scale[k], 0.7, 0.24), 0.02 + 0.07 * k, 0.9) for k in range(5)],
                   (chord(0.8, (392, 523.3, 659.3, 784, 1046.5), 0.3), 0.37, 1.1),
                   (band(noise(1.0), 5500, 13000) * decay(length(1.0), 0.3) * 0.25, 0.05, 1))
    return mix((glide(95, 30, 0.9, 0.24), 0, 1.1), (click(1000, 13000, 0.012), 0, 0.8),
               (sweep(noise(0.5), 400, 8000, 0.6) * swell(0.5, 2) * 0.5, 0, 1),
               *[(bell(scale[k], 0.8, 0.28), 0.03 + 0.065 * k, 0.9) for k in range(6)],
               (chord(1.0, (261.6, 392, 523.3, 784, 1046.5, 1568), 0.4), 0.42, 1.3),
               (band(noise(1.4), 5000, 13000) * decay(length(1.4), 0.42) * 0.3, 0.05, 1),
               (echo(bell(2093, 0.25, 0.08), 0.12, 0.55, 3), 0.75, 0.35))


def egg_highlight():
    """The crosshair landed on an egg: one tiny, soft chime."""
    return mix((bell(1760, 0.2, 0.05), 0, 1), (bell(2637, 0.16, 0.04), 0.012, 0.4)) * shape(length(0.22), 0.004, 0.2, power=1.0)[:length(0.2)]


def eggs():
    made = {"jajko_aktywacja": egg_activate, "jajko_napiecie": egg_tension, "jajko_podswietlenie": egg_highlight}
    for i in range(3):
        made[f"jajko_kolysanie{i + 1}"] = lambda i=i: egg_wobble(i)
        made[f"jajko_pekniecie{i + 1}"] = lambda i=i: egg_crack(i)
    for tier in range(5):
        made[f"jajko_odslona{tier}"] = lambda tier=tier: egg_reveal(tier)
    return made


# ---------------------------------------------------------------- output

LEVELS = {"jajko_podswietlenie": 0.5, "jajko_aktywacja": 0.7}  # deliberately quieter than the common loudness


def recipes():
    """Every file as name -> function; nothing is synthesised until it is asked for."""
    made = {}
    for name, family in FAMILIES.items():
        made[f"{name}_prep"] = family.prep
        made[f"{name}_equip"] = family.equip
        for part, count in (("swing", family.swings), ("strong", family.heavies), ("hit", family.hits),
                            ("heavy_hit", family.heavy_hits), ("miss", family.misses)):
            maker = getattr(family, "heavy" if part == "strong" else part)
            for i in range(count):
                made[f"{name}_{part}{i + 1}"] = lambda maker=maker, i=i: maker(i)
    for name, element in ELEMENT_SOUNDS.items():
        made[f"el_{name}_big"] = lambda element=element: cut(tail(element.big(), 0.2, 0.15), 1.5, 0.25)
        for part, count in (("cast", element.casts), ("sig", element.sigs), ("tail", element.tails)):
            for i in range(count):
                made[f"el_{name}_{part}{i + 1}"] = lambda maker=getattr(element, part), i=i: maker(i)
    made.update(shared())
    made.update(eggs())
    return made


def render(name, maker):
    """One finished sound. The random source depends only on the name, so a file never changes because of another one."""
    global rng
    rng = np.random.default_rng(zlib.crc32(name.encode()))
    return finish(maker(), LEVELS.get(name, 1.0))


def encode(name, sound):
    data = (sound * 32767).astype("<i2").tobytes()
    path = os.path.join(OUT, name + ".ogg")
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "3", "-map_metadata", "-1", "-bitexact", path], input=data, check=True)


def entry(file, pitch=1.0, volume=1.0):
    return {"name": "mchosting:legendy/" + file, "pitch": round(pitch, 3), "volume": volume}


def several(stem, count, pitch=1.0, volume=1.0):
    return [entry(f"{stem}{i + 1}", pitch, volume) for i in range(count)]


def events():
    """The sound events of sounds.json: one set per weapon, the shared ones and the egg ones."""
    with open(WEAPONS, encoding="utf-8") as f:
        weapons = yaml.safe_load(f)
    book = {}
    for wid, spec in weapons.items():
        name, heavy = KINDS[spec["kind"]]
        family = FAMILIES[name]
        el, shift = ELEMENTS[spec["element"]]
        element = ELEMENT_SOUNDS[el]
        pitch = float(spec.get("pitch", 1))
        crit = "crit_heavy" if heavy else "crit_bright"
        own = {
            "equip": [entry(name + "_equip", pitch)],
            "unequip": [entry(name + "_equip", pitch * 0.8, 0.7)],
            "prep": [entry(name + "_prep", pitch)],
            "swing": several(name + "_swing", family.swings, pitch),
            "swing_heavy": several(name + "_strong", family.heavies, pitch),
            "hit": several(name + "_hit", family.hits, pitch),
            "hit_heavy": several(name + "_heavy_hit", family.heavy_hits, pitch),
            "miss": several(name + "_miss", family.misses, pitch),
            "crit": several(crit, 2, pitch),
            "element": several(f"el_{el}_sig", element.sigs, shift),
            "tail": several(f"el_{el}_tail", element.tails, shift),
            "skill_1": [entry(f"el_{el}_cast1", shift)],
            "skill_2": [entry(f"el_{el}_cast2", shift * 0.92)],
            "ultimate_charge_s": [entry("charge_s", pitch)],
            "ultimate_charge_m": [entry("charge_m", pitch)],
            "ultimate_charge_l": [entry("charge_l", pitch)],
            "ultimate_release": [entry(f"el_{el}_big", shift)],
            "ultimate_impact": several(f"el_{el}_sig", element.sigs, shift * 0.62),
            "ultimate_end": [entry("ult_end", pitch)],
        }
        for event, sounds in own.items():
            book[f"legendy.bron.{wid}.{event}"] = {"sounds": sounds}
    for name, count in (("dash", 2), ("kill", 3), ("pomocnik", 3)):
        book["legendy.walka." + name] = {"sounds": several("companion" if name == "pomocnik" else name, count)}
    for name in ("reakcja", "poziom", "odkrycie_start", "odkrycie_blysk", "odkrycie_wielkie"):
        book["legendy.walka." + name] = {"sounds": [entry(name)]}
    book["legendy.jajko.aktywacja"] = {"sounds": [entry("jajko_aktywacja")]}
    book["legendy.jajko.napiecie"] = {"sounds": [entry("jajko_napiecie")]}
    book["legendy.jajko.kolysanie"] = {"sounds": several("jajko_kolysanie", 3)}
    book["legendy.jajko.pekniecie"] = {"sounds": several("jajko_pekniecie", 3)}
    book["legendy.jajko.podswietlenie"] = {"sounds": [entry("jajko_podswietlenie")]}
    for tier in range(5):
        book[f"legendy.jajko.odslona.{tier}"] = {"sounds": [entry(f"jajko_odslona{tier}")]}
    return book


OURS = ("legendy.bron.", "legendy.walka.", "legendy.jajko.")


def build():
    os.makedirs(OUT, exist_ok=True)
    for old in glob.glob(os.path.join(OUT, "*.ogg")):
        os.remove(old)
    sounds = {name: render(name, maker) for name, maker in recipes().items()}
    for name, sound in sounds.items():
        encode(name, sound)
    index = os.path.join(ROOT, "audio", "sounds.json")
    with open(index, encoding="utf-8") as f:
        book = json.load(f)
    book = {key: value for key, value in book.items() if not key.startswith(OURS)}
    book.update(events())
    with open(index, "w", encoding="utf-8") as f:
        json.dump(book, f, indent=2, ensure_ascii=False)
        f.write("\n")
    return sounds


def measure(x):
    """Numbers that stand in for listening: length, peak, loudness, brightness, where the energy sits."""
    db = lambda v: 20 * np.log10(max(v, 1e-9))
    spec = np.abs(np.fft.rfft(x)) ** 2
    freq = np.fft.rfftfreq(len(x), 1 / SR)
    energy = np.cumsum(x * x)
    return {
        "ms": len(x) / SR * 1000,
        "peak": db(np.max(np.abs(x))),
        "rms": db(np.sqrt(np.mean(x * x))),
        "loud": db(loudest(x)),
        "centroid": float(np.sum(freq * spec) / max(1e-12, np.sum(spec))),
        "t90": float(np.searchsorted(energy, 0.9 * energy[-1])) / SR * 1000,
        "at": int(np.argmax(np.abs(x))) / SR * 1000,
    }


def report(sounds):
    """Markdown tables: every file, then the average brightness of each layer of each family and element."""
    rows = {name: measure(sound) for name, sound in sounds.items()}
    print("| plik | długość ms | szczyt dBFS | głośność 50 ms dBFS | RMS dBFS | środek widma Hz | 90% energii po ms | szczyt po ms | KB |")
    print("|---|---|---|---|---|---|---|---|---|")
    for name in sorted(rows):
        r = rows[name]
        size = os.path.getsize(os.path.join(OUT, name + ".ogg")) / 1024
        print(f"| {name} | {r['ms']:.0f} | {r['peak']:.1f} | {r['loud']:.1f} | {r['rms']:.1f} | {r['centroid']:.0f} | {r['t90']:.0f} | {r['at']:.0f} | {size:.1f} |")

    def average(prefix, part, key="centroid"):
        values = [r[key] for name, r in rows.items() if name.startswith(f"{prefix}_{part}") and name[len(prefix) + 1 + len(part):].isdigit()
                  or name == f"{prefix}_{part}"]
        return sum(values) / len(values)

    print("\n| rodzina | przygotowanie Hz | ruch Hz | ruch ciężki Hz | trafienie Hz | trafienie ciężkie Hz | pudło Hz | ruch ms | trafienie ms |")
    print("|---|---|---|---|---|---|---|---|---|")
    for name in FAMILIES:
        cells = [f"{average(name, part):.0f}" for part in ("prep", "swing", "strong", "hit", "heavy_hit", "miss")]
        print(f"| {name} | " + " | ".join(cells) + f" | {average(name, 'swing', 'ms'):.0f} | {average(name, 'hit', 'ms'):.0f} |")
    print("\n| żywioł | umiejętność Hz | ultimate Hz | sygnatura Hz | wybrzmienie Hz | sygnatura ms | wybrzmienie ms |")
    print("|---|---|---|---|---|---|---|")
    for name in ELEMENT_SOUNDS:
        cells = [f"{average('el_' + name, part):.0f}" for part in ("cast", "big", "sig", "tail")]
        print(f"| {name} | " + " | ".join(cells) + f" | {average('el_' + name, 'sig', 'ms'):.0f} | {average('el_' + name, 'tail', 'ms'):.0f} |")


if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if args:
        load_refs(args[0])
    sounds = build()
    total = sum(os.path.getsize(p) for p in glob.glob(os.path.join(OUT, "*.ogg")))
    if "--measure" in sys.argv:
        report(sounds)
    print(len(sounds), "sounds,", total // 1024, "KB,", len(REFS), "reference recordings used")
