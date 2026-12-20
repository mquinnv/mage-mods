package net.mage.cubewheel.hud;

import java.util.List;

/**
 * One small HUD panel: a gold title and coloured lines, drawn at a corner + offset (see {@link HudLayout}), with an
 * optional {@code grid} under the lines (null = none; the Status panel's info).
 * Pure: no Minecraft/Fabric imports.
 */
public record Panel(String title, List<Line> lines, HudLayout.Corner corner, int x, int y, Grid grid) {
	/** A panel of lines only. */
	public Panel(String title, List<Line> lines, HudLayout.Corner corner, int x, int y) {
		this(title, lines, corner, x, y, null);
	}

	/** This panel drawn at {@code corner} + ({@code x}, {@code y}); itself when it already is. */
	public Panel at(HudLayout.Corner corner, int x, int y) {
		return corner == this.corner && x == this.x && y == this.y ? this : new Panel(title, lines, corner, x, y, grid);
	}

	public static final int WHITE = 0xFFFFFFFF;
	public static final int YELLOW = 0xFFFFFF55;
	public static final int GRAY = 0xFFAAAAAA;
	public static final int GREEN = 0xFF55FF55;
	/** Entries you can work on right here (green is taken by done, yellow by nearly done). */
	public static final int CYAN = 0xFF55FFFF;

	/** How opaque a full progress bar behind a row gets (text stays readable on top). */
	static final int METER_ALPHA = 0xCC;

	/**
	 * The colour of a row's progress bar at {@code fraction}: one steady teal while under way, so only the bar's
	 * length tells how far along it is, and green once done (1). Still dark enough for white text on top. (It used to
	 * heat up to red near the goal, which read as a warning — Michael 2026-10-04; and it was too faint to notice,
	 * Michael 2026-10-08.)
	 */
	public static int meterColor(double fraction) {
		return fraction >= 1 ? argb(METER_ALPHA, 0x2E, 0x8B, 0x3E) : argb(METER_ALPHA, 0x23, 0x7E, 0x94);
	}

	/** Above this fraction a capacity gauge turns yellow. */
	static final double GAUGE_HIGH = 0.8;

	/**
	 * The colour of a capacity gauge (how full the inventory is) at {@code fraction}: green with room, yellow from
	 * {@link #GAUGE_HIGH}, red when full: here filling up is the thing to act on.
	 */
	public static int gaugeColor(double fraction) {
		if (fraction >= 1) return 0xFFFF5555;
		if (fraction >= GAUGE_HIGH) return 0xFFFFDD44;
		return 0xFF55CC55;
	}

	private static int argb(int a, int r, int g, int b) {
		return (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF);
	}

	/**
	 * Cells in aligned columns under a panel's lines, past a thin rule, with a thin divider between the columns (see
	 * {@link GridLayout}). {@code rows}: each a list of cells, left to right.
	 */
	public record Grid(List<List<Cell>> rows) {}

	/**
	 * One cell of a {@link Grid}: an optional small item ({@code icon}: an ItemStack; null = none) before its
	 * {@code text}, and pinned to the cell's right edge either a right part (an optional small {@code rightIcon} and
	 * {@code right}) or a light-level disc ({@code light} 0..15, see {@link LightDisc}; -1 = none).
	 */
	public record Cell(Object icon, String text, int color, Object rightIcon, String right, int rightColor, int light) {
		/** A text and its value at the cell's right edge. */
		public static Cell split(String text, String right, int color) {
			return new Cell(null, text, color, null, right, color, -1);
		}

		/** A text with a light-level disc at the cell's right edge ({@code level} clamped to 0..15). */
		public static Cell disc(String text, int color, int level) {
			return new Cell(null, text, color, null, "", color, Math.max(0, Math.min(15, level)));
		}
	}

	/**
	 * One picture ({@code icon}: an ItemStack, or the Identifier of a GUI sprite; null = none) and a few characters, in a row of pieces; with a
	 * thin {@code wear} bar (0..1, in {@code wearColor}; negative = none) at the foot of its picture, where Minecraft
	 * draws a durability bar.
	 */
	public record Piece(Object icon, String text, int color, double wear, int wearColor) {
		/** No wear bar. */
		public Piece(Object icon, String text, int color) {
			this(icon, text, color, -1, 0);
		}
	}

	/**
	 * A row: an optional short {@code tag} in its own coloured column, the {@code text}, and an optional
	 * {@code right} part aligned to the panel's right edge (so counts line up in a proportional font). A {@code loose}
	 * line takes the width the panel has without widening it, cut with "…" to fit.
	 */
	public record Line(String tag, int tagColor, String text, int color, String right, int rightColor, int accent,
			Object icon, double progress, List<Piece> pieces, double gauge, boolean loose, boolean tall) {
		/** No accent bar, no icon, no meter. */
		public Line(String tag, int tagColor, String text, int color, String right, int rightColor) {
			this(tag, tagColor, text, color, right, rightColor, 0, null, -1, List.of(), -1, false, false);
		}

		/** This line with a bar in {@code argb} along the panel's left edge (0 = none). */
		public Line withAccent(int argb) {
			return new Line(tag, tagColor, text, color, right, rightColor, argb, icon, progress, pieces, gauge, loose, tall);
		}

		/** This line with a small item picture before its text ({@code icon}: an ItemStack; null = none). */
		public Line withIcon(Object icon) {
			return new Line(tag, tagColor, text, color, right, rightColor, accent, icon, progress, pieces, gauge, loose, tall);
		}

		/** This line with a thin progress meter under it ({@code fraction} 0..1; negative = none). */
		public Line withProgress(double fraction) {
			return new Line(tag, tagColor, text, color, right, rightColor, accent, icon, fraction, pieces, gauge, loose, tall);
		}

		/**
		 * This line with a capacity gauge: a thin bar under the text, coloured by how full it is ({@link #gaugeColor};
		 * {@code fraction} 0..1; negative = none).
		 */
		public Line withGauge(double fraction) {
			return new Line(tag, tagColor, text, color, right, rightColor, accent, icon, progress, pieces, fraction, loose, tall);
		}

		/** This line not counted in the panel's width: it gets the width the rest makes, cut to fit. */
		public Line withLoose() {
			return new Line(tag, tagColor, text, color, right, rightColor, accent, icon, progress, pieces, gauge, true, tall);
		}

		/** This line twice a text row tall, its text centred: a big progress bar (the Focus panel). */
		public Line withTall() {
			return new Line(tag, tagColor, text, color, right, rightColor, accent, icon, progress, pieces, gauge, loose, true);
		}

		/** A row of small icon + text pieces side by side instead of the text (e.g. the Charms panel's charms). */
		public static Line pieces(List<Piece> pieces) {
			return new Line("", 0, "", WHITE, "", WHITE, 0, null, -1, List.copyOf(pieces), -1, false, false);
		}

		/** The right part in the text's colour. */
		public Line(String tag, int tagColor, String text, int color, String right) {
			this(tag, tagColor, text, color, right, color);
		}

		public Line(String text, int color) {
			this("", 0, text, color, "");
		}

		/** A name on the left and its value (a countdown) pinned to the panel's right edge. */
		public static Line split(String left, String right, int color) {
			return new Line("", 0, left, color, right);
		}
	}
}
