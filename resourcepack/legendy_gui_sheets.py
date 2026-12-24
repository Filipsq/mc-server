"""Fonts of pictures that are laid over the painted windows: names, numbers, signs and buttons (Java: Pictures).

A font is a list of sheets ``(name, box, painters, tops)``. Every painter draws one picture on an empty window, of which
``box`` (left, top, width, height in GUI pixels) is cut out; so a picture is drawn right where it will lie. The pictures of
a sheet stand one under another in a file ``textures/font/<font>/<name>.png``, side by side where one column would get too
high. A sheet that is needed at more heights gets all its characters again for each of ``tops``.

The characters are given out from the first one on, sheet after sheet, height after height, picture after picture; the
Java side counts them in the same order. A picture wider than PART has a character for each part.
"""
from PIL import Image

import legendy_gui as G

PART = 64                               # GUI pixels of one part of a wide picture (LegendStyle.PART)
HIGHEST = 8192                          # pixels of a file


def s(v):
    return round(v * G.SCALE)


def parts(width):
    return -(-width // PART)


def cell(painter, box):
    """One picture: what the painter draws on an empty window, cut out."""
    left, top, width, height = box
    image = Image.new("RGBA", (s(G.W), s(G.H)), (0, 0, 0, 0))
    painter(image)
    picture = image.crop((s(left), s(top), s(left + width), s(top + height)))
    # The game measures a character by its last column that is not empty, each part of a wide one by itself.
    for end in [*range(s(PART), picture.width, s(PART)), picture.width]:
        if picture.crop((end - 1, 0, end, picture.height)).getchannel("A").getextrema()[1] == 0:
            picture.putpixel((end - 1, 0), (0, 0, 0, 1))
    return picture


def font(name, first, sheets, save):
    """Draws every sheet with ``save(image, *path)``; returns the providers of the font."""
    code, providers = first, []
    for sheet, box, painters, tops in sheets:
        _, _, width, height = box
        n, wide, high = parts(width), width, s(height)
        if n > 1:
            wide = n * PART
        columns = -(-len(painters) * high // HIGHEST)
        rows = -(-len(painters) // columns)
        image = Image.new("RGBA", (s(wide) * columns, high * rows), (0, 0, 0, 0))
        for k, painter in enumerate(painters):
            image.paste(cell(painter, box), (k % columns * s(wide), k // columns * high))
        save(image, "textures", "font", name, sheet + ".png")
        for top in tops:
            chars = [chr(code + k) for k in range(n * len(painters))]
            code += len(chars)
            chars += ["\0"] * (n * columns * rows - len(chars))         # the game skips these
            line = n * columns
            providers.append({"type": "bitmap", "file": f"mchosting:font/{name}/{sheet}.png", "height": height,
                              "ascent": 13 - top, "chars": ["".join(chars[k:k + line]) for k in range(0, len(chars), line)]})
    assert code <= 0xF800, hex(code)
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    return providers
