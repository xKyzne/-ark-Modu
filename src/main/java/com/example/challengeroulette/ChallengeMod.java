package com.example.challengeroulette;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class ChallengeMod implements ModInitializer {
    public static final String MOD_ID = "challengeroulette";

    @Override
    public void onInitialize() {
        Rules.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> ChallengeCommands.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(ChallengeEngine::tick);
        ServerLifecycleEvents.SERVER_STARTED.register(ChallengeEngine::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(ChallengeEngine::save);
    }
}
