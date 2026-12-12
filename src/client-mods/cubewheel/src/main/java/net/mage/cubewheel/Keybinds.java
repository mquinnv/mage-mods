package net.mage.cubewheel;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/** CubeWheel key mappings (category "cubewheel:main", label key.category.cubewheel.main). */
public final class Keybinds {
	private Keybinds() {}

	public static KeyMapping wheel;
	public static KeyMapping reload;
	public static KeyMapping trackerHud;
	public static KeyMapping trackerPicker;
	public static KeyMapping capture;
	public static KeyMapping refresh;
	public static KeyMapping eventsHud;
	public static KeyMapping svaCatalog;
	public static KeyMapping jobsPanel;
	public static KeyMapping arrange;
	public static KeyMapping settings;
	/** Sends /mcmmo (one press, one command) to open the skills menu the panel reads. */
	public static KeyMapping mcmmoSkills;
	/** Sends /tpaccept &lt;name&gt;, only while a friend's teleport request is pending (see live.TpaFriends). */
	public static KeyMapping tpaAccept;
	/** "Quick command N": each sends the command set for it in the config (CubeWheelConfig.Quick). */
	public static KeyMapping[] quick = new KeyMapping[0];

	public static void register() {
		KeyMapping.Category category =
				KeyMapping.Category.register(Identifier.fromNamespaceAndPath(CubeWheelClient.MOD_ID, "main"));
		wheel = key("key.cubewheel.wheel", InputConstants.KEY_G, category);
		reload = key("key.cubewheel.reload", InputConstants.UNKNOWN.getValue(), category);
		trackerHud = key("key.cubewheel.tracker_hud", InputConstants.UNKNOWN.getValue(), category);
		trackerPicker = key("key.cubewheel.tracker_picker", InputConstants.UNKNOWN.getValue(), category);
		capture = key("key.cubewheel.capture", InputConstants.UNKNOWN.getValue(), category);
		refresh = key("key.cubewheel.refresh", InputConstants.UNKNOWN.getValue(), category);
		eventsHud = key("key.cubewheel.events_hud", InputConstants.UNKNOWN.getValue(), category);
		svaCatalog = key("key.cubewheel.sva_catalog", InputConstants.UNKNOWN.getValue(), category);
		jobsPanel = key("key.cubewheel.jobs_panel", InputConstants.UNKNOWN.getValue(), category);
		arrange = key("key.cubewheel.arrange", InputConstants.UNKNOWN.getValue(), category);
		settings = key("key.cubewheel.settings", InputConstants.UNKNOWN.getValue(), category);
		mcmmoSkills = key("key.cubewheel.mcmmo_skills", InputConstants.UNKNOWN.getValue(), category);
		tpaAccept = key("key.cubewheel.tpa_accept", InputConstants.UNKNOWN.getValue(), category);
		quick = new KeyMapping[net.mage.cubewheel.config.CubeWheelConfig.Quick.KEYS];
		for (int i = 0; i < quick.length; i++) {
			quick[i] = key("key.cubewheel.quick_" + (i + 1), InputConstants.UNKNOWN.getValue(), category);
		}
	}

	private static KeyMapping key(String name, int code, KeyMapping.Category category) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYSYM, code, category));
	}
}
