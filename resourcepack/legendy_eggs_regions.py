"""Region identity for the Legendy hatchery, maps and menus: a flat sigil and a hanging banner for every region.

    mchosting:legendy/region/sigil<r>    a shield with the region's symbol, a flat icon for windows
    mchosting:legendy/region/banner<r>   cloth in the region's colour with gold trim and the same symbol

The banner is 16 x 24 px (1 x 1.5 blocks at display scale 1) and hangs from the model's centre (8, 8, 8): that
point is the middle of its top edge, so an item display placed on a wall hook shows the banner below it. Its
front looks towards +z in the file. Colours: legendy_eggs.REGION_COLORS (HatcheryDecor.COLOR in the plugin).
"""

import math

from PIL import Image

import legendy_eggs
from legendy_eggs import Art, REGION_COLORS, mix, noise, rgb, tone

CREAM, SHADE, GOLD, GOLD_D, GOLD_L, WOOD = "fff6de", "d9c9a0", "e9b93c", "a87420", "ffe88c", "7b5230"
SYMBOL = 19      # symbols are drawn on SYMBOL x SYMBOL texels


def symbol(region, main=CREAM, shade=SHADE, dark=None, accent=GOLD_L):
    """The region's sign in two tones; `dark` is used for the thin details cut into it."""
    n = SYMBOL
    c = n / 2
    a = Art(n, n)
    dark = dark or shade
    if region == 0:        # a sprig of leaves
        a.leaf(4, 16, 16, 1.5, 5.2, main)
        a.line(1, 18.5, 13.5, 4.5, dark)
        for t in (.3, .5, .7):
            x, y = 4 + 12 * t, 16 - 14.5 * t
            a.line(x, y, x + 3.2, y + .6, dark)
            a.line(x, y, x - .6, y - 3.4, dark)
        a.line(1, 18.5, 3.5, 16.5, shade)
    elif region == 1:      # the sun
        a.star(c, c, c, c * .5, 8, main)
        a.disc(c, c, c * .56, dark)
        a.disc(c, c, c * .56 - 1.1, main)
    elif region == 2:      # a snowflake
        r = c - .5
        for k in range(6):
            ang = math.radians(k * 60 + 90)
            dx, dy = math.cos(ang), math.sin(ang)
            a.line(c - .5, c - .5, c - .5 + dx * r, c - .5 + dy * r, main)
            for t in (.5, .78):
                for turn in (-60, 60):
                    b = math.radians(k * 60 + 90 + turn)
                    x, y = c - .5 + dx * r * t, c - .5 + dy * r * t
                    a.line(x, y, x + math.cos(b) * r * .26, y + math.sin(b) * r * .26, shade if t > .6 else main)
        a.disc(c, c, 1.6, main)
    elif region == 3:      # a scallop shell
        for y in range(n):
            for x in range(n):
                dx, dy = x + .5 - c, y + .5 - (n - 3.5)
                d = math.hypot(dx, dy)
                if dy <= .5 and d <= n - 4:
                    ang = math.degrees(math.atan2(-dy, dx))
                    a.dot(x, y, dark if int((ang + 10) / 20) % 2 == 0 and 3 < d < n - 5.5 else main)
        a.rect(int(c) - 3, n - 4, int(c) + 3, n - 2, shade)
    elif region == 4:      # a mushroom
        a.disc(c, 9, 9, main, ry=7.5)
        a.rect(0, 9, n, n, None)
        a.rect(1, 8, n - 1, 10, shade)
        a.rect(int(c) - 2, 10, int(c) + 3, 18, main)
        a.rect(int(c) + 1, 10, int(c) + 3, 18, shade)
        for x, y, r in ((5.5, 5.5, 1.6), (12.5, 4.5, 1.3), (9.5, 3, 1.0), (15, 7, .9)):
            a.disc(x, y, r, dark)
    elif region == 5:      # a flame
        a.poly([(9.5, 0), (13, 5), (12, 8), (15.5, 6), (17, 12), (14, 18), (5, 18), (2, 12), (4, 6.5), (6.5, 9),
                (7, 4)], main)
        a.poly([(9.5, 8), (12.5, 13), (11.5, 18), (7.5, 18), (6.5, 13)], dark)
    elif region == 6:      # bamboo
        for x, top in ((5, 1), (12, 5)):
            a.rect(x - 1, top, x + 2, n, main)
            for y in range(top + 4, n, 5):
                a.rect(x - 1, y, x + 2, y + 1, dark)
        a.leaf(7, 4, 13, 0, 1.5, shade)
        a.leaf(14, 8, 19, 4, 1.5, shade)
        a.leaf(14, 13, 19, 10.5, 1.4, shade)
        a.leaf(4, 9, 0, 5.5, 1.4, shade)
    elif region == 7:      # crystals
        a.poly([(9.5, 0), (13, 5), (12.5, 18), (6.5, 18), (6, 5)], main)
        a.poly([(9.5, 0), (9.5, 18), (6.5, 18), (6, 5)], shade)
        a.poly([(3.5, 7), (6, 10), (6, 18), (1.5, 18), (1.5, 10)], main)
        a.poly([(15.5, 9), (17.5, 12), (17.5, 18), (13, 18), (13, 12)], shade)
        a.line(9, 1, 9, 17, dark)
    elif region == 8:      # a bolt out of a cloud
        a.disc(6, 5.5, 4.2, main).disc(12, 4.5, 4.5, main).disc(15.5, 7, 3, main).disc(3.5, 7.5, 2.8, main)
        a.rect(3, 6, 17, 10, main)
        a.rect(3, 9, 17, 10, shade)
        a.poly([(11, 10), (6, 14.5), (9, 14.5), (6.5, 19), (13.5, 13), (10.5, 13), (13, 10)], accent)
    else:                  # a star in a ring
        a.star(c, c, c, c * .34, 4, main)
        a.star(c, c, c * .6, c * .3, 4, shade, None, -45)
        for y in range(n):
            for x in range(n):
                d = math.hypot((x + .5 - c) / (c - .2), (y + .5 - c) / (c * .42))
                if .82 <= d <= 1 and a.pix[y][x] is None and y + .5 > c - 1:
                    a.dot(x, y, accent)
    return a


def _grain(color, x, y, seed, amount=.07):
    f = 1 + (noise(x // 2, y // 2, seed) - .5) * amount + (noise(x, y, seed + 1) - .5) * amount * .5
    return tuple(max(0, min(255, int(v * f))) for v in rgb(color)) + (255,)


def sigil(region):
    """A 32 x 32 shield: gold rim, the region's colour, its symbol in cream."""
    color = REGION_COLORS[region]
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))

    def inside(x, y, inset):
        half = 13 - inset
        if y < 2 + inset:
            return False
        if y <= 17:
            return abs(x - 15.5) <= half
        return abs(x - 15.5) <= half - (y - 17) * (13 / 12.5) + inset * .35

    for y in range(32):
        for x in range(32):
            if not inside(x, y, 0):
                continue
            if not inside(x, y, 1):
                c = GOLD_D
            elif not inside(x, y, 2.4):
                c = GOLD_L if x + y < 26 else GOLD
            elif not inside(x, y, 3.2):
                c = tone(color, .5)
            else:
                c = mix(tone(color, 1.0), tone(color, .62), min(1, max(0, (y - 4) / 26)))
            img.putpixel((x, y), _grain(c, x, y, region))
    art = symbol(region, CREAM, SHADE, tone(color, .55))
    edge = Art(SYMBOL + 2, SYMBOL + 2).paste(art, 1, 1).outline(tone(color, .38))
    ox, oy = 16 - edge.w // 2 - 1 + 1, 4
    for y in range(edge.h):
        for x in range(edge.w):
            if edge.pix[y][x] is not None and inside(ox + x, oy + y, 2.4):
                img.putpixel((ox + x, oy + y), _grain(edge.pix[y][x], x, y, region + 40, .04))
    return img


BANNER_TOP = 8          # model y of the top edge (the rod's top); the banner hangs 24 px down from here
CLOTH_TOP = 6.5
STEPS = ((0, 16, -11.5), (2, 14, -13), (4, 12, -14.5), (6, 10, -16))    # x0, x1, bottom of the cloth there


def banner(region):
    """Elements and the 64 x 64 texture of a region's banner."""
    color = REGION_COLORS[region]
    tex = Image.new("RGBA", (64, 64), (0, 0, 0, 0))

    def bottom(x):
        low = STEPS[0][2]
        for x0, x1, b in STEPS:
            if x0 <= x < x1:
                low = b
        return low

    for v in range(46):
        for u in range(32):
            x, y = (u + .5) / 2, CLOTH_TOP - (v + .5) / 2
            if y < bottom(x):
                continue
            d = min(x, 16 - x, y - bottom(x), min(y - bottom(x - 1.01) if x > 1.01 else 9, y - bottom(x + 1.01)
                                                    if x < 14.99 else 9))
            fold = 1 + .06 * math.sin(x / 16 * math.pi * 3) - .1 * (v / 46)
            if d < 1:
                c = GOLD if (u + v) % 6 else GOLD_L
            elif d < 1.5:
                c = GOLD_D
            elif 2.5 <= d < 3:
                c = tone(color, .62)
            else:
                c = tone(mix(color, tone(color, .7), .35), fold)
            tex.putpixel((u, v), _grain(c, u, v, region + 7))
    art = symbol(region, CREAM, SHADE, tone(color, .5))
    edge = Art(SYMBOL + 2, SYMBOL + 2).paste(art, 1, 1).outline(tone(color, .42))
    for y in range(edge.h):
        for x in range(edge.w):
            if edge.pix[y][x] is not None:
                tex.putpixel((16 - edge.w // 2 + x, 7 + y), _grain(edge.pix[y][x], x, y, region + 90, .04))
    swatches = {"gold": (32, 0, GOLD), "wood": (40, 0, WOOD), "knob": (48, 0, GOLD_L), "back": (32, 8, tone(color, .6))}
    for sx, sy, c in swatches.values():
        for j in range(8):
            for i in range(8):
                tex.putpixel((sx + i, sy + j), _grain(tone(c, 1.05 - .1 * j / 8), i, j, region + sx))

    def uv(x0, y0, x1, y1):
        return [round(x0 / 4, 3), round(y0 / 4, 3), round(x1 / 4, 3), round(y1 / 4, 3)]

    def plain(name, w=4, h=4):
        sx, sy, _ = swatches[name]
        return {"texture": "#t", "uv": uv(sx, sy, sx + min(8, w), sy + min(8, h))}

    elements = []
    top = CLOTH_TOP
    for k, (x0, x1, low) in enumerate(STEPS):
        v0, v1 = (CLOTH_TOP - top) * 2, (CLOTH_TOP - low) * 2
        faces = {"south": {"texture": "#t", "uv": uv(x0 * 2, v0, x1 * 2, v1)},
                 "north": {"texture": "#t", "uv": uv(x1 * 2, v0, x0 * 2, v1)},
                 "east": plain("gold", 2, 8), "west": plain("gold", 2, 8), "down": plain("gold", 8, 2)}
        elements.append({"from": [x0, low, 7.5], "to": [x1, top, 8.5], "faces": faces})
        top = low
    six = ("north", "south", "east", "west", "up", "down")
    elements.append({"from": [-1, 6.5, 7.25], "to": [17, BANNER_TOP, 8.75], "faces": {f: plain("wood", 8, 3) for f in six}})
    for x in (-2, 17):
        elements.append({"from": [x, 6.25, 7], "to": [x + 1, BANNER_TOP, 9], "faces": {f: plain("knob") for f in six}})
    for x in (2, 13):       # loops that hold the cloth on the rod
        elements.append({"from": [x, 6.3, 7.1], "to": [x + 1, BANNER_TOP + 0, 8.9],
                         "faces": {f: plain("gold") for f in six}})
    return elements, tex


def build(g):
    for region in range(len(REGION_COLORS)):
        key = "sigil" + str(region)
        g.save(sigil(region), "textures", "item", "legendy", "region", key + ".png")
        g.write_json({"parent": "minecraft:item/generated",
                      "textures": {"layer0": "mchosting:item/legendy/region/" + key}},
                     "models", "item", "legendy", "region", key + ".json")
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/region/" + key}},
                     "items", "legendy", "region", key + ".json")
        key = "banner" + str(region)
        elements, tex = banner(region)
        g.save(tex, "textures", "item", "legendy", "region", key + ".png")
        gui = legendy_eggs.gui_display(elements, 15.0, (0, 0, 0))
        g.write_json({"textures": {"t": "mchosting:item/legendy/region/" + key,
                                   "particle": "mchosting:item/legendy/region/" + key},
                      "elements": elements, "display": {"gui": gui}},
                     "models", "item", "legendy", "region", key + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/region/" + key}},
                     "items", "legendy", "region", key + ".json")
