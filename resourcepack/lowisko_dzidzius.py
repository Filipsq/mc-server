#!/usr/bin/env python3
"""The head of the baby Lewiatan of the tutorial (Java: CalfBody.java): round, with big eyes and a smile instead of teeth. It sits on
the body of the little one (lowisko_maly.py) and moves like that one's own head. Three models: with open eyes, with eyes that are
closed for a blink, and with happy ones. All colours are in the picture that the big fish have already, so there is no new texture.
Run it alone (python3 resourcepack/lowisko_dzidzius.py) after lowisko_giants.py."""

import json
import math
import os
import sys

from PIL import Image

import lowisko_giants as giants
import lowisko_smooth as smooth

HERE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "pack")
# Where the middle of the model is: the same place as in wielkie.json, so that the head lies as the other one does.
AT = (0.0, 3.36, -77.65)
NIGHT, DEEP, SCALE, LIGHT, PALE = "#0b2c38", "#14505f", "#176074", "#2b8f98", "#58bdb8"
GOLD, AMBER, CREAM, MILK, PINK, INK, WHITE = "#f0c24e", "#b98326", "#e9dba4", "#fff8e0", "#ffb3bd", "#0b0d16", "#ffffff"


def disc(g, middle, out, size, lift, colour, tall=1.0, up=(0, 1, 0)):
    """A round plate: four boxes turned against each other."""
    out = smooth.one(out)
    up = smooth.one(tuple(u - o * smooth.dot(up, out) for u, o in zip(up, out)))
    side = smooth.cross(up, out)
    middle = tuple(m + o * lift / 2 for m, o in zip(middle, out))
    for k in range(4):
        a = math.pi / 4 * k
        way = tuple(s * math.cos(a) + u * math.sin(a) * tall for s, u in zip(side, up))
        long = smooth.long(way) * size
        way = smooth.one(way)
        wide = 2 * size * math.tan(math.pi / 8) * (tall if k == 0 else 1)
        g.add(tuple(m - w * long for m, w in zip(middle, way)), tuple(m + w * long for m, w in zip(middle, way)), wide, lift + .01 * k, out, colour, giants.PLATE, "c0", True)


def bow(g, middle, out, size, colour, bend, lift, wide=1.3):
    """A bent line on a plate, for a closed eye: bend up is a happy one."""
    out = smooth.one(out)
    up = smooth.one(tuple(u - o * out[1] for u, o in zip((0, 1, 0), out)))
    side = smooth.cross(up, out)
    spots = []
    for i in range(6):
        u = i / 2.5 - 1
        spots.append(tuple(m + s * u * size + v * (bend * (1 - u * u) - bend * .5) + o * lift for m, s, v, o in zip(middle, side, up, out)))
    for i, (a, b) in enumerate(zip(spots, spots[1:])):
        g.add(giants.between(a, b, -.1), giants.between(a, b, 1.1), wide, .8 + i % 2 * .05, out, colour, giants.PLATE, "c0", True)


def head(eyes):
    g = giants.Giant(200)
    g.chain((-66, -34, -2, 30, 64), swing=(.08, .16, .22, .26, .3, .34), lag=.85)
    t = lambda *points: [((z + 100) / 200, v) for z, v in points]
    tone = giants.bands((-34, CREAM), (-12, "#c9b777"), (4, PALE), (30, "#46b3ae"), (58, LIGHT), (90, "#217a88"))
    top = t((-98, 1.5), (-96.5, 4), (-93, 6.2), (-89, 9.5), (-84, 15), (-77, 18.6), (-70, 17.6), (-64, 12))
    low = t((-98, -5), (-96.5, -7), (-93, -8.8), (-88, -10.4), (-78, -11.6), (-70, -11), (-64, -9))
    wide = t((-98, 5.4), (-96.5, 7.6), (-93, 9.6), (-88, 12), (-83, 14.6), (-77, 15.8), (-70, 14.6), (-64, 10.4))
    g.skin(top, low, wide, [-98, -96.4, -93.4, -90, -86.4, -82, -77, -71, -64], (-66, -40, -14, 10, 34, 58, 76), tone, 2.3, .22, lambda z, a: tone(z, a), "c0")

    # Two big round eyes that look ahead and a little to the sides.
    eye, out = (8.7, 7.6, -88.4), (.62, .16, -.78)
    if eyes == "":
        disc(g, eye, out, 7.0, 1.2, DEEP)
        disc(g, eye, out, 6.2, 2.0, WHITE)
        inner = tuple(e + d for e, d in zip(eye, (-.5, -.2, -.35)))
        disc(g, inner, out, 4.7, 2.5, "#2a5cb8")
        disc(g, inner, out, 3.7, 2.9, INK)
        up = smooth.one(tuple(u - o * smooth.one(out)[1] for u, o in zip((0, 1, 0), smooth.one(out))))
        side = smooth.cross(up, smooth.one(out))
        for right, high, size in ((1.6, 1.9, 1.5), (-1.7, -1.7, .75)):
            disc(g, tuple(i + s * right + v * high for i, s, v in zip(inner, side, up)), out, size, 3.4, WHITE)
    else:
        disc(g, eye, out, 6.6, 1.5, "#46b3ae")
        bow(g, eye, out, 5.0, NIGHT, 4.4 if eyes == "_wesolo" else -3.0, 1.5, 1.7)

    # Cheeks, a smile with one little tooth, and the holes of its nose.
    cheek, away = g.on(-86.4, -9)
    disc(g, cheek, away, 2.7, .7, PINK, .72)
    smile = [(-98.2, -58), (-96.6, -40), (-93.6, -31), (-90, -26), (-86.4, -22), (-83.2, -12), (-81.6, -1)]
    g.line(smile, 1.15, NIGHT, .35, part="c0")
    front = g.at(-98, -40)
    g.add((-front[0] - .8, front[1] - .5, -98.4), (front[0] + .8, front[1] - .5, -98.4), 1.15, .9, (0, 0, -1), NIGHT, giants.ALL, "c0")
    g.point((3.0, front[1] - 1.6, -98.4), (0, -1, 0), (0, 0, -1), 1.5, .8, MILK, "c0", faces=giants.FIN)
    nose, over = g.on(-95.6, 62)
    disc(g, nose, over, .95, .35, NIGHT)

    # Two short horns, a tuft between them and soft fins like ears.
    g.horn([(6.4, 15.6, -78), (8.4, 20.4, -76), (9.6, 23.6, -72.4)], (4.6, 3.6), GOLD, "c0", tip=MILK)
    for z, high in ((-84.4, 3.2), (-79.4, 5.4), (-74, 6.4)):
        roof = giants.curve(g.rings[0], (z + 100) / 200)
        g.add((z, roof - 1.4), (z + 4.4, roof + high), 3.4, 2.2, (1, 0, 0), {"end": MILK, "": GOLD}, giants.FIN, "c0")
    ears = [(22.6, 15.6, -69), (25.4, 8, -67), (24.6, 0, -66.6), (19.6, -7, -67)]
    roots = lambda i: giants.between((12.6, 9.5, -73), (11.6, -4.5, -72), i / 3)
    for i, tip in enumerate(ears):
        if i:
            old, start = ears[i - 1], roots(i - 1)
            g.add(giants.between(start, roots(i), .5), giants.between(giants.between(old, tip, .5), giants.between(start, roots(i), .5), .1), 7.4, .9 + i % 2 * .1,
                  smooth.cross(smooth.less(tip, roots(i)), smooth.less(tip, old)), (PALE, "#46b3ae")[i % 2], giants.FIN, "c0", True)
        g.add(roots(i), tip, 2.2, 1.9, (1, .4, 0), GOLD, giants.FIN, "c0", True)
    return g


def shape(eyes, palette):
    g = head(eyes)
    slats = g.parts["c0"]
    thick = [s for s in slats if id(s) not in g.scales and min(q - p for p, q in zip(s.low, s.high)) > .85]
    giants.close(thick, g.inside, lambda p: g.inside(p, "c0"), g.lying)
    slats = [s for s in slats if s.sides]
    giants.apart(slats)
    return [smooth.within(smooth.element(s, lambda c: {"texture": "#p", "uv": palette(c)}, 1, [8 - v for v in AT])) for s in slats]


def colours():
    image = Image.open(os.path.join(HERE, "assets/mchosting/textures/item/lowisko/paleta_wielkie.png")).convert("RGB")
    cells = {"#%02x%02x%02x" % image.getpixel((i % 16, i // 16)): i for i in reversed(range(256))}
    def uv(colour):
        i = cells[colour]
        return [i % 16 + .25, i // 16 + .25, i % 16 + .75, i // 16 + .75]
    return uv


def main():
    palette = colours()
    for eyes in ("", "_mruga", "_wesolo"):
        name = "dzidzius_c0" + eyes
        elements = shape(eyes, palette)
        for folder, data in (("models/item", {"textures": {"p": "mchosting:item/lowisko/paleta_wielkie"}, "elements": elements}),
                             ("items", {"model": {"type": "minecraft:model", "model": f"mchosting:item/lowisko/{name}"}})):
            with open(os.path.join(HERE, "assets/mchosting", folder, "lowisko", name + ".json"), "w") as file:
                json.dump(data, file, separators=(",", ":"))
        print(name, len(elements), "boxes", sum(len(e["faces"]) for e in elements), "faces")
    # Its face for the clouds in which it speaks.
    name = "ikona_dzidzius"
    for folder, data in (("models/item", {"parent": "mchosting:item/lowisko/dzidzius_c0_wesolo", "display": {"gui": {
                             "rotation": [12, -152, 0], "translation": [0, -0.4, 0], "scale": [0.3, 0.3, 0.3]}}}),
                         ("items", {"model": {"type": "minecraft:model", "model": f"mchosting:item/lowisko/{name}"}})):
        with open(os.path.join(HERE, "assets/mchosting", folder, "lowisko", name + ".json"), "w") as file:
            json.dump(data, file, separators=(",", ":"))


def build(generator):
    """Called by generator.py after the big ones are made."""
    main()


if __name__ == "__main__":
    main()
