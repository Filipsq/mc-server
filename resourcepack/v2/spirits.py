"""Winged companions, colony spirits, arachnids and constructs. Front is +Z."""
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
        y=3+s*1.5
        d+=s*1.8
        rise=(1+1.7*s if i==6 else .5*s)
        b(dark,0,y,0,w,4+s,d)
        for k in range(3+s):
            z=d*(.5-(k+.5)/(3+s))
            b(coat if i not in (3,8) else gem,0,y,z,w+.4,4.4+s,d/(4+s))
        if i in (1,4,9):
            pair(coat,w/4,y+2+s*.4,0,w*.48,2,d+.3)
            for k in (-1,1):
                pair(INK if i==4 else GOLD,w*.29,y+3.03+s*.4,k*d*.26,1,.25,1)
        if i in (3,5,8):
            for k in range(2+s):
                b(gem if i==8 else edge,0,y+k*.5,-d/2-k,2.4-k*.4,2.4-k*.4,1.2)
        for k in range(legs):
            x=w*.39
            z=(k-(legs-1)/2)*2
            pair(dark,x,y*.5,z,1,y,1)
            pair(edge,x,.55,z,1.23,1.1,1.23)
        f=d/2+2
        b(light,0,y+rise,f-2,6+s,5+s,4)
        b(coat,0,y+rise,f,5.6+s,4.6+s,1)
        eyes(1.6,y+rise+.45,f+.51,1.12)
        b(INK,0,y+rise-.85,f+.54,1.25,.84,.25)
        b("ff6989",0,y+rise-1.11,f+.7,.96,.32,.15)
        for k in range(2+s):
            pair(dark,1+k*.5,y+rise+2+s*.5+k,f-1, .72,1.25,.81)
            if i in (2,9):
                pair(edge,1.75+k*.5,y+rise+2+s*.5+k,f-1,1.21,.56,.67)
        pair(GOLD,1.5+s*.5,y+rise+4+s*1.5,f-1,1.15,1,1)
        if i==6:
            pair(main,3.8,y+rise-1,f,1.5,4+s,1.5)
            pair(light,3.8,y+rise-2,f+1.8,1,1,4)
        for j in range(1+int(s>0 or i in (2,3,7))):
            for k in range(span+2*s):
                x=w*.41+k*1.34
                yy=y+2+k*(.45 if j else 1.1)
                zz=1-j*3-k*.36
                pair(light if s==0 else coat,x,yy,zz,1.61,2.4,2.8)
                pair(gem if k%3 else GOLD,x,yy+1,zz,1.67,.67,2.91)
                if s and i in (2,7):
                    pair(edge,x,yy-1,zz+1.4,1.1,3.1,.55)
        if s==2:
            halo(y+rise+4,-1,4)
        return name, 0 if i not in (1,5,6,9) else 1

    if role == 3:
        name,w,h,_=COLONY[i]
        w+=s
        h+=1.4*s
        y=h/2+1+s
        b(main,0,y,0,w,h,w*.81)
        b(edge,0,y+h*.42,0,w*.8,h*.35,w*.7)
        b(dark,0,y-h*.39,0,w+.42,h*.34,w*.85)
        eyes(w*.25,y+.46,w*.41,1.14)
        b(INK,0,y-.8,w*.41,1.39,.9,.42)
        b("ff728c",0,y-1.1,w*.41+.25,1,.35,.15)
        pair(edge,w*.28,(1+s)/2,0,1.8,1+s,2)
        if s:
            pair(main,w*.55,y-.7,0,2+s,2,2)
            pair(edge,w*.64,y+.4,0,1.6,2+s,1.6)
        top=y+h*.59
        for k in range(-s,s+1):
            x=k*w*.18
            a=top-abs(k)*.47
            if i in (0,1,6):
                b(dark,x,a+1,0,.7,3,.7)
                for q in (-1,1):
                    b(edge if i!=6 else "ff93c2",x+q,a+1.6,q,2,1.12,2.4)
                b(gem,x,a+2.6,0,1.3,1.6,1.3)
            elif i==4:
                b(light,x,a+1,-k,1.23,2.6,1.23)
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
        if i==9 or s==2:
            for n in range(12):
                a=n*pi/6
                b(light if i!=9 else GOLD,w*.8*cos(a),y+sin(a)*2,w*.68*sin(a),2.6,.59,2.4)
        if i in (1,7,9):
            for n in range(2+s):
                pair(light,w/2,y+n-h*.25,1,1.35,.61,.62)
        return name, 0 if i not in (3,5,9) else 3

    if role==4:
        name,w,neck,span,beak=BIRDS[i]
        leg=1.5+s*(2 if i==6 else .7)
        pair(dark,1,leg/2,0,.8,leg,1)
        pair(GOLD,1,.41,.42,1.35,.82,2.4)
        y=leg+2+s
        b(main,0,y,0,w,5+2*s,5+s)
        for k in range(s+2):
            b(light if i!=10 else edge,0,y+1-k,2.6+s/2,w*.68-.53*k,1.56,1)
        a=y+2+neck*(.35+.47*s)
        b(main,0,(a+y)/2,1,3,a-y,3)
        b(main,0,a,1,6,5,4.7)
        pair(light if i!=10 else dark,1.36,a-.22,3.3,2.6,3.5,.76)
        eyes(1.37,a,3.72,1.34,INK if i!=10 else gem)
        b(GOLD if i!=10 else "625878",0,a-.76,3.87+beak*.5,1.43,1,beak+.66)
        b(dark,0,a-1.42,4,1,.5,1.76)
        for k in range(s+1):
            if i in (0,2,7):
                pair(edge,2+k*.54,a+2+k,1,1.8,1.55,2)
            else:
                b(edge if i!=10 else dark,0,a+2+k*.69,-k,2.4,1.5,2.6)
        for k in range(span//2+s*2):
            x=w*.45+k*(.48+.65*s)
            yy=y+1+k*(s*.87-.54)
            zz=-k*.68
            length=2+s*1.6+sin(k)*1.24
            pair(main,x,yy,zz,2.07,2.35,2.54)
            pair(edge,x,yy+.98,zz,2.24,.66,2.66)
            pair(dark,x,yy-length*.48,zz,2,length,1.83)
            pair(gem if i!=10 else edge,x,yy-length,zz,1.86,1.49,1.67)
            if s==2 and k%2:
                for q in (-1,1):
                    star(q*x,yy-.85,zz+1.31,.72)
        for k in range(2+s*2):
            pair(main,.7+k*(1 if i==9 else .29),y+k*(1.71 if i==9 else -.26),-2-k,2,2,2)
            if i==9:
                pair(gem,.7+k,y+k*1.71+.72,-2-k,.81,1,.89)
        if s or hero==5:
            star(0,a+1.74,3.61,.91)
        return name, 4 if i in (8,9,11) else 1

    if role==7:
        name,w,d,leg=CRAWLERS[i]
        y=leg+1+s
        d+=s
        b(main,0,y,0,w,3+s,d)
        for k in range(3+s):
            b(edge if k%2 else dark,0,y+.61,d*((k+.5)/(3+s)-.5),w+.43,3+s,d/(3.5+s))
        f=d/2+2
        b(main,0,y,f-1,5+s,4,3)
        eyes(1.13,y+.44,f+.54,1.41)
        eyes(2.15+s*.32,y+1.13,f+.55,.59)
        pair(light,.82,y-1.46,f+.61,.72,1.68,.78)
        for k in range(8 if i==6 else 4):
            z=d*((k+.5)/(8 if i==6 else 4)-.5)
            x=w*.5+1+s+cos(z*.71)
            pair(dark,x-1,y,z,4+s,1.33,1.22)
            pair(edge,x+1,y+.5,z,1.6,1.66,1.57)
            pair(main,x+1.55,y/2,z,1.17,y,1.2)
            pair(gem,x+1.55,.7,z,.88,1.4,1.36)
            if s:
                pair(GOLD,x+1.55,y*.65,z,1.31,.58,1.35)
        if i in (1,3):
            pair(dark,3.3,y,f,1.2,1.2,4)
            pair(edge,3.3,y,f+2,2,2.3,2.6)
            pair(edge,3.3,y+1.56,f+1.7,1.5,.78,2)
        if i==1:
            for n in range(4+s):
                b(edge if n<3+s else dark,0,y+n,-d/2-2*sin(n*.78),1.6,1.72,2)
        elif i==9:
            for n in range(16):
                a=n*pi/8
                b(GOLD,w*.74*cos(a),y+2+cos(a),d*.48*sin(a),1.92,.52,1.88)
            star(0,y+2.7,.1,1.38)
        else:
            for k in range(s+1):
                pair(light if i==4 else gem,1,y+2+k*.51,-k,1,2.8+k*.54,1)
                if i==4:
                    pair(main,1,y+3.6+k*.78,-k,2,1,2)
        return name, 0 if i in (0,2,6) else 3

    name,w,h,fist=TITANS[i]
    leg=2+s*2
    h+=s*1.5
    y=leg+h/2
    pair(dark,w*.27,leg/2,0,2+s*.55,leg,2.72)
    pair(main,w*.27,.87,.41,2.7+s*.51,1.74,3.6)
    b(dark,0,y,0,w,h,4)
    b(main,0,y+.5,0,w+.65,h*.78,4.62)
    b(edge,0,y,2.47,3,3,.48)
    b(dark,0,y,2.76,2,2,.41)
    star(0,y,3,1)
    a=leg+h+1.8
    b(main,0,a,.21,5.6,4.4,4.5)
    b(INK,0,a,2.44,4.6,2.9,.45)
    eyes(1.13,a+.28,2.74,.81,gem)
    b(light,0,a-.64,2.79,.93,.32,.27)
    x=w/2+1.65
    pair(main,x,y+1,0,3.41,h*.77,3.6)
    pair(edge,x,y+2,0,4,.86,4)
    pair(dark,x,y-1,.71,2.5,h*.62,3.21)
    pair(main,x+.37,y-2,1,fist+s,fist+s,fist+s)
    for k in range(3):
        pair(dark,x+.37+(k-1)*.86,y-2,1+(fist+s)/2,.74,2,.44)
    if s:
        pair(main,x,y+3,0,4+s,2,4.73)
        pair(gem,x,y+3,2.44,2,.51,.4)
        pair(edge,w*.27,leg-.52,0,3.21,.68,3.16)
    if s==2:
        pair(dark,x+.37,y-2,1+(fist+s)/2,3.24,4.6,1)
        for q in (-1,1):
            star(q*(x+.37),y-2,1.6+(fist+s)/2,1.38)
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
        for k in range(3+s*2):
            pair(edge,w*.46+k*1.51,a-1+k*.78,-2,2,1.68,1.5)
            pair(dark,w*.46+k*1.51,a-3+k*.78,-2,2,4,1)
    return name, 5 if i in (1,5,7,9,12) else (2 if i==11 else 3)
