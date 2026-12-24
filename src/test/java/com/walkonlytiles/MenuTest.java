package com.walkonlytiles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.gson.Gson;
import java.awt.Color;
import java.util.Arrays;
import java.util.Collections;
import java.util.function.Consumer;
import net.runelite.api.Client;
import net.runelite.api.KeyCode;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.Point;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOpened;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.Silent.class)
public class MenuTest
{
	private static final int BASE_X = 3200;
	private static final int BASE_Y = 3200;
	private static final int SCENE_X = 22;
	private static final int SCENE_Y = 18;
	private static final WorldPoint TILE = new WorldPoint(BASE_X + SCENE_X, BASE_Y + SCENE_Y, 0);
	private static final int BOAT = 7;

	@Mock
	private Client client;

	@Mock
	private WorldView world;

	@Mock
	private WorldView boat;

	@Mock
	private Menu menu;

	@Mock
	private WalkOnlyTilesConfig config;

	@Spy
	private TileStore tileStore = new TileStore(new FakeConfig().manager, new Gson());

	@InjectMocks
	private WalkOnlyTilesPlugin plugin;

	private final MenuEntry created = mock(MenuEntry.class, RETURNS_SELF);

	@Before
	public void before()
	{
		when(client.getTopLevelWorldView()).thenReturn(world);
		when(client.getWorldView(WorldView.TOPLEVEL)).thenReturn(world);
		when(client.getWorldView(BOAT)).thenReturn(boat);
		when(client.getMenu()).thenReturn(menu);
		when(config.menuColor()).thenReturn(new Color(255, 105, 255));
		when(menu.createMenuEntry(anyInt())).thenReturn(created);

		when(world.getId()).thenReturn(WorldView.TOPLEVEL);
		when(world.isTopLevel()).thenReturn(true);
		when(world.getBaseX()).thenReturn(BASE_X);
		when(world.getBaseY()).thenReturn(BASE_Y);
		when(world.getSizeX()).thenReturn(104);
		when(world.getSizeY()).thenReturn(104);
		when(world.contains(any(WorldPoint.class))).thenAnswer(i ->
		{
			WorldPoint p = i.getArgument(0);
			return WorldPoint.isInScene(world, p.getX(), p.getY());
		});
		when(world.getMapRegions()).thenReturn(new int[]{TILE.getRegionID()});

		LocalPoint tileLocation = LocalPoint.fromScene(SCENE_X, SCENE_Y, world);
		Tile tile = mock(Tile.class);
		when(tile.getLocalLocation()).thenReturn(tileLocation);
		when(world.getSelectedSceneTile()).thenReturn(tile);
		when(client.isKeyPressed(KeyCode.KC_SHIFT)).thenReturn(true);
	}

	private static MenuEntry entry(MenuAction type, int worldView)
	{
		MenuEntry entry = mock(MenuEntry.class);
		when(entry.getType()).thenReturn(type);
		when(entry.getWorldViewId()).thenReturn(worldView);
		when(entry.getParam0()).thenReturn(SCENE_X);
		when(entry.getParam1()).thenReturn(SCENE_Y);
		return entry;
	}

	private MenuEntry add(MenuEntry entry)
	{
		plugin.onMenuEntryAdded(new MenuEntryAdded(entry));
		return entry;
	}

	private void open(MenuEntry... entries)
	{
		MenuOpened event = new MenuOpened();
		event.setMenuEntries(entries);
		plugin.onMenuOpened(event);
	}

	@SuppressWarnings("unchecked")
	private void clickCreated()
	{
		ArgumentCaptor<Consumer<MenuEntry>> onClick = ArgumentCaptor.forClass(Consumer.class);
		verify(created).onClick(onClick.capture());
		onClick.getValue().accept(created);
	}

	@Test
	public void movesItemOptionsBelowWalkOnMarkedTile()
	{
		tileStore.toggle(TILE);

		for (MenuAction type : new MenuAction[]{MenuAction.GROUND_ITEM_FIRST_OPTION, MenuAction.GROUND_ITEM_SECOND_OPTION,
			MenuAction.GROUND_ITEM_THIRD_OPTION, MenuAction.GROUND_ITEM_FOURTH_OPTION, MenuAction.GROUND_ITEM_FIFTH_OPTION})
		{
			verify(add(entry(type, WorldView.TOPLEVEL))).setDeprioritized(true);
		}
	}

	@Test
	public void leavesUnmarkedTilesAlone()
	{
		tileStore.toggle(TILE.dx(1));

		verify(add(entry(MenuAction.GROUND_ITEM_THIRD_OPTION, WorldView.TOPLEVEL)), never()).setDeprioritized(anyBoolean());
	}

	@Test
	public void leavesEveryOtherOptionAloneOnMarkedTile()
	{
		tileStore.toggle(TILE);

		for (MenuAction type : MenuAction.values())
		{
			if (!type.name().matches("GROUND_ITEM_(FIRST|SECOND|THIRD|FOURTH|FIFTH)_OPTION"))
			{
				verify(add(entry(type, WorldView.TOPLEVEL)), never()).setDeprioritized(anyBoolean());
			}
		}
	}

	@Test
	public void ignoresItemsOnBoats()
	{
		tileStore.toggle(TILE);

		verify(add(entry(MenuAction.GROUND_ITEM_THIRD_OPTION, BOAT)), never()).setDeprioritized(anyBoolean());
	}

	@Test
	public void shiftRightClickMarksTheTile()
	{
		open(entry(MenuAction.WALK, WorldView.TOPLEVEL));

		verify(created).setOption("<col=ff69ff>Set walk-only</col>");
		verify(created).setTarget("<col=ff69ff>Tile</col>");
		verify(created).setType(MenuAction.RUNELITE);
		assertFalse(tileStore.contains(TILE));

		clickCreated();
		assertTrue(tileStore.contains(TILE));
		assertEquals(1, plugin.getSceneTiles().size());
		assertEquals(TILE, plugin.getSceneTiles().get(0));
	}

	@Test
	public void shiftRightClickUnmarksAMarkedTile()
	{
		tileStore.toggle(TILE);
		open(entry(MenuAction.WALK, WorldView.TOPLEVEL));

		verify(created).setOption("<col=ff69ff>Unset walk-only</col>");
		clickCreated();
		assertFalse(tileStore.contains(TILE));
		assertTrue(plugin.getSceneTiles().isEmpty());
	}

	@Test
	public void canMarkATileWithItemsOnIt()
	{
		open(entry(MenuAction.WALK, WorldView.TOPLEVEL), entry(MenuAction.GROUND_ITEM_THIRD_OPTION, WorldView.TOPLEVEL));

		verify(created).setOption("<col=ff69ff>Set walk-only</col>");
	}

	@Test
	public void notOfferedOnNpcs()
	{
		MenuEntry npc = entry(MenuAction.NPC_FIRST_OPTION, WorldView.TOPLEVEL);
		when(npc.getNpc()).thenReturn(mock(NPC.class));

		open(entry(MenuAction.WALK, WorldView.TOPLEVEL), npc);
		open(npc, entry(MenuAction.WALK, WorldView.TOPLEVEL));

		verify(menu, never()).createMenuEntry(anyInt());
	}

	@Test
	public void notOfferedWithoutShiftOrAWalkableTile()
	{
		open(entry(MenuAction.CC_OP, WorldView.TOPLEVEL));
		open(entry(MenuAction.WALK, BOAT));
		when(client.isKeyPressed(KeyCode.KC_SHIFT)).thenReturn(false);
		open(entry(MenuAction.WALK, WorldView.TOPLEVEL));

		verify(menu, never()).createMenuEntry(anyInt());
		verify(created, never()).onClick(any());
	}

	/**
	 * Opens a menu at 100, 200 with "Set walk-only Tile" in the given row, and hovers a position.
	 */
	private MenuEntry hover(int row, int mouseX, int mouseY)
	{
		MenuEntry[] entries = new MenuEntry[5];
		for (int i = 0; i < entries.length; i++)
		{
			entries[i] = entry(MenuAction.WALK, WorldView.TOPLEVEL);
		}
		MenuEntry ours = entry(MenuAction.RUNELITE, WorldView.TOPLEVEL);
		when(ours.getOption()).thenReturn("<col=ff69ff>Set walk-only</col>");
		entries[entries.length - 1 - row] = ours;
		MenuEntry otherPlugin = entry(MenuAction.RUNELITE, WorldView.TOPLEVEL);
		when(otherPlugin.getOption()).thenReturn("Mark");
		entries[0] = otherPlugin;

		when(client.isMenuOpen()).thenReturn(true);
		when(client.getMouseCanvasPosition()).thenReturn(new Point(mouseX, mouseY));
		when(menu.getMenuEntries()).thenReturn(entries);
		when(menu.getMenuX()).thenReturn(100);
		when(menu.getMenuY()).thenReturn(200);
		when(menu.getMenuWidth()).thenReturn(120);

		plugin.onBeforeRender(new BeforeRender());
		verify(otherPlugin, never()).setOption(any());
		return ours;
	}

	private static void verifyHovered(MenuEntry entry)
	{
		verify(entry).setOption("Set walk-only");
		verify(entry).setTarget("Tile");
	}

	private static void verifyNotHovered(MenuEntry entry)
	{
		verify(entry).setOption("<col=ff69ff>Set walk-only</col>");
		verify(entry).setTarget("<col=ff69ff>Tile</col>");
	}

	@Test
	public void usesTheGameHoverColorOnlyOnTheHoveredRow()
	{
		// Rows are 15 high, below a 19 high header
		verifyNotHovered(hover(0, 150, 218));
		verifyHovered(hover(0, 150, 219));
		verifyHovered(hover(0, 150, 233));
		verifyNotHovered(hover(0, 150, 234));

		verifyNotHovered(hover(2, 150, 248));
		verifyHovered(hover(2, 150, 249));
	}

	@Test
	public void notHoveredBesideTheMenu()
	{
		verifyNotHovered(hover(0, 99, 225));
		verifyNotHovered(hover(0, 221, 225));
	}

	@Test
	public void hoverAccountsForScrolledMenus()
	{
		when(client.getMenuScroll()).thenReturn(2);

		verifyHovered(hover(2, 150, 225));
		verifyNotHovered(hover(0, 150, 225));
	}

	@Test
	public void leavesTheMenuAloneWhileClosed()
	{
		plugin.onBeforeRender(new BeforeRender());

		verify(client, never()).getMenu();
	}

	@Test
	public void marksApplyInsideInstances()
	{
		// The instance chunk under the cursor is a copy of the real map chunk that contains TILE
		int[][][] chunks = new int[4][13][13];
		for (int[][] plane : chunks)
		{
			for (int[] column : plane)
			{
				Arrays.fill(column, -1);
			}
		}
		chunks[0][SCENE_X / 8][SCENE_Y / 8] = (TILE.getX() / 8) << 14 | (TILE.getY() / 8) << 3;
		when(world.isInstance()).thenReturn(true);
		when(world.getInstanceTemplateChunks()).thenReturn(chunks);
		when(world.getBaseX()).thenReturn(6400);
		when(world.getBaseY()).thenReturn(6400);

		open(entry(MenuAction.WALK, WorldView.TOPLEVEL));
		clickCreated();

		// Saved as the real tile, drawn at its place in the instance
		assertTrue(tileStore.contains(TILE));
		assertEquals(Collections.singletonList(new WorldPoint(6400 + SCENE_X, 6400 + SCENE_Y, 0)), plugin.getSceneTiles());
		verify(add(entry(MenuAction.GROUND_ITEM_THIRD_OPTION, WorldView.TOPLEVEL))).setDeprioritized(true);
	}
}
