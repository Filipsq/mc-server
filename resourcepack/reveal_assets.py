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
                ray = math.cos(20*a)
                if 18 < r < 31 + 24*max(0, ray)**5:
                    pixel = (255, 246, 165, 255) if r < 26 else (255, 149, 23, 255)
            else:
                arm = math.cos(4*a + r*.16) + rng.random()*.55
                if r < 48 + arm*7:
                    pixel = [(12, 8, 41, 255), (34, 19, 84, 255), (81, 40, 164, 255),
                             (157, 75, 244, 255), (123, 212, 255, 255)][int((arm+1)*1.9)]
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
