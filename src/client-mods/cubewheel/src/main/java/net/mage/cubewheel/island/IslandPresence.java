package net.mage.cubewheel.island;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Whether you are on your own Skyblock island. ManaCube Skyblock's sidebar names the world you are in: "⌖ ᴡᴏʀʟᴅ:
 * VetaPhoenix79" on an island (the island owner's name, which is not yours when you are on a teammate's island),
 * "ᴡᴏʀʟᴅ: Spawn", "ᴡᴏʀʟᴅ: Hell" elsewhere (captures 2026-12-12). Your island's name is learned: after you send
 * {@code /is go} or {@code /is home…}, the next world the sidebar names within {@link #WINDOW_MS} is your island.
 * Remembered per player in a small file. Pure apart from the file: no Minecraft imports.
 */
public final class IslandPresence {
	private static final Logger LOG = LoggerFactory.getLogger("cubewheel");
	/** How long after /is go or /is home a new sidebar world counts as your island. */
	static final long WINDOW_MS = 20_000;
	private static final Pattern FORMATTING = Pattern.compile("§.");
	/** "World: X", in plain or small-capital letters, after any icon. */
	private static final Pattern WORLD_LINE = Pattern.compile("(?i)(?:world|ᴡᴏʀʟᴅ)\\s*:\\s*(.+)$");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path file;
	/** Player name (lower case) to their island's world name as the sidebar shows it. */
	private Map<String, String> islands = new HashMap<>();
	private String world;
	private long pendingUntil;
	private String pendingFrom;

	public IslandPresence(Path file) {
		this.file = file;
	}

	public void load() {
		if (file == null || !Files.exists(file)) return;
		try {
			Map<?, ?> m = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Map.class);
			if (m == null) return;
			Map<String, String> out = new HashMap<>();
			for (Map.Entry<?, ?> e : m.entrySet()) if (e.getKey() != null && e.getValue() != null) out.put(e.getKey().toString(), e.getValue().toString());
			islands = out;
		} catch (Exception e) {
			LOG.warn("[cubewheel] could not read {}: {}", file, e.toString());
		}
	}

	private void save() {
		if (file == null) return;
		try {
			Files.writeString(file, GSON.toJson(islands), StandardCharsets.UTF_8);
		} catch (Exception e) {
			LOG.warn("[cubewheel] could not write {}: {}", file, e.toString());
		}
	}

	/** The world named on the sidebar ("VetaPhoenix79", "Spawn"), or null when no line names one. */
	public static String worldOf(List<String> sidebar) {
		if (sidebar == null) return null;
		for (String raw : sidebar) {
			if (raw == null) continue;
			Matcher m = WORLD_LINE.matcher(FORMATTING.matcher(raw).replaceAll("").trim());
			if (m.find()) {
				String v = m.group(1).trim();
				if (!v.isEmpty()) return v;
			}
		}
		return null;
	}

	/** A command you sent: /is go and /is home… arm the learning window. */
	public void sent(String command, long now) {
		if (command == null) return;
		String c = command.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
		if (c.startsWith("/")) c = c.substring(1);
		if (c.equals("is go") || c.equals("is home") || c.startsWith("is home ") || c.equals("island go") || c.equals("island home")) {
			pendingUntil = now + WINDOW_MS;
			pendingFrom = world;
		}
	}

	/** The sidebar's current world (null when it names none); learns your island while the window is open. */
	public void world(String player, String current, long now) {
		if (current == null) return;
		boolean changed = !current.equals(world);
		world = current;
		if (player == null || pendingUntil == 0) return;
		if (now > pendingUntil) {
			pendingUntil = 0;
			return;
		}
		if (changed && !current.equals(pendingFrom)) {
			pendingUntil = 0;
			String key = player.toLowerCase(Locale.ROOT);
			if (!current.equals(islands.get(key))) {
				islands.put(key, current);
				save();
			}
		}
	}

	/**
	 * Whether you are on your own island: true or false once your island is known (or the world bears your own
	 * name), null while it is not, or when the sidebar names no world.
	 */
	public Boolean onOwnIsland(String player) {
		if (player == null || world == null) return null;
		if (world.equalsIgnoreCase(player)) return true;
		String mine = islands.get(player.toLowerCase(Locale.ROOT));
		return mine == null ? null : mine.equals(world);
	}

	/** Tests only. */
	String island(String player) {
		return islands.get(player.toLowerCase(Locale.ROOT));
	}
}
