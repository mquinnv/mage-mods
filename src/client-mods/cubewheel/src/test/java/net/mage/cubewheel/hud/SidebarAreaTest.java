package net.mage.cubewheel.hud;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SidebarAreaTest {
	@Test void mirrorsVanillasPlacement() {
		// 854x480 GUI, 12 entries, widest line 100 px: bottom 240 + 36 = 276, top 276 - 108 - 10 = 158.
		SidebarArea a = SidebarArea.of(854, 480, 12, 100);
		assertEquals(new SidebarArea(854 - 100 - 3 - 2, 158, 853, 276), a);
	}

	@Test void caps15EntriesAndAnEmptyOneIsJustItsTitle() {
		assertEquals(SidebarArea.of(800, 400, 15, 50), SidebarArea.of(800, 400, 20, 50));
		SidebarArea empty = SidebarArea.of(800, 400, 0, 50);
		assertEquals(200 - 10, empty.top());
		assertEquals(200, empty.bottom());
	}

	@Test void overlapAndReach() {
		SidebarArea a = SidebarArea.of(854, 480, 12, 100); // columns 749..852, rows 158..275
		assertTrue(a.overlapsColumn(665, 170)); // Michael's Tracker panel at x 665
		assertFalse(a.overlapsColumn(4, 170)); // top left
		assertTrue(a.reaches(32, 140)); // ends at 172, past 158 - 2
		assertFalse(a.reaches(32, 120)); // ends at 152
		assertFalse(a.reaches(300, 40)); // below it
	}

	@Test void keepsWhatFitsWithRoomForTheMoreRow() {
		int[] rows = {10, 10, 10, 10, 10};
		assertEquals(5, SidebarArea.rowsToKeep(rows, 50, 10)); // all fit: no "+N more"
		assertEquals(3, SidebarArea.rowsToKeep(rows, 45, 10)); // 3 rows + the "+2 more" row = 40
		assertEquals(0, SidebarArea.rowsToKeep(rows, 12, 10));
		assertEquals(0, SidebarArea.rowsToKeep(rows, -5, 10));
		assertEquals(0, SidebarArea.rowsToKeep(new int[0], 0, 10));
	}
}
