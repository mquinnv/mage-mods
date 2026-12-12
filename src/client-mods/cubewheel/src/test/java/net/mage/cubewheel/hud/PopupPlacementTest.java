package net.mage.cubewheel.hud;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PopupPlacementTest {
	private static final int LINE = 13; // a 9 px line plus 2 px padding above and below

	@Test void aTallScreenPutsItAFifthOfTheHeightBelowTheCrosshair() {
		assertEquals(540 + 216, PopupPlacement.top(1080, 3 * LINE)); // 1080 - 80 - 39 = 961 is far lower
		assertEquals(270 + 108, PopupPlacement.top(540, 2 * LINE));
	}

	@Test void itNeverRunsIntoTheCharmsZone() {
		// 360: preferred 180 + 72 = 252; lowest for 4 lines = 360 - 80 - 52 = 228.
		assertEquals(228, PopupPlacement.top(360, 4 * LINE));
		int top = PopupPlacement.top(360, 4 * LINE);
		assertTrue(top + 4 * LINE <= 360 - PopupPlacement.CHARMS_FROM_BOTTOM - PopupPlacement.GAP);
	}

	@Test void aShortScreenPrefersTheClampOverTheGap() {
		// 240: preferred 120 + 48 = 168; lowest for 3 lines = 240 - 80 - 39 = 121, just below the crosshair.
		assertEquals(121, PopupPlacement.top(240, 3 * LINE));
		// Tiny: the clamp may even lift it above the centre.
		assertTrue(PopupPlacement.top(120, 3 * LINE) < 60);
	}

	@Test void anEmptyStackOnlyNeedsTheGap() {
		assertEquals(1000 + 400, PopupPlacement.top(2000, 0));
		assertEquals(500 + 200, PopupPlacement.top(1000, -5)); // a negative height counts as none
	}
}
