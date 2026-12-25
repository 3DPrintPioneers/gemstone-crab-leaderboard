package com.gemstonecrableaderboard;

import net.runelite.client.ui.overlay.*;
import net.runelite.client.ui.overlay.components.*;

import java.awt.*;
import java.util.Locale;

import javax.inject.Inject;

final class RecordsPanel extends OverlayPanel {
    private final GemstoneCrabLeaderboardPlugin plugin;
    private final LeaderboardConfig config;

    @Inject
    RecordsPanel(GemstoneCrabLeaderboardPlugin plugin, LeaderboardConfig config) {
        this.plugin = plugin;
        this.config = config;
        setPosition(OverlayPosition.TOP_RIGHT);
        panelComponent.setPreferredSize(new Dimension(190, 0));
        panelComponent.setBackgroundColor(new Color(13, 25, 36, 218));
    }

    private void row(String key, String value, Color color) {
        panelComponent
                .getChildren()
                .add(LineComponent.builder().left(key).right(value).rightColor(color).build());
    }

    private String count(int n) {
        return String.format(Locale.US, "%,d", n);
    }

    @Override
    public Dimension render(Graphics2D g) {
        if (plugin.site == null) return null;
        Training t = plugin.state;
        Results r = plugin.results;
        History h = plugin.history;
        boolean board = config.leaders() && r.announced >= 0 && t.tick - r.announced < 100;
        if (board) {
            row("LAST BURROW", r.leaders.size() == 1 ? "Winner" : "Top 3", Dashboard.GOLD);
            for (String name : r.leaders)
                row(name, r.mine(name) ? "You" : "", r.mine(name) ? Dashboard.MINT : Color.WHITE);
        }
        if (config.history()) {
            if (h == null) row("History", "Unavailable", Dashboard.GOLD);
            else {
                row("ALL TIME", count(h.rounds) + " rounds", Dashboard.MINT);
                row("Top 3 finishes", count(h.top), Dashboard.GOLD);
                if (h.singles > 0) row("Sole winner", count(h.singles), Color.WHITE);
                row("Gems mined", count(h.total()), Dashboard.MINT);
                if (config.breakdown())
                    for (History.Gem gem : History.Gem.values())
                        row(gem.label, count(h.gems[gem.ordinal()]), Color.WHITE);
                if (config.breakdown() && h.unclassified > 0)
                    row("Unclassified", count(h.unclassified), Dashboard.GOLD);
            }
        }
        return board || config.history() ? super.render(g) : null;
    }
}
