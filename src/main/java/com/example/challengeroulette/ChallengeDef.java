package com.example.challengeroulette;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import java.util.function.Consumer;

public final class ChallengeDef {
    public final int id;
    public final String youtuber;
    public final String title;
    public final Identifier head;
    public final Consumer<ServerPlayer> secondly; // her saniye çalışır, null olabilir

    public ChallengeDef(int id, String youtuber, String title, Consumer<ServerPlayer> secondly) {
        this.id = id;
        this.youtuber = youtuber;
        this.title = title;
        this.secondly = secondly;
        this.head = Identifier.fromNamespaceAndPath(ChallengeMod.MOD_ID, "textures/heads/head_" + id + ".png");
    }
}
