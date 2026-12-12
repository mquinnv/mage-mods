package net.mage.cubewheel.capture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Capture lines for the server's command completions, so its lists (every /warp name) can be harvested: the reply to
 * each tab-complete ("suggestions", matched to the text being completed by its request id) and the command tree sent on
 * join ("commands_tree": each root command's direct sub-commands, and which ask the server for their arguments). Pure:
 * no Minecraft/Fabric imports.
 */
public final class CommandCapture {
	/** Requests remembered while waiting for their reply; older ones are forgotten. */
	static final int MAX_PENDING = 32;

	/** One suggestion: its text and its tooltip (null = none). */
	public record Item(String text, String tooltip) {}

	/** A root command's direct sub-commands and arguments (name -> suggestion provider id, null = none). */
	public record Root(List<String> literals, Map<String, String> args) {}

	private final Map<Integer, String> pending = new LinkedHashMap<>(16, 0.75f, false) {
		@Override protected boolean removeEldestEntry(Map.Entry<Integer, String> e) {
			return size() > MAX_PENDING;
		}
	};

	/** The client asked the server to complete {@code input} under request {@code id}. */
	public synchronized void requested(int id, String input) {
		pending.put(id, input);
	}

	/** The text request {@code id} was completing (forgotten once taken), or null when unknown. */
	public synchronized String take(int id) {
		return pending.remove(id);
	}

	/** {@code kind: "suggestions"} fields: the input (if known), the range replaced and every suggestion, untruncated. */
	public static JsonObject suggestions(String input, int id, int start, int length, List<Item> items) {
		JsonObject o = new JsonObject();
		if (input != null) o.addProperty("input", input);
		o.addProperty("id", id);
		o.addProperty("start", start);
		o.addProperty("length", length);
		JsonArray a = new JsonArray();
		for (Item i : items) {
			JsonObject e = new JsonObject();
			e.addProperty("text", i.text());
			if (i.tooltip() != null) e.addProperty("tooltip", i.tooltip());
			a.add(e);
		}
		o.add("items", a);
		o.addProperty("count", items.size());
		return o;
	}

	/** The id of the provider that asks the server for suggestions. */
	public static final String ASK_SERVER = "minecraft:ask_server";

	/**
	 * {@code kind: "commands_tree"} fields: {@code literals} maps each root command to its direct sub-command names;
	 * {@code args} to its direct arguments and their suggestion provider; {@code ask_server} lists the root commands
	 * with an argument the server completes (where a tab-complete fetches a list, e.g. warp names).
	 */
	public static JsonObject tree(String host, String gamemode, Map<String, Root> roots) {
		JsonObject o = new JsonObject();
		if (host != null) o.addProperty("host", host);
		if (gamemode != null) o.addProperty("gamemode", gamemode);
		JsonObject literals = new JsonObject(), args = new JsonObject();
		JsonArray ask = new JsonArray();
		for (Map.Entry<String, Root> e : roots.entrySet()) {
			JsonArray l = new JsonArray();
			e.getValue().literals().forEach(l::add);
			literals.add(e.getKey(), l);
			if (!e.getValue().args().isEmpty()) {
				JsonObject a = new JsonObject();
				e.getValue().args().forEach((name, provider) -> a.addProperty(name, provider == null ? "" : provider));
				args.add(e.getKey(), a);
				if (e.getValue().args().containsValue(ASK_SERVER)) ask.add(e.getKey());
			}
		}
		o.add("literals", literals);
		o.add("args", args);
		o.add("ask_server", ask);
		o.addProperty("count", roots.size());
		return o;
	}
}
