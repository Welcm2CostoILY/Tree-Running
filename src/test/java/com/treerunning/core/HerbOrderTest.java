package com.treerunning.core;

import static org.junit.Assert.assertEquals;

import com.treerunning.data.HerbLocation;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class HerbOrderTest
{
	@Test
	public void defaultsFollowTheBuiltInOrder()
	{
		assertEquals(Arrays.asList(HerbLocation.values()), HerbOrder.defaults().getLocations());
	}

	@Test
	public void savedNamesWinAndMissingPatchesAreAppended()
	{
		HerbOrder order = HerbOrder.fromNames(Arrays.asList("WEISS", "NOPE", "FALADOR", "WEISS"));
		List<HerbLocation> list = order.getLocations();
		assertEquals(HerbLocation.WEISS, list.get(0));
		assertEquals(HerbLocation.FALADOR, list.get(1));
		assertEquals(HerbLocation.values().length, list.size());
		assertEquals(HerbLocation.FARMING_GUILD, list.get(2));
	}

	@Test
	public void movingStopsAtTheEnds()
	{
		HerbOrder order = HerbOrder.defaults().move(HerbLocation.FARMING_GUILD, -3);
		assertEquals(HerbLocation.FARMING_GUILD, order.getLocations().get(0));
		HerbOrder down = order.move(HerbLocation.FARMING_GUILD, 2);
		assertEquals(HerbLocation.FARMING_GUILD, down.getLocations().get(2));
		assertEquals(down.getLocations(), HerbOrder.fromNames(down.names()).getLocations());
	}
}
