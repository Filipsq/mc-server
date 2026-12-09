"""The Smecz! shop (pl.mchosting.server.smecz.SmeczShop): a pictured icon for every ball trail,
point effect and pair of gloves, the gloves players hold in a match, and the volleyball decoration
of the shop window. Everything is drawn here. Item models: mchosting:smecz/sklep/<name> (icons)
and mchosting:smecz/rekawice/<glove> (in the hand); names match BallEffect (lower case key).
"""
import math
import random

from PIL import Image, ImageDraw

S = 32  # icon size in pixels
BIG = 8  # drawn this many times larger, then scaled down with a hard edge

# key, colour light, colour dark, motif — order and keys match BallEffect.Kind.GLOVES.
GLOVES = [
    ("ogniste", "#ffb43a", "#d8341a", "fire"),
    ("cieniste", "#8a5ae0", "#2a1a45", "shadow"),
    ("lodowe", "#dff6ff", "#4aaee0", "ice"),
    ("burzowe", "#ffe94d", "#2f64d8", "storm"),
    ("kwiatowe", "#ff9ccf", "#3f9a46", "flower"),
    ("kosmiczne", "#c86cff", "#1c0f4a", "space"),
    ("zlote", "#fff0a0", "#c88a10", "gold"),
]

TRAILS = [("ogien", "fire"), ("serca", "hearts"), ("iskry", "sparks"), ("snieg", "snow"), ("nutki", "notes")]
POINTS = ["fajerwerki", "blyskawica", "konfetti", "wybuch"]


def rgb(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(4))


def canvas():
    image = Image.new("RGBA", (S * BIG, S * BIG), (0, 0, 0, 0))
    return image, ImageDraw.Draw(image)


def finish(image):
    """Down to 32x32 and a dark outline around everything, like Minecraft items."""
    small = image.resize((S, S), Image.LANCZOS)
    px = small.load()
    for y in range(S):
        for x in range(S):
            r, g, b, a = px[x, y]
            px[x, y] = (r, g, b, 255 if a > 110 else 0)
    out = small.copy()
    po = out.load()
    edge = (24, 18, 30, 255)
    for y in range(S):
        for x in range(S):
            if px[x, y][3] == 0 and any(
                    0 <= x + dx < S and 0 <= y + dy < S and px[x + dx, y + dy][3]
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                po[x, y] = edge
    return out


def b(v):
    return v * BIG


def bw(v):
    """A line width in drawing pixels."""
    return max(1, round(v * BIG))


def ball(d, cx, cy, r):
    """The Smecz! ball: white with a blue cap and a yellow band, a highlight on top."""
    d.ellipse((b(cx - r), b(cy - r), b(cx + r), b(cy + r)), fill=rgb("#f7f7f2"))
    d.chord((b(cx - r), b(cy - r), b(cx + r), b(cy + r)), 200, 340, fill=rgb("#2f6fe0"))
    d.chord((b(cx - r), b(cy - r), b(cx + r), b(cy + r)), 20, 160, fill=rgb("#ffcc1f"))
    d.arc((b(cx - r * 0.6), b(cy - r * 1.3), b(cx + r * 1.6), b(cy + r * 0.9)), 120, 220,
          fill=rgb("#1c2c55"), width=bw(1))
    d.ellipse((b(cx - r * 0.5), b(cy - r * 0.6), b(cx - r * 0.1), b(cy - r * 0.25)), fill=(255, 255, 255, 230))


def heart(d, cx, cy, r, color):
    d.ellipse((b(cx - r), b(cy - r), b(cx), b(cy)), fill=color)
    d.ellipse((b(cx), b(cy - r), b(cx + r), b(cy)), fill=color)
    d.polygon([(b(cx - r), b(cy - r * 0.45)), (b(cx + r), b(cy - r * 0.45)), (b(cx), b(cy + r))], fill=color)


def star(d, cx, cy, r, color, points=4):
    pts = []
    for i in range(points * 2):
        a = math.pi * i / points - math.pi / 2
        rr = r if i % 2 == 0 else r * 0.38
        pts.append((b(cx + math.cos(a) * rr), b(cy + math.sin(a) * rr)))
    d.polygon(pts, fill=color)


def flame(d, cx, cy, h, w, outer, inner):
    d.polygon([(b(cx - w), b(cy)), (b(cx), b(cy - h)), (b(cx + w), b(cy)), (b(cx + w * 0.6), b(cy + w * 0.7)),
               (b(cx - w * 0.6), b(cy + w * 0.7))], fill=outer)
    d.polygon([(b(cx - w * 0.5), b(cy + 0.2)), (b(cx), b(cy - h * 0.55)), (b(cx + w * 0.5), b(cy + 0.2)),
               (b(cx), b(cy + w * 0.5))], fill=inner)


def snowflake(d, cx, cy, r, color):
    for i in range(3):
        a = math.pi * i / 3
        dx, dy = math.cos(a) * r, math.sin(a) * r
        d.line((b(cx - dx), b(cy - dy), b(cx + dx), b(cy + dy)), fill=color, width=bw(1))
    d.ellipse((b(cx - 0.8), b(cy - 0.8), b(cx + 0.8), b(cy + 0.8)), fill=color)


def note(d, cx, cy, color):
    d.ellipse((b(cx - 2), b(cy), b(cx + 1), b(cy + 2.4)), fill=color)
    d.line((b(cx + 0.6), b(cy + 1), b(cx + 0.6), b(cy - 5)), fill=color, width=bw(1))
    d.polygon([(b(cx + 0.6), b(cy - 5)), (b(cx + 3.5), b(cy - 3.6)), (b(cx + 3.5), b(cy - 2.2)),
               (b(cx + 0.6), b(cy - 3.4))], fill=color)


def bolt(d, cx, cy, h, color):
    w = h * 0.35
    d.polygon([(b(cx + w * 0.3), b(cy - h / 2)), (b(cx - w), b(cy + h * 0.08)), (b(cx - w * 0.05), b(cy + h * 0.08)),
               (b(cx - w * 0.4), b(cy + h / 2)), (b(cx + w), b(cy - h * 0.1)), (b(cx + w * 0.05), b(cy - h * 0.1))],
              fill=color)


# ---- ball trails ----------------------------------------------------------------------------

def trail_icon(motif):
    image, d = canvas()
    rnd = random.Random(motif)
    # The trail runs from the bottom-left to the ball at the top-right.
    for i in range(6):
        t = i / 5
        x, y = 5 + t * 15, 27 - t * 15
        size = 1.6 + t * 2.4
        if motif == "fire":
            flame(d, x, y + size * 0.4, size * 2.2, size, rgb("#ff4a1a"), rgb("#ffd23a"))
        elif motif == "hearts":
            heart(d, x, y, size, rgb("#ff4f8a") if i % 2 else rgb("#ff9cc4"))
        elif motif == "sparks":
            star(d, x, y, size * 1.2, rgb("#fff27a") if i % 2 else rgb("#ffb84a"))
        elif motif == "snow":
            snowflake(d, x, y, size * 1.1, rgb("#e8f8ff"))
        elif motif == "notes":
            note(d, x + rnd.uniform(-1, 1), y + 2, [rgb("#ff5a5a"), rgb("#5ad0ff"), rgb("#7aff6a")][i % 3])
    ball(d, 23, 9, 7)
    return finish(image)


# ---- point effects --------------------------------------------------------------------------

def point_icon(name):
    image, d = canvas()
    if name == "wybuch":
        rays = 12
        pts = []
        for i in range(rays * 2):
            a = math.pi * i / rays
            r = 14 if i % 2 == 0 else 8
            pts.append((b(16 + math.cos(a) * r), b(18 + math.sin(a) * r * 0.8)))
        d.polygon(pts, fill=rgb("#ff7a1a"))
        star(d, 16, 18, 8, rgb("#ffe04a"), points=6)
        d.rectangle((b(3), b(28), b(29), b(31)), fill=rgb("#c8a06a"))
        for x in (6, 12, 20, 26):  # the floor jumps up in a wave
            d.rectangle((b(x - 2), b(25 - abs(16 - x) / 4), b(x + 2), b(28)), fill=rgb("#e0bc84"))
        ball(d, 16, 17, 4.5)
    elif name == "blyskawica":
        for cx, cy, r in ((10, 9, 6), (18, 7, 7), (24, 10, 5.5), (15, 11, 6)):
            d.ellipse((b(cx - r), b(cy - r * 0.7), b(cx + r), b(cy + r * 0.7)), fill=rgb("#4a4f66"))
        bolt(d, 17, 20, 18, rgb("#ffe94d"))
        d.ellipse((b(9), b(27), b(25), b(31)), fill=rgb("#fff6a0", 180))
    elif name == "fajerwerki":
        colors = [rgb("#ff4a4a"), rgb("#ffd23a"), rgb("#4ad0ff"), rgb("#7aff6a"), rgb("#d86aff")]
        for cx, cy, r, k in ((11, 11, 8, 0), (22, 14, 7, 2), (16, 23, 6, 4)):
            for i in range(10):
                a = math.pi * 2 * i / 10
                c = colors[(i + k) % 5]
                d.line((b(cx + math.cos(a) * 2), b(cy + math.sin(a) * 2), b(cx + math.cos(a) * r),
                        b(cy + math.sin(a) * r)), fill=c, width=bw(1))
                d.ellipse((b(cx + math.cos(a) * r - 1), b(cy + math.sin(a) * r - 1), b(cx + math.cos(a) * r + 1),
                           b(cy + math.sin(a) * r + 1)), fill=c)
    elif name == "konfetti":
        rnd = random.Random(7)
        colors = [rgb("#ff4a4a"), rgb("#ffd23a"), rgb("#4ad0ff"), rgb("#7aff6a"), rgb("#ff7ad8")]
        ball(d, 16, 20, 6)
        for i in range(26):
            x, y = rnd.uniform(3, 29), rnd.uniform(2, 17)
            a = rnd.uniform(0, math.pi)
            dx, dy = math.cos(a) * 1.6, math.sin(a) * 1.6
            d.line((b(x - dx), b(y - dy), b(x + dx), b(y + dy)), fill=colors[i % 5], width=bw(1.4))
    return finish(image)


# ---- gloves ---------------------------------------------------------------------------------

def glove_shape(d, light, dark):
    """A volleyball glove seen from the palm side: four fingers, a thumb and a cuff."""
    for i, (x, top) in enumerate(((9, 6), (13, 4), (17, 4.5), (21, 7))):
        d.rounded_rectangle((b(x - 1.8), b(top), b(x + 1.8), b(17)), radius=b(1.8), fill=mix(light, dark, 0.15 * (i % 2)))
    d.rounded_rectangle((b(7), b(13), b(23.5), b(25)), radius=b(3), fill=light)
    d.polygon([(b(7.5), b(17)), (b(3), b(12)), (b(4.6), b(10.5)), (b(9.5), b(15))], fill=light)
    d.ellipse((b(2.4), b(9.6), b(5.6), b(12.8)), fill=light)
    # Shading on the right, the cuff band at the bottom.
    d.rectangle((b(20), b(14), b(23.5), b(24.5)), fill=mix(light, dark, 0.35))
    d.rounded_rectangle((b(6.5), b(24), b(24), b(29)), radius=b(1.5), fill=dark)
    d.line((b(7.5), b(26.5), b(23), b(26.5)), fill=mix(dark, (255, 255, 255, 255), 0.35), width=bw(0.8))


def glove_icon(light, dark, motif):
    image, d = canvas()
    L, D = rgb(light), rgb(dark)
    glove_shape(d, L, D)
    if motif == "fire":
        for x, top in ((9, 6), (13, 4), (17, 4.5), (21, 7)):
            flame(d, x, top + 1.5, 5, 2.2, rgb("#ff5a1a"), rgb("#ffe04a"))
        flame(d, 15, 22, 6, 3, rgb("#ff5a1a"), rgb("#ffe04a"))
    elif motif == "shadow":
        for x, y, r in ((12, 18, 2.5), (18, 16, 2), (15, 21, 1.6)):
            d.ellipse((b(x - r), b(y - r), b(x + r), b(y + r)), fill=rgb("#c8a0ff", 170))
        for x in (5, 26, 27):
            d.ellipse((b(x - 1.5), b(12), b(x + 1.5), b(15)), fill=rgb("#5a3a90", 200))
    elif motif == "ice":
        snowflake(d, 15, 19, 4, rgb("#3a8ad0"))
        for x, top in ((9, 6), (13, 4), (17, 4.5), (21, 7)):
            d.polygon([(b(x - 1.6), b(top + 1)), (b(x), b(top - 2.5)), (b(x + 1.6), b(top + 1))], fill=rgb("#ffffff"))
    elif motif == "storm":
        bolt(d, 15.5, 18.5, 11, rgb("#2f64d8"))
        for x, y in ((4, 7), (26, 5), (27, 16)):
            star(d, x, y, 2, rgb("#ffe94d"))
    elif motif == "flower":
        for k in range(5):
            a = math.pi * 2 * k / 5
            d.ellipse((b(15 + math.cos(a) * 2.6 - 1.8), b(19 + math.sin(a) * 2.6 - 1.8),
                       b(15 + math.cos(a) * 2.6 + 1.8), b(19 + math.sin(a) * 2.6 + 1.8)), fill=rgb("#ffffff"))
        d.ellipse((b(13.6), b(17.6), b(16.4), b(20.4)), fill=rgb("#ffd23a"))
        d.ellipse((b(19), b(9), b(22.5), b(11.5)), fill=rgb("#6ad05a"))
    elif motif == "space":
        rnd = random.Random(3)
        for i in range(9):
            star(d, rnd.uniform(8, 23), rnd.uniform(8, 24), rnd.uniform(0.8, 1.8), rgb("#ffffff"))
        d.ellipse((b(13), b(16), b(19), b(22)), fill=rgb("#ff7af0"))
        d.arc((b(10.5), b(17.5), b(21.5), b(20.5)), 0, 360, fill=rgb("#ffd0ff"), width=bw(0.7))
    elif motif == "gold":
        star(d, 15, 19, 4.5, rgb("#ffffff"))
        star(d, 21, 9, 2, rgb("#ffffff"))
        d.line((b(9), b(15), b(12), b(12)), fill=rgb("#fffbe0"), width=bw(1))
    return finish(image)


def plain_glove():
    """The free gloves everybody gets: white with the court's blue cuff."""
    image, d = canvas()
    glove_shape(d, rgb("#f2f2ee"), rgb("#2f6fe0"))
    return finish(image)


def category_icons():
    trails, d = canvas()
    for i in range(5):
        t = i / 4
        d.ellipse((b(4 + t * 14 - 1.4 - t), b(27 - t * 14 - 1.4 - t), b(4 + t * 14 + 1.4 + t), b(27 - t * 14 + 1.4 + t)),
                  fill=(255, 255, 255, 150 + int(100 * t)))
    ball(d, 23, 9, 7)
    burst, d = canvas()
    star(d, 16, 16, 14, rgb("#ffcc1f"), points=8)
    star(d, 16, 16, 8, rgb("#ffffff"), points=8)
    gloves, d = canvas()
    glove_shape(d, rgb("#f2f2ee"), rgb("#ff8a2b"))
    return {"kat_slady": finish(trails), "kat_punkt": finish(burst), "kat_rekawice": finish(gloves)}


GLOVE_DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, -90, 30], "translation": [0, 2, 1], "scale": [0.6, 0.6, 0.6]},
    "thirdperson_lefthand": {"rotation": [0, 90, -30], "translation": [0, 2, 1], "scale": [0.6, 0.6, 0.6]},
    "firstperson_righthand": {"rotation": [0, -90, 20], "translation": [1.5, 3, 1], "scale": [0.6, 0.6, 0.6]},
    "firstperson_lefthand": {"rotation": [0, 90, -20], "translation": [1.5, 3, 1], "scale": [0.6, 0.6, 0.6]},
}


def icons():
    """Every picture by its item name, for the pack and for previews."""
    out = {}
    for key, motif in TRAILS:
        out["slad_" + key] = trail_icon(motif)
    for key in POINTS:
        out["punkt_" + key] = point_icon(key)
    for key, light, dark, motif in GLOVES:
        out["rekawice_" + key] = glove_icon(light, dark, motif)
    out["rekawice_zwykle"] = plain_glove()
    out.update(category_icons())
    return out


def build(g):
    """Writes textures, models and item definitions into the pack (g = the generator module)."""
    for name, image in icons().items():
        g.save(image, "textures", "item", "smecz", "sklep", name + ".png")
        g.model("minecraft:item/generated", "mchosting:item/smecz/sklep/" + name, "smecz", "sklep", name)
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/smecz/sklep/" + name}},
                     "items", "smecz", "sklep", name + ".json")
    # Gloves in the hand: the same pictures, held a little smaller than a normal item.
    for key in [g_[0] for g_ in GLOVES] + ["zwykle"]:
        g.write_json({"parent": "minecraft:item/generated",
                      "textures": {"layer0": "mchosting:item/smecz/sklep/rekawice_" + key},
                      "display": GLOVE_DISPLAY}, "models", "item", "smecz", "rekawice", key + ".json")
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/smecz/rekawice/" + key}},
                     "items", "smecz", "rekawice", key + ".json")


def decorate_window(g, image):
    """The shop window (WINDOWS entry smecz_sklep): balls in the header, a net and coloured rows."""
    Z = image.size[0] // 176
    s = lambda v: round(v * Z)
    d = ImageDraw.Draw(image)
    # A net across the header behind the title, then balls flying over it on the right.
    for x in range(112, 170, 4):
        d.line((s(x), s(10), s(x), s(30)), fill=(255, 255, 255, 40), width=1)
    for y in range(10, 31, 4):
        d.line((s(112), s(y), s(168), s(y)), fill=(255, 255, 255, 40), width=1)
    d.line((s(112), s(10), s(168), s(10)), fill=(255, 255, 255, 140), width=Z)
    for i, x in enumerate(range(116, 146, 5)):  # dotted flight line of the big ball
        d.ellipse((s(x) - Z, s(29 - i * 2.6) - Z, s(x) + Z, s(29 - i * 2.6) + Z), fill=(255, 255, 255, 120))
    for cx, cy, r in ((126, 9, 4.5), (150, 17, 7), (165, 7, 3.5)):
        ball_scaled(d, s(cx), s(cy), s(r))
    # A coloured stripe for each section: trails, point effects, gloves (rows 1, 2 and 3).
    for row, color in ((1, "#ff8a2b"), (2, "#e0504a"), (3, "#8a5ae0")):
        y = 17 + 18 * row
        d.rounded_rectangle((s(5), s(y + 2), s(6.5), s(y + 16)), radius=Z, fill=rgb(color))
        d.rounded_rectangle((s(8), s(y + 1) + 1, s(24), s(y + 17) - 2), radius=s(3),
                            fill=mix(rgb(color), (34, 37, 45, 255), 0.65))


def ball_scaled(d, cx, cy, r):
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=rgb("#f7f7f2"))
    d.chord((cx - r, cy - r, cx + r, cy + r), 200, 340, fill=rgb("#2f6fe0"))
    d.chord((cx - r, cy - r, cx + r, cy + r), 20, 160, fill=rgb("#ffcc1f"))
    d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=(28, 30, 40, 255), width=max(1, r // 6))
