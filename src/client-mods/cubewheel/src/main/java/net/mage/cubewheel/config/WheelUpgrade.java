package net.mage.cubewheel.config;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

/**
 * The version 3 wheel upgrade: the old wheel is replaced by the new default, and every command leaf whose
 * command the new default does not have anywhere (i.e. one you added yourself) is kept, appended under
 * More › Custom. Best effort: rings you made are flattened to their leaves. Pure: no Minecraft/Fabric imports.
 */
public final class WheelUpgrade {
	/** Entries per ring; more moved leaves are split into "Custom 1", "Custom 2", ... inside Custom. */
	static final int RING_MAX = 8;
	public static final String CUSTOM = "Custom";
	/**
	 * Commands earlier defaults had and the current one dropped on purpose (2026-10-02: Travel is just Teleporter
	 * and Back; 2026-10-08: the Tangleroot warp is singular, "/warp tangleroots" was the default's own misspelling).
	 * They are not "yours", so the upgrade does not carry them into More > Custom.
	 */
	static final Set<String> RETIRED = Set.of("/spawn", "/rtp", "/warp", "/warp tangleroots");

	/** The upgraded wheel and the leaves moved into More › Custom, as "Label (/command)". */
	public record Result(List<WheelNode> wheel, List<String> moved) {}

	private WheelUpgrade() {}

	/**
	 * Commands earlier Skyblock defaults had and the version 19 one dropped on purpose: the plural Tangleroot warp (the
	 * server's is singular, as on Survival) and "/is quests" (unverified: Island Team Quests open from the /jobs hub, so
	 * Quests is now /jobs plus a click on that button). Also the old More › Progress "Jobs" leaf: /jobs is still a
	 * command you may want, so only that exact default leaf (label "Jobs") is retired, written "Label\tcommand"; a
	 * /jobs leaf of your own under another label is still carried into Custom.
	 */
	static final Set<String> RETIRED_SKYBLOCK = Set.of("/warp tangleroots", "/is quests", "Jobs\t/jobs");

	public static Result upgrade(List<WheelNode> old) {
		return upgrade(old, V19Defaults.survival(), RETIRED);
	}

	/**
	 * {@code wheel} (a fresh default) with every command leaf of {@code old} it lacks (and that is not {@code retired})
	 * appended under More › Custom. Leaves are compared by command and follow-up clicks together ({@link #entryKey}).
	 */
	static Result upgrade(List<WheelNode> old, List<WheelNode> wheel, Set<String> retired) {
		Set<String> known = new HashSet<>();
		for (WheelNode n : walk(wheel)) if (n.command != null) known.add(entryKey(n));
		for (String c : retired) {
			int tab = c.indexOf('\t');
			known.add(tab < 0 ? key(c) : retiredLeaf(c.substring(0, tab), key(c.substring(tab + 1))));
		}
		Map<String, WheelNode> keep = new LinkedHashMap<>();
		if (old != null) {
			for (WheelNode n : walk(old)) {
				if (n.command == null || n.command.isBlank() || n.label == null || n.label.isBlank()) continue;
				String k = entryKey(n);
				if (known.contains(k) || keep.containsKey(k) || known.contains(retiredLeaf(n.label, k))) continue;
				WheelNode leaf = WheelNode.leaf(n.label, n.icon, n.command);
				if (n.thenClick != null && !n.thenClick.isEmpty()) leaf.thenClick = new ArrayList<>(n.thenClick);
				keep.put(k, leaf);
			}
		}
		List<String> moved = new ArrayList<>();
		for (WheelNode n : keep.values()) moved.add(n.label + " (" + n.command.trim() + ")");
		if (!keep.isEmpty()) more(wheel).children.add(custom(new ArrayList<>(keep.values())));
		return new Result(wheel, moved);
	}

	private static WheelNode custom(List<WheelNode> leaves) {
		WheelNode ring = WheelNode.ring(CUSTOM, "minecraft:name_tag");
		if (leaves.size() <= RING_MAX) {
			ring.children.addAll(leaves);
			return ring;
		}
		for (int i = 0; i < leaves.size(); i += RING_MAX) {
			WheelNode part = WheelNode.ring(CUSTOM + " " + (i / RING_MAX + 1), "minecraft:name_tag");
			part.children.addAll(leaves.subList(i, Math.min(leaves.size(), i + RING_MAX)));
			ring.children.add(part);
		}
		return ring;
	}

	private static WheelNode more(List<WheelNode> wheel) {
		for (WheelNode n : wheel) if (DefaultConfig.MORE.equals(n.label) && n.isRing()) return n;
		WheelNode more = WheelNode.ring(DefaultConfig.MORE, "minecraft:chest");
		wheel.add(more);
		return more;
	}

	/**
	 * The version 6 upgrade (2026-10-03): entries that stuck out past their slice (outer tiers) move into the
	 * slice's arc, in order, after any arc entries it already had. Your own chains are kept, just shown as arcs.
	 * Returns true if anything changed.
	 */
	public static boolean chainsToArcs(List<WheelNode> wheel) {
		boolean changed = false;
		if (wheel == null) return false;
		for (WheelNode n : walk(wheel)) {
			if (n.outer == null) continue;
			List<WheelNode> arc = n.arc == null ? new ArrayList<>() : new ArrayList<>(n.arc);
			for (WheelNode o = n.outer; o != null; ) {
				WheelNode next = o.outer;
				o.outer = null;
				arc.add(o);
				o = next;
			}
			n.outer = null;
			n.arc = arc;
			changed = true;
		}
		return changed;
	}

	/**
	 * The version 10 upgrade (2026-10-08): an Isles slice that is a command leaf (the /isles menu, with the isle warps
	 * as its arc) becomes {@link V19Defaults#isles()}, a ring of the isles each with the places under it. Isle
	 * warps you added to the old arc that the ring lacks are kept, appended to the ring. Returns true if anything
	 * changed.
	 */
	public static boolean islesRing(List<WheelNode> wheel) {
		if (wheel == null) return false;
		boolean changed = false;
		List<List<WheelNode>> lists = new ArrayList<>();
		lists.add(wheel);
		for (WheelNode n : walk(wheel)) if (n.children != null) lists.add(n.children);
		for (List<WheelNode> list : lists) {
			for (int i = 0; i < list.size(); i++) {
				WheelNode n = list.get(i);
				// A bare /isles leaf (no arc) is left alone: the arc was removed on purpose, and the ring holds one itself.
				if (n == null || n.command == null || !key(n.command).equals("isles") || n.arc == null || n.arc.isEmpty()) continue;
				WheelNode ring = V19Defaults.isles();
				Set<String> known = new HashSet<>();
				for (WheelNode k : walk(List.of(ring))) if (k.command != null) known.add(key(k.command));
				if (n.arc != null) {
					tanglerootSingular(n.arc); // so the old "Tangleroots" entry is the ring's, not kept as an extra
					for (WheelNode a : n.arc) {
						if (a != null && a.command != null && known.add(key(a.command))) ring.children.add(a);
					}
				}
				list.set(i, ring);
				changed = true;
			}
		}
		return changed;
	}

	/**
	 * Version 11 (2026-10-08, "we need at least the pond on sandara"): every isle in an Isles ring gains the places
	 * {@link V19Defaults#isles()} lists under that isle (matched by the isle's warp) that its arc lacks (matched by
	 * command), appended; places of your own and your order are kept. Returns true if anything changed.
	 */
	public static boolean isleArcs(List<WheelNode> wheel) {
		if (wheel == null) return false;
		boolean changed = false;
		Map<String, WheelNode> defaults = new LinkedHashMap<>();
		for (WheelNode d : V19Defaults.isles().children) if (d.command != null) defaults.put(key(d.command), d);
		for (WheelNode ring : walk(wheel)) {
			if (ring.children == null || ring.dynamic != null || !"Isles".equalsIgnoreCase(ring.label == null ? "" : ring.label)) continue;
			for (WheelNode isle : ring.children) {
				if (isle == null || isle.command == null) continue;
				WheelNode d = defaults.get(key(isle.command));
				if (d == null || d.arc == null) continue;
				Set<String> has = new HashSet<>();
				if (isle.arc != null) for (WheelNode a : isle.arc) if (a != null && a.command != null) has.add(key(a.command));
				for (WheelNode place : d.arc) {
					if (place.command == null || !has.add(key(place.command))) continue;
					if (isle.arc == null) isle.arc = new ArrayList<>();
					isle.arc.add(WheelNode.leaf(place.label, place.icon, place.command));
					changed = true;
				}
			}
		}
		return changed;
	}

	/**
	 * Version 14 (2026-11-04, "the one under sandara should go to sandarapond"): under the Sandara isle of an Isles
	 * ring, "/warp pond" (the main Mana Pond, which keeps its own entry under More › Warps › Server warps) becomes
	 * "/warp sandarapond", and the old default label "Mana Pond" becomes "Sandara Pond". When that arc already has
	 * "/warp sandarapond" (an earlier upgrade appended it) the old entry is dropped instead. Returns true if anything
	 * changed.
	 */
	public static boolean sandaraPond(List<WheelNode> wheel) {
		if (wheel == null) return false;
		boolean changed = false;
		for (WheelNode ring : walk(wheel)) {
			if (ring.children == null || ring.dynamic != null || !"Isles".equalsIgnoreCase(ring.label == null ? "" : ring.label)) continue;
			for (WheelNode isle : ring.children) {
				if (isle == null || isle.command == null || isle.arc == null || !key(isle.command).equals("warp sandara")) continue;
				boolean has = false;
				for (WheelNode a : isle.arc) if (a != null && a.command != null && key(a.command).equals("warp sandarapond")) has = true;
				for (java.util.Iterator<WheelNode> it = isle.arc.iterator(); it.hasNext(); ) {
					WheelNode a = it.next();
					if (a == null || a.command == null || !key(a.command).equals("warp pond")) continue;
					if (has) {
						it.remove();
					} else {
						a.command = "/warp sandarapond";
						if ("Mana Pond".equals(a.label)) a.label = "Sandara Pond";
						has = true;
					}
					changed = true;
				}
			}
		}
		return changed;
	}

	/**
	 * Also version 10: the Tangleroot warp is singular on the server ("Mini Boss at /warp tangleroot"); every
	 * "/warp tangleroots" becomes "/warp tangleroot", and a "Tangleroots" label on it "Tangleroot". Returns true if
	 * anything changed.
	 */
	public static boolean tanglerootSingular(List<WheelNode> wheel) {
		if (wheel == null) return false;
		boolean changed = false;
		for (WheelNode n : walk(wheel)) {
			if (n.command == null || !key(n.command).equals("warp tangleroots")) continue;
			n.command = "/warp tangleroot";
			if ("Tangleroots".equals(n.label)) n.label = "Tangleroot";
			changed = true;
		}
		return changed;
	}

	/**
	 * The version 13 upgrade (2026-10-30): the top-level Party quests slice becomes Party (/party), with Party quests
	 * first in its arc, ahead of what the arc already had. Returns true if anything changed.
	 */
	public static boolean partySlice(List<WheelNode> wheel) {
		if (wheel == null) return false;
		for (WheelNode n : wheel) {
			if (n == null || n.command == null || !key(n.command).equals("pquests")) continue;
			List<WheelNode> arc = new ArrayList<>();
			arc.add(WheelNode.leaf(n.label == null || n.label.isBlank() ? "Party quests" : n.label,
					n.icon == null ? "minecraft:writable_book" : n.icon, n.command));
			if (n.arc != null) for (WheelNode a : n.arc) if (a != null && !(a.command != null && key(a.command).equals("pquests"))) arc.add(a);
			n.label = "Party";
			n.icon = "minecraft:white_banner";
			n.command = "/party";
			n.arc = arc;
			return true;
		}
		return false;
	}

	/**
	 * The version 15 upgrade (2026-11-06): /craft on both wheels and /sell on Skyblock's. Survival's Craft joins the
	 * Heal slice's arc (Fly, Feed), or the end of the wheel without one; Skyblock's Sell and Craft become slices after
	 * Shop. Nothing is added for a command the wheel already runs anywhere. Returns the labels added.
	 */
	public static List<String> craftAndSell(List<WheelNode> wheel, boolean skyblock) {
		List<String> added = new ArrayList<>();
		if (wheel == null) return added;
		int at = afterShop(wheel);
		if (skyblock && !runs(wheel, "sell")) {
			wheel.add(at++, DefaultConfig.skyblockSellLeaf());
			added.add("Sell");
		} else if (skyblock && at < wheel.size() && isCommand(wheel.get(at), "sell")) {
			at++;
		}
		if (!runs(wheel, "craft")) {
			WheelNode heal = skyblock ? null : topLevel(wheel, "heal");
			if (heal != null) {
				if (heal.arc == null) heal.arc = new ArrayList<>();
				heal.arc.add(DefaultConfig.craftLeaf());
			} else {
				wheel.add(skyblock ? at : wheel.size(), DefaultConfig.craftLeaf());
			}
			added.add("Craft");
		}
		return added;
	}

	/**
	 * The version 16 upgrade (2026-11-06), Skyblock's wheel: a Heal slice (/heal) with Fly and Feed in its arc, as on
	 * Survival. A plain top-level Craft slice (version 15's) moves into that arc and Heal takes its place; otherwise
	 * Heal goes after Sell (or Shop). Fly, Feed or Craft that the wheel already runs elsewhere stay where they are.
	 * Nothing changes when the wheel already runs /heal. Returns true if anything changed.
	 */
	public static boolean skyblockHeal(List<WheelNode> wheel) {
		if (wheel == null || runs(wheel, "heal")) return false;
		int at = -1;
		for (int i = 0; i < wheel.size(); i++) {
			WheelNode n = wheel.get(i);
			if (isCommand(n, "craft") && (n.arc == null || n.arc.isEmpty()) && (n.children == null || n.children.isEmpty())
					&& n.dynamic == null) {
				wheel.remove(i); // Craft moves into Heal's arc
				at = i;
				break;
			}
		}
		WheelNode heal = WheelNode.leaf("Heal", "minecraft:golden_apple", "/heal");
		heal.arc = new ArrayList<>();
		for (WheelNode a : DefaultConfig.healArc()) if (!runs(wheel, key(a.command))) heal.arc.add(a);
		if (at < 0) {
			at = afterShop(wheel);
			if (at < wheel.size() && isCommand(wheel.get(at), "sell")) at++;
		}
		wheel.add(Math.min(at, wheel.size()), heal);
		return true;
	}

	/**
	 * The version 17 upgrade (2026-11-06), Skyblock's wheel: the island menu (/is) first in the Island slice's arc
	 * (the slice that runs /is go; a top-level slice before More without one), and a Boss event slice after Heal
	 * (else before More). Neither is added when the wheel already has it. Returns the labels added.
	 */
	public static List<String> skyblockBossAndIsland(List<WheelNode> wheel) {
		List<String> added = new ArrayList<>();
		if (wheel == null) return added;
		if (!runs(wheel, "is")) {
			WheelNode island = topLevel(wheel, "is go");
			if (island != null) {
				if (island.arc == null) island.arc = new ArrayList<>();
				island.arc.add(0, DefaultConfig.islandMenuLeaf());
			} else {
				wheel.add(beforeMore(wheel), DefaultConfig.islandMenuLeaf());
			}
			added.add("Island menu");
		}
		boolean hasBoss = false;
		for (WheelNode n : walk(wheel)) hasBoss |= n.isSlice() && "boss".equals(n.dynamic);
		if (!hasBoss) {
			int at = beforeMore(wheel);
			for (int i = 0; i < wheel.size(); i++) if (isCommand(wheel.get(i), "heal")) at = i + 1;
			wheel.add(at, DefaultConfig.bossSlice());
			added.add("Boss event");
		}
		return added;
	}

	/**
	 * The version 19 upgrade (2026-12-12), Survival's wheel: a top-level Heal slice (a /heal leaf) becomes the Commands
	 * bar, its arc Heal, Fly, Feed, Craft followed by any other entries its arc had. Heal keeps your label and icon.
	 * Returns true if anything changed.
	 */
	public static boolean commandsBar(List<WheelNode> wheel) {
		if (wheel == null) return false;
		for (int i = 0; i < wheel.size(); i++) {
			WheelNode n = wheel.get(i);
			if (!isCommand(n, "heal") || n.dynamic != null || n.children != null || n.bar) continue;
			WheelNode bar = DefaultConfig.commandsBar();
			WheelNode heal = bar.arc.get(0);
			if (n.label != null && !n.label.isBlank()) heal.label = n.label;
			if (n.icon != null) heal.icon = n.icon;
			Set<String> has = new HashSet<>();
			for (WheelNode a : bar.arc) has.add(key(a.command));
			if (n.arc != null) for (WheelNode a : n.arc) if (a != null && a.command != null && has.add(key(a.command))) bar.arc.add(a);
			wheel.set(i, bar);
			return true;
		}
		return false;
	}

	/**
	 * The version 19 upgrade (2026-12-12), Skyblock's wheel: rebuilt as the new default, slot for slot like Survival's
	 * ({@link DefaultConfig#skyblockWheel}); command entries you added that it lacks are kept under More › Custom, as in
	 * version 3. The Skyblock TPA slice takes the friends in Survival's TPA arc when it has none of its own.
	 */
	public static Result skyblockParity(List<WheelNode> old, List<WheelNode> survival) {
		Result r = upgrade(old, V19Defaults.skyblock(), RETIRED_SKYBLOCK);
		copyTpaFriends(survival, r.wheel());
		return r;
	}

	/**
	 * The version 20 rebuild of one wheel: {@code fresh} (the new default) with what is yours carried over from
	 * {@code old}. Your TPA friends (the TPA slice's arc), the Commands bar's arc and your pinned homes stay where they
	 * were. Every other command leaf of yours, one the new defaults and the version 19 ones ({@code previous}) do not
	 * have (compared by command and follow-up clicks, {@link #entryKey}), goes to a top-level "Custom" ring at the end
	 * (split into rings of eight), which is there only when something went into it. {@code old} null: just
	 * {@code fresh}.
	 */
	public static Result rebuild(List<WheelNode> old, List<WheelNode> fresh, List<WheelNode> previous) {
		if (old == null) return new Result(fresh, List.of());
		java.util.Set<WheelNode> carried = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
		com.google.gson.Gson gson = new com.google.gson.Gson();
		WheelNode oldTpa = tpaSlice(old), newTpa = tpaSlice(fresh);
		if (oldTpa != null && oldTpa.arc != null && newTpa != null) {
			newTpa.arc = copies(gson, oldTpa.arc);
			carried.addAll(walk(oldTpa.arc));
		}
		WheelNode oldBar = topBar(old), newBar = topBar(fresh);
		if (oldBar != null && oldBar.arc != null && !oldBar.arc.isEmpty() && newBar != null) {
			newBar.arc = copies(gson, oldBar.arc);
			carried.addAll(walk(oldBar.arc));
		}
		WheelNode oldHomes = dynamicOf(old, "homes"), newHomes = dynamicOf(fresh, "homes");
		if (oldHomes != null && oldHomes.children != null && !oldHomes.children.isEmpty() && newHomes != null) {
			newHomes.children = copies(gson, oldHomes.children);
			carried.addAll(walk(oldHomes.children));
		}
		Set<String> known = new HashSet<>();
		for (WheelNode n : walk(fresh)) if (n.command != null) known.add(entryKey(n));
		for (WheelNode n : walk(previous)) if (n.command != null) known.add(entryKey(n));
		Map<String, WheelNode> keep = new LinkedHashMap<>();
		for (WheelNode n : walk(old)) {
			if (carried.contains(n) || n.command == null || n.command.isBlank() || n.label == null || n.label.isBlank()) continue;
			String k = entryKey(n);
			if (known.contains(k) || keep.containsKey(k)) continue;
			WheelNode leaf = WheelNode.leaf(n.label, n.icon, n.command);
			if (n.thenClick != null && !n.thenClick.isEmpty()) leaf.thenClick = new ArrayList<>(n.thenClick);
			keep.put(k, leaf);
		}
		List<String> moved = new ArrayList<>();
		for (WheelNode n : keep.values()) moved.add(n.label + " (" + n.command.trim() + ")");
		if (!keep.isEmpty()) fresh.add(custom(new ArrayList<>(keep.values())));
		return new Result(fresh, moved);
	}

	private static List<WheelNode> copies(com.google.gson.Gson gson, List<WheelNode> nodes) {
		List<WheelNode> out = new ArrayList<>();
		for (WheelNode a : nodes) if (a != null) out.add(gson.fromJson(gson.toJson(a), WheelNode.class));
		return out;
	}

	private static WheelNode topBar(List<WheelNode> wheel) {
		for (WheelNode n : wheel) if (n != null && n.isBar()) return n;
		return null;
	}

	private static WheelNode dynamicOf(List<WheelNode> wheel, String source) {
		for (WheelNode n : wheel) if (n != null && source.equals(n.dynamic)) return n;
		return null;
	}

	/** Copies the arc of {@code from}'s top-level TPA slice onto {@code to}'s when that has none; true if it did. */
	static boolean copyTpaFriends(List<WheelNode> from, List<WheelNode> to) {
		WheelNode src = tpaSlice(from), dst = tpaSlice(to);
		if (src == null || dst == null || src.arc == null || src.arc.isEmpty() || dst.arc != null && !dst.arc.isEmpty()) return false;
		com.google.gson.Gson gson = new com.google.gson.Gson();
		dst.arc = new ArrayList<>();
		for (WheelNode a : src.arc) if (a != null) dst.arc.add(gson.fromJson(gson.toJson(a), WheelNode.class));
		return true;
	}

	private static WheelNode tpaSlice(List<WheelNode> wheel) {
		if (wheel == null) return null;
		for (WheelNode n : wheel) if (n != null && n.isSlice() && "tpa".equals(n.dynamic)) return n;
		return null;
	}

	private static int beforeMore(List<WheelNode> wheel) {
		for (int i = 0; i < wheel.size(); i++) {
			if (wheel.get(i) != null && DefaultConfig.MORE.equals(wheel.get(i).label)) return i;
		}
		return wheel.size();
	}

	private static boolean isCommand(WheelNode n, String command) {
		return n != null && n.command != null && key(n.command).equals(command);
	}

	private static boolean runs(List<WheelNode> wheel, String command) {
		for (WheelNode n : walk(wheel)) if (isCommand(n, command)) return true;
		return false;
	}

	private static WheelNode topLevel(List<WheelNode> wheel, String command) {
		for (WheelNode n : wheel) if (isCommand(n, command)) return n;
		return null;
	}

	/** The index just after the top-level Shop slice, else just before More, else the end. */
	private static int afterShop(List<WheelNode> wheel) {
		for (int i = 0; i < wheel.size(); i++) if (isCommand(wheel.get(i), "shop")) return i + 1;
		for (int i = 0; i < wheel.size(); i++) {
			if (wheel.get(i) != null && DefaultConfig.MORE.equals(wheel.get(i).label)) return i;
		}
		return wheel.size();
	}

	/** Every node of the tree: rings' and dynamic nodes' children and slices' outer tiers included. */
	static List<WheelNode> walk(List<WheelNode> roots) {
		List<WheelNode> out = new ArrayList<>();
		Deque<WheelNode> q = new ArrayDeque<>();
		for (WheelNode n : roots) if (n != null) q.add(n);
		while (!q.isEmpty()) {
			WheelNode n = q.poll();
			out.add(n);
			if (n.children != null) for (WheelNode c : n.children) if (c != null) q.add(c);
			if (n.outer != null) q.add(n.outer); // a slice's outer tiers count as part of the tree
			if (n.arc != null) for (WheelNode a : n.arc) if (a != null) q.add(a);
		}
		return out;
	}

	/**
	 * What an entry does: its command plus any follow-up clicks. "/jobs" alone and "/jobs" then "Island Team Quests"
	 * are different entries, so a plain /jobs leaf of yours is not taken for the default Island quests one.
	 */
	static String entryKey(WheelNode n) {
		String k = key(n.command);
		if (n.thenClick == null) return k;
		StringBuilder b = new StringBuilder(k);
		for (String step : n.thenClick) {
			if (step == null || step.isBlank()) continue;
			b.append(" \u203a ").append(step.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT));
		}
		return b.toString();
	}

	/** A retired default leaf known by its label as well as its command: only that leaf is dropped. */
	private static String retiredLeaf(String label, String key) {
		return "\t" + label.trim().toLowerCase(Locale.ROOT) + "\t" + key;
	}

	/** "/Warp  Crops " and "warp crops" are the same command. */
	static String key(String command) {
		String c = command.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
		return c.startsWith("/") ? c.substring(1) : c;
	}

	/**
	 * Version 21: the Bosses slice's boss warps move into the Boss event slice's arc and the Bosses slice goes, so
	 * "No boss" is no longer a dead slice (it sends {@code /warp Boss}, the old Bosses click). Only when the top
	 * level has both: a wheel where you removed either is left alone. Your edits to the Bosses arc (or ring) come
	 * along; a click of your own on it (not /warp Boss) becomes the first arc entry. True when it moved.
	 */
	public static boolean bossesIntoBossSlice(List<WheelNode> wheel) {
		if (wheel == null) return false;
		WheelNode boss = null, bosses = null;
		for (WheelNode n : wheel) {
			if (n == null) continue;
			if (boss == null && n.isSlice() && "boss".equals(n.dynamic)) boss = n;
			else if (bosses == null && !n.isSlice() && isBosses(n)) bosses = n;
		}
		if (boss == null || bosses == null) return false;
		List<WheelNode> moved = new ArrayList<>();
		if (bosses.command != null && !bosses.command.trim().equalsIgnoreCase("/warp boss")) {
			moved.add(WheelNode.leaf(bosses.label, bosses.icon, bosses.command));
		}
		if (bosses.arc != null) moved.addAll(bosses.arc);
		else if (bosses.children != null) for (WheelNode c : bosses.children) if (c != null && c.isLeaf()) moved.add(c);
		List<WheelNode> arc = boss.arc == null ? new ArrayList<>() : new ArrayList<>(boss.arc);
		java.util.Set<String> have = new java.util.HashSet<>();
		for (WheelNode a : arc) have.add(entryKey(a));
		for (WheelNode m : moved) if (have.add(entryKey(m))) arc.add(m);
		boss.arc = arc.isEmpty() ? null : arc;
		wheel.remove(bosses);
		return true;
	}

	/** The Bosses slice: labelled "Bosses" or sending /warp Boss, with boss warps in an arc or ring. */
	private static boolean isBosses(WheelNode n) {
		boolean named = "Bosses".equalsIgnoreCase(n.label == null ? "" : n.label.trim())
				|| (n.command != null && n.command.trim().equalsIgnoreCase("/warp boss"));
		boolean holds = (n.arc != null && !n.arc.isEmpty()) || (n.isRing() && n.children != null && !n.children.isEmpty());
		return named && holds;
	}

	/**
	 * Version 22, Skyblock: the Team slice ({@code /is team} with an arc) stops being a slice. Its click becomes a Team
	 * entry in Island's arc ({@code /is go}), and so do its island entries (Island quests, any {@code /quests} or
	 * {@code /is ...} entry, and Templates). Prestige and Challenges go to Tasks' arc, each with its shop one band further,
	 * followed by anything else of yours from the Team arc, and the slot goes (with no Tasks slice the rest stays in
	 * the slot as Prestige). Only when the top level has
	 * both slices: a wheel where you removed either is left alone. True when it moved.
	 */
	public static boolean teamIntoIsland(List<WheelNode> wheel) {
		if (wheel == null) return false;
		WheelNode team = null, island = null;
		for (WheelNode n : wheel) {
			if (n == null || n.isSlice() || n.command == null) continue;
			if (team == null && isCommand(n, "is team") && n.arc != null && !n.arc.isEmpty()) team = n;
			else if (island == null && isCommand(n, "is go")) island = n;
		}
		if (team == null || island == null) return false;
		List<WheelNode> toIsland = new ArrayList<>();
		toIsland.add(WheelNode.leaf(team.label == null || team.label.isBlank() ? "Team" : team.label, team.icon, team.command));
		List<WheelNode> stay = new ArrayList<>();
		for (WheelNode a : team.arc) {
			if (a == null) continue;
			if (islandEntry(a)) toIsland.add(a);
			else stay.add(a);
		}
		List<WheelNode> arc = island.arc == null ? new ArrayList<>() : new ArrayList<>(island.arc);
		java.util.Set<String> have = new java.util.HashSet<>();
		for (WheelNode a : arc) if (a != null && a.command != null) have.add(entryKey(a));
		for (WheelNode m : toIsland) if (m.command == null || have.add(entryKey(m))) arc.add(m);
		island.arc = arc;
		int at = wheel.indexOf(team);
		WheelNode tasks = null;
		for (WheelNode n : wheel) if (n != null && !n.isSlice() && isCommand(n, "tasks")) { tasks = n; break; }
		if (tasks == null) {
			// No Tasks slice to take them: the slot keeps what is left, as Prestige.
			if (stay.isEmpty()) wheel.remove(at);
			else wheel.set(at, WheelNode.leaf("Prestige", "minecraft:nether_star", "/prestige").withArc(stay.toArray(new WheelNode[0])));
			return true;
		}
		// Prestige and Challenges go on Tasks' arc with their shops off them; anything else of yours follows them.
		WheelNode prestige = take(stay, "prestige"), prestigeShop = take(stay, "prestigeshop");
		WheelNode challenges = take(stay, "challenges"), challengeShop = take(stay, "challengeshop");
		List<WheelNode> onTasks = new ArrayList<>();
		if (prestige != null || prestigeShop != null) onTasks.add(withShop(prestige, prestigeShop, DefaultConfig.prestigeLeaf()));
		if (challenges != null || challengeShop != null) onTasks.add(withShop(challenges, challengeShop, DefaultConfig.challengesLeaf()));
		onTasks.addAll(stay);
		List<WheelNode> tarc = tasks.arc == null ? new ArrayList<>() : new ArrayList<>(tasks.arc);
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (WheelNode t : tarc) if (t != null && t.command != null) seen.add(entryKey(t));
		for (WheelNode m : onTasks) if (m.command == null || seen.add(entryKey(m))) tarc.add(m);
		tasks.arc = tarc.isEmpty() ? null : tarc;
		wheel.remove(at);
		return true;
	}

	/**
	 * Version 22, Skyblock: in the Shop slice's arc ({@code /shop}), Auction house goes to the middle (an arc is
	 * centred on its slice, so the middle entry is the nearest) with Kilton just before it; the others keep their
	 * order. True when the order changed.
	 */
	public static boolean shopAuctionInMiddle(List<WheelNode> wheel) {
		if (wheel == null) return false;
		WheelNode shop = topLevel(wheel, "shop");
		if (shop == null || shop.arc == null) return false;
		List<WheelNode> rest = new ArrayList<>(shop.arc);
		WheelNode ah = null, kilton = null;
		for (WheelNode n : rest) {
			if (ah == null && isCommand(n, "ah")) ah = n;
			else if (kilton == null && isCommand(n, "kilton")) kilton = n;
		}
		if (ah == null) return false;
		rest.remove(ah);
		if (kilton != null) rest.remove(kilton);
		int total = rest.size() + 1 + (kilton != null ? 1 : 0);
		int mid = (total - 1) / 2; // where Auction house ends up
		int before = kilton != null ? mid - 1 : mid; // entries of the rest before Kilton/Auction house
		before = Math.max(0, Math.min(before, rest.size()));
		List<WheelNode> out = new ArrayList<>(rest.subList(0, before));
		if (kilton != null) out.add(kilton);
		out.add(ah);
		out.addAll(rest.subList(before, rest.size()));
		boolean changed = !out.equals(shop.arc);
		shop.arc = out;
		return changed;
	}

	/**
	 * Version 22, both wheels: the Vaults slice loses the ender chest (ManaCube folded /ec into /pv) and gains the SVA
	 * vault ({@code /manavault}). On Skyblock ({@code skyblock}), whose Vaults click now opens /pv, the All vaults
	 * entry goes too, and the island vault moves there from Island's arc. Your other entries stay. True when it changed.
	 */
	public static boolean vaultsTidy(List<WheelNode> wheel, boolean skyblock) {
		if (wheel == null) return false;
		WheelNode vaults = dynamicOf(wheel, "vaults");
		if (vaults == null) return false;
		List<WheelNode> kids = vaults.children == null ? new ArrayList<>() : new ArrayList<>(vaults.children);
		int before = kids.size();
		boolean changed = kids.removeIf(n -> n != null && n.arc == null
				&& (isCommand(n, "ec") || isCommand(n, "echest") || isCommand(n, "enderchest") || (skyblock && isCommand(n, "pv"))));
		if (skyblock) {
			WheelNode island = topLevel(wheel, "is go");
			WheelNode islandVault = null;
			if (island != null && island.arc != null) {
				for (WheelNode a : island.arc) if (isCommand(a, "is vault") && a.arc == null) { islandVault = a; break; }
				if (islandVault != null) {
					List<WheelNode> arc = new ArrayList<>(island.arc);
					arc.remove(islandVault);
					island.arc = arc.isEmpty() ? null : arc;
					changed = true;
				}
			}
			boolean has = false;
			for (WheelNode n : kids) if (isCommand(n, "is vault")) has = true;
			if (!has && islandVault != null) { kids.add(0, islandVault); changed = true; }
		}
		boolean hasSva = false;
		for (WheelNode n : kids) if (isCommand(n, "manavault")) hasSva = true;
		if (!hasSva) { kids.add(DefaultConfig.svaVaultLeaf()); changed = true; }
		if (changed || kids.size() != before) vaults.children = kids;
		return changed;
	}

	/** Version 23: every /fly entry still showing the old default feather gets {@link DefaultConfig#FLY_ICON}. */
	static boolean flyElytra(List<WheelNode> wheel) {
		if (wheel == null) return false;
		boolean changed = false;
		for (WheelNode n : walk(wheel)) {
			if (!isCommand(n, "fly") || !"minecraft:feather".equals(n.icon)) continue;
			n.icon = DefaultConfig.FLY_ICON;
			changed = true;
		}
		return changed;
	}

	/** The first entry of {@code from} sending {@code command} (a key, no slash) with no arc of its own, removed. */
	private static WheelNode take(List<WheelNode> from, String command) {
		for (int i = 0; i < from.size(); i++) {
			WheelNode n = from.get(i);
			if (isCommand(n, command) && n.arc == null && n.thenClick == null) return from.remove(i);
		}
		return null;
	}

	/** {@code entry} (or the default when you had only its shop) with {@code shop} (when you kept it) one band further. */
	private static WheelNode withShop(WheelNode entry, WheelNode shop, WheelNode fallback) {
		WheelNode e = entry != null ? WheelNode.leaf(entry.label, entry.icon, entry.command) : WheelNode.leaf(fallback.label, fallback.icon, fallback.command);
		if (shop != null) e.arc = new ArrayList<>(List.of(shop));
		return e;
	}

	/** An entry that belongs with the island: island quests ({@code /quests}, {@code /jobs} with a click), an
	 * {@code /is} command, or an island template warp. */
	private static boolean islandEntry(WheelNode n) {
		if (n.command == null) return false;
		String k = key(n.command);
		return k.equals("quests") || (k.equals("jobs") && n.thenClick != null) || k.equals("is") || k.startsWith("is ")
				|| k.startsWith("warp island-");
	}
}
