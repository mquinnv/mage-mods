package net.mage.cubewheel.hud;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.mage.cubewheel.CubeWheelClient;
import net.mage.cubewheel.config.CubeWheelConfig;
import net.mage.cubewheel.mixin.GuiGraphicsAccessor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;
import org.joml.Vector2f;

/**
 * Marks what a click would act on: the targeted block face, outlined and tinted. In third person also a dot on the
 * exact spot, and on a mob or player only the dot; in first person the crosshair is that dot (Michael 2026-12-19: "i want to know where my tool is going to hit").
 * It shows Minecraft's own target ({@code Minecraft.hitResult}, aimed from the player's eyes, not the camera) and
 * changes neither aim, camera nor movement. Drawn on the HUD rather than in the world, so the player's body does not
 * cover it and shader packs do not touch it.
 */
public final class TargetMarker implements HudElement {
	private static final Identifier ID = Identifier.fromNamespaceAndPath(CubeWheelClient.MOD_ID, "target_marker");
	private static final int TINT = 0x38FFFFFF;
	private static final int EDGE = 0xF0FFFFFF;
	/** Under the edge and the dot, so they read on light blocks too. */
	private static final int SHADE = 0x90000000;
	private static final int BLOCK_DOT = 0xFFFFAA00;
	private static final int ENTITY_DOT = 0xFFFF5555;
	private static final Matrix3x2fc IDENTITY = new Matrix3x2f();

	private static boolean failed;

	private TargetMarker() {}

	/** Below the HUD's text and panels. */
	public static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.MOB_EFFECTS, ID, new TargetMarker());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
		if (failed) return;
		try {
			draw(g);
		} catch (RuntimeException e) {
			CubeWheelClient.LOG.error("[cubewheel] target marker failed", e);
			failed = true;
		}
	}

	private static void draw(GuiGraphicsExtractor g) {
		CubeWheelConfig cfg = CubeWheelClient.config().current();
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.gui.screen() != null) return;
		boolean firstPerson = mc.options.getCameraType().isFirstPerson();
		if (!(firstPerson ? cfg.firstPerson.targetMarker : cfg.thirdPerson.targetMarker)) return;
		HitResult hit = mc.hitResult;
		if (hit == null || hit.getType() == HitResult.Type.MISS) return;

		WorldToScreen screen = projection(mc.gameRenderer.gameRenderState(), g.guiWidth(), g.guiHeight());
		List<Quad> quads = new ArrayList<>();
		if (hit instanceof BlockHitResult block) {
			Vector2f[] face = screen.points(face(mc, block));
			if (face != null) {
				quads.add(new Quad(face[0], face[1], face[2], face[3], TINT));
				outline(quads, face, 1.25f, SHADE);
				outline(quads, face, 0.5f, EDGE);
			}
		}
		Vec3 at = hit.getLocation();
		Vector2f dot = firstPerson ? null : screen.point(at.x, at.y, at.z);
		if (dot != null) {
			square(quads, dot, 2.5f, SHADE);
			square(quads, dot, 1.5f, hit instanceof BlockHitResult ? BLOCK_DOT : ENTITY_DOT);
		}
		ScreenRectangle bounds = bounds(quads, g.guiWidth(), g.guiHeight());
		if (bounds == null) return;
		((GuiGraphicsAccessor) (Object) g).cubewheel$getGuiRenderState().addGuiElement(new Marker(quads, bounds));
	}

	/** The matrices this frame's level is drawn with; the camera state is filled before the HUD is. */
	private static WorldToScreen projection(GameRenderState state, int guiW, int guiH) {
		CameraRenderState cam = state.levelRenderState.cameraRenderState;
		Matrix4f bob = state.optionsRenderState.bobView && cam.entityRenderState.isPlayer
				? WorldToScreen.bob(cam.entityRenderState.backwardsInterpolatedWalkDistance, cam.entityRenderState.bob)
				: new Matrix4f();
		return new WorldToScreen(cam.projectionMatrix, bob, cam.viewRotationMatrix, cam.pos.x, cam.pos.y, cam.pos.z, guiW, guiH);
	}

	/** The targeted side of the block's outline shape, so a slab or a chest is marked at its real size. */
	private static double[][] face(Minecraft mc, BlockHitResult hit) {
		BlockPos p = hit.getBlockPos();
		VoxelShape shape = mc.level.getBlockState(p).getShape(mc.level, p, CollisionContext.of(mc.player));
		AABB box = (shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds()).move(p);
		Direction side = hit.getDirection();
		return WorldToScreen.face(new double[] {box.minX, box.minY, box.minZ}, new double[] {box.maxX, box.maxY, box.maxZ},
				side.getAxis().ordinal(), side.getAxisDirection() == Direction.AxisDirection.POSITIVE);
	}

	private static void outline(List<Quad> out, Vector2f[] p, float half, int color) {
		for (int i = 0; i < p.length; i++) {
			Vector2f a = p[i];
			Vector2f b = p[(i + 1) % p.length];
			Vector2f along = new Vector2f(b).sub(a);
			if (along.lengthSquared() < 1.0e-4f) continue; // seen edge-on
			along.normalize(half);
			Vector2f side = new Vector2f(-along.y, along.x);
			Vector2f from = new Vector2f(a).sub(along); // half a width longer at each end, so corners close
			Vector2f to = new Vector2f(b).add(along);
			out.add(new Quad(new Vector2f(from).add(side), new Vector2f(from).sub(side),
					new Vector2f(to).sub(side), new Vector2f(to).add(side), color));
		}
	}

	private static void square(List<Quad> out, Vector2f c, float half, int color) {
		out.add(new Quad(new Vector2f(c.x - half, c.y - half), new Vector2f(c.x - half, c.y + half),
				new Vector2f(c.x + half, c.y + half), new Vector2f(c.x + half, c.y - half), color));
	}

	/** The on-screen rectangle around {@code quads}; null when nothing of it is on screen. */
	private static ScreenRectangle bounds(List<Quad> quads, int guiW, int guiH) {
		float x0 = Float.MAX_VALUE;
		float y0 = Float.MAX_VALUE;
		float x1 = -Float.MAX_VALUE;
		float y1 = -Float.MAX_VALUE;
		for (Quad q : quads) {
			for (Vector2f p : List.of(q.a, q.b, q.c, q.d)) {
				x0 = Math.min(x0, p.x);
				y0 = Math.min(y0, p.y);
				x1 = Math.max(x1, p.x);
				y1 = Math.max(y1, p.y);
			}
		}
		int left = Math.max(0, (int) Math.floor(x0));
		int top = Math.max(0, (int) Math.floor(y0));
		int right = Math.min(guiW, (int) Math.ceil(x1));
		int bottom = Math.min(guiH, (int) Math.ceil(y1));
		return right <= left || bottom <= top ? null : new ScreenRectangle(left, top, right - left, bottom - top);
	}

	private record Quad(Vector2f a, Vector2f b, Vector2f c, Vector2f d, int color) {
		/** Corners in the order Minecraft's own GUI rectangles use; the GUI pipeline drops quads wound the other way. */
		void build(VertexConsumer out) {
			boolean flip = WorldToScreen.area(a, b, c, d) > 0;
			for (Vector2f p : flip ? List.of(d, c, b, a) : List.of(a, b, c, d)) {
				out.addVertexWith2DPose(IDENTITY, p.x, p.y).setColor(color);
			}
		}
	}

	/** The whole marker as one GUI element, drawn in list order. */
	private record Marker(List<Quad> quads, ScreenRectangle bounds) implements GuiElementRenderState {
		@Override
		public void buildVertices(VertexConsumer out) {
			for (Quad q : quads) q.build(out);
		}

		@Override
		public RenderPipeline pipeline() {
			return RenderPipelines.GUI;
		}

		@Override
		public TextureSetup textureSetup() {
			return TextureSetup.noTexture();
		}

		@Override
		public ScreenRectangle scissorArea() {
			return null;
		}
	}
}
