package net.mage.cubewheel.config;

import static net.mage.cubewheel.config.WheelNode.dynamic;
import static net.mage.cubewheel.config.WheelNode.leaf;
import static net.mage.cubewheel.config.WheelNode.ring;
import static net.mage.cubewheel.config.WheelNode.slice;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DefaultConfig {
	private DefaultConfig() {}

	/** Current config format; see ConfigStore.migrate. */
	public static final int CONFIG_VERSION = 19;
	/** Default HUD lines; files from before version 2 with an old default (6 or 8) are upgraded to it. */
	public static final int HUD_MAX_LINES = 10;
	/** The progress popup's visible time and the bounds ConfigNormalizer clamps it to. */
	public static final double TOAST_SECONDS = 1.5;
	public static final double TOAST_SECONDS_MIN = 0.5;
	public static final double TOAST_SECONDS_MAX = 5.0;

	public static List<String> serverHosts() {
		return new ArrayList<>(List.of("manacube.com", "manacube.net"));
	}

	public static Map<String, String> trackerSources() {
		Map<String, String> m = new LinkedHashMap<>();
		m.put("jobs", "(?i)jobs");
		m.put("pquests", "(?i)quest");
		m.put("prestige", "(?i)prestige");
		m.put("challenges", "(?i)challenge");
		return m;
	}

	public static List<String> refreshCommands() {
		return new ArrayList<>(List.of("/pquests", "/prestige", "/jobs"));
	}

	public static List<String> skyblockRefreshCommands() {
		return new ArrayList<>(List.of("/jobs", "/prestige", "/is quests", "/challenges"));
	}

	/** The pre-2026-09-30 default for "Skills"; it also matched unrelated entries, so loading upgrades it. */
	public static final String OLD_SKILLS_LINK = "(?i)skill level";
	/** Only prestige objectives such as "Rank [✪4] · Reach 2,500 Skill Level". */
	public static final String SKILLS_LINK = "(?i)reach [\\d,]+ skill level";

	/** ManaCube Survival's sidebar title is "SURVIVAL"; the hub and other gamemodes show other titles. */
	public static final String SURVIVAL_SIDEBAR = "(?i)survival";

	/** ManaCube Skyblock's sidebar title says "SKYBLOCK". */
	public static final String SKYBLOCK_SIDEBAR = "(?i)skyblock";

	public static Map<String, String> sidebarLinks() {
		Map<String, String> m = new LinkedHashMap<>();
		m.put("Skills", SKILLS_LINK);
		return m;
	}

	/** ManaCube's Mana worlds; used both as world names and as the "special worlds". */
	public static List<String> manaWorlds() {
		return new ArrayList<>(List.of("wolfhaven", "tangleroots", "sandara", "icehaven", "morend", "burninglands"));
	}

	public static CubeWheelConfig.Local local() {
		CubeWheelConfig.Local l = new CubeWheelConfig.Local();
		l.worlds = manaWorlds();
		l.specialWorlds = manaWorlds();
		return l;
	}

	/**
	 * Commands whose cooldown the Cooldowns panel counts down, with a placeholder length used until the server's
	 * refusals teach the real one. /heal is 10m for Michael's rank (Michael 2026-10-07); other ranks may differ.
	 */
	public static Map<String, String> commandCooldowns() {
		Map<String, String> m = new LinkedHashMap<>();
		m.put("/heal", "10m");
		m.put("/feed", "10m"); // a guess until a refusal teaches it (Michael 2026-10-08)
		return m;
	}

	/** Menus read for /cow reward cooldowns (the real title is unconfirmed; menus opened right after /cow always are). */
	public static final String COW_MENU_TITLE = "(?i)cash ?cow|daily reward";

	/** Label of the top-level ring that collects everything else (and, after an upgrade, your own entries). */
	public static final String MORE = "More";

	/** Boss spawn "Location:" regex -> warp. Locations seen: "Boss Arena", "Wolfhaven Mines", "Sandara Canyon", "Morend". */
	public static Map<String, String> bossWarps() {
		Map<String, String> m = new LinkedHashMap<>();
		// A boss's own warp first (the first match wins; rules are tried against "boss · location").
		// The Cursed Witch (a mini boss "at Morend") has its own warp, per Michael 2026-10-03.
		m.put("(?i)cursed witch", "/warp cursedwitch");
		// The Golden Knight (a mini boss at a Tangleroots location) is best reached from outside, per Michael 2026-10-03.
		m.put("(?i)golden knight", "/warp tanglerootoutside");
		// The Great Wolf has its own warp, per Michael 2026-10-08.
		m.put("(?i)great ?wolf", "/warp greatwolf");
		// Confirmed by Michael 2026-10-02.
		m.put("(?i)wolfhaven mines", "/warp managolem");
		m.put("(?i)tangleroots? volcano", "/warp volcanogolem");
		m.put("(?i)boss arena", "/warp boss");
		m.put("(?i)wolfhaven", "/warp wolfhaven");
		// The world is "Tangleroots"; its warp is singular ("Mini Boss at /warp tangleroot", Michael 2026-10-08).
		m.put("(?i)tangleroot", "/warp tangleroot");
		m.put("(?i)sandara", "/warp sandara");
		m.put("(?i)icehaven", "/warp icehaven");
		m.put("(?i)morend", "/warp morend");
		m.put("(?i)burning ?lands", "/warp burninglands");
		return m;
	}

	/**
	 * Version 3 layout: the most used entries at the top level (the first ones get the first fan positions,
	 * slice 0 at the top), everything else under More. Every ring below the top holds at most 8 entries.
	 */
	public static List<WheelNode> wheel() {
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
		w.add(commandsBar());
		w.add(isles());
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
		w.add(ring(MORE, "minecraft:chest",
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

	/**
	 * ManaCube Skyblock's wheel, slot for slot where Survival's has the same thing (Michael 2026-12-12: "buttons in the
	 * same order as survival, as much as possible. it is disorienting switching back and forth"): Island, Island home,
	 * Spawn, Tasks, Shop, Sell all, Vaults, Commands, Worlds, Team, Daily reward, Boss event, TPA, More (Survival: Sushi,
	 * Homes, Teleporter, Jobs, Shop, Sell, Vaults, Commands, Isles, Party, Daily reward, Boss event, TPA, More).
	 */
	public static List<WheelNode> skyblockWheel() {
		List<WheelNode> w = new ArrayList<>();
		w.add(leaf("Island", "minecraft:grass_block", "/is go").withArc(
			islandMenuLeaf(),
			leaf("Island vault", "minecraft:chest", "/is vault")));
		w.add(leaf("Island home", "minecraft:oak_door", "/is home").withArc(
			leaf("Island homes", "minecraft:red_bed", "/is homes")));
		w.add(leaf("Spawn", "minecraft:compass", "/spawn").withArc(leaf("Back", "minecraft:arrow", "/back")));
		// "jobs should really be tasks and run /tasks" (Michael 2026-12-12); the tracker still reads the /jobs hub.
		w.add(leaf("Tasks", "minecraft:iron_pickaxe", "/tasks"));
		w.add(leaf("Shop", "minecraft:emerald", "/shop").withArc(
			leaf("Auction house", "minecraft:gold_block", "/ah"),
			leaf("Cubit shop", "minecraft:diamond", "/cubitshop")));
		w.add(skyblockSellLeaf());
		// Vaults: hover fans PV 1...N out in an arc, then the full vault menu; click for the full ring.
		w.add(dynamic("Vaults", "minecraft:ender_chest", "vaults",
			leaf("All vaults", "minecraft:chest", "/pv")).shownAsArc());
		w.add(commandsBar());
		w.add(skyblockWorlds());
		// Team, in Party's slot. Island Team Quests open from the /jobs hub (an "/is quests" command is unverified), so
		// Island quests sends /jobs and clicks that button.
		w.add(leaf("Team", "minecraft:player_head", "/is team").withArc(
			islandQuestsLeaf("Island quests"),
			leaf("Prestige", "minecraft:nether_star", "/prestige"),
			prestigeShopLeaf(),
			leaf("Challenges", "minecraft:target", "/challenges"),
			leaf("Challenge shop", "minecraft:emerald", "/challengeshop")));
		// The daily reward is a plain /cow here: the live /cow state the Survival slice shows is Survival's.
		w.add(leaf("Daily reward", "minecraft:milk_bucket", "/cow")
			.withArc(leaf("Crates", "minecraft:tripwire_hook", "/crates")));
		w.add(bossSlice()); // Skyblock announces bosses like Survival (capture 2026-11-06)
		w.add(slice("TPA", "minecraft:player_head", "tpa"));
		w.add(ring(MORE, "minecraft:chest",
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
				prestigeShopLeaf(),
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

	/**
	 * Skyblock's Island Team Quests: /jobs, then one click on the hub's "Island Team Quests" button (the hub's items in
	 * the 2026-11-06 capture: Island Team Quests, Task Board, Prestige, Boss Challenges, Season Challenges, Go Back).
	 */
	public static WheelNode islandQuestsLeaf(String label) {
		return leaf(label, "minecraft:writable_book", "/jobs").thenClicking("Island Team Quests");
	}

	/** Skyblock's prestige shop (like the challenge shop), beside Prestige. */
	public static WheelNode prestigeShopLeaf() {
		return leaf("Prestige shop", "minecraft:amethyst_shard", "/prestigeshop");
	}

	/**
	 * Skyblock's Worlds slice: the same Mana worlds and places under them as Survival's Isles (the warps are the same
	 * on both), ending with the /worlds menu.
	 */
	public static WheelNode skyblockWorlds() {
		return isles("Worlds", "Worlds menu", "/worlds");
	}

	/**
	 * Isles: hovering it fans the isle warps out (take one straight away); opening it shows each isle with the known
	 * places under it as that isle's arc (Mana Golem under Wolfhaven, outside and the Volcano Golem under Tangleroot,
	 * the Cursed Witch under Morend), plus the server's /isles menu (Michael 2026-10-08: "subwarps on the isles for
	 * known things under them"). Seven entries: under the list threshold, so it opens as a ring.
	 */
	public static WheelNode isles() {
		return isles("Isles", "Isles menu", "/isles");
	}

	/** The Isles ring under {@code label}, its last entry {@code menuLabel} sending {@code menuCommand}. */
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

	/** A portable crafting table (/craft), on both wheels; also added by the version 15 migration. */
	public static WheelNode craftLeaf() {
		return leaf("Craft", "minecraft:crafting_table", "/craft");
	}

	/** Label of the command bar on both wheels. */
	public static final String COMMANDS = "Commands";

	/**
	 * The Commands bar on both wheels: Heal, Fly, Feed, Craft in its arc; a click sends the one last taken, Heal until
	 * then (Michael 2026-12-12: "the heal/feed/craft/fly thing should be more obviously a command bar").
	 */
	public static WheelNode commandsBar() {
		return WheelNode.bar(COMMANDS, "minecraft:golden_apple", commandsArc().toArray(WheelNode[]::new));
	}

	/** The Commands bar's arc: Heal, Fly, Feed, Craft. */
	public static List<WheelNode> commandsArc() {
		List<WheelNode> l = new ArrayList<>();
		l.add(leaf("Heal", "minecraft:golden_apple", "/heal"));
		l.addAll(healArc());
		return l;
	}

	/** The version 16-18 Heal slice: Heal on the click, Fly, Feed and Craft in its arc (kept for the upgrades). */
	public static WheelNode healSlice() {
		return leaf("Heal", "minecraft:golden_apple", "/heal").withArc(healArc().toArray(WheelNode[]::new));
	}

	/** The Heal slice's arc: Fly, Feed, Craft. */
	public static List<WheelNode> healArc() {
		return List.of(leaf("Fly", "minecraft:feather", "/fly"), leaf("Feed", "minecraft:cooked_beef", "/feed"), craftLeaf());
	}

	/** The island menu (/is), first in the Island slice's arc on Skyblock. */
	public static WheelNode islandMenuLeaf() {
		return leaf("Island menu", "minecraft:grass_block", "/is");
	}

	/** The live Boss event slice: the boss last announced, click to warp to it. */
	public static WheelNode bossSlice() {
		return slice("Boss event", "minecraft:wither_skeleton_skull", "boss");
	}

	/** Skyblock's Sell slice: /sell there sells everything at once (no /sell hand or /sell all), hence "Sell all". */
	public static WheelNode skyblockSellLeaf() {
		return leaf("Sell all", "minecraft:gold_ingot", "/sell");
	}

	/** The wheel's "Settings" leaf (opens CubeWheel's settings screen); shared by the default wheel and the version 8 migration. */
	static WheelNode settingsLeaf() {
		return leaf("Settings", "minecraft:comparator", "cubewheel:settings");
	}

	/** The version 1-2 default wheel, kept so tests can check the upgrade from it. */
	static List<WheelNode> wheelV2() {
		List<WheelNode> w = new ArrayList<>();
		w.add(ring("Travel", "minecraft:compass",
			leaf("Spawn", "minecraft:red_bed", "/spawn"),
			leaf("Random TP menu", "minecraft:grass_block", "/rtp"),
			leaf("Teleporter", "minecraft:ender_pearl", "/teleporter"),
			leaf("Warps menu", "minecraft:oak_sign", "/warp"),
			leaf("Party home", "minecraft:white_banner", "/p home"),
			leaf("Back", "minecraft:arrow", "/back")));
		w.add(leaf("Fly", "minecraft:feather", "/fly"));
		w.add(dynamic("Homes", "minecraft:red_bed", "homes"));
		w.add(dynamic("Vaults", "minecraft:ender_chest", "vaults",
			leaf("Ender chest", "minecraft:ender_chest", "/ec"),
			leaf("Party vault", "minecraft:barrel", "/p vault")));
		w.add(ring("Shops", "minecraft:emerald",
			leaf("Sell", "minecraft:gold_ingot", "/sell"),
			leaf("Kilton", "minecraft:skeleton_skull", "/kilton"),
			leaf("Alchemist", "minecraft:brewing_stand", "/alchemist"),
			leaf("Enchanter", "minecraft:enchanting_table", "/enchanter"),
			leaf("Shop", "minecraft:emerald", "/shop"),
			leaf("Auction house", "minecraft:gold_block", "/ah"),
			leaf("Forge", "minecraft:anvil", "/forge"),
			leaf("Fish shop", "minecraft:cod", "/fish")));
		w.add(ring("Sell", "minecraft:gold_ingot",
			leaf("Sell menu", "minecraft:gold_ingot", "/sell"),
			leaf("Sell hand", "minecraft:gold_nugget", "/sell hand"),
			leaf("Sell all", "minecraft:gold_block", "/sell all")));
		w.add(ring("Warps", "minecraft:oak_sign",
			// Server warps from the ManaCube Survival command list (wiki), first so a double-click lands here.
			ring("Server warps", "minecraft:lodestone",
				leaf("Pond", "minecraft:water_bucket", "/warp pond"),
				leaf("Crates", "minecraft:chest", "/warp crates"),
				leaf("Enchanter", "minecraft:enchanting_table", "/warp enchanter"),
				leaf("Kilton", "minecraft:skeleton_skull", "/warp kilton"),
				leaf("Leaderboard", "minecraft:oak_hanging_sign", "/warp leaderboard"),
				leaf("PvP", "minecraft:iron_sword", "/warp pvp"),
				leaf("1v1", "minecraft:shield", "/warp 1v1")),
			// Player warps: crops and spawners are player Sushi's warps, the ones most people want.
			ring("Player warps", "minecraft:player_head",
				leaf("Crops (Sushi)", "minecraft:wheat", "/warp crops"),
				leaf("Spawners (Sushi)", "minecraft:spawner", "/warp spawners"))));
		w.add(ring("Isles & Bosses", "minecraft:filled_map",
			leaf("Isles menu", "minecraft:map", "/isles"),
			leaf("Wolfhaven", "minecraft:bone", "/warp wolfhaven"),
			leaf("Tangleroots", "minecraft:vine", "/warp tangleroots"),
			leaf("Sandara", "minecraft:sand", "/warp sandara"),
			leaf("Icehaven", "minecraft:packed_ice", "/warp icehaven"),
			leaf("Morend", "minecraft:end_stone", "/warp morend"),
			leaf("Burninglands", "minecraft:magma_block", "/warp burninglands"),
			leaf("Boss arena", "minecraft:wither_skeleton_skull", "/warp boss"),
			leaf("Bosses", "minecraft:nether_star", "/bosses")));
		w.add(ring("Progress", "minecraft:experience_bottle",
			leaf("Jobs", "minecraft:iron_pickaxe", "/jobs"),
			leaf("Party quests", "minecraft:writable_book", "/pquests"),
			leaf("Prestige", "minecraft:nether_star", "/prestige"),
			leaf("Challenges", "minecraft:target", "/challenges"),
			leaf("Daily reward", "minecraft:milk_bucket", "/cow")));
		w.add(ring("Party", "minecraft:white_banner",
			leaf("Party menu", "minecraft:white_banner", "/p"),
			leaf("Party warps", "minecraft:lodestone", "/p warps"),
			leaf("Claim", "minecraft:golden_shovel", "/p claim"),
			leaf("Map", "minecraft:map", "/p map")));
		return w;
	}

	/** HUD panels default to the top-left corner, which vanilla leaves empty (the tracker HUD is top right). */
	public static CubeWheelConfig.Position boostersPosition() {
		return new CubeWheelConfig.Position("top_left", 4, 4);
	}

	public static CubeWheelConfig.Position cooldownsPosition() {
		return new CubeWheelConfig.Position("top_left", 4, 4);
	}

	public static CubeWheelConfig.Position eventsPosition() {
		return new CubeWheelConfig.Position("top_left", 4, 4);
	}

	/** The Status panel: top left, first, so Jobs and Tracker stack under it. */
	/**
	 * Centred above the hotbar, where schrumboHUD's grid sat: 76 clears the hotbar (22), the XP bar, two rows of hearts,
	 * the armour row and the action bar the server writes to (72 px up at most); 62 sat on the action bar (Michael
	 * 2026-10-29). Bottom right is where minimaps go (Michael's is there, 2026-10-03).
	 */
	public static CubeWheelConfig.Position charmsPosition() {
		return new CubeWheelConfig.Position("bottom_center", 0, 76);
	}

	/** The pre-2026-10-29 Charms offset; a bottom-centre panel still at it is upgraded to {@link #charmsPosition}. */
	public static final int OLD_CHARMS_Y = 62;

	/** Top left, under Jobs (it registers after it): "bottom left" meant below the other panels, not the chat corner (Michael 2026-10-08). */
	public static CubeWheelConfig.Position focusPosition() {
		return new CubeWheelConfig.Position("top_left", 4, 4);
	}

	/** Top left like the other panels; it registers after them, so in the same corner it stacks below. */
	public static CubeWheelConfig.Position skillsPosition() {
		return new CubeWheelConfig.Position("top_left", 4, 4);
	}

	public static CubeWheelConfig.Position statusPosition() {
		return new CubeWheelConfig.Position("top_left", 4, 4);
	}

	/** Registered after the other panels, so in the same corner it stacks below them. */
	public static CubeWheelConfig.Position jobsPanelPosition() {
		return new CubeWheelConfig.Position("top_left", 4, 4);
	}

	/** Registered after the Jobs panel, so in the same corner it stacks under it. */
	public static CubeWheelConfig.Position trackerPosition() {
		return new CubeWheelConfig.Position("top_left", 4, 4);
	}

	/**
	 * ManaCube's wiki (Survival > Survival Events) gives its times in "EST"; captures show they follow New York
	 * wall-clock time (KOTH began 12:30 EDT and LPS was announced for 13:00 EDT on 2026-09-30).
	 */
	public static final String EVENTS_TIMEZONE = "America/New_York";

	/**
	 * Only what the wiki page states. KOTH: the page says "every two hours" but lists 12:30, 2:30, 4:30, 6:30,
	 * 10:30 AM/PM (no 8:30), so the listed times are used. Boss: 1:30 ... 9:30 AM/PM as listed (no 11:30). Magic
	 * Pond, Morender Dragon and Shadow Sorcerer have no times on the page.
	 */
	public static List<CubeWheelConfig.EventDef> events() {
		List<CubeWheelConfig.EventDef> l = new ArrayList<>();
		// LPS starts two minutes before the hour ("starting in 5s" at 12:58:01, 16:58:02 in captures).
		l.add(new CubeWheelConfig.EventDef("LPS", "at 07:58, 12:58, 16:58"));
		l.add(new CubeWheelConfig.EventDef("KOTH", "at 00:30, 02:30, 04:30, 06:30, 10:30, 12:30, 14:30, 16:30, 18:30, 22:30"));
		// Boss Arena: every two hours from 01:30 (the wiki skips 11:30, but a boss spawned at 11:31 on 2026-10-01).
		l.add(new CubeWheelConfig.EventDef("Boss", "every 2h from 01:30"));
		l.add(new CubeWheelConfig.EventDef("Golden Knight", "every 3h from 00:15"));
		l.add(new CubeWheelConfig.EventDef("Cursed Witch", "every 3h from 01:15"));
		l.add(new CubeWheelConfig.EventDef("Desert Golem", "every 3h from 02:15"));
		// The Mana Pond (times from the sign at the pond, Michael 2026-10-07): pinned, so the panel always lists its
		// next start, and shown live ("NOW 120/256") from its boss bar while it runs (~5m20s).
		CubeWheelConfig.EventDef pond = new CubeWheelConfig.EventDef("Mana Pond", "at 03:00, 06:00, 10:00, 15:00, 18:00, 22:00");
		pond.pinned = true;
		l.add(pond);
		return l;
	}

	public static CubeWheelConfig create() {
		CubeWheelConfig c = new CubeWheelConfig();
		c.configVersion = CONFIG_VERSION;
		c.serverHosts = serverHosts();
		c.tracker.sources = trackerSources();
		c.tracker.refreshCommands = refreshCommands();
		c.tracker.skyblockRefreshCommands = skyblockRefreshCommands();
		c.tracker.sidebarLinks = sidebarLinks();
		c.tracker.local = local();
		c.events.schedule = events();
		c.events.bossWarps = bossWarps();
		c.cooldowns.commands = commandCooldowns();
		c.wheel = wheel();
		c.wheelSkyblock = skyblockWheel();
		return c;
	}
}
