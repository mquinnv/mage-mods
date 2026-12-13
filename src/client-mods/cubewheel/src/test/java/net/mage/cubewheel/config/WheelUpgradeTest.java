package net.mage.cubewheel.config;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WheelUpgradeTest {
	@TempDir Path dir;

	private static List<String> labels(List<WheelNode> nodes) {
		return nodes.stream().map(n -> n.label).toList();
	}

	private static WheelNode child(List<WheelNode> nodes, String label) {
		return nodes.stream().filter(n -> label.equals(n.label)).findFirst().orElseThrow(() -> new AssertionError(label));
	}

	@Test void thePartyQuestsSliceBecomesPartyWithQuestsInItsArc() {
		WheelNode quests = WheelNode.leaf("Party quests", "minecraft:writable_book", "/pquests")
				.withArc(WheelNode.leaf("Prestige", "minecraft:nether_star", "/prestige"));
		List<WheelNode> w = new java.util.ArrayList<>(List.of(WheelNode.leaf("Jobs", "minecraft:iron_pickaxe", "/jobs"), quests));
		assertTrue(WheelUpgrade.partySlice(w));
		assertEquals("Party", quests.label);
		assertEquals("/party", quests.command);
		assertEquals(List.of("/pquests", "/prestige"), quests.arc.stream().map(n -> n.command).toList());
		assertFalse(WheelUpgrade.partySlice(w)); // already done
		assertEquals(List.of("Party", "Prestige"), List.of(w.get(1).label, w.get(1).arc.get(1).label));
	}

	/** Version 15: Survival's Craft joins the Heal arc, once. */
	@Test void survivalCraftJoinsTheHealArc() {
		WheelNode heal = WheelNode.leaf("Heal", null, "/heal").withArc(WheelNode.leaf("Fly", null, "/fly"));
		List<WheelNode> w = new java.util.ArrayList<>(List.of(WheelNode.leaf("Shop", null, "/shop"), heal));
		assertEquals(List.of("Craft"), WheelUpgrade.craftAndSell(w, false));
		assertEquals(List.of("/fly", "/craft"), heal.arc.stream().map(n -> n.command).toList());
		assertEquals(List.of("Shop", "Heal"), labels(w)); // Survival gets no Skyblock Sell slice
		assertEquals(List.of(), WheelUpgrade.craftAndSell(w, false)); // once
	}

	/** Version 15: a Survival wheel without a Heal slice gets Craft at the end; one that runs /craft anywhere is left alone. */
	@Test void survivalCraftWithoutHealOrAlreadyThere() {
		List<WheelNode> w = new java.util.ArrayList<>(List.of(WheelNode.leaf("Jobs", null, "/jobs")));
		assertEquals(List.of("Craft"), WheelUpgrade.craftAndSell(w, false));
		assertEquals(List.of("Jobs", "Craft"), labels(w));
		List<WheelNode> mine = new java.util.ArrayList<>(List.of(WheelNode.ring("Tools", null, WheelNode.leaf("Bench", null, "/Craft "))));
		assertEquals(List.of(), WheelUpgrade.craftAndSell(mine, false));
	}

	/** Version 15: Skyblock's Sell and Craft go in as slices just after Shop. */
	@Test void skyblockSellAndCraftGoAfterShop() {
		List<WheelNode> w = new java.util.ArrayList<>(List.of(WheelNode.leaf("Island", null, "/is go"),
				WheelNode.leaf("Shop", null, "/shop"), WheelNode.leaf("Vaults", null, "/pv"), WheelNode.ring(DefaultConfig.MORE, null)));
		assertEquals(List.of("Sell", "Craft"), WheelUpgrade.craftAndSell(w, true));
		assertEquals(List.of("Island", "Shop", "Sell all", "Craft", "Vaults", DefaultConfig.MORE), labels(w));
		assertEquals(List.of(), WheelUpgrade.craftAndSell(w, true)); // once
	}

	/** Version 15: a Skyblock wheel with its own /sell keeps it, and Craft lands after that Sell; no Shop means before More. */
	@Test void skyblockKeepsItsSellAndFallsBackToBeforeMore() {
		List<WheelNode> w = new java.util.ArrayList<>(List.of(WheelNode.leaf("Shop", null, "/shop"),
				WheelNode.leaf("Sell it", null, "/sell"), WheelNode.leaf("Vaults", null, "/pv")));
		assertEquals(List.of("Craft"), WheelUpgrade.craftAndSell(w, true));
		assertEquals(List.of("Shop", "Sell it", "Craft", "Vaults"), labels(w));
		List<WheelNode> noShop = new java.util.ArrayList<>(List.of(WheelNode.leaf("Island", null, "/is go"), WheelNode.ring(DefaultConfig.MORE, null)));
		assertEquals(List.of("Sell", "Craft"), WheelUpgrade.craftAndSell(noShop, true));
		assertEquals(List.of("Island", "Sell all", "Craft", DefaultConfig.MORE), labels(noShop));
		assertEquals(List.of(), WheelUpgrade.craftAndSell(null, true));
	}

	/** The new defaults already carry them, so the migration adds nothing to a fresh wheel. */
	@Test void defaultsAlreadyHaveCraftAndSell() {
		assertEquals(List.of(), WheelUpgrade.craftAndSell(DefaultConfig.wheel(), false));
		List<WheelNode> sb = DefaultConfig.skyblockWheel();
		assertEquals(List.of(), WheelUpgrade.craftAndSell(sb, true));
		int shop = labels(sb).indexOf("Shop");
		assertEquals(List.of("Sell all", "Vaults", "Commands"), labels(sb).subList(shop + 1, shop + 4));
		assertEquals("/sell", sb.get(shop + 1).command);
		assertNull(sb.get(shop + 1).arc); // Skyblock's /sell has no hand/all forms
		assertEquals(List.of("/heal", "/fly", "/feed", "/craft"), sb.get(shop + 3).arc.stream().map(n -> n.command).toList());
		assertFalse(WheelUpgrade.skyblockHeal(sb)); // already has Heal
	}

	/** Version 16: beta.99's top-level Craft slice becomes Heal, with Craft in its arc after Fly and Feed. */
	@Test void skyblockHealTakesTheCraftSlicesPlace() {
		List<WheelNode> w = new java.util.ArrayList<>(List.of(WheelNode.leaf("Shop", null, "/shop"),
				WheelNode.leaf("Sell", null, "/sell"), DefaultConfig.craftLeaf(), WheelNode.leaf("Vaults", null, "/pv")));
		assertTrue(WheelUpgrade.skyblockHeal(w));
		assertEquals(List.of("Shop", "Sell", "Heal", "Vaults"), labels(w));
		assertEquals("/heal", w.get(2).command);
		assertEquals(List.of("/fly", "/feed", "/craft"), w.get(2).arc.stream().map(n -> n.command).toList());
		assertFalse(WheelUpgrade.skyblockHeal(w)); // once
	}

	/** Version 16 with no Craft slice: Heal goes after Sell; commands the wheel runs elsewhere are not repeated. */
	/** Version 17: /is first under the Island slice and a Boss event slice after Heal, once each. */
	@Test void skyblockGainsTheIslandMenuAndBossSlice() {
		WheelNode island = WheelNode.leaf("Island", null, "/is go").withArc(WheelNode.leaf("Island home", null, "/is home"));
		List<WheelNode> w = new java.util.ArrayList<>(List.of(island, WheelNode.leaf("Heal", null, "/heal"),
				WheelNode.leaf("Vaults", null, "/pv"), WheelNode.ring(DefaultConfig.MORE, null)));
		assertEquals(List.of("Island menu", "Boss event"), WheelUpgrade.skyblockBossAndIsland(w));
		assertEquals(List.of("/is", "/is home"), island.arc.stream().map(n -> n.command).toList());
		assertEquals(List.of("Island", "Heal", "Boss event", "Vaults", DefaultConfig.MORE), labels(w));
		assertEquals("boss", w.get(2).dynamic);
		assertTrue(w.get(2).isSlice());
		assertEquals(List.of(), WheelUpgrade.skyblockBossAndIsland(w)); // once
		assertEquals(List.of(), WheelUpgrade.skyblockBossAndIsland(DefaultConfig.skyblockWheel())); // the default has both
		assertEquals(List.of(), WheelUpgrade.skyblockBossAndIsland(null));
	}

	/** Version 17 without an Island slice or Heal: both go just before More. */
	@Test void skyblockIslandMenuAndBossFallBackToBeforeMore() {
		List<WheelNode> w = new java.util.ArrayList<>(List.of(WheelNode.leaf("Spawn", null, "/spawn"), WheelNode.ring(DefaultConfig.MORE, null)));
		assertEquals(List.of("Island menu", "Boss event"), WheelUpgrade.skyblockBossAndIsland(w));
		assertEquals(List.of("Spawn", "Island menu", "Boss event", DefaultConfig.MORE), labels(w));
	}

	@Test void skyblockHealAfterSellWithoutDuplicates() {
		List<WheelNode> w = new java.util.ArrayList<>(List.of(WheelNode.leaf("Shop", null, "/shop"),
				WheelNode.leaf("Sell", null, "/sell"), WheelNode.ring("Mine", null, WheelNode.leaf("Fly!", null, "/fly"))));
		assertTrue(WheelUpgrade.skyblockHeal(w));
		assertEquals(List.of("Shop", "Sell", "Heal", "Mine"), labels(w));
		assertEquals(List.of("/feed", "/craft"), w.get(2).arc.stream().map(n -> n.command).toList());
		assertFalse(WheelUpgrade.skyblockHeal(new java.util.ArrayList<>(List.of(WheelNode.leaf("H", null, "/heal")))));
		assertFalse(WheelUpgrade.skyblockHeal(null));
	}

	@Test void newDefaultTopLevelOrder() {
		List<WheelNode> w = DefaultConfig.wheel();
		assertEquals(List.of("Sushi", "Homes", "Teleporter", "Jobs", "Shop", "Sell", "Vaults", "Commands",
				"Isles", "Party", "Daily reward", "Boss event", "TPA"), labels(w));
		for (WheelNode n : w) assertNull(n.outer, n.label + " still sticks out"); // every second entry is an arc now
		assertEquals(List.of("Back", "Spawn", "Overworld", "The End", "Resource World", "Resource Nether", "Mana Pond", "PvP",
				"Tutorial"), labels(w.get(2).arc));
		assertEquals("/rtp", w.get(2).arc.get(2).command);
		assertEquals(List.of("WORLDS=Overworld"), w.get(2).arc.get(2).thenClick);
		assertEquals(List.of("WORLDS=Resource World Nether"), w.get(2).arc.get(5).thenClick);
		assertEquals("/teleporter", w.get(2).arc.get(5).command);
		assertEquals(List.of("/tasks"), w.get(3).arc.stream().map(n -> n.command).toList());
		assertTrue(w.get(7).isBar());
		assertNull(w.get(7).command);
		assertEquals(List.of("/heal", "/fly", "/feed", "/craft"), w.get(7).arc.stream().map(n -> n.command).toList());
		assertEquals("minecraft:golden_apple", w.get(7).icon);
		assertEquals("/party", w.get(9).command);
		assertEquals(List.of("/pquests", "/prestige", "/prestigeshop", "/challenges", "/challengeshop", "/p home", "/p warps",
				"/p claim", "/p map"), w.get(9).arc.stream().map(n -> n.command).toList());
		assertEquals("vaults", w.get(6).dynamic);
		assertTrue(w.get(6).asArc);
		assertEquals(List.of("Party vault", "All vaults", "SVA vault"), labels(w.get(6).children));
		assertEquals(List.of("PV 1", "PV 2", "PV 3", "PV 4", "Party vault", "All vaults", "SVA vault"),
				labels(net.mage.cubewheel.wheel.WheelResolver.children(w.get(6), 4, List.of())));
		assertEquals("/warp spawners", w.get(0).arc.get(0).command);
		assertEquals(List.of("/sell hand", "/sell all"), w.get(5).arc.stream().map(n -> n.command).toList());
		assertEquals("/warp crops", w.get(0).command);
		assertEquals("homes", w.get(1).dynamic);
		assertTrue(w.get(1).asArc);
		assertEquals("/sell", w.get(5).command);
		assertEquals("/shop", w.get(4).command);
		assertEquals(List.of("/kilton", "/ah", "/warp Market", "/enchanter", "/alchemist", "/forge", "/fish", "/starshop", "/tinkerer"),
				w.get(4).arc.stream().map(n -> n.command).toList());
		assertNull(w.get(8).command); // Isles is a ring since version 10 (its children fan out as the arc)
		assertEquals(List.of("Wolfhaven", "Tangleroot", "Sandara", "Icehaven", "Morend", "Burninglands", "Isles menu"), labels(w.get(8).children));
		assertEquals("/cow", w.get(10).command);
		assertEquals("/crates", w.get(10).arc.get(0).command);
		assertTrue(w.get(11).isSlice());
		assertEquals("boss", w.get(11).dynamic);
		assertEquals("tpa", w.get(12).dynamic);
		WheelNode bosses = w.get(11); // version 21: the boss warps are the Boss event slice's arc
		assertTrue(bosses.isSlice());
		assertNull(bosses.command);
		assertEquals(net.mage.cubewheel.live.BossSlice.ARENA, "/warp Boss"); // what "No boss" sends
		assertEquals(List.of("Cursed Witch", "Great Wolf", "Mana Golem", "Volcano Golem", "Lava Beast", "Kilton Sr",
				"Shadow Sorcerer", "Dragon", "Dungeons"), labels(bosses.arc));
		assertEquals("/teleporter", bosses.arc.get(4).command); // no /warp LavaBeast on Survival
		assertEquals(List.of("BOSS WARPS=Lava Beast Lair"), bosses.arc.get(4).thenClick);
		assertTrue(WheelUpgrade.walk(w).stream().noneMatch(n -> "cubewheel:settings".equals(n.command)));
	}
	@Test void chainsBecomeArcsInOrderKeepingAnyArcAlreadyThere() {
		List<WheelNode> w = new java.util.ArrayList<>();
		w.add(WheelNode.leaf("Sell", null, "/sell")
				.withOuter(WheelNode.leaf("Sell hand", null, "/sell hand").withOuter(WheelNode.leaf("Sell all", null, "/sell all"))));
		w.add(WheelNode.leaf("Isles", null, "/isles").withArc(WheelNode.leaf("Morend", null, "/warp morend"))
				.withOuter(WheelNode.leaf("Mine", null, "/is")));
		w.add(WheelNode.leaf("Fly", null, "/fly"));
		assertTrue(WheelUpgrade.chainsToArcs(w));
		assertEquals(List.of("Sell hand", "Sell all"), labels(w.get(0).arc));
		assertNull(w.get(0).outer);
		assertNull(w.get(0).arc.get(0).outer);
		assertEquals(List.of("Morend", "Mine"), labels(w.get(1).arc));
		assertNull(w.get(2).arc);
		assertFalse(WheelUpgrade.chainsToArcs(w));
	}

	@Test void everyRingBelowTheTopHoldsAtMostEight() {
		for (WheelNode n : WheelUpgrade.walk(DefaultConfig.wheel())) {
			if (n.children != null) assertTrue(n.children.size() <= 8, n.label + ": " + n.children.size());
		}
	}

	@Test void oldDefaultBecomesNewDefaultWithNothingMoved() {
		WheelUpgrade.Result r = WheelUpgrade.upgrade(DefaultConfig.wheelV2());
		assertTrue(r.moved().isEmpty(), r.moved().toString());
		assertEquals(new Gson().toJson(V19Defaults.survival()), new Gson().toJson(r.wheel())); // the step's own target
	}

	@Test void userLeavesAreKeptUnderMoreCustom() {
		List<WheelNode> old = DefaultConfig.wheelV2();
		old.add(WheelNode.leaf("Island", "minecraft:grass_block", "/is"));
		old.get(0).children.add(WheelNode.leaf("My farm", null, "/home farm"));
		old.get(0).children.add(WheelNode.leaf("Spawn again", null, "/SPAWN ")); // known command: dropped
		old.add(WheelNode.ring("Mine", null, WheelNode.leaf("Dup", null, "is"))); // same as /is: once
		WheelUpgrade.Result r = WheelUpgrade.upgrade(old);
		assertEquals(List.of("Island (/is)", "My farm (/home farm)"), r.moved());
		WheelNode custom = child(child(r.wheel(), "More").children, "Custom");
		assertEquals(List.of("Island", "My farm"), labels(custom.children));
		assertEquals("/is", custom.children.get(0).command);
	}

	@Test void manyUserLeavesAreSplitIntoRingsOfEight() {
		List<WheelNode> old = new java.util.ArrayList<>();
		for (int i = 0; i < 11; i++) old.add(WheelNode.leaf("C" + i, null, "/c" + i));
		WheelNode custom = child(child(WheelUpgrade.upgrade(old).wheel(), "More").children, "Custom");
		assertEquals(List.of("Custom 1", "Custom 2"), labels(custom.children));
		assertEquals(8, custom.children.get(0).children.size());
		assertEquals(3, custom.children.get(1).children.size());
	}

	@Test void loadingAVersion2FileUpgradesTheWheelOnceAndReportsIt() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		List<WheelNode> old = DefaultConfig.wheelV2();
		old.add(WheelNode.leaf("Island", null, "/is"));
		Files.writeString(f, new Gson().toJson(Map.of("configVersion", 2, "vaultCount", 5, "wheel", old)));
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals(DefaultConfig.CONFIG_VERSION, s.current().configVersion);
		assertEquals(5, s.current().vaultCount); // other settings kept
		assertEquals("Sushi", s.current().wheel.get(0).label);
		assertTrue(s.warnings().stream().anyMatch(w -> w.contains("Island (/is)")), s.warnings().toString());
		assertTrue(Files.readString(f).contains("\"configVersion\": " + DefaultConfig.CONFIG_VERSION));
		// Once: an edit made afterwards (removing Kilton) survives the next load.
		s.current().wheel.remove(4); // Kilton
		s.save();
		assertNull(s.reload());
		assertEquals("Sell", s.current().wheel.get(4).label);
		assertTrue(s.warnings().isEmpty());
	}

	@Test void bossSliceSurvivesNormalisationButNotWithACommand() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"configVersion": 20, "wheel": [
		    {"label":"Boss","dynamic":"boss","children":[{"label":"x","command":"/x"}]},
		    {"label":"Bad","dynamic":"boss","command":"/warp boss"}
		  ]}""");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals(List.of("Boss"), labels(s.current().wheel));
		assertTrue(s.current().wheel.get(0).isSlice());
		assertNull(s.current().wheel.get(0).children);
	}

	@Test void bossWarpsAndDailyRewardDefaultsAndNormalisation() throws Exception {
		CubeWheelConfig d = DefaultConfig.create();
		assertEquals("/warp boss", d.events.bossWarps.get("(?i)boss arena"));
		assertEquals(12, d.events.bossWarps.size());
		assertEquals(5, d.events.bossMinutes);
		assertTrue(d.dailyReward.enabled);
		assertEquals(24, d.dailyReward.dailyHours);
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"configVersion": 3, "events": {"bossMinutes": 0, "bossWarps": {"(?i)mine": "warp mines", "([": "/x", "(?i)y": ""}},
		   "dailyReward": {"dailyHours": 0, "weeklyDays": 99, "menuTitlePattern": "(["}}""");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		// Only the boss rules new in versions 7, 9 and 12 are added; the world rules this file left out stay out.
		assertEquals(Map.of("(?i)cursed witch", "/warp cursedwitch", "(?i)golden knight", "/warp tanglerootoutside",
				"(?i)great ?wolf", "/warp greatwolf", "(?i)mine", "/warp mines"), s.current().events.bossWarps);
		assertEquals(1, s.current().events.bossMinutes);
		assertEquals(1, s.current().dailyReward.dailyHours);
		assertEquals(60, s.current().dailyReward.weeklyDays);
		assertEquals(DefaultConfig.COW_MENU_TITLE, s.current().dailyReward.menuTitlePattern);
		assertEquals(3, s.warnings().size(), s.warnings().toString());
	}

	/** 2026-10-08: "subwarps on the isles for known things under them. a 3rd ring?" */
	@Test void islesIsARingOfIslesWithThePlacesUnderEachAndFansOutWhenHovered() {
		WheelNode isles = DefaultConfig.wheel().get(8);
		assertEquals("Isles", isles.label);
		assertTrue(isles.isRing());
		assertTrue(isles.asArc);
		assertEquals(List.of("Wolfhaven", "Tangleroot", "Sandara", "Icehaven", "Morend", "Burninglands", "Isles menu"),
				labels(isles.children));
		assertEquals(List.of("Mana Golem", "Great Wolf"), labels(isles.children.get(0).arc));
		assertEquals("/warp ManaGolem", isles.children.get(0).arc.get(0).command);
		assertEquals(List.of("Outside", "Volcano Golem", "Volcano rail", "Tangle dungeon"), labels(isles.children.get(1).arc));
		assertEquals("/warp Tangleroot", isles.children.get(1).command); // singular on the server
		assertEquals(List.of("/warp TanglerootOutside", "/warp VolcanoGolem", "/warp Volcano", "/warp TangleDungeon"),
				isles.children.get(1).arc.stream().map(n -> n.command).toList());
		assertEquals(List.of("Sandara Pond"), labels(isles.children.get(2).arc)); // "we need at least the pond on sandara"
		assertEquals("/warp sandarapond", isles.children.get(2).arc.get(0).command); // not the main /warp Pond
		assertEquals(List.of("Cursed Witch"), labels(isles.children.get(4).arc));
		assertEquals("/isles", isles.children.get(6).command);
	}
	@Test void aVersion10IslesRingGainsTheMissingPlacesKeepingItsOwn() {
		List<WheelNode> w = new java.util.ArrayList<>();
		WheelNode ring = WheelNode.ring("Isles", "minecraft:filled_map",
				WheelNode.leaf("Wolfhaven", null, "/warp wolfhaven").withArc(WheelNode.leaf("Mana Golem", null, "/warp managolem")),
				WheelNode.leaf("Sandara", null, "/Warp Sandara").withArc(WheelNode.leaf("Mine", null, "/warp mysandara")),
				WheelNode.leaf("Icehaven", null, "/warp icehaven"));
		w.add(ring);
		assertTrue(WheelUpgrade.isleArcs(w));
		assertEquals(List.of("Mana Golem", "Great Wolf"), labels(ring.children.get(0).arc)); // the one it had is not doubled
		assertEquals(List.of("Mine", "Sandara Pond"), labels(ring.children.get(1).arc)); // yours first, the default appended
		assertNull(ring.children.get(2).arc); // nothing under Icehaven by default
		assertTrue(!WheelUpgrade.isleArcs(w)); // once
	}

	// "the pond under sandara is taking me to the main /manapond ... the one under sandara should go to sandarapond"
	@Test void aVersion13SandaraPondGoesToTheSandaraPondNotTheMainOne() {
		List<WheelNode> w = new java.util.ArrayList<>();
		WheelNode ring = WheelNode.ring("Isles", "minecraft:filled_map",
				WheelNode.leaf("Sandara", null, "/warp sandara").withArc(
						WheelNode.leaf("Mine", null, "/warp mysandara"),
						WheelNode.leaf("Mana Pond", "minecraft:water_bucket", "/warp pond")));
		w.add(ring);
		WheelNode serverPond = WheelNode.leaf("Pond", null, "/warp pond");
		w.add(WheelNode.ring("Server warps", null, serverPond));
		assertTrue(WheelUpgrade.sandaraPond(w));
		assertEquals(List.of("Mine", "Sandara Pond"), labels(ring.children.get(0).arc)); // in place, order kept
		assertEquals("/warp sandarapond", ring.children.get(0).arc.get(1).command);
		assertEquals("/warp pond", serverPond.command); // the main pond, outside the Isles ring, is untouched
		assertTrue(!WheelUpgrade.sandaraPond(w)); // once
	}

	@Test void aSandaraArcThatAlreadyHasTheSandaraPondDropsTheMainPond() {
		List<WheelNode> w = new java.util.ArrayList<>();
		WheelNode ring = WheelNode.ring("Isles", null,
				WheelNode.leaf("Sandara", null, "/warp sandara").withArc(
						WheelNode.leaf("Mana Pond", null, "/warp pond"),
						WheelNode.leaf("Sandara Pond", null, "/warp sandarapond")));
		w.add(ring);
		assertTrue(WheelUpgrade.sandaraPond(w));
		assertEquals(List.of("Sandara Pond"), labels(ring.children.get(0).arc));
	}

	@Test void theOldIslesSliceBecomesTheRingKeepingAnIsleWarpYouAdded() {
		List<WheelNode> w = new java.util.ArrayList<>();
		w.add(WheelNode.leaf("Isles", "minecraft:filled_map", "/isles").withArc(
				WheelNode.leaf("Wolfhaven", "minecraft:bone", "/warp wolfhaven"),
				WheelNode.leaf("Tangleroots", "minecraft:vine", "/warp tangleroots"),
				WheelNode.leaf("Secret", "minecraft:barrier", "/warp secret")));
		w.add(WheelNode.leaf("Heal", null, "/heal"));
		assertTrue(WheelUpgrade.islesRing(w));
		assertEquals(List.of("Isles", "Heal"), labels(w));
		assertTrue(w.get(0).isRing());
		assertEquals(List.of("Wolfhaven", "Tangleroot", "Sandara", "Icehaven", "Morend", "Burninglands", "Isles menu", "Secret"),
				labels(w.get(0).children));
		assertTrue(!WheelUpgrade.islesRing(w)); // once
	}

	@Test void tanglerootBecomesSingularWhereverItIs() {
		List<WheelNode> w = new java.util.ArrayList<>();
		w.add(WheelNode.ring("Mine", null, WheelNode.leaf("Tangleroots", null, "/warp tangleroots"),
				WheelNode.leaf("TR jungle", null, "/Warp Tangleroots ")));
		assertTrue(WheelUpgrade.tanglerootSingular(w));
		assertEquals("Tangleroot", w.get(0).children.get(0).label);
		assertEquals("/warp tangleroot", w.get(0).children.get(0).command);
		assertEquals("TR jungle", w.get(0).children.get(1).label); // your own label is yours
		assertEquals("/warp tangleroot", w.get(0).children.get(1).command);
		assertTrue(!WheelUpgrade.tanglerootSingular(w));
	}

	@Test void loadingAVersion9FileMakesIslesARingAndTheBossWarpSingular() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"configVersion": 9,
		   "wheel": [{"label":"Isles","icon":"minecraft:filled_map","command":"/isles",
		              "arc":[{"label":"Tangleroots","command":"/warp tangleroots"}]}],
		   "events": {"bossWarps": {"(?i)tangleroot": "/warp tangleroots", "(?i)morend": "/warp morend"}}}""");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals(DefaultConfig.CONFIG_VERSION, s.current().configVersion);
		WheelNode isles = child(s.current().wheel, "Isles");
		assertTrue(isles.isRing());
		assertEquals("Tangleroot", isles.children.get(1).label);
		assertEquals(Map.of("(?i)great ?wolf", "/warp greatwolf", "(?i)tangleroot", "/warp tangleroot", "(?i)morend", "/warp morend"),
				s.current().events.bossWarps); // version 12 adds the Great Wolf's rule too
		assertTrue(s.warnings().stream().anyMatch(w -> w.contains("Isles opens a ring")), s.warnings().toString());
	}

	/** Version 19: the Heal slice becomes the Commands bar; Heal keeps your label, your extra arc entries follow. */
	@Test void healBecomesTheCommandsBar() {
		WheelNode heal = WheelNode.leaf("Patch up", "minecraft:apple", "/heal").withArc(
			WheelNode.leaf("Fly", null, "/fly"), WheelNode.leaf("Repair", null, "/fix"), WheelNode.leaf("Feed", null, "/feed"));
		List<WheelNode> w = new java.util.ArrayList<>(List.of(WheelNode.leaf("Shop", null, "/shop"), heal));
		assertTrue(WheelUpgrade.commandsBar(w));
		WheelNode bar = w.get(1);
		assertTrue(bar.isBar());
		assertEquals(DefaultConfig.COMMANDS, bar.label);
		assertNull(bar.command);
		assertEquals(List.of("/heal", "/fly", "/feed", "/craft", "/fix"), bar.arc.stream().map(n -> n.command).toList());
		assertEquals("Patch up", bar.arc.get(0).label);
		assertEquals("minecraft:apple", bar.arc.get(0).icon);
		assertFalse(WheelUpgrade.commandsBar(w)); // once
		assertFalse(WheelUpgrade.commandsBar(DefaultConfig.wheel()));
		assertFalse(WheelUpgrade.commandsBar(null));
	}

	/** A /heal leaf inside a ring of your own is left alone; only the top-level Heal slice becomes the bar. */
	@Test void onlyTheTopLevelHealBecomesTheBar() {
		List<WheelNode> w = new java.util.ArrayList<>(List.of(WheelNode.ring("Tools", null, WheelNode.leaf("Heal", null, "/heal"))));
		assertFalse(WheelUpgrade.commandsBar(w));
		assertEquals("/heal", w.get(0).children.get(0).command);
	}

	/**
	 * Entries are compared by command and follow-up clicks together: a plain /jobs leaf of yours is not the default
	 * Island quests (/jobs, then "Island Team Quests"), so it is kept under Custom, thenClick and all. Only the old
	 * default "Jobs" leaf itself is retired.
	 */
	@Test void aPlainJobsLeafIsNotTheIslandQuestsLeaf() {
		List<WheelNode> old = V18Wheels.skyblock();
		old.add(WheelNode.leaf("My jobs", null, "/jobs"));
		old.add(WheelNode.leaf("Quests again", null, "/JOBS").thenClicking(" island team  QUESTS ")); // same as default
		old.add(WheelNode.leaf("Leaderboard jobs", null, "/jobs").thenClicking("Top"));
		WheelUpgrade.Result r = WheelUpgrade.upgrade(old, V19Defaults.skyblock(), WheelUpgrade.RETIRED_SKYBLOCK);
		assertEquals(List.of("My jobs (/jobs)", "Leaderboard jobs (/jobs)"), r.moved());
		WheelNode custom = child(child(r.wheel(), "More").children, "Custom");
		assertNull(custom.children.get(0).thenClick);
		assertEquals(List.of("Top"), custom.children.get(1).thenClick);
	}

	/** Version 19, Skyblock: Survival's TPA friends are copied only when Skyblock's TPA has none. */
	@Test void skyblockParityCopiesTpaFriendsOnce() {
		List<WheelNode> survival = DefaultConfig.wheel();
		WheelNode tpa = survival.stream().filter(n -> "tpa".equals(n.dynamic)).findFirst().orElseThrow();
		tpa.arc = new java.util.ArrayList<>(List.of(WheelNode.leaf("Veta", null, "/tpa Veta")));
		WheelUpgrade.Result r = WheelUpgrade.skyblockParity(V18Wheels.skyblock(), survival);
		WheelNode sbTpa = r.wheel().stream().filter(n -> "tpa".equals(n.dynamic)).findFirst().orElseThrow();
		assertEquals(List.of("/tpa Veta"), sbTpa.arc.stream().map(n -> n.command).toList());
		assertNotSame(tpa.arc.get(0), sbTpa.arc.get(0)); // a copy, not shared
		assertEquals(List.of(), r.moved());
		sbTpa.arc = new java.util.ArrayList<>(List.of(WheelNode.leaf("Mine", null, "/tpa Mine")));
		assertFalse(WheelUpgrade.copyTpaFriends(survival, r.wheel()));
		assertEquals("/tpa Mine", sbTpa.arc.get(0).command);
		assertTrue(WheelUpgrade.skyblockParity(null, null).moved().isEmpty());
	}

	/** Skyblock's Worlds is Survival's Isles ring under another name and menu: same worlds, same places under each. */
	@Test void skyblockWorldsMatchSurvivalIsles() {
		WheelNode isles = DefaultConfig.isles(), worlds = DefaultConfig.skyblockWorlds();
		assertEquals("Worlds", worlds.label);
		assertTrue(worlds.asArc);
		// The same worlds in the same order; under each, what that gamemode has (version 20, Michael 2026-12-12).
		assertEquals(List.of("Wolfhaven", "Tangleroot", "Sandara", "Icehaven", "Morend", "Burninglands", "Worlds menu"),
				labels(worlds.children));
		for (int i = 0; i < 6; i++) assertEquals(isles.children.get(i).command, worlds.children.get(i).command);
		assertEquals("/worlds", worlds.children.get(6).command);
		assertEquals(List.of("Volcano rail", "Lava Beast", "Tangle dungeon"), labels(worlds.children.get(1).arc));
		assertEquals(List.of("Sandara pond", "Desert dungeon"), labels(worlds.children.get(2).arc));
		assertEquals(List.of("Frozen dungeon"), labels(worlds.children.get(3).arc));
		assertEquals(labels(isles.children.get(0).arc), labels(worlds.children.get(0).arc));
		assertEquals(labels(isles.children.get(4).arc), labels(worlds.children.get(4).arc));
	}

	/** The Skyblock wheel mirrors Survival's slot order (Michael 2026-12-12). */
	@Test void skyblockTopLevelMirrorsSurvival() {
		List<WheelNode> sb = DefaultConfig.skyblockWheel(), sv = DefaultConfig.wheel();
		assertEquals(List.of("Hell", "Island", "Spawn", "Tasks", "Shop", "Sell all", "Vaults", "Commands",
				"Worlds", "Daily reward", "Boss event", "TPA"), labels(sb));
		assertEquals(13, sv.size());
		assertEquals(12, sb.size());
		// The same kind of thing in each slot; Skyblock has nothing in Party's (slot 9) since version 22.
		for (int i = 0; i < 13; i++) {
			if (i == 9) continue;
			WheelNode a = sv.get(i), b = sb.get(i < 9 ? i : i - 1);
			assertEquals(a.isBar(), b.isBar(), "slot " + i);
			assertEquals(a.isSlice(), b.isSlice(), "slot " + i);
			assertEquals(a.dynamic != null && a.isSlice() ? a.dynamic : null, b.dynamic != null && b.isSlice() ? b.dynamic : null, "slot " + i);
		}
		assertEquals("vaults", sb.get(6).dynamic);
		assertEquals(List.of("/prestige", "/challenges"), sb.get(3).arc.stream().map(n -> n.command).toList());
		assertEquals("/prestigeshop", sb.get(3).arc.get(0).arc.get(0).command);
		assertEquals("/challengeshop", sb.get(3).arc.get(1).arc.get(0).command);
		assertEquals("/ah", sb.get(4).arc.get(sb.get(4).arc.size() / 2).command); // the middle of the fan is nearest
		assertEquals("/kilton", sb.get(4).arc.get(sb.get(4).arc.size() / 2 - 1).command);
		assertEquals(List.of("/is warp Hellshop", "/is warp hellcubit", "/is warp sedona", "/is warp Spider", "/is warp MobGrinder",
				"/is warp Spawner", "/is warp HeadFarm", "/is warp Casino"), sb.get(0).arc.stream().map(n -> n.command).toList());
		assertEquals(List.of("/back", "/warp Fishing", "/warp PVP", "/warp Leaderboard", "/warp Tutorial"),
				sb.get(2).arc.stream().map(n -> n.command).toList());
		assertEquals(List.of("/warp CursedWitch", "/warp GreatWolf", "/warp ManaGolem", "/warp KiltonBoss", "/warp ShadowSorcerer",
				"/warp Dragon", "/warp LavaBeast"), sb.get(10).arc.stream().map(n -> n.command).toList());
		for (WheelNode n : WheelUpgrade.walk(sb)) {
			if (n.children != null) assertTrue(n.children.size() <= 8, n.label + ": " + n.children.size());
		}
	}

	/** thenClick reads as a list, a single string, or not at all, and is written as a list. */
	@Test void thenClickAcceptsAStringOrAList() {
		com.google.gson.Gson gson = new com.google.gson.Gson();
		WheelNode one = gson.fromJson("{\"label\":\"Q\",\"command\":\"/jobs\",\"thenClick\":\"Island Team Quests\"}", WheelNode.class);
		assertEquals(List.of("Island Team Quests"), one.thenClick);
		WheelNode two = gson.fromJson("{\"label\":\"T\",\"command\":\"/teleporter\",\"thenClick\":[\"WORLDS\",\"x\"]}", WheelNode.class);
		assertEquals(List.of("WORLDS", "x"), two.thenClick);
		assertNull(gson.fromJson("{\"label\":\"Q\",\"command\":\"/jobs\"}", WheelNode.class).thenClick);
		assertTrue(gson.toJson(one).contains("\"thenClick\":[\"Island Team Quests\"]"), gson.toJson(one));
		assertFalse(gson.toJson(WheelNode.leaf("A", null, "/a")).contains("thenClick"));
	}

	/** Skyblock's wheel as version 21 had it: Team in slot 9, Tasks with no arc, Auction house first in Shop. */
	static List<WheelNode> v21Skyblock() {
		List<WheelNode> w = DefaultConfig.skyblockWheel();
		WheelNode island = w.get(1);
		int n = island.arc.size();
		List<WheelNode> moved = new java.util.ArrayList<>(island.arc.subList(n - 3, n)); // Team, Island quests, Templates
		island.arc = new java.util.ArrayList<>(island.arc.subList(0, n - 3));
		island.arc.add(3, WheelNode.leaf("Island vault", "minecraft:chest", "/is vault"));
		w.get(6).children = new java.util.ArrayList<>(List.of(WheelNode.leaf("All vaults", "minecraft:chest", "/pv"),
				WheelNode.leaf("Island vault", "minecraft:chest", "/is vault"), WheelNode.leaf("Ender chest", "minecraft:ender_chest", "/ec")));
		WheelNode tasks = w.get(3);
		tasks.arc = null;
		WheelNode shop = w.get(4);
		List<WheelNode> shopArc = new java.util.ArrayList<>(shop.arc);
		WheelNode ah = shopArc.remove(3), kilton = shopArc.remove(2);
		shopArc.add(0, ah);
		shopArc.add(kilton);
		shop.arc = shopArc;
		w.add(9, WheelNode.leaf("Team", "minecraft:player_head", "/is team").withArc(
				moved.get(1),
				WheelNode.leaf("Prestige", "minecraft:nether_star", "/prestige"),
				DefaultConfig.prestigeShopLeaf(),
				WheelNode.leaf("Challenges", "minecraft:target", "/challenges"),
				DefaultConfig.challengeShopLeaf(),
				moved.get(2)));
		return w;
	}

	@Test void aStockV21SkyblockWheelBecomesTheDefault() {
		List<WheelNode> w = v21Skyblock();
		assertEquals("Team", w.get(9).label);
		assertEquals("/ah", w.get(4).arc.get(0).command);
		assertTrue(WheelUpgrade.teamIntoIsland(w));
		assertTrue(WheelUpgrade.shopAuctionInMiddle(w));
		assertTrue(WheelUpgrade.vaultsTidy(w, true));
		Gson gson = new Gson();
		assertEquals(gson.toJson(DefaultConfig.skyblockWheel()), gson.toJson(w));
		assertFalse(WheelUpgrade.teamIntoIsland(w)); // once
		assertFalse(WheelUpgrade.shopAuctionInMiddle(w));
	}

	@Test void yourOwnTeamEntriesFollowToTheirPlaces() {
		List<WheelNode> w = v21Skyblock();
		w.get(9).arc.add(WheelNode.leaf("Is top", null, "/is top"));
		w.get(9).arc.add(WheelNode.leaf("Baltop", null, "/baltop"));
		w.get(9).arc.removeIf(n -> "/prestige".equals(n.command)); // only its shop is left
		assertTrue(WheelUpgrade.teamIntoIsland(w));
		assertEquals(12, w.size());
		WheelNode tasks = w.get(3);
		assertEquals(List.of("/prestige", "/challenges", "/baltop"), tasks.arc.stream().map(n -> n.command).toList());
		assertEquals("/prestigeshop", tasks.arc.get(0).arc.get(0).command);
		assertEquals("/is top", w.get(1).arc.get(w.get(1).arc.size() - 1).command);
	}

	@Test void withoutIslandTheTeamSliceIsLeftAlone() {
		List<WheelNode> w = v21Skyblock();
		w.remove(1);
		String before = new Gson().toJson(w);
		assertFalse(WheelUpgrade.teamIntoIsland(w));
		assertEquals(before, new Gson().toJson(w));
	}

	@Test void vaultsLoseTheEnderChestAndGainTheSvaVault() {
		List<WheelNode> sb = v21Skyblock();
		WheelNode vaults = sb.get(6);
		assertTrue(WheelUpgrade.vaultsTidy(sb, true));
		assertEquals(List.of("/is vault", "/manavault"), vaults.children.stream().map(n -> n.command).toList());
		assertTrue(sb.get(1).arc.stream().noneMatch(n -> "/is vault".equals(n.command)));
		assertFalse(WheelUpgrade.vaultsTidy(sb, true));

		List<WheelNode> sv = DefaultConfig.wheel();
		sv.get(6).children.set(2, WheelNode.leaf("Ender chest", "minecraft:ender_chest", "/ec"));
		assertTrue(WheelUpgrade.vaultsTidy(sv, false));
		Gson gson = new Gson();
		assertEquals(gson.toJson(DefaultConfig.wheel()), gson.toJson(sv));
	}
}
