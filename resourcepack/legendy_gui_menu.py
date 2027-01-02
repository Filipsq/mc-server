"""Legends menus of the area "menu" (2026-12 rebuild): main menu, compass, statistics, hatchery and egg window; the
dungeon map is in legendy_gui_maps.py, the Colosseum stations are in legendy_gui_stations.py, the Masters' Trials in
legendy_gui_trials.py.

Font block U+E000..U+E3FF of ``mchosting:legendy_gui`` (see legendy_gui.py), item icons
``mchosting:legendy/ui/menu/<name>``. The Java side mirrors every number here in ``MenuArt``:
window indices, overlay characters and their widths, and the live digit lines.

Live numbers (balances, progress, chances) are written into the window title with our own bold
digits placed on fixed lines (``LINES``, smaller ones on ``SMALL_LINES``): one strip of characters per line, so
Java can write any number at any x on those lines. Bitmap glyphs take the colour of the text, so
the digits are white here and coloured by Java.

Build only this area (with the common files):

    cd resourcepack && python3 -c "import generator, legendy_gui; legendy_gui.build(generator)"

Previews of every window, with example icons and numbers as the game would show them:

    python3 legendy_gui_menu.py preview <folder>
"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

from voxels import Scene

G = None  # legendy_gui, set by build()

AREA = "menu"
BASE = 0xE000

# Window indices (MenuArt.java).
HOME, COMPASS, STATS = 0, 1, 2
# 3..12: the dungeon map, a window for each region (legendy_gui_maps.py)
EGG, HATCHERY = 14, 15                    # 13 is free, the trials are in legendy_gui_trials.py
RECORDS, DAILY, GALLERY, TRADE = 18, 19, 20, 21   # legendy_gui_stations.py
HATCH_TRAVEL, HATCH_RESULT = 30, 31   # compass: where to go in the hatchery; result of a hatch
# 32: the rainbow egg (legendy_gui_rainbow.py); 33..42: the alchemist and his wares (legendy_gui_alchemist.py)
# 43..46: playing in two (legendy_gui_duo.py); 47: the fallen party (legendy_gui_revival.py)

# Live digit lines: y of the top of the 7 px digits, in GUI pixels from the window top (MenuArt.LINES).
LINES = [9, 23, 41, 59, 77, 95, 113, 45, 63, 81, 99, 16, 6]
LINE_STRIDE = 0x13                    # characters per line (CHARSET has 19)
# Small digits (egg numbers, prices, statistics): y of their top, MenuArt.SMALL_*.
SMALL_LINES = [53, 75, 57, 93, 44, 62, 80, 98, 64, 100, 116, 89]
SMALL_BASE = 0xE100                   # small line k uses SMALL_BASE + LINE_STRIDE * k
CHARSET = "0123456789/%.:+-x\u25c6s"   # \u25c6 = the gem sign
DIGITS_BASE = 0xE300                  # line k uses DIGITS_BASE + LINE_STRIDE * k
# Overlays, counted down from the end of the block (MenuArt): char, file, top y, image size (GUI px).
OVERLAY = {
    "lock": 0xE2FF,           # padlock badge on a main menu tile
    "pip": 0xE2FB,            # one filled segment of the egg guarantee bar
    "pip_gold": 0xE2FA,       # the last (guaranteed) segment
    "here": 0xE2F9,           # "you are here" marker on the compass map
    # Egg window (hatchery rebuild), counted up from the end of the small digits so they never meet the ones above.
    **{f"region{r}": 0xE2DC + r for r in range(10)},   # name of region r in row 0
    "egg_need": 0xE2E6,       # bottom strip: locked, "complete dungeon <number>"
    "egg_short": 0xE2E7,      # bottom strip: "you lack <number> crystals"
    "egg_ready": 0xE2E8,      # bottom strip: unlocked and affordable, "all seven give <number> crystals"
    "egg_full": 0xE1E4,       # bottom strip: the same when the player has them all
    # Readable menus (Fiq 2026-12-23): live states painted over a neutral base, so a button that cannot be used is grey.
    "hatch1": 0xE2E9,         # egg window: "×1" that can be paid
    "hatch4": 0xE2EA,
    "hatch10": 0xE2EB,
    "again": 0xE2EC,          # hatch result: "Otwórz ponownie" that can be paid
}
# Colour of every region (HatcheryInfo.REGION_COLOR, the same table as legendy_eggs.REGION_COLORS).
REGION_COLORS = ["#4CAF50", "#E6B422", "#7FD4FF", "#FF7FA8", "#C0503C", "#FF6A1A", "#8BC34A", "#A46BFF", "#4F8DFF",
                 "#6A4BD8"]

SCALE = 4      # the same as legendy_gui.SCALE
W, H = 176, 222


# ---------------------------------------------------------------------------------------------
# Small helpers on top of legendy_gui (all coordinates in GUI pixels).

def s(v):
    return round(v * SCALE)


def rgb(value, alpha=255):
    return G.rgb(value, alpha) if isinstance(value, str) else (tuple(value[:3]) + (alpha,))


def mix(a, b, t):
    a = rgb(a) if isinstance(a, str) else a
    b = rgb(b) if isinstance(b, str) else b
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def slot_center(slot):
    return 16 + slot % 9 * 18, 26 + slot // 9 * 18


def box_of(first, last, pad=0):
    x0, y0, x1, y1 = G.slots_box(first, last)
    return x0 - pad, y0 - pad, x1 + 1 + pad, y1 + 1 + pad


def gradient(size, top, bottom, horizontal=False):
    w, h = size
    image = Image.new("RGBA", size)
    d = ImageDraw.Draw(image)
    n = w if horizontal else h
    for i in range(n):
        c = mix(top, bottom, i / max(1, n - 1))
        if horizontal:
            d.line((i, 0, i, h), fill=c)
        else:
            d.line((0, i, w, i), fill=c)
    return image


def rounded_mask(size, radius):
    mask = Image.new("L", size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=radius, fill=255)
    return mask


def glow(image, center, radius, color, alpha=90):
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    cx, cy = center
    ImageDraw.Draw(layer).ellipse((s(cx - radius), s(cy - radius), s(cx + radius), s(cy + radius)),
                                  fill=rgb(color, alpha))
    image.alpha_composite(layer.filter(ImageFilter.GaussianBlur(s(radius) / 2.2)))


def plate(image, box, fill="#123548", edge="#20D6C7", radius=3, light=True, deep="#0A1020", alpha=255):
    """A raised panel: soft drop shadow, vertical gradient, coloured rim and a thin top highlight."""
    x0, y0, x1, y1 = box
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((s(x0), s(y0) + SCALE, s(x1) - 1, s(y1) - 1 + SCALE), radius=s(radius), fill=rgb(deep, 200))
    size = (s(x1) - s(x0), s(y1) - s(y0))
    top = mix(fill, "#FFFFFF", 0.10) if light else rgb(fill)
    bottom = mix(fill, "#000000", 0.22)
    grad = gradient(size, top, bottom)
    if alpha < 255:
        grad.putalpha(Image.eval(grad.getchannel("A"), lambda v: v * alpha // 255))
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    layer.paste(grad, (s(x0), s(y0)), rounded_mask(size, s(radius)))
    image.alpha_composite(layer)
    d.rounded_rectangle((s(x0), s(y0), s(x1) - 1, s(y1) - 1), radius=s(radius), outline=rgb(edge), width=SCALE)
    if light:
        d.line((s(x0 + radius), s(y0) + SCALE + 1, s(x1 - radius) - 1, s(y0) + SCALE + 1),
               fill=rgb("#FFFFFF", 50), width=1)


def text(image, xy, value, size=7, color="#F1F5FF", anchor="mm", shadow=True):
    G.text(ImageDraw.Draw(image), xy, value, size, color, anchor, shadow)


def fit(image, box, value, size=7, color="#F1F5FF", min_size=4):
    G.fit_text(ImageDraw.Draw(image), box, value, size, color, min_size)


def text_width(value, size):
    return ImageDraw.Draw(Image.new("RGBA", (1, 1))).textlength(value, font=G.font(size)) / SCALE


def diamond(image, center, r, color="#F6C453"):
    cx, cy = center
    ImageDraw.Draw(image).polygon([(s(cx), s(cy - r)), (s(cx + r), s(cy)), (s(cx), s(cy + r)), (s(cx - r), s(cy))],
                                  fill=rgb(color))


def rule(image, y, x0=8, x1=W - 8, color="#F6C453"):
    """A thin gold divider with a diamond in the middle."""
    d = ImageDraw.Draw(image)
    mid = (x0 + x1) / 2
    for a, b in ((x0, mid - 5), (mid + 5, x1)):
        for i in range(s(b - a)):
            t = i / max(1, s(b - a))
            fade = t if a == x0 else 1 - t
            d.point((s(a) + i, s(y)), fill=rgb(color, int(40 + 180 * fade)))
    diamond(image, (mid, y + .5), 2.2, color)


def shine_frame(image, box, color="#F6C453", radius=4, width=1.0):
    x0, y0, x1, y1 = box
    ImageDraw.Draw(image).rounded_rectangle((s(x0), s(y0), s(x1) - 1, s(y1) - 1), radius=s(radius),
                                            outline=rgb(color), width=max(1, s(width)))


def fit_picture(picture, w, h):
    """Scales a picture (texture pixels) to fit w x h GUI pixels, keeping proportions."""
    pic = picture.crop(picture.getbbox()) if picture.getbbox() else picture
    f = min(s(w) / pic.width, s(h) / pic.height)
    return pic.resize((max(1, round(pic.width * f)), max(1, round(pic.height * f))), Image.LANCZOS)


def put(image, picture, center, w, h, glow_color=None):
    """Draws ``picture`` scaled into a w x h box centred on ``center`` (GUI px)."""
    pic = fit_picture(picture, w, h)
    cx, cy = center
    if glow_color:
        glow(image, (cx, cy), max(w, h) * .55, glow_color, 70)
    image.alpha_composite(pic, (round(s(cx) - pic.width / 2), round(s(cy) - pic.height / 2)))


# ---------------------------------------------------------------------------------------------
# Voxel and pixel pictures (icons in the windows, items and the hotbar compass).

def render(scene, unit=6):
    picture, glowing = scene.render(unit)
    if scene.glow:
        blurred = glowing.filter(ImageFilter.GaussianBlur(unit))
        out = Image.new("RGBA", picture.size, (0, 0, 0, 0))
        out.alpha_composite(blurred)
        out.alpha_composite(picture)
        out.alpha_composite(blurred.point(lambda v: v // 3))
        return out
    return picture


def person(sc, x, y, z, shirt, pants="#2a3a6a", skin="#e8b98f", hair="#5a3a22", helmet=None, cape=None):
    sc.box(x, y, z, 2, 1, 3, pants)
    sc.box(x, y, z + 3, 2, 1, 3, shirt)
    sc.box(x - 1, y, z + 3, 1, 1, 3, skin)
    sc.box(x + 2, y, z + 3, 1, 1, 3, skin)
    sc.box(x, y, z + 6, 2, 2, 2, skin)
    sc.box(x, y, z + 7, 2, 2, 1, helmet or hair)
    if helmet:
        sc.box(x, y + 1, z + 6, 2, 1, 1, helmet)
    if cape:
        sc.box(x, y - 1, z + 2, 2, 1, 4, cape)
    sc.cubes[(x, y + 1, z + 6)] = (42, 42, 48)


def pic_gate():
    """A stone dungeon gate with a glowing portal and two torches."""
    sc = Scene()
    stone, dark = "#8d93a0", "#5d6372"
    sc.box(0, 0, 0, 2, 2, 9, stone, jitter=.25)
    sc.box(7, 0, 0, 2, 2, 9, stone, jitter=.25, seed=3)
    sc.box(0, 0, 9, 9, 2, 2, dark, jitter=.2)
    sc.box(3, 0, 11, 3, 2, 1, "#F6C453")
    for z in range(9):
        for x in range(2, 7):
            sc.box(x, 1, z, 1, 1, 1, "#5f3ad8" if (x + z) % 3 else "#9a7bff", glow=True)
    sc.box(-1, 1, 6, 1, 1, 2, "#7a4a22")
    sc.box(-1, 1, 8, 1, 1, 1, "#ffb43c", glow=True)
    sc.box(9, 1, 6, 1, 1, 2, "#7a4a22")
    sc.box(9, 1, 8, 1, 1, 1, "#ffb43c", glow=True)
    return render(sc)


def pic_egg(shell="#7fe0d8", spots="#1d7f86", size=1.0):
    sc = Scene()
    r = 4.2 * size
    for z in range(int(11 * size)):
        t = (z - 4.5 * size) / (5.8 * size)
        rad = r * math.sqrt(max(0, 1 - t * t)) * (1.0 if z < 5 * size else 0.92 - 0.02 * (z - 5 * size))
        for x in range(-6, 7):
            for y in range(-6, 7):
                if x * x + y * y <= rad * rad:
                    spot = (x * 7 + y * 3 + z * 5) % 11 == 0
                    sc.box(x, y, z, 1, 1, 1, spots if spot else shell)
    return render(sc, 5)


def pic_hero():
    """A little knight with a sword: the helpers."""
    sc = Scene()
    person(sc, 0, 0, 0, "#3f6fd8", "#2b2f45", helmet="#c8ced8", cape="#c0283c")
    sc.box(3, 0, 2, 1, 1, 7, "#e9eef5")
    sc.box(3, 0, 3, 1, 1, 1, "#F6C453")
    sc.box(2, 0, 3, 3, 1, 1, "#A87A22")
    return render(sc)


def pic_anvil():
    sc = Scene()
    sc.box(1, 0, 0, 7, 4, 2, "#4b505c")
    sc.box(3, 1, 2, 3, 2, 2, "#5d6370")
    sc.box(0, 0, 4, 9, 4, 2, "#6c7382")
    sc.box(-2, 1, 5, 2, 2, 1, "#6c7382")
    for i in range(9):
        sc.box(4, 1, 6 + i, 1, 1, 1, "#e9eef5" if i < 7 else "#F6C453")
    sc.box(3, 1, 13, 3, 1, 1, "#A87A22")
    for x, z in ((7, 7), (-1, 8), (8, 10)):
        sc.box(x, 2, z, 1, 1, 1, "#ffd35a", glow=True)
    return render(sc)


def pic_banner(cloth="#b8202e", emblem="#F6C453"):
    sc = Scene()
    sc.box(0, 0, 0, 1, 1, 14, "#6b4423")
    sc.box(-1, 0, 13, 9, 1, 1, "#A87A22")
    for z in range(3, 13):
        w = 7 if z > 4 else (5 if z == 4 else 3)
        sc.box(1 + (7 - w) // 2, 0, z, w, 1, 1, cloth)
    sc.box(3, 0, 8, 3, 1, 3, emblem)
    sc.box(4, 0, 7, 1, 1, 1, emblem)
    return render(sc)


def pic_armor():
    """A breastplate: one of the icons legendy_armor.py made."""
    return Image.open(os.path.join(G._ns(), "textures", "item", "legendy", "zbroja", "ikona", "skeld_chest.png")).convert("RGBA")


def pic_trophy():
    sc = Scene()
    gold, light = "#F6C453", "#ffe58a"
    sc.box(0, 0, 0, 6, 6, 1, "#5a4630")
    sc.box(1, 1, 1, 4, 4, 1, gold)
    sc.box(2, 2, 2, 2, 2, 3, gold)
    sc.box(0, 0, 5, 6, 6, 1, gold)
    sc.box(0, 0, 6, 6, 6, 3, light)
    sc.box(1, 1, 9, 4, 4, 1, gold)
    sc.box(-1, 2, 6, 1, 2, 3, gold)
    sc.box(6, 2, 6, 1, 2, 3, gold)
    return render(sc)


def pic_chart():
    """Three gold columns and a turquoise one: statistics."""
    sc = Scene()
    sc.box(0, 0, 0, 11, 4, 1, "#24324F")
    for i, (h, c) in enumerate(((4, "#2FBF8F"), (7, "#20D6C7"), (5, "#5AA9FF"), (10, "#F6C453"))):
        sc.box(i * 3, 1, 1, 2, 2, h, c)
    return render(sc)


def pic_duo():
    sc = Scene()
    person(sc, 0, 0, 0, "#20b8c7", "#2a3a6a")
    person(sc, 4, 0, 0, "#e0682e", "#3a2a5a", hair="#e8b030")
    return render(sc)


def pic_door():
    """A wooden door in a stone frame: back to the lobby."""
    sc = Scene()
    sc.box(0, 0, 0, 1, 2, 10, "#8d93a0")
    sc.box(7, 0, 0, 1, 2, 10, "#8d93a0")
    sc.box(0, 0, 10, 8, 2, 1, "#8d93a0")
    sc.box(1, 1, 0, 6, 1, 10, "#8a5a2e")
    for z in (2, 5, 8):
        sc.box(1, 1, z, 6, 1, 1, "#6b4423")
    sc.box(5, 2, 4, 1, 1, 1, "#F6C453")
    return render(sc)


def pic_book(cover="#2a8f6a"):
    sc = Scene()
    sc.box(0, 0, 0, 8, 10, 1, cover)
    sc.box(0, 0, 1, 8, 10, 1, "#f3ead2")
    sc.box(0, 0, 2, 8, 10, 1, cover)
    sc.box(0, 4, 3, 8, 2, 1, "#F6C453")
    return render(sc)


def pic_gem(color="#20D6C7"):
    """A cut gem: crystals, the currency."""
    image = Image.new("RGBA", (48, 48), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    top, mid = (24, 4), 18
    d.polygon([(8, mid), (16, 8), (32, 8), (40, mid), (24, 44)], fill=rgb(color))
    d.polygon([(8, mid), (40, mid), (24, 44)], fill=mix(color, "#000000", .25))
    d.polygon([(16, 8), (24, mid), (32, 8)], fill=mix(color, "#FFFFFF", .45))
    d.polygon([(8, mid), (16, 8), (24, mid)], fill=mix(color, "#FFFFFF", .2))
    d.line((14, 22, 22, 36), fill=(255, 255, 255, 160), width=2)
    return image


def pic_swords():
    """Two crossed swords: the trials."""
    image = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    for flip in (1, -1):
        def p(x, y):
            return (32 + flip * (x - 32), y)
        d.line([p(12, 52), p(50, 12)], fill=(226, 234, 245, 255), width=6)
        d.line([p(14, 50), p(50, 12)], fill=(255, 255, 255, 255), width=2)
        d.line([p(10, 40), p(24, 54)], fill=rgb("#F6C453"), width=5)
        d.line([p(6, 58), p(14, 50)], fill=rgb("#7a4a22"), width=5)
        d.ellipse([p(2, 58)[0] - 3, 56, p(2, 58)[0] + 3, 62], fill=rgb("#F6C453"))
    return image


def pic_compass(size=64):
    """A compass rose in a gold ring (window art and the hotbar item)."""
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    c = size / 2
    r = size / 2 - 2
    d.ellipse((c - r, c - r, c + r, c + r), fill=rgb("#10182C"), outline=rgb("#F6C453"), width=max(2, size // 16))
    d.ellipse((c - r + size / 10, c - r + size / 10, c + r - size / 10, c + r - size / 10),
              outline=rgb("#20D6C7", 160), width=max(1, size // 32))
    for i in range(8):
        a = i * math.pi / 4 - math.pi / 2
        long = r * (0.86 if i % 2 == 0 else 0.55)
        w = r * 0.16
        tip = (c + long * math.cos(a), c + long * math.sin(a))
        l = (c + w * math.cos(a - math.pi / 2), c + w * math.sin(a - math.pi / 2))
        rr = (c + w * math.cos(a + math.pi / 2), c + w * math.sin(a + math.pi / 2))
        color = rgb("#FF6464") if i == 0 else rgb("#F1F5FF") if i % 2 == 0 else rgb("#F6C453")
        d.polygon([tip, l, (c, c)], fill=color)
        d.polygon([tip, rr, (c, c)], fill=mix(color, "#000000", .3))
    d.ellipse((c - size / 16, c - size / 16, c + size / 16, c + size / 16), fill=rgb("#20D6C7"))
    return image


def pic_scroll():
    """A rolled-out map with a red X: the dungeon map."""
    image = Image.new("RGBA", (72, 56), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.rectangle((10, 8, 62, 48), fill=rgb("#e8d3a0"))
    for y in range(8, 48, 4):
        d.line((10, y, 62, y), fill=rgb("#dcc48d"))
    d.ellipse((4, 4, 16, 52), fill=rgb("#c9a86a"))
    d.ellipse((56, 4, 68, 52), fill=rgb("#c9a86a"))
    d.ellipse((7, 4, 13, 52), fill=rgb("#b08a4c"))
    d.line([(18, 40), (26, 32), (34, 36), (42, 24), (48, 20)], fill=rgb("#8a6a3a"), width=2)
    d.line((46, 14, 54, 22), fill=rgb("#d0303a"), width=4)
    d.line((54, 14, 46, 22), fill=rgb("#d0303a"), width=4)
    return image


def pic_colosseum():
    """A small round arena with arches: the header emblem of the main menu."""
    image = Image.new("RGBA", (96, 56), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    sand, shade, dark = rgb("#e6cf9a"), rgb("#c4a46a"), rgb("#7a5a32")
    d.ellipse((4, 30, 92, 54), fill=shade)
    d.rectangle((10, 12, 86, 42), fill=sand)
    d.ellipse((10, 4, 86, 22), fill=rgb("#f3e2b6"))
    d.ellipse((18, 8, 78, 18), fill=dark)
    for row, y in enumerate((16, 28)):
        for i in range(7):
            x = 14 + i * 10.5
            d.rounded_rectangle((x, y, x + 6, y + 9), radius=3, fill=rgb("#3b2a1a") if row else rgb("#4f3a22"))
    for x in (12, 84):
        d.rectangle((x - 2, 0, x, 12), fill=rgb("#6b4423"))
        d.polygon([(x, 0), (x + 10, 3), (x, 6)], fill=rgb("#c0283c"))
    return image


# ---------------------------------------------------------------------------------------------
# Window parts.

def base_window():
    return G.canvas()


def header(image, title, subtitle=None, emblem=None, accent="#20D6C7", pill=None, title_size=9, reserve=0):
    """The title bar over the title line and row 0 (y 3..34). ``pill``: width of a dark counter
    box on the right (live digits go on LINES[0] or LINES[1])."""
    plate(image, (4, 3, W - 4, 35), fill="#123548", edge=accent, radius=4)
    d = ImageDraw.Draw(image)
    d.line((s(6), s(34) - 2, s(W - 6), s(34) - 2), fill=rgb("#F6C453", 200), width=SCALE)
    x = 10
    if emblem is not None:
        glow(image, (24, 19), 13, accent, 60)
        put(image, emblem, (24, 19), 28, 26)
        x = 40
    right = W - 8 - (pill + 4 if pill else 0) - (reserve + 4 if reserve else 0)
    size = title_size
    while size > 6 and text_width(title, size) > right - x:
        size -= .5
    text(image, (x, 13 if subtitle else 19), title, size, "#F1F5FF", anchor="lm")
    if subtitle:
        sub = 5.5
        while sub > 4 and text_width(subtitle, sub) > right - x:
            sub -= .25
        text(image, (x, 26), subtitle, sub, "#9AA8C4", anchor="lm")
    if pill:
        pill_box(image, (W - 8 - pill, 12, W - 8, 27))


def stat_pills(image, pills, width=58):
    """Two stacked counters in the header's right side: (picture, label). Java writes the numbers
    right-aligned at x = W - 11 on LINES[0] (top pill) and LINES[1] (bottom pill)."""
    for i, (picture, label) in enumerate(pills):
        y0 = 6 + i * 14
        x0 = W - 8 - width
        pill_box(image, (x0, y0, W - 8, y0 + 13))
        put(image, picture, (x0 + 7, y0 + 6.5), 9, 9)
        if label:
            text(image, (x0 + 13, y0 + 6.7), label, 4.6, "#9AA8C4", anchor="lm")


def pill_box(image, box, edge="#F6C453"):
    x0, y0, x1, y1 = box
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((s(x0), s(y0), s(x1) - 1, s(y1) - 1), radius=s(5), fill=rgb("#0A1020"),
                        outline=rgb(edge), width=SCALE)


def nav_row(image, back=True, previous=False, home=True, nxt=False, close=True, wide=None):
    """Bottom row buttons painted as small badges (the icons themselves are items in Java)."""
    for slot, on in ((45, back), (47, previous), (49, home), (51, nxt), (53, close)):
        if on:
            G.well(ImageDraw.Draw(image), *G.slot_xy(slot), fill="#0A1020", outline="#2b4a5f")


def content_frame(image, top=35, bottom=125, color="#20D6C7"):
    """A thin frame around rows 1..5 (content area)."""
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((s(5), s(top), s(W - 5) - 1, s(bottom) - 1), radius=s(3), outline=rgb(color, 70), width=1)


def tile(image, first, last, title, picture, accent="#20D6C7", desc=None, fill="#123548", art_h=None, size=6):
    """A main menu tile: raised panel, the picture on a soft light, the name (and a line) under it."""
    x0, y0, x1, y1 = box_of(first, last)
    x0, y0, x1, y1 = x0 + 1, y0 + 1, x1 - 1, y1 - 1
    plate(image, (x0, y0, x1, y1), fill=fill, edge=accent, radius=4)
    w, h = x1 - x0, y1 - y0
    name_y = y1 - (12 if desc else 7)
    art_h = art_h or (name_y - y0 - 8)
    cy = y0 + 3 + art_h / 2
    glow(image, ((x0 + x1) / 2, cy), min(w, art_h) * .45, accent, 55)
    put(image, picture, ((x0 + x1) / 2, cy), w - 10, art_h)
    fit(image, (x0 + 1, name_y - 4, x1 - 1, name_y + 4), title, size, "#F1F5FF")
    if desc:
        fit(image, (x0 + 1, name_y + 3.5, x1 - 1, name_y + 10.5), desc, 4.6, "#9AA8C4", 3.6)


def wide_button(image, first, last, label, picture=None, fill="#123548", edge="#20D6C7", color="#F1F5FF", size=6.5):
    x0, y0, x1, y1 = box_of(first, last)
    x0, y0, x1, y1 = x0 + 1, y0 + 1, x1 - 1, y1 - 1
    plate(image, (x0, y0, x1, y1), fill=fill, edge=edge, radius=4)
    tx = x0 + 3
    if picture is not None:
        put(image, picture, (x0 + 8, (y0 + y1) / 2), 11, 11)
        tx = x0 + 13
    fit(image, (tx, y0, x1 - 2, y1), label, size, color)


# ---------------------------------------------------------------------------------------------
# Digits for live numbers. Fiq 2026-12-23 ("poprawić jakość, czytelność"): the same bold letters as the painted labels
# with a dark edge, instead of a thin pixel font that blurred into the background.

NARROW = ".:"
DIGIT_ADVANCE = {c: 3 if c in NARROW else 6 for c in CHARSET}   # MenuArt.advance
SMALL_ADVANCE = {c: 3 if c in NARROW else 5 for c in CHARSET}   # MenuArt.smallAdvance
DIGIT_CAP, SMALL_CAP = 7, 5.5                                   # height of a digit in GUI pixels
_EDGE = 2                                                       # the dark edge, in texture pixels (half a GUI pixel)


def digit_picture(c, width, cap):
    """The white glyph ``c`` with its dark edge below and to the right, ``width`` GUI pixels wide and ``cap`` high (plus
    the edge). The edge stops at the glyph's width: a wider glyph would push the next one away."""
    out = Image.new("RGBA", (s(width), s(cap) + _EDGE), (0, 0, 0, 0))
    w, h = s(width), s(cap)
    mask = Image.new("L", (w, h), 0)
    if c == "\u25c6":
        big = Image.new("L", (w * 4, h * 4), 0)
        half, mid = w * 2, h * 2
        ImageDraw.Draw(big).polygon([(half, mid - half * 1.15), (w * 4 - 1, mid), (half, mid + half * 1.15), (0, mid)], fill=255)
        mask = big.resize((w, h), Image.LANCZOS)
    else:
        size = 200
        face = ImageFont.truetype(G._FONT_FILE, size)
        cap_px = face.getbbox("0", anchor="ls")[3] - face.getbbox("0", anchor="ls")[1]
        x0, y0, x1, y1 = face.getbbox(c, anchor="ls")
        big = Image.new("L", (x1 - x0, cap_px), 0)
        ImageDraw.Draw(big).text((-x0, face.getbbox("0", anchor="ls")[3] * -1 + cap_px), c, font=face, fill=255, anchor="ls")
        natural = max(1, round(big.width * h / cap_px))
        fitted = big.resize((min(w, natural), h), Image.LANCZOS)
        mask.paste(fitted, ((w - fitted.width) // 2, 0))
    dark = Image.new("RGBA", mask.size, rgb(G.BG_DEEP))
    out.paste(dark, (_EDGE, _EDGE), mask)
    out.paste(dark, (0, _EDGE), mask)
    white = Image.new("RGBA", mask.size, (255, 255, 255, 0))
    white.putalpha(mask)
    out.alpha_composite(white)
    return out


def number_strip(cell, height, cap, advances):
    """One strip of CHARSET in cells of ``cell`` GUI pixels; every glyph is exactly its advance - 1 wide."""
    if G._FONT_FILE is None:
        G.font(5)   # resolves the font file
    image = Image.new("RGBA", (s(cell) * len(CHARSET), s(height)), (0, 0, 0, 0))
    for i, c in enumerate(CHARSET):
        width = advances[c] - 1
        image.paste(digit_picture(c, width, cap), (s(cell * i), 0))
        # The game measures a glyph up to its last non-transparent column: keep it at the glyph width.
        last = s(cell * i + width) - 1
        r, g, b, a = image.getpixel((last, s(height) - 1))
        image.putpixel((last, s(height) - 1), (r, g, b, max(a, 2)))
    return image


def digit_strip():
    return number_strip(6, 8, DIGIT_CAP, DIGIT_ADVANCE)


def small_strip():
    return number_strip(5, 6, SMALL_CAP, SMALL_ADVANCE)


def _write(image, value, x, y, color, align, advances, cap):
    width = sum(advances.get(c, 4) for c in value) - 1
    if align == "right":
        x -= width
    elif align == "center":
        x -= width // 2
    tint = rgb(color)
    for c in value:
        if c != " ":
            glyph = digit_picture(c, advances[c] - 1, cap)
            bands = [band.point(lambda v, t=t: v * t // 255) for band, t in zip(glyph.split(), tint)]
            image.alpha_composite(Image.merge("RGBA", bands), (s(x), s(y)))
        x += advances.get(c, 4)
    return width


def draw_digits(image, value, x, line, color="#F1F5FF", align="left"):
    """Writes ``value`` like Java would (preview only)."""
    return _write(image, value, round(x), LINES[line], color, align, DIGIT_ADVANCE, DIGIT_CAP)


def draw_small(image, value, x, line, color="#F1F5FF", align="center"):
    return _write(image, value, round(x), SMALL_LINES[line], color, align, SMALL_ADVANCE, SMALL_CAP)


# ---------------------------------------------------------------------------------------------
# Windows.

def window_home():
    """The main menu (Fiq 2026-12-23: his picture with the tiles of the armour, the alchemist and the duo; HomeScreen)."""
    import legendy_gui_look as L
    image = L.window()
    L.head(image, "Legendy", "KOLOSEUM", L.crown())
    L.pills(image, [L.crystal(), L.door_sign()], labels=(None, "Lochy"))
    L.tile(image, (9, 20), "Mapa lochów", L.gate(), L.MAP, 6.4, (38, 20), L.forest)
    L.tile(image, (12, 22), "Broń", L.model("bron/ignar", 0, 0, -45), L.WEAPONS, 6, (26, 21), seed=1)
    L.tile(image, (14, 24), "Zbroja", L.helm(), L.ARMOR, 6)
    L.tile(image, (16, 26), "Alchemik", L.flask(), L.ALCHEMY, 5.6, seed=1)
    L.tile(image, (27, 38), "Próby Mistrzów", L.crossed(), L.TRIALS, 5.8, (34, 22), L.spikes)
    L.tile(image, (30, 40), "Pomocnicy", L.model("h45"), L.HELPERS, 5.2)
    L.tile(image, (32, 42), "Wylęgarnia", L.model("egg100", 205), L.EGGS, 5.2, (30, 22.5), seed=1)
    L.tile(image, (34, 44), "Gildia", L.shield(), L.GUILD, 6)
    L.bar(image, (46, 47), "Kompas", pic_compass(128), L.TEAL, 5.2, art=(9.5, 9.5))
    L.bar(image, (48, 49), "Staty", L.chart(), L.STATS, 5.4, art=(11, 11))
    L.bar(image, (50, 51), "Duet", L.pair(L.model("h17", 20), L.model("h16", 25)), L.DUO, 5.4, art=(12.5, 12))
    return image


# ---------------------------------------------------------------------------------------------
# Regions and the five rooms of each (the dungeon map itself is in legendy_gui_maps.py).

REGIONS = ["Zielona Dolina", "Złote Wydmy", "Kraina Lodu", "Koralowa Rafa", "Grzybowy Las",
           "Kuźnia Magmy", "Bambusowy Gaj", "Kryształowe Groty", "Wyspy Burz", "Astralne Ruiny"]
ROOMS = ["Brama", "Krypta", "Labirynt", "Skarbiec", "Cytadela"]
def _ground_texture(size, a, b, seed, block=3):
    rnd = random.Random(seed)
    image = Image.new("RGBA", size, rgb(a))
    d = ImageDraw.Draw(image)
    for y in range(0, size[1], s(block)):
        for x in range(0, size[0], s(block)):
            v = rnd.random()
            if v < .35:
                d.rectangle((x, y, x + s(block) - 1, y + s(block) - 1), fill=mix(a, b, .6 + rnd.random() * .4))
            elif v > .9:
                d.rectangle((x, y, x + s(block) - 1, y + s(block) - 1), fill=mix(a, "#FFFFFF", .12))
    return image


# Props: drawn on the scene image with GUI coordinates (bottom centre at x, y).

# ---------------------------------------------------------------------------------------------
# Item icons (mchosting:legendy/ui/menu/<name>), 32x32.

def icon_node(state):
    """A round sign as large as a slot: a dungeon that is done, next, closed for the partner or locked."""
    import legendy_gui_look as look
    rim, top, low = {"done": ("#A5F7C4", "#35B877", "#156A45"), "next": ("#FFF0AE", "#FFC23C", "#C4720F"),
                     "blocked": ("#FFD9A0", "#F08A2C", "#9A4510"), "locked": ("#8C9BC4", "#45517A", "#232C4C")}[state]
    k = 8
    image = Image.new("RGBA", (64 * k, 64 * k), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)

    def disc(r, fill):
        d.ellipse(((32 - r) * k, (32 - r) * k, (32 + r) * k - 1, (32 + r) * k - 1), fill=fill)

    def shape(points, fill):
        d.polygon([(x * k, y * k) for x, y in points], fill=fill)
    disc(31, rgb("#070D20"))
    disc(29.5, rgb(rim))
    disc(26, rgb(look.mix(low, "#070D20", .45)))
    face = Image.new("L", image.size, 0)
    ImageDraw.Draw(face).ellipse(((32 - 24.5) * k, (32 - 24.5) * k, (32 + 24.5) * k - 1, (32 + 24.5) * k - 1), fill=255)
    image.paste(gradient(image.size, top, low), (0, 0), face)
    light = Image.new("RGBA", image.size, (0, 0, 0, 0))                     # the upper half shines like enamel
    ImageDraw.Draw(light).ellipse((13 * k, 9.5 * k, 51 * k, 33 * k), fill=(255, 255, 255, 58))
    image.alpha_composite(light)
    dark = rgb(look.mix(low, "#070D20", .55))
    if state == "done":
        for dy, color, width in ((2.5, dark, 9), (0, rgb("#FFFFFF"), 8.4)):
            points = [(x * k, (y + dy) * k) for x, y in ((18.5, 32.5), (28.2, 42), (45.5, 22))]
            d.line(points, fill=color, width=round(width * k), joint="curve")
            for x, y in points:
                d.ellipse((x - width * k / 2, y - width * k / 2, x + width * k / 2, y + width * k / 2), fill=color)
    elif state == "next":
        for dy, grow, color in ((2.4, 1.6, dark), (0, 0, rgb("#FFFFFF"))):
            shape([(32 + ((19 if i % 2 == 0 else 8.2) + grow) * math.cos(-math.pi / 2 + i * math.pi / 5),
                    33 + dy + ((19 if i % 2 == 0 else 8.2) + grow) * math.sin(-math.pi / 2 + i * math.pi / 5)) for i in range(10)], color)
    elif state == "blocked":
        for dy, color in ((2.2, dark), (0, rgb("#FFFFFF"))):
            shape(((26.5, 14 + dy), (37.5, 14 + dy), (35, 37 + dy), (29, 37 + dy)), color)
            d.ellipse((27 * k, (40.5 + dy) * k, 37 * k, (50.5 + dy) * k), fill=color)
    else:
        for dy, color in ((2.2, dark), (0, rgb("#DDE6FF"))):
            d.arc((22.5 * k, (12.5 + dy) * k, 41.5 * k, (33 + dy) * k), 180, 360, fill=color, width=round(5 * k))
            for x in (22.5, 36.5):
                d.rectangle((x * k, (22.5 + dy) * k, (x + 5) * k, (30 + dy) * k), fill=color)
            d.rounded_rectangle((17.5 * k, (28 + dy) * k, 46.5 * k, (48.5 + dy) * k), radius=4 * k, fill=color)
        d.ellipse((28.4 * k, 32.4 * k, 35.6 * k, 39.6 * k), fill=dark)
        d.rectangle((30 * k, 37 * k, 34 * k, 44.5 * k), fill=dark)
    return image.convert("RGBa").resize((64, 64), Image.LANCZOS).convert("RGBA")


def icon_egg_locked():
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.ellipse((7, 3, 25, 29), fill=rgb("#3a4256"), outline=rgb("#505A70"), width=2)
    d.rounded_rectangle((11, 16, 21, 25), radius=2, fill=rgb("#9AA8C4"))
    d.arc((12, 10, 20, 21), 180, 360, fill=rgb("#9AA8C4"), width=2)
    return image


def fit_square(picture, size=32):
    pic = picture.crop(picture.getbbox())
    f = min((size - 2) / pic.width, (size - 2) / pic.height)
    pic = pic.resize((max(1, round(pic.width * f)), max(1, round(pic.height * f))), Image.LANCZOS)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.alpha_composite(pic, ((size - pic.width) // 2, (size - pic.height) // 2))
    return out


def icon_compass():
    return pic_compass(32)


def icon_tale():
    """The open book of the wanderer's tales: a crown on one page, words on the other, and it can be played again."""
    k = 8
    big = Image.new("RGBA", (64 * k, 64 * k), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)

    def p(*points):
        return [(x * k, y * k) for x, y in points]
    d.polygon(p((3, 15), (30, 20), (34, 20), (61, 15), (61, 51), (34, 57), (30, 57), (3, 51)), fill=rgb("#24124a"))
    d.polygon(p((4.5, 16.5), (31, 21.5), (33, 21.5), (59.5, 16.5), (59.5, 49.5), (33, 55), (31, 55), (4.5, 49.5)), fill=rgb("#7a4fd0"))
    for side in (-1, 1):
        def q(*points):
            return [((32 + side * x) * k, y * k) for x, y in points]
        d.polygon(q((0, 18), (6, 12.5), (15, 11), (25, 13), (25, 45), (15, 43.5), (6, 45), (0, 50)), fill=rgb("#c9ab72"))
        d.polygon(q((0, 17), (6, 11.5), (15, 10), (24, 12), (24, 43), (15, 41.5), (6, 43), (0, 48)), fill=rgb("#fbf1d4" if side < 0 else "#f3e4bd"))
        d.polygon(q((0, 17), (4, 13), (4, 44.5), (0, 48)), fill=rgb("#dcc592"))
    d.polygon(p((11, 33), (9.5, 21), (14.5, 25.5), (18.5, 18.5), (22.5, 25.5), (27, 21), (26, 33)), fill=rgb("#8a4d16"))
    d.polygon(p((12.4, 31.6), (11.3, 24), (15, 27.6), (18.5, 21.6), (22, 27.6), (25.4, 24), (24.6, 31.6)), fill=rgb("#ffc83e"))
    d.rectangle((12.4 * k, 34.5 * k, 24.6 * k, 37 * k), fill=rgb("#8a4d16"))
    for y, x in ((19, 53), (24, 51), (29, 53), (34, 47)):
        d.rounded_rectangle((38 * k, y * k, x * k, (y + 2.4) * k), radius=k, fill=rgb("#a78a5c"))
    d.ellipse((38 * k, 36 * k, 64 * k - 1, 62 * k), fill=rgb("#0f3a24"))
    d.ellipse((39.5 * k, 37.5 * k, 62.5 * k, 60.5 * k), fill=rgb("#ffd35a"))
    d.ellipse((41.5 * k, 39.5 * k, 60.5 * k, 58.5 * k), fill=rgb("#1f9a5a"))
    d.polygon(p((47.5, 42.8), (47.5, 55.2), (58, 49)), fill=rgb("#ffffff"))
    return big.convert("RGBa").resize((64, 64), Image.LANCZOS).convert("RGBA")


def icon_sight(player, companion):
    """Whom the player sees (Java: Sight): somebody with a creature at their side, both grey and crossed out when hidden."""
    k = 8
    big = Image.new("RGBA", (64 * k, 64 * k), (0, 0, 0, 0))

    def shape(paint, fill, light, edge):
        """A figure with a dark edge and light from above; ``paint(draw, colour, grow)`` draws it."""
        layer = Image.new("RGBA", big.size, (0, 0, 0, 0))
        paint(ImageDraw.Draw(layer), rgb(edge), 2.4)
        paint(ImageDraw.Draw(layer), rgb(fill), 0)
        shine = Image.new("RGBA", big.size, (0, 0, 0, 0))
        paint(ImageDraw.Draw(shine), rgb(light), -2)
        cut = Image.new("L", big.size, 0)
        ImageDraw.Draw(cut).polygon([(0, 0), (big.width, 0), (0, big.height)], fill=255)
        layer.paste(shine, (0, 0), Image.composite(shine.getchannel("A"), Image.new("L", big.size, 0), cut))
        big.alpha_composite(layer)

    def oval(d, colour, grow, x, y, w, h):
        d.ellipse([v * k for v in (x - w - grow, y - h - grow, x + w + grow, y + h + grow)], fill=colour)

    middle = 24 if companion or not player else 32

    def body(d, colour, grow):
        d.rounded_rectangle([v * k for v in (middle - 19 - grow, 33 - grow, middle + 19 + grow, 59 + grow)], radius=(8 + grow) * k, fill=colour)

    def head(d, colour, grow):
        d.rounded_rectangle([v * k for v in (middle - 13 - grow, 5 - grow, middle + 13 + grow, 31 + grow)], radius=(3 + max(0, grow)) * k, fill=colour)

    def face(hair, eyes):
        """A square head like every player of the game has: hair over it and two eyes."""
        d = ImageDraw.Draw(big)
        for box in ((-13, 5, 13, 12), (-13, 5, -9, 17), (9, 5, 13, 17)):
            d.rounded_rectangle([(middle + box[0]) * k, box[1] * k, (middle + box[2]) * k, box[3] * k], radius=2 * k, fill=rgb(hair))
        for x in (-8, 3):
            d.rectangle([(middle + x) * k, 18 * k, (middle + x + 5) * k, 23 * k], fill=rgb("#F4F8FF" if player else "#A9B2C6"))
            d.rectangle([(middle + x + (2.4 if x < 0 else 0)) * k, 18 * k, (middle + x + (5 if x < 0 else 2.6)) * k, 23 * k], fill=rgb(eyes))

    def creature(d, colour, grow):
        for side in (-1, 1):
            d.polygon([(v * k, w * k) for v, w in ((47 + side * (12 + grow), 31 - 2 * grow), (47 + side * (1 - min(0, grow)), 39), (47 + side * (12.5 + grow), 46))],
                      fill=colour)
        oval(d, colour, grow, 47, 47, 13, 11.5)

    if player:
        shape(body, "#1FA7D6", "#74DEFF", "#0B2338")
        shape(head, "#E9B48C", "#FFD2AE", "#0B2338")
        face("#6B4022", "#2A4FB8")
    else:
        shape(body, "#525C73", "#7C87A0", "#161C2A")
        shape(head, "#858EA3", "#A3ACC0", "#161C2A")
        face("#474F62", "#3A4154")
    if companion or not player:
        shape(creature, *(("#F2A93B", "#FFD98A", "#3A1F08") if companion else ("#6F6A60", "#938E84", "#1E1A14")))
        d = ImageDraw.Draw(big)
        for x in (42, 52):
            oval(d, rgb("#24150A"), 0, x, 45, 2.1, 3)
        oval(d, rgb("#24150A"), 0, 47, 51.5, 2, 1.4)
    if not player:
        d = ImageDraw.Draw(big)
        for width, colour in ((13, "#3A0C12"), (7.5, "#FF5A5F")):
            d.line([v * k for v in (9, 55, 55, 9)], fill=rgb(colour), width=round(width * k))
            for x, y in ((9, 55), (55, 9)):
                oval(d, rgb(colour), 0, x, y, width / 2, width / 2)
    return big.convert("RGBa").resize((64, 64), Image.LANCZOS).convert("RGBA")


ICONS = {
    "node_done": lambda: icon_node("done"),
    "node_next": lambda: icon_node("next"),
    "node_blocked": lambda: icon_node("blocked"),
    "node_locked": lambda: icon_node("locked"),
    "egg_locked": icon_egg_locked,
    "compass": icon_compass,
    "tale": icon_tale,
    "sight_all": lambda: icon_sight(True, True),
    "sight_players": lambda: icon_sight(True, False),
    "sight_nobody": lambda: icon_sight(False, False),
    "help": lambda: fit_square(pic_book("#3a5aa8")),
}


# ---------------------------------------------------------------------------------------------
# More pictures.

def pic_clock():
    image = Image.new("RGBA", (48, 48), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.ellipse((4, 4, 44, 44), fill=rgb("#F1F5FF"), outline=rgb("#F6C453"), width=4)
    for i in range(12):
        a = i * math.pi / 6
        d.point((24 + 15 * math.cos(a), 24 + 15 * math.sin(a)), fill=rgb("#505A70"))
    d.line((24, 24, 24, 11), fill=rgb("#10182C"), width=3)
    d.line((24, 24, 34, 28), fill=rgb("#20D6C7"), width=3)
    return image


def pic_star(color="#c08bff"):
    image = Image.new("RGBA", (48, 48), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    pts = []
    for i in range(10):
        r = 21 if i % 2 == 0 else 9
        a = -math.pi / 2 + i * math.pi / 5
        pts.append((24 + r * math.cos(a), 25 + r * math.sin(a)))
    d.polygon(pts, fill=rgb(color))
    d.polygon(pts[:3] + [(24, 25)], fill=mix(color, "#FFFFFF", .35))
    return image


def pic_tower():
    sc = Scene()
    stone = "#9aa0b2"
    for z in range(14):
        w = 4 if z < 11 else 5
        o = 0 if z < 11 else -.5
        sc.box(int(o), int(o), z, w, w, 1, stone if z % 3 else "#868c9e")
    sc.box(1, 0, 4, 2, 1, 2, "#2a1f4a")
    sc.box(0, 0, 14, 1, 1, 1, stone)
    sc.box(3, 0, 14, 1, 1, 1, stone)
    sc.box(1, 1, 15, 2, 2, 2, "#F6C453", glow=True)
    return render(sc)


def pic_skull(eyes="#FF6464", bone="#e9e2cf"):
    image = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.polygon([(10, 22), (4, 4), (18, 16)], fill=rgb("#c9b88a"))
    d.polygon([(54, 22), (60, 4), (46, 16)], fill=rgb("#c9b88a"))
    d.ellipse((12, 10, 52, 46), fill=rgb(bone))
    d.rectangle((20, 40, 44, 54), fill=rgb(bone))
    d.ellipse((18, 24, 30, 36), fill=rgb(eyes))
    d.ellipse((34, 24, 46, 36), fill=rgb(eyes))
    d.polygon([(32, 36), (29, 42), (35, 42)], fill=rgb("#3a2a2a"))
    for x in range(22, 44, 5):
        d.line((x, 46, x, 54), fill=rgb("#8a7a6a"), width=2)
    return image


# ---------------------------------------------------------------------------------------------
# Compass: a top-down plan of the Colosseum (v10: warm stone, dark oak, greenery, turquoise accents) with its
# stations as oak signs on the slots. CompassScreen.java mirrors COMPASS_STATIONS. Every sign is three slots wide
# and every label has the same size (Fiq 2026-12-21: the old plan had labels of four sizes and a label over the eggs).

COMPASS_STATIONS = {
    "HATCHERY": [11, 15], "ARMORY": [18, 20], "COMPANIONS": [24, 26], "CENTER": [22, 31],
    "GUILD": [27, 29], "CHALLENGES": [33, 35], "SPAWN": [39, 41], "ARMOR": [42, 44], "ALCHEMIST": [36, 38],
    "RANKING": [46, 48], "MAP": [50, 52],      # under the plan
}
COMPASS_LABEL = 5.5      # one size for every sign
COMPASS_HINT = [("LPM", "otwórz tutaj"), ("PPM", "przenieś się")]
_STONE, _STONE_HI, _STONE_LO = "#cbb68c", "#e6d6ae", "#8f7a52"
_OAK, _OAK_LO = "#4a2f1c", "#26170c"
_CREAM = "#FFF1D2"
_TEAL = "#20D6C7"


def _compass_ground(box):
    """The courtyard seen from above: grass, a cobble cross, terraces with eggs in the north, the gate in the south."""
    x0, y0, x1, y1 = box
    size = (s(x1 - x0), s(y1 - y0))
    scene = _ground_texture(size, "#4f8f3c", "#447f34", 77, block=2)
    d = ImageDraw.Draw(scene)
    rnd = random.Random(21)

    def r(a, b, c, e):
        return (s(a - x0), s(b - y0), s(c - x0), s(e - y0))
    cx, cy = 88, 71
    # Cobble cross and a ring path round the fountain.
    cobble = _ground_texture(size, "#bfb39a", "#a99d84", 5, block=2)
    mask = Image.new("L", size, 0)
    m = ImageDraw.Draw(mask)
    m.rectangle(r(cx - 5, y0, cx + 5, y1), fill=255)
    m.rectangle(r(x0, cy - 5, x1, cy + 5), fill=255)
    m.ellipse(r(cx - 24, cy - 24, cx + 24, cy + 24), fill=255)
    scene.paste(cobble, (0, 0), mask)
    # Northern terraces: three green steps with a line of coloured eggs.
    for i, shade in enumerate(("#3f7a31", "#4a8a38", "#56973f")):
        d.rectangle(r(x0, y0 + i * 3, x1, y0 + 3 + i * 3), fill=rgb(shade))
    d.rectangle(r(x0, y0 + 9, x1, y0 + 10), fill=rgb(_STONE_LO))
    for i, x in enumerate(range(int(x0) + 4, int(x1) - 2, 5)):
        color = REGION_COLORS[i % 10]
        d.ellipse(r(x - 1.3, y0 + 10.5, x + 1.3, y0 + 13.8), fill=rgb(color))
        d.point((s(x - x0) - 2, s(y0 + 11 - y0)), fill=rgb("#FFFFFF", 160))
    # Cherry trees and bushes in the gaps beside the square.
    for tx, ty, pink in ((70, 52, True), (106, 52, True), (70, 92, False), (106, 92, False), (12, 47, True),
                         (164, 47, True), (12, 100, False), (164, 100, False)):
        leaf = "#f2a7c3" if pink else "#3d7f33"
        d.ellipse(r(tx - 4, ty - 4, tx + 4, ty + 4), fill=mix(leaf, "#000000", .18))
        d.ellipse(r(tx - 3.4, ty - 4, tx + 3, ty + 2.6), fill=rgb(leaf))
        d.ellipse(r(tx - 2.6, ty - 3.4, tx + .4, ty - .6), fill=mix(leaf, "#FFFFFF", .3))
    # Fountain with the compass rose mosaic.
    d.ellipse(r(cx - 18, cy - 18, cx + 18, cy + 18), fill=rgb(_STONE_LO))
    d.ellipse(r(cx - 17, cy - 17, cx + 17, cy + 17), fill=rgb("#e9e2d2"))
    for a in range(0, 360, 30):
        rad = math.radians(a)
        d.line([(s(cx - x0), s(cy - y0)), (s(cx + 17 * math.cos(rad) - x0), s(cy + 17 * math.sin(rad) - y0))],
               fill=rgb("#3a3a40"), width=s(1.2))
    d.ellipse(r(cx - 14, cy - 14, cx + 14, cy + 14), fill=rgb("#2f8fb0"), outline=rgb(_STONE_HI), width=s(1))
    d.ellipse(r(cx - 12.5, cy - 12.5, cx + 12.5, cy + 12.5), fill=rgb("#46b8d6"))
    scene_image = scene
    return scene_image


def _compass_wall(image, box):
    """A crenellated wall of warm stone around the plan, a little darker on the inside edge."""
    x0, y0, x1, y1 = box
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((s(x0 - 2), s(y0 - 2), s(x1 + 2) - 1, s(y1 + 2) - 1), radius=s(3), outline=rgb(_STONE),
                        width=s(2))
    d.rounded_rectangle((s(x0 - 2), s(y0 - 2), s(x1 + 2) - 1, s(y1 + 2) - 1), radius=s(3), outline=rgb(_STONE_LO),
                        width=1)
    d.rectangle((s(x0), s(y0), s(x1) - 1, s(y1) - 1), outline=rgb("#000000", 90), width=2)
    for x in range(int(x0) + 3, int(x1) - 2, 6):   # merlons on the top and bottom edges
        for y in (y0 - 2, y1):
            d.rectangle((s(x), s(y), s(x + 3) - 1, s(y + 2) - 1), fill=rgb(_STONE_HI))
    for x, y in ((x0, y0), (x1, y0), (x0, y1), (x1, y1)):   # four bastions
        d.rectangle((s(x - 3.5), s(y - 3.5), s(x + 3.5) - 1, s(y + 3.5) - 1), fill=rgb(_STONE), outline=rgb(_STONE_LO),
                    width=s(.75))
        d.rectangle((s(x - 1.5), s(y - 1.5), s(x + 1.5) - 1, s(y + 1.5) - 1), fill=rgb(_TEAL))


def _oak_sign(image, box, glow_color=None):
    """A dark oak plank sign in a warm stone rim with a thin turquoise inner line."""
    x0, y0, x1, y1 = box
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((s(x0), s(y0) + SCALE, s(x1) - 1, s(y1) - 1 + SCALE), radius=s(3), fill=rgb("#0A1020", 170))
    size = (s(x1) - s(x0), s(y1) - s(y0))
    wood = gradient(size, mix(_OAK, "#FFFFFF", .06), _OAK_LO)
    w = ImageDraw.Draw(wood)
    for y in range(s(4.5), size[1], s(4.5)):   # planks
        w.line((0, y, size[0], y), fill=mix(_OAK_LO, "#000000", .25), width=2)
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    layer.paste(wood, (s(x0), s(y0)), rounded_mask(size, s(3)))
    image.alpha_composite(layer)
    d.rounded_rectangle((s(x0), s(y0), s(x1) - 1, s(y1) - 1), radius=s(3), outline=rgb(_STONE), width=s(1))
    d.line((s(x0 + 3), s(y0) + 1, s(x1 - 3), s(y0) + 1), fill=rgb(_STONE_HI), width=2)
    d.rounded_rectangle((s(x0 + 1.5), s(y0 + 1.5), s(x1 - 1.5) - 1, s(y1 - 1.5) - 1), radius=s(2),
                        outline=rgb(glow_color or _TEAL, 150), width=2)


def _compass_label(image, x, cy, value, size=COMPASS_LABEL, anchor="lm"):
    text(image, (x, cy), value, size, _CREAM, anchor)


def window_compass():
    import legendy_gui_look
    image = base_window()
    header(image, "Kompas Koloseum", " ", emblem=pic_compass())
    # What the two mouse buttons do, in place of the subtitle.
    x = 40
    for i, (key, what) in enumerate(COMPASS_HINT):
        if i:
            diamond(image, (x + 3.5, 26), 1.3, _STONE)
            x += 7
        for value, color in ((key + " ", _TEAL), (what, "#C9D3E6")):
            text(image, (x, 26), value, 5.5, color, "lm")
            x += text_width(value, 5.5)
    plan = (7, 35, 169, 107)
    image.alpha_composite(_compass_ground(plan), (s(plan[0]), s(plan[1])))
    _compass_wall(image, plan)
    stations = [
        ("ARMORY", "Broń", pic_anvil()), ("COMPANIONS", "Pomocnicy", pic_book()),
        ("GUILD", "Gildia", pic_banner()), ("CHALLENGES", "Próby", pic_swords()),
        ("SPAWN", "Wejście", pic_door()), ("ARMOR", "Zbroja", pic_armor()),
        ("ALCHEMIST", "Alchemik", legendy_gui_look.flask()),
        ("RANKING", "Ranking", pic_trophy()), ("MAP", "Lochy", pic_scroll()),
    ]
    widest = max(text_width(label, COMPASS_LABEL) for _, label, _ in stations)
    for key, label, picture in stations:
        x0, y0, x1, y1 = box_of(*COMPASS_STATIONS[key])
        x0, y0, x1, y1 = x0 + 1.5, y0 + 2, x1 - 1.5, y1 - 2
        if COMPASS_STATIONS[key][0] > 45:      # clear of the wall around the plan
            y0, y1 = y0 + 1.7, y1 + 1.7
        _oak_sign(image, (x0, y0, x1, y1))
        cy = (y0 + y1) / 2
        put(image, picture, (x0 + 6.5, cy), 8.5, 8.5)
        _compass_label(image, (x0 + 12 + x1 - 1.5) / 2, cy + .3, label, anchor="mm")
    assert widest <= 54 - 3 - 12 - 1.5, f"compass label too wide: {widest}"
    # The hatchery: a wide sign with two eggs on each side of the label.
    x0, y0, x1, y1 = box_of(*COMPASS_STATIONS["HATCHERY"])
    x0, y0, x1, y1 = x0 + 6, y0 + 2, x1 - 6, y1 - 2
    _oak_sign(image, (x0, y0, x1, y1))
    cy = (y0 + y1) / 2
    for i, (shell, spots) in enumerate((("#c58bff", "#6a3ab0"), ("#7fe0d8", "#1d7f86"), ("#F6C453", "#a8731a"),
                                        ("#ff8a5a", "#a8401a"))):
        ex = x0 + 6 + i * 6 if i < 2 else x1 - 6 - (3 - i) * 6
        put(image, pic_egg(shell, spots), (ex, cy), 6, 9)
    text(image, ((x0 + x1) / 2, cy + .3), "Wylęgarnia", COMPASS_LABEL, _CREAM)
    # The compass rose standing in the fountain.
    put(image, pic_compass(96), (88, 71), 24, 24, glow_color=_TEAL)
    return image


# ---------------------------------------------------------------------------------------------
# Statistics.

STAT_CARDS = [  # (first slot, label, picture) ; MenuArt.STAT_SLOTS mirrors the slots
    (9, "Ukończone lochy", "gate"), (18, "Rekordy czasu", "clock"), (27, "Pomocnicy", "hero"),
    (36, "Pełne ulepszenia", "star"), (14, "Kryształy", "gem"), (23, "Bronie", "anvil"),
    (32, "Wieża • rekord", "tower"), (41, "Punkty gildii", "banner"),
]


def _stat_picture(name):
    return {"gate": pic_gate, "clock": pic_clock, "hero": pic_hero, "star": pic_star, "gem": pic_gem,
            "anvil": pic_anvil, "tower": pic_tower, "banner": pic_banner}[name]()


def window_stats():
    image = base_window()
    header(image, "Statystyki", "Twoje postępy w Legendach", emblem=pic_chart())
    for first, label, picture in STAT_CARDS:
        x0, y0, x1, y1 = box_of(first, first + 3)
        plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#123548", edge="#2b6a7f", radius=3)
        put(image, _stat_picture(picture), (x0 + 9.5, (y0 + y1) / 2), 13, 13)
        # The label on top, the number (small digits, SMALL_LINES 4..7) under it, both inside the card.
        text(image, (x0 + 19, y0 + 5.2), label, 4.8, "#B9C6DE", anchor="lm")
    d = ImageDraw.Draw(image)
    for row in range(4):
        y = 44 + row * 18
        diamond(image, (88, y), 1.5, "#A87A22")
    return image


# ---------------------------------------------------------------------------------------------
# Overlays.

def overlay_lock():
    image = Image.new("RGBA", (s(12), s(12)), (0, 0, 0, 0))
    image.alpha_composite(icon_node("locked").resize((s(12), s(12)), Image.LANCZOS))
    _force_width(image)
    return image


def overlay_pip(color="#2FBF8F"):
    image = Image.new("RGBA", (s(9), s(4)), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.rectangle((0, 0, s(9) - 1, s(4) - 1), fill=rgb(color))
    _force_width(image)
    return image


def _force_width(image):
    """The game measures a glyph to its last non-transparent column: mark the last one faintly."""
    x, y = image.width - 1, image.height - 1
    r, g, b, a = image.getpixel((x, y))
    image.putpixel((x, y), (r, g, b, max(a, 2)))


# Overlay glyphs: name -> (painter, top y in GUI px). Widths: MenuArt.OVERLAY_* mirror image width / 2.
OVERLAYS = {
    "lock": (overlay_lock, 71),
    "pip": (overlay_pip, 82),
    "pip_gold": (lambda: overlay_pip("#F6C453"), 82),
}


# ---------------------------------------------------------------------------------------------
# Egg window and hatchery.

EGG_RESULTS = [11, 12, 13, 14, 15, 16, 17]       # EggScreen.RESULTS; the last one is the star of the egg
TIER = ["#9AA8C4", "#9AA8C4", "#64E99B", "#64E99B", "#5AA9FF", "#c08bff", "#F6C453"]


def title_bar(image, edge="#20D6C7"):
    """The one-line header (live label on the title line); row 0 stays free for buttons."""
    plate(image, (4, 3, W - 4, 16), fill="#123548", edge=edge, radius=3)


def arrow_well(image, slot):
    G.well(ImageDraw.Draw(image), *G.slot_xy(slot), fill="#0A1020", outline="#20D6C7")


def _hatch_plate(image, box, label, on):
    """A hatch button. One line (Fiq 2026-12-21): "×N" on the left, the price (live digits, MenuArt.ROW4) on the right.
    Grey while it cannot be paid or the egg is locked; the green one is the overlay hatch<N>."""
    plate(image, box, fill="#1d5a3a" if on else "#242C3E", edge="#64E99B" if on else "#505A70", radius=4)
    text(image, (box[0] + 4, (box[1] + box[3]) / 2 + .3), label, 6.2, "#F1F5FF" if on else "#9AA8C4", anchor="lm")


def overlay_hatch(label):
    def paint():
        image = Image.new("RGBA", (s(52), s(16)), (0, 0, 0, 0))
        _hatch_plate(image, (0, 0, 52, 16), label, True)
        _force_width(image)
        return image
    return paint


def window_egg():
    """Row 0: previous egg, region symbol and name, balance, next egg. Rows 1-3: the egg on its pedestal with the
    price, the seven results with their chances (the last one is the star of this egg), the guarantee. Row 4: hatch buttons. Row 5: back, the strip that says
    what is missing (overlays egg_need / egg_short / egg_ready), close."""
    image = base_window()
    title_bar(image)
    d = ImageDraw.Draw(image)
    arrow_well(image, 0)
    arrow_well(image, 8)
    # Region: symbol (item) and name (overlay region<r>) on one plate.
    x0, y0, x1, y1 = box_of(1, 4)
    plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#14324a", edge="#A87A22", radius=4)
    x0, y0, x1, y1 = box_of(5, 7)
    pill_box(image, (x0 + 1, y0 + 3, x1 - 2, y1 - 3))
    put(image, pic_gem(), (x0 + 5.5, (y0 + y1) / 2), 7, 7)
    # Pedestal.
    x0, y0, x1, y1 = box_of(9, 28)
    plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#14324a", edge="#2FBF8F", radius=4)
    glow(image, (25, 60), 14, "#2FBF8F", 110)
    d.ellipse((s(12), s(67), s(38), s(74)), fill=rgb("#A87A22"), outline=rgb("#F6C453"), width=s(1))
    d.ellipse((s(15), s(68.5), s(35), s(72.5)), fill=rgb("#F6C453"))
    # Results.
    x0, y0, x1, y1 = box_of(11, 26)
    plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#123548", edge="#20D6C7", radius=4)
    x, y = G.slot_xy(EGG_RESULTS[-1])
    glow(image, (x + 9, y + 9), 13, "#F6C453", 170)
    d = ImageDraw.Draw(image)
    for slot in EGG_RESULTS:
        x, y = G.slot_xy(slot)
        star = slot == EGG_RESULTS[-1]
        # A light well: the dark shape of a companion that is still missing has to stand out.
        G.well(d, x, y, fill="#5A4A22" if star else "#3A4C6E", outline="#F6C453" if star else "#6E86B4")
        if star:
            d.rounded_rectangle((s(x) - 3, s(y) - 3, s(x + 18) + 2, s(y + 18) + 2), radius=s(2), outline=rgb("#F6C453"), width=3)
    # The chances (live digits, LINES[3]) stand without their "%": with it the numbers ran into each other.
    text(image, (46, 56.4), "Szansa w %", 4, "#B9C6DE", anchor="lm")
    put(image, pic_star("#F6C453"), (139, 56), 5, 5)
    text(image, (143, 56.4), "tylko tutaj", 4, "#F6C453", anchor="lm")
    d = ImageDraw.Draw(image)
    # Guarantee, and a question mark that explains the egg.
    x0, y0, x1, y1 = box_of(29, 35)
    plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#123548", edge="#F6C453", radius=4)
    text(image, (53.5, 80), "?", 9, "#F6C453")
    d = ImageDraw.Draw(image)
    text(image, (65, 77.5), "Gwarancja nowej postaci", 4.8, "#F6C453", anchor="lm")
    d.rounded_rectangle((s(65), s(81), s(166), s(87)), radius=s(2), fill=rgb("#0A1020"), outline=rgb("#A87A22"), width=1)
    for k in range(1, 10):
        x = 65.5 + k * 10
        d.line((s(x), s(82), s(x), s(86)), fill=rgb("#24324F"), width=1)
    # Buttons.
    for (a, b), label in (((36, 38), "×1"), ((39, 41), "×4"), ((42, 44), "×10")):
        x0, y0, x1, y1 = box_of(a, b)
        _hatch_plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), label, False)
    x0, y0, x1, y1 = box_of(46, 52)
    pill_box(image, (x0 + 1, y0 + 2, x1 - 1, y1 - 2), edge="#2b4a5f")
    return image


EGG_STATUS = (122, 14)     # MenuArt.EGG_STATUS_WIDTH; drawn at x = 27, y = 109 (slots 46..52)


def _status(edge, fill):
    w, h = EGG_STATUS
    image = Image.new("RGBA", (s(w), s(h)), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((0, 0, s(w) - 1, s(h) - 1), radius=s(5), fill=rgb(fill), outline=rgb(edge), width=SCALE)
    return image


def overlay_egg_need():
    """"Ukończ loch <number>": Java writes the number at x = 83 on LINES[6]; a click opens the dungeon map."""
    image = _status("#FF6464", "#2a1018")
    image.alpha_composite(icon_node("locked").resize((s(10), s(10)), Image.LANCZOS), (s(3), s(2)))
    G.text(ImageDraw.Draw(image), (15, 7.3), "Ukończ loch", 5.2, "#FFB454", anchor="lm")
    G.text(ImageDraw.Draw(image), (73, 7.3), "kliknij: mapa", 4.6, "#F1F5FF", anchor="lm")
    _force_width(image)
    return image


def overlay_egg_short():
    """"Brakuje Ci <number> kryształów": Java writes the number at x = 72 on LINES[6]."""
    image = _status("#FFB454", "#2a2010")
    G.text(ImageDraw.Draw(image), (6, 7.3), "Brakuje Ci", 5.2, "#FFB454", anchor="lm")
    put(image, pic_gem(), (112, 7), 8, 8)
    _force_width(image)
    return image


def overlay_egg_ready():
    """"Za komplet dostaniesz <number>": Java writes the number, with its gem, at x = 104 on LINES[6]."""
    image = _status("#64E99B", "#10281c")
    image.alpha_composite(icon_node("done").resize((s(10), s(10)), Image.LANCZOS), (s(3), s(2)))
    G.text(ImageDraw.Draw(image), (15, 7.3), "Za komplet dostaniesz", 4.8, "#64E99B", anchor="lm")
    _force_width(image)
    return image


def overlay_egg_full():
    image = _status("#F6C453", "#2a2210")
    image.alpha_composite(icon_node("done").resize((s(10), s(10)), Image.LANCZOS), (s(3), s(2)))
    G.text(ImageDraw.Draw(image), (16, 7.3), "Masz komplet • nagroda odebrana", 4.8, "#F6C453", anchor="lm")
    _force_width(image)
    return image


def overlay_region(region):
    """The name of a region for row 0 of the egg window (62 px wide, MenuArt.REGION_NAME_WIDTH)."""
    def paint():
        w, h = 62, 10
        image = Image.new("RGBA", (s(w), s(h)), (0, 0, 0, 0))
        d = ImageDraw.Draw(image)
        size = 5.4
        while size > 3.6 and d.textlength(REGIONS[region], font=G.font(size)) > s(w - 2):
            size -= .2
        G.text(d, (0, 5), REGIONS[region], size, "#%02X%02X%02X" % mix(REGION_COLORS[region], "#FFFFFF", .35)[:3], anchor="lm")
        _force_width(image)
        return image
    return paint


def window_hatch_travel():
    """Compass → Wylęgarnia: the last egg, the current region, the ten regions (two rows of five), the egg list."""
    image = base_window()
    header(image, "Wylęgarnia", "Dokąd chcesz się przenieść?", emblem=pic_egg("#f0c070", "#a8722a"), accent="#2FBF8F")
    for (a, b), label, edge in (((10, 12), "Ostatnie jajko", "#F6C453"), ((14, 16), "Mój region", "#64E99B")):
        x0, y0, x1, y1 = box_of(a, b)
        plate(image, (x0 - 3, y0 + 1, x1 + 3, y1 + 9), fill="#18405a", edge=edge, radius=4)
        fit(image, (x0 - 3, y1 + 1, x1 + 3, y1 + 8), label, 5, "#F1F5FF")
    text(image, (W / 2, 67), "albo wybierz region", 5.2, "#9AA8C4")
    rule(image, 71.5, 30, W - 30)
    d = ImageDraw.Draw(image)
    for i, slot in enumerate(HATCH_TRAVEL_REGIONS):
        x, y = G.slot_xy(slot)
        G.well(d, x, y, fill="#0A1020", outline=REGION_COLORS[i])
    wide_button(image, 46, 48, "Lista jajek", pic_book(), fill="#18405a", edge="#20D6C7", size=5.4)
    # The rainbow egg: the egg itself is an item in the first slot.
    x0, y0, x1, y1 = box_of(50, 52)
    plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#1B1740", edge="#A98BFF", radius=4)
    text(image, ((x0 + 18 + x1) / 2, y0 + 5.8), "Tęczowe", 5.4, "#E3D8FF")
    text(image, ((x0 + 18 + x1) / 2, y0 + 12.2), "jajko", 5.4, "#E3D8FF")
    return image


HATCH_TRAVEL_REGIONS = [29, 30, 31, 32, 33, 38, 39, 40, 41, 42]   # HatcheryTravelScreen.REGIONS
OVERLAYS.update({
    "egg_need": (overlay_egg_need, 109),
    "egg_short": (overlay_egg_short, 109),
    "egg_ready": (overlay_egg_ready, 109),
    "egg_full": (overlay_egg_full, 109),
    **{f"region{r}": (overlay_region(r), 21) for r in range(10)},
})


def window_hatch_result():
    """After a hatch: the companion (slot 19) with its power, what hatched (13..17), synergies and comparison (21, 24),
    the team (33..35), then Wyposaż / Otwórz ponownie (price on SMALL_LINES[7]) / Pomocnicy / Do jajka and the
    balance. The name (live, on the title line) starts at x = 10."""
    image = base_window()
    plate(image, (4, 3, W - 4, 35), fill="#123548", edge="#F6C453", radius=4)
    text(image, (10, 26), "Wykluty pomocnik • najedź i poznaj jego moc", 5, "#B9C6DE", anchor="lm")
    d = ImageDraw.Draw(image)
    x0, y0, x1, y1 = box_of(9, 29)
    plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#14324a", edge="#F6C453", radius=4)
    glow(image, (34, 58), 18, "#F6C453", 120)
    d.ellipse((s(18), s(65), s(50), s(73)), fill=rgb("#A87A22"), outline=rgb("#F6C453"), width=s(1))
    d.ellipse((s(21), s(66.5), s(47), s(71.5)), fill=rgb("#F6C453"))
    text(image, (12, 80.6), "Siła", 5.4, "#F6C453", anchor="lm")
    x0, y0, x1, y1 = box_of(12, 35)
    plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#123548", edge="#20D6C7", radius=4)
    text(image, (70, 44), "✦", 8, "#F6C453")
    for slot in (13, 14, 15, 16, 17):
        G.well(d, *G.slot_xy(slot), fill="#0A1020", outline="#2b4a5f")
    for slot, label, picture in ((21, "Synergie", pic_star("#5AA9FF")), (24, "Porównaj", pic_chart())):
        x, y = G.slot_xy(slot)
        G.well(d, x, y, fill="#0A1020", outline="#A87A22")
        put(image, picture, (x + 9, y + 9), 12, 12)
        text(image, (x + 20, y + 9.3), label, 5, "#F1F5FF", anchor="lm")
    x, y = G.slot_xy(30)
    text(image, (x + 5, y + 9.3), "Drużyna", 5, "#F1F5FF", anchor="lm")
    for slot in (33, 34, 35):
        G.well(d, *G.slot_xy(slot), fill="#0A1020", outline="#64E99B")
    for (a, b), label, fill, edge in (((36, 37), "Wyposaż", "#5a4a1d", "#F6C453"),
                                      ((41, 42), "Pomocnicy", "#18405a", "#20D6C7"),
                                      ((43, 44), "Do jajka", "#18405a", "#2FBF8F")):
        x0, y0, x1, y1 = box_of(a, b)
        plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill=fill, edge=edge, radius=4)
        fit(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), label, 5.2, "#F1F5FF", 3.6)
    x0, y0, x1, y1 = box_of(38, 40)
    _again_plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), False)
    x0, y0, x1, y1 = box_of(47, 51)
    pill_box(image, (x0 + 3, y0 + 3, x1 - 3, y1 - 3))
    put(image, pic_gem(), (x0 + 11, (y0 + y1) / 2), 9, 9)
    text(image, (x0 + 18, (y0 + y1) / 2 + .3), "Masz", 5, "#B9C6DE", anchor="lm")
    return image


def _again_plate(image, box, on):
    plate(image, box, fill="#1d5a3a" if on else "#242C3E", edge="#64E99B" if on else "#505A70", radius=4)
    text(image, ((box[0] + box[2]) / 2, box[1] + 4.3), "Otwórz ponownie", 4.6, "#F1F5FF" if on else "#9AA8C4")


def overlay_again():
    image = Image.new("RGBA", (s(52), s(16)), (0, 0, 0, 0))
    _again_plate(image, (0, 0, 52, 16), True)
    _force_width(image)
    return image


HATCHERY_EGGS = [18, 21, 24, 36, 39]      # first slot of the lower row of a card: HatcheryScreen.CARDS
HATCHERY_RAINBOW = 42


def window_hatchery():
    """The five eggs of a region on a card of three by two slots each, and the rainbow egg on the sixth. Java writes the
    number, how many companions of it the player has and the price on the right of a card."""
    image = base_window()
    header(image, "", "Kliknij jajko, zobacz szanse", emblem=pic_egg("#c58bff", "#6a3aa8"))
    for slot in HATCHERY_EGGS + [HATCHERY_RAINBOW]:
        rainbow = slot == HATCHERY_RAINBOW
        x0, y0, x1, y1 = box_of(slot - 9, slot + 2)
        plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#1B1740" if rainbow else "#14324a",
              edge="#A98BFF" if rainbow else "#2FBF8F", radius=4)
        cx, foot = x0 + (27 if rainbow else 18), y1 - 7.5
        glow(image, (cx, foot - 11), 14, "#A98BFF" if rainbow else "#2FBF8F", 100)
        d = ImageDraw.Draw(image)
        d.ellipse((s(cx - 12), s(foot - 2.5), s(cx + 12), s(foot + 3.5)), fill=rgb("#A87A22"), outline=rgb("#F6C453"), width=s(.6))
    wide_button(image, 48, 50, "Idź do jajek", pic_compass(), fill="#18405a", edge="#F6C453", color="#F6C453", size=5.6)
    G.well(ImageDraw.Draw(image), *G.slot_xy(8), fill="#0A1020", outline="#A87A22")   # the region's symbol (HatcheryScreen.SIGIL)
    return image


OVERLAYS.update({
    "hatch1": (overlay_hatch("×1"), 90), "hatch4": (overlay_hatch("×4"), 90), "hatch10": (overlay_hatch("×10"), 90),
    "again": (overlay_again, 90),
})


BIG_EGG = 1.8    # how much larger the egg of the egg window is than an item in a slot


def big_eggs():
    """Models ``mchosting:legendy/big/egg<id>``: an egg drawn large on two columns of slots, although it is the item of
    the right one of them (EggScreen.EGG, the cards of HatcheryScreen). The client clips an item to its slot unless ``oversized_in_gui`` is set."""
    import json
    for egg in range(100):
        path = os.path.join(G._ns(), "models", "item", "legendy", f"egg{egg}.json")
        if not os.path.exists(path):
            continue
        with open(path, encoding="utf-8") as f:
            gui = json.load(f)["display"]["gui"]
        x, y, z = gui["translation"]
        G._json({"parent": f"mchosting:item/legendy/egg{egg}", "display": {"gui": {
            "rotation": gui["rotation"], "translation": [round(x * BIG_EGG - 9, 3), round(y * BIG_EGG + 5.5, 3), z],
            "scale": [round(v * BIG_EGG, 4) for v in gui["scale"]]}}},
            "models", "item", "legendy", "big", f"egg{egg}.json")
        G._json({"model": {"type": "minecraft:model", "model": f"mchosting:item/legendy/big/egg{egg}"},
                 "oversized_in_gui": True}, "items", "legendy", "big", f"egg{egg}.json")


def build_digits():
    tiny = small_strip()
    for k, y in enumerate(SMALL_LINES):
        first = SMALL_BASE + LINE_STRIDE * k
        G._save(tiny, "textures", "font", "legendy_gui", f"{AREA}_small_{k}.png")
        G._providers.setdefault(AREA, []).append({
            "type": "bitmap", "file": f"mchosting:font/legendy_gui/{AREA}_small_{k}.png",
            "height": 6, "ascent": 13 - y, "chars": ["".join(chr(first + i) for i in range(len(CHARSET)))]})
    strip = digit_strip()
    for k, y in enumerate(LINES):
        first = DIGITS_BASE + LINE_STRIDE * k
        name = f"digits_{k}"
        G._save(strip, "textures", "font", "legendy_gui", f"{AREA}_{name}.png")
        G._providers.setdefault(AREA, []).append({
            "type": "bitmap", "file": f"mchosting:font/legendy_gui/{AREA}_{name}.png",
            "height": 8, "ascent": 13 - y, "chars": ["".join(chr(first + i) for i in range(len(CHARSET)))]})


WINDOWS = {
    HOME: window_home,
}
WINDOWS.update({COMPASS: window_compass, STATS: window_stats, EGG: window_egg,
                HATCHERY: window_hatchery, HATCH_TRAVEL: window_hatch_travel,
                HATCH_RESULT: window_hatch_result})


def register():
    """The windows that have a file of their own."""
    import legendy_gui_alchemist
    import legendy_gui_duo
    import legendy_gui_rainbow
    import legendy_gui_revival
    import legendy_gui_stations
    for area in (legendy_gui_stations, legendy_gui_rainbow, legendy_gui_alchemist, legendy_gui_duo, legendy_gui_revival):
        area.register(sys.modules[__name__])


def build(gui):
    global G
    G = gui
    register()
    big_eggs()
    for index, painter in sorted(WINDOWS.items()):
        G.window(AREA, index, painter())
    build_digits()
    for name, painter in ICONS.items():
        G.icon(AREA, name, painter())
    # The next dungeon calls for a click: its sign gets brighter and darker again.
    sign = icon_node("next")
    strip = Image.new("RGBA", (sign.width, 2 * sign.height))
    strip.paste(sign, (0, 0))
    strip.paste(Image.merge("RGBA", [*(band.point(lambda v: min(255, round(v * 1.22 + 26))) for band in sign.split()[:3]),
                                     sign.getchannel("A")]), (0, sign.height))
    path = "textures", "item", "legendy", "ui", AREA
    G._save(strip, *path, "node_next.png")
    G._json({"animation": {"frametime": 14, "interpolate": True}}, *path, "node_next.png.mcmeta")
    for name, (painter, top) in OVERLAYS.items():
        image = painter()
        G.glyph(AREA, OVERLAY[name], "overlay_" + name, image, image.height // SCALE, 13 - top)


# ---------------------------------------------------------------------------------------------
# Previews: windows with example items and live numbers, as Java fills them.

def preview(folder):
    import legendy_gui as gui
    import legendy_gui_alchemist
    import legendy_gui_revival
    global G
    G = gui
    register()
    os.makedirs(folder, exist_ok=True)
    shots = [(index, painter.__name__[7:], painter, PREVIEW_FILL.get(index, [])) for index, painter in sorted(WINDOWS.items())]
    shots.append((EGG, "egg_locked", window_egg, [lambda image: _egg_fill(image, "need")]))
    shots.append((EGG, "egg_ready", window_egg, [lambda image: _egg_fill(image, "ready")]))
    shots.append((EGG, "egg_full", window_egg, [lambda image: _egg_fill(image, "full")]))
    shots += [(index, name, WINDOWS[index], [fill]) for index, name, fill in legendy_gui_alchemist.SHOTS + legendy_gui_revival.SHOTS]
    for index, name, painter, fills in shots:
        image = painter()
        for fill in fills:
            fill(image)
        out = Image.new("RGBA", (image.width + 40, image.height + 40), rgb("#3a3a3a"))
        out.alpha_composite(image, (20, 20))
        out.save(os.path.join(folder, f"menu_{index:02d}_{name}.png"))


def _home_fill(image):
    draw_digits(image, "12345", W - 11, 0, "#F6C453", "right")
    draw_digits(image, "12/50", W - 11, 1, "#F6C453", "right")
    overlay(image, "lock", 47)
    item(image, 45, G.nav_icon("back"))
    item(image, 52, fit_square(pic_book("#3a5aa8")))
    item(image, 53, G.nav_icon("close"))


def item(image, slot, picture):
    """Draws an item icon (32x32 texture = 16 GUI px) into a slot, as the game would."""
    x, y = G.slot_xy(slot)
    pic = picture.resize((s(16), s(16)), Image.NEAREST) if picture.size != (s(16), s(16)) else picture
    image.alpha_composite(pic, (s(x + 1), s(y + 1)))


def overlay(image, name, x):
    painter, top = OVERLAYS[name]
    image.alpha_composite(painter(), (s(x), s(top)))


def _stats_fill(image):
    values = ["37/50", "35/50", "88/165", "3", "\u25c612450", "6/20", "14", "2380"]
    for (first, label, picture), value in zip(STAT_CARDS, values):
        x1 = box_of(first, first + 3)[2]
        draw_small(image, value, x1 - 5, 3 + first // 9, "#F6C453" if "\u25c6" in value else "#F1F5FF", "right")


def _egg_fill(image, state="short"):
    t = ImageDraw.Draw(image)
    G.text(t, (10, 10), "50 • Jajo Zaćmienia", 6, "#F1F5FF", anchor="lm")
    draw_digits(image, "2/7", 167, 12, "#F6C453", "right")
    item(image, 0, G.nav_icon("previous").resize((32, 32), Image.NEAREST))
    item(image, 8, G.nav_icon("next").resize((32, 32), Image.NEAREST))
    item(image, 1, fit_square(pic_gem("#7FD4FF")))
    overlay(image, "region2", 44)
    draw_digits(image, "1024", 148, 1, "#F6C453", "right")
    put(image, pic_egg("#f0c070", "#a8722a"), (25, 56), 26, 28)
    for i, slot in enumerate(EGG_RESULTS):
        item(image, slot, icon_node("done" if i < 2 else "locked"))
    for i, v in enumerate(["28", "28", "15", "15", "10", "3.1", "0.9"]):
        draw_digits(image, v, slot_center(EGG_RESULTS[i])[0], 3, TIER[i], "center")
    draw_small(image, "17/30", 163, 1, "#F6C453", "right")
    for k in range(5):
        overlay(image, "pip", 66 + k * 10)
    draw_digits(image, "\u25c61520", 25, 4, "#F6C453", "center")
    for (a, b), v, c in (((36, 38), "\u25c6116", "#64E99B"), ((39, 41), "\u25c66080", "#64E99B"), ((42, 44), "\u25c61160", "#FF6464")):
        if state != "need" and c == "#64E99B":
            overlay(image, {36: "hatch1", 39: "hatch4", 42: "hatch10"}[a], 8 + (a % 9) * 18)
        draw_digits(image, v, 7 + (a % 9) * 18 + (b - a + 1) * 18 - 4, 5, "#F1F5FF" if c == "#64E99B" else c, "right")
    if state == "need":
        overlay(image, "egg_need", 27)
        draw_digits(image, "12", 83, 6, "#FFB454")
    elif state == "short":
        overlay(image, "egg_short", 27)
        draw_digits(image, "\u25c6450", 72, 6, "#FFB454")
    elif state == "full":
        overlay(image, "egg_full", 27)
    else:
        overlay(image, "egg_ready", 27)
        draw_digits(image, "\u25c615200", 104, 6, "#F6C453")


def _travel_fill(image):
    item(image, 11, pic_egg("#f0c070", "#a8722a").resize((32, 32)))
    item(image, 15, fit_square(pic_gem("#7FD4FF")))
    for i, slot in enumerate(HATCH_TRAVEL_REGIONS):
        item(image, slot, fit_square(pic_gem(REGION_COLORS[i])))


def _result_fill(image):
    G.text(ImageDraw.Draw(image), (10, 10), "Lis Wiecznej Zimy", 6, "#5AA9FF", anchor="lm")
    put(image, pic_hero(), (34, 54), 24, 28)
    for slot in (13, 14, 15, 32, 33, 34):
        item(image, slot, fit_square(pic_hero()))
    draw_digits(image, "24", 57, 4, "#F6C453", "right")
    overlay(image, "again", 44)
    draw_small(image, "\u25c6116", 70, 7, "#F1F5FF", "center")
    draw_digits(image, "1024", 127, 6, "#F6C453", "right")


def _hatchery_fill(image):
    G.text(ImageDraw.Draw(image), (40, 10), "Złote Wydmy", 6, "#F1F5FF", anchor="lm")
    for i, slot in enumerate(HATCHERY_EGGS + [HATCHERY_RAINBOW]):
        x0, y0, x1, _ = box_of(slot - 9, slot + 2)
        put(image, pic_egg() if i < 4 else pic_egg("#555C70", "#3A4054"), (x0 + 18, y0 + 17), 22, 27)
        if i > 4:
            continue
        low = slot > 26
        draw_small(image, str(46 + i), x1 - 4, 6 if low else 4, "#F1F5FF" if i < 4 else "#9AA8C4", "right")
        draw_small(image, "5/7", x1 - 4, 11 if low else 0, "#F6C453", "right")
        draw_small(image, "1520", x1 - 4, 7 if low else 5, "#64E99B" if i < 4 else "#9AA8C4", "right")


PREVIEW_FILL = {HOME: [_home_fill], STATS: [_stats_fill], EGG: [_egg_fill],
                HATCHERY: [_hatchery_fill], HATCH_TRAVEL: [_travel_fill],
                HATCH_RESULT: [_result_fill]}

if __name__ == "__main__":
    if len(sys.argv) >= 3 and sys.argv[1] == "preview":
        preview(sys.argv[2])
    else:
        print(__doc__)
