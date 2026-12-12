package net.mage.cubewheel.hud;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.function.ToIntFunction;
import org.junit.jupiter.api.Test;

/** The Focus panel's dim lines wrap rather than being cut (Michael's beta.109 screenshot, 2026-12-12). */
class TextWrapTest {
	/** A fake font: 6 px a character, about the game font's average. */
	static final ToIntFunction<String> W = s -> s.length() * 6;
	static final int ROOM = PanelsHud.MAX_CONTENT_W; // 170: 28 characters

	@Test void theScreenshotsLinesWrapAtTheDots() {
		assertEquals(List.of("due in 4 h 3 min · 83/min", "~4 min left · Task"),
				TextWrap.wrap("due in 4 h 3 min · 83/min · ~4 min left · Task", " · ", W, ROOM, 3));
		assertEquals(List.of("~29 d 4 h left", "Mob Challenge · Season 4"),
				TextWrap.wrap("~29 d 4 h left · Mob Challenge · Season 4", " · ", W, ROOM, 3));
		assertEquals(List.of("1.2/min · ~1 h 5 min left", "Rank [✪2]"),
				TextWrap.wrap("1.2/min · ~1 h 5 min left · Rank [✪2]", " · ", W, ROOM, 3));
		for (String row : TextWrap.wrap("due in 4 h 3 min · 83/min · ~4 min left · Task", " · ", W, ROOM, 3))
			assertTrue(W.applyAsInt(row) <= ROOM, row);
	}

	@Test void aPartTooWideOnItsOwnWrapsAtSpaces() {
		List<String> rows = TextWrap.wrap("Catch Uncommon Lobster while fishing in Jungles Biomes", " · ", W, ROOM, 3);
		assertEquals(List.of("Catch Uncommon Lobster while", "fishing in Jungles Biomes"), rows);
	}

	@Test void pastTheRowLimitTheLastRowIsCut() {
		List<String> rows = TextWrap.wrap("aaaa bbbb cccc dddd eeee", null, W, 30, 3); // 5 characters a row
		assertEquals(3, rows.size());
		assertEquals("aaaa", rows.get(0));
		assertTrue(rows.get(2).endsWith(TextWrap.ELLIPSIS), rows.toString());
		assertTrue(W.applyAsInt(rows.get(2)) <= 30);
	}

	@Test void shortOrEmptyTextIsLeftAlone() {
		assertEquals(List.of("83/min"), TextWrap.wrap("83/min", " · ", W, ROOM, 3));
		assertEquals(List.of(), TextWrap.wrap("", " · ", W, ROOM, 3));
	}
}
