package com.walkonlytiles;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import net.runelite.client.config.ConfigManager;

/**
 * A ConfigManager that keeps the plugin's saved values in memory.
 */
class FakeConfig
{
	final Map<String, String> values = new HashMap<>();
	final ConfigManager manager = mock(ConfigManager.class);

	FakeConfig()
	{
		String group = WalkOnlyTilesConfig.GROUP;
		when(manager.getConfiguration(eq(group), anyString())).thenAnswer(i -> values.get(i.<String>getArgument(1)));
		doAnswer(i -> values.put(i.getArgument(1), i.getArgument(2)))
			.when(manager).setConfiguration(eq(group), anyString(), any(String.class));
		doAnswer(i -> values.remove(i.<String>getArgument(1)))
			.when(manager).unsetConfiguration(eq(group), anyString());
	}
}
