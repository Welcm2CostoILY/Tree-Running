package com.treerunning.core;

import com.treerunning.data.ContractCrop;
import com.treerunning.data.GuildPatch;
import com.treerunning.data.PatchCondition;
import com.treerunning.data.PatchKind;
import com.treerunning.data.PatchReading;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntToLongFunction;

/**
 * Your Farming Guild contracts: the one you have, the ones handed in whose seed pack you haven't
 * opened, and the finished ones. Each Guild patch remembers what was spent on what's growing in
 * it, and a contract takes over the patches growing its crop. Saved per account as JSON.
 */
public final class ContractBook
{
	public static final int HISTORY_KEPT = 50;

	/** Something that came out of a seed pack. */
	public static final class Loot
	{
		public String name;
		public int quantity;
		public long value;

		public Loot()
		{
		}

		public Loot(String name, int quantity, long value)
		{
			this.name = name;
			this.quantity = quantity;
			this.value = value;
		}
	}

	public static final class Contract
	{
		public int id;
		public int varbit;
		/** The game has said it's done: it's ready to hand in. */
		public boolean completed;
		/** You've checked or harvested its crop. */
		public boolean cropDone;
		public long seedCost;
		public long paymentCost;
		public long compostCost;
		public long harvestValue;
		public List<Loot> loot = new ArrayList<>();

		public ContractCrop crop()
		{
			return ContractCrop.byVarbit(varbit);
		}

		public long packValue()
		{
			long total = 0;
			for (Loot l : loot)
			{
				total += l.value;
			}
			return total;
		}

		public long profit()
		{
			return harvestValue + packValue() - seedCost - paymentCost - compostCost;
		}

		private Contract copy()
		{
			Contract c = new Contract();
			c.id = id;
			c.varbit = varbit;
			c.completed = completed;
			c.cropDone = cropDone;
			c.seedCost = seedCost;
			c.paymentCost = paymentCost;
			c.compostCost = compostCost;
			c.harvestValue = harvestValue;
			for (Loot l : loot)
			{
				c.loot.add(new Loot(l.name, l.quantity, l.value));
			}
			return c;
		}
	}

	/** One Guild patch: how it looked last, and what's been spent on what's in it. */
	public static final class Patch
	{
		public SeenPatch seen;
		/** The contract this planting belongs to, or 0. */
		public int contractId;
		public boolean paid;
		public long paymentCost;
		public long compostCost;
	}

	public enum Phase
	{
		NONE,
		/** You haven't been past the patch yet. */
		NOT_SEEN,
		NOT_PLANTED,
		/** The patch has something else in it. */
		BUSY,
		GROWING,
		DISEASED,
		DEAD,
		CHECK_HEALTH,
		/** Grown: harvest it. */
		READY,
		HAND_IN
	}

	/** A white lily in the flower patch protects the allotments once it's fully grown. */
	public enum Lily
	{
		NONE,
		GROWING,
		PROTECTING
	}

	/** What to show for the contract you have. */
	public static final class Status
	{
		public Phase phase = Phase.NONE;
		public ContractCrop crop;
		/** When it'll be grown, while growing. */
		public long readyAt;
		public boolean paid;
		/** For an allotment contract: whether your white lily covers it instead of a payment. */
		public Lily lily = Lily.NONE;
		/** When the lily will be grown, while it's growing. */
		public long lilyReadyAt;
		public String busyCrop;
		/** A handed-in contract's seed pack is waiting to be opened. */
		public boolean packWaiting;
	}

	public int nextId = 1;
	public Contract current;
	/** Handed in, seed pack not taken yet; oldest first. */
	public List<Contract> waiting = new ArrayList<>();
	/** Finished, oldest first. */
	public List<Contract> history = new ArrayList<>();
	/** Profit of contracts trimmed from the history. */
	public long olderTotal;
	/** By {@link GuildPatch} name. */
	public Map<String, Patch> patches = new HashMap<>();
	/** The game still says "done" for a contract that's already been claimed. */
	public boolean doneHandled;

	/** A copy for the side panel, which draws on another thread. Patches aren't copied. */
	public ContractBook copy()
	{
		ContractBook c = new ContractBook();
		c.nextId = nextId;
		c.olderTotal = olderTotal;
		c.current = current == null ? null : current.copy();
		for (Contract w : waiting)
		{
			c.waiting.add(w.copy());
		}
		for (Contract h : history)
		{
			c.history.add(h.copy());
		}
		return c;
	}

	/** Gson leaves missing fields null when loading older saves. */
	public void fillDefaults()
	{
		if (waiting == null)
		{
			waiting = new ArrayList<>();
		}
		if (history == null)
		{
			history = new ArrayList<>();
		}
		if (patches == null)
		{
			patches = new HashMap<>();
		}
	}

	public long total()
	{
		long total = olderTotal;
		for (Contract c : history)
		{
			total += c.profit();
		}
		return total;
	}

	/**
	 * The game's contract varbits.
	 *
	 * @param type which crop, 0 for none
	 * @param done the contract is finished and ready to hand in
	 * @return true if anything changed
	 */
	public boolean update(int type, boolean done, IntToLongFunction price)
	{
		ContractCrop crop = ContractCrop.byVarbit(type);
		if (done)
		{
			boolean changed = false;
			if (doneHandled)
			{
				return false;
			}
			if (current == null && crop != null)
			{
				start(crop, price);
				changed = true;
			}
			if (current != null && !current.completed)
			{
				current.completed = true;
				changed = true;
			}
			return changed;
		}
		boolean changed = doneHandled;
		doneHandled = false;
		if (current != null && (current.completed || (current.cropDone && type != current.varbit)))
		{
			waiting.add(current);
			current = null;
			changed = true;
		}
		if (crop != null && (current == null || current.varbit != type))
		{
			// Swapping for an easier contract frees the patches the old one had.
			if (current != null)
			{
				for (Patch p : patches.values())
				{
					if (p.contractId == current.id)
					{
						p.contractId = 0;
					}
				}
			}
			start(crop, price);
			changed = true;
		}
		return changed;
	}

	private void start(ContractCrop crop, IntToLongFunction price)
	{
		current = new Contract();
		current.id = nextId++;
		current.varbit = crop.getVarbit();
		for (GuildPatch p : GuildPatch.values())
		{
			attach(p, patches.get(p.name()), price);
		}
	}

	/** Gives the patch to the current contract if it's growing that crop and nothing else has claimed it. */
	private void attach(GuildPatch patch, Patch p, IntToLongFunction price)
	{
		if (current == null || current.completed || p == null || p.contractId != 0 || !holds(patch, p, current.crop()))
		{
			return;
		}
		ContractCrop crop = current.crop();
		p.contractId = current.id;
		current.seedCost += crop.getSeedsPerPatch() * price.applyAsLong(crop.getSeedId());
		current.paymentCost += p.paymentCost;
		current.compostCost += p.compostCost;
	}

	private static boolean holds(GuildPatch patch, Patch p, ContractCrop crop)
	{
		return patch.getKind() == crop.getKind() && p.seen != null && p.seen.condition != PatchCondition.EMPTY
			&& crop.getName().equals(p.seen.crop);
	}

	private Patch patch(GuildPatch patch)
	{
		return patches.computeIfAbsent(patch.name(), k -> new Patch());
	}

	/** A Guild patch as the game shows it now. */
	public boolean see(GuildPatch patch, PatchReading reading, long now, IntToLongFunction price)
	{
		if (reading.getCondition() == PatchCondition.UNKNOWN)
		{
			return false;
		}
		Patch p = patch(patch);
		SeenPatch old = p.seen;
		SeenPatch seen = new SeenPatch(reading.getCondition(), reading.getStage(), reading.getStages(),
			reading.getMinutesPerStage(), reading.getCrop(), now);
		boolean had = old != null && old.condition != PatchCondition.EMPTY && !old.isWeeds();
		// A dead or diseased herb may not be named: it's still what was planted.
		if (had && "Any herb".equals(seen.crop))
		{
			seen.crop = old.crop;
		}
		boolean empty = seen.condition == PatchCondition.EMPTY || seen.isWeeds();
		if (had && (empty || !old.crop.equals(seen.crop)))
		{
			// That planting is over.
			p = new Patch();
			patches.put(patch.name(), p);
		}
		else if (old != null && old.condition == PatchCondition.CHECK_HEALTH
			&& (seen.condition == PatchCondition.GROWN || seen.condition == PatchCondition.STUMP))
		{
			markCropDone(p.contractId);
		}
		p.seen = seen;
		attach(patch, p, price);
		return old == null || old.condition != seen.condition || old.stage != seen.stage || !seen.crop.equals(old.crop);
	}

	private void markCropDone(int contractId)
	{
		if (current != null && current.id == contractId)
		{
			current.cropDone = true;
		}
	}

	public void composted(GuildPatch patch, long cost)
	{
		Patch p = patch(patch);
		p.compostCost += cost;
		Contract c = byId(p.contractId);
		if (c != null)
		{
			c.compostCost += cost;
		}
	}

	/** You paid the gardener to protect a patch. Counted once per planting. */
	public boolean paid(GuildPatch patch, IntToLongFunction price)
	{
		Patch p = patch(patch);
		if (p.paid)
		{
			return false;
		}
		ContractCrop crop = null;
		for (ContractCrop c : ContractCrop.all())
		{
			if (holds(patch, p, c))
			{
				crop = c;
			}
		}
		// Paid before the patch was read: it's the crop you're growing for the contract.
		if (crop == null && current != null && current.crop().getKind() == patch.getKind())
		{
			crop = current.crop();
		}
		if (crop == null)
		{
			return false;
		}
		p.paid = true;
		p.paymentCost = crop.getPaymentQuantity() * price.applyAsLong(crop.getPaymentId());
		Contract c = byId(p.contractId);
		if (c != null)
		{
			c.paymentCost += p.paymentCost;
		}
		return true;
	}

	/** Items that landed in your inventory at the Guild: counted if a grown contract patch gives them. */
	public boolean harvested(int itemId, int quantity, IntToLongFunction price)
	{
		for (GuildPatch patch : GuildPatch.values())
		{
			Patch p = patches.get(patch.name());
			Contract c = p == null ? null : byId(p.contractId);
			if (c == null || p.seen.condition != PatchCondition.GROWN || c.crop().getHarvestId() != itemId)
			{
				continue;
			}
			c.harvestValue += quantity * price.applyAsLong(itemId);
			if (!c.crop().needsHealthCheck())
			{
				c.cropDone = true;
			}
			return true;
		}
		return false;
	}

	private Contract byId(int id)
	{
		if (id == 0)
		{
			return null;
		}
		if (current != null && current.id == id)
		{
			return current;
		}
		for (List<Contract> list : java.util.Arrays.asList(waiting, history))
		{
			for (Contract c : list)
			{
				if (c.id == id)
				{
					return c;
				}
			}
		}
		return null;
	}

	/** Items taken from a seed pack, added to the oldest contract waiting for one. */
	public boolean claim(List<Loot> taken)
	{
		if (waiting.isEmpty())
		{
			if (current == null || !current.completed)
			{
				return false;
			}
			waiting.add(current);
			current = null;
			doneHandled = true;
		}
		List<Loot> loot = waiting.get(0).loot;
		for (Loot add : taken)
		{
			Loot same = null;
			for (Loot l : loot)
			{
				if (l.name.equals(add.name))
				{
					same = l;
				}
			}
			if (same == null)
			{
				loot.add(new Loot(add.name, add.quantity, add.value));
			}
			else
			{
				same.quantity += add.quantity;
				same.value += add.value;
			}
		}
		return true;
	}

	/** The seed pack is used up: that contract is finished. */
	public void finishClaim()
	{
		if (waiting.isEmpty())
		{
			return;
		}
		history.add(waiting.remove(0));
		while (history.size() > HISTORY_KEPT)
		{
			olderTotal += history.remove(0).profit();
		}
	}

	/** Where the contract you have stands. */
	public Status status(long now, TickClock clock)
	{
		Status s = new Status();
		s.packWaiting = !waiting.isEmpty();
		if (current == null)
		{
			return s;
		}
		s.crop = current.crop();
		if (s.crop.getKind() == PatchKind.ALLOTMENT)
		{
			lily(s, now, clock);
		}
		if (current.completed)
		{
			s.phase = Phase.HAND_IN;
			return s;
		}
		boolean unseen = false;
		boolean free = false;
		Phase best = null;
		for (GuildPatch patch : GuildPatch.values())
		{
			if (patch.getKind() != s.crop.getKind())
			{
				continue;
			}
			Patch p = patches.get(patch.name());
			if (p == null || p.seen == null)
			{
				unseen = true;
				s.paid |= p != null && p.paid;
				continue;
			}
			if (p.seen.condition == PatchCondition.EMPTY || p.seen.isWeeds())
			{
				free = true;
				s.paid |= p.paid;
				continue;
			}
			if (p.contractId != current.id)
			{
				s.busyCrop = p.seen.crop;
				continue;
			}
			s.paid |= p.paid;
			long readyAt = p.seen.condition == PatchCondition.GROWING ? p.seen.readyBy(clock) : 0;
			Phase phase = phaseOf(p.seen, s.crop, now, readyAt);
			if (best == null || rank(phase) < rank(best) || (phase == best && readyAt < s.readyAt))
			{
				best = phase;
				s.readyAt = phase == Phase.GROWING ? readyAt : 0;
			}
		}
		if (best != null)
		{
			s.phase = best;
		}
		else
		{
			s.phase = free ? Phase.NOT_PLANTED : unseen ? Phase.NOT_SEEN : Phase.BUSY;
		}
		return s;
	}

	private void lily(Status s, long now, TickClock clock)
	{
		Patch p = patches.get(GuildPatch.FLOWER.name());
		if (p == null || p.seen == null || !"White lily".equals(p.seen.crop))
		{
			return;
		}
		if (p.seen.condition == PatchCondition.GROWN)
		{
			s.lily = Lily.PROTECTING;
		}
		else if (p.seen.condition == PatchCondition.GROWING)
		{
			long readyAt = p.seen.readyBy(clock);
			s.lily = now < readyAt ? Lily.GROWING : Lily.PROTECTING;
			s.lilyReadyAt = s.lily == Lily.GROWING ? readyAt : 0;
		}
	}

	private static Phase phaseOf(SeenPatch seen, ContractCrop crop, long now, long readyAt)
	{
		switch (seen.condition)
		{
			case DISEASED:
				return Phase.DISEASED;
			case DEAD:
				return Phase.DEAD;
			case CHECK_HEALTH:
				return Phase.CHECK_HEALTH;
			case GROWING:
				if (now < readyAt)
				{
					return Phase.GROWING;
				}
				return crop.needsHealthCheck() ? Phase.CHECK_HEALTH : Phase.READY;
			default:
				return Phase.READY;
		}
	}

	/** Which of two patches to talk about: the one you can act on first. */
	private static int rank(Phase p)
	{
		switch (p)
		{
			case CHECK_HEALTH:
			case READY:
				return 0;
			case DISEASED:
				return 1;
			case GROWING:
				return 2;
			default:
				return 3;
		}
	}
}
