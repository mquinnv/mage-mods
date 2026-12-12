package net.mage.cubewheel.capture;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CommandCaptureTest {
	@Test void aReplyIsMatchedToItsRequestOnce() {
		CommandCapture c = new CommandCapture();
		c.requested(7, "/warp ");
		assertEquals("/warp ", c.take(7));
		assertNull(c.take(7));
		assertNull(c.take(8));
	}

	@Test void onlyTheLatestRequestsAreRemembered() {
		CommandCapture c = new CommandCapture();
		for (int i = 0; i < CommandCapture.MAX_PENDING + 5; i++) c.requested(i, "/w" + i);
		assertNull(c.take(0));
		assertEquals("/w" + (CommandCapture.MAX_PENDING + 4), c.take(CommandCapture.MAX_PENDING + 4));
	}

	@Test void suggestionsListEveryItemUntruncated() {
		List<CommandCapture.Item> items = new ArrayList<>();
		for (int i = 0; i < 300; i++) items.add(new CommandCapture.Item("warp" + i, i == 0 ? "Spawn" : null));
		JsonObject o = CommandCapture.suggestions("/warp ", 3, 6, 0, items);
		assertEquals("/warp ", o.get("input").getAsString());
		assertEquals(6, o.get("start").getAsInt());
		assertEquals(0, o.get("length").getAsInt());
		assertEquals(300, o.getAsJsonArray("items").size());
		assertEquals("Spawn", o.getAsJsonArray("items").get(0).getAsJsonObject().get("tooltip").getAsString());
		assertFalse(o.getAsJsonArray("items").get(1).getAsJsonObject().has("tooltip"));
		assertFalse(CommandCapture.suggestions(null, 3, 0, 0, List.of()).has("input"));
	}

	@Test void theTreeNamesSubCommandsAndServerCompletedArguments() {
		Map<String, CommandCapture.Root> roots = new LinkedHashMap<>();
		Map<String, String> warpArgs = new LinkedHashMap<>();
		warpArgs.put("warp", CommandCapture.ASK_SERVER);
		roots.put("warp", new CommandCapture.Root(List.of("list"), warpArgs));
		roots.put("spawn", new CommandCapture.Root(List.of(), Map.of()));
		JsonObject o = CommandCapture.tree("manacube.com", "SKYBLOCK", roots);
		assertEquals("SKYBLOCK", o.get("gamemode").getAsString());
		assertEquals("list", o.getAsJsonObject("literals").getAsJsonArray("warp").get(0).getAsString());
		assertEquals(0, o.getAsJsonObject("literals").getAsJsonArray("spawn").size());
		assertEquals(CommandCapture.ASK_SERVER, o.getAsJsonObject("args").getAsJsonObject("warp").get("warp").getAsString());
		assertEquals(1, o.getAsJsonArray("ask_server").size());
		assertEquals("warp", o.getAsJsonArray("ask_server").get(0).getAsString());
		assertEquals(2, o.get("count").getAsInt());
	}
}
