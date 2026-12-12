package net.mage.cubewheel.wheel;

import java.util.ArrayList;
import java.util.List;

/**
 * Where an arc's labels go while one of its entries has its depth-3 fan open, so no label is drawn over the fan.
 * Screen pixels; directions as in {@link RadialMath} (degrees, 0 = up, clockwise). A label's {@link Rect} is its
 * dark plate, as {@code RadialScreen.plated} draws it: the text starts at ({@link Rect#textX}, {@link Rect#textY}).
 *
 * <p>The parent's label normally sits on the outward side of its disc, which is exactly where its fan opens
 * (Michael 2026-12-12: "Morend" drawn over the Cursed Witch's cauldron). While the fan is open it moves inward, or
 * sideways where inward would run into the ring; the dimmed siblings' labels are left out where they would cross
 * the fan; and the fan's own labels step outward along their direction rather than overlap one another.
 */
public final class LabelPlacer {
	private LabelPlacer() {}

	/** How far an icon reaches from its centre, for collisions (the 16-pixel item plus a little air). */
	public static final int ICON_REACH = 10;

	/** A screen rectangle, x1 and y1 exclusive. */
	public record Rect(int x0, int y0, int x1, int y1) {
		public boolean intersects(Rect o) {
			return o != null && x0 < o.x1 && o.x0 < x1 && y0 < o.y1 && o.y0 < y1;
		}

		public Rect shift(int dx, int dy) {
			return new Rect(x0 + dx, y0 + dy, x1 + dx, y1 + dy);
		}

		public int textX() {
			return x0 + 2;
		}

		public int textY() {
			return y0 + 1;
		}

		/** The square an icon centred on ({@code x}, {@code y}) covers. */
		public static Rect icon(int x, int y) {
			return new Rect(x - ICON_REACH, y - ICON_REACH, x + ICON_REACH, y + ICON_REACH);
		}
	}

	/** One label's geometry: the disc it belongs to, the way it faces, its text width. */
	public record Spec(int x, int y, double direction, int width) {}

	/**
	 * The plate of a {@code width} by {@code lineHeight} label beside a disc at ({@code x}, {@code y}) on the side
	 * {@code direction} points to, {@code reach} from its centre (as {@code RadialScreen.radialLabel} places it).
	 */
	public static Rect beside(int x, int y, double direction, int width, int lineHeight, int reach, double sideways) {
		double[] d = RadialMath.offset(direction, 1);
		int lx = d[0] > sideways ? x + reach : d[0] < -sideways ? x - reach - width : x - width / 2;
		int ly = d[1] > sideways ? y + reach - 4 : d[1] < -sideways ? y - reach - lineHeight + 4 : y - lineHeight / 2;
		return new Rect(lx - 2, ly - 1, lx + width + 1, ly + lineHeight);
	}

	public static Rect beside(Spec s, int lineHeight, int reach, double sideways) {
		return beside(s.x(), s.y(), s.direction(), s.width(), lineHeight, reach, sideways);
	}

	/** True when {@code r} meets any of {@code obstacles}. */
	public static boolean hits(Rect r, List<Rect> obstacles) {
		for (Rect o : obstacles) if (r.intersects(o)) return true;
		return false;
	}

	/** True when part of {@code r} is closer than {@code radius} to ({@code cx}, {@code cy}): over the ring. */
	public static boolean overRing(Rect r, int cx, int cy, double radius) {
		double nx = Math.max(r.x0(), Math.min(cx, r.x1() - 1));
		double ny = Math.max(r.y0(), Math.min(cy, r.y1() - 1));
		return Math.hypot(nx - cx, ny - cy) < radius;
	}

	/**
	 * The parent's label while its fan is open: inward (toward the wheel's centre), else beside its disc on either
	 * side along the arc, the first that clears the fan ({@code fan}: its icons and labels) and the ring (everything
	 * within {@code ringEdge} of the centre), preferring one that also clears {@code soft} (the dimmed siblings'
	 * dots). With none clear of both, the first clear of the fan; failing that, inward.
	 */
	public static Rect parent(Spec s, int lineHeight, int reach, double sideways, int cx, int cy, double ringEdge,
			List<Rect> fan, List<Rect> soft) {
		List<Rect> candidates = List.of(
				beside(s.x(), s.y(), s.direction() + 180, s.width(), lineHeight, reach, sideways),
				beside(s.x(), s.y(), s.direction() + 90, s.width(), lineHeight, reach, sideways),
				beside(s.x(), s.y(), s.direction() - 90, s.width(), lineHeight, reach, sideways));
		for (Rect c : candidates) if (!hits(c, fan) && !overRing(c, cx, cy, ringEdge) && !hits(c, soft)) return c;
		for (Rect c : candidates) if (!hits(c, fan) && !overRing(c, cx, cy, ringEdge)) return c;
		for (Rect c : candidates) if (!hits(c, fan)) return c;
		return candidates.get(0);
	}

	/**
	 * The fan's own labels, each beside its icon; one that meets an earlier one, {@code fixed} (e.g. the parent's
	 * label) or another fan icon steps outward along its direction, {@code step} pixels at a time, at most
	 * {@code maxSteps} times (then it stays where the last step put it).
	 */
	public static Rect[] fan(List<Spec> fan, int lineHeight, int reach, double sideways, List<Rect> fixed, int step, int maxSteps) {
		Rect[] out = new Rect[fan.size()];
		List<Rect> taken = new ArrayList<>(fixed);
		for (int j = 0; j < fan.size(); j++) {
			Spec s = fan.get(j);
			List<Rect> avoid = new ArrayList<>(taken);
			for (int k = 0; k < fan.size(); k++) if (k != j) avoid.add(Rect.icon(fan.get(k).x(), fan.get(k).y()));
			Rect r = beside(s, lineHeight, reach, sideways);
			double[] d = RadialMath.offset(s.direction(), 1);
			for (int n = 1; n <= maxSteps && hits(r, avoid); n++) {
				r = beside(s, lineHeight, reach, sideways)
						.shift((int) Math.round(d[0] * step * n), (int) Math.round(d[1] * step * n));
			}
			out[j] = r;
			taken.add(r);
		}
		return out;
	}

	/** A dimmed sibling's label where it clears {@code obstacles}; null where it would cross them (its dot stays). */
	public static Rect sibling(Spec s, int lineHeight, int reach, double sideways, List<Rect> obstacles) {
		Rect r = beside(s, lineHeight, reach, sideways);
		return hits(r, obstacles) ? null : r;
	}
}
