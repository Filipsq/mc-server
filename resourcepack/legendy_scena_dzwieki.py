"""Sounds of the hatching stage, cut from the film Fiq made as the pattern for it (2026-12-23: Legendy-Stala-kamera.mp4).

The film is not in the repository, only the cuts are. Every opening in it begins the same way until the eggs burst, so
the way up to the burst and what comes after it are sounds of their own: the plugin starts the first one with the show
and the second one in the tick of the burst, also when the player skips there. The burst is a loud crack, it covers the
seam. Stereo, because these sounds are in the player's ears and not at a place.

    python3 legendy_scena_dzwieki.py Legendy-Stala-kamera.mp4

Files go to audio/legendy/scena_*.ogg, the events are merged into audio/sounds.json (`legendy.scena.`).
"""

import json
import os
import subprocess
import sys

import numpy as np

SR = 44100
ROOT = os.path.dirname(os.path.abspath(__file__))
BOOK = os.path.join(ROOT, "audio", "sounds.json")

# Seconds of the film: from, to, fade in, fade out. The bursts are at 7.99 (a usual one), 18.99 (a legendary companion)
# and 2.49 (the Ultimate egg); both ways up to them begin 2 and 2.5 seconds earlier, as in StageScript.
CUTS = {
    "wstep": (6.0, 8.005, 0, .02),
    "wstep_ultimate": (0.0, 2.505, 0, .02),
    "odslona": (7.985, 9.30, .005, .2),
    "odslona_rzadka": (18.985, 20.75, .005, .25),
    "odslona_ultimate": (2.485, 4.05, .005, .25),
    "wynik": (21.02, 21.80, .005, .1),
}


def main(film):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", film, "-f", "s16le", "-ac", "2", "-ar", str(SR), "-"],
                         capture_output=True, check=True).stdout
    sound = np.frombuffer(raw, np.int16).reshape(-1, 2).astype(np.float32)
    with open(BOOK, encoding="utf-8") as f:
        book = json.load(f)
    for name, (begin, end, rise, fall) in CUTS.items():
        cut = sound[round(begin * SR):round(end * SR)].copy()
        for seconds, part in ((rise, slice(None, None, 1)), (fall, slice(None, None, -1))):
            n = round(seconds * SR)
            if n:
                cut[part][:n] *= np.linspace(0, 1, n)[:, None] ** .5
        path = os.path.join(ROOT, "audio", "legendy", f"scena_{name}.ogg")
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "2", "-i", "-",
                        "-c:a", "libvorbis", "-q:a", "5", "-map_metadata", "-1", "-bitexact", path],
                       input=cut.round().astype(np.int16).tobytes(), check=True)
        book[f"legendy.scena.{name}"] = {
            "sounds": [{"name": f"mchosting:legendy/scena_{name}", "pitch": 1.0, "volume": 1.0}]}
        print(name, len(cut) / SR, os.path.getsize(path))
    with open(BOOK, "w", encoding="utf-8") as f:
        json.dump(book, f, ensure_ascii=False, indent=2)
        f.write("\n")


if __name__ == "__main__":
    main(sys.argv[1])
