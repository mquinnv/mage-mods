package net.mage.cubewheel.capture;

import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.mage.cubewheel.CubeWheelClient;
import net.mage.cubewheel.ServerGate;
import net.mage.cubewheel.config.CubeWheelConfig;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;

/** Minecraft adapter for {@link CommandCapture}: writes its lines while capture mode is on (and on a gated server). */
public final class CommandWatcher {
	private static final CommandCapture CAPTURE = new CommandCapture();
	private static boolean failureLogged;

	private CommandWatcher() {}

	private static CaptureLog log() {
		CaptureLog log = CubeWheelClient.capture();
		if (log == null || !log.enabled() || !ServerGate.active(CubeWheelClient.config().current())) return null;
		return log;
	}

	/** A tab-complete request went out for {@code input} under {@code id}. */
	public static void requested(int id, String input) {
		if (log() != null) CAPTURE.requested(id, input);
	}

	/** The server's tab-complete reply. */
	public static void suggestions(ClientboundCommandSuggestionsPacket packet) {
		CaptureLog log = log();
		if (log == null) return;
		try {
			List<CommandCapture.Item> items = new ArrayList<>(packet.suggestions().size());
			for (ClientboundCommandSuggestionsPacket.Entry e : packet.suggestions()) {
				items.add(new CommandCapture.Item(e.text(), e.tooltip().map(Component::getString).orElse(null)));
			}
			log.event("suggestions", CommandCapture.suggestions(CAPTURE.take(packet.id()), packet.id(), packet.start(),
					packet.length(), items), System.currentTimeMillis());
		} catch (RuntimeException e) {
			fail(e);
		}
	}

	/** The command tree as just rebuilt from the server's packet. */
	public static void tree(ClientPacketListener listener) {
		CaptureLog log = log();
		if (log == null) return;
		try {
			Map<String, CommandCapture.Root> roots = new LinkedHashMap<>();
			for (CommandNode<?> root : listener.getCommands().getRoot().getChildren()) {
				if (!(root instanceof LiteralCommandNode<?>)) continue;
				List<String> literals = new ArrayList<>();
				Map<String, String> args = new LinkedHashMap<>();
				for (CommandNode<?> c : root.getChildren()) {
					if (c instanceof LiteralCommandNode<?> l) literals.add(l.getLiteral());
					else if (c instanceof ArgumentCommandNode<?, ?> a) {
						String provider = null;
						if (a.getCustomSuggestions() != null) {
							var name = SuggestionProviders.getName(a.getCustomSuggestions());
							provider = name == null ? "custom" : name.toString();
						}
						args.put(a.getName(), provider);
					}
				}
				roots.put(root.getName(), new CommandCapture.Root(literals, args));
			}
			CubeWheelConfig cfg = CubeWheelClient.config().current();
			log.event("commands_tree", CommandCapture.tree(ServerGate.currentHost().orElse(null),
					ServerGate.gamemode(cfg).name(), roots), System.currentTimeMillis());
		} catch (RuntimeException e) {
			fail(e);
		}
	}

	private static void fail(RuntimeException e) {
		if (!failureLogged) CubeWheelClient.LOG.error("[cubewheel] command capture failed", e);
		failureLogged = true;
	}
}
