package com.lex3d.ultimatezootaming.events;

import com.lex3d.ultimatezootaming.UltimateZooTame;
import com.lex3d.ultimatezootaming.blocks.ZooEntranceBlock;
import com.lex3d.ultimatezootaming.blocks.ZooVaultBlock;
import com.lex3d.ultimatezootaming.blocks.ZooVaultBlockEntity;
import com.lex3d.ultimatezootaming.config.ZooServerConfig;
import com.lex3d.ultimatezootaming.core.init.ModEntities;
import com.lex3d.ultimatezootaming.entities.VisitorEntity;
import com.lex3d.ultimatezootaming.welfare.ZooScore;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Fait venir les visiteurs : plus la note du zoo est haute, plus ils arrivent
 * souvent et paient cher. Plafond configurable (anti-lag).
 */
@Mod.EventBusSubscriber(modid = UltimateZooTame.MODID)
public class VisitorSpawnHandler {

    private static final int CHECK = 200; // 10s

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!ZooServerConfig.VISITORS_ENABLED.get()) return;
        if (event.getServer().getTickCount() % CHECK != 0) return;

        int max = ZooServerConfig.MAX_VISITORS.get();
        for (ServerLevel level : event.getServer().getAllLevels()) {
            var entrances = ZooEntranceBlock.entrancesIn(level);
            if (entrances.isEmpty()) continue;

            int current = level.getEntitiesOfClass(VisitorEntity.class,
                    new AABB(-30000000, -64, -30000000, 30000000, 320, 30000000)).size();
            if (current >= max) continue;

            // Le zoo n'accueille que de jour
            if (!com.lex3d.ultimatezootaming.saveddata.ZooLedger.get(level).isOpen()) continue;
            int score = ZooScore.compute(level);
            if (score < 10) continue; // zoo trop pauvre : personne ne vient

            // Chance de spawn proportionnelle a la note et a la place restante
            double chance = (score / 100.0) * (1.0 - (double) current / max);
            if (level.random.nextDouble() > chance) continue;

            for (BlockPos entrance : entrances) {
                if (!level.isLoaded(entrance)) continue;
                BlockPos spawnPos = entrance.above();
                if (!level.getBlockState(spawnPos).isAir()) continue;

                VisitorEntity visitor = ModEntities.VISITOR.get().create(level);
                if (visitor == null) continue;
                visitor.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5,
                        level.random.nextFloat() * 360f, 0);
                visitor.setEntrance(entrance);
                visitor.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos),
                        MobSpawnType.EVENT, null, null);
                level.addFreshEntity(visitor);

                // Le billet d'entree va dans la Caisse du Zoo
                ZooVaultBlockEntity vault = ZooVaultBlock.nearestVault(level, entrance, 128);
                if (vault == null) vault = ZooVaultBlock.scanForVault(level, entrance, 24);
                if (vault != null) {
                    int price = ZooScore.ticketPrice(score);
                    vault.deposit(price);
                    com.lex3d.ultimatezootaming.saveddata.ZooLedger.get(level).addTickets(price);
                }
                break; // un seul visiteur par cycle
            }
        }
    }
}
