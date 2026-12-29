"""Wielkie Łowisko: the crew of a boat, its windows and its flag (Java: CrewWindow.java, PerkWindow.java, RightsWindow.java, BannerWindow.java, Banner.java).

pictures() are the parts of the windows; lowisko_windows.py puts them into the font.

The flag is a model of boxes, so it can be seen from both sides: a pole, a cloth with a band along both edges, and a sign in the
middle of it. It needs no picture of its own: every box takes the white cell of a palette that is there, and the game colours it.
A sign is a grid of 16 by 16 that lies a little in front of the cloth on both sides. The item asks the numbers in
custom_model_data what to show: the first one is the sign, the second one how long the pole is, and the first switch adds the
golden edge of the last step of "Bandera". The colours are the cloth, the band and the sign.

Where the flag stands on each boat is in STANDS and goes into lowisko/src/main/resources/flagi.json.

Run it alone (python3 resourcepack/lowisko_crew.py) to make the models again; the pictures come with lowisko_windows.py.
"""
import json
import math
import os
import sys

import lowisko_smooth as smooth

FOLDER = "lowisko"
HERE = os.path.dirname(os.path.abspath(__file__))
TABLE = os.path.join(HERE, "..", "lowisko", "src", "main", "resources", "flagi.json")
PALETTE = "paleta_lodki_statki"
WHITE, SOFT, GOLD = "#ffffff", "#bfd8e8", "#ffc93c"

HEAD = 3  # how many times as big as in a slot the head of a member is


# ---- the signs ---------------------------------------------------------------------------------------------------------

# In the order of Emblem.java, four side by side.
SHEETS = {
    ("ryba", "kotwica", "mewa", "gwiazda"): """
        ................ .......##....... ................ .......##.......
        ................ ......####...... ................ .......##.......
        ................ ......#..##..... ................ ......####......
        ...............# ......####...... ................ ......####......
        ..#######.....## ......####...... ..###......###.. .....######.....
        .##########..### .......##....... .#####....#####. ################
        ###..########### ....########.... #######..####### .##############.
        ###..########### ....########.... ##...######...## ..############..
        ################ ..#....##....#.. #.....####.....# ...##########...
        ################ .###...##...###. ......####...... ....########....
        .##########.#### #####..##..##### .......##....... ....########....
        ..#######.....## .###...##...###. ................ ...##########...
        .....##........# ..###..##...##.. ................ ...####..####...
        ................ ..####.##.####.. ................ ..####....####..
        ................ ...##########... ................ ..##........##..
        ................ .....######..... ................ ................
    """,
    ("serce", "fala", "slonce", "ksiezyc"): """
        ................ ................ .......##....... ................
        ................ ...###.....###.. .......##....... ......##........
        ...####..####... ..#####...#####. ..##........##.. ....###.........
        ..############.. .##...##.##...## ..###.####.###.. ...####.........
        .##############. ##.....###.....# ....########.... ..#####.........
        .##############. ................ ...##########... ..#####.........
        .##############. ...###.....###.. ...##########... ..#####.........
        .##############. ..#####...#####. ##.##########.## ..#####.........
        ..############.. .##...##.##...## ##.##########.## ..#####.........
        ...##########... ##.....###.....# ...##########... ..######........
        ....########.... ................ ...##########... ..#######.......
        .....######..... ...###.....###.. ....########.... ..#########..##.
        ......####...... ..#####...#####. ..###.####.###.. ...###########..
        .......##....... .##...##.##...## ..##........##.. ....#########...
        ........#....... ##.....###.....# .......##....... ......#####.....
        ................ ................ .......##....... ................
    """,
    ("ster", "haczyk", "muszla", "statek"): """
        .......##....... ........###..... ................ .......##.......
        .......##....... .......#####.... ................ .......##.......
        ..##...##...##.. .......#...##... ....########.... .......###......
        ..############.. .......#####.... ...###.##.###... ......#####.....
        ...##########... ........###..... ..####.##.####.. .....#######....
        ...##########... .........##..... ..#.##.##.##.#.. ....#########...
        ...##########... .........##..... .###.####.#.###. ...##########...
        #######..####### ..##.....##..... .####.#..#.####. ...###########..
        #######..####### ..##.....##..... .####.#..#.####. ..#############.
        ...##########... .####....##..... .#####....#####. .......##.......
        ...##########... #####....##..... .#####....#####. .......##.......
        ...##########... ..##....###..... ..#####..#####.. .###############
        ..############.. ..###...##...... ....########.... .##############.
        ..##...##...##.. ...#######...... .....######..... ..############..
        .......##....... ....#####....... .....######..... ..############..
        .......##....... ......#......... ................ ...##########...
    """,
    ("latarnia", "wieloryb", "zolw", "krab"): """
        .......##....... ................ .......##....... ................
        ......####...... ..##.##......... ......####...... .#.#........#.#.
        .....######..... ..#####......... ......####...... ##.##......##.##
        ##...##..##...## ....#......##### .##...####...##. ######.....#####
        ####.##..##.#### ....#......####. ####.######.#### #####......#####
        ####.##..##.#### ....#####...###. #######..####### .####......####.
        ##...######...## ..#########..##. .######..######. ..##..####..##..
        ................ .###########.##. ...####..####... ...###########..
        .....######..... ###.###########. ...#........#... ...###.##.###...
        .....######..... ###.###########. ...####..####... ...###.##.###...
        ................ ###############. ..#####..#####.. ...##########...
        ....########.... #############... .######..######. ..############..
        ....########.... .###########.... .##############. .##.########.##.
        ................ ................ .###..####..###. ..##..#####.##..
        ...##########... ................ ................ .##..........##.
        ...##########... ................ ................ ................
    """,
    ("koniczyna", "lapa", "korona", "osmiornica"): """
        ...###....###... ................ ................ ......####......
        ..#####..#####.. ....###..###.... ................ ....########....
        ..######.#####.. ....###..###.... ................ ....########....
        ..######.#####.. ...####..####... .......##....... ...##########...
        ...#####.####... ....###..###.... .......##....... ...##########...
        .....###.##..... .##.###..###.##. .#....####....#. ...##..##..##...
        ................ ####........#### .##..######..##. ...##..##..##...
        ...#####.####... ####...##...#### .###.######.###. ...##########...
        ..######.#####.. ####.######.#### ..############.. ...##########...
        ..######.#####.. .#..########..#. ..############.. ...##########...
        ..#####..#####.. ....########.... ..############.. ...##.####.##...
        ...###.#..###... ....########.... ................ ...##.####.##...
        .......##....... ....########.... ..############.. .####.####.####.
        ........##...... ....########.... ..############.. .####.####.####.
        .........##..... .....######..... ................ ......####......
        ................ ................ ................ ................
    """,
    ("trojzab", "plomien", "snieg", "blyskawica"): """
        ................ ................ .......##....... ..........#.....
        ..##...##...##.. ........#....... .......##....... .........##.....
        ..##...##...##.. .......###...... ......####...... ........##......
        .####.####.####. .......####..... ......####...... .......###......
        ..##...##...##.. .......#####.... .####..##..####. .......###......
        ..##...##...##.. ......######.... ..####.##.####.. ......###.......
        ..##...##...##.. ....#.#######... ..############.. .....########...
        ..############.. ...##########... .....######..... ....########....
        ..############.. ..######.#####.. ......####...... ...########.....
        .......##....... ..#####..#####.. ..############.. .......####.....
        .......##....... ..####....####.. ..####.##.####.. .......###......
        .......##....... ...###....###... .####..##..####. .......##.......
        .......##....... ...###....###... ......####...... ......##........
        .......##....... ...###....###... ......####...... ......#.........
        .......##....... ....########.... .......##....... ......#.........
        .......##....... .......##....... .......##....... ................
    """,
}
SIGNS = {name: [row.split()[i] for row in rows.strip().split("\n")] for names, rows in SHEETS.items() for i, name in enumerate(names)}
CELLS = 16

# The sign of the black flag, see Theft.java. It comes after the others, and no crew can choose it.
BLACK = "czaszka"
SIGNS[BLACK] = """
    .....######.....
    ...##########...
    ..############..
    ..##...##...##..
    ..##...##...##..
    ..############..
    ...####..####...
    ....########....
    ....##.##.##....
    .##..........##.
    .####......####.
    ...####..####...
    .....######.....
    ...####..####...
    .####......####.
    .##..........##.
""".split()


def boxes(sign):
    """A sign as few rectangles: (left, top, right, bottom) in cells. The biggest one that fits comes first."""
    left = {(x, y) for y, row in enumerate(SIGNS[sign]) for x, c in enumerate(row) if c == "#"}
    found = []
    while left:
        best = (0,)
        for x, y in sorted(left, key=lambda p: (p[1], p[0])):
            wide = CELLS
            for y2 in range(y, CELLS):
                run = 0
                while run < wide and (x + run, y2) in left:
                    run += 1
                if run == 0:
                    break
                wide = run
                if wide * (y2 - y + 1) > best[0]:
                    best = (wide * (y2 - y + 1), x, y, x + wide, y2 + 1)
        _, x1, y1, x2, y2 = best
        left -= {(x, y) for x in range(x1, x2) for y in range(y1, y2)}
        found.append((x1, y1, x2, y2))
    return found


# ---- the flag ----------------------------------------------------------------------------------------------------------

# In units of a model, 16 to a block: the pole stands upright at z = 0 and the cloth goes back to the stern (+z), as on the boats.
# y = 0 is the lower edge of the cloth, and there is the joint too: the longest poles would not fit into a model above their foot.
HIGH, BAND, THICK = 12.0, 2.0, .22
LOW = .4  # what is left of the pole above the cloth
# Three pieces one behind the other, how long they are and how far they are turned: so it billows also when nothing moves.
PIECES = ((4.2, 5.0), (9.6, -7.0), (4.2, 8.0))
FIRST = .3  # where the first one begins
SIGN = 7.8  # how big the sign is
WOOD = "#8a5a30"

# Where the flag stands on every boat. The foot of the pole in blocks as in lowisko_trophies.py (x to the right of who looks
# ahead, y up from the water, the bow to -z), blocks of 16 units, how long the pole is in units, and the part of the boat that gives way.
STANDS = {
    "tratwa": ((1.1, .95, 1.6), 1.1, 24, None),
    "lodz": ((-.62, .95, 2.35), 1.3, 24, None),
    "ponton": ((.75, .85, 2.0), 1.1, 24, None),
    "zaglowka": ((.85, 1.2, 3.35), 1.5, 22, None),
    "kuter": ((-1.05, 2.72, 3.1), 1.75, 22, None),
    "skuter": ((.3, .75, 1.4), .8, 22, None),
    "smocza": ((0, 8.55, -.48), 2.0, 15.5, None),
    "motorowka": ((-.82, .99, 3.23), 1.2, 24, "flaga"),
    "parowiec": ((1.12, 2.0, 4.2), 1.8, 24, "flaga"),
    "trawler": ((1.3, 1.7, 4.4), 1.9, 34, None),
    "fregata": ((0, 10.2, 1.43), 2.6, 15.5, None),
    "podwodna": ((0, 3.0, 2.0), 1.4, 22, None),
    "scigacz": ((.9, 2.9, 3.5), 1.1, 20, None),
    "piracki": ((0, 10.5, .48), 2.6, 15.5, "flaga"),
    "widmo": ((0, 10.2, 1.43), 2.6, 15.5, None),
}
POLES = sorted({pole for _, _, pole, _ in STANDS.values()})
SHORT = POLES[0]  # in the windows
FLAT = ("west", "east")

# The big flag of the tab, the one of its own window and the little one of an invitation: how much room there is, in pixels, and
# how far the middle of that is right of and below the middle of the slot the flag lies in.
LOOKS = {"duza": (48, 44, 0, -1), "wielka": (82, 63.5, 0, 9), "mala": (15, 13.5, 0, 0)}
TILT, TURN = 6, 102


def pieces():
    """(where a piece of the cloth begins, how it is turned, how long it is)."""
    x, z = 0.0, FIRST
    for wide, turn in PIECES:
        yield x, z, turn, wide
        x += math.sin(math.radians(turn)) * wide
        z += math.cos(math.radians(turn)) * wide


def on(piece, low, high, tint, sides):
    """A box on a piece of the cloth."""
    x, z, turn, _ = piece
    return smooth.Slat((low[0] + x, low[1], low[2] + z), (high[0] + x, high[1], high[2] + z), tint, (0, turn, 0), sides, (x, 0, z))


def cloth():
    """Tint 0 is the cloth itself and 1 the bands."""
    out = []
    for i, piece in enumerate(pieces()):
        wide, last = piece[3], i == len(PIECES) - 1
        for low, high, tint, edge in ((0, BAND, 1, "down"), (HIGH - BAND, HIGH, 1, "up")):
            out.append(on(piece, (-THICK, low, 0), (THICK, high, wide), tint, FLAT + (edge,) + (("south",) if last else ())))
        if not last:
            out.append(on(piece, (-THICK, BAND, 0), (THICK, HIGH - BAND, wide), 0, FLAT))
            continue
        # The end is cut out in steps, the deepest in the middle.
        for low, high, off, more in ((BAND, BAND + 1.4, 0, ("south", "up")), (BAND + 1.4, BAND + 2.8, 1.3, ("south", "up")),
                                     (BAND + 2.8, HIGH - BAND - 2.8, 2.6, ("south",)), (HIGH - BAND - 2.8, HIGH - BAND - 1.4, 1.3, ("south", "down")),
                                     (HIGH - BAND - 1.4, HIGH - BAND, 0, ("south", "down"))):
            out.append(on(piece, (-THICK, low, 0), (THICK, high, wide - off), 0, FLAT + more))
    return out


def pole(long):
    """Tint 0 is wood and 1 the golden knob."""
    foot, top = HIGH + LOW - long, HIGH + LOW
    return [smooth.Slat((-.45, foot, -.45), (.45, top, .45), 0, sides=("west", "east", "north", "south", "down")),
            smooth.Slat((-.8, top, -.8), (.8, top + 1.4, .8), 1)]


def gold():
    """The golden edge."""
    out = []
    for i, piece in enumerate(pieces()):
        wide, last = piece[3], i == len(PIECES) - 1
        out += [on(piece, (-THICK - .1, y, 0), (THICK + .1, y + .55, wide), 0, FLAT + ("up", "down")) for y in (-.55, HIGH)]
        if last:
            out += [on(piece, (-THICK - .1, -.55, wide), (THICK + .1, BAND + 1.4, wide + .55), 0, FLAT + ("up", "down", "south")),
                    on(piece, (-THICK - .1, HIGH - BAND - 1.4, wide), (THICK + .1, HIGH + .55, wide + .55), 0, FLAT + ("up", "down", "south"))]
    return out


def sign(name):
    """On both sides of the middle piece. Its narrow sides are too narrow to be seen."""
    piece, cell, far = list(pieces())[1], SIGN / CELLS, THICK + .16
    left, top = (PIECES[1][0] - SIGN) / 2, HIGH / 2 + SIGN / 2
    return [on(piece, (-far, top - y2 * cell, left + x1 * cell), (far, top - y1 * cell, left + x2 * cell), 0, FLAT) for x1, y1, x2, y2 in boxes(name)]


def white(g):
    """Where the palette is white: (column, row)."""
    from PIL import Image

    image = Image.open(os.path.join(g.NS, "textures", "item", FOLDER, PALETTE + ".png")).convert("RGBA")
    return next((x, y) for y in range(16) for x in range(16) if image.getpixel((x, y)) == (255, 255, 255, 255))


def shape(slats, cell):
    x, y = cell
    face = lambda tint: {"texture": "#p", "uv": [x + .25, y + .25, x + .75, y + .75], "tintindex": tint}
    out = []
    for slat in slats:
        tint, slat.colour = slat.colour, "white"
        out.append(smooth.element(slat, lambda _, tint=tint: face(tint)))
    assert all(-16 <= v <= 32 for box in out for v in box["from"] + box["to"]), "too big for a model"
    return out


def constant(colour):
    return {"type": "minecraft:constant", "value": int(colour[1:], 16)}


def chosen(index, colour):
    return {"type": "minecraft:custom_model_data", "index": index, "default": int(colour[1:], 16)}


def seen(elements, tilt, turn, wide, high, right, down):
    """How the game has to turn, move and scale a model so that it fills so much room of a window."""
    a, t = math.radians(turn), math.radians(tilt)
    points = []
    for x, y, z in (corner for box in elements for corner in smooth.corners(box)):
        x, y, z = x - 8, y - 8, z - 8
        x, z = x * math.cos(a) + z * math.sin(a), z * math.cos(a) - x * math.sin(a)
        points.append((x, y * math.cos(t) - z * math.sin(t)))
    low, top = ([pick(p[i] for p in points) for i in range(2)] for pick in (min, max))
    size = min(wide / (top[0] - low[0]), high / (top[1] - low[1]), 4)
    return {"rotation": [tilt, turn, 0], "scale": [round(size, 3)] * 3,
            "translation": [round(right - (low[0] + top[0]) / 2 * size, 2), round(-down - (low[1] + top[1]) / 2 * size, 2), 0]}


def build(g):
    import lowisko_map

    assert list(SIGNS) == [*lowisko_map.names("Emblem"), BLACK], "Emblem.java has other signs"
    assert list(STANDS) == lowisko_map.names("Boat"), "Boat.java has other boats"
    cell = white(g)
    base = {"textures": {"p": f"mchosting:item/{FOLDER}/{PALETTE}", "particle": f"mchosting:item/{FOLDER}/{PALETTE}"}}
    item = lambda name: f"mchosting:item/{FOLDER}/{name}"
    write = lambda data, name: g.write_json(data, "models", "item", FOLDER, name + ".json", compact=True)
    parts = {"plotno": shape(cloth(), cell), "brzeg": shape(gold(), cell)}
    parts |= {f"drzewce_{i}": shape(pole(long), cell) for i, long in enumerate(POLES)}
    parts |= {f"znak_{name}": shape(sign(name), cell) for name in SIGNS}
    for name, elements in parts.items():
        write(base | {"elements": elements}, "flaga_" + name)
    for look, room in LOOKS.items():
        gui = seen(parts["plotno"] + parts["brzeg"] + parts["drzewce_0"], TILT, TURN, *room)
        for name in parts:
            if (not name.startswith("drzewce") or name == "drzewce_0") and name != "znak_" + BLACK:
                # Lit from the front: from the side, as a block is, its colours would be half as bright as the balls they are chosen with.
                write({"parent": item("flaga_" + name), "gui_light": "front", "display": {"gui": gui}}, f"{look}_flaga_{name}")

    def flag(look):
        """All of it: from which files, and whether the pole is always the short one."""
        model = lambda name, *tints: {"type": "minecraft:model", "model": item(f"{look}flaga_{name}"), "tints": list(tints)}
        wood = lambda i: model(f"drzewce_{i}", constant(WOOD), constant(GOLD))
        by = lambda index, entries: {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data", "index": index,
                                     "entries": [{"threshold": i, "model": one} for i, one in entries], "fallback": {"type": "minecraft:empty"}}
        return {"type": "minecraft:composite", "models": [
            model("plotno", chosen(0, "#2f6fd8"), chosen(1, GOLD)),
            wood(0) if look else by(1, [(i, wood(i)) for i in range(len(POLES))]),
            by(0, [(i + 1, model("znak_" + name, chosen(2, "#fffaf0"))) for i, name in enumerate(SIGNS) if not (look and name == BLACK)]),
            {"type": "minecraft:condition", "property": "minecraft:custom_model_data", "index": 0,
             "on_true": model("brzeg", constant(GOLD)), "on_false": {"type": "minecraft:empty"}}]}

    g.write_json({"model": flag("")}, "items", FOLDER, "flaga_zalogi.json", compact=True)
    for look in LOOKS:
        g.write_json({"model": flag(look + "_"), "oversized_in_gui": True}, "items", FOLDER, look + "_flaga.json", compact=True)
    # The same signs to choose from in the window of the flag: flat, twelve pixels of a slot wide.
    small = 12 / CELLS
    for name in (name for name in SIGNS if name != BLACK):
        flat = [smooth.Slat((x1 * small - 6, 6 - y2 * small, 0), (x2 * small - 6, 6 - y1 * small, .1), 0, sides=("south",)) for x1, y1, x2, y2 in boxes(name)]
        write({"gui_light": "front", **base, "elements": shape(flat, cell)}, "znak_flagi_" + name)
        g.write_json({"model": {"type": "minecraft:model", "model": item("znak_flagi_" + name), "tints": [chosen(0, WHITE)]}},
                     "items", FOLDER, f"znak_flagi_{name}.json", compact=True)
    # The head of somebody with their skin, as big as the niche beside the plate. The game draws it upside down around a corner of its block:
    # half a turn and half a block to two sides put it where a model of its size would stand, and then its middle goes to the middle of the slot.
    stands = {"translation": [.5, 0, .5], "left_rotation": [1, 0, 0, 0], "right_rotation": [0, 0, 0, 1], "scale": [1, 1, 1]}
    g.write_json({"model": {"type": "minecraft:special", "base": item("duza_glowa"), "model": {"type": "minecraft:player_head"}, "transformation": stands},
                  "oversized_in_gui": True}, "items", FOLDER, "duza_glowa.json", compact=True)
    middle = 4 * HEAD * math.cos(math.radians(30))
    write({"parent": "minecraft:item/template_skull",
           "display": {"gui": {"rotation": [30, 45, 0], "translation": [0, round(middle, 2), 0], "scale": [HEAD] * 3}}}, "duza_glowa")
    count = lambda name: sum(len(box["faces"]) for box in parts[name])
    print(f"flag: {count('plotno') + count('drzewce_0')} faces, signs {min(count('znak_' + n) for n in SIGNS)} to {max(count('znak_' + n) for n in SIGNS)},"
          f" golden edge {count('brzeg')}")
    rows = []
    for boat, ((x, y, z), size, long, away) in STANDS.items():
        row = {"at": [x, round(y + (long - HIGH - LOW) * size / 16, 4), z], "scale": size, "pole": POLES.index(long), "instead": away and f"lodka_{boat}_{away}"}
        rows.append(f'  "{boat}": {json.dumps(row)}')
    with open(TABLE, "w", encoding="utf-8") as file:
        file.write("{\n" + ",\n".join(rows) + "\n}\n")


# ---- the pictures of the windows ---------------------------------------------------------------------------------------

# The upper edges of the rows of slots: in the window, and below its buttons.
ROWS = [17, 35, 53, 71, 89, 107]
BELOW = [138, 156, 174]
# The rows of the table that says who may do what; the last one lies below the buttons.
ANSWERS = [53, 71, 89, 138]
PERKS = {"koje": "#a8682c", "szanty": "#1c8a44", "wiosla": "#2f8fe0", "ladownia": "#17a596", "nauka": "#3a55c8", "lina": "#c93a2e",
         "szalupa": "#7a3fd0", "bandera": "#d0408f"}


def lettering(w, image, x, y, words, size, colour=WHITE, middle=True):
    """Words that never change are painted at once. Places are in pixels of the picture; y is the line they stand on."""
    from PIL import ImageDraw, ImageFont

    face, d = ImageFont.truetype(w.FACE, size), ImageDraw.Draw(image)
    if middle:
        x -= face.getlength(words) / 2
    d.text((x, y), words, font=face, fill=w.rgb(colour), anchor="ls", stroke_width=3, stroke_fill=w.rgb(w.INK))
    d.text((x, y), words, font=face, fill=w.rgb(colour), anchor="ls")
    return image


def chest(w, size):
    """The shells of a crew."""
    def paint(d, u):
        d.rounded_rectangle((4 * u, 14 * u, 96 * u, 90 * u), radius=12 * u, fill=w.rgb(w.INK))
        d.rounded_rectangle((11 * u, 21 * u, 89 * u, 48 * u), radius=11 * u, fill=w.rgb("#c98a4a"))
        d.rectangle((11 * u, 52 * u, 89 * u, 83 * u), fill=w.rgb("#9a5a28"))
        for x in (20, 70):
            d.rectangle((x * u, 21 * u, (x + 10) * u, 83 * u), fill=w.rgb(GOLD))
        d.rounded_rectangle((38 * u, 38 * u, 62 * u, 68 * u), radius=5 * u, fill=w.rgb(w.INK))
        d.rounded_rectangle((43 * u, 43 * u, 57 * u, 63 * u), radius=3 * u, fill=w.rgb("#fff0b0"))
    return w.big(size, paint)


def coffer(w):
    """The upper right corner of what a crew buys: it pays from its chest and not from the shells of the player."""
    image = w.sheet(57, 14)
    w.plate(image, (0, .5, 57, 13.5), "#3a2606", "#1f1503", GOLD, 3.4, .6)
    image.alpha_composite(chest(w, 11), (w.s(2.4), w.s(1.6)))
    return image


def perk(w, size, name):
    """The sign of something a crew can buy, see Perk.java."""
    c, ink, sand, light = w.rgb, w.INK, "#ffe0b0", "#ffd84a"

    def paint(d, u):
        def at(*points):
            return [(x * u, y * u) for x, y in points]

        def line(*points, colour=WHITE, wide=9):
            d.line(at(*points), fill=c(colour), width=round(wide * u), joint="curve")

        def disc(x, y, across, up, colour):
            d.ellipse(((x - across) * u, (y - up) * u, (x + across) * u, (y + up) * u), fill=c(colour))

        d.rounded_rectangle((2 * u, 2 * u, 98 * u, 98 * u), radius=22 * u, fill=c(ink))
        d.rounded_rectangle((7 * u, 7 * u, 93 * u, 93 * u), radius=17 * u, fill=c(PERKS[name]))
        if name == "koje":  # a hammock with somebody in it
            for x in (20, 80):
                line((x, 18), (x, 84), colour=sand)
            d.chord((16 * u, 8 * u, 84 * u, 76 * u), 14, 166, fill=c(WHITE))
            disc(39, 37, 9, 9, light)
        elif name == "szanty":  # two notes
            line((36, 72), (36, 24), (76, 17), (76, 62))
            line((36, 34), (76, 27))
            for x, y in ((27.5, 72), (67.5, 63)):
                disc(x, y, 13.5, 11, light)
        elif name == "wiosla":  # two oars, one over the other
            for side, colour in ((1, WHITE), (-1, light)):
                f = lambda x: 50 + side * (x - 50)
                line((f(24), 84), (f(68), 30), colour=sand)
                d.polygon(at((f(60), 34), (f(72), 12), (f(86), 23), (f(71), 43)), fill=c(colour))
        elif name == "ladownia":  # a crate with a fish on it
            d.rounded_rectangle((16 * u, 24 * u, 84 * u, 84 * u), radius=6 * u, fill=c("#ffd9a0"), outline=c(ink), width=round(4 * u))
            d.rectangle((16 * u, 36 * u, 84 * u, 40 * u), fill=c(ink))
            disc(42, 61, 18, 13, "#2f8fe0")
            d.polygon(at((54, 61), (76, 48), (76, 74)), fill=c("#2f8fe0"))
            disc(34.5, 58.5, 3.5, 3.5, ink)
        elif name == "nauka":  # an open book under a star
            d.polygon(at((12, 40), (48, 48), (48, 86), (12, 78)), fill=c(WHITE))
            d.polygon(at((88, 40), (52, 48), (52, 86), (88, 78)), fill=c("#d5e2ee"))
            star = [(-math.pi / 2 + i * math.pi / 5, 8.5 if i % 2 else 20) for i in range(10)]
            d.polygon(at(*((50 + r * math.cos(a), 28 + r * math.sin(a)) for a, r in star)), fill=c(light))
        elif name == "lina":  # a knot in a rope
            line((8, 62), (32, 56), colour=sand, wide=13)
            line((68, 44), (92, 38), colour=sand, wide=13)
            disc(50, 50, 24, 24, ink)
            disc(50, 50, 20, 20, light)
            line((38, 62), (62, 38), colour="#fff3b0", wide=8)
            line((34, 48), (50, 33), colour="#c98414", wide=6)
            line((50, 67), (66, 52), colour="#c98414", wide=6)
        elif name == "szalupa":  # a dinghy that leaps over a wave
            d.polygon(at((14, 40), (86, 40), (72, 66), (28, 66)), fill=c(sand))
            line((12, 40), (88, 40), colour=light, wide=8)
            line((40, 52), (22, 26), wide=7)
            line((60, 52), (78, 26), wide=7)
            line(*((x, 80 + 5 * math.sin(x * .2)) for x in range(12, 90, 3)), colour="#d8c4ff", wide=8)
        else:  # a flag
            line((24, 12), (24, 90), colour=sand)
            d.polygon(at((28, 16), (86, 16), (72, 36), (86, 56), (28, 56)), fill=c(WHITE))
            d.rectangle((28 * u, 30 * u, 74 * u, 42 * u), fill=c(light))
    return w.big(size, paint)


# What stands in a cell of the table: its plate, the word, its colour and the sign before it. The dark ones cannot be changed.
WORDS = {"tak": (("#4fd06a", "#1f8a3c", "#b8ffb0"), "Tak", WHITE, True), "nie": (("#b84a40", "#6e221e", "#f0907e"), "Nie", "#ffd9d2", False),
         "pyta": (("#ffcf4d", "#c98414", "#fff2b8"), "Pyta", WHITE, None), "zawsze": (("#2f6a4c", "#1a4433", "#4d8f70"), "Tak", "#b8d8c4", True),
         "nigdy": (("#33475a", "#22323f", "#5d7488"), "Nie", "#a9bccb", False)}


def answer(w, kind):
    from PIL import ImageFont

    look, word, colour, good = WORDS[kind]
    image = w.simple(35.5, 17.5, *look, 3, .8, .16)
    wide = ImageFont.truetype(w.FACE, 32).getlength(word)
    if good is None:
        return lettering(w, image, image.width / 2, 47, word, 32, colour)

    def mark(d, u):
        lines = (((12, 52), (40, 80), (90, 22)),) if good else (((18, 18), (82, 82)), ((82, 18), (18, 82)))
        for thick, tone in ((34, w.INK), (18, colour)):
            for line in lines:
                d.line([(x * u, y * u) for x, y in line], fill=w.rgb(tone), width=round(thick * u), joint="curve")
    left = (image.width - wide - w.s(7) - 7) / 2
    image.alpha_composite(w.big(7, mark), (round(left), 21))
    return lettering(w, image, left + w.s(7) + 7, 47, word, 32, colour, False)


# The rows of both tables and the heads of their columns, see Rights.java and Duty.java.
LINES = {"wejsc": ("Wejść", "na łódkę"), "lowic": ("Łowić", "z pokładu"), "sterowac": ("Trzymać", "ster"),
         "zapraszac": ("Zapraszać", "ludzi"), "wyrzucac": ("Wyrzucać", "ludzi"), "kupowac": ("Kupować", "ulepszenia"), "flaga": ("Zmieniać", "flagę")}
FIRST_TABLE = 3  # so many of them belong to the first table
HEADS = {"zaloga": "Załoga", "znajomy": "Znajomi", "obcy": "Obcy", "kapitan": "Kapitan", "bosman": "Bosman", "marynarz": "Marynarz"}
# What somebody is, in one line under their name.
PEOPLE = {"kapitan": ("Kapitan", GOLD), "bosman": ("Bosman", GOLD), "marynarz": ("Marynarz", SOFT), "zaloga": ("Załoga", SOFT),
          "znajomy": ("Znajomy", SOFT), "obcy": ("Obcy", SOFT), "pyta_zaloga": ("Załoga, chce wejść", "#fff3b0"),
          "pyta_znajomy": ("Znajomy chce wejść", "#fff3b0"), "pyta_obcy": ("Obcy chce wejść", "#fff3b0")}


def lamp(w, lit):
    """Whether somebody plays."""
    def paint(d, u):
        d.ellipse((0, 0, 100 * u, 100 * u), fill=w.rgb(w.INK))
        d.ellipse((16 * u, 16 * u, 84 * u, 84 * u), fill=w.rgb("#5fe06b" if lit else "#6f8496"))
    return w.big(5, paint)


def step(w, bought):
    from PIL import ImageDraw

    image = w.sheet(5, 5)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((0, 0, 19, 19), radius=5, fill=w.rgb(w.INK))
    d.rounded_rectangle((3, 3, 16, 16), radius=3, fill=w.rgb(GOLD if bought else "#28536e"))
    if bought:
        d.rectangle((5, 5, 14, 8), fill=w.rgb("#ffeaa6"))
    return image


def pictures(windows):
    """name: (picture, upper edges in the window)."""
    w = windows
    button = {"niebieski": ("#3fa9ee", "#1a64a8", "#b4e6ff"), "zloty": ("#ffcf4d", "#c98414", "#fff2b8"), "szary": ("#4a5b6b", "#2c3a47", "#7f93a5")}
    all_ = {"cztery_niebieski": (w.simple(71.5, 18, *button["niebieski"], 3.4, .8, .2), [89])}
    for name in ("zloty", "szary"):
        all_["dwa_" + name] = (w.simple(35.5, 18, *button[name], 3.4, .8, .2), [107])
    # The crew itself.
    all_["tor_zalogi"] = (w.simple(97, 7, "#061524", "#0a2236", "#28536e", 2.2, .5), [58])
    all_["skrzynia"] = (chest(w, 14), [71])
    people = {"tak": ("#1f5f86", "#123c58", "#4fa9d4", 2.6, .7, .06), "nie": ("#0e2c40", "#0a2032", "#1f4a63", 2.6, .6), "wybrana": ("#a8741a", "#5e3c0a", "#fff0b0", 2.6, .9)}
    for name, look in people.items():
        all_["czlowiek_" + name] = (w.simple(71.5, 17.5, *look), BELOW)
    for name, (words, colour) in PEOPLE.items():
        all_["rola_" + name] = (lettering(w, w.sheet(70, 7), 3, 18, words, 26, colour, False), [top + 11 for top in BELOW])
    for name, on_ in (("tak", True), ("nie", False)):
        all_["stan_" + name] = (lamp(w, on_), [top + 11 for top in BELOW])
        all_["krok_" + name] = (step(w, on_), [top + 10 for top in ROWS[1:5]])
    # What it buys.
    all_["skarbiec"] = (coffer(w), [7])
    cards = {"": ("#17496a", "#0d2d44", "#2f7aa0", 2.6, .7), "_brak": ("#0e2c40", "#0a2032", "#1f4a63", 2.6, .6),
             "_wybrane": ("#a8741a", "#5e3c0a", "#fff0b0", 2.6, .9), "_pelne": ("#1f6e48", "#12402c", "#5fc98a", 2.6, .7)}
    for name, look in cards.items():
        all_["ulepszenie" + name] = (w.simple(79.5, 17.5, *look), ROWS[1:5])
    for i, name in enumerate(PERKS):
        all_["zaloga_" + name] = (perk(w, 14, name), [ROWS[1 + i // 2] + 2])
    all_["mniejszy_zamek"] = (w.lock(6.5), [top + 10 for top in ROWS[1:5]])
    all_["muszelka_mala"] = (w.shell(6.5), [top + 10 for top in ROWS[1:5]])
    # Who may do what.
    for name in WORDS:
        all_["prawo_" + name] = (answer(w, name), ANSWERS)
    for name, words in HEADS.items():
        plate = w.simple(35.5, 14, "#2f7fb0", "#164a70", "#8fd4f5", 3, .7, .12)
        all_["kolumna_" + name] = (lettering(w, plate, 71, 38, words, 26 if name == "marynarz" else 28), [37])
    for i, (name, (first, second)) in enumerate(LINES.items()):
        plate = lettering(w, w.simple(53, 17.5, "#113c58", "#0a2538", "#2f7aa0", 2.6, .6), 14, 25, first, 23, SOFT, False)
        all_["wiersz_" + name] = (lettering(w, plate, 14, 57, second, 32, WHITE, False), [ANSWERS[i if i < FIRST_TABLE else i - FIRST_TABLE]])
    # Who is on the boat, or would like to be.
    all_["gosc"] = (w.simple(89.5, 17.5, *people["tak"]), BELOW)
    all_["gosc_pyta"] = (w.simple(89.5, 17.5, *people["wybrana"]), BELOW)
    for name, words, look in (("wpusc", "Wpuść", ("#4fd06a", "#1f8a3c", "#b8ffb0")), ("nie_wpuszczaj", "Nie", ("#b84a40", "#6e221e", "#f0907e"))):
        all_[name] = (lettering(w, w.simple(35.5, 17.5, *look, 3, .8, .16), 71, 46, words, 30), BELOW)
    all_["wysadz"] = (lettering(w, w.simple(71.5, 17.5, "#f0604a", "#a82a22", "#ffc2b0", 3, .8, .16), 143, 46, "Wysadź na brzeg", 30), BELOW)
    # The flag.
    all_["nisza_flagi"] = (w.simple(89.5, 71.5, "#2a86b8", "#0c3450", "#8fd4f5", 4, .8), [35])
    return all_


# Pictures of all windows that these need at other heights too.
MORE = {"cztery_zloty": [89], "cztery_szary": [89], "guzik_niebieski": [89], "zamek": [top + 9 for top in BELOW], "w_prawo": [158]} | {
    f"pasek_{1 << bit}": [59] for bit in range(6)}


if __name__ == "__main__":
    sys.path.insert(0, HERE)
    import generator

    build(generator)
