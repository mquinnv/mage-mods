# rotate the v5 plan a quarter turn anticlockwise (plan north -> west) to match the in-game build
import json,subprocess
from floors import BC
D=json.load(open('v5.json')); G0=D['G']
N=48
R=lambda z,x:(47-x,z)                      # plan (z,x) -> rotated (z',x')
G=[[None]*N for _ in range(N)]
for z in range(N):
    for x in range(N):
        a,b=R(z,x); G[a][b]=G0[z][x]
WALL={'north':'west','east':'north','south':'east','west':'south'}
plan=[[room,WALL[w],list(R(*c)),e] for room,w,c,e in D['plan']]
doors=sorted(R(*d) for d in D['doors'])
def is_wall(z,x): return x in(0,47) or z in(0,47) or z==16 or (x==31 and z>=16)
json.dump({'G':G,'plan':plan,'doors':doors},open('v6.json','w'))
stk={tuple(p[2]) for p in plan}; warp={R(23,23)}; dset=set(map(tuple,doors))
s=14;W=N*s+1;px=bytearray()
for y in range(W):
    for x in range(W):
        Z,X=y//s,x//s; iy,ix=y%s,x%s
        if iy==0 or ix==0: c=(30,30,30)
        elif (Z,X) in dset: c=(150,110,60)
        elif (Z,X) in warp and min(iy,ix,s-iy,s-ix)<3: c=(255,255,0)
        elif (Z,X) in stk: c=(190,140,60) if min(iy,ix,s-iy,s-ix)<4 else (110,70,30)
        elif is_wall(Z,X): c=(80,80,86)
        elif G[Z][X] is None: c=(255,0,255)
        else: c=tuple(BC[G[Z][X]])
        px+=bytes(c)
open('v6.ppm','wb').write(b'P6 %d %d 255\n'%(W,W)+px); subprocess.run(['magick','v6.ppm','v6.png'])
print('warp',R(23,23),'doors',doors)
