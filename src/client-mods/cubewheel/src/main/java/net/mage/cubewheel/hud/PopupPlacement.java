package net.mage.cubewheel.hud;

/**
 * Where the progress popup's stack starts: well below the crosshair, out of the aim line (Michael 2026-12-12: it
 * blocked the view when chaining kills), but never so low that it runs into the Charms panel's default spot or the
 * action bar above the hotbar. Pure: no Minecraft/Fabric imports.
 */
public final class PopupPlacement {
	/** The smallest gap between the crosshair (screen centre) and the stack's top. */
	public static final int MIN_BELOW_CROSSHAIR = 12;
	/** Below the crosshair by this fraction of the screen height. */
	public static final int HEIGHT_DIVISOR = 5;
	/** The Charms panel's default distance from the bottom (bottom_center, see DefaultConfig.charmsPosition). */
	public static final int CHARMS_FROM_BOTTOM = 76;
	/** Space kept above that zone. */
	public static final int GAP = 4;

	private PopupPlacement() {}

	/**
	 * The y of the stack's top on a screen {@code guiHeight} tall for a stack {@code stackHeight} tall: centre +
	 * max(12, guiHeight / 5), raised so the stack ends at least {@link #GAP} above the Charms zone. When the screen is too
	 * short for both, the clamp wins (the stack may then sit closer to the crosshair).
	 */
	public static int top(int guiHeight, int stackHeight) {
		int preferred = guiHeight / 2 + Math.max(MIN_BELOW_CROSSHAIR, guiHeight / HEIGHT_DIVISOR);
		int lowest = guiHeight - CHARMS_FROM_BOTTOM - GAP - Math.max(0, stackHeight);
		return Math.min(preferred, lowest);
	}
}
