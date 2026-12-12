package net.mage.cubewheel.wheel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import net.mage.cubewheel.tracker.ContainerScanner.ItemView;

/**
 * A wheel entry's short chain of follow-up clicks ({@code WheelNode.thenClick}): after "/jobs" is sent, the next menu's
 * item named "Island Team Quests" is clicked once; with more steps, each next menu (the server replaces the screen
 * after a click) gets one click on its step's item. Each step has its own {@link #TIMEOUT_MS} from the command or the
 * click before it. The first menu that opens for a step either has that item (one click) or not (the chain is dropped
 * when that menu closes; it never moves on to another menu). Also dropped by a timeout, another wheel activation and a
 * server or gamemode change. Never retries, never clicks twice. Pure: no Minecraft/Fabric imports.
 */
public final class PendingClick {
	/** How long the next menu may take to open, after the command or the previous click. */
	public static final long TIMEOUT_MS = 3_000;
	/** Longest chain. */
	public static final int MAX_STEPS = 3;

	private List<String> steps;
	private int step;
	private long deadline;
	/** Server and gamemode when armed ("manacube.com/SKYBLOCK"); a change disarms. */
	private String context;
	/** The menu the current step is bound to (the first one seen for it), or null before one opens. */
	private Object menu;
	/** The menu the previous step clicked in: the next step waits for a new one. */
	private Object clicked;

	/** Arms {@code names} (blank ones skipped, at most {@link #MAX_STEPS}); replaces anything armed. None: disarms. */
	public synchronized void arm(List<String> names, long now, String context) {
		disarm();
		List<String> ok = new ArrayList<>();
		if (names != null) for (String n : names) if (n != null && !n.isBlank() && ok.size() < MAX_STEPS) ok.add(n);
		if (ok.isEmpty()) return;
		steps = ok;
		step = 0;
		deadline = now + TIMEOUT_MS;
		this.context = context;
	}

	public synchronized void disarm() {
		steps = null;
		context = null;
		menu = null;
		clicked = null;
	}

	/** True while a chain is armed (perhaps timed out: the next menu then disarms it). */
	public synchronized boolean waiting() {
		return steps != null;
	}

	/** The item the next click is for, or null. */
	public synchronized String next() {
		return steps == null ? null : steps.get(step);
	}

	/**
	 * A scan of {@code menuId}'s items: the slot to click now, or -1. The first new menu seen for a step is the only one
	 * considered for it; a later scan of that menu may still match (servers fill slots after the screen opens), any
	 * other menu disarms. An expired step or a changed {@code context} disarms.
	 */
	public synchronized int onMenu(Object menuId, List<ItemView> items, long now, String context) {
		if (steps == null) return -1;
		if (now > deadline || !Objects.equals(this.context, context)) {
			disarm();
			return -1;
		}
		if (menuId == clicked) return -1; // the menu we just clicked in, still open: wait for its replacement
		if (menu == null) menu = menuId;
		else if (menu != menuId) {
			disarm();
			return -1;
		}
		if (items == null) return -1;
		String want = plain(steps.get(step));
		for (ItemView item : items) {
			if (item == null || !plain(item.name()).equals(want)) continue;
			step++;
			if (step >= steps.size()) disarm();
			else {
				clicked = menuId;
				menu = null;
				deadline = now + TIMEOUT_MS;
			}
			return item.slot();
		}
		return -1;
	}

	/** {@code menuId} closed: if the current step was bound to it (no match there), the chain is dropped. */
	public synchronized void onMenuClosed(Object menuId) {
		if (steps != null && menu != null && menu == menuId) disarm();
	}

	/** Formatting codes stripped, trimmed, lower case: "§6Island Team Quests " matches "island team quests". */
	static String plain(String s) {
		return s == null ? "" : s.replaceAll("§.", "").trim().toLowerCase(Locale.ROOT);
	}
}
