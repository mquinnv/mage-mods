package net.mage.cubewheel.hud;

/**
 * Where vanilla draws the scoreboard sidebar (title bar included), as screen pixels, and how many of a panel's rows fit
 * above it. Mirrors Hud.displayScoreboardSidebar (26.2): {@code n} entries (at most 15) of 9 px, their block's bottom
 * at {@code guiHeight / 2 + n * 9 / 3}, the 10 px title bar above them; the text starts {@code width + 3} px from the
 * right edge and the backdrop reaches 2 px further left and to 1 px from the right edge. Pure: no Minecraft/Fabric
 * imports.
 *
 * @param left   first column of the sidebar's backdrop
 * @param top    first row (the title bar's top)
 * @param right  one past its last column
 * @param bottom one past its last row
 */
public record SidebarArea(int left, int top, int right, int bottom) {
	/** Vanilla's sidebar line height (the font's). */
	public static final int LINE = 9;
	/** Vanilla shows at most this many entries. */
	public static final int MAX_ENTRIES = 15;
	/** Space kept between a panel and the sidebar's top. */
	public static final int GAP = 2;

	/** The sidebar of {@code entries} lines whose widest line (title, or name plus ": " plus score) is {@code width}. */
	public static SidebarArea of(int guiWidth, int guiHeight, int entries, int width) {
		int n = Math.max(0, Math.min(MAX_ENTRIES, entries));
		int bottom = guiHeight / 2 + n * LINE / 3;
		int textX = guiWidth - width - 3;
		return new SidebarArea(textX - 2, bottom - n * LINE - LINE - 1, guiWidth - 1, bottom);
	}

	/** True when a box from {@code x} spanning {@code w} columns shares a column with the sidebar. */
	public boolean overlapsColumn(int x, int w) {
		return x < right && x + w > left;
	}

	/** True when a box from {@code y} spanning {@code h} rows reaches into the sidebar (or the gap above it). */
	public boolean reaches(int y, int h) {
		return y + h > top - GAP && y < bottom;
	}

	/**
	 * {@code b} moved left until it clears the sidebar (with {@link #GAP}) when it overlaps it; {@code b} itself when it
	 * does not, or when there is no room left of the sidebar. For dragged panels, which a sidebar wider than when they
	 * were placed (a longer clock line), or another GUI scale, would otherwise run into.
	 */
	public HudLayout.Box pushedLeft(HudLayout.Box b) {
		boolean overlaps = b.x() < right && b.x() + b.w() > left && b.y() < bottom && b.y() + b.h() > top;
		if (!overlaps) return b;
		int x = left - GAP - b.w();
		return x < 0 ? b : new HudLayout.Box(x, b.y(), b.w(), b.h());
	}

	/**
	 * The pixels a top-anchored panel at {@code y} has for its rows above the sidebar ({@code chrome}: its padding and
	 * title), or -1 when it should not be cut at all: it starts at or below the sidebar's top, or there is no room even
	 * for the "+N more" row ({@code moreHeight}), so a cut would only leave its title and "+N more" on the sidebar.
	 */
	public int roomAbove(int y, int chrome, int moreHeight) {
		if (y >= top) return -1;
		int available = top - GAP - y - chrome;
		return available < moreHeight ? -1 : available;
	}

	/**
	 * How many of the rows ({@code rowHeights}, top to bottom) to keep in {@code available} pixels: all when they fit,
	 * else as many as fit together with a "+N more" row of {@code moreHeight} (possibly none).
	 */
	public static int rowsToKeep(int[] rowHeights, int available, int moreHeight) {
		int total = 0;
		for (int h : rowHeights) total += h;
		if (total <= available) return rowHeights.length;
		int used = moreHeight, k = 0;
		while (k < rowHeights.length && used + rowHeights[k] <= available) used += rowHeights[k++];
		return k;
	}
}
