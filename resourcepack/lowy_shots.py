"""Models of the shots in Łowcy: what flies out of a weapon and what gathers where it hits.

Each weapon's shot is built from a few small 3D models that the plugin moves every tick
(`lowy/.../*Shot.java`), so a dragon can flap its wings and a storm can roll in. The models are written down in
`lowy_shots_bows.py`, `lowy_shots_crossbows.py`, `lowy_shots_guns.py` and `lowy_shots_tridents.py`.

    python3 resourcepack/lowy_shots.py            writes mchosting:lowy/strzal/<name>
"""

import os
import shutil
import sys

import lowy_shots_bows
import lowy_shots_crossbows
import lowy_shots_guns
import lowy_shots_tridents
from lowy_shots_kit import FADING

PARTS = (lowy_shots_bows, lowy_shots_crossbows, lowy_shots_guns, lowy_shots_tridents)
KITS = {name: textures for part in PARTS for name, textures in part.KITS.items()}  # textures that models share
MODELS = {name: model for part in PARTS for name, model in part.MODELS.items()}  # name: (kit, boxes)
LIGHTS = {"swiatlo" + step: "mchosting:item/legendy/fx/glow" + step for step in FADING}  # tinted by the plugin

FOLDER = ("item", "lowy", "strzal")


def floor_light():
    """Light on the ground: the round glow of the Legends, lying down."""
    return [{"from": [0, 8, 0], "to": [16, 8, 16], "shade": False, "light_emission": 15,
             "faces": {side: {"uv": [0, 0, 16, 16], "texture": "#t", "tintindex": 0} for side in ("up", "down")}}]


def build(g):
    for kind, *folder in (("textures", *FOLDER), ("models", *FOLDER), ("items", *FOLDER[1:])):
        shutil.rmtree(os.path.join(g.NS, kind, *folder), ignore_errors=True)
    drawn = set()
    for name, (kit, elements) in MODELS.items():
        refs = {}
        for key in sorted({face["texture"][1:] for e in elements for face in e["faces"].values()}):
            file = f"{kit}_{key}"
            if file not in drawn:
                g.save(KITS[kit][key], "textures", *FOLDER, file + ".png")
                drawn.add(file)
            refs[key] = "mchosting:item/lowy/strzal/" + file
        write(g, name, refs, elements, "side")
    for name, texture in LIGHTS.items():
        write(g, name, {"t": texture}, floor_light(), "front")
    return sorted((*MODELS, *LIGHTS))


def write(g, name, refs, elements, light):
    refs["particle"] = refs[sorted(refs)[0]]
    model = {"type": "minecraft:model", "model": "mchosting:item/lowy/strzal/" + name}
    if any("tintindex" in face for e in elements for face in e["faces"].values()):
        model["tints"] = [{"type": "minecraft:dye", "default": -1}]
    g.write_json({"textures": refs, "gui_light": light, "elements": elements},
                 "models", *FOLDER, name + ".json", compact=True)
    g.write_json({"model": model}, "items", *FOLDER[1:], name + ".json")


if __name__ == "__main__":
    import generator
    sys.stdout.write("\n".join(build(generator)) + "\n")
