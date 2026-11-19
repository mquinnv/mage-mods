import json,csv,subprocess,sys
from collections import Counter
from floors import sprite,nearest,DARK,BL,BC
N=48; BG='Black Concrete'
BOOKX=DARK|{'Blue Concrete','Blue Terracotta','Lapis Block','Crying Obsidian'}
G=[[None]*N for _ in range(N)]
def rot(s,k):                      # k clockwise quarter turns; k=1 puts the item's top to the east
    for _ in range(k%4): s={(c,15-r):v for (r,c),v in s.items()}
    return s
def norm(s):
    r0=min(r for r,c in s); c0=min(c for r,c in s); return {(r-r0,c-c0):v for (r,c),v in s.items()}
def put(s,z0,x0,h,w,ex=DARK):
    """centre sprite s in the h x w box at (z0,x0), cropping evenly if too big"""
    s=norm(s); bh=max(r for r,c in s)+1; bw=max(c for r,c in s)+1
    dz=(h-bh)//2 if bh<=h else -((bh-h+1)//2); dx=(w-bw)//2 if bw<=w else -((bw-w)//2)
    for (r,c),col in s.items():
        R,C=r+dz,c+dx
        if 0<=R<h and 0<=C<w: G[z0+R][x0+C]=nearest(col,ex)
def fill(z0,z1,x0,x1):
    for z in range(z0,z1+1):
        for x in range(x0,x1+1): G[z][x]=BG
ROOMS={'Weapons':[(1,15,1,30),(16,30,1,15)],'Hub':[(16,30,16,30)],'Tools':[(32,46,1,30)],'Armor':[(1,46,32,46)]}
for rs in ROOMS.values():
    for r in rs: fill(*r)
# hub: enchanted book, upright for someone arriving facing north
from tex import sprite as raw_sprite
BOOKMAP={(22,16,5):None,(49,33,4):None,                                   # outline -> background
 (68,37,10):'Crying Obsidian',(82,46,16):'Crying Obsidian',(68,51,16):'Purple Concrete',(84,62,19):'Purple Concrete',
 (101,75,23):'Purple Concrete',                                            # cover
 (97,20,20):'Magenta Concrete',(108,23,23):'Magenta Concrete',(137,33,32):'Magenta Concrete',(157,27,55):'Magenta Concrete',
 (164,44,43):'Magenta Concrete',(197,19,57):'Magenta Concrete',            # bookmark ribbon
 (212,150,26):'Gold Block',(211,162,22):'Gold Block',                      # clasp
 (91,91,91):'Light Gray Concrete',(153,153,153):'Light Gray Concrete',(183,183,183):'White Concrete',(214,214,214):'White Concrete'}
for (r,c),v in raw_sprite('enchanted_book').items():
    b=BOOKMAP[v]
    if b and c<15: G[16+r-1][16+c]=b
# weapons: you step out of the hub north (axe, sword) or west (bow)
put(sprite('diamond_axe'),1,16,15,15)
put(sprite('diamond_sword'),1,1,15,15)
put(rot(sprite('bow'),3),16,1,15,15)
# tools: entered walking south -> upside down on the plan; pickaxe on your left (east)
put(rot(sprite('diamond_pickaxe'),2),32,16,15,15)
put(rot(sprite('fishing_rod'),2),32,1,15,15)
# armor: entered walking east -> each piece's top points east; helmet on your left (north)
z=2   # armor: worn set stacked head to toe, as before
for n,h in [('diamond_helmet',9),('diamond_chestplate',13),('diamond_leggings',12),('diamond_boots',10)]:
    put(sprite(n),z,32,h,15); z+=h
spans=[]
# merge rarely used blocks
cnt=Counter(b for r in G for b in r if b)
rare=[b for b,n in cnt.items() if n<4 and b not in ('Gold Block',)]; keep=[b for b in cnt if b not in rare and b not in set(BOOKMAP.values())]
remap={b:min(keep,key=lambda k:sum((x-y)**2 for x,y in zip(BL[b],BL[k]))) for b in rare}
G=[[remap.get(b,b) if b else None for b in r] for r in G]
print('merged',remap)
def is_wall(z,x): return x in(0,47) or z in(0,47) or x==31 or (z==31 and x<=31)
doors={(22,31),(23,31),(24,31),(31,22),(31,23),(31,24),(39,31),(40,31)}
rows=list(csv.DictReader(open('enchants.csv')))
rows=[r for r in rows if r['Enchant'] not in ('Master Inquisitive','Unbreakable') and not (r['Group']=='Fishing rod' and r['Enchant']=='Telepathy')]
for r in rows:
    if r['Enchant']=='Telepathy': r['Group']='Pickaxe'
TIER={'Common':0,'Rare':1,'Legendary':2,'Mythical':3}
def ens(*groups):
    out=[]
    for g in groups: out+=sorted([r for r in rows if r['Group']==g],key=lambda r:(TIER[r['Tier']],r['Enchant']))
    return out
plan=[]
def assign(room,wall,cells,lst):
    assert len(cells)>=len(lst),(room,len(cells),len(lst)); cells=cells[(len(cells)-len(lst))//2:][:len(lst)]
    for c,e in zip(cells,lst): plan.append((room,wall,c,e))
assign('Weapons','north',[(0,x) for x in range(3,13)], ens('Sword'))
assign('Weapons','north',[(0,x) for x in range(21,26)],ens('Axe'))
assign('Weapons','west', [(z,0) for z in range(18,29)],ens('Bow','Trident'))
assign('Tools','south',[(47,x) for x in range(28,16,-1)],ens('Pickaxe','All tools'))   # right to left as you face south
assign('Tools','south',[(47,x) for x in range(9,7,-1)], ens('Fishing rod'))
assign('Armor','east',[(z,47) for z in range(5,8)],   ens('Helmet'))
assign('Armor','east',[(z,47) for z in range(12,14)], ens('Chestplate'))
assign('Armor','east',[(z,47) for z in range(15,24)], ens('Any armor'))
assign('Armor','east',[(z,47) for z in range(29,30)], ens('Leggings'))
assign('Armor','east',[(z,47) for z in range(37,44)], ens('Boots'))
assert len({p[2] for p in plan})==len(plan)
print(Counter(p[0] for p in plan),len(plan))
json.dump({'G':G,'plan':[[a,b,list(c),dict(e)] for a,b,c,e in plan],'doors':sorted(doors),'spans':spans},open('v5.json','w'))
COL={k:tuple(v) for k,v in BC.items()}
stk={tuple(p[2]) for p in plan}; warp={(23,23)}
s=14;W=N*s+1;px=bytearray()
for y in range(W):
    for x in range(W):
        Z,X=y//s,x//s; iy,ix=y%s,x%s
        if iy==0 or ix==0: c=(30,30,30)
        elif (Z,X) in doors: c=(150,110,60)
        elif (Z,X) in warp and min(iy,ix,s-iy,s-ix)<3: c=(255,255,0)
        elif (Z,X) in stk: c=(190,140,60) if min(iy,ix,s-iy,s-ix)<4 else (110,70,30)
        elif is_wall(Z,X): c=(80,80,86)
        elif G[Z][X] is None: c=(255,0,255)
        else: c=COL[G[Z][X]]
        px+=bytes(c)
open('v5.ppm','wb').write(b'P6 %d %d 255\n'%(W,W)+px); subprocess.run(['magick','v5.ppm','v5.png'])
