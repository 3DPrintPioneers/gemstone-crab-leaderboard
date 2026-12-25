package com.gemstonecrableaderboard;

import java.util.Arrays;
import java.util.function.Function;
import java.util.stream.Collectors;

final class History {
    enum Gem {
        OPAL("Opal", "opals"),
        JADE("Jade", "jades"),
        TOPAZ("Red topaz", "redTopaz"),
        SAPPHIRE("Sapphire", "sapphires"),
        EMERALD("Emerald", "emeralds"),
        RUBY("Ruby", "rubies"),
        DIAMOND("Diamond", "diamonds"),
        DRAGONSTONE("Dragonstone", "dragonstones");
        final String label, key;

        Gem(String label, String key) {
            this.label = label;
            this.key = key;
        }

        static Gem mined(String message) {
            message = message.replaceFirst("(?i)(?: from the crab shell)?[.!]?$", "");
            for (Gem gem : values())
                if (message.equalsIgnoreCase("You mine an uncut " + gem.label)) return gem;
            return null;
        }
    }

    int rounds, top, singles, unclassified;
    final int[] gems = new int[Gem.values().length];

    int total() {
        return unclassified + Arrays.stream(gems).sum();
    }

    static History legacy(Function<String, String> lookup) {
        History h = new History();
        h.rounds = count(lookup.apply("crabCount"));
        h.top = count(lookup.apply("top3Count"));
        for (Gem gem : Gem.values()) h.gems[gem.ordinal()] = count(lookup.apply(gem.key));
        h.unclassified = Math.max(0, count(lookup.apply("gemsMined")) - h.total());
        return h;
    }

    private static int count(String raw) {
        if (raw == null) return 0;
        try {
            return Math.max(0, Integer.parseInt(raw));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    String encode() {
        return rounds
                + ","
                + top
                + ","
                + singles
                + ","
                + unclassified
                + ","
                + Arrays.stream(gems).mapToObj(Integer::toString).collect(Collectors.joining(","));
    }

    static History decode(String saved) {
        History h = new History();
        String[] fields = saved.split(",", -1);
        if (fields.length != 4 + h.gems.length)
            throw new IllegalArgumentException("Invalid crab history");
        h.rounds = Integer.parseInt(fields[0]);
        h.top = Integer.parseInt(fields[1]);
        h.singles = Integer.parseInt(fields[2]);
        h.unclassified = Integer.parseInt(fields[3]);
        for (int i = 0; i < h.gems.length; i++) h.gems[i] = Integer.parseInt(fields[i + 4]);
        return h;
    }
}
