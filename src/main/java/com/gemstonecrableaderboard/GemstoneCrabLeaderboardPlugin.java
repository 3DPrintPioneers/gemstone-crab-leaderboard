package com.gemstonecrableaderboard;

import com.google.inject.Provides;

import net.runelite.api.*;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.*;
import net.runelite.client.Notifier;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

import java.util.EnumMap;

import javax.inject.Inject;

@PluginDescriptor(
        internalName = "gemstone-crab-leaderboard",
        name = "Gemstone Crab Leaderboard",
        description = "Gemstone Crab training, XP and optional live rankings",
        tags = {"gemstone", "afk", "crab"})
public class GemstoneCrabLeaderboardPlugin extends Plugin {
    private static final int CRAB = 14779, SHELL = 14780, TUNNEL = 57631;
    private static final WorldPoint[] SITES = {
        new WorldPoint(1353, 3112, 0), new WorldPoint(1239, 3043, 0), new WorldPoint(1273, 3173, 0)
    };
    private static final Skill[] COMBAT = {
        Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.RANGED, Skill.MAGIC, Skill.HITPOINTS
    };
    @Inject private Client client;
    @Inject private LeaderboardConfig config;
    @Inject private OverlayManager overlays;
    @Inject private Dashboard dashboard;
    @Inject private Guide guide;
    @Inject private Notifier notifier;
    private final EnumMap<Skill, Integer> prior = new EnumMap<>(Skill.class);
    @Inject private ConfigManager manager;
    @Inject private RecordsPanel records;
    Results results = new Results();
    History history;
    private String profile;

    private void loadHistory() {
        String key = manager.getRSProfileKey();
        if (key == null) {
            history = null;
            profile = null;
            return;
        }

        String hash = manager.getConfiguration("rsprofile", key, "accountHash");
        if (hash == null
                || hash.equals("-1")
                || !hash.equals(Long.toString(client.getAccountHash()))) {
            history = null;
            profile = null;
            return;
        }
        if (key.equals(profile)) return;
        profile = key;
        String saved = manager.getConfiguration("gemstonecrableaderboard", key, "historyV1");
        try {
            history =
                    saved == null
                            ? History.legacy(k -> manager.getConfiguration("gemstonecrab", key, k))
                            : History.decode(saved);
        } catch (IllegalArgumentException badData) {
            history = null; // Leave a damaged record intact.
        }
    }

    private void saveHistory() {
        if (history != null && profile.equals(manager.getRSProfileKey()))
            manager.setConfiguration(
                    "gemstonecrableaderboard", profile, "historyV1", history.encode());
    }

    @Inject BoardClient board;
    @Inject private RankingPanel ranking;
    BoardClient.Report report;
    private BoardClient.Report submitted;
    private String query = "";
    private int sentAt = -1;
    boolean sharing;

    @Inject private net.runelite.client.callback.ClientThread clientThread;
    private String deleteProfile;
    private int deleteUntil;

    private void message(String text) {
        client.addChatMessage(
                ChatMessageType.GAMEMESSAGE, "", "Gemstone Crab Leaderboard — " + text, null);
    }

    @Subscribe
    public void onCommandExecuted(CommandExecuted e) {
        boolean start = "gcldelete".equalsIgnoreCase(e.getCommand());
        if (!start && !"gclconfirm".equalsIgnoreCase(e.getCommand())) return;
        if (client.getGameState() != GameState.LOGGED_IN) return;
        String key = manager.getRSProfileKey();
        if (key == null || config.share()) {
            deleteProfile = null;
            message("Log in and turn off Publish my scores before deleting.");
            return;
        }
        if (start) {
            deleteProfile = key;
            deleteUntil = state.tick + 50;
            message(
                    "Delete all public scores for this character on this device? Type ::gclconfirm"
                        + " within 30 seconds.");
        } else if (key.equals(deleteProfile) && state.tick <= deleteUntil) {
            deleteProfile = null;
            board.remove(
                    key,
                    result ->
                            clientThread.invokeLater(
                                    () -> {
                                        if (key.equals(manager.getRSProfileKey())) message(result);
                                    }));
        } else message("Start with ::gcldelete on this character.");
    }

    @Subscribe
    public void onConfigChanged(net.runelite.client.events.ConfigChanged e) {
        if (!"gemstonecrableaderboard".equals(e.getGroup())) return;
        if ("publish".equals(e.getKey()) || "share".equals(e.getKey())) {
            board.stopSharing();
            clientThread.invokeLater(
                    () -> {
                        deleteProfile = null;
                        sharing = false;
                        report = null;
                        submitted = null;
                        sentAt = -1;
                    });
        }
        if ("board".equals(e.getKey()) && !config.board()) board.refresh(null, "");
    }

    private void finishVisit() {
        if (board != null && (report != null || !query.isEmpty())) {
            boolean allowed =
                    config.share()
                            && report != null
                            && report.name.equalsIgnoreCase(
                                    config.publish().trim().replace('_', ' '));
            board.refresh(allowed && report != submitted ? report : null, "");
        }
        report = null;
        submitted = null;
        query = "";

        sharing = false;
        sentAt = -1;
    }

    private void updateBoard(
            Player me,
            int damage,
            int xp,
            int ranged,
            int magic,
            int attack,
            int strength,
            int defence) {
        String name = me.getName() == null ? "" : me.getName().replace('\u00a0', ' ').trim();
        String siteName = site == SITES[0] ? "east" : site == SITES[1] ? "south" : "north";
        int world = client.getWorld();

        String selected = java.util.Objects.toString(config.publish(), "");
        boolean publish =
                config.share()
                        && profile != null
                        && !name.isEmpty()
                        && name.equalsIgnoreCase(selected.replace('_', ' ').trim())
                        && "STANDARD"
                                .equals(manager.getConfiguration("rsprofile", profile, "type"));
        if (!publish && sharing) {
            if (board != null) board.stopSharing();
            report = null;
            submitted = null;
        }
        sharing = publish;
        if (publish && damage + xp > 0) {
            BoardClient.Report next =
                    BoardClient.add(
                            report,
                            profile,
                            name,
                            world,
                            siteName,
                            System.currentTimeMillis(),
                            state.end < 0 ? state.seconds() : 0,
                            damage,
                            xp,
                            ranged,
                            magic,
                            attack,
                            strength,
                            defence);
            if (report != null && !next.run.equals(report.run)) board.refresh(report, query);
            report = next;
        }
        String q = "";
        if (config.board()) {
            q =
                    ("period="
                                    + config.period()
                                    + "&sort="
                                    + config.sort()
                                    + "&limit="
                                    + config.rows())
                            .toLowerCase(java.util.Locale.ROOT);
            if (config.period() == LeaderboardConfig.Period.LIVE)
                q += "&world=" + world + "&site=" + siteName;
        }
        if (!q.equals(query)
                || sentAt < 0
                || state.tick - sentAt >= 25
                || state.tick == state.end + 1 && state.end >= 0) {
            if (report != null && state.end >= 0 && report.ends > System.currentTimeMillis()) {
                report =
                        BoardClient.add(
                                report, profile, name, world, siteName, report.at, 0, 0, 0, 0, 0, 0,
                                0, 0);
                report.ends = System.currentTimeMillis();
                report.at = Math.min((report.at / 86400000 + 1) * 86400000 - 1, report.ends);
            }
            if (!q.isEmpty() || !query.isEmpty() || sharing) {
                board.refresh(report == submitted ? null : report, q);
                submitted = report;
            }
            query = q;
            sentAt = state.tick;
        }
    }

    Training state = new Training();
    WorldPoint site;
    NPC shell;
    GameObject exit;

    @Provides
    LeaderboardConfig config(ConfigManager manager) {
        return manager.getConfig(LeaderboardConfig.class);
    }

    net.runelite.client.util.Filepath dataRoot() throws java.io.IOException {
        return getPluginDirectory();
    }

    @Override
    protected void startUp() {
        board.open(this::dataRoot);
        overlays.add(dashboard);
        overlays.add(guide);
        overlays.add(records);
        overlays.add(ranking);
    }

    @Override
    protected void shutDown() {
        board.close();
        report = null;
        query = "";
        overlays.remove(dashboard);
        overlays.remove(guide);
        overlays.remove(records);
        overlays.remove(ranking);
        clear();
    }

    private void clear() {
        finishVisit();
        deleteProfile = null;
        state = new Training();
        results = new Results();
        history = null;
        profile = null;
        prior.clear();
        site = null;
        shell = null;
        exit = null;
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event) {
        switch (event.getGameState()) {
            case LOGIN_SCREEN:
            case HOPPING:
            case CONNECTION_LOST:
            case LOGGING_IN:
                clear();
                break;
            case LOADING:
                shell = null;
                exit = null;
                break;
            default:
                break;
        }
    }

    private WorldPoint nearby() {
        Player me = client.getLocalPlayer();
        if (me != null && me.getWorldLocation() != null)
            for (WorldPoint point : SITES)
                if (point.distanceTo(me.getWorldLocation()) <= 22) return point;
        return null;
    }

    private void changeSite(WorldPoint next) {
        if (site == next) return;
        finishVisit();
        site = next;
        state.nextRound();
        shell = null;
        exit = null;
        prior.clear();
    }

    @Subscribe
    public void onGameTick(GameTick event) {
        if (client.getGameState() != GameState.LOGGED_IN) return;
        state.tick++;
        changeSite(nearby());
        if (site == null) return;
        loadHistory();
        Player me = client.getLocalPlayer();
        WorldView world = client.getTopLevelWorldView();
        NPC crab = null;
        shell = null;
        for (NPC npc : world.npcs()) {
            if (npc.getId() == CRAB) crab = npc;
            if (npc.getId() == SHELL) shell = npc;
        }
        if (state.end != -1 && state.tick - state.end > 5 && crab != null) {
            finishVisit();
            state.nextRound();
            exit = null;
        }
        if (state.end == -1 && crab != null) {
            state.observe(
                    crab.getHealthRatio(), crab.getHealthScale(), me.getInteracting() == crab);
            state.attackers = 0;
            for (Player p : world.players()) if (p.getInteracting() == crab) state.attackers++;
            if (state.warn(config.lead()))
                notifier.notify("Gemstone Crab burrows in about " + state.seconds() + " seconds.");
            if (state.idle(config.idle()))
                notifier.notify("You stopped targeting the Gemstone Crab.");
        } else if (state.end != -1
                && config.guide()
                && exit == null
                && (state.tick - state.end) % 5 == 1) {
            findExit(world);
        }
        trackGains(me);
    }

    void trackGains(Player me) {
        int combatXp = 0, hpXp = 0, ranged = 0, magic = 0, attack = 0, strength = 0, defence = 0;
        for (Skill skill : COMBAT) {
            int current = client.getSkillExperience(skill);
            Integer old = prior.put(skill, current);
            if (old != null
                    && old >= 0
                    && current > old
                    && state.lastAttack >= 0
                    && state.tick - state.lastAttack <= 3) {
                if (skill == Skill.HITPOINTS) hpXp = current - old;
                else combatXp += current - old;
                if (skill == Skill.RANGED) ranged = current - old;
                if (skill == Skill.MAGIC) magic = current - old;
                if (skill == Skill.ATTACK) attack = current - old;
                if (skill == Skill.STRENGTH) strength = current - old;
                if (skill == Skill.DEFENCE) defence = current - old;
            }
        }
        int damage = state.recordXp(combatXp, hpXp);
        state.attack += attack;
        state.strength += strength;
        state.defence += defence;
        updateBoard(me, damage, combatXp + hpXp, ranged, magic, attack, strength, defence);
    }

    private void findExit(WorldView world) {
        int best = 23;
        for (Tile[] row : world.getScene().getTiles()[0])
            for (Tile tile : row) {
                if (tile == null || tile.getWorldLocation().distanceTo(site) >= best) continue;
                for (GameObject obj : tile.getGameObjects()) {
                    if (obj != null && obj.getId() == TUNNEL) {
                        exit = obj;
                        best = tile.getWorldLocation().distanceTo(site);
                    }
                }
            }
    }

    @Subscribe
    public void onChatMessage(ChatMessage event) {
        if (event.getType() != ChatMessageType.GAMEMESSAGE
                && event.getType() != ChatMessageType.SPAM) return;
        changeSite(nearby());
        if (site == null || client.getLocalPlayer() == null) return;
        loadHistory();
        String msg = Text.removeTags(event.getMessage()).replace('\u00a0', ' ').trim();
        if (msg.startsWith("The gemstone crab burrows away")) {
            if (state.burrow()) {
                if (history != null) {
                    history.rounds++;
                    saveHistory();
                }
                if (config.move())
                    notifier.notify("Gemstone Crab moved. Check the shell or take the tunnel.");
            }
        } else if (msg.startsWith("You gained enough understanding of the crab")) {
            state.eligible = true;
        } else if (msg.startsWith("The top ")) {
            int before = results.sessionTop;
            if (results.accept(msg, client.getLocalPlayer().getName(), state.tick)
                    && results.sessionTop > before
                    && history != null) {
                history.top++;
                if (results.leaders.size() == 1) history.singles++;
                saveHistory();
            }
        } else if (msg.startsWith("You mine an uncut ")) {
            History.Gem gem = History.Gem.mined(msg);
            if (gem == null || state.end < 0 || state.mined >= 3) return;
            state.gem();
            if (history != null) {
                history.gems[gem.ordinal()]++;
                saveHistory();
            }
        }
    }
}
