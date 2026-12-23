"""The sheet of the loading screen between two maps of Legends (Arrival.java).

A single white glyph, drawn so large that it covers any screen; the plugin colours it. A title is drawn four times
larger, so 600 here is 2400 pixels of the interface, more than a 4K screen has at the smallest interface size it can
be played with (3840 / 2 = 1920). The ascent puts its middle on the middle of the title.

    python3 resourcepack/legendy_loading.py
"""

import json
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).parent / "pack" / "assets" / "mchosting"
SIZE = 600


def build():
    texture = ASSETS / "textures" / "font" / "legendy_loading"
    texture.mkdir(parents=True, exist_ok=True)
    Image.new("RGBA", (16, 16), (255, 255, 255, 255)).save(texture / "sheet.png")
    font = {
        "providers": [
            {
                "type": "bitmap",
                "file": "mchosting:font/legendy_loading/sheet.png",
                "height": SIZE,
                "ascent": SIZE // 2,
                "chars": ["\ue000"],
            }
        ]
    }
    (ASSETS / "font" / "legendy_loading.json").write_text(json.dumps(font) + "\n", encoding="utf-8")


if __name__ == "__main__":
    build()
