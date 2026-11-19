# Enchant shop (ManaCube Survival)

Floor layout and build sheet for the enchantment shop. It is unrelated to the
modpack; it lives here so it has a permanent home.

- `build-sheet.md` — the build sheet: world coordinates, walls, doors, warp,
  block codes, the floor row by row for each room, shop positions and the bill
  of materials. This is the version that matches the in-game build (sword in
  the south-west corner).
- `plan.png` — top-down picture of the whole 48x48 floor. North is up.
- `generator/` — the scripts and data that produce both.

## Regenerating

Run from inside `generator/`. ImageMagick (`magick`) is needed for the pictures.

```bash
python3 v6.py      # v5.json -> v6.json + v6.png (the plan rotated to match the build)
python3 sheet6.py  # v6.json -> build-sheet-v4.md
```

Those two steps need nothing else. Copy the outputs over `../plan.png` and
`../build-sheet.md`.

`v5.py` rebuilds `v5.json` from scratch (floor art, shop assignment from
`enchants.csv`). It reads Minecraft's item and block textures from a `tex2/`
folder, which is not committed because the textures are Mojang's. Extract them
from the client jar first:

```bash
J=~/Library/Application\ Support/PrismLauncher/libraries/com/mojang/minecraft/26.2/minecraft-26.2-client.jar
mkdir -p tex2/item tex2/block
unzip -o -j -q "$J" 'assets/minecraft/textures/item/diamond_*.png' \
  'assets/minecraft/textures/item/bow.png' 'assets/minecraft/textures/item/trident.png' \
  'assets/minecraft/textures/item/fishing_rod.png' \
  'assets/minecraft/textures/item/enchanted_book.png' -d tex2/item
unzip -o -j -q "$J" 'assets/minecraft/textures/block/*.png' -d tex2/block
```

`blocks.py` recomputes `blockcolors.json` (average colour per candidate block)
from the same textures.

## History

The layout was designed 8-10 November 2026 in a temporary scratch folder that
was later wiped. These files were rebuilt on 18 November 2026 by replaying that
session's commands; every step reproduced its recorded output.
