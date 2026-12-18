package com.treerunning.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.treerunning.data.AllotmentType;
import com.treerunning.data.CactusType;
import com.treerunning.data.Compost;
import com.treerunning.data.HerbLocation;
import com.treerunning.data.HerbType;
import com.treerunning.data.PatchCondition;
import com.treerunning.data.PatchKind;
import com.treerunning.data.PatchReading;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class CactusPlannerTest
{
	private static final long NOW = 1_700_000_000_000L;
	private final Map<String, SeenPatch> seen = new HashMap<>();

	private static HerbSettings settings(CactusType crop, boolean replant, boolean pay)
	{
		return new HerbSettings(new EnumMap<HerbLocation, HerbType>(HerbLocation.class), EnumSet.noneOf(HerbLocation.class),
			EnumSet.noneOf(HerbLocation.class), AllotmentType.SNAPE_GRASS, false, Compost.ULTRACOMPOST, 99, 0, 0, false, true)
			.withCactus(EnumSet.of(HerbLocation.AL_KHARID), crop, replant, pay);
	}

	private void see(PatchCondition condition, int stage, long at)
	{
		seen.put("cactus:AL_KHARID", new SeenPatch(condition, stage, 8, 10, "Potato cactus", at));
	}

	private List<String> steps(HerbSettings settings)
	{
		List<String> labels = new ArrayList<>();
		for (HerbTask.Step s : HerbPlanner.buildTasks(settings, seen, NOW).get(0).getSteps())
		{
			labels.add(s.getLabel());
		}
		return labels;
	}

	@Test
	public void offUntilSwitchedOn()
	{
		HerbSettings none = new HerbSettings(new EnumMap<HerbLocation, HerbType>(HerbLocation.class), EnumSet.allOf(HerbLocation.class),
			EnumSet.noneOf(HerbLocation.class), AllotmentType.SNAPE_GRASS, false, Compost.ULTRACOMPOST, 99, 0, 0, false, true);
		for (HerbTask task : HerbPlanner.buildTasks(none, seen, NOW))
		{
			assertFalse(task.isCactus());
			assertTrue(task.getLocation().hasHerbPatch());
		}
	}

	@Test
	public void cactusPatchDoesNotNeedTheHerbPatchOn()
	{
		List<HerbTask> tasks = HerbPlanner.buildTasks(settings(CactusType.POTATO_CACTUS, false, false), seen, NOW);
		assertEquals(1, tasks.size());
		assertTrue(tasks.get(0).isCactus());
		assertEquals("cactus:AL_KHARID", tasks.get(0).getKey());
	}

	@Test
	public void grownAndLeftInIsJustPicking()
	{
		see(PatchCondition.GROWN, 3, NOW - 1000);
		assertEquals(Collections.singletonList("Pick the potato cacti"), steps(settings(CactusType.POTATO_CACTUS, false, false)));
	}

	@Test
	public void replantingDigsPlantsCompostsAndPays()
	{
		see(PatchCondition.GROWN, 3, NOW - 1000);
		assertEquals(java.util.Arrays.asList("Pick the potato cacti", "Dig it up", "Plant potato cactus", "Compost", "Pay 8 Snape grass"),
			steps(settings(CactusType.POTATO_CACTUS, true, true)));
	}

	@Test
	public void healthCheckComesFirst()
	{
		see(PatchCondition.CHECK_HEALTH, 7, NOW - 1000);
		assertEquals("Check health", steps(settings(CactusType.POTATO_CACTUS, false, false)).get(0));
	}

	@Test
	public void aTimerRunningOutStillMeansAHealthCheck()
	{
		see(PatchCondition.GROWING, 0, NOW - 3 * 3_600_000L);
		assertEquals("Check health", steps(settings(CactusType.POTATO_CACTUS, false, false)).get(0));
	}

	@Test
	public void emptyPatchGetsPlantedEvenWhenLeavingThemIn()
	{
		see(PatchCondition.EMPTY, 3, NOW - 1000);
		assertEquals(java.util.Arrays.asList("Plant cactus", "Compost"), steps(settings(CactusType.CACTUS, false, false)));
	}

	@Test
	public void picksWhatIsGrowingNotWhatIsChosen()
	{
		see(PatchCondition.GROWN, 3, NOW - 1000);
		assertEquals("Pick the potato cacti", steps(settings(CactusType.CACTUS, false, false)).get(0));
	}

	@Test
	public void growingIsNotDue()
	{
		see(PatchCondition.GROWING, 0, NOW);
		assertFalse(HerbPlanner.buildTasks(settings(CactusType.POTATO_CACTUS, false, false), seen, NOW).get(0).isDue());
	}

	@Test
	public void nothingToBringWhenLeavingThemIn()
	{
		see(PatchCondition.GROWN, 3, NOW - 1000);
		HerbSettings s = settings(CactusType.POTATO_CACTUS, false, true);
		assertTrue(HerbPlanner.needs(HerbPlanner.buildTasks(s, seen, NOW), Collections.emptySet(), s, id -> 0).isEmpty());
	}

	@Test
	public void replantingNeedsSeedCompostAndPayment()
	{
		see(PatchCondition.GROWN, 3, NOW - 1000);
		HerbSettings s = settings(CactusType.CACTUS, true, true);
		List<String> lines = new ArrayList<>();
		for (HerbPlanner.Need n : HerbPlanner.needs(HerbPlanner.buildTasks(s, seen, NOW), Collections.emptySet(), s, id -> 0))
		{
			lines.add(n.getNeeded() + " " + n.getName());
		}
		assertEquals(3, lines.size());
		assertTrue(lines.contains("1 Cactus seed"));
		assertTrue(lines.contains("6 Cadava berries"));
	}

	@Test
	public void pickedCleanAndLeftInDropsOffTheRun()
	{
		see(PatchCondition.GROWN, 0, NOW - 60_000L);
		HerbTask task = HerbPlanner.buildTasks(settings(CactusType.POTATO_CACTUS, false, false), seen, NOW).get(0);
		assertFalse(task.isDue());
		assertTrue(task.getSteps().isEmpty());
		assertEquals(NOW + 4 * 60_000L, task.getReadyAt());
	}

	@Test
	public void comesBackOnceOneHasRegrown()
	{
		see(PatchCondition.GROWN, 0, NOW - 6 * 60_000L);
		assertEquals(Collections.singletonList("Pick the potato cacti"), steps(settings(CactusType.POTATO_CACTUS, false, false)));
	}

	@Test
	public void pickedCleanStillNeedsDiggingUpWhenReplanting()
	{
		see(PatchCondition.GROWN, 0, NOW - 60_000L);
		assertTrue(steps(settings(CactusType.POTATO_CACTUS, true, false)).contains("Dig it up"));
	}

	@Test
	public void readsTheCactusVarbit()
	{
		check(8, PatchCondition.GROWING, 0, "Cactus");
		check(15, PatchCondition.GROWN, 0, "Cactus");
		check(18, PatchCondition.GROWN, 3, "Cactus");
		check(19, PatchCondition.DISEASED, 1, "Cactus");
		check(25, PatchCondition.DEAD, 1, "Cactus");
		check(31, PatchCondition.CHECK_HEALTH, 7, "Cactus");
		check(32, PatchCondition.GROWING, 0, "Potato cactus");
		check(39, PatchCondition.GROWN, 0, "Potato cactus");
		check(45, PatchCondition.GROWN, 6, "Potato cactus");
		check(46, PatchCondition.DISEASED, 1, "Potato cactus");
		check(57, PatchCondition.DEAD, 6, "Potato cactus");
		check(58, PatchCondition.CHECK_HEALTH, 7, "Potato cactus");
		assertEquals(PatchCondition.EMPTY, PatchKind.CACTUS.read(3).getCondition());
	}

	private static void check(int value, PatchCondition condition, int stage, String crop)
	{
		PatchReading r = PatchKind.CACTUS.read(value);
		assertEquals(condition, r.getCondition());
		assertEquals(stage, r.getStage());
		assertEquals(crop, r.getCrop());
	}
}
