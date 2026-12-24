"""The windows of the guild (area "guild" of legendy_gui.py) and everything that is laid over them, the font
``mchosting:legendy_gildia`` (Java: GuildArt and the screens it names). The look is that of legendy_gui_look.py, the
pictures are in legendy_gui_guild_art.py.

Names, numbers and sentences are written by the plugin with the live letters of legendy_letters.py; words that never
change are painted here. Buttons that are not always there, signs and nodes are the sheets of SHEETS
(legendy_gui_sheets.py), which GuildArt.Sheet counts in the same order (GuildFontTest compares the two).

Until 2026-12-24 these windows were drawn at half the size. Fiq: "menu gildii text low quality oraz ikonki".

Preview of the windows and of all sheets: python3 legendy_gui_guild.py <folder>
"""
import os
import sys

from PIL import Image, ImageDraw

import legendy_figures as figures
import legendy_gui as G
import legendy_gui_duo as duo
import legendy_gui_guild_art as art
import legendy_gui_look as L
import legendy_gui_sheets as sheets
import legendy_gui_squad as squad
import legendy_letters

FONT, FIRST = "legendy_gildia", 0xE000
(HOME_MANAGER, HOME_MEMBER, NO_GUILD, TREE, NODE, TREASURY, DEPOSIT, RANKING, CHRONICLE, MEMBERS, PROFILE, INVITE, STATS, BOSSES,
 CONFIRM, MANAGE) = range(16)                               # GuildArt

GREEN, GREY, RED, AMBER, BLUE = duo.GREEN, duo.GREY, duo.RED, duo.AMBER, duo.BLUE
TREE_TONE, GOLD_TONE, BOOK_TONE = ("#23603A", "#7CE88F"), ("#7A5A1C", "#F6C453"), ("#7B4D35", "#FFC070")
PLATE, WELL, STRIP = ("#22335F", "#121C38", "#4C6BAA"), ("#17264A", "#101B36", "#34507F"), ("#1B2B50", "#121D38", "#34507F")
MUTED, PALE, DIM = "#A9B9DD", "#C9D6F5", "#7F8DB0"
# The branches of the tree (GuildTree.BRANCH_NAMES): name, colours, what each upgrade adds to.
BRANCHES = (("Furia", ("#7A2F1C", "#FF9A5A"), ("obrażeń", "broni")),
            ("Bastion", ("#264E95", "#7DB4FF"), ("osłony", "na start sali")),
            ("Więź", ("#1B6B49", "#6BE0A6"), ("mocy", "kompanów")))


def s(v):
    return L.s(v)


def box_of(first, last):
    return L.box_of(first, last)


def row_y(row):
    return 17 + 18 * row


def middle(box):
    return (box[0] + box[2]) / 2, (box[1] + box[3]) / 2


# ---- pieces -------------------------------------------------------------------------------------------------------------


def base(title=None, picture=None):
    """The window with its slim bar; the plugin writes at the right end of the bar."""
    image = L.window()
    top, low, edge = (L.mix(c, L.GUILD[0], t) for c, t in ((L.HEAD, .5), (L.HEAD_LOW, .28), (L.HEAD_EDGE, .6)))
    L.panel(image, (4, 3.5, G.W - 4, 16.5), top, low, edge, 2.8)
    if picture is not None:
        L.put(image, picture, (17, 10), 19, 12)
    if title:
        L.text(image, (29.5, 10.4), title, 7.6, L.WHITE, "lm")
    return image


def _faded(picture, part=.5, color=0.):
    """A picture of something that cannot be used now: grey (but for a part of its colour) and half transparent."""
    grey = Image.blend(picture.convert("LA").convert("RGBA"), picture, color)
    grey.putalpha(picture.getchannel("A").point(lambda v: round(v * part)))
    return grey


def tile(image, slot, name, picture, tone, under=None, seed=0, off=False, size=5.8, pic=(32, 17.5)):
    """A big button of 3 x 2 slots: a picture, its name and a small line (painted, or live from the plugin)."""
    x0, y0, x1, y1 = box_of(slot, slot + 11)
    top, edge = GREY if off else tone
    L.panel(image, (x0, y0, x1, y1), top if not off else "#1A2542", L.TILE_LOW, edge if not off else "#3B4A70", 2.6)
    if not off:
        for x, y, r in (((x0 + 5, y0 + 6, 1.2), (x1 - 5, y0 + 14.5, 1.1)), ((x1 - 5, y0 + 5.4, 1.2), (x0 + 5, y0 + 15, 1.1)))[seed % 2]:
            L.spark(image, x, y, r, edge, 220)
    mid = (x0 + x1) / 2
    L.put(image, _faded(picture) if off else picture, (mid, y0 + 10.5), *pic, None if off else edge,
          inside=(x0 + .5, y0 + .5, x1 - .5, y1 - .5))
    L.text(image, (mid, y0 + 23), name, L.fitting(name, x1 - x0 - 3.5, size), DIM if off else L.WHITE)
    if under:
        L.text(image, (mid, y0 + 29.8), under, L.fitting(under, x1 - x0 - 3, 4.7), "#66749A" if off else MUTED)


def bar(image, first, last, words, tone, picture=None, size=5.6, pic=(11, 10.5), color=L.WHITE):
    """A button one row high, the picture and the words together in its middle."""
    x0, y0, x1, y1 = box = box_of(first, last)
    L.panel(image, box, tone[0], L.mix(tone[0], L.TILE_LOW, .55), tone[1], 2.4)
    room = x1 - x0 - 4 - (pic[0] + 2.5 if picture is not None else 0)
    size = L.fitting(words, room, size)
    wide = L.width_of(words, size) + (pic[0] + 2.5 if picture is not None else 0)
    left, y = (x0 + x1 - wide) / 2, (y0 + y1) / 2
    if picture is not None:
        L.put(image, picture, (left + pic[0] / 2, y), *pic)
        left += pic[0] + 2.5
    L.text(image, (left, y + .3), words, size, color, "lm")


def question(image):
    """The button in the last but one slot that says how it all works."""
    box = box_of(52, 52)
    L.panel(image, box, L.SLATE[0], L.mix(L.SLATE[0], L.TILE_LOW, .55), L.SLATE[1], 2.4)
    x, y = middle(box)
    L.text(image, (x, y + .3), "?", 9.4, "#BFE4FF")


def plate(image, box, tone=PLATE, radius=2.6):
    L.panel(image, box, *tone, radius)


def label(image, xy, words, size=5, color=PALE, anchor="mm", width=None):
    L.text(image, xy, words, L.fitting(words, width, size) if width else size, color, anchor)


def list_panel(image, first=0, last=4):
    """The ground of a list: rows ``first`` to ``last``. The lines between the rows come with the rows (LINE)."""
    L.panel(image, (6.5, row_y(first) + .6, 169.5, row_y(last) + 17.9), *WELL, 2.8)


def pager(image):
    """The ground of the page number between its two arrows, slots 46 to 48."""
    box = box_of(46, 48)
    L.panel(image, box, "#0D1833", "#0D1833", "#26385F", 2.4)


_seen = {}


def boss(zone, w, h):
    """A boss of the game (legendy_figures.py)."""
    key = zone, w, h
    if key not in _seen:
        _seen[key] = figures.figure(figures.boss(zone, figures.PORTRAIT[zone]), s(w), s(h))
    return _seen[key]


# ---- windows ------------------------------------------------------------------------------------------------------------


def window_home(manager):
    """The guild: its parts, the actions of the player and the bonuses. The plugin writes the name and all numbers."""
    image = base(None, L.shield())
    tile(image, 0, "Drzewko", art.tree(), TREE_TONE)
    tile(image, 3, "Skarbiec", art.vault(), GOLD_TONE, seed=1)
    tile(image, 6, "Członkowie", art.people(), L.MAP)
    tile(image, 18, "Ranking", art.cup(), L.EGGS, seed=1)
    tile(image, 21, "Bossowie", boss(6, 40, 26), L.TRIALS, pic=(34, 19))
    tile(image, 24, "Kronika", art.chronicle(), BOOK_TONE, seed=1)
    if manager:
        bar(image, 36, 38, "Zaproś", GREEN, art.handshake())
        bar(image, 39, 41, "Statystyki", L.SLATE, L.chart())
        bar(image, 42, 44, "Zarządzaj", AMBER, duo.gear())
    else:
        bar(image, 36, 38, "Mój profil", BLUE, duo.pic_person())
        bar(image, 39, 41, "Statystyki", L.SLATE, L.chart())
        bar(image, 42, 44, "Opuść", RED, duo.door())
    bonuses(image)
    question(image)
    return image


BONUS_SIGNS = (L.crossed, L.shield, lambda: L.emblem("paw", 64, "#9BF0C0"))
BONUS_X = (34, 70, 105)                                     # middle of the three signs; the numbers begin 6 px further


def bonuses(image):
    """The three bonuses of the guild at the bottom; they lead to the tree."""
    plate(image, box_of(46, 51), STRIP)
    for x, sign in zip(BONUS_X, BONUS_SIGNS):
        L.put(image, sign(), (x, 116.2), 11, 10.5)


def window_none():
    """Without a guild: what it is good for, the invitations and the way to a guild of one's own."""
    image = base("Gildie", L.shield())
    tile(image, 0, "Bonusy w walce", L.crossed(), L.WEAPONS, "dla całej gildii", size=5.4)
    tile(image, 3, "Wspólny skarbiec", art.vault(), GOLD_TONE, "kupuje ulepszenia", 1, size=5.4)
    tile(image, 6, "Razem na bossów", boss(6, 40, 26), L.TRIALS, "rajd i ranking", size=5.4, pic=(34, 19))
    list_panel(image, 2, 4)
    bar(image, 46, 51, "Załóż gildię", GREEN, art.banner(), 6.6, (12, 12.5))
    question(image)
    return image


# ---- the tree

NODE_COLUMNS = (1, 0, 2, 1, 0, 2, 1)                        # of the seven upgrades of a branch (GuildArt.OFFSET)
NODE_ROWS = (4, 3, 3, 2, 1, 1, 0)
EDGES = ((0, 1), (0, 2), (1, 3), (2, 3), (3, 4), (3, 5), (4, 6), (5, 6))        # GuildTree.EDGES


def node_center(branch, node):
    return 16 + 18 * (3 * branch + NODE_COLUMNS[node]), 26 + 18 * NODE_ROWS[node]


def window_tree():
    image = L.window()
    for b, (name, (top, edge), _) in enumerate(BRANCHES):
        x0 = 7 + 54 * b
        L.panel(image, (x0 + .75, 3.5, x0 + 53.25, 16.5), top, L.mix(top, L.TILE_LOW, .4), edge, 2.8)
        L.put(image, BONUS_SIGNS[b](), (x0 + 7.4, 10), 10.5, 9.5)
        L.text(image, (x0 + 13.4, 10.4), name, 5.8, L.WHITE, "lm")
        L.panel(image, (x0 + .75, 17.6, x0 + 53.25, 106.7), L.mix(top, "#0E1730", .62), L.mix(top, "#0C1428", .82), L.mix(edge, "#16244A", .62), 2.8)
        d = ImageDraw.Draw(image)
        for parent, child in EDGES:
            (ax, ay), (bx, by) = node_center(b, parent), node_center(b, child)
            for color, wide in (("#070D1E", 3.2), (L.mix(edge, "#1A2748", .68), 1.6)):
                d.line((s(ax), s(ay), s(bx), s(by)), fill=G.rgb(color), width=s(wide))
    bar_plain(image, 46, 48, GOLD_TONE, art.vault(), (13, 11))
    bar_plain(image, 49, 51, L.EGGS, art.flag(), (10, 11))
    question(image)
    return image


def bar_plain(image, first, last, tone, picture, pic):
    """A button whose words the plugin writes behind the picture, from 17 px on."""
    x0, y0, x1, y1 = box = box_of(first, last)
    L.panel(image, box, tone[0], L.mix(tone[0], L.TILE_LOW, .55), tone[1], 2.4)
    L.put(image, picture, (x0 + 9, (y0 + y1) / 2), *pic)


NODE_LOOKS = 4                                              # bought, affordable, too expensive, closed (GuildArt.look)


def node_plate(image, branch, node, look, box):
    """An upgrade as it stands in the tree."""
    x0, y0, x1, y1 = box
    top, edge = BRANCHES[branch][1]
    picture = art.node(7 * branch + node)
    if look == 0:
        L.panel(image, box, L.mix(top, edge, .38), L.mix(top, edge, .02), edge, 3, .75)
    elif look == 1:
        L.panel(image, box, "#6A5220", "#33291A", "#FFD25A", 3, .75)
    elif look == 2:
        L.panel(image, box, "#2A3A68", "#17223F", "#8494BE", 3)
    else:
        L.panel(image, box, L.mix("#141D38", edge, .06), "#0F172D", L.mix("#2C3A5E", edge, .16), 3)
        picture = _faded(picture, .58, .62)
    size = (x1 - x0) * .7
    L.put(image, picture, ((x0 + x1) / 2, (y0 + y1) / 2), size, size, shadow=look < 3)
    if look == 0:
        _tick(image, x1 - 3.1, y1 - 3.1, 2.9)


def _tick(image, x, y, r):
    d = ImageDraw.Draw(image)
    d.ellipse((s(x - r), s(y - r), s(x + r), s(y + r)), fill=G.rgb("#1F7A4C"), outline=G.rgb("#A8FFC9"), width=2)
    d.line([(s(x + a * r), s(y + b * r)) for a, b in ((-.5, .02), (-.12, .42), (.52, -.38))], fill=G.rgb(L.WHITE), width=s(.75), joint="curve")


# ---- one upgrade

LEFT, CENTER, RIGHT = box_of(0, 20), box_of(3, 23), box_of(6, 26)       # three cards, three rows high


def _cards(image):
    for box, edge in ((LEFT, "#3E568C"), (CENTER, "#5D7FBF"), (RIGHT, "#3E568C")):
        L.panel(image, box, "#22335F", "#121C38", edge, 3)


def window_node():
    """One upgrade: what the guild has now, the upgrade, what it will have."""
    image = base()
    _cards(image)
    label(image, (middle(LEFT)[0], LEFT[1] + 6.4), "Teraz", 5.6)
    label(image, (middle(RIGHT)[0], RIGHT[1] + 6.4), "Po zakupie", 5.6, "#A5F7C4")
    plate(image, box_of(27, 35), STRIP)
    bar_plain(image, 46, 52, GOLD_TONE, art.vault(), (13, 11))
    label(image, (43, 116.3), "W skarbcu", 5.4, "#FFE9B0", "lm")
    return image


# ---- money

AMOUNTS = ("100", "500", "1 000", "5 000", "Wszystko")      # GuildMoneyScreens.AMOUNTS
AMOUNT_SLOTS = (18, 21, 24, 27, 30, 33)


def _amount(image, k, slot, off=False):
    picture = art.gift(k) if k < 4 else art.sack()
    if off:
        bar(image, slot, slot + 2, AMOUNTS[k], ("#1A2542", "#33415F"), _faded(picture), 6 if k < 4 else 5.4, (13, 11), DIM)
    else:
        bar(image, slot, slot + 2, AMOUNTS[k], GOLD_TONE, picture, 6.4 if k < 4 else 5.6, (13, 11))


def window_treasury():
    image = base("Skarbiec", art.vault())
    left, right = box_of(0, 12), box_of(4, 17)
    L.panel(image, left, "#6A4E1A", "#1E1C2A", GOLD_TONE[1], 2.8)
    L.put(image, art.vault(), (left[0] + 17, middle(left)[1]), 30, 27, GOLD_TONE[1], inside=(left[0] + .5, left[1] + .5, left[2] - .5, left[3] - .5))
    label(image, (left[0] + 35, left[1] + 10.6), "W skarbcu", 5, "#FFE9B0", "lm")
    plate(image, right)
    trough(image, GOAL_BAR)
    for k in range(5):
        _amount(image, k, AMOUNT_SLOTS[k])
    bar(image, 33, 35, "Inna kwota", L.TEAL, art.quill(), 5.2, (10.5, 10.5))
    plate(image, box_of(36, 44), STRIP)
    bar(image, 46, 48, "Ranking", L.EGGS, art.cup(), pic=(12, 11))
    bar(image, 49, 51, "Wpłaty", BOOK_TONE, art.chronicle(), pic=(13, 11))
    question(image)
    return image


def window_deposit():
    """What the player and the treasury have before and after."""
    image = base("Wpłata do skarbca", art.vault())
    for box, words, picture, tone in ((LEFT, "Twoje punkty", art.sack(), L.TEAL), (RIGHT, "Skarbiec gildii", art.vault(), GOLD_TONE)):
        L.panel(image, box, L.mix(tone[0], "#22335F", .45), "#121C38", tone[1], 3)
        x = middle(box)[0]
        label(image, (x, box[1] + 6.4), words, 5.2, L.WHITE, width=box[2] - box[0] - 4)
        L.put(image, picture, (x, box[1] + 18.2), 22, 15.4, tone[1])
    x, y = middle(CENTER)

    def arrow(d, u):
        L.poly(d, u, ((0, 32), (112, 32), (112, 6), (168, 50), (112, 94), (112, 68), (0, 68)), "#2FA96B")
        L.poly(d, u, ((0, 32), (112, 32), (112, 6), (168, 50), (0, 50)), "#7CF0B0")
    L.put(image, L._drawing(168, 100, arrow), (x, y - 2), 28, 17, "#64E99B")
    plate(image, box_of(27, 35), STRIP)
    box = box_of(36, 44)
    L.panel(image, box, L.mix(GREEN[0], "#FFFFFF", .06), L.mix(GREEN[0], L.TILE_LOW, .4), GREEN[1], 2.8, .75)
    box = box_of(46, 52)
    L.text(image, (middle(box)[0], middle(box)[1] + .3), "Wpłaty nie da się cofnąć.", 5.4, "#FFC98A")
    return image


# ---- lists


def window_ranking():
    image = base("Ranking wpłat", art.cup())
    list_panel(image)
    pager(image)
    bar(image, 49, 51, "Wpłać", GOLD_TONE, art.point(), 6, (10.5, 10.5))
    question(image)
    return image


def window_members():
    image = base("Członkowie", art.people())
    list_panel(image)
    pager(image)
    question(image)
    return image


def window_invite():
    image = base("Zaproś gracza", art.handshake())
    list_panel(image)
    pager(image)
    bar(image, 49, 51, "Wpisz nick", L.TEAL, duo.glass(), 5.4, (10, 10))
    question(image)
    return image


TABS = (("Wszystko", 0, 3), ("Skarbiec", 3, 2), ("Skład", 5, 2), ("Bossowie", 7, 2))       # Chronicle.Filter: words, slot, slots


def _tab(image, k, on, x=None):
    words, first, slots = TABS[k]
    x0, y0, x1, y1 = box_of(first, first + slots - 1)
    if x is not None:
        x0, x1 = x + .75, x + .75 + x1 - x0
    top, low, edge = ((L.mix(BOOK_TONE[0], "#FFFFFF", .06), L.mix(BOOK_TONE[0], L.TILE_LOW, .45), BOOK_TONE[1]) if on
                      else ("#1B2A50", "#142040", "#304775"))
    L.panel(image, (x0, y0, x1, y1), top, low, edge, 2.4)
    L.text(image, ((x0 + x1) / 2, (y0 + y1) / 2 + .3), words, L.fitting(words, x1 - x0 - 3.4, 5.6), L.WHITE if on else MUTED)


def window_chronicle():
    image = base("Kronika", art.chronicle())
    for k in range(len(TABS)):
        _tab(image, k, False)
    list_panel(image, 1, 4)
    pager(image)
    return image


# ---- a member

ROWS = ((art.point, "Wpłaty"), (L.crossed, "Wygrane walki"), (L.clock, "Ostatnia"))


def window_profile():
    image = base(None, None)
    x0, y0, x1, y1 = LEFT
    L.panel(image, LEFT, "#2A4684", "#121C38", L.GUILD[1], 3)
    soft = Image.new("RGBA", image.size, (0, 0, 0, 0))
    ImageDraw.Draw(soft).ellipse((s(x0 + 9), s(y0 + 34), s(x1 - 9), s(y0 + 43)), fill=G.rgb("#0A1226", 190))
    image.alpha_composite(soft)
    for x, y, r in ((x0 + 6, y0 + 9, 1.3), (x1 - 6, y0 + 13, 1.2), (x0 + 7, y0 + 29, 1), (x1 - 7, y0 + 31, 1.1)):
        L.spark(image, x, y, r, L.GUILD[1], 220)
    for row, (picture, words) in enumerate(ROWS):
        box = box_of(3 + 9 * row, 8 + 9 * row)
        plate(image, box)
        L.put(image, picture(), (box[0] + 9, middle(box)[1]), 11.5, 11)
        label(image, (box[0] + 18, middle(box)[1] + .3), words, 5.4, PALE, "lm")
    plate(image, box_of(46, 52), STRIP)
    return image


# ---- numbers


def _sum(image, slot, words, picture, tone):
    """A tile with a number: the plugin writes it under the picture and over the words."""
    x0, y0, x1, y1 = box = box_of(slot, slot + 11)
    L.panel(image, box, L.mix(tone[0], "#22335F", .3), "#121C38", tone[1], 2.6)
    mid = (x0 + x1) / 2
    L.put(image, picture, (mid, y0 + 8.6), 26, 13, inside=(x0 + .5, y0 + .5, x1 - .5, y1 - .5))
    label(image, (mid, y0 + 30), words, 5, PALE, width=x1 - x0 - 4)


def _between(image, x, sign):
    """A plus or an equals sign on the edge of two tiles."""
    d = ImageDraw.Draw(image)
    y = 35.5
    d.ellipse((s(x - 5), s(y - 5), s(x + 5), s(y + 5)), fill=G.rgb("#0C1530"), outline=G.rgb("#7DA9FF"), width=3)
    if sign == "+":
        d.rectangle((s(x - 2.6), s(y - .6), s(x + 2.6), s(y + .6)), fill=G.rgb(L.WHITE))
        d.rectangle((s(x - .6), s(y - 2.6), s(x + .6), s(y + 2.6)), fill=G.rgb(L.WHITE))
    else:
        for dy in (-1.5, 1.5):
            d.rectangle((s(x - 2.4), s(y + dy - .6), s(x + 2.4), s(y + dy + .6)), fill=G.rgb(L.WHITE))


def window_stats():
    image = base("Statystyki", L.chart())
    _sum(image, 0, "w skarbcu", art.vault(), GOLD_TONE)
    _sum(image, 3, "wydane na drzewko", art.tree(), TREE_TONE)
    _sum(image, 6, "razem wpłacone", art.gift(3), BLUE)
    _between(image, 61.5, "+")
    _between(image, 115.5, "=")
    _sum(image, 18, "kupione ulepszenia", art.node(6), L.WEAPONS)
    _sum(image, 21, "wygrane walki", L.crossed(), L.TRIALS)
    _sum(image, 24, "osoby z wpłatą", art.people(), L.MAP)
    plate(image, box_of(36, 44), STRIP)
    bar(image, 46, 48, "Ranking", L.EGGS, art.cup(), pic=(12, 11))
    bar(image, 49, 51, "Kronika", BOOK_TONE, art.chronicle(), pic=(13, 11))
    question(image)
    return image


def window_bosses():
    image = base("Bossowie", L.crossed())
    x0, y0, x1, y1 = box = box_of(0, 17)

    def back(p):
        L.spikes(p, "#B8324E")
    L.panel(image, box, "#6A2440", "#1A1428", L.TRIALS[1], 2.8, picture=back)
    inside = (x0 + .5, y0 + .5, x1 - .5, y1 - .5)
    for zone, x, w, h, drop in ((3, 100, 40, 30, 4), (8, 152, 40, 34, 3), (6, 127, 44, 36, 2)):
        L.put(image, boss(zone, w, h), (x, middle(box)[1] + drop), w, h, inside=inside)
    label(image, (x0 + 5, y0 + 6.6), "Wygrane walki", 5.4, "#FFD0D6", "lm")
    x0, y0, x1, y1 = box = box_of(18, 26)
    L.panel(image, box, "#3A2468", "#171738", "#B98AFF", 2.6)
    label(image, (x0 + 4, y0 + 5.6), "Rajd świata: Nox", 5.2, L.WHITE, "lm")
    trough(image, RAID_BAR)
    for place, tone in enumerate((("#5A4520", "#F6C453"), ("#3B4A6C", "#C9D6F5"), ("#573522", "#E79A63"))):
        _hunter(image, 27 + 3 * place, place + 1, tone)
    bar(image, 46, 51, "Próby Mistrzów", L.TRIALS, L.crossed(), 6.2, (13, 12))
    question(image)
    return image


def _hunter(image, slot, place, tone):
    """The tile of one of the three best hunters: the medal; the head stands in the middle slot, the plugin writes below."""
    x0, y0, x1, y1 = box = box_of(slot, slot + 11)
    L.panel(image, box, tone[0], "#141E3C", L.mix(tone[1], "#22335F", .25), 2.6)
    L.put(image, art.place(place), (x0 + 9.5, y0 + 9.5), 13, 14)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((s(x0 + 17.5), s(y0 + .8), s(x0 + 35.5), s(y0 + 18.4)), radius=s(2), fill=G.rgb("#0C1530", 150))


GOAL_BAR, RAID_BAR = (104, 37, 62), (11, 64, 72)            # left, top and width of what fills the bars (GuildArt)
BAR_HIGH = 5


def trough(image, bar_of):
    x, y, wide = bar_of
    L.panel(image, (x - 1, y - 1, x + wide + 1, y + BAR_HIGH + 1), "#070D1E", "#0B1329", "#3A5080", 1.8)


# ---- questions and duties


def window_confirm():
    image = base()
    plate(image, box_of(0, 26))
    wide(image, 27, "Nie, wróć", L.SLATE)
    return image


def wide(image, slot, words, tone, size=6.8):
    """A button of 4 x 2 slots."""
    x0, y0, x1, y1 = box = box_of(slot, slot + 12)
    L.panel(image, box, L.mix(tone[0], "#FFFFFF", .04), L.mix(tone[0], L.TILE_LOW, .5), tone[1], 2.8)
    x, y = middle(box)
    L.text(image, (x, y + .3), words, L.fitting(words, x1 - x0 - 6, size))


def window_manage():
    image = base("Zarządzanie", duo.gear())
    tile(image, 0, "Zaproś gracza", art.handshake(), GREEN, "albo wpisz nick", size=5.6, pic=(26, 17))
    tile(image, 3, "Członkowie", art.people(), L.MAP, "rangi i usuwanie", 1)
    tile(image, 6, "Wspólny cel", art.flag(), L.EGGS, "wybierz w drzewku")
    _manage_buy(image)
    tile(image, 21, "Zmiany w składzie", art.chronicle(), BOOK_TONE, "kto doszedł i odszedł", size=5.4)
    _manage_leave(image)
    plate(image, box_of(36, 44), STRIP)
    return image


def _manage_buy(image, slot=18, off=False):
    tile(image, slot, "Ulepszenia", art.tree(), TREE_TONE, "kupuje lider" if off else "kup w drzewku", 1, off)


def _manage_leave(image, slot=24, off=False):
    tile(image, slot, "Opuść gildię", duo.door(), RED, "lider nie może" if off else "wpłaty zostają", 1, off, 5.6, (20, 17))


WINDOWS = {HOME_MANAGER: lambda: window_home(True), HOME_MEMBER: lambda: window_home(False), NO_GUILD: window_none, TREE: window_tree,
           NODE: window_node, TREASURY: window_treasury, DEPOSIT: window_deposit, RANKING: window_ranking, CHRONICLE: window_chronicle,
           MEMBERS: window_members, PROFILE: window_profile, INVITE: window_invite, STATS: window_stats, BOSSES: window_bosses,
           CONFIRM: window_confirm, MANAGE: window_manage}

# ---- what is laid over them ---------------------------------------------------------------------------------------------


def _line(image):
    ImageDraw.Draw(image).line((s(10), s(35) + 1, s(166), s(35) + 1), fill=G.rgb("#2C4270"), width=2)


def _mine(image):
    """The row of the player."""
    L.panel(image, (7.4, 18, 168.6, 35), "#234A78", "#1A3158", "#4FC3E8", 2.2)


def _empty(picture):
    return lambda image: L.put(image, picture(), (88, 44), 36, 20, "#5F86D8")


def _row_button(words, tone, picture):
    def paint(image):
        x0, y0, x1, y1 = 116, 18, 168, 34
        L.panel(image, (x0, y0, x1, y1), tone[0], L.mix(tone[0], L.TILE_LOW, .5), tone[1], 2.6)
        size = L.fitting(words, 37, 5.8)
        left = (x0 + x1 - L.width_of(words, size) - 11) / 2
        L.put(image, picture(), (left + 4.5, 26), 9, 8)
        L.text(image, (left + 11, 26.3), words, size, L.WHITE, "lm")
    return paint


def _refuse(image):
    L.panel(image, (98, 54, 114, 70), RED[0], L.mix(RED[0], L.TILE_LOW, .5), RED[1], 2.6)
    L.put(image, duo.cross(), (106, 62), 7, 7)


def _event(picture, color):
    def paint(image):
        L.panel(image, (8.5, 36.5, 23.5, 51.5), color, L.mix(color, "#0C1428", .5), L.mix(color, "#FFFFFF", .42), 2.6)
        L.put(image, picture(), (16, 44), 11.4, 11.4)
    return paint


def _place(n):
    return lambda image: L.put(image, art.place(n), (16, 26.2), 14, 15.2)


def _node(row, branch, node, look):
    y = row_y(row)
    return lambda image: node_plate(image, branch, node, look, (7.5, y + .5, 24.5, y + 17.5))


def _nodes(row):
    """The upgrades of a row of the tree: branch after branch, node after node, look after look (GuildArt.node)."""
    return [_node(row, b, n, look) for b in range(3) for n in range(7) if NODE_ROWS[n] == row for look in range(NODE_LOOKS)]


def _edge(rising):
    """A lit line between two upgrades, coloured by the plugin."""
    def paint(image):
        a, b = ((16, 98), (34, 80)) if rising else ((16, 80), (34, 98))
        for wide, alpha in ((4, 70), (2.2, 255)):
            layer = Image.new("RGBA", image.size, (255, 255, 255, 0))
            ImageDraw.Draw(layer).line((s(a[0]), s(a[1]), s(b[0]), s(b[1])), fill=(255, 255, 255, alpha), width=s(wide))
            image.alpha_composite(layer)
    return paint


def _goal_flag(image):
    """The upgrade the guild saves for."""
    d = ImageDraw.Draw(image)
    d.ellipse((s(15.4), s(17.2), s(25), s(26.8)), fill=G.rgb("#5D3C8F"), outline=G.rgb("#E3C8FF"), width=3)
    L.put(image, art.flag(), (20.6, 21.9), 5.8, 6, shadow=False)


def _branch(b):
    return lambda image: L.put(image, BONUS_SIGNS[b](), (17, 10), 19, 12.5)


def _picture(index):
    """The upgrade large in its window."""
    def paint(image):
        x, y = middle(CENTER)
        edge = BRANCHES[index // 7][1][1]
        L.put(image, art.node(index), (x, y - 3), 32, 32, edge, inside=(CENTER[0] + .5, CENTER[1] + .5, CENTER[2] - .5, CENTER[3] - 8))
    return paint


def _words(b):
    def paint(image):
        for i, words in enumerate(BRANCHES[b][2]):
            squad.ink(image, (middle(LEFT)[0], LEFT[1] + 38.6 + 6.6 * i), words, L.fitting(words, 48, 5.2), PALE)
    return paint


def _bought(image):
    """In place of the right card: nothing left to buy here."""
    L.panel(image, RIGHT, "#1F6A46", "#122B2E", "#64E99B", 3)
    x, y = middle(RIGHT)
    L.put(image, art.tick("#8FF5B8"), (x, y - 6), 22, 19, "#64E99B")
    L.text(image, (x, y + 11), "Kupione", 6.6)
    L.text(image, (x, y + 18), "działa zawsze", 4.8, "#BFF2D3")


def _goal(words, tone, done, color=L.WHITE, faded=False):
    def paint(image):
        flag = art.flag("#35B877", "#A5F7C4", True) if done else art.flag()
        bar(image, 36, 38, words, tone, _faded(flag) if faded else flag, 5.4, (9.5, 10.5), color)
    return paint


def _buy(tone, glow=False):
    def paint(image):
        L.panel(image, box_of(39, 44), L.mix(tone[0], "#FFFFFF", .16 if glow else .04), L.mix(tone[0], L.TILE_LOW, .15 if glow else .45),
                L.mix(tone[1], "#FFFFFF", .5) if glow else tone[1], 2.8, 1 if glow else .5)
    return paint


def _aim(index):
    """The upgrade the guild saves for, in the treasury."""
    return lambda image: node_plate(image, index // 7, index % 7, 1, (82.5, 25.5, 101.5, 44.5))


def _amount_off(k):
    if k < 5:
        return lambda image: _amount(image, k, 18, True)
    return lambda image: bar(image, 18, 20, "Inna kwota", ("#1A2542", "#33415F"), _faded(art.quill()), 5.2, (10.5, 10.5), DIM)


def _fill(k):
    """A piece of a bar, 1, 2, 4 ... 64 px long, coloured by the plugin."""
    def paint(image):
        wide = 1 << k
        d = ImageDraw.Draw(image)
        d.rectangle((0, 0, s(wide) - 1, s(BAR_HIGH) - 1), fill=(222, 222, 222, 255))
        d.rectangle((0, 0, s(wide) - 1, s(1.75) - 1), fill=(255, 255, 255, 255))
        d.rectangle((0, s(BAR_HIGH - 1), s(wide) - 1, s(BAR_HIGH) - 1), fill=(168, 168, 168, 255))
    return paint


def _act(name, under, picture, tone=GREEN, off=False, pic=(24, 17)):
    """What one can do with a member, at the place of the first of the three tiles."""
    return lambda image: tile(image, 27, name, picture(), tone, under, 0, off, 5.8, pic)


ACTS = [                                                    # GuildArt.Act
    _act("Awansuj", "na zastępcę", art.star, BLUE), _act("Odbierz rangę", "zostanie członkiem", art._demoted, AMBER),
    _act("Ranga", "nadaje ją lider", art.star, off=True), _act("Przekaż władzę", "zostanie liderem", art.crown, GOLD_TONE),
    _act("Przekaż władzę", "może tylko lider", art.crown, off=True),
    _act("Usuń z gildii", "wpłaty zostają", lambda: art._person("#FFE1E4", "x", "#FF7C86"), RED),
    _act("Usuń z gildii", "nie możesz", lambda: art._person("#FFFFFF", "x"), off=True),
    _act("Ranking", "Twoje miejsce", art.cup, L.EGGS), _act("Lista", "wszyscy w gildii", art.people, L.MAP, pic=(32, 17.5)),
    _act("Opuść gildię", "wpłaty zostają", duo.door, RED), _act("Opuść gildię", "lider nie może", duo.door, off=True),
]


def _asked(picture):
    return lambda image: L.put(image, picture(), (31, 44), 36, 36, "#7DA9FF", inside=(8.25, 18.25, 60, 70))


QUESTIONS = [_asked(p) for p in (duo.door, lambda: art._person("#FFE1E4", "x", "#FF7C86"), art.crown, art.star, art._demoted)]
YES = [lambda image, w=w, tone=tone: wide(image, 32, w, tone) for w, tone in (
    ("Opuść gildię", RED), ("Usuń z gildii", RED), ("Przekaż władzę", GOLD_TONE), ("Mianuj zastępcą", GREEN), ("Odbierz rangę", AMBER))]


def _raid(words, tone, color=L.WHITE):
    def paint(image):
        x0, y0, x1, y1 = 116, 54, 168, 70
        L.panel(image, (x0, y0, x1, y1), tone[0], L.mix(tone[0], L.TILE_LOW, .5), tone[1], 2.6)
        L.text(image, ((x0 + x1) / 2, 62.3), words, L.fitting(words, 47, 5.6), color)
    return paint


ROWS5, ROWS4 = tuple(18 * r for r in range(1, 5)), tuple(18 * r for r in range(1, 4))
# name, box (left, top, width, height), painters, how much lower they are drawn again; the order of GuildArt.Sheet.
SHEETS = (
    # The lists: lines, the row of the player, what is there when nobody is, buttons and signs of a row.
    ("line", (10, 35, 156, 1), [_line], ROWS4),
    ("mine", (7, 18, 162, 17), [_mine], ROWS5),
    ("nobody", (68, 33, 40, 22), [_empty(p) for p in (art.handshake, art.cup, art.people, art.chronicle)], (18, 21)),
    ("button", (116, 18, 52, 16), [_row_button("Dołącz", BLUE, duo.arrow), _row_button("Zaproś", GREEN, duo.letter),
                                   _row_button("Wysłane", AMBER, L.clock)], ROWS5),
    ("refuse", (98, 54, 16, 16), [_refuse], (18, 36)),
    ("tab", (7, 17, 54, 18), [lambda image, k=k: _tab(image, k, True, 7) for k in range(4)], ()),
    ("event", (8, 36, 16, 16), [_event(p, c) for p, c in art.EVENTS], ROWS4),
    ("medal", (8, 18, 16, 16), [_place(n) for n in (1, 2, 3)], (18, 36)),
    ("invite", (79, 107, 54, 18), [lambda image: bar(image, 49, 51, "Zaproś", GREEN, art.handshake())], ()),
    # The tree.
    *((f"node_{row}", (7, row_y(row), 18, 18), _nodes(row), ()) for row in range(5)),
    ("edge", (14, 78, 22, 22), [_edge(False), _edge(True)], (-18, -36, -54)),
    ("goal_flag", (15, 17, 11, 10), [_goal_flag], ROWS5),
    # One upgrade.
    ("branch", (7, 3, 20, 14), [_branch(b) for b in range(3)], ()),
    ("upgrade", (62, 18, 52, 44), [_picture(i) for i in range(21)], ()),
    ("bonus", (9, 51, 50, 17), [_words(b) for b in range(3)], ()),
    ("bought", (115, 17, 54, 54), [_bought], ()),
    ("goal", (7, 89, 54, 18), [_goal("Ustaw cel", L.EGGS, False), _goal("To jest cel", L.EGGS, True),
                               _goal("Cel", ("#1A2542", "#33415F"), False, DIM, True)], ()),
    ("buy", (61, 89, 108, 18), [_buy(GREEN), _buy(GREEN, True), _buy(("#4A2A2A", "#C98A6A")), _buy(("#1F2A48", "#3E4E74"))], ()),
    # The treasury and the bars.
    ("target", (82, 25, 20, 20), [_aim(i) for i in range(21)], ()),
    ("amount_off", (7, 53, 54, 18), [_amount_off(k) for k in range(6)], (18,)),
    ("fill", (0, 0, 64, BAR_HIGH), [_fill(k) for k in range(7)], (GOAL_BAR[1], RAID_BAR[1])),
    # A member, the questions, the duties, the raid.
    ("act", (7, 71, 54, 36), ACTS, ()),
    ("question", (8, 18, 52, 53), QUESTIONS, ()),
    ("yes", (97, 71, 72, 36), YES, ()),
    ("duty_off", (7, 53, 54, 36), [lambda image: _manage_buy(image, 18, True), lambda image: _manage_leave(image, 18, True)], ()),
    ("raid", (116, 54, 52, 16), [_raid("Dołącz", BLUE), _raid("Bierzesz udział", GREEN), _raid("Odbierz nagrodę", GOLD_TONE),
                                 _raid("Odebrane", ("#1D4A3A", "#4C9A74"), "#BFF2D3"), _raid("Cel zdobyty", GREY, MUTED)], ()),
)


def _cells():
    for name, box, painters, further in SHEETS:
        if name == "fill":
            yield name, box, painters, further              # painted at the edge of the window, used only further down
        else:
            yield name, box, painters, (box[1], *(box[1] + move for move in further))


# ---- build --------------------------------------------------------------------------------------------------------------


RING = 10                                                   # pictures of the ring around an upgrade that can be bought
HEAD_SCALE, HEAD_UP = 2.6, 15                               # the head on the card of a member; an ordinary one: 1 and 3


def _ring(k):
    """A golden ring that swells and fades (an item, because only items can move)."""
    import math
    t = .5 - .5 * math.cos(2 * math.pi * k / RING)
    image = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    big = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    for grow, wide, alpha in ((0, 14, 60 + 60 * t), (4, 7, 150 + 105 * t)):
        d.rounded_rectangle((grow, grow, 255 - grow, 255 - grow), radius=44, outline=G.rgb(L.mix("#FFC23D", "#FFF6CF", t), round(alpha)), width=wide)
    image.alpha_composite(big.resize((64, 64), Image.LANCZOS))
    return image


def _ring_item():
    strip = Image.new("RGBA", (64, 64 * RING), (0, 0, 0, 0))
    for k in range(RING):
        strip.paste(_ring(k), (0, 64 * k))
    G.icon("guild", "ring", strip)
    G._json({"animation": {"frametime": 2}}, "textures", "item", "legendy", "ui", "guild", "ring.png.mcmeta")


def _head_item():
    """The head of a member as large as the card of the profile (slot 10): the game draws it with the skin of the player."""
    G._json({"model": {"type": "minecraft:special", "base": "mchosting:item/legendy/ui/guild/head", "model": {"type": "minecraft:player_head"}},
             "oversized_in_gui": True}, "items", "legendy", "ui", "guild", "head.json")
    G._json({"parent": "minecraft:item/template_skull",
             "display": {"gui": {"rotation": [30, 45, 0], "translation": [0, HEAD_UP, 0], "scale": [HEAD_SCALE] * 3}}},
            "models", "item", "legendy", "ui", "guild", "head.json")


def build(_=None):
    for index, painter in WINDOWS.items():
        G.window("guild", index, painter())
    G._json({"providers": sheets.font(FONT, FIRST, _cells(), G._save)}, "font", FONT + ".json")
    legendy_letters.build()
    _ring_item()
    _head_item()


def preview(folder):
    os.makedirs(folder, exist_ok=True)
    for index, painter in WINDOWS.items():
        painter().save(os.path.join(folder, f"window_{index:02}.png"))

    def save(image, *path):
        ground = Image.new("RGBA", image.size, G.rgb("#17264A"))
        ground.alpha_composite(image)
        ground.save(os.path.join(folder, path[-1]))
    sheets.font(FONT, FIRST, _cells(), save)


if __name__ == "__main__":
    preview(sys.argv[1])
