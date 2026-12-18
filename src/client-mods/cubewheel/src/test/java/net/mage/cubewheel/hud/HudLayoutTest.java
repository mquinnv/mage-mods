package net.mage.cubewheel.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HudLayoutTest {
	@Test void cornersParseLeniently() {
		assertEquals(HudLayout.Corner.TOP_LEFT, HudLayout.Corner.parse(null));
		assertEquals(HudLayout.Corner.TOP_LEFT, HudLayout.Corner.parse("nonsense"));
		assertEquals(HudLayout.Corner.BOTTOM_RIGHT, HudLayout.Corner.parse(" Bottom-Right "));
		assertEquals(HudLayout.Corner.TOP_RIGHT, HudLayout.Corner.parse("top_right"));
		assertEquals(HudLayout.Corner.BOTTOM_LEFT, HudLayout.Corner.parse("bottom left"));
	}

	@Test void bottomCentreSitsCentredAboveTheHotbarAndStacksUp() {
		assertEquals(HudLayout.Corner.BOTTOM_CENTER, HudLayout.Corner.parse("bottom_center"));
		HudLayout l = new HudLayout(400, 300);
		HudLayout.Box a = l.place(HudLayout.Corner.BOTTOM_CENTER, 0, 52, 100, 20);
		assertEquals(new HudLayout.Box(150, 300 - 52 - 20, 100, 20), a);
		HudLayout.Box b = l.place(HudLayout.Corner.BOTTOM_CENTER, 10, 52, 60, 10); // offX nudges right of centre
		assertEquals(170 + 10, b.x());
		assertEquals(a.y() - HudLayout.GAP - 10, b.y());
	}

	@Test void customIsExactlyWhereItWasDroppedAndStacksWithNothing() {
		HudLayout l = new HudLayout(400, 300);
		assertEquals(new HudLayout.Box(120, 80, 50, 20), l.place(HudLayout.Corner.CUSTOM, 120, 80, 50, 20));
		assertEquals(new HudLayout.Box(120, 80, 50, 20), l.place(HudLayout.Corner.CUSTOM, 120, 80, 50, 20)); // no stacking
		assertEquals(new HudLayout.Box(4, 4, 50, 20), l.place(HudLayout.Corner.TOP_LEFT, 4, 4, 50, 20)); // corners unaffected
		assertEquals(new HudLayout.Box(350, 280, 50, 20), l.place(HudLayout.Corner.CUSTOM, 999, 999, 50, 20)); // kept on screen
	}

	@Test void topLeftPanelsStackDownwards() {
		HudLayout l = new HudLayout(400, 300);
		HudLayout.Box a = l.place(HudLayout.Corner.TOP_LEFT, 4, 4, 50, 20);
		HudLayout.Box b = l.place(HudLayout.Corner.TOP_LEFT, 4, 4, 80, 30);
		assertEquals(new HudLayout.Box(4, 4, 50, 20), a);
		assertEquals(4 + 20 + HudLayout.GAP, b.y());
		assertEquals(4, b.x());
	}

	@Test void rightAndBottomCornersMeasureFromTheirEdges() {
		HudLayout l = new HudLayout(400, 300);
		HudLayout.Box a = l.place(HudLayout.Corner.BOTTOM_RIGHT, 4, 10, 50, 20);
		assertEquals(new HudLayout.Box(400 - 4 - 50, 300 - 10 - 20, 50, 20), a);
		HudLayout.Box b = l.place(HudLayout.Corner.BOTTOM_RIGHT, 4, 10, 60, 10);
		assertEquals(a.y() - HudLayout.GAP - 10, b.y()); // stacks upwards
	}

	@Test void reservedSpaceKeepsPanelsOffTheTrackerHud() {
		HudLayout l = new HudLayout(400, 300);
		l.reserve(HudLayout.Corner.TOP_RIGHT, 120); // tracker HUD ends at y=120
		HudLayout.Box a = l.place(HudLayout.Corner.TOP_RIGHT, 4, 4, 50, 20);
		assertEquals(120 + HudLayout.GAP, a.y());
		HudLayout.Box b = l.place(HudLayout.Corner.TOP_LEFT, 4, 4, 50, 20);
		assertEquals(4, b.y()); // other corners unaffected
	}

	@Test void largerOffsetWins() {
		HudLayout l = new HudLayout(400, 300);
		l.place(HudLayout.Corner.TOP_LEFT, 4, 4, 50, 10);
		HudLayout.Box b = l.place(HudLayout.Corner.TOP_LEFT, 4, 100, 50, 10);
		assertEquals(100, b.y());
	}

	@Test void boxesStayOnScreen() {
		HudLayout l = new HudLayout(100, 50);
		HudLayout.Box a = l.place(HudLayout.Corner.TOP_LEFT, 500, 500, 40, 20);
		assertEquals(60, a.x());
		assertEquals(30, a.y());
	}

	@Test void aDraggedPanelReanchorsToTheNearestEdgeAndComesBackExactly() {
		// Michael's Events panel at GUI scale 2 (960x600): dropped at 756,304, 105x50 -> right edge, middle.
		HudLayout.Box events = new HudLayout.Box(756, 304, 105, 50);
		HudLayout.Anchored a = HudLayout.anchor(events, 960, 600);
		assertEquals(new HudLayout.Anchor(HudLayout.AnchorX.RIGHT, HudLayout.AnchorY.MIDDLE), a.anchor());
		assertEquals(960 - 756 - 105, a.x());
		assertEquals(4, a.y());
		assertEquals(events, new HudLayout(960, 600).placeCustom(a.anchor(), a.x(), a.y(), 105, 50));
		// At GUI scale 3 (640x400) it keeps the same gap from the right edge and the middle, instead of being clamped.
		assertEquals(new HudLayout.Box(640 - 99 - 105, 204, 105, 50), new HudLayout(640, 400).placeCustom(a.anchor(), a.x(), a.y(), 105, 50));
	}

	@Test void everyThirdPicksItsAnchorAndRoundTrips() {
		int w = 960, h = 600;
		for (int x : new int[] {0, 200, 430, 700, 900}) {
			for (int y : new int[] {0, 150, 280, 450, 580}) {
				HudLayout.Box b = new HudLayout.Box(x, y, 60, 20);
				HudLayout.Anchored a = HudLayout.anchor(b, w, h);
				assertEquals(b, new HudLayout(w, h).placeCustom(a.anchor(), a.x(), a.y(), 60, 20), b.toString());
			}
		}
		assertEquals(HudLayout.AnchorX.LEFT, HudLayout.anchor(new HudLayout.Box(10, 10, 60, 20), w, h).anchor().x());
		assertEquals(HudLayout.AnchorX.CENTER, HudLayout.anchor(new HudLayout.Box(450, 10, 60, 20), w, h).anchor().x());
		assertEquals(HudLayout.AnchorY.BOTTOM, HudLayout.anchor(new HudLayout.Box(10, 560, 60, 20), w, h).anchor().y());
		// A centred one stays centred on a narrower screen; a bottom one keeps its gap from the bottom.
		HudLayout.Anchored c = HudLayout.anchor(new HudLayout.Box(450, 540, 60, 20), w, h);
		assertEquals(new HudLayout.Box(290, 340, 60, 20), new HudLayout(640, 400).placeCustom(c.anchor(), c.x(), c.y(), 60, 20));
	}

	@Test void anchorsParseAndAnOldPositionReadsAsTopLeft() {
		assertEquals(HudLayout.Anchor.LEGACY, HudLayout.Anchor.parse(null, null));
		assertEquals(HudLayout.Anchor.LEGACY, HudLayout.Anchor.parse("sideways", "up"));
		assertEquals(new HudLayout.Anchor(HudLayout.AnchorX.RIGHT, HudLayout.AnchorY.MIDDLE), HudLayout.Anchor.parse(" Right", "middle"));
		assertFalse(HudLayout.Anchor.saved(null, "top"));
		assertFalse(HudLayout.Anchor.saved("left", "sideways"));
		assertTrue(HudLayout.Anchor.saved("center", "bottom"));
		// LEGACY places an old position exactly as before.
		assertEquals(new HudLayout.Box(120, 80, 50, 20), new HudLayout(400, 300).placeCustom(HudLayout.Anchor.LEGACY, 120, 80, 50, 20));
	}
}
