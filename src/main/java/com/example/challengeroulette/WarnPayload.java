package com.example.challengeroulette;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Yasaklı bir şey yapmaya çalışınca ekranda kırmızı titreyen uyarı göstermek için. */
public record WarnPayload(String data) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<WarnPayload> TYPE =
        new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ChallengeMod.MOD_ID, "warn"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WarnPayload> CODEC =
        StreamCodec.composite(ByteBufCodecs.STRING_UTF8, WarnPayload::data, WarnPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
