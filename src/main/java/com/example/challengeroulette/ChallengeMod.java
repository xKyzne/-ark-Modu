package com.example.challengeroulette;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public class ChallengeMod implements ModInitializer {
    public static final String MOD_ID = "challengeroulette";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(ChallengeSyncPayload.TYPE, ChallengeSyncPayload.CODEC);

        Rules.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> ChallengeCommands.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(ChallengeEngine::tick);
        ServerLifecycleEvents.SERVER_STARTED.register(ChallengeEngine::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(ChallengeEngine::save);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
            ChallengeEngine.syncToPlayer(handler.getPlayer()));
    }
}