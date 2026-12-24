package com.walkonlytiles;

import com.google.common.base.Strings;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.config.ConfigManager;

/**
 * The marked tiles, saved in the config by map region. Only accessed on the client thread.
 */
@Slf4j
@Singleton
class TileStore
{
	private static final String REGION_PREFIX = "region_";

	private final ConfigManager configManager;
	private final Gson gson;
	private final Map<Integer, Set<WorldPoint>> regions = new HashMap<>();

	@Inject
	TileStore(ConfigManager configManager, Gson gson)
	{
		this.configManager = configManager;
		this.gson = gson;
	}

	boolean contains(WorldPoint tile)
	{
		return getRegion(tile.getRegionID()).contains(tile);
	}

	Set<WorldPoint> getRegion(int regionId)
	{
		return regions.computeIfAbsent(regionId, this::load);
	}

	void toggle(WorldPoint tile)
	{
		int regionId = tile.getRegionID();
		Set<WorldPoint> tiles = getRegion(regionId);
		if (!tiles.remove(tile))
		{
			tiles.add(tile);
		}
		save(regionId, tiles);
	}

	/**
	 * Forget the loaded tiles, so they are read from the config again.
	 */
	void reset()
	{
		regions.clear();
	}

	private Set<WorldPoint> load(int regionId)
	{
		Set<WorldPoint> tiles = new HashSet<>();
		String json = configManager.getConfiguration(WalkOnlyTilesConfig.GROUP, REGION_PREFIX + regionId);
		if (Strings.isNullOrEmpty(json))
		{
			return tiles;
		}

		try
		{
			SavedTile[] saved = gson.fromJson(json, SavedTile[].class);
			for (SavedTile t : saved)
			{
				tiles.add(WorldPoint.fromRegion(regionId, t.regionX, t.regionY, t.plane));
			}
		}
		catch (JsonParseException e)
		{
			log.warn("Unable to read walk-only tiles for region {}", regionId, e);
		}
		return tiles;
	}

	private void save(int regionId, Set<WorldPoint> tiles)
	{
		String key = REGION_PREFIX + regionId;
		if (tiles.isEmpty())
		{
			configManager.unsetConfiguration(WalkOnlyTilesConfig.GROUP, key);
			return;
		}

		SavedTile[] saved = tiles.stream()
			.map(t -> new SavedTile(t.getRegionX(), t.getRegionY(), t.getPlane()))
			.toArray(SavedTile[]::new);
		configManager.setConfiguration(WalkOnlyTilesConfig.GROUP, key, gson.toJson(saved));
	}

	@Value
	private static class SavedTile
	{
		int regionX;
		int regionY;
		int plane;
	}
}
