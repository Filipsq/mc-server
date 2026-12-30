"""Jak złowić Lewiatana: the rods covered with gold (Java: lowisko/Mastery.java, Tackle.java, Bob.java, Twin.java, RodWindow.java).

The float of a golden rod is golden on the water too (Bob.java). Nothing is sculpted here. All rods take their colours from one small picture (paleta_wedki.png), so a golden rod is the same model
with another picture: every colour turns into gold of the same brightness. What gives light keeps its colour (the lamp of the
lighthouse, the embers of the magma), and so does the one ornament that says which rod it is.

Run it alone (python3 resourcepack/lowisko_gold.py) after lowisko_rods.py, lowisko_twin.py and lowisko_map.py.
"""
import colorsys
import json
import os
import sys

FOLDER = "lowisko"
PLAIN = ("patyk", "bambusowa")
# From the darkest to the brightest gold.
RAMP = ((0, "#2c1a06"), (.18, "#5e3a0c"), (.36, "#a06a14"), (.54, "#d99a1e"), (.7, "#ffc531"), (.85, "#ffe27a"), (1, "#fff6cf"))


def rgb(colour):
    return tuple(int(colour[i:i + 2], 16) for i in (1, 3, 5))


def gold(pixel):
    light = (.3 * pixel[0] + .59 * pixel[1] + .11 * pixel[2]) / 255
    light = min(1, .12 + light * .95)
    for (a, low), (b, high) in zip(RAMP, RAMP[1:]):
        if light <= b:
            part = (light - a) / (b - a)
            return tuple(round(x + (y - x) * part) for x, y in zip(rgb(low), rgb(high)))
    return rgb(RAMP[-1][1])


def cell(uv):
    return int((uv[0] + uv[2]) / 2), int((uv[1] + uv[3]) / 2)


def kept(shape, picture):
    """The squares of the picture that stay as they are: the white of the line, light, and the strongest colour of the ornament."""
    stay, sizes = {(0, 0)}, {}
    for box in shape["elements"]:
        sides = [b - a for a, b in zip(box["from"], box["to"])]
        for side, face in box["faces"].items():
            at = cell(face["uv"])
            if box.get("light_emission"):
                stay.add(at)
                continue
            hue, much, bright = colorsys.rgb_to_hsv(*(c / 255 for c in picture.getpixel(at)[:3]))
            axis = {"east": 0, "west": 0, "up": 1, "down": 1}.get(side, 2)
            size = sides[0] * sides[1] * sides[2] / max(sides[axis], .01)
            if much > .45 and bright > .35 and not .07 < hue < .17:
                family = round(hue * 12) % 12
                sizes.setdefault(family, {}).setdefault(at, 0)
                sizes[family][at] += size
    if sizes:
        # The smaller of the two largest families: the largest one is the rod itself and becomes gold.
        order = sorted(sizes.values(), key=lambda one: -sum(one.values()))
        if len(order) > 1:
            stay |= set(order[1])
    return stay


def build(g):
    from PIL import Image

    base = g.SOURCE if hasattr(g, "SOURCE") else g.NS
    models = os.path.join(base, "models", "item", FOLDER)
    picture = Image.open(os.path.join(base, "textures", "item", FOLDER, "paleta_wedki.png")).convert("RGBA")
    names = sorted(f[6:-5] for f in os.listdir(models) if f.startswith("wedka_") and f.endswith("_rzut.json"))
    for name in (n[:-5] for n in names):
        if name in PLAIN:
            continue
        with open(os.path.join(models, f"wedka_{name}.json"), encoding="utf-8") as f:
            stay = kept(json.load(f), picture)
        image = Image.new("RGBA", picture.size)
        for x in range(picture.width):
            for y in range(picture.height):
                pixel = picture.getpixel((x, y))
                image.putpixel((x, y), pixel if (x, y) in stay else (*gold(pixel), 255))
        g.save(image, "textures", "item", FOLDER, f"zlota_paleta_{name}.png")
        colours = {"textures": {"p": f"mchosting:item/{FOLDER}/zlota_paleta_{name}"}}
        look = lambda own: {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/zlota_{own}"}
        own = [f"wedka_{name}", f"wedka_{name}_rzut", f"duza_wedka_{name}", f"mala_wedka_{name}"] + [f"wedka_{name}_{i}" for i in range(5)]
        for one in own + [f"splawik_{name}"]:
            g.write_json({"parent": f"mchosting:item/{FOLDER}/{one}", **colours}, "models", "item", FOLDER, f"zlota_{one}.json", compact=True)
        # The plain rod says how it is seen in the hand, in a fight and on the water (lowisko_rods.py): the golden one the same way.
        for one in (f"wedka_{name}", f"wedka_{name}_hol", f"splawik_{name}"):
            with open(os.path.join(base, "items", FOLDER, one + ".json"), encoding="utf-8") as f:
                seen = f.read()
            for thing in ("wedka_", "splawik_"):
                seen = seen.replace(f"mchosting:item/{FOLDER}/{thing}", f"mchosting:item/{FOLDER}/zlota_{thing}")
            g.write_json(json.loads(seen), "items", FOLDER, f"zlota_{one}.json", compact=True)
        for one in own[2:]:
            big = {"oversized_in_gui": True} if one.startswith("duza") else {}
            g.write_json({"model": look(one), **big}, "items", FOLDER, f"zlota_{one}.json", compact=True)
    print(len(names) - len(PLAIN), "golden rods")


if __name__ == "__main__":
    here = os.path.dirname(os.path.abspath(__file__))
    if len(sys.argv) > 1:  # a trial: python3 lowisko_gold.py PACK_TO_READ FOLDER_TO_WRITE
        source, out = sys.argv[1:3]

        class g:
            SOURCE = os.path.join(source, "assets", "mchosting")

            @staticmethod
            def place(path):
                full = os.path.join(out, "assets", "mchosting", *path)
                os.makedirs(os.path.dirname(full), exist_ok=True)
                return full

            @staticmethod
            def write_json(data, *path, compact=False):
                with open(g.place(path), "w", encoding="utf-8") as f:
                    json.dump(data, f, ensure_ascii=False, separators=(",", ":"))

            @staticmethod
            def save(image, *path):
                image.save(g.place(path), optimize=True)
    else:
        sys.path.insert(0, here)
        import generator as g
    build(g)
