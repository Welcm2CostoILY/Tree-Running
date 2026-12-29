package com.treerunning;

import com.treerunning.core.BankStop;
import com.treerunning.core.Route;
import com.treerunning.core.RunNeeds;
import com.treerunning.core.RouteOrder;
import com.treerunning.core.HerbPlanner;
import com.treerunning.core.HerbSettings;
import com.treerunning.core.HerbTask;
import com.treerunning.core.SeenPatch;
import com.treerunning.data.AllotmentType;
import com.treerunning.data.Compost;
import com.treerunning.data.HerbLocation;
import com.treerunning.data.HerbType;
import com.treerunning.data.PatchCondition;
import com.treerunning.core.RunRecord;
import java.util.ArrayList;
import com.treerunning.core.XpTable;
import com.treerunning.data.RouteStep;
import java.util.Collections;
import com.treerunning.core.PlanSettings;
import com.treerunning.core.RunPlanner;
import com.treerunning.core.RunTask;
import com.treerunning.core.SupplyCalculator;
import com.treerunning.core.XpProjection;
import com.treerunning.data.CropType;
import com.treerunning.data.PatchLocation;
import com.treerunning.data.PatchType;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/**
 * Dev tool: renders each tab of the side panel to a PNG with sample data, without
 * starting the client. Run with java.awt.headless=true.
 */
public class PanelSnapshot
{
	public static void main(String[] args) throws Exception
	{
		File outDir = new File(args.length > 0 ? args[0] : "build/snapshots");
		outDir.mkdirs();

		Map<PatchType, CropType> crops = new EnumMap<>(PatchType.class);
		crops.put(PatchType.TREE, CropType.YEW);
		crops.put(PatchType.FRUIT_TREE, CropType.PAPAYA);
		crops.put(PatchType.HARDWOOD, CropType.IRONWOOD);
		crops.put(PatchType.CALQUAT, CropType.CALQUAT);
		crops.put(PatchType.CELASTRUS, CropType.CELASTRUS);
		crops.put(PatchType.REDWOOD, CropType.REDWOOD);
		crops.put(PatchType.HESPORI, CropType.HESPORI);
		PlanSettings settings = new PlanSettings(crops, EnumSet.allOf(PatchLocation.class), XpTable.xpForLevel(99), 1);

		int xp = 4_842_295;
		XpProjection planned = XpProjection.toGoal(xp, settings);
		List<RunTask> tasks = RunPlanner.buildTasks(settings, 89, new HashMap<>(), System.currentTimeMillis());
		Set<String> done = new HashSet<>();
		for (int i = 0; i < 4; i++)
		{
			done.add(tasks.get(i).getKey());
		}
		Map<Integer, Integer> have = new HashMap<>();
		have.put(CropType.YEW.getSapling().getId(), 60);
		have.put(CropType.PAPAYA.getSeed().getId(), 400);
		have.put(CropType.YEW.getPayment().getId(), 1200);
		have.put(CropType.PAPAYA.getSapling().getId(), 3);
		have.put(CropType.IRONWOOD.getSapling().getId(), 4);
		Map<Integer, Long> price = new HashMap<>();
		price.put(CropType.YEW.getSeed().getId(), 12_655L);
		price.put(CropType.PAPAYA.getSeed().getId(), 1_046L);
		price.put(CropType.IRONWOOD.getSeed().getId(), 31_248L);
		price.put(CropType.YEW.getPayment().getId(), 947L);
		price.put(CropType.PAPAYA.getPayment().getId(), 171L);
		List<BankStop> banks = Collections.singletonList(new BankStop("a", RouteStep.CATHERBY, true, "Catherby bank"));

		PanelData data = new PanelData();
		data.loggedIn = true;
		data.currentXp = xp + 52_000;
		data.level = 89;
		data.goalXp = settings.getGoalXp();
		data.plannedXpPerRun = planned.getAverageXpPerRun();
		data.plannedRuns = planned.getRuns();
		data.runsLeft = planned.getRuns();
		data.tasks = tasks;
		data.items = Route.build(tasks, banks, RouteOrder.defaults());
		data.done = done;
		data.runActive = true;
		data.runXpSoFar = 52_000;
		data.lastMatch = "Yew – Gnome Stronghold";
		Map<Integer, Integer> inv = new HashMap<>();
		inv.put(CropType.YEW.getSapling().getId(), 3);
		inv.put(CropType.YEW.getPayment().getId(), 30);
		inv.put(CropType.PAPAYA.getSapling().getId(), 6);
		inv.put(CropType.PAPAYA.getPayment().getId(), 60);
		data.needs = RunNeeds.compute(tasks, done, id -> inv.getOrDefault(id, 0));
		List<RunRecord> runs = new ArrayList<>();
		long now = System.currentTimeMillis();
		runs.add(new RunRecord(now - 2 * 86_400_000L, 98_412, 21));
		runs.add(new RunRecord(now - 86_400_000L, 101_870, 22));
		runs.add(new RunRecord(0, 95_002, -1));
		data.runs = runs;
		Map<RouteStep, String> travel = new EnumMap<>(RouteStep.class);
		travel.put(RouteStep.CATHERBY, "Catherby teleport tab, walk east");
		data.travel = travel;
		data.supplies = SupplyCalculator.compute(XpProjection.forRuns(xp, planned.getRuns(), settings).getPlantings(),
			id -> have.getOrDefault(id, 0), id -> id == CropType.YEW.getSapling().getId() ? 1 : 0,
			id -> price.getOrDefault(id, 0L));
		data.bankSeenAt = System.currentTimeMillis() - 2 * 3_600_000L;
		data.slots = 27;
		Set<String> paid = new HashSet<>();
		paid.add(tasks.get(0).getKey());
		data.paid = paid;
		Set<String> unpaid = new HashSet<>();
		unpaid.add(tasks.get(1).getKey());
		data.unpaid = unpaid;
		data.treeValue = 208_400;
		data.treeSeedCost = 187_000;
		data.treePaymentCost = 54_000;
		java.util.Map<String, Integer> saplings = new java.util.LinkedHashMap<>();
		saplings.put("Yew", 3);
		saplings.put("Papaya", 2);
		saplings.put("Ironwood", 4);
		data.treeSaplings = saplings;
		data.treePlanted = 9;
		data.treeDue = 11;
		Map<String, SeenPatch> seenTrees = new HashMap<>();
		seenTrees.put(tasks.get(5).getKey(), new SeenPatch(PatchCondition.CHECK_HEALTH, 10, 11, 40, "Yew", now - 3_600_000L));
		seenTrees.put(tasks.get(6).getKey(), new SeenPatch(PatchCondition.DISEASED, 4, 11, 40, "Yew", now - 600_000L));

		// Herbs: sample patches in a few states.
		Map<HerbLocation, HerbType> herbs = new EnumMap<>(HerbLocation.class);
		for (HerbLocation l : HerbLocation.values())
		{
			herbs.put(l, l.isDiseaseFree() ? HerbType.SNAPDRAGON : HerbType.RANARR);
		}
		Set<HerbLocation> on = EnumSet.allOf(HerbLocation.class);
		on.remove(HerbLocation.HARMONY_ISLAND);
		HerbSettings herbSettings = new HerbSettings(herbs, on, EnumSet.of(HerbLocation.CATHERBY), AllotmentType.SNAPE_GRASS,
			false, Compost.BOTTOMLESS, 90, 0.10, 0.05, false, true)
			.withCactus(EnumSet.of(HerbLocation.FARMING_GUILD, HerbLocation.AL_KHARID),
				com.treerunning.data.CactusType.POTATO_CACTUS, false, false);
		Map<String, SeenPatch> seen = new HashMap<>(seenTrees);
		seen.put(HerbTask.cactusKey(HerbLocation.FARMING_GUILD), new SeenPatch(PatchCondition.GROWN, 6, 8, 10, "Potato cactus", now - 900_000L));
		seen.put(HerbTask.cactusKey(HerbLocation.AL_KHARID), new SeenPatch(PatchCondition.CHECK_HEALTH, 7, 8, 10, "Potato cactus", now - 900_000L));
		seen.put(HerbTask.keyFor(HerbLocation.FARMING_GUILD, -1), new SeenPatch(PatchCondition.GROWN, 0, 1, 20, "Snapdragon", now - 900_000L));
		seen.put(HerbTask.keyFor(HerbLocation.FALADOR, -1), new SeenPatch(PatchCondition.DISEASED, 2, 5, 20, "Ranarr", now - 900_000L));
		seen.put(HerbTask.keyFor(HerbLocation.WEISS, -1), new SeenPatch(PatchCondition.GROWING, 2, 5, 20, "Snapdragon", now - 600_000L));
		seen.put(HerbTask.keyFor(HerbLocation.CATHERBY, 0), new SeenPatch(PatchCondition.GROWING, 1, 8, 10, "Snape grass", now - 600_000L));
		data.seen = seen;
		Map<Integer, Long> herbPrice = new HashMap<>(price);
		herbPrice.put(HerbType.RANARR.getSeedId(), 38_000L);
		herbPrice.put(HerbType.RANARR.getHerbId(), 7_400L);
		herbPrice.put(HerbType.SNAPDRAGON.getSeedId(), 60_000L);
		herbPrice.put(HerbType.SNAPDRAGON.getHerbId(), 9_800L);
		herbPrice.put(HerbType.TORSTOL.getSeedId(), 55_000L);
		herbPrice.put(HerbType.TORSTOL.getHerbId(), 7_500L);
		herbPrice.put(HerbType.TOADFLAX.getSeedId(), 3_000L);
		herbPrice.put(HerbType.TOADFLAX.getHerbId(), 2_500L);
		herbPrice.put(21483, 1_200L);
		Map<Integer, Integer> seeds = new HashMap<>();
		seeds.put(HerbType.RANARR.getSeedId(), 59);
		seeds.put(HerbType.TOADFLAX.getSeedId(), 65);
		seeds.put(HerbType.SNAPDRAGON.getSeedId(), 44);
		seeds.put(HerbType.TORSTOL.getSeedId(), 12);
		seeds.put(AllotmentType.SNAPE_GRASS.getSeedId(), 19);
		herbPrice.put(AllotmentType.SNAPE_GRASS.getProduceId(), 400L);
		data.seedStock = com.treerunning.core.SeedStock.compute(herbSettings, true, id -> seeds.getOrDefault(id, 0),
			id -> herbPrice.getOrDefault(id, 0L));
		// A few snapdragon and ranarr seeds, so some patches run out.
		data.herbTasks = HerbPlanner.buildTasks(HerbPlanner.planSeeds(herbSettings, sampleLists(), Collections.emptyMap(),
			h -> h == HerbType.SNAPDRAGON ? 2 : h == HerbType.RANARR ? 3 : 0, seen, new HashSet<>(), now), seen, now);
		Set<String> herbDone = new HashSet<>();
		herbDone.add(HerbTask.stepKey(HerbTask.keyFor(HerbLocation.FARMING_GUILD, -1), HerbTask.HARVEST));
		data.herbDone = herbDone;
		data.herbActive = true;
		data.herbStartedAt = now - 4 * 60_000L;
		Map<Integer, Integer> herbInv = new HashMap<>();
		herbInv.put(HerbType.RANARR.getSeedId(), 3);
		herbInv.put(HerbType.SNAPDRAGON.getSeedId(), 4);
		data.herbNeeds = HerbPlanner.needs(data.herbTasks, herbDone, herbSettings, id -> herbInv.getOrDefault(id, 0));
		data.secateursExpected = true;
		data.secateursCarried = false;
		data.herbPicked = 9;
		data.herbValue = 88_200;
		data.herbCost = 60_300;
		data.herbSeedCost = 60_000;
		data.herbCompostCost = 300;
		Map<String, Integer> seedsPlanted = new java.util.LinkedHashMap<>();
		seedsPlanted.put("Snapdragon", 1);
		data.herbSeeds = seedsPlanted;
		data.herbXp = 973;
		data.herbLastMatch = "Picked 9 Snapdragon at Farming Guild herb patch";
		data.picker = HerbPlanner.picker(herbSettings, id -> herbPrice.getOrDefault(id, 0L));
		Map<String, Long> est = new HashMap<>();
		for (HerbTask t : data.herbTasks)
		{
			if (t.getHerb() != null)
			{
				est.put(t.getKey(), HerbPlanner.estimate(t.getHerb(), t.getLocation(), herbSettings, id -> herbPrice.getOrDefault(id, 0L)).getProfit());
			}
		}
		data.herbEstimates = est;
		data.herbXpPerRun = HerbPlanner.xpPerRun(herbSettings);
		data.herbRunsPerDay = 4;
		List<RunRecord> herbRuns = new ArrayList<>();
		RunRecord h1 = new RunRecord(now - 3 * 3_600_000L, 6_110, 8);
		h1.startedAt = h1.endedAt - 9 * 60_000L;
		h1.value = 512_000;
		h1.cost = 361_000;
		h1.picked = 64;
		h1.seedCost = 356_000;
		h1.profitTracked = true;
		herbRuns.add(h1);
		data.herbRuns = herbRuns;
		RunRecord t1 = runs.get(1);
		t1.startedAt = t1.endedAt - 14 * 60_000L;
		t1.cost = 412_000;
		t1.value = 96_000;
		t1.profitTracked = true;
		data.lastTreeRun = t1;
		data.lastHerbRun = h1;
		data.lifetimeHerbProfit = h1.profit();
		data.lifetimeTreeProfit = t1.profit();
		Map<RouteStep, List<HerbTask>> otw = new EnumMap<>(RouteStep.class);
		for (HerbTask t : data.herbTasks)
		{
			if (t.getLocation() == HerbLocation.FARMING_GUILD && !t.isAllotment())
			{
				otw.put(RouteStep.FARMING_GUILD, java.util.Collections.singletonList(t));
			}
		}
		data.onTheWay = otw;

		sampleContracts(data, now);

		SwingUtilities.invokeAndWait(() ->
		{
			TreeRunningPanel panel = new TreeRunningPanel(null);
			panel.buildSettings(DefaultConfig.create(), (key, value) -> { });
			panel.loadRouteEditor(banks, RouteOrder.defaults(), com.treerunning.core.HerbOrder.defaults(), travel, new EnumMap<>(HerbLocation.class),
				location -> location != PatchLocation.CRYSTAL_PRIFDDINAS, location -> location != HerbLocation.HARMONY_ISLAND);
			panel.loadHerbPriority(sampleLists());
			panel.update(data);
			// -DhideTabs=XP,Supplies to see the panel with tabs turned off.
			java.util.Set<String> shown = new HashSet<>(java.util.Arrays.asList(TabBar.XP, TabBar.TREES, TabBar.HERBS,
				TabBar.SUPPLIES, TabBar.CONTRACTS));
			shown.removeAll(java.util.Arrays.asList(System.getProperty("hideTabs", "").split(",")));
			panel.showTabs(shown);
			List<String> tabs = panel.tabBar().shownTabs();
			// The gear comes after the named tabs whatever is hidden.
			for (int i = 0; i < tabs.size(); i++)
			{
				panel.tabBar().select(tabs.get(i));
				int height = i == tabs.size() - 1 ? 5200 : 2600;
				panel.setSize(new Dimension(242, height));
				layoutAll(panel);
				int scale = Integer.getInteger("snapshotScale", 1);
				BufferedImage image = new BufferedImage(242 * scale, height * scale, BufferedImage.TYPE_INT_RGB);
				Graphics2D g = image.createGraphics();
				g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
				g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
				g.scale(scale, scale);
				panel.printAll(g);
				g.dispose();
				try
				{
					ImageIO.write(image, "png", new File(outDir, "tab-" + i + ".png"));
				}
				catch (Exception e)
				{
					throw new RuntimeException(e);
				}
			}
		});
		System.out.println("Wrote snapshots to " + outDir.getAbsolutePath());
	}

	private static void layoutAll(Component c)
	{
		c.doLayout();
		if (c instanceof Container)
		{
			for (Component child : ((Container) c).getComponents())
			{
				layoutAll(child);
			}
		}
		c.validate();
	}

	/** A finished contract, then a snape grass one still growing with a white lily beside it. */
	private static void sampleContracts(PanelData data, long now)
	{
		java.util.function.IntToLongFunction price = id -> 1_000L;
		com.treerunning.core.ContractBook book = new com.treerunning.core.ContractBook();
		book.update(5, false, price);
		book.update(5, true, price);
		book.update(0, false, price);
		book.claim(java.util.Arrays.asList(new com.treerunning.core.ContractBook.Loot("Snapdragon seed", 1, 52_000),
			new com.treerunning.core.ContractBook.Loot("Watermelon seed", 7, 700)));
		book.finishClaim();
		book.update(47, false, price);
		book.see(com.treerunning.data.GuildPatch.ALLOTMENT_NORTH, reading(com.treerunning.data.PatchKind.ALLOTMENT, "Snape grass"), now, price);
		book.see(com.treerunning.data.GuildPatch.FLOWER, reading(com.treerunning.data.PatchKind.FLOWER, "White lily"), now, price);
		data.contracts = book.copy();
		data.contractStatus = book.status(now, null);
		data.contractPaymentHave = 3;
	}

	/** A crop of this name, just planted. */
	private static com.treerunning.data.PatchReading reading(com.treerunning.data.PatchKind kind, String crop)
	{
		for (int value = 0; value < 256; value++)
		{
			com.treerunning.data.PatchReading r = kind.read(value);
			if (r.getCondition() == PatchCondition.GROWING && r.getCrop().equals(crop))
			{
				return r;
			}
		}
		throw new IllegalStateException(crop);
	}

	private static com.treerunning.core.HerbPriority sampleLists()
	{
		return com.treerunning.core.HerbPriority.of(
			java.util.Arrays.asList(HerbType.SNAPDRAGON, HerbType.RANARR, HerbType.TORSTOL),
			java.util.Arrays.asList(HerbType.RANARR, HerbType.TOADFLAX), Collections.emptySet());
	}
}
