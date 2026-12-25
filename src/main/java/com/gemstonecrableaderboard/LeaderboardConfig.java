package com.gemstonecrableaderboard;

import net.runelite.client.config.*;

@ConfigGroup("gemstonecrableaderboard")
public interface LeaderboardConfig extends Config {
    @Range(min = 0, max = 120)
    @ConfigItem(
            keyName = "lead",
            name = "Burrow warning (seconds)",
            description = "One warning per engaged round. Zero disables it.",
            position = 0)
    default int lead() {
        return 30;
    }

    @Range(min = 0, max = 60)
    @ConfigItem(
            keyName = "idle",
            name = "Idle warning (seconds)",
            description = "Warn once when you lose your target. Zero disables it.",
            position = 1)
    default int idle() {
        return 9;
    }

    @ConfigItem(
            keyName = "move",
            name = "Burrow notification",
            description = "Notify on the burrow chat message after participating.",
            position = 2)
    default boolean move() {
        return true;
    }

    @ConfigItem(
            keyName = "guide",
            name = "Highlight shell and tunnel",
            description = "Mark the shell when eligible and the nearby exit after a burrow.",
            position = 3)
    default boolean guide() {
        return true;
    }

    @ConfigItem(
            keyName = "details",
            name = "Training details",
            description = "Show round damage, DPS, attackers, session XP and gems.",
            position = 4)
    default boolean details() {
        return true;
    }

    @ConfigItem(
            keyName = "leaders",
            name = "Crab leaders",
            description = "Show the announced names for one minute after each burrow.",
            position = 5)
    default boolean leaders() {
        return true;
    }

    @ConfigItem(
            keyName = "history",
            name = "Character history",
            description = "Show saved rounds, top finishes and gems.",
            position = 6)
    default boolean history() {
        return true;
    }

    @ConfigItem(
            keyName = "breakdown",
            name = "Gem breakdown",
            description = "Show lifetime totals for each gem type.",
            position = 7)
    default boolean breakdown() {
        return true;
    }

    enum Period {
        LIVE,
        DAY,
        WEEK,
        MONTH,
        YEAR
    }

    enum Metric {
        DAMAGE,
        XP,
        RANGED,
        MAGIC,
        ATTACK,
        STRENGTH,
        DEFENCE
    }

    @ConfigItem(
            keyName = "board",
            name = "Show shared leaderboard",
            description = "Read public scores. Live queries include your world and crab site.",
            warning =
                    "This connects to an independent Cloudflare service. It receives your IP"
                        + " address and, for Live, your world and crab site. Viewing alone does not"
                        + " publish scores.",
            position = 8)
    default boolean board() {
        return false;
    }

    @ConfigItem(
            keyName = "period",
            name = "Leaderboard period",
            description = "Live crab or UTC calendar totals. Weeks start Monday.",
            position = 9)
    default Period period() {
        return Period.LIVE;
    }

    @ConfigItem(
            keyName = "sort",
            name = "Rank players by",
            description = "Sort by estimated damage, total XP or any tracked combat skill.",
            position = 10)
    default Metric sort() {
        return Metric.DAMAGE;
    }

    @Range(min = 1, max = 10)
    @ConfigItem(
            keyName = "rows",
            name = "Leaderboard rows",
            description = "Number of players to show.",
            position = 11)
    default int rows() {
        return 5;
    }

    @ConfigItem(
            keyName = "publish",
            name = "Character to share",
            description =
                    "Enter your exact in-game name, then enable Publish my scores. Clear to stop"
                        + " future uploads.",
            position = 12)
    default String publish() {
        return "";
    }

    @ConfigItem(
            keyName = "share",
            name = "Publish my scores",
            description =
                    "Only the matching standard character publishes. Disable to stop. Use"
                        + " ::gcldelete for removal.",
            position = 13,
            warning =
                    "Publish your character name, world, crab site, timestamps, estimated damage"
                        + " and combat XP to a public leaderboard? The independent server receives"
                        + " your IP. Live results can reveal where you are. Saved scores remain"
                        + " until deleted.")
    default boolean share() {
        return false;
    }
}
