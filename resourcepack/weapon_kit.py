"""Pixel-art weapon builder for the Legends combat system.

A weapon is drawn as a small front-view picture (x to the right, y up) out of named materials.
Every material has a colour ramp, a thickness and may glow. The picture is shaded like pixel art
(light from the upper left), pushed out into 3D with thicker middles and thinner edges, and saved
as a Minecraft item model whose texture is the picture itself. Extra boxes add parts that stick
out towards the viewer (gems, rings, guards).

Facing: after the in-hand rotation the +x side of the picture points away from the player, so
cutting edges, bow backs and hooks belong on the right side of the drawing.
"""

import math

from PIL import Image, ImageDraw, ImageFilter

W, H = 32, 48  # drawing area
TEX = 64  # texture frame size (the drawing sits in the top-left corner, swatches on the right)
FRAMES = 8  # shimmer frames of glowing parts


def rgb(value):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4))


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def ramp(base, dark=None, light=None):
    """Four shades (dark, middle, light, shine) from one colour."""
    base = rgb(base) if isinstance(base, str) else base
    dark = rgb(dark) if isinstance(dark, str) else dark or lerp(base, (12, 8, 30), .45)
    light = rgb(light) if isinstance(light, str) else light or lerp(base, (255, 255, 255), .38)
    return [dark, base, light, lerp(light, (255, 255, 255), .6)]


class Mat:
    def __init__(self, color, depth=1.0, glow=False, mode="bevel", dark=None, light=None):
        self.ramp = ramp(color, dark, light)
        self.depth = depth  # half thickness in model units at the middle of the part
        self.glow = glow
        self.mode = mode  # bevel | flat | core


class Sprite:
    def __init__(self, mats, grip=6, grip_x=16):
        self.mats = mats
        self.px = {}  # (x, y) -> material name
        self.shade = {}  # (x, y) -> forced ramp index
        self.extras = []  # (x0, y0, x1, y1, z half depth, material, shade index)
        self.grip = grip  # drawing row held in the fist
        self.grip_x = grip_x  # drawing column of the middle of the handle

    # --- drawing -------------------------------------------------------------------------
    def dot(self, x, y, mat, shade=None):
        x, y = int(math.floor(x)), int(math.floor(y))
        if not (0 <= x < W and 0 <= y < H):
            return
        if mat is None:
            self.px.pop((x, y), None)
            self.shade.pop((x, y), None)
            return
        self.px[(x, y)] = mat
        if shade is None:
            self.shade.pop((x, y), None)
        else:
            self.shade[(x, y)] = shade

    def rect(self, x0, y0, x1, y1, mat, shade=None):
        for x in range(int(x0), int(x1)):
            for y in range(int(y0), int(y1)):
                self.dot(x, y, mat, shade)

    def line(self, a, b, mat, width=1, shade=None):
        steps = int(max(abs(b[0] - a[0]), abs(b[1] - a[1])) * 2) + 1
        for i in range(steps + 1):
            t = i / steps
            x, y = a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t
            for dx in range(width):
                for dy in range(width):
                    self.dot(x + dx - (width - 1) / 2, y + dy - (width - 1) / 2, mat, shade)

    def path(self, points, mat, width=1, shade=None):
        for a, b in zip(points, points[1:]):
            self.line(a, b, mat, width, shade)

    def disc(self, cx, cy, r, mat, shade=None):
        for x in range(int(cx - r - 1), int(cx + r + 2)):
            for y in range(int(cy - r - 1), int(cy + r + 2)):
                if (x + .5 - cx) ** 2 + (y + .5 - cy) ** 2 <= r * r:
                    self.dot(x, y, mat, shade)

    def ring(self, cx, cy, r, mat, thick=1.0, start=0, end=360, shade=None):
        for x in range(int(cx - r - 2), int(cx + r + 3)):
            for y in range(int(cy - r - 2), int(cy + r + 3)):
                dx, dy = x + .5 - cx, y + .5 - cy
                d = math.hypot(dx, dy)
                if r - thick <= d <= r:
                    a = math.degrees(math.atan2(dy, dx)) % 360
                    if start <= end and start <= a <= end or start > end and (a >= start or a <= end):
                        self.dot(x, y, mat, shade)

    def poly(self, points, mat, shade=None):
        for x in range(W):
            for y in range(H):
                px, py = x + .5, y + .5
                inside = False
                for (x1, y1), (x2, y2) in zip(points, points[1:] + points[:1]):
                    if (y1 > py) != (y2 > py) and px < (x2 - x1) * (py - y1) / (y2 - y1) + x1:
                        inside = not inside
                if inside:
                    self.dot(x, y, mat, shade)

    def rows(self, x, y, text, key):
        """Stamps ASCII art; `key` maps a character to a material or (material, shade)."""
        lines = [line for line in text.strip("\n").split("\n")]
        for j, line in enumerate(lines):
            for i, ch in enumerate(line):
                if ch in key:
                    entry = key[ch]
                    mat, shade = entry if isinstance(entry, tuple) else (entry, None)
                    self.dot(x + i, y + len(lines) - 1 - j, mat, shade)

    def mirror(self, axis=16):
        """Copies the left half onto the right half around column `axis`."""
        for (x, y), mat in list(self.px.items()):
            if x < axis:
                mx = 2 * axis - 1 - x
                self.px[(mx, y)] = mat
                if (x, y) in self.shade:
                    self.shade[(mx, y)] = self.shade[(x, y)]

    def box(self, x0, y0, x1, y1, z, mat, shade=1):
        """A part that sticks out: a box around the middle plane, `z` units to each side."""
        self.extras.append((x0, y0, x1, y1, z, mat, shade))

    # --- shading and depth ---------------------------------------------------------------
    def tone(self, x, y):
        name = self.px[(x, y)]
        mat = self.mats[name]
        if (x, y) in self.shade:
            return self.shade[(x, y)]
        if mat.mode == "flat":
            return 1
        same = lambda dx, dy: self.px.get((x + dx, y + dy)) == name
        if mat.mode == "core":  # bright heart, coloured rim
            return 2 if all(same(dx, dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))) else 1
        lit = not same(-1, 0) or not same(0, 1)
        dim = not same(1, 0) or not same(0, -1)
        return 2 if lit and not dim else 0 if dim and not lit else 1

    def color(self, x, y, frame=0):
        mat = self.mats[self.px[(x, y)]]
        c = mat.ramp[self.tone(x, y)]
        if mat.glow:
            wave = .5 + .5 * math.sin(2 * math.pi * (frame / FRAMES - y / 14.0) + x * .7)
            c = lerp(c, (255, 255, 255), .08 + .30 * wave)
        return c

    def half(self, x, y):
        """Half thickness of a pixel: thin at the outline, full in the middle of its part."""
        name = self.px[(x, y)]
        deep = self.mats[name].depth
        edge = any((x + dx, y + dy) not in self.px for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        value = deep - .5 if edge and deep > .5 else deep
        return max(.5, round(value * 2) / 2)

    # --- outputs -------------------------------------------------------------------------
    def swatches(self):
        found = []
        for *_, mat, shade in self.extras:
            if (mat, shade) not in found:
                found.append((mat, shade))
        return found

    def texture(self):
        sheet = Image.new("RGBA", (TEX, TEX * FRAMES), (0, 0, 0, 0))
        swatches = self.swatches()
        for frame in range(FRAMES):
            top = frame * TEX
            for (x, y) in self.px:
                sheet.putpixel((x, top + H - 1 - y), self.color(x, y, frame) + (255,))
            for i, (mat, shade) in enumerate(swatches):
                m = self.mats[mat]
                c = m.ramp[shade]
                if m.glow:
                    c = lerp(c, (255, 255, 255), .1 + .3 * (.5 + .5 * math.sin(2 * math.pi * frame / FRAMES + i)))
                sx, sy = W + 2 + (i % 7) * 4, 2 + (i // 7) * 4
                for dx in range(3):
                    for dy in range(3):
                        sheet.putpixel((sx + dx, top + sy + dy), c + (255,))
        return sheet

    def animated(self):
        return any(self.mats[m].glow for m in self.px.values()) or any(self.mats[e[5]].glow for e in self.extras)

    def elements(self):
        """Greedy boxes of equal thickness; faces show the drawing, sides its border pixels."""
        u = 16 / TEX
        cells = {p: (self.half(*p), self.mats[self.px[p]].glow) for p in self.px}
        done, parts = set(), []
        for y in range(H):
            for x in range(W):
                if (x, y) not in cells or (x, y) in done:
                    continue
                key = cells[(x, y)]
                x1 = x
                while (x1 + 1, y) in cells and cells[(x1 + 1, y)] == key and (x1 + 1, y) not in done:
                    x1 += 1
                y1 = y
                while all(cells.get((i, y1 + 1)) == key and (i, y1 + 1) not in done for i in range(x, x1 + 1)):
                    y1 += 1
                for i in range(x, x1 + 1):
                    for j in range(y, y1 + 1):
                        done.add((i, j))
                half, glow = key
                xa, xb, ya, yb = x, x1 + 1, y, y1 + 1
                v0, v1 = (H - yb) * u, (H - ya) * u
                faces = {
                    "south": {"uv": [xa * u, v0, xb * u, v1], "texture": "#t"},
                    "north": {"uv": [xb * u, v0, xa * u, v1], "texture": "#t"},
                }
                covered = lambda px, py: (px, py) in cells and cells[(px, py)][0] >= half
                if not all(covered(xb, j) for j in range(ya, yb)):
                    faces["east"] = {"uv": [(xb - 1) * u, v0, xb * u, v1], "texture": "#t"}
                if not all(covered(xa - 1, j) for j in range(ya, yb)):
                    faces["west"] = {"uv": [xa * u, v0, (xa + 1) * u, v1], "texture": "#t"}
                if not all(covered(i, yb) for i in range(xa, xb)):
                    faces["up"] = {"uv": [xa * u, v0, xb * u, v0 + u], "texture": "#t"}
                if not all(covered(i, ya - 1) for i in range(xa, xb)):
                    faces["down"] = {"uv": [xa * u, v1 - u, xb * u, v1], "texture": "#t"}
                part = {
                    "from": [8 + xa - W / 2, ya + self.base(), 8 - half],
                    "to": [8 + xb - W / 2, yb + self.base(), 8 + half],
                    "faces": faces,
                }
                if glow:
                    part["light_emission"] = 15
                    part["shade"] = False
                parts.append(part)
        swatches = self.swatches()
        for x0, y0, x1, y1, z, mat, shade in self.extras:
            i = swatches.index((mat, shade))
            sx, sy = W + 2 + (i % 7) * 4, 2 + (i // 7) * 4
            uv = [(sx + .5) * u, (sy + .5) * u, (sx + 2.5) * u, (sy + 2.5) * u]
            part = {
                "from": [8 + x0 - W / 2, y0 + self.base(), 8 - z],
                "to": [8 + x1 - W / 2, y1 + self.base(), 8 + z],
                "faces": {side: {"uv": uv, "texture": "#t"}
                          for side in ("north", "south", "east", "west", "up", "down")},
            }
            if self.mats[mat].glow:
                part["light_emission"] = 15
                part["shade"] = False
            parts.append(part)
        for part in parts:
            for axis in range(3):
                assert -16 <= part["from"][axis] and part["to"][axis] <= 32, part
        return parts

    def lift(self):
        """Model coordinates end at 32, so tall weapons sit lower; `display` moves them back up."""
        top = max(max(p[1] for p in self.px) + 1, max((e[3] for e in self.extras), default=0))
        bottom = min(min(p[1] for p in self.px), min((e[1] for e in self.extras), default=H))
        wanted = 2 - self.grip
        return max(-16 - bottom, min(wanted, 32 - top)) - wanted

    def base(self):
        return 2 - self.grip + self.lift()

    def bounds(self):
        xs = [p[0] for p in self.px]
        ys = [p[1] for p in self.px]
        return min(xs), min(ys), max(xs) + 1, max(ys) + 1

    # --- preview renderer ----------------------------------------------------------------
    def cuboids(self):
        out = []
        for (x, y) in self.px:
            h = self.half(x, y)
            out.append((x, y, -h, x + 1, y + 1, h, self.color(x, y), self.mats[self.px[(x, y)]].glow))
        for x0, y0, x1, y1, z, mat, shade in self.extras:
            out.append((x0, y0, -z, x1, y1, z, self.mats[mat].ramp[shade], self.mats[mat].glow))
        return out

    def render(self, size=512, yaw=32, pitch=12, roll=-38, margin=.1, background=None):
        """A lit 3D picture of the weapon, turned like in a shop window."""
        ya, pa, ra = (math.radians(v) for v in (yaw, pitch, roll))

        def turn(p):
            x, y, z = p
            x, z = x * math.cos(ya) + z * math.sin(ya), -x * math.sin(ya) + z * math.cos(ya)
            y, z = y * math.cos(pa) - z * math.sin(pa), y * math.sin(pa) + z * math.cos(pa)
            x, y = x * math.cos(ra) - y * math.sin(ra), x * math.sin(ra) + y * math.cos(ra)
            return x, y, z

        normals = {"s": (0, 0, 1), "n": (0, 0, -1), "e": (1, 0, 0), "w": (-1, 0, 0), "u": (0, 1, 0), "d": (0, -1, 0)}
        light = (-.45, .6, .66)
        quads = []
        for x0, y0, z0, x1, y1, z1, color, glow in self.cuboids():
            corners = {
                "s": [(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)],
                "n": [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)],
                "e": [(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)],
                "w": [(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)],
                "u": [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
                "d": [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)],
            }
            for side, pts in corners.items():
                n = turn(normals[side])
                if n[2] <= 0:
                    continue
                lit = max(0, sum(a * b for a, b in zip(n, light)))
                f = .8 + .25 * lit if glow else .55 + .6 * lit
                turned = [turn(p) for p in pts]
                quads.append((sum(p[2] for p in turned) / 4, [(p[0], p[1]) for p in turned],
                              tuple(min(255, round(c * f)) for c in color), glow))
        xs = [p[0] for q in quads for p in q[1]]
        ys = [p[1] for q in quads for p in q[1]]
        span = max(max(xs) - min(xs), max(ys) - min(ys))
        scale = size * (1 - 2 * margin) / span
        ox = size / 2 - scale * (max(xs) + min(xs)) / 2
        oy = size / 2 + scale * (max(ys) + min(ys)) / 2
        image = Image.new("RGBA", (size, size), background or (0, 0, 0, 0))
        glow_layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        d, g = ImageDraw.Draw(image), ImageDraw.Draw(glow_layer)
        for _, pts, color, glow in sorted(quads, key=lambda q: q[0]):
            screen = [(ox + x * scale, oy - y * scale) for x, y in pts]
            d.polygon(screen, fill=color + (255,))
            if glow:
                g.polygon(screen, fill=color + (255,))
        small = glow_layer.resize((size // 4, size // 4)).filter(ImageFilter.GaussianBlur(size / 90))
        halo = small.resize((size, size))
        out = Image.new("RGBA", (size, size), background or (0, 0, 0, 0))
        out.alpha_composite(halo)
        out.alpha_composite(image)
        return out
