package net.mage.cubewheel.hud;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Places HUD panels in a screen corner plus an offset. Panels sharing a corner stack away from it (down from
 * a top corner, up from a bottom one) with a {@link #GAP}, so they never overlap each other; {@link #reserve}
 * keeps them clear of something already drawn there (the tracker HUD at the top right). One instance per
 * frame. Pure: no Minecraft/Fabric imports.
 */
public final class HudLayout {
	public static final int GAP = 3;
	/** {@link Corner#parse} results by spelling. */
	private static final Map<String, Corner> PARSED = new java.util.concurrent.ConcurrentHashMap<>();

	public enum Corner {
		TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT,
		/** Centred above the hotbar (its offset Y clears the hotbar, hearts and armour); offset X nudges it right. */
		BOTTOM_CENTER,
		/** Exactly where it was dragged to: x/y are its top-left corner in GUI pixels; it stacks with nothing. */
		CUSTOM;

		/** "top_left", "Top-Left", "top left" ...; anything unknown is TOP_LEFT. */
		public static Corner parse(String s) {
			if (s == null) return TOP_LEFT;
			// Every panel's position is parsed every frame; the config holds only a few spellings.
			Corner known = PARSED.get(s);
			if (known != null) return known;
			Corner c = parseUncached(s);
			if (PARSED.size() < 64) PARSED.put(s, c);
			return c;
		}

		private static Corner parseUncached(String s) {
			String k = s.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
			for (Corner c : values()) {
				if (c.name().equals(k)) return c;
			}
			return TOP_LEFT;
		}

		/** The config spelling ("top_left"). */
		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		boolean top() {
			return this == TOP_LEFT || this == TOP_RIGHT;
		}

		boolean left() {
			return this == TOP_LEFT || this == BOTTOM_LEFT;
		}
	}

	/** Top-left corner and size of a placed panel. */
	public record Box(int x, int y, int w, int h) {}

	/** Which vertical screen line a dragged panel's x is measured from. */
	public enum AnchorX {
		/** x: the panel's left edge from the screen's left edge. */
		LEFT,
		/** x: the panel's centre from the screen's centre (negative = left of it). */
		CENTER,
		/** x: the panel's right edge from the screen's right edge. */
		RIGHT
	}

	/** Which horizontal screen line a dragged panel's y is measured from. */
	public enum AnchorY {
		/** y: the panel's top from the screen's top. */
		TOP,
		/** y: the panel's top from the screen's middle (negative = above it), as the scoreboard sidebar is centred. */
		MIDDLE,
		/** y: the panel's bottom from the screen's bottom. */
		BOTTOM
	}

	/**
	 * What a dragged ({@link Corner#CUSTOM}) panel's x/y are measured from. Saved positions used to be plain top-left
	 * GUI pixels, which land somewhere else at every GUI scale while everything around them (sidebar, hotbar, chat,
	 * minimap) sticks to an edge (Michael 2026-12-18: "at different gui levels the layout gets whack"). Such a position
	 * reads as {@link #LEGACY}, which places it exactly as before, and is re-anchored the first time it is drawn.
	 */
	public record Anchor(AnchorX x, AnchorY y) {
		public static final Anchor LEGACY = new Anchor(AnchorX.LEFT, AnchorY.TOP);

		/** The anchor saved as {@code ax}/{@code ay} ("left", "middle" ...); missing or unknown halves read as LEGACY's. */
		public static Anchor parse(String ax, String ay) {
			return new Anchor(parseX(ax), parseY(ay));
		}

		/** True when both halves are saved spellings, i.e. the position was anchored (not a legacy top-left one). */
		public static boolean saved(String ax, String ay) {
			return known(AnchorX.values(), ax) && known(AnchorY.values(), ay);
		}

		static AnchorX parseX(String s) {
			for (AnchorX a : AnchorX.values()) if (a.name().equalsIgnoreCase(s == null ? "" : s.trim())) return a;
			return AnchorX.LEFT;
		}

		static AnchorY parseY(String s) {
			for (AnchorY a : AnchorY.values()) if (a.name().equalsIgnoreCase(s == null ? "" : s.trim())) return a;
			return AnchorY.TOP;
		}

		private static boolean known(Enum<?>[] values, String s) {
			if (s == null) return false;
			for (Enum<?> e : values) if (e.name().equalsIgnoreCase(s.trim())) return true;
			return false;
		}

		/** The config spelling of the x half ("left"). */
		public String xId() {
			return x.name().toLowerCase(Locale.ROOT);
		}

		/** The config spelling of the y half ("top"). */
		public String yId() {
			return y.name().toLowerCase(Locale.ROOT);
		}
	}

	/** A dragged panel's position: its anchor and the offsets from it. */
	public record Anchored(Anchor anchor, int x, int y) {}

	/**
	 * The anchor nearest to {@code b} on a {@code screenW} x {@code screenH} screen (by which third its centre is in,
	 * across and down) and the offsets that put it back exactly at {@code b} there: {@link #placeCustom} of the result
	 * on the same screen gives {@code b}.
	 */
	public static Anchored anchor(Box b, int screenW, int screenH) {
		int cx = b.x() + b.w() / 2, cy = b.y() + b.h() / 2;
		AnchorX ax = cx * 3 < screenW ? AnchorX.LEFT : cx * 3 >= 2 * screenW ? AnchorX.RIGHT : AnchorX.CENTER;
		AnchorY ay = cy * 3 < screenH ? AnchorY.TOP : cy * 3 >= 2 * screenH ? AnchorY.BOTTOM : AnchorY.MIDDLE;
		int x = switch (ax) {
			case LEFT -> b.x();
			case CENTER -> b.x() - (screenW - b.w()) / 2;
			case RIGHT -> screenW - b.x() - b.w();
		};
		int y = switch (ay) {
			case TOP -> b.y();
			case MIDDLE -> b.y() - screenH / 2;
			case BOTTOM -> screenH - b.y() - b.h();
		};
		return new Anchored(new Anchor(ax, ay), x, y);
	}

	/** Where a dragged w x h panel at {@code offX}/{@code offY} from {@code anchor} goes, kept on screen; it stacks with nothing. */
	public Box placeCustom(Anchor anchor, int offX, int offY, int w, int h) {
		Anchor a = anchor == null ? Anchor.LEGACY : anchor;
		int x = switch (a.x()) {
			case LEFT -> offX;
			case CENTER -> (screenW - w) / 2 + offX;
			case RIGHT -> screenW - offX - w;
		};
		int y = switch (a.y()) {
			case TOP -> offY;
			case MIDDLE -> screenH / 2 + offY;
			case BOTTOM -> screenH - offY - h;
		};
		return new Box(clamp(x, 0, Math.max(0, screenW - w)), clamp(y, 0, Math.max(0, screenH - h)), w, h);
	}

	private final int screenW;
	private final int screenH;
	/** Per corner: distance from that corner's top/bottom edge already used by earlier panels. */
	private final Map<Corner, Integer> used = new EnumMap<>(Corner.class);

	public HudLayout(int screenW, int screenH) {
		this.screenW = screenW;
		this.screenH = screenH;
	}

	/** Marks the first {@code extent} pixels from the corner's top/bottom edge as taken. */
	public void reserve(Corner corner, int extent) {
		used.merge(corner, Math.max(0, extent), Math::max);
	}

	/** Places a w x h panel {@code offX}/{@code offY} from the corner, below/above earlier panels there. */
	public Box place(Corner corner, int offX, int offY, int w, int h) {
		return place(corner, offX, offY, w, h, true);
	}

	/** Where {@link #place} would put the panel, without taking the space. */
	public Box peek(Corner corner, int offX, int offY, int w, int h) {
		return place(corner, offX, offY, w, h, false);
	}

	private Box place(Corner corner, int offX, int offY, int w, int h, boolean take) {
		if (corner == Corner.CUSTOM) {
			return new Box(clamp(offX, 0, Math.max(0, screenW - w)), clamp(offY, 0, Math.max(0, screenH - h)), w, h);
		}
		int start = used.getOrDefault(corner, 0);
		int fromEdge = Math.max(Math.max(0, offY), start == 0 ? 0 : start + GAP);
		if (take) used.put(corner, fromEdge + h);
		int x = corner == Corner.BOTTOM_CENTER ? (screenW - w) / 2 + offX
				: corner.left() ? Math.max(0, offX) : screenW - Math.max(0, offX) - w;
		int y = corner.top() ? fromEdge : screenH - fromEdge - h;
		x = clamp(x, 0, Math.max(0, screenW - w));
		y = clamp(y, 0, Math.max(0, screenH - h));
		return new Box(x, y, w, h);
	}

	private static int clamp(int v, int lo, int hi) {
		return Math.max(lo, Math.min(hi, v));
	}
}
