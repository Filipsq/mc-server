"""Draws boards the way the game does, from the real font file and real lines of the plugins: text files with
the title in the first line and one MiniMessage line per row (SidebarPanel output). Letters missing from the
panel font are drawn as a plain stand-in.

    python3 resourcepack/sidebar_preview.py out.png scale board.txt [board.txt ...]
"""
import json
import os
import re
import sys

from PIL import Image, ImageDraw, ImageFont

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "pack", "assets", "mchosting")
STAND_IN = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 32)


def load():
    glyphs, steps = {}, {}
    for provider in json.load(open(os.path.join(ASSETS, "font", "panel.json"), encoding="utf-8"))["providers"]:
        if provider["type"] == "space":
            steps.update(provider["advances"])
        elif provider["type"] == "bitmap":
            path = provider["file"].split(":")[1]
            sheet = Image.open(os.path.join(ASSETS, "textures", path)).convert("RGBA")
            rows = provider["chars"]
            w, h = sheet.width // len(rows[0]), sheet.height // len(rows)
            assert w <= 256 and h <= 256, path
            for y, row in enumerate(rows):
                for x, char in enumerate(row):
                    if char != "\0":
                        glyphs[char] = (sheet, (x * w, y * h, x * w + w, y * h + h), provider["height"] / h,
                                        provider["ascent"])
    return glyphs, steps


GLYPHS, STEPS = load()
CACHE = {}


def glyph(char):
    if char not in CACHE:
        if char in GLYPHS:
            sheet, box, scale, ascent = GLYPHS[char]
            picture = sheet.crop(box)
            right = max((x + 1 for x in range(picture.width)
                         if picture.crop((x, 0, x + 1, picture.height)).getchannel("A").getbbox()), default=0)
            CACHE[char] = picture, scale, ascent, int(.5 + right * scale) + 1
        else:
            picture = Image.new("RGBA", (28, 40))
            ImageDraw.Draw(picture).text((0, 28), char, font=STAND_IN, anchor="ls", fill="white")
            CACHE[char] = picture, .25, 7, 6
    return CACHE[char]


def run(line):
    """(character, colour) pairs of a MiniMessage line; closing tags go back one colour."""
    colors = ["#ffffff"]
    for tag, char in re.findall(r"<([^>]*)>|(.)", line):
        if char:
            yield char, colors[-1]
        elif tag == "/white" and len(colors) > 1:
            colors.pop()
        elif tag == "white" or tag.startswith("#"):
            colors.append("#ffffff" if tag == "white" else tag)


def width(line):
    return sum(STEPS[c] if c in STEPS else glyph(c)[3] for c, _ in run(line))


def draw(image, line, x, y, scale):
    for char, color in run(line):
        if char in STEPS:
            x += STEPS[char]
            continue
        picture, size, ascent, step = glyph(char)
        w, h = round(picture.width * size * scale), round(picture.height * size * scale)
        shown = picture.resize((w, h), Image.NEAREST)
        if color != "#ffffff":
            tint = Image.new("RGB", (w, h), color)
            alpha = shown.getchannel("A")
            shown = Image.merge("RGB", [ch.point([v * t // 255 for v in range(256)]) for ch, t in
                                        zip(shown.convert("RGB").split(), tint.getpixel((0, 0)))]).convert("RGBA")
            shown.putalpha(alpha)
        shown.putalpha(shown.getchannel("A").point(lambda v: v if v > 25 else 0))
        image.alpha_composite(shown, (round(x * scale), round((y + 7 - ascent) * scale)))
        x += step


def board(path, scale):
    title, *rows = open(path, encoding="utf-8").read().splitlines()
    inner = max(140, *(width(row) for row in rows))
    size = (round((inner + 20) * scale), round((len(rows) * 9 + 40) * scale))
    image = Image.new("RGBA", size)
    for y in range(size[1]):  # a plain evening sky behind the board
        t = y / size[1]
        image.paste((round(96 + 50 * t), round(124 + 20 * t), round(168 - 60 * t), 255), (0, y, size[0], y + 1))
    x, y = 10, 32
    shade = Image.new("RGBA", size)
    d = ImageDraw.Draw(shade)
    d.rectangle(((x - 2) * scale, (y - 10) * scale, (x + inner + 2) * scale, (y - 1) * scale - 1), fill=(0, 0, 0, 102))
    d.rectangle(((x - 2) * scale, (y - 1) * scale, (x + inner + 2) * scale, (y + len(rows) * 9) * scale),
                fill=(0, 0, 0, 77))
    image.alpha_composite(shade)
    draw(image, title, x + inner / 2 - width(title) / 2, y - 9, scale)
    for i, row in enumerate(rows):
        draw(image, row, x, y + 9 * i, scale)
    return image


if __name__ == "__main__":
    boards = [board(path, float(sys.argv[2])) for path in sys.argv[3:]]
    out = Image.new("RGBA", (sum(b.width for b in boards), max(b.height for b in boards)), (146, 144, 108, 255))
    left = 0
    for b in boards:
        out.paste(b, (left, 0))
        left += b.width
    out.save(sys.argv[1])
