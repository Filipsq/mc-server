"""Jak złowić Lewiatana: the buoys of the races against the clock (Java: RaceShow.java and Races.java).

wyscig_boja_lewa and wyscig_boja_prawa: the red and the green buoy of a gate. wyscig_meta: the banner between the buoys of
the start and of the finish; it is 46 cubes wide, and RaceShow draws it as wide as the gate. wyscig_flaga: the big start buoy with
its flag beside every pier. wyscig_slup: the light over a buoy of the next gate, white, so that the game can colour it.

splawik_flaga is no part of a race: the float of somebody who fishes from a ship with high sides (Java: Pennant.java).

All of them share one picture of 16 by 16 colours. Run it alone (python3 resourcepack/lowisko_race.py) to make only these files again.
"""
import math
import os
import sys

import lowisko
from lowisko import FOLDER
from lowisko_smooth import SIDES, Slat, bar, element

PICTURE = "paleta_wyscigi"
MOST = 260  # faces of one model
WALLS = ("north", "south", "east", "west")
RED = ("#8f1420", "#c4202c", "#ec3a3a", "#ff6a58")
GREEN = ("#0d6b3c", "#149a50", "#2ccb68", "#7df09a")
GOLD = ("#a86a10", "#e29a1c", "#ffc93c", "#ffe58a")
WHITE = ("#a9bccb", "#d5e1ea", "#f6fafc", "#ffffff")
DARK = ("#0e1722", "#1b2836", "#2b3c4e", "#40566c")
ORANGE = ("#c2500c", "#ee7414", "#ff9226", "#ffb866")


def drum(slats, radius, low, high, colour, top=None, bottom=None):
    """A round body out of two boxes, one turned by 45 degrees: eight sides that catch the light differently."""
    side = radius * .924
    for turn in (0, 45):
        half = side if turn == 0 else side * .995
        faces = {"north": colour[1], "south": colour[1], "west": colour[2] if turn == 0 else colour[1], "east": colour[2], "up": top or colour[3], "down": bottom or colour[0]}
        # The two lids would lie in one plane.
        lift = .05 if turn else 0
        slats.append(Slat((-half, low + lift, -half * .414 * 1.0), (half, high - lift, half * .414 * 1.0), faces, (0, turn, 0)))
        slats.append(Slat((-half * .414, low + .1 + lift, -half), (half * .414, high - .1 - lift, half), faces, (0, turn, 0)))


def buoy(colour):
    """A fat striped buoy that stands in the water, with a basket and a lamp on top."""
    slats = []
    drum(slats, 7.4, -5, -1, DARK)
    drum(slats, 8.2, -1, 2.4, colour)
    drum(slats, 6.6, 2.4, 6, WHITE)
    drum(slats, 5.2, 6, 10, colour)
    drum(slats, 3.4, 10, 12, WHITE)
    for x, z in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        slats.append(bar((x * 2.6, 12, z * 2.6), (x * 1.2, 18, z * 1.2), .8, .8, DARK[2], sides=WALLS))
    drum(slats, 2.6, 18, 19, DARK)
    slats.append(Slat((-1.7, 19, -1.7), (1.7, 22.4, 1.7), f"{colour[3]}*15"))
    slats.append(Slat((-2.1, 22.4, -2.1), (2.1, 23.2, 2.1), DARK[3]))
    return slats


def chess(x, y):
    return DARK[1] if (x + y) % 2 else WHITE[3]


def banner():
    """Chequered cloth on two thin poles; it hangs a little lower in the middle."""
    slats, wide = [], 23
    for side in (-1, 1):
        slats.append(bar((side * wide, -14, 0), (side * wide, 10.5, 0), .8, .8, GOLD[2], sides=WALLS))
        slats.append(Slat((side * wide - .9, 10.5, -.9), (side * wide + .9, 12.3, .9), f"{GOLD[3]}*10", sides=(*WALLS, "up")))
    step, columns, high = wide / 8, 16, 2.2
    for column in range(columns):
        x = -wide + column * step
        sag = 1.6 * (1 - ((x + step / 2) / wide) ** 2)
        for row in range(3):
            low = 3 + row * high - sag
            slats.append(Slat((x, low, -.2), (x + step, low + high, .2), chess(column, row), sides=("north", "south")))
        for low, thick in ((3 - sag - .7, .7), (3 + 3 * high - sag, .7)):
            slats.append(Slat((x, low, -.3), (x + step, low + thick, .3), GOLD[2], sides=("north", "south", "up", "down")))
    return slats


def flag():
    """The start buoy: a big golden one with a pole and a chequered flag that waves."""
    slats = []
    drum(slats, 7.4, -15, -12.5, DARK)
    drum(slats, 8.6, -12.5, -9.6, GOLD)
    drum(slats, 7, -9.6, -7, WHITE)
    drum(slats, 5.4, -7, -4.6, RED)
    drum(slats, 3.2, -4.6, -3.4, WHITE)
    slats.append(bar((0, -3.4, 0), (0, 22.6, 0), 1, 1, {"north": WHITE[1], "south": WHITE[1], "west": WHITE[2], "east": WHITE[2]}, sides=WALLS))
    slats.append(Slat((-1.2, 22.4, -1.2), (1.2, 24, 1.2), f"{GOLD[3]}*15"))
    columns, long, high = 7, 2.6, 2.9
    x, bend = .5, lambda i: 1.7 * math.sin(i * .95) * min(1, i / 2)
    for column in range(columns):
        a, b = bend(column), bend(column + 1)
        turn = -math.degrees(math.atan2(b - a, long))
        length = math.hypot(long, b - a) / 2 + .05
        middle = (x + long / 2, 0, (a + b) / 2)
        for row in range(4):
            low = 10.2 + row * high - .25 * column
            slats.append(Slat((middle[0] - length, low, middle[2] - .18), (middle[0] + length, low + high, middle[2] + .18), chess(column, row), (0, turn, 0), ("north", "south")))
        x += long
    return slats


def pennant():
    """A slim float with a tall pole and a little flag, which one sees over the side of a ship. The water comes up to -13."""
    slats = []
    drum(slats, 2.4, -19, -15.4, DARK)
    drum(slats, 3.2, -15.4, -11, ORANGE)
    drum(slats, 2.3, -11, -9, WHITE)
    slats.append(bar((0, -24, 0), (0, 22.6, 0), .9, .9, {"north": WHITE[1], "south": WHITE[1], "west": WHITE[2], "east": WHITE[2]}, sides=WALLS))
    slats.append(Slat((-1, 22.4, -1), (1, 24, 1), GOLD[3]))
    long, bend = 2.5, lambda i: 1.3 * math.sin(i * 1.1) * min(1, i / 2)
    for column in range(6):
        a, b = bend(column), bend(column + 1)
        half = math.hypot(long, b - a) / 2 + .05
        x, z = .45 + (column + .5) * long, (a + b) / 2
        tone = WHITE[3] if column == 1 else ORANGE[2 if b > a else 1]
        # Two tails at its end.
        for low, high in ((12.6, 21.8),) if column < 4 else ((12.6, 16.6), (17.8, 21.8)) if column == 4 else ((12.6, 15), (19.4, 21.8)):
            low, high = low - .2 * column, high - .2 * column
            slats.append(Slat((x - half, low, z - .2), (x + half, high, z + .2), tone, (0, -math.degrees(math.atan2(b - a, long)), 0)))
    return slats


def light():
    """A slim column of light: a bright core in a soft shell, fainter towards its top. White, so that the game can colour it."""
    slats, steps, high = [], 12, 4
    for half, solid in ((1.6, 190), (4.2, 80)):
        for step in range(steps):
            part = (step + .5) / steps
            shine = round(solid * min(1, (1 - part) / .7) / 8) * 8
            if shine >= 26:
                low = step * high - 24
                slats.append(Slat((-half, low, -half), (half, low + high, half), f"#ffffff~{shine}*15", sides=WALLS))
    return slats


MODELS = {"wyscig_boja_lewa": lambda: buoy(RED), "wyscig_boja_prawa": lambda: buoy(GREEN), "wyscig_meta": banner, "wyscig_flaga": flag, "wyscig_slup": light, "splawik_flaga": pennant}


def build(g):
    from PIL import Image

    palette = lowisko.Palette()

    def face(colour):
        out = {"texture": "#p", "uv": palette.uv(colour)}
        if "~" in colour:
            out["tintindex"] = 0
        return out

    for name, make in MODELS.items():
        elements = []
        for slat in make():
            box = element(slat, face)
            tones = [slat.tone(side) for side in slat.sides if slat.tone(side)]
            if "*" in tones[0]:
                box["light_emission"] = int(tones[0].partition("*")[2])
            elements.append(box)
        faces = sum(len(e["faces"]) for e in elements)
        print(f"{name:20} {faces:4} faces")
        assert faces <= MOST, f"{name} has {faces} faces"
        assert all(-16 <= v <= 32 for e in elements for v in e["from"] + e["to"]), f"{name} is too big for a model"
        g.write_json({"textures": {"p": f"mchosting:item/{FOLDER}/{PICTURE}"}, "elements": elements}, "models", "item", FOLDER, name + ".json", compact=True)
        item = {"type": "minecraft:model", "model": f"mchosting:item/{FOLDER}/{name}"}
        if name == "wyscig_slup":
            item["tints"] = [{"type": "minecraft:custom_model_data", "index": 0, "default": 0xFFC93C}]
        g.write_json({"model": item}, "items", FOLDER, name + ".json", compact=True)
    print(len(palette.cells), "colours of 256")
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for colour, i in palette.cells.items():
        image.putpixel((i % 16, i // 16), lowisko.recolour(colour, None))
    g.save(image, "textures", "item", FOLDER, PICTURE + ".png")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
