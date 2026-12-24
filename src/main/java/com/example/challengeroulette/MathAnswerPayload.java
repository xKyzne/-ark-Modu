package com.example.challengeroulette;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record MathAnswerPayload(int choice) implements CustomPacketPayload {
    public static final Type<MathAnswerPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(ChallengeMod.MOD_ID, "math_answer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MathAnswerPayload> CODEC =
        StreamCodec.composite(ByteBufCodecs.INT, MathAnswerPayload::choice, MathAnswerPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
