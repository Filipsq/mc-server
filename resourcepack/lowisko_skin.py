"""Jak złowić Lewiatana: the skin of the double of a player whose own one is not known (Java: Skins.java).

A fisherman in a yellow raincoat, drawn here, so that nothing in the plugin is a picture of anybody else.
Run it alone: python3 resourcepack/lowisko_skin.py
"""
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "lowisko", "src", "main", "resources", "rybak.png")

COAT, COAT_DARK, COAT_LIGHT = (242, 190, 52), (214, 156, 30), (255, 214, 92)
FACE, FACE_DARK, HAIR = (238, 187, 148), (214, 156, 118), (104, 66, 40)
TROUSERS, BOOT, BOOT_DARK, SHIRT, BUTTON = (44, 62, 98), (58, 46, 40), (40, 32, 28), (226, 232, 238), (90, 64, 30)


def draw():
    dice = random.Random(7)
    image = Image.new("RGBA", (64, 64), (0, 0, 0, 0))

    def fill(x, y, w, h, colour, rough=7):
        for a in range(x, x + w):
            for b in range(y, y + h):
                change = dice.randint(-rough, rough)
                image.putpixel((a, b), (*(max(0, min(255, c + change)) for c in colour), 255))

    def put(colour, *places):
        for x, y in places:
            image.putpixel((x, y), (*colour, 255))

    # The head: hair on top and behind, a hood around it on the second layer.
    fill(8, 0, 8, 8, HAIR)
    fill(16, 0, 8, 8, FACE_DARK)
    fill(0, 8, 32, 8, FACE, 4)
    fill(0, 8, 32, 2, HAIR)
    fill(24, 8, 8, 6, HAIR)
    fill(0, 8, 5, 5, HAIR)
    fill(19, 8, 5, 5, HAIR)
    put(HAIR, (8, 10), (9, 10), (15, 10))
    put((250, 252, 255), (9, 12), (14, 12))
    put((38, 78, 128), (10, 12), (13, 12))
    put(FACE_DARK, (11, 13), (12, 13), (10, 14), (13, 14))
    put((170, 92, 78), (11, 14), (12, 14))
    fill(40, 0, 8, 8, COAT)
    fill(32, 8, 8, 8, COAT)
    fill(48, 8, 16, 8, COAT)
    fill(40, 8, 8, 2, COAT)
    fill(40, 10, 1, 6, COAT_DARK)
    fill(47, 10, 1, 6, COAT_DARK)
    fill(41, 15, 6, 1, COAT_DARK)
    fill(38, 8, 2, 8, COAT_LIGHT)
    # The body: a coat with a shirt at the neck and a row of buttons.
    fill(20, 16, 16, 4, COAT)
    fill(16, 20, 24, 12, COAT)
    fill(23, 20, 2, 2, SHIRT)
    fill(23, 22, 1, 10, COAT_DARK)
    put(BUTTON, (24, 23), (24, 26), (24, 29))
    fill(16, 30, 24, 2, COAT_DARK)
    fill(21, 27, 2, 1, COAT_DARK)
    fill(25, 27, 2, 1, COAT_DARK)
    # Arms with a hand each, legs with boots.
    for u, v in ((40, 16), (32, 48)):
        fill(u + 4, v, 8, 4, COAT)
        fill(u, v + 4, 16, 9, COAT)
        fill(u, v + 12, 16, 1, COAT_DARK)
        fill(u, v + 13, 16, 3, FACE, 4)
        fill(u + 8, v, 4, 4, FACE, 4)
    for u, v in ((0, 16), (16, 48)):
        fill(u + 4, v, 8, 4, TROUSERS)
        fill(u, v + 4, 16, 8, TROUSERS)
        fill(u, v + 11, 16, 5, BOOT)
        fill(u, v + 11, 16, 1, BOOT_DARK)
        fill(u, v + 15, 16, 1, BOOT_DARK)
        fill(u + 8, v, 4, 4, BOOT_DARK)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    image.save(OUT, optimize=True)


if __name__ == "__main__":
    draw()
