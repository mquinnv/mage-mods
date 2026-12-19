package net.mage.cubewheel.hud;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.junit.jupiter.api.Test;

class WorldToScreenTest {
	/** A camera far from the origin looking along -z, 90 degrees up and down, on a 400x200 GUI. */
	private static WorldToScreen camera(Matrix4f bob) {
		return new WorldToScreen(new Matrix4f().perspective((float) Math.toRadians(90), 2, 0.05f, 1000), bob, new Matrix4f(),
				1_000_000.5, 64, -2_000_000.5, 400, 200);
	}

	@Test
	void aPointStraightAheadIsTheMiddleAndUpIsUp() {
		WorldToScreen s = camera(new Matrix4f());
		Vector2f mid = s.point(1_000_000.5, 64, -2_000_010.5);
		assertEquals(200, mid.x, 0.01);
		assertEquals(100, mid.y, 0.01);
		Vector2f upRight = s.point(1_000_005.5, 69, -2_000_010.5); // 5 right and up at depth 10
		assertEquals(250, upRight.x, 0.01);
		assertEquals(50, upRight.y, 0.01);
	}

	@Test
	void behindTheCameraHasNoPosition() {
		WorldToScreen s = camera(new Matrix4f());
		assertNull(s.point(1_000_000.5, 64, -1_999_990.5));
		assertNull(s.point(1_000_000.5, 64, -2_000_000.5));
		assertNull(s.points(new double[][] {{1_000_000.5, 64, -2_000_010.5}, {1_000_000.5, 64, -1_999_990.5}}));
	}

	@Test
	void standingStillDoesNotBobAndAStepLowersTheView() {
		assertTrue(WorldToScreen.bob(3.7f, 0).equals(new Matrix4f(), 1.0e-6f));
		// walk 0: no sway, the view drops by the full bob, so the world moves down on screen
		Vector2f p = camera(WorldToScreen.bob(0, 0.1f)).point(1_000_000.5, 64, -2_000_010.5);
		assertNotNull(p);
		assertEquals(200, p.x, 0.01);
		assertTrue(Math.abs(p.y - 100) > 0.1);
	}

	@Test
	void facesLieOnTheirSideAndRunAroundTheEdge() {
		double[] min = {10, 20, 30};
		double[] max = {11, 20.5, 31};
		for (int axis = 0; axis < 3; axis++) {
			for (boolean positive : new boolean[] {false, true}) {
				double[][] f = WorldToScreen.face(min, max, axis, positive);
				for (int i = 0; i < 4; i++) {
					assertEquals(positive ? max[axis] : min[axis], f[i][axis]);
					int moved = 0;
					for (int k = 0; k < 3; k++) if (f[i][k] != f[(i + 1) % 4][k]) moved++;
					assertEquals(1, moved, "neighbouring corners share an edge");
				}
			}
		}
		assertArrayEquals(new double[] {10, 20.5, 30}, WorldToScreen.face(min, max, 1, true)[0]); // a slab's top
	}

	@Test
	void areaTellsTheWinding() {
		Vector2f a = new Vector2f(0, 0);
		Vector2f b = new Vector2f(0, 2);
		Vector2f c = new Vector2f(3, 2);
		Vector2f d = new Vector2f(3, 0);
		assertTrue(WorldToScreen.area(a, b, c, d) < 0); // the order Minecraft's GUI rectangles use
		assertTrue(WorldToScreen.area(d, c, b, a) > 0);
	}
}
