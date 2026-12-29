"""The outfit of the owner of the server, which the shop does not sell. It is made for their own skin, a duck in a dark suit
with a red tie and sunglasses, and for the cape of mchosting (gear3d_cloaks.py): dark blue, gold and turquoise light. The
duck runs a hosting company: the name of the server runs around its crown, the stripes of its suit are circuits, on its
shoulders it carries servers with fans, and it signs with a golden M."""

import math
import random

import numpy as np
from PIL import Image, ImageDraw

from gear3d_beasts import orb
from gear3d_cloaks import FONT, blinks, coin, dashes
from gear3d_form import around, evenly, rope, skin, solid, squircle
from gear3d_kit import GRAINS, MATERIALS, Piece, T, along, mix, ramp, rgb, turned, unit
from gear3d_parts import glow_lines, hoop, outlined, veil


def _pinstripe(v, w, h, rnd, side):
    """Fine cloth with thin bright stripes along it."""
    y, x = np.mgrid[0:h, 0:w]
    v = v + 0.03 * np.where((x + y) % 2, 1, -1)
    return np.where((x - w // 2) % 5 == 2, 1.0, np.minimum(v, 0.74)) if side in "nsew" else v


GRAINS["pinstripe"] = _pinstripe
MATERIALS.update({
    "pinstripe": (("#0a0b18", "#15172c", "#212544", "#2f355c", "#434b7a", "#3484a4"), "pinstripe", 0.2, 0.3),
    "lapel": (("#07070f", "#0f1020", "#191b32", "#292d4c", "#454c78", "#98a4d8"), "silk", 0.16, 0.6),
    "redsilk": (("#5c0614", "#900c1c", "#c81c28", "#f03c3c", "#ff7468", "#ffd4c4"), "silk", 0.18, 0.6),
    "shirt": (("#8c94b4", "#bcc4da", "#e0e4f0", "#f6f8ff", "#ffffff", "#ffffff"), "cloth", 0.16, 0.5),
    "rack": (("#05080f", "#0c1420", "#162234", "#24364e", "#3c5876", "#8cb8d8"), "metal", 0.22, 0.9),
    "patent": (("#040408", "#0a0a12", "#14141e", "#242434", "#484866", "#c8d0f8"), "lacquer", 0.2, 0.8),
    "bossvelvet": (("#060e2c", "#0a1a4c", "#123078", "#1e4cac", "#3c7ce0", "#a4d0ff"), "cloth", 0.22, 0.4),
    "duckbill": (("#9c3408", "#cc4c0c", "#f06c14", "#ff8c28", "#ffb258", "#ffe4b0"), "lacquer", 0.2, 0.3),
    "duckred": (("#6c1010", "#982018", "#c43c28", "#e0583c", "#f48460", "#ffc8a8"), "plain", 0.2, 0.3),
    "duckhand": (("#a8640c", "#d88c18", "#ffb428", "#ffc84c", "#ffdc74", "#fff2b8"), "plain", 0.2, 0.4),
})
DARK = "#070814"
LIGHT = ("#046c84", "#10d0e0", "#a8ffff", "#ffffff")
PULSE = ("#0c4c64", "#18b4c8", "#90f4ff")
GILT = ("#8c4c04", "#ffb820", "#fff4b0")
FRAMES = 24
LETTERS = {**FONT, "P": ("xxx.", "x..x", "x..x", "xxx.", "x...", "x..."), "L": ("x..", "x..", "x..", "x..", "x..", "xxx"), ".": (".", ".", ".", ".", ".", "x"),
           "*": ("..x..", ".xxx.", "xxxxx", ".xxx.", "..x..", "....."), " ": ("...",) * 6}


# ---- pictures --------------------------------------------------------------------------------------------


def ticker(text, w, h=8, step=3):
    """A band of small lamps on which a text runs from right to left. The text and the gap after it have to fill the band a
    whole number of times, and move on by one such length in FRAMES pictures."""
    long = FRAMES * step
    assert w % long == 0
    line = np.zeros((h, long), bool)
    x0 = 1
    for c in text:
        for y, row in enumerate(LETTERS[c]):
            for x, dot in enumerate(row):
                line[1 + y, x0 + x] = dot == "x"
        x0 += len(LETTERS[c][0]) + 1
    assert x0 <= long, f"{x0} columns of {long}"
    y, x = np.mgrid[0:h, 0:w]
    out = []
    for i in range(FRAMES):
        on = line[y, (x + i * step) % long]
        image = np.where(on[..., None], rgb("#58f8ff"), np.where(((x + y) % 2 == 0)[..., None], rgb("#06222e"), rgb("#041019")))
        lit = np.pad(on, 1)
        near = lit[:-2, 1:-1] | lit[2:, 1:-1] | lit[1:-1, :-2] | lit[1:-1, 2:]
        image = np.where((near & ~on)[..., None], rgb("#0a4c5c"), image)  # the glow around the letters
        out.append(Image.fromarray(np.concatenate([image, np.full((h, w, 1), 255)], 2).astype(np.uint8), "RGBA"))
    return out


def lamps(w, h, seed, frames=12):
    """The front of a server in a rack: slots for the air, disks and small lamps that blink, a line of light over it."""
    rnd = random.Random(seed)
    base = Image.new("RGBA", (w, h), rgb("#0a1622") + (255,))
    for y in range(h):
        for x in range(w):
            if x in (0, w - 1) or y in (0, h - 1):
                base.putpixel((x, y), rgb("#3c6480" if x == 0 or y == 0 else "#14283a") + (255,))
            elif x > w * 0.55 and (x + y) % 2 == 0:
                base.putpixel((x, y), rgb("#02060c") + (255,))
            elif x <= w * 0.55 and x % 4 == 1:
                base.putpixel((x, y), rgb("#02060c") + (255,))
    dots = [(x, y, rnd.randrange(frames), rnd.randrange(3, frames - 2), rnd.choice(("#30f8f8", "#30f8f8", "#48ff78", "#ffc030")))
            for y in range(1, h - 1, 2) for x in range(2, round(w * 0.6), 2) if rnd.random() < 0.85]
    out = []
    for i in range(frames):
        image = base.copy()
        for x, y, q, long, c in dots:
            image.putpixel((x, y), rgb(c if (i - q) % frames < long else "#103440") + (255,))
        out.append(image)
    return out


def rotor(size, blades=7, frames=4, times=3):
    """A fan that turns, a ring of light around it: live frames of size x size pixels."""
    k = 4
    y, x = np.mgrid[0 : size * k, 0 : size * k]
    u, v = (x + 0.5) / (size * k) * 2 - 1, (y + 0.5) / (size * k) * 2 - 1
    r, a = np.hypot(u, v), np.arctan2(v, u) / (2 * math.pi)
    out = []
    for i in range(frames * times):
        part = (a * blades + 1.1 * r - i / frames) % 1
        blade = np.clip(1 - part / 0.66, 0, 1)
        colour = np.where((part < 0.66)[..., None], np.array(rgb("#16324c")) * (1 - blade[..., None]) + np.array(rgb("#6cc8e8")) * blade[..., None], rgb("#02060c"))
        glow = 0.55 + 0.45 * np.cos(2 * math.pi * (a * 2 - i / frames / times))
        ring = np.array(rgb("#0890a8")) * (1 - glow[..., None]) + np.array(rgb("#c8ffff")) * glow[..., None]
        colour = np.where((r > 0.84)[..., None], ring, np.where((r > 0.76)[..., None], rgb("#061420"), colour))
        colour = np.where((r < 0.24)[..., None], np.where((r < 0.12)[..., None], rgb("#fff0a0"), rgb("#e8a424")), colour)
        small = colour.reshape(size, k, size, k, 3).mean((1, 3))
        solid_ = (r <= 1).reshape(size, k, size, k).mean((1, 3)) > 0.5
        out.append(Image.fromarray(np.concatenate([small, solid_[..., None] * 255], 2).astype(np.uint8), "RGBA"))
    return out


def terminal(w, h, seed=5):
    """A small screen on which lines of a protocol move up, a curve in its lower part."""
    rnd = random.Random(seed)
    rows = FRAMES // 2
    text = [(rnd.randrange(2), [rnd.randrange(2, 6) for _ in range(rnd.randrange(2, 5))], rnd.choice(("#30f0f0", "#30f0f0", "#58ff88", "#ffc838"))) for _ in range(rows)]
    out = []
    for i in range(FRAMES):
        image = Image.new("RGBA", (w, h), rgb("#03141c") + (255,))
        for y in range(1, h - 1):
            line, gap = divmod((y + i) % FRAMES, 2)
            if not gap:
                x = 1 + text[line][0]
                for long in text[line][1]:
                    for q in range(x, min(w - 1, x + long)):
                        image.putpixel((q, y), rgb(text[line][2]) + (255,))
                    x += long + 1
        for x in range(w):
            for y in range(h):
                if x in (0, w - 1) or y in (0, h - 1):
                    image.putpixel((x, y), rgb("#0c5468") + (255,))
        out.append(image)
    return out


def gleam(w, h, frames=FRAMES):
    """Black glass; now and then a streak of turquoise light runs over it."""
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h))
        for y in range(h):
            for x in range(w):
                c = ramp(("#04040a", "#0a0c1a", "#10283c", "#1c5468"), (y / max(1, h - 1)) ** 1.5)
                k = x + y - (i * 2.6 - 8)
                if 0 <= k < 2.2 or 3.4 <= k < 4.4:
                    c = mix(c, "#a0ffff", 0.85 if k < 2.2 else 0.5)
                elif 1 <= x <= 2 and 1 <= y <= 2:
                    c = rgb("#4c5078")
                image.putpixel((x, y), tuple(int(q) for q in c) + (255,))
        out.append(image)
    return out


def power(size, frames=12):
    """The sign on the button that turns a computer on, its light swells and fades."""
    k = 4
    y, x = np.mgrid[0 : size * k, 0 : size * k]
    u, v = (x + 0.5) / (size * k) * 2 - 1, 1 - (y + 0.5) / (size * k) * 2
    r, a = np.hypot(u, v + 0.06), np.degrees(np.arctan2(u, v + 0.06))
    sign = (r > 0.5) & (r < 0.84) & (np.abs(a) > 38) | (np.abs(u) < 0.15) & (v > 0.06) & (v < 0.98)
    shape = sign.reshape(size, k, size, k).mean((1, 3))
    out = []
    for i in range(frames):
        light = 0.62 + 0.38 * math.cos(2 * math.pi * i / frames)
        colour = np.array(ramp(LIGHT, light * 0.9))
        out.append(Image.fromarray(np.concatenate([np.broadcast_to(colour, (size, size, 3)), np.where(shape > 0.42, 255, 0)[..., None]], 2).astype(np.uint8), "RGBA"))
    return out


def cut(corners, w, h, paint, rim=None, k=8):
    """A picture of w x h units with an outline of straight lines. corners in units from its lower left corner; paint(u, v): the
    colour at a place, both from 0 to 1, v downwards; rim: the colours of its edge, from above to below."""
    a, b = round(w * T), round(h * T)
    big = Image.new("L", (a * k, b * k), 0)
    ImageDraw.Draw(big).polygon([(x * T * k, (h - y) * T * k) for x, y in corners], fill=255)
    inside = np.asarray(big.resize((a, b), Image.BOX)) > 127
    around_ = np.pad(inside, 1)
    image = Image.new("RGBA", (a, b), (0, 0, 0, 0))
    for y, x in np.argwhere(inside):
        edge = not (around_[y, x + 1] and around_[y + 2, x + 1] and around_[y + 1, x] and around_[y + 1, x + 2])
        c = ramp(rim, y / b) if rim and edge else paint((x + 0.5) / a, (y + 0.5) / b)
        image.putpixel((int(x), int(y)), tuple(int(max(0, min(255, q))) for q in c) + (255,))
    return image


# ---- the crown -------------------------------------------------------------------------------------------


def spire(p, foot, out, wide, high, lean=0.12, mat="gold"):
    """A golden point of a crown with a ridge, widest a little over its foot."""
    foot, out = np.array(foot, float), unit(out)
    side = np.cross((0, 1, 0), out)
    rings = []
    for t, k, deep in ((0, 0.62, 0.5), (0.34, 1.0, 0.62), (1, 0.16, 0.14)):
        at = foot + np.array((0, high * t, 0)) + out * high * lean * t
        rings.append([at - side * wide / 2 * k, at + out * deep, at + side * wide / 2 * k, at - out * deep * 0.8])
    skin(p, mat, rings, span=(0.85, 0.5), tone=lambda r, i: (0.1, -0.1, 0.0, 0.0)[i])
    return foot + np.array((0, high, 0)) + out * high * lean


def small_server(p, at, m, size, seed):
    """A server not bigger than a fist, lights in front and behind."""
    p.picture(blinks(9, seed, 12), at, (size, size, size * 0.9), m, sides="ns", light=12)
    p.box("navy", at, (size * 1.02, size * 1.02, size * 0.88), m, edge=0.9, sides="ewud")


def glasses(p):
    """Sunglasses like the ones of the skin, but real ones: black glass with a gleam, golden hinges."""
    glass = gleam(15, 9)
    p.box("dark", (0, 4.62, -4.98), (9.7, 1.0, 0.8), edge=0.7)
    for s in (-1, 1):
        m = turned(-3, -s * 4, 0)
        at = np.array((s * 2.92, 3.86, -5.0))
        p.box("dark", at, (3.8, 2.3, 0.7), m, edge=0.5)
        p.picture(glass, at - m @ (0, 0.02, 0.42), (3.3, 1.95, 0.0), m, sides="n", light=8)
        p.box("dark", (s * 4.9, 4.62, -1.7), (0.55, 0.95, 6.4), edge=0.6)
        p.box("dark", (s * 4.9, 3.75, 1.2), (0.52, 1.5, 0.9), (-18, 0, 0), edge=0.5)
        p.box("gold", (s * 4.93, 4.62, -4.2), (0.66, 1.1, 1.0), edge=0.8)


def bill(p):
    """The bill of a duck, where the one of the skin is painted."""
    for y, z, size, turn in ((2.42, -5.0, (4.8, 1.4, 1.7), 4), (2.26, -6.3, (4.6, 1.05, 1.6), 9), (2.14, -7.4, (3.9, 0.72, 1.2), -7)):
        p.box("duckbill", (0, y, z), size, (turn, 0, 0), edge=0.35)
    for y, z, size, turn in ((1.42, -4.9, (4.3, 0.95, 1.5), 0), (1.36, -6.05, (3.7, 0.62, 1.6), -5)):
        p.box("duckred", (0, y, z), size, (turn, 0, 0), edge=0.4)
    p.box("duckred", (0.85, 3.08, -5.3), (0.5, 0.26, 0.85), (4, 14, 0), True, edge=0, tone=-0.34)


def owner_crown():
    """The name of the server runs around the crown in turquoise light; in front the coin of mchosting, golden points, a cap of
    dark velvet between them, small servers that circle around it. Under it the sunglasses and the bill of the duck."""
    p = Piece(801, DARK)
    ring = lambda y, r, n=16, k=5.0: around(y, r, k, n)  # noqa: E731
    # the band
    p.box("black", (0, 7.6, 0), (8.6, 2.2, 8.6), sides="")
    skin(p, "gold", [ring(8.9, 4.7), ring(6.4, 4.7)], span=(0.4, 0.4))
    path = evenly(ring(6.62, 5.12, 64)[::-1], 24)
    veil(p, [*path, path[0]], ticker("MCHOSTING.PL *", 144), 2.0, light=15, sides="s")
    rope(p, "gold", ring(6.42, 5.1), 0.75, 0.6, (0, 1, 0), True, edge=0.9)
    rope(p, "gold", ring(8.85, 5.15), 0.85, 0.65, (0, 1, 0), True, edge=0.9)
    # the cap
    skin(p, "bossvelvet", [ring(8.7, 4.6), ring(10.3, 4.95, k=3.4), ring(11.7, 4.2, k=2.8), ring(12.5, 2.4, k=2.2)], lids="z", span=(0.95, 0.45))
    solid(p, (0, 10.4, 0), (6.4, 3.2, 6.4))
    # its points
    for i in range(16):
        g = 22.5 * i
        x, z = squircle(g, 5.12, 5.0)
        out = unit((math.sin(math.radians(g)), 0, -math.cos(math.radians(g))))
        if i == 0:
            continue
        if i % 4 == 0:
            tip = spire(p, (x, 9.0, z), out, 2.9, 5.0)
            p.gem((x, 10.7, z) + out * 0.62, 1.7, along((0, 1, 0), -out), "neon", deep=0.7, light=15)
        elif i % 2 == 0:
            tip = spire(p, (x, 9.0, z), out, 2.4, 4.1)
            p.gem((x, 10.4, z) + out * 0.5, 1.3, along((0, 1, 0), -out), "ruby", deep=0.7, light=12)
        else:
            tip = spire(p, (x, 9.0, z), out, 1.5, 2.3, 0.05)
        if i % 2 == 0:
            p.box("neon", tip + (0, 0.35, 0), (0.8,) * 3, (45, 0, 45), light=15, edge=0.2)
    for g in (45, 135):  # two arches over the cap
        way = np.array((math.sin(math.radians(g)), 0, -math.cos(math.radians(g))))
        arch = [way * 5.4 * math.cos(t) + (0, 10.2 + 3.5 * math.sin(t) ** 0.75, 0) for t in np.linspace(0.15, math.pi - 0.15, 9)]
        rope(p, "gold", arch, 0.85, 0.6, np.cross(way, (0, 1, 0)), edge=0.8)
    p.round("gold", (0, 13.9, 0), 1.1, 0.7)
    orb(p, "neon", (0, 15.0, 0), (0.95, 0.95, 0.95), 8, 4, 2.0, light=15)
    # the coin in its ring of light
    middle, m = np.array((0, 11.0, -5.9)), turned(-8, 0, 0)
    coin(p, middle, 2.55, m, 1.0)
    hoop(p, middle + (0, 0, 0.1), 3.05, m @ turned(90, 0, 0), None, 0.6, 0.35, 16, dashes(LIGHT, 64, 3, 4, 12), 15)
    # servers that circle around it
    q, middle = turned(21, 0, -6), np.array((0, 11.8, 0.4))
    hoop(p, middle, 8.3, q, None, 0.6, 0.42, 24, dashes(LIGHT, 144, 3, 6, 12), 15)
    for i, g in enumerate((55, 145, 215, 305)):
        out = q @ np.array((math.sin(math.radians(g)), 0, -math.cos(math.radians(g))))
        small_server(p, middle + out * 8.3, along((0, 1, 0), -out * (1, 0, 1)), 2.1, 31 + i)
    glasses(p)
    bill(p)
    return p


# ---- the suit --------------------------------------------------------------------------------------------


def rack(p, at, size, m, seed, end=True):
    """A server of a rack on both shoulders: a metal case, its front with blinking lamps before and behind, a golden end."""
    at = np.array(at, float)
    w, h, d = size
    p.box("rack", at, size, m, True, edge=0.9)
    front = lamps(max(6, round((w - 0.9) * T)), max(5, round((h - 0.4) * T)), seed)
    for s in (-1, 1):
        p.picture(front, at + m @ (-0.25, 0, s * (d / 2 + 0.04)), (w - 0.9, h - 0.4, 0.0), m, True, "n" if s < 0 else "s", 13)
    if end:
        p.box("gold", at + m @ (w / 2 - 0.1, 0, 0), (0.45, h + 0.25, d + 0.4), m, True, edge=0.9)


def lapel():
    """The right lapel with its pointed end, dark silk with a golden edge; x counts from the middle of the chest outwards."""
    corners = ((0.0, 0.0), (1.95, 7.3), (2.9, 7.7), (3.75, 5.8), (3.1, 5.2), (4.95, 5.95), (4.1, 3.4), (0.55, 0.0))

    def paint(u, v):
        shine = 0.5 + 0.34 * math.exp(-(((u * 1.0 + v * 0.55 - 0.62) / 0.13) ** 2)) - 0.18 * v
        return ramp(("#0b0c1a", "#171a30", "#2a2f52", "#4a5284", "#98a4d8"), shine)

    return cut(corners, 5.0, 7.75, paint, GILT[::-1])


def shirt_front():
    """One half of the shirt that shows between the lapels, with fine pleats."""

    def paint(u, v):
        pleat = 0.86 if round(u * 13) % 3 == 0 else 1.0
        return [q * pleat * (1.0 - 0.12 * v) for q in rgb("#f4f6ff")]

    return cut(((0, 0), (0, 7.3), (3.0, 7.3), (1.0, 0)), 3.0, 7.3, paint)


def necktie():
    """A red tie with stripes, its tip up: 2.5 units wide, 7.6 long."""
    w, h = 10, 31
    image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y in range(h):
        half = min(1.0, (y + 1) / 6) * 5 if y < 6 else 5 - 2.4 * ((y - 6) / (h - 6)) ** 0.9
        for x in range(w):
            u = x + 0.5 - w / 2
            if abs(u) > half:
                continue
            c = ramp(("#7c0c1c", "#b81824", "#e8343a", "#ff6c60"), 0.62 - 0.05 * u - 0.008 * y)
            if (x + y) % 9 in (0, 1, 2):
                c = mix(c, "#5c0616", 0.6 if (x + y) % 9 else 0.35)
            if abs(u) > half - 1 and u > 0:
                c = mix(c, "#48040f", 0.4)
            image.putpixel((x, y), tuple(int(q) for q in c) + (255,))
    return image


def owner_armour():
    """A suit with stripes of light: lapels of silk with golden edges, a white shirt and a red tie, a server rack with a fan
    on each shoulder, a cable that hangs from one to the chest, the coin of mchosting on the belt, tails with golden edges."""
    p = Piece(811, DARK)
    # the jacket: two halves that meet in the middle of the chest
    p.box("pinstripe", (0, 18.0, -2.55), (8.6, 11.6, 1.0))
    m = turned(8, -13, 0)
    chest = np.array((2.35, 20.4, -3.15))
    on = lambda x, y, off=0.0: chest + m @ np.array((x - 2.35, y - 20.4, -0.65 - off))  # noqa: E731
    p.box("pinstripe", chest, (4.8, 7.4, 1.3), m, True)
    low = turned(-7, -11, 0)
    p.box("pinstripe", (2.25, 14.9, -3.45), (4.6, 4.4, 1.2), low, True)
    outlined(p, shirt_front(), on(1.5, 20.45, 0.12), 3.0, m, 0.24, True, step=2)
    outlined(p, lapel(), on(2.5, 20.65, 0.5), 5.0, m, 0.5, True, step=2)
    p.box("shirt", (1.3, 24.05, -3.95), (2.5, 1.35, 0.55), (16, -22, -26), True)
    # the tie
    p.slice(necktie(), (0, 23.0, -4.7), (0, -1, -0.17), (0, 0, -1), 0.6, thin=0, light=4)
    p.box("redsilk", (0, 23.2, -4.7), (1.75, 1.35, 1.0), (8, 0, 0), edge=0.8, light=4)
    p.box("gold", (0, 19.2, -5.55), (3.0, 0.55, 0.5), (4, 0, 0), edge=0.9)
    p.gem((0, 19.2, -5.7), 1.15, (4, 0, 0), "neon", light=15)
    # buttons, and light that runs along the seams
    for y, z in ((16.0, -4.55), (13.9, -4.35)):
        p.round("gold", (1.75, y, z), 0.62, 0.45, low @ turned(90, 0, 0), True, tone=0.2)
    lines = glow_lines(16, 26, [[(3, 25), (3, 15), (8, 10), (8, 0)], [(9, 25), (9, 17), (13, 13), (13, 4)]], PULSE, FRAMES)
    p.picture(lines, on(3.5, 18.6, 0.03), (2.6, 4.2, 0.0), m, True, "n", 15)
    p.picture(lines, (3.35, 14.6, -3.95), (2.6, 4.2, 0.0), low, True, "n", 15)
    # the collar
    p.box("lapel", (4.75, 24.75, 0.2), (0.9, 1.9, 6.0), (0, 0, -22), True, rim=("gold", "u", 1))
    p.box("lapel", (0, 24.5, 2.5), (8.6, 1.8, 0.8), (-12, 0, 0), rim=("gold", "u", 1))
    # shoulders
    arms = len(p.boxes)
    for x, y, size, z, seed in ((6.7, 25.1, (4.8, 1.9, 7.0), -18, 3), (8.3, 23.2, (4.4, 1.8, 7.7), -38, 5), (9.2, 21.0, (3.8, 1.6, 7.3), -58, 7)):
        rack(p, (x, y, 0), size, turned(0, 0, z), seed, z != -18)
    for x, y, z in ((6.9, 23.9, -28), (8.5, 21.9, -48)):  # light between them
        p.box("neon", (x, y, 0), (4.4, 0.4, 7.1), (0, 0, z), True, light=15, edge=0.2)
    way = unit((0.66, 0.75, 0))
    fan = np.array((8.95, 25.6, 0))
    k = along((-0.75, 0.66, 0), -way)
    p.round("rack", fan - way * 0.35, 2.95, 1.0, k @ turned(90, 0, 0), True)
    p.picture(rotor(22), fan + way * 0.22, (5.5, 5.5, 0.0), k, True, "n", 14)
    hoop(p, fan + way * 0.2, 2.8, k @ turned(90, 0, 0), "gold", 0.5, 0.6, 14, pair=True)
    p.shoulders(arms)
    # the cable from the servers on the right shoulder to the chest, and a golden cord under it
    for mat, a, b, sag in (("neon", (6.2, 24.9, -3.7), (3.6, 17.5, -4.9), 0.6), ("gold", (7.0, 24.4, -3.7), (3.3, 16.7, -4.9), 1.5)):
        line = p.path((a, (6.6, 24.6, -6.6), (6.4, 18.0 - sag, -5.6), (4.6, 16.6 - sag, -5.9), b), 10)
        rope(p, mat, line, 0.5, 0.5, (0, 0, 1), light=15 if mat == "neon" else 0, edge=0.5)
    p.box("rack", (3.4, 17.1, -4.6), (1.9, 2.4, 0.8), low, edge=0.9)
    p.box("gold", (3.45, 17.1, -5.0), (1.1, 1.7, 0.8), low, edge=0.9)
    p.box("neon", (3.45, 16.2, -5.0), (0.6, 0.3, 0.9), low, light=15, edge=0.2)
    # the belt with the coin
    p.box("patent", (0, 12.6, 0), (9.6, 1.7, 6.3))
    for y in (13.45, 11.75):
        p.box("gold", (0, y, 0), (9.9, 0.45, 6.6), edge=0.9)
    coin(p, (0, 12.6, -4.0), 1.95, turned(0, 0, 0), 0.9)
    hoop(p, (0, 12.6, -3.9), 2.35, turned(90, 0, 0), None, 0.5, 0.3, 14, dashes(LIGHT, 56, 2, 4, 12), 15)
    # the tails of the jacket
    p.box("pinstripe", (3.1, 9.7, -3.45), (3.6, 4.4, 0.8), (-8, -8, 6), True, rim=("gold", "udew", 1))
    p.box("pinstripe", (5.25, 9.5, 0), (0.9, 5.0, 5.8), (0, 0, 11), True, rim=("gold", "udew", 1))
    p.box("pinstripe", (2.35, 8.6, 3.5), (4.3, 6.6, 0.8), (8, 5, 3), True, rim=("gold", "udew", 1))
    # the back lies flat, so that a cape and wings fit over it
    p.box("pinstripe", (0, 18.3, 2.35), (8.3, 10.6, 0.7))
    p.box("navy", (0, 18.9, 2.62), (7.4, 7.6, 0.6), rim=("gold", "udew", 1))
    p.picture(power(21), (0, 18.9, 2.95), (5.2, 5.2, 0.0), (0, 180, 0), sides="n", light=15)
    return p


# ---- hands and feet --------------------------------------------------------------------------------------


def owner_gauntlet():
    """The end of a sleeve with golden buttons, a white cuff, a small computer on the arm on whose screen a protocol runs, a black
    glove without fingertips, golden knuckles and a ring with an M."""
    p = Piece(821, DARK)
    p.box("pinstripe", (1.3, -5.2, 0), (5.9, 4.2, 6.5))
    p.box("lapel", (1.3, -7.0, 0), (6.1, 0.9, 6.7), rim=("gold", "ud", 1))
    p.box("shirt", (1.27, -8.0, 0), (5.7, 1.3, 6.3), edge=0.6)
    # the computer
    q = turned(0, 0, 2)
    p.box("rack", (4.75, -5.3, 0), (1.2, 4.0, 5.4), q, edge=0.9)
    p.picture(terminal(18, 11), (5.42, -5.05, 0), (4.4, 2.7, 0.0), along((0, 1, 0), (1, 0.03, 0)), sides="s", light=15)
    for y in (-3.4, -7.2):
        p.box("gold", (4.8, y, 0), (1.35, 0.45, 5.8), q, edge=0.9)
    for z in (-2.8, 2.8):
        p.box("gold", (4.8, -5.3, z), (1.35, 4.0, 0.45), q, edge=0.9)
    for z, mat in ((-1.6, "neon"), (-0.5, "neon"), (0.6, "ruby"), (1.7, "gold")):
        p.box(mat, (5.45, -6.8, z), (0.3, 0.42, 0.7), q, light=14 if mat != "gold" else 0, edge=0.3)
    # the cuff link and the buttons
    p.gem((4.3, -8.0, 0.0), 1.5, (0, -90, 0), "neon", light=15)
    for s in (-1, 1):
        for y in (-4.2, -5.4):
            p.round("gold", (2.6, y, s * 3.35), 0.5, 0.4, (90, 0, 0), tone=0.2)
        light = glow_lines(10, 14, [[(2, 0), (2, 5), (6, 9), (6, 13)]], PULSE, FRAMES)
        p.picture(light, (0.7, -5.0, s * 3.3), (2.4, 3.6, 0.0), sides="n" if s < 0 else "s", light=15)
    # the hand
    p.box("patent", (1.25, -9.9, 0), (5.4, 2.6, 6.1))
    p.box("gold", (1.25, -9.0, 0), (5.6, 0.45, 6.3), edge=0.9)
    p.box("duckhand", (1.5, -11.8, 0), (4.0, 1.6, 5.2), edge=0.5)
    for i, z in enumerate((-2.2, -0.73, 0.73, 2.2)):
        p.box("patent", (3.95, -10.9, z), (0.9, 1.3, 1.3), (0, 0, 8), edge=0.9)
        p.box("neon", (4.35, -10.6, z), (0.4, 0.62, 0.62), (45, 0, 8), light=15, edge=0.2)
        p.box("duckhand", (3.7, -12.1, z), (1.1, 1.7, 1.15), (0, 0, -10), edge=0.6)
    p.box("gold", (3.85, -12.0, -0.73), (1.4, 0.6, 1.45), (0, 0, -10), edge=0.9)
    p.round("gold", (4.6, -12.0, -0.73), 0.95, 0.45, (0, 0, 80))
    p.box("neon", (4.85, -12.0, -0.73), (0.3, 0.8, 0.8), (45, 0, -10), light=15, edge=0.3)
    p.box("duckhand", (0.4, -11.4, -3.3), (1.3, 1.9, 1.1), (12, 0, 0), edge=0.5)
    p.box("patent", (0.4, -10.3, -3.3), (1.6, 0.9, 1.4), (12, 0, 0), edge=0.9)
    return p


def owner_boot():
    """A polished black shoe with a golden toe and light under its sole, a white spat with golden buttons over it, the leg of
    the trousers with a shin guard of dark blue enamel."""
    p = Piece(831, DARK)
    ring = lambda y, r, n=12, long=1.12, z=0.0: around(y, r, 4.2, n, (0.6, z), 1.0, long)  # noqa: E731
    for z, wide, long in ((0.6, 5.3, 5.6), (-3.4, 4.7, 3.8)):
        p.box("patent", (0.65, 0.35, z), (wide, 0.7, long))
        p.box("neon", (0.65, 0.95, z), (wide + 0.12, 0.5, long + 0.12), light=15, edge=0.2)
    p.box("patent", (0.65, 2.15, 0.5), (5.3, 2.0, 5.9))
    p.box("patent", (0.65, 1.95, -3.1), (5.0, 1.6, 2.2), (-6, 0, 0))
    p.box("gold", (0.65, 1.85, -4.35), (4.8, 1.4, 1.5), (-9, 0, 0), edge=0.8)
    p.box("gold", (0.65, 1.62, -5.25), (3.9, 0.95, 0.8), (-14, 0, 0), edge=0.8)
    p.box("gold", (0.65, 2.65, -3.65), (5.1, 0.35, 0.45), (-6, 0, 0), edge=0.9)
    # the spat
    skin(p, "shirt", [ring(2.7, 3.02, z=-0.2, long=1.2), ring(4.2, 2.86), ring(5.6, 2.8)], span=(0.8, 0.5))
    p.box("shirt", (0.65, 3.3, -3.0), (4.6, 0.8, 2.4), (-26, 0, 0), edge=0.5)
    for y in (3.3, 4.2, 5.1):
        p.box("gold", (3.55, y, -1.2), (0.35, 0.55, 0.55), (45, 0, 0), edge=0.6)
    # the leg
    skin(p, "pinstripe", [ring(5.5, 2.95), ring(8.0, 2.9), ring(10.4, 3.0)], span=(0.72, 0.45))
    p.box("black", (0.6, 7.2, 0), (4.8, 6.0, 5.4), sides="")
    rope(p, "gold", ring(5.7, 3.05), 0.6, 0.5, (0, 1, 0), True, edge=0.9)
    p.box("navy", (0.7, 8.0, -3.35), (3.4, 4.2, 0.8), (-3, 0, 0), rim=("gold", "udew", 1))
    p.round("gold", (0.7, 8.7, -3.75), 1.3, 0.5, (87, 0, 0))
    p.round("navy", (0.7, 8.7, -3.95), 1.02, 0.4, (87, 0, 0))
    p.picture(power(9), (0.7, 8.7, -4.2), (1.8, 1.8, 0.0), (-3, 0, 0), sides="n", light=15)
    light = glow_lines(12, 16, [[(5, 15), (5, 9), (2, 6), (2, 0)], [(6, 15), (6, 9), (9, 6), (9, 0)]], PULSE, FRAMES)
    p.picture(light, (0.7, 7.3, -3.8), (2.4, 3.2, 0.0), (-3, 0, 0), sides="n", light=15)
    # lamps at the outer side and at the heel
    p.box("rack", (3.6, 8.0, 0.2), (0.7, 3.6, 3.4), edge=0.9)
    k = along((0, 1, 0), (-1, 0, 0))
    p.picture(lamps(12, 13, 11), (4.0, 8.0, 0.2), (3.0, 3.2, 0.0), k, sides="n", light=13)
    p.box("gold", (0.65, 2.2, 3.7), (3.6, 1.9, 0.7), edge=0.9)
    p.gem((0.65, 2.3, 4.1), 1.4, (0, 180, 0), "neon", light=15)
    rope(p, "gold", ring(10.4, 3.1), 0.65, 0.55, (0, 1, 0), True, edge=0.9)
    return p


def owner_coat(coat):
    """Under the plates: the sleeves and the trousers of the suit."""
    top, low = coat(5), coat(6)
    top.sleeve("pinstripe", 7, "lapel", tone=0.04)
    low.all("chest", 0, 12, "pinstripe").all("leg", 0, 12, "pinstripe", tone=0.03)
    low.put("leg", "outer", 1.5, 0, 1, 12, "gold", edge=0.4)
    return top, low


PIECES = {
    "glowa_korona_wlasciciela": (owner_crown, "head"),
    "zbroja_wlasciciela": (owner_armour, "body"),
    "rekawice_wlasciciela": (owner_gauntlet, "arm"),
    "buty_wlasciciela": (owner_boot, "leg"),
}
COATS = {"zbroja_wlasciciela": owner_coat}
