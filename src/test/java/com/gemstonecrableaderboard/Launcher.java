package com.gemstonecrableaderboard;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class Launcher {
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        ExternalPluginManager.loadBuiltin(GemstoneCrabLeaderboardPlugin.class);
        RuneLite.main(args);
    }
}
