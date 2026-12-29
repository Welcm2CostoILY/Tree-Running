package com.treerunning;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.google.inject.Provides;
import com.treerunning.core.ActionMatcher;
import com.treerunning.core.BankStop;
import com.treerunning.core.HerbPlanner;
import com.treerunning.core.HerbPriority;
import com.treerunning.core.HerbSettings;
import com.treerunning.core.HerbTask;
import com.treerunning.core.InventoryFit;
import com.treerunning.core.ItemTally;
import com.treerunning.core.SeedStock;
import com.treerunning.core.PlanSettings;
import com.treerunning.core.Route;
import com.treerunning.core.RouteItem;
import com.treerunning.core.HerbOrder;
import com.treerunning.core.RouteOrder;
import com.treerunning.core.RunNeeds;
import com.treerunning.core.RunPlanner;
import com.treerunning.core.RunRecord;
import com.treerunning.core.RunTask;
import com.treerunning.core.SeenPatch;
import com.treerunning.core.SupplyCalculator;
import com.treerunning.core.TickClock;
import com.treerunning.core.XpProjection;
import com.treerunning.core.XpTable;
import com.treerunning.data.AllotmentType;
import com.treerunning.data.CactusType;
import com.treerunning.data.Compost;
import com.treerunning.data.CropType;
import com.treerunning.core.ContractBook;
import com.treerunning.data.ContractCrop;
import com.treerunning.data.FarmingContract;
import com.treerunning.data.GuildPatch;
import com.treerunning.data.HerbLocation;
import com.treerunning.data.HerbType;
import com.treerunning.data.PatchCondition;
import com.treerunning.data.PatchLocation;
import com.treerunning.data.PatchKind;
import com.treerunning.data.PatchReading;
import com.treerunning.data.PatchType;
import com.treerunning.data.RouteStep;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.function.ToIntFunction;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GroundObject;
import net.runelite.api.TileObject;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.NPC;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GroundObjectDespawned;
import net.runelite.api.events.GroundObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetModelType;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemVariationMapping;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDependency;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.banktags.BankTagsPlugin;
import net.runelite.client.plugins.banktags.BankTagsService;
import net.runelite.client.plugins.banktags.TagManager;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;

@Slf4j
@PluginDescriptor(
	name = "Tree Running",
	description = "XP countdown, tree and herb run checklists with bank stops, profit, and a supply tracker with GE prices",
	tags = {"farming", "tree", "herb", "run", "99", "checklist", "hespori", "allotment", "profit"}
)
@PluginDependency(BankTagsPlugin.class)
public class TreeRunningPlugin extends Plugin
{
	private static final String STATE_KEY = "state";
	/** XP this many ticks before the first patch counts toward the run (a check-health just before planting). */
	private static final int RUN_START_LOOKBACK_TICKS = 20;
	/** A sapling leaving the inventory counts as planted if Farming XP arrives within this many ticks. */
	/** A patch's varbit changing within this many ticks of a planting ties the planting to that patch. */
	private static final int PATCH_MATCH_TICKS = 3;
	/** Farming XP up to this long after the last patch still counts toward the run (planting, paying). */
	private static final long RUN_XP_TAIL_MS = 5 * 60_000L;
	/** A herb run with nothing done for this long is finished for you. */
	private static final long HERB_RUN_STALE_MS = 2 * 3_600_000L;
	/** A compost message ties to the patch you used the compost on this many ticks before. */
	private static final int COMPOST_MATCH_TICKS = 10;
	/** Patch changes this soon after arriving are the area's varbits catching up. */
	private static final int ARRIVAL_SETTLE_TICKS = 2;
	/** Ticks after logging in before the contract varbits are trusted. */
	private static final int CONTRACT_SETTLE_TICKS = 3;
	/** How long after "Take" on a seed pack the seeds may take to arrive. */
	private static final int SEED_PACK_TICKS = 10;
	/** More Farming XP than any one action gives (a redwood check-health is about 22,500). */
	private static final int MAX_ACTION_XP = 40_000;
	/** No single XP drop picks more herbs than this. */
	private static final int MAX_PICKS_PER_DROP = 3;

	/** Herb travel notes are saved beside the tree-stop ones, under this prefix. */
	private static final String HERB_TRAVEL_PREFIX = "HERB_";
	static final String TREE_TAG = "tree running: tree run";
	static final String HERB_TAG = "tree running: herb run";

	/** What a gardener says when you pay them (RuneLite's Time Tracking, PaymentTracker). */
	private static final Set<String> PAYMENT_TEXT = new HashSet<>(java.util.Arrays.asList(
		"That'll do nicely, sir. Leave it with me - I'll make sure<br>that patch grows for you.",
		"That'll do nicely, madam. Leave it with me - I'll make<br>sure that patch grows for you.",
		"That'll do nicely. Leave it with me - I'll make sure that<br>patch grows for you.",
		"That'll do nicely, iknami. Leave it with me - I'll make<br>sure that patch grows for you.",
		"Alright, leave it with me. I'll look after that nursery for<br>you."));
	private static final String FALADOR_DIARY_TEXT = "The gardener protects your tree for you, free of charge, as a token "
		+ "of gratitude for completing the Falador elite diary.";
	/** "You treat the herb patch with ultracompost." (RuneLite's Time Tracking, CompostTracker). */
	private static final Pattern COMPOST_USED = Pattern.compile("You treat the (.+) with (ultra|super|)compost\\.");

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private TreeRunningConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private ItemManager itemManager;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private TreeRunningOverlay overlay;

	@Inject
	private PatchHighlightOverlay highlightOverlay;

	@Inject
	private SaplingOutlineOverlay saplingOverlay;

	@Inject
	private Notifier notifier;

	@Inject
	private BankTagsService bankTagsService;

	@Inject
	private TagManager tagManager;

	@Inject
	private Gson gson;

	private TreeRunningPanel panel;
	private NavigationButton navButton;
	private final DebugLog debug = new DebugLog();

	private RunState state = new RunState();
	private volatile List<BankStop> bankStops = Collections.emptyList();
	private volatile RouteOrder routeOrder = RouteOrder.defaults();
	private volatile HerbOrder herbOrder = HerbOrder.defaults();
	/** The saved herb lists, or null if you haven't changed them. */
	private volatile HerbPriority herbPriority;
	private volatile Map<RouteStep, String> travelNotes = Collections.emptyMap();
	private volatile Map<HerbLocation, String> herbTravelNotes = Collections.emptyMap();
	private String lastMatch;
	private String herbLastMatch;
	private volatile PanelData data = PanelData.EMPTY;

	private final Map<Integer, CropType> plantedItemToCrop = new HashMap<>();
	private final Set<Integer> trackedItems = new HashSet<>();
	private final Set<Integer> produceItems = new HashSet<>();
	/** Produce of the crops on the tree run (papaya fruit, celastrus bark...), so payments bought aren't counted. */
	private Set<Integer> runProduce = Collections.emptySet();

	private Map<Integer, Integer> inventory = new HashMap<>();
	private Map<Integer, Integer> equipment = new HashMap<>();
	private int lastXp = -1;
	private int lastXpGainTick = -100;
	private final Deque<int[]> recentXpGains = new ArrayDeque<>(); // {tick, delta}
	/** Farming XP drops still waiting to be matched: {tick, delta}. */
	private final List<int[]> pendingActions = new ArrayList<>();
	private final Deque<ActionMatcher.Change> recentPatchChanges = new ArrayDeque<>();
	/** The reading before and after each patch's latest change, for telling a plant from a rake. */
	private final Map<String, PatchReading[]> lastTransition = new HashMap<>();
	private final Map<String, PatchReading> currentReading = new HashMap<>();
	private final Map<String, Integer> lastValue = new HashMap<>();
	private final Map<String, Integer> arrivedAt = new HashMap<>();
	private int lastCompostTick = -100;
	private String compostTarget;
	private int compostTargetTick = -100;
	/** Which patch was picked in the gardener's dialogue (RuneLite's PaymentTracker), or -1. */
	private int lastSelectedOption = -1;
	/** The tick spines or potato cacti last landed in your inventory, so their XP is matched to them. */
	private int lastCactusPickTick = -10;

	/** Patch objects and gardeners in the loaded scene, for highlighting. */
	private final Map<String, GameObject> patchObjects = new HashMap<>();
	/** Every object each patch is made of (an allotment is several), for filling composted patches. */
	private final Map<String, Set<TileObject>> patchPieces = new HashMap<>();
	private final Map<Integer, NPC> gardeners = new HashMap<>();
	private Set<Integer> gardenerIds = Collections.emptySet();
	private WorldPoint ourHintArrow;

	private volatile Set<Integer> treeTagItems = Collections.emptySet();
	private volatile Set<Integer> herbTagItems = Collections.emptySet();
	/** The tree, fruit tree, redwood or celastrus your Farming Guild contract asks for, or null. */
	private volatile CropType contractTree;
	/** The herb your Farming Guild contract asks for, or null. */
	private volatile HerbType contractHerb;
	private int ticksLoggedIn;
	/** The tick you got to the Farming Guild, or -1 if you're not there. */
	private int guildSince = -1;
	private final Set<Integer> contractHarvestItems = new HashSet<>();
	/** The inventory and seed box when you pressed Take on a seed pack, or null. */
	private Map<Integer, Integer> seedPackInventory;
	private Map<Integer, Integer> seedPackBox;
	private int seedPackTick;
	/** The bank interface opened and the filter hasn't been applied to it yet. */
	private boolean bankFilterPending;

	@Provides
	TreeRunningConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(TreeRunningConfig.class);
	}

	@Override
	protected void startUp()
	{
		for (CropType crop : CropType.values())
		{
			plantedItemToCrop.put(crop.getPlantedItem().getId(), crop);
			for (int id : crop.getStockItemIds())
			{
				if (id >= 0)
				{
					trackedItems.add(id);
				}
			}
			if (crop.getPayment() != null)
			{
				trackedItems.add(crop.getPayment().getId());
			}
			if (crop.getHarvestItem() != null)
			{
				produceItems.add(crop.getHarvestItem().getId());
				trackedItems.add(crop.getHarvestItem().getId());
			}
		}
		for (ContractCrop crop : ContractCrop.all())
		{
			if (crop.getHarvestId() >= 0)
			{
				contractHarvestItems.add(crop.getHarvestId());
				trackedItems.add(crop.getHarvestId());
			}
			if (crop.getPaymentQuantity() > 0)
			{
				trackedItems.add(crop.getPaymentId());
			}
		}
		for (HerbType herb : HerbType.values())
		{
			trackedItems.add(herb.getSeedId());
		}
		for (AllotmentType crop : AllotmentType.values())
		{
			trackedItems.add(crop.getSeedId());
			trackedItems.add(crop.getPaymentId());
		}
		for (CactusType crop : CactusType.values())
		{
			trackedItems.add(crop.getSeedId());
			trackedItems.add(crop.getPaymentId());
		}
		for (CactusType crop : CactusType.values())
		{
			trackedItems.add(crop.getProduceId());
		}
		trackedItems.add(ItemID.BUCKET_ULTRACOMPOST);
		trackedItems.add(ItemID.BUCKET_SUPERCOMPOST);
		trackedItems.add(ItemID.BUCKET_COMPOST);
		trackedItems.add(ItemID.FAIRY_ENCHANTED_SECATEURS);
		trackedItems.add(ItemID.BOTTOMLESS_COMPOST_BUCKET_FILLED);
		trackedItems.add(ItemID.BOTTOMLESS_COMPOST_BUCKET);

		Set<Integer> ids = new HashSet<>();
		for (TrackedPatch p : TrackedPatch.ALL)
		{
			if (p.gardener >= 0)
			{
				ids.add(p.gardener);
			}
		}
		gardenerIds = ids;

		debug.setEnabled(config.debugLog());
		loadBankStops();
		loadRouteOrder();
		loadHerbOrder();
		loadHerbPriority();
		loadTravelNotes();
		// Bank items can be placeholders or other forms of an item, so compare canonical IDs.
		tagManager.registerTag(TREE_TAG, id -> id >= 0 && (treeTagItems.contains(id) || treeTagItems.contains(itemManager.canonicalize(id))));
		tagManager.registerTag(HERB_TAG, id -> id >= 0 && (herbTagItems.contains(id) || herbTagItems.contains(itemManager.canonicalize(id))));

		panel = new TreeRunningPanel(this);
		loadTabs();
		SwingUtilities.invokeLater(() ->
		{
			panel.buildSettings(config, this::setSetting);
			panel.loadRouteEditor();
		});
		navButton = NavigationButton.builder()
			.tooltip("Tree Running")
			.icon(ImageUtil.loadImageResource(TreeRunningPlugin.class, "panel_icon.png"))
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		overlayManager.add(overlay);
		overlayManager.add(highlightOverlay);
		overlayManager.add(saplingOverlay);

		clientThread.invokeLater(() ->
		{
			loadState();
			int xp = client.getGameState() == GameState.LOGGED_IN ? client.getSkillExperience(Skill.FARMING) : 0;
			lastXp = xp > 0 ? xp : -1;
			refresh();
		});
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		overlayManager.remove(highlightOverlay);
		overlayManager.remove(saplingOverlay);
		clientToolbar.removeNavigation(navButton);
		clientThread.invokeLater(() ->
		{
			clearOurHintArrow();
			String active = bankTagsService.getActiveTag();
			if (TREE_TAG.equals(active) || HERB_TAG.equals(active))
			{
				bankTagsService.closeBankTag();
			}
		});
		tagManager.unregisterTag(TREE_TAG);
		tagManager.unregisterTag(HERB_TAG);
		plantedItemToCrop.clear();
		trackedItems.clear();
		produceItems.clear();
		contractHarvestItems.clear();
		seedPackInventory = null;
		guildSince = -1;
		ticksLoggedIn = 0;
		pendingActions.clear();
		recentXpGains.clear();
		recentPatchChanges.clear();
		lastTransition.clear();
		currentReading.clear();
		lastValue.clear();
		patchObjects.clear();
		gardeners.clear();
		inventory = new HashMap<>();
		equipment = new HashMap<>();
		data = PanelData.EMPTY;
		debug.shutDown();
	}

	private void loadTabs()
	{
		Set<String> shown = new HashSet<>();
		if (config.showXpTab())
		{
			shown.add(TabBar.XP);
		}
		if (config.showTreesTab())
		{
			shown.add(TabBar.TREES);
		}
		if (config.showHerbsTab())
		{
			shown.add(TabBar.HERBS);
		}
		if (config.showSuppliesTab())
		{
			shown.add(TabBar.SUPPLIES);
		}
		if (config.showContractsTab())
		{
			shown.add(TabBar.CONTRACTS);
		}
		if (panel != null)
		{
			SwingUtilities.invokeLater(() -> panel.showTabs(shown));
		}
	}

	PanelData getData()
	{
		return data;
	}

	TreeRunningConfig getConfig()
	{
		return config;
	}

	/** The crop whose sapling (or seed, for Hespori) this item is, or null. */
	CropType cropForPlantedItem(int itemId)
	{
		return plantedItemToCrop.get(itemId);
	}

	/** The colour chosen in the settings for a kind of patch, used for its saplings and its patch outlines. */
	java.awt.Color colourFor(PatchType type)
	{
		switch (type)
		{
			case FRUIT_TREE:
				return config.colourFruit();
			case HARDWOOD:
				return config.colourHardwood();
			case CALQUAT:
				return config.colourCalquat();
			case CELASTRUS:
				return config.colourCelastrus();
			case REDWOOD:
				return config.colourRedwood();
			case CRYSTAL:
				return config.colourCrystal();
			case HESPORI:
				return config.colourHespori();
			default:
				return config.colourTree();
		}
	}

	Map<String, Set<TileObject>> getPatchPieces()
	{
		return patchPieces;
	}

	/** Patch objects in the scene by patch key; read by the highlight overlay on the client thread. */
	Map<String, GameObject> getPatchObjects()
	{
		return patchObjects;
	}

	/** Gardener NPCs in the scene by NPC ID; read by the highlight overlay on the client thread. */
	Map<Integer, NPC> getGardeners()
	{
		return gardeners;
	}

	// ------------------------------------------------------------------ events

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		ticksLoggedIn = 0;
		loadState();
		refresh();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOADING || event.getGameState() == GameState.LOGIN_SCREEN)
		{
			patchObjects.clear();
			patchPieces.clear();
			gardeners.clear();
			currentReading.clear();
			lastValue.clear();
			arrivedAt.clear();
			guildSince = -1;
		}
		if (event.getGameState() == GameState.LOGGING_IN || event.getGameState() == GameState.HOPPING
			|| event.getGameState() == GameState.LOGIN_SCREEN)
		{
			ticksLoggedIn = 0;
			seedPackInventory = null;
		}
		if (event.getGameState() == GameState.LOGIN_SCREEN || event.getGameState() == GameState.HOPPING)
		{
			// Your XP isn't known again until the first stat update after logging in.
			lastXp = -1;
		}
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			refresh();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!TreeRunningConfig.GROUP.equals(event.getGroup()) || STATE_KEY.equals(event.getKey()))
		{
			return;
		}
		if ((TreeRunningConfig.PATCH_KEYS.containsValue(event.getKey()) || TreeRunningConfig.HERB_ENABLED_KEYS.containsValue(event.getKey()))
			&& panel != null)
		{
			// The route editor greys out patches that are off.
			SwingUtilities.invokeLater(panel::loadRouteEditor);
		}
		switch (event.getKey())
		{
			case "bankStops":
				loadBankStops();
				break;
			case "stopOrder":
			case "patchOrder":
				loadRouteOrder();
				break;
			case "herbOrder":
				loadHerbOrder();
				break;
			case "herbPriority":
				loadHerbPriority();
				break;
			case "showXpTab":
			case "showTreesTab":
			case "showHerbsTab":
			case "showSuppliesTab":
			case "showContractsTab":
				loadTabs();
				break;
			case "travelText":
				loadTravelNotes();
				break;
			case "debugLog":
				debug.setEnabled(config.debugLog());
				break;
			case "hintArrow":
				if (!config.hintArrow())
				{
					clientThread.invokeLater(this::clearOurHintArrow);
				}
				break;
			default:
				break;
		}
		clientThread.invokeLater(this::refresh);
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		if (event.getSkill() != Skill.FARMING)
		{
			return;
		}

		int xp = event.getXp();
		if (lastXp <= 0 || xp - lastXp > MAX_ACTION_XP)
		{
			// The first update after logging in (or a jump no farming action gives) sets the
			// baseline; it's never one action.
			if (lastXp > 0 && xp > lastXp)
			{
				debug.log(client.getTickCount(), "Ignored a Farming XP jump of " + (xp - lastXp));
			}
			lastXp = xp;
			refresh();
			return;
		}
		if (xp > lastXp)
		{
			int tick = client.getTickCount();
			int delta = xp - lastXp;
			lastXpGainTick = tick;
			recentXpGains.addLast(new int[]{tick, delta});
			while (!recentXpGains.isEmpty() && tick - recentXpGains.peekFirst()[0] > RUN_START_LOOKBACK_TICKS)
			{
				recentXpGains.removeFirst();
			}
			pendingActions.add(new int[]{tick, delta});
			debug.log(tick, "XP +" + delta + " (total " + xp + ") at " + where());

			if (state.active && System.currentTimeMillis() - state.lastTickAt < RUN_XP_TAIL_MS)
			{
				state.runLastXp = xp;
				saveState();
			}
		}
		lastXp = xp;
		refresh();
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		int containerId = event.getContainerId();
		if (containerId == InventoryID.INV)
		{
			Map<Integer, Integer> now = countTracked(event.getItemContainer());
			int tick = client.getTickCount();
			for (Map.Entry<Integer, Integer> entry : inventory.entrySet())
			{
				CropType crop = plantedItemToCrop.get(entry.getKey());
				if (crop == null)
				{
					continue;
				}
				int gone = entry.getValue() - now.getOrDefault(entry.getKey(), 0);
				if (gone > 0)
				{
					debug.log(tick, gone + "x " + crop.getPlantedItem().getName() + " left the inventory at " + where());
				}
			}
			// Fruit and bark picked on a tree run count toward its profit.
			if (state.active && !isBankOpen())
			{
				boolean changed = false;
				for (int id : runProduce)
				{
					int gained = now.getOrDefault(id, 0) - inventory.getOrDefault(id, 0);
					if (gained > 0)
					{
						state.treeProduce.merge(id, gained, Integer::sum);
						changed = true;
					}
				}
				if (changed)
				{
					saveState();
				}
			}
			if (!isBankOpen())
			{
				countCactusPicks(now, tick);
				countContractHarvest(now, tick);
			}
			takeSeedPack(event.getItemContainer(), tick);
			inventory = now;
			refresh();
		}
		else if (containerId == InventoryID.WORN)
		{
			equipment = countAll(event.getItemContainer());
			refresh();
		}
		else if (containerId == InventoryID.BANK)
		{
			state.bank = countTracked(event.getItemContainer());
			state.bankSeenAt = System.currentTimeMillis();
			tickBankStopIfNext();
			if (bankFilterPending)
			{
				applyBankFilterOnOpen();
			}
			saveState();
			refresh();
		}
		else if (containerId == InventoryID.SEED_BOX)
		{
			state.seedBox = countTracked(event.getItemContainer());
			debug.log(client.getTickCount(), "Seed box: " + state.seedBox.values().stream().mapToInt(Integer::intValue).sum()
				+ " tracked seed(s)");
			saveState();
			refresh();
		}
		else if (containerId == InventoryID.SEED_VAULT)
		{
			logVaultSaplings(event.getItemContainer());
			state.vault = countTracked(event.getItemContainer());
			state.vaultSeenAt = System.currentTimeMillis();
			saveState();
			refresh();
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)
		{
			return;
		}
		String message = event.getMessage();
		if (FALADOR_DIARY_TEXT.equals(message))
		{
			markPaid(RunTask.keyFor(PatchLocation.TREE_FALADOR, 0), true);
			return;
		}
		Matcher m = COMPOST_USED.matcher(message);
		if (m.find())
		{
			lastCompostTick = client.getTickCount();
			compostedForContract(m.group(1), m.group(2));
			onComposted(m.group(1));
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		MenuAction action = event.getMenuAction();
		// A seed pack being emptied: remember what you had, to see what comes out.
		if (event.getItemId() == ItemID.SEEDBOX && event.getMenuOption().startsWith("Take"))
		{
			seedPackInventory = countAll(client.getItemContainer(InventoryID.INV));
			// If the game hasn't sent the seed box yet, everything in it would look new later.
			ItemContainer box = client.getItemContainer(InventoryID.SEED_BOX);
			seedPackBox = box == null ? null : countAll(box);
			seedPackTick = client.getTickCount();
		}
		// Compost used on a patch: remember which patch, for the "You treat..." message.
		if (action == MenuAction.WIDGET_TARGET_ON_GAME_OBJECT)
		{
			ObjectComposition def = client.getObjectDefinition(event.getId());
			WorldPoint p = playerLocation();
			if (def != null && p != null)
			{
				for (TrackedPatch patch : TrackedPatch.BY_VARBIT.getOrDefault(def.getVarbitId(), Collections.emptyList()))
				{
					if (patch.isAt(p.getX(), p.getY(), p.getPlane()))
					{
						compostTarget = patch.key;
						compostTargetTick = client.getTickCount();
					}
				}
			}
		}
		// Which patch was chosen when paying a gardener with more than one (RuneLite's PaymentTracker).
		if (action == MenuAction.WIDGET_CONTINUE)
		{
			Widget w = event.getWidget();
			if (w != null && w.getId() == InterfaceID.Chatmenu.OPTIONS && w.getIndex() > -1 && isPatchOption(w.getText()))
			{
				lastSelectedOption = w.getIndex() - 1;
			}
		}
		else if ((action == MenuAction.NPC_THIRD_OPTION || action == MenuAction.NPC_FOURTH_OPTION)
			&& event.getMenuOption().startsWith("Pay"))
		{
			lastSelectedOption = action == MenuAction.NPC_THIRD_OPTION ? 0 : 1;
		}
	}

	@Subscribe(priority = -1) // after the Bank Tags plugin
	public void onScriptPreFired(ScriptPreFired event)
	{
		if (event.getScriptId() == ScriptID.CHATBOX_KEYINPUT_MATCHED)
		{
			int[] stack = client.getIntStack();
			Widget parent = client.getWidget(stack[0]);
			Widget w = parent == null ? null : parent.getChild(stack[1]);
			if (stack[0] == InterfaceID.Chatmenu.OPTIONS && stack[1] > -1 && w != null && isPatchOption(w.getText()))
			{
				lastSelectedOption = stack[1] - 1;
			}
		}
	}

	/**
	 * Opens the bank filter once the bank has finished building. Opening it any earlier (while
	 * the bank's own setup script runs) gets undone by that script.
	 */
	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() != InterfaceID.BANKMAIN)
		{
			return;
		}
		// The bank's items can arrive just after the interface; whichever comes last opens the filter.
		bankFilterPending = true;
		clientThread.invokeLater(this::applyBankFilterOnOpen);
	}

	private void applyBankFilterOnOpen()
	{
		if (!isBankOpen())
		{
			debug.log(client.getTickCount(), "Bank interface loaded, items not in yet");
			return;
		}
		bankFilterPending = false;
		TreeRunningConfig.BankFilter mode = config.bankFilter();
		String active = bankTagsService.getActiveTag();
		if (mode != TreeRunningConfig.BankFilter.OFF)
		{
			openBankFilter(mode);
		}
		else if (TREE_TAG.equals(active) || HERB_TAG.equals(active))
		{
			// Bank Tags remembers the last tab; don't come back filtered after turning it off.
			bankTagsService.closeBankTag();
		}
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		if (!"Show worn items".equals(event.getOption()) || !isBankOpen())
		{
			return;
		}
		TreeRunningConfig.BankFilter mode = config.bankFilter();
		client.getMenu().createMenuEntry(-1)
			.setOption(mode == TreeRunningConfig.BankFilter.HERB ? "Herb run filter off" : "Herb run filter")
			.setType(MenuAction.RUNELITE)
			.onClick(e -> setBankFilter(mode == TreeRunningConfig.BankFilter.HERB ? TreeRunningConfig.BankFilter.OFF : TreeRunningConfig.BankFilter.HERB));
		client.getMenu().createMenuEntry(-1)
			.setOption(mode == TreeRunningConfig.BankFilter.TREE ? "Tree run filter off" : "Tree run filter")
			.setType(MenuAction.RUNELITE)
			.onClick(e -> setBankFilter(mode == TreeRunningConfig.BankFilter.TREE ? TreeRunningConfig.BankFilter.OFF : TreeRunningConfig.BankFilter.TREE));
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		GameObject object = event.getGameObject();
		for (TrackedPatch patch : patchesOf(object))
		{
			patchObjects.put(patch.key, object);
			patchPieces.computeIfAbsent(patch.key, k -> new HashSet<>()).add(object);
		}
	}

	@Subscribe
	public void onGroundObjectSpawned(GroundObjectSpawned event)
	{
		GroundObject object = event.getGroundObject();
		for (TrackedPatch patch : patchesOf(object))
		{
			patchPieces.computeIfAbsent(patch.key, k -> new HashSet<>()).add(object);
		}
	}

	@Subscribe
	public void onGroundObjectDespawned(GroundObjectDespawned event)
	{
		patchPieces.values().forEach(pieces -> pieces.remove(event.getGroundObject()));
	}

	/** The patches an object in the world shows the state of. */
	private List<TrackedPatch> patchesOf(TileObject object)
	{
		ObjectComposition def = client.getObjectDefinition(object.getId());
		WorldPoint at = object.getWorldLocation();
		if (def == null || at == null)
		{
			return Collections.emptyList();
		}
		List<TrackedPatch> patches = new ArrayList<>();
		for (TrackedPatch patch : TrackedPatch.BY_VARBIT.getOrDefault(def.getVarbitId(), Collections.emptyList()))
		{
			if (patch.isAt(at.getX(), at.getY(), at.getPlane()))
			{
				patches.add(patch);
			}
		}
		return patches;
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		patchObjects.values().removeIf(o -> o == event.getGameObject());
		patchPieces.values().forEach(pieces -> pieces.remove(event.getGameObject()));
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		if (gardenerIds.contains(event.getNpc().getId()))
		{
			gardeners.put(event.getNpc().getId(), event.getNpc());
		}
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		gardeners.values().removeIf(n -> n == event.getNpc());
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		int tick = client.getTickCount();
		ticksLoggedIn++;
		boolean changed = readContract();
		changed |= readPatchesHere();
		changed |= readGuild();

		Iterator<int[]> actions = pendingActions.iterator();
		while (actions.hasNext())
		{
			int[] action = actions.next();
			if (tick <= action[0] + ActionMatcher.WINDOW_TICKS)
			{
				continue;
			}
			actions.remove();
			changed |= matchAction(action[0], action[1]);
		}

		changed |= checkPayment();
		updateHintArrow();

		if (changed)
		{
			saveState();
			refresh();
		}
	}

	// ------------------------------------------------------------------ Farming Guild contract

	/**
	 * Reads the contract you hold, for the Contracts tab and, if you follow it, for your runs (where
	 * a finished one, ready to hand in, doesn't count).
	 */
	private boolean readContract()
	{
		int held = client.getVarbitValue(VarbitID.FARMGUILD_CONTRACT_TYPE);
		boolean done = client.getVarbitValue(VarbitID.FARMGUILD_CONTRACT_COMPLETE) > 0;
		boolean changed = false;
		if (ticksLoggedIn > CONTRACT_SETTLE_TICKS && state.contracts.update(held, done, this::price))
		{
			debug.log(client.getTickCount(), "Contract: varbit " + held + (done ? ", done" : "") + ", "
				+ state.contracts.waiting.size() + " seed pack(s) waiting");
			changed = true;
		}
		int type = done ? 0 : held;
		CropType tree = FarmingContract.treeCrop(type);
		HerbType herb = FarmingContract.herb(type);
		if (tree == contractTree && herb == contractHerb)
		{
			return changed;
		}
		contractTree = tree;
		contractHerb = herb;
		debug.log(client.getTickCount(), "Farming contract: " + (tree != null ? tree : herb != null ? herb : "none (" + type + ")"));
		return changed || config.farmingContract();
	}

	private boolean atGuild()
	{
		WorldPoint p = playerLocation();
		return p != null && HerbLocation.FARMING_GUILD.isAt(p.getX(), p.getY(), p.getPlane());
	}

	/** Reads every Guild patch a contract can use, once you've been there long enough for them to arrive. */
	private boolean readGuild()
	{
		if (!atGuild())
		{
			guildSince = -1;
			return false;
		}
		int tick = client.getTickCount();
		if (guildSince < 0)
		{
			guildSince = tick;
		}
		if (tick - guildSince <= ARRIVAL_SETTLE_TICKS)
		{
			return false;
		}
		boolean changed = false;
		long now = System.currentTimeMillis();
		for (GuildPatch patch : GuildPatch.values())
		{
			PatchReading reading = patch.getKind().read(client.getVarbitValue(patch.getVarbit()));
			if (state.contracts.see(patch, reading, now, this::price))
			{
				debug.log(tick, "Guild " + patch.getDisplayName() + " (" + patch.name() + "): " + describe(reading));
				changed = true;
			}
		}
		return changed;
	}

	/** Crops picked at the Guild count toward the contract they were grown for. */
	private void countContractHarvest(Map<Integer, Integer> now, int tick)
	{
		if (guildSince < 0 || tick - guildSince <= ARRIVAL_SETTLE_TICKS)
		{
			return;
		}
		for (int id : contractHarvestItems)
		{
			int gained = now.getOrDefault(id, 0) - inventory.getOrDefault(id, 0);
			if (gained > 0 && state.contracts.harvested(id, gained, this::price))
			{
				debug.log(tick, "Contract harvest: " + gained + "x item " + id);
				saveState();
			}
		}
	}

	/** What came out of a seed pack since you pressed Take, and whether that used it up. */
	private void takeSeedPack(ItemContainer container, int tick)
	{
		if (seedPackInventory == null)
		{
			return;
		}
		if (tick - seedPackTick > SEED_PACK_TICKS || isBankOpen())
		{
			seedPackInventory = null;
			return;
		}
		Map<Integer, Integer> now = countAll(container);
		List<ContractBook.Loot> taken = new ArrayList<>();
		addGains(taken, seedPackInventory, now);
		if (seedPackBox != null)
		{
			addGains(taken, seedPackBox, countAll(client.getItemContainer(InventoryID.SEED_BOX)));
		}
		boolean usedUp = now.getOrDefault(ItemID.SEEDBOX, 0) < seedPackInventory.getOrDefault(ItemID.SEEDBOX, 0);
		if (taken.isEmpty() && !usedUp)
		{
			return;
		}
		seedPackInventory = null;
		boolean claimed = state.contracts.claim(taken);
		if (claimed && usedUp)
		{
			state.contracts.finishClaim();
		}
		for (ContractBook.Loot l : taken)
		{
			debug.log(tick, "Seed pack: " + l.quantity + "x " + l.name + " (" + l.value + " gp)"
				+ (claimed ? "" : ", no contract was waiting for it"));
		}
		saveState();
	}

	private void addGains(List<ContractBook.Loot> taken, Map<Integer, Integer> before, Map<Integer, Integer> after)
	{
		for (Map.Entry<Integer, Integer> e : after.entrySet())
		{
			int gained = e.getValue() - before.getOrDefault(e.getKey(), 0);
			if (gained > 0 && e.getKey() != ItemID.SEEDBOX)
			{
				taken.add(new ContractBook.Loot(itemManager.getItemComposition(e.getKey()).getName(), gained,
					gained * price(e.getKey())));
			}
		}
	}

	/** Compost used on a Guild patch is a cost of whatever contract grows there. */
	private void compostedForContract(String what, String tier)
	{
		PatchKind kind = GuildPatch.kindComposted(what);
		if (kind == null || !atGuild())
		{
			return;
		}
		boolean south = HerbTask.keyFor(HerbLocation.FARMING_GUILD, 1).equals(compostTarget);
		GuildPatch patch = null;
		for (GuildPatch p : GuildPatch.values())
		{
			if (p.getKind() == kind && (patch == null || (south && p == GuildPatch.ALLOTMENT_SOUTH)))
			{
				patch = p;
			}
		}
		Compost used = "ultra".equals(tier) ? Compost.ULTRACOMPOST : "super".equals(tier) ? Compost.SUPERCOMPOST : Compost.COMPOST;
		// Your bottomless bucket is cheaper per use.
		if (used == Compost.ULTRACOMPOST && config.compost().isBottomless())
		{
			used = Compost.BOTTOMLESS;
		}
		state.contracts.composted(patch, Math.round(price(used.getItemId()) * used.getBucketsPerUse()));
		saveState();
	}

	// ------------------------------------------------------------------ reading patches

	/**
	 * Reads every tracked patch whose varbit is sent where you're standing, once a tick, after
	 * the game has moved you (so a teleport's new varbits aren't read against the old spot).
	 * The first reading after arriving is just remembered; later differences are changes.
	 */
	private boolean readPatchesHere()
	{
		WorldPoint p = playerLocation();
		if (p == null)
		{
			return false;
		}
		int tick = client.getTickCount();
		boolean changed = false;
		Set<String> here = new HashSet<>();
		for (TrackedPatch patch : TrackedPatch.ALL)
		{
			if (!patch.isAt(p.getX(), p.getY(), p.getPlane()))
			{
				continue;
			}
			here.add(patch.key);
			int value = client.getVarbitValue(patch.varbit);
			Integer old = lastValue.put(patch.key, value);
			PatchReading reading = patch.kind.read(value);
			PatchReading before = currentReading.put(patch.key, reading);
			if (old == null)
			{
				arrivedAt.put(patch.key, tick);
				changed |= noteArrival(patch, reading);
				changed |= remember(patch, reading);
				continue;
			}
			if (old != value && tick - arrivedAt.getOrDefault(patch.key, tick) <= ARRIVAL_SETTLE_TICKS)
			{
				// The area's varbits can arrive a tick after you do; that isn't a change.
				changed |= noteArrival(patch, reading);
				changed |= remember(patch, reading);
				continue;
			}
			if (old != value)
			{
				lastTransition.put(patch.key, new PatchReading[]{before, reading});
				recentPatchChanges.addLast(new ActionMatcher.Change(tick, patch.key));
				changed |= remember(patch, reading);
				debug.log(tick, "Varbit " + patch.varbit + " " + old + " -> " + value + " at " + patch.name() + ": "
					+ (before == null ? "?" : describe(before)) + " -> " + describe(reading));
				changed |= onPatchChanged(patch, before, reading, tick);
			}
		}
		// Leaving an area forgets its readings, so coming back starts fresh.
		lastValue.keySet().retainAll(here);
		currentReading.keySet().retainAll(here);
		arrivedAt.keySet().retainAll(here);
		while (!recentPatchChanges.isEmpty() && tick - recentPatchChanges.peekFirst().tick() > 2 * PATCH_MATCH_TICKS)
		{
			recentPatchChanges.removeFirst();
		}
		return changed;
	}

	/** Saves what a patch looks like now. */
	private boolean remember(TrackedPatch patch, PatchReading reading)
	{
		if (reading.getCondition() == PatchCondition.UNKNOWN)
		{
			return false;
		}
		SeenPatch old = state.seen.get(patch.key);
		long now = System.currentTimeMillis();
		learnTicks(old, reading, now);
		state.seen.put(patch.key, new SeenPatch(reading.getCondition(), reading.getStage(), reading.getStages(),
			reading.getMinutesPerStage(), reading.getCrop(), now));
		return old == null || old.condition != reading.getCondition() || old.stage != reading.getStage();
	}

	private static String describe(PatchReading r)
	{
		return r.getCrop() + " " + r.getCondition().getLabel()
			+ (r.getCondition() == PatchCondition.GROWING ? " " + (r.getStage() + 1) + "/" + r.getStages() : "");
	}

	/**
	 * Cactus spines and potato cacti are counted as they land in your inventory at a grown cactus
	 * patch. The patch itself only changes on some picks, so it can't be counted from that.
	 */
	private void countCactusPicks(Map<Integer, Integer> now, int tick)
	{
		for (TrackedPatch patch : TrackedPatch.ALL)
		{
			PatchReading r = patch.type == TrackedPatch.Type.CACTUS ? currentReading.get(patch.key) : null;
			// Not just after arriving: the first inventory update after logging in isn't a pick.
			if (r == null || r.getCondition() != PatchCondition.GROWN
				|| tick - arrivedAt.getOrDefault(patch.key, tick) <= ARRIVAL_SETTLE_TICKS)
			{
				continue;
			}
			CactusType crop = CactusType.byCropName(r.getCrop());
			if (crop == null)
			{
				continue;
			}
			int picked = now.getOrDefault(crop.getProduceId(), 0) - inventory.getOrDefault(crop.getProduceId(), 0);
			if (picked <= 0)
			{
				continue;
			}
			startHerbRunIfNeeded();
			state.herbPicked += picked;
			state.herbValue += (long) picked * price(crop.getProduceId());
			state.herbLastTickAt = System.currentTimeMillis();
			lastCactusPickTick = tick;
			herbLastMatch = "Picked " + picked + " " + crop.getProduceName() + " at " + patch.name();
			debug.log(tick, "  " + herbLastMatch);
			saveState();
		}
	}

	// ------------------------------------------------------------------ matching XP to patches

	private boolean matchAction(int xpTick, int delta)
	{
		if (Math.abs(lastCactusPickTick - xpTick) <= 1)
		{
			state.herbXp += delta;
			return true;
		}
		Set<String> skip = new HashSet<>();
		for (PatchLocation location : PatchLocation.values())
		{
			if (state.done.contains(RunTask.keyFor(location, 0)) || !isPatchEnabled(location))
			{
				skip.add(RunTask.keyFor(location, 0));
			}
		}
		String key = ActionMatcher.find(xpTick, recentPatchChanges, skip);
		if (key == null)
		{
			return matchHerbPick(xpTick, delta);
		}
		TrackedPatch patch = TrackedPatch.BY_KEY.get(key);
		PatchReading[] t = lastTransition.getOrDefault(key, new PatchReading[]{null, PatchReading.UNKNOWN});
		PatchReading before = t[0];
		PatchReading after = t[1];
		if (patch.type == TrackedPatch.Type.TREE)
		{
			// Trees are followed by what happens to the patch (see onPatchChanged), not by XP drops.
			return false;
		}
		return matchHerb(patch, before, after, xpTick, delta);
	}

	private boolean matchHerb(TrackedPatch patch, PatchReading before, PatchReading after, int xpTick, int delta)
	{
		String key = patch.key;
		if (patch.type == TrackedPatch.Type.CACTUS)
		{
			// Everything done to a cactus is recorded from the patch itself (onCactusChanged); this is only the XP.
			// A cactus growing one back gives no XP, so a drop that lines up with that is from another patch.
			if (before != null && before.getCondition() == PatchCondition.GROWN
				&& after.getCondition() == PatchCondition.GROWN && after.getStage() > before.getStage())
			{
				return matchHerbPick(xpTick, delta);
			}
			startHerbRunIfNeeded();
			state.herbXp += delta;
			return true;
		}
		PatchCondition was = before == null ? PatchCondition.UNKNOWN : before.getCondition();
		if (after.getCondition() == PatchCondition.GROWING && after.getStage() == 0 && !after.isWeeds())
		{
			// The planting itself is recorded by onPatchChanged; this is only its XP.
			state.herbXp += delta;
			return true;
		}
		if (was == PatchCondition.GROWN && after.getCondition() == PatchCondition.GROWN)
		{
			// A grown patch shows fewer plants as its harvest runs down; each step is a pick.
			startHerbRunIfNeeded();
			countPicks(patch, before.getCrop(), delta);
			return true;
		}
		if (was == PatchCondition.GROWN && (after.isWeeds() || after.getCondition() == PatchCondition.EMPTY))
		{
			// The last pick empties the patch.
			startHerbRunIfNeeded();
			countPicks(patch, before.getCrop(), delta);
			state.herbDone.add(HerbTask.stepKey(key, HerbTask.HARVEST));
			herbLastMatch = "Harvested " + patch.name();
			return true;
		}
		if (was == PatchCondition.DISEASED && after.getCondition() == PatchCondition.GROWING)
		{
			startHerbRunIfNeeded();
			state.herbDone.add(HerbTask.stepKey(key, HerbTask.CURE));
			state.herbXp += delta;
			herbLastMatch = "Cured " + patch.name();
			return true;
		}
		if (was == PatchCondition.DEAD)
		{
			startHerbRunIfNeeded();
			state.herbDone.add(HerbTask.stepKey(key, HerbTask.CLEAR));
			state.herbXp += delta;
			herbLastMatch = "Cleared " + patch.name();
			return true;
		}
		debug.log(xpTick, "  " + patch.name() + " changed with XP but isn't a plant or harvest");
		return false;
	}

	/** A herb or allotment pick: XP with no patch change, while standing at a grown patch. */
	private boolean matchHerbPick(int xpTick, int delta)
	{
		WorldPoint p = playerLocation();
		if (p == null)
		{
			return false;
		}
		// Compost gives XP too; its message tells it apart.
		if (Math.abs(lastCompostTick - xpTick) <= 2)
		{
			return false;
		}
		for (TrackedPatch patch : TrackedPatch.ALL)
		{
			if (patch.type == TrackedPatch.Type.TREE || patch.type == TrackedPatch.Type.CACTUS
				|| !patch.isAt(p.getX(), p.getY(), p.getPlane()))
			{
				continue;
			}
			PatchReading r = currentReading.get(patch.key);
			if (r == null || r.getCondition() != PatchCondition.GROWN)
			{
				continue;
			}
			double each = harvestXp(patch, r.getCrop());
			if (each <= 0)
			{
				continue;
			}
			double n = delta / each;
			if (Math.abs(n - Math.round(n)) < 0.15 && Math.round(n) >= 1 && Math.round(n) <= MAX_PICKS_PER_DROP)
			{
				startHerbRunIfNeeded();
				countPicks(patch, r.getCrop(), delta);
				return true;
			}
		}
		debug.log(xpTick, "  no single patch matched this XP");
		return false;
	}

	private void countPicks(TrackedPatch patch, String crop, int delta)
	{
		double each = harvestXp(patch, crop);
		int n = each > 0 ? (int) Math.max(1, Math.round(delta / each)) : 1;
		if (n > MAX_PICKS_PER_DROP)
		{
			debug.log(client.getTickCount(), "  ignored " + delta + " XP: too much for picks at " + patch.name());
			return;
		}
		int itemId = produceId(patch, crop);
		state.herbPicked += n;
		state.herbValue += (long) n * (itemId > 0 ? price(itemId) : 0);
		state.herbXp += delta;
		state.herbLastTickAt = System.currentTimeMillis();
		herbLastMatch = "Picked " + n + " " + crop + " at " + patch.name();
	}

	private static double harvestXp(TrackedPatch patch, String crop)
	{
		if (patch.type == TrackedPatch.Type.HERB)
		{
			HerbType h = HerbType.byCropName(crop);
			return h == null ? 0 : h.getHarvestXp();
		}
		AllotmentType a = AllotmentType.byCropName(crop);
		return a == null ? 0 : a.getHarvestXp();
	}

	private static int produceId(TrackedPatch patch, String crop)
	{
		if (patch.type == TrackedPatch.Type.HERB)
		{
			HerbType h = HerbType.byCropName(crop);
			return h == null ? -1 : h.getHerbId();
		}
		AllotmentType a = AllotmentType.byCropName(crop);
		return a == null ? -1 : a.getProduceId();
	}

	/** Records the seeds a planting used, and their cost unless seed costs are off (ironman). */
	private void addSeedsPlanted(TrackedPatch patch, String crop)
	{
		int seedId;
		int count;
		String name;
		if (patch.type == TrackedPatch.Type.CACTUS)
		{
			CactusType c = CactusType.byCropName(crop);
			if (c == null)
			{
				return;
			}
			seedId = c.getSeedId();
			count = 1;
			name = c.getDisplayName();
		}
		else if (patch.type == TrackedPatch.Type.HERB)
		{
			HerbType h = HerbType.byCropName(crop);
			if (h == null)
			{
				return;
			}
			seedId = h.getSeedId();
			count = 1;
			name = h.getDisplayName();
		}
		else
		{
			AllotmentType a = AllotmentType.byCropName(crop);
			if (a == null)
			{
				return;
			}
			seedId = a.getSeedId();
			count = AllotmentType.SEEDS_PER_PATCH;
			name = a.getDisplayName();
		}
		state.herbSeeds.merge(name, count, Integer::sum);
		if (!config.ironmanSeeds())
		{
			long cost = (long) count * price(seedId);
			state.herbSeedCost += cost;
			state.herbCost += cost;
		}
	}

	/** "You treat the herb patch with ultracompost." */
	private void onComposted(String what)
	{
		int tick = client.getTickCount();
		WorldPoint p = playerLocation();
		String key = null;
		if (compostTarget != null && tick - compostTargetTick <= COMPOST_MATCH_TICKS)
		{
			key = compostTarget;
		}
		else if (p != null && what.contains("herb"))
		{
			for (TrackedPatch patch : TrackedPatch.ALL)
			{
				if (patch.type == TrackedPatch.Type.HERB && patch.isAt(p.getX(), p.getY(), p.getPlane()))
				{
					key = patch.key;
				}
			}
		}
		compostTarget = null;
		if (key == null)
		{
			return;
		}
		if (TrackedPatch.BY_KEY.get(key).type == TrackedPatch.Type.TREE)
		{
			// Tree compost is only shown; it isn't a step and its cost isn't counted.
			startIfNeeded(tick);
			noteComposted(key, tick);
			lastMatch = "Composted " + TrackedPatch.BY_KEY.get(key).name();
			saveState();
			refresh();
			return;
		}
		startHerbRunIfNeeded();
		noteComposted(key, tick);
		state.herbDone.add(HerbTask.stepKey(key, HerbTask.COMPOST));
		Compost compost = config.compost();
		if (compost.getItemId() > 0)
		{
			long cost = Math.round(price(compost.getItemId()) * compost.getBucketsPerUse());
			state.herbCompostCost += cost;
			state.herbCost += cost;
		}
		state.herbLastTickAt = System.currentTimeMillis();
		herbLastMatch = "Composted " + TrackedPatch.BY_KEY.get(key).name();
		debug.log(tick, "  " + herbLastMatch);
		saveState();
		refresh();
	}

	private void noteComposted(String key, int tick)
	{
		state.composted.add(key);
		Set<TileObject> pieces = patchPieces.get(key);
		debug.log(tick, "Composted " + TrackedPatch.BY_KEY.get(key).name() + ", "
			+ (pieces == null ? 0 : pieces.size()) + " object(s) to fill");
	}

	/** Forgets the compost fill of the finished run's patches: the tree patches, or all the others. */
	private void clearComposted(boolean trees)
	{
		state.composted.removeIf(k -> TrackedPatch.BY_KEY.containsKey(k)
			&& (TrackedPatch.BY_KEY.get(k).type == TrackedPatch.Type.TREE) == trees);
	}

	/** A tree that's ready for its health check when you get to it has to be checked before it counts as done. */
	private boolean noteArrival(TrackedPatch patch, PatchReading reading)
	{
		if (patch.type != TrackedPatch.Type.TREE)
		{
			return false;
		}
		return reading.getCondition() == PatchCondition.CHECK_HEALTH
			? state.treeNeedsCheck.add(patch.key)
			: state.treeNeedsCheck.remove(patch.key);
	}

	/**
	 * Reacts to a tracked patch changing in front of you. Herb and allotment plantings are caught here
	 * because planting a herb seed gives no XP drop to match against.
	 */
	private boolean onPatchChanged(TrackedPatch patch, PatchReading before, PatchReading after, int tick)
	{
		if (before == null)
		{
			return false;
		}
		boolean planted = before.getCondition() == PatchCondition.EMPTY
			&& after.getCondition() == PatchCondition.GROWING && after.getStage() == 0 && !after.isWeeds();
		if (patch.type != TrackedPatch.Type.TREE)
		{
			if (!planted)
			{
				return patch.type == TrackedPatch.Type.CACTUS && onCactusChanged(patch, before, after, tick);
			}
			if (patch.type == TrackedPatch.Type.CACTUS)
			{
				state.herbDone.add(HerbTask.stepKey(patch.key, HerbTask.CHECK));
			}
			startHerbRunIfNeeded();
			state.herbDone.add(HerbTask.stepKey(patch.key, HerbTask.PLANT));
			state.herbDone.add(HerbTask.stepKey(patch.key, HerbTask.HARVEST));
			state.herbDone.add(HerbTask.stepKey(patch.key, HerbTask.CLEAR));
			state.herbDone.add(HerbTask.stepKey(patch.key, HerbTask.CURE));
			addSeedsPlanted(patch, after.getCrop());
			state.herbLastTickAt = System.currentTimeMillis();
			herbLastMatch = "Planted " + after.getCrop() + " at " + patch.name();
			debug.log(tick, "  " + herbLastMatch);
			return true;
		}

		PatchCondition was = before.getCondition();
		PatchCondition now = after.getCondition();
		if (was == PatchCondition.CHECK_HEALTH && now != PatchCondition.CHECK_HEALTH)
		{
			startIfNeeded(tick);
			state.treeNeedsCheck.remove(patch.key);
			touchRun();
			debug.log(tick, "  " + patch.name() + " health checked");
			return true;
		}
		if (was != PatchCondition.EMPTY && now == PatchCondition.EMPTY)
		{
			startIfNeeded(tick);
			touchRun();
			debug.log(tick, "  " + patch.name() + " cleared");
			return true;
		}
		if (planted)
		{
			startIfNeeded(tick);
			state.treePlanted.put(patch.key, System.currentTimeMillis());
			state.treeSaplings.merge(after.getCrop(), 1, Integer::sum);
			touchRun();
			lastMatch = patch.name() + " (planted, waiting for payment)";
			debug.log(tick, "  " + patch.name() + " planted with " + after.getCrop());
			completeTreeIfReady(patch.key, tick);
			return true;
		}
		return false;
	}

	/**
	 * A cactus patch changing in front of you, other than a planting. Picks are counted from the
	 * inventory (countCactusPicks); this only ticks off the steps.
	 */
	private boolean onCactusChanged(TrackedPatch patch, PatchReading before, PatchReading after, int tick)
	{
		PatchCondition was = before.getCondition();
		PatchCondition now = after.getCondition();
		String done = null;
		if (was == PatchCondition.CHECK_HEALTH && now == PatchCondition.GROWN)
		{
			done = HerbTask.CHECK;
			herbLastMatch = "Checked " + patch.name();
		}
		else if (was == PatchCondition.GROWN && now == PatchCondition.GROWN)
		{
			// The stage is how much is left on it; the picks themselves are counted from the inventory.
			if (after.getStage() != 0 || before.getStage() == 0)
			{
				return false;
			}
			done = HerbTask.HARVEST;
			herbLastMatch = "Picked " + patch.name() + " clean";
		}
		else if (was == PatchCondition.DISEASED && (now == PatchCondition.GROWING || now == PatchCondition.CHECK_HEALTH))
		{
			done = HerbTask.CURE;
			herbLastMatch = "Cured " + patch.name();
		}
		else if (was != PatchCondition.EMPTY && now == PatchCondition.EMPTY)
		{
			done = HerbTask.CLEAR;
			herbLastMatch = "Cleared " + patch.name();
		}
		if (done == null)
		{
			return false;
		}
		startHerbRunIfNeeded();
		state.herbDone.add(HerbTask.stepKey(patch.key, done));
		state.herbLastTickAt = System.currentTimeMillis();
		debug.log(tick, "  " + herbLastMatch);
		return true;
	}

	/** Keeps the run's clock going while you work on its patches. */
	private void touchRun()
	{
		state.lastTickAt = System.currentTimeMillis();
		state.runLastXp = client.getSkillExperience(Skill.FARMING);
	}

	/**
	 * A tree patch is ticked once its health check (if it needed one), clearing and planting are done
	 * and the gardener is paid (if the crop needs it). Clearing is part of planting: a patch can't be
	 * planted until it's empty.
	 */
	private boolean completeTreeIfReady(String key, int tick)
	{
		if (state.done.contains(key) || !state.treePlanted.containsKey(key) || state.treeNeedsCheck.contains(key))
		{
			return false;
		}
		SeenPatch seen = state.seen.get(key);
		CropType crop = seen == null ? null : CropType.byReadingName(seen.crop);
		for (RunTask task : currentTasks(buildSettings()))
		{
			if (!task.getKey().equals(key))
			{
				continue;
			}
			CropType planted = crop != null ? crop : task.getCrop();
			if (planted.getPayment() != null && !state.paid.contains(key))
			{
				return false;
			}
			markDone(task);
			state.tickedAt.put(key, state.treePlanted.get(key));
			lastMatch = task.getLabel();
			debug.log(tick, "  ticked " + key + " (checked, cleared, planted, paid)");
			return true;
		}
		return false;
	}

	/** Narrows down when the farming growth ticks fall from how a patch changed since you last saw it. */
	private void learnTicks(SeenPatch old, PatchReading now, long nowMillis)
	{
		if (old == null || old.condition != PatchCondition.GROWING || old.minutesPerStage < 2 || old.seenAt <= 0
			|| now.getMinutesPerStage() != old.minutesPerStage || !java.util.Objects.equals(old.crop, now.getCrop()))
		{
			return;
		}
		int last = old.stages - 1;
		boolean narrowed = false;
		if (now.getCondition() == PatchCondition.GROWING && now.getStage() >= old.stage)
		{
			narrowed = clock().observe(old.minutesPerStage, old.seenAt, old.stage, nowMillis, now.getStage(), last);
		}
		else if (now.getCondition() == PatchCondition.GROWN || now.getCondition() == PatchCondition.CHECK_HEALTH)
		{
			narrowed = clock().observe(old.minutesPerStage, old.seenAt, old.stage, nowMillis, -1, last);
		}
		if (narrowed)
		{
			debug.log(client.getTickCount(), "Growth ticks narrowed (" + old.minutesPerStage + " min): "
				+ state.tickOffsets.get(old.minutesPerStage));
		}
	}

	private TickClock clock()
	{
		return new TickClock(state.tickOffsets);
	}

	// ------------------------------------------------------------------ gardener payments

	/** Watches the dialogue for a gardener accepting payment (as RuneLite's Time Tracking does). */
	private boolean checkPayment()
	{
		Widget text = client.getWidget(InterfaceID.ChatLeft.TEXT);
		if (text == null || !PAYMENT_TEXT.contains(text.getText()))
		{
			return false;
		}
		Widget head = client.getWidget(InterfaceID.ChatLeft.HEAD);
		if (head == null || head.getModelType() != WidgetModelType.NPC_CHATHEAD)
		{
			return false;
		}
		int npcId = head.getModelId();
		GuildPatch guild = GuildPatch.paidTo(npcId, lastSelectedOption);
		boolean contractPaid = guild != null && atGuild() && state.contracts.paid(guild, this::price);
		if (contractPaid)
		{
			debug.log(client.getTickCount(), "Paid for the Guild " + guild.getDisplayName());
		}
		TrackedPatch match = null;
		for (TrackedPatch patch : TrackedPatch.ALL)
		{
			if (patch.gardener == npcId && (patch.gardenerOption < 0 || patch.gardenerOption == lastSelectedOption))
			{
				match = patch;
				break;
			}
		}
		boolean marked = match != null && markPaid(match.key, false);
		return marked || contractPaid;
	}

	/** @param free the Falador diary payment: the tree is protected but nothing is spent */
	private boolean markPaid(String key, boolean free)
	{
		TrackedPatch patch = TrackedPatch.BY_KEY.get(key);
		if (patch != null && patch.type == TrackedPatch.Type.TREE)
		{
			startIfNeeded(client.getTickCount());
		}
		if (!state.paid.add(key))
		{
			return false;
		}
		if (patch != null && patch.type == TrackedPatch.Type.TREE && !free)
		{
			SeenPatch seen = state.seen.get(key);
			if (seen != null && seen.crop != null)
			{
				state.treePayments.merge(seen.crop, 1, Integer::sum);
			}
		}
		if (patch != null && patch.type == TrackedPatch.Type.ALLOTMENT)
		{
			startHerbRunIfNeeded();
			state.herbDone.add(HerbTask.stepKey(key, HerbTask.PAY));
			state.herbCost += allotmentPaymentCost();
		}
		if (patch != null && patch.type == TrackedPatch.Type.CACTUS)
		{
			startHerbRunIfNeeded();
			state.herbDone.add(HerbTask.stepKey(key, HerbTask.PAY));
			SeenPatch seen = state.seen.get(key);
			CactusType crop = seen == null ? null : CactusType.byCropName(seen.crop);
			if (crop == null)
			{
				crop = config.cactusCrop();
			}
			state.herbCost += (long) crop.getPaymentQuantity() * price(crop.getPaymentId());
		}
		debug.log(client.getTickCount(), "Paid the gardener for " + (patch != null ? patch.name() : key));
		if (patch != null && patch.type == TrackedPatch.Type.TREE)
		{
			touchRun();
			completeTreeIfReady(key, client.getTickCount());
		}
		saveState();
		refresh();
		return true;
	}

	private long allotmentPaymentCost()
	{
		AllotmentType crop = config.allotmentCrop();
		return (long) crop.getPaymentQuantity() * price(crop.getPaymentId());
	}

	private static boolean isPatchOption(String name)
	{
		return name != null && (name.contains("Patch") || name.contains("patch") || name.contains("allotment"));
	}

	// ------------------------------------------------------------------ tree run state

	private void tickBankStopIfNext()
	{
		if (!state.active)
		{
			return;
		}
		List<RouteItem> items = Route.build(currentTasks(buildSettings()), bankStops, routeOrder);
		RouteItem next = Route.next(items, state.done);
		if (next != null && next.isBank())
		{
			state.done.add(next.getKey());
			debug.log(client.getTickCount(), "  ticked " + next.getKey());
		}
	}

	private void markDone(RunTask task)
	{
		long now = System.currentTimeMillis();
		state.done.add(task.getKey());
		state.tickedAt.put(task.getKey(), now);
		state.lastTickAt = now;
		state.runLastXp = client.getSkillExperience(Skill.FARMING);
	}

	private void startIfNeeded(int triggerTick)
	{
		finishIfStale();
		if (state.active)
		{
			return;
		}
		int lookback = 0;
		for (int[] gain : recentXpGains)
		{
			if (gain[0] >= triggerTick - RUN_START_LOOKBACK_TICKS)
			{
				lookback += gain[1];
			}
		}
		beginRun(client.getSkillExperience(Skill.FARMING) - lookback);
	}

	private void beginRun(int startXp)
	{
		state.active = true;
		state.startXp = startXp;
		state.startedAt = System.currentTimeMillis();
		state.lastTickAt = state.startedAt;
		state.runLastXp = 0;
		state.done.clear();
		state.tickedAt.clear();
		state.treeProduce.clear();
		state.treePlanted.clear();
		state.treeSaplings.clear();
		state.treePayments.clear();
		clearComposted(true);
		state.paid.removeIf(k -> TrackedPatch.BY_KEY.containsKey(k) && TrackedPatch.BY_KEY.get(k).type == TrackedPatch.Type.TREE);
		debug.log(client.getTickCount(), "Run started at " + startXp + " XP");
	}

	private void finishIfStale()
	{
		long staleMs = (long) (Math.max(2, 12.0 / Math.max(1, config.runsPerDay())) * 3_600_000L);
		if (state.active && state.lastTickAt > 0 && System.currentTimeMillis() - state.lastTickAt >= staleMs)
		{
			endRun();
		}
		if (state.herbActive && state.herbLastTickAt > 0 && System.currentTimeMillis() - state.herbLastTickAt >= HERB_RUN_STALE_MS)
		{
			endHerbRun();
		}
	}

	/** Saves the run to history, with its time and profit, and starts the growth timers of what was ticked. */
	private void endRun()
	{
		if (!state.active)
		{
			return;
		}
		int patches = 0;
		long now = System.currentTimeMillis();
		for (String key : state.done)
		{
			if (!key.startsWith("bank:"))
			{
				patches++;
				state.plantedAt.put(key, state.treePlanted.getOrDefault(key, state.tickedAt.getOrDefault(key, now)));
			}
		}
		// A sapling that went in the ground starts its timer even if the run ended before it was paid.
		state.plantedAt.putAll(state.treePlanted);

		long[] totals = treeTotals();
		long seedCost = totals[0];
		long paymentCost = totals[1];
		long cost = seedCost + paymentCost;
		long value = totals[2];

		int endXp = state.runLastXp > 0 ? state.runLastXp : client.getSkillExperience(Skill.FARMING);
		int gained = endXp - state.startXp;
		if (gained > 0 && patches > 0)
		{
			RunRecord r = new RunRecord(state.lastTickAt > 0 ? state.lastTickAt : System.currentTimeMillis(), gained, patches);
			r.startedAt = state.startedAt;
			r.cost = cost;
			r.value = value;
			r.seedCost = seedCost;
			r.paymentCost = paymentCost;
			r.saplings = new java.util.LinkedHashMap<>(state.treeSaplings);
			r.profitTracked = true;
			state.runs.add(r);
		}
		debug.log(client.getTickCount(), "Run finished: " + gained + " XP, " + patches + " patches");
		state.active = false;
		state.done.clear();
		state.tickedAt.clear();
		state.treeProduce.clear();
		state.treePlanted.clear();
		state.treeSaplings.clear();
		state.treePayments.clear();
		clearComposted(true);
		lastMatch = null;
	}

	/**
	 * What the current tree run has cost and earned so far, at today's prices: seeds for the saplings
	 * planted (saplings aren't traded, so a planting costs its seed), the gardener payments, and the
	 * produce picked up.
	 *
	 * @return {seed cost, payment cost, produce value}
	 */
	private long[] treeTotals()
	{
		long seedCost = 0;
		if (!config.ironmanSeeds())
		{
			for (Map.Entry<String, Integer> e : state.treeSaplings.entrySet())
			{
				CropType crop = CropType.byReadingName(e.getKey());
				if (crop != null)
				{
					seedCost += (long) e.getValue() * price(crop.getSeed().getId());
				}
			}
		}
		long paymentCost = 0;
		for (Map.Entry<String, Integer> e : state.treePayments.entrySet())
		{
			CropType crop = CropType.byReadingName(e.getKey());
			if (crop != null && crop.getPayment() != null)
			{
				paymentCost += (long) e.getValue() * crop.getPaymentQuantity() * price(crop.getPayment().getId());
			}
		}
		long value = 0;
		for (Map.Entry<Integer, Integer> e : state.treeProduce.entrySet())
		{
			value += (long) e.getValue() * price(e.getKey());
		}
		return new long[]{seedCost, paymentCost, value};
	}

	// ------------------------------------------------------------------ herb run state

	private void startHerbRunIfNeeded()
	{
		finishIfStale();
		if (state.herbActive)
		{
			return;
		}
		beginHerbRun();
	}

	private void beginHerbRun()
	{
		state.herbActive = true;
		state.herbStartedAt = System.currentTimeMillis();
		state.herbLastTickAt = state.herbStartedAt;
		state.herbStartXp = client.getSkillExperience(Skill.FARMING);
		state.herbDone.clear();
		state.herbPicked = 0;
		state.herbValue = 0;
		state.herbCost = 0;
		state.herbSeedCost = 0;
		state.herbCompostCost = 0;
		state.herbSeeds.clear();
		state.herbXp = 0;
		clearComposted(false);
		state.paid.removeIf(k -> TrackedPatch.BY_KEY.containsKey(k) && (TrackedPatch.BY_KEY.get(k).type == TrackedPatch.Type.ALLOTMENT
			|| TrackedPatch.BY_KEY.get(k).type == TrackedPatch.Type.CACTUS));
	}

	private void endHerbRun()
	{
		if (!state.herbActive)
		{
			return;
		}
		int patches = 0;
		for (String step : state.herbDone)
		{
			if (step.endsWith("|" + HerbTask.PLANT))
			{
				patches++;
			}
		}
		if (patches > 0 || state.herbPicked > 0)
		{
			RunRecord r = new RunRecord(state.herbLastTickAt > 0 ? state.herbLastTickAt : System.currentTimeMillis(), state.herbXp, patches);
			r.startedAt = state.herbStartedAt;
			r.value = state.herbValue;
			r.cost = state.herbCost;
			r.seedCost = state.herbSeedCost;
			r.compostCost = state.herbCompostCost;
			r.picked = state.herbPicked;
			r.profitTracked = true;
			state.herbRuns.add(r);
		}
		state.herbActive = false;
		state.herbDone.clear();
		clearComposted(false);
		herbLastMatch = null;
	}

	// ------------------------------------------------------------------ bank filter

	/** Turns the bank filter on for one run, or off. Called from the panel or the bank's menu. */
	void setBankFilter(TreeRunningConfig.BankFilter mode)
	{
		setSetting("bankFilter", mode);
		clientThread.invokeLater(() ->
		{
			if (mode == TreeRunningConfig.BankFilter.OFF)
			{
				String active = bankTagsService.getActiveTag();
				if (TREE_TAG.equals(active) || HERB_TAG.equals(active))
				{
					bankTagsService.closeBankTag();
				}
			}
			else if (isBankOpen())
			{
				openBankFilter(mode);
			}
		});
	}

	private void openBankFilter()
	{
		openBankFilter(config.bankFilter());
	}

	private void openBankFilter(TreeRunningConfig.BankFilter mode)
	{
		if (mode == TreeRunningConfig.BankFilter.OFF)
		{
			return;
		}
		String tag = mode == TreeRunningConfig.BankFilter.TREE ? TREE_TAG : HERB_TAG;
		bankTagsService.openBankTag(tag, BankTagsService.OPTION_HIDE_TAG_NAME | BankTagsService.OPTION_NO_LAYOUT);
		debug.log(client.getTickCount(), "Bank filter opened: " + tag + " ("
			+ (mode == TreeRunningConfig.BankFilter.TREE ? treeTagItems.size() : herbTagItems.size()) + " item IDs), active tag now "
			+ bankTagsService.getActiveTag());
	}

	private boolean isBankOpen()
	{
		Widget w = client.getWidget(InterfaceID.Bankmain.ITEMS);
		return w != null && !w.isHidden() && client.getItemContainer(InventoryID.BANK) != null;
	}

	/** Item IDs (with their charged variants) for a stop's teleport item. */
	private static Collection<Integer> carryItemIds(String name)
	{
		List<Integer> ids = new ArrayList<>();
		if (name == null)
		{
			return ids;
		}
		switch (name)
		{
			case "Teleport crystal":
				ids.add(ItemID.MOURNING_TELEPORT_CRYSTAL_1);
				ids.add(ItemID.MOURNING_TELEPORT_CRYSTAL_2);
				ids.add(ItemID.MOURNING_TELEPORT_CRYSTAL_3);
				ids.add(ItemID.MOURNING_TELEPORT_CRYSTAL_4);
				ids.add(ItemID.MOURNING_TELEPORT_CRYSTAL_5);
				ids.add(ItemID.PRIF_TELEPORT_CRYSTAL);
				break;
			case "Digsite pendant":
				ids.add(ItemID.NECKLACE_OF_DIGSITE_1);
				ids.add(ItemID.NECKLACE_OF_DIGSITE_2);
				ids.add(ItemID.NECKLACE_OF_DIGSITE_3);
				ids.add(ItemID.NECKLACE_OF_DIGSITE_4);
				ids.add(ItemID.NECKLACE_OF_DIGSITE_5);
				break;
			case "Pendant of Ates":
				ids.add(ItemID.PENDANT_OF_ATES);
				break;
			default:
				break;
		}
		return ids;
	}

	private void updateTagItems(List<RouteItem> items, Set<String> done, List<HerbTask> herbTasks, Set<String> herbDone)
	{
		Set<Integer> tree = new HashSet<>();
		tree.add(ItemID.SPADE);
		tree.add(ItemID.COINS);
		for (RouteItem item : items)
		{
			if (item.isBank() || !item.isDue() || done.contains(item.getKey()))
			{
				continue;
			}
			CropType crop = item.getTask().getCrop();
			tree.add(crop.getPlantedItem().getId());
			if (crop.getPayment() != null)
			{
				tree.add(crop.getPayment().getId());
			}
			tree.addAll(carryItemIds(item.getStep().getCarryItem()));
		}

		Set<Integer> herb = new HashSet<>();
		herb.add(ItemID.SPADE);
		herb.add(ItemID.DIBBER);
		herb.add(ItemID.RAKE);
		herb.add(ItemID.FAIRY_ENCHANTED_SECATEURS);
		Compost compost = config.compost();
		if (compost.isBottomless())
		{
			herb.add(ItemID.BOTTOMLESS_COMPOST_BUCKET_FILLED);
			herb.add(ItemID.BOTTOMLESS_COMPOST_BUCKET);
		}
		else if (compost.getItemId() > 0)
		{
			herb.add(compost.getItemId());
		}
		for (HerbTask task : herbTasks)
		{
			if (!task.isDue() || task.isDone(herbDone, HerbTask.PLANT))
			{
				continue;
			}
			if (task.getHerb() != null)
			{
				herb.add(task.getHerb().getSeedId());
			}
			else if (task.isCactus())
			{
				if (task.hasStep(HerbTask.PLANT))
				{
					herb.add(task.getCactus().getSeedId());
				}
				if (task.hasStep(HerbTask.PAY))
				{
					herb.add(task.getCactus().getPaymentId());
				}
			}
			else
			{
				herb.add(task.getAllotmentCrop().getSeedId());
				if (config.payForAllotments())
				{
					herb.add(task.getAllotmentCrop().getPaymentId());
				}
			}
		}
		// Seeds and teleports have charged or noted variants; show every form.
		treeTagItems = withVariations(tree);
		herbTagItems = withVariations(herb);
	}

	private static Set<Integer> withVariations(Set<Integer> ids)
	{
		Set<Integer> all = new HashSet<>(ids);
		for (int id : ids)
		{
			all.addAll(ItemVariationMapping.getVariations(ItemVariationMapping.map(id)));
		}
		return Collections.unmodifiableSet(all);
	}

	// ------------------------------------------------------------------ hint arrow

	private void updateHintArrow()
	{
		if (!config.hintArrow())
		{
			return;
		}
		WorldPoint target = null;
		RouteItem next = data.nextItem();
		if (next != null && !next.isBank())
		{
			GameObject object = patchObjects.get(next.getTask().getKey());
			if (object != null)
			{
				target = object.getWorldLocation();
			}
		}
		if (target == null)
		{
			clearOurHintArrow();
		}
		else if (!target.equals(ourHintArrow))
		{
			client.setHintArrow(target);
			ourHintArrow = target;
		}
	}

	private void clearOurHintArrow()
	{
		if (ourHintArrow != null && client.hasHintArrow() && ourHintArrow.equals(client.getHintArrowPoint()))
		{
			client.clearHintArrow();
		}
		ourHintArrow = null;
	}

	// ------------------------------------------------------------------ panel actions (called from Swing)

	void toggleTask(String key)
	{
		clientThread.invokeLater(() ->
		{
			if (state.done.remove(key))
			{
				state.tickedAt.remove(key);
			}
			else
			{
				startIfNeeded(client.getTickCount());
				if (key.startsWith("bank:"))
				{
					state.done.add(key);
				}
				else
				{
					for (RunTask task : currentTasks(buildSettings()))
					{
						if (task.getKey().equals(key))
						{
							markDone(task);
							break;
						}
					}
				}
			}
			saveState();
			refresh();
		});
	}

	void startNewRun()
	{
		clientThread.invokeLater(() ->
		{
			endRun();
			beginRun(client.getSkillExperience(Skill.FARMING));
			saveState();
			refresh();
		});
	}

	void finishRun()
	{
		clientThread.invokeLater(() ->
		{
			endRun();
			saveState();
			refresh();
		});
	}

	void deleteRun(int index)
	{
		clientThread.invokeLater(() ->
		{
			if (index >= 0 && index < state.runs.size())
			{
				state.runs.remove(index);
				saveState();
				refresh();
			}
		});
	}

	void clearHistory()
	{
		clientThread.invokeLater(() ->
		{
			state.runs.clear();
			saveState();
			refresh();
		});
	}

	/**
	 * Ticks or unticks a herb-run step by hand. For allotments it's the step on every
	 * allotment at the location: unticks them all if all are done, otherwise ticks them all.
	 */
	void toggleHerbStep(List<String> stepKeys)
	{
		clientThread.invokeLater(() ->
		{
			if (state.herbDone.containsAll(stepKeys))
			{
				state.herbDone.removeAll(stepKeys);
			}
			else
			{
				startHerbRunIfNeeded();
				state.herbDone.addAll(stepKeys);
				state.herbLastTickAt = System.currentTimeMillis();
			}
			saveState();
			refresh();
		});
	}

	void startNewHerbRun()
	{
		clientThread.invokeLater(() ->
		{
			endHerbRun();
			beginHerbRun();
			saveState();
			refresh();
		});
	}

	void finishHerbRun()
	{
		clientThread.invokeLater(() ->
		{
			endHerbRun();
			saveState();
			refresh();
		});
	}

	void deleteHerbRun(int index)
	{
		clientThread.invokeLater(() ->
		{
			if (index >= 0 && index < state.herbRuns.size())
			{
				state.herbRuns.remove(index);
				saveState();
				refresh();
			}
		});
	}

	void clearHerbHistory()
	{
		clientThread.invokeLater(() ->
		{
			state.herbRuns.clear();
			saveState();
			refresh();
		});
	}

	// ------------------------------------------------------------------ settings

	void setSetting(String key, Object value)
	{
		configManager.setConfiguration(TreeRunningConfig.GROUP, key, value);
	}

	boolean isPatchEnabled(PatchLocation location)
	{
		String key = TreeRunningConfig.PATCH_KEYS.get(location);
		String value = key == null ? null : configManager.getConfiguration(TreeRunningConfig.GROUP, key);
		return value == null ? !location.isOffByDefault() : Boolean.parseBoolean(value);
	}

	boolean isCactusEnabled(HerbLocation location)
	{
		switch (location)
		{
			case FARMING_GUILD:
				return config.cactusFarmingGuild();
			case AL_KHARID:
				return config.cactusAlKharid();
			default:
				return false;
		}
	}

	/** Whether a stop on the herb route has anything switched on. */
	boolean isHerbStopEnabled(HerbLocation location)
	{
		return isHerbEnabled(location) || isCactusEnabled(location);
	}

	boolean isHerbEnabled(HerbLocation location)
	{
		if (!location.hasHerbPatch())
		{
			return false;
		}
		return herbFlag(TreeRunningConfig.HERB_ENABLED_KEYS, location, location != HerbLocation.HARMONY_ISLAND);
	}

	private boolean herbFlag(Map<HerbLocation, String> keys, HerbLocation location, boolean fallback)
	{
		String value = configManager.getConfiguration(TreeRunningConfig.GROUP, keys.get(location));
		return value == null ? fallback : Boolean.parseBoolean(value);
	}

	private HerbType herbChoice(HerbLocation location)
	{
		String value = configManager.getConfiguration(TreeRunningConfig.GROUP, TreeRunningConfig.HERB_CHOICE_KEYS.get(location));
		if (value != null)
		{
			try
			{
				return HerbType.valueOf(value);
			}
			catch (IllegalArgumentException e)
			{
				// fall through to the default
			}
		}
		return HerbType.RANARR;
	}

	List<BankStop> getBankStops()
	{
		List<BankStop> copy = new ArrayList<>();
		for (BankStop b : bankStops)
		{
			copy.add(new BankStop(b.id, b.getRouteStep(), b.before, b.name));
		}
		return copy;
	}

	void saveBankStops(List<BankStop> stops)
	{
		bankStops = Collections.unmodifiableList(new ArrayList<>(stops));
		setSetting("bankStops", gson.toJson(stops));
	}

	static BankStop newBankStop(RouteStep step)
	{
		return new BankStop(UUID.randomUUID().toString().substring(0, 8), step, true, "");
	}

	RouteOrder getRouteOrder()
	{
		return routeOrder;
	}

	HerbOrder getHerbOrder()
	{
		return herbOrder;
	}

	void saveHerbOrder(HerbOrder order)
	{
		herbOrder = order;
		setSetting("herbOrder", gson.toJson(order.names()));
	}

	/** Your herb lists; until you change them, the herbs you had picked for each patch. */
	HerbPriority getHerbPriority()
	{
		HerbPriority saved = herbPriority;
		return saved != null ? saved : HerbPriority.fromChoices(this::herbChoice);
	}

	void saveHerbPriority(HerbPriority priority)
	{
		herbPriority = priority;
		setSetting("herbPriority", gson.toJson(priority.toSaved()));
	}

	void saveRouteOrder(RouteOrder order)
	{
		routeOrder = order;
		setSetting("stopOrder", gson.toJson(order.stopNames()));
		setSetting("patchOrder", gson.toJson(order.patchNames()));
	}

	String travelNote(RouteStep step)
	{
		String own = travelNotes.get(step);
		return own != null ? own : step.getTravel();
	}

	Map<RouteStep, String> getTravelNotes()
	{
		Map<RouteStep, String> copy = new EnumMap<>(RouteStep.class);
		copy.putAll(travelNotes);
		return copy;
	}

	Map<HerbLocation, String> getHerbTravelNotes()
	{
		Map<HerbLocation, String> copy = new EnumMap<>(HerbLocation.class);
		copy.putAll(herbTravelNotes);
		return copy;
	}

	String travelNote(HerbLocation location)
	{
		String own = herbTravelNotes.get(location);
		return own != null ? own : location.getTravel();
	}

	/** Saves the tree-stop and herb-patch travel notes you typed (both in one setting). */
	void saveTravelNotes(Map<RouteStep, String> notes, Map<HerbLocation, String> herbNotes)
	{
		Map<RouteStep, String> copy = new EnumMap<>(RouteStep.class);
		copy.putAll(notes);
		travelNotes = Collections.unmodifiableMap(copy);
		Map<HerbLocation, String> herbCopy = new EnumMap<>(HerbLocation.class);
		herbCopy.putAll(herbNotes);
		herbTravelNotes = Collections.unmodifiableMap(herbCopy);
		Map<String, String> byName = new HashMap<>();
		for (Map.Entry<RouteStep, String> e : notes.entrySet())
		{
			byName.put(e.getKey().name(), e.getValue());
		}
		for (Map.Entry<HerbLocation, String> e : herbNotes.entrySet())
		{
			byName.put(HERB_TRAVEL_PREFIX + e.getKey().name(), e.getValue());
		}
		setSetting("travelText", gson.toJson(byName));
	}

	private void loadBankStops()
	{
		List<BankStop> loaded = new ArrayList<>();
		try
		{
			List<BankStop> parsed = gson.fromJson(config.bankStops(), new TypeToken<List<BankStop>>()
			{
			}.getType());
			if (parsed != null)
			{
				for (BankStop b : parsed)
				{
					if (b != null && b.id != null && b.getRouteStep() != null)
					{
						loaded.add(b);
					}
				}
			}
		}
		catch (JsonParseException e)
		{
			log.warn("Couldn't read saved bank stops", e);
		}
		bankStops = Collections.unmodifiableList(loaded);
	}

	private void loadRouteOrder()
	{
		try
		{
			List<String> stops = gson.fromJson(config.stopOrder(), new TypeToken<List<String>>()
			{
			}.getType());
			Map<String, List<String>> patches = gson.fromJson(config.patchOrder(), new TypeToken<Map<String, List<String>>>()
			{
			}.getType());
			routeOrder = RouteOrder.fromNames(stops, patches);
		}
		catch (JsonParseException e)
		{
			log.warn("Couldn't read saved route order", e);
			routeOrder = RouteOrder.defaults();
		}
	}

	private void loadHerbOrder()
	{
		try
		{
			herbOrder = HerbOrder.fromNames(gson.fromJson(config.herbOrder(), new TypeToken<List<String>>()
			{
			}.getType()));
		}
		catch (JsonParseException e)
		{
			log.warn("Couldn't read saved herb order", e);
			herbOrder = HerbOrder.defaults();
		}
	}

	private void loadHerbPriority()
	{
		try
		{
			herbPriority = HerbPriority.fromSaved(gson.fromJson(config.herbPriority(), new TypeToken<Map<String, List<String>>>()
			{
			}.getType()));
		}
		catch (JsonParseException e)
		{
			log.warn("Couldn't read saved herb lists", e);
			herbPriority = null;
		}
	}

	private void loadTravelNotes()
	{
		Map<RouteStep, String> notes = new EnumMap<>(RouteStep.class);
		Map<HerbLocation, String> herbNotes = new EnumMap<>(HerbLocation.class);
		try
		{
			Map<String, String> byName = gson.fromJson(config.travelText(), new TypeToken<Map<String, String>>()
			{
			}.getType());
			if (byName != null)
			{
				for (RouteStep step : RouteStep.values())
				{
					String note = byName.get(step.name());
					if (note != null)
					{
						notes.put(step, note);
					}
				}
				for (HerbLocation location : HerbLocation.values())
				{
					String note = byName.get(HERB_TRAVEL_PREFIX + location.name());
					if (note != null)
					{
						herbNotes.put(location, note);
					}
				}
			}
		}
		catch (JsonParseException e)
		{
			log.warn("Couldn't read saved travel notes", e);
		}
		travelNotes = Collections.unmodifiableMap(notes);
		herbTravelNotes = Collections.unmodifiableMap(herbNotes);
	}

	// ------------------------------------------------------------------ planning

	private PlanSettings buildSettings()
	{
		Map<PatchType, CropType> crops = new EnumMap<>(PatchType.class);
		crops.put(PatchType.TREE, config.treeCrop().crop());
		crops.put(PatchType.FRUIT_TREE, config.fruitCrop().crop());
		crops.put(PatchType.HARDWOOD, config.hardwoodCrop().crop());
		crops.put(PatchType.CALQUAT, CropType.CALQUAT);
		crops.put(PatchType.CELASTRUS, CropType.CELASTRUS);
		crops.put(PatchType.REDWOOD, CropType.REDWOOD);
		crops.put(PatchType.HESPORI, CropType.HESPORI);
		crops.put(PatchType.CRYSTAL, CropType.CRYSTAL);

		Set<PatchLocation> enabled = EnumSet.noneOf(PatchLocation.class);
		for (PatchLocation location : PatchLocation.values())
		{
			if (isPatchEnabled(location))
			{
				enabled.add(location);
			}
		}
		// A Farming Guild contract replaces your choice at the Guild patch of its type.
		Map<PatchLocation, CropType> overrides = new EnumMap<>(PatchLocation.class);
		CropType contract = contractTree;
		if (config.farmingContract() && contract != null)
		{
			for (PatchLocation location : PatchLocation.values())
			{
				if (location.getStep() == RouteStep.FARMING_GUILD && location.getPatchType() == contract.getPatchType())
				{
					overrides.put(location, contract);
				}
			}
		}
		return new PlanSettings(crops, enabled, goalXp(), config.runsPerDay(), overrides);
	}

	private HerbSettings buildHerbSettings(int level, IntUnaryOperator owned, long now)
	{
		// The herbs are chosen at the end, from your lists and the seeds you have.
		Map<HerbLocation, HerbType> herbs = new EnumMap<>(HerbLocation.class);
		Set<HerbLocation> enabled = EnumSet.noneOf(HerbLocation.class);
		Set<HerbLocation> allotments = EnumSet.noneOf(HerbLocation.class);
		Set<HerbLocation> cactus = EnumSet.noneOf(HerbLocation.class);
		for (HerbLocation location : HerbLocation.values())
		{
			if (isCactusEnabled(location))
			{
				cactus.add(location);
			}
			if (!location.hasHerbPatch())
			{
				continue;
			}
			if (isHerbEnabled(location))
			{
				enabled.add(location);
			}
			if (location.getAllotmentCount() > 0 && herbFlag(TreeRunningConfig.ALLOTMENT_KEYS, location, false))
			{
				allotments.add(location);
			}
		}
		double items = (config.magicSecateurs() ? 0.10 : 0) + (config.farmingCape() ? 0.05 : 0);
		HerbSettings settings = new HerbSettings(herbs, enabled, allotments, config.allotmentCrop(), config.payForAllotments(), config.compost(),
			level, items, config.kandarinDiary().bonus(), config.kourendHard(), !config.ironmanSeeds(),
			config.compostOrder() == TreeRunningConfig.CompostOrder.BEFORE_PLANTING, herbOrder.getLocations())
			.withCactus(cactus, config.cactusCrop(), config.cactusMode() == TreeRunningConfig.CactusMode.REPLANT, config.payForCactus());

		// A Farming Guild contract replaces the lists at the Guild patch.
		HerbType contract = contractHerb;
		Map<HerbLocation, HerbType> fixed = config.farmingContract() && contract != null
			? Collections.singletonMap(HerbLocation.FARMING_GUILD, contract) : Collections.emptyMap();
		// Until your bank has been seen, don't claim you're out of anything.
		ToIntFunction<HerbType> seeds = state.bankSeenAt == 0 ? herb -> Integer.MAX_VALUE : herb -> owned.applyAsInt(herb.getSeedId());
		return HerbPlanner.planSeeds(settings, getHerbPriority(), fixed, seeds, state.seen, state.herbDone, now);
	}

	private int goalXp()
	{
		return config.goalType() == TreeRunningConfig.GoalType.XP
			? Math.max(1, Math.min(200_000_000, config.goalXp()))
			: XpTable.xpForLevel(Math.max(2, Math.min(99, config.goalLevel())));
	}

	/** The run's patches in route order, with what you last saw of each. */
	private List<RunTask> currentTasks(PlanSettings settings)
	{
		long now = System.currentTimeMillis();
		List<RunTask> tasks = RunPlanner.buildTasks(settings, client.getRealSkillLevel(Skill.FARMING), state.plantedAt, now);
		return routeOrder.sort(RunPlanner.applySeen(tasks, state.seen, state.plantedAt, now, clock()));
	}

	private long price(int itemId)
	{
		return itemManager.getItemPriceWithSource(itemId, true);
	}

	/** Recomputes everything shown in the panel and overlays. Must run on the client thread. */
	private void refresh()
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			publish(PanelData.EMPTY);
			return;
		}

		finishIfStale();

		PlanSettings settings = buildSettings();
		int xp = client.getSkillExperience(Skill.FARMING);
		int level = client.getRealSkillLevel(Skill.FARMING);
		int goalXp = settings.getGoalXp();
		long now = System.currentTimeMillis();

		List<Integer> runXp = new ArrayList<>();
		for (RunRecord r : state.runs)
		{
			runXp.add(r.xp);
		}
		XpProjection planned = XpProjection.toGoal(xp, settings);
		int counted = Math.min(config.averageOver(), runXp.size());
		double actual = XpProjection.averageOfRecent(runXp, config.averageOver());

		boolean fromActual = actual > 0;
		int runsLeft = fromActual ? XpProjection.runsAtRate(xp, goalXp, actual) : planned.getRuns();
		if (runsLeft < 0 || (!fromActual && !planned.reachesGoal()))
		{
			runsLeft = -1;
		}

		Map<CropType, Integer> plantings = runsLeft > 0
			? XpProjection.forRuns(xp, runsLeft, settings).getPlantings()
			: Collections.emptyMap();
		Map<Integer, Integer> bank = state.bank;
		Map<Integer, Integer> vault = state.vault;
		Map<Integer, Integer> inv = inventory;
		Map<Integer, Integer> seedBox = state.seedBox;
		IntUnaryOperator owned = id -> bank.getOrDefault(id, 0) + vault.getOrDefault(id, 0) + inv.getOrDefault(id, 0)
			+ seedBox.getOrDefault(id, 0);
		List<SupplyCalculator.SupplyLine> supplies = SupplyCalculator.compute(plantings, owned,
			id -> vault.getOrDefault(id, 0), id -> itemManager.getItemPriceWithSource(id, true));

		List<RunTask> tasks = currentTasks(settings);
		// What you harvest was planted on an earlier run, so count every crop's produce, not just
		// the crops chosen now.
		runProduce = produceItems;
		HerbSettings herbSettings = buildHerbSettings(level, owned, now);
		List<HerbTask> herbTasks = HerbPlanner.buildTasks(herbSettings, state.seen, now);

		PanelData d = new PanelData();
		d.loggedIn = true;
		d.currentXp = xp;
		d.level = level;
		d.goalType = config.goalType();
		d.goalLevel = config.goalLevel();
		d.goalXp = goalXp;
		d.plannedXpPerRun = planned.getAverageXpPerRun();
		d.plannedRuns = planned.reachesGoal() ? planned.getRuns() : -1;
		d.actualXpPerRun = actual;
		d.actualRunsCounted = counted;
		d.runsLeft = runsLeft;
		d.runsLeftFromActual = fromActual;
		d.runsPerDay = settings.getRunsPerDay();
		d.tasks = tasks;
		d.items = Route.build(tasks, bankStops, routeOrder);
		d.done = new HashSet<>(state.done);
		d.runActive = state.active;
		d.runStartedAt = state.startedAt;
		d.runXpSoFar = state.active ? Math.max(0, xp - state.startXp) : 0;
		d.lastMatch = lastMatch;
		d.needs = RunNeeds.compute(tasks, d.done, id -> inv.getOrDefault(id, 0));
		d.slots = InventoryFit.slotsFor(d.items, d.done);
		d.overflow = InventoryFit.check(d.items, d.done);
		d.supplies = supplies;
		d.seedStock = SeedStock.compute(herbSettings, config.magicSecateurs(), owned,
			id -> itemManager.getItemPriceWithSource(id, true));
		d.bankSeenAt = state.bankSeenAt;
		d.vaultSeenAt = state.vaultSeenAt;
		d.runs = new ArrayList<>(state.runs);
		d.seen = new HashMap<>(state.seen);
		d.paid = new HashSet<>(state.paid);
		Set<String> unpaid = new HashSet<>();
		for (RunTask task : tasks)
		{
			if ((state.done.contains(task.getKey()) || state.treePlanted.containsKey(task.getKey())) && task.getCrop().getPayment() != null
				&& task.getLocation().getGardener() >= 0 && !state.paid.contains(task.getKey()))
			{
				unpaid.add(task.getKey());
			}
		}
		d.unpaid = unpaid;
		d.plantedAt = new HashMap<>(state.plantedAt);
		Map<RouteStep, String> travel = new EnumMap<>(RouteStep.class);
		for (RouteStep step : RouteStep.values())
		{
			travel.put(step, travelNote(step));
		}
		d.travel = travel;
		Map<HerbLocation, String> herbTravel = new EnumMap<>(HerbLocation.class);
		for (HerbLocation location : HerbLocation.values())
		{
			herbTravel.put(location, travelNote(location));
		}
		d.herbTravel = herbTravel;
		d.bankFilter = config.bankFilter();
		d.highlightGardeners = config.highlightGardeners();

		// Herbs
		Set<String> herbDone = new HashSet<>(state.herbDone);
		Map<Integer, Integer> carried = new HashMap<>(inv);
		equipment.forEach((k, v) -> carried.merge(k, v, Integer::sum));
		d.herbTasks = herbTasks;
		d.contracts = state.contracts.copy();
		d.contractStatus = state.contracts.status(now, clock());
		ContractCrop contract = d.contractStatus.crop;
		d.contractPaymentHave = contract == null || contract.getPaymentQuantity() == 0 ? 0 : owned.applyAsInt(contract.getPaymentId());
		{
			// Allotments and cactus patches planted this run whose gardener hasn't been paid.
			Set<String> unpaidAllotments = new HashSet<>();
			for (HerbTask task : herbTasks)
			{
				boolean allotment = task.isAllotment() && config.payForAllotments() && task.getLocation().getAllotmentGardener() >= 0;
				if (!allotment && !(task.isCactus() && config.payForCactus()))
				{
					continue;
				}
				for (String patch : task.getPatchKeys())
				{
					if (herbDone.contains(HerbTask.stepKey(patch, HerbTask.PLANT)) && !state.paid.contains(patch))
					{
						unpaidAllotments.add(patch);
					}
				}
			}
			d.unpaidAllotments = unpaidAllotments;
		}
		d.herbDone = herbDone;
		d.composted = new HashSet<>(state.composted);
		d.herbActive = state.herbActive;
		d.herbStartedAt = state.herbStartedAt;
		d.herbNeeds = HerbPlanner.needs(herbTasks, herbDone, herbSettings, id -> carried.getOrDefault(id, 0));
		d.compost = herbSettings.compost;
		d.compostCarried = herbSettings.compost.isBottomless()
			? carried.getOrDefault(ItemID.BOTTOMLESS_COMPOST_BUCKET_FILLED, 0) > 0 : true;
		d.secateursExpected = config.magicSecateurs();
		d.secateursCarried = carried.getOrDefault(ItemID.FAIRY_ENCHANTED_SECATEURS, 0) > 0;
		d.herbPicked = state.herbPicked;
		d.herbValue = state.herbValue;
		d.herbCost = state.herbCost;
		d.herbSeedCost = state.herbSeedCost;
		d.herbCompostCost = state.herbCompostCost;
		d.herbSeeds = new java.util.LinkedHashMap<>(state.herbSeeds);
		d.countSeeds = !config.ironmanSeeds();
		long[] treeTotals = treeTotals();
		d.treeSeedCost = treeTotals[0];
		d.treePaymentCost = treeTotals[1];
		d.treeValue = treeTotals[2];
		d.treeSaplings = new java.util.LinkedHashMap<>(state.treeSaplings);
		d.treePlanted = state.treePlanted.size();
		int treeDue = 0;
		for (RunTask task : tasks)
		{
			if (task.isDue() || state.done.contains(task.getKey()))
			{
				treeDue++;
			}
		}
		d.treeDue = treeDue;
		d.herbXp = state.herbXp;
		d.herbRuns = new ArrayList<>(state.herbRuns);
		d.herbLastMatch = herbLastMatch;
		d.picker = HerbPlanner.picker(herbSettings, id -> itemManager.getItemPriceWithSource(id, true));
		Map<String, Long> perPatch = new HashMap<>();
		for (HerbTask task : herbTasks)
		{
			if (task.getHerb() != null)
			{
				perPatch.put(task.getKey(), HerbPlanner.estimate(task.getHerb(), task.getLocation(), herbSettings,
					id -> itemManager.getItemPriceWithSource(id, true)).getProfit());
			}
		}
		d.herbEstimates = perPatch;
		d.herbXpPerRun = HerbPlanner.xpPerRun(herbSettings);
		d.herbRunsPerDay = config.herbRunsPerDay();
		if (config.herbsOnTheWay())
		{
			Map<RouteStep, List<HerbTask>> onTheWay = new EnumMap<>(RouteStep.class);
			for (HerbTask task : herbTasks)
			{
				RouteStep step = task.getLocation().getTreeStep();
				if (step != null && task.isHerb() && task.isDue()
					&& task.getCondition() != PatchCondition.UNKNOWN)
				{
					onTheWay.computeIfAbsent(step, s -> new ArrayList<>()).add(task);
				}
			}
			d.onTheWay = onTheWay;
		}

		// Profit
		d.lifetimeTreeProfit = RunRecord.lifetimeProfit(state.runs);
		d.lifetimeHerbProfit = RunRecord.lifetimeProfit(state.herbRuns);
		d.lastTreeRun = RunRecord.lastWithProfit(state.runs);
		d.lastHerbRun = RunRecord.lastWithProfit(state.herbRuns);

		updateTagItems(d.items, d.done, herbTasks, herbDone);
		notifyHerbsGrown(herbTasks);
		publish(d);
	}

	/** One notification each time all your herb patches have finished growing. */
	private void notifyHerbsGrown(List<HerbTask> herbTasks)
	{
		if (!config.herbNotify())
		{
			return;
		}
		long allReady = 0;
		int herbPatches = 0;
		for (HerbTask task : herbTasks)
		{
			if (!task.isHerb())
			{
				continue;
			}
			herbPatches++;
			if (!task.isDue())
			{
				return;
			}
			SeenPatch s = state.seen.get(task.getKey());
			if (s == null)
			{
				return;
			}
			allReady = Math.max(allReady, s.readyBy());
		}
		if (herbPatches > 0 && allReady > 0 && allReady > state.herbNotifiedFor)
		{
			state.herbNotifiedFor = allReady;
			saveState();
			notifier.notify("Your herb patches should be ready to pick.");
		}
	}

	private void publish(PanelData snapshot)
	{
		if (snapshot != PanelData.EMPTY)
		{
			snapshot.tagKey = treeTagItems.hashCode() * 31 + herbTagItems.hashCode();
		}
		PanelData previous = data;
		data = snapshot;
		if (panel != null)
		{
			SwingUtilities.invokeLater(() -> panel.update(snapshot));
		}
		// Keep an open filter up to date as patches are done.
		if (previous != null && isBankOpen())
		{
			String active = bankTagsService.getActiveTag();
			if ((TREE_TAG.equals(active) || HERB_TAG.equals(active)) && previous.tagKey != snapshot.tagKey)
			{
				openBankFilter();
			}
		}
	}

	// ------------------------------------------------------------------ helpers

	private int currentRegion()
	{
		WorldPoint point = playerLocation();
		return point == null ? -1 : point.getRegionID();
	}

	private WorldPoint playerLocation()
	{
		Player player = client.getLocalPlayer();
		if (player == null)
		{
			return null;
		}
		return client.getTopLevelWorldView().isInstance()
			? WorldPoint.fromLocalInstance(client, player.getLocalLocation())
			: player.getWorldLocation();
	}

	private String where()
	{
		WorldPoint p = playerLocation();
		return p == null ? "unknown" : "region " + p.getRegionID() + " (" + p.getX() + "," + p.getY() + "," + p.getPlane() + ")";
	}

	private Map<Integer, Integer> countTracked(ItemContainer container)
	{
		Item[] items = container == null ? new Item[0] : container.getItems();
		int[] ids = new int[items.length];
		int[] quantities = new int[items.length];
		for (int i = 0; i < items.length; i++)
		{
			ids[i] = items[i].getId();
			quantities[i] = items[i].getQuantity();
		}
		return ItemTally.count(ids, quantities, this::isPlaceholder, itemManager::canonicalize, trackedItems::contains);
	}

	private boolean isPlaceholder(int id)
	{
		return itemManager.getItemComposition(id).getPlaceholderTemplateId() != -1;
	}

	/** For the debug log: what the seed vault reports for each sapling, to check counts against. */
	private void logVaultSaplings(ItemContainer container)
	{
		if (container == null)
		{
			return;
		}
		for (Item item : container.getItems())
		{
			if (item.getId() > 0)
			{
				CropType crop = plantedItemToCrop.get(itemManager.canonicalize(item.getId()));
				if (crop != null)
				{
					debug.log(client.getTickCount(), "Seed vault: " + item.getQuantity() + "x " + crop.getPlantedItem().getName()
						+ (isPlaceholder(item.getId()) ? " (empty placeholder, not counted)" : ""));
				}
			}
		}
	}

	private Map<Integer, Integer> countAll(ItemContainer container)
	{
		Map<Integer, Integer> counts = new HashMap<>();
		if (container != null)
		{
			for (Item item : container.getItems())
			{
				if (item.getId() > 0)
				{
					counts.merge(item.getId(), item.getQuantity(), Integer::sum);
				}
			}
		}
		return counts;
	}

	private void loadState()
	{
		String json = configManager.getRSProfileConfiguration(TreeRunningConfig.GROUP, STATE_KEY);
		RunState loaded = null;
		if (json != null && !json.isEmpty())
		{
			try
			{
				loaded = gson.fromJson(json, RunState.class);
			}
			catch (JsonParseException e)
			{
				log.warn("Couldn't read saved farming run state, starting fresh", e);
			}
		}
		state = loaded != null ? loaded : new RunState();
		state.fillDefaults();
	}

	private void saveState()
	{
		configManager.setRSProfileConfiguration(TreeRunningConfig.GROUP, STATE_KEY, gson.toJson(state));
	}
}
