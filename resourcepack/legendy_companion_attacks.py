"""Shapes that belong to the attacks of the companions.

Every group of fifteen companions (the first ones, then region by region) has its own file, `legendy_companion_attacks_
<group>.py`, made like those of the weapons (see `legendy_attacks.py`): `PICTURES` and `models()`, drawn with the brushes
of `legendy_attack_kit.py`. The names of its pictures and models start with the group (`knieja_poroze`). When things
happen is written in `pomocnicy/ataki/<group>.yml` of the plugin; `docs/legendy-ataki-kompanow.md` describes both.

    python3 legendy_companion_attacks.py build [group ...]       writes the shapes into the pack and removes old ones
    python3 legendy_companion_attacks.py sheet out.png <group>   draws the pictures of a group side by side
    python3 legendy_companion_attacks.py turned                  writes turned models of the pictures that are rolled far
    python3 legendy_companion_attacks.py size                    how much of the game's texture memory each group takes
"""

import glob
import importlib
import json
import math
import os
import sys

import numpy as np
from PIL import Image

import legendy_attack_kit as kit
import legendy_attacks

GROUPS = ("wspolne", "klasyka", "knieja", "wydmy", "zima", "glebiny", "grzyby", "bazalt", "jadeit", "geoda", "pioruny", "kres", "ultimate",
          "pary")
# Million pixels the pictures of one group may take, with their fade steps and frames: all textures of items share one
# sheet of 8192 x 8192, and the weapons, companions and enemies need two thirds of it.
MOST = 1.1
PLUGIN = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "legendy", "src", "main", "resources")


def shapes(group):
    own = importlib.import_module("legendy_companion_attacks_" + group)
    for name in (*own.PICTURES, *own.models()):
        if not name.startswith(group + "_"):
            raise ValueError(f"{name}: the names of this file start with {group}_")
    return own


def build(g, only=None):
    """Writes the shapes of every group, or of `only` one."""
    made = {}
    for group in GROUPS:
        if not only or group == only:
            made.update(legendy_attacks.write(g, shapes(group)))
    return sorted(made)


def files(g, group):
    return {path for folder in ("textures/item/legendy/fx", "models/item/legendy/fx", "items/legendy/fx")
            for path in glob.glob(os.path.join(g.NS, folder, group + "_*"))}


class Changes:
    """Writes like the generator, but leaves files alone whose picture is still the same: another version of the
    library packs the same pixels into other bytes."""

    def __init__(self, g):
        self.g, self.NS, self.write_json, self.kept = g, g.NS, self.json, set()

    def save(self, image, *parts):
        path = os.path.join(self.NS, *parts)
        self.kept.add(path)
        if os.path.exists(path):
            with Image.open(path) as old:
                if old.size == image.size and np.array_equal(np.asarray(old.convert("RGBA")), np.asarray(image)):
                    return
        self.g.save(image, *parts)

    def json(self, data, *parts, **options):
        self.kept.add(os.path.join(self.NS, *parts))
        self.g.write_json(data, *parts, **options)


def size(g, group):
    """Million pixels of a group's pictures."""
    total = 0
    for path in files(g, group):
        if path.endswith(".png"):
            with Image.open(path) as image:
                total += image.width * image.height
    return total / 1e6


def layers():
    """Every layer of the companions' attacks that shows a model."""
    import yaml
    for path in sorted(glob.glob(os.path.join(PLUGIN, "pomocnicy", "ataki", "*.yml"))):
        with open(path, encoding="utf-8") as file:
            for hero, attack in yaml.safe_load(file).items():
                if isinstance(hero, int):
                    for part in ("fx", "struck", "basic"):
                        yield from (layer for layer in attack.get(part) or () if layer.get("model", "ground") != "ground")


def rolls(layer):
    """True when a picture that faces the viewer is rolled so far that the game would draw it dark."""
    ring = layer.get("ring")
    if isinstance(ring, list) and ring[0] > 1 and not layer.get("around"):
        return True
    flap, repeat = layer.get("flap") or 0, layer.get("repeat") or {}
    flap = abs(flap[0] if isinstance(flap, list) else flap) + 90 * layer.get("rough", 0)
    first = (list(layer.get("rot") or ()) + [0] * 3)[2]
    last = first + (list(repeat.get("rot") or ()) + [0] * 3)[2] * (repeat.get("times", 1) - 1)
    turn = layer.get("swing", 0) + layer.get("tumble", 0) - layer.get("spin", 0)
    return max(abs(first), abs(last), abs(first + turn), abs(last + turn)) + flap > 50


def quarters(model):
    """The sheets of a picture that faces the viewer, turned to the left by none to three quarters, or None for a shape that
    is no such picture; and whether that shape was drawn lying down."""
    pull = 1 / math.sin(math.radians(kit.LEAN))
    sheets, flat = [], False
    for sheet in model["elements"]:
        (x0, y, z0), (x1, top, z1), faces, lean = sheet["from"], sheet["to"], sheet["faces"], sheet.get("rotation")
        if y != top or "up" not in faces:
            return None, False
        if "down" in faces:
            # One sheet is enough: the others are there to be seen from the edge.
            flat = True
            texture, uv = faces["up"]["texture"], faces["up"]["uv"]
            sheets = [(texture, uv, lean, (x0 + x1) / 2 - 8, 8 - (z0 + z1) / 2, x1 - x0, z1 - z0) for lean in (kit.LEAN, -kit.LEAN)]
            break
        if not lean or lean["axis"] != "x" or abs(lean["angle"]) != kit.LEAN:
            return None, False
        sheets.append((faces["up"]["texture"], faces["up"]["uv"], lean["angle"], (x0 + x1) / 2 - 8, round((y - 8) * pull, 3), x1 - x0, z1 - z0))
    turned = []
    for quarter in range(4):
        made = []
        for texture, uv, lean, x, y, wide, high in sheets:
            uv = [uv[2], uv[3], uv[0], uv[1]] if flat and lean < 0 else uv
            for _ in range(quarter):
                x, y, wide, high = -y, x, high, wide
            sheet = kit.lying(texture[1:], 8 + x - wide / 2, 8 + x + wide / 2, 8 - high / 2, 8 + high / 2, 8 + y / pull, uv, ("x", lean))
            if quarter:
                # The game turns the picture on a face to the right.
                sheet["faces"]["up"]["rotation"] = 360 - 90 * quarter
            made.append(sheet)
        turned.append(made)
    return turned, flat


def turned(g):
    """Writes the turned models of every picture that would get dark while it is rolled, and the list of them that the plugin
    reads (`vfx/Turned.java` tells what they are for)."""
    models = os.path.join(g.NS, "models", "item", "legendy", "fx")
    listed, kept = {}, set()
    for layer in layers():
        name = layer["model"]
        if name in listed or not layer.get("face"):
            continue
        with open(os.path.join(models, name + ".json"), encoding="utf-8") as file:
            model = json.load(file)
        sheets, flat = quarters(model) if "elements" in model else (None, False)
        if not sheets or not flat and not rolls(layer):
            continue
        listed[name] = flat
        for quarter in range(0 if flat else 1, 4):
            own = f"obrot{quarter}_{name}"
            for step in range(len(legendy_attacks.FADES)):
                suffix = f"_{step}" if step else ""
                textures = {k: v + suffix for k, v in model["textures"].items()}
                g.write_json({"parent": "mchosting:item/legendy/fx/" + own, "textures": textures} if step else
                             {"textures": textures, "elements": sheets[quarter], "display": kit.UPRIGHT},
                             "models", "item", "legendy", "fx", own + suffix + ".json", compact=True)
                legendy_attacks.write_item(g, own + suffix)
                kept.add(own + suffix + ".json")
    for folder in (models, os.path.join(g.NS, "items", "legendy", "fx")):
        for path in glob.glob(os.path.join(folder, "obrot?_*")):
            if os.path.basename(path) not in kept:
                os.remove(path)
    with open(os.path.join(PLUGIN, "walka", "obroty.txt"), "w", encoding="utf-8") as file:
        file.write("# pictures with turned models in the pack, \"flat\" ones are drawn lying down; written by "
                   "resourcepack/legendy_companion_attacks.py turned\n")
        file.writelines(f"{name}{' flat' if flat else ''}\n" for name, flat in sorted(listed.items()))
    return listed


def main(command, *arguments):
    import generator as g
    if command == "build":
        for group in arguments or GROUPS:
            changes = Changes(g)
            build(changes, group)
            for path in files(g, group) - changes.kept:
                os.remove(path)
            print(f"{group}: {len(shapes(group).models())} shapes, {size(g, group):.2f} of {MOST} million pixels")
    elif command == "sheet":
        path, group = arguments
        legendy_attacks.draw_sheet(path, [(name, legendy_attacks.frames(maker, count)[0])
                                          for name, (maker, count, _) in shapes(group).PICTURES.items()])
    elif command == "turned":
        listed = turned(g)
        print(f"{len(listed)} pictures with turned models, {sum(listed.values())} of them drawn lying down")
    elif command == "size":
        for group in GROUPS:
            print(f"{group}: {size(g, group):.2f}")


if __name__ == "__main__":
    main(*sys.argv[1:])
