"""Companion actors. Costume, weapon and back silhouette are selected per hero."""
import math

# headdress, held item, mantle, name
ORIGINAL = {
    1: "oak branch leaves Leśny Druid",
    2: "hat frost ice Lodowy Mag",
    4: "goggles crossbow scarf Łowca Burz",
    6: "lotus bowl whirl Opiekunka Źródeł",
    7: "turban cuff whirl Piaskowy Duch",
    8: "sun fan silk Córka Słońca",
    9: "horn hammer storm Władca Gromu",
    12: "star star orbit Królowa Gwiazd",
    14: "hood clock time Bóg Czasu",
}
ACTORS = [
    ["straw saber scarf Ronin Klonowych Liści", "lotus branch leaves Szeptunka Konwalii",
     "bald fist sun Mnich Dębowego Kręgu", "oak bow leaves Łowczyni Kniei", "hood staff moth Mistrz Paproci"],
    ["turban hook silk Szermierz Oazy", "sun fan sun Kapłanka Wydm", "straw urn whirl Pustelnik Mirażu",
     "cat crossbow scarf Tropicielka Skarabeuszy", "jackal staff wings Strażnik Piramid"],
    ["horn saber ice Ronin Zamieci", "ice frost silk Zaklinaczka Śniegu", "hood fist ice Asceta Lodowca",
     "fur bow wings Łowczyni Zorzy", "fur hammer storm Wódz Tundry"],
    ["fin trident scarf Ronin Rafy", "shell bowl silk Syrena Laguny", "lotus cuff whirl Mnich Pereł",
     "fin spear whirl Harpunniczka Głębin", "shell trident fins Władca Przypływu"],
    ["cap hook leaves Ronin Zarodników", "cap urn moth Wiedźma Muchomorów", "oak fist moth Strażnik Grzybni",
     "goggles bow moth Zbieraczka Zarodników", "cap branch leaves Król Borowików"],
    ["horn hook storm Ronin Popiołu", "horn star wings Wróżbitka Magmy", "bald hammer storm Kowal Kaldery",
     "jackal bow storm Tropicielka Płomieni", "horn trident sun Pan Żużlu"],
    ["bun saber silk Ronin Bambusów", "bun fan moth Tancerka Lotosu", "bald staff leaves Mnich Zielonego Smoka",
     "straw crossbow leaves Łowczyni Jadeitu", "straw spear whirl Mistrz Tygrysa"],
    ["ice spear ice Ronin Ametystu", "hat star ice Zaklinaczka Geody", "goggles hammer ice Szlifierz Kryształów",
     "cat bow ice Łuczniczka Pryzmatu", "star frost wings Mistrz Diamentów"],
    ["goggles saber storm Ronin Błyskawicy", "fin staff storm Przywoływaczka Chmur", "horn fist wings Mnich Nawałnicy",
     "bun crossbow wings Łowczyni Wichru", "sun hammer wings Władca Tajfunu"],
    ["hood hook orbit Ronin Zaćmienia", "star clock orbit Zaklinaczka Komet", "turban cuff orbit Mnich Mgławicy",
     "hat bow orbit Łowczyni Kwazarów", "hood star time Mistrz Osobliwości"],
]

# fabric, shadow, light, jewel, hair
COLORS = [
    "467741 183936 c4ec81 87ed56 713e30", "e8994e 723335 ffe2a7 27e4d7 442434",
    "529aff 253a83 e6faff 55faff eadff7", "119aaf 163059 a0fcf8 ff8f99 25c7da",
    "d82e4f 501e49 ffe0ba 9deb59 9c516d", "ac2534 381b31 ff9133 ffd443 352134",
    "118773 122e41 b2ffd8 ff565f 251c32", "8351d8 372260 f2cbff 84faff c78efe",
    "5144be 241759 a9baff ffe835 d8dcff", "4139ab 171740 b5acff fff895 ff83d6",
]


def build(hero, stage, b):
    zone, role = divmod(hero, 15)
    s = stage
    if zone:
        costume = ACTORS[zone-1][role-10]
        region = zone-1
    else:
        costume = ORIGINAL[hero]
        region = {1:0, 2:2, 4:8, 6:3, 7:1, 8:5, 9:8, 12:9, 14:9}[hero]
    hat, item, mantle, name = costume.split(" ", 3)
    cloth, dark, lite, gem, hair = COLORS[region].split()
    if hero == 14:
        cloth, lite = "fdf5ec", "ffc548"
    if hero == 25:
        gem = "c52539"
    gold, ink, white = "fdb841", "141329", "fff9eb"
    leather = "6a3833"
    spirit = hero in (1, 2, 4, 7, 14) or hat == "jackal"
    skin = ink if spirit else ("ffcca0", "db956a", "ffc3a0")[region % 3]
    dress = hero in (1,2,6,7,8,12,14) or zone and role in (11,14)
    heavy = item in ("hammer","fist","cuff")
    sides = (-1, 1)
    leg = 2.2 + s*1.65
    torso = 3.2 + s*1.3
    neck = leg+torso
    head = neck+2.55
    top = head+2.6
    wide = 4.3 + .55*s + heavy*.8
    arm = wide/2 + .75
    spread = .4 + (.6 if item in ("fan","clock","star","cuff") else .23)*s
    grip = arm + 2*spread
    hand = neck-2.7
    hood = hat in ("hood","oak","hat","goggles","jackal")
    for d in sides:
        x = d*(1.17+.28*s)
        z = d*.29*s
        if mantle != "whirl" or hero != 7:
            b(dark,x,leg/2,z,1.9,leg,2)
            b(ink,x,.58,z+.23,2,1.16,2.52)
            b(gold,x,1.06,z+.29,2.1,.26,2.55)
        for i in range(3):
            b((cloth,dark,skin)[i],d*(arm+i*spread),neck-.7-i, .4+i*.7,2,1.8,2.2)
        b(gold,d*(arm+spread),neck-2,.98,2.12,.36,2.3)
        if s:
            for j in range(s):
                b((gold,cloth)[j],d*(arm+.27*j),neck+.04-j*.61,.35,2.42+.41*j,.68,2.96)
    b(cloth,0,leg+torso/2,0,wide,torso,3)
    b(dark,0,leg+.53,0,wide+.28,1,3.35)
    b(gold,0,leg+.53,1.8,1.24,1.12,.53)
    b(gem,0,leg+.53,2.11,.68,.68,.27)
    for i in range(3+s):
        b(lite,(i/(2+s)-.5)*wide*.66,leg+1+(torso-1)*i/(2+s),1.54,.8,.99,.23)
    if dress:
        for i in range(2+s):
            y = leg*(1-(i+.5)/(2+s))
            w = wide+.6+i*(1+.44*s)
            b(lite if i == 1+s else cloth,0,y,0,w,leg/(2+s)+.05,3.7+.65*i)
            b(dark,0,y,1.89+.33*i,1.6+i*.32,leg/(2+s)+.08,.33)
            b(gold,0,y,2.14+.33*i,.4+i%2*.67,.51,.28)
    b(skin,0,head,0,6,5.2,5.2)
    if hat != "bald":
        b(cloth if hood else hair,0,top-.24,0,6.6,1.46,5.9)
        b(dark if hood else hair,0,head,-2.14,6.4,5.3,1.7)
    for d in sides:
        b(gem if spirit else ink,d*1.53,head-.22,2.7,.98,1.47,.31)
        b(white,d*1.53-.18,head+.13,2.9,.4,.49,.15)
        if not spirit:
            b("f68b82",d*2.08,head-1.11,2.69,.84,.38,.27)
        if hat != "bald":
            b(cloth if hood else hair,3*d,head,.18,.98,5.12,5.5)
            b(dark if hood else hair,2.49*d,head+1.23,2.94,.76,1.7+.42*d,.6)
            if dress and not hood:
                for i in range(1+s*2):
                    b(lite if i==2*s else hair,d*(2.76+i*.65),head-2-i*1.46,-1.7-i*.9,2,2.48,1.91)
    b(white if spirit else leather,0,head-1.34,2.71,1,.36,.33)
    b(gem if mantle=="scarf" else dark,0,neck,0,5.98,.93,5.66)

    def rays(x,y,z,r,n,c):
        for i in range(n):
            angle = i*math.tau/n
            b(gold if i%4==0 else c,x+r*math.cos(angle),y+r*math.sin(angle),z,1,1,.8)

    if hat in ("straw","hat","cap"):
        for i in range(3+s):
            w = 9+1.25*s-i*2.05
            b(("c9904d" if i else "f4c278") if hat=="straw" else (cloth if i else lite),
              i*i*.23 if hat=="hat" else 0,top+.7+i*(1.26 if hat=="hat" else .85),0,w,1.32 if hat=="hat" else .91,w*.89)
        if hat=="cap":
            for j in range(-1-s,2+s):
                b(white,j*1.34,top+1.55,3.13+s*.55,.84,.74,1.18)
    elif hat=="bald":
        for i in range(3):
            b(leather,i-.99,head+1.48,2.67,.35,.38,.34)
    elif hat in ("turban","bun","fur"):
        b(white if hat!="bun" else hair,0,top,.1,7.53,1.9,6.2)
        b(gold,0,top-.66,.16,7.6,.38,6.24)
        b(hair if hat=="bun" else cloth,0,top+1.38,-.54,3.4+s,1.84,3.5)
    elif hat=="goggles":
        for d in sides:
            b(gold,d*1.38,top-.43,3.08,2.43,2.08,1.1)
            b("51baff",d*1.38,top-.43,3.67,1.76,1.46,.35)
    elif hat=="hood":
        for i in range(3):
            b(cloth,0,top+.58*i,-i*.7,6-i*1.64,.8,5.5)
        b(gold,0,top-.59,3.06,5.86,.42,.49)
    else:
        for d in sides:
            for j in range(2+s):
                dx,dy,dz = {
                    "oak":(.95,.72,-.3), "cat":(-.28,.79,.12), "horn":(.89,.64+.19*j,-.19),
                    "jackal":(.24,1.13,-.04), "fin":(.67,.47,-.9), "shell":(.38,.62,.18),
                    "sun":(.85,.31,.05), "star":(1.05,.48,.21), "lotus":(.72,.49,.08),
                    "ice":(.93,.73,-.16)
                }[hat]
                x = d*((2.6 if hat in ("oak","cat","jackal","horn","fin") else .7)+dx*j)
                y = top+j*dy
                b(leather if hat=="oak" else gold if hat in ("horn","sun","star") else lite,
                  x,y,1+j*dz,1.65-.19*j,1.73,1.76)
                if hat in ("oak","fin","ice","lotus"):
                    b(gem,x,y+1.15,1+j*dz,.56,1.42,.65)
    if hat not in ("bald","goggles"):
        b(gold,0,top-.19,3.13,1.48,1.45,.59)
        b(gem,0,top-.17,3.54,.84,1.03,.44)

    if mantle in ("sun","time","orbit") and s:
        rays(0,head,-4,4.1+s,24+s*8,gold if mantle!="orbit" else gem)
        if mantle=="time":
            for j in range(4):
                b(gold,(j-1.5)*3.65,head+5.73,-4,.64,2.38,.87)
    if mantle=="whirl":
        for i in range(9+6*s):
            r = 1.1+i*.24
            b(gem if i%3 else lite,r*math.sin(i*.48),.43+i*.34,r*math.cos(i*.48),1.63,.93,1.56)
    if mantle=="scarf":
        for i in range(4+3*s):
            b(gem,-2-i*.95,neck+math.sin(i*.73),-2.65-i*.53,1.46,1.78,.83)
    for d in sides:
        if mantle in ("wings","leaves","moth","fins","silk","ice","storm"):
            for i in range(2+s*2):
                count = 2+s+(i%2)
                for j in range(count):
                    x = 1.96+i*.79+j*.89
                    y = neck-1-i*.97+j*{
                        "wings":1.39, "leaves":-.77, "moth":1.26-.47*i, "fins":.6,
                        "silk":-1.42, "ice":1.84-i*.31, "storm":.8*(-1)**i
                    }[mantle]
                    b((gem if i%2 else gold) if j==count-1 else (dark if i%2 else cloth),
                      d*x,y,-2.61-i*.6-j*.38,1.58,2.36,1.24)
        if item in ("fist","cuff"):
            b(dark if item=="fist" else skin,d*grip,hand,2,2.7+s,2.61+s,3.8)
            b(gold,d*grip,hand+.83,2,2.91+s,.64,4)
            for i in range(3):
                b(lite,d*grip+(i-1)*(.78+.18*s),hand,4,.72+.18*s,1.18,.56)
            if item=="fist":
                for i in range(4):
                    b(leather,d*(i+.48)*.8,neck-1.36+.32*i,2.72,.92,.96,.96)
        if item=="fan" and (d==1 or s==2):
            for i in range(5+s*2):
                b(gold if i%2 else cloth,d*grip+(i-2-s)*.76,hand+1.79,3,.78,3.63+s-abs(i-2-s)*.44,.55)
        if item=="bow":
            for j in range(4+s*2):
                b(gold if j%3==0 else leather,grip+1-j*j*.071,hand+j*d,3,1.05,1.24,.86)
            if d==1:
                b(white,grip+1-(3+2*s)**2*.071,hand,3,.14,6+4*s,.14)
    x,y,z = grip, hand, 3.13
    if item in ("staff","frost","branch","spear","trident","hammer","clock"):
        y += 3+s*1.52
        b(leather,x,(y+.6)/2,z,.68,y-.6,.68)
        b(gold,x,y-1,z,1.1,.69,1.1)
        if item=="hammer":
            b(cloth,x,y,z,4+s,2.62+s,3.34)
            for d in sides:
                b(gold,x+d*(1.72+s*.5),y,z,.67,2.83+s,3.62)
            b(gem,x,y,z+1.8,1.3,1.3,.49)
        elif item in ("trident","spear"):
            b(lite,x,y+1,z,1.27,3+s,1.2)
            if item=="trident":
                b(gold,x,y-.41,z,3.8,.56,.67)
                for d in sides:
                    b(gem,x+d*1.67,y+.64,z,.61,2.6,.64)
        elif item=="branch":
            for j in range(2+s):
                b(leather,x+.64*j,y+j*.85,z,1.21,1.16,1.19)
                b(gem,x+.64*j+1.12,y+j*.85,z,1.38,.64,1.61)
            b(cloth,x+1,y+2+s,z,2+s,1.41,2+s)
        else:
            rays(x,y+.9,z,1.46+.33*s,12,lite)
            if item=="clock":
                b(white,x,y+.9,z-.21,2.68+s,.01+2.68+s,.77)
                b(ink,x,y+1.54,z+.41,.26,1.48,.24)
                b(ink,x+.44,y+.9,z+.41,1.19,.25,.24)
            else:
                b(gem,x,y+.9,z,1.41,1.91,1.46)
    elif item in ("saber","hook"):
        b(gold,x+.4,y-.52,z,.58,1.96,1.33)
        for j in range(4+s*2):
            b(white,x+1+.94*j,y-.36-.39*j,z,1.09,.77,.47)
        if item=="hook":
            b(gold,x+1+.94*j,y+.57-.39*j,z,.86,2.08,.72)
        for j in range(s):
            b(ink,-3,leg+j*.85,-1,1.1,.76,8)
            b(gold,-3,leg+j*.85,3.05,1.19,.83,.47)
    elif item=="crossbow":
        b(leather,x,y,z,1,1,4+s)
        b(gold,x,y,z+1.15,4+2*s,.84,.83)
        b(gem,x,y+.66,z+.15,.48,.42,4.6+s)
    elif item=="star":
        b(gold,x,y+2.83,z,.66,3+s,1)
        b(gold,x,y+2.83,z,3+s,.66,1)
        b(gem,x,y+2.83,z+.15,1.56,1.56,1.42)
    elif item in ("bowl","urn"):
        b(gold,x,y+1,z,2.27,1 if item=="bowl" else 3,2.27)
        b(lite,x,y+1.53,z,3.13,.53,3.13)
        b(cloth,x,y+1.89,z,2.53,.32,2.53)
        if s and item=="bowl":
            b(cloth,x,y/2+1,z+1.3,.83,y+1,.74)
    size = 4 if hero in (9,12,14) or role==14 else 3 if heavy or role==11 else 2
    return name, size
