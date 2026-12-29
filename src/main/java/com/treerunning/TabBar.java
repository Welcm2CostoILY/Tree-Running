package com.treerunning;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * The tabs at the top of the side panel, any of which can be hidden. Four named tabs and the gear
 * fit on one row; a fifth gets its own row underneath. (A Swing tabbed pane wraps wherever it
 * likes and shuffles its rows, so this draws its own.)
 */
final class TabBar extends JPanel
{
	static final String XP = "XP";
	static final String TREES = "Trees";
	static final String HERBS = "Herbs";
	static final String SUPPLIES = "Supplies";
	static final String CONTRACTS = "Contracts";
	/** The gear, which is always shown. */
	static final String SETTINGS = "Settings";

	private static final int PER_ROW = 4;
	private static final int UNDERLINE = 3;

	private final JPanel bar = new JPanel();
	private final CardLayout cards = new CardLayout();
	private final JPanel body = new JPanel(cards);
	private final Map<String, JLabel> headers = new LinkedHashMap<>();
	private final List<String> shown = new ArrayList<>();
	private String selected;

	TabBar()
	{
		super(new BorderLayout());
		bar.setLayout(new BoxLayout(bar, BoxLayout.Y_AXIS));
		bar.setOpaque(false);
		bar.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
		body.setOpaque(false);
		setOpaque(false);
		add(bar, BorderLayout.NORTH);
		add(body, BorderLayout.CENTER);
	}

	void addTab(String key, JComponent content)
	{
		add(key, new JLabel(key, SwingConstants.CENTER), content);
	}

	void addIconTab(String key, Icon icon, JComponent content)
	{
		JLabel header = new JLabel(icon, SwingConstants.CENTER);
		header.setToolTipText(key);
		add(key, header, content);
	}

	private void add(String key, JLabel header, JComponent content)
	{
		header.setFont(FontManager.getRunescapeSmallFont());
		header.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				select(key);
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				if (!key.equals(selected))
				{
					header.setOpaque(true);
					header.setBackground(ColorScheme.DARK_GRAY_HOVER_COLOR);
					header.repaint();
				}
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				style(key);
			}
		});
		headers.put(key, header);
		body.add(content, key);
	}

	/** Shows these tabs (and the gear). If the open one is now hidden, opens the first. */
	void showTabs(Set<String> keys)
	{
		shown.clear();
		for (String key : headers.keySet())
		{
			if (SETTINGS.equals(key) || keys.contains(key))
			{
				shown.add(key);
			}
		}
		List<String> named = new ArrayList<>(shown);
		boolean gear = named.remove(SETTINGS);
		bar.removeAll();
		int first = Math.min(PER_ROW, named.size());
		bar.add(row(named.subList(0, first), gear));
		if (named.size() > first)
		{
			bar.add(row(named.subList(first, named.size()), false));
		}
		if (selected == null || !shown.contains(selected))
		{
			select(shown.get(0));
		}
		bar.revalidate();
		bar.repaint();
	}

	private JPanel row(List<String> keys, boolean gear)
	{
		JPanel row = new JPanel(new GridBagLayout());
		row.setOpaque(false);
		GridBagConstraints c = new GridBagConstraints();
		c.fill = GridBagConstraints.BOTH;
		for (String key : keys)
		{
			style(key);
			// Spare width is shared in step with how long each name is.
			c.weightx = headers.get(key).getPreferredSize().width;
			row.add(headers.get(key), c);
		}
		if (gear)
		{
			style(SETTINGS);
			c.weightx = keys.isEmpty() ? 1 : 0;
			row.add(headers.get(SETTINGS), c);
		}
		return row;
	}

	List<String> shownTabs()
	{
		return new ArrayList<>(shown);
	}

	void select(String key)
	{
		String before = selected;
		selected = key;
		cards.show(body, key);
		if (before != null)
		{
			style(before);
		}
		style(key);
	}

	private void style(String key)
	{
		JLabel header = headers.get(key);
		boolean on = key.equals(selected);
		int side = SETTINGS.equals(key) ? 4 : 3;
		javax.swing.border.Border line = on
			? BorderFactory.createMatteBorder(0, 0, UNDERLINE, 0, ColorScheme.BRAND_ORANGE)
			: BorderFactory.createEmptyBorder(0, 0, UNDERLINE, 0);
		header.setBorder(BorderFactory.createCompoundBorder(line, BorderFactory.createEmptyBorder(4, side, 2, side)));
		header.setOpaque(on);
		header.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		header.setForeground(on ? Color.WHITE : ColorScheme.LIGHT_GRAY_COLOR);
		header.repaint();
	}
}
