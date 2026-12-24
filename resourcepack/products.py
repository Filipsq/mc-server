"""Pictures of every cosmetic for the shop's cards and for MCHOSTING-COSMETICS/previews (512x512, clear
background). Things with a model in the pack are rendered from that model; auras, trails and teleport effects,
which are particles of the game, get a drawing of ours (sparks.py).

    python3 resourcepack/products.py board.png     # all pictures on one board
"""
import functools
import os
import re
import sys

from PIL import Image, ImageFilter

import cores
import gear3d
import gear3d_pack
import render3d
import sparks

HERE = os.path.dirname(os.path.abspath(__file__))
ENUM = os.path.join(HERE, "..", "kosmetyki", "src", "main", "java", "pl", "mchosting", "server", "kosmetyki",
                    "Cosmetic.java")


def cosmetics():
    """(NAME, slot, title, price) of every cosmetic, in the order of the Cosmetic enum. What is not for sale (it comes
    with a rank) has no price: None."""
    out = []
    with open(ENUM, encoding="utf-8") as f:
        for m in re.finditer(r'^\s+([A-Z0-9_]+)\(Slot\.([A-Z]+), "([^"]+)", "[^"]*"(?:, ([0-9_]+))?\)', f.read(), re.M):
            out.append((m.group(1), m.group(2), m.group(3), m.group(4) and int(m.group(4).replace("_", ""))))
    return out


@functools.lru_cache(maxsize=8)
def raw(name):
    """The cosmetic's picture and its glowing parts, any size."""
    low = name.lower()
    if low in gear3d.PIECES:
        return gear3d_pack.portrait(low, 640)
    drawn = sparks.draw(name)
    if drawn:
        return drawn
    # Both wings of the pair, a little open towards the viewer. They are flat: the usual lamp leaves them dim.
    return render3d.item(low + "_p", yaw=18, pitch=8, parts=((low + "_l", (-16, 0, 0)),), glow_from=11, lamp=(0.74, 0.46))


def pictures(names):
    """The pictures of many cosmetics by their names, 512 pixels wide."""
    return dict(zip(names, cores.each(picture, names)))


def picture(name, size=512, margin=0.06):
    """The cosmetic on a clear square: as big as fits, with a soft light around its glowing parts."""
    pic, lit = raw(name)
    box = pic.getbbox()
    pic, lit = pic.crop(box), lit.crop(box)
    f = size * (1 - 2 * margin) / max(pic.size)
    resample = Image.LANCZOS
    new = (max(1, round(pic.width * f)), max(1, round(pic.height * f)))
    pic, lit = pic.resize(new, resample), lit.resize(new, Image.LANCZOS)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    at = ((size - new[0]) // 2, (size - new[1]) // 2)
    if lit.getbbox():
        small = Image.new("RGBA", (size // 4, size // 4), (0, 0, 0, 0))
        small.alpha_composite(lit.resize((max(1, new[0] // 4), max(1, new[1] // 4))), (at[0] // 4, at[1] // 4))
        halo = small.filter(ImageFilter.GaussianBlur(size / 110)).resize((size, size), Image.BILINEAR)
        out.alpha_composite(halo)
    out.alpha_composite(pic, at)
    return out


def board(path, cell=160):
    items = cosmetics()
    cols = 12
    sheet = Image.new("RGBA", (cols * cell, -(-len(items) // cols) * cell), (16, 36, 58, 255))
    for i, (name, *_rest) in enumerate(items):
        sheet.alpha_composite(picture(name, cell), ((i % cols) * cell, (i // cols) * cell))
    sheet.save(path)


if __name__ == "__main__":
    sys.path.insert(0, HERE)
    board(sys.argv[1] if len(sys.argv) > 1 else "products.png")
