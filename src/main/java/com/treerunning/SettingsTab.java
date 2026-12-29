package com.treerunning;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * The Settings tab. Its controls come from the list in {@link SettingsCatalog}: a checkbox for a
 * yes/no, a list for a choice, a number box for a number and a colour picker for a colour. Values are
 * read from the config and saved through the writer it is given, which keeps this class free of the
 * plugin and lets the dev snapshot use it.
 *
 * <p>RuneLite's own menu shows none of these (they're all hidden in the config).
 */
final class SettingsTab
{
	/** What the latest update added, newest first. Edit this list when you release. */
	static final List<String> NEWEST = Arrays.asList(
		"A new Contracts tab: what your Farming Guild contract needs, when it's ready, and what it earned once you've taken everything from the seed pack",
		"Choose which tabs you see, under Tabs in here",
		"Herb patches now follow your own priority lists, one for disease-free patches and one for the rest, and move to the next herb when seeds run out",
		"Compost a patch and it fills in green until you finish the run. Herb, allotment and cactus patches still to do are now outlined in yellow",
		"The Supplies tab now counts only saplings you're ready to plant, and lists your herb and snape grass seeds with what they could earn",
		"Run history now shows profit in green and losses in red",
		"Cactus patches can join your herb runs, and what you pick counts toward your profit",
		"All your settings now live right here, under the gear",
		"Drag your route stops and herb patches into the order you like",
		"Got a Farming Guild contract? Turn on the contract setting and the Guild patch plants what it asks for",
		"Pick whether herbs get compost before or after you plant them",
		"Saplings in your inventory get a coloured outline, so you can tell a yew from a papaya at a glance",
		"Each tree run now shows what it earned and what it cost: produce, saplings and gardener payments",
		"A tree only ticks off once you've planted and paid it, and herb seed costs are counted properly",
		"Hespori and hardwood timers get more accurate after a few runs");

	/** The "How it works" section: a short title and a sentence or two for each part of the plugin. */
	private static final String[][] HOW = {
		{"Ticking patches", "A tree patch ticks off once you've checked its health (if it needed it), cleared it, planted it and paid for it. Opening your bank ticks off the next bank stop."},
		{"Finish run", "Press Finish run when you're done. It saves your XP, run time, profit and growth timers."},
		{"Profit", "Harvests are valued at today's prices, minus what you spent on seeds, compost and payments. Tree runs count the fruit, logs and bark you pick against each sapling and payment."},
		{"Supplies", "\"Ready\" is the saplings in your bank, the Farming Guild seed vault and your inventory, as of the last time you opened each. Seeds you still need to pot are listed underneath, and yellow means you have enough once they're potted. Seeds in a seed box count as of the last time the game showed what's in it."},
		{"Herb priority", "Each herb patch plants the first herb on its list that you have seeds for. Disease-free patches pick first. A Farming Guild contract herb comes before the lists."},
		{"Contracts", "Walk past your contract's patch at the Farming Guild so the tab can follow it. Profit is what you harvest plus your seed pack, minus the seed, payment and compost. A grown white lily in the flower patch protects allotment crops, so no payment is needed."},
		{"Prices", "They come from the OSRS Wiki, kept up to date by RuneLite. Hespori seeds can't be traded."},
		{"Disease-free (DF)", "A DF herb patch can't get diseased, so put your most valuable seeds there."},
		{"Ready times", "Hardwood and Hespori timers start out wide and get more accurate as you do more runs."},
	};

	/** Section key, title, whether it starts open, whether "Place: label" items are grouped by place. */
	private static final Object[][] SECTIONS = {
		{TreeRunningConfig.tabsSection, "Tabs", false, false},
		{TreeRunningConfig.goalSection, "Goal", false, false},
		{TreeRunningConfig.treeCropSection, "Tree crops", false, false},
		{TreeRunningConfig.treePatchSection, "Tree patches", false, true},
		{TreeRunningConfig.herbSection, "Herb runs", false, false},
		{TreeRunningConfig.herbPatchSection, "Herb patches", false, true},
		{"priority", "Herb priority", false, false},
		{TreeRunningConfig.cactusSection, "Cactus patches", false, false},
		{TreeRunningConfig.overlaySection, "Overlay and highlights", false, false},
		{TreeRunningConfig.colourSection, "Sapling and patch colours", false, false},
		{"route", "Route editor", false, false},
		{"travel", "Herb run route", false, false},
		{TreeRunningConfig.debugSection, "Debug", false, false},
		{"how", "How it works", false, false},
	};

	/** Dev snapshots only: start every section open (-DopenAllSettings=true). */
	private static final boolean OPEN_ALL = Boolean.getBoolean("openAllSettings");

	private final TreeRunningConfig config;
	private final BiConsumer<String, Object> writer;
	private final Map<String, JComponent> rows = new HashMap<>();

	SettingsTab(TreeRunningConfig config, BiConsumer<String, Object> writer)
	{
		this.config = config;
		this.writer = writer;
	}

	/** Fills the panel. {@code extras} are the route editor, herb route and herb priority boxes, by section key. */
	void populate(JPanel target, Map<String, JComponent> extras)
	{
		target.removeAll();
		rows.clear();
		List<SettingsCatalog.Def> items = SettingsCatalog.all(config);
		for (Object[] section : SECTIONS)
		{
			String key = (String) section[0];
			JComponent body;
			if (extras.containsKey(key))
			{
				body = extras.get(key);
			}
			else if ("how".equals(key))
			{
				body = howItWorks();
			}
			else
			{
				List<SettingsCatalog.Def> mine = new ArrayList<>();
				for (SettingsCatalog.Def item : items)
				{
					if (key.equals(item.section))
					{
						mine.add(item);
					}
				}
				if (mine.isEmpty())
				{
					continue;
				}
				body = itemsBody(mine, (Boolean) section[3]);
			}
			target.add(collapsible((String) section[1], body, (Boolean) section[2] || OPEN_ALL));
		}
		target.add(Box.createVerticalStrut(8));
		target.add(featuresBox());
		syncGoalRows();
	}

	// ------------------------------------------------------------------ items

	private JComponent itemsBody(List<SettingsCatalog.Def> items, boolean groupByPlace)
	{
		JPanel body = TreeRunningPanel.column();
		body.setBorder(new EmptyBorder(2, 4, 4, 0));

		// "Farming Guild: use" and "Tree: Falador Park" are grouped under their place, when there are two or more.
		Map<String, Integer> perPlace = new HashMap<>();
		if (groupByPlace)
		{
			for (SettingsCatalog.Def item : items)
			{
				perPlace.merge(place(item), 1, Integer::sum);
			}
		}
		Map<String, List<SettingsCatalog.Def>> groups = new LinkedHashMap<>();
		for (SettingsCatalog.Def item : items)
		{
			// A herb patch without allotments has one item, and still needs its own heading.
			boolean grouped = groupByPlace && (perPlace.getOrDefault(place(item), 0) >= 2
				|| TreeRunningConfig.herbPatchSection.equals(item.section) && item.name.contains(": "));
			String place = grouped ? place(item) : "";
			groups.computeIfAbsent(place, k -> new ArrayList<>()).add(item);
		}
		for (Map.Entry<String, List<SettingsCatalog.Def>> group : groups.entrySet())
		{
			if (!group.getKey().isEmpty())
			{
				JLabel head = TreeRunningPanel.small(group.getKey(), Color.WHITE);
				head.setFont(FontManager.getRunescapeBoldFont());
				head.setBorder(new EmptyBorder(6, 0, 1, 0));
				head.setAlignmentX(Component.LEFT_ALIGNMENT);
				body.add(head);
			}
			for (SettingsCatalog.Def item : group.getValue())
			{
				String label = group.getKey().isEmpty() ? item.name : capitalise(rest(item));
				JComponent row = row(item, label);
				rows.put(item.key, row);
				body.add(row);
			}
		}
		return body;
	}

	private static String place(SettingsCatalog.Def item)
	{
		int colon = item.name.indexOf(": ");
		return colon < 0 ? item.name : item.name.substring(0, colon);
	}

	private static String rest(SettingsCatalog.Def item)
	{
		int colon = item.name.indexOf(": ");
		return colon < 0 ? item.name : item.name.substring(colon + 2);
	}

	private static String capitalise(String s)
	{
		return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	private JComponent row(SettingsCatalog.Def item, String label)
	{
		Object value = item.value.get();
		JComponent row;
		switch (item.kind)
		{
			case CHECK:
			{
				javax.swing.JCheckBox box = TreeRunningPanel.checkBox(label, Boolean.TRUE.equals(value));
				box.addItemListener(e -> writer.accept(item.key, box.isSelected()));
				row = box;
				break;
			}
			case CHOICE:
			{
				JComboBox<Object> combo = new JComboBox<>(item.choices);
				combo.setSelectedItem(value);
				combo.setFont(FontManager.getRunescapeSmallFont());
				combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
				combo.setAlignmentX(Component.LEFT_ALIGNMENT);
				combo.addActionListener(e ->
				{
					writer.accept(item.key, combo.getSelectedItem());
					if ("goalType".equals(item.key))
					{
						syncGoalRows();
					}
				});
				row = stacked(label, combo);
				break;
			}
			case NUMBER:
			{
				int current = value instanceof Integer ? (Integer) value : item.min;
				SpinnerNumberModel model = new SpinnerNumberModel(Math.max(item.min, Math.min(item.max, current)), item.min, item.max, 1);
				JSpinner spinner = new JSpinner(model);
				spinner.setFont(FontManager.getRunescapeSmallFont());
				spinner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
				spinner.setAlignmentX(Component.LEFT_ALIGNMENT);
				spinner.addChangeListener(e -> writer.accept(item.key, model.getNumber().intValue()));
				row = stacked(label, spinner);
				break;
			}
			default:
				row = colourRow(item, label, value instanceof Color ? (Color) value : Color.WHITE);
				break;
		}
		row.setToolTipText(item.description);
		return row;
	}

	/** A label with its control underneath, so long names wrap and the control gets the full width. */
	private static JPanel stacked(String label, JComponent control)
	{
		JPanel row = TreeRunningPanel.column();
		row.setOpaque(false);
		JLabel name = TreeRunningPanel.small(label, ColorScheme.LIGHT_GRAY_COLOR);
		name.setText("<html><body style='width:150px'>" + label.replace("&", "&amp;").replace("<", "&lt;") + "</body></html>");
		name.setBorder(new EmptyBorder(4, 0, 1, 0));
		name.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.add(name);
		row.add(control);
		return row;
	}

	private JComponent colourRow(SettingsCatalog.Def item, String label, Color initial)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		row.setBorder(new EmptyBorder(2, 0, 2, 0));
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		JButton swatch = new JButton();
		swatch.setPreferredSize(new Dimension(34, 18));
		swatch.setBackground(initial);
		swatch.setOpaque(true);
		swatch.setFocusPainted(false);
		swatch.setBorder(BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR));
		swatch.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		swatch.addActionListener(e ->
		{
			Color chosen = JColorChooser.showDialog(row, label, swatch.getBackground());
			if (chosen != null)
			{
				swatch.setBackground(chosen);
				writer.accept(item.key, chosen);
			}
		});
		row.add(swatch, BorderLayout.WEST);
		row.add(TreeRunningPanel.small(label, Color.WHITE), BorderLayout.CENTER);
		return row;
	}

	/** The goal XP box only matters when the goal is XP, and the goal level only when it's a level. */
	private void syncGoalRows()
	{
		JComponent type = rows.get("goalType");
		if (type == null || !(type.getComponent(1) instanceof JComboBox))
		{
			return;
		}
		boolean xp = String.valueOf(((JComboBox<?>) type.getComponent(1)).getSelectedItem()).equals("XP");
		if (rows.get("goalXp") != null)
		{
			rows.get("goalXp").setVisible(xp);
		}
		if (rows.get("goalLevel") != null)
		{
			rows.get("goalLevel").setVisible(!xp);
		}
	}

	// ------------------------------------------------------------------ boxes

	private static JComponent howItWorks()
	{
		JPanel body = TreeRunningPanel.column();
		body.setBorder(new EmptyBorder(2, 4, 4, 0));
		for (String[] part : HOW)
		{
			JLabel title = TreeRunningPanel.small(part[0], Color.WHITE);
			title.setFont(FontManager.getRunescapeBoldFont());
			title.setBorder(new EmptyBorder(6, 0, 1, 0));
			title.setAlignmentX(Component.LEFT_ALIGNMENT);
			body.add(title);
			JLabel text = TreeRunningPanel.text(part[1], ColorScheme.LIGHT_GRAY_COLOR);
			text.setText("<html><body style='width:150px'>" + part[1].replace("&", "&amp;").replace("<", "&lt;") + "</body></html>");
			body.add(text);
		}
		return body;
	}

	private static JComponent featuresBox()
	{
		JPanel box = TreeRunningPanel.column();
		box.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		box.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(ColorScheme.MEDIUM_GRAY_COLOR), new EmptyBorder(6, 6, 6, 6)));
		JLabel title = TreeRunningPanel.heading("Newest features");
		title.setForeground(ColorScheme.BRAND_ORANGE);
		box.add(title);
		for (String feature : NEWEST)
		{
			JLabel line = TreeRunningPanel.text("• " + feature, ColorScheme.LIGHT_GRAY_COLOR);
			line.setText("<html><body style='width:140px'>\u2022 " + feature + "</body></html>");
			line.setBorder(new EmptyBorder(1, 0, 1, 0));
			box.add(line);
		}
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height));
		return box;
	}

	/** A section header you click to open or close. */
	private static JComponent collapsible(String title, JComponent body, boolean open)
	{
		JPanel wrapper = TreeRunningPanel.column();
		JPanel header = new JPanel(new BorderLayout());
		header.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		header.setBorder(new EmptyBorder(4, 6, 4, 6));
		header.setAlignmentX(Component.LEFT_ALIGNMENT);
		header.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		JLabel name = new JLabel(title);
		name.setFont(FontManager.getRunescapeBoldFont());
		name.setForeground(ColorScheme.BRAND_ORANGE);
		JLabel arrow = new JLabel(open ? "▾" : "▸");
		arrow.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
		arrow.setForeground(ColorScheme.BRAND_ORANGE);
		header.add(name, BorderLayout.WEST);
		header.add(arrow, BorderLayout.EAST);
		header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
		body.setVisible(open);
		header.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				boolean show = !body.isVisible();
				body.setVisible(show);
				arrow.setText(show ? "▾" : "▸");
				wrapper.revalidate();
				wrapper.repaint();
			}
		});
		wrapper.setBorder(new EmptyBorder(4, 0, 0, 0));
		wrapper.add(header);
		body.setAlignmentX(Component.LEFT_ALIGNMENT);
		wrapper.add(body);
		return wrapper;
	}

	/** The tab's icon: a small gear. */
	static final class GearIcon implements Icon
	{
		private final Color color;

		GearIcon(Color color)
		{
			this.color = color;
		}

		@Override
		public void paintIcon(Component c, Graphics g, int x, int y)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.translate(x + 8, y + 8);
			Area gear = new Area(new Ellipse2D.Double(-5, -5, 10, 10));
			for (int i = 0; i < 8; i++)
			{
				AffineTransform turn = AffineTransform.getRotateInstance(i * Math.PI / 4);
				gear.add(new Area(turn.createTransformedShape(new Rectangle2D.Double(-1.7, -7.6, 3.4, 4))));
			}
			gear.subtract(new Area(new Ellipse2D.Double(-2.4, -2.4, 4.8, 4.8)));
			g2.setColor(color);
			g2.fill(gear);
			g2.dispose();
		}

		@Override
		public int getIconWidth()
		{
			return 16;
		}

		@Override
		public int getIconHeight()
		{
			return 16;
		}
	}
}
