package net.mage.cubewheel.config;

import static net.mage.cubewheel.config.WheelNode.dynamic;
import static net.mage.cubewheel.config.WheelNode.leaf;
import static net.mage.cubewheel.config.WheelNode.ring;
import static net.mage.cubewheel.config.WheelNode.slice;

import java.util.ArrayList;
import java.util.List;

/**
 * The version 19 default wheels (beta.106-108), frozen: the upgrades before version 20 build on them, and the version
 * 20 rebuild knows their entries are defaults, not yours ({@link WheelUpgrade#rebuild}). Do not change.
 */
public final class V19Defaults {
	private V19Defaults() {}

	public static List<WheelNode> survival() {
		List<WheelNode> w = new ArrayList<>();
		// Every slice runs its own command on a click; its other entries fan out around it (an arc) while it is
		// hovered, with dots marking that they are there. Shift picks the arc entry nearest the pointer.
		// Player warps: crops and spawners are player Sushi's warps, the ones most people want.
		w.add(leaf("Sushi", "minecraft:wheat", "/warp crops")
			.withArc(leaf("Spawners", "minecraft:spawner", "/warp spawners")));
		// Homes: click for the full homes ring; hover to fan the (cached) homes out in an arc.
		w.add(dynamic("Homes", "minecraft:red_bed", "homes").shownAsArc());
		w.add(leaf("Teleporter", "minecraft:ender_pearl", "/teleporter")
			.withArc(leaf("Back", "minecraft:arrow", "/back")));
		w.add(leaf("Jobs", "minecraft:iron_pickaxe", "/jobs"));
		// Shops: the server shop on a click (Liz's most used), Kilton and the auction house around it.
		w.add(leaf("Shop", "minecraft:emerald", "/shop").withArc(
			leaf("Kilton", "minecraft:skeleton_skull", "/kilton"),
			leaf("Auction house", "minecraft:gold_block", "/ah")));
		w.add(leaf("Sell", "minecraft:gold_ingot", "/sell").withArc(
			leaf("Sell hand", "minecraft:gold_nugget", "/sell hand"),
			leaf("Sell all", "minecraft:gold_block", "/sell all")));
		// Vaults: hover fans PV 1…N out in an arc (N read from the page buttons of any /pv page, else vaultCount),
		// then the party vault and the full vault menu; click for the full ring.
		w.add(dynamic("Vaults", "minecraft:ender_chest", "vaults",
			leaf("Party vault", "minecraft:barrel", "/p vault"),
			leaf("All vaults", "minecraft:chest", "/pv")).shownAsArc());
		// The Commands bar: Heal, Fly, Feed, Craft in its arc; a click sends the one last taken (Michael 2026-12-12).
		w.add(DefaultConfig.commandsBar());
		w.add(isles("Isles", "Isles menu", "/isles"));
		// Party: the party menu on a click, its quests first in the arc (Michael 2026-10-30).
		w.add(leaf("Party", "minecraft:white_banner", "/party").withArc(
			leaf("Party quests", "minecraft:writable_book", "/pquests"),
			leaf("Prestige", "minecraft:nether_star", "/prestige"),
			leaf("Challenges", "minecraft:target", "/challenges")));
		// Rewards: the daily reward (/cow) on a click, crates (virtual keys) beside it.
		w.add(leaf("Daily reward", "minecraft:milk_bucket", "/cow")
			.withArc(leaf("Crates", "minecraft:tripwire_hook", "/crates")));
		w.add(slice("Boss event", "minecraft:wither_skeleton_skull", "boss"));
		// TPA: "Accept <name>" (/tpaccept <name>) while a teleport request is pending; friends to /tpa in its arc.
		w.add(slice("TPA", "minecraft:player_head", "tpa"));
		w.add(ring(DefaultConfig.MORE, "minecraft:chest",
			ring("Shops", "minecraft:emerald",
				leaf("Alchemist", "minecraft:brewing_stand", "/alchemist"),
				leaf("Enchanter", "minecraft:enchanting_table", "/enchanter"),
				leaf("Shop", "minecraft:emerald", "/shop"),
				leaf("Auction house", "minecraft:gold_block", "/ah"),
				leaf("Forge", "minecraft:anvil", "/forge"),
				leaf("Fish shop", "minecraft:cod", "/fish")),
			ring("Warps", "minecraft:oak_sign",
				// Server warps from the ManaCube Survival command list (wiki), first so a double-click lands here.
				ring("Server warps", "minecraft:lodestone",
					leaf("Pond", "minecraft:water_bucket", "/warp pond"),
					leaf("Crates", "minecraft:chest", "/warp crates"),
					leaf("Enchanter", "minecraft:enchanting_table", "/warp enchanter"),
					leaf("Kilton", "minecraft:skeleton_skull", "/warp kilton"),
					leaf("Leaderboard", "minecraft:oak_hanging_sign", "/warp leaderboard"),
					leaf("PvP", "minecraft:iron_sword", "/warp pvp"),
					leaf("1v1", "minecraft:shield", "/warp 1v1")),
				ring("Bosses", "minecraft:wither_skeleton_skull",
					leaf("Boss arena", "minecraft:wither_skeleton_skull", "/warp boss"),
					leaf("Bosses", "minecraft:nether_star", "/bosses"))),
			ring("Party", "minecraft:white_banner",
				leaf("Party menu", "minecraft:white_banner", "/p"),
				leaf("Party home", "minecraft:white_banner", "/p home"),
				leaf("Party warps", "minecraft:lodestone", "/p warps"),
				leaf("Claim", "minecraft:golden_shovel", "/p claim"),
				leaf("Map", "minecraft:map", "/p map"),
				leaf("Party vault", "minecraft:barrel", "/p vault")),
			leaf("Ender chest", "minecraft:ender_chest", "/ec"),
			settingsLeaf()));
		return w;
	}

	public static List<WheelNode> skyblock() {
		List<WheelNode> w = new ArrayList<>();
		w.add(leaf("Island", "minecraft:grass_block", "/is go").withArc(
			leaf("Island menu", "minecraft:grass_block", "/is"),
			leaf("Island vault", "minecraft:chest", "/is vault")));
		w.add(leaf("Island home", "minecraft:oak_door", "/is home").withArc(
			leaf("Island homes", "minecraft:red_bed", "/is homes")));
		w.add(leaf("Spawn", "minecraft:compass", "/spawn").withArc(leaf("Back", "minecraft:arrow", "/back")));
		// "jobs should really be tasks and run /tasks" (Michael 2026-12-12); the tracker still reads the /jobs hub.
		w.add(leaf("Tasks", "minecraft:iron_pickaxe", "/tasks"));
		w.add(leaf("Shop", "minecraft:emerald", "/shop").withArc(
			leaf("Auction house", "minecraft:gold_block", "/ah"),
			leaf("Cubit shop", "minecraft:diamond", "/cubitshop")));
		w.add(DefaultConfig.skyblockSellLeaf());
		// Vaults: hover fans PV 1...N out in an arc, then the full vault menu; click for the full ring.
		w.add(dynamic("Vaults", "minecraft:ender_chest", "vaults",
			leaf("All vaults", "minecraft:chest", "/pv")).shownAsArc());
		w.add(DefaultConfig.commandsBar());
		w.add(isles("Worlds", "Worlds menu", "/worlds"));
		// Team, in Party's slot. Island Team Quests open from the /jobs hub (an "/is quests" command is unverified), so
		// Island quests sends /jobs and clicks that button.
		w.add(leaf("Team", "minecraft:player_head", "/is team").withArc(
			islandQuestsLeaf("Island quests"),
			leaf("Prestige", "minecraft:nether_star", "/prestige"),
			leaf("Prestige shop", "minecraft:amethyst_shard", "/prestigeshop"),
			leaf("Challenges", "minecraft:target", "/challenges"),
			leaf("Challenge shop", "minecraft:emerald", "/challengeshop")));
		// The daily reward is a plain /cow here: the live /cow state the Survival slice shows is Survival's.
		w.add(leaf("Daily reward", "minecraft:milk_bucket", "/cow")
			.withArc(leaf("Crates", "minecraft:tripwire_hook", "/crates")));
		w.add(DefaultConfig.bossSlice()); // Skyblock announces bosses like Survival (capture 2026-11-06)
		w.add(slice("TPA", "minecraft:player_head", "tpa"));
		w.add(ring(DefaultConfig.MORE, "minecraft:chest",
			ring("Island", "minecraft:grass_block",
				leaf("Menu", "minecraft:grass_block", "/is"),
				leaf("Go", "minecraft:grass_block", "/is go"),
				leaf("Home", "minecraft:oak_door", "/is home"),
				leaf("Homes", "minecraft:red_bed", "/is homes"),
				leaf("Vault", "minecraft:chest", "/is vault"),
				leaf("Upgrades", "minecraft:anvil", "/is upgrades"),
				islandQuestsLeaf("Quests"),
				leaf("Team", "minecraft:player_head", "/is team")),
			ring("Worlds", "minecraft:filled_map",
				leaf("Worlds menu", "minecraft:filled_map", "/worlds"),
				leaf("Wolfhaven", "minecraft:bone", "/warp wolfhaven"),
				leaf("Tangleroot", "minecraft:vine", "/warp tangleroot"),
				leaf("Sandara", "minecraft:sand", "/warp sandara"),
				leaf("Icehaven", "minecraft:packed_ice", "/warp icehaven"),
				leaf("Morend", "minecraft:end_stone", "/warp morend"),
				leaf("Burninglands", "minecraft:magma_block", "/warp burninglands")),
			ring("Warps", "minecraft:oak_sign",
				leaf("Spawn", "minecraft:compass", "/spawn"),
				leaf("Boss arena", "minecraft:wither_skeleton_skull", "/warp boss"),
				leaf("Pond", "minecraft:water_bucket", "/warp pond"),
				leaf("Quests", "minecraft:writable_book", "/warp quests"),
				leaf("Enchanter", "minecraft:enchanting_table", "/warp enchanter"),
				leaf("Crates", "minecraft:tripwire_hook", "/warp crates")),
			// Eight entries (a ring's most): Tasks replaced Jobs here, whose hub stays on Team > Island quests.
			ring("Progress", "minecraft:experience_bottle",
				leaf("Tasks", "minecraft:iron_pickaxe", "/tasks"),
				leaf("Task shop", "minecraft:villager_spawn_egg", "/taskshop"),
				leaf("Prestige", "minecraft:nether_star", "/prestige"),
				leaf("Prestige shop", "minecraft:amethyst_shard", "/prestigeshop"),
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
			settingsLeaf()));
		return w;
	}

	/** Skyblock's Island Team Quests as version 19 had it: /jobs, then the hub's "Island Team Quests". */
	static WheelNode islandQuestsLeaf(String label) {
		return leaf(label, "minecraft:writable_book", "/jobs").thenClicking("Island Team Quests");
	}

	/** Version 19's Isles ring (Survival's Isles and Skyblock's Worlds). */
	public static WheelNode isles() {
		return isles("Isles", "Isles menu", "/isles");
	}

	static WheelNode isles(String label, String menuLabel, String menuCommand) {
		return ring(label, "minecraft:filled_map",
			leaf("Wolfhaven", "minecraft:bone", "/warp wolfhaven").withArc(
				leaf("Mana Golem", "minecraft:iron_block", "/warp managolem"),
				leaf("Great Wolf", "minecraft:wolf_armor", "/warp greatwolf")),
			leaf("Tangleroot", "minecraft:vine", "/warp tangleroot").withArc(
				leaf("Outside", "minecraft:jungle_sapling", "/warp tanglerootoutside"),
				leaf("Volcano Golem", "minecraft:magma_cream", "/warp volcanogolem")),
			leaf("Sandara", "minecraft:sand", "/warp sandara").withArc(
				leaf("Sandara Pond", "minecraft:water_bucket", "/warp sandarapond")),
			leaf("Icehaven", "minecraft:packed_ice", "/warp icehaven"),
			leaf("Morend", "minecraft:end_stone", "/warp morend").withArc(
				leaf("Cursed Witch", "minecraft:cauldron", "/warp cursedwitch")),
			leaf("Burninglands", "minecraft:magma_block", "/warp burninglands"),
			leaf(menuLabel, "minecraft:filled_map", menuCommand)).shownAsArc();
	}

	/** The wheel's "Settings" leaf (cubewheel:settings), in More until version 20; also the version 8 migration's. */
	static WheelNode settingsLeaf() {
		return leaf("Settings", "minecraft:comparator", "cubewheel:settings");
	}
}
