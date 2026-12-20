"""Sounds of Legends combat: weapon swings, hits, spells, ultimates and the weapon reveal.

Every sound is built in layers. The body of a swing or a spell is synthesised here (filtered noise,
sweeps, ringing partials); when a folder with reference recordings is given, their cuts are mixed
in as the "real" layer on top. Each weapon then gets its own set of sound events in sounds.json
(`legendy.bron.<weapon>.<event>`) that points at these shared files with the weapon's own pitch,
so a weapon can later get unique recordings without touching the plugin.

Timing: a swing starts at the release of the attack and peaks about 50 ms later, when the hit
lands; hit sounds have their transient at 0 ms. All files are mono OGG Vorbis, 44.1 kHz.

    python3 legendy_sfx.py [folder with reference .wav files]

writes audio/legendy/*.ogg (the pack build copies them to assets/mchosting/sounds/legendy) and merges
the events into audio/sounds.json.
"""

import glob
import json
import os
import subprocess
import sys
import wave

import numpy as np
import yaml

SR = 44100
ROOT = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(ROOT, "audio", "legendy")
WEAPONS = os.path.join(ROOT, "..", "legendy", "src", "main", "resources", "walka", "bronie.yml")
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


def tone(freq):
    """A sine whose pitch follows `freq` (an array in Hz)."""
    return np.sin(2 * np.pi * np.cumsum(freq) / SR)


def ring(seconds, partials, damping):
    """Struck metal or glass: inharmonic partials that die away, the high ones first."""
    t = clock(seconds)
    out = np.zeros(len(t))
    for i, (freq, level) in enumerate(partials):
        out += level * np.sin(2 * np.pi * freq * t + rng.uniform(0, 6)) * np.exp(-t / (damping / (1 + 0.6 * i)))
    return out


def tail(x, seconds=0.25, amount=0.25):
    """A small room: the sound smeared through a short burst of dying noise."""
    impulse = noise(seconds) * decay(length(seconds), seconds / 4)
    wet = np.convolve(x, impulse)[:len(x) + length(seconds)]
    wet *= amount * np.max(np.abs(x)) / max(1e-9, np.max(np.abs(wet)))
    wet[:len(x)] += x
    return wet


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


def finish(x, peak=0.89, fade=0.012):
    x = x - np.mean(x)
    n = length(fade)
    x[-n:] *= np.linspace(1, 0, n)
    x[:32] *= np.linspace(0, 1, 32)
    return x * peak / max(1e-9, np.max(np.abs(x)))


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
            cut = data[length(start or 0):length(end) if end else len(data)]
            level = np.abs(cut)
            loud = np.nonzero(level > 0.06 * level.max())[0]
            if len(loud) == 0:
                return None
            cut = cut[max(0, loud[0] - length(lead)):loud[-1] + length(0.05)]
            return cut / max(1e-9, np.max(np.abs(cut)))
    return None


def layered(synth, recording, level=1.0, synth_level=0.55):
    """The recording on top of the synthesised body; the body alone when there is no recording."""
    if recording is None:
        return synth
    return mix((synth, 0, synth_level), (recording, 0, level))


# ---------------------------------------------------------------- weapon families

def whoosh(seconds, f0, f1, peak=0.05, bright=0.5):
    """Air cut by a blade. `peak` is when it is loudest: about 50 ms, the moment the hit lands."""
    n = length(seconds)
    body = sweep(noise(seconds), f0, f1, 0.55) * shape(n, peak, seconds - peak, power=2.2)
    hiss = band(noise(seconds), 5000, 12000) * shape(n, peak * 0.8, seconds * 0.5, power=3) * bright
    return mix(body, hiss)


def blade_light(i):
    cuts = [(0.85, 1.35), (1.71, 2.3), (2.77, 3.4)]
    recording = ref("slashes-pack", *cuts[i])
    return layered(whoosh(0.22, 1800 + 300 * i, 5200, 0.045, 0.6), recording)


def blade(i):
    cuts = [(4.42, 5.2), (7.26, 8.1), (9.08, 9.9)]
    recording = ref("slashes-pack", *cuts[i])
    return layered(whoosh(0.28, 1200 + 200 * i, 4200, 0.055, 0.5), recording)


def blade_heavy(i):
    cuts = [(10.31, 11.3), (11.81, 12.9), (13.42, 14.6)]
    recording = ref("slashes-pack", *cuts[i])
    if recording is not None:
        recording = pitched(recording, 0.8)
    low = tone(np.linspace(120, 60, length(0.3))) * shape(length(0.3), 0.06, 0.24) * 0.5
    return layered(mix(whoosh(0.36, 500, 2600, 0.07, 0.3), low), recording)


def blunt(i):
    low = tone(np.linspace(90 + 10 * i, 45, length(0.4))) * shape(length(0.4), 0.08, 0.32) * 0.7
    return mix(whoosh(0.42, 300, 1500 + 200 * i, 0.09, 0.15), low)


def pierce(i):
    recording = ref("sword-slash-476148", 0, 0.6) if i == 0 else None
    return layered(whoosh(0.2, 2500, 6500 - 500 * i, 0.04, 0.8), recording, 0.7, 0.8)


def bow(i):
    n = length(0.3)
    twang = tone(np.full(n, 190 + 25 * i) * (1 + 0.02 * np.sin(np.arange(n) / 30))) * decay(n, 0.05)
    snap = band(noise(0.03), 2000, 9000) * decay(length(0.03), 0.006)
    return mix((twang, 0, 0.6), (snap, 0, 0.8), (whoosh(0.26, 3000, 7000, 0.03, 0.7), 0.01, 0.7))


def xbow(i):
    clack = ring(0.08, [(900 + 70 * i, 1), (2300, 0.6), (3700, 0.4)], 0.012) + band(noise(0.08), 800, 5000) * decay(length(0.08), 0.008)
    return mix((clack, 0, 0.9), (bow(i), 0.012, 0.8))


def magic(i):
    n = length(0.3)
    blip = tone(np.linspace(520 + 90 * i, 1400 + 120 * i, n)) * shape(n, 0.03, 0.27, power=2.5) * 0.4
    return mix(blip, (whoosh(0.3, 1500, 5000, 0.05, 0.6), 0, 0.6))


def fist(i):
    return whoosh(0.16, 700 + 150 * i, 2600, 0.035, 0.25)


def heavy_of(family):
    def make():
        base = family(2)
        return mix((pitched(base, 0.78), 0, 1), (whoosh(0.34, 250, 1400, 0.07, 0.1), 0, 0.5))
    return make


def hit_blade(i):
    recording = ref("designed-impact" if i == 0 else "metallic-impact", 0.02)
    clang = ring(0.35, [(1900 + 250 * i, 1), (3100, 0.7), (4650, 0.5), (6900, 0.3)], 0.07)
    thud = tone(np.linspace(190, 70, length(0.12))) * decay(length(0.12), 0.03)
    crack = band(noise(0.05), 1500, 9000) * decay(length(0.05), 0.008)
    return layered(mix((crack, 0, 1), (thud, 0, 0.8), (clang, 0, 0.35)), recording, 0.9, 0.6)


def hit_blunt(i):
    recording = ref("punch", 0)
    if recording is not None:
        recording = pitched(recording, 0.75)
    thud = tone(np.linspace(140 - 15 * i, 38, length(0.3))) * decay(length(0.3), 0.07)
    crunch = band(noise(0.12), 200, 2500) * decay(length(0.12), 0.025)
    return layered(mix((thud, 0, 1), (crunch, 0, 0.7)), recording, 0.8, 0.9)


def hit_pierce(i):
    stab = band(noise(0.07), 2500, 10000) * decay(length(0.07), 0.01)
    thud = tone(np.linspace(260, 90, length(0.1))) * decay(length(0.1), 0.025)
    return mix((stab, 0, 1), (thud, 0, 0.7), (ring(0.2, [(2600 + 300 * i, 1), (5200, 0.5)], 0.04), 0, 0.25))


def hit_arrow(i):
    thunk = tone(np.linspace(320 + 30 * i, 110, length(0.09))) * decay(length(0.09), 0.02)
    return mix((thunk, 0, 1), (band(noise(0.04), 1500, 7000) * decay(length(0.04), 0.007), 0, 0.8))


def hit_magic(i):
    recording = ref("spell-impact", 0, 0.9) if i == 0 else None
    pop = tone(np.linspace(900 + 200 * i, 180, length(0.18))) * decay(length(0.18), 0.04)
    sparkle = band(noise(0.25), 4000, 12000) * decay(length(0.25), 0.06)
    return layered(mix((pop, 0, 1), (sparkle, 0, 0.5)), recording, 0.8, 0.7)


def hit_fist(i):
    recording = ref("punch", 0)
    smack = band(noise(0.06), 600, 5000) * decay(length(0.06), 0.012)
    thud = tone(np.linspace(170 + 20 * i, 60, length(0.14))) * decay(length(0.14), 0.035)
    return layered(mix((smack, 0, 1), (thud, 0, 0.9)), recording, 0.9, 0.7)


def equip_metal():
    scrape = sweep(noise(0.35), 2500, 7000, 0.3) * shape(length(0.35), 0.2, 0.15)
    return mix((scrape, 0, 0.6), (ring(0.5, [(3200, 1), (4900, 0.6), (7300, 0.4)], 0.12), 0.3, 0.5))


def equip_wood():
    knock = tone(np.linspace(420, 180, length(0.08))) * decay(length(0.08), 0.02)
    return mix((knock, 0, 1), (knock, 0.11, 0.6), (whoosh(0.25, 800, 2500, 0.1, 0.2), 0.02, 0.4))


def equip_magic():
    n = length(0.6)
    chime = sum(tone(np.full(n, f)) * decay(n, 0.18) for f in (660, 990, 1320)) / 3
    return mix((chime, 0, 0.7), (band(noise(0.5), 5000, 12000) * shape(length(0.5), 0.2, 0.3), 0, 0.25))


FAMILIES = {  # sound class of a weapon kind: swing, hit, equip
    "blade_light": (blade_light, hit_blade, equip_metal),
    "blade": (blade, hit_blade, equip_metal),
    "blade_heavy": (blade_heavy, hit_blade, equip_metal),
    "blunt": (blunt, hit_blunt, equip_wood),
    "pierce": (pierce, hit_pierce, equip_metal),
    "bow": (bow, hit_arrow, equip_wood),
    "xbow": (xbow, hit_arrow, equip_wood),
    "magic": (magic, hit_magic, equip_magic),
    "fist": (fist, hit_fist, equip_wood),
}
KINDS = {
    "katana": "blade_light", "daggers": "blade_light", "sword": "blade", "greatsword": "blade_heavy",
    "scythe": "blade_heavy", "hammer": "blunt", "spear": "pierce", "trident": "pierce", "bow": "bow",
    "crossbow": "xbow", "staff": "magic", "tome": "magic", "gauntlets": "fist",
}


# ---------------------------------------------------------------- elements

def chord(seconds, notes, time):
    n = length(seconds)
    return sum(tone(np.full(n, f)) for f in notes) * decay(n, time) / len(notes)


def el_wind():
    recording = ref("wind-magic", 0.15, 1.3)
    gust = sweep(noise(0.9), 400, 3500, 0.7, 0.6) * shape(length(0.9), 0.18, 0.7)
    return (layered(gust, recording, 0.9),
            sweep(noise(1.8), 250, 2800, 0.8) * shape(length(1.8), 0.5, 1.2) + 0.3 * sweep(noise(1.8), 2000, 6000, 0.4),
            sweep(noise(0.3), 3000, 900, 0.6) * decay(length(0.3), 0.08),
            band(noise(1.5), 300, 1200) * shape(length(1.5), 0.6, 0.8))


def el_fire():
    cast = ref("fire-magic-5", 0.1, 1.2)
    big = ref("fire-magic-3", 0.15, 1.6)
    crackle = band(noise(0.9), 300, 4000) * (rng.random(length(0.9)) > 0.985).astype(float).cumsum() % 2
    roar = sweep(noise(0.9), 200, 1800, 0.9, 0.5) * shape(length(0.9), 0.12, 0.75)
    boom = tone(np.linspace(110, 35, length(0.8))) * decay(length(0.8), 0.2)
    return (layered(mix(roar, (crackle * shape(length(0.9), 0.1, 0.7), 0, 0.3)), cast, 0.9),
            layered(mix((boom, 0, 1), (sweep(noise(1.6), 150, 2500, 1.0) * shape(length(1.6), 0.1, 1.4), 0, 0.9)), big, 0.9),
            mix((tone(np.linspace(160, 50, length(0.35))) * decay(length(0.35), 0.09), 0, 1),
                (band(noise(0.4), 500, 5000) * decay(length(0.4), 0.1), 0, 0.7)),
            band(noise(1.5), 150, 900) * shape(length(1.5), 0.5, 0.9))


def el_ice():
    glass = [(2100, 1), (3350, 0.8), (4700, 0.6), (6900, 0.5), (9100, 0.3)]
    tinkle = np.zeros(length(0.7))
    for k in range(7):
        grain = ring(0.18, [(rng.uniform(2500, 8000), 1), (rng.uniform(5000, 11000), 0.5)], 0.03)
        at = length(rng.uniform(0, 0.45))
        tinkle[at:at + len(grain)] += grain[:len(tinkle) - at]
    cast = mix((sweep(noise(0.6), 6000, 2500, 0.4) * shape(length(0.6), 0.08, 0.5), 0, 0.6), (tinkle, 0.05, 0.6))
    crack = band(noise(0.05), 2000, 12000) * decay(length(0.05), 0.006)
    big = mix((crack, 0, 1), (ring(1.2, glass, 0.3), 0, 0.7), (tinkle, 0.1, 0.7),
              (tone(np.linspace(140, 50, length(0.5))) * decay(length(0.5), 0.12), 0, 0.8))
    return (cast, big, mix((crack, 0, 1), (ring(0.4, glass, 0.08), 0, 0.6)),
            ring(1.5, [(1800, 1), (2700, 0.6)], 0.8) * shape(length(1.5), 0.5, 0.9) * 0.6)


def el_storm():
    def zap(seconds, base):
        n = length(seconds)
        buzz = np.sign(tone(np.full(n, base) * (1 + 0.3 * rng.standard_normal(n).cumsum() / 200)))
        return band(buzz * (0.5 + 0.5 * rng.random(n)), 400, 9000) * shape(n, 0.005, seconds, power=1.5)
    crack = band(noise(0.04), 1500, 14000) * decay(length(0.04), 0.004)
    rumble = band(noise(1.4), 30, 220) * shape(length(1.4), 0.05, 1.3)
    return (mix((crack, 0, 1), (zap(0.35, 110), 0, 0.7)),
            mix((crack, 0, 1), (zap(0.5, 70), 0, 0.8), (rumble, 0.03, 1.0), (crack, 0.12, 0.6)),
            mix((crack, 0, 1), (zap(0.15, 150), 0, 0.6)),
            zap(1.5, 55) * shape(length(1.5), 0.5, 0.9) * 0.5)


def el_dark():
    recording = ref("dark-magic", 0.03, 1.2)
    n = length(1.0)
    drone = (tone(np.linspace(95, 60, n)) + 0.6 * tone(np.linspace(142, 88, n))) * shape(n, 0.1, 0.85)
    breath = sweep(noise(1.0), 1800, 300, 0.6) * shape(n, 0.2, 0.75)
    cast = layered(mix(drone, (breath, 0, 0.6)), recording, 0.9)
    big = mix((pitched(mix(drone, (breath, 0, 0.6)), 0.6), 0, 1), (tone(np.linspace(70, 28, length(1.2))) * decay(length(1.2), 0.35), 0, 1))
    return (cast, big,
            mix((tone(np.linspace(220, 60, length(0.3))) * decay(length(0.3), 0.07), 0, 1), (sweep(noise(0.3), 2500, 500, 0.5) * decay(length(0.3), 0.08), 0, 0.6)),
            band(noise(1.5), 60, 400) * shape(length(1.5), 0.6, 0.8))


def el_earth():
    debris = band(noise(0.8), 150, 2500) * (rng.random(length(0.8)) > 0.97).astype(float)
    debris = np.convolve(debris, decay(length(0.02), 0.004))[:length(0.8)] * shape(length(0.8), 0.02, 0.75)
    thump = tone(np.linspace(85, 30, length(0.7))) * decay(length(0.7), 0.16)
    grind = band(noise(0.7), 60, 500) * shape(length(0.7), 0.15, 0.5)
    return (mix((grind, 0, 0.9), (debris, 0.05, 0.6)),
            mix((thump, 0, 1), (pitched(thump, 0.7), 0.08, 0.7), (debris, 0, 0.8), (band(noise(1.3), 40, 300) * shape(length(1.3), 0.05, 1.2), 0, 0.9)),
            mix((thump[:length(0.35)] * decay(length(0.35), 0.08), 0, 1), (debris[:length(0.35)], 0, 0.7)),
            band(noise(1.5), 40, 200) * shape(length(1.5), 0.6, 0.8))


def el_light():
    notes = (880, 1108.7, 1318.5, 1760)
    shimmer = band(noise(1.2), 6000, 14000) * shape(length(1.2), 0.3, 0.8) * 0.35
    cast = mix((chord(0.8, notes, 0.22), 0, 0.8), (shimmer[:length(0.8)], 0, 1))
    big = mix((chord(1.8, (440, 554.4, 659.3, 880, 1318.5), 0.6), 0, 0.9), (shimmer, 0, 1),
              (sweep(noise(1.0), 800, 9000, 0.5) * shape(length(1.0), 0.6, 0.35), 0, 0.5))
    return (cast, big, mix((chord(0.4, (1318.5, 1760, 2217.5), 0.09), 0, 0.8), (band(noise(0.1), 3000, 12000) * decay(length(0.1), 0.02), 0, 0.6)),
            chord(1.5, (440, 660), 1.0) * shape(length(1.5), 0.5, 0.9) * 0.5)


def el_cosmos():
    n = length(1.1)
    pad = sum(tone(np.linspace(f, f * 1.5, n)) for f in (220, 331, 441.5)) / 3 * shape(n, 0.25, 0.8)
    stars = np.zeros(n)
    for k in range(10):
        grain = tone(np.full(length(0.08), rng.uniform(1800, 5200))) * decay(length(0.08), 0.02)
        at = length(rng.uniform(0, 0.9))
        stars[at:at + len(grain)] += grain[:n - at]
    cast = mix((pad, 0, 0.8), (stars, 0, 0.4))
    low = tone(np.linspace(60, 26, length(1.6))) * shape(length(1.6), 0.4, 1.1)
    big = mix((pitched(pad, 0.5), 0, 0.9), (low, 0, 1), (stars, 0.3, 0.4), (sweep(noise(1.5), 6000, 200, 0.6) * shape(length(1.5), 0.9, 0.5), 0, 0.5))
    return (cast, big, mix((tone(np.linspace(700, 120, length(0.3))) * decay(length(0.3), 0.07), 0, 1), (stars[:length(0.3)], 0, 0.5)),
            pad[:length(1.0)] * 0.4)


def el_arcane():
    recording = ref("sfx-magic", 0, 1.1)
    n = length(0.7)
    wobble = tone(np.linspace(400, 1250, n) * (1 + 0.06 * np.sin(2 * np.pi * 22 * clock(0.7)))) * shape(n, 0.06, 0.6)
    cast = layered(mix((wobble, 0, 0.7), (band(noise(0.7), 4000, 12000) * shape(n, 0.2, 0.45), 0, 0.3)), recording, 0.9)
    big = mix((pitched(wobble, 0.5), 0, 0.9), (chord(1.5, (311, 466, 622, 932), 0.5), 0.2, 0.7), (tone(np.linspace(90, 40, length(0.9))) * decay(length(0.9), 0.25), 0.25, 0.9))
    return (cast, big, hit_magic(1), chord(1.5, (311, 466), 1.0) * shape(length(1.5), 0.5, 0.9) * 0.5)


def el_nature():
    leaves = band(noise(0.8), 2500, 9000) * (0.4 + 0.6 * (rng.random(length(0.8)) > 0.6)) * shape(length(0.8), 0.15, 0.6)
    chime = chord(0.6, (1046.5, 1568, 2093), 0.15)
    gust = sweep(noise(0.8), 600, 3000, 0.7) * shape(length(0.8), 0.2, 0.55)
    return (mix((gust, 0, 0.7), (leaves, 0, 0.5), (chime, 0.05, 0.4)),
            mix((pitched(gust, 0.6), 0, 0.9), (leaves, 0.1, 0.6), (leaves, 0.5, 0.5), (chord(1.4, (523, 784, 1046.5, 1568), 0.5), 0.1, 0.6)),
            mix((band(noise(0.15), 1500, 8000) * decay(length(0.15), 0.03), 0, 1), (chime[:length(0.3)], 0, 0.5)),
            leaves * 0.4)


def el_water():
    def splash(seconds):
        n = length(seconds)
        body = sweep(noise(seconds), 3500, 500, 0.8, 0.6) * shape(n, 0.02, seconds - 0.02, power=1.8)
        drops = np.zeros(n)
        for k in range(int(seconds * 22)):
            blip = tone(np.linspace(rng.uniform(500, 1400), rng.uniform(900, 2600), length(0.04))) * decay(length(0.04), 0.012)
            at = length(rng.uniform(0, seconds - 0.05))
            drops[at:at + len(blip)] += blip
        return mix(body, (drops, 0, 0.35))
    surge = sweep(noise(1.6), 200, 2200, 0.9) * shape(length(1.6), 0.6, 0.9)
    return (splash(0.7), mix((surge, 0, 1), (splash(1.0), 0.55, 0.9), (tone(np.linspace(80, 35, length(0.8))) * decay(length(0.8), 0.2), 0.6, 0.8)),
            splash(0.3), band(noise(1.5), 200, 1500) * shape(length(1.5), 0.6, 0.8) * (0.7 + 0.3 * np.sin(2 * np.pi * 1.3 * clock(1.5))))


def el_tech():
    def blip(f0, f1, seconds):
        n = length(seconds)
        return np.sign(tone(np.linspace(f0, f1, n))) * shape(n, 0.004, seconds, power=1.2) * 0.5
    servo = band(np.sign(tone(np.linspace(140, 420, length(0.4)))), 300, 4000) * shape(length(0.4), 0.1, 0.25)
    cast = mix((blip(1800, 600, 0.12), 0, 0.8), (servo, 0.02, 0.5), (band(noise(0.2), 3000, 10000) * decay(length(0.2), 0.04), 0, 0.5))
    big = mix((servo, 0, 0.8), (pitched(servo, 0.5), 0.1, 0.8), (blip(300, 60, 0.6), 0.45, 1), (band(noise(1.0), 80, 6000) * decay(length(1.0), 0.22), 0.45, 1))
    return (cast, big, mix((blip(900, 200, 0.1), 0, 0.8), (band(noise(0.08), 2000, 9000) * decay(length(0.08), 0.015), 0, 0.8)),
            band(np.sign(tone(np.full(length(1.5), 60))), 100, 1200) * shape(length(1.5), 0.5, 0.9) * 0.4)


def el_blood():
    squelch = band(noise(0.35), 150, 1800) * shape(length(0.35), 0.01, 0.33, power=1.6) * (0.5 + 0.5 * np.sin(2 * np.pi * 38 * clock(0.35)))
    pulse = tone(np.linspace(75, 45, length(0.25))) * decay(length(0.25), 0.07)
    slash = whoosh(0.25, 900, 3500, 0.05, 0.4)
    return (mix((slash, 0, 0.8), (squelch, 0.04, 0.7)),
            mix((pulse, 0, 1), (pulse, 0.32, 0.9), (pulse, 0.6, 1), (pitched(squelch, 0.6), 0.6, 0.9), (sweep(noise(1.2), 300, 2500, 0.8) * shape(length(1.2), 0.7, 0.4), 0, 0.5)),
            mix((squelch[:length(0.2)], 0, 1), (pulse, 0, 0.7)),
            mix((pulse, 0, 0.5), (pulse, 0.75, 0.5)))


def el_time():
    def tick(f):
        return ring(0.05, [(f, 1), (f * 2.7, 0.5)], 0.008)
    ticks = mix(*[(tick(2600 if k % 2 else 2100), 0.11 * k, 1 - 0.08 * k) for k in range(6)])
    swell = chord(0.7, (392, 587.3, 784), 0.25)[::-1]
    cast = mix((ticks, 0, 0.8), (swell, 0, 0.6))
    gong = ring(1.8, [(196, 1), (392.5, 0.7), (587, 0.5), (830, 0.4), (1175, 0.3)], 0.6)
    big = mix((pitched(swell, 0.5), 0, 0.8), (gong, 1.2, 1), (ticks, 0.2, 0.5))
    return (cast, big, mix((tick(1700), 0, 1), (tone(np.linspace(400, 150, length(0.2))) * decay(length(0.2), 0.05), 0, 0.7)),
            mix(*[(tick(2100), 0.5 * k, 0.5) for k in range(3)]))


ELEMENT_SOUNDS = {
    "wind": el_wind, "fire": el_fire, "ice": el_ice, "storm": el_storm, "dark": el_dark, "earth": el_earth,
    "light": el_light, "cosmos": el_cosmos, "arcane": el_arcane, "nature": el_nature, "water": el_water,
    "tech": el_tech, "blood": el_blood, "time": el_time,
}
ELEMENTS = {  # element of a weapon: sound family and pitch
    "wind": ("wind", 1), "fire": ("fire", 1), "ice": ("ice", 1), "storm": ("storm", 1), "dark": ("dark", 1),
    "shadow": ("dark", 1.2), "earth": ("earth", 1), "light": ("light", 1), "primal": ("light", 0.8),
    "cosmos": ("cosmos", 1), "arcane": ("arcane", 1), "rune": ("arcane", 0.85), "dragon": ("fire", 0.8),
    "nature": ("nature", 1), "water": ("water", 1), "tech": ("tech", 1), "energy": ("tech", 1.2),
    "blood": ("blood", 1), "time": ("time", 1),
}


# ---------------------------------------------------------------- shared sounds

def shared():
    n = length(0.3)
    rise = sweep(noise(0.3), 300, 3000, 0.6) * (np.linspace(0, 1, n) ** 2)
    long_rise = sweep(noise(0.75), 150, 5000, 0.6) * (np.linspace(0, 1, length(0.75)) ** 2.5)
    hum = tone(np.linspace(80, 320, length(0.75))) * (np.linspace(0, 1, length(0.75)) ** 2) * 0.6
    sting = chord(0.5, (1568, 2093, 2637), 0.1)
    fanfare = mix(*[(chord(0.5, (f, f * 1.5), 0.2), 0.09 * k, 1) for k, f in enumerate((523, 659, 784, 1046.5))])
    low = tone(np.linspace(70, 30, length(1.2))) * decay(length(1.2), 0.35)
    return {
        "crit": mix((band(noise(0.05), 2500, 13000) * decay(length(0.05), 0.007), 0, 1), (sting, 0, 0.6),
                    (tone(np.linspace(240, 70, length(0.15))) * decay(length(0.15), 0.035), 0, 0.9)),
        "charge": rise,
        "ult_charge": mix(long_rise, hum),
        "ult_end": tail(mix((sweep(noise(0.9), 3000, 200, 0.7) * shape(length(0.9), 0.02, 0.88), 0, 0.7), (chord(0.9, (392, 587.3), 0.3), 0, 0.4)), 0.4, 0.3),
        "dash": whoosh(0.2, 600, 3200, 0.04, 0.3),
        "kill": mix((band(noise(0.25), 800, 6000) * decay(length(0.25), 0.05), 0, 0.8), (chord(0.35, (784, 1175), 0.1), 0.03, 0.5)),
        "reakcja": mix((band(noise(0.06), 1500, 12000) * decay(length(0.06), 0.008), 0, 1), (low[:length(0.6)], 0, 1),
                       (chord(0.8, (659, 988, 1319), 0.25), 0.04, 0.6), (sweep(noise(0.7), 400, 5000, 0.7) * shape(length(0.7), 0.05, 0.6), 0, 0.6)),
        "poziom": fanfare,
        "odkrycie_start": tail(mix((sweep(noise(2.6), 150, 2500, 0.8) * (np.linspace(0, 1, length(2.6)) ** 2), 0, 0.7),
                                   (tone(np.linspace(55, 220, length(2.6))) * (np.linspace(0, 1, length(2.6)) ** 2), 0, 0.6),
                                   (chord(2.6, (220, 330), 2.0)[::-1], 0, 0.4)), 0.3, 0.2),
        "odkrycie_blysk": tail(mix((band(noise(0.06), 1500, 13000) * decay(length(0.06), 0.008), 0, 1), (low[:length(0.7)], 0, 0.9),
                                   (fanfare, 0.05, 0.7), (band(noise(1.0), 5000, 13000) * decay(length(1.0), 0.3), 0, 0.3)), 0.5, 0.3),
        "odkrycie_wielkie": tail(mix((band(noise(0.08), 1000, 13000) * decay(length(0.08), 0.01), 0, 1), (low, 0, 1),
                                     (chord(2.2, (261.6, 392, 523.3, 784, 1046.5), 0.8), 0.04, 0.8), (fanfare, 0.25, 0.6),
                                     (band(noise(2.0), 5000, 13000) * decay(length(2.0), 0.6), 0, 0.3),
                                     (sweep(noise(1.5), 6000, 300, 0.7) * shape(length(1.5), 0.02, 1.4), 0, 0.5)), 0.7, 0.3),
    }


# ---------------------------------------------------------------- output

def encode(name, sound):
    data = (finish(np.asarray(sound, dtype=float)) * 32767).astype("<i2").tobytes()
    path = os.path.join(OUT, name + ".ogg")
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "3", "-map_metadata", "-1", "-bitexact", path], input=data, check=True)
    return len(sound) / SR


def build():
    os.makedirs(OUT, exist_ok=True)
    for old in glob.glob(os.path.join(OUT, "*.ogg")):
        os.remove(old)
    made = {}
    for family, (swing, hit, equip) in FAMILIES.items():
        for i in range(3):
            made[f"{family}_swing{i + 1}"] = swing(i)
        made[f"{family}_heavy"] = heavy_of(swing)()
        for i in range(2):
            made[f"{family}_hit{i + 1}"] = hit(i)
        made[f"{family}_equip"] = equip()
    for family, maker in ELEMENT_SOUNDS.items():
        for part, sound in zip(("cast", "big", "hit", "hum"), maker()):
            made[f"el_{family}_{part}"] = tail(sound, 0.3, 0.18) if part in ("cast", "big") else sound
    made.update(shared())
    lengths = {name: encode(name, sound) for name, sound in made.items()}

    def entry(file, pitch=1.0, volume=1.0):
        return {"name": "mchosting:legendy/" + file, "pitch": round(pitch, 3), "volume": volume}

    with open(WEAPONS, encoding="utf-8") as f:
        weapons = yaml.safe_load(f)
    events = {}
    for wid, spec in weapons.items():
        family = KINDS[spec["kind"]]
        element, shift = ELEMENTS[spec["element"]]
        pitch = float(spec.get("pitch", 1))
        own = {
            "equip": [entry(family + "_equip", pitch)],
            "unequip": [entry(family + "_equip", pitch * 0.8, 0.7)],
            "idle": [entry(f"el_{element}_hum", shift, 0.4)],
            "charge": [entry("charge", pitch)],
            "swing_1": [entry(family + "_swing1", pitch)],
            "swing_2": [entry(family + "_swing2", pitch)],
            "swing_3": [entry(family + "_swing3", pitch)],
            "heavy_attack": [entry(family + "_heavy", pitch)],
            "impact": [entry(family + "_hit1", pitch), entry(family + "_hit2", pitch)],
            "critical_hit": [entry("crit", pitch)],
            "skill_1": [entry(f"el_{element}_cast", shift)],
            "skill_2": [entry(f"el_{element}_cast", shift * 0.84)],
            "element_hit": [entry(f"el_{element}_hit", shift)],
            "ultimate_charge": [entry("ult_charge", pitch)],
            "ultimate_release": [entry(f"el_{element}_big", shift)],
            "ultimate_impact": [entry(f"el_{element}_hit", shift * 0.62)],
            "ultimate_end": [entry("ult_end", pitch)],
        }
        for event, sounds in own.items():
            events[f"legendy.bron.{wid}.{event}"] = {"sounds": sounds}
    for name in ("dash", "kill", "reakcja", "poziom", "odkrycie_start", "odkrycie_blysk", "odkrycie_wielkie"):
        events["legendy.walka." + name] = {"sounds": [entry(name)]}

    index = os.path.join(ROOT, "audio", "sounds.json")
    with open(index, encoding="utf-8") as f:
        book = json.load(f)
    book = {key: value for key, value in book.items() if not key.startswith("legendy.bron.") and not key.startswith("legendy.walka.")}
    book.update(events)
    with open(index, "w", encoding="utf-8") as f:
        json.dump(book, f, indent=2, ensure_ascii=False)
        f.write("\n")
    return made, lengths


if __name__ == "__main__":
    if len(sys.argv) > 1:
        load_refs(sys.argv[1])
    made, lengths = build()
    total = sum(os.path.getsize(p) for p in glob.glob(os.path.join(OUT, "*.ogg")))
    print(len(made), "sounds,", total // 1024, "KB,", len(REFS), "reference recordings used")
    for name in sorted(made):
        sound = finish(np.asarray(made[name], dtype=float))
        peak = int(np.argmax(np.abs(sound))) / SR * 1000
        print(f"  {name:22s} {lengths[name] * 1000:5.0f} ms  peak at {peak:4.0f} ms")
