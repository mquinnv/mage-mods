package net.mage.cubewheel.config;

import java.util.List;
import java.util.Map;
import net.mage.cubewheel.sidebar.Gamemode;

public final class CubeWheelConfig {
	/**
	 * Format version of this file; 0 (absent) = written before versioning. Loading migrates older files
	 * once and writes them back, see ConfigStore.
	 */
	public int configVersion;
	public boolean enabled = true;
	public List<String> serverHosts;
	public int vaultCount = 3;
	public int listThreshold = 8;
	/** Quiet wheel: a slice's outer entries stay hidden until the slice is pointed at. */
	public boolean quietWheel;
	public Tracker tracker = new Tracker();
	/** Booster countdowns parsed from chat. */
	public Boosters boosters = new Boosters();
	/** Scheduled Survival events with countdowns and "starts soon" alerts. */
	public Events events = new Events();
	/** Countdowns for custom-item abilities whose lore has a cooldown. */
	public Cooldowns cooldowns = new Cooldowns();
	/** SVA catalog screen and tooltip line, from ManaCube's public API. */
	public Svas svas = new Svas();
	/** The "Daily reward" (/cow) slice badge. */
	public DailyReward dailyReward = new DailyReward();
	/** The "Status" panel: armor set, coordinates, biome, light, FPS, speed and time. */
	public Status status = new Status();

	public Charms charms = new Charms();
	public Focus focus = new Focus();
	/** The mcMMO skills panel: levels and recent progress per skill. */
	public Skills skills = new Skills();
	/** The popup under the crosshair when local counting adds progress to a tracked entry. */
	public Toast toast = new Toast();
	/** The coloured floor under a targeted mob, in either view. */
	public MobFloor mobFloor = new MobFloor();

	public static final class MobFloor {
		public boolean enabled = true;
	}

	/** Help for playing in first person. */
	public FirstPerson firstPerson = new FirstPerson();

	public static final class FirstPerson {
		/** Mark the block face a click would act on, while the camera is in first person. */
		public boolean targetMarker = true;
	}

	/** Help for playing in third person. */
	public ThirdPerson thirdPerson = new ThirdPerson();

	public static final class ThirdPerson {
		/** Mark the block face (or the spot on a mob) a click would act on, while the camera is in third person. */
		public boolean targetMarker = true;
	}
	/** Names for ManaCube's custom-model mobs in Jade and in sound subtitles. */
	public ManaNames manaNames = new ManaNames();

	/** Jade shows a model mob's name and health; subtitles name a model mob's sounds. */
	public static final class ManaNames {
		public boolean jade = true;
		public boolean subtitles = true;
	}

	/** "+1 Mana Wolves  ~10/74" under the crosshair while a live counter goes up. */
	public static final class Toast {
		public boolean enabled = true;
		/** How long it stays fully visible after the last increment, 0.5-5.0; a short fade follows. */
		public double seconds = DefaultConfig.TOAST_SECONDS;
	}

	/** The Charms panel: inventory fill, the worn amulet and carried talismans, vault fill. */
	public static final class Charms {
		public boolean enabled = true;
		public Position position = DefaultConfig.charmsPosition();
	}

	/** The Focus panel: the entry you last made progress on, with a big progress bar, pace and rewards. */
	public static final class Focus {
		public boolean enabled = true;
		public Position position = DefaultConfig.focusPosition();
	}

	/** The mcMMO skills panel: "recent" lists skills trained in the last {@link #recentMinutes}, "all" every known skill. */
	public static final class Skills {
		public boolean enabled = true;
		/** "recent" or "all". */
		public String show = "recent";
		/** In "recent" mode, how long a skill stays listed after its last gain, 1-120. */
		public int recentMinutes = 10;
		/** The most rows shown in "recent" mode, 1-17. */
		public int max = 6;
		/** Also list Smelting, a child skill that does not count to the power level. */
		public boolean showChild = false;
		public Position position = DefaultConfig.skillsPosition();
	}

	/**
	 * Quick keys: the command each of the {@link #KEYS} "Quick command N" keys sends when pressed (blank: the key
	 * does nothing). Michael 2026-10-08: "i need a quick way to get to /home armor".
	 */
	public static final class Quick {
		public static final int KEYS = 3;
		public java.util.List<String> commands = new java.util.ArrayList<>(java.util.Collections.nCopies(KEYS, ""));

		/** The command of key {@code i} (0-based), "" when unset. */
		public String command(int i) {
			return commands == null || i < 0 || i >= commands.size() || commands.get(i) == null ? "" : commands.get(i);
		}

		public void setCommand(int i, String command) {
			if (commands == null) commands = new java.util.ArrayList<>();
			while (commands.size() <= i) commands.add("");
			commands.set(i, command == null ? "" : command.trim());
		}
	}

	public Quick quick = new Quick();

	public static final class Status {
		public boolean enabled = true;
		/** Show the gear row: armor and held items, the worn set ("Phoenix 4/4") and its set bonus. */
		public boolean armor = true;
		/** Top left; registered first, so the Jobs and Tracker panels stack under it. */
		public Position position = DefaultConfig.statusPosition();
	}
	public List<WheelNode> wheel;
	/** The wheel the key opens in Skyblock; Survival and every other mode use {@link #wheel}. */
	public List<WheelNode> wheelSkyblock;

	/** The wheel of {@code m}: Skyblock has its own, every other mode uses Survival's. */
	public List<WheelNode> wheelFor(Gamemode m) {
		return m == Gamemode.SKYBLOCK ? wheelSkyblock : wheel;
	}

	public void setWheelFor(Gamemode m, List<WheelNode> nodes) {
		if (m == Gamemode.SKYBLOCK) wheelSkyblock = nodes;
		else wheel = nodes;
	}

	public static final class Svas {
		/** Master switch: when false nothing is fetched and the catalog key does nothing. */
		public boolean enabled = true;
		/** Append "✦ SVA · Circulation: N" to tooltips of items whose name is an SVA's. */
		public boolean tooltip = true;
	}

	/**
	 * Where a HUD panel sits: a screen corner ("top_left", "top_right", "bottom_left", "bottom_right") plus
	 * an offset in GUI pixels from that corner. Panels in the same corner stack instead of overlapping.
	 */
	public static final class Position {
		public String corner = "top_left";
		public int x = 4;
		public int y = 4;
		/**
		 * Only for "custom" (dragged): which screen line x is measured from, "left", "center" or "right", and y,
		 * "top", "middle" or "bottom" (see HudLayout.Anchor). Missing = an old top-left position, re-anchored the
		 * first time it is drawn.
		 */
		public String anchorX;
		public String anchorY;

		public Position() {}

		public Position(String corner, int x, int y) {
			this.corner = corner;
			this.x = x;
			this.y = y;
		}
	}

	public static final class Events {
		/** Master switch for the panel and the alerts. */
		public boolean enabled = true;
		/** Panel on/off (saved by the "Toggle event HUD" key); alerts do not depend on it. */
		public boolean hudVisible = true;
		/** How many upcoming events the panel lists, 1-10. */
		public int show = 3;
		/** Chat alert this many minutes before a start, 0-60; 0 = no alerts. */
		public int alertMinutes = 5;
		/** Time zone for entries without their own; the wiki's "EST" times are New York wall-clock times. */
		public String timezone = DefaultConfig.EVENTS_TIMEZONE;
		/** The schedule; null = the defaults from ManaCube's wiki. */
		public List<EventDef> schedule;
		public Position position = DefaultConfig.eventsPosition();
		/**
		 * Boss spawn location regex -> command the "Boss event" slice sends; the first match wins. null = the
		 * defaults (Boss Arena -> /warp boss, each Mana world -> /warp <world>).
		 */
		public Map<String, String> bossWarps;
		/** The "Boss event" slice shows a spawn this many minutes after its last sign of life (spawn, or a kill it made), 1-180. */
		public int bossMinutes = 5;
	}

	/**
	 * The /cow reward badge. ManaCube's real reset rule is unknown, so a tier counts as available again this
	 * long after your claim, unless the /cow menu stated an exact time.
	 */
	public static final class DailyReward {
		/** Badge on the "Daily reward" slice; when false the slice is a plain /cow entry. */
		public boolean enabled = true;
		/** 1-168. */
		public int dailyHours = 24;
		/** 1-60. */
		public int weeklyDays = 7;
		/** 1-60. */
		public int monthlyDays = 30;
		/** Regex on a menu title: such menus are read for "Available in 13h 2m" lore. "" = only after /cow. */
		public String menuTitlePattern = DefaultConfig.COW_MENU_TITLE;
	}

	/** One scheduled event: {@code when} is "at 08:00, 13:00" or "every 3h from 00:15" (see EventSchedule). */
	public static final class EventDef {
		public String name;
		public String when;
		/** Optional; falls back to {@code events.timezone}. */
		public String timezone;
		public boolean enabled = true;
		/** Always listed in the Events panel, after the soonest ones if it is not among them (missing = false). */
		public boolean pinned;

		public EventDef() {}

		public EventDef(String name, String when) {
			this.name = name;
			this.when = when;
		}
	}

	public static final class Cooldowns {
		/** Start countdowns when you use such an item, and show the panel. */
		public boolean enabled = true;
		/** Also show the held item's "Uses: N" lore value. */
		public boolean showUses = true;
		/** Also track mcMMO super-ability cooldowns (Super Breaker, Tree Feller, ...) from their messages. */
		public boolean mcmmo = true;
		/**
		 * Server commands with a cooldown -> placeholder length ("5m"), counted down after the server confirms
		 * the command and corrected from its refusals (see CommandCooldowns). null = the defaults ({"/heal": "5m"}).
		 */
		public Map<String, String> commands;
		public Position position = DefaultConfig.cooldownsPosition();
	}

	public static final class Boosters {
		/** Parse booster chat messages and show the countdown panel. */
		public boolean enabled = true;
		public Position position = DefaultConfig.boostersPosition();
	}

	public static final class Tracker {
		public double nearThreshold = 0.8;
		public int hudMaxLines = DefaultConfig.HUD_MAX_LINES;
		public boolean hudVisible = true;
		public Map<String, String> sources;
		/** Sent one at a time by the "Refresh trackers" key; each should open a progress menu. */
		public List<String> refreshCommands;
		/** The same for Skyblock: the commands the refresh key sends while the sidebar says Skyblock. */
		public List<String> skyblockRefreshCommands;
		/** Sidebar key ("Skills") -> regex on trackable names whose current value follows it live. */
		public Map<String, String> sidebarLinks;
		/**
		 * Regex on the sidebar title: menu scanning, refresh runs and local counting only run while it
		 * matches (ManaCube hosts other gamemodes on the same address). "" switches this check off.
		 */
		public String survivalSidebarPattern = DefaultConfig.SURVIVAL_SIDEBAR;
		/** Regex on the sidebar title that says the player is in Skyblock. "" means Skyblock is never detected. */
		public String skyblockSidebarPattern = DefaultConfig.SKYBLOCK_SIDEBAR;

		/** The refresh commands for {@code m}: Skyblock has its own list, every other mode uses {@code refreshCommands}. */
		public List<String> refreshCommandsFor(Gamemode m) {
			return m == Gamemode.SKYBLOCK ? skyblockRefreshCommands : refreshCommands;
		}
		/**
		 * HUD entries for the world you are in: "sort" (default) lists entries naming the current world first
		 * (after pinned ones) and other worlds' last, "hide" drops other worlds' unpinned entries, "off".
		 */
		public String worldFilter = "sort";
		/** Local counting: live "~" estimates between menu reads. */
		public Local local = new Local();
		/** The left-hand "Jobs" panel; while on, job entries leave the tracker HUD. */
		public JobsPanel jobsPanel = new JobsPanel();
		/** Where the "Tracker" panel sits; in the Jobs panel's corner it stacks under it. */
		public Position position = DefaultConfig.trackerPosition();
	}

	public static final class JobsPanel {
		/** Panel on/off (saved by the "Toggle jobs panel" key). */
		public boolean enabled = true;
		public Position position = DefaultConfig.jobsPanelPosition();
	}

	public static final class Local {
		/** Master switch; when false nothing is counted and stored estimates are not shown (not deleted). */
		public boolean enabled = true;
		public boolean blocks = true;
		public boolean kills = true;
		public boolean fish = true;
		/** Count shears used on sheep (and other shearables) once the server confirms the shear. */
		public boolean shear = true;
		/** Count empty buckets used on cows (and other milkable mobs) once the server keeps the milk bucket. */
		public boolean milk = true;
		/**
		 * Count blocks the server breaks for you (mcMMO Tree Feller, harvester/hammer area tools): server block
		 * updates to air right after your own break, near it. Needs {@code blocks}.
		 */
		public boolean areaBreaks = true;
		/** World names recognised at the start of an objective's noun ("Wolfhaven Resources"). */
		public List<String> worlds;
		/** Worlds that count as "special worlds (/worlds)". */
		public List<String> specialWorlds;
	}
}
