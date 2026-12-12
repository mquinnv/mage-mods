package net.mage.cubewheel.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * One entry of the wheel: a command leaf, a ring of children, a dynamic list source, a dynamic slice (a
 * single entry whose label and command are live, e.g. "boss"), or a command bar ({@link #bar}).
 */
public final class WheelNode {
	/** Dynamic sources that fill a ring with generated entries. */
	public static final Set<String> RING_SOURCES = Set.of("homes", "vaults");
	/** Dynamic sources that are one live slice (label/command from a provider), never a ring. */
	public static final Set<String> SLICE_SOURCES = Set.of("boss", "tpa");

	public String label;
	public String icon;
	public String command;
	public List<WheelNode> children;
	public String dynamic;
	/**
	 * An optional second entry on the same slice, drawn just outside the ring: point further from the centre to
	 * take it (e.g. Crops on the ring, Spawners outside it). An outer entry may have its own outer, further out
	 * still (Sell menu → hand → all), up to {@link #MAX_OUTER} beyond the ring.
	 */
	public WheelNode outer;
	/**
	 * Optional entries fanned out in an arc just beyond the ring, centred on this slice, shown while it is hovered
	 * (e.g. the isle warps around Isles). Point along the arc to take one. Plain commands only.
	 */
	public List<WheelNode> arc;

	/** This node with {@code arc} as its arc entries; returns this for chaining. */
	public WheelNode withArc(WheelNode... arc) {
		this.arc = new java.util.ArrayList<>(List.of(arc));
		return this;
	}

	/**
	 * For a ring or live ring (e.g. Homes): while hovered, also fan its entries out as an arc beyond the ring, so one
	 * can be taken without opening the sub-ring. Clicking the slice itself still opens the sub-ring.
	 */
	public boolean asArc;

	/** This node with {@link #asArc} set; returns this for chaining. */
	public WheelNode shownAsArc() {
		this.asArc = true;
		return this;
	}

	/**
	 * A command bar (e.g. Commands: Heal, Fly, Feed, Craft): no command of its own; its {@link #arc} holds the
	 * commands. A click on the slice sends the arc entry last taken (pinned; the first one until then), and taking an
	 * arc entry sends it and pins it. See {@code net.mage.cubewheel.wheel.CommandBar}.
	 */
	public boolean bar;

	/**
	 * Follow-up clicks for a command entry: after its command, each name is clicked once in the next menu that opens
	 * (at most 3; e.g. Island quests: "/jobs" then "Island Team Quests"). Matched on the item's plain name, any case. A
	 * single string is read as a one-step list. See {@code net.mage.cubewheel.wheel.PendingClick}.
	 */
	@com.google.gson.annotations.JsonAdapter(StringOrList.class)
	public List<String> thenClick;

	/** This node with {@link #thenClick} set to {@code names}; returns this for chaining. */
	public WheelNode thenClicking(String... names) {
		this.thenClick = new ArrayList<>(List.of(names));
		return this;
	}

	/** True for a command bar ({@link #bar}) that is not a live source. */
	public boolean isBar() { return bar && dynamic == null; }

	/** A command bar labelled {@code label} whose arc is {@code commands}. */
	public static WheelNode bar(String label, String icon, WheelNode... commands) {
		WheelNode n = new WheelNode();
		n.label = label;
		n.icon = icon;
		n.bar = true;
		n.arc = new ArrayList<>(List.of(commands));
		return n;
	}

	/** Tiers beyond the ring a slice may have. */
	public static final int MAX_OUTER = 4;

	/** This node with {@code outer} as its outer entry; returns this for chaining. */
	public WheelNode withOuter(WheelNode outer) {
		this.outer = outer;
		return this;
	}

	public boolean isLeaf() { return command != null; }

	public boolean isRing() { return children != null && dynamic == null && command == null; }

	public boolean isDynamic() { return dynamic != null; }

	/** A live single slice ({@link #SLICE_SOURCES}): activating it never opens a ring. */
	public boolean isSlice() { return dynamic != null && SLICE_SOURCES.contains(dynamic); }

	/** A live single slice such as {@code {"label": "Boss event", "dynamic": "boss"}}. */
	public static WheelNode slice(String label, String icon, String source) {
		WheelNode n = new WheelNode();
		n.label = label;
		n.icon = icon;
		n.dynamic = source;
		return n;
	}

	public static WheelNode leaf(String label, String icon, String command) {
		WheelNode n = new WheelNode();
		n.label = label;
		n.icon = icon;
		n.command = command;
		return n;
	}

	public static WheelNode ring(String label, String icon, WheelNode... children) {
		WheelNode n = new WheelNode();
		n.label = label;
		n.icon = icon;
		n.children = new ArrayList<>(List.of(children));
		return n;
	}

	public static WheelNode dynamic(String label, String icon, String source, WheelNode... extras) {
		WheelNode n = new WheelNode();
		n.label = label;
		n.icon = icon;
		n.dynamic = source;
		n.children = new ArrayList<>(List.of(extras));
		return n;
	}
}
