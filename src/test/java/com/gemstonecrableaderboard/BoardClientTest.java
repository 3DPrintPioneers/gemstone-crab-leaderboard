package com.gemstonecrableaderboard;

import static org.junit.Assert.*;

import com.google.gson.Gson;

import org.junit.Test;

import java.util.concurrent.*;

public class BoardClientTest {
    private BoardClient.Report add(BoardClient.Report r, long at, String profile) {
        return BoardClient.add(
                r, profile, "Archer", 301, "north", at, 120, 15, 72, 40, 10, 3, 5, 7);
    }

    @Test
    public void cumulativeSnapshotsNeverSendProfile() {
        BoardClient.Report a = add(null, 1000, "private_key");
        BoardClient.Report b = add(a, 2000, "private_key");
        assertEquals(a.run, b.run);
        assertEquals(15, a.damage);
        assertEquals(30, b.damage);
        assertEquals(144, b.xp);
        assertEquals(6, b.attack);
        assertEquals(10, b.strength);
        assertEquals(14, b.defence);
        assertEquals(80, b.ranged);
        assertEquals(20, b.magic);
        assertFalse(new Gson().toJson(b).contains("private_key"));
    }

    @Test
    public void splitAtMidnightOrProfileChange() {
        BoardClient.Report a = add(null, 86399999, "a");
        BoardClient.Report b = add(a, 86400000, "a");
        assertNotEquals(a.run, b.run);
        assertNotEquals(b.run, add(b, 86400001, "b").run);
        assertEquals(15, b.damage);
    }
}
