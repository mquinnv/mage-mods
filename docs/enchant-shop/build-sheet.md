# Enchant Shop v4: build sheet (matches the in-game build: sword in the south-west corner)

Footprint 3x3 chunks (48x48): x -3856 to -3809, z 8464 to 8511. All coordinates are world coordinates. Floor art is laid at y=58; barrels go at y=59, chests at y=60 and the glass strip at y=61.

```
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
```
The arrows show which way the top of each picture points. Each one is the right way up for someone walking into it from the hub.

Walls: outer walls on x=-3856, x=-3809, z=8464, z=8511. Inner walls on z=8480 (whole width, between Armor and everything else) and x=-3825 (z 8480 to 8511, between the Weapons/hub side and Tools). The hub has no wall on its west and south sides: it opens straight into the Weapons room.
Doors: hub to Armor at z=8480, x -3834 to -3832; hub to Tools at x=-3825, z 8487 to 8489 (both 3 wide, centred on the hub); Tools to Armor at z=8480, x -3817 to -3816. No street door; everyone arrives by warp.

**Shops are built into the walls.** Every shop is one wall block: a barrel at y=59, a chest at y=60 facing into the room, the shop sign on the chest front, and glass (or anything see-through) at y=61. Shops in a group sit side by side, next to the matching item on the floor. Bow and trident share one run on the south wall.

**Warp:** stand on -3833, 58, 8488 (centre of the hub, on the book) facing west. The axe is ahead, the sword is ahead-left, the bow is to your left, the Armor door is to your right and the Tools door is behind you.

**Reading the floor lists:** each line is one z value (one strip of blocks running west to east), starting at the west end of the room. "3B Y 2P" means 3 Black Concrete, then 1 Crying Obsidian, then 2 Purple Concrete, going east.

## Block codes

| Code | Block |
|---|---|
| A | Dark Oak Planks |
| B | Black Concrete |
| C | Cyan Terracotta |
| D | Diamond Block |
| E | Snow Block |
| F | Tuff |
| G | Gray Concrete |
| H | Warped Planks |
| K | Prismarine Bricks |
| L | Light Gray Concrete |
| M | Dark Prismarine |
| N | Smooth Stone |
| O | Oak Planks |
| P | Purple Concrete |
| R | Magenta Concrete |
| S | Spruce Planks |
| T | Gray Terracotta |
| W | White Concrete |
| X | Oxidized Copper |
| Y | Crying Obsidian |
| Z | Gold Block |

## Weapons + warp hub: axe and sword point west, bow points south, enchanted book in the hub corner (x -3840 to -3826, z 8481 to 8495) points west

Floor 30 wide x 30 deep, from x=-3855, z=8481 to x=-3826, z=8510. Lines go from north (smallest z) to south; each line reads west to east.

```
z=8481: 20B Y 2L 7B
z=8482: 19B 2P Y W L Y 5B
z=8483: 5B 2G 11B 3P Y L W 6B
z=8484: 3B S T 2X G 9B 5P Y W L Y 4B
z=8485: B 2M A 3X G 8B 6P 2Z 3R 3B
z=8486: M 2D 3X T 9B 5P R 2Z 4R 2B
z=8487: M D 3X A S T 8B Y 3P 3R Y L W Y 3B
z=8488: B M D X D G A O T 8B 2P 3R 2P Y W L Y 2B
z=8489: 2B M 2D G B A S T 7B Y 3R 3P Y L W Y 2B
z=8490: 3B M G 3B A S T 6B 3R 4P Y 2W Y 2B
z=8491: 9B A O T 5B 2R 4P Y 2W Y 3B
z=8492: 10B A S T 6B 3P Y 2W Y 4B
z=8493: 11B A O T 5B Y P Y 2W Y 5B
z=8494: 12B A T 6B Y 2B Y 6B
z=8495: 30B
z=8496: 2D G 25B T B
z=8497: 3D G 23B T O A
z=8498: M 3D G 21B G T S A
z=8499: B M 3D G 19B G B T S A
z=8500: 2B M 3D G 17B G 2B T O A
z=8501: 3B M 3D G 3B 2G 10B G 2B T O A B
z=8502: 4B M 3D G B G M G 9B G 3B T S A B
z=8503: 5B M D X D G M G 9B G 4B T O A B
z=8504: 6B M D H 2M G 8B G 4B F S A 2B
z=8505: 7B G X H G 8B G 4B F N F A 2B
z=8506: 6B M 2X M S T 6B G 4B F N F A 3B
z=8507: 5B M H 2M B A O T 4B G 2B 3T S F A 4B
z=8508: 5B 2M 4B A S 2G B 4T O S O 2A 5B
z=8509: 12B M H G T O 2S O 3A 7B
z=8510: 12B 2M G B 4A 10B
```
Floor blocks: 575 B, 43 P, 37 G, 31 A, 30 D, 28 T, 28 M, 25 Y, 22 R, 16 X, 15 S, 14 W, 12 O, 8 L, 6 F, 4 Z, 4 H, 2 N (= 900)

| Shop | Enchant (max level) | Tier | Wall | Position |
|---|---|---|---|---|
| 1 | Night Owl 5 | Common | west | x=-3856, z=8508 |
| 2 | Stasis 3 | Common | west | x=-3856, z=8507 |
| 3 | Enrage 3 | Rare | west | x=-3856, z=8506 |
| 4 | Magnet 3 | Rare | west | x=-3856, z=8505 |
| 5 | Poison 3 | Rare | west | x=-3856, z=8504 |
| 6 | Double Strike 3 | Legendary | west | x=-3856, z=8503 |
| 7 | Ice Aspect 2 | Legendary | west | x=-3856, z=8502 |
| 8 | Inquisitive 5 | Legendary | west | x=-3856, z=8501 |
| 9 | Zeus 3 | Legendary | west | x=-3856, z=8500 |
| 10 | Decapitation 3 | Common | west | x=-3856, z=8490 |
| 11 | Great Axe 3 | Common | west | x=-3856, z=8489 |
| 12 | Blessing 3 | Rare | west | x=-3856, z=8488 |
| 13 | Cripple 3 | Rare | west | x=-3856, z=8487 |
| 14 | Bleed 5 | Legendary | west | x=-3856, z=8486 |
| 15 | Great Bow 3 | Common | south | x=-3838, z=8511 |
| 16 | Sniper 3 | Common | south | x=-3837, z=8511 |
| 17 | Lightning 3 | Rare | south | x=-3836, z=8511 |
| 18 | Poison Arrow 5 | Rare | south | x=-3835, z=8511 |
| 19 | Snare 4 | Rare | south | x=-3834, z=8511 |
| 20 | Explosive 5 | Legendary | south | x=-3833, z=8511 |
| 21 | Grapple 3 | Legendary | south | x=-3832, z=8511 |
| 22 | Poseidon 3 | Common | south | x=-3831, z=8511 |
| 23 | Spark 3 | Common | south | x=-3830, z=8511 |
| 24 | Deadshot 3 | Rare | south | x=-3829, z=8511 |
| 25 | Stormcaller 3 | Rare | south | x=-3828, z=8511 |

## Armor: full diamond set head to toe, helmet at the west end

Floor 46 wide x 15 deep, from x=-3855, z=8465 to x=-3810, z=8479. Lines go from north (smallest z) to south; each line reads west to east.

```
z=8465: 46B
z=8466: 10B 5M G 26B 3G B
z=8467: 10B M 3D K G 25B G D K G B
z=8468: 3B 6G B M 4D K 5G 3B 11G B 5G 3D G B
z=8469: 2B G K 3D 2K G M E 8D K G B G K 7D 2K G M 8D G B
z=8470: B M K 2D K 4G 2M 9D K G M 9D K G M E 5D K G 2B
z=8471: B M 3D 4G 3B M 9D G M 3D K G 2M 4G 8M G 2B
z=8472: B M 3D M 3G 4B M 8D G M 3D G 18B
z=8473: B M 3D M 3G 4B M 8D G M 3D G 18B
z=8474: B M D E D M 3G 3B M 9D G M E 3D 7G M 8G 2B
z=8475: B M 4D 2M 2G 2M 2D E 6D K G M E 7D 2K G M 6D K G 2B
z=8476: 2B M 6D 2M 9D K G B M 9D K G M E 6D K G B
z=8477: 3B 6M B M 4D K 5G 3B 9M 2G B 5M 3D G B
z=8478: 10B M E 2D K G 25B M 2D G B
z=8479: 10B 5M G 26B 3M B
```
Floor blocks: 282 B, 185 D, 107 G, 83 M, 25 K, 8 E (= 690)

| Shop | Enchant (max level) | Tier | Wall | Position |
|---|---|---|---|---|
| 1 | Aquatic 1 | Common | north | x=-3851, z=8464 |
| 2 | Glowing 1 | Common | north | x=-3850, z=8464 |
| 3 | Implants 5 | Legendary | north | x=-3849, z=8464 |
| 4 | Wither 5 | Rare | north | x=-3844, z=8464 |
| 5 | Shockwave 5 | Legendary | north | x=-3843, z=8464 |
| 6 | Dragon Skin 3 | Common | north | x=-3841, z=8464 |
| 7 | Endershift 3 | Common | north | x=-3840, z=8464 |
| 8 | Patched 3 | Common | north | x=-3839, z=8464 |
| 9 | Tank 5 | Common | north | x=-3838, z=8464 |
| 10 | Turtle Shell 5 | Common | north | x=-3837, z=8464 |
| 11 | Voodoo 3 | Common | north | x=-3836, z=8464 |
| 12 | Hardened 3 | Legendary | north | x=-3835, z=8464 |
| 13 | Obsidian Shield 1 | Legendary | north | x=-3834, z=8464 |
| 14 | Overload 3 | Legendary | north | x=-3833, z=8464 |
| 15 | Trickster 5 | Rare | north | x=-3827, z=8464 |
| 16 | Jelly Boots 3 | Common | north | x=-3819, z=8464 |
| 17 | Aquaman 5 | Rare | north | x=-3818, z=8464 |
| 18 | Convulse 5 | Rare | north | x=-3817, z=8464 |
| 19 | Lava Walker 1 | Legendary | north | x=-3816, z=8464 |
| 20 | Speed 3 | Legendary | north | x=-3815, z=8464 |
| 21 | Springs 3 | Legendary | north | x=-3814, z=8464 |
| 22 | Water Walker 1 | Legendary | north | x=-3813, z=8464 |

## Tools: pickaxe (north) and fishing rod (south), pointing east

Floor 15 wide x 30 deep, from x=-3824, z=8481 to x=-3810, z=8510. Lines go from north (smallest z) to south; each line reads west to east.

```
z=8481: 15B
z=8482: B T A 12B
z=8483: B T O A 11B
z=8484: 2B T S A 10B
z=8485: 3B T O A 6B M 2B
z=8486: 4B T S A 4B M D M B
z=8487: 5B T O A 3B G D M B
z=8488: 6B T S A 2B G X M B
z=8489: 7B T O A B G X M B
z=8490: 8B T S A X D M B
z=8491: 9B T D X M 2B
z=8492: 5B 4G 2X O A 2B
z=8493: 4B G 2D 2X D G T S 2B
z=8494: 5B 5G 5B
z=8495: 15B
z=8496: 15B
z=8497: T A 13B
z=8498: T 2A 12B
z=8499: B T 2A 11B
z=8500: 2B T S A G 9B
z=8501: B G 2N S A G 8B
z=8502: B G 2N T S A G 7B
z=8503: 2B 2G B T S A G 6B
z=8504: 6B T O A G 5B
z=8505: N E 5B T O A G 4B
z=8506: E 7B T O A G 3B
z=8507: B E G 6B T O A C 2B
z=8508: 3B G C 5B T S A C B
z=8509: 5B C F 2C 2G 2T G B
z=8510: 15B
```
Floor blocks: 315 B, 30 G, 24 T, 24 A, 10 S, 9 O, 8 M, 8 X, 7 D, 6 C, 5 N, 3 E, 1 F (= 450)

| Shop | Enchant (max level) | Tier | Wall | Position |
|---|---|---|---|---|
| 1 | Smelting 3 | Common | east | x=-3809, z=8483 |
| 2 | Vein Miner 3 | Common | east | x=-3809, z=8484 |
| 3 | Telepathy 2 | Rare | east | x=-3809, z=8485 |
| 4 | Devour 3 | Common | east | x=-3809, z=8486 |
| 5 | Famine 5 | Common | east | x=-3809, z=8487 |
| 6 | Haste 3 | Common | east | x=-3809, z=8488 |
| 7 | Restore 1 | Common | east | x=-3809, z=8489 |
| 8 | End Slayer 5 | Rare | east | x=-3809, z=8490 |
| 9 | Experience 5 | Rare | east | x=-3809, z=8491 |
| 10 | Nether Slayer 5 | Rare | east | x=-3809, z=8492 |
| 11 | Life Steal 5 | Legendary | east | x=-3809, z=8493 |
| 12 | Reforged 5 | Legendary | east | x=-3809, z=8494 |
| 13 | Hook 5 | Rare | east | x=-3809, z=8502 |
| 14 | Reel 1 | Legendary | east | x=-3809, z=8503 |

## Bill of materials

| Code | Block | Count |
|---|---|---|
| B | Black Concrete | 1172 |
| D | Diamond Block | 222 |
| G | Gray Concrete | 174 |
| M | Dark Prismarine | 119 |
| A | Dark Oak Planks | 55 |
| T | Gray Terracotta | 52 |
| P | Purple Concrete | 43 |
| K | Prismarine Bricks | 25 |
| Y | Crying Obsidian | 25 |
| S | Spruce Planks | 25 |
| X | Oxidized Copper | 24 |
| R | Magenta Concrete | 22 |
| O | Oak Planks | 21 |
| W | White Concrete | 14 |
| E | Snow Block | 11 |
| L | Light Gray Concrete | 8 |
| N | Smooth Stone | 7 |
| F | Tuff | 7 |
| C | Cyan Terracotta | 6 |
| Z | Gold Block | 4 |
| H | Warped Planks | 4 |
| | **Floor total** | **2040** |

Shops: 61 barrels, 61 chests, 61 signs. Walls, glass and doors are not counted.