package com.gemstonecrableaderboard;

import net.runelite.client.ui.overlay.*;
import net.runelite.client.ui.overlay.components.*;

import java.awt.*;
import java.util.Locale;

import javax.inject.Inject;

class Dashboard extends OverlayPanel {
    static final Color MINT = new Color(86, 230, 188), GOLD = new Color(255, 202, 99);
    private final GemstoneCrabLeaderboardPlugin plugin;
    private final LeaderboardConfig config;

    @Inject
    Dashboard(GemstoneCrabLeaderboardPlugin plugin, LeaderboardConfig config) {
        this.plugin = plugin;
        this.config = config;
        setPosition(OverlayPosition.TOP_LEFT);
        panelComponent.setPreferredSize(new Dimension(182, 0));
        panelComponent.setBackgroundColor(new Color(13, 25, 36, 218));
    }

    private void row(String key, String value, Color color) {
        panelComponent
                .getChildren()
                .add(LineComponent.builder().left(key).right(value).rightColor(color).build());
    }

    @Override
    public Dimension render(Graphics2D g) {
        Training t = plugin.state;
        if (plugin.site == null || (t.end < 0 && (t.lastSeen < 0 || t.tick - t.lastSeen > 10)))
            return null;
        int s = t.seconds();
        if (t.end >= 0) {
            row("BURROWED", t.eligible && t.mined < 3 ? "Mine shell" : "Take tunnel", GOLD);
            if (t.eligible) row("Shell gems", t.mined + " / 3", MINT);
        } else {
            row(
                    "BURROW",
                    s < 0 ? "Syncing" : String.format(Locale.ROOT, "~%d:%02d", s / 60, s % 60),
                    s >= 0 && s <= config.lead() ? GOLD : MINT);
            if (s >= 0) {
                ProgressBarComponent bar = new ProgressBarComponent();
                bar.setValue(s / 6.0);
                bar.setForegroundColor(s <= config.lead() ? GOLD : MINT);
                bar.setPreferredSize(new Dimension(0, 16));

                panelComponent.getChildren().add(bar);
            }
            row("Target", t.attacking ? "Attacking" : "Idle", t.attacking ? MINT : GOLD);
            if (config.details()) row("Attackers", Integer.toString(t.attackers), Color.WHITE);
        }
        if (config.details() && t.start >= 0) {
            row(
                    "Est. dmg / DPS",
                    String.format(Locale.US, "%,d / %.1f", t.damage, t.dps()),
                    Color.WHITE);
            row("Round XP", String.format(Locale.US, "%,d", t.roundXp), Color.WHITE);
            row("Session XP", String.format(Locale.US, "%,d", t.xp), MINT);
            row(
                    "XP/hr incl. HP",
                    t.tick - t.start < 100
                            ? "Warming up"
                            : String.format(Locale.US, "%,d", t.hourly()),
                    MINT);
            if (t.attack > 0) row("Attack XP", String.format(Locale.US, "%,d", t.attack), MINT);
            if (t.strength > 0)
                row("Strength XP", String.format(Locale.US, "%,d", t.strength), MINT);
            if (t.defence > 0) row("Defence XP", String.format(Locale.US, "%,d", t.defence), MINT);
            row("Session top 3", Integer.toString(plugin.results.sessionTop), GOLD);
            row("Rounds / Gems", t.rounds + " / " + t.gems, Color.WHITE);
        }
        return super.render(g);
    }
}
