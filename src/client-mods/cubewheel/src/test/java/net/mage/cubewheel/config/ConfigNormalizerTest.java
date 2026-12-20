package net.mage.cubewheel.config;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConfigNormalizerTest {
	@Test void aNegativeListThresholdIsClampedWithoutAnyFile() {
		CubeWheelConfig c = DefaultConfig.create();
		c.listThreshold = -5;
		List<String> warnings = new ArrayList<>();
		ConfigNormalizer.normalize(c, warnings);
		assertEquals(3, c.listThreshold);
		assertTrue(warnings.isEmpty());
	}

	@Test void quickKeysAlwaysHaveOneTrimmedCommandEach() {
		CubeWheelConfig c = DefaultConfig.create();
		assertEquals(List.of("", "", ""), c.quick.commands);
		c.quick = null;
		ConfigNormalizer.normalize(c, new ArrayList<>());
		assertEquals(List.of("", "", ""), c.quick.commands);
		c.quick.commands = new ArrayList<>(List.of(" /home armor "));
		ConfigNormalizer.normalize(c, new ArrayList<>());
		assertEquals(List.of("/home armor", "", ""), c.quick.commands);
		assertEquals("/home armor", c.quick.command(0));
		assertEquals("", c.quick.command(7));
		c.quick.commands = new ArrayList<>(List.of("/a", "/b", "/c", "/d"));
		ConfigNormalizer.normalize(c, new ArrayList<>());
		assertEquals(List.of("/a", "/b", "/c"), c.quick.commands); // only three keys
		c.quick.setCommand(2, null);
		assertEquals("", c.quick.command(2));
	}

	@Test void theCharmsPanelLeavesTheOldDefaultThatSatOnTheActionBar() {
		CubeWheelConfig c = DefaultConfig.create();
		c.charms.position = new CubeWheelConfig.Position("bottom_center", 0, DefaultConfig.OLD_CHARMS_Y);
		ConfigNormalizer.normalize(c, new ArrayList<>());
		assertEquals(76, c.charms.position.y);
		c.charms.position = new CubeWheelConfig.Position("bottom_center", 0, 90); // moved by hand: kept
		ConfigNormalizer.normalize(c, new ArrayList<>());
		assertEquals(90, c.charms.position.y);
	}

	@Test void theThirdPersonMarkerIsOnAndAMissingSectionIsFilled() {
		CubeWheelConfig c = DefaultConfig.create();
		assertTrue(c.thirdPerson.targetMarker);
		c.thirdPerson = null; // a file from before the marker
		ConfigNormalizer.normalize(c, new java.util.ArrayList<>());
		assertTrue(c.thirdPerson.targetMarker);
	}

	@Test void theFloorUnderAMobIsOnAndAMissingSectionIsFilled() {
		CubeWheelConfig c = DefaultConfig.create();
		assertTrue(c.mobFloor.enabled);
		c.mobFloor = null; // a file from before it
		ConfigNormalizer.normalize(c, new java.util.ArrayList<>());
		assertTrue(c.mobFloor.enabled);
	}

	@Test void theFirstPersonMarkerIsOnAndAMissingSectionIsFilled() {
		CubeWheelConfig c = DefaultConfig.create();
		assertTrue(c.firstPerson.targetMarker);
		c.firstPerson = null; // a file from before the marker
		ConfigNormalizer.normalize(c, new java.util.ArrayList<>());
		assertTrue(c.firstPerson.targetMarker);
	}

	@Test void toastSecondsAreClampedAndAMissingSectionIsFilled() {
		CubeWheelConfig c = DefaultConfig.create();
		assertTrue(c.toast.enabled);
		assertEquals(1.5, c.toast.seconds);
		c.toast.seconds = 0.1;
		ConfigNormalizer.normalize(c, new ArrayList<>());
		assertEquals(0.5, c.toast.seconds);
		c.toast.seconds = 60;
		ConfigNormalizer.normalize(c, new ArrayList<>());
		assertEquals(5.0, c.toast.seconds);
		c.toast.seconds = Double.NaN;
		ConfigNormalizer.normalize(c, new ArrayList<>());
		assertEquals(1.5, c.toast.seconds);
		c.toast = null; // a file from before the popup
		ConfigNormalizer.normalize(c, new ArrayList<>());
		assertTrue(c.toast.enabled);
		assertEquals(1.5, c.toast.seconds);
	}

	@Test void anInvalidBossWarpRegexIsDroppedWithAWarning() {
		CubeWheelConfig c = DefaultConfig.create();
		c.events.bossWarps.clear();
		c.events.bossWarps.put("(unclosed", "/warp x");
		c.events.bossWarps.put("(?i)ok", "warp ok");
		List<String> warnings = new ArrayList<>();
		ConfigNormalizer.normalize(c, warnings);
		assertEquals(List.of("(?i)ok"), new ArrayList<>(c.events.bossWarps.keySet()));
		assertEquals("/warp ok", c.events.bossWarps.get("(?i)ok"));
		assertEquals(1, warnings.size());
		assertTrue(warnings.get(0).contains("(unclosed"));
	}

	@Test void commandCooldownsDefaultToHealAndDropBadDurations() {
		CubeWheelConfig c = DefaultConfig.create();
		assertEquals(java.util.Map.of("/heal", "10m", "/feed", "10m"), c.cooldowns.commands);
		c.cooldowns.commands = null; // a file from before command cooldowns
		ConfigNormalizer.normalize(c, new ArrayList<>());
		assertEquals(java.util.Map.of("/heal", "10m", "/feed", "10m"), c.cooldowns.commands);
		c.cooldowns.commands = new java.util.LinkedHashMap<>();
		c.cooldowns.commands.put("Heal", "2m 30s");
		c.cooldowns.commands.put("/fly", "soon");
		c.cooldowns.commands.put("", "10s");
		List<String> warnings = new ArrayList<>();
		ConfigNormalizer.normalize(c, warnings);
		assertEquals(java.util.Map.of("/heal", "2m 30s"), c.cooldowns.commands);
		assertEquals(2, warnings.size(), warnings.toString());
		assertTrue(warnings.get(0).contains("/fly"));
	}

	@Test void clientActionCommandsAreLeftAloneWhilePlainOnesGetASlash() {
		WheelNode action = new WheelNode();
		action.label = "Move panels";
		action.command = "  cubewheel:arrange ";
		WheelNode plain = new WheelNode();
		plain.label = "Crops";
		plain.command = "warp crops";
		List<WheelNode> out = ConfigNormalizer.normalizeNodes(new ArrayList<>(List.of(action, plain)));
		assertEquals("cubewheel:arrange", out.get(0).command);
		assertEquals("/warp crops", out.get(1).command);
	}

	@Test void clientActionArcEntriesAreLeftAloneToo() {
		WheelNode slice = new WheelNode();
		slice.label = "More";
		slice.command = "warp x";
		WheelNode arc = new WheelNode();
		arc.label = "Move panels";
		arc.command = "CubeWheel:Arrange";
		slice.arc = new ArrayList<>(List.of(arc));
		List<WheelNode> out = ConfigNormalizer.normalizeNodes(new ArrayList<>(List.of(slice)));
		assertEquals("CubeWheel:Arrange", out.get(0).arc.get(0).command);
	}

	@Test void aDraggedPositionKeepsItsAnchorAndMayGoNegativeFromACentreLine() {
		CubeWheelConfig.Position p = new CubeWheelConfig.Position("custom", -40, -12);
		p.anchorX = "CENTER";
		p.anchorY = " middle";
		ConfigNormalizer.normalizePosition(p, DefaultConfig.eventsPosition());
		assertEquals("center", p.anchorX);
		assertEquals("middle", p.anchorY);
		assertEquals(-40, p.x);
		assertEquals(-12, p.y);
	}

	@Test void aHalfMissingAnchorOrACornerPositionDropsItAndClampsAsBefore() {
		CubeWheelConfig.Position old = new CubeWheelConfig.Position("custom", -5, 304);
		old.anchorX = "right"; // anchorY missing: an old top-left position, re-anchored when drawn
		ConfigNormalizer.normalizePosition(old, DefaultConfig.eventsPosition());
		assertNull(old.anchorX);
		assertNull(old.anchorY);
		assertEquals(0, old.x);
		CubeWheelConfig.Position corner = new CubeWheelConfig.Position("top_left", 4, 4);
		corner.anchorX = "right";
		corner.anchorY = "bottom";
		ConfigNormalizer.normalizePosition(corner, DefaultConfig.statusPosition());
		assertNull(corner.anchorX);
		assertNull(corner.anchorY);
	}
}
