package com.gemstonecrableaderboard;

import net.runelite.client.ui.overlay.*;

import java.awt.*;

import javax.inject.Inject;

class Guide extends Overlay {
    private final GemstoneCrabLeaderboardPlugin plugin;
    private final LeaderboardConfig config;

    @Inject
    Guide(GemstoneCrabLeaderboardPlugin plugin, LeaderboardConfig config) {
        this.plugin = plugin;
        this.config = config;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_SCENE);
    }

    @Override
    public Dimension render(Graphics2D g) {
        Training t = plugin.state;
        if (!config.guide() || t.end < 0) return null;
        if (plugin.shell != null && t.eligible && t.mined < 3)
            mark(g, plugin.shell.getConvexHull(), Dashboard.GOLD);
        if (plugin.exit != null) mark(g, plugin.exit.getConvexHull(), Dashboard.MINT);
        return null;
    }

    private void mark(Graphics2D g, Shape shape, Color color) {
        if (shape != null) OverlayUtil.renderPolygon(g, shape, color);
    }
}
