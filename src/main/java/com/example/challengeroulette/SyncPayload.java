package com.example.challengeroulette;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Sunucudaki challenge durumunu (sayaç, çark, kart, açık challenge'lar) oyunculara taşır. */
public record SyncPayload(String data) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SyncPayload> TYPE =
        new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ChallengeMod.MOD_ID, "sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC =
        StreamCodec.composite(ByteBufCodecs.STRING_UTF8, SyncPayload::data, SyncPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
