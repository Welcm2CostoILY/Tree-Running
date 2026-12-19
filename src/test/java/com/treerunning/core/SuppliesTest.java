package com.treerunning.core;

import com.treerunning.data.AllotmentType;
import com.treerunning.data.Compost;
import com.treerunning.data.HerbLocation;
import com.treerunning.data.HerbType;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SuppliesTest
{
	private static HerbSettings settings(int level)
	{
		return new HerbSettings(new EnumMap<>(HerbLocation.class), EnumSet.noneOf(HerbLocation.class),
			EnumSet.noneOf(HerbLocation.class), AllotmentType.SNAPE_GRASS, false, Compost.ULTRACOMPOST, level, 0.15, 0, false,
			true);
	}

	@Test
	public void anEmptyPlaceholderIsNotAnItem()
	{
		// 100 is the sapling, 900 its placeholder (quantity 1, as the seed vault reports it), 101 noted.
		Map<Integer, Integer> counts = ItemTally.count(new int[]{100, 900, 101, -1, 100}, new int[]{4, 1, 2, 0, 0},
			id -> id == 900, id -> id == 101 || id == 900 ? 100 : id, id -> id == 100);
		assertEquals(Integer.valueOf(6), counts.get(100));
		assertTrue(ItemTally.count(new int[]{900}, new int[]{1}, id -> true, id -> 100, id -> true).isEmpty());
	}

	@Test
	public void snapeGrassYieldMatchesTheWiki()
	{
		// The Wiki's calculator at 99 with ultracompost: 25.6 bare, 37.46 with magic secateurs.
		assertEquals(25.6, HerbPlanner.snapeGrassYield(settings(99), false), 0.01);
		assertEquals(37.46, HerbPlanner.snapeGrassYield(settings(99), true), 0.01);
	}

	@Test
	public void listsOwnedSeedsWithProfit()
	{
		AllotmentType snape = AllotmentType.SNAPE_GRASS;
		List<SeedStock.Row> rows = SeedStock.compute(settings(89), true,
			id -> id == HerbType.RANARR.getSeedId() ? 10 : id == snape.getSeedId() ? 7 : 0, id -> 1000L);
		assertEquals(2, rows.size());
		assertEquals("Ranarr", rows.get(0).getName());
		long each = HerbPlanner.estimate(HerbType.RANARR, HerbLocation.ARDOUGNE, settings(89), id -> 1000L).getProfit();
		assertEquals(Long.valueOf(10 * each), rows.get(0).getProfit());
		// Seven seeds fill two patches.
		assertEquals(7, rows.get(1).getCount());
		assertEquals(Long.valueOf(Math.round(2 * HerbPlanner.snapeGrassProfit(settings(89), true, id -> 1000L))),
			rows.get(1).getProfit());
	}

	@Test
	public void noProfitForSeedsYouCannotPlantYet()
	{
		List<SeedStock.Row> rows = SeedStock.compute(settings(60), true,
			id -> id == HerbType.TORSTOL.getSeedId() ? 3 : id == AllotmentType.SNAPE_GRASS.getSeedId() ? 2 : 0, id -> 1000L);
		assertNull(rows.get(0).getProfit());
		assertNull(rows.get(1).getProfit());
	}
}
