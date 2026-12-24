"""Live letters inside the painted windows of the Legends: names, numbers and sentences that change (font
``mchosting:legendy_litery/<size><top>``, Java: Letters).

A chest title is one line of text, so whatever stands lower in the window needs a font of its own whose letters sit
lower: ``legendy_litery/m42`` draws the medium size with the upper edge of its cells at y = 42 of the window. All heights
of a size share one sheet, but the game keeps a copy of the sheet for every font, so there are only the heights of
HEIGHTS.

The letters are those of the painted words (legendy_gui.text): DejaVu Sans Bold at four times the size with a dark edge
below. The game moves its pen by whole pixels after a picture, which would leave uneven gaps between small letters. So
every font also has characters that move the pen by thirds of a pixel (STEP), and the Java side puts one behind each
letter that needs it. A third is exact at Fiq's GUI scale 3: a letter then looks the same wherever it stands.

How wide the letters are is written to legendy/src/main/resources/legendy_litery.txt, which Letters.java reads.

Until 2026-12-24 the letters were drawn at twice the size and stood on whole pixels. Fiq: "menu gildii text low quality".

Preview: python3 legendy_letters.py <picture.png>
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFont

import legendy_gui as G

FONT = "legendy_litery"
SIZES = {"s": (7, 4.9, 19), "m": (9, 6.2, 26), "l": (11, 7.6, 32)}    # cell height, size of the letters, row of the baseline (at 4x)
STEP, STEPS = 0xE000, 12                    # STEP + STEPS + n moves the pen by n thirds of a pixel
SIGNS = 0xE100                              # small coloured pictures among the letters, in the order of Letters.Sign
CHARS = ("".join(chr(c) for c in range(33, 127)) + "ąćęłńóśźżĄĆĘŁŃÓŚŹŻ" + "•✓✗★…–—−·→←×↑▸„”")
COLUMNS = 16
UNIT = 64                                   # widths in the file are in this part of a pixel
WIDTHS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "legendy", "src", "main", "resources", "legendy_litery.txt")

def _rows(down, *rows):
    """The upper edges of letters that begin ``down`` pixels below the upper edge of these rows of slots."""
    return [17 + 18 * row + down for row in rows]


# The upper edges there are: the title bar, the upper one of two lines in a row of slots, the lower one, the only one
# (GuildCanvas.title, upper, lower, only), the number of invitations in the Duet (17) and long balances in the bars of
# other windows (MenuArt.balance).
HEIGHTS = {
    "s": sorted((7, *_rows(3, 0, 1, 2, 3, 4), *_rows(10, 0, 1, 2, 3, 4), *_rows(6, 1, 2, 3, 5), 17, 9, 23, 116)),
    "m": sorted((6, *_rows(2, 0, 1, 2, 3, 4), *_rows(5, 0, 1, 2, 3, 4, 5), 8)),
    "l": [5, 36],
}


# ---- pictures among the letters ------------------------------------------------------------------------------------------


def _signs():
    import legendy_gui_guild_art as art
    return (art.point, art.crown, art.star, art.tick, art.swords)


# ---- letters -------------------------------------------------------------------------------------------------------------


def _face(size):
    G.font(10)                              # finds the file
    return ImageFont.truetype(G._FONT_FILE, size)


def natural(size, value):
    """How far the pen goes after ``value`` in GUI pixels, not rounded."""
    return _face(2048).getlength(value) / 2048 * SIZES[size][1]


def cell(size, ch):
    """(picture, lead): one letter at 4x, white with a dark edge below; its pen stands ``lead`` pixels right of the edge."""
    height, points, base = SIZES[size]
    face = _face(points * G.SCALE)
    box = face.getbbox(ch, anchor="ls")
    lead = max(0, -box[0]) + (1 if ch == "j" else 0)
    image = Image.new("RGBA", (box[2] + lead + 8, height * G.SCALE), (0, 0, 0, 0))
    # The colour stays clean at the soft edges: the dark letter first, then the white one, each as a mask.
    for step, tone in ((G.SCALE, "#0A1020"), (0, "#FFFFFF")):
        mask = Image.new("L", image.size)
        ImageDraw.Draw(mask).text((lead + step, base + step), ch, font=face, anchor="ls", fill=255)
        layer = Image.new("RGBA", image.size, G.rgb(tone))
        layer.putalpha(mask)
        image.alpha_composite(layer)
    return image.crop((0, 0, max(1, image.getbbox()[2] if image.getbbox() else 1), image.height)), lead


def advance(picture):
    """The pen after a picture, as the game measures it: up to the last column that is not empty."""
    return int(.5 + picture.width / G.SCALE) + 1


def _sign_cell(size, picture):
    """A sign as high as the capital letters with a little more, on their line."""
    height, points, base = SIZES[size]
    high = round(points * G.SCALE * .95)
    picture = picture.crop(picture.getbbox())
    picture = picture.resize((max(1, round(picture.width * high / picture.height)), high), Image.LANCZOS)
    image = Image.new("RGBA", (picture.width + 2, height * G.SCALE), (0, 0, 0, 0))
    top = round(base - points * G.SCALE * .365 - high / 2)
    dark = Image.new("RGBA", picture.size, G.rgb("#0A1020"))
    dark.putalpha(picture.getchannel("A").point(lambda v: v * 200 // 255))
    image.alpha_composite(dark, (1, top + 2))
    image.alpha_composite(picture, (1, top))
    return image.crop((0, 0, image.getbbox()[2], image.height))


def sheet(size):
    """(picture, rows of characters, {character: (natural width, lead, advance)}) of a size."""
    cells, widths = [], {}
    for ch in CHARS:
        picture, lead = cell(size, ch)
        cells.append((ch, picture))
        widths[ch] = natural(size, ch), lead, advance(picture)
    for k, sign in enumerate(_signs()):
        picture = _sign_cell(size, sign())
        cells.append((chr(SIGNS + k), picture))
        widths[chr(SIGNS + k)] = picture.width / G.SCALE + .4, 0, advance(picture)
    wide, high = max(p.width for _, p in cells) + 1, SIZES[size][0] * G.SCALE
    rows = -(-len(cells) // COLUMNS)
    image = Image.new("RGBA", (wide * COLUMNS, high * rows), (0, 0, 0, 0))
    for i, (_, picture) in enumerate(cells):
        image.paste(picture, (i % COLUMNS * wide, i // COLUMNS * high))
    chars = ["".join(ch for ch, _ in cells[r * COLUMNS:(r + 1) * COLUMNS]).ljust(COLUMNS, "\0") for r in range(rows)]
    return image, chars, widths


def build(_=None):
    steps = {chr(STEP + STEPS + n): round(n / 3, 6) for n in range(-STEPS, STEPS + 1)}
    lines = ["# written by resourcepack/legendy_letters.py",
             "# height size upper edges; width size character natural (1/64 pixel) lead (1/4 pixel) advance (pixels)"]
    for size, (height, _, _) in SIZES.items():
        image, chars, widths = sheet(size)
        G._save(image, "textures", "font", FONT, size + ".png")
        lines.append(" ".join(("height", size, *map(str, HEIGHTS[size]))))
        lines.append(f"width {size} 32 {round(natural(size, ' ') * UNIT)} 0 0")
        lines += [f"width {size} {ord(ch)} {round(wide * UNIT)} {lead} {pen}" for ch, (wide, lead, pen) in sorted(widths.items())]
        for top in HEIGHTS[size]:
            G._json({"providers": [
                {"type": "space", "advances": steps},
                {"type": "bitmap", "file": f"mchosting:font/{FONT}/{size}.png", "height": height, "ascent": 13 - top, "chars": chars},
            ]}, "font", FONT, f"{size}{top}.json")
    with open(WIDTHS, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


# ---- preview: a line as the Java side writes it ---------------------------------------------------------------------------

_cells = {}


def place(size, value):
    """[(character, x in thirds of a pixel)] and the width of a line in whole pixels (Letters.place)."""
    x, out = 0., []
    for ch in value:
        if ch != " ":
            _, lead = cell(size, ch)
            out.append((ch, round((x - lead / G.SCALE) * 3)))
        x += natural(size, ch)
    return out, -int(-x // 1)


def draw(image, xy, size, value, color="#F1F5FF", anchor="l"):
    """Writes on a window like the plugin would; xy: the upper edge of the letters' cells."""
    placed, wide = place(size, value)
    left = xy[0] - {"l": 0, "m": wide // 2, "r": wide}[anchor]
    tint = G.rgb(color)
    for ch, third in placed:
        key = size, ch, color
        if key not in _cells:
            picture, _ = cell(size, ch)
            _cells[key] = Image.merge("RGBA", [*(band.point(lambda v, t=t: v * t // 255) for band, t in zip(picture.split()[:3], tint)),
                                              picture.getchannel("A")])
        image.alpha_composite(_cells[key], (max(0, round((left + third / 3) * G.SCALE)), round(xy[1] * G.SCALE)))
    return left + wide


def preview(path):
    image = Image.new("RGBA", (176 * 4, 150 * 4), G.rgb("#17264A"))
    lines = ("Fiqolas • w Legendach", "Zażółć gęślą jaźń, ŻÓŁĆ ŚŃĄĘ", "przekazuje władzę: xX_Mateusz_Xx", "14 100 → 14 600 +6% −15", "3 z 12 online, 0123456789",
             "Il1| „Ustaw cel” ✓ ✗ ★ ▸", "smocza_straz_99 WMwm")
    y = 4
    for size in "sml":
        for value in lines:
            draw(image, (4, y), size, value)
            if size == "s":
                G.text(ImageDraw.Draw(image), (92, y + 3.05), value, 4.9, "#F1F5FF", "lm")
            y += SIZES[size][0] - (1 if size != "s" else 0)
    image.save(path)


if __name__ == "__main__":
    preview(sys.argv[1])
