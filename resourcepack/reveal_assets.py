"""Pack-only reveal models. No external dependencies on the deploy runner."""
import json
import math
import random
import struct
import zipfile
import zlib
from pathlib import Path


def sprite(level):
    # Pixel-art cutout: a solar corona, spiral nebula, then a prismatic starburst.
    rng = random.Random(832 + level)
    rows = bytearray()
    for y in range(128):
        rows.append(0)
        for x in range(128):
            dx, dy = x - 63.5, y - 63.5
            r, a = math.hypot(dx, dy), math.atan2(dy, dx)
            pixel = (0, 0, 0, 0)
            if level == 0:
                ray = math.cos(16*a + .038*r)
                if 18 < r < 31 + 24*max(0, ray)**5:
                    pixel = (255, max(88,int(255-4*(r-18))), max(24,int(186-6*(r-20))), 255)
                if abs(r-35)<.65 or (abs(r-39)<.6 and math.cos(a*16)>.18):
                    pixel = (255, 225, 133, 255)
            else:
                arm = math.cos(3*a + r*.18) + rng.random()*.25 + .15 + .14*math.cos(6*a+r*.42)
                if r < 48 + arm*7:
                    pixel = [(12, 8, 41, 255), (34, 19, 84, 255), (81, 40, 164, 255),
                             (157, 75, 244, 255), (123, 212, 255, 255)][min(4,max(0,int((arm+1)*1.9)))]
                    if rng.random() < .045:
                        pixel = (245, 238, 255, 255)
                if level == 2 and (abs(r-43)<1 or abs(r-39)<.6 or 16 < r < 62*math.cos(8*a)**16):
                    pixel = tuple(int(170+85*math.cos(a*3+i*2.094)) for i in range(3)) + (255,)
            rows.extend(pixel)

    def chunk(key, data):
        return struct.pack('>I', len(data))+key+data+struct.pack('>I', zlib.crc32(key+data))
    header = struct.pack('>IIBBBBB', 128, 128, 8, 6, 0, 0, 0)
    return bytes.fromhex('89504e470d0a1a0a')+chunk(b'IHDR', header)+chunk(b'IDAT', zlib.compress(rows))+chunk(b'IEND', b'')


def build(z):
    def put(path, data):
        info = zipfile.ZipInfo('assets/mchosting/'+path, (2026,1,1,0,0,0))
        z.writestr(info, data if isinstance(data, bytes) else json.dumps(data), zipfile.ZIP_DEFLATED)

    def model(key, data):
        put('models/item/lowy/'+key+'.json', data)
        put('items/lowy/'+key+'.json', {'model': {'type':'minecraft:model','model':'mchosting:item/lowy/'+key}})

    for level in range(3):
        key = 'sky_'+str(level)
        put('textures/item/lowy/'+key+'.png', sprite(level))
        face = {'texture':'#sky','uv':[0,0,16,16]}
        model(key, {'textures':{'sky':'mchosting:item/lowy/'+key},'elements':[
            {'from':[0,0,8],'to':[16,16,8],'faces':{'north':face,'south':face}}]})

    # Both viewing directions show the resolved value even with client item yaw correction.
    base = json.loads(Path(__file__).with_name('kostka_models.json').read_text())
    for n in range(1,7):
        dots = [(8,8)] if n%2 else []
        if n >= 2:
            dots += [(4,4),(12,12)]
        if n >= 4:
            dots += [(4,12),(12,4)]
        if n == 6:
            dots += [(4,8),(12,8)]
        parts = [base['elements'][0]]
        for side, depth in [('north',-.04),('south',16.04)]:
            for x,y in dots:
                parts.append({'from':[x-1.4,y-1.4,depth],'to':[x+1.4,y+1.4,depth],
                              'faces':{side:{'texture':'#ruby' if n==1 else '#pip','uv':[0,0,16,16]}}})
        model('face_'+str(n), {'textures':base['textures'],'elements':parts})

    # Two independent depth planes plus a foreground orbital arch.
    for key in ('nebula', 'streaks', 'orbit', 'eclipse', 'aurora', 'comet'):
        put('textures/item/lowy/'+key+'.png', scenery(key))
        face = {'texture':'#sky','uv':[0,0,16,16]}
        model(key, {'textures':{'sky':'mchosting:item/lowy/'+key},'elements':[
            {'from':[0,0,8],'to':[16,16,8],'faces':{'north':face,'south':face}}]})

    # Faceted orbiting props.
    palette = dict(dark='black_concrete', violet='purple_concrete', gold='gold_block',
                   light='sea_lantern', aqua='cyan_concrete', stone='crying_obsidian')
    def voxel(key, boxes):
        parts = []
        for x,y,z,w,h,d,color in boxes:
            parts.append({'from':[x,y,z],'to':[x+w,y+h,z+d],
                          'faces':{side:{'texture':'#'+color,'uv':[0,0,16,16]}
                                   for side in ('up','down','north','south','east','west')}})
        model(key, {'textures':{k:'minecraft:block/'+v for k,v in palette.items()},'elements':parts})

    voxel('shard',[(6,1,6,4,14,4,'light'),(5,3,5,6,10,6,'aqua'),(4,6,4,8,3,8,'gold')])
    voxel('planet',[(2,2,2,12,12,12,'violet'),(1,5,1,14,6,14,'aqua'),
                    (4,1,4,8,14,8,'light'),(-4,7,-4,24,1,2,'gold'),(-4,7,18,24,1,2,'gold'),
                    (-4,7,-2,2,1,20,'gold'),(18,7,-2,2,1,20,'gold')])


def scenery(key):
    rng = random.Random(574)
    n = 256
    rows = bytearray()
    for y in range(n):
        rows.append(0)
        for x in range(n):
            u,v=(x-127.5)/128,(y-127.5)/128
            r,a=math.hypot(u,v),math.atan2(v,u)
            color=(0,0,0,0)
            if key=='nebula':
                f = 0.0
                for freq in (3,7,15,31,63):
                    f += math.sin(u*freq+math.sin(v*freq+f))*math.cos(v*freq-u*2)/freq**.55
                band=math.exp(-abs(v-.35*u+.26*f)*6)
                mist=band*(.8+.28*f)+.12*f
                color=tuple(min(255,max(0,int(c))) for c in
                            (8+mist*(86+64*u),6+mist*(59-36*u),29+mist*146))+(255,)
                if rng.random()<.008:
                    color=(170,201,255,255)
            elif key=='comet':
                # Four-point ice star with a sapphire fringe.
                star = abs(u)**.56 + abs(v)**.56
                if star < .94:
                    color = (72, 143, 251, 255)
                if star < .8 or r < .24:
                    color = (85, 247, 255, 255)
                if star < .62 or r < .14:
                    color = (255, 253, 218, 255)
            elif key=='aurora':
                band = abs(r-.69-.104*math.sin(3*a+.9)-.035*math.cos(6*a))
                if band < .074 and (band < .009 or int(band*520)%7<2):
                    color=(int(92+65*math.cos(a*3)),int(181+68*math.sin(a*3)),255,255)
                if abs(r-.85)<.007 and math.cos(a*12)>.15:
                    color=(238,222,255,255)
            elif key=='streaks':
                ray=math.cos(89*a+4*math.sin(13*a))
                if .29<r<.95 and ray>.97 and math.sin(a*31+r*9)>.36:
                    color=(137,212,255,255) if ray>.993 else (81,79,207,255)
            elif key=='orbit':
                if abs(r-.81)<.009 or abs(r-.72)<.006 or (.73<r<.79 and math.cos(40*a)>.87):
                    color=(255,214,105,255)
                if abs(r-.82)+.75*abs(math.sin(6*a))<.125:
                    color=(255,252,205,255)
            elif key=='eclipse':
                if r<.52:
                    color=(7,2,21,255)
                elif r<.56:
                    color=(255,243,210,255)
                elif r<.63+.055*math.sin(29*a)+.027*math.cos(43*a):
                    color=(255,105,39,255)
                if abs(v+.17*u+.045*math.sin(u*4))<.035*(1-abs(u)):
                    color=(255,196,75,255)
            rows.extend(color)
    def chunk(tag,data):
        return struct.pack('>I',len(data))+tag+data+struct.pack('>I',zlib.crc32(tag+data))
    return (bytes.fromhex('89504e470d0a1a0a')+
            chunk(b'IHDR',struct.pack('>IIBBBBB',n,n,8,6,0,0,0))+
            chunk(b'IDAT',zlib.compress(rows))+chunk(b'IEND',b''))
