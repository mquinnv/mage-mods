package net.mage.cubewheel.live;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.mage.cubewheel.config.WheelNode;

/**
 * Friends for the one-key teleport accept: the names a wheel's TPA slice sends "/tpa" to from its arc (VetaPhoenix79),
 * any case. Only a pending request from one of them is accepted by the key, and only theirs get a popup; nothing is
 * ever sent on its own. Pure: no Minecraft/Fabric imports.
 */
public final class TpaFriends {
	/** The keybind's name in the controls screen, used when it is unbound. */
	public static final String KEY_NAME = "Accept teleport request";

	private TpaFriends() {}

	/** Lower-case names from every TPA slice's "/tpa name" arc entries in {@code wheel}. */
	public static Set<String> of(List<WheelNode> wheel) {
		Set<String> out = new LinkedHashSet<>();
		if (wheel == null) return out;
		Deque<WheelNode> q = new ArrayDeque<>();
		for (WheelNode n : wheel) if (n != null) q.add(n);
		while (!q.isEmpty()) {
			WheelNode n = q.poll();
			if (n.children != null) for (WheelNode c : n.children) if (c != null) q.add(c);
			if (!n.isSlice() || !"tpa".equals(n.dynamic) || n.arc == null) continue;
			for (WheelNode a : n.arc) {
				String name = target(a == null ? null : a.command);
				if (name != null) out.add(name);
			}
		}
		return out;
	}

	/** "vetaphoenix79" from "/tpa VetaPhoenix79"; null for anything else. */
	static String target(String command) {
		if (command == null) return null;
		String[] w = command.trim().split("\\s+");
		if (w.length != 2 || !w[0].replaceFirst("^/", "").equalsIgnoreCase("tpa")) return null;
		return w[1].toLowerCase(Locale.ROOT);
	}

	/** True when {@code who} (a pending request's sender; null = none) is one of {@code friends}. */
	public static boolean isFriend(String who, Set<String> friends) {
		return who != null && friends != null && friends.contains(who.toLowerCase(Locale.ROOT));
	}

	/** The popup line: "VetaPhoenix79 wants to teleport · press [K]", or how to bind the key when it is unbound. */
	public static String notice(String who, String keyName) {
		return who + " wants to teleport · " + (keyName == null ? "bind " + KEY_NAME : "press [" + keyName + "]");
	}
}
