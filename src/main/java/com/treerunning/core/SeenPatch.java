package com.treerunning.core;

import com.treerunning.data.PatchCondition;

/** The last time a patch was seen in game, and what it looked like. Saved per account. */
public final class SeenPatch
{
	public PatchCondition condition = PatchCondition.UNKNOWN;
	public int stage;
	public int stages;
	public int minutesPerStage;
	public String crop;
	public long seenAt;

	public SeenPatch()
	{
	}

	public SeenPatch(PatchCondition condition, int stage, int stages, int minutesPerStage, String crop, long seenAt)
	{
		this.condition = condition;
		this.stage = stage;
		this.stages = stages;
		this.minutesPerStage = minutesPerStage;
		this.crop = crop;
		this.seenAt = seenAt;
	}

	/** When it'll be grown at the latest, if it was growing; 0 otherwise. */
	public long readyBy()
	{
		return readyBy(null);
	}

	/**
	 * When it'll be grown at the latest, if it was growing; 0 otherwise. With a clock that has
	 * learned when the growth ticks fall, this is much tighter than "a full stage per stage left".
	 */
	public long readyBy(TickClock clock)
	{
		if (condition != PatchCondition.GROWING || stages == 0)
		{
			return 0;
		}
		return readyRange(clock)[1];
	}

	/** The earliest and latest time it could be grown, epoch millis; zeros if it isn't growing. */
	public long[] readyRange(TickClock clock)
	{
		if (condition != PatchCondition.GROWING || stages == 0)
		{
			return new long[]{0, 0};
		}
		int ticksLeft = Math.max(0, stages - 1 - stage);
		if (clock == null)
		{
			long latest = seenAt + ticksLeft * (long) minutesPerStage * 60_000L;
			return new long[]{latest, latest};
		}
		return clock.readyRange(minutesPerStage, seenAt, ticksLeft);
	}

	/** What it most likely looks like now: a growing patch becomes grown once its time is up. */
	public PatchCondition predict(long now)
	{
		return predict(now, null);
	}

	public PatchCondition predict(long now, TickClock clock)
	{
		if (condition == PatchCondition.GROWING && now >= readyBy(clock))
		{
			return PatchCondition.GROWN;
		}
		return condition;
	}

	public boolean isWeeds()
	{
		return crop == null || "Weeds".equals(crop);
	}
}
