"""A tiny isometric voxel renderer for menu pictures: little block scenes with light and shadow.

A scene is a dict {(x, y, z): colour}. x goes right-down, y goes left-down, z goes up. Every
cube shows a light top, a middle left side and a darker right side, with soft dark edges, so the
pictures look like small 3D Minecraft dioramas instead of flat drawings. Our own drawings.
"""

import math

from PIL import Image, ImageDraw, ImageFilter


def rgb(value):
    if isinstance(value, tuple):
        return value[:3]
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4))


def shade(color, factor):
    return tuple(max(0, min(255, round(c * factor))) for c in rgb(color)) + (255,)


def tint(color, other, t):
    a, b = rgb(color), rgb(other)
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


class Scene:
    def __init__(self):
        self.cubes = {}
        self.glow = set()

    def box(self, x, y, z, sx, sy, sz, color, glow=False, jitter=0, seed=0):
        """Fills a box; jitter varies the colour a little per cube like a Minecraft texture."""
        for i in range(sx):
            for j in range(sy):
                for k in range(sz):
                    c = rgb(color)
                    if jitter:
                        n = math.sin((x + i) * 12.9898 + (y + j) * 78.233 + (z + k) * 37.719 + seed) * 43758.5453
                        f = 1 + ((n - math.floor(n)) - 0.5) * jitter
                        c = tuple(max(0, min(255, round(v * f))) for v in c)
                    self.cubes[(x + i, y + j, z + k)] = c
                    if glow:
                        self.glow.add((x + i, y + j, z + k))

    def remove(self, x, y, z):
        self.cubes.pop((x, y, z), None)

    def render(self, unit, light=1.0):
        """Draws the scene; returns the picture (cropped to the cubes) and a mask of glowing cubes."""
        a = unit
        pts = []
        for (x, y, z) in self.cubes:
            sx, sy = (x - y) * a, (x + y) * a / 2 - z * a
            pts.append((sx, sy))
        minx = min(p[0] for p in pts) - a - 2
        maxx = max(p[0] for p in pts) + a + 2
        miny = min(p[1] for p in pts) - a - 2
        maxy = max(p[1] for p in pts) + a + 2
        w, h = int(maxx - minx) + 1, int(maxy - miny) + 1
        image = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        d = ImageDraw.Draw(image)
        g = ImageDraw.Draw(glow)
        edge = max(1, a // 10)
        order = sorted(self.cubes, key=lambda p: (p[0] + p[1], p[2], p[0]))
        for (x, y, z) in order:
            color = self.cubes[(x, y, z)]
            cx, cy = (x - y) * a - minx, (x + y) * a / 2 - z * a - miny
            top = [(cx, cy - a / 2), (cx + a, cy), (cx, cy + a / 2), (cx - a, cy)]
            left = [(cx - a, cy), (cx, cy + a / 2), (cx, cy + a * 1.5), (cx - a, cy + a)]
            right = [(cx, cy + a / 2), (cx + a, cy), (cx + a, cy + a), (cx, cy + a * 1.5)]
            # Cubes on top / beside throw a little shadow (simple ambient occlusion).
            above = (x, y, z + 1) in self.cubes
            occl = 0.82 if ((x - 1, y, z + 1) in self.cubes or (x, y - 1, z + 1) in self.cubes) else 1.0
            faces = []
            if not above:
                faces.append((top, shade(color, 1.08 * light * occl)))
            if (x, y + 1, z) not in self.cubes:
                faces.append((left, shade(color, 0.80 * light)))
            if (x + 1, y, z) not in self.cubes:
                faces.append((right, shade(color, 0.62 * light)))
            for poly, fill in faces:
                d.polygon(poly, fill=fill)
                d.line(poly + [poly[0]], fill=shade(fill, 0.78), width=edge)
                if (x, y, z) in self.glow:
                    g.polygon(poly, fill=fill)
        return image, glow


def bloom(image, glow, radius, strength=1.0):
    """Adds a soft light around glowing parts."""
    blurred = glow.filter(ImageFilter.GaussianBlur(radius))
    if strength != 1.0:
        alpha = blurred.getchannel("A").point(lambda v: min(255, int(v * strength)))
        blurred.putalpha(alpha)
    out = image.copy()
    out.alpha_composite(blurred)
    return out


def soft_shadow(size, box, opacity=110, blur=10):
    layer = Image.new("RGBA", size, (0, 0, 0, 0))
    ImageDraw.Draw(layer).ellipse(box, fill=(0, 0, 0, opacity))
    return layer.filter(ImageFilter.GaussianBlur(blur))


def rays(size, center, color, count=12, opacity=60, spread=0.12):
    """Light rays from a point (behind treasures and prizes)."""
    w, h = size
    layer = Image.new("RGBA", size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    r = math.hypot(w, h)
    c = rgb(color)
    for i in range(count):
        ang = i * 2 * math.pi / count
        p1 = (center[0] + r * math.cos(ang - spread), center[1] + r * math.sin(ang - spread))
        p2 = (center[0] + r * math.cos(ang + spread), center[1] + r * math.sin(ang + spread))
        d.polygon([center, p1, p2], fill=c + (opacity,))
    return layer.filter(ImageFilter.GaussianBlur(3))


def vignette(image, strength=120):
    w, h = image.size
    mask = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(mask)
    steps = 30
    for i in range(steps):
        t = i / steps
        d.rectangle((t * w * 0.18, t * h * 0.18, w - t * w * 0.18, h - t * h * 0.18), fill=int(strength * (1 - t)))
    mask = mask.filter(ImageFilter.GaussianBlur(min(w, h) // 12))
    dark = Image.new("RGBA", (w, h), (0, 0, 0, 255))
    dark.putalpha(mask)
    out = image.copy()
    out.alpha_composite(dark)
    return out


# ---- figures ----------------------------------------------------------------------------------

def person(scene, x, y, z, shirt, pants, skin="#e8b98f", hair="#5a3a22", arm_up=False):
    """A blocky player, 2 wide, 8 tall, facing the viewer's left-down."""
    scene.box(x, y, z, 2, 1, 3, pants)  # legs
    scene.box(x, y, z + 3, 2, 1, 3, shirt)  # body
    scene.box(x - 1, y, z + (4 if arm_up else 3), 1, 1, 3, skin)  # arms
    scene.box(x + 2, y, z + 3, 1, 1, 3, skin)
    scene.box(x, y, z + 6, 2, 2, 2, skin)  # head
    scene.box(x, y, z + 7, 2, 2, 1, hair)
    scene.cubes[(x, y + 1, z + 6)] = rgb("#2a2a30")  # eyes look to the left-down side
