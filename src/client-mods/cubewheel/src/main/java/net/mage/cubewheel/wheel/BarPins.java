package net.mage.cubewheel.wheel;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Each command bar's pinned command ({@link CommandBar}), keyed "wheel:bar label", kept in
 * {@code config/cubewheel-bars.json} so pins outlive a restart without rewriting cubewheel.json on every click. With no
 * file (tests, before init) it only remembers in memory. Pure: no Minecraft/Fabric imports.
 */
public final class BarPins implements CommandBar.Pins {
	private static final Logger LOG = LoggerFactory.getLogger("cubewheel");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Type MAP = new TypeToken<LinkedHashMap<String, String>>() {}.getType();

	private final Path file;
	private final Map<String, String> pins = new LinkedHashMap<>();

	/** {@code file} may be null: pins are then kept in memory only. */
	public BarPins(Path file) {
		this.file = file;
	}

	/** Reads the file; a missing or broken one leaves no pins (every bar starts at its first entry). */
	public synchronized void load() {
		pins.clear();
		if (file == null || !Files.exists(file)) return;
		try {
			Map<String, String> m = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), MAP);
			if (m != null) m.forEach((k, v) -> {
				if (k != null && v != null && !v.isBlank()) pins.put(k, v);
			});
		} catch (IOException | JsonParseException | IllegalStateException e) {
			LOG.warn("[cubewheel] {} unreadable, bars start at their first command: {}", file.getFileName(), e.getMessage());
		}
	}

	@Override
	public synchronized String get(String key) {
		return pins.get(key);
	}

	/** Pins {@code command} for {@code key}; writes the file only when the pin changed. */
	@Override
	public synchronized void pin(String key, String command) {
		if (key == null || command == null || command.isBlank()) return;
		if (Objects.equals(pins.put(key, command), command)) return;
		save();
	}

	private void save() {
		if (file == null) return;
		try {
			Path parent = file.getParent();
			if (parent != null) Files.createDirectories(parent);
			Files.writeString(file, GSON.toJson(pins, MAP), StandardCharsets.UTF_8);
		} catch (IOException e) {
			LOG.warn("[cubewheel] could not write {}: {}", file.getFileName(), e.getMessage());
		}
	}
}
