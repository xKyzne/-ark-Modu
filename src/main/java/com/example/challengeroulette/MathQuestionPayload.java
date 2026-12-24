package com.example.challengeroulette;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record MathQuestionPayload(String question, int option1, int option2, int option3) implements CustomPacketPayload {
    public static final Type<MathQuestionPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(ChallengeMod.MOD_ID, "math_question"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MathQuestionPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, MathQuestionPayload::question,
        ByteBufCodecs.INT, MathQuestionPayload::option1,
        ByteBufCodecs.INT, MathQuestionPayload::option2,
        ByteBufCodecs.INT, MathQuestionPayload::option3,
        MathQuestionPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
