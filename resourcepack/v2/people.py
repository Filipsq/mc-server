"""Companion actors. Costume, weapon and back silhouette are selected per hero."""
from .skeleton import part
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


# Build, expression, hair shape, hair pigment, arm gesture.
PORTRAITS = {
    1:"sage glow moss b4d087 bless", 2:"robe blink icicle d4fcff cast",
    4:"runner visor hood 17204d aim", 6:"siren joy wave 49ffe6 bless",
    7:"djinn slit veil 4e3652 cast", 8:"dancer wink plait 5d2027 dance",
    9:"titan rage beard b8a1ff lift", 12:"gown dream curl ff74cb cast",
    14:"wraith void hood eee6fa bless",
    25:"duelist calm tie 152c24 lunge", 26:"dancer joy curl f8ca80 cast",
    27:"ox laugh bare 733721 guard", 28:"runner keen plait b84112 aim",
    29:"sprite glow moss 9ce253 bless",
    40:"duelist mask tie 211233 lunge", 41:"gown dream wave 43203a dance",
    42:"sage calm beard efceb1 bless", 43:"runner wink bob 4c1e51 aim",
    44:"wraith beast jackal 20182d lift",
    55:"ox scar mane c6e6ff guard", 56:"gown calm wave eeeeff cast",
    57:"titan slit hood dcecff guard", 58:"runner joy curl f98c53 aim",
    59:"ox rage beard fffff0 lift",
    70:"duelist keen fin 194e67 lift", 71:"siren wink curl f07785 bless",
    72:"sage dream tie 85cfca cast", 73:"runner scar fin 134153 lunge",
    74:"siren rage beard e6ffee cast",
    85:"sprite blink bob 962036 lunge", 86:"sprite joy plait d6765a bless",
    87:"ox glow moss 73ae44 guard", 88:"runner laugh tie d97239 aim",
    89:"sage slit beard ffa886 cast",
    100:"duelist rage mane f64a28 lunge", 101:"wraith slit wave d22354 cast",
    102:"titan scar bare 561c19 lift", 103:"runner beast jackal 342435 aim",
    104:"titan void mane e14324 guard",
    115:"duelist keen tie 0b2a25 guard", 116:"dancer wink bob 2b1d3d dance",
    117:"sage laugh beard eddfb7 lift", 118:"runner mask plait 105244 aim",
    119:"ox beast mane b45128 lunge",
    130:"duelist visor hood 4b3987 cast", 131:"gown joy curl f5d3ff bless",
    132:"ox laugh beard bd63b1 lift", 133:"runner beast bob d279ee aim",
    134:"wraith glow icicle ffedfb cast",
    145:"runner scar mane 9ddef5 lunge", 146:"siren dream fin 6569f7 bless",
    147:"titan rage tie 2b1952 guard", 148:"duelist keen plait b899f1 aim",
    149:"ox visor mane ffdf69 lift",
    160:"wraith slit hood 2b2368 lunge", 161:"gown wink wave 9966ed cast",
    162:"djinn void veil 232041 guard", 163:"dancer dream curl b4c2ff aim",
    164:"wraith blink icicle 765ee8 bless",
}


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
    shape, face, style, hair, pose = PORTRAITS[hero].split()
    spirit = face in ("glow","blink","slit","void","visor")
    skin = ink if spirit else ("ffcca0","bd7051","fca678","ffdbb0","e4a174")[hero%5]
    if style in ("jackal","fin"):
        skin = hair if style=="jackal" else "75dada"
    if shape=="sprite" and not spirit:
        skin="fff1d2"
    heavy = item in ("hammer","fist","cuff")
    sides = (-1, 1)
    brute = shape in ("ox","titan")
    ethereal = shape in ("wraith","djinn","siren")
    dress = shape in ("sage","gown","robe","sprite","dancer")
    small = shape in ("sprite","sage","ox")
    leg = 1.65 + s*(1.46 if small else 2.45 if shape in ("runner","dancer","duelist") else 1.97)
    torso = 2.46 + s*(2.27 if brute else 1.54)
    neck = leg+torso
    head = neck+2.55
    top = head+2.6
    wide = 4.15 + (.93 if brute else .27)*s + brute*1.65 - dress*.62
    arm = wide/2 + .76
    power = .45+.27*s
    reach,rise,offhand = {
        "guard":(.68,-1.84,.85),"cast":(1.65,-.66,.78),"lift":(1.17,.54,-1.5),
        "bless":(1,-2.36,1.58),"dance":(1.94,.37,.45),"aim":(1.37,-1.49,-1.73),
        "lunge":(1.43,-2.69,1.22)
    }[pose]
    grip = arm + reach*power*1.72
    hand = neck-1+rise*power
    # Segmented limbs, asymmetrical counterbalance and reinforced shoulders.
    for d in sides:
        x = d*(1.05+(.55 if brute or pose=="lunge" else .23)*s)
        part(b, 'hind*')
        z = d*(.85 if pose in ("aim","lunge") else .23)*s
        if not ethereal:
            foot = 1.77 + brute*(.4+s*.52)
            step = .58*s if d==-1 and shape=="dancer" else 0
            b(dark,x*.68,leg*.8,z*.45,foot,leg*.57,foot)
            b(cloth,x,leg*.34+step,z,foot,leg*.64,foot)
            b(ink,x,.5+step,z+.31,foot+.29,1+.33*s,foot+.88)
            b(gold,x,.99+step+s*.16,z+.32,foot+.34,.23,foot+.91)
            if s and not dress:
                b(lite,x,leg*.6,z+foot*.42,foot*.84,1.26,.79)
        part(b, 'front*')
        target = grip if d>0 or pose=="dance" or item in ("fist","cuff") else arm+power*(1.9 if offhand>0 else .44)
        wrist = hand if d>0 or pose=="dance" or item in ("fist","cuff") else neck-1+offhand*power
        for i in range(4):
            t = i/3
            width = 1.79+brute*.76+(dress or ethereal)*(.39*s*t if i<3 else 0)
            b((cloth,dark,gold,skin)[i],d*(arm+(target-arm)*t),
              neck-.86+(wrist-neck+.86)*t-(.65 if i==1 else 0),.35+t*1.69,
              width,width if i!=2 else 1.37,width+.4)
        if s and (brute or shape in ("duelist","runner","wraith")):
            for j in range(s+1):
                b((gold,cloth,dark)[j],d*(arm+.45*j),neck+.36-j*.52,.31,
                  2.42+.41*j+brute,1,3.54+brute)
            if brute:
                b(lite,d*(arm+1),neck+.89,.21,1.48,1+s,1.81)
    part(b, 'spine')
    b(dark,0,leg+torso/2,0,wide*.85,torso,3)
    b(cloth,0,neck-torso*.29,0,wide,torso*.65,3.73)
    b(leather,0,leg+.33,0,wide+.28,.97,3.78)
    b(gold,0,leg+.33,1.96,1.24,1.12,.53)
    b(gem,0,leg+.33,2.25,.68,.68,.27)
    for i in range(3+s):
        t = i/(2+s)
        for d in (sides if dress or brute else (1,)):
            b(lite,d*(t-(0 if dress or brute else .5))*wide*.43,leg+.8+(torso-1)*t,1.89,.8,1.35,.32)
    if ethereal:
        for i in range(5+3*s):
            t=i/(4+3*s)
            width=.71+t*wide
            b((gem if i%3==0 else cloth),math.sin(5*t)*(1-t)*s,leg*t,-(1-t)**2*2.7*s,
              width,1.14,width*.77+2.18)
    elif dress or s and shape=="duelist":
        for i in range(2+s*2):
            t=i/(1+s*2)
            drop = leg*(.48 if shape in ("dancer","duelist") else .96)
            y = leg-drop*t
            w = wide+.61+t**1.5*(1.3+s*(4.37 if shape=="gown" else 1.87))
            depth=3.63+t*2
            b(lite if t==1 else cloth,0,y,0,w,drop/(1+s*2)+.04,depth)
            for d in sides:
                b(gold if i%3==0 else dark,d*(w*.27),y,depth/2,1.1+t,1.16,.5)
    b(gem if mantle=="scarf" else dark,0,neck,0,5.6,.89,4.73)

    part(b, 'head')
    # Facial planes and headgear share one local frame. Young actors have larger heads.
    emit=b
    k=(1.07,1,.92)[s]+(.09 if small else -.09 if brute else 0)
    def b(c,x,y,z,w,h,depth):
        emit(c,x*k,neck+(y-neck)*k,z*k,w*k,h*k,depth*k)
    hood = style in ("hood","veil","moss","icicle")
    b(skin,0,head+.23,0,5.83,4.58,5.18)
    b(skin,0,head-1.87,.12,4.83,1.27,4.75)
    if hat!="bald":
        b(cloth if hood else hair,0,top-.24,0,6.6,1.46,5.9)
        b(dark if hood else hair,0,head,-2.14,6.4,5.3,1.7)
    for d in sides:
        x=d*(1.25 if small else 1.42)
        y=head-.16
        iris = (gem,lite,"57caf9","ffc652","82de83")[hero%5]
        if face=="void":
            if d==1:
                b(gold,0,y,2.68,2.23,1.91,.37)
                b(gem,0,y,2.91,1.02,1.52,.25)
                b(ink,0,y,3.09,.39,1.23,.26)
        elif face=="visor":
            b(gold,d*1.33,y,2.74,2.84,.84,.58)
            b("5bfaff" if hero==4 else gem,d*1.3,y,3.07,2.57,.49,.22)
            b(white,d*1.11,y,3.24,.41,.69,.19)
        elif face=="laugh" or face in ("wink","blink") and d==1:
            b(white if spirit else ink,x,y,2.73,1.17,.29,.26)
            b(white if spirit else ink,x,y+.18,2.74,.61,.32,.29)
        elif face=="slit":
            b(gem,x,y,2.7,.58,1.44,.37)
            b(white,x,y+.16,2.93,.23,.74,.18)
        else:
            angry=face in ("rage","keen","scar","beast","mask")
            h=.86 if angry else 1.55 if face in ("joy","dream","wink") else 1.24
            b(lite if spirit else white,x,y,2.7,1.41,h,.29)
            b(gem if spirit else ink,x-.13*d,y,2.89,.95,h+.06,.21)
            b(iris,x-.12*d,y-.24*h,3.01,.71,h*.32,.12)
            b(white,x-.23,y+.23*h,3.04,.33,.32,.13)
            if angry or face=="dream":
                for j in range(2):
                    b(ink,x+d*(j-.5)*.81,y+h*.54+j*.31,2.97,.91,.35,.29)
        if face=="scar" and d<0:
            b("b2463a",x,y-.89,2.73,.26,.85,.25)
        if face in ("joy","wink","laugh","dream"):
            b("fa817e",d*2.08,y-1,2.69,.84,.38,.27)
        if face=="beast":
            b(lite,d*.59,y-1,3.1,1.24,.96,1.29)
            b(ink,0,y-.74,3.86,.79,.53,.42)
        if hat!="bald":
            b(cloth if hood else hair,3*d,head+.12,.18,.98,4.84,5.5)
            if not hood:
                for i in range(2):
                    b(hair,d*(2.59-i*.81),head+1.61+i*.38,2.93,.98,1.86-i*.6,.68)
            if style in ("wave","curl","plait","mane","fin","tie","moss","icicle","beard"):
                for i in range(2+2*s):
                    shift = {"wave":math.sin(i)*1.23,"curl":(i%2)*1.11,
                             "plait":i%2*.53,"fin":i*.45,"mane":i*.41}.get(style,0)
                    x,y,z = 3.09+shift,head-1-i*1.24,-1.3-i*.72
                    if style=="tie":
                        x,y,z=.74,top-i*.77,-3.15-i*.92
                    if style=="plait":
                        z=1.6+i*.29
                        x+=.24*i
                    if style in ("beard","icicle"):
                        x,y,z=1.29-i*.18,head-1.74-i*.86,2.65
                    b(gold if style=="plait" and i%3==2 else hair,d*x,y,z,1.95-i*.12,1.98,1.62)
            if style in ("bob","jackal","fin","mane","moss"):
                for i in range(3):
                    b(hair,d*(2.97+i*.53),head-.61+i*.44,-.52,1.13,2.84-i,2)
    if face=="mask":
        b(dark,0,head-1.59,2.83,5.51,1.71,.78)
        b(gold,0,head-1.45,3.27,2.56,.31,.23)
    elif face in ("joy","laugh","wink"):
        b("681d33",0,head-1.36,2.74,1.49,.89,.53)
        b("ff6579",0,head-1.62,3.05,.95,.32,.21)
    elif face not in ("void","visor","beast"):
        b(white if spirit else leather,0,head-1.34,2.71,1,.28,.51)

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

    b = emit
    part(b, 'ornament')
    head = neck+2.55*k
    if mantle in ("sun","time","orbit") and s:
        rays(0,head,-4,4.1+s,24+s*8,gold if mantle!="orbit" else gem)
        if mantle=="time":
            for j in range(4):
                b(gold,(j-1.5)*3.65,head+5.73,-4,.64,2.38,.87)
    if mantle=="whirl" and hero!=7:
        for i in range(9+6*s):
            r = 1.21+i*.21
            b(gem if i%3 else lite,r*math.sin(i*.48),.43+i*.34,r*math.cos(i*.48),2.44,1.02,2.52)
    if mantle=="scarf":
        for i in range(4+3*s):
            b(gem,-2-i*.95,neck+math.sin(i*.73),-2.65-i*.53,1.46,1.78,.83)
    for d in sides:
        part(b, "wing*" if mantle in ("wings","moth") else "fin*" if mantle=="fins" else "cloak")
        if mantle in ("wings","leaves","moth","fins","silk","ice","storm"):
            for i in range(2+s*2):
                count = 2+s+(i%2)
                for j in range(count):
                    x = 1.08+i*.41+j*1.26
                    y = neck-.1-i*.96+j*{
                        "wings":1.39, "leaves":-.77, "moth":1.26-.47*i, "fins":.6,
                        "silk":-1.42, "ice":1.84-i*.31, "storm":.8*(-1)**i
                    }[mantle]
                    b((lite if i%2 else gem) if j==count-1 else (dark if i%2 else cloth),
                      d*x,y,-2.06-i*.37-j*.47,2.74-j*.22,3.54-j*.26,1.66)
        part(b, 'glove*')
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
        part(b, 'weapon')
        if item=="bow":
            for j in range(4+s*2):
                b(gold if j%3==0 else leather,grip+1-j*j*.071,hand+j*d,3,1.05,1.24,.86)
            if d==1:
                b(white,grip+1-(3+2*s)**2*.071,hand,3,.14,6+4*s,.14)
    part(b, 'weapon')
    x,y,z = grip, hand, 3.13
    if item in ("staff","frost","branch","spear","trident","hammer","clock"):
        y += (1.66+s*1.25 if item=="hammer" else 3+s*1.52)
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
            part(b, 'gear')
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
