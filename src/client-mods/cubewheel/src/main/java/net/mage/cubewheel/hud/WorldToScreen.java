package net.mage.cubewheel.hud;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector2f;
import org.joml.Vector4f;

/**
 * Pure maths for drawing on the HUD what sits in the world: projects points to GUI pixels with the matrices the level
 * is drawn with this frame, view bobbing included, and names the corners of a box's face.
 */
public final class WorldToScreen {
	/** A point closer to the camera's plane than this (or behind it) has no usable screen position. */
	private static final float MIN_DEPTH = 0.05f;
	private static final float PI = (float) Math.PI;

	private final Matrix4f matrix;
	private final double camX;
	private final double camY;
	private final double camZ;
	private final int guiW;
	private final int guiH;

	/** {@code bob} is {@link #bob}'s matrix, or the identity when view bobbing is off. */
	public WorldToScreen(Matrix4fc projection, Matrix4fc bob, Matrix4fc viewRotation, double camX, double camY, double camZ, int guiW, int guiH) {
		this.matrix = new Matrix4f(projection).mul(bob).mul(viewRotation);
		this.camX = camX;
		this.camY = camY;
		this.camZ = camZ;
		this.guiW = guiW;
		this.guiH = guiH;
	}

	/** Minecraft's view bobbing (GameRenderer.bobView): {@code walk} and {@code bob} come from the camera entity's state. */
	public static Matrix4f bob(float walk, float bob) {
		float sin = (float) Math.sin(walk * PI) * bob;
		float cos = (float) Math.cos(walk * PI) * bob;
		return new Matrix4f()
				.translate(sin * 0.5f, -Math.abs(cos), 0)
				.rotateZ((float) Math.toRadians(sin * 3))
				.rotateX((float) Math.toRadians(Math.abs((float) Math.cos(walk * PI - 0.2f) * bob) * 5));
	}

	/** The GUI position of a world point; null when it is behind the camera or on its plane. */
	public Vector2f point(double x, double y, double z) {
		// Relative to the camera before going to floats: world coordinates are too large for them.
		Vector4f v = matrix.transform(new Vector4f((float) (x - camX), (float) (y - camY), (float) (z - camZ), 1));
		if (!(v.w > MIN_DEPTH)) return null;
		return new Vector2f((v.x / v.w + 1) / 2 * guiW, (1 - v.y / v.w) / 2 * guiH);
	}

	/** The GUI positions of {@code corners}, in order; null when any of them has none. */
	public Vector2f[] points(double[][] corners) {
		Vector2f[] out = new Vector2f[corners.length];
		for (int i = 0; i < corners.length; i++) {
			out[i] = point(corners[i][0], corners[i][1], corners[i][2]);
			if (out[i] == null) return null;
		}
		return out;
	}

	/**
	 * The four corners, in order around the edge, of one face of the box {@code min}..{@code max}: the face across
	 * {@code axis} (0 = x, 1 = y, 2 = z), on the max side when {@code positive}.
	 */
	public static double[][] face(double[] min, double[] max, int axis, boolean positive) {
		int u = (axis + 1) % 3;
		int v = (axis + 2) % 3;
		double[][] out = new double[4][3];
		for (int i = 0; i < 4; i++) {
			out[i][axis] = positive ? max[axis] : min[axis];
			out[i][u] = i == 1 || i == 2 ? max[u] : min[u];
			out[i][v] = i >= 2 ? max[v] : min[v];
		}
		return out;
	}

	/** Twice the signed area of a quad on screen; its sign says which way round the corners run. */
	public static float area(Vector2f a, Vector2f b, Vector2f c, Vector2f d) {
		return (c.x - a.x) * (d.y - b.y) - (d.x - b.x) * (c.y - a.y);
	}
}
