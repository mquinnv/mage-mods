package net.mage.cubewheel.wheel;

import java.util.ArrayList;
import java.util.List;
import net.mage.cubewheel.tracker.ContainerScanner.ItemView;

/**
 * ManaCube's /teleporter menu as captured on 2026-12-12 (beta.108, loreRaw): its selector items' styled lore. The
 * selected option's name is not grey; the others start with §7. Right clicks moved WORLDS Overworld → The End →
 * Resource World → Resource World Nether → Overworld, and BOSS WARPS Boss Arena → … → Shadow Sorcerer Lair → Boss Arena.
 */
final class TeleporterCapture {
	private TeleporterCapture() {}

	static final List<String> WORLD_OPTIONS = List.of("Overworld", "The End", "Resource World", "Resource World Nether");
	static final List<String> BOSS_OPTIONS = List.of("Boss Arena", "Morender Dragon Tower", "Great Wolf Lair",
			"Mana Golem Lair", "Lava Beast Lair", "Shadow Sorcerer Lair");

	/** WORLDS's lore (slot 4, grass_block) with option {@code selected} selected, as captured. */
	static List<String> worlds(int selected) {
		List<String> l = new ArrayList<>();
		for (int i = 0; i < WORLD_OPTIONS.size(); i++) {
			l.add(i == selected ? "§#C4B951◎ " + WORLD_OPTIONS.get(i) : "§#F5E769◎ §7" + WORLD_OPTIONS.get(i));
		}
		l.addAll(List.of("", "§fLand Claiming: §#BAE6ACEnabled", "§fBorder Size: §#E6E8A540k x 40k",
				"§fWorld Reset: §#E6AD9CNever", "", "§#F5E769➟ §#C4B951Teleport §7[Left-Click]",
				"§#F5E769➟ §#C4B951Change Warp §7[Right-Click]"));
		return l;
	}

	/** BOSS WARPS's lore (slot 6, dragon_head) with option {@code selected} selected, as captured. */
	static List<String> bossWarps(int selected) {
		List<String> l = new ArrayList<>();
		for (int i = 0; i < BOSS_OPTIONS.size(); i++) {
			l.add(i == selected ? "§#9352A8◎ " + BOSS_OPTIONS.get(i) : "§#C67EDE◎ §7" + BOSS_OPTIONS.get(i));
		}
		l.addAll(List.of("", "§#C67EDE➟ §#9352A8Teleport §7[Left-Click]", "§#C67EDE➟ §#9352A8Change Warp §7[Right-Click]"));
		return l;
	}

	/** SPAWN's lore (slot 2): its first option selected. */
	static final List<String> SPAWN = List.of("§#AB8827◎ Spawn", "§#D6AE3E◎ §7PvP Arena", "§#D6AE3E◎ §7Shops",
			"§#D6AE3E◎ §7Forge", "", "§#D6AE3E➟ §#AB8827Teleport §7[Left-Click]");

	/** The menu's items (SPAWN, YOUR WARPS, WORLDS, BOSS WARPS) with WORLDS at {@code w} and BOSS WARPS at {@code b}. */
	static List<ItemView> items() {
		return List.of(new ItemView(2, "minecraft:beacon", "SPAWN", List.of()),
				new ItemView(3, "minecraft:end_portal_frame", "YOUR WARPS", List.of()),
				new ItemView(4, "minecraft:grass_block", "WORLDS", List.of()),
				new ItemView(6, "minecraft:dragon_head", "BOSS WARPS", List.of()));
	}

	static List<List<String>> loreRaw(int w, int b) {
		return List.of(SPAWN, List.of("§#71A345◎ Your Party", "§#93C963◎ §7Personal Homes"), worlds(w), bossWarps(b));
	}
}
