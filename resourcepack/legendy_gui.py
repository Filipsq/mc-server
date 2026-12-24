"""Shared look of the Legends menus (2026-12 rebuild): palette, window frames, components, icons.

Every Legends menu is a 6 row chest whose title draws a full painted window from the font
``mchosting:legendy_gui`` (sixteen tiles of at most 256 pixels, drawn at 4x and shown at a quarter of
the size, so the art stays sharp up to GUI scale 4; Fiq 2026-12-21: at a large HUD the 2x art was blurred). The clickable slots hold items with the
invisible model ``mchosting:legendy/empty`` or with our own icons, so the art under them shows.

Areas own disjoint parts of the font and of the item models, so several people can work at once:

    area    module               characters          item models
    menu    legendy_gui_menu     U+E000 .. U+E3FF    mchosting:legendy/ui/menu/<name>
    team    legendy_gui_squad    U+E400 .. U+E7FF    (and a font of its own, mchosting:legendy_druzyna)
            legendy_gui_weapons                      (windows 8..10, and the font mchosting:legendy_bron)
    guild   legendy_gui_guild    U+E800 .. U+EBFF    mchosting:legendy/ui/guild/<name>
    common  this file            U+EC00 .. U+EFFF    mchosting:legendy/ui/common/<name>
            legendy_gui_bestiary                     (windows 0..9)
            legendy_gui_trials                       (windows 10..13)

Inside its block an area numbers its windows itself: window ``i`` takes the characters
``base + 4*i .. base + 4*i + 3`` (the Java side: ``LegendWindow.title(player, base + 4*i, ...)``).
Glyphs that are not windows (overlays, bars) use the top of the block, counted down from
``base + 0x3FF``.

Build only these files (the full generator does not reproduce the pack 1:1 in the cloud):

    cd resourcepack && python3 -c "import generator, legendy_gui; legendy_gui.build(generator)"
    python3 generator.py --zip-only

Preview every window without the game: ``python3 legendy_gui.py preview <folder>``.
"""
import importlib
import os
import sys

from PIL import Image, ImageDraw, ImageFont

# ---------------------------------------------------------------------------------------------
# Palette. Java mirrors these in LegendStyle; change both together.
BG = "#10182C"         # main background (dark navy)
BG_DEEP = "#0A1020"    # shadows, empty slot wells
PANEL = "#123548"      # teal panels
PANEL_HI = "#1B4A5F"   # raised panel / hover
TURQUOISE = "#20D6C7"  # accent lines, active tab
EMERALD = "#2FBF8F"    # secondary accent
GOLD = "#F6C453"       # antique gold: frames, headings, prices
GOLD_DARK = "#A87A22"
TEXT = "#F1F5FF"       # readable white text
MUTED = "#9AA8C4"      # secondary text
SUCCESS = "#64E99B"
WARNING = "#FFB454"
ERROR = "#FF6464"
LOCKED = "#505A70"
INFO = "#5AA9FF"       # "matching" blue (synergy partner)

SCALE = 4              # textures are drawn 4x and shown at a quarter of the size (sharp up to GUI scale 4)
W, H = 176, 222        # 6 row chest incl. the player inventory, in GUI pixels
AREAS = {"menu": 0xE000, "team": 0xE400, "guild": 0xE800, "common": 0xEC00}

_providers = {}
_g = None


def rgb(value, alpha=255):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def mix(a, b, t):
    a, b = rgb(a) if isinstance(a, str) else a, rgb(b) if isinstance(b, str) else b
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(4))


_FONT_FILE = None


def font(size):
    """Bold UI font at ``size`` GUI pixels (drawn at SCALE)."""
    global _FONT_FILE
    if _FONT_FILE is None:
        _FONT_FILE = _g.FONT_BOLD if _g is not None else _find_font()
    return ImageFont.truetype(_FONT_FILE, size * SCALE)


def _find_font():
    for path in ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
                 "/usr/share/fonts/dejavu/DejaVuSans-Bold.ttf"):
        if os.path.exists(path):
            return path
    raise FileNotFoundError("bold font")


# ---------------------------------------------------------------------------------------------
# Geometry: everything below takes GUI pixels (1x) and scales itself.

def s(v):
    return round(v * SCALE)


def slot_xy(slot):
    """Top-left GUI pixel of a container slot (0..53) of a 6 row chest."""
    return 7 + slot % 9 * 18, 17 + slot // 9 * 18


def slots_box(first, last):
    """GUI pixel box covering the rectangle of slots from ``first`` (top-left) to ``last`` (bottom-right)."""
    x0, y0 = slot_xy(first)
    x1, y1 = slot_xy(last)
    return x0, y0, x1 + 17, y1 + 17


def canvas():
    """A blank window: frame, gold corners and the player's inventory wells. Draw the rest over it."""
    image = Image.new("RGBA", (s(W), s(H)), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((0, 0, s(W) - 1, s(H) - 1), radius=s(4), fill=rgb(BG), outline=rgb(BG_DEEP), width=s(1))
    d.rounded_rectangle((s(1), s(1), s(W - 1) - 1, s(H - 1) - 1), radius=s(3), outline=rgb(TURQUOISE, 150), width=s(1))
    for cx, cy, fx, fy in ((2, 2, 1, 1), (W - 3, 2, -1, 1), (2, H - 3, 1, -1), (W - 3, H - 3, -1, -1)):
        corner(d, cx, cy, fx, fy)
    # Player inventory (rows 7..10) and hotbar, as in a vanilla 6 row chest.
    for i in range(36):
        x = 7 + i % 9 * 18
        y = 139 + i // 9 * 18 + (4 if i >= 27 else 0)
        well(d, x, y)
    return image


def corner(d, x, y, fx, fy):
    gold, dark = rgb(GOLD), rgb(GOLD_DARK)
    for i in range(6):
        d.rectangle((s(x + fx * i), s(y), s(x + fx * i) + SCALE - 1, s(y) + SCALE - 1), fill=gold)
        d.rectangle((s(x), s(y + fy * i), s(x) + SCALE - 1, s(y + fy * i) + SCALE - 1), fill=gold)
    d.rectangle((s(x + fx * 2), s(y + fy * 2), s(x + fx * 2) + SCALE - 1, s(y + fy * 2) + SCALE - 1), fill=dark)


def well(d, x, y, fill=None, outline=None):
    """An 18x18 slot well (where an item can show)."""
    d.rounded_rectangle((s(x), s(y), s(x + 18) - 1, s(y + 18) - 1), radius=s(2),
                        fill=rgb(fill or BG_DEEP), outline=rgb(outline or "#24324F"), width=SCALE)


def panel(d, box, fill=PANEL, outline=TURQUOISE, radius=3, alpha=255):
    x0, y0, x1, y1 = box
    d.rounded_rectangle((s(x0), s(y0), s(x1) - 1, s(y1) - 1), radius=s(radius),
                        fill=rgb(fill, alpha), outline=rgb(outline), width=SCALE)


def steady(y, value, f, anchor):
    """The row ``y`` of a line of small letters, moved by up to two rows so that they keep their dots and accents: at GUI
    scale 3 the game shows three of every four rows (the first and the last one always), and the gap under a dot is one row."""
    if SCALE != 4 or f.size > 25:
        return y
    top = f.getbbox("ı" if value != value.upper() else "I", anchor=anchor)[1]
    return next(row for row in (y, y + 1, y - 1, y + 2) if (row + top - 1) % 4 in (0, 3))


def text(d, xy, value, size=7, color=TEXT, anchor="mm", shadow=True):
    f = font(size)
    x, y = s(xy[0]), steady(s(xy[1]), value, f, anchor)
    if shadow:
        d.text((x + SCALE, y + SCALE), value, font=f, anchor=anchor, fill=rgb(BG_DEEP))
    d.text((x, y), value, font=f, anchor=anchor, fill=rgb(color))


def fit_text(d, box, value, size=7, color=TEXT, min_size=4):
    """Centred text that shrinks until it fits the box (long Polish names)."""
    x0, y0, x1, y1 = box
    while size > min_size and d.textlength(value, font=font(size)) > s(x1 - x0 - 4):
        size -= 0.5
    text(d, ((x0 + x1) / 2, (y0 + y1) / 2), value, size, color)


def header(image, title, subtitle=None, accent=TURQUOISE):
    """Title bar over the title line and row 0 (keep row 0 empty in Java, or use it for buttons)."""
    d = ImageDraw.Draw(image)
    panel(d, (4, 3, W - 4, 16 if subtitle is None else 33), fill=PANEL, outline=accent)
    text(d, (W / 2, 9.5), title, 8, TEXT)
    if subtitle:
        text(d, (W / 2, 24), subtitle, 5.5, MUTED)
    return image


def button(image, first, last, label=None, fill=PANEL, outline=TURQUOISE, icon=None, label_color=TEXT):
    """A painted button over the slot rectangle ``first..last``. ``icon``: RGBA image drawn centred above the label."""
    d = ImageDraw.Draw(image)
    x0, y0, x1, y1 = slots_box(first, last)
    panel(d, (x0, y0, x1 + 1, y1 + 1), fill=fill, outline=outline)
    if icon is not None:
        iw, ih = icon.size
        cy = (y0 + y1) / 2 - (4 if label else 0)
        image.alpha_composite(icon, (round(s((x0 + x1) / 2) - iw / 2), round(s(cy) - ih / 2)))
    if label:
        ly = y1 - 5 if icon is not None else (y0 + y1) / 2
        fit_text(d, (x0, ly - 4, x1, ly + 4), label, 6, label_color)
    return image


def progress(d, box, value, color=TURQUOISE, segments=10):
    """A segmented bar, ``value`` in 0..1 (static art only; live bars use overlay glyphs)."""
    x0, y0, x1, y1 = box
    panel(d, box, fill=BG_DEEP, outline=GOLD_DARK, radius=2)
    width = (x1 - x0 - 3) / segments
    for i in range(segments):
        if (i + 1) / segments <= value + 1e-6:
            d.rectangle((s(x0 + 2 + i * width), s(y0 + 2), s(x0 + 1 + (i + 1) * width) - 1, s(y1 - 2) - 1), fill=rgb(color))


STATE_COLORS = {
    "owned": SUCCESS, "active": SUCCESS, "available": GOLD, "short": WARNING,
    "locked": LOCKED, "max": GOLD, "match": INFO, "loss": ERROR, "selected": TURQUOISE,
}


def frame(state, size=18):
    """A slot-sized RGBA frame image for an item state (used as an item model under/over icons)."""
    image = Image.new("RGBA", (size * 4, size * 4), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    color = rgb(STATE_COLORS[state])
    d.rounded_rectangle((0, 0, size * 4 - 1, size * 4 - 1), radius=8, outline=color, width=5)
    if state in ("active", "owned"):
        d.ellipse((size * 4 - 22, size * 4 - 22, size * 4 - 3, size * 4 - 3), fill=color)
        d.line((size * 4 - 17, size * 4 - 12, size * 4 - 13, size * 4 - 8, size * 4 - 7, size * 4 - 17), fill=rgb(BG), width=3)
    if state == "locked":
        d.rectangle((size * 4 - 20, size * 4 - 16, size * 4 - 5, size * 4 - 4), fill=color)
        d.arc((size * 4 - 18, size * 4 - 26, size * 4 - 7, size * 4 - 10), 180, 360, fill=color, width=3)
    return image


# ---------------------------------------------------------------------------------------------
# Registration: windows (font glyphs) and icons (item models).

TILES = 0x4000          # sixteen tiles of every window: TILES + 4 * (quarter character - 0xE000) + 0..3
PARTS = 0x8000          # further parts of a wide glyph: PARTS + 4 * (character - 0xE000) + 0..3
TILE_W = W // 4         # 44 GUI pixels
TILE_ROWS = (56, 55)    # a quarter of the window is 111 GUI pixels high: 56 + 55
MAX_GLYPH = 256         # the game's glyph sheet: a wider or higher picture shows as a missing character
PART_W = 64             # GUI pixels of one part of a wide glyph (LegendStyle.PART)


def _mark_end(image):
    """The game measures a glyph to its last non-transparent column: keep the last column 'used' (alpha 1)."""
    if image.getchannel("A").crop((image.width - 1, 0, image.width, image.height)).getextrema()[1] == 0:
        image.putpixel((image.width - 1, 0), (0, 0, 0, 1))
    return image


def window(area, index, image):
    """Registers a painted window (from canvas(), drawn at SCALE or, by an older module, at 2x) as window ``index``
    of ``area``. The window keeps its four characters ``base + 4*index + 0..3`` as names of its quarters (88x111 GUI
    pixels); each quarter is drawn by four tiles of 44x56 and 44x55 GUI pixels, because one glyph may not be larger
    than 256 pixels and a quarter at 4x is 352x444. ``LegendStyle.title`` writes the sixteen tiles."""
    scale = image.width // W
    assert image.size == (scale * W, scale * H) and scale in (2, 4), image.size
    first = AREAS[area] + 4 * index
    assert first + 3 < AREAS[area] + 0x400
    for q in range(4):
        for t in range(4):
            x = ((q % 2) * 2 + t % 2) * TILE_W
            y = (q // 2) * (H // 2) + (t // 2) * TILE_ROWS[0]
            height = TILE_ROWS[t // 2]
            name = f"{area}_{index}_{q}_{t}"
            tile = image.crop((x * scale, y * scale, (x + TILE_W) * scale, (y + height) * scale))
            assert max(tile.size) <= MAX_GLYPH, tile.size
            _save(_mark_end(tile), "textures", "font", "legendy_gui", name + ".png")
            _providers.setdefault(area, []).append({
                "type": "bitmap", "file": f"mchosting:font/legendy_gui/{name}.png", "height": height,
                "ascent": 13 - y, "chars": [chr(TILES + 4 * (first + q - 0xE000) + t)]})
    return first


def glyph(area, char, name, image, height, ascent):
    """A free glyph (overlay, bar piece) of ``area`` at code point ``char``. Image drawn at SCALE. A picture wider
    than 256 pixels is cut into parts of PART_W GUI pixels: the first stays at ``char``, the others go to
    ``PARTS + 4 * (char - 0xE000) + 0..3`` (the Java side: ``LegendStyle.wide(char, width)``)."""
    assert AREAS[area] <= char < AREAS[area] + 0x400
    assert image.height <= MAX_GLYPH, (name, image.size)
    scale = image.height / height
    step = round(PART_W * scale)
    pieces = [image] if image.width <= MAX_GLYPH else [
        image.crop((x, 0, min(x + step, image.width), image.height)) for x in range(0, image.width, step)]
    assert len(pieces) <= 5 and step <= MAX_GLYPH, (name, image.size)
    for k, piece in enumerate(pieces):
        file = f"{area}_{name}" + (f"_p{k}" if k else "")
        _save(_mark_end(piece) if len(pieces) > 1 else piece, "textures", "font", "legendy_gui", file + ".png")
        _providers.setdefault(area, []).append({
            "type": "bitmap", "file": f"mchosting:font/legendy_gui/{file}.png",
            "height": height, "ascent": ascent,
            "chars": [chr(char if k == 0 else PARTS + 4 * (char - 0xE000) + k - 1)]})
    return char


def icon(area, name, image, parent="minecraft:item/generated"):
    """Item icon ``mchosting:legendy/ui/<area>/<name>`` from a square RGBA image (16..64 px)."""
    _save(image, "textures", "item", "legendy", "ui", area, name + ".png")
    _json({"parent": parent, "textures": {"layer0": f"mchosting:item/legendy/ui/{area}/{name}"}},
          "models", "item", "legendy", "ui", area, name + ".json")
    _json({"model": {"type": "minecraft:model", "model": f"mchosting:item/legendy/ui/{area}/{name}"}},
          "items", "legendy", "ui", area, name + ".json")
    return f"mchosting:legendy/ui/{area}/{name}"


def _ns():
    return _g.NS if _g is not None else os.path.join(os.path.dirname(__file__), "pack", "assets", "mchosting")


def _save(image, *parts):
    path = os.path.join(_ns(), *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)


def _json(data, *parts):
    import json
    path = os.path.join(_ns(), *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


AREA_MODULES = ("legendy_gui_menu", "legendy_gui_squad", "legendy_gui_weapons", "legendy_gui_guild", "legendy_gui_bestiary",
                "legendy_gui_trials")
LEGACY_2X = ("legendy_gui_guild",)


def _badge(fill, outline):
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((1, 2, 30, 30), radius=6, fill=rgb(BG_DEEP))
    d.rounded_rectangle((1, 1, 30, 28), radius=6, fill=rgb(fill), outline=rgb(outline), width=2)
    return image, d


def nav_icon(kind):
    """Common navigation icons (32x32): back, home, close, previous, next and the pale arrows of a first or last page."""
    if kind == "close":
        image, d = _badge("#5A1E28", ERROR)
        d.line((10, 9, 21, 20), fill=rgb(TEXT), width=4)
        d.line((21, 9, 10, 20), fill=rgb(TEXT), width=4)
        return image
    if kind.endswith("_off"):
        image, d = _badge(BG_DEEP, "#2C4766")
        color = rgb("#3F5878")
    else:
        image, d = _badge(PANEL, GOLD if kind in ("back", "home") else TURQUOISE)
        color = rgb(GOLD if kind == "home" else TEXT)
    if kind == "back":
        # An open door, not an arrow: only pages have arrows (Fiq 2026-12-23: two arrows to the left were confusing).
        d.rectangle((9, 4, 23, 23), fill=rgb(GOLD))
        d.rectangle((11, 6, 21, 23), fill=rgb("#0A1020"))
        d.polygon([(11, 6), (17, 8), (17, 25), (11, 23)], fill=rgb("#C98A3A"))
        d.line((11, 6, 17, 8), fill=rgb("#F3C27A"))
        d.line((17, 8, 17, 25), fill=rgb("#8A5A22"))
        d.rectangle((15, 15, 15, 17), fill=rgb(TEXT))
        d.line((6, 24, 10, 24), fill=rgb(GOLD))
        d.line((18, 24, 25, 24), fill=rgb(GOLD))
        return image
    if kind == "home":
        pts = []
        import math
        for i in range(10):
            r = 10 if i % 2 == 0 else 4.5
            a = -math.pi / 2 + i * math.pi / 5
            pts.append((16 + r * math.cos(a), 15 + r * math.sin(a)))
        d.polygon(pts, fill=color)
        return image
    left = kind.startswith("previous")
    tip, tail = (8, 23) if left else (23, 8)
    d.polygon([(tip, 15), ((tip + tail) / 2, 8), ((tip + tail) / 2, 22)], fill=color)
    d.rectangle((min(tail, (tip + tail) / 2), 12, max(tail, (tip + tail) / 2), 18), fill=color)
    return image


def common():
    for state in STATE_COLORS:
        icon("common", "frame_" + state, frame(state))
    icon("common", "blank", Image.new("RGBA", (16, 16), (0, 0, 0, 0)))
    for kind in ("back", "home", "close", "previous", "next", "previous_off", "next_off"):
        icon("common", kind, nav_icon(kind))


def build(g=None):
    """Writes every area's windows and icons and the font ``mchosting:legendy_gui``."""
    global _g
    _g = g
    _providers.clear()
    common()
    global SCALE
    for name in AREA_MODULES:
        try:
            module = importlib.import_module(name)
        except ModuleNotFoundError as missing:
            if missing.name != name:
                raise
            continue
        # A module that still paints in fixed 2x pixels gets this file's helpers at 2x; its windows and glyphs are
        # registered as they are (the font shows them at the same size).
        normal = SCALE
        SCALE = 2 if name in LEGACY_2X else normal
        try:
            module.build(sys.modules[__name__])
        finally:
            SCALE = normal
    providers = [p for area in AREAS for p in _providers.get(area, [])]
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    _json({"providers": providers}, "font", "legendy_gui.json")


def preview(folder):
    """Writes every registered window as a PNG (at the scale it was painted) into ``folder``."""
    os.makedirs(folder, exist_ok=True)
    global _save
    original = _save
    shots = {}

    def keep(image, *parts):
        original(image, *parts)
        if parts[:3] == ("textures", "font", "legendy_gui"):
            shots[parts[-1]] = image

    _save = keep
    try:
        build(None)
    finally:
        _save = original
    import re
    windows = {}
    for name, image in shots.items():
        m = re.fullmatch(r"(\w+_\d+)_(\d)_(\d)\.png", name)
        if m:
            windows.setdefault(m.group(1), {})[(int(m.group(2)), int(m.group(3)))] = image
    for base, tiles in windows.items():
        if len(tiles) != 16:
            continue
        scale = tiles[(0, 0)].width // TILE_W
        full = Image.new("RGBA", (W * scale, H * scale))
        for (q, t), tile in tiles.items():
            x = ((q % 2) * 2 + t % 2) * TILE_W
            y = (q // 2) * (H // 2) + (t // 2) * TILE_ROWS[0]
            full.paste(tile, (x * scale, y * scale))
        full.save(os.path.join(folder, base + ".png"))


if __name__ == "__main__":
    if len(sys.argv) >= 3 and sys.argv[1] == "preview":
        preview(sys.argv[2])
    else:
        print(__doc__)
