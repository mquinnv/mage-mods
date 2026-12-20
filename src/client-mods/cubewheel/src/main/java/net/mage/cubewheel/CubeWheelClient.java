package net.mage.cubewheel;

import net.mage.cubewheel.config.DefaultConfig;

import com.google.gson.JsonElement;
import net.mage.cubewheel.boosters.BoosterWatcher;
import net.mage.cubewheel.capture.CaptureLog;
import net.mage.cubewheel.config.ConfigStore;
import net.mage.cubewheel.config.CubeWheelConfig;
import net.mage.cubewheel.config.WheelNode;
import net.mage.cubewheel.cooldown.CommandWatcher;
import net.mage.cubewheel.cooldown.CooldownWatcher;
import net.mage.cubewheel.cooldown.McmmoWatcher;
import net.mage.cubewheel.events.EventHud;
import net.mage.cubewheel.homes.HomesCache;
import net.mage.cubewheel.homes.HomesFetcher;
import net.mage.cubewheel.hud.PanelsHud;
import net.mage.cubewheel.hud.ProgressToastHud;
import net.mage.cubewheel.live.LiveWatcher;
import net.mage.cubewheel.mixin.BossHealthOverlayAccessor;
import net.mage.cubewheel.mixin.HudAccessor;
import net.mage.cubewheel.mixin.LerpingBossEventAccessor;
import net.mage.cubewheel.settings.SettingsScreens;
import net.mage.cubewheel.sidebar.Gamemode;
import net.mage.cubewheel.sidebar.SidebarWatcher;
import net.mage.cubewheel.sva.mc.SvaClient;
import net.mage.cubewheel.tracker.ContainerHook;
import net.mage.cubewheel.tracker.JobsPanel;
import net.mage.cubewheel.tracker.RefreshController;
import net.mage.cubewheel.tracker.TrackerHud;
import net.mage.cubewheel.tracker.TrackerPanel;
import net.mage.cubewheel.tracker.TrackerScreen;
import net.mage.cubewheel.tracker.TrackerStore;
import net.mage.cubewheel.tracker.TrackerStores;
import net.mage.cubewheel.tracker.local.mc.LocalSignals;
import net.mage.cubewheel.wheel.RadialScreen;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CubeWheelClient implements ClientModInitializer {
	public static final String MOD_ID = "cubewheel";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	private static ConfigStore config;
	private static HomesCache homes;
	private static HomesFetcher homesFetcher;
	private static TrackerStores trackers;
	private static net.mage.cubewheel.tracker.FishLog fishLog;
	private static CaptureLog capture;
	private static final SidebarWatcher sidebar = new SidebarWatcher();
	private static final java.util.Map<KeyMapping, PressGate> PRESS_GATES = new java.util.IdentityHashMap<>();
	/** Set once if the optional HUD accessor mixins are unusable; action-bar/boss-bar capture then stays off. */
	private static boolean hudCaptureDisabled;

	public static ConfigStore config() { return config; }

	/** Per-server homes cache; null only before onInitializeClient (callers treat null as "no homes"). */
	public static HomesCache homes() { return homes; }

	/** All gamemodes' tracker stores; null only before onInitializeClient. */
	public static TrackerStores trackers() { return trackers; }

	/**
	 * Tracked progress of the gamemode the sidebar says we are in (Skyblock has its own store; Survival and
	 * everything else share the original); null only before onInitializeClient.
	 */
	public static TrackerStore tracker() {
		TrackerStores t = trackers;
		return t == null ? null : t.of(ServerGate.gamemode(config.current()));
	}

	/** Where each custom fish is caught, as the Fishing Log said; null only before onInitializeClient. */
	public static net.mage.cubewheel.tracker.FishLog fishLog() { return fishLog; }

	/** Capture-mode log (off by default); null only before onInitializeClient. */
	public static CaptureLog capture() { return capture; }

	/** Live scoreboard-sidebar reader. */
	public static SidebarWatcher sidebar() { return sidebar; }

	@Override
	public void onInitializeClient() {
		Path configDir = FabricLoader.getInstance().getConfigDir();
		config = new ConfigStore(configDir.resolve("cubewheel.json"));
		String err = config.reload();
		if (err != null) LOG.error("[cubewheel] config load failed, using defaults/previous: {}", err);
		for (String w : config.warnings()) LOG.warn("[cubewheel] config: {}", w);
		homes = new HomesCache(configDir.resolve("cubewheel-homes.json"));
		homes.load();
		homesFetcher = new HomesFetcher(homes);
		RadialScreen.childrenProvider = homesFetcher::childrenFor; // (node, userInitiated)
		RadialScreen.placeholderPending = () -> homesFetcher.isLoading(System.currentTimeMillis());
		trackers = new TrackerStores(configDir);
		trackers.of(Gamemode.SURVIVAL); // eager, as before: the Survival store loads at startup
		fishLog = new net.mage.cubewheel.tracker.FishLog(configDir.resolve("cubewheel-fishlog.json"));
		fishLog.load();
		// Written on CubeWheel's IO thread: chat capture never waits for the disk.
		capture = new CaptureLog(configDir.resolve("cubewheel-captures"), net.mage.cubewheel.io.BackgroundSaver.IO);
		// Every command the player sends (typed, or from the wheel via CommandSender) reaches SentCommands' listeners.
		SentCommands.listen(capture::noteCommand);
		// Capture listens first and always allows, so it also records the /homes replies the next listener hides.
		ClientReceiveMessageEvents.ALLOW_GAME.register(CubeWheelClient::captureChat);
		ClientReceiveMessageEvents.ALLOW_GAME.register(homesFetcher::onGameMessage);
		BoosterWatcher.init(configDir);
		ClientReceiveMessageEvents.ALLOW_GAME.register(BoosterWatcher::onGameMessage);
		LiveWatcher.init(configDir);
		net.mage.cubewheel.island.IslandWatcher.init(configDir); // after LiveWatcher's slice providers
		ClientReceiveMessageEvents.ALLOW_GAME.register(LiveWatcher::onGameMessage);
		ClientSendMessageEvents.COMMAND.register(LiveWatcher::onCommand);
		McmmoWatcher.init(configDir);
		ClientReceiveMessageEvents.ALLOW_GAME.register(McmmoWatcher::onGameMessage);
		net.mage.cubewheel.skills.SkillsWatcher.init(configDir);
		ClientReceiveMessageEvents.ALLOW_GAME.register(net.mage.cubewheel.skills.SkillsWatcher::onGameMessage);
		CommandWatcher.init(configDir); // listens to SentCommands
		ClientReceiveMessageEvents.ALLOW_GAME.register(CommandWatcher::onGameMessage);
		ClientSendMessageEvents.COMMAND.register(homesFetcher::onCommand);
		ClientSendMessageEvents.COMMAND.register(CubeWheelClient::noteCommand);
		ContainerHook.register();
		LocalSignals.register(); // after tracker and capture exist
		net.mage.cubewheel.tracker.local.mc.ModelCaptureProbe.register(); // capture only: model shapes and sounds
		net.mage.cubewheel.manamobs.ModelMobRegistry.register(); // once a second: nearby model mobs, for Jade and subtitles
		ClientReceiveMessageEvents.ALLOW_GAME.register(LocalSignals::onGameMessage);
		CooldownWatcher.register();
		net.mage.cubewheel.capture.ShotWatcher.register(); // capture only: staff shots and their projectiles
		TrackerHud.register();
		// Panels in one corner stack in this order. The ones that come and go (boosters, cooldowns) go last so
		// they don't push the always-present Jobs/Tracker panels up and down.
		net.mage.cubewheel.status.StatusPanel.register();
		// Status, Jobs, Tracker and Charms change only with game state, so they are built once per tick (perTick), not
		// every frame: the Jobs and Tracker models are costly to build.
		PanelsHud.add(PanelsHud.perTick(net.mage.cubewheel.status.StatusPanel::panel, c -> c.status.position), c -> c.status.position,
				DefaultConfig::statusPosition); // top left, above Jobs
		PanelsHud.add(EventHud::panel, c -> c.events.position, DefaultConfig::eventsPosition);
		// Quests above Jobs in the left column (Michael 2026-10-08).
		PanelsHud.add(PanelsHud.perTick(TrackerPanel::panel, c -> c.tracker.position), c -> c.tracker.position,
				DefaultConfig::trackerPosition);
		PanelsHud.clearsSidebar(); // the Tracker stops above the scoreboard sidebar when it shares its column
		PanelsHud.add(PanelsHud.perTick(JobsPanel::panel, c -> c.tracker.jobsPanel.position), c -> c.tracker.jobsPanel.position,
				DefaultConfig::jobsPanelPosition); // under the Quests panel
		PanelsHud.clearsSidebar(); // the Jobs panel too, when it is moved into that column
		PanelsHud.add(PanelsHud.perTick(net.mage.cubewheel.tracker.FocusPanel::panel, c -> c.focus.position), c -> c.focus.position,
				DefaultConfig::focusPosition); // bottom left: the entry you last made progress on
		PanelsHud.add(BoosterWatcher::panel, c -> c.boosters.position, DefaultConfig::boostersPosition);
		// Charms before Cooldowns: both at the bottom centre, the SVA strip sits right above the hotbar and the
		// cooldowns stack above it (Michael 2026-10-08).
		PanelsHud.add(PanelsHud.perTick(net.mage.cubewheel.charms.CharmsPanel::panel, c -> c.charms.position), c -> c.charms.position,
				DefaultConfig::charmsPosition); // above the hotbar, in place of schrumboHUD
		PanelsHud.add(CooldownWatcher::panel, c -> c.cooldowns.position, DefaultConfig::cooldownsPosition);
		PanelsHud.add(PanelsHud.perTick(net.mage.cubewheel.skills.SkillsPanel::panel, c -> c.skills.position), c -> c.skills.position,
				DefaultConfig::skillsPosition);
		PanelsHud.register();
		net.mage.cubewheel.hud.TargetMarker.register(); // the block face a click would act on
		net.mage.cubewheel.hud.TargetFloor.register(); // the floor under the mob a click would hit
		ProgressToastHud.register(); // after the panels and the tracker store
		net.mage.cubewheel.hud.NoticeWatcher.register(); // inventory full, set bonus, vaults: one-off popups
		SvaClient.init(configDir);
		Keybinds.register();
		// Opened on the next tick: a wheel click runs this while the wheel screen is closing, which would replace it.
		ClientActions.register("arrange", () -> Minecraft.getInstance().execute(
				() -> Minecraft.getInstance().gui.setScreen(new net.mage.cubewheel.hud.ArrangeScreen())));
		ClientActions.register("settings", () -> Minecraft.getInstance().execute(
				() -> Minecraft.getInstance().gui.setScreen(SettingsScreens.root(null))));
		ClientActions.register("wheel-editor", () -> Minecraft.getInstance().execute(
				() -> Minecraft.getInstance().gui.setScreen(new net.mage.cubewheel.wheel.edit.WheelEditorScreen(null))));
		// /cubewheel (client-only, works on any server): the chat screen is still closing, so open on the next tick.
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
				dispatcher.register(ClientCommands.literal("cubewheel").executes(ctx -> {
					ClientActions.run(ClientActions.PREFIX + "settings");
					return 1;
				})));
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			try {
				RefreshController.sampleInput(mc);
			} catch (RuntimeException e) {
				LOG.error("[cubewheel] refresh input sample failed", e);
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(CubeWheelClient::onEndTick);
		// Sidebar-driven changes are saved at most every 10 s; write the rest when leaving or quitting, then any
		// background save still waiting (an older one than a save just made is skipped).
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
			net.mage.cubewheel.manamobs.ModelMobRegistry.onDisconnect();
			sidebar.flush();
			net.mage.cubewheel.skills.SkillsWatcher.flush();
			flushTrackerSaves();
			capture.flush(); // capture lines still buffered on the IO thread
		});
		// A crash or kill skips CLIENT_STOPPING: still write what capture has buffered, waiting a bounded time.
		Runtime.getRuntime().addShutdownHook(new Thread(() -> capture.flush(2_000), "CubeWheel capture flush"));
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			sidebar.flush();
			net.mage.cubewheel.skills.SkillsWatcher.flush();
			flushTrackerSaves();
			capture.flush(); // capture lines still buffered on the IO thread
		});
		LOG.info("[cubewheel] initialised");
	}

	private static void flushTrackerSaves() {
		trackers.forEachLoaded(store -> {
			try {
				store.flushSaves();
			} catch (RuntimeException e) {
				LOG.error("[cubewheel] tracker save flush failed", e);
			}
		});
	}

	private static void onEndTick(Minecraft mc) {
		try {
			net.mage.cubewheel.wheel.ThenClick.tick(mc);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] follow-up click tick failed", e);
		}
		try {
			handleWheelKey(mc);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] wheel key handler failed", e);
		}
		try {
			handleReloadKey(mc);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] reload key handler failed", e);
		}
		try {
			handleTrackerHudKey(mc);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] tracker HUD key handler failed", e);
		}
		try {
			handleEventsHudKey(mc);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] event HUD key handler failed", e);
		}
		try {
			handleJobsPanelKey(mc);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] jobs panel key handler failed", e);
		}
		try {
			if (pressed(Keybinds.arrange) && mc.gui.screen() == null) mc.gui.setScreen(new net.mage.cubewheel.hud.ArrangeScreen());
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] arrange key handler failed", e);
		}
		try {
			// One press, at most one /tpaccept <name>, and only for a friend's pending request.
			if (pressed(Keybinds.tpaAccept) && mc.gui.screen() == null) LiveWatcher.acceptFriend(mc);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] teleport accept key handler failed", e);
		}
		try {
			if (pressed(Keybinds.settings) && mc.gui.screen() == null) mc.gui.setScreen(SettingsScreens.root(null));
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] settings key handler failed", e);
		}
		try {
			// Quick keys: one press, one command (CommandSender refuses off-server). Each key is polled every tick.
			CubeWheelConfig.Quick quick = config().current().quick;
			for (int i = 0; i < Keybinds.quick.length; i++) {
				boolean hit = pressed(Keybinds.quick[i]);
				String command = quick == null ? "" : quick.command(i);
				if (hit && !command.isBlank() && mc.gui.screen() == null) CommandSender.send(command);
			}
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] quick key handler failed", e);
		}
		try {
			// One press, one command: the only thing the mcMMO skills feature ever sends.
			if (pressed(Keybinds.mcmmoSkills) && mc.gui.screen() == null) CommandSender.send("/mcmmo");
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] mcMMO skills key handler failed", e);
		}
		net.mage.cubewheel.skills.SkillsWatcher.tick(mc); // catches and logs its own failures
		EventHud.tick(mc); // catches and logs its own failures
		try {
			handleTrackerPickerKey(mc);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] tracker picker key handler failed", e);
		}
		try {
			if (pressed(Keybinds.svaCatalog)) SvaClient.openCatalog(mc);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] SVA catalog key handler failed", e);
		}
		try {
			handleCaptureKey(mc);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] capture key handler failed", e);
		}
		try {
			pollHudCapture(mc);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] action-bar/boss-bar capture failed", e);
		}
		try {
			capture.tick(System.currentTimeMillis()); // flushes captured lines about once a second
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] capture flush tick failed", e);
		}
		try {
			if (pressed(Keybinds.refresh)) RefreshController.request(mc, false);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] refresh key handler failed", e);
		}
		try {
			RefreshController.tick(mc);
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] tracker refresh tick failed", e);
		}
		sidebar.tick(mc); // catches and logs its own failures
	}

	/** COMMAND listener: a command the player typed (or a mod sent) goes to SentCommands' listeners (capture, cooldowns). */
	private static void noteCommand(String command) {
		try {
			SentCommands.note(command, System.currentTimeMillis());
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] command note failed", e);
		}
	}

	/**
	 * True once per physical press: queued clicks are drained, and key-repeat clicks while the key stays
	 * held are ignored (see {@link PressGate}). Call once per tick per key.
	 */
	private static boolean pressed(KeyMapping key) {
		boolean clicked = false;
		while (key.consumeClick()) clicked = true;
		return PRESS_GATES.computeIfAbsent(key, k -> new PressGate()).fire(clicked, key.isDown());
	}

	private static void handleTrackerHudKey(Minecraft mc) {
		if (!pressed(Keybinds.trackerHud)) return;
		CubeWheelConfig cfg = config.current();
		cfg.tracker.hudVisible = !cfg.tracker.hudVisible;
		saveToggle(mc, cfg.tracker.hudVisible ? "Tracker HUD ON" : "Tracker HUD OFF");
	}

	private static void handleEventsHudKey(Minecraft mc) {
		if (!pressed(Keybinds.eventsHud)) return;
		CubeWheelConfig cfg = config.current();
		cfg.events.hudVisible = !cfg.events.hudVisible;
		saveToggle(mc, cfg.events.hudVisible ? "Event HUD ON" : "Event HUD OFF");
	}

	private static void handleJobsPanelKey(Minecraft mc) {
		if (!pressed(Keybinds.jobsPanel)) return;
		CubeWheelConfig cfg = config.current();
		cfg.tracker.jobsPanel.enabled = !cfg.tracker.jobsPanel.enabled;
		saveToggle(mc, cfg.tracker.jobsPanel.enabled ? "Jobs panel ON" : "Jobs panel OFF (jobs back on the tracker HUD)");
	}

	/** Saves a toggled HUD setting and confirms it on the action bar. */
	private static void saveToggle(Minecraft mc, String confirmation) {
		// After a failed load the in-memory config is not the file on disk: saving would overwrite
		// the user's (broken) cubewheel.json with defaults/the previous config. Toggle in memory only.
		boolean saved = config.lastLoadOk();
		if (saved) {
			try {
				config.save();
			} catch (IOException e) {
				LOG.warn("[cubewheel] could not save HUD setting: {}", e.toString());
			}
		}
		if (mc.player != null) {
			mc.player.sendOverlayMessage(Component.literal(saved
					? confirmation
					: "CubeWheel: HUD toggled for this session (config has errors, not saved)"));
		}
	}

	private static void handleTrackerPickerKey(Minecraft mc) {
		if (!pressed(Keybinds.trackerPicker)) return;
		if (mc.gui.screen() != null) return;
		mc.gui.setScreen(new TrackerScreen());
	}

	private static void handleCaptureKey(Minecraft mc) {
		if (!pressed(Keybinds.capture)) return;
		capture.toggle();
		LOG.info("[cubewheel] capture {} ({})", capture.enabled() ? "on" : "off", capture.dir());
		if (mc.player != null) {
			// Chat, not the action bar: servers (ManaCube included) overwrite the action bar constantly.
			mc.player.sendSystemMessage(Component.literal(capture.enabled()
					? "[CubeWheel] Capture ON → config/cubewheel-captures"
					: "[CubeWheel] Capture OFF").withStyle(capture.enabled() ? ChatFormatting.GOLD : ChatFormatting.GRAY));
		}
	}

	/** ALLOW_GAME listener registered before the homes one; never hides anything. */
	private static boolean captureChat(Component message, boolean overlay) {
		try {
			if (message == null || !capture.enabled()) return true;
			if (!ServerGate.active(config.current())) return true;
			capture.chat(componentJson(message), message.getString(), overlay, System.currentTimeMillis());
		} catch (RuntimeException e) {
			LOG.error("[cubewheel] chat capture failed", e);
		}
		return true;
	}

	/**
	 * While capturing, records the HUD's action-bar text and the boss bars each tick (CaptureLog writes
	 * only changes). Read-only: the SetActionBarText packet and boss events never reach ALLOW_GAME.
	 */
	private static void pollHudCapture(Minecraft mc) {
		if (hudCaptureDisabled) return;
		if (!capture.enabled() || mc.player == null || !ServerGate.active(config.current())) return;
		long now = System.currentTimeMillis();
		String actionBarText;
		try {
			Component actionBar = ((HudAccessor) mc.gui.hud).cubewheel$getOverlayMessage();
			actionBarText = actionBar == null ? null : actionBar.getString();
		} catch (VirtualMachineError e) {
			throw e;
		} catch (Throwable t) {
			hudAccessorsFailed(t);
			return;
		}
		List<CaptureLog.BossBar> bars = bossBars(mc);
		if (bars == null) return;
		capture.actionBar(actionBarText, now);
		capture.bossBars(bars, now);
	}

	/**
	 * The boss bars on screen (name, server-set progress), for the capture and the live events (the Mana Pond's
	 * "Mana Pond (Spawn) 120/256"). Read-only. Null once the accessor mixins proved unusable this session.
	 */
	public static List<CaptureLog.BossBar> bossBars(Minecraft mc) {
		if (hudCaptureDisabled) return null;
		List<CaptureLog.BossBar> bars = new ArrayList<>();
		try {
			for (LerpingBossEvent e : ((BossHealthOverlayAccessor) mc.gui.hud.getBossOverlay()).cubewheel$getEvents().values()) {
				bars.add(new CaptureLog.BossBar(e.getName().getString(), ((LerpingBossEventAccessor) e).cubewheel$getTargetPercent()));
			}
		} catch (VirtualMachineError e) {
			throw e;
		} catch (Throwable t) {
			hudAccessorsFailed(t);
			return null;
		}
		return bars;
	}

	/**
	 * The accessor mixins are optional (required=false): if one did not apply (e.g. a field was renamed in a
	 * Minecraft update) the casts/calls fail. Disable once, don't spam per tick.
	 */
	private static void hudAccessorsFailed(Throwable t) {
		hudCaptureDisabled = true;
		LOG.warn("[cubewheel] action-bar/boss-bar reading disabled for this session (mixin accessor unavailable): {}", t.toString());
	}

	/**
	 * The component's JSON form (registry-aware when in a world), handed to the capture as it is rather than printed
	 * and parsed back; falls back to toString() (kept as JSON if it parses, else a string, as before).
	 */
	private static JsonElement componentJson(Component message) {
		Minecraft mc = Minecraft.getInstance();
		DynamicOps<JsonElement> ops = mc.level != null
				? mc.level.registryAccess().createSerializationContext(JsonOps.INSTANCE)
				: JsonOps.INSTANCE;
		return ComponentSerialization.CODEC.encodeStart(ops, message).result()
				.orElseGet(() -> CaptureLog.json(message.toString()));
	}

	private static void handleWheelKey(Minecraft mc) {
		if (!pressed(Keybinds.wheel)) return; // one press opens one wheel
		if (mc.gui.screen() != null || mc.player == null) return;
		CubeWheelConfig cfg = config.current();
		if (!cfg.enabled) return;
		if (!ServerGate.active(cfg)) {
			mc.player.sendOverlayMessage(Component.literal("CubeWheel is only active on ManaCube"));
			return;
		}
		WheelNode root = WheelNode.ring("CubeWheel", null, cfg.wheelFor(ServerGate.gamemode(cfg)).toArray(WheelNode[]::new));
		mc.gui.setScreen(new RadialScreen(root, Keybinds.wheel));
	}

	private static void handleReloadKey(Minecraft mc) {
		if (!pressed(Keybinds.reload)) return;
		reloadAndReport(mc);
	}

	/** Re-reads cubewheel.json and reports the result (error, or success plus warnings) in chat. */
	public static void reloadAndReport(Minecraft mc) {
		String err = config.reload();
		if (err != null) LOG.warn("[cubewheel] reload failed: {}", err);
		if (mc.player == null) return;
		Component msg = err != null
				? Component.literal("[CubeWheel] " + err).withStyle(ChatFormatting.RED)
				: Component.literal("[CubeWheel] config reloaded").withStyle(ChatFormatting.GREEN);
		mc.player.sendSystemMessage(msg);
		if (err == null) {
			for (String w : config.warnings()) {
				mc.player.sendSystemMessage(Component.literal("[CubeWheel] " + w).withStyle(ChatFormatting.YELLOW));
			}
		}
	}
}
