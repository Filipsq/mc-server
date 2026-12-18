"""The Smecz! shop (pl.mchosting.server.smecz.SmeczShop): a pictured icon for every ball trail,
point effect and pair of gloves, the gloves players hold in a match, and the shop window with its
picture header. The icons are drawn in smecz_art. Item models: mchosting:smecz/sklep/<name> (icons)
and mchosting:smecz/rekawice/<glove> (in the hand); names match BallEffect (lower case key).
"""
import math
import random

from PIL import Image, ImageChops, ImageDraw

# Keys in the order of BallEffect (lower case key), so every effect has a picture.
GLOVES = ["ogniste", "cieniste", "lodowe", "burzowe", "kwiatowe", "kosmiczne", "zlote"]
TRAILS = ["ogien", "serca", "iskry", "snieg", "nutki"]
POINTS = ["fajerwerki", "blyskawica", "konfetti", "wybuch"]


def rgb(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(4))


def icons():
    """Every picture by its item name, for the pack and for previews (drawn in smecz_art, 64x64)."""
    import smecz_art as art

    out = {
        "slad_ogien": art.trail_fire(), "slad_serca": art.trail_hearts(), "slad_iskry": art.trail_sparks(),
        "slad_snieg": art.trail_snow(), "slad_nutki": art.trail_notes(),
        "punkt_wybuch": art.point_blast(), "punkt_blyskawica": art.point_lightning(),
        "punkt_fajerwerki": art.point_fireworks(), "punkt_konfetti": art.point_confetti(),
        "rekawice_ogniste": art.fire_gloves(), "rekawice_cieniste": art.shadow_gloves(),
        "rekawice_lodowe": art.ice_gloves(), "rekawice_burzowe": art.storm_gloves(),
        "rekawice_kwiatowe": art.flower_gloves(), "rekawice_kosmiczne": art.space_gloves(),
        "rekawice_zlote": art.gold_gloves(), "rekawice_zwykle": art.plain_gloves(),
        "kat_slady": art.section_trails(), "kat_punkt": art.section_points(), "kat_rekawice": art.section_gloves(),
    }
    expected = (["slad_" + k for k in TRAILS] + ["punkt_" + k for k in POINTS]
                + ["rekawice_" + k for k in GLOVES])
    missing = [name for name in expected if name not in out]
    if missing:
        raise ValueError("no picture for " + ", ".join(missing))
    return out


# Empty skin arm, viewed through the offhand plane. Keep the centre transparent.
# Positions are in a 128 px frame, starting at the sleeve and ending on its other side.
SIZE, FRAMES = 128, 32
RIM = [(35, 108), (32, 56), (56, 41), (90, 60), (113, 104)]
PALETTES = {
    "ogniste": ("ff3d06", "ffac09", "fff8af"),
    "cieniste": ("491396", "ab43ff", "f9beff"),
    "lodowe": ("147aff", "47e5ff", "faffff"),
    "burzowe": ("2637ff", "08bcff", "fffdaa"),
    "kwiatowe": ("fe177d", "ff85bc", "fff8ad"),
    "kosmiczne": ("5715fc", "ff58de", "8ffaff"),
    "zlote": ("f87500", "ffce20", "fffde4"),
}


def contour(t, offset=0):
    """Sample by distance along the hand, with smooth outward normals at the knuckles."""
    normals = [(-1, 0), (-.88, -.48), (0, -1), (.73, -.68), (.9, -.43)]
    for i, length in enumerate((52, 28, 39, 50)):
        if t <= length or i == 3:
            u = t / length
            return tuple((1-u)*(a + offset*c) + u*(b + offset*d)
                         for a, b, c, d in zip(RIM[i], RIM[i+1], normals[i], normals[i+1]))
        t -= length


def aura_frame(key, frame):
    from PIL import ImageFilter
    phase = math.tau * frame / FRAMES
    edge, fill, shine = map(rgb, PALETTES[key])
    core = Image.new("RGBA", (SIZE, SIZE))
    d = ImageDraw.Draw(core)
    sin, cos = math.sin, math.cos

    # A continuous bright seam, with a second thread that peels away from the first.
    for strand in range(2):
        points = []
        for t in range(169):
            wave = sin(t*.16 - phase*2 + strand) + .5*sin(t*.31 + phase*3)
            distance = -.5 + .55*wave if not strand else 2.5 + 1.65*wave
            if key == "burzowe":
                distance += 2.6*sin((t//5)*27 + phase*4)
            points.append(contour(t, distance))
        d.line(points, fill if not strand else edge, width=5 if not strand else 3, joint="curve")
        d.line(points, shine if not strand else fill, width=2 if not strand else 1)

    for i in range(15):
        p = phase + 2.4*i
        t = 14 + i*10 + 3*sin(p)
        x, y = contour(t, 1)
        side = -1 if t < 80 else 1
        length = (11 + 6*sin(2*p) + 4*cos(3*p)) * (1.45 if 48 < t < 116 else 1)
        if key in ("ogniste", "cieniste"):
            smoke = key == "cieniste"
            curve = []
            for j in range(21):
                u = j/20
                curl = sin(8*u - 2*phase + i) * (3 if smoke else 1.9)
                dx = side * (u*6 + curl + (5*sin(u*5) if smoke else 0))
                curve.append((x + dx, y - length*u))
            for width, color, end in [(5, edge, 20), (3.5, fill, 17), (1.7, shine, 12)]:
                d.polygon([(a + sign*width*(1-j/end), b)
                           for sign in (-1, 1)
                           for j in (range(end+1) if sign == -1 else range(end, -1, -1))
                           for a, b in [curve[j]]], color)
        elif key == "lodowe":
            tip = (x + side*length*.58, y - length)
            d.polygon([(x-4, y-2), tip, (x+4, y), (x, y+3)], fill)
            d.polygon([(x-4, y-2), tip, (x, y+3)], edge)
            d.line([(x, y+2), tip, (x+4, y)], shine)
        elif key == "burzowe" and i % 2:
            tip = (x + side*length*.9, y - length)
            bolt = [(x,y), (x+side*9,y-length*.6), (x+side*4,y-length*.44), tip]
            d.line(bolt, fill, 4)
            d.line(bolt, shine, 2)
        elif key == "kwiatowe":
            x, y = contour(t, 5 + 2*sin(p))
            if i % 2:
                for k in range(5):
                    a = phase + k*math.tau/5
                    cx, cy = x+4*cos(a), y+4*sin(a)
                    d.ellipse((cx-2,cy-2,cx+2,cy+2), ("#fff2fa" if k%2 else fill))
                d.ellipse((x-2,y-2,x+2,y+2), shine)
            else:
                d.polygon([(x,y+3),(x+side*6,y-2),(x+side*7,y-7),(x,y-3)], "#78f7a5")
        elif key == "zlote":
            x, y = contour(t, 9 + 3*sin(p))
            w = 1 + 3*abs(sin(p))
            d.polygon([(x,y-6),(x+w,y),(x,y+6),(x-w,y)], shine)
            d.line([(x,y-3),(x,y+3)], fill, 2)
        elif key == "kosmiczne":
            x, y = contour(t, 10 + 6*sin(p))
            d.line((x-3,y,x+3,y), shine)
            d.line((x,y-4,x,y+4), shine)
            d.point((x,y), "white")

    # Floating embers, snow motes or orbiting stars follow the rim instead of the camera.
    for i in range(10):
        age = (frame/FRAMES + i*.381966) % 1
        x, y = contour(20 + 14*i + 4*sin(phase + i), 3 + 6*age)
        y -= 13*age
        size = round(2*sin(math.pi*age))
        if not size:
            continue
        if key in ("kosmiczne", "zlote", "lodowe"):
            d.line((x-size, y, x+size, y), shine)
            d.line((x, y-size-1, x, y+size+1), shine)
        else:
            d.line((x, y, x+1, y-size), fill, size)

    # Fit the cuff between the two sleeve edges at both ends of the wave.
    for j in range(2 if key in ("kosmiczne", "cieniste") else 1):
        ribbon = []
        for n in range(73):
            u = n/72
            y = 77 + 11*u + 7*sin(4*u + phase + j*math.pi)
            if key == "burzowe":
                y += 3*sin((n//7)*15 + phase*4)
            if key == "ogniste":
                y += 2*sin(12*u - phase*2)
            left, _ = contour(108-y, 0)
            right, _ = contour(119 + (y-60)*50/44, 0)
            ribbon.append((left + (right-left)*u, y))
        d.line(ribbon, fill, width=3)
        d.line(ribbon, shine, width=1)
        if key == "kosmiczne":
            x, y = ribbon[round(36 + 34*sin(phase + j*math.pi))]
            d.ellipse((x-3, y-3, x+3, y+3), shine)
    # Pack the glow into the sprite so it also works without client shaders.
    alpha = core.getchannel("A")
    # Map brightness to a smooth ramp with a warm centre and a saturated outer edge.
    broad = alpha.filter(ImageFilter.GaussianBlur(6))
    hot = alpha.filter(ImageFilter.GaussianBlur(2))
    intensity = ImageChops.add(broad, hot, scale=1.1).point(lambda v: min(224, 4*round(v/4)))
    ramp = [mix(edge, fill, (v/255)**1.6) for v in range(256)]
    result = Image.merge("RGBA", [intensity.point(list(channel)) for channel in zip(*ramp)][:3] + [intensity])
    result = Image.alpha_composite(result, core)
    # Fade out before the sprite border, even when the arm bobs during a sprint.
    fade = Image.new("L", core.size)
    mask = ImageDraw.Draw(fade)
    for j in range(16):
        mask.rectangle((j//2, j//2, SIZE-1-j//2, SIZE-15-2*j), fill=j*17)
    result.putalpha(ImageChops.multiply(fade, result.getchannel("A")))
    return result


def build_auras(g):
    pose = {"translation": [-17.3, 3.0, 0]}
    for key in GLOVES:
        path = "smecz/aura/" + key
        sprite = Image.new("RGBA", (SIZE, SIZE * FRAMES))
        for frame in range(FRAMES):
            sprite.paste(aura_frame(key, frame), (0, frame * SIZE))
        g.save(sprite, "textures", "item", path + ".png")
        g.write_json({"animation": {"frametime": 1}}, "textures", "item", path + ".png.mcmeta")
        texture = "mchosting:item/" + path
        # The client reflects the translation for the left hand, but not the UVs.
        cases = []
        for hand, mirrored in (("lefthand", False), ("righthand", True)):
            suffix = "_left_arm" if mirrored else ""
            face = {"texture": "#aura", "uv": [16, 0, 0, 16] if mirrored else [0, 0, 16, 16]}
            context = "firstperson_" + hand
            g.write_json({"textures": {"aura": texture, "particle": texture},
                          "display": {context: pose},
                          "elements": [{"from": [2.875, 2.875, 8], "to": [13.125, 13.125, 8],
                                        "shade": False, "light_emission": 15,
                                        "faces": {"north": face, "south": face}}]},
                         "models", "item", path + suffix + ".json")
            cases.append({"when": context, "model": {"type": "minecraft:model", "model": texture + suffix}})
        # In the inventory the offhand slot shows the glove itself, so players see where it is.
        cases.append({"when": "gui", "model": {"type": "minecraft:model",
                                               "model": "mchosting:item/smecz/sklep/rekawice_" + key}})
        g.write_json({"model": {"type": "minecraft:select", "property": "minecraft:display_context",
                                "cases": cases, "fallback": {"type": "minecraft:empty"}}},
                     "items", path + ".json")


def build(g):
    """Writes textures, models and item definitions into the pack (g = the generator module)."""
    build_auras(g)
    jerseys(g)
    for name, image in icons().items():
        g.save(image, "textures", "item", "smecz", "sklep", name + ".png")
        g.model("minecraft:item/generated", "mchosting:item/smecz/sklep/" + name, "smecz", "sklep", name)
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/smecz/sklep/" + name}},
                     "items", "smecz", "sklep", name + ".json")
    # Keep the control visible in the inventory only. The client draws the empty skin arm.
    for key in GLOVES + ["zwykle"]:
        g.write_json({"model": {"type": "minecraft:select", "property": "minecraft:display_context",
                                "cases": [{"when": "gui", "model": {"type": "minecraft:model",
                                           "model": "mchosting:item/smecz/sklep/rekawice_" + key}}],
                                "fallback": {"type": "minecraft:empty"}}},
                     "items", "smecz", "rekawice", key + ".json")


def window_background(g, title, accent):
    """The shop window (WINDOWS entry smecz_sklep): the normal window with a sunset beach header,
    a big shaded ball and sparkles instead of a subtitle, and a coloured mark for each section row."""
    image = g.window_background(title, "", accent)
    Z = image.size[0] // 176
    W, H = 176, 34
    K = 8  # the header is drawn this many times larger, then scaled down smoothly
    s = lambda v: round(v * K)
    head = Image.new("RGBA", (W * K, H * K))
    px_sky = [rgb("#ff9a3c"), rgb("#ff5a7a"), rgb("#8a3ad0"), rgb("#2a1a5a")]
    hd = ImageDraw.Draw(head)
    for x in range(W * K):  # a sunset from the bright left (behind the title) to deep purple on the right
        t = x / (W * K)
        seg = min(2, int(t * 3))
        hd.line((x, 0, x, H * K), fill=mix(px_sky[seg], px_sky[seg + 1], t * 3 - seg))
    shade = Image.new("RGBA", head.size)
    sd = ImageDraw.Draw(shade)
    for y in range(H * K):  # darker towards the bottom, so the title stands out
        sd.line((0, y, W * K, y), fill=(20, 10, 30, round(120 * (y / (H * K)) ** 1.6)))
    head.alpha_composite(shade)
    # The setting sun with soft rays behind the ball.
    from PIL import ImageFilter

    sun = Image.new("L", head.size, 0)
    ImageDraw.Draw(sun).ellipse((s(118), s(-6), s(170), s(46)), fill=200)
    glow_layer = Image.new("RGBA", head.size, (255, 220, 140, 255))
    glow_layer.putalpha(sun.filter(ImageFilter.GaussianBlur(s(7))))
    head.alpha_composite(glow_layer)
    # Sand dunes along the bottom edge.
    dunes = ImageDraw.Draw(head)
    dunes.ellipse((s(-20), s(27), s(80), s(50)), fill=rgb("#e8b25a"))
    dunes.ellipse((s(60), s(29), s(190), s(52)), fill=rgb("#d89a48"))
    dunes.ellipse((s(130), s(26), s(200), s(48)), fill=rgb("#f0c070"))
    # Sparkles and the ball with its motion streaks.
    rnd = random.Random(9)
    for _ in range(14):
        x, y, r = rnd.uniform(70, 172), rnd.uniform(3, 24), rnd.uniform(0.6, 1.5)
        pts = []
        for k in range(8):
            a = math.pi * k / 4
            rr = r * (2.2 if k % 2 == 0 else 0.5)
            pts.append((s(x + math.cos(a) * rr), s(y + math.sin(a) * rr)))
        dunes.polygon(pts, fill=(255, 250, 230, 210))
    for k, (dy, length) in enumerate(((-4, 26), (0, 34), (4, 24))):
        for step in range(length):
            t = step / length
            x = 130 - 7 - step
            y = 15 + dy + step * 0.28
            r = 1.1 * (1 - t)
            dunes.ellipse((s(x - r), s(y - r), s(x + r), s(y + r)), fill=(255, 255, 255, round(170 * (1 - t))))
    ball_art(head, s(140), s(15), s(10))
    head = head.resize((W * Z, H * Z), Image.LANCZOS)
    mask = Image.new("L", head.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((Z, Z, W * Z - 2 * Z, H * Z + 6 * Z), radius=5 * Z, fill=255)
    image.paste(head, (0, 0), mask)
    d = ImageDraw.Draw(image)
    d.line((6 * Z, H * Z, (W - 6) * Z, H * Z), fill=rgb("#ffcf7a"), width=Z)
    f = g.font(14 * Z)
    d.text((8 * Z, 7 * Z), title, font=f, fill=(255, 255, 255, 255), stroke_width=Z,
           stroke_fill=(60, 16, 40, 255))
    # A coloured mark for each section: trails, point effects, gloves (rows 1, 2 and 3).
    for row, color in ((1, "#ff8a2b"), (2, "#ff4f6a"), (3, "#a070ff")):
        y = 17 + 18 * row
        d.rounded_rectangle((5 * Z, (y + 2) * Z, round(6.5 * Z), (y + 16) * Z), radius=Z, fill=rgb(color))
        d.rounded_rectangle((8 * Z, (y + 1) * Z + 1, 24 * Z, (y + 17) * Z - 2), radius=3 * Z,
                            fill=mix(rgb(color), (34, 37, 45, 255), 0.55))
    return image


def ball_art(image, cx, cy, r):
    """A shaded volleyball (white, blue and yellow panels) drawn into a big picture."""
    from PIL import ImageChops, ImageFilter

    m = Image.new("L", image.size, 0)
    ImageDraw.Draw(m).ellipse((cx - r, cy - r, cx + r, cy + r), fill=255)
    ball = Image.new("RGBA", image.size)
    bd = ImageDraw.Draw(ball)
    bd.ellipse((cx - r, cy - r, cx + r, cy + r), fill=rgb("#fbfbf6"))
    # Curved panels like a real volleyball: a blue band and a yellow band, white between, thin seams.
    seam = max(2, r // 16)
    for box, start, end, color in (((cx - r * 2.1, cy - r * 0.2, cx + r * 0.5, cy + r * 2.4), 270, 360, "#2f7af0"),
                                   ((cx - r * 0.4, cy - r * 2.3, cx + r * 2.2, cy + r * 0.3), 90, 180, "#ffc81f")):
        bd.arc(box, start - 30, end + 30, fill=rgb(color), width=round(r * 0.42))
        bd.arc(box, start - 30, end + 30, fill=(60, 70, 100, 255), width=seam)
        inner = (box[0] + r * 0.42, box[1] + r * 0.42, box[2] - r * 0.42, box[3] - r * 0.42)
        bd.arc(inner, start - 30, end + 30, fill=(60, 70, 100, 255), width=seam)
    bd.arc((cx - r * 1.2, cy - r * 3.0, cx + r * 3.0, cy + r * 1.2), 120, 175, fill=(60, 70, 100, 255), width=seam)
    edge = ImageChops.subtract(m, m.filter(ImageFilter.GaussianBlur(r // 3))).point(lambda v: min(255, v * 2))
    dark = Image.new("RGBA", image.size, (30, 20, 60, 255))
    dark.putalpha(edge)
    ball.alpha_composite(dark)
    light = Image.new("L", image.size, 0)
    ImageDraw.Draw(light).ellipse((cx - r * 0.65, cy - r * 0.75, cx - r * 0.05, cy - r * 0.3), fill=220)
    shine = Image.new("RGBA", image.size, (255, 255, 255, 255))
    shine.putalpha(ImageChops.multiply(light.filter(ImageFilter.GaussianBlur(r // 6)), m))
    ball.alpha_composite(shine)
    ball.putalpha(ImageChops.multiply(ball.getchannel("A"), m))
    outline = Image.new("RGBA", image.size)
    ImageDraw.Draw(outline).ellipse((cx - r, cy - r, cx + r, cy + r), outline=(40, 20, 50, 255), width=max(2, r // 9))
    image.alpha_composite(ball)
    image.alpha_composite(outline)


# Two equipment layers keep the number readable on both light and dark dyed jerseys.
DIGITS = (
    "111101101101111", "010110010010111", "111001111100111", "111001111001111",
    "101101111001001", "111100111001111", "111100111101111", "111001010010010",
    "111101111101111", "111101111001111",
)


def jerseys(g):
    """Humanoid armor UV, drawn at 4x resolution. Jersey.java selects the number."""
    base = Image.new("RGBA", (256, 128))
    d = ImageDraw.Draw(base)
    # Torso, shoulder tops and short sleeves.
    d.rectangle((64, 64, 159, 111), fill="#ffffff")
    d.rectangle((160, 64, 223, 98), fill="#ffffff")
    for x in (64, 112):
        d.rectangle((x, 80, x+15, 111), fill="#b5bdcc")
    d.rectangle((64, 106, 159, 111), fill="#d2d7e3")
    g.save(base, "textures", "entity", "equipment", "humanoid", "smecz", "jersey.png")

    for number in range(100):
        overlay = Image.new("RGBA", base.size)
        pen = ImageDraw.Draw(overlay)
        for y in (95, 98):
            pen.line((160, y, 223, y), fill="#ffffff", width=2)
        pen.rectangle((64, 108, 159, 109), fill="#ffffff")
        for x in (80, 128):  # Chest and back.
            pen.rectangle((x+10, 80, x+21, 81), fill="#152339")
            pen.rectangle((x+12, 82, x+19, 83), fill="#ffffff")
            for offset, digit in zip((6, 18), divmod(number, 10)):
                for i, bit in enumerate(DIGITS[digit]):
                    if bit == "1":
                        dx, dy = x+offset+3*(i % 3), 87+3*(i//3)
                        pen.rectangle((dx-1, dy-1, dx+3, dy+3), fill="#152339")
            for offset, digit in zip((6, 18), divmod(number, 10)):
                for i, bit in enumerate(DIGITS[digit]):
                    if bit == "1":
                        dx, dy = x+offset+3*(i % 3), 87+3*(i//3)
                        pen.rectangle((dx, dy, dx+2, dy+2), fill="#ffffff")
        name = "koszulka_" + str(number)
        g.save(overlay, "textures", "entity", "equipment", "humanoid", "smecz", name + ".png")
        g.write_json({"layers": {"humanoid": [
            {"texture": "mchosting:smecz/jersey", "dyeable": {"color_when_undyed": 16777215}},
            {"texture": "mchosting:smecz/" + name},
        ]}}, "equipment", "smecz", name + ".json")
