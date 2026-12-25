package com.gemstonecrableaderboard;

import static org.junit.Assert.*;

import com.google.gson.Gson;

import okhttp3.*;

import org.junit.*;

import java.util.*;
import java.util.concurrent.*;

public class SharingTest {
    private ScheduledExecutorService executor;
    private BoardClient board;
    private final List<Request> requests = new CopyOnWriteArrayList<>();
    private final String profile = "rsprofile." + BoardClient.random();
    private final GemstoneCrabLeaderboardPlugin plugin = new GemstoneCrabLeaderboardPlugin();
    private String response = "{}";

    @Before
    public void setUp() {
        executor = Executors.newSingleThreadScheduledExecutor();
        // This application interceptor always supplies the response. No network traffic.
        OkHttpClient fake =
                new OkHttpClient.Builder()
                        .addInterceptor(
                                chain -> {
                                    Request req = chain.request();
                                    requests.add(req);
                                    boolean get = req.method().equals("GET");
                                    return new Response.Builder()
                                            .request(req)
                                            .protocol(Protocol.HTTP_1_1)
                                            .message("Test")
                                            .code(get ? 200 : 204)
                                            .body(
                                                    ResponseBody.create(
                                                            MediaType.parse("application/json"),
                                                            get ? response : ""))
                                            .build();
                                })
                        .build();
        board = new BoardClient(executor, fake, new Gson());
        board.open(plugin::dataRoot);
    }

    @After
    public void cleanup() throws Exception {
        board.close();
        executor.shutdownNow();
        plugin.dataRoot().joinSegment(profile + ".key").deleteIfExists();
    }

    private void drain() throws Exception {
        executor.submit(() -> {}).get(5, TimeUnit.SECONDS);
    }

    private BoardClient.Report sample() {
        return BoardClient.add(
                null, profile, "River Ash", 301, "north", 10000, 140, 20, 100, 10, 5, 0, 60, 0);
    }

    @Test
    public void viewOnlyIsAnonymousAndDoesNotCreateKey() throws Exception {
        response =
                new Gson()
                        .toJson(
                                Map.of(
                                        "rows",
                                        List.of(
                                                Map.of(
                                                        "name",
                                                        "River Ash",
                                                        "place",
                                                        1,
                                                        "strength",
                                                        60))));
        board.refresh(null, "period=day&sort=strength&limit=5");
        drain();
        assertEquals(60, board.page.rows[0].strength);
        assertEquals(1, requests.size());
        assertNull(requests.get(0).header("Authorization"));
        assertNull(requests.get(0).url().queryParameter("world"));
        assertFalse(plugin.dataRoot().joinSegment(profile + ".key").exists());
    }

    @Test
    public void writesAndDeletesUseTheSameCredential() throws Exception {
        board.refresh(sample(), "");
        drain();
        assertEquals("Shared", board.upload);
        Request sent = requests.get(0);
        assertEquals("POST", sent.method());
        assertEquals(BoardClient.SITE + "/api/report", sent.url().toString());
        okio.Buffer buf = new okio.Buffer();
        sent.body().writeTo(buf);
        String body = buf.readUtf8();
        assertFalse(body.contains(profile));
        assertFalse(body.contains("accountHash"));
        assertEquals(60, new Gson().fromJson(body, BoardClient.Report.class).strength);
        assertTrue(sent.header("Authorization").matches("Bearer [a-f0-9]{64}"));
        CompletableFuture<String> result = new CompletableFuture<>();
        board.remove(profile, result::complete);
        assertTrue(result.get(5, TimeUnit.SECONDS).startsWith("Deleted"));
        assertEquals("DELETE", requests.get(1).method());
        assertEquals(sent.header("Authorization"), requests.get(1).header("Authorization"));
    }

    @Test
    public void refuseMalformedOrOversizeResults() throws Exception {
        for (String bad :
                List.of(
                        "x".repeat(20000),
                        new Gson()
                                .toJson(
                                        Map.of(
                                                "rows",
                                                List.of(Map.of("name", "<bad>", "place", 1)))))) {
            response = bad;
            board.refresh(null, "period=year");
            drain();
            assertEquals("Offline", board.status);
            assertNull(board.page);
        }
    }

    @Test
    public void clearingConsentCancelsWaitingReports() throws Exception {
        CountDownLatch gate = new CountDownLatch(1);
        executor.submit(
                () -> {
                    gate.await();
                    return null;
                });
        board.refresh(sample(), "");
        board.stopSharing();
        gate.countDown();
        drain();
        assertTrue(requests.isEmpty());
    }
}
