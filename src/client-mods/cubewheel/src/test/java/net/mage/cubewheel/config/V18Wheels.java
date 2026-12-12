package net.mage.cubewheel.config;

import static net.mage.cubewheel.config.WheelNode.dynamic;
import static net.mage.cubewheel.config.WheelNode.leaf;
import static net.mage.cubewheel.config.WheelNode.ring;
import static net.mage.cubewheel.config.WheelNode.slice;

import java.util.ArrayList;
import java.util.List;

/** The version 18 default wheels (beta.106), as test fixtures for the version 19 upgrade. */
final class V18Wheels {
	private V18Wheels() {}

	/** Survival's: version 19's default with the Heal slice where its Commands bar is. */
	static List<WheelNode> survival() {
		List<WheelNode> w = V19Defaults.survival();
		int bar = -1;
		for (int i = 0; i < w.size(); i++) if (w.get(i).isBar()) bar = i;
		w.set(bar, DefaultConfig.healSlice());
		return w;
	}

	static List<WheelNode> skyblock() {
		List<WheelNode> w = new ArrayList<>();
		w.add(leaf("Island", "minecraft:grass_block", "/is go").withArc(
			leaf("Island menu", "minecraft:grass_block", "/is"),
			leaf("Island home", "minecraft:oak_door", "/is home"),
			leaf("Island homes", "minecraft:red_bed", "/is homes"),
			leaf("Island vault", "minecraft:chest", "/is vault")));
		w.add(leaf("Worlds", "minecraft:filled_map", "/worlds").withArc(
			leaf("Wolfhaven", "minecraft:bone", "/warp wolfhaven"),
			leaf("Tangleroots", "minecraft:vine", "/warp tangleroots"),
			leaf("Sandara", "minecraft:sand", "/warp sandara"),
			leaf("Morend", "minecraft:end_stone", "/warp morend"),
			leaf("Icehaven", "minecraft:packed_ice", "/warp icehaven")));
		w.add(leaf("Spawn", "minecraft:compass", "/spawn"));
		w.add(leaf("Jobs", "minecraft:iron_pickaxe", "/jobs"));
		w.add(leaf("Prestige", "minecraft:nether_star", "/prestige"));
		w.add(leaf("Challenges", "minecraft:target", "/challenges").withArc(
			leaf("Challenge shop", "minecraft:emerald", "/challengeshop")));
		w.add(leaf("Shop", "minecraft:emerald", "/shop").withArc(
			leaf("Auction house", "minecraft:gold_block", "/ah"),
			leaf("Cubit shop", "minecraft:diamond", "/cubitshop")));
		w.add(leaf("Sell", "minecraft:gold_ingot", "/sell"));
		w.add(DefaultConfig.healSlice());
		w.add(slice("Boss event", "minecraft:wither_skeleton_skull", "boss"));
		w.add(dynamic("Vaults", "minecraft:ender_chest", "vaults",
			leaf("All vaults", "minecraft:chest", "/pv")).shownAsArc());
		w.add(ring(DefaultConfig.MORE, "minecraft:chest",
			ring("Island", "minecraft:grass_block",
				leaf("Menu", "minecraft:grass_block", "/is"),
				leaf("Go", "minecraft:grass_block", "/is go"),
				leaf("Home", "minecraft:oak_door", "/is home"),
				leaf("Homes", "minecraft:red_bed", "/is homes"),
				leaf("Vault", "minecraft:chest", "/is vault"),
				leaf("Upgrades", "minecraft:anvil", "/is upgrades"),
				leaf("Quests", "minecraft:writable_book", "/is quests"),
				leaf("Team", "minecraft:player_head", "/is team")),
			ring("Worlds", "minecraft:filled_map",
				leaf("Worlds menu", "minecraft:filled_map", "/worlds"),
				leaf("Wolfhaven", "minecraft:bone", "/warp wolfhaven"),
				leaf("Tangleroots", "minecraft:vine", "/warp tangleroots"),
				leaf("Sandara", "minecraft:sand", "/warp sandara"),
				leaf("Morend", "minecraft:end_stone", "/warp morend"),
				leaf("Icehaven", "minecraft:packed_ice", "/warp icehaven")),
			ring("Warps", "minecraft:oak_sign",
				leaf("Spawn", "minecraft:compass", "/spawn"),
				leaf("Boss arena", "minecraft:wither_skeleton_skull", "/warp boss"),
				leaf("Pond", "minecraft:water_bucket", "/warp pond"),
				leaf("Quests", "minecraft:writable_book", "/warp quests"),
				leaf("Enchanter", "minecraft:enchanting_table", "/warp enchanter"),
				leaf("Crates", "minecraft:tripwire_hook", "/warp crates")),
			ring("Progress", "minecraft:experience_bottle",
				leaf("Jobs", "minecraft:iron_pickaxe", "/jobs"),
				leaf("Task shop", "minecraft:villager_spawn_egg", "/taskshop"),
				leaf("Prestige", "minecraft:nether_star", "/prestige"),
				leaf("Challenges", "minecraft:target", "/challenges"),
				leaf("Challenge shop", "minecraft:emerald", "/challengeshop"),
				leaf("Collection", "minecraft:bookshelf", "/collection"),
				leaf("Leaderboards", "minecraft:oak_hanging_sign", "/lb")),
			ring("Storage", "minecraft:ender_chest",
				leaf("Vaults", "minecraft:ender_chest", "/pv"),
				leaf("Vault", "minecraft:chest", "/vault"),
				leaf("Ender chest", "minecraft:ender_chest", "/ec")),
			ring("Trade", "minecraft:gold_ingot",
				leaf("Auction house", "minecraft:gold_block", "/ah"),
				leaf("Shop", "minecraft:emerald", "/shop"),
				leaf("Cubit shop", "minecraft:diamond", "/cubitshop"),
				leaf("Trade", "minecraft:villager_spawn_egg", "/trade")),
			leaf("Settings", "minecraft:comparator", "cubewheel:settings")));
		return w;
	}
}
