package net.mage.cubewheel.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Wraps a panel line into rows of at most {@code room} pixels instead of cutting it: at {@code separator}
 * boundaries first (" · " between "83/min", "~4 min left" and "due in 4 h 3 min"), then at spaces where one part is
 * still too wide. Past {@code maxRows} the last row is cut with "…". Pure: widths come from {@code width} (the
 * game's font in the HUD, a fake one in tests).
 */
public final class TextWrap {
	private TextWrap() {}

	public static final String ELLIPSIS = "…";

	public static List<String> wrap(String text, String separator, ToIntFunction<String> width, int room, int maxRows) {
		List<String> rows = new ArrayList<>();
		if (text == null || text.isEmpty()) return rows;
		String current = "";
		for (String part : separator == null || separator.isEmpty() ? new String[] { text } : text.split(java.util.regex.Pattern.quote(separator))) {
			String joined = current.isEmpty() ? part : current + separator + part;
			if (width.applyAsInt(joined) <= room) {
				current = joined;
				continue;
			}
			if (!current.isEmpty()) rows.add(current);
			current = "";
			if (width.applyAsInt(part) <= room) {
				current = part;
				continue;
			}
			for (String word : part.split(" ")) {
				String w = current.isEmpty() ? word : current + " " + word;
				if (width.applyAsInt(w) <= room || current.isEmpty()) current = w;
				else {
					rows.add(current);
					current = word;
				}
			}
		}
		if (!current.isEmpty()) rows.add(current);
		if (rows.size() > maxRows && maxRows > 0) {
			String last = String.join(" ", rows.subList(maxRows - 1, rows.size()));
			rows = new ArrayList<>(rows.subList(0, maxRows - 1));
			rows.add(cut(last + " ", width, room, true));
		}
		for (int i = 0; i < rows.size(); i++) if (width.applyAsInt(rows.get(i)) > room) rows.set(i, cut(rows.get(i), width, room, true));
		return rows;
	}

	/** {@code s} shortened until it fits {@code room} with "…" after it. */
	static String cut(String s, ToIntFunction<String> width, int room, boolean always) {
		if (!always && width.applyAsInt(s) <= room) return s;
		String t = s;
		while (!t.isEmpty() && width.applyAsInt(t.stripTrailing() + ELLIPSIS) > room) t = t.substring(0, t.length() - 1);
		return t.stripTrailing() + ELLIPSIS;
	}
}
