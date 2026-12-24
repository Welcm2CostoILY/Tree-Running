package com.treerunning;

import com.treerunning.data.AllotmentType;
import com.treerunning.data.CactusType;
import com.treerunning.data.Compost;
import com.treerunning.data.HerbType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The settings shown in the Settings tab, in the order they appear: a plain list, so the tab needs no
 * reflection (Plugin Hub doesn't allow it). The saved values still live in {@link TreeRunningConfig}, whose
 * items are all hidden from RuneLite's menu; each entry here names one of them and reads its current
 * value from the config. {@code SettingsCatalogTest} checks that every config item is listed here.
 */
final class SettingsCatalog
{
	enum Kind
	{
		CHECK,
		CHOICE,
		NUMBER,
		COLOUR
	}

	/** One setting: how it's labelled, what kind of control it needs, and how to read it now. */
	static final class Def
	{
		final String key;
		final String name;
		final String description;
		final String section;
		final Kind kind;
		/** The choices, for a list. */
		final Object[] choices;
		/** The lowest and highest value, for a number. */
		final int min;
		final int max;
		final Supplier<Object> value;

		private Def(String key, String name, String description, String section, Kind kind, Object[] choices,
			int min, int max, Supplier<Object> value)
		{
			this.key = key;
			this.name = name;
			this.description = description;
			this.section = section;
			this.kind = kind;
			this.choices = choices;
			this.min = min;
			this.max = max;
			this.value = value;
		}
	}

	private SettingsCatalog()
	{
	}

	private static Def check(String key, String name, String description, String section, Supplier<Object> value)
	{
		return new Def(key, name, description, section, Kind.CHECK, null, 0, 0, value);
	}

	private static Def choice(String key, String name, String description, String section, Object[] choices, Supplier<Object> value)
	{
		return new Def(key, name, description, section, Kind.CHOICE, choices, 0, 0, value);
	}

	private static Def number(String key, String name, String description, String section, int min, int max, Supplier<Object> value)
	{
		return new Def(key, name, description, section, Kind.NUMBER, null, min, max, value);
	}

	private static Def colour(String key, String name, String description, String section, Supplier<Object> value)
	{
		return new Def(key, name, description, section, Kind.COLOUR, null, 0, 0, value);
	}

	/** Every setting, in display order, reading its value from {@code c}. */
	static List<Def> all(TreeRunningConfig c)
	{
		List<Def> list = new ArrayList<>();
		list.add(choice("goalType", "Goal type", "Aim for a Farming level or a set amount of XP", TreeRunningConfig.goalSection, TreeRunningConfig.GoalType.values(), c::goalType));
		list.add(number("goalLevel", "Goal level", "Your target level, if you picked a level goal", TreeRunningConfig.goalSection, 2, 99, c::goalLevel));
		list.add(number("goalXp", "Goal XP", "Your target XP, if you picked an XP goal (up to 200,000,000; level 99 is 13,034,431)", TreeRunningConfig.goalSection, 1, 200_000_000, c::goalXp));
		list.add(number("runsPerDay", "Tree runs per day", "How many tree runs you do each day", TreeRunningConfig.goalSection, 1, 4, c::runsPerDay));
		list.add(number("herbRunsPerDay", "Herb runs per day", "How many herb runs you do each day. They count toward your goal date. Use 0 to leave herbs out", TreeRunningConfig.goalSection, 0, 18, c::herbRunsPerDay));
		list.add(number("averageOver", "Runs to average", "How many of your recent tree runs the XP per run is averaged over", TreeRunningConfig.goalSection, 1, 20, c::averageOver));
		list.add(choice("treeCrop", "Tree patches", "What you plant in tree patches", TreeRunningConfig.treeCropSection, CropChoices.Tree.values(), c::treeCrop));
		list.add(choice("fruitCrop", "Fruit tree patches", "What you plant in fruit tree patches", TreeRunningConfig.treeCropSection, CropChoices.Fruit.values(), c::fruitCrop));
		list.add(choice("hardwoodCrop", "Hardwood patches", "What you plant in hardwood patches", TreeRunningConfig.treeCropSection, CropChoices.Hardwood.values(), c::hardwoodCrop));
		list.add(check("farmingContract", "Follow my Farming Guild contract", "When you have a Farming Guild contract, the Guild patch of that type plants the contract's crop instead of your usual choice, and the run adds its sapling and payment to what you need", TreeRunningConfig.treeCropSection, c::farmingContract));
		list.add(check("treeFarmingGuild", "Tree: Farming Guild", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::treeFarmingGuild));
		list.add(check("treeGnomeStronghold", "Tree: Gnome Stronghold", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::treeGnomeStronghold));
		list.add(check("treeFalador", "Tree: Falador Park", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::treeFalador));
		list.add(check("treeTaverley", "Tree: Taverley", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::treeTaverley));
		list.add(check("treeVarrock", "Tree: Varrock Castle", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::treeVarrock));
		list.add(check("treeLumbridge", "Tree: Lumbridge", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::treeLumbridge));
		list.add(check("treeNemusRetreat", "Tree: Nemus Retreat", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::treeNemusRetreat));
		list.add(check("fruitFarmingGuild", "Fruit: Farming Guild", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::fruitFarmingGuild));
		list.add(check("fruitGnomeStronghold", "Fruit: Gnome Stronghold", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::fruitGnomeStronghold));
		list.add(check("fruitTreeGnomeVillage", "Fruit: Tree Gnome Village", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::fruitTreeGnomeVillage));
		list.add(check("fruitCatherby", "Fruit: Catherby", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::fruitCatherby));
		list.add(check("fruitBrimhaven", "Fruit: Brimhaven", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::fruitBrimhaven));
		list.add(check("fruitKastori", "Fruit: Kastori", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::fruitKastori));
		list.add(check("fruitLletya", "Fruit: Lletya", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::fruitLletya));
		list.add(check("calquatTaiBwoWannai", "Calquat: Tai Bwo Wannai", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::calquatTaiBwoWannai));
		list.add(check("calquatKastori", "Calquat: Kastori", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::calquatKastori));
		list.add(check("calquatSummerShore", "Calquat: The Summer Shore", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::calquatSummerShore));
		list.add(check("celastrusFarmingGuild", "Celastrus: Farming Guild", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::celastrusFarmingGuild));
		list.add(check("redwoodFarmingGuild", "Redwood: Farming Guild", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::redwoodFarmingGuild));
		list.add(check("hesporiFarmingGuild", "Hespori: Farming Guild", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::hesporiFarmingGuild));
		list.add(check("hardwoodLocusOasis", "Hardwood: Locus Oasis", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::hardwoodLocusOasis));
		list.add(check("hardwoodAnglersRetreat", "Hardwood: Anglers' Retreat", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::hardwoodAnglersRetreat));
		list.add(check("hardwoodFossilEast", "Hardwood: Fossil Island East", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::hardwoodFossilEast));
		list.add(check("hardwoodFossilMiddle", "Hardwood: Fossil Island Middle", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::hardwoodFossilMiddle));
		list.add(check("hardwoodFossilWest", "Hardwood: Fossil Island West", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::hardwoodFossilWest));
		list.add(check("crystalPrifddinas", "Crystal tree: Prifddinas", "Include this patch in your tree runs", TreeRunningConfig.treePatchSection, c::crystalPrifddinas));
		list.add(choice("compost", "Compost", "What you compost herb and allotment patches with", TreeRunningConfig.herbSection, Compost.values(), c::compost));
		list.add(choice("compostOrder", "Compost order", "Whether to compost a patch before or after you plant it", TreeRunningConfig.herbSection, TreeRunningConfig.CompostOrder.values(), c::compostOrder));
		list.add(check("magicSecateurs", "Magic secateurs", "Adds 10% to your herb estimates, and warns you if you've left them behind", TreeRunningConfig.herbSection, c::magicSecateurs));
		list.add(check("farmingCape", "Farming cape", "Adds 5% to your herb estimates (it needs to be worn)", TreeRunningConfig.herbSection, c::farmingCape));
		list.add(choice("kandarinDiary", "Kandarin diary", "The extra herbs you get at Catherby", TreeRunningConfig.herbSection, TreeRunningConfig.KandarinDiary.values(), c::kandarinDiary));
		list.add(check("kourendHard", "Hard Kourend & Kebos diary", "Adds 5% to your herbs at Hosidius and the Farming Guild", TreeRunningConfig.herbSection, c::kourendHard));
		list.add(choice("allotmentCrop", "Allotment crop", "What you plant in the allotments you've switched on", TreeRunningConfig.herbSection, AllotmentType.values(), c::allotmentCrop));
		list.add(check("payForAllotments", "Pay to protect allotments", "Adds a payment step, and the payment to bring with you", TreeRunningConfig.herbSection, c::payForAllotments));
		list.add(check("herbNotify", "Tell me when herbs are ready", "Pops up a RuneLite notification when all your herb patches should be ready", TreeRunningConfig.herbSection, c::herbNotify));
		list.add(check("herbsOnTheWay", "Herbs on the way", "Adds the herb patches at the Farming Guild, Catherby and Falador to your tree run, so you can pick them on the way", TreeRunningConfig.herbSection, c::herbsOnTheWay));
		list.add(check("ironmanSeeds", "Ignore seed costs (ironman)", "For accounts that can't buy seeds: profit only counts what you harvest, minus compost and payments. Applies to herb, allotment and tree runs", TreeRunningConfig.herbSection, c::ironmanSeeds));
		list.add(check("herbPatchFarmingGuild", "Farming Guild: use", "Include the Farming Guild herb patch in herb runs", TreeRunningConfig.herbPatchSection, c::herbPatchFarmingGuild));
		list.add(choice("herbFarmingGuild", "Farming Guild: herb", "The herb you plant at Farming Guild", TreeRunningConfig.herbPatchSection, HerbType.values(), c::herbFarmingGuild));
		list.add(check("allotmentsFarmingGuild", "Farming Guild: allotments", "Also do the allotments at Farming Guild", TreeRunningConfig.herbPatchSection, c::allotmentsFarmingGuild));
		list.add(check("herbPatchHosidius", "Hosidius: use", "Include the Hosidius herb patch in herb runs", TreeRunningConfig.herbPatchSection, c::herbPatchHosidius));
		list.add(choice("herbHosidius", "Hosidius: herb", "The herb you plant at Hosidius", TreeRunningConfig.herbPatchSection, HerbType.values(), c::herbHosidius));
		list.add(check("allotmentsHosidius", "Hosidius: allotments", "Also do the allotments at Hosidius", TreeRunningConfig.herbPatchSection, c::allotmentsHosidius));
		list.add(check("herbPatchOrtusFarm", "Ortus Farm: use", "Include the Ortus Farm herb patch in herb runs", TreeRunningConfig.herbPatchSection, c::herbPatchOrtusFarm));
		list.add(choice("herbOrtusFarm", "Ortus Farm: herb", "The herb you plant at Ortus Farm", TreeRunningConfig.herbPatchSection, HerbType.values(), c::herbOrtusFarm));
		list.add(check("allotmentsOrtusFarm", "Ortus Farm: allotments", "Also do the allotments at Ortus Farm", TreeRunningConfig.herbPatchSection, c::allotmentsOrtusFarm));
		list.add(check("herbPatchCatherby", "Catherby: use", "Include the Catherby herb patch in herb runs", TreeRunningConfig.herbPatchSection, c::herbPatchCatherby));
		list.add(choice("herbCatherby", "Catherby: herb", "The herb you plant at Catherby", TreeRunningConfig.herbPatchSection, HerbType.values(), c::herbCatherby));
		list.add(check("allotmentsCatherby", "Catherby: allotments", "Also do the allotments at Catherby", TreeRunningConfig.herbPatchSection, c::allotmentsCatherby));
		list.add(check("herbPatchArdougne", "Ardougne: use", "Include the Ardougne herb patch in herb runs", TreeRunningConfig.herbPatchSection, c::herbPatchArdougne));
		list.add(choice("herbArdougne", "Ardougne: herb", "The herb you plant at Ardougne", TreeRunningConfig.herbPatchSection, HerbType.values(), c::herbArdougne));
		list.add(check("allotmentsArdougne", "Ardougne: allotments", "Also do the allotments at Ardougne", TreeRunningConfig.herbPatchSection, c::allotmentsArdougne));
		list.add(check("herbPatchFalador", "Falador: use", "Include the Falador herb patch in herb runs", TreeRunningConfig.herbPatchSection, c::herbPatchFalador));
		list.add(choice("herbFalador", "Falador: herb", "The herb you plant at Falador", TreeRunningConfig.herbPatchSection, HerbType.values(), c::herbFalador));
		list.add(check("allotmentsFalador", "Falador: allotments", "Also do the allotments at Falador", TreeRunningConfig.herbPatchSection, c::allotmentsFalador));
		list.add(check("herbPatchPortPhasmatys", "Port Phasmatys: use", "Include the Port Phasmatys herb patch in herb runs", TreeRunningConfig.herbPatchSection, c::herbPatchPortPhasmatys));
		list.add(choice("herbPortPhasmatys", "Port Phasmatys: herb", "The herb you plant at Port Phasmatys", TreeRunningConfig.herbPatchSection, HerbType.values(), c::herbPortPhasmatys));
		list.add(check("allotmentsPortPhasmatys", "Port Phasmatys: allotments", "Also do the allotments at Port Phasmatys", TreeRunningConfig.herbPatchSection, c::allotmentsPortPhasmatys));
		list.add(check("herbPatchHarmonyIsland", "Harmony Island: use", "Include the Harmony Island herb patch in herb runs", TreeRunningConfig.herbPatchSection, c::herbPatchHarmonyIsland));
		list.add(choice("herbHarmonyIsland", "Harmony Island: herb", "The herb you plant at Harmony Island", TreeRunningConfig.herbPatchSection, HerbType.values(), c::herbHarmonyIsland));
		list.add(check("allotmentsHarmonyIsland", "Harmony Island: allotments", "Also do the allotments at Harmony Island", TreeRunningConfig.herbPatchSection, c::allotmentsHarmonyIsland));
		list.add(check("herbPatchTrollStronghold", "Troll Stronghold: use", "Include the Troll Stronghold herb patch in herb runs", TreeRunningConfig.herbPatchSection, c::herbPatchTrollStronghold));
		list.add(choice("herbTrollStronghold", "Troll Stronghold: herb", "The herb you plant at Troll Stronghold", TreeRunningConfig.herbPatchSection, HerbType.values(), c::herbTrollStronghold));
		list.add(check("herbPatchWeiss", "Weiss: use", "Include the Weiss herb patch in herb runs", TreeRunningConfig.herbPatchSection, c::herbPatchWeiss));
		list.add(choice("herbWeiss", "Weiss: herb", "The herb you plant at Weiss", TreeRunningConfig.herbPatchSection, HerbType.values(), c::herbWeiss));
		list.add(check("showOverlay", "Show checklist overlay", "Shows your current stop and its patches in the game", TreeRunningConfig.overlaySection, c::showOverlay));
		list.add(check("overlayOnlyDuringRun", "Only during a run", "Hides the overlay when you're not on a run", TreeRunningConfig.overlaySection, c::overlayOnlyDuringRun));
		list.add(check("highlightPatches", "Highlight patches", "Outlines the patches you still need to do and fills composted ones green. Trees have their own colours, other patches are yellow", TreeRunningConfig.overlaySection, c::highlightPatches));
		list.add(check("highlightGardeners", "Highlight unpaid gardeners", "Outlines the gardener of any patch you've planted but not paid for yet", TreeRunningConfig.overlaySection, c::highlightGardeners));
		list.add(check("hintArrow", "Hint arrow to next patch", "Points the game's hint arrow at your next tree patch", TreeRunningConfig.overlaySection, c::hintArrow));
		list.add(check("outlineSaplings", "Outline saplings by patch type", "Outlines each sapling in your inventory in the colour of the patch it goes in. Patch outlines use the same colours", TreeRunningConfig.overlaySection, c::outlineSaplings));
		list.add(colour("colourTree", "Tree patch", "Oak, willow, maple, yew and magic", TreeRunningConfig.colourSection, c::colourTree));
		list.add(colour("colourFruit", "Fruit tree patch", "Apple to dragonfruit", TreeRunningConfig.colourSection, c::colourFruit));
		list.add(colour("colourHardwood", "Hardwood patch", "Teak, mahogany, camphor, ironwood and rosewood", TreeRunningConfig.colourSection, c::colourHardwood));
		list.add(colour("colourCalquat", "Calquat patch", "Calquat", TreeRunningConfig.colourSection, c::colourCalquat));
		list.add(colour("colourCelastrus", "Celastrus patch", "Celastrus", TreeRunningConfig.colourSection, c::colourCelastrus));
		list.add(colour("colourRedwood", "Redwood patch", "Redwood", TreeRunningConfig.colourSection, c::colourRedwood));
		list.add(colour("colourCrystal", "Crystal tree patch", "Crystal tree", TreeRunningConfig.colourSection, c::colourCrystal));
		list.add(colour("colourHespori", "Hespori patch", "The Hespori seed and patch", TreeRunningConfig.colourSection, c::colourHespori));
		list.add(check("debugLog", "Debug log", "Writes what the plugin sees to RuneLite's client.log (lines starting with [Tree Running]), to help track down problems", TreeRunningConfig.debugSection, c::debugLog));
		list.add(check("cactusAlKharid", "Al Kharid", "Include the Al Kharid cactus patch in herb runs", TreeRunningConfig.cactusSection, c::cactusAlKharid));
		list.add(check("cactusFarmingGuild", "Farming Guild", "Include the Farming Guild cactus patch in herb runs", TreeRunningConfig.cactusSection, c::cactusFarmingGuild));
		list.add(choice("cactusCrop", "What you grow", "What you plant in your cactus patches. Potato cactus grows in about 70 minutes, cactus in about 9 hours", TreeRunningConfig.cactusSection, CactusType.values(), c::cactusCrop));
		list.add(choice("cactusMode", "When it's grown", "A cactus grows back after you pick it, so you can leave it in, or dig it up and replant it for the XP", TreeRunningConfig.cactusSection, TreeRunningConfig.CactusMode.values(), c::cactusMode));
		list.add(check("payForCactus", "Pay to protect cactus patches", "Adds a payment step when you plant one, and the payment to bring with you", TreeRunningConfig.cactusSection, c::payForCactus));
		return list;
	}
}
