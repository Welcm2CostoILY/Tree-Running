package com.treerunning.core;

import com.treerunning.data.CropType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntToLongFunction;
import java.util.function.IntUnaryOperator;

/**
 * Compares what the remaining runs need against what you have (bank, seed vault and
 * inventory), with the Grand Exchange price of each item.
 */
public final class SupplyCalculator
{
	private SupplyCalculator()
	{
	}

	public static final class SupplyLine
	{
		private final String name;
		private final boolean payment;
		private final int need;
		private final int have;
		private final long priceEach;
		private final int inVault;
		private final int seeds;
		private final int seedlings;

		SupplyLine(String name, boolean payment, int need, int have, long priceEach, int inVault, int seeds, int seedlings)
		{
			this.name = name;
			this.payment = payment;
			this.need = need;
			this.have = have;
			this.priceEach = priceEach;
			this.inVault = inVault;
			this.seeds = seeds;
			this.seedlings = seedlings;
		}

		/** For crops: the crop name. For payments: the item name. */
		public String getName()
		{
			return name;
		}

		public boolean isPayment()
		{
			return payment;
		}

		public int getNeed()
		{
			return need;
		}

		/** What you can use now: saplings (seeds for Hespori), or the payment item. */
		public int getHave()
		{
			return have;
		}

		/** How many of {@link #getHave} are in the seed vault. */
		public int getInVault()
		{
			return inVault;
		}

		/** Seeds not yet potted. */
		public int getSeeds()
		{
			return seeds;
		}

		/** Seedlings not yet grown into saplings. */
		public int getSeedlings()
		{
			return seedlings;
		}

		/** How many you'd still be short after potting every seed you own. */
		public int getShort()
		{
			return Math.max(0, need - have - seeds - seedlings);
		}

		/** GE price of one (the seed, for crops). 0 when it can't be traded or has no price. */
		public long getPriceEach()
		{
			return priceEach;
		}

		/** What it would cost to buy what you're short of. */
		public long getShortCost()
		{
			return getShort() * priceEach;
		}
	}

	/**
	 * @param plantings how many of each crop the remaining runs plant
	 * @param haveById  how many of an unnoted item ID you own (noted copies included)
	 * @param vaultById how many of those are in the seed vault
	 * @param priceById GE price of one of an item ID (0 if unknown)
	 */
	public static List<SupplyLine> compute(Map<CropType, Integer> plantings, IntUnaryOperator haveById,
		IntUnaryOperator vaultById, IntToLongFunction priceById)
	{
		List<SupplyLine> crops = new ArrayList<>();
		Map<Integer, String> paymentNames = new LinkedHashMap<>();
		Map<Integer, Integer> paymentNeed = new LinkedHashMap<>();

		for (Map.Entry<CropType, Integer> entry : plantings.entrySet())
		{
			CropType crop = entry.getKey();
			int count = entry.getValue();
			if (count <= 0)
			{
				continue;
			}

			// Only what you can plant now counts as "have"; seeds still need potting.
			int planted = crop.getPlantedItem().getId();
			int seeds = 0;
			int seedlings = 0;
			if (crop.getSapling() != null)
			{
				seeds = haveById.applyAsInt(crop.getSeed().getId());
				for (int id : crop.getStockItemIds())
				{
					if (id >= 0 && id != planted && id != crop.getSeed().getId())
					{
						seedlings += haveById.applyAsInt(id);
					}
				}
			}
			String label = crop.getSapling() != null ? crop.getDisplayName() : crop.getSeed().getName();
			crops.add(new SupplyLine(label, false, count, haveById.applyAsInt(planted),
				Math.max(0, priceById.applyAsLong(crop.getSeed().getId())), vaultById.applyAsInt(planted), seeds, seedlings));

			if (crop.getPayment() != null)
			{
				int id = crop.getPayment().getId();
				paymentNames.putIfAbsent(id, crop.getPayment().getName());
				paymentNeed.merge(id, count * crop.getPaymentQuantity(), Integer::sum);
			}
		}

		List<SupplyLine> lines = new ArrayList<>(crops);
		for (Map.Entry<Integer, Integer> entry : paymentNeed.entrySet())
		{
			int id = entry.getKey();
			lines.add(new SupplyLine(paymentNames.get(id), true, entry.getValue(), haveById.applyAsInt(id),
				Math.max(0, priceById.applyAsLong(id)), 0, 0, 0));
		}
		return lines;
	}

	/** Total cost of everything you're short of. */
	public static long shortCost(List<SupplyLine> lines)
	{
		long total = 0;
		for (SupplyLine line : lines)
		{
			total += line.getShortCost();
		}
		return total;
	}
}
