package net.mage.cubewheel.hud;

import net.mage.cubewheel.CubeWheelClient;
import net.mage.cubewheel.config.CubeWheelConfig;
import net.mage.cubewheel.tracker.ProgressLabel;
import net.mage.cubewheel.tracker.TrackerStore;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * Minecraft adapter for {@link ProgressToast}: listens to the tracker store's local counts (see
 * {@link TrackerStore#setProgressListener}), names them as the panels do ({@link ProgressLabel}), takes one-off
 * notices ({@link #notice}, from {@link NoticeWatcher}) and draws the popup's
 * lines centred well below the crosshair (a fifth of the screen height, out of the aim line; {@link PopupPlacement}),
 * stacked downwards and kept above the Charms panel's default spot and the action bar, each on its own dark plate and
 * fading on its own.
 * Hidden while a screen is open or {@code toast.enabled} is off.
 */
public final class ProgressToastHud implements HudElement {
	private static final Identifier ID = Identifier.fromNamespaceAndPath(CubeWheelClient.MOD_ID, "progress_toast");
	private static final int PAD = 2;
	/** The plate's alpha at full visibility (as {@link PanelsHud}'s backdrop). */
	private static final int PLATE_ALPHA = 0x80;

	private static final ProgressToast TOAST = new ProgressToast();
	private static boolean failed;

	private ProgressToastHud() {}

	/** Attaches the element after CubeWheel's panels and listens to the tracker store; call after both exist. */
	public static void register() {
		HudElementRegistry.attachElementAfter(Identifier.fromNamespaceAndPath(CubeWheelClient.MOD_ID, "panels"), ID,
				new ProgressToastHud());
		var stores = CubeWheelClient.trackers();
		if (stores != null) stores.onCreate(store -> store.setProgressListener(ProgressToastHud::onProgress));
	}

	/** A one-off notice for the popup ("Inventory full"), in {@code color}; ignored while {@code toast.enabled} is off. */
	public static void notice(String text, int color, long now) {
		TOAST.onNotice(text, color, now, CubeWheelClient.config().current().toast);
	}

	/** The store counted ({@code units} &gt; 0) or took back ({@code units} &lt; 0) progress for {@code key}. */
	private static void onProgress(String key, long units) {
		net.mage.cubewheel.tracker.FocusPanel.onProgress(key, units); // the Focus panel follows the last credit
		CubeWheelConfig.Toast cfg = CubeWheelClient.config().current().toast;
		if (cfg == null || !cfg.enabled) return;
		CubeWheelConfig.Tracker tracker = CubeWheelClient.config().current().tracker;
		Optional<ProgressLabel> label = ProgressLabel.of(CubeWheelClient.tracker(), key, tracker.local.worlds);
		if (label.isEmpty()) return;
		ProgressLabel l = label.get();
		if (units > 0) TOAST.onIncrement(key, l.name(), units, l.count(), l.done(), l.current(), l.target(), System.currentTimeMillis(), cfg);
		else TOAST.onReverse(key, -units, l.count(), l.done(), l.current(), l.target());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
		if (failed) return;
		try {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player == null || mc.gui.screen() != null) return;
			List<ProgressToast.Shown> shown = TOAST.lines(System.currentTimeMillis(), CubeWheelClient.config().current().toast);
			int lineStep = mc.font.lineHeight + 2 * PAD;
			int y = PopupPlacement.top(g.guiHeight(), shown.size() * lineStep);
			for (ProgressToast.Shown s : shown) {
				draw(g, mc.font, s, y);
				y += lineStep;
			}
		} catch (RuntimeException e) {
			CubeWheelClient.LOG.error("[cubewheel] progress popup failed", e);
			failed = true;
		}
	}

	private static void draw(GuiGraphicsExtractor g, Font font, ProgressToast.Shown s, int y) {
		int alpha = (int) Math.round(255 * Math.max(0, Math.min(1, s.alpha())));
		// The last few frames of the fade are skipped: (near-)zero text alpha has been drawn opaque by some font paths.
		if (alpha < 4) return;
		boolean pie = s.fraction() >= 0;
		int textW = font.width(s.text());
		int w = textW + (pie ? Pie.SIZE + PIE_GAP : 0);
		int x = (g.guiWidth() - w) / 2;
		int plate = (int) Math.round(PLATE_ALPHA * alpha / 255.0);
		g.fill(x - PAD, y - PAD, x + w + PAD, y + font.lineHeight + PAD - 1, plate << 24);
		if (pie) {
			// The disc dark, the wedge in the line's colour, pixel by pixel (a text row tall).
			Pie.Part[][] m = Pie.mask(Pie.SIZE, s.fraction());
			int top = y + (font.lineHeight - Pie.SIZE) / 2;
			int filled = alpha << 24 | (s.color() & 0xFFFFFF);
			int empty = (int) Math.round(PIE_EMPTY_ALPHA * alpha / 255.0) << 24 | PIE_EMPTY_RGB;
			for (int py = 0; py < Pie.SIZE; py++) {
				for (int px = 0; px < Pie.SIZE; px++) {
					Pie.Part part = m[py][px];
					if (part == Pie.Part.OUTSIDE) continue;
					g.fill(x + px, top + py, x + px + 1, top + py + 1, part == Pie.Part.FILLED ? filled : empty);
				}
			}
			x += Pie.SIZE + PIE_GAP;
		}
		g.text(font, s.text(), x, y, alpha << 24 | (s.color() & 0xFFFFFF));
	}

	/** Between the pie and the text. */
	private static final int PIE_GAP = 3;
	/** The unfilled part of the pie: a dim grey disc. */
	private static final int PIE_EMPTY_ALPHA = 0xA0;
	private static final int PIE_EMPTY_RGB = 0x404040;
}
