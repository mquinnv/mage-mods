package net.mage.cubewheel.capture;

import java.util.List;
import java.util.Map;

/**
 * A line of styled text as legacy formatting codes, for capture lines that need to show which line is highlighted
 * (ManaCube's /teleporter WORLDS selector marks the selected world only by its style). Named colours become their
 * {@code §0}-{@code §f} code, any other colour {@code §#RRGGBB}; bold, italic, underline, strikethrough and obfuscated
 * are {@code §l §o §n §m §k}. Codes are written only where the style changes, a colour code first (as in legacy text,
 * where a colour resets the formats), or {@code §r} when there is no colour. Pure: no Minecraft imports.
 */
public final class StyledText {
	/** One piece of a line: its text and style; {@code color} as Minecraft serialises it ("red", "#FFA04D") or null. */
	public record Run(String text, String color, boolean bold, boolean italic, boolean underlined, boolean strikethrough,
			boolean obfuscated) {
		public static Run plain(String text) {
			return new Run(text, null, false, false, false, false, false);
		}
	}

	private static final Map<String, Character> NAMED = Map.ofEntries(
			Map.entry("black", '0'), Map.entry("dark_blue", '1'), Map.entry("dark_green", '2'),
			Map.entry("dark_aqua", '3'), Map.entry("dark_red", '4'), Map.entry("dark_purple", '5'),
			Map.entry("gold", '6'), Map.entry("gray", '7'), Map.entry("dark_gray", '8'), Map.entry("blue", '9'),
			Map.entry("green", 'a'), Map.entry("aqua", 'b'), Map.entry("red", 'c'), Map.entry("light_purple", 'd'),
			Map.entry("yellow", 'e'), Map.entry("white", 'f'));

	private StyledText() {}

	/** {@code runs} as one string with legacy codes; a line with no style at all is just its text. */
	public static String encode(List<Run> runs) {
		StringBuilder out = new StringBuilder();
		String last = "";
		for (Run r : runs) {
			if (r == null || r.text() == null || r.text().isEmpty()) continue;
			String codes = codes(r);
			if (!codes.equals(last)) {
				// Back to no style at all after a styled run: a bare reset.
				out.append(codes.isEmpty() ? "§r" : codes);
				last = codes;
			}
			out.append(r.text());
		}
		return out.toString();
	}

	private static String codes(Run r) {
		StringBuilder b = new StringBuilder();
		String color = r.color() == null || r.color().isBlank() ? null : r.color();
		if (color != null) {
			Character named = NAMED.get(color);
			if (named != null) b.append('§').append(named);
			else b.append('§').append(color.startsWith("#") ? color.toUpperCase(java.util.Locale.ROOT) : color);
		}
		boolean any = r.bold() || r.italic() || r.underlined() || r.strikethrough() || r.obfuscated();
		if (color == null && any) b.append("§r");
		if (r.obfuscated()) b.append("§k");
		if (r.bold()) b.append("§l");
		if (r.strikethrough()) b.append("§m");
		if (r.underlined()) b.append("§n");
		if (r.italic()) b.append("§o");
		return b.toString();
	}
}
