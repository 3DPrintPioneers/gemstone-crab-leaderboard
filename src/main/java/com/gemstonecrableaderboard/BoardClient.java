package com.gemstonecrableaderboard;

import com.google.gson.Gson;

import net.runelite.client.util.Filepath;

import okhttp3.*;

import java.io.IOException;
import java.nio.file.StandardOpenOption;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

import javax.inject.Inject;

class BoardClient {
    static final String SITE = "https://crab-compass.3dprintpioneers.workers.dev";

    static final class Row {
        String name, tag;
        long place, damage, xp, ranged, magic, attack, strength, defence;
    }

    static final class Page {
        Row[] rows;
    }

    static final class Report {
        String name, run, site;
        int world, damage, xp, ranged, magic, attack, strength, defence;
        long at, ends;
        transient String profile;
    }

    static String random() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    // Immutable once submitted. A new visit or UTC day starts its own cumulative stream.
    static Report add(
            Report last,
            String profile,
            String name,
            int world,
            String site,
            long now,
            int seconds,
            int damage,
            int xp,
            int ranged,
            int magic,
            int attack,
            int strength,
            int defence) {
        Report r = new Report();
        r.profile = profile;
        r.name = name;
        r.world = world;
        r.site = site;
        r.at = now;
        if (last != null
                && last.at / 86400000 == now / 86400000
                && last.profile.equals(profile)
                && last.world == world
                && last.site.equals(site)
                && last.name.equals(name)) {
            r.run = last.run;
            r.ends = last.ends;
            r.damage = last.damage;
            r.xp = last.xp;
            r.ranged = last.ranged;
            r.magic = last.magic;
            r.attack = last.attack;
            r.strength = last.strength;
            r.defence = last.defence;
        } else {
            r.run = random();
            r.ends = now + 600000;
        }
        if (seconds >= 0) r.ends = now + seconds * 1000L;
        r.damage += damage;
        r.xp += xp;
        r.ranged += ranged;
        r.magic += magic;
        r.attack += attack;
        r.strength += strength;
        r.defence += defence;
        return r;
    }

    private final ScheduledExecutorService executor;
    private final OkHttpClient http;
    private final Gson gson;
    private final Map<String, Report> queue = new LinkedHashMap<>();
    private boolean busy;
    private volatile String requested = "";
    volatile Page page;
    volatile String status = "Connecting", upload = "";

    interface Root {
        Filepath open() throws IOException;
    }

    private volatile Root root;
    private boolean closed;
    private String deleting;
    private Consumer<String> notifyDeleted;

    @Inject
    BoardClient(ScheduledExecutorService executor, OkHttpClient http, Gson gson) {
        this.executor = executor;
        this.gson = gson;
        this.http =
                http.newBuilder()
                        .followRedirects(false)
                        .followSslRedirects(false)
                        .callTimeout(7, TimeUnit.SECONDS)
                        .build();
    }

    synchronized void open(Root root) {
        this.root = root;
        closed = false;
    }

    synchronized void close() {
        closed = true;
        stopSharing();
        requested = "";
        page = null;
    }

    private String token(String profile, boolean create) throws IOException {
        Filepath dir = root.open();
        if (create) dir.createDirectories();
        Filepath file = dir.joinSegment(profile + ".key");
        if (!file.exists()) {
            if (!create) return null;
            file.write(
                    random() + random(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        }
        try (java.io.BufferedReader reader = file.openBufferedReader()) {
            String key = reader.readLine();
            if (key == null || !key.matches("[0-9a-f]{64}"))
                throw new IOException("Invalid local credential");
            return key;
        }
    }

    // Serialize deletion after any request that has already left the client.
    synchronized void remove(String profile, Consumer<String> done) {
        if (deleting != null || closed) {
            done.accept("Removal unavailable. Try again later.");
            return;
        }
        stopSharing();
        deleting = profile;
        notifyDeleted = done;
        if (!busy) {
            busy = true;
            executor.execute(this::sync);
        }
    }

    private String deleteScores(String profile) {
        try {
            String key = token(profile, false);
            if (key == null) return "No reporting key for this character on this device.";
            Request req =
                    new Request.Builder()
                            .url(SITE + "/api/report")
                            .delete()
                            .header("Authorization", "Bearer " + key)
                            .build();
            try (Response response = http.newCall(req).execute()) {
                if (response.code() == 204)
                    return "Deleted public scores for this character and reporting key.";
            }
        } catch (IOException | RuntimeException e) {
            /* Report failure without logging credentials. */
        }
        return "Could not confirm removal. Retry ::gcldelete.";
    }

    synchronized void stopSharing() {
        queue.clear();
        upload = "";
    }

    synchronized void refresh(Report r, String q) {
        if (closed) return;
        if (r != null && deleting == null) {
            queue.put(r.run, r);
            if (queue.size() > 150) queue.remove(queue.keySet().iterator().next());
        }
        if (!requested.equals(q)) {
            page = null;
            status = "Connecting";
            requested = q;
        }
        if (busy || (queue.isEmpty() && q.isEmpty())) return;
        busy = true;
        executor.execute(this::sync);
    }

    private void sync() {
        boolean failed = false;
        try {
            for (int i = 0; i < 5; i++) {
                Report r;
                synchronized (this) {
                    r = queue.values().stream().findFirst().orElse(null);
                }
                if (r == null) break;
                try {
                    Request req =
                            new Request.Builder()
                                    .url(SITE + "/api/report")
                                    .header("Authorization", "Bearer " + token(r.profile, true))
                                    .post(
                                            RequestBody.create(
                                                    MediaType.parse("application/json"),
                                                    gson.toJson(r)))
                                    .build();
                    synchronized (this) {
                        if (queue.get(r.run) != r) continue;
                    }
                    try (Response res = http.newCall(req).execute()) {
                        if (res.code() == 400) upload = "Rejected";
                        else if (!res.isSuccessful()) throw new IOException();
                        else upload = "Shared";
                    }
                    synchronized (this) {
                        queue.remove(r.run, r);
                    }
                } catch (IOException | RuntimeException e) {
                    upload = "Retrying";
                    failed = true;
                    break;
                }
            }
            String target;
            synchronized (this) {
                target = deleting;
            }
            if (target != null) {
                String result = deleteScores(target);
                Consumer<String> done;
                synchronized (this) {
                    page = null;
                    deleting = null;
                    done = notifyDeleted;
                    notifyDeleted = null;
                }
                done.accept(result);
            }
            String q = requested;
            if (q.isEmpty()) return;
            try (Response res =
                    http.newCall(new Request.Builder().url(SITE + "/api/ranks?" + q).build())
                            .execute()) {
                if (!res.isSuccessful() || res.body() == null) throw new IOException();
                okio.BufferedSource source = res.body().source();
                if (source.request(16385)) throw new IOException("Oversize leaderboard response");
                Page p = gson.fromJson(source.readUtf8(), Page.class);
                if (p == null || p.rows == null || p.rows.length > 10) throw new IOException();
                for (Row row : p.rows) {
                    if (row == null
                            || row.name == null
                            || !row.name.matches("[a-zA-Z0-9 -]{1,12}")
                            || row.place < 1
                            || row.place > 10
                            || row.damage < 0
                            || row.xp < 0
                            || row.strength < 0
                            || row.defence < 0
                            || row.attack < 0
                            || row.magic < 0
                            || row.ranged < 0) throw new IOException("Invalid leaderboard row");
                }
                synchronized (this) {
                    if (q.equals(requested)) {
                        page = p;
                        status = p.rows.length == 0 ? "No reports" : "Live";
                    }
                }
            } catch (IOException | RuntimeException e) {
                page = null;
                status = "Offline";
            }
        } finally {
            synchronized (this) {
                busy = false;
                if (deleting != null) {
                    busy = true;
                    executor.execute(this::sync);
                } else if (!failed && !queue.isEmpty()) refresh(null, requested);
            }
        }
    }
}
