package net.mage.cubewheel.status;

import net.mage.cubewheel.CubeWheelClient;
import net.mage.cubewheel.config.CubeWheelConfig;
import net.mage.cubewheel.config.DefaultConfig;
import net.mage.cubewheel.hud.Fit;
import net.mage.cubewheel.hud.HudLayout;
import net.mage.cubewheel.hud.Panel;
import net.mage.cubewheel.hud.StockIcon;
import net.mage.cubewheel.tracker.local.mc.LocalSignals;
import net.mage.cubewheel.wheel.Icons;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/**
 * The "Status" panel (top left, above Jobs). While {@code status.armor}: a gear row (the armor pieces, a dot, the
 * main- and off-hand items, then the set you wear, "Phoenix 4/4") and under it what the set bonus does (an effect
 * that only applies "in Resource World" dimmed while you are not there), or "⚠ no set bonus" when too few pieces
 * are worn. A piece wearing out gets Minecraft's thin durability bar on its
 * icon. Then an elytra with "Fly: on" (green) or "Fly: off" (red): whether the server lets you fly; beside it,
 * the Speed effect's boot with "Sprint: on"/"off" (toggle sprint latched, or sprinting). Then, past a
 * rule, a 2×2 grid: coordinates and facing | biome and a light-level disc / FPS and speed | game
 * time and the real clock behind their item icons. Drawn by {@link net.mage.cubewheel.hud.PanelsHud} in CubeWheel's
 * style; replaces SimpleHUD Enhanced's status text and equipment display. Shown wherever you play while
 * {@code status.enabled}.
 */
public final class StatusPanel {
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	/** The gear row's slots: the armor, then main and off hand. */
	private static final EquipmentSlot[] GEAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
			EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
	private static final int GREY = 0xFFAAAAAA;
	/** A set bonus that is not on (fewer pieces than a full set, no requirement stated). */
	private static final int DIM = 0xFF707070;

	/** The set's name in the gear row is cut to this many pixels, so the box never gets very wide. */
	private static final int MAX_NAME_W = 90;

	/** Replaces the set bonus when the lore's bonus needs more pieces than are worn. */
	private static final String NO_BONUS = "⚠ no set bonus";
	/** Between the armor and the held items. The leading space evens the gap after the item icons. */
	private static final String DOT = " ·";
	private static final String FLY_ICON = DefaultConfig.FLY_ICON;
	private static final String FLY_ON = "Fly: on";
	private static final String FLY_OFF = "Fly: off";
	/**
	 * The Speed effect's icon, as on a beacon: a boot with speed lines (Michael 2026-12-19). Both icons are drawn as
	 * Minecraft ships them ({@link StockIcon}); these are only for when that cannot be read.
	 */
	private static final Identifier SPRINT_ICON = Hud.getMobEffectSprite(MobEffects.SPEED);
	private static final String SPRINT_ON = "Sprint: on";
	private static final String SPRINT_OFF = "Sprint: off";
	/** The wheel's red for "Fly: off"; "Sprint: off" too. */
	private static final int FLY_OFF_COLOR = 0xFFFF7777;
	private static final String GAME_TIME_ICON = "minecraft:grass_block";
	/** The real clock's icon: the clock item (the globe banner pattern was an unreadable blob, Michael 2026-10-08). */
	private static final String CLOCK_ICON = "minecraft:clock";

	/**
	 * The armor items {@link #set} was made from, by identity: the server sends a new stack when a piece changes, so
	 * lore is parsed only then, not every frame.
	 */
	private static final Object[] worn = new Object[ARMOR.length];
	private static ArmorSet set = ArmorSet.NONE;
	/** Per {@link #GEAR} slot: the item last checked for "Unbreakable" (by identity), and the answer. */
	private static final Object[] checked = new Object[GEAR.length];
	private static final boolean[] unbreakable = new boolean[GEAR.length];

	private static double lastX, lastZ;
	private static boolean hasLast;
	/** Horizontal speed, smoothed over a few ticks (blocks per second). */
	private static double speed;

	private StatusPanel() {}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			LocalPlayer p = mc.player;
			if (p == null) {
				hasLast = false;
				return;
			}
			if (hasLast) {
				double perSecond = Math.hypot(p.getX() - lastX, p.getZ() - lastZ) * 20;
				speed = speed * 0.6 + perSecond * 0.4;
			}
			lastX = p.getX();
			lastZ = p.getZ();
			hasLast = true;
		});
	}

	public static Optional<Panel> panel(long now) {
		CubeWheelConfig cfg = CubeWheelClient.config().current();
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (!cfg.status.enabled || p == null || mc.level == null) return Optional.empty();
		List<Panel.Line> lines = new ArrayList<>(3);
		if (cfg.status.armor) gear(p, lines);
		// Whether the server lets you fly right now (/fly): green on, red off. The Fly entry in Heal's arc shows the
		// same while the wheel is open; this row is for the rest of the time (Michael 2026-10-08/09).
		boolean mayFly = p.getAbilities().mayfly;
		// Sprint beside it, so the box stays one row shorter (Michael 2026-12-12, 12-17): on while toggle sprint is latched (the sprint key's isDown() is
		// the toggle's state when Options > Controls has Sprint: Toggle) or while you are actually sprinting.
		boolean sprint = mc.options.keySprint.isDown() || p.isSprinting();
		lines.add(Panel.Line.pieces(List.of(
				new Panel.Piece(StockIcon.ELYTRA.ready() ? StockIcon.ELYTRA : Icons.stack(FLY_ICON), mayFly ? FLY_ON : FLY_OFF, mayFly ? Panel.GREEN : FLY_OFF_COLOR),
				new Panel.Piece(StockIcon.SPEED.ready() ? StockIcon.SPEED : SPRINT_ICON, sprint ? SPRINT_ON : SPRINT_OFF, sprint ? Panel.GREEN : FLY_OFF_COLOR))));
		BlockPos pos = p.blockPosition();
		String biome = mc.level.getBiome(pos).unwrapKey().map(k -> StatusFormat.biome(k.identifier().toString())).orElse("");
		LocalTime clock = LocalTime.now();
		Panel.Grid grid = new Panel.Grid(List.of(
				List.of(Panel.Cell.split(StatusFormat.coords(pos.getX(), pos.getY(), pos.getZ()),
								StatusFormat.facing(p.getDirection().getName()), Panel.WHITE),
						Panel.Cell.disc(biome, Panel.WHITE, mc.level.getMaxLocalRawBrightness(pos))),
				List.of(Panel.Cell.split(mc.getFps() + " fps", StatusFormat.speed(speed), Panel.WHITE),
						new Panel.Cell(Icons.stack(GAME_TIME_ICON), StatusFormat.gameTime(mc.level.getOverworldClockTime()), GREY,
								Icons.stack(CLOCK_ICON), StatusFormat.clock(clock.getHour(), clock.getMinute()), GREY, -1))));
		CubeWheelConfig.Position at = cfg.status.position;
		// The title carries the key that moves every panel: "Status · move [,]" (Michael 2026-10-08).
		String title = net.mage.cubewheel.hud.KeyHint.titled("Status", "move", net.mage.cubewheel.Keybinds.arrange);
		// The SVA catalog's key as well: the titles are where the key hints live (moved off the Charms strip, 2026-10-08).
		String catalog = net.mage.cubewheel.hud.KeyHint.bracket(net.mage.cubewheel.Keybinds.svaCatalog);
		if (!catalog.isEmpty()) title += " · SVAs " + catalog;
		return Optional.of(new Panel(title, lines, HudLayout.Corner.parse(at.corner), at.x, at.y, grid));
	}

	/**
	 * The worn set, from the four pieces' names and lore (see {@link ArmorSet#of(List, List)}); re-read only when an
	 * armor item changes. Client thread only.
	 */
	public static ArmorSet armorSet(LocalPlayer p) {
		boolean changed = false;
		for (int i = 0; i < ARMOR.length; i++) {
			Object s = p.getItemBySlot(ARMOR[i]);
			if (s != worn[i]) {
				worn[i] = s;
				changed = true;
			}
		}
		if (changed) set = readSet(p);
		return set;
	}

	private static ArmorSet readSet(LocalPlayer p) {
		List<String> names = new ArrayList<>(4);
		List<List<String>> lores = new ArrayList<>(4);
		for (EquipmentSlot slot : ARMOR) {
			ItemStack s = p.getItemBySlot(slot);
			if (s.isEmpty()) {
				names.add(null);
				lores.add(List.of());
				continue;
			}
			names.add(s.getHoverName().getString());
			lores.add(lore(s));
		}
		return ArmorSet.of(names, lores);
	}

	private static List<String> lore(ItemStack s) {
		ItemLore lore = s.get(DataComponents.LORE);
		return lore == null ? List.of() : lore.lines().stream().map(Component::getString).toList();
	}

	/**
	 * The gear row and the set bonus row. Empty slots are left out; the dot only sits between armor and held items.
	 * The set's name and count follow (the count green at 4/4, both yellow when the bonus is not met); with no armor
	 * and nothing held, "No armor".
	 */
	private static void gear(LocalPlayer p, List<Panel.Line> lines) {
		List<Panel.Piece> strip = new ArrayList<>(9);
		boolean armor = false, dotted = false;
		for (int i = 0; i < GEAR.length; i++) {
			ItemStack s = p.getItemBySlot(GEAR[i]);
			if (s.isEmpty()) continue;
			if (i < ARMOR.length) {
				armor = true;
			} else if (armor && !dotted) {
				strip.add(new Panel.Piece(null, DOT, GREY));
				dotted = true;
			}
			strip.add(piece(i, s));
		}
		ArmorSet set = armorSet(p);
		boolean unmet = set.bonusUnmet();
		if (set.worn() > 0) {
			// A leading space evens the gap after the item icons, which sit tight.
			Font font = Minecraft.getInstance().font;
			String name = Fit.cut(" " + set.name(), MAX_NAME_W, font::width);
			strip.add(new Panel.Piece(null, name, unmet ? Panel.YELLOW : Panel.WHITE));
			strip.add(new Panel.Piece(null, set.count(), set.matching() == 4 ? Panel.GREEN : unmet ? Panel.YELLOW : Panel.WHITE));
		} else if (strip.isEmpty()) {
			strip.add(new Panel.Piece(null, set.name(), GREY));
		}
		lines.add(Panel.Line.pieces(strip));
		if (unmet) {
			lines.add(new Panel.Line(NO_BONUS, Panel.YELLOW).withLoose());
		} else if (!set.bonus().isEmpty()) {
			// The bonus is on when the stated requirement is met; with none stated, at a full set. Each effect is
			// its own piece, so one that only applies in the Resource World (minecraft:resource_world, whose tokens
			// carry "resource") can dim on its own elsewhere; outside a level the world is UNKNOWN (no tokens).
			boolean on = set.required() > 0 || set.matching() == 4;
			boolean resource = LocalSignals.currentWorld().tokens().contains("resource");
			lines.add(Panel.Line.pieces(StatusFormat.bonusPieces(set.bonus(), on, resource, GREY, DIM)).withLoose());
		}
	}

	/** An item of the gear row, with a wear bar only while it wears out (see {@link StatusFormat#wear}). */
	private static Panel.Piece piece(int slot, ItemStack s) {
		if (s != checked[slot]) {
			checked[slot] = s;
			unbreakable[slot] = s.has(DataComponents.UNBREAKABLE) || StatusFormat.unbreakableLore(lore(s));
		}
		double left = s.isDamageableItem() && s.getMaxDamage() > 0 ? 1 - s.getDamageValue() / (double) s.getMaxDamage() : -1;
		double wear = StatusFormat.wear(left, unbreakable[slot]);
		return new Panel.Piece(s, "", Panel.WHITE, wear, wear < 0 ? 0 : StatusFormat.wearColor(wear));
	}
}
