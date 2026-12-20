package net.mage.cubewheel.hud;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure maths for the coloured floor under a targeted mob: how big the patch is, and the patch cut along block edges,
 * so each piece can lie on its own block (steps, slabs).
 */
public final class FloorPatch {
	/** How far the patch sticks out past the mob's hitbox on each side: just enough for its border to show. */
	static final double MARGIN = 0.05;
	/** Half the width of the biggest patch. */
	static final double MAX_HALF = 1.25;
	/** Width of the border, inside the patch's edge. */
	static final double BORDER = 0.07;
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

	/** The inside of the square patch of half-width {@code half} around (x, z), its border left out. */
	public static List<Tile> fill(double x, double z, double half) {
		double in = half - BORDER;
		return cut(x - in, z - in, x + in, z + in);
	}

	/** That patch's border: four strips just inside its edge that meet at the corners without overlapping. */
	public static List<Tile> border(double x, double z, double half) {
		double in = half - BORDER;
		List<Tile> out = new ArrayList<>(cut(x - half, z - half, x + half, z - in));
		out.addAll(cut(x - half, z + in, x + half, z + half));
		out.addAll(cut(x - half, z - in, x - in, z + in));
		out.addAll(cut(x + in, z - in, x + half, z + in));
		return out;
	}

	/** A rectangle cut where it crosses from one block to the next. */
	static List<Tile> cut(double minX, double minZ, double maxX, double maxZ) {
		List<Tile> out = new ArrayList<>();
		for (int bx = (int) Math.floor(minX); bx < maxX; bx++) {
			double x0 = Math.max(bx, minX), x1 = Math.min(bx + 1, maxX);
			if (x1 - x0 < THIN) continue;
			for (int bz = (int) Math.floor(minZ); bz < maxZ; bz++) {
				double z0 = Math.max(bz, minZ), z1 = Math.min(bz + 1, maxZ);
				if (z1 - z0 >= THIN) out.add(new Tile(x0, z0, x1, z1));
			}
		}
		return out;
	}
}
