"""Rigid anatomy in item coordinates. Retain the plain callable builder API."""
import json
from pathlib import Path
from math import sin, cos, radians


def part(writer, name):
    if hasattr(writer, 'active'):
        writer.active = name


class Skeleton:
    def __init__(self):
        self.active = "spine"
        self.boxes = []
        self.groups = {}

    def __call__(self, *box):
        bone = self.active.replace("*", ".L" if box[1] > 0 else ".R")
        self.groups.setdefault(bone, []).append(len(self.boxes))
        self.boxes.append(box)

    def bind(self, elements):
        if len(elements) != len(self.boxes) or not {"spine","head"} <= self.groups.keys():
            raise ValueError(list(self.groups))
        bones = {"root":dict(parent=None,pivot=[8,8,8],elements=[])}
        parents = {"spine":"root", "head":"neck" if "neck" in self.groups else "spine",
                   "weapon":"front.L", "fluke":"tail", "glove.L":"front.L", "glove.R":"front.R"}
        for name, ids in self.groups.items():
            parent = parents.get(name,"spine")
            # Use the proximal segment for the joint, not the centre of a long limb.
            first = elements[ids[0]]
            pivot = [(a+b)/2 for a,b in zip(first["from"],first["to"])]
            if parent != "root":
                base = elements[self.groups[parent][0]]
                for i in range(3):
                    anchor = max(base["from"][i],min(base["to"][i],pivot[i]))
                    pivot[i] = max(first["from"][i],min(first["to"][i],anchor))
            bones[name] = dict(parent=parent,pivot=[round(x,5) for x in pivot],elements=ids)
        return bones


def pose(bones, angles):
    """Return a point transform per element. Angles are local (x,y,z) in degrees."""
    unknown = angles.keys()-bones.keys()
    if unknown:
        raise KeyError(unknown)
    def transform(name, point):
        while name is not None:
            node = bones[name]
            pivot = node["pivot"]
            xyz = [a-b for a,b in zip(point,pivot)]
            for axis, angle in enumerate(angles.get(name,())):
                i,j = (axis+1)%3,(axis+2)%3
                c,s = cos(radians(angle)),sin(radians(angle))
                xyz[i],xyz[j] = c*xyz[i]-s*xyz[j],s*xyz[i]+c*xyz[j]
            point = [a+b for a,b in zip(xyz,pivot)]
            name = node["parent"]
        return point
    return {i: (lambda point,n=name: transform(n,point))
            for name,node in bones.items() for i in node["elements"]}


def verify(hero, bones):
    required = {"head","spine","root"}
    if hero in (5,10,11,38,53,98,128,158) or hero>=15 and hero%15==4:
        required.update(("wing.L","wing.R","tail"))
    if hero in (47,68,107,122,152):
        required.update(("fin.L","fin.R","tail"))
        if hero != 122:
            required.add("fluke")
    if hero>=15 and hero%15 in (0,5,6):
        required.add("tail")
        if hero!=81:
            required.update(("front.L","front.R","hind.L","hind.R"))
    if hero>=15 and hero%15==6:
        required.add("shell")
    for bone in bones:
        if bone.endswith((".R",".L")) and not bone.startswith("glove"):
            required.update((bone[:-1]+"R",bone[:-1]+"L"))
    if required-bones.keys():
        raise ValueError((hero,required-bones.keys()))


def export():
    from .build import family, MODELS
    lines=[]
    for hero in range(165):
        forms=[]
        for t in range(3):
            rig=Skeleton()
            name,size=family(hero).build(hero,t,rig)
            key=f"h{hero}"+(f"_s{t*2}" if t else "")
            elements=json.loads((MODELS/(key+".json")).read_text())["elements"]
            bones=rig.bind(elements)
            verify(hero,bones)
            forms.append(dict(key=key,bones=bones))
        shared = set.intersection(*(set(f["bones"]) for f in forms))
        lines.append(dict(id=hero,name=name,size=size,shared=sorted(shared),forms=forms))
    target=Path(__file__).with_name("skeletons.json")
    target.write_text(json.dumps(lines,ensure_ascii=False,separators=(",",":")).replace('},{"id":','},\n{"id":')+'\n',encoding="utf8")


if __name__=="__main__":
    export()
