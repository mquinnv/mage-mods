package net.mage.cubewheel.config;

import net.mage.cubewheel.ClientActions;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import net.mage.cubewheel.hud.HudLayout;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Loads, validates and saves cubewheel.json. Pure: no Minecraft/Fabric imports. */
public final class ConfigStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	/** A refresh run sends at most this many commands. */
	public static final int MAX_REFRESH_COMMANDS = 8;

	private final Path file;
	private CubeWheelConfig current;
	private boolean lastLoadOk = true;
	private List<String> warnings = List.of();

	/** The config version loading upgrades to: the current one, except in tests of the earlier upgrades. */
	private final int target;

	public ConfigStore(Path file) {
		this(file, DefaultConfig.CONFIG_VERSION);
	}

	/**
	 * Tests only: a store whose loads upgrade only as far as {@code target}, so an upgrade step can be checked
	 * without the later ones (version 20 replaces both wheels) building on top of it.
	 */
	ConfigStore(Path file, int target) {
		this.file = file;
		this.target = target;
	}

	public CubeWheelConfig current() {
		if (current == null) current = DefaultConfig.create();
		return current;
	}

	/**
	 * False when the most recent reload() returned an error, i.e. the file on disk is not what is in
	 * memory; callers must then not save(), or they would overwrite the user's (broken) file.
	 */
	public boolean lastLoadOk() {
		return lastLoadOk;
	}

	/** Non-fatal problems of the last successful load (e.g. an event entry that was ignored). */
	public List<String> warnings() {
		return warnings;
	}

	/** Returns null on success, otherwise an error message (previous config is kept). */
	public String reload() {
		String err = load();
		lastLoadOk = err == null;
		return err;
	}

	private String load() {
		if (!Files.exists(file)) {
			current = DefaultConfig.create();
			try {
				save();
			} catch (IOException | RuntimeException e) {
				return "cubewheel.json: could not write defaults: " + e.getMessage();
			}
			return null;
		}
		CubeWheelConfig parsed;
		try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			JsonReader r = new JsonReader(in);
			r.setStrictness(Strictness.STRICT);
			parsed = GSON.fromJson(r, CubeWheelConfig.class);
			if (r.peek() != JsonToken.END_DOCUMENT) throw new JsonParseException("trailing content");
		} catch (JsonParseException | IOException | IllegalStateException e) {
			if (current == null) current = DefaultConfig.create();
			return "cubewheel.json: " + e.getMessage();
		}
		if (parsed == null) parsed = DefaultConfig.create();
		List<String> problems = new ArrayList<>();
		boolean migrated = migrate(parsed, problems, target);
		ConfigNormalizer.normalize(parsed, problems);
		warnings = List.copyOf(problems);
		current = parsed;
		if (migrated) {
			// Write the upgrade back so it happens once: a value the user sets afterwards is kept.
			try {
				save();
			} catch (IOException | RuntimeException e) {
				// Not fatal: the upgrade is applied in memory and simply repeats on the next load.
			}
		}
		return null;
	}

	/**
	 * One-time upgrades of files older than {@link DefaultConfig#CONFIG_VERSION}; returns true if the file
	 * should be written back. Version 2: an untouched old HUD default (6, later 8) becomes 10. Version 3: the
	 * wheel is replaced by the new default layout; leaves you added are kept under More › Custom (reported in
	 * {@code notes}, which end up in {@link #warnings()} and the log). Version 4: the new Jobs panel takes the
	 * offset of your top-left panels (the lowest one), so it stacks below them instead of sitting above them.
	 * Version 5: the tracker leaves the top right for a panel that takes the Jobs panel's corner and offset, so it
	 * stacks under it. Version 6: chains of outer tiers become arcs.
	 * Version 8: a wheel with no Settings entry gains one at the end of {@link DefaultConfig#MORE} (top level if
	 * that ring is missing or full). Version 9: the Golden Knight's boss warp rule is added (see below). Version 10:
	 * the Isles slice becomes a ring of the isles with the places under each ({@link WheelUpgrade#islesRing}), and
	 * the Tangleroot warp is singular everywhere ({@link WheelUpgrade#tanglerootSingular}, boss warp rules too).
	 * Version 11: each isle in the Isles ring gains the default places under it that it lacks
	 * ({@link WheelUpgrade#isleArcs}). Version 12: the Great Wolf's boss warp rule, and its place under Wolfhaven.
	 * Version 13: the top-level Party quests slice becomes Party ({@link WheelUpgrade#partySlice}).
	 * Version 15: Craft on both wheels, Sell on Skyblock's ({@link WheelUpgrade#craftAndSell}). Version 16: Heal
	 * with Fly, Feed and Craft on Skyblock's ({@link WheelUpgrade#skyblockHeal}). Version 17: /is and the Boss event
	 * slice on Skyblock's ({@link WheelUpgrade#skyblockBossAndIsland}). Version 18: the {@code manaNames} toggles (Jade and
	 * subtitles); a file with no section gets both on, filled by {@link ConfigNormalizer}, so nothing to migrate.
	 * Version 19: Survival's Heal slice becomes the Commands bar ({@link WheelUpgrade#commandsBar}), and Skyblock's wheel
	 * is rebuilt in Survival's slot order with your own entries under More › Custom and Survival's TPA friends copied
	 * onto its TPA slice ({@link WheelUpgrade#skyblockParity}). Version 20: both wheels become the new fourteen-slice
	 * layouts with no More ring ({@link WheelUpgrade#rebuild}); the upgrades before it build on the frozen version 19
	 * defaults ({@link V19Defaults}). Version 21: the Bosses slice moves into the Boss event slice's arc
	 * ({@link WheelUpgrade#bossesIntoBossSlice}). Version 22: Skyblock's Team slice splits between Island's and Tasks'
	 * arcs ({@link WheelUpgrade#teamIntoIsland}). Version 23: Fly's feather becomes an elytra
	 * ({@link WheelUpgrade#flyElytra}); an icon you chose yourself stays.
	 */
	private static boolean migrate(CubeWheelConfig c, List<String> notes, int target) {
		if (c.configVersion >= target) return false;
		boolean hadSkyblock = c.wheelSkyblock != null;
		if (c.configVersion < 2 && c.tracker != null && (c.tracker.hudMaxLines == 6 || c.tracker.hudMaxLines == 8)) {
			c.tracker.hudMaxLines = DefaultConfig.HUD_MAX_LINES;
		}
		if (c.configVersion < 3 && c.wheel != null) {
			WheelUpgrade.Result r = WheelUpgrade.upgrade(ConfigNormalizer.normalizeNodes(c.wheel));
			c.wheel = r.wheel();
			notes.add(r.moved().isEmpty()
					? "wheel upgraded to the new default layout"
					: "wheel upgraded to the new default layout; your entries were moved to " + DefaultConfig.MORE + " › "
							+ WheelUpgrade.CUSTOM + ": " + String.join(", ", r.moved()));
		}
		if (c.configVersion < 4 && c.tracker != null) {
			if (c.tracker.jobsPanel == null) c.tracker.jobsPanel = new CubeWheelConfig.JobsPanel();
			c.tracker.jobsPanel.position = jobsPanelPosition(c);
		}
		if (c.configVersion < 5 && c.tracker != null) {
			CubeWheelConfig.Position j = c.tracker.jobsPanel == null ? null : c.tracker.jobsPanel.position;
			c.tracker.position = j == null ? DefaultConfig.trackerPosition() : new CubeWheelConfig.Position(j.corner, j.x, j.y);
		}
		if (c.configVersion < 6 && c.wheel != null && WheelUpgrade.chainsToArcs(c.wheel)) {
			notes.add("wheel: entries beyond a slice now fan out around it (arcs) instead of sticking out");
		}
		// The boss rules new in versions 7 (the Cursed Witch's own warp) and 9 (the Golden Knight's) go first, ahead
		// of the world rules; rules you removed on purpose stay removed.
		if (c.configVersion < 7 && c.events != null && c.events.bossWarps != null) {
			c.events.bossWarps = withRuleFirst(c.events.bossWarps, "(?i)cursed witch");
		}
		if (c.configVersion < 8 && c.wheel != null && addSettingsLeaf(c.wheel)) {
			notes.add("wheel: added " + DefaultConfig.MORE + " › Settings (also /cubewheel)");
		}
		if (c.configVersion < 9 && c.events != null && c.events.bossWarps != null) {
			c.events.bossWarps = withRuleFirst(c.events.bossWarps, "(?i)golden knight");
		}
		if (c.configVersion < 10) {
			if (c.wheel != null && WheelUpgrade.islesRing(c.wheel)) {
				notes.add("wheel: Isles opens a ring of the isles, each with the places under it (Mana Golem, Tangleroot outside, …)");
			}
			if (c.wheel != null) WheelUpgrade.tanglerootSingular(c.wheel);
			if (c.events != null && c.events.bossWarps != null) {
				c.events.bossWarps.replaceAll((k, v) -> "/warp tangleroots".equals(v) ? "/warp tangleroot" : v);
			}
		}
		if (c.configVersion < 11 && c.wheel != null && WheelUpgrade.isleArcs(c.wheel)) {
			notes.add("wheel: the Isles ring's isles gained the places under them that were missing (the Mana Pond under Sandara)");
		}
		if (c.configVersion < 12) {
			// The Great Wolf's own warp (Michael 2026-10-08): a boss rule ahead of the world rules, and a place under
			// Wolfhaven in the Isles ring.
			if (c.events != null && c.events.bossWarps != null) c.events.bossWarps = withRuleFirst(c.events.bossWarps, "(?i)great ?wolf");
			if (c.wheel != null && WheelUpgrade.isleArcs(c.wheel)) notes.add("wheel: Great Wolf under Wolfhaven in the Isles ring");
		}
		if (c.configVersion < 13 && c.wheel != null && WheelUpgrade.partySlice(c.wheel)) {
			notes.add("wheel: the Party quests slice is now Party (/party), with Party quests in its arc");
		}
		if (c.configVersion < 14 && c.wheel != null && WheelUpgrade.sandaraPond(c.wheel)) {
			notes.add("wheel: the pond under Sandara now goes to /warp sandarapond (the main pond stays under More › Warps › Server warps)");
		}
		if (c.configVersion < 15) {
			if (!WheelUpgrade.craftAndSell(c.wheel, false).isEmpty()) notes.add("wheel: added Craft (/craft)");
			List<String> sb = WheelUpgrade.craftAndSell(c.wheelSkyblock, true);
			if (!sb.isEmpty()) notes.add("Skyblock wheel: added " + String.join(" and ", sb));
		}
		if (c.configVersion < 16 && WheelUpgrade.skyblockHeal(c.wheelSkyblock)) {
			notes.add("Skyblock wheel: added Heal (/heal) with Fly, Feed and Craft in its arc");
		}
		if (c.configVersion < 17) {
			List<String> sb = WheelUpgrade.skyblockBossAndIsland(c.wheelSkyblock);
			if (!sb.isEmpty()) notes.add("Skyblock wheel: added " + String.join(" and ", sb));
		}
		if (c.configVersion < 19) {
			if (WheelUpgrade.commandsBar(c.wheel)) {
				notes.add("wheel: Heal is now the Commands bar (Heal, Fly, Feed, Craft); a click sends the one you last took");
			}
			boolean had = c.wheelSkyblock != null;
			WheelUpgrade.Result r = WheelUpgrade.skyblockParity(had ? ConfigNormalizer.normalizeNodes(c.wheelSkyblock) : null, c.wheel);
			c.wheelSkyblock = r.wheel();
			if (had) {
				notes.add("Skyblock wheel: rebuilt in Survival's slot order (Tasks, Sell all, the Commands bar, Worlds with the"
						+ " places under each, Team, Daily reward, TPA)" + (r.moved().isEmpty() ? ""
								: "; your entries were moved to " + DefaultConfig.MORE + " › " + WheelUpgrade.CUSTOM + ": "
										+ String.join(", ", r.moved())));
			}
		}
		if (c.configVersion < 20 && target >= 20) {
			// Both wheels become the version 20 layouts (fourteen slices each, no More ring; the top ring's centre dot
			// opens the settings), keeping your TPA friends, the Commands bar's arc, pinned homes and your own entries.
			if (c.wheel != null) {
				WheelUpgrade.Result r = WheelUpgrade.rebuild(ConfigNormalizer.normalizeNodes(c.wheel), DefaultConfig.wheel(),
						V19Defaults.survival());
				c.wheel = r.wheel();
				notes.add("wheel: new layout (Teleporter with the worlds, Bosses, more shops; no More ring, the centre dot"
						+ " opens the settings)" + custom(r));
			}
			if (hadSkyblock && c.wheelSkyblock != null) {
				WheelUpgrade.Result r = WheelUpgrade.rebuild(ConfigNormalizer.normalizeNodes(c.wheelSkyblock),
						DefaultConfig.skyblockWheel(), V19Defaults.skyblock());
				c.wheelSkyblock = r.wheel();
				notes.add("Skyblock wheel: new layout (Hell island warps, Spawn's warps, Worlds with Skyblock's own places,"
						+ " Templates, Bosses; no More ring)" + custom(r));
			} else {
				// A file from before Skyblock had its own wheel: the new default, with Survival's TPA friends.
				c.wheelSkyblock = DefaultConfig.skyblockWheel();
				if (c.wheel != null) WheelUpgrade.copyTpaFriends(c.wheel, c.wheelSkyblock);
			}
		}
		if (c.configVersion < 21 && target >= 21) {
			// The Bosses slice's arc moves into the Boss event slice: "No boss" now sends /warp Boss. Fourteen slices
			// become thirteen on both wheels, still in the same order.
			if (WheelUpgrade.bossesIntoBossSlice(c.wheel)) notes.add("wheel: Bosses moved into the Boss event slice");
			if (WheelUpgrade.bossesIntoBossSlice(c.wheelSkyblock)) notes.add("Skyblock wheel: Bosses moved into the Boss event slice");
		}
		if (c.configVersion < 22 && target >= 22) {
			// Skyblock's Team slice goes: Team, Island quests and Templates join Island's arc, Prestige and Challenges
			// (with their shops) Tasks' arc.
			if (WheelUpgrade.teamIntoIsland(c.wheelSkyblock)) notes.add("Skyblock wheel: the Team slice is gone; Team, Island quests and Templates are on Island, Prestige and Challenges on Tasks");
			if (WheelUpgrade.vaultsTidy(c.wheel, false)) notes.add("wheel: Vaults has the SVA vault; the ender chest is gone (it is part of /pv now)");
			if (WheelUpgrade.vaultsTidy(c.wheelSkyblock, true)) notes.add("Skyblock wheel: Vaults opens /pv, with the island vault and SVA vault nearest; the ender chest is gone");
			if (WheelUpgrade.shopAuctionInMiddle(c.wheelSkyblock)) notes.add("Skyblock wheel: Auction house is now the nearest Shop entry, Kilton beside it");
		}
		if (c.configVersion < 23 && target >= 23) {
			// Both calls run: each wheel has its own Fly.
			if (WheelUpgrade.flyElytra(c.wheel) | WheelUpgrade.flyElytra(c.wheelSkyblock)) notes.add("wheel: Fly's icon is now an elytra");
		}
		c.configVersion = target;
		return true;
	}

	private static String custom(WheelUpgrade.Result r) {
		return r.moved().isEmpty() ? "" : "; your entries were moved to " + WheelUpgrade.CUSTOM + ": " + String.join(", ", r.moved());
	}

	/** {@code rules} with the default rule for {@code key} put first, unless the file already has that key. */
	private static Map<String, String> withRuleFirst(Map<String, String> rules, String key) {
		Map<String, String> merged = new LinkedHashMap<>();
		if (!rules.containsKey(key)) merged.put(key, DefaultConfig.bossWarps().get(key));
		merged.putAll(rules);
		return merged;
	}

	/**
	 * Appends the Settings leaf to the top-level More ring, or to the top level when that ring is missing or already
	 * holds eight entries; does nothing (false) when a node anywhere already sends {@code cubewheel:settings}.
	 */
	private static boolean addSettingsLeaf(List<WheelNode> wheel) {
		for (WheelNode n : WheelUpgrade.walk(wheel)) {
			if (n.command != null && "settings".equals(ClientActions.name(n.command))) return false;
		}
		for (WheelNode n : wheel) {
			if (n != null && DefaultConfig.MORE.equals(n.label) && n.children != null && n.dynamic == null && n.children.size() < 8) {
				n.children.add(V19Defaults.settingsLeaf());
				return true;
			}
		}
		wheel.add(V19Defaults.settingsLeaf());
		return true;
	}

	/** The top-left offset of the lowest existing top-left panel (events, boosters, cooldowns), else the default. */
	static CubeWheelConfig.Position jobsPanelPosition(CubeWheelConfig c) {
		CubeWheelConfig.Position best = null;
		List<CubeWheelConfig.Position> existing = new ArrayList<>();
		if (c.events != null) existing.add(c.events.position);
		if (c.boosters != null) existing.add(c.boosters.position);
		if (c.cooldowns != null) existing.add(c.cooldowns.position);
		for (CubeWheelConfig.Position p : existing) {
			if (p == null || HudLayout.Corner.parse(p.corner) != HudLayout.Corner.TOP_LEFT) continue;
			if (best == null || p.y > best.y) best = p;
		}
		return best == null ? DefaultConfig.jobsPanelPosition()
				: new CubeWheelConfig.Position(HudLayout.Corner.TOP_LEFT.id(), best.x, best.y);
	}

	public void save() throws IOException {
		write(current());
	}

	private void write(CubeWheelConfig c) throws IOException {
		Path parent = file.getParent();
		if (parent != null) Files.createDirectories(parent);
		try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
			GSON.toJson(c, w);
		}
	}

	/** A deep copy (a Gson round-trip, as the file is read and written) that shares no mutable objects with {@code c}. */
	public static CubeWheelConfig copyOf(CubeWheelConfig c) {
		return GSON.fromJson(GSON.toJson(c), CubeWheelConfig.class);
	}

	/**
	 * Validates {@code draft} (see {@link ConfigNormalizer}), makes it the live config and writes it to the file;
	 * returns the normalisation warnings. Works even after a failed load, overwriting the broken file (the settings
	 * screen's own save), unlike the keybind toggles. If the write fails the exception propagates and neither
	 * {@link #current()} nor {@link #lastLoadOk()} changes.
	 */
	public List<String> apply(CubeWheelConfig draft) throws IOException {
		draft.configVersion = DefaultConfig.CONFIG_VERSION;
		List<String> problems = new ArrayList<>();
		ConfigNormalizer.normalize(draft, problems);
		write(draft); // before the swap, so an IOException leaves the live state untouched
		current = draft;
		lastLoadOk = true;
		warnings = List.copyOf(problems);
		return warnings;
	}
}
