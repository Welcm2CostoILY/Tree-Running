package com.treerunning;

import com.treerunning.data.CropType;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

/**
 * Outlines each sapling in your inventory in the colour of the kind of patch it goes in, so a
 * yew sapling and a papaya sapling can be told apart at a glance. The Hespori seed is outlined too.
 */
class SaplingOutlineOverlay extends WidgetItemOverlay
{
	private final TreeRunningPlugin plugin;
	private final ItemManager itemManager;

	@Inject
	SaplingOutlineOverlay(TreeRunningPlugin plugin, ItemManager itemManager)
	{
		this.plugin = plugin;
		this.itemManager = itemManager;
		showOnInventory();
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem widgetItem)
	{
		if (!plugin.getConfig().outlineSaplings())
		{
			return;
		}
		CropType crop = plugin.cropForPlantedItem(itemId);
		if (crop == null)
		{
			return;
		}
		Color colour = plugin.colourFor(crop.getPatchType());
		BufferedImage outline = itemManager.getItemOutline(itemId, widgetItem.getQuantity(), colour);
		Rectangle bounds = widgetItem.getCanvasBounds();
		graphics.drawImage(outline, (int) bounds.getX() - 1, (int) bounds.getY() - 1, null);
	}
}
