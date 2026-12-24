"""The windows of the player's weapons (area "team" of legendy_gui.py) and everything that is laid over them, the font
``mchosting:legendy_bron`` (Java: WeaponArt and the screens it names). They are laid out like the windows of the companions
(legendy_gui_squad.py) and share numbers and buttons with them.

Windows: 8 one weapon, 9 all weapons, 10 effects and sound.

The large weapon on its card is an item with the model ``mchosting:legendy/big/bron/<id>``, which makes every weapon fill
the same box.

Preview of the windows and of all sheets: python3 legendy_gui_weapons.py <folder>
"""
import math
import os
import re
import sys

import numpy as np
import yaml
from PIL import Image, ImageDraw, ImageFilter

import legendy_gui as G
import legendy_gui_duo as duo
import legendy_gui_look as L
import legendy_gui_sheets as sheets
import legendy_gui_squad as Q
import render3d

FONT, FIRST = "legendy_bron", 0xE000
CARD, RACK, EFFECTS = 8, 9, 10
HERE = os.path.dirname(os.path.abspath(__file__))
s, ink, CX, Y0, STEP, ROW = Q.s, Q.ink, Q.CX, Q.Y0, Q.STEP, Q.ROW

# ---- what the plugin knows about weapons ----------------------------------------------------------------------------------


def _enum(file):
    """The first argument of every constant of an enum of the package ``combat``."""
    with open(os.path.join(Q.SOURCE, "combat", file), encoding="utf-8") as f:
        return re.findall(r'^    [A-Z0-9_]+\("?([^",]+)"?,', f.read(), re.M)


with open(os.path.join(HERE, "..", "legendy", "src", "main", "resources", "walka", "bronie.yml"), encoding="utf-8") as _file:
    WEAPONS = yaml.safe_load(_file)
KINDS, RARITIES = _enum("WeaponKind.java"), _enum("Rarity.java")
OPENS = [int(level) for level in _enum("Perk.java")]                    # four moves, then the two other gifts
TOP = 20                                                                # WeaponSpec.MAX_LEVEL
# The four moves a weapon learns: its name in bronie.yml, its icon when open and when shut (legends_hud.py).
MOVES = (("heavy", "swing_1", "swing_shut"), ("skill1", "0", "2"), ("skill2", "3", "5"), ("ultimate", "7", "6"))
KEYS = (("Shift", "+LPM"), ("PPM",), ("Shift", "+PPM"), ("F",))
HITS = ("trafienie", "trafienia", "trafień")                            # 1, 2 and 5 hits (WeaponArt.Hits)


# ---- pictures of the weapons ----------------------------------------------------------------------------------------------


def _turn(x=0, y=0, z=0):
    return render3d.rotation("x", x) @ render3d.rotation("y", y) @ render3d.rotation("z", z)


def lie(weapon, lean):
    """How a weapon is turned towards the viewer: a little to the side, leaning to the right by ``lean`` degrees."""
    kind = WEAPONS[weapon]["kind"]
    if kind == "crossbow":
        return _turn(-52, 38, -38)                                      # from above, or it would look like a hammer
    if kind in ("gauntlets", "tome"):
        lean = 0
    return _turn(z=-lean) @ _turn(12, 22)


def _faces(weapon):
    return render3d.faces_of(render3d.load_model("mchosting:item/legendy/bron/" + weapon), (-8, -8, -8))


_icons = {}


def icon(weapon):
    """A small picture of a weapon."""
    if weapon not in _icons:
        turn = lie(weapon, 42)
        faces = [([turn @ c for c in corners], turn @ normal, *rest) for corners, normal, *rest in _faces(weapon)]
        picture = render3d.render(faces, 420, 0, 0)[0]
        # Brighter than in the world, like all signs (legendy_gui_look.model).
        bands = [band.point(lambda v: min(255, round(v * 1.24 + 16))) for band in picture.split()[:3]]
        picture = Image.merge("RGBA", [*bands, picture.getchannel("A")])
        _icons[weapon] = picture.crop(picture.getbbox())
    return _icons[weapon]


def dark(picture):
    """Its shape, for what the player has not found yet."""
    out = Image.new("RGBA", picture.size, G.rgb("#0B1226"))
    out.putalpha(picture.getchannel("A"))
    return out


def _angles(m):
    """The three angles of a display (x, then y, then z, as the game turns them) that make the matrix ``m``."""
    y = math.asin(max(-1.0, min(1.0, m[0][2])))
    return [round(math.degrees(a), 2) for a in (math.atan2(-m[1][2], m[2][2]), y, math.atan2(-m[0][1], m[0][0]))]


def portraits():
    """The item on the card: as large as fits, in the middle of its slot."""
    wide, high = 44, 42
    for weapon in WEAPONS:
        turn = lie(weapon, 28)
        points = np.array([p for (a, b, c), *_ in _faces(weapon) for p in (a, b, c, b + c - a)]) @ turn.T
        low, top = points.min(0), points.max(0)
        scale = min(wide / (top[0] - low[0]), high / (top[1] - low[1]))
        at = -scale * (low + top) / 2
        G._json({"parent": f"mchosting:item/legendy/bron/{weapon}", "display": {"gui": {
            "rotation": _angles(turn), "translation": [round(float(at[0]), 3), round(float(at[1]), 3), 0],
            "scale": [round(float(scale), 4)] * 3}}}, "models", "item", "legendy", "big", "bron", weapon + ".json")
        G._json({"model": {"type": "minecraft:model", "model": f"mchosting:item/legendy/big/bron/{weapon}"},
                 "oversized_in_gui": True}, "items", "legendy", "big", "bron", weapon + ".json")


def hud(name):
    """A picture of the fight's display."""
    path = os.path.join(G._ns(), "textures", "font", "legendy_hud", name + ".png")
    return Image.open(path).convert("RGBA")


# ---- windows ------------------------------------------------------------------------------------------------------------


def window_card():
    image = Q.base()
    for column, edge in ((0, "#3E568C"), (1, "#5D7FBF"), (2, "#3E568C")):
        x0, y0, x1, y1 = Q.CARD_BOX
        L.panel(image, (x0 + column * STEP, y0, x1 + column * STEP, y1), "#22335F", "#121C38", edge, 3)
    L.put(image, L.crystal(), (162.4, 10), 8, 8)
    L.text(image, (CX, Y0 + 5.4), "Ulepszenie", 5.4, "#C9D6F5")
    Q._strip(image)
    return image


def window_rack():
    return Q.base("Twoje bronie", L.crossed())


QUALITY, OTHERS, VOLUME = ("Niskie", "Standard", "Wysokie"), ("Pełne", "Proste", "Ukryte"), ("0", "25", "50", "75", "100")
QUALITY_ROW, OTHERS_ROW, VOLUME_ROW, VOLUME_FIRST = 1, 3, 4, 3


def _option(image, slot, words, on):
    Q.button(image, L.box_of(slot, slot + 2), words, Q.GREEN if on else L.SLATE, 5.6, L.WHITE if on else Q.PALE)


def _step(image, k, on):
    x0, y0, x1, y1 = L.box_of(9 * VOLUME_ROW + VOLUME_FIRST + k, 9 * VOLUME_ROW + VOLUME_FIRST + k)
    Q.button(image, (x0 + .8, y0 + 1.6, x1 - .8, y1 - 1.6), VOLUME[k], Q.GREEN if on else L.SLATE, 5, L.WHITE if on else Q.PALE)


def window_effects():
    image = Q.base("Efekty i dźwięk", duo.gear())
    for row, words, options in ((QUALITY_ROW, "Efekty Twojej broni", QUALITY), (OTHERS_ROW, "Efekty innych graczy", OTHERS)):
        x0, y0, x1, y1 = L.box_of(9 * row - 9, 9 * row - 1)
        L.text(image, (x0 + 1, (y0 + y1) / 2 + 2.6), words, 5.6, "#C9D6F5", "lm")
        for k, option in enumerate(options):
            _option(image, 9 * row + 3 * k, option, False)
    Q._strip(image)
    x0, y0, x1, y1 = Q.STRIP_BOX
    L.text(image, (x0 + 5, (y0 + y1) / 2 + .3), "Głośność", 5.6, "#C9D6F5", "lm")
    for k in range(len(VOLUME)):
        _step(image, k, False)
    return image


WINDOWS = {CARD: window_card, RACK: window_rack, EFFECTS: window_effects}

# ---- what is laid over them ---------------------------------------------------------------------------------------------


def _title(weapon):
    """Behind the name."""
    x = 10 + L.width_of(WEAPONS[weapon]["name"], 7.6) + 3
    return lambda image: ink(image, (x, Q.TITLE_Y + .4), WEAPONS[weapon]["title"], 5, "#BFE9DC", "lm")


def _level(level):
    def paint(image):
        number, of = str(level), f"z {TOP}"
        w = 12 + 2.4 + L.width_of(number, 12) + 1.6 + L.width_of(of, 4.8)
        x = CX - w / 2
        L.put(image, Q.up_arrow(), (x + 6, Y0 + 17.6), 12, 12)
        ink(image, (x + 14.4, Y0 + 18), number, 12, "#FFE08A", "lm")
        ink(image, (x + 16 + L.width_of(number, 12), Y0 + 20), of, 4.8, Q.PALE, "lm")
    return paint


def _bar(level):
    """The levels the weapon has, out of all."""
    def paint(image):
        # Whole pixels of the window from one to the next, so that all look the same on every screen.
        d, y0, y1, step = ImageDraw.Draw(image), s(Y0 + 27.25), s(Y0 + 31), s(2)
        left = s(CX) - step * TOP // 2
        for i in range(TOP):
            x = left + i * step
            if i < level:
                d.rectangle((x, y0, x + step - 3, y1), fill=G.rgb("#F6B93B"))
                d.rectangle((x, y0, x + step - 3, y0 + 4), fill=G.rgb("#FFE08A"))
            else:
                d.rectangle((x, y0, x + step - 3, y1), fill=G.rgb("#0C1630"), outline=G.rgb("#34487A"), width=2)
    return paint


def _light(cx, cy, w, h, alpha):
    """A soft white light; Java gives it the colour of the element."""
    def paint(image):
        W, H = s(w), s(h)
        soft = Image.new("RGBA", (W // 4, H // 4), (255, 255, 255, 0))
        ImageDraw.Draw(soft).ellipse((W / 4 * .2, H / 4 * .2, W / 4 * .8, H / 4 * .8), fill=(255, 255, 255, alpha))
        soft = soft.filter(ImageFilter.GaussianBlur(W / 4 * .075)).resize((W, H), Image.BILINEAR)
        L._over(image, soft, (round(cx * G.SCALE - W / 2), round(cy * G.SCALE - H / 2)))
    return paint


def _held(image):
    w = 6.4 + L.width_of("w ręce", 5)
    Q.tick(image, CX - w / 2 + 2.6, Y0 + 65.4, 2.6)
    ink(image, (CX - w / 2 + 6.8, Y0 + 65.6), "w ręce", 5, "#8FF0B4", "lm")


def _next_icon(weapon, move):
    return Q._put(lambda: hud(f"{weapon}_{MOVES[move][1]}"), CX, Y0 + 24.5, 28)


def _two_lines(name):
    """The words on one line or on two, as evenly as they go."""
    words = name.split(" ")
    ways = [(" ".join(words[:i]), " ".join(words[i:])) for i in range(1, len(words))]
    return min(ways, key=lambda way: max(L.width_of(w, 5.6) for w in way)) if ways else (name,)


def _next_name(first, second=None, small=False):
    def paint(image):
        if second is None:
            ink(image, (CX, Y0 + 48), first, L.fitting(first, 49, 5.6))
            return
        ink(image, (CX, Y0 + 44.6), first, L.fitting(first, 49, 5.6))
        ink(image, (CX, Y0 + 51.4), second, L.fitting(second, 49, 4.8 if small else 5.6), Q.PALE if small else L.WHITE)
    return paint


STRIP_LEFT, MOVE_W = 10, 32


def _move(weapon, move, level):
    """One of the five moves in the strip, drawn in the first place: with its key once it is open, before that with the level."""
    def paint(image):
        x, y0, y1 = STRIP_LEFT, Q.STRIP_BOX[1], Q.STRIP_BOX[3]
        if move < 0:
            picture, words = "swing_0", ("LPM",)
        else:
            picture, words = MOVES[move][2 if level else 1], KEYS[move]
        L.put(image, hud(f"{weapon}_{picture}"), (x + 7.2, (y0 + y1) / 2), 13.6, 13.6, shadow=False)
        color, x = "#8C99B8" if level else L.WHITE, x + 15
        if level:
            ink(image, (x, y0 + 5.3), "poziom", 3.9, color, "lm")
            ink(image, (x, y0 + 11.6), str(level), 5, Q.GOLD, "lm")
        elif len(words) == 1:
            ink(image, (x, (y0 + y1) / 2 + .2), words[0], 5, color, "lm")
        else:
            for word, y in zip(words, (5.3, 11.4)):
                ink(image, (x, y0 + y), word, 4.2, color, "lm")
    return paint


def _last(held):
    def paint(image):
        if not held:
            Q.button(image, L.box_of(46, 52), "Weź do ręki", Q.GREEN, 7.2)
            return
        x0, y0, x1, y1 = L.box_of(46, 51)
        L.panel(image, (x0, y0, x1, y1), L.TEAL[0], L.mix(L.TEAL[0], L.TILE_LOW, .55), L.TEAL[1], 2.4)
        L.put(image, L.crossed(), (x0 + 22, (y0 + y1) / 2), 12, 12)
        L.text(image, ((x0 + x1) / 2 + 7, (y0 + y1) / 2 + .3), "Zmień broń", 6.8)
        duo.button(image, 52, 52, "", L.SLATE)
        x0, y0, x1, y1 = L.box_of(52, 52)
        L.put(image, duo.gear(), ((x0 + x1) / 2, (y0 + y1) / 2), 10, 10)
    return paint


def _moved(painter, dx, dy):
    """What the painter draws at another place of the window, brought to the first."""
    def paint(image):
        full = Image.new("RGBA", image.size, (0, 0, 0, 0))
        painter(full)
        L._over(image, full, (-s(dx), -s(dy)))
    return paint


TILE_X = Q.CARD_BOX[0] + 18.5


def _tops(name, top):
    """What belongs to a tile is there for each of the four rows of tiles."""
    return tuple(top + 18 * row for row in range(4)) if name.startswith("tile_") else (top,)


def _sheets():
    """(name, box, painters, tops), the order of WeaponArt.Sheet."""
    names, moves = list(WEAPONS), range(len(MOVES))
    spec = [
        # The title bar.
        ("name", (9, 4, 60, 13), [Q._name(WEAPONS[w]["name"], 7.6, 58, 10, Q.TITLE_Y, "lm") for w in names]),
        ("title", (9, 4, 120, 13), [_title(w) for w in names]),
        # The upgrade.
        ("level", (9, 26, 51, 18), [_level(n) for n in range(1, TOP + 1)]),
        ("bar", (9, 44, 51, 6), [_bar(n) for n in range(1, TOP + 1)]),
        ("free", (9, 59, 50, 11), [Q._name("Za darmo", 6.2, 48, CX, Y0 + 47.1)]),
        ("hits_or", (0, 73, 14, 10), [Q._name("albo", 5, 40, .2, Y0 + 60.4, "lm")]),
        ("hits_digit", (0, 73, 6, 10), Q._digits(5.8, 0, Y0 + 60.3)),
        ("hits_word", (9, 79, 51, 10), [Q._name(w + " w lochu", 4.8, 49, CX, Y0 + 66.7) for w in HITS]),
        # The weapon.
        ("light", (8, 18, 53, 53), [_light(CX, Y0 + 26, 53, 53, 150), _light(CX, Y0 + 24.5, 44, 44, 120)]),
        ("state", (9, 78, 51, 10), [_held, Q._name("tak samo silna", 4.8, 49, CX, Y0 + 65.6)]),
        ("state_word", (0, 78, 34, 10), [Q._name(w, 4.8, 40, .2, Y0 + 65.6, "lm") for w in ("silniejsza o", "słabsza o")]),
        ("state_digit", (0, 78, 6, 10), Q._digits(5.6, 0, Y0 + 65.4)),
        # What it learns next: the four moves of every weapon, then the two other gifts and "everything".
        ("next_head", (9, 18, 51, 10), [Q._name(w, 5.2, 49, CX, Y0 + 5.4) for w in ("Następny ruch", "Następny bonus", "Mistrz broni")]),
        ("next_icon", (19, 27, 31, 31), [_next_icon(w, m) for w in names for m in moves]
         + [Q._put(lambda n=n: hud("learn_" + n), CX, Y0 + 24.5, 28) for n in ("hourglass", "star", "tick")]),
        ("next_name", (9, 57, 51, 17), [_next_name(*_two_lines(WEAPONS[w][m[0]]["name"])) for w in names for m in MOVES]
         + [_next_name("Mistrzostwo", "krótsze przerwy", True), _next_name("Poświata", "broń świeci", True),
            _next_name("Wszystkie ruchy", "już odblokowane", True)]),
        ("next_level", (9, 75, 51, 10), [Q._name(f"na poziomie {n}", 5, 49, CX, Y0 + 62) for n in OPENS]),
        # The strip: the combo of every weapon, then its four moves, open and shut.
        ("move", (STRIP_LEFT, 89, MOVE_W, 18), [_move(w, -1, 0) for w in names]
         + [_move(w, m, level) for w in names for m in moves for level in (0, OPENS[m])]),
        ("last", (25, 107, 126, 18), [_last(True), _last(False)]),
        # The tiles, the same in four rows.
        ("tile_icon", (7, 17, 18, 18), [Q._put(lambda w=w: icon(w), 16.4, ROW(0) + 8.25, 15) for w in names]
         + [Q._put(lambda w=w: dark(icon(w)), 16.85, ROW(0) + 8.25, 14) for w in names]),
        ("tile_name", (25, 18, 35, 9), [Q._name(WEAPONS[w]["name"], 5.2, 33, TILE_X, ROW(0) + 5.2, "lm") for w in names]),
        ("tile_kind", (25, 18, 35, 9), [Q._name(k, 4.8, 33, TILE_X, ROW(0) + 5.2, "lm") for k in KINDS]),
        ("tile_rarity", (25, 25, 35, 9), [Q._name(r, 4.4, 33, TILE_X, ROW(0) + 11.9, "lm") for r in RARITIES]),
        ("words", (7, 89, 163, 18), [Q._words_strip("Nowe bronie wypadają z bossów", "Im dalszy loch, tym łatwiej o rzadką broń."),
                                     Q._words_strip("Masz już wszystkie bronie", "Kolejna taka sama przyspiesza ulepszanie.")]),
        # Effects and sound: what is chosen, drawn in the first place.
        ("quality", (7, 35, 54, 18), [_moved(lambda image, k=k: _option(image, 9 * QUALITY_ROW + 3 * k, QUALITY[k], True), STEP * k, 0)
                                      for k in range(3)]),
        ("others", (7, 71, 54, 18), [_moved(lambda image, k=k: _option(image, 9 * OTHERS_ROW + 3 * k, OTHERS[k], True), STEP * k, 0)
                                     for k in range(3)]),
        ("volume", (61, 89, 18, 18), [_moved(lambda image, k=k: _step(image, k, True), 18 * k, 0) for k in range(len(VOLUME))]),
    ]
    for name, box, painters in spec:
        yield name, box, painters, _tops(name, box[1])


def build(_=None):
    for index, painter in WINDOWS.items():
        G.window("team", index, painter())
    G._json({"providers": sheets.font(FONT, FIRST, _sheets(), G._save)}, "font", FONT + ".json")
    portraits()


def preview(folder):
    os.makedirs(folder, exist_ok=True)
    for index, painter in WINDOWS.items():
        painter().save(os.path.join(folder, f"window_{index}.png"))

    def save(image, *path):
        ground = Image.new("RGBA", image.size, G.rgb("#17264A"))
        ground.alpha_composite(image)
        ground.save(os.path.join(folder, path[-1]))
    sheets.font(FONT, FIRST, _sheets(), save)


if __name__ == "__main__":
    preview(sys.argv[1])
