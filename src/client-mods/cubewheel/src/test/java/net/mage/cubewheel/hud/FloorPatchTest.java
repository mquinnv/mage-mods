package net.mage.cubewheel.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.mage.cubewheel.hud.FloorPatch.Tile;
import org.junit.jupiter.api.Test;

class FloorPatchTest {
	@Test void aPatchInsideOneBlockIsOnePiece() {
		assertEquals(List.of(new Tile(4.25, 7.25, 4.75, 7.75)), FloorPatch.cut(4.25, 7.25, 4.75, 7.75));
	}

	@Test void aPatchIsCutAtBlockEdgesNegativeCoordinatesIncluded() {
		assertEquals(List.of(new Tile(-0.5, -10.5, 0, -10), new Tile(-0.5, -10, 0, -9.5),
				new Tile(0, -10.5, 0.5, -10), new Tile(0, -10, 0.5, -9.5)), FloorPatch.cut(-0.5, -10.5, 0.5, -9.5));
	}

	@Test void fillAndBorderCoverThePatchOnceAndEachPieceStaysInItsBlock() {
		double half = 1.2;
		List<Tile> all = new ArrayList<>(FloorPatch.fill(-3.3, 12.8, half));
		all.addAll(FloorPatch.border(-3.3, 12.8, half));
		double area = 0;
		for (Tile t : all) {
			area += (t.maxX() - t.minX()) * (t.maxZ() - t.minZ());
			assertTrue(t.maxX() <= Math.floor(t.midX()) + 1 && t.minX() >= Math.floor(t.midX()));
			assertTrue(t.maxZ() <= Math.floor(t.midZ()) + 1 && t.minZ() >= Math.floor(t.midZ()));
			for (Tile o : all) {
				assertTrue(o == t || o.minX() >= t.maxX() - 1e-9 || t.minX() >= o.maxX() - 1e-9
						|| o.minZ() >= t.maxZ() - 1e-9 || t.minZ() >= o.maxZ() - 1e-9, t + " overlaps " + o);
			}
		}
		assertEquals(4 * half * half, area, 1e-9);
	}

	@Test void thePatchIsBarelyWiderThanTheMobButNeverHuge() {
		assertEquals(0.5, FloorPatch.half(0.9), 1e-9); // a cow: one block across
		assertEquals(0.05 + 0.3, FloorPatch.half(0.6), 1e-9);
		assertEquals(1.25, FloorPatch.half(40), 1e-9);
	}

	@Test void aTinyMobStillGetsABorderAndNoInsideOut() {
		assertEquals(List.of(), FloorPatch.fill(0.5, 0.5, FloorPatch.half(0)));
		assertTrue(!FloorPatch.border(0.5, 0.5, FloorPatch.half(0.1)).isEmpty());
	}
}
