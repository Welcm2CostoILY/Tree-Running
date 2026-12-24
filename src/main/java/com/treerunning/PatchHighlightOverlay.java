package com.treerunning;

import com.treerunning.core.HerbTask;
import com.treerunning.core.RouteItem;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.geom.Area;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.TileObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;

/**
 * Highlights in the game world: composted patches filled green; the next tree patch outlined brightly,
 * other due tree patches more faintly (each kind of tree patch in its own colour), herb, allotment and
 * cactus patches still to do in yellow, and the gardener of a patch you've planted but not paid.
 */
class PatchHighlightOverlay extends Overlay
{
	private static final Color HERB = new Color(0xF2, 0xD3, 0x3C, 0xC0);
	private static final Color COMPOSTED = new Color(0x2B, 0xFF, 0x2B, 0x60);
	private static final Color PAY = new Color(0xFF, 0x98, 0x1F);

	private final TreeRunningPlugin plugin;
	private final ModelOutlineRenderer outlines;
	private final Client client;

	@Inject
	PatchHighlightOverlay(TreeRunningPlugin plugin, ModelOutlineRenderer outlines, Client client)
	{
		this.plugin = plugin;
		this.outlines = outlines;
		this.client = client;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	private static Color faint(Color c)
	{
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), 0x90);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		PanelData d = plugin.getData();
		if (!d.loggedIn)
		{
			return null;
		}
		Map<String, GameObject> objects = plugin.getPatchObjects();
		if (plugin.getConfig().highlightPatches())
		{
			for (String key : d.composted)
			{
				fill(graphics, plugin.getPatchPieces().getOrDefault(key, Collections.emptySet()));
			}
			RouteItem next = d.nextItem();
			String nextKey = next != null && !next.isBank() ? next.getKey() : null;
			for (RouteItem item : d.items)
			{
				if (item.isBank() || !item.isDue() || d.done.contains(item.getKey()) || d.composted.contains(item.getKey()))
				{
					continue;
				}
				GameObject object = objects.get(item.getKey());
				if (object != null)
				{
					boolean isNext = item.getKey().equals(nextKey);
					// Each kind of patch has its own colour (the same as its saplings in your inventory).
					Color colour = plugin.colourFor(item.getTask().getCrop().getPatchType());
					outlines.drawOutline(object, isNext ? 3 : 2, isNext ? colour : faint(colour), isNext ? 4 : 2);
				}
			}
			for (HerbTask task : d.herbTasks)
			{
				if (!task.isDue())
				{
					continue;
				}
				for (String patch : task.getPatchKeys())
				{
					GameObject object = objects.get(patch);
					if (object != null && !d.composted.contains(patch) && !(task.isCactus() ? task.isFinished(d.herbDone) : d.herbDone.contains(HerbTask.stepKey(patch, HerbTask.PLANT))))
					{
						outlines.drawOutline(object, 2, HERB, 2);
					}
				}
			}
		}
		if (d.highlightGardeners && (!d.unpaid.isEmpty() || !d.unpaidAllotments.isEmpty()))
		{
			Map<Integer, NPC> gardeners = plugin.getGardeners();
			java.util.Set<String> keys = new java.util.HashSet<>(d.unpaid);
			keys.addAll(d.unpaidAllotments);
			for (String key : keys)
			{
				TrackedPatch patch = TrackedPatch.BY_KEY.get(key);
				NPC npc = patch == null ? null : gardeners.get(patch.gardener);
				if (npc != null)
				{
					outlines.drawOutline(npc, 2, PAY, 3);
				}
			}
		}
		return null;
	}

	/** Fills the ground under every tile of a patch, as one shape so the colour is even. */
	private void fill(Graphics2D graphics, Set<TileObject> pieces)
	{
		Area area = new Area();
		for (TileObject piece : pieces)
		{
			if (piece instanceof GameObject)
			{
				GameObject object = (GameObject) piece;
				Point from = object.getSceneMinLocation();
				Point to = object.getSceneMaxLocation();
				for (int x = from.getX(); x <= to.getX(); x++)
				{
					for (int y = from.getY(); y <= to.getY(); y++)
					{
						addTile(area, LocalPoint.fromScene(x, y, object.getWorldView()));
					}
				}
			}
			else
			{
				addTile(area, piece.getLocalLocation());
			}
		}
		if (!area.isEmpty())
		{
			graphics.setColor(COMPOSTED);
			graphics.fill(area);
		}
	}

	private void addTile(Area area, LocalPoint tile)
	{
		Polygon polygon = Perspective.getCanvasTilePoly(client, tile);
		if (polygon != null)
		{
			area.add(new Area(polygon));
		}
	}
}
