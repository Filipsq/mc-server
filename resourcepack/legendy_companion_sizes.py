"""How big every companion of Legendy is in the game, for its attacks: writes pomocnicy/wzrost.txt of the plugin.

    python3 legendy_companion_sizes.py

Run it after the models of companions change (v2/build.py), like the generator that writes pomocnicy/chod.txt. Each line
is one form (0, 1, 2: two stars each) at the size the plugin shows it in: height, the height of its feet over its
entity (below it, so negative; a flyer hangs above its own), width and length in blocks.
"""
import os

import numpy as np

import render3d

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "legendy", "src", "main", "resources", "pomocnicy",
                   "wzrost.txt")
COMPANIONS = 180
# From here on they are the ultimate ones, which hatch in the second form: they have no first (CompanionGait.form).
ULTIMATE = 165
FORMS = {0: "", 1: "_s2", 2: "_s4"}


def measure(hero, form):
    form = max(form, 1 if hero >= ULTIMATE else 0)
    base = f"mchosting:item/legendy/split/h{hero}{FORMS[form]}"
    corners, shown = [], {}
    there = lambda name: os.path.exists(render3d.asset(base + name, "models", ".json"))
    # The body of a pair is only the place between the two.
    names, part = ["_body"] * there("_body"), 0
    while there(f"_p{part}"):
        names.append(f"_p{part}")
        part += 1
    for name in names:
        model = render3d.load_model(base + name)
        shown = model.get("display", {}).get("fixed", shown)
        for face in render3d.faces_of(model):
            corners += list(face[0]) + [face[0][1] + face[0][2] - face[0][0]]
    low, high = np.min(corners, axis=0), np.max(corners, axis=0)
    scale, moved = shown.get("scale", [1, 1, 1]), shown.get("translation", [0, 0, 0])
    # The size of the form's first star, see CompanionGait.size.
    size = 1.3 + .36 * form
    width, height, length = ((high - low) / 16 * scale * size).tolist()
    foot = ((low[1] - 8) * scale[1] + moved[1]) / 16 * size
    return height, foot, width, length


def main():
    with open(OUT, "w", encoding="utf-8", newline="\n") as out:
        out.write("# companion form height foot width length (blocks); written by resourcepack/legendy_companion_sizes.py\n")
        for hero in range(COMPANIONS):
            for form in FORMS:
                out.write(f"{hero} {form} " + " ".join(f"{v:.3f}" for v in measure(hero, form)) + "\n")


if __name__ == "__main__":
    main()
