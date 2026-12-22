"""Windows of the Colosseum stations and the anvil (area "menu", indices 17..22 of legendy_gui_menu.py).

Until 2026-12-23 they shared one plain board with bare vanilla items; Fiq asked for readable menus. Now each has its own
painted window: labels under everything, prices on the buttons, and a button that cannot be used is grey. Everything
that changes (numbers, the state of a button) is written over the window by Java: MenuArt, StationScreen, ForgeScreen.

register(menu) adds the windows, the overlays and the large weapon models to the menu module before it builds.
"""
import json
import os

from PIL import Image, ImageDraw

M = None  # legendy_gui_menu, set by register()

BUTTON = (160, 16)          # the wide button of row 4 (slots 36..44), drawn at x = 8 (MenuArt.WIDE_WIDTH)
PATHS = ((30, "Siła", "więcej obrażeń", "#FF7A6A"), (33, "Skupienie", "szybsze moce", "#5AA9FF"))
RECORD_ROWS = 5
FOES = [11, 12, 13, 14, 15, 20, 21, 22, 23, 24]
GALLERY_SLOTS = [11, 12, 13, 14, 15, 20, 21, 22, 23, 24, 29, 30, 31, 32, 33]
LIGHT_WELL = "#33456A"      # behind dark figures
BIG_WEAPON = 2.1


def _row_y(row):
    return 17 + 18 * row


def _board(top=18, bottom=107):
    """The dark content panel under a one-line title bar."""
    image = M.base_window()
    M.title_bar(image)
    M.plate(image, (7, top, 169, bottom), fill="#14243a", edge="#2b4a5f", radius=4, light=False)
    return image


def _wells(image, slots, outline, fill=LIGHT_WELL):
    d = ImageDraw.Draw(image)
    for slot in slots:
        M.G.well(d, *M.G.slot_xy(slot), fill=fill, outline=outline)


# ---------------------------------------------------------------------------------------------
# The anvil.

def window_forge():
    """Header: name of the weapon (live) and the crystals. Left: the weapon and its level. Right: progress to the next
    level, damage now and then. Row 3: the two paths. Row 4: the price button. Row 5: back, help, armoury, close."""
    image = M.base_window()
    M.header(image, "", None, emblem=M.pic_anvil(), accent="#F6C453")
    M.text(image, (40, 26), "Ulepszanie broni", 5.5, "#B9C6DE", anchor="lm")
    M.pill_box(image, (111, 12, 168, 27))
    M.put(image, M.pic_gem(), (118, 19.5), 8, 8)
    d = ImageDraw.Draw(image)
    x0, y0, x1, y1 = M.box_of(9, 29)
    M.plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#14324a", edge="#F6C453", radius=4)
    M.glow(image, (34, 57), 18, "#20D6C7", 110)
    d.ellipse((M.s(18), M.s(67), M.s(50), M.s(74)), fill=M.rgb("#5a6478"), outline=M.rgb("#9AA8C4"), width=M.s(.75))
    M.text(image, (11.5, 82.6), "Poziom", 4.8, "#F6C453", anchor="lm")
    x0, y0, x1, y1 = M.box_of(12, 26)
    M.plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#123548", edge="#20D6C7", radius=4)
    M.text(image, (66, 46.8), "Następny poziom", 4.8, "#F1F5FF", anchor="lm")
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((M.s(65), M.s(53), M.s(166), M.s(59)), radius=M.s(2), fill=M.rgb("#0A1020"),
                        outline=M.rgb("#2b6a7f"), width=1)
    for k in range(1, 10):
        x = 65.5 + k * 10
        d.line((M.s(x), M.s(54), M.s(x), M.s(58)), fill=M.rgb("#24324F"), width=1)
    M.text(image, (66, 64.8), "Obrażenia", 4.8, "#F1F5FF", anchor="lm")
    for index in range(2):
        first = PATHS[index][0]
        box = M.box_of(first, first + 2)
        _path_plate(image, (box[0] + 1, box[1] + 1, box[2] - 1, box[3] - 1), index, False)
    _wide_plate(image, (8, 90, 168, 106), "Przekuj na wyższy poziom", "#242C3E", "#505A70", "#9AA8C4")
    M.wide_button(image, 49, 51, "Zbrojownia", M.pic_swords(), size=5)
    return image


def _path_plate(image, box, index, on):
    _, name, effect, color = PATHS[index]
    x0, y0, x1, y1 = box
    M.plate(image, box, fill="#1d5a3a" if on else "#1a2c48", edge="#64E99B" if on else "#3b5672", radius=4)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((M.s(x0 + 2.5), M.s(y0 + 3.5), M.s(x0 + 5), M.s(y1 - 3.5)), radius=M.s(1), fill=M.rgb(color))
    M.text(image, (x0 + 7, y0 + 5.4), name, 5.2, "#F1F5FF", anchor="lm")
    M.text(image, (x0 + 7, y0 + 11.7), effect, 4.3, "#D6F5E2" if on else "#B9C6DE", anchor="lm")
    if on:
        tick = M.icon_node("done").resize((M.s(8), M.s(8)), Image.LANCZOS)
        image.alpha_composite(tick, (M.s(x1 - 9), M.s(y0 + 1)))


def overlay_path(index):
    def paint():
        image = Image.new("RGBA", (M.s(52), M.s(16)), (0, 0, 0, 0))
        _path_plate(image, (0, 0, 52, 16), index, True)
        M._force_width(image)
        return image
    return paint


def _wide_plate(image, box, label, fill, edge, color, center=False):
    x0, y0, x1, y1 = box
    M.plate(image, box, fill=fill, edge=edge, radius=4)
    if center:
        M.text(image, ((x0 + x1) / 2, (y0 + y1) / 2 + .3), label, 6.4, color)
    else:
        M.text(image, (x0 + 8, (y0 + y1) / 2 + .3), label, 6.4, color, anchor="lm")


def overlay_wide(label, fill="#1d6b45", edge="#64E99B", color="#F1F5FF", center=False):
    def paint():
        w, h = BUTTON
        image = Image.new("RGBA", (M.s(w), M.s(h)), (0, 0, 0, 0))
        _wide_plate(image, (0, 0, w, h), label, fill, edge, color, center)
        M._force_width(image)
        return image
    return paint


def overlay_grows():
    """The arrow between the damage now and the damage of the next level."""
    image = Image.new("RGBA", (M.s(8), M.s(6)), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.line((M.s(.5), M.s(3), M.s(5), M.s(3)), fill=M.rgb("#64E99B"), width=M.s(1))
    d.polygon([(M.s(8) - 1, M.s(3)), (M.s(4.5), M.s(.5)), (M.s(4.5), M.s(5.5))], fill=M.rgb("#64E99B"))
    M._force_width(image)
    return image


def big_weapons():
    """Models ``mchosting:legendy/big/bron/<id>``: the weapon of the anvil, twice as large as an item in a slot."""
    folder = os.path.join(M.G._ns(), "items", "legendy", "bron")
    if not os.path.isdir(folder):
        return
    for file in sorted(os.listdir(folder)):
        name = file[:-5]
        path = os.path.join(M.G._ns(), "models", "item", "legendy", "bron", file)
        if not os.path.exists(path):
            continue
        with open(path, encoding="utf-8") as f:
            gui = json.load(f).get("display", {}).get("gui")
        if gui is None:
            continue
        x, y, z = gui["translation"]
        M.G._json({"parent": f"mchosting:item/legendy/bron/{name}", "display": {"gui": {
            "rotation": gui["rotation"],
            "translation": [round(x * BIG_WEAPON, 3), round(y * BIG_WEAPON + 4.5, 3), z],
            "scale": [round(v * BIG_WEAPON, 4) for v in gui["scale"]]}}},
            "models", "item", "legendy", "big", "bron", file)
        M.G._json({"model": {"type": "minecraft:model", "model": f"mchosting:item/legendy/big/bron/{name}"},
                   "oversized_in_gui": True}, "items", "legendy", "big", "bron", file)


# ---------------------------------------------------------------------------------------------
# Daily quest.

def window_daily():
    image = M.base_window()
    M.header(image, "Zlecenie dnia", "Jedno zadanie na każdy dzień", emblem=M.pic_scroll(), accent="#F6C453")
    x0, y0, x1, y1 = M.box_of(9, 31)
    M.plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#123548", edge="#20D6C7", radius=4)
    M.text(image, ((x0 + x1) / 2, y0 + 7), "Zadanie", 5, "#F6C453")
    M.put(image, M.pic_skull(), ((x0 + x1) / 2, y0 + 23), 22, 20, glow_color="#FF6464")
    M.text(image, ((x0 + x1) / 2, y0 + 39.5), "Pokonaj bossa", 6.4, "#F1F5FF")
    M.text(image, ((x0 + x1) / 2, y0 + 47.5), "w dowolnym lochu", 5.2, "#B9C6DE")
    x0, y0, x1, y1 = M.box_of(14, 35)
    M.plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#123548", edge="#2b6a7f", radius=4)
    M.text(image, ((x0 + x1) / 2, y0 + 7), "Nowe zadanie za", 5, "#F6C453")
    M.put(image, M.pic_clock(), ((x0 + x1) / 2, y0 + 23), 20, 20)
    M.text(image, ((x0 + x1) / 2, y0 + 37.8), "godziny : minuty", 4.2, "#9AA8C4")
    _wide_plate(image, (8, 90, 168, 106), "Jeszcze niewykonane", "#242C3E", "#505A70", "#B9C6DE")
    return image


# ---------------------------------------------------------------------------------------------
# Hall of records.

def window_records():
    """Five rows, one per dungeon of the region: number (live), name, best time (live). The title is live."""
    image = M.base_window()
    M.title_bar(image)
    for row in range(RECORD_ROWS):
        y0 = _row_y(row)
        boss = row == RECORD_ROWS - 1
        M.plate(image, (8, y0 + 1, 168, y0 + 17), fill="#2a2440" if boss else "#123548",
                edge="#F6C453" if boss else "#2b6a7f", radius=4)
        M.put(image, M.pic_trophy() if boss else M.pic_gate(), (18, y0 + 9), 12, 12)
        M.text(image, (45, y0 + 9.4), M.ROOMS[row], 6.4, "#F1F5FF", anchor="lm")
        M.text(image, (112, y0 + 9.4), "rekord", 4.6, "#9AA8C4", anchor="rm")
    return image


# ---------------------------------------------------------------------------------------------
# Bestiary, gallery, trade.

def window_bestiary():
    image = _board()
    M.text(image, (M.W / 2, 27), "Zwykli przeciwnicy", 6, "#F1F5FF")
    _wells(image, FOES, "#20D6C7")
    x0, y0, x1, y1 = M.box_of(28, 34)
    M.plate(image, (x0 + 1, y0 + 2, x1 - 1, y1 + 1), fill="#2a2440", edge="#F6C453", radius=4)
    _wells(image, [31], "#F6C453", "#4A3D66")
    M.text(image, (x0 + 6, y0 + 9.8), "Boss krainy", 5.6, "#F6C453", anchor="lm")
    M.text(image, (101, y0 + 9.8), "najedź: atak", 5, "#D8C9F0", anchor="lm")
    M.text(image, (M.W / 2, 99), "Najedź na postać, aby poznać jej rolę", 5.2, "#9AA8C4")
    return image


def window_gallery():
    image = _board()
    M.text(image, (M.W / 2, 27), "Pomocnicy po pełnym ulepszeniu", 6, "#F1F5FF")
    _wells(image, GALLERY_SLOTS, "#A46BFF")
    tick = M.icon_node("done").resize((M.s(8), M.s(8)), Image.LANCZOS)
    image.alpha_composite(tick, (M.s(48), M.s(95)))
    M.text(image, (59, 99.2), "masz tego pomocnika", 5.2, "#9AA8C4", anchor="lm")
    return image


TRADE_STEPS = [("Zaproś partnera do duetu", "/legendy zapros NICK"),
               ("Każdy wybiera kopię do oddania", "Shift+PPM na pomocniku w kolekcji"),
               ("Sprawdźcie oferty i potwierdźcie", "wymiana działa, gdy oboje klikniecie")]


def window_trade():
    image = M.base_window()
    M.header(image, "Targ duetu", "Wymiana kopii pomocników z partnerem", emblem=M.pic_duo())
    for row, (what, how) in enumerate(TRADE_STEPS):
        y0 = _row_y(row + 1)
        M.plate(image, (8, y0 + 1, 168, y0 + 17), fill="#123548", edge="#2b6a7f", radius=4)
        d = ImageDraw.Draw(image)
        d.ellipse((M.s(12), M.s(y0 + 3), M.s(24), M.s(y0 + 15)), fill=M.rgb("#0A1020"), outline=M.rgb("#F6C453"),
                  width=M.s(.75))
        M.text(image, (18, y0 + 9.3), str(row + 1), 7, "#F6C453")
        M.text(image, (29, y0 + 6.2), what, 5.6, "#F1F5FF", anchor="lm")
        M.text(image, (29, y0 + 12.6), how, 4.6, "#B9C6DE", anchor="lm")
    _wide_plate(image, (8, 90, 168, 106), "Otwórz pomocników", "#1d6b45", "#64E99B", "#F1F5FF", center=True)
    return image


def register(menu):
    global M
    M = menu
    menu.WINDOWS.update({menu.BESTIARY: window_bestiary, menu.RECORDS: window_records, menu.DAILY: window_daily,
                         menu.GALLERY: window_gallery, menu.TRADE: window_trade, menu.FORGE: window_forge})
    menu.OVERLAY.update({"path0": 0xE0C0, "path1": 0xE0C1, "forge_on": 0xE0C2, "forge_max": 0xE0C3, "grows": 0xE0C4,
                         "forge_pip": 0xE0C5, "daily_claim": 0xE0C6, "daily_done": 0xE0C7})
    gold = {"fill": "#5a4a1d", "edge": "#F6C453", "color": "#FFE9B0"}
    menu.OVERLAYS.update({
        "path0": (overlay_path(0), 72), "path1": (overlay_path(1), 72),
        "forge_on": (overlay_wide("Przekuj na wyższy poziom"), 90),
        "forge_max": (overlay_wide("Najwyższy poziom • gotowe", center=True, **gold), 90),
        "grows": (overlay_grows, 62), "forge_pip": (menu.overlay_pip, 54),
        "daily_claim": (overlay_wide("Odbierz nagrodę"), 90),
        "daily_done": (overlay_wide("Odebrano • wróć jutro", **gold), 90),
    })
