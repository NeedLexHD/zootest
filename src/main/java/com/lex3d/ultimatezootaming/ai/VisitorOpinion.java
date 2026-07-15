package com.lex3d.ultimatezootaming.ai;

import com.lex3d.ultimatezootaming.entities.VisitorEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Les avis des visiteurs : un message rare et lisible dans le chat, pour que le
 * joueur sache ce qui cloche. Anti-spam : un avis toutes les 45s maximum.
 */
public final class VisitorOpinion {

    private static final long COOLDOWN_MS = 45_000;
    private static long lastSaid = 0;

    private VisitorOpinion() {}

    public static void say(ServerLevel level, VisitorEntity visitor, String key) {
        long now = System.currentTimeMillis();
        if (now - lastSaid < COOLDOWN_MS) return;
        lastSaid = now;
        Component msg = Component.literal("\uD83D\uDCAC ").withStyle(ChatFormatting.AQUA)
                .append(Component.translatable("opinion.ultimatezootaming." + key)
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            if (p.level() == level && p.distanceToSqr(visitor) < 120 * 120) {
                p.sendSystemMessage(msg);
            }
        }
    }
}
