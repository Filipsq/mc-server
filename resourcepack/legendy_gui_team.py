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
TEAM_SLOTS_V2 = (2, 3, 4)  # CompanionScreen.TEAM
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
        # The upgrade: a broad arrow pointing up over a short bar (no star).
        d.polygon([(16, 4), (27, 16), (20.5, 16), (20.5, 23), (11.5, 23), (11.5, 16), (5, 16)], fill=color)
        d.rectangle((11.5, 25, 20.5, 27.5), fill=arrow)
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

    # The turning portrait of the card (Fiq 2026-12-23: it could not be stopped): stop, go on, one step by hand.
    def pause(d, i):
        d.rounded_rectangle((9, 8, 13, 23), radius=1, fill=gold)
        d.rounded_rectangle((18, 8, 22, 23), radius=1, fill=gold)
    out["spin_pause"] = glyph_icon(pause, G.PANEL, G.GOLD)
    out["spin_play"] = glyph_icon(lambda d, i: d.polygon([(11, 7), (24, 15.5), (11, 24)], fill=ok), "#173E34", G.SUCCESS)

    def step(d, i):
        d.arc((8, 8, 23, 23), 300, 210, fill=text, width=3)
        d.polygon([(17, 4), (25, 9), (17, 14)], fill=text)
    out["spin_step"] = glyph_icon(step, G.PANEL, G.TURQUOISE)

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
    out["filter_ultimate"] = glyph_icon(rainbow_star, "#2A2150", "#A98BFF")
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


def rainbow_star(d, i):
    """A five-pointed star of five colours round a white heart: the ultimate companions."""
    colors = ("#FF6B6B", "#FFC94A", "#7BE26B", "#4AC8F0", "#C77DFF")

    def point(k, r):
        a = -math.pi / 2 + k * math.pi / 5
        return 15.5 + r * math.cos(a), 16.5 + r * math.sin(a)
    for arm, color in enumerate(colors):
        k = 2 * arm
        d.polygon([(15.5, 16.5), point(k - 1, 5.4), point(k, 12), point(k + 1, 5.4)], fill=_c(color))
    d.polygon([point(k, 3.4 if k % 2 == 0 else 2.2) for k in range(10)], fill=_c("#FFFFFF"))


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
    header(image, "POMOCNIK")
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
    for slot in range(12, 15):
        bx, by = slot_xy(slot)
        G.well(d, bx, by, fill=G.PANEL, outline=G.GOLD_DARK)
    G.well(d, *slot_xy(17), fill="#13293F", outline="#2C4766")
    # Rows 2-4: two big buttons (evolution for crystals, merging copies) and the row of stars.
    panel = (4, slot_xy(18)[1] - 0.5, 172, slot_xy(36)[1] + 19)
    _rr(d, panel, 3, fill=_c("#0C1628"), outline=_c("#22385A"), width=G.SCALE)
    for first, last, fill, edge, title, hint in (
        (19, 31, "#3A2A0E", G.GOLD, "EWOLUCJA", "za kryształy"),
        (23, 35, "#0E3A3A", G.TURQUOISE, "POŁĄCZ KOPIE", "2 kopie = +1 poziom"),
    ):
        x0, y0 = slot_xy(first)
        x1, y1 = slot_xy(last)
        box = (x0 + 1, y0 + 1, x1 + 17, y1 + 17)
        gradient_panel(image, box, fill, "#0A1020", edge)
        d = ImageDraw.Draw(image)
        cx = (box[0] + box[2]) / 2
        G.text(d, (cx, y0 + 6.5), title, 6, G.TEXT)
        G.text(d, (cx, y0 + 13.5), hint, 4.4, edge)
        # The price or the copies (Java digits on line 9, y 81) sit on a dark pill in the lower row.
        _rr(d, (box[0] + 6, 79, box[2] - 6, 90), 3, fill=_c("#0A1020"), outline=_c(edge, 140), width=1)
    label_plate(d, 36, "FORMA")
    for slot in range(38, 43):
        G.well(d, *slot_xy(slot), fill="#15243A", outline=G.GOLD_DARK)
    bottom_row(image, (45, 47, 49, 51, 53), dim=(46, 48, 50, 52))
    return image


def build(gui):
    global G
    G = gui
    if G._FONT_FILE is None:
        G.font(5)  # resolves the font file
    for index, painter in enumerate((window_mine, window_detail, window_catalog, window_synergy, window_swap,
                                     window_plan)):
        G.window(AREA, index, painter())
    overlays()
    overlays_v2()
    big_portraits()
    for name, image in icons().items():
        G.icon(AREA, name, image)


# ------------------------------------------------------------------------------------------- windows v2
# Fiq 2026-12-20 ("UX pomocników"): fewer colours, frames and symbols. Six windows:
#   0 MOJE      team row, synergy strip, owned companions 18..44
#   1 POSTAĆ    team row, owned companions in columns 0-4 of rows 1-4, the companion's panel in columns 5-8
#   2 KATALOG   filter and sort in row 0, all companions 9..44
#   3 SYNERGIE  one card per row (0..4): name plate, three members, state
#   4 ZAMIANA   old -> new portraits, team power before -> after, the two elements, the bonus banner, Anuluj/Zamień
#   5 DOBIERZ   current team, the recommended team, its synergies, the banner, Anuluj/Ustaw
# Live parts: MenuArt digits (menu block, lines y 9 23 41 59 77 95 113 / 45 63 81 99) and the overlays below.

CHECK_ROWS = 0xE600       # + row: small green check at a slot's lower right (rows 0..5)
ACTIONS = 0xE608          # + kind: the big button of the companion panel (WYPOSAŻ, ZAMIEŃ, ZDEJMIJ, WYBIERZ)
ACTION_KINDS = (("WYPOSAŻ", "#1E6B5E", TURQUOISE_ := "#20D6C7"), ("ZAMIEŃ", "#5A4512", "#F6C453"),
                ("ZDEJMIJ", "#5A2026", "#FF6464"), ("WYBIERZ, KOGO ZASTĄPIĆ", "#3A3420", "#F6C453"))
BOND_NAMES = 0xE610       # + row * 9 + bond: name plate of a synergy card (rows 0..4)
BOND_STATES = 0xE640      # + row * 4 + state: state of a synergy card
BOND_STATE_KINDS = (("✓ AKTYWNE", "#173E34", "#64E99B"), ("BRAKUJE 1", "#3A3420", "#F6C453"),
                    ("BRAKUJE 2", "#3A3420", "#F6C453"), ("NIE MASZ", "#262C3C", "#9AA8C4"))
BANNERS = 0xE660          # + kind: the change banner of the swap and plan windows (row 4)
BANNER_KINDS = (("✓ NOWY BONUS", "#173E34", "#64E99B"), ("⚠ STRACISZ BONUS", "#4A1C22", "#FF6464"),
                ("⇄ BONUSY SIĘ ZMIENIĄ", "#3A3420", "#F6C453"), ("SYNERGIE BEZ ZMIAN", "#1B2638", "#9AA8C4"))
TRIO_NAMES = ("POŻOGA", "PODMUCH", "FALA", "NAPIĘCIE", "SZRON", "ECHO")
PAIR_NAMES = ("TORNADO", "ŁAŃCUCH", "OTCHŁAŃ")


def header2(image, title, right=None):
    backdrop(image)
    gradient_panel(image, (4, 3, 172, 15), G.PANEL_HI, G.PANEL, G.TURQUOISE)
    d = ImageDraw.Draw(image)
    d.line((S(6), S(13.5), S(170), S(13.5)), fill=_c(G.GOLD_DARK, 140), width=1)
    G.text(d, (9, 9), title, 7, G.TEXT, anchor="lm")
    if right:
        x, label = right
        G.text(d, (x, 9.2), label, 5, G.GOLD, anchor="rm")


def plate_text(d, slot, slots, label, color=None, fill=None):
    """A flat label plate over ``slots`` slots of one row, starting at ``slot``."""
    x, y = slot_xy(slot)
    _rr(d, (x + 1, y + 2, x + 18 * slots - 1, y + 16), 3, fill=_c(fill or "#13293F"), outline=_c(color or "#2C4766"),
        width=G.SCALE)
    G.fit_text(d, (x + 1, y + 2, x + 18 * slots - 1, y + 15), label, 5.5, color or G.MUTED, min_size=3.5)


def plain_wells(d, slots, fill="#15243A", outline="#2A3D5E"):
    for slot in slots:
        G.well(d, *slot_xy(slot), fill=fill, outline=outline)


def team_row(image):
    """Row 0: DRUŻYNA plate, the three team places (2..4), the trade place (5) and DOBIERZ (6-8)."""
    d = ImageDraw.Draw(image)
    gradient_panel(image, (4, 15.5, 172, 35.5), "#15334C", "#0D1F33", "#2C4766")
    d = ImageDraw.Draw(image)
    plate_text(d, 0, 2, "DRUŻYNA", G.TEXT)
    for slot in TEAM_SLOTS_V2:
        x, y = slot_xy(slot)
        _rr(d, (x - 0.5, y - 0.5, x + 18.5, y + 18.5), 3, fill=_c(G.TURQUOISE, 200))
        _rr(d, (x + 0.5, y + 0.5, x + 17.5, y + 17.5), 2, fill=_c("#16314A"))
    plain_wells(d, (5,), fill="#101A2C", outline="#1E2A40")
    x, y = slot_xy(6)
    _rr(d, (x + 1, y + 2, x + 53, y + 16), 3, fill=_c("#1E6B5E"), outline=_c(G.TURQUOISE), width=G.SCALE)
    G.fit_text(d, (x + 1, y + 2, x + 53, y + 15), "DOBIERZ", 5.5, G.TEXT, min_size=3.5)


def tabs(image, active):
    """Row 5: the door out of the window (45), then previous page, MOJE, KATALOG, SYNERGIE and next page (46-53)."""
    d = ImageDraw.Draw(image)
    x0, y0 = slot_xy(46)
    for box in ((4, y0 - 1, x0 - 0.5, y0 + 19), (x0 + 0.5, y0 - 1, 172, y0 + 19)):
        _rr(d, box, 3, fill=_c(G.BG_DEEP), outline=_c("#2C4766"), width=G.SCALE)
    for slot in (45, 46, 53):
        G.well(d, *slot_xy(slot), fill=G.PANEL, outline="#2C4766")
    for n, (slot, label) in enumerate(((47, "MOJE"), (49, "KATALOG"), (51, "SYNERGIE"))):
        x, y = slot_xy(slot)
        on = n == active
        _rr(d, (x + 1, y + 1, x + 35, y + 17), 3, fill=_c("#1E6B5E" if on else "#13293F"),
            outline=_c(G.TURQUOISE if on else "#2C4766"), width=G.SCALE)
        G.fit_text(d, (x + 1, y + 1, x + 35, y + 16), label, 5.5, G.TEXT if on else G.MUTED, min_size=3.5)
        if on:
            d.line((S(x + 9), S(y + 15), S(x + 27), S(y + 15)), fill=_c(G.TURQUOISE), width=G.SCALE)


def list_panel(image, first, last):
    d = ImageDraw.Draw(image)
    x0, y0 = slot_xy(first)
    x1, y1 = slot_xy(last)
    _rr(d, (x0 - 3, y0 - 0.5, x1 + 21, y1 + 19), 3, fill=_c("#0C1628"), outline=_c("#22385A"), width=G.SCALE)
    for r in range(first // 9, last // 9 + 1):
        for c in range(first % 9, last % 9 + 1):
            G.well(d, *slot_xy(r * 9 + c), fill="#15243A", outline="#2A3D5E")


def window_mine():
    image = G.canvas()
    header2(image, "POMOCNICY", (134, "SIŁA"))
    team_row(image)
    d = ImageDraw.Draw(image)
    # Row 1: the synergy strip (chips drawn by Java at slots 9, 11, 13, 15; 17 opens SYNERGIE).
    x, y = slot_xy(9)
    _rr(d, (4, y + 1, 172, y + 17), 3, fill=_c("#0E2236"), outline=_c("#22385A"), width=G.SCALE)
    G.well(d, *slot_xy(17), fill="#13293F", outline="#2C4766")
    list_panel(image, 18, 44)
    tabs(image, 0)
    return image


def window_detail():
    image = G.canvas()
    header2(image, "POMOCNICY")
    team_row(image)
    list_panel(image, 9, 40)
    d = ImageDraw.Draw(image)
    # The companion panel: columns 5-8 of rows 1-4.
    px, py = slot_xy(14)
    box = (px + 1, py - 0.5, 172, py + 72.5)
    gradient_panel(image, box, "#16314A", "#0C1628", G.TURQUOISE)
    d = ImageDraw.Draw(image)
    # Portrait glow (the big model is drawn by the item in slot 15, moved to the middle of 15, 16, 24, 25).
    glow = Image.new("RGBA", image.size, (0, 0, 0, 0))
    cx, cy = slot_xy(15)[0] + 18, slot_xy(15)[1] + 18
    ImageDraw.Draw(glow).ellipse((S(cx - 17), S(cy - 16), S(cx + 17), S(cy + 16)), fill=_c(G.TURQUOISE, 70))
    image.alpha_composite(glow.filter(ImageFilter.GaussianBlur(S(4))))
    d = ImageDraw.Draw(image)
    # Row 3: upgrade (32), power label and digits (33-34, MenuArt line 4), element (35).
    plain_wells(d, (32, 35), fill="#13293F", outline="#2C4766")
    x, y = slot_xy(33)
    _rr(d, (x + 1, y + 2, x + 35, y + 16), 3, fill=_c("#0A1020"), outline=_c(G.GOLD_DARK), width=G.SCALE)
    G.text(d, (x + 4, y + 9.5), "SIŁA", 4.4, G.GOLD, anchor="lm")
    tabs(image, 0)
    return image


def window_catalog():
    image = G.canvas()
    header2(image, "KATALOG")
    d = ImageDraw.Draw(image)
    gradient_panel(image, (4, 15.5, 172, 35.5), "#15334C", "#0D1F33", "#2C4766")
    d = ImageDraw.Draw(image)
    plain_wells(d, (0, 1), fill="#13293F", outline="#2C4766")
    x, y = slot_xy(2)
    G.text(d, (x + 4, y + 9.5), "Filtr i kolejność • kliknij odkrytego: szczegóły", 4.4, G.MUTED,
           anchor="lm")
    list_panel(image, 9, 44)
    tabs(image, 1)
    return image


def window_synergy():
    image = G.canvas()
    header2(image, "SYNERGIE")
    d = ImageDraw.Draw(image)
    for row in range(5):
        x, y = slot_xy(row * 9)
        _rr(d, (4, y + 0.5, 172, y + 17.5), 3, fill=_c("#0E2236"), outline=_c("#22385A"), width=G.SCALE)
        plain_wells(d, (row * 9 + 3, row * 9 + 4, row * 9 + 5))
    tabs(image, 2)
    return image


def arrow(d, x, y, color=None, length=8):
    color = _c(color or G.GOLD)
    d.line((S(x), S(y), S(x + length), S(y)), fill=color, width=S(1))
    d.polygon([(S(x + length + 2), S(y)), (S(x + length - 1), S(y - 2.5)), (S(x + length - 1), S(y + 2.5))], fill=color)


def two_buttons(image, right):
    d = ImageDraw.Draw(image)
    x0, y0 = slot_xy(45)
    _rr(d, (4, y0 - 1, 172, y0 + 19), 3, fill=_c(G.BG_DEEP), outline=_c("#2C4766"), width=G.SCALE)
    for first, label, fill, edge in ((45, "ANULUJ", "#2A3448", "#5A6680"), (50, right, "#1E6B5E", G.TURQUOISE)):
        x, y = slot_xy(first)
        _rr(d, (x + 1, y + 1, x + 71, y + 17), 3, fill=_c(fill), outline=_c(edge), width=G.SCALE)
        G.fit_text(d, (x + 1, y + 1, x + 71, y + 16), label, 6.5, G.TEXT, min_size=4)


def window_swap():
    image = G.canvas()
    header2(image, "ZAMIANA")
    d = ImageDraw.Draw(image)
    # Rows 0-1: the two portraits (items in slots 1 and 6, drawn over 1-2/10-11 and 6-7/15-16).
    for slot in (1, 6):
        x, y = slot_xy(slot)
        gradient_panel(image, (x - 1, y - 0.5, x + 37, y + 36.5), "#16314A", "#0C1628", G.TURQUOISE)
    d = ImageDraw.Draw(image)
    arrow(d, slot_xy(4)[0] + 3, slot_xy(4)[1] + 18, G.GOLD, 10)
    # Row 2: team power before -> after (MenuArt line 3, y 59) and the difference.
    x, y = slot_xy(18)
    _rr(d, (4, y + 0.5, 172, y + 17.5), 3, fill=_c("#0E2236"), outline=_c("#22385A"), width=G.SCALE)
    G.text(d, (9, y + 9), "SIŁA DRUŻYNY", 5, G.GOLD, anchor="lm")
    arrow(d, 104, y + 9.5, G.MUTED, 6)
    # Row 3: the two elements: icons (27, 32), counts (line 4, y 77) and arrows.
    x, y = slot_xy(27)
    _rr(d, (4, y + 0.5, 172, y + 17.5), 3, fill=_c("#0E2236"), outline=_c("#22385A"), width=G.SCALE)
    plain_wells(d, (27, 32), fill="#13293F", outline="#2C4766")
    arrow(d, 48, y + 9.5, G.MUTED, 6)
    arrow(d, 138, y + 9.5, G.MUTED, 6)
    two_buttons(image, "ZAMIEŃ")
    return image


def window_plan():
    image = G.canvas()
    header2(image, "DOBIERZ DRUŻYNĘ")
    d = ImageDraw.Draw(image)
    for row, label in ((0, "TERAZ"), (1, "PROPOZYCJA")):
        x, y = slot_xy(row * 9)
        gradient_panel(image, (4, y + 0.5, 172, y + 17.5), "#15334C", "#0D1F33", "#2C4766")
        d = ImageDraw.Draw(image)
        plate_text(d, row * 9, 2, label, G.TEXT if row == 1 else G.MUTED)
        for slot in range(row * 9 + 2, row * 9 + 2 + len(TEAM_SLOTS_V2)):
            G.well(d, *slot_xy(slot), fill="#16314A", outline=G.TURQUOISE if row == 1 else "#2C4766")
        G.text(d, (slot_xy(row * 9 + 7)[0] - 3, y + 9.5), "SIŁA", 4.4, G.GOLD, anchor="lm")
    x, y = slot_xy(18)
    _rr(d, (4, y + 0.5, 172, y + 17.5), 3, fill=_c("#0E2236"), outline=_c("#22385A"), width=G.SCALE)
    plate_text(d, 18, 2, "SYNERGIE", G.MUTED)
    plain_wells(d, range(20, 26))
    x, y = slot_xy(27)
    G.text(d, (88, y + 9), "Rekomendowany skład: siła pomocników i premie synergii.", 4.4, G.MUTED)
    two_buttons(image, "USTAW")
    return image


def check_badge():
    img = Image.new("RGBA", (S(7), S(7)), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse((0, 0, S(7) - 1, S(7) - 1), fill=_c(G.SUCCESS), outline=_c(G.BG_DEEP), width=2)
    d.line((3, 7, 6, 10, 11, 4), fill=_c(G.BG_DEEP), width=3)
    return img


def wide_plate(width, label, fill, edge, size=5.5, symbols=()):
    img = Image.new("RGBA", (S(width), S(14)), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((0, S(1), S(width) - 1, S(14) - 1), radius=S(3), fill=_c(G.BG_DEEP))
    d.rounded_rectangle((0, 0, S(width) - 1, S(13) - 1), radius=S(3), fill=_c(fill), outline=_c(edge), width=G.SCALE)
    left = 1
    for kind in symbols:
        img.alpha_composite(element_symbol(kind, S(11)), (S(left + 0.5), S(1)))
        left += 11
    G.fit_text(d, (left, 0, width, 13), label, size, edge, min_size=3.5)
    return img


SPIN = 12   # steps of one turn of the portrait (CompanionScreen.SPIN)


def big_portraits():
    """Models ``mchosting:legendy/big/h<id>[_s<n>]``: the companion drawn about 2.4x in the GUI and moved 9 px right
    and down, so the item of one slot fills the 2x2 portrait place of the panel (slots 15, 16, 24, 25)."""
    import os
    import re
    folder = os.path.join(G._ns(), "items", "legendy")
    if not os.path.isdir(folder):
        return
    for file in sorted(os.listdir(folder)):
        m = re.fullmatch(r"(h\d+(?:_s\d)?)\.json", file)
        # The ultimate companions (165 and up) have portraits fitted to each of them: v2/ultimate_build.py.
        if not m or int(re.match(r"h(\d+)", file).group(1)) >= 165:
            continue
        name = m.group(1)
        G._json({"parent": f"mchosting:item/legendy/{name}",
                 "display": {"gui": {"rotation": [15, -25, 0], "translation": [9, -9, 0], "scale": [1.9, 1.9, 1.9]}}},
                "models", "item", "legendy", "big", name + ".json")
        # Without oversized_in_gui the client clips the drawing to the 16x16 slot (only the head shows).
        G._json({"model": {"type": "minecraft:model", "model": f"mchosting:item/legendy/big/{name}"},
                 "oversized_in_gui": True},
                "items", "legendy", "big", name + ".json")
        # The turning portrait of the companion's card (Fiq 2026-12-21: "czy mogą być animowane 3D?"): one item
        # per form whose custom model data (a float, 0..SPIN-1) picks the model turned that many steps. Only the
        # forms (h<id>, _s2, _s4) get one; the stars in between share the form's shape.
        if not re.fullmatch(r"h\d+(_s[24])?", name):
            continue
        # The same portrait over the middle of its own slot (19), standing on the podium of the hatch result.
        G._json({"parent": f"mchosting:item/legendy/{name}",
                 "display": {"gui": {"rotation": [15, -25, 0], "translation": [0, 6, 0], "scale": [1.8, 1.8, 1.8]}}},
                "models", "item", "legendy", "show", name + ".json")
        G._json({"model": {"type": "minecraft:model", "model": f"mchosting:item/legendy/show/{name}"},
                 "oversized_in_gui": True},
                "items", "legendy", "show", name + ".json")
        entries = []
        for step in range(SPIN):
            if step:
                G._json({"parent": f"mchosting:item/legendy/{name}",
                         "display": {"gui": {"rotation": [15, -25 + step * 360 // SPIN, 0], "translation": [9, -9, 0],
                                             "scale": [1.9, 1.9, 1.9]}}},
                        "models", "item", "legendy", "spin", f"{name}_{step}.json")
                entries.append({"threshold": step, "model": {
                    "type": "minecraft:model", "model": f"mchosting:item/legendy/spin/{name}_{step}"}})
        G._json({"model": {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data",
                           "entries": entries,
                           "fallback": {"type": "minecraft:model", "model": f"mchosting:item/legendy/big/{name}"}},
                 "oversized_in_gui": True},
                "items", "legendy", "spin", name + ".json")


def overlays_v2():
    for row in range(6):
        _glyph(CHECK_ROWS + row, f"check_r{row}", check_badge(), 7, 17 + 18 * row + 11)
    action_top = slot_xy(41)[1] + 1
    for k, (label, fill, edge) in enumerate(ACTION_KINDS):
        img = Image.new("RGBA", (S(70), S(16)), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        d.rounded_rectangle((0, S(1), S(70) - 1, S(16) - 1), radius=S(3), fill=_c(G.BG_DEEP))
        d.rounded_rectangle((0, 0, S(70) - 1, S(15) - 1), radius=S(3), fill=_c(fill), outline=_c(edge), width=G.SCALE)
        G.fit_text(d, (0, 0, 70, 15), label, 7 if k < 3 else 5, G.TEXT, min_size=3.5)
        _glyph(ACTIONS + k, f"action_{k}", img, 16, action_top)
    bonds = [(f"TRIO • {TRIO_NAMES[e]}", (kind,), ELEMENT_COLORS[kind][0]) for e, kind in enumerate(ELEMENTS)]
    bonds += [(PAIR_NAMES[p], (a, b), G.GOLD) for p, (name, a, b) in enumerate(PAIRS)]
    for row in range(5):
        top = 17 + 18 * row + 2
        for b, (label, symbols, color) in enumerate(bonds):
            _glyph(BOND_NAMES + row * 9 + b, f"bond_{row}_{b}", wide_plate(52, label, "#13293F", color, 5,
                                                                             symbols), 14, top)
        for k, (label, fill, edge) in enumerate(BOND_STATE_KINDS):
            _glyph(BOND_STATES + row * 4 + k, f"bstate_{row}_{k}", wide_plate(52, label, fill, edge), 14, top)
    banner_top = slot_xy(36)[1] + 2
    for k, (label, fill, edge) in enumerate(BANNER_KINDS):
        _glyph(BANNERS + k, f"banner_{k}", wide_plate(164, label, fill, edge, 6.5), 14, banner_top)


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

    def __init__(self, window, raw=False):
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
    """Previews of the v2 windows (MOJE, POSTAĆ, SYNERGIE, ZAMIANA, DOBIERZ) as CompanionScreen fills them."""
    import os
    import legendy_gui_menu as menu
    os.makedirs(folder, exist_ok=True)
    global G
    gui, shots = _capture()
    G = gui
    menu.G = gui
    icon = shots
    blank = Image.new("RGBA", (32, 32))
    cache = {}

    def model(key):
        if key not in cache:
            cache[key] = hero_render(key)
        return cache[key]

    def hero(i, stars=0):
        return model(f"h{i}" + (f"_s{stars}" if stars else ""))

    def ic(name):
        return icon.get(name, blank)

    # A sample player: fire 0, fire 6 and fire 12 in the team (hero % 6 gives the element here).
    team = [0, 6, 12]
    owned = {0: 0, 6: 1, 12: 0, 1: 3, 2: 0, 4: 2, 7: 0, 10: 0, 16: 1, 22: 0, 3: 0, 9: 5, 15: 0, 5: 0}
    mine = sorted(owned)

    def big(sc, slot, image, area=2):
        x, y = slot_xy(slot)
        sc.image.alpha_composite(image.resize((S(18 * area - 2), S(18 * area - 2)), Image.LANCZOS),
                                 (S(x + 1), S(y + 1)))

    def team_items(t, sc, frames=None):
        for n, hid in enumerate(team):
            sc.item(TEAM_SLOTS_V2[n], hero(hid, owned[hid]))
        sc.item(5, ic("trade"))

    def tabs(sc):
        for slot, name in ((45, "back"), (46, "previous"), (53, "next")):
            sc.item(slot, ic(name))

    # MOJE
    t = Title(0, raw=True)
    for k, hid in enumerate(mine):
        if hid in team:
            t.glyph(CHECK_ROWS + (18 + k) // 9, 7 + (18 + k) % 9 * 18 + 11, 7)
    t.frame("selected", 18 + 4)
    t.chip(CHIPS + ELEMENTS.index("fire") * 3 + 2, 9)
    t.chip(CHIPS + ELEMENTS.index("wind") * 3 + 0, 11)
    t.chip(PAIR_CHIPS + 0, 13)
    sc = Scene(gui, shots, t)
    team_items(t, sc)
    sc.item(17, ic("synergies"))
    for k, hid in enumerate(mine):
        sc.item(18 + k, hero(hid, owned[hid]))
    tabs(sc)
    menu.draw_digits(sc.image, f"{len(owned)}/165", 68, 12, "#F1F5FF")
    menu.draw_digits(sc.image, "2480", 165, 12, "#F6C453", "right")
    sc.save(os.path.join(folder, "nowe_moje.png"))

    # POSTAĆ (hero 4, team full -> ZAMIEŃ)
    t = Title(1, raw=True)
    detail = [s for r in range(1, 5) for s in range(r * 9, r * 9 + 5)]
    for k, hid in enumerate(mine[:20]):
        if hid in team:
            t.glyph(CHECK_ROWS + detail[k] // 9, 7 + detail[k] % 9 * 18 + 11, 7)
        if hid == 4:
            t.frame("selected", detail[k])
    t.glyph(ACTIONS + 1, slot_xy(41)[0] + 1, 70)
    sc = Scene(gui, shots, t)
    team_items(t, sc)
    for k, hid in enumerate(mine[:20]):
        sc.item(detail[k], hero(hid, owned[hid]))
    big(sc, 15, hero(4, 2))
    sc.item(32, ic("el_ice"))
    sc.item(33, ic("evolve"))
    tabs(sc)
    menu.draw_digits(sc.image, "640", 167, 4, "#F6C453", "right")
    sc.save(os.path.join(folder, "nowe_postac.png"))

    # SYNERGIE
    t = Title(3, raw=True)
    cards = [(0, 0), (6, 1), (1, 1), (4, 2), (7, 3)]
    for row, (bond, state) in enumerate(cards):
        t.glyph(BOND_NAMES + row * 9 + bond, 7 + 1, 52)
        t.glyph(BOND_STATES + row * 4 + state, 7 + 6 * 18 + 1, 52)
    sc = Scene(gui, shots, t)
    members = {0: (0, 6, 12), 6: (0, 1, None), 1: (1, 7, None), 4: (4, 10, None), 7: (2, None, None)}
    for row, (bond, state) in enumerate(cards):
        for k, hid in enumerate(members[bond]):
            sc.item(row * 9 + 3 + k, hero(hid, owned.get(hid, 0)) if hid is not None else ic("slot_empty"))
    tabs(sc)
    sc.save(os.path.join(folder, "nowe_synergie.png"))

    # ZAMIANA: fire 12 -> ice 4 (the fire trio breaks)
    t = Title(4, raw=True)
    t.glyph(BANNERS + 2, 7, 164)
    sc = Scene(gui, shots, t)
    big(sc, 1, hero(12))
    big(sc, 6, hero(4, 2))
    menu.draw_digits(sc.image, "2480", 100, 3, "#F1F5FF", "right")
    menu.draw_digits(sc.image, "2390", 140, 3, "#F6C453", "right")
    menu.draw_digits(sc.image, "-90", 168, 3, "#FF6464", "right")
    sc.item(27, ic("el_fire"))
    sc.item(32, ic("el_ice"))
    menu.draw_digits(sc.image, "3", 30, 4, "#F1F5FF")
    menu.draw_digits(sc.image, "2", 60, 4, "#FF6464")
    menu.draw_digits(sc.image, "0", 120, 4, "#F1F5FF")
    menu.draw_digits(sc.image, "1", 148, 4, "#64E99B")
    sc.save(os.path.join(folder, "nowe_zamiana.png"))

    # DOBIERZ DRUŻYNĘ
    t = Title(5, raw=True)
    t.glyph(BANNERS + 0, 7, 164)
    sc = Scene(gui, shots, t)
    for n, hid in enumerate(team):
        sc.item(2 + n, hero(hid, owned[hid]))
    for n, hid in enumerate((0, 6, 9)):
        sc.item(11 + n, hero(hid, owned[hid]))
    for n, name in enumerate(("el_fire", "pair_tornado")):
        sc.item(20 + n, ic(name))
    menu.draw_digits(sc.image, "2480", 167, 1, "#F1F5FF", "right")
    menu.draw_digits(sc.image, "3150", 167, 2, "#F6C453", "right")
    sc.save(os.path.join(folder, "nowe_dobierz.png"))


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
