"""Jak złowić Lewiatana: the little map of a settlement with its fifty plots, in the window of a free plot and in the list of all of
them (Java: lowisko/PlotMap.java, which has the same numbers). See lowisko_windows.py, which adds them to its font; sizes are pixels
of the window, places on the map are blocks from the middle of the settlement.
"""
import math

from PIL import Image, ImageDraw, ImageFilter

SIDE = 90
TOP = 35
# Pixels for a block: the last houses are 151 blocks from the middle.
SCALE = SIDE / 332
MARK = 7.5
RING = 10.5
# The middle of a house, seen from the middle of the settlement: rows of the north, of the east and the west, and of the south.
ROWS = [-136.5, -96.5, -90, -60, -53, -30, -23, 0, 23, 30, 53, 60, 90, 96.5, 136.5]


def place(blocks):
    return SIDE / 2 + blocks * SCALE


def tops(size):
    """The upper edges of a picture of this size on every row, whole pixels as the font wants them."""
    return [TOP + math.floor(place(row) - size / 2 + .5) for row in ROWS]


def pictures(w):
    """w is the module lowisko_windows with everything it draws with."""
    s, rgb = w.s, w.rgb
    big = 3
    u = w.K * big

    def plan():
        image = Image.new("RGBA", (s(SIDE) * big, s(SIDE) * big), (0, 0, 0, 0))
        image.paste(w.fade(image.size, "#2f93c4", "#1f6f9f"), (0, 0))
        d = ImageDraw.Draw(image)

        def box(x0, z0, x1, z1, tone, round_=0):
            at = [place(v) * u for v in (min(x0, x1), min(z0, z1), max(x0, x1), max(z0, z1))]
            d.rounded_rectangle(at, radius=round_ * SCALE * u, fill=rgb(tone))

        def disc(x, z, r, tone):
            d.ellipse([(place(x) - r * SCALE) * u, (place(z) - r * SCALE) * u, (place(x) + r * SCALE) * u, (place(z) + r * SCALE) * u], fill=rgb(tone))
        # The shallow water around everything, brighter than the sea.
        glow = Image.new("RGBA", image.size, rgb("#6fe0e6", 0))
        ImageDraw.Draw(glow).rounded_rectangle([place(-158) * u, place(-158) * u, place(158) * u, place(158) * u], radius=30 * SCALE * u, fill=rgb("#6fe0e6", 215))
        image.alpha_composite(glow.filter(ImageFilter.GaussianBlur(5 * SCALE * u)))
        d = ImageDraw.Draw(image)
        for x in (-98, 98):
            for z in (-98, 98):
                disc(x, z, 14, "#f2deA2".lower())
                disc(x, z, 10.5, "#6fbf5a")
        # Wooden streets: the outer one, the ways to it and the avenues.
        wood, edge = "#b9854c", "#7d4c22"
        for grow, tone in ((2.2, edge), (0, wood)):
            for z, reach in ((-118, 141), (118, 149)):
                box(-reach - grow, z - 3.4 - grow, reach + grow, z + 3.4 + grow, tone)
            for x in (-118, 118):
                box(x - 3.4 - grow, -118, x + 3.4 + grow, 118, tone)
            for far in (-78, 78):
                box(far - 3.4 - grow, -118, far + 3.4 + grow, 118, tone)
                box(-118, far - 3.4 - grow, 118, far + 3.4 + grow, tone)
            box(-6 - grow, -118, 6 + grow, -80, tone)
            box(-118, -6 - grow, -80, 6 + grow, tone)
            box(80, -6 - grow, 118, 6 + grow, tone)
        # The island in the middle with the market, and its harbour with the canal to the sea.
        box(-83, -83, 83, 83, "#7a6a4c", 6)
        box(-81, -81, 81, 81, "#ecdcb2", 5)
        box(-68, -20, 68, 72, "#8a7a5a", 2)
        box(-66, -18, 66, 70, "#2a86bd")
        box(-10, 66, 10, 90, "#8a7a5a")
        box(-8, 66, 8, 114, "#2a86bd")
        box(-12, 114.6, 12, 121.4, wood)
        for x in (-24.5, 24.5):
            box(x - 5, -20, x + 5, 40, edge)
            box(x - 3.4, -20, x + 3.4, 38, wood)
        disc(0, -47, 10, "#8a7a5a")
        disc(0, -47, 7.6, "#4fb8ea")
        for i, x in enumerate((-45, -34, -9, 9, 35, 45)):
            box(x - 4, -33, x + 4, -25, ("#ff7a5a", "#5cb8ff", "#ffc93c", "#c77dff", "#6beb6b", "#ff9ad0")[i], 1)
        image = image.resize((s(SIDE), s(SIDE)), Image.LANCZOS)
        mask = Image.new("L", image.size, 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, image.width - 1, image.height - 1), radius=s(3), fill=255)
        out = Image.new("RGBA", image.size, (0, 0, 0, 0))
        out.paste(image, (0, 0), mask)
        d = ImageDraw.Draw(out)
        d.rounded_rectangle((0, 0, out.width - 1, out.height - 1), radius=s(3), outline=rgb(w.INK), width=s(.75))
        d.rounded_rectangle((s(.75), s(.75), out.width - 1 - s(.75), out.height - 1 - s(.75)), radius=s(2.25), outline=rgb("#8fd4f5"), width=3)
        return out

    def house(size):
        """White, so that the game can tint it."""
        def paint(d, p):
            d.polygon([(50 * p, 0), (100 * p, 44 * p), (92 * p, 56 * p), (92 * p, 100 * p), (8 * p, 100 * p), (8 * p, 56 * p), (0, 44 * p)], fill=rgb(w.INK))
            d.polygon([(50 * p, 12 * p), (86 * p, 45 * p), (14 * p, 45 * p)], fill=rgb("#ffffff"))
            d.rectangle((19 * p, 50 * p, 81 * p, 89 * p), fill=rgb("#d9d9d9"))
            d.rectangle((41 * p, 62 * p, 59 * p, 89 * p), fill=rgb(w.INK))
        return w.big(size, paint)

    def free(size):
        """A place with nothing on it but its four corners and a plus."""
        def paint(d, p):
            d.rounded_rectangle((2 * p, 2 * p, 98 * p, 98 * p), radius=18 * p, fill=rgb(w.INK))
            d.rounded_rectangle((13 * p, 13 * p, 87 * p, 87 * p), radius=10 * p, fill=rgb("#ffffff"))
            d.rectangle((43 * p, 27 * p, 57 * p, 73 * p), fill=rgb(w.INK))
            d.rectangle((27 * p, 43 * p, 73 * p, 57 * p), fill=rgb(w.INK))
        return w.big(size, paint)

    def ring(size):
        def paint(d, p):
            d.rounded_rectangle((0, 0, 99 * p, 99 * p), radius=26 * p, outline=rgb(w.INK), width=round(17 * p))
            d.rounded_rectangle((4 * p, 4 * p, 95 * p, 95 * p), radius=22 * p, outline=rgb("#ffffff"), width=round(9 * p))
        return w.big(size, paint)
    marks = tops(MARK)
    # One more of each beside the words that explain them.
    return {
        "osada_plan": (plan(), [TOP]),
        "osada_dom": (house(MARK), [*marks, 175]),
        "osada_wolna": (free(MARK), [*marks, 175]),
        "osada_ta": (ring(RING), tops(RING)),
        "blok_zielony": (w.simple(71.5, 35.5, "#4fd06a", "#1f8a3c", "#b8ffb0", 5, 1, .2), [TOP]),
        "blok_szary": (w.simple(71.5, 35.5, "#4a5b6b", "#2c3a47", "#7f93a5", 5, 1, .2), [TOP]),
        "blok_opis": (w.simple(71.5, 35.5, "#113c58", "#0a2538", "#3f9cc4", 4, .7), [71]),
    }
