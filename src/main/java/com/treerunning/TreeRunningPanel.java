package com.treerunning;

import com.treerunning.core.BankStop;
import com.treerunning.core.HerbTask;
import com.treerunning.core.HerbOrder;
import com.treerunning.core.HerbPlanner;
import com.treerunning.core.HerbPriority;
import com.treerunning.core.RouteItem;
import com.treerunning.core.RouteOrder;
import com.treerunning.core.RunNeeds;
import com.treerunning.core.RunRecord;
import com.treerunning.core.RunTask;
import com.treerunning.core.SeenPatch;
import com.treerunning.core.SeedStock;
import com.treerunning.core.SupplyCalculator;
import com.treerunning.core.XpTable;
import com.treerunning.data.CropType;
import com.treerunning.data.HerbLocation;
import com.treerunning.data.HerbType;
import com.treerunning.data.PatchCondition;
import com.treerunning.data.PatchLocation;
import com.treerunning.data.PatchType;
import com.treerunning.data.RouteStep;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * Side panel with four tabs: XP (progress, profit, history and the route editor), Trees,
 * Herbs and Supplies. The gear tab holds the settings and the route editor.
 */
class TreeRunningPanel extends PluginPanel
{
	private static final NumberFormat NUM = NumberFormat.getIntegerInstance();
	private static final Color GOOD = new Color(0x6C, 0xC2, 0x4A);
	private static final Color BAD = new Color(0xE0, 0x6C, 0x5A);
	private static final Color WARN = new Color(0xE8, 0xC3, 0x4A);
	private static final Color MUTED = ColorScheme.MEDIUM_GRAY_COLOR;
	private static final Color BANK = TreeRunningOverlay.BANK;
	/** The name of a patch that isn't due yet: lighter than the "(Ready in ...)" note beside it. */
	private static final Color NOT_DUE_NAME = new Color(0xDC, 0xDC, 0xDC);
	private static final Color HERB = TreeRunningOverlay.HERB;
	private static final Color PAY = TreeRunningOverlay.PAY;
	private static final Color DF = new Color(0x7C, 0xC4, 0xFF);
	private static final int TEXT_WIDTH = 165;
	private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d, HH:mm");
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

	/** Patch type colors for the "This run needs" box. */
	private static final Map<PatchType, Color> TYPE_COLORS = new EnumMap<>(PatchType.class);

	static
	{
		TYPE_COLORS.put(PatchType.TREE, new Color(0x7F, 0xD3, 0x5C));
		TYPE_COLORS.put(PatchType.FRUIT_TREE, new Color(0xFF, 0x9E, 0x7A));
		TYPE_COLORS.put(PatchType.HARDWOOD, new Color(0xD2, 0xA6, 0x79));
		TYPE_COLORS.put(PatchType.CALQUAT, new Color(0xF0, 0xD2, 0x64));
		TYPE_COLORS.put(PatchType.CELASTRUS, new Color(0xC3, 0xA6, 0xF2));
		TYPE_COLORS.put(PatchType.REDWOOD, new Color(0xEF, 0x7D, 0x6B));
		TYPE_COLORS.put(PatchType.HESPORI, new Color(0x6F, 0xD8, 0xC6));
		TYPE_COLORS.put(PatchType.CRYSTAL, new Color(0x8F, 0xE3, 0xE8));
	}

	private final TreeRunningPlugin plugin;
	private final JPanel statsPanel = column();
	/** The Settings tab, and the boxes inside it that this class fills: route editor and herb travel notes. */
	private final JPanel settingsTab = column();
	private final JPanel routeBox = column();
	private final JPanel travelBox = column();
	private final JPanel routePanel = column();
	private final JPanel runTab = column();
	private final JPanel herbTab = column();
	private final JPanel priorityBox = column();
	private HerbPriority herbPriority;
	/** Herbs you can plant, best profit first, from the last update. For "Sort by profit". */
	private List<HerbType> herbsByProfit = Collections.emptyList();
	private final JPanel suppliesTab = column();

	/** True while the route editor is being filled in, so its listeners don't save. */
	private boolean loading;
	private List<BankStop> bankStops = new ArrayList<>();
	private final Timer bankSaveTimer;
	private Predicate<PatchLocation> patchEnabled = location -> true;
	private RouteOrder routeOrder = RouteOrder.defaults();
	private Map<RouteStep, String> travelNotes = new EnumMap<>(RouteStep.class);
	private Map<HerbLocation, String> herbTravelNotes = new EnumMap<>(HerbLocation.class);
	private HerbOrder herbOrder = HerbOrder.defaults();
	private Predicate<HerbLocation> herbEnabled = location -> true;
	private final JPanel herbPanel = column();
	private final Timer travelSaveTimer;

	TreeRunningPanel(TreeRunningPlugin plugin)
	{
		super(false);
		this.plugin = plugin;
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		bankSaveTimer = new Timer(500, e -> saveBankStops());
		bankSaveTimer.setRepeats(false);
		travelSaveTimer = new Timer(600, e -> saveTravelNotes());
		travelSaveTimer.setRepeats(false);

		JPanel xpTab = column();
		xpTab.add(statsPanel);

		JTabbedPane tabs = new JTabbedPane();
		// Five tabs must stay on one row in the 242 px side panel: tighter tabs (FlatLaf), scrolling if still too wide.
		tabs.putClientProperty("JTabbedPane.tabInsets", new java.awt.Insets(3, 7, 3, 7));
		tabs.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
		tabs.setFont(FontManager.getRunescapeSmallFont());
		tabs.addTab("XP", scroll(xpTab));
		tabs.addTab("Trees", scroll(runTab));
		tabs.addTab("Herbs", scroll(herbTab));
		tabs.addTab("Supplies", scroll(suppliesTab));
		// The settings tab is a gear, so it's narrower than the four named tabs.
		// FlatLaf reads JTabbedPane.tabInsets from a tab's own content too, so the gear gets less padding than the
		// text tabs and the others keep their size.
		javax.swing.JComponent settingsScroll = scroll(settingsTab);
		settingsScroll.putClientProperty("JTabbedPane.tabInsets", new java.awt.Insets(3, 3, 3, 3));
		tabs.addTab(null, new SettingsTab.GearIcon(ColorScheme.LIGHT_GRAY_COLOR), settingsScroll, "Settings");
		add(tabs, BorderLayout.CENTER);

		update(PanelData.EMPTY);
	}

	/** Redraws the parts that change with the game. The route editor is left alone so typing isn't interrupted. */
	void update(PanelData d)
	{
		herbsByProfit = d.picker.stream().map(HerbPlanner.Estimate::getHerb).collect(java.util.stream.Collectors.toList());
		buildStats(d);
		buildRun(d);
		buildHerbs(d);
		buildSupplies(d);
		revalidate();
		repaint();
	}

	/** Trees tab and overlay label: just the crop, plus East/Middle/West where a stop has several. */
	static String patchLabel(RunTask task)
	{
		String patch = task.getLocation().getPatchName();
		return task.getCrop().getDisplayName() + (patch != null ? " (" + patch + ")" : "") + (task.isContract() ? " · contract" : "");
	}

	// ------------------------------------------------------------------ XP tab: progress, profit, history

	private void buildStats(PanelData d)
	{
		statsPanel.removeAll();
		if (!d.loggedIn)
		{
			statsPanel.add(text("Log in and your Farming progress will show up here.", MUTED));
			return;
		}

		boolean byLevel = d.goalType == TreeRunningConfig.GoalType.LEVEL;
		statsPanel.add(heading(byLevel ? "Level " + d.level + " → " + d.goalLevel : "Goal: " + NUM.format(d.goalXp) + " XP"));
		if (!byLevel)
		{
			statsPanel.add(row("Current XP", NUM.format(d.currentXp) + " (level " + d.level + ")"));
		}

		int base = byLevel ? XpTable.xpForLevel(Math.min(d.level, d.goalLevel)) : 0;
		double span = Math.max(1, d.goalXp - base);
		JProgressBar bar = new JProgressBar(0, 1000);
		bar.setValue((int) (1000 * Math.max(0, Math.min(1, (d.currentXp - base) / span))));
		bar.setForeground(GOOD);
		bar.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		bar.setStringPainted(true);
		bar.setString(NUM.format(d.xpRemaining()) + " XP to go");
		bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
		bar.setAlignmentX(LEFT_ALIGNMENT);
		statsPanel.add(bar);
		statsPanel.add(Box.createVerticalStrut(6));

		if (d.xpRemaining() == 0)
		{
			statsPanel.add(text("You've reached your goal!" + (d.level >= 99 ? " Enjoy the cape!" : ""), GOOD));
		}
		else if (d.herbRunsPerDay > 0 && d.daysLeft() > 0)
		{
			int days = d.daysLeft();
			statsPanel.add(big(days + " days left"));
			statsPanel.add(text("With " + d.runsPerDay + " tree run" + (d.runsPerDay == 1 ? "" : "s") + " and "
				+ d.herbRunsPerDay + " herb run" + (d.herbRunsPerDay == 1 ? "" : "s") + " a day.", MUTED));
			statsPanel.add(row("Goal date", LocalDate.now().plusDays(days).format(DateTimeFormatter.ofPattern("MMM d, yyyy"))));
			if (d.runsLeft > 0)
			{
				statsPanel.add(row("Trees only", (int) Math.ceil(d.runsLeft / (double) d.runsPerDay) + " days"));
			}
		}
		else if (d.runsLeft > 0)
		{
			int days = (int) Math.ceil(d.runsLeft / (double) d.runsPerDay);
			statsPanel.add(big(d.runsLeft + " runs left"));
			statsPanel.add(row("Days left", String.valueOf(days)));
			statsPanel.add(row("Goal date", LocalDate.now().plusDays(days).format(DateTimeFormatter.ofPattern("MMM d, yyyy"))));
			statsPanel.add(text(d.runsLeftFromActual
				? "Based on your last " + d.actualRunsCounted + " run" + (d.actualRunsCounted == 1 ? "" : "s") + "."
				: "Planned estimate. Finish a run to switch to your real XP.", MUTED));
		}
		else
		{
			statsPanel.add(text("Your goal is out of reach with these crops and patches. Have a look at the gear tab to change them.", BAD));
		}

		statsPanel.add(Box.createVerticalStrut(6));
		statsPanel.add(heading("XP per run"));
		statsPanel.add(row("Tree run: your average", d.actualXpPerRun > 0 ? NUM.format(Math.round(d.actualXpPerRun)) : "–"));
		statsPanel.add(row("Tree run: planned", NUM.format(Math.round(d.plannedXpPerRun))));
		statsPanel.add(row("Herb run: estimate", d.herbXpPerRun > 0 ? NUM.format(Math.round(d.herbXpPerRun)) : "–"));
		if (d.runActive)
		{
			statsPanel.add(row("This tree run so far", NUM.format(d.runXpSoFar)));
		}

		statsPanel.add(Box.createVerticalStrut(6));
		statsPanel.add(heading("Profit"));
		long lifetime = d.lifetimeTreeProfit + d.lifetimeHerbProfit;
		statsPanel.add(gpRow("Lifetime", lifetime));
		statsPanel.add(gpRow("  Herb runs", d.lifetimeHerbProfit));
		statsPanel.add(gpRow("  Tree runs", d.lifetimeTreeProfit));
		statsPanel.add(d.lastHerbRun != null ? gpRow("Last herb run", d.lastHerbRun.profit()) : row("Last herb run", "–"));
		statsPanel.add(d.lastTreeRun != null ? gpRow("Last tree run", d.lastTreeRun.profit()) : row("Last tree run", "–"));

		statsPanel.add(Box.createVerticalStrut(6));
		statsPanel.add(heading("Tree run history"));
		addHistory(statsPanel, d.runs, i -> plugin.deleteRun(i), () -> plugin.clearHistory(), false);

		statsPanel.add(Box.createVerticalStrut(6));
		statsPanel.add(heading("Herb run history"));
		addHistory(statsPanel, d.herbRuns, i -> plugin.deleteHerbRun(i), () -> plugin.clearHerbHistory(), true);
	}

	private void addHistory(JPanel panel, List<RunRecord> runs, java.util.function.IntConsumer delete, Runnable clearAll, boolean herbs)
	{
		if (runs.isEmpty())
		{
			panel.add(text("No finished runs yet. Press Finish run when you're done and it'll show up here.", MUTED));
			return;
		}
		int shown = 0;
		for (int i = runs.size() - 1; i >= 0 && shown < 30; i--, shown++)
		{
			RunRecord run = runs.get(i);
			int index = i;
			String date = run.endedAt > 0 ? Instant.ofEpochMilli(run.endedAt).atZone(ZoneId.systemDefault()).format(WHEN) : "Earlier run";
			StringBuilder value = new StringBuilder(NUM.format(run.xp) + " XP");
			if (run.patches > 0)
			{
				value.append(" · ").append(run.patches);
			}
			long ms = run.durationMs();
			long best = RunRecord.bestTime(runs, run.patches);
			// The second line is in three parts, so only the profit or loss is coloured.
			String before = ms > 0 ? duration(ms) + (ms == best ? " (best)" : "") : "";
			String profit = "";
			Color profitColour = MUTED;
			StringBuilder after = new StringBuilder();
			if (run.profitTracked)
			{
				before += before.isEmpty() ? "" : " · ";
				profit = gp(run.profit());
				profitColour = run.profit() > 0 ? GOOD : run.profit() < 0 ? BAD : MUTED;
				if (herbs && run.picked > 0)
				{
					after.append(" · ").append(run.picked).append(" picked");
				}
				if (run.seedCost > 0)
				{
					after.append(" · seeds −").append(compact(run.seedCost));
				}
				if (!herbs && run.paymentCost > 0)
				{
					after.append(" · payments −").append(compact(run.paymentCost));
				}
			}
			JComponent second = before.isEmpty() && profit.isEmpty() ? null
				: historyDetails(before, profit, profitColour, after.toString());
			panel.add(historyRow(date, value.toString(), second, () -> delete.accept(index)));
		}
		if (runs.size() > 30)
		{
			panel.add(text((runs.size() - 30) + " older runs hidden.", MUTED));
		}
		JButton clear = button("Clear all history");
		clear.addActionListener(e -> clearAll.run());
		panel.add(Box.createVerticalStrut(4));
		panel.add(clear);
	}

	/** "14m · +61k · 27 picked", right-aligned, with the profit in its own colour. */
	private static JComponent historyDetails(String before, String profit, Color profitColour, String after)
	{
		JPanel line = new JPanel();
		line.setLayout(new BoxLayout(line, BoxLayout.X_AXIS));
		line.setOpaque(false);
		line.add(Box.createHorizontalGlue());
		line.add(small(before, MUTED));
		line.add(small(profit, profitColour));
		JLabel rest = small(after, MUTED);
		// The end of the line is what gets cut short when it doesn't all fit.
		rest.setMinimumSize(new Dimension(0, 0));
		line.add(rest);
		return line;
	}

	private static JPanel historyRow(String date, String value, JComponent second, Runnable delete)
	{
		JPanel outer = new JPanel(new BorderLayout(4, 0));
		outer.setOpaque(false);
		JPanel lines = new JPanel(new GridLayout(second == null ? 1 : 2, 1));
		lines.setOpaque(false);
		JPanel top = new JPanel(new BorderLayout(4, 0));
		top.setOpaque(false);
		top.add(small(date, ColorScheme.LIGHT_GRAY_COLOR), BorderLayout.WEST);
		top.add(number(value), BorderLayout.CENTER);
		lines.add(top);
		if (second != null)
		{
			lines.add(second);
		}
		outer.add(lines, BorderLayout.CENTER);
		JButton remove = tinyButton("✕", "Delete this run");
		remove.addActionListener(e -> delete.run());
		outer.add(remove, BorderLayout.EAST);
		outer.setMaximumSize(new Dimension(Integer.MAX_VALUE, second == null ? 20 : 34));
		outer.setAlignmentX(LEFT_ALIGNMENT);
		return outer;
	}

	// ------------------------------------------------------------------ Settings tab

	/**
	 * Builds the Settings tab from the config. Called once at startup, on the Swing thread, before the
	 * route editor is loaded into its boxes.
	 */
	void buildSettings(TreeRunningConfig config, java.util.function.BiConsumer<String, Object> writer)
	{
		Map<String, JComponent> extras = new java.util.LinkedHashMap<>();
		extras.put("route", routeBox);
		extras.put("travel", travelBox);
		extras.put("priority", priorityBox);
		new SettingsTab(config, writer).populate(settingsTab, extras);
		settingsTab.revalidate();
		settingsTab.repaint();
	}

	// ------------------------------------------------------------------ route editor

	/** Builds the route editor from the saved values. Called once at startup, on the Swing thread. */
	void loadRouteEditor()
	{
		loadRouteEditor(plugin.getBankStops(), plugin.getRouteOrder(), plugin.getHerbOrder(), plugin.getTravelNotes(),
			plugin.getHerbTravelNotes(), plugin::isPatchEnabled, plugin::isHerbStopEnabled);
		loadHerbPriority(plugin.getHerbPriority());
	}

	void loadRouteEditor(List<BankStop> stops, RouteOrder order, HerbOrder herbs, Map<RouteStep, String> travel,
		Map<HerbLocation, String> herbTravel,
		Predicate<PatchLocation> patchEnabled, Predicate<HerbLocation> herbEnabled)
	{
		loading = true;
		try
		{
			this.patchEnabled = patchEnabled;
			this.routeOrder = order;
			this.herbOrder = herbs;
			this.herbEnabled = herbEnabled;
			this.travelNotes = new EnumMap<>(RouteStep.class);
			this.travelNotes.putAll(travel);
			this.herbTravelNotes = new EnumMap<>(HerbLocation.class);
			this.herbTravelNotes.putAll(herbTravel);
			routeBox.removeAll();
			travelBox.removeAll();
			routeBox.add(text("Drag the grip (or use the arrows) to move a stop or a patch. Under each stop is its travel note, "
				+ "which you can rewrite. Add a bank stop wherever you like to restock. You can turn patches on or off in the "
				+ "other sections.", MUTED));
			bankStops = new ArrayList<>(stops);
			buildRoute();
			routeBox.add(routePanel);

			travelBox.add(text("Drag the grip (or use the arrows) to put your herb patches in the order you visit them. Under each "
				+ "one is its travel note: rewrite it, or clear it to hide it. Patches you've turned off are greyed out.", MUTED));
			buildHerbRoute();
			travelBox.add(herbPanel);
		}
		finally
		{
			loading = false;
		}
		revalidate();
		repaint();
	}

	private void buildRoute()
	{
		routePanel.removeAll();
		routePanel.setBorder(new EmptyBorder(0, 0, 0, 0));
		List<RouteStep> stops = routeOrder.getStops();
		List<RouteStep> shown = new ArrayList<>();
		for (RouteStep step : stops)
		{
			if (!routeOrder.getPatches(step).isEmpty())
			{
				shown.add(step);
			}
		}
		List<JComponent> stopBlocks = new ArrayList<>();
		for (int s = 0; s < stops.size(); s++)
		{
			RouteStep step = stops.get(s);
			List<PatchLocation> locations = routeOrder.getPatches(step);
			if (locations.isEmpty())
			{
				continue;
			}

			JPanel block = column();
			JLabel head = heading(step.getDisplayName());
			head.setForeground(ColorScheme.BRAND_ORANGE);
			block.add(Box.createVerticalStrut(6));
			DragHandle stopGrip = new DragHandle(stopBlocks, places -> moveRoute(movedStop(step, shown, places)));
			block.add(withArrows(head, s > 0, s < stops.size() - 1,
				() -> moveRoute(routeOrder.moveStop(step, -1)), () -> moveRoute(routeOrder.moveStop(step, 1)),
				"stop", stopGrip));
			block.add(travelField(step.getTravel(), travelNotes.containsKey(step) ? travelNotes.get(step) : step.getTravel(),
				text ->
				{
					if (text.equals(step.getTravel()))
					{
						travelNotes.remove(step);
					}
					else
					{
						travelNotes.put(step, text);
					}
				}));

			addBankEditors(block, step, true);
			List<JComponent> patchRows = new ArrayList<>();
			for (int p = 0; p < locations.size(); p++)
			{
				PatchLocation location = locations.get(p);
				String label = location.getPatchType().getDisplayName()
					+ (location.getPatchName() != null ? " (" + location.getPatchName() + ")" : "");
				boolean on = patchEnabled.test(location);
				JLabel box = small("  " + label + (on ? "" : " (off in settings)"), on ? Color.WHITE : MUTED);
				if (location.getRequirement() != null)
				{
					box.setToolTipText("Requires " + location.getRequirement());
				}
				if (locations.size() < 2)
				{
					block.add(box);
				}
				else
				{
					DragHandle grip = new DragHandle(patchRows, places -> moveRoute(movedPatch(location, places)));
					JComponent row = withArrows(box, p > 0, p < locations.size() - 1,
						() -> moveRoute(routeOrder.movePatch(location, -1)), () -> moveRoute(routeOrder.movePatch(location, 1)),
						"patch", grip);
					patchRows.add(row);
					block.add(row);
				}
			}
			addBankEditors(block, step, false);

			JButton add = button("+ Add bank stop");
			add.setToolTipText("Add a bank stop at " + step.getDisplayName());
			add.setForeground(MUTED);
			add.addActionListener(e ->
			{
				BankStop stop = TreeRunningPlugin.newBankStop(step);
				bankStops.add(stop);
				saveBankStops();
				buildRoute();
				routePanel.revalidate();
				routePanel.repaint();
			});
			block.add(add);
			stopBlocks.add(block);
			routePanel.add(block);
		}
	}

	/** The order after a stop was dragged past {@code places} of the stops that are shown (stops with no patches are hidden). */
	private RouteOrder movedStop(RouteStep step, List<RouteStep> shown, int places)
	{
		int from = shown.indexOf(step);
		RouteStep over = shown.get(Math.max(0, Math.min(shown.size() - 1, from + places)));
		RouteOrder order = routeOrder;
		while (order.getStops().indexOf(step) < order.getStops().indexOf(over))
		{
			order = order.moveStop(step, 1);
		}
		while (order.getStops().indexOf(step) > order.getStops().indexOf(over))
		{
			order = order.moveStop(step, -1);
		}
		return order;
	}

	private RouteOrder movedPatch(PatchLocation location, int places)
	{
		RouteOrder order = routeOrder;
		for (int i = 0; i < Math.abs(places); i++)
		{
			order = order.movePatch(location, places < 0 ? -1 : 1);
		}
		return order;
	}

	/** The herb patches in the order you visit them, each with its travel note, like the tree route. */
	private void buildHerbRoute()
	{
		herbPanel.removeAll();
		List<JComponent> blocks = new ArrayList<>();
		List<HerbLocation> order = herbOrder.getLocations();
		for (int i = 0; i < order.size(); i++)
		{
			HerbLocation location = order.get(i);
			boolean on = herbEnabled.test(location);
			JPanel block = column();
			block.add(Box.createVerticalStrut(6));
			JLabel name = small(location.getDisplayName() + (on ? "" : " (off in the settings)"),
				on ? ColorScheme.BRAND_ORANGE : MUTED);
			name.setFont(FontManager.getRunescapeBoldFont());
			DragHandle grip = new DragHandle(blocks, places -> moveHerb(herbOrder.move(location, places)));
			block.add(withArrows(name, i > 0, i < order.size() - 1, () -> moveHerb(herbOrder.move(location, -1)),
				() -> moveHerb(herbOrder.move(location, 1)), "patch", grip));
			block.add(travelField(location.getTravel(),
				herbTravelNotes.containsKey(location) ? herbTravelNotes.get(location) : location.getTravel(),
				text ->
				{
					if (text.equals(location.getTravel()))
					{
						herbTravelNotes.remove(location);
					}
					else
					{
						herbTravelNotes.put(location, text);
					}
				}));
			blocks.add(block);
			herbPanel.add(block);
		}
	}

	private void moveHerb(HerbOrder order)
	{
		herbOrder = order;
		plugin.saveHerbOrder(order);
		buildHerbRoute();
		herbPanel.revalidate();
		herbPanel.repaint();
	}

	private void moveRoute(RouteOrder order)
	{
		routeOrder = order;
		plugin.saveRouteOrder(order);
		buildRoute();
		routePanel.revalidate();
		routePanel.repaint();
	}

	// ------------------------------------------------------------------ herb priority

	/** Shows the herb lists in the gear tab. Call after the route editor, which sets the patch order. */
	void loadHerbPriority(HerbPriority priority)
	{
		herbPriority = priority;
		buildPriority();
	}

	private void buildPriority()
	{
		priorityBox.removeAll();
		priorityBox.add(text("Each herb patch plants the first herb on its list that you still have seeds for. "
			+ "Disease-free patches pick first, so they get the best seeds.", MUTED));
		addHerbList(true, "Disease-free patches");
		addHerbList(false, "Disease-prone patches");

		priorityBox.add(Box.createVerticalStrut(10));
		priorityBox.add(boldLine("Which list each patch uses"));
		priorityBox.add(text("Press a button to move that patch to the other list.", MUTED));
		for (HerbLocation location : herbOrder.getLocations())
		{
			if (!location.hasHerbPatch())
			{
				continue;
			}
			JPanel row = new JPanel(new BorderLayout(4, 0));
			row.setOpaque(false);
			row.add(small(location.getDisplayName(), herbEnabled.test(location) ? Color.WHITE : MUTED), BorderLayout.CENTER);
			JButton use = button(herbPriority.usesDiseaseFreeList(location) ? "Disease-free" : "Prone");
			use.setToolTipText(herbPriority.usesDiseaseFreeList(location) ? "Uses the disease-free list" : "Uses the disease-prone list");
			use.addActionListener(e -> savePriority(herbPriority.withSwapped(location)));
			row.add(use, BorderLayout.EAST);
			row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
			row.setAlignmentX(LEFT_ALIGNMENT);
			priorityBox.add(row);
		}
		priorityBox.revalidate();
		priorityBox.repaint();
	}

	private void addHerbList(boolean diseaseFree, String title)
	{
		List<HerbType> list = herbPriority.list(diseaseFree);
		priorityBox.add(Box.createVerticalStrut(10));
		priorityBox.add(boldLine(title));

		List<JComponent> blocks = new ArrayList<>();
		for (int i = 0; i < list.size(); i++)
		{
			HerbType herb = list.get(i);
			DragHandle grip = new DragHandle(blocks, places -> moveHerbChoice(diseaseFree, herb, places));
			JPanel block = new JPanel(new BorderLayout(2, 0));
			block.setOpaque(false);
			block.add(withArrows(small((i + 1) + ". " + herb.getDisplayName(), Color.WHITE), i > 0, i < list.size() - 1,
				() -> moveHerbChoice(diseaseFree, herb, -1), () -> moveHerbChoice(diseaseFree, herb, 1), "herb", grip),
				BorderLayout.CENTER);
			JButton remove = tinyButton("✕", "Take this herb off the list");
			remove.addActionListener(e ->
			{
				List<HerbType> changed = new ArrayList<>(list);
				changed.remove(herb);
				savePriority(herbPriority.withList(diseaseFree, changed));
			});
			block.add(remove, BorderLayout.EAST);
			block.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
			block.setAlignmentX(LEFT_ALIGNMENT);
			blocks.add(block);
			priorityBox.add(block);
		}
		if (list.isEmpty())
		{
			priorityBox.add(text("Nothing on this list yet, so its patches have nothing to plant.", BAD));
		}

		JComboBox<Object> add = new JComboBox<>();
		add.addItem("Add a herb...");
		for (HerbType herb : HerbType.values())
		{
			if (!list.contains(herb))
			{
				add.addItem(herb);
			}
		}
		add.setFont(FontManager.getRunescapeSmallFont());
		add.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
		add.setAlignmentX(LEFT_ALIGNMENT);
		add.addActionListener(e ->
		{
			if (add.getSelectedItem() instanceof HerbType)
			{
				List<HerbType> changed = new ArrayList<>(list);
				changed.add((HerbType) add.getSelectedItem());
				savePriority(herbPriority.withList(diseaseFree, changed));
			}
		});
		priorityBox.add(add);

		JButton sort = button("Sort by profit");
		sort.setToolTipText("Puts the herb that pays best at today's prices first");
		sort.setAlignmentX(LEFT_ALIGNMENT);
		sort.addActionListener(e ->
		{
			if (!herbsByProfit.isEmpty())
			{
				List<HerbType> changed = new ArrayList<>(list);
				// Herbs above your level have no price here, so they go last.
				changed.sort(java.util.Comparator.comparingInt(h -> herbsByProfit.contains(h) ? herbsByProfit.indexOf(h) : Integer.MAX_VALUE));
				savePriority(herbPriority.withList(diseaseFree, changed));
			}
		});
		priorityBox.add(sort);
	}

	private void moveHerbChoice(boolean diseaseFree, HerbType herb, int places)
	{
		List<HerbType> list = new ArrayList<>(herbPriority.list(diseaseFree));
		int from = list.indexOf(herb);
		if (from < 0)
		{
			return;
		}
		list.remove(from);
		list.add(Math.max(0, Math.min(list.size(), from + places)), herb);
		savePriority(herbPriority.withList(diseaseFree, list));
	}

	private void savePriority(HerbPriority priority)
	{
		plugin.saveHerbPriority(priority);
		loadHerbPriority(priority);
	}

	private static JLabel boldLine(String s)
	{
		JLabel label = small(s, ColorScheme.BRAND_ORANGE);
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setAlignmentX(LEFT_ALIGNMENT);
		return label;
	}

	/** A row with ▲▼ buttons on the right. */
	private static JComponent withArrows(JComponent content, boolean canUp, boolean canDown, Runnable up, Runnable down,
		String what, JComponent grip)
	{
		JPanel row = new JPanel(new BorderLayout(2, 0));
		row.setOpaque(false);
		content.setAlignmentX(LEFT_ALIGNMENT);
		row.add(content, BorderLayout.CENTER);
		row.add(grip, BorderLayout.WEST);
		JPanel arrows = new JPanel(new GridLayout(1, 2, 1, 0));
		arrows.setOpaque(false);
		JButton upButton = tinyButton("▲", "Move this " + what + " up");
		upButton.setEnabled(canUp);
		upButton.addActionListener(e -> up.run());
		JButton downButton = tinyButton("▼", "Move this " + what + " down");
		downButton.setEnabled(canDown);
		downButton.addActionListener(e -> down.run());
		arrows.add(upButton);
		arrows.add(downButton);
		row.add(arrows, BorderLayout.EAST);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Math.max(22, content.getPreferredSize().height)));
		row.setAlignmentX(LEFT_ALIGNMENT);
		return row;
	}

	/** An editable travel note. Empty hides it; typing the built-in text back restores the default. */
	private JComponent travelField(String builtIn, String current, java.util.function.Consumer<String> onChange)
	{
		JTextField field = new JTextField(current);
		styleInput(field);
		field.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		field.setToolTipText("How you get here. Built-in: " + builtIn);
		field.getDocument().addDocumentListener(new DocumentListener()
		{
			private void changed()
			{
				onChange.accept(field.getText());
				if (!loading)
				{
					travelSaveTimer.restart();
				}
			}

			@Override
			public void insertUpdate(DocumentEvent e)
			{
				changed();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				changed();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				changed();
			}
		});
		field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
		field.setAlignmentX(LEFT_ALIGNMENT);
		return field;
	}

	private void saveTravelNotes()
	{
		if (!loading)
		{
			travelSaveTimer.stop();
			plugin.saveTravelNotes(travelNotes, herbTravelNotes);
		}
	}

	private void addBankEditors(JPanel into, RouteStep step, boolean before)
	{
		for (BankStop stop : bankStops)
		{
			if (stop.getRouteStep() == step && stop.before == before)
			{
				into.add(bankEditor(stop));
			}
		}
	}

	private JComponent bankEditor(BankStop stop)
	{
		JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR), new EmptyBorder(4, 4, 4, 4)));
		box.setAlignmentX(LEFT_ALIGNMENT);

		JPanel line = new JPanel(new BorderLayout(4, 0));
		line.setOpaque(false);
		JLabel label = new JLabel("Bank");
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setForeground(BANK);
		JTextField name = new JTextField(stop.name);
		styleInput(name);
		name.setToolTipText("Where you bank, e.g. Catherby bank");
		name.getDocument().addDocumentListener(new DocumentListener()
		{
			private void changed()
			{
				stop.name = name.getText();
				bankSaveTimer.restart();
			}

			@Override
			public void insertUpdate(DocumentEvent e)
			{
				changed();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				changed();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				changed();
			}
		});
		JButton remove = tinyButton("✕", "Remove this bank stop");
		remove.addActionListener(e ->
		{
			bankStops.remove(stop);
			saveBankStops();
			buildRoute();
			routePanel.revalidate();
			routePanel.repaint();
		});
		line.add(label, BorderLayout.WEST);
		line.add(name, BorderLayout.CENTER);
		line.add(remove, BorderLayout.EAST);
		line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		line.setAlignmentX(LEFT_ALIGNMENT);

		JComboBox<String> when = new JComboBox<>(new String[]{"Before the patches here", "After the patches here"});
		when.setSelectedIndex(stop.before ? 0 : 1);
		when.setFont(FontManager.getRunescapeSmallFont());
		when.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
		when.setAlignmentX(LEFT_ALIGNMENT);
		when.addActionListener(e ->
		{
			boolean before = when.getSelectedIndex() == 0;
			if (before != stop.before)
			{
				stop.before = before;
				saveBankStops();
				// Move it above or below the patches.
				javax.swing.SwingUtilities.invokeLater(() ->
				{
					buildRoute();
					routePanel.revalidate();
					routePanel.repaint();
				});
			}
		});

		box.add(line);
		box.add(Box.createVerticalStrut(4));
		box.add(when);
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
		return box;
	}

	private void saveBankStops()
	{
		if (!loading)
		{
			bankSaveTimer.stop();
			plugin.saveBankStops(bankStops);
		}
	}


	// ------------------------------------------------------------------ Trees tab

	private void buildRun(PanelData d)
	{
		runTab.removeAll();
		if (!d.loggedIn)
		{
			runTab.add(text("Log in to see your run here.", MUTED));
			return;
		}

		runTab.add(heading(d.runActive
			? "Run in progress: " + d.doneCount() + "/" + d.dueCount()
			: "Ready: " + d.dueCount() + " patches to do"));
		if (d.runActive && d.runStartedAt > 0)
		{
			runTab.add(text("Started " + Instant.ofEpochMilli(d.runStartedAt).atZone(ZoneId.systemDefault()).format(CLOCK)
				+ " · " + duration(System.currentTimeMillis() - d.runStartedAt) + " so far", MUTED));
		}

		runTab.add(runButtons(() -> plugin.startNewRun(), () -> plugin.finishRun(), d.runActive));
		if (d.lastMatch != null)
		{
			runTab.add(text("Last ticked: " + d.lastMatch, GOOD));
		}
		if (d.runActive && d.dueCount() > 0 && d.nextItem() == null)
		{
			runTab.add(Box.createVerticalStrut(4));
			runTab.add(doneBox(d));
		}
		runTab.add(bankFilterBox(d, TreeRunningConfig.BankFilter.TREE));

		if (!d.unpaid.isEmpty())
		{
			StringBuilder names = new StringBuilder();
			for (RunTask task : d.tasks)
			{
				if (d.unpaid.contains(task.getKey()))
				{
					names.append(names.length() > 0 ? ", " : "").append(patchLabel(task)).append(" (").append(task.getStep().getDisplayName()).append(")");
				}
			}
			runTab.add(text("Still to pay: " + names + ". Pay their gardeners to protect them. You'll see them outlined in game.", PAY));
		}
		if (d.overflow != null)
		{
			runTab.add(text("This run needs about " + d.overflow.getSlots() + " inventory slots between bank stops, which won't fit"
				+ (d.overflow.getBankBefore() != null ? ". Try adding a bank stop before " + d.overflow.getBankBefore().getDisplayName() : "")
				+ ", or wear your teleport items.", BAD));
		}

		if (!d.needs.isEmpty())
		{
			runTab.add(Box.createVerticalStrut(4));
			runTab.add(needsBox(d.needs, d.slots));
		}

		long now = System.currentTimeMillis();
		RouteStep currentStep = null;
		for (RouteItem item : d.items)
		{
			if (item.getStep() != currentStep)
			{
				addOnTheWay(d, currentStep);
				currentStep = item.getStep();
				JLabel location = heading(currentStep.getDisplayName());
				location.setForeground(ColorScheme.BRAND_ORANGE);
				runTab.add(Box.createVerticalStrut(6));
				runTab.add(location);
				String travel = d.travelNote(currentStep);
				if (!travel.trim().isEmpty())
				{
					runTab.add(text(travel, ColorScheme.LIGHT_GRAY_COLOR));
				}
			}

			String key = item.getKey();
			JCheckBox box;
			if (item.isBank())
			{
				box = checkBox(item.getBank().getLabel(), d.done.contains(key));
				box.setForeground(BANK);
			}
			else
			{
				RunTask task = item.getTask();
				String note = !task.isDue() && task.getNote() != null && task.getNote().startsWith("Ready")
					? " (" + task.getNote() + ")" : "";
				SeenPatch seenPatch = d.seen.get(key);
				Long planted = d.plantedAt.get(key);
				String state = seenPatch != null && (planted == null || seenPatch.seenAt >= planted) ? stateLabel(seenPatch, now) : "";
				String pay = (d.done.contains(key) || d.unpaid.contains(key)) && task.getCrop().getPayment() != null
					&& task.getLocation().getGardener() >= 0
					? (d.paid.contains(key) ? " · paid" : " · not paid") : "";
				SeenPatch s = d.seen.get(key);
				boolean bad = s != null && (s.condition == PatchCondition.DISEASED || s.condition == PatchCondition.DEAD);
				boolean grown = s != null && s.predict(now) == PatchCondition.GROWN;
				Color colour = bad ? BAD : d.unpaid.contains(key) ? PAY : grown ? GOOD : task.isDue() ? Color.WHITE : null;
				// A patch that isn't due keeps a light name, with the "(Ready in ...)" note a step dimmer.
				box = checkBox(patchLabel(task), note + state + pay, colour != null ? colour : NOT_DUE_NAME,
					colour != null ? colour : ColorScheme.LIGHT_GRAY_COLOR, d.done.contains(key));
				box.setForeground(colour != null ? colour : NOT_DUE_NAME);
				box.setEnabled(task.isDue() || d.done.contains(key));
			}
			box.addActionListener(e -> plugin.toggleTask(key));
			runTab.add(box);
		}
		addOnTheWay(d, currentStep);

		if (d.tasks.isEmpty())
		{
			runTab.add(text("No patches turned on yet. Switch some on under Tree patches in the gear tab.", MUTED));
		}
		addTreeProfit(d);
	}

	/** What this run has cost and earned so far, so a missing patch or payment shows up. */
	private void addTreeProfit(PanelData d)
	{
		runTab.add(section("Profit: this run"));
		if (!d.runActive && d.treeValue == 0 && d.treePlanted == 0)
		{
			runTab.add(text("This starts counting when you check, clear or plant your first patch.", MUTED));
			return;
		}
		runTab.add(gpRow("Produce (fruit, logs, bark)", d.treeValue));
		if (d.countSeeds)
		{
			runTab.add(gpRow("Saplings planted", -d.treeSeedCost));
		}
		else
		{
			runTab.add(row("Saplings planted", "not counted"));
		}
		for (Map.Entry<String, Integer> sapling : d.treeSaplings.entrySet())
		{
			runTab.add(row("  " + sapling.getValue() + " × " + sapling.getKey(), ""));
		}
		runTab.add(gpRow("Gardener payments", -d.treePaymentCost));
		runTab.add(gpRow("Profit", d.treeValue - d.treeSeedCost - d.treePaymentCost));
		runTab.add(row("Planted", d.treePlanted + " of " + d.treeDue + " patches"));
	}

	/** "Herbs on the way": grown herb patches at a tree-run stop. */
	private void addOnTheWay(PanelData d, RouteStep step)
	{
		if (step == null)
		{
			return;
		}
		for (HerbTask herb : d.onTheWay.getOrDefault(step, Collections.emptyList()))
		{
			List<String> plantKeys = herb.stepKeys(HerbTask.PLANT);
			JCheckBox box = checkBox("Herb: " + herb.getPlantName() + " (" + herb.getCondition().getLabel().toLowerCase() + ")",
				herb.isDone(d.herbDone, HerbTask.PLANT));
			box.setForeground(HERB);
			box.setToolTipText("Herbs on the way. Ticks itself when you plant; it's saved with your herb runs.");
			box.addActionListener(e -> plugin.toggleHerbStep(plantKeys));
			runTab.add(box);
		}
	}

	/** " – grown", " – diseased" and so on, from when the patch was last seen. */
	private static String stateLabel(SeenPatch s, long now)
	{
		if (s == null || s.condition == PatchCondition.UNKNOWN)
		{
			return "";
		}
		PatchCondition c = s.predict(now);
		switch (c)
		{
			case GROWING:
				return "";
			case GROWN:
				return " – grown";
			default:
				return " – " + c.getLabel().toLowerCase();
		}
	}

	private JComponent bankFilterBox(PanelData d, TreeRunningConfig.BankFilter mode)
	{
		JCheckBox box = checkBox("Filter bank to this run", d.bankFilter == mode);
		box.setToolTipText("Shows only what this run needs when you open the bank. Also on the bank's \"Show worn items\" right-click menu.");
		box.addActionListener(e -> plugin.setBankFilter(box.isSelected() ? mode : TreeRunningConfig.BankFilter.OFF));
		return box;
	}

	private static JPanel runButtons(Runnable start, Runnable finish, boolean active)
	{
		JPanel buttons = new JPanel(new GridLayout(1, 2, 4, 0));
		buttons.setOpaque(false);
		JButton startButton = button("New run");
		startButton.addActionListener(e -> start.run());
		JButton finishButton = button("Finish run");
		finishButton.setEnabled(active);
		finishButton.addActionListener(e -> finish.run());
		buttons.add(startButton);
		buttons.add(finishButton);
		buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		buttons.setAlignmentX(LEFT_ALIGNMENT);
		return buttons;
	}

	// ------------------------------------------------------------------ Herbs tab

	private void buildHerbs(PanelData d)
	{
		herbTab.removeAll();
		if (!d.loggedIn)
		{
			herbTab.add(text("Log in to see your herb patches here.", MUTED));
			return;
		}
		if (d.herbTasks.isEmpty())
		{
			herbTab.add(heading("No herb patches yet"));
			herbTab.add(text("No herb patches turned on yet. Switch some on under Herb patches or Cactus patches in the gear tab.", MUTED));
			return;
		}

		long now = System.currentTimeMillis();
		int herbPatches = 0;
		int ready = 0;
		int unseen = 0;
		long nextGrown = 0;
		String nextName = null;
		long allGrown = 0;
		for (HerbTask task : d.herbTasks)
		{
			if (!task.isHerb())
			{
				continue;
			}
			herbPatches++;
			if (task.getCondition() == PatchCondition.UNKNOWN)
			{
				unseen++;
			}
			else if (task.isDue())
			{
				ready++;
			}
			else if (task.getReadyAt() > 0)
			{
				if (nextGrown == 0 || task.getReadyAt() < nextGrown)
				{
					nextGrown = task.getReadyAt();
					nextName = task.getLocation().getDisplayName();
				}
				allGrown = Math.max(allGrown, task.getReadyAt());
			}
		}
		herbTab.add(heading(d.herbActive
			? "Herb run in progress: " + d.herbPlantedCount() + "/" + d.herbDueCount()
			: ready + " of " + herbPatches + " herb patches ready" + (unseen > 0 ? ", " + unseen + " not seen yet" : "")));
		if (nextName != null)
		{
			herbTab.add(text("Next one's ready: " + nextName + " in " + duration(nextGrown - now) + ". Everything's ready in "
				+ duration(allGrown - now) + ".", MUTED));
		}
		if (d.herbActive && d.herbStartedAt > 0)
		{
			herbTab.add(text("Started " + Instant.ofEpochMilli(d.herbStartedAt).atZone(ZoneId.systemDefault()).format(CLOCK)
				+ " · " + duration(now - d.herbStartedAt) + " so far", MUTED));
		}
		herbTab.add(runButtons(() -> plugin.startNewHerbRun(), () -> plugin.finishHerbRun(), d.herbActive));
		herbTab.add(bankFilterBox(d, TreeRunningConfig.BankFilter.HERB));
		if (d.herbLastMatch != null)
		{
			herbTab.add(text("Last: " + d.herbLastMatch, GOOD));
		}

		// Needs, at the top like the Trees tab
		herbTab.add(Box.createVerticalStrut(4));
		herbTab.add(herbNeedsBox(d));

		// Patches
		herbTab.add(section("Patches"));
		for (HerbTask task : d.herbTasks)
		{
			herbTab.add(patchCard(d, task, now));
		}

		// Checklist
		herbTab.add(section("Run checklist"));
		HerbLocation current = null;
		List<String> growing = new ArrayList<>();
		for (HerbTask task : d.herbTasks)
		{
			if (!task.isDue())
			{
				growing.add(task.getLocation().getDisplayName() + (task.isHerb() ? "" : " " + task.getLabel().toLowerCase())
					+ (task.getReadyAt() > 0 ? " (" + duration(task.getReadyAt() - now) + ")" : ""));
				continue;
			}
			if (task.getLocation() != current)
			{
				current = task.getLocation();
				JLabel loc = heading(current.getDisplayName() + (current.isDiseaseFree() ? "  DF" : ""));
				loc.setForeground(ColorScheme.BRAND_ORANGE);
				herbTab.add(Box.createVerticalStrut(4));
				herbTab.add(loc);
				String travel = d.travelNote(current);
				if (!travel.trim().isEmpty())
				{
					herbTab.add(text(travel, ColorScheme.LIGHT_GRAY_COLOR));
				}
			}
			if (!task.isHerb() || d.herbTasks.stream().anyMatch(t -> !t.isHerb() && t.getLocation() == task.getLocation() && t.isDue()))
			{
				// Only label the two when a location has both.
				JLabel sub = small(task.getLabel(), ColorScheme.LIGHT_GRAY_COLOR);
				sub.setBorder(new EmptyBorder(2, 2, 0, 0));
				herbTab.add(sub);
			}
			for (HerbTask.Step step : task.getSteps())
			{
				List<String> stepKeys = task.stepKeys(step.getId());
				int doneHere = task.doneCount(d.herbDone, step.getId());
				String progress = task.getPatchCount() > 1 && doneHere > 0 && doneHere < task.getPatchCount()
					? " (" + doneHere + "/" + task.getPatchCount() + ")" : "";
				JCheckBox box = checkBox(step.getLabel() + progress, task.isDone(d.herbDone, step.getId()));
				box.addActionListener(e -> plugin.toggleHerbStep(stepKeys));
				herbTab.add(box);
			}
		}
		if (!growing.isEmpty())
		{
			herbTab.add(text("Still growing: " + String.join(", ", growing), MUTED));
		}

		// Profit this run
		herbTab.add(section("Profit: this run"));
		if (d.herbActive || d.herbPicked > 0)
		{
			herbTab.add(row("Picked", NUM.format(d.herbPicked)));
			herbTab.add(gpRow("Harvest value", d.herbValue));
			if (d.countSeeds)
			{
				herbTab.add(gpRow("Seeds planted", -d.herbSeedCost));
			}
			else
			{
				herbTab.add(row("Seeds planted", "not counted"));
			}
			for (Map.Entry<String, Integer> seed : d.herbSeeds.entrySet())
			{
				herbTab.add(row("  " + seed.getValue() + " × " + seed.getKey() + " seed", ""));
			}
			herbTab.add(gpRow("Compost", -d.herbCompostCost));
			long payments = d.herbCost - d.herbSeedCost - d.herbCompostCost;
			if (payments > 0)
			{
				herbTab.add(gpRow("Payments", -payments));
			}
			herbTab.add(gpRow("Profit", d.herbValue - d.herbCost));
			herbTab.add(row("Farming XP", NUM.format(d.herbXp)));
		}
		else
		{
			herbTab.add(text("This starts counting when you harvest, compost or plant your first patch.", MUTED));
		}

		// Picker
		herbTab.add(section("Which herb pays best"));
		herbTab.add(text(d.countSeeds
			? "Per patch at today's prices: the herbs you'd pick on average, minus the seed and compost, using the "
			+ "bonuses you've set. Disease-free patches do a little better."
			: "Per patch at today's prices: the herbs you'd pick on average, minus compost. Seed costs are switched off (ironman).", MUTED));
		JPanel grid = supplyGrid();
		addPickerRow(grid, "Herb", "Value", "Seed", "Profit", "XP", ColorScheme.LIGHT_GRAY_COLOR, ColorScheme.LIGHT_GRAY_COLOR);
		for (HerbPlanner.Estimate e : d.picker)
		{
			addPickerRow(grid, e.getHerb().getDisplayName(), compact(e.getValue()),
				d.countSeeds && e.getSeedCost() > 0 ? "−" + compact(e.getSeedCost()) : "–", gp(e.getProfit()), NUM.format(Math.round(e.getXp())),
				d.countSeeds ? BAD : MUTED, e.getProfit() >= 0 ? GOOD : BAD);
		}
		herbTab.add(grid);
	}

	private JComponent patchCard(PanelData d, HerbTask task, long now)
	{
		JPanel card = new JPanel(new BorderLayout(4, 0));
		card.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		card.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR), new EmptyBorder(3, 5, 3, 5)));
		card.setAlignmentX(LEFT_ALIGNMENT);

		String name = task.getLocation().getDisplayName() + (task.isCactus() ? " cactus" : task.isAllotment() ? " " + task.getLabel().toLowerCase() : "");
		JPanel left = new JPanel(new GridLayout(2, 1));
		left.setOpaque(false);
		JLabel title = small(name + (task.getLocation().isDiseaseFree() && task.isHerb() ? "  DF" : ""), Color.WHITE);
		title.setFont(FontManager.getRunescapeBoldFont());
		left.add(title);
		Long est = d.herbEstimates.get(task.getKey());
		SeenPatch seenCactus = task.isCactus() ? d.seen.get(task.getKey()) : null;
		String subtitle = task.isCactus()
			? (seenCactus != null && !seenCactus.isWeeds() ? seenCactus.crop : task.getPlantName())
			: task.isAllotment() ? (task.getPatchCount() > 1 ? task.getPatchCount() + " patches: " : "") + task.getPlantName()
			: "Herb patch: " + task.getPlantName() + (est != null ? " · ≈ " + gp(est) : "");
		boolean noSeeds = task.isHerb() && task.getHerb() == null;
		left.add(small(subtitle, noSeeds ? BAD : task.isHerb() ? HERB : ColorScheme.LIGHT_GRAY_COLOR));
		card.add(left, BorderLayout.CENTER);

		String chip;
		Color color;
		switch (task.getCondition())
		{
			case GROWING:
				chip = task.getReadyAt() > 0 ? duration(task.getReadyAt() - now) : "Growing";
				color = WARN;
				break;
			case DISEASED:
				chip = "Diseased";
				color = BAD;
				break;
			case DEAD:
				chip = "Dead";
				color = BAD;
				break;
			case CHECK_HEALTH:
				chip = "Check health";
				color = GOOD;
				break;
			case EMPTY:
				chip = "Empty";
				color = ColorScheme.LIGHT_GRAY_COLOR;
				break;
			case UNKNOWN:
				chip = "Not seen";
				color = MUTED;
				break;
			default:
				chip = "Grown";
				color = GOOD;
				break;
		}
		JLabel state = small(chip, color);
		state.setFont(FontManager.getRunescapeBoldFont());
		card.add(state, BorderLayout.EAST);
		card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
		return card;
	}

	private JComponent herbNeedsBox(PanelData d)
	{
		JPanel box = column();
		box.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR), new EmptyBorder(5, 6, 5, 6)));
		int shortCount = 0;
		for (HerbPlanner.Need n : d.herbNeeds)
		{
			if (n.isShort())
			{
				shortCount++;
			}
		}
		JPanel head = new JPanel(new BorderLayout());
		head.setOpaque(false);
		JLabel title = small("This run needs", Color.WHITE);
		title.setFont(FontManager.getRunescapeBoldFont());
		head.add(title, BorderLayout.WEST);
		head.add(small(shortCount > 0 ? shortCount + " short" : d.herbNeeds.isEmpty() ? "" : "All carried", shortCount > 0 ? BAD : MUTED),
			BorderLayout.EAST);
		head.setAlignmentX(LEFT_ALIGNMENT);
		head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
		box.add(head);
		if (d.herbNeeds.isEmpty())
		{
			box.add(small("Nothing left to plant.", MUTED));
		}
		for (HerbPlanner.Need n : d.herbNeeds)
		{
			box.add(needRow(n.isShort() ? n.getCarried() + "/" + n.getNeeded() : NUM.format(n.getNeeded()), n.getName(),
				n.isShort() ? BAD : Color.WHITE));
		}
		if (d.compost.isBottomless())
		{
			box.add(needRow("1", "Bottomless compost bucket (filled)", d.compostCarried ? Color.WHITE : BAD));
		}
		box.add(needRow("1", "Spade, seed dibber" + (anyEmpty(d) ? ", rake" : ""), Color.WHITE));
		if (d.secateursExpected)
		{
			box.add(text(d.secateursCarried ? "Your magic secateurs are with you (+10% herbs)" : "Your magic secateurs aren't with you, so expect about 10% fewer herbs",
				d.secateursCarried ? GOOD : BAD));
		}
		box.setAlignmentX(LEFT_ALIGNMENT);
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height + 4));
		return box;
	}

	private static boolean anyEmpty(PanelData d)
	{
		for (HerbTask t : d.herbTasks)
		{
			if (t.getCondition() == PatchCondition.EMPTY)
			{
				return true;
			}
		}
		return false;
	}

	private static JPanel needRow(String count, String name, Color countColor)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		JLabel n = number(count);
		n.setForeground(countColor);
		n.setPreferredSize(new Dimension(40, 15));
		row.add(n, BorderLayout.WEST);
		row.add(small(name, ColorScheme.LIGHT_GRAY_COLOR), BorderLayout.CENTER);
		row.setAlignmentX(LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 17));
		return row;
	}

	private static JPanel gpRow(String label, long gp)
	{
		JPanel panel = row(label, gp(gp));
		JLabel value = (JLabel) panel.getComponent(1);
		value.setForeground(gp > 0 ? GOOD : gp < 0 ? BAD : Color.WHITE);
		return panel;
	}

	/** +1.2M, −45k, 950. */
	static String gp(long n)
	{
		String sign = n > 0 ? "+" : n < 0 ? "−" : "";
		return sign + compact(Math.abs(n));
	}

	/** 1h 05m, 12m 30s. */
	static String duration(long ms)
	{
		long s = Math.max(0, ms) / 1000;
		long h = s / 3600;
		long m = (s % 3600) / 60;
		if (h > 0)
		{
			return h + "h " + String.format("%02dm", m);
		}
		return m + "m " + String.format("%02ds", s % 60);
	}

	/** One line per crop: saplings and protection, colored by patch type. */
	private JComponent needsBox(List<RunNeeds.Line> needs, int slots)
	{
		JPanel box = new JPanel(new GridBagLayout());
		box.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR), new EmptyBorder(5, 6, 5, 6)));
		box.setAlignmentX(LEFT_ALIGNMENT);

		GridBagConstraints c = new GridBagConstraints();
		c.gridy = 0;
		c.anchor = GridBagConstraints.WEST;
		c.fill = GridBagConstraints.HORIZONTAL;

		JLabel title = new JLabel("This run needs");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		c.gridx = 0;
		c.gridwidth = 3;
		c.weightx = 1;
		box.add(title, c);
		int shortCount = RunNeeds.shortCount(needs);
		JLabel total = small(shortCount > 0 ? shortCount + " short" : RunNeeds.totalSaplings(needs) + " to plant · " + slots + "/28 slots",
			shortCount > 0 ? BAD : MUTED);
		total.setToolTipText("Have / need, counting your inventory");
		total.setHorizontalAlignment(SwingConstants.RIGHT);
		c.gridx = 3;
		c.gridwidth = 1;
		c.weightx = 0;
		box.add(total, c);

		for (RunNeeds.Line line : needs)
		{
			c.gridy++;
			CropType crop = line.getCrop();
			Color color = TYPE_COLORS.getOrDefault(crop.getPatchType(), Color.WHITE);
			String cropName = crop.getSapling() != null ? crop.getDisplayName() : crop.getSeed().getName();

			c.gridx = 0;
			c.weightx = 0;
			c.insets = new Insets(1, 0, 0, 5);
			box.add(count(line.getSaplingsCarried(), line.getSaplings()), c);
			c.gridx = 1;
			c.weightx = 0.45;
			box.add(small(cropName, color), c);
			c.gridx = 2;
			c.weightx = 0;
			if (crop.getPayment() != null)
			{
				box.add(count(line.getPaymentCarried(), line.getPayment()), c);
				c.gridx = 3;
				c.weightx = 0.55;
				c.insets = new Insets(1, 0, 0, 0);
				box.add(small(crop.getPayment().getName(), color), c);
			}
			else
			{
				box.add(new JLabel(""), c);
				c.gridx = 3;
				c.weightx = 0.55;
				c.insets = new Insets(1, 0, 0, 0);
				box.add(small("No payment", MUTED), c);
			}
		}
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height + 4));
		return box;
	}

	/** "have/need" in red when you're short, or just the number when you have them all. */
	private static JLabel count(int have, int need)
	{
		if (have >= need)
		{
			return number(NUM.format(need));
		}
		JLabel label = number(NUM.format(have) + "/" + NUM.format(need));
		label.setForeground(BAD);
		label.setToolTipText("You have " + have + " of " + need + " in your inventory");
		return label;
	}

	private static JComponent doneBox(PanelData d)
	{
		JPanel box = column();
		box.setBackground(new Color(0x23, 0x3A, 0x1F));
		box.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(GOOD), new EmptyBorder(5, 6, 5, 6)));
		box.add(heading("All " + d.dueCount() + " patches done"));
		box.add(text("Press Finish run to save " + NUM.format(d.runXpSoFar) + " XP to your history and start the "
			+ "growth timers. Unticked something by mistake? Tick it again before you finish.", Color.WHITE));
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height + 4));
		return box;
	}


	// ------------------------------------------------------------------ Supplies tab

	private void buildSupplies(PanelData d)
	{
		suppliesTab.removeAll();
		if (!d.loggedIn)
		{
			suppliesTab.add(text("Log in to see your supplies here.", MUTED));
			return;
		}

		suppliesTab.add(heading(d.runsLeft > 0 ? "Needed for " + d.runsLeft + " runs" : "Supplies"));
		suppliesTab.add(row("Bank", seen(d.bankSeenAt)));
		suppliesTab.add(row("Seed vault", seen(d.vaultSeenAt)));
		suppliesTab.add(Box.createVerticalStrut(4));

		JPanel grid = supplyGrid();
		addSupplyRow(grid, "Item", "Ready", "Need", "GE ea", ColorScheme.LIGHT_GRAY_COLOR, ColorScheme.LIGHT_GRAY_COLOR);
		boolean paymentsStarted = false;
		int shortItems = 0;
		for (SupplyCalculator.SupplyLine line : d.supplies)
		{
			if (line.isPayment() && !paymentsStarted)
			{
				paymentsStarted = true;
				suppliesTab.add(grid);
				suppliesTab.add(Box.createVerticalStrut(4));
				suppliesTab.add(heading("Payments"));
				grid = supplyGrid();
			}
			if (line.getShort() > 0)
			{
				shortItems++;
			}
			// Yellow: enough once the seeds are potted.
			Color colour = line.getShort() > 0 ? BAD : line.getHave() < line.getNeed() ? WARN : GOOD;
			addSupplyRow(grid, line.getName(), NUM.format(line.getHave()), NUM.format(line.getNeed()),
				line.getPriceEach() > 0 ? compact(line.getPriceEach()) : "–", colour, Color.WHITE);
			String detail = supplyDetail(line);
			if (!detail.isEmpty())
			{
				addSupplyDetail(grid, detail);
			}
		}
		suppliesTab.add(grid);

		suppliesTab.add(Box.createVerticalStrut(6));
		suppliesTab.add(text(shortItems == 0 ? "You have everything you need." : shortItems + " items short (shown in red).",
			shortItems == 0 ? GOOD : BAD));
		long cost = SupplyCalculator.shortCost(d.supplies);
		if (cost > 0)
		{
			suppliesTab.add(row("Cost to buy what's short", compact(cost) + " gp"));
		}
		buildSeedStock(d);
	}

	/** "1 in seed vault · +3 seeds", or nothing. */
	private static String supplyDetail(SupplyCalculator.SupplyLine line)
	{
		List<String> parts = new ArrayList<>();
		if (line.getInVault() > 0)
		{
			parts.add(NUM.format(line.getInVault()) + " in seed vault");
		}
		if (line.getSeeds() > 0)
		{
			parts.add("+" + NUM.format(line.getSeeds()) + (line.getSeeds() == 1 ? " seed" : " seeds"));
		}
		if (line.getSeedlings() > 0)
		{
			parts.add("+" + NUM.format(line.getSeedlings()) + (line.getSeedlings() == 1 ? " seedling" : " seedlings"));
		}
		return String.join(" · ", parts);
	}

	private void buildSeedStock(PanelData d)
	{
		suppliesTab.add(Box.createVerticalStrut(8));
		suppliesTab.add(heading("Herb run seeds"));
		if (d.seedStock.isEmpty())
		{
			suppliesTab.add(text("No herb or snape grass seeds seen yet. Open your bank and seed vault.", MUTED));
			return;
		}
		JPanel grid = supplyGrid();
		addSeedRow(grid, "Seed", "Have", "Profit", ColorScheme.LIGHT_GRAY_COLOR, ColorScheme.LIGHT_GRAY_COLOR);
		long total = 0;
		for (SeedStock.Row seed : d.seedStock)
		{
			Long profit = seed.getProfit();
			total += profit == null ? 0 : profit;
			addSeedRow(grid, seed.getName(), NUM.format(seed.getCount()), profit == null ? "–" : gp(profit), Color.WHITE,
				profit == null ? MUTED : profitColour(profit));
		}
		addSeedRow(grid, "Total", "", gp(total), Color.WHITE, profitColour(total));
		suppliesTab.add(grid);
		suppliesTab.add(text("Roughly what planting them all would earn.", MUTED));
	}

	private static Color profitColour(long profit)
	{
		return profit > 0 ? GOOD : profit < 0 ? BAD : MUTED;
	}

	private static JPanel supplyGrid()
	{
		JPanel grid = new JPanel(new GridBagLayout());
		grid.setOpaque(false);
		grid.setAlignmentX(LEFT_ALIGNMENT);
		return grid;
	}

	private static void addPickerRow(JPanel grid, String name, String value, String seed, String profit, String xp, Color seedColor,
		Color profitColor)
	{
		GridBagConstraints c = new GridBagConstraints();
		c.gridy = grid.getComponentCount() / 5;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.insets = new Insets(1, 0, 0, 3);
		c.gridx = 0;
		c.weightx = 1;
		grid.add(small(name, ColorScheme.LIGHT_GRAY_COLOR), c);
		c.weightx = 0;
		c.gridx = 1;
		grid.add(fixed(value, Color.WHITE, 34), c);
		c.gridx = 2;
		grid.add(fixed(seed, seedColor, 36), c);
		c.gridx = 3;
		grid.add(fixed(profit, profitColor, 38), c);
		c.gridx = 4;
		c.insets = new Insets(1, 0, 0, 0);
		grid.add(fixed(xp, MUTED, 34), c);
		grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
	}

	private static void addSupplyRow(JPanel grid, String name, String have, String need, String price, Color haveColor, Color needColor)
	{
		GridBagConstraints c = new GridBagConstraints();
		c.gridy = nextRow(grid);
		c.fill = GridBagConstraints.HORIZONTAL;
		c.insets = new Insets(1, 0, 0, 4);
		c.gridx = 0;
		c.weightx = 1;
		grid.add(small(name, ColorScheme.LIGHT_GRAY_COLOR), c);
		c.weightx = 0;
		c.gridx = 1;
		grid.add(fixed(have, haveColor, 40), c);
		c.gridx = 2;
		grid.add(fixed(need, needColor, 42), c);
		c.gridx = 3;
		c.insets = new Insets(1, 0, 0, 0);
		grid.add(fixed(price, MUTED, 40), c);
		grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
	}

	/** A grey line under a supply row, across all its columns. */
	private static void addSupplyDetail(JPanel grid, String detail)
	{
		GridBagConstraints c = new GridBagConstraints();
		c.gridy = nextRow(grid);
		c.gridx = 0;
		c.gridwidth = 4;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.insets = new Insets(0, 8, 2, 0);
		grid.add(small(detail, MUTED), c);
		grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
	}

	private static void addSeedRow(JPanel grid, String name, String have, String profit, Color haveColor, Color profitColor)
	{
		GridBagConstraints c = new GridBagConstraints();
		c.gridy = nextRow(grid);
		c.fill = GridBagConstraints.HORIZONTAL;
		c.insets = new Insets(1, 0, 0, 4);
		c.gridx = 0;
		c.weightx = 1;
		grid.add(small(name, ColorScheme.LIGHT_GRAY_COLOR), c);
		c.weightx = 0;
		c.gridx = 1;
		grid.add(fixed(have, haveColor, 40), c);
		c.gridx = 2;
		c.insets = new Insets(1, 0, 0, 0);
		grid.add(fixed(profit, profitColor, 56), c);
		grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
	}

	/** Counts the rows added to a grid, since rows don't all have the same number of cells. */
	private static int nextRow(JPanel grid)
	{
		Object rows = grid.getClientProperty("rows");
		int row = rows == null ? 0 : (Integer) rows;
		grid.putClientProperty("rows", row + 1);
		return row;
	}

	// ------------------------------------------------------------------ formatting

	/** 947, 12.7k, 31k, 6.3M. */
	static String compact(long n)
	{
		if (n < 1_000)
		{
			return String.valueOf(n);
		}
		if (n < 1_000_000)
		{
			return n < 10_000 ? String.format("%.1fk", n / 1000.0) : (n / 1000) + "k";
		}
		return String.format("%.1fM", n / 1_000_000.0);
	}

	private static String seen(long at)
	{
		if (at <= 0)
		{
			return "open it once";
		}
		long minutes = Math.max(0, (System.currentTimeMillis() - at) / 60_000L);
		if (minutes < 1)
		{
			return "counted just now";
		}
		if (minutes < 60)
		{
			return "counted " + minutes + "m ago";
		}
		long hours = minutes / 60;
		return hours < 24 ? "counted " + hours + "h ago" : "counted " + (hours / 24) + "d ago";
	}

	// ------------------------------------------------------------------ small widgets

	private static void styleInput(JTextField field)
	{
		field.setFont(FontManager.getRunescapeSmallFont());
		field.setBackground(ColorScheme.DARK_GRAY_COLOR);
		field.setForeground(Color.WHITE);
		field.setCaretColor(Color.WHITE);
	}

	static JPanel column()
	{
		JPanel panel = new JPanel();
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setBackground(ColorScheme.DARK_GRAY_COLOR);
		panel.setAlignmentX(LEFT_ALIGNMENT);
		return panel;
	}

	private static JComponent scroll(JPanel content)
	{
		content.setBorder(new EmptyBorder(8, 8, 8, 8));
		JPanel wrapper = new WidthTrackingPanel();
		wrapper.setBackground(ColorScheme.DARK_GRAY_COLOR);
		wrapper.add(content, BorderLayout.NORTH);
		JScrollPane pane = new JScrollPane(wrapper);
		pane.setBorder(BorderFactory.createEmptyBorder());
		pane.getVerticalScrollBar().setUnitIncrement(16);
		pane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		return pane;
	}

	private static JLabel section(String s)
	{
		JLabel label = heading(s);
		label.setForeground(ColorScheme.BRAND_ORANGE);
		label.setBorder(new EmptyBorder(8, 0, 2, 0));
		return label;
	}

	static JLabel heading(String s)
	{
		JLabel label = new JLabel("<html><body style='width:" + TEXT_WIDTH + "px'>" + escape(s) + "</body></html>");
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setForeground(Color.WHITE);
		label.setBorder(new EmptyBorder(2, 0, 2, 0));
		label.setAlignmentX(LEFT_ALIGNMENT);
		return label;
	}

	private static JLabel big(String s)
	{
		JLabel label = new JLabel(s);
		label.setAlignmentX(LEFT_ALIGNMENT);
		label.setFont(FontManager.getRunescapeBoldFont().deriveFont(20f));
		label.setForeground(GOOD);
		return label;
	}

	static JLabel text(String s, Color color)
	{
		JLabel label = new JLabel("<html><body style='width:" + TEXT_WIDTH + "px'>" + escape(s) + "</body></html>");
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(color);
		label.setAlignmentX(LEFT_ALIGNMENT);
		return label;
	}

	static JLabel small(String s, Color color)
	{
		JLabel label = new JLabel(s);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(color);
		return label;
	}

	private static JLabel number(String s)
	{
		JLabel label = small(s, Color.WHITE);
		label.setHorizontalAlignment(SwingConstants.RIGHT);
		return label;
	}

	private static JLabel fixed(String s, Color color, int width)
	{
		JLabel label = small(s, color);
		label.setHorizontalAlignment(SwingConstants.RIGHT);
		label.setPreferredSize(new Dimension(width, 15));
		return label;
	}

	private static JPanel row(String left, String right)
	{
		JPanel panel = new JPanel(new BorderLayout());
		panel.setOpaque(false);
		panel.add(small(left, ColorScheme.LIGHT_GRAY_COLOR), BorderLayout.WEST);
		panel.add(small(right, Color.WHITE), BorderLayout.EAST);
		panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
		panel.setAlignmentX(LEFT_ALIGNMENT);
		return panel;
	}

	static JCheckBox checkBox(String label, boolean selected)
	{
		JCheckBox box = new JCheckBox("<html><body style='width:150px'>" + escape(label) + "</body></html>", selected);
		box.setOpaque(false);
		box.setForeground(Color.WHITE);
		box.setFont(FontManager.getRunescapeSmallFont());
		box.setAlignmentX(LEFT_ALIGNMENT);
		return box;
	}

	/** A checkbox whose label is a name plus a detail in a dimmer colour, such as "Yew" and " (Ready in 1h 18m)". */
	static JCheckBox checkBox(String name, String detail, Color nameColour, Color detailColour, boolean selected)
	{
		String html = "<font color='" + hex(nameColour) + "'>" + escape(name) + "</font>"
			+ (detail.isEmpty() ? "" : "<font color='" + hex(detailColour) + "'>" + escape(detail) + "</font>");
		JCheckBox box = new JCheckBox("<html><body style='width:150px'>" + html + "</body></html>", selected);
		box.setOpaque(false);
		box.setForeground(nameColour);
		box.setFont(FontManager.getRunescapeSmallFont());
		box.setAlignmentX(LEFT_ALIGNMENT);
		return box;
	}

	private static String hex(Color c)
	{
		return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
	}

	private static JButton button(String s)
	{
		JButton b = new JButton(s);
		b.setFont(FontManager.getRunescapeSmallFont());
		b.setFocusPainted(false);
		b.setAlignmentX(LEFT_ALIGNMENT);
		return b;
	}

	private static JButton tinyButton(String s, String tooltip)
	{
		JButton b = new JButton(s);
		b.setFont(FontManager.getRunescapeSmallFont());
		b.setFocusPainted(false);
		b.setMargin(new Insets(0, 3, 0, 3));
		b.setToolTipText(tooltip);
		return b;
	}

	private static String escape(String s)
	{
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	/** Scrollable content that always matches the panel width, so nothing runs off the right edge. */
	private static final class WidthTrackingPanel extends JPanel implements Scrollable
	{
		WidthTrackingPanel()
		{
			super(new BorderLayout());
		}

		@Override
		public Dimension getPreferredScrollableViewportSize()
		{
			return getPreferredSize();
		}

		@Override
		public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction)
		{
			return 16;
		}

		@Override
		public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction)
		{
			return 64;
		}

		@Override
		public boolean getScrollableTracksViewportWidth()
		{
			return true;
		}

		@Override
		public boolean getScrollableTracksViewportHeight()
		{
			return false;
		}
	}
}
