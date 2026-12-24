"""Legends 2026-12: big floating models above the stands of the Colosseum (items legendy/plaza/*).

Every model is voxel art built here in code: a dict {(x, y, z): colour} on a grid of half pixels, whose outside is
covered with as few faces as possible, because the player's game draws every one of them in every frame. The display
centres the model's 16-pixel cube, so the models are built around (8, 8, 8) and about 16 pixels tall: a display scale
of N makes a model about N blocks tall. Front is +z in the file.

    cd resourcepack && python3 -c "import generator, legendy_plaza; legendy_plaza.build(generator)"
    python3 legendy_plaza.py preview DIR    # isometric pictures of every model, to check them
"""

import math
import random
import sys

CELL = .5  # one voxel is half a pixel

COLORS = {
    "steel": "c9d3df", "steel_dark": "8e9bab", "edge": "f4f8ff", "gold": "f6c453", "gold_dark": "a87a22",
    "gold_light": "ffe08a", "teal": "20d6c7", "teal_dark": "11867f", "emerald": "2fbf8f", "emerald_dark": "1d7a5c",
    "grip": "4a2f1b", "wood": "6b4424", "wood_light": "8a5a30", "string": "e8fbff", "cream": "f3e6c4",
    "cream_dark": "d9c79c", "leather": "1b4a5f", "leather_dark": "123548", "navy": "10182c", "white": "f1f5ff",
    "ruby": "d8454f", "violet": "8a5cd6", "silver": "dfe4ea", "violet_dark": "5a3596", "silver_dark": "9aa3ad",
    "silver_light": "f7f9fb", "bronze": "c8813e", "bronze_dark": "8a5326", "bronze_light": "e8ab6c",
}


class Voxels:
    def __init__(self):
        self.cells = {}

    def put(self, x, y, z, color):
        self.cells[(int(x), int(y), int(z))] = color

    def box(self, x0, y0, z0, x1, y1, z1, color):
        """Fills cells x0..x1, y0..y1, z0..z1 (inclusive)."""
        for x in range(int(x0), int(x1) + 1):
            for y in range(int(y0), int(y1) + 1):
                for z in range(int(z0), int(z1) + 1):
                    self.put(x, y, z, color)

    def lathe(self, y0, y1, radius, color, center=(16, 16), hollow=None):
        """A round solid: for each layer y the radius(y) in cells; colour may be a function of (y, angle)."""
        cx, cz = center
        for y in range(y0, y1 + 1):
            r = radius(y)
            if r <= 0:
                continue
            inner = hollow(y) if hollow else -1
            for x in range(int(cx - r - 1), int(cx + r + 2)):
                for z in range(int(cz - r - 1), int(cz + r + 2)):
                    d = math.hypot(x + .5 - cx, z + .5 - cz)
                    if d <= r and d > inner:
                        c = color(y, math.atan2(z + .5 - cz, x + .5 - cx), d) if callable(color) else color
                        self.put(x, y, z, c)

    def mirror_x(self, axis=16):
        """Copies every cell to the other side of x = axis (cells x and 2*axis-1-x)."""
        for (x, y, z), c in list(self.cells.items()):
            self.cells.setdefault((2 * axis - 1 - x, y, z), c)


# Which way a face looks: its axis (0..2) and whether it is on the far end of the cell.
OUTWARDS = {"east": (0, 1), "west": (0, 0), "up": (1, 1), "down": (1, 0), "south": (2, 1), "north": (2, 0)}


def surface(cells):
    """What shows of the cells, as few rectangles of equal colour as possible: (side, lowest corner, highest corner,
    colour) in cells, flat on the side. Every one of them is a face the game draws in every frame."""
    out = []
    for side, (axis, far) in OUTWARDS.items():
        across, along = [i for i in range(3) if i != axis]
        layers = {}
        for cell, color in cells.items():
            beside = list(cell)
            beside[axis] += 1 if far else -1
            if tuple(beside) not in cells:
                layers.setdefault(cell[axis] + far, {})[cell[across], cell[along]] = color
        for depth, open_cells in sorted(layers.items()):
            while open_cells:
                (a, b), color = min(open_cells.items())

                def wide(row, start):
                    end = start
                    while open_cells.get((end, row)) == color:
                        end += 1
                    return end

                def tall(column, start):
                    end = start
                    while open_cells.get((column, end)) == color:
                        end += 1
                    return end

                a1, b1 = wide(b, a), b + 1
                while all(open_cells.get((i, b1)) == color for i in range(a, a1)):
                    b1 += 1
                a2, b2 = a + 1, tall(a, b)
                while all(open_cells.get((a2, i)) == color for i in range(b, b2)):
                    a2 += 1
                if (a2 - a) * (b2 - b) > (a1 - a) * (b1 - b):
                    a1, b1 = a2, b2
                for i in range(a, a1):
                    for j in range(b, b1):
                        del open_cells[i, j]
                lo, hi = [depth] * 3, [depth] * 3
                lo[across], lo[along], hi[across], hi[along] = a, b, a1, b1
                out.append((side, lo, hi, color))
    return out


def elements(v):
    """Model elements in pixels; the grid's middle (16, 16, 16) is the model's middle (8, 8, 8)."""
    parts = []
    for side, lo, hi, color in surface(v.cells):
        a = [8 + (n - 16) * CELL for n in lo]
        b = [8 + (n - 16) * CELL for n in hi]
        assert all(-16 <= value <= 32 for value in a + b), (lo, hi)
        parts.append({"from": a, "to": b, "faces": {side: {"texture": "#" + color, "uv": [0, 0, 16, 16]}}})
    return parts


# ---------------------------------------------------------------------------------------------- models

def sword():
    v = Voxels()
    # Blade with a bright edge and a darker fuller, pointing up; centre column x = 15..16.
    for y in range(11, 31):
        half = 2 if y < 28 else 1 if y < 30 else 0
        for x in range(16 - half - 1, 16 + half + 1):
            edge = x in (16 - half - 1, 16 + half)
            v.put(x, y, 15, "edge" if edge else "steel")
            v.put(x, y, 16, "edge" if edge else "steel")
        if half >= 1 and y < 27:
            v.put(15, y, 17, "steel_dark")
            v.put(16, y, 17, "steel_dark")
            v.put(15, y, 14, "steel_dark")
            v.put(16, y, 14, "steel_dark")
    v.put(15, 31, 15, "edge")
    v.put(16, 31, 16, "edge")
    # Cross-guard: gold, curled ends, a teal gem in the middle.
    v.box(9, 9, 14, 22, 10, 17, "gold")
    v.box(8, 10, 14, 9, 11, 17, "gold_dark")
    v.box(22, 10, 14, 23, 11, 17, "gold_dark")
    v.box(14, 9, 17, 17, 11, 18, "teal")
    v.box(14, 9, 13, 17, 11, 13, "teal")
    # Grip wrapped in leather with gold rings, and the pommel.
    for y in range(3, 9):
        v.box(15, y, 15, 16, y, 16, "gold_dark" if y in (4, 7) else "grip")
    v.box(14, 1, 14, 17, 2, 17, "gold")
    v.box(15, 0, 15, 16, 0, 16, "gold_dark")
    v.box(15, 1, 17, 16, 2, 18, "teal")
    return v


def bow():
    v = Voxels()
    # A recurve bow standing up: wooden limbs bending back, gold tips, a glowing string and an arrow.
    for y in range(1, 31):
        t = (y - 16) / 15
        x = 13 + round(4 * (1 - t * t)) - (2 if abs(t) > .85 else 0)
        color = "gold" if abs(t) > .82 else "wood_light" if abs(t) < .12 else "wood"
        v.box(x, y, 15, x + 1, y, 16, color)
        if abs(t) < .12:
            v.box(x + 2, y, 15, x + 2, y, 16, "gold_dark")
    for y in range(2, 30):
        v.put(12, y, 15, "string")
    # Arrow across the middle.
    v.box(10, 16, 15, 26, 16, 16, "wood_light")
    v.box(26, 15, 15, 28, 17, 16, "steel")
    v.put(29, 16, 15, "edge")
    v.box(8, 15, 15, 10, 15, 16, "teal")
    v.box(8, 17, 15, 10, 17, 16, "teal")
    return v


def book(turning=False):
    """An open book of summoning: violet covers with gold corners and spine, cream pages with lines of writing, a teal
    summoning circle over it. With {@code turning} one page of the right half stands up, half way through a turn: the
    lobby swaps the two models now and then, so the book seems to leaf through itself."""
    v = Voxels()

    def at(s):
        """Height and depth of a point s cells up the page (the book stands tilted towards the front, +z)."""
        return 6 + s * .9, 19 - s * .45

    for x in range(3, 29):
        side = abs(x - 15.5)
        bulge = round(side * .2)
        for s in range(0, 17):
            y, z = at(s)
            z += bulge * .5
            cover = x in (3, 28) or s in (0, 16)
            corner = x in (3, 4, 27, 28) and s in (0, 1, 15, 16)
            v.put(x, y, z - 1, "gold" if corner else "violet_dark" if cover else "violet")
            if not cover:
                if turning and x > 16:
                    continue
                text = s % 3 == 1 and 6 <= side <= 11.5 and (x * 7 + s) % 5
                v.put(x, y, z, "navy" if text else "cream" if (x + s) % 9 else "cream_dark")
    if turning:
        # The right page lifted from the spine: a sheet rising towards the viewer, with the right half's text under it.
        for x in range(17, 28):
            for s in range(1, 16):
                y, z = at(s)
                text = s % 3 == 1 and 6 <= x - 15.5 <= 11.5 and (x * 3 + s) % 4
                v.put(x, y, z + .5 * round(abs(x - 15.5) * .2), "navy" if text else "cream")
        for i in range(0, 9):
            lift = i * .95
            x = 16 + round(math.cos(math.radians(70)) * i)
            for s in range(1, 16):
                y, z = at(s)
                v.put(x, y + 1, z + 1 + lift, "cream" if s % 4 else "cream_dark")
    for s in range(0, 17):
        y, z = at(s)
        v.box(15, y, z - 2, 16, y, z, "gold_dark" if s % 4 == 0 else "gold")
    # A glowing summoning circle and rune floating over the pages.
    for a in range(0, 360, 10):
        x = 16 + 7 * math.cos(math.radians(a))
        y = 26 + 3 * math.sin(math.radians(a))
        v.put(x, y, 12, "teal")
    v.box(15, 23, 12, 16, 29, 12, "emerald")
    v.box(12, 25, 12, 19, 26, 12, "emerald")
    return v


def book_turn():
    return book(turning=True)


def crest():
    v = Voxels()
    # A teal banner on a dark pole behind a heater shield with a gold border and crossed silver swords.
    v.box(5, 29, 13, 26, 30, 14, "wood")
    v.box(4, 29, 13, 4, 30, 14, "gold")
    v.box(27, 29, 13, 27, 30, 14, "gold")
    for y in range(4, 29):
        for x in range(7, 25):
            tail = y < 8 and abs(x - 15.5) < (8 - y) * 1.2
            if tail:
                continue
            border = x in (7, 24) or y == 28
            v.put(x, y, 13, "gold" if border else "teal_dark")
    for y in range(6, 27):
        t = (y - 6) / 20
        half = 7 if t > .45 else round(7 * math.sqrt(max(0, t / .45)))
        for x in range(16 - half, 16 + half):
            border = x in (16 - half, 16 + half - 1) or y == 26
            v.put(x, y, 15, "gold" if border else "leather")
            v.put(x, y, 14, "gold_dark")
    for i in range(14):
        for x0, step in ((10, 1), (21, -1)):
            x, y = x0 + step * i * .8, 9 + i
            v.put(x, y, 16, "silver" if i > 2 else "gold")
    v.box(15, 21, 16, 16, 22, 16, "teal")
    return v


def swords():
    v = Voxels()
    # Two broad swords crossed in an X behind a round gold medal with a ruby.
    for sx, depth in ((1, 15), (-1, 17)):
        for i in range(36):
            t = i / 35
            cx, cy = 16 + sx * (11 - 22 * t), 1 + 29 * t
            if t < .14:
                color, width = ("gold" if t < .04 else "grip"), 1
            elif t < .19:
                color, width = "gold", 4
            else:
                color, width = ("edge" if t > .9 else "steel"), 1 if t < .94 else 0
            for w in range(-width, width + 1):
                # Spread across the blade, perpendicular to its direction (1, 1) or (-1, 1).
                v.put(round(cx + w * .7), round(cy - sx * w * .7 * sx * -1 * sx), depth, color)
                v.put(round(cx + w * .7) + (1 if sx > 0 else 0), round(cy - w * .7 * sx), depth, color)
    for x in range(10, 22):
        for y in range(9, 21):
            d = math.hypot(x + .5 - 16, y + .5 - 15)
            if d <= 5.5:
                v.put(x, y, 19, "gold" if d > 4 else "gold_light" if d > 2.2 else "ruby")
                v.put(x, y, 18, "gold_dark")
    return v


def trophy():
    v = Voxels()

    def radius(y):
        if y <= 1:
            return 7
        if y <= 3:
            return 5.5
        if y <= 5:
            return 3
        if y <= 9:
            return 1.6
        if y <= 11:
            return 3 + (y - 9)
        return 5 + 4 * math.sin(min(1, (y - 11) / 14) * math.pi / 2)

    def color(y, angle, d):
        if y <= 1:
            return "gold_dark" if y == 0 else "gold"
        if 16 <= y <= 17:
            return "teal" if int(math.degrees(angle) // 30) % 2 else "gold_light"
        return "gold_light" if math.cos(angle - .6) > .6 and y > 11 else "gold"

    v.lathe(0, 26, radius, color, hollow=lambda y: radius(y) - 1.5 if y >= 22 else -1)
    # Handles: loops on both sides of the bowl.
    for a in range(-90, 91, 8):
        x = round(8 + 3.5 * math.cos(math.radians(a)))
        y = round(19 + 4.5 * math.sin(math.radians(a)))
        for side in (1, -1):
            px = 16 + side * x - (1 if side < 0 else 0)
            v.box(px, y, 15, px, y, 16, "gold")
    # A star gem on the front of the cup.
    v.box(15, 18, 25, 16, 21, 25, "ruby")
    v.box(14, 19, 25, 17, 20, 25, "ruby")
    return v


def cup(metal):
    """A small cup for the podium of the Hall of Challenges, in gold, silver or bronze: a foot, a stem, a bowl and two
    handles, about 16 pixels tall like the other models."""
    v = Voxels()

    def radius(y):
        if y <= 1:
            return 6
        if y <= 3:
            return 4
        if y <= 8:
            return 1.6
        if y <= 10:
            return 2.5 + (y - 8)
        return 4.5 + 3.5 * math.sin(min(1, (y - 10) / 14) * math.pi / 2)

    def color(y, angle, d):
        if y == 0:
            return metal + "_dark"
        if y in (16, 17) or y >= 25:
            return metal + "_light"
        return metal + "_light" if math.cos(angle - .6) > .7 and y > 10 else metal

    v.lathe(0, 26, radius, color, hollow=lambda y: radius(y) - 1.5 if y >= 21 else -1)
    for a in range(-90, 91, 9):
        x = round(8 + 3 * math.cos(math.radians(a)))
        y = round(18 + 4 * math.sin(math.radians(a)))
        for side in (1, -1):
            px = 16 + side * x - (1 if side < 0 else 0)
            v.box(px, y, 15, px, y, 16, metal)
    return v


def egg():
    v = Voxels()

    def radius(y):
        u = (y + .5 - 15) / 15
        return max(0, 10.5 * math.sqrt(max(0, 1 - u * u)) * (1 - .18 * u))

    rng = random.Random(7)
    spots = [(rng.uniform(-math.pi, math.pi), rng.randint(3, 27)) for _ in range(14)]

    def color(y, angle, d):
        if abs(y - 13) <= 1:
            return "gold" if y != 13 else "gold_light"
        crack = abs(math.sin(angle * 3 + y * .45)) < .09 and 6 < y < 26
        if crack:
            return "teal"
        for a, sy in spots:
            if abs(sy - y) <= 1 and abs((angle - a + math.pi) % (2 * math.pi) - math.pi) < .2:
                return "emerald"
        return "emerald_dark" if y < 8 else "leather" if y > 22 else "teal_dark"

    v.lathe(0, 29, radius, color)
    return v


def arrow():
    """The arrow of the tutorial, pointing down at the place to go to: a round head and shaft with bright rims."""
    v = Voxels()

    def color(y, angle, d):
        if y in (13, 14):
            return "gold_dark"
        if y in (15, 29) or (y < 13 and y % 5 == 4):
            return "gold_light"
        return "gold_light" if y == 0 else "gold"

    v.lathe(0, 14, lambda y: 1 + y * .78 if y < 14 else 10.9, color)
    v.lathe(15, 29, lambda y: 5.2 if y < 29 else 4.2, color)
    return v


MODELS = {
    "sword": sword, "bow": bow, "book": book, "book_turn": book_turn, "crest": crest, "swords": swords,
    "trophy": trophy, "egg": egg, "cup_gold": lambda: cup("gold"), "cup_silver": lambda: cup("silver"),
    "cup_bronze": lambda: cup("bronze"), "arrow": arrow,
}


def textures(g):
    from PIL import Image
    rng = random.Random(2612)
    for name, value in COLORS.items():
        tile = Image.new("RGB", (16, 16))
        base = bytes.fromhex(value)
        for x in range(16):
            for y in range(16):
                light = rng.uniform(.95, 1.05) + (.1 if y == 0 or x == 0 else -.1 if y == 15 or x == 15 else 0)
                tile.putpixel((x, y), tuple(min(255, int(c * light)) for c in base))
        g.save(tile, "textures", "item", "legendy", "plaza", name + ".png")


def build(g):
    textures(g)
    for key, make in MODELS.items():
        parts = elements(make())
        hues = sorted({face["texture"][1:] for p in parts for face in p["faces"].values()})
        model = {
            "textures": {h: "mchosting:item/legendy/plaza/" + h for h in hues} | {"particle": "#" + hues[0]},
            "elements": parts,
            "display": {"gui": {"rotation": [20, 30, 0], "scale": [.6, .6, .6]}},
        }
        g.write_json(model, "models", "item", "legendy", "plaza", key + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/plaza/" + key}},
                     "items", "legendy", "plaza", key + ".json")


def preview(folder):
    """Isometric pictures of the models, front and back, for checking by eye."""
    import os
    import voxels
    from PIL import Image
    os.makedirs(folder, exist_ok=True)
    sheet = []
    for key, make in MODELS.items():
        cells = make().cells
        views = []
        for turn in (2, 0):
            scene = voxels.Scene()
            for (x, y, z), c in cells.items():
                # voxels: x right-down, y left-down, z up; turn the model so its front (+z) faces the viewer.
                px, py = (x, 31 - z) if turn == 0 else (31 - x, z)
                scene.cubes[(px, py, y)] = voxels.rgb("#" + COLORS[c])
            image, _ = scene.render(6)
            views.append(image)
        w = sum(i.width for i in views) + 20
        h = max(i.height for i in views)
        card = Image.new("RGBA", (w, h), (16, 24, 44, 255))
        x = 0
        for image in views:
            card.alpha_composite(image, (x, h - image.height))
            x += image.width + 20
        card.save(os.path.join(folder, "plaza_" + key + ".png"))
        sheet.append((key, len(elements(make()))))
    return sheet


if __name__ == "__main__" and len(sys.argv) > 2 and sys.argv[1] == "preview":
    for key, count in preview(sys.argv[2]):
        print(key, count, "faces")
