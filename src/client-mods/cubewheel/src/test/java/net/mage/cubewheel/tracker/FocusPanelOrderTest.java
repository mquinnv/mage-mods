package net.mage.cubewheel.tracker;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class FocusPanelOrderTest {
	private static FocusPanelModel.Focus f(String name, double fraction, boolean done) {
		return new FocusPanelModel.Focus("", "", name, "", fraction, done, "", List.of(), "", false);
	}

	@Test
	void mostCompleteFirstWhateverWasCreditedLast() {
		List<FocusPanelModel.Focus> newestFirst = List.of(f("sheep", 0.08, false), f("mobs", 0.45, false), f("chal", 0.001, false));
		assertEquals(List.of("mobs", "sheep", "chal"),
				FocusPanel.byProgress(newestFirst).stream().map(FocusPanelModel.Focus::objective).toList());
	}

	@Test
	void doneLeadsAndUnknownFractionTrails() {
		List<FocusPanelModel.Focus> in = List.of(f("unknown", -1, false), f("half", 0.5, false), f("done", 0.2, true));
		assertEquals(List.of("done", "half", "unknown"),
				FocusPanel.byProgress(in).stream().map(FocusPanelModel.Focus::objective).toList());
	}

	@Test
	void tiesKeepNewestCreditedOrder() {
		List<FocusPanelModel.Focus> in = List.of(f("a", 0.3, false), f("b", 0.3, false));
		assertEquals(List.of("a", "b"), FocusPanel.byProgress(in).stream().map(FocusPanelModel.Focus::objective).toList());
	}
}
