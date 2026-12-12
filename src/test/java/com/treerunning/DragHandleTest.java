package com.treerunning;

import static org.junit.Assert.assertEquals;

import java.awt.Dimension;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JPanel;
import org.junit.Test;

public class DragHandleTest
{
	/** Three blocks, 40 px tall, stacked at y = 0, 40 and 80, each with a grip. Returns the places moved. */
	private static int drag(int block, int toY)
	{
		JPanel list = new JPanel(null);
		list.setSize(new Dimension(200, 120));
		List<JComponent> blocks = new ArrayList<>();
		int[] moved = {0};
		DragHandle[] grips = new DragHandle[3];
		for (int i = 0; i < 3; i++)
		{
			JPanel b = new JPanel(null);
			b.setBounds(0, i * 40, 200, 40);
			grips[i] = new DragHandle(blocks, places -> moved[0] = places);
			grips[i].setBounds(0, 0, 12, 16);
			b.add(grips[i]);
			blocks.add(b);
			list.add(b);
		}
		DragHandle grip = grips[block];
		int offset = block * 40;
		send(grip, MouseEvent.MOUSE_PRESSED, 5, 5);
		send(grip, MouseEvent.MOUSE_DRAGGED, 5, toY - offset);
		send(grip, MouseEvent.MOUSE_RELEASED, 5, toY - offset);
		return moved[0];
	}

	private static void send(DragHandle grip, int id, int x, int y)
	{
		grip.dispatchEvent(new MouseEvent(grip, id, System.currentTimeMillis(), 0, x, y, 1, false));
	}

	@Test
	public void droppingBelowTheNextBlocksMiddleMovesItDown()
	{
		assertEquals(1, drag(0, 70));
		assertEquals(2, drag(0, 118));
	}

	@Test
	public void droppingAboveMovesItUp()
	{
		assertEquals(-2, drag(2, 5));
		assertEquals(-1, drag(2, 30));
	}

	@Test
	public void droppingBackWhereItWasMovesNothing()
	{
		assertEquals(0, drag(1, 50));
		assertEquals(0, drag(1, 70));
	}
}
