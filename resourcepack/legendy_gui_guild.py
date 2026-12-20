"""Guild menus of Legends (area ``guild``: font U+E800..U+EBFF, icons ``legendy/ui/guild/*``).

Windows (Java: ``GuildArt``; window ``i`` = characters ``0xE800 + 4*i``):

    0 panel (leader/deputy)   1 panel (member)   2 no guild      3 upgrade tree   4 upgrade details
    5 treasury                6 deposit confirm  7 ranking       8 chronicle      9 members
    10 member profile         11 invite          12 statistics   13 bosses        14 confirm
    15 management

Overlay glyphs (counted down from U+EBFF): progress segments and the lit lines of the tree.
Live text (names, numbers) uses the fonts ``legendy_guild/<size><y>`` (legendy_gui_guild_text.py).
Positions here and in ``GuildArt.java`` must match.

Preview with example data: ``python3 legendy_gui_guild.py preview <folder>``.
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageEnhance

import legendy_gui_guild_sprites as sp
import legendy_gui_guild_text as live

AREA = "guild"
FIRST = 0xE800
TOP = 0xEBFF
# Overlay glyphs (Java: GuildArt).
SEG_HOME, SEG_GOAL, SEG_RAID, ROW_MINE = TOP, TOP - 1, TOP - 2, TOP - 3
EDGE_FIRST = TOP - 0x10           # 8 glyphs: shape "\" / "/" x level 0..3 -> EDGE_FIRST + 2*level + (shape == "/")

BRANCH_COLORS = ("#FF7A45", "#5AA9FF", "#2FBF8F")
BRANCH_DARK = ("#5A2418", "#1A3560", "#124A3A")
BRANCH_NAMES = ("Furia", "Bastion", "Więź")
OFFSET = (37, 27, 29, 19, 9, 11, 1)          # slot of node n in branch 0 (+3 per branch)
EDGES = ((0, 1), (0, 2), (1, 3), (2, 3), (3, 4), (3, 5), (4, 6), (5, 6))

g = None   # legendy_gui, set by build()


# ---------------------------------------------------------------------------------------------
# Small drawing helpers (GUI pixel coordinates, images at 2x).

def S(v):
    return round(v * 2)


def C(value, alpha=255):
    """A colour given as "#RRGGBB" or an RGBA tuple."""
    return g.rgb(value, alpha) if isinstance(value, str) else tuple(value[:3]) + (alpha,)


def slot_center(slot):
    x, y = g.slot_xy(slot)
    return x + 9, y + 9


def node_slot(index):
    return OFFSET[index % 7] + 3 * (index // 7)


def paste(image, picture, x, y):
    """Pastes a 2x picture with its top-left at GUI pixel (x, y)."""
    image.alpha_composite(picture, (S(x), S(y)))


def art(name, factor, gem=None):
    """A sprite scaled for a 2x image: ``factor`` GUI pixels per art pixel."""
    return sp.scaled(name, factor * 2, gem)


def glow(image, cx, cy, radius, color, strength=110):
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for i in range(12, 0, -1):
        r = radius * i / 12
        a = round(strength * (1 - i / 12) ** 1.6)
        d.ellipse((S(cx - r), S(cy - r), S(cx + r), S(cy + r)), fill=g.rgb(color, a))
    image.alpha_composite(layer)


def gradient_panel(image, box, top, bottom, outline=None, radius=3, width=1):
    """A rounded panel with a vertical gradient."""
    x0, y0, x1, y1 = box
    w, h = S(x1 - x0), S(y1 - y0)
    grad = Image.new("RGBA", (w, h))
    gd = ImageDraw.Draw(grad)
    for yy in range(h):
        gd.line((0, yy, w, yy), fill=g.mix(top, bottom, yy / max(1, h - 1)))
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), radius=S(radius), fill=255)
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    layer.paste(grad, (0, 0), mask)
    image.alpha_composite(layer, (S(x0), S(y0)))
    if outline:
        ImageDraw.Draw(image).rounded_rectangle((S(x0), S(y0), S(x1) - 1, S(y1) - 1), radius=S(radius),
                                                outline=C(outline), width=S(width) if width >= 1 else 1)


def slot_box(first, last, pad=0):
    x0, y0, x1, y1 = g.slots_box(first, last)
    return x0 + pad, y0 + pad, x1 + 1 - pad, y1 + 1 - pad


def well(image, slot, outline="#2A3F5C", fill=None):
    x, y = g.slot_xy(slot)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((S(x + 1), S(y + 1), S(x + 17) - 1, S(y + 17) - 1), radius=S(2.5),
                        fill=g.rgb(fill or g.BG_DEEP, 235), outline=g.rgb(outline), width=2)


def label(image, xy, value, size=6, color=None, anchor="lm", shadow=True):
    g.text(ImageDraw.Draw(image), xy, value, size, color or g.TEXT, anchor=anchor, shadow=shadow)


def fit_label(image, box, value, size=6, color=None):
    g.fit_text(ImageDraw.Draw(image), box, value, size, color or g.TEXT)


def divider(image, y, x0=8, x1=168, color=None):
    d = ImageDraw.Draw(image)
    color = color or g.GOLD_DARK
    d.line((S(x0), S(y), S(x1), S(y)), fill=g.rgb(color), width=2)
    cx = (x0 + x1) / 2
    d.polygon([(S(cx), S(y - 2)), (S(cx + 2), S(y)), (S(cx), S(y + 2)), (S(cx - 2), S(y))], fill=g.rgb(g.GOLD))


def title_strip(image, title=None, accent=None):
    """The header over the title line (y 2..16). ``title``: painted text (None: Java writes it live)."""
    gradient_panel(image, (4, 2, 172, 16), "#1B4A5F", "#123548", outline=accent or g.TURQUOISE)
    d = ImageDraw.Draw(image)
    for x in (9, 167):
        d.polygon([(S(x), S(6)), (S(x + 3), S(9)), (S(x), S(12)), (S(x - 3), S(9))], fill=g.rgb(g.GOLD))
    if title:
        g.text(d, (88, 9.2), title, 7.5, g.TEXT)


def bottom_bar(image, slots=(45, 49, 53), extra=()):
    """Row 5: a dark bar with wells for the navigation buttons."""
    gradient_panel(image, (5, 106, 171, 126), "#14223C", "#0E1830", outline="#24405C", radius=3)
    for slot in slots:
        well(image, slot, outline=g.GOLD_DARK if slot in (45, 49) else "#3A4E6E")
    for first, last, text, color in extra:
        button_wide(image, first, last, text, color)


def button_wide(image, first, last, text, color=None, sub=None):
    """A wide painted button on row 5 (or any row)."""
    color = color or g.TURQUOISE
    box = slot_box(first, last, 1)
    gradient_panel(image, box, g.PANEL_HI, g.PANEL, outline=color, radius=3)
    x0, y0, x1, y1 = box
    if sub:
        fit_label(image, (x0, y0 + 1, x1, y0 + 9), text, 5.5, g.TEXT)
        fit_label(image, (x0, y0 + 8, x1, y1 - 1), sub, 4.5, g.MUTED)
    else:
        fit_label(image, (x0, y0, x1, y1), text, 6, g.TEXT)


def tile(image, first, last, text=None, accent=None, icon=True, sub=None, fill=None):
    """A menu tile over slots ``first..last``: icon well in the first slot, label right of it."""
    accent = accent or g.TURQUOISE
    box = slot_box(first, last)
    top, bottom = fill or ("#1D5168", "#123548")
    gradient_panel(image, (box[0] + 0.5, box[1] + 0.5, box[2] - 0.5, box[3] - 0.5), top, bottom, outline=accent)
    if icon:
        well(image, first, outline=accent)
    if text:
        x0 = g.slot_xy(first)[0] + (19 if icon else 3)
        x1 = box[2] - 2
        y0, y1 = box[1], box[3]
        if sub is None and (y1 - y0) < 20:
            fit_label(image, (x0, y0 + 1, x1, y0 + 9), text, 6, g.TEXT)
        elif sub is None:
            fit_label(image, (x0, y0, x1, y1), text, 6.5, g.TEXT)
        else:
            fit_label(image, (x0, y0 + 1, x1, y0 + 9), text, 6, g.TEXT)
            fit_label(image, (x0, y0 + 9, x1, y0 + 17), sub, 4.6, g.MUTED)


def info_pill(image, box, text, color=None):
    gradient_panel(image, box, "#10273A", "#0C1C2E", outline="#24405C", radius=2)
    x0, y0, x1, y1 = box
    label(image, (x0 + 4, (y0 + y1) / 2), text, 5, color or g.MUTED)


def background(image, accent="#0F2540"):
    """A soft vignette behind the content (rows 0..4)."""
    glow(image, 88, 62, 80, accent, 90)


def laurel(image, cx, cy, side, color=None, size=1.0):
    d = ImageDraw.Draw(image)
    color = g.rgb(color or g.GOLD)
    for i in range(5):
        a = math.radians(200 + i * 26) if side < 0 else math.radians(-20 - i * 26)
        x = cx + side * 0 + math.cos(a) * 6 * size
        y = cy - math.sin(a) * 6 * size
        d.ellipse((S(x - 1.4 * size), S(y - 0.8 * size), S(x + 1.4 * size), S(y + 0.8 * size)), fill=color)


# ---------------------------------------------------------------------------------------------
# Upgrade node badges (item icons, 32x32; available ones animated).

def badge(index, state, frame=0, frames=1):
    size = 32
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    branch = index // 7
    ring = {"owned": g.SUCCESS, "maxed": g.GOLD, "available": g.GOLD, "short": g.WARNING,
            "locked": g.LOCKED}[state]
    fill = {"owned": "#123E36", "maxed": "#3A2C10", "available": "#1B3A50", "short": "#3A2A18",
            "locked": "#161E30"}[state]
    if state == "available":
        t = 0.5 - 0.5 * math.cos(2 * math.pi * frame / frames)
        halo = g.rgb(g.GOLD, round(40 + 110 * t))
        d.ellipse((0, 0, 31, 31), fill=halo)
        ring = g.mix(g.GOLD_DARK, "#FFF0B0", 0.35 + 0.65 * t)
    if state == "maxed":
        d.ellipse((0, 0, 31, 31), fill=g.rgb(g.GOLD, 90))
    d.ellipse((1, 1, 30, 30), fill=g.rgb(fill), outline=g.rgb(ring) if isinstance(ring, str) else ring, width=3)
    d.ellipse((4, 4, 27, 27), outline=g.rgb(BRANCH_COLORS[branch], 70 if state != "locked" else 30), width=1)
    picture = sp.node_sprite(index).resize((24, 24), Image.NEAREST)
    if state == "locked":
        gray = ImageEnhance.Color(picture).enhance(0.15)
        gray = ImageEnhance.Brightness(gray).enhance(0.55)
        picture = gray
    elif state == "short":
        picture = ImageEnhance.Brightness(picture).enhance(0.85)
    image.alpha_composite(picture, (4, 4))
    if state in ("owned", "maxed"):
        mark = sp.sprite("check").crop((1, 2, 15, 14)).resize((12, 10), Image.NEAREST)
        d.ellipse((19, 19, 31, 31), fill=g.rgb(g.SUCCESS if state == "owned" else g.GOLD), outline=g.rgb(g.BG_DEEP))
        d.line((22, 25, 24, 28, 29, 21), fill=g.rgb(g.BG_DEEP), width=2)
        del mark
    if state == "maxed":
        for x, y in ((3, 4), (27, 3), (2, 22)):
            d.line((x - 2, y, x + 2, y), fill=g.rgb("#FFF6C8"), width=1)
            d.line((x, y - 2, x, y + 2), fill=g.rgb("#FFF6C8"), width=1)
    if state == "locked":
        lock = sp.sprite("lock").crop((3, 2, 13, 14)).resize((10, 12), Image.NEAREST)
        image.alpha_composite(lock, (21, 19))
    if state == "short":
        d.ellipse((20, 20, 31, 31), fill=g.rgb(g.WARNING), outline=g.rgb(g.BG_DEEP))
        d.rectangle((25, 22, 26, 27), fill=g.rgb(g.BG_DEEP))
        d.rectangle((25, 29, 26, 29), fill=g.rgb(g.BG_DEEP))
    return image


def node_icons():
    frames = 12
    for i in range(21):
        crown = i % 7 == 6
        for state in ("owned" if not crown else "maxed", "short", "locked"):
            g.icon(AREA, f"node_{i}_{state}", badge(i, state))
        strip = Image.new("RGBA", (32, 32 * frames), (0, 0, 0, 0))
        for f in range(frames):
            strip.alpha_composite(badge(i, "available", f, frames), (0, 32 * f))
        g.icon(AREA, f"node_{i}_available", strip)
        g._json({"animation": {"frametime": 2, "interpolate": True, "width": 32, "height": 32}},
                "textures", "item", "legendy", "ui", AREA, f"node_{i}_available.png.mcmeta")


def node_picture(index, state):
    """Badge for previews (first frame)."""
    return badge(index, state, 3, 12)


def plain_icon(name, gem=None, plate=None):
    """A 16x16 sprite as a 32x32 icon, optionally on a round plate."""
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    if plate:
        d = ImageDraw.Draw(image)
        d.ellipse((1, 1, 30, 30), fill=g.rgb(plate[0]), outline=g.rgb(plate[1]), width=2)
    image.alpha_composite(sp.scaled(name, 2, gem))
    return image


ICONS = {
    # name: (sprite, plate)
    "members": ("members", None), "invite": ("invite", None), "ranking": ("ranking", None),
    "treasury": ("treasury", None), "stats": ("stats", None), "bosses": ("bosses", None),
    "chronicle": ("chronicle", None), "tree": ("tree", None), "manage": ("manage", None),
    "leave": ("leave", None), "profile": ("profile", None), "help": ("help", None),
    "banner": ("banner", None), "coins_1": ("coins_1", None), "coins_2": ("coins_2", None),
    "coins_3": ("coins_3", None), "coins_4": ("coins_4", None), "sack": ("sack", None),
    "quill": ("quill", None), "check": ("check", None), "cross": ("cross", None),
    "medal_1": ("medal_1", None), "medal_2": ("medal_2", None), "medal_3": ("medal_3", None),
    "role_leader": ("role_leader", None), "role_officer": ("role_officer", None),
    "role_member": ("role_member", None), "flag": ("flag", None), "flag_done": ("flag_done", None),
    "filter": ("filter", None), "search": ("search", None), "lock": ("lock", None),
    "hourglass": ("hourglass", None), "door": ("door", None), "upgrade": ("upgrade", None),
    "demote": ("demote", None), "scroll": ("scroll", None),
    "event_founded": ("banner", None), "event_deposit": ("coins_3", None),
    "event_join": ("person_plus", None), "event_leave": ("person_minus", None),
    "event_kick": ("person_x", None), "event_leader": ("role_leader", None),
    "event_officer": ("role_officer", None), "event_demote": ("demote", None),
    "event_upgrade": ("upgrade", None), "event_boss": ("bosses", None), "event_goal": ("flag", None),
    "event_goal_done": ("flag_done", None), "event_other": ("scroll", None),
}


def menu_icons():
    for name, (sprite_name, plate) in ICONS.items():
        g.icon(AREA, name, plain_icon(sprite_name, plate=plate))
    for b in range(3):
        g.icon(AREA, f"branch_{b}", branch_emblem(b))
    g.icon(AREA, "coins_off", ImageEnhance.Color(plain_icon("coins_2")).enhance(0.1))
    frames = 10
    strip = Image.new("RGBA", (32, 32 * frames), (0, 0, 0, 0))
    for f in range(frames):
        strip.alpha_composite(sparkle(f, frames), (0, 32 * f))
    g.icon(AREA, "sparkle", strip)
    g._json({"animation": {"frametime": 2, "interpolate": False, "width": 32, "height": 32}},
            "textures", "item", "legendy", "ui", AREA, "sparkle.png.mcmeta")


def sparkle(frame, frames):
    """Coins jumping out of the treasury with twinkles (after a deposit)."""
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    coin = sp.sprite("coins_1").crop((4, 7, 12, 15))
    for i, (x0, phase) in enumerate(((5, 0.0), (14, 0.33), (23, 0.66))):
        t = (frame / frames + phase) % 1.0
        y = 26 - 34 * t + 26 * t * t
        if 0 <= t < 0.9:
            image.alpha_composite(coin, (round(x0 + (i - 1) * 4 * t), max(0, min(24, round(y)))))
    for i, (x, y) in enumerate(((4, 5), (26, 8), (16, 2), (9, 15), (24, 20))):
        a = 0.5 + 0.5 * math.sin(2 * math.pi * (frame / frames + i * 0.27))
        if a > 0.35:
            r = 1 + round(2 * a)
            col = g.rgb("#FFF6C8", round(255 * a))
            d.line((x - r, y, x + r, y), fill=col, width=1)
            d.line((x, y - r, x, y + r), fill=col, width=1)
    return image


def branch_emblem(branch):
    """Round emblem of a branch: its colour and its first node's art."""
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.regular_polygon((16, 16, 15), 6, rotation=30, fill=g.rgb(BRANCH_DARK[branch]), outline=g.rgb(BRANCH_COLORS[branch]))
    d.regular_polygon((16, 16, 13), 6, rotation=30, outline=g.rgb(BRANCH_COLORS[branch], 120))
    picture = sp.node_sprite(branch * 7 + (3 if branch != 1 else 3)).resize((24, 24), Image.NEAREST)
    image.alpha_composite(picture, (4, 4))
    return image


# ---------------------------------------------------------------------------------------------
# Overlay glyphs.

def overlay(char, name, width, height, top, draw):
    """Registers glyph ``char`` (``width`` x ``height`` GUI px, top at y=``top``); advance = width + 1."""
    image = Image.new("RGBA", (S(width), S(height)), (0, 0, 0, 0))
    draw(ImageDraw.Draw(image), image)
    r, gg, b, a = image.getpixel((image.width - 1, image.height - 1))
    image.putpixel((image.width - 1, image.height - 1), (r, gg, b, max(a, 1)))
    g.glyph(AREA, char, name, image, height, 13 - top)


HOME_BAR_Y, GOAL_BAR_Y, RAID_BAR_Y = 45, 63, 63


def overlays():
    def segment(d, image):
        d.rectangle((0, 0, image.width - 1, image.height - 1), fill=(255, 255, 255, 255))
        d.rectangle((0, 0, image.width - 1, 1), fill=(255, 255, 255, 255))
        d.rectangle((0, image.height - 2, image.width - 1, image.height - 1), fill=(190, 190, 190, 255))
    overlay(SEG_HOME, "seg_home", 2, 4, HOME_BAR_Y, segment)
    overlay(SEG_GOAL, "seg_goal", 2, 4, GOAL_BAR_Y, segment)
    overlay(SEG_RAID, "seg_raid", 2, 4, RAID_BAR_Y + 0, segment)
    for level in range(4):
        for shape in ("\\", "/"):
            char = EDGE_FIRST + 2 * level + (shape == "/")

            def line(d, image, shape=shape):
                w, h = image.size
                if shape == "\\":
                    d.line((S(1), S(1), w - S(1), h - S(1)), fill=(255, 255, 255, 255), width=4)
                else:
                    d.line((S(1), h - S(1), w - S(1), S(1)), fill=(255, 255, 255, 255), width=4)
            overlay(char, f"edge_{level}_{'a' if shape == chr(92) else 'b'}", 20, 20, 26 + 18 * level - 1, line)


def edge_geometry(branch, parent, child):
    """(x of the glyph's left edge, level, shape) of the line between two nodes of ``branch``."""
    (px, py), (cx, cy) = slot_center(node_slot(branch * 7 + parent)), slot_center(node_slot(branch * 7 + child))
    level = (min(py, cy) - 26) // 18
    shape = "\\" if (cx - px) * (cy - py) > 0 else "/"
    return min(px, cx) - 1, level, shape


# ---------------------------------------------------------------------------------------------
# Windows.

def base(title=None, accent="#0F2540"):
    image = g.canvas()
    background(image, accent)
    title_strip(image, title)
    return image


def crest(image, x, y, scale=2):
    """The guild banner hanging from a golden rod (GUI px top-left)."""
    picture = art("banner", scale)
    glow(image, x + 8 * scale, y + 8 * scale, 12 * scale, g.GOLD, 60)
    paste(image, picture, x, y)


def window_home(manager):
    image = base(None, "#123B5A")
    # Banner and info (rows 0..1).
    gradient_panel(image, (6, 18, 170, 52), "#163E57", "#10283E", outline="#2A5A74", radius=3)
    crest(image, 9, 18.5, 2)
    d = ImageDraw.Draw(image)
    # Development bar frame (live segments: 3 branches x 7, x = 48 + branch*25 + i*3).
    for b in range(3):
        x0 = 47 + b * 25
        d.rounded_rectangle((S(x0), S(HOME_BAR_Y - 1.5), S(x0 + 22), S(HOME_BAR_Y + 5)), radius=S(1.5),
                            fill=g.rgb(g.BG_DEEP), outline=g.rgb(BRANCH_DARK[b]), width=2)
        for i in range(7):
            x = x0 + 1 + i * 3
            d.rectangle((S(x), S(HOME_BAR_Y), S(x + 2) - 1, S(HOME_BAR_Y + 4) - 1), fill=g.rgb("#22304A"))
    # Chronicle (slots 7, 8, 16, 17).
    box = slot_box(7, 17)
    gradient_panel(image, (box[0] + 0.5, box[1] + 0.5, box[2] - 0.5, box[3] - 0.5), "#24405E", "#162A44",
                   outline=g.GOLD_DARK)
    paste(image, art("chronicle", 1.5), 139, 18.5)
    fit_label(image, (box[0], 43, box[2], 51), "Kronika", 6, g.TEXT)
    # Tiles rows 2..4.
    tile(image, 18, 20, "Członkowie")
    tile(image, 27, 29, "Zaproś gracza" if manager else "Mój profil")
    tile(image, 36, 38, "Ranking wpłat")
    tile(image, 24, 26, "Skarbiec", accent=g.GOLD_DARK)
    tile(image, 33, 35, "Statystyki")
    tile(image, 42, 44, "Bossowie", accent="#8E2230")
    # The tree: big central tile.
    box = slot_box(21, 41)
    gradient_panel(image, (box[0] + 0.5, box[1] + 0.5, box[2] - 0.5, box[3] - 0.5), "#1F5A4A", "#123548",
                   outline=g.GOLD, radius=4)
    glow(image, 88, 70, 22, "#6BCB4B", 70)
    paste(image, art("tree", 2), 72, 52)
    fit_label(image, (box[0], 85, box[2], 93), "Drzewko rozwoju", 6.2, g.GOLD)
    bottom_bar(image, (45, 49, 53), extra=[
        (46, 47, "Zarządzanie" if manager else "Opuść gildię", g.GOLD_DARK if manager else "#8E2230"),
        (51, 52, "Jak to działa?", "#3A4E6E")])
    return image


def window_noguild():
    image = base("Gildie Legend", "#123B5A")
    gradient_panel(image, (6, 18, 97, 52), "#163E57", "#10283E", outline="#2A5A74", radius=3)
    crest(image, 9, 18.5, 2)
    for i, (icon, text) in enumerate((("coins_3", "Wspólny skarbiec"), ("tree", "Premie w walce"),
                                      ("ranking", "Ranking, kronika"))):
        paste(image, art(icon, 0.5), 44, 20 + i * 10.5)
        fit_label(image, (52, 20 + i * 10.5, 97, 28 + i * 10.5), text, 5.2, g.TEXT)
    # Invitations panel header (cols 5..8, rows 0..1).
    gradient_panel(image, (99, 18, 170, 52), "#1D3B5A", "#122840", outline=g.TURQUOISE, radius=3)
    paste(image, art("scroll", 1), 103, 20)
    label(image, (122, 27), "Zaproszenia", 6.2, g.TEXT)
    # Create button (cols 0..3, rows 2..3).
    box = slot_box(18, 30)
    gradient_panel(image, (box[0] + 0.5, box[1] + 0.5, box[2] - 0.5, box[3] - 0.5), "#2B6A4E", "#174430",
                   outline=g.SUCCESS, radius=4)
    paste(image, art("banner", 1), 10, 55)
    paste(image, art("person_plus", 1), 27, 55)
    fit_label(image, (box[0] + 1, 72, box[2] - 1, 80), "Załóż gildię", 6.6, g.TEXT)
    fit_label(image, (box[0] + 1, 80, box[2] - 1, 87), "nazwa: 3–16 znaków", 4.6, g.MUTED)
    tile(image, 36, 39, None, icon=True, accent="#3A4E6E")
    # Invitation rows (cols 4..8, rows 2..4).
    for row in range(3):
        first = 22 + row * 9
        tile(image, first, first + 2, None, accent="#2A5A74", icon=False)
        well(image, first + 3, outline=g.SUCCESS)
        well(image, first + 4, outline=g.ERROR)
    bottom_bar(image, (45, 49, 53), extra=[(51, 52, "Jak to działa?", "#3A4E6E")])
    return image


def window_tree():
    image = g.canvas()
    background(image, "#0F2540")
    # Branch columns.
    for b in range(3):
        x0 = 7 + 54 * b
        gradient_panel(image, (x0 + 0.5, 17.5, x0 + 53.5, 106), g.mix(BRANCH_DARK[b], g.BG, 0.25),
                       g.mix(BRANCH_DARK[b], g.BG, 0.75), outline=g.mix(BRANCH_COLORS[b], g.BG, 0.45), radius=3)
        # Laurels around the crown and a faint emblem in the upper diamond.
        cx, cy = slot_center(1 + 3 * b)
        glow(image, cx, cy, 13, g.GOLD, 70)
        cx2, cy2 = slot_center(10 + 3 * b)
        em = branch_emblem(b)
        em = em.resize((S(14), S(14)), Image.NEAREST)
        em.putalpha(em.getchannel("A").point(lambda a: a * 0.35))
        image.alpha_composite(em, (S(cx2 - 7), S(cy2 - 7)))
    # Header: the three branch names (rank written live at the right).
    gradient_panel(image, (4, 2, 172, 16), "#1B4A5F", "#123548", outline=g.TURQUOISE)
    for b in range(3):
        x0 = 7 + 54 * b
        label(image, (x0 + 4, 9.4), BRANCH_NAMES[b], 6, BRANCH_COLORS[b])
    d = ImageDraw.Draw(image)
    # Dim lines of the graph (lit ones are overlay glyphs).
    for b in range(3):
        for parent, child in EDGES:
            (px, py), (cx, cy) = slot_center(node_slot(b * 7 + parent)), slot_center(node_slot(b * 7 + child))
            d.line((S(px), S(py), S(cx), S(cy)), fill=g.rgb(g.LOCKED), width=4)
    bottom_bar(image, (45, 49, 53))
    for first, last in ((46, 48), (50, 52)):
        gradient_panel(image, slot_box(first, last, 1), "#10273A", "#0C1C2E", outline="#24405C", radius=2)
    label(image, (29, 111.5), "Skarbiec", 4.6, g.MUTED)
    label(image, (102, 111.5), "Wspólny cel", 4.6, g.MUTED)
    return image


BRANCH_ICON = ("node_3", "node_10", "node_17")


def window_node():
    image = base("Ulepszenie", "#123B5A")
    box = slot_box(0, 20)
    gradient_panel(image, (box[0] + 0.5, box[1] + 0.5, 60.5, box[3] - 0.5), "#163E57", "#10283E",
                   outline="#2A5A74", radius=4)
    glow(image, 34, 44, 20, g.GOLD, 50)
    d = ImageDraw.Draw(image)
    d.ellipse((S(34 - 13), S(44 - 13), S(34 + 13), S(44 + 13)), outline=g.rgb(g.GOLD_DARK), width=2)
    gradient_panel(image, (62, 17.5, 169.5, 70.5), "#163E57", "#10283E", outline="#2A5A74", radius=4)
    for i, name in enumerate(("Koszt", "Skarbiec", "Brakuje")):
        x0 = 7 + 54 * i
        gradient_panel(image, (x0 + 1, 72, x0 + 53, 88), "#10273A", "#0C1C2E", outline="#24405C", radius=3)
        label(image, (x0 + 27, 76.5), name, 4.6, g.MUTED, anchor="mm")
    gradient_panel(image, (8, 90, 168, 105), "#10273A", "#0C1C2E", outline="#24405C", radius=3)
    bottom_bar(image, (45, 46, 53))
    box = slot_box(47, 51, 1)
    gradient_panel(image, box, "#1D5168", "#123548", outline=g.GOLD, radius=3)
    return image


def window_treasury():
    image = base("Skarbiec gildii", "#2A3A20")
    gradient_panel(image, (6, 18, 170, 52), "#2A3A2E", "#13283A", outline=g.GOLD_DARK, radius=3)
    glow(image, 30, 36, 22, g.GOLD, 120)
    paste(image, art("treasury", 2), 13, 19)
    for x, y in ((8, 44), (42, 46), (46, 40)):
        paste(image, art("coins_1", 0.5), x, y)
    for x, y in ((15, 20), (44, 24), (12, 34)):
        d = ImageDraw.Draw(image)
        d.line((S(x - 1.5), S(y), S(x + 1.5), S(y)), fill=g.rgb("#FFF6C8"), width=2)
        d.line((S(x), S(y - 1.5), S(x), S(y + 1.5)), fill=g.rgb("#FFF6C8"), width=2)
    label(image, (58, 21.5), "Saldo gildii", 4.8, g.MUTED)
    paste(image, art("coins_2", 0.5), 57, 26)
    d = ImageDraw.Draw(image)
    d.line((S(58), S(37.5), S(166), S(37.5)), fill=g.rgb("#2A5A74"), width=1)
    label(image, (58, 40.5), "Twoje PG", 4.6, g.MUTED)
    label(image, (112, 40.5), "Twój wkład", 4.6, g.MUTED)
    # Goal row (row 2): text and bar.
    gradient_panel(image, (6, 54, 170, 70), "#10273A", "#0C1C2E", outline="#24405C", radius=3)
    paste(image, art("flag", 0.5), 9, 55.5)
    bar = (10, GOAL_BAR_Y - 1.5, 166, GOAL_BAR_Y + 5.5)
    d.rounded_rectangle(tuple(S(v) for v in bar), radius=S(1.5), fill=g.rgb(g.BG_DEEP), outline=g.rgb(g.GOLD_DARK),
                        width=2)
    # Deposit buttons (rows 3..4).
    amounts = ("100", "500", "1 000", "5 000", "Całe saldo", "Inna kwota")
    for i, text in enumerate(amounts):
        first = 27 + 9 * (i // 3) + 3 * (i % 3)
        tile(image, first, first + 2, text + (" PG" if i < 4 else ""), accent=g.GOLD_DARK,
             sub=None if i < 4 else None, fill=("#2A3F2E", "#162C2A"))
    bottom_bar(image, (45, 49, 53), extra=[(46, 47, "Ranking wpłat", "#3A4E6E"), (51, 52, "Kronika", "#3A4E6E")])
    return image


def window_confirm(kind):
    title = {"deposit": "Potwierdź wpłatę", "confirm": "Potwierdzenie"}[kind]
    image = base(title, "#2A3A20" if kind == "deposit" else "#3A1A28")
    gradient_panel(image, (6, 18, 170, 88), "#163E57", "#10283E", outline="#2A5A74", radius=4)
    if kind == "deposit":
        glow(image, 88, 34, 20, g.GOLD, 110)
        paste(image, art("coins_4", 2), 72, 18)
    else:
        glow(image, 88, 32, 16, g.WARNING, 90)
        d = ImageDraw.Draw(image)
        d.regular_polygon((S(88), S(33), S(13)), 3, rotation=0, fill=g.rgb("#3A2A18"), outline=g.rgb(g.WARNING))
        d.rectangle((S(87), S(27), S(89) - 1, S(36)), fill=g.rgb(g.WARNING))
        d.rectangle((S(87), S(38.5), S(89) - 1, S(40.5)), fill=g.rgb(g.WARNING))
    for first, last, text, color, fill in ((36, 39, "Potwierdź", g.SUCCESS, ("#2B6A4E", "#174430")),
                                           (41, 44, "Anuluj", g.ERROR, ("#6A2B36", "#401720"))):
        box = slot_box(first, last)
        gradient_panel(image, (box[0] + 0.5, box[1] + 0.5, box[2] - 0.5, box[3] - 0.5), *fill, outline=color, radius=4)
        well(image, first, outline=color)
        fit_label(image, (box[0] + 18, box[1], box[2], box[3]), text, 7, g.TEXT)
    bottom_bar(image, (45, 53))
    return image


def list_rows(image, rows=5, head=True, accent="#2A5A74"):
    for r in range(rows):
        box = slot_box(9 * r, 9 * r + 8)
        gradient_panel(image, (box[0] + 0.5, box[1] + 0.5, box[2] - 0.5, box[3] - 0.5), "#173F55", "#10283E",
                       outline=accent, radius=3)
        if head:
            well(image, 9 * r, outline=accent)


def page_pill(image):
    gradient_panel(image, (26, 126.5, 150, 137.5), "#14223C", "#0E1830", outline="#24405C", radius=3)


def window_ranking():
    image = g.canvas()
    background(image, "#2A2A10")
    gradient_panel(image, (4, 2, 172, 16), "#1B4A5F", "#123548", outline=g.GOLD)
    laurel(image, 46, 9, -1)
    laurel(image, 112, 9, 1)
    g.text(ImageDraw.Draw(image), (79, 9.2), "Ranking wpłat", 7.5, g.TEXT)
    gradient_panel(image, (126, 4.5, 169, 13.5), "#0E2A3A", "#0A1E2C", outline=g.TURQUOISE, radius=3)
    label(image, (147.5, 9.2), "od aktualizacji", 4.3, g.TURQUOISE, anchor="mm")
    list_rows(image)
    for r in range(5):
        well(image, 9 * r + 1, outline=g.GOLD_DARK)
    bottom_bar(image, (45, 47, 49, 51, 53))
    page_pill(image)
    return image


def window_chronicle():
    image = g.canvas()
    background(image, "#1A2440")
    gradient_panel(image, (4, 2, 172, 16), "#1B4A5F", "#123548", outline=g.TURQUOISE)
    paste(image, art("chronicle", 0.5), 40, 5)
    paste(image, art("chronicle", 0.5), 128, 5)
    g.text(ImageDraw.Draw(image), (88, 9.2), "Kronika gildii", 7.5, g.TEXT)
    list_rows(image)
    bottom_bar(image, (45, 46, 47, 49, 51, 53))
    page_pill(image)
    return image


def window_members():
    image = base("Członkowie gildii", "#123B5A")
    list_rows(image)
    bottom_bar(image, (45, 46, 47, 49, 51, 53))
    page_pill(image)
    return image


def window_profile():
    image = base("Profil członka", "#123B5A")
    gradient_panel(image, (6, 18, 170, 52), "#163E57", "#10283E", outline="#2A5A74", radius=3)
    glow(image, 34, 30, 16, g.TURQUOISE, 70)
    well(image, 1, outline=g.GOLD)
    well(image, 10, outline="#2A5A74")
    for i, name in enumerate(("Wpłaty", "Zwycięstwa", "Ostatnia wygrana")):
        x0 = 7 + 54 * i
        gradient_panel(image, (x0 + 1, 54, x0 + 53, 70), "#10273A", "#0C1C2E", outline="#24405C", radius=3)
        label(image, (x0 + 27, 58.5), name, 4.6, g.MUTED, anchor="mm")
    for i in range(3):
        first = 27 + 3 * i
        tile(image, first, first + 11, None, accent="#2A5A74")
    bottom_bar(image, (45, 49, 53))
    return image


def window_invite():
    image = base("Zaproś gracza", "#123B5A")
    box = slot_box(0, 35)
    gradient_panel(image, (box[0], box[1], box[2], box[3]), "#132E44", "#0E2034", outline="#2A5A74", radius=3)
    for slot in range(36):
        well(image, slot, outline="#243A56")
    tile(image, 36, 39, "Szukaj po nicku", accent=g.TURQUOISE, sub="wpisz nick na czacie")
    gradient_panel(image, (79.5, 89.5, 169.5, 106), "#10273A", "#0C1C2E", outline="#24405C", radius=3)
    bottom_bar(image, (45, 47, 49, 51, 53))
    page_pill(image)
    return image


STATS_ROWS_NOW = (("coins_3", "Wpłaty graczy (ranking)"), ("members", "Wpłacający gracze"),
                  ("bosses", "Zwycięstwa członków"))
STATS_ROWS_ALL = (("treasury", "Saldo skarbca"), ("upgrade", "Kupione ulepszenia"),
                  ("coins_4", "Łączne wpłaty"), ("scroll", "W tym wcześniejsze środki"))
STATS_Y_NOW = (27, 37, 47)
STATS_Y_ALL = (67, 77, 87, 97)


def section(image, y, text):
    d = ImageDraw.Draw(image)
    w = d.textlength(text, font=g.font(5.6)) / 2
    d.line((S(10), S(y), S(88 - w / 2 - 5), S(y)), fill=g.rgb(g.TURQUOISE), width=2)
    d.line((S(88 + w / 2 + 5), S(y), S(166), S(y)), fill=g.rgb(g.TURQUOISE), width=2)
    g.text(d, (88, y), text, 5.6, g.TURQUOISE)


def window_stats():
    image = base("Statystyki gildii", "#123B5A")
    section(image, 21.5, "Od aktualizacji panelu")
    for (icon, text), y in zip(STATS_ROWS_NOW, STATS_Y_NOW):
        gradient_panel(image, (8, y, 168, y + 9.5), "#173F55", "#10283E", outline="#2A5A74", radius=2)
        paste(image, art(icon, 0.5), 10, y + 0.7)
        label(image, (20, y + 4.9), text, 5.2, g.TEXT)
    section(image, 61.5, "Cała historia gildii")
    for (icon, text), y in zip(STATS_ROWS_ALL, STATS_Y_ALL):
        gold = icon == "coins_4"
        gradient_panel(image, (8, y, 168, y + 9.5), "#2E3A24" if gold else "#173F55", "#10283E",
                       outline=g.GOLD_DARK if gold else "#2A5A74", radius=2)
        paste(image, art(icon, 0.5), 10, y + 0.7)
        label(image, (20, y + 4.9), text, 5.2, g.GOLD if gold else g.TEXT)
    bottom_bar(image, (45, 47, 49, 53))
    page_pill(image)
    return image


def window_bosses():
    image = base("Bossowie gildii", "#3A1A28")
    gradient_panel(image, (6, 18, 170, 52), "#3A1E2E", "#1C1A30", outline="#8E2230", radius=3)
    glow(image, 24, 35, 16, "#E0483C", 80)
    paste(image, art("bosses", 2), 8, 19)
    # Raid (row 2).
    gradient_panel(image, (6, 54, 170, 70), "#2A1E40", "#181A34", outline="#5B3A9E", radius=3)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((S(10), S(RAID_BAR_Y - 1.5), S(103), S(RAID_BAR_Y + 5.5)), radius=S(1.5),
                        fill=g.rgb(g.BG_DEEP), outline=g.rgb("#5B3A9E"), width=2)
    # Top hunters (rows 3..4): 3 per row.
    for r in range(2):
        for i in range(3):
            first = 27 + 9 * r + 3 * i
            tile(image, first, first + 2, None, accent="#5A2A3A")
    bottom_bar(image, (45, 49, 53), extra=[(46, 48, "Próby mistrzów", "#8E2230")])
    return image


def window_manage():
    image = base("Zarządzanie gildią", "#2A3A20")
    tiles = (("Zaproś gracza", "lista online i nick"), ("Członkowie i rangi", "zastępcy, usuwanie"),
             ("Wspólny cel", "wybierz w drzewku"), ("Kup ulepszenia", "tylko lider"),
             ("Zmiany w składzie", "kronika: skład"), ("Opuść gildię", "lider: najpierw przekaż"))
    for i, (text, sub) in enumerate(tiles):
        first = 9 * (i // 2) + 5 * (i % 2)
        tile(image, first, first + 3, text, sub=sub, accent="#8E2230" if i == 5 else g.TURQUOISE)
    gradient_panel(image, (6, 72, 170, 105), "#10273A", "#0C1C2E", outline="#24405C", radius=3)
    label(image, (10, 77), "Twoje uprawnienia", 5, g.MUTED)
    bottom_bar(image, (45, 49, 53))
    return image


WINDOWS = [
    ("home_manager", lambda: window_home(True)),
    ("home_member", lambda: window_home(False)),
    ("noguild", window_noguild),
    ("tree", window_tree),
    ("node", window_node),
    ("treasury", window_treasury),
    ("deposit", lambda: window_confirm("deposit")),
    ("ranking", window_ranking),
    ("chronicle", window_chronicle),
    ("members", window_members),
    ("profile", window_profile),
    ("invite", window_invite),
    ("stats", window_stats),
    ("bosses", window_bosses),
    ("confirm", lambda: window_confirm("confirm")),
    ("manage", window_manage),
]


def build(gui):
    global g
    g = gui
    for index, (name, draw) in enumerate(WINDOWS):
        g.window(AREA, index, draw())
    overlays()
    node_icons()
    menu_icons()
    live.build(g)


if __name__ == "__main__":
    if len(sys.argv) >= 3 and sys.argv[1] == "preview":
        import legendy_gui_guild_preview
        legendy_gui_guild_preview.main(sys.argv[2])
    else:
        print(__doc__)
