package com.treerunning;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.runelite.client.config.ConfigItem;
import org.junit.Test;

/** Keeps the Settings tab's list in step with the config: nothing missing, nothing extra, same labels. */
public class SettingsCatalogTest
{
	private static final Set<String> INTERNAL = new HashSet<>(Arrays.asList(
		"bankFilter", "stopOrder", "patchOrder", "travelText", "bankStops", "herbOrder", "herbPriority", "settingsMoved"));

	@Test
	public void everyConfigSettingIsInTheTab()
	{
		Map<String, SettingsCatalog.Def> byKey = new HashMap<>();
		for (SettingsCatalog.Def def : SettingsCatalog.all(DefaultConfig.create()))
		{
			assertTrue("listed twice: " + def.key, byKey.put(def.key, def) == null);
			assertNotNull("no value: " + def.key, def.value.get());
		}
		int shown = 0;
		for (Method method : TreeRunningConfig.class.getMethods())
		{
			ConfigItem item = method.getAnnotation(ConfigItem.class);
			// The old one-herb-per-patch choices aren't shown; they only fill the herb lists the first time.
			if (item == null || INTERNAL.contains(item.keyName()) || TreeRunningConfig.HERB_CHOICE_KEYS.containsValue(item.keyName()))
			{
				continue;
			}
			SettingsCatalog.Def def = byKey.get(item.keyName());
			assertNotNull("missing from the Settings tab: " + item.keyName(), def);
			assertEquals(item.name(), def.name);
			assertEquals(item.description(), def.description);
			assertEquals(item.section(), def.section);
			shown++;
		}
		assertEquals(shown, byKey.size());
	}

	@Test
	public void everyItemIsHiddenFromRuneLitesMenuExceptTheNote()
	{
		for (Method method : TreeRunningConfig.class.getMethods())
		{
			ConfigItem item = method.getAnnotation(ConfigItem.class);
			if (item != null && !item.keyName().equals("settingsMoved"))
			{
				assertTrue("not hidden: " + item.keyName(), item.hidden());
			}
		}
	}
}
