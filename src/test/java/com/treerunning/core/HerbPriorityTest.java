package com.treerunning.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.treerunning.data.Compost;
import com.treerunning.data.AllotmentType;
import com.treerunning.data.HerbLocation;
import com.treerunning.data.HerbType;
import com.treerunning.data.PatchCondition;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

public class HerbPriorityTest
{
	private static final long NOW = 1_000_000_000L;

	private static final HerbPriority LISTS = HerbPriority.of(
		Arrays.asList(HerbType.SNAPDRAGON, HerbType.RANARR, HerbType.TORSTOL),
		Arrays.asList(HerbType.TOADFLAX, HerbType.RANARR),
		Collections.emptySet());

	private static HerbSettings settings(HerbLocation... on)
	{
		Set<HerbLocation> enabled = EnumSet.noneOf(HerbLocation.class);
		Collections.addAll(enabled, on);
		return new HerbSettings(new EnumMap<>(HerbLocation.class), enabled, Collections.emptySet(), AllotmentType.SNAPE_GRASS,
			false, Compost.BOTTOMLESS, 99, 0, 0, false, true);
	}

	private static Map<HerbType, Integer> seeds(Object... pairs)
	{
		Map<HerbType, Integer> map = new HashMap<>();
		for (int i = 0; i < pairs.length; i += 2)
		{
			map.put((HerbType) pairs[i], (Integer) pairs[i + 1]);
		}
		return map;
	}

	private static HerbSettings plan(HerbSettings settings, HerbPriority lists, Map<HerbLocation, HerbType> fixed,
		Map<HerbType, Integer> seeds, Map<String, SeenPatch> seen, Set<String> done)
	{
		return HerbPlanner.planSeeds(settings, lists, fixed, h -> seeds.getOrDefault(h, 0), seen, done, NOW);
	}

	private static HerbSettings plan(HerbSettings settings, Map<HerbType, Integer> seeds)
	{
		return plan(settings, LISTS, Collections.emptyMap(), seeds, new HashMap<>(), new HashSet<>());
	}

	@Test
	public void movesToTheNextHerbWhenSeedsRunOut()
	{
		HerbSettings s = plan(settings(HerbLocation.HOSIDIUS, HerbLocation.HARMONY_ISLAND, HerbLocation.TROLL_STRONGHOLD,
			HerbLocation.WEISS, HerbLocation.ARDOUGNE),
			seeds(HerbType.SNAPDRAGON, 2, HerbType.RANARR, 1, HerbType.TORSTOL, 1, HerbType.TOADFLAX, 5));
		// Disease-free patches, in run order.
		assertEquals(HerbType.SNAPDRAGON, s.herbAt(HerbLocation.HOSIDIUS));
		assertEquals(HerbType.SNAPDRAGON, s.herbAt(HerbLocation.HARMONY_ISLAND));
		assertEquals(HerbType.RANARR, s.herbAt(HerbLocation.TROLL_STRONGHOLD));
		assertEquals(HerbType.TORSTOL, s.herbAt(HerbLocation.WEISS));
		assertEquals(HerbType.TOADFLAX, s.herbAt(HerbLocation.ARDOUGNE));
	}

	@Test
	public void diseaseFreePatchesGetSharedSeedsFirst()
	{
		// Ardougne comes before Weiss on the run, but Weiss gets the only ranarr.
		HerbSettings s = plan(settings(HerbLocation.ARDOUGNE, HerbLocation.WEISS), seeds(HerbType.RANARR, 1));
		assertEquals(HerbType.RANARR, s.herbAt(HerbLocation.WEISS));
		assertNull(s.herbAt(HerbLocation.ARDOUGNE));
	}

	@Test
	public void aPatchCanBeMovedToTheOtherList()
	{
		HerbPriority moved = LISTS.withSwapped(HerbLocation.HOSIDIUS);
		assertFalse(moved.usesDiseaseFreeList(HerbLocation.HOSIDIUS));
		assertTrue(moved.withSwapped(HerbLocation.HOSIDIUS).usesDiseaseFreeList(HerbLocation.HOSIDIUS));
		HerbSettings s = plan(settings(HerbLocation.HOSIDIUS), moved, Collections.emptyMap(),
			seeds(HerbType.SNAPDRAGON, 5, HerbType.TOADFLAX, 5), new HashMap<>(), new HashSet<>());
		assertEquals(HerbType.TOADFLAX, s.herbAt(HerbLocation.HOSIDIUS));
	}

	@Test
	public void herbsAboveYourLevelAreSkipped()
	{
		HerbSettings base = new HerbSettings(new EnumMap<>(HerbLocation.class), EnumSet.of(HerbLocation.WEISS),
			Collections.emptySet(), AllotmentType.SNAPE_GRASS, false, Compost.BOTTOMLESS, 40, 0, 0, false, true);
		HerbSettings s = plan(base, seeds(HerbType.SNAPDRAGON, 5, HerbType.RANARR, 5));
		assertEquals(HerbType.RANARR, s.herbAt(HerbLocation.WEISS));
	}

	@Test
	public void aContractHerbTakesItsSeedFirst()
	{
		HerbSettings s = plan(settings(HerbLocation.FARMING_GUILD, HerbLocation.ARDOUGNE), LISTS,
			Collections.singletonMap(HerbLocation.FARMING_GUILD, HerbType.TOADFLAX),
			seeds(HerbType.TOADFLAX, 1, HerbType.RANARR, 1), new HashMap<>(), new HashSet<>());
		assertEquals(HerbType.TOADFLAX, s.herbAt(HerbLocation.FARMING_GUILD));
		assertEquals(HerbType.RANARR, s.herbAt(HerbLocation.ARDOUGNE));
	}

	@Test
	public void plantedPatchesDontUseASeedAgain()
	{
		Map<String, SeenPatch> seen = new HashMap<>();
		seen.put(HerbTask.keyFor(HerbLocation.WEISS, -1),
			new SeenPatch(PatchCondition.GROWING, 0, 5, 20, "Snapdragon", NOW - 60_000L));
		HerbSettings s = plan(settings(HerbLocation.HOSIDIUS, HerbLocation.WEISS), LISTS, Collections.emptyMap(),
			seeds(HerbType.SNAPDRAGON, 1), seen, new HashSet<>());
		// Weiss shows what's in the ground; the last seed goes to Hosidius.
		assertEquals(HerbType.SNAPDRAGON, s.herbAt(HerbLocation.WEISS));
		assertEquals(HerbType.SNAPDRAGON, s.herbAt(HerbLocation.HOSIDIUS));
	}

	@Test
	public void aPatchWithNoSeedsSaysSoAndNeedsNothing()
	{
		HerbSettings s = plan(settings(HerbLocation.ARDOUGNE), seeds());
		List<HerbTask> tasks = HerbPlanner.buildTasks(s, new HashMap<>(), NOW);
		HerbTask task = tasks.get(0);
		assertTrue(task.isHerb());
		assertNull(task.getHerb());
		assertEquals("no seeds", task.getPlantName());
		assertTrue(task.hasStep(HerbTask.PLANT));
		assertFalse(task.hasStep(HerbTask.COMPOST));
		assertTrue(HerbPlanner.needs(tasks, new HashSet<>(), s, id -> 0).isEmpty());
		assertEquals(0, HerbPlanner.xpPerRun(s), 0.001);
	}

	@Test
	public void listsStartFromTheOldPerPatchChoices()
	{
		HerbPriority lists = HerbPriority.fromChoices(l -> l == HerbLocation.ARDOUGNE ? HerbType.TOADFLAX
			: l.isDiseaseFree() ? HerbType.SNAPDRAGON : HerbType.RANARR);
		assertEquals(Collections.singletonList(HerbType.SNAPDRAGON), lists.list(true));
		assertEquals(Arrays.asList(HerbType.RANARR, HerbType.TOADFLAX), lists.list(false));
	}

	@Test
	public void savesAndLoads()
	{
		HerbPriority moved = LISTS.withSwapped(HerbLocation.ARDOUGNE);
		HerbPriority back = HerbPriority.fromSaved(moved.toSaved());
		assertEquals(moved.list(true), back.list(true));
		assertEquals(moved.list(false), back.list(false));
		assertTrue(back.usesDiseaseFreeList(HerbLocation.ARDOUGNE));
		assertNull(HerbPriority.fromSaved(null));
		Map<String, List<String>> odd = new HashMap<>();
		odd.put("diseaseFree", Arrays.asList("RANARR", "NOT_A_HERB", "RANARR"));
		assertEquals(Collections.singletonList(HerbType.RANARR), HerbPriority.fromSaved(odd).list(true));
		assertTrue(HerbPriority.fromSaved(odd).list(false).isEmpty());
	}
}
