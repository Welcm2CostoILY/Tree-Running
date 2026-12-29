package com.treerunning.core;

import com.treerunning.data.HerbLocation;
import com.treerunning.data.HerbType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Which herbs to plant, best first: one list for disease-free patches and one for the rest.
 * A patch normally uses the list that matches it, and can be moved to the other one. Saved as
 * one JSON setting.
 */
public final class HerbPriority
{
	private static final String DISEASE_FREE = "diseaseFree";
	private static final String PRONE = "prone";
	private static final String SWAPPED = "swapped";

	private final List<HerbType> diseaseFree;
	private final List<HerbType> prone;
	private final Set<HerbLocation> swapped;

	private HerbPriority(List<HerbType> diseaseFree, List<HerbType> prone, Set<HerbLocation> swapped)
	{
		this.diseaseFree = distinct(diseaseFree);
		this.prone = distinct(prone);
		Set<HerbLocation> copy = EnumSet.noneOf(HerbLocation.class);
		copy.addAll(swapped);
		this.swapped = Collections.unmodifiableSet(copy);
	}

	private static List<HerbType> distinct(List<HerbType> herbs)
	{
		List<HerbType> list = new ArrayList<>();
		for (HerbType herb : herbs)
		{
			if (!list.contains(herb))
			{
				list.add(herb);
			}
		}
		return Collections.unmodifiableList(list);
	}

	public static HerbPriority of(List<HerbType> diseaseFree, List<HerbType> prone, Set<HerbLocation> swapped)
	{
		return new HerbPriority(diseaseFree, prone, swapped);
	}

	/** Lists made from the one-herb-per-patch choices of earlier versions. */
	public static HerbPriority fromChoices(Function<HerbLocation, HerbType> choice)
	{
		List<HerbType> diseaseFree = new ArrayList<>();
		List<HerbType> prone = new ArrayList<>();
		for (HerbLocation location : HerbLocation.values())
		{
			if (location.hasHerbPatch())
			{
				(location.isDiseaseFree() ? diseaseFree : prone).add(choice.apply(location));
			}
		}
		return new HerbPriority(diseaseFree, prone, Collections.emptySet());
	}

	/** @return the saved lists, or null if none have been saved. Unknown names are ignored. */
	public static HerbPriority fromSaved(Map<String, List<String>> saved)
	{
		if (saved == null || saved.isEmpty())
		{
			return null;
		}
		Set<HerbLocation> swapped = EnumSet.noneOf(HerbLocation.class);
		for (String name : saved.getOrDefault(SWAPPED, Collections.emptyList()))
		{
			for (HerbLocation location : HerbLocation.values())
			{
				if (location.name().equals(name))
				{
					swapped.add(location);
				}
			}
		}
		return new HerbPriority(herbs(saved.get(DISEASE_FREE)), herbs(saved.get(PRONE)), swapped);
	}

	private static List<HerbType> herbs(List<String> names)
	{
		List<HerbType> list = new ArrayList<>();
		if (names != null)
		{
			for (String name : names)
			{
				for (HerbType herb : HerbType.values())
				{
					if (herb.name().equals(name))
					{
						list.add(herb);
					}
				}
			}
		}
		return list;
	}

	public Map<String, List<String>> toSaved()
	{
		Map<String, List<String>> saved = new LinkedHashMap<>();
		saved.put(DISEASE_FREE, names(diseaseFree));
		saved.put(PRONE, names(prone));
		saved.put(SWAPPED, names(swapped));
		return saved;
	}

	private static List<String> names(Iterable<? extends Enum<?>> values)
	{
		List<String> names = new ArrayList<>();
		for (Enum<?> value : values)
		{
			names.add(value.name());
		}
		return names;
	}

	public boolean usesDiseaseFreeList(HerbLocation location)
	{
		return location.isDiseaseFree() != swapped.contains(location);
	}

	/** The disease-free list, or the one for the other patches; best first. */
	public List<HerbType> list(boolean forDiseaseFree)
	{
		return forDiseaseFree ? diseaseFree : prone;
	}

	public List<HerbType> listFor(HerbLocation location)
	{
		return list(usesDiseaseFreeList(location));
	}

	public HerbPriority withList(boolean forDiseaseFree, List<HerbType> herbs)
	{
		return new HerbPriority(forDiseaseFree ? herbs : diseaseFree, forDiseaseFree ? prone : herbs, swapped);
	}

	/** The same lists with this patch moved to the other one. */
	public HerbPriority withSwapped(HerbLocation location)
	{
		Set<HerbLocation> moved = EnumSet.noneOf(HerbLocation.class);
		moved.addAll(swapped);
		if (!moved.remove(location))
		{
			moved.add(location);
		}
		return new HerbPriority(diseaseFree, prone, moved);
	}
}
