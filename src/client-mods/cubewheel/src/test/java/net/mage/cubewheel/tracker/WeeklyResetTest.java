package net.mage.cubewheel.tracker;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.util.List;
import net.mage.cubewheel.tracker.local.ObjectiveInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WeeklyResetTest {
	@TempDir Path dir;

	static long et(String local) {
		return ZonedDateTime.of(java.time.LocalDateTime.parse(local), WeeklyReset.ZONE).toInstant().toEpochMilli();
	}

	@Test void resetIsSundayMidnightEastern() {
		long sunday = et("2026-12-13T00:00");
		assertEquals(sunday, WeeklyReset.lastAt(et("2026-12-13T00:33")));
		assertEquals(et("2026-12-06T00:00"), WeeklyReset.lastAt(et("2026-12-12T21:36")));
		assertEquals(sunday, WeeklyReset.nextAt(et("2026-12-12T21:36")));
		assertEquals(sunday, WeeklyReset.lastAt(sunday));
	}

	TrackerStore store(long readAt) {
		TrackerStore s = new TrackerStore(dir.resolve("t.json"));
		s.update("challenges", "Mining Master", new ProgressExtractor.Progress(53, 100), readAt);
		s.setObjective("challenges:Mining Master",
				new ObjectiveInfo(List.of(new ObjectiveInfo.Sub("Mine 2,500 Cobblestone", null)), false, false));
		return s;
	}

	/** Michael 2026-12-13: 53% on Saturday night, then 1,180 cobblestone after midnight showed 2,500 for a real 1,050. */
	@Test void lastWeeksChallengeStartsOverAtTheReset() {
		TrackerStore s = store(et("2026-12-12T21:36"));
		s.addEstimate("challenges:Mining Master", 100, et("2026-12-12T23:50")); // last week's, gone at the reset
		s.addEstimate("challenges:Mining Master", 1050, et("2026-12-13T00:30"));
		Trackable t = s.all().get(0);
		assertEquals(0, t.current(), 1e-9);
		assertEquals(1050, s.counted("challenges:Mining Master"));
		assertEquals(1050, s.row("challenges:Mining Master").orElseThrow().shownCurrent(), 1e-6);
	}

	@Test void aReadThisWeekIsKept() {
		TrackerStore s = store(et("2026-12-13T00:10"));
		s.addEstimate("challenges:Mining Master", 25, et("2026-12-13T00:30"));
		assertEquals(53, s.all().get(0).current(), 1e-9);
		assertEquals(25, s.counted("challenges:Mining Master"));
	}

	@Test void otherSourcesNeverRoll() {
		TrackerStore s = new TrackerStore(dir.resolve("t.json"));
		s.update("isquests", "Miner", new ProgressExtractor.Progress(40, 100), et("2026-12-12T21:36"));
		assertEquals(0, s.rollWeek(et("2026-12-13T00:30")));
		assertEquals(40, s.all().get(0).current(), 1e-9);
	}

	@Test void aChallengeSavedLastWeekLoadsAtZero() {
		TrackerStore s = store(et("2026-12-12T21:36"));
		s.save();
		TrackerStore loaded = new TrackerStore(dir.resolve("t.json"));
		loaded.load();
		// load() uses the clock: today (2026-12-13 or later) is past that Saturday's next reset.
		assertEquals(0, loaded.all().get(0).current(), 1e-9);
	}
}
