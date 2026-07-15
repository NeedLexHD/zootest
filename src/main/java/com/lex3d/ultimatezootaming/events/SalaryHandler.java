package com.lex3d.ultimatezootaming.events;

import com.lex3d.ultimatezootaming.UltimateZooTame;
import com.lex3d.ultimatezootaming.blocks.ZooVaultBlock;
import com.lex3d.ultimatezootaming.blocks.ZooVaultBlockEntity;
import com.lex3d.ultimatezootaming.config.ZooServerConfig;
import com.lex3d.ultimatezootaming.entities.ZooKeeperEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Salaires : periodiquement, chaque employe (soigneur ou vendeur) coute des
 * emeraudes, prelevees dans la Caisse du Zoo la plus proche. Un employe impaye
 * se met EN GREVE et cesse de travailler jusqu'a la prochaine paie reussie.
 */
@Mod.EventBusSubscriber(modid = UltimateZooTame.MODID)
public class SalaryHandler {

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        int period = ZooServerConfig.SALARY_PERIOD.get();
        if (period <= 0) return; // salaires desactives
        if (event.getServer().getTickCount() % period != 0) return;

        int wage = ZooServerConfig.SALARY_AMOUNT.get();
        for (ServerLevel level : event.getServer().getAllLevels()) {
            int paid = 0, unpaid = 0;
            for (ZooKeeperEntity keeper : level.getEntitiesOfClass(ZooKeeperEntity.class,
                    new net.minecraft.world.phys.AABB(-30000000, -64, -30000000, 30000000, 320, 30000000))) {
                ZooVaultBlockEntity vault = ZooVaultBlock.nearestVault(level, keeper.blockPosition(), 128);
                if (vault == null) vault = ZooVaultBlock.scanForVault(level, keeper.blockPosition(), 24);
                boolean ok = vault != null && vault.withdraw(wage);
                keeper.setOnStrike(!ok);
                if (ok) paid++; else unpaid++;
            }
            if (paid > 0) {
                com.lex3d.ultimatezootaming.saveddata.ZooLedger.get(level).addSalaries(paid * wage);
            }
            if (unpaid > 0) {
                for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
                    p.sendSystemMessage(Component.literal("\u26A0 ").withStyle(ChatFormatting.RED)
                            .append(Component.translatable("message.ultimatezootaming.salary_unpaid", unpaid)
                                    .withStyle(ChatFormatting.GRAY)));
                }
            } else if (paid > 0) {
                for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
                    p.displayClientMessage(Component.translatable(
                            "message.ultimatezootaming.salary_paid", paid, paid * wage)
                            .withStyle(ChatFormatting.DARK_GRAY), true);
                }
            }
        }
    }
}
