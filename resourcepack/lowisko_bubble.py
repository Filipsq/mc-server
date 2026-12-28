"""Jak złowić Lewiatana: the cloud over an animal that waits for a fish (Java: Bubble.java, the numbers must match).

The cloud is a sign of the font mchosting:lowisko_dymek, put together from four pictures, because the game takes none that is wider or
higher than 256 pixels. The fish in it is a model of its own; the words are the letters of the windows (lowisko_windows.py, which has to
run first) without their edge, in the fonts lowisko_dymek/s, m and l.

Run it alone: python3 resourcepack/lowisko_bubble.py
"""
import os
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter

FOLDER = "lowisko_dymek"

# Pixels of the font: the cloud with its tail, and how many pixels of the picture are in one of them.
WIDE, HIGH = 116, 92
FINE = 4
# The two halves lie over each other a little, so that no light shines through between them.
OVER = 1

INK, PAPER, SHADE = "#22304f", "#ffffff", "#cfe3f6"

# Circles the cloud is made of, x and y from its upper left corner, and the two that lead down to the animal.
PUFFS = ((24, 25, 17), (43, 18, 15.5), (63, 16.5, 15), (83, 19, 15.5), (97, 30, 14), (100, 47, 13.5), (93, 60, 13), (74, 64, 13), (54, 65.5, 12.5),
         (34, 63, 13), (18, 56, 13), (14, 41, 12.5))
MIDDLE = (14, 22, 102, 66)
TAIL = ((60, 81.5, 4.4), (56, 88.3, 2.5))


def rgb(colour, solid=255):
    return (*(int(colour[i:i + 2], 16) for i in (1, 3, 5)), solid)


def shape(k, shrink=0.0):
    """The cloud as a mask, smaller by so many pixels on every side."""
    mask = Image.new("L", (WIDE * k, HIGH * k), 0)
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle([v * k for v in (MIDDLE[0] + shrink, MIDDLE[1] + shrink, MIDDLE[2] - shrink, MIDDLE[3] - shrink)], 12 * k, fill=255)
    for x, y, r in PUFFS + TAIL:
        r -= shrink
        if r > 0:
            d.ellipse(((x - r) * k, (y - r) * k, (x + r) * k, (y + r) * k), fill=255)
    return mask


def cloud():
    k = FINE * 3
    image = Image.new("RGBA", (WIDE * k, HIGH * k), rgb(INK, 0))
    image.paste(rgb(INK), (0, 0), shape(k))
    inner = shape(k, 1.7)
    image.paste(rgb(SHADE), (0, 0), inner)
    # The light comes from above: the lower edge of every puff lies in the shade.
    light = ImageChops.multiply(inner, ImageChops.offset(shape(k, 2.6), 0, -int(2.4 * k)))
    image.paste(rgb(PAPER), (0, 0), light.filter(ImageFilter.GaussianBlur(k * .5)))
    # Nothing of the blur may lie on the edge.
    image.putalpha(ImageChops.lighter(shape(k), Image.new("L", image.size, 0)))
    return image.resize((WIDE * FINE, HIGH * FINE), Image.LANCZOS)


def clock():
    """The time that is left stands beside it; tinted by the game."""
    k = 32
    image = Image.new("RGBA", (9 * k, 9 * k), (255, 255, 255, 0))
    d = ImageDraw.Draw(image)
    d.ellipse((.6 * k, .6 * k, 8.4 * k, 8.4 * k), fill=(255, 255, 255, 255))
    d.ellipse((2 * k, 2 * k, 7 * k, 7 * k), fill=(255, 255, 255, 0))
    d.line((4.5 * k, 4.6 * k, 4.5 * k, 2.6 * k), fill=(255, 255, 255, 255), width=int(1.05 * k))
    d.line((4.2 * k, 4.6 * k, 6.2 * k, 5.4 * k), fill=(255, 255, 255, 255), width=int(1.05 * k))
    small = Image.new("RGBA", (9 * FINE, 9 * FINE), (255, 255, 255, 255))
    small.putalpha(image.getchannel("A").resize(small.size, Image.LANCZOS))
    return small


def ink(letters):
    """The letters of the windows without their dark edge, which is for dark plates: on the white cloud dark ones stand alone."""
    red, *_, alpha = letters.split()
    white = ImageChops.multiply(alpha, red.point([max(0, round((value - 7) * 255 / 248)) for value in range(256)]))
    # What was the edge is still there, though nobody sees it: the game measures the letters, and the table of the windows is right.
    trace = alpha.point([0] + [1] * 255)
    out = Image.new("RGBA", letters.size, (255, 255, 255, 255))
    out.putalpha(ImageChops.lighter(white, trace))
    return out


def build(g):
    import lowisko_windows as windows

    steps = {chr(0xE000 + bit): 1 << bit for bit in range(9)} | {chr(0xE010 + bit): -(1 << bit) for bit in range(9)}
    steps |= {chr(0xE020 + quarter): quarter / 4 for quarter in range(1, 4)}
    providers = [{"type": "space", "advances": steps}]
    folder = ("textures", "font", FOLDER)
    whole = cloud()
    half, floor = WIDE // 2, HIGH // 2
    for i in range(4):
        right, low = i % 2, i // 2
        left = right * (half - OVER)
        part = whole.crop((left * FINE, low * floor * FINE, (left + half + OVER) * FINE, (low + 1) * floor * FINE))
        # A corner that nobody sees keeps the game from cutting it: every picture is as wide as its paper.
        for y in (0, part.height - 1):
            if part.getpixel((part.width - 1, y))[3] == 0:
                part.putpixel((part.width - 1, y), (255, 255, 255, 1))
        g.save(part, *folder, f"chmura_{i}.png")
        # The game takes no picture that stands higher than it is: so the upper half stands on the line and the lower one hangs from it.
        providers.append({"type": "bitmap", "file": f"mchosting:font/{FOLDER}/chmura_{i}.png", "height": floor, "ascent": floor * (1 - low),
                          "chars": [chr(0xE100 + i)]})
    g.save(clock(), *folder, "zegar.png")
    providers.append({"type": "bitmap", "file": f"mchosting:font/{FOLDER}/zegar.png", "height": 9, "ascent": 8, "chars": ["\ue110"]})
    g.write_json({"providers": providers}, "font", FOLDER + ".json")
    for size, (_, air, high) in windows.SIZES.items():
        rows = [windows.LETTERS[i:i + 16].ljust(16, "\0") for i in range(0, len(windows.LETTERS), 16)]
        with Image.open(os.path.join(g.NS, "textures", "font", windows.FONT, f"litery_{size}.png")) as letters:
            g.save(ink(letters.convert("RGBA")), *folder, f"litery_{size}.png")
        g.write_json({"providers": [{"type": "space", "advances": steps},
                                    {"type": "bitmap", "file": f"mchosting:font/{FOLDER}/litery_{size}.png", "height": high,
                                     "ascent": min(high, 7 + air), "chars": rows}]}, "font", FOLDER, f"{size}.json")
    print("the cloud of the animals")


if __name__ == "__main__":
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import generator

    build(generator)
