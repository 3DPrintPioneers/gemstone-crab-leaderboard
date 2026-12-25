package com.gemstonecrableaderboard;

import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;

import java.awt.*;
import java.util.Locale;

import javax.inject.Inject;

final class RankingPanel extends Overlay {
    private static final int WIDTH = 358, STEP = 16, CELL = 35;
    private static final Font FONT = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Color BACKGROUND = new Color(10, 22, 33, 236);
    private static final Color MUTED = new Color(172, 192, 206);
    private static final Color BAND = new Color(255, 255, 255, 12);
    private static final String[] LABELS = {"Dmg", "XP", "Atk", "Str", "Def", "Rng", "Mag"};
    private static final LeaderboardConfig.Metric[] METRICS = {
        LeaderboardConfig.Metric.DAMAGE,
        LeaderboardConfig.Metric.XP,
        LeaderboardConfig.Metric.ATTACK,
        LeaderboardConfig.Metric.STRENGTH,
        LeaderboardConfig.Metric.DEFENCE,
        LeaderboardConfig.Metric.RANGED,
        LeaderboardConfig.Metric.MAGIC
    };
    private final GemstoneCrabLeaderboardPlugin plugin;
    private final LeaderboardConfig config;
    private BoardClient.Page lastPage;
    private String[][] cells;

    @Inject
    RankingPanel(GemstoneCrabLeaderboardPlugin plugin, LeaderboardConfig config) {
        this.plugin = plugin;
        this.config = config;
        setPosition(OverlayPosition.BOTTOM_LEFT);
    }

    @Override
    public Dimension render(Graphics2D g) {
        if (plugin.site == null || !config.board()) return null;
        BoardClient b = plugin.board;
        BoardClient.Page page = b.page;
        Graphics2D c = (Graphics2D) g.create();
        try {
            c.setFont(FONT);
            c.setRenderingHint(
                    RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (page != lastPage) {
                cells = page == null ? null : format(page.rows, c.getFontMetrics());
                lastPage = page;
            }
            int n = cells == null ? 0 : cells.length;
            int height = n == 0 ? 20 : 36 + STEP * n;
            int width = n == 0 ? 245 : WIDTH;
            c.setColor(BACKGROUND);
            c.fillRoundRect(0, 0, width, height, 6, 6);
            c.setColor(Dashboard.MINT);
            c.drawString("GEMSTONE  /  " + config.period(), 7, 13);
            c.setColor(MUTED);
            right(c, b.status + "   " + (plugin.sharing ? b.upload : "View only"), width - 7, 13);
            if (n > 0) {
                c.setColor(BAND);
                c.fillRect(0, 17, width, STEP);
                c.setColor(MUTED);
                c.drawString("#", 7, 29);
                c.drawString("Player", 23, 29);
                LeaderboardConfig.Metric sort = config.sort();
                for (int j = 0; j < LABELS.length; j++) {
                    c.setColor(sort == METRICS[j] ? Dashboard.MINT : MUTED);
                    right(c, LABELS[j], edge(j), 29);
                }
                for (int i = 0; i < n; i++) {
                    int y = 45 + i * STEP;
                    String[] row = cells[i];
                    if (i % 2 == 1) {
                        c.setColor(BAND);
                        c.fillRect(0, y - 12, width, STEP);
                    }
                    c.setColor(page.rows[i].place == 1 ? Dashboard.GOLD : Color.WHITE);
                    right(c, row[0], 18, y);
                    c.drawString(row[1], 23, y);
                    for (int j = 0; j < LABELS.length; j++) {
                        c.setColor(
                                row[j + 2].equals("0")
                                        ? MUTED
                                        : sort == METRICS[j] ? Dashboard.MINT : Color.WHITE);
                        right(c, row[j + 2], edge(j), y);
                    }
                }
            }
            return new Dimension(width, height);
        } finally {
            c.dispose();
        }
    }

    private static int edge(int j) {
        return WIDTH - 7 - (LABELS.length - 1 - j) * CELL;
    }

    // Format once per server refresh, not on every frame.
    static String[][] format(BoardClient.Row[] rows, FontMetrics fm) {
        String[][] out = new String[rows.length][];
        for (int i = 0; i < rows.length; i++) {
            BoardClient.Row r = rows[i];
            String name = r.name;
            if (fm.stringWidth(name) > 80) {
                while (!name.isEmpty() && fm.stringWidth(name + "…") > 80)
                    name = name.substring(0, name.length() - 1);
                name += "…";
            }
            out[i] =
                    new String[] {
                        Long.toString(r.place),
                        name,
                        num(r.damage),
                        num(r.xp),
                        num(r.attack),
                        num(r.strength),
                        num(r.defence),
                        num(r.ranged),
                        num(r.magic)
                    };
        }
        return out;
    }

    private static void right(Graphics2D c, String text, int x, int y) {
        c.drawString(text, x - c.getFontMetrics().stringWidth(text), y);
    }

    static String num(long n) {
        if (n < 10000) return String.format(Locale.US, "%,d", n);
        long unit = n >= 999500000 ? 1000000000 : n >= 999500 ? 1000000 : 1000;
        String suffix = unit == 1000 ? "K" : unit == 1000000 ? "M" : "B";
        double amount = (double) n / unit;
        return amount >= 99.95
                ? Math.round(amount) + suffix
                : String.format(Locale.US, "%.1f%s", amount, suffix);
    }
}
