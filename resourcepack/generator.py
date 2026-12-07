#!/usr/bin/env python3
"""Builds the mchosting.pl server resource pack: the game menu look, Łowcy Okazów weapons and the
mcoin shop with its cosmetics.

Everything is drawn here, nothing is copied from Minecraft or other games. Run:
    python3 resourcepack/generator.py
It writes resourcepack/pack/ (the pack as files, kept in git) and resourcepack/build/mchosting-pack.zip.
With --zip-only it only packs resourcepack/pack/ again (the deploy workflow does that).
"""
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

ROOT = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(ROOT, "pack")
ZIP = os.path.join(ROOT, "build", "mchosting-pack.zip")
NS = os.path.join(OUT, "assets", "mchosting")
FONT_BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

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
            # Held upright like a sword (Fiq: crossbow-style held them sideways).
            weapon(draw_gun(light, dark, name, theme), "", index * 10, HANDHELD_DISPLAY, flip=False)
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
TILES = ["LOWY", "SPLEEF", "TNT_RUN", "PARKOUR", "DUELS", "UNKNOWN", "SMECZ"]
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


TILE_LOOKS = {
    "LOWY": tile_lowy,
    "SPLEEF": lambda: tile("Spleef", "#4fc3f7", "#b3e5fc", paint_spleef),
    "TNT_RUN": lambda: tile("TNT Run", "#ff8a65", "#ffe0b2", paint_tntrun),
    "PARKOUR": lambda: tile("Parkour", "#9575cd", "#d1c4e9", paint_parkour),
    "DUELS": lambda: tile("Duels", "#c62828", "#ff8a80", paint_duels),
    "UNKNOWN": tile_unknown,
    "SMECZ": lambda: tile("Smecz!", "#ffb02e", "#ff5a3c", paint_smecz),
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
    bg = background().resize((176 * 2, 222 * 2), Image.LANCZOS)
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
        image = TILE_LOOKS[key]()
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
    icons = {
        "tab_polecane": gui_icon(icon_star((255, 214, 64, 255))),
        "tab_polecane_off": gui_icon(icon_star((150, 150, 160, 255))),
        "tab_popularne": gui_icon(icon_fire((255, 112, 40, 255))),
        "tab_popularne_off": gui_icon(icon_fire((150, 150, 160, 255))),
        "tab_wszystkie": gui_icon(icon_grid((90, 200, 255, 255))),
        "tab_wszystkie_off": gui_icon(icon_grid((150, 150, 160, 255))),
        "close": gui_icon(icon_close),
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

SHOP_TILES = ["AURY", "SKRZYDLA", "NAKRYCIA", "PETY", "SKRZYNKI", "SLADY", "PETY_LATAJACE"]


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
    "SKRZYDLA": ("Szarfy", "#2a3a6b", "#0c1230", lambda d, big: paint_szarfy(d, big)),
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


def headwear():
    looks = {
        "aureola": ({"side": halo_texture()},
                    [box([2, 15, 2], [14, 15.5, 14], ("up", "down"), light=15)]),
    }
    for name, (textures, elements) in looks.items():
        refs = {}
        for key, image in textures.items():
            save(image, "textures", "item", "kosmetyki", f"{name}_{key}.png")
            refs[key] = f"mchosting:item/kosmetyki/{name}_{key}"
        refs["particle"] = refs["side"]
        write_json({"textures": refs, "gui_light": "side", "display": HEAD_DISPLAY, "elements": elements},
                   "models", "item", "kosmetyki", name + ".json")
        write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/kosmetyki/{name}"}},
                   "items", "kosmetyki", name + ".json")


# ---- back ornaments: a solid 3D piece behind the back and two ribbons hanging from its arms ----
# The plugin (kosmetyki Wearers) swings the ribbons on their own, so they lag behind the player.

BACK = 64  # texture size of a back piece
BACK_K = 4  # drawn this many times larger, then scaled down

# name: (metal light, metal dark, accent, gem, ribbon, ribbon dark, motif, glowing)
BACK_LOOKS = {
    "szarfa_slonca": ("#ffd75a", "#7a4f00", "#2a2a33", "#ff9a1f", "#ffb43a", "#b0560a", "sun", False),
    "szarfa_serca": ("#f2c14e", "#5a3a00", "#141016", "#ff2a4a", "#ffb3cf", "#c0507a", "heart", False),
    "szarfa_nefrytu": ("#e6b84a", "#5a3e08", "#1f7a5a", "#3fffc0", "#3fd6b4", "#0f5a4a", "jade", False),
    "szarfa_cierni": ("#efe6cf", "#6b5a3a", "#5a2a86", "#5ff0ff", "#9a5ae0", "#3a1a66", "thorn", False),
    "szarfa_lazuru": ("#ffd24a", "#6b4400", "#1a1a22", "#2ee6ff", "#ffcf6a", "#c0781a", "dragon", False),
    "szarfa_plomieni": ("#ffcf3a", "#8a2a00", "#ff4a10", "#fff27a", "#ff5a1f", "#8a1000", "flame", True),
}


def gem(d, cx, cy, rx, ry, color, dark):
    """A cut gem: dark rim, the colour, a bright shine at the top-left."""
    c = hexrgb(color)
    d.ellipse((cx - rx, cy - ry, cx + rx, cy + ry), fill=hexrgb(dark))
    d.ellipse((cx - rx * 0.78, cy - ry * 0.78, cx + rx * 0.78, cy + ry * 0.78), fill=c)
    d.ellipse((cx - rx * 0.5, cy - ry * 0.55, cx + rx * 0.05, cy - ry * 0.05), fill=mix(c, (255, 255, 255, 255), 0.6))


def bezier(p0, p1, p2, steps=14):
    out = []
    for i in range(steps + 1):
        t = i / steps
        out.append(((1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0],
                    (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1]))
    return out


# Where a ribbon hangs from the piece, in pixels of the 64x64 picture (the right one; the left one
# is mirrored). Must match RIBBON_X and RIBBON_Y in kosmetyki Wearers.
BACK_HOOK = (25, 38)


def back_half(d, k, look, sign):
    """One side of the piece, mirrored by sign: a big horn-shaped blade sweeping up and out, a
    lower arm ending in the hook the ribbon hangs from, and a dagger pointing down."""
    light, dark, accent, gem_c, _, _, motif, _ = look
    cx = 32 * k
    lt, ol, ac = hexrgb(light), hexrgb(dark), hexrgb(accent)
    X = lambda x: cx + sign * x * k
    Y = lambda y: y * k
    # the horn: outer and inner edge from the middle to the tip
    outer = bezier((X(4), Y(36)), (X(6), Y(2)), (X(31), Y(1)))
    inner = bezier((X(10), Y(28)), (X(16), Y(13)), (X(31), Y(1)))
    if motif == "thorn":
        for (x, y) in outer[3:-2:2]:
            d.polygon([(x - 2 * k, y + 1 * k), (x + sign * 2 * k, y - 7 * k), (x + 2 * k, y + 1 * k)], fill=lt, outline=ol)
    if motif == "flame":
        for (x, y) in outer[2:-1:2]:
            d.polygon([(x - 2.5 * k, y + 2 * k), (x - sign * 1 * k, y - 8 * k), (x + 2.5 * k, y + 2 * k)],
                      fill=hexrgb(gem_c), outline=ac)
    horn = outer + inner[::-1]
    d.polygon(horn, fill=lt, outline=ol, width=k)
    mid = [((a[0] * 0.5 + b[0] * 0.5), (a[1] * 0.5 + b[1] * 0.5)) for a, b in zip(outer, inner)]
    inlay = [((a[0] * 0.65 + b[0] * 0.35), (a[1] * 0.65 + b[1] * 0.35)) for a, b in zip(outer, mid)]
    d.polygon(inlay[1:-3] + mid[1:-3][::-1], fill=ac)
    # a second, smaller blade under the horn
    outer2 = bezier((X(8), Y(38)), (X(18), Y(16)), (X(31), Y(18)))
    inner2 = bezier((X(10), Y(33)), (X(20), Y(24)), (X(31), Y(18)))
    d.polygon(outer2 + inner2[::-1], fill=lt, outline=ol, width=k)
    # the lower arm out to the hook
    hx, hy = X(BACK_HOOK[0]), Y(BACK_HOOK[1])
    d.line((X(8), Y(37), hx, hy), fill=ol, width=int(3.2 * k))
    d.line((X(8), Y(37), hx, hy), fill=lt, width=int(1.8 * k))
    d.ellipse((hx - 3.6 * k, hy - 3.6 * k, hx + 3.6 * k, hy + 3.6 * k), fill=lt, outline=ol, width=k)
    d.ellipse((hx - 1.4 * k, hy - 1.4 * k, hx + 1.4 * k, hy + 1.4 * k), fill=(0, 0, 0, 0))
    # dagger pointing down and out
    d.polygon([(X(8), Y(41)), (X(20), Y(55)), (X(10), Y(46))], fill=lt, outline=ol)
    d.polygon([(X(9), Y(43)), (X(19), Y(54)), (X(11), Y(45.5))], fill=mix(lt, (255, 255, 255, 255), 0.4))
    # gem on the horn
    gx, gy = mid[5]
    if motif == "sun":
        d.ellipse((gx - 4 * k, gy - 4 * k, gx + 4 * k, gy + 4 * k), fill=(40, 40, 48, 255), outline=ol, width=k)
        d.ellipse((gx - 2.5 * k, gy - 3 * k, gx - 0.5 * k, gy - 1 * k), fill=(150, 150, 170, 255))
    else:
        gem(d, gx, gy, 2.6 * k, 2.6 * k, gem_c, dark)


def back_center(d, k, look):
    """The middle: a crest on top, a medallion with a big gem, a pendant below."""
    light, dark, accent, gem_c, _, _, motif, _ = look
    cx = 32 * k
    lt, ol = hexrgb(light), hexrgb(dark)
    if motif == "jade":  # a tall sceptre through the middle
        d.rectangle((cx - 2.2 * k, 3 * k, cx + 2.2 * k, 60 * k), fill=lt, outline=ol, width=k)
        d.polygon([(cx, 0), (cx - 4 * k, 7 * k), (cx + 4 * k, 7 * k)], fill=lt, outline=ol)
        for sign in (-1, 1):  # jade blades
            d.polygon([(cx + sign * 3 * k, 44 * k), (cx + sign * 15 * k, 50 * k), (cx + sign * 13 * k, 60 * k),
                       (cx + sign * 4 * k, 52 * k)], fill=hexrgb(accent), outline=ol)
    if motif == "sun":  # a ring around the middle
        d.ellipse((cx - 15 * k, 12 * k, cx + 15 * k, 42 * k), outline=ol, width=5 * k)
        d.ellipse((cx - 14 * k, 13 * k, cx + 14 * k, 41 * k), outline=lt, width=3 * k)
    # crest
    crest = [(cx, 2 * k), (cx - 5 * k, 12 * k), (cx - 9 * k, 9 * k), (cx - 7 * k, 20 * k), (cx + 7 * k, 20 * k),
             (cx + 9 * k, 9 * k), (cx + 5 * k, 12 * k)]
    d.polygon(crest, fill=lt, outline=ol, width=k)
    gem(d, cx, 13 * k, 2 * k, 2.6 * k, gem_c, dark)
    # medallion
    if motif == "heart":
        h = [(cx, 39 * k), (cx - 10 * k, 29 * k), (cx - 9 * k, 22 * k), (cx - 4 * k, 20 * k), (cx, 24 * k),
             (cx + 4 * k, 20 * k), (cx + 9 * k, 22 * k), (cx + 10 * k, 29 * k)]
        d.polygon(h, fill=lt, outline=ol, width=k)
        d.polygon([(x * 0.7 + cx * 0.3, y * 0.7 + 29 * k * 0.3) for x, y in h], fill=hexrgb(gem_c))
    else:
        d.ellipse((cx - 9 * k, 21 * k, cx + 9 * k, 37 * k), fill=lt, outline=ol, width=k)
        gem(d, cx, 29 * k, 5.5 * k, 6 * k, gem_c, dark)
    # pendant under the medallion
    d.polygon([(cx - 5 * k, 37 * k), (cx + 5 * k, 37 * k), (cx + 3 * k, 47 * k), (cx, 51 * k), (cx - 3 * k, 47 * k)],
              fill=lt, outline=ol, width=k)
    gem(d, cx, 43 * k, 2.2 * k, 3 * k, gem_c, dark)


def back_piece(look, size=BACK):
    k = BACK_K * size // 64
    big = 64 * k
    image = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    for sign in (-1, 1):
        back_half(d, k, look, sign)
    back_center(d, k, look)
    small = image.resize((size, size), Image.LANCZOS)
    alpha = small.split()[3].point(lambda a: 255 if a > 110 else 0)
    small.putalpha(alpha)
    return small


def ribbon(look, size=64):
    """A ribbon hanging down with a soft wave, a pattern along it and a heavy pendant at the end."""
    light, dark, _, gem_c, color, color_dark, motif, _ = look
    k = 4 * size // 64
    big = size * k
    image = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    half = 6 * k
    centre = lambda y: big / 2 + math.sin(y / big * math.pi * 1.6) * 3 * k
    top, end = 1 * k, big * 0.62
    left = [(centre(y) - half, y) for y in range(int(top), int(end), k)]
    right = [(centre(y) + half, y) for y in range(int(top), int(end), k)]
    d.polygon(left + right[::-1], fill=hexrgb(color), outline=hexrgb(color_dark), width=k)
    for x, y in left[::2]:  # darker inner stripe
        d.line(((x + half * 0.35, y), (x + half * 0.35, y + k)), fill=hexrgb(color_dark), width=k)
        d.line(((x + half * 1.65, y), (x + half * 1.65, y + k)), fill=hexrgb(color_dark), width=k)
    for i, y in enumerate(range(int(top + 8 * k), int(end - 6 * k), 12 * k)):  # little motifs along it
        x = centre(y)
        c = hexrgb(light) if motif != "heart" else hexrgb(gem_c)
        d.polygon([(x, y - 2.5 * k), (x + 2 * k, y), (x, y + 2.5 * k), (x - 2 * k, y)], fill=c)
    # pendant
    q = k * 1.6
    px, py = centre(end), end + 6 * q
    lt, ol = hexrgb(light), hexrgb(dark)
    d.rectangle((px - 3 * q, end - 2 * q, px + 3 * q, end + 2 * q), fill=lt, outline=ol, width=k)
    if motif == "heart":
        h = [(px, py + 11 * q), (px - 8 * q, py + 2 * q), (px - 7 * q, py - 4 * q), (px - 3 * q, py - 5 * q),
             (px, py - 2 * q), (px + 3 * q, py - 5 * q), (px + 7 * q, py - 4 * q), (px + 8 * q, py + 2 * q)]
        d.polygon(h, fill=lt, outline=ol, width=k)
        d.polygon([(x * 0.68 + px * 0.32, y * 0.68 + py * 0.32) for x, y in h], fill=hexrgb(gem_c))
    elif motif == "flame":
        d.polygon([(px, py + 11 * q), (px - 6 * q, py), (px - 2 * q, py - 6 * q), (px, py - 2 * q),
                   (px + 2 * q, py - 6 * q), (px + 6 * q, py)], fill=hexrgb(gem_c), outline=hexrgb(color_dark), width=k)
    else:
        d.polygon([(px, py - 5 * q), (px + 7 * q, py + 1 * q), (px + 5 * q, py + 8 * q), (px, py + 11 * q),
                   (px - 5 * q, py + 8 * q), (px - 7 * q, py + 1 * q)], fill=lt, outline=ol, width=k)
        gem(d, px, py + 3 * q, 3 * q, 4 * q, gem_c, dark)
    small = image.resize((size, size), Image.LANCZOS)
    small.putalpha(small.split()[3].point(lambda a: 255 if a > 100 else 0))
    return small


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


BACK_DISPLAY = {
    "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


def back_ornaments():
    for name, look in BACK_LOOKS.items():
        glowing = look[7]
        piece = back_piece(look)
        save(piece, "textures", "item", "kosmetyki", name + ".png")
        tex = f"mchosting:item/kosmetyki/{name}"
        write_json({"textures": {"layer0": tex, "particle": tex}, "gui_light": "front", "display": BACK_DISPLAY,
                    "elements": voxels(piece, 1.6, 15 if glowing else 0)},
                   "models", "item", "kosmetyki", name + ".json", compact=True)
        write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/kosmetyki/{name}"}},
                   "items", "kosmetyki", name + ".json")
        strip = ribbon(look)
        save(strip, "textures", "item", "kosmetyki", name + "_wstega.png")
        write_json({"textures": {"layer0": tex + "_wstega", "particle": tex + "_wstega"}, "gui_light": "front",
                    "display": BACK_DISPLAY, "elements": voxels(strip, 0.5, 15 if glowing else 0)},
                   "models", "item", "kosmetyki", name + "_wstega.json", compact=True)
        write_json({"model": {"type": "minecraft:model", "model": f"mchosting:item/kosmetyki/{name}_wstega"}},
                   "items", "kosmetyki", name + "_wstega.json")


def back_preview(name, size=256):
    """The piece with both ribbons hanging from its hooks, for the shop tile and previews."""
    look = BACK_LOOKS[name]
    piece = back_piece(look, 256).resize((size, size), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, int(size * 1.22)), (0, 0, 0, 0))
    length = int(size * 0.62)
    strip = ribbon(look, 128).resize((length, length), Image.LANCZOS)
    for sign in (-1, 1):
        hx = size / 2 + sign * BACK_HOOK[0] * size / 64
        canvas.alpha_composite(strip, (int(hx - length / 2), int(BACK_HOOK[1] * size / 64)))
    canvas.alpha_composite(piece, (0, 0))
    return canvas


def paint_szarfy(d, big):
    image = d._image
    preview = back_preview("szarfa_lazuru", int(big * 0.7))
    image.alpha_composite(preview, (int(big * 0.15), int(big * 0.02)))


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
    bg = shop_background().resize((176 * 2, 222 * 2), Image.LANCZOS)
    for i, char in enumerate(BG_PARTS):
        x, y = (i % 2) * 176, (i // 2) * 222
        save(bg.crop((x, y, x + 176, y + 222)), "textures", "font", "sklep", f"background_{i}.png")
        providers.append({"type": "bitmap", "file": f"mchosting:font/sklep/background_{i}.png",
                          "height": 111, "ascent": ascent_for(111 * (i // 2)), "chars": [char]})
    for i, key in enumerate(SHOP_TILES):
        name, top, bottom, painter = SHOP_TILE_LOOKS[key]
        file = key.lower()
        save(shop_tile(name, top, bottom, painter), "textures", "font", "sklep", "tile_" + file + ".png")
        for row_top, base in ((SHOP_ROW_A_TOP, 0xE010), (SHOP_ROW_B_TOP, 0xE020)):
            providers.append({"type": "bitmap", "file": f"mchosting:font/sklep/tile_{file}.png",
                              "height": SHOP_TILE, "ascent": ascent_for(row_top), "chars": [chr(base + i)]})
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    write_json({"providers": providers}, "font", "sklep.json")
    back_ornaments()
    flying_pets()
    headwear()


# ---------------------------------------------------------------------------------------------
# The book of catches in Łowcy Okazów (pl.mchosting.server.lowy.BookGlyphs): the right part of a
# 6 row chest (7 slots wide, 5 rows high) is a coloured page of the chosen zone, drawn by the
# title with the font mchosting:ksiega (U+E100 + the zone's number). Animals not caught yet show
# as a dark silhouette with a question mark (mchosting:lowy/sylwetka).

BOOK_ZONES = [
    ("Łąka", "#7cdb4c", "grass"), ("Las", "#3fa34d", "leaves"), ("Sawanna", "#d9a23b", "grass"),
    ("Pustynia", "#f1d77a", "dunes"), ("Dżungla", "#38c24a", "leaves"), ("Bagno", "#6f9a74", "water"),
    ("Wyspa grzybowa", "#c46ad1", "spots"), ("Tajga", "#5f9a6a", "leaves"), ("Szczyty", "#b8c4cc", "rocks"),
    ("Tundra", "#bfe9ff", "snow"), ("Jaskinie", "#a08a78", "rocks"), ("Głębiny", "#2fa3b5", "water"),
    ("Karmazynowy las", "#e04848", "spots"), ("Wypaczony las", "#2bd6bf", "spots"),
    ("Dolina dusz", "#7fe3f0", "snow"), ("Kraina Endu", "#e8e08a", "stars"),
]
BOOK_W, BOOK_H = 126, 90  # 7 x 5 slots
BOOK_LEFT, BOOK_TOP = 43, 17


def book_page(name, color, pattern):
    S = 4
    W, H = BOOK_W * S, BOOK_H * S
    base = hexrgb(color)
    light = mix(base, (255, 255, 255, 255), 0.35)
    dark = mix(base, (0, 0, 0, 255), 0.45)
    image = gradient((W, H), "#%02x%02x%02x" % light[:3], "#%02x%02x%02x" % dark[:3])
    d = ImageDraw.Draw(image)
    rnd = random.Random(name)
    over = mix(base, (255, 255, 255, 255), 0.6)[:3] + (70,)
    under = mix(base, (0, 0, 0, 255), 0.6)[:3] + (60,)
    for _ in range(60):
        x, y = rnd.randint(0, W), rnd.randint(18 * S, H)
        if pattern == "grass":
            d.line((x, y, x - S, y - 3 * S), fill=over, width=S // 2 + 1)
            d.line((x, y, x + S, y - 3 * S), fill=over, width=S // 2 + 1)
        elif pattern == "leaves":
            d.ellipse((x - 2 * S, y - S, x + 2 * S, y + S), fill=under)
        elif pattern == "dunes":
            d.arc((x - 8 * S, y - 2 * S, x + 8 * S, y + 2 * S), 200, 340, fill=under, width=S // 2 + 1)
        elif pattern == "water":
            d.arc((x - 4 * S, y - S, x, y + S), 180, 360, fill=over, width=S // 2 + 1)
            d.arc((x, y - S, x + 4 * S, y + S), 0, 180, fill=over, width=S // 2 + 1)
        elif pattern == "spots":
            r = rnd.randint(S, 3 * S)
            d.ellipse((x - r, y - r, x + r, y + r), fill=over)
        elif pattern == "rocks":
            d.polygon([(x, y), (x + 3 * S, y - 2 * S), (x + 5 * S, y + S)], fill=under)
        elif pattern == "snow":
            d.ellipse((x - S // 2, y - S // 2, x + S // 2, y + S // 2), fill=(255, 255, 255, 150))
        else:  # stars
            d.line((x - S, y, x + S, y), fill=(255, 255, 255, 160), width=2)
            d.line((x, y - S, x, y + S), fill=(255, 255, 255, 160), width=2)
    # Banner with the zone's name.
    d.rounded_rectangle((3 * S, 2 * S, W - 3 * S, 15 * S), radius=3 * S, fill=(0, 0, 0, 110))
    f = font(9 * S)
    d.text(((W - f.getlength(name)) / 2, 3 * S), name, font=f, fill=(255, 255, 255, 255),
           stroke_width=S // 2, stroke_fill=(0, 0, 0, 255))
    d.rounded_rectangle((0, 0, W - 1, H - 1), radius=4 * S, outline=dark, width=S)
    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, W - 1, H - 1), radius=4 * S, fill=255)
    image.putalpha(mask)
    # Font glyphs must fit in 256 pixels: twice the size it shows.
    return image.resize((BOOK_W * 2, BOOK_H * 2), Image.LANCZOS)


def silhouette():
    big = 256
    image = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    shadow = (16, 16, 22, 255)
    rim = (120, 125, 140, 255)
    # A little four-legged animal: body, head, ears, legs and a tail.
    for box, kind in [((40, 100, 200, 190), "body"), ((150, 50, 230, 130), "head")]:
        d.ellipse((box[0] - 6, box[1] - 6, box[2] + 6, box[3] + 6), fill=rim)
    for leg in (60, 95, 150, 180):
        d.rounded_rectangle((leg - 6, 160, leg + 22, 236), radius=10, fill=rim)
    d.polygon([(160, 70), (170, 22), (196, 62)], fill=rim)
    d.polygon([(200, 62), (222, 20), (228, 76)], fill=rim)
    d.line((46, 130, 14, 96), fill=rim, width=28)
    d.ellipse((40, 100, 200, 190), fill=shadow)
    d.ellipse((150, 50, 230, 130), fill=shadow)
    for leg in (60, 95, 150, 180):
        d.rounded_rectangle((leg, 166, leg + 16, 230), radius=7, fill=shadow)
    d.polygon([(166, 74), (172, 34), (190, 66)], fill=shadow)
    d.polygon([(204, 66), (220, 32), (224, 78)], fill=shadow)
    d.line((46, 130, 18, 100), fill=shadow, width=16)
    f = font(120)
    d.text((80, 66), "?", font=f, fill=(255, 214, 64, 255), stroke_width=6, stroke_fill=(0, 0, 0, 255))
    return image.resize((32, 32), Image.LANCZOS)


def book():
    providers = []
    for i, (name, color, pattern) in enumerate(BOOK_ZONES):
        file = "strona_%02d.png" % i
        save(book_page(name, color, pattern), "textures", "font", "ksiega", file)
        providers.append({"type": "bitmap", "file": "mchosting:font/ksiega/" + file,
                          "height": BOOK_H, "ascent": ascent_for(BOOK_TOP), "chars": [chr(0xE100 + i)]})
    advances = {}
    for bit in range(9):
        advances[chr(0xF801 + bit)] = -(1 << bit)
        advances[chr(0xF811 + bit)] = 1 << bit
    providers.append({"type": "space", "advances": advances})
    write_json({"providers": providers}, "font", "ksiega.json")
    save(silhouette(), "textures", "item", "lowy", "sylwetka.png")
    model("minecraft:item/generated", "mchosting:item/lowy/sylwetka", "lowy", "sylwetka")
    write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/lowy/sylwetka"}},
               "items", "lowy", "sylwetka.json")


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
    shop()
    ball()
    build_zip()


if __name__ == "__main__":
    sys.exit(main())
