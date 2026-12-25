"""The maps of the ten regions: a landscape of small cubes for each (legendy_voxels.py), with a road through its five
dungeons. Every dungeon has a place that looks like its name: a gate, a crypt among graves, a maze, a treasury with a
golden dome and the citadel, before which the boss of the region stands.

The window around it, the names and the button are in legendy_gui_maps.py.

Preview: python3 legendy_maps.py <folder> [regions]
"""
import math
import os
import sys
from types import SimpleNamespace

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import cores
import legendy_figures as figures
from legendy_scenes import Stage, actor, clouds, glow, lay, mixed, sky
from legendy_voxels import noise, rgb

WIDTH, HEIGHT = 646, 358                    # pixels of the picture; the window shows 642 x 354 of them (slots 0..44)
N, TALL, GROUND = 352, 96, 26               # the grid: its sides, its height, how high the ground is

# Slots of the five dungeons; DungeonMap.TEMPLATES mirrors these. Region r has TEMPLATES[r % 3].
TEMPLATES = [[28, 12, 31, 14, 34], [10, 29, 13, 32, 25], [28, 11, 31, 14, 34]]


def node(slot):
    """The middle of a slot on the picture."""
    return (16 + 18 * (slot % 9)) * 4 - 31, (26 + 18 * (slot // 9)) * 4 - 71


def curve(points, steps=26):
    """A smooth line through points."""
    out, all_ = [], [points[0], *points, points[-1]]
    for a, b, c, d in zip(all_, all_[1:], all_[2:], all_[3:]):
        for k in range(steps):
            u = k / steps
            out.append(tuple(.5 * (2 * b[j] + (c[j] - a[j]) * u + (2 * a[j] - 5 * b[j] + 4 * c[j] - d[j]) * u * u
                                   + (3 * b[j] - a[j] - 3 * c[j] + d[j]) * u ** 3) for j in (0, 1)))
    return out + [points[-1]]


class Map(Stage):
    """The ground of one region and what is free on it."""

    lord = True                             # whether the boss of the region stands before his citadel

    def __init__(self, region, seed=1):
        super().__init__(WIDTH, HEIGHT, N, TALL, GROUND, (WIDTH / 2, HEIGHT / 2), seed + 100 * region)
        self.region = region
        self.nodes = [node(slot) for slot in TEMPLATES[region % 3]]
        self.x, self.z, self.px, self.py = self.grid()
        first, last = self.nodes[0], self.nodes[-1]
        self.path = curve([(-40, first[1] + 26), *self.nodes, (last[0] + 10, last[1] - 40)])
        self.road = self.away([self.spot(*p) for p in self.path])
        self.near = self.away([self.spot(*p) for p in self.nodes])
        self.taken = self.road < 9
        self.gentle = .7

    def away(self, points):
        """How far every place of the ground is from the nearest of these."""
        far = np.full((N, N), 1e9, np.float32)
        for a, b in points:
            np.minimum(far, (self.x - a) ** 2 + (self.z - b) ** 2, out=far)
        return np.sqrt(far)

    def noise(self, cell, seed, octaves=3):
        return noise((N, N), cell, seed + 10 * self.region, octaves)

    def calm(self, first=7, last=26):
        """0 on the road and around the dungeons, 1 where hills may be."""
        return np.clip((np.minimum(self.road, self.near - 12) - first) / (last - first), 0, 1)

    def block(self, left, top, right, low):
        """Nothing is scattered over this part of the picture."""
        self.taken |= (self.px > left) & (self.px < right) & (self.py > top) & (self.py < low)

    def spots(self, count, gap, part=(-10, 4, WIDTH + 10, HEIGHT + 14), margin=0):
        """Random free places (x, z), ``gap`` cubes from one another."""
        found = []
        for _ in range(count * 25):
            if len(found) == count:
                break
            px, py = self.random.uniform(part[0], part[2]), self.random.uniform(part[1], part[3])
            x, z = self.spot(px, py)
            i, j = int(np.clip(x, 0, N - 1)), int(np.clip(z, 0, N - 1))
            if self.taken[i, j] or self.road[i, j] < 9 + margin or any((x - a) ** 2 + (z - b) ** 2 < gap * gap for a, b in found):
                continue
            found.append((x, z))
        for a, b in found:                                                      # the next things leave room for these
            i, j, r = int(a), int(b), max(1, round(gap * .55))
            self.taken[max(0, i - r):i + r + 1, max(0, j - r):j + r + 1] = True
        return found

    def paint_ground(self, where, color, glow=0):
        """Another colour (or colours) for the uppermost cubes at the places ``where``."""
        gx, gz = np.nonzero(where & self.full.any(1))
        tops = N * 0 + TALL - 1 - np.argmax(self.full[gx, ::-1, gz], 1)
        color = rgb(color) if isinstance(color, str) else color
        self.color[gx, tops, gz] = np.clip(color if color.ndim == 1 else color[gx, gz], 0, 255)
        self.glow[gx, tops, gz] = glow

    def water(self, where, level, color, glow=0, rough=.03):
        """Fills up the places ``where`` to the height ``level``."""
        gx, gz = np.nonzero(where)
        shade = 1 + rough * (2 * self.random.random((len(gx), 1)) - 1)
        base = (rgb(color) if isinstance(color, str) else color[gx, gz]) * shade
        for y in range(level - 3, level):
            open_ = ~self.full[gx, y, gz]
            self.color[gx[open_], y, gz[open_]] = np.clip(base, 0, 255)[open_]
            self.full[gx, y, gz] = True
            self.glow[gx[open_], y, gz[open_]] = glow

    def lay_road(self, tone, dark, edge, plaza, rim, wide=5):
        """The road and the round places before the dungeons."""
        grain = self.noise(3, 71, 2)
        self.paint_ground(self.road < wide, mixed(dark, tone, grain))
        self.paint_ground((self.road >= wide) & (self.road < wide + 1.1), edge)
        ring = self.near
        tiles = ((self.x // 4 + self.z // 4) % 2).astype(np.float32)
        self.paint_ground(ring < 16, mixed(plaza, tone, .25 + .5 * tiles * grain))
        self.paint_ground((ring >= 14.4) & (ring < 16), rim)

    def base(self, px, py):
        """The place on the ground that is seen at (px, py), in whole cubes, and its height."""
        x, z = (round(v) for v in self.spot(px, py))
        return x, z, self.top(x, z)


# ---- the five places of a region ------------------------------------------------------------------------------------------


def roof(w, st, x, z, y, r, kind=None):
    """The roof of a tower whose walls have the radius ``r``."""
    kind, tone, light = kind or st.kind, st.roof, st.tip
    if kind == "cone":
        w.tube(x, z, y, y + 1.5 * r + 2, r + 1, tone, .3, rough=.1)
        w.ball(x, y + 1.5 * r + 2, z, .8, light, 120)
    elif kind == "snow":
        w.tube(x, z, y, y + 1.6 * r + 2, r + 1, tone, .3, rough=.1)
        w.tube(x, z, y + .8 * r, y + 1.6 * r + 3, .55 * r, "#F4FAFF", .3, rough=.03)
    elif kind == "dome":
        w.ball(x, y, z, r + .6, tone, ry=1.1 * r, low=y, rough=.06)
        w.box(x, y + 1.1 * r, z, 1, 3, 1, light, 60)
    elif kind == "pagoda":
        for floor in range(2 if r < 5 else 3):
            half = r + 2.6 - 1.7 * floor
            at = y + floor * (3 + r * .3)
            w.tube(x, z, at, at + 3 + r * .3, max(1, half - 2.8), st.wall, square=True)
            w.tube(x, z, at, at + 1, half, tone, square=True, rough=.08)
            w.tube(x, z, at + 1, at + 2, half - 1.2, tone, square=True, rough=.08)
            for a, b in ((-1, -1), (-1, 1), (1, -1), (1, 1)):
                w.box(x + a * half - .5, at + 1, z + b * half - .5, 1, 1.6, 1, light, 40)
        w.box(x, at + 2, z, 1, 3, 1, light, 120)
    elif kind == "cap":
        w.ball(x, y, z, r + 2.8, tone, ry=1.15 * r + .5, low=y - 1, rough=.07)
        for a, up in ((.8, .5), (2.1, .3), (3.4, .6), (-.3, .3), (5.2, .55), (1.5, .85)):
            far = (r + 2.6) * math.sqrt(max(0, 1 - up * up))
            w.ball(x + far * math.cos(a), y + up * (1.15 * r + .5), z + far * math.sin(a), 1.2, "#FFF1DC")
    elif kind == "spire":
        w.tube(x, z, y, y + 2.4 * r + 2, r * .8, tone, .2, glow=st.shine, rough=.12, square=True)
        for a in range(4):
            w.tube(x + r * .8 * math.cos(a * 1.57 + .5), z + r * .8 * math.sin(a * 1.57 + .5), y, y + r + 1, r * .34, light, .2, glow=st.shine, square=True)
    elif kind == "shell":
        for k in range(int(1.4 * r + 3)):
            w.tube(x, z, y + k, y + k + 1, (r + 1) * (1 - k / (1.4 * r + 3)) + .4, tone if k % 3 else light, rough=.05)
    else:
        for k in range(8):
            a = k * math.pi / 4
            w.box(x + r * math.cos(a) - .8, y, z + r * math.sin(a) - .8, 2, 2, 2, st.light)


def turret(w, st, x, z, y, r, tall, kind=None, lit=True):
    w.tube(x, z, y, y + tall, r, st.wall, rough=.1, square=st.square)
    w.tube(x, z, y, y + 2, r + .8, st.dark, square=st.square)
    w.tube(x, z, y + tall - 1, y + tall + 1, r + 1, st.light, square=st.square)
    roof(w, st, x, z, y + tall + 1, r, kind)
    if lit:
        for a, b in ((r, 0), (0, r)):
            w.box(x + a - .4, y + tall * .55, z + b - .4, 1.4, 3, 1.4, st.glow, 235)


def banner(w, x, z, y, tall, color):
    w.box(x, y, z, 1, tall, 1, "#6B4A2C")
    for k in range(6):
        w.box(x + 1 + k, y + tall - 5 + (k % 3 == 2), z, 1, 4, 1, color)


def arch(w, st, x, z, y):
    """Brama: light turns in an arch between two towers."""
    half, high = 6, 13
    w.box(x - half - 4, y, z - 3, 2 * half + 8, high + 4, 6, st.wall, rough=.1)
    w.box(x - half - 4, y + high + 4, z - 4, 2 * half + 8, 1, 8, st.light)
    for k in range(0, 2 * half + 8, 4):
        w.box(x - half - 4 + k, y + high + 5, z - 3, 2, 2, 6, st.light)
    gx, gy = np.mgrid[0:2 * half, 0:high]
    hole = (gy < high - half) | ((gx - half + .5) ** 2 + (gy - high + half) ** 2 < half ** 2)
    frame = np.pad(hole, ((2, 2), (0, 2)))
    wide = frame | np.roll(frame, 1, 0) | np.roll(frame, -1, 0) | np.roll(frame, 1, 1)
    w.put(wide[..., None], (x - half - 2, y, z + 3), st.light, rough=.06)
    turn = np.sin(np.arctan2(gy - high * .5, gx - half + .5) * 2 + np.hypot(gx - half, gy - high * .5) * 1.1) * .5 + .5
    w.put(hole[..., None], (x - half, y, z + 3), mixed(*st.portal, turn[..., None]), 235)
    for side in (-1, 1):
        turret(w, st, x + side * (half + 7), z, y, 4.6, high + 3)
    for k in range(3):
        w.box(x - half - 1 - k, y - 1, z + 4 + 2 * k, 2 * half + 2 + 2 * k, 2 - k * .5, 2, st.light)
    for side in (-1, 1):
        lamp(w, st, x + side * (half + 6), z + 9)


def lamp(w, st, x, z, tall=5):
    y = w.top(x, z)
    w.box(x, y, z, 1, tall, 1, st.dark)
    w.ball(x, y + tall + .6, z, 1.2, st.glow, 255, ry=1.6)


def crypt(w, st, x, z, y):
    """Krypta: a house of the dead with a green light in its door, and graves."""
    w.box(x - 11, y, z - 9, 23, 1, 18, st.dark)
    w.box(x - 9, y + 1, z - 7, 18, 10, 14, st.wall, rough=.1)
    for a in (-7, 6):
        for b in range(-7, 9, 5):
            w.box(x + b, y + 1, z + (7 if a > 0 else -8), 2, 10, 1, st.light)
    w.box(x - 10, y + 11, z - 8, 20, 1, 16, st.light)
    for k in range(8):
        w.box(x - 10, y + 12 + k, z - 8 + k, 20, 1, 16 - 2 * k, st.slate, rough=.1)
        w.box(x + 9, y + 12 + k, z - 7 + k, 1, 1, max(1, 14 - 2 * k), st.light)
    w.box(x + 8, y + 1, z - 4, 2, 9, 8, st.light)
    w.box(x + 9.4, y + 1, z - 3, 1, 7, 6, st.ghost, 235)
    w.box(x + 9.4, y + 14, z - 1, 1, 2, 2, st.ghost, 235)
    for b in (-6, 5):
        w.box(x + 12, y, z + b, 2, 10, 2, st.light)
    w.box(x + 9, y + 10, z - 7, 5, 1, 15, st.light)
    w.box(x + 8, y + 20, z - 1, 1, 5, 1, st.light)
    w.box(x + 8, y + 22, z - 3, 1, 1, 5, st.light)
    for a, b, tall in ((-8, 13, 4), (-1, 14, 5), (6, 13, 4), (-12, 18, 4), (-4, 20, 3), (3, 19, 5)):
        gx, gz = x + a, z + b
        gy = w.top(gx, gz)
        w.box(gx, gy, gz, 3, tall, 1, st.light, rough=.12)
        w.box(gx, gy, gz + 1, 3, 1, 3, st.dark, rough=.15)
    for a, b in ((-13, 13), (10, 15)):
        gy = w.top(x + a, z + b)
        w.box(x + a, gy, z + b, 1, 2, 1, st.dark)
        w.ball(x + a, gy + 3, z + b, 1, st.ghost, 255, ry=1.6)


def maze(w, st, x, z, y, cells=8, step=5):
    """Labirynt, seen from above."""
    random = np.random.default_rng(40 + w.region)
    size = cells * step + 2
    walls = np.zeros((size, size), bool)
    walls[::step], walls[:, ::step] = True, True
    walls[1::step], walls[:, 1::step] = True, True
    seen, trail = {(0, 0)}, [(0, 0)]
    while trail:
        a, b = trail[-1]
        ways = [(a + i, b + j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= a + i < cells and 0 <= b + j < cells and (a + i, b + j) not in seen]
        if not ways:
            trail.pop()
            continue
        c, d = ways[int(random.integers(len(ways)))]
        x0, x1, z0, z1 = min(a, c) * step + 2, max(a, c) * step + step, min(b, d) * step + 2, max(b, d) * step + step
        walls[x0:x1, z0:z1] = False
        seen.add((c, d))
        trail.append((c, d))
    walls[-2:, size // 2 - 1:size // 2 + 3] = False
    at = (x - size // 2, y, z - size // 2)
    w.put(np.ones((size, 1, size), bool), (at[0], y - 1, at[2]), st.floor, rough=.08)
    solid = np.repeat(walls[:, None], 6, 1)
    w.put(solid, at, st.hedge, rough=.12)
    w.put(walls[:, None], (at[0], y + 5, at[2]), st.hedge_top, rough=.1)
    for a in (0, size - 2):
        for b in (0, size - 2):
            w.box(at[0] + a - .5, y, at[2] + b - .5, 3, 8, 3, st.light)
            w.ball(at[0] + a + 1, y + 9, at[2] + b + 1, 1.4, st.glow, 255)


GOLD, GOLD_LIGHT = "#F2AE2E", "#FFDF7A"


def coins(w, x, z, r, tall):
    """A heap of gold."""
    y = w.top(x, z)
    w.ball(x, y - 1, z, r, GOLD, 70, ry=tall, low=y - 1, wild=.25, rough=.2)
    for _ in range(int(r * 3)):
        a, far = w.random.uniform(0, 6.3), w.random.uniform(.2, 1.25) * r
        gx, gz = x + far * math.cos(a), z + far * math.sin(a)
        w.box(gx, w.top(gx, gz), gz, 1, 1, 1, GOLD_LIGHT, 150)


def chest(w, x, z, y):
    """An open chest that looks to the lower left."""
    w.box(x, y, z, 11, 5, 7, "#8A5426", rough=.1)
    w.box(x, y + 5, z - 2, 11, 6, 2, "#A5652F", rough=.1)
    w.box(x + 1, y + 5, z + 1, 9, 1, 5, GOLD_LIGHT, 200)
    for a in (0, 9):
        w.box(x + a, y, z, 2, 5, 7.5, GOLD, 40)
        w.box(x + a, y + 5, z - 2.4, 2, 6, 2, GOLD, 40)
    w.box(x + 4, y + 2, z + 7, 3, 3, 1, GOLD_LIGHT, 120)


def treasury(w, st, x, z, y):
    """Skarbiec: a house with a golden dome, a chest and heaps of gold."""
    w.box(x - 11, y, z - 11, 22, 2, 22, st.light)
    w.box(x - 8, y + 2, z - 8, 16, 9, 16, st.wall, rough=.1)
    for a in (-9, -3, 2, 8):
        w.box(x + a, y + 2, z + 8, 2, 9, 2, st.light)
        w.box(x + 8, y + 2, z + a, 2, 9, 2, st.light)
    w.box(x - 10, y + 11, z - 10, 21, 2, 21, st.light)
    w.box(x - 1, y + 3, z + 8, 3, 7, 1, GOLD_LIGHT, 220)
    w.box(x + 8, y + 3, z - 1, 1, 7, 3, GOLD_LIGHT, 220)
    w.ball(x, y + 13, z, 9, GOLD, 50, ry=9, low=y + 13, rough=.05)
    for a in range(4):
        w.line((x + 9 * math.cos(a * 1.57 + .8), y + 13, z + 9 * math.sin(a * 1.57 + .8)), (x, y + 22, z), .6, GOLD_LIGHT, glow=80)
    w.box(x, y + 22, z, 1, 4, 1, GOLD_LIGHT, 160)
    w.ball(x, y + 26, z, 1.3, "#FFFFFF", 200)
    coins(w, x + 17, z + 3, 5, 4)
    coins(w, x - 8, z + 17, 5.4, 4.4)
    chest(w, x + 3, z + 14, y)


def citadel(w, st, x, z, y):
    """Cytadela: the seat of the boss."""
    a, b = 19, 16
    w.box(x - a, y, z - b, 2 * a, 11, 2 * b, st.wall, rough=.1)
    w.box(x - a - 1, y, z - b - 1, 2 * a + 2, 2, 2 * b + 2, st.dark)
    w.clear(x - a + 3, y + 9, z - b + 3, 2 * a - 6, 8, 2 * b - 6)
    for k in range(-a, a, 4):
        w.box(x + k, y + 11, z + b - 2, 2, 2, 2, st.light)
        w.box(x + k, y + 11, z - b, 2, 2, 2, st.light)
    for k in range(-b, b, 4):
        w.box(x + a - 2, y + 11, z + k, 2, 2, 2, st.light)
        w.box(x - a, y + 11, z + k, 2, 2, 2, st.light)
    # The keep.
    w.box(x - 9, y + 9, z - 9, 18, 19, 18, st.wall, rough=.1)
    w.box(x - 10, y + 27, z - 10, 20, 2, 20, st.light)
    for i, j in ((-1, -1), (-1, 1), (1, -1)):
        turret(w, st, x + 10 * i, z + 10 * j, y + 16, 3.6, 15)
    turret(w, st, x, z, y + 29, 6.4, 7)
    for u in (-5, 3):
        w.box(x + u, y + 17, z + 9, 2, 6, 1, st.fire, 240)
        w.box(x + 9, y + 17, z + u, 1, 6, 2, st.fire, 240)
    # Towers of the wall and the gate to the lower left.
    for i, j in ((-1, -1), (-1, 1), (1, -1), (1, 1)):
        turret(w, st, x + a * i, z + b * j, y, 5, 15)
    w.box(x - 6, y, z + b - 1, 12, 12, 3, st.light, rough=.08)
    w.box(x - 4, y, z + b + 1.6, 8, 9, 1, st.fire, 235)
    for k in range(-3, 4, 2):
        w.box(x + k, y, z + b + 2.6, 1, 9, 1, st.dark)
    for u in (-12, 9):
        w.box(x + u, y + 2, z + b, 4, 9, 1, st.flag, 40)
        w.box(x + a, y + 2, z + u, 1, 9, 4, st.flag, 40)


PLACES = (arch, crypt, maze, treasury, citadel)
# Where these stand, as seen from their dungeon (right, down), and the box around them that stays free of trees.
SEATS = (((0, -34), (62, 86)), ((2, -32), (62, 80)), ((0, -8), (92, 60)), ((2, -34), (62, 82)), ((14, -66), (98, 130)))


def places(w, st, moved=()):
    for index, ((dx, dy), (wide, high)) in enumerate(SEATS):
        px, py = w.nodes[index]
        dx, dy = dict(moved).get(index, (dx, dy))
        x, z = (round(v) for v in w.spot(px + dx, py + dy))
        PLACES[index](w, st, x, z, GROUND)
        w.block(px + dx - wide, py + dy - high, px + dx + wide, py + 40)
    for px, py in w.nodes:                                                      # the medal and the name under it
        w.block(px - 66, py - 40, px + 66, py + 74)


def boss(picture, w, at=(66, 14), tall=86, pose="stand", tint=(1., 1., 1.), light="#FFE9C0"):
    """The lord of the region before his citadel."""
    if not w.lord:
        return
    px, py = w.nodes[-1]
    actor(picture, figures.boss(w.region, pose), px + at[0], py + at[1], tall, yaw=-24, pitch=14, tint=tint, light=(light, 90), shadow=130)


# ---- what grows and stands in the regions ---------------------------------------------------------------------------------


def tree(w, x, z, tall=15, leaf="#4C9A3C", trunk="#6B4A2C"):
    y = w.top(x, z)
    w.tube(x, z, y - 1, y + tall * .5, max(.8, tall * .07), trunk, rough=.12)
    r = tall * .3
    for a, up, far, k in ((0, .78, 0, 1.), (.6, .6, .7, .72), (2.7, .62, .7, .75), (4.6, .58, .66, .7), (5.6, .7, .5, .6)):
        w.ball(x + far * r * math.cos(a), y + tall * up, z + far * r * math.sin(a), r * k, leaf, ry=r * k * .86, wild=.4, rough=.16)


def bush(w, x, z, r=2.4, leaf="#5BAA45"):
    w.ball(x, w.top(x, z) + r * .3, z, r, leaf, wild=.5, rough=.18)


def rock(w, x, z, r=2.6, color="#8C8F98"):
    w.ball(x, w.top(x, z), z, r, color, ry=r * .8, wild=.6, rough=.14)


def flowers(w, count, colors, glow_=40, part=(-10, 4, WIDTH + 10, HEIGHT + 10)):
    for x, z in w.spots(count, 4, part):
        for _ in range(4):
            a, b = x + w.random.uniform(-3, 3), z + w.random.uniform(-3, 3)
            y = w.top(a, b)
            if y <= w.top(x, z) + 1:
                w.box(a, y, b, 1, 1, 1, colors[int(w.random.integers(len(colors)))], glow_)


def style(wall, light, dark, tone, tip, kind, glow_, portal, flag, hedge="#4C8A3C", hedge_top="#6BB04C", floor="#B8A888", fire="#FF7A2A",
          ghost="#5CF2A8", slate=None, square=False, shine=70):
    return SimpleNamespace(wall=wall, light=light, dark=dark, roof=tone, tip=tip, kind=kind, glow=glow_, portal=portal, flag=flag, hedge=hedge,
                           hedge_top=hedge_top, floor=floor, fire=fire, ghost=ghost, slate=slate or tone, square=square, shine=shine)


def sheep(w, px, py):
    x, z, y = w.base(px, py)
    w.box(x, y + 1, z, 5, 3, 3, "#FBF7EE", rough=.1)
    w.box(x + 4, y + 2, z, 2, 3, 3, "#4A3E38")
    for a, b in ((0, 0), (0, 2), (4, 0), (4, 2)):
        w.box(x + a, y, z + b, 1, 1, 1, "#4A3E38")
    w.block(px - 26, py - 16, px + 26, py + 34)


# ---- the ten regions -------------------------------------------------------------------------------------------------------


def valley():
    """Zielona Dolina: meadows, a river with a bridge, a windmill and fields."""
    w = Map(0, 3)
    st = style("#A9A395", "#D9D2BE", "#7A7568", "#C2463A", "#FFD873", "cone", "#FFD873", ("#2AA8C8", "#C8FFF2"), "#4CB85C")
    far, fine = w.noise(70, 1), w.noise(16, 2)
    hills = w.calm(6, 34)
    level = GROUND + hills * (far * 9 - 2.5 + fine * 2.2)
    river = w.away([w.spot(*p) for p in curve([(500, -30), (470, 40), (456, 110), (470, 182), (432, 246), (452, 306), (420, 390)])])
    bank = np.clip((river - 7) / 9, 0, 1)
    level = np.where(river < 16, GROUND - 4 + (level - GROUND + 4) * bank, level)
    grass = mixed("#5E9F42", "#93CB5A", .55 * w.noise(26, 5) + .45 * w.noise(4, 6))
    meadow = w.noise(48, 9)
    grass = np.where((meadow > .62)[..., None], mixed("#7DB84C", "#B4DA68", w.noise(6, 7)), grass)
    # Fields in rows beside the mill.
    fx, fz = w.spot(38, 150)
    field = (np.abs(w.x - fx) < 26) & (np.abs(w.z - fz) < 16) & (w.road > 9)
    rows = (w.x % 4 < 2)
    grass[field] = np.where(rows[..., None], rgb("#F2CC5A"), rgb("#C99A3E"))[field]
    level = np.where(field, GROUND + rows * 1.5, level)
    w.land(level, grass, "#8A6A44", 2, .06)
    w.water(river < 8.4, GROUND - 2, mixed("#3E9FE0", "#8FE0FF", w.noise(5, 11)), 26)
    w.paint_ground((river > 7.2) & (river < 8.4), "#BDEEFF")
    w.paint_ground((river >= 8.4) & (river < 10.5), mixed("#D8C184", "#EFDCA2", w.noise(3, 12)))
    w.lay_road("#E9CF9A", "#CFAE74", "#A9854F", "#D8C49A", "#F4E4B8")
    # The bridge where the road meets the river.
    deck = (w.road < 5.6) & (river < 11)
    for gx, gz in zip(*np.nonzero(deck)):
        w.box(gx, GROUND + 1, gz, 1, 1, 1, "#A8713A" if (gx + gz) % 4 else "#7E5228")
    rail = (w.road >= 5.6) & (w.road < 6.9) & (river < 11)
    for gx, gz in zip(*np.nonzero(rail)):
        w.box(gx, GROUND + 1, gz, 1, 5 if (gx + gz) % 6 < 2 else 1, 1, "#8A5A2C")
        w.box(gx, GROUND + 4, gz, 1, 1, 1, "#C08A4C")
    w.taken |= river < 14
    places(w, st)
    # The windmill.
    mx, mz, my = w.base(58, 108)
    w.tube(mx, mz, my - 1, my + 24, 8.5, "#F1E9D6", 6, rough=.05)
    w.tube(mx, mz, my + 3, my + 5, 8.6, "#C9B48C", 8.2)
    w.tube(mx, mz, my + 24, my + 33, 7.4, "#C2463A", .4, rough=.08)
    w.box(mx - 2, my, mz + 7, 4, 7, 3, "#7A4A22")
    w.box(mx - 1, my + 14, mz + 6, 3, 3, 2, "#7FD8FF", 90)
    hub = (mx, my + 23, mz + 9)
    for k in range(4):
        a = .5 + k * math.pi / 2
        end = (hub[0] + 21 * math.cos(a), hub[1] + 21 * math.sin(a), hub[2])
        w.line(hub, end, .7, "#7A4A22")
        for t in np.linspace(.25, 1, 18):
            p = [hub[i] + (end[i] - hub[i]) * t for i in (0, 1)]
            for s_ in np.linspace(0, 5, 7):
                w.box(p[0] - s_ * math.sin(a), p[1] + s_ * math.cos(a), hub[2], 1, 1, 1, "#FFF6E0")
    w.ball(*hub, 1.6, "#6B4A2C")
    w.block(-10, -10, 130, 170)
    w.block(96, 100, 176, 176)
    for px, py in ((206, 306), (232, 318), (186, 330), (508, 334), (548, 342)):
        sheep(w, px, py)
    for x, z in w.spots(32, 12):
        tall = w.random.uniform(13, 20)
        tree(w, x, z, tall, ("#4C9A3C", "#5DAE46", "#3E8638", "#7CBF4A")[int(w.random.integers(4))])
    for x, z in w.spots(26, 7):
        bush(w, x, z, w.random.uniform(1.8, 3), "#5DAE46")
    for x, z in w.spots(12, 9):
        rock(w, x, z, w.random.uniform(1.6, 3.2))
    flowers(w, 60, ("#FF6B8A", "#FFE066", "#FFFFFF", "#C98BFF"))
    picture = w.shot(vivid=1.2, exposure=.86, sun=(-.8, .45), sunlight="#FFEDBE", skylight="#9CC4FF", bright=2.2, soft=.72, lamps=30,
                     haze=("#BFE6FF", .09, 0))
    boss(picture, w)
    return picture


def pyramid(w, px, py, half, tone=("#E9C27C", "#D8AC62"), tip="#FFD25A"):
    x, z, _ = w.base(px, py)
    for k in range(half):
        w.box(x - half + k, GROUND - 2 + k, z - half + k, 2 * (half - k), 1, 2 * (half - k), tone[k % 3 == 0], rough=.07)
    for k in range(3):
        w.box(x - 3 + k, GROUND + half - 5 + k, z - 3 + k, 6 - 2 * k, 1, 6 - 2 * k, tip, 90)
    w.box(x - 2, GROUND, z + half - 4, 4, 6, 3, "#5A3A24")
    w.block(px - 4 * half, py - 2 * half - 20, px + 4 * half, py + 2 * half + 6)


def palm(w, x, z, tall=16, leaf="#4FA83E"):
    y, lean = w.top(x, z), w.random.uniform(0, 6.3)
    tip = (x + 3 * math.cos(lean), y + tall, z + 3 * math.sin(lean))
    w.line((x, y - 1, z), tip, 1., "#9A6E3E", .8, rough=.16)
    for k in range(7):
        a = k * .9 + lean
        last = tip
        for far, drop in ((3, .8), (6, -.6), (8.4, -3.4)):
            end = (tip[0] + far * math.cos(a), tip[1] + drop, tip[2] + far * math.sin(a))
            w.line(last, end, .9, leaf, rough=.14)
            last = end
    w.ball(*tip, 1.3, "#7A4A22")


def cactus(w, x, z, tall=9):
    y, green = w.top(x, z), "#4F9A48"
    w.tube(x, z, y, y + tall, 1.3, green)
    for side, up in ((3, .4), (-3, .55)):
        if w.random.random() < .5:
            w.box(min(x, x + side), y + tall * up, z, 4, 1.6, 1.6, green)
            w.box(x + side, y + tall * up, z, 1.6, tall * .4, 1.6, green)
        else:
            w.box(x, y + tall * up, min(z, z + side), 1.6, 1.6, 4, green)
            w.box(x, y + tall * up, z + side, 1.6, tall * .4, 1.6, green)
    w.box(x, y + tall, z, 1, 1, 1, "#FF7AA8", 60)


def column(w, x, z, tall, stone, light, broken=True):
    y = w.top(x, z)
    w.box(x - 2, y, z - 2, 5, 1, 5, light)
    w.tube(x, z, y + 1, y + 1 + tall, 1.7, stone, rough=.1)
    if not broken:
        w.box(x - 2, y + 1 + tall, z - 2, 5, 2, 5, light)


def camel(w, px, py, coat="#C99A5E"):
    x, z, y = w.base(px, py)
    w.box(x, y + 4, z, 7, 3, 3, coat, rough=.08)
    w.box(x + 2, y + 7, z, 3, 2, 3, "#C2463A")
    w.box(x + 7, y + 5, z + 1, 2, 5, 1, coat)
    w.box(x + 7, y + 9, z + 1, 4, 2, 1.6, coat)
    for a in (0, 6):
        for b in (0, 2):
            w.box(x + a, y, z + b, 1, 4, 1, "#A87C46")
    w.block(px - 30, py - 26, px + 34, py + 40)


def dunes():
    """Złote Wydmy: pyramids, an oasis and a caravan."""
    w = Map(1, 5)
    st = style("#DDB26C", "#F8E2AC", "#A97C42", "#2F9FB0", "#FFE79A", "dome", "#FFD873", ("#D9791E", "#FFF0A8"), "#2F9FB0", "#D09A54", "#F2CC88", "#EED49A",
               slate="#B4824A", ghost="#7FF0D8", square=True)
    hills = w.calm(5, 40)
    bend = w.noise(80, 1)
    wave = np.sin((w.x * .55 + w.z * 1.) / 12. + bend * 7)
    level = GROUND + hills * (4.6 * wave + 5 * w.noise(60, 3) - 1.5)
    ripple = np.sin((w.x * .7 + w.z) / 1.9 + bend * 16) * .5 + .5
    sand = mixed("#E2AF62", "#FBE0A0", np.clip(.5 + .38 * wave * hills + .16 * (ripple - .5) + .2 * (w.noise(5, 4) - .5), 0, 1))
    ox, oz = w.spot(284, 208)
    pond = np.hypot(w.x - ox, (w.z - oz) * 1.15) + 5 * w.noise(14, 8)
    level = np.where(pond < 17, GROUND - 5, level)
    w.land(level, sand, "#C08A4A", 2, .03)
    w.water(pond < 17, GROUND - 2, mixed("#1FA0B8", "#7FF0E8", w.noise(6, 9)), 40)
    w.paint_ground((pond >= 17) & (pond < 25), mixed("#7DB648", "#A9CF5E", w.noise(3, 10)))
    w.taken |= pond < 19
    w.lay_road("#FBEBC0", "#E6CB90", "#C08F50", "#F0D8A0", "#FFF3CC")
    places(w, st, {1: (8, -34), 3: (8, -34)})
    pyramid(w, 44, 288, 21)
    pyramid(w, 596, 304, 24)
    pyramid(w, 214, 40, 13)
    for px, py in ((246, 196), (262, 184), (316, 190), (330, 206), (300, 236), (256, 226)):
        palm(w, *w.spot(px, py), w.random.uniform(14, 19))
    for px, py in ((452, 318), (492, 330)):
        camel(w, px, py)
    for x, z in w.spots(13, 14):
        cactus(w, x, z, w.random.uniform(7, 11))
    for x, z in w.spots(8, 16):
        column(w, x, z, w.random.uniform(4, 12), "#E8C88A", "#FBEBC4", w.random.random() < .6)
    for x, z in w.spots(24, 7):
        rock(w, x, z, w.random.uniform(1.3, 2.8), "#C08A50")
    for x, z in w.spots(16, 6):
        bush(w, x, z, 1.5, "#9AA84C")
    picture = w.shot(vivid=1.22, exposure=.74, sun=(-1.1, .4), sunlight="#FFDC9A", skylight="#B7A4FF", bright=2.4, soft=.6, lamps=34,
                     haze=("#FFC98A", .06, 0))
    boss(picture, w, light="#FFF2C0")
    return picture


def pine(w, x, z, tall=17, leaf="#2F6B52", snow="#F4FAFF"):
    y = w.top(x, z)
    w.box(x, y - 1, z, 1, 4, 1, "#5A3E2A")
    for k in range(3):
        low, r = y + 2 + k * tall * .25, tall * (.3 - .07 * k)
        w.tube(x, z, low, low + tall * .4, r, leaf, .3, rough=.18)
        w.tube(x, z, low + tall * .16, low + tall * .4 + 1, r * .62, snow, .2, rough=.03)


def spike(w, x, z, tall, color="#9FDCFF", tip="#E8FAFF", glow_=50):
    """Ice or crystal that grows out of the ground."""
    y, a = w.top(x, z), w.random.uniform(0, 6.3)
    for k, far, share in ((0, 0, 1.), (1, 2.2, .62), (2, 2.4, .5)):
        end = (x + far * math.cos(a + 2.1 * k) * 1.8, y + tall * share, z + far * math.sin(a + 2.1 * k) * 1.8)
        start = (x + far * math.cos(a + 2.1 * k) * .6, y - 1, z + far * math.sin(a + 2.1 * k) * .6)
        w.line(start, end, tall * .1 * (share + .3) + .5, color, .4, glow=glow_, rough=.08)
        w.ball(*end, .7, tip, min(255, glow_ + 60))


def mountain(w, px, py, r, tall, stone, cap, share=.5):
    """A mountain with ridges; above ``share`` of its height lies the colour ``cap``."""
    x, z = w.spot(px, py)
    a, far = np.arctan2(w.z - z, w.x - x), np.hypot(w.x - x, w.z - z)
    seed = int(px * 7 + py) % 97
    ridge = 1 - np.abs(2 * w.noise(15, seed, 3) - 1)
    slope = np.clip(1 - far / r, 0, 1)
    high = GROUND - 2 + tall * slope ** 1.12 * (.62 + .62 * ridge * (1 - .55 * slope)) + 1.5 * np.sin(a * 7 + seed) * slope * 2
    white = high > GROUND + tall * share * (.7 + .8 * w.noise(9, seed + 1)) - 3
    tone = np.where(white[..., None], mixed(cap, "#FFFFFF", .5 * w.noise(4, 2)), mixed(stone, cap, .35 * ridge * w.noise(3, 33)))
    levels = np.arange(TALL)[None, :, None]
    mask = (far < r)[:, None, :] & (levels < high[:, None, :]) & (levels >= GROUND - 4)
    shade = 1 + .05 * (2 * w.random.random((N, 1, N, 1)) - 1)
    w.color[mask] = np.clip(tone[:, None] * shade, 0, 255).astype(np.uint8).repeat(TALL, 1)[mask]
    w.full |= mask
    w.soil |= mask
    w.block(px - 2.2 * r, py - tall * 2.5, px + 2.2 * r, py + 1.2 * r)


def ice():
    """Kraina Lodu: snow, a frozen lake and mountains of ice."""
    w = Map(2, 7)
    st = style("#7F97BE", "#E4F0FC", "#56709A", "#3568B2", "#CFF2FF", "snow", "#8FEBFF", ("#2F7FE0", "#E8FCFF"), "#3C7FE0", "#8CC4EE", "#F2FAFF", "#CFE2F4",
               ghost="#8FEBFF", slate="#3F6AA6", fire="#6FE0FF")
    hills = w.calm(6, 34)
    level = GROUND + hills * (8 * w.noise(56, 1) - 2 + 2.4 * w.noise(14, 2))
    lake = w.away([w.spot(436 + dx, 292 + dy) for dx, dy in ((-34, 0), (-12, -6), (12, 0), (34, 8))]) + 5 * w.noise(18, 4)
    level = np.where(lake < 30, GROUND - 1 + (level - GROUND + 1) * np.clip((lake - 23) / 7, 0, 1), level)
    snow = mixed("#C4D9F2", "#FFFFFF", np.clip(.25 + .5 * w.noise(30, 5) + .4 * w.noise(5, 6), 0, 1))
    w.land(level, snow, "#8FAED2", 3, .025)
    crack = np.abs(w.noise(20, 11, 2) - .5) < .014
    w.paint_ground(lake < 23, mixed("#5FB8EC", "#A6E4FF", w.noise(16, 9)), 34)
    w.paint_ground((lake < 23) & crack, "#F0FCFF", 70)
    w.taken |= lake < 25
    w.lay_road("#A9BFDC", "#8AA4C8", "#6A86B0", "#B8CCE6", "#EAF5FF")
    places(w, st)
    mountain(w, 30, 96, 34, 40, "#7C93B8", "#F6FBFF")
    mountain(w, 284, 40, 24, 30, "#7C93B8", "#F6FBFF")
    mountain(w, 636, 60, 28, 34, "#7C93B8", "#F6FBFF")
    for px, py, tall in ((388, 300, 15), (478, 322, 18), (426, 332, 12), (214, 320, 16), (590, 330, 15)):
        spike(w, *w.spot(px, py), tall)
    # A snowman and a house of snow.
    x, z, y = w.base(28, 300)
    w.ball(x, y, z, 10, "#EAF4FF", low=y, rough=.03)
    w.box(x + 6, y, z - 3, 6, 6, 6, "#EAF4FF")
    w.box(x + 11.4, y, z - 2, 1, 5, 4, "#25405F")
    w.block(-20, 270, 82, 340)
    x, z, y = w.base(226, 214)
    for r, up in ((3.4, 2), (2.6, 6.4), (1.9, 9.8)):
        w.ball(x, y + up, z, r, "#FFFFFF", rough=.02)
    w.box(x + 1, y + 9, z + 1.6, 1, 1, 2.4, "#FF8A2A")
    w.tube(x, z, y + 11, y + 12, 2.4, "#26304A")
    w.tube(x, z, y + 12, y + 14, 1.6, "#26304A")
    w.block(204, 180, 250, 246)
    for x, z in w.spots(38, 11):
        pine(w, x, z, w.random.uniform(13, 21))
    for x, z in w.spots(16, 8):
        rock(w, x, z, w.random.uniform(1.5, 3), "#A9BEDC")
    picture = w.shot(vivid=1.2, exposure=.74, sun=(-.9, .45), sunlight="#FFF1DC", skylight="#86AEFF", bright=2., soft=.74, lamps=40,
                     haze=("#BFD8FF", .06, 0))
    flakes(picture, 130, "#FFFFFF", 3)
    boss(picture, w, light="#DDF4FF")
    return picture


def flakes(picture, count, color, seed, sizes=(2, 2, 3, 4), alpha=(110, 235)):
    """Small things in the air: snow, petals, sparks."""
    random = np.random.default_rng(seed)
    layer = Image.new("RGBA", picture.size, (*(int(v) for v in rgb(color)), 0))
    d = ImageDraw.Draw(layer)
    for _ in range(count):
        x, y, r = random.uniform(0, WIDTH), random.uniform(0, HEIGHT), int(random.choice(sizes))
        d.ellipse((x, y, x + r, y + r), fill=(*(int(v) for v in rgb(color)), int(random.uniform(*alpha))))
    picture.alpha_composite(layer)


def coral(w, x, z, kind, color):
    y, r = w.top(x, z), w.random
    if kind == 0:                                                               # branches
        for k in range(6):
            a, far, up = k * 1.05 + r.uniform(0, .6), r.uniform(2.5, 5), r.uniform(6, 12)
            mid = (x + far * .4 * math.cos(a), y + up * .5, z + far * .4 * math.sin(a))
            w.line((x, y - 1, z), mid, 1.1, color, .9)
            w.line(mid, (x + far * math.cos(a), y + up, z + far * math.sin(a)), .9, color, .6)
            w.ball(x + far * math.cos(a), y + up, z + far * math.sin(a), .9, "#FFF0E0", 40)
    elif kind == 1:                                                             # a brain
        w.ball(x, y + 1, z, 4.4, color, ry=3.8, wild=.35, rough=.22)
    elif kind == 2:                                                             # tubes
        for k in range(5):
            a, far, tall = k * 1.26, 2.3, r.uniform(5, 10)
            w.tube(x + far * math.cos(a), z + far * math.sin(a), y, y + tall, 1.4, color, 1.8, hollow=0)
            w.tube(x + far * math.cos(a), z + far * math.sin(a), y + tall - 1, y + tall, 1., "#2A1C3A")
    else:                                                                       # a fan
        for k in range(-3, 4):
            w.line((x, y, z), (x + k * 1.5, y + 10 - abs(k) * 1.1, z), .7, color, .5)
            w.line((x - 4, y + 4 + k * .8, z), (x + 4, y + 4 + k * .8, z), .5, color)


def kelp(w, x, z, tall):
    y, turn = w.top(x, z), w.random.uniform(0, 6)
    for k in range(int(tall)):
        a, b = x + 1.4 * math.sin(k * .5 + turn), z + 1.2 * math.cos(k * .4 + turn)
        w.box(a, y + k, b, 1, 1, 1, "#2F9A5E")
        if k % 3 == 0:
            w.box(a + (1 if k % 2 else -2), y + k, b, 2, 1, 1, "#52C47A")


def wreck(w, px, py):
    """The hull of a sunken ship."""
    x, z, y = w.base(px, py)
    long = 23
    for k in range(-long, long + 1):
        half = 8 * math.sqrt(max(0, 1 - (abs(k) / (long + 1)) ** 2.6))
        lift = round((k / long) ** 2 * 5) if k > 0 else round((k / long) ** 2 * 3)
        for h in range(11):
            wide = half * (.45 + .55 * min(1, h / 6))
            if (abs(k * 7 + h * 3) % 23) < 4 and h > 3:
                continue
            tone = "#8A5E3A" if h % 3 else "#6B4628"
            for side in (-1, 1):
                w.box(x + k, y - 2 + h + lift, z + side * wide - .5, 1, 1, 1.6, tone, rough=.14)
        w.box(x + k, y + 3 + lift, z - half + 1, 1, 1, max(1, 2 * half - 2), "#A87848" if k % 3 else "#7A5230", rough=.12)
    w.box(x - long, y + 8, z - 5, 9, 7, 10, "#7E5230", rough=.12)
    w.box(x - long - 1, y + 14, z - 6, 11, 1, 12, "#A87848")
    w.box(x - long + 8.6, y + 10, z - 2, 1, 3, 4, "#7FFFE0", 200)
    w.line((x + 1, y + 2, z), (x + 5, y + 31, z - 2), 1., "#6B4628", .7)
    w.line((x - 4, y + 23, z - 1), (x + 12, y + 25, z - 2), .7, "#6B4628")
    for k in range(9):
        w.box(x - 2 + k * 1.4, y + 13 + k % 4, z - 1.6, 1.6, 9 - k % 4 + (k % 3), 1, "#D8CDB4", rough=.1)
    w.line((x + long, y + 9, z), (x + long + 10, y + 16, z), .8, "#6B4628", .5)
    w.block(px - 100, py - 76, px + 110, py + 58)


def fish(w, px, py, color, stripe="#FFFFFF", up=10):
    x, z = (round(v) for v in w.spot(px, py, GROUND + up))
    y = GROUND + up
    w.box(x, y, z, 5, 3, 2, color, 40)
    w.box(x + 2, y, z, 1, 3, 2, stripe, 40)
    w.box(x - 2, y - 1, z, 2, 1, 2, color, 40)
    w.box(x - 2, y + 3, z, 2, 1, 2, color, 40)
    w.box(x + 4, y + 2, z + 1.4, 1, 1, 1, "#101828")


def reef():
    """Koralowa Rafa: the bottom of a warm sea with a sunken ship."""
    w = Map(3, 9)
    st = style("#A8CFC8", "#F6EAD2", "#5F9C9C", "#FF7F9C", "#FFE3B8", "shell", "#8FFFE8", ("#1FA0C8", "#D8FFF4"), "#FF9A4A", "#D8589A", "#FF9CCB", "#EAD9A8",
               ghost="#8FFFE8", slate="#4C8FA8", fire="#FF9A3A")
    hills = w.calm(6, 36)
    level = GROUND + hills * (9 * w.noise(50, 1) - 2.4 + 2 * w.noise(12, 2))
    sand = mixed("#5FBFC4", "#B4F0E2", .5 * w.noise(24, 5) + .5 * w.noise(4, 6))
    reef_ = w.noise(40, 7) > .6
    sand = np.where((reef_ & (hills > .3))[..., None], mixed("#1F7F9C", "#3FA8B4", w.noise(5, 8)), sand)
    light = np.abs(w.noise(15, 21, 2) - .5) < .045                              # the net of light under waves
    sand[light] = np.clip(sand[light] * 1.16 + 10, 0, 255)
    w.land(level, sand, "#3F8FA0", 2, .05)
    w.lay_road("#FBF1CC", "#E4D3A0", "#B7A06C", "#EFE0B0", "#FFF9DC")
    places(w, st)
    wreck(w, 92, 96)
    for px, py, color, up in ((214, 196, "#FF9A2A", 14), (232, 206, "#FF9A2A", 10), (196, 210, "#FF9A2A", 8), (446, 150, "#4FC8FF", 18), (462, 162, "#4FC8FF", 12),
                              (470, 300, "#FFD93A", 16), (488, 310, "#FFD93A", 12), (452, 316, "#FFD93A", 9), (320, 30, "#FF7AB8", 12), (300, 22, "#FF7AB8", 15)):
        fish(w, px, py, color, up=up)
    tones = ("#FF6F91", "#FF9A3A", "#B06BFF", "#FFD14A", "#FF5A5A", "#4FD8C8")
    for x, z in w.spots(56, 9):
        coral(w, x, z, int(w.random.integers(4)), tones[int(w.random.integers(6))])
    for x, z in w.spots(34, 6):
        kelp(w, x, z, w.random.uniform(9, 20))
    for x, z in w.spots(20, 7):
        rock(w, x, z, w.random.uniform(1.6, 3.4), "#6F8F9C")
    picture = w.shot(vivid=1.24, exposure=.7, sun=(-.6, .4), sunlight="#E4FFF6", skylight="#4FA8F0", bright=1.75, soft=.85, lamps=50,
                     haze=("#0F78C8", .3, .04))
    rays(picture, "#D8FFFF")
    random = np.random.default_rng(4)
    bubbles = Image.new("RGBA", picture.size, (210, 248, 255, 0))
    d = ImageDraw.Draw(bubbles)
    for px, py in ((60, 60), (150, 40), (290, 190), (452, 60), (610, 120), (446, 262), (226, 316), (20, 200)):
        for k in range(6):
            x, y, r = px + random.uniform(-8, 8), py - k * 9 + random.uniform(-3, 3), random.uniform(1.6, 4.4)
            r += .8
            d.ellipse((x - r, y - r, x + r, y + r), outline=(236, 254, 255, 235), fill=(200, 245, 255, 80), width=2)
    picture.alpha_composite(bubbles)
    boss(picture, w, (56, 12), 66, light="#B8FFF4")
    return picture


def rays(picture, color, count=6, seed=5, strength=34):
    """Slanting light through water or dust."""
    random = np.random.default_rng(seed)
    layer = Image.new("L", (WIDTH // 2, HEIGHT // 2), 0)
    d = ImageDraw.Draw(layer)
    for k in range(count):
        x, wide = (k + random.uniform(.1, .7)) * WIDTH / 2 / count, random.uniform(8, 26)
        d.polygon(((x, -4), (x + wide, -4), (x + wide * 1.9 - 46, HEIGHT / 2), (x - 58, HEIGHT / 2)), fill=int(strength * random.uniform(.5, 1)))
    layer = layer.filter(ImageFilter.GaussianBlur(5)).resize((WIDTH, HEIGHT), Image.BICUBIC)
    fall = Image.fromarray(np.repeat(np.linspace(1, .15, HEIGHT)[:, None], WIDTH, 1).astype(np.float32) * np.asarray(layer), "F").convert("L")
    light = Image.new("RGBA", picture.size, (*(int(v) for v in rgb(color)), 0))
    light.putalpha(fall)
    picture.alpha_composite(light)


def mushroom(w, x, z, tall, cap, spots="#FFF3E0", glow_=0, stem="#EFE3CC"):
    y = w.top(x, z)
    lean = w.random.uniform(-.1, .1) * tall, w.random.uniform(-.1, .1) * tall
    tip = (x + lean[0], y + tall * .72, z + lean[1])
    w.line((x, y - 1, z), tip, max(1., tall * .1), stem, max(.8, tall * .075), rough=.08)
    r = max(2.2, tall * .42)
    w.tube(tip[0], tip[2], tip[1] - 1, tip[1], r * .86, "#D9B9A2", rough=.06)
    w.ball(*tip, r, cap, glow_, ry=r * .72, low=round(tip[1]), rough=.07)
    for k in range(int(3 + r)):
        a, up = w.random.uniform(0, 6.3), w.random.uniform(.15, .95)
        far = r * math.sqrt(1 - up * up)
        w.ball(tip[0] + far * math.cos(a), tip[1] + up * r * .72, tip[2] + far * math.sin(a), max(.8, r * .15), spots, max(glow_, 0))


def hut(w, px, py, cap, r=11):
    """A house in a mushroom."""
    x, z, y = w.base(px, py)
    w.tube(x, z, y - 1, y + 13, r * .72, "#F2E6D0", r * .6, rough=.06)
    w.box(x - 2, y, z + r * .7 - 1, 5, 8, 2, "#7A4A2A")
    w.box(x + r * .66 - 1, y + 5, z - 2, 2, 4, 4, "#FFD873", 230)
    w.box(x + 3, y + 8, z + r * .6 - 1, 3, 3, 2, "#FFD873", 230)
    w.tube(x, z, y + 12, y + 13, r * 1.2, "#D9B9A2")
    w.ball(x, y + 13, z, r * 1.34, cap, ry=r * .95, low=y + 13, rough=.06)
    for a, up in ((.6, .3), (1.6, .62), (2.6, .25), (-.4, .55), (.9, .85), (3.6, .5), (.1, .2)):
        far = r * 1.34 * math.sqrt(1 - up * up)
        w.ball(x + far * math.cos(a), y + 13 + up * r * .95, z + far * math.sin(a), 1.9, "#FFF1DC")
    w.box(x - 6, y + 20, z - 4, 3, 9, 3, "#8A7264")
    w.block(px - 62, py - 76, px + 62, py + 36)


def mushrooms():
    """Grzybowy Las: a dim wood of giant mushrooms that glow."""
    w = Map(4, 13)
    st = style("#9A8274", "#EADBC4", "#6E5A52", "#D2384A", "#FFE9B0", "cap", "#FFD873", ("#7A3AD8", "#F2C8FF"), "#B060E0", "#7A3E9A", "#B86AD8", "#8A7A70",
               ghost="#8CFFB0", slate="#6A4A7A", fire="#FFB040")
    hills = w.calm(6, 34)
    level = GROUND + hills * (10 * w.noise(46, 1) - 3 + 2.6 * w.noise(12, 2))
    moss = mixed("#3E6B4C", "#76A85A", np.clip(.15 + .5 * w.noise(26, 5) + .4 * w.noise(4, 6), 0, 1))
    violet = w.noise(38, 7) > .58
    moss = np.where(violet[..., None], mixed("#46406C", "#6E5C94", w.noise(5, 8)), moss)
    pool = w.away([w.spot(290 + a, 224 + b) for a, b in ((-14, 4), (8, -4))]) + 4 * w.noise(12, 4)
    level = np.where(pool < 13, GROUND - 5, level)
    w.land(level, moss, "#3A2E4C", 2, .07)
    w.water(pool < 13.4, GROUND - 2, mixed("#38C8A8", "#B4FFE0", w.noise(6, 9)), 120)
    w.taken |= pool < 17
    w.lay_road("#CDB4C8", "#A98CA8", "#7A5C80", "#BFA6BC", "#E9D6EA")
    places(w, st, {1: (4, -34), 3: (8, -34)})
    hut(w, 58, 262, "#E0A03A", 10)
    for px, py, tall, cap in ((594, 288, 46, "#D2384A"), (490, 330, 36, "#8C4AD0"), (212, 40, 34, "#D2384A"), (20, 170, 34, "#3FA8B8"), (548, 340, 26, "#E07A3A"),
                              (238, 330, 32, "#D05AA8"), (432, 60, 30, "#8C4AD0"), (120, 338, 26, "#D2384A")):
        x, z, _ = w.base(px, py)
        mushroom(w, x, z, tall, cap)
        w.block(px - 34, py - 20, px + 34, py + 24)
    caps = ("#D2384A", "#E07A3A", "#8C4AD0", "#D05AA8", "#3FA8B8")
    for x, z in w.spots(28, 12):
        mushroom(w, x, z, w.random.uniform(8, 18), caps[int(w.random.integers(5))])
    for x, z in w.spots(38, 6):
        mushroom(w, x, z, w.random.uniform(4, 6), ("#7FFFD4", "#FF9CEB", "#A8E4FF")[int(w.random.integers(3))], "#FFFFFF", 210, "#D8F0E8")
    for x, z in w.spots(18, 7):
        rock(w, x, z, w.random.uniform(1.5, 3), "#5E5470")
    picture = w.shot(vivid=1.26, exposure=.86, sun=(-.8, .5), sunlight="#FFD4C4", skylight="#8E78FF", bright=1.7, soft=.8, lamps=85,
                     haze=("#7A4AB8", .16, 0))
    rays(picture, "#FFE4F4", strength=26)
    flakes(picture, 90, "#FFD6F8", 6, (2, 2, 3))
    boss(picture, w, light="#FFD8F0")
    return picture


def basalt(w, x, z):
    for k in range(5):
        a, far = k * 1.26, 2.7 if k else 0
        gx, gz = x + far * math.cos(a), z + far * math.sin(a)
        y = w.top(gx, gz)
        tall = w.random.uniform(3, 12)
        w.tube(gx, gz, y - 1, y + tall, 1.5, "#4E464C", rough=.12)
        w.tube(gx, gz, y + tall, y + tall + 1, 1.5, "#7A6E74")


def magma():
    """Kuźnia Magmy: a volcano, rivers of lava and a forge."""
    w = Map(5, 17)
    st = style("#5E5258", "#8E7E80", "#3A3036", "#A8321E", "#FFB04A", "cone", "#FFB04A", ("#D8300E", "#FFE27A"), "#FF6A2A", "#3E363C", "#6E6064", "#4A4046",
               ghost="#FF9A3A", slate="#4A2A2A", fire="#FF7A22", square=True)
    hills = w.calm(6, 34)
    level = GROUND + hills * (8 * w.noise(44, 1) - 2.4 + 3 * w.noise(9, 2))
    river = w.away([w.spot(*p) for p in curve([(500, -30), (476, 40), (458, 110), (470, 180), (436, 244), (410, 300), (440, 390)])])
    pool = w.away([w.spot(*p) for p in curve([(-30, 330), (60, 316), (150, 330), (230, 318), (320, 336), (410, 318)])])
    lava = np.minimum(river, pool + 1) + 3.4 * (w.noise(8, 3) - .5)
    vx, vz = w.spot(285, 92)
    far = np.hypot(w.x - vx, w.z - vz)
    level = np.where(lava < 14, GROUND - 4 + (level - GROUND + 4) * np.clip((lava - 6) / 8, 0, 1), level)
    cone = GROUND + 34 * np.clip(1 - far / 27, 0, 1) ** .82 + 2 * np.sin(np.arctan2(w.z - vz, w.x - vx) * 9)
    level = np.where((far < 27) & (far > 6.4), np.maximum(level, cone), np.where(far <= 6.4, GROUND + 19, level))
    stone = mixed("#3A3034", "#6C5C5E", np.clip(.1 + .5 * w.noise(22, 5) + .45 * w.noise(4, 6), 0, 1))
    ash = (w.noise(30, 8) > .6)[..., None]
    stone = np.where(ash, mixed("#5C4038", "#84604E", w.noise(5, 9)), stone)
    w.land(level, stone, "#2A2226", 2, .08)
    heat = mixed("#F0380E", "#FFB42E", np.clip(1.05 - lava / 7 + 1.3 * (w.noise(9, 12) - .55), 0, 1))
    w.water(lava < 6.6, GROUND - 2, heat, 150)
    w.water(far <= 6.6, GROUND + 22, "#FFB02E", 255)
    w.paint_ground((lava >= 6.6) & (lava < 8.4), "#7A2A16", 60)
    crack = (np.abs(w.noise(26, 13, 3) - .5) < .010) & (lava > 12) & (w.road > 8) & (w.near > 20) & (far > 27)
    w.paint_ground(crack, "#FF6A1E", 190)
    # Lava runs down the front of the mountain.
    for turn, wide in ((.62, .16), (1.25, .12), (.05, .1)):
        angle = np.arctan2(w.z - vz, w.x - vx)
        run = (np.abs(angle - turn - .16 * np.sin(far / 3.2)) < wide) & (far > 5) & (far < 27)
        w.paint_ground(run, mixed("#FF4A12", "#FFC23A", np.clip(1 - far / 30, 0, 1)), 225)
    w.taken |= (lava < 10) | (far < 30)
    w.lay_road("#B08E7C", "#8A6A5C", "#4E3A34", "#9A8078", "#D8B49C")
    deck = (w.road < 6) & (river < 10)
    for gx, gz in zip(*np.nonzero(deck)):
        w.box(gx, GROUND - 1, gz, 1, 2, 1, "#8E7E80", rough=.1)
    for gx, gz in zip(*np.nonzero((w.road >= 5.6) & (w.road < 7) & (river < 10))):
        w.box(gx, GROUND, gz, 1, 4 if (gx + gz) % 7 < 3 else 2, 1, "#6E5E62", rough=.1)
    places(w, st)
    # The forge with its two chimneys and an anvil.
    x, z, y = w.base(48, 128)
    w.box(x - 10, y - 1, z - 8, 20, 12, 16, "#6A5A5C", rough=.12)
    w.box(x - 11, y + 11, z - 9, 22, 2, 18, "#A8321E", rough=.1)
    w.box(x - 9, y + 13, z - 6, 18, 2, 12, "#A8321E", rough=.1)
    w.box(x - 4, y, z + 8, 9, 8, 1, "#FF9A2E", 240)
    w.box(x + 10, y + 3, z - 4, 1, 5, 7, "#FF9A2E", 240)
    for a, tall in ((-7, 30), (5, 25)):
        w.tube(x + a, z - 3, y + 11, y + tall, 2.6, "#54484C", rough=.12)
        w.tube(x + a, z - 3, y + tall, y + tall + 2, 3.4, "#8E7E80")
        w.tube(x + a, z - 3, y + tall + 1, y + tall + 2, 1.8, "#FF8A2A", glow=250)
    ax, az = x + 15, z + 13
    w.box(ax, w.top(ax, az), az, 5, 3, 3, "#3A3438")
    w.box(ax - 2, w.top(ax, az), az - 1, 9, 2, 5, "#9AA0AC")
    w.block(-20, 20, 128, 176)
    for x, z in w.spots(30, 11):
        basalt(w, x, z)
    for x, z in w.spots(26, 8):
        rock(w, x, z, w.random.uniform(1.6, 3.6), "#4A3E44")
    picture = w.shot(vivid=1.26, exposure=.92, sun=(-.8, .45), sunlight="#FFCDA8", skylight="#8C7CC8", bright=1.7, soft=.66, lamps=95,
                     haze=("#7A2A1A", .16, 0), bloom=.8)
    smoke(picture, 285, 14, 5, "#3A2A30", 78)
    for a, py in ((34, 40), (68, 46)):
        smoke(picture, a, py, 3, "#4A3C42", 34, seed=a)
    flakes(picture, 110, "#FFB43C", 6, (2, 2, 3), (150, 255))
    boss(picture, w, light="#FFB080")
    return picture


def smoke(picture, x, y, count, color, size, seed=2):
    """A plume that rises from (x, y) and drifts to the right."""
    random = np.random.default_rng(seed)
    for k in range(count * 3):
        t = k / (count * 3)
        glow(picture, x + t * size * .7 + random.uniform(-6, 6) * t, y - t * size * .7, size * (.16 + .3 * t), color, int(190 * (1 - t * .75)))


def bamboo(w, x, z, tall):
    for k in range(5):
        a, far = k * 1.3 + w.random.uniform(0, .8), w.random.uniform(1.2, 4) if k else 0
        gx, gz, high = x + far * math.cos(a), z + far * math.sin(a), tall * w.random.uniform(.7, 1.05)
        y = w.top(gx, gz) if k else w.top(x, z)
        for h in range(int(high)):
            w.box(gx, y + h, gz, 1, 1, 1, "#CFE07A" if h % 5 == 4 else "#8CBF46", rough=.06)
        for h in range(3):
            b = w.random.uniform(0, 6.3)
            top = y + high * (.62 + .18 * h)
            w.line((gx, top, gz), (gx + 3.6 * math.cos(b), top + 1, gz + 3.6 * math.sin(b)), .8, "#6DAE3C", .5, rough=.15)


def cherry(w, x, z, tall=17):
    y = w.top(x, z)
    w.line((x, y - 1, z), (x + 1, y + tall * .5, z), 1.2, "#5E3E34", .9)
    r = tall * .3
    for a, up, far, k in ((0, .8, 0, 1.), (.6, .62, .95, .8), (2.7, .66, .9, .78), (4.6, .6, .85, .76), (1.7, .52, 1.05, .6)):
        w.ball(x + far * r * math.cos(a), y + tall * up, z + far * r * math.sin(a), r * k, ("#FF9CC4", "#FFB8D6", "#F886B4")[int(w.random.integers(3))],
               10, ry=r * k * .8, wild=.45, rough=.1)
    for _ in range(14):
        a, far = w.random.uniform(0, 6.3), w.random.uniform(0, tall * .55)
        gx, gz = x + far * math.cos(a), z + far * math.sin(a)
        if w.top(gx, gz) <= y + 1:
            w.box(gx, w.top(gx, gz) - 1, gz, 1, 1, 1, "#FFB8D6")


def lantern(w, x, z):
    y = w.top(x, z)
    w.box(x - 1, y, z - 1, 3, 1, 3, "#8E9690")
    w.box(x, y + 1, z, 1, 3, 1, "#A8B0A8")
    w.box(x - 1, y + 4, z - 1, 3, 2, 3, "#FFD88A", 230)
    w.box(x - 2, y + 6, z - 2, 5, 1, 5, "#7C847E")
    w.box(x, y + 7, z, 1, 1, 1, "#7C847E")


def grove():
    """Bambusowy Gaj: bamboo, cherry trees, a pagoda and a pond with a red bridge."""
    w = Map(6, 21)
    st = style("#EFE4CE", "#C8402E", "#8A5A40", "#2F7A66", "#FFD873", "pagoda", "#FFD07A", ("#18A080", "#E8FFD0"), "#D8433A", "#3F8A44", "#7CC05A", "#D8CCA8",
               ghost="#8CFFC8", slate="#2F5F56", fire="#FFB04A", square=True)
    hills = w.calm(6, 34)
    level = GROUND + hills * (9 * w.noise(52, 1) - 2.6 + 1.8 * w.noise(12, 2))
    pond = w.away([w.spot(436 + a, 300 + b) for a, b in ((-40, 6), (-20, -4), (0, -2), (22, 6), (44, 0))]) + 5 * w.noise(14, 4)
    level = np.where(pond < 20, GROUND - 5 + (level - GROUND + 5) * np.clip((pond - 15) / 5, 0, 1), level)
    grass = mixed("#69A84E", "#A9D86A", np.clip(.1 + .5 * w.noise(26, 5) + .45 * w.noise(4, 6), 0, 1))
    w.land(level, grass, "#7A6448", 2, .06)
    w.water(pond < 16, GROUND - 2, mixed("#2F9FB4", "#8FE8DC", w.noise(6, 9)), 30)
    w.paint_ground((pond >= 16) & (pond < 18.4), mixed("#B8AE90", "#DCD4B8", w.noise(2, 10)))
    w.taken |= pond < 20
    w.lay_road("#E8DCC0", "#C9B998", "#8E7E60", "#E4D8BC", "#FFF6DC")
    places(w, st)
    # A red bridge over the pond.
    x, z, _ = w.base(436, 298)
    for k in range(-17, 18):
        up = GROUND + round(6 * (1 - (k / 17) ** 2))
        w.box(x + k, up, z - 3, 1, 1, 7, "#B8784A" if k % 3 else "#8A5A34")
        for side in (-4, 4):
            w.box(x + k, up + 3, z + side, 1, 1, 1, "#D8382E")
            if k % 4 == 0:
                w.box(x + k, up - 2, z + side, 1, 6, 1, "#D8382E")
    for a, b, tone in ((-60, 14, "#FF8A3A"), (-30, 22, "#FFFFFF"), (40, 18, "#FF8A3A"), (62, 6, "#FFFFFF")):
        gx, gz = (round(v) for v in w.spot(436 + a, 300 + b, GROUND - 2))
        w.box(gx, GROUND - 2, gz, 4, 1, 1, tone, 50)
    for a, b in ((-48, -2), (28, 24), (54, 20), (-14, 26)):
        gx, gz = (round(v) for v in w.spot(436 + a, 300 + b, GROUND - 2))
        w.tube(gx, gz, GROUND - 2, GROUND - 1, 1.8, "#5FB848")
        w.box(gx, GROUND - 1, gz, 1, 1, 1, "#FF9CC4", 70)
    w.block(340, 236, 530, 350)
    # The great pagoda.
    x, z, y = w.base(74, 118)
    w.box(x - 12, y - 2, z - 12, 24, 3, 24, "#A8A294")
    for floor in range(4):
        half, at = 9 - 1.7 * floor, y + 1 + 9 * floor
        w.tube(x, z, at, at + 7, half, "#EFE4CE", square=True)
        for a in range(-int(half), int(half) + 1, 4):
            w.box(x + a, at, z + half, 1, 7, 1, "#C8402E")
            w.box(x + half, at, z + a, 1, 7, 1, "#C8402E")
        w.box(x - 1, at + 2, z + half, 3, 3, 1.4, "#FFD07A", 235)
        w.box(x + half, at + 2, z - 1, 1.4, 3, 3, "#FFD07A", 235)
        w.tube(x, z, at + 6, at + 7, half + 4, "#2F7A66", square=True, rough=.09)
        w.tube(x, z, at + 7, at + 8, half + 2.4, "#3C8F78", square=True, rough=.09)
        w.tube(x, z, at + 8, at + 9, half + .8, "#2F7A66", square=True, rough=.09)
        for a, b in ((-1, -1), (-1, 1), (1, -1), (1, 1)):
            w.box(x + a * (half + 4) - .5, at + 7, z + b * (half + 4) - .5, 1, 2, 1, "#FFD873", 60)
    w.box(x, y + 36, z, 1, 6, 1, "#FFD873", 120)
    w.block(-20, -20, 150, 184)
    for px, py in ((186, 292), (30, 312), (598, 330), (212, 176)):
        x, z, _ = w.base(px, py)
        cherry(w, x, z, w.random.uniform(20, 24))
        w.block(px - 26, py - 20, px + 26, py + 30)
    for x, z in w.spots(9, 24):
        cherry(w, x, z, w.random.uniform(14, 19))
    for x, z in w.spots(38, 11):
        bamboo(w, x, z, w.random.uniform(14, 24))
    for x, z in w.spots(9, 16):
        lantern(w, round(x), round(z))
    for x, z in w.spots(24, 7):
        bush(w, x, z, w.random.uniform(1.6, 2.8), "#6DB04A")
    picture = w.shot(vivid=1.2, exposure=.76, sun=(-.8, .45), sunlight="#FFF0CC", skylight="#A4D0F4", bright=2.1, soft=.74, lamps=36,
                     haze=("#D8F4E0", .07, 0))
    flakes(picture, 90, "#FFC4DC", 8, (3, 3, 4), (170, 255))
    boss(picture, w, light="#F4FFD8")
    return picture


def cluster(w, x, z, tall, color, light, glow_=26):
    """Crystals that grow out of one root."""
    y, turn = w.top(x, z), w.random.uniform(0, 6.3)
    for k in range(6):
        a, lean, share = turn + k * 1.26, 0. if k == 0 else w.random.uniform(.25, .5), 1. if k == 0 else w.random.uniform(.4, .75)
        high = tall * share
        base = (x + (0 if k == 0 else 1.8) * math.cos(a), y - 1, z + (0 if k == 0 else 1.8) * math.sin(a))
        tip = (base[0] + lean * high * math.cos(a), y + high, base[2] + lean * high * math.sin(a))
        r = max(.8, tall * .075 * (.6 + share * .5))
        body = tuple(b + (c - b) * .8 for b, c in zip(base, tip))
        w.line(base, body, r, color, r, glow=glow_, rough=.16)
        w.line(body, tip, r, light, .4, glow=min(255, glow_ + 24), rough=.05)


def cart(w, px, py, load="#7FE3FF"):
    x, z, y = w.base(px, py)
    w.box(x, y + 2, z, 9, 5, 6, "#7A5A3E", rough=.1)
    w.box(x + 1, y + 6, z + 1, 7, 2, 4, load, 170, rough=.25)
    w.box(x - 1, y + 6, z - 1, 11, 1, 1, "#A8B0C0")
    w.box(x - 1, y + 6, z + 6, 11, 1, 1, "#A8B0C0")
    for a in (1, 6):
        w.box(x + a, y, z + 6, 2, 2, 1, "#2E2A36")
    w.block(px - 26, py - 24, px + 34, py + 24)


def caves():
    """Kryształowe Groty: a cave full of shining crystals, with a lake and a mine."""
    w = Map(7, 25)
    st = style("#6E64A0", "#A99CE0", "#463E74", "#5FE0FF", "#E8FCFF", "spire", "#9FF0FF", ("#6A2AE0", "#E8D0FF"), "#C86BFF", "#54488C", "#8E7EDC", "#4A4078",
               ghost="#7FFFE8", slate="#5A4E96", fire="#FF7AE8", square=True)
    hills = w.calm(6, 32)
    level = GROUND + hills * (11 * w.noise(38, 1) - 3 + 3 * w.noise(9, 2))
    lake = w.away([w.spot(566 + a, 304 + b) for a, b in ((-44, 8), (-20, -6), (6, -2), (34, 4))]) + 5 * w.noise(14, 4)
    level = np.where(lake < 24, GROUND - 5 + (level - GROUND + 5) * np.clip((lake - 18) / 6, 0, 1), level)
    stone = mixed("#352C58", "#5E5290", np.clip(.05 + .55 * w.noise(24, 5) + .45 * w.noise(4, 6), 0, 1))
    w.land(level, stone, "#231C40", 2, .08)
    w.water(lake < 19.4, GROUND - 2, mixed("#0A5C8C", "#5FE8E8", np.clip(1.6 * w.noise(7, 9) - .3, 0, 1)), 44)
    vein = (np.abs(w.noise(30, 13, 3) - .5) < .008) & (w.road > 8) & (w.near > 20)
    w.paint_ground(vein, "#B07BFF", 210)
    w.taken |= lake < 23
    w.lay_road("#C8BCE4", "#A094C4", "#5A5082", "#A498CC", "#E4DAFF")
    places(w, st, {1: (4, -34), 3: (8, -34)})
    # Rails of a mine with two carts.
    rails = curve([(-20, 236), (40, 262), (96, 300), (150, 330), (230, 336), (300, 322), (330, 372)])
    way = w.away([w.spot(*p) for p in rails])
    flat = (way < 5) & (w.road > 6)
    for gx, gz in zip(*np.nonzero(flat)):
        w.full[gx, GROUND:GROUND + 9, gz] = False
        w.full[gx, GROUND - 4:GROUND, gz] = True
        w.color[gx, GROUND - 1, gz] = rgb("#5A4E78")
    for k, (a, b) in enumerate(rails):
        gx, gz = w.spot(a, b)
        if k % 3 == 0:
            w.box(gx - 2, GROUND, gz - 2, 5, 1, 1 if k % 2 else 5, "#7A5638", rough=.14)
    w.color[:, GROUND, :][(np.abs(way - 2.6) < .55) & flat] = rgb("#B8C2D8")
    w.full[:, GROUND, :] |= (np.abs(way - 2.6) < .55) & flat
    w.taken |= way < 8
    cart(w, 66, 268)
    cart(w, 204, 326, "#FF9CEB")
    tones = (("#3FD0FF", "#D8FAFF"), ("#A05BFF", "#EBD4FF"), ("#FF6AD0", "#FFD8F4"), ("#3FE8B8", "#DCFFF2"))
    for px, py, tall, tone in ((214, 46, 34, 0), (28, 200, 32, 1), (286, 214, 30, 2), (486, 330, 30, 1), (632, 240, 30, 0), (438, 40, 28, 2), (22, 340, 30, 3)):
        x, z, _ = w.base(px, py)
        cluster(w, x, z, tall, *tones[tone])
        w.block(px - 32, py - 14, px + 32, py + 22)
    for x, z in w.spots(42, 11):
        cluster(w, x, z, w.random.uniform(7, 16), *tones[int(w.random.integers(4))])
    for x, z in w.spots(24, 9):
        y, tall = w.top(x, z), w.random.uniform(7, 16)
        w.tube(x, z, y - 1, y + tall, 3, "#4E447C", .5, rough=.14)
    for x, z in w.spots(24, 7):
        rock(w, x, z, w.random.uniform(1.5, 3.2), "#5A5088")
    picture = w.shot(vivid=1.24, exposure=1., sun=(-.7, .5), sunlight="#DCD2FF", skylight="#7A74E8", bright=1.35, soft=.7, lamps=60,
                     haze=("#1E1250", .16, 0), bloom=.7)
    flakes(picture, 80, "#E4D8FF", 6, (2, 2, 3))
    boss(picture, w, light="#E8D0FF")
    return picture


def floating(w, circles, level, rough=6., deep=.85):
    """Leaves only islands of the land: circles (px, py, radius in cubes), pointed underneath."""
    inside = np.full((N, N), -1e9, np.float32)
    for px, py, r in circles:
        x, z = w.spot(px, py)
        np.maximum(inside, r - np.hypot(w.x - x, w.z - z), out=inside)
    inside += rough * (w.noise(11, 41) - .5) * 2
    low = level - 4 - np.clip(inside, 0, 40) * deep - 5 * w.noise(7, 42)
    high = np.arange(TALL)[None, :, None]
    w.full &= ~((inside < 0)[:, None, :] | (high < np.maximum(low, 1)[:, None, :]))
    w.soil &= w.full
    w.taken |= inside < 3
    return inside


def planks(w, inside, tone, rail, glow_=0, gap=4, high=1):
    """Bridges where the road leaves an island."""
    px, py = w.px, w.py
    open_ = (inside < 1.5) & (w.road < 4.6) & (py > -10)
    step = np.zeros((N, N), int)
    walk = [w.spot(*p) for p in w.path]
    best = np.full((N, N), 1e9, np.float32)
    for k, (a, b) in enumerate(walk):
        far = (w.x - a) ** 2 + (w.z - b) ** 2
        near = far < best
        best[near], step[near] = far[near], k
    for gx, gz in zip(*np.nonzero(open_)):
        k = step[gx, gz]
        if k % gap:
            w.box(gx, GROUND - high, gz, 1, 1, 1, tone[(k // gap) % len(tone)], glow_, rough=.12)
    if rail:
        for gx, gz in zip(*np.nonzero((inside < 2.5) & (w.road >= 4.6) & (w.road < 5.8))):
            w.box(gx, GROUND - 1, gz, 1, 5 if step[gx, gz] % 6 == 0 else 1, 1, rail)
            w.box(gx, GROUND + 3, gz, 1, 1, 1, rail)


def bolt(picture, x, y, tall, seed):
    """A flash of lightning."""
    random = np.random.default_rng(seed)
    points, layer = [(x, y)], Image.new("RGBA", (WIDTH * 2, HEIGHT * 2))
    while points[-1][1] < y + tall:
        a, b = points[-1]
        points.append((a + random.uniform(-15, 13), b + random.uniform(9, 17)))
    d = ImageDraw.Draw(layer)
    lines = [points]
    for k in (2, 4):
        if k < len(points) - 1:
            a, b = points[k]
            side = [(a, b)]
            for _ in range(3):
                side.append((side[-1][0] + random.uniform(6, 16) * (1 if k == 2 else -1), side[-1][1] + random.uniform(6, 13)))
            lines.append(side)
    for number, line in enumerate(lines):
        d.line([(2 * a, 2 * b) for a, b in line], fill=(255, 252, 214, 255), width=7 if number == 0 else 4, joint="curve")
    layer = layer.resize((WIDTH, HEIGHT), Image.LANCZOS)
    soft = layer.filter(ImageFilter.GaussianBlur(7))
    for _ in range(2):
        picture.alpha_composite(soft)
    glow(picture, *points[0], 60, "#BFD4FF", 120)
    picture.alpha_composite(layer)


def storm():
    """Wyspy Burz: islands over the clouds of a storm, with bridges between them."""
    w = Map(8, 29)
    st = style("#C2D0E8", "#F6FAFF", "#8494B8", "#2E62B8", "#FFD873", "cone", "#A8ECFF", ("#2A6AE8", "#E4FCFF"), "#F6C453", "#4E8C5C", "#7CC07A", "#C8D4E8",
               ghost="#9FF4FF", slate="#3A5C98", fire="#7FD8FF")
    hills = np.clip((w.near - 18) / 12, 0, 1) * np.clip((w.road - 6) / 8, 0, 1)
    level = GROUND + hills * (6 * w.noise(30, 1) - 1 + 1.6 * w.noise(8, 2))
    grass = mixed("#5E9E62", "#A6D67C", np.clip(.1 + .5 * w.noise(22, 5) + .45 * w.noise(4, 6), 0, 1))
    under = mixed("#5C6480", "#8C95B0", w.noise(6, 7))
    w.land(level, grass, under, 2, .08)
    n = w.nodes
    inside = floating(w, [(n[0][0] - 4, n[0][1] - 14, 27), (n[1][0] + 4, n[1][1] - 16, 25), (n[2][0], n[2][1] - 8, 31), (n[3][0] + 6, n[3][1] - 16, 26),
                          (n[4][0] + 10, n[4][1] - 24, 34), (n[4][0] + 34, n[4][1] - 70, 32), (56, 62, 17), (290, 30, 13), (628, 40, 14), (206, 334, 13),
                          (452, 318, 14)], level)
    planks(w, inside, ("#B07C48", "#9A6A3A"), "#E8DCC0")
    solid = inside > 1.5
    road = w.road.copy()
    w.road = np.where(solid, road, 99)
    w.lay_road("#E4E8F0", "#BCC6DA", "#8494B4", "#D4DCEC", "#FFFFFF")
    w.road = road
    places(w, st)
    # A tower that catches the lightning.
    x, z, y = w.base(56, 60)
    w.tube(x, z, y - 1, y + 20, 5, "#C2D0E8", 4, rough=.1)
    w.tube(x, z, y + 19, y + 21, 6, "#F6FAFF")
    w.tube(x, z, y + 21, y + 29, 5.4, "#2E62B8", .5)
    w.box(x, y + 29, z, 1, 7, 1, "#F6C453", 80)
    w.ball(x, y + 37, z, 1.8, "#E4FCFF", 255)
    w.box(x + 3.4, y + 9, z - 1, 2, 4, 2, "#A8ECFF", 235)
    w.block(-20, -30, 118, 96)
    for x, z in w.spots(26, 9):
        pine(w, x, z, w.random.uniform(9, 14), "#3C7A5A", "#8CC48A")
    for x, z in w.spots(20, 6):
        rock(w, x, z, w.random.uniform(1.3, 2.6), "#8C95B0")
    flowers(w, 30, ("#FFE066", "#FFFFFF", "#9FD8FF"))
    back = sky(WIDTH, HEIGHT, ((0, "#16224A"), (.45, "#2E4A86"), (1, "#5F86C4")))
    clouds(back, "#0E1836", 70, .4, 235, 3)
    clouds(back, "#6E8CC8", 56, .46, 225, 5)
    clouds(back, "#C4D8FF", 30, .54, 225, 7)
    for x, y, tall, seed in ((172, -8, 96, 3), (470, -10, 80, 8), (236, 210, 76, 5), (500, 262, 70, 12)):
        bolt(back, x, y, tall, seed)
    picture = w.shot(back, vivid=1.2, exposure=.82, sun=(-.8, .45), sunlight="#FFF4DC", skylight="#8CB0FF", bright=2., soft=.72, lamps=40,
                     haze=("#A8C0F0", .08, 0))
    front = Image.new("RGBA", picture.size)
    clouds(front, "#F2F7FF", 24, .5, 235, 23, part=(.86, 1.6))
    picture.alpha_composite(front)
    boss(picture, w, light="#DCEBFF")
    return picture


def planet(picture, x, y, r, dark, light, ring=None):
    k = 3
    n = 2 * r * k
    yy, xx = np.mgrid[0:n, 0:n] / (n / 2) - 1
    far = np.sqrt(xx ** 2 + yy ** 2)
    bands = np.sin(yy * 9 + 1.6 * np.sin(xx * 3)) * .12
    shine = np.clip(.62 - .62 * xx - .5 * yy + bands, .06, 1)
    ball = np.dstack([rgb(dark) + (rgb(light) - rgb(dark)) * shine[..., None], 255 * np.clip((1 - far) * n / 4, 0, 1)])
    ball = Image.fromarray(np.clip(ball, 0, 255).astype(np.uint8), "RGBA").resize((2 * r, 2 * r), Image.LANCZOS)
    glow(picture, x, y, r * 1.7, light, 120)

    def half(upper):
        layer = Image.new("RGBA", (r * 5 * k, r * 5 * k))
        d = ImageDraw.Draw(layer)
        for grow, alpha in ((0, 235), (.16, 150), (.3, 210)):
            a, b = r * k * (1.45 + grow), r * k * (.42 + grow * .3)
            c = r * 2.5 * k
            d.arc((c - a, c - b, c + a, c + b), 180 if upper else 0, 360 if upper else 180, fill=(*(int(v) for v in rgb(ring)), alpha), width=max(2, int(r * k * .1)))
        return layer.rotate(18, Image.BICUBIC).resize((r * 5, r * 5), Image.LANCZOS)
    if ring:
        lay(picture, half(True), x - r * 2.5, y - r * 2.5)
    lay(picture, ball, x - r, y - r)
    if ring:
        lay(picture, half(False), x - r * 2.5, y - r * 2.5)


def astral():
    """Astralne Ruiny: broken halls of marble that drift between the stars."""
    w = Map(9, 33)
    st = style("#8B7CC8", "#DCD0FF", "#564A92", "#F2BC4A", "#FFF3C4", "spire", "#E8C4FF", ("#5A1AD0", "#FFD8FF"), "#C86BFF", "#6A5AB0", "#B8A6F4", "#7466B4",
               ghost="#9FFFF0", slate="#6A4ABF", fire="#E07BFF", square=True, shine=24)
    level = np.full((N, N), float(GROUND))
    tiles = ((w.x // 7 + w.z // 7) % 2).astype(np.float32)
    top = mixed("#5E509C", "#7E6EC0", np.clip(tiles * .6 + .45 * w.noise(5, 3), 0, 1))
    seam = (w.x % 7 == 0) | (w.z % 7 == 0)
    top[seam] = rgb("#463A7C")
    level -= (w.noise(9, 4) > .72) * (w.road > 8) * (w.near > 20)
    w.land(level, top, mixed("#3E3470", "#5C4E98", w.noise(6, 7)), 1, .06)
    n = w.nodes
    inside = floating(w, [(n[0][0] - 4, n[0][1] - 14, 27), (n[1][0] + 2, n[1][1] - 16, 26), (n[2][0], n[2][1] - 8, 31), (n[3][0] + 6, n[3][1] - 16, 26),
                          (n[4][0] + 10, n[4][1] - 24, 34), (n[4][0] + 34, n[4][1] - 70, 32), (86, 96, 15), (204, 316, 12), (450, 330, 13), (620, 40, 11)],
                      level, 7., .8)
    planks(w, inside, ("#D8B4FF", "#A97CF0"), None, 90, 5)
    solid = inside > 1.5
    road = w.road.copy()
    w.road = np.where(solid, road, 99)
    w.lay_road("#DCCCF8", "#B8A6E4", "#F2BC4A", "#C4B4EE", "#FFE39A")
    w.road = road
    rune = (np.abs(w.near - 19) < .7) & solid & (w.road > 6)
    w.paint_ground(rune, "#C98BFF", 235)
    places(w, st)
    # A ring of stars on its own island, and rocks that drift.
    x, z, y = w.base(86, 92)
    w.tube(x, z, y, y + 2, 8, "#B8A6F4", square=True)
    for k in range(40):
        a = k * math.pi / 20
        w.ball(x + 9 * math.cos(a), y + 13 + 9 * math.sin(a), z, 1.5, "#F2BC4A", 60)
    for k in range(26):
        a, far = k * 2.4, 7.4 * math.sqrt(k / 26)
        w.box(x + far * math.cos(a), y + 13 + far * math.sin(a), z, 2, 2, 1, "#E8C4FF" if k % 3 else "#9FFFF0", 235)
    w.block(16, 10, 156, 130)
    for x, z in w.spots(22, 9):
        column(w, x, z, w.random.uniform(4, 15), "#A596E0", "#E4DAFF", w.random.random() < .55)
    for x, z in w.spots(14, 8):
        cluster(w, x, z, w.random.uniform(7, 13), "#E0A03A", "#FFF0BC", 40)
    for px, py, r, up in ((190, 214, 4, 6), (214, 226, 2.4, 14), (424, 206, 3.6, 8), (440, 190, 2, 16), (30, 160, 4, 4), (18, 330, 5, 0), (330, 24, 4, 2), (352, 38, 2.4, 8),
                          (560, 330, 4, 0), (480, 26, 3, 6), (128, 330, 3, 2), (386, 330, 3, 2)):
        x, z = w.spot(px, py, GROUND - 8 + up)
        w.ball(x, GROUND - 8 + up, z, r, "#6E60A8", ry=r * .8, wild=.6, rough=.16)
    back = sky(WIDTH, HEIGHT, ((0, "#0A0620"), (.5, "#1E1248"), (1, "#0E0A2C")), 330, 8)
    clouds(back, "#5A2AB8", 70, .42, 200, 3)
    clouds(back, "#C24AD8", 46, .54, 150, 13)
    clouds(back, "#3A7AE8", 52, .56, 140, 21)
    planet(back, 180, 40, 21, "#5A2A6E", "#FFB48C")
    planet(back, 474, 306, 30, "#1E2A6E", "#7FC8FF", "#E8D4FF")
    planet(back, 628, 336, 14, "#5A1E3E", "#FF8CA8")
    picture = w.shot(back, vivid=1.2, exposure=.88, sun=(-.75, .45), sunlight="#F6E8FF", skylight="#8C78FF", bright=1.75, soft=.74, lamps=48,
                     haze=("#5A2AA8", .08, 0), bloom=.6)
    flakes(picture, 70, "#FFE9FF", 6, (2, 2, 3))
    boss(picture, w, light="#E8C4FF")
    return picture


MAPS = (valley, dunes, ice, reef, mushrooms, magma, grove, caves, storm, astral)


def scene(region, lord=True):
    """The land; ``lord``: whether its boss stands before his citadel."""
    Map.lord = lord
    picture = MAPS[region]()
    assert picture.getchannel("A").getextrema() == (255, 255), "the world would show through the map"
    return picture


if __name__ == "__main__":
    folder = sys.argv[1]
    os.makedirs(folder, exist_ok=True)
    wanted = [int(v) for v in sys.argv[2:]] or range(len(MAPS))
    for region, picture in zip(wanted, cores.each(scene, wanted)):
        picture.save(os.path.join(folder, f"map{region}.png"))
