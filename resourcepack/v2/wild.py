"""Air and water families. Each joint rotates around the centre of its cuboid."""
from .skeleton import part
from math import sin, cos, pi
from .animals import FAUNA, DRAGON

INK, WHITE, GOLD = "1b1534", "fffaf6", "ffbf49"


def build(hero, stage, b):
    zone,role = divmod(hero,15)
    name,size,k,palette,width,_,length = DRAGON if hero==11 else FAUNA[role][zone-1]
    coat,bib,gem = palette.split()
    t = stage
    sides = (-1,1)

    def pair(c,x,y,z,w,h,d,angle=0,axis="z"):
        for sign in sides:
            turn = [(axis,angle if axis=="x" else sign*angle)] if angle else []
            b(c,sign*x,y,z,w,h,d,*turn)

    def face(y,z,w,h,d, fierce=False):
        part(b, 'head')
        f = z+d/2
        b(coat,0,y,z,w,h,d)
        b(bib,0,y-h*.33,z+.3,w*.86,h*.4,d)
        ex = w*.263
        ey = y+h*.04
        eye = min(1.7,w*.195)
        pair(INK,ex,ey,f+.14,eye,eye*(1.29-.14*t),.4)
        pair(WHITE,ex-.21,ey+.26,f+.36,.43,.45,.12)
        if fierce and t:
            pair(gem,ex,ey+.79,f+.36,eye+.74,.46,.39,22.5)
            pair(gem,ex,ey-.39,f+.34,eye*.68,.28,.14)
        else:
            pair("ff92a7",w*.38,y-.73,f+.11,.86,.46,.38)
        b(INK,0,y-.88,f+.3,1.34,.68,.34)
        b("fd6274",0,y-1.11,f+.5,.89,.31,.16)
        return f

    def tail(y,z,n,mode):
        part(b, 'tail')
        for j in range(n):
            a = j/(n-1)
            x = (1-cos(a*pi))*(1+t*1.35)
            u = y+sin(a*pi*1.5)*(1+t*.58)
            if mode=="plume":
                u = y+(a**1.5)*(3+t*3)
            q = 3.2-1.95*a if mode!="plume" else 2.4+sin(a*pi)*3
            v = z-j*1.35
            b(coat if j<n-1 else gem,x,u,v,q,q,2.38)
            if mode in ("comb","fin"):
                b(gem,x,u+q*.5,v,.8,1.25+a*t,2)
            if mode=="plume":
                b(bib,x+q*.44,u,v,.64,q*.47,2.5)
        if mode=="fin":
            part(b, 'fluke')
            for sign in sides:
                b(gem,x+sign*(1.22+t*.44),u,v-1.08,3.8+t,.85,3.4,("y",-sign*22.5))
                b(bib,x+sign*(2.27+t*.64),u,v-2.1,1.35,.96,2.2)
        elif mode=="comb":
            b(GOLD,x,u+.6,v-1,1.76,2.2,2.9,("x",22.5))

    if k in ("gill","frog","ember"):
        # Tadpole, sprouting hind legs, then a crouching adult.
        frog = k=="frog"
        w = (7.4 if frog else 6.3)+t*(1.92 if frog else .8)
        l = (4.7 if frog else 5)+t*(1.4 if frog else 3.2)
        y = 3+t*.84
        b(coat,0,y,0,w*.84,4.4+t*.6,l)
        b(bib,0,y-1.51,0,w*.79,2.4,l-.25)
        face(y+.78,l*.46,w,4.35+t*.56,4.5,k=="ember")
        if not frog or not t:
            tail(y,-l*.44,4+2*t,"comb" if k=="ember" else "fin")
        if not frog or t:
            part(b, 'front*')
            pair(coat,w*.39,y-1.34,l*.31,1.31+t*.45,3+t,1.65+t*.3,22.5)
            pair(bib,w*.46,.74,l*.31+.53,1.8+t*.56,1.3,2.71)
            part(b, 'hind*')
            pair(coat,w*.4,y-.56,-l*.29,(3.3 if frog else 1.94)+t*.5,y+1,3.2+t, -22.5,"x")
            pair(gem,w*.47,1.16,-l*.32,2.27+t*.5,1.48,3.8+t)
            part(b, 'front*')
            if t==2:
                for j in range(3):
                    pair(gem,w*.46+(j-1)*.86,.52,l*.31+1.84,.58,.67,1.55)
        part(b, 'head')
        if k=="gill":
            for j in (-1,0,1):
                for m in range(2+t):
                    x=w*.45+m*.94
                    u=y+1+j*(1.37+m*.81)
                    pair(gem,x,u,l*.44,1.53,1.14,1.16,j*45)
                    if m%2 or t==2:
                        pair(bib,x+.28,u+.55,l*.44+.21,.76,1.3,1)
            for m in range(2+t):
                pair(gem,w*.27,y+2.18,-m*1.29,1,.76,1.1)
        if frog:
            pair(coat,w*.3,y+2.71,l*.45,2.43,2.18,3.66)
            b(bib,0,y-1,l*.56,w*.6,2+t,3.64)
            part(b, 'ornament')
            for i in range(-t,t+1):
                u=y+3.46+t-abs(i)*.56
                b(bib,i*2.08,u-1.3,-1.62,1.18,3.76,1.17)
                b(gem,i*2.08,u,-1.62,3.23,1.19,3.24)
                b(WHITE,i*2.08,u+.77,-1.62,1.37,.64,1.35)
        part(b, 'spine')
        if k=="ember":
            for i in range(3+t):
                pair(bib,1.34,y+2.38,-1.46*i,1.62,1.71,1.58)
                pair(gem,1.34,y+3.32,-1.46*i,.8,1.12+t*.86,1.25,22.5,"x")
    elif k in ("hood","horse","eel"):
        # A coiled cobra, a curled seahorse and a rising electric eel.
        r = 2.5+t*1.42
        high = 5+t*3.55
        part(b, 'tail')
        if k=="hood":
            for j in range(15):
                a=j*pi*2/15
                b(coat if j%3 else bib,r*cos(a),1+j*.089,r*sin(a)-r,3,2.96,2.85)
            for i in range(3+t*2):
                half = 1.48 + min(i,2+t)*.87
                pair(coat,half,high+1-i*1.19,-1.61,2.62,1.54,2.26)
                pair(gem if i%3==0 else bib,half,high+1-i*1.19,-.45,1.73,1.27,.55)
        else:
            samples=12+4*t
            for step in range(2*samples-1):
                i=step/2
                a=i*.42
                x=r*(1-cos(a)) if k=="horse" else r*sin(a)
                z=-1-r*sin(a) if k=="horse" else -i*1.1
                u=1.5-i*.17 if k=="horse" else 1.6+cos(a)*1.32
                q=2.8-i*.076
                b(coat,x,u,z,q,q,2.4)
                if k=="eel" and step%2==0:
                    b(gem,x,u+q*.47,z,1.22,1.6,1.76,("x",45))
        part(b, 'spine')
        for j in range(round(high)):
            z=-sin(j/high*pi)*1.83
            w=(4.52 if k=="horse" else 3.28)+t*.52-j*.06
            b(coat,0,j+1,z,w,1.57,3.67)
            b(bib,0,j+.86,z+1.75,w*.64,.91,.85)
            if j%2==0 and k!="hood":
                pair(gem,w*.52,j+1,z-1.23,1.28,1.87,2.6,45,"x")
        f=face(high+1.11,.75,5.1+1.03*t,4.6+t*.47,4.71,k!="horse")
        if k=="horse":
            b(coat,0,high+.2,f+1.43,2.23,1.82,3.13)
            b(gem,0,high+.2,f+3,2.66,2.14,.91)
        else:
            pair(WHITE,1.21,high-.28,f+.21,.51,1.34,.76)
        for i in range(1+t):
            pair(gem,.99+i*.94,high+3.53+i*.64,-.42,1.25,2.21,1.69,-45)
    elif role==2 or k=="flyfish":
        w=width*.69+t*1.07
        l=length*(.46+.33*t)
        h=w*(.54 if k=="ray" else .85)
        b(coat,0,0,0,w,h,l)
        b(bib,0,-h*.35,0,w*.84,h*.45,l*.92)
        f=face(.19,l*.36,w+.91,h+.94,l*.46,k=="whale")
        tail(.21,-l*.47,4+2*t,"fin" if k!="ray" else "comb")
        part(b, 'fin*')
        reach = (5+3*t if k in ("ray","flyfish") else 2+t)
        for i in range(reach):
            a=i/reach
            x=w*.37+1.06*i
            y=(a**1.7)*(3+2*t) if k in ("ray","flyfish") else -h*.13-i*.55
            pair(gem if i==reach-1 else bib,x,y,-i*.51,1.81,1.64,l*.71*(1-.79*a))
            pair(coat if i%2 else gem,x,y+.51,-i*.51,1.56,1.28,l*.57*(1-.82*a))
        part(b, 'head')
        if k=="tusk":
            for i in range(2+t*2):
                q=1.86-i*.23
                b(gem if i%2 else WHITE,0,h*.44+i*1.12,f+i*.86,q,q,2.25,("x",-45))
        if k=="koi":
            part(b, 'spine')
            b(gem,0,h*.44,l*.4,w*.59,1.71,l*.32)
            part(b, 'fin*')
            for j in range(3+t):
                pair(gem if j%2 else GOLD,w*.45+j*.86,.64+j*.36,-j*.95,1.42,.84,3.8,-22.5,"y")
            part(b, 'spine')
            for i in range(3+t*2):
                b(gem,0,h*.51,-l*.34+i*1.09,.94,2+1.25*sin(i*.81),1.48,("x",-22.5))
                if i%2==0:
                    pair(gem,w*.46,.86,-l*.31+i*1.2,1.14,2.56,2.3)
            part(b, 'head')
            pair(GOLD,w*.36,-.83,f+.84,.42,.49,3+t,22.5,"y")
        part(b, 'spine')
        if k=="whale":
            for i in range(2+t):
                pair(gem,w*.35,h*.42+i*.76,-l*.24+i*1.85,1.64,2+t,1.79,22.5)
            for i in range(2+t*2):
                pair(bib,w*.43,-h*.19,-l*.4+i*1.49,1.68,h*.55,1.03,-22.5,"x")
            if t==2:
                # The blowhole opens into two luminous fans above the orbital ring.
                b(bib,0,h*.5+1,-1,2.1,3.8,2.2)
                for j in range(3):
                    pair(gem if j==2 else bib,1.1+j*1.41,h*.5+3.1+j*1.2,-1,
                         1.17,2.48,1.44,-45)
                for j in range(20):
                    a=j*pi/10
                    b(gem,9*cos(a),h*.6+2*sin(a),9*sin(a),1.16,1.16,1.16)
    else:
        airborne(k,t,b,pair,face,tail,coat,bib,gem,width,length)
    return name,size


def airborne(k,t,b,pair,face,tail,coat,bib,gem,width,length):
    dragon = k in ("emperor","wyvern","frost","eclipse","gargoyle")
    moth = k=="moth"
    w=width*.77+t*(1.28 if dragon else .69)
    d=length*(.55+t*.33)
    h=w*(.94 if dragon else 1.12)
    z=d*.43
    y=h*(.28+.19*t) if dragon else h*.22
    # Forward rake, high shoulders, tucked hind feet.
    b(coat,0,0,0,w,h,d,("x",-22.5))
    b(bib,0,-h*.19,d*.21,w*.79,h*.81,d*.82,("x",-22.5))
    if dragon:
        part(b, 'neck')
        b(coat,0,y*.61,z-.74,w*.75,y+2,4.35,("x",22.5))
        for i in range(2+t):
            b(bib,0,y-i*1.6,z+.87,w*.56,.99,1.8)
        part(b, 'hind*')
        pair(coat,w*.44,-h*.46,-d*.31,2+t,3+t,3+t,22.5,"x")
        pair(gem,w*.46,-h*.73,-d*.39,1.83+t,1.81,3.8,22.5,"x")
        for i in (-1,0,1):
            pair(WHITE,w*.46+i*.64,-h*.84,-d*.39+1.44,.52,1.4,1.82,-22.5,"x")
        if k not in ("wyvern","frost"):
            part(b, 'front*')
            pair(coat,w*.54,-.74,d*.28,2.4+t,4+t,3.8,22.5)
            pair(gem,w*.68,-2.16,d*.31,2.8+t,1.13,4.32)
            pair(bib,w*.7,-3.54,d*.33,2+t,2.76,3.92)
            for i in (-1,0,1):
                pair(WHITE,w*.7+i*.72,-4.9,d*.33+1.7,.58,1.67,1.2,22.5,"x")
        tail(-d*.15,-d*.37,5+3*t,"comb")
    else:
        part(b, 'hind*')
        pair(INK,w*.26,-h*.49,-d*.19,1.26,1.3,1.86)
        pair(GOLD if k=="vulture" else bib,w*.26,-h*.54,-d*.27,1.01,1.07,2.05)
    if k=="squirrel":
        tail(0,-d*.32,4+2*t,"plume")
        part(b, 'front*')
        for sign in (-1,1):
            pair(coat,w*.74,.16,sign*d*.39,4+t,1.61,1.73,22.5)
            pair(bib,w*.74+2+t*.5,.92,sign*d*.39,1.46,1.32,1.66)
    if k=="vulture":
        part(b, 'tail')
        for i in range(-2,3):
            b(coat,i*1.1,-1.23,-d*.64,1.61,1.3,4+t,("y",-22.5 if i<0 else 22.5))
        part(b, 'neck')
        b(bib,0,y,z,w+1.6,2.5,4.74)
        y+=1.46+t*.63
        b(WHITE,0,y-1.47,z,3.75,4.11,3.87)
    head = (5.8 if moth else 6.8)+t*(1.15 if dragon else .72)
    f=face(y,z+1.18,head,head*.72,4.91,dragon or k=="vulture")
    if k=="vulture":
        b(GOLD,0,y-.61,f+.88,2.32,1.57,2.32)
        b(GOLD,0,y-1.24,f+1.94,1.61,1.7,1.3,("x",-22.5))
    elif dragon:
        snout=1.66+1.14*t
        b(bib,0,y-1.29,f+snout*.5,4.37,1.83,snout+.28)
        b(coat,0,y-.89,f+snout*.5,4.46,1.14,snout+.46)
        pair(INK,1.08,y-.46,f+snout+.26,.74,.38,.38)
        pair(WHITE,1.71,y-1.96,f+snout*.76,.61,1.34,.73)
        for i in range(2+t):
            pair(gem,head*.31+i*.72,y+head*.36+i*1.16,z+1-i*1.36,
                 1.71-i*.21,1.66,2.7,45,"x")
            if k=="emperor" and i:
                pair(GOLD,head*.31+i*.74,y+head*.36+i*1.16+1,z+1-i*1.36,.91,2,.81)
        if k=="eclipse":
            for j in range(14):
                a=j*pi/7
                b(gem,(5+t)*cos(a),y+(5+t)*sin(a),z-1.94,1.57,1.57,1.19)
        if k=="gargoyle":
            pair(bib,head*.5,y-1,z+1.75,1.78,4.22,2.54,22.5)
        if k in ("frost","wyvern"):
            part(b, 'spine')
            for i in range(2+t):
                pair(gem,w*.28,h*.4-i*.64,-i*1.89,1.26,2.31+t,1.23,-22.5,"x")
    elif moth:
        pair(INK,2.11,y+3.16,z+1,.48,3.11+t,.54,-22.5)
        pair(gem,2.54,y+4.34+t*.46,z+1,1.45,1.45,1.43)
    else:
        ear=2.86+t*(1.74 if k=="bat" else 1)
        pair(coat,head*.42,y+head*.32+ear*.34,z+1.2,2.45,ear,2.45,-22.5)
        pair(gem,head*.42,y+head*.32+ear*.34,z+2.42,1.34,ear*.8,.64,-22.5)
        if k!="squirrel":
            pair(WHITE,.92,y-1,f+.37,.37,.87,.45)
    part(b, 'wing*')
    # Wing fingers follow a folded arc. Primaries trail rearward and grow apart.
    n=4+t*3+(1 if dragon else 0)
    for i in range(n):
        a=i/(n-1)
        x=w*.39+i*1.42
        u=h*.23+i*(1.44 if dragon else .94)
        v=-.62-i*.46
        if moth:
            pair(bib,x,u,v,2.28,3.1+sin(a*pi)*(3+t),1.31,-22.5)
            pair(coat,x,-u*.55,v,2.21,2+sin(a*pi)*3,1.47,22.5)
            if i%3==2:
                pair(gem,x,u,v+.64,1.82,1.92,.55)
        elif k=="squirrel":
            if i<3:
                pair(bib,x,i*.42,0,1.68,1.13,d*.79,22.5)
        elif k=="vulture":
            pair(bib,x,u,v,2.22,1.68,3.11,22.5)
            pair(coat,x+.74,u-.63,v-2,1.82,1.15,5+t,-22.5,"y")
            pair(INK,x+1.68,u-.65,v-3.91-t*.35,1.55,1.31,2.72,-22.5,"y")
        else:
            u-=max(0,i-n*.57)*(1.78 if dragon else 1.58)
            reach=(2.7+t*1.64)*(1-.59*a)+.84*cos(i*pi*.66)
            pair(gem if dragon else coat,x,u,v,2.25,1.22,1.7,45 if i<n*.57 else -22.5)
            pair(bib if i%3 else gem,x,u-reach*.45,v-.8,1.72,reach+.69,1.27,22.5,"x")
            if i%3==0:
                pair(coat,x,u-reach*.47,v-.11,.63,reach+1,.69,22.5,"x")
            if k=="ivy" or k=="bat":
                pair(gem,x,u-reach*.9,v-1.24,1.67,.82,1.1,22.5)
