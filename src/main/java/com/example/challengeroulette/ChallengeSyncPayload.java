package com.example.challengeroulette;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record ChallengeSyncPayload(
    boolean running,
    int intervalTicks,
    int tickCounter,
    int spinTick,
    int spinWinner,
    long spinSeed,
    int[] spinPool,
    int cardTick,
    int cardId,
    List<Integer> active,
    Map<Integer, Integer> timedLeft
) implements CustomPacketPayload {

    public static final Type<ChallengeSyncPayload> TYPE =
        new Type<>(Identifier.fromNamespaceAndPath(ChallengeMod.MOD_ID, "sync"));

    public static final StreamCodec<FriendlyByteBuf, ChallengeSyncPayload> CODEC =
        StreamCodec.of(ChallengeSyncPayload::write, ChallengeSyncPayload::read);

    private static void write(FriendlyByteBuf buf, ChallengeSyncPayload p) {
        buf.writeBoolean(p.running);
        buf.writeVarInt(p.intervalTicks);
        buf.writeVarInt(p.tickCounter);
        buf.writeVarInt(p.spinTick);
        buf.writeVarInt(p.spinWinner);
        buf.writeLong(p.spinSeed);
        buf.writeVarIntArray(p.spinPool);
        buf.writeVarInt(p.cardTick);
        buf.writeVarInt(p.cardId);

        buf.writeVarInt(p.active.size());
        for (int id : p.active) {
            buf.writeVarInt(id);
        }

        buf.writeVarInt(p.timedLeft.size());
        for (Map.Entry<Integer, Integer> e : p.timedLeft.entrySet()) {
            buf.writeVarInt(e.getKey());
            buf.writeVarInt(e.getValue());
        }
    }

    private static ChallengeSyncPayload read(FriendlyByteBuf buf) {
        boolean running = buf.readBoolean();
        int intervalTicks = buf.readVarInt();
        int tickCounter = buf.readVarInt();
        int spinTick = buf.readVarInt();
        int spinWinner = buf.readVarInt();
        long spinSeed = buf.readLong();
        int[] spinPool = buf.readVarIntArray();
        int cardTick = buf.readVarInt();
        int cardId = buf.readVarInt();

        int activeSize = buf.readVarInt();
        List<Integer> active = new ArrayList<>(activeSize);
        for (int i = 0; i < activeSize; i++) {
            active.add(buf.readVarInt());
        }

        int timedSize = buf.readVarInt();
        Map<Integer, Integer> timedLeft = new HashMap<>(timedSize);
        for (int i = 0; i < timedSize; i++) {
            timedLeft.put(buf.readVarInt(), buf.readVarInt());
        }

        return new ChallengeSyncPayload(
            running, intervalTicks, tickCounter,
            spinTick, spinWinner, spinSeed, spinPool,
            cardTick, cardId, active, timedLeft
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}