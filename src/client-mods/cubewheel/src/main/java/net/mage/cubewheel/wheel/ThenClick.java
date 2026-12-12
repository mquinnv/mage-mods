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
 * and the container hook offers it each tick of the menus that open next. Each click is one normal click on the
 * matching slot (the same packet a mouse click sends): left, or right to turn a selector (see {@link PendingClick}). A tracker refresh disarms it when it starts, and it never
 * clicks in a menu the refresh is hiding.
 */
public final class ThenClick {
	private static final PendingClick PENDING = new PendingClick();
	/** A menu closed just after a selector's right click: {@link #tick} checks that another one replaced it. */
	private static boolean closedWhileTurning;

	private ThenClick() {}

	/** True while a follow-up click is armed. */
	public static boolean waiting() {
		return PENDING.waiting();
	}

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

	/**
	 * A look at the open server menu {@code screen} ({@code loreRaw}: each item's styled lore, in the order of
	 * {@code items}): makes the armed click if this menu shows its item. Called every tick while a click is armed.
	 */
	public static void onMenu(AbstractContainerScreen<?> screen, List<ItemView> items, List<List<String>> loreRaw) {
		long now = System.currentTimeMillis();
		if (!PENDING.waiting()) return;
		// Never click in a menu a tracker refresh is keeping invisible: the player cannot see what it would do.
		if (RefreshController.shouldHide(screen)) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.gameMode == null || mc.player == null || mc.gui.screen() != screen) return;
		String step = PENDING.next();
		PendingClick.Click click = PENDING.onMenu(screen, items, loreRaw, now, context());
		if (click == null) return;
		CubeWheelClient.LOG.info("[cubewheel] follow-up {} click on slot {} for {}{}", click.button() == PendingClick.RIGHT ? "right" : "left",
				click.slot(), step, PENDING.waiting() && !PENDING.turning() ? ", next: " + PENDING.next() : "");
		mc.gameMode.handleContainerInput(screen.getMenu().containerId, click.slot(), click.button(), ContainerInput.PICKUP, mc.player);
		closedWhileTurning = false;
	}

	/** {@code screen} closed: a click bound to it is dropped. */
	public static void onClosed(AbstractContainerScreen<?> screen) {
		PENDING.onMenuClosed(screen);
		if (PENDING.turning()) closedWhileTurning = true;
	}

	/**
	 * End of a client tick: a selector's menu that closed right after a right click must have been replaced by its
	 * reopened self by now (the server answers within the same packet batch); if no menu is open, the player closed it
	 * and the chain is dropped.
	 */
	public static void tick(Minecraft mc) {
		if (!closedWhileTurning) return;
		closedWhileTurning = false;
		if (PENDING.turning() && !(mc.gui.screen() instanceof AbstractContainerScreen<?>)) PENDING.disarm();
	}

	/** Server and gamemode, so a click armed on one never fires on another. */
	private static String context() {
		CubeWheelConfig cfg = CubeWheelClient.config().current();
		return ServerGate.currentHost().orElse("") + "/" + ServerGate.gamemode(cfg);
	}
}
