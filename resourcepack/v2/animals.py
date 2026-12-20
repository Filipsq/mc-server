"""Silhouette, gait and ornament data for regional fauna. Front is +Z."""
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
    zone, role = divmod(hero, 15)
    name, size, k, colors, width, leg, length = DRAGON if hero == 11 else FAUNA[role][zone-1]
    coat, bib, glow = colors.split()
    ink, light, gold = "211c34", "fffafa", "ffbf49"
    t = stage
    wing = role == 8 or hero == 11
    shell = role == 6
    fur = role in (0, 5)
    high = k in ("horse", "hood", "unicorn", "pony", "emperor", "wyvern", "eclipse", "vulture")
    w = width * (.72 + .19*t)
    l = length * (.59 + .32*t)
    h = w * (.72 if shell else .91)
    foot = leg * (.48 + .42*t)
    y = foot+h/2
    z = l/2+1
    a = y + (.35+t*.23)*h + (2+t*2 if high else 0)
    r = (5.8+width*.21)*(.87 if shell else 1)
    sides = (-1, 1)

    def pair(c, x, *args):
        for s in sides:
            b(c, s*x, *args)

    def spike(x, u, v, n, c, dx=0, dz=0):
        for i in range(n):
            q = 1.7-i*1.1/n
            b(c if i<n-1 else light, x+i*dx, u+i*.91, v+i*dz, q, 1.15, q)

    b(coat, 0,y,0,w,h,l)
    b(bib, 0,y-.18*h,.14*l,w*.77,h*.71,.81*l)
    if high or t:
        b(coat,0,(y+a)/2,z-2,w*.79,a-y+1,4)
        b(bib,0,(y+a)/2,z-.38,w*.55,a-y+.5,1.3)
    if leg:
        for j in sides:
            if j == 1 and wing and k not in ("squirrel","emperor","wyvern"):
                continue
            q = w*(.31 if j<0 and k in ("frog","bunny","hopper") else .23)
            pair(ink if k=="panda" else coat,w*.36,foot*.61,j*l*.32,q,foot*1.22,q*1.22)
            pair(bib if k!="panda" else ink,w*.36,.56,j*l*.32+.35,q+.36,1.12,q+1)
            if t:
                pair(glow,w*.36,foot*.47,j*l*.32,q+.16,.52,q*1.22+.16)
    else:
        for i in range(2+t):
            pair(bib if i<t+1 else glow,w*.5+i*.86,y-i*.31,1-i*.62,1.25,1.2,l*.44)
    # Cheeks and face
    b(coat,0,a,z,r,r*.79,5.5)
    b(bib,0,a-r*.28,z+.4,r*.91,r*.26,5)
    if k in ("panda","fungus","sabre","lynx"):
        pair(ink if k=="panda" else bib,r*.29,a,z+2.8,2.4,3.8,.32)
    pair(ink,r*.27,a+.13,z+2.94,1.35,1.78-.18*t,.55)
    pair(light,r*.245,a+.5,z+3.24,.49,.5,.13)
    if t==0:
        pair("ff8d97",r*.36,a-.89,z+2.94,1,.43,.52)
    if fur or wing or k in ("rhino","walrus"):
        snout = 1.4+t*.58 if k not in ("vulture","pony","emperor","unicorn") else 3+t*.65
        b(gold if k=="vulture" else bib,0,a-.95,z+2.81+snout/2,2.98,1.61,snout)
        b(ink,0,a-.52,z+2.83+snout,1.48,.89,.39)
        if k in ("sabre","walrus","hell","emperor","gargoyle"):
            pair(light,1.16,a-1.6-.61*t,z+2.88+snout,.58,1.41+t*1.2,.61)
    else:
        b(ink,0,a-.96,z+3,1.7,.91,.36)
        b("ff788a",0,a-1.29,z+3.21,1,.43,.17)
    if fur or (wing and k not in ("emperor","wyvern","vulture")) or k=="rhino":
        ear = (1+t*.3) if k in ("ice","otter","panda","mane","pony","ram") else 2+t
        if k in ("hopper","fennec","bunny","ivy","bat"):
            ear += 2+t
        pair(ink if k=="panda" else coat,r*.37,a+r*.37+ear*.42,z,2.2,ear,2.3)
        pair(bib,r*.37,a+r*.37+ear*.48,z+1.19,1.19,ear*.71,.28)
        if k in ("lynx","hopper","bat","fox","squirrel"):
            pair(ink,r*.37,a+r*.37+ear*.94,z,1.27,1.27,1.37)
    top = a+r*.39
    b(glow,0,top-.52,z+2.83,1.1,1.38,.35)
    if t:
        b(gold,0,a-r*.42,z+1.45,2.25,2.12,2.55)
        b(glow,0,a-r*.42,z+2.78,1.38,1.53,.39)
    # Tails fan out behind the hips.
    fan = (t if k=="kitsune" else int(t==2 and k=="fox"))
    for j in range(-fan,fan+1):
        for i in range(3+t*2):
            fluffy = k in ("fox","kitsune","squirrel","fennec","stag","reef","astral")
            q = (2.4+i*.52 if fluffy else 2.5-i*.24)
            if k in ("ice","bunny","panda","lynx","frog","walrus","snail"):
                b(bib,0,y,-l*.5,3,3,3)
                break
            u = y+(i**1.4*.61 if fluffy else sin(i*.99)*1.45)
            v = -l*.46-i*1.35
            x = i*j*1.26 if fan else (0 if fluffy else i*i*.093)
            tip = i==2+2*t
            if tip and k in ("whale","tusk","koi","gill","flyfish","isle","eel"):
                for s in sides:
                    b(glow,x+s*1.7,u,v,3.8,.89,2.4)
            if tip and k in ("club","mane","wyvern"):
                q = 3.2+t
            b((bib if fluffy else glow) if tip else coat,x,u,v,q,q,2.35)
            if not fluffy and t:
                b(glow,x,u+q*.5,v,q*.53,1.04,1.65)
    if k in ("emperor","wyvern"):
        # Folded hatchling fins grow into broad, ribbed, scalloped membranes.
        n = 4+5*t
        for i in range(n):
            x = w*.42+i*1.08
            crest = y+h*.32 + min(i,n*.62)*1.23 - max(0,i-n*.62)*.52
            drop = 2+t*2.7 + 1.6*cos(i*pi/2)
            pair(glow,x,crest,-.7,1.38,1.53,1.68)
            pair("8e193b" if i%4 else coat,x,crest-drop/2-.54,-.8,1.13,drop,.92)
            pair("ef5030",x,crest-drop-.43,-.8,1.18,1.22,1.08)
            if i%4==0:
                pair(gold,x,crest-drop/2,-.18,.52,drop+.65,.41)
        for i in range(2+2*t):
            spike(0,y+h*.45,2-i*1.6,2+t,glow,0,-.55)
        for i in range(2+t):
            b("dd763d",0,y+.5+i*2.15,z+.35,w*.57-i*.35,.46,.54)
        pair(gold,1.95,a+1.12,z+2.94,2.52,.62,.65)
        pair(coat,w*.41,foot*.9,l*.32,2.75,2.8,3.8)
    elif wing or k=="ray":
        for i in range(4+3*t):
            x = w*.44+i*1.34
            u = y+(.3*h)+i*(.25+.46*t)-max(0,i-t*3)*.84
            reach = 2.6+t*1.4-i*.44
            pair(glow,x,u,-1,1.63,1.31,1.81)
            pair(bib if i%3 else coat,x,u-reach*.5-.5,-1.3,1.49,reach+.34,1.23)
            pair(gold if i%2 else glow,x,u-reach-.74,-1.3,1.38,1.14,1.41)
            if t==2:
                pair(coat,x,u-reach-.61,-2.62,1.45,reach,1.43)
    summit = y+h*.5
    if shell:
        for i in range(2+t):
            b(glow if i==0 else bib,0,summit+i*1.14,0,w*1.19-1.42*i,1.27,l*1.06-1.35*i)
        summit += (2+t)*1.14
    if k in ("fungus","snail","bunny","frog","moth"):
        for i in range(-t,t+1):
            x = i*1.96
            u = summit+.81+t-abs(i)*.68
            v = -l*.31
            b("fff0c1",x,u-1.31,v,1.38,3.82,1.42)
            b("df3544",x,u+.66,v,3.7,1.44,3.41)
            b(light,x,u+1.48,v,1,1,1)
    if k in ("tree","isle","panda","ivy"):
        for i in range(-t,t+1):
            x = i*1.63
            u = summit+2+t-abs(i)
            b("824432",x,summit+1,-1,.88,4+t,.99)
            b("419253",x,u,-1,4.4,1.91,3.68)
            b("99d34e",x,u+1,-1,2.57,1.45,2.9)
    if k in ("volcano","pyramid","planet"):
        for i in range(t+1):
            b(coat,0,summit+i*1.38,0,6-i*1.2,1.59,6-i*1.2)
            b(glow,0,summit+i*1.38+.69,0,5.86-i*1.2,.46,5.86-i*1.2)
    if k in ("ice","geode","ember","club","scale","eel","frost","pony","whale","koi","vulture"):
        for i in range(2+t):
            pair(glow,w*.25,summit+i*.17,-l*.39+i*1.44,1.53,2+t+i*.48,1.69)
            if t:
                pair(bib,w*.5,summit-(2 if shell else 1),-l*.39+i*1.44,1.16,2.52,1.2)
    if k in ("mane","astral","eclipse","planet","otter","vulture","fox","stag","ivy"):
        for i in range(12):
            angle = i*pi/6
            radius = r*.57+t*.91
            orbit = k in ("planet","astral","otter","eclipse")
            if orbit:
                b(glow,radius*cos(angle),summit+2+sin(angle)*1.44,-1+radius*sin(angle),1.1,1.1,1.14)
            elif k=="mane" or i>6:
                b(glow if i%2 else bib,radius*cos(angle),a+radius*sin(angle),z-1.61,3.22,3.23,2.84)
    if k in ("gill","reef","flyfish","horse","hood","moth"):
        for i in range(-1,2):
            for j in range(t+2):
                pair(glow if j<t+1 else bib,r*.47+j*.99,a+i*(1.55+j*.77),z-.59,1.33,1.49,1.23)
    if k in ("tusk","rhino","unicorn"):
        spike(0,top-.49,z+2.55,3+t*2,glow,0,.62)
    if k in ("stag","hell","ram","emperor","wyvern","gargoyle","eclipse","frost"):
        for s in sides:
            for i in range(2+t*2):
                x = s*(1.56+i*.96)
                u = top+i*.77
                if k=="ram":
                    u = top+1.6*sin(i*.88)
                b(gold if i==1+2*t else ("80533c" if k=="stag" else glow),x,u,z-1-i*.61,1.49,1.53,1.6)
                if i%2 and k in ("stag","emperor"):
                    spike(x,u+.94,z-1-i*.61,2,glow)
    if leg and (fur or shell or k=="emperor"):
        for j in sides:
            for toe in (-1,0,1):
                pair(light if k!="ice" else "28395e",w*(.36+.077*toe),.34,
                     j*l*.32+w*.115+.91,w*.062,.68,.85)
    if t and k in ("stag","ice","fox","hell","geode","mane","sabre"):
        for row in range(t+1):
            for col in range(3):
                pair(glow if col==1 else bib,w*.46+row*.28,
                     y+h*.39-row*1.16-col*.33,l*.33-col*1.53-row*.66,
                     1.38,2.31-col*.21,1.74)
    return name,size
