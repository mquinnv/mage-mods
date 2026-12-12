package net.mage.cubewheel.config;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Every /warp in the default wheels is one the server lists, spelt as it lists them: the /warp tab completions
 * captured on 2026-12-12 (Survival 57 names, Skyblock 55). Sushi's crops and spawners are player warps, not in the list.
 */
class WarpNamesTest {
	static final Set<String> SURVIVAL = Set.of("1v1", "Auctions", "Boss", "BossArena", "Burningland", "Burninglands", "Crates",
			"CursedWitch", "Dragon", "Duel", "Duels", "Dungeon", "Dungeons", "Enchanter", "Enhancer", "FishShop", "Forge",
			"Furniture", "Golem", "GreatWolf", "Huey", "Icehaven", "Jobs", "JungleDungeon", "Kilton", "KiltonBoss", "KiltonSr",
			"LB", "Leaderboard", "Leaderboards", "MagicStar", "ManaGolem", "ManaPond", "Market", "Morend", "Pond", "Portals",
			"PvP", "Sandara", "sandarapond", "SecretArena", "ShadowSorcerer", "Shop", "Shops", "Spawn", "Staff", "StarShop",
			"TangleDungeon", "TangleDungeonOutside", "Tangleroot", "TanglerootOutside", "TanglerootReturn", "Tangleroots",
			"Tutorial", "Volcano", "VolcanoGolem", "Wolfhaven");
	static final Set<String> SKYBLOCK = Set.of("AdamantForge", "Boss", "BossArena", "Burningland", "Burninglands", "Crate",
			"Crates", "CursedWitch", "DesertDungeon", "Dragon", "Enchanter", "Fishing", "Forge", "FrozenDungeon", "Golem",
			"GolemBoss", "GreatWolf", "Help", "Icehaven", "Island-Aztec", "Island-Classic", "Island-Moon", "Island-Oasis",
			"Island-OldSchool", "JungleDungeon", "Kilton", "KiltonBoss", "KiltonSr", "LavaBeast", "LB", "Leaderboard",
			"Leaderboards", "ManaGolem", "Market", "Markets", "Morend", "Oasis", "Pond", "Portals", "PVP", "Sandara",
			"sandarapond", "SecretArena", "ShadowSorcerer", "Spawn", "Staff", "TangleDungeon", "Tangleroot", "Tangleroots",
			"Tutorial", "Volcano", "Wolfboss", "Wolfhaven", "Wolfhaven-Boss", "Worlds");
	private static final Set<String> PLAYER_WARPS = Set.of("crops", "spawners");

	private static void check(List<WheelNode> wheel, Set<String> listed) {
		int warps = 0;
		for (WheelNode n : WheelUpgrade.walk(wheel)) {
			if (n.command == null || !n.command.startsWith("/warp ")) continue;
			String name = n.command.substring("/warp ".length());
			if (PLAYER_WARPS.contains(name)) continue;
			assertTrue(listed.contains(name), n.label + ": " + n.command + " is not in the server's list (or not spelt as it is)");
			warps++;
		}
		assertTrue(warps > 10);
	}

	@Test void survivalWarpsAreTheServersOwn() {
		check(DefaultConfig.wheel(), SURVIVAL);
		assertEquals(55, SKYBLOCK.size());
		assertEquals(57, SURVIVAL.size());
	}

	@Test void skyblockWarpsAreTheServersOwn() {
		check(DefaultConfig.skyblockWheel(), SKYBLOCK);
	}
}
