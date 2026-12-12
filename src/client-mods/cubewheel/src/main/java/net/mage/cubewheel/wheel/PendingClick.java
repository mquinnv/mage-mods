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
 * server or gamemode change. Never retries, never clicks twice.
 * <p>
 * A <b>selector step</b> is written {@code "ITEM=Option"} (e.g. {@code "WORLDS=Resource World Nether"}): the menu's
 * item named ITEM is a {@link Selector}. If the option is selected, one left click (teleports there); otherwise one
 * right click (moves the selection on), then it waits for the menu to show the new selection, in place or as a
 * reopened menu, and reads it again. At most as many right clicks as the selector has options, then one left click;
 * an unknown option, an unreadable selection, a timeout, a different menu or anything else drops the chain.
 * <p>
 * Pure: no Minecraft/Fabric imports.
 */
public final class PendingClick {
	/** How long the next menu may take to open, after the command or the previous click. */
	public static final long TIMEOUT_MS = 3_000;
	/** Longest chain. */
	public static final int MAX_STEPS = 3;
	/** Mouse buttons as the container click packet takes them. */
	public static final int LEFT = 0, RIGHT = 1;

	/** One click to make now: {@code button} {@link #LEFT} or {@link #RIGHT} on {@code slot}. */
	public record Click(int slot, int button) {}

	/** A step: the item to click, and for a selector step the option to select first (else null). */
	record Step(String item, String option) {
		static Step of(String s) {
			int eq = s.indexOf('=');
			if (eq < 0) return new Step(s, null);
			return new Step(s.substring(0, eq), s.substring(eq + 1));
		}
	}

	private List<Step> steps;
	private int step;
	private long deadline;
	/** Server and gamemode when armed ("manacube.com/SKYBLOCK"); a change disarms. */
	private String context;
	/** The menu the current step is bound to (the first one seen for it), or null before one opens. */
	private Object menu;
	/** The menu the previous step clicked in: the next step waits for a new one. */
	private Object clicked;
	/** Selector step: right clicks made so far. */
	private int rights;
	/** Selector step, after a right click: the menu it was in and the selection it saw, until a new one shows. */
	private Object turnedIn;
	private int turnedFrom = -1;

	/** Arms {@code names} (blank ones skipped, at most {@link #MAX_STEPS}); replaces anything armed. None: disarms. */
	public synchronized void arm(List<String> names, long now, String context) {
		disarm();
		List<Step> ok = new ArrayList<>();
		if (names != null) for (String n : names) if (n != null && !n.isBlank() && ok.size() < MAX_STEPS) ok.add(Step.of(n));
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
		rights = 0;
		turnedIn = null;
		turnedFrom = -1;
	}

	/** True while a chain is armed (perhaps timed out: the next menu then disarms it). */
	public synchronized boolean waiting() {
		return steps != null;
	}

	/** True right after a selector's right click, while the new selection has not shown yet. */
	public synchronized boolean turning() {
		return steps != null && turnedIn != null;
	}

	/** The step the next click is for ("Island Team Quests", "WORLDS=The End"), or null. */
	public synchronized String next() {
		if (steps == null) return null;
		Step s = steps.get(step);
		return s.option() == null ? s.item() : s.item() + "=" + s.option();
	}

	/** {@link #onMenu(Object, List, List, long, String)} for menus without styled lore: the slot to left-click, or -1. */
	public synchronized int onMenu(Object menuId, List<ItemView> items, long now, String context) {
		Click c = onMenu(menuId, items, null, now, context);
		return c == null ? -1 : c.slot();
	}

	/**
	 * A look at {@code menuId}'s items ({@code loreRaw}: each item's lore with formatting, in the same order; may be
	 * null): the click to make now, or null. The first new menu seen for a step is the only one considered for it; a
	 * later look at that menu may still match (servers fill slots after the screen opens), any other menu disarms
	 * (except the menu a selector reopens as after a right click). An expired step or a changed {@code context}
	 * disarms.
	 */
	public synchronized Click onMenu(Object menuId, List<ItemView> items, List<List<String>> loreRaw, long now, String context) {
		if (steps == null) return null;
		if (now > deadline || !Objects.equals(this.context, context)) {
			disarm();
			return null;
		}
		Step s = steps.get(step);
		if (s.option() != null) return onSelector(s, menuId, items, loreRaw, now);
		if (menuId == clicked) return null; // the menu we just clicked in, still open: wait for its replacement
		if (!bind(menuId)) return null;
		if (items == null) return null;
		int at = find(items, s.item());
		if (at < 0) return null;
		return done(menuId, items.get(at).slot(), now);
	}

	private Click onSelector(Step s, Object menuId, List<ItemView> items, List<List<String>> loreRaw, long now) {
		if (turnedIn == null) {
			if (menuId == clicked) return null; // the previous step's menu, still open
			if (!bind(menuId)) return null;
		}
		int at = items == null ? -1 : find(items, s.item());
		if (at < 0) return null; // not there (yet): a menu being refilled, or one that closes without it
		Selector sel = Selector.read(loreRaw == null || at >= loreRaw.size() ? null : loreRaw.get(at));
		if (turnedIn != null) {
			// After a right click: the same menu showing the same selection is not new yet; a reopened menu with the
			// selector in it takes over.
			if (menuId == turnedIn && sel != null && sel.selected() == turnedFrom) return null;
			menu = menuId;
			turnedIn = null;
		}
		int target = sel == null ? -1 : sel.indexOf(s.option());
		if (target < 0) {
			disarm(); // no readable selection, or no such option: never guess
			return null;
		}
		int slot = items.get(at).slot();
		if (sel.selected() == target) return done(menuId, slot, now);
		if (rights >= sel.options().size()) {
			disarm(); // went all the way round without reaching it
			return null;
		}
		rights++;
		turnedIn = menuId;
		turnedFrom = sel.selected();
		deadline = now + TIMEOUT_MS;
		return new Click(slot, RIGHT);
	}

	/** Binds the step to {@code menuId} if it has no menu yet; false (and disarmed) if it is bound to another. */
	private boolean bind(Object menuId) {
		if (menu == null) menu = menuId;
		else if (menu != menuId) {
			disarm();
			return false;
		}
		return true;
	}

	/** The step's left click on {@code slot}: on to the next step, or done. */
	private Click done(Object menuId, int slot, long now) {
		step++;
		if (step >= steps.size()) disarm();
		else {
			clicked = menuId;
			menu = null;
			rights = 0;
			deadline = now + TIMEOUT_MS;
		}
		return new Click(slot, LEFT);
	}

	private static int find(List<ItemView> items, String name) {
		String want = plain(name);
		for (int i = 0; i < items.size(); i++) {
			ItemView item = items.get(i);
			if (item != null && plain(item.name()).equals(want)) return i;
		}
		return -1;
	}

	/**
	 * {@code menuId} closed: if the current step was bound to it (no match there), the chain is dropped. Right after a
	 * selector's right click it is not: the server may answer by reopening the menu (the glue drops the chain if no
	 * menu follows).
	 */
	public synchronized void onMenuClosed(Object menuId) {
		if (steps != null && turnedIn == null && menu != null && menu == menuId) disarm();
	}

	/** Formatting codes stripped, trimmed, lower case: "§6Island Team Quests " matches "island team quests". */
	static String plain(String s) {
		return s == null ? "" : s.replaceAll("§#[0-9A-Fa-f]{6}|§.", "").trim().toLowerCase(Locale.ROOT);
	}
}
