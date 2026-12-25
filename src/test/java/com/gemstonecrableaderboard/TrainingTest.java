package com.gemstonecrableaderboard;

import static org.junit.Assert.*;

import net.runelite.api.coords.WorldPoint;

import org.junit.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class TrainingTest {
    private final Training t = new Training();

    @Test
    public void lateJoinAndInterpolation() {
        t.observe(15, 30, true);
        assertEquals(300, t.seconds());
        t.tick = 10;
        t.observe(15, 30, true);
        assertEquals(294, t.seconds());
    }

    @Test
    public void invalidBarExpiresAndRecovers() {
        t.observe(1, 0, true);
        assertEquals(-1, t.seconds());
        t.observe(50, 100, true);
        t.tick = 6;
        t.observe(-1, -1, true);
        assertEquals(-1, t.seconds());
        assertFalse(t.warn(120));
        t.observe(49, 100, true);
        assertEquals(294, t.seconds());
    }

    @Test
    public void oneReminderPerEngagedRound() {
        t.observe(5, 100, false);
        assertFalse(t.warn(30));
        t.engage();
        assertFalse(t.warn(0));
        assertTrue(t.warn(30));
        assertFalse(t.warn(30));
        t.nextRound();
        t.observe(1, 100, true);
        assertTrue(t.warn(30));
    }

    @Test
    public void idleRearmsAfterReturn() {
        t.observe(50, 100, true);
        t.tick = 14;
        t.observe(49, 100, false);
        assertFalse(t.idle(9));
        t.tick++;
        assertTrue(t.idle(9));
        assertFalse(t.idle(9));
        t.engage();
        t.tick += 15;
        assertTrue(t.idle(9));
    }

    @Test
    public void confirmedEngagementAndDps() {

        assertFalse(t.burrow());
        t.nextRound();

        t.engage();
        t.recordXp(42, 14);
        t.tick += 10;
        assertTrue(t.burrow());

        assertEquals(2, t.dps(), 0.001);
        assertFalse(t.burrow());
        assertEquals(1, t.rounds);
    }

    @Test
    public void originalXpConversion() {
        assertEquals(0, t.recordXp(0, 30));
        assertEquals(0, t.recordXp(0, 0));
        assertEquals(1, t.recordXp(1, 0));
        assertEquals(10, t.recordXp(35, 12));
        assertEquals(11, t.recordXp(37, 0));
        assertEquals(22, t.damage);
        assertEquals(115, t.roundXp);
    }

    @Test
    public void totalsSurviveMove() {
        t.engage();
        t.xp = t.roundXp = 100;
        t.tick = 100;
        t.burrow();
        for (int i = 0; i < 5; i++) t.gem();
        t.nextRound();
        assertEquals(3, t.gems);
        assertEquals(0, t.damage);
        assertEquals(0, t.roundXp);
        assertEquals(6000, t.hourly());
    }

    @Test
    public void renderStates() {
        GemstoneCrabLeaderboardPlugin plugin = new GemstoneCrabLeaderboardPlugin();
        plugin.site = new WorldPoint(1353, 3112, 0);
        plugin.state = t;
        Dashboard panel = new Dashboard(plugin, new LeaderboardConfig() {});
        Graphics2D g = new BufferedImage(300, 400, BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            assertNull(panel.render(g));
            t.observe(-1, -1, true);
            assertTrue(panel.render(g).height > 0);
            t.observe(4, 100, true);
            assertTrue(panel.render(g).height > 0);
            t.burrow();
            assertTrue(panel.render(g).height > 0);
        } finally {
            g.dispose();
        }
    }
}
