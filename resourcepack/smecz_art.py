"""High quality pictures for the Smecz! shop: drawn big with gradients, soft light and glow, then
scaled down to 64x64 (Minecraft shows item textures of any size, so the details stay).
Used by smecz_shop.py.
"""
import math
import random

from PIL import Image, ImageChops, ImageDraw, ImageFilter

R = 512  # drawing size
OUT = 64  # texture size


def rgb(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(4))


def new(color=(0, 0, 0, 0)):
    return Image.new("RGBA", (R, R), color)


def mask():
    return Image.new("L", (R, R), 0)


def linear(c1, c2, angle=135):
    """A gradient over the whole picture; angle 90 = top to bottom, 135 = top-left to bottom-right."""
    a = math.radians(angle)
    dx, dy = math.cos(a), math.sin(a)
    small = 64
    g = Image.new("RGBA", (small, small))
    px = g.load()
    for y in range(small):
        for x in range(small):
            t = ((x - small / 2) * dx + (y - small / 2) * dy) / (small * 0.75) + 0.5
            px[x, y] = mix(c1, c2, max(0.0, min(1.0, t)))
    return g.resize((R, R), Image.BICUBIC)


def radial(cx, cy, radius, inner, outer):
    small = 128
    k = small / R
    g = Image.new("RGBA", (small, small))
    px = g.load()
    for y in range(small):
        for x in range(small):
            t = math.hypot(x - cx * k, y - cy * k) / (radius * k)
            px[x, y] = mix(inner, outer, max(0.0, min(1.0, t)))
    return g.resize((R, R), Image.BICUBIC)


def paint(base, m, source):
    """Puts {@code source} (a colour or a picture) on {@code base} where the mask is."""
    if isinstance(source, tuple):
        layer = Image.new("RGBA", (R, R), source)
    else:
        layer = source
    clipped = layer.copy()
    clipped.putalpha(ImageChops.multiply(layer.getchannel("A"), m))
    base.alpha_composite(clipped)


def glow(base, m, color, blur, strength=1.0):
    g = m.filter(ImageFilter.GaussianBlur(blur))
    if strength != 1.0:
        g = g.point(lambda v: min(255, int(v * strength)))
    layer = Image.new("RGBA", (R, R), color[:3] + (255,))
    layer.putalpha(ImageChops.multiply(g, Image.new("L", (R, R), color[3])))
    base.alpha_composite(layer)


def inner_shade(base, m, color=(20, 10, 30, 255), width=40, strength=0.75):
    """Darker towards the edges of a shape: gives it volume."""
    blurred = m.filter(ImageFilter.GaussianBlur(width))
    edge = ImageChops.subtract(m, blurred).point(lambda v: min(255, int(v * 2.2 * strength)))
    layer = Image.new("RGBA", (R, R), color[:3] + (255,))
    layer.putalpha(edge)
    base.alpha_composite(layer)


def highlight(base, m, box, alpha=150, blur=30):
    h = mask()
    ImageDraw.Draw(h).ellipse(box, fill=alpha)
    h = ImageChops.multiply(h.filter(ImageFilter.GaussianBlur(blur)), m)
    layer = Image.new("RGBA", (R, R), (255, 255, 255, 255))
    layer.putalpha(h)
    base.alpha_composite(layer)


def capsule(d, p1, p2, r, fill=255):
    d.line((p1, p2), fill=fill, width=int(r * 2))
    for x, y in (p1, p2):
        d.ellipse((x - r, y - r, x + r, y + r), fill=fill)


def finish(image, outline=(18, 12, 26, 255)):
    """Down to 64x64 with a thin dark outline, so it reads well on any background."""
    small = image.resize((OUT, OUT), Image.LANCZOS)
    alpha = small.getchannel("A")
    solid = alpha.point(lambda v: 255 if v > 60 else 0)
    ring = ImageChops.subtract(solid.filter(ImageFilter.MaxFilter(3)), solid)
    edge = Image.new("RGBA", (OUT, OUT), outline)
    edge.putalpha(ring.point(lambda v: 200 if v else 0))
    out = Image.new("RGBA", (OUT, OUT), (0, 0, 0, 0))
    out.alpha_composite(edge)
    out.alpha_composite(small)
    return out


# ---- shapes ----------------------------------------------------------------------------------

def heart_mask(cx, cy, r):
    m = mask()
    d = ImageDraw.Draw(m)
    d.ellipse((cx - r, cy - r * 0.95, cx + r * 0.08, cy + r * 0.1), fill=255)
    d.ellipse((cx - r * 0.08, cy - r * 0.95, cx + r, cy + r * 0.1), fill=255)
    d.polygon([(cx - r * 0.96, cy - r * 0.25), (cx + r * 0.96, cy - r * 0.25), (cx, cy + r * 1.05)], fill=255)
    return m


def star_points(cx, cy, r, inner=0.4, points=4, turn=0.0):
    pts = []
    for i in range(points * 2):
        a = math.pi * i / points - math.pi / 2 + turn
        rr = r if i % 2 == 0 else r * inner
        pts.append((cx + math.cos(a) * rr, cy + math.sin(a) * rr))
    return pts


def bolt_points(cx, cy, h, w=None):
    w = w or h * 0.42
    return [(cx + w * 0.25, cy - h / 2), (cx - w * 0.55, cy + h * 0.05), (cx - w * 0.02, cy + h * 0.05),
            (cx - w * 0.35, cy + h / 2), (cx + w * 0.6, cy - h * 0.1), (cx + w * 0.06, cy - h * 0.1)]


def flame_mask(cx, base, h, w, lean=0.0):
    """A flame tongue: round at the bottom, pointed and a little curved at the top."""
    m = mask()
    d = ImageDraw.Draw(m)
    pts = []
    steps = 40
    for i in range(steps + 1):
        t = i / steps  # 0 bottom .. 1 tip
        half = w * math.sin(math.pi * (0.15 + 0.85 * (1 - t))) * (1 - t) ** 0.35
        x = cx + lean * h * t * t
        pts.append((x - half, base - h * t))
    right = [(2 * (cx + lean * h * ((base - y) / h) ** 2) - x, y) for x, y in pts]
    d.polygon(pts + right[::-1], fill=255)
    d.ellipse((cx - w, base - w * 1.2, cx + w, base + w * 0.6), fill=255)
    return m


def snowflake(d, cx, cy, r, color, width):
    for i in range(6):
        a = math.pi * i / 3
        ex, ey = cx + math.cos(a) * r, cy + math.sin(a) * r
        d.line((cx, cy, ex, ey), fill=color, width=width)
        for f in (0.45, 0.7):
            bx, by = cx + math.cos(a) * r * f, cy + math.sin(a) * r * f
            for side in (-1, 1):
                b2 = a + side * math.pi / 4
                d.line((bx, by, bx + math.cos(b2) * r * 0.28, by + math.sin(b2) * r * 0.28), fill=color, width=width)
    d.ellipse((cx - width, cy - width, cx + width, cy + width), fill=color)


# ---- gloves ----------------------------------------------------------------------------------

# Fingers as (knuckle, tip, radius) in drawing space; a palm-side right glove, fingers a little spread.
FINGERS = [((180, 250), (150, 95), 31), ((235, 235), (228, 62), 33), ((290, 238), (305, 72), 32),
           ((338, 262), (372, 128), 29)]
THUMB = ((165, 335), (78, 245), 34)
PALM = (148, 215, 375, 405)
CUFF = (140, 392, 385, 470)


def glove_masks():
    hand = mask()
    d = ImageDraw.Draw(hand)
    for knuckle, tip, r in FINGERS:
        capsule(d, knuckle, tip, r)
    capsule(d, *THUMB[:2], THUMB[2])
    d.rounded_rectangle(PALM, radius=70, fill=255)
    cuff = mask()
    ImageDraw.Draw(cuff).rounded_rectangle(CUFF, radius=26, fill=255)
    return hand, cuff


def glove(light, dark, cuff_light, cuff_dark, extra=None, under=None):
    """A shaded glove; {@code under} draws behind it (glow, flames), {@code extra} on top of it."""
    image = new()
    hand, cuff = glove_masks()
    if under:
        under(image, hand)
    paint(image, hand, linear(light, dark, 120))
    # The fingers each get a soft edge line, so they read as separate fingers.
    lines = new()
    ld = ImageDraw.Draw(lines)
    for knuckle, tip, r in FINGERS[1:]:
        ld.line((knuckle[0] - r - 2, knuckle[1] - 10, knuckle[0] - r + 4, knuckle[1] + 25), fill=dark[:3] + (130,), width=6)
    lines = lines.filter(ImageFilter.GaussianBlur(2))
    paint(image, hand, lines)
    inner_shade(image, hand, mix(dark, (0, 0, 0, 255), 0.45), 36, 0.9)
    for knuckle, tip, r in FINGERS:  # light along every finger
        hx, hy = (knuckle[0] * 0.4 + tip[0] * 0.6) - r * 0.35, (knuckle[1] * 0.4 + tip[1] * 0.6)
        highlight(image, hand, (hx - r * 0.35, hy - r * 1.6, hx + r * 0.35, hy + r * 1.6), 120, 10)
    highlight(image, hand, (175, 230, 290, 320), 110, 30)
    if extra:
        extra(image, hand)
    # A padded cuff with a seam and a little ball badge.
    paint(image, cuff, linear(cuff_light, cuff_dark, 90))
    inner_shade(image, cuff, mix(cuff_dark, (0, 0, 0, 255), 0.5), 18, 0.9)
    seam = new()
    sd = ImageDraw.Draw(seam)
    for x in range(160, 370, 22):
        sd.line((x, 404, x + 12, 404), fill=(255, 255, 255, 140), width=5)
    paint(image, cuff, seam)
    highlight(image, cuff, (170, 395, 340, 420), 90, 8)
    badge(image, 262, 438, 22)
    return finish(image)


def badge(image, cx, cy, r):
    """A little white volleyball badge on the cuff (white with grey seams, no colours)."""
    b = new()
    d = ImageDraw.Draw(b)
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=rgb("#f6f6f0"), outline=(30, 30, 40, 255), width=4)
    d.arc((cx - r * 1.6, cy - r * 0.4, cx + r * 0.4, cy + r * 1.6), 270, 360, fill=(110, 110, 125, 255), width=4)
    d.arc((cx - r * 0.2, cy - r * 1.7, cx + r * 1.8, cy + r * 0.3), 90, 200, fill=(110, 110, 125, 255), width=4)
    image.alpha_composite(b)

def clip(image, m, layer):
    paint(image, m, layer)


def fire_gloves():
    def under(image, hand):
        # A burning aura behind the glove: tongues of fire between and beside the fingers.
        fl = mask()
        for x, base, h, w, lean in ((70, 330, 230, 40, -0.15), (205, 210, 205, 30, -0.05), (262, 200, 200, 30, 0.0),
                                    (338, 215, 200, 30, 0.08), (425, 330, 250, 42, 0.2), (440, 420, 150, 30, 0.25),
                                    (95, 440, 140, 28, -0.2)):
            fl = ImageChops.lighter(fl, flame_mask(x, base, h, w, lean))
        glow(image, fl, rgb("#ff5a00", 230), 24)
        paint(image, fl, linear(rgb("#ffe680"), rgb("#ff2a00"), 270))
        inner_shade(image, fl, rgb("#b01000"), 14, 0.7)
        core = mask()
        for x, base, h in ((70, 330, 120), (425, 330, 140)):
            core = ImageChops.lighter(core, flame_mask(x, base, h, 16))
        paint(image, core, rgb("#fff8d0", 230))

    def extra(image, hand):
        # Flame pattern up from the cuff over the palm.
        fl = mask()
        for x, h in ((190, 150), (240, 190), (290, 170), (340, 140)):
            fl = ImageChops.lighter(fl, flame_mask(x, 410, h, 34))
        fl = ImageChops.multiply(fl, hand)
        paint(image, fl, linear(rgb("#ffd23a", 235), rgb("#ff3a00", 235), 270))
        inner = mask()
        for x, h in ((240, 110), (290, 95)):
            inner = ImageChops.lighter(inner, flame_mask(x, 410, h, 16))
        paint(image, ImageChops.multiply(inner, hand), rgb("#fff2b0", 230))

    return glove(rgb("#ffa050"), rgb("#c0280c"), rgb("#3a2a2a"), rgb("#140c0c"), extra, under)


def shadow_gloves():
    rnd = random.Random(5)

    def under(image, hand):
        wisp = mask()
        d = ImageDraw.Draw(wisp)
        for i in range(14):
            x, y = rnd.uniform(60, 440), rnd.uniform(40, 360)
            r = rnd.uniform(18, 44)
            d.ellipse((x - r, y - r, x + r, y + r), fill=255)
        glow(image, ImageChops.lighter(hand, wisp), rgb("#9a5aff", 200), 40)

    def extra(image, hand):
        # Purple smoke curling over the dark glove and glowing eyes-like runes.
        smoke = new()
        d = ImageDraw.Draw(smoke)
        for i in range(10):
            x, y, r = rnd.uniform(150, 360), rnd.uniform(90, 380), rnd.uniform(25, 60)
            d.ellipse((x - r, y - r, x + r, y + r), fill=rgb("#b07aff", 70))
        smoke = smoke.filter(ImageFilter.GaussianBlur(18))
        paint(image, hand, smoke)
        rune = mask()
        rd = ImageDraw.Draw(rune)
        rd.arc((205, 255, 320, 370), 200, 520, fill=255, width=12)
        rd.line((262, 270, 262, 355), fill=255, width=12)
        rd.line((225, 312, 300, 312), fill=255, width=10)
        glow(image, rune, rgb("#d6a8ff", 255), 10)
        paint(image, rune, rgb("#f4e4ff"))

    return glove(rgb("#5a3a8a"), rgb("#140a24"), rgb("#2a1a40"), rgb("#0c0614"), extra, under)


def ice_gloves():
    def under(image, hand):
        glow(image, hand, rgb("#8fe3ff", 150), 28)

    def extra(image, hand):
        # Frost crystals on the fingertips, a big snowflake on the palm, sharp shine.
        frost = new()
        d = ImageDraw.Draw(frost)
        for knuckle, tip, r in FINGERS:
            for k in range(3):
                a = -math.pi / 2 + (k - 1) * 0.5
                d.polygon([(tip[0] - 10, tip[1] + 18), (tip[0] + math.cos(a) * r * 1.6, tip[1] + math.sin(a) * r * 1.6),
                           (tip[0] + 10, tip[1] + 18)], fill=(255, 255, 255, 230))
        snowflake(d, 262, 315, 62, (60, 150, 220, 255), 9)
        snowflake(d, 262, 315, 62, (255, 255, 255, 150), 3)
        paint(image, ImageChops.lighter(hand, mask()), frost)
        image.alpha_composite(frost)
        shine = mask()
        ImageDraw.Draw(shine).polygon([(170, 230), (200, 220), (150, 390), (130, 395)], fill=170)
        paint(image, ImageChops.multiply(shine.filter(ImageFilter.GaussianBlur(4)), hand), (255, 255, 255, 255))

    return glove(rgb("#eafaff"), rgb("#4a9ad8"), rgb("#9ad8ff"), rgb("#2a6aa8"), extra, under)


def storm_gloves():
    def under(image, hand):
        sparks = mask()
        d = ImageDraw.Draw(sparks)
        for x, y, h in ((70, 120, 90), (440, 160, 80), (455, 330, 70)):
            d.polygon(bolt_points(x, y, h), fill=255)
        glow(image, sparks, rgb("#ffe94d", 255), 14)
        paint(image, sparks, rgb("#fff8c0"))
        glow(image, hand, rgb("#4d9aff", 160), 26)

    def extra(image, hand):
        b = mask()
        ImageDraw.Draw(b).polygon(bolt_points(262, 305, 190, 120), fill=255)
        glow(image, ImageChops.multiply(b, hand), rgb("#ffe94d", 255), 14)
        paint(image, b, linear(rgb("#fffbe0"), rgb("#ffc41f"), 90))
        veins = new()
        d = ImageDraw.Draw(veins)
        for (x1, y1), (x2, y2) in (((150, 130), (180, 220)), ((228, 90), (235, 190)), ((305, 100), (300, 200)),
                                   ((365, 150), (340, 240))):
            d.line((x1, y1, (x1 + x2) / 2 + 12, (y1 + y2) / 2, x2, y2), fill=rgb("#9ad0ff", 220), width=7, joint="curve")
        paint(image, hand, veins)

    return glove(rgb("#3a5ac8"), rgb("#0c1440"), rgb("#ffcf2a"), rgb("#a86a00"), extra, under)


def flower_gloves():
    def flower(image, cx, cy, r, petal, centre):
        f = new()
        d = ImageDraw.Draw(f)
        for k in range(5):
            a = math.pi * 2 * k / 5 - math.pi / 2
            px, py = cx + math.cos(a) * r * 0.62, cy + math.sin(a) * r * 0.62
            d.ellipse((px - r * 0.5, py - r * 0.5, px + r * 0.5, py + r * 0.5), fill=petal)
        d.ellipse((cx - r * 0.32, cy - r * 0.32, cx + r * 0.32, cy + r * 0.32), fill=centre)
        image.alpha_composite(f)

    def extra(image, hand):
        vine = new()
        d = ImageDraw.Draw(vine)
        d.line((170, 395, 210, 330, 250, 300, 300, 270, 340, 230), fill=rgb("#2f8a3a"), width=12, joint="curve")
        for x, y, a in ((205, 335, -0.6), (265, 292, 0.5), (320, 255, -0.4)):
            d.ellipse((x - 26, y - 12, x + 26, y + 12), fill=rgb("#4fbf4a"))
        paint(image, hand, vine)
        flower(image, 262, 300, 58, rgb("#ffffff"), rgb("#ffcf2a"))
        flower(image, 345, 225, 34, rgb("#ffe0f0"), rgb("#ffcf2a"))
        flower(image, 190, 360, 30, rgb("#ffd0e8"), rgb("#ff9a3a"))

    def under(image, hand):
        petals = new()
        d = ImageDraw.Draw(petals)
        for x, y, r in ((60, 110, 20), (430, 120, 16), (455, 260, 22), (80, 380, 14)):
            d.ellipse((x - r, y - r * 0.6, x + r, y + r * 0.6), fill=rgb("#ff8fc8"))
        image.alpha_composite(petals)

    return glove(rgb("#ffb0d8"), rgb("#d0407e"), rgb("#4fbf4a"), rgb("#1f6a2a"), extra, under)


def space_gloves():
    rnd = random.Random(11)

    def under(image, hand):
        glow(image, hand, rgb("#c86cff", 200), 34)
        # Stars pulled towards the glove: streaks pointing at the palm.
        streaks = new()
        d = ImageDraw.Draw(streaks)
        for i in range(9):
            a = rnd.uniform(0, math.pi * 2)
            x, y = 260 + math.cos(a) * 235, 260 + math.sin(a) * 235
            d.line((x, y, x - math.cos(a) * 50, y - math.sin(a) * 50), fill=(255, 230, 255, 200), width=6)
        image.alpha_composite(streaks.filter(ImageFilter.GaussianBlur(2)))

    def extra(image, hand):
        # A galaxy: pink and blue nebula clouds and stars over the dark glove.
        neb = new()
        d = ImageDraw.Draw(neb)
        for x, y, r, c in ((220, 200, 90, "#ff5ad8"), (320, 300, 100, "#4a7aff"), (250, 330, 70, "#c86cff")):
            d.ellipse((x - r, y - r, x + r, y + r), fill=rgb(c, 150))
        paint(image, hand, neb.filter(ImageFilter.GaussianBlur(35)))
        stars = new()
        sd = ImageDraw.Draw(stars)
        for i in range(40):
            x, y, r = rnd.uniform(120, 400), rnd.uniform(60, 400), rnd.choice((3, 4, 5, 8))
            if r == 8:
                sd.polygon(star_points(x, y, 16, 0.3), fill=(255, 255, 255, 255))
            else:
                sd.ellipse((x - r, y - r, x + r, y + r), fill=(255, 255, 255, 230))
        paint(image, hand, stars)
        ring = mask()
        ImageDraw.Draw(ring).ellipse((205, 270, 320, 330), outline=255, width=8)
        planet = mask()
        ImageDraw.Draw(planet).ellipse((235, 262, 290, 317), fill=255)
        paint(image, planet, linear(rgb("#ffd0ff"), rgb("#a04ae0"), 135))
        paint(image, ring, rgb("#ffe6ff", 230))

    return glove(rgb("#3a1a7a"), rgb("#08041c"), rgb("#2a1a5a"), rgb("#0a0620"), extra, under)


def gold_gloves():
    def under(image, hand):
        glow(image, hand, rgb("#ffd23a", 170), 30)
        stars = mask()
        d = ImageDraw.Draw(stars)
        for x, y, r in ((75, 110, 34), (445, 150, 26), (450, 330, 20)):
            d.polygon(star_points(x, y, r, 0.25), fill=255)
        glow(image, stars, rgb("#fff2a0", 255), 10)
        paint(image, stars, rgb("#ffffff"))

    def extra(image, hand):
        # Metal: bright bands across the gold, a crown-like stamp on the palm.
        bands = new()
        d = ImageDraw.Draw(bands)
        for off, a in ((-60, 130), (40, 90), (120, 60)):
            d.polygon([(100 + off, 420), (160 + off, 420), (360 + off, 60), (300 + off, 60)], fill=(255, 255, 255, a))
        paint(image, hand, bands.filter(ImageFilter.GaussianBlur(10)))
        stamp = mask()
        ImageDraw.Draw(stamp).polygon(star_points(262, 315, 58, 0.45, 5), fill=255)
        paint(image, stamp, linear(rgb("#fff8d0"), rgb("#d89a10"), 135))
        inner_shade(image, stamp, rgb("#8a5a00"), 8, 0.8)

    return glove(rgb("#ffe680"), rgb("#a86a00"), rgb("#ffffff"), rgb("#c8c8c8"), extra, under)


def plain_gloves():
    return glove(rgb("#ffffff"), rgb("#b8bcc8"), rgb("#3a7af0"), rgb("#1a3a90"))


# ---- trails (no ball) ----------------------------------------------------------------------

def trail_fire():
    """Separate little fire puffs with smoke, drifting up to the right: no ball."""
    image = new()
    rnd = random.Random(11)
    puffs = [(105, 425, 46), (225, 320, 62), (365, 190, 84)]
    for i, (x, y, r) in enumerate(puffs):
        smoke = mask()
        sd = ImageDraw.Draw(smoke)
        for k in range(4):  # a round grey cloud behind and above every flame
            ox, oy = rnd.uniform(-0.9, 0.9) * r, rnd.uniform(-1.6, -0.6) * r
            rr = r * rnd.uniform(0.45, 0.7)
            sd.ellipse((x + ox - rr, y + oy - rr, x + ox + rr, y + oy + rr), fill=255)
        paint(image, smoke, linear(rgb("#8a7f80", 200), rgb("#3a3036", 200), 90))
        inner_shade(image, smoke, rgb("#1a1418"), 14, 0.6)
        highlight(image, smoke, (x - r, y - r * 2.2, x, y - r * 1.3), 90, 8)
        m = ImageChops.lighter(flame_mask(x, y + r * 0.5, r * 2.3, r * 0.8, lean=0.18),
                               flame_mask(x - r * 0.55, y + r * 0.6, r * 1.3, r * 0.45, lean=-0.2))
        m = ImageChops.lighter(m, flame_mask(x + r * 0.55, y + r * 0.6, r * 1.5, r * 0.45, lean=0.35))
        glow(image, m, rgb("#ff5000", 210), 16)
        paint(image, m, linear(rgb("#ffe680"), rgb("#e8200a"), 270))
        inner_shade(image, m, rgb("#a01000"), 12, 0.7)
        core = flame_mask(x, y + r * 0.45, r * 1.25, r * 0.38, lean=0.18)
        paint(image, core, rgb("#fffbe0", 240))
    sparks = new()
    spd = ImageDraw.Draw(sparks)
    for _ in range(10):
        t = rnd.random()
        x, y = 90 + t * 330 + rnd.uniform(-50, 50), 440 - t * 330 + rnd.uniform(-60, 30)
        s2 = rnd.uniform(6, 11)
        spd.ellipse((x - s2, y - s2, x + s2, y + s2), fill=rgb("#ffd23a"))
    image.alpha_composite(sparks)
    return finish(image)

def trail_hearts():
    image = new()
    for x, y, r, c1, c2 in ((120, 390, 55, "#ffa0c8", "#e0306e"), (250, 270, 78, "#ff8ab8", "#d01a5a"),
                            (380, 135, 100, "#ff7aa8", "#c0104a")):
        m = heart_mask(x, y, r)
        glow(image, m, rgb("#ff4f8a", 150), 22)
        paint(image, m, linear(rgb(c1), rgb(c2), 120))
        inner_shade(image, m, rgb("#600020"), 16, 0.7)
        highlight(image, m, (x - r * 0.75, y - r * 0.8, x - r * 0.15, y - r * 0.25), 220, 8)
    return finish(image)


def trail_sparks():
    image = new()
    for x, y, r, turn in ((110, 400, 50, 0.2), (215, 300, 70, 0.0), (330, 190, 95, 0.3), (430, 80, 40, 0.1),
                          (420, 330, 32, 0.0), (180, 140, 28, 0.4)):
        m = mask()
        ImageDraw.Draw(m).polygon(star_points(x, y, r, 0.22, 4, turn), fill=255)
        glow(image, m, rgb("#ffb000", 230), 22)
        paint(image, m, radial(x, y, r, rgb("#ffffff"), rgb("#ffcf2a")))
    return finish(image)


def trail_snow():
    image = new()
    for x, y, r in ((120, 390, 52), (250, 270, 75), (385, 135, 100), (420, 360, 36), (130, 160, 30)):
        m = mask()
        snowflake(ImageDraw.Draw(m), x, y, r, 255, max(6, int(r / 7)))
        glow(image, m, rgb("#7ad8ff", 220), 14)
        paint(image, m, linear(rgb("#ffffff"), rgb("#bfeaff"), 120))
    return finish(image)


def trail_notes():
    image = new()
    for x, y, s, c1, c2, double in ((110, 400, 0.7, "#ff8a8a", "#e02a2a", False), (230, 300, 0.95, "#8ad8ff", "#1a7ae0", True),
                                    (370, 190, 1.2, "#a0ff8a", "#2aa02a", False)):
        m = mask()
        d = ImageDraw.Draw(m)
        hw = 44 * s
        d.ellipse((x - hw, y - hw * 0.7, x + hw * 0.6, y + hw * 0.55), fill=255)
        d.rectangle((x + hw * 0.4, y - 190 * s, x + hw * 0.62, y), fill=255)
        if double:
            d.ellipse((x + 110 * s - hw, y - 40 * s - hw * 0.7, x + 110 * s + hw * 0.6, y - 40 * s + hw * 0.55), fill=255)
            d.rectangle((x + 110 * s + hw * 0.4, y - 230 * s, x + 110 * s + hw * 0.62, y - 40 * s), fill=255)
            d.polygon([(x + hw * 0.4, y - 190 * s), (x + 110 * s + hw * 0.62, y - 230 * s),
                       (x + 110 * s + hw * 0.62, y - 190 * s), (x + hw * 0.4, y - 150 * s)], fill=255)
        else:
            d.polygon([(x + hw * 0.4, y - 190 * s), (x + 110 * s, y - 130 * s), (x + 100 * s, y - 100 * s),
                       (x + hw * 0.62, y - 150 * s)], fill=255)
        glow(image, m, rgb(c1, 160), 16)
        paint(image, m, linear(rgb(c1), rgb(c2), 120))
        highlight(image, m, (x - hw * 0.7, y - hw * 0.5, x - hw * 0.1, y - hw * 0.1), 200, 6)
    return finish(image)


# ---- point effects -------------------------------------------------------------------------

def point_blast():
    """A cartoon explosion: spiky blast, layered fire cloud, smoke on top and flying sparks."""
    image = new()
    rnd = random.Random(4)
    cx, cy = 256, 280
    spikes = mask()
    ImageDraw.Draw(spikes).polygon(star_points(cx, cy, 245, 0.55, 11, 0.1), fill=255)
    glow(image, spikes, rgb("#ff6a00", 200), 30)
    paint(image, spikes, radial(cx, cy, 245, rgb("#ffb030"), rgb("#d0200a")))
    inner_shade(image, spikes, rgb("#7a0c00"), 24, 0.8)

    def cloud(radius, count, lumps, seed):
        m = mask()
        d = ImageDraw.Draw(m)
        r2 = random.Random(seed)
        d.ellipse((cx - radius, cy - radius, cx + radius, cy + radius), fill=255)
        for i in range(count):
            a = math.tau * i / count + r2.uniform(-0.15, 0.15)
            lr = lumps * r2.uniform(0.8, 1.15)
            x, y = cx + math.cos(a) * radius, cy + math.sin(a) * radius
            d.ellipse((x - lr, y - lr, x + lr, y + lr), fill=255)
        return m

    smoke = mask()
    sd = ImageDraw.Draw(smoke)
    for x, y, r in ((150, 120, 70), (250, 80, 85), (355, 115, 72), (200, 150, 60), (310, 150, 60)):
        sd.ellipse((x - r, y - r, x + r, y + r), fill=255)
    paint(image, smoke, linear(rgb("#9a8e8e"), rgb("#3e3438"), 90))
    inner_shade(image, smoke, rgb("#16100f"), 20, 0.7)
    highlight(image, smoke, (170, 30, 300, 100), 110, 14)
    for radius, lumps, c1, c2, seed in ((150, 62, "#ff8a1a", "#e0300a", 1), (100, 46, "#ffd23a", "#ff8a1a", 2),
                                        (55, 30, "#fffbe0", "#ffe070", 3)):
        m = cloud(radius, 9, lumps, seed)
        paint(image, m, radial(cx - radius * 0.25, cy - radius * 0.35, radius * 1.6, rgb(c1), rgb(c2)))
        inner_shade(image, m, rgb(c2), 16, 0.6)
    hot = mask()
    ImageDraw.Draw(hot).ellipse((cx - 50, cy - 50, cx + 50, cy + 50), fill=255)
    paint(image, hot.filter(ImageFilter.GaussianBlur(18)), rgb("#ffffff", 235))
    sparks = new()
    spd = ImageDraw.Draw(sparks)
    for _ in range(14):
        a = rnd.uniform(0, math.tau)
        dist = rnd.uniform(200, 245)
        x, y = cx + math.cos(a) * dist, cy + math.sin(a) * dist * 0.95
        s2 = rnd.uniform(9, 15)
        spd.polygon(star_points(x, y, s2 * 1.6, 0.4, 4, a), fill=rgb("#fff3a0"))
    image.alpha_composite(sparks)
    return finish(image)

def point_lightning():
    image = new()
    cloud = mask()
    d = ImageDraw.Draw(cloud)
    for x, y, r in ((150, 150, 85), (250, 115, 105), (360, 150, 90), (205, 190, 80), (310, 195, 85), (420, 195, 55),
                    (95, 200, 55)):
        d.ellipse((x - r, y - r, x + r, y + r), fill=255)
    paint(image, cloud, linear(rgb("#8a90aa"), rgb("#2a2e40"), 90))
    inner_shade(image, cloud, rgb("#10121c"), 34, 0.8)
    highlight(image, cloud, (160, 50, 340, 140), 120, 20)
    b = mask()
    ImageDraw.Draw(b).polygon([(280, 210), (190, 350), (250, 350), (205, 490), (345, 315), (275, 315), (330, 210)],
                              fill=255)
    glow(image, b, rgb("#ffe94d", 255), 34, 1.4)
    paint(image, b, linear(rgb("#ffffff"), rgb("#ffd23a"), 90))
    return finish(image)


def point_fireworks():
    image = new()
    for cx, cy, r, c1, c2 in ((180, 180, 150, "#ff5a5a", "#ffd23a"), (360, 300, 120, "#5ad8ff", "#c86cff"),
                              (150, 390, 70, "#7aff6a", "#ffffff")):
        rays = new()
        d = ImageDraw.Draw(rays)
        n = 16
        for i in range(n):
            a = math.pi * 2 * i / n
            x1, y1 = cx + math.cos(a) * r * 0.25, cy + math.sin(a) * r * 0.25
            x2, y2 = cx + math.cos(a) * r, cy + math.sin(a) * r
            col = rgb(c1) if i % 2 == 0 else rgb(c2)
            d.line((x1, y1, x2, y2), fill=col, width=max(6, int(r / 16)))
            d.ellipse((x2 - r / 12, y2 - r / 12, x2 + r / 12, y2 + r / 12), fill=(255, 255, 255, 255))
        glow(image, rays.getchannel("A"), rgb(c1, 200), 16)
        image.alpha_composite(rays)
        core = mask()
        ImageDraw.Draw(core).ellipse((cx - r * 0.18, cy - r * 0.18, cx + r * 0.18, cy + r * 0.18), fill=255)
        glow(image, core, (255, 255, 255, 255), 12)
    return finish(image)


def point_confetti():
    image = new()
    rnd = random.Random(4)
    # A party popper cone shooting curly ribbons and paper bits.
    cone = mask()
    ImageDraw.Draw(cone).polygon([(70, 470), (150, 310), (230, 390)], fill=255)
    paint(image, cone, linear(rgb("#ffd23a"), rgb("#e07a00"), 135))
    stripes = new()
    sd = ImageDraw.Draw(stripes)
    for k in range(3):
        sd.line((95 + k * 35, 455 - k * 8, 160 + k * 18, 330 + k * 22), fill=rgb("#e0304a"), width=14)
    paint(image, cone, stripes)
    inner_shade(image, cone, rgb("#603000"), 16, 0.8)
    colors = ["#ff4a6a", "#ffd23a", "#4ad0ff", "#7aff6a", "#c86cff", "#ff8a2b"]
    bits = new()
    d = ImageDraw.Draw(bits)
    for i in range(5):  # ribbons
        a = -math.pi / 4 + rnd.uniform(-0.5, 0.5)
        pts = []
        for k in range(30):
            t = k / 29
            dist = 80 + t * 330
            wob = math.sin(t * 9 + i) * 22
            pts.append((190 + math.cos(a) * dist - math.sin(a) * wob, 350 + math.sin(a) * dist + math.cos(a) * wob))
        d.line(pts, fill=rgb(colors[i % 6]), width=11, joint="curve")
    for i in range(34):  # paper bits
        a = -math.pi / 4 + rnd.uniform(-0.9, 0.9)
        dist = rnd.uniform(110, 400)
        x, y = 190 + math.cos(a) * dist, 350 + math.sin(a) * dist
        s = rnd.uniform(10, 18)
        turn = rnd.uniform(0, math.pi)
        dx, dy = math.cos(turn) * s, math.sin(turn) * s
        d.polygon([(x - dx - dy * 0.5, y - dy + dx * 0.5), (x + dx - dy * 0.5, y + dy + dx * 0.5),
                   (x + dx + dy * 0.5, y + dy - dx * 0.5), (x - dx + dy * 0.5, y - dy - dx * 0.5)],
                  fill=rgb(colors[i % 6]))
    image.alpha_composite(bits)
    return finish(image)


# ---- section icons -------------------------------------------------------------------------

def section_trails():
    """Three swooshes of light with sparkles at their heads: trails, no ball."""
    image = new()
    for k, (w, c) in enumerate(((44, "#ff8a2b"), (30, "#ff4f8a"), (22, "#5ad0ff"))):
        m = mask()
        d = ImageDraw.Draw(m)
        pts = [(60 + t * 3.4 + k * 40, 440 - t * 3.0 - k * 60 + math.sin(t / 18) * 26) for t in range(0, 101, 4)]
        for i in range(len(pts) - 1):
            ww = max(4, int(w * (i + 1) / len(pts)))
            d.line((pts[i], pts[i + 1]), fill=255, width=ww)
            d.ellipse((pts[i + 1][0] - ww / 2, pts[i + 1][1] - ww / 2, pts[i + 1][0] + ww / 2, pts[i + 1][1] + ww / 2),
                      fill=255)
        glow(image, m, rgb(c, 200), 16)
        paint(image, m, linear(rgb(c), rgb("#ffffff"), 135))
        hx, hy = pts[-1]
        star = mask()
        ImageDraw.Draw(star).polygon(star_points(hx, hy, w * 1.5, 0.35, 4), fill=255)
        glow(image, star, rgb("#ffffff", 220), 10)
        paint(image, star, rgb("#ffffff"))
    return finish(image)

def _ball_panels():
    p = new()
    d = ImageDraw.Draw(p)
    d.chord((300, 40, 470, 210), 200, 340, fill=rgb("#2f6fe0"))
    d.chord((300, 40, 470, 210), 20, 160, fill=rgb("#ffcc1f"))
    return p


def section_points():
    image = new()
    m = mask()
    ImageDraw.Draw(m).polygon(star_points(256, 256, 230, 0.42, 8), fill=255)
    glow(image, m, rgb("#ffb000", 220), 26)
    paint(image, m, radial(256, 256, 230, rgb("#ffffff"), rgb("#ff7a00")))
    return finish(image)


def section_gloves():
    return glove(rgb("#ffffff"), rgb("#b8bcc8"), rgb("#ff8a2b"), rgb("#a84a00"))
