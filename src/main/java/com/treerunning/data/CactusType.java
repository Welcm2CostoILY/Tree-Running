package com.treerunning.data;

import net.runelite.api.gameval.ItemID;

/**
 * What grows in a cactus patch: one seed a patch. A grown cactus grows its spines or potato cacti
 * back after you pick them, so it doesn't have to be replanted. Levels, XP and gardener payments
 * come from the OSRS Wiki.
 */
public enum CactusType
{
	POTATO_CACTUS("Potato cactus", "potato cacti", 64, 68, 5, ItemID.POTATO_CACTUS_SEED, ItemID.CACTUS_POTATO,
		"Snape grass", ItemID.SNAPE_GRASS, 8),
	CACTUS("Cactus", "cactus spines", 55, 25, 20, ItemID.CACTUS_SEED, ItemID.CACTUS_SPINE,
		"Cadava berries", ItemID.CADAVABERRIES, 6);

	private final String displayName;
	private final String produceName;
	private final int level;
	private final double harvestXp;
	private final int regrowMinutes;
	private final int seedId;
	private final int produceId;
	private final String paymentName;
	private final int paymentId;
	private final int paymentQuantity;

	CactusType(String displayName, String produceName, int level, double harvestXp, int regrowMinutes, int seedId,
		int produceId, String paymentName, int paymentId, int paymentQuantity)
	{
		this.displayName = displayName;
		this.produceName = produceName;
		this.level = level;
		this.harvestXp = harvestXp;
		this.regrowMinutes = regrowMinutes;
		this.seedId = seedId;
		this.produceId = produceId;
		this.paymentName = paymentName;
		this.paymentId = paymentId;
		this.paymentQuantity = paymentQuantity;
	}

	public String getDisplayName()
	{
		return displayName;
	}

	/** What you pick from it: "potato cacti" or "cactus spines". */
	public String getProduceName()
	{
		return produceName;
	}

	public int getLevel()
	{
		return level;
	}

	public double getHarvestXp()
	{
		return harvestXp;
	}

	/** How long an emptied cactus takes to grow something back. */
	public int getRegrowMinutes()
	{
		return regrowMinutes;
	}

	public int getSeedId()
	{
		return seedId;
	}

	public int getProduceId()
	{
		return produceId;
	}

	public String getPaymentName()
	{
		return paymentName;
	}

	public int getPaymentId()
	{
		return paymentId;
	}

	public int getPaymentQuantity()
	{
		return paymentQuantity;
	}

	public static CactusType byCropName(String name)
	{
		for (CactusType c : values())
		{
			if (c.displayName.equalsIgnoreCase(name))
			{
				return c;
			}
		}
		return null;
	}

	@Override
	public String toString()
	{
		return displayName;
	}
}
