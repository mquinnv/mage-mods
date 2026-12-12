package net.mage.cubewheel.wheel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A selector item in a ManaCube menu, read from its lore with formatting kept (legacy codes, as
 * {@code ContainerHook.rawLore} gives it). The /teleporter menu's WORLDS, BOSS WARPS, SPAWN and YOUR WARPS items list
 * their options as "◎ Name" lines; right-clicking the item moves the selection to the next option (wrapping round),
 * left-clicking teleports to the selected one. The selected line's name is not grey, the others' start with
 * {@code §7} (capture 2026-12-12: {@code "§#C4B951◎ Overworld"} selected, {@code "§#F5E769◎ §7The End"} not).
 * Pure: no Minecraft/Fabric imports.
 */
public record Selector(List<String> options, int selected) {
	/** Leading colour codes, the marker, then the option (which may start with codes of its own). */
	private static final Pattern OPTION = Pattern.compile("^((?:§#[0-9A-Fa-f]{6}|§[0-9a-fk-orA-FK-OR])*)◎ (.*)$");
	private static final Pattern CODES = Pattern.compile("§#[0-9A-Fa-f]{6}|§.");

	/**
	 * The options and the selected one, from an item's styled lore; null when it lists no options or not exactly one
	 * of them is selected (not a selector, or a state that cannot be trusted).
	 */
	public static Selector read(List<String> loreRaw) {
		if (loreRaw == null) return null;
		List<String> options = new ArrayList<>();
		int selected = -1;
		for (String line : loreRaw) {
			if (line == null) continue;
			Matcher m = OPTION.matcher(line);
			if (!m.matches()) continue;
			String rest = m.group(2);
			String name = plain(rest);
			if (name.isEmpty()) continue;
			if (!rest.startsWith("§7")) {
				if (selected >= 0) return null; // two selected lines
				selected = options.size();
			}
			options.add(name);
		}
		return options.isEmpty() || selected < 0 ? null : new Selector(List.copyOf(options), selected);
	}

	/** The index of the option named {@code name} (codes stripped, trimmed, any case), or -1. */
	public int indexOf(String name) {
		String want = plain(name).toLowerCase(Locale.ROOT);
		for (int i = 0; i < options.size(); i++) if (options.get(i).toLowerCase(Locale.ROOT).equals(want)) return i;
		return -1;
	}

	private static String plain(String s) {
		return s == null ? "" : CODES.matcher(s).replaceAll("").trim();
	}
}
