package net.mage.cubewheel.tracker;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.List;
import net.mage.cubewheel.tracker.local.WorldScope.Mode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Timed entries (a live deadline, e.g. task-board tasks) lead their Quests panel group, soonest first. */
class TrackerStoreTimedFirstTest {
	@TempDir Path dir;
	static final long NOW = 1_800_000_000_000L, HOUR = 3_600_000L;
	static final String QUEST = "pquests:Miner", SHEEP = "tasks:Kill 401 Sheep", COWS = "tasks:Kill 120 Cows";

	TrackerStore store() {
		TrackerStore s = new TrackerStore(dir.resolve("t.json"));
		s.update("pquests", "Miner", new ProgressExtractor.Progress(40, 100), NOW); // 40%
		s.update("tasks", "Kill 401 Sheep", new ProgressExtractor.Progress(0, 401), NOW); // 0%
		s.update("tasks", "Kill 120 Cows", new ProgressExtractor.Progress(0, 120), NOW); // 0%
		return s;
	}

	static List<String> ids(TrackerStore s, int maxLines) {
		return s.hudSections(maxLines, false, null, List.of(), Mode.OFF, null, NOW).stream()
				.flatMap(h -> h.rows().stream()).map(r -> r.item().id()).toList();
	}

	@Test void aTimedTaskAtNoughtPercentLeadsAQuestAtForty() {
		TrackerStore s = store();
		s.setDue(SHEEP, NOW + 4 * HOUR);
		assertEquals(List.of(SHEEP, QUEST, COWS), ids(s, 10));
		assertEquals(List.of(SHEEP), ids(s, 1)); // not cut into "+N more"
	}

	@Test void anExpiredDeadlineSortsAsUsual() {
		TrackerStore s = store();
		s.setDue(SHEEP, NOW - HOUR);
		assertEquals(List.of(QUEST, COWS, SHEEP), ids(s, 10)); // 40% first, then the 0% ones by name
	}

	@Test void twoTimedTasksGoSoonestFirst() {
		TrackerStore s = store();
		s.setDue(SHEEP, NOW + 4 * HOUR);
		s.setDue(COWS, NOW + 2 * HOUR);
		assertEquals(List.of(COWS, SHEEP, QUEST), ids(s, 10));
	}

	@Test void pinnedEntriesKeepTheirOrder() {
		TrackerStore s = store();
		s.togglePin(QUEST);
		s.togglePin(SHEEP);
		s.setDue(SHEEP, NOW + HOUR);
		assertEquals(List.of(QUEST, SHEEP, COWS), ids(s, 10));
	}
}
