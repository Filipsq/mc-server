"""Legends companion menus (area "team"): the collection window, the synergy card and their overlays.

Font block U+E400..U+E7FF of ``mchosting:legendy_gui`` and item icons ``mchosting:legendy/ui/team/<name>``.
Window 0 is "Pomocnicy" (team, active synergies, collection), window 1 is "Synergie" (one companion's card).
Live parts are overlay glyphs that Java draws in the title behind the items (see ``CompanionScreen.java``):
digits, synergy chips, slot frames. Every overlay keeps one almost invisible pixel in its last column, so the
game gives it exactly the advance ``width + 1`` that Java counts with.

Slot layout (6 row chest, slot = row * 9 + column), the same numbers as in CompanionScreen:

    window 0  row 0: team cards 1 3 5 7, info 0, team power 8
              row 1: "SYNERGIE" plate 9-10, chips 11-12 13-14 15-16, all synergies 17
              rows 2-4: collection 18..44 (27 per page)
              row 5: 45 back, 46 filter, 47 previous, 48 sort, 49 menu, 50 page, 51 next, 52 duo trade, 53 close
    window 1  row 0: team cards as above
              row 1: companion 9, element plate 10-11, actions 12..16, stats 17
              row 2: "TRIO" plate 18-19, members 20-22, effect 24, state 25-26
              row 3: "PARA" plate 27-28, pair 29, partners 30-33, state 34-35
              row 4: "PASUJĄ" plate 36-37, same element 38-44
              row 5: 45 back, 47 previous companion, 49 menu, 51 next companion, 53 close
"""
import math

from PIL import Image, ImageDraw, ImageFilter

G = None  # the shared module legendy_gui, set by build()
AREA = "team"
BASE = 0xE400

TEAM_SLOTS = (1, 3, 5, 7)
CHIP_SLOTS = (11, 13, 15)
ELEMENTS = ("fire", "wind", "water", "storm", "ice", "shadow")  # order of Affinity in Java
ELEMENT_NAMES = ("OGIEŃ", "WIATR", "WODA", "PIORUN", "LÓD", "CIEŃ")
ELEMENT_COLORS = {  # main, light, dark
    "fire": ("#FF7A1A", "#FFD24A", "#B8321E"),
    "wind": ("#7DF2D0", "#EEFAF6", "#2F9C82"),
    "water": ("#4AC8F0", "#C8F8FF", "#1E6FB0"),
    "storm": ("#FFE64A", "#FFF8C0", "#B07A10"),
    "ice": ("#8FD8FF", "#F0FCFF", "#3C8CC8"),
    "shadow": ("#A66AFF", "#E0C8FF", "#4A2E7A"),
}
PAIRS = (("tornado", "fire", "wind"), ("chain", "water", "storm"), ("eclipse", "ice", "shadow"))

# Overlay code points (Java: CompanionScreen). Counted down from the top of the block.
DIGITS_GOLD = 0xE7F0      # 0-9 then '/', header, gold (team count)
DIGITS_WHITE = 0xE7E0     # 0-9 then '/', header, white (collection count)
DIGITS_SMALL = 0xE7D0     # 0-9 then '/', bottom row (page)
TEAM_CHECK = 0xE7CF       # the ✓ badge of a team card
FRAMES = 0xE780           # + state * 8 + row (rows 0..4)
FRAME_STATES = ("equipped", "selected", "swap", "loss", "gain", "match", "available", "unknown")
CHIPS = 0xE760            # + element * 3 + (count 1, 2, 3+)
PAIR_CHIPS = 0xE772       # + pair
PLATES = 0xE740           # + element: window 1 element plate
STATES = 0xE748           # + line * 3 + state (active, available, locked); line 0 = trio row, 1 = pair row

HEADER_COUNT_X = 74       # GUI x of the collection count digits
HEADER_TEAM_X = 154       # GUI x of the team count digits
DIGIT_W = 4               # every digit glyph is 4 wide, advance 5


def _c(value, alpha=255):
    return G.rgb(value, alpha)


def slot_xy(slot):
    return G.slot_xy(slot)


def S(v):
    return G.s(v)


# ------------------------------------------------------------------------------------------- icons

def element_symbol(kind, size=32):
    """The element's symbol, drawn at ``size`` px (transparent background)."""
    main, light, dark = (_c(v) for v in ELEMENT_COLORS[kind])
    k = size / 32
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    def P(points):
        return [(x * k, y * k) for x, y in points]

    if kind == "fire":
        d.polygon(P([(16, 2), (24, 12), (26, 20), (23, 27), (16, 30), (9, 27), (6, 20), (9, 13), (12, 17)]), fill=dark)
        d.polygon(P([(16, 6), (22, 14), (23, 21), (20, 26), (16, 28), (12, 26), (9, 21), (11, 16), (13, 19)]), fill=main)
        d.polygon(P([(16, 13), (20, 19), (19, 24), (16, 26), (13, 24), (12, 20)]), fill=light)
    elif kind == "wind":
        for y, x0, x1, r in ((8, 4, 22, 5), (16, 2, 26, 4), (24, 6, 20, 4)):
            d.line(P([(x0, y), (x1, y)]), fill=dark, width=round(5 * k))
            d.line(P([(x0, y), (x1, y)]), fill=main, width=round(3 * k))
            d.arc(P([(x1 - r, y - 2 * r), (x1 + r, y)]), -90, 150, fill=main, width=round(3 * k))
        d.line(P([(8, 16), (14, 16)]), fill=light, width=round(2 * k))
    elif kind == "water":
        d.polygon(P([(16, 2), (24, 16), (8, 16)]), fill=dark)
        d.ellipse(P([(7, 11), (25, 29)]), fill=dark)
        d.polygon(P([(16, 5), (22, 16), (10, 16)]), fill=main)
        d.ellipse(P([(9, 13), (23, 27)]), fill=main)
        d.ellipse(P([(11, 16), (15, 22)]), fill=light)
    elif kind == "storm":
        bolt = [(19, 2), (8, 17), (15, 17), (11, 30), (25, 12), (17, 12), (22, 2)]
        d.polygon(P(bolt), fill=dark)
        inner = [(18.5, 5), (11, 15.5), (17, 15.5), (14, 25), (22, 13.5), (15, 13.5), (19.5, 5)]
        d.polygon(P(inner), fill=main)
        d.line(P([(18, 6), (13, 14)]), fill=light, width=max(1, round(1.5 * k)))
    elif kind == "ice":
        for a in range(6):
            ang = a * math.pi / 3
            x, y = 16 + 13 * math.cos(ang), 16 + 13 * math.sin(ang)
            d.line(P([(16, 16), (x, y)]), fill=dark, width=round(5 * k))
        for a in range(6):
            ang = a * math.pi / 3
            x, y = 16 + 12 * math.cos(ang), 16 + 12 * math.sin(ang)
            d.line(P([(16, 16), (x, y)]), fill=main, width=round(2.5 * k))
            for side in (-1, 1):
                bx, by = 16 + 7 * math.cos(ang), 16 + 7 * math.sin(ang)
                tx, ty = bx + 4.5 * math.cos(ang + side * 0.9), by + 4.5 * math.sin(ang + side * 0.9)
                d.line(P([(bx, by), (tx, ty)]), fill=light, width=round(2 * k))
        d.ellipse(P([(13, 13), (19, 19)]), fill=light)
    elif kind == "shadow":
        d.ellipse(P([(3, 3), (29, 29)]), fill=dark)
        d.ellipse(P([(5, 5), (27, 27)]), fill=main)
        d.ellipse(P([(10, 2), (32, 24)]), fill=(0, 0, 0, 0))
        d.ellipse(P([(12, 4), (30, 22)]), fill=(0, 0, 0, 0))
        # A small eye in the dark half.
        d.ellipse(P([(17, 14), (27, 22)]), fill=dark)
        d.ellipse(P([(20, 16), (24, 20)]), fill=light)
    return img


def badge(fill, outline, size=32):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((1, 2, size - 2, size - 1), radius=6, fill=_c(G.BG_DEEP))
    d.rounded_rectangle((1, 1, size - 2, size - 3), radius=6, fill=_c(fill), outline=_c(outline), width=2)
    return img, d


def element_icon(kind):
    img, d = badge(G.PANEL, ELEMENT_COLORS[kind][0])
    sym = element_symbol(kind, 26)
    img.alpha_composite(sym, (3, 2))
    return img


def pair_icon(a, b):
    img, d = badge(G.PANEL_HI, G.GOLD)
    img.alpha_composite(element_symbol(a, 17), (1, 5))
    img.alpha_composite(element_symbol(b, 17), (13, 9))
    d.line((14, 4, 18, 4), fill=_c(G.GOLD), width=2)
    d.line((16, 2, 16, 6), fill=_c(G.GOLD), width=2)
    return img


def glyph_icon(draw_fn, fill=None, outline=None):
    img, d = badge(fill or G.PANEL, outline or G.GOLD)
    draw_fn(d, img)
    return img


def _plus(d, color, w=4):
    d.line((16, 8, 16, 23), fill=color, width=w)
    d.line((8, 15, 24, 15), fill=color, width=w)


def icons():
    gold, text, ok, err, info, muted = (_c(v) for v in (G.GOLD, G.TEXT, G.SUCCESS, G.ERROR, G.INFO, G.MUTED))
    out = {}
    for kind in ELEMENTS:
        out["el_" + kind] = element_icon(kind)
    for name, a, b in PAIRS:
        out["pair_" + name] = pair_icon(a, b)

    # Empty team place: a dashed card with a plus.
    add = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(add)
    for i in range(0, 28, 5):
        for x0, y0, x1, y1 in ((2 + i, 2, 4 + i, 3), (2 + i, 28, 4 + i, 29), (2, 2 + i, 3, 4 + i), (28, 2 + i, 29, 4 + i)):
            d.rectangle((x0, y0, x1, y1), fill=_c(G.TURQUOISE, 200))
    d.line((16, 9, 16, 22), fill=_c(G.TURQUOISE), width=4)
    d.line((10, 15, 22, 15), fill=_c(G.TURQUOISE), width=4)
    out["add"] = add

    out["remove"] = glyph_icon(lambda d, i: d.line((8, 15, 24, 15), fill=err, width=5), "#4A1E2A", G.ERROR)

    def swap(d, i):
        d.line((7, 11, 23, 11), fill=gold, width=3)
        d.polygon([(25, 11), (19, 6), (19, 16)], fill=gold)
        d.line((9, 20, 25, 20), fill=text, width=3)
        d.polygon([(6, 20), (12, 15), (12, 25)], fill=text)
    out["swap"] = glyph_icon(swap, G.PANEL, G.GOLD)
    out["swap_on"] = glyph_icon(swap, "#5A2430", G.ERROR)

    def evolve(d, i, color=gold, arrow=ok):
        pts = []
        for k in range(10):
            r = 10 if k % 2 == 0 else 4.2
            a = -math.pi / 2 + k * math.pi / 5
            pts.append((16 + r * math.cos(a), 16 + r * math.sin(a)))
        d.polygon(pts, fill=color)
        d.polygon([(25, 4), (29, 9), (21, 9)], fill=arrow)
        d.rectangle((24, 9, 26, 13), fill=arrow)
    out["evolve"] = glyph_icon(evolve, G.PANEL, G.GOLD)
    out["evolve_max"] = glyph_icon(lambda d, i: evolve(d, i, gold, gold), "#3A3420", G.GOLD)
    out["evolve_locked"] = glyph_icon(lambda d, i: evolve(d, i, _c(G.LOCKED), _c(G.LOCKED)), "#1C2232", G.LOCKED)

    def merge(d, i):
        for x0, y0 in ((5, 5), (5, 17)):
            d.rounded_rectangle((x0, y0, x0 + 8, y0 + 9), radius=2, fill=info, outline=_c(G.BG_DEEP))
        d.line((14, 10, 18, 15), fill=text, width=2)
        d.line((14, 22, 18, 17), fill=text, width=2)
        pts = []
        for k in range(10):
            r = 6.5 if k % 2 == 0 else 2.8
            a = -math.pi / 2 + k * math.pi / 5
            pts.append((23 + r * math.cos(a), 16 + r * math.sin(a)))
        d.polygon(pts, fill=gold)
    out["merge"] = glyph_icon(merge, G.PANEL, G.INFO)
    gray = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    gray = glyph_icon(merge, "#1C2232", G.LOCKED)
    out["merge_off"] = Image.merge("RGBA", (*gray.convert("LA").convert("RGB").split(), gray.getchannel("A")))

    def trade(d, i, a=ok, b=gold):
        d.line((6, 10, 22, 10), fill=a, width=3)
        d.polygon([(26, 10), (20, 5), (20, 15)], fill=a)
        d.line((10, 21, 26, 21), fill=b, width=3)
        d.polygon([(6, 21), (12, 16), (12, 26)], fill=b)
    out["trade"] = glyph_icon(trade, "#173E34", G.SUCCESS)
    out["trade_off"] = glyph_icon(lambda d, i: trade(d, i, muted, muted), "#1C2232", G.LOCKED)

    out["info"] = glyph_icon(lambda d, i: _text_icon(d, "?", gold), G.PANEL, G.TURQUOISE)

    def power(d, i):
        d.line((8, 24, 23, 9), fill=text, width=4)
        d.polygon([(21, 6), (27, 5), (26, 11)], fill=text)
        d.line((7, 17, 15, 25), fill=gold, width=3)
        d.line((6, 26, 9, 23), fill=_c(G.GOLD_DARK), width=3)
    out["power"] = glyph_icon(power, G.PANEL, G.GOLD)

    def shield(d, i):
        d.polygon([(16, 5), (26, 9), (24, 20), (16, 27), (8, 20), (6, 9)], fill=gold)
        d.polygon([(16, 8), (23, 11), (21, 19), (16, 24)], fill=_c(G.GOLD_DARK))
        d.line((12, 15, 15, 19, 21, 11), fill=_c(G.BG_DEEP), width=3)
    out["team"] = glyph_icon(shield, G.PANEL, G.TURQUOISE)

    def star_info(d, i):
        for (x, y, r) in ((11, 12, 6), (21, 20, 6)):
            pts = []
            for k in range(8):
                rr = r if k % 2 == 0 else r * 0.38
                a = -math.pi / 2 + k * math.pi / 4
                pts.append((x + rr * math.cos(a), y + rr * math.sin(a)))
            d.polygon(pts, fill=gold if x < 15 else _c(G.TURQUOISE))
    out["synergies"] = glyph_icon(star_info, G.PANEL, G.GOLD)

    # Trio and pair placeholders in the card.
    empty = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(empty)
    d.ellipse((7, 7, 24, 24), outline=_c(G.LOCKED), width=3)
    out["slot_empty"] = empty
    cand = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(cand)
    d.ellipse((5, 5, 26, 26), outline=gold, width=3)
    _plus(d, gold, 3)
    out["slot_open"] = cand

    # Filter tabs: the current filter's look.
    def grid(d, i):
        for gx in range(3):
            for gy in range(3):
                d.rectangle((7 + gx * 7, 6 + gy * 7, 11 + gx * 7, 10 + gy * 7), fill=text)
    out["filter_all"] = glyph_icon(grid, G.PANEL, G.TURQUOISE)
    out["filter_mine"] = glyph_icon(lambda d, i: d.line((8, 16, 14, 22, 25, 9), fill=ok, width=5), G.PANEL, G.TURQUOISE)
    out["filter_missing"] = glyph_icon(lambda d, i: _text_icon(d, "?", muted), G.PANEL, G.TURQUOISE)
    for kind in ELEMENTS:
        img, d = badge(G.PANEL, G.TURQUOISE)
        img.alpha_composite(element_symbol(kind, 24), (4, 3))
        out["filter_" + kind] = img

    def bars(d, i, heights, color):
        for n, h in enumerate(heights):
            d.rectangle((7 + n * 7, 25 - h, 11 + n * 7, 25), fill=color)
    out["sort_owned"] = glyph_icon(lambda d, i: (bars(d, i, (16, 10, 4), ok)), G.PANEL, G.GOLD)
    out["sort_power"] = glyph_icon(lambda d, i: (power(d, i)), G.PANEL, G.GOLD)

    def gem(d, i):
        d.polygon([(9, 11), (13, 6), (19, 6), (23, 11), (16, 26)], fill=_c("#FF67C9"))
        d.polygon([(9, 11), (23, 11), (16, 26)], fill=_c("#C03A90"))
        d.line((13, 6, 16, 11, 19, 6), fill=_c("#FFD0EE"), width=1)
    out["sort_rarity"] = glyph_icon(gem, G.PANEL, G.GOLD)
    out["sort_number"] = glyph_icon(lambda d, i: _text_icon(d, "#", text), G.PANEL, G.GOLD)
    return out


def _text_icon(d, value, color):
    from PIL import ImageFont
    f = ImageFont.truetype(G._FONT_FILE or G._find_font(), 20)
    d.text((16, 15), value, font=f, anchor="mm", fill=_c(G.BG_DEEP))
    d.text((15, 14), value, font=f, anchor="mm", fill=color)


# ------------------------------------------------------------------------------------------- overlays

def _mark(img):
    """Keeps the last column 'used' (alpha 1) so the glyph's advance is its full width + 1."""
    img.putpixel((img.width - 1, 0), (0, 0, 0, 1))
    return img


def _glyph(char, name, img, height, top):
    # The game reads height and ascent as whole numbers and refuses an ascent above the height.
    assert isinstance(top, int) and isinstance(height, int) and 13 - top <= height, (name, top, height)
    assert img.size == (S(img.width / G.SCALE), S(height)), (name, img.size)
    G.glyph(AREA, char, name, _mark(img), height, 13 - top)


def digits(base, name, color, height, top, size):
    for i, ch in enumerate("0123456789/"):
        img = Image.new("RGBA", (S(DIGIT_W), S(height)), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        f = G.font(size)
        cx, cy = S(DIGIT_W) / 2, S(height) / 2
        d.text((cx + G.SCALE / 2, cy + G.SCALE / 2), ch, font=f, anchor="mm", fill=_c(G.BG_DEEP))
        d.text((cx, cy), ch, font=f, anchor="mm", fill=_c(color))
        _glyph(base + i, f"{name}_{i}", img, height, top)


def frame_image(state):
    """A 20x20 frame drawn 1 px around a slot well (behind the item)."""
    img = Image.new("RGBA", (S(20), S(20)), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    color = {
        "equipped": G.SUCCESS, "selected": G.TURQUOISE, "swap": G.GOLD, "loss": G.ERROR, "gain": G.SUCCESS,
        "match": G.INFO, "available": G.GOLD, "unknown": G.LOCKED,
    }[state]
    if state == "unknown":
        # A lighter well: the dark silhouette of an undiscovered companion reads on it.
        d.rounded_rectangle((S(1), S(1), S(19) - 1, S(19) - 1), radius=S(2), fill=_c("#3A4660"),
                            outline=_c("#58647E"), width=G.SCALE)
        d.rounded_rectangle((S(3), S(3), S(17) - 1, S(17) - 1), radius=S(2), fill=_c("#46536E"))
        return img
    glow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.rounded_rectangle((0, 0, S(20) - 1, S(20) - 1), radius=S(3), outline=_c(color, 150), width=S(2))
    img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(2)))
    d.rounded_rectangle((S(2), S(2), S(18) - 1, S(18) - 1), radius=S(2), fill=_c(color, 38))
    d.rounded_rectangle((0, 0, S(20) - 1, S(20) - 1), radius=S(3), outline=_c(color),
                        width=S(1.5) if state == "selected" else G.SCALE)
    # The corner symbol, so the state never depends on colour alone.
    sym = {"equipped": "check", "gain": "plus", "loss": "cross", "swap": "swap", "match": "dot",
           "available": "ring", "selected": None}[state]
    if sym:
        x0, y0 = S(13), S(13)
        d.ellipse((x0, y0, x0 + S(7) - 1, y0 + S(7) - 1), fill=_c(color), outline=_c(G.BG_DEEP), width=1)
        cx, cy = x0 + S(3.5), y0 + S(3.5)
        bg = _c(G.BG_DEEP)
        if sym == "check":
            d.line((cx - 4, cy, cx - 1, cy + 3, cx + 4, cy - 3), fill=bg, width=2)
        elif sym == "plus":
            d.line((cx - 4, cy, cx + 4, cy), fill=bg, width=2)
            d.line((cx, cy - 4, cx, cy + 4), fill=bg, width=2)
        elif sym == "cross":
            d.line((cx - 3, cy - 3, cx + 3, cy + 3), fill=bg, width=2)
            d.line((cx + 3, cy - 3, cx - 3, cy + 3), fill=bg, width=2)
        elif sym == "swap":
            d.line((cx - 4, cy - 2, cx + 4, cy - 2), fill=bg, width=2)
            d.line((cx - 4, cy + 2, cx + 4, cy + 2), fill=bg, width=2)
        elif sym == "dot":
            d.polygon([(cx, cy - 4), (cx + 4, cy), (cx, cy + 4), (cx - 4, cy)], fill=bg)
        elif sym == "ring":
            d.ellipse((cx - 3, cy - 3, cx + 3, cy + 3), outline=bg, width=2)
    return img


def team_check():
    """The ✓ badge at the lower right of a filled team card (drawn 7x7 at the card's corner)."""
    img = Image.new("RGBA", (S(8), S(8)), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse((0, 0, S(8) - 1, S(8) - 1), fill=_c(G.SUCCESS), outline=_c(G.BG_DEEP), width=2)
    d.line((4, 8, 7, 11, 12, 5), fill=_c(G.BG_DEEP), width=3)
    return img


def chip(fill, outline, draw_content):
    img = Image.new("RGBA", (S(34), S(14)), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((0, S(1), S(34) - 1, S(14) - 1), radius=S(3), fill=_c(G.BG_DEEP))
    d.rounded_rectangle((0, 0, S(34) - 1, S(13) - 1), radius=S(3), fill=_c(fill), outline=_c(outline), width=G.SCALE)
    draw_content(img, d)
    return img


def element_chip(kind, level):
    """'[symbol] 2/3' chip; level 0..2 = 1, 2, 3+ companions of the element."""
    active = level == 2
    main = ELEMENT_COLORS[kind][0]

    def content(img, d):
        img.alpha_composite(element_symbol(kind, S(11)), (S(1.5), S(1)))
        label = "3/3" if active else f"{level + 1}/3"
        G.text(d, (21 if active else 22.5, 6.5), label, 6, G.SUCCESS if active else G.TEXT)
        if active:
            d.line((S(28.5), S(7), S(30), S(9), S(32.5), S(4)), fill=_c(G.SUCCESS), width=G.SCALE)

    return chip("#173E34" if active else G.PANEL, G.SUCCESS if active else main, content)


def pair_chip(name, a, b):
    def content(img, d):
        img.alpha_composite(element_symbol(a, S(10)), (S(1.5), S(1.5)))
        G.text(d, (13.5, 6.5), "+", 5.5, G.GOLD)
        img.alpha_composite(element_symbol(b, S(10)), (S(15), S(1.5)))
        d.line((S(27), S(7), S(28.5), S(9), S(31.5), S(4)), fill=_c(G.SUCCESS), width=G.SCALE)

    return chip("#173E34", G.SUCCESS, content)


def plate(kind, index):
    main = ELEMENT_COLORS[kind][0]

    def content(img, d):
        img.alpha_composite(element_symbol(kind, S(11)), (S(1), S(1)))
        G.fit_text(d, (11, 0, 34, 13), ELEMENT_NAMES[index], 5.5, main, min_size=3.5)

    return chip(G.PANEL, main, content)


def state_chip(state):
    color, word, fill = {
        "active": (G.SUCCESS, "✓ AKTYWNE", "#173E34"),
        "available": (G.GOLD, "○ MOŻLIWE", "#3A3420"),
        "locked": (G.MUTED, "✗ BRAK", "#262C3C"),
    }[state]

    def content(img, d):
        G.fit_text(d, (0, 0, 34, 13), word, 5, color, min_size=3.5)

    return chip(fill, color, content)


def overlays():
    digits(DIGITS_GOLD, "dg", G.GOLD, 8, 5, 6)
    digits(DIGITS_WHITE, "dw", G.TEXT, 8, 5, 6)
    digits(DIGITS_SMALL, "ds", G.TEXT, 7, slot_xy(50)[1] + 6, 5)
    _glyph(TEAM_CHECK, "check", team_check(), 8, slot_xy(1)[1] + 11)
    for s_index, state in enumerate(FRAME_STATES):
        img = frame_image(state)
        for row in range(5):
            _glyph(FRAMES + s_index * 8 + row, f"frame_{state}_{row}", img, 20, 16 + 18 * row)
    top_row1 = slot_xy(9)[1] + 2
    for e, kind in enumerate(ELEMENTS):
        for level in range(3):
            _glyph(CHIPS + e * 3 + level, f"chip_{kind}_{level}", element_chip(kind, level), 14, top_row1)
        _glyph(PLATES + e, f"plate_{kind}", plate(kind, e), 14, top_row1)
    for p, (name, a, b) in enumerate(PAIRS):
        _glyph(PAIR_CHIPS + p, f"pair_{name}", pair_chip(name, a, b), 14, top_row1)
    for line in range(2):
        top = slot_xy(18 + 9 * line)[1] + 2
        for st, state in enumerate(("active", "available", "locked")):
            _glyph(STATES + line * 3 + st, f"state_{line}_{state}", state_chip(state), 14, top)


# ------------------------------------------------------------------------------------------- windows

def _rr(d, box, radius, **kw):
    x0, y0, x1, y1 = box
    d.rounded_rectangle((S(x0), S(y0), S(x1) - 1, S(y1) - 1), radius=S(radius), **kw)


def backdrop(image):
    """A faint diamond lattice and a vignette over the top part, so the background is not a flat fill."""
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    w, h = image.size
    top = S(134)
    for k in range(-h, w + h, S(12)):
        d.line((k, 0, k + top, top), fill=_c(G.PANEL, 34), width=1)
        d.line((k, top, k + top, 0), fill=_c(G.PANEL, 34), width=1)
    shade = Image.new("L", image.size, 0)
    sd = ImageDraw.Draw(shade)
    sd.rectangle((S(3), S(3), w - S(3), top), fill=255)
    layer.putalpha(Image.composite(layer.getchannel("A"), Image.new("L", image.size, 0), shade))
    vignette = Image.new("RGBA", image.size, (0, 0, 0, 0))
    ImageDraw.Draw(vignette).rounded_rectangle((S(3), S(3), w - S(3), top), radius=S(4),
                                               outline=_c(G.BG_DEEP, 160), width=S(3))
    image.alpha_composite(layer)
    image.alpha_composite(vignette.filter(ImageFilter.GaussianBlur(S(2))))


def _gradient(size, top, bottom):
    w, h = size
    img = Image.new("RGBA", size)
    a, b = _c(top), _c(bottom)
    for y in range(h):
        t = y / max(1, h - 1)
        ImageDraw.Draw(img).line((0, y, w, y), fill=tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(4)))
    return img


def gradient_panel(image, box, top, bottom, outline, radius=3):
    x0, y0, x1, y1 = (S(v) for v in box)
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((x0, y0, x1 - 1, y1 - 1), radius=S(radius), fill=255)
    fill = Image.new("RGBA", image.size, (0, 0, 0, 0))
    fill.paste(_gradient((x1 - x0, y1 - y0), top, bottom), (x0, y0))
    image.paste(fill, (0, 0), mask)
    ImageDraw.Draw(image).rounded_rectangle((x0, y0, x1 - 1, y1 - 1), radius=S(radius), outline=_c(outline),
                                            width=G.SCALE)


def diamond(d, x, y, r=2, color=None):
    d.polygon([(S(x), S(y - r)), (S(x + r), S(y)), (S(x), S(y + r)), (S(x - r), S(y))], fill=_c(color or G.GOLD))


def header(image, title):
    backdrop(image)
    gradient_panel(image, (4, 3, 172, 15), G.PANEL_HI, G.PANEL, G.TURQUOISE)
    d = ImageDraw.Draw(image)
    d.line((S(6), S(13.5), S(170), S(13.5)), fill=_c(G.GOLD_DARK, 140), width=1)
    G.text(d, (9, 9), title, 7, G.TEXT, anchor="lm")
    # Team count: "DRUŻYNA" then gold digits (Java) at HEADER_TEAM_X.
    G.text(d, (HEADER_TEAM_X - 2, 9.2), "DRUŻYNA", 5, G.GOLD, anchor="rm")


def team_panel(image, info=True):
    gradient_panel(image, (4, 15, 172, 54), "#15334C", "#0D1F33", G.GOLD_DARK)
    d = ImageDraw.Draw(image)
    for x, y in ((6, 17), (170, 17), (6, 52), (170, 52)):
        diamond(d, x, y, 1.5)
    # Soft glow behind every card.
    glow = Image.new("RGBA", image.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    for slot in TEAM_SLOTS:
        x, y = slot_xy(slot)
        gd.ellipse((S(x - 5), S(y - 3), S(x + 23), S(y + 21)), fill=_c(G.TURQUOISE, 60))
    image.alpha_composite(glow.filter(ImageFilter.GaussianBlur(S(3))))
    d = ImageDraw.Draw(image)
    # Thin gold line linking the cards.
    y_mid = slot_xy(1)[1] + 9
    d.line((S(slot_xy(1)[0]), S(y_mid), S(slot_xy(7)[0] + 18), S(y_mid)), fill=_c(G.GOLD_DARK), width=G.SCALE)
    for n, slot in enumerate(TEAM_SLOTS):
        x, y = slot_xy(slot)
        _rr(d, (x - 1, y - 1, x + 19, y + 19), 3, fill=_c(G.GOLD_DARK))
        _rr(d, (x - 1, y - 1, x + 19, y + 18), 3, fill=_c(G.GOLD))
        _rr(d, (x, y, x + 18, y + 18), 2, fill=_c("#16314A"))
        _rr(d, (x + 1, y + 1, x + 17, y + 9), 2, fill=_c("#1D3E58"))
        # Slot number (the companion's place; hotbar key = number + 1).
        bx, by = x - 4, y + 11
        d.ellipse((S(bx), S(by), S(bx + 8) - 1, S(by + 8) - 1), fill=_c(G.BG_DEEP), outline=_c(G.GOLD), width=G.SCALE)
        G.text(d, (bx + 4, by + 4), str(n + 1), 5, G.GOLD)
    for slot in (0, 8) if info else (8,):
        x, y = slot_xy(slot)
        G.well(d, x, y, fill="#13293F", outline="#2C4766")


def synergy_strip(image):
    d = ImageDraw.Draw(image)
    x, y = slot_xy(9)
    _rr(d, (x + 1, y + 2, x + 35, y + 16), 3, fill=_c(G.PANEL_HI), outline=_c(G.GOLD), width=G.SCALE)
    G.fit_text(d, (x + 1, y + 2, x + 35, y + 15), "SYNERGIE", 5.5, G.GOLD, min_size=4)
    for slot in CHIP_SLOTS:
        cx, cy = slot_xy(slot)
        box = (cx + 1, cy + 2, cx + 35, cy + 15)
        for i in range(0, 34, 4):  # dashed empty chip
            d.rectangle((S(box[0] + i), S(box[1]), S(box[0] + i + 2) - 1, S(box[1]) + 1), fill=_c(G.LOCKED))
            d.rectangle((S(box[0] + i), S(box[3]) - 2, S(box[0] + i + 2) - 1, S(box[3]) - 1), fill=_c(G.LOCKED))
    x, y = slot_xy(17)
    G.well(d, x, y, fill="#13293F", outline="#2C4766")


def collection(image, first=18, rows=3):
    d = ImageDraw.Draw(image)
    x0, y0 = slot_xy(first)
    _rr(d, (4, y0 - 0.5, 172, y0 + 18 * rows + 1), 3, fill=_c("#0C1628"), outline=_c("#22385A"), width=G.SCALE)
    for slot in range(first, first + 9 * rows):
        x, y = slot_xy(slot)
        G.well(d, x, y, fill="#15243A", outline="#2A3D5E")


def bottom_row(image, buttons, dim=()):
    d = ImageDraw.Draw(image)
    x0, y0 = slot_xy(45)
    _rr(d, (4, y0 - 1, 172, y0 + 19), 3, fill=_c(G.BG_DEEP), outline=_c(G.GOLD_DARK), width=G.SCALE)
    for slot in buttons:
        x, y = slot_xy(slot)
        G.well(d, x, y, fill=G.PANEL, outline=G.GOLD_DARK)
    for slot in dim:
        x, y = slot_xy(slot)
        G.well(d, x, y, fill="#101A2C", outline="#1E2A40")


def page_plate(image):
    d = ImageDraw.Draw(image)
    x, y = slot_xy(50)
    _rr(d, (x, y + 1, x + 18, y + 17), 3, fill=_c("#0E2236"), outline=_c(G.TURQUOISE, 160), width=G.SCALE)


def window_collection():
    image = G.canvas()
    header(image, "POMOCNICY")
    d = ImageDraw.Draw(image)
    # Collection count: a small book before the digits.
    bx = HEADER_COUNT_X - 10
    _rr(d, (bx, 5.5, bx + 7, 12.5), 1, fill=_c(G.TURQUOISE))
    d.line((S(bx + 3.5), S(5.5), S(bx + 3.5), S(12.5)), fill=_c(G.BG_DEEP), width=G.SCALE)
    team_panel(image)
    synergy_strip(image)
    collection(image)
    bottom_row(image, (45, 46, 47, 48, 49, 51, 52, 53))
    page_plate(image)
    return image


def label_plate(d, slot, label, color=None):
    x, y = slot_xy(slot)
    _rr(d, (x + 1, y + 2, x + 35, y + 16), 3, fill=_c(G.PANEL_HI), outline=_c(color or G.GOLD), width=G.SCALE)
    G.fit_text(d, (x + 1, y + 2, x + 35, y + 15), label, 5.5, color or G.GOLD, min_size=3.5)


def window_card():
    image = G.canvas()
    header(image, "SYNERGIE")
    team_panel(image, info=False)
    d = ImageDraw.Draw(image)
    # Row 1: the companion on a pedestal, its element plate, actions and stats.
    x, y = slot_xy(9)
    glow = Image.new("RGBA", image.size, (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((S(x - 4), S(y - 2), S(x + 22), S(y + 20)), fill=_c(G.GOLD, 90))
    image.alpha_composite(glow.filter(ImageFilter.GaussianBlur(S(2.5))))
    d = ImageDraw.Draw(image)
    _rr(d, (x - 1, y, x + 19, y + 19), 3, fill=_c(G.TURQUOISE))
    _rr(d, (x, y + 1, x + 18, y + 18), 2, fill=_c("#16314A"))
    px, py = slot_xy(10)
    box = (px + 1, py + 2, px + 35, py + 15)
    _rr(d, box, 3, fill=_c(G.PANEL), outline=_c(G.LOCKED), width=G.SCALE)
    for slot in range(12, 17):
        bx, by = slot_xy(slot)
        G.well(d, bx, by, fill=G.PANEL, outline=G.GOLD_DARK)
    G.well(d, *slot_xy(17), fill="#13293F", outline="#2C4766")
    # Rows 2-4 in one panel with three labelled lines.
    collection_box = (4, slot_xy(18)[1] - 0.5, 172, slot_xy(36)[1] + 19)
    _rr(d, collection_box, 3, fill=_c("#0C1628"), outline=_c("#22385A"), width=G.SCALE)
    for row in (1, 2):
        yy = slot_xy(18 + 9 * row)[1]
        d.line((S(6), S(yy), S(170), S(yy)), fill=_c("#22385A"), width=1)
    label_plate(d, 18, "TRIO")
    for slot in (20, 21, 22):
        G.well(d, *slot_xy(slot), fill="#15243A", outline="#2A3D5E")
    ax, ay = slot_xy(23)
    d.polygon([(S(ax + 4), S(ay + 6)), (S(ax + 11), S(ay + 6)), (S(ax + 11), S(ay + 3)), (S(ax + 16), S(ay + 9)),
               (S(ax + 11), S(ay + 15)), (S(ax + 11), S(ay + 12)), (S(ax + 4), S(ay + 12))], fill=_c(G.GOLD_DARK))
    G.well(d, *slot_xy(24), fill=G.PANEL, outline=G.GOLD)
    label_plate(d, 27, "PARA")
    G.well(d, *slot_xy(29), fill=G.PANEL, outline=G.GOLD)
    for slot in (30, 31, 32, 33):
        G.well(d, *slot_xy(slot), fill="#15243A", outline="#2A3D5E")
    label_plate(d, 36, "PASUJĄ", G.INFO)
    for slot in range(38, 45):
        G.well(d, *slot_xy(slot), fill="#15243A", outline="#2A3D5E")
    for slot in (25, 34):  # state chip placeholders
        sx, sy = slot_xy(slot)
        _rr(d, (sx + 1, sy + 2, sx + 35, sy + 15), 3, fill=_c("#101A2C"), outline=_c("#1E2A40"), width=G.SCALE)
    bottom_row(image, (45, 47, 49, 51, 53), dim=(46, 48, 50, 52))
    return image


def build(gui):
    global G
    G = gui
    if G._FONT_FILE is None:
        G.font(5)  # resolves the font file
    G.window(AREA, 0, window_collection())
    G.window(AREA, 1, window_card())
    overlays()
    for name, image in icons().items():
        G.icon(AREA, name, image)


# ------------------------------------------------------------------------------------------- previews

def _capture():
    """Builds everything once without writing the pack; returns {file name: image} of glyphs and icons."""
    import legendy_gui
    shots = {}
    original = legendy_gui._save
    original_json = legendy_gui._json

    def keep(image, *parts):
        shots[parts[-1][:-4]] = image

    def keep_json(data, *parts):
        if parts[-1] == "legendy_gui.json":
            legendy_gui._last_providers = data["providers"]

    legendy_gui._save = keep
    legendy_gui._json = keep_json
    try:
        legendy_gui.build(None)
    finally:
        legendy_gui._save = original
        legendy_gui._json = original_json
    return legendy_gui, shots


def hero_render(name, size=32):
    import render3d
    try:
        model = render3d.load_model("mchosting:item/legendy/" + name)
    except FileNotFoundError:
        return Image.new("RGBA", (size, size))
    picture, _ = render3d.render(render3d.faces_of(model), size * 2, 25, 15, margin=0.12)
    return picture.resize((size, size), Image.LANCZOS)


class Title:
    """The title string exactly as CompanionScreen builds it (LegendStyle.title + overlay glyphs)."""

    def __init__(self, window):
        first = BASE + 4 * window
        self.chars = (_move(-8) + chr(first) + _move(-1) + chr(first + 1) + _move(-177) + chr(first + 2)
                      + _move(-1) + chr(first + 3) + _move(-176))
        self.pen = 1

    def glyph(self, code, x, width):
        self.chars += _move(x - self.pen) + chr(code)
        self.pen = x + width + 1

    def digits(self, base, value, x):
        for ch in value:
            self.glyph(base + (10 if ch == "/" else int(ch)), x, DIGIT_W)
            x += DIGIT_W + 1

    def frame(self, state, slot):
        self.glyph(FRAMES + FRAME_STATES.index(state) * 8 + slot // 9, 7 + slot % 9 * 18 - 1, 20)

    def chip(self, code, slot):
        self.glyph(code, 7 + slot % 9 * 18 + 1, 34)


def _move(distance):
    out, base, pixels, bit = "", 0xF801 if distance < 0 else 0xF811, abs(distance), 0
    while pixels:
        if pixels & 1:
            out += chr(base + bit)
        pixels >>= 1
        bit += 1
    return out


class Scene:
    """One window as the client draws it: the title run through the generated font, then the items."""

    def __init__(self, gui, shots, title):
        import json
        import os
        self.g, self.shots = gui, shots
        self.image = Image.new("RGBA", (S(G.W), S(G.H)), (0, 0, 0, 0))
        glyphs = {}
        for provider in gui._last_providers:
            if provider["type"] == "bitmap":
                name = provider["file"].rsplit("/", 1)[1][:-4]
                glyphs[provider["chars"][0]] = (name, provider["height"], provider["ascent"])
            elif provider["type"] == "space":
                spaces = provider["advances"]
        x = 8.0  # the title starts at GUI x 8, its top line at y 6 (ascent 7)
        for ch in title.chars:
            if ch in spaces:
                x += spaces[ch]
                continue
            name, height, ascent = glyphs[ch]
            img = shots[name]
            scale = height / img.height
            used = img.getbbox()
            width = 0
            alpha = img.getchannel("A")
            for col in range(img.width - 1, -1, -1):
                if alpha.crop((col, 0, col + 1, img.height)).getbbox():
                    width = col + 1
                    break
            drawn = img.resize((S(img.width * scale), S(height)), Image.NEAREST)
            self.image.alpha_composite(drawn, (S(x), S(13 - ascent)))
            x += int(0.5 + width * scale) + 1

    def item(self, slot, image):
        x, y = slot_xy(slot)
        self.image.alpha_composite(image.resize((S(16), S(16)), Image.LANCZOS), (S(x + 1), S(y + 1)))

    def save(self, path):
        self.image.save(path)


def preview(folder):
    """Previews of both windows: title through the generated font, hero models, hotbar."""
    import os
    os.makedirs(folder, exist_ok=True)
    global G
    gui, shots = _capture()
    G = gui
    icon = shots
    cache = {}

    def model(key):
        if key not in cache:
            cache[key] = hero_render(key)
        return cache[key]

    def hero(i, stars=0):
        return model(f"h{i}" + (f"_s{stars}" if stars else ""))

    # A sample player: ice 0, fire 3, fire 18, wind 16 in the team (hero % 15 gives the element).
    team = [0, 3, 18, 16]
    owned = {0: 0, 3: 1, 18: 0, 16: 3, 1: 0, 33: 2, 22: 0, 5: 0, 47: 1, 60: 0, 61: 0, 100: 5, 9: 0, 6: 0}

    def team_row(t, sc, pending=None, selected=None):
        for n, hid in enumerate(team):
            slot = TEAM_SLOTS[n]
            if pending is None:
                t.glyph(TEAM_CHECK, 7 + slot * 18 + 13, 8)
                if hid == selected:
                    t.frame("selected", slot)
            else:
                t.frame(("loss", "swap", "gain", "swap")[n], slot)

    def items_team(sc, info=True):
        for n, hid in enumerate(team):
            sc.item(TEAM_SLOTS[n], hero(hid, owned[hid]))
        if info:
            sc.item(0, icon["team"])
        sc.item(8, icon["power"])

    def collection(pending=None):
        t = Title(0)
        team_row(t, None, pending)
        t.chip(CHIPS + ELEMENTS.index("fire") * 3 + 1, 11)
        t.chip(PAIR_CHIPS + 0, 13)
        t.chip(CHIPS + ELEMENTS.index("ice") * 3 + 0, 15)
        ids = sorted(owned) + [i for i in range(165) if i not in owned]
        for k, hid in enumerate(ids[:27]):
            if hid not in owned:
                t.frame("unknown", 18 + k)
            elif hid == pending:
                t.frame("selected", 18 + k)
            elif hid in team:
                t.frame("equipped", 18 + k)
        t.digits(DIGITS_SMALL, "1/7", 7 + 5 * 18 + 9 - (3 * (DIGIT_W + 1) - 1) // 2)
        t.digits(DIGITS_WHITE, f"{len(owned)}/165", HEADER_COUNT_X)
        t.digits(DIGITS_GOLD, f"{len(team)}/4", HEADER_TEAM_X)
        sc = Scene(gui, shots, t)
        items_team(sc)
        sc.item(17, icon["synergies"])
        for k, hid in enumerate(ids[:27]):
            sc.item(18 + k, hero(hid, owned[hid]) if hid in owned else model(f"shadow_h{hid}"))
        for slot, name in ((45, "back"), (46, "filter_all"), (47, "previous"), (48, "sort_owned"), (49, "home"),
                           (51, "next"), (52, "trade_off"), (53, "close")):
            if not (slot == 47):
                sc.item(slot, icon[name])
        _hotbar(sc, team, hero, owned)
        return sc

    collection().save(os.path.join(folder, "pomocnicy_kolekcja.png"))
    collection(pending=1).save(os.path.join(folder, "pomocnicy_zamiana.png"))

    # The synergy card of fire companion 3.
    t = Title(1)
    team_row(t, None, selected=3)
    t.chip(PLATES + ELEMENTS.index("fire"), 10)
    for slot in (20, 21):
        t.frame("equipped", slot)
    t.frame("match", 22)
    t.frame("available", 24)
    t.chip(STATES + 0 * 3 + 1, 25)
    t.frame("equipped", 29)
    t.frame("equipped", 30)
    t.frame("match", 31)
    t.chip(STATES + 1 * 3 + 0, 34)
    t.frame("match", 38)
    t.digits(DIGITS_GOLD, "4/4", HEADER_TEAM_X)
    sc = Scene(gui, shots, t)
    items_team(sc, info=False)
    sc.item(9, hero(3, 1))
    for slot, name in ((12, "remove"), (13, "evolve"), (14, "merge_off"), (15, "trade_off")):
        sc.item(slot, icon[name])
    sc.item(16, model("egg1"))
    sc.item(17, icon["power"])
    for slot, hid in ((20, 3), (21, 18), (22, 33)):
        sc.item(slot, hero(hid, owned[hid]))
    sc.item(24, icon["el_fire"])
    sc.item(29, icon["pair_tornado"])
    sc.item(30, hero(16, 3))
    sc.item(31, hero(1))
    sc.item(32, icon["slot_open"])
    sc.item(38, hero(33, 2))
    for slot, name in ((45, "back"), (47, "previous"), (49, "home"), (51, "next"), (53, "close")):
        sc.item(slot, icon[name])
    _hotbar(sc, team, hero, owned)
    sc.save(os.path.join(folder, "pomocnicy_synergie.png"))


def _hotbar(sc, team, hero, owned):
    hot = {}
    for n, hid in enumerate(team):
        hot[n + 1] = hero(hid, owned[hid])
    for k, image in hot.items():
        x, y = 7 + k * 18, 139 + 3 * 18 + 4
        sc.image.alpha_composite(image.resize((S(16), S(16)), Image.LANCZOS), (S(x + 1), S(y + 1)))


if __name__ == "__main__":
    import sys
    preview(sys.argv[1] if len(sys.argv) > 1 else "previews")
