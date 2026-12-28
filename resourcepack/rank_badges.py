"""The rank badges shown before a nick in chat, above the head and in the Tab list: a small coloured plate with a
picture and the name of the rank. Drawn on the game's own grid (one picture pixel = one GUI pixel), so they are as
sharp as the game's letters at every GUI scale. tab_art.py puts them in the font mchosting:tab.

    python3 resourcepack/rank_badges.py out.png     a sheet to look at
"""
import sys

from PIL import Image

HEIGHT = 8

# Capitals: 5 rows on rows 2-6 of the plate; an accent goes on row 1.
LETTERS = {
    "A": ".##./#..#/####/#..#/#..#",
    "C": ".###/#.../#.../#.../.###",
    "D": "###./#..#/#..#/#..#/###.",
    "E": "####/#.../###./#.../####",
    "G": ".###/#.../#.##/#..#/.###",
    "H": "#..#/#..#/####/#..#/#..#",
    "I": "#/#/#/#/#",
    "J": "..##/...#/...#/#..#/.##.",
    "K": "#..#/#.#./##../#.#./#..#",
    "L": "#.../#.../#.../#.../####",
    "Ł": ".#../.#../.##./##../.###",
    "M": "#...#/##.##/#.#.#/#...#/#...#",
    "N": "#..#/##.#/#.##/#..#/#..#",
    "O": ".##./#..#/#..#/#..#/.##.",
    "P": "###./#..#/###./#.../#...",
    "R": "###./#..#/###./#.#./#..#",
    "S": ".###/#.../.##./...#/###.",
    "T": "###/.#./.#./.#./.#.",
    "U": "#..#/#..#/#..#/#..#/.##.",
    "W": "#...#/#...#/#.#.#/##.##/#...#",
    "Y": "#.#/#.#/.#./.#./.#.",
    "Z": "####/..#./.#../#.../####",
}
ACCENTED = {"Ś": "S", "Ó": "O", "Ć": "C"}

# Pictures, 6 rows on rows 1-6: # the main colour, o a darker one, + a light one.
ICONS = {
    "korona": "...#.../#..#..#/##.#.##/#######/#+#+#+#/ooooooo",
    "tarcza": "#######/#++###o/#+####o/.####o./.###oo./..#oo..",
    "miecz": ".....++/....++./#..++../.##+.../.##o.../oo.##..",
    "krzyz": "..##../..##../######/######/..oo../..oo..",
    "mlotek": ".#####./#######/oooooo./...o.../...o.../...o...",
    "play": "#...../###.../#####./#####o/###oo./#oo...",
    "gwiazda": "...#.../..+##../#+#####/.#####./.##o##./.o...o.",
    "serce": ".##.##./#+#####/#######/.#####./..###../...o...",
}

# id, label, plate top, plate bottom, picture, its colours (main, dark, light), letters;
# same order as the Rank enum in rangi
BADGES = [
    ("wlasciciel", "WŁAŚCICIEL", "#e8a317", "#a85f06", "korona", ("#ffe98a", "#ffb52e", "#e5383b"), "#ffffff"),
    ("admin", "ADMIN", "#e5484d", "#97212c", "tarcza", ("#ffd9d9", "#f2a3a3", "#ffffff"), "#ffffff"),
    ("moderator", "MODERATOR", "#4c7dff", "#2743a8", "miecz", ("#ffd36b", "#c98a2c", "#eaf2ff"), "#ffffff"),
    ("opiekun", "OPIEKUN", "#35b45a", "#17713a", "krzyz", ("#ffffff", "#c9f5d3", "#ffffff"), "#ffffff"),
    ("architekt", "ARCHITEKT", "#f07f2a", "#a5460f", "mlotek", ("#f1f1f5", "#6b3a1c", "#ffffff"), "#ffffff"),
    ("tworca", "TWÓRCA", "#e04fa8", "#8f2272", "play", ("#ffffff", "#ffc7ea", "#ffffff"), "#ffffff"),
    ("og", "OG", "#8a4df2", "#43179a", "gwiazda", ("#ffd84a", "#e39a1b", "#fff6c2"), "#ffe27a"),
    ("przyjaciel", "PRZYJACIEL", "#2fb3d9", "#14698f", "serce", ("#ff7d95", "#d94b69", "#ffe3e8"), "#ffffff"),
]


def rgb(value):
    return tuple(int(value[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def grid(shape):
    return [(x, y, mark) for y, row in enumerate(shape.split("/")) for x, mark in enumerate(row) if mark != "."]


def width_of(shape):
    return len(shape.split("/")[0])


def text_pixels(label):
    """The lit pixels of a word on the plate's rows, and how wide it is."""
    lit, x = [], 0
    for letter in label:
        shape = LETTERS[ACCENTED.get(letter, letter)]
        lit += [(x + dx, 2 + dy) for dx, dy, _ in grid(shape)]
        if letter in ACCENTED:
            lit.append((x + 2, 1))
        x += width_of(shape) + 1
    return lit, x - 1


def badge(label, top, bottom, icon, colours, letters):
    top, bottom = rgb(top), rgb(bottom)
    dark = mix(bottom, (0, 0, 0), 0.45)
    lit, text_width = text_pixels(label)
    icon_width = width_of(ICONS[icon])
    text_x = 2 + icon_width + 3
    width = text_x + text_width + 2
    image = Image.new("RGBA", (width, HEIGHT), (0, 0, 0, 0))
    for y in range(HEIGHT):
        for x in range(width):
            if x in (0, width - 1) and y in (0, HEIGHT - 1):
                continue
            colour = mix(top, bottom, y / (HEIGHT - 1))
            if y == 0:
                colour = mix(top, (255, 255, 255), 0.35)
            elif x < text_x - 2:  # the picture stands on a darker field
                colour = mix(colour, (0, 0, 0), 0.32)
            if y == HEIGHT - 1:
                colour = dark
            image.putpixel((x, y), colour)
    # A shadow under the letters keeps them readable on the light plates.
    for x, y in lit:
        if y + 1 < HEIGHT - 1 and (x, y + 1) not in lit:
            image.putpixel((text_x + x, y + 1), mix(bottom, (0, 0, 0), 0.12))
    for x, y in lit:
        image.putpixel((text_x + x, y), rgb(letters))
    paint = dict(zip("#o+", map(rgb, colours)))
    for x, y, mark in grid(ICONS[icon]):
        image.putpixel((2 + x, 1 + y), paint[mark])
    return image


def sheet():
    """All badges one under another; the game reads each width from the last pixel that is not empty."""
    images = [badge(*entry[1:]) for entry in BADGES]
    result = Image.new("RGBA", (max(image.width for image in images), HEIGHT * len(images)), (0, 0, 0, 0))
    for i, image in enumerate(images):
        result.paste(image, (0, i * HEIGHT))
    return result


if __name__ == "__main__":
    picture = sheet()
    picture.resize((picture.width * 10, picture.height * 10), Image.NEAREST).save(sys.argv[1])
