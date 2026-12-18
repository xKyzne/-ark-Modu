package com.example.challengeroulette.client;

import com.example.challengeroulette.ChallengeEngine;
import com.example.challengeroulette.ChallengeMod;
import com.example.challengeroulette.ChallengeSyncPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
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

        // Sunucudan (Host) gelen durum paketini al ve istemciye uygula
        ClientPlayNetworking.registerGlobalReceiver(ChallengeSyncPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> {
                // Entegre sunucu (Host) zaten kendi tick'ini ilerletiyor; uzak istemcide animasyonları senkronize et
                boolean isRemoteClient = context.client().getSingleplayerServer() == null;
                ChallengeEngine.running = payload.running();
                ChallengeEngine.intervalTicks = payload.intervalTicks();
                ChallengeEngine.tickCounter = payload.tickCounter();

                if (isRemoteClient) {
                    if (payload.spinTick() < 0) {
                        ChallengeEngine.spinTick = -1;
                    } else if (ChallengeEngine.spinTick < 0 || payload.spinSeed() != ChallengeEngine.spinSeed
                        || Math.abs(ChallengeEngine.spinTick - payload.spinTick()) > 15) {
                        ChallengeEngine.spinTick = payload.spinTick();
                    }
                    ChallengeEngine.spinWinner = payload.spinWinner();
                    ChallengeEngine.spinSeed = payload.spinSeed();
                    ChallengeEngine.spinPool = payload.spinPool();

                    if (payload.cardTick() < 0) {
                        ChallengeEngine.cardTick = -1;
                    } else if (ChallengeEngine.cardTick < 0 || payload.cardId() != ChallengeEngine.cardId
                        || Math.abs(ChallengeEngine.cardTick - payload.cardTick()) > 15) {
                        ChallengeEngine.cardTick = payload.cardTick();
                    }
                    ChallengeEngine.cardId = payload.cardId();
                }

                ChallengeEngine.active.clear();
                ChallengeEngine.active.addAll(payload.active());

                ChallengeEngine.timedLeft.clear();
                ChallengeEngine.timedLeft.putAll(payload.timedLeft());
            });
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (swapped) swapKeys(client);
            if (client.getSingleplayerServer() == null) {
                ChallengeEngine.resetState();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Uzak multiplayer istemcisinde animasyon ve sürelerin akıcı ilerlemesi
            if (client.level != null && client.getSingleplayerServer() == null) {
                if (ChallengeEngine.spinTick >= 0) {
                    ChallengeEngine.spinTick++;
                    if (ChallengeEngine.spinTick >= ChallengeEngine.SPIN_TOTAL) {
                        ChallengeEngine.spinTick = -1;
                    }
                }
                if (ChallengeEngine.cardTick >= 0) {
                    ChallengeEngine.cardTick++;
                    if (ChallengeEngine.cardTick >= ChallengeEngine.CARD_TOTAL) {
                        ChallengeEngine.cardTick = -1;
                    }
                }
                if (ChallengeEngine.running && ChallengeEngine.spinTick < 0) {
                    ChallengeEngine.tickCounter++;
                }
                for (var e : ChallengeEngine.timedLeft.entrySet()) {
                    int left = e.getValue() - 1;
                    if (left > 0) e.setValue(left);
                }
            }

            // 12 - Kabak: envanter kapalı (sadece hotbar)
            if (ChallengeEngine.isActive(12)
                && (client.screen instanceof InventoryScreen || client.screen instanceof CreativeModeInventoryScreen)) {
                client.setScreen(null);
            }

            // 20 - YasoSoda: tuş atamaları ters (W<->S, A<->D)
            if (ChallengeEngine.isActive(20) != swapped) swapKeys(client);
        });

        // Oyundan çıkarken atamalar eski haline dönsün
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (swapped) swapKeys(client);
        });
    }

    private static void swapKeys(Minecraft client) {
        if (swapFailed || client == null || client.options == null) return;
        try {
            KeyMapping up = client.options.keyUp;
            KeyMapping down = client.options.keyDown;
            KeyMapping left = client.options.keyLeft;
            KeyMapping right = client.options.keyRight;

            InputConstants.Key kUp = getBoundKey(up);
            InputConstants.Key kDown = getBoundKey(down);
            InputConstants.Key kLeft = getBoundKey(left);
            InputConstants.Key kRight = getBoundKey(right);

            up.setKey(kDown);
            down.setKey(kUp);
            left.setKey(kRight);
            right.setKey(kLeft);

            KeyMapping.resetMapping();
            KeyMapping.releaseAll();
            swapped = !swapped;
            swapError = null;
        } catch (Throwable t) {
            swapFailed = true;
            swapError = t.getClass().getSimpleName() + ": " + t.getMessage();
            System.err.println("[ChallengeRoulette] Tus degistirme basarisiz: " + t);
        }
    }

    private static InputConstants.Key getBoundKey(KeyMapping mapping) throws Exception {
        // 1. Önce doğrudan InputConstants.Key döndüren parametresiz metodu ara (saveStringKey hariç)
        for (Method m : KeyMapping.class.getDeclaredMethods()) {
            if (m.getParameterCount() == 0 && m.getReturnType() == InputConstants.Key.class) {
                m.setAccessible(true);
                return (InputConstants.Key) m.invoke(mapping);
            }
        }
        // 2. Bulunamazsa KeyMapping içindeki InputConstants.Key alanını (key) doğrudan oku
        for (Field f : KeyMapping.class.getDeclaredFields()) {
            if (f.getType() == InputConstants.Key.class) {
                f.setAccessible(true);
                return (InputConstants.Key) f.get(mapping);
            }
        }
        throw new NoSuchFieldException("KeyMapping icinde InputConstants.Key bulunamadi");
    }
}