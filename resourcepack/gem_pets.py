"""Build the voxel coats used by GemPet. Coordinates are relative to the feet, +Z is the face."""
import json
import re
from pathlib import Path

root = Path(__file__).parent
assets = root / 'pack/assets/mchosting'
java = root.parent / 'lowy/src/main/java/pl/mchosting/server/lowy/SpeciesLook.java'
directions = 'north south east west up down'.split()


def save(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(',', ':')) + '\n', encoding='utf8')


def model(kind):
    parts = []

    def box(x, y, z, width, height, depth, tint=0):
        face = {'texture': '#gem', 'tintindex': tint, 'uv': [0, 0, 16, 16]}
        parts.append({'from': [8+x-width/2, y, 8+z-depth/2],
                      'to': [8+x+width/2, y+height, 8+z+depth/2],
                      'faces': {d: face for d in directions}})

    def eyes(y, z, space=2.5):
        for side in (-space, space):
            box(side, y, z, 1.65, 2.4, .45, 3)
            box(side-.23, y+1.35, z+.26, .8, .8, .2, 4)

    def wings(y):
        for side in (-1, 1):
            box(6*side, y, -1, 6, 1, 5, 2)
            box(10*side, y+1, -2, 3, 1, 4, 4)

    def legs(width, length, height):
        for a in (-width, width):
            for b in (-length, length):
                box(a, 0, b, 2.8, height, 3, 1)
                box(a, 0, b, 3, 1.3, 3.2, 5)

    if kind == 'SHULKER':
        # Bevelled crystal shell, luminous clasp, recessed pearl and open lid.
        for y, w, h, tone in [(0,10,1,5),(1,12,2,1),(3,13,1,0),(4,12,1,2),
                              (10,13,1,1),(11,12,2,0),(13,10,1,2),(14,7,1,0)]:
            box(0,y,0,w,h,w-3,tone)
            box(0,y,0,w-3,h,w,tone)
        box(0,5,0,7,5,7,2)
        eyes(6,3.55,1.8)
        box(0,3,6.6,2,2,1,4)
        for side in (-1,1):
            box(side*5,4,0,1.2,3,5,0)
            box(side*3,11,6.1,1,2,.8,4)
            box(side*2,15,0,1.5,1.3,1.5,2)
        box(0,15,0,1.6,2.4,1.6,4)
    elif kind == 'PANDA':
        legs(3,3,4)
        box(0,3,0,10,7,10,2)
        box(0,4,0,12,5,8,2)
        box(0,5,4,10,8,7,2)
        box(0,6,4,12,6,5,2)
        for a in (-1,1):
            box(a*4.4,12,4,3,2,3,5)
            box(a*4.4,14,4,2,1,2,5)
            box(a*2.7,7,7.6,3.4,3.7,.6,1)
            box(a*5,3,2,2.4,4,3,5)
        eyes(8,8,2.6)
        box(0,6,8,3,2.2,2,4)
        box(0,7.4,9,1.8,1,.6,3)
    elif kind in ('SLIME', 'MAGMA_CUBE'):
        box(0, 0, 0, 13, 12, 13)
        box(0, 4, 0, 13.4, 3, 13.4, 1)
        if kind != 'SLIME':
            box(0, 8, 0, 14, 5, 14, 2)
        eyes(5, 6.85)
        box(0, 2, 6.6, 2, 1, .6, 3)
    elif kind in ('SPIDER','CAVE_SPIDER','SILVERFISH','ENDERMITE'):
        for i in range(4):
            box(0, 1, 4-i*3, 7-i, 5-i*.45, 3, i%2)
            for a in (-1,1):
                box(a*5, 1.75, 4-i*3, 5, 1, 1.2, 1)
                box(a*7, 0, 4-i*3, 1, 2.5, 1.2, 5)
        eyes(2.4,5.6,1.8)
    elif kind in ('BEE','BAT','ALLAY','VEX','PHANTOM','CHICKEN','PARROT'):
        box(0, 3, 0, 8, 7, 10)
        box(0, 6, 3, 8, 6, 6, 2)
        eyes(7,6.15)
        wings(8)
        if kind in ('CHICKEN','PARROT'):
            box(0,6,7,3,2,2,5)
            box(0,12,3,2,2,4,1)
            for a in (-2,2):
                box(a,0,0,1.5,3,2,5)
        else:
            for a in (-3,3):
                box(a,12,3,1,2,1,5)
            box(0,2.9,-2,8.2,7.2,2,1)
    elif kind in ('HUSK','WITCH','STRAY','SNOW_GOLEM','SKELETON','CREEPER','ZOMBIE','BOGGED','WARDEN','PIGLIN','PIGLIN_BRUTE','ZOMBIFIED_PIGLIN','WITHER_SKELETON','BLAZE','ENDERMAN','IRON_GOLEM','CREAKING','EVOKER','ILLUSIONER','BREEZE','STRIDER'):
        tall=kind=='ENDERMAN'
        box(0,5,0,6,6,4)
        box(0,11,0,9,8,8,2)
        eyes(14,4.2)
        for a in (-1,1):
            box(a*1.65,0,0,1.5 if tall else 3,5,3,1)
            if kind!='CREEPER':
                box(a*4.25,2 if tall else 5,0,2,9 if tall else 6,3,1)
            if kind=='WARDEN':
                box(a*5,14,0,2,6,2,5)
        if kind in ('WITCH','ILLUSIONER'):
            box(0,18,0,12,1,11,1)
            box(0,19,0,6,3,6,5)
        if kind=='CREEPER':
            box(0,12,4.1,3,2,.5,3)
        if 'PIGLIN' in kind:
            box(0,12,5,4,2,2)
        box(0,8,2.15,2,2,.5,4)
    else:
        longneck=kind in ('HORSE','DONKEY','MULE','CAMEL','LLAMA','SKELETON_HORSE','ZOMBIE_HORSE')
        low=kind in ('TURTLE','FROG','ARMADILLO')
        h=2 if low else 5
        legs(3,4,h)
        box(0,h,0,9,7,12)
        box(0,h+5,-1,9.2,2,10,2)
        head=h+(7 if longneck else 2)
        if longneck:
            box(0,h+4,4,5,7,5,1)
        box(0,head,5,9,7,7)
        eyes(head+3,8.65)
        box(0,head+.5,9,4,2.5,2,2)
        box(0,head+2,10,2,1,.5,3)
        for a in (-1,1):
            if not low:
                box(a*3,head+7,5,2,5 if kind=='RABBIT' else 2,2,1)
            if kind in ('COW','MOOSHROOM','GOAT','RAVAGER','HOGLIN','ZOGLIN'):
                box(a*5,head+5,5,1.4,3,2,4)
            if kind in ('WOLF','FOX','CAT','OCELOT','PANDA'):
                box(a*3,head+9,5,1,1,1,5)
            box(a*4.5,h+2,-2,0.3,2,2,1)
        if kind in ('FOX','WOLF','CAT','OCELOT'):
            box(0,h+1,-8,3,3,6,1)
            box(0,h+3,-10,3,3,3,4)
        if kind=='MOOSHROOM':
            box(0,h+7,-2,2,2,2,4)
            box(0,h+9,-2,6,1.5,5,5)
    return {'textures': {'gem':'minecraft:block/white_concrete','particle':'#gem'}, 'elements':parts}


def split_egg():
    # Cross sections of a faceted shell. A stepped seam separates the two halves.
    textures = dict(shell='quartz_block_side', gold='gold_block', band='purple_concrete',
                    gem='diamond_block', light='sea_lantern', shade='purpur_block')
    for side in (-1, 1):
        name='jajo_lewe' if side<0 else 'jajo_prawe'
        parts=[]
        def block(x,y,z,X,Y,Z,mat):
            face={'texture':'#'+mat,'uv':[0,0,16,16]}
            parts.append({'from':[x,y,z],'to':[X,Y,Z],'faces':{f:face for f in directions}})
        for i,r in enumerate([3,5,6,7,7,7,6,6,5,4,2]):
            y=2*i-3
            seam=8+[0,1,0,-1][i%4]
            mat=['gold','band','shade','shell','gold','band','gold','shell','shell','shade','gold'][i]
            for z in range(-r,r):
                width=min(r,2*r-2-max(z,-z-1))
                x,X=(8-width,seam) if side<0 else (seam,8+width)
                if x<X:
                    block(x,y,8+z,X,y+2,9+z,mat)
            for d in (-1,1):
                edge=8+r if d>0 else 8-r-1
                if i in (4,5,6):
                    a,b=(seam,11 if i==5 else 10) if side>0 else (5 if i==5 else 6,seam)
                    block(a,y,edge,b,y+2,edge+1,'gem' if i==5 else 'light')
                if i in (3,7):
                    x=8+side*3
                    block(x,y,edge,x+1,y+1,edge+1,'gold')
        palette={k:'minecraft:block/'+v for k,v in textures.items()}
        save(assets/f'models/item/lowy/{name}.json',{'textures':palette,'elements':parts})
        save(assets/f'items/lowy/{name}.json',{'model':{'type':'minecraft:model','model':f'mchosting:item/lowy/{name}'}})


def build():
    split_egg()
    kinds=set(re.findall(r'-> EntityType\.([A-Z_]+);',java.read_text(encoding='utf8')))
    for kind in sorted(kinds):
        name=kind.lower()
        save(assets/f'models/item/lowy/okazy/{name}.json',model(kind))
        tints=[{'type':'minecraft:custom_model_data','index':i,'default':color}
               for i,color in enumerate([0x39e88f,0x126647,0x88ffbc,0x181123,0xffffff,0x265464])]
        save(assets/f'items/lowy/okazy/{name}.json',{'model':{'type':'minecraft:model','model':f'mchosting:item/lowy/okazy/{name}','tints':tints}})
    print(len(kinds),'voxel coat models')
    for sub in ('items', 'models/item'):
        path = assets / sub / 'lowy/kostka.json'
        path.write_bytes((root / ('kostka_' + sub.split('/')[0] + '.json')).read_bytes())


if __name__ == '__main__':
    build()
