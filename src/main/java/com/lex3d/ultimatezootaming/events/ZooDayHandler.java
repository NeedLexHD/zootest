package com.lex3d.ultimatezootaming.events;

import com.lex3d.ultimatezootaming.UltimateZooTame;
import com.lex3d.ultimatezootaming.entities.VisitorEntity;
import com.lex3d.ultimatezootaming.saveddata.ZooLedger;
import com.lex3d.ultimatezootaming.saveddata.ZooSavedData;
import com.lex3d.ultimatezootaming.welfare.ZooScore;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Rythme du zoo : ouverture au lever du jour, fermeture a la nuit avec BILAN
 * de la journee (billets + ventes - salaires) et annonce des jalons franchis.
 */
@Mod.EventBusSubscriber(modid = UltimateZooTame.MODID)
public class ZooDayHandler {

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.getServer().getTickCount() % 100 != 0) return;

        ServerLevel level = event.getServer().overworld();
        ZooLedger ledger = ZooLedger.get(level);
        boolean isDay = level.isDay();

        if (isDay && !ledger.isOpen()) {
            // OUVERTURE
            ledger.setOpen(true);
            ledger.newDay();
            broadcast(event.getServer(), Component.literal("\u2600 ")
                    .withStyle(ChatFormatting.YELLOW)
                    .append(Component.translatable("message.ultimatezootaming.zoo_open", ledger.getDay())
                            .withStyle(ChatFormatting.GRAY)));
        } else if (!isDay && ledger.isOpen()) {
            // FERMETURE : bilan + depart des visiteurs
            ledger.setOpen(false);
            for (VisitorEntity v : level.getEntitiesOfClass(VisitorEntity.class,
                    new AABB(-30000000, -64, -30000000, 30000000, 320, 30000000))) {
                v.setLeaving(true);
            }
            int profit = ledger.getTickets() + ledger.getSales() - ledger.getSalaries();
            broadcast(event.getServer(), Component.literal("\u263D ")
                    .withStyle(ChatFormatting.BLUE)
                    .append(Component.translatable("message.ultimatezootaming.zoo_close", ledger.getDay())
                            .withStyle(ChatFormatting.GRAY)));
            broadcast(event.getServer(), Component.translatable(
                    "message.ultimatezootaming.day_report",
                    ledger.getVisitorsToday(), ledger.getTickets(), ledger.getSales(), ledger.getSalaries())
                    .withStyle(ChatFormatting.GRAY));
            broadcast(event.getServer(), Component.translatable(
                    "message.ultimatezootaming.day_profit", profit)
                    .withStyle(profit >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
            checkMilestones(event.getServer(), level, ledger);
        }
    }

    /** Jalons : especes, note, gains cumules. */
    private static void checkMilestones(net.minecraft.server.MinecraftServer server,
                                        ServerLevel level, ZooLedger ledger) {
        int score = ZooScore.compute(level);
        java.util.Set<net.minecraft.world.entity.EntityType<?>> species = new java.util.HashSet<>();
        for (var zone : ZooSavedData.get(level).getAllZones()) {
            if (!zone.isAnimalZone()) continue;
            for (var a : level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class,
                    zone.boundingBox(), an -> an.isAlive() && zone.contains(an.blockPosition()))) {
                species.add(a.getType());
            }
        }
        if (species.size() >= 10 && ledger.reachMilestone(0)) announce(server, "milestone_species10");
        if (score >= 50 && ledger.reachMilestone(1)) announce(server, "milestone_score50");
        if (score >= 70 && ledger.reachMilestone(2)) announce(server, "milestone_score70");
        if (score >= 90 && ledger.reachMilestone(3)) announce(server, "milestone_score90");
        if (ledger.getTotalEarned() >= 1000 && ledger.reachMilestone(4)) announce(server, "milestone_earn1000");
    }

    private static void announce(net.minecraft.server.MinecraftServer server, String key) {
        broadcast(server, Component.literal("\u2605 ").withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("message.ultimatezootaming." + key)
                        .withStyle(ChatFormatting.YELLOW)));
    }

    private static void broadcast(net.minecraft.server.MinecraftServer server, Component msg) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.sendSystemMessage(msg);
    }
}
