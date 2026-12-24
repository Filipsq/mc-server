"""Capes that belong to no set, part one: a hero, lava, a vampire, a snowman, a king, the night sky, the End, a rainbow
(tools: gear3d_form.py, gear3d_beasts.py; the cloth in folds: gear3d_parts.drape)."""

import math

import numpy as np
from PIL import Image

import wings3d_kit
from gear3d_beasts import ear, orb
from gear3d_form import plate, rope, skin, solid, squircle, tube
from gear3d_kit import GRAINS, MATERIALS, Piece, along, mix, ramp, rgb, turned, unit
from gear3d_parts import CAPE_JOINTS, drape, glow_lines, outlined, plume, shard, star, veil, wing

DARK = "#0c0814"


def _molten(v, w, h, rnd, side):
    """Glowing rock with a thin dark crust."""
    y, x = np.mgrid[0:h, 0:w]
    k = np.sin(x * 0.9 + rnd.uniform(0, 6)) + np.sin(y * 0.8 + x * 0.35 + rnd.uniform(0, 6)) + np.sin((x + y) * 0.55 + rnd.uniform(0, 6))
    return np.where(k > 1.1, 0.12, 0.62 + 0.13 * k)


GRAINS["molten"] = _molten
MATERIALS.update({
    "blood": (("#30020a", "#5c0814", "#940f20", "#cc1c30", "#f0485a", "#ffb0b0"), "cloth", 0.2, 0.4),
    "basalt": (("#0c0a10", "#1a161e", "#2c2630", "#443a46", "#665862", "#94828c"), "stone", 0.26, 0.9),
    "magma": (("#7c1404", "#d83c08", "#ff7c10", "#ffb428", "#ffe87c", "#ffffff"), "molten", 0.1, 0.1),
    "snowball": (("#90a8d8", "#bccdf0", "#e0eafc", "#f6faff", "#ffffff", "#ffffff"), "plain", 0.2, 0.2),
    "fir": (("#0c3820", "#14582c", "#20803c", "#38a850", "#78d880", "#e8ffe8"), "leafy", 0.24, 0.3),
    "ermine": (("#a8a0b4", "#ccc6d6", "#e8e4ee", "#faf8fc", "#ffffff", "#ffffff"), "fur", 0.16, 0.3),
    "royal": (("#1c0838", "#341060", "#541c94", "#7a34c8", "#a868f0", "#e0c0ff"), "cloth", 0.22, 0.5),
    "azurite": (("#081c5c", "#0c3498", "#1c5cd8", "#4c94ff", "#90ccff", "#f0fcff"), "cut", 0.2, 0.3),
    "ender": (("#04241c", "#08483c", "#0c7c64", "#1cb48c", "#64f0c0", "#e8fff4"), "plain", 0.24, 0.3),
    "purpur": (("#3c2048", "#644074", "#8c60a0", "#b488c4", "#d8b4e4", "#f8e8ff"), "stone", 0.2, 0.6),
    "night": (("#04040c", "#0a0a18", "#141428", "#22223e", "#383860", "#6c6ca8"), "cloth", 0.2, 0.4),
    "chorus": (("#2c1438", "#482458", "#6c3c80", "#9058a4", "#b884cc", "#e8c4f8"), "plain", 0.24, 0.4),
})


def facing(out, roll=0.0):
    """A turn for something that looks along -z, so that it looks to `out`."""
    z = -unit(out)
    y = unit(np.array((0, 1.0, 0)) - z * z[1])
    return np.stack([np.cross(y, z), y, z], 1) @ turned(0, 0, roll)


def cloth(rnd, tones, trim=("#fff0a0", "#f0b430", "#a86410"), pattern=None, edge=1, hem=None, w=60, h=80, noise=0.08):
    """The picture of a cape's cloth. tones: from its upper to its lower edge; trim: the threads of its border, None for no
    border; pattern(x, y, u, t): a colour that lies over the cloth, or None; u from -1 to 1 across, t from 0 to 1 down."""
    image = Image.new("RGBA", (w, h))
    grain = {(x // 2, y // 3): rnd.uniform(-1, 1) for x in range(w) for y in range(h)}
    for y in range(h):
        t = y / (h - 1)
        for x in range(w):
            g = grain[x // 2, y // 3]
            c, f = ramp(tones, t), 1 + noise * g
            d = min(x, w - 1 - x)
            if trim and (d in range(edge, edge + 2) or d == edge + 4 and y % 6 < 3 or h - 4 <= y < h - 2):
                c, f = ramp(trim, 0.2 + 0.45 * t + 0.2 * g + 0.15 * (d == edge + 1)), 1
            elif trim and (d < edge or d == edge + 2):
                c, f = mix(tones[-1], "#000000", 0.4), 1
            elif pattern:
                over = pattern(x, y, (x - (w - 1) / 2) / (w / 2), t)
                if over is not None:
                    c = over
            image.putpixel((x, y), tuple(int(max(0, min(255, v * f))) for v in rgb(c) if True) + (255,) if isinstance(c, str) else tuple(int(max(0, min(255, v * f))) for v in c[:3]) + (255,))
    return image


def yoke(p, mat, chain="gold", stone="ruby", size=1.0, middle=None, clasps=True):
    """What holds a cape at the shoulders: a roll of cloth, a chain and two clasps with stones."""
    line = p.path(((-5.4, 0.1, 0.6), (-2.6, -1.3, 1.9), (2.6, -1.3, 1.9), (5.4, 0.1, 0.6)), 8)
    tube(p, mat, line, [(1.0 * size, 0.85 * size)] * 9, 8, (0, 0, 1))
    if chain:
        links = p.path(((-4.8, -0.7, 1.9), (-2.0, -3.0, 2.6), (2.0, -3.0, 2.6), (4.8, -0.7, 1.9)), 12)
        for i, (a, b) in enumerate(zip(links, links[1:])):
            p.box(chain, (a + b) / 2, (0.75 if i % 2 else 0.4, float(np.linalg.norm(b - a)) + 0.12, 0.4 if i % 2 else 0.75), along(b - a, (0, 0, 1)), edge=0.8)
    if clasps:
        p.round(chain or "gold", (4.9, 0.2, 1.6), 1.85, 0.9, (90, 0, 0), True)
        p.gem((4.9, 0.2, 2.2), 2.1, (0, 180, 0), stone, chain or "gold", pair=True, light=12)
    if middle:
        p.gem((0, -2.4, 2.9), 2.0, (0, 180, 0), middle, chain or "gold", light=13)


def begin(seed, picture, shadow=DARK, light=0):
    """A cape with its cloth: the piece, place(u, v, off) and on(x, y, off), which gives a place only."""
    p = Piece(seed, shadow)
    place, at = drape(p, picture)
    if light:
        for box in p.boxes:
            box.light = light
    return p, place, at, lambda x, y, off=0.0: at(x, y, off)[0]


def glitter(p, spots, colour, size=1.8, core="#ffffff"):
    light = wings3d_kit.sparkle(core, colour)
    for i, spot in enumerate(spots):
        p.picture(light[i * 3 % 8 :] + light[: i * 3 % 8], spot, (size, size, 0.0), sides="ns", light=15)


def tassels(p, place, mats, n=9, long=1.6, cap="gold", v=0.975):
    """Tassels under the hem."""
    for i in range(n):
        spot, _ = place(0.04 + 0.92 * i / (n - 1), v, 0.2)
        size = long * (1.25 if i % 2 else 1.0)
        p.box(cap, spot + (0, -0.35, 0.05), (0.95, 0.6, 0.95), edge=0.8)
        p.box(mats[i % len(mats)], spot + (0, -0.6 - size / 2, 0.05), (0.75, size, 0.75), edge=0.5)
        p.box(mats[i % len(mats)], spot + (0, -0.5 - size, 0.05), (0.95, 0.5, 0.95), (0, 45, 0), edge=0.3)


# ---- a hero ----------------------------------------------------------------------------------------------


def shield(p, at, size, m, field, rim="gold"):
    """A knight's shield that bends to the front. Returns the place in the middle of its front."""
    at = np.array(at, float)
    line = [(0, 1.02), (0.5, 0.96), (0.98, 1.08), (1.0, 0.45), (0.93, -0.1), (0.72, -0.62), (0.36, -1.02), (0, -1.28)]
    line += [(-x, y) for x, y in line[-2:0:-1]]

    def ring(k, z):
        return [at + m @ np.array((x * size * k, y * size * k, z - 0.35 * size * (1 - (x * k) ** 2) * 0.6)) for x, y in line[::-1]]

    skin(p, rim, [ring(1.0, 0.35 * size), ring(1.04, 0.12 * size), ring(0.9, -0.05 * size)], span=(0.8, 0.6))
    skin(p, field, [ring(0.9, 0.02 * size), ring(0.5, -0.02 * size)], lids="z", span=(0.6, 0.72))
    solid(p, at, (size * 1.5, size * 1.5, 0.3), m)
    return at + m @ np.array((0, 0.05, -0.32 * size))


def hero_cape():
    """A hero's cape: red cloth with golden thread, a winged shield with a star, a banner under it, tassels at the hem."""

    def damask(x, y, u, t):
        k = (abs((x + 6) % 12 - 6) + abs((y + 8) % 16 - 8) * 0.75) % 9
        return ramp(("#a01424", "#d02438", "#8c1020"), t) if 3 < k < 4.4 else None

    rnd = Piece(501).rnd
    p, place, at, on = begin(503, cloth(rnd, ("#c01c30", "#a81426", "#8c0e20", "#6c0a18"), pattern=damask))
    middle, out = at(0, 8.2, 1.3)
    m = facing(out)
    for i, (way, long) in enumerate((((0.9, 1.0), 6.6), ((1.1, 0.6), 6.4), ((1.15, 0.22), 5.6), ((1.1, -0.15), 4.6), ((0.95, -0.5), 3.6))):
        for s in (-1, 1):
            tones = ("#d8b878", "#fff4d8", "#ffffff") if i % 2 == 0 else ("#c88820", "#ffd050", "#fff0b0")
            p.slice(plume(rnd, long, 2.1, tones, "#6c4818", "#ffffff", 2, slits=0, blunt=1.5, skew=0.35, power=1.35), middle + m @ (s * 2.2, 0.9 - 0.75 * i, 0.5 - 0.12 * i), m @ (s * way[0], way[1], -0.12), out, 0.45, curve=-s * 16, lift=8)
    front = shield(p, middle, 3.5, m, "azurite")
    outlined(p, star(23), front + out * 0.3, 5.0, m, 0.9, light=8)
    p.gem(front + out * 0.85, 1.7, m, "ruby", light=14)
    # the banner
    strip = [(-5.0, 14.3), (-3.6, 15.0), (-1.8, 15.5), (0, 15.7), (1.8, 15.5), (3.6, 15.0), (5.0, 14.3)]
    for (x0, y0), (x1, y1) in zip(strip, strip[1:]):
        a, b = on(x0, y0, 1.5), on(x1, y1, 1.5)
        p.box("gold", (a + b) / 2, (2.3, float(np.linalg.norm(b - a)) + 0.12, 0.35), along(b - a, out), edge=0.6)
        p.box("blood", (a + b) / 2 + out * 0.1, (1.5, float(np.linalg.norm(b - a)) + 0.12, 0.35), along(b - a, out), edge=0.2)
    for s in (-1, 1):
        a = on(s * 5.0, 14.6, 1.0)
        for dy in (-0.8, 0.8):
            p.box("gold", a + (s * 0.9, dy - 0.7, -0.1), (2.2, 1.1, 0.35), (0, 0, s * 24), edge=0.6)
        p.gem(on(s * 5.0, 14.3, 1.9), 1.5, m, "ruby", light=10)
    for i, x in enumerate((-2.4, -1.2, 0, 1.2, 2.4)):
        p.box("gold", on(x, 15.65 - 0.06 * x * x, 1.85), (0.6, 0.6, 0.35), m @ turned(0, 0, 45), edge=0.8, light=6)
    tassels(p, place, ("gold", "blood"), 9, 1.7)
    yoke(p, "blood", "gold", "azurite", middle="ruby")
    glitter(p, (on(3.4, 4.6, 2.4), on(-4.6, 10.6, 2.0), on(4.8, 17.0, 1.4)), "#ffd84a")
    return p


# ---- lava ------------------------------------------------------------------------------------------------


def fire(rnd, w, h, frames=16, tones=("#fff0a8", "#ffd048", "#ffa41c", "#ff6c0c", "#d42c04")):
    """Flames that lick up from a line, live frames that close to a loop; they repeat across their width."""
    waves = [(rnd.choice((1, 2, 3, 4, 5, 6)), rnd.choice((-2, -1, 1, 2)), rnd.uniform(0, 6.3), rnd.uniform(0.5, 1)) for _ in range(7)]
    out = []
    for i in range(frames):
        k = i / frames
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        for x in range(w):
            u = x / w * 2 * math.pi
            top = 0.52 + 0.17 * sum(a * math.sin(f * u + 2 * math.pi * v * k + q) for f, v, q, a in waves) / 1.6
            top = max(0.16, min(1, top + 0.12 * math.sin(9 * u + 4 * math.pi * k)))
            for y in range(h):
                t = (h - 1 - y + 0.5) / h
                if t < top:
                    r = t / top
                    lick = 0.1 * math.sin(6 * u + t * 9 - 2 * math.pi * 2 * k)
                    image.putpixel((x, y), tuple(int(q) for q in ramp(tones, max(0, min(1, r * 1.05 + lick)))) + (255,))
        out.append(image)
    return out


def cells(rnd, spots, outline, gap):
    """What belongs to each of the spots of a plane, the cells of a net with gaps between them: lists of corners. outline:
    the corners of the whole, with the clock."""

    def cut(polygon, a, b, c):
        """The part of a polygon where a * x + b * y <= c."""
        out = []
        for p, q in zip(polygon, polygon[1:] + polygon[:1]):
            u, v = a * p[0] + b * p[1] - c, a * q[0] + b * q[1] - c
            if u <= 0:
                out.append(p)
            if u * v < 0:
                t = u / (u - v)
                out.append((p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t))
        return out

    for x, y in spots:
        polygon = list(outline)
        for u, v in spots:
            d = math.hypot(u - x, v - y)
            if d > 0:
                a, b = (u - x) / d, (v - y) / d
                polygon = cut(polygon, a, b, a * x + b * y + d / 2 - gap / 2)
        # two corners that lie on each other are one
        polygon = [q for i, q in enumerate(polygon) if math.dist(q, polygon[i - 1]) > 0.3]
        if len(polygon) > 2:
            yield (x, y), polygon


def lava_cape():
    """A cape of cooling lava: slabs of basalt float on glowing rock, a heart of magma beats between claws of stone, fire
    climbs up from the hem."""

    def flow(x, y, u, t):
        k = math.sin(x * 0.42 + 2 * math.sin(y * 0.13)) + math.sin(y * 0.31 + x * 0.12) + math.sin((x - y) * 0.2)
        return ramp(("#d83408", "#ff7010", "#ffa828", "#ffe88c"), 0.5 + 0.2 * k)

    rnd = Piece(509).rnd
    p, place, at, on = begin(511, cloth(rnd, ("#ff8010", "#ff9c18", "#ffb830"), None, flow), "#4c1000", 15)
    heart, out = at(0, 8.4, 1.5)
    spots = []
    for r in range(8):
        for c in range(6):
            half = 5.0 + 0.125 * (1.2 + r * 2.4)
            x, y = (c + 0.5 + (0.25 if r % 2 else -0.25)) / 6 * 2 * half - half + rnd.uniform(-0.4, 0.4), 1.2 + r * 2.4 + rnd.uniform(-0.5, 0.5)
            if math.hypot(x, y - 8.4) > 3.9:
                spots.append((x, y))
    spots += [(3.0 * math.sin(a), 8.4 + 3.0 * math.cos(a)) for a in np.linspace(0, 2 * math.pi, 9, False)] + [(0, 8.4)]
    outline = [(-4.85, 0.2), (4.85, 0.2), (7.3, 19.6), (-7.3, 19.6)]
    middle = len(spots) - 1
    p.rnd.seed(77)
    net = list(cells(rnd, spots, outline, 0.55))
    for i, ((x, y), polygon) in enumerate(net):
        if (x, y) == spots[middle]:
            continue
        up = 1.0 * p.rnd.uniform(0.75, 1.2) * (1.35 if math.hypot(x, y - 8.4) < 3.2 else 1)
        tilt = p.rnd.uniform(-0.18, 0.18), p.rnd.uniform(-0.18, 0.18)
        cx, cy = np.mean(polygon, 0)
        low = [on(u, v, 0.1) for u, v in polygon]
        top = [on(cx + (u - cx) * 0.78, cy + (v - cy) * 0.78, 0.1 + up + tilt[0] * (u - cx) + tilt[1] * (v - cy)) for u, v in polygon]
        skin(p, "basalt", [low, top], lids="z", span=(0.6 + p.rnd.uniform(-0.1, 0.12), 0.4), edge=0.8)
        reach = min(math.dist(q, (cx, cy)) for q in polygon)
        solid(p, on(cx, cy, 0.1 + up * 0.4), (reach * 1.1, reach * 1.1, up * 0.55), facing(out))
    m = facing(out)
    orb(p, "magma", heart, (2.25, 2.25, 1.6), 12, 6, 2.1, m, light=15)
    for i in range(9):  # claws of stone hold it, their tips glow
        k = m @ turned(0, 0, 40 * i + 20)
        p.horn(["basalt", "basalt", "magma"], (heart + k @ (0, 3.5, 0.7), heart + k @ (0, 3.2, -1.7), heart + k @ (0, 1.5, -2.2)), 1.15, 0.45, 4, face=k @ (0, 0, -1), edge=0.8)
    # fire from the hem
    flames = fire(rnd, 96, 36)
    path = [place(u, 0.985, 1.5 + 0.4 * math.sin(u * 9))[0] for u in np.linspace(0.0, 1.0, 9)]
    veil(p, path, flames, 6.6, (0, 1, -0.12), 15)
    path = [place(u, 0.975, 0.9)[0] for u in np.linspace(0.02, 0.98, 8)]
    veil(p, path, flames[5:] + flames[:5], 8.2, (0, 1, 0.0), 15)
    for i in range(9):  # drops under the hem
        spot, _ = place(0.05 + 0.9 * i / 8, 0.985, 0.2)
        long = (1.2, 2.2, 1.5, 2.8, 1.8, 2.6, 1.3, 2.2, 1.2)[i]
        p.horn("magma", (spot, spot + (0, -long * 0.6, 0.1), spot + (0, -long, 0.15)), 0.95, 0.6, 2, light=15)
    yoke(p, "basalt", None, clasps=False)
    for s in (-1, 1):
        for x, y, z, long, way in ((4.9, 0.4, 1.5, 3.4, (0.45, 1, 0.9)), (3.4, -0.2, 2.2, 2.6, (0.15, 1, 1.0)), (5.6, -0.4, 1.2, 2.4, (1, 0.45, 0.6))):
            a = np.array((s * x, y, z))
            w = unit((s * way[0], way[1], way[2]))
            p.horn(["basalt", "magma"], (a, a + w * long * 0.55, a + w * long + (0, 0.3, 0)), 1.5, 0.4, 3, light=0)
        p.gem((s * 4.9, 0.2, 2.6), 2.2, (0, 180, 0), "magma", "basalt", light=15)
    ember = wings3d_kit.sparkle("#fff0b0", "#ff8010")
    for i, (x, y) in enumerate(((-4.6, 3.6), (4.4, 5.4), (-5.2, 11.4), (5.0, 12.6), (0.8, 14.0))):
        p.picture(ember[i * 3 % 8 :] + ember[: i * 3 % 8], on(x, y, 2.4), (1.5, 1.5, 0.0), sides="ns", light=15)
    return p


# ---- a vampire -------------------------------------------------------------------------------------------


def full_moon(rnd, size):
    """The full moon with its craters, a picture."""
    image, c = Image.new("RGBA", (size, size), (0, 0, 0, 0)), (size - 1) / 2
    marks = [(0.42, -0.5, 0.2), (-0.5, -0.36, 0.26), (0.05, 0.56, 0.17), (-0.2, -0.72, 0.12), (0.66, 0.22, 0.17), (-0.7, 0.24, 0.13), (0.1, -0.18, 0.15), (-0.34, 0.5, 0.12), (0.42, 0.66, 0.1)]
    for y in range(size):
        for x in range(size):
            u, v = (x - c) / (c + 0.45), (y - c) / (c + 0.45)
            r = math.hypot(u, v)
            if r <= 1:
                t = 0.8 - 0.22 * (u + v) - 0.3 * max(0, r - 0.8) / 0.2 + rnd.uniform(-0.03, 0.03)
                for a, b, k in marks:
                    d = math.hypot(u - a, v - b) / k
                    if d < 1:
                        t -= 0.24 - 0.1 * (u - a + v - b) / k
                    elif d < 1.25 and u - a + v - b > 0:
                        t += 0.12
                image.putpixel((x, y), tuple(int(q) for q in ramp(("#7c6c78", "#c4b098", "#f0e0b4", "#fffae0"), max(0, min(1, t)))) + (255,))
    return image


def vampire_cape():
    """The cape of a vampire: black cloth over blood-red lining, a high collar, claws at the points of the hem and a bat in
    front of a silver moon."""

    def brocade(x, y, u, t):
        k = math.cos((x + 6) / 12 * 2 * math.pi) * math.cos((y + (x // 12 % 2) * 6) / 14 * 2 * math.pi)
        return ramp(("#241c30", "#30223c", "#40182c"), t) if k > 0.55 else None

    rnd = Piece(521).rnd
    p, place, at, on = begin(523, cloth(rnd, ("#181420", "#14101c", "#1c0c18", "#30081a"), ("#ff7080", "#c41c34", "#6c0818"), brocade), "#050308")
    # ribs that end in claws, the hem hangs in points between them
    for u in (0.02, 0.26, 0.5, 0.74, 0.98):
        line = [place(u, v, 0.55)[0] for v in (0.05, 0.3, 0.55, 0.8, 0.97)]
        tip = line[-1] + np.array(((u - 0.5) * 1.2, -3.0, 0.7))
        if u != 0.5:
            tube(p, "night", line, [(0.35, 0.3), (0.4, 0.35), (0.42, 0.4), (0.42, 0.4), (0.42, 0.4)], 6, (0, 0, 1), lids="")
        p.horn(["night", "ivory"], (line[-1] + (0, 0.4, 0), (line[-1] + tip) / 2 + (0, 0, 0.35), tip), 1.0, 0.35, 4)
    for a, b in ((0.02, 0.26), (0.26, 0.5), (0.5, 0.74), (0.74, 0.98)):
        q, r = place(a, 0.97, 0.1)[0], place(b, 0.97, 0.1)[0]
        d = (q + r) / 2
        plate(p, "blood", [q + (0, -1.9, 0.2), d + (0, -0.5, 0.1), r + (0, -1.9, 0.2), r + (0, 0.4, 0), q + (0, 0.4, 0)], sides="ns", thick=0.3)
    # the lining turns over at both sides
    for s in (-1, 1):
        rows = []
        for v in np.linspace(0.02, 0.97, 7):
            u = 0.5 + s * 0.5
            a = place(u, v, 0.2)[0]
            w = 0.9 + 1.5 * v
            rows.append([a + (-s * w, 0, 0.9), a + (-s * w * 0.3, 0, 1.25), a + (s * 0.35, 0, 0.6), a + (s * 0.1, 0, -0.3)])
        skin(p, "blood", rows if s > 0 else [r[::-1] for r in rows], False, sides="ns", thick=0.25, span=(0.8, 0.5))
        rope(p, "gold", [r[0] + (0, 0, 0.1) for r in rows], 0.4, 0.4, (0, 0, 1), edge=0.5)
    # the collar stands behind the neck
    def collar(k, y, z):
        return [(5.1 * math.sin(a) * (1 + 0.16 * k), y + 2.4 * k * abs(math.sin(a)) ** 3, z + 2.5 * math.cos(a) * (1 + 0.1 * k)) for a in np.linspace(-1.25, 1.25, 9)]

    low, mid, top = collar(0, -0.6, 0.6), collar(0.6, 2.0, 0.9), collar(1, 3.6, 1.5)
    skin(p, "night", [low[::-1], mid[::-1], top[::-1]], False, span=(0.8, 0.5))
    skin(p, "blood", [low, mid, top], False, span=(0.8, 0.5))
    rope(p, "gold", top, 0.45, 0.45, edge=0.5)
    # the moon and the bat
    middle, out = at(0, 8.0, 0.8)
    m = facing(out)
    outlined(p, full_moon(rnd, 42), middle, 10.5, m, 0.8, light=13, step=2)
    body = middle + out * 1.7 + (0, -1.6, 0)
    orb(p, "inky", body, (0.95, 1.35, 0.9), 8, 4, 2.4, m)
    head = body + m @ (0, 1.7, -0.35)
    orb(p, "inky", head, (0.95, 0.85, 0.8), 8, 4, 2.5, m)
    for s in (-1, 1):
        ear(p, "inky", "blood", head + m @ (s * 0.55, 0.55, 0), m @ (s * 0.35, 1, 0), 0.95, 1.5, 0.4, out, 0.24)
        p.box("ruby", head + m @ (s * 0.38, 0.12, -0.78), (0.4, 0.34, 0.2), m, light=15, edge=0)
        p.box("ivory", head + m @ (s * 0.24, -0.62, -0.7), (0.2, 0.55, 0.2), m, edge=0)
        shoulder = body + m @ (s * 0.7, 0.7, 0)
        wing(p, body + m @ (s * 3.4, 2.5, 0.1), [body + m @ np.array(q) for q in ((s * 6.6, 0.9, -0.3), (s * 5.4, -1.9, 0.0), (s * 3.4, -3.0, 0.2), (s * 1.6, -2.3, 0.3))],
             ("#301028", "#5c1430", "#a01c38"), "night", "ivory", 0.62, body + m @ (s * 0.7, -0.6, 0.2), 0.24, pair=False)
        p.horn("night", (shoulder, body + m @ (s * 2.0, 2.0, 0.1), body + m @ (s * 3.4, 2.5, 0.1)), 0.75, 0.6, 3)
    # rubies on a chain
    yoke(p, "night", "gold", "ruby", middle="ruby")
    for i, (x, y) in enumerate(((-3.0, 1.9), (0, 2.6), (3.0, 1.9))):
        p.gem(on(x, y, 1.1), 1.2 if x else 1.6, facing(at(x, y)[1]), "ruby", light=12)
    glitter(p, (on(4.6, 5.2, 1.6), on(-4.8, 13.8, 1.4), on(3.6, 15.6, 1.4)), "#ff5060", 1.6)
    return p


# ---- a snowman -------------------------------------------------------------------------------------------


def snowfall(rnd, w, h, n=26, frames=16):
    """Snow that falls through a picture, a loop."""
    flakes = [(rnd.uniform(0, w), rnd.uniform(0, h), rnd.choice((1, 1, 2)), rnd.uniform(0, 6.3), rnd.choice((1, 2))) for _ in range(n)]
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        k = i / frames
        for x, y, size, q, loops in flakes:
            u, v = int(x + 1.8 * math.sin(2 * math.pi * k + q)) % w, int(y + k * h * loops / 2 * 1.0 + (h / 2 * loops * 0)) % h
            for dx in range(size):
                for dy in range(size):
                    if u + dx < w and v + dy < h:
                        image.putpixel((u + dx, v + dy), rgb("#ffffff" if size > 1 else "#dcecff") + (255,))
        out.append(image)
    return out


def fir(p, at, size, seed=0, snow=True, lights=True, mat="fir"):
    """A small fir with snow on it and coloured lights."""
    at = np.array(at, float)
    p.box("leather", at + (0, 0.4 * size, 0), (0.6 * size, 1.0 * size, 0.6 * size), edge=0.4)
    colours = ("ruby", "bloom", "azurite", "ender")
    for i, (y, r, h) in enumerate(((0.8, 1.75, 1.9), (2.0, 1.4, 1.8), (3.2, 1.0, 1.9))):
        rings = [[at + np.array((math.sin(a) * q, v, -math.cos(a) * q)) * size for a in np.linspace(0, 2 * math.pi, 8, False)] for q, v in ((r, y), (r * 0.42, y + h * 0.62), (0.06, y + h))]
        skin(p, lambda r_, i_: ("snowball" if snow and r_ == 1 else mat), rings, span=(0.7, 0.45))
        if lights:
            for j in range(4):
                a = 1.57 * j + i * 0.8 + seed
                p.box(colours[(i + j) % 4], at + np.array((math.sin(a) * r * 0.86, y + 0.25, -math.cos(a) * r * 0.86)) * size, (0.42 * size,) * 3, (30, 45, 0), light=15, edge=0)


def snowman_cape():
    """A winter evening on a cape: a snowman with a top hat and a scarf between firs with lights, snow falls all the time."""

    def sky(x, y, u, t):
        k = (x * 7 + y * 13 + x * y) % 97
        return "#f0f8ff" if k == 0 else None

    rnd = Piece(541).rnd
    p, place, at, on = begin(541, cloth(rnd, ("#183c7c", "#2860a8", "#5494d0", "#a4d0f0"), ("#ffffff", "#e8f4ff", "#a8c8ec"), sky), "#142850")
    out = at(0, 10)[1]
    m = facing(out)
    # hills of snow
    for y0, amp, off, k in ((13.6, 1.1, 0.8, 1.7), (16.4, 0.9, 1.6, 2.3)):
        rows = []
        for t, (dy, dz) in enumerate(((0, 0.0), (0.5, 0.75), (2.2, 1.0), (20.4 - y0, 0.8))):
            rows.append([on(x * (4.9 + 0.125 * y0) / 6, min(20.3, y0 + dy + amp * math.sin(x * k * 0.45 + y0)), off + dz) for x in np.linspace(-6, 6, 9)])
        skin(p, "snowball", [r[::-1] for r in rows[::-1]], False, span=(0.94, 0.5))
    # the snowman
    foot = on(0.6, 16.2, 2.8)
    for y, r in ((1.6, 2.5), (4.9, 1.95), (7.6, 1.55)):
        orb(p, "snowball", foot + (0, y, 0), (r, r * 0.94, r), 10, 5, 2.3)
    head = foot + (0, 7.6, 0)
    tube(p, "carrotnose", [head + (0, 0, 1.3), head + (0.3, -0.1, 2.4), head + (0.7, -0.3, 3.5)], [0.42, 0.28, 0.06], 6)
    for x, y in ((-0.6, 0.45), (0.6, 0.45), (-0.75, -0.55), (-0.3, -0.75), (0.25, -0.75), (0.7, -0.55)):
        p.box("inkblack", head + (x, y, 1.42 - 0.12 * abs(x)), (0.42 if y > 0 else 0.28,) * 2 + (0.3,), (0, 0, 45), edge=0.4)
    for y in (4.4, 5.4):
        p.box("inkblack", foot + (0, y, 1.92), (0.5, 0.5, 0.4), (0, 0, 45), edge=0.4)
    # its hat, scarf and arms
    k = turned(-8, 0, -12)
    hat = head + (0.1, 1.3, -0.1)
    p.round("night", hat, 1.95, 0.4, k)
    p.round("night", hat + k @ (0, 1.2, 0), 1.3, 2.2, k)
    p.round("ruby", hat + k @ (0, 0.5, 0), 1.4, 0.5, k)
    p.slice(plume(rnd, 1.9, 1.0, ("#14582c", "#20803c", "#78d880"), "#0c3820", "#ffffff", slits=0), hat + k @ (0.7, 0.5, 1.2), k @ (0.5, 1, 0), (0, 0, 1), 0.2, sides="ns")
    for i in range(12):
        a = 30 * i
        p.box("ruby" if i % 2 else "snowball", foot + (1.5 * math.sin(math.radians(a)), 6.25, -1.5 * math.cos(math.radians(a))), (0.95, 0.85, 0.6), (0, -a, 0), edge=0.4)
    for i, y in enumerate((5.5, 4.6, 3.7)):
        p.box("ruby" if i % 2 == 0 else "snowball", foot + (-0.9 - 0.12 * i, y, 1.9 + 0.1 * i), (1.0, 0.95, 0.4), (0, 0, -8), edge=0.4)
    for s in (-1, 1):
        elbow, hand = foot + (s * 3.0, 5.7, 0.8), foot + (s * 4.3, 7.4 if s > 0 else 6.6, 1.4)
        p.horn("leather", (foot + (s * 1.6, 5.0, 0.4), elbow, hand), 0.42, 0.34, 4, tip=False)
        for way in ((0.4 * s, 1, 0.2), (1.0 * s, 0.5, 0.1)):
            p.horn("leather", (hand, hand + unit(way) * 0.9), 0.32, 0.24, 1)
    fir(p, on(-4.6, 17.0, 2.0), 1.35, 0.3)
    fir(p, on(5.2, 17.6, 1.8), 1.1, 1.1)
    fir(p, on(-2.6, 13.9, 0.9), 0.75, 2.0, lights=False)
    snow = snowfall(rnd, 52, 72)
    for v0, v1, off in ((0.04, 0.5, 2.6), (0.5, 0.98, 4.6)):
        spot, way = place(0.5, (v0 + v1) / 2, off)
        p.picture(snow, spot, (13.0, 20.4 * (v1 - v0), 0.0), facing(way), sides="ns", light=12, rect=(0, round(72 * v0), 52, round(72 * v1)))
    # a roll of knitted stripes and bells
    line = p.path(((-5.4, 0.1, 0.6), (-2.6, -1.3, 1.9), (2.6, -1.3, 1.9), (5.4, 0.1, 0.6)), 10)
    tube(p, lambda r, i: "cherrywool" if r % 2 else "greenwool", line, [(1.15, 1.0)] * 11, 8, (0, 0, 1))
    for i, q in enumerate(p.path(((-4.6, -1.0, 2.2), (-2.0, -2.6, 2.8), (2.0, -2.6, 2.8), (4.6, -1.0, 2.2)), 4)):
        p.round("gold", q, 0.75, 1.1)
        p.box("inkblack", q + (0, -0.3, 0.75), (0.3, 0.6, 0.2), edge=0)
    del m
    # icicles
    for i in range(11):
        spot, _ = place(0.03 + 0.94 * i / 10, 0.985, 0.5)
        shard(p, spot, (0, -1, 0.1), (1.6, 2.6, 2.0, 3.2, 1.8)[i % 5], 0.9, ("#7cc4f4", "#c8ecff", "#ffffff", "#ffffff"), core=False, sides="ns", light=8)
    return p


MATERIALS.update({
    "carrotnose": (("#a83c04", "#e06008", "#ff8418", "#ffa440", "#ffcc88", "#fff0d8"), "laced", 0.2, 0.3),
    "cherrywool": (("#700818", "#a01024", "#d02438", "#f04454", "#ff8080", "#ffd8d0"), "cloth", 0.2, 0.4),
    "greenwool": (("#0c4020", "#14642c", "#208c40", "#38b058", "#80e098", "#e0ffe8"), "cloth", 0.2, 0.4),
})


# ---- a king ----------------------------------------------------------------------------------------------


def lily(size=11):
    """A golden lily for the points of a crown, a picture with its tip up."""
    rows = (".....x.....", "....xxx....", "....xxx....", "...xxxxx...", "xx.xxxxx.xx", "xxx.xxx.xxx", ".xxxxxxxxx.", "..xxxxxxx..", "...xxxxx...", "....xxx....", "...xxxxx...", "..xxxxxxx..")
    image = Image.new("RGBA", (11, len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == "x":
                t = 0.95 - 0.055 * y - 0.05 * x + (0.12 if x == 5 else 0)
                image.putpixel((x, y), tuple(int(q) for q in ramp(("#a05c10", "#d8941c", "#ffc93c", "#fff4b0"), max(0, min(1, t)))) + (255,))
    return image


def crown(p, at, r, m, size=1.0):
    """A king's crown: a golden ring with stones between two cords, eight points with lilies and pearls, a cap of velvet
    inside, four arches with an orb and a cross on top."""
    at = np.array(at, float)

    def ring(q, y, n=16):
        return [at + m @ np.array((math.sin(a) * q, y * size, -math.cos(a) * q)) for a in np.linspace(0, 2 * math.pi, n, False)]

    skin(p, "gold", [ring(r, 0), ring(r * 1.05, 1.9)], span=(0.8, 0.5))
    skin(p, "gold", [ring(r * 0.94, 1.9)[::-1], ring(r * 0.9, 0)[::-1]], span=(0.4, 0.4))
    solid(p, at + m @ (0, 0.9 * size, 0), (r * 1.34, 1.6 * size, r * 1.34), m)
    for q, y, wide in ((r * 1.03, 0.1, 0.8), (r * 1.08, 1.9, 0.6)):
        rope(p, "gold", ring(q, y), wide * size, wide * size, m[:, 1], True, edge=0.9)
    velvet = [ring(r * 0.93, 1.6), ring(r * 0.99, 2.8), ring(r * 0.84, 4.0), ring(r * 0.46, 4.8)]
    skin(p, "royal", velvet, lids="z", span=(0.92, 0.5))
    solid(p, at + m @ (0, 3.0 * size, 0), (r * 1.15, 2.6 * size, r * 1.15), m)
    flower = lily()
    for i, a in enumerate(np.linspace(0, 2 * math.pi, 16, False)):
        out = m @ np.array((math.sin(a), 0, -math.cos(a)))
        k = np.stack([np.cross(m[:, 1], -out), m[:, 1], -out], 1)
        if i % 4 == 0:
            outlined(p, flower, at + m @ (0, 3.4 * size, 0) + out * (r * 1.13), 2.75 * size, k @ turned(-10, 0, 0), 0.5, step=2)
            p.gem(at + m @ (0, 2.9 * size, 0) + out * (r * 1.13 + 0.2), 0.9 * size, k, "azurite", light=10)
        elif i % 4 == 2:
            p.horn("gold", [at + m @ (0, y * size, 0) + out * r * q for y, q in ((1.9, 1.07), (3.0, 1.13), (3.6, 1.2))], 1.3 * size, 0.8 * size, 2, tip=False)
            p.box("snowball", at + m @ (0, 4.0 * size, 0) + out * r * 1.23, (0.95 * size,) * 3, k @ turned(45, 0, 45), light=6, edge=0)
        if i % 2 == 0:
            p.gem(at + m @ (0, 1.0 * size, 0) + out * r * 1.05, (1.7 if i % 4 == 0 else 1.25) * size, k, "ruby" if i % 4 == 0 else "ender", light=10)
    for a in (0, 0.5 * math.pi):
        way = m @ np.array((math.sin(a + math.pi / 4), 0, -math.cos(a + math.pi / 4)))
        arch = [at + way * r * math.cos(t) * 1.02 + m @ (0, (2.2 + 4.2 * math.sin(t) ** 0.8) * size, 0) for t in np.linspace(0.12, math.pi - 0.12, 11)]
        rope(p, "gold", arch, 0.8 * size, 0.6 * size, np.cross(way, m[:, 1]) @ np.eye(3), edge=0.8)
        for q in arch[1:-1:2]:
            p.box("snowball", q + m @ (0, 0.35 * size, 0), (0.5 * size,) * 3, m @ turned(45, 0, 45), light=4, edge=0)
    top = at + m @ (0, 6.9 * size, 0)
    orb(p, "gold", top, (0.95 * size,) * 3, 8, 4, 2.0, m)
    p.box("gold", top + m @ (0, 1.7 * size, 0), (0.5 * size, 1.7 * size, 0.5 * size), m, edge=0.8)
    p.box("gold", top + m @ (0, 1.9 * size, 0), (1.5 * size, 0.5 * size, 0.5 * size), m, edge=0.8)


def ermine(rnd, w, h):
    """Winter fur of a stoat: white hair, the black tip of a tail in the middle."""
    from gear3d_parts import fur

    image = fur(rnd, w, h, ("#b4acc4", "#e4e0ee", "#ffffff", "#ffffff"))
    x0, y0 = image.width // 2 - 1, round(image.height * 0.34)
    for y in range(4):
        for x in range(2 if y < 3 else 1):
            if image.getpixel((x0 + x, y0 + y))[3]:
                image.putpixel((x0 + x, y0 + y), rgb("#1c1424" if x == 0 else "#30243c") + (255,))
    return image


def trim(p, line, wide, long, hang=None, roll=1.1, layers=2):
    """A border of ermine: a soft roll with hair that hangs over it. line: (place, the way it looks to); hang: which way
    the hair lies."""
    tube(p, "ermine", [a + n * 0.35 for a, n in line], [(roll, roll * 0.7)] * len(line), 8, line[0][1], span=(0.9, 0.6), lids="az")
    hang = np.array((0, -1.0, 0)) if hang is None else unit(hang)
    far = np.concatenate([[0], np.cumsum([np.linalg.norm(b[0] - a[0]) for a, b in zip(line, line[1:])])])
    n = max(2, round(far[-1] / wide * 1.25))
    for k in range(layers):
        for i in range(n + (k % 2 == 0)):
            t = (i + 0.5 * (k % 2)) / n * far[-1]
            at = np.array([np.interp(t, far, [q[0][j] for q in line]) for j in range(3)])
            out = unit([np.interp(t, far, [q[1][j] for q in line]) for j in range(3)])
            way = unit(hang + out * (0.55 - 0.25 * k))
            face = unit(out - way * (out @ way))
            size = long * p.rnd.uniform(0.92, 1.08)
            p.picture(ermine(p.rnd, wide, size), at + out * (0.55 + 0.5 * roll + 0.24 * (layers - k)) + way * (size * 0.5 - long * 0.45 + 0.55 * k * long * 0.5), (wide, size, 0.0), along(-way, face, p.rnd.uniform(-6, 6)), sides="ns")


def king_cape():
    """A coronation robe: purple velvet with golden lilies, a broad border of ermine, a crown with stones on a cushion."""
    lilies = ("...x...", "..xxx..", "..xxx..", "x..x..x", "xx.x.xx", ".xxxxx.", "...x...", "..xxx..", ".x.x.x.")

    def sewn(x, y, u, t):
        row = (y - 6) // 14
        a, b = (x - 4 + 7 * (row % 2)) % 14, (y - 6) % 14
        if 0 <= a < 7 and b < 9 and lilies[b][a] == "x" and y > 6 and abs(u) < 0.82:
            return ramp(("#ffe88c", "#f0b430", "#c07c18"), b / 9)
        return None

    rnd = Piece(547).rnd
    p, place, at, on = begin(547, cloth(rnd, ("#6c28b8", "#5c20a0", "#4c1888", "#38106c"), None, sewn), "#140824")
    for s in (-1, 1):
        line = [place(0.5 + s * 0.485, v, 0.1) for v in (0.04, 0.22, 0.4, 0.6, 0.8, 0.96)]
        line = [(a, unit(n + np.array((s * 0.35, 0, 0)))) for a, n in line]
        trim(p, line, 2.3, 2.9, (s * 0.35, -1, 0), 1.05)
        rope(p, "gold", [a + (-s * 1.45, 0, 0.55) for a, _ in line], 0.45, 0.45, (0, 0, 1), edge=0.6)
    hem = [place(u, 0.965, 0.2) for u in np.linspace(0, 1, 7)]
    trim(p, hem, 2.4, 3.4, (0, -1, 0.1), 1.3)
    rope(p, "gold", [a + (0, 1.7, 0.45) for a, _ in hem], 0.45, 0.45, (0, 0, 1), edge=0.6)
    middle, out = at(0, 13.2, 3.0)
    m = turned(14, 0, 0)
    # two sceptres behind it
    for s in (-1, 1):
        a, b = on(-s * 3.9, 16.6, 1.0), on(s * 3.9, 5.4, 1.2)
        p.box("gold", (a + b) / 2, (0.75, float(np.linalg.norm(b - a)), 0.75), along(b - a, out), edge=0.7)
        p.gem(b + unit(b - a) * 0.6, 2.1, facing(out), "ruby" if s > 0 else "azurite", light=13)
        p.round("gold", a, 0.7, 0.8, along(b - a, out))
    # a cushion of velvet with a cord and tassels
    orb(p, "blood", middle, (4.6, 1.15, 3.4), 12, 4, 3.4, m, span=(0.8, 0.4))
    rope(p, "gold", [middle + m @ np.array((x, 0, z)) for x, z in (squircle(a, 4.7, 3.4, 1, 0.73) for a in range(0, 360, 24))], 0.5, 0.5, m[:, 1], True, edge=0.6)
    for s in (-1, 1):
        q = middle + m @ np.array((s * 4.2, -0.1, 2.6))
        p.round("gold", q, 0.55, 0.7)
        p.box("gold", q + (0, -1.2, 0), (0.85, 1.8, 0.85), edge=0.5)
    crown(p, middle + m @ (0, 0.9, 0), 3.2, m, 1.05)
    # the collar: ermine, a heavy chain
    line = [(q, unit((0, 0.2, 1.0))) for q in p.path(((-5.6, 0.2, 0.6), (-2.6, -1.2, 1.7), (2.6, -1.2, 1.7), (5.6, 0.2, 0.6)), 6)]
    trim(p, line, 2.4, 3.1, (0, -1, 0.15), 1.2)
    yoke(p, "ermine", "gold", "ruby", 0.5, "azurite")
    glitter(p, (on(4.4, 9.0, 2.6), on(-4.4, 11.4, 2.6), on(0.4, 17.4, 1.6)), "#ffd84a")
    return p


# ---- the night sky ---------------------------------------------------------------------------------------


def comet(rnd, w, h, frames=16):
    """The tail of a shooting star: bands of light that run down and fall apart to dust."""
    dust = [(rnd.uniform(0, 1), rnd.uniform(0.25, 1), rnd.uniform(0, 1)) for _ in range(70)]
    out = []
    for i in range(frames):
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        k = i / frames
        for y in range(h):
            t = y / h
            half = (0.16 + 0.34 * t) * w
            for x in range(w):
                u = (x + 0.5 - w / 2) / half
                if abs(u) < 1:
                    a = 0.5 + 0.5 * math.sin(u * 7 + math.sin(t * 5 - 2 * math.pi * k) * 1.2)
                    fade = 1 - t * 0.95 - abs(u) * 0.35
                    if a * 0.7 + fade * 0.75 > 0.78 or fade > 0.62:
                        c = ramp(("#ffffff", "#c8f0ff", "#6cb8ff", "#5c60ff", "#a048f0"), min(1, t * 0.9 + abs(u) * 0.35))
                        image.putpixel((x, y), tuple(int(q) for q in c) + (255,))
        for u, t, q in dust:
            y = int(((t + k * 0.5) % 1) * h)
            x = int(w / 2 + (u * 2 - 1) * (0.16 + 0.36 * y / h) * w)
            if 0 <= x < w and (int(q * 16) + i) % 5 and y > h * 0.2:
                image.putpixel((x, y), rgb("#ffffff" if q > 0.5 else "#a8d8ff") + (255,))
        out.append(image)
    return out


def thick_star(p, at, r, m, mats=("gold", "bloom"), points=5, deep=0.9, light=10, dent=0.42):
    """A star with a ridge in every arm, like cut metal. r: how long its arms are, one number or one for every arm; dent: how
    far from its middle they part."""
    at = np.array(at, float)
    top = at + m @ (0, 0, -deep)
    arms = r if isinstance(r, tuple) else (r,) * points
    long = [arms[i // 2] if i % 2 == 0 else min(arms) * dent for i in range(2 * points)]
    ring = [at + m @ np.array((math.sin(a), math.cos(a), 0)) * q for q, a in zip(long, np.linspace(0, 2 * math.pi, 2 * points, False))]
    for i in range(2 * points):
        a, b = ring[i], ring[(i + 1) % (2 * points)]
        tip, dent = (a, b) if i % 2 == 0 else (b, a)
        corners = [top, tip, dent] if i % 2 == 0 else [tip, top, dent]  # the pixels lie along the ridge
        if np.cross(corners[1] - corners[0], corners[2] - corners[0]) @ (m @ (0, 0, -1)) < 0:
            corners = [corners[1], corners[0], corners[2]]
        plate(p, mats[i % 2], corners, light=light, tone=0.12 if i % 2 else -0.08, span=(0.6, 0.6))
    return top


def star_cape():
    """The night sky: a great shooting star falls over it with a tail of light and dust, constellations shine beside it."""

    def heaven(x, y, u, t):
        k = (x * 31 + y * 17 + x * y * 3) % 211
        if k < 3:
            return ("#ffffff", "#a8c8ff", "#ffe8b0")[k]
        band = math.exp(-(((u * 0.8 + (t - 0.55) * 0.7 + 0.12 * math.sin(t * 9)) / 0.3) ** 2))
        return tuple(int(v) for v in mix(ramp(("#0c1040", "#101c64", "#182c88", "#20409c"), t), "#5c4cd8", band * 0.6))

    rnd = Piece(557).rnd
    p, place, at, on = begin(557, cloth(rnd, ("#0c1040", "#20409c"), ("#e8f4ff", "#8cb8ff", "#3c5cc0"), heaven), "#04061c")
    head, out = at(-1.6, 5.6, 2.2)
    m = facing(out, 14)
    # the tail bends down to the right
    tail = comet(rnd, 48, 80)
    line = [on(x, y, off) for x, y, off in ((-1.5, 6.4, 1.6), (0.2, 10.0, 1.7), (1.8, 13.8, 1.6), (3.0, 17.4, 1.5), (3.6, 20.6, 1.4))]
    for i, (a, b) in enumerate(zip(line, line[1:])):
        wide = 7.4 + 0.6 * i
        p.picture(tail, (a + b) / 2, (wide, float(np.linalg.norm(b - a)) + 0.35, 0.0), along(a - b, -out), sides="ns", light=15, rect=(0, 20 * i, 48, 20 * i + 20))
    thick_star(p, head, 4.3, m, light=13, deep=1.5)
    for i in range(5):
        k = m @ turned(0, 0, 72 * i + 36)
        shard(p, head + k @ (0, 1.4, 0.5), k @ (0, 1, 0), 3.3, 1.1, ("#1c5cd8", "#58acff", "#d8f4ff", "#ffffff"), out, 12, core=False, sides="ns")
    p.gem(head + out * 1.6, 1.8, m, "azurite", light=15)
    # constellations: a line of light from stone to stone
    figures = (((3.4, 2.6), (4.6, 4.6), (3.6, 6.6), (5.2, 8.4), (4.4, 10.8)), ((-4.6, 10.0), (-3.2, 12.2), (-4.8, 14.0), (-2.6, 15.6), (-4.4, 18.0), (-1.4, 18.4)))
    for spots in figures:
        xs, ys = [q[0] for q in spots], [q[1] for q in spots]
        x0, x1, y0, y1 = min(xs) - 0.4, max(xs) + 0.4, min(ys) - 0.4, max(ys) + 0.4
        w, h = round((x1 - x0) * 4), round((y1 - y0) * 4)
        lines = glow_lines(w, h, [[((x - x0) * 4, (y - y0) * 4) for x, y in spots]], ("#3058c0", "#8cc8ff", "#ffffff"))
        spot, way = at((x0 + x1) / 2, (y0 + y1) / 2, 1.0)
        p.picture(lines, spot, (x1 - x0, y1 - y0, 0.0), facing(way) @ turned(0, 180, 0), sides="ns", light=15)
        for i, (x, y) in enumerate(spots):
            spot, way = at(x, y, 1.15)
            size = 1.0 if i % 2 else 1.35
            p.box("azurite", spot, (size * 0.7,) * 2 + (0.6,), facing(way, 45), light=15, edge=0.2, tone=0.25)
            p.box("bloom", spot + way * 0.3, (size * 0.32,) * 2 + (0.3,), facing(way, 45), light=15, edge=0)
    # little stars on threads under the hem
    for i in range(9):
        spot, _ = place(0.05 + 0.9 * i / 8, 0.975, 0.25)
        long = (1.4, 2.6, 1.8, 3.2, 2.0, 3.0, 1.6, 2.8, 1.4)[i]
        p.box("silver", spot + (0, -long / 2, 0), (0.22, long, 0.22), edge=0.4)
        if i % 2:
            p.picture(star(9), spot + (0, -long - 0.7, 0), (1.9, 1.9, 0.3), sides="ns", light=11)
        else:
            p.box("azurite", spot + (0, -long - 0.5, 0), (0.85, 0.85, 0.5), (0, 0, 45), light=12, edge=0.3)
    yoke(p, "night", "silver", "azurite", clasps=False)
    for s in (-1, 1):
        thick_star(p, (s * 4.9, 0.3, 1.9), 2.3, turned(0, 180, 0), light=8, deep=0.8)
    thick_star(p, (0, -2.4, 2.9), 1.7, turned(0, 180, 0), light=10, deep=0.7)
    glitter(p, (on(-4.4, 2.6, 1.8), on(1.6, 3.4, 2.0), on(-0.8, 13.4, 1.8), on(5.4, 13.6, 1.6), on(1.0, 18.8, 2.0)), "#7cc0ff")
    return p


# ---- the End ---------------------------------------------------------------------------------------------


def portal(rnd, size, frames=16):
    """A whirl of violet light around a black middle."""
    out, c = [], (size - 1) / 2
    dots = [(rnd.uniform(0.35, 1), rnd.uniform(0, 6.3), rnd.choice((1, 1, 2))) for _ in range(60)]
    for i in range(frames):
        image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        k = 2 * math.pi * i / frames
        for y in range(size):
            for x in range(size):
                r, a = math.hypot(x - c, y - c) / (c + 0.3), math.atan2(y - c, x - c)
                if r <= 1:
                    v = 0.5 + 0.5 * math.sin(3 * a + 9 * r - 3 * k / 3 * 1.0 * 3)
                    if r > 0.92 and v < 0.55:
                        continue
                    image.putpixel((x, y), tuple(int(q) for q in ramp(("#08020e", "#30085c", "#7420c8", "#d070ff"), max(0, min(1, v * 0.75 * (0.3 + r) + 0.12)))) + (255,))
        for r, a, n in dots:
            x, y = c + r * c * math.cos(a + n * k), c + r * c * math.sin(a + n * k)
            image.putpixel((int(x), int(y)), rgb("#ffd8ff" if n > 1 else "#58ffd0") + (255,))
        out.append(image)
    return out


def ender_cape():
    """The far end of the world: a green eye with a slit turns in a frame of purpur over a whirl of violet light, chorus
    plants grow at the sides and stones float beside them."""

    def void(x, y, u, t):
        k = (x * 29 + y * 41 + x * y) % 163
        return ("#d070ff", "#58ffd0", "#7c30d0")[k] if k < 3 else None

    rnd = Piece(563).rnd
    p, place, at, on = begin(563, cloth(rnd, ("#0c0814", "#120a20", "#1c0c34", "#2c1250"), ("#e4a8ff", "#9048d0", "#3c1868"), void), "#040208")
    middle, out = at(0, 8.8, 1.0)
    m = facing(out)
    p.picture(portal(rnd, 40), middle, (9.6, 9.6, 0.0), m, sides="n", light=14)

    def look(picture, spot):
        q = (spot - eye) @ m
        slit = np.hypot(q[..., 0] / 0.42, q[..., 1] / 1.75) < 1
        ring = np.abs(np.hypot(q[..., 0], q[..., 1]) - 1.75) < 0.22
        light = np.hypot(q[..., 0] + 0.9, q[..., 1] - 1.1) < 0.45
        picture = np.where(slit[..., None], np.array(rgb("#04120e"), float), picture)
        picture = np.where((ring & ~slit)[..., None], np.array(rgb("#d8ffe8"), float), picture)
        return np.where(light[..., None], 255.0, picture)

    eye = middle + out * 1.3
    orb(p, "ender", eye, (2.7, 2.7, 1.6), 14, 8, 2.1, m, light=13, paint=look)
    # a frame of eight blocks, golden claws hold the eye
    for i in range(8):
        k = m @ turned(0, 0, 45 * i)
        p.box("purpur" if i % 2 else "obsidian", middle + k @ (0, 5.1, -0.2), (3.1, 1.7, 1.6), k, edge=0.9)
        p.box("gold", middle + k @ (0, 5.1, -1.05), (0.9, 0.9, 0.3), k @ turned(0, 0, 45), edge=0.8)
        if i % 2 == 0:
            p.horn("gold", (middle + k @ (0, 4.4, -0.9), middle + k @ (0, 3.4, -2.6), middle + k @ (0, 1.9, -2.7)), 0.8, 0.3, 4, face=k @ (0, 0, -1))
    # chorus plants
    for s, spots in ((1, ((5.4, 19.0), (5.0, 16.8), (6.0, 15.0), (5.2, 13.2))), (-1, ((-5.2, 19.0), (-5.8, 17.0), (-4.6, 15.4), (-5.4, 13.6), (-4.8, 12.0)))):
        line = [on(x, y, 1.1) for x, y in spots]
        rope(p, "chorus", line, 0.95, 0.95, (0, 0, 1), edge=0.6)
        for q in line[1:]:
            p.box("chorus", q, (1.35, 1.35, 1.35), (0, 0, 20 * s), edge=0.7)
        for q in (line[-1], line[1] + np.array((s * 1.0, 1.2, 0.3))):
            for i in range(6):
                k = facing(out, 60 * i)
                p.slice(plume(rnd, 1.7, 1.2, ("#8c50b0", "#d8a8f0", "#ffffff"), "#5c2c78", "#ffffff", slits=0, blunt=1.5), q + (0, 0.7, 0.3), k @ (0, 1, -0.5), k @ (0, 0.5, -1), 0.0, sides="ns", light=6)
            p.box("bloom", q + (0, 0.7, 0.8), (0.6, 0.6, 0.5), (0, 0, 45), light=15, edge=0)
    for x, y, size, mat in ((-3.4, 2.4, 1.5, "endstone"), (3.6, 3.0, 1.2, "endstone"), (-1.8, 16.6, 1.7, "endstone"), (1.8, 18.2, 1.3, "obsidian"), (3.4, 14.6, 1.0, "endstone")):
        p.box(mat, on(x, y, 1.9), (size, size * 0.8, size), (rnd.uniform(0, 40), rnd.uniform(0, 90), rnd.uniform(0, 40)), edge=0.8)
    # crystals under the hem
    for i in range(9):
        spot, _ = place(0.04 + 0.92 * i / 8, 0.975, 0.2)
        shard(p, spot, ((i - 4) * 0.05, -1, 0.12), (1.8, 3.0, 2.2, 3.8, 2.6, 3.8, 2.2, 3.0, 1.8)[i], 1.4, ("#4c1888", "#9c48f0", "#e4b0ff", "#ffffff"), light=11, core=i % 2 == 1)
    yoke(p, "obsidian", "gold", "ender", middle="ender")
    glitter(p, (on(-4.2, 6.0, 2.0), on(4.4, 9.6, 2.2), on(-3.8, 10.8, 2.4), on(0.8, 15.2, 2.0)), "#c060ff", 1.7)
    return p


MATERIALS["endstone"] = (("#7c7848", "#a8a468", "#d0cc8c", "#ece8b0", "#fcfad4", "#ffffff"), "stone", 0.22, 0.8)


# ---- a rainbow -------------------------------------------------------------------------------------------


def smiling_sun(size=30):
    """The face of a small sun, a picture: closed laughing eyes, red cheeks and a smile."""
    image, c = Image.new("RGBA", (size, size), (0, 0, 0, 0)), (size - 1) / 2
    for y in range(size):
        for x in range(size):
            u, v = (x - c) / (c + 0.45), (y - c) / (c + 0.45)
            r = math.hypot(u, v)
            if r > 1:
                continue
            color = ramp(("#fff8b8", "#ffe04c", "#ffb81c", "#f08c08"), max(0, min(1, 0.3 + 0.25 * (u + v) + 0.35 * r**3)))
            for s in (-1, 1):
                d = math.hypot(u - s * 0.36, (v + 0.02) * 1.0)
                if 0.13 < d < 0.24 and v < 0.0:
                    color = rgb("#6c3008")
                if math.hypot(u - s * 0.6, v - 0.24) < 0.15:
                    color = rgb("#ff8c70")
            if 0.28 < math.hypot(u, v - 0.12) < 0.4 and v > 0.2:
                color = rgb("#6c3008")
            elif math.hypot(u, v - 0.12) <= 0.28 and v > 0.2:
                color = rgb("#e04c3c")
            image.putpixel((x, y), tuple(int(q) for q in color) + (255,))
    return image


def cloud(p, at, r, light=5):
    """A round tuft of a cloud."""
    orb(p, "snowball", at, (r * 1.2, r * 0.9, r), 10, 5, 2.05, light=light, span=(0.95, 0.5))


def streamer_cape():
    """Seven silk ribbons in the colours of the rainbow flow from a bank of clouds where a small sun laughs, golden stars
    fall over them and swing at their ends."""
    from gear3d_rainbow import HUES

    def ribbons(x, y, u, t):
        i, k = min(6, int((u + 1) / 2 * 7)), ((u + 1) / 2 * 7) % 1
        dark, main, bright, edge = HUES[i]
        if k < 0.1 or k > 0.92:
            return rgb(dark)
        return ramp((main, bright, main), k + 0.1 * math.sin(t * 20 + i * 1.7)) if (y + i * 5) % 23 else mix(bright, edge, 0.5)

    rnd = Piece(569).rnd
    p, place, at, on = begin(569, cloth(rnd, ("#ffffff", "#ffffff"), None, ribbons, noise=0.04), "#2c1438")
    names = []
    for i in range(7):
        dark, main, bright, edge = HUES[i]
        names.append(f"silk{i}")
        MATERIALS[names[i]] = ((mix(dark, "#200830", 0.45), dark, main, main, bright, edge), "cloth", 0.2, 0.4)
    # every ribbon flies on under the hem, two of them lie over each other
    for i, name in enumerate(names):
        u = (i + 0.5) / 7
        a, _ = place(u, 0.94, 0.2)
        long = (4.6, 6.2, 5.2, 7.0, 5.4, 6.4, 4.8)[i]
        side = (u - 0.5) * 2
        rows = []
        for t in np.linspace(0, 1, 7):
            q = a + np.array((side * 1.4 * t + 0.45 * math.sin(t * 6 + i), -long * t, 0.35 + 1.3 * t * t + 0.7 * math.sin(t * 6.3 + i * 1.3) * t**0.5))
            half = 1.0 if t < 0.99 else 0.55
            rows.append([q + (-half, 0, 0), q + (half, 0, 0)])
        skin(p, name, rows[::-1], False, sides="ns", thick=0.25, span=(0.66, 0.5))
        tip = (rows[-1][0] + rows[-1][1]) / 2
        if i % 2:
            outlined(p, star(13), tip + (0, -0.6, 0.3), 2.7, turned(0, 0, 8 * side), 0.6, light=10, step=2)
    # stars that fall over the ribbons, big above and small below
    for x, y, r, roll in ((-3.6, 8.6, 1.9, 12), (3.0, 10.4, 1.6, -14), (-0.6, 12.6, 1.35, 8), (4.6, 14.6, 1.1, 20), (-4.6, 15.4, 1.0, -10), (1.6, 17.0, 0.9, 0)):
        spot, way = at(x, y, 1.0)
        outlined(p, star(17), spot, 2.3 * r, facing(way, roll), 0.7, light=11, step=2)
    # clouds with the sun
    sun, out = at(0, 3.9, 3.0)
    k = facing(out)
    for i in range(14):
        q = k @ turned(0, 0, 360 / 14 * i)
        p.slice(plume(rnd, 2.6 if i % 2 else 1.8, 1.2, ("#ff9c10", "#ffc828", "#fff0a0"), "#c06808", "#ffffff", slits=0, blunt=0.7), sun + q @ (0, 2.4, 0.2), q @ (0, 1, 0), out, 0.4, sides="ns", light=13)
    orb(p, "gold", sun + out * -0.3, (2.75, 2.75, 1.0), 12, 4, 2.1, k, light=12)
    outlined(p, smiling_sun(), sun + out * 0.75, 5.0, k @ turned(0, 0, 0), 0.4, light=14, step=2)
    for x, y, off, r in ((-4.9, 0.8, 0.6, 2.0), (-2.4, 0.3, 1.2, 1.8), (0.0, 0.2, 1.0, 1.6), (2.4, 0.3, 1.2, 1.8), (4.9, 0.8, 0.6, 2.0), (-4.3, 3.2, 1.0, 1.7), (4.3, 3.2, 1.0, 1.7), (-2.6, 5.6, 2.2, 1.6), (2.7, 5.7, 2.2, 1.6), (-0.7, 6.7, 2.8, 1.35), (0.9, 6.9, 2.6, 1.25), (-5.0, 5.0, 0.7, 1.1), (5.0, 5.0, 0.7, 1.1)):
        cloud(p, on(x, y, off), r)
    glitter(p, (on(-3.0, 13.8, 1.8), on(3.8, 8.0, 2.2), on(0.8, 14.8, 1.8), on(-5.0, 11.6, 1.4), on(5.2, 12.2, 1.6)), "#ff9cf0")
    return p


PIECES = {
    "peleryna_bohatera": (hero_cape, "cape"),
    "peleryna_ognista": (lava_cape, "cape"),
    "peleryna_nietoperza": (vampire_cape, "cape"),
    "peleryna_balwanka": (snowman_cape, "cape"),
    "peleryna_krolewska": (king_cape, "cape"),
    "peleryna_gwiezdna": (star_cape, "cape"),
    "peleryna_kresu": (ender_cape, "cape"),
    "peleryna_teczowa": (streamer_cape, "cape"),
}
JOINTS = {name: CAPE_JOINTS for name in PIECES}
