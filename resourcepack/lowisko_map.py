"""Wielkie Łowisko: the marks that move over the map of the sea (Java: lowisko/Chart.java) and the fish as icons for windows.

The map itself is painted by the plugin, pixel by pixel. Boats and big fish are marks of the game, which move without the
picture being sent again; they only get pictures of our own here. No other game on the server uses maps.

The game draws a mark with the top of its picture to the south when a player looks south, so a bow that points up here
points the way the player looks. The left and right side may be swapped, so every picture is the same on both sides.

Run it alone (python3 resourcepack/lowisko_map.py) to make only these files again.
"""
import os
import sys

import lowisko_smooth as smooth

SIZE = 32  # pixels of a mark; it covers 8 pixels of the map
SHARP = 8  # drawn this many times larger, then made smaller


def hexrgb(value, alpha=255):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def hull(reach, wide, nose, stern):
    """Half of a boat seen from above, as points from the bow to the stern, mirrored to a whole one."""
    middle = SIZE / 2
    side = [(0, nose), (wide * .55, nose + reach * .22), (wide * .95, nose + reach * .48), (wide, nose + reach * .7),
            (wide * .72, stern)]
    return [((middle + x) * SHARP, y * SHARP) for x, y in side] + \
           [((middle - x) * SHARP, y * SHARP) for x, y in reversed(side)]


def boat(rim, deck, sail, light):
    """A small sailing boat from above: a dark edge that stands out on every water, planks and a full sail."""
    from PIL import Image, ImageDraw

    image = Image.new("RGBA", (SIZE * SHARP, SIZE * SHARP), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.polygon(hull(30, 11.5, 0, 31.5), fill=hexrgb("#1a1208"))
    d.polygon(hull(26, 9.4, 2.6, 29.6), fill=hexrgb(rim))
    d.polygon(hull(21, 7, 6, 27.6), fill=hexrgb(deck))
    for y in (12, 16, 20, 24):
        d.line(((SIZE / 2 - 5) * SHARP, y * SHARP, (SIZE / 2 + 5) * SHARP, y * SHARP), fill=hexrgb("#7a5226"), width=SHARP // 2)
    # The sail is filled by the wind towards the bow.
    d.chord((4.5 * SHARP, 8 * SHARP, 27.5 * SHARP, 27 * SHARP), 180, 360, fill=hexrgb("#1a1208"))
    d.chord((6 * SHARP, 9.6 * SHARP, 26 * SHARP, 25.4 * SHARP), 180, 360, fill=hexrgb(sail))
    d.chord((9 * SHARP, 11.5 * SHARP, 23 * SHARP, 23.5 * SHARP), 180, 360, fill=hexrgb(light))
    d.ellipse((14.6 * SHARP, 16.6 * SHARP, 17.4 * SHARP, 19.4 * SHARP), fill=hexrgb("#1a1208"))
    return image.resize((SIZE, SIZE), Image.LANCZOS)


def shadow():
    """A big fish under the water, seen from above, in rings of the sonar."""
    from PIL import Image, ImageDraw

    image = Image.new("RGBA", (SIZE * SHARP, SIZE * SHARP), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    for reach, alpha in ((15, 90), (11, 130)):
        d.ellipse(((16 - reach) * SHARP, (16 - reach) * SHARP, (16 + reach) * SHARP, (16 + reach) * SHARP),
                  outline=hexrgb("#8fe9ff", alpha + 60), width=SHARP)
    edge, body = hexrgb("#e8fbff"), hexrgb("#12304a")
    for grow, colour in ((1.2, edge), (0, body)):
        d.ellipse(((11.5 - grow) * SHARP, (5 - grow) * SHARP, (20.5 + grow) * SHARP, (23 + grow) * SHARP), fill=colour)
        d.polygon([(16 * SHARP, (19 - grow) * SHARP), ((22.5 + grow) * SHARP, (28 + grow) * SHARP), (16 * SHARP, (25.5 + grow) * SHARP),
                   ((9.5 - grow) * SHARP, (28 + grow) * SHARP)], fill=colour)
        d.polygon([(16 * SHARP, (10 - grow) * SHARP), ((26 + grow) * SHARP, (17 + grow) * SHARP), (16 * SHARP, (17 + grow) * SHARP),
                   ((6 - grow) * SHARP, (17 + grow) * SHARP)], fill=colour)
    return image.resize((SIZE, SIZE), Image.LANCZOS)


def star():
    """An event: a golden star in a ring, seen from far."""
    from PIL import Image, ImageDraw
    import math

    image = Image.new("RGBA", (SIZE * SHARP, SIZE * SHARP), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)

    def points(out, low):
        return [((16 + math.sin(i * math.pi / 5) * (low if i % 2 else out)) * SHARP, (16.6 - math.cos(i * math.pi / 5) * (low if i % 2 else out)) * SHARP)
                for i in range(10)]

    d.polygon(points(16.4, 8.6), fill=hexrgb("#3a1c08"))
    d.polygon(points(12.8, 6), fill=hexrgb("#ff8a1c"))
    d.polygon(points(10.2, 4.7), fill=hexrgb("#ffe14a"))
    d.polygon(points(4.8, 2.3), fill=hexrgb("#fffbe0"))
    return image.resize((SIZE, SIZE), Image.LANCZOS)


def paw():
    """An animal that waits for its fish: a paw on a round sign."""
    from PIL import Image, ImageDraw

    image = Image.new("RGBA", (SIZE * SHARP, SIZE * SHARP), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    for reach, colour in ((15.6, "#22304f"), (13.4, "#ffffff"), (12, "#ff9f45")):
        d.ellipse(((16 - reach) * SHARP, (16 - reach) * SHARP, (16 + reach) * SHARP, (16 + reach) * SHARP), fill=hexrgb(colour))
    ink = hexrgb("#3a1c08")
    # The toes point up; both sides are the same.
    for x, y, wide, high in ((16, 20.2, 5.2, 4.3), (9.6, 14.6, 2, 2.7), (13.4, 10.6, 2.1, 2.9), (18.6, 10.6, 2.1, 2.9), (22.4, 14.6, 2, 2.7)):
        d.ellipse(((x - wide) * SHARP, (y - high) * SHARP, (x + wide) * SHARP, (y + high) * SHARP), fill=ink)
    return image.resize((SIZE, SIZE), Image.LANCZOS)


def flag():
    """Somebody who has taken a fish from somebody else: a black flag with a skull. The bright edge stands out on every water."""
    from PIL import Image, ImageDraw

    image = Image.new("RGBA", (SIZE * SHARP, SIZE * SHARP), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    box = lambda x1, y1, x2, y2, colour: d.rectangle((x1 * SHARP, y1 * SHARP, x2 * SHARP - 1, y2 * SHARP - 1), fill=hexrgb(colour))
    for grow, wood, cloth in ((1.5, "#fff3d0", "#fff3d0"), (0, "#8a5a30", "#17171f")):
        box(3 - grow, 1.5 - grow, 6 + grow, 30.5 + grow, wood)
        box(6 - grow, 3 - grow, 29.5 + grow, 21 + grow, cloth)
    bone = "#fffaf0"
    d.ellipse((11 * SHARP, 5 * SHARP, 24 * SHARP, 15.5 * SHARP), fill=hexrgb(bone))
    box(13.5, 13, 21.5, 18.6, bone)
    for x in (12.9, 18.7):
        d.ellipse((x * SHARP, 8.4 * SHARP, (x + 3.4) * SHARP, 12.4 * SHARP), fill=hexrgb("#17171f"))
    for x in (15.6, 18.4):
        box(x, 15.6, x + 1, 18.6, "#17171f")
    return image.resize((SIZE, SIZE), Image.LANCZOS)


def turned(shapes, tilt, turn, room, most=4):
    """How the game has to turn, move and scale a model of several parts so that it fills ``room`` pixels of a slot; it gets at most
    ``most`` times as big."""
    import math

    a, t = math.radians(turn), math.radians(tilt)
    seen = []
    for x, y, z in (at for shape in shapes for part in shape.get("elements", []) for at in smooth.corners(part)):
        x, y, z = x - 8, y - 8, z - 8
        x, z = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a)
        seen.append((x, y * math.cos(t) - z * math.sin(t)))
    if not seen:
        return None
    wide = max(p[0] for p in seen) - min(p[0] for p in seen)
    high = max(p[1] for p in seen) - min(p[1] for p in seen)
    size = min(room / max(wide, .1), room / max(high, .1), most)
    x = (max(p[0] for p in seen) + min(p[0] for p in seen)) / 2
    y = (max(p[1] for p in seen) + min(p[1] for p in seen)) / 2
    return {"rotation": [tilt, turn, 0], "translation": [round(-x * size, 2), round(-y * size, 2), 0], "scale": [round(size, 3)] * 3}


def whole(g, name):
    """A model of the pack with everything it inherits, or None."""
    import json

    path = os.path.join(g.NS, "models", "item", "lowisko", name + ".json")
    if not os.path.exists(path):
        return None
    with open(path, encoding="utf-8") as f:
        shape = json.load(f)
    if "elements" not in shape and str(shape.get("parent", "")).startswith("mchosting:item/lowisko/"):
        above = whole(g, shape["parent"].rsplit("/", 1)[1])
        shape["elements"] = (above or {}).get("elements", [])
    return shape


def tints(g, name):
    """What a player can paint is painted in this picture too."""
    import json

    path = os.path.join(g.NS, "items", "lowisko", f"{name}.json")
    if not name or not os.path.exists(path):
        return {}
    with open(path, encoding="utf-8") as f:
        found = json.load(f)["model"]
    return {"tints": found["tints"]} if "tints" in found else {}


def thing(g, name, candidates, plain, tilt, turn):
    """``mala_`` for a slot and ``duza_`` for the big picture of a window: our own model if it is there already, or one of the game."""
    for parts in candidates:
        shapes = [whole(g, part) for part in parts]
        if parts and all(shape and shape.get("elements") for shape in shapes):
            break
    else:
        parts, shapes = [], []
    for look, room in (("mala_" if not name.startswith("dodatek") else "", 15.5), ("duza_" if not name.startswith("dodatek") else "duzy_", 46)):
        gui = turned(shapes, tilt, turn, room) if parts else {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [room / 15.5 * .98] * 3}
        pieces = []
        for part in parts or [None]:
            parent = f"mchosting:item/lowisko/{part}" if part else plain
            file = f"{look}{name}" + (f"_{len(pieces)}" if len(parts) > 1 else "")
            g.write_json({"parent": parent, "display": {"gui": gui}}, "models", "item", "lowisko", file + ".json", compact=True)
            pieces.append({"type": "minecraft:model", "model": f"mchosting:item/lowisko/{file}"} | tints(g, part))
        shown = pieces[0] if len(pieces) == 1 else {"type": "minecraft:composite", "models": pieces}
        g.write_json({"model": shown} | ({"oversized_in_gui": True} if room > 16 else {}), "items", "lowisko", f"{look}{name}.json", compact=True)


def shadow_of(g, name):
    """The two pictures of a thing once more, all dark: for what a player can only dream of so far."""
    for look, dark in (("mala_", "cien_"), ("duza_", "duzy_cien_")):
        g.write_json({"parent": f"mchosting:item/lowisko/{look}{name}", "textures": {"p": "mchosting:item/lowisko/paleta_lodki_cien"}},
                     "models", "item", "lowisko", f"{dark}{name}.json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/lowisko/{dark}{name}"}}
                     | ({"oversized_in_gui": True} if look == "duza_" else {}), "items", "lowisko", f"{dark}{name}.json", compact=True)


def names(table):
    """The names of a table of the game (Rod.java and so on), in lower case."""
    import re

    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "lowisko", "src", "main", "java", "pl", "mchosting", "server",
                        "lowisko", table + ".java")
    with open(path, encoding="utf-8") as f:
        text = f.read()
    text = text[text.index("enum " + table):]
    return [n.lower() for n in re.findall(r"^    ([A-Z_]+)\(", text[:text.index(";\n\n")], re.M)]


def things(g):
    import glob

    from PIL import Image

    import lowisko_animals
    import lowisko_bait

    models = os.path.join(g.NS, "models", "item", "lowisko")
    for rod in names("Rod"):
        thing(g, f"wedka_{rod}", [[f"wedka_{rod}"]], "minecraft:item/fishing_rod", 10, -24)
    for boat in names("Boat"):
        parts = sorted(os.path.basename(p)[:-5] for p in glob.glob(os.path.join(models, f"lodka_{boat}_*.json")))
        hull = [p for p in parts if p.endswith("_kadlub")]
        thing(g, f"lodz_{boat}", [[f"lodz_{boat}"], [f"lodka_{boat}"], hull], "minecraft:item/oak_boat", 24, -40)
    dark = Image.new("RGBA", (16, 16))
    for i in range(256):
        dark.putpixel((i % 16, i // 16), hexrgb(("#4f8cb4", "#5a99c0", "#457fa6")[i % 3]))
    g.save(dark, "textures", "item", "lowisko", "paleta_lodki_cien.png")
    for boat in ("scigacz", "piracki", "widmo"):  # those that are given for a deed, see Deed.java
        shadow_of(g, f"lodz_{boat}")
    for trophy in names("Trophy"):
        thing(g, f"trofeum_{trophy}", [[f"trofeum_{trophy}"]], "minecraft:item/bone", 14, 148)
        shadow_of(g, f"trofeum_{trophy}")
    for animal in names("Animal"):
        thing(g, f"zwierz_{animal}", [[f"zwierz_{animal}"]], "minecraft:item/bone", *lowisko_animals.look(animal))
        shadow_of(g, f"zwierz_{animal}")
    for upgrade in names("Upgrade"):
        thing(g, f"dodatek_{upgrade}", [[f"czesc_{upgrade}"]], "minecraft:item/chest_minecart", 20, -32)
    for lure in names("Lure"):
        thing(g, f"przyneta_{lure}", [[f"haczyk_{lure}"]], "minecraft:item/bread", 10, -20)
    for name in lowisko_bait.models():
        thing(g, name, [[name]], "minecraft:item/bundle", *lowisko_bait.look(name))
    for giant in names("Giant"):
        parts = sorted(os.path.basename(p)[:-5] for p in glob.glob(os.path.join(models, f"wielka_{giant}_*.json")))
        for look, dark in (("ikona", False), ("cien", True)):
            head = [p for kind in ("cala", "c0") for p in parts if p.endswith("_cien") == dark and p.split(f"wielka_{giant}_")[1].split("_")[0] == kind]
            shapes = [whole(g, head[0])] if head else []
            gui = turned(shapes, 14, -122, 15.5) if head and shapes[0].get("elements") else None
            g.write_json({"parent": f"mchosting:item/lowisko/{head[0]}", "display": {"gui": gui}} if gui
                         else {"parent": "minecraft:item/" + ("ink_sac" if dark else "tropical_fish")},
                         "models", "item", "lowisko", f"{look}_wielka_{giant}.json", compact=True)
            g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/lowisko/{look}_wielka_{giant}"}},
                         "items", "lowisko", f"{look}_wielka_{giant}.json", compact=True)


def marks(g):
    """The little drawings of the map (ChartMarks.java) as icons for the page of the places."""
    import re

    from PIL import Image

    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "lowisko", "src", "main", "java", "pl", "mchosting", "server",
                        "lowisko", "ChartMarks.java")
    with open(path, encoding="utf-8") as f:
        text = f.read()
    tones = {"k": "#2a1c10", "b": "#b07a3c", "w": "#ffffff", "g": "#b4b4b4", "d": "#707070", "y": "#ffe04a", "r": "#e03a32"}
    drawings = {name.lower(): re.findall(r'"([.a-z]+)"', body) for name, body in
                re.findall(r"Isle\.Mark\.([A-Z]+), new String\[\] \{(.*?)\}", text, re.S)}
    question = re.findall(r'"([.#]+)"', text[text.index("BIG_QUESTION = "):text.index("QUESTION = {\"")])
    drawings["nieznany"] = [row.replace("#", "g") for row in question]
    for name, rows in drawings.items():
        image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y, row in enumerate(rows):
            for x, letter in enumerate(row):
                if letter in tones:
                    image.putpixel((8 - len(row) // 2 + x, 8 - len(rows) // 2 + y), hexrgb(tones[letter]))
        g.save(image, "textures", "item", "lowisko", f"znak_{name}.png")
        g.write_json({"parent": "minecraft:item/generated", "textures": {"layer0": f"mchosting:item/lowisko/znak_{name}"},
                      "display": {"gui": {"scale": [1.5, 1.5, 1.5]}}}, "models", "item", "lowisko", f"znak_{name}.json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/lowisko/znak_{name}"}}, "items", "lowisko",
                     f"znak_{name}.json", compact=True)


MARKS = {
    "player": lambda: boat("#d8452e", "#c08a4a", "#fff8e6", "#ffffff"),
    "frame": lambda: boat("#2f8f4e", "#c08a4a", "#bff5a8", "#e6ffdc"),
    "red_marker": shadow,
    "target_point": star,
    "red_x": paw,
    "black_banner": flag,
}


def build(g):
    import lowisko_bait
    import lowisko_charms
    import lowisko_lures
    import lowisko_treasure
    import lowisko_upgrades
    import lowisko_windows

    lowisko_windows.build(g)
    lowisko_charms.items(g, turned)
    lowisko_upgrades.build(g)
    lowisko_lures.build(g)
    lowisko_bait.build(g, turned)
    lowisko_treasure.build(g)
    things(g)
    marks(g)
    folder = os.path.join(g.OUT, "assets", "minecraft", "textures", "map", "decorations")
    os.makedirs(folder, exist_ok=True)
    for name, draw in MARKS.items():
        draw().save(os.path.join(folder, name + ".png"))


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
