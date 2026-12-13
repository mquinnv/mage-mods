package net.mage.cubewheel.island;

import java.nio.file.Path;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.mage.cubewheel.CubeWheelClient;
import net.mage.cubewheel.SentCommands;
import net.mage.cubewheel.ServerGate;
import net.mage.cubewheel.sidebar.Gamemode;
import net.mage.cubewheel.wheel.SliceViews;
import net.minecraft.client.Minecraft;

/**
 * Skyblock's Island slice follows where you are (Michael 2026-12-12): off your island a click goes there
 * ({@code /is go}); on it, the click opens the island menu ({@code /is}). Off your island, Upgrades and the island
 * menu are left out of the arc, since they only work on it. Until your island is known (see {@link IslandPresence})
 * the slice is as configured.
 */
public final class IslandWatcher {
	private static IslandPresence presence;

	private IslandWatcher() {}

	public static void init(Path configDir) {
		presence = new IslandPresence(configDir.resolve("cubewheel-island.json"));
		presence.load();
		SentCommands.listen((command, now) -> {
			if (skyblock()) presence.sent(command, now);
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player == null || !skyblock()) return;
			presence.world(player(), IslandPresence.worldOf(CubeWheelClient.sidebar().lines()), System.currentTimeMillis());
		});
		SliceViews.register((node, now) -> {
			if (!SliceViews.sends(node, "/is go") || !Boolean.TRUE.equals(onOwnIsland())) return null;
			return new SliceViews.View("Island menu", null, "/is", false);
		});
		SliceViews.hide(entry -> (SliceViews.sends(entry, "/is upgrades") || SliceViews.sends(entry, "/is")
				|| SliceViews.sends(entry, "/is settings")) && Boolean.FALSE.equals(onOwnIsland()));
	}

	/** True or false on Skyblock once your island is known; null otherwise. */
	public static Boolean onOwnIsland() {
		if (presence == null || !skyblock()) return null;
		return presence.onOwnIsland(player());
	}

	private static boolean skyblock() {
		return ServerGate.gamemode(CubeWheelClient.config().current()) == Gamemode.SKYBLOCK;
	}

	private static String player() {
		Minecraft mc = Minecraft.getInstance();
		return mc.getUser() == null ? null : mc.getUser().getName();
	}
}
