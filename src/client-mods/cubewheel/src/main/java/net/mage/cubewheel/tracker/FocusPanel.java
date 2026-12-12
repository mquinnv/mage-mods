package net.mage.cubewheel.tracker;

import net.mage.cubewheel.CubeWheelClient;
import net.mage.cubewheel.ServerGate;
import net.mage.cubewheel.config.CubeWheelConfig;
import net.mage.cubewheel.hud.HudLayout;
import net.mage.cubewheel.hud.Panel;
import net.mage.cubewheel.hud.TextWrap;
import net.mage.cubewheel.tracker.local.Estimate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Minecraft adapter for {@link FocusPanelModel}: the "Focus" HUD panel (see {@link net.mage.cubewheel.hud.PanelsHud}),
 * shown while {@code focus.enabled} in ManaCube. It shows every entry the local counter credited within
 * {@link #WINDOW_MS}, newest first, at most {@link #MAX}: one kill counting for "Slay Monsters in Wolfhaven" and
 * "Slay Magic Mooshrooms in Wolfhaven" shows both (Michael 2026-10-08). Before any credit this session it starts on
 * the entries whose estimates are newest. Each entry is three or four rows: the objective with its world tag, on a
 * line of its own (wrapped); a tall bar with the count and percentage; the deadline, the pace and the industry and
 * tier (or the quest's category) on dim lines, wrapped at " · "; the rewards in the same way when the listing had any.
 */
public final class FocusPanel {
	/** An entry stays in focus this long after its last credit. */
	public static final long WINDOW_MS = 10 * 60_000;
	public static final int MAX = 3;
	/** The bar's text once the entry is complete: centred in a full green bar (Michael 2026-10-08). */
	public static final String DONE_LABEL = "Ready to hand in ✓";
	private static final int GREY = 0xFFAAAAAA;
	private static final int DIM = 0xFF808080;
	/** The dim line when a deadline will be missed. */
	private static final int LATE = 0xFFFF5555;

	/** Counter keys credited, with when (client thread; the listener runs there too). */
	private static final Map<String, Long> credited = new LinkedHashMap<>();
	private static boolean seeded;

	private FocusPanel() {}

	/** The recent rate per key, from the credits ({@link Pace}): the pace and time left shown under the bar. */
	private static final Pace PACE = new Pace();

	/** The store credited ({@code units} &gt; 0) or took back progress for {@code key}: a credit brings it into focus. */
	public static void onProgress(String key, long units) {
		if (key == null || units <= 0) return;
		long now = System.currentTimeMillis();
		PACE.credit(key, units, now);
		synchronized (credited) {
			credited.remove(key);
			credited.put(key, now);
			while (credited.size() > 16) credited.remove(credited.keySet().iterator().next());
		}
	}

	public static Optional<Panel> panel(long now) {
		TrackerStore store = CubeWheelClient.tracker();
		CubeWheelConfig cfg = CubeWheelClient.config().current();
		if (store == null || cfg.focus == null || !cfg.focus.enabled || !ServerGate.active(cfg)) return Optional.empty();
		List<String> keys = inFocus(store, now);
		if (keys.isEmpty()) return Optional.empty();
		List<String> worlds = cfg.tracker.local.worlds;
		List<Panel.Line> lines = new ArrayList<>(3 * keys.size());
		List<FocusPanelModel.Focus> shown = new ArrayList<>(keys.size());
		for (String key : keys) FocusPanelModel.of(store, key, worlds, now, PACE::perMin).ifPresent(shown::add);
		for (FocusPanelModel.Focus f : byProgress(shown)) {
			// The objective has the whole first line, and a second when it needs one: a panel's content is capped at
			// MAX_CONTENT_W, which cut "Catch Uncommon Lobster while fishing in Jungles Biomes" short (Michael
			// 2026-10-08). The heading went to the dim line under the bar for the same reason.
			List<String> rows = wrap(f.objective(), f.tag());
			lines.add(new Panel.Line(f.tag(), JobsPanel.worldTagColor(f.tag()), rows.get(0), Panel.WHITE, ""));
			for (int i = 1; i < rows.size(); i++) lines.add(new Panel.Line("", 0, rows.get(i), Panel.WHITE, ""));
			String bar = f.done() ? DONE_LABEL : f.fraction() >= 0 ? f.count() + " · " + f.percent() + "%" : f.count();
			lines.add(new Panel.Line("", 0, bar, f.done() ? Panel.GREEN : Panel.WHITE, "")
					.withProgress(f.fraction() >= 0 ? f.fraction() : 0).withTall());
			// The deadline, the pace, then the heading, on dim lines that wrap at " · " rather than being cut: with
			// one line cut at the panel's width the deadline pushed the heading out of view ("83/min · ~4 min left
			// · due in 4 h 3…", Michael 2026-12-12). The rewards get lines of their own.
			List<String> extra = new ArrayList<>(3);
			if (!f.due().isEmpty()) extra.add(f.due()); // a calendar day: "due in 21 h", red when the pace will miss it
			if (!f.pace().isEmpty()) extra.add(f.pace());
			if (!f.heading().isEmpty()) extra.add(f.heading());
			int dim = f.late() ? LATE : DIM;
			for (String row : dimRows(String.join(" · ", extra))) lines.add(new Panel.Line(row, dim));
			for (String row : dimRows(String.join(" · ", f.rewards()))) lines.add(new Panel.Line(row, DIM));
		}
		if (lines.isEmpty()) return Optional.empty();
		CubeWheelConfig.Position p = cfg.focus.position;
		return Optional.of(new Panel("Focus", lines, HudLayout.Corner.parse(p.corner), p.x, p.y));
	}

	/** At most this many rows for an objective, and for each dim line; past that the last row ends in "…". */
	static final int MAX_ROWS = 3;

	/**
	 * {@code text} split at word boundaries into rows that fit the panel's content width beside the {@code tag}
	 * column, with the game's font; at most {@link #MAX_ROWS}, never empty.
	 */
	private static List<String> wrap(String text, String tag) {
		try {
			net.minecraft.client.gui.Font font = net.minecraft.client.Minecraft.getInstance().font;
			int room = net.mage.cubewheel.hud.PanelsHud.MAX_CONTENT_W - (tag.isEmpty() ? 0 : font.width(tag) + 4);
			List<String> rows = TextWrap.wrap(text, null, font::width, Math.max(40, room), MAX_ROWS);
			if (!rows.isEmpty()) return rows;
		} catch (RuntimeException e) {
			// no font (tests): one row
		}
		return List.of(text);
	}

	/** A dim line's rows: wrapped at " · ", then at spaces, to the panel's content width (none for ""). */
	private static List<String> dimRows(String text) {
		if (text.isEmpty()) return List.of();
		try {
			net.minecraft.client.gui.Font font = net.minecraft.client.Minecraft.getInstance().font;
			return TextWrap.wrap(text, " · ", font::width, net.mage.cubewheel.hud.PanelsHud.MAX_CONTENT_W, MAX_ROWS);
		} catch (RuntimeException e) {
			return List.of(text);
		}
	}

	/**
	 * The entries in focus, most complete first (ties keep their newest-credited order). Which entries show is still
	 * the {@link #MAX} credited most recently, but ordering them by credit time made the meters swap places on every
	 * kill that credited a different one (Michael 2026-12-12: "it seems to jump around weirdly").
	 */
	static List<FocusPanelModel.Focus> byProgress(List<FocusPanelModel.Focus> focuses) {
		List<FocusPanelModel.Focus> out = new ArrayList<>(focuses);
		out.sort(Comparator.comparingDouble((FocusPanelModel.Focus f) -> f.done() ? 1 : Math.max(0, f.fraction())).reversed());
		return out;
	}

	/** The keys credited within {@link #WINDOW_MS}, newest first, at most {@link #MAX}; seeded from the store once. */
	static List<String> inFocus(TrackerStore store, long now) {
		synchronized (credited) {
			if (!seeded) {
				seeded = true;
				for (Map.Entry<String, Long> e : newest(store, now).entrySet()) credited.putIfAbsent(e.getKey(), e.getValue());
			}
			credited.values().removeIf(at -> now - at > WINDOW_MS || at > now);
			List<Map.Entry<String, Long>> entries = new ArrayList<>(credited.entrySet());
			entries.sort(Comparator.comparingLong((Map.Entry<String, Long> e) -> e.getValue()).reversed());
			List<String> out = new ArrayList<>(MAX);
			for (Map.Entry<String, Long> e : entries) {
				if (out.size() >= MAX) break;
				out.add(e.getKey());
			}
			return out;
		}
	}

	/** Incomplete entries with a local estimate counted within the window, with when. */
	static Map<String, Long> newest(TrackerStore store, long now) {
		Map<String, Long> out = new LinkedHashMap<>();
		for (Trackable t : store.all()) {
			if (t.complete()) continue;
			Optional<Estimate> e = store.estimate(t.id());
			if (e.isPresent() && now - e.get().lastAt() <= WINDOW_MS) out.put(t.id(), e.get().lastAt());
		}
		return out;
	}
}
