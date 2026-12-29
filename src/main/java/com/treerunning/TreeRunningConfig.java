package com.treerunning;

import com.treerunning.data.AllotmentType;
import com.treerunning.data.CactusType;
import com.treerunning.data.Compost;
import com.treerunning.data.HerbLocation;
import com.treerunning.data.HerbType;
import com.treerunning.data.PatchLocation;
import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

/**
 * Plugin settings. They are all hidden from RuneLite's configuration menu, which shows only a note
 * (settingsMoved): the Settings tab in the side panel builds its controls from the items below, in
 * the sections listed in {@link SettingsTab}, and saves to the same keys. The route editor (stop order,
 * travel notes and bank stops) saves to the keys at the bottom. Key names are kept from earlier versions
 * so saved choices carry over. Don't use {@code @ConfigSection} here: RuneLite would show the empty sections.
 */
@ConfigGroup(TreeRunningConfig.GROUP)
public interface TreeRunningConfig extends Config
{
	String GROUP = "treerunning";

	enum GoalType
	{
		LEVEL("Level"),
		XP("XP");

		private final String label;

		GoalType(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum CompostOrder
	{
		AFTER_PLANTING("After planting"),
		BEFORE_PLANTING("Before planting");

		private final String label;

		CompostOrder(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum KandarinDiary
	{
		NONE("None", 0),
		MEDIUM("Medium (+5%)", 0.05),
		HARD("Hard (+10%)", 0.10),
		ELITE("Elite (+15%)", 0.15);

		private final String label;
		private final double bonus;

		KandarinDiary(String label, double bonus)
		{
			this.label = label;
			this.bonus = bonus;
		}

		public double bonus()
		{
			return bonus;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	/** Which run the bank filter shows. Changed from the side panel or the bank. */
	enum BankFilter
	{
		OFF,
		TREE,
		HERB
	}

	/** The settings key for each tree patch's on/off switch. */
	Map<PatchLocation, String> PATCH_KEYS = Keys.patches();
	/** Settings keys for each herb location: on/off, herb, allotments. */
	Map<HerbLocation, String> HERB_ENABLED_KEYS = Keys.herb("herbPatch");
	Map<HerbLocation, String> HERB_CHOICE_KEYS = Keys.herb("herb");
	Map<HerbLocation, String> ALLOTMENT_KEYS = Keys.herb("allotments");

	final class Keys
	{
		private Keys()
		{
		}

		static Map<PatchLocation, String> patches()
		{
			Map<PatchLocation, String> m = new EnumMap<>(PatchLocation.class);
			m.put(PatchLocation.TREE_FARMING_GUILD, "treeFarmingGuild");
			m.put(PatchLocation.TREE_GNOME_STRONGHOLD, "treeGnomeStronghold");
			m.put(PatchLocation.TREE_FALADOR, "treeFalador");
			m.put(PatchLocation.TREE_TAVERLEY, "treeTaverley");
			m.put(PatchLocation.TREE_VARROCK, "treeVarrock");
			m.put(PatchLocation.TREE_LUMBRIDGE, "treeLumbridge");
			m.put(PatchLocation.TREE_NEMUS_RETREAT, "treeNemusRetreat");
			m.put(PatchLocation.FRUIT_FARMING_GUILD, "fruitFarmingGuild");
			m.put(PatchLocation.FRUIT_GNOME_STRONGHOLD, "fruitGnomeStronghold");
			m.put(PatchLocation.FRUIT_TREE_GNOME_VILLAGE, "fruitTreeGnomeVillage");
			m.put(PatchLocation.FRUIT_CATHERBY, "fruitCatherby");
			m.put(PatchLocation.FRUIT_BRIMHAVEN, "fruitBrimhaven");
			m.put(PatchLocation.FRUIT_KASTORI, "fruitKastori");
			m.put(PatchLocation.FRUIT_LLETYA, "fruitLletya");
			m.put(PatchLocation.CALQUAT_TAI_BWO_WANNAI, "calquatTaiBwoWannai");
			m.put(PatchLocation.CALQUAT_KASTORI, "calquatKastori");
			m.put(PatchLocation.CALQUAT_SUMMER_SHORE, "calquatSummerShore");
			m.put(PatchLocation.CELASTRUS_FARMING_GUILD, "celastrusFarmingGuild");
			m.put(PatchLocation.REDWOOD_FARMING_GUILD, "redwoodFarmingGuild");
			m.put(PatchLocation.HESPORI_FARMING_GUILD, "hesporiFarmingGuild");
			m.put(PatchLocation.HARDWOOD_LOCUS_OASIS, "hardwoodLocusOasis");
			m.put(PatchLocation.HARDWOOD_ANGLERS_RETREAT, "hardwoodAnglersRetreat");
			m.put(PatchLocation.HARDWOOD_FOSSIL_ISLAND_EAST, "hardwoodFossilEast");
			m.put(PatchLocation.HARDWOOD_FOSSIL_ISLAND_MIDDLE, "hardwoodFossilMiddle");
			m.put(PatchLocation.HARDWOOD_FOSSIL_ISLAND_WEST, "hardwoodFossilWest");
			m.put(PatchLocation.CRYSTAL_PRIFDDINAS, "crystalPrifddinas");
			return m;
		}

		static Map<HerbLocation, String> herb(String prefix)
		{
			Map<HerbLocation, String> m = new EnumMap<>(HerbLocation.class);
			m.put(HerbLocation.FARMING_GUILD, prefix + "FarmingGuild");
			m.put(HerbLocation.HOSIDIUS, prefix + "Hosidius");
			m.put(HerbLocation.ORTUS_FARM, prefix + "OrtusFarm");
			m.put(HerbLocation.CATHERBY, prefix + "Catherby");
			m.put(HerbLocation.ARDOUGNE, prefix + "Ardougne");
			m.put(HerbLocation.FALADOR, prefix + "Falador");
			m.put(HerbLocation.PORT_PHASMATYS, prefix + "PortPhasmatys");
			m.put(HerbLocation.HARMONY_ISLAND, prefix + "HarmonyIsland");
			m.put(HerbLocation.TROLL_STRONGHOLD, prefix + "TrollStronghold");
			m.put(HerbLocation.WEISS, prefix + "Weiss");
			return m;
		}
	}

	/** Section keys; the titles and order are in {@link SettingsTab}. */
	String goalSection = "goalSection";

	String treeCropSection = "treeCropSection";

	String treePatchSection = "treePatchSection";

	String herbSection = "herbSection";

	String herbPatchSection = "herbPatchSection";

	String cactusSection = "cactusSection";

	enum CactusMode
	{
		PICK("Pick and leave it in"),
		REPLANT("Pick, dig up, replant");

		private final String label;

		CactusMode(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	@ConfigItem(keyName = "cactusAlKharid", name = "Al Kharid", description = "Include the Al Kharid cactus patch in herb runs", section = cactusSection, position = 80, hidden = true)
	default boolean cactusAlKharid()
	{
		return false;
	}

	@ConfigItem(keyName = "cactusFarmingGuild", name = "Farming Guild", description = "Include the Farming Guild cactus patch in herb runs", section = cactusSection, position = 81, hidden = true)
	default boolean cactusFarmingGuild()
	{
		return false;
	}

	@ConfigItem(keyName = "cactusCrop", name = "What you grow", description = "What you plant in your cactus patches. Potato cactus grows in about 70 minutes, cactus in about 9 hours", section = cactusSection, position = 82, hidden = true)
	default CactusType cactusCrop()
	{
		return CactusType.POTATO_CACTUS;
	}

	@ConfigItem(keyName = "cactusMode", name = "When it's grown", description = "A cactus grows back after you pick it, so you can leave it in, or dig it up and replant it for the XP", section = cactusSection, position = 83, hidden = true)
	default CactusMode cactusMode()
	{
		return CactusMode.PICK;
	}

	@ConfigItem(keyName = "payForCactus", name = "Pay to protect cactus patches", description = "Adds a payment step when you plant one, and the payment to bring with you", section = cactusSection, position = 84, hidden = true)
	default boolean payForCactus()
	{
		return false;
	}

	String overlaySection = "overlaySection";

	String colourSection = "colourSection";

	String debugSection = "debugSection";

	@ConfigItem(keyName = "goalType", name = "Goal type", description = "Aim for a Farming level or a set amount of XP", section = goalSection, position = 1, hidden = true)
	default GoalType goalType()
	{
		return GoalType.LEVEL;
	}

	@Range(min = 2, max = 99)
	@ConfigItem(keyName = "goalLevel", name = "Goal level", description = "Your target level, if you picked a level goal", section = goalSection, position = 2, hidden = true)
	default int goalLevel()
	{
		return 99;
	}

	@Range(min = 1, max = 200_000_000)
	@ConfigItem(keyName = "goalXp", name = "Goal XP", description = "Your target XP, if you picked an XP goal (up to 200,000,000; level 99 is 13,034,431)", section = goalSection, position = 3, hidden = true)
	default int goalXp()
	{
		return 13_034_431;
	}

	@Range(min = 1, max = 4)
	@ConfigItem(keyName = "runsPerDay", name = "Tree runs per day", description = "How many tree runs you do each day", section = goalSection, position = 4, hidden = true)
	default int runsPerDay()
	{
		return 1;
	}

	@Range(min = 0, max = 18)
	@ConfigItem(keyName = "herbRunsPerDay", name = "Herb runs per day", description = "How many herb runs you do each day. They count toward your goal date. Use 0 to leave herbs out", section = goalSection, position = 5, hidden = true)
	default int herbRunsPerDay()
	{
		return 0;
	}

	@Range(min = 1, max = 20)
	@ConfigItem(keyName = "averageOver", name = "Runs to average", description = "How many of your recent tree runs the XP per run is averaged over", section = goalSection, position = 6, hidden = true)
	default int averageOver()
	{
		return 5;
	}

	@ConfigItem(keyName = "treeCrop", name = "Tree patches", description = "What you plant in tree patches", section = treeCropSection, position = 7, hidden = true)
	default CropChoices.Tree treeCrop()
	{
		return CropChoices.Tree.YEW;
	}

	@ConfigItem(keyName = "fruitCrop", name = "Fruit tree patches", description = "What you plant in fruit tree patches", section = treeCropSection, position = 8, hidden = true)
	default CropChoices.Fruit fruitCrop()
	{
		return CropChoices.Fruit.PAPAYA;
	}

	@ConfigItem(keyName = "hardwoodCrop", name = "Hardwood patches", description = "What you plant in hardwood patches", section = treeCropSection, position = 9, hidden = true)
	default CropChoices.Hardwood hardwoodCrop()
	{
		return CropChoices.Hardwood.IRONWOOD;
	}

	@ConfigItem(keyName = "farmingContract", name = "Follow my Farming Guild contract", description = "When you have a Farming Guild contract, the Guild patch of that type plants the contract's crop instead of your usual choice, and the run adds its sapling and payment to what you need", section = treeCropSection, position = 10, hidden = true)
	default boolean farmingContract()
	{
		return false;
	}

	@ConfigItem(keyName = "treeFarmingGuild", name = "Tree: Farming Guild", description = "Include this patch in your tree runs", section = treePatchSection, position = 10, hidden = true)
	default boolean treeFarmingGuild()
	{
		return true;
	}

	@ConfigItem(keyName = "treeGnomeStronghold", name = "Tree: Gnome Stronghold", description = "Include this patch in your tree runs", section = treePatchSection, position = 11, hidden = true)
	default boolean treeGnomeStronghold()
	{
		return true;
	}

	@ConfigItem(keyName = "treeFalador", name = "Tree: Falador Park", description = "Include this patch in your tree runs", section = treePatchSection, position = 12, hidden = true)
	default boolean treeFalador()
	{
		return true;
	}

	@ConfigItem(keyName = "treeTaverley", name = "Tree: Taverley", description = "Include this patch in your tree runs", section = treePatchSection, position = 13, hidden = true)
	default boolean treeTaverley()
	{
		return true;
	}

	@ConfigItem(keyName = "treeVarrock", name = "Tree: Varrock Castle", description = "Include this patch in your tree runs", section = treePatchSection, position = 14, hidden = true)
	default boolean treeVarrock()
	{
		return true;
	}

	@ConfigItem(keyName = "treeLumbridge", name = "Tree: Lumbridge", description = "Include this patch in your tree runs", section = treePatchSection, position = 15, hidden = true)
	default boolean treeLumbridge()
	{
		return true;
	}

	@ConfigItem(keyName = "treeNemusRetreat", name = "Tree: Nemus Retreat", description = "Include this patch in your tree runs", section = treePatchSection, position = 16, hidden = true)
	default boolean treeNemusRetreat()
	{
		return true;
	}

	@ConfigItem(keyName = "fruitFarmingGuild", name = "Fruit: Farming Guild", description = "Include this patch in your tree runs", section = treePatchSection, position = 17, hidden = true)
	default boolean fruitFarmingGuild()
	{
		return true;
	}

	@ConfigItem(keyName = "fruitGnomeStronghold", name = "Fruit: Gnome Stronghold", description = "Include this patch in your tree runs", section = treePatchSection, position = 18, hidden = true)
	default boolean fruitGnomeStronghold()
	{
		return true;
	}

	@ConfigItem(keyName = "fruitTreeGnomeVillage", name = "Fruit: Tree Gnome Village", description = "Include this patch in your tree runs", section = treePatchSection, position = 19, hidden = true)
	default boolean fruitTreeGnomeVillage()
	{
		return true;
	}

	@ConfigItem(keyName = "fruitCatherby", name = "Fruit: Catherby", description = "Include this patch in your tree runs", section = treePatchSection, position = 20, hidden = true)
	default boolean fruitCatherby()
	{
		return true;
	}

	@ConfigItem(keyName = "fruitBrimhaven", name = "Fruit: Brimhaven", description = "Include this patch in your tree runs", section = treePatchSection, position = 21, hidden = true)
	default boolean fruitBrimhaven()
	{
		return true;
	}

	@ConfigItem(keyName = "fruitKastori", name = "Fruit: Kastori", description = "Include this patch in your tree runs", section = treePatchSection, position = 22, hidden = true)
	default boolean fruitKastori()
	{
		return true;
	}

	@ConfigItem(keyName = "fruitLletya", name = "Fruit: Lletya", description = "Include this patch in your tree runs", section = treePatchSection, position = 23, hidden = true)
	default boolean fruitLletya()
	{
		return true;
	}

	@ConfigItem(keyName = "calquatTaiBwoWannai", name = "Calquat: Tai Bwo Wannai", description = "Include this patch in your tree runs", section = treePatchSection, position = 24, hidden = true)
	default boolean calquatTaiBwoWannai()
	{
		return true;
	}

	@ConfigItem(keyName = "calquatKastori", name = "Calquat: Kastori", description = "Include this patch in your tree runs", section = treePatchSection, position = 25, hidden = true)
	default boolean calquatKastori()
	{
		return true;
	}

	@ConfigItem(keyName = "calquatSummerShore", name = "Calquat: The Summer Shore", description = "Include this patch in your tree runs", section = treePatchSection, position = 26, hidden = true)
	default boolean calquatSummerShore()
	{
		return true;
	}

	@ConfigItem(keyName = "celastrusFarmingGuild", name = "Celastrus: Farming Guild", description = "Include this patch in your tree runs", section = treePatchSection, position = 27, hidden = true)
	default boolean celastrusFarmingGuild()
	{
		return true;
	}

	@ConfigItem(keyName = "redwoodFarmingGuild", name = "Redwood: Farming Guild", description = "Include this patch in your tree runs", section = treePatchSection, position = 28, hidden = true)
	default boolean redwoodFarmingGuild()
	{
		return true;
	}

	@ConfigItem(keyName = "hesporiFarmingGuild", name = "Hespori: Farming Guild", description = "Include this patch in your tree runs", section = treePatchSection, position = 29, hidden = true)
	default boolean hesporiFarmingGuild()
	{
		return true;
	}

	@ConfigItem(keyName = "hardwoodLocusOasis", name = "Hardwood: Locus Oasis", description = "Include this patch in your tree runs", section = treePatchSection, position = 30, hidden = true)
	default boolean hardwoodLocusOasis()
	{
		return true;
	}

	@ConfigItem(keyName = "hardwoodAnglersRetreat", name = "Hardwood: Anglers' Retreat", description = "Include this patch in your tree runs", section = treePatchSection, position = 31, hidden = true)
	default boolean hardwoodAnglersRetreat()
	{
		return true;
	}

	@ConfigItem(keyName = "hardwoodFossilEast", name = "Hardwood: Fossil Island East", description = "Include this patch in your tree runs", section = treePatchSection, position = 32, hidden = true)
	default boolean hardwoodFossilEast()
	{
		return true;
	}

	@ConfigItem(keyName = "hardwoodFossilMiddle", name = "Hardwood: Fossil Island Middle", description = "Include this patch in your tree runs", section = treePatchSection, position = 33, hidden = true)
	default boolean hardwoodFossilMiddle()
	{
		return true;
	}

	@ConfigItem(keyName = "hardwoodFossilWest", name = "Hardwood: Fossil Island West", description = "Include this patch in your tree runs", section = treePatchSection, position = 34, hidden = true)
	default boolean hardwoodFossilWest()
	{
		return true;
	}

	@ConfigItem(keyName = "crystalPrifddinas", name = "Crystal tree: Prifddinas", description = "Include this patch in your tree runs", section = treePatchSection, position = 35, hidden = true)
	default boolean crystalPrifddinas()
	{
		return false;
	}

	@ConfigItem(keyName = "compost", name = "Compost", description = "What you compost herb and allotment patches with", section = herbSection, position = 36, hidden = true)
	default Compost compost()
	{
		return Compost.BOTTOMLESS;
	}

	@ConfigItem(keyName = "compostOrder", name = "Compost order", description = "Whether to compost a patch before or after you plant it", section = herbSection, position = 36, hidden = true)
	default CompostOrder compostOrder()
	{
		return CompostOrder.AFTER_PLANTING;
	}

	@ConfigItem(keyName = "ironmanSeeds", name = "Ignore seed costs (ironman)", description = "For accounts that can't buy seeds: profit only counts what you harvest, minus compost and payments. Applies to herb, allotment and tree runs", section = herbSection, position = 45, hidden = true)
	default boolean ironmanSeeds()
	{
		return false;
	}

	@ConfigItem(keyName = "magicSecateurs", name = "Magic secateurs", description = "Adds 10% to your herb estimates, and warns you if you've left them behind", section = herbSection, position = 37, hidden = true)
	default boolean magicSecateurs()
	{
		return true;
	}

	@ConfigItem(keyName = "farmingCape", name = "Farming cape", description = "Adds 5% to your herb estimates (it needs to be worn)", section = herbSection, position = 38, hidden = true)
	default boolean farmingCape()
	{
		return false;
	}

	@ConfigItem(keyName = "kandarinDiary", name = "Kandarin diary", description = "The extra herbs you get at Catherby", section = herbSection, position = 39, hidden = true)
	default KandarinDiary kandarinDiary()
	{
		return KandarinDiary.NONE;
	}

	@ConfigItem(keyName = "kourendHard", name = "Hard Kourend & Kebos diary", description = "Adds 5% to your herbs at Hosidius and the Farming Guild", section = herbSection, position = 40, hidden = true)
	default boolean kourendHard()
	{
		return false;
	}

	@ConfigItem(keyName = "allotmentCrop", name = "Allotment crop", description = "What you plant in the allotments you've switched on", section = herbSection, position = 41, hidden = true)
	default AllotmentType allotmentCrop()
	{
		return AllotmentType.SNAPE_GRASS;
	}

	@ConfigItem(keyName = "payForAllotments", name = "Pay to protect allotments", description = "Adds a payment step, and the payment to bring with you", section = herbSection, position = 42, hidden = true)
	default boolean payForAllotments()
	{
		return false;
	}

	@ConfigItem(keyName = "herbNotify", name = "Tell me when herbs are ready", description = "Pops up a RuneLite notification when all your herb patches should be ready", section = herbSection, position = 43, hidden = true)
	default boolean herbNotify()
	{
		return true;
	}

	@ConfigItem(keyName = "herbsOnTheWay", name = "Herbs on the way", description = "Adds the herb patches at the Farming Guild, Catherby and Falador to your tree run, so you can pick them on the way", section = herbSection, position = 44, hidden = true)
	default boolean herbsOnTheWay()
	{
		return false;
	}

	@ConfigItem(keyName = "herbPatchFarmingGuild", name = "Farming Guild: use", description = "Include the Farming Guild herb patch in herb runs", section = herbPatchSection, position = 45, hidden = true)
	default boolean herbPatchFarmingGuild()
	{
		return true;
	}

	@ConfigItem(keyName = "herbFarmingGuild", name = "Farming Guild: herb", description = "The herb you plant at Farming Guild", section = herbPatchSection, position = 46, hidden = true)
	default HerbType herbFarmingGuild()
	{
		return HerbType.RANARR;
	}

	@ConfigItem(keyName = "allotmentsFarmingGuild", name = "Farming Guild: allotments", description = "Also do the allotments at Farming Guild", section = herbPatchSection, position = 47, hidden = true)
	default boolean allotmentsFarmingGuild()
	{
		return false;
	}

	@ConfigItem(keyName = "herbPatchHosidius", name = "Hosidius: use", description = "Include the Hosidius herb patch in herb runs", section = herbPatchSection, position = 48, hidden = true)
	default boolean herbPatchHosidius()
	{
		return true;
	}

	@ConfigItem(keyName = "herbHosidius", name = "Hosidius: herb", description = "The herb you plant at Hosidius", section = herbPatchSection, position = 49, hidden = true)
	default HerbType herbHosidius()
	{
		return HerbType.RANARR;
	}

	@ConfigItem(keyName = "allotmentsHosidius", name = "Hosidius: allotments", description = "Also do the allotments at Hosidius", section = herbPatchSection, position = 50, hidden = true)
	default boolean allotmentsHosidius()
	{
		return false;
	}

	@ConfigItem(keyName = "herbPatchOrtusFarm", name = "Ortus Farm: use", description = "Include the Ortus Farm herb patch in herb runs", section = herbPatchSection, position = 51, hidden = true)
	default boolean herbPatchOrtusFarm()
	{
		return true;
	}

	@ConfigItem(keyName = "herbOrtusFarm", name = "Ortus Farm: herb", description = "The herb you plant at Ortus Farm", section = herbPatchSection, position = 52, hidden = true)
	default HerbType herbOrtusFarm()
	{
		return HerbType.RANARR;
	}

	@ConfigItem(keyName = "allotmentsOrtusFarm", name = "Ortus Farm: allotments", description = "Also do the allotments at Ortus Farm", section = herbPatchSection, position = 53, hidden = true)
	default boolean allotmentsOrtusFarm()
	{
		return false;
	}

	@ConfigItem(keyName = "herbPatchCatherby", name = "Catherby: use", description = "Include the Catherby herb patch in herb runs", section = herbPatchSection, position = 54, hidden = true)
	default boolean herbPatchCatherby()
	{
		return true;
	}

	@ConfigItem(keyName = "herbCatherby", name = "Catherby: herb", description = "The herb you plant at Catherby", section = herbPatchSection, position = 55, hidden = true)
	default HerbType herbCatherby()
	{
		return HerbType.RANARR;
	}

	@ConfigItem(keyName = "allotmentsCatherby", name = "Catherby: allotments", description = "Also do the allotments at Catherby", section = herbPatchSection, position = 56, hidden = true)
	default boolean allotmentsCatherby()
	{
		return false;
	}

	@ConfigItem(keyName = "herbPatchArdougne", name = "Ardougne: use", description = "Include the Ardougne herb patch in herb runs", section = herbPatchSection, position = 57, hidden = true)
	default boolean herbPatchArdougne()
	{
		return true;
	}

	@ConfigItem(keyName = "herbArdougne", name = "Ardougne: herb", description = "The herb you plant at Ardougne", section = herbPatchSection, position = 58, hidden = true)
	default HerbType herbArdougne()
	{
		return HerbType.RANARR;
	}

	@ConfigItem(keyName = "allotmentsArdougne", name = "Ardougne: allotments", description = "Also do the allotments at Ardougne", section = herbPatchSection, position = 59, hidden = true)
	default boolean allotmentsArdougne()
	{
		return false;
	}

	@ConfigItem(keyName = "herbPatchFalador", name = "Falador: use", description = "Include the Falador herb patch in herb runs", section = herbPatchSection, position = 60, hidden = true)
	default boolean herbPatchFalador()
	{
		return true;
	}

	@ConfigItem(keyName = "herbFalador", name = "Falador: herb", description = "The herb you plant at Falador", section = herbPatchSection, position = 61, hidden = true)
	default HerbType herbFalador()
	{
		return HerbType.RANARR;
	}

	@ConfigItem(keyName = "allotmentsFalador", name = "Falador: allotments", description = "Also do the allotments at Falador", section = herbPatchSection, position = 62, hidden = true)
	default boolean allotmentsFalador()
	{
		return false;
	}

	@ConfigItem(keyName = "herbPatchPortPhasmatys", name = "Port Phasmatys: use", description = "Include the Port Phasmatys herb patch in herb runs", section = herbPatchSection, position = 63, hidden = true)
	default boolean herbPatchPortPhasmatys()
	{
		return true;
	}

	@ConfigItem(keyName = "herbPortPhasmatys", name = "Port Phasmatys: herb", description = "The herb you plant at Port Phasmatys", section = herbPatchSection, position = 64, hidden = true)
	default HerbType herbPortPhasmatys()
	{
		return HerbType.RANARR;
	}

	@ConfigItem(keyName = "allotmentsPortPhasmatys", name = "Port Phasmatys: allotments", description = "Also do the allotments at Port Phasmatys", section = herbPatchSection, position = 65, hidden = true)
	default boolean allotmentsPortPhasmatys()
	{
		return false;
	}

	@ConfigItem(keyName = "herbPatchHarmonyIsland", name = "Harmony Island: use", description = "Include the Harmony Island herb patch in herb runs", section = herbPatchSection, position = 66, hidden = true)
	default boolean herbPatchHarmonyIsland()
	{
		return false;
	}

	@ConfigItem(keyName = "herbHarmonyIsland", name = "Harmony Island: herb", description = "The herb you plant at Harmony Island", section = herbPatchSection, position = 67, hidden = true)
	default HerbType herbHarmonyIsland()
	{
		return HerbType.RANARR;
	}

	@ConfigItem(keyName = "allotmentsHarmonyIsland", name = "Harmony Island: allotments", description = "Also do the allotments at Harmony Island", section = herbPatchSection, position = 68, hidden = true)
	default boolean allotmentsHarmonyIsland()
	{
		return false;
	}

	@ConfigItem(keyName = "herbPatchTrollStronghold", name = "Troll Stronghold: use", description = "Include the Troll Stronghold herb patch in herb runs", section = herbPatchSection, position = 69, hidden = true)
	default boolean herbPatchTrollStronghold()
	{
		return true;
	}

	@ConfigItem(keyName = "herbTrollStronghold", name = "Troll Stronghold: herb", description = "The herb you plant at Troll Stronghold", section = herbPatchSection, position = 70, hidden = true)
	default HerbType herbTrollStronghold()
	{
		return HerbType.RANARR;
	}

	@ConfigItem(keyName = "herbPatchWeiss", name = "Weiss: use", description = "Include the Weiss herb patch in herb runs", section = herbPatchSection, position = 71, hidden = true)
	default boolean herbPatchWeiss()
	{
		return true;
	}

	@ConfigItem(keyName = "herbWeiss", name = "Weiss: herb", description = "The herb you plant at Weiss", section = herbPatchSection, position = 72, hidden = true)
	default HerbType herbWeiss()
	{
		return HerbType.RANARR;
	}

	@ConfigItem(keyName = "showOverlay", name = "Show checklist overlay", description = "Shows your current stop and its patches in the game", section = overlaySection, position = 73, hidden = true)
	default boolean showOverlay()
	{
		return true;
	}

	@ConfigItem(keyName = "overlayOnlyDuringRun", name = "Only during a run", description = "Hides the overlay when you're not on a run", section = overlaySection, position = 74, hidden = true)
	default boolean overlayOnlyDuringRun()
	{
		return false;
	}

	@ConfigItem(keyName = "highlightPatches", name = "Highlight patches", description = "Outlines the patches you still need to do and fills composted ones green. Trees have their own colours, other patches are yellow", section = overlaySection, position = 75, hidden = true)
	default boolean highlightPatches()
	{
		return true;
	}

	@ConfigItem(keyName = "highlightGardeners", name = "Highlight unpaid gardeners", description = "Outlines the gardener of any patch you've planted but not paid for yet", section = overlaySection, position = 76, hidden = true)
	default boolean highlightGardeners()
	{
		return true;
	}

	@ConfigItem(keyName = "hintArrow", name = "Hint arrow to next patch", description = "Points the game's hint arrow at your next tree patch", section = overlaySection, position = 77, hidden = true)
	default boolean hintArrow()
	{
		return false;
	}

	@ConfigItem(keyName = "outlineSaplings", name = "Outline saplings by patch type", description = "Outlines each sapling in your inventory in the colour of the patch it goes in. Patch outlines use the same colours", section = overlaySection, position = 78, hidden = true)
	default boolean outlineSaplings()
	{
		return true;
	}

	@ConfigItem(keyName = "colourTree", name = "Tree patch", description = "Oak, willow, maple, yew and magic", section = colourSection, position = 1, hidden = true)
	default Color colourTree()
	{
		return new Color(0x6C, 0xC2, 0x4A);
	}

	@ConfigItem(keyName = "colourFruit", name = "Fruit tree patch", description = "Apple to dragonfruit", section = colourSection, position = 2, hidden = true)
	default Color colourFruit()
	{
		return new Color(0xF0, 0xA0, 0x30);
	}

	@ConfigItem(keyName = "colourHardwood", name = "Hardwood patch", description = "Teak, mahogany, camphor, ironwood and rosewood", section = colourSection, position = 3, hidden = true)
	default Color colourHardwood()
	{
		return new Color(0xC9, 0x8A, 0x4B);
	}

	@ConfigItem(keyName = "colourCalquat", name = "Calquat patch", description = "Calquat", section = colourSection, position = 4, hidden = true)
	default Color colourCalquat()
	{
		return new Color(0xB0, 0x7C, 0xF0);
	}

	@ConfigItem(keyName = "colourCelastrus", name = "Celastrus patch", description = "Celastrus", section = colourSection, position = 5, hidden = true)
	default Color colourCelastrus()
	{
		return new Color(0x4C, 0xC9, 0xD9);
	}

	@ConfigItem(keyName = "colourRedwood", name = "Redwood patch", description = "Redwood", section = colourSection, position = 6, hidden = true)
	default Color colourRedwood()
	{
		return new Color(0xE0, 0x60, 0x5A);
	}

	@ConfigItem(keyName = "colourCrystal", name = "Crystal tree patch", description = "Crystal tree", section = colourSection, position = 7, hidden = true)
	default Color colourCrystal()
	{
		return new Color(0xE8, 0xE8, 0xE8);
	}

	@ConfigItem(keyName = "colourHespori", name = "Hespori patch", description = "The Hespori seed and patch", section = colourSection, position = 8, hidden = true)
	default Color colourHespori()
	{
		return new Color(0xFF, 0x5F, 0xB8);
	}

	@ConfigItem(keyName = "debugLog", name = "Debug log", description = "Writes what the plugin sees to RuneLite's client.log (lines starting with [Tree Running]), to help track down problems", section = debugSection, position = 78, hidden = true)
	default boolean debugLog()
	{
		return false;
	}

	/** The only item RuneLite's menu shows. */
	@ConfigItem(keyName = "settingsMoved", name = "Settings have moved", description = "Open the Tree Running panel in the side bar, then click the gear tab", position = 0)
	default String settingsMoved()
	{
		return "Open the Tree Running panel in the side bar, then click the gear tab";
	}

	@ConfigItem(keyName = "bankFilter", name = "bankFilter", description = "", hidden = true)
	default BankFilter bankFilter()
	{
		return BankFilter.OFF;
	}

	@ConfigItem(keyName = "herbPriority", name = "herbPriority", description = "", hidden = true)
	default String herbPriority()
	{
		return "";
	}

	@ConfigItem(keyName = "herbOrder", name = "herbOrder", description = "", hidden = true)
	default String herbOrder()
	{
		return "[]";
	}

	@ConfigItem(keyName = "stopOrder", name = "stopOrder", description = "", hidden = true)
	default String stopOrder()
	{
		return "[]";
	}

	@ConfigItem(keyName = "patchOrder", name = "patchOrder", description = "", hidden = true)
	default String patchOrder()
	{
		return "{}";
	}

	@ConfigItem(keyName = "travelText", name = "travelText", description = "", hidden = true)
	default String travelText()
	{
		return "{}";
	}

	@ConfigItem(keyName = "bankStops", name = "bankStops", description = "", hidden = true)
	default String bankStops()
	{
		return "[]";
	}

	String tabsSection = "tabsSection";

	@ConfigItem(keyName = "showXpTab", name = "XP", description = "Show the XP tab", section = tabsSection, position = 120, hidden = true)
	default boolean showXpTab()
	{
		return true;
	}

	@ConfigItem(keyName = "showTreesTab", name = "Trees", description = "Show the Trees tab", section = tabsSection, position = 121, hidden = true)
	default boolean showTreesTab()
	{
		return true;
	}

	@ConfigItem(keyName = "showHerbsTab", name = "Herbs", description = "Show the Herbs tab", section = tabsSection, position = 122, hidden = true)
	default boolean showHerbsTab()
	{
		return true;
	}

	@ConfigItem(keyName = "showSuppliesTab", name = "Supplies", description = "Show the Supplies tab", section = tabsSection, position = 123, hidden = true)
	default boolean showSuppliesTab()
	{
		return true;
	}

	@ConfigItem(keyName = "showContractsTab", name = "Contracts", description = "Show the Contracts tab", section = tabsSection, position = 124, hidden = true)
	default boolean showContractsTab()
	{
		return true;
	}

}
