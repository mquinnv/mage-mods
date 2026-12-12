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
}
