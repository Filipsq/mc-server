"""The signs of everything that trophies and animals make better (Java: lowisko/Stat.java), and the plates of the windows in
which one sees them (lowisko/CabinetWindow.java). lowisko_windows.py puts these pictures into the font of the windows.

Every sign is drawn on a field of 100 by 100. Run this file alone to look at them: it writes build/statystyki.png beside this
folder.
"""
import math
import os

from PIL import Image

INK = "#071422"
WHITE, GOLD, RED = "#ffffff", "#ffd84a", "#ff5a46"

# The ground of every sign, in the order of the constants of Stat.java.
TONES = {
    "predkosc": "#2f8fe0", "zwrotnosc": "#17a596", "miejsce": "#a8682c", "branie": "#3f9ad0", "szczescie": "#1c8a44", "zaloga": "#7a3fd0",
    "odmiany": "#d0408f", "waga": "#56687a", "pary": "#e0701c", "skrzynie": "#2b7a4a", "cena": "#c98414", "doswiadczenie": "#3a55c8",
    "sila": "#c93a2e", "zylka": "#0f7f9c",
}


# Row by row as the window shows them (Java: StatWindow.ORDER): fishing on the left, the boat and what one earns on the right.
ORDER = ["szczescie", "predkosc", "branie", "zwrotnosc", "waga", "miejsce", "odmiany", "zaloga", "pary", "cena", "sila", "skrzynie", "zylka",
         "doswiadczenie"]


class Field:
    """Turns points of the field into points of the picture."""

    def __init__(self, u):
        self.u = u

    def __call__(self, *points):
        return [v * self.u for point in points for v in point]


def predkosc(d, p, c):
    """Two arrows to the right, and the wind behind them."""
    for x, colour in ((34, WHITE), (58, GOLD)):
        d.polygon(p((x, 22), (x + 15, 22), (x + 33, 50), (x + 15, 78), (x, 78), (x + 18, 50)), fill=c(colour))
    for y, x in ((36, 14), (50, 20), (64, 14)):
        d.line(p((x, y), (x + 18, y)), fill=c(WHITE), width=round(p.u * 6))


def zwrotnosc(d, p, c):
    """An arrow that goes nearly all the way round."""
    d.arc(p((22, 22), (78, 78)), 130, 30, fill=c(WHITE), width=round(p.u * 13))
    d.polygon(p((56, 60), (92, 52), (76, 86)), fill=c(GOLD))


def miejsce(d, p, c):
    """A box, and a fish that looks out of it."""
    d.ellipse(p((24, 14), (64, 46)), fill=c("#8fd8ff"))
    d.polygon(p((60, 30), (84, 12), (84, 46)), fill=c("#8fd8ff"))
    d.ellipse(p((32, 24), (40, 32)), fill=c(INK))
    d.rectangle(p((15, 40), (85, 84)), fill=c(INK))
    for y in (44, 58, 72):
        d.rectangle(p((19, y), (81, y + 10)), fill=c("#ffd9a0" if y != 58 else "#f0bd78"))
    for x in (24, 68):
        d.rectangle(p((x, 42), (x + 8, 82)), fill=c("#8a4f22"))


def branie(d, p, c):
    """A float that goes under, and the rings around it."""
    for r, colour in ((38, "#c4ecff"), (24, WHITE)):
        d.ellipse(p((50 - r, 66 - r * .46), (50 + r, 66 + r * .46)), outline=c(colour), width=round(p.u * 6))
    d.line(p((50, 6), (50, 22)), fill=c(INK), width=round(p.u * 6))
    d.pieslice(p((31, 20), (69, 66)), 180, 360, fill=c(RED))
    d.pieslice(p((31, 20), (69, 66)), 0, 180, fill=c(WHITE))
    d.arc(p((31, 20), (69, 66)), 0, 360, fill=c(INK), width=round(p.u * 3.5))


def szczescie(d, p, c):
    """Four leaves, each of two halves."""
    d.line(p((50, 48), (60, 72), (74, 90)), fill=c("#c8ffb0"), width=round(p.u * 7), joint="curve")
    for quarter in range(4):
        a = math.radians(45 + 90 * quarter)
        out, side = (math.cos(a), math.sin(a)), (-math.sin(a), math.cos(a))
        at = lambda far, wide: (50 + out[0] * far + side[0] * wide, 47 + out[1] * far + side[1] * wide)
        d.polygon(p(at(5, 0), at(27, -17), at(31, 0), at(27, 17)), fill=c("#8dff7a"))
        for way in (1, -1):
            x, y = at(27, 8.6 * way)
            d.ellipse(p((x - 10.5, y - 10.5), (x + 10.5, y + 10.5)), fill=c("#8dff7a"))
        d.line(p(at(9, 0), at(27, 0)), fill=c("#3fbf4a"), width=round(p.u * 4))


def zaloga(d, p, c):
    """Three heads."""
    for x, y, r, colour in ((25, 40, 11, "#c8a4ff"), (75, 40, 11, "#c8a4ff"), (50, 36, 15, WHITE)):
        d.pieslice(p((x - r * 1.7, y + r * 1.05), (x + r * 1.7, y + r * 4.6)), 180, 360, fill=c(colour), outline=c(INK), width=round(p.u * 2.5))
        d.ellipse(p((x - r, y - r), (x + r, y + r)), fill=c(colour), outline=c(INK), width=round(p.u * 2.5))
    d.polygon(p((50, 10), (54, 18), (62, 12), (60, 25), (40, 25), (38, 12), (46, 18)), fill=c(GOLD), outline=c(INK))


def odmiany(d, p, c):
    """A cut stone that sparkles."""
    top, belt, tip = ((30, 26), (70, 26)), ((12, 46), (88, 46)), (50, 88)
    d.polygon(p(top[0], top[1], belt[1], tip, belt[0]), fill=c("#ffb8e8"))
    d.polygon(p(top[0], (50, 46), belt[0]), fill=c("#ff86d6"))
    d.polygon(p(top[1], belt[1], (50, 46)), fill=c("#fff0fb"))
    d.polygon(p(belt[0], (50, 46), tip), fill=c("#ffd6f2"))
    d.polygon(p((50, 46), belt[1], tip), fill=c("#ff6cc8"))
    spark(d, p, c, 82, 20, 15)
    spark(d, p, c, 16, 74, 10)


def waga(d, p, c):
    """A weight with a handle."""
    d.arc(p((34, 10), (66, 46)), 150, 30, fill=c(WHITE), width=round(p.u * 9))
    d.polygon(p((28, 36), (72, 36), (88, 86), (12, 86)), fill=c(WHITE))
    d.polygon(p((33, 42), (67, 42), (80, 80), (20, 80)), fill=c("#d5e2ee"))
    for points in (((34, 52), (34, 74)), ((48, 52), (36, 63), (48, 74)), ):
        d.line(p(*points), fill=c(INK), width=round(p.u * 6))
    d.arc(p((52, 51), (72, 75)), 40, 330, fill=c(INK), width=round(p.u * 6))
    d.line(p((62, 64), (72, 64), (72, 72)), fill=c(INK), width=round(p.u * 6))


def fish(d, p, c, x, y, size, colour):
    d.ellipse(p((x, y - size * .3), (x + size * .74, y + size * .3)), fill=c(colour))
    d.polygon(p((x + size * .62, y), (x + size, y - size * .3), (x + size, y + size * .3)), fill=c(colour))
    d.ellipse(p((x + size * .14, y - size * .13), (x + size * .26, y - size * .01)), fill=c(INK))


def pary(d, p, c):
    """Two fish."""
    fish(d, p, c, 12, 33, 62, WHITE)
    fish(d, p, c, 26, 69, 62, "#ffe08a")


def skrzynie(d, p, c):
    """A chest full of light."""
    d.polygon(p((22, 40), (78, 40), (92, 14), (8, 14)), fill=c("#ffe88a"))
    d.rounded_rectangle(p((13, 34), (87, 86)), radius=p.u * 7, fill=c(INK))
    d.rectangle(p((18, 39), (82, 52)), fill=c("#ffd84a"))
    d.rectangle(p((18, 56), (82, 81)), fill=c("#9a5a28"))
    for x in (25, 67):
        d.rectangle(p((x, 56), (x + 8, 81)), fill=c("#d9903c"))
    d.rounded_rectangle(p((42, 50), (58, 68)), radius=p.u * 3, fill=c(WHITE), outline=c(INK), width=round(p.u * 3))


def cena(d, p, c):
    """A shell, and a plus."""
    ribs = [(48 + 38 * math.cos(math.radians(a)), 74 + 50 * math.sin(math.radians(a))) for a in range(196, 345, 8)]
    d.polygon(p((48, 82), *ribs), fill=c("#fff3dc"))
    for a in (212, 234, 258, 282, 306, 328):
        d.line(p((48, 80), (48 + 35 * math.cos(math.radians(a)), 74 + 46 * math.sin(math.radians(a)))), fill=c("#e09a5a"), width=round(p.u * 3.5))
    d.rounded_rectangle(p((34, 74), (62, 88)), radius=p.u * 5, fill=c("#ffe0b0"))
    d.rounded_rectangle(p((70, 10), (81, 42)), radius=p.u * 3, fill=c("#8dff7a"), outline=c(INK), width=round(p.u * 2.5))
    d.rounded_rectangle(p((59.5, 20.5), (91.5, 31.5)), radius=p.u * 3, fill=c("#8dff7a"), outline=c(INK), width=round(p.u * 2.5))
    d.rectangle(p((72.5, 20), (78.5, 32)), fill=c("#8dff7a"))


def doswiadczenie(d, p, c):
    """A star that points up."""
    points = [(50 + r * math.cos(a), 52 + r * math.sin(a)) for a, r in ((-math.pi / 2 + i * math.pi / 5, 40 if i % 2 == 0 else 17) for i in range(10))]
    d.polygon(p(*points), fill=c(GOLD))
    d.polygon(p(points[0], points[1], (50, 52), points[9]), fill=c("#fff3b0"))
    d.polygon(p(points[8], points[9], (50, 52), points[7]), fill=c("#ffe88a"))


def sila(d, p, c):
    """A bar with weights."""
    d.line(p((22, 71), (78, 29)), fill=c("#ffd0c4"), width=round(p.u * 9))
    for far, long in ((-33, 15), (-20, 23), (20, 23), (33, 15)):
        x, y = 50 + .8 * far, 50 - .6 * far
        for more, wide, colour in ((1.6, 13, INK), (0, 8.5, WHITE)):
            nx, ny = .6 * (long + more), .8 * (long + more)
            d.line(p((x - nx, y - ny), (x + nx, y + ny)), fill=c(colour), width=round(p.u * wide))


def zylka(d, p, c):
    """A hook on a line with a knot."""
    d.line(p((60, 4), (60, 30)), fill=c("#c4ecff"), width=round(p.u * 5))
    d.ellipse(p((50, 16), (70, 38)), outline=c(GOLD), width=round(p.u * 6))
    d.line(p((60, 36), (60, 62)), fill=c(WHITE), width=round(p.u * 10))
    d.arc(p((21, 40), (65, 88)), 0, 185, fill=c(WHITE), width=round(p.u * 10))
    d.polygon(p((12, 66), (24, 42), (36, 66)), fill=c(WHITE))


def spark(d, p, c, x, y, r):
    points = [(x + q * math.cos(i * math.pi / 4), y + q * math.sin(i * math.pi / 4)) for i, q in ((i, r if i % 2 == 0 else r * .3) for i in range(8))]
    d.polygon(p(*points), fill=c(WHITE))


def signs():
    """name: what paints it, in the order of Stat.java."""
    return {name: globals()[name] for name in TONES}


def sign(windows, size, name):
    """One of them, so many pixels of the window wide."""

    def paint(d, u):
        d.rounded_rectangle((2 * u, 2 * u, 98 * u, 98 * u), radius=22 * u, fill=windows.rgb(INK))
        d.rounded_rectangle((7 * u, 7 * u, 93 * u, 93 * u), radius=17 * u, fill=windows.rgb(TONES[name]))
        signs()[name](d, Field(u), windows.rgb)

    return windows.big(size, paint)


# ---- the windows -------------------------------------------------------------------------------------------------------

# The upper edges of the rows of slots: four above the buttons, one with them, and three where the own things of a player lie.
ABOVE = [35, 53, 71, 89]
BELOW = [138, 156, 174]
# Where the lines of the plate begin that tells what a trophy or an animal does.
LINES = [50, 59, 69, 78]


def nail(windows):
    """An empty place on the boat: a board with a nail."""
    picture = windows.simple(17.5, 17.5, "#8a5a30", "#5a361a", "#c08a50", 2.4, .7)
    small = windows.big(17.5, lambda d, u: (
        [d.line((14 * u, y * u, 86 * u, y * u), fill=windows.rgb("#4a2a12", 120), width=round(2.4 * u)) for y in (34, 58, 78)],
        d.ellipse((41 * u, 33 * u, 59 * u, 51 * u), fill=windows.rgb(INK)), d.ellipse((44 * u, 35 * u, 56 * u, 47 * u), fill=windows.rgb("#d5dee8"))))
    picture.alpha_composite(small)
    return picture


def anchor(windows, size):
    """On the card of what is on the boat."""
    def paint(d, u):
        d.ellipse((2 * u, 2 * u, 98 * u, 98 * u), fill=windows.rgb(INK))
        d.ellipse((8 * u, 8 * u, 92 * u, 92 * u), fill=windows.rgb("#2f8fe0"))
        white = windows.rgb(WHITE)
        d.ellipse((41 * u, 16 * u, 59 * u, 34 * u), outline=white, width=round(6 * u))
        d.line((50 * u, 32 * u, 50 * u, 80 * u), fill=white, width=round(9 * u))
        d.line((35 * u, 44 * u, 65 * u, 44 * u), fill=white, width=round(8 * u))
        d.arc((25 * u, 34 * u, 75 * u, 84 * u), 10, 170, fill=white, width=round(9 * u))
    return windows.big(size, paint)


def pictures(windows):
    """name: (picture, upper edges in the window)."""
    all_, mix = {}, windows.mix
    for name in TONES:
        all_["cecha_" + name] = (sign(windows, 14, name), [(ABOVE + BELOW)[ORDER.index(name) // 2] + 2])
        all_["mala_cecha_" + name] = (sign(windows, 9, name), [top - 2 for top in LINES])
    all_["cecha"] = (windows.simple(79.5, 17.5, "#17496a", "#0d2d44", "#2f7aa0", 2.6, .7), ABOVE + BELOW)
    all_["cecha_brak"] = (windows.simple(79.5, 17.5, "#0e2c40", "#0a2032", "#1f4a63", 2.6, .6), ABOVE + BELOW)
    all_["miejsce"] = (nail(windows), [89])
    cards = [*ABOVE[:2], 89, *BELOW]
    for name, tone in {"zwykle": "#c98a4a", "srebrne": "#c4d4e6", "zlote": "#ffc93c", "wyspa": "#4be3a0", "morze": "#ffc93c"}.items():
        all_["tlo_" + name] = (windows.simple(17.5, 17.5, mix(tone, "#0d2d44", .5), mix(tone, "#0a2236", .8), tone, 2.4, .8), cards)
    for name, look in {"karta": ("#17496a", "#0d2d44", "#2f7aa0", .6), "wybrana": ("#d99a1e", "#7a4e0c", "#fff0b0", .9), "pusta": ("#0b2538", "#081b2b", "#17405a", .5)}.items():
        all_["nizej_" + name] = (windows.simple(17.5, 17.5, *look[:3], 2.4, look[3]), BELOW)
    all_["na_lodce"] = (anchor(windows, 8), [top + 10 for top in BELOW[:2]])
    all_["kotwica"] = (anchor(windows, 9), [91])
    all_["nisza_zamek"] = (windows.lock(16), [68])
    return all_


if __name__ == "__main__":
    import lowisko_windows as windows

    here = os.path.dirname(os.path.abspath(__file__))
    out = Image.new("RGBA", (7 * 150, 2 * 150 + 60), windows.rgb("#0f3a56"))
    for i, one in enumerate(signs()):
        picture = sign(windows, 14, one)
        out.alpha_composite(picture.resize((140, 140), Image.Resampling.LANCZOS), (i % 7 * 150 + 5, i // 7 * 150 + 5))
        out.alpha_composite(sign(windows, 9, one), (i * 60 + 5, 312))
    os.makedirs(os.path.join(here, "build"), exist_ok=True)
    out.save(os.path.join(here, "build", "statystyki.png"))
