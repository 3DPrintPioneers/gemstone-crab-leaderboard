package com.gemstonecrableaderboard;

import static org.junit.Assert.*;

import net.runelite.api.coords.WorldPoint;

import org.junit.Test;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

public class RankingPanelTest {
    private static BoardClient.Row row(
            int place,
            String name,
            long damage,
            long xp,
            long attack,
            long strength,
            long defence,
            long ranged,
            long magic) {
        BoardClient.Row r = new BoardClient.Row();
        r.place = place;
        r.name = name;
        r.damage = damage;
        r.xp = xp;
        r.attack = attack;
        r.strength = strength;
        r.defence = defence;
        r.ranged = ranged;
        r.magic = magic;
        return r;
    }

    @Test
    public void allSkillsInDisplayOrder() {
        FontMetrics fm = new BufferedImage(1, 1, 2).createGraphics().getFontMetrics();
        BoardClient.Row r = row(1, "Example", 1234, 6000, 100, 200, 300, 400, 500);
        assertArrayEquals(
                new String[] {"1", "Example", "1,234", "6,000", "100", "200", "300", "400", "500"},
                RankingPanel.format(new BoardClient.Row[] {r}, fm)[0]);
        assertEquals("10.0K", RankingPanel.num(10000));
        assertEquals("1.0M", RankingPanel.num(999999));
        assertEquals("1.2B", RankingPanel.num(1200000000));
    }

    @Test
    public void compactAtEverySort() throws Exception {
        GemstoneCrabLeaderboardPlugin p = new GemstoneCrabLeaderboardPlugin();
        p.board = new BoardClient(null, new okhttp3.OkHttpClient(), new com.google.gson.Gson());
        p.board.status = "Live";
        p.board.upload = "Shared";
        p.sharing = true;
        BoardClient.Row sample = row(1, "River Ash", 1563, 7316, 0, 5393, 0, 0, 77);
        for (LeaderboardConfig.Metric sort : LeaderboardConfig.Metric.values()) {
            LeaderboardConfig cfg =
                    new LeaderboardConfig() {
                        public boolean board() {
                            return true;
                        }

                        public Metric sort() {
                            return sort;
                        }
                    };
            RankingPanel panel = new RankingPanel(p, cfg);
            BufferedImage canvas = new BufferedImage(420, 220, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            try {
                p.site = null;
                assertNull(panel.render(g));
                p.site = new WorldPoint(1353, 3112, 0);
                p.board.page = null;
                assertEquals(20, panel.render(g).height);
                for (int n : new int[] {1, 10}) {
                    BoardClient.Page page = new BoardClient.Page();
                    page.rows = new BoardClient.Row[n];
                    page.rows[0] = sample;
                    for (int i = 1; i < n; i++)
                        page.rows[i] =
                                row(
                                        i + 1,
                                        "WWWWWWWWWWWW",
                                        9999,
                                        1300000000,
                                        10000,
                                        99999,
                                        100000,
                                        999500,
                                        12345678);
                    p.board.page = page;
                    g.setComposite(AlphaComposite.Clear);
                    g.fillRect(0, 0, 420, 220);
                    g.setComposite(AlphaComposite.SrcOver);
                    Dimension d = panel.render(g);
                    assertEquals(358, d.width);
                    assertEquals(36 + 16 * n, d.height);
                    if (sort == LeaderboardConfig.Metric.DAMAGE)
                        ImageIO.write(
                                canvas.getSubimage(0, 0, d.width, d.height),
                                "png",
                                new File("build/compact-" + n + ".png"));
                }
            } finally {
                g.dispose();
            }
        }
    }
}
