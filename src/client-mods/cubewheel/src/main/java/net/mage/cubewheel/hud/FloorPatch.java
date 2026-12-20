package net.mage.cubewheel.hud;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure maths for the coloured floor under a targeted mob: how big the patch is, and the patch cut along block edges,
 * so each piece can lie on its own block (steps, slabs).
 */
public final class FloorPatch {
	/** How far the patch sticks out past the mob on each side. */
	static final double MARGIN = 0.3;
	/** Half the width of the biggest patch: a boss's model box takes in its tail and wings. */
	static final double MAX_HALF = 2.5;
	/** Pieces thinner than this are left out. */
	private static final double THIN = 1.0e-4;

	private FloorPatch() {}

	/** A piece of the patch, inside one block column. */
	public record Tile(double minX, double minZ, double maxX, double maxZ) {
		public double midX() { return (minX + maxX) / 2; }

		public double midZ() { return (minZ + maxZ) / 2; }
	}

	/** Half the patch's width for a mob {@code width} blocks wide. */
	public static double half(double width) {
		return Math.min(MAX_HALF, Math.max(0, width) / 2 + MARGIN);
	}

	/** The square of half-width {@code half} around (x, z), cut where it crosses from one block to the next. */
	public static List<Tile> tiles(double x, double z, double half) {
		List<Tile> out = new ArrayList<>();
		for (int bx = (int) Math.floor(x - half); bx < x + half; bx++) {
			double x0 = Math.max(bx, x - half), x1 = Math.min(bx + 1, x + half);
			if (x1 - x0 < THIN) continue;
			for (int bz = (int) Math.floor(z - half); bz < z + half; bz++) {
				double z0 = Math.max(bz, z - half), z1 = Math.min(bz + 1, z + half);
				if (z1 - z0 >= THIN) out.add(new Tile(x0, z0, x1, z1));
			}
		}
		return out;
	}
}
