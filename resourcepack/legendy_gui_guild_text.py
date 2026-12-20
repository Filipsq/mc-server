"""Live text inside the painted guild windows (font ``mchosting:legendy_guild/<size><y>``).

A chest title is one line of text, so values that change (guild name, balance, nicks, chronicle rows)
are written with fonts whose glyphs sit lower: font ``legendy_guild/m42`` draws the medium size with
the top of its cells at y=42 of the window. All fonts share three glyph sheets (``s``, ``m``, ``l``).

The advance of every character is written to ``legendy/src/main/resources/legendy_guild_font.txt``,
which the plugin reads to centre and right-align text (``GuildCanvas``). That file is the source of
truth: when it exists, glyphs are fitted to its widths, so a pack built on another system (other
fonts) still matches the plugin.
"""
import json
import os

from PIL import Image, ImageDraw, ImageFont

SIZES = {  # cell height in GUI pixels, font size in GUI pixels, baseline in GUI pixels from the cell top
    "s": (7, 5.4, 5.5),
    "m": (9, 6.6, 7.0),
    "l": (11, 8.4, 8.6),
}
Y_MAX = 136
SQUEEZE = {"s": 0.8, "m": 0.84, "l": 0.88}   # narrower than DejaVu Bold: more text in small panels
CHARS = ("".join(chr(c) for c in range(33, 127))
         + "ąćęłńóśźżĄĆĘŁŃÓŚŹŻ" + "•✓✗★…–—·→←×↑▸")
SPACES = {"s": {" ": 2, "\u202F": 1}, "m": {" ": 3, "\u202F": 2}, "l": {" ": 4, "\u202F": 2}}
COLUMNS = 16
WIDTHS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "legendy", "src", "main",
                      "resources", "legendy_guild_font.txt")
FONT_FILES = ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", "/usr/share/fonts/dejavu/DejaVuSans-Bold.ttf")


def _font_file(g):
    for path in FONT_FILES:
        if os.path.exists(path):
            return path
    return g._g.FONT_BOLD if g._g is not None else g._find_font()


def _saved_widths():
    widths = {}
    if os.path.exists(WIDTHS):
        with open(WIDTHS, encoding="utf-8") as f:
            for line in f:
                parts = line.split()
                if len(parts) == 3 and not line.startswith("#"):
                    widths[(parts[0], chr(int(parts[1])))] = int(parts[2])
    return widths


def _advance(ink):
    """Minecraft: advance = (int)(0.5 + ink * scale) + 1, scale 0.5 for our 2x sheets."""
    return int(0.5 + ink * 0.5) + 1


def _ink(cell):
    alpha = cell.getchannel("A")
    for x in range(cell.width - 1, -1, -1):
        if any(alpha.getpixel((x, y)) for y in range(cell.height)):
            return x + 1
    return 0


def glyph_cell(g, size, ch, target=None):
    """One character at 2x: white with a dark 1px shadow, alpha cleaned; fitted to ``target`` advance."""
    height, pt, base = SIZES[size]
    f = ImageFont.truetype(_font_file(g), round(pt * 2))
    cell_h = height * 2
    box = f.getbbox(ch, anchor="ls")
    w = max(1, box[2] - min(0, box[0])) + 1
    cell = Image.new("RGBA", (w + 2, cell_h), (0, 0, 0, 0))
    d = ImageDraw.Draw(cell)
    x = -min(0, box[0])
    d.text((x, base * 2 + 1), ch, font=f, anchor="ls", fill=(24, 20, 34, 235))
    d.text((x, base * 2), ch, font=f, anchor="ls", fill=(255, 255, 255, 255))
    cell = cell.resize((max(1, round(cell.width * SQUEEZE[size])), cell_h), Image.LANCZOS)
    px = cell.load()
    for yy in range(cell.height):
        for xx in range(cell.width):
            r, gg, b, a = px[xx, yy]
            if a < 56:
                px[xx, yy] = (0, 0, 0, 0)
    ink = _ink(cell)
    cell = cell.crop((0, 0, max(ink, 1), cell_h))
    if target is not None and _advance(cell.width) != target:
        want = max(1, 2 * (target - 1))      # ink width (2x) that gives the target advance
        if cell.width > want:
            cell = cell.resize((want, cell_h), Image.LANCZOS)
        else:
            grown = Image.new("RGBA", (want, cell_h), (0, 0, 0, 0))
            grown.alpha_composite(cell)
            cell = grown
        # The last column must not be fully clear, or the game measures a narrower glyph.
        r, gg, b, a = cell.getpixel((want - 1, cell_h - 1))
        cell.putpixel((want - 1, cell_h - 1), (r, gg, b, max(a, 1)))
    return cell


def sheet(g, size, saved):
    cells = [glyph_cell(g, size, ch, saved.get((size, ch))) for ch in CHARS]
    cell_w = max(c.width for c in cells) + 1
    rows = (len(CHARS) + COLUMNS - 1) // COLUMNS
    height = SIZES[size][0] * 2
    image = Image.new("RGBA", (cell_w * COLUMNS, height * rows), (0, 0, 0, 0))
    widths = {}
    for i, (ch, cell) in enumerate(zip(CHARS, cells)):
        image.alpha_composite(cell, ((i % COLUMNS) * cell_w, (i // COLUMNS) * height))
        widths[ch] = _advance(_ink(cell))
    chars = []
    for r in range(rows):
        row = CHARS[r * COLUMNS:(r + 1) * COLUMNS]
        chars.append(row + "\u0000" * (COLUMNS - len(row)))
    return image, chars, widths


def build(g):
    """Writes the sheets, one font per size and top y, and the widths file."""
    saved = _saved_widths()
    all_widths = {}
    for size, (height, _, _) in SIZES.items():
        image, chars, widths = sheet(g, size, saved)
        g._save(image, "textures", "font", "legendy_guild", f"text_{size}.png")
        for ch, adv in SPACES[size].items():
            widths[ch] = adv
        all_widths[size] = widths
        top_max = Y_MAX if size != "l" else 60
        for y in range(13 - height, top_max + 1):
            g._json({"providers": [
                {"type": "space", "advances": SPACES[size]},
                {"type": "bitmap", "file": f"mchosting:font/legendy_guild/text_{size}.png",
                 "height": height, "ascent": 13 - y, "chars": chars},
            ]}, "font", "legendy_guild", f"{size}{y}.json")
    os.makedirs(os.path.dirname(WIDTHS), exist_ok=True)
    with open(WIDTHS, "w", encoding="utf-8") as f:
        f.write("# size codepoint advance (written by resourcepack/legendy_gui_guild_text.py)\n")
        for size in SIZES:
            for ch in sorted(all_widths[size]):
                f.write(f"{size} {ord(ch)} {all_widths[size][ch]}\n")
    return all_widths


def render(g, image, size, x, y, value, color):
    """Preview: draws ``value`` like the game would (top-left GUI pixel x, y) onto a 2x window image."""
    saved = _saved_widths()
    pen = x
    tint = g.rgb(color) if isinstance(color, str) else color
    for ch in value:
        if ch in SPACES[size]:
            pen += SPACES[size][ch]
            continue
        if ch not in CHARS:
            ch = "?"
        cell = glyph_cell(g, size, ch, saved.get((size, ch)))
        colored = Image.new("RGBA", cell.size)
        src, dst = cell.load(), colored.load()
        for yy in range(cell.height):
            for xx in range(cell.width):
                r, gg, b, a = src[xx, yy]
                dst[xx, yy] = (r * tint[0] // 255, gg * tint[1] // 255, b * tint[2] // 255, a)
        image.alpha_composite(colored, (round(pen * 2), round(y * 2)))
        pen += _advance(_ink(cell))
    return pen


def width(size, value):
    saved = _saved_widths()
    return sum(SPACES[size].get(ch, saved.get((size, ch if ch in CHARS else "?"), 0)) for ch in value)
