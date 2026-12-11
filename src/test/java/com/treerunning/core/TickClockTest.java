package com.treerunning.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class TickClockTest
{
	private static final long MIN = 60_000L;
	private static final int RATE = 640;
	private static final int TRUE_OFFSET = 600;

	/** The minute the stage after one seen at {@code minute} starts, with ticks at TRUE_OFFSET + k * RATE. */
	private static long nextTick(long minute)
	{
		return TRUE_OFFSET + RATE * (Math.floorDiv(minute - TRUE_OFFSET, RATE) + 1);
	}

	@Test
	public void withNothingKnownItGivesTheFullRange()
	{
		TickClock clock = new TickClock(new HashMap<>());
		// Hespori planted at stage 0 with 3 ticks to go: between 2 and 3 full stages.
		long[] range = clock.readyRange(RATE, 5000 * MIN, 3);
		assertEquals((5000 + 2L * RATE) * MIN, range[0], MIN);
		assertEquals((5000 + 3L * RATE) * MIN, range[1]);
	}

	@Test
	public void sightingsNarrowItAndStillContainTheRealTime()
	{
		Map<Integer, String> store = new HashMap<>();
		TickClock clock = new TickClock(store);
		long planted = 5037;
		long first = nextTick(planted);
		long trueReady = first + 2L * RATE;

		long before = clock.readyRange(RATE, planted * MIN, 3)[1] - clock.readyRange(RATE, planted * MIN, 3)[0];

		// Seen again at stage 1 a while after the first tick, then at stage 2 after the second.
		assertTrue(clock.observe(RATE, planted * MIN, 0, (first + 60) * MIN, 1, 3));
		clock.observe(RATE, (first + 60) * MIN, 1, (first + RATE + 90) * MIN, 2, 3);
		// And not yet at stage 1 a few minutes after planting if no tick fell in between.
		clock.observe(RATE, planted * MIN, 0, (first - 20) * MIN, 0, 3);

		long[] range = clock.readyRange(RATE, planted * MIN, 3);
		assertTrue("earliest " + range[0] + " is after the real " + trueReady, range[0] <= trueReady * MIN);
		assertTrue("latest " + range[1] + " is before the real " + trueReady, range[1] >= trueReady * MIN);
		assertTrue("width " + (range[1] - range[0]) / MIN + " min, left " + clock.uncertaintyMinutes(RATE) + " " + store.get(RATE), range[1] - range[0] < before / 4);
	}

	@Test
	public void aCropSeenFullyGrownOnlyNeedsEnoughTicks()
	{
		TickClock clock = new TickClock(new HashMap<>());
		long planted = 5037;
		long trueReady = nextTick(planted) + 2L * RATE;
		// Found grown just after it was ready.
		clock.observe(RATE, planted * MIN, 0, (trueReady + 5) * MIN, -1, 3);
		long[] range = clock.readyRange(RATE, planted * MIN, 3);
		assertTrue(range[0] <= trueReady * MIN && range[1] >= trueReady * MIN);
	}

	@Test
	public void anImpossibleSightingIsIgnored()
	{
		Map<Integer, String> store = new HashMap<>();
		TickClock clock = new TickClock(store);
		long planted = 5037;
		long first = nextTick(planted);
		clock.observe(RATE, planted * MIN, 0, (first + 60) * MIN, 1, 3);
		String known = store.get(RATE);
		// Two stages in less than a day can't happen: it must not wipe what we know.
		assertFalse(clock.observe(RATE, planted * MIN, 0, (planted + 30) * MIN, 2, 3));
		assertEquals(known, store.get(RATE));
		assertTrue(clock.uncertaintyMinutes(RATE) > 0);
	}

	@Test
	public void survivesBeingSavedAndLoaded()
	{
		Map<Integer, String> store = new HashMap<>();
		new TickClock(store).observe(RATE, 5000 * MIN, 0, (nextTick(5000) + 60) * MIN, 1, 3);
		int left = new TickClock(store).uncertaintyMinutes(RATE);
		assertTrue(left > 0 && left < RATE);
	}
}
