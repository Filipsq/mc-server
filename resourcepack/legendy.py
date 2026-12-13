"""Voxel companions, indexed in the order used by Roster."""
def crown(d, size):
    u = size / 48
    for x, y, r in [(3, 10, 2), (43, 6, 2), (45, 21, 1), (12, 4, 1)]:
        d.polygon([(x*u, (y-r)*u), ((x+r)*u, y*u), (x*u, (y+r)*u), ((x-r)*u, y*u)], fill="#faf2ff")
    def poly(points, color):
        d.polygon([(x*u,y*u) for x,y in points], fill=color)
    poly([(5,10),(16,18),(24,3),(32,18),(43,10),(38,31),(10,31)], "#ffad19")
    poly([(5,10),(16,18),(24,3),(24,26),(10,26)], "#ffe88a")
    poly([(10,27),(38,27),(38,31),(10,31)], "#fff1bd")
    poly([(24,14),(30,21),(24,28),(18,21)], "#6a13ab")
    poly([(24,16),(28,21),(24,25),(20,21)], "#55f6ff")

def build(g):
    colors = "gray lime light_blue orange blue black cyan yellow red purple light_blue orange magenta red white".split()
    for i, color in enumerate(colors):
        parts = []
        def block(x,y,z,w,h,depth,t):
            faces = {k: {"texture":"#"+t,"uv":[0,0,16,16]} for k in ("north","south","east","west","up","down")}
            parts.append({"from":[x,y,z],"to":[x+w,y+h,z+depth],"faces":faces})
        block(5,2,6,6,6,4,"coat")
        block(4,8,4,8,6,8,"coat")
        block(5,8,11,6,4,1.2,"mask")
        block(5,3,5,6,1,6,"trim")
        for x in (4,9):
            block(x,0,6,3,2,4,"mask")
            block(x+1.5,10,12,1,1,0.5,"eyes")
        for x in (3,11):
            block(x,4,6,2,4,4,"trim")
            if i>=9:
                block(2*x-5,6,3,4,5,2,"coat")
                block(2*x-5,11,3,4,1,2,"trim")
        if i%3==0:
            block(3,12,4,10,1,9,"trim")
            for x in (3,7,11):
                block(x,13,10,2,2+i//6,3,"trim")
        elif i%3==1:
            block(12,1,11,1,11,1,"trim")
            block(11,12,10,3,3,3,"eyes")
            block(6,14,6,4,1,4,"trim")
        else:
            block(2,12,3,12,1,10,"trim")
            block(5,14,5,6,2,6,"coat")
            block(6,16,6,4,2,4,"coat")
        tex = {"coat":color+"_concrete","mask":"black_concrete","trim":"gold_block" if i>=9 else "iron_block",
               "eyes":"diamond_block" if i%2 else "sea_lantern","particle":color+"_concrete"}
        model = {"textures":{k:"minecraft:block/"+v for k,v in tex.items()},"elements":parts,
                 "display":{"gui":{"rotation":[15,-25,0],"scale":[0.8]*3},"fixed":{"scale":[1]*3}}}
        key = "h"+str(i)
        g.write_json(model,"models","item","legendy",key+".json",compact=True)
        g.write_json({"model":{"type":"minecraft:model","model":"mchosting:item/legendy/"+key}},"items","legendy",key+".json")
