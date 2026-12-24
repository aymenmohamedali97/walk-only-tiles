package com.walkonlytiles;

import com.google.inject.Provides;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import lombok.AccessLevel;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.KeyCode;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.WorldViewLoaded;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ColorUtil;

@PluginDescriptor(
	name = "Walk-Only Tiles",
	description = "Mark tiles so that left-clicking them always walks instead of picking up items",
	tags = {"tile", "walk", "ground", "items", "take", "pickup", "misclick"}
)
public class WalkOnlyTilesPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private WalkOnlyTilesConfig config;

	@Inject
	private WalkOnlyTilesOverlay overlay;

	@Inject
	private TileStore tileStore;

	/**
	 * Marked tiles in the loaded scene, as scene (not instance template) coordinates.
	 */
	@Getter(AccessLevel.PACKAGE)
	private final List<WorldPoint> sceneTiles = new ArrayList<>();

	@Provides
	WalkOnlyTilesConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(WalkOnlyTilesConfig.class);
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
		clientThread.invoke(this::reload);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		clientThread.invoke(this::reload);
	}

	@Subscribe
	public void onWorldViewLoaded(WorldViewLoaded event)
	{
		if (event.getWorldView().isTopLevel())
		{
			updateSceneTiles();
		}
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		MenuEntry entry = event.getMenuEntry();
		if (!isGroundItemOption(entry.getType()))
		{
			return;
		}

		WorldView wv = client.getWorldView(entry.getWorldViewId());
		if (wv == null || !wv.isTopLevel())
		{
			return;
		}

		LocalPoint itemLocation = LocalPoint.fromScene(entry.getParam0(), entry.getParam1(), wv);
		if (tileStore.contains(WorldPoint.fromLocalInstance(client, itemLocation)))
		{
			// Sorts the option below "Walk here", which makes walking the left-click
			entry.setDeprioritized(true);
		}
	}

	@Subscribe
	public void onMenuOpened(MenuOpened event)
	{
		if (!client.isKeyPressed(KeyCode.KC_SHIFT))
		{
			return;
		}

		boolean canWalk = false;
		for (MenuEntry entry : event.getMenuEntries())
		{
			if (entry.getNpc() != null)
			{
				// Only tiles can be marked, so don't offer it when clicking an NPC
				return;
			}
			canWalk |= entry.getType() == MenuAction.WALK && entry.getWorldViewId() == WorldView.TOPLEVEL;
		}

		WorldView wv = client.getTopLevelWorldView();
		if (!canWalk || wv == null)
		{
			return;
		}

		Tile tile = wv.getSelectedSceneTile();
		if (tile == null)
		{
			return;
		}

		WorldPoint location = WorldPoint.fromLocalInstance(client, tile.getLocalLocation());
		String option = tileStore.contains(location) ? "Unset walk-only" : "Set walk-only";
		Color color = config.menuColor();
		client.getMenu().createMenuEntry(-1)
			.setOption(ColorUtil.wrapWithColorTag(option, color))
			.setTarget(ColorUtil.wrapWithColorTag("Tile", color))
			.setType(MenuAction.RUNELITE)
			.onClick(e ->
			{
				tileStore.toggle(location);
				updateSceneTiles();
			});
	}

	/**
	 * Take, and any other option on the item itself such as Light. Using an item or spell on
	 * a ground item has its own type and is left alone.
	 */
	private static boolean isGroundItemOption(MenuAction type)
	{
		switch (type)
		{
			case GROUND_ITEM_FIRST_OPTION:
			case GROUND_ITEM_SECOND_OPTION:
			case GROUND_ITEM_THIRD_OPTION:
			case GROUND_ITEM_FOURTH_OPTION:
			case GROUND_ITEM_FIFTH_OPTION:
				return true;
			default:
				return false;
		}
	}

	private void reload()
	{
		tileStore.reset();
		updateSceneTiles();
	}

	private void updateSceneTiles()
	{
		sceneTiles.clear();

		WorldView wv = client.getTopLevelWorldView();
		if (wv == null || wv.getMapRegions() == null)
		{
			return;
		}

		for (int regionId : wv.getMapRegions())
		{
			for (WorldPoint tile : tileStore.getRegion(regionId))
			{
				sceneTiles.addAll(WorldPoint.toLocalInstance(wv, tile));
			}
		}
	}
}
