package com.treerunning.data;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.gameval.ItemID;

/**
 * Every crop a Farming Guild contract can ask for, by the value of
 * {@code VarbitID.FARMGUILD_CONTRACT_TYPE} (as RuneLite's Time Tracking has them), with what you
 * plant, what you get from it and what the gardener wants. Payments are from the OSRS Wiki.
 */
public final class ContractCrop
{
	private static final Map<Integer, ContractCrop> BY_VARBIT = new HashMap<>();

	private final int varbit;
	private final String name;
	private final PatchKind kind;
	private final String seedName;
	private final int seedId;
	private final int seedsPerPatch;
	private final int harvestId;
	private final String paymentName;
	private final int paymentId;
	private final int paymentQuantity;

	private ContractCrop(int varbit, String name, PatchKind kind, String seedName, int seedId, int seedsPerPatch,
		int harvestId, String paymentName, int paymentId, int paymentQuantity)
	{
		this.varbit = varbit;
		this.name = name;
		this.kind = kind;
		this.seedName = seedName;
		this.seedId = seedId;
		this.seedsPerPatch = seedsPerPatch;
		this.harvestId = harvestId;
		this.paymentName = paymentName;
		this.paymentId = paymentId;
		this.paymentQuantity = paymentQuantity;
	}

	/** The crop for a contract varbit value, or null. */
	public static ContractCrop byVarbit(int value)
	{
		return BY_VARBIT.get(value);
	}

	/** Every crop a contract can ask for. */
	public static Iterable<ContractCrop> all()
	{
		return BY_VARBIT.values();
	}

	private static void add(ContractCrop crop)
	{
		BY_VARBIT.put(crop.varbit, crop);
	}

	/** A crop with one seed a patch and no protection payment. */
	private static void unprotected(int varbit, String name, PatchKind kind, String seedName, int seedId, int harvestId)
	{
		add(new ContractCrop(varbit, name, kind, seedName, seedId, 1, harvestId, null, -1, 0));
	}

	private static void one(int varbit, String name, PatchKind kind, String seedName, int seedId, int harvestId,
		String paymentName, int paymentId, int paymentQuantity)
	{
		add(new ContractCrop(varbit, name, kind, seedName, seedId, 1, harvestId, paymentName, paymentId, paymentQuantity));
	}

	static
	{
		one(1, "Redberry", PatchKind.BUSH, "Redberry seed", ItemID.REDBERRY_BUSH_SEED, ItemID.REDBERRIES,
			"Cabbages(10)", ItemID.SACK_CABBAGE_10, 4);
		one(2, "Cadavaberry", PatchKind.BUSH, "Cadavaberry seed", ItemID.CADAVABERRY_BUSH_SEED, ItemID.CADAVABERRIES,
			"Tomatoes(5)", ItemID.BASKET_TOMATO_5, 3);
		one(3, "Dwellberry", PatchKind.BUSH, "Dwellberry seed", ItemID.DWELLBERRY_BUSH_SEED, ItemID.DWELLBERRIES,
			"Strawberries(5)", ItemID.BASKET_STRAWBERRY_5, 3);
		one(4, "Jangerberry", PatchKind.BUSH, "Jangerberry seed", ItemID.JANGERBERRY_BUSH_SEED, ItemID.JANGERBERRIES,
			"Watermelon", ItemID.WATERMELON, 6);
		one(5, "Whiteberry", PatchKind.BUSH, "Whiteberry seed", ItemID.WHITEBERRY_BUSH_SEED, ItemID.WHITE_BERRIES,
			"Mushroom", ItemID.BITTERCAP_MUSHROOM, 8);
		unprotected(6, "Poison ivy", PatchKind.BUSH, "Poison ivy seed", ItemID.POISONIVY_BUSH_SEED, ItemID.POISONIVY_BERRIES);

		CropType[] trees = {CropType.OAK, CropType.WILLOW, CropType.MAPLE, CropType.YEW, CropType.MAGIC};
		for (int i = 0; i < trees.length; i++)
		{
			tree(7 + i, trees[i], PatchKind.TREE);
		}
		CropType[] fruit = {CropType.APPLE, CropType.BANANA, CropType.ORANGE, CropType.CURRY, CropType.PINEAPPLE,
			CropType.PAPAYA, CropType.PALM, CropType.DRAGONFRUIT};
		for (int i = 0; i < fruit.length; i++)
		{
			tree(12 + i, fruit[i], PatchKind.FRUIT_TREE);
		}

		HerbType[] herbs = {HerbType.GUAM, HerbType.MARRENTILL, HerbType.TARROMIN, HerbType.HARRALANDER, HerbType.RANARR,
			HerbType.TOADFLAX, HerbType.IRIT, HerbType.AVANTOE, HerbType.KWUARM, HerbType.SNAPDRAGON,
			HerbType.CADANTINE, HerbType.LANTADYME, HerbType.DWARF_WEED, HerbType.TORSTOL};
		String[] herbNames = {"Guam", "Marrentill", "Tarromin", "Harralander", "Ranarr", "Toadflax", "Irit", "Avantoe",
			"Kwuarm", "Snapdragon", "Cadantine", "Lantadyme", "Dwarf weed", "Torstol"};
		for (int i = 0; i < herbs.length; i++)
		{
			unprotected(20 + i, herbNames[i], PatchKind.HERB, herbNames[i] + " seed", herbs[i].getSeedId(), herbs[i].getHerbId());
		}

		unprotected(34, "Marigold", PatchKind.FLOWER, "Marigold seed", ItemID.MARIGOLD_SEED, ItemID.MARIGOLD);
		unprotected(35, "Rosemary", PatchKind.FLOWER, "Rosemary seed", ItemID.ROSEMARY_SEED, ItemID.ROSEMARY);
		unprotected(36, "Nasturtium", PatchKind.FLOWER, "Nasturtium seed", ItemID.NASTURTIUM_SEED, ItemID.NASTURTIUM);
		unprotected(37, "Woad", PatchKind.FLOWER, "Woad seed", ItemID.WOAD_SEED, ItemID.WOADLEAF);
		unprotected(38, "Limpwurt", PatchKind.FLOWER, "Limpwurt seed", ItemID.LIMPWURT_SEED, ItemID.LIMPWURT_ROOT);
		unprotected(39, "White lily", PatchKind.FLOWER, "White lily seed", ItemID.WHITE_LILY_SEED, ItemID.WHITELILLY);

		AllotmentType[] allotments = {AllotmentType.POTATO, AllotmentType.ONION, AllotmentType.CABBAGE,
			AllotmentType.TOMATO, AllotmentType.SWEETCORN, AllotmentType.STRAWBERRY, AllotmentType.WATERMELON,
			AllotmentType.SNAPE_GRASS};
		for (int i = 0; i < allotments.length; i++)
		{
			AllotmentType a = allotments[i];
			add(new ContractCrop(40 + i, a.getDisplayName(), PatchKind.ALLOTMENT, a.getDisplayName() + " seed",
				a.getSeedId(), AllotmentType.SEEDS_PER_PATCH, a.getProduceId(), a.getPaymentName(), a.getPaymentId(),
				a.getPaymentQuantity()));
		}

		cactus(48, CactusType.CACTUS);
		cactus(49, CactusType.POTATO_CACTUS);
		tree(50, CropType.REDWOOD, PatchKind.REDWOOD);
		tree(51, CropType.CELASTRUS, PatchKind.CELASTRUS);
	}

	/** A sapling is priced as the seed it grew from, as tree runs do. */
	private static void tree(int varbit, CropType crop, PatchKind kind)
	{
		CropType.Item harvest = crop.getHarvestItem();
		one(varbit, crop.getDisplayName(), kind, crop.getPlantedItem().getName(), crop.getSeed().getId(),
			harvest == null ? -1 : harvest.getId(), crop.getPayment().getName(), crop.getPayment().getId(),
			crop.getPaymentQuantity());
	}

	private static void cactus(int varbit, CactusType crop)
	{
		one(varbit, crop.getDisplayName(), PatchKind.CACTUS, crop.getDisplayName() + " seed", crop.getSeedId(),
			crop.getProduceId(), crop.getPaymentName(), crop.getPaymentId(), crop.getPaymentQuantity());
	}

	public int getVarbit()
	{
		return varbit;
	}

	/** The crop's name, as a patch reading has it ("Snape grass"). */
	public String getName()
	{
		return name;
	}

	/** The kind of Guild patch it grows in. */
	public PatchKind getKind()
	{
		return kind;
	}

	/** What you plant, for showing ("Snape grass seed", "Magic sapling"). */
	public String getSeedName()
	{
		return seedName;
	}

	/** The seed to price. */
	public int getSeedId()
	{
		return seedId;
	}

	public int getSeedsPerPatch()
	{
		return seedsPerPatch;
	}

	/** What a harvest puts in your inventory, or -1. */
	public int getHarvestId()
	{
		return harvestId;
	}

	/** Null when it can't be protected. */
	public String getPaymentName()
	{
		return paymentName;
	}

	public int getPaymentId()
	{
		return paymentId;
	}

	/** 0 when it can't be protected. */
	public int getPaymentQuantity()
	{
		return paymentQuantity;
	}

	/** Whether you have to check its health before the contract counts. */
	public boolean needsHealthCheck()
	{
		return kind != PatchKind.HERB && kind != PatchKind.ALLOTMENT && kind != PatchKind.FLOWER;
	}
}
