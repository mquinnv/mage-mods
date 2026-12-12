package net.mage.cubewheel.capture;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.mage.cubewheel.capture.StyledText.Run;
import org.junit.jupiter.api.Test;

class StyledTextTest {
	private static Run run(String text, String color, boolean bold) {
		return new Run(text, color, bold, false, false, false, false);
	}

	@Test void plainTextStaysPlain() {
		assertEquals("◎ Overworld", StyledText.encode(List.of(Run.plain("◎ "), Run.plain("Overworld"))));
		assertEquals("", StyledText.encode(List.of()));
	}

	@Test void namedColoursAndFormatsBecomeLegacyCodes() {
		assertEquals("§7◎ §a§lThe End", StyledText.encode(List.of(run("◎ ", "gray", false), run("The End", "green", true))));
		assertEquals("§r§nunder", StyledText.encode(List.of(new Run("under", null, false, false, true, false, false))));
		assertEquals("§r§k§l§m§n§oall", StyledText.encode(List.of(new Run("all", null, true, true, true, true, true))));
		assertEquals("§r§lbold", StyledText.encode(List.of(new Run("bold", "", true, false, false, false, false))));
	}

	@Test void hexColoursAreKeptAndCodesOnlyWhereTheStyleChanges() {
		assertEquals("§#FFA04D has requested", StyledText.encode(List.of(run(" has ", "#ffa04d", false), run("requested", "#ffa04d", false))));
		assertEquals("§cred§rplain", StyledText.encode(List.of(run("red", "red", false), Run.plain("plain"))));
		assertEquals("§bVeta§#FFA04D asks", StyledText.encode(List.of(run("Veta", "aqua", false), run(" asks", "#FFA04D", false))));
	}

	@Test void emptyRunsAreSkipped() {
		assertEquals("§ax", StyledText.encode(List.of(run("", "red", false), run("x", "green", false))));
	}
}
