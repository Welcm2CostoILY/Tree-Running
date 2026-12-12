package com.treerunning.core;

import com.treerunning.data.HerbLocation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The order you visit your herb patches in. Anything the player hasn't moved keeps its built-in
 * place, so a patch added later always appears. Saved as one JSON setting.
 */
public final class HerbOrder
{
	private final List<HerbLocation> locations;

	private HerbOrder(List<HerbLocation> locations)
	{
		this.locations = Collections.unmodifiableList(locations);
	}

	/** The built-in order. */
	public static HerbOrder defaults()
	{
		return new HerbOrder(new ArrayList<>(java.util.Arrays.asList(HerbLocation.values())));
	}

	/** Builds an order from saved names. Unknown names are ignored and missing patches are added at the end, in built-in order. */
	public static HerbOrder fromNames(List<String> names)
	{
		List<HerbLocation> list = new ArrayList<>();
		if (names != null)
		{
			for (String name : names)
			{
				for (HerbLocation location : HerbLocation.values())
				{
					if (location.name().equals(name) && !list.contains(location))
					{
						list.add(location);
					}
				}
			}
		}
		for (HerbLocation location : HerbLocation.values())
		{
			if (!list.contains(location))
			{
				list.add(location);
			}
		}
		return new HerbOrder(list);
	}

	public List<HerbLocation> getLocations()
	{
		return locations;
	}

	public List<String> names()
	{
		List<String> names = new ArrayList<>();
		for (HerbLocation location : locations)
		{
			names.add(location.name());
		}
		return names;
	}

	/** Moves a patch up (negative) or down (positive) by that many places, stopping at the ends. */
	public HerbOrder move(HerbLocation location, int places)
	{
		List<HerbLocation> list = new ArrayList<>(locations);
		int from = list.indexOf(location);
		if (from < 0)
		{
			return this;
		}
		int to = Math.max(0, Math.min(list.size() - 1, from + places));
		list.remove(from);
		list.add(to, location);
		return new HerbOrder(list);
	}
}
