package net.mage.cubewheel.hud;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import net.mage.cubewheel.CubeWheelClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;

/**
 * A picture as Minecraft itself ships it, read from the game's built-in textures, so resource packs cannot repaint it.
 * Grove draws the Speed effect as a feather and the elytra as grey wings, which made Fly and Sprint look like the old
 * feather again (Michael 2026-12-21). Read once, on first use, on the render thread.
 */
public final class StockIcon {
	/** The elytra item, 16 px. */
	public static final StockIcon ELYTRA = new StockIcon("textures/item/elytra.png", "elytra");
	/** The Speed effect: a boot with speed lines, 18 px. */
	public static final StockIcon SPEED = new StockIcon("textures/mob_effect/speed.png", "speed");

	private final Identifier source;
	private final Identifier texture;
	private boolean tried;
	private boolean loaded;
	private int size;

	private StockIcon(String path, String name) {
		this.source = Identifier.withDefaultNamespace(path);
		this.texture = Identifier.fromNamespaceAndPath(CubeWheelClient.MOD_ID, "stock/" + name);
	}

	/** True once the picture is loaded; false when it could not be read, and the caller should draw something else. */
	public boolean ready() {
		if (!tried) {
			tried = true;
			load();
		}
		return loaded;
	}

	/** The picture's width and height in pixels; it is square. */
	public int size() {
		return size;
	}

	/** The loaded picture, for {@code GuiGraphics.blit}. */
	public Identifier texture() {
		return texture;
	}

	private void load() {
		Minecraft mc = Minecraft.getInstance();
		IoSupplier<InputStream> in = mc.getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, source);
		if (in == null) {
			CubeWheelClient.LOG.warn("[cubewheel] {} is not in Minecraft's own textures", source);
			return;
		}
		try (InputStream s = in.get()) {
			NativeImage image = NativeImage.read(s);
			size = image.getWidth();
			mc.getTextureManager().register(texture, new DynamicTexture(texture::toString, image));
			loaded = true;
		} catch (IOException | RuntimeException e) {
			CubeWheelClient.LOG.warn("[cubewheel] could not read {}", source, e);
		}
	}
}
