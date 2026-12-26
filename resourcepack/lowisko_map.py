"""Wielkie Łowisko: the marks that move over the map of the sea (Java: lowisko/Chart.java).

The map itself is painted by the plugin, pixel by pixel. Boats and big fish are marks of the game, which move without the
picture being sent again; they only get pictures of our own here. No other game on the server uses maps.

The game draws a mark with the top of its picture to the south when a player looks south, so a bow that points up here
points the way the player looks. The left and right side may be swapped, so every picture is the same on both sides.

Run it alone (python3 resourcepack/lowisko_map.py) to make only these files again.
"""
import os
import sys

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


MARKS = {
    "player": lambda: boat("#d8452e", "#c08a4a", "#fff8e6", "#ffffff"),
    "frame": lambda: boat("#2f8f4e", "#c08a4a", "#bff5a8", "#e6ffdc"),
    "red_marker": shadow,
}


def build(g):
    folder = os.path.join(g.OUT, "assets", "minecraft", "textures", "map", "decorations")
    os.makedirs(folder, exist_ok=True)
    for name, draw in MARKS.items():
        draw().save(os.path.join(folder, name + ".png"))


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
