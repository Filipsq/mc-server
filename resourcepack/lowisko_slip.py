"""Jak złowić Lewiatana: the big boats while they are built part by part (Java: lowisko/Keel.java, BoatWindow.java).

Nothing is sculpted here: a boat that is not ready is the model of the whole one without the boxes that are still missing. Every
stage is a big picture for the window of the shipwright, in the same place and size as the ready boat.

Run it alone (python3 resourcepack/lowisko_slip.py) after lowisko_boats.py.
"""
import json
import os
import sys

FOLDER = "lowisko"


def top(box):
    return max(box["from"][1], box["to"][1])


def tinted(box, slot):
    return any(face.get("tintindex") == slot for face in box["faces"].values())


def sides(box):
    return sorted(b - a for a, b in zip(box["from"], box["to"]))


def small(box):
    """A post or a rung: alone in the air it looks lost."""
    return sides(box)[2] < 1


def beside(box):
    """How far from the middle of the boat."""
    return abs((box["from"][0] + box["to"][0]) / 2 - 8)


# For every boat the boxes that are there after each part but the last; the numbers are heights in the model.
STAGES = {
    "parowiec": (lambda b: beside(b) < 2.6 and (top(b) < 5.2 or tinted(b, 0)), lambda b: top(b) < 8.2),
    "fregata": (lambda b: top(b) < 4.6 and not small(b), lambda b: top(b) < 7.0 and not (small(b) and top(b) > 4.6), lambda b: not tinted(b, 2)),
}


def build(g):
    base = g.SOURCE if hasattr(g, "SOURCE") else g.NS

    def load(*path):
        with open(os.path.join(base, *path), encoding="utf-8") as f:
            return json.load(f)

    for name, stages in STAGES.items():
        whole = load("models", "item", FOLDER, f"lodka_{name}.json")
        big = load("models", "item", FOLDER, f"duza_lodz_{name}.json")
        item = load("items", FOLDER, f"duza_lodz_{name}.json")
        for i, there in enumerate(stages, 1):
            boxes = [box for box in whole["elements"] if there(box)]
            own = f"budowa_lodz_{name}_{i}"
            g.write_json({"textures": whole["textures"], "elements": boxes, "display": big["display"]}, "models", "item", FOLDER, own + ".json", compact=True)
            item["model"]["model"] = f"mchosting:item/{FOLDER}/{own}"
            g.write_json(item, "items", FOLDER, own + ".json", compact=True)
            print(own, len(boxes), "of", len(whole["elements"]), "boxes")


if __name__ == "__main__":
    here = os.path.dirname(os.path.abspath(__file__))
    if len(sys.argv) > 1:  # a trial: python3 lowisko_slip.py PACK_TO_READ FOLDER_TO_WRITE
        source, out = sys.argv[1:3]

        class g:
            SOURCE = os.path.join(source, "assets", "mchosting")

            @staticmethod
            def write_json(data, *path, compact=False):
                full = os.path.join(out, "assets", "mchosting", *path)
                os.makedirs(os.path.dirname(full), exist_ok=True)
                with open(full, "w", encoding="utf-8") as f:
                    json.dump(data, f, ensure_ascii=False, separators=(",", ":"))
    else:
        sys.path.insert(0, here)
        import generator as g
    build(g)
