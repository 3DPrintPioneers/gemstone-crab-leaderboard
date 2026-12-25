package com.gemstonecrableaderboard;

import net.runelite.client.util.Text;

import java.util.*;

final class Results {
    private static final String THREE = "The top three crab crushers were ";
    private static final String ONE = "The top crab crusher was ";
    List<String> leaders = Collections.emptyList();
    int announced = -1, sessionTop;
    String local = "";

    private static String clean(String name) {
        return Text.removeTags(name)
                .replace('\u00a0', ' ')
                .replace('_', ' ')
                .trim()
                .replaceAll(" +", " ");
    }

    boolean mine(String name) {
        return local.equalsIgnoreCase(name);
    }

    boolean accept(String raw, String player, int tick) {
        String msg = clean(raw);
        boolean single = msg.startsWith(ONE);
        if ((!single && !msg.startsWith(THREE))
                || player == null
                || (announced >= 0 && tick - announced < 100)) return false;
        String body =
                msg.substring(single ? ONE.length() : THREE.length()).replaceFirst("[!.]$", "");
        String[] names = single ? new String[] {body} : body.split("\\s*,\\s*&?\\s*|\\s*&\\s*", -1);
        if (names.length != (single ? 1 : 3)) return false;
        Set<String> seen = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String name : names)
            if (!name.matches("[A-Za-z0-9 -]{1,12}") || !seen.add(name)) return false;
        leaders = Arrays.asList(names);
        local = clean(player);
        announced = tick;
        if (seen.contains(local)) sessionTop++;
        return true;
    }
}
