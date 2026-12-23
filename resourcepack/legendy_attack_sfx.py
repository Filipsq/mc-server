"""Sounds of the weapons' own attacks (`sfx:` in bronie.yml, walka/dzwieki.yml).

legendy_sfx.py gives every weapon the shared layers of its family and element. Here each attack gets recordings
of its own: the Titan's Hammer rings like a hammer, breaks stone and shakes the ground; the Phoenix Sword cuts,
burns and cries.

A sound is mixed from three sources:

    takes       short generated recordings, kept in audio/ataki_zrodla/<name>_<k>.mp3 (TAKES below says how they
                were ordered; `--record` orders the missing ones from ElevenLabs, key in ELEVENLABS_API_KEY)
    references  Fiq's recordings, when their folder is given (they are not in the repository)
    synthesis   the transient and the low thud, which decide how heavy a blow feels, and tails

The takes sound big on their own, but most of their energy sits below 120 Hz, where small speakers play nothing.
So every take is cut into parts, its lows are turned down and its stone, metal or fire is turned up.

    python3 legendy_attack_sfx.py [folder with reference .wav files]      build audio/legendy/atak and sounds.json
    python3 legendy_attack_sfx.py --measure [folder]                      the same, plus a table of measurements
    python3 legendy_attack_sfx.py --record                                order the takes that are missing

Files follow the rules of legendy_sfx.py: mono OGG Vorbis, 44.1 kHz, the loudest 50 ms at -13 dBFS, peaks under
-1 dBFS. The first loud moment of a blow is at 0 ms; a swing is loudest at the time given in SWINGS, because
dzwieki.yml starts it that much before the contact.
"""

import importlib
import json
import os
import subprocess
import sys
import zlib

import numpy as np

import legendy_sfx as sfx
from legendy_sfx import SR, band, chord, clock, cut, decay, echo, fm, length, mix, noise, pitched, ring, shape, tail

SOURCES = os.path.join(sfx.ROOT, "audio", "ataki_zrodla")
OUT = os.path.join(sfx.ROOT, "audio", "legendy", "atak")
OURS = "legendy.atak."

# name: (seconds, text of the order, takes in use)
TAKES = {
    "szurniecie": (0.7, "Heavy iron sledgehammer dragged off a rough stone floor, one short gritty metal scrape, close, dry, no "
                        "voice", (0, 1, 2)),
    "zamach": (0.6, "Very heavy deep whoosh of a giant war hammer swinging through the air, low pitched, thick air "
                    "displacement, single swing, dry, game sound effect", (2,)),
    "uderzenie": (1.4, "Huge stone war hammer smashing into rocky ground, one single deep heavy impact, cracking stone, "
                       "short debris tail, dry, cinematic game sound effect", (0, 1, 2)),
    "zamiatanie": (1.0, "Massive hammer sweeping sideways through dirt and stones, hard blunt hit then gravel and rocks "
                        "spraying, short, dry, game sound effect", (0, 1)),
    "trzask": (1.8, "Ground splitting open under a giant hammer blow, enormous rock crack, deep boom, stone slabs "
                    "breaking apart, cinematic game sound effect", (1, 2)),
    "kolos_w_dol": (0.8, "Gigantic heavy object falling fast from the sky, deep descending whoosh rushing closer and "
                         "louder, cut before impact, game sound effect", (0, 1)),
    "kolos": (2.0, "Colossal metal and stone hammer slamming into the earth, titanic impact with low metallic gong "
                   "resonance and ground boom, cinematic game sound effect", (0, 1)),
    "kly": (1.4, "Sharp stone spikes bursting out of the ground one after another, fast rock cracking and grinding "
                 "eruption, game sound effect", (0, 1)),
    "fala": (2.0, "Seismic shockwave racing away along the ground, deep boom at the start then rocks cracking and "
                  "rumbling into the distance, game sound effect", (0,)),
    "wyrwanie": (0.9, "Big boulders ripped out of the ground by magic, stone grinding and dirt tearing, rising rumble, "
                      "game sound effect", (0, 1)),
    "odbicie": (0.9, "Giant metal hammer batting a big boulder away, one single hard clack of metal on stone with a deep "
                     "punch, dry, game sound effect", (0, 2)),
    "glaz": (1.2, "Large boulder hitting the ground and shattering into pieces, stone explosion, rubble, dry, game sound "
                  "effect", (0, 1, 2)),
    "trzesienie_start": (1.6, "Ancient earth magic awakening, deep trembling ground rumble with glowing rune hum rising, "
                              "game ultimate ability charge, sound effect", (1, 2)),
    "trzesienie": (1.6, "Giant hammer falling from the sky and crashing into the ground, earthquake impact, deep boom, "
                        "stone cracking, cinematic game sound effect", (0, 2)),
    "trzesienie_final": (3.2, "The biggest titanic hammer impact, world shaking sub bass boom, ground exploding, huge "
                              "rocks breaking, long rumbling tail, cinematic game ultimate, sound effect", (0,)),
    "gruz": (2.2, "Rocks and gravel debris raining down and settling on the ground after an explosion, no boom, game "
                  "sound effect", (0, 1, 2)),
    "kowadlo": (0.9, "Blacksmith hammer hitting a big anvil once, hard bright metal clang, short ring, close, dry", (0, 1)),
    "mlot": (0.8, "One single sledgehammer strike on a thick steel plate, heavy metallic clank, close, dry", (0, 1, 2)),
    "mlot_kamien": (0.9, "One single sledgehammer strike breaking a concrete block, sharp crack and heavy thud, bits of "
                         "stone falling, close, dry", (0, 1)),
    "kamien_pek": (0.8, "One single loud rock crack, thick stone slab snapping in half, sharp, close, dry", (0, 1, 2)),
    "ciecie": (0.7, "Fast sharp sword slash with a burst of flame trailing the blade, steel swish and fire whoosh, "
                    "single swing, dry, game sound effect", (0, 1, 2)),
    "i_trafienie": (0.6, "Sharp sword blade cutting a body with a short burn sizzle, crisp slash impact, very short, dry, "
                         "close, game sound effect", (0, 1, 2)),
    "skrzydla": (1.0, "Huge burning phoenix wings clapping together once, powerful feathered wing flap with roaring fire "
                      "whoosh, game sound effect", (1, 2)),
    "spadek": (0.8, "Fire bird diving down fast from the sky, piercing hawk screech with rushing flame whoosh, getting "
                    "louder, cut before impact, game sound effect", (0, 1)),
    "wybuch_maly": (1.4, "Short fiery explosion on impact, bright fireball burst with punchy low hit and crackling "
                         "flames, game sound effect", (0, 1)),
    "iskra": (0.6, "Flame igniting on a steel sword blade, quick fire whoosh ignition with a soft metallic ring, short, "
                   "game sound effect", (1,)),
    "miecz_w_dol": (0.8, "Giant flaming sword falling from the sky, descending whoosh with ringing steel and fire, "
                         "getting louder, cut before impact, game sound effect", (0, 1)),
    "wbicie": (1.2, "Giant sword stabbing deep into stone ground, hard metallic thunk with ringing blade vibration and "
                    "small flames, game sound effect", (1, 2)),
    "kwiat": (2.0, "Big fire explosion blooming outward, deep whoomph and roaring flames, bright magical burst, cinematic "
                   "game sound effect", (0, 1)),
    "fala_ognia": (1.6, "Wave of fire launched forward, powerful flame whoosh rushing away along the ground, burning trail "
                        "crackling, game sound effect", (0, 2)),
    "doskok": (1.1, "Fast dash as a flaming bird, explosive fire whoosh with one strong wing beat rushing past, game sound "
                    "effect", (0, 1)),
    "wzlot": (1.6, "Phoenix rising from fire, flames building up and swelling with a majestic bird of prey cry, game "
                   "ultimate charge, sound effect", (0, 2)),
    "lot": (2.0, "Giant phoenix flying past, long eagle cry with roaring flames and heavy wing beats, cinematic, game "
                 "sound effect", (1, 2)),
    "wybuch": (3.4, "Enormous phoenix fire explosion, massive deep boom, roaring firestorm with a fading majestic bird cry "
                    "and embers, cinematic game ultimate, sound effect", (0, 2)),
    "jastrzab": (2.0, "Red-tailed hawk scream, one long hoarse descending kee-eeeer cry, natural bird of prey, close, no "
                      "background noise", (0, 1, 2)),
    "feniks": (1.6, "Fantasy giant bird monster roar screech, wyvern like, raspy and majestic, single cry, no music", (0, 1, 2)),
    "ogien": (1.4, "Short flamethrower burst, bright roaring and crackling flames, close, dry, starts at once and dies "
                   "down", (0, 1, 2)),
    "smagniecie": (0.8, "Fast fire whoosh passing by, one single quick burning swoosh from left to right, close, no explosion",
                   (0, 1, 2)),
    "pioro": (0.7, "One single strong wing flap of a huge bird, feathers cutting the air, close, dry", (0, 1, 2)),
}
INFLUENCE = (0.45, 0.6, 0.35)  # how closely take 0, 1 and 2 follow the text

# When a swing has to be loudest, in seconds from the start of its file: dzwieki.yml starts it that much before the
# contact. `--measure` names the files that miss it.
SWINGS = {"terron_zamach": 0.2, "terron_kolos_w_dol": 0.4, "ignar_ciecie": 0.15, "ignar_skrzydla": 0.2,
          "ignar_spadek": 0.25, "ignar_miecz_w_dol": 0.3, "ignar_wzlot": 0.85}


# ---------------------------------------------------------------- sources

LOADED = {}


def take(name, k):
    """One generated recording, mono."""
    key = f"{name}_{k}"
    if key not in LOADED:
        raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", os.path.join(SOURCES, key + ".mp3"), "-ac", "1",
                              "-ar", str(SR), "-f", "f32le", "-"], capture_output=True, check=True).stdout
        LOADED[key] = np.frombuffer(raw, dtype="<f4").astype(float)
    return LOADED[key].copy()


def record():
    """Orders the takes that are not on disk yet."""
    os.makedirs(SOURCES, exist_ok=True)
    for name, (seconds, text, used) in [take for part in [sys.modules[__name__], *parts()] for take in part.TAKES.items()]:
        for k in used:
            path = os.path.join(SOURCES, f"{name}_{k}.mp3")
            if os.path.exists(path):
                continue
            order = json.dumps({"text": text, "duration_seconds": seconds, "prompt_influence": INFLUENCE[k]})
            subprocess.run(["curl", "-sS", "--fail", "-o", path, "-H", "Content-Type: application/json",
                            "-H", "xi-api-key: " + os.environ["ELEVENLABS_API_KEY"], "-d", order,
                            "https://api.elevenlabs.io/v1/sound-generation?output_format=mp3_44100_128"], check=True)
            print("recorded", name, k)


def theirs(part, start, end, peak=None):
    """A part of one of Fiq's recordings; silence when the folder was not given, so the mix still works."""
    for name, data in sfx.REFS.items():
        if part in name:
            piece = data[length(start):length(end)].copy()
            return soft(piece) if peak is None else at_peak(soft(piece), peak)
    return np.zeros(length(0.05))


# ---------------------------------------------------------------- cutting and filtering

def soft(x, into=0.003, out=0.03):
    """Short ramps at both ends, so that a cut does not click."""
    x = np.array(x, dtype=float)
    a, b = min(len(x), length(into)), min(len(x), length(out))
    x[:a] *= np.linspace(0, 1, a)
    x[-b:] *= np.linspace(1, 0, b)
    return x


def piece(x, start, end, out=0.05):
    """The part of a recording between two moments, starting hard and ending softly."""
    return soft(x[length(start):length(end)], 0.001, out)


def eq(x, *points):
    """Gain in dB at given frequencies, with straight lines between them on a logarithmic scale."""
    size = len(x) + length(0.1)  # room after the sound, so that nothing wraps around to its other end
    freq = np.maximum(np.fft.rfftfreq(size, 1 / SR), 1)
    gain = np.interp(np.log(freq), [np.log(f) for f, _ in points], [db for _, db in points])
    return soft(np.fft.irfft(np.fft.rfft(x, size) * 10 ** (gain / 20), size)[:len(x)], 0.0005, 0.04)


def dull(x, first, last, curve=0.7):
    """A low-pass whose edge glides from `first` to `last` Hz: something that moves away."""
    size, hop = 1024, 256
    window = np.hanning(size)
    padded = np.concatenate([np.zeros(size), x, np.zeros(size)])
    out = np.zeros(len(padded))
    freq = np.fft.rfftfreq(size, 1 / SR)
    for at in range(0, len(padded) - size, hop):
        t = min(1.0, max(0.0, (at - size / 2) / max(1, len(x)))) ** curve
        edge = first * (last / first) ** t
        out[at:at + size] += np.fft.irfft(np.fft.rfft(padded[at:at + size] * window) / (1 + (freq / edge) ** 4), size) * window
    return out[size:size + len(x)] / 1.5


def power(x, window=0.02):
    """Loudness over time: RMS of a sliding window."""
    w = length(window)
    return np.sqrt(np.maximum(0, np.convolve(x * x, np.ones(w) / w, "same")))


def level(x, db):
    """Sets how loud a layer is: RMS of its loudest 20 ms, in dB against the other layers."""
    return x * 10 ** (db / 20) / max(1e-9, power(x).max())


def at_peak(x, seconds):
    """Moves a sound so that it is loudest at the given moment; what sticks out in front is cut."""
    lead = length(seconds) - int(power(x).argmax())
    return np.concatenate([np.zeros(lead), x]) if lead >= 0 else soft(x[-lead:], 0.02)


def bend(x, first, last):
    """Plays a sound with a pitch that glides from `first` to `last`: a cry that falls."""
    steps = np.geomspace(first, last, int(len(x) / np.sqrt(first * last)))
    at = np.cumsum(steps)
    return np.interp(at[at < len(x) - 1], np.arange(len(x)), x)


def wander(x, depth, rate):
    """A pitch that never stands still: wind and voices waver, machines do not. `depth` 0.05 is about a semitone."""
    n = len(x)
    points = np.cumsum(sfx.rng.normal(size=max(4, int(n / SR * rate) + 3)))
    points -= np.linspace(points[0], points[-1], len(points))
    way = np.interp(np.linspace(0, len(points) - 1, n), np.arange(len(points)), points / max(1e-9, np.abs(points).max()))
    way = np.convolve(way, np.ones(length(0.05)) / length(0.05), "same")
    at = np.cumsum(1 + depth * way)
    return np.interp(at * (n - 1) / at[-1], np.arange(n), x)


def flip(x):
    """A sound played backwards: an impact becomes something that rushes closer."""
    return soft(x[::-1], 0.03, 0.004)


def even(x, window=0.08):
    """Takes the ups and downs out of a recording, so that a `rise` made of it is loudest where it should be."""
    loud = power(x, window)
    return x / np.maximum(loud, loud.max() * 0.15)


def rise(x, top, fall=0.08, curve=2.0):
    """An envelope that grows up to `top` seconds and then drops away within `fall`."""
    t = np.arange(len(x)) / SR
    return x * np.where(t < top, (t / top) ** curve, np.exp(-(t - top) / (fall / 3)))


def drive(x, amount):
    """Soft saturation. It adds overtones to a low thud, so speakers without a subwoofer still play it."""
    x = x / max(1e-9, np.max(np.abs(x)))
    return np.tanh(x * amount) / np.tanh(amount)


def stack(*layers):
    """Mixes (sound, start in seconds, loudness in dB)."""
    return mix(*[(level(sound, db), start, 1) for sound, start, db in layers])


# ---------------------------------------------------------------- shared pieces of a blow

def tick(lo=1800, hi=9000, time=0.004):
    """The very first moment of a contact."""
    return sfx.click(lo, hi, time)


def thud(freq, time):
    """The weight of a blow: a short low tone and low noise. The tone hardly drops, or it would sound like a drum."""
    n = length(time * 5)
    t = np.arange(n) / SR
    body = drive(sfx.tone(freq * (1 + 0.7 * np.exp(-t / 0.011))) * decay(n, time), 2.6)
    earth = band(sfx.rng.standard_normal(n), freq * 0.8, freq * 3.2) * decay(n, time * 0.8)
    return soft(level(body, 0) + level(earth, -2), 0.001, time)


def hammer(k, size, seconds, ringing=0.16):
    """A steel hammer head. `size` 1 is a sledgehammer, 0.45 the head of a titan; `ringing` is how long it sings."""
    clang = eq(pitched(take("kowadlo", k % 2), size), (50, -24), (140, -8), (300, 0), (5000, 0), (12000, -8))
    head = eq(pitched(take("mlot", k), size), (50, -24), (140, -8), (300, 0), (5000, 0), (12000, -6))
    head = head * (0.25 * decay(len(head), ringing * 2) + 0.75 * decay(len(head), ringing * 0.5))
    return cut(stack((clang, 0, 0), (head, 0, -4)), seconds, 0.7)


def slam(seconds):
    """The deep blow of Fiq's recording, without the sword in front of it."""
    return eq(theirs("designed-impact", 0.262, 0.262 + seconds), (45, -14), (100, -3), (300, 3), (2000, 6), (9000, 0))


def snap(k, pitch=1.0, dark=0):
    """One crack of a stone slab."""
    start, end = ((0.19, 0.42), (0.0, 0.12), (0.34, 0.6))[k % 3]
    return eq(pitched(piece(take("kamien_pek", k % 3), start, end), pitch), (60, -18), (200, 0), (3000, -dark / 2), (9000, -dark))


def rubble(k, start, end, dark=0):
    """Falling stones."""
    return eq(piece(take("gruz", k), start, end, 0.4), (80, -20), (300, 0), (2500, -4 - dark / 2), (6000, -9 - dark), (14000, -20 - dark))


STONE = ((40, -26), (80, -12), (160, -4), (400, 3), (1200, 9), (4000, 9), (10000, 4))
FLAME = ((40, -22), (90, -9), (200, -1), (500, 4), (1500, 8), (4000, 7), (10000, 0))
AIR = ((40, -22), (90, -8), (200, 0), (600, 6), (2000, 5), (6000, 0), (14000, -8))


def flames(k, start, end, pitch=1.0):
    """Roaring fire. It lives between 200 Hz and 3 kHz; with more hiss on top it sounds like breaking glass."""
    return eq(pitched(piece(take("ogien", k), start, end, 0.25), pitch), (60, -20), (150, -5), (400, 0), (1200, 3), (3000, 1), (6000, -5), (12000, -12))


def swoosh(k, pitch, peak):
    """Fire that flies past, loudest at `peak` seconds."""
    return at_peak(eq(pitched(take("smagniecie", k), pitch), *FLAME), peak)


def fire(seconds, first=0, pitch=1.0):
    """Roaring fire of any length: the takes laid over one another, so that no gap is heard between them."""
    step, out, k = 0.72, [], first
    while step * len(out) < seconds:
        lap = flames(k % 3, 0.04, 0.96, pitch)
        ramp = length(0.16 / pitch)
        if out:
            lap[:ramp] *= np.linspace(0, 1, ramp)
        out.append((lap / max(1e-9, power(lap).max()), step / pitch * len(out), 1))
        k += 1
    return cut(mix(*out), seconds, 0.25)


def embers(seconds, count, bunch=1.6):
    """Wood and sparks that crackle in a fire: short dull pops of very different strength."""
    return sfx.grains(seconds, count, lambda k: sfx.click(500 + 350 * (k % 4), 3200 + 700 * (k % 5), 0.002 + 0.0016 * (k % 3))
                      * sfx.rng.uniform(0.15, 1) ** 2, bunch)


# ---------------------------------------------------------------- TERRON, the Titan's Hammer

def terron_unos(i):
    scrape = eq(pitched(take("szurniecie", i), (0.92, 1, 1.08)[i]), (60, -20), (150, -6), (400, 0), (2500, 1), (7000, -5), (14000, -16))
    scrape = scrape[:length(0.45)] * shape(length(0.45), 0.09, 0.32, 0.04, 1.3)[:len(scrape)]
    weight = band(noise(0.4), 45, 130) * shape(length(0.4), 0.12, 0.28)
    return cut(stack((scrape, 0, 0), (weight, 0, -8), (hammer(i, 0.8, 0.16, 0.05), 0, -13)), 0.45, 0.4)


def terron_zamach(i):
    swing = at_peak(pitched(eq(take("zamach", 2), (40, -16), (80, -6), (200, 0), (600, 8), (1500, 9), (5000, 6)), (1, 0.93, 1.07)[i]), 0.2)
    wind = at_peak(sfx.sweep(noise(0.52), 150, 560 + 60 * i, 0.75) * shape(length(0.52), 0.2, 0.3), 0.2)
    gust = eq(theirs("wind-magic-5", 0.08, 0.75, 0.2), (60, -18), (200, 0), (2500, 0), (7000, -6))
    return cut(stack((swing, 0, 0), (wind, 0, -2), (gust, 0, -4)), 0.5, 0.45)


def terron_uderzenie(i):
    body = eq(take("uderzenie", (1, 2, 0)[i]), *STONE)
    stone = eq(take("mlot_kamien", 1), (60, -14), (150, 0), (3000, 2), (9000, 0))
    blow = stack((tick(), 0, -4), (thud((62, 57, 66)[i], 0.1), 0, 0), (hammer((0, 2, 1)[i], (0.6, 0.54, 0.66)[i], 0.6), 0, -2),
                 (pitched(stone, (1, 0.92, 1.1)[i]), 0, -2), (body, 0, -3), (slam(0.8), 0, -4), (snap(i), 0.03, -7), (rubble(i, 0.05, 0.95, 4), 0.08, -18))
    return cut(tail(blow, 0.2, 0.12), 1.1, 0.5)


def terron_trafienie(i):
    punch = theirs("universfield-punch", (0.17, 0.08, 0.17)[i], (0.42, 0.165, 0.42)[i])
    crunch = piece(take("mlot_kamien", 0), 0.045, 0.3)
    plate = hammer((2, 0, 1)[i], (0.95, 0.86, 1.04)[i], 0.2, 0.07)
    return cut(stack((tick(1200, 6000, 0.003), 0, -5), (thud((84, 76, 92)[i], 0.045), 0, -1), (eq(punch, (50, -12), (120, 0), (6000, 0)), 0, 0),
                     (crunch, 0.004, -4), (plate, 0, -5)), 0.34, 0.5)


def terron_zamiatanie(i):
    dirt = eq(take("zamiatanie", (1, 0)[i]), (60, -26), (200, -10), (500, 0), (3000, -2 * i), (9000, -10 - 6 * i), (15000, -22))
    wind = sfx.sweep(noise(0.6), 900, 260, 0.6) * shape(length(0.6), 0.02, 0.5)
    blow = stack((tick(), 0, -5), (thud((66, 72)[i], 0.08), 0, -1), (hammer((2, 0)[i], 0.7, 0.45, 0.12), 0, -4),
                 (eq(take("mlot_kamien", 1), (60, -14), (150, 0)), 0, -3), (dirt, 0.01, -3), (wind, 0, -9),
                 (rubble(i, 0.05, 0.9), 0.1, -11), (snap(1, 1.2), 0.09, -11))
    return cut(blow, 0.95, 0.5)


def terron_trzask(i):
    order = ((1, 0, 0), (2, 0.055, -2), (0, 0.13, -1), (1, 0.21, -4), (2, 0.3, -6), (0, 0.4, -8))
    cracks = [(snap(k + i, 0.86 - 0.05 * n, n), start, db) for n, (k, start, db) in enumerate(order)]
    blow = stack((tick(1500, 9000, 0.005), 0, -3), (thud((50, 46)[i], 0.18), 0, 1), (hammer((0, 2)[i], 0.5, 0.8, 0.2), 0, -4),
                 (eq(take("trzask", (2, 1)[i]), *STONE), 0, -3), (eq(take("uderzenie", 1), *STONE), 0.02, -4), (slam(1.2), 0, -4), *cracks,
                 (rubble(i, 0.05, 1.1, 3), 0.18, -12))
    return cut(tail(blow, 0.3, 0.16), 1.6, 0.45)


def terron_kolos_w_dol(i):
    fall = at_peak(flip(eq(piece(take("kolos_w_dol", 0), 0, 0.6), (40, -18), (90, -8), (200, 0), (600, 6), (2000, 8), (6000, 4))), 0.38)
    howl = rise(sfx.sweep(noise(0.6), 1500, 240, 0.4), 0.4)
    tone = rise(sfx.tone(np.geomspace(430, 120, length(0.6))), 0.4)
    return cut(stack((rise(fall, 0.4, 0.1, 0.6), 0, 0), (howl, 0, -2), (drive(tone, 2), 0, -13)), 0.52, 0.2)


def terron_kolos(i):
    blow = stack((tick(1400, 9000, 0.005), 0, -2), (thud(44, 0.22), 0, 1), (hammer(0, 0.42, 1.5, 0.34), 0, -1), (hammer(2, 0.55, 0.8, 0.2), 0.003, -4),
                 (eq(take("kolos", 0), *STONE), 0, -5), (eq(take("uderzenie", 1), *STONE), 0, -2), (slam(1.3), 0, -3), (snap(1, 0.8), 0, -1), (snap(0, 0.75), 0.07, -4),
                 (snap(2, 0.7), 0.16, -7), (rubble(1, 0.05, 1.2, 4), 0.15, -14))
    return cut(tail(blow, 0.35, 0.18), 1.8, 0.5)


def terron_kly(i):
    spikes = []
    for n in range(6):
        start, up = 0.055 * n, 0.8 + 0.09 * n
        spikes += [(snap(n, up), start, -1 - 0.7 * n), (thud(82 + 6 * n, 0.03), start, -4 - n)]
    grind = eq(take("kly", 1), (60, -18), (200, 0), (3000, 3))
    blow = stack(*spikes, (tick(), 0, -5), (grind, 0, -3), (eq(take("wyrwanie", 1), *STONE)[:length(0.5)], 0, -10),
                 (rubble(2, 0.05, 0.9), 0.2, -14))
    return cut(tail(blow, 0.2, 0.12), 1.15, 0.5)


def terron_fala(i):
    steps = []
    for n in range(11):
        start = 0.07 * n + 0.003 * n * n
        steps += [(snap(n, 0.95 - 0.02 * n, n), start, -1 - 1.0 * n), (thud(58 - n, 0.05), start, -7 - 1.2 * n)]
    run = dull(eq(take("fala", 0), *STONE), 9000, 700)
    blow = stack((tick(), 0, -4), (thud(50, 0.15), 0, 0), (hammer(2, 0.58, 0.6), 0, -4), (eq(take("uderzenie", 2), *STONE), 0, -3), (run, 0, -4), *steps,
                 (dull(rubble(2, 0.05, 1.6), 9000, 1600), 0.1, -10))
    return cut(tail(dull(blow, 16000, 1800, 1.2), 0.3, 0.15), 1.7, 0.45)


def terron_wyrwanie(i):
    grind = eq(np.concatenate([take("wyrwanie", 0)[:length(0.5)], take("wyrwanie", 1)[length(0.1):length(0.6)]]), *STONE)
    pull = rise(grind, 0.38, 0.5, 0.8)
    low = rise(band(noise(0.7), 40, 140), 0.4, 0.4, 1.2)
    out = [(snap(n, 0.9 + 0.06 * n), 0.06 + 0.12 * n, -2 - n) for n in range(3)]
    return cut(stack((pull, 0, 0), (low, 0, -6), *out, (rubble(1, 0.05, 0.6), 0.3, -12)), 0.85, 0.45)


def terron_odbicie(i):
    away = sfx.sweep(noise(0.6), 1100, 260, 0.45) * shape(length(0.6), 0.05, 0.5)
    plate = eq(take("odbicie", (2, 0)[i]), (60, -26), (140, -10), (300, 0), (1000, 3), (4000, -1), (9000, -8))
    blow = stack((tick(1500, 9000, 0.004), 0, -3), (thud((68, 74)[i], 0.08), 0, 0), (hammer((0, 1)[i], (0.74, 0.68)[i], 0.7, 0.3), 0, 1),
                 (plate, 0, -5), (eq(take("mlot_kamien", 1), (60, -14), (150, 0)), 0, -1), (snap(1, 1.1), 0.01, -3), (away, 0.05, -12),
                 (rubble(0, 0.05, 0.6), 0.08, -16))
    return cut(tail(blow, 0.15, 0.1), 0.8, 0.5)


def terron_glaz(i):
    body = eq(take("glaz", i), *STONE)
    blow = stack((tick(1500, 9000, 0.004), 0, -4), (thud(60 - 4 * i, 0.11), 0, 0), (snap(i, 0.9), 0, 0), (snap(i + 1, 0.8), 0.05, -3),
                 (body, 0, -1), (rubble(i, 0.05, 0.9, 2), 0.1, -11))
    return cut(tail(blow, 0.2, 0.1), 1.05, 0.5)


def terron_trzesienie_start(i):
    n = length(1.5)
    t = np.arange(n) / SR
    quake = eq(np.concatenate([take("trzesienie_start", 2)[:length(0.8)], take("trzesienie_start", 1)[length(0.3):length(1.0)]]), *STONE)
    runes = sum(np.sin(2 * np.pi * f * t + p) for f, p in ((110, 0), (110.8, 1), (165, 2), (220.6, 3), (330, 4), (441, 5)))
    runes = runes * (0.7 + 0.3 * np.sin(2 * np.pi * 9 * t)) * np.minimum(1, t / 0.7) ** 1.3
    growl = theirs("dark-magic-6", 0.0, 1.4)
    steps = [(thud(56, 0.045), 0.1 * k, -9 + 0.8 * k) for k in range(8)]
    cracks = [(snap(k, 0.8 + 0.05 * k, 3), 0.09 + 0.14 * k, -9 + k) for k in range(5)]
    return cut(stack((rise(quake, 0.7, 1.5, 0.6), 0, 0), (drive(runes, 1.5), 0, -9), (eq(growl, (50, -10), (150, 0), (900, 4)), 0, -9), *steps, *cracks,
                     (rubble(0, 0.05, 1.1, 3), 0.1, -12)), 1.3, 0.45)


def terron_trzesienie(i):
    body = eq(take("trzesienie", (2, 0, 2)[i]), *STONE)
    blow = stack((tick(1500, 9000, 0.005), 0, -3), (thud(52 - 3 * i, 0.14), 0, 1), (hammer((0, 2, 0)[i], (0.48, 0.5, 0.44)[i], 0.8, 0.2), 0, -2),
                 (body, 0, -5), (eq(take("uderzenie", (1, 2, 1)[i]), *STONE), 0, -2), (snap(i, 0.8), 0, -1), (snap(i + 1, 0.72), 0.06, -3),
                 (snap(i + 2, 0.9, 4), 0.14, -7), (rubble(i, 0.05, 0.9, 4), 0.1, -13))
    return cut(tail(blow, 0.25, 0.14), 1.15, 0.55)


def terron_trzesienie_final(i):
    cracks = [(snap(k, 0.8 - 0.02 * k, 0.6 * k), 0.045 * k + 0.008 * k * k, 1 - 0.8 * k) for k in range(10)]
    quake = eq(np.concatenate([take("trzesienie_final", 0), np.zeros(length(0.2))]), *STONE)
    roll = eq(take("trzask", 1), *STONE)
    blow = stack((tick(1200, 10000, 0.007), 0, 1), (thud(40, 0.36), 0, 2), (thud(48, 0.25), 0.34, -9), (hammer(0, 0.38, 2.0, 0.42), 0, -1),
                 (hammer(2, 0.5, 1.0, 0.2), 0.004, -3), (eq(take("uderzenie", 1), *STONE), 0, 1), (eq(take("glaz", 1), *STONE), 0.05, -2), (slam(1.6), 0, -2), (quake, 0, -7),
                 (roll, 0.12, -6), *cracks, (rubble(0, 0.05, 2.1), 0.25, -8), (rubble(1, 0.05, 1.8, 3), 0.5, -11))
    return cut(tail(blow, 0.6, 0.2), 3.0, 0.55)


def terron_gruz(i):
    stones = [(snap(k, 1.2 + 0.1 * (k % 3), 4), 0.12 + 0.21 * k + 0.05 * (k % 2), -8 - 1.5 * k) for k in range(7)]
    return cut(stack((rubble(0, 0.0, 2.1), 0, 0), (rubble(2, 0.0, 1.9, 3), 0.06, -4), *stones), 2.0, 0.6)


# ---------------------------------------------------------------- IGNAR, the Phoenix Sword

SLASHES = (("sword-slashes-pack", 4.22, 4.8), ("sword-slashes-pack", 0.74, 1.3), ("sword-slashes-pack", 5.63, 6.14))
CLASHES = (("sword-slashes-pack", 1.7, 2.02), ("sword-slashes-pack", 10.29, 10.62), ("sword-slashes-pack", 11.79, 12.12))
WING = ((50, -14), (120, 0), (500, 6), (2500, 9))


def slash(i, peak):
    """The steel of a cut: one of Fiq's sword recordings."""
    return eq(theirs(*SLASHES[i], peak), (80, -18), (300, 0), (9000, 0), (16000, -5))


def cry(hawk, start, end, first=1.0, last=0.86, beast=1):
    """The phoenix: the falling scream of a hawk over the hoarse voice of something much bigger."""
    high = band(bend(piece(take("jastrzab", hawk), start, end, 0.12), first, last), 900, 9000)
    deep = band(bend(piece(take("feniks", beast), max(0, 1.42 - (end - start)), 1.45, 0.1), first, last), 450, 5000)
    return cut(stack((high, 0, 0), (deep, 0, -3)), (end - start) / np.sqrt(first * last), 0.35)


def ignar_ciecie(i):
    blade = at_peak(eq(take("ciecie", i), (50, -22), (120, -9), (400, 2), (2000, 6), (8000, 0)), 0.15)
    gust = at_peak(eq(theirs("fire-magic-3", 0.05, 0.95), *FLAME), 0.19)
    return cut(stack((slash(i, 0.15), 0, 0), (blade, 0, -6), (gust, 0, -11), (swoosh(i, 1.15, 0.18), 0, -7)), 0.5, 0.4)


def ignar_trafienie(i):
    clash = eq(theirs(*CLASHES[i]), (100, -14), (400, 0), (8000, 0), (15000, -6))
    punch = theirs("universfield-punch", (0.08, 0.17, 0.08)[i], (0.165, 0.36, 0.165)[i])
    burn = eq(piece(take("i_trafienie", (1, 0, 2)[i]), 0.0, 0.3, 0.2), (300, -10), (1500, 0), (5000, -4), (12000, -14))
    return cut(stack((clash, 0, 0), (eq(punch, (60, -14), (160, 0), (5000, 3)), 0, -2), (thud((104, 96, 112)[i], 0.035), 0, -5), (burn, 0.012, -10)), 0.36, 0.5)


def ignar_skrzydla(i):
    clap = at_peak(eq(take("pioro", i), *WING), 0.2)
    other = at_peak(eq(pitched(take("pioro", 2), 0.86), *WING), 0.17)
    wings = at_peak(eq(take("skrzydla", (2, 1)[i]), *AIR), 0.2)
    gust = at_peak(eq(theirs("fire-magic-5", 0.05, 0.9), *FLAME), 0.22)
    roar = fire(0.8, 1 - i)
    return cut(stack((clap, 0, 0), (other, 0, -3), (wings, 0, -1), (thud(76, 0.06), 0.19, -4), (gust, 0, -4),
                     (roar * shape(len(roar), 0.2, 0.55), 0, -5), (embers(0.5, 14), 0.2, -14)), 0.8, 0.5)


def ignar_spadek(i):
    voice = cry((1, 0)[i], (0.1, 0.02)[i], (0.72, 0.64)[i], (1.16, 1.08)[i], 0.86)
    dive = rise(sfx.sweep(noise(0.6), 2400, 480, 0.45), 0.25, 0.12)
    fall = at_peak(flip(eq(piece(take("spadek", (1, 0)[i]), 0, 0.42), *AIR)), 0.23)
    return cut(stack((voice, 0, 0), (dive, 0, -7), (rise(fall, 0.25, 0.2, 0.8), 0, -4), (rise(fire(0.6, i, 1.15), 0.25, 0.25, 1.2), 0, -3)), 0.6, 0.45)


def ignar_wybuch_maly(i):
    body = eq(take("wybuch_maly", i), *FLAME)
    burn = fire(1.0, (0, 2)[i])
    blow = stack((tick(400, 3500, 0.01), 0, -7), (thud((60, 66)[i], 0.1), 0, 0), (body, 0, 0), (burn * decay(len(burn), 0.38), 0, 0), (embers(0.9, 26), 0.08, -13))
    return cut(blow, 1.05, 0.5)


def ignar_iskra(i):
    spark = eq(take("iskra", 1), (200, -6), (1000, 0), (5000, -4), (12000, -14))
    burn = fire(0.45, 0, 1.2)
    return cut(stack((spark, 0, -5), (burn * shape(len(burn), 0.05, 0.35), 0, 0), (sfx.steel(1760, 0.14), 0.02, -13), (sfx.steel(2637, 0.1), 0.05, -16),
                     (thud(110, 0.04), 0, -9)), 0.5, 0.5)


def ignar_miecz_w_dol(i):
    fall = at_peak(flip(eq(piece(take("miecz_w_dol", 0), 0, 0.5), *AIR)), 0.28)
    howl = rise(sfx.sweep(noise(0.5), 3200, 600, 0.4), 0.3, 0.1)
    blade = rise(flip(eq(piece(take("wbicie", 1), 0.04, 0.6), (400, -30), (1500, 0))), 0.3, 0.12, 0.8)
    return cut(stack((rise(fall, 0.3, 0.12, 0.8), 0, 0), (howl, 0, -3), (at_peak(blade, 0.29), 0, -7), (swoosh(2, 1, 0.29), 0, -1), (rise(fire(0.5, 2), 0.3, 0.2), 0, -5)), 0.45, 0.2)


def ignar_wbicie(i):
    stab = eq(take("wbicie", 1), (50, -16), (130, -4), (500, 4), (2500, 6), (8000, 0))
    other = eq(take("wbicie", 2), (50, -20), (130, -8), (500, 2), (2500, 6), (8000, 0))
    metal = theirs("metallic-impact", 0.3, 1.0)
    t = clock(0.7)
    quiver = ring(0.7, [(1046, 1), (1667, 0.7), (2489, 0.6), (3422, 0.4)], 0.35) * (0.6 + 0.4 * np.sin(2 * np.pi * 27 * t))
    burn = fire(0.8, 1)
    blow = stack((tick(2000, 11000, 0.004), 0, -2), (thud(70, 0.07), 0, 0), (stab, 0, 0), (other, 0.003, -4),
                 (eq(metal, (80, -16), (300, 0), (9000, 0)), 0, -4), (snap(1, 1.05), 0, -3), (quiver, 0.005, -15), (burn * decay(len(burn), 0.25), 0, -9),
                 (embers(0.6, 12), 0.08, -15))
    return cut(tail(blow, 0.15, 0.1), 0.9, 0.5)


def ignar_kwiat(i):
    bloom = eq(take("kwiat", 0), *FLAME)
    second = eq(take("kwiat", 1), *FLAME)
    burn = fire(1.7, 1, 0.9)
    magic = eq(theirs("elemental-magic", 0.36, 1.7), (60, -20), (200, -4), (800, 0), (3000, -8), (8000, -24))
    petals = sum(np.pad(fm(f, 2, 1.0, 1.2, 0.35), (length(0.05 * k), 0))[:length(1.2)] for k, f in enumerate((294, 440, 587, 740)))
    blow = stack((tick(400, 3500, 0.012), 0, -8), (thud(48, 0.2), 0, 1), (bloom, 0, 1), (second, 0.02, -2),
                 (burn * decay(len(burn), 0.55), 0, 0), (magic, 0, -9), (petals, 0.03, -19), (embers(1.4, 30), 0.15, -15))
    return cut(tail(blow, 0.25, 0.12), 1.7, 0.5)


def ignar_fala_ognia(i):
    rush = eq(take("fala_ognia", 0), *FLAME)
    second = eq(take("fala_ognia", 2), *FLAME)
    launch = eq(theirs("fire-magic-5", 0.2, 0.95), *FLAME)
    burn = fire(1.5, 0)
    gust = sfx.sweep(noise(1.2), 1900, 380, 0.5) * shape(length(1.2), 0.08, 1.1)
    blow = stack((thud(72, 0.09), 0, -9), (swoosh(1, 0.85, 0.12), 0, 1), (rush, 0, -3), (second, 0.03, -5), (launch, 0, -2),
                 (burn * shape(len(burn), 0.1, 1.4, 0, 1.4), 0, -2), (gust, 0, -4), (embers(1.3, 40, 1.0), 0.15, -14))
    return cut(dull(soft(blow, 0.05), 17000, 1800, 1.1), 1.5, 0.55)


def ignar_doskok(i):
    leap = eq(take("doskok", (1, 0)[i]), *AIR)[length((0.0, 0.08)[i]):]
    burn = fire(0.95, (0, 2)[i], 1.1)
    voice = cry((1, 0)[i], (0.1, 0.03)[i], (0.7, 0.66)[i], 1.2, 0.95)
    dash = stack((swoosh(i, 0.95, 0.16), 0, 1), (leap, 0, -4), (at_peak(eq(take("pioro", (0, 1)[i]), *WING), 0.12), 0, -3),
                 (eq(pitched(take("pioro", 2), 1.05), *WING), 0.32, -7), (burn * shape(len(burn), 0.14, 0.75), 0, -4), (voice, 0.02, -4), (embers(0.6, 16), 0.15, -15))
    return cut(soft(dash, 0.08), 0.95, 0.55)


def ignar_wzlot(i):
    wind = eq(take("wzlot", 2), *FLAME)
    air = rise(sfx.sweep(noise(1.3), 320, 2300, 0.55), 0.85, 0.3, 1.6)
    beats = [(eq(take("pioro", k % 3), *WING), start, db) for k, (start, db) in enumerate(((0.02, -14), (0.27, -11), (0.47, -8), (0.63, -5), (0.77, -1)))]
    glow = rise(chord(1.3, (146.8, 220, 293.7, 440), 5.0), 0.85, 0.5, 1.5)
    return cut(stack((rise(fire(1.3, 1, 0.95), 0.85, 0.5, 1.7), 0, 1), (rise(wind, 0.85, 0.5, 1.5), 0, -5), (air, 0, -3), *beats, (glow, 0, -13)), 1.25, 0.3)


def ignar_lot(i):
    voice = echo(cry(0, 0.0, 1.5, 0.98, 0.74, 2), 0.19, 0.35, 2)
    burn = dull(fire(2.1, 0) * shape(length(2.1), 0.05, 1.8, 0.25, 1.1), 14000, 1600, 1.2)
    body = dull(eq(take("lot", 1), *AIR), 12000, 1200)
    beats = [(eq(pitched(take("pioro", k % 3), 0.85), *WING), start, -3 - 2 * k) for k, start in enumerate((0.0, 0.42, 0.86, 1.32))]
    return cut(stack((voice, 0.03, 0), (burn, 0, -2), (body, 0, -5), (thud(64, 0.1), 0, -3), *beats, (embers(1.6, 36, 1.0), 0.2, -17)), 2.1, 0.45)


def ignar_wybuch(i):
    storm = eq(take("wybuch", 2), *FLAME)
    second = eq(take("wybuch", 0), *FLAME)
    bloom = eq(take("kwiat", 1), *FLAME)
    burn = fire(3.0, 1, 0.8)
    burn = dull(burn * decay(len(burn), 0.95), 15000, 1500, 0.9)
    magic = eq(theirs("elemental-magic", 0.36, 2.2), (60, -18), (200, -4), (800, 0), (3000, -8), (8000, -24))
    voice = echo(cry(0, 0.0, 1.4, 0.86, 0.64, 1), 0.24, 0.5, 3)
    blow = stack((tick(400, 4000, 0.016), 0, -4), (thud(40, 0.33), 0, 2), (thud(48, 0.22), 0.28, -7), (storm, 0, 0), (second, 0.02, -3),
                 (bloom, 0, 0), (burn, 0, 1), (magic, 0, -8), (voice, 0.42, -8), (embers(2.6, 80), 0.3, -14))
    return cut(tail(blow, 0.6, 0.18), 3.2, 0.55)


# How many files an event has: what repeats often gets variants, and the client picks one at random.
FILES = {
    terron_unos: 3, terron_zamach: 3, terron_uderzenie: 3, terron_trafienie: 3, terron_zamiatanie: 2, terron_trzask: 2,
    terron_kolos_w_dol: 1, terron_kolos: 1, terron_kly: 1, terron_fala: 1, terron_wyrwanie: 1, terron_odbicie: 2,
    terron_glaz: 3, terron_trzesienie_start: 1, terron_trzesienie: 3, terron_trzesienie_final: 1, terron_gruz: 1,
    ignar_ciecie: 3, ignar_trafienie: 3, ignar_skrzydla: 2, ignar_spadek: 2, ignar_wybuch_maly: 2, ignar_iskra: 1,
    ignar_miecz_w_dol: 1, ignar_wbicie: 1, ignar_kwiat: 1, ignar_fala_ognia: 1, ignar_doskok: 2, ignar_wzlot: 1,
    ignar_lot: 1, ignar_wybuch: 1,
}


# Weapons with a file of their own, legendy_attack_sfx_<weapon>.py: TAKES, SWINGS and FILES like the ones here, and the
# makers of their sounds. "kompan" is not a weapon: it is what all the companions share.
APART = ("kazen", "feral", "vortex", "umbra", "nereus", "hyora", "solaris", "grimor", "raigen", "astra", "hanami", "noctis", "arcanum", "draven", "crimson", "chronos", "nebula", "eternum", "kompan")


def parts():
    return [importlib.import_module("legendy_attack_sfx_" + weapon) for weapon in APART]


def render(maker, i):
    """One finished sound. The random source depends only on the name, so a file never changes because of another one."""
    sfx.rng = np.random.default_rng(zlib.crc32(f"{maker.__name__}{i}".encode()))
    return sfx.finish(maker(i))


def encode(name, sound):
    data = (sound * 32767).astype("<i2").tobytes()
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-", "-c:a", "libvorbis",
                    "-q:a", "3", "-map_metadata", "-1", "-bitexact", os.path.join(OUT, name + ".ogg")], input=data, check=True)


def build(only=""):
    os.makedirs(OUT, exist_ok=True)
    sounds, book = {}, {}
    for part in parts():
        FILES.update(part.FILES)
        SWINGS.update(part.SWINGS)
    for maker, count in FILES.items():
        name = maker.__name__
        files = [name if count == 1 else f"{name}{i + 1}" for i in range(count)]
        book[OURS + name.replace("_", ".", 1)] = {"sounds": [sfx.entry("atak/" + file) for file in files]}
        for i, file in enumerate(files):
            if only in file:
                sounds[file] = render(maker, i)
                encode(file, sounds[file])
    for old in os.listdir(OUT):
        if old.removesuffix(".ogg") not in {s["name"].rsplit("/", 1)[1] for e in book.values() for s in e["sounds"]}:
            os.remove(os.path.join(OUT, old))
    index = os.path.join(sfx.ROOT, "audio", "sounds.json")
    with open(index, encoding="utf-8") as f:
        kept = {key: value for key, value in json.load(f).items() if not key.startswith(OURS)}
    with open(index, "w", encoding="utf-8") as f:
        json.dump(kept | book, f, indent=2, ensure_ascii=False)
        f.write("\n")
    return sounds


def report(sounds):
    """Numbers that stand in for listening: length, moment and strength of the loudest part, where the energy sits."""
    print("| plik | długość ms | najgłośniej po ms | szczyt dBFS | do 120 Hz | 120-500 Hz | 500-2000 Hz | od 2 kHz | KB |")
    print("|---|---|---|---|---|---|---|---|---|")
    for name, sound in sounds.items():
        spec = np.abs(np.fft.rfft(sound)) ** 2
        freq = np.fft.rfftfreq(len(sound), 1 / SR)
        parts = [spec[(freq >= lo) & (freq < hi)].sum() / spec.sum() for lo, hi in ((0, 120), (120, 500), (500, 2000), (2000, SR))]
        size = os.path.getsize(os.path.join(OUT, name + ".ogg")) / 1024
        top = 20 * np.log10(np.max(np.abs(sound)))
        print(f"| {name} | {len(sound) / SR * 1000:.0f} | {power(sound).argmax() / SR * 1000:.0f} | {top:.1f} | "
              + " | ".join(f"{p * 100:.0f}%" for p in parts) + f" | {size:.1f} |")
    late = [name for name, sound in sounds.items() if (due := SWINGS.get(name.rstrip("0123456789")))
            and abs(power(sound).argmax() / SR - due) > 0.05]
    if late:
        print("not loudest when the blow lands:", ", ".join(late))


if __name__ == "__main__":
    if "--record" in sys.argv:
        record()
        sys.exit()
    folders = [a for a in sys.argv[1:] if not a.startswith("--")]
    if folders:
        sfx.load_refs(folders[0])
    made = build(next((a.removeprefix("--only=") for a in sys.argv if a.startswith("--only=")), ""))
    if "--measure" in sys.argv:
        report(made)
    print(len(made), "sounds,", len(sfx.REFS), "reference recordings")
