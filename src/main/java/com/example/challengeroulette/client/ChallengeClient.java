package com.example.challengeroulette.client;

import com.example.challengeroulette.ChallengeEngine;
import com.example.challengeroulette.ChallengeMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;

public class ChallengeClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath(ChallengeMod.MOD_ID, "hud"), ChallengeHud::render);

        // 12 - Kabak: envanter kapalı (sadece hotbar)
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (ChallengeEngine.isActive(12)
                && (client.gui.screen() instanceof InventoryScreen || client.gui.screen() instanceof CreativeModeInventoryScreen)) {
                client.gui.setScreen(null);
            }
        });
    }
}
