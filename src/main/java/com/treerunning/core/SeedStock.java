package com.treerunning.core;

import com.treerunning.data.AllotmentType;
import com.treerunning.data.HerbLocation;
import com.treerunning.data.HerbType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.function.ToLongFunction;

/** The herb and snape grass seeds you own, and roughly what planting them all would earn. */
public final class SeedStock
{
	private SeedStock()
	{
	}

	public static final class Row
	{
		private final String name;
		private final int count;
		private final Long profit;

		Row(String name, int count, Long profit)
		{
			this.name = name;
			this.count = count;
			this.profit = profit;
		}

		public String getName()
		{
			return name;
		}

		public int getCount()
		{
			return count;
		}

		/** Null when it can't be worked out: your level is too low, or there's no price. */
		public Long getProfit()
		{
			return profit;
		}
	}

	/**
	 * @param secateurs magic secateurs: the only yield boost that works on allotments
	 * @param have      how many of an item ID you own
	 * @param price     price of an item by ID
	 */
	public static List<Row> compute(HerbSettings settings, boolean secateurs, IntUnaryOperator have, ToLongFunction<Integer> price)
	{
		List<Row> rows = new ArrayList<>();
		for (HerbType herb : HerbType.values())
		{
			int count = have.applyAsInt(herb.getSeedId());
			if (count <= 0)
			{
				continue;
			}
			// Ardougne stands for an average patch, as in the Herbs tab's picker.
			Long profit = herb.getLevel() <= settings.farmingLevel && price.applyAsLong(herb.getHerbId()) > 0
				? count * HerbPlanner.estimate(herb, HerbLocation.ARDOUGNE, settings, price).getProfit() : null;
			rows.add(new Row(herb.getDisplayName(), count, profit));
		}

		AllotmentType snape = AllotmentType.SNAPE_GRASS;
		int count = have.applyAsInt(snape.getSeedId());
		if (count > 0)
		{
			int patches = count / AllotmentType.SEEDS_PER_PATCH;
			Long profit = patches > 0 && snape.getLevel() <= settings.farmingLevel && price.applyAsLong(snape.getProduceId()) > 0
				? Math.round(patches * HerbPlanner.snapeGrassProfit(settings, secateurs, price)) : null;
			rows.add(new Row(snape.getDisplayName(), count, profit));
		}
		return rows;
	}
}
