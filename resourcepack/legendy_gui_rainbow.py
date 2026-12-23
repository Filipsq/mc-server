"""The window of the rainbow egg (area "menu", index 32 of legendy_gui_menu.py; Java: RainbowScreen).

Header: the way to the next sure companion and the shells the player has. Left: the egg on its altar and what it costs.
Right: the fifteen ultimate companions. Row 4: the five prizes with their chances. Row 5: the clover and the button that
opens the egg. Numbers, ticks and the state of the two buttons are written over the window by Java.

register(menu) adds the window and its overlays to the menu module before it builds.
"""
import math

from PIL import Image, ImageDraw

M = None  # legendy_gui_menu, set by register()

INDEX = 32                                                  # MenuArt.RAINBOW
COMPANIONS = [*range(13, 18), *range(22, 27), *range(31, 36)]   # RainbowScreen.COMPANIONS
# The colours of the windows in the egg itself (v2/ultimate.py EMBLEMS), in the order of the companions.
COLORS = ("#4fa8ff", "#6dffc8", "#ff9a3a", "#63e06a", "#ff5fa8", "#ffc83d", "#9a7bff", "#ff6a3a", "#ff8a1f", "#7fb0ff",
          "#ffe45c", "#8fe6ff", "#b6ff5a", "#ff4a5c", "#d46bff")
PRIZES = ("#20D6C7", "#FFAA00", "#FF5555", "#FF67C9", "#C8B6FF")    # RainbowStand.LIGHT, the last one lighter
NIGHT, EDGE = "#1B1740", "#A98BFF"
CLOVER, OPEN = (52, 16), (70, 16)                           # MenuArt.CLOVER_WIDTH, RAINBOW_WIDTH
CLOVER_X, OPEN_X = 26, 80                                   # RainbowScreen.CLOVER_X, OPEN_X
PIPS, PIP = 40, 4                                           # where the ten steps to the sure companion begin, their width
# Left edges of the five prizes and the end of the last one; a number starts CHANCE after its edge (RainbowScreen.CHANCES).
PRIZE_EDGES, CHANCE = (8, 48, 78, 108, 132, 168), 11


def star(d, center, r, colors, heart="#FFFFFF"):
    """A five-pointed star, one arm of every colour (one colour: all arms), round a light heart."""
    cx, cy = center

    def point(k, radius):
        a = -math.pi / 2 + k * math.pi / 5
        return M.s(cx) + M.s(radius) * math.cos(a), M.s(cy) + M.s(radius) * math.sin(a)
    for arm in range(5):
        k = 2 * arm
        d.polygon([(M.s(cx), M.s(cy)), point(k - 1, r * .46), point(k, r), point(k + 1, r * .46)],
                  fill=M.rgb(colors[arm % len(colors)]))
    d.polygon([point(k, r * (.3 if k % 2 == 0 else .19)) for k in range(10)], fill=M.rgb(heart))


RAINBOW = ("#FF6B6B", "#FFC94A", "#7BE26B", "#4AC8F0", "#C77DFF")


def rainbow_line(image, x0, x1, y, h=1.0):
    """A thin line through all colours."""
    stops = [(255, 90, 90), (255, 160, 60), (255, 226, 80), (120, 226, 110), (80, 200, 245), (150, 120, 255), (235, 120, 215)]
    line = Image.new("RGBA", (M.s(x1 - x0), max(1, M.s(h))))
    for x in range(line.width):
        t = x / max(1, line.width - 1) * (len(stops) - 1)
        i = min(int(t), len(stops) - 2)
        c = tuple(round(a + (b - a) * (t - i)) for a, b in zip(stops[i], stops[i + 1]))
        for y_ in range(line.height):
            line.putpixel((x, y_), c + (255,))
    image.alpha_composite(line, (M.s(x0), M.s(y)))


def _stars(image, box, seed=4, count=26):
    """A few still stars on a night plate."""
    import random
    r, d = random.Random(seed), ImageDraw.Draw(image)
    x0, y0, x1, y1 = box
    for _ in range(count):
        x, y = r.uniform(x0 + 3, x1 - 3), r.uniform(y0 + 3, y1 - 3)
        size = r.choice((1, 1, 2))
        d.rectangle((M.s(x), M.s(y), M.s(x) + size, M.s(y) + size), fill=M.rgb("#E9E2FF", r.randint(70, 190)))


def window_rainbow():
    image = M.base_window()
    M.plate(image, (4, 3, M.W - 4, 35), fill=NIGHT, edge=EDGE, radius=4)
    _stars(image, (4, 3, M.W - 4, 33))
    rainbow_line(image, 7, M.W - 7, 33.4, 1)
    M.text(image, (10, 11.6), "Tęczowe jajko", 9, "#F1F5FF", anchor="lm")
    M.text(image, (166, 12.2), f"{len(COMPANIONS)} postaci Ultimate", 5.8, "#C8B6FF", anchor="rm")
    # The way to the sure companion, and the pill of the shells; a real shell (slot 6) hangs on its left end.
    M.pill_box(image, (7.5, 19.5, 114, 32.5), edge="#A87A22")
    M.text(image, (11, 26.3), "Gwarancja", 4.6, "#F6C453", anchor="lm")
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((M.s(PIPS - 1), M.s(22.5), M.s(PIPS + 10 * PIP + .2), M.s(29.5)), radius=M.s(2), fill=M.rgb("#24324F"))
    M.pill_box(image, (118, 19.5, 167, 32.5), edge=EDGE)
    # The altar: the egg (item, slot 19) stands on it.
    x0, y0, x1, y1 = M.box_of(9, 29)
    M.plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill=NIGHT, edge=EDGE, radius=4)
    _stars(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), seed=9, count=22)
    M.glow(image, (34, 57), 20, EDGE, 130)
    d = ImageDraw.Draw(image)
    d.ellipse((M.s(18), M.s(68), M.s(50), M.s(75.5)), fill=M.rgb("#3a3a52"), outline=M.rgb("#F6C453"), width=M.s(.75))
    d.rounded_rectangle((M.s(10.5), M.s(77.5), M.s(57.5), M.s(86.5)), radius=M.s(3), fill=M.rgb("#0A1020"),
                        outline=M.rgb(EDGE, 150), width=1)
    M.text(image, (34, 82.3), "10 skorupek", 5.4, "#F1F5FF")
    # The companions; every well has the colour of its window in the egg.
    x0, y0, x1, y1 = M.box_of(12, 35)
    M.plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#123548", edge=EDGE, radius=4)
    star(d, (70.5, 51.5), 6.6, RAINBOW)
    M.text(image, (70.5, 73), f"z {len(COMPANIONS)}", 4.8, "#B9C6DE")
    for i, slot in enumerate(COMPANIONS):
        x, y = M.G.slot_xy(slot)
        M.G.well(d, x, y, fill="#3A4C6E", outline=COLORS[i])
        d.rounded_rectangle((M.s(x) - 1, M.s(y) - 1, M.s(x + 18), M.s(y + 18)), radius=M.s(2), outline=M.rgb(COLORS[i], 150), width=1)
    # The prizes: a sign and next to it the chance (digits, LINES[5]). The first number is the longest.
    x0, y0, x1, y1 = M.box_of(36, 44)
    M.plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), fill="#14243a", edge="#2b4a5f", radius=4)
    for i, color in enumerate(PRIZES):
        x = PRIZE_EDGES[i]
        if i:
            d.line((M.s(x), M.s(y0 + 3), M.s(x), M.s(y1 - 3)), fill=M.rgb("#2b4a5f"), width=1)
        if i == 0:
            M.put(image, M.pic_gem(), (x + 6, y0 + 9.2), 8, 8)
        else:
            star(ImageDraw.Draw(image), (x + 6, y0 + 9.6), 4.6, RAINBOW if i == 4 else (color,))
    x0, y0, x1, y1 = M.box_of(46, 48)
    _clover_plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), "30 mcoinów", "#1d3a2c", "#7BE26B")
    x0, y0, x1, y1 = M.box_of(49, 52)
    _open_plate(image, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), False)
    return image


def _clover_plate(image, box, line, fill, edge, color="#F1F5FF"):
    M.plate(image, box, fill=fill, edge=edge, radius=4)
    # The clover itself is an item in the first slot.
    M.text(image, (box[0] + 17.5, box[1] + 5), "Koniczyna", 4.6, "#C9F7C0", anchor="lm")
    M.text(image, (box[0] + 17.5, box[1] + 11.4), line, 4.6, color, anchor="lm")


def _open_plate(image, box, on):
    M.plate(image, box, fill="#1d5a3a" if on else "#242C3E", edge="#64E99B" if on else "#505A70", radius=4)
    M.text(image, ((box[0] + box[2]) / 2, (box[1] + box[3]) / 2 + .3), "Otwórz jajko", 7, "#F1F5FF" if on else "#9AA8C4")


def _strip(size):
    return Image.new("RGBA", (M.s(size[0]), M.s(size[1])), (0, 0, 0, 0))


def overlay_clover(line, fill, edge, color):
    def paint():
        image = _strip(CLOVER)
        _clover_plate(image, (0, 0) + CLOVER, line, fill, edge, color)
        M._force_width(image)
        return image
    return paint


def overlay_open():
    image = _strip(OPEN)
    _open_plate(image, (0, 0) + OPEN, True)
    M._force_width(image)
    return image


def overlay_closed():
    """Before dungeon 50 nobody opens the egg."""
    image = _strip(OPEN)
    M.plate(image, (0, 0) + OPEN, fill="#2a1018", edge="#FF6464", radius=4)
    image.alpha_composite(M.icon_node("locked").resize((M.s(10), M.s(10)), Image.LANCZOS), (M.s(4), M.s(3)))
    M.text(image, (16.5, 8.3), "Ukończ loch 50", 6, "#FFB454", anchor="lm")
    M._force_width(image)
    return image


def overlay_pip():
    """One of ten steps to the sure companion."""
    image = Image.new("RGBA", (M.s(PIP), M.s(4)), (0, 0, 0, 0))
    ImageDraw.Draw(image).rounded_rectangle((0, 0, M.s(PIP - .8) - 1, M.s(4) - 1), radius=M.s(1), fill=M.rgb("#F6C453"))
    M._force_width(image)
    return image


def _fill(image, shells=7, state="short", lucky=False, owned=(0, 2, 5, 11), sure=False):
    """Example numbers, as Java writes them (for the previews)."""
    for k in range(10 if sure else 4):
        M.overlay(image, "rainbow_pip", PIPS + k * PIP)
    M.draw_digits(image, "29/30" if sure else "12/30", 111, 1, "#F6C453", "right")
    M.draw_digits(image, f"{shells}/10", 163, 1, "#64E99B" if shells >= 10 else "#FFB454", "right")
    M.draw_small(image, str(len(owned)), 70, 5, "#F1F5FF")
    odds = ("0", "0", "0", "0", "100") if sure else ("52.5", "25", "12", "3", "7.5") if lucky else ("55", "25", "12", "3", "5")
    for i, value in enumerate(odds):
        M.draw_digits(image, value + "%", PRIZE_EDGES[i] + CHANCE, 5, "#64E99B" if (lucky or sure) and i == 4 else PRIZES[i])
    if state == "ready":
        M.overlay(image, "rainbow_open", OPEN_X)
    if state == "locked":
        M.overlay(image, "rainbow_closed", OPEN_X)
    if lucky:
        M.overlay(image, "clover_on", CLOVER_X)
        M.draw_small(image, "x3", CLOVER_X + 48, 10, "#F1F5FF", "right")


def register(menu):
    global M
    M = menu
    menu.WINDOWS[INDEX] = window_rainbow
    menu.OVERLAY.update({"clover_ask": 0xE0F0, "clover_on": 0xE0F1, "rainbow_open": 0xE0F2, "rainbow_closed": 0xE0F3,
                         "rainbow_pip": 0xE0F4})
    menu.OVERLAYS.update({
        "clover_ask": (overlay_clover("Na pewno?", "#5a4a1d", "#F6C453", "#FFE9B0"), 108),
        "clover_on": (overlay_clover("jeszcze", "#2a6b3a", "#64E99B", "#F1F5FF"), 108),
        "rainbow_open": (overlay_open, 108), "rainbow_closed": (overlay_closed, 108), "rainbow_pip": (overlay_pip, 24),
    })
