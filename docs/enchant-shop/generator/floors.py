import json,math,subprocess
from tex import sprite
BC={k:tuple(v) for k,v in json.load(open('blockcolors.json')).items()}
def lab(c):
    def f(u):
        u/=255; return ((u+0.055)/1.055)**2.4 if u>0.04045 else u/12.92
    r,g,b=map(f,c); X=(0.4124*r+0.3576*g+0.1805*b)/0.9505; Y=0.2126*r+0.7152*g+0.0722*b; Z=(0.0193*r+0.1192*g+0.9505*b)/1.089
    h=lambda t: t**(1/3) if t>0.008856 else 7.787*t+16/116
    return (116*h(Y)-16,500*(h(X)-h(Y)),200*(h(Y)-h(Z)))
BL={k:lab(v) for k,v in BC.items()}
DARK={'Black Concrete','Black Terracotta','Obsidian','Blackstone','Polished Blackstone','Cobbled Deepslate','Deepslate Tiles','Polished Deepslate','Black Wool'}
BG='Black Concrete'
def nearest(c, exclude=DARK):
    L=lab(c); return min((k for k in BL if k not in exclude), key=lambda k: sum((a-b)**2 for a,b in zip(L,BL[k])))
def floor(name,h,w):
    s=sprite(name)
    lum=lambda c: 0.3*c[0]+0.59*c[1]+0.11*c[2]
    # weight: outline (dark) pixels cheap to lose, body pixels expensive
    wt={k:(1 if lum(v)<60 else 10) for k,v in s.items()}
    best=None
    for dr in range(-2,4):
        for dc in range(-2,4):
            kept=sum(wt[k] for k in s if 0<=k[0]-dr<h and 0<=k[1]-dc<w)
            # prefer centred
            cen=-abs((min(r for r,c in s)+max(r for r,c in s))/2-dr-(h-1)/2)-abs((min(c for r,c in s)+max(c for r,c in s))/2-dc-(w-1)/2)
            key=(kept,cen)
            if best is None or key>best[0]: best=(key,dr,dc)
    _,dr,dc=best
    G=[[BG]*w for _ in range(h)]
    for (r,c),col in s.items():
        R,C=r-dr,c-dc
        if 0<=R<h and 0<=C<w: G[R][C]=nearest(col, DARK|({'Blue Concrete','Blue Terracotta','Lapis Block','Crying Obsidian'} if name=='enchanted_book' else set()))
    return G

import colorsys
_sprite=sprite
def sprite(name):
    s=_sprite(name)
    if name!='enchanted_book': return s
    out={}
    for k,(r,g,b) in s.items():
        h,sat,v=colorsys.rgb_to_hsv(r/255,g/255,b/255)
        if 0.02<h<0.14 and sat>0.25:          # browns of the cover -> enchanted purple
            h=0.80; sat=min(1,sat*1.2); v=min(1,v*1.15)
        out[k]=tuple(round(x*255) for x in colorsys.hsv_to_rgb(h,sat,v))
    return out
