package com.gemstonecrableaderboard;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import net.runelite.api.*;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.config.ConfigManager;

import org.junit.*;
import org.mockito.*;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.*;

public class HistoryTest {
    @Mock Client client;
    @Mock ConfigManager manager;
    @Mock LeaderboardConfig config;
    @Mock Player player;
    @InjectMocks GemstoneCrabLeaderboardPlugin plugin = new GemstoneCrabLeaderboardPlugin();
    private AutoCloseable mocks;
    private static final String THREE =
            "The top three crab crushers were <col=ff0000>Ada</col>, Ice\u00a0Man, & Fred!";
    private static final String BURROW =
            "The gemstone crab burrows away, leaving a piece of its shell behind.";

    @Before
    public void init() {
        mocks = MockitoAnnotations.openMocks(this);
        when(client.getLocalPlayer()).thenReturn(player);
        when(player.getWorldLocation()).thenReturn(new WorldPoint(1353, 3112, 0));
        when(player.getName()).thenReturn("Ice Man");
        when(client.getAccountHash()).thenReturn(42L);
        when(manager.getRSProfileKey()).thenReturn("rsprofile.test");
        when(manager.getConfiguration("rsprofile", "rsprofile.test", "accountHash"))
                .thenReturn("42");
        when(manager.getConfiguration("rsprofile", "rsprofile.test", "type"))
                .thenReturn("STANDARD");
    }

    @After
    public void done() throws Exception {
        mocks.close();
    }

    private void chat(String msg) {
        plugin.onChatMessage(new ChatMessage(null, ChatMessageType.GAMEMESSAGE, "", msg, "", 0));
    }

    @Test
    public void viewingAndPublishingAreOffByDefault() {
        LeaderboardConfig defaults = new LeaderboardConfig() {};
        assertFalse(defaults.board());
        assertFalse(defaults.share());
        assertEquals("", defaults.publish());
    }

    @Test
    public void nameAloneOrMismatchedNameNeverPublishes() {
        chat("Round");
        plugin.state.engage();
        when(config.publish()).thenReturn("Ice Man");
        plugin.trackGains(player);
        when(client.getSkillExperience(Skill.ATTACK)).thenReturn(35);
        plugin.trackGains(player);
        assertNull(plugin.report);
        when(config.share()).thenReturn(true);
        when(config.publish()).thenReturn("Other Name");
        when(client.getSkillExperience(Skill.ATTACK)).thenReturn(70);
        plugin.trackGains(player);
        assertNull(plugin.report);
    }

    @Test
    public void removalRequiresSameProfileAndTimelyConfirmation() {
        plugin.board = mock(BoardClient.class);
        when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
        var begin = new net.runelite.api.events.CommandExecuted("gcldelete", new String[0]);
        var confirm = new net.runelite.api.events.CommandExecuted("gclconfirm", new String[0]);
        plugin.onCommandExecuted(confirm);
        plugin.onCommandExecuted(begin);
        plugin.state.tick += 51;
        plugin.onCommandExecuted(confirm);
        plugin.onCommandExecuted(begin);
        when(manager.getRSProfileKey()).thenReturn("rsprofile.other");
        plugin.onCommandExecuted(confirm);
        verifyNoInteractions(plugin.board);
        plugin.onCommandExecuted(begin);
        plugin.onCommandExecuted(confirm);
        verify(plugin.board).remove(eq("rsprofile.other"), any());
    }

    @Test
    public void missingGemTypesPreserveAggregate() {
        Map<String, String> old = Map.of("gemsMined", "558", "opals", "556");
        History h = History.decode(History.legacy(old::get).encode());
        assertEquals(2, h.unclassified);
        assertEquals(558, h.total());
    }

    @Test
    public void optInOnlyPublishesNewCombatGains() {
        chat("Round");
        when(config.publish()).thenReturn("");
        plugin.state.engage();
        plugin.trackGains(player);
        when(client.getSkillExperience(Skill.RANGED)).thenReturn(100);

        plugin.trackGains(player);
        assertNull(plugin.report);
        when(config.publish()).thenReturn("ice_man");
        when(config.share()).thenReturn(true);
        when(client.getWorld()).thenReturn(301);
        when(client.getSkillExperience(Skill.RANGED)).thenReturn(130);
        when(client.getSkillExperience(Skill.MAGIC)).thenReturn(20);
        when(client.getSkillExperience(Skill.HITPOINTS)).thenReturn(15);
        when(client.getSkillExperience(Skill.MINING)).thenReturn(500);

        plugin.trackGains(player);
        assertEquals(14, plugin.report.damage);
        assertEquals(43, plugin.state.damage);
        assertEquals(65, plugin.report.xp);
        assertEquals(30, plugin.report.ranged);
        assertEquals(20, plugin.report.magic);
        plugin.state.tick += 4;
        when(client.getSkillExperience(Skill.RANGED)).thenReturn(160);
        plugin.trackGains(player);
        assertEquals(65, plugin.report.xp);
        when(config.publish()).thenReturn("");
        plugin.trackGains(player);
        assertNull(plugin.report);
    }

    @Test
    public void sharedStyleRoundsOnceAndHpDoesNotDealDamage() {
        chat("Round");
        plugin.state.engage();
        plugin.trackGains(player);
        when(client.getSkillExperience(Skill.ATTACK)).thenReturn(2);
        when(client.getSkillExperience(Skill.STRENGTH)).thenReturn(2);
        when(client.getSkillExperience(Skill.DEFENCE)).thenReturn(2);
        plugin.trackGains(player);
        assertEquals(2, plugin.state.damage);
        when(client.getSkillExperience(Skill.HITPOINTS)).thenReturn(20);
        plugin.trackGains(player);
        assertEquals(2, plugin.state.damage);
        assertEquals(26, plugin.state.xp);
        assertEquals(2, plugin.state.attack);
        assertEquals(2, plugin.state.strength);
        assertEquals(2, plugin.state.defence);
    }

    @Test
    public void formats() {
        for (History.Gem g : History.Gem.values()) {
            String line = "You mine an uncut " + g.label.toLowerCase(Locale.ROOT);
            assertEquals(g, History.Gem.mined(line + "."));
            assertEquals(g, History.Gem.mined(line + " from the crab shell."));
        }
        assertNull(History.Gem.mined("You mine an uncut ruby from another rock."));
    }

    @Test
    public void savedHistoryWinsOverImport() {
        History h = new History();
        h.top = 11;
        h.gems[0] = 25;
        when(manager.getConfiguration("gemstonecrableaderboard", "rsprofile.test", "historyV1"))
                .thenReturn(h.encode());
        chat(THREE);
        assertEquals(12, plugin.history.top);
        assertEquals(25, plugin.history.total());
    }

    @Test
    public void unrelatedCharacterCannotInherit() {
        when(client.getAccountHash()).thenReturn(99L);
        chat(THREE);
        assertNull(plugin.history);
        verify(manager, never())
                .setConfiguration(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    public void repeatedResultsAndBurrowCountOnce() {
        chat("You mine an uncut ruby.");
        plugin.state.engage();
        chat(THREE);
        chat(BURROW);
        chat(BURROW);
        chat(THREE);
        for (int i = 0; i < 4; i++) chat("You mine an uncut ruby from the crab shell.");
        assertEquals(1, plugin.history.top);
        assertEquals(1, plugin.history.rounds);
        assertEquals(3, plugin.history.total());
        assertEquals(3, plugin.history.gems[History.Gem.RUBY.ordinal()]);
        assertEquals(1, plugin.results.sessionTop);
        assertEquals(List.of("Ada", "Ice Man", "Fred"), plugin.results.leaders);
    }

    @Test
    public void singleWinnerCountsAndExactNamesOnly() {
        chat("The top crab crusher was Ice Man!");
        assertEquals(1, plugin.history.singles);
        assertEquals(1, plugin.history.top);
        plugin.state.tick += 1000;
        chat("The top three crab crushers were Nice Man, Ann & Ada!");
        assertEquals(1, plugin.history.top);
        assertEquals(3, plugin.results.leaders.size());
    }

    @Test
    public void malformedBoardIgnored() {
        chat("The top three crab crushers were Ice Man, Ada!");
        chat("The top three crab crushers were Ice Man, Ada, & ADA!");
        assertTrue(plugin.results.leaders.isEmpty());
    }

    @Test
    public void leaderboardExpiresButHistoryRemains() {
        chat(THREE);
        when(config.leaders()).thenReturn(true);
        RecordsPanel panel = new RecordsPanel(plugin, config);
        Graphics2D g = new BufferedImage(360, 500, BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            assertTrue(panel.render(g).height > 0);
            plugin.state.tick += 100;
            assertNull(panel.render(g));
            when(config.history()).thenReturn(true);
            when(config.breakdown()).thenReturn(true);
            assertTrue(panel.render(g).height > 0);
        } finally {
            g.dispose();
        }
    }
}
