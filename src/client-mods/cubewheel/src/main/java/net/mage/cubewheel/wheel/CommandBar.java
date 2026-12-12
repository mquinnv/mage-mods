package net.mage.cubewheel.wheel;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.mage.cubewheel.config.WheelNode;

/**
 * Command bars ({@link WheelNode#bar}): which of a bar's arc entries a click on the bar sends, and pinning the one last
 * taken. A click sends the pinned entry (matched by command), else the first entry; taking an arc entry pins it. Pins
 * are per wheel and bar label ("survival:Commands"), so Survival's and Skyblock's bars each remember their own (Michael
 * 2026-12-12: "i kinda want the last run of those to be pinned to the default action"). Pure: no Minecraft/Fabric
 * imports; the client plugs in the file-backed {@link BarPins} and the open wheel's name.
 */
public final class CommandBar {
	/** Marks the arc entry a click sends, and prefixes the bar's second line ("▸ /heal"). */
	public static final String MARK = "▸ ";

	/** Where pins live; keys are {@link #key}s, values the pinned command. */
	public interface Pins {
		String get(String key);

		void pin(String key, String command);
	}

	private static volatile Pins pins = new BarPins(null);
	private static volatile Supplier<String> wheel = () -> "survival";

	private CommandBar() {}

	/** Installs the pin store and the supplier of the open wheel's name ("survival", "skyblock"). */
	public static void install(Pins store, Supplier<String> wheelName) {
		if (store != null) pins = store;
		if (wheelName != null) wheel = wheelName;
	}

	/** The pin key of {@code bar} on {@code wheelName}: "survival:commands". */
	public static String key(String wheelName, WheelNode bar) {
		String label = bar == null || bar.label == null ? "" : bar.label.trim().toLowerCase(Locale.ROOT);
		return (wheelName == null ? "" : wheelName) + ":" + label;
	}

	/** The arc entry a click on {@code bar} sends with {@code pinned} as its pin: the matching entry, else the first; null without one. */
	public static WheelNode current(WheelNode bar, String pinned) {
		if (bar == null || bar.arc == null) return null;
		WheelNode first = null;
		for (WheelNode a : bar.arc) {
			if (a == null || a.command == null || a.command.isBlank()) continue;
			if (first == null) first = a;
			if (pinned != null && same(a.command, pinned)) return a;
		}
		return first;
	}

	/** The arc entry a click on {@code bar} sends now (its pin on the open wheel). */
	public static WheelNode current(WheelNode bar) {
		return current(bar, pinOf(bar));
	}

	/**
	 * The entry whose settings a click on {@code node} acts on: for a command bar its pinned arc entry (so that entry's
	 * thenClick follows, exactly as when it is taken from the arc), for anything else {@code node} itself.
	 */
	public static WheelNode sends(WheelNode node) {
		return node != null && node.isBar() ? current(node) : node;
	}

	/** The command a click on {@code bar} sends now, or null. */
	public static String command(WheelNode bar) {
		WheelNode c = current(bar);
		return c == null ? null : c.command;
	}

	/** The icon to draw for {@code node}: a command bar shows the icon of what a click sends; anything else its own. */
	public static String icon(WheelNode node) {
		if (node == null) return null;
		if (node.isBar()) {
			WheelNode c = current(node);
			if (c != null && c.icon != null && !c.icon.isBlank()) return c.icon;
		}
		return node.icon;
	}

	/** The bar's second line: "▸ /heal", or "" when it has nothing to send. */
	public static String detail(WheelNode bar) {
		String c = command(bar);
		return c == null ? "" : MARK + c.trim();
	}

	/** Index in {@code arc} of the entry a click on {@code bar} sends, or -1. */
	public static int pinnedIndex(WheelNode bar, List<WheelNode> arc) {
		WheelNode c = current(bar);
		if (c == null || arc == null) return -1;
		for (int i = 0; i < arc.size(); i++) if (arc.get(i) == c) return i;
		return -1;
	}

	/** {@code entry} (one of {@code bar}'s arc entries) was taken: pin it. Anything else is ignored. */
	public static void taken(WheelNode bar, WheelNode entry) {
		if (bar == null || !bar.isBar() || entry == null || entry.command == null || entry.command.isBlank()) return;
		if (bar.arc == null || !bar.arc.contains(entry)) return;
		pins.pin(key(wheel.get(), bar), entry.command.trim());
	}

	private static String pinOf(WheelNode bar) {
		return bar == null ? null : pins.get(key(wheel.get(), bar));
	}

	/** "/Heal " and "heal" are the same command. */
	static boolean same(String a, String b) {
		return norm(a).equals(norm(b));
	}

	private static String norm(String command) {
		String c = command.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
		return c.startsWith("/") ? c.substring(1) : c;
	}
}
