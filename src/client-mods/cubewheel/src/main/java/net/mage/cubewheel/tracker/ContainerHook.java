package net.mage.cubewheel.tracker;

import net.mage.cubewheel.CubeWheelClient;
import net.mage.cubewheel.ServerGate;
import net.mage.cubewheel.capture.CaptureLog;
import net.mage.cubewheel.capture.MenuChange;
import net.mage.cubewheel.capture.StyledText;
import net.mage.cubewheel.config.CubeWheelConfig;
import net.mage.cubewheel.live.LiveWatcher;
import net.mage.cubewheel.sidebar.Gamemode;
import net.mage.cubewheel.tracker.ContainerScanner.ItemView;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/**
 * Minecraft adapter for the tracker: reads the top-container slots of server GUIs a few ticks after
 * they open (servers fill slots after the screen appears) and once more when they close. While capture is on it
 * also logs a menu whose contents change in place afterwards (see {@link MenuChange}). Passive (never
 * sends anything) except for a wheel entry's one armed follow-up click ({@link net.mage.cubewheel.wheel.ThenClick}). While a tracker refresh runs, the menus it opens take no
 * mouse input and no keys but Esc, so nothing can be clicked in a menu the player cannot see.
 */
public final class ContainerHook {
	private static final int FIRST_SCAN_TICK = 5;
	private static final int SECOND_SCAN_TICK = 20;

	/** The session of the most recently opened server menu (client thread only). */
	private static Session current;

	private ContainerHook() {}

	/** Scans {@code screen} now if it is the open server menu (the refresh calls this right before closing it). */
	static void scanNow(AbstractContainerScreen<?> screen) {
		Session s = current;
		if (s != null && s.screen == screen) s.scan();
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register(ContainerHook::afterInit);
	}

	private static void afterInit(Minecraft mc, Screen screen, int width, int height) {
		try {
			if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
			if (mc.player != null && cs.getMenu() == mc.player.inventoryMenu) return; // own inventory
			// Fabric resets per-screen events on every (re)init, so a resize starts a fresh session.
			Session session = new Session(cs);
			current = session;
			ScreenEvents.afterTick(screen).register(s -> session.tick());
			ScreenEvents.remove(screen).register(s -> {
				net.mage.cubewheel.wheel.ThenClick.onClosed(cs); // before the close scan: never click a closing menu
				session.closeScan();
				if (current == session) current = null;
			});
			ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> !hiddenByRefresh(s));
			ScreenMouseEvents.allowMouseRelease(screen).register((s, e) -> !hiddenByRefresh(s));
			ScreenMouseEvents.allowMouseDrag(screen).register((s, e, dx, dy) -> !hiddenByRefresh(s));
			ScreenMouseEvents.allowMouseScroll(screen).register((s, x, y, h, v) -> !hiddenByRefresh(s));
			ScreenKeyboardEvents.allowKeyPress(screen).register((s, key) -> key.isEscape() || !hiddenByRefresh(s));
		} catch (RuntimeException e) {
			CubeWheelClient.LOG.error("[cubewheel] container hook failed", e);
		}
	}

	private static boolean hiddenByRefresh(Screen screen) {
		try {
			return RefreshController.shouldHide(screen);
		} catch (RuntimeException e) {
			return false;
		}
	}

	/** Non-empty slots that do not belong to the player's inventory, as plain-string views. */
	static List<ItemView> views(AbstractContainerScreen<?> screen) {
		List<ItemView> out = new ArrayList<>();
		for (Slot slot : screen.getMenu().slots) {
			if (slot.container instanceof Inventory) continue;
			ItemStack stack = slot.getItem();
			if (stack.isEmpty()) continue;
			ItemLore lore = stack.get(DataComponents.LORE);
			List<String> lines = lore == null ? List.of() : lore.lines().stream().map(Component::getString).toList();
			out.add(new ItemView(slot.index, stack.typeHolder().getRegisteredName(), stack.getHoverName().getString(), lines));
		}
		return out;
	}

	/** Each non-empty slot's lore lines with their formatting as legacy codes, in the order of {@link #views}. */
	static List<List<String>> rawLore(AbstractContainerScreen<?> screen) {
		List<List<String>> out = new ArrayList<>();
		for (Slot slot : screen.getMenu().slots) {
			if (slot.container instanceof Inventory) continue;
			ItemStack stack = slot.getItem();
			if (stack.isEmpty()) continue;
			ItemLore lore = stack.get(DataComponents.LORE);
			List<String> lines = new ArrayList<>();
			if (lore != null) for (Component line : lore.lines()) lines.add(styled(line));
			out.add(lines);
		}
		return out;
	}

	private static String styled(Component line) {
		List<StyledText.Run> runs = new ArrayList<>();
		line.visit((style, text) -> {
			runs.add(new StyledText.Run(text, style.getColor() == null ? null : style.getColor().serialize(), style.isBold(),
					style.isItalic(), style.isUnderlined(), style.isStrikethrough(), style.isObfuscated()));
			return Optional.empty();
		}, Style.EMPTY);
		return StyledText.encode(runs);
	}

	private static final class Session {
		private final AbstractContainerScreen<?> screen;
		private int ticks;
		/** What was last written to the capture log for this menu, so a change in place is written once. */
		private final MenuChange change = new MenuChange();

		Session(AbstractContainerScreen<?> screen) {
			this.screen = screen;
		}

		/** True during the close scan. */
		private boolean closing;

		void tick() {
			ticks++;
			if (ticks == FIRST_SCAN_TICK || ticks == SECOND_SCAN_TICK) scan();
			else if (ticks > SECOND_SCAN_TICK) watchInPlace();
			if (ticks >= FIRST_SCAN_TICK) followUp();
		}

		/**
		 * A wheel entry's armed follow-up click (Island quests: /quests, then "Island Team Quests"; Lava Beast:
		 * /teleporter, then the BOSS WARPS selector) looks at this menu every tick from the first scan on, so a
		 * selector's new selection is seen as soon as it shows. It only ever acts on the menus right after the entry
		 * was taken, and only while they are open.
		 */
		private void followUp() {
			try {
				if (!net.mage.cubewheel.wheel.ThenClick.waiting()) return;
				if (!ServerGate.active(CubeWheelClient.config().current())) return;
				net.mage.cubewheel.wheel.ThenClick.onMenu(screen, views(screen), rawLore(screen));
			} catch (RuntimeException e) {
				CubeWheelClient.LOG.error("[cubewheel] follow-up click failed", e);
			}
		}

		/**
		 * After the scans, while capture is on: a menu whose items change without a new menu opening (the
		 * /teleporter WORLDS selector's lore as you right-click it) gets a container line marked inPlace, once the
		 * change has held a few ticks.
		 */
		private void watchInPlace() {
			try {
				CaptureLog capture = CubeWheelClient.capture();
				if (capture == null || !capture.enabled() || !ServerGate.active(CubeWheelClient.config().current())) return;
				List<ItemView> items = views(screen);
				List<List<String>> raw = rawLore(screen);
				if (!change.due(items, raw, ticks)) return;
				capture.container(screen.getTitle().getString(), items, raw, true, System.currentTimeMillis());
				change.captured(items, raw);
			} catch (RuntimeException e) {
				CubeWheelClient.LOG.error("[cubewheel] in-place capture failed", e);
			}
		}

		void closeScan() {
			closing = true;
			scan();
		}

		void scan() {
			try {
				CubeWheelConfig cfg = CubeWheelClient.config().current();
				if (!ServerGate.active(cfg)) return;
				String title = screen.getTitle().getString();
				List<ItemView> items = views(screen);
				long now = System.currentTimeMillis();
				CaptureLog capture = CubeWheelClient.capture();
				if (capture != null && capture.enabled()) {
					List<List<String>> raw = rawLore(screen);
					if (!change.isCaptured(items, raw)) {
						capture.container(title, items, raw, false, now);
						change.captured(items, raw);
					}
				}
				// Parkour, hub and the rest have look-alike menus: Survival and Skyblock only.
				if (!ServerGate.tracks(cfg)) return;
				Gamemode mode = ServerGate.gamemode(cfg);
				if (mode == Gamemode.SURVIVAL) {
					// These watchers read Survival-only menus (/mcmmo, /cow, /fish).
					net.mage.cubewheel.skills.SkillsWatcher.onMenu(title, items, now); // the /mcmmo menu's skill levels
					LiveWatcher.onMenu(title, items, now); // the /cow menu's reward cooldowns; catches its own failures
					// The Fishing Log (/fish) says where every species is caught; the Jobs panel uses it for fishing jobs.
					FishLog fishLog = CubeWheelClient.fishLog();
					if (fishLog != null && fishLog.scan(items) > 0) fishLog.saveInBackground();
				}
				TrackerStore store = CubeWheelClient.tracker();
				if (store == null) return;
				// Facts any menu states about you ("Current Level: 55" on /party) update matching objectives.
				boolean factsChanged = MenuFacts.apply(MenuFacts.of(items), store, now) > 0;
				if (factsChanged) store.saveInBackground();
				Optional<String> source = MenuClassifier.classify(mode, title, items, cfg.tracker.sources);
				if (source.isEmpty()) {
					announceCompletions(store);
					return;
				}
				// During a refresh run, every entry its menus show counts towards "Refreshed N".
				java.util.function.Consumer<String> seen = RefreshController.running() ? RefreshController::noteSeen : null;
				if (ContainerScanner.scan(source.get(), items, store, now, seen) > 0) {
					CubeWheelClient.sidebar().reapply(now);
					store.saveInBackground();
				}
				announceCompletions(store);
			} catch (RuntimeException e) {
				CubeWheelClient.LOG.error("[cubewheel] container scan failed", e);
			}
		}
	}

	/** One chat line per pinned entry a true reading just confirmed complete. */
	static void announceCompletions(TrackerStore store) {
		Minecraft mc = Minecraft.getInstance();
		for (String done : store.drainCompletions()) {
			if (mc.player != null) {
				mc.player.sendSystemMessage(Component.literal("[CubeWheel] ✔ " + done + " completed")
						.withStyle(net.minecraft.ChatFormatting.GREEN));
			}
		}
	}
}
