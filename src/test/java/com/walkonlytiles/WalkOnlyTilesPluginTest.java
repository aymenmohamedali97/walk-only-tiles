package com.walkonlytiles;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/**
 * Not a test: opens a developer copy of RuneLite with the plugin loaded.
 */
public class WalkOnlyTilesPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(WalkOnlyTilesPlugin.class);
		RuneLite.main(args);
	}
}
