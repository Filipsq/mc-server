"""The large portraits of the companions in the windows, written as models with a display of their own:

    legendy/big/<name>   stands on a card (SquadArt: the item lies in the middle of the second row of the card)
    legendy/spin/<name>  turns on the companion's own card: twelve steps, picked by custom model data
    legendy/show/<name>  stands on the podium of a hatch result

``<name>`` is a form: ``h<id>``, ``h<id>_s2`` or ``h<id>_s4``. Companions are of very different sizes, so the first two
are fitted: every one fills the same box and stands on the same line. Those of the ultimate companions are written by
v2/ultimate_build.py, which knows what only floats around them.
"""
import os
import re

import numpy as np

import render3d

SPIN = 12                       # steps of one turn (CompanionCard.SPIN)
TILT, YAW = 15, -25
FORM = re.compile(r"h(\d+)(?:_s[24])?")
ULTIMATE = 165
# GUI pixels: how wide and high a portrait may be, how far its feet are under the middle of its slot, the most it is
# enlarged (a pixel of a small companion would get as large as a hand).
CARD, SPINNER = (35, 29.5, 7.75, 2.45), (46, 42, 20.75, 3)


def seen(points, yaw):
    """Where points of a model land on the screen, in pixels at scale 1 from the middle of the slot, y up."""
    return (points - 8) @ (render3d.rotation("x", TILT) @ render3d.rotation("y", yaw)).T[:, :2]


def corners(name):
    """Every corner of the model."""
    faces = render3d.faces_of(render3d.load_model("mchosting:item/legendy/" + name))
    return np.array([p for (a, b, c), *_ in faces for p in (a, b, c, b + c - a)])


def _gui(scale, x, y, yaw=YAW):
    return {"gui": {"rotation": [TILT, yaw, 0], "translation": [round(float(x), 3), round(float(y), 3), 0],
                    "scale": [round(float(scale), 4)] * 3}}


def on_card(points):
    """Fitted into the card, its feet on the line."""
    wide, high, feet, most = CARD
    low, top = seen(points, YAW).min(0), seen(points, YAW).max(0)
    scale = min(most, wide / (top[0] - low[0]), high / (top[1] - low[1]))
    return _gui(scale, -scale * (low[0] + top[0]) / 2, -feet - scale * low[1])


def turning(points):
    """One display for every step. All of them have the same size and height, so it turns around one axis."""
    wide, high, feet, most = SPINNER
    yaws = [YAW + step * 360 // SPIN for step in range(SPIN)]
    views = np.array([seen(points, yaw) for yaw in yaws])
    # The axis goes through the middle of the companion, not of its model: nothing sticks out more on one side.
    axis = (points.min(0) + points.max(0)) / 2
    shift = np.array([seen(axis[None], yaw)[0, 0] for yaw in yaws])
    low, top = views[:, :, 1].min(), views[:, :, 1].max()
    reach = np.abs(views[:, :, 0] - shift[:, None]).max()
    scale = min(most, wide / 2 / reach, high / (top - low))
    return [_gui(scale, -scale * dx, -feet - scale * low, yaw) for yaw, dx in zip(yaws, shift)]


def write(save, name, points):
    """The portrait on a card and the turning one. ``save(folder, name, model, item)`` puts them into the pack."""
    ref = "mchosting:item/legendy/"
    shown = lambda model: {"model": model, "oversized_in_gui": True}
    one = lambda path: {"type": "minecraft:model", "model": ref + path}
    save("big", name, {"parent": ref + name, "display": on_card(points)}, shown(one(f"big/{name}")))
    entries = []
    for step, display in enumerate(turning(points)):
        save("spin", f"{name}_{step}", {"parent": ref + name, "display": display}, None)
        entries.append({"threshold": step, "model": one(f"spin/{name}_{step}")})
    save("spin", name, None, shown({"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data",
                                    "entries": entries[1:], "fallback": entries[0]["model"]}))


def build(gui):
    """The portraits of all but the ultimate companions."""
    folder = os.path.join(gui._ns(), "items", "legendy")
    if not os.path.isdir(folder):
        return

    def save(where, name, model, item):
        for kind, data in (("models/item", model), ("items", item)):
            if data:
                gui._json(data, *kind.split("/"), "legendy", where, name + ".json")

    for file in sorted(os.listdir(folder)):
        form = FORM.fullmatch(file[:-5])
        if not form or int(form.group(1)) >= ULTIMATE:
            continue
        name = form.group(0)
        write(save, name, corners(name))
        # Over the middle of its own slot, on the podium.
        ref = f"mchosting:item/legendy/show/{name}"
        save("show", name, {"parent": f"mchosting:item/legendy/{name}", "display": {
            "gui": {"rotation": [TILT, YAW, 0], "translation": [0, 6, 0], "scale": [1.8, 1.8, 1.8]}}},
             # Without oversized_in_gui the game cuts the picture to its slot.
             {"model": {"type": "minecraft:model", "model": ref}, "oversized_in_gui": True})
