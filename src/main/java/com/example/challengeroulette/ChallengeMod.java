package com.example.challengeroulette;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public class ChallengeMod implements ModInitializer {
    public static final String MOD_ID = "challengeroulette";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(SyncPayload.TYPE, SyncPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(WarnPayload.TYPE, WarnPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(MathQuestionPayload.TYPE, MathQuestionPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(MathAnswerPayload.TYPE, MathAnswerPayload.CODEC);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(
            MathAnswerPayload.TYPE, (payload, context) ->
                context.server().execute(() -> Rules.mathChoose(context.player(), payload.choice())));
        Rules.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> ChallengeCommands.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(ChallengeEngine::tick);
        ServerLifecycleEvents.SERVER_STARTED.register(ChallengeEngine::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(ChallengeEngine::save);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ChallengeEngine.serverHere = false);
    }
}
