package com.treerunning.data;

/**
 * What the Farming Guild's contract varbit means. The values are the ones RuneLite's Time Tracking
 * plugin uses for {@code VarbitID.FARMGUILD_CONTRACT_TYPE}.
 */
public final class FarmingContract
{
	private static final CropType[] TREES = {
		CropType.OAK, CropType.WILLOW, CropType.MAPLE, CropType.YEW, CropType.MAGIC,
		CropType.APPLE, CropType.BANANA, CropType.ORANGE, CropType.CURRY,
		CropType.PINEAPPLE, CropType.PAPAYA, CropType.PALM, CropType.DRAGONFRUIT};
	private static final int FIRST_TREE = 7;
	private static final int REDWOOD = 50;
	private static final int CELASTRUS = 51;

	private static final HerbType[] HERBS = {
		HerbType.GUAM, HerbType.MARRENTILL, HerbType.TARROMIN, HerbType.HARRALANDER, HerbType.RANARR,
		HerbType.TOADFLAX, HerbType.IRIT, HerbType.AVANTOE, HerbType.KWUARM, HerbType.SNAPDRAGON,
		HerbType.CADANTINE, HerbType.LANTADYME, HerbType.DWARF_WEED, HerbType.TORSTOL};
	private static final int FIRST_HERB = 20;

	private FarmingContract()
	{
	}

	/** The tree, fruit tree, redwood or celastrus a contract asks for, or null (no contract, or another kind of crop). */
	public static CropType treeCrop(int varbitValue)
	{
		if (varbitValue >= FIRST_TREE && varbitValue < FIRST_TREE + TREES.length)
		{
			return TREES[varbitValue - FIRST_TREE];
		}
		if (varbitValue == REDWOOD)
		{
			return CropType.REDWOOD;
		}
		return varbitValue == CELASTRUS ? CropType.CELASTRUS : null;
	}

	/** The herb a contract asks for, or null. */
	public static HerbType herb(int varbitValue)
	{
		if (varbitValue >= FIRST_HERB && varbitValue < FIRST_HERB + HERBS.length)
		{
			return HERBS[varbitValue - FIRST_HERB];
		}
		return null;
	}
}
