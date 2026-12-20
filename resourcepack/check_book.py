"""Run after generator.py to verify the packed album against the server catalogue."""
import json
import re
from collections import Counter
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile

from PIL import Image

from animals import ANIMALS
from collection_icons import ZONES

ROOT = Path(__file__).resolve().parent
JAVA = ROOT.parent / "lowy/src/main/java/pl/mchosting/server/lowy"
ASSETS = "assets/mchosting/"


def verify(pack):
    source = (JAVA / "Species.java").read_text(encoding="utf-8")
    entries = re.findall(r'^    ([A-Z_]+)\("[^"]+", (?:true|false), Zone\.([A-Z_]+),', source, re.M)
    assert {key.lower() for key, _ in entries} == set(ANIMALS)
    counts = Counter(zone.lower() for _, zone in entries)
    assert list(counts) == list(ZONES)
    for i, zone in enumerate(ZONES):
        assert counts[zone] == (5 if i in (0, 2, 3) else 4), zone

    def model(key):
        item = json.loads(pack.read(ASSETS + "items/lowy/" + key + ".json"))
        path = item["model"]["model"].removeprefix("mchosting:")
        return json.loads(pack.read(ASSETS + "models/" + path + ".json"))

    def mask(asset):
        texture = asset["textures"]["layer0"].removeprefix("mchosting:")
        data = pack.read(ASSETS + "textures/" + texture + ".png")
        return Image.open(BytesIO(data)).convert("RGBA").getchannel("A")

    for key in ANIMALS:
        portrait = model("ksiega/" + key)
        shadow = model("ksiega/" + key + "_cien")
        for name in (key, key + "_cien"):
            # Bigger than its slot, so the client must be told not to cut it at the slot's edges.
            assert json.loads(pack.read(ASSETS + "items/lowy/ksiega/" + name + ".json"))["oversized_in_gui"], name
        assert portrait["display"] == shadow["display"], key
        alpha = mask(portrait)
        assert alpha.getbbox() and alpha == mask(shadow) == mask(model("kolekcja/" + key)), key
        left, top, right, bottom = alpha.getbbox()
        assert left + right == alpha.width and top + bottom == alpha.height, key

    pages = json.loads(pack.read(ASSETS + "font/ksiega.json"))["providers"]
    assert len(pages) == 2 * (len(ZONES) + 1) + 1
    for i, half in enumerate(pages[:-1]):
        assert half["chars"] == [chr(0xE100 + i)]
        path = half["file"].removeprefix("mchosting:")
        assert Image.open(BytesIO(pack.read(ASSETS + "textures/" + path))).size == (176, 256)
    print(f"OK: {len(entries)} portraits, {len(ZONES)} zones and index")


if __name__ == "__main__":
    with ZipFile(ROOT / "build/mchosting-pack.zip") as archive:
        verify(archive)
