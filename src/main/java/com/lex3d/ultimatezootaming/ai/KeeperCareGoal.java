package com.lex3d.ultimatezootaming.ai;

import com.lex3d.ultimatezootaming.capability.CapabilityHandler;
import com.lex3d.ultimatezootaming.capability.TamingData;
import com.lex3d.ultimatezootaming.entities.ZooKeeperEntity;
import com.lex3d.ultimatezootaming.saveddata.ZooSavedData;
import com.lex3d.ultimatezootaming.zones.ZooZone;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Le soigneur cherche l'animal le MOINS satisfait de son enclos, s'en approche,
 * et le soigne : +satisfaction reguliere, guerison des malades. Reutilise la
 * detection de zone (ZooZone). Anime "care" pendant le soin.
 */
public class KeeperCareGoal extends Goal {

    private static int careInterval() { return com.lex3d.ultimatezootaming.config.ZooServerConfig.KEEPER_CARE_INTERVAL.get(); }
    private final ZooKeeperEntity keeper;
    private Animal target;
    private int careTimer;

    public KeeperCareGoal(ZooKeeperEntity keeper) {
        this.keeper = keeper;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private ZooZone getZone() {
        if (keeper.getAssignedZone() == null || !(keeper.level() instanceof ServerLevel level)) return null;
        return ZooSavedData.get(level).getZone(keeper.getAssignedZone());
    }

    @Override
    public boolean canUse() {
        if (keeper.isOnStrike()) return false; // impaye : greve
        int job = keeper.getJob();
        if (job == 2 || job == 3 || job == 4) return false; // Nourrisseur / Gardien / Vendeur : pas de soins
        if (job == 1) {
            // Veterinaire : soigne les malades de TOUT le zoo (rayon 64)
            target = findSickNearby(64);
            return target != null;
        }
        ZooZone zone = getZone();
        if (zone == null) return false;
        target = findNeediest(zone);
        return target != null;
    }

    /** Cherche l'animal apprivoise MALADE le plus proche, toutes zones confondues. */
    private net.minecraft.world.entity.animal.Animal findSickNearby(double radius) {
        var list = keeper.level().getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class,
                keeper.getBoundingBox().inflate(radius, 16, radius),
                a -> a.isAlive() && a.getCapability(
                        com.lex3d.ultimatezootaming.capability.CapabilityHandler.TAMING_DATA)
                        .resolve().map(d -> d.isTamed() && d.isSick()).orElse(false));
        net.minecraft.world.entity.animal.Animal best = null;
        double bd = Double.MAX_VALUE;
        for (var a : list) {
            double d = keeper.distanceToSqr(a);
            if (d < bd) { bd = d; best = a; }
        }
        return best;
    }

    @Override
    public boolean canContinueToUse() {
        // On continue tant que la cible existe ET est toujours malade
        return target != null && target.isAlive() && getZone() != null
                && target.getCapability(CapabilityHandler.TAMING_DATA)
                    .resolve().map(TamingData::isSick).orElse(false);
    }

    private Animal findNeediest(ZooZone zone) {
        if (!(keeper.level() instanceof ServerLevel level)) return null;
        // On ne cible QUE les animaux malades (le soigneur soigne, il ne "buff" pas
        // le bonheur). Si aucun malade, le soigneur se contente de patrouiller.
        List<Animal> sick = level.getEntitiesOfClass(Animal.class, zone.boundingBox(),
                a -> a.isAlive() && zone.contains(a.blockPosition())
                        && a.getCapability(CapabilityHandler.TAMING_DATA)
                            .resolve().map(d -> d.isTamed() && d.isSick()).orElse(false));
        // Le plus proche malade d'abord
        return sick.stream()
                .min(Comparator.comparingDouble(a -> a.distanceToSqr(keeper)))
                .orElse(null);
    }

    @Override
    public void start() {
        careTimer = 0;
    }

    @Override
    public void stop() {
        keeper.setWorking(false);
        keeper.getNavigation().stop();
        target = null;
    }

    @Override
    public void tick() {
        if (target == null) return;
        keeper.getLookControl().setLookAt(target, 30f, 30f);

        double dist = keeper.distanceToSqr(target);
        if (dist > 4.0) {
            keeper.setWorking(false);
            keeper.getNavigation().moveTo(target, 1.0);
        } else {
            // A portee : soin
            keeper.getNavigation().stop();
            keeper.setWorking(true);
            if (++careTimer >= careInterval()) {
                careTimer = 0;
                applyCare();
            }
        }
    }

    private void applyCare() {
        target.getCapability(CapabilityHandler.TAMING_DATA).ifPresent(data -> {
            // Le soigneur GUERIT les maladies uniquement. Il ne gonfle PAS la
            // satisfaction : celle-ci reflete les vraies conditions de l'enclos
            // (espace, nourriture, habitat, compagnie) et se remonte en ameliorant
            // l'enclos, pas par un buff gratuit.
            if (data.isSick()) {
                boolean needsRemedy = com.lex3d.ultimatezootaming.config.ZooServerConfig.KEEPER_NEEDS_REMEDY.get();
                if (!needsRemedy || consumeRemedyFromZone()) {
                    data.setSick(false);
                    data.setMiseryTimer(0);
                    if (keeper.level() instanceof ServerLevel lvl) {
                        lvl.playSound(null, target.blockPosition(),
                                net.minecraft.sounds.SoundEvents.HONEY_BLOCK_SLIDE,
                                net.minecraft.sounds.SoundSource.NEUTRAL, 1.0f, 1.4f);
                    }
                }
            }
        });
        if (keeper.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    target.getX(), target.getY() + target.getBbHeight() * 0.8, target.getZ(),
                    3, 0.2, 0.2, 0.2, 0.02);
        }
    }

    /** Cherche un Remede animal dans les coffres/tonneaux de l'enclos et en consomme 1. */
    private boolean consumeRemedyFromZone() {
        ZooZone zone = getZone();
        if (zone == null || !(keeper.level() instanceof ServerLevel level)) return false;

        net.minecraft.world.phys.AABB bb = zone.boundingBox();
        for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(
                (int) bb.minX, (int) bb.minY, (int) bb.minZ,
                (int) bb.maxX, (int) bb.maxY, (int) bb.maxZ)) {
            if (!zone.contains(pos)) continue;
            if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container container) {
                for (int i = 0; i < container.getContainerSize(); i++) {
                    net.minecraft.world.item.ItemStack slot = container.getItem(i);
                    if (slot.getItem() == com.lex3d.ultimatezootaming.core.init.ModItems.ANIMAL_REMEDY.get()) {
                        slot.shrink(1);
                        container.setChanged();
                        return true;
                    }
                }
            }
        }
        // Fallback : le vestiaire de secteur (stock de service)
        net.minecraft.core.BlockPos center = net.minecraft.core.BlockPos.containing(
                (bb.minX + bb.maxX) / 2, bb.minY, (bb.minZ + bb.maxZ) / 2);
        net.minecraft.core.BlockPos lockerPos = com.lex3d.ultimatezootaming.blocks.KeeperLockerBlock
                .nearestLocker(level, center, 128);
        if (lockerPos != null && level.getBlockEntity(lockerPos)
                instanceof com.lex3d.ultimatezootaming.blocks.KeeperLockerBlockEntity lk) {
            for (int i = 0; i < lk.getContainerSize(); i++) {
                net.minecraft.world.item.ItemStack slot = lk.getItem(i);
                if (slot.getItem() == com.lex3d.ultimatezootaming.core.init.ModItems.ANIMAL_REMEDY.get()) {
                    slot.shrink(1);
                    lk.setChanged();
                    return true;
                }
            }
        }
        return false;
    }
}
