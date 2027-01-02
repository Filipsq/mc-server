"""Jak złowić Lewiatana: the bell and the small house in the hand move while the button is held (Java: lowisko/Keepsakes.java).

The bell swings from the end of its handle and the clapper strikes it on both sides; the house hops, and its roof jumps up a
little over the light inside. Each is one turn of 20 pictures, one for every tick, chosen by the custom model data: 0 is the thing at rest.

Run it (python3 resourcepack/lowisko_returns.py) after a change of powrot_dzwon, powrot_dom or the models they are made from.
"""
import copy
import json
import math
import os

from lowy_trening import chain, turn

PACK = os.path.join(os.path.dirname(os.path.abspath(__file__)), "pack", "assets", "mchosting")
FRAMES = 20
ROOF = 5
LIGHT = "#ffe08a"


def read(model):
    with open(os.path.join(PACK, "models", "item", *model.split("/")) + ".json", encoding="utf-8") as f:
        return json.load(f)


def write(data, *path):
    path = os.path.join(PACK, *path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(data, separators=(",", ":"), ensure_ascii=False) + "\n")


def held(view, angle, pivot, lift=0, squash=1):
    """How a thing is held once it is turned around a place in its model, lifted by parts of its own size and pressed flat."""
    before = chain(*(turn(axis, by) for axis, by in zip("xyz", view.get("rotation", [0, 0, 0]))))
    after = chain(before, turn("z", angle))
    scale = view["scale"]
    wide = 1 / math.sqrt(squash)
    pressed = [scale[0] * wide, scale[1] * squash, scale[2] * wide]
    rest = [p - 8 for p in pivot]
    up = [0, lift * scale[1], 0]
    at = [view["translation"][i] + sum(before[i][k] * (scale[k] * rest[k] + up[k]) - after[i][k] * pressed[k] * rest[k]
                                       for k in range(3)) for i in range(3)]
    b = math.asin(max(-1, min(1, after[0][2])))
    a, c = math.atan2(-after[1][2], after[2][2]), math.atan2(-after[0][1], after[0][0])
    return {"rotation": [round(math.degrees(v), 2) for v in (a, b, c)], "translation": [round(v, 3) for v in at],
            "scale": [round(v, 3) for v in pressed]}


def bell(frame, display, model):
    swing = 2 * math.pi * frame / FRAMES
    made = copy.deepcopy(model)
    for part in made["elements"]:
        if part["to"][1] < -.8:  # the clapper comes after the bell, and is at its side when the bell turns back
            old = part.get("rotation", {"y": 0})
            part["rotation"] = {"origin": [8, 3, 8], "x": 0, "y": old["y"], "z": round(-20 * math.cos(swing), 2)}
    made["display"] = {name: held(view, 26 * math.sin(swing), (8, 11, 8)) for name, view in display.items()}
    return made


def home(frame, display, model):
    part = frame / FRAMES * 2 % 1  # two hops in a turn, one to each side
    side = 1 if frame < FRAMES / 2 else -1
    hop = math.sin(math.pi * part)
    made = copy.deepcopy(model)
    roof = 1.6 * max(0, math.sin(math.pi * (part * 1.25 - .25)))
    under = None
    for each in made["elements"]:
        if each["from"][1] >= ROOF:
            each["from"][1] += roof
            each["to"][1] += roof
            under = under or next(iter(each["faces"].values()))["uv"]
    if roof:
        made["textures"]["licht"] = "mchosting:item/lowisko/powrot_swiatlo"
        made["elements"] += [
            {"from": [4, ROOF, 3], "to": [12, ROOF + .02, 13], "light_emission": 15,
             "faces": {"up": {"texture": "#licht", "uv": [0, 0, 16, 16]}}},
            {"from": [3, ROOF + roof, 2], "to": [13, ROOF + roof + .02, 14],
             "faces": {"down": {"texture": "#p", "uv": under}}}]
    squash = 1 - .14 * max(0, 1 - hop * 3) + .06 * hop
    made["display"] = {name: held(view, 9 * side * hop, (8, 0, 8), 3.2 * hop, squash) for name, view in display.items()}
    return made


def build(generator=None):
    from PIL import Image

    for name, base, make in (("powrot_dzwon", "postac/legendy/herold/dzwonek", bell), ("powrot_dom", "lowisko/dom_1", home)):
        display = {where: {"rotation": [0, 0, 0], **view} for where, view in read("lowisko/" + name)["display"].items()}
        entries = []
        for frame in range(FRAMES):
            write(make(frame, display, read(base)), "models", "item", "lowisko", "powrot", f"{name}_{frame}.json")
            entries.append({"threshold": frame + 1,
                            "model": {"type": "minecraft:model", "model": f"mchosting:item/lowisko/powrot/{name}_{frame}"}})
        write({"hand_animation_on_swap": False, "swap_animation_scale": 0,  # the next picture comes without the dip of a new item
               "model": {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data", "entries": entries,
                         "fallback": {"type": "minecraft:model", "model": f"mchosting:item/lowisko/{name}"}}},
              "items", "lowisko", f"{name}.json")
    Image.new("RGBA", (16, 16), LIGHT).save(os.path.join(PACK, "textures", "item", "lowisko", "powrot_swiatlo.png"))


if __name__ == "__main__":
    build()
