"""Run python -m v2.release from resourcepack (Pillow + NumPy)."""
import json
from concurrent.futures import ProcessPoolExecutor
from zipfile import ZipFile, ZIP_DEFLATED
from PIL import Image, ImageDraw, ImageFont
import render3d
from .build import ROOT, NS, MODELS, PREFIX, SKINS, generate, flying

OUT = ROOT / "build/Pomocnicy-V2"
PRE = OUT / "previews"
ATLAS = OUT / "atlasy"


def preview(row):
    key = row["key"]
    model = render3d.load_model(PREFIX+key)
    image,_ = render3d.render(render3d.faces_of(model),448,-31,17,margin=.055)
    image.save(PRE / (key+".png"))


def validate(rows):
    assert len(rows)==495 and len({r["name"] for r in rows})==165
    shapes = set()
    for r in rows:
        key = r["key"]
        model = render3d.load_model(PREFIX+key)
        elements = model["elements"]
        shape = tuple(sorted(tuple(e["from"]+e["to"]) for e in elements))
        assert shape not in shapes, key
        shapes.add(shape)
        assert all(-16<=a<b<=32 for e in elements for a,b in zip(e["from"],e["to"]))
        # Check against actual transformed corners in the renderer.
        ys = [p[1] for corners,*_ in render3d.faces_of(model) for p in corners]
        span = max(ys)-min(ys)
        for star in range(2*r["form"]-2,2*r["form"]):
            alias = "h"+str(r["id"])+(f"_s{star}" if star else "")
            # The portraits of a form are shared by its two stars (legendy_portraits.py).
            for prefix in ("","big/") if star%2==0 else ("",):
                item = json.loads((NS/"items/legendy"/(prefix+alias+".json")).read_text())
                resolved = render3d.load_model(item["model"]["model"])
                assert resolved["elements"]==elements and resolved["textures"]==model["textures"]
            fixed = render3d.load_model(PREFIX+alias)["display"]["fixed"]
            assert abs(span/16*fixed["scale"][1]*(1.3+.18*star)-r["height"])<1e-5
            clearance = .87+fixed["translation"][1]*(1.3+.18*star)/16-r["height"]/2
            assert clearance > (.59 if flying(r["id"]) else .07)
        assert (SKINS/(key+".png")).is_file()


if __name__ == "__main__":
    PRE.mkdir(parents=True,exist_ok=True)
    ATLAS.mkdir(exist_ok=True)
    records = generate()
    validate(records)
    from .skeleton import export
    export()
    (OUT/"manifest.json").write_text(json.dumps(records,ensure_ascii=False,indent=2),encoding="utf8")
    with ProcessPoolExecutor(5) as pool:
        list(pool.map(preview,records,chunksize=3))
