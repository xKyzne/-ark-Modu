package com.example.challengeroulette.client;

import com.example.challengeroulette.ChallengeEngine;
import com.example.challengeroulette.ChallengeMod;
import com.example.challengeroulette.SyncPayload;
import com.example.challengeroulette.WarnPayload;
import com.example.challengeroulette.MathQuestionPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class ChallengeClient implements ClientModInitializer {
    private static boolean swapped = false, swapFailed = false;
    public static volatile String swapError = null;

    @Override
    public void onInitializeClient() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath(ChallengeMod.MOD_ID, "hud"), ChallengeHud::render);

        // Çok oyunculu: sunucudaki durumu al (kendi bilgisayarında sunucu çalışıyorsa gerek yok)
        ClientPlayNetworking.registerGlobalReceiver(SyncPayload.TYPE, (payload, context) -> {
            if (!ChallengeEngine.serverHere) ChallengeEngine.applySync(payload.data());
        });

        ClientPlayNetworking.registerGlobalReceiver(WarnPayload.TYPE, (payload, context) -> ChallengeHud.showWarn(payload.data()));
        ClientPlayNetworking.registerGlobalReceiver(MathQuestionPayload.TYPE, (payload, context) ->
            context.client().execute(() -> context.client().gui.setScreen(new MathQuestionScreen(
                payload.question(), payload.option1(), payload.option2(), payload.option3()))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // 12 - Kabak: envanter kapalı (sadece hotbar)
            if (ChallengeEngine.isActive(12)
                && (client.gui.screen() instanceof InventoryScreen || client.gui.screen() instanceof CreativeModeInventoryScreen)) {
                client.gui.setScreen(null);
                ChallengeHud.showWarn("Envanteri açamazsın!");
            }
            // 20 - YasoSoda: tuş atamaları ters (W<->S, A<->D)
            if (ChallengeEngine.isActive(20) != swapped) swapKeys(client);
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (swapped) swapKeys(client);
        });
    }

    private static void swapKeys(Minecraft client) {
        if (swapFailed) return;
        try {
            Object options = getOptions(client);
            String[][] pairs = {{"keyUp", "keyDown"}, {"keyLeft", "keyRight"}};
            for (String[] pr : pairs) {
                Object a = options.getClass().getField(pr[0]).get(options);
                Object b = options.getClass().getField(pr[1]).get(options);
                Object ka = currentKey(a);
                Object kb = currentKey(b);
                setKey(a, kb);
                setKey(b, ka);
            }
            Class.forName("net.minecraft.client.KeyMapping").getMethod("resetMapping").invoke(null);
            swapped = !swapped;
        } catch (Throwable t) {
            swapFailed = true;
            swapError = String.valueOf(t);
            System.err.println("[ChallengeRoulette] Tus degistirme basarisiz: " + t);
        }
    }

    // KeyMapping'te herkese açık getKey() yok: özel "key" alanını oku, olmazsa kayıt adından çöz
    private static Object currentKey(Object mapping) throws Exception {
        try {
            Field f = Class.forName("net.minecraft.client.KeyMapping").getDeclaredField("key");
            f.setAccessible(true);
            return f.get(mapping);
        } catch (NoSuchFieldException e) {
            String name = (String) mapping.getClass().getMethod("saveString").invoke(mapping);
            Class<?> ic = Class.forName("com.mojang.blaze3d.platform.InputConstants");
            return ic.getMethod("getKey", String.class).invoke(null, name);
        }
    }

    private static Object getOptions(Minecraft client) throws Exception {
        try {
            return Minecraft.class.getField("options").get(client);
        } catch (NoSuchFieldException e) {
            for (String n : new String[]{"options", "getOptions"}) {
                try {
                    return Minecraft.class.getMethod(n).invoke(client);
                } catch (NoSuchMethodException ignored) {}
            }
            throw e;
        }
    }

    private static void setKey(Object mapping, Object key) throws Exception {
        for (Method m : mapping.getClass().getMethods()) {
            if (m.getName().equals("setKey") && m.getParameterCount() == 1) {
                m.invoke(mapping, key);
                return;
            }
        }
        throw new NoSuchMethodException("setKey");
    }
}
