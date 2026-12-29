package com.treerunning.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.runelite.api.gameval.ItemID;
import org.junit.Test;

public class ContractCropTest
{
	@Test
	public void everyContractVarbitValueHasACrop()
	{
		for (int v = 1; v <= 51; v++)
		{
			assertNotNull("varbit " + v, ContractCrop.byVarbit(v));
		}
		assertNull(ContractCrop.byVarbit(0));
		assertNull(ContractCrop.byVarbit(52));
	}

	@Test
	public void cropNamesMatchWhatTheirPatchReads()
	{
		for (int v = 1; v <= 51; v++)
		{
			ContractCrop crop = ContractCrop.byVarbit(v);
			boolean found = false;
			for (int value = 0; value < 256; value++)
			{
				found |= crop.getName().equals(crop.getKind().read(value).getCrop());
			}
			assertTrue(crop.getName() + " isn't read by a " + crop.getKind() + " patch", found);
		}
	}

	@Test
	public void matchesTheOtherPlacesContractsAreRead()
	{
		for (int v = 1; v <= 51; v++)
		{
			ContractCrop crop = ContractCrop.byVarbit(v);
			if (FarmingContract.treeCrop(v) != null)
			{
				assertEquals(FarmingContract.treeCrop(v).getDisplayName(), crop.getName());
			}
			if (FarmingContract.herb(v) != null)
			{
				assertEquals(FarmingContract.herb(v).getSeedId(), crop.getSeedId());
			}
		}
	}

	@Test
	public void protectionPayments()
	{
		ContractCrop snape = ContractCrop.byVarbit(47);
		assertEquals(3, snape.getSeedsPerPatch());
		assertEquals(ItemID.JANGERBERRIES, snape.getPaymentId());
		assertEquals(5, snape.getPaymentQuantity());

		ContractCrop whiteberry = ContractCrop.byVarbit(5);
		assertEquals(ItemID.BITTERCAP_MUSHROOM, whiteberry.getPaymentId());
		assertEquals(8, whiteberry.getPaymentQuantity());

		ContractCrop magic = ContractCrop.byVarbit(11);
		assertEquals(ItemID.COCONUT, magic.getPaymentId());
		assertEquals(25, magic.getPaymentQuantity());

		// Flowers, herbs and poison ivy can't be protected.
		assertEquals(0, ContractCrop.byVarbit(38).getPaymentQuantity());
		assertEquals(0, ContractCrop.byVarbit(24).getPaymentQuantity());
		assertEquals(0, ContractCrop.byVarbit(6).getPaymentQuantity());
	}

	@Test
	public void guildGardenersMatchTheTreePatches()
	{
		assertEquals(PatchLocation.TREE_FARMING_GUILD.getGardener(), GuildPatch.TREE.getGardener());
		assertEquals(GuildPatch.BUSH, GuildPatch.paidTo(GuildPatch.BUSH.getGardener(), 3));
		assertEquals(GuildPatch.CACTUS, GuildPatch.paidTo(GuildPatch.BUSH.getGardener(), 0));
		assertEquals(GuildPatch.ALLOTMENT_SOUTH, GuildPatch.paidTo(GuildPatch.BUSH.getGardener(), 2));
		// A gardener with one patch doesn't ask which.
		assertEquals(GuildPatch.TREE, GuildPatch.paidTo(GuildPatch.TREE.getGardener(), -1));
		assertNull(GuildPatch.paidTo(1, 0));
	}

	@Test
	public void bushesNeedAHealthCheckAndFlowersDont()
	{
		boolean bushCheck = false;
		boolean flowerCheck = false;
		for (int value = 0; value < 256; value++)
		{
			bushCheck |= PatchKind.BUSH.read(value).getCondition() == PatchCondition.CHECK_HEALTH;
			flowerCheck |= PatchKind.FLOWER.read(value).getCondition() == PatchCondition.CHECK_HEALTH;
		}
		assertTrue(bushCheck);
		assertTrue(!flowerCheck);
		assertEquals(PatchCondition.CHECK_HEALTH, PatchKind.BUSH.read(254).getCondition());
		assertEquals("Whiteberry", PatchKind.BUSH.read(254).getCrop());
		assertEquals(PatchCondition.GROWN, PatchKind.FLOWER.read(32).getCondition());
	}
}
