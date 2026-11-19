import json
OX,OZ=-3856,8464
from itertools import groupby
from collections import Counter
D=json.load(open('v6.json')); G=D['G']; plan=D['plan']
CODE={'Black Concrete':'B','Diamond Block':'D','Dark Prismarine':'M','Prismarine Bricks':'K','Gray Concrete':'G','Gray Terracotta':'T',
 'Cyan Terracotta':'C','Dark Oak Planks':'A','Spruce Planks':'S','Oak Planks':'O','Smooth Stone':'N','Iron Block':'I','Tuff':'F','Snow Block':'E',
 'Oxidized Copper':'X','Warped Planks':'H','Light Gray Concrete':'L','White Concrete':'W',
 'Purple Concrete':'P','Crying Obsidian':'Y','Magenta Concrete':'R','Gold Block':'Z'}
used=Counter(b for r in G for b in r if b)
missing=set(used)-set(CODE); assert not missing,missing
assert len(set(CODE.values()))==len(CODE)
ROOMS={'Weapons + warp hub':(17,46,1,30,'axe and sword point west, bow points south, enchanted book in the hub corner (x -3840 to -3826, z 8481 to 8495) points west'),
       'Armor':(1,15,1,46,'full diamond set head to toe, helmet at the west end'),
       'Tools':(17,46,32,46,'pickaxe (north) and fishing rod (south), pointing east')}
o=[];P=o.append
P('# Enchant Shop v4: build sheet (matches the in-game build: sword in the south-west corner)\n')
P('Footprint 3x3 chunks (48x48): x -3856 to -3809, z 8464 to 8511. All coordinates are world coordinates. Floor art is laid at y=58; barrels go at y=59, chests at y=60 and the glass strip at y=61.\n')
P("""```
                              NORTH
            +-----------------------------------------------+  z=8464
            |  ARMOR: helmet  chestplate  leggings  boots   |
            |  (head to toe, top of the figure is west)     |
            +--------------------v-------------v------------+  z=8480
            |  < axe        |  WARP HUB  < |  pickaxe  >   |
       WEST |               |  enchanted   >               | EAST
            |               |  book        |               |
            |               +--------------+               |  z=8495
            |  < sword        bow v        |  fishing rod >|
            +------------------------------+---------------+  z=8511
       x=-3856         x=-3840        x=-3825         x=-3809
                              SOUTH
```""")
P('The arrows show which way the top of each picture points. Each one is the right way up for someone walking into it from the hub.\n')
P('Walls: outer walls on x=-3856, x=-3809, z=8464, z=8511. Inner walls on z=8480 (whole width, between Armor and everything else) and x=-3825 (z 8480 to 8511, between the Weapons/hub side and Tools). The hub has no wall on its west and south sides: it opens straight into the Weapons room.')
P('Doors: hub to Armor at z=8480, x -3834 to -3832; hub to Tools at x=-3825, z 8487 to 8489 (both 3 wide, centred on the hub); Tools to Armor at z=8480, x -3817 to -3816. No street door; everyone arrives by warp.\n')
P('**Shops are built into the walls.** Every shop is one wall block: a barrel at y=59, a chest at y=60 facing into the room, the shop sign on the chest front, and glass (or anything see-through) at y=61. Shops in a group sit side by side, next to the matching item on the floor. Bow and trident share one run on the south wall.\n')
P('**Warp:** stand on -3833, 58, 8488 (centre of the hub, on the book) facing west. The axe is ahead, the sword is ahead-left, the bow is to your left, the Armor door is to your right and the Tools door is behind you.\n')
P('**Reading the floor lists:** each line is one z value (one strip of blocks running west to east), starting at the west end of the room. "3B Y 2P" means 3 Black Concrete, then 1 Crying Obsidian, then 2 Purple Concrete, going east.\n')
P('## Block codes\n\n| Code | Block |\n|---|---|')
for b,c in sorted(CODE.items(),key=lambda x:x[1]):
    if b in used: P(f'| {c} | {b} |')
P('')
for nm,(z0,z1,x0,x1,desc) in ROOMS.items():
    h,w=z1-z0+1,x1-x0+1
    P(f'## {nm}: {desc}\n')
    P(f'Floor {w} wide x {h} deep, from x={x0+OX}, z={z0+OZ} to x={x1+OX}, z={z1+OZ}. Lines go from north (smallest z) to south; each line reads west to east.\n\n```')
    rc=Counter()
    for i,z in enumerate(range(z0,z1+1)):
        row=[CODE[G[z][x]] for x in range(x0,x1+1)]; rc.update(row)
        parts=[];tot=0
        for k,g in groupby(row):
            n=len(list(g));tot+=n;parts.append(k if n==1 else f'{n}{k}')
        assert tot==w
        P(f'z={z+OZ}: '+' '.join(parts))
    P('```\nFloor blocks: '+', '.join(f'{n} {c}' for c,n in rc.most_common())+f' (= {sum(rc.values())})\n')
    P('| Shop | Enchant (max level) | Tier | Wall | Position |\n|---|---|---|---|---|')
    i=0
    for room,wall,(z,x),e in plan:
        if room!=nm.split(' +')[0]: continue
        i+=1; P(f'| {i} | {e["Enchant"]} {e["Max Level"]} | {e["Tier"]} | {wall} | x={x+OX}, z={z+OZ} |')
    P('')
tot=Counter(CODE[b] for r in G for b in r if b); inv={v:k for k,v in CODE.items()}
P('## Bill of materials\n\n| Code | Block | Count |\n|---|---|---|')
for c,n in tot.most_common(): P(f'| {c} | {inv[c]} | {n} |')
P(f'| | **Floor total** | **{sum(tot.values())}** |\n\nShops: {len(plan)} barrels, {len(plan)} chests, {len(plan)} signs. Walls, glass and doors are not counted.')
open('build-sheet-v4.md','w').write('\n'.join(o))
print(sum(tot.values()),len(plan),dict(tot))
