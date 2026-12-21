"""Winged companions, colony spirits, arachnids and constructs. Front is +Z."""
from .skeleton import part
from math import sin, cos, pi

# Each regional species has its own body plan. Lists follow Roster region order.
SWARM = [
    ("Pszczoła miodowa", 5, 6, 3, 3, "ffb51c"),
    ("Skarabeusz słońca", 7, 7, 2, 3, "149aaa"),
    ("Ćma śnieżna", 4, 5, 5, 2, "c1dbff"),
    ("Ważka rafowa", 3, 11, 6, 2, "52e5cf"),
    ("Biedronka zarodnikowa", 7, 5, 2, 3, "f63444"),
    ("Szerszeń lawowy", 4, 9, 3, 3, "f85320"),
    ("Modliszka bambusowa", 3, 6, 2, 2, "9edb34"),
    ("Motyl pryzmatyczny", 3, 4, 6, 1, "b566ff"),
    ("Świetlik burzowy", 4, 7, 3, 2, "414dcc"),
    ("Jelonek gwiezdny", 6, 8, 2, 3, "5739a7"),
]
COLONY = [
    ("Kiełek paproci", 6, 5, 1), ("Kaktusowy pąk", 5, 7, 2),
    ("Bałwanek zamieci", 6, 6, 3), ("Meduza koralowa", 8, 4, 4),
    ("Muchomorek", 8, 6, 5), ("Kropelka wulkanu", 7, 4, 6),
    ("Lotosowy duszek", 5, 5, 7), ("Bryłka ametystu", 6, 5, 8),
    ("Chmurka gradowa", 9, 4, 9), ("Czarna dziura", 5, 6, 10),
]
BIRDS = [
    ("Puszczyk dębowy", 6, 2, 4, 1), ("Sokół pustyni", 5, 3, 6, 2),
    ("Puchacz śnieżny", 7, 2, 3, 1), ("Zimorodek pereł", 4, 1, 4, 4),
    ("Dudek zarodników", 4, 3, 5, 3), ("Sęp popiołów", 4, 5, 6, 3),
    ("Żuraw jadeitowy", 3, 6, 4, 4), ("Sowa geody", 7, 1, 5, 1),
    ("Orzeł błyskawic", 6, 3, 7, 3), ("Paw kosmosu", 4, 4, 8, 2),
    ("Nocny Kruk", 5, 2, 5, 3), ("Szafirowy Feniks", 5, 4, 9, 2),
]
CRAWLERS = [
    ("Skakun mchowy", 4, 4, 3), ("Skorpion wydm", 4, 7, 2),
    ("Kosarz lodowca", 3, 3, 6), ("Krab głębin", 8, 4, 2),
    ("Pajęczak grzybni", 6, 6, 3), ("Ptasznik magmy", 7, 7, 4),
    ("Stonoga cesarska", 4, 12, 2), ("Roztocz kryształów", 5, 5, 3),
    ("Tkacz piorunów", 3, 7, 5), ("Pająk orbitalny", 6, 8, 4),
]
TITANS = [
    ("Ent pradawny", 7, 6, 4), ("Kolos słoneczny", 9, 5, 5),
    ("Yeti lodowcowe", 10, 4, 4), ("Tytan z kotwicą", 8, 5, 3),
    ("Olbrzym hubowy", 7, 4, 3), ("Piec bazaltu", 9, 4, 4),
    ("Strażnik pagody", 6, 6, 3), ("Gigant kwarcowy", 8, 7, 5),
    ("Automat burzy", 7, 5, 4), ("Monolit Kresu", 6, 7, 3),
    ("Kamienny Strażnik", 7, 4, 3), ("Iskra", 5, 4, 2), ("Demon Otchłani", 8, 6, 4),
]
# Shell, shadow, trim, light, energy
PALETTE = [
    "698948 503531 a1cf39 fff4ca ffe24d", "dfa657 884021 ffc654 fff0c3 0ef3d0",
    "e2f4ff 4b72b5 7ab7ee ffffff 43e7ff", "299caa 233965 ff8088 ffe6df 52ffe7",
    "cc2441 70243d f78487 fff2dc c0ef38", "493950 241d32 ed3922 ffa539 ffea62",
    "228865 143538 b1d94c fff3cd ffce5f", "8751d3 382575 df96ff ffeaff 63ebff",
    "5248b4 252458 ffd148 e4edff 57eaff", "383075 191531 a870ff fdf6ff ffda66",
    "292557 14112c 574dd5 d4eaff 55ffff", "175ee9 1b32b1 ffc751 ecffff 36dfff",
    "868595 332f41 57546a e1ffc3 9cee28", "df4218 722224 ff9311 ffff86 ffe441",
    "362744 1c182e b91342 ff3256 19e6ff",
]
INK, WHITE, GOLD = "16122b", "fffaff", "ffbc41"


def build(hero, stage, b):
    s = stage
    i, role = divmod(hero, 15)
    i -= 1
    if hero < 15:
        role, i = {0:(9,10),3:(9,11),5:(4,10),10:(4,11),13:(9,12)}[hero]
    main, dark, edge, light, gem = PALETTE[i + (2 if role == 9 and i >= 10 else 0)].split()

    def pair(c,x,y,z,w,h,d):
        for side in (-1,1):
            b(c,side*x,y,z,w,h,d)

    def eyes(x,y,z,r=1,c=INK):
        pair(c,x,y,z,r,1.35*r,.32)
        pair(WHITE,x-.19*r,y+.31*r,z+.17,r*.36,r*.39,.12)

    def star(x,y,z,r):
        b(gem,x,y,z,.42*r,2*r,.3)
        b(gem,x,y,z,1.65*r,.48*r,.36)
        b(WHITE,x,y,z+.21,.4*r,.45*r,.15)

    def halo(y,z,r):
        for n in range(24):
            a=n*pi/12
            b(GOLD if n%3 else light,r*cos(a),y+r*sin(a),z,.32*r,.32*r,.45)
            if n%3==0:
                star(1.25*r*cos(a),y+1.25*r*sin(a),z,.22*r)

    if role == 1:
        name,w,d,span,legs,coat = SWARM[i]
        # Abdomen and a segmented throat instead of one continuous block.
        d=d*(.59+.22*s)
        w=w*(.73+.16*s)
        y=5
        rise=(1+1.6*s if i==6 else .68*s)
        f=d/2+3
        for k in range(4+s):
            t=k/(3+s)
            z=d*(.5-t)
            r=(.69+.38*sin(pi*t))
            color=coat if k%2 else (INK if i==0 else dark)
            b(color,0,y-t*s,z,w*r,(3.8+s)*r,d/(3+s)+.21)
        if i in (1,4,9):
            pair(coat,w/4,y+1.34,0,w*.5,2.4,d+.3)
            for k in (-1,1):
                pair(INK if i==4 else GOLD,w*.29,y+2.55,k*d*.26,1,.25,1)
        if i in (0,3,5,8):
            part(b, 'tail')
            for k in range(2+s):
                r=(3+k*.43 if i==8 else 2.4-k*.49)
                b(gem if i==8 else dark,0,y-s+k*.42,-d/2-k,r,r,1.3)
        for k in range(legs):
            part(b, f"leg{k}*")
            x=w*.29
            z=(k-(legs-1)/2)*1.62
            pair(dark,x,y-1.6-s*.64,z,.83,2.35+s*.46,.84)
            pair(GOLD if s else dark,x,y-2.65-s*.83,z+.15,1.14,1.12,1.23)
        part(b, 'neck')
        b(light,0,y+rise*.6,f-3.1,4+s,4+rise,2.7)
        part(b, 'head')
        b(coat,0,y+rise,f-1.56,6,4.91,3.8)
        pair(light,2.9,y+rise-.3,f-1.46,.65,2.9,2.67)
        b(coat,0,y+rise+2.14,f-1.44,4.59,1.41,3.1)
        eyes(1.59,y+rise+.45,f+.41,1.27)
        pair("ff8787",1.94,y+rise-.68,f+.4,1.08,.46,.32)
        b(INK,0,y+rise-.85,f+.44,1.25,1,.25)
        b("ff6989",0,y+rise-1.16,f+.6,.96,.32,.15)
        for k in range(2+s):
            x=1+k*(.87 if i==9 else .52)
            pair(INK,x,y+rise+2+s*.24+k,f-1,.98,1.31,.86)
            if i in (2,9):
                pair(edge,x+.74,y+rise+2+s*.24+k,f-1,1.31,.56,.67)
        pair(GOLD,x,y+rise+4+s*1.24,f-1,1.15,1,1)
        if i==6:
            part(b, 'front*')
            pair(main,3.8,y+rise-1,f,1.5,4+s,1.5)
            for k in range(2+s):
                pair(light,3.8,y+rise-2+k*.72,f+k,1,1.31,1.43)
        wing=light if not s else ("ffb227" if i==0 else coat)
        for j in range(1+int(s>0 or i in (2,3,7))):
            part(b, "wing1*" if j else "wing*")
            count=span+s*2-j+1
            for k in range(count):
                x=w*.41+k*1.29
                yy=y+1.42+k*((-.46 if i in (2,7) else .18) if j else (1.32 if i in (2,7) else .8))
                zz=.26-j*2.85-k*.51
                h=1.47+(2+s)*sin(pi*(k+.5)/count)
                pair(wing,x,yy,zz,1.71,h,1.69)
                pair(gem if k%3 else light,x,yy+h*.45,zz,1.74,.65,1.83)
                if s:
                    pair(light if k%2 else gem,x,yy-.25,zz+.84,.81,.94,.33)
        part(b, 'head')
        if s:
            for n in range(5):
                b(light,(n-2)*1.14,y+rise-2.37+abs(n-2)*.49,f-1,1.38,1.56,1.68)
            if i==0:
                pair(GOLD,2.43,y-2,f-2,1.56,1.7,1.52)
                pair("ff7116",2.43,y-2.5,f-2,1.72,.59,1.69)
        if s==2:
            if i in (0,1,8):
                halo(y+rise+5,-1,3.2)
            else:
                for k in range(3):
                    pair(edge,3+k*.55,y-1-k,-2-k,2.1,1.51,2.3)
            star(0,y+rise+2,f+.47,1.12)
        return name, 0 if i not in (1,5,6,9) else 1

    if role == 3:
        name,w,h,_=COLONY[i]
        w+=1.34*s
        h+=(2.3 if i in (1,2,7) else .99)*s
        y=h/2+1+s
        b(main,0,y,0,w,h*.75,w*.81)
        b(edge,0,y+h*.39,0,w*.81,h*.33,w*.71)
        b(dark,0,y-h*.39,0,w*.87,h*.23,w*.72)
        pair(main,w*.48,y-.36,0,1.21,h*.59,w*.61)
        part(b, 'head')
        eyes(w*.23,y+.46,w*.41,1.33)
        pair("ff958c",w*.29,y-.73,w*.415,1.04,.42,.38)
        b(INK,0,y-.8,w*.41,1.39,1.11,.42)
        b("ff728c",0,y-1.1,w*.41+.25,1,.43,.15)
        part(b, 'hind*')
        if i not in (3,8,9):
            pair(edge,w*.28,(1+s)/2,0,1.8,1+s,2)
        part(b, 'front*')
        if s:
            pair(main,w*.55,y-.7,0,2+s,2,2)
            pair(edge,w*.64,y+.4,.51,1.6,2+s,1.6)
            part(b, 'spine')
            if i in (3,8,9):
                for n in range(3+s):
                    pair(gem if n%2 else edge,w*.32+sin(n),y-h*.42-n,0,1.21,1.63,1.2)
            if i==4:
                b("7e9f27",0,y+h*.54,0,w+1,.87,w*.87)
                for k in range(4):
                    pair(light,1+k,y+h*.48,k*.72,.86,1.54,1)
            if s==2 and i in (0,1,6):
                for k in range(4):
                    pair(edge if i!=6 else "ff93c2",w*.36+k*.85,y-h*.45+k*.89,-2,2,2.4,2.5)
            if s==2 and i in (2,5,7):
                for k in range(4):
                    pair(gem,w*.61,y+1+k,-k*.68,1.2,2,1.71)
        part(b, 'head')
        top=y+h*.59
        for k in range(-s,s+1):
            x=k*w*.18
            a=top-abs(k)*.69+(.14*s if not k else 0)
            if i in (0,1,6):
                b(dark,x,a+1,0,.7,3,.7)
                for q in (-1,1):
                    b(edge if i!=6 else "ff93c2",x+q,a+1.6,q,2,1.12,2.4)
                b(gem,x,a+2.6,0,1.3,1.6,1.3)
            elif i==4:
                b(light,x,a+1-s/2,-k,1.23,2.6+s,1.23)
                b(main,x,a+2,-k,3,1,3)
                b(edge,x,a+2.73,-k,2,.61,2)
                b(WHITE,x-.4,a+3,-k,.7,.25,.7)
            elif i in (2,5,7):
                b(edge,x,a+.8,-k,1.65,2.6,1.8)
                b(gem,x,a+2.4,-k,.81,1.6,.81)
            else:
                b(edge,x,a,-k,2.55,2,2.2)
                for n in range(2+s):
                    b(gem if n%2 else edge,x+sin(n+k),s+1-n*.8,-k,1,1.21,1)
        if i==2:
            b("ff8932",0,y,w*.41+1,.75,.67,2)
        if s and i==4:
            # The colony fuses into an umbrella cap with hanging gills.
            b(light,0,top-.12,0,w+2.1,1.28,w*.94)
            b("b51a36",0,top+.73,0,w+2.52,1.13,w)
            b(main,0,top+1.57,0,w-.38,1.42,w*.78)
            for j in range(-s,s+1):
                b(WHITE,j*2.37,top+.81,w*.49,.96,1.14,.42)
        part(b, 'spine')
        if s and i==3:
            for j in range(2+s):
                pair(gem if j%2 else edge,w*.35,y-h*.33-j*1.21,1.66+sin(j),1.18,1.71,1.23)
            b(light,0,top-.62,0,w+.81,.91,w*.94)
        if s and i==5:
            for j in range(2+s):
                pair(edge,w*.38+j*.91,top+j*.91,-1,1.51,2.38,1.68)
            pair(gem,w*.72,y-1.11,1.36,2.62+s,2.62+s,2.96)
        if i==9 or (s==2 and i in (3,8)):
            for n in range(12):
                a=n*pi/6
                b(light if i!=9 else GOLD,w*.8*cos(a),y+sin(a)*2,w*.68*sin(a),2.6,.59,2.4)
        if i in (1,7,9):
            for n in range(2+s):
                pair(light,w/2,y+n-h*.25,1,1.35,.61,.62)
        return name, 0 if i not in (3,5,9) else 3

    if role==4:
        name,w,neck,span,beak=BIRDS[i]
        # Streamlined spine, folded talons and a fanned tail in flight.
        chest=w*.6+1+s*.75
        depth=5+s*2
        y=5
        b(main,0,y,0,chest,4+s,depth)
        b(dark,0,y+.41,-depth*.4,chest*.8,3+s,depth*.61)
        part(b, 'hind*')
        pair(dark,chest*.22,y-1.6-.5*s,-1,1.31,1.72,2.4)
        pair(GOLD,chest*.22,y-2.36-.5*s,-.6,1.14,.86,1.85)
        for q in (-.32,.32):
            pair(GOLD,chest*.22+q,y-2.71-.5*s,.41,.42,.76,.98)
        part(b, 'spine')
        bib=light if i!=10 else edge
        for k in range(s+2):
            b(bib,0,y+.24-k*.77,depth/2-k*.3,chest*.89-k*.53,1.39,1.98)
        f=depth/2+neck*(.37+s*.24)
        a=y+1.62+neck*s*.29
        part(b, 'neck')
        for k in range(3):
            b(main,0,y+1+(a-y-1)*k/3,depth/2-1+(f-depth/2)*k/3,3,3,3)
        part(b, 'head')
        face=5.6+s*.49 if i in (0,2,7) else 5.2+.22*s
        b(main,0,a,f,face,4.4,4.31)
        b(main,0,a+2.18,f-.33,face*.79,.94,3.8)
        pair(bib,1.22,a-.18,f+2,2.42,3.24,.75)
        eyes(1.34,a-.07,f+2.43,1.25,INK if i!=10 else gem)
        if s:
            pair(edge,1.8,a+1.11,f+2.4,2,.48,.52)
            pair(main,2.83,a-.72,f+.45,1.35,1.9,2.47)
        bill=GOLD if i!=10 else "625878"
        length=beak*(.58+.22*s)
        b(bill,0,a-.72,f+2.6,1.4,1.18,1.13)
        b(bill,0,a-.95,f+3+length*.5,.92,.72,length)
        b(dark,0,a-1.38,f+2.85,.94,.29,.88)
        if i in (0,2,7):
            for k in range(2+s):
                pair(edge,2+k*.53,a+1.6+k*.78,f-k*.45,1.62,1.39,1.54)
        else:
            for k in range(1+s*2):
                b(edge if i!=10 else dark,0,a+2.23+k*.56,f-k,1.7,1.25,2)
                if i in (4,11):
                    pair(bill,.94,a+2.27+k*.38,f-k,1.14,1.3,1.77)
        part(b, 'wing*')
        # Curved leading edge, separate coverts and tapered flight feathers.
        n=4+s*3+span//3
        # A diving falcon, gliding owls and a steep phoenix upstroke.
        slopes=(.68,.37,.56,.67,1,.41,1.08,.91,.74,.72,.84,1.24)
        for k in range(n):
            t=k/(n-1)
            x=chest*.42+k*(.94+.08*s)
            yy=y+1+t*(3+s*3.68)*slopes[i]+sin(t*pi)*(2.38 if i in (1,5,8,10) else -1.12)
            zz=.36-k*(.31 if i not in (1,3) else .77)
            length=(2+1.35*s)*(.3+.81*sin(pi*(t+.11)*.87))
            pair(main,x,yy,zz,1.78,2.15,2.98)
            pair(edge,x,yy+.85,zz+.19,1.92,.88,3.02)
            pair(dark,x,yy-length*.5,zz-.7,1.78,length+1.5,2.31)
            pair(bib if i in (2,6) else edge,x,yy-length,zz-.98,1.6,1.75,2.53)
            pair(gem if i!=10 else edge,x,yy-length-.88,zz-1.42,1.23,1.2,2.06)
            if s and k%2:
                pair(main,x,yy-length*.3,zz+.55,1.42,length*.73,1.91)
            if s==2 and k%3==2:
                for q in (-1,1):
                    star(q*x,yy-.3,zz+1.61,.68)
            if s and k>=n//2:
                # Swept outer flight feathers, white tips on arctic and coastal birds.
                for side in (-1,1):
                    b(light if i in (2,3,6) else gem if i==11 else edge,
                      side*(x+.81),yy-length-.61,zz-2.22,1.24,1.02,3.8+s,("y",-22.5*side))
        part(b, 'tail')
        for k in range(3+s*(3 if i==11 else 2)):
            x=.48+k*(1.13 if i==9 else .28)
            yy=y+k*(1.49 if i==9 else -.51 if i in (1,3,5) else -.99)
            zz=-depth*.5-k*1.15
            pair(main,x,yy,zz,2,1.84,2.42)
            pair(edge,x+.58,yy+.55,zz,1.24,.94,2)
            if i==9 or (s==2 and i in (3,8)):
                pair(gem,x,yy+.9,zz,.78,.56,1.05)
            if i==11:
                pair(GOLD,x+sin(k)*1.5,yy-1,zz,1.73,1.14,2.12)
        if i==9 and s:
            for j in range(-s-1,s+2):
                for n in range(1,5+s):
                    b(edge if n==4+s else main,j*n*.53,y+1.55*n,-depth*.51-n,2.22,2.2,2.13)
                b(gem,j*n*.53,y+1.55*n,-depth*.51-n+1.1,1.32,1.48,.46)
        part(b, 'hind*')
        if i==6:
            pair(dark,.75,y-2,-depth*.7,1,1.24,depth)
            pair(GOLD,.75,y-2,-depth*1.2,1.17,1.33,2)
        part(b, 'head')
        if i in (1,5,8) and s:
            for side in (-1,1):
                b(dark,side*1.45,a+.84,f+2.67,2.39,.51,.51,("z",side*22.5))
            b(bill,0,a-1.42,f+3+length,.91,1.26,.86,("x",-22.5))
        if s or hero==5:
            star(0,a+1.74,f+2.37,.91)
        part(b, 'spine')
        if s==2:
            b(GOLD,0,y-.51,depth/2+1.15,1.8,1.8,.56)
            star(0,y-.51,depth/2+1.52,.85)
        return name, 4 if i in (8,9,11) else 1

    if role==7:
        name,w,d,leg=CRAWLERS[i]
        y=leg*.61+1+s*.53
        w+=s*1.11
        d+=s*.72
        b(main,0,y,0,w,3+s,d)
        for k in range(3+s):
            t=k/(2+s)
            r=.82+.48*sin(t*pi)
            b(edge if k%2 else dark,0,y+.61,d*(t-.5),w*r,(3+s)*r,d/(2+s)+.24)
        f=d/2+2
        part(b, 'head')
        b(main,0,y,f-1,5+s,4,3)
        eyes(1.13,y+.44,f+.54,1.63)
        eyes(2.15+s*.32,y+1.13,f+.55,.69)
        pair(light,.82,y-1.46,f+.61,.72,1.68,.78)
        pair(light,1.68,y-1.34,f+.71,.51,1.19,.57)
        for k in range(8 if i==6 else 4):
            part(b, f"leg{k}*")
            t=(k+.5)/(8 if i==6 else 4)-.5
            z=d*t
            x=w*.5+1+s+cos(z*.71)
            knee=y+.6+s*.78
            r=.89+.23*s
            if x-1.6>w*.4:
                pair(dark,(x-1.6+w*.4)/2,y,z,x-1.6-w*.4+1,r+.43,r+.39)
            for n in range(3):
                pair(dark,x-1.6+n,y+(knee-y)*n/2,z+t*n,1.72,r+.52,r+.34)
            pair(edge,x+1,knee,z+t*2,1.6,1.66,1.57)
            for n in range(4):
                pair(main if n!=1 or not s else GOLD,x+1+n*.61,knee*(.875-n*.25),z+t*(2+n),r,knee*.27,r)
            pair(gem,x+2.88,.54,z+t*5,.78,1.08,.94)
        part(b, 'head')
        if s:
            pair(edge,2.58,y-.52,f+.34,1,1.1,1.75)
            if s==2:
                pair(light,2.73,y-1.23,f+1.21,.66,1.29,.81)
                star(0,y+1.65,f+.61,.75)
        part(b, 'front*')
        if i in (1,3):
            pair(dark,3.3,y,f,1.2,1.2,4)
            pair(edge,3.3,y,f+2,2,2.3,2.6)
            pair(edge,3.3,y+1.56,f+1.7,1.5,.78,2)
        if i==1:
            part(b, 'tail')
            for n in range(4+s):
                b(edge if n<3+s else dark,0,y+n,-d/2-2*sin(n*.78),1.6,1.72,2)
        elif i==9:
            part(b, 'ornament')
            for n in range(16):
                a=n*pi/8
                b(GOLD,w*.74*cos(a),y+2+cos(a),d*.48*sin(a),1.92,.52,1.88)
            star(0,y+2.7,.1,1.38)
        else:
            part(b, 'spine')
            for k in range(s+1):
                pair(light if i==4 else gem,1,y+2+k*.51,-k,1,2.8+k*.54,1)
                if i==4:
                    pair(main,1,y+3.6+k*.78,-k,2,1,2)
        return name, 0 if i in (0,2,6) else 3

    name,w,h,fist=TITANS[i]
    leg=1.6+s*2.7
    w=w*(.72+.24*s)
    fist=fist*(.64+.23*s)
    h=h*(.68+.54*s)
    y=leg+h/2
    part(b, 'hind*')
    pair(dark,w*.27,leg/2,0,2+s*.55,leg,2.72)
    pair(main,w*.27,.87,.41,2.7+s*.51,1.74,3.6)
    part(b, 'spine')
    b(dark,0,y,0,w,h,4)
    b(main,0,y+.5,0,w+.65,h*.78,4.62)
    b(edge,0,y,2.47,3,3,.48)
    b(dark,0,y,2.76,2,2,.41)
    star(0,y,3,1)
    a=leg+h+1.8
    part(b, 'head')
    b(main,0,a,.21,5.6,4.4,4.5)
    if s==2:
        if i in (0,4):
            for k in range(3):
                pair(main if i==0 else edge,4+k*1.51,a+2-k*.86,0,4,2.1,4.5)
                pair(gem,4+k*1.51,a+1-k*.86,1.63,.8,.93,.84)
        part(b, 'armor')
        if i in (2,7,8,11):
            for k in range(4):
                pair(edge,5+k,y+4+k,0,2.31,4,2.91)
                pair(gem,5+k,y+6+k,0,1.22,1.8,1.51)
        if i==12:
            part(b, 'wing*')
            for k in range(8):
                pair(edge,5+k*1.39,a+1+k*.97,-3,2.42,2.61,2.6)
                pair(dark,5+k*1.39,a-2+k*.97,-3,2.43,6+sin(k)*2,2)
                pair(main,5+k*1.39,a-1+k*.97,-2,1.52,4.6,1.3)
            part(b, 'head')
            pair(light,3.54,a+1.26,1.2,2.13,1.41,1.61)

    part(b, 'head')
    b(INK,0,a,2.44,4.6,2.9,.45)
    eyes(1.13,a+.28,2.74,.81,gem)
    b(light,0,a-.64,2.79,.93,.32,.27)
    part(b, 'front*')
    x=w/2+1.65
    pair(main,x,y+1,0,3.41,h*.77,3.6)
    pair(edge,x,y+2,0,4,.86,4)
    pair(dark,x,y-1,.71,2.5,h*.62,3.21)
    pair(main,x+.37,y-2,1,fist+s,fist+s,fist+s)
    part(b, 'hind*')
    pair(dark,w*.29,leg+.21,0,2+s,.86,4.52)
    if s:
        pair(edge,w*.27,1,2,2.45,.63,.94)
        pair(main,w*.28,leg*.51,1.34,2.61,1+s,1.37)
        part(b, 'front*')
        pair(dark,x+.37,y-.41,1,fist+s+.44,.91,fist+s+.38)
        part(b, 'head')
        pair(edge,2.43,a+.9,2.4,1.45,.63,.72)
        part(b, 'front*')
        for k in range(s+1):
            pair(edge if k%2 else main,x+k*.86,y+h*.45-k*.68,0,3.54,1.57,5.21)
        part(b, 'head')
        if i in (0,2,4,11):
            for k in range(3):
                pair(light if i==2 else edge,w*.46-k*.92,a-1-k*.63,2.49,1.63,2,1)
        part(b, 'spine')
        if i in (1,6,9,10):
            b(dark,0,leg+.32,2.47,3,2.52,1)
            b(GOLD,0,leg+.32,3,1.12,2.64,.45)
        part(b, 'front*')
        if i==11:
            for k in range(4):
                pair(gem,x+k*.51,y-2+k*.81,3,1.61,2.36,2.01)

    part(b, 'front*')
    for k in range(3):
        pair(dark,x+.37+(k-1)*.86,y-2,1+(fist+s)/2,.74,2,.44)
    if s:
        pair(main,x,y+3,0,4+s,2,4.73)
        pair(gem,x,y+3,2.44,2,.51,.4)
        part(b, 'hind*')
        pair(edge,w*.27,leg-.52,0,3.21,.68,3.16)
    part(b, 'front*')
    if s==2 and i in (1,3,6,8,9,10):
        pair(dark,x+.37,y-2,1+(fist+s)/2,3.24,4.6,1)
        for q in (-1,1):
            star(q*(x+.37),y-2,1.6+(fist+s)/2,1.38)
    part(b, 'head')
    if i==1:
        halo(a, -2.6,4+s)
    elif i in (6,10):
        for k in range(1+s):
            b(edge,0,a+2+k*1.25,0,6.6-k,1,5.3-k*.36)
            if i==10:
                for p in (-1,0,1):
                    b(main,p*2.35,a+3+k*1.25,0,1.45,1.4,5)
    elif i in (0,4):
        for k in range(2+s):
            pair(dark,1.5+k,a+2+k,0,1.37,2,1.37)
            pair(edge if i==0 else light,2+k,a+3+k,0,3,1.71,3)
            pair(main,2+k,a+4+k,0,2,.94,2)
    elif i in (2,7,9,11):
        for k in range(-2,3):
            length=2+(2-abs(k))*(1+s*.45)
            b(edge,k,a+1+length/2,k%2,1.3,length,2)
            b(gem,k,a+1+length,k%2,.88,1.26,1)
        if i==9:
            halo(a,-3,4)
    elif i==3:
        part(b, 'weapon')
        b(dark,x,leg+1,fist+1,1,2*leg+3,1)
        b(edge,x,2,fist+1,5,1,1)
        for p in (-2,2):
            b(edge,x+p,2.76,fist+1,1,1.67,1)
    elif i==5:
        pair(dark,2,a+2,-1,2,4+s,2)
        pair(gem,2,a+4+s*.5,-1,1.7,.75,1.7)
    else:
        for k in range(2+s):
            pair(edge,2.6+k*.76,a+1+k,0,1.6,1.56,1.7)
        part(b, 'wing*')
        for k in range(3+s*2 if s<2 else 0):
            pair(edge,w*.46+k*1.51,a-1+k*.78,-2,2,1.68,1.5)
            pair(dark,w*.46+k*1.51,a-3+k*.78,-2,2,4,1)
    return name, 5 if i in (1,5,7,9,12) else (2 if i==11 else 3)
