package net.mage.cubewheel.capture;

import java.util.List;
import java.util.regex.Pattern;
import net.mage.cubewheel.tracker.ContainerScanner.ItemView;

/**
 * What the capture log last recorded for one open menu, and whether its contents changed in place since: same
 * container, no new open, different items. ManaCube's /teleporter does this (its WORLDS item is a selector whose lore
 * changes as you right-click it), and such a change would otherwise never reach the log.
 * <p>
 * The scans when a menu opens and closes write whenever the contents differ at all ({@link #isCaptured}). The
 * in-place watch ({@link #due}) compares slot, item id, name and lore with its formatting but ignores numbers, so a
 * countdown in a lore line is not a change; it reports a change once it has held for {@link #DEBOUNCE_TICKS} ticks,
 * and never twice for the same contents. Pure: no Minecraft imports.
 */
public final class MenuChange {
	public static final int DEBOUNCE_TICKS = 5;
	private static final Pattern NUMBER = Pattern.compile("\\d+");

	private String captured;
	private String capturedShape;
	private String pending;
	private int pendingSince;

	/** The contents as one comparable string; {@code loreRaw} (per item, in the same order) may be null. */
	static String signature(List<ItemView> items, List<List<String>> loreRaw) {
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < items.size(); i++) {
			ItemView item = items.get(i);
			if (item == null) continue;
			b.append(item.slot()).append('\u0001').append(item.id()).append('\u0001').append(item.name());
			List<String> lore = loreRaw != null && i < loreRaw.size() && loreRaw.get(i) != null ? loreRaw.get(i) : item.lore();
			if (lore != null) for (String line : lore) b.append('\u0002').append(line);
			b.append('\u0003');
		}
		return b.toString();
	}

	private static String shape(String signature) {
		return NUMBER.matcher(signature).replaceAll("#");
	}

	/** These contents were just written to the log. */
	public void captured(List<ItemView> items, List<List<String>> loreRaw) {
		captured = signature(items, loreRaw);
		capturedShape = shape(captured);
		pending = null;
	}

	/** Whether exactly these contents were the last written. */
	public boolean isCaptured(List<ItemView> items, List<List<String>> loreRaw) {
		return signature(items, loreRaw).equals(captured);
	}

	/**
	 * Called every tick with the current contents: true when, numbers aside, they differ from what was last written
	 * and have held for {@link #DEBOUNCE_TICKS} ticks; the caller then writes them and calls {@link #captured}. Before
	 * anything was written (the opening scans write first) it is always false.
	 */
	public boolean due(List<ItemView> items, List<List<String>> loreRaw, int tick) {
		String now = shape(signature(items, loreRaw));
		if (capturedShape == null || now.equals(capturedShape)) {
			pending = null;
			return false;
		}
		if (!now.equals(pending)) {
			pending = now;
			pendingSince = tick;
			return false;
		}
		return tick - pendingSince >= DEBOUNCE_TICKS;
	}
}
