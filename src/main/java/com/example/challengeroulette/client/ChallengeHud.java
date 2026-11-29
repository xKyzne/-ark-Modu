package com.example.challengeroulette.client;

import com.example.challengeroulette.ChallengeDef;
import com.example.challengeroulette.ChallengeEngine;
import com.example.challengeroulette.Challenges;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class ChallengeHud {
    private static final int STRIP_LEN = 64, WIN_INDEX = 52;
    private static final int GOLD = 0xFFFFC107;
    private static final int EDGE = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int TEX = 32; // kafa resimlerinin boyutu (32x32)
    private static long cachedSeed = Long.MIN_VALUE;
    private static int[] strip = new int[0];

    private static float clamp(float t) { return Math.max(0f, Math.min(1f, t)); }
    private static float easeOut(float t) { t = clamp(t); return 1f - (1f - t) * (1f - t) * (1f - t); }
    private static float easeInOut(float t) {
        t = clamp(t);
        return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
    }

    public static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        float partial = dt.getGameTimeDeltaPartialTick(false);
        float u = Math.max(1f, Math.min(2f, sh / 270f));
        int st = ChallengeEngine.spinTick;
        if (st >= 0) spin(g, mc, partial, sw, sh, u, st);
        int ct = ChallengeEngine.cardTick;
        if (ct >= 0) card(g, mc, partial, sw, sh, u, ct);
    }

    private static void spin(GuiGraphicsExtractor g, Minecraft mc, float partial, int sw, int sh, float u, int st) {
        int[] pool = ChallengeEngine.spinPool;
        long seed = ChallengeEngine.spinSeed;
        int winner = ChallengeEngine.spinWinner;
        if (pool.length == 0) return;
        if (seed != cachedSeed) {
            Random r = new Random(seed);
            strip = new int[STRIP_LEN];
            for (int i = 0; i < STRIP_LEN; i++) strip[i] = pool[r.nextInt(pool.length)];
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
        for (int i = 0; i < strip.length; i++) {
            int x = Math.round(i * item - offset);
            if (x + item < 0 || x > sw) continue;
            ChallengeDef d = Challenges.get(strip[i]);
            if (d == null) continue;
            g.blit(RenderPipelines.GUI_TEXTURED, d.head, x + (item - icon) / 2, y1 + (barH - icon) / 2, 0f, 0f, icon, icon, TEX, TEX, TEX, TEX);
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
        List<String> lines = wrap(mc, d.title, cardW - 2 * p);
        int bodyH = lines.size() * 12 + 2 * p + 4;
        int cardH = headerH + 1 + bodyH + 3;
        int x1 = (sw - cardW) / 2;
        int targetY = Math.round(sh * 0.05f);
        float slide = (1f - in) + out;
        int y1 = Math.round(targetY - slide * (targetY + cardH + 12));
        int x2 = x1 + cardW, y2 = y1 + cardH;

        g.fill(x1 - 2, y1 - 2, x2 + 2, y2 + 2, EDGE);
        g.fill(x1, y1, x2, y2, 0xF0141420);
        g.fill(x1, y1, x2, y1 + headerH, 0xFF23233A);
        g.fill(x1, y1 + headerH, x2, y1 + headerH + 1, EDGE);

        int hx = x1 + p, hy = y1 + p;
        g.fill(hx - 2, hy - 2, hx + head + 2, hy + head + 2, 0xFFFFFFFF);
        g.blit(RenderPipelines.GUI_TEXTURED, d.head, hx, hy, 0f, 0f, head, head, TEX, TEX, TEX, TEX);
        int ty = y1 + (headerH - 20) / 2;
        g.text(mc.font, "Fikir sahibi", hx + head + p, ty, 0xFF9E9EB8, false);
        g.text(mc.font, d.youtuber, hx + head + p, ty + 11, 0xFFFFD54F, true);

        int ly = y1 + headerH + 1 + p + 2;
        for (String line : lines) {
            g.text(mc.font, line, (sw - mc.font.width(line)) / 2, ly, 0xFFFFFFFF, true);
            ly += 12;
        }

        float frac = 1f - clamp((t - 20f) / 100f);
        g.fill(x1, y2 - 3, x1 + Math.round(cardW * frac), y2, GOLD);
    }

    private ChallengeHud() {}
}
