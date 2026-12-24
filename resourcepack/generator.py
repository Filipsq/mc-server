#!/usr/bin/env python3
"""Builds the mchosting.pl server resource pack: the game menu look, Łowcy Okazów weapons and the
mcoin shop with its cosmetics.

Everything is drawn here, nothing is copied from Minecraft or other games. Run:
    python3 resourcepack/generator.py
It writes resourcepack/pack/ (the pack as files, kept in git) and resourcepack/build/mchosting-pack.zip.
With --zip-only it only packs resourcepack/pack/ again (the deploy workflow does that).
"""
import legendy
import forest
import glob
import hashlib
import json
import math
import os
import random
import shutil
import sys
import zipfile

try:
    from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageOps
except ImportError:  # --zip-only needs no drawing, so the deploy workflow needs no Pillow
    Image = ImageDraw = ImageFilter = ImageFont = ImageOps = None

from animals import ANIMALS, SHAPES  # noqa: E402  (next to this file)

ROOT = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(ROOT, "pack")
ZIP = os.path.join(ROOT, "build", "mchosting-pack.zip")
NS = os.path.join(OUT, "assets", "mchosting")
FONT_BOLD = "arialbd.ttf" if os.name == "nt" else "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

# Resource pack version of Minecraft 26.3 is 97.1; accept the whole 26.x line around it.
MIN_FORMAT = 90
MAX_FORMAT = 110


def hexrgb(value, alpha=255):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def save(image, *parts):
    path = os.path.join(NS, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path, optimize=True)


def write_json(data, *parts, base=None, compact=False):
    path = os.path.join(base or NS, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        if compact:
            json.dump(data, f, separators=(",", ":"), ensure_ascii=False)
        else:
            json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def font(size):
    return ImageFont.truetype(FONT_BOLD, size)


# ---------------------------------------------------------------------------------------------
# Weapons of Łowcy Okazów. Same ids as the Weapon enum (lower case).

WEAPONS = [
    # id, kind, colors (light, dark), theme
    ("luk_mysliwego", "bow", "#c8a165", "#8a6a3d", "wood"),
    ("luk_cisowy", "bow", "#d9b77a", "#6f8f3d", "leaf"),
    ("kusza_traperska", "crossbow", "#b0b0b0", "#7a5230", "wood"),
    ("luk_elfi", "bow", "#9dff8a", "#2fbf71", "leaf"),
    ("kusza_straznika", "crossbow", "#e0e0ff", "#6a7bff", "steel"),
    ("luk_plomieni", "bow", "#ffd23f", "#ff4b1f", "fire"),
    ("kusza_burzy", "crossbow", "#9ee7ff", "#3b6bff", "storm"),
    ("luk_mrozu", "bow", "#ffffff", "#7fd8ff", "ice"),
    ("luk_dusz", "bow", "#7ff6ff", "#1f7f9a", "soul"),
    ("kusza_endu", "crossbow", "#e8b3ff", "#6b2fbf", "end"),
    ("luk_smoka", "bow", "#ff6bf0", "#4a0f6b", "dragon"),
    ("luk_gwiazd", "bow", "#fff7a8", "#ff7af5", "star"),
    ("pistolet", "gun", "#d0d0d0", "#5a5a5a", "steel"),
    ("rewolwer", "gun", "#ffd88a", "#b5651d", "fire"),
    ("karabin", "gun", "#9effc2", "#1f8f5a", "toxic"),
    ("snajperka", "gun", "#8ad8ff", "#b45cff", "cosmic"),
    ("strzelba_burzy", "gun", "#c9f0ff", "#2a5bd7", "storm"),
    ("luk_feniksa", "bow", "#ffe08a", "#ff3d00", "fire"),
    ("kusza_otchlani", "crossbow", "#b388ff", "#3a0070", "end"),
    ("dzialo_gwiezdne", "gun", "#fff7a8", "#7a5cff", "star"),
    ("trojzab_glebin", "trident", "#7fffd4", "#0a6d9c", "ocean"),
    ("trojzab_sztormu", "trident", "#e0f7ff", "#4a2fd0", "storm"),
]

# Glow colours of each theme, animated from first to last.
THEMES = {
    "wood": None,
    "leaf": ["#b6ff7a", "#5fd35f"],
    "steel": ["#cfe0ff", "#8fa8ff"],
    "fire": ["#fff27a", "#ffb02e", "#ff5a1f", "#d81e05"],
    "storm": ["#ffffff", "#9ee7ff", "#4f8bff"],
    "ice": ["#ffffff", "#c8f4ff", "#7fd8ff"],
    "soul": ["#bffcff", "#3fe0f0", "#1f9fb8"],
    "end": ["#f2d6ff", "#c070ff", "#7a2fd0"],
    "dragon": ["#ffc2fa", "#ff6bf0", "#a020c0"],
    "star": ["#fffbd0", "#ffe25a", "#ff9af5", "#8ad8ff"],
    "toxic": ["#e8ffb0", "#7dff5a", "#1fbf5a"],
    "cosmic": ["#ffffff", "#8ad8ff", "#b45cff", "#ff7af5"],
    "ocean": ["#e0fffb", "#7fffd4", "#1fa0c0"],
}

S = 32  # weapon texture size
FRAMES = 8  # animation frames of glowing weapons


def px(draw, x, y, color):
    if 0 <= x < S and 0 <= y < S:
        draw.point((x, y), fill=color)


def line(draw, a, b, color, width=1):
    (x0, y0), (x1, y1) = a, b
    steps = max(round(abs(x1 - x0)), round(abs(y1 - y0)), 1)
    for i in range(steps + 1):
        x = round(x0 + (x1 - x0) * i / steps)
        y = round(y0 + (y1 - y0) * i / steps)
        for dx in range(width):
            for dy in range(width):
                px(draw, x + dx, y + dy, color)


def outline(image, color=(20, 14, 10, 255)):
    """Dark one-pixel outline around everything drawn, like hand-made item sprites."""
    src = image.load()
    out = image.copy()
    dst = out.load()
    for y in range(S):
        for x in range(S):
            if src[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < S and 0 <= ny < S and src[nx, ny][3] > 0:
                        dst[x, y] = color
                        break
    return out


def bow_limb_points():
    """The bow arc: from top-left to bottom-right, bulging to the top-right (arrows fly that way)."""
    points = []
    for i in range(41):
        t = i / 40
        # Straight chord from (4,4) to (27,27); bulge along the normal (1,-1).
        x = 4 + 23 * t
        y = 4 + 23 * t
        bulge = math.sin(math.pi * t) * 9.5
        points.append((round(x + bulge * 0.7071), round(y - bulge * 0.7071)))
    return points


def draw_bow(light, dark, pull, theme, level=0):
    image = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    points = bow_limb_points()
    # String: tips pulled back towards bottom-left with the arrow.
    tip_a, tip_b = (4, 4), (27, 27)
    nock = (round(15.5 - pull * 2.4), round(15.5 + pull * 2.4))
    string = (235, 235, 225, 255) if theme not in ("fire", "dragon") else (255, 230, 170, 255)
    line(draw, tip_a, nock, string)
    line(draw, nock, tip_b, string)
    # Limbs, two pixels thick, shaded from light to dark.
    for i, (x, y) in enumerate(points):
        t = i / (len(points) - 1)
        color = mix(hexrgb(light), hexrgb(dark), abs(t - 0.5) * 2)
        px(draw, x, y, color)
        px(draw, x + 1, y, mix(color, (0, 0, 0, 255), 0.25))
        px(draw, x, y + 1, mix(color, (0, 0, 0, 255), 0.25))
        if level >= 2:  # better bows have thicker limbs
            px(draw, x + 1, y - 1, mix(color, (255, 255, 255, 255), 0.25))
    if level >= 3:
        # Blades along the back of the bow, longer towards the middle.
        accent = hexrgb(light)
        for i in range(7, 34, 6):
            x, y = points[i]
            length = 2 + round(math.sin(math.pi * i / 40) * (level - 1))
            for step in range(2, 2 + length):
                px(draw, x + step, y - step, mix(accent, hexrgb(dark), step / (length + 2)))
    # Grip in the middle.
    gx, gy = points[20]
    for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1), (-1, 1), (1, -1)):
        px(draw, gx + dx, gy + dy, (90, 50, 30, 255))
    colors = THEMES.get(theme)
    if level >= 1 and colors:  # a gem in the grip
        gem = hexrgb(colors[0])
        for dx, dy in ((1, 0), (0, 1), (1, 1)):
            px(draw, gx + dx, gy + dy, gem if (dx, dy) != (1, 1) else hexrgb(colors[-1]))
    # Decorations by theme: spikes or crystals at the tips.
    if level >= 1:
        decorate_tips(draw, points, theme, light)
    if pull > 0:
        draw_arrow(draw, nock, pull, theme, light)
    return outline(image)


def decorate_tips(draw, points, theme, light):
    tips = [points[2], points[-3]]
    accent = hexrgb(light)
    if theme in ("fire", "dragon", "end", "ice", "soul", "star", "storm"):
        for (x, y) in tips:
            for dx, dy in ((0, -1), (1, -1), (1, 0), (-1, -1), (0, -2)):
                px(draw, x + dx, y + dy, accent)
    if theme == "star":
        x, y = points[20]
        for dx, dy in ((2, -2), (3, -3), (4, -2), (3, -1), (2, -4)):
            px(draw, x + dx, y + dy, (255, 247, 168, 255))


def draw_arrow(draw, nock, pull, theme, light):
    head = hexrgb(light) if theme != "wood" else (200, 200, 210, 255)
    shaft = (160, 120, 80, 255)
    length = 12 + pull * 2
    sx, sy = nock
    ex, ey = sx + length * 0.7071, sy - length * 0.7071
    line(draw, (sx, sy), (round(ex), round(ey)), shaft)
    for dx, dy in ((0, 0), (1, 0), (0, 1), (1, -1), (-1, 1), (1, 1)):
        px(draw, round(ex) + dx, round(ey) + dy - 1, head)
    for dx, dy in ((-1, 0), (0, 1), (-1, 1)):
        px(draw, sx + dx, sy + dy, (240, 240, 240, 255))


def draw_crossbow(light, dark, state, theme, level=0):
    """state: 0..2 pulling, 3 charged (arrow), 4 charged (rocket)."""
    image = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    stock_from, stock_to = (4, 27), (22, 9)
    line(draw, stock_from, stock_to, hexrgb(dark), 2)
    line(draw, (5, 26), (8, 29), (90, 55, 30, 255), 2)  # butt
    line(draw, (11, 21), (13, 24), (70, 45, 25, 255), 1)  # trigger
    # Limbs across the front, perpendicular to the stock, bent forward.
    for i in range(25):
        t = i / 24
        x = 12 + 17 * t
        y = 4 + 17 * t
        bend = math.sin(math.pi * t) * 4.5
        color = mix(hexrgb(light), hexrgb(dark), abs(t - 0.5) * 2)
        px(draw, round(x + bend * 0.7071), round(y - bend * 0.7071), color)
        px(draw, round(x + bend * 0.7071) + 1, round(y - bend * 0.7071), mix(color, (0, 0, 0, 255), 0.3))
    pull = min(state, 2) if state < 3 else 3
    nock = (round(18 - pull * 1.6), round(15 + pull * 1.6))
    line(draw, (12, 4), nock, (235, 235, 225, 255))
    line(draw, nock, (29, 21), (235, 235, 225, 255))
    if state == 3:
        line(draw, nock, (26, 7), (190, 150, 100, 255))
        for dx, dy in ((0, 0), (1, 0), (0, 1)):
            px(draw, 26 + dx, 6 + dy, hexrgb(light))
    if state == 4:
        line(draw, nock, (25, 8), (210, 40, 40, 255), 2)
    colors = THEMES.get(theme)
    if level >= 1:
        decorate_tips(draw, [(12, 4), (12, 4), (12, 4), (29, 21), (29, 21), (29, 21)], theme, light)
    if level >= 1 and colors:  # a gem on the stock
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            px(draw, 14 + dx, 16 + dy, hexrgb(colors[0] if dx == dy else colors[-1]))
    if level >= 3:  # blades along the limbs
        accent = hexrgb(light)
        for i in (4, 9, 15, 20):
            t = i / 24
            x, y = round(12 + 17 * t + 3), round(4 + 17 * t - 3)
            for step in range(level - 1):
                px(draw, x + step, y - step, mix(accent, hexrgb(dark), step / level))
    return outline(image)


def draw_gun(light, dark, name, theme):
    """Drawn pointing right at 8x size, then turned 45 degrees so it points to the top-right like
    tools do (the hand holds the grip at the bottom-left), and scaled down to pixels."""
    k = 8
    big = Image.new("RGBA", (S * k, S * k), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    body, shine = hexrgb(dark), hexrgb(light)
    metal = mix(body, (30, 30, 36, 255), 0.45)
    grip = (82, 52, 32, 255)
    r = lambda x0, y0, x1, y1, c: d.rectangle((x0 * k, y0 * k, x1 * k - 1, y1 * k - 1), fill=c)
    poly = lambda pts, c: d.polygon([(x * k, y * k) for x, y in pts], fill=c)
    if name in ("pistolet", "rewolwer"):
        length = 23 if name == "pistolet" else 25
        r(5, 11, length, 16, body)  # slide / barrel
        r(5, 11, length, 12, shine)  # top shine
        r(length, 12, length + 2, 15, metal)  # muzzle
        r(7, 16, 19, 18, metal)  # frame
        poly([(8, 17), (13, 17), (11, 27), (6, 27)], grip)
        d.arc((12 * k, 15 * k, 17 * k, 21 * k), 0, 180, fill=metal, width=k)
        if name == "rewolwer":
            d.ellipse((11 * k, 9.5 * k, 18 * k, 17.5 * k), fill=shine, outline=metal, width=k)
            d.ellipse((13.5 * k, 12 * k, 15.5 * k, 14.5 * k), fill=metal)
        else:
            for x in range(9, 16, 2):
                r(x, 12, x + 1, 15, metal)  # grip lines on the slide
    else:
        long = name == "snajperka"
        end = 30 if long else 28
        r(2, 13, 10, 18, grip)  # stock
        poly([(2, 13), (6, 13), (4, 21), (1, 21)], grip)
        r(9, 12, 22, 17, body)  # body
        r(9, 12, 22, 13, shine)
        r(22, 13, end, 15, metal)  # barrel
        r(22, 13, end, 14, shine)
        poly([(12, 17), (16, 17), (14, 24), (10, 24)], grip)  # grip
        r(16, 17, 19, 21, metal)  # magazine
        if long:
            r(11, 8, 21, 11, metal)  # scope
            r(10, 7, 12, 12, shine)
            r(20, 7, 22, 12, shine)
            r(12, 9, 20, 10, (120, 220, 255, 255))
    # Glowing core in the theme colour.
    colors = THEMES.get(theme)
    if colors:
        core = hexrgb(colors[len(colors) // 2])
        d.rounded_rectangle((12 * k, 13.5 * k, 18 * k, 15 * k), radius=k // 2, fill=core)
    turned = big.rotate(45, resample=Image.BICUBIC, center=(S * k / 2, S * k / 2), expand=True)
    # Make the gun as big as the picture allows (turned, it would only use the middle).
    box = turned.getbbox()
    turned = turned.crop(box)
    fit = (S - 2) / max(turned.width, turned.height)
    small_gun = turned.resize((max(1, round(turned.width * fit)), max(1, round(turned.height * fit))), Image.BOX)
    small = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    small.paste(small_gun, ((S - small_gun.width) // 2, (S - small_gun.height) // 2))
    pixels = small.load()
    for y in range(S):
        for x in range(S):
            c = pixels[x, y]
            pixels[x, y] = (c[0], c[1], c[2], 255) if c[3] >= 110 else (0, 0, 0, 0)
    return outline(small)


def tier(index):
    """How grand a weapon looks, from its place in the shop: 0 plain wood ... 4 blazing."""
    return min(4, index // 4)


def draw_trident(light, dark, theme):
    """A trident pointing to the top-right like swords and tools: shaft from the bottom-left,
    three barbed prongs at the top-right."""
    image = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    shine, body = hexrgb(light), hexrgb(dark)
    metal = mix(body, (30, 30, 40, 255), 0.35)
    # Shaft, two pixels wide, light on top.
    for i in range(19):
        x, y = 4 + i, 27 - i
        px(draw, x, y, mix(body, metal, i / 18))
        px(draw, x + 1, y, mix(shine, body, 0.5))
    # Grip wraps and a gem at the end of the shaft.
    for i in (4, 6, 8):
        px(draw, 4 + i, 27 - i, (70, 45, 30, 255))
        px(draw, 5 + i, 27 - i, (110, 75, 45, 255))
    colors = THEMES.get(theme) or [light]
    for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
        px(draw, 2 + dx, 28 + dy, hexrgb(colors[0] if dx == dy else colors[-1]))
    # Crossbar across the shaft, then three prongs.
    line(draw, (15, 7), (25, 17), metal, 2)
    line(draw, (16, 7), (25, 16), shine)
    prongs = [((15, 7), 5), ((20, 12), 9), ((25, 17), 5)]
    for (x, y), length in prongs:
        for step in range(length):
            px(draw, x + step, y - step, shine if step < length - 2 else mix(shine, (255, 255, 255, 255), 0.5))
        tip_x, tip_y = x + length, y - length
        # Barbs: a hook on each side of the tip.
        px(draw, tip_x, tip_y, (255, 255, 255, 255))
        px(draw, tip_x - 2, tip_y + 1, shine)
        px(draw, tip_x - 1, tip_y + 2, shine)
    return outline(image)


def glow_frames(base, theme, seed, level):
    """Animated aura, sparks and (for the best weapons) flames around the weapon in the theme's
    colours. The first weapons (level 0) do not glow at all."""
    colors = THEMES.get(theme)
    if not colors or level == 0:
        return [base]
    rnd = random.Random(seed)
    palette = [hexrgb(c) for c in colors]
    alpha = base.split()[3]
    halo_size = 3 if level < 3 else 5
    halo_strength = (0.25, 0.4, 0.5, 0.6, 0.7)[level]
    sparks = [(rnd.randrange(S), rnd.randrange(S), rnd.randrange(FRAMES)) for _ in range((0, 8, 20, 32, 48)[level])]
    # Flames lick up from the top edge of the weapon.
    pixels = alpha.load()
    tops = [(x, y) for y in range(1, S) for x in range(S) if pixels[x, y] > 0 and pixels[x, y - 1] == 0]
    flames = []
    if level >= 3:
        rnd.shuffle(tops)
        flames = [(x, y, rnd.randrange(FRAMES), rnd.randint(2, 2 + level)) for (x, y) in tops[: 6 + 4 * level]]
    frames = []
    for f in range(FRAMES):
        phase = (math.sin(2 * math.pi * f / FRAMES) + 1) / 2
        aura = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        glow_color = mix(palette[0], palette[-1], phase)
        halo = Image.new("RGBA", (S, S), glow_color[:3] + (0,))
        strength = halo_strength * (0.6 + 0.4 * phase)
        halo.putalpha(alpha.filter(ImageFilter.MaxFilter(halo_size)).point(lambda a: int(a * strength)))
        aura = Image.alpha_composite(aura, halo)
        frame = Image.alpha_composite(aura, base)
        draw = ImageDraw.Draw(frame)
        for (x, y, start, tall) in flames:
            height = 1 + (f + start) % tall
            for h in range(1, height + 1):
                yy = y - h
                if 0 <= yy < S and pixels[x, yy] == 0:
                    draw.point((x, yy), fill=palette[min(h - 1, len(palette) - 1)])
        for (x, y, start) in sparks:
            age = (f - start) % FRAMES
            if age < 3 and pixels[x, y] == 0:
                rise = age if theme in ("fire", "dragon", "toxic") or level >= 3 else -age if theme in ("ice", "soul") else 0
                color = palette[min(age, len(palette) - 1)]
                yy = y - rise
                if 0 <= yy < S:
                    draw.point((x, yy), fill=color)
        # Theme tint on the weapon itself, pulsing.
        tint = Image.new("RGBA", (S, S), palette[len(palette) // 2][:3] + (0,))
        tint.putalpha(alpha.point(lambda a: int(a * 0.06 * level * phase)))
        frames.append(Image.alpha_composite(frame, tint))
    return frames


def save_weapon_texture(frames, name):
    if len(frames) == 1:
        save(frames[0], "textures", "item", "lowy", name + ".png")
        return
    sheet = Image.new("RGBA", (S, S * len(frames)), (0, 0, 0, 0))
    for i, frame in enumerate(frames):
        sheet.paste(frame, (0, S * i))
    save(sheet, "textures", "item", "lowy", name + ".png")
    write_json({"animation": {"frametime": 2, "interpolate": True}},
               "textures", "item", "lowy", name + ".png.mcmeta")


def model(parent, texture, *path):
    *folders, name = path
    write_json({"parent": parent, "textures": {"layer0": texture}}, "models", "item", *folders, name + ".json")


# Display of the vanilla bow and crossbow (and the defaults of flat items for the rest), so our
# weapons sit in the hand exactly like Minecraft's. The textures are drawn in the same direction
# as vanilla ones: bows with the tips top-right and bottom-left, crossbows and guns pointing to
# the top-left.
ITEM_DISPLAY = {
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}
BOW_DISPLAY = dict(ITEM_DISPLAY, **{
    "thirdperson_righthand": {"rotation": [-80, 260, -40], "translation": [-1, -2, 2.5], "scale": [0.9, 0.9, 0.9]},
    "thirdperson_lefthand": {"rotation": [-80, -280, 40], "translation": [-1, -2, 2.5], "scale": [0.9, 0.9, 0.9]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
})
# Swords and tools (handheld): the trident is drawn like them, pointing to the top-right.
HANDHELD_DISPLAY = dict(ITEM_DISPLAY, **{
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
})
# Guns are drawn like tools (barrel to the top-right), but in first person they are rolled so the
# barrel points straight ahead, not up like a sword (Fiq: guns were held upright). The turn about Y
# is the opposite of a sword's: with a sword's -90 the barrel pointed back at the player and the
# hand held the end of the stock (Fiq, 13.12). With +90 the barrel points away and the grip down.
GUN_DISPLAY = dict(HANDHELD_DISPLAY, **{
    "firstperson_righthand": {"rotation": [0, 90, -42], "translation": [1.13, 2.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, -90, 42], "translation": [1.13, 2.2, 1.13], "scale": [0.68, 0.68, 0.68]},
})
CROSSBOW_DISPLAY = dict(ITEM_DISPLAY, **{
    "thirdperson_righthand": {"rotation": [-90, 0, -60], "translation": [2, 0.1, -3], "scale": [0.9, 0.9, 0.9]},
    "thirdperson_lefthand": {"rotation": [-90, 0, 30], "translation": [2, 0.1, -3], "scale": [0.9, 0.9, 0.9]},
    "firstperson_righthand": {"rotation": [-90, 0, -55], "translation": [1.13, 3.2, 1.13],
                              "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [-90, 0, 35], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
})

# Thickness of the weapon in model units (vanilla flat items are 1) and the light it gives off.
DEPTH = (1.0, 1.25, 1.5, 2.0, 2.5)
LIGHT = (0, 0, 7, 12, 15)


def depth_map(image, level):
    """Thickness of every pixel: the better the weapon, the thicker, rounded towards the middle."""
    alpha = image.split()[3].point(lambda a: 255 if a > 0 else 0)
    inner = alpha.filter(ImageFilter.MinFilter(3))
    core = inner.filter(ImageFilter.MinFilter(3))
    a, i, c = alpha.load(), inner.load(), core.load()
    base = DEPTH[level]
    bump = 0.5 if level >= 2 else 0.0
    depths = {}
    for y in range(S):
        for x in range(S):
            if a[x, y]:
                depths[(x, y)] = base + (bump if i[x, y] else 0) + (bump if c[x, y] and level >= 3 else 0)
    return depths


def r3(value):
    return round(value, 3)


def voxel_elements(image, level):
    """One box per horizontal run of pixels of the same thickness, so the weapon is solid 3D."""
    depths = depth_map(image, level)
    unit = 16 / S
    light = LIGHT[level]
    elements = []
    for y in range(S):
        x = 0
        while x < S:
            d = depths.get((x, y))
            if d is None:
                x += 1
                continue
            end = x
            while end + 1 < S and depths.get((end + 1, y)) == d:
                end += 1
            u0, u1 = x * unit, (end + 1) * unit
            v0, v1 = y * unit, (y + 1) * unit
            faces = {
                "south": {"uv": [u0, v0, u1, v1], "texture": "#layer0"},
                "north": {"uv": [u1, v0, u0, v1], "texture": "#layer0"},
                "up": {"uv": [u0, v0, u1, v0 + unit], "texture": "#layer0"},
                "down": {"uv": [u0, v1 - unit, u1, v1], "texture": "#layer0"},
                "west": {"uv": [u0, v0, u0 + unit, v1], "texture": "#layer0"},
                "east": {"uv": [u1 - unit, v0, u1, v1], "texture": "#layer0"},
            }
            element = {
                "from": [r3(u0), r3(16 - v1), r3(8 - d / 2)],
                "to": [r3(u1), r3(16 - v0), r3(8 + d / 2)],
                "faces": {k: {"uv": [r3(n) for n in f["uv"]], "texture": f["texture"]} for k, f in faces.items()},
            }
            if light:
                element["light_emission"] = light
            elements.append(element)
            x = end + 1
    return elements


def model3d(base, texture, display, level, glowing, *path):
    """A solid 3D item model of the drawn weapon. The aura and sparks of glowing weapons stay on a
    flat sheet through the middle, so they shine around the weapon."""
    *folders, name = path
    elements = voxel_elements(base, level)
    if glowing:
        sheet = {"from": [0, 0, 8], "to": [16, 16, 8], "faces": {
            "south": {"uv": [0, 0, 16, 16], "texture": "#layer0"},
            "north": {"uv": [16, 0, 0, 16], "texture": "#layer0"},
        }}
        if LIGHT[level]:
            sheet["light_emission"] = LIGHT[level]
        elements.append(sheet)
    data = {
        "textures": {"layer0": texture, "particle": texture},
        "gui_light": "front",
        "display": display,
        "elements": elements,
    }
    write_json(data, "models", "item", *folders, name + ".json", compact=True)


def weapons():
    for index, (name, kind, light, dark, theme) in enumerate(WEAPONS):
        tex = "mchosting:item/lowy/"
        level = tier(index)

        def weapon(base, suffix, seed, display, flip=True):
            if flip:
                base = ImageOps.mirror(base)  # drawn the other way round than vanilla items
            frames = glow_frames(base, theme, seed, level)
            save_weapon_texture(frames, name + suffix)
            model3d(base, tex + name + suffix, display, level, len(frames) > 1, "lowy", name + suffix)

        if kind == "bow":
            for pull in range(4):
                suffix = "" if pull == 0 else f"_pulling_{pull - 1}"
                weapon(draw_bow(light, dark, pull, theme, level), suffix, index * 10 + pull, BOW_DISPLAY)
            ref = lambda s: {"type": "minecraft:model", "model": f"mchosting:item/lowy/{name}{s}"}
            definition = {"model": {
                "type": "minecraft:condition", "property": "minecraft:using_item",
                "on_false": ref(""),
                "on_true": {
                    "type": "minecraft:range_dispatch", "property": "minecraft:use_duration", "scale": 0.05,
                    "fallback": ref("_pulling_0"),
                    "entries": [{"threshold": 0.65, "model": ref("_pulling_1")},
                                {"threshold": 0.9, "model": ref("_pulling_2")}],
                },
            }}
        elif kind == "crossbow":
            names = ["_pulling_0", "_pulling_1", "_pulling_2", "_arrow", "_firework"]
            weapon(draw_crossbow(light, dark, 0, theme, level), "", index * 10, CROSSBOW_DISPLAY)
            for state, suffix in enumerate(names):
                weapon(draw_crossbow(light, dark, state, theme, level), suffix, index * 10 + state + 1, CROSSBOW_DISPLAY)
            ref = lambda s: {"type": "minecraft:model", "model": f"mchosting:item/lowy/{name}{s}"}
            definition = {"model": {
                "type": "minecraft:select", "property": "minecraft:charge_type",
                "cases": [{"when": "arrow", "model": ref("_arrow")},
                          {"when": "rocket", "model": ref("_firework")}],
                "fallback": {
                    "type": "minecraft:condition", "property": "minecraft:using_item",
                    "on_false": ref(""),
                    "on_true": {
                        "type": "minecraft:range_dispatch", "property": "minecraft:crossbow/pull",
                        "fallback": ref("_pulling_0"),
                        "entries": [{"threshold": 0.58, "model": ref("_pulling_1")},
                                    {"threshold": 1.0, "model": ref("_pulling_2")}],
                    },
                },
            }}
        elif kind == "trident":
            weapon(draw_trident(light, dark, theme), "", index * 10, HANDHELD_DISPLAY, flip=False)
            definition = {"model": {"type": "minecraft:model", "model": f"mchosting:item/lowy/{name}"}}
        else:
            # Held like a tool, barrel straight ahead in first person (GUN_DISPLAY).
            weapon(draw_gun(light, dark, name, theme), "", index * 10, GUN_DISPLAY, flip=False)
            definition = {"model": {"type": "minecraft:model", "model": f"mchosting:item/lowy/{name}"}}
        write_json(definition, "items", "lowy", name + ".json")


# ---------------------------------------------------------------------------------------------
# The game menu. A chest of 6 rows whose title is drawn with the font mchosting:menu: a dark
# background over the whole window, a header for the open tab and a picture for each game tile.
# Characters must match pl.mchosting.server.hub.MenuGlyphs.

# The background is drawn at twice the size and cut into four quarters, because a font glyph must
# fit in the game's 256x256 font sheet: top-left, top-right, bottom-left, bottom-right.
BG_PARTS = ["\ue008", "\ue009", "\ue00a", "\ue00b"]
GLYPH_MAX = 256
HEADERS = {"polecane": "", "popularne": "", "wszystkie": ""}
# Game pictures, 3 slots wide and 2 high. Tile kinds in this order; the picture of kind i in tile
# row r is U+E010 + 0x10*r + i. Rows: two in the chest, two over the player's inventory (the hub
# lends it to the menu while it is open).
TILES = ["LOWY", "SPLEEF", "TNT_RUN", "PARKOUR", "DUELS", "UNKNOWN", "SMECZ", "LEGENDY", "LAS", "LAS_BUDOWA"]
TILE_ROW_TOPS = [35, 71, 138, 176]
TILE_W, TILE_H = 54, 36  # pixels in the window
TILE = TILE_H
HEADER_TOP = 111  # in the bottom chest row, between the tab buttons and the close button
HI = 4  # textures are drawn this many times larger than they show, so they stay sharp


def ascent_for(top):
    """The container title is drawn at y=6; a glyph's top lands at 6 + 7 - ascent."""
    return 13 - top


def rounded(draw, box, radius, fill, outline_color=None, width=1):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline_color, width=width)


def background():
    w, h = 176, 222
    image = Image.new("RGBA", (w * HI, h * HI), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    s = lambda v: v * HI
    rounded(d, (0, 0, s(w) - 1, s(h) - 1), s(5), (24, 26, 31, 255), (58, 62, 72, 255), HI)
    # Friends row: circles under the heads, "+" circle for adding friends.
    for col in range(8):
        cx, cy = 7 + 18 * col + 9, 17 + 9
        r = 8.5
        d.ellipse((s(cx - r), s(cy - r), s(cx + r), s(cy + r)), fill=(44, 47, 55, 255),
                  outline=(70, 75, 88, 255), width=2)
    cx, cy = 16, 26
    d.line((s(cx - 4), s(cy), s(cx + 4), s(cy)), fill=(235, 238, 245, 255), width=s(1) + 2)
    d.line((s(cx), s(cy - 4), s(cx), s(cy + 4)), fill=(235, 238, 245, 255), width=s(1) + 2)
    # Places of the game pictures (seen only where a picture is missing).
    for top in TILE_ROW_TOPS:
        for col in range(3):
            x = 7 + TILE_W * col
            rounded(d, (s(x) + 3, s(top) + 3, s(x + TILE_W) - 4, s(top + TILE_H) - 4), s(3), (33, 36, 43, 255))
    # Bottom chest row: three tab buttons on the left, the close button on the right.
    for col in (0, 1, 2, 8):
        x, y = 7 + 18 * col, 17 + 18 * 5
        rounded(d, (s(x) + 2, s(y) + 2, s(x + 18) - 3, s(y + 18) - 3), s(3), (38, 41, 49, 255), (62, 67, 79, 255), 2)
    return image


def header(text):
    """The tab name; as sharp as fits in a 256 pixel wide glyph."""
    size = 10
    scale = HI
    while int(font(size * scale).getlength(text)) + 4 * scale > GLYPH_MAX and scale > 1:
        scale -= 1
    f = font(size * scale)
    width = int(f.getlength(text)) + 4 * scale
    image = Image.new("RGBA", (width, size * scale), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.text((2 * scale, -1 * scale), text, font=f, fill=(245, 247, 250, 255))
    return image


def gradient(size, top, bottom):
    w, h = size
    image = Image.new("RGBA", size)
    d = ImageDraw.Draw(image)
    for y in range(h):
        d.line((0, y, w, y), fill=mix(hexrgb(top), hexrgb(bottom), y / (h - 1)))
    return image


K = 16  # pictures are drawn this many times larger than they show, then scaled down


def finish_tile(image, name=None, name_color=(255, 255, 255, 255)):
    """Name on a dark band at the bottom, rounded corners, scaled down to the texture size."""
    W, H = image.size
    if name:
        band = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        ImageDraw.Draw(band).rectangle((0, H * 0.74, W, H), fill=(10, 12, 16, 190))
        image = Image.alpha_composite(image, band)
        d = ImageDraw.Draw(image)
        size = int(H * 0.15)
        f = font(size)
        while f.getlength(name) > W * 0.92:
            size -= 2
            f = font(size)
        d.text(((W - f.getlength(name)) / 2, H * 0.87 - size * 0.62), name, font=f, fill=name_color,
               stroke_width=max(2, size // 10), stroke_fill=(0, 0, 0, 255))
    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).rounded_rectangle((K, K, W - K - 1, H - K - 1), radius=H // 8, fill=255)
    image.putalpha(mask)
    return image.resize((W * HI // K, H * HI // K), Image.LANCZOS)


def tile(name, top, bottom, painter):
    """A minigame picture: gradient sky and a square drawing in the middle."""
    W, H = TILE_W * K, TILE_H * K
    image = gradient((W, H), top, bottom)
    square = Image.new("RGBA", (H, H), (0, 0, 0, 0))
    painter(ImageDraw.Draw(square), H)
    image.alpha_composite(square, ((W - H) // 2, 0))
    return finish_tile(image, name)


def tile_lowy():
    """Łowcy Okazów: a glowing golden deer at sunset, a flaming arrow and a 1 in 1000 badge."""
    W, H = TILE_W * K, TILE_H * K
    u = H / 36
    image = gradient((W, H), "#2b1055", "#ff7b39")
    d = ImageDraw.Draw(image)
    # Sun and hills.
    sun = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(sun).ellipse((30 * u, 6 * u, 48 * u, 24 * u), fill=(255, 214, 102, 255))
    image.alpha_composite(sun.filter(ImageFilter.GaussianBlur(3 * u)))
    image.alpha_composite(sun)
    d = ImageDraw.Draw(image)
    d.polygon([(0, 20 * u), (14 * u, 15 * u), (28 * u, 19 * u), (40 * u, 14 * u), (54 * u, 18 * u), (54 * u, 36 * u),
               (0, 36 * u)], fill="#3b1d5e")
    d.polygon([(0, 25 * u), (20 * u, 21 * u), (36 * u, 24 * u), (54 * u, 21 * u), (54 * u, 36 * u), (0, 36 * u)],
              fill="#1e3d2b")
    # Golden deer with a glow (a rare catch).
    deer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    dd = ImageDraw.Draw(deer)
    gold, dark = (255, 205, 60, 255), (190, 130, 20, 255)
    dd.rounded_rectangle((26 * u, 15 * u, 39 * u, 21 * u), radius=2 * u, fill=gold)
    dd.polygon([(37 * u, 16 * u), (40 * u, 10 * u), (43 * u, 10 * u), (43 * u, 13 * u), (40 * u, 17 * u)], fill=gold)
    for x in (27, 30, 35, 38):
        dd.rectangle((x * u, 20 * u, (x + 1.3) * u, 26 * u), fill=dark)
    for sx in (40.5, 42.5):
        dd.line((sx * u, 10 * u, (sx - 1.5) * u, 6 * u), fill=(255, 240, 200, 255), width=int(0.8 * u))
        dd.line(((sx - 1) * u, 8 * u, (sx + 0.8) * u, 6.5 * u), fill=(255, 240, 200, 255), width=int(0.7 * u))
    glow = deer.copy().filter(ImageFilter.GaussianBlur(2.2 * u))
    image.alpha_composite(glow)
    image.alpha_composite(glow)
    image.alpha_composite(deer)
    d = ImageDraw.Draw(image)
    # Flaming arrow from the left.
    for i, color in enumerate(((255, 90, 30, 255), (255, 170, 40, 255), (255, 240, 150, 255))):
        w = (2.4 - i * 0.7) * u
        d.line((2 * u, (9 + i * 0.3) * u, 23 * u, 16 * u), fill=color, width=max(1, int(w)))
    d.polygon([(23 * u, 16 * u), (19.5 * u, 17.2 * u), (20.6 * u, 13.8 * u)], fill="#ffffff")
    # Sparkles.
    for x, y, r in ((24, 6, 0.9), (45, 22, 0.7), (33, 12, 0.6), (49, 8, 0.8), (12, 17, 0.5)):
        d.polygon([(x * u, (y - r * 2) * u), ((x + r * 0.5) * u, y * u), (x * u, (y + r * 2) * u),
                   ((x - r * 0.5) * u, y * u)], fill=(255, 255, 220, 255))
        d.polygon([((x - r * 2) * u, y * u), (x * u, (y + r * 0.5) * u), ((x + r * 2) * u, y * u),
                   (x * u, (y - r * 0.5) * u)], fill=(255, 255, 220, 255))
    # Badge in the corner: 1 in 1000.
    f = font(int(3.6 * u))
    text = "1 na 1000!"
    tw = f.getlength(text)
    d.rounded_rectangle((2 * u, 2 * u, 2 * u + tw + 3 * u, 7.5 * u), radius=2 * u, fill=(220, 30, 60, 255),
                        outline=(255, 255, 255, 255), width=int(0.5 * u))
    d.text((3.5 * u, 2.7 * u), text, font=f, fill=(255, 255, 255, 255))
    # Eye of the deer.
    d.ellipse((41.2 * u, 11.3 * u, 42.2 * u, 12.3 * u), fill=(60, 30, 10, 255))
    return finish_tile(image, "ŁOWCY OKAZÓW", name_color=(255, 222, 89, 255))


def tile_unknown():
    """A game that is not on the server yet: a glowing question mark."""
    W, H = TILE_W * K, TILE_H * K
    u = H / 36
    image = gradient((W, H), "#2a2f3a", "#15181f")
    mark = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    md = ImageDraw.Draw(mark)
    f = font(int(22 * u))
    md.text((W / 2 - f.getlength("?") / 2, 1 * u), "?", font=f, fill=(150, 120, 255, 255))
    image.alpha_composite(mark.filter(ImageFilter.GaussianBlur(2 * u)))
    image.alpha_composite(mark)
    return finish_tile(image, "Wkrótce", name_color=(200, 200, 215, 255))


def paint_spleef(d, big):
    u = big / 48
    for row in range(3):
        for col in range(8):
            if (row, col) in ((1, 3), (2, 5), (1, 6)):
                continue
            x, y = col * 6 * u, (22 + row * 5) * u
            d.rectangle((x, y, x + 6 * u - 2, y + 5 * u - 2), fill="#f5fbff", outline="#c5e3f6")
    d.line((14 * u, 4 * u, 26 * u, 18 * u), fill="#8d6e63", width=int(1.6 * u))
    d.polygon([(26 * u, 18 * u), (31 * u, 17 * u), (29 * u, 23 * u), (24 * u, 21 * u)], fill="#4dd0e1")
    for x, y in ((6, 6), (38, 9), (42, 3), (33, 4)):
        d.ellipse((x * u, y * u, (x + 1.6) * u, (y + 1.6) * u), fill="#ffffff")


def paint_tntrun(d, big):
    u = big / 48
    d.rectangle((14 * u, 6 * u, 34 * u, 26 * u), fill="#e53935")
    d.rectangle((14 * u, 13 * u, 34 * u, 19 * u), fill="#f5f5f5")
    f = font(int(5.5 * u))
    d.text((24 * u - f.getlength("TNT") / 2, 13.3 * u), "TNT", font=f, fill="#212121")
    d.line((24 * u, 6 * u, 26 * u, 2 * u), fill="#5d4037", width=int(u))
    d.ellipse((25 * u, 0, 29 * u, 4 * u), fill="#ffeb3b")
    for i, x in enumerate(range(0, 48, 8)):
        y = 29 + (i % 2) * 3
        d.rectangle((x * u, y * u, (x + 7) * u, (y + 4) * u), fill="#e0c068", outline="#b08a3a")


def paint_parkour(d, big):
    u = big / 48
    for x, y, w in ((2, 30, 9), (14, 24, 7), (25, 18, 7), (36, 11, 9)):
        d.rectangle((x * u, y * u, (x + w) * u, (y + 4) * u), fill="#7e57c2", outline="#4527a0", width=int(u / 2))
    d.arc((6 * u, 8 * u, 40 * u, 40 * u), 200, 330, fill="#ffffff", width=int(u * 0.8))
    d.polygon([(40 * u, 5 * u), (44 * u, 3 * u), (43 * u, 8 * u)], fill="#ffd54f")


def paint_duels(d, big):
    u = big / 48
    for flip in (1, -1):
        cx = 24 * u
        d.line((cx - flip * 14 * u, 30 * u, cx + flip * 12 * u, 4 * u), fill="#eceff1", width=int(2.2 * u))
        d.line((cx - flip * 18 * u, 26 * u, cx - flip * 10 * u, 34 * u), fill="#ffb300", width=int(1.6 * u))
    d.ellipse((20 * u, 14 * u, 28 * u, 22 * u), outline="#ffeb3b", width=int(u))


def paint_las(d, big):
    """Przeklęty Las: a pale crescent moon over spruces, a campfire and fireflies (above the name band)."""
    u = big / 36
    d.ellipse((21 * u, 1.5 * u, 31 * u, 11.5 * u), fill=(236, 244, 214, 255))
    d.ellipse((24.5 * u, 0 * u, 33.5 * u, 9.5 * u), fill=(0, 0, 0, 0))
    spruces = ((5, 27.5, 21, (22, 96, 54, 255)), (31, 27.5, 23, (18, 82, 46, 255)), (12.5, 27.5, 15, (34, 122, 68, 255)))
    for cx, base, h, color in spruces:
        for k in range(3):
            top = base - h + k * h * 0.24
            w = h * 0.13 * (k + 1.4)
            d.polygon([(cx * u, top * u), ((cx - w) * u, (top + h * 0.4) * u), ((cx + w) * u, (top + h * 0.4) * u)],
                      fill=color, outline=(8, 30, 18, 255))
        d.rectangle(((cx - 0.9) * u, (base - 3) * u, (cx + 0.9) * u, base * u), fill=(74, 46, 26, 255))
    # Campfire in the middle, its light on the ground.
    d.ellipse((13 * u, 24.5 * u, 25 * u, 28 * u), fill=(255, 150, 60, 110))
    d.line((15 * u, 26.6 * u, 23 * u, 25 * u), fill=(96, 60, 32, 255), width=int(1.3 * u))
    d.line((15 * u, 25 * u, 23 * u, 26.6 * u), fill=(110, 70, 36, 255), width=int(1.3 * u))
    d.polygon([(15.5 * u, 25.6 * u), (19 * u, 15 * u), (22.5 * u, 25.6 * u)], fill=(255, 104, 24, 255))
    d.polygon([(16.8 * u, 25.6 * u), (19 * u, 18.5 * u), (21.2 * u, 25.6 * u)], fill=(255, 196, 64, 255))
    d.polygon([(18 * u, 25.6 * u), (19 * u, 21.5 * u), (20 * u, 25.6 * u)], fill=(255, 246, 190, 255))
    for x, y in ((10, 13), (26.5, 15), (34, 10), (2.5, 8), (24, 21), (7.5, 21.5)):
        d.ellipse(((x - 0.8) * u, (y - 0.8) * u, (x + 0.8) * u, (y + 0.8) * u), fill=(220, 255, 120, 255))


def paint_smecz(d, big):
    u = big / 48
    # The net across the bottom: two posts, the white tape and a grid.
    d.rectangle((0, 25 * u, 48 * u, 26.2 * u), fill="#ffffff")
    for x in range(0, 49, 3):
        d.line((x * u, 26 * u, x * u, 34 * u), fill="#f5f5f5", width=max(1, int(u / 3)))
    for y in (29, 32):
        d.line((0, y * u, 48 * u, y * u), fill="#f5f5f5", width=max(1, int(u / 3)))
    for x in (1, 46):
        d.rectangle((x * u, 22 * u, (x + 1.5) * u, 36 * u), fill="#3d7bff" if x == 1 else "#ff4a4a")
    # The ball, flying fast to the right, with speed lines behind it.
    for i, y in enumerate((9, 13, 17)):
        d.line(((6 + i * 2) * u, y * u, 17 * u, y * u), fill="#fff3d6", width=int(0.9 * u))
    cx, cy, r = 27 * u, 13 * u, 9 * u
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill="#ffffff", outline="#1e3a8a", width=int(0.8 * u))
    d.arc((cx - r * 1.6, cy - r * 0.2, cx + r * 0.4, cy + r * 1.8), 270, 360, fill="#3d7bff", width=int(1.4 * u))
    d.arc((cx - r * 0.4, cy - r * 1.8, cx + r * 1.6, cy + r * 0.2), 90, 180, fill="#ffc107", width=int(1.4 * u))
    d.arc((cx - r * 0.9, cy - r * 0.9, cx + r * 0.9, cy + r * 0.9), 200, 340, fill="#1e3a8a", width=int(0.8 * u))


def tile_las_budowa():
    """Przeklęty Las while it is a building site: the forest as a broken hologram, its name half decoded."""
    import random

    dice = random.Random(41)
    W, H = TILE_W * K, TILE_H * K
    u = H / 36
    scene = gradient((W, H), "#0a1030", "#0d5a5c")
    square = Image.new("RGBA", (H, H), (0, 0, 0, 0))
    paint_las(ImageDraw.Draw(square), H)
    scene.alpha_composite(square, ((W - H) // 2, 0))
    # A hologram: one cold colour, with strips of the picture knocked sideways.
    grey = scene.convert("L")
    scene = Image.merge("RGBA", (grey.point(lambda v: int(v * 0.22)), grey.point(lambda v: min(255, int(v * 0.95 + 14))),
                                 grey.point(lambda v: min(255, int(v * 0.9 + 44))), Image.new("L", (W, H), 255)))
    for top, height, shift in ((4, 1.6, 3), (9.5, 1, -4), (13, 2.2, 2), (18.5, 1.2, -3)):
        strip = scene.crop((0, int(top * u), W, int((top + height) * u)))
        scene.paste(strip, (int(shift * u), int(top * u)))
    lines = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(lines)
    for y in range(0, 36, 2):
        d.rectangle((0, y * u, W, (y + 0.7) * u), fill=(0, 8, 20, 90))
    for _ in range(9):
        x, y, long = dice.uniform(1, 50), dice.uniform(3, 21), dice.uniform(1.5, 5)
        d.rectangle((x * u, y * u, (x + long) * u, (y + 0.8) * u), fill=dice.choice([(255, 60, 170, 230),
                                                                                    (60, 245, 255, 230)]))
    scene = Image.alpha_composite(scene, lines)
    # The warning tape above, then the dark band with the name.
    d = ImageDraw.Draw(scene)
    d.rectangle((0, 21.5 * u, W, 26 * u), fill="#ffc81e")
    for x in range(-6, 60, 6):
        d.polygon([(x * u, 26 * u), ((x + 3) * u, 26 * u), ((x + 6) * u, 21.5 * u), ((x + 3) * u, 21.5 * u)],
                  fill="#15151a")
    small = font(int(4.4 * u))
    label = "W BUDOWIE"
    wide = small.getlength(label)
    d.rectangle(((W - wide) / 2 - 1.6 * u, 21.5 * u, (W + wide) / 2 + 1.6 * u, 26 * u), fill="#ffc81e")
    d.text(((W - wide) / 2, 21.1 * u), label, font=small, fill="#15151a")
    d.rectangle((0, 26 * u, W, H), fill=(6, 10, 20, 255))
    # The name with some letters still scrambled, and its cyan and pink ghosts.
    name = "Pr#ek!ęty L$s"
    f = font(int(6 * u))
    x, y = (W - f.getlength(name)) / 2, 27 * u
    d.text((x - 0.7 * u, y - 0.3 * u), name, font=f, fill="#ff2fa0")
    d.text((x + 0.7 * u, y + 0.3 * u), name, font=f, fill="#19e6ff")
    for i, letter in enumerate(name):
        broken = letter in "#!$"
        d.text((x + f.getlength(name[:i]), y), letter, font=f, fill="#5dffb0" if broken else "#ffffff")
    return finish_tile(scene)


TILE_LOOKS = {
    "LOWY": tile_lowy,
    "SPLEEF": lambda: tile("Spleef", "#4fc3f7", "#b3e5fc", paint_spleef),
    "TNT_RUN": lambda: tile("TNT Run", "#ff8a65", "#ffe0b2", paint_tntrun),
    "PARKOUR": lambda: tile("Parkour", "#9575cd", "#d1c4e9", paint_parkour),
    "DUELS": lambda: tile("Duels", "#c62828", "#ff8a80", paint_duels),
    "UNKNOWN": tile_unknown,
    "LEGENDY": lambda: tile("Legendy", "#1a104b", "#aa41fc", legendy.crown),
    "SMECZ": lambda: tile("Smecz!", "#ffb02e", "#ff5a3c", paint_smecz),
    "LAS": lambda: tile("Przeklęty Las", "#1c2b66", "#2f8f5b", paint_las),
    "LAS_BUDOWA": tile_las_budowa,
}


def gui_icon(painter):
    big = 128
    image = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    painter(ImageDraw.Draw(image), big)
    return image.resize((32, 32), Image.LANCZOS)


def icon_star(color):
    def paint(d, big):
        c, r1, r2 = big / 2, big * 0.46, big * 0.19
        points = []
        for i in range(10):
            a = -math.pi / 2 + i * math.pi / 5
            r = r1 if i % 2 == 0 else r2
            points.append((c + r * math.cos(a), c + r * math.sin(a)))
        d.polygon(points, fill=color, outline=(30, 30, 30, 255), width=4)
    return paint


def icon_fire(color):
    def paint(d, big):
        d.polygon([(64, 6), (100, 60), (96, 104), (64, 122), (32, 104), (28, 60)], fill=color,
                  outline=(30, 30, 30, 255), width=4)
        d.polygon([(64, 50), (82, 84), (64, 110), (46, 84)], fill=(255, 240, 150, 255))
    return paint


def icon_grid(color):
    def paint(d, big):
        for row in range(2):
            for col in range(2):
                x, y = 12 + col * 56, 12 + row * 56
                d.rounded_rectangle((x, y, x + 48, y + 48), radius=10, fill=color, outline=(30, 30, 30, 255), width=4)
    return paint


def icon_close(d, big):
    d.line((24, 24, 104, 104), fill=(255, 90, 90, 255), width=18)
    d.line((104, 24, 24, 104), fill=(255, 90, 90, 255), width=18)


def gui():
    providers = []
    import menu_art
    bg = menu_art.main_panel(sys.modules[__name__], "menu", background())
    for i, char in enumerate(BG_PARTS):
        x, y = (i % 2) * 176, (i // 2) * 222
        part = bg.crop((x, y, x + 176, y + 222))
        save(part, "textures", "font", "menu", f"background_{i}.png")
        providers.append({"type": "bitmap", "file": f"mchosting:font/menu/background_{i}.png",
                          "height": 111, "ascent": ascent_for(111 * (i // 2)), "chars": [char]})
    titles = {"polecane": "Polecane", "popularne": "Popularne", "wszystkie": "Wszystkie"}
    for key, char in HEADERS.items():
        save(header(titles[key]), "textures", "font", "menu", "header_" + key + ".png")
        providers.append({"type": "bitmap", "file": f"mchosting:font/menu/header_{key}.png",
                          "height": 10, "ascent": ascent_for(HEADER_TOP), "chars": [char]})
    for i, key in enumerate(TILES):
        import tiles3d  # needs Pillow, which --zip-only does not

        image = tiles3d.MENU[key](sys.modules[__name__]) if key in tiles3d.MENU else TILE_LOOKS[key]()
        file = key.lower()
        save(image, "textures", "font", "menu", "tile_" + file + ".png")
        for row, top in enumerate(TILE_ROW_TOPS):
            providers.append({"type": "bitmap", "file": f"mchosting:font/menu/tile_{file}.png",
                              "height": TILE_H, "ascent": ascent_for(top), "chars": [chr(0xE010 + 0x10 * row + i)]})
    # Moving the pen: U+F801.. go left 1, 2, 4 ... 256 pixels, U+F811.. go right.
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    write_json({"providers": providers}, "font", "menu.json")

    # Items that only show a tooltip (game tiles) and our own buttons.
    write_json({"model": {"type": "minecraft:empty"}}, "items", "gui", "blank.json")
    import legendy_gui  # draws with Pillow, which --zip-only does not have

    icons = {
        "tab_polecane": gui_icon(icon_star((255, 214, 64, 255))),
        "tab_polecane_off": gui_icon(icon_star((150, 150, 160, 255))),
        "tab_popularne": gui_icon(icon_fire((255, 112, 40, 255))),
        "tab_popularne_off": gui_icon(icon_fire((150, 150, 160, 255))),
        "tab_wszystkie": gui_icon(icon_grid((90, 200, 255, 255))),
        "tab_wszystkie_off": gui_icon(icon_grid((150, 150, 160, 255))),
        "close": gui_icon(icon_close),
        # The open door: every button that goes back or leaves a game (a cross only closes the window).
        "back": legendy_gui.nav_icon("back"),
    }
    for name, image in icons.items():
        save(image, "textures", "item", "gui", name + ".png")
        model("minecraft:item/generated", "mchosting:item/gui/" + name, "gui", name)
        write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/gui/" + name}},
                   "items", "gui", name + ".json")


# ---------------------------------------------------------------------------------------------
# The mcoin shop (/kosmetyki): a dark window with the shop's name and big section pictures, two by
# two slots like the game menu. Characters must match pl.mchosting.server.kosmetyki.ShopGlyphs.
# Then the cosmetics themselves: wings (flat pictures behind the back) and headwear (small 3D
# models on top of the head). Ids match the Cosmetic enum (lower case).

SHOP_TILES = ["AURY", "SKRZYDLA", "NAKRYCIA", "PETY", "SKRZYNKI", "SLADY", "PETY_LATAJACE", "GLOWA", "REKAWICE", "BUTY"]


# The shop's own layout (pl.mchosting.server.kosmetyki.ShopGlyphs): square tiles of 2x2 slots in
# two rows, so it does not follow the game menu's wide tiles.
SHOP_TILE = 36
SHOP_ROW_A_TOP, SHOP_ROW_B_TOP = 53, 89


def shop_tile(name, top, bottom, painter):
    """A square shop section picture: gradient, a drawing, the name on a band."""
    big = SHOP_TILE * K
    image = gradient((big, big), top, bottom)
    painter(ImageDraw.Draw(image), big)
    return finish_tile(image, name)


def shop_background():
    w, h = 176, 222
    image = Image.new("RGBA", (w * HI, h * HI), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    s = lambda v: v * HI
    rounded(d, (0, 0, s(w) - 1, s(h) - 1), s(5), (24, 26, 31, 255), (58, 62, 72, 255), HI)
    # Banner over the first two rows: purple gradient with the shop's name and a big shard.
    banner = gradient((s(144), s(34)), "#5b2a86", "#2b1640")
    mask = Image.new("L", banner.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, banner.size[0] - 1, banner.size[1] - 1), radius=s(4), fill=255)
    image.paste(banner, (s(7), s(17)), mask)
    d = ImageDraw.Draw(image)
    for i in range(14):  # small sparkles
        rx = random.Random(i).randint(s(10), s(146))
        ry = random.Random(i * 7 + 3).randint(s(19), s(49))
        d.ellipse((rx - 3, ry - 3, rx + 3, ry + 3), fill=(255, 255, 255, 90))
    f = font(s(12))
    d.text((s(12), s(21)), "Sklep mcoin", font=f, fill=(255, 255, 255, 255), stroke_width=4, stroke_fill=(30, 10, 50, 255))
    f2 = font(s(6))
    d.text((s(12), s(38)), "Aury, skrzydła, korony, pety", font=f2, fill=(220, 200, 255, 255))
    shard(d, s(132), s(34), s(13))
    # The mcoin button (slot 8) and the close button (slot 53).
    for x, y in ((7 + 18 * 8, 17), (7 + 18 * 8, 17 + 18 * 5)):
        rounded(d, (s(x) + 2, s(y) + 2, s(x + 18) - 3, s(y + 18) - 3), s(3), (38, 41, 49, 255), (62, 67, 79, 255), 2)
    for row_top in (SHOP_ROW_A_TOP, SHOP_ROW_B_TOP):
        for p in range(4):
            x = 7 + SHOP_TILE * p
            rounded(d, (s(x) + 3, s(row_top) + 3, s(x + SHOP_TILE) - 4, s(row_top + SHOP_TILE) - 4), s(3), (33, 36, 43, 255))
    d.line((s(7), s(127), s(169), s(127)), fill=(48, 52, 61, 255), width=2)
    for top in (138, 156, 174, 196):
        for col in range(9):
            x = 7 + 18 * col
            rounded(d, (s(x) + 2, s(top) + 2, s(x + 18) - 3, s(top + 18) - 3), s(2), (33, 36, 43, 255), (52, 56, 66, 255), 2)
    return image


def shard(d, cx, cy, r, light=(214, 170, 255, 255), dark=(120, 60, 200, 255)):
    """A mcoin crystal: a tall diamond with a bright face."""
    d.polygon([(cx, cy - r), (cx + r * 0.55, cy), (cx, cy + r), (cx - r * 0.55, cy)], fill=dark,
              outline=(40, 15, 70, 255), width=max(2, int(r / 10)))
    d.polygon([(cx, cy - r * 0.85), (cx + r * 0.35, cy), (cx, cy + r * 0.2)], fill=light)


def paint_aury(d, big):
    u = big / 48
    cx, cy = big / 2, big * 0.62
    for i, (color, rx) in enumerate((("#5cff8a", 15), ("#3fa9ff", 12), ("#ff8a1f", 9))):
        ry = rx * 0.32
        d.ellipse((cx - rx * u, cy - ry * u + i * 2 * u, cx + rx * u, cy + ry * u + i * 2 * u),
                  outline=color, width=int(u * 1.4))
    # A blocky person in the middle.
    d.rectangle((cx - 4 * u, cy - 30 * u, cx + 4 * u, cy - 22 * u), fill="#f0c090", outline="#2a1a10", width=int(u * 0.6))
    d.rectangle((cx - 4 * u, cy - 22 * u, cx + 4 * u, cy - 10 * u), fill="#3a7bd5", outline="#10203a", width=int(u * 0.6))
    d.rectangle((cx - 4 * u, cy - 10 * u, cx + 4 * u, cy), fill="#2d2d5a", outline="#10102a", width=int(u * 0.6))
    rnd = random.Random(3)
    for _ in range(26):
        x, y = rnd.uniform(4 * u, big - 4 * u), rnd.uniform(4 * u, big * 0.7)
        c = rnd.choice(["#ffffff", "#5cff8a", "#3fa9ff", "#ffd23f", "#ff8a1f"])
        r = rnd.uniform(0.5, 1.3) * u
        d.rectangle((x - r, y - r, x + r, y + r), fill=c)


def crown_points(cx, base, width, height, spikes=5):
    pts = [(cx - width / 2, base)]
    for i in range(spikes * 2 + 1):
        x = cx - width / 2 + width * i / (spikes * 2)
        y = base - height if i % 2 == 0 else base - height * 0.45
        pts.append((x, y))
    pts.append((cx + width / 2, base))
    return pts


def paint_nakrycia(d, big):
    u = big / 48
    cx = big / 2
    # A glowing halo high up.
    for w, c in ((4.5, (255, 240, 120, 90)), (2.2, (255, 240, 122, 255)), (0.8, (255, 252, 220, 255))):
        d.ellipse((cx - 13 * u, 6 * u, cx + 13 * u, 13 * u), outline=c, width=int(u * w))
    # The orbit below it, with a star and a book flying around.
    for i in range(24):
        a = i * math.pi / 12
        x, y = cx + math.cos(a) * 19 * u, 28 * u + math.sin(a) * 6 * u
        d.ellipse((x - 0.6 * u, y - 0.6 * u, x + 0.6 * u, y + 0.6 * u), fill=(255, 255, 255, 140))
    sx, sy = cx - 15 * u, 30 * u
    d.polygon([(sx, sy - 7 * u), (sx + 1.8 * u, sy - 1.8 * u), (sx + 7 * u, sy), (sx + 1.8 * u, sy + 1.8 * u),
               (sx, sy + 7 * u), (sx - 1.8 * u, sy + 1.8 * u), (sx - 7 * u, sy), (sx - 1.8 * u, sy - 1.8 * u)],
              fill="#f4f8ff", outline="#7a8aa8", width=int(u * 0.6))
    bx, by = cx + 13 * u, 25 * u
    d.rectangle((bx - 6 * u, by - 4.5 * u, bx + 6 * u, by + 4.5 * u), fill="#7a2fb0", outline="#2a0a40",
                width=int(u * 0.7))
    d.rectangle((bx - 0.5 * u, by - 4.5 * u, bx + 0.5 * u, by + 4.5 * u), fill="#e8c860")
    rnd = random.Random(9)
    for _ in range(14):
        x, y = rnd.uniform(big * 0.08, big * 0.92), rnd.uniform(big * 0.05, big * 0.7)
        r = rnd.uniform(0.5, 1.2) * u
        d.polygon([(x, y - 2.5 * r), (x + r, y), (x, y + 2.5 * r), (x - r, y)], fill=(255, 250, 200, 220))


def blocky_ground(d, big, y, color_a, color_b, cell):
    for x in range(0, big, cell):
        for row, yy in enumerate(range(int(y), big, cell)):
            c = color_a if (x // cell + row) % 2 == 0 else color_b
            d.rectangle((x, yy, x + cell - 1, yy + cell - 1), fill=c)


def paint_pety(d, big):
    u = big / 48
    blocky_ground(d, big, big * 0.62, "#6bcf5f", "#5bbf4f", big // 12)
    cx, cy = big / 2, big * 0.42
    # A round yellow chick.
    d.rectangle((cx - 9 * u, cy - 8 * u, cx + 9 * u, cy + 10 * u), fill="#ffe14d", outline="#6b5a00", width=int(u * 0.8))
    d.rectangle((cx - 6 * u, cy - 3 * u, cx - 3 * u, cy), fill="#1a1a1a")
    d.rectangle((cx + 3 * u, cy - 3 * u, cx + 6 * u, cy), fill="#1a1a1a")
    d.rectangle((cx - 2.5 * u, cy + 1 * u, cx + 2.5 * u, cy + 4 * u), fill="#ff9a1f", outline="#6b3a00")
    d.rectangle((cx - 9 * u, cy + 3 * u, cx - 7 * u, cy + 5 * u), fill="#ff9aa8")
    d.rectangle((cx + 7 * u, cy + 3 * u, cx + 9 * u, cy + 5 * u), fill="#ff9aa8")
    for x in (cx - 5 * u, cx + 3 * u):
        d.rectangle((x, cy + 10 * u, x + 2 * u, cy + 13 * u), fill="#ff9a1f")
    for i in range(3):  # hearts
        hx, hy = big * (0.2 + 0.3 * i), big * 0.14 + (i % 2) * 3 * u
        d.ellipse((hx - 2 * u, hy - 1.5 * u, hx, hy + 0.5 * u), fill="#ff4d7a")
        d.ellipse((hx, hy - 1.5 * u, hx + 2 * u, hy + 0.5 * u), fill="#ff4d7a")
        d.polygon([(hx - 2 * u, hy), (hx + 2 * u, hy), (hx, hy + 2.6 * u)], fill="#ff4d7a")


def paint_skrzynki(d, big):
    u = big / 48
    cx, cy = big / 2, big * 0.45
    for i in range(12):  # light rays
        a = i * math.pi / 6
        d.polygon([(cx, cy), (cx + math.cos(a) * big, cy + math.sin(a) * big),
                   (cx + math.cos(a + 0.18) * big, cy + math.sin(a + 0.18) * big)], fill=(255, 230, 140, 70))
    d.rectangle((cx - 14 * u, cy - 4 * u, cx + 14 * u, cy + 12 * u), fill="#a0662d", outline="#3a2210", width=int(u))
    d.rectangle((cx - 14 * u, cy - 11 * u, cx + 14 * u, cy - 3 * u), fill="#b87838", outline="#3a2210", width=int(u))
    for x in (cx - 14 * u, cx + 11 * u):
        d.rectangle((x, cy - 11 * u, x + 3 * u, cy + 12 * u), fill="#ffcc33", outline="#6b4a00")
    d.rectangle((cx - 2.5 * u, cy - 6 * u, cx + 2.5 * u, cy + 1 * u), fill="#ffcc33", outline="#6b4a00", width=int(u * 0.6))
    shard(d, cx + 12 * u, cy - 15 * u, 6 * u)


def paint_slady(d, big):
    u = big / 48
    rnd = random.Random(5)
    for _ in range(40):
        x, y = rnd.uniform(0, big), rnd.uniform(0, big * 0.7)
        d.rectangle((x, y, x + u * 0.5, y + u * 0.5), fill=(255, 255, 255, 160))
    colors = ["#ff4d4d", "#ffa64d", "#fff04d", "#5cff5c", "#4dc3ff", "#b44dff"]
    for i in range(16):  # rainbow trail behind the arrow
        t = i / 15
        x, y = big * (0.12 + 0.55 * t), big * (0.78 - 0.5 * t)
        r = (1 + t * 2.2) * u
        d.ellipse((x - r, y - r, x + r, y + r), fill=colors[i % len(colors)])
    tip = (big * 0.86, big * 0.16)
    tail = (big * 0.6, big * 0.36)
    d.line((tail, tip), fill="#e0c090", width=int(u * 1.6))
    d.polygon([tip, (tip[0] - 6 * u, tip[1] + 1 * u), (tip[0] - 1 * u, tip[1] + 6 * u)], fill="#d0d8e0",
              outline="#303840")
    d.polygon([tail, (tail[0] - 4 * u, tail[1] - 1 * u), (tail[0] - 1 * u, tail[1] - 4 * u)], fill="#ff4d7a")


SHOP_TILE_LOOKS = {
    "AURY": ("Aury", "#3a1f6b", "#140b2a", paint_aury),
    "SKRZYDLA": ("Peleryny", "#2a3a6b", "#0c1230", lambda d, big: paint_peleryny(d, big)),
    "NAKRYCIA": ("Latające ozdoby", "#8a1f3a", "#3a0a1a", paint_nakrycia),
    "PETY": ("Chodzące pety", "#9fe3ff", "#5bb8e8", paint_pety),
    "PETY_LATAJACE": ("Latające pety", "#6a4ab0", "#2a1a5a", lambda d, big: paint_latajace(d, big)),
    "SKRZYNKI": ("Skrzynki", "#5b2a86", "#1f0f33", paint_skrzynki),
    "SLADY": ("Ślady strzałów", "#1a1f4a", "#0a0c1f", paint_slady),
}


# ---- headwear: small 3D models on top of the head ----

HEAD_DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, -2, 0], "scale": [0.9, 0.9, 0.9]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


def band_texture(base, dark, gems, spikes, gem_top=False):
    """Side of a crown, 32x32; the band is the top 20 rows (6 model units tall)."""
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    if spikes:
        d.polygon(crown_points(16, 13, 32, 12, spikes=4), fill=base, outline=dark)
    d.rectangle((0, 12, 31, 19), fill=base, outline=dark)
    d.line((0, 13, 31, 13), fill=mix(hexrgb(base), (255, 255, 255, 255), 0.4))
    for i, c in enumerate(gems):
        x = 4 + i * 8
        d.rectangle((x, 15, x + 2, 17), fill=c, outline=dark)
        if gem_top:
            d.rectangle((x, 2, x + 2, 4), fill=c)
    return image


def halo_texture():
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.ellipse((1, 1, 30, 30), outline=(255, 236, 120, 255), width=4)
    d.ellipse((3, 3, 28, 28), outline=(255, 250, 210, 255), width=1)
    return image


def box(frm, to, faces, texture="#side", uv=(0, 0, 16, 16), rotation=None, light=0):
    element = {"from": frm, "to": to,
               "faces": {f: {"uv": list(uv), "texture": texture} for f in faces}}
    if rotation:
        element["rotation"] = rotation
    if light:
        element["light_emission"] = light
    return element


SIDES = ("north", "south", "east", "west")
BAND_UV = (0, 0, 16, 10)  # top 20 of 32 rows


def voxels(image, depth, light):
    """Solid 3D model of a picture: one box per run of pixels in a row, depth in model units."""
    size = image.size[0]
    unit = 16 / size
    a = image.split()[3].load()
    inner = image.split()[3].filter(ImageFilter.MinFilter(3)).load()
    elements = []
    for y in range(size):
        x = 0
        while x < size:
            if not a[x, y]:
                x += 1
                continue
            thick = depth + (depth * 0.6 if inner[x, y] else 0)
            end = x
            while end + 1 < size and a[end + 1, y] and bool(inner[end + 1, y]) == bool(inner[x, y]):
                end += 1
            u0, u1, v0, v1 = x * unit, (end + 1) * unit, y * unit, (y + 1) * unit
            tex = "#layer0"
            element = {
                "from": [r3(u0), r3(16 - v1), r3(8 - thick / 2)],
                "to": [r3(u1), r3(16 - v0), r3(8 + thick / 2)],
                "faces": {
                    "south": {"uv": [r3(u0), r3(v0), r3(u1), r3(v1)], "texture": tex},
                    "north": {"uv": [r3(u1), r3(v0), r3(u0), r3(v1)], "texture": tex},
                    "up": {"uv": [r3(u0), r3(v0), r3(u1), r3(v0 + unit)], "texture": tex},
                    "down": {"uv": [r3(u0), r3(v1 - unit), r3(u1), r3(v1)], "texture": tex},
                    "west": {"uv": [r3(u0), r3(v0), r3(u0 + unit), r3(v1)], "texture": tex},
                    "east": {"uv": [r3(u1 - unit), r3(v0), r3(u1), r3(v1)], "texture": tex},
                },
            }
            if light:
                element["light_emission"] = light
            elements.append(element)
            x = end + 1
    return elements


# ---- capes: hang from the shoulders and swing back when the player moves (kosmetyki Wearers).
# Drawn as pixel art at 20x32 (twice Minecraft's own 10x16 cape), shaded with colour ramps, then
# doubled into the middle of a square 64x64 texture and built in 3D by voxels(), so cut-out hems
# get real edges.

CAPE_W, CAPE_H = 20, 32
CAPE_PX = 2  # texture pixels per art pixel
CAPE_SIZE = CAPE_H * CAPE_PX  # 64
CAPE_LEFT = (CAPE_SIZE - CAPE_W * CAPE_PX) // 2  # 12


def ramp(*colors):
    return [hexrgb(c) for c in colors]


def pick(r, v):
    """Colour of value v (0 dark .. 1 light) on a ramp."""
    return r[max(0, min(len(r) - 1, int(round(v * (len(r) - 1)))))]


class Art:
    """A 20x32 pixel canvas with the drawing helpers the capes share."""

    def __init__(self):
        self.px = {}

    def set(self, x, y, c):
        if 0 <= x < CAPE_W and 0 <= y < CAPE_H:
            self.px[(int(x), int(y))] = c

    def get(self, x, y):
        return self.px.get((int(x), int(y)))

    def cloth(self, r, seed, light=0.62, fold=0.22, fall=0.38, grain=0.1, folds=2.6):
        """Cloth lit from the top-left: soft vertical folds, darker towards the hem, grainy."""
        rnd = random.Random(seed)
        for y in range(CAPE_H):
            for x in range(CAPE_W):
                v = (light + fold * math.cos((x + 0.5) / CAPE_W * math.pi * 2 * folds / 2 + 0.6)
                     - fall * y / CAPE_H - 0.12 * x / CAPE_W + rnd.uniform(-grain, grain))
                if x in (0, CAPE_W - 1) or y == CAPE_H - 1:
                    v -= 0.2
                self.set(x, y, pick(r, v))

    def collar(self, r, rows=2, studs=None):
        for y in range(rows):
            for x in range(CAPE_W):
                v = 0.8 - 0.35 * y / max(1, rows - 1) - (0.25 if x in (0, CAPE_W - 1) else 0)
                self.set(x, y, pick(r, v))
        if studs:
            for x in range(2, CAPE_W - 1, 4):
                self.set(x, rows // 2, studs)

    def shape(self, cells, r, outline=None):
        """Fill cells with a bevel: light where the edge faces up or left, dark down or right."""
        cells = set(cells)
        for (x, y) in cells:
            up, left = (x, y - 1) not in cells, (x - 1, y) not in cells
            down, right = (x, y + 1) not in cells, (x + 1, y) not in cells
            v = 0.55 + (0.3 if up else 0) + (0.15 if left else 0) - (0.3 if down else 0) - (0.15 if right else 0)
            self.set(x, y, pick(r, v))
        if outline:
            for (x, y) in cells:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    n = (x + dx, y + dy)
                    if n not in cells:
                        self.set(*n, outline)

    def cut(self, keep):
        """Remove the pixels where keep(x, y) is false (shaped hems)."""
        for k in list(self.px):
            if not keep(*k):
                del self.px[k]

    def image(self):
        image = Image.new("RGBA", (CAPE_SIZE, CAPE_SIZE), (0, 0, 0, 0))
        d = ImageDraw.Draw(image)
        for (x, y), c in self.px.items():
            X, Y = CAPE_LEFT + x * CAPE_PX, y * CAPE_PX
            d.rectangle((X, Y, X + CAPE_PX - 1, Y + CAPE_PX - 1), fill=c)
        return image


def grid(rows, x0, y0, marks="#"):
    """Cells of a little pixel drawing given as text rows."""
    return [(x0 + x, y0 + y) for y, row in enumerate(rows) for x, ch in enumerate(row) if ch in marks]


GOLD = ramp("#5a3400", "#8a5a08", "#c08a18", "#f0b82a", "#ffe066", "#fff6c0")
RED = ramp("#3a0608", "#600c12", "#8e141c", "#bc1f26", "#e2333a", "#ff6a60")


def cape_bohatera():
    a = Art()
    a.cloth(RED, 1)
    a.collar(GOLD, 2, studs=hexrgb("#8a5a08"))
    star = grid(["     #     ",
                 "     #     ",
                 "    ###    ",
                 "    ###    ",
                 "###########",
                 " ######### ",
                 "  #######  ",
                 "  #######  ",
                 " ###   ### ",
                 " ##     ## ",
                 "#         #"], 4, 6)
    a.shape(star, GOLD, outline=hexrgb("#3a0608"))
    return a.image()


FIRE = ramp("#1a0300", "#3a0800", "#6a1200", "#a42400", "#e04a00", "#ff8a10", "#ffc030", "#fff27a", "#ffffd0")


def cape_ognista(frame=0):
    a = Art()
    rnd = random.Random(7)
    heights = [rnd.uniform(0.35, 0.75) for _ in range(CAPE_W)]
    for y in range(CAPE_H):
        for x in range(CAPE_W):
            h = heights[x] + 0.12 * math.sin(frame * 1.05 + x * 1.7) + 0.08 * math.sin(frame * 2.1 + x * 0.6)
            t = y / CAPE_H  # 0 top .. 1 hem
            v = 0.12 + 0.75 * max(0.0, (t - (1 - h)) / h) + 0.1 * math.sin(x * 2.3 + y * 0.9 + frame)
            if x in (0, CAPE_W - 1):
                v -= 0.08
            a.set(x, y, pick(FIRE, v))
    er = random.Random(100 + frame)
    for _ in range(7):  # embers floating up
        a.set(er.randrange(1, CAPE_W - 1), er.randrange(3, 18), FIRE[7])
    a.collar(ramp("#1a0300", "#3a0800", "#6a1200"), 2, studs=FIRE[5])
    hem = [CAPE_H - 1 - (2 if x % 4 in (1, 2) else 0) - (1 if x % 4 == 3 else 0) for x in range(CAPE_W)]
    a.cut(lambda x, y: y <= hem[x])
    return a.image()


NIGHT = ramp("#06050a", "#0e0c14", "#17141f", "#221d2c", "#2e2740", "#3d3452")
MOON = ramp("#6a58b0", "#8a78d4", "#a898ec", "#c8bcff", "#ece6ff")


def cape_nietoperza():
    a = Art()
    a.cloth(NIGHT, 3, light=0.7, fold=0.25, fall=0.45)
    a.collar(ramp("#06050a", "#2e2740", "#5a44a0"), 2)
    moon = [(x, y) for x in range(CAPE_W) for y in range(CAPE_H) if (x - 9.5) ** 2 + (y - 12) ** 2 <= 40]
    a.shape(moon, MOON, outline=hexrgb("#06050a"))
    for (x, y) in ((7, 9), (8, 9), (12, 15), (13, 14), (6, 14)):  # craters
        a.set(x, y, MOON[1])
    bat = grid(["#     # #     #",
                "##    ###    ##",
                "###  #####  ###",
                "##############",
                " ############ ",
                "  ## ###### ##",
                "      ##      "], 3, 9)
    a.shape(bat, ramp("#000000", "#06050a", "#17141f", "#2e2740"))
    for x in range(CAPE_W):  # scalloped hem, like the edge of a bat wing
        depth = [0, 1, 3, 1][x % 4] + (1 if x % 8 < 4 else 0)
        a.cut(lambda px, py, x=x, depth=depth: not (px == x and py > CAPE_H - 1 - depth))
    return a.image()


ICE = ramp("#3a6a8a", "#5a92b4", "#86bcd8", "#b4ddef", "#dff3fb", "#ffffff")
SNOW = ramp("#8aa8bc", "#c0d4e0", "#e4eef4", "#ffffff")


def cape_balwanka():
    a = Art()
    a.cloth(ICE, 4, light=0.75, fold=0.15, fall=0.4, grain=0.07)
    for x in range(CAPE_W):  # knitted scarf collar, red and green
        for y in range(3):
            a.set(x, y, hexrgb("#c8262a" if (x + y) % 4 < 2 else "#2a8a3a") if y < 2 else hexrgb("#7a1010"))
    body = [(x, y) for x in range(CAPE_W) for y in range(CAPE_H)
            if (x - 9.5) ** 2 + (y - 24) ** 2 <= 26 or (x - 9.5) ** 2 + (y - 16) ** 2 <= 14
            or (x - 9.5) ** 2 + (y - 9.5) ** 2 <= 8]
    a.shape(body, SNOW, outline=hexrgb("#5a92b4"))
    a.shape(grid(["#####", " ### ", " ### "], 7, 4)[:0] + grid([" ### ", " ### ", "#####"], 7, 4),
            ramp("#000000", "#151515", "#2a2a2a", "#4a4a4a"))
    for p in ((8, 9), (11, 9)):
        a.set(*p, hexrgb("#151515"))
    a.set(10, 10, hexrgb("#ff8a1f"))
    a.set(11, 10, hexrgb("#e05a10"))
    for x in range(7, 13):
        a.set(x, 13, hexrgb("#c8262a"))
    a.set(12, 14, hexrgb("#c8262a"))
    a.set(12, 15, hexrgb("#8a1010"))
    for y in (16, 19, 23, 26):
        a.set(9, y, hexrgb("#151515"))
    rnd = random.Random(12)
    for _ in range(12):  # snowflakes
        x, y = rnd.randrange(1, CAPE_W - 1), rnd.randrange(4, CAPE_H - 1)
        if (x, y) not in set(body):
            a.set(x, y, hexrgb("#ffffff"))
    return a.image()


VELVET = ramp("#1e0632", "#360c58", "#4e1680", "#6a22a8", "#8a36cc", "#b060ec")


def cape_krolewska():
    a = Art()
    a.cloth(VELVET, 5, fold=0.28)
    for x in range(CAPE_W):  # gold border down both sides
        for y in range(CAPE_H):
            if x in (1, CAPE_W - 2):
                a.set(x, y, pick(GOLD, 0.75 - 0.4 * y / CAPE_H))
    for rows in ((0, 1, 2), (CAPE_H - 3, CAPE_H - 2, CAPE_H - 1)):  # ermine
        for y in rows:
            for x in range(CAPE_W):
                a.set(x, y, hexrgb("#f6f2ea" if y != rows[-1] else "#d8d0c4"))
        for x in range(2, CAPE_W - 1, 4):
            a.set(x, rows[1], hexrgb("#151515"))
            a.set(x, rows[0], hexrgb("#151515"))
    crown = grid(["#   #   #",
                  "## ### ##",
                  "#########",
                  "#########",
                  "#########"], 5, 9)
    a.shape(crown, GOLD, outline=hexrgb("#1e0632"))
    for x, c in ((6, "#e53935"), (9, "#1e88e5"), (12, "#43a047")):
        a.set(x, 12, hexrgb(c))
    for x in (5, 9, 13):
        a.set(x, 8, hexrgb("#fff6c0"))
    return a.image()


SPACE = ramp("#05040f", "#0b0a22", "#141238", "#21184e", "#331f66", "#4a2a80")


def cape_gwiezdna():
    a = Art()
    a.cloth(SPACE, 6, light=0.45, fold=0.12, fall=0.1, grain=0.05)
    rnd = random.Random(8)
    for _ in range(5):  # nebula clouds
        cx, cy, r = rnd.uniform(2, 18), rnd.uniform(5, 30), rnd.uniform(3, 5)
        tint = hexrgb(rnd.choice(["#6a2aa0", "#2a4aa0", "#a02a7a"]))
        for x in range(CAPE_W):
            for y in range(CAPE_H):
                dist = math.hypot(x - cx, y - cy) / r
                if dist < 1 and rnd.random() > dist * 0.8:
                    a.set(x, y, mix(a.get(x, y), tint, 0.45 * (1 - dist)))
    planet = [(x, y) for x in range(CAPE_W) for y in range(CAPE_H) if (x - 12.5) ** 2 + (y - 19.5) ** 2 <= 10]
    a.shape(planet, ramp("#6a3aa0", "#9060d0", "#c090ff", "#e8d0ff"))
    for x in range(7, 19):  # ring
        y = 20 + (1 if x < 9 or x > 16 else 0) - (1 if 11 <= x <= 14 else 0)
        if (x, y) not in planet or x < 10 or x > 15:
            a.set(x, y, hexrgb("#fff2c0"))
    for _ in range(18):
        x, y = rnd.randrange(1, CAPE_W - 1), rnd.randrange(3, CAPE_H - 1)
        if (x, y) in planet:
            continue
        a.set(x, y, hexrgb(rnd.choice(["#ffffff", "#fff2a0", "#a0d8ff"])))
        if rnd.random() < 0.25:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                a.set(x + dx, y + dy, hexrgb("#6a6aa8"))
    a.collar(ramp("#21184e", "#7a6ad0", "#c0b0ff"), 2, studs=hexrgb("#ffffff"))
    return a.image()


VOID = ramp("#040306", "#0c0812", "#150e1e", "#20152c", "#2e1d40")
EYE = ramp("#0a3a32", "#13665a", "#1f9a84", "#3fd6b4", "#8affe0")


def cape_kresu():
    a = Art()
    a.cloth(VOID, 9, light=0.7, fold=0.2, fall=0.4)
    rnd = random.Random(33)
    for _ in range(26):  # portal specks
        a.set(rnd.randrange(1, CAPE_W - 1), rnd.randrange(3, CAPE_H - 1),
              hexrgb(rnd.choice(["#7a2ad0", "#b44dff", "#4a1a8a", "#e070ff"])))
    for y in range(CAPE_H):  # purple edges
        a.set(0, y, hexrgb("#4a1a8a"))
        a.set(CAPE_W - 1, y, hexrgb("#4a1a8a"))
    eye = [(x, y) for x in range(CAPE_W) for y in range(CAPE_H) if ((x - 9.5) / 5.5) ** 2 + ((y - 12.5) / 4) ** 2 <= 1]
    a.shape(eye, EYE, outline=hexrgb("#040306"))
    for (x, y) in ((9, 11), (10, 11), (9, 12), (10, 12), (9, 13), (10, 13)):
        a.set(x, y, hexrgb("#040306"))
    a.set(8, 11, hexrgb("#d0fff0"))
    a.collar(ramp("#150e1e", "#4a1a8a", "#b44dff"), 2)
    return a.image()


def cape_teczowa():
    a = Art()
    bands = ["#e53935", "#ff8a1f", "#ffd21f", "#43c94a", "#1e9ae8", "#5a4ae0", "#a03ad8"]
    rnd = random.Random(2)
    for y in range(CAPE_H):
        for x in range(CAPE_W):
            t = (y + x * 0.35) / (CAPE_H + CAPE_W * 0.35) * len(bands)
            base = hexrgb(bands[int(t) % len(bands)])
            v = 0.12 * math.cos(x / CAPE_W * math.pi * 2.6 + 0.6) - 0.12 * y / CAPE_H + rnd.uniform(-0.05, 0.05)
            if t % 1 < 0.18:
                v += 0.12
            a.set(x, y, mix(base, (255, 255, 255, 255), v) if v > 0 else mix(base, (0, 0, 0, 255), -v))
    for (cx, cy) in ((5, 9), (14, 21)):  # little clouds
        cloud = [(x, y) for x in range(CAPE_W) for y in range(CAPE_H)
                 if ((x - cx) / 3.5) ** 2 + ((y - cy) / 1.6) ** 2 <= 1 or ((x - cx - 1) / 2) ** 2 + ((y - cy + 1.5) / 1.5) ** 2 <= 1]
        a.shape(cloud, SNOW)
    a.collar(ramp("#c0c0c0", "#f0f0f0", "#ffffff"), 2)
    return a.image()


# name: (draw, glowing). Names match the Cosmetic enum in kosmetyki.
CAPES = {
    "peleryna_bohatera": (cape_bohatera, False),
    "peleryna_ognista": (cape_ognista, True),
    "peleryna_nietoperza": (cape_nietoperza, False),
    "peleryna_balwanka": (cape_balwanka, False),
    "peleryna_krolewska": (cape_krolewska, False),
    "peleryna_gwiezdna": (cape_gwiezdna, True),
    "peleryna_kresu": (cape_kresu, False),
    "peleryna_teczowa": (cape_teczowa, False),
}

CAPE_DISPLAY = {
    "gui": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}
CAPE_FRAMES = 8


def cape_image(name, frame=0):
    draw = CAPES[name][0]
    return draw(frame) if name == "peleryna_ognista" else draw()


def capes():
    for name, (draw, glowing) in CAPES.items():
        first = cape_image(name)
        if name == "peleryna_ognista":  # flickering flames
            sheet = Image.new("RGBA", (CAPE_SIZE, CAPE_SIZE * CAPE_FRAMES), (0, 0, 0, 0))
            for i in range(CAPE_FRAMES):
                sheet.paste(cape_image(name, i), (0, CAPE_SIZE * i))
            save(sheet, "textures", "item", "kosmetyki", name + ".png")
            write_json({"animation": {"frametime": 2, "interpolate": True}},
                       "textures", "item", "kosmetyki", name + ".png.mcmeta")
        else:
            save(first, "textures", "item", "kosmetyki", name + ".png")
        tex = f"mchosting:item/kosmetyki/{name}"
        write_json({"textures": {"layer0": tex, "particle": tex}, "gui_light": "front", "display": CAPE_DISPLAY,
                    "elements": voxels(first, 0.5, 12 if glowing else 0)},
                   "models", "item", "kosmetyki", name + ".json", compact=True)
        write_json({"model": {"type": "minecraft:model", "model": tex}}, "items", "kosmetyki", name + ".json")


def cape_3d(name, scale=8, frame=0):
    """A picture of the cape as a slab seen slightly from the side, for the shop and previews."""
    art = cape_image(name, frame).crop((CAPE_LEFT, 0, CAPE_LEFT + CAPE_W * CAPE_PX, CAPE_SIZE))
    w, h = CAPE_W * scale, CAPE_H * scale
    front = art.resize((w, h), Image.NEAREST)
    depth = max(3, scale)
    out = Image.new("RGBA", (w + depth * 2, h + depth * 2), (0, 0, 0, 0))
    alpha = front.split()[3]
    side = Image.new("RGBA", front.size, (0, 0, 0, 0))
    side.paste(Image.eval(front.convert("RGB"), lambda c: int(c * 0.55)).convert("RGBA"), (0, 0), alpha)
    for i in range(depth, 0, -1):
        out.alpha_composite(side, (i + depth // 2, -i + depth))
    out.alpha_composite(front, (depth // 2, depth))
    return out


def paint_peleryny(d, big):
    image = d._image
    for name, dx, rot in (("peleryna_nietoperza", -0.2, 10), ("peleryna_ognista", 0.2, -10), ("peleryna_bohatera", 0, 0)):
        cape = cape_3d(name, max(2, big // 64))
        cape = cape.resize((int(big * 0.4), int(big * 0.4 * cape.height / cape.width)), Image.NEAREST)
        cape = cape.rotate(rot, resample=Image.NEAREST, expand=True)
        image.alpha_composite(cape, (int(big * (0.5 + dx) - cape.width / 2), int(big * 0.04)))


# ---- flying pets drawn by us: a little Ender dragon (body and two wings that the plugin flaps)
# and a round fish bowl with a fish the plugin swims around inside. The head of the dragon and the
# fish look to -z (north): an item display turns its item around, so -z ends up in front.

ALL_FACES = ("north", "south", "east", "west", "up", "down")


def noise_texture(base, dark, seed, size=16, spots=40, light=None):
    rnd = random.Random(seed)
    image = Image.new("RGBA", (size, size), hexrgb(base))
    d = ImageDraw.Draw(image)
    for _ in range(spots):
        x, y = rnd.randrange(size), rnd.randrange(size)
        d.point((x, y), fill=hexrgb(dark) if rnd.random() < 0.7 else hexrgb(light or base))
    return image


def scales_texture(base, dark, edge):
    """Dragon skin: rows of small scales."""
    image = Image.new("RGBA", (16, 16), hexrgb(base))
    d = ImageDraw.Draw(image)
    for row in range(0, 16, 4):
        shift = 2 if (row // 4) % 2 else 0
        for x in range(-2, 16, 4):
            d.arc((x + shift, row, x + shift + 4, row + 4), 0, 180, fill=hexrgb(dark))
            d.point((x + shift + 2, row + 3), fill=hexrgb(edge))
    return image


def membrane_texture():
    """Dragon wing: a dark purple skin with bones fanning out from the body side."""
    image = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    d.polygon([(0, 0), (31, 2), (31, 6), (25, 12), (27, 18), (20, 24), (21, 31), (0, 31)], fill=(46, 22, 66, 255))
    for i, (x, y) in enumerate([(31, 2), (27, 15), (21, 27)]):
        d.line((0, 4 + i * 6, x, y), fill=(24, 22, 30, 255), width=2)
    d.line((0, 0, 31, 2), fill=(30, 28, 36, 255), width=2)
    return image


def solid(color, edge=None, size=16):
    image = Image.new("RGBA", (size, size), hexrgb(color))
    if edge:
        ImageDraw.Draw(image).rectangle((0, 0, size - 1, size - 1), outline=hexrgb(edge))
    return image


PET_DISPLAY = {
    "gui": {"rotation": [25, 145, 0], "translation": [0, 0, 0], "scale": [0.62, 0.62, 0.62]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


def element(frm, to, texture, light=0, faces=ALL_FACES, uv=None):
    """A box whose faces show the texture scaled to the side of the box."""
    sx, sy, sz = (abs(to[i] - frm[i]) for i in range(3))
    sizes = {"north": (sx, sy), "south": (sx, sy), "east": (sz, sy), "west": (sz, sy), "up": (sx, sz), "down": (sx, sz)}
    out = {"from": frm, "to": to, "faces": {}}
    for f in faces:
        w, h = sizes[f]
        out["faces"][f] = {"uv": list(uv) if uv else [0, 0, min(16, w), min(16, h)], "texture": texture}
    if light:
        out["light_emission"] = light
    return out


def pet_model(name, textures, elements, display=PET_DISPLAY):
    refs = {}
    for key, image in textures.items():
        save(image, "textures", "item", "kosmetyki", f"{name}_{key}.png")
        refs[key] = f"mchosting:item/kosmetyki/{name}_{key}"
    refs["particle"] = refs[next(iter(textures))]
    write_json({"textures": refs, "gui_light": "side", "display": display, "elements": elements},
               "models", "item", "kosmetyki", name + ".json")
    write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/kosmetyki/{name}"}},
               "items", "kosmetyki", name + ".json")


def dragon():
    skin = {"skin": scales_texture("#1c1a24", "#0c0b10", "#3a3450"), "belly": noise_texture("#2e2a38", "#1e1b26", 3),
            "horn": solid("#d8d0c0", "#8a8070"), "eye": solid("#e070ff", "#ffffff"), "spike": solid("#3a3450", "#1c1a24")}
    body = [
        element([5, 5.5, 3.5], [11, 10.5, 12.5], "#skin"),          # body
        element([5.5, 5, 4.5], [10.5, 5.5, 11.5], "#belly", faces=("down", "north", "south", "east", "west")),
        element([6.5, 8.5, 0], [9.5, 11.5, 3.5], "#skin"),          # neck
        element([5.5, 10, -4.5], [10.5, 14, 0.5], "#skin"),         # head
        element([6.3, 10, -7.5], [9.7, 12.6, -4.5], "#skin"),       # snout
        element([6.6, 9.4, -7.2], [9.4, 10, -4.6], "#belly"),       # jaw
        element([6.6, 12.6, -7.3], [7.4, 13.1, -6.5], "#horn"),     # nostrils
        element([8.6, 12.6, -7.3], [9.4, 13.1, -6.5], "#horn"),
        element([5.3, 12.4, -3.6], [6.0, 13.2, -2.2], "#eye", light=15),
        element([10.0, 12.4, -3.6], [10.7, 13.2, -2.2], "#eye", light=15),
        element([6.2, 14, -1.5], [7.2, 16.5, 0], "#horn"),          # horns
        element([8.8, 14, -1.5], [9.8, 16.5, 0], "#horn"),
        element([7.5, 10.5, 5], [8.5, 12, 6.2], "#spike"),          # back spikes
        element([7.5, 10.5, 8], [8.5, 12.3, 9.2], "#spike"),
        element([7.5, 10.5, 11], [8.5, 11.8, 12], "#spike"),
        element([6.8, 6.8, 12.5], [9.2, 9.2, 17.5], "#skin"),       # tail
        element([7.3, 7.3, 17.5], [8.7, 8.7, 22], "#skin"),
        element([7.6, 7.6, 22], [8.4, 9.4, 24.5], "#spike"),
        element([5.2, 2.5, 4.5], [6.8, 5.5, 6.5], "#skin"),         # legs
        element([9.2, 2.5, 4.5], [10.8, 5.5, 6.5], "#skin"),
        element([5.2, 2.5, 9.5], [6.8, 5.5, 11.5], "#skin"),
        element([9.2, 2.5, 9.5], [10.8, 5.5, 11.5], "#skin"),
    ]
    pet_model("latajacy_smok", skin, body)
    wing = {"skin": membrane_texture()}
    # One wing per side, joined to the body at x 5 / 11, height 10.7 (the plugin turns it there).
    for name, frm, to, uv in (("l", [-11, 10.4, 4], [5, 11, 13], [16, 0, 0, 16]), ("p", [11, 10.4, 4], [27, 11, 13], [0, 0, 16, 16])):
        elements = [element(frm, to, "#skin", faces=("up", "down"), uv=uv),
                    element([frm[0], 10.2, 4], [to[0], 11.2, 5], "#skin", uv=[0, 0, 16, 1])]
        pet_model(f"latajacy_smok_skrzydlo_{name}", wing, elements)


def fish_bowl():
    glass = Image.new("RGBA", (16, 16), (200, 235, 255, 70))
    d = ImageDraw.Draw(glass)
    d.rectangle((0, 0, 15, 15), outline=(230, 248, 255, 150))
    d.line((3, 3, 3, 8), fill=(255, 255, 255, 200))
    d.line((4, 2, 6, 2), fill=(255, 255, 255, 200))
    water = Image.new("RGBA", (16, 16), (60, 140, 230, 90))
    textures = {"glass": glass, "water": water, "sand": noise_texture("#e8d49a", "#c8b070", 7, light="#fff0c0"),
                "weed": noise_texture("#3aa84a", "#2a7a36", 8), "rim": solid("#9fd8ff", "#5fa8e0")}
    rings = [(1, 3, 3.5), (3, 5, 5.2), (5, 9, 6), (9, 11, 5.2), (11, 12, 3.8)]  # (from y, to y, half width)
    elements = []
    for y0, y1, h in rings:  # each slice is two crossed boxes, so the bowl looks round
        for a, b in ((h, h * 0.55), (h * 0.55, h)):
            elements.append(element([8 - a, y0, 8 - b], [8 + a, y1, 8 + b], "#glass"))
    for y0, y1, h in rings[:-1]:
        top = min(y1, 10)
        if y0 >= top:
            continue
        for a, b in ((h - 0.6, (h - 0.6) * 0.55), ((h - 0.6) * 0.55, h - 0.6)):
            elements.append(element([8 - a, y0 + 0.4, 8 - b], [8 + a, top, 8 + b], "#water"))
    elements.append(element([5, 1.2, 5], [11, 2.4, 11], "#sand"))
    elements.append(element([5.6, 2.4, 9], [6.4, 6.5, 9.8], "#weed"))
    elements.append(element([9.8, 2.4, 6], [10.4, 5.2, 6.6], "#weed"))
    elements.append(element([4.2, 12, 4.2], [11.8, 12.6, 11.8], "#rim", faces=("north", "south", "east", "west", "up")))
    pet_model("latajacy_akwarium", textures, elements)
    fish = {"body": noise_texture("#ff8a1f", "#e05a10", 11, light="#ffb060"), "stripe": solid("#ffffff"),
            "fin": solid("#ff5a1f", "#c03a10"), "eye": solid("#101010")}
    parts = [
        element([7, 6.5, 5], [9, 9.5, 11], "#body"),
        element([6.9, 6.4, 7], [9.1, 9.6, 8], "#stripe"),
        element([7.5, 6.5, 11], [8.5, 9.5, 12.5], "#fin"),
        element([7.6, 6, 12.5], [8.4, 10, 13.5], "#fin"),
        element([7.7, 9.5, 7], [8.3, 10.5, 9], "#fin"),
        element([6.8, 8.2, 5.6], [9.2, 8.9, 6.3], "#eye"),
    ]
    pet_model("latajacy_akwarium_rybka", fish, parts)


# ---- floating ornaments: small solid 3D models that fly over the player's head (kosmetyki
# Wearers). The plugin spins the ones circling the head, so they are seen from every side.

def ornament_textures():
    gold = noise_texture("#f0b82a", "#c08a18", 51, light="#ffe066")
    return {
        "gold": gold,
        "halo": noise_texture("#fff07a", "#ffd23a", 52, light="#ffffff"),
        "cover": noise_texture("#6a22a8", "#4e1680", 53, light="#8a36cc"),
        "pages": noise_texture("#f4ecd4", "#d8ccb0", 54),
        "rune": noise_texture("#5ff0ff", "#2ab8d8", 55, light="#ffffff"),
        "star": noise_texture("#f4f8ff", "#c8d4ec", 56, light="#ffffff"),
        "star_core": noise_texture("#fff6c0", "#ffe066", 57),
        "sea": noise_texture("#2a7ae0", "#1a4ab0", 58, light="#6ac8ff"),
        "shell": noise_texture("#e8c870", "#b08a3a", 59),
        "iron": noise_texture("#3a3e48", "#22252c", 60, light="#5a606c"),
        "soul": noise_texture("#7af0ff", "#3ac8e0", 61, light="#e0ffff"),
        "glass": glass_texture(),
        "pink": noise_texture("#ff6ad0", "#c03aa0", 62, light="#ffc0f0"),
        "obsidian": noise_texture("#2a1a3a", "#120a1a", 63, light="#4a2a6a"),
    }


def glass_texture():
    image = Image.new("RGBA", (16, 16), (220, 200, 255, 60))
    d = ImageDraw.Draw(image)
    d.rectangle((0, 0, 15, 15), outline=(240, 230, 255, 170))
    d.line((2, 2, 5, 2), fill=(255, 255, 255, 200))
    d.line((2, 2, 2, 5), fill=(255, 255, 255, 200))
    return image


def rot(angle, axis, origin=(8, 8, 8)):
    return {"angle": angle, "axis": axis, "origin": list(origin)}


def with_rotation(e, rotation):
    e = dict(e)
    e["rotation"] = rotation
    return e


def halo_model():
    """An eight-sided glowing ring: four straight bars and the same four turned by 45 degrees."""
    r, half, y = 6, 2.6, 13
    bars = [element([8 - half, y, 8 - r - 0.6], [8 + half, y + 1.2, 8 - r + 0.6], "#halo", light=15),
            element([8 - half, y, 8 + r - 0.6], [8 + half, y + 1.2, 8 + r + 0.6], "#halo", light=15),
            element([8 - r - 0.6, y, 8 - half], [8 - r + 0.6, y + 1.2, 8 + half], "#halo", light=15),
            element([8 + r - 0.6, y, 8 - half], [8 + r + 0.6, y + 1.2, 8 + half], "#halo", light=15)]
    return bars + [with_rotation(b, rot(45, "y", (8, y, 8))) for b in bars]


def book_model():
    return [
        element([3, 3, 5.5], [13, 13, 6.5], "#cover"),                 # back cover
        element([3, 3, 9.5], [13, 13, 10.5], "#cover"),                # front cover
        element([3, 3, 5.5], [4, 13, 10.5], "#cover"),                 # spine
        element([3.8, 3.4, 6.5], [12.6, 12.6, 9.5], "#pages"),         # pages
        element([6.5, 6.5, 10.5], [9.5, 9.5, 11], "#rune", light=12),  # glowing rune on the cover
        element([3, 12, 10.4], [4.5, 13, 10.9], "#gold"), element([11.5, 12, 10.4], [13, 13, 10.9], "#gold"),
        element([3, 3, 10.4], [4.5, 4, 10.9], "#gold"), element([11.5, 3, 10.4], [13, 4, 10.9], "#gold"),
    ]


def star_model():
    """A chunky four-pointed star with points front and back too, glowing in the middle."""
    return [
        element([6.5, 6.5, 6.5], [9.5, 9.5, 9.5], "#star_core", light=15),
        element([7, 2, 7], [9, 14, 9], "#star", light=10),
        element([2, 7, 7], [14, 9, 9], "#star", light=10),
        element([7, 7, 3], [9, 9, 13], "#star", light=10),
        element([7.4, 0.5, 7.4], [8.6, 2, 8.6], "#star_core", light=15),
        element([7.4, 14, 7.4], [8.6, 15.5, 8.6], "#star_core", light=15),
        element([0.5, 7.4, 7.4], [2, 8.6, 8.6], "#star_core", light=15),
        element([14, 7.4, 7.4], [15.5, 8.6, 8.6], "#star_core", light=15),
    ]


def orb(texture, cx, cy, cz, r, light=0):
    """A round ball out of three crossed boxes and a core."""
    s = r * 0.62
    return [element([cx - r, cy - s, cz - s], [cx + r, cy + s, cz + s], texture, light),
            element([cx - s, cy - r, cz - s], [cx + s, cy + r, cz + s], texture, light),
            element([cx - s, cy - s, cz - r], [cx + s, cy + s, cz + r], texture, light)]


def sea_heart_model():
    shell = [element([4.5, 7, 4.5], [11.5, 9, 11.5], "#shell"),
             element([7, 4.5, 4.5], [9, 11.5, 11.5], "#shell")]
    return orb("#sea", 8, 8, 8, 4.5, light=9) + shell


def lantern_model():
    return [
        element([5, 2, 5], [11, 3, 11], "#iron"),
        element([5, 8, 5], [11, 9, 11], "#iron"),
        element([5.5, 3, 5.5], [10.5, 8, 10.5], "#soul", light=15),
        element([4.8, 3, 4.8], [5.6, 8, 5.6], "#iron"), element([10.4, 3, 4.8], [11.2, 8, 5.6], "#iron"),
        element([4.8, 3, 10.4], [5.6, 8, 11.2], "#iron"), element([10.4, 3, 10.4], [11.2, 8, 11.2], "#iron"),
        element([6, 9, 6], [10, 10, 10], "#iron"),
        element([7.5, 10, 7.5], [8.5, 12.5, 8.5], "#iron"),
        element([6.5, 12.5, 7.5], [9.5, 13.5, 8.5], "#iron"),
    ]


def crystal_model():
    """Like a crystal of the End: a glowing cube inside two glass cages turned different ways,
    over a dark stand. The plugin spins it."""
    return [
        with_rotation(element([3.5, 5, 3.5], [12.5, 14, 12.5], "#glass"), rot(45, "y", (8, 9.5, 8))),
        with_rotation(element([5, 6.5, 5], [11, 12.5, 11], "#glass"), rot(45, "x", (8, 9.5, 8))),
        with_rotation(element([6.3, 7.8, 6.3], [9.7, 11.2, 9.7], "#pink", light=15), rot(45, "z", (8, 9.5, 8))),
        element([4, 1, 4], [12, 3, 12], "#obsidian"),
        element([5.5, 3, 5.5], [10.5, 3.6, 10.5], "#pink", light=12),
    ]


ORNAMENT_DISPLAY = {
    "gui": {"rotation": [25, 45, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


def ornaments():
    textures = ornament_textures()
    models = {"aureola": (halo_model(), ("halo",)),
              "ksiega": (book_model(), ("cover", "pages", "rune", "gold")),
              "gwiazda": (star_model(), ("star", "star_core")),
              "serce_oceanu": (sea_heart_model(), ("sea", "shell")),
              "latarenka": (lantern_model(), ("iron", "soul")),
              "krysztal": (crystal_model(), ("glass", "pink", "obsidian"))}
    for name, (elements, keys) in models.items():
        pet_model(name, {k: textures[k] for k in keys}, elements, display=ORNAMENT_DISPLAY)


def flying_pets():
    dragon()
    fish_bowl()


def paint_latajace(d, big):
    u = big / 48
    for i in range(5):  # clouds
        x, y = big * (0.1 + 0.2 * i), big * (0.7 + 0.08 * (i % 2))
        d.ellipse((x - 6 * u, y - 3 * u, x + 6 * u, y + 3 * u), fill=(255, 255, 255, 170))
    cx, cy = big / 2, big * 0.42
    # A small black dragon with purple eyes and big wings.
    d.polygon([(cx - 3 * u, cy), (cx - 22 * u, cy - 16 * u), (cx - 17 * u, cy - 5 * u), (cx - 20 * u, cy + 2 * u),
               (cx - 4 * u, cy + 4 * u)], fill="#2e1642", outline="#120818", width=int(u * 0.8))
    d.polygon([(cx + 3 * u, cy), (cx + 22 * u, cy - 16 * u), (cx + 17 * u, cy - 5 * u), (cx + 20 * u, cy + 2 * u),
               (cx + 4 * u, cy + 4 * u)], fill="#2e1642", outline="#120818", width=int(u * 0.8))
    d.rectangle((cx - 5 * u, cy - 3 * u, cx + 5 * u, cy + 8 * u), fill="#1c1a24", outline="#000000", width=int(u * 0.6))
    d.rectangle((cx - 1.5 * u, cy + 8 * u, cx + 1.5 * u, cy + 15 * u), fill="#1c1a24")
    d.rectangle((cx - 4 * u, cy - 11 * u, cx + 4 * u, cy - 3 * u), fill="#1c1a24", outline="#000000", width=int(u * 0.6))
    d.rectangle((cx - 3 * u, cy - 9 * u, cx - 1 * u, cy - 7.5 * u), fill="#e070ff")
    d.rectangle((cx + 1 * u, cy - 9 * u, cx + 3 * u, cy - 7.5 * u), fill="#e070ff")
    d.rectangle((cx - 4 * u, cy - 14 * u, cx - 2.5 * u, cy - 11 * u), fill="#d8d0c0")
    d.rectangle((cx + 2.5 * u, cy - 14 * u, cx + 4 * u, cy - 11 * u), fill="#d8d0c0")
    # A fish bowl in the corner.
    bx, by = big * 0.8, big * 0.22
    d.ellipse((bx - 6 * u, by - 6 * u, bx + 6 * u, by + 6 * u), fill=(120, 190, 255, 150), outline=(230, 248, 255, 255),
              width=int(u * 0.7))
    d.ellipse((bx - 2.5 * u, by - 1 * u, bx + 2 * u, by + 2 * u), fill="#ff8a1f")


def shop():
    providers = []
    import menu_art
    bg = menu_art.main_panel(sys.modules[__name__], "sklep", shop_background())
    for i, char in enumerate(BG_PARTS):
        x, y = (i % 2) * 176, (i // 2) * 222
        save(bg.crop((x, y, x + 176, y + 222)), "textures", "font", "sklep", f"background_{i}.png")
        providers.append({"type": "bitmap", "file": f"mchosting:font/sklep/background_{i}.png",
                          "height": 111, "ascent": ascent_for(111 * (i // 2)), "chars": [char]})
    for i, key in enumerate(SHOP_TILES):
        file = key.lower()
        import tiles3d  # needs Pillow, which --zip-only does not

        save(tiles3d.SHOP[key](sys.modules[__name__]), "textures", "font", "sklep", "tile_" + file + ".png")
        for row_top, base in ((SHOP_ROW_A_TOP, 0xE010), (SHOP_ROW_B_TOP, 0xE020)):
            providers.append({"type": "bitmap", "file": f"mchosting:font/sklep/tile_{file}.png",
                              "height": SHOP_TILE, "ascent": ascent_for(row_top), "chars": [chr(base + i)]})
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    write_json({"providers": providers}, "font", "sklep.json")
    capes()
    flying_pets()
    ornaments()
    import headwear

    headwear.build(sys.modules[__name__])
    import wearables

    wearables.build(sys.modules[__name__])
    import backwear

    backwear.build(sys.modules[__name__])
    import creatures

    creatures.build(sys.modules[__name__])
    import wings3d

    wings3d.build(sys.modules[__name__])
    import toys

    toys.build(sys.modules[__name__])
    import gear3d_pack

    gear3d_pack.build(sys.modules[__name__])
    import shop3

    shop3.build(sys.modules[__name__])


# ---------------------------------------------------------------------------------------------
# Album order follows Zone.java.
BOOK_ZONES = [
    ("Łąka", "#7cdb4c", "grass"), ("Las", "#3fa34d", "leaves"), ("Sawanna", "#d9a23b", "grass"),
    ("Pustynia", "#f1d77a", "dunes"), ("Dżungla", "#38c24a", "leaves"), ("Bagno", "#6f9a74", "water"),
    ("Wyspa grzybowa", "#c46ad1", "spots"), ("Tajga", "#5f9a6a", "leaves"), ("Szczyty", "#b8c4cc", "rocks"),
    ("Tundra", "#bfe9ff", "snow"), ("Jaskinie", "#a08a78", "rocks"), ("Głębiny", "#2fa3b5", "water"),
    ("Karmazynowy las", "#e04848", "spots"), ("Wypaczony las", "#2bd6bf", "spots"),
    ("Dolina dusz", "#7fe3f0", "snow"), ("Kraina Endu", "#e8e08a", "stars"),
]
def book_page(index):
    """Two 88x128 glyphs at double resolution. Slot centres start at (16,26)."""
    overview = index == len(BOOK_ZONES)
    name, accent, _ = ("Księga okazów", "#86ead0", "") if overview else BOOK_ZONES[index]
    img = gradient((352, 256), "#172b39", "#0f1729")
    d = ImageDraw.Draw(img)

    def panel(x, y, w, h, fill, border):
        d.rounded_rectangle((2*x-w, 2*y-h, 2*x+w-1, 2*y+h-1), radius=7, fill=fill, outline=border, width=2)

    def label(x, y, text, size=6, color="#eaf4fb"):
        f = font(size*2)
        d.text((x*2, y*2), text, font=f, anchor="mm", fill=color)

    d.rectangle((0, 0, 351, 2), fill=accent)
    label(88, 9, name, 9, accent)
    if overview:
        for i, (_, color, _) in enumerate(BOOK_ZONES):
            x, y = 34+36*(i%4), 26+18*(i//4)
            panel(x-5, y, 32, 17, "#20394b", "#365366")
            label(x-14, y, "%02d" % (i+1), 6, color)
        label(88, 94, "Wybierz wyspę, aby zobaczyć okazy", 7, accent)
        actions = {0: "Postęp", 4: "Moja kraina", 8: "Zamknij"}
    else:
        label(88, 22, "KRAINA   %02d   /   %02d" % (index+1, len(BOOK_ZONES)), 6)
        count = 5 if index in (0, 2, 3) else 4
        for i in range(count):
            x = 16+18*(5-count+2*i)
            legend = index > 0 and i == count-1
            color = "#ffd26e" if legend else accent
            panel(x, 60, 31, 47, "#293049" if legend else "#20394b", color)
            label(x, 42, "LEGENDA" if legend else "%02d" % (i+1), 5, color)
            d.line((2*x-10, 156, 2*x+10, 156), fill=color, width=2)
        label(88, 94, "Cień • do odkrycia      Blask • złoty lub lepszy", 6)
        actions = {0: "Poprzednia", 2: "Spis", 4: "Postęp", 6: "Następna", 8: "Zamknij"}
    for col, title in actions.items():
        x = 16+18*col
        label(x, 103, title, 5, "#ffadb2" if col == 8 else "#b8d7e5")
        panel(x, 116, 22, 18, "#382536" if col == 8 else "#21364b", "#45526a")
    return img


def animal_figure(shape, colors):
    """Centre the visible shape once, before deriving the locked portrait."""
    main, second, third = (hexrgb(c) for c in colors)
    paint = {"#": main, "+": second, "*": third, "o": (20, 20, 24, 255)}
    rows = SHAPES[shape].strip("\n").split("\n")
    image = Image.new("RGBA", (18, 18))
    filled = {(x+1, y+1) for y, row in enumerate(rows) for x, c in enumerate(row) if c in paint}
    for x, y in filled:
        color = paint[rows[y-1][x-1]]
        if (x, y-1) not in filled:
            color = mix(color, (255, 255, 255, 255), 0.35)
        image.putpixel((x, y), color)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p = (x+dx, y+dy)
            if p not in filled:
                image.putpixel(p, (22, 20, 24, 255))
    crop = image.crop(image.getbbox())
    centered = Image.new("RGBA", (72, 72))
    centered.paste(crop.resize((crop.width*4, crop.height*4), Image.NEAREST),
                   (36-crop.width*2, 36-crop.height*2))
    return centered


def silhouette(portrait):
    shadow = Image.new("RGBA", portrait.size)
    shadow.putdata([(141, 171, 192, a) if (r, g, b) == (22, 20, 24) else (11, 19, 34, a)
                    for r, g, b, a in portrait.getdata()])
    return shadow


# Bigger than a normal item in the menu: the book leaves an empty slot around every animal.
BOOK_ANIMAL_DISPLAY = {"gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1.55, 1.55, 1.55]}}


def book_animals():
    for species, (shape, *colors) in ANIMALS.items():
        portrait = animal_figure(shape, colors)
        for shadow in (False, True):
            name = species + ("_cien" if shadow else "")
            save(silhouette(portrait) if shadow else portrait, "textures", "item", "lowy", "ksiega", name + ".png")
            write_json({"parent": "minecraft:item/generated",
                        "textures": {"layer0": "mchosting:item/lowy/ksiega/" + name},
                        "display": BOOK_ANIMAL_DISPLAY},
                       "models", "item", "lowy", "ksiega", name + ".json")
            # The figure is drawn over the empty slots around it; without this flag the client
            # cuts every item at the edges of its own slot (the heads and sides were cut off).
            write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/lowy/ksiega/" + name},
                        "oversized_in_gui": True},
                       "items", "lowy", "ksiega", name + ".json")


def book():
    providers = []
    for i in range(len(BOOK_ZONES)+1):
        page = book_page(i)
        for half in range(2):
            file = "strona_%02d.png" % (2*i+half)
            save(page.crop((176*half, 0, 176*(half+1), 256)), "textures", "font", "ksiega", file)
            providers.append({"type": "bitmap", "file": "mchosting:font/ksiega/" + file,
                              "height": 128, "ascent": ascent_for(0), "chars": [chr(0xE100 + 2*i+half)]})
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    write_json({"providers": providers}, "font", "ksiega.json")
    book_animals()
    import collection_icons
    collection_icons.build(sys.modules[__name__])

# ---------------------------------------------------------------------------------------------
# Windows of the smaller menus (pl.mchosting.server.lowy.WindowGlyphs and the hub's profile): a
# 6 row chest with a dark background, a coloured header over the title line and the first row
# (left empty by the menus) with the menu's name, soft slot frames and the player's inventory.
# Font mchosting:okna; window i uses the characters U+E200 + 4*i .. +3 (background quarters).
# Order must match WindowGlyphs.Window (and HubWindow in the hub).

WINDOWS = [
    ("glowne", "Łowcy Okazów", "Sklepy, zwierzęta i Twoje postępy", "#3fbf6a"),
    ("bronie", "Sklep z bronią", "Wybierz kolejny model", "#e0a030"),
    ("ulepszenia", "Ulepszenia", "Kupujesz za monety łowcy", "#3fbf6a"),
    ("tarcze", "Tarcze treningowe", "Więcej zasięgu za każde trafienie", "#e0504a"),
    ("podroz", "Podróż do krain", "Lewy: za darmo • Prawy: szybki skok", "#8a5ae0"),
    ("odrodzenie", "Odrodzenie", "Droga przez wszystkie krainy", "#b060ff"),
    ("odrodzenie_pytanie", "Na pewno?", "Odrodzenie zaczyna grę od nowa", "#b060ff"),
    None,  # was "Wygląd zagrody", withdrawn 23.12.2026: the numbers of the windows after it stay
    ("skrzynki", "Skrzynki", "Klucze za mcoiny, nagrody na kole", "#c060ff"),
    None,  # was "Ślady strzałów", withdrawn 23.12.2026: the extras of a shot have a window of their own (lowy_extras_gui.py)
    ("profil", "Twój profil", "Twoje postępy w grach", "#ffb02e"),
    # The mcoin shop's sections (kosmetyki: Pack.window, in the order of the Slot enum), then the sets.
    ("aury", "Aury", "Kolorowe cząsteczki wokół Ciebie", "#8a5ae0"),
    ("peleryny", "Peleryny", "Powiewa za Tobą, gdy biegniesz", "#3a6ad8"),
    ("ozdoby", "Latające ozdoby", "Unoszą się nad Tobą i lecą za Tobą", "#d84a7a"),
    ("pety", "Chodzące pety", "Mały zwierzak, który chodzi za Tobą", "#2fb0c8"),
    ("latajace", "Latające pety", "Mały zwierzak, który lata obok Ciebie", "#8a6ae8"),
    ("zestawy", "Moje zestawy", "Zapisane stroje: założysz je jednym klikiem", "#c060ff"),
    # Friends (znajomi: FriendWindows).
    ("znajomi", "Znajomi", "Lewy klik: dołącz do gry, prawy: usuń", "#c060ff"),
    ("zaproszenia", "Zaproszenia", "Lewy klik: akceptuj, prawy: odrzuć", "#c060ff"),
    ("zapros", "Zaproś do znajomych", "Gracze online, kliknij, aby zaprosić", "#c060ff"),
    ("usun", "Usunąć ze znajomych?", "Tego nie da się cofnąć", "#e0504a"),
    # Low header (no subtitle): over the title line only, so all six rows stay for the animals.
    # The menu writes its counter (e.g. 12/30) into the header itself.
    ("zagroda", "Twoje zwierzęta", None, "#3fbf6a"),
    ("druzyna", "Drużyna pomocników", None, "#b060ff"),
    # The Smecz! shop (smecz: ShopWindow): its own picture header, drawn in smecz_shop.
    ("smecz_sklep", "Sklep Smecz!", "", "#ff8a2b"),
    ("bankier", "Bankier", "Bonusy za punkty odrodzenia", "#ffc650"),
    ("handel", "", None, "#56e9ff"),
    ("kolo", "", None, "#ffc650"),
    ("smecz_mecz", "Smecz!  Wybierz mecz", None, "#ffaa33"),
    # The headwear section of the mcoin shop (kosmetyki: Pack.HEAD_WINDOW). New windows go at the
    # end, so the numbers of the ones above never change.
    ("glowa", "Na głowę", "Czapki, fryzury, maski i zwierzaki", "#ffb02e"),
    ("rekawice", "Rękawice", "Idą za Twoimi rękami, błyskają przy uderzeniu", "#ff7a2e"),
    ("buty", "Buty", "Zostawiają ślad przy chodzeniu i lądowaniu", "#4ac8ff"),
    ("sklepy_gier", "Sklepy gier", "Dodatki do gry, w której jesteś", "#c060ff"),
    # The machines in the walls of the tunnel (lowy: MachineMenus).
    ("mieszalnik", "Mieszalnik", "Wrzuć 3–10 zwierząt, wyjdzie jedno nowe", "#c070ff"),
    ("kuznia", "Kuźnia blasku", "Wybierz zwierzę do ulepszenia", "#ffaa00"),
    ("kuznia_mlot", "Kuźnia blasku", "Umaszczenie o poziom wyżej", "#ffaa00"),
    ("zlobek", "Żłobek", "Zostaw zwierzę, a może urosnąć", "#6bff8f"),
    ("zlobek_czas", "Żłobek", "Na jak długo zostawić?", "#6bff8f"),
    ("mieszalnik_wynik", "Mieszalnik", "Ile zarabia nowe zwierzę?", "#c070ff"),
    ("kompas", "Kompas teleportacji", "Kliknij miejsce, a od razu tam będziesz", "#4fe3ff"),
]


def window_background(title, subtitle, accent):
    w, h = 176, 222
    Z = 2
    image = Image.new("RGBA", (w * Z, h * Z), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    s = lambda v: round(v * Z)
    panel = (22, 24, 30, 255)
    rounded(d, (0, 0, s(w) - 1, s(h) - 1), s(6), panel, (60, 64, 76, 255), Z)
    a = hexrgb(accent)
    compact = subtitle is None
    head_h = 16 if compact else 34
    head = Image.new("RGBA", (s(w), s(head_h)))
    hd = ImageDraw.Draw(head)
    for y in range(s(head_h)):
        t = y / s(head_h)
        hd.line((0, y, s(w), y), fill=mix(mix(a, panel, 0.2), panel, t * (0.6 if compact else 0.9)))
    mask = Image.new("L", head.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((Z, Z, s(w) - 2 * Z, s(head_h + 6)), radius=s(5), fill=255)
    image.paste(head, (0, 0), mask)
    d = ImageDraw.Draw(image)
    d.line((s(6), s(head_h), s(w - 6), s(head_h)), fill=mix(a, panel, 0.35), width=Z)
    f = font(s(9 if compact else 11))
    while f.getlength(title) > s(120 if compact else 160):
        f = font(f.size - 1)
    d.text((s(8), s(2 if compact else 4)), title, font=f, fill=(255, 255, 255, 255), stroke_width=1,
           stroke_fill=(0, 0, 0, 255))
    if not compact:
        d.text((s(8), s(20)), subtitle, font=font(s(6)), fill=(205, 210, 222, 255))
    # Soft frames for the chest rows under the header and a bar under the bottom row.
    rounded(d, (s(6), s(106), s(w - 6), s(125)), s(4), (28, 30, 38, 255))
    for row in range(0 if compact else 1, 6):
        for col in range(9):
            x, y = 7 + 18 * col, 17 + 18 * row
            rounded(d, (s(x + 1), s(y + 1), s(x + 17) - 1, s(y + 17) - 1), s(3), (34, 37, 45, 255),
                    (46, 50, 60, 255), 1)
    d.text((s(8), s(128)), "Ekwipunek", font=font(s(5)), fill=(110, 116, 130, 255))
    for row in range(4):
        y = 139 + 18 * row + (4 if row == 3 else 0)
        for col in range(9):
            x = 7 + 18 * col
            rounded(d, (s(x + 1), s(y + 1), s(x + 17) - 1, s(y + 17) - 1), s(3), (32, 35, 42, 255))
    return image


def windows():
    providers = []
    import menu_art
    for i, window in enumerate(WINDOWS):
        if window is None:
            continue
        key, title, subtitle, _ = window
        bg = menu_art.panel(sys.modules[__name__], key, title, subtitle)
        for q in range(4):
            x, y = (q % 2) * 176, (q // 2) * 222
            file = f"{key}_{q}.png"
            save(bg.crop((x, y, x + 176, y + 222)), "textures", "font", "okna", file)
            providers.append({"type": "bitmap", "file": "mchosting:font/okna/" + file, "height": 111,
                              "ascent": ascent_for(111 * (q // 2)), "chars": [chr(0xE200 + 4 * i + q)]})
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    write_json({"providers": providers}, "font", "okna.json")


def pack_meta():
    write_json({"pack": {
        "description": "mchosting.pl: menu gier, bronie i kosmetyki",
        "min_format": MIN_FORMAT,
        "max_format": MAX_FORMAT,
    }}, "pack.mcmeta", base=OUT)
    icon = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    d = ImageDraw.Draw(icon)
    d.rounded_rectangle((4, 4, 123, 123), radius=24, fill=(24, 26, 31, 255), outline=(255, 176, 46, 255), width=6)
    f = font(58)
    d.text((64 - f.getlength("mc") / 2, 30), "mc", font=f, fill=(255, 176, 46, 255))
    icon.save(os.path.join(OUT, "pack.png"))


def build_zip():
    os.makedirs(os.path.dirname(ZIP), exist_ok=True)
    files = []
    for base, _, names in os.walk(OUT):
        for name in names:
            files.append(os.path.relpath(os.path.join(base, name), OUT))
    with zipfile.ZipFile(ZIP, "w", zipfile.ZIP_DEFLATED) as z:
        import reveal_assets
        reveal_assets.build(z)
        # Composed tracks live outside the regenerated pack tree.
        for filename in ("sounds.json", "lobby.ogg", "roll.ogg", "sigma.ogg"):
            folder = "" if filename == "sounds.json" else "sounds/music/"
            info = zipfile.ZipInfo("assets/mchosting/" + folder + filename, date_time=(2026, 1, 1, 0, 0, 0))
            with open(os.path.join(ROOT, "audio", filename), "rb") as f:
                z.writestr(info, f.read())
        # Sounds of weapons in Legends (legendy_sfx.py, legendy_attack_sfx.py in the folder atak) and in Łowcy (lowy_sfx.py)
        # also live outside the pack tree.
        for folder in ("legendy", "lowy"):
            home = os.path.join(ROOT, "audio", folder)
            for path in sorted(glob.glob(os.path.join(home, "**", "*.ogg"), recursive=True)):
                name = os.path.relpath(path, home).replace(os.sep, "/")
                info = zipfile.ZipInfo(f"assets/mchosting/sounds/{folder}/{name}", date_time=(2026, 1, 1, 0, 0, 0))
                with open(path, "rb") as f:
                    z.writestr(info, f.read())
        for rel in sorted(files):
            info = zipfile.ZipInfo(rel.replace(os.sep, "/"), date_time=(2026, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            with open(os.path.join(OUT, rel), "rb") as f:
                z.writestr(info, f.read())
    with open(ZIP, "rb") as f:
        print("pack:", ZIP, "sha1", hashlib.sha1(f.read()).hexdigest())


# ---------------------------------------------------------------------------------------------
# The Smecz! volleyball (pl.mchosting.server.smecz.Match): an ItemDisplay with the item model
# mchosting:smecz/pilka. Three crossing boxes make a rounded ball; each face shows the classic
# curved panels in white, blue and yellow.

def ball_texture():
    size = 64
    image = Image.new("RGBA", (size, size), hexrgb("#f7f7f2"))
    d = ImageDraw.Draw(image)
    blue, yellow, seam = hexrgb("#2f6fe0"), hexrgb("#ffcc1f"), hexrgb("#1c2c55")

    def curve(y0, bend):
        return [(x, y0 + bend * math.sin(math.pi * x / (size - 1))) for x in range(size)]

    # Three curved panels: blue on top, white in the middle, yellow below, like a real ball.
    top, bottom = curve(20, 7), curve(44, -7)
    d.polygon([(0, 0), (size - 1, 0)] + top[::-1], fill=blue)
    d.polygon(bottom + [(size - 1, size - 1), (0, size - 1)], fill=yellow)
    d.line(top, fill=seam, width=2)
    d.line(bottom, fill=seam, width=2)
    d.line(curve(32, 0), fill=hexrgb("#d9d9d2"), width=1)
    # Soft shading at the edges, so the boxes read as one round ball.
    shade = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    sd = ImageDraw.Draw(shade)
    for i in range(6):
        sd.rectangle((i, i, size - 1 - i, size - 1 - i), outline=(0, 0, 0, 40 - i * 6))
    image.alpha_composite(shade)
    return image


def ball():
    save(ball_texture(), "textures", "item", "smecz", "pilka.png")
    face = lambda: {f: {"uv": [0, 0, 16, 16], "texture": "#ball"} for f in
                    ("north", "south", "east", "west", "up", "down")}
    elements = [
        {"from": [2, 3, 3], "to": [14, 13, 13], "faces": face()},
        {"from": [3, 2, 3], "to": [13, 14, 13], "faces": face()},
        {"from": [3, 3, 2], "to": [13, 13, 14], "faces": face()},
    ]
    model = {
        "textures": {"ball": "mchosting:item/smecz/pilka", "particle": "mchosting:item/smecz/pilka"},
        "elements": elements,
        "display": {"fixed": {"scale": [1, 1, 1]}, "gui": {"rotation": [30, 45, 0], "scale": [0.8, 0.8, 0.8]}},
    }
    write_json(model, "models", "item", "smecz", "pilka.json")
    write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/smecz/pilka"}},
               "items", "smecz", "pilka.json")


def main():
    if "--zip-only" in sys.argv:
        build_zip()
        return
    if os.path.exists(OUT):
        shutil.rmtree(OUT)
    os.makedirs(OUT)
    pack_meta()
    weapons()
    gui()
    book()
    windows()
    shop()
    ball()
    legendy.build(sys.modules[__name__])
    legendy.bosses(sys.modules[__name__])
    import legendy_danger
    import legendy_fx
    import legendy_weapons
    import legendy_attacks
    legendy_weapons.build(sys.modules[__name__])
    legendy_fx.build(sys.modules[__name__])
    legendy_danger.build(sys.modules[__name__])
    legendy_attacks.build(sys.modules[__name__])
    import legendy_companion_attacks
    legendy_companion_attacks.build(sys.modules[__name__])
    legendy.eggs(sys.modules[__name__])
    from v2.build import generate
    legendy.evolutions(sys.modules[__name__], heroes=())  # shared materials
    generate()
    legendy.silhouettes(sys.modules[__name__])
    from v2.ultimate_build import generate as ultimates
    ultimates()
    import legends_ui
    legends_ui.build(sys.modules[__name__])
    import legends_hud
    legends_hud.build(sys.modules[__name__])
    import legendy_tutorial
    legendy_tutorial.build(sys.modules[__name__])
    import legendy_loading
    legendy_loading.build()
    import legendy_armor
    legendy_armor.build(sys.modules[__name__])
    # 2026-12 rebuild of Legends (docs/legendy-przebudowa.md): menus, Colosseum showpieces, foes.
    import legendy_gui
    legendy_gui.build(sys.modules[__name__])
    for name in ("legendy_aurelion", "legendy_guardians", "legendy_foes", "legendy_plaza", "legendy_crystal",
                 "legendy_portal", "legendy_scena", "hub_ball"):
        __import__(name).build(sys.modules[__name__])
    forest.build(sys.modules[__name__])
    import smecz_shop

    smecz_shop.build(sys.modules[__name__])
    import skrzynie

    skrzynie.build(sys.modules[__name__])
    import gem_pets
    gem_pets.build()
    import tab_art

    tab_art.build(sys.modules[__name__])
    import sidebar_art

    sidebar_art.build(sys.modules[__name__])
    build_zip()


if __name__ == "__main__":
    sys.exit(main())
