package net.mage.cubewheel.wheel;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.mage.cubewheel.tracker.ContainerScanner.ItemView;
import org.junit.jupiter.api.Test;

class PendingClickTest {
	private static final String SB = "manacube.com/SKYBLOCK";
	/** The /jobs hub as captured on 2026-11-06 (its title is a glyph string, so only item names matter). */
	private static final List<ItemView> HUB = List.of(item(11, "§aIsland Team Quests "), item(12, "Task Board"),
			item(13, "Prestige"), item(14, "Boss Challenges"), item(15, "Season Challenges"), item(49, "Go Back"));
	private final Object hub = new Object(), quests = new Object(), other = new Object();

	private static ItemView item(int slot, String name) {
		return new ItemView(slot, "minecraft:paper", name, List.of());
	}

	@Test void clicksTheNamedItemOnceInTheNextMenu() {
		PendingClick p = new PendingClick();
		p.arm(List.of("Island Team Quests"), 0, SB);
		assertTrue(p.waiting());
		assertEquals(11, p.onMenu(hub, HUB, 250, SB)); // formatting and trailing space ignored
		assertFalse(p.waiting());
		assertEquals(-1, p.onMenu(hub, HUB, 1_000, SB)); // never twice
	}

	@Test void matchesAnyCase() {
		PendingClick p = new PendingClick();
		p.arm(List.of("island team QUESTS"), 0, SB);
		assertEquals(11, p.onMenu(hub, HUB, 100, SB));
	}

	@Test void aLaterScanOfTheSameMenuMayStillMatch() {
		PendingClick p = new PendingClick();
		p.arm(List.of("Island Team Quests"), 0, SB);
		assertEquals(-1, p.onMenu(hub, List.of(), 250, SB)); // slots not filled yet
		assertEquals(11, p.onMenu(hub, HUB, 1_000, SB));
	}

	@Test void aMenuWithoutTheItemEndsItWhenItClosesAndNoOtherMenuIsTried() {
		PendingClick p = new PendingClick();
		p.arm(List.of("Island Team Quests"), 0, SB);
		assertEquals(-1, p.onMenu(other, List.of(item(1, "Something")), 250, SB));
		p.onMenuClosed(other);
		assertFalse(p.waiting());
		assertEquals(-1, p.onMenu(hub, HUB, 500, SB));

		p.arm(List.of("Island Team Quests"), 0, SB);
		assertEquals(-1, p.onMenu(other, List.of(), 250, SB));
		assertEquals(-1, p.onMenu(hub, HUB, 500, SB)); // a second menu while bound to the first: dropped
		assertFalse(p.waiting());
	}

	@Test void timeoutContextChangeAndDisarmDropIt() {
		PendingClick p = new PendingClick();
		p.arm(List.of("Island Team Quests"), 0, SB);
		assertEquals(-1, p.onMenu(hub, HUB, PendingClick.TIMEOUT_MS + 1, SB));
		assertFalse(p.waiting());
		p.arm(List.of("Island Team Quests"), 0, SB);
		assertEquals(-1, p.onMenu(hub, HUB, 100, "manacube.com/SURVIVAL"));
		assertFalse(p.waiting());
		p.arm(List.of("Island Team Quests"), 0, SB);
		p.disarm();
		assertEquals(-1, p.onMenu(hub, HUB, 100, SB));
	}

	@Test void aChainClicksOneItemPerMenuEachWithItsOwnDeadline() {
		PendingClick p = new PendingClick();
		p.arm(List.of("Island Team Quests", "Beginner Quests"), 0, SB);
		assertEquals(11, p.onMenu(hub, HUB, 2_500, SB));
		assertEquals("Beginner Quests", p.next());
		assertEquals(-1, p.onMenu(hub, HUB, 2_600, SB)); // the clicked menu, still open: not the next one
		p.onMenuClosed(hub); // replaced by the server: the chain goes on
		assertTrue(p.waiting());
		assertEquals(4, p.onMenu(quests, List.of(item(4, "Beginner Quests")), 5_000, SB)); // 2.5 s after the click
		assertFalse(p.waiting());
	}

	@Test void aChainStopsAtAMissAndArmIgnoresBlanksAndCapsAtThree() {
		PendingClick p = new PendingClick();
		p.arm(List.of("Island Team Quests", "Nope"), 0, SB);
		assertEquals(11, p.onMenu(hub, HUB, 100, SB));
		assertEquals(-1, p.onMenu(quests, List.of(item(4, "Beginner Quests")), 200, SB));
		p.onMenuClosed(quests);
		assertFalse(p.waiting());
		p.arm(List.of(" ", "A", "B", "C", "D"), 0, SB);
		assertEquals("A", p.next());
		p.arm(List.of(" "), 0, SB);
		assertFalse(p.waiting());
		p.arm(null, 0, SB);
		assertFalse(p.waiting());
	}

	// Selector steps, from the 2026-12-12 /teleporter capture (TeleporterCapture).

	private static final String SV = "manacube.com/SURVIVAL";
	private final Object teleporter = new Object(), reopened = new Object();

	private static PendingClick.Click left(int slot) {
		return new PendingClick.Click(slot, PendingClick.LEFT);
	}

	private static PendingClick.Click right(int slot) {
		return new PendingClick.Click(slot, PendingClick.RIGHT);
	}

	@Test void anAlreadySelectedOptionIsOneLeftClick() {
		PendingClick p = new PendingClick();
		p.arm(List.of("WORLDS=Overworld"), 0, SV);
		assertEquals(left(4), p.onMenu(teleporter, TeleporterCapture.items(), TeleporterCapture.loreRaw(0, 0), 250, SV));
		assertFalse(p.waiting());
	}

	/** In place: right click, wait for the lore to change, read again; then the left click. */
	@Test void worldsTurnsInPlaceToResourceWorldNether() {
		PendingClick p = new PendingClick();
		p.arm(List.of("WORLDS=Resource World Nether"), 0, SV);
		var items = TeleporterCapture.items();
		assertEquals(right(4), p.onMenu(teleporter, items, TeleporterCapture.loreRaw(0, 0), 250, SV));
		assertTrue(p.turning());
		assertNull(p.onMenu(teleporter, items, TeleporterCapture.loreRaw(0, 0), 300, SV)); // not changed yet: no second click
		assertNull(p.onMenu(teleporter, items, TeleporterCapture.loreRaw(0, 0), 350, SV));
		assertEquals(right(4), p.onMenu(teleporter, items, TeleporterCapture.loreRaw(1, 0), 400, SV));
		assertEquals(right(4), p.onMenu(teleporter, items, TeleporterCapture.loreRaw(2, 0), 600, SV));
		assertNull(p.onMenu(teleporter, items, TeleporterCapture.loreRaw(2, 0), 700, SV));
		assertEquals(left(4), p.onMenu(teleporter, items, TeleporterCapture.loreRaw(3, 0), 800, SV));
		assertFalse(p.waiting());
	}

	/** The capture suggests the server reopens the menu on each click: the new menu with the selector takes over. */
	@Test void bossWarpsTurnsAcrossReopenedMenusToLavaBeastLair() {
		PendingClick p = new PendingClick();
		p.arm(List.of("BOSS WARPS=Lava Beast Lair"), 0, SV);
		var items = TeleporterCapture.items();
		Object menu = teleporter;
		for (int i = 0; i < 4; i++) {
			assertEquals(right(6), p.onMenu(menu, items, TeleporterCapture.loreRaw(0, i), 250 + 500L * i, SV), "step " + i);
			p.onMenuClosed(menu); // replaced by the server: still waiting
			assertTrue(p.waiting());
			menu = new Object();
			assertNull(p.onMenu(menu, List.of(), null, 300 + 500L * i, SV)); // slots not filled yet
		}
		assertEquals(left(6), p.onMenu(menu, items, TeleporterCapture.loreRaw(0, 4), 2_400, SV));
		assertFalse(p.waiting());
	}

	@Test void wrapsRoundButNeverMoreThanOnce() {
		PendingClick p = new PendingClick();
		p.arm(List.of("WORLDS=The End"), 0, SV);
		var items = TeleporterCapture.items();
		assertEquals(right(4), p.onMenu(teleporter, items, TeleporterCapture.loreRaw(2, 0), 100, SV));
		assertEquals(right(4), p.onMenu(teleporter, items, TeleporterCapture.loreRaw(3, 0), 200, SV));
		assertEquals(right(4), p.onMenu(teleporter, items, TeleporterCapture.loreRaw(0, 0), 300, SV)); // wrapped
		assertEquals(left(4), p.onMenu(teleporter, items, TeleporterCapture.loreRaw(1, 0), 400, SV));

		// A selector that never reaches the option (say it skips it): at most one right click per option.
		p.arm(List.of("WORLDS=The End"), 0, SV);
		int[] states = {0, 2, 3, 0, 2};
		int clicks = 0;
		for (int k = 0; k < states.length; k++) {
			PendingClick.Click c = p.onMenu(teleporter, items, TeleporterCapture.loreRaw(states[k], 0), 100L * (k + 1), SV);
			if (c != null) clicks++;
		}
		assertEquals(4, clicks);
		assertFalse(p.waiting());
	}

	@Test void unknownOptionUnreadableSelectionTimeoutAndOtherMenusDropIt() {
		var items = TeleporterCapture.items();
		PendingClick p = new PendingClick();
		p.arm(List.of("WORLDS=Mars"), 0, SV);
		assertNull(p.onMenu(teleporter, items, TeleporterCapture.loreRaw(0, 0), 100, SV));
		assertFalse(p.waiting());

		p.arm(List.of("WORLDS=The End"), 0, SV);
		assertNull(p.onMenu(teleporter, items, null, 100, SV)); // no styled lore: never guess
		assertFalse(p.waiting());

		p.arm(List.of("WORLDS=The End"), 0, SV);
		assertEquals(right(4), p.onMenu(teleporter, items, TeleporterCapture.loreRaw(0, 0), 100, SV));
		assertNull(p.onMenu(teleporter, items, TeleporterCapture.loreRaw(1, 0), 100 + PendingClick.TIMEOUT_MS + 1, SV));
		assertFalse(p.waiting());

		p.arm(List.of("WORLDS=The End"), 0, SV);
		assertNull(p.onMenu(hub, HUB, null, 100, SV)); // a menu without WORLDS: bound to it, waits
		assertNull(p.onMenu(teleporter, items, TeleporterCapture.loreRaw(0, 0), 200, SV)); // another menu: dropped
		assertFalse(p.waiting());

		p.arm(List.of("WORLDS=The End"), 0, SV);
		assertNull(p.onMenu(teleporter, items, TeleporterCapture.loreRaw(1, 0), 100, "manacube.com/SKYBLOCK"));
		assertFalse(p.waiting());
	}

	@Test void closingTheMenuBeforeAnyClickDropsIt() {
		PendingClick p = new PendingClick();
		p.arm(List.of("WORLDS=The End"), 0, SV);
		assertNull(p.onMenu(teleporter, List.of(), null, 100, SV));
		p.onMenuClosed(teleporter);
		assertFalse(p.waiting());
	}

	@Test void aSelectorStepCanFollowAPlainOne() {
		PendingClick p = new PendingClick();
		p.arm(List.of("Teleporter", "BOSS WARPS=Boss Arena"), 0, SV);
		assertEquals(left(1), p.onMenu(hub, List.of(item(1, "Teleporter")), null, 100, SV));
		assertEquals("BOSS WARPS=Boss Arena", p.next());
		assertNull(p.onMenu(hub, List.of(item(1, "Teleporter")), null, 150, SV)); // the clicked menu
		assertEquals(left(6), p.onMenu(teleporter, TeleporterCapture.items(), TeleporterCapture.loreRaw(0, 0), 400, SV));
		assertFalse(p.waiting());
	}
}
