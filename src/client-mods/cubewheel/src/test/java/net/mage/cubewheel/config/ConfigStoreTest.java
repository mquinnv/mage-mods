package net.mage.cubewheel.config;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import net.mage.cubewheel.ClientActions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigStoreTest {
	private static final com.google.gson.Gson GSON = new com.google.gson.Gson();

	@TempDir Path dir;

	/** Checked as version 19 left it (version 20 then rebuilds both wheels). */
	@Test void outerEntriesAreKeptValidatedAndAtMostFourDeep() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"configVersion": 6, "wheel": [
		    {"label":"Sell","command":"sell","outer":{"label":"Hand","command":"/sell hand",
		      "outer":{"label":"All","command":"/sell all","outer":{"label":"Three","command":"/3",
		      "outer":{"label":"Four","command":"/4","outer":{"label":"Too far","command":"/x"}}}}}},
		    {"label":"Bad outer","command":"/a","outer":{"label":"","command":"/b"}}
		  ]}""");
		ConfigStore s = new ConfigStore(f, 19);
		assertNull(s.reload());
		WheelNode sell = s.current().wheel.get(0);
		assertEquals("/sell", sell.command);
		assertEquals("/sell hand", sell.outer.command);
		assertEquals("/sell all", sell.outer.outer.command);
		assertEquals("/4", sell.outer.outer.outer.outer.command);
		assertNull(sell.outer.outer.outer.outer.outer); // five tiers at most
		assertNull(s.current().wheel.get(1).outer);
	}

	/** Checked as version 19 left it (version 20 then rebuilds both wheels). */
	@Test void aVersion5ChainLoadsAsAnArcAndIsWrittenBack() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"configVersion": 5, "wheel": [
		    {"label":"Shop","command":"/shop","outer":{"label":"Kilton","command":"/kilton",
		      "outer":{"label":"Auction house","command":"/ah"}}}
		  ]}""");
		ConfigStore s = new ConfigStore(f, 19);
		assertNull(s.reload());
		WheelNode shop = s.current().wheel.get(0);
		assertNull(shop.outer);
		assertEquals(List.of("/kilton", "/ah"), shop.arc.stream().map(n -> n.command).toList());
		assertTrue(Files.readString(f).replaceAll("\\s", "").contains("\"configVersion\":" + 19));
	}

	@Test void aVersion6FileGainsNewBossRulesAheadOfItsOwn() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"configVersion": 6, "events": {"bossWarps": {"(?i)morend": "/warp morend", "(?i)my spot": "/home boss"}}}""");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		List<String> keys = new ArrayList<>(s.current().events.bossWarps.keySet());
		assertEquals(List.of("(?i)great ?wolf", "(?i)golden knight", "(?i)cursed witch"), keys.subList(0, 3)); // newest first
		assertTrue(keys.indexOf("(?i)cursed witch") < keys.indexOf("(?i)morend"));
		assertEquals("/home boss", s.current().events.bossWarps.get("(?i)my spot"));
	}

	@Test void aVersion8FileGainsTheGoldenKnightRuleAheadOfItsOwn() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"configVersion": 8, "events": {"bossWarps": {"(?i)morend": "/warp morend", "(?i)my spot": "/home boss"}}}""");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		List<String> keys = new ArrayList<>(s.current().events.bossWarps.keySet());
		assertEquals(List.of("(?i)great ?wolf", "(?i)golden knight", "(?i)morend", "(?i)my spot"), keys);
		assertEquals("/warp tanglerootoutside", s.current().events.bossWarps.get("(?i)golden knight"));
		assertTrue(Files.readString(f).replaceAll("\\s", "").contains("\"configVersion\":" + DefaultConfig.CONFIG_VERSION));
	}

	@Test void aCurrentFileWithoutTheGoldenKnightRuleStaysWithoutIt() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{\"configVersion\": " + DefaultConfig.CONFIG_VERSION
				+ ", \"events\": {\"bossWarps\": {\"(?i)morend\": \"/warp morend\"}}}");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals(Map.of("(?i)morend", "/warp morend"), s.current().events.bossWarps);
	}

	/** Checked as version 19 left it (version 20 then rebuilds both wheels). */
	@Test void arcEntriesKeepOnlyPlainCommands() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"configVersion": 5, "wheel": [
		    {"label":"Places","command":"/places","arc":[
		      {"label":"Wolfhaven","command":"warp wolfhaven"},
		      {"label":"Ring","children":[{"label":"x","command":"/x"}]},
		      {"label":"","command":"/blank"}]},
		    {"label":"Empty arc","command":"/a","arc":[{"label":"","command":"/b"}]}
		  ]}""");
		ConfigStore s = new ConfigStore(f, 19);
		assertNull(s.reload());
		WheelNode places = s.current().wheel.get(0);
		assertEquals(1, places.arc.size());
		assertEquals("/warp wolfhaven", places.arc.get(0).command);
		assertNull(s.current().wheel.get(1).arc);
	}

	@Test void missingFileWritesDefaults() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertTrue(Files.exists(f));
		assertEquals(3, s.current().vaultCount);
		assertEquals(13, s.current().wheel.size()); // top level incl. Homes, Shops, Sell, Isles and TPA
	}

	@Test void localCountingDefaultsAndNormalisation() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{\"tracker\": {\"local\": {\"kills\": false, \"worlds\": [\" Sandara \", null, \"\"]}}}");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		CubeWheelConfig.Local l = s.current().tracker.local;
		assertTrue(l.enabled);
		assertFalse(l.kills);
		assertEquals(List.of("Sandara"), l.worlds);
		assertTrue(l.specialWorlds.contains("wolfhaven"));
		Files.writeString(f, "{\"tracker\": {}}");
		assertNull(s.reload());
		assertTrue(s.current().tracker.local.fish);
		assertEquals(6, s.current().tracker.local.worlds.size());
	}

	@Test void roundTripKeepsEdits() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		ConfigStore s = new ConfigStore(f); s.reload();
		s.current().vaultCount = 5; s.save();
		ConfigStore t = new ConfigStore(f);
		assertNull(t.reload());
		assertEquals(5, t.current().vaultCount);
	}

	@Test void badJsonKeepsPreviousAndReportsError() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		ConfigStore s = new ConfigStore(f); s.reload();
		s.current().vaultCount = 4; s.save(); s.reload();
		Files.writeString(f, "{ \"vaultCount\": 2, }}}");
		String err = s.reload();
		assertNotNull(err);
		assertEquals(4, s.current().vaultCount);
	}

	/** Checked as version 19 left it (version 20 then rebuilds both wheels). */
	@Test void clampsNumbersAndDropsInvalidNodes() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"configVersion": 3, "vaultCount": 500, "listThreshold": 1, "wheel": [
		    {"label":"ok","command":"/spawn"},
		    {"label":"both","command":"/x","children":[]},
		    {"label":"none"},
		    {"label":"ring","children":[{"label":"bad"},{"label":"sell","command":"sell"}]}
		  ]}""");
		ConfigStore s = new ConfigStore(f, 19);
		assertNull(s.reload());
		CubeWheelConfig c = s.current();
		assertEquals(54, c.vaultCount);
		assertEquals(3, c.listThreshold);
		assertEquals(List.of("ok", "ring", "Settings", "Craft"), c.wheel.stream().map(n -> n.label).toList());
		assertEquals(1, c.wheel.get(1).children.size());
		assertEquals("/sell", c.wheel.get(1).children.get(0).command); // leading slash added
		assertNotNull(c.serverHosts); assertFalse(c.serverHosts.isEmpty());
		assertNotNull(c.tracker.sources);
	}

	@Test void defaultsContainRequestedEntries() {
		CubeWheelConfig c = DefaultConfig.create();
		List<String> all = new ArrayList<>();
		Deque<WheelNode> q = new ArrayDeque<>(c.wheel);
		while (!q.isEmpty()) { WheelNode n = q.pop(); if (n.command != null) all.add(n.command); if (n.children != null) q.addAll(n.children); if (n.outer != null) q.add(n.outer); if (n.arc != null) q.addAll(n.arc); }
		for (String cmd : List.of("/sell", "/kilton", "/alchemist", "/enchanter", "/warp crops", "/warp spawners", "/warp Wolfhaven", "/warp Tangleroot", "/warp ManaGolem", "/warp TanglerootOutside", "/warp Morend", "/isles", "/teleporter", "/back", "/jobs", "/pquests", "/prestige", "/rtp", "/tasks", "/starshop", "/tinkerer", "/warp Dungeons"))
			assertTrue(all.contains(cmd), cmd);
		assertTrue(WheelUpgrade.walk(c.wheel).stream().anyMatch(n -> "homes".equals(n.dynamic)));
		assertTrue(WheelUpgrade.walk(c.wheel).stream().anyMatch(n -> "vaults".equals(n.dynamic))); // PV 1…N
		assertTrue(all.containsAll(List.of("/p vault", "/pv", "/manavault")));
		assertFalse(all.contains("/ec")); // folded into /pv
	}

	@Test void refreshAndSidebarDefaults() throws Exception {
		CubeWheelConfig c = DefaultConfig.create();
		assertEquals(List.of("/pquests", "/prestige", "/jobs"), c.tracker.refreshCommands);
		assertEquals("(?i)reach [\\d,]+ skill level", c.tracker.sidebarLinks.get("Skills"));
		// A file written before these keys existed gets the defaults.
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{ \"tracker\": { \"hudMaxLines\": 4 } }");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals(List.of("/pquests", "/prestige", "/jobs"), s.current().tracker.refreshCommands);
		assertEquals(java.util.Map.of("Skills", "(?i)reach [\\d,]+ skill level"), s.current().tracker.sidebarLinks);
	}

	@Test void oldHudMaxLinesDefaultsAreUpgradedOnce() throws Exception {
		assertEquals(10, DefaultConfig.create().tracker.hudMaxLines);
		Path f = dir.resolve("cubewheel.json");
		for (int old : new int[] {6, 8}) {
			Files.writeString(f, "{ \"tracker\": { \"hudMaxLines\": " + old + " } }");
			ConfigStore s = new ConfigStore(f);
			assertNull(s.reload());
			assertEquals(10, s.current().tracker.hudMaxLines, "from " + old);
			assertTrue(Files.readString(f).contains("\"hudMaxLines\": 10"), "upgrade written back");
			// Once: a 6 the user writes afterwards is kept.
			Files.writeString(f, Files.readString(f).replace("\"hudMaxLines\": 10", "\"hudMaxLines\": 6"));
			assertNull(s.reload());
			assertEquals(6, s.current().tracker.hudMaxLines);
		}
		// Any other value is the user's choice.
		Files.writeString(f, "{ \"tracker\": { \"hudMaxLines\": 7 } }");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals(7, s.current().tracker.hudMaxLines);
	}

	@Test void survivalSidebarPatternDefaultsAndStaysEditable() throws Exception {
		assertEquals("(?i)survival", DefaultConfig.create().tracker.survivalSidebarPattern);
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{ \"tracker\": { \"hudMaxLines\": 4 } }");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals("(?i)survival", s.current().tracker.survivalSidebarPattern); // older file: default
		Files.writeString(f, "{ \"tracker\": { \"survivalSidebarPattern\": \"\" } }");
		assertNull(s.reload());
		assertEquals("", s.current().tracker.survivalSidebarPattern); // explicit "" switches the gate off
	}

	@Test void oldBroadSkillsLinkIsUpgraded() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{\"tracker\": {\"sidebarLinks\": {\"Skills\": \"(?i)skill level\", \"Mana\": \"(?i)mana\"}}}");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals("(?i)reach [\\d,]+ skill level", s.current().tracker.sidebarLinks.get("Skills"));
		assertEquals("(?i)mana", s.current().tracker.sidebarLinks.get("Mana"));
	}

	@Test void refreshCommandsAreNormalised() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"tracker": {"refreshCommands": [" jobs ", "", null, "/prestige"], "sidebarLinks": {}}}
		""");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals(List.of("/jobs", "/prestige"), s.current().tracker.refreshCommands);
		assertTrue(s.current().tracker.sidebarLinks.isEmpty()); // an explicit empty map switches linking off
	}

	@Test void skyblockRefreshCommandsDefaultWhenAbsentAndAreNormalised() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{\"tracker\": {\"refreshCommands\": [\"/jobs\"]}}");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals(List.of("/jobs", "/prestige", "/is quests", "/challenges"), s.current().tracker.skyblockRefreshCommands);

		Files.writeString(f, "{\"tracker\": {\"skyblockRefreshCommands\": [\" is top \", \"\"]}}");
		assertNull(s.reload());
		assertEquals(List.of("/is top"), s.current().tracker.skyblockRefreshCommands);
	}

	@Test void refreshCommandsForPicksTheGamemodesList() {
		CubeWheelConfig.Tracker t = new CubeWheelConfig.Tracker();
		t.refreshCommands = List.of("/a");
		t.skyblockRefreshCommands = List.of("/b");
		assertEquals(List.of("/b"), t.refreshCommandsFor(net.mage.cubewheel.sidebar.Gamemode.SKYBLOCK));
		assertEquals(List.of("/a"), t.refreshCommandsFor(net.mage.cubewheel.sidebar.Gamemode.SURVIVAL));
	}

	@Test void refreshCommandsAreCapped() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		StringBuilder sb = new StringBuilder("{\"tracker\": {\"refreshCommands\": [");
		for (int i = 0; i < 20; i++) sb.append(i == 0 ? "" : ",").append("\"/c").append(i).append('"');
		Files.writeString(f, sb.append("]}}").toString());
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals(ConfigStore.MAX_REFRESH_COMMANDS, s.current().tracker.refreshCommands.size());
	}

	@Test void lastLoadOkTracksMostRecentReload() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertTrue(s.lastLoadOk());
		Files.writeString(f, "{ \"vaultCount\": 2, }}}");
		assertNotNull(s.reload());
		assertFalse(s.lastLoadOk());
		Files.writeString(f, "{ \"vaultCount\": 2 }");
		assertNull(s.reload());
		assertTrue(s.lastLoadOk());
	}

	@Test void boostersDefaultOnAndPositionNormalised() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{}");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertTrue(s.current().boosters.enabled);
		assertEquals("top_left", s.current().boosters.position.corner);
		Files.writeString(f, "{\"boosters\": {\"enabled\": false, \"position\": {\"corner\": \"Bottom-Right\", \"x\": -5, \"y\": 30}}}");
		assertNull(s.reload());
		assertFalse(s.current().boosters.enabled);
		assertEquals("bottom_right", s.current().boosters.position.corner);
		assertEquals(0, s.current().boosters.position.x);
		assertEquals(30, s.current().boosters.position.y);
		Files.writeString(f, "{\"boosters\": {\"position\": null}}");
		assertNull(s.reload());
		assertEquals(4, s.current().boosters.position.y);
	}

	@Test void eventsDefaultToTheWikiSchedule() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload()); // missing file: defaults written
		CubeWheelConfig.Events e = s.current().events;
		assertTrue(e.enabled);
		assertTrue(e.hudVisible);
		assertEquals(3, e.show);
		assertEquals(5, e.alertMinutes);
		assertEquals("America/New_York", e.timezone);
		assertEquals(List.of("LPS", "KOTH", "Boss", "Golden Knight", "Cursed Witch", "Desert Golem", "Mana Pond"),
				e.schedule.stream().map(d -> d.name).toList());
		for (CubeWheelConfig.EventDef d : e.schedule) net.mage.cubewheel.events.EventSchedule.parse(d.when);
		// The Mana Pond (schedule from the sign at the pond, Michael 2026-10-07) is pinned; nothing else is.
		CubeWheelConfig.EventDef pond = e.schedule.get(6);
		assertEquals("at 03:00, 06:00, 10:00, 15:00, 18:00, 22:00", pond.when);
		assertTrue(pond.enabled);
		assertTrue(pond.pinned);
		assertEquals(List.of("Mana Pond"), e.schedule.stream().filter(d -> d.pinned).map(d -> d.name).toList());
		Files.writeString(f, "{\"events\": {}}");
		assertNull(s.reload());
		assertEquals(7, s.current().events.schedule.size());
		assertTrue(s.warnings().isEmpty());
	}

	@Test void aScheduleEntryWithoutPinnedIsNotPinned() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{\"events\": {\"schedule\": ["
				+ "{\"name\": \"KOTH\", \"when\": \"every 2h from 00:30\"},"
				+ "{\"name\": \"Mana Pond\", \"when\": \"at 03:00\", \"enabled\": true, \"pinned\": true}]}}");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		List<CubeWheelConfig.EventDef> sched = s.current().events.schedule;
		assertEquals(List.of(false, true), sched.stream().map(d -> d.pinned).toList());
		assertTrue(s.warnings().isEmpty());
		// Saved and read back, the pin survives.
		s.save();
		assertTrue(Files.readString(f).contains("\"pinned\": true"), Files.readString(f));
	}

	@Test void badEventEntriesAreDroppedWithWarnings() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{\"events\": {\"show\": 99, \"alertMinutes\": -3, \"timezone\": \"Mars/Base\", \"schedule\": ["
				+ "{\"name\": \" KOTH \", \"when\": \"every 2h from 00:30\"},"
				+ "{\"name\": \"Broken\", \"when\": \"sometimes\"},"
				+ "{\"name\": \"Elsewhere\", \"when\": \"at 10:00\", \"timezone\": \"Nowhere/City\"},"
				+ "{\"when\": \"at 10:00\"},"
				+ "{\"name\": \"UTC thing\", \"when\": \"at 10:00\", \"timezone\": \"UTC\"}]}}");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		CubeWheelConfig.Events e = s.current().events;
		assertEquals(10, e.show);
		assertEquals(0, e.alertMinutes);
		assertEquals("America/New_York", e.timezone);
		assertEquals(List.of("KOTH", "UTC thing"), e.schedule.stream().map(d -> d.name).toList());
		assertEquals(4, s.warnings().size(), s.warnings().toString());
		assertTrue(s.warnings().stream().anyMatch(w -> w.contains("Broken")));
	}

	@Test void cooldownsDefaultOn() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{\"cooldowns\": {\"showUses\": false, \"position\": {\"corner\": \"bottom_left\", \"y\": 60}}}");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertTrue(s.current().cooldowns.enabled);
		assertTrue(s.current().cooldowns.mcmmo);
		assertFalse(s.current().cooldowns.showUses);
		assertEquals("bottom_left", s.current().cooldowns.position.corner);
		assertEquals(4, s.current().cooldowns.position.x);
		assertEquals(60, s.current().cooldowns.position.y);
		Files.writeString(f, "{\"cooldowns\": null}");
		assertNull(s.reload());
		assertTrue(s.current().cooldowns.showUses);
		assertEquals("top_left", s.current().cooldowns.position.corner);
	}

	@Test void skillsPanelDefaultsClampsAndFillsANullSection() throws Exception {
		CubeWheelConfig d = DefaultConfig.create();
		assertTrue(d.skills.enabled);
		assertEquals("recent", d.skills.show);
		assertEquals(10, d.skills.recentMinutes);
		assertEquals(6, d.skills.max);
		assertFalse(d.skills.showChild);
		assertEquals("top_left", d.skills.position.corner);
		assertEquals(4, d.skills.position.x);
		assertEquals(4, d.skills.position.y);
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{\"skills\": {\"show\": \"ALL\", \"recentMinutes\": 500, \"max\": 0}}");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals("recent", s.current().skills.show);
		assertEquals(120, s.current().skills.recentMinutes);
		assertEquals(1, s.current().skills.max);
		Files.writeString(f, "{\"skills\": {\"show\": \"all\", \"recentMinutes\": -3, \"max\": 99}}");
		assertNull(s.reload());
		assertEquals("all", s.current().skills.show);
		assertEquals(1, s.current().skills.recentMinutes);
		assertEquals(17, s.current().skills.max);
		Files.writeString(f, "{\"skills\": null}");
		assertNull(s.reload());
		assertTrue(s.current().skills.enabled);
		assertEquals("recent", s.current().skills.show);
		assertEquals("top_left", s.current().skills.position.corner);
	}

	@Test void worldFilterDefaultsToSortAndIsNormalised() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals("sort", s.current().tracker.worldFilter);
		Files.writeString(f, "{\"tracker\": {\"worldFilter\": \" HIDE \"}}");
		assertNull(s.reload());
		assertEquals("hide", s.current().tracker.worldFilter);
		Files.writeString(f, "{\"tracker\": {\"worldFilter\": \"nonsense\"}}");
		assertNull(s.reload());
		assertEquals("sort", s.current().tracker.worldFilter);
	}

	@Test void jobsPanelDefaultsAndStacksBelowYourTopLeftPanelsOnUpgrade() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertTrue(s.current().tracker.jobsPanel.enabled);
		assertEquals("top_left", s.current().tracker.jobsPanel.position.corner);
		assertEquals(4, s.current().tracker.jobsPanel.position.y);
		// A version 3 file whose left panels sit 80 px down: the new panel takes that offset (it stacks below them).
		Files.writeString(f, "{\"configVersion\": 3, \"events\": {\"position\": {\"corner\": \"top_left\", \"x\": 6, \"y\": 80}},"
				+ " \"boosters\": {\"position\": {\"corner\": \"top_right\", \"x\": 4, \"y\": 200}}}");
		assertNull(s.reload());
		assertEquals(DefaultConfig.CONFIG_VERSION, s.current().configVersion);
		CubeWheelConfig.Position p = s.current().tracker.jobsPanel.position;
		assertEquals("top_left", p.corner);
		assertEquals(6, p.x);
		assertEquals(80, p.y);
		// Once: a later edit survives, and the toggle is kept.
		Files.writeString(f, "{\"configVersion\": " + DefaultConfig.CONFIG_VERSION + ", \"events\": {\"position\": {\"y\": 80}},"
				+ " \"tracker\": {\"jobsPanel\": {\"enabled\": false, \"position\": {\"corner\": \"bottom_left\", \"y\": 10}}}}");
		assertNull(s.reload());
		assertFalse(s.current().tracker.jobsPanel.enabled);
		assertEquals("bottom_left", s.current().tracker.jobsPanel.position.corner);
		assertEquals(10, s.current().tracker.jobsPanel.position.y);
	}

	@Test void trackerPanelDefaultsTopLeftAndTakesTheJobsPanelOffsetOnUpgrade() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals("top_left", s.current().tracker.position.corner);
		assertEquals(4, s.current().tracker.position.y);
		Files.writeString(f, "{\"configVersion\": 4, \"tracker\": {\"jobsPanel\": {\"position\": "
				+ "{\"corner\": \"top_left\", \"x\": 6, \"y\": 80}}}}");
		assertNull(s.reload());
		assertEquals(DefaultConfig.CONFIG_VERSION, s.current().configVersion);
		CubeWheelConfig.Position p = s.current().tracker.position;
		assertEquals("top_left", p.corner);
		assertEquals(6, p.x);
		assertEquals(80, p.y);
		// Once: a later edit survives.
		Files.writeString(f, "{\"configVersion\": " + DefaultConfig.CONFIG_VERSION
				+ ", \"tracker\": {\"position\": {\"corner\": \"bottom_right\", \"y\": 10}}}");
		assertNull(s.reload());
		assertEquals("bottom_right", s.current().tracker.position.corner);
		assertEquals(10, s.current().tracker.position.y);
	}

	@Test void copyOfIsEqualButIndependent() {
		CubeWheelConfig orig = DefaultConfig.create();
		CubeWheelConfig copy = ConfigStore.copyOf(orig);
		assertNotSame(orig, copy);
		com.google.gson.Gson g = new com.google.gson.Gson();
		assertEquals(g.toJson(orig), g.toJson(copy));
		String label = orig.wheel.get(0).label;
		int x = orig.events.position.x;
		copy.wheel.get(0).label = "Changed";
		copy.events.position.x = x + 7;
		assertEquals(label, orig.wheel.get(0).label);
		assertEquals(x, orig.events.position.x);
	}

	@Test void applyNormalizesSwapsSavesAndReturnsWarnings() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		CubeWheelConfig draft = ConfigStore.copyOf(s.current());
		draft.configVersion = 1;
		draft.listThreshold = 99;
		draft.events.bossWarps.put("(unclosed", "/warp x");
		List<String> warnings = s.apply(draft);
		assertEquals(1, warnings.size());
		assertSame(draft, s.current());
		assertEquals(16, s.current().listThreshold);
		assertEquals(DefaultConfig.CONFIG_VERSION, s.current().configVersion);
		assertTrue(s.lastLoadOk());
		ConfigStore again = new ConfigStore(f);
		assertNull(again.reload());
		assertEquals(16, again.current().listThreshold);
		assertEquals(List.of(), s.apply(ConfigStore.copyOf(s.current())));
	}

	@Test void applyOverwritesABrokenFile() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{ not json");
		ConfigStore s = new ConfigStore(f);
		assertNotNull(s.reload());
		assertFalse(s.lastLoadOk());
		CubeWheelConfig draft = DefaultConfig.create();
		draft.vaultCount = 12;
		s.apply(draft);
		assertTrue(s.lastLoadOk());
		ConfigStore again = new ConfigStore(f);
		assertNull(again.reload());
		assertEquals(12, again.current().vaultCount);
	}

	private static long settingsNodes(List<WheelNode> wheel) {
		return WheelUpgrade.walk(wheel).stream().filter(n -> n.command != null && "settings".equals(ClientActions.name(n.command))).count();
	}

	/** Version 15: Craft under Survival's Heal, Sell and Craft after Skyblock's Shop, written back once. */
	/** Checked as version 19 left it (version 20 then rebuilds both wheels). */
	@Test void aVersion14FileGainsCraftAndSkyblockSell() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"configVersion": 14,
		   "wheel": [{"label":"Heal","command":"/heal","arc":[{"label":"Fly","command":"/fly"}]}],
		   "wheelSkyblock": [{"label":"Shop","command":"/shop"},{"label":"Spawn","command":"/spawn"}]}""");
		ConfigStore s = new ConfigStore(f, 19);
		assertNull(s.reload());
		// Version 15 put Craft under Heal; version 19 made that the Commands bar.
		assertTrue(s.current().wheel.get(0).isBar());
		assertEquals(List.of("/heal", "/fly", "/feed", "/craft"), s.current().wheel.get(0).arc.stream().map(n -> n.command).toList());
		// Versions 15-17 grew the Skyblock wheel; version 19 rebuilt it as the default (nothing of its own to keep).
		assertEquals(GSON.toJson(V19Defaults.skyblock()), GSON.toJson(s.current().wheelSkyblock));
		ConfigStore again = new ConfigStore(f, 19);
		assertNull(again.reload());
		assertEquals(GSON.toJson(V19Defaults.skyblock()), GSON.toJson(again.current().wheelSkyblock));
		assertEquals(4, again.current().wheel.get(0).arc.size());
	}

	/** Checked as version 19 left it (version 20 then rebuilds both wheels). */
	@Test void aVersion7FileGainsTheSettingsLeafUnderMoreOnce() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"configVersion": 7, "wheel": [
		    {"label":"Sell","command":"/sell"},
		    {"label":"More","icon":"minecraft:chest","children":[{"label":"Ender chest","command":"/ec"}]}
		  ]}""");
		ConfigStore s = new ConfigStore(f, 19);
		assertNull(s.reload());
		List<WheelNode> more = s.current().wheel.get(1).children;
		assertEquals(List.of("Ender chest", "Settings"), more.stream().map(n -> n.label).toList());
		assertEquals("cubewheel:settings", more.get(1).command);
		assertEquals("minecraft:comparator", more.get(1).icon);
		assertEquals(3, s.current().wheel.size()); // plus version 15's Craft (no Heal slice to put it under)
		assertTrue(Files.readString(f).replaceAll("\\s", "").contains("\"configVersion\":" + 19));
		ConfigStore again = new ConfigStore(f, 19);
		assertNull(again.reload());
		assertEquals(1, settingsNodes(again.current().wheel));
	}

	/** Checked as version 19 left it (version 20 then rebuilds both wheels). */
	@Test void aVersion7FileThatAlreadyHasASettingsNodeIsLeftAlone() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, """
		  {"configVersion": 7, "wheel": [
		    {"label":"Tools","children":[{"label":"Mine","command":"CubeWheel:Settings"}]},
		    {"label":"More","icon":"minecraft:chest","children":[{"label":"Ender chest","command":"/ec"}]}
		  ]}""");
		ConfigStore s = new ConfigStore(f, 19);
		assertNull(s.reload());
		assertEquals(1, settingsNodes(s.current().wheel));
		assertEquals(1, s.current().wheel.get(1).children.size());
	}

	/** Checked as version 19 left it (version 20 then rebuilds both wheels). */
	@Test void aVersion7FileWithoutAMoreRingGetsSettingsAtTheTopLevel() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{\"configVersion\": 7, \"wheel\": [{\"label\":\"Sell\",\"command\":\"/sell\"}]}");
		ConfigStore s = new ConfigStore(f, 19);
		assertNull(s.reload());
		assertEquals(List.of("Sell", "Settings", "Craft"), s.current().wheel.stream().map(n -> n.label).toList());
	}

	/** Checked as version 19 left it (version 20 then rebuilds both wheels). */
	@Test void aFullMoreRingSendsSettingsToTheTopLevel() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		StringBuilder kids = new StringBuilder();
		for (int i = 0; i < 8; i++) kids.append(i > 0 ? "," : "").append("{\"label\":\"c").append(i).append("\",\"command\":\"/c").append(i).append("\"}");
		Files.writeString(f, "{\"configVersion\": 7, \"wheel\": [{\"label\":\"More\",\"children\":[" + kids + "]}]}");
		ConfigStore s = new ConfigStore(f, 19);
		assertNull(s.reload());
		assertEquals(8, s.current().wheel.get(0).children.size());
		assertEquals("Settings", s.current().wheel.get(1).label);
	}

	/** Version 18: the mana mob name toggles. A v17 file has no section and gets both on; a stored choice is kept. */
	@Test void manaNamesDefaultToOnWhenUpgradingFromV17() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, "{\"configVersion\": 17}");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals(23, DefaultConfig.CONFIG_VERSION);
		assertEquals(23, s.current().configVersion);
		assertTrue(s.current().manaNames.jade);
		assertTrue(s.current().manaNames.subtitles);
		Files.writeString(f, "{\"configVersion\": 18, \"manaNames\": {\"jade\": false}}");
		assertNull(s.reload());
		assertFalse(s.current().manaNames.jade);
		assertTrue(s.current().manaNames.subtitles);
	}

	/** Version 23: the default feather on /fly becomes an elytra on both wheels; an icon you chose stays. */
	@Test void flysFeatherBecomesAnElytraUnlessYouChoseTheIcon() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		String fly = "{\"label\":\"Fly\",\"icon\":\"minecraft:feather\",\"command\":\"/fly\"}";
		Files.writeString(f, "{\"configVersion\": 22, \"wheel\": [{\"label\":\"Heal\",\"command\":\"/heal\",\"arc\":[" + fly + "]},"
				+ "{\"label\":\"Mine\",\"icon\":\"minecraft:phantom_membrane\",\"command\":\"/fly\"},"
				+ "{\"label\":\"Light\",\"icon\":\"minecraft:feather\",\"command\":\"/light\"}], \"wheelSkyblock\": [" + fly + "]}");
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		List<WheelNode> w = s.current().wheel;
		assertEquals("minecraft:elytra", w.get(0).arc.get(0).icon);
		assertEquals("minecraft:phantom_membrane", w.get(1).icon);
		assertEquals("minecraft:feather", w.get(2).icon);
		assertEquals("minecraft:elytra", s.current().wheelSkyblock.get(0).icon);
		assertEquals(23, s.current().configVersion);
	}

	private static WheelNode tpa(List<WheelNode> wheel) {
		return wheel.stream().filter(n -> n.isSlice() && "tpa".equals(n.dynamic)).findFirst().orElseThrow();
	}

	/**
	 * Version 19 on Michael's live file (2026-12-12): exactly the version 18 defaults plus a TPA friend. Both wheels come
	 * out as the new defaults, the friend on both TPA slices, and nothing moved to More › Custom.
	 */
	/** Checked as version 19 left it (version 20 then rebuilds both wheels). */
	@Test void michaelsLiveV18FileBecomesTheNewDefaultsWithHisFriendOnBothTpaSlices() throws Exception {
		CubeWheelConfig live = DefaultConfig.create();
		live.configVersion = 18;
		live.wheel = V18Wheels.survival();
		tpa(live.wheel).arc = new ArrayList<>(List.of(WheelNode.leaf("VetaPhoenix79", "minecraft:player_head", "/tpa VetaPhoenix79")));
		live.wheelSkyblock = V18Wheels.skyblock();
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(live));
		ConfigStore s = new ConfigStore(f, 19);
		assertNull(s.reload());

		List<WheelNode> survival = V19Defaults.survival();
		tpa(survival).arc = new ArrayList<>(List.of(WheelNode.leaf("VetaPhoenix79", "minecraft:player_head", "/tpa VetaPhoenix79")));
		List<WheelNode> skyblock = V19Defaults.skyblock();
		tpa(skyblock).arc = new ArrayList<>(List.of(WheelNode.leaf("VetaPhoenix79", "minecraft:player_head", "/tpa VetaPhoenix79")));
		assertEquals(GSON.toJson(survival), GSON.toJson(s.current().wheel));
		assertEquals(GSON.toJson(skyblock), GSON.toJson(s.current().wheelSkyblock));
		assertEquals(19, s.current().configVersion);
		assertTrue(s.warnings().stream().anyMatch(w -> w.contains("Commands bar")), s.warnings().toString());
		assertTrue(s.warnings().stream().anyMatch(w -> w.startsWith("Skyblock wheel: rebuilt")), s.warnings().toString());
		assertFalse(String.join("\n", s.warnings()).contains(WheelUpgrade.CUSTOM), s.warnings().toString());

		// Written back once: a second load changes nothing.
		ConfigStore again = new ConfigStore(f, 19);
		assertNull(again.reload());
		assertEquals(GSON.toJson(survival), GSON.toJson(again.current().wheel));
		assertEquals(GSON.toJson(skyblock), GSON.toJson(again.current().wheelSkyblock));
		assertTrue(again.warnings().isEmpty(), again.warnings().toString());
	}

	/** Version 19: Skyblock entries of your own survive the rebuild under More › Custom, and are reported. */
	/** Checked as version 19 left it (version 20 then rebuilds both wheels). */
	@Test void aV18SkyblockWheelKeepsYourOwnEntriesUnderCustom() throws Exception {
		CubeWheelConfig old = DefaultConfig.create();
		old.configVersion = 18;
		old.wheel = V18Wheels.survival();
		old.wheelSkyblock = V18Wheels.skyblock();
		old.wheelSkyblock.add(0, WheelNode.leaf("Mine", "minecraft:stone", "/warp mine"));
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, GSON.toJson(old));
		ConfigStore s = new ConfigStore(f, 19);
		assertNull(s.reload());
		List<WheelNode> sb = s.current().wheelSkyblock;
		assertEquals("Island", sb.get(0).label);
		WheelNode more = sb.get(sb.size() - 1);
		WheelNode custom = more.children.get(more.children.size() - 1);
		assertEquals(WheelUpgrade.CUSTOM, custom.label);
		assertEquals(List.of("/warp mine"), custom.children.stream().map(n -> n.command).toList());
		assertTrue(s.warnings().stream().anyMatch(w -> w.contains("Mine (/warp mine)")), s.warnings().toString());
	}

	// Version 20 (beta.109): both wheels become the new fourteen-slice layouts.

	private static WheelNode veta() {
		return WheelNode.leaf("VetaPhoenix79", "minecraft:player_head", "/tpa VetaPhoenix79");
	}

	private static CubeWheelConfig v19Live() {
		CubeWheelConfig live = DefaultConfig.create();
		live.configVersion = 19;
		live.wheel = V19Defaults.survival();
		tpa(live.wheel).arc = new ArrayList<>(List.of(veta()));
		live.wheelSkyblock = V19Defaults.skyblock();
		tpa(live.wheelSkyblock).arc = new ArrayList<>(List.of(veta()));
		return live;
	}

	private static List<WheelNode> withFriend(List<WheelNode> wheel) {
		tpa(wheel).arc = new ArrayList<>(List.of(veta()));
		return wheel;
	}

	/** Michael's live file (the version 19 defaults plus his friend) ends exactly at the new defaults plus his friend. */
	@Test void michaelsLiveV19FileBecomesTheV20DefaultsWithHisFriend() throws Exception {
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(v19Live()));
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		String survival = GSON.toJson(withFriend(DefaultConfig.wheel())), skyblock = GSON.toJson(withFriend(DefaultConfig.skyblockWheel()));
		assertEquals(survival, GSON.toJson(s.current().wheel));
		assertEquals(skyblock, GSON.toJson(s.current().wheelSkyblock));
		assertEquals(DefaultConfig.CONFIG_VERSION, s.current().configVersion);
		assertTrue(s.warnings().stream().anyMatch(w -> w.startsWith("wheel: new layout")), s.warnings().toString());
		assertTrue(s.warnings().stream().anyMatch(w -> w.startsWith("Skyblock wheel: new layout")), s.warnings().toString());
		assertFalse(String.join("\n", s.warnings()).contains(WheelUpgrade.CUSTOM), s.warnings().toString());
		assertTrue(s.current().wheel.stream().noneMatch(n -> WheelUpgrade.CUSTOM.equals(n.label)));
		// Written back once: a second load changes nothing.
		ConfigStore again = new ConfigStore(f);
		assertNull(again.reload());
		assertEquals(survival, GSON.toJson(again.current().wheel));
		assertEquals(skyblock, GSON.toJson(again.current().wheelSkyblock));
		assertTrue(again.warnings().isEmpty(), again.warnings().toString());
	}

	/** The same from his version 18 file: every upgrade in turn, to the same place. */
	@Test void michaelsLiveV18FileAlsoEndsAtTheV20Defaults() throws Exception {
		CubeWheelConfig live = DefaultConfig.create();
		live.configVersion = 18;
		live.wheel = V18Wheels.survival();
		tpa(live.wheel).arc = new ArrayList<>(List.of(veta()));
		live.wheelSkyblock = V18Wheels.skyblock();
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, GSON.toJson(live));
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals(GSON.toJson(withFriend(DefaultConfig.wheel())), GSON.toJson(s.current().wheel));
		assertEquals(GSON.toJson(withFriend(DefaultConfig.skyblockWheel())), GSON.toJson(s.current().wheelSkyblock));
	}

	/** Entries of your own (by command and follow-up clicks) go to a top-level Custom ring after the fourteen slices. */
	@Test void yourOwnEntriesGoToATopLevelCustomRing() throws Exception {
		CubeWheelConfig old = v19Live();
		WheelNode more = old.wheel.get(old.wheel.size() - 1);
		more.children.add(WheelNode.ring(WheelUpgrade.CUSTOM, null, WheelNode.leaf("Mine", "minecraft:stone", "/warp mine")));
		old.wheel.get(0).arc.add(WheelNode.leaf("Farm", null, "/home farm"));
		old.wheelSkyblock.get(9).arc.add(WheelNode.leaf("Quests page 2", null, "/quests").thenClicking("Island Team Quests", "Next"));
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, GSON.toJson(old));
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		List<WheelNode> w = s.current().wheel;
		assertEquals(14, w.size());
		WheelNode custom = w.get(13);
		assertEquals(WheelUpgrade.CUSTOM, custom.label);
		assertEquals(List.of("/home farm", "/warp mine"), custom.children.stream().map(n -> n.command).toList());
		List<WheelNode> sb = s.current().wheelSkyblock;
		assertEquals(13, sb.size()); // twelve slices since version 22, then Custom
		assertEquals(List.of("Island Team Quests", "Next"), sb.get(12).children.get(0).thenClick);
		assertTrue(s.warnings().stream().anyMatch(x -> x.contains("Mine (/warp mine)") && x.contains("Farm (/home farm)")), s.warnings().toString());
		// The new defaults themselves are untouched by it.
		List<WheelNode> fourteen = new ArrayList<>(w.subList(0, 13));
		assertEquals(GSON.toJson(withFriend(DefaultConfig.wheel())), GSON.toJson(fourteen));
	}

	/** The Commands bar's arc and pinned homes are yours: they stay where they were, not in Custom. */
	@Test void theCommandsBarsArcAndPinnedHomesStay() throws Exception {
		CubeWheelConfig old = v19Live();
		WheelNode bar = old.wheel.stream().filter(WheelNode::isBar).findFirst().orElseThrow();
		bar.arc.add(WheelNode.leaf("Repair", null, "/fix"));
		WheelNode homes = old.wheel.stream().filter(n -> "homes".equals(n.dynamic)).findFirst().orElseThrow();
		homes.children = new ArrayList<>(List.of(WheelNode.leaf("Base", null, "/home base")));
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, GSON.toJson(old));
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		List<WheelNode> w = s.current().wheel;
		assertEquals(13, w.size());
		assertEquals(List.of("/heal", "/fly", "/feed", "/craft", "/fix"), w.get(7).arc.stream().map(n -> n.command).toList());
		assertEquals(List.of("/home base"), w.get(1).children.stream().map(n -> n.command).toList());
	}

	/** A file from before Skyblock had its own wheel gets the new Skyblock default, with Survival's TPA friends. */
	@Test void aFileWithoutASkyblockWheelGetsTheNewOneWithTheFriends() throws Exception {
		CubeWheelConfig old = v19Live();
		old.configVersion = 13;
		old.wheelSkyblock = null;
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, GSON.toJson(old));
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		assertEquals(GSON.toJson(withFriend(DefaultConfig.skyblockWheel())), GSON.toJson(s.current().wheelSkyblock));
		assertTrue(s.warnings().stream().noneMatch(x -> x.startsWith("Skyblock wheel")), s.warnings().toString());
	}

	// Version 21 (beta.110): the Bosses slice moves into the Boss event slice.

	/** A version 20 wheel: today's default with the boss warps back on a Bosses slice after TPA. */
	static List<WheelNode> v20(List<WheelNode> now) {
		List<WheelNode> w = new ArrayList<>(now);
		WheelNode boss = w.stream().filter(n -> n.isSlice() && "boss".equals(n.dynamic)).findFirst().orElseThrow();
		WheelNode bosses = WheelNode.leaf("Bosses", "minecraft:dragon_head", "/warp Boss").withArc(boss.arc.toArray(new WheelNode[0]));
		boss.arc = null;
		w.add(bosses);
		return w;
	}

	private ConfigStore loadV20(List<WheelNode> survival, List<WheelNode> skyblock) throws Exception {
		CubeWheelConfig c = DefaultConfig.create();
		c.configVersion = 20;
		c.wheel = survival;
		c.wheelSkyblock = skyblock;
		Path f = dir.resolve("cubewheel.json");
		Files.writeString(f, GSON.toJson(c));
		ConfigStore s = new ConfigStore(f);
		assertNull(s.reload());
		return s;
	}

	@Test void aStockV20FileGetsBossesInTheBossEventSlice() throws Exception {
		List<WheelNode> sv = v20(withFriend(DefaultConfig.wheel())), sb = v20(withFriend(DefaultConfig.skyblockWheel()));
		assertEquals(14, sv.size());
		assertEquals("Bosses", sv.get(13).label);
		ConfigStore s = loadV20(sv, sb);
		assertEquals(GSON.toJson(withFriend(DefaultConfig.wheel())), GSON.toJson(s.current().wheel));
		assertEquals(GSON.toJson(withFriend(DefaultConfig.skyblockWheel())), GSON.toJson(s.current().wheelSkyblock));
		assertEquals(13, s.current().wheel.size());
		assertEquals(DefaultConfig.CONFIG_VERSION, s.current().configVersion);
		assertTrue(s.warnings().contains("wheel: Bosses moved into the Boss event slice"), s.warnings().toString());
		assertTrue(s.warnings().contains("Skyblock wheel: Bosses moved into the Boss event slice"), s.warnings().toString());
		ConfigStore again = new ConfigStore(dir.resolve("cubewheel.json"));
		assertNull(again.reload());
		assertTrue(again.warnings().isEmpty(), again.warnings().toString());
	}

	@Test void yourEditsToTheBossesArcComeAlong() throws Exception {
		List<WheelNode> sv = v20(DefaultConfig.wheel());
		WheelNode bosses = sv.get(13);
		bosses.arc.remove(8); // no Dungeons
		bosses.arc.add(0, WheelNode.leaf("Golden Knight", "minecraft:gold_block", "/warp GoldenKnight"));
		ConfigStore s = loadV20(sv, v20(DefaultConfig.skyblockWheel()));
		WheelNode boss = s.current().wheel.get(11);
		assertEquals("boss", boss.dynamic);
		assertEquals(List.of("/warp GoldenKnight", "/warp CursedWitch", "/warp GreatWolf", "/warp ManaGolem", "/warp VolcanoGolem",
				"/teleporter", "/warp KiltonBoss", "/warp ShadowSorcerer", "/warp Dragon"), boss.arc.stream().map(n -> n.command).toList());
		assertEquals(List.of("BOSS WARPS=Lava Beast Lair"), boss.arc.get(5).thenClick);
		assertTrue(s.current().wheel.stream().noneMatch(n -> "Bosses".equals(n.label)));
	}

	@Test void aWheelWithoutEitherSliceIsLeftAlone() throws Exception {
		List<WheelNode> noBossSlice = v20(DefaultConfig.wheel());
		noBossSlice.removeIf(n -> n.isSlice() && "boss".equals(n.dynamic));
		List<WheelNode> noBosses = DefaultConfig.skyblockWheel();
		noBosses.stream().filter(n -> n.isSlice() && "boss".equals(n.dynamic)).findFirst().orElseThrow().arc = null;
		String sv = GSON.toJson(noBossSlice), sb = GSON.toJson(noBosses);
		ConfigStore s = loadV20(noBossSlice, noBosses);
		assertEquals(sv, GSON.toJson(s.current().wheel));
		assertEquals(sb, GSON.toJson(s.current().wheelSkyblock));
		assertTrue(s.warnings().stream().noneMatch(w -> w.contains("Bosses moved")), s.warnings().toString());
	}
}
