package net.mage.cubewheel.island;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class IslandPresenceTest {
	@TempDir Path dir;

	/** The Skyblock sidebar's world line, small capitals and all (capture 2026-12-12). */
	@Test void readsTheSmallCapitalWorldLine() {
		assertEquals("VetaPhoenix79", IslandPresence.worldOf(List.of("", "⛃ ᴍᴏɴᴇʏ: $148.02k", "⌖ ᴡᴏʀʟᴅ: VetaPhoenix79", "⚒ ꜱᴋɪʟʟꜱ: Lvl 188")));
		assertEquals("Kilton Sr Lair", IslandPresence.worldOf(List.of("§7⌖ §fᴡᴏʀʟᴅ: §fKilton Sr Lair")));
		assertNull(IslandPresence.worldOf(List.of("⛃ Money: $17.31M")));
	}

	@Test void learnsYourIslandFromIsGo() {
		IslandPresence p = new IslandPresence(dir.resolve("island.json"));
		p.world("Qualan", "Spawn", 0);
		assertNull(p.onOwnIsland("Qualan"));
		p.sent("/is go", 1_000);
		p.world("Qualan", "Spawn", 1_500); // not yet moved
		p.world("Qualan", "VetaPhoenix79", 3_000);
		assertEquals(Boolean.TRUE, p.onOwnIsland("Qualan"));
		p.world("Qualan", "Hell", 60_000);
		assertEquals(Boolean.FALSE, p.onOwnIsland("Qualan"));
		IslandPresence again = new IslandPresence(dir.resolve("island.json"));
		again.load();
		assertEquals("VetaPhoenix79", again.island("Qualan"));
	}

	@Test void aWorldChangeLongAfterIsGoTeachesNothing() {
		IslandPresence p = new IslandPresence(dir.resolve("island.json"));
		p.world("Qualan", "Spawn", 0);
		p.sent("/is go", 0);
		p.world("Qualan", "Hell", IslandPresence.WINDOW_MS + 1);
		assertNull(p.island("Qualan"));
	}

	@Test void otherCommandsTeachNothing() {
		IslandPresence p = new IslandPresence(dir.resolve("island.json"));
		p.world("Qualan", "Spawn", 0);
		p.sent("/is warp Hell", 0);
		p.world("Qualan", "Hell", 1_000);
		assertNull(p.island("Qualan"));
	}

	@Test void aWorldWithYourNameIsYours() {
		IslandPresence p = new IslandPresence(null);
		p.world("Qualan", "Qualan", 0);
		assertEquals(Boolean.TRUE, p.onOwnIsland("qualan"));
	}
}
