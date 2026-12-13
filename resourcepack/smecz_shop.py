"""The Smecz! shop (pl.mchosting.server.smecz.SmeczShop): a pictured icon for every ball trail,
point effect and pair of gloves, the gloves players hold in a match, and the shop window with its
picture header. The icons are drawn in smecz_art. Item models: mchosting:smecz/sklep/<name> (icons)
and mchosting:smecz/rekawice/<glove> (in the hand); names match BallEffect (lower case key).
"""
import math
import random

from PIL import Image, ImageDraw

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


# Transparent animation around the empty main arm. The offhand transform is mirrored by
# Minecraft when the client switches handedness. Keep the centre clear for the player's skin.
AURAS = {
    "ogniste": ("ff3a09", "ffca29", "fffaae"),
    "cieniste": ("6920be", "be62ff", "eed2ff"),
    "lodowe": ("2494ef", "72ebff", "ffffff"),
    "burzowe": ("285cff", "58dfff", "fff47b"),
    "kwiatowe": ("ea318a", "ffa7db", "ffef94"),
    "kosmiczne": ("5925ef", "fe66f8", "96ffff"),
    "zlote": ("fa8b0a", "ffdf44", "ffffbf"),
}


def aura_frame(key, frame):
    image = Image.new("RGBA", (64, 64))
    draw = ImageDraw.Draw(image)
    edge, fill, shine = map(rgb, AURAS[key])
    phase = math.tau * frame / 24
    for i in range(9):
        angle = phase + math.tau * i / 9
        radius = 23 + 3 * math.sin(phase * 2 + i)
        x = round(32 + radius * math.cos(angle))
        y = round(32 + radius * math.sin(angle) * 0.82)
        if i % 3:
            draw.rectangle((x, y, x + 1, y + 1), fill=fill if i % 2 else shine)
            continue
        if key == "burzowe":
            bend = 2 if (frame // 2 + i) % 2 else -2
            bolt = [(x+2,y-5), (x-2,y), (x+bend,y), (x-2,y+5)]
            draw.line(bolt, fill=edge, width=4)
            draw.line(bolt, fill=fill, width=2)
            draw.line(bolt, fill=shine)
        elif key == "ogniste":
            tip = round(2 * math.cos(phase * 3))
            draw.polygon([(x-3,y+1),(x+tip,y-6),(x+1,y-1),(x+3,y-3),(x+3,y+2),(x,y+4)], fill=edge)
            draw.polygon([(x-1,y+2),(x,y-2),(x+2,y+2)], fill=fill)
        elif key == "kwiatowe":
            for dx, dy in ((2,0),(-2,0),(0,2),(0,-2)):
                draw.rectangle((x+dx-1,y+dy-1,x+dx+1,y+dy+1),fill=fill)
            draw.point((x,y),fill=shine)
        else:
            size = round(3 + math.sin(phase*3 + i))
            draw.line((x-size,y,x+size,y),fill=edge,width=2)
            draw.line((x,y-size,x,y+size),fill=fill,width=2)
            draw.rectangle((x-1,y-1,x+1,y+1),fill=shine)
    return image


def build_auras(g):
    pose = {"translation": [-16, 4.4, 0]}
    for key in GLOVES:
        path = "smecz/aura/" + key
        sprite = Image.new("RGBA", (64, 64 * 24))
        for frame in range(24):
            sprite.paste(aura_frame(key, frame), (0, frame * 64))
        g.save(sprite, "textures", "item", path + ".png")
        g.write_json({"animation": {"frametime": 1}}, "textures", "item", path + ".png.mcmeta")
        texture = "mchosting:item/" + path
        face = {"texture": "#aura", "uv": [0, 0, 16, 16]}
        g.write_json({"textures": {"aura": texture, "particle": texture},
                      "display": {"firstperson_lefthand": pose, "firstperson_righthand": pose},
                      "elements": [{"from": [4, 4, 8], "to": [12, 12, 8], "shade": False,
                                    "light_emission": 15, "faces": {"north": face, "south": face}}]},
                     "models", "item", path + ".json")
        g.write_json({"model": {"type": "minecraft:select", "property": "minecraft:display_context",
                                "cases": [{"when": ["firstperson_lefthand", "firstperson_righthand"],
                                           "model": {"type": "minecraft:model", "model": texture}}],
                                "fallback": {"type": "minecraft:empty"}}},
                     "items", path + ".json")


def build(g):
    """Writes textures, models and item definitions into the pack (g = the generator module)."""
    build_auras(g)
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
