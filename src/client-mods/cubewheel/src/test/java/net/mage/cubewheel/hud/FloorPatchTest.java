package net.mage.cubewheel.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.mage.cubewheel.hud.FloorPatch.Tile;
import org.junit.jupiter.api.Test;

class FloorPatchTest {
	@Test void aPatchInsideOneBlockIsOnePiece() {
		assertEquals(List.of(new Tile(4.25, 7.25, 4.75, 7.75)), FloorPatch.tiles(4.5, 7.5, 0.25));
	}

	@Test void aPatchIsCutAtBlockEdgesNegativeCoordinatesIncluded() {
		assertEquals(List.of(new Tile(-0.5, -10.5, 0, -10), new Tile(-0.5, -10, 0, -9.5),
				new Tile(0, -10.5, 0.5, -10), new Tile(0, -10, 0.5, -9.5)), FloorPatch.tiles(0, -10, 0.5));
	}

	@Test void thePiecesCoverThePatchOnceAndEachStaysInItsBlock() {
		double half = 1.7;
		double area = 0;
		for (Tile t : FloorPatch.tiles(-3.3, 12.8, half)) {
			area += (t.maxX() - t.minX()) * (t.maxZ() - t.minZ());
			assertTrue(t.maxX() <= Math.floor(t.midX()) + 1 && t.minX() >= Math.floor(t.midX()));
			assertTrue(t.maxZ() <= Math.floor(t.midZ()) + 1 && t.minZ() >= Math.floor(t.midZ()));
		}
		assertEquals(4 * half * half, area, 1e-9);
	}

	@Test void thePatchIsALittleWiderThanTheMobButNeverHuge() {
		assertEquals(0.6, FloorPatch.half(0.6), 1e-9);
		assertEquals(0.3, FloorPatch.half(0), 1e-9);
		assertEquals(2.5, FloorPatch.half(40), 1e-9);
	}
}
