package net.mage.cubewheel.wheel;

import java.util.List;
import net.mage.cubewheel.CubeWheelClient;
import net.mage.cubewheel.ServerGate;
import net.mage.cubewheel.config.CubeWheelConfig;
import net.mage.cubewheel.config.WheelNode;
import net.mage.cubewheel.tracker.ContainerScanner.ItemView;
import net.mage.cubewheel.tracker.RefreshController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;

/**
 * Minecraft glue for {@link PendingClick}: the wheel arms it when an entry with {@code thenClick} sends its command,
 * and the container hook offers it each scan of the menus that open next. Each click is one normal left click on the
 * matching slot (the same packet a mouse click sends). A tracker refresh disarms it when it starts, and it never
 * clicks in a menu the refresh is hiding.
 */
public final class ThenClick {
	private static final PendingClick PENDING = new PendingClick();

	private ThenClick() {}

	/** Any wheel activation: drops a click still waiting from an earlier one. */
	public static void disarm() {
		PENDING.disarm();
	}

	/** {@code node} just sent its command ({@code sent}): arm its follow-up click, if it has one. */
	public static void sent(WheelNode node, boolean sent) {
		if (!sent || node == null || node.thenClick == null) {
			PENDING.disarm();
			return;
		}
		PENDING.arm(node.thenClick, System.currentTimeMillis(), context());
	}

	/** A scan of the open server menu {@code screen}: clicks the armed item if this menu shows it. */
	public static void onMenu(AbstractContainerScreen<?> screen, List<ItemView> items) {
		long now = System.currentTimeMillis();
		if (!PENDING.waiting()) return;
		// Never click in a menu a tracker refresh is keeping invisible: the player cannot see what it would do.
		if (RefreshController.shouldHide(screen)) return;
		int slot = PENDING.onMenu(screen, items, now, context());
		if (slot < 0) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.gameMode == null || mc.player == null || mc.gui.screen() != screen) return;
		CubeWheelClient.LOG.info("[cubewheel] follow-up click on slot {}{}", slot, PENDING.waiting() ? ", next: " + PENDING.next() : "");
		mc.gameMode.handleContainerInput(screen.getMenu().containerId, slot, 0, ContainerInput.PICKUP, mc.player);
	}

	/** {@code screen} closed: a click bound to it is dropped. */
	public static void onClosed(AbstractContainerScreen<?> screen) {
		PENDING.onMenuClosed(screen);
	}

	/** Server and gamemode, so a click armed on one never fires on another. */
	private static String context() {
		CubeWheelConfig cfg = CubeWheelClient.config().current();
		return ServerGate.currentHost().orElse("") + "/" + ServerGate.gamemode(cfg);
	}
}
