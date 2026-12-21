package com.example.challengeroulette;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Sunucu mantığı. Tek oyunculu için: istemci HUD'u bu statik alanları okur. */
public final class ChallengeEngine {
    public static final int SPIN_ANIM = 160;   // şerit kayma süresi (tick)
    public static final int SPIN_TOTAL = 220;  // kayma + kazanan büyütme + çıkış
    public static final int CARD_TOTAL = 140;  // kart: 1 sn giriş + 5 sn bekleme + 1 sn çıkış
    public static volatile int cardTick = -1;
    public static volatile int cardId = 0;

    public static volatile boolean running = false;
    public static volatile int intervalTicks = 15 * 60 * 20;
    public static volatile int tickCounter = 0;
    public static volatile double heightScale = 1.25;
    public static volatile boolean serverHere = false; // bu bilgisayarda sunucu çalışıyor mu (host)
    // Süreli challenge'lar: numara -> kalan tick (12: 5 dk, 20: 5 dk, 22: 10 dk)
    public static final Map<Integer, Integer> timedLeft = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer> DURATIONS = Map.of(12, 6000, 20, 6000, 22, 12000);
    public static final List<Integer> remaining = new CopyOnWriteArrayList<>();
    public static final List<Integer> active = new CopyOnWriteArrayList<>();

    public static volatile int spinTick = -1;
    public static volatile int spinWinner = 0;
    public static volatile long spinSeed = 0;
    public static volatile int[] spinPool = new int[0];

    private static final Random RNG = new Random();

    static class Data {
        boolean running;
        int interval;
        int counter;
        double heightScale;
        Map<Integer, Integer> timed;
        List<Integer> remaining;
        List<Integer> active;
    }

    public static void resetState() {
        running = false;
        intervalTicks = 15 * 60 * 20;
        tickCounter = 0;
        heightScale = 1.25;
        timedLeft.clear();
        spinTick = -1;
        cardTick = -1;
        Rules.reset();
        active.clear();
        remaining.clear();
        for (int i = 1; i <= Challenges.COUNT; i++) remaining.add(i);
    }

    public static void start() {
        if (remaining.isEmpty() && active.isEmpty()) resetState();
        running = true;
    }

    public static void tick(MinecraftServer server) {
        if (cardTick >= 0) {
            cardTick++;
            if (cardTick >= CARD_TOTAL) cardTick = -1;
        }
        Rules.tick(server);
        tickTimed(server);
        syncTick(server);
        if (!running) return;
        int gt = server.getTickCount();
        if (gt % 20 == 0) applyEffects(server);
        if (gt % 1200 == 0) save(server);
        if (spinTick >= 0) {
            spinTick++;
            if (spinTick >= SPIN_TOTAL) {
                int w = spinWinner;
                spinTick = -1;
                tickCounter = 0;
                activate(server, w);
            }
            return;
        }
        tickCounter++;
        if (tickCounter >= intervalTicks) startSpin(server);
    }

    public static boolean startSpin(MinecraftServer server) {
        if (spinTick >= 0) return false;
        if (remaining.isEmpty()) {
            running = false;
            broadcast(server, "Tum challenge'lar bitti.");
            return false;
        }
        int[] pool = remaining.stream().mapToInt(Integer::intValue).toArray();
        int winner = pool[RNG.nextInt(pool.length)];
        remaining.remove(Integer.valueOf(winner));
        spinPool = pool;
        spinSeed = RNG.nextLong();
        spinWinner = winner;
        spinTick = 0;
        tickCounter = 0;
        return true;
    }

    public static void activate(MinecraftServer server, int id) {
        ChallengeDef d = Challenges.get(id);
        if (d == null) return;
        remaining.remove(Integer.valueOf(id));
        if (!active.contains(id)) active.add(id);
        Integer dur = DURATIONS.get(id);
        if (dur != null) timedLeft.put(id, dur);
        cardId = id;
        cardTick = 0;
        save(server);
    }

    private static void applyEffects(MinecraftServer server) {
        for (int id : active) {
            ChallengeDef d = Challenges.get(id);
            if (d == null || d.secondly == null) continue;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) d.secondly.accept(p);
        }
    }

    private static void tickTimed(MinecraftServer server) {
        if (timedLeft.isEmpty()) return;
        for (Map.Entry<Integer, Integer> e : timedLeft.entrySet()) {
            int left = e.getValue() - 1;
            if (left <= 0) {
                int id = e.getKey();
                timedLeft.remove(id);
                active.remove(Integer.valueOf(id));
                ChallengeDef d = Challenges.get(id);
                if (d != null) broadcast(server, d.youtuber + " challenge'ının süresi doldu.");
            } else {
                e.setValue(left);
            }
        }
    }

    // ---- Çok oyunculu: durumu herkese gönder ----
    private static String join(int[] arr) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(arr[i]);
        }
        return sb.toString();
    }

    private static int[] parseInts(String s) {
        if (s.isEmpty()) return new int[0];
        String[] parts = s.split(",");
        int[] r = new int[parts.length];
        for (int i = 0; i < parts.length; i++) r[i] = Integer.parseInt(parts[i]);
        return r;
    }

    private static String serialize() {
        StringBuilder sb = new StringBuilder();
        sb.append(running ? 1 : 0).append('|').append(intervalTicks).append('|').append(tickCounter).append('|')
          .append(spinTick).append('|').append(spinWinner).append('|').append(spinSeed).append('|')
          .append(join(spinPool)).append('|').append(cardTick).append('|').append(cardId).append('|');
        boolean first = true;
        for (int id : active) {
            if (!first) sb.append(',');
            first = false;
            sb.append(id);
        }
        sb.append('|');
        first = true;
        for (Map.Entry<Integer, Integer> e : timedLeft.entrySet()) {
            if (!first) sb.append(',');
            first = false;
            sb.append(e.getKey()).append(':').append(e.getValue());
        }
        return sb.toString();
    }

    public static void applySync(String data) {
        try {
            String[] p = data.split("\\|", -1);
            running = p[0].equals("1");
            intervalTicks = Integer.parseInt(p[1]);
            tickCounter = Integer.parseInt(p[2]);
            spinTick = Integer.parseInt(p[3]);
            spinWinner = Integer.parseInt(p[4]);
            spinSeed = Long.parseLong(p[5]);
            spinPool = parseInts(p[6]);
            cardTick = Integer.parseInt(p[7]);
            cardId = Integer.parseInt(p[8]);
            int[] act = parseInts(p[9]);
            active.clear();
            for (int v : act) active.add(v);
            timedLeft.clear();
            if (!p[10].isEmpty()) {
                for (String e : p[10].split(",")) {
                    String[] kv = e.split(":");
                    timedLeft.put(Integer.parseInt(kv[0]), Integer.parseInt(kv[1]));
                }
            }
        } catch (Exception ignored) {}
    }

    private static void syncTick(MinecraftServer server) {
        int gt = server.getTickCount();
        boolean hot = spinTick >= 0 || cardTick >= 0;
        if (!hot && gt % 20 != 0) return;
        SyncPayload payload = new SyncPayload(serialize());
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (ServerPlayNetworking.canSend(sp, SyncPayload.TYPE)) ServerPlayNetworking.send(sp, payload);
        }
    }

    public static boolean isActive(int id) {
        return active.contains(id);
    }

    public static void run(MinecraftServer server, String cmd) {
        try {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), cmd);
        } catch (Exception ignored) {}
    }

    // Challenge mesajları chat'e değil ekranın altındaki aksiyon çubuğuna yazılır
    public static void broadcast(MinecraftServer server, String msg) {
        String clean = msg.replace("\\", "").replace("\"", "'");
        run(server, "title @a actionbar {\"text\":\"" + clean + "\"}");
    }

    private static Path file(MinecraftServer s) {
        return s.getWorldPath(LevelResource.ROOT).resolve("challengeroulette.json");
    }

    public static void save(MinecraftServer server) {
        try {
            Data d = new Data();
            d.running = running;
            d.interval = intervalTicks;
            d.counter = tickCounter;
            d.heightScale = heightScale;
            d.timed = new HashMap<>(timedLeft);
            d.remaining = new ArrayList<>(remaining);
            d.active = new ArrayList<>(active);
            if (spinTick >= 0 && !d.active.contains(spinWinner)) d.active.add(spinWinner);
            Files.writeString(file(server), new Gson().toJson(d));
        } catch (Exception ignored) {}
    }

    public static void load(MinecraftServer server) {
        resetState();
        serverHere = true;
        try {
            Path f = file(server);
            if (!Files.exists(f)) return;
            Data d = new Gson().fromJson(Files.readString(f), Data.class);
            if (d == null) return;
            running = d.running;
            if (d.interval > 0) intervalTicks = d.interval;
            tickCounter = d.counter;
            if (d.heightScale > 0) heightScale = d.heightScale;
            if (d.timed != null) { timedLeft.clear(); timedLeft.putAll(d.timed); }
            if (d.remaining != null) { remaining.clear(); remaining.addAll(d.remaining); }
            if (d.active != null) { active.clear(); active.addAll(d.active); }
        } catch (Exception ignored) {}
    }

    private ChallengeEngine() {}
}
