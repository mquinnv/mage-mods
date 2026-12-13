package net.mage.cubewheel.config;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.mage.cubewheel.sidebar.Gamemode;
import org.junit.jupiter.api.Test;

class SkyblockWheelTest {
	private static final Gson GSON = new Gson();

	private static List<String> commands(List<WheelNode> wheel) {
		return WheelUpgrade.walk(wheel).stream().map(n -> n.command).filter(c -> c != null).toList();
	}

	@Test void theSkyblockWheelHoldsTheIslandWorldsAndProgressCommands() {
		List<String> cmds = commands(DefaultConfig.skyblockWheel());
		for (String c : List.of("/is warp Hell", "/is warp Casino", "/is go", "/is home", "/is homes", "/is", "/is vault",
				"/is upgrades", "/is warps", "/is team",
				"/worlds", "/warp Wolfhaven", "/warp Tangleroot", "/warp Sandara", "/warp Morend", "/warp Icehaven",
				"/warp Burninglands", "/warp ManaGolem", "/warp GreatWolf", "/warp Volcano", "/warp LavaBeast",
				"/warp TangleDungeon", "/warp sandarapond", "/warp DesertDungeon", "/warp FrozenDungeon", "/warp CursedWitch",
				"/spawn", "/back", "/warp Fishing", "/warp PVP", "/warp Leaderboard", "/warp Tutorial",
				"/warp KiltonBoss", "/warp ShadowSorcerer", "/warp Dragon", "/warp Island-Classic", "/warp Island-OldSchool",
				"/tasks", "/quests", "/prestige", "/prestigeshop", "/challenges", "/challengeshop",
				"/cow", "/crates", "/heal", "/fly", "/feed", "/craft",
				"/manavault", "/ah", "/shop", "/cubitshop", "/warp Markets", "/enchanter", "/forge", "/warp AdamantForge",
				"/kilton", "/sell")) {
			assertTrue(cmds.contains(c), "missing " + c);
		}
	}

	@Test void everyLeafCommandIsAServerCommand() {
		for (WheelNode n : WheelUpgrade.walk(DefaultConfig.skyblockWheel())) {
			if (n.command != null) assertTrue(n.command.startsWith("/"), n.command);
		}
	}

	/** Version 20: no More ring and no Settings leaf (the centre dot opens the settings); one Vaults node. */
	@Test void theSkyblockWheelKeepsTheVaultsNodeAndHasNoSettingsLeaf() {
		List<WheelNode> all = WheelUpgrade.walk(DefaultConfig.skyblockWheel());
		assertEquals(1, all.stream().filter(n -> "vaults".equals(n.dynamic)).count());
		assertEquals(0, all.stream().filter(n -> "cubewheel:settings".equals(n.command)).count());
		assertEquals(0, all.stream().filter(n -> DefaultConfig.MORE.equals(n.label)).count());
	}

	/** Skyblock has no TanglerootOutside or VolcanoGolem warp (the /warp list, capture 2026-12-12). */
	@Test void skyblockWorldsHaveOnlySkyblocksOwnPlaces() {
		Set<String> cmds = Set.copyOf(commands(DefaultConfig.skyblockWheel()));
		for (String c : List.of("/warp TanglerootOutside", "/warp tanglerootoutside", "/warp VolcanoGolem", "/warp volcanogolem",
				"/warp Pond", "/warp pond", "/jobs")) {
			assertFalse(cmds.contains(c), c);
		}
	}

	/** Island › Templates: a click goes to Classic; its own arc fans the five templates out one band further. */
	@Test void templatesIsAnArcEntryWithItsOwnArc() {
		WheelNode island = DefaultConfig.skyblockWheel().get(1);
		assertEquals("Island", island.label);
		WheelNode templates = island.arc.get(island.arc.size() - 1);
		assertEquals("/warp Island-Classic", templates.command);
		assertEquals(List.of("Classic", "Aztec", "Moon", "Oasis", "OldSchool"), templates.arc.stream().map(n -> n.label).toList());
		CubeWheelConfig c = DefaultConfig.create();
		ConfigNormalizer.normalize(c, new ArrayList<>());
		assertEquals(GSON.toJson(DefaultConfig.skyblockWheel()), GSON.toJson(c.wheelSkyblock)); // saving keeps it
		WheelNode quests = island.arc.get(island.arc.size() - 2);
		assertEquals(List.of("Island Team Quests"), quests.thenClick);
		assertEquals("/quests", quests.command);
		assertEquals("/is team", island.arc.get(island.arc.size() - 3).command);
	}

	/** Tasks › Prestige and Challenges, each with its shop one band further. */
	@Test void prestigeAndChallengesHangOffTasks() {
		WheelNode tasks = DefaultConfig.skyblockWheel().get(3);
		assertEquals("/tasks", tasks.command);
		assertEquals(List.of("/prestige", "/challenges"), tasks.arc.stream().map(n -> n.command).toList());
		assertEquals(List.of("/prestigeshop"), tasks.arc.get(0).arc.stream().map(n -> n.command).toList());
		assertEquals(List.of("/challengeshop"), tasks.arc.get(1).arc.stream().map(n -> n.command).toList());
	}

	@Test void theSkyblockWheelHasNoSurvivalOnlyCommands() {
		Set<String> cmds = Set.copyOf(commands(DefaultConfig.skyblockWheel()));
		for (String c : List.of("/pquests", "/isles", "/warp crops", "/warp tangleroots", "/teleporter", "/rtp")) assertFalse(cmds.contains(c), c);
	}

	@Test void aFreshConfigCarriesBothWheels() {
		CubeWheelConfig c = DefaultConfig.create();
		assertNotNull(c.wheelSkyblock);
		assertEquals(GSON.toJson(DefaultConfig.skyblockWheel()), GSON.toJson(c.wheelSkyblock));
	}

	@Test void anOldConfigGetsASkyblockWheelAndKeepsItsOwn() {
		CubeWheelConfig c = DefaultConfig.create();
		c.wheel = new ArrayList<>(List.of(WheelNode.leaf("Mine", null, "/mine")));
		c.wheelSkyblock = null;
		ConfigNormalizer.normalize(c, new ArrayList<>());
		assertEquals(GSON.toJson(DefaultConfig.skyblockWheel()), GSON.toJson(c.wheelSkyblock));
		assertEquals(1, c.wheel.size());
		assertEquals("/mine", c.wheel.get(0).command);
	}

	@Test void wheelForPicksSkyblockOnlyInSkyblock() {
		CubeWheelConfig c = DefaultConfig.create();
		assertSame(c.wheelSkyblock, c.wheelFor(Gamemode.SKYBLOCK));
		assertSame(c.wheel, c.wheelFor(Gamemode.OTHER));
		assertSame(c.wheel, c.wheelFor(Gamemode.SURVIVAL));
	}

	@Test void setWheelForWritesTheMatchingList() {
		CubeWheelConfig c = DefaultConfig.create();
		List<WheelNode> a = new ArrayList<>(), b = new ArrayList<>();
		c.setWheelFor(Gamemode.SKYBLOCK, a);
		c.setWheelFor(Gamemode.OTHER, b);
		assertSame(a, c.wheelSkyblock);
		assertSame(b, c.wheel);
		c.setWheelFor(Gamemode.SURVIVAL, a);
		assertSame(a, c.wheel);
	}
}
