package com.example.challengeroulette.client;

import com.example.challengeroulette.ChallengeDef;
import com.example.challengeroulette.ChallengeEngine;
import com.example.challengeroulette.Challenges;
import com.example.challengeroulette.Rules;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class ChallengeHud {
    private static final int STRIP_LEN = 64, WIN_INDEX = 52;
    private static final int GOLD = 0xFFFFC107;
    private static final int EDGE = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int TEX = 32; // kafa resimlerinin boyutu (32x32)

    private static long cachedSeed = Long.MIN_VALUE;
    private static int[] strip = new int[0];
    private static boolean warmed = false;

    // kart önbelleği (her karede yeniden hesaplanmasın)
    private static int cardCacheId = -1, cardCacheW = -1;
    private static List<String> cardLines = new ArrayList<>();

    // sağ üst bilgi önbelleği
    private static int infoOpen = -1, infoKey = -99;
    private static String infoA = "", infoB = "";
    private static int infoWa = 0, infoWb = 0;

    private static float clamp(float t) { return Math.max(0f, Math.min(1f, t)); }
    private static float easeOut(float t) { t = clamp(t); float v = 1f - t; return 1f - v * v * v; }
    private static float easeInOut(float t) {
        t = clamp(t);
        if (t < 0.5f) return 4f * t * t * t;
        float v = -2f * t + 2f;
        return 1f - v * v * v / 2f;
    }

    public static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!warmed) {
            // Kafa dokuları ilk çizimde yüklenir ve takılma yapar; bunu dünyaya girerken yapalım.
            for (ChallengeDef d : Challenges.ALL) {
                g.blit(RenderPipelines.GUI_TEXTURED, d.head, 0, 0, 0f, 0f, 1, 1, TEX, TEX, TEX, TEX);
            }
            warmed = true;
        }
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        float partial = dt.getGameTimeDeltaPartialTick(false);
        float u = Math.max(1f, Math.min(2f, sh / 270f));
        int st = ChallengeEngine.spinTick;
        if (st >= 0) spin(g, mc, partial, sw, sh, u, st);
        int ct = ChallengeEngine.cardTick;
        if (ct >= 0) card(g, mc, partial, sw, sh, u, ct);
        info(g, mc, sw);
        warn(g, mc, sw, sh);
    }

    // Kırmızı, titreyen uyarı (ekranın altında)
    private static String warnText = null;
    private static long warnStart = 0;

    public static void showWarn(String t) {
        warnText = t;
        warnStart = System.currentTimeMillis();
    }

    private static void warn(GuiGraphicsExtractor g, Minecraft mc, int sw, int sh) {
        if (warnText == null) return;
        long age = System.currentTimeMillis() - warnStart;
        if (age > 2200) {
            warnText = null;
            return;
        }
        int shake = (int) Math.round(Math.sin(age / 25.0) * 3.0 * (1.0 - age / 2200.0));
        String t = warnText;
        int w = mc.font.width(t);
        int x = (sw - w) / 2 + shake, y = sh - 66;
        g.fill(x - 4, y - 3, x + w + 4, y + 11, 0xAA000000);
        g.text(mc.font, t, x, y, 0xFFFF3B3B, true);
    }

    // Üst orta: kaç challenge açık, sıradakine ne kadar var + süreli challenge'ların geri sayımı
    private static void info(GuiGraphicsExtractor g, Minecraft mc, int sw) {
        int open = ChallengeEngine.active.size();
        String b;
        if (ChallengeEngine.spinTick >= 0) {
            b = "Çevriliyor...";
        } else if (!ChallengeEngine.running) {
            b = "Durdu";
        } else {
            int left = Math.max(0, (ChallengeEngine.intervalTicks - ChallengeEngine.tickCounter) / 20);
            b = "Sıradaki: " + (left / 60) + ":" + String.format("%02d", left % 60);
        }
        List<String> lines = new ArrayList<>();
        List<Integer> lineColors = new ArrayList<>();
        lines.add("Açık: " + open + "   |   " + b);
        lineColors.add(WHITE);
        for (Map.Entry<Integer, Integer> e : ChallengeEngine.timedLeft.entrySet()) {
            ChallengeDef d = Challenges.get(e.getKey());
            if (d == null) continue;
            int sec = Math.max(0, e.getValue() / 20);
            lines.add(d.youtuber + "  " + (sec / 60) + ":" + String.format("%02d", sec % 60));
            int color = switch (e.getKey()) {
                case 12 -> 0xFFFFA500; // Kabak: turuncu
                case 20 -> 0xFF90EE90; // YasoSoda: açık yeşil
                case 22 -> 0xFFB56BFF; // LucaFlaat: mor
                default -> 0xFFFFD54F;
            };
            lineColors.add(color);
        }
        int w = 0;
        for (String l : lines) w = Math.max(w, mc.font.width(l));
        int x1 = (sw - w) / 2 - 6, x2 = x1 + w + 12, y = 2;
        int bottom = y + 6 + lines.size() * 11;
        g.fill(x1, y, x2, bottom, 0x88000000);
        for (int i = 0; i < lines.size(); i++) {
            String l = lines.get(i);
            g.text(mc.font, l, (sw - mc.font.width(l)) / 2, y + 4 + i * 11, lineColors.get(i), true);
        }
        if (mc.player != null) {
            int counterY = mc.getWindow().getGuiScaledHeight() - 54;
            if (ChallengeEngine.isActive(21)) {
                float remainHearts = Rules.freakDamageRemaining(mc.player.getUUID()) / 2.0f;
                String counter = "♥  Eşya silinmesine: " + String.format(java.util.Locale.ROOT, "%.1f", remainHearts) + " kalp";
                g.text(mc.font, counter, (sw - mc.font.width(counter)) / 2, counterY, 0xFFFF5555, true);
            }
            if (ChallengeEngine.isActive(14)) {
                int hunger = Rules.dioHungerRemaining(mc.player.getUUID(), mc.player.getFoodData().getFoodLevel());
                String counter = "●  Can azalmasına: " + hunger + " açlık puanı";
                g.text(mc.font, counter, (sw - mc.font.width(counter)) / 2, counterY - (ChallengeEngine.isActive(21) ? 12 : 0), 0xFFFFB347, true);
            }
        }
        String err = ChallengeClient.swapError;
        if (err != null) {
            String t = "Tuş hatası: " + (err.length() > 70 ? err.substring(0, 70) : err);
            g.text(mc.font, t, (sw - mc.font.width(t)) / 2, bottom + 2, 0xFFFF5555, true);
        }
    }

    private static void spin(GuiGraphicsExtractor g, Minecraft mc, float partial, int sw, int sh, float u, int st) {
        int[] pool = ChallengeEngine.spinPool;
        long seed = ChallengeEngine.spinSeed;
        int winner = ChallengeEngine.spinWinner;
        if (pool.length == 0) return;
        if (seed != cachedSeed) {
            Random r = new Random(seed);
            strip = new int[STRIP_LEN];
            List<Integer> bag = new ArrayList<>();
            for (int i = 0; i < STRIP_LEN; i++) {
                if (bag.isEmpty()) {
                    for (int id : pool) bag.add(id);
                    java.util.Collections.shuffle(bag, r);
                }
                strip[i] = bag.remove(bag.size() - 1);
            }
            strip[WIN_INDEX] = winner;
            cachedSeed = seed;
        }
        int item = Math.round(44 * u), icon = Math.round(36 * u), barH = Math.round(52 * u);
        float t = st + partial;
        int baseY = Math.round(sh * 0.14f);
        float travel = baseY + barH + icon + 20;
        float in = easeOut(t / 12f);
        float out = easeInOut((t - (ChallengeEngine.SPIN_TOTAL - 20)) / 20f);
        int y1 = Math.round(baseY - (1f - in) * travel - out * travel);
        int y2 = y1 + barH;
        int cx = sw / 2, cy = y1 + barH / 2;

        g.fill(0, y1, sw, y2, 0xEE101018);
        g.fill(0, y1 - 2, sw, y1, EDGE);
        g.fill(0, y2, sw, y2 + 2, EDGE);

        float e = easeOut(t / ChallengeEngine.SPIN_ANIM);
        float offset = (WIN_INDEX * item + item / 2f - sw / 2f) * e;
        int first = Math.max(0, (int) Math.floor(offset / item));
        int last = Math.min(strip.length - 1, (int) Math.floor((offset + sw) / item));
        int hy = y1 + (barH - icon) / 2, hox = (item - icon) / 2;
        for (int i = first; i <= last; i++) {
            ChallengeDef d = Challenges.get(strip[i]);
            if (d == null) continue;
            int x = Math.round(i * item - offset);
            g.blit(RenderPipelines.GUI_TEXTURED, d.head, x + hox, hy, 0f, 0f, icon, icon, TEX, TEX, TEX, TEX);
        }

        float r = easeOut((t - ChallengeEngine.SPIN_ANIM) / 16f);
        if (r > 0f) {
            g.fill(0, y1, sw, y2, ((int) (150 * r)) << 24);
        }
        g.fill(cx - 1, y1 - 4, cx + 1, y2 + 4, WHITE);

        if (r > 0f) {
            ChallengeDef w = Challenges.get(winner);
            if (w != null) {
                int s = Math.round(icon * (1f + 0.7f * r));
                g.fill(cx - s / 2 - 3, cy - s / 2 - 3, cx + s / 2 + 3, cy + s / 2 + 3, WHITE);
                g.blit(RenderPipelines.GUI_TEXTURED, w.head, cx - s / 2, cy - s / 2, 0f, 0f, s, s, TEX, TEX, TEX, TEX);
                int nw = mc.font.width(w.youtuber);
                int ny = cy - s / 2 - 18;
                g.fill(cx - nw / 2 - 5, ny - 3, cx + nw / 2 + 5, ny + 11, 0xDD000000);
                g.text(mc.font, w.youtuber, cx - nw / 2, ny, 0xFFFFD54F, true);
            }
        }
    }

    private static List<String> wrap(Minecraft mc, String s, int maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : s.split(" ")) {
            String test = cur.length() == 0 ? word : cur + " " + word;
            if (mc.font.width(test) > maxW && cur.length() > 0) {
                out.add(cur.toString());
                cur = new StringBuilder(word);
            } else {
                cur = new StringBuilder(test);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    private static void card(GuiGraphicsExtractor g, Minecraft mc, float partial, int sw, int sh, float u, int ct) {
        ChallengeDef d = Challenges.get(ChallengeEngine.cardId);
        if (d == null) return;
        float uc = Math.min(u, 1.5f);
        float t = ct + partial;
        float in = easeOut(t / 20f);
        float out = easeInOut((t - 120f) / 20f);

        int cardW = Math.min(sw - 20, Math.round(240 * uc));
        int p = Math.round(7 * uc);
        int head = Math.round(24 * uc);
        int headerH = head + 2 * p;
        if (d.id != cardCacheId || cardW != cardCacheW) {
            cardLines = wrap(mc, d.title, cardW - 2 * p);
            cardCacheId = d.id;
            cardCacheW = cardW;
        }
        List<String> lines = cardLines;
        int bodyH = lines.size() * 12 + 2 * p + 4;
        int cardH = headerH + 1 + bodyH + 3;
        int x1 = (sw - cardW) / 2;
        int targetY = Math.round(sh * 0.05f) + 30;
        float slide = (1f - in) + out;
        int y1 = Math.round(targetY - slide * (targetY + cardH + 12));
        int x2 = x1 + cardW, y2 = y1 + cardH;

        g.fill(x1 - 2, y1 - 2, x2 + 2, y2 + 2, EDGE);
        g.fill(x1, y1, x2, y2, 0xF0141420);
        g.fill(x1, y1, x2, y1 + headerH, 0xFF23233A);
        g.fill(x1, y1 + headerH, x2, y1 + headerH + 1, EDGE);

        int hx = x1 + p, hy = y1 + p;
        g.fill(hx - 2, hy - 2, hx + head + 2, hy + head + 2, WHITE);
        g.blit(RenderPipelines.GUI_TEXTURED, d.head, hx, hy, 0f, 0f, head, head, TEX, TEX, TEX, TEX);
        int ty = y1 + (headerH - 20) / 2;
        g.text(mc.font, "Fikir sahibi", hx + head + p, ty, 0xFF9E9EB8, false);
        g.text(mc.font, d.youtuber, hx + head + p, ty + 11, 0xFFFFD54F, true);

        int ly = y1 + headerH + 1 + p + 2;
        for (String line : lines) {
            g.text(mc.font, line, (sw - mc.font.width(line)) / 2, ly, WHITE, true);
            ly += 12;
        }

        float frac = 1f - clamp((t - 20f) / 100f);
        g.fill(x1, y2 - 3, x1 + Math.round(cardW * frac), y2, GOLD);
    }

    private ChallengeHud() {}
}
