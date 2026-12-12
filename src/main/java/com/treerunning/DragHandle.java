package com.treerunning;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import net.runelite.client.ui.ColorScheme;

/**
 * A grip (six dots) you press and drag to move one block of a list up or down. While you drag, an
 * orange line shows where it will land; when you let go, {@code onMove} is told how many places it
 * moved (negative is up). The blocks are the list's items in order, and the one this grip sits in is
 * found among them, so the list can be filled in after the grip is made.
 */
final class DragHandle extends JComponent
{
	private final List<? extends JComponent> blocks;
	private final IntConsumer onMove;
	private JComponent marked;
	private Border markedBorder;
	private boolean dragging;
	private int insertAt = -1;

	DragHandle(List<? extends JComponent> blocks, IntConsumer onMove)
	{
		this.blocks = blocks;
		this.onMove = onMove;
		setPreferredSize(new Dimension(12, 16));
		setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
		setToolTipText("Drag to move");
		MouseAdapter mouse = new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				dragging = true;
				repaint();
			}

			@Override
			public void mouseDragged(MouseEvent e)
			{
				JComponent self = self();
				if (self == null || self.getParent() == null)
				{
					return;
				}
				Point p = SwingUtilities.convertPoint(DragHandle.this, e.getPoint(), self.getParent());
				insertAt = insertionIndex(p.y);
				mark(insertAt);
				if (self.getParent() instanceof JComponent)
				{
					((JComponent) self.getParent()).scrollRectToVisible(new Rectangle(0, p.y - 24, 1, 48));
				}
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				JComponent self = self();
				unmark();
				dragging = false;
				repaint();
				if (self != null && insertAt >= 0)
				{
					int from = blocks.indexOf(self);
					int to = insertAt > from ? insertAt - 1 : insertAt;
					if (to != from)
					{
						onMove.accept(to - from);
					}
				}
				insertAt = -1;
			}
		};
		addMouseListener(mouse);
		addMouseMotionListener(mouse);
	}

	private JComponent self()
	{
		for (JComponent block : blocks)
		{
			if (SwingUtilities.isDescendingFrom(this, block))
			{
				return block;
			}
		}
		return null;
	}

	/** The slot (0..size) the pointer is over: before the first block whose middle is below it. */
	private int insertionIndex(int y)
	{
		for (int i = 0; i < blocks.size(); i++)
		{
			Component block = blocks.get(i);
			if (y < block.getY() + block.getHeight() / 2)
			{
				return i;
			}
		}
		return blocks.size();
	}

	private void mark(int slot)
	{
		unmark();
		if (blocks.isEmpty())
		{
			return;
		}
		boolean end = slot >= blocks.size();
		marked = blocks.get(end ? blocks.size() - 1 : slot);
		markedBorder = marked.getBorder();
		Border line = end ? BorderFactory.createMatteBorder(0, 0, 2, 0, ColorScheme.BRAND_ORANGE)
			: BorderFactory.createMatteBorder(2, 0, 0, 0, ColorScheme.BRAND_ORANGE);
		marked.setBorder(markedBorder == null ? line : BorderFactory.createCompoundBorder(line, markedBorder));
		marked.repaint();
	}

	private void unmark()
	{
		if (marked != null)
		{
			marked.setBorder(markedBorder);
			marked.repaint();
			marked = null;
			markedBorder = null;
		}
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		g.setColor(dragging ? ColorScheme.BRAND_ORANGE : ColorScheme.MEDIUM_GRAY_COLOR);
		int x = (getWidth() - 7) / 2;
		int y = (getHeight() - 11) / 2;
		for (int row = 0; row < 3; row++)
		{
			for (int col = 0; col < 2; col++)
			{
				g.fillRect(x + col * 5, y + row * 5, 2, 2);
			}
		}
	}
}
