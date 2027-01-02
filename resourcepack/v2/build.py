"""Companion geometry and per-form pixel materials. Run from resourcepack with python -m v2.build."""
import json
import random
from math import cos, sin, radians
from pathlib import Path
from PIL import Image
import legendy_companion_ghosts
from .skeleton import Skeleton, verify
from . import animals, people, spirits, wild

ROOT = Path(__file__).resolve().parents[1]
NS = ROOT / "pack/assets/mchosting"
MODELS = NS / "models/item/legendy"
SKINS = NS / "textures/item/legendy/v2"
HEIGHTS = ((.35,.65,1.10),(.50,.95,1.50),(.60,1.15,1.80),
           (.65,1.40,2.20),(.75,1.60,2.80),(.85,1.80,3.50))
AFFINITY = "Lód Wiatr Lód Ogień Piorun Cień Woda Wiatr Woda Piorun Ogień Ogień Woda Cień Lód".split()
PREFIX = "mchosting:item/legendy/"
GAIT = ROOT.parent / "legendy/src/main/resources/pomocnicy/chod.txt"
# A companion in the hand: where its feet are (sixteenths of a block from the place of an item), its pitch and yaw, and
# its size next to the picture in a slot. The player who holds it sees it stand on their hand and look at them
# (own_hand.py), the others see it upright in front of the fist, which the game raises by 18 degrees.
HELD = {"firstperson": ((-.9,3.9,-1.6),8,-28,.31), "thirdperson": ((0,4,-1.7),72,180,.45)}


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


def limits(elements):
    """The corners of the box around a model."""
    boxes = [bounds([e["from"],e["to"]], (e["rotation"]["axis"],e["rotation"]["angle"])
                    if "rotation" in e else None) for e in elements]
    return [min(a[i] for a,b in boxes) for i in range(3)], [max(b[i] for a,b in boxes) for i in range(3)]


def vertical_span(elements):
    lo,hi = limits(elements)
    return hi[1]-lo[1]


def held(lo, hi, gui):
    """The display settings for both hands. lo, hi: corners of the box around the model; gui: its scale in a slot."""
    x,y,z = (lo[0]+hi[0])/2-8, lo[1]-8, (lo[2]+hi[2])/2-8
    out = {}
    for place,(feet,pitch,yaw,size) in HELD.items():
        for hand,side in (("right",1),("left",-1)):         # the game mirrors the settings of the left hand
            a,b,scale = radians(pitch),radians(side*yaw),size*gui
            depth = z*cos(b)-x*sin(b)
            foot = side*(x*cos(b)+z*sin(b)), y*cos(a)-depth*sin(a), y*sin(a)+depth*cos(a)
            out[f"{place}_{hand}hand"] = {"rotation":[pitch,yaw,0],"translation":[round(p-scale*f,3)+0. for p,f in zip(feet,foot)],
                                          "scale":[round(scale,4)]*3}
    return out


def skin(colors, key):
    # 16px swatches with a bevel, clustered pigment and a stepped highlight.
    rng = random.Random(key)
    # Only as high as its swatches: every empty row costs room in the one picture of all items, which has to fit
    # into 8192 x 8192 (ItemAtlasTest). Up to 16 colours take two rows of eight, a quarter of the square.
    assert len(colors) <= 16
    image = Image.new("RGB", (128,32))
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
        u,v = index%8*2,index//8*8
        face = {"texture":"#skin","uv":[u,v,u+2,v+8]}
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
            rig = Skeleton()
            name,size = family(hero).build(hero,stage,rig)
            key = f"h{hero}" + (f"_s{stage*2}" if stage else "")
            elements,span = geometry(rig.boxes,key)
            bones = rig.bind(elements)
            verify(hero,bones)
            height = HEIGHTS[size][stage]
            gaits.append(cut(hero,stage,key,elements,bones,height,span))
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
                    write(key,{"textures":{"skin":ref,"particle":ref},"elements":elements,
                               "display":{**display,**held(*limits(elements),.8)}})
            if stage==0:
                write("shadow_"+key,{"parent":PREFIX+key,"textures":dict.fromkeys(
                    ("skin","particle"),PREFIX+"silhouette"),"ambientocclusion":False})
    GAIT.parent.mkdir(exist_ok=True,parents=True)
    GAIT.write_text("# Generated by resourcepack/v2/build.py from the skeletons (v2/skeleton.py) - the parts of every\n"
                    "# companion that the server moves (CompanionGait).\n"
                    "# hero stage walk|hop|glide|fly, then for every part: leg|arm|wing|fin|tail|head, x y z of its\n"
                    "# joint (blocks from the display's origin at transformation scale 1, model axes) and its side\n"
                    + "".join(gaits),encoding="utf8")
    legendy_companion_ghosts.build()
    return records


def moving(name, bones, span):
    """What the server does with bone ``name``: (kind, side) or None when it stays with the body."""
    base,_,side = name.partition(".")
    left = 1 if side == "L" else -1
    if base == "hind":
        return "leg",left
    if base == "front":
        # Arms hang from the shoulders, well above the hips; the front legs of a four-legged body do not.
        hind = bones.get("hind."+side)
        arm = hind is None or bones[name]["pivot"][1] > hind["pivot"][1]+.2*span
        return ("arm" if arm else "leg"),-left
    if base.startswith("leg"):
        return "leg",left if int(base[3:])%2 == 0 else -left
    if base.startswith("wing"):
        return "wing",left
    if base == "fin":
        return "fin",left
    if base.startswith("tail"):
        return "tail",-1 if "-" in base else 1
    if base == "head":
        return "head",1
    return None


def cut(hero, stage, key, elements, bones, height, span):
    """Cuts the moving parts of the skeleton (legs, arms with what they hold, wings, fins, tails, the head) out as
    models legendy/split/<key>_p<n>, leaves the rest as <key>_body and returns the companion's line of chod.txt."""
    parts = {}
    for name,bone in bones.items():
        # What hangs on a moving part (the weapon in a hand, a glove, the fluke of a tail) moves with it.
        owner = name
        while owner is not None and moving(owner,bones,span) is None:
            owner = bones[owner]["parent"]
        if owner is not None and bone["elements"]:
            parts.setdefault(owner,[]).extend(bone["elements"])
    # Same display as the whole model of the form's first star (Expedition uses that size for cut models).
    factor = 1.3+.18*2*stage
    scale = round(16*height/span/factor,7)
    lift = round((max(0,height/2-.79)+(.52 if flying(hero) else 0))*16/factor,6)
    display = {"fixed":{"scale":[scale]*3,"translation":[0,lift,0]}}
    ref = PREFIX+"v2/"+key
    def save(name, chosen):
        model = {"textures":{"skin":ref,"particle":ref},"elements":[elements[i] for i in sorted(chosen)],
                 "display":display}
        (MODELS/"split").mkdir(exist_ok=True)
        (MODELS/"split"/f"{key}_{name}.json").write_text(json.dumps(model,separators=(",",":"))+"\n",encoding="utf8")
        items = NS/"items/legendy/split"
        items.mkdir(exist_ok=True)
        (items/f"{key}_{name}.json").write_text(json.dumps(
            {"model":{"type":"minecraft:model","model":f"{PREFIX}split/{key}_{name}"}},indent=2)+"\n")
    taken = {i for ids in parts.values() for i in ids}
    save("body",[i for i in range(len(elements)) if i not in taken])
    kinds = [moving(name,bones,span)[0] for name in parts]
    round_spirit = family(hero) is spirits and hero >= 15 and hero % 15 == 3
    line = f"{hero} {stage} " + ("fly" if flying(hero) else "walk" if "leg" in kinds else
                                 "hop" if round_spirit else "glide")
    for n,(name,ids) in enumerate(parts.items()):
        save(f"p{n}",ids)
        kind,side = moving(name,bones,span)
        pivot = bones[name]["pivot"]
        joint = [(pivot[0]-8)/16*scale,(pivot[1]-8)/16*scale+lift/16,(pivot[2]-8)/16*scale]
        line += f"  {kind} " + " ".join(f"{v:.4f}" for v in joint) + f" {side}"
    # Parts of an earlier shape (wings that were taken off) must not stay behind in the pack.
    for folder in (MODELS/"split",NS/"items/legendy/split"):
        n = len(parts)
        while (old := folder/f"{key}_p{n}.json").exists():
            old.unlink()
            n += 1
    return line+"\n"


if __name__ == "__main__":
    generate()
