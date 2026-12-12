package net.mage.cubewheel.config;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** A list of strings that may also be written as one string ({@code "thenClick": "Island Team Quests"}). */
public final class StringOrList extends TypeAdapter<List<String>> {
	@Override
	public void write(JsonWriter out, List<String> value) throws IOException {
		if (value == null) {
			out.nullValue();
			return;
		}
		out.beginArray();
		for (String s : value) out.value(s);
		out.endArray();
	}

	@Override
	public List<String> read(JsonReader in) throws IOException {
		JsonToken t = in.peek();
		if (t == JsonToken.NULL) {
			in.nextNull();
			return null;
		}
		List<String> out = new ArrayList<>();
		if (t != JsonToken.BEGIN_ARRAY) {
			out.add(in.nextString());
			return out;
		}
		in.beginArray();
		while (in.hasNext()) {
			if (in.peek() == JsonToken.NULL) {
				in.nextNull();
				out.add(null);
			} else {
				out.add(in.nextString());
			}
		}
		in.endArray();
		return out;
	}
}
