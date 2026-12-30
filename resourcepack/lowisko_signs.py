"""Wielkie Łowisko: the round signs that float over the counters of the sellers and the arrows on the market of a settlement
(Java: lowisko/Signs.java). They share the colours of the houses: lowisko_home.py makes the files.
"""
import math

WOOD, DARK, BARK = "#8a5a32", "#5d3a1f", "#74492a"
GOLD, RIM = "#ffd36b", "#c9872e"
INK = {"b": "#ff9a3c", "B": "#e8742c", "w": "#fff6dc", "k": "#2b2140", "o": "#c98a4b", "d": "#7a4b26", "s": "#dff4ff", "r": "#e8412c",
       "y": "#ffd36b", "Y": "#ffe08a*12", "g": "#9fb4c4", "p": "#8a6fd6", "f": "#fffdf4", "m": "#6b4424", "c": "#5fd0c0", "a": "#d9e6f0"}

FISH = ("....bbbbb.....",
        "..bbbbbbbb..bb",
        ".bwwbbBbbbb.bb",
        ".bwkbbbBbbbbb.",
        "bbbbbbbBbbbb..",
        ".bbbbbbBbbbbb.",
        "..bbbbBbbbb.bb",
        "..bbbbbbbb..bb",
        "....bbbbb.....")
ROD = ("..........wwss",
       ".........oo..s",
       "........oo...s",
       ".......oo....s",
       "......oo.....s",
       ".....oo......s",
       "....oo.......s",
       "...gg.......rr",
       "..ggg.......ww",
       ".dd...........",
       "dd............")
BOAT = (".....m........",
        ".....mff......",
        "..f..mffff....",
        ".ff..mfffff...",
        "fff..mffffff..",
        ".....mfffffff.",
        ".....m........",
        "oooooooooooooo",
        ".dooooooooood.",
        "..dddddddddd..",
        ".ss..sss..sss.")
BOOK = ("..fff...fff..",
        ".fffff.fffff.",
        "pfgggfdfgggfp",
        "pfffffdfffffp",
        "pfgggfdfgggfp",
        "pfffffdfffffp",
        "pfgggfdfggffp",
        "pfffffdfffffp",
        "ppppppdpppppp")
HOUSE = (".....r.....",
         "....rrr....",
         "...rrrrr...",
         "..rrrrrrr..",
         ".rrrrrrrrr.",
         "rrrrrrrrrrr",
         ".wwwwwwwww.",
         ".wYYwwdddw.",
         ".wYYwwdddw.",
         ".wwwwwdddw.")
ANCHOR = ("....aaa....",
          "....a.a....",
          "....aaa....",
          "..aaaaaaa..",
          ".....a.....",
          ".....a.....",
          "a....a....a",
          "aa...a...aa",
          "a....a....a",
          ".aa..a..aa.",
          "..aaaaaaa..",
          "....aaa....")
MUG = (".ffffff...",
       "ffffffff..",
       "fyyyyyyfoo",
       ".ywyywyy.o",
       ".ywyywyy.o",
       ".ywyywyy.o",
       ".ywyywyyoo",
       ".yyyyyyy..",
       ".ddddddd..")
CHEST = (".oooooooooo.",
         "oooooooooooo",
         "oooooooooooo",
         "yyyyyyyyyyyy",
         "ooooywwyoooo",
         "ooooykkyoooo",
         "ooooyyyyoooo",
         "oooooooooooo",
         "yyyyyyyyyyyy",
         "dddddddddddd")

# What floats over whom; the field behind each has a colour of its own, so that one knows them from far away.
SIGNS = {"ryby": (FISH, "#1f6fa8"), "wedki": (ROD, "#1f8a5b"), "lodki": (BOAT, "#3b8fd0"), "album": (BOOK, "#4b3a8f"),
         "domy": (HOUSE, "#2f8f86"), "zaloga": (ANCHOR, "#23466e"), "tawerna": (MUG, "#8f3b2c"), "skarby": (CHEST, "#5b3a7a")}


def sign(rows, field):
    """A round board with a golden rim and a small picture on both sides, the right way round on each."""
    c = {}
    for x in range(-11, 11):
        for y in range(-11, 11):
            away = math.hypot(x + .5, y + .5)
            if away < 9.4:
                c[x, y, -1] = c[x, y, 0] = field
            elif away < 11.1:
                for z in (-2, -1, 0, 1):
                    c[x, y, z] = RIM if away > 10.4 and z in (-2, 1) else GOLD
    wide, high = max(map(len, rows)), len(rows)
    for j, row in enumerate(rows):
        for i, letter in enumerate(row):
            if letter in INK:
                y = high // 2 - 1 - j
                c[i - wide // 2, y, 1] = INK[letter]
                c[wide - 1 - i - wide // 2, y, -2] = INK[letter]
    return c


def arrow():
    """A board that points to the left when its front is seen, with a nail at its end."""
    c = {}
    for x in range(-23, 23):
        for y in range(-4, 4):
            if x + 23 >= abs(y + .5) * 1.6 - .8 and not (x > 20 and y in (-4, 3)):
                edge = y in (-4, 3) or x + 23 < abs(y + .5) * 1.6 + 1.2 or x == 22
                for z in (-1, 0):
                    c[x, y, z] = DARK if edge else BARK if (x * 5 + y // 2 * 7) % 23 == 0 else WOOD
    return c


def post():
    """What the arrows are nailed to: a mast on a stone, with a lantern on its top."""
    c = {}
    for x in range(-4, 4):
        for z in range(-4, 4):
            for y in range(-24, -21):
                if abs(x + .5) + abs(z + .5) < 7 - (y == -22):
                    c[x, y, z] = "#8f949c" if (x + z + y) % 5 else "#7d828b"
    for x in range(-2, 2):
        for z in range(-2, 2):
            for y in range(-21, 15):
                c[x, y, z] = DARK if (y + x * 2 + z) % 9 == 0 else WOOD
    for x in range(-3, 3):
        for z in range(-3, 3):
            c[x, 15, z] = c[x, 21, z] = DARK
            for y in range(16, 21):
                c[x, y, z] = BARK if abs(x + .5) > 2 and abs(z + .5) > 2 else "#ffe08a*15"
    for x in (-1, 0):
        for z in (-1, 0):
            c[x, 22, z] = c[x, 23, z] = GOLD
    return c


def shapes():
    """The cubes of all of them by the name of their file."""
    return {f"szyld_{name}": sign(*look) for name, look in SIGNS.items()} | {"drogowskaz_deska": arrow(), "drogowskaz_slup": post()}
