package net.mage.cubewheel.cooldown;

import net.mage.cubewheel.CubeWheelClient;
import net.mage.cubewheel.SentCommands;
import net.mage.cubewheel.ServerGate;
import net.mage.cubewheel.config.CubeWheelConfig;
import net.mage.cubewheel.hud.Durations;
import net.mage.cubewheel.hud.Panel;
import net.mage.cubewheel.wheel.Icons;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * Minecraft adapter for command cooldowns (/heal). Purely passive: it hears the commands the player sends
 * ({@link SentCommands}: typed or from the wheel) and the chat that follows (ALLOW_GAME, never hides anything),
 * feeds {@link CommandCooldowns}, and adds lines to the Cooldowns panel. Active in ManaCube Survival and Skyblock (each with its own) with
 * {@code cooldowns.enabled}. Every hook is guarded; after {@link #MAX_FAILURES} failures the feature switches itself
 * off for the session.
 */
public final class CommandWatcher {
	private static final int MAX_FAILURES = 10;
	/** Under this many ms left a countdown is shown yellow. */
	private static final long ENDING_SOON_MS = 10_000;

	/** Survival's and Skyblock's: the two gamemodes keep their own cooldowns (and learned lengths). */
	private static CommandCooldowns survival, skyblock;
	private static int failures;

	private CommandWatcher() {}

	public static void init(Path configDir) {
		survival = new CommandCooldowns(configDir.resolve("cubewheel-cooldowns.json"));
		survival.load();
		skyblock = new CommandCooldowns(configDir.resolve("cubewheel-cooldowns-skyblock.json"));
		skyblock.load();
		SentCommands.listen(CommandWatcher::onCommand);
	}

	/**
	 * The current gamemode's cooldowns, or null: off, or neither Survival nor Skyblock. Skyblock was left out until
	 * 2026-12-12, so /heal and /feed never showed a countdown there (Michael: "/feed tracking seems to not work on SB").
	 */
	private static CommandCooldowns current() {
		if (survival == null || failures >= MAX_FAILURES) return null;
		CubeWheelConfig cfg = CubeWheelClient.config().current();
		if (!cfg.cooldowns.enabled) return null;
		return switch (ServerGate.gamemode(cfg)) {
			case SURVIVAL -> survival;
			case SKYBLOCK -> skyblock;
			default -> null;
		};
	}

	/** SentCommands listener: a command the player sent, typed or from the wheel. */
	static void onCommand(String commandWithSlash, long now) {
		try {
			CommandCooldowns cooldowns = current();
			if (cooldowns == null) return;
			cooldowns.configure(CubeWheelClient.config().current().cooldowns.commands); // the config may have been reloaded
			cooldowns.sent(commandWithSlash, now);
		} catch (RuntimeException | LinkageError e) {
			fail(e);
		}
	}

	/** ClientReceiveMessageEvents.ALLOW_GAME: always returns true (never hides the message). */
	public static boolean onGameMessage(Component message, boolean overlay) {
		try {
			CommandCooldowns cooldowns = message == null || overlay ? null : current();
			if (cooldowns == null) return true;
			if (cooldowns.chat(message.getString(), System.currentTimeMillis())) {
				cooldowns.save();
				CubeWheelClient.LOG.info("[cubewheel] command cooldowns learned: {}", cooldowns.learned());
			}
		} catch (RuntimeException | LinkageError e) {
			fail(e);
		}
		return true;
	}

	/** Cooldowns-panel lines: the icon, the command as typed ("/heal"), the time on the right (Michael 2026-10-08). */
	public static List<Panel.Line> lines(long now) {
		List<Panel.Line> out = new ArrayList<>();
		try {
			CommandCooldowns cooldowns = current();
			if (cooldowns == null) return out;
			for (CommandCooldowns.Row r : cooldowns.rows(now)) {
				long left = r.endsAt() - now;
				out.add(new Panel.Line("", 0, r.command(), left < ENDING_SOON_MS ? Panel.YELLOW : Panel.WHITE,
						Durations.shortCountdown(left)).withIcon(Icons.stack(r.icon())));
			}
		} catch (RuntimeException | LinkageError e) {
			fail(e);
		}
		return out;
	}

	private static void fail(Throwable e) {
		if (failures == 0) CubeWheelClient.LOG.error("[cubewheel] command cooldown hook failed", e);
		if (++failures == MAX_FAILURES) CubeWheelClient.LOG.warn("[cubewheel] command cooldowns switched off for this session after repeated failures");
	}
}
