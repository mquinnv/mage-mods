package net.mage.cubewheel.wheel;

import static net.mage.cubewheel.wheel.TeleporterCapture.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class SelectorTest {
	@Test void readsTheCapturedWorldsSelectorInEachState() {
		for (int i = 0; i < WORLD_OPTIONS.size(); i++) {
			Selector s = Selector.read(worlds(i));
			assertEquals(WORLD_OPTIONS, s.options());
			assertEquals(i, s.selected());
		}
	}

	@Test void readsTheCapturedBossWarpsSelector() {
		Selector s = Selector.read(bossWarps(4));
		assertEquals(BOSS_OPTIONS, s.options());
		assertEquals(4, s.selected());
		assertEquals(4, s.indexOf("lava beast LAIR "));
		assertEquals(-1, s.indexOf("Lava Beast"));
	}

	@Test void notASelectorOrNoClearSelectionIsNull() {
		assertNull(Selector.read(null));
		assertNull(Selector.read(List.of("Click to open", "")));
		assertNull(Selector.read(List.of("§#F5E769◎ §7Overworld", "§#F5E769◎ §7The End"))); // none selected
		assertNull(Selector.read(List.of("§#C4B951◎ Overworld", "§#C4B951◎ The End"))); // two selected
	}

	@Test void aPlainUncolouredSelectedLineCounts() {
		Selector s = Selector.read(List.of("◎ Spawn", "§#D6AE3E◎ §7PvP Arena"));
		assertEquals(0, s.selected());
		assertEquals(1, s.indexOf("PvP Arena"));
	}
}
