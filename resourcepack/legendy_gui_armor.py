"""The armour window of Legendy (area "menu", index 23 of legendy_gui_menu.py): a column for every set, a row for every
part, the player's suit on a training dummy and what it gives. Everything that changes (frames around parts, fragments,
bonuses, crystals) is written over the window by ArmorScreen.java; the numbers here are mirrored there and in MenuArt.

register(menu) adds the window and its overlays to the menu module before it builds.
"""
import math

from PIL import Image, ImageDraw

M = None  # legendy_gui_menu, set by register()

SETS = {"goblin": ("#8ED35A", ("DAMAGE", "HEALTH")), "skeld": ("#8FDCFF", ("POWER",)), "zarodnik": ("#FF8A7A", ("HEALTH",)),
        "kragor": ("#FF9A3A", ("DAMAGE",)), "veyra": ("#FFD84A", ("SPEED",)), "nox": ("#C79BFF", ("CRIT",))}    # ArmorSet.java
ROWS = (1, 2, 3, 4)                         # head, chest, legs, feet
FRAGMENTS = 4                               # Wardrobe.FRAGMENTS: marks under the sign of a set
MARK_TOP, MARKS_WIDTH = 31, 14              # MenuArt.FRAGMENTS_WIDTH
STAT_TOPS, STAT = (92, 99), 7               # the two lines under the dummy, the size of a sign (MenuArt.STAT_WIDTH)
# First and last slot of the two buttons under the parts (ArmorScreen.java). The book between them is under the pointer
# when the window comes up: a second click on the Armourer must not take anything off.
ARMOR, SHOP = (46, 48), (50, 52)
HIDDEN_WIDTH = 32                           # MenuArt.ARMOR_HIDDEN_WIDTH


# ---- signs of the bonuses, in the order of ArmorStat.java ------------------------------------------


def _sign(paint):
    def picture(size):
        """The sign, ``size`` GUI pixels wide and high."""
        k = 8
        n = M.s(size) * k
        image = Image.new("RGBA", (n, n), (0, 0, 0, 0))
        paint(ImageDraw.Draw(image), n)
        return image.resize((M.s(size), M.s(size)), Image.LANCZOS)
    return picture


def _shape(d, n, points, color):
    d.polygon([(x * n, y * n) for x, y in points], fill=color)


def _stroke(d, n, points, color, width):
    d.line([(x * n, y * n) for x, y in points], fill=color, width=round(width * n), joint="curve")


def _heart(d, n, color, light):
    points = []
    for i in range(80):
        t = i * math.pi / 40
        points.append((.5 + .0295 * 16 * math.sin(t) ** 3,
                       .47 - .0295 * (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t))))
    _shape(d, n, points, color)
    d.ellipse((.2 * n, .2 * n, .38 * n, .36 * n), fill=light)


def _star(d, n, rays, inner, color, turn=0.):
    _shape(d, n, [(.5 + (.5 if i % 2 == 0 else inner) * math.sin(turn + i * math.pi / rays),
                   .5 - (.5 if i % 2 == 0 else inner) * math.cos(turn + i * math.pi / rays)) for i in range(2 * rays)], color)


@_sign
def _damage(d, n):
    _shape(d, n, ((1, 0), (.96, .24), (.44, .74), (.27, .57), (.77, .05)), "#FF8B7B")
    _shape(d, n, ((1, 0), (.36, .66), (.27, .57), (.77, .05)), "#FFD0C6")
    _stroke(d, n, ((.14, .5), (.5, .86)), "#F6C453", .15)
    _stroke(d, n, ((.31, .69), (.08, .92)), "#C58B2A", .17)


@_sign
def _power(d, n):
    _star(d, n, 4, .17, "#6FB4FF")
    _star(d, n, 4, .09, "#E6F6FF")


@_sign
def _haste(d, n):
    d.ellipse((.03 * n, .03 * n, .97 * n, .97 * n), fill="#5CE0F0")
    d.ellipse((.16 * n, .16 * n, .84 * n, .84 * n), fill="#12304A")
    _stroke(d, n, ((.5, .24), (.5, .52), (.7, .64)), "#F1F5FF", .11)


@_sign
def _health(d, n):
    _heart(d, n, "#FF5D6C", "#FFC2C8")


@_sign
def _mend(d, n):
    _shape(d, n, ((.34, .04), (.66, .04), (.66, .34), (.96, .34), (.96, .66), (.66, .66), (.66, .96), (.34, .96), (.34, .66),
                  (.04, .66), (.04, .34), (.34, .34)), "#64E99B")
    d.rectangle((.42 * n, .12 * n, .52 * n, .42 * n), fill="#D6FFE6")


@_sign
def _speed(d, n):
    _shape(d, n, ((.66, 0), (.14, .56), (.44, .56), (.3, 1), (.86, .4), (.54, .4)), "#FFD84A")
    _shape(d, n, ((.6, .1), (.27, .49), (.4, .49)), "#FFF6C8")


@_sign
def _dodge(d, n):
    for x, color in ((.06, "#7FA6D8"), (.46, "#DCEBFF")):
        _stroke(d, n, ((x, .1), (x + .4, .5), (x, .9)), color, .17)


@_sign
def _crit(d, n):
    d.ellipse((.1 * n, .1 * n, .9 * n, .9 * n), outline="#D08CFF", width=round(.13 * n))
    for a, b in (((.5, 0), (.5, .32)), ((.5, .68), (.5, 1)), ((0, .5), (.32, .5)), ((.68, .5), (1, .5))):
        _stroke(d, n, (a, b), "#D08CFF", .13)
    d.ellipse((.41 * n, .41 * n, .59 * n, .59 * n), fill="#FFFFFF")


@_sign
def _crit_damage(d, n):
    _star(d, n, 8, .28, "#B04CFF")
    _star(d, n, 8, .16, "#F3D6FF", math.pi / 8)


SIGNS = {"DAMAGE": _damage, "POWER": _power, "HASTE": _haste, "HEALTH": _health, "MEND": _mend, "SPEED": _speed,
         "DODGE": _dodge, "CRIT": _crit, "CRIT_DAMAGE": _crit_damage}


# ---- the window ------------------------------------------------------------------------------------


def _tone(base, color, share):
    return "#%02x%02x%02x" % M.mix(base, color, share)[:3]


def window():
    image = M.base_window()
    M.plate(image, (4, 2, M.W - 4, 16), fill="#123548", edge="#F6C453", radius=3)
    M.text(image, (10, 9.3), "Zbroja", 7, "#F1F5FF", anchor="lm")
    M.text(image, (41, 9.6), "klik: załóż albo wykuj", 4.8, "#9AA8C4", anchor="lm")
    M.pill_box(image, (113, 4, 168, 14.5))
    M.put(image, M.pic_gem(), (120, 9.2), 8, 8)
    d = ImageDraw.Draw(image)
    for column, (color, signs) in enumerate(SETS.values()):
        x = 7 + 18 * column
        M.plate(image, (x + .5, 17.5, x + 17.5, 34.5), fill=_tone("#14243a", color, .16), edge=_tone("#14243a", color, .75), radius=3)
        size = 10 if len(signs) == 1 else 8
        for i, sign in enumerate(signs):
            image.alpha_composite(SIGNS[sign](size), (M.s(x + 9 - size / 2 + (i * 2 - len(signs) + 1) * 3.4), M.s(24.6 - size / 2)))
        if column:          # the first set is not made of fragments
            for k in range(FRAGMENTS):
                left = x + 2 + _mark(k)
                d.rectangle((M.s(left), M.s(MARK_TOP), M.s(left + 2.75) - 1, M.s(MARK_TOP + 2) - 1), fill=M.rgb("#0A1020"))
        for row in ROWS:
            M.G.well(d, x, 17 + 18 * row, fill="#0F1A30", outline=_tone("#1c2b47", color, .22))
    x0, y0, x1, y1 = 116, 17.5, 168.5, 89
    M.plate(image, (x0, y0, x1, y1), fill="#173049", edge="#F6C453", radius=4, light=False)
    M.glow(image, ((x0 + x1) / 2, 50), 26, "#20D6C7", 70)
    d = ImageDraw.Draw(image)
    d.ellipse((M.s(121), M.s(79), M.s(163.5), M.s(88)), fill=M.rgb("#0c1a2c"))
    M.plate(image, (x0, 90, x1, 106.5), fill="#0F1A30", edge="#2b6a7f", radius=3, light=False)
    for slots in BUTTONS:
        _button(image, slots, ON)
    return image


# ---- the buttons that take the armour or the things from the shop off and put them on again ---------

ON, OFF, NOTHING = "on", "off", "nothing"   # what the player sees on themselves now (ArmorScreen.Worn)
LABEL = 4.6
# The picture, its size, and the two lines: %s is what a click does.
BUTTONS = {ARMOR: (lambda: M.pic_armor(), 11, "%s", "zbroję"), SHOP: (lambda: pic_bag(), 9.5, "%s rzeczy", "ze sklepu")}
LOOKS = {ON: ("Zdejmij", "#123548", "#20D6C7", "#F1F5FF"), OFF: ("Załóż", "#3a2d5c", "#C79BFF", "#F1F5FF"),
         NOTHING: ("Zdejmij", "#1a2030", "#3a4560", "#7d889e")}


def _button(image, slots, state):
    """Two lines of text beside a picture: what a click does, and to what."""
    picture, size, first, second = BUTTONS[slots]
    verb, fill, edge, color = LOOKS[state]
    picture = picture()
    if state == NOTHING:
        faded = picture.convert("LA").convert("RGBA")
        faded.putalpha(picture.getchannel("A").point(lambda a: a // 2))
        picture = faded
    x0, y0, x1, y1 = M.box_of(*slots)
    x0, y0, x1, y1 = x0 + 1, y0 + 1, x1 - 1, y1 - 1
    M.plate(image, (x0, y0, x1, y1), fill=fill, edge=edge, radius=4)
    M.put(image, picture, (x0 + 2 + size / 2, (y0 + y1) / 2), size, 11)
    left, right = x0 + 2.8 + size, x1 - 2
    for line, y in (first % verb, 4.9), (second, 11):
        assert M.text_width(line, LABEL) <= right - left, line
        M.text(image, ((left + right) / 2, y0 + y), line, LABEL, color)


def overlay_button(slots, state):
    """The button as it is in another state; it covers the one of the window."""
    def paint():
        whole = M.base_window()
        _button(whole, slots, state)
        x0, y0, x1, y1 = M.box_of(*slots)
        return whole.crop((M.s(x0 + 1), M.s(y0 + 1), M.s(x1 - 1), M.s(y1 - 1)))
    return paint


def pic_bag():
    """A shopping bag with an emerald, the sign of the mcoin shop."""
    image = Image.new("RGBA", (96, 104), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.arc((30, 4, 66, 52), 180, 360, fill=M.rgb("#8a5a2e"), width=7)
    d.polygon([(14, 30), (82, 30), (90, 100), (6, 100)], fill=M.rgb("#f0e2c0"))
    d.polygon([(66, 30), (82, 30), (90, 100), (70, 100)], fill=M.rgb("#cdb88a"))
    d.rectangle((14, 30, 82, 37), fill=M.rgb("#fff6dc"))
    d.polygon([(40, 48), (52, 48), (62, 58), (62, 80), (52, 91), (40, 91), (30, 80), (30, 58)], fill=M.rgb("#0f7a3c"))
    d.polygon([(41, 52), (51, 52), (58, 60), (58, 78), (51, 87), (41, 87), (34, 78), (34, 60)], fill=M.rgb("#2fd873"))
    d.polygon([(41, 52), (51, 52), (46, 60), (34, 60)], fill=M.rgb("#b8ffd4"))
    d.polygon([(34, 60), (46, 60), (46, 87), (41, 87), (34, 78)], fill=M.rgb("#5cf09a"))
    return image


def pic_shut_eye():
    """A crossed out eye: nobody sees this."""
    image = M.pic_eye()
    d = ImageDraw.Draw(image)
    d.line((7, 41, 41, 7), fill=M.rgb("#0A1020"), width=11)
    d.line((7, 41, 41, 7), fill=M.rgb("#FF6464"), width=5)
    return image


def overlay_hidden():
    """A note over the dummy: nobody sees this armour."""
    image = Image.new("RGBA", (M.s(HIDDEN_WIDTH), M.s(8)), (0, 0, 0, 0))
    M.plate(image, (0, 0, HIDDEN_WIDTH, 7.5), fill="#241a3c", edge="#C79BFF", radius=2, light=False)
    M.put(image, pic_shut_eye(), (5.5, 3.8), 6, 6)
    M.text(image, (20, 3.6), "zdjęta", 4.8, "#E9DCFF")
    M._force_width(image)
    return image


def _mark(k):
    """Where the k-th fragment is, from the left end of the marks."""
    return k * 3.75


def overlay_frame():
    """A white frame for a part; Java tints it with the colour of the set."""
    image = Image.new("RGBA", (M.s(18), M.s(18)), (0, 0, 0, 0))
    ImageDraw.Draw(image).rounded_rectangle((0, 0, M.s(18) - 1, M.s(18) - 1), radius=M.s(2), fill=(255, 255, 255, 46),
                                            outline=(255, 255, 255, 255), width=5)
    return image


def overlay_fragments(count):
    def paint():
        image = Image.new("RGBA", (M.s(MARKS_WIDTH), M.s(2)), (0, 0, 0, 0))
        d = ImageDraw.Draw(image)
        for k in range(count):
            d.rectangle((M.s(_mark(k)), 0, M.s(_mark(k) + 2.75) - 1, M.s(2) - 1), fill=(255, 255, 255, 255))
        M._force_width(image)
        return image
    return paint


def overlay_stat(name):
    def paint():
        image = SIGNS[name](STAT)
        M._force_width(image)
        return image
    return paint


def register(menu):
    global M
    M = menu
    menu.WINDOWS[menu.ARMOR] = window
    first = {"frame": 0xE0C8, "fragments": 0xE0CC, "stat": 0xE0D0}      # MenuArt.ARMOR_FRAME, FRAGMENTS, STAT
    for i, row in enumerate(ROWS):
        menu.OVERLAY[f"armor{i}"] = first["frame"] + i
        menu.OVERLAYS[f"armor{i}"] = overlay_frame, 17 + 18 * row
    for count in range(1, FRAGMENTS + 1):
        menu.OVERLAY[f"fragments{count}"] = first["fragments"] + count - 1
        menu.OVERLAYS[f"fragments{count}"] = overlay_fragments(count), MARK_TOP
    # MenuArt.ARMOR_OFF, ARMOR_HIDDEN, ARMOR_NONE, SHOP_OFF, SHOP_NONE
    menu.OVERLAY.update(armor_off=0xE0E2, armor_hidden=0xE0E3, armor_none=0xE0E4, shop_off=0xE0E5, shop_none=0xE0E6)
    menu.OVERLAYS["armor_hidden"] = overlay_hidden, 19
    for name, slots in ("armor", ARMOR), ("shop", SHOP):
        menu.OVERLAYS[name + "_off"] = overlay_button(slots, OFF), 108
        menu.OVERLAYS[name + "_none"] = overlay_button(slots, NOTHING), 108
    for line, top in enumerate(STAT_TOPS):
        for i, name in enumerate(SIGNS):
            menu.OVERLAY[f"stat{line}_{i}"] = first["stat"] + len(SIGNS) * line + i
            menu.OVERLAYS[f"stat{line}_{i}"] = overlay_stat(name), top
