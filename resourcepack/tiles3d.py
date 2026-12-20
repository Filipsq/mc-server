"""Pictures of the game menu (compass) and the mcoin shop: small 3D block scenes with light,
shadow and glow, each showing what the player really gets. Drawn with voxels.py.

The functions take `kit`, the generator module, for its shared helpers (gradient, finish_tile,
font, K and the tile sizes), so this file does not import generator.py back.
"""

import math
import random

from PIL import Image, ImageDraw, ImageFilter

from voxels import Scene, rays, rgb, soft_shadow, vignette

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


def sparkles(kit, image, n, seed, box, colors, size=(0.5, 1.2), keep_out=None):
    K = kit.K
    d = ImageDraw.Draw(image)
    r = random.Random(seed)
    for _ in range(n):
        x, y = r.uniform(box[0], box[2]), r.uniform(box[1], box[3])
        if keep_out and keep_out[0] < x < keep_out[2] and keep_out[1] < y < keep_out[3]:
            continue
        z = r.uniform(size[0] * K, size[1] * K)
        d.rectangle((x - z, y - z, x + z, y + z), fill=rgb(r.choice(colors)) + (230,))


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


def shop_canvas(kit, top, bottom):
    big = kit.SHOP_TILE * kit.K
    return kit.gradient((big, big), top, bottom)


def badge(kit, image, text):
    K = kit.K
    d = ImageDraw.Draw(image)
    f = kit.font(int(K * 3.4))
    tw = f.getlength(text)
    d.rounded_rectangle((K * 3, K * 3, K * 6 + tw, K * 8.2), radius=K * 2, fill=(220, 40, 60, 255),
                        outline=(255, 255, 255, 255), width=K // 2)
    d.text((K * 4.5, K * 3.7), text, font=f, fill=(255, 255, 255, 255))


# ---- the game menu --------------------------------------------------------------------------

def tile_lowy(kit):
    im = menu_canvas(kit, "#2b1d5c", "#e0785a")
    W, H = im.size
    stars(kit, im, 40, 3)
    orb(kit, im, (W * 0.72, H * 0.08, W * 0.86, H * 0.08 + W * 0.14), "#ffecaa")
    s = Scene()
    island(s, 14, 9, "#5fbf3c")
    tree(s, 0, 0, 1, height=4)
    # The hunter with a bow, aiming at the golden animal.
    s.box(4, 6, 1, 1, 1, 3, JEANS)
    s.box(5, 6, 1, 1, 1, 3, JEANS)
    s.box(4, 6, 4, 2, 1, 3, "#3f7a3a")
    s.box(4, 6, 7, 2, 2, 2, SKIN)
    s.box(4, 6, 9, 2, 2, 1, HAIR)
    s.box(6, 6, 5, 2, 1, 1, SKIN)
    s.box(8, 6, 4, 1, 1, 4, "#8a5a2a")
    gold, light = "#ffc83a", "#fff2b0"
    for lx, ly in ((10, 3), (12, 3), (10, 5), (12, 5)):
        s.box(lx, ly, 1, 1, 1, 3, gold, glow=True)
    s.box(10, 3, 4, 3, 3, 2, gold, glow=True)
    s.box(10, 4, 6, 1, 1, 2, gold, glow=True)
    s.box(9, 4, 7, 1, 2, 2, gold, glow=True)
    s.box(9, 4, 9, 1, 1, 2, light, glow=True)
    s.box(9, 5, 9, 1, 1, 2, light, glow=True)
    s.box(9, 3, 10, 1, 1, 1, light, glow=True)
    s.box(9, 6, 10, 1, 1, 1, light, glow=True)
    place(kit, im, s, H * 0.80, cx=W * 0.52, fit=(0.95, 0.78), glow_r=kit.K * 3)
    d = ImageDraw.Draw(im)
    K = kit.K
    for i in range(12):
        t = i / 11
        x, y = W * (0.40 + 0.12 * t), H * (0.40 + 0.03 * t)
        d.ellipse((x - K * 0.8 * t, y - K * 0.8 * t, x + K * 0.8 * t, y + K * 0.8 * t),
                  fill=(255, 200 - int(100 * t), 80, int(60 + 150 * t)))
    im = vignette(im, 90)
    badge(kit, im, "1 na 1000!")
    return kit.finish_tile(im, "ŁOWCY OKAZÓW", (255, 214, 64, 255))


def tile_smecz(kit):
    im = menu_canvas(kit, "#5fc8ff", "#ffd27a")
    W, H = im.size
    K = kit.K
    orb(kit, im, (W * 0.08, H * 0.06, W * 0.2, H * 0.06 + W * 0.12), "#fffac8")
    s = Scene()
    s.box(0, 0, -1, 16, 9, 1, "#c9a868", jitter=0.1)
    s.box(0, 0, 0, 16, 9, 1, "#e8cf8a", jitter=0.12)
    for y in range(9):
        s.box(8, y, 1, 1, 1, 1, "#f4f4f0" if y % 2 == 0 else "#d8d8d8")
        s.box(8, y, 3, 1, 1, 1, "#f4f4f0")
    for y in range(1, 8, 2):
        s.box(8, y, 2, 1, 1, 1, "#ffffff")
    s.box(8, 0, 1, 1, 1, 4, "#e04040")
    s.box(8, 8, 1, 1, 1, 4, "#e04040")
    person(s, 4, 5, 1, "#e04040", arm="up")
    person(s, 12, 3, 1, "#3a7ad8", hair="#2a1a10")
    place(kit, im, s, H * 0.82, fit=(0.95, 0.8))
    bx, by, r = W * 0.62, H * 0.16, K * 4.2
    for i in range(3):
        ImageDraw.Draw(im).line((bx - r * 2.8, by - r * 0.6 + i * r * 0.6, bx - r * 1.3, by - r * 0.6 + i * r * 0.6),
                                fill=(255, 255, 255, 200), width=K // 2)
    ball(kit, im, bx, by, r)
    im = vignette(im, 70)
    return kit.finish_tile(im, "Smecz!")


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


def tile_spleef(kit):
    im = menu_canvas(kit, "#4fb0f0", "#d8f0ff")
    W, H = im.size
    K = kit.K
    s = Scene()
    s.box(0, 0, -1, 13, 9, 1, "#9ab0c8", jitter=0.08)
    s.box(0, 0, 0, 13, 9, 1, "#f4f8ff", jitter=0.06)
    for hx, hy in ((3, 2), (4, 2), (8, 6), (9, 5), (9, 6), (2, 7), (11, 1)):
        s.remove(hx, hy, 0)
        s.remove(hx, hy, -1)
    person(s, 5, 5, 1, "#e07a2a", arm="up")
    s.box(4, 5, 9, 1, 1, 3, "#8a5a2a")  # shovel handle
    s.box(4, 5, 12, 1, 1, 1, "#c8d0d8")  # shovel
    person(s, 10, 2, 1, "#5fbf3c", hair="#d8b060")
    place(kit, im, s, H * 0.80, fit=(0.9, 0.78))
    r = random.Random(5)
    d = ImageDraw.Draw(im)
    for _ in range(40):
        x, y, z = r.random() * W, r.random() * H * 0.75, r.uniform(K * 0.3, K * 0.7)
        d.ellipse((x - z, y - z, x + z, y + z), fill=(255, 255, 255, r.randint(140, 230)))
    im = vignette(im, 60)
    return kit.finish_tile(im, "Spleef")


def tile_tntrun(kit):
    im = menu_canvas(kit, "#ff7a50", "#ffd8a8")
    W, H = im.size
    K = kit.K
    s = Scene()
    s.box(0, 0, 0, 15, 6, 1, "#e8d088", jitter=0.12)
    s.box(0, 0, -1, 15, 6, 1, "#9a9a9a", jitter=0.2)
    for hx, hy in ((2, 2), (3, 2), (3, 3), (6, 1), (6, 2), (10, 3), (11, 3), (11, 4), (13, 1)):
        s.remove(hx, hy, 0)
        s.remove(hx, hy, -1)
    s.box(3, 3, -3, 1, 1, 1, "#e8d088")  # a falling block
    # TNT: red with a white band.
    s.box(12, 1, 1, 2, 2, 2, "#d83a2a")
    s.box(12, 1, 2, 2, 2, 1, "#f4f4f0")
    s.box(12, 1, 3, 2, 2, 1, "#d83a2a")
    person(s, 7, 4, 1, "#3a7ad8", arm="up")
    place(kit, im, s, H * 0.80, fit=(0.95, 0.78))
    glow_shape(kit, im, lambda d: d.ellipse((W * 0.70, H * 0.12, W * 0.74, H * 0.18), fill=(255, 240, 120, 255)), 2)
    im = vignette(im, 70)
    return kit.finish_tile(im, "TNT Run")


def tile_parkour(kit):
    im = menu_canvas(kit, "#6a4ab0", "#d1c4e9")
    W, H = im.size
    stars(kit, im, 20, 11)
    s = Scene()
    steps = [(0, 4, 0, "#8a8f9a"), (4, 3, 2, "#8a8f9a"), (8, 2, 4, "#5fbf3c"), (12, 1, 6, "#8a8f9a"), (16, 0, 8, "#ffc83a")]
    for x, y, z, c in steps:
        s.box(x, y, z, 2, 2, 1, c, jitter=0.15, glow=(c == "#ffc83a"))
    person(s, 9, 2, 5, "#e04040", arm="up")
    s.box(17, 0, 9, 1, 1, 3, "#f4f4f0")  # flag pole
    s.box(16, 0, 11, 1, 1, 1, "#e04040", glow=True)
    place(kit, im, s, H * 0.80, fit=(0.95, 0.8), glow_r=kit.K * 3, shadow=False)
    im = vignette(im, 70)
    return kit.finish_tile(im, "Parkour")


def tile_duels(kit):
    im = menu_canvas(kit, "#7a1020", "#ff8060")
    W, H = im.size
    s = Scene()
    s.box(0, 0, 0, 14, 8, 1, "#8a8a90", jitter=0.2)
    s.box(0, 0, -1, 14, 8, 1, "#6a6a70", jitter=0.2)
    for x in range(0, 14, 3):
        s.box(x, 0, 1, 1, 1, 2, "#7a7a80")
    person(s, 3, 4, 1, "#3a7ad8", arm="front")
    s.box(2, 6, 6, 1, 1, 1, "#6a4a2b")
    s.box(2, 7, 6, 1, 3, 1, "#e8eef4", glow=True)  # sword
    person(s, 10, 2, 1, "#e04040", hair="#1a1a1a", arm="up")
    s.box(9, 2, 9, 1, 1, 1, "#6a4a2b")
    s.box(9, 2, 10, 1, 1, 3, "#e8eef4", glow=True)
    place(kit, im, s, H * 0.82, fit=(0.95, 0.8), glow_r=kit.K * 2)
    im = vignette(im, 90)
    return kit.finish_tile(im, "Duels")


# ---- the mcoin shop -------------------------------------------------------------------------

def shop_aury(kit):
    im = shop_canvas(kit, "#1a1240", "#3a1a6a")
    S = im.size[0]
    K = kit.K
    stars(kit, im, 30, 9)
    im.alpha_composite(rays((S, S), (S / 2, S * 0.55), "#a070ff", 14, 40))
    s = Scene()
    s.box(0, 0, 0, 7, 7, 1, "#3a3550", jitter=0.1)
    s.box(1, 1, 1, 5, 5, 1, "#4a4468", jitter=0.1)
    person(s, 2, 3, 2, "#3fa0d8")
    place(kit, im, s, S * 0.74, fit=(0.62, 0.66))
    glow_shape(kit, im, lambda d: [d.arc((S * 0.2, S * dy - S * 0.07, S * 0.8, S * dy + S * 0.07), 0, 180,
                                         fill=c + (255,), width=int(K * 1.4))
                                   for c, dy in (((90, 255, 200), 0.68), ((255, 140, 255), 0.50))])
    sparkles(kit, im, 40, 4, (S * 0.08, S * 0.08, S * 0.92, S * 0.72),
             ["#5affc8", "#78a0ff", "#ff8cff", "#ffe678"], keep_out=(S * 0.3, 0, S * 0.7, S))
    im = vignette(im, 90)
    return kit.finish_tile(im, "Aury")


def shop_peleryny(kit):
    im = shop_canvas(kit, "#2a3a6b", "#0c1230")
    S = im.size[0]
    stars(kit, im, 25, 21)
    s = Scene()
    s.box(0, 0, 0, 12, 5, 1, "#4a5068", jitter=0.1)
    # Three capes on stands, their outside to the viewer.
    for x, color, trim in ((0, "#262640", "#8a8aff"), (4, "#c8283a", "#ffc83a"), (8, "#e8702a", "#ffe070")):
        s.box(x + 1, 1, 1, 1, 1, 9, "#8a6a40")
        s.box(x, 1, 9, 3, 1, 1, "#8a6a40")
        s.box(x, 2, 3, 3, 1, 6, color, jitter=0.1)
        s.box(x, 2, 3, 3, 1, 1, trim, glow=True)
        s.box(x + 1, 2, 6, 1, 1, 1, trim, glow=True)
    place(kit, im, s, S * 0.74, fit=(0.86, 0.66), glow_r=kit.K * 2)
    im = vignette(im, 90)
    return kit.finish_tile(im, "Peleryny")


def shop_nakrycia(kit):
    im = shop_canvas(kit, "#8a1f3a", "#2a0614")
    S = im.size[0]
    K = kit.K
    im.alpha_composite(rays((S, S), (S / 2, S * 0.3), "#ffd0e0", 12, 30))
    s = Scene()
    s.box(0, 0, 0, 6, 6, 1, "#5a2a3a", jitter=0.1)
    person(s, 2, 2, 1, "#f2f2f2", hair="#2a1a10")
    place(kit, im, s, S * 0.74, fit=(0.5, 0.56))
    glow_shape(kit, im, lambda d: d.ellipse((S * 0.36, S * 0.17, S * 0.64, S * 0.25), outline=(255, 226, 120, 255),
                                            width=int(K * 1.6)))
    # A crystal floating around the head.
    glow_shape(kit, im, lambda d: d.polygon([(S * 0.78, S * 0.26), (S * 0.84, S * 0.36), (S * 0.78, S * 0.48),
                                             (S * 0.72, S * 0.36)], fill=(150, 220, 255, 255)), 2)
    sparkles(kit, im, 18, 8, (S * 0.1, S * 0.1, S * 0.9, S * 0.7), ["#ffe678", "#ffffff"], (0.3, 0.7),
             keep_out=(S * 0.32, S * 0.15, S * 0.68, S * 0.75))
    im = vignette(im, 90)
    return kit.finish_tile(im, "Latające ozdoby")


def shop_glowa(kit):
    """A player in a wizard hat, with cat ears and a cap floating beside as other choices."""
    im = shop_canvas(kit, "#c8641e", "#4a1a0a")
    S = im.size[0]
    im.alpha_composite(rays((S, S), (S / 2, S * 0.32), "#ffe0a0", 12, 34))
    s = Scene()
    s.box(0, 0, 0, 6, 6, 1, "#6a3a1a", jitter=0.1)
    person(s, 2, 2, 1, "#f2f2f2", hair=SKIN)
    s.box(0, 0, 10, 6, 6, 1, "#6a2ab0", jitter=0.08, seed=4)   # the brim
    s.box(1, 1, 11, 4, 4, 1, "#f0b82a", glow=True)             # the band
    s.box(1, 1, 12, 4, 4, 1, "#6a2ab0", jitter=0.08, seed=5)
    s.box(2, 2, 13, 2, 2, 2, "#6a2ab0", jitter=0.08, seed=6)
    s.box(3, 3, 15, 1, 1, 1, "#7a3ac0")
    place(kit, im, s, S * 0.76, fit=(0.62, 0.66), glow_r=kit.K)
    sparkles(kit, im, 16, 21, (S * 0.08, S * 0.08, S * 0.92, S * 0.7), ["#ffe678", "#ffffff"], (0.3, 0.7),
             keep_out=(S * 0.26, S * 0.1, S * 0.74, S * 0.78))
    im = vignette(im, 90)
    return kit.finish_tile(im, "Na głowę")


def shop_worn(kit, top, bottom, boot, label):
    """Fire and ice gloves (or boots) side by side, as big as the tile allows."""
    import wearables

    im = shop_canvas(kit, top, bottom)
    S = im.size[0]
    im.alpha_composite(rays((S, S), (S / 2, S * 0.4), "#ffffff", 12, 26))
    size = int(S * 0.44)
    for i, theme in enumerate(("ogniste", "lodowe")):
        pic = wearables.icon(theme, boot).resize((size, size), Image.NEAREST)
        im.alpha_composite(soft_shadow(im.size, (S * (0.1 + 0.44 * i), S * 0.62, S * (0.46 + 0.44 * i), S * 0.7), 120,
                                       kit.K * 2))
        im.alpha_composite(pic, (int(S * (0.06 + 0.44 * i)), int(S * 0.18)))
    sparkles(kit, im, 14, 33 + boot, (S * 0.05, S * 0.05, S * 0.95, S * 0.7), ["#ffe678", "#ffffff"], (0.3, 0.7))
    im = vignette(im, 90)
    return kit.finish_tile(im, label)


def shop_pety(kit):
    im = shop_canvas(kit, "#9fe3ff", "#5bb8e8")
    S = im.size[0]
    K = kit.K
    orb(kit, im, (S * 0.72, S * 0.06, S * 0.9, S * 0.24), "#fffac8")
    s = Scene()
    island(s, 9, 7, "#5fbf3c")
    person(s, 2, 4, 1, "#e07a2a")
    # A chick pet beside the player.
    s.box(5, 3, 1, 3, 3, 3, "#ffe050")
    s.box(5, 4, 4, 2, 2, 2, "#ffe050")
    s.box(5, 6, 4, 1, 1, 1, "#f08a20")
    s.box(6, 3, 2, 2, 1, 1, "#f0c030")
    place(kit, im, s, S * 0.74, fit=(0.78, 0.62))
    d = ImageDraw.Draw(im)
    for hx, hy, hs in ((0.70, 0.30, 1.6), (0.80, 0.22, 1.1), (0.62, 0.20, 1.0)):
        x, y, r = S * hx, S * hy, K * hs
        d.ellipse((x - r, y - r, x, y), fill=(255, 90, 120, 255))
        d.ellipse((x, y - r, x + r, y), fill=(255, 90, 120, 255))
        d.polygon([(x - r, y - r / 2), (x + r, y - r / 2), (x, y + r)], fill=(255, 90, 120, 255))
    im = vignette(im, 50)
    return kit.finish_tile(im, "Chodzące pety")


def shop_latajace(kit):
    im = shop_canvas(kit, "#6a4ab0", "#2a1a5a")
    S = im.size[0]
    K = kit.K
    stars(kit, im, 30, 17)
    d = ImageDraw.Draw(im)
    for cx in (0.15, 0.45, 0.8):
        for k in range(3):
            x, y, r = S * cx + k * K * 3, S * 0.70, K * (3 + k % 2)
            d.ellipse((x - r, y - r, x + r, y + r), fill=(240, 240, 255, 230))
    s = Scene()
    s.box(0, 0, 0, 6, 5, 1, "#8a8aa8", jitter=0.1)
    person(s, 2, 2, 1, "#3fa0d8")
    place(kit, im, s, S * 0.76, cx=S * 0.40, fit=(0.45, 0.6))
    # A little dragon pet flying by the shoulder.
    p = Scene()
    p.box(2, 0, 2, 3, 2, 2, "#8a4ad8")
    p.box(5, 0, 3, 2, 2, 2, "#9a5ae8")
    p.box(6, 0, 5, 1, 1, 1, "#ffd040")
    p.box(0, 0, 3, 2, 1, 1, "#7a3ac8")
    for wx in range(2, 5):
        p.box(wx, -2, 4 + (wx - 2), 1, 2, 1, "#c09aff", glow=True)
        p.box(wx, 2, 4 + (wx - 2), 1, 2, 1, "#c09aff", glow=True)
    place(kit, im, p, S * 0.42, cx=S * 0.72, fit=(0.4, 0.3), glow_r=K * 2, shadow=False)
    im = vignette(im, 80)
    return kit.finish_tile(im, "Latające pety")


def shop_skrzynki(kit):
    im = shop_canvas(kit, "#3a1460", "#14081f")
    S = im.size[0]
    im.alpha_composite(rays((S, S), (S / 2, S * 0.5), "#ffd040", 16, 70, 0.09))
    s = Scene()
    wood, gold = "#9a5a2a", "#ffc83a"
    s.box(0, 0, 0, 7, 5, 4, wood, jitter=0.18)
    for z in range(4):
        s.cubes[(0, 4, z)] = rgb(gold)
        s.cubes[(6, 4, z)] = rgb(gold)
        s.cubes[(6, 0, z)] = rgb(gold)
    for x in range(7):
        s.cubes[(x, 4, 3)] = rgb(gold)
    s.box(3, 5, 1, 1, 1, 2, gold, glow=True)
    s.box(0, 0, 5, 7, 1, 3, "#8a4e22", jitter=0.15)
    for x in range(7):
        s.cubes[(x, 0, 7)] = rgb(gold)
    s.box(1, 1, 4, 5, 3, 1, "#ffe070", glow=True, jitter=0.2)
    s.box(2, 2, 5, 1, 1, 2, "#b06aff", glow=True)
    s.box(4, 1, 5, 1, 1, 1, "#5fe0ff", glow=True)
    place(kit, im, s, S * 0.76, fit=(0.85, 0.66), glow_r=kit.K * 4)
    im = vignette(im, 100)
    return kit.finish_tile(im, "Skrzynki")


def shop_slady(kit):
    im = shop_canvas(kit, "#1a1f4a", "#0a0c1f")
    S = im.size[0]
    K = kit.K
    stars(kit, im, 45, 31, top=0.75)
    s = Scene()
    # A target block: red and white rings on the front.
    s.box(0, 0, 0, 3, 3, 3, "#f4f0e8", jitter=0.06)
    s.box(0, 2, 0, 3, 1, 3, "#f4f0e8")
    s.cubes[(1, 2, 1)] = rgb("#d83a2a")
    s.cubes[(2, 1, 1)] = rgb("#d83a2a")
    s.box(0, 0, 3, 3, 3, 1, "#7ab04a", jitter=0.15)
    place(kit, im, s, S * 0.74, cx=S * 0.74, fit=(0.36, 0.36))
    colors = [(255, 70, 70), (255, 160, 40), (255, 230, 60), (90, 220, 90), (70, 170, 255), (170, 90, 255)]
    trail = Image.new("RGBA", im.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(trail)
    for i in range(26):
        t = i / 25
        x, y = S * (0.10 + 0.50 * t), S * (0.62 - 0.30 * math.sin(math.pi * t * 0.9))
        r = K * (0.4 + 1.6 * t)
        d.ellipse((x - r, y - r, x + r, y + r), fill=colors[i % len(colors)] + (int(80 + 170 * t),))
    im.alpha_composite(trail.filter(ImageFilter.GaussianBlur(K * 1.5)))
    im.alpha_composite(trail)
    d = ImageDraw.Draw(im)
    tip = (S * 0.66, S * 0.36)
    d.line((S * 0.58, S * 0.34, tip[0], tip[1]), fill=(230, 200, 150, 255), width=int(K * 0.9))
    d.polygon([(tip[0] + K * 2, tip[1] + K * 0.4), (tip[0] - K * 0.4, tip[1] - K * 1.4),
               (tip[0] - K * 0.2, tip[1] + K * 1.4)], fill=(220, 228, 236, 255))
    im = vignette(im, 90)
    return kit.finish_tile(im, "Ślady strzałów")


MENU = {
    "LOWY": tile_lowy,
    "SPLEEF": tile_spleef,
    "TNT_RUN": tile_tntrun,
    "PARKOUR": tile_parkour,
    "DUELS": tile_duels,
    "SMECZ": tile_smecz,
}

SHOP = {
    "AURY": shop_aury,
    "SKRZYDLA": shop_peleryny,
    "NAKRYCIA": shop_nakrycia,
    "PETY": shop_pety,
    "PETY_LATAJACE": shop_latajace,
    "SKRZYNKI": shop_skrzynki,
    "SLADY": shop_slady,
    "GLOWA": shop_glowa,
    "REKAWICE": lambda kit: shop_worn(kit, "#a8401a", "#3a0c06", False, "Rękawice"),
    "BUTY": lambda kit: shop_worn(kit, "#1a6aa8", "#06203a", True, "Buty"),
}
