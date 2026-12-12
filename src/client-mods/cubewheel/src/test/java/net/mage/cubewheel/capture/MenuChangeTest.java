package net.mage.cubewheel.capture;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.mage.cubewheel.tracker.ContainerScanner.ItemView;
import org.junit.jupiter.api.Test;

class MenuChangeTest {
	private static List<ItemView> menu(String... names) {
		ItemView[] items = new ItemView[names.length];
		for (int i = 0; i < names.length; i++) items[i] = new ItemView(i, "minecraft:stone", names[i], List.of("Click"));
		return List.of(items);
	}

	private static List<ItemView> worlds(String... lore) {
		return List.of(new ItemView(4, "minecraft:grass_block", "WORLDS", List.of(lore)));
	}

	@Test void nothingIsDueBeforeTheOpeningScanWroteTheMenu() {
		MenuChange c = new MenuChange();
		for (int t = 0; t < 20; t++) assertFalse(c.due(menu("SPAWN"), null, t));
	}

	@Test void aChangedMenuIsDueOnceItHeldFiveTicksAndOnlyOnce() {
		MenuChange c = new MenuChange();
		c.captured(menu("SPAWN", "WORLDS"), null);
		assertFalse(c.due(menu("SPAWN", "WORLDS"), null, 21));
		List<ItemView> next = menu("Resource World", "Nether", "End");
		assertFalse(c.due(next, null, 22));
		assertFalse(c.due(next, null, 26));
		assertTrue(c.due(next, null, 27));
		c.captured(next, null);
		for (int t = 28; t < 60; t++) assertFalse(c.due(next, null, t));
	}

	@Test void aChangeThatKeepsMovingWaitsUntilItSettles() {
		MenuChange c = new MenuChange();
		c.captured(menu("A"), null);
		assertFalse(c.due(menu("B"), null, 30));
		assertFalse(c.due(menu("C"), null, 33)); // changed again: the wait starts over
		assertFalse(c.due(menu("C"), null, 37));
		assertTrue(c.due(menu("C"), null, 38));
	}

	@Test void goingBackToWhatWasWrittenIsNotAChange() {
		MenuChange c = new MenuChange();
		c.captured(menu("A"), null);
		assertFalse(c.due(menu("B"), null, 30));
		assertFalse(c.due(menu("A"), null, 31));
		assertFalse(c.due(menu("A"), null, 40));
	}

	/** The /teleporter WORLDS selector: right-click changes only which lore line is styled as selected. */
	@Test void aLoreStyleChangeIsAChangeEvenWhenThePlainTextIsTheSame() {
		MenuChange c = new MenuChange();
		List<ItemView> items = worlds("◎ Overworld", "◎ The End");
		c.captured(items, List.of(List.of("§a◎ Overworld", "§7◎ The End")));
		List<List<String>> next = List.of(List.of("§7◎ Overworld", "§a◎ The End"));
		assertFalse(c.due(items, next, 30));
		assertTrue(c.due(items, next, 35));
	}

	@Test void aPlainLoreChangeIsAChange() {
		MenuChange c = new MenuChange();
		c.captured(worlds("Selected: Overworld"), null);
		assertFalse(c.due(worlds("Selected: The End"), null, 30));
		assertTrue(c.due(worlds("Selected: The End"), null, 35));
	}

	@Test void aTickingCountdownIsNotAChangeButTheScansStillSeeIt() {
		MenuChange c = new MenuChange();
		c.captured(worlds("Resets in 4m 32s"), null);
		for (int t = 21; t < 80; t++) assertFalse(c.due(worlds("Resets in 4m " + (t % 60) + "s"), null, t));
		assertFalse(c.isCaptured(worlds("Resets in 4m 31s"), null));
		assertTrue(c.isCaptured(worlds("Resets in 4m 32s"), null));
	}
}
