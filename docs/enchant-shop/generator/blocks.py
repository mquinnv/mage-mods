import os,subprocess,json
from tex import pixels
B='tex2/block'
cands={
 'Black Concrete':'black_concrete','White Concrete':'white_concrete','Light Gray Concrete':'light_gray_concrete','Gray Concrete':'gray_concrete',
 'Cyan Concrete':'cyan_concrete','Light Blue Concrete':'light_blue_concrete','Blue Concrete':'blue_concrete','Purple Concrete':'purple_concrete',
 'Magenta Concrete':'magenta_concrete','Pink Concrete':'pink_concrete','Red Concrete':'red_concrete','Orange Concrete':'orange_concrete',
 'Yellow Concrete':'yellow_concrete','Lime Concrete':'lime_concrete','Green Concrete':'green_concrete','Brown Concrete':'brown_concrete',
 'Diamond Block':'diamond_block','Prismarine Bricks':'prismarine_bricks','Dark Prismarine':'dark_prismarine','Warped Planks':'warped_planks',
 'Spruce Planks':'spruce_planks','Oak Planks':'oak_planks','Dark Oak Planks':'dark_oak_planks','Jungle Planks':'jungle_planks','Birch Planks':'birch_planks',
 'Stripped Spruce Log':'stripped_spruce_log','Iron Block':'iron_block','Smooth Stone':'smooth_stone','Polished Andesite':'polished_andesite',
 'Polished Deepslate':'polished_deepslate','Deepslate Tiles':'deepslate_tiles','Amethyst Block':'amethyst_block','Purpur Block':'purpur_block',
 'Gold Block':'gold_block','Lapis Block':'lapis_block','Quartz Block':'quartz_block_side','Mud Bricks':'mud_bricks','Packed Mud':'packed_mud',
 'Brown Terracotta':'brown_terracotta','Terracotta':'terracotta','Cyan Terracotta':'cyan_terracotta','Light Blue Terracotta':'light_blue_terracotta',
 'Purple Terracotta':'purple_terracotta','Magenta Terracotta':'magenta_terracotta','Red Terracotta':'red_terracotta','Orange Terracotta':'orange_terracotta',
 'Yellow Terracotta':'yellow_terracotta','White Terracotta':'white_terracotta','Light Gray Terracotta':'light_gray_terracotta','Gray Terracotta':'gray_terracotta',
 'Black Terracotta':'black_terracotta','Blue Terracotta':'blue_terracotta','Pink Terracotta':'pink_terracotta','Green Terracotta':'green_terracotta',
 'Crimson Planks':'crimson_planks','Mangrove Planks':'mangrove_planks','Cherry Planks':'cherry_planks','Acacia Planks':'acacia_planks',
 'Bone Block':'bone_block_side','Calcite':'calcite','Tuff':'tuff','Stone':'stone','Cobbled Deepslate':'cobbled_deepslate','Obsidian':'obsidian',
 'Crying Obsidian':'crying_obsidian','Blackstone':'blackstone','Polished Blackstone':'polished_blackstone','Netherrack':'netherrack',
 'Redstone Block':'redstone_block','Emerald Block':'emerald_block','Copper Block':'copper_block','Exposed Copper':'exposed_copper',
 'Oxidized Copper':'oxidized_copper','Weathered Copper':'weathered_copper','Raw Iron Block':'raw_iron_block','Snow Block':'snow',
 'Light Blue Wool':'light_blue_wool','Cyan Wool':'cyan_wool','Magenta Wool':'magenta_wool','Purple Wool':'purple_wool',
}
out={}
for name,f in cands.items():
    p=f'{B}/{f}.png'
    if not os.path.exists(p): print('missing',f); continue
    px=pixels(p,16); cs=[v[0] for v in px.values()]
    out[name]=tuple(round(sum(c[i] for c in cs)/len(cs)) for i in range(3))
json.dump(out,open('blockcolors.json','w'),indent=0)
print(len(out))
