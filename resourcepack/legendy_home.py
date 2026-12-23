"""Home screen of Legends. All coordinates use the 176 x 222 chest grid from HomeScreen.
The source atlas contains four transparent front renders of the game’s h45, egg100, h16 and h17.
No dependency on a running renderer or the order of the model generators.
"""
from pathlib import Path
import math
from PIL import Image, ImageDraw, ImageFont


def paint(m):
    s = m.s
    im = m.base_window()
    d = ImageDraw.Draw(im)
    atlas = Image.open(Path(__file__).with_name('legendy_home_art.png')).convert('RGBA')

    def sprite(index, x, y, w, h):
        crop = atlas.crop((index * 160, 0, index * 160 + 160, 160))
        m.put(im, crop, (x, y), w, h)

    def xy(ps):
        return [(s(x), s(y)) for x, y in ps]

    def poly(ps, color):
        d.polygon(xy(ps), fill=color)

    def line(ps, color, w=.5):
        d.line(xy(ps), fill=color, width=s(w), joint='curve')

    def rect(box, fill, r=0, border=None, width=.5):
        x, y, u, v = map(s, box)
        d.rounded_rectangle((x, y, u-1, v-1), radius=s(r), fill=fill, outline=border, width=s(width))

    def panel(box, top, bottom, stroke, radius=3):
        x, y, u, v = box
        m.paste_rounded(im, m.gradient((s(u-x), s(v-y)), top, bottom), box, radius)
        rect(box, None, radius, stroke)

    def label(x, y, txt, size, limit, color='#f7faff', anchor='mm'):
        m.G.font(5)
        for px in range(s(size), 11, -1):
            face = ImageFont.truetype(m.G._FONT_FILE, px)
            if d.textlength(txt, font=face) <= s(limit):
                break
        d.text((s(x), s(y+.45)), txt, font=face, anchor=anchor, fill='#081125')
        d.text((s(x), s(y)), txt, font=face, anchor=anchor, fill=color)

    def star(x, y, r, color='#ffe399'):
        poly([(x+math.cos(i*math.pi/4)*r*(.32 if i%2 else 1),
               y+math.sin(i*math.pi/4)*r*(.32 if i%2 else 1)) for i in range(8)], color)

    def crystal(x, y, r):
        def px(points):
            return [(x+u*r, y+v*r) for u, v in points]
        poly(px([(-1, -.18), (-.54,-.84), (.52,-.84), (1,-.18), (0,.94)]), '#95faff')
        poly(px([(-1,-.18), (1,-.18), (0,.94)]), '#00aff8')
        poly(px([(.42,-.18), (1,-.18), (0,.94)]), '#296eea')
        poly(px([(-.42,-.18), (.42,-.18), (0,.94)]), '#51eaff')
        poly(px([(-.52,-.8), (0,-.8), (-.45,-.18), (-.96,-.18)]), '#ffffff')

    # The two number bands leave 60 GUI pixels for a full ten-digit int at MenuArt.RIGHT.
    rect((0,0,176,222), '#091124', 4, '#4668a1', .75)
    rect((1,1,175,221), None, 3.5, '#141f3b')
    panel((4,4,172,33), '#243763', '#132241', '#38547e', 3)
    for x, y, r in [(9,11,1),(24,10,1.3),(29,21,.7),(11,27,.8),(79,21,1.1),(73,10,.75)]:
        star(x,y,r,'#88dcee')
    # Crown of Legends.
    poly([(10,15),(15,17),(19,10),(23,17),(28,15),(25,23),(13,23)],'#ffb342')
    poly([(10,15),(15,17),(19,10),(19,22),(13,22)],'#ffe997')
    line([(13,24),(25,24)],'#fff0a5',1.25)
    crystal(19,19,3.3)
    label(32,15,'Legendy',11.5,47, anchor='lm')
    label(32,25,'K O L O S E U M',4.2,46,'#86e8ff','lm')
    for y in [6,20]:
        rect((85,y,169,y+12), '#080f23', 2, '#395581')
    crystal(94,12.25,4.7)
    rect((90,22.25,98.25,30),'#a6c1ed',.5)
    rect((92,24,96.25,30),'#5145ac',1)
    rect((93,25,95.25,30),'#b692ff',.5)
    label(102,26,'Lochy',5.3,25,'#b4c9f0','lm')

    def tile(start, end, title, tint, border, wide=False):
        left, top = m.G.slot_xy(start)
        x, y = m.G.slot_xy(end)
        right, bot = x+18, y+18
        mid = (left+right)/2
        panel((left+.75,top+.75,right-.75,bot-.75),tint,'#101932',border)
        # Recessed label strip and highlight.
        line([(left+4,bot-10.5),(right-4,bot-10.5)],m.mix(tint,'#a5acc8',.18))
        label(mid,bot-6,title,6.1 if wide else 5.55,right-left-5)
        for xx, yy, r in [(-.32,7,.95),(.31,16,1.2),(.23,5.25,.65)]:
            star(mid+xx*(right-left),top+yy,r,border)
        return mid,top+12.7

    x, y = tile(9,20,'Mapa lochów','#18669a','#64e5ff',True)
    # Mossy hill, distant mountains, lit portal and stairs.
    poly([(9,52),(16,44),(23,49),(39,50),(49,43),(57,51),(58,58),(9,58)],'#16476a')
    poly([(9,55),(20,51),(35,52),(46,50),(59,55),(59,58),(9,58)],'#127674')
    for xp,yp in [(17,54),(22,55),(48,54),(52,56),(13,56)]:
        for i in range(3):
            u=1.5+i*.8
            poly([(xp-u,yp-4+i*2),(xp,yp-9+i*2),(xp+u,yp-4+i*2)],['#64f8b8','#26d594','#119280'][i])
    rect((26,41,42,55),'#1a2253',1)
    rect((28,42,40,55),'#42c9fc',1)
    rect((29,43,39,55),'#4d6ffa',1)
    rect((30,45,38,55),'#513bbe',1)
    for x in (24,40):
        for y in (41,45.5,50):
            rect((x,y,x+4.25,y+4.25),'#8daacd',.25)
            rect((x,y,x+4.25,y+.75),'#d0ecff')
    rect((23,39.5,45,42.5),'#d7eaff',.5)
    rect((24,41,44,42.5),'#738ebd')
    for j in range(3):
        rect((28-j*2,53+j*1.75,40+j*2,54.5+j*1.75),'#accef1')
    star(34,40,3)
    star(34,48,3,'#ecffff')
    x,y=tile(12,22,'Pomocnicy','#18666f','#48e8ca')
    sprite(0,x,y,23,20.5)
    x,y=tile(14,24,'Wylęgarnia','#613e94','#ce9dff')
    sprite(1,x,y,22.5,22)
    x,y=tile(16,26,'Zbrojownia','#815035','#ffbd6b')
    # Steel great helm with gold wings, a visor and a turquoise jewel.
    for sign in (-1,1):
        for k in range(3):
            u=x+sign*(12-k)
            poly([(x+sign*5,y-3+k*2),(u,y-8+k*3),(u-sign*1.25,y-3+k*3),
                  (x+sign*5,y+2+k*2)],['#fff4ba','#ffc442','#f08628'][k])
    poly([(x-7,y+6),(x-7,y-5),(x,y-9),(x+7,y-5),(x+7,y+6),(x,y+10)],'#eef9ff')
    poly([(x,y-9),(x+7,y-5),(x+7,y+6),(x,y+10)],'#96b2df')
    poly([(x-6,y-2),(x,y),(x+6,y-2),(x+5,y+1),(x+1,y+3),(x+1,y+7),
          (x-1,y+7),(x-1,y+3),(x-5,y+1)],'#0e1731')
    line([(x-7,y-4),(x,y-2),(x+7,y-4)],'#ffbd38',1.5)
    crystal(x,y-4,3.25)
    x,y=tile(27,38,'Próby Mistrzów','#842c4d','#ff8392',True)
    for side in (-1,1):
        for offset in range(3):
            k=x+side*(14+offset*3.1)
            poly([(k-2,94),(k,82+offset*3),(k+2,94)],'#b33b50')
    for sign in (-1,1):
        def sword(points,fill):
            poly([(x+sign*(u+v)*.7,y+(v-u)*.7) for u,v in points],fill)
        sword([(-12,-1),(-6,-1),(-6,1),(-12,1)],'#ffc450')
        sword([(-7,-2.3),(9,-2.3),(13,0),(9,2.3),(-7,2.3)],'#fff5e0')
        sword([(-7,0),(13,0),(9,2.3),(-7,2.3)],'#a4c7fb')
        sword([(-7.5,-5),(-5.4,-5),(-5.4,5),(-7.5,5)],'#ffb937')
    star(x,y,3,'#fff380')
    x,y=tile(30,40,'Gildia','#27519a','#76a7ff')
    for k,tint in [(1,'#ffb937'),(.88,'#fff3ad'),(.77,'#3470dc')]:
        poly([(x+u*k,y+v*k) for u,v in [(-9,-7),(0,-10),(9,-7),(8,4),(0,10),(-8,4)]],tint)
    star(x,y-1,6,'#ffe085')
    x,y=tile(32,42,'Statystyki','#165068','#51bedc')
    for i,cl in enumerate(['#57f2c9','#5ac4ff','#ffd556']):
        u=x-9+i*6.5
        rect((u,y+1-i*3.5,u+5,y+9),cl,.75)
        rect((u+.5,y+1-i*3.5,u+4.5,y+2-i*3.5),'#ffffff',.5)
    line([(x-10,y-2),(x-5,y-6),(x-2,y-4),(x+6.5,y-9)],'#d6faff',1.3)
    poly([(x+3,y-10),(x+9,y-11),(x+7,y-6)],'#d6faff')
    x,y=tile(34,44,'Duet','#67397a','#f0a2f9')
    sprite(2,x+5.25,y-3,18.5,15)
    sprite(3,x-5,y+3,19,15)

    panel((8,108,42,123),'#2d3856','#182541','#536687',2.5)
    line([(16,112),(12.5,115.5),(16,119)],'#b9cef3',1.25)
    label(29,115.5,'Lobby',5.5,20)
    panel((62,108,114,123),'#105a75','#14375b','#56cfff',2.5)
    m.put(im,m.pic_compass(),(71,115.5),12,12)
    label(95,115.5,'Kompas',6.3,32)
    # Slots 52 and 53 carry the help and close items.
    label(8,132,'Ekwipunek',5,33,'#8fa6cc','lm')
    line([(42,132),(169,132)],'#23345b',.5)
    for i in range(36):
        x, y = 7 + i%9 * 18, 139 + i//9 * 18 + (4 if i>=27 else 0)
        rect((x+.4,y+.4,x+17.6,y+17.6),'#101d35' if i<27 else '#172749',2,
             '#273c60' if i<27 else '#365381')
    return im
