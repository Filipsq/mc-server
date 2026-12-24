"""Pictures of the four trials of the masters: a landscape of small cubes (legendy_voxels.py), a painted sky behind it and
the real models of the bosses in it (legendy_figures.py).

Preview: python3 legendy_scenes.py <folder> [names]
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import legendy_figures as figures
import render3d
from legendy_voxels import UP, OVER, World, develop, noise, rgb

STEEP = 30                                  # the landscape is seen from this high; so are the figures in it


class Stage(World):
    """A landscape that knows where its cubes land on the picture."""

    def __init__(self, width, height, n, tall, ground, middle, seed=1):
        """The middle of the grid, ``ground`` cubes high, lands on the point ``middle`` of the picture."""
        super().__init__(n, tall, n, seed)
        self.width, self.height, self.ground = width, height, ground
        self.origin = middle[0], middle[1] - n + UP / OVER * ground

    def spot(self, px, py, y=None):
        """The place (x, z) that is seen at (px, py), at the height ``y``."""
        across = (px - self.origin[0]) / 2
        along = py - self.origin[1] + UP / OVER * (self.ground if y is None else y)
        return (along + across) / 2, (along - across) / 2

    def pixel(self, x, y, z):
        return self.origin[0] + 2 * (x - z), self.origin[1] + x + z - UP / OVER * y

    def grid(self):
        """The place on the picture of every (x, z) of the ground, and how far towards the viewer it is."""
        x, z = np.mgrid[0:self.size[0], 0:self.size[2]]
        px, py = self.pixel(x, self.ground, z)
        return x, z, px, py

    def cut(self, where):
        """Takes the ground away at the places ``where`` (a grid of x and z)."""
        self.full &= ~where[:, None, :]

    def shot(self, sky=None, vivid=1.12, exposure=1., **light):
        picture = develop(self.paint(self.width, self.height, self.origin, **light), vivid, exposure)
        if sky is None:
            return picture.convert("RGBA")
        solid = Image.fromarray(((1 - self.empty) * 255).astype(np.uint8), "L")
        return Image.composite(picture, sky.convert("RGB"), solid).convert("RGBA")


def mixed(a, b, t):
    """Colours between two, for a grid of shares."""
    return rgb(a) + (rgb(b) - rgb(a)) * np.asarray(t, np.float32)[..., None]


def sky(width, height, stops, stars=0, seed=1):
    """A sky from the colours ``stops`` [(height, colour)], with stars."""
    y = np.linspace(0, 1, height)
    at = [s[0] for s in stops]
    bands = np.stack([np.interp(y, at, [rgb(s[1])[k] for s in stops]) for k in range(3)], -1)
    picture = np.repeat(bands[:, None], width, 1)
    random = np.random.default_rng(seed)
    for _ in range(stars):
        x, v = random.integers(0, width - 1), int(random.random() ** 1.4 * height * .8)
        size = 2 if random.random() < .75 else 3
        picture[v:v + size, x:x + size] += (255 - picture[v:v + size, x:x + size]) * random.uniform(.35, .95)
    return Image.fromarray(np.clip(picture, 0, 255).astype(np.uint8), "RGB").convert("RGBA")


def clouds(picture, color, cell, level, alpha, seed, stretch=2.6, part=(0., 1.)):
    """Lays soft clouds over the part of a picture between two heights."""
    w, h = picture.size
    n = noise((h, max(1, round(w / stretch))), cell, seed, 4)
    cover = np.clip((np.asarray(Image.fromarray(n, "F").resize((w, h), Image.BICUBIC)) - level) / (1 - level), 0, 1)
    y = np.linspace(0, 1, h)[:, None]
    edge = np.clip((y - part[0]) / .12, 0, 1) * np.clip((part[1] - y) / .12, 0, 1)
    layer = Image.new("RGBA", (w, h), tuple(int(v) for v in rgb(color)) + (0,))
    layer.putalpha(Image.fromarray(np.clip(cover ** .8 * edge * alpha, 0, 255).astype(np.uint8), "L"))
    picture.alpha_composite(layer)


def glow(picture, x, y, r, color, alpha=255, squash=1.):
    """A round light that fades out to its edge."""
    n = max(4, int(r / 2))
    gy, gx = np.mgrid[-n:n + 1, -n:n + 1] / n
    fall = np.clip(1 - np.sqrt(gx ** 2 + gy ** 2), 0, 1) ** 1.7
    layer = Image.new("RGBA", (2 * n + 1, 2 * n + 1), tuple(int(v) for v in rgb(color)) + (0,))
    layer.putalpha(Image.fromarray((fall * alpha).astype(np.uint8), "L"))
    layer = layer.resize((int(2 * r), int(2 * r * squash)), Image.BICUBIC)
    lay(picture, layer, x - layer.width / 2, y - layer.height / 2)


def lay(picture, layer, x, y):
    """alpha_composite that lets the layer stand partly outside."""
    x, y = round(x), round(y)
    left, top = max(0, -x), max(0, -y)
    right, low = min(layer.width, picture.width - x), min(layer.height, picture.height - y)
    if left < right and top < low:
        picture.alpha_composite(layer.crop((left, top, right, low)), (x + left, y + top))


def actor(picture, faces, x, feet, tall, yaw=-26, tint=(1., 1., 1.), light=None, edge=1, shadow=110, pitch=STEEP, lift=1.12):
    """Somebody ``tall`` pixels high who stands at (x, feet): with a shadow on the ground and, if wanted, a light behind."""
    who = figures.figure(faces, 4 * tall, tall, yaw, pitch, edge, lift)
    if tint != (1., 1., 1.):
        bands = who.split()
        who = Image.merge("RGBA", [b.point(lambda v, k=k: min(255, round(v * k))) for b, k in zip(bands[:3], tint)] + [bands[3]])
    if light:
        glow(picture, x, feet - who.height * .5, max(who.size) * .72, *light)
    if shadow:
        w = who.width * .8
        glow(picture, x + w * .16, feet - tall * .05, w * .72, "#04060E", shadow * 2, .42)
    lay(picture, who, x - who.width / 2, feet - who.height)
    return who


# ---- small people --------------------------------------------------------------------------------------------------------


def _paint(color):
    ref = "solid:" + color.lstrip("#")
    if ref not in render3d._textures:
        render3d._textures[ref] = np.array([[[*(int(v) for v in rgb(color)), 255]]], np.uint8)
    return ref


def block(x, y, z, w, h, d, color):
    """The six sides of a box of one colour, for legendy_figures."""
    low, size, out = np.array([x, y, z], float), np.array([w, h, d], float), []
    for picks, normal in render3d.FACES.values():
        out.append(([low + size * np.array(p) for p in picks], np.array(normal, float), _paint(color), [0, 0, 16, 16], False))
    return out


HAIR = ("#3B2618", "#6B3F22", "#D8A84A", "#20202A", "#9A3F28", "#E8E2D6")
SKIN = ("#E8B48C", "#C98F66", "#F3CDA8", "#8E5A3A")
SHIRTS = ("#3B7DD8", "#D8453B", "#3DAA5C", "#E0A32E", "#8B52D0", "#2FA7A0", "#D8609A", "#C9CEDA")
BLADES = ("#DDF1FF", "#9FE4FF", "#FFE08A", "#FFB3E6")


def player(k, back=True, raised=True):
    """A player of the game, seen from behind (or from the front), with a sword."""
    skin, hair, shirt, blade = SKIN[k % 4], HAIR[k * 5 % 6], SHIRTS[k * 3 % 8], BLADES[k % 4]
    s = -1 if back else 1
    out = block(-4, 24, -4, 8, 8, 8, skin) + block(-4.4, 27, -4.4 if back else -4.4, 8.8, 5.6, 8.8, hair)
    out += block(-4, 12, -2, 8, 12, 4, shirt)
    out += block(-4, 0, -2, 3.9, 12, 4, "#2E3A5E") + block(.1, 0, -2, 3.9, 12, 4, "#27324F")
    arm = 8 * s
    out += block(min(-4, -8) if back else 4, 12, -2, 4, 12, 4, shirt)
    if raised:
        up = block(0, 0, -2, 4, 13, 4, shirt) + block(1, 12, -.8, 1.6, 4, 1.6, "#7A4A22") + block(-1.4, 15, -.8, 6.4, 1.6, 1.6, "#FFC846")
        up += block(.6, 16.6, -.5, 2.4, 17, 1, blade)
        turn = render3d.rotation("x", 24) @ render3d.rotation("z", -18 * -s)
        out += figures.moved(up, turn, (4 if back else -8, 21, 0))
    else:
        out += block(4 if back else -8, 12, -2, 4, 12, 4, shirt)
    return out


# ---- the four trials ------------------------------------------------------------------------------------------------------


def dead_tree(w, x, z, tall, color="#2A1C22"):
    y = w.top(x, z)
    w.line((x, y - 1, z), (x + 1, y + tall * .55, z), 1.7, color, 1.2)
    for a, up, far in ((.3, .95, .34), (2.4, .8, .4), (4.1, 1., .3), (5.4, .7, .36)):
        start = (x + 1, y + tall * (.42 + .1 * (a % 1)), z)
        tip = (x + math.cos(a) * tall * far, y + tall * up, z + math.sin(a) * tall * far)
        w.line(start, tip, 1.1, color, .6)


def torch(w, x, z, tall=9, flame="#FF7A2A", post="#4A3A34"):
    y = w.top(x, z)
    w.box(x, y, z, 1, tall, 1, post)
    w.ball(x, y + tall + 1, z, 1.7, flame, glow=255, ry=2.3)


def skull(w, x, y, z, k=1., eyes="#FF2A1E"):
    """A skull that looks to the lower left; (x, y, z) is the middle of its back, ``k`` its size."""
    bone = "#F0E4D2"
    w.ball(x, y + 9 * k, z + 4 * k, 9.5 * k, bone, ry=8.5 * k, rz=8 * k, rough=.05)
    w.box(x - 5 * k, y - 2 * k, z + 3 * k, 10 * k, 6 * k, 8 * k, bone, rough=.05)
    for side in (-1, 1):
        ex = x + side * 4.3 * k
        w.box(ex - 2.4 * k, y + 5.6 * k, z + 8.6 * k, 4.8 * k, 5 * k, 5 * k, "#1C0A10")
        w.box(ex - 1.5 * k, y + 6.4 * k, z + 11.4 * k, 3 * k, 3 * k, 1.2, eyes, 255)
        w.line((x + side * 8 * k, y + 14 * k, z + 4 * k), (x + side * 15 * k, y + 22 * k, z + 6 * k), 2.6 * k, "#D8C8B0", .8)
    w.box(x - .8 * k, y + 3.4 * k, z + 11 * k, 1.8 * k, 2.4 * k, 2 * k, "#1C0A10")
    for tooth in range(-2, 3):
        w.box(x + tooth * 2 * k - .4, y - 1.4 * k, z + 10.4 * k, .8 * k, 3.6 * k, 1.4, "#3A2028")


def gate(w, x, z, y, wide, tall, stone, dark, roof, portal, windows, towers=True):
    """A castle gate that looks to the lower left; (x, z) is the left corner of its back."""
    w.box(x, y, z, wide, tall, 12, stone, rough=.12)
    for k in range(0, wide, 6):
        w.box(x + k, y + tall, z, 3, 4, 12, stone, rough=.12)
    for k in range(tall // 7):
        w.box(x - 1, y + 6 + 7 * k, z + 11, wide + 2, 1, 2, dark)
    if towers:
        for tx in (x - 5, x + wide + 5):
            w.tube(tx, z + 6, y, y + tall + 14, 9, stone, rough=.12)
            w.tube(tx, z + 6, y + tall + 12, y + tall + 16, 11, dark, rough=.1)
            w.tube(tx, z + 6, y + tall + 16, y + tall + 36, 10.5, roof, .4, rough=.1)
            for h in (18, 40):
                w.box(tx - 1, y + h, z + 14, 3, 7, 2, windows, 235)
    mid, half, high = x + wide // 2, 12, tall * 2 // 3
    w.box(mid - half - 4, y, z - 1, 2 * half + 8, high + 6, 16, dark, rough=.1)
    gx, gy = np.mgrid[0:2 * half, 0:high]
    arch = (gy < high - half) | ((gx - half + .5) ** 2 + (gy - high + half) ** 2 < half ** 2)
    w.full[mid - half:mid + half, y:y + high, z - 1:z + 15] &= ~arch[..., None]
    w.put(arch[..., None], (mid - half, y, z + 8), mixed(*portal, noise((2 * half, high), 7, 4)[..., None]), 230)
    for k in range(4):
        w.box(mid - half - 5 - k, y - 1, z + 15 + 2 * k, 2 * half + 10 + 2 * k, 4 - k, 2, stone, rough=.1)
    return mid


def heart(picture, x, y, unit=2, color="#FF3B4E"):
    """A heart of the game's kind."""
    rows = (".##.##.", "#######", "#######", "#######", ".#####.", "..###..", "...#...")
    d = ImageDraw.Draw(picture)
    for grow, paint in ((1, "#2A0610"), (0, color)):
        for r, row in enumerate(rows):
            for c, mark in enumerate(row):
                if mark == "#":
                    a, b = x + c * unit, y + r * unit
                    d.rectangle((a - grow * unit, b - grow * unit, a + unit - 1 + grow * unit, b + unit - 1 + grow * unit), fill=paint)
    d.rectangle((x + unit, y + unit, x + 2 * unit - 1, y + 2 * unit - 1), fill="#FFD6DC")


def nightmare(width=430, height=286):
    """The gate of a dungeon under a red moon and two of its guards, with twice their hearts."""
    w = Stage(width, height, 250, 110, 10, (width / 2, 150), 5)
    x, z, px, py = w.grid()
    level = 7 + 5 * noise((250, 250), 60, 3)
    path = np.abs((x - z) - 6 + 9 * np.sin((x + z) / 24.)) < 14
    level = np.where(path, 9, level)
    level = level + np.clip((92 - py) / 14, 0, 1) * (3 + 13 * noise((250, 250), 26, 8))
    top = mixed("#33283C", "#5A4458", noise((250, 250), 14, 7))
    top[path] = mixed("#75626A", "#97808A", noise((250, 250), 5, 9))[path]
    w.land(level, top, "#2A1A24", 1, .1)
    w.cut(py < 78)                                                               # the sky begins here
    lava = (np.abs(noise((250, 250), 34, 12, 3) - .5) < .011) & ~path & (py > 88)
    for gx, gz in zip(*np.nonzero(lava)):
        y = w.top(gx, gz) - 1
        w.color[gx, y, gz], w.glow[gx, y, gz] = rgb("#FF5A1E"), 190

    ground = 9
    gx, gz = w.spot(268, 150, ground)
    mid = gate(w, round(gx) - 26, round(gz) - 8, ground, 50, 42, "#7A6C88", "#51465F", "#8A2232", ("#A80C1C", "#FF5A32"), "#FF6A2E")
    skull(w, mid, ground + 37, round(gz) + 2, 1.)
    for tx, ty in ((172, 188), (74, 158), (356, 200)):
        torch(w, *w.spot(tx, ty, ground), 12, "#FF6A22")
    for tx, ty, tall in ((36, 142, 40), (118, 112, 32), (404, 164, 36), (14, 204, 30)):
        dead_tree(w, *w.spot(tx, ty), tall)
    for k in range(30):
        sx, sz = w.spot(w.random.uniform(0, width), w.random.uniform(110, height))
        w.ball(sx, w.top(sx, sz), sz, w.random.uniform(1.5, 3.4), "#4E3F56", rough=.14, wild=.5)

    back = sky(width, height, ((0, "#12030C"), (.16, "#3C0818"), (.36, "#A01E28"), (1, "#3A0A14")), 60, 3)
    glow(back, 86, 50, 130, "#FF5A3A", 190)
    d = ImageDraw.Draw(back)
    d.ellipse((50, 14, 122, 86), fill="#FF7A5C")
    for cx, cy, r in ((70, 36, 9), (96, 28, 6), (102, 58, 10), (78, 64, 6), (62, 54, 4)):
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill="#EC5844")
    clouds(back, "#1C0610", 44, .5, 235, 5, part=(-.2, .5))
    picture = w.shot(back, exposure=1.2, vivid=1.2, sun=(-.7, .5), sunlight="#FFB49C", skylight="#7C74D8", bright=1.9, soft=.62, lamps=80,
                     haze=("#8A1A26", .3, .0))
    for index, px, feet, tall in ((50, 98, 216, 102), (99, 192, 219, 104)):
        who = actor(picture, figures.foe(index), px, feet, tall, tint=(1.06, .9, .94), light=("#FF3A22", 120), pitch=14)
        for k in range(2):
            heart(picture, round(px) - 17 + 18 * k, round(feet - who.height) - 20)
    return picture


def rush(width=430, height=286):
    """All ten bosses in an arena."""
    n = 300
    w = Stage(width, height, n, 70, 6, (width / 2, 160), 11)
    x, z, px, py = w.grid()
    far = np.hypot(x - n / 2, z - n / 2)
    sand = mixed("#C9975A", "#EBC27E", noise((n, n), 12, 3))
    ring = (np.abs(far - 62) < 1.6) | (np.abs(far - 26) < 1.2)
    sand[ring] = rgb("#A8683A")
    rays = (np.abs(((np.arctan2(x - n / 2, z - n / 2) / np.pi * 8) % 1) - .5) < .06) & (far > 28) & (far < 61)
    sand[rays] = rgb("#B97843")
    # The stands rise in steps around the sand.
    step = np.clip(np.ceil((far - 88) / 7), 0, 8)
    level = 5 + step * 4 + (step > 0) * 3
    seats = mixed("#8C7A8A", "#A894A4", noise((n, n), 6, 5))
    top = np.where((step > 0)[..., None], seats, sand)
    people = (step > 0) & (((far - 88) % 7) > 3) & (px < width + 20)
    w.land(level, top, "#6E5C6C", 1, .08)
    front = (x + z) > n + 20
    w.cut((step > 0) & front)
    for gx, gz in zip(*np.nonzero(people & ~front & (w.random.random((n, n)) < .16))):
        y = w.top(gx, gz)
        w.box(gx, y, gz, 2, 3, 2, SHIRTS[int(w.random.integers(8))])
        w.box(gx, y + 3, gz, 2, 2, 2, SKIN[int(w.random.integers(4))])
    for k in range(18):
        a = np.pi * (.98 + k / 17 * 1.04) - np.pi / 4
        bx, bz = n / 2 + 87 * np.cos(a + np.pi / 4), n / 2 + 87 * np.sin(a + np.pi / 4)
        if bx + bz > n + 10:
            continue
        w.tube(bx, bz, 5, 26, 2.4, "#CDB6A2", square=True)
        w.ball(bx, 28.5, bz, 2.6, "#FFB03A", glow=255, ry=3.4)
    back = sky(width, height, ((0, "#4A2A5E"), (.18, "#B0506A"), (.34, "#F59A5A"), (1, "#FFD08A")), 0, 3)
    clouds(back, "#FFD9A8", 30, .5, 200, 7, part=(-.2, .5))
    picture = w.shot(back, exposure=1.05, vivid=1.15, sun=(-.7, .55), sunlight="#FFDDA8", skylight="#B9B4F0", bright=2., soft=.8, lamps=60,
                     haze=("#FFB070", .16, 0))
    rows = (((2, 64, 142, 108, "high1"), (5, 142, 144, 106, "high1"), (0, 220, 146, 112, "gather0"), (7, 300, 144, 106, "stand"),
             (8, 366, 142, 104, "stand")),
            ((1, 40, 212, 90, "stand"), (4, 118, 214, 94, "stand"), (3, 212, 217, 80, "gather2"), (6, 304, 215, 92, "gather0"),
             (9, 384, 212, 96, "gather0")))
    for row in rows:
        for zone, at, feet, tall, pose in row:
            actor(picture, figures.boss(zone, pose), at, feet, tall, yaw=-30 if at < width * .7 else 24, pitch=12, light=("#FFE9C0", 70))
    return picture


def tower(width=430, height=286):
    """A tower without an end: on every floor waits the next boss."""
    n, tall, radius, step = 220, 126, 20, 24
    w = Stage(width, height, n, tall, 12, (width / 2, 197), 7)
    x, z, px, py = w.grid()
    c = n / 2
    far = np.hypot(x - c, z - c)
    level = 13 - np.clip(far - 24, 0, 99) * .25 + 5 * noise((n, n), 16, 4) * np.clip((far - 22) / 8, 0, 1)
    w.land(np.maximum(level, 1), mixed("#5D9A62", "#8CC774", noise((n, n), 8, 6)), "#6A7590", 2, .1)
    w.cut(far > 50 + 9 * noise((n, n), 14, 8))
    stone, light, dark = "#8E9AC2", "#D5DEF8", "#5E6A96"
    w.tube(c, c, 8, tall, radius, stone, rough=.1)
    gx, gy, gz = np.ogrid[0:n, 0:tall, 0:n]
    across, along = (gx - gz) / 1.414, (gx + gz - 2 * c) / 1.414
    floors = range(5)
    for floor in floors:
        y = 13 + step * floor
        w.tube(c, c, y - 3, y, radius + 3, light, rough=.06)
        w.tube(c, c, y - 4, y - 3, radius + 1.6, dark, rough=.06)
        arch = (np.abs(across) < 11) & (gy >= y) & ((gy < y + 10) | (across ** 2 + (gy - y - 10) ** 2 < 121)) & (gy < y + 20)
        frame = (np.abs(across) < 13) & (along > 8) & (gy >= y) & ((gy < y + 10) | (across ** 2 + (gy - y - 10) ** 2 < 169)) & w.full
        w.color[frame] = rgb(light)
        room = arch & (along > 2)
        w.full &= ~room
        wall = np.broadcast_to(room & (along < 4.2), w.full.shape)
        w.full |= wall
        w.color[wall], w.glow[wall] = rgb(FLOORS[floor]), 165
        for a in (-.42, 1.99):
            w.box(c + np.cos(a) * (radius + .6) - 1.5, y + 7, c + np.sin(a) * (radius + .6) - 1.5, 3, 7, 3, "#FFD98A", 235)
    # Stairs climb around it.
    turn = 2 * np.pi
    for k in range(int(tall * 1.2)):
        a, y = -k * .16 - 1.2, 11 + k * .92
        sx, sz = c + np.cos(a) * (radius + 5), c + np.sin(a) * (radius + 5)
        if np.cos((a - np.pi / 4) % turn) > .82:                                 # not in front of the halls
            continue
        w.box(sx - 2.5, y, sz - 2.5, 5, 2, 5, light, rough=.05)
    for a, r, high in ((.1, 38, 12), (2.3, 36, 10), (4.2, 40, 13), (1.4, 42, 11)):
        tx, tz = c + np.cos(a) * r, c + np.sin(a) * r
        y = w.top(tx, tz)
        w.tube(tx, tz, y, y + 4, 1, "#6B4A2C")
        w.tube(tx, tz, y + 3, y + 3 + high, 4.4, "#3E8E5A", .3, rough=.16)

    back = sky(width, height, ((0, "#0A1440"), (.35, "#1E3E86"), (.7, "#4E86C8"), (1, "#BFE0F4")), 130, 5)
    glow(back, 356, 56, 96, "#CFE6FF", 160)
    d = ImageDraw.Draw(back)
    d.ellipse((328, 28, 384, 84), fill="#F2F7FF")
    for cx, cy, r in ((346, 46, 7), (366, 66, 5), (362, 42, 3)):
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill="#D5E2F5")
    clouds(back, "#8FB4E8", 40, .5, 150, 19, part=(.05, .6))
    clouds(back, "#E9F3FF", 26, .36, 250, 9, part=(.5, 1.6))
    picture = w.shot(back, exposure=1.12, vivid=1.12, sun=(-.7, .5), sunlight="#FFF0D8", skylight="#9FBCFF", bright=1.8, soft=.75, lamps=50)
    for floor, zone, pose in ((0, 0, "gather0"), (1, 2, "stand"), (2, 5, "stand"), (3, 9, "gather0")):
        fx, fy = w.pixel(c + 9, 13 + step * floor, c + 9)
        actor(picture, figures.boss(zone, pose), fx, fy + 6, 50, yaw=-24, pitch=12, light=(FLOORS[floor], 110), shadow=80)
    front = Image.new("RGBA", picture.size)
    clouds(front, "#F2F8FF", 24, .3, 250, 23, part=(.68, 1.6))
    side = np.abs(np.arange(width) - width / 2) / (width / 2)
    alpha = np.asarray(front.getchannel("A"), np.float32) * np.clip(-.1 + side * 1.7, 0, 1)[None]
    front.putalpha(Image.fromarray(alpha.astype(np.uint8), "L"))
    picture.alpha_composite(front)
    return picture


# The light in the halls of the tower, from the lowest.
FLOORS = ("#6BD66A", "#55D8FF", "#FF7A3A", "#A77BFF", "#FFD25A")


def raid(width=430, height=286):
    """Nox over all the players of the server."""
    n = 260
    w = Stage(width, height, n, 60, 6, (width / 2, 168), 9)
    x, z, px, py = w.grid()
    far = np.hypot(x - n / 2, z - n / 2)
    tiles = ((x // 9 + z // 9) % 2).astype(np.float32)
    top = mixed("#2C2350", "#3A2E68", tiles * .7 + .3 * noise((n, n), 6, 3))
    seam = (x % 9 == 0) | (z % 9 == 0)
    top[seam] = rgb("#1E1740")
    level = np.full((n, n), 5.)
    edge = 92 + 10 * noise((n, n), 18, 5)
    w.land(level, top, "#241B45", 1, .06)
    w.cut((far > edge) & (py < 200))
    ring = (np.abs(far - 70) < .8) | (np.abs(far - 46) < .8) | ((np.abs(((np.arctan2(x - n / 2, z - n / 2) / np.pi * 6) % 1) - .5) < .02) & (far > 46) & (far < 70))
    for gx, gz in zip(*np.nonzero(ring & w.full[:, 4, :])):
        w.color[gx, 4, gz], w.glow[gx, 4, gz] = rgb("#B27BFF"), 235
    for k in range(9):
        a = 3.3 + k * .33
        cx, cz = n / 2 + np.cos(a) * 82, n / 2 + np.sin(a) * 82
        tall = 14 + (k * 7) % 17
        w.tube(cx, cz, 5, 5 + tall, 4.5, "#5A4A8E", rough=.12)
        w.tube(cx, cz, 5 + tall, 7 + tall, 6, "#7C68B8", rough=.08)
    for k in range(12):
        a = 3 + k * .27
        r = 104 + (k * 13) % 26
        w.ball(n / 2 + np.cos(a) * r, 14 + (k * 11) % 26, n / 2 + np.sin(a) * r, 3 + k % 4, "#4A3C7C", wild=.6, rough=.14)

    back = sky(width, height, ((0, "#0B0620"), (.4, "#2A1258"), (.75, "#4A1E86"), (1, "#1A0C3A")), 150, 8)
    clouds(back, "#7A3AD8", 46, .46, 190, 3, part=(-.3, .9))
    clouds(back, "#E07BFF", 26, .6, 120, 13, part=(-.2, .8))
    mid = width / 2 + 4
    glow(back, mid, 84, 190, "#A35BFF", 230)
    glow(back, mid, 84, 110, "#FFC4FF", 170)
    d = ImageDraw.Draw(back)
    for r, color in ((92, "#C99BFF"), (89, "#2A1258")):
        d.ellipse((mid - r, 84 - r, mid + r, 84 + r), outline=color, width=3)
    picture = w.shot(back, exposure=1.15, vivid=1.18, sun=(-.6, .5), sunlight="#D8C4FF", skylight="#8E7CFF", bright=1.5, soft=.8, lamps=90,
                     haze=("#5A2AA0", .22, 0))
    actor(picture, figures.boss(9, "gather0"), mid, 172, 170, yaw=-18, pitch=6, light=("#D9A6FF", 170), shadow=150, edge=2, lift=1.24)
    # Arrows and spells fly at him.
    shots = Image.new("RGBA", (width * 2, height * 2))
    d = ImageDraw.Draw(shots)
    for a, b, color in (((70, 150), (mid - 34, 96), "#7FE3FF"), ((362, 146), (mid + 32, 92), "#FFD873"), ((126, 164), (mid - 22, 122), "#FF9A6A"),
                        ((318, 166), (mid + 24, 124), "#8FF0B4")):
        steps = 26
        for k in range(steps):
            f, g = k / steps, (k + 1) / steps
            p, q = [(2 * (a[0] + (b[0] - a[0]) * v), 2 * (a[1] + (b[1] - a[1]) * v - 26 * np.sin(np.pi * v))) for v in (f, g)]
            d.line((*p, *q), fill=tuple(int(v) for v in rgb(color)) + (int(30 + 225 * g ** 1.5),), width=round(2 + 5 * g))
    shots = shots.resize((width, height), Image.LANCZOS)
    picture.alpha_composite(shots.filter(ImageFilter.GaussianBlur(4)))
    picture.alpha_composite(shots)
    for b, color in (((mid - 34, 96), "#7FE3FF"), ((mid + 32, 92), "#FFD873"), ((mid - 22, 122), "#FF9A6A"), ((mid + 24, 124), "#8FF0B4")):
        glow(picture, *b, 15, color, 255)
        glow(picture, *b, 6, "#FFFFFF", 255)
    k = 0
    for feet, tall, count, inset in ((160, 33, 11, 52), (181, 39, 11, 34), (204, 46, 10, 22)):
        for i in range(count):
            at = inset + (width - 2 * inset) * (i + .5 * (count % 2 == 0)) / (count - .5) + (k * 37 % 9) - 4
            if feet == 160 and abs(at - mid) < 46:
                k += 1
                continue
            actor(picture, player(k, raised=k % 3 != 1), at, feet + (k * 23 % 7) - 3, tall, yaw=180 + (mid - at) * -.12, pitch=16, shadow=90,
                  lift=1.05)
            k += 1
    return picture


# ---- small signs of the trials ---------------------------------------------------------------------------------------------


def horned():
    """A horned skull for legendy_figures."""
    bone, shade, dark = "#F2E8D8", "#D9CBB4", "#1E0A10"
    out = block(-6, 6, -5, 12, 9, 10, bone) + block(-5, 15, -4, 10, 1.6, 8, bone) + block(-4.4, 1.6, -3, 8.8, 4.6, 7.6, shade)
    out += block(-7, 8, -4, 14, 5, 7, shade)
    for side in (-1, 1):
        out += block(side * 3 - 1.9, 7.6, 4.6, 3.8, 4, .7, dark) + block(side * 3 - 1, 8.6, 5.2, 2, 2, .4, "#FF3A22")
        out += block(-1 + side * 7.6, 11.6, -2, 2.4, 3.2, 4, "#9A8468") + block(-1 + side * 9.4, 13.6, -1.6, 2, 4.4, 3.2, "#C2AC8C")
        out += block(-.8 + side * 9.6, 17.6, -1.2, 1.6, 3.2, 2.4, bone)
    out += block(-.8, 5.8, 4.7, 1.6, 1.8, .6, dark)
    for tooth in range(-2, 3):
        out += block(tooth * 1.7 - .35, 1.4, 4.4, .7, 2.4, .5, dark)
    return out


def sign(name, size=64):
    """A square picture of one trial for its row in the list."""
    if name == "wieza":
        k, c = 2 * size, 40
        w = Stage(k, k, 80, 70, 4, (k / 2, k * .84), 5)
        w.ball(c, 0, c, 22, "#7CB86A", ry=6)
        w.tube(c, c, 4, 44, 8.5, "#8E9AC2", rough=.1)
        for floor in range(4):
            y = 5 + 10 * floor
            w.tube(c, c, y + 7, y + 9, 10.5, "#D5DEF8")
            for a in (.0, .78, 1.57):
                w.box(c + np.cos(a) * 9 - 1.5, y + 1, c + np.sin(a) * 9 - 1.5, 3, 5, 3, FLOORS[floor], 235)
        w.tube(c, c, 44, 48, 10, "#D5DEF8", hollow=3)
        picture = w.shot(sky(k, k, ((0, "#13245E"), (1, "#5C9AD8")), 22, 4), exposure=1.1, bright=1.8, soft=.8, lamps=26)
        return picture.resize((size, size), Image.LANCZOS)
    if name == "koszmar":
        picture = sky(size, size, ((0, "#3A0612"), (1, "#D0342E")))
        actor(picture, horned(), size * .5, size * .97, round(size * .92), yaw=-24, pitch=8, shadow=0, edge=1, lift=1.2, light=("#FF8A5A", 120))
        return picture
    zone, pose, colors, at, tall = {"rush": (0, "stand", ("#7A4416", "#F0A850"), (.5, 1.78), 1.75), "rajd": (9, "stand", ("#24104E", "#A968FF"), (.5, 2.1), 2.1)}[name]
    picture = sky(size, size, ((0, colors[0]), (1, colors[1])))
    actor(picture, figures.boss(zone, pose), size * at[0], size * at[1], round(size * tall), yaw=-22, pitch=6, shadow=0, edge=1, lift=1.25)
    return picture


SCENES = {"koszmar": nightmare, "rush": rush, "wieza": tower, "rajd": raid}


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    for name in sys.argv[2:] or SCENES:
        SCENES[name]().save(os.path.join(folder, name + ".png"))
