package net.mage.cubewheel.wheel;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.mage.cubewheel.config.DefaultConfig;
import net.mage.cubewheel.config.WheelNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CommandBarTest {
	@TempDir Path dir;
	private final AtomicReference<String> wheel = new AtomicReference<>("survival");

	@AfterEach void reset() {
		CommandBar.install(new BarPins(null), () -> "survival");
	}

	private BarPins install() {
		BarPins pins = new BarPins(dir.resolve("cubewheel-bars.json"));
		CommandBar.install(pins, wheel::get);
		return pins;
	}

	@Test void aBarSendsItsFirstEntryUntilOneIsTaken() {
		install();
		WheelNode bar = DefaultConfig.commandsBar();
		assertEquals("/heal", CommandBar.command(bar));
		assertEquals("▸ /heal", CommandBar.detail(bar));
		assertEquals("minecraft:golden_apple", CommandBar.icon(bar));
		assertEquals(0, CommandBar.pinnedIndex(bar, bar.arc));
	}

	@Test void takingAnEntryPinsItAndTheBarShowsIt() {
		install();
		WheelNode bar = DefaultConfig.commandsBar();
		CommandBar.taken(bar, bar.arc.get(2)); // Feed
		assertEquals("/feed", CommandBar.command(bar));
		assertEquals("▸ /feed", CommandBar.detail(bar));
		assertEquals("minecraft:cooked_beef", CommandBar.icon(bar));
		assertEquals(2, CommandBar.pinnedIndex(bar, bar.arc));
		assertEquals("/feed", SliceViews.command(bar, null)); // the wheel's click path
		assertNull(SliceViews.command(bar, new SliceViews.View(null, null, null, true))); // an inert view still wins
		assertFalse(SliceViews.opens(bar));
	}

	@Test void pinsAreKeptPerWheelAndSurviveARestart() {
		install();
		WheelNode bar = DefaultConfig.commandsBar();
		CommandBar.taken(bar, bar.arc.get(3)); // Craft on Survival
		wheel.set("skyblock");
		assertEquals("/heal", CommandBar.command(bar)); // Skyblock's bar has its own pin
		CommandBar.taken(bar, bar.arc.get(1)); // Fly on Skyblock
		BarPins reloaded = new BarPins(dir.resolve("cubewheel-bars.json"));
		reloaded.load();
		CommandBar.install(reloaded, wheel::get);
		assertEquals("/fly", CommandBar.command(bar));
		wheel.set("survival");
		assertEquals("/craft", CommandBar.command(bar));
	}

	@Test void aPinMatchesByCommandAndFallsBackWhenItsEntryIsGone() {
		WheelNode bar = DefaultConfig.commandsBar();
		assertSame(bar.arc.get(1), CommandBar.current(bar, " /FLY "));
		assertSame(bar.arc.get(0), CommandBar.current(bar, "/gone"));
		assertSame(bar.arc.get(0), CommandBar.current(bar, null));
		assertNull(CommandBar.current(WheelNode.bar("Empty", null), "/x"));
		assertNull(CommandBar.current(null, "/x"));
	}

	@Test void takingSomethingNotInTheBarPinsNothing() {
		BarPins pins = install();
		WheelNode bar = DefaultConfig.commandsBar();
		CommandBar.taken(bar, WheelNode.leaf("Other", null, "/other"));
		CommandBar.taken(WheelNode.leaf("Not a bar", null, "/x"), bar.arc.get(1));
		assertNull(pins.get(CommandBar.key("survival", bar)));
		assertFalse(Files.exists(dir.resolve("cubewheel-bars.json")));
	}

	@Test void keysAreWheelAndLabel() {
		assertEquals("skyblock:commands", CommandBar.key("skyblock", WheelNode.bar(" Commands ", null)));
	}

	@Test void aBrokenPinFileStartsEmpty() throws Exception {
		Path f = dir.resolve("cubewheel-bars.json");
		Files.writeString(f, "{not json");
		BarPins pins = new BarPins(f);
		pins.load();
		assertNull(pins.get("survival:commands"));
		pins.pin("survival:commands", "/fly");
		BarPins again = new BarPins(f);
		again.load();
		assertEquals("/fly", again.get("survival:commands"));
		assertEquals(List.of("/fly"), List.of(again.get("survival:commands")));
	}

	/** A click on the bar arms the pinned entry's thenClick, the same as taking that entry from the arc. */
	@Test void aBarClickActsOnItsPinnedEntry() {
		install();
		WheelNode bar = DefaultConfig.commandsBar();
		bar.arc.add(WheelNode.leaf("Island quests", null, "/jobs").thenClicking("Island Team Quests"));
		assertSame(bar.arc.get(0), CommandBar.sends(bar));
		assertNull(CommandBar.sends(bar).thenClick);
		CommandBar.taken(bar, bar.arc.get(bar.arc.size() - 1));
		assertEquals("/jobs", CommandBar.command(bar));
		assertEquals(List.of("Island Team Quests"), CommandBar.sends(bar).thenClick);
		WheelNode leaf = WheelNode.leaf("Spawn", null, "/spawn");
		assertSame(leaf, CommandBar.sends(leaf));
		assertNull(CommandBar.sends(null));
	}
}
