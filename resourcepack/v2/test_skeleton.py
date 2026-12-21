"""Run from resourcepack with python -m v2.test_skeleton."""
import json
from unittest.mock import patch
from . import build
from .skeleton import pose, Skeleton, verify


def check():
    lines=json.loads((build.ROOT/"v2/skeletons.json").read_text(encoding="utf8"))
    assert [r["id"] for r in lines]==list(range(165))
    count=0
    for line in lines:
        hero=line["id"]
        assert len(line["forms"])==3
        assert set(line["shared"])==set.intersection(*(set(f["bones"]) for f in line["forms"]))
        for t,form in enumerate(line["forms"]):
            rig=Skeleton()
            build.family(hero).build(hero,t,rig)
            key=form["key"]
            elements=json.loads((build.MODELS/(key+".json")).read_text())["elements"]
            with patch.object(build,"skin"):
                assert build.geometry(rig.boxes,key)[0]==elements,key
            bones=form["bones"]
            assert rig.bind(elements)==bones,key
            verify(hero,bones)
            indices=[]
            for name,node in bones.items():
                indices.extend(node["elements"])
                seen=set()
                while name:
                    assert name not in seen
                    seen.add(name)
                    name=bones[name]["parent"]
                assert "root" in seen
            assert sorted(indices)==list(range(len(elements)))
            for parent,child in (("spine","head"),("tail","fluke"),("front.L","weapon")):
                if child not in bones:
                    continue
                turns=pose(bones,{parent:(0,90,0)})
                i=bones[child]["elements"][0]
                x,y,z=bones[parent]["pivot"]
                assert all(abs(a-b)<1e-6 for a,b in zip(turns[i]([x+1,y,z]),[x,y,z-1]))
            count+=len(elements)
    print("165 lines, 495 rigs,",count,"elements OK")


if __name__=="__main__":
    check()
