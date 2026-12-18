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
    from PIL import Image

    # Java 26.3 cannot bake a cuboid item that mixes block and item atlas sprites.
    # Keep every color in the item atlas, including native accents on evolved forms.
    palette = {
        "gray": (87, 94, 103), "lime": (111, 168, 50), "light_blue": (83, 169, 213),
        "orange": (218, 112, 42), "blue": (52, 74, 163), "black": (25, 30, 44),
        "cyan": (42, 138, 155), "yellow": (230, 182, 49), "red": (174, 54, 68),
        "purple": (110, 63, 160), "magenta": (182, 74, 170), "white": (224, 232, 241),
        "metal_gold": (235, 174, 47), "metal_iron": (165, 181, 202),
        "gem": (74, 243, 224), "lantern": (229, 249, 218),
    }
    for name, rgb in palette.items():
        tile = Image.new("RGB", (16, 16))
        for y in range(16):
            for x in range(16):
                light = (.96 if y > 8 else 1.04) + (((x * 7 + y * 13) % 5) - 2) * .018
                tile.putpixel((x, y), tuple(min(255, round(channel * light)) for channel in rgb))
        g.save(tile, "textures", "item", "legendy", "original_" + name + ".png")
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
        tex = {"coat": color, "mask": "black", "trim": "metal_gold" if i >= 9 else "metal_iron",
               "eyes": "gem" if i % 2 else "lantern", "particle": color}
        model = {"textures":{k:"mchosting:item/legendy/original_"+v for k,v in tex.items()},"elements":parts,
                 "display":{"gui":{"rotation":[15,-25,0],"scale":[0.8]*3},"fixed":{"scale":[1]*3}}}
        key = "h"+str(i)
        g.write_json(model,"models","item","legendy",key+".json",compact=True)
        g.write_json({"model":{"type":"minecraft:model","model":"mchosting:item/legendy/"+key}},"items","legendy",key+".json")


def bosses(g):
    from PIL import Image
    import random
    palette = dict(black="121323", steel="394159", silver="9baac0", edge="e5f6ff",
                   gold="f7b631", bronze="aa541e", sun="fff693", skin="699633", moss="355223",
                   red="ad2432", wine="62182b", tooth="ffeabe", blue="184382", lapis="246ad1",
                   night="172953", aqua="21ebdb", ice="71dafa", frost="caffff", violet="6c45ce")
    rng = random.Random(72)
    for name, value in palette.items():
        tile = Image.new("RGB", (16, 16))
        for x in range(16):
            for y in range(16):
                light = rng.uniform(.94, 1.06) + (.16 if y == 0 else -.16 if y == 15 else 0)
                tile.putpixel((x,y), tuple(min(255, int(v*light)) for v in bytes.fromhex(value)))
        g.save(tile, "textures", "item", "legendy", name+".png")

    arsenal(g)
    foes(g)
    designs = (king, lancer, glacier, crab, mushroom, caldera, fox, geode, tempest, shade)
    for index in range(50):
        level, biome = divmod(index, 10)
        prefix = f"phase{biome}" if level==4 else f"mini{level}_{biome}" if level else f"boss{biome}"
        parts = {k: [] for k in ("body", "head", "left", "right")}
        def box(part, hue, x, y, z, w, h, depth):
            faces = {f: {"texture":"#"+hue, "uv":[0,0,16,16]}
                     for f in ("north","south","east","west","up","down")}
            parts[part].append({"from":[8+x,y-8,z+8],"to":[8+x+w,y+h-8,z+depth+8],"faces":faces})
        def pair(part, hue, x,y,z,w,h,d):
            box(part or "right",hue,x,y,z,w,h,d)
            box(part or "left",hue,-x-w,y,z,w,h,d)
        if level==4:
            ascended(designs[biome],biome,box,pair)
        elif level:
            lieutenant(box, pair, level, biome)
        else:
            designs[index](box,pair)
        for part, elements in parts.items():
            key = prefix+("" if part=="body" else "_"+part)
            hues = {e["faces"]["up"]["texture"][1:] for e in elements}
            textures = {h:"mchosting:item/legendy/"+h for h in sorted(hues)}
            g.write_json({"textures":textures,"elements":elements}, "models","item","legendy",key+".json",compact=True)
            g.write_json({"model":{"type":"minecraft:model","model":"mchosting:item/legendy/"+key}},
                         "items","legendy",key+".json")


def king(b,p):
    p("body","black",1,0,-4,6,9,8.8)
    p("body","steel",1,1,1,6,4,5)
    p("body","gold",2,4,5.1,4,1,1)
    b("body","wine",-9,4,-6,18,17,2)
    for i in range(7):
        b("body","red",-10+i*3,1+i%3,-7,2,18-i%3,2)
    b("body","steel",-7,7,-4,14,14,9)
    for i in range(3):
        p("body","silver",1+i,13+2*i,5,6-i,1,1)
    b("body","black",-8,9,-5,16,3,11)
    b("body","gold",-2,9,6,4,3,1)
    b("body","red",-1,10,7,2,1,1)
    p(None,"moss",8,9,-2,5,10,6)
    p(None,"black",7,16,-4,8,5,10)
    p(None,"steel",8,19,-4,6,3,9)
    p(None,"gold",7,16,5,8,1,1)
    p(None,"tooth",10,22,0,2,3,2)
    p(None,"steel",8,8,0,6,6,6)
    p(None,"gold",8,12,0,6,1,7)
    p(None,"skin",9,7,4,4,4,4)
    b("right","bronze",11,3,8,2,23,2)
    for i in range(4):
        b("right","steel",13+i*2,18-i,7,2,6+i*2,4)
        b("right","silver",14+i*2,18-i,8,1,6+i*2,2)
    b("right","edge",21,13,8,1,16,2)
    b("right","gold",10,19,6.8,4,4,4.4)
    b("right","red",11,20,11.2,2,2,1)
    b("head","skin",-6,19,-3,12,9,10)
    p("head","skin",6,22,0,4,4,3)
    p("head","skin",10,24,0,3,3,2)
    p("head","moss",6,22,3,3,2,1)
    b("head","moss",-5,18,4,10,3,4)
    b("head","black",-4,20,8,8,1,1)
    p("head","tooth",4,18,8,1,4,2)
    p("head","black",1,23,7,4,2,1)
    p("head","sun",1,23,9.2,3,1,1)
    p("head","moss",1,24,8,2,1,2)
    b("head","skin",-1,21,7,2,3,3)
    b("head","bronze",-7,26,-4,14,3,12)
    b("head","gold",-7,27,-4,14,2,13)
    for x in (-6,-3,0,3,6):
        b("head","gold",x-1,29,6,2,4-abs(x)%5,3)
    b("head","red",-1,27,9,2,3,1)


def oracle(b,p):
    for i in range(6):
        b("body","night",-3-i*.5,3+i*2,-3,6+i,2,7)
        p("body","gold",2+i*.5,3+i*2,4,1,2,1)
    b("body","black",-5,14,-3,10,8,7)
    for i in range(4):
        p("body",("gold","lapis")[i%2],i,14+i*2,4,6,2,1)
    b("body","aqua",-1,14,5,2,5,1)
    for i in range(5):
        p(None,("gold","blue")[i%2],7+i*2,15+i,-3,2,5+i,4)
        p(None,"sun",7+i*2,19+2*i,1,2,1,1)
    p(None,"gold",9,10,1,4,4,5)
    p(None,"aqua",10,11,6,2,2,1)
    p(None,"blue",10,6,2,2,3,2)
    b("head","black",-4,19,-3,8,10,9)
    for i in range(7):
        p("head",("gold","lapis")[i%2],4+i//3,17+2*i,-4,3,2,10.15)
    b("head","gold",-6,28,-4,12,3,10)
    b("head","blue",-4,30,-3,8,2,8)
    b("head","gold",-1,25,6,2,8,2)
    b("head","aqua",-1,29,8,2,2,1)
    p("head","aqua",1,24,6,3,1,1)
    p("head","gold",2,21,6,1,2,1)
    b("head","gold",-1,17,6,2,5,2)
    for i in range(3):
        b("head","blue",-1,17+i*2,8,2,1,1)
    for i in range(9):
        x=i-4
        b("body","gold",3*x-1,35-abs(x)**2*.56,-7,2,2,2)


def giant(b,p):
    p("body","night",1,0,-4,7,9,10)
    p("body","ice",2,2,3,5,5,4)
    p("body","blue",1,0,0,8,3,8)
    b("body","night",-8,7,-5,16,14,11)
    for i in range(4):
        p("body","blue",2+i,8+i*3,5,6,3,2)
        p("body","ice",3+i,9+i*3,7.2,5,1,1)
    for i in range(5):
        w=3-abs(i-2)
        b("body","aqua",-w,11+i*2,7,w*2,2,2)
    b("body","frost",-1,13,9,2,6,1)
    p(None,"blue",9,7,-5,8,15,11)
    p(None,"ice",9,15,-5,10,8,12.4)
    p(None,"frost",10,21,-4,8,2,12.2)
    for i,h in enumerate((12,8,5)):
        p(None,"ice",10+i*3,23,-2,2,h-2,4)
        p(None,"frost",10+i*3,21+h,-1,1,2,2)
    p(None,"night",10,5,0,8,8,8.3)
    for i in range(3):
        p(None,"ice",10+i*3,4+i%2,7,2,6,3)
    b("head","blue",-5,19,-4,10,9,10)
    b("head","night",-5,21,5,10,5,2)
    p("head","frost",1,24,7,3,1,1)
    for i in range(3):
        p("head","ice",1+i*2,25+i,6,2,3,2)
        p("head","ice",1+i*1.5,17+i,6,1,5,2)
    b("head","frost",-1,26,6,2,5,2)

def eggs(g):
    shells = ["skin", "bronze", "ice", "aqua", "red", "wine", "moss", "violet", "silver", "night"]
    gems = ["gold", "aqua", "red", "frost", "lapis", "tooth", "violet", "sun", "skin", "ice"]
    for number in range(100):
        region, rune = divmod(number, 10)
        colors = {"shell": shells[region], "band": "gold" if region%2 else "silver", "rune": gems[rune]}
        parts = []
        def block(x,y,z,w,h,d,key):
            faces = {k: {"texture":"#"+key,"uv":[0,0,16,16]} for k in ("north","south","east","west","up","down")}
            parts.append({"from":[x,y,z],"to":[x+w,y+h,z+d],"faces":faces})
        for y, radius in enumerate((3,4,5,5,6,6,6,6,5,5,4,4,3,2)):
            block(8-radius,y+1,8-radius,2*radius,1,2*radius,"band" if y in (2,8) else "shell")
        for z in (1,14):
            block(6,5,z,4,4,1,"band")
            block(7,6,z-.1,2,2,1.2,"rune")
        for bit in range(4):
            if (rune+1) & (1<<bit):
                block(4+bit*2,10,12,1,2,1,"rune")
        key="egg"+str(number)
        textures={k:"mchosting:item/legendy/"+v for k,v in colors.items()}
        g.write_json({"textures":textures,"elements":parts,"display":{"gui":{"rotation":[15,30,0]}}},
                     "models","item","legendy",key+".json",compact=True)
        g.write_json({"model":{"type":"minecraft:model","model":"mchosting:item/legendy/"+key}},
                     "items","legendy",key+".json")


def crab(b,p):
    b("body","wine",-11,7,-6,22,10,13)
    b("body","red",-10,12,-7,20,7,13)
    for i in range(3):
        p("body","bronze",8+i*3,5-i*2,-6+i*4,5,5,3)
        p("body","tooth",10+i*3,1,-6+i*4,2,5-i,3.15)
    b("head","red",-7,13,1,14,9,8)
    p("head","wine",3,19,4,3,7,4)
    p("head","aqua",3,23,8,3,2,1)
    p("head","gold",1,21,3,2,5,3)
    b("head","gold",-1,21,3,2,8,3)
    b("head","black",-5,14,9,10,2,1)
    p("head","tooth",2,14,10,2,3,1)
    p(None,"wine",9,10,0,9,5,6)
    p(None,"red",14,11,3,7,8,8)
    p(None,"gold",14,13,11,7,1,1)
    for x,h in ((13,5),(19,9)):
        p(None,"red",x,18,4,3,h,6)
        p(None,"tooth",x,18+h,5,3,2,4)


def mushroom(b,p):
    b("body","tooth",-5,3,-4,10,16,9)
    for i in range(5):
        p("body","violet",i*2,1+i%3,-3,2,7-i,8.2)
    b("head","wine",-7,16,-5,14,8,12)
    p("head","sun",1,19,7,4,2,1)
    for i,r in enumerate((16,14,11,7)):
        b("head","tooth" if i==0 else "red",-r,23+i*3,-r+2,2*r,3,2*r)
        if i:
            p("head","edge",r-5,23+i*3,r+2,3,2,1)
    for x in (4,9,13):
        p("head","gold",x,17+x%4,-3,1,7,1)
        p("head","sun",x-1,15+x%4,-4,3,3,3)
    p(None,"violet",6,10,1,8,4,5)
    p(None,"wine",11,12,2,5,6,6)
    p(None,"red",9,16,0,10,3,10)
    p(None,"tooth",12,19,3,4,2,4)


def furnace(b,p):
    b("body","black",-8,5,-5,16,15,12)
    p("body","steel",2,0,-4,6,6,11)
    for i in range(4):
        b("body","bronze",-7,6+i*3,7,14,2,1)
        b("body","sun",-5,8+i*3,7,10,1,1)
    p("body","black",5,15,-9,4,14,5)
    p("body","red",5,28,-9,4,2,5)
    b("head","steel",-7,19,-5,14,9,11)
    b("head","red",-6,20,6,12,6,2)
    b("head","sun",-3,21,8,6,4,1)
    b("head","black",-1,21,9,2,4,1)
    p("head","bronze",4,27,-4,3,5,6)
    p(None,"steel",8,12,-5,9,10,12)
    p(None,"black",10,4,-3,10,12,13)
    for i in range(3):
        p(None,"red",11+3*i,4,10,2,8,2)
        p(None,"gold",11+3*i,6,12,2,3,1)


def fox(b,p):
    b("body","moss",-6,6,-6,12,14,12)
    p("body","black",2,0,0,4,8,5.8)
    for i in range(4):
        p("body","skin",4+i*4,4+i,-10,4,24-i*3,4)
        p("body","tooth",4+i*4,28-i*2,-10,4,4,4)
    b("head","tooth",-8,18,-5,16,10,12)
    b("head","edge",-4,17,6,8,5,5)
    b("head","black",-2,20,11,4,2,1)
    p("head","black",2,23,7,5,2,1)
    p("head","aqua",3,23,8,2,2,1)
    p("head","red",5,21,7,2,1,2)
    p("head","tooth",4,28,-3,4,6,6)
    p("head","red",5,28,3,2,4,1)
    p("head","tooth",6,34,-2,2,2,4)
    p(None,"night",6,7,-1,6,11,7)
    p(None,"gold",6,8,-1,6,2,8)
    p(None,"tooth",7,5,1,4,3,4)


def geode(b,p):
    for i,r in enumerate((4,7,10,8,6)):
        b("body","steel",-r,2+4*i,-r,2*r,4,2*r)
        b("body","violet",-r,3+4*i,r,2*r,2,1)
    for i,r in enumerate((2,4,5,4,2)):
        b("head","violet",-r,17+3*i,0,2*r,3,9)
        b("head","aqua",-1,17+3*i,9,2,3,1)
    b("head","edge",-3,23,10,6,2,1)
    for i in range(3):
        p(None,"violet",10+i*3,10-i*2,0,3,20-i*2,6)
        p(None,"frost",11+i*3,30-i*4,2,1,4,2)
        p(None,"silver",10+i*3,9-i*2,6,3,6,2)


def bird(b,p):
    b("body","night",-6,7,-5,12,14,12)
    for i in range(3):
        p("body","ice",i*2,9+i*3,7,2,5,1)
        p("body","gold",2+i*2,4,2,1,4,4)
    b("head","silver",-6,19,-5,12,10,11)
    p("head","black",1,23,6,5,3,1)
    p("head","sun",1,23,7,3,1,1)
    b("head","gold",-3,20,6,6,3,7)
    b("head","bronze",-2,18,10,4,2,3)
    for i in range(5):
        p(None,"blue",5+i*4,12+3*i,-4,3,7,6)
        p(None,"ice" if i%2 else "edge",5+i*4,5+3*i,-3,3,10,4)
        p(None,"gold",5+i*4,18+3*i,-3,3,2,5)


def void(b,p):
    for i in range(6):
        w=2+i
        b("body","night",-w,2+i*3,-w,2*w,3,2*w)
        p("body","violet",w,3+i*3,0,2,1,4)
    b("head","black",-8,18,-7,16,11,15)
    p("head","violet",1,23,8,6,3,1)
    p("head","edge",2,24,9,4,1,1)
    b("head","violet",-4,18,8,8,2,1)
    for i in range(3):
        p("head","steel",5+i*2,27+i*3,-4,3,4,5)
        p(None,"night",9+i*4,7+i*4,-3,4,9,6)
        p(None,"violet",10+i*4,9+i*4,3,2,4,1)
        p(None,"aqua",11+i*4,20+i*4,1,2,2,2)



def companions(g):
    themes = [
        ("skin", "moss", "sun"), ("bronze", "gold", "tooth"), ("ice", "blue", "frost"),
        ("lapis", "aqua", "sun"), ("red", "wine", "tooth"), ("steel", "red", "gold"),
        ("moss", "skin", "aqua"), ("violet", "night", "ice"), ("silver", "night", "gold"),
        ("night", "violet", "aqua")]
    for region, (coat, trim, glow) in enumerate(themes):
        for role in range(15):
            elements = []
            def box(color,x,y,z,w,h,d):
                faces={side: {"texture":"#"+color, "uv":[0,0,16,16]}
                       for side in ("north","south","east","west","up","down")}
                elements.append({"from":[8+x,y,8+z],"to":[8+x+w,y+h,8+z+d],"faces":faces})
            def pair(color,x,y,z,w,h,d):
                box(color,x,y,z,w,h,d)
                box(color,-x-w,y,z,w,h,d)

            if role in (0,2,5,6):
                box(coat,-4,3,-6,8,5,10)
                box(coat,-4,5,1,8,6,6)
                for z in (-5,2):
                    pair(trim,1,1,z,3,3,1.9)
                pair("black",1,7,7,2,2,.5)
                pair(glow,1,8,7.5,1,1,.5)
                if role==2:
                    for h in (5,8,11):
                        pair(glow,4,h,3,3,1,2)
                    pair(trim,5,5,3,1,7,1)
                    box(trim,-1,4,-9,2,3,4)
                elif role==6:
                    box(trim,-5,6,-7,10,3,8)
                    box(glow,-3,9,-6,6,1,6)
                    pair(trim,4,2,-3,3,1,5)
                else:
                    pair(trim,2,11,2,2,3,3)
                    box("tooth",-2,5,7,4,2,2)
                    box("black",-1,6,9,2,1,1)
                    box(trim,-1,6,-8,2,5,3)
                    if role==5:
                        pair(coat,1,7,-9,3,5,4)
                        pair("tooth",1,12,-9,3,2,4)
                    else:
                        box(glow,-4.1,4,1,8.2,1,5)
            elif role in (1,3,4,7,8):
                box("gold" if role == 1 else coat,-4,4,-4,8,7,8)
                pair("black",1,7,4,2,2,1)
                pair(glow,1,8,5,1,1,.5)
                if role==1:
                    for z in (-3,0):
                        box("black",-4.1,4,z,8.2,7.1,1)
                    pair("edge",3,11,-3,5,1,5)
                    pair("black",2,10,3,1,3,1)
                    box("black",-1,6,-5,2,2,1)
                elif role==3:
                    box(trim,-5,2,-5,10,3,10)
                    box(glow,-2,5,4,4,1,1)
                    box("edge",-3,10,4,2,1,.5)
                elif role==4:
                    pair(trim,4,3,-3,2,7,6)
                    pair(trim,2,11,0,2,2,4)
                    box("gold",-1,6,4,2,1,2)
                    pair("gold",1,2,1,2,2,2)
                elif role==7:
                    for z in (-4,-1,2,5):
                        pair(trim,3,5,z,4,1,1)
                        pair(trim,6,2,z,1,4,1)
                    pair(glow,2,6,4,1,1,1)
                else:
                    pair(trim,2,11,-2,2,3,4)
                    pair(trim,4,6,-1,4,4,2)
                    pair(coat,7,9,-1,2,3,2)
                    pair("tooth",1,5,4,1,2,1)
            else:
                hair=["steel","black","edge","gold","red","violet"][role-9]
                box(coat,-3,3,-2,6,6,5)
                pair(trim,1,0,-2,2,4,4)
                pair(trim,3,4,-2,2,5,4)
                box("tooth" if role!=9 else "steel",-4,9,-3,8,5,7)
                pair("black",1,10,4,2,2,.5)
                pair(glow,1,11,4.5,1,1,.5)
                box(hair,-4,13,-4,8,2,8)
                box(trim,-3,4,3,6,1,1)
                if role==9:
                    pair(coat,3,6,-3,4,5,6)
                    box(glow,-1,6,3,2,2,1)
                elif role==10:
                    box(hair,-1,15,-3,2,2,3)
                    box(coat,-4,12,4,8,1,1)
                    box("red",-7,7,-3,5,2,2)
                    box("silver",5,3,1,1,10,1)
                elif role==11:
                    pair(hair,4,5,-4,2,9,4)
                    box(trim,5,1,2,1,13,1)
                    box(glow,4,13,1,3,3,3)
                elif role==12:
                    for x in range(-4,4,2):
                        box(hair,x,15,-2,1,3-x%3,4)
                    pair(glow,4,4,2,2,3,3)
                elif role==13:
                    box(hair,-4,6,-5,8,8,3)
                    box(trim,-4,9,4,8,1,1)
                    pair(glow,4,11,-1,2,3,2)
                else:
                    pair(hair,4,10,-3,1,6,6)
                    pair(glow,2,15,-3,1,3,3)
                    pair(coat,3,1,-5,3,8,2)
                    box(glow,-1,7,3,2,2,1)
            # Biome-specific silhouette above the brow or on the back.
            top = 14 if role>=9 else 11
            if role == 1:
                pair("sun",2,12,3,1,1,1)
            elif region==0:
                box("moss",0,top,-1,1,3,1)
                box("skin",1,top+2,-1,2,1,2)
            elif region==1:
                box("gold",-4,top-1,4,8,1,1)
                box("red",-1,top-1,5,2,2,1)
            elif region==2:
                pair("ice",2,top,-1,1,3,2)
                box("frost",-1,top,0,2,4,1)
            elif region==3:
                pair("aqua",4,top-4,1,2,4,1)
                pair("red",5,top,1,1,2,1)
            elif region==4:
                box("red",-5,top,-4,10,2,8.2)
                box("red",-3,top+2,-2,6,1,5)
                pair("edge",2,top,4.2,2,1,1)
            elif region==5:
                pair("bronze",3,top,-2,2,3,2)
                pair("gold",4,top+3,-2,1,1,2)
            elif region==6:
                box("skin",-6,top,-4,12,1,9)
                box("moss",-3,top+1,-2,6,2,5)
            elif region==7:
                pair("violet",3,top-2,-5,2,5,2)
                pair("ice",4,top+3,-5,1,1,2)
            elif region==8:
                pair("edge",4,top-2,-2,3,1,3)
                pair("gold",6,top-1,-1,1,2,2)
            else:
                pair("violet",5,top-1,1,1,1,1)
                pair("aqua",3,top+2,1,1,1,1)
                box("violet",-1,top+3,1,2,1,1)

            key="h"+str(15+15*region+role)
            colors={e["faces"]["up"]["texture"][1:] for e in elements}
            textures={c:"mchosting:item/legendy/"+c for c in sorted(colors)}
            model={"textures":textures,"elements":elements,
                   "display":{"gui":{"rotation":[15,-25,0],"scale":[.75]*3}}}
            g.write_json(model,"models","item","legendy",key+".json",compact=True)
            g.write_json({"model":{"type":"minecraft:model","model":"mchosting:item/legendy/"+key}},
                         "items","legendy",key+".json")


def lieutenant(b, p, level, biome):
    plate, light = [
        ("moss","sun"), ("bronze","gold"), ("blue","frost"), ("lapis","aqua"),
        ("wine","tooth"), ("steel","red"), ("skin","aqua"), ("violet","ice"),
        ("silver","gold"), ("night","violet")][biome]
    if level == 1:
        # A bell-shaped sentinel with two oversized impact gauntlets.
        p("body","black",1,0,-4,6,6,9)
        p("body",plate,1,1,4,6,3,3)
        b("body","steel",-8,5,-5,16,14,11)
        b("body",plate,-9,6,-6,18,3,13)
        for y in (10,13,16):
            p("body",plate,1,y,6,7,2,2)
        b("body",light,-1,10,7,2,8,2)
        b("head","black",-6,18,-4,12,8,10)
        b("head",plate,-7,23,-5,14,4,12)
        b("head",light,-5,21,6,10,1,1)
        b("head","gold",-1,19,7,2,8,1)
        p("head","tooth",5,26,0,2,4,3)
        p("head","tooth",7,28,0,2,4,3)
        p(None,plate,8,12,-5,9,10,10)
        p(None,"steel",9,4,-3,9,12,11)
        p(None,"gold",8,13,-4,11,2,13)
        p(None,"black",8,4,6,11,8,4)
        for x in (9,12,15):
            p(None,light,x,5,10,2,5,1)
    elif level == 2:
        # An asymmetric masked duelist with a swept crest and trailing sash.
        p("body","night",1,0,-3,4,11,7)
        p("body",plate,1,1,4,4,3,1)
        b("body","black",-5,8,-4,10,14,9)
        b("body",plate,-6,9,-4,12,4,10)
        b("body",light,-2,10,6,4,2,1)
        for i in range(4):
            b("body",plate,-6-i*3,16-i*2,-6,4,4,2)
            p("body","silver",i,14+i,5,2,2,1)
        b("head",plate,-5,21,-4,10,8,10)
        b("head","black",-5,23,6,10,4,1)
        p("head",light,1,24,7,3,1,1)
        b("head","silver",-2,20,6,4,3,2)
        for i in range(4):
            b("head","red",i-2,28+i,-2-i*2,4,2,4)
        p(None,"steel",6,12,-2,4,9,6)
        p(None,plate,5,18,-3,6,4,8)
        p(None,"gold",6,12,0,4,2,5)
        b("left","silver",-10,7,2,3,6,4)
        b("right","black",8,6,5,2,14,2)
        b("right","gold",5,17,4,8,2,4)
        for i in range(5):
            b("right",light,8+i,19+i*3,5,3,3,2)
            b("right","edge",10+i,19+i*3,7,1,3,1)
    else:
        # A suspended reliquary, four points of the seal mirrored by its arms.
        for i in range(4):
            w=2+i
            b("body",plate,-w,2+i*3,-w,2*w,3,2*w)
            b("body",light,-w,3+i*3,w,2*w,1,1)
        b("body","black",-7,14,-4,14,7,10)
        b("body",light,-1,14,6,2,7,1)
        b("body",light,-5,17,6,10,1,1.2)
        b("head","night",-5,21,-4,10,8,9)
        p("head",plate,4,21,-5,3,10,11)
        p("head",light,1,25,5,3,1,1)
        b("head","gold",-1,22,5,2,9,2)
        for i in range(5):
            b("head",light,i*4-9,35-abs(2-i)*2,-5,2,2,2)
        p(None,"gold",8,15,-2,11,2,4)
        p(None,plate,11,9,-3,5,15,7)
        p(None,light,9,15,4,9,2,1)
        p(None,light,13,11,4,1,11,1.2)
        p(None,"gold",12,25,-1,3,3,3)
    # District insignia on the helmet.
    for bit in range(4):
        if (biome+1) & (1<<bit):
            b("head",light,bit*2-3.5,26 if level==1 else 28,6,1,2,1.3)


def evolutions(g, heroes=range(165)):
    import json
    from pathlib import Path
    from PIL import Image
    # Pixel-metal gradients with a narrow specular stripe.
    for name, low, high in [
            ("amber","8f360b","ffcf39"),("glacier","1853a6","51eaff"),
            ("orchid","6821bb","ff70cf"),("jade","006a80","36ffd8")]:
        tile=Image.new("RGB",(16,16))
        for x in range(16):
            for y in range(16):
                f=.28+.64*(15-y)/15
                shine=max(0,1-abs(x+y-12)/3)*.65
                tile.putpixel((x,y),tuple(round((a+(b-a)*f)*(1-shine)+255*shine)
                              for a,b in zip(bytes.fromhex(low),bytes.fromhex(high))))
        g.save(tile,"textures","item","legendy",name+".png")
    # Both finishes use one vertical gradient for the entire model.
    gold = Image.new("RGB", (16, 16))
    for y in range(16):
        shine = max(0, 1 - abs(y - 4) / 5)
        color = tuple(round(a + (b - a) * shine) for a, b in zip((192, 106, 20), (255, 242, 173)))
        for x in range(16):
            gold.putpixel((x, y), color)
    g.save(gold, "textures", "item", "legendy", "shiny_body.png")
    import colorsys
    prism=Image.new("RGB",(16,16*12))
    for frame in range(12):
        for x in range(16):
            for y in range(16):
                rgb=colorsys.hsv_to_rgb((frame/12+y/26)%1,.76,.98-.22*y/16)
                prism.putpixel((x,16*frame+y),tuple(round(channel*255) for channel in rgb))
    g.save(prism,"textures","item","legendy","rainbow.png")
    g.write_json({"animation":{"frametime":4,"interpolate":True}},"textures","item","legendy","rainbow.png.mcmeta")
    for hero in heroes:
        original=json.loads((Path(g.NS)/"models"/"item"/"legendy"/f"h{hero}.json").read_text())
        for tier in range(1,6):
            key=f"h{hero}_s{tier}"
            # Preserve the face, palette accents and silhouette under the metallic finish.
            textures=original["textures"].copy()
            base=("amber","rainbow","orchid","frost","black")[tier-1]
            outline=("sun","frost","jade","amber","violet")[tier-1]
            for k in textures:
                if k in ("mask","black","tooth","eyes","edge"):
                    continue
                textures[k]="mchosting:item/legendy/"+(outline if k in ("trim","glow","gold","aqua","silver","sun") else base)
            textures["jewel"]="mchosting:item/legendy/"+outline
            textures["metal"]="mchosting:item/legendy/"+base
            # Keep one original colour on the rear faces to identify the region.
            boxes=[]
            for n,element in enumerate(original["elements"]):
                part=dict(element)
                faces={side: dict(face) for side, face in element["faces"].items()}
                hue=faces["north"]["texture"][1:]
                if hero < 15 or hero % 15 != 1:
                    textures["native_"+hue]=original["textures"][hue]
                    faces["north"]=dict(faces["north"],texture="#native_"+hue)
                if tier==3 and hue not in ("black","mask","tooth","eyes"):
                    for face in ("east","west","up"):
                        faces[face]=dict(faces[face],texture="#jewel" if n%2 else "#metal")
                part["faces"]=faces
                boxes.append(part)
            def gem(x,y,z,w,h,d,hue="jewel"):
                faces={f: {"uv":[0,0,16,16],"texture":"#"+hue}
                       for f in ("north","south","east","west","up","down")}
                boxes.append({"from":[x,y,z],"to":[x+w,y+h,z+d],"faces":faces})
            for x in (0,15):
                gem(x,7,9,1,2,1)
                if tier>=2:
                    gem(x-1,10,7,3,1,1)
                    gem(x,9,7,1,3,1)
            if tier==3:
                for x in (0,15):
                    gem(x,13,6,1,3,1,"metal")
                    gem(x,16,6,1,1,1)
                gem(5,19,7,6,.6,1)
                gem(7,18,7,2,3,1,"metal")
            if tier>=4:
                textures["spark"]="mchosting:item/legendy/"+("sun" if tier==4 else "red")
                for i in range(4):
                    for x in (11+2*i,3-2*i):
                        gem(x,6+i*2,2-i,2,7,2,"metal")
                        gem(x,12+i*2,4-i,2,1,1,"jewel")
                        gem(x,4+i*2,2-i,1,2,1,"spark")
                if tier==4:
                    for z in (4,11):
                        gem(4,20,z,8,.65,1)
                    for x in (4,11):
                        gem(x,20,5,1,.65,6)
                    gem(7,18,12,2,2,1,"spark")
                else:
                    for i in range(3):
                        for x in (2-i,12+i):
                            gem(x,14+i*2,8,2,2,2,"jewel" if i<2 else "spark")
                    for x in (0,15):
                        gem(x,5,10,1,5,1,"spark")
                    gem(6,5,13,4,1,1,"jewel")
                    gem(7,4,14,2,3,1,"spark")
            if tier <= 2:
                textures["finish"] = "mchosting:item/legendy/" + ("shiny_body" if tier == 1 else "rainbow")
                min_y = min(part["from"][1] for part in boxes)
                max_y = max(part["to"][1] for part in boxes)
                # Face UVs refer to the height of the whole silhouette, including decorations.
                def v(y):
                    return round(.04 + 15.92 * (max_y - y) / (max_y - min_y), 4)
                for part in boxes:
                    high, low = v(part["to"][1]), v(part["from"][1])
                    for side, face in part["faces"].items():
                        name = face["texture"][1:].removeprefix("native_")
                        if name in ("eyes", "black", "mask", "tooth", "edge"):
                            continue
                        top, bottom = ((high, high + .02) if side == "up"
                                       else (low, low + .02) if side == "down"
                                       else (high, low))
                        face.update(texture="#finish", uv=[0, top, 16, bottom])
            model=dict(original,textures=textures,elements=boxes)
            g.write_json(model,"models","item","legendy",key+".json",compact=True)
            g.write_json({"model":{"type":"minecraft:model","model":"mchosting:item/legendy/"+key}},
                         "items","legendy",key+".json")


def glacier(b,p):
    wyrm(b,p,"night","blue","ice","frost",True)


def tempest(b,p):
    wyrm(b,p,"black","wine","gold","sun",False)


def wyrm(b,p,hide,web,rim,glow,cold):
    b("body",hide,-6,7,-8,12,11,15)
    for i in range(5):
        b("body",web,-4+i*.5,7+i*2,6+i,8-i,2,2)
        b("body",hide,-3+i*.4,9+i,-11-i*3,6-i*.8,5-i*.6,4)
        b("body",rim,-.7,14+i*.4,-10-i*3,1.4,2,2)
    for z in range(-7,6,4):
        b("body",rim,-1,18,z,2,4,2)
    for z in (-6,4):
        p("body",hide,4,2,z,4,9,5)
        p("body",web,4,1,z,5,3,6)
        for x in (4,6,8):p("body","tooth",x,0,z+4,1,2,4)
    b("body",hide,-4,12,4,8,10,6)
    b("head",hide,-5,17,7,10,8,9)
    b("head",hide,-3,17,15,6,4,6)
    b("head",web,-3,14,14,6,2,7)
    b("head",glow,-2,16,15,4,1,5)
    p("head",glow,2,21,16,2,1.5,1)
    p("head",rim,2,22,15,4,1,2)
    for z in (16,19):p("head","tooth",2.4,15.5,z,1,2,1)
    for i in range(4):
        p("head",rim,3+i,24+i*2,9-i*(1 if cold else 2),2,3,3)
        p("head",web,5+i,19+i,10-i,1.5,3,3)
    if cold:b("head",glow,-1,24,14,2,6,2)
    for i in range(9):
        x=6+2*i
        top=18+min(i,5)*3-max(0,i-5)*4
        low=11+(i%3)*2-max(0,i-5)*3
        z=-3-i
        p(None,web,x,low,z,2,top-low,2)
        p(None,hide,x,top-2,z,2,3,3)
        p(None,rim,x,top,z+2,2,1,1)
        if i%3==0:p(None,hide,x,low-2,z+2,1,top-low,1)
    p(None,glow,16,34,-8,1,3,2)


def lancer(b,p):
    p("body","black",1,0,-3,5,14,6)
    p("body","steel",1,0,0,5,4,5)
    b("body","wine",-7,3,-6,14,21,3)
    b("body","black",-6,10,-4,12,14,8)
    for i in range(4):
        p("body","steel",i,16+i,4,3,3,1)
        p("body","gold",i,16+i,5,3,1,1)
        p("body","bronze",1+i*1.6,6+i,4,1,7,1)
        b("head","edge",-2,30+i*2,-2-i*3,4,4,5)
    b("head","steel",-4,23,-4,8,8,8)
    b("head","black",-4,24,4,8,6,1)
    p("head","sun",1,27,5,2,1,1)
    b("head","gold",-.5,24,5,1,9,1)
    p("head","gold",3,29,1,1,5,2)
    p(None,"black",6,12,-2,4,11,5)
    p(None,"steel",5,20,-4,7,5,8)
    p(None,"gold",5,20,4,7,1,1)
    b("left","wine",-13,8,3,9,13,3)
    b("left","gold",-9,9,6,1,11,1)
    b("right","bronze",8,13,-17,2,2,32)
    for i in range(4):
        r=4-i
        b("right","gold",9-r,14-r,12+3*i,2*r,2*r,3)
        b("right","sun",9+r,13,12+3*i,1,2,3)


def caldera(b,p):
    b("body","red",-8,9,-6,16,14,12)
    for x in range(-9,9,6):
        for y in range(9,24,5):b("body","black",x,y,-6,5.6,4.6,13)
    for i,c in enumerate(("red","gold","sun")):
        r=5-i*1.5
        b("body",c,-r,17-r,7+i,2*r,2*r,1)
    p("body","black",1,0,-5,7,10,10)
    p("body","gold",1,4,5,7,1,1)
    b("head","black",-5,22,-4,10,7,10)
    p("head","sun",1,25,6,3,1,1)
    p("head","steel",3,28,-1,2,4,4)
    p(None,"red",9,5,-4,7,18,9)
    for y in (3,8,13,18):
        p(None,"black",8,y,-5,10,4.5,12)
        p(None,"gold",10,y+4.5,5,6,.5,1)
    for i in range(3):
        p(None,"steel",8+i*3,22,-3,3,4+i*2,7)
        p(None,"bronze",9+i*3,3,7,2,6,2)


def shade(b,p):
    for i in range(5):
        p("body","night" if i%2 else "black",i*1.6,i*2,-4-i,2,21-i*2,7)
        p("body","violet",i*1.6,i*2,-3-i,2,1,7)
    b("body","black",-5,11,-3,10,12,7)
    for i in range(4):b("body","violet",-4+i,14+i,4,8-2*i,1,1)
    b("head","night",-6,21,-5,12,9,10)
    b("head","black",-5,21,5,10,8,1)
    p("head","aqua",1,25,6,3,1,1)
    for i in range(4):
        b("head","night",-5+i,30+i,-5-i,10-i*2,1,10-i)
        p(None,"violet",7+i*2,23+i,-6-i*2,3,1,4)
        p(None,"aqua",9+i,10+i*2,4,1,3,1)
    p(None,"black",5,11,-2,4,12,6)
    p(None,"night",5,19,-3,6,5,8)


def _without_coplanar_faces(parts):
    """Keep weapon boxes joined while separating face planes that could flicker."""
    used = [set() for _ in range(3)]
    reserved = [
        {round(part[corner][axis], 4) for part in parts for corner in ("from", "to")}
        for axis in range(3)
    ]
    for part in parts:
        for corner, direction in (("from", -1), ("to", 1)):
            for axis, value in enumerate(part[corner]):
                value = round(value, 4)
                adjusted = value
                while adjusted in used[axis] or (adjusted != value and adjusted in reserved[axis]):
                    adjusted = round(adjusted + direction * .002, 4)
                part[corner][axis] = adjusted
                used[axis].add(adjusted)


def silhouettes(g):
    import json
    from pathlib import Path
    from PIL import Image

    g.save(Image.new("RGB", (16, 16), "#242536"), "textures", "item", "legendy", "silhouette.png")
    model_dir = Path(g.NS) / "models" / "item" / "legendy"
    for key in [f"h{i}" for i in range(165)] + [f"arm{i}" for i in range(8)]:
        model = json.loads((model_dir / f"{key}.json").read_text(encoding="utf8"))
        model["textures"] = {"shadow": "mchosting:item/legendy/silhouette"}
        model["ambientocclusion"] = False
        for part in model["elements"]:
            part["shade"] = False
            for face in part["faces"].values():
                face["texture"] = "#shadow"
        shadow = "shadow_" + key
        g.write_json(model, "models", "item", "legendy", shadow + ".json", compact=True)
        g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/" + shadow}},
                     "items", "legendy", shadow + ".json")


def arsenal(g):
    import math
    from itertools import product
    for i, hue in enumerate("red aqua ice violet wine lapis moss gold".split()):
        parts=[]
        def block(x,y,w,h,t,d=2):
            faces={side:{"texture":"#"+t,"uv":[0,0,16,16]} for side in ("north","south","east","west","up","down")}
            parts.append({"from":[8+x,y,8-d/2],"to":[8+x+w,y+h,8+d/2],"faces":faces})
        block(-1,-3,2,11,"black")
        block(-1.5,-4,3,2,hue,3)
        for y in (0,3,6):block(-1.2,y,2.4,.6,"gold",2.4)
        if i in (0,3,4):
            w=[2,0,0,1.5,4][i]
            block(-w-1,7,2*w+2,2,"gold",3)
            block(-w,9,w*2,9 if i==3 else 14,hue)
            block(-w,9,1,10 if i==3 else 15,"edge",2.2)
            block(-.5,8,1,8 if i==3 else 13,"sun",2.3)
            if i==0:block(-3,22,2,4,"edge")
            if i==4:
                block(-2,23,4,3,"bronze")
                for x in (-5,3):block(x,10,2,5,"black",3)
            if i==3:
                dagger_box_count = len(parts)
                for part in list(parts):
                    parts.append({**part,"from":[part["from"][0]+5,part["from"][1]-3,part["from"][2]],"to":[part["to"][0]+5,part["to"][1]-3,part["to"][2]]})
        else:
            block(-1,7,2,11,"steel")
            if i==1:
                block(-7,13,14,7,"night",6)
                for x in (-7,5):block(x,12,2,9,hue,7)
                block(-2,14,4,5,"gold",7)
                block(-1,15,2,3,hue,8)
            if i==2:
                for sign in (-1,1):
                    for j in range(4):block(sign*(j+1)-1,16+j*2,2,3,"silver")
                block(-2,20,4,5,hue,4)
                block(-1,24,2,3,"frost")
            if i==5:
                block(-6,-4,.5,30,"edge",.5)
                for j in range(6):
                    for y in (-4+j*2,24-j*2):block(-6+j,y,2,3,hue,3)
                block(-6,10,13,.7,"gold",1)
            if i==6:
                block(-3,17,7,4,hue,3)
                for j in range(5):block(3+j*2,17-j*j*.45,2,4,"silver")
            if i==7:
                block(-4,16,8,2,"bronze",3)
                for j in range(4):block(j-4,18+j*3,8-2*j,3,hue)
                block(-.5,17,1,13,"sun",3)
        _without_coplanar_faces(parts)
        key="arm"+str(i)
        textures={t:"mchosting:item/legendy/"+t for t in sorted({p["faces"]["up"]["texture"][1:] for p in parts})}
        angle = math.radians(-38)
        sin, cos = math.sin(angle), math.cos(angle)
        corners = [
            (cos * (x - 8) - sin * (y - 8), sin * (x - 8) + cos * (y - 8))
            for part in parts
            for x, y in product((part["from"][0], part["to"][0]), (part["from"][1], part["to"][1]))
        ]
        x_min, y_min = map(min, zip(*corners))
        x_max, y_max = map(max, zip(*corners))
        scale = min(.64, 13 / max(x_max - x_min, y_max - y_min))
        display = {"gui": {
            "rotation": [0, 0, -38],
            "scale": [round(scale, 4)] * 3,
            "translation": [round(-scale * (x_min + x_max) / 2, 4),
                            round(-scale * (y_min + y_max) / 2, 4), 0],
        }}
        for hand in ("right","left"):
            display["firstperson_"+hand+"hand"]={"rotation":[0,90,-23],"translation":[1,2,1],"scale":[.65]*3}
            display["thirdperson_"+hand+"hand"]={"rotation":[0,90,-35],"translation":[0,5,1],"scale":[.8]*3}
        g.write_json({"display":display,"textures":textures,"elements":parts},"models","item","legendy",key+".json",compact=True)
        g.write_json({"model":{"type":"minecraft:model","model":"mchosting:item/legendy/"+key}},"items","legendy",key+".json")

        if i == 3:
            hand_display = {k: v for k, v in display.items() if k != "gui"}
            g.write_json({"display": hand_display, "textures": textures, "elements": parts[:dagger_box_count]},
                         "models", "item", "legendy", "dagger.json", compact=True)
            g.write_json({"model": {"type": "minecraft:model", "model": "mchosting:item/legendy/dagger"}},
                         "items", "legendy", "dagger.json")


def foes(g):
    for index in range(100):
        biome,role=divmod(index,10)
        coat="moss bronze blue night wine black red violet steel black".split()[biome]
        gem="skin gold ice aqua red bronze tooth violet sun violet".split()[biome]
        face="skin tooth frost aqua tooth steel tooth silver edge night".split()[biome]
        parts=[]
        def box(x,y,z,w,h,d,c):
            faces={side:{"texture":"#"+c,"uv":[0,0,16,16]} for side in ("north","south","east","west","up","down")}
            parts.append({"from":[8+x,y,8+z],"to":[8+x+w,y+h,8+z+d],"faces":faces})
        def pair(x,y,z,w,h,d,c):
            box(x,y,z,w,h,d,c)
            box(-x-w,y,z,w,h,d,c)
        pair(.45,0,-1.7,2.4,4,3.8,"black")
        box(-3,3,-2,6,6,4,coat)
        box(-3,4,-2.2,6,1,4.4,"bronze")
        box(-1,4,2.2,2,1.5,.4,gem)
        pair(3,4,-1,2,5,3,face)
        pair(3,7,-2,2.5,2.5,4.5,coat)
        box(-3.5,9,-3,7,6,6,face)
        box(-4,13,-3.5,8,2,7,coat)
        box(-3,10,3,6,2.5,.5,"black")
        pair(.7,11,3.5,1.5,1,.4,"sun")
        if biome==0:
            pair(3.5,11,-1,2.5,2,1.5,face)
            pair(5.5,12,-1,1,2,1.5,face)
            box(-1,9.5,3.5,2,1.5,1,face)
        elif biome==1:pair(3,9,-2,1,6,5,"gold")
        elif biome==2:pair(2,15,-1,1,4,2,gem)
        elif biome==3:
            for j in range(3):pair(4,10+j,-1,1+j,1,1,gem)
        elif biome==4:
            box(-5,14,-4,10,2,8,gem)
            box(-3,16,-3,6,1,6,coat)
            pair(2,15,4,1,1,.4,"edge")
        elif biome==5:pair(3,13,-3,1,5,2,"red")
        elif biome==6:box(-6,13,-5,12,1,10,"bronze")
        elif biome==7:pair(3,12,0,2,5,2,"aqua")
        elif biome==8:pair(4,10,-3,1,6,4,"edge")
        else:pair(3,13,1,1,6,1,"violet")
        if role==0:
            box(-6,2,3,8,8,1,coat)
            box(-5,3,4,6,6,1,"steel")
            box(-3,4,5,2,4,1,gem)
        elif role==1:
            box(4,1,2,1,11,1,"tooth")
            for j in range(5):box(5+min(j,4-j),2*j+1,2,1,3,2,"bronze")
        elif role==2:
            box(4,0,2,1,13,1,"bronze")
            box(3,12,1,3,3,3,"aqua")
            pair(1,14,0,1,3,1,"tooth")
        elif role==3:
            pair(4,5,2,1,5,1,"silver")
            box(-4,9,3,8,2,1,"wine")
        elif role==4:
            box(-3,3,2,6,6,4,"red")
            box(-3,5,6,6,2,1,"edge")
            box(-.5,9,5,1,2,1,"sun")
        elif role==5:
            pair(4,3,2,1,9,1,"bronze")
            pair(5,8,2,3,4,1,"steel")
            pair(7,7,2,1,6,1,"silver")
        elif role==6:
            box(-4,3,-6,8,7,4,"bronze")
            pair(2,4,-7,1,6,1,"gold")
            box(-3,15,-2,6,1,4,"gold")
        elif role==7:
            box(-4,3,3,8,5,1,"violet")
            box(-.5,3,4,1,5,1,"gold")
            box(-2,15,-2,4,3,4,coat)
        elif role==8:
            pair(1,9,3,1,2,1,"tooth")
            pair(2,15,-1,2,2,1,face)
        else:
            box(4,0,2,1,16,1,"bronze")
            box(3,14,1,3,3,2,"gold")
            box(4,17,1,1,2,2,"sun")
        key="foe"+str(index)
        textures={t:"mchosting:item/legendy/"+t for t in sorted({p["faces"]["up"]["texture"][1:] for p in parts})}
        g.write_json({"textures":textures,"elements":parts},"models","item","legendy",key+".json",compact=True)
        g.write_json({"model":{"type":"minecraft:model","model":"mchosting:item/legendy/"+key}},"items","legendy",key+".json")


def ascended(design,zone,b,p):
    colors=[
        dict(steel="black",moss="red",skin="bronze",silver="gold"),
        dict(steel="bronze",wine="red",black="night"),
        dict(blue="ice",night="lapis",ice="frost"),
        dict(red="lapis",wine="night",bronze="aqua"),
        dict(red="violet",tooth="night",wine="moss",edge="aqua"),
        dict(black="bronze",steel="black",red="sun",bronze="red"),
        dict(moss="wine",skin="red",tooth="sun"),
        dict(violet="black",aqua="violet",edge="sun"),
        dict(wine="violet",black="night",gold="aqua"),
        dict(night="black",violet="wine",aqua="red")
    ][zone]
    def recolor(draw):
        return lambda part,c,*dims:draw(part,colors.get(c,c),*dims)
    design(recolor(b),recolor(p))
    if zone==0:
        for i in range(4):
            p(None,"silver",9+i*2,20+i,-1,2,7-i,3)
            p("head","edge",5+i,19+i*2,7,2,3,2)
        b("body","red",-2,13,6,4,5,1)
    elif zone==1:
        for i in range(9):
            x=5+i*2
            top=23+i*2
            p("body","gold",x,11+i*2,-8,2,12,2)
            p("body","sun",x,top-4,-6,2,4,1)
            p("body","edge",x,5+i*2,-8,1,7,1)
        p("head","sun",4,28,2,2,9,2)
    elif zone in (2,8):
        for i in range(5):
            p(None,"frost" if zone==2 else "aqua",8+i*3,11-i,-7-i,1,10-i,2)
            p("body","ice" if zone==2 else "violet",5+i,14+i*2,3-i,2,6,2)
        if zone==2:
            for i in range(3):p("head","frost",2+i*3,24,12-i,2,12-i*3,2)
        else:
            for x in range(-12,13,3):
                b("head","sun",x,34-abs(x)//4,10,3,1,2)
                b("head","aqua",x,35-abs(x)//4,10,1,3,1)
    elif zone==3:
        for i in range(5):
            p("body","aqua",2+i*3,17,-3,2,16-i*2,4)
            p("body","gold",2+i*3,32-i*2,-3,2,3,4)
        p(None,"ice",17,9,4,3,12,3)
    elif zone==4:
        for i in range(3):
            p("head","aqua",6+i*4,11+i,10,1,12-i,1)
            p("head","skin",5+i*4,10+i,9,3,3,3)
            p("head","moss",3+i*4,34-i*3,0,3,5,3)
    elif zone==5:
        for i in range(4):
            p(None,"gold",9+i*2,23+i,-2,2,7,3)
            p(None,"sun",9+i*2,30+i,-2,1,3,2)
            p("body","sun",3+i,15+i,8,2,2,1)
        b("body","edge",-2,15,10,4,4,1)
    elif zone==6:
        b("body","red",-2,9,-12,4,26,4)
        b("body","sun",-2,35,-12,4,4,4)
        for i in range(4):p("body","gold",5+4*i,31-2*i,-9,2,4,2)
    elif zone==7:
        for i in range(4):
            p(None,"aqua",10+i*3,30-i,1,2,7-i,2)
            p("head","violet",3+i*2,29-i,4,2,6,2)
        b("head","sun",-1,19,10,2,10,2)
    else:
        for i in range(6):
            p(None,"red",8+i*2,14+i*2,-5,2,8,2)
            p(None,"wine",8+i*2,6+i*2,-6,2,9,2)
        p("head","silver",2,22,6,1,7,1)
        p("head","sun",1,25,7,3,1,1)
