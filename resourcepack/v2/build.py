"""Companion geometry and per-form pixel materials. Run from resourcepack with python -m v2.build."""
import json
import random
from math import cos, sin, radians
from pathlib import Path
from PIL import Image
from . import animals, people, rig, spirits, wild

ROOT = Path(__file__).resolve().parents[1]
NS = ROOT / "pack/assets/mchosting"
MODELS = NS / "models/item/legendy"
SKINS = NS / "textures/item/legendy/v2"
HEIGHTS = ((.35,.65,1.10),(.50,.95,1.50),(.60,1.15,1.80),
           (.65,1.40,2.20),(.75,1.60,2.80),(.85,1.80,3.50))
AFFINITY = "Lód Wiatr Lód Ogień Piorun Cień Woda Wiatr Woda Piorun Ogień Ogień Woda Cień Lód".split()
PREFIX = "mchosting:item/legendy/"
GAIT = ROOT.parent / "legendy/src/main/resources/pomocnicy/chod.txt"


def family(hero):
    if hero == 11 or hero >= 15 and hero % 15 in (2,8):
        return wild
    if hero < 15:
        return spirits if hero in (0,3,5,10,13) else people
    role = hero % 15
    return people if role >= 10 else animals if role in (0,5,6) else spirits


def flying(hero):
    return hero in (5,10,38) or hero >= 15 and hero % 15 in (4,8)


def bounds(corners, turn):
    if not turn:
        return corners
    axis, angle = turn
    assert angle in (-45,-22.5,22.5,45)
    i,j = {"x":(1,2),"y":(0,2),"z":(0,1)}[axis]
    c,s = cos(radians(angle)),abs(sin(radians(angle)))
    lo,hi = corners
    out = [lo.copy(),hi.copy()]
    for a,b in ((i,j),(j,i)):
        half = ((hi[a]-lo[a])*c+(hi[b]-lo[b])*s)/2
        mid = (hi[a]+lo[a])/2
        out[0][a],out[1][a] = mid-half,mid+half
    return out


def vertical_span(elements):
    limits = [bounds([e["from"],e["to"]], (e["rotation"]["axis"],e["rotation"]["angle"])
                     if "rotation" in e else None) for e in elements]
    return max(b[1] for a,b in limits)-min(a[1] for a,b in limits)


def skin(colors, key):
    # 16px swatches with a bevel, clustered pigment and a stepped highlight.
    rng = random.Random(key)
    image = Image.new("RGB", (128,128))
    assert len(colors) <= 64
    for i, color in enumerate(colors):
        rgb = bytes.fromhex(color)
        assert len(rgb) == 3
        grain = [rng.uniform(-.065,.065) for _ in range(64)]
        for y in range(16):
            for x in range(16):
                light = (.07 - y*.011 + grain[y//2*8+x//2] + rng.uniform(-.025,.025))
                if y == 0 or x == 0:
                    light += .12
                if x == 15 or y == 15:
                    light -= .18
                if (x + y//2 + i) % 17 < 2:
                    light += .065
                pixel = tuple(max(0,min(255,round(v*(1+light)+max(0,light)*36))) for v in rgb)
                image.putpixel((i%8*16+x,i//8*16+y),pixel)
    image.save(SKINS / (key+".png"))


def geometry(boxes, key):
    colors = list(dict.fromkeys(c for c,*_ in boxes))
    skin(colors, key)
    # Separate overlapping coplanar faces. Preserve exact symmetry on disjoint parts.
    planes = {}
    parts = []
    for color, *args in boxes:
        turn = args.pop() if len(args)==7 else None
        assert len(args)==6 and min(args[3:])>0, (key,args)
        corners = [[round(args[i]+sign*args[i+3]/2,5) for i in range(3)] for sign in (-1,1)]
        for side in range(2):
            for axis in range(3):
                plane = planes.setdefault((turn,side,axis,corners[side][axis]),[])
                depth = max((d+1 for (low,high),d in plane if all(
                    low[j]<corners[1][j] and high[j]>corners[0][j] for j in range(3) if j!=axis)),default=0)
                plane.append((corners,depth))
                corners[side][axis] += (2*side-1)*depth*.006
        parts.append((corners,colors.index(color),turn))
    limits = [bounds(p,t) for p,_,t in parts]
    lo,hi = [[func(p[side][i] for p in limits) for i in range(3)]
             for side,func in enumerate((min,max))]
    # Fit the projected bounding box of the existing GUI portrait.
    w,h,d = [b-a for a,b in zip(lo,hi)]
    unit = 17/max(.906*w+.423*d, .966*h+.11*w+.235*d)
    elements = []
    for corners,index,turn in parts:
        a,b = [[round(8+(v-(lo[i]+hi[i])/2)*unit,5) for i,v in enumerate(pt)] for pt in corners]
        u,v = index%8*2,index//8*2
        face = {"texture":"#skin","uv":[u,v,u+2,v+2]}
        elements.append({"from":a,"to":b,"faces":dict.fromkeys("north south east west up down".split(),face)})
        if turn:
            elements[-1]["rotation"] = dict(axis=turn[0],angle=turn[1],origin=[(x+y)/2 for x,y in zip(a,b)])
    return elements, vertical_span(elements)


def write(key, model):
    (MODELS / (key+".json")).write_text(json.dumps(model,separators=(",",":"))+"\n",encoding="utf8")
    item = NS / "items/legendy" / (key+".json")
    if not item.exists():
        item.write_text(json.dumps({"model":{"type":"minecraft:model","model":PREFIX+key}},indent=2)+"\n")


def generate():
    SKINS.mkdir(exist_ok=True,parents=True)
    records,gaits = [],[]
    for hero in range(165):
        for stage in range(3):
            boxes,tags = [],[]
            name,size = family(hero).build(hero,stage,lambda *box: (boxes.append(box),tags.append(rig.current)))
            key = f"h{hero}" + (f"_s{stage*2}" if stage else "")
            elements,span = geometry(boxes,key)
            height = HEIGHTS[size][stage]
            gaits.append(walk(hero,stage,key,elements,tags,boxes,height,span))
            records.append(dict(id=hero,name=name,size=size,affinity=AFFINITY[hero%15],
                                form=stage+1,key=key,height=height,boxes=len(elements)))
            for star in (2*stage,2*stage+1):
                # Expedition.heroPose and moveCompanion: compensate star scale and 1 ± .13 bob.
                factor = 1.3+.18*star
                scale = round(16*height/span/factor,7)
                assert 0 < scale <= 4, (key,scale)
                lift = round((max(0,height/2-.79)+(.52 if flying(hero) else 0))*16/factor,6)
                display = {"fixed":{"scale":[scale]*3,"translation":[0,lift,0]},
                           "gui":{"rotation":[15,-25,0],"scale":[.8]*3}}
                if star%2:
                    write(f"h{hero}_s{star}",{"parent":PREFIX+key,"display":display})
                else:
                    ref = PREFIX+"v2/"+key
                    write(key,{"textures":{"skin":ref,"particle":ref},"elements":elements,"display":display})
            if stage==0:
                write("shadow_"+key,{"parent":PREFIX+key,"textures":dict.fromkeys(
                    ("skin","particle"),PREFIX+"silhouette"),"ambientocclusion":False})
    GAIT.parent.mkdir(exist_ok=True,parents=True)
    GAIT.write_text("# Generated by resourcepack/v2/build.py - how every companion moves when it follows its owner.\n"
                    "# hero stage legs|hop|glide, then for every leg: x y z of its joint (blocks from the display's\n"
                    "# origin at transformation scale 1, model axes) and the side of its step (1 or -1)\n"
                    + "".join(gaits),encoding="utf8")
    return records


def walk(hero, stage, key, elements, tags, boxes, height, span):
    """Cuts the legs out as models legendy/split/<key>_body and _leg<n> and returns the companion's line of
    chod.txt. Companions without marked legs hop (the round little spirits) or glide; flyers are not listed."""
    if flying(hero):
        return ""
    legs = {}
    for element,tag,box in zip(elements,tags,boxes):
        if tag is not None:
            # Front pair first, in each pair the left leg (x < 0) first.
            legs.setdefault((tag,box[1] > 0),[]).append(element)
    if not legs:
        round_spirit = family(hero) is spirits and hero >= 15 and hero % 15 == 3
        return f"{hero} {stage} {'hop' if round_spirit else 'glide'}\n"
    assert len(legs) in (2,4), key
    groups = [boxes for _,boxes in sorted(legs.items())]
    # Same display as the whole model of the form's first star (Expedition uses that size for cut models).
    factor = 1.3+.18*2*stage
    scale = round(16*height/span/factor,7)
    lift = round(max(0,height/2-.79)*16/factor,6)
    display = {"fixed":{"scale":[scale]*3,"translation":[0,lift,0]}}
    ref = PREFIX+"v2/"+key
    def part(name, chosen):
        model = {"textures":{"skin":ref,"particle":ref},"elements":chosen,"display":display}
        (MODELS/"split").mkdir(exist_ok=True)
        (MODELS/"split"/f"{key}_{name}.json").write_text(json.dumps(model,separators=(",",":"))+"\n",encoding="utf8")
        items = NS/"items/legendy/split"
        items.mkdir(exist_ok=True)
        (items/f"{key}_{name}.json").write_text(json.dumps(
            {"model":{"type":"minecraft:model","model":f"{PREFIX}split/{key}_{name}"}},indent=2)+"\n")
    leg_ids = {id(e) for group in groups for e in group}
    part("body",[e for e in elements if id(e) not in leg_ids])
    line = f"{hero} {stage} legs"
    for n,group in enumerate(groups):
        part(f"leg{n}",group)
        top = max(e["to"][1] for e in group)
        upper = [e for e in group if e["to"][1] > top-.01][0]
        middle = [(a+b)/2 for a,b in zip(upper["from"],upper["to"])]
        joint = [(middle[0]-8)/16*scale,(top-8)/16*scale+lift/16,(middle[2]-8)/16*scale]
        # Two legs: left and right step in turn. Four: the diagonal pairs step together.
        side = 1 if n in (0,3) else -1
        line += "  " + " ".join(f"{v:.4f}" for v in joint) + f" {side}"
    return line+"\n"


if __name__ == "__main__":
    generate()
