"""Pictures of the game menu (compass): small 3D block scenes with light, shadow and glow. Drawn with voxels.py.

The functions take `kit`, the generator module, for its shared helpers (gradient, finish_tile,
font, K and the tile sizes), so this file does not import generator.py back.
"""

import random

from PIL import Image, ImageDraw, ImageFilter

import game_names
from voxels import Scene, rgb, soft_shadow, vignette

SKIN, HAIR, JEANS = "#e8b98f", "#5a3a22", "#2a3a6a"


# ---- helpers --------------------------------------------------------------------------------

def place(kit, image, scene, bottom, cx=None, fit=(0.9, 0.7), glow_r=0, shadow=True):
    """Renders the scene and puts it in the picture, as big as fits, standing on `bottom`."""
    K = kit.K
    pic, glow = scene.render(K * 3)
    W, H = image.size
    f = min(W * fit[0] / pic.width, H * fit[1] / pic.height)
    size = (max(1, int(pic.width * f)), max(1, int(pic.height * f)))
    pic = pic.resize(size, Image.LANCZOS)
    glow = glow.resize(size, Image.LANCZOS)
    cx = W / 2 if cx is None else cx
    x, y = int(cx - pic.width / 2), int(bottom - pic.height)
    if shadow:
        image.alpha_composite(soft_shadow(image.size, (x + pic.width * 0.08, bottom - pic.height * 0.22,
                                                       x + pic.width * 0.92, bottom + pic.height * 0.02), 130, K * 2))
    if glow_r:
        layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
        layer.alpha_composite(glow, (x, y))
        blurred = layer.filter(ImageFilter.GaussianBlur(glow_r))
        image.alpha_composite(blurred)
        image.alpha_composite(blurred)
    image.alpha_composite(pic, (x, y))
    return x, y, pic.width, pic.height


def stars(kit, image, n, seed, color=(255, 255, 255), top=0.6):
    K = kit.K
    d = ImageDraw.Draw(image)
    r = random.Random(seed)
    W, H = image.size
    for _ in range(n):
        x, y, s = r.random() * W, r.random() * H * top, r.random() * K * 0.25 + K * 0.12
        d.ellipse((x - s, y - s, x + s, y + s), fill=color + (r.randint(90, 220),))


def orb(kit, image, box, color, blur=3):
    """A glowing disc: sun, moon or magic light."""
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    ImageDraw.Draw(layer).ellipse(box, fill=rgb(color) + (255,))
    image.alpha_composite(layer.filter(ImageFilter.GaussianBlur(kit.K * blur)))
    image.alpha_composite(layer)


def glow_shape(kit, image, draw, blur=2.5):
    """Draws with `draw(ImageDraw)` on a layer and adds it with a soft glow."""
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    draw(ImageDraw.Draw(layer))
    image.alpha_composite(layer.filter(ImageFilter.GaussianBlur(kit.K * blur)))
    image.alpha_composite(layer.filter(ImageFilter.GaussianBlur(kit.K * 0.4)))
    image.alpha_composite(layer)


def person(s, x, y, z, shirt, pants=JEANS, skin=SKIN, hair=HAIR, arm=None):
    """A blocky player 2 wide and 9 tall, front to the viewer's left. arm: None, 'up' or 'front'."""
    s.box(x, y, z, 1, 1, 3, pants)
    s.box(x + 1, y, z, 1, 1, 3, pants)
    s.box(x, y, z + 3, 2, 1, 3, shirt)
    s.box(x + 2, y, z + 3, 1, 1, 3, skin)
    if arm == "up":
        s.box(x - 1, y, z + 6, 1, 1, 3, skin)
    elif arm == "front":
        s.box(x - 1, y, z + 5, 1, 1, 1, skin)
        s.box(x - 1, y + 1, z + 5, 1, 2, 1, skin)
    else:
        s.box(x - 1, y, z + 3, 1, 1, 3, skin)
    s.box(x, y, z + 6, 2, 2, 2, skin)
    s.box(x, y, z + 8, 2, 2, 1, hair)
    s.box(x + 1, y, z + 7, 1, 1, 1, hair)


def island(s, w, d, top, x=0, y=0, dirt="#6a4428"):
    """A floating island: a top layer, dirt below and a smaller bottom."""
    s.box(x, y, -1, w, d, 1, dirt, jitter=0.15, seed=1)
    s.box(x, y, 0, w, d, 1, top, jitter=0.18, seed=2)
    s.box(x + 1, y + 1, -2, w - 2, d - 2, 1, dirt, jitter=0.15, seed=3)
    if w > 5 and d > 5:
        s.box(x + 2, y + 2, -3, w - 4, d - 4, 1, "#4a3020")


def tree(s, x, y, z, leaves="#2f8f3a", height=4):
    s.box(x + 1, y + 1, z, 1, 1, height, "#6b4a2b")
    s.box(x, y, z + height - 1, 3, 3, 3, leaves, jitter=0.25, seed=x * 7 + y)
    s.remove(x, y, z + height + 1)
    s.remove(x + 2, y + 2, z + height + 1)


def menu_canvas(kit, top, bottom):
    return kit.gradient((kit.TILE_W * kit.K, kit.TILE_H * kit.K), top, bottom)


def badge(kit, image, text):
    K = kit.K
    d = ImageDraw.Draw(image)
    f = kit.font(int(K * 3.4))
    tw = f.getlength(text)
    d.rounded_rectangle((K * 3, K * 3, K * 6 + tw, K * 8.2), radius=K * 2, fill=(220, 40, 60, 255),
                        outline=(255, 255, 255, 255), width=K // 2)
    d.text((K * 4.5, K * 3.7), text, font=f, fill=(255, 255, 255, 255))


# ---- the game menu --------------------------------------------------------------------------


def ball(kit, im, bx, by, r):
    K = kit.K
    W, H = im.size
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.ellipse((bx - r, by - r, bx + r, by + r), fill=(250, 250, 245, 255))
    d.pieslice((bx - r, by - r, bx + r, by + r), 200, 290, fill=(47, 111, 224, 255))
    d.pieslice((bx - r, by - r, bx + r, by + r), 20, 110, fill=(255, 204, 31, 255))
    d.ellipse((bx - r, by - r, bx + r, by + r), outline=(28, 44, 85, 255), width=K // 2)
    shine = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(shine).ellipse((bx - r * 0.7, by - r * 0.8, bx - r * 0.1, by - r * 0.3), fill=(255, 255, 255, 170))
    layer.alpha_composite(shine.filter(ImageFilter.GaussianBlur(K)))
    im.alpha_composite(layer)


