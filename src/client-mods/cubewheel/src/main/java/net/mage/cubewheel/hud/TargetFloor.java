package net.mage.cubewheel.hud;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.mage.cubewheel.CubeWheelClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.SimpleGizmoCollector;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Colours the floor under the mob a click would hit (Michael 2026-12-19). Like {@link TargetMarker} it only shows
 * Minecraft's own target ({@code Minecraft.hitResult}). Drawn in the world with Minecraft's gizmos, not on the HUD, so
 * the mob stands on the colour and walls hide it.
 */
public final class TargetFloor {
	/** A strong red, still a little see-through; its border is solid (Michael 2026-12-19: "more vibrant. maybe outlined"). */
	private static final GizmoStyle FILL = GizmoStyle.fill(0xA0FF1A1A);
	private static final GizmoStyle BORDER = GizmoStyle.fill(0xFFFF0000);
	/** Above the block's surface, so the two do not flicker through each other. */
	private static final double LIFT = 0.02;
	/** The floor is looked for from this far above the mob's feet (it may stand in a slab or a step up)... */
	private static final double ABOVE = 0.5;
	/** ...to this far below them (a mob in the air). */
	private static final double BELOW = 6;

	private static final SimpleGizmoCollector COLLECTOR = new SimpleGizmoCollector();
	private static boolean failed;

	private TargetFloor() {}

	public static void register() {
		LevelExtractionEvents.END_EXTRACTION.register(TargetFloor::extract);
	}

	private static void extract(LevelExtractionContext ctx) {
		if (failed) return;
		try {
			Entity mob = target();
			if (mob == null) return;
			// Minecraft has already gathered this frame's gizmos when this event runs, so hand ours over directly.
			try (Gizmos.TemporaryCollection open = Gizmos.withCollector(COLLECTOR)) {
				draw(ctx.level(), mob, mob.getPosition(ctx.deltaTracker().getGameTimeDeltaPartialTick(false)));
			}
			ctx.levelRenderer().addMainThreadGizmos(COLLECTOR.drainGizmos());
		} catch (RuntimeException e) {
			CubeWheelClient.LOG.error("[cubewheel] colouring the floor under the target failed", e);
			failed = true;
		}
	}

	/** The mob under the crosshair and in reach; null when there is none, or nothing should show. */
	private static Entity target() {
		Minecraft mc = Minecraft.getInstance();
		if (!CubeWheelClient.config().current().mobFloor.enabled || mc.player == null || mc.level == null) return null;
		if (mc.gui.screen() != null || mc.gui.hud.isHidden()) return null;
		if (!(mc.hitResult instanceof EntityHitResult hit)) return null;
		Entity e = hit.getEntity();
		// A ManaCube model mob is hit through an interaction riding a cloud; other interactions are buttons and signs.
		if (e instanceof Interaction) return e.getVehicle() instanceof AreaEffectCloud ? e : null;
		return e instanceof LivingEntity && !(e instanceof Player) && !(e instanceof ArmorStand) ? e : null;
	}

	/** Sized to the hitbox: a model mob's whole model made the patch far too big. */
	private static void draw(ClientLevel level, Entity mob, Vec3 at) {
		double half = FloorPatch.half(mob.getBbWidth());
		draw(level, mob, at, FloorPatch.fill(at.x, at.z, half), FILL);
		draw(level, mob, at, FloorPatch.border(at.x, at.z, half), BORDER);
	}

	private static void draw(ClientLevel level, Entity mob, Vec3 at, List<FloorPatch.Tile> tiles, GizmoStyle style) {
		for (FloorPatch.Tile t : tiles) {
			double y = floor(level, mob, t.midX(), at.y, t.midZ());
			if (Double.isNaN(y)) continue;
			Gizmos.rect(new Vec3(t.minX(), y + LIFT, t.minZ()), new Vec3(t.maxX(), y + LIFT, t.maxZ()), Direction.UP, style);
		}
	}

	/** The height of the surface at (x, z) under feet at {@code feet}; NaN when there is none near, or it is inside a block. */
	private static double floor(ClientLevel level, Entity mob, double x, double feet, double z) {
		BlockHitResult hit = level.clip(new ClipContext(new Vec3(x, feet + ABOVE, z), new Vec3(x, feet - BELOW, z),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
		if (hit.getType() == HitResult.Type.MISS || hit.isInside()) return Double.NaN;
		double y = hit.getLocation().y;
		// Mobs sink one layer into snow; the colour goes on top of it.
		BlockPos p = BlockPos.containing(x, y + 0.01, z);
		BlockState s = level.getBlockState(p);
		return s.getBlock() instanceof SnowLayerBlock ? Math.max(y, p.getY() + s.getShape(level, p).max(Direction.Axis.Y)) : y;
	}
}
