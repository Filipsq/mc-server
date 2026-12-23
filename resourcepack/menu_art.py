"""Illustrated chest panels at two texture pixels per Minecraft GUI pixel."""
import math
import random

from PIL import Image, ImageDraw, ImageFilter, ImageOps

import tiles3d
from voxels import Scene

# Panel lighting, highlight and illustration.
THEMES = {
    "glowne": ("164967", "52ffc0", "lis"),
    "bronie": ("852246", "ffb434", "bow"),
    "ulepszenia": ("313197", "46efff", "up"),
    "tarcze": ("902138", "ff7540", "target"),
    "podroz": ("1543a2", "34efef", "island"),
    "odrodzenie": ("5417aa", "ff77ee", "star"),
    "odrodzenie_pytanie": ("6e2347", "ff9454", "star"),
    "skrzynki": ("6124a0", "ffc647", "chest"),
    "slady": ("22247e", "45cfff", "trail"),
    "profil": ("924314", "ffd557", "crown"),
    "aury": ("5222a5", "f75aff", "aura"),
    "peleryny": ("16327b", "5aafff", "cape"),
    "ozdoby": ("951d55", "ff88c8", "crown"),
    "pety": ("046569", "62f7c1", "kot"),
    "latajace": ("47329b", "99aaff", "papuga"),
    "zestawy": ("53298b", "fe96ff", "cape"),
    "znajomi": ("154586", "48e4ff", "friends"),
    "zaproszenia": ("2846a2", "92bfff", "mail"),
    "zapros": ("08656b", "56ffbc", "friends"),
    "usun": ("821844", "ff7872", "mail"),
    "zagroda": ("165445", "60ff9e", "lis"),
    "druzyna": ("502597", "d789ff", "panda"),
    "smecz_sklep": ("922251", "ffad41", "ball"),
    "bankier": ("784019", "ffd246", "coins"),
    "kompas": ("0d5a70", "56ecff", "compass"),
    "handel": ("124f64", "47efdf", "coins"),
    "kolo": ("552591", "ffae49", "star"),
    "smecz_mecz": ("1a4c99", "ffbb39", "ball"),
    "glowa": ("8a3a14", "ffc857", "crown"),
    "rekawice": ("8a2412", "ff9a3a", "star"),
    "buty": ("14508a", "6ad4ff", "star"),
    "sklepy_gier": ("6124a0", "ffc647", "chest"),
    "mieszalnik": ("4a1c8c", "e08cff", "mixer"),
    "mieszalnik_wynik": ("4a1c8c", "e08cff", "mixer"),
    "kuznia": ("7a3a0c", "ffd24a", "anvil"),
    "kuznia_mlot": ("7a3a0c", "ffd24a", "anvil"),
    "zlobek": ("14613a", "8dffa8", "nursery"),
    "zlobek_czas": ("14613a", "8dffa8", "nursery"),
    "sklep": ("481785", "ee7cff", "crown"),
    "menu": ("19376b", "4ccfff", "island"),
}


def illustration(g, kind):
    if kind in g.ANIMALS:
        shape, *colors = g.ANIMALS[kind]
        sprite = g.animal_figure(shape, colors)
        return sprite.crop(sprite.getbbox())
    if kind == "bow":
        sprite = g.draw_bow("#fff776", "#ff5425", 1, "fire", 3)
        return sprite.crop(sprite.getbbox())
    scene = Scene()
    box = scene.box
    gold, yellow, dark = "#ffab19", "#fff586", "#42154d"
    if kind == "island":
        tiles3d.island(scene, 10, 8, "#78d938")
        tiles3d.tree(scene, 1, 1, 1, "#3abe54")
        box(6, 3, 1, 1, 1, 7, "#fffcea")
        box(7, 3, 6, 4, 1, 2, "#ff254d")
        box(6, 5, -4, 2, 1, 5, "#4bfaff")
    elif kind in ("friends", "cape", "aura"):
        tiles3d.person(scene, 0, 0, 0, "#27c0ff")
        if kind == "friends":
            tiles3d.person(scene, 4, 0, 0, "#f86b32", hair="#ffb331")
        elif kind == "cape":
            for i in range(6):
                box(1+i, 0, 6-i, 3, 1, 1, gold if i == 4 else "#f22553")
        else:
            for i in range(20):
                box(round(4*math.cos(i)), round(4*math.sin(i)), i//3, 1, 1, 1,
                    "#58ffff" if i%2 else "#ff6dff", glow=True)
    elif kind == "mixer":
        # A dark cauldron full of glowing brew, with bubbles rising and an animal's ear poking out.
        box(1, 1, 0, 8, 6, 1, "#2a2140")
        for z in range(1, 6):
            box(0, 0, z, 10, 8, 1, "#3a2d58" if z % 2 else "#463670")
        for x in range(1, 9):
            for y in range(1, 7):
                box(x, y, 5, 1, 1, 1, "#c95cff" if (x + y) % 3 else "#ff9df2", glow=True)
        box(0, 0, 6, 10, 1, 1, "#6a54a8")
        box(0, 7, 6, 10, 1, 1, "#6a54a8")
        box(0, 0, 6, 1, 8, 1, "#6a54a8")
        box(9, 0, 6, 1, 8, 1, "#6a54a8")
        for x, y, z in ((3, 3, 8), (6, 2, 10), (4, 5, 12), (7, 5, 9)):
            box(x, y, z, 1, 1, 1, "#ffb8ff", glow=True)
        box(-1, 3, 3, 1, 2, 1, gold)
        box(10, 3, 3, 1, 2, 1, gold)
    elif kind == "anvil":
        # A golden anvil, a big hammer over it and sparks.
        box(1, 0, 0, 9, 5, 2, "#b56a08")
        box(3, 1, 2, 5, 3, 2, "#d98a10")
        box(0, 0, 4, 12, 5, 3, gold)
        box(0, 0, 6, 12, 5, 1, yellow)
        box(-2, 1, 5, 2, 3, 1, gold)
        for i in range(7):
            box(5 + i, 2, 9 + i, 1, 1, 1, "#8a4a1c")
        box(2, 1, 8, 4, 3, 4, "#9aa6b8")
        box(2, 1, 11, 4, 3, 1, "#e2ebf5")
        for x, y, z in ((0, 2, 9), (7, 0, 8), (9, 4, 9), (-1, 4, 11), (8, 2, 12)):
            box(x, y, z, 1, 1, 1, "#fff6a8", glow=True)
    elif kind == "nursery":
        # A keeper with a little animal on a bed of hay, and a heart over them.
        box(-3, -2, 0, 12, 7, 1, "#e8c64a", jitter=0.25)
        tiles3d.person(scene, 5, 0, 1, "#3ad27a", arm="front")
        box(-1, 0, 1, 4, 3, 2, "#fff4e0")
        box(-2, 0, 2, 2, 3, 2, "#fff4e0")
        box(-2, 0, 4, 1, 1, 1, "#ffb0c0")
        box(-2, 2, 4, 1, 1, 1, "#ffb0c0")
        box(-3, 1, 2, 1, 1, 1, "#ff8aa0")
        box(-1, 0, 0, 1, 1, 1, "#d8c8a8")
        box(2, 0, 0, 1, 1, 1, "#d8c8a8")
        for x, z in ((0, 9), (2, 9), (-1, 10), (0, 10), (1, 10), (2, 10), (3, 10), (0, 11), (2, 11), (0, 8),
                     (1, 8), (2, 8), (1, 7)):
            box(x, 1, z, 1, 1, 1, "#ff4a6a", glow=True)
    elif kind == "ball":
        for x in range(-4, 5):
            for y in range(-4, 5):
                for z in range(-4, 5):
                    if 14 <= x*x+y*y+z*z <= 21:
                        box(x, y, z, 1, 1, 1, ("#fffde4", "#2976ff", "#ffba1e")[(x+abs(z)+y)//3%3])
    elif kind == "target":
        for n, color in enumerate(("#882035", "#ffffff", "#ff2844", "#ffffff", "#ff2844")):
            box(n, n, n, 11-2*n, 1, 11-2*n, color)
    elif kind == "compass":
        # A round compass lying open: a golden rim, a dark dial and a needle that glows at one end.
        for x in range(-6, 7):
            for y in range(-6, 7):
                far = math.hypot(x, y)
                if far <= 6.4:
                    box(x, y, 0, 1, 1, 1, "#8a5a10")
                    box(x, y, 1, 1, 1, 2 if far > 4.9 else 1, gold if far > 4.9 else "#143a5c")
        for x, y in ((-4, 4), (4, -4), (4, 4), (-4, -4)):
            box(x, y, 3, 1, 1, 1, yellow)
        for i in range(1, 5):
            box(0, -i, 2, 1, 1, 2, "#ff3d5a", glow=True)
            box(0, i, 2, 1, 1, 2, "#f4fbff")
            if i < 3:
                box(1, -i, 2, 1, 1, 1, "#ff3d5a", glow=True)
                box(-1, i, 2, 1, 1, 1, "#f4fbff")
        box(0, 0, 2, 1, 1, 3, "#56ecff", glow=True)
    elif kind == "chest":
        box(0, 0, 0, 10, 6, 7, "#983ccd")
        box(0, 0, 4, 10, 7, 1, dark)
        for x in (0, 8):
            box(x, 0, 0, 2, 7, 8, gold)
        box(4, 6, 3, 2, 2, 3, yellow)
    elif kind == "coins":
        for x, h in ((0, 3), (4, 5), (7, 2)):
            for i in range(h):
                box(x, 0, 2*i, 4, 4, 1, "#db6500")
                box(x, 0, 2*i+1, 4, 4, 1, yellow)
    elif kind == "crown":
        box(0, 0, 0, 11, 5, 3, gold)
        for i in (0, 5, 10):
            box(i, 3, 3, 1, 2, 3 if i != 5 else 5, yellow)
        box(4, 5, 1, 3, 1, 3, "#4beeff")
        box(5, 6, 3, 1, 1, 1, "#ffffff")
    elif kind == "mail":
        box(0, 0, 0, 11, 2, 7, "#fff8d5")
        for i in range(11):
            box(i, 2, 1+abs(i-5), 1, 1, 1, "#ff835b")
        box(4, 3, 1, 3, 1, 3, "#ff284c")
    else:
        for i in range(-5, 6):
            width = (5-abs(i)) if kind == "up" else (5//(abs(i)+1))
            if kind == "up":
                width = 5-i if i >= 0 else 1
            box(5-width, 0, 5+i, 1+width*2, 2, 1, "#59ffff" if kind == "up" else gold)
        box(4, 2, 4, 3, 1, 3, "#ffffff")
        if kind == "trail":
            for i in range(3):
                box(-6+i, 0, 1+2*i, 7, 1, 1, "#78ffff")
    return scene.render(7)[0]


def stamp(image, art, cx, cy, width, height):
    art = ImageOps.contain(art, (width, height), Image.Resampling.LANCZOS)
    x, y = round(cx-art.width/2), round(cy-art.height/2)
    mask = Image.new("L", image.size)
    mask.paste(art.getchannel("A"), (x, y))
    image.paste("#140c32", (0, 0, *image.size), mask.filter(ImageFilter.MaxFilter(5)))
    image.alpha_composite(art, (x, y))


def banner(g, key, title, subtitle, width=344):
    base, accent, kind = THEMES[key]
    compact = subtitle is None
    h = 28 if compact else 64
    bg, light = g.hexrgb(base), g.hexrgb(accent)
    panel = Image.new("RGBA", (width, h))
    d = ImageDraw.Draw(panel)
    for y in range(h):
        d.line((0, y, width, y), fill=g.mix(bg, (16, 11, 44, 255), y/h*0.78))
    cx = width - (104 if key in ("zagroda", "druzyna") else 35 if compact else 55)
    for i in range(16):
        angle = math.pi*i/8
        pts = [(cx, h//2)] + [(cx+width*math.cos(t), h//2+width*math.sin(t)) for t in (angle, angle+0.14)]
        d.polygon(pts, fill=g.mix(bg, light, 0.26))
    d.polygon([(0, 0), (cx-31, 0), (cx-64, h), (0, h)], fill=g.mix(bg, (8, 8, 35, 255), 0.42))
    for j in range(2):
        x = cx-31+j*9
        d.polygon([(x,0),(x+4,0),(x-29,h),(x-33,h)], fill=light)
    rng = random.Random(key)
    for _ in range(15):
        x, y = rng.randrange(cx-38, min(width,cx+44)), rng.randrange(3,h-2)
        d.line((x-2,y,x+2,y),fill="white")
        d.line((x,y-2,x,y+2),fill="white")
    d.line((0,h-2,width,h-2), fill=light,width=2)
    stamp(panel, illustration(g,kind), cx+4, h//2, 72, h-5)
    if key in ("zagroda", "druzyna"):
        d.rounded_rectangle((260,2,338,25),radius=6,fill="#0b1329",outline=light)
    for label, y, size, color in [(title, h//2 if compact else 21, 18 if compact else 24, "white"),
                                  (subtitle, 47, 13, g.mix(light,(255,255,255,255),0.72))]:
        if not label:
            continue
        f = g.font(size)
        while f.getlength(label) > cx-78:
            f = g.font(f.size-1)
        d.text((12,y+2),label,font=f,anchor="lm",fill="#09081d",stroke_width=2,stroke_fill="#09081d")
        d.text((12,y),label,font=f,anchor="lm",fill=color,stroke_width=1,stroke_fill="#09081d")
    return panel


# Only paint the active cells in sparse menus. All item hitboxes remain aligned to the chest.
CELLS = {
    "bronie": {10+i//7*9+i%7 for i in range(22)} | {49},
    "glowne": {20,22,24,29,31,33,39,41,49},
    "ulepszenia": {27,29,31,33,35,49},
    "bankier": {13,27,29,31,33,35,40,49},
    "kompas": {18,20,22,24,26,38,40,42,49},
    "podroz": {10+i//7*9+i%7 for i in range(16)} | {49},
    "odrodzenie": set(range(9,18)) | set(range(20,27)) | {31,49} | set(range(37,44)),
    "tarcze": set(range(10,17)) | set(range(19,26)) | {29,30,32,33,49},
    "smecz_mecz": {4,10,11,12,14,15,16,22},
    "kuznia_mlot": {13,20,22,24,38,40,42},
    "zlobek": {11,13,15} | set(range(18,54)),
    "zlobek_czas": {13,29,31,33,49},
    "mieszalnik_wynik": {29,31,33,49,53},
}


# Buttons in their own colour: everywhere the colour of the window they lead to.
COLOURS = {
    "glowne": {20: "ffab45", 22: "37ecff", 24: "ff5859", 29: "9fff46", 31: "28ef9e", 33: "c493ff", 39: "ff60b6",
               41: "ffde57", 49: "ff5555"},
    "kompas": {18: "ffb434", 20: "46efff", 22: "ff7540", 24: "60ff9e", 26: "ffd246", 38: "9fff46", 40: "ffe98a",
               42: "d789ff", 49: "ff5555"},
}


def compass_rose(g, d, cx, cy, radius, faint, strong):
    """The dial of a compass behind the buttons: rings, ticks and a star with four long points."""
    for r, width in ((radius, 3), (radius-8, 1), (radius*0.42, 1)):
        d.ellipse((cx-r,cy-r,cx+r,cy+r), outline=faint, width=width)
    for i in range(48):
        turn = math.pi*i/24
        inner = radius-(18 if i%12 == 0 else 13 if i%4 == 0 else 6)
        d.line((cx+math.cos(turn)*inner,cy+math.sin(turn)*inner,cx+math.cos(turn)*radius,cy+math.sin(turn)*radius),
               fill=faint, width=2 if i%4 == 0 else 1)
    for start, length in ((math.pi/4, radius*0.5), (0, radius*0.82)):
        for i in range(4):
            turn = start+math.pi*i/2
            tip = (cx+math.cos(turn)*length, cy+math.sin(turn)*length)
            for side, fill in ((-1, faint), (1, strong)):
                foot = turn+side*math.pi/4
                d.polygon([(cx,cy), tip, (cx+math.cos(foot)*radius*0.13, cy+math.sin(foot)*radius*0.13)], fill=fill)


def special_button(g, d, x, y, colour, ink):
    """A button that stands out: a bright double frame with an arrow to each side."""
    edge = g.hexrgb(colour)
    d.rounded_rectangle((x-1,y-1,x+34,y+34),radius=7,fill=g.mix(ink,edge,0.34),outline=edge,width=2)
    d.rounded_rectangle((x+3,y+3,x+30,y+30),radius=4,outline=g.mix(ink,edge,0.62),width=1)
    for side, start in ((-1, x-6), (1, x+39)):
        for i, part in enumerate((1, 0.6, 0.3)):
            tip = start+side*(5+8*i)
            d.line([(tip-side*5,y+9),(tip,y+16.5),(tip-side*5,y+24)], fill=g.mix(ink,edge,part), width=3, joint="curve")


def caption(g, d, y, text, colour, ink):
    """A heading in the middle of the window with a line to each side."""
    f = g.font(11)
    half = f.getlength(text)/2+8
    for side in (-1, 1):
        d.line((176+side*half,y,176+side*150,y), fill=g.mix(ink,colour,0.42), width=1)
        d.rectangle((176+side*half-1,y-1,176+side*half+1,y+1), fill=colour)
    d.text((176,y),text,font=f,anchor="mm",fill=colour,stroke_width=1,stroke_fill="#09081d")


def panel(g, key, title, subtitle):
    base, accent, _ = THEMES[key]
    bg, light = g.hexrgb(base), g.hexrgb(accent)
    ink = (12, 12, 29, 255)
    rows = {"kolo": 5, "smecz_mecz": 3}.get(key, 6)
    height = 444 - (6-rows)*36
    image = Image.new("RGBA", (352,444))
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((0,0,351,height-1), radius=11, fill=ink, outline=light, width=2)
    d.rounded_rectangle((4,4,347,height-5), radius=8, fill=g.mix(ink,bg,0.22))
    bottom = rows*36+32
    if key == "kompas":
        compass_rose(g, d, 176, 158, 84, g.mix(ink,bg,0.62), g.mix(ink,bg,0.86))
    d.rounded_rectangle((7,bottom-34,344,bottom+1),radius=6,fill=g.mix(ink,bg,0.43))
    for row in range(0 if subtitle is None else 1, rows):
        for col in range(9):
            slot = row*9+col
            x, y = 15+36*col, 35+36*row
            if key in CELLS and slot not in CELLS[key]:
                by_arrows = key == "bankier" and row == 4 and 2 < col < 6
                if (row+col)%3 == 0 and key != "kompas" and not by_arrows:
                    d.polygon([(x+16,y+13),(x+19,y+16),(x+16,y+19),(x+13,y+16)],fill=g.mix(ink,bg,0.54))
                continue
            edge = light
            if key == "handel" and row < 3:
                edge = g.hexrgb("42fecb" if col < 4 else "f3a252")
            if key in COLOURS:
                edge = g.hexrgb(COLOURS[key][slot])
            if key == "bankier" and slot == 40:
                special_button(g, d, x, y, "56ecff", ink)  # the teleport compass, as in its own window
                continue
            active = key in CELLS or row == rows-1
            d.rounded_rectangle((x,y,x+33,y+33),radius=6,fill=g.mix(ink,edge,0.18 if active else 0.095),
                                outline=g.mix(ink,edge,0.75 if active else 0.34),width=2)
            d.line((x+5,y+2,x+28,y+2),fill=g.mix(ink,edge,0.46 if active else 0.2))
    if key == "glowne":
        for col,label in enumerate(("Broń","Ulepszenia","Tarcze")):
            d.text((104+72*col,93),label,font=g.font(11),anchor="mm",fill="white")
    if key == "ulepszenia":
        for i,label in enumerate(("Luneta","Szczęście","Cięciwa","Monety","Zasięg")):
            d.text((32+72*i,126),label,font=g.font(11),anchor="mm",fill="white")
    if key == "kompas":
        caption(g, d, 81, "HANDLARZE", light, ink)
        caption(g, d, 153, "MIEJSCA", light, ink)
        # In the order of Teleports.Spot: five shopkeepers and three places.
        labels = (("Rusznikarz", 38, 98), ("Optyk", 104, 98), ("Płatnerz", 176, 98), ("Hodowca", 248, 98),
                  ("Bankier", 319, 98), ("Zagroda", 104, 170), ("Topki", 176, 170), ("Skrzynie", 248, 170))
        for label, x, y in labels:
            d.text((x,y),label,font=g.font(10),anchor="mm",fill="white",stroke_width=1,stroke_fill="#09081d")
    if key == "glowne":
        stamp(image,illustration(g,"island"),42,152,69,67)
        stamp(image,illustration(g,"papuga"),306,148,55,61)
    if key == "podroz":
        stamp(image,illustration(g,"papuga"),269,180,48,54)
        stamp(image,illustration(g,"kot"),215,181,54,49)
    if key == "odrodzenie":
        stamp(image,illustration(g,"star"),45,134,41,43)
    if key == "ulepszenia":
        for i in range(5):
            x = 32 + 72*i
            d.polygon([(x-7,197),(x,190),(x+7,197),(x+7,202),(x,195),(x-7,202)], fill=light)
    if key == "kuznia_mlot":
        # Before on the left, the anvil in the middle, after on the right.
        for label, x in (("PRZED", 104), ("PO", 248)):
            d.text((x, 97), label, font=g.font(11), anchor="mm", fill="white")
        for x in (140, 212):
            d.polygon([(x-9,121),(x+3,121),(x+3,115),(x+12,124),(x+3,133),(x+3,127),(x-9,127)], fill=light)
        for label, x in (("mcoiny", 104), ("monety", 176), ("wróć", 248)):
            d.text((x, 169), label, font=g.font(11), anchor="mm", fill="white")
        stamp(image, illustration(g, "anvil"), 46, 124, 80, 84)
    if key == "mieszalnik_wynik":
        # The scale of row 2: how the new animal's income compares to what went in. Must match
        # Mixer.SCALE; the menu's marker runs in row 1, over it.
        scale = (("×0,4", "ff4a4a"), ("×0,6", "ff6a45"), ("×0,8", "ff9a3a"), ("×1", "ffe066"), ("×1,2", "d8f060"),
                 ("×1,5", "9dff6b"), ("×2", "5cf58a"), ("×3", "3ce8c0"), ("×5+", "ff7af0"))
        for col, (label, color) in enumerate(scale):
            x, y = 15+36*col, 35+36*2
            d.rounded_rectangle((x,y+3,x+33,y+30),radius=6,fill=g.hexrgb(color),outline=ink,width=2)
            d.text((x+17,y+17),label,font=g.font(11),anchor="mm",fill="#14102a")
        for col in (3, 5):
            x, y = 15+36*col+17, 35+36*3+17
            d.polygon([(x-9,y-3),(x+3,y-3),(x+3,y-9),(x+12,y),(x+3,y+9),(x+3,y+3),(x-9,y+3)], fill=light)
        for label, col in (("było", 2), ("nowe zwierzę", 4), ("jest", 6)):
            d.text((15+36*col+17, 35+36*4+7), label, font=g.font(11), anchor="mm", fill="white")
    if key == "zlobek_czas":
        for label, x in (("1 h", 104), ("4 h", 176), ("8 h", 248)):
            d.text((x, 133), label, font=g.font(11), anchor="mm", fill="white")
        stamp(image, illustration(g, "nursery"), 300, 118, 84, 84)
    if key == "smecz_sklep":
        import smecz_shop
        old = smecz_shop.window_background(g,title,accent)
        image.alpha_composite(old.crop((4,4,348,69)),(4,4))
    else:
        image.alpha_composite(banner(g,key,title,subtitle),(4,4))
    inventory(g,image,bottom,light)
    return image


def inventory(g,image,bottom,light):
    d = ImageDraw.Draw(image)
    ink = (12, 12, 29, 255)
    d.line((13,bottom+5,338,bottom+5), fill=g.mix(ink,light,0.5),width=2)
    for row in range(4):
        for col in range(9):
            x = 15+col*36
            y = bottom+29+row*36+(8 if row==3 else 0)
            d.rounded_rectangle((x,y,x+33,y+33), radius=5, fill="#131427",
                                outline=g.mix(ink,light,0.32 if row==3 else 0.17),width=2)


def main_panel(g, key, original):
    image = original.resize((352,444),Image.Resampling.LANCZOS)
    d = ImageDraw.Draw(image)
    light = g.hexrgb(THEMES[key][1])
    d.rounded_rectangle((0,0,351,443),radius=10,outline=light,width=2)
    if key == "sklep":
        d.rounded_rectangle((3,3,348,250),radius=8, fill="#1e103c")
        image.alpha_composite(banner(g,key,"Sklep mcoin","Aury, peleryny i zwierzaki",288),(14,36))
        for i in range(8):
            x,y = 15+i%4*72,107+i//4*72
            d.rounded_rectangle((x,y,x+69,y+69),radius=8,fill="#311959",outline="#764ab2",width=2)
        for i in range(3):
            stamp(image,illustration(g,("lis","panda","papuga")[i]), 219+i*30, 18, 30,26)
        inventory(g,image,248,light)
    else:
        d.rounded_rectangle((4,4,347,31),radius=7,fill="#18325f")
        stamp(image,illustration(g,"island"),314,17,48,30)
        for top in g.TILE_ROW_TOPS:
            for i,c in enumerate(("#56ecef","#ffbd46","#fd79c9")):
                x,y = 14+i*108,top*2
                d.rounded_rectangle((x,y,x+107,y+71),radius=8,outline=c,width=2)
    return image
