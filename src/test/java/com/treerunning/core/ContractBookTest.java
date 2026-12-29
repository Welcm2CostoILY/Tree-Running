package com.treerunning.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.treerunning.data.ContractCrop;
import com.treerunning.data.GuildPatch;
import com.treerunning.data.PatchCondition;
import com.treerunning.data.PatchKind;
import com.treerunning.data.PatchReading;
import java.util.Collections;
import java.util.function.IntToLongFunction;
import org.junit.Test;

public class ContractBookTest
{
	private static final int SNAPE = 47;
	private static final int WHITEBERRY = 5;
	private static final int LIMPWURT = 38;
	private static final long HOUR = 3_600_000L;

	private final ContractBook book = new ContractBook();
	/** Snape grass seed 1000, snape grass 500, jangerberries 100, everything else 10. */
	private final IntToLongFunction price = id -> id == ContractCrop.byVarbit(SNAPE).getSeedId() ? 1000
		: id == ContractCrop.byVarbit(SNAPE).getHarvestId() ? 500
		: id == ContractCrop.byVarbit(SNAPE).getPaymentId() ? 100 : 10;

	private static PatchReading reading(PatchKind kind, String crop, PatchCondition condition)
	{
		for (int value = 0; value < 256; value++)
		{
			PatchReading r = kind.read(value);
			if (r.getCondition() == condition && (crop == null || r.getCrop().equals(crop)))
			{
				return r;
			}
		}
		throw new AssertionError("no " + condition + " " + crop);
	}

	private static PatchReading empty(PatchKind kind)
	{
		return reading(kind, null, PatchCondition.EMPTY);
	}

	private static PatchReading snape(PatchCondition c)
	{
		return reading(PatchKind.ALLOTMENT, "Snape grass", c);
	}

	private void plantSnape(long now)
	{
		book.see(GuildPatch.ALLOTMENT_NORTH, empty(PatchKind.ALLOTMENT), now, price);
		book.see(GuildPatch.ALLOTMENT_NORTH, snape(PatchCondition.GROWING), now, price);
	}

	private ContractBook.Status status(long now)
	{
		return book.status(now, null);
	}

	@Test
	public void noContractToStart()
	{
		book.update(0, false, price);
		assertEquals(ContractBook.Phase.NONE, status(0).phase);
	}

	@Test
	public void aContractShowsWhatsLeftToDo()
	{
		book.update(SNAPE, false, price);
		assertEquals("Snape grass", status(0).crop.getName());
		assertEquals(ContractBook.Phase.NOT_SEEN, status(0).phase);

		book.see(GuildPatch.ALLOTMENT_NORTH, empty(PatchKind.ALLOTMENT), 0, price);
		book.see(GuildPatch.ALLOTMENT_SOUTH, empty(PatchKind.ALLOTMENT), 0, price);
		assertEquals(ContractBook.Phase.NOT_PLANTED, status(0).phase);

		book.see(GuildPatch.ALLOTMENT_NORTH, snape(PatchCondition.GROWING), 0, price);
		assertEquals(ContractBook.Phase.GROWING, status(0).phase);
		assertTrue(status(0).readyAt > 0);
		assertEquals(ContractBook.Phase.READY, status(status(0).readyAt).phase);
	}

	@Test
	public void aPatchFullOfSomethingElseIsSaidToBeBusy()
	{
		book.update(LIMPWURT, false, price);
		book.see(GuildPatch.FLOWER, reading(PatchKind.FLOWER, "Marigold", PatchCondition.GROWING), 0, price);
		assertEquals(ContractBook.Phase.BUSY, status(0).phase);
		assertEquals("Marigold", status(0).busyCrop);
	}

	@Test
	public void seedsPaymentAndCompostAreCostsInAnyOrder()
	{
		book.composted(GuildPatch.ALLOTMENT_NORTH, 800);
		plantSnape(0);
		book.paid(GuildPatch.ALLOTMENT_NORTH, price);
		// The contract is given after the patch was planted.
		book.update(SNAPE, false, price);
		assertEquals(3000, book.current.seedCost);
		assertEquals(500, book.current.paymentCost);
		assertEquals(800, book.current.compostCost);
		assertTrue(status(0).paid);
	}

	@Test
	public void costsAddedAfterPlantingCountOnce()
	{
		book.update(SNAPE, false, price);
		plantSnape(0);
		book.paid(GuildPatch.ALLOTMENT_NORTH, price);
		book.paid(GuildPatch.ALLOTMENT_NORTH, price);
		book.composted(GuildPatch.ALLOTMENT_NORTH, 800);
		book.see(GuildPatch.ALLOTMENT_NORTH, snape(PatchCondition.GROWING), HOUR, price);
		assertEquals(3000, book.current.seedCost);
		assertEquals(500, book.current.paymentCost);
		assertEquals(800, book.current.compostCost);
	}

	@Test
	public void harvestCountsOnlyFromAGrownContractPatch()
	{
		int item = ContractCrop.byVarbit(SNAPE).getHarvestId();
		book.update(SNAPE, false, price);
		plantSnape(0);
		assertFalse(book.harvested(item, 2, price));
		book.see(GuildPatch.ALLOTMENT_NORTH, snape(PatchCondition.GROWN), HOUR, price);
		assertTrue(book.harvested(item, 2, price));
		assertEquals(1000, book.current.harvestValue);
		assertFalse(book.harvested(12345, 1, price));
	}

	@Test
	public void handingInWaitsForTheSeedPackThenFiguresProfit()
	{
		int item = ContractCrop.byVarbit(SNAPE).getHarvestId();
		book.update(SNAPE, false, price);
		plantSnape(0);
		book.see(GuildPatch.ALLOTMENT_NORTH, snape(PatchCondition.GROWN), HOUR, price);
		book.harvested(item, 20, price);
		book.update(SNAPE, true, price);
		assertEquals(ContractBook.Phase.HAND_IN, status(HOUR).phase);
		assertFalse(status(HOUR).packWaiting);

		// Jane takes it back and gives a new one straight away.
		book.update(WHITEBERRY, false, price);
		assertEquals("Whiteberry", status(2 * HOUR).crop.getName());
		assertTrue(status(2 * HOUR).packWaiting);
		assertTrue(book.history.isEmpty());

		assertTrue(book.claim(Collections.singletonList(new ContractBook.Loot("Ranarr seed", 2, 74_000))));
		book.finishClaim();
		assertFalse(status(3 * HOUR).packWaiting);
		ContractBook.Contract done = book.history.get(0);
		assertEquals(10_000 + 74_000 - 3000, done.profit());
		assertEquals(done.profit(), book.total());
	}

	@Test
	public void harvestAfterClaimingStillCounts()
	{
		int item = ContractCrop.byVarbit(SNAPE).getHarvestId();
		book.update(SNAPE, false, price);
		plantSnape(0);
		book.see(GuildPatch.ALLOTMENT_NORTH, snape(PatchCondition.GROWN), HOUR, price);
		book.update(SNAPE, true, price);
		book.update(0, false, price);
		book.claim(Collections.singletonList(new ContractBook.Loot("Yew seed", 1, 28_000)));
		book.finishClaim();
		book.harvested(item, 4, price);
		assertEquals(2000, book.history.get(0).harvestValue);
	}

	@Test
	public void takingOnePackInSeveralGoesAddsUp()
	{
		book.update(SNAPE, false, price);
		book.update(SNAPE, true, price);
		book.update(0, false, price);
		book.claim(Collections.singletonList(new ContractBook.Loot("Yew seed", 1, 28_000)));
		book.claim(Collections.singletonList(new ContractBook.Loot("Yew seed", 1, 28_000)));
		book.finishClaim();
		assertEquals(1, book.history.get(0).loot.size());
		assertEquals(2, book.history.get(0).loot.get(0).quantity);
		assertEquals(56_000, book.history.get(0).packValue());
	}

	@Test
	public void aPackClaimedWhileTheGameStillSaysDoneIsOnlyCountedOnce()
	{
		book.update(SNAPE, false, price);
		book.update(SNAPE, true, price);
		assertTrue(book.claim(Collections.singletonList(new ContractBook.Loot("Yew seed", 1, 28_000))));
		book.finishClaim();
		book.update(SNAPE, true, price);
		assertNull(book.current);
		assertEquals(1, book.history.size());
	}

	@Test
	public void swappingForAnEasierContractDropsTheOldOne()
	{
		book.update(SNAPE, false, price);
		plantSnape(0);
		book.update(LIMPWURT, false, price);
		assertEquals("Limpwurt", book.current.crop().getName());
		assertTrue(book.waiting.isEmpty());
		assertEquals(0, book.current.seedCost);
	}

	@Test
	public void aCheckedBushCountsAsDoneEvenIfTheFlagWasMissed()
	{
		book.update(WHITEBERRY, false, price);
		book.see(GuildPatch.BUSH, reading(PatchKind.BUSH, "Whiteberry", PatchCondition.CHECK_HEALTH), 0, price);
		assertEquals(ContractBook.Phase.CHECK_HEALTH, status(0).phase);
		book.see(GuildPatch.BUSH, reading(PatchKind.BUSH, "Whiteberry", PatchCondition.GROWN), 0, price);
		book.update(SNAPE, false, price);
		assertEquals(1, book.waiting.size());
		assertNotNull(book.current);
	}

	@Test
	public void theSameCropAgainIsChargedForItsOwnPlanting()
	{
		book.update(SNAPE, false, price);
		plantSnape(0);
		book.update(SNAPE, true, price);
		book.update(SNAPE, false, price);
		assertEquals(0, book.current.seedCost);
		book.see(GuildPatch.ALLOTMENT_NORTH, empty(PatchKind.ALLOTMENT), HOUR, price);
		book.see(GuildPatch.ALLOTMENT_NORTH, snape(PatchCondition.GROWING), HOUR, price);
		assertEquals(3000, book.current.seedCost);
	}

	@Test
	public void aDeadHerbIsStillTheOneYouPlanted()
	{
		book.update(24, false, price);
		book.see(GuildPatch.HERB, empty(PatchKind.HERB), 0, price);
		book.see(GuildPatch.HERB, reading(PatchKind.HERB, "Ranarr", PatchCondition.GROWING), 0, price);
		long seeds = book.current.seedCost;
		// The game doesn't say which herb some dead ones were.
		book.see(GuildPatch.HERB, reading(PatchKind.HERB, "Any herb", PatchCondition.DEAD), HOUR, price);
		assertEquals(ContractBook.Phase.DEAD, status(HOUR).phase);
		assertEquals(seeds, book.current.seedCost);
	}

	@Test
	public void aGrownWhiteLilyProtectsAllotments()
	{
		book.update(SNAPE, false, price);
		assertEquals(ContractBook.Lily.NONE, status(0).lily);
		book.see(GuildPatch.FLOWER, reading(PatchKind.FLOWER, "White lily", PatchCondition.GROWING), 0, price);
		assertEquals(ContractBook.Lily.GROWING, status(0).lily);
		assertTrue(status(0).lilyReadyAt > 0);
		// Grown once its time is up, seen or not.
		assertEquals(ContractBook.Lily.PROTECTING, status(status(0).lilyReadyAt).lily);
		book.see(GuildPatch.FLOWER, reading(PatchKind.FLOWER, "White lily", PatchCondition.GROWN), HOUR, price);
		assertEquals(ContractBook.Lily.PROTECTING, status(HOUR).lily);
		book.see(GuildPatch.FLOWER, reading(PatchKind.FLOWER, "White lily", PatchCondition.DEAD), HOUR, price);
		assertEquals(ContractBook.Lily.NONE, status(HOUR).lily);
	}

	@Test
	public void aWhiteLilyOnlyMattersForAllotments()
	{
		book.see(GuildPatch.FLOWER, reading(PatchKind.FLOWER, "White lily", PatchCondition.GROWN), 0, price);
		book.update(WHITEBERRY, false, price);
		assertEquals(ContractBook.Lily.NONE, status(0).lily);
		book.update(SNAPE, false, price);
		assertEquals(ContractBook.Lily.PROTECTING, status(0).lily);
	}

	@Test
	public void oldHistoryIsTrimmedButStillInTheTotal()
	{
		for (int i = 0; i < ContractBook.HISTORY_KEPT + 3; i++)
		{
			book.update(SNAPE, false, price);
			book.update(SNAPE, true, price);
			book.update(0, false, price);
			book.claim(Collections.singletonList(new ContractBook.Loot("Yew seed", 1, 100)));
			book.finishClaim();
		}
		assertEquals(ContractBook.HISTORY_KEPT, book.history.size());
		assertEquals((ContractBook.HISTORY_KEPT + 3) * 100L, book.total());
	}
}
