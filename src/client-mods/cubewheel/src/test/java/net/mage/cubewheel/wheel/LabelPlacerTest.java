package net.mage.cubewheel.wheel;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import net.mage.cubewheel.wheel.LabelPlacer.Rect;
import net.mage.cubewheel.wheel.LabelPlacer.Spec;
import org.junit.jupiter.api.Test;

/** Label placement while a depth-3 fan is open, modelled on Michael's beta.109 screenshots (2026-12-12). */
class LabelPlacerTest {
	static final int H = 9, REACH = 18, CX = 400, CY = 300;
	static final double SIDE = 0.35, RING = 100;

	static Spec at(double direction, double radius, int width) {
		double[] o = RadialMath.offset(direction, radius);
		return new Spec(CX + (int) Math.round(o[0]), CY + (int) Math.round(o[1]), direction, width);
	}

	static List<Rect> obstacles(List<Spec> fan, Rect[] labels) {
		List<Rect> out = new ArrayList<>();
		for (Spec s : fan) out.add(Rect.icon(s.x(), s.y()));
		for (Rect r : labels) out.add(r);
		return out;
	}

	@Test void rectsIntersectOnlyWhenTheyOverlap() {
		Rect a = new Rect(0, 0, 10, 10);
		assertTrue(a.intersects(new Rect(9, 9, 20, 20)));
		assertFalse(a.intersects(new Rect(10, 0, 20, 10))); // touching edges
		assertFalse(a.intersects(null));
		assertEquals(new Rect(2, 3, 12, 13), a.shift(2, 3));
	}

	/** Morend's one-entry fan goes straight outward (squeezed toward the screen's edge): its label left the fan. */
	@Test void aOneEntryFanStraightOutwardMovesTheParentsLabelOffIt() {
		double dir = 205; // the Worlds slot, down and to the left
		Spec morend = at(dir, 120, 36);
		List<Spec> fan = List.of(at(dir, 145, 66)); // Cursed Witch
		Rect[] fanLabels = LabelPlacer.fan(fan, H, REACH, SIDE, List.of(), 4, 6);
		List<Rect> obstacles = obstacles(fan, fanLabels);
		Rect usual = LabelPlacer.beside(morend, H, REACH, SIDE);
		assertTrue(LabelPlacer.hits(usual, obstacles), "the screenshot's case: the outward label is on the fan");

		Rect moved = LabelPlacer.parent(morend, H, REACH, SIDE, CX, CY, RING, obstacles, List.of());
		assertFalse(LabelPlacer.hits(moved, obstacles));
		assertFalse(LabelPlacer.overRing(moved, CX, CY, RING));
		assertNotEquals(usual, moved);
	}

	/** Inward, where that clears the ring; the label then sits between the disc and the wheel's centre. */
	@Test void theParentsLabelGoesInwardWhenThereIsRoom() {
		Spec parent = at(90, 150, 30); // to the right, well clear of the ring
		List<Spec> fan = List.of(at(90, 190, 40));
		Rect[] fanLabels = LabelPlacer.fan(fan, H, REACH, SIDE, List.of(), 4, 6);
		Rect moved = LabelPlacer.parent(parent, H, REACH, SIDE, CX, CY, RING, obstacles(fan, fanLabels), List.of());
		assertTrue(moved.x1() <= parent.x() - REACH + 2, moved.toString()); // on the centre's side of the disc
	}

	/** Inward would run into the ring band: the label goes beside the disc instead. */
	@Test void theParentsLabelGoesSidewaysWhenInwardMeetsTheRing() {
		Spec parent = at(0, 120, 40); // straight up, 20 px past the ring's edge
		List<Spec> fan = List.of(at(0, 160, 40));
		Rect[] fanLabels = LabelPlacer.fan(fan, H, REACH, SIDE, List.of(), 4, 6);
		List<Rect> obstacles = obstacles(fan, fanLabels);
		Rect inward = LabelPlacer.beside(parent.x(), parent.y(), 180, 40, H, REACH, SIDE);
		assertTrue(LabelPlacer.overRing(inward, CX, CY, RING));
		Rect moved = LabelPlacer.parent(parent, H, REACH, SIDE, CX, CY, RING, obstacles, List.of());
		assertFalse(LabelPlacer.overRing(moved, CX, CY, RING));
		assertFalse(LabelPlacer.hits(moved, obstacles));
		assertTrue(moved.x0() >= parent.x() + REACH - 2 || moved.x1() <= parent.x() - REACH + 2, moved.toString());
	}

	/** A sideways spot that also clears the dimmed siblings' dots wins over one that does not. */
	@Test void theParentsLabelPrefersASideClearOfTheSiblingsDots() {
		Spec parent = at(0, 120, 40);
		List<Spec> fan = List.of(at(0, 160, 40));
		Rect[] fanLabels = LabelPlacer.fan(fan, H, REACH, SIDE, List.of(), 4, 6);
		List<Rect> obstacles = obstacles(fan, fanLabels);
		Rect right = LabelPlacer.beside(parent.x(), parent.y(), 90, 40, H, REACH, SIDE);
		Rect moved = LabelPlacer.parent(parent, H, REACH, SIDE, CX, CY, RING, obstacles, List.of(right));
		assertFalse(moved.intersects(right));
		assertTrue(moved.x1() <= parent.x() - REACH + 2, moved.toString());
	}

	/** Tangleroot's four-entry fan: its end entry (Volcano rail) lands on Wolfhaven's dimmed label, which goes. */
	@Test void aDimmedSiblingsLabelOnTheFanIsLeftOut() {
		double tangle = 205, wolf = 185;
		Spec tangleroot = at(tangle, 120, 54);
		List<Spec> fan = new ArrayList<>();
		for (int k = 0; k < 4; k++) fan.add(at(tangle - 30 + k * 20, 150, 60)); // the first one is Volcano rail
		Rect[] fanLabels = LabelPlacer.fan(fan, H, REACH, SIDE, List.of(), 4, 6);
		List<Rect> obstacles = obstacles(fan, fanLabels);
		Rect parentLabel = LabelPlacer.parent(tangleroot, H, REACH, SIDE, CX, CY, RING, obstacles, List.of());
		obstacles.add(parentLabel);

		Spec wolfhaven = at(wolf, 120, 54);
		assertTrue(LabelPlacer.hits(LabelPlacer.beside(wolfhaven, H, REACH, SIDE), obstacles), "the screenshot's case");
		assertNull(LabelPlacer.sibling(wolfhaven, H, REACH, SIDE, obstacles));

		Spec burninglands = at(300, 120, 70); // far round the arc: keeps its label
		Rect kept = LabelPlacer.sibling(burninglands, H, REACH, SIDE, obstacles);
		assertEquals(LabelPlacer.beside(burninglands, H, REACH, SIDE), kept);
	}

	/** Two fan labels that would overlap: the second steps outward along its own direction instead. */
	@Test void fanLabelsThatWouldOverlapStepOutward() {
		List<Spec> fan = List.of(at(170, 160, 80), at(178, 160, 80));
		Rect first = LabelPlacer.beside(fan.get(0), H, REACH, SIDE), second = LabelPlacer.beside(fan.get(1), H, REACH, SIDE);
		assertTrue(first.intersects(second));
		Rect[] placed = LabelPlacer.fan(fan, H, REACH, SIDE, List.of(), 4, 10);
		assertEquals(first, placed[0]);
		assertFalse(placed[0].intersects(placed[1]));
		assertTrue(placed[1].y0() > second.y0(), "moved outward (down, for an entry below the centre)");
	}

	/** A fan label also steps away from the parent's label. */
	@Test void fanLabelsAvoidTheParentsLabel() {
		Spec entry = at(90, 160, 40);
		Rect usual = LabelPlacer.beside(entry, H, REACH, SIDE);
		Rect[] placed = LabelPlacer.fan(List.of(entry), H, REACH, SIDE, List.of(usual), 4, 20);
		assertFalse(placed[0].intersects(usual));
		assertTrue(placed[0].x0() > usual.x0());
	}

	@Test void overRingMeasuresTheNearestPoint() {
		assertTrue(LabelPlacer.overRing(new Rect(CX - 5, CY - 105, CX + 5, CY - 95), CX, CY, RING));
		assertFalse(LabelPlacer.overRing(new Rect(CX - 5, CY - 120, CX + 5, CY - 101), CX, CY, RING));
	}
}
