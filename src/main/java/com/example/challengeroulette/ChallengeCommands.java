package com.example.challengeroulette;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ChallengeCommands {
    private static int msg(CommandSourceStack src, String text) {
        src.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("challenge")
            .then(Commands.literal("start").executes(c -> {
                ChallengeEngine.start();
                return msg(c.getSource(), "Sayac basladi.");
            }))
            .then(Commands.literal("stop").executes(c -> {
                ChallengeEngine.running = false;
                return msg(c.getSource(), "Durduruldu.");
            }))
            .then(Commands.literal("spin").executes(c -> {
                ChallengeEngine.running = true;
                boolean ok = ChallengeEngine.startSpin(c.getSource().getServer());
                return msg(c.getSource(), ok ? "Serit dondu." : "Donemedi.");
            }))
            .then(Commands.literal("skip").executes(c -> {
                ChallengeEngine.tickCounter = ChallengeEngine.intervalTicks;
                return msg(c.getSource(), "Sure atlandi.");
            }))
            .then(Commands.literal("reset").executes(c -> {
                Rules.cleanup(c.getSource().getServer());
                ChallengeEngine.resetState();
                ChallengeEngine.save(c.getSource().getServer());
                return msg(c.getSource(), "Sifirlandi.");
            }))
            .then(Commands.literal("status").executes(c -> {
                int left = Math.max(0, (ChallengeEngine.intervalTicks - ChallengeEngine.tickCounter) / 20);
                String t = (left / 60) + ":" + String.format("%02d", left % 60);
                return msg(c.getSource(), "Calisiyor: " + ChallengeEngine.running
                    + " | Aktif: " + ChallengeEngine.active.size()
                    + " | Kalan: " + ChallengeEngine.remaining.size()
                    + " | Sonraki: " + t);
            }))
            .then(Commands.literal("force").then(Commands.argument("id", IntegerArgumentType.integer(1, Challenges.COUNT))
                .executes(c -> {
                    ChallengeEngine.activate(c.getSource().getServer(), IntegerArgumentType.getInteger(c, "id"));
                    return 1;
                })))
            .then(Commands.literal("interval").then(Commands.argument("dakika", IntegerArgumentType.integer(1, 600))
                .executes(c -> {
                    int m = IntegerArgumentType.getInteger(c, "dakika");
                    ChallengeEngine.intervalTicks = m * 60 * 20;
                    return msg(c.getSource(), "Aralik: " + m + " dk");
                })))
            .then(Commands.literal("cevap").then(Commands.argument("n", IntegerArgumentType.integer(1, 3))
                .executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayer();
                    if (sp != null) Rules.mathChoose(sp, IntegerArgumentType.getInteger(c, "n"));
                    return 1;
                })))
            .then(Commands.literal("boy").then(Commands.argument("olcek", DoubleArgumentType.doubleArg(0.1, 10))
                .executes(c -> {
                    double v = DoubleArgumentType.getDouble(c, "olcek");
                    ChallengeEngine.heightScale = v;
                    ChallengeEngine.run(c.getSource().getServer(), "attribute @a minecraft:scale base set " + v);
                    ChallengeEngine.save(c.getSource().getServer());
                    return msg(c.getSource(), "Boy ölçeği: " + v);
                })))
        );
    }

    private ChallengeCommands() {}
}
