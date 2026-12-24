"""Próby Mistrzów: four painted windows, one for every trial (area "common" of legendy_gui.py, windows 10..13; Java:
TrialsScreen). On the left the list of the trials, on the right a big picture of the chosen one (legendy_scenes.py) that
shows what it is about, under it what one wins, and the button that starts it.

Until 2026-12-24 these were four small drawings. Fiq: "ikonki low quality i słabe, nie oddają trybu".

Preview: python3 legendy_gui_trials.py <folder>
"""
import os
import sys

from PIL import Image, ImageDraw

import legendy_gui as G
import legendy_gui_duo as duo
import legendy_gui_look as L
import legendy_scenes as scenes

FIRST = 10                                  # of the area "common" (TrialsScreen.window)
LOCKED = 0xEFFF                             # the grey button over "Rozpocznij" (TrialsScreen.LOCKED)
# scene, name, what it is, a short word for the corner, what one wins, the words of the button, what is counted; colours
TRIALS = (
    ("koszmar", "Koszmar", "Wrogowie mają 2 razy więcej życia.", "2× życia", "kryształy, broń, tęczowe skorupki",
     "Wybierz loch", None, ("#7A2434", "#FF8A7A")),
    ("rush", "Boss Rush", "Wszyscy bossowie, jeden po drugim.", "10 bossów", "kryształy, broń, tęczowe skorupki",
     "Rozpocznij", None, ("#7C4C1E", "#FFC873")),
    ("wieza", "Wieża", "Z każdym piętrem silniejszy boss.", "bez końca", "kryształy, broń, tęczowe skorupki",
     "Rozpocznij", "Rekord", ("#24508E", "#96CEFF")),
    ("rajd", "Rajd świata", "Cel na dziś: 30 wygranych z Noxem.", "cały serwer", "tęczowe skorupki i punkty gildii",
     "Rozpocznij", "Dziś", ("#50308E", "#D6AAFF")),
)
SCENE_BOX = L.box_of(3, 35)
STRIP, PRIZES, RECORD = L.box_of(36, 44), L.box_of(36, 41), L.box_of(42, 44)


def s(v):
    return L.s(v)


def _row(image, trial, chosen):
    name, words, tone = TRIALS[trial][0], TRIALS[trial][1], TRIALS[trial][7]
    x0, y0, x1, y1 = L.box_of(9 * trial, 9 * trial + 2)
    top, low, edge = (L.mix(tone[0], "#FFFFFF", .12), L.mix(tone[0], L.TILE_LOW, .3), tone[1]) if chosen else ("#1E2C54", "#141F3E", "#3A5080")
    L.panel(image, (x0, y0, x1, y1), top, low, edge, 2.4)
    size = 14
    picture = scenes.sign(name, s(size))
    mask = Image.new("L", picture.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, picture.width - 1, picture.height - 1), radius=s(1.8), fill=255)
    image.paste(picture, (s(x0 + 1.75), s(y0 + 1.75)), mask)
    ImageDraw.Draw(image).rounded_rectangle((s(x0 + 1.75), s(y0 + 1.75), s(x0 + 1.75) + picture.width - 1, s(y0 + 1.75) + picture.height - 1),
                                            radius=s(1.8), outline=G.rgb(edge if chosen else "#4C679C"), width=2)
    left = x0 + size + 4.4
    L.text(image, (left, (y0 + y1) / 2 + .3), words, L.fitting(words, x1 - left - 2, 5.6),
           L.WHITE if chosen else "#B9C8EE", "lm")


def _scene(image, trial):
    name, words, about, corner, _, _, _, (deep, light) = TRIALS[trial]
    x0, y0, x1, y1 = SCENE_BOX
    w, h = s(x1) - s(x0), s(y1) - s(y0)
    picture = scenes.SCENES[name]()
    picture = picture.crop(((picture.width - w) // 2, (picture.height - h) // 2, (picture.width - w) // 2 + w, (picture.height - h) // 2 + h))
    fade = Image.new("L", (1, h), 0)
    for y in range(h):
        fade.putpixel((0, y), round(238 * min(1, max(0, (y - h + s(25)) / s(11)))))
    dark = Image.new("RGBA", (w, h), G.rgb(L.mix(deep, "#070C1A", .82)))
    dark.putalpha(fade.resize((w, h)))
    picture.alpha_composite(dark)
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), radius=s(3), fill=255)
    image.paste(picture, (s(x0), s(y0)), mask)
    ImageDraw.Draw(image).rounded_rectangle((s(x0), s(y0), s(x1) - 1, s(y1) - 1), radius=s(3), outline=G.rgb(light), width=3)
    L.text(image, (x0 + 4, y1 - 13.2), words, 7.6, L.WHITE, "lm")
    L.text(image, (x0 + 4, y1 - 5), about, L.fitting(about, x1 - x0 - 8, 5), "#DCE6FF", "lm")
    size = 5
    wide = L.width_of(corner, size) + 6
    L.panel(image, (x1 - 3.5 - wide, y1 - 18.2, x1 - 3.5, y1 - 8.7), deep, L.mix(deep, "#0A1020", .4), light, 2)
    L.text(image, (x1 - 3.5 - wide / 2, y1 - 13.2), corner, size, L.mix(light, "#FFFFFF", .55))


def window(trial):
    _, _, _, _, prize, start, count, (deep, light) = TRIALS[trial]
    image = L.window()
    L.panel(image, (4, 3.5, G.W - 4, 16.5), L.mix(L.HEAD, L.TRIALS[0], .6), L.mix(L.HEAD_LOW, L.TRIALS[0], .3), L.mix(L.HEAD_EDGE, L.TRIALS[1], .4), 2.8)
    L.put(image, L.crossed(), (15.5, 10), 17, 12)
    L.text(image, (27, 10.4), "Próby Mistrzów", 7.6, L.WHITE, "lm")
    L.text(image, (167, 10.5), "po 50. lochu", 5, "#FFB9C2", "rm")
    for row in range(len(TRIALS)):
        _row(image, row, row == trial)
    _scene(image, trial)
    # The chosen row points at its picture.
    x, y = L.box_of(9 * trial, 9 * trial + 2)[2], L.box_of(9 * trial, 9 * trial + 2)[1] + 8.25
    ImageDraw.Draw(image).polygon([(s(x - .3), s(y - 3.4)), (s(x + 3.4), s(y)), (s(x - .3), s(y + 3.4))], fill=G.rgb(light))
    x0, y0, x1, y1 = PRIZES if count else STRIP
    L.panel(image, (x0, y0, x1, y1), "#1B2B50", "#121D38", "#34507F", 2.6)
    L.put(image, chest(), (x0 + 9, (y0 + y1) / 2), 12, 12)
    L.text(image, (x0 + 17.5, y0 + 5.4), "Możesz wygrać", 5.4, "#FFD873", "lm")
    L.text(image, (x0 + 17.5, y0 + 12.1), prize, L.fitting(prize, x1 - x0 - 20, 4.8), "#C9D6F5", "lm")
    if count:
        x0, y0, x1, y1 = RECORD
        L.panel(image, RECORD, "#2A2440", "#171A36", "#C99A3A", 2.6)
        L.text(image, (x0 + 4, (y0 + y1) / 2 + .3), count, 5.4, "#FFE08A", "lm")
    duo.button(image, 46, 51, start, duo.GREEN, None, 7)
    duo.button(image, 52, 52, "", L.SLATE)
    x0, y0, x1, y1 = L.box_of(52, 52)
    L.text(image, ((x0 + x1) / 2, (y0 + y1) / 2 + .4), "?", 9, "#DCE6FF")
    return image


def chest():
    """An open chest full of light."""
    def paint(d, u):
        d.rounded_rectangle((8 * u, 46 * u, 92 * u, 92 * u), radius=5 * u, fill="#8A5426")
        d.rounded_rectangle((8 * u, 46 * u, 92 * u, 66 * u), radius=5 * u, fill="#B0713A")
        L.poly(d, u, ((10, 46), (20, 12), (80, 12), (90, 46)), "#A5652F")
        L.poly(d, u, ((18, 44), (26, 20), (74, 20), (82, 44)), "#FFE79A")
        for x in (10, 80):
            d.rectangle((x * u, 46 * u, (x + 10) * u, 92 * u), fill="#FFC846")
        d.rounded_rectangle((42 * u, 54 * u, 58 * u, 74 * u), radius=3 * u, fill="#FFE79A")
        for x, y, r in ((34, 34, 8), (52, 28, 9), (68, 36, 7)):
            L.poly(d, u, ((x, y - r), (x + r, y), (x, y + r), (x - r, y)), "#4FC8FF")
    return L._drawing(100, 100, paint)


def locked():
    """What covers the button before dungeon 50; Java writes how many are done to its right end."""
    x0, y0, x1, y1 = L.box_of(46, 51)
    image = Image.new("RGBA", (s(108), s(18)), (0, 0, 0, 0))
    L.panel(image, (x0 - 25, y0 - 107, x1 - 25, y1 - 107), duo.GREY[0], L.mix(duo.GREY[0], L.TILE_LOW, .55), duo.GREY[1], 2.4)
    L.text(image, (x0 - 25 + 5, (y0 + y1) / 2 - 107 + .3), "Ukończ 50 lochów", 5.8, "#C9D2E8", "lm")
    return image


def build(g):
    for trial in range(len(TRIALS)):
        G.window("common", FIRST + trial, window(trial))
    G.glyph("common", LOCKED, "trials_locked", G._mark_end(locked()), 18, 13 - 107)


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for trial in range(len(TRIALS)):
        window(trial).save(os.path.join(folder, f"trials{trial}.png"))
    locked().save(os.path.join(folder, "trials_locked.png"))
