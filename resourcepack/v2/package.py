"""Package the verified renders and a standalone Minecraft overlay."""
import json
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
from PIL import Image, ImageDraw, ImageFont
from .release import ATLAS, PRE, OUT, ROOT, NS, SKINS


def font(size, bold=False):
    for name in (("arialbd.ttf","DejaVuSans-Bold.ttf") if bold else ("arial.ttf","DejaVuSans.ttf")):
        try:
            return ImageFont.truetype(name,size)
        except OSError:
            pass
    return ImageFont.load_default(size)


def sheets(rows):
    for start in range(0,len(rows),15):
        page = start//15+1
        canvas = Image.new("RGB",(1500,1940),"#090f23")
        draw = ImageDraw.Draw(canvas)
        draw.text((50,39),"LEGENDY    /    POMOCNICY     •     V2.1",font=font(22,True),fill="#ffcc72")
        draw.text((1440,39),f"{page:02}   /   33",anchor="ra",font=font(22),fill="#a5b6d6")
        centers = (550,900,1280)
        for x,title in zip(centers,("I    ·    0–1 ★","II    ·    2–3 ★","III    ·    4–5 ★")):
            draw.text((x,104),title,anchor="mm",font=ImageFont.truetype(
                "seguisym.ttf" if Path("C:/Windows/Fonts/seguisym.ttf").exists() else "DejaVuSans.ttf",26),fill="#f3f6ff")
        for j,r in enumerate(rows[start:start+15]):
            y = 144+j//3*352
            col = j%3
            if col==0:
                draw.rounded_rectangle((24,y,1476,y+340),22,fill=("#111c37","#101931")[j//3%2])
                draw.text((54,y+77),f"h{r['id']:03}",font=font(22,True),fill="#ffcc72")
                lines = [""]
                for word in r["name"].split():
                    if draw.textlength(lines[-1]+word,font=font(29,True))>305:
                        lines.append("")
                    lines[-1]+=word+" "
                draw.multiline_text((54,y+119),"\n".join(lines),font=font(29,True),fill="#f6f7ff",spacing=6)
                draw.text((54,y+235),r["affinity"],font=font(23),fill="#97c9ee")
            im = Image.open(PRE/(r["key"]+".png"))
            im = im.crop(im.getbbox())
            n = (177,234,273)[col]
            im.thumbnail((330,n),Image.Resampling.LANCZOS)
            x = centers[col]
            canvas.paste(im,(x-im.width//2,y+280-im.height),im)
            label = f"{r['height']:.2f}".replace(".",",")
            draw.text((x,y+310),label,anchor="mm",font=font(22),fill="#adbfda")
        canvas.save(ATLAS/f"{page:02}.png")


def gallery(rows):
    baseline = ROOT/"build/Legendy-V2-806fcd1c.zip"
    history = OUT/"poprzednie"
    extras = []
    if baseline.is_file():
        history.mkdir(exist_ok=True)
        with ZipFile(baseline) as z:
            for r in rows:
                key = r["key"]
                im = Image.open(BytesIO(z.read(f"previews/{key}.png")))
                im.thumbnail((256,256),Image.Resampling.LANCZOS)
                path = history/(key+".webp")
                im.save(path,quality=82)
                extras.append(path)
    template = (ROOT/"v2/gallery.html").read_text(encoding="utf8")
    page = OUT/"Galeria.html"
    page.write_text(template.replace("__DATA__",json.dumps(rows)).replace(
        "__HISTORY__",json.dumps(bool(extras))),encoding="utf8")
    if extras:
        board = Image.new("RGB",(1080,1320),"#090f23")
        pen = ImageDraw.Draw(board)
        for column,title in enumerate(("V2   /   POPRZEDNIO","V2.1   /   TERAZ")):
            pen.text((445+column*385,45),title,font=font(22,True),anchor="mm",fill="#ffcc72")
        for j,hero in enumerate((45,10,21,28,105)):
            r = rows[hero*3+2]
            y = 82+j*245
            pen.rounded_rectangle((14,y,1066,y+235),18,fill="#111c37")
            pen.text((36,y+55),f"h{hero}   /   III",font=font(20,True),fill="#8dd8ff")
            pen.multiline_text((36,y+96),r["name"].replace(" ","\n"),font=font(26,True),fill="white")
            for x,path in ((445,history/(r["key"]+".webp")),(830,PRE/(r["key"]+".png"))):
                im = Image.open(path).convert("RGBA")
                im = im.crop(im.getbbox())
                im.thumbnail((345,216),Image.Resampling.LANCZOS)
                board.paste(im,(x-im.width//2,y+118-im.height//2),im)
        board.save(OUT/"Porownanie.png")
        extras.append(OUT/"Porownanie.png")
    return [page,*extras]


def package(rows):
    overlay = OUT/"Legendy-V2-pack.zip"
    with ZipFile(overlay,"w",ZIP_DEFLATED) as z:
        def add(p):
            z.write(p,p.relative_to(ROOT/"pack"))
        add(ROOT/"pack/pack.mcmeta")
        add(SKINS.parent/"silhouette.png")
        for r in rows:
            add(SKINS/(r["key"]+".png"))
            keys = [r["key"],f"h{r['id']}_s{r['form']*2-1}"]
            if r["form"]==1:
                keys.append(f"shadow_h{r['id']}")
            for key in keys:
                for folder in ("models/item/legendy","items/legendy"):
                    add(NS/folder/(key+".json"))
                    if not key.startswith("shadow"):
                        add(NS/folder/"big"/(key+".json"))
    with ZipFile(overlay) as z:
        assert len(z.namelist())==4787 and z.testzip() is None
    archive = ROOT/"build/Legendy-Pomocnicy-V2.1.zip"
    extra = gallery(rows)
    with ZipFile(archive,"w",ZIP_DEFLATED) as z:
        for path in [overlay,OUT/"manifest.json",*extra,*sorted(ATLAS.glob("*.png")),*sorted(PRE.glob("*.png"))]:
            z.write(path,path.relative_to(OUT))
        for path in [ROOT/"render3d.py",ROOT/"generator.py",ROOT/"legendy.py",*sorted((ROOT/"v2").glob("*.py"))]:
            z.write(path,path.relative_to(ROOT.parent))
        z.write(ROOT/"v2/README.md","README_DLA_CLAUDE.md")
        z.write(ROOT/"v2/skeletons.json","resourcepack/v2/skeletons.json")
        z.write(ROOT/"v2/gallery.html","resourcepack/v2/gallery.html")
    with ZipFile(archive) as z:
        assert z.testzip() is None
        print(archive,archive.stat().st_size)


if __name__=="__main__":
    data = json.loads((OUT/"manifest.json").read_text(encoding="utf8"))
    sheets(data)
    package(data)
