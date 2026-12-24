package com.walkonlytiles;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Stroke;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

class WalkOnlyTilesOverlay extends Overlay
{
	private static final int MAX_DRAW_DISTANCE = 32;
	private static final Stroke OUTLINE = new BasicStroke(2);

	private final Client client;
	private final WalkOnlyTilesPlugin plugin;
	private final WalkOnlyTilesConfig config;

	@Inject
	private WalkOnlyTilesOverlay(Client client, WalkOnlyTilesPlugin plugin, WalkOnlyTilesConfig config)
	{
		super(plugin);
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setPriority(PRIORITY_LOW);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		WorldView wv = client.getTopLevelWorldView();
		Player player = client.getLocalPlayer();
		if (plugin.getSceneTiles().isEmpty() || wv == null || player == null)
		{
			return null;
		}

		Color color = config.tileColor();
		Color fill = new Color(color.getRed(), color.getGreen(), color.getBlue(), config.fillOpacity());
		// On a boat, the player's position isn't in the same coordinates as the tiles
		WorldPoint playerLocation = player.getWorldView().isTopLevel() ? player.getWorldLocation() : null;

		for (WorldPoint tile : plugin.getSceneTiles())
		{
			if (tile.getPlane() != wv.getPlane()
				|| (playerLocation != null && tile.distanceTo(playerLocation) >= MAX_DRAW_DISTANCE))
			{
				continue;
			}

			LocalPoint location = LocalPoint.fromWorld(wv, tile);
			Polygon poly = location == null ? null : Perspective.getCanvasTilePoly(client, location);
			if (poly == null)
			{
				continue;
			}

			graphics.setColor(fill);
			graphics.fill(poly);
			if (config.showOutline())
			{
				graphics.setColor(color);
				graphics.setStroke(OUTLINE);
				graphics.draw(poly);
			}
		}

		return null;
	}
}
