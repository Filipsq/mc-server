"""Tools for the models of the shots in Łowcy ({@code lowy_shots.py}): textures and boxes.

All models are centred on the model origin and look to -z (north), like the pets: an item display turns its item
around, so the plugin's forward is the front of the model. Sizes are pixels, 16 are a block.
"""

import math
import random

from PIL import Image, ImageDraw

FACES = ("north", "south", "east", "west", "up", "down")
SIDES = ("north", "south", "east", "west")
MIDDLE = 8


def rgba(value, alpha=255):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


# ---------------------------------------------------------------- textures

def clear(color, alpha):
    return Image.new("RGBA", (16, 16), rgba(color, alpha))


def speckled(base, dark, light, seed, spots=70):
    """A flat colour broken up by darker and lighter pixels, like Minecraft's own blocks."""
    rnd = random.Random(seed)
    image = Image.new("RGBA", (16, 16), rgba(base))
    draw = ImageDraw.Draw(image)
    for _ in range(spots):
        draw.point((rnd.randrange(16), rnd.randrange(16)), fill=rgba(dark if rnd.random() < .65 else light))
    return image


def scales(base, dark, edge):
    image = Image.new("RGBA", (16, 16), rgba(base))
    draw = ImageDraw.Draw(image)
    for row in range(0, 16, 4):
        shift = 2 if row // 4 % 2 else 0
        for x in range(-2, 16, 4):
            draw.arc((x + shift, row, x + shift + 4, row + 4), 0, 180, fill=rgba(dark))
            draw.point((x + shift + 2, row + 3), fill=rgba(edge))
    return image


def glowing(core, rim):
    """Bright in the middle, coloured at the edge: for fire, eyes and lightning."""
    image = Image.new("RGBA", (16, 16), rgba(rim))
    ImageDraw.Draw(image).rectangle((3, 3, 12, 12), fill=rgba(core))
    return image


def grain(base, dark, light, seed):
    """Wood and bark: long streaks down the texture."""
    rnd = random.Random(seed)
    image = Image.new("RGBA", (16, 16), rgba(base))
    draw = ImageDraw.Draw(image)
    for x in range(16):
        y = rnd.randrange(-6, 4)
        while y < 16:
            length = rnd.randrange(3, 9)
            tone = rnd.random()
            if tone < .62:
                draw.line((x, y, x, y + length), fill=rgba(dark if tone < .38 else light))
            y += length + rnd.randrange(1, 4)
    return image


def twisted(light, dark):
    """A rope: strands running askew."""
    image = Image.new("RGBA", (16, 16), rgba(light))
    for y in range(16):
        for x in range(16):
            if (x + y) % 4 == 0:
                image.putpixel((x, y), rgba(dark))
    return image


def picture(rows, colours):
    """Pixel art: one letter a pixel, '.' is empty. Alpha may follow the colour as a pair."""
    image = Image.new("RGBA", (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter != ".":
                colour = colours[letter]
                image.putpixel((x, y), rgba(*colour) if isinstance(colour, tuple) else rgba(colour))
    return image


def flame(seed, colours, wide=16, high=16, tongues=3):
    """A flame of pixels standing on the lower edge; {@code colours} go from its heart to its edge."""
    rnd = random.Random(seed)
    peaks = [(wide * (i + .5) / tongues + rnd.uniform(-1, 1), high * rnd.uniform(.55, 1), wide * rnd.uniform(.2, .3))
             for i in range(tongues)]
    peaks[tongues // 2] = (wide / 2 + rnd.uniform(-1, 1), high, wide * .3)
    image = Image.new("RGBA", (wide, high), (0, 0, 0, 0))
    for x in range(wide):
        top = max(tall * max(0, 1 - (abs(x + .5 - at) / half) ** 1.6) for at, tall, half in peaks)
        rim = min(x, wide - 1 - x)
        for up in range(min(high, round(top))):
            deep = min((top - up) / high * 1.7, (rim + 1) / wide * 3.4) + rnd.uniform(-.06, .06)
            step = min(len(colours) - 1, max(0, int((1 - deep) * len(colours))))
            image.putpixel((x, high - 1 - up), rgba(colours[step]))
    return image


def disc(size, paint):
    """A round picture: {@code paint(r, angle)} gives the colour at {@code r} from 0 in the middle to 1 at the rim."""
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    half = size / 2
    for y in range(size):
        for x in range(size):
            dx, dy = (x + .5 - half) / half, (y + .5 - half) / half
            colour = paint(math.hypot(dx, dy), math.atan2(dy, dx))
            if colour:
                image.putpixel((x, y), rgba(*colour) if isinstance(colour, tuple) else rgba(colour))
    return image


def faded(image, alpha):
    """The same picture, see-through: {@code alpha} from 0 to 255."""
    copy = image.copy()
    copy.putalpha(image.getchannel("A").point(lambda a: a * alpha // 255))
    return copy


# ---------------------------------------------------------------- boxes

def box(frm, to, texture, light=0, faces=FACES, uv=None, turn=None, tint=False, whole=False):
    """A box around the model origin. {@code whole} stretches the texture over every face."""
    if whole and not uv:
        uv = [0, 0, 16, 16]
    size = [to[i] - frm[i] for i in range(3)]
    sides = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
    out = {"from": [round(v + MIDDLE, 3) for v in frm], "to": [round(v + MIDDLE, 3) for v in to], "faces": {}}
    for face in faces:
        w, h = (min(16, max(1, size[axis])) for axis in sides[face])
        out["faces"][face] = {"uv": list(uv) if uv else [0, 0, round(w, 3), round(h, 3)], "texture": texture}
        if tint:
            out["faces"][face]["tintindex"] = 0
    if light:
        out["light_emission"] = light
    if turn:
        axis, angle, origin = turn
        out["rotation"] = {"axis": axis, "angle": angle, "origin": [v + MIDDLE for v in origin]}
    return out


def shine(frm, to, texture, **more):
    """A box that glows, its texture drawn whole on every face."""
    return box(frm, to, texture, light=15, whole=True, **more)


def ball(texture, half, light=0, tint=False):
    """A round lump of three crossed boxes."""
    long, short = half, half * .66
    whole = light > 0
    return [box((-a, -b, -c), (a, b, c), texture, light=light, tint=tint, whole=whole)
            for a, b, c in ((long, short, short), (short, long, short), (short, short, long))]


def card(texture, half, light=15, tint=False, uv=None):
    """A picture that stands and is seen from the front and the back; {@code half} is half its side, or both halves."""
    wide, high = half if isinstance(half, tuple) else (half, half)
    return box((-wide, -high, 0), (wide, high, 0), texture, light=light, faces=("north", "south"),
               uv=uv or [0, 0, 16, 16], tint=tint)


def sheet(texture, half, light=15, tint=False):
    """A picture that lies on the ground."""
    return box((-half, 0, -half), (half, 0, half), texture, light=light, faces=("up", "down"), uv=[0, 0, 16, 16],
               tint=tint)


def extruded(rows, pixel, depth, light=0, shift=(0, 0, 0)):
    """Pixel art cut out of a board: every letter is the texture of its pixels, '.' is a hole. The front is -z."""
    high, wide = len(rows), len(rows[0])
    taken = set()
    out = []
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter == "." or (x, y) in taken:
                continue
            long = 1
            while x + long < wide and row[x + long] == letter and (x + long, y) not in taken:
                long += 1
            tall = 1
            while y + tall < high and all(rows[y + tall][x + i] == letter and (x + i, y + tall) not in taken
                                          for i in range(long)):
                tall += 1
            taken.update((x + i, y + j) for i in range(long) for j in range(tall))
            # Seen from the front the east is on the left.
            right, top = (wide / 2 - x) * pixel, (high / 2 - y) * pixel
            frm, to = (right - long * pixel, top - tall * pixel, -depth / 2), (right, top, depth / 2)
            out.append(box([v + s for v, s in zip(frm, shift)], [v + s for v, s in zip(to, shift)], "#" + letter,
                           light=light))
    return out


def mirrored(elements):
    """The same boxes on the other side of the middle."""
    both = []
    for e in elements:
        both.append(e)
        twin = {**e, "from": [16 - e["to"][0], *e["from"][1:]], "to": [16 - e["from"][0], *e["to"][1:]]}
        if "rotation" in e:
            turn = e["rotation"]
            twin["rotation"] = {**turn, "angle": turn["angle"] if turn["axis"] == "x" else -turn["angle"],
                                "origin": [16 - turn["origin"][0], *turn["origin"][1:]]}
        both.append(twin)
    return both


def around(elements, angles):
    """Copies of the boxes turned about the y axis by each of the angles."""
    out = []
    for angle in angles:
        # A box can be turned by 45 degrees at most, so each copy starts from the nearest of the four sides.
        side = round(angle / 90)
        for e in elements:
            out.append(_turned(e, side % 4, angle - side * 90))
    return out


def ring(texture, radius, wide, high, light=0, steps=16, start=0, count=None, whole=False):
    """A ring lying around the y axis: {@code wide} from its inner to its outer edge."""
    step = 360 / steps
    half = radius * math.tan(math.radians(step / 2)) + wide * .12
    piece = box((-half, -high / 2, radius - wide / 2), (half, high / 2, radius + wide / 2), texture, light=light,
                whole=whole)
    return around([piece], [start + i * step for i in range(count or steps)])


def _turned(e, side, rest):
    """The box after {@code side} quarter turns about the y axis and {@code rest} degrees more."""
    x0, y0, z0 = (v - MIDDLE for v in e["from"])
    x1, y1, z1 = (v - MIDDLE for v in e["to"])
    names = ["south", "east", "north", "west"]
    faces = dict(e["faces"])
    for _ in range(side):
        x0, z0, x1, z1 = z0, -x1, z1, -x0
        faces = {(names[(names.index(f) + 1) % 4] if f in names else f): v for f, v in faces.items()}
    out = {**e, "from": [round(v + MIDDLE, 3) for v in (x0, y0, z0)],
           "to": [round(v + MIDDLE, 3) for v in (x1, y1, z1)], "faces": faces}
    if rest:
        out["rotation"] = {"axis": "y", "angle": rest, "origin": [MIDDLE, MIDDLE, MIDDLE]}
    return out


# How the steps of a fading model are called, and how much of it is left: what ShotKit.fading asks for.
FADING = {"": 255, "_1": 185, "_2": 120, "_3": 60}
