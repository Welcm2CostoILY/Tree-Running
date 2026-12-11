package com.treerunning.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class FarmingContractTest
{
	@Test
	public void mapsTheVarbitValuesRuneLiteUses()
	{
		assertEquals(CropType.OAK, FarmingContract.treeCrop(7));
		assertEquals(CropType.MAGIC, FarmingContract.treeCrop(11));
		assertEquals(CropType.APPLE, FarmingContract.treeCrop(12));
		assertEquals(CropType.DRAGONFRUIT, FarmingContract.treeCrop(19));
		assertEquals(CropType.REDWOOD, FarmingContract.treeCrop(50));
		assertEquals(CropType.CELASTRUS, FarmingContract.treeCrop(51));
		assertEquals(HerbType.GUAM, FarmingContract.herb(20));
		assertEquals(HerbType.RANARR, FarmingContract.herb(24));
		assertEquals(HerbType.TORSTOL, FarmingContract.herb(33));
	}

	@Test
	public void otherContractsAndNoContractGiveNothing()
	{
		assertNull(FarmingContract.treeCrop(0));
		assertNull(FarmingContract.treeCrop(24));
		assertNull(FarmingContract.treeCrop(40));
		assertNull(FarmingContract.herb(0));
		assertNull(FarmingContract.herb(11));
		assertNull(FarmingContract.herb(34));
	}
}
