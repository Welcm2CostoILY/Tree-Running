package com.treerunning.core;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;

/** Adds up the items in a bank, seed vault or inventory. */
public final class ItemTally
{
	private ItemTally()
	{
	}

	/**
	 * @param ids           item IDs as the container holds them
	 * @param quantities    the quantity of each
	 * @param isPlaceholder an empty slot kept for an item: the game reports it with a quantity
	 * @param canonical     turns a noted item into the normal one
	 * @param wanted        which canonical IDs to count
	 */
	public static Map<Integer, Integer> count(int[] ids, int[] quantities, IntPredicate isPlaceholder,
		IntUnaryOperator canonical, IntPredicate wanted)
	{
		Map<Integer, Integer> counts = new HashMap<>();
		for (int i = 0; i < ids.length; i++)
		{
			if (ids[i] <= 0 || quantities[i] <= 0 || isPlaceholder.test(ids[i]))
			{
				continue;
			}
			int id = canonical.applyAsInt(ids[i]);
			if (wanted.test(id))
			{
				counts.merge(id, quantities[i], Integer::sum);
			}
		}
		return counts;
	}
}
