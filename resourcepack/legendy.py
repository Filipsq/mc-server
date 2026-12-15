"""Voxel companions, indexed in the order used by Roster."""
def crown(d, size):
    u = size / 48
    for x, y, r in [(3, 10, 2), (43, 6, 2), (45, 21, 1), (12, 4, 1)]:
        d.polygon([(x*u, (y-r)*u), ((x+r)*u, y*u), (x*u, (y+r)*u), ((x-r)*u, y*u)], fill="#faf2ff")
    def poly(points, color):
        d.polygon([(x*u,y*u) for x,y in points], fill=color)
    poly([(5,10),(16,18),(24,3),(32,18),(43,10),(38,31),(10,31)], "#ffad19")
    poly([(5,10),(16,18),(24,3),(24,26),(10,26)], "#ffe88a")
    poly([(10,27),(38,27),(38,31),(10,31)], "#fff1bd")
    poly([(24,14),(30,21),(24,28),(18,21)], "#6a13ab")
    poly([(24,16),(28,21),(24,25),(20,21)], "#55f6ff")

def build(g):
    for index, palette in enumerate(PALETTES):
        companion(g, index, palette)
    colors = "gray lime light_blue orange blue black cyan yellow red purple light_blue orange magenta red white".split()
    for i, color in enumerate(colors):
        parts = []
        def block(x,y,z,w,h,depth,t):
            faces = {k: {"texture":"#"+t,"uv":[0,0,16,16]} for k in ("north","south","east","west","up","down")}
            parts.append({"from":[x,y,z],"to":[x+w,y+h,z+depth],"faces":faces})
        block(5,2,6,6,6,4,"coat")
        block(4,8,4,8,6,8,"coat")
        block(5,8,11,6,4,1.2,"mask")
        block(5,3,5,6,1,6,"trim")
        for x in (4,9):
            block(x,0,6,3,2,4,"mask")
            block(x+1.5,10,12,1,1,0.5,"eyes")
        for x in (3,11):
            block(x,4,6,2,4,4,"trim")
            if i>=9:
                block(2*x-5,6,3,4,5,2,"coat")
                block(2*x-5,11,3,4,1,2,"trim")
        if i%3==0:
            block(3,12,4,10,1,9,"trim")
            for x in (3,7,11):
                block(x,13,10,2,2+i//6,3,"trim")
        elif i%3==1:
            block(12,1,11,1,11,1,"trim")
            block(11,12,10,3,3,3,"eyes")
            block(6,14,6,4,1,4,"trim")
        else:
            block(2,12,3,12,1,10,"trim")
            block(5,14,5,6,2,6,"coat")
            block(6,16,6,4,2,4,"coat")
        tex = {"coat":color+"_concrete","mask":"black_concrete","trim":"gold_block" if i>=9 else "iron_block",
               "eyes":"diamond_block" if i%2 else "sea_lantern","particle":color+"_concrete"}
        model = {"textures":{k:"minecraft:block/"+v for k,v in tex.items()},"elements":parts,
                 "display":{"gui":{"rotation":[15,-25,0],"scale":[0.8]*3},"fixed":{"scale":[1]*3}}}
        key = "h"+str(i)
        g.write_json(model,"models","item","legendy",key+".json",compact=True)
        g.write_json({"model":{"type":"minecraft:model","model":"mchosting:item/legendy/"+key}},"items","legendy",key+".json")


# Hair, fabric, luminous accent, secondary fabric, skin.
PALETTES = [
    ("#293047", "#8b1838", "#ff542e", "#ffbc58", "#bf7653"),
    ("#fc9bb9", "#6d366a", "#ffe4a0", "#fb558f", "#ffcdab"),
    ("#e0f7ff", "#192e69", "#68eaff", "#4775aa", "#895446"),
    ("#ea7131", "#332442", "#ffbe28", "#9d3e56", "#ad6145"),
    ("#1d646c", "#223359", "#38ffbd", "#ff8169", "#ce876b"),
    ("#b297ef", "#433368", "#d9c5ff", "#7660bd", "#efb594"),
]


def companion(g, index, palette):
    from PIL import Image
    key = "h" + str(index + 15)
    colors = dict(zip(("hair", "coat", "glow", "trim", "skin"), palette))
    colors.update(ink="#161329", white="#fff7eb", gold="#ffda77")
    atlas = Image.new("RGB", (16, 16))
    uv = {}
    for i, (name, color) in enumerate(colors.items()):
        x, y = 4*(i % 4), 4*(i//4)
        atlas.paste(color, (x, y, x+4, y+4))
        uv[name] = [x+1, y+1, x+3, y+3]
    g.save(atlas, "textures", "item", "legendy", key+".png")
    parts = []

    def box(x, y, z, w, h, depth, color, angle=0):
        # Coordinates are centred horizontally, with the face pointing along +Z.
        x += 8
        element = {"from": [x-w/2, y, z-depth/2], "to": [x+w/2, y+h, z+depth/2],
                   "faces": {face: {"texture": "#atlas", "uv": uv[color]}
                             for face in ("north", "south", "east", "west", "up", "down")}}
        if angle:
            element["rotation"] = {"axis": "z", "angle": angle, "origin": [x, y+h/2, z]}
        if color == "glow":
            element["shade"] = False
        parts.append(element)

    box(0, 2, 8, 5, 6, 3.8, "coat")
    box(0, 3.6, 8, 5.5, .85, 4.2, "trim")
    box(0, 3.65, 10.2, 1, 1, .4, "gold", 45)
    box(0, 8, 8, 7.6, 6.4, 6.6, "skin")
    box(0, 11.9, 8, 8.3, 3.1, 7.6, "hair")
    box(0, 8.5, 4.7, 8, 5, 1.7, "hair")
    for sign in (-1, 1):
        box(sign*1.45, 0, 8, 2.45, 2.6, 3.5, "ink")
        box(sign*1.45, .35, 8.3, 2.55, .55, 4.25, "trim")
        box(sign*3.4, 4.8, 8, 2, 3, 3.5, "coat", sign*22.5)
        box(sign*4, 4.25, 8.4, 1.9, 1.1, 3, "trim")
        box(sign*4, 3.25, 8.6, 1.65, 1.2, 2.55, "skin")
        box(sign*3.82, 9.3, 8, .9, 4, 7, "hair")
        box(sign*1.85, 9.6, 11.38, 1.68, 1.85, .2, "white")
        box(sign*1.62, 9.6, 11.52, .96, 1.8, .2, "ink")
        box(sign*1.62, 9.65, 11.66, .75, .67, .15, "glow")
        box(sign*1.85, 11.2, 11.58, 2, .4, .25, "ink")
        box(sign*2.7, 11.8, 11.9, 1.45, 2.8, .9, "hair", -sign*22.5)
        box(sign*1.2, 5.3, 10, .65, 3.4, .55, "trim", -sign*22.5)
    box(-.4, 11.55, 12, 1.3, 3.1, .85, "hair", 22.5)
    if index == 0:  # Red wind courier, swept crest and twin scarf tails.
        for i in range(4):
            box(i*1.9-3, 13, 8, 1.75, 4-i*.4, 5, "hair", 45)
        box(0, 7.15, 8, 6.4, 1.65, 5.6, "glow")
        for i in range(2):
            box(-4-i*2.4, 6-i, 5, 4, 1.2, .9, "glow", 22.5 if i else -22.5)
        box(3.9, 10.5, 10, .65, 1.3, .7, "gold")
    elif index == 1:  # Petal rosettes and folded dress.
        for sign in (-1, 1):
            box(sign*4, 12.5, 6, 3.4, 3.4, 4, "hair", 45)
            for x, y in ((0, 1), (0, -1), (1, 0), (-1, 0)):
                box(sign*4+x, 13.5+y, 9, 1, 1, .9, "trim", 45)
            box(sign*4, 13.5, 9.6, 1, 1, 1, "glow")
            box(sign*2, 1.6, 8, 3.2, 2.3, 4.8, "coat", sign*22.5)
            box(sign*3, 5, 4.5, 2.5, 7, 2, "hair")
    elif index == 2:  # Porcelain half-mask and crystal ears.
        box(0, 8, 11.7, 6.9, 1.5, .7, "coat")
        for sign in (-1, 1):
            box(sign*3, 14, 8, 1.9, 3.5, 2, "trim", -sign*22.5)
            box(sign*3, 14, 9.1, .9, 2.6, .35, "glow", -sign*22.5)
            box(sign*1.35, 8.35, 12.2, 1.5, .48, .4, "glow", sign*22.5)
            box(sign*4, 6.35, 8, 2, 2, 4, "white", 45)
    elif index == 3:  # Solar eclipse behind the head.
        import math
        for i in range(16):
            a = i*math.pi/8
            box(5.65*math.cos(a), 10.45+5.65*math.sin(a), 3, 1.8, 1.8, .75, "glow", 45)
        for sign in (-1, 1):
            box(sign*3.7, 6.6, 8, 3, 1.2, 5, "gold", sign*22.5)
            box(sign*2.2, .8, 5.5, 4, 6, 1, "trim", sign*22.5)
        box(0, 12, 12.6, 1.5, 1.5, .55, "gold", 45)
    elif index == 4:  # Coral antlers and layered sea-green fins.
        for sign in (-1, 1):
            box(sign*4, 11.8, 8, 1, 5, 1.4, "trim", -sign*22.5)
            box(sign*5, 13.6, 8, 2.6, .9, 1, "trim", sign*22.5)
            box(sign*5.9, 14.2, 8, .85, 1.7, 1, "trim")
            box(sign*4.85, 16.3, 8, 1.3, 1.3, 1.5, "glow", 45)
            for i in range(3):
                box(sign*(4.8-i*.8), 5-i*1.4, 4, 1.65, 4.4, 1, "glow" if i == 1 else "hair", -sign*45)
        box(0, 6, 10.6, 1.45, 1.45, .8, "glow", 45)
    else:  # Long asymmetric fringe, mantle and floating seals.
        box(-1.85, 9, 12.2, 2.6, 5.5, .9, "hair", -22.5)
        box(0, 7, 8, 7.4, 1.6, 5.4, "ink")
        for sign in (-1, 1):
            box(sign*2.4, 1, 5, 3.8, 7, 1.4, "coat", sign*22.5)
            for i in range(3):
                box(sign*(5.2+i*.45), 6+i*2.5+sign, 8, 1.15, 1.15, 1.15, "glow", 45)
    texture = "mchosting:item/legendy/"+key
    model = {"textures": {"atlas": texture, "particle": texture}, "elements": parts,
             "display": {"gui": {"rotation": [12, -22, 0], "scale": [.79]*3}, "fixed": {"scale": [1]*3}}}
    g.write_json(model, "models", "item", "legendy", key+".json", compact=True)
    g.write_json({"model": {"type": "minecraft:model", "model": texture}}, "items", "legendy", key+".json")
