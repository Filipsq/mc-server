"""Jak złowić Lewiatana: the window of the bell (Java: lowisko/TravelWindow.java), a postcard of every place it goes to. See
lowisko_windows.py, which adds them to its font; sizes are pixels of the window.
"""
import math
import random

from PIL import Image, ImageDraw, ImageFilter

# Three columns and two rows, each of three slots by two.
WIDE, HIGH = 53.5, 35.5
TOPS = [35, 71]
INK = "#071422"


def pictures(w):
    """w is the module lowisko_windows with everything it draws with."""
    s, rgb = w.s, w.rgb

    def card(top, low, edge, paint):
        """A picture in a frame, with a dark band for the name at the bottom. Units of paint are pixels of the window."""
        big = 3
        image = Image.new("RGBA", (s(WIDE) * big, s(HIGH) * big), (0, 0, 0, 0))
        image.paste(w.fade(image.size, top, low), (0, 0))
        u = w.K * big
        d = ImageDraw.Draw(image)

        def f(*points):
            return [(x * u, y * u) for x, y in points]
        paint(d, u, f, image)
        band = Image.new("RGBA", image.size, (0, 0, 0, 0))
        ImageDraw.Draw(band).rectangle((0, 24.5 * u, image.width, image.height), fill=rgb(INK, 165))
        image.alpha_composite(band)
        image = image.resize((s(WIDE), s(HIGH)), Image.LANCZOS)
        mask = Image.new("L", image.size, 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, image.width - 1, image.height - 1), radius=s(3), fill=255)
        out = Image.new("RGBA", image.size, (0, 0, 0, 0))
        out.paste(image, (0, 0), mask)
        d = ImageDraw.Draw(out)
        d.rounded_rectangle((0, 0, out.width - 1, out.height - 1), radius=s(3), outline=rgb(INK), width=s(.75))
        d.rounded_rectangle((s(.75), s(.75), out.width - 1 - s(.75), out.height - 1 - s(.75)), radius=s(2.25), outline=rgb(edge), width=3)
        return out

    def water(d, u, f, y, tones, first=0):
        """The sea from here down, with small waves; the ones before the first are there already."""
        for row, tone in list(enumerate(tones))[first:]:
            points = [(x / 4, y + row * 2.6 + .55 * math.sin(x / 4 * .7 + row * 2.1)) for x in range(0, int(WIDE * 4) + 2)]
            d.polygon(f((0, HIGH), *points, (WIDE, HIGH)), fill=rgb(tone))

    def sun(image, u, x, y, r, tone, glow):
        light = Image.new("RGBA", image.size, rgb(glow, 0))
        ImageDraw.Draw(light).ellipse(((x - r * 2) * u, (y - r * 2) * u, (x + r * 2) * u, (y + r * 2) * u), fill=rgb(glow, 150))
        image.alpha_composite(light.filter(ImageFilter.GaussianBlur(r * u * .6)))
        ImageDraw.Draw(image).ellipse(((x - r) * u, (y - r) * u, (x + r) * u, (y + r) * u), fill=rgb(tone))

    def dom(d, u, f, image):
        sun(image, u, 42, 9, 4, "#fff3c0", "#ffd36b")
        d = ImageDraw.Draw(image)
        d.polygon(f((0, 23), (8, 17), (17, 20), (27, 16), (40, 19), (WIDE, 15), (WIDE, 28), (0, 28)), fill=rgb("#c96a7a"))
        water(d, u, f, 23.5, ("#5fc6e8", "#3d9ccc", "#2a7cb0"))
        # A house on its deck, with a light in the window.
        for x in (14, 20, 26, 32):
            d.rectangle((x * u, 21 * u, (x + 1.2) * u, 28 * u), fill=rgb("#4a2c18"))
        d.rectangle((11 * u, 20.4 * u, 36 * u, 22.2 * u), fill=rgb("#8a5628"))
        d.rectangle((15.5 * u, 12 * u, 31 * u, 20.6 * u), fill=rgb("#f2e2c4"))
        d.polygon(f((13, 12.6), (23.2, 4.6), (33.5, 12.6)), fill=rgb("#a8322a"))
        d.polygon(f((13, 12.6), (23.2, 4.6), (23.2, 6.6), (15.6, 12.6)), fill=rgb("#d9584a"))
        d.rectangle((27 * u, 4.4 * u, 29.6 * u, 9 * u), fill=rgb("#7d4c22"))
        d.rectangle((18 * u, 14.2 * u, 22 * u, 18 * u), fill=rgb("#ffd85e"))
        d.line((*f((20, 14.2))[0], *f((20, 18))[0]), fill=rgb("#8a5628"), width=round(.6 * u))
        d.rectangle((25 * u, 14.4 * u, 28.4 * u, 20.6 * u), fill=rgb("#6b3f1c"))
        # The flag of whoever lives there.
        d.line((*f((38, 22))[0], *f((38, 8))[0]), fill=rgb("#4a2c18"), width=round(.8 * u))
        d.polygon(f((38, 8.2), (45, 10.2), (38, 13)), fill=rgb("#ffc93c"))

    def port(d, u, f, image):
        sun(image, u, 11, 8, 3.4, "#fff8dc", "#ffe9a0")
        d = ImageDraw.Draw(image)
        for x, y, r in ((36, 7, 2.6), (39.5, 6, 3.4), (43.5, 7.2, 2.6)):
            d.ellipse(((x - r) * u, (y - r * .7) * u, (x + r) * u, (y + r * .7) * u), fill=rgb("#ffffff", 235))
        water(d, u, f, 21, ("#4fb8ea", "#3596d0", "#2378b0"))
        d.polygon(f((12, 24.5), (17, 19), (35, 19), (41, 24.5)), fill=rgb("#6f7f5a"))
        d.polygon(f((17, 19), (35, 19), (37.4, 21.2), (15, 21.2)), fill=rgb("#9fc46a"))
        # The lighthouse with its light.
        beam = Image.new("RGBA", image.size, rgb("#fff2a0", 0))
        ImageDraw.Draw(beam).polygon(f((27.6, 5.4), (WIDE, .6), (WIDE, 10.6), (27.6, 8.2)), fill=rgb("#fff2a0", 170))
        image.alpha_composite(beam)
        d = ImageDraw.Draw(image)
        d.polygon(f((22, 9.4), (28, 9.4), (30, 19.6), (20, 19.6)), fill=rgb("#ffffff"))
        d.polygon(f((21.4, 12.3), (28.6, 12.3), (29.2, 15.4), (20.8, 15.4)), fill=rgb("#ff5a46"))
        d.rectangle((21 * u, 8.4 * u, 29 * u, 9.8 * u), fill=rgb("#33475a"))
        d.rectangle((22.4 * u, 5 * u, 27.6 * u, 8.6 * u), fill=rgb("#ffe45a"))
        d.polygon(f((21.4, 5.2), (25, 1.8), (28.6, 5.2)), fill=rgb("#ff5a46"))
        d.rectangle((35 * u, 20 * u, 49 * u, 21.2 * u), fill=rgb("#8a5628"))
        for x in (37, 42, 47):
            d.rectangle((x * u, 20.6 * u, (x + 1) * u, 25 * u), fill=rgb("#5a3518"))

    def zatoka(d, u, f, image):
        sun(image, u, 43, 8, 3.6, "#fffbe0", "#fff3b0")
        d = ImageDraw.Draw(image)
        sea = ("#5fe6dc", "#35c8c4", "#1fa6ae", "#178a98")
        water(d, u, f, 14.5, sea)
        d.ellipse((2 * u, 11.4 * u, 26 * u, 24 * u), fill=rgb("#f6e0a0"))
        water(d, u, f, 14.5, sea, 1)
        # A palm that bends over the beach.
        d.line([p for q in f((12, 13.4), (13.4, 9), (16, 5)) for p in q], fill=rgb("#8a5628"), width=round(1.4 * u), joint="curve")
        for a in (-2.9, -2.2, -1.2, -.4, .5):
            x, y = 16 + 7 * math.cos(a), 5 + 4.4 * math.sin(a)
            d.polygon(f((16, 4.2), ((16 + x) / 2, (5 + y) / 2 - 1.8), (x, y + 1.6), ((16 + x) / 2, (5 + y) / 2 + .4)), fill=rgb("#3fae58"))
        # Corals below the clear water.
        for x, base, high, tone in ((31, 27, 8, "#ff7fb0"), (38, 27, 10.5, "#ff9a5c"), (45, 27, 7.5, "#c77dff"), (25, 27, 5, "#ff9a5c")):
            d.line([p for q in f((x, base), (x, base - high)) for p in q], fill=rgb(tone), width=round(1.7 * u))
            for side in (-1, 1):
                d.line([p for q in f((x, base - high * .35), (x + side * 2.6, base - high * .55), (x + side * 2.8, base - high * .9)) for p in q],
                       fill=rgb(tone), width=round(1.4 * u), joint="curve")
                d.ellipse(((x + side * 2.8 - .9) * u, (base - high * .9 - .9) * u, (x + side * 2.8 + .9) * u, (base - high * .9 + .9) * u), fill=rgb(tone))
            d.ellipse(((x - 1.1) * u, (base - high - 1.1) * u, (x + 1.1) * u, (base - high + 1.1) * u), fill=rgb(tone))

    def fiord(d, u, f, image):
        lights = Image.new("RGBA", image.size, rgb("#6fdce0", 0))
        ld = ImageDraw.Draw(lights)
        for base, tone in ((6, "#5fffc0"), (9, "#7fb8ff")):
            top = [(x, base + 2.4 * math.sin(x * .16 + base)) for x in range(0, 56, 2)]
            ld.polygon(f(*top, *[(x, y + 6) for x, y in reversed(top)]), fill=rgb(tone, 105))
        image.alpha_composite(lights.filter(ImageFilter.GaussianBlur(1.1 * u)))
        d = ImageDraw.Draw(image)
        chance = random.Random(5)
        for _ in range(16):
            x, y = chance.random() * WIDE, chance.random() * 12
            d.ellipse(((x - .22) * u, (y - .22) * u, (x + .22) * u, (y + .22) * u), fill=rgb("#ffffff", 220))
        d.polygon(f((0, 21), (7, 11), (12, 16), (19, 7.4), (27, 19), (31, 21)), fill=rgb("#b9d8ee"))
        d.polygon(f((19, 7.4), (27, 19), (31, 21), (20, 21), (17, 14)), fill=rgb("#7fa8cc"))
        d.polygon(f((7, 11), (12, 16), (14, 21), (6, 21)), fill=rgb("#8fb8d8"))
        water(d, u, f, 21, ("#2f7fb8", "#22659a", "#184c78"))
        # An iceberg close by.
        d.polygon(f((32, 24), (36, 14.6), (40, 17.4), (44, 10.6), (49, 18.6), (51.4, 24)), fill=rgb("#ffffff"))
        d.polygon(f((44, 10.6), (49, 18.6), (51.4, 24), (43.4, 24), (41.6, 17.6)), fill=rgb("#bfe2fa"))
        d.polygon(f((32, 24), (51.4, 24), (47, 28), (36, 27.4)), fill=rgb("#4f9cd0"))

    def wulkan(d, u, f, image):
        glow = Image.new("RGBA", image.size, rgb("#ff7a3c", 0))
        ImageDraw.Draw(glow).ellipse((15 * u, -4 * u, 39 * u, 14 * u), fill=rgb("#ff7a3c", 190))
        image.alpha_composite(glow.filter(ImageFilter.GaussianBlur(3 * u)))
        d = ImageDraw.Draw(image)
        for x, y, r in ((24, 3.4, 3.4), (29.6, 1.6, 4.2), (36, 2.6, 3.8), (42, 1.4, 3.2)):
            d.ellipse(((x - r) * u, (y - r * .7) * u, (x + r) * u, (y + r * .7) * u), fill=rgb("#4a2a34", 230))
        d.polygon(f((4, 25), (21, 7.4), (32.6, 7.4), (50, 25)), fill=rgb("#4a2526"))
        d.polygon(f((4, 25), (21, 7.4), (25, 7.4), (15, 25)), fill=rgb("#6b3732"))
        d.polygon(f((21, 7.4), (32.6, 7.4), (31, 10.6), (33.4, 17), (31.4, 25), (27.4, 25), (28.6, 17), (26.4, 11.6), (24, 19), (21, 23), (22, 13)),
                  fill=rgb("#ff5a24"))
        d.polygon(f((23, 7.4), (31, 7.4), (29.6, 9.8), (31.4, 17), (29.8, 24), (29, 17), (26.6, 9.8), (23.4, 14)), fill=rgb("#ffd34a"))
        for x, y, r in ((22.4, 4.4, .7), (33, 5, .8), (36.6, 8, .6), (18.4, 7.4, .6), (28, 3, .7)):
            d.ellipse(((x - r) * u, (y - r) * u, (x + r) * u, (y + r) * u), fill=rgb("#ffe45a"))
        water(d, u, f, 22.4, ("#c4482a", "#8a2c22", "#5a1c1c"))

    def miasto(d, u, f, image):
        rays = Image.new("RGBA", image.size, rgb("#c9fff0", 0))
        rd = ImageDraw.Draw(rays)
        for x in (10, 24, 39):
            rd.polygon(f((x, 0), (x + 5, 0), (x - 3, 26), (x - 12, 26)), fill=rgb("#c9fff0", 46))
        image.alpha_composite(rays.filter(ImageFilter.GaussianBlur(.8 * u)))
        d = ImageDraw.Draw(image)
        # Towers far away, then the temple.
        for x, top, wide in ((3, 13, 5), (10, 9, 4), (41, 10, 5), (47, 14, 5)):
            d.rectangle((x * u, top * u, (x + wide) * u, 27 * u), fill=rgb("#2c4a8a"))
            d.polygon(f((x - .6, top), (x + wide / 2, top - 4), (x + wide + .6, top)), fill=rgb("#3a5ca8"))
        d.polygon(f((14.6, 11), (26.7, 4.6), (39, 11)), fill=rgb("#6ff0d0"))
        d.polygon(f((17.6, 10), (26.7, 5.9), (36, 10)), fill=rgb("#3fcbb0"))
        d.rectangle((15.6 * u, 11 * u, 38 * u, 12.8 * u), fill=rgb("#8ff8de"))
        for x in (17, 22.4, 28.4, 34):
            d.rectangle((x * u, 12.8 * u, (x + 2.8) * u, 23.6 * u), fill=rgb("#6ff0d0"))
            d.rectangle(((x + 1.9) * u, 12.8 * u, (x + 2.8) * u, 23.6 * u), fill=rgb("#3fae9a"))
        d.rectangle((13.6 * u, 23.4 * u, 40 * u, 27 * u), fill=rgb("#4fd8bc"))
        for x, y, r in ((8, 6, .9), (9.8, 3.6, .6), (44, 5, .8), (45.6, 2.6, .5), (31, 2.6, .6)):
            d.ellipse(((x - r) * u, (y - r) * u, (x + r) * u, (y + r) * u), outline=rgb("#dffcff", 230), width=round(.35 * u))

    def frame():
        """Around the place where the player is."""
        image = w.sheet(WIDE, HIGH)
        d = ImageDraw.Draw(image)
        d.rounded_rectangle((0, 0, image.width - 1, image.height - 1), radius=s(3), outline=rgb("#ffe9a8"), width=s(1.5))
        d.rounded_rectangle((s(.5), s(.5), image.width - 1 - s(.5), image.height - 1 - s(.5)), radius=s(2.6), outline=rgb("#ffb52e"), width=s(1))
        return image

    places = {"dom": (card("#ff9a6b", "#ffd08a", "#ffd36b", dom), 0), "port": (card("#5fc4f5", "#c6ecff", "#ffd36b", port), 0),
              "zatoka": (card("#7fd8f5", "#d8f8ff", "#ff9ac4", zatoka), 0), "fiord": (card("#0f2348", "#2a5a8a", "#8fe9ff", fiord), 1),
              "wulkan": (card("#3a1420", "#a8402a", "#ff9a5c", wulkan), 1), "miasto": (card("#1f6f9a", "#143a70", "#6ff0d0", miasto), 1)}
    all_ = {f"podroz_{name}": (image, [TOPS[row]]) for name, (image, row) in places.items()}
    all_["podroz_tutaj"] = (frame(), TOPS)
    return all_
