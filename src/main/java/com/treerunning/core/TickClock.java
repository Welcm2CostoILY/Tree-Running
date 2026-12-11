package com.treerunning.core;

import java.util.Map;

/**
 * Crops don't grow a fixed time after planting: every crop with the same growth tick (640 minutes
 * for hardwood, redwood and Hespori) advances together at fixed moments of the day. That's why
 * Hespori is grown 22 to 32 hours after planting, depending on where in the cycle you planted it.
 *
 * Tick moments are minutes {@code O + k * rate} on the clock. We don't know {@code O}, so this keeps
 * the set of offsets that agree with everything you've seen (a patch at one stage, then later at
 * another) and narrows it with each new sighting. Until it's narrowed, ready times fall back to the
 * widest range, so it's never worse than a flat "planted + growth time".
 *
 * The set for each rate is stored as text ("555-639,0-26") in a map the caller saves.
 */
public final class TickClock
{
	private static final double MINUTE = 60_000.0;
	/** The game rounds a tick to a game tick and a patch's varbit can arrive a moment late. */
	private static final double FUZZ_MINUTES = 1.5;
	/** A run of offsets this short next to a much bigger one is timing noise. */
	private static final int SLIVER = 4;

	private final Map<Integer, String> store;

	public TickClock(Map<Integer, String> store)
	{
		this.store = store;
	}

	/**
	 * Narrows the offsets from two sightings of one patch growing the same crop.
	 *
	 * @param rate     minutes per growth stage of the crop
	 * @param from     when the earlier sighting was, epoch millis
	 * @param fromStage the stage then (0 is just planted)
	 * @param to       when the later one was
	 * @param toStage  the stage then, or -1 if it had reached its last stage (grown, or check health)
	 * @param lastStage the crop's last stage index (stages - 1)
	 * @return true if the sighting narrowed the set
	 */
	public boolean observe(int rate, long from, int fromStage, long to, int toStage, int lastStage)
	{
		if (rate < 2 || to <= from || fromStage < 0)
		{
			return false;
		}
		boolean[] ok = load(rate);
		boolean[] next = new boolean[rate];
		int kept = 0;
		double fromMin = from / MINUTE;
		double toMin = to / MINUTE;
		for (int o = 0; o < rate; o++)
		{
			if (!ok[o])
			{
				continue;
			}
			// Fewest and most ticks that could have fallen between the sightings, allowing for timing error.
			int lo = floor((toMin - FUZZ_MINUTES - o) / rate) - floor((fromMin + FUZZ_MINUTES - o) / rate);
			int hi = floor((toMin + FUZZ_MINUTES - o) / rate) - floor((fromMin - FUZZ_MINUTES - o) / rate);
			boolean fits;
			if (toStage >= 0)
			{
				int k = toStage - fromStage;
				fits = k >= 0 && k >= lo && k <= hi;
			}
			else
			{
				fits = hi >= lastStage - fromStage;
			}
			if (fits)
			{
				next[o] = true;
				kept++;
			}
		}
		if (kept == 0)
		{
			// Something sped the crop up or the sighting was wrong; don't throw away what we know.
			return false;
		}
		if (kept == count(ok))
		{
			return false;
		}
		save(rate, next);
		return true;
	}

	/**
	 * When a crop seen at some stage will be at its last stage: the earliest and the latest time
	 * that fits what's known, epoch millis.
	 *
	 * @param ticksLeft how many growth ticks are still to come
	 */
	public long[] readyRange(int rate, long seenAt, int ticksLeft)
	{
		if (ticksLeft <= 0)
		{
			return new long[]{seenAt, seenAt};
		}
		if (rate < 2)
		{
			long t = seenAt + (long) ticksLeft * rate * 60_000L;
			return new long[]{t, t};
		}
		boolean[] ok = load(rate);
		double seenMin = seenAt / MINUTE;
		double earliest = Double.MAX_VALUE;
		double latest = -Double.MAX_VALUE;
		for (int o = 0; o < rate; o++)
		{
			if (!ok[o])
			{
				continue;
			}
			double first = o + rate * (double) (floor((seenMin - o) / rate) + 1);
			double ready = first + (double) (ticksLeft - 1) * rate;
			earliest = Math.min(earliest, ready);
			latest = Math.max(latest, ready);
		}
		return new long[]{Math.round(earliest * MINUTE), Math.round(latest * MINUTE)};
	}

	/** How many minutes wide the remaining uncertainty is for a rate (the rate itself if nothing is known). */
	public int uncertaintyMinutes(int rate)
	{
		return rate < 2 ? 0 : count(load(rate));
	}

	private static int floor(double v)
	{
		return (int) Math.floor(v);
	}

	private static int count(boolean[] b)
	{
		int n = 0;
		for (boolean v : b)
		{
			if (v)
			{
				n++;
			}
		}
		return n;
	}

	private boolean[] load(int rate)
	{
		boolean[] ok = new boolean[rate];
		String text = store.get(rate);
		if (text == null || text.isEmpty())
		{
			java.util.Arrays.fill(ok, true);
			return ok;
		}
		try
		{
			for (String part : text.split(","))
			{
				String[] range = part.split("-");
				int lo = Integer.parseInt(range[0].trim());
				int hi = range.length > 1 ? Integer.parseInt(range[1].trim()) : lo;
				for (int i = Math.max(0, lo); i <= hi && i < rate; i++)
				{
					ok[i] = true;
				}
			}
		}
		catch (NumberFormatException e)
		{
			java.util.Arrays.fill(ok, true);
		}
		if (count(ok) == 0)
		{
			java.util.Arrays.fill(ok, true);
		}
		return ok;
	}

	/**
	 * A tick that fell within a minute of a sighting can fit the data either way, which leaves a
	 * sliver of offsets next to the real window. Drop slivers once a clearly bigger window exists.
	 */
	private static void dropSlivers(boolean[] ok)
	{
		int n = ok.length;
		int start = -1;
		for (int i = 0; i < n; i++)
		{
			if (!ok[i])
			{
				start = (i + 1) % n;
				break;
			}
		}
		if (start < 0)
		{
			return;
		}
		java.util.List<int[]> runs = new java.util.ArrayList<>(); // {first, length}, circular
		int i = 0;
		while (i < n)
		{
			int at = (start + i) % n;
			if (!ok[at])
			{
				i++;
				continue;
			}
			int len = 0;
			while (i + len < n && ok[(start + i + len) % n])
			{
				len++;
			}
			runs.add(new int[]{at, len});
			i += len;
		}
		int biggest = 0;
		for (int[] run : runs)
		{
			biggest = Math.max(biggest, run[1]);
		}
		if (runs.size() < 2 || biggest < SLIVER * 3)
		{
			return;
		}
		for (int[] run : runs)
		{
			if (run[1] <= SLIVER)
			{
				for (int k = 0; k < run[1]; k++)
				{
					ok[(run[0] + k) % n] = false;
				}
			}
		}
	}

	private void save(int rate, boolean[] ok)
	{
		dropSlivers(ok);
		StringBuilder sb = new StringBuilder();
		int i = 0;
		while (i < rate)
		{
			if (!ok[i])
			{
				i++;
				continue;
			}
			int start = i;
			while (i + 1 < rate && ok[i + 1])
			{
				i++;
			}
			if (sb.length() > 0)
			{
				sb.append(',');
			}
			sb.append(start == i ? String.valueOf(start) : start + "-" + i);
			i++;
		}
		store.put(rate, sb.toString());
	}
}
