package com.walkonlytiles;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup(WalkOnlyTilesConfig.GROUP)
public interface WalkOnlyTilesConfig extends Config
{
	String GROUP = "walk-only-tiles";

	@ConfigItem(
		keyName = "showOutline",
		name = "Show outline",
		description = "Draw an outline around walk-only tiles",
		position = 1
	)
	default boolean showOutline()
	{
		return true;
	}

	@ConfigItem(
		keyName = "tileColor",
		name = "Tile color",
		description = "Color of the outline and fill",
		position = 2
	)
	default Color tileColor()
	{
		return Color.CYAN;
	}

	@Range(max = 255)
	@ConfigItem(
		keyName = "fillOpacity",
		name = "Fill opacity",
		description = "How solid the fill is, from 0 (no fill) to 255",
		position = 3
	)
	default int fillOpacity()
	{
		return 30;
	}

	@ConfigItem(
		keyName = "menuColor",
		name = "Menu text color",
		description = "Color of the set and unset options in the right-click menu",
		position = 4
	)
	default Color menuColor()
	{
		return new Color(255, 105, 255);
	}
}
