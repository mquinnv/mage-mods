package net.mage.cubewheel.tracker;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;

/**
 * When ManaCube's weekly quest-menu challenges start over. Pure: no Minecraft/Fabric imports.
 *
 * <p>Sunday 00:00 US Eastern, from two observed resets. Skyblock's "Mining Master" read 53% at Sat 2026-12-12
 * 21:36 ET and 42% at Sun 00:33, after about 1,180 cobblestone were mined from 00:24 on (42% of 2,500 is 1,050).
 * Survival's "Sandara Slayer" climbed all week (21% Wed, 36% Sat 10-03 15:22) and "Carrot Grind" was in its slot
 * by Wed 10-07, so the reset is weekly, not daily.
 */
public final class WeeklyReset {
	static final ZoneId ZONE = ZoneId.of("America/New_York");
	static final DayOfWeek DAY = DayOfWeek.SUNDAY;

	private WeeklyReset() {}

	/** The latest reset at or before {@code now} (epoch ms). */
	public static long lastAt(long now) {
		ZonedDateTime at = Instant.ofEpochMilli(now).atZone(ZONE);
		LocalDate day = at.toLocalDate().with(TemporalAdjusters.previousOrSame(DAY));
		return day.atStartOfDay(ZONE).toInstant().toEpochMilli();
	}

	/** The first reset after {@code now} (epoch ms). */
	public static long nextAt(long now) {
		LocalDate day = Instant.ofEpochMilli(lastAt(now)).atZone(ZONE).toLocalDate().plusWeeks(1);
		return day.atStartOfDay(ZONE).toInstant().toEpochMilli();
	}
}
