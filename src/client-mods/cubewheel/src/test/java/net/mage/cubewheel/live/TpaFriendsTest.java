package net.mage.cubewheel.live;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.mage.cubewheel.config.DefaultConfig;
import net.mage.cubewheel.config.WheelNode;
import org.junit.jupiter.api.Test;

class TpaFriendsTest {
	private static List<WheelNode> wheelWith(WheelNode... friends) {
		List<WheelNode> w = DefaultConfig.skyblockWheel();
		WheelNode tpa = w.stream().filter(n -> "tpa".equals(n.dynamic)).findFirst().orElseThrow();
		tpa.arc = new ArrayList<>(List.of(friends));
		return w;
	}

	@Test void friendsAreTheTpaArcsTargets() {
		Set<String> f = TpaFriends.of(wheelWith(WheelNode.leaf("Veta", null, "/tpa VetaPhoenix79"),
				WheelNode.leaf("Here", null, "/tpahere Someone"), WheelNode.leaf("Odd", null, "/tpa")));
		assertEquals(Set.of("vetaphoenix79"), f);
		assertTrue(TpaFriends.of(DefaultConfig.wheel()).isEmpty());
		assertTrue(TpaFriends.of(null).isEmpty());
	}

	@Test void onlyAFriendsPendingRequestCounts() {
		Set<String> f = TpaFriends.of(wheelWith(WheelNode.leaf("Veta", null, "tpa VetaPhoenix79")));
		assertTrue(TpaFriends.isFriend("vetaPHOENIX79", f));
		assertFalse(TpaFriends.isFriend("Stranger", f));
		assertFalse(TpaFriends.isFriend(null, f));
	}

	@Test void theNoticeNamesTheKeyOrHowToBindIt() {
		assertEquals("VetaPhoenix79 wants to teleport · press [K]", TpaFriends.notice("VetaPhoenix79", "K"));
		assertEquals("VetaPhoenix79 wants to teleport · bind Accept teleport request", TpaFriends.notice("VetaPhoenix79", null));
	}

	@Test void aRequestFromTheSliceIsAFriendsWhenNamed() {
		TpaSlice tpa = new TpaSlice();
		assertTrue(tpa.onChat("VetaPhoenix79 has requested to teleport to you.", 1_000));
		assertEquals(1_000, tpa.requestedAt());
		Set<String> f = TpaFriends.of(wheelWith(WheelNode.leaf("Veta", null, "/tpa VetaPhoenix79")));
		assertTrue(TpaFriends.isFriend(tpa.pending(2_000), f));
		assertFalse(TpaFriends.isFriend(tpa.pending(1_000 + TpaSlice.DEFAULT_TIMEOUT_MS + 1), f)); // timed out
	}
}
