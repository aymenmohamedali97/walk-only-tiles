package com.walkonlytiles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class TileStoreTest
{
	private static final WorldPoint TILE = new WorldPoint(3222, 3218, 0);

	private final FakeConfig config = new FakeConfig();
	private final TileStore store = newStore();

	private TileStore newStore()
	{
		return new TileStore(config.manager, new Gson());
	}

	@Test
	public void marksOnlyTheChosenTile()
	{
		store.toggle(TILE);

		assertTrue(store.contains(TILE));
		assertFalse(store.contains(TILE.dx(1)));
		assertFalse(store.contains(TILE.dy(1)));
		assertFalse(store.contains(new WorldPoint(TILE.getX(), TILE.getY(), 1)));
	}

	@Test
	public void marksSurviveARestart()
	{
		WorldPoint upstairs = new WorldPoint(3205, 3209, 2);
		WorldPoint otherRegion = new WorldPoint(2440, 3090, 0);
		store.toggle(TILE);
		store.toggle(upstairs);
		store.toggle(otherRegion);

		TileStore restarted = newStore();
		assertTrue(restarted.contains(TILE));
		assertTrue(restarted.contains(upstairs));
		assertTrue(restarted.contains(otherRegion));
		assertFalse(restarted.contains(TILE.dx(1)));
	}

	@Test
	public void unmarkingKeepsOtherTilesAndCleansUp()
	{
		store.toggle(TILE);
		store.toggle(TILE.dx(1));

		store.toggle(TILE);
		assertFalse(newStore().contains(TILE));
		assertTrue(newStore().contains(TILE.dx(1)));

		store.toggle(TILE.dx(1));
		assertTrue(config.values.isEmpty());
	}

	@Test
	public void resetReadsTheConfigAgain()
	{
		store.toggle(TILE);
		config.values.clear();
		assertTrue(store.contains(TILE));

		store.reset();
		assertFalse(store.contains(TILE));
	}

	@Test
	public void unreadableDataIsTreatedAsNoTiles()
	{
		config.values.put("region_" + TILE.getRegionID(), "{not json");

		assertFalse(store.contains(TILE));
		store.toggle(TILE);
		assertEquals(1, newStore().getRegion(TILE.getRegionID()).size());
	}
}
