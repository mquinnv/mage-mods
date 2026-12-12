package net.mage.cubewheel.sidebar;

import net.mage.cubewheel.CubeWheelClient;
import net.mage.cubewheel.ServerGate;
import net.mage.cubewheel.capture.CaptureLog;
import net.mage.cubewheel.config.CubeWheelConfig;
import net.mage.cubewheel.tracker.TrackerStore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.TeamColor;

/**
 * Minecraft adapter for the live sidebar: every {@link #INTERVAL_TICKS} ticks it reads the sidebar
 * lines exactly as the vanilla HUD draws them (same objective choice, filter, order and 15-line cap,
 * each line = the entry name formatted with its team's prefix/suffix). Only when they changed does it
 * capture them, parse "Key: value" numbers and push changed values into linked trackables. Read-only:
 * never sends anything.
 */
public final class SidebarWatcher {
	/** 10 ticks = twice a second; the read is ~15 short strings. */
	private static final int INTERVAL_TICKS = 10;
	private static final long SAVE_INTERVAL_MS = 10_000;
	/** Hud.SCORE_DISPLAY_ORDER in 26.2: score descending, then owner name case-insensitively. */
	private static final Comparator<PlayerScoreEntry> ORDER = Comparator.comparing(PlayerScoreEntry::value)
			.reversed().thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);
	private static final int MAX_LINES = 15;

	/** The sidebar as drawn: title and lines (plain text); an absent sidebar has a null title. */
	public record Snapshot(String title, List<String> lines) {
		static final Snapshot ABSENT = new Snapshot(null, List.of());
	}

	private final StoreSaveThrottle saveThrottle = new StoreSaveThrottle(SAVE_INTERVAL_MS);
	private int ticks;
	private Snapshot last = Snapshot.ABSENT;
	private Map<String, Double> lastValues = Map.of();
	/** The store {@link #lastValues} were diffed against; a different one means the gamemode changed. */
	private TrackerStore lastStore;
	private boolean failureLogged;

	/** Latest parsed sidebar values ("Skills" -> 1851.0); empty when no sidebar is shown or off ManaCube. */
	public Map<String, Double> values() {
		return lastValues;
	}

	/**
	 * The sidebar lines as last read (plain text, at most every {@link #INTERVAL_TICKS} ticks); empty when
	 * no sidebar is shown or off ManaCube. Local counting reads its "World: X" line from here instead of
	 * reading the scoreboard a second time.
	 */
	public List<String> lines() {
		return last.lines();
	}

	/** The sidebar title as last read (plain text); null when no sidebar is shown or off ManaCube. */
	public String title() {
		return last.title();
	}

	/**
	 * Re-applies the current sidebar values after a menu scan changed the store, so an entry the menu
	 * just (re)wrote, e.g. a new prestige objective, follows the live value straight away. Never throws.
	 */
	public void reapply(long now) {
		try {
			TrackerStore store = CubeWheelClient.tracker();
			if (store == null || lastValues.isEmpty()) return;
			if (SidebarLinker.apply(lastValues, CubeWheelClient.config().current().tracker.sidebarLinks, store, now) > 0) {
				saveThrottle.markDirty(store);
			}
		} catch (RuntimeException e) {
			CubeWheelClient.LOG.error("[cubewheel] sidebar re-apply failed", e);
		}
	}

	/**
	 * Saves sidebar-driven tracker changes that the 10 s throttle has not written yet (disconnect,
	 * CLIENT_STOPPING), so they are not lost on quit. Never throws.
	 */
	public void flush() {
		try {
			saveThrottle.flush();
		} catch (RuntimeException e) {
			CubeWheelClient.LOG.error("[cubewheel] sidebar flush failed", e);
		}
	}

	/** END_CLIENT_TICK. */
	public void tick(Minecraft mc) {
		try {
			long now = System.currentTimeMillis();
			saveThrottle.tick(now);
			if (++ticks < INTERVAL_TICKS) return;
			ticks = 0;
			CubeWheelConfig cfg = CubeWheelClient.config().current();
			if (mc.level == null || mc.player == null || !ServerGate.active(cfg)) {
				// Left the server: forget, so values seen on the next join count as changes again.
				last = Snapshot.ABSENT;
				lastValues = Map.of();
				lastStore = null;
				return;
			}
			Snapshot snap = read(mc);
			if (snap.equals(last)) return;
			last = snap;
			CaptureLog capture = CubeWheelClient.capture();
			if (capture != null && capture.enabled()) capture.sidebar(snap.title(), snap.lines(), now);
			// After `last = snap`: the store follows the sidebar title, so asking earlier would still see the
			// previous gamemode on the tick it changes and write Skyblock values into the Survival store.
			TrackerStore store = CubeWheelClient.tracker();
			if (store != lastStore) {
				lastStore = store;
				lastValues = Map.of(); // the other gamemode's values are not this gamemode's baseline
			}
			Map<String, Double> values = SidebarParser.parse(snap.lines());
			Map<String, Double> changed = SidebarLinker.changed(lastValues, values);
			lastValues = values;
			if (changed.isEmpty() || store == null) return;
			if (SidebarLinker.apply(changed, cfg.tracker.sidebarLinks, store, now) > 0) saveThrottle.markDirty(store);
		} catch (RuntimeException e) {
			if (!failureLogged) CubeWheelClient.LOG.error("[cubewheel] sidebar watcher failed", e);
			failureLogged = true;
		}
	}

	/**
	 * Where vanilla draws the sidebar right now, as Hud.displayScoreboardSidebar (26.2) measures it: the entry count
	 * and the widest of the title and each "name: score" (the ": " and score only when the score is not blank); null
	 * when no sidebar is shown.
	 */
	public static net.mage.cubewheel.hud.SidebarArea area(Minecraft mc, int guiWidth, int guiHeight) {
		if (mc.level == null || mc.player == null) return null;
		Objective objective = displayed(mc);
		if (objective == null) return null;
		Scoreboard scoreboard = objective.getScoreboard();
		net.minecraft.client.gui.Font font = mc.font;
		net.minecraft.network.chat.numbers.NumberFormat format =
				objective.numberFormatOrDefault(net.minecraft.network.chat.numbers.StyledFormat.SIDEBAR_DEFAULT);
		List<PlayerScoreEntry> entries = scoreboard.listPlayerScores(objective).stream()
				.filter(e -> !e.isHidden()).sorted(ORDER).limit(MAX_LINES).toList();
		int width = font.width(objective.getDisplayName());
		int spacer = font.width(": ");
		for (PlayerScoreEntry e : entries) {
			int name = font.width(PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(e.owner()), e.ownerName()));
			int score = font.width(e.formatValue(format));
			width = Math.max(width, name + (score > 0 ? spacer + score : 0));
		}
		return net.mage.cubewheel.hud.SidebarArea.of(guiWidth, guiHeight, entries.size(), width);
	}

	/** The objective vanilla shows in the sidebar: your team colour's slot first, else the sidebar slot; null if none. */
	private static Objective displayed(Minecraft mc) {
		Scoreboard scoreboard = mc.level.getScoreboard();
		PlayerTeam own = scoreboard.getPlayersTeam(mc.player.getScoreboardName());
		if (own != null) {
			Optional<TeamColor> color = own.getColor();
			if (color.isPresent() && color.get().displaySlot() != null) {
				Objective o = scoreboard.getDisplayObjective(color.get().displaySlot());
				if (o != null) return o;
			}
		}
		return scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
	}

	/** Mirrors Hud.extractScoreboardSidebar/displayScoreboardSidebar (26.2) without drawing. */
	static Snapshot read(Minecraft mc) {
		Scoreboard scoreboard = mc.level.getScoreboard();
		Objective objective = null;
		PlayerTeam own = scoreboard.getPlayersTeam(mc.player.getScoreboardName());
		if (own != null) {
			Optional<TeamColor> color = own.getColor();
			if (color.isPresent() && color.get().displaySlot() != null) {
				objective = scoreboard.getDisplayObjective(color.get().displaySlot());
			}
		}
		if (objective == null) objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (objective == null) return Snapshot.ABSENT;
		// Only the left-hand text is read: the right-hand score column (blank on ManaCube) is left out so a
		// visible score ("15") can never glue onto a value.
		List<PlayerScoreEntry> entries = scoreboard.listPlayerScores(objective).stream()
				.filter(e -> !e.isHidden())
				.sorted(ORDER)
				.limit(MAX_LINES)
				.toList();
		List<String> lines = new ArrayList<>(entries.size());
		for (PlayerScoreEntry e : entries) {
			PlayerTeam team = scoreboard.getPlayersTeam(e.owner());
			lines.add(PlayerTeam.formatNameForTeam(team, e.ownerName()).getString());
		}
		return new Snapshot(objective.getDisplayName().getString(), List.copyOf(lines));
	}
}
