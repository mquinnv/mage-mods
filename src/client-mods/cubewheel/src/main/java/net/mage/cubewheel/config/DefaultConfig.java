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
	public static final int CONFIG_VERSION = 23;
	/** The icon of /fly, on the wheel and in the Status panel (a feather until version 23). */
	public static final String FLY_ICON = "minecraft:elytra";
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

	/** Label of the top-level ring that collected everything else until version 20 (the upgrades before it still use it). */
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
	 * Survival's wheel, version 21 (Michael 2026-12-12): thirteen slices, each with the entries that fan out in its
	 * arc, and no More ring (the top ring's centre dot opens the settings). Skyblock's has the same kind of thing in
	 * each slot. Warps are spelt as the server lists them (/warp tab completion, capture 2026-12-12).
	 */
	public static List<WheelNode> wheel() {
		List<WheelNode> w = new ArrayList<>();
		// Player warps: crops and spawners are player Sushi's warps, the ones most people want.
		w.add(leaf("Sushi", "minecraft:wheat", "/warp crops")
			.withArc(leaf("Spawners", "minecraft:spawner", "/warp spawners")));
		// Homes: click for the full homes ring; hover to fan the (cached) homes out in an arc.
		w.add(dynamic("Homes", "minecraft:red_bed", "homes").shownAsArc());
		// The worlds are picks on /teleporter's WORLDS selector (/rtp opens the same menu); see PendingClick.
		w.add(leaf("Teleporter", "minecraft:ender_pearl", "/teleporter").withArc(
			leaf("Back", "minecraft:arrow", "/back"),
			leaf("Spawn", "minecraft:compass", "/spawn"),
			leaf("Overworld", "minecraft:grass_block", "/rtp").thenClicking(worlds("Overworld")),
			leaf("The End", "minecraft:end_stone", "/teleporter").thenClicking(worlds("The End")),
			leaf("Resource World", "minecraft:stone_pickaxe", "/teleporter").thenClicking(worlds("Resource World")),
			leaf("Resource Nether", "minecraft:netherrack", "/teleporter").thenClicking(worlds("Resource World Nether")),
			leaf("Mana Pond", "minecraft:water_bucket", "/warp Pond"),
			leaf("PvP", "minecraft:iron_sword", "/warp PvP"),
			leaf("Tutorial", "minecraft:book", "/warp Tutorial")));
		w.add(leaf("Jobs", "minecraft:iron_pickaxe", "/jobs").withArc(leaf("Tasks", "minecraft:paper", "/tasks")));
		// Shops: the server shop on a click (Liz's most used), the other shops around it.
		w.add(leaf("Shop", "minecraft:emerald", "/shop").withArc(
			leaf("Kilton", "minecraft:skeleton_skull", "/kilton"),
			leaf("Auction house", "minecraft:gold_block", "/ah"),
			leaf("Market", "minecraft:chest", "/warp Market"),
			leaf("Enchanter", "minecraft:enchanting_table", "/enchanter"),
			leaf("Alchemist", "minecraft:brewing_stand", "/alchemist"),
			leaf("Forge", "minecraft:anvil", "/forge"),
			leaf("Fish shop", "minecraft:cod", "/fish"),
			leaf("Star shop", "minecraft:nether_star", "/starshop"),
			leaf("Tinkerer", "minecraft:smithing_table", "/tinkerer")));
		w.add(leaf("Sell", "minecraft:gold_ingot", "/sell").withArc(
			leaf("Sell hand", "minecraft:gold_nugget", "/sell hand"),
			leaf("Sell all", "minecraft:gold_block", "/sell all")));
		// Vaults: hover fans PV 1…N out in an arc (N read from the page buttons of any /pv page, else vaultCount)
		// either side of the party vault, the full vault menu and the SVA vault; click for the full ring. No ender
		// chest: ManaCube folded /ec into /pv (Michael 2026-12-12).
		w.add(dynamic("Vaults", "minecraft:ender_chest", "vaults",
			leaf("Party vault", "minecraft:barrel", "/p vault"),
			leaf("All vaults", "minecraft:chest", "/pv"),
			svaVaultLeaf()).shownAsArc());
		// The Commands bar: Heal, Fly, Feed, Craft in its arc; a click sends the one last taken (Michael 2026-12-12).
		w.add(commandsBar());
		w.add(isles());
		// Party: the party menu on a click; its quests, prestige and challenges, then the party's places.
		w.add(leaf("Party", "minecraft:white_banner", "/party").withArc(
			leaf("Party quests", "minecraft:writable_book", "/pquests"),
			leaf("Prestige", "minecraft:nether_star", "/prestige"),
			prestigeShopLeaf(),
			leaf("Challenges", "minecraft:target", "/challenges"),
			leaf("Challenge shop", "minecraft:emerald", "/challengeshop"),
			leaf("Party home", "minecraft:white_banner", "/p home"),
			leaf("Party warps", "minecraft:lodestone", "/p warps"),
			leaf("Claim", "minecraft:golden_shovel", "/p claim"),
			leaf("Map", "minecraft:map", "/p map")));
		// Rewards: the daily reward (/cow) on a click, crates (virtual keys) beside it.
		w.add(leaf("Daily reward", "minecraft:milk_bucket", "/cow")
			.withArc(leaf("Crates", "minecraft:tripwire_hook", "/crates")));
		// Boss event: the live boss ("Mana Golem · 2m", its warp) or "No boss" (/warp Boss), with the boss warps in
		// its arc (version 21: the Bosses slice moved in here). Survival has no /warp LavaBeast: the Lava Beast is
		// BOSS WARPS' "Lava Beast Lair" on /teleporter.
		w.add(bossSlice().withArc(
			leaf("Cursed Witch", "minecraft:cauldron", "/warp CursedWitch"),
			leaf("Great Wolf", "minecraft:wolf_armor", "/warp GreatWolf"),
			leaf("Mana Golem", "minecraft:iron_block", "/warp ManaGolem"),
			leaf("Volcano Golem", "minecraft:magma_cream", "/warp VolcanoGolem"),
			leaf("Lava Beast", "minecraft:lava_bucket", "/teleporter").thenClicking("BOSS WARPS=Lava Beast Lair"),
			leaf("Kilton Sr", "minecraft:skeleton_skull", "/warp KiltonBoss"),
			leaf("Shadow Sorcerer", "minecraft:wither_rose", "/warp ShadowSorcerer"),
			leaf("Dragon", "minecraft:dragon_egg", "/warp Dragon"),
			leaf("Dungeons", "minecraft:mossy_cobblestone", "/warp Dungeons")));
		// TPA: "Accept <name>" (/tpaccept <name>) while a teleport request is pending; friends to /tpa in its arc.
		w.add(slice("TPA", "minecraft:player_head", "tpa"));
		return w;
	}

	/** A pick on /teleporter's WORLDS selector, as a follow-up click step. */
	private static String worlds(String option) {
		return "WORLDS=" + option;
	}

	/**
	 * ManaCube Skyblock's wheel, version 20: slot for slot where Survival's has the same kind of thing (Michael
	 * 2026-12-12: "buttons in the same order as survival, as much as possible"): Hell, Island, Spawn, Tasks, Shop,
	 * Sell all, Vaults, Commands, Worlds, Daily reward, Boss event, TPA, Bosses (Survival: Sushi, Homes,
	 * Teleporter, Jobs, Shop, Sell, Vaults, Commands, Isles, Party, Daily reward, Boss event, TPA, Bosses).
	 */
	public static List<WheelNode> skyblockWheel() {
		List<WheelNode> w = new ArrayList<>();
		// Island warps on the Hell island ("/is warp Hell" verified by Michael 2026-12-12).
		w.add(leaf("Hell", "minecraft:crimson_nylium", "/is warp Hell").withArc(
			leaf("Hellshop", "minecraft:emerald", "/is warp Hellshop"),
			leaf("Hellcubit", "minecraft:diamond", "/is warp hellcubit"),
			leaf("Sedona", "minecraft:red_sand", "/is warp sedona"),
			leaf("Spider", "minecraft:spider_eye", "/is warp Spider"),
			leaf("MobGrinder", "minecraft:iron_sword", "/is warp MobGrinder"),
			leaf("Spawner", "minecraft:spawner", "/is warp Spawner"),
			leaf("HeadFarm", "minecraft:player_head", "/is warp HeadFarm"),
			leaf("Casino", "minecraft:gold_block", "/is warp Casino")));
		w.add(leaf("Island", "minecraft:grass_block", "/is go").withArc(
			leaf("Island home", "minecraft:oak_door", "/is home"),
			leaf("Island homes", "minecraft:red_bed", "/is homes"),
			islandMenuLeaf(),
			leaf("Upgrades", "minecraft:anvil", "/is upgrades"),
			leaf("Island warps", "minecraft:oak_sign", "/is warps"),
			// The island's own team things live with the island (Michael 2026-12-12: "only one thing on [Team] is
			// team related, that's the island quests. which should probably just be on the island menu").
			islandTeamLeaf(),
			islandQuestsLeaf("Island quests"),
			templatesLeaf()));
		// "/warp Fishing" is the regular Mana Pond; "/warp Pond" goes to Sandara's (Michael 2026-12-12).
		w.add(leaf("Spawn", "minecraft:compass", "/spawn").withArc(
			leaf("Back", "minecraft:arrow", "/back"),
			leaf("Mana Pond", "minecraft:water_bucket", "/warp Fishing"),
			leaf("PvP", "minecraft:iron_sword", "/warp PVP"),
			leaf("Leaderboard", "minecraft:oak_hanging_sign", "/warp Leaderboard"),
			leaf("Tutorial", "minecraft:book", "/warp Tutorial")));
		// "jobs should really be tasks and run /tasks" (Michael 2026-12-12); the tracker still reads the /jobs hub.
		// Prestige and Challenges hang off Tasks, each with its shop one band further (Michael 2026-12-12: "put
		// prestige/challenges back under tasks menu and have their shops off of them again").
		w.add(leaf("Tasks", "minecraft:iron_pickaxe", "/tasks").withArc(prestigeLeaf(), challengesLeaf()));
		// An arc is centred on its slice, so the middle entry is the nearest: Auction house there, Kilton beside it
		// (Michael 2026-12-12: "shop's closest one should be /ah", "and kilton should be close").
		w.add(leaf("Shop", "minecraft:emerald", "/shop").withArc(
			leaf("Cubit shop", "minecraft:diamond", "/cubitshop"),
			leaf("Markets", "minecraft:chest", "/warp Markets"),
			leaf("Kilton", "minecraft:skeleton_skull", "/kilton"),
			leaf("Auction house", "minecraft:gold_block", "/ah"),
			leaf("Enchanter", "minecraft:enchanting_table", "/enchanter"),
			leaf("Forge", "minecraft:anvil", "/forge"),
			leaf("Adamant forge", "minecraft:smithing_table", "/warp AdamantForge")));
		w.add(skyblockSellLeaf());
		// Vaults: a click opens the all-vaults menu (/pv, a live view); hover fans the island vault and the SVA vault
		// out nearest, with PV 1...N either side. No ender chest: ManaCube folded /ec into /pv (Michael 2026-12-12).
		w.add(dynamic("Vaults", "minecraft:ender_chest", "vaults",
			leaf("Island vault", "minecraft:chest", "/is vault"),
			svaVaultLeaf()).shownAsArc());
		w.add(commandsBar());
		w.add(skyblockWorlds());
		// No slice in Party's slot since version 22: Team, Island quests and Templates are on Island, Prestige and
		// Challenges on Tasks.
		// The daily reward is a plain /cow here: the live /cow state the Survival slice shows is Survival's.
		w.add(leaf("Daily reward", "minecraft:milk_bucket", "/cow")
			.withArc(leaf("Crates", "minecraft:tripwire_hook", "/crates")));
		w.add(bossSlice().withArc(
			leaf("Cursed Witch", "minecraft:cauldron", "/warp CursedWitch"),
			leaf("Great Wolf", "minecraft:wolf_armor", "/warp GreatWolf"),
			leaf("Mana Golem", "minecraft:iron_block", "/warp ManaGolem"),
			leaf("Kilton Sr", "minecraft:skeleton_skull", "/warp KiltonBoss"),
			leaf("Shadow Sorcerer", "minecraft:wither_rose", "/warp ShadowSorcerer"),
			leaf("Dragon", "minecraft:dragon_egg", "/warp Dragon"),
			leaf("Lava Beast", "minecraft:lava_bucket", "/warp LavaBeast"))); // Skyblock announces bosses like Survival (capture 2026-11-06)
		w.add(slice("TPA", "minecraft:player_head", "tpa"));
		return w;
	}

	/**
	 * Island templates to visit: a click goes to Classic, and pointing at it fans all five out one band further (an arc
	 * entry's own arc). The warps are Skyblock's "Island-*" ones.
	 */
	public static WheelNode templatesLeaf() {
		return leaf("Templates", "minecraft:structure_block", "/warp Island-Classic").withArc(
			leaf("Classic", "minecraft:grass_block", "/warp Island-Classic"),
			leaf("Aztec", "minecraft:chiseled_sandstone", "/warp Island-Aztec"),
			leaf("Moon", "minecraft:end_stone", "/warp Island-Moon"),
			leaf("Oasis", "minecraft:sand", "/warp Island-Oasis"),
			leaf("OldSchool", "minecraft:cobblestone", "/warp Island-OldSchool"));
	}

	/**
	 * Skyblock's Island Team Quests: /quests (the hub /jobs also opens: Island Team Quests, Task Board, Prestige, Boss
	 * Challenges, Season Challenges, Go Back; capture 2026-12-12), then one click on its "Island Team Quests".
	 */
	public static WheelNode islandQuestsLeaf(String label) {
		return leaf(label, "minecraft:writable_book", "/quests").thenClicking("Island Team Quests");
	}

	/** The island team's menu ({@code /is team}), in Island's arc. */
	public static WheelNode islandTeamLeaf() {
		return leaf("Team", "minecraft:player_head", "/is team");
	}

	/** Prestige, with the prestige shop one band further. */
	public static WheelNode prestigeLeaf() {
		return leaf("Prestige", "minecraft:nether_star", "/prestige").withArc(prestigeShopLeaf());
	}

	/** Challenges, with the challenge shop one band further. */
	public static WheelNode challengesLeaf() {
		return leaf("Challenges", "minecraft:target", "/challenges").withArc(challengeShopLeaf());
	}

	public static WheelNode challengeShopLeaf() {
		return leaf("Challenge shop", "minecraft:emerald", "/challengeshop");
	}

	/** The vault for SVAs ({@code /manavault}, in both gamemodes' command lists). */
	public static WheelNode svaVaultLeaf() {
		return leaf("SVA vault", "minecraft:amethyst_cluster", "/manavault");
	}

	/** The prestige shop (like the challenge shop), beside Prestige on both wheels. */
	public static WheelNode prestigeShopLeaf() {
		return leaf("Prestige shop", "minecraft:amethyst_shard", "/prestigeshop");
	}

	/**
	 * Skyblock's Worlds slice: the Mana worlds with what Skyblock has under each (it has no TanglerootOutside or
	 * VolcanoGolem warps, but a Lava Beast and three dungeons; /warp tab completion, capture 2026-12-12), ending with
	 * the /worlds menu.
	 */
	public static WheelNode skyblockWorlds() {
		return ring("Worlds", "minecraft:filled_map",
			leaf("Wolfhaven", "minecraft:bone", "/warp Wolfhaven").withArc(
				leaf("Mana Golem", "minecraft:iron_block", "/warp ManaGolem"),
				leaf("Great Wolf", "minecraft:wolf_armor", "/warp GreatWolf")),
			leaf("Tangleroot", "minecraft:vine", "/warp Tangleroot").withArc(
				leaf("Volcano rail", "minecraft:rail", "/warp Volcano"),
				leaf("Lava Beast", "minecraft:lava_bucket", "/warp LavaBeast"),
				leaf("Tangle dungeon", "minecraft:mossy_stone_bricks", "/warp TangleDungeon")),
			leaf("Sandara", "minecraft:sand", "/warp Sandara").withArc(
				leaf("Sandara pond", "minecraft:water_bucket", "/warp sandarapond"),
				leaf("Desert dungeon", "minecraft:sandstone", "/warp DesertDungeon")),
			leaf("Icehaven", "minecraft:packed_ice", "/warp Icehaven").withArc(
				leaf("Frozen dungeon", "minecraft:blue_ice", "/warp FrozenDungeon")),
			leaf("Morend", "minecraft:end_stone", "/warp Morend").withArc(
				leaf("Cursed Witch", "minecraft:cauldron", "/warp CursedWitch")),
			leaf("Burninglands", "minecraft:magma_block", "/warp Burninglands"),
			leaf("Worlds menu", "minecraft:filled_map", "/worlds")).shownAsArc();
	}

	/**
	 * Isles: hovering it fans the isle warps out (take one straight away); opening it shows each isle with the known
	 * places under it as that isle's arc (Mana Golem and the Great Wolf under Wolfhaven; outside, the Volcano Golem,
	 * the volcano rail and the dungeon under Tangleroot; the Sandara pond; the Cursed Witch under Morend), plus the
	 * server's /isles menu. Seven entries: under the list threshold, so it opens as a ring.
	 */
	public static WheelNode isles() {
		return ring("Isles", "minecraft:filled_map",
			leaf("Wolfhaven", "minecraft:bone", "/warp Wolfhaven").withArc(
				leaf("Mana Golem", "minecraft:iron_block", "/warp ManaGolem"),
				leaf("Great Wolf", "minecraft:wolf_armor", "/warp GreatWolf")),
			leaf("Tangleroot", "minecraft:vine", "/warp Tangleroot").withArc(
				leaf("Outside", "minecraft:jungle_sapling", "/warp TanglerootOutside"),
				leaf("Volcano Golem", "minecraft:magma_cream", "/warp VolcanoGolem"),
				leaf("Volcano rail", "minecraft:rail", "/warp Volcano"),
				leaf("Tangle dungeon", "minecraft:mossy_stone_bricks", "/warp TangleDungeon")),
			leaf("Sandara", "minecraft:sand", "/warp Sandara").withArc(
				leaf("Sandara Pond", "minecraft:water_bucket", "/warp sandarapond")),
			leaf("Icehaven", "minecraft:packed_ice", "/warp Icehaven"),
			leaf("Morend", "minecraft:end_stone", "/warp Morend").withArc(
				leaf("Cursed Witch", "minecraft:cauldron", "/warp CursedWitch")),
			leaf("Burninglands", "minecraft:magma_block", "/warp Burninglands"),
			leaf("Isles menu", "minecraft:filled_map", "/isles")).shownAsArc();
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
		return List.of(leaf("Fly", FLY_ICON, "/fly"), leaf("Feed", "minecraft:cooked_beef", "/feed"), craftLeaf());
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
