"""Silhouette, gait and ornament data for regional fauna. Front is +Z."""
from .skeleton import part
from math import sin, cos, pi

# Name, size, anatomy, coat, bib, accent, body width, leg length, body length.
FAUNA = {
    0: [
        ("Leśny wilk z porożem", 1, "stag", "776067 fff2d6 78bc3d", 6, 4, 10),
        ("Pustynny fenek", 1, "fennec", "efac6e fff2de 17c5c2", 5, 3, 8),
        ("Niedźwiedź polarny", 3, "ice", "eeeefd b5d8ff 42c8fa", 10, 4, 11),
        ("Magiczna wydra", 1, "otter", "956359 f6dfb4 65fff1", 5, 2, 12),
        ("Grzybowy borsuk", 1, "fungus", "45405a ffe9cf ff4057", 8, 2, 10),
        ("Piekielny ogar", 3, "hell", "372742 891a2d ff6918", 6, 5, 11),
        ("Panda bambusowa", 1, "panda", "fffaf2 373048 85c53c", 9, 3, 9),
        ("Kryształowa pantera", 3, "geode", "50358f b774f3 60ffff", 6, 4, 13),
        ("Lew piorunów", 4, "mane", "f9a535 fff2ae 518bff", 8, 5, 11),
        ("Astralny kot", 1, "astral", "393979 aaa6ff ffe996", 5, 4, 7)],
    2: [
        ("Aksolotl różany", 0, "gill", "ffa7bf ffdde2 ef407b", 6, 2, 10),
        ("Kobra oazy", 1, "hood", "cc8037 fff0b9 0bbaaf", 4, 0, 9),
        ("Narwal lodowców", 3, "tusk", "548ed6 efffff 7aefff", 8, 0, 13),
        ("Konik rafowy", 0, "horse", "1a9ba8 ffe989 f86467", 5, 0, 5),
        ("Ropucha zarodników", 1, "frog", "89bd44 fff2c3 fc4778", 9, 2, 7),
        ("Salamandra lawy", 1, "ember", "31243d e94522 ffcc24", 6, 2, 13),
        ("Karp koi", 1, "koi", "fff0db ff6934 ffbd40", 6, 0, 12),
        ("Płaszczka opalu", 3, "ray", "8b6ce4 d7c7ff 62ffe5", 9, 0, 10),
        ("Węgorz burzowy", 1, "eel", "215797 79ceff fff253", 4, 0, 15),
        ("Lewiatan galaktyki", 5, "whale", "322d7c 9773ff ffe170", 11, 0, 15)],
    5: [
        ("Lis liściastych ogonów", 1, "fox", "e16938 fff3d8 77b836", 6, 4, 9),
        ("Skoczek wydm", 0, "hopper", "bd8550 ffe1af 73dacf", 4, 3, 6),
        ("Ryś zamieci", 1, "lynx", "a6bbe1 f4ffff 3a538f", 7, 5, 8),
        ("Lis koralowy", 1, "reef", "f66d77 fff0ce 4adfe2", 5, 3, 11),
        ("Królik muchomorowy", 0, "bunny", "f0ddca ffffff e64351", 6, 2, 7),
        ("Szabloząb popiołów", 3, "sabre", "9c3837 ffdc9b ffa516", 8, 4, 12),
        ("Kitsune jadeitu", 4, "kitsune", "faf3de c6323a 33cfa5", 5, 5, 9),
        ("Koziorożec ametystu", 1, "ram", "9772cb fbedff dd87ff", 7, 5, 10),
        ("Rumak błyskawic", 3, "pony", "334585 aaceff ffe051", 7, 6, 12),
        ("Jednorożec mgławic", 4, "unicorn", "e2dcff 6c57bc ffcb65", 6, 6, 11)],
    6: [
        ("Żółw pradębu", 3, "tree", "558449 ffcb72 87ce37", 10, 3, 12),
        ("Pancernik piramid", 1, "pyramid", "a05f47 e3a758 55efcf", 8, 2, 11),
        ("Mors lodowej kry", 3, "walrus", "766887 c9eaff fffff5", 11, 2, 14),
        ("Żółw archipelagu", 3, "isle", "209a94 ffe690 fe6b8c", 10, 2, 13),
        ("Ślimak borowikowy", 0, "snail", "ffb35a bc4146 ffeaa5", 6, 0, 9),
        ("Żółw wulkaniczny", 5, "volcano", "3c354c 61536a ff7823", 12, 4, 14),
        ("Łuskowiec bambusa", 1, "scale", "37916f 90d059 ffd55e", 7, 2, 12),
        ("Nosorożec geody", 4, "rhino", "6e5fa6 b49ae8 73ffff", 11, 4, 12),
        ("Ankylozaur piorunów", 4, "club", "35467b 7da4f1 ffd540", 10, 4, 15),
        ("Atlas kosmosu", 5, "planet", "2e2761 6657be ffc355", 13, 4, 13)],
    8: [
        ("Nietoperz bluszczu", 0, "ivy", "6e4550 b1d95a ffa664", 5, 2, 5),
        ("Sęp piaskowy", 1, "vulture", "7c4331 ffd77a fff3da", 6, 3, 8),
        ("Smoczek szronu", 3, "frost", "90b5ef e4ffff 36e7ff", 6, 3, 11),
        ("Latająca ryba", 0, "flyfish", "358ed0 a4ffff f2d550", 4, 0, 10),
        ("Ćma zarodników", 0, "moth", "ad4981 ff929e ffe269", 4, 2, 6),
        ("Wiwerna ognia", 4, "wyvern", "87263f f97225 ffe555", 7, 4, 12),
        ("Latająca wiewiórka", 0, "squirrel", "a44930 ffe5aa 78bd35", 5, 2, 7),
        ("Gargulec kwarcu", 3, "gargoyle", "514266 9f7fe5 ea89ff", 8, 3, 8),
        ("Gacek błyskawic", 1, "bat", "615a99 5465fe ffc830", 5, 2, 6),
        ("Smok zaćmienia", 5, "eclipse", "271f4a 8d59db ffcd56", 8, 5, 13)]
}
DRAGON = ("Smoczy Cesarz", 5, "emperor", "bc2434 ffe4ae ffba2c", 8, 5, 12)


def build(hero, stage, b):
    zone,role = divmod(hero,15)
    name,size,k,colors,width,leg,length = FAUNA[role][zone-1]
    coat,bib,glow = colors.split()
    ink,light,gold = "191731","fffaff","ffbf49"
    t = stage
    sides = (-1,1)
    def pair(c,x,*args):
        for s in sides:
            b(c,s*x,*args)

    def peak(x,y,z,c,n,dx=0,dz=0):
        for i in range(n):
            q = 2.1-i*1.6/n
            b(c if i<n-1 else light,x+i*dx,y+i*1.03,z+i*dz,q,1.42,q)

    bears = k in ("ice","panda","fungus","otter")
    upright = t==2 and (bears or k in ("hopper","bunny","astral"))
    mount = k in ("pony","unicorn","ram")
    shell = role==6
    broad = k in ("ice","panda","mane","sabre","rhino","club","walrus")
    limb = ink if k=="panda" else coat
    trim = "263960" if k=="ice" else gold if k=="panda" or mount else bib
    w = width*(.74+.23*t)
    l = length*(.55+.36*t)
    foot = leg*(.79+.49*t)
    h = w*(.45 if shell else .82)
    y = foot+h*.5
    crest = y+h*.5
    z = l*.5+(2.2+t*1.52 if shell else 1.65+t*.57)
    a = max(3.9,y+.86+(t*h*.31 if not shell else 0))
    if mount:
        a += 1.8+t*1.67
    if upright:
        # Long heel, planted haunch, barrel chest, forward gauntlets.
        w = max(w,8)
        l = w*.74
        h = w*1.16
        foot = w*.48
        y = foot+h*.5
        a,z = foot+h+1.42,2.1
        crest = a-1
        b(coat,0,y,0,w,h,l)
        b(light if k=="panda" else bib,0,y,.34*l,.72*w,h*.84,l*.45)
        for side in sides:
            part(b, 'hind*')
            x = side*.34*w
            b(limb,x,foot*.73,0,w*.45,foot*1.46,5.1)
            b(limb,x,1.43,1,w*.52,2.86,6.12)
            for toe in (-1,0,1):
                b(trim,x+toe*w*.132,.68,4.14,1.01,1.36,1.17)
            part(b, 'front*')
            b(limb,side*.64*w,crest-2,0,w*.49,5.4,6.45,("z",side*22.5))
            b(limb,side*.79*w,crest-5.62,1.48,w*.42,5.55,5.53)
            b(glow,side*.79*w,crest-6.12,1.48,w*.47,1.56,6.2)
            b(limb,side*.79*w,crest-8.42,2.88,w*.53,4.23,5.9,("x",-22.5))
            for toe in (-1,0,1):
                b(trim,side*.79*w+toe*w*.143,crest-9.85,5.81,1.14,2.51,1.32)
        part(b, 'spine')
        b(trim,0,foot+1.15,0,w*1.03,1.26,l*1.06)
        if k=="ice":
            part(b, 'armor')
            for j in range(3):
                pair(bib,w*.64+j*.95,crest-j*.74,0,4.82-j*.61,2.45,7-j*.42)
                for s in sides:
                    peak(s*(w*.53+j*1.35),crest-.65,-1.47,glow,6-j,.36*s,-.41)
        if k=="panda":
            part(b, 'gear')
            for j in range(5):
                b("449147",w*.86,1.5+j*3.1,5.64,1.35,3.2,1.35)
                b(glow,w*.86,3+j*3.1,5.64,1.58,.44,1.6)
            b("50af54",w*.86+1,16,5.64,3.4,1.28,1.31)
            part(b, 'armor')
            pair("316643",w*.65,crest+.21,0,5.22,1.58,7.26)
    else:
        b(coat,0,y,0,w,h,l)
        b(bib,0,y-.22*h,l*.07,w*.75,h*.62,l*.88)
        part(b, 'neck')
        b(coat,0,(y+a)*.5,z-2.37,w*.77,a-y+2.42,6.17 if shell else 4.85)
        if not shell:
            b(bib,0,(y+a)*.5,z-.58,w*.61,a-y+1.34,2.16)
        if foot:
            for j in sides:
                part(b, "front*" if j>0 else "hind*")
                q = w*(.34 if broad or shell or (j==-1 and k in ("hopper","bunny")) else .245)
                x = w*.39
                f = j*l*.335
                if broad or shell:
                    pair(limb,x,foot*.83,f,q*1.17,foot*1.12,q*1.29)
                else:
                    pair(limb,x,foot*.83,f,q*1.22,foot*.98,q*1.41,("x",-22.5*j))
                pair(limb,x,foot*.48,f+.24,q,foot*.95,q*1.12)
                pair(trim if mount else limb,x,.74,f+.71,q+1.04,1.48,q+1.5)
                if t:
                    pair(glow,x,foot*.46,f+.22,q+.37,.69,q*1.12+.53)
                if not mount:
                    for toe in (-1,0,1):
                        pair(trim,x+toe*q*.32,.44,f+.5*q+1.4,q*.24,.88,.86)
        else:
            part(b, 'foot')
            b(bib,0,.68,1,w*1.12,1.36,l+5.4)
    part(b, 'spine')
    if shell:
        # Separate plastron, flared rim and concentric tiers of scutes.
        part(b, 'shell')
        radius = w*(.63+.095*t)
        depth = l*(.59+.065*t)
        if k=="snail":
            radius *= .78
            depth *= .81
        b(bib,0,crest-1,0,radius*1.87,2.25,depth*1.87)
        b(glow,0,crest,0,2*radius,1.14,2*depth)
        plate = {"volcano":"302941","planet":"47419e","tree":"704933",
                 "isle":"3cbf99","pyramid":"e29948"}.get(k,bib)
        for i in range(2+t):
            fraction = .95-i*.15
            u = crest+1.09+i*1.66
            b(plate,0,u,0,radius*1.97*fraction,1.95,depth*1.98*fraction)
            for j in (-1,0,1):
                pair(plate if j else coat,radius*fraction,u,j*depth*fraction*.62,
                     1.16,1.81,depth*fraction*.56)
            if k in ("volcano","planet","pyramid"):
                b(glow,0,u+.93,0,radius*1.93*fraction,.44,depth*1.99*fraction)
        crest += 1.74*(2+t)
        if k=="volcano":
            for j in range(1+t):
                pair("ffc640",1.3+j*1.84,crest+2*t+1-j*.86,-.61,1.29,1.85+t,1.3)
                pair("ff6923",1.3+j*1.84,crest+t-j*.86,-.61,1.72,2.45+t,1.74)
        if k in ("planet","pyramid","volcano"):
            for i in range(1+2*t):
                q = max(1.33,radius-i*1.38)
                b(plate,0,crest+1.15*i,0,q,1.31,q)
                b(glow,0,crest+1.15*i+.68,0,q*.92,.42,q*.92)
            if k=="volcano":
                for j in (-1,1):
                    for i in range(2+t):
                        pair("ffb52e",radius*(.95-i*.15),crest-1.74*(2+t-i)+1.2,
                             j*depth*.31,2.16,2.28,.75)
        if k in ("tree","isle"):
            for j in range(-t,t+1):
                u = crest+2.8+t*1.64-abs(j)*1.78
                x = j*radius*.36
                v = -depth*.17+(j%2)*2
                b("824432",x,(crest+u)/2-1,v,1.83,u-crest+2,1.74)
                b("399049",x,u,v,5+t,2.43,5+t)
                b("94cb3a",x,u+1.61,v,3+t,1.92,3+t)
        if k=="snail":
            pair(coat,2.61,a+4.41,z,1.14,4.63,1.15)
            pair(glow,2.61,a+6.6,z,2.23,2.26,2.23)
    part(b, 'head')
    # A stepped jaw, brow and temples keep the head readable at inventory size.
    r = 7.16+width*.11+t*(.81 if broad else .16)
    front = z+2.95
    top = a+r*.37
    b(coat,0,a,z,r,r*.74,5.9)
    b(coat,0,top,z,r*.79,1.34,4.62)
    b(bib,0,a-r*.29,z+.45,r*.87,r*.24,5.34)
    if k in ("panda","fungus","sabre","lynx","kitsune"):
        pair(ink if k=="panda" else bib,r*.29,a,front,2.67,3.88,.41)
    eye = r*.263
    pair(ink,eye,a+.21,front+.18,1.84,2.18-t*.21,.65)
    pair("425391" if k=="panda" else glow,eye,a-.54+t*.08,front+.51,1.08,.44,.17)
    pair(light,eye-.28,a+.63,front+.54,.61,.62,.19)
    if t:
        pair(trim if broad else ink,eye+.47,a+1.47,front,1.81,.61,.78)
        pair(trim if broad else ink,eye-.53,a+1.18,front,1.13,.53,.78)
    else:
        pair("ff8d97",r*.38,a-.97,front+.09,1,.43,.52)
    if not shell or k in ("rhino","walrus"):
        nose = (1.21 if bears or k in ("astral","bunny","hopper","mane") else 1.77)+t*.51
        b(light if k=="panda" else bib,0,a-.95,front+nose*.42,3.4,1.64,nose+.36)
        b(ink,0,a-.43,front+nose,1.59,.98,.69)
        b(ink,0,a-1.94,front+nose*.47,2.24,.82,nose)
        b("fd657d",0,a-2.27,front+nose*.91,1.28,.51,.73)
        if k in ("sabre","walrus","hell"):
            pair(light,1.39,a-1.9-.53*t,front+nose,.71,1.77+t*1.31,.72)
    else:
        b(ink,0,a-1.18,front+.21,2.15,1.19,.47)
        b("ff788a",0,a-1.53,front+.44,1.42,.51,.17)
    if not shell or k=="rhino":
        ear = (1.8+t*.25 if bears or k in ("mane","pony","ram") else 3.1+t*.66)
        if k in ("hopper","fennec","bunny"):
            ear += 2+t*1.21
        for j in range(1 if bears else 3):
            x = r*.36+j*(.48 if k in ("fennec","reef") else .23)
            u = top+ear*((.44 if bears else .14)+j*.31)
            q = ear if bears else ear*.4
            pair(limb,x,u,z,2.68-.71*j,q,2.53)
            pair("ffaaaa" if k=="panda" else bib,x,u,z+1.23,1.35-.46*j,q*.74,.33)
        if k in ("lynx","hopper","fox"):
            pair(ink,r*.36+.52,top+ear,z,1.2,1.45,1.31)
    b(glow,0,top-.53,front,1.34,1.24,.49)
    if t:
        b(gold,0,a-r*.42,z+1.45,2.25,2.12,2.55)
        b(glow,0,a-r*.42,z+2.78,1.38,1.53,.39)
    part(b, 'tail')
    if k in ("ice","bunny","panda","lynx","fungus","snail","rhino"):
        b(bib,0,y,-l*.5,3.54,3.54,3.54)
    else:
        fan = t if k=="kitsune" else int(t==2 and k=="fox")
        fluffy = k in ("fox","kitsune","fennec","stag","reef","astral","unicorn")
        for j in range(-fan,fan+1):
            part(b, f"tail_{j}" if j else "tail")
            for i in range(3+2*t):
                tip = i==2+2*t
                q = (2.66+i*.43 if fluffy else 2.61-i*.19)
                if tip and k in ("club","mane","pony"):
                    q=3+t
                x = i*j*(1.12 if k=="kitsune" else 1.48) if fan else i*i*.12
                u = y+(i**1.4*.56-abs(j)*i*.29 if fluffy else sin(i*.99)*1.45)
                v = -l*.46-i*1.58
                b((bib if fluffy else glow) if tip else coat,x,u,v,q,q,3.04,("x",45 if fluffy else 22.5))
                if fluffy and t:
                    b(glow,x,u+q*.5,v,q*.53,1.04,1.65)
    part(b, 'ornament')
    if k in ("fungus","snail","bunny"):
        for i in range(-t,t+1):
            x = i*2.35
            u = crest+1.26+t-abs(i)*.67
            v = -l*.31
            if upright:
                x = (1 if i>=0 else -1)*(5.53+abs(i)*1.42)
                u -= 1
                v = -1
            b("fff0c1",x,u-1.31,v,1.38,4.14,1.42)
            b("df3544",x,u+.66,v,4.41,1.44,4.13)
            b(light,x,u+1.48,v,1.53,1,1.54)
    if k in ("ice","geode","club","scale","pony") and not upright:
        for i in range(2+t):
            for s in sides:
                peak(w*.27*s,crest-.4,-l*.39+i*1.69,glow,2+t,s*.35,-.52)
    part(b, "ornament" if k in ("planet","astral","otter") else "head")
    if k in ("mane","astral","planet","otter","fox","stag"):
        for i in range(16):
            angle = i*pi/8
            radius = r*.49+t*.98
            if k in ("planet","astral","otter"):
                b(glow,radius*cos(angle),crest+2+sin(angle)*1.44,-1+radius*sin(angle),1.1,1.1,1.14)
            elif k=="mane" or i>8:
                b(glow if i%2 else bib,radius*cos(angle),a+radius*sin(angle),z-1.61,3.22,3.23,2.84)
    if k=="reef":
        for i in range(-1,2):
            for j in range(t+2):
                pair(glow if j<t+1 else bib,r*.47+j*.99,a+i*(1.55+j*.77),z-.59,1.33,1.49,1.23)
    if k in ("rhino","unicorn"):
        peak(0,top-.49,z+2.55,glow,3+t*2,0,.62)
    if k in ("stag","hell","ram"):
        for s in sides:
            for i in range(2+t*2):
                x = s*(1.56+i*1.14)
                u = top+i*.91 if k!="ram" else top+1.6*sin(i*.88)
                b(gold if i==1+2*t else ("80533c" if k=="stag" else glow),x,u,z-1-i*.61,1.59,1.53,1.6)
                if i%2 and k=="stag":
                    peak(x,u+.94,z-1-i*.61,glow,2)
    part(b, 'armor')
    if t and k in ("stag","ice","fox","hell","geode","mane","sabre","kitsune") and not upright:
        for row in range(t+1):
            for col in range(3):
                pair(glow if col==1 else bib,w*.46+row*.28,
                     y+h*.39-row*1.16-col*.33,l*.33-col*1.53-row*.66,
                     1.38,2.31-col*.21,1.74,("x",45))
    part(b, 'head')
    if k in ("stag","fox","kitsune","fennec","mane","geode","hell"):
        for s in sides:
            for j in range(t+1):
                b(glow,s*(r*.33+j*.81),a-r*.35-j*.86,z-1.42,
                  1.61,3.42,1.42,("z",s*45))
                b(bib,s*(1.71+j*.86),a-r*.42-j*.81,z+.28,
                  1.68,2.74,1.34,("z",s*22.5))
    return name,size
