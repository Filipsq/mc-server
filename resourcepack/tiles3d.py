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


def tile_lowisko(kit, soon=False):
    """Jak złowić Lewiatana: the monster comes out of the sea and wants the golden fish on the hook."""
    im = menu_canvas(kit, "#0b4f86", "#9ff0f4")
    W, H = im.size
    s = Scene()
    s.box(0, 0, -1, 25, 13, 1, "#0d5a86", jitter=0.10, seed=4)
    s.box(0, 0, 0, 25, 13, 1, "#22a4cf", jitter=0.14, seed=5)
    scales, back, belly, gold, light = "#1fa0a4", "#0c4f60", "#ece0b4", "#ffc83a", "#8affea"
    # The monster: neck, skull, an open mouth with teeth, eyes under dark brows, golden horns and spines.
    s.box(15, 1, 1, 5, 4, 6, scales, jitter=0.12)
    s.box(16, 5, 1, 3, 1, 6, belly, jitter=0.06)
    s.box(13, 1, 7, 9, 5, 7, scales, jitter=0.12)
    s.box(13, 1, 14, 9, 4, 1, back, jitter=0.12)
    s.box(14, 6, 7, 7, 3, 1, scales, jitter=0.12)
    s.box(14, 9, 7, 7, 1, 1, belly)
    s.box(14, 6, 8, 7, 1, 2, "#b02a44")
    s.box(14, 6, 10, 7, 4, 2, scales, jitter=0.12)
    s.box(15, 6, 12, 5, 3, 1, back, jitter=0.12)
    for x in (14, 16, 18, 20):
        s.box(x, 9, 8, 1, 1, 1, "#ffffff")
        s.box(x, 9, 9, 1, 1, 1, "#ffffff")
    for x, pupil in ((13, 14), (20, 20)):
        s.box(x, 6, 12, 2, 1, 2, light, glow=True)
        s.box(pupil, 6, 12, 1, 1, 1, "#10181c")
        s.box(x, 6, 14, 2, 1, 1, back)
    for x in (13, 21):
        s.box(x, 2, 15, 1, 1, 3, gold)
    for y in (1, 3):
        s.box(17, y, 15, 1, 1, 2, gold)
    for z in (8, 10, 12):
        s.box(22, 3, z, 2, 1, 1, gold)
    s.box(22, 3, 9, 1, 1, 1, back)
    s.box(22, 3, 11, 1, 1, 1, back)
    # The tail far behind.
    s.box(5, 0, 1, 2, 1, 4, scales, jitter=0.12)
    for i in range(3):
        s.box(4 - i, 0, 5 + i, 2, 1, 1, scales)
        s.box(6 + i, 0, 5 + i, 2, 1, 1, scales)
        s.box(3 - i, 0, 6 + i, 1, 1, 1, gold)
        s.box(8 + i, 0, 6 + i, 1, 1, 1, gold)
    # A fisherman in a yellow coat and hat sits in his red boat.
    s.box(1, 8, 1, 9, 4, 1, "#c8402e")
    s.box(1, 8, 2, 9, 4, 1, "#f6f2e6")
    s.box(2, 9, 2, 7, 2, 1, "#8a5a2a")
    person(s, 4, 9, 0, "#ffcf2e", pants="#e8b41e", hair="#ffcf2e")
    s.box(3, 8, 8, 4, 4, 1, "#ffcf2e")
    s.box(4, 9, 9, 2, 2, 1, "#e8b41e")
    # His rod and the bait in front of the mouth.
    for i in range(6):
        s.box(7 + i, 9, 4 + i * 2, 1, 1, 2, "#a5432e" if i % 2 else "#d8583c")
    s.box(13, 9, 10, 1, 1, 6, "#eef6f8")
    s.box(12, 10, 8, 3, 1, 2, "#ffd84a", glow=True)
    s.box(11, 10, 8, 1, 1, 2, "#ff9a2e", glow=True)
    place(kit, im, s, H * 0.88, fit=(0.98, 0.86), glow_r=kit.K * 2, shadow=False)
    im = vignette(im, 60)
    if soon:
        badge(kit, im, "Wkrótce!")
    return kit.finish_tile(im, game_names.FISHING_SHORT)


MENU = {
    "LOWY": tile_lowy,
    "SPLEEF": tile_spleef,
    "TNT_RUN": tile_tntrun,
    "PARKOUR": tile_parkour,
    "DUELS": tile_duels,
    "SMECZ": tile_smecz,
    "LOWISKO": tile_lowisko,
    "LOWISKO_BUDOWA": lambda kit: tile_lowisko(kit, soon=True),
}
