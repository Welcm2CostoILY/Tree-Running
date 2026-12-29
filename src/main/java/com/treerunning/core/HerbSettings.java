package com.treerunning.core;

import com.treerunning.data.AllotmentType;
import com.treerunning.data.CactusType;
import com.treerunning.data.Compost;
import com.treerunning.data.HerbLocation;
import com.treerunning.data.HerbType;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Everything the herb planner needs from the settings. */
public final class HerbSettings
{
	public final Map<HerbLocation, HerbType> herbs;
	/** Herb patches with nothing to plant: none of their listed herbs has a seed left. */
	public final Set<HerbLocation> outOfSeeds;
	public final Set<HerbLocation> enabled;
	public final Set<HerbLocation> allotments;
	public final AllotmentType allotmentCrop;
	public final boolean payForAllotments;
	public final Compost compost;
	public final int farmingLevel;
	/** Magic secateurs (+10%) and a farming cape (+5%), as fractions added together. */
	public final double itemBonus;
	/** 0, 0.05, 0.10 or 0.15 at Catherby from the Kandarin diary. */
	public final double kandarinBonus;
	public final boolean kourendHard;
	/** False for ironman accounts that don't buy seeds: seeds then cost nothing in profit. */
	public final boolean countSeeds;
	/** True to compost a patch before planting it; false (the default) to compost after planting. */
	public final boolean compostFirst;
	/** The order the patches are visited in. */
	public final java.util.List<HerbLocation> order;
	/** Where the cactus patch is switched on. */
	public final Set<HerbLocation> cactusPatches;
	public final CactusType cactusCrop;
	/** True to dig the cactus up and replant it each run; false to pick it and leave it in. */
	public final boolean replantCactus;
	public final boolean payForCactus;

	private HerbSettings(HerbSettings base, Set<HerbLocation> cactusPatches, CactusType cactusCrop, boolean replantCactus,
		boolean payForCactus)
	{
		this.herbs = base.herbs;
		this.outOfSeeds = base.outOfSeeds;
		this.enabled = base.enabled;
		this.allotments = base.allotments;
		this.allotmentCrop = base.allotmentCrop;
		this.payForAllotments = base.payForAllotments;
		this.compost = base.compost;
		this.farmingLevel = base.farmingLevel;
		this.itemBonus = base.itemBonus;
		this.kandarinBonus = base.kandarinBonus;
		this.kourendHard = base.kourendHard;
		this.countSeeds = base.countSeeds;
		this.compostFirst = base.compostFirst;
		this.order = base.order;
		this.cactusPatches = Collections.unmodifiableSet(cactusPatches.isEmpty()
			? EnumSet.noneOf(HerbLocation.class) : EnumSet.copyOf(cactusPatches));
		this.cactusCrop = cactusCrop;
		this.replantCactus = replantCactus;
		this.payForCactus = payForCactus;
	}

	private HerbSettings(HerbSettings base, Map<HerbLocation, HerbType> herbs, Set<HerbLocation> outOfSeeds)
	{
		this.herbs = Collections.unmodifiableMap(herbs);
		this.outOfSeeds = Collections.unmodifiableSet(outOfSeeds);
		this.enabled = base.enabled;
		this.allotments = base.allotments;
		this.allotmentCrop = base.allotmentCrop;
		this.payForAllotments = base.payForAllotments;
		this.compost = base.compost;
		this.farmingLevel = base.farmingLevel;
		this.itemBonus = base.itemBonus;
		this.kandarinBonus = base.kandarinBonus;
		this.kourendHard = base.kourendHard;
		this.countSeeds = base.countSeeds;
		this.compostFirst = base.compostFirst;
		this.order = base.order;
		this.cactusPatches = base.cactusPatches;
		this.cactusCrop = base.cactusCrop;
		this.replantCactus = base.replantCactus;
		this.payForCactus = base.payForCactus;
	}

	/** These settings with each herb patch's herb chosen, and the patches that have none. */
	HerbSettings withHerbs(Map<HerbLocation, HerbType> chosen, Set<HerbLocation> none)
	{
		return new HerbSettings(this, chosen, none);
	}

	/** These settings with the cactus patches at the given locations added to the run. */
	public HerbSettings withCactus(Set<HerbLocation> patches, CactusType crop, boolean replant, boolean pay)
	{
		return new HerbSettings(this, patches, crop, replant, pay);
	}

	public HerbSettings(Map<HerbLocation, HerbType> herbs, Set<HerbLocation> enabled, Set<HerbLocation> allotments,
		AllotmentType allotmentCrop, boolean payForAllotments, Compost compost, int farmingLevel, double itemBonus,
		double kandarinBonus, boolean kourendHard, boolean countSeeds)
	{
		this(herbs, enabled, allotments, allotmentCrop, payForAllotments, compost, farmingLevel, itemBonus, kandarinBonus,
			kourendHard, countSeeds, false);
	}

	public HerbSettings(Map<HerbLocation, HerbType> herbs, Set<HerbLocation> enabled, Set<HerbLocation> allotments,
		AllotmentType allotmentCrop, boolean payForAllotments, Compost compost, int farmingLevel, double itemBonus,
		double kandarinBonus, boolean kourendHard, boolean countSeeds, boolean compostFirst)
	{
		this(herbs, enabled, allotments, allotmentCrop, payForAllotments, compost, farmingLevel, itemBonus, kandarinBonus,
			kourendHard, countSeeds, compostFirst, HerbOrder.defaults().getLocations());
	}

	public HerbSettings(Map<HerbLocation, HerbType> herbs, Set<HerbLocation> enabled, Set<HerbLocation> allotments,
		AllotmentType allotmentCrop, boolean payForAllotments, Compost compost, int farmingLevel, double itemBonus,
		double kandarinBonus, boolean kourendHard, boolean countSeeds, boolean compostFirst, java.util.List<HerbLocation> order)
	{
		this.cactusPatches = Collections.emptySet();
		this.cactusCrop = CactusType.POTATO_CACTUS;
		this.replantCactus = false;
		this.payForCactus = false;
		this.order = Collections.unmodifiableList(new java.util.ArrayList<>(order));
		this.outOfSeeds = Collections.emptySet();
		this.compostFirst = compostFirst;
		this.herbs = Collections.unmodifiableMap(new EnumMap<>(herbs.isEmpty() ? new EnumMap<>(HerbLocation.class) : herbs));
		this.enabled = Collections.unmodifiableSet(enabled.isEmpty() ? EnumSet.noneOf(HerbLocation.class) : EnumSet.copyOf(enabled));
		this.allotments = Collections.unmodifiableSet(allotments.isEmpty() ? EnumSet.noneOf(HerbLocation.class) : EnumSet.copyOf(allotments));
		this.allotmentCrop = allotmentCrop;
		this.payForAllotments = payForAllotments;
		this.compost = compost;
		this.farmingLevel = farmingLevel;
		this.itemBonus = itemBonus;
		this.kandarinBonus = kandarinBonus;
		this.kourendHard = kourendHard;
		this.countSeeds = countSeeds;
	}

	/** The herb for a patch, or null if there are no seeds for it. */
	public HerbType herbAt(HerbLocation location)
	{
		if (outOfSeeds.contains(location))
		{
			return null;
		}
		HerbType h = herbs.get(location);
		return h != null ? h : HerbType.RANARR;
	}

	/** The location's extra yield, from diaries. */
	public double patchBonus(HerbLocation location)
	{
		switch (location.getBonus())
		{
			case KANDARIN:
				return kandarinBonus;
			case KOUREND_HARD:
				return kourendHard ? 0.05 : 0;
			default:
				return 0;
		}
	}
}
