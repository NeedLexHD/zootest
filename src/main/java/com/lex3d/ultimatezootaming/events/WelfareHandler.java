package com.lex3d.ultimatezootaming.events;

import com.lex3d.ultimatezootaming.UltimateZooTame;
import com.lex3d.ultimatezootaming.capability.CapabilityHandler;
import com.lex3d.ultimatezootaming.capability.TamingData;
import com.lex3d.ultimatezootaming.saveddata.ZooSavedData;
import com.lex3d.ultimatezootaming.welfare.WelfareCalculator;
import com.lex3d.ultimatezootaming.zones.ZooZone;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Applique le bien-etre (Phase C) : toutes les 30s, recalcule la satisfaction de
 * chaque familier assigne a un enclos, et applique des effets DOUX :
 *   - Heureux (>75) : particules coeur, petit boost de vitesse.
 *   - Malheureux (<25) : particules grises, lenteur ; longtemps malheureux -> maladie.
 *   - Malade : particules maladives, satisfaction plafonnee (soigne par Remede/Soigneur).
 * Aucun effet punitif fort (pas de mort, pas de fuite).
 */
@Mod.EventBusSubscriber(modid = UltimateZooTame.MODID)
public class WelfareHandler {

    // intervalles lus depuis la config serveur (ZooServerConfig)
    
    private static final int EFFECT_INTERVAL = 100;   // effets visuels toutes les 5s

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob.level().isClientSide()) return;
        if (!(mob.level() instanceof ServerLevel level)) return;

        mob.getCapability(CapabilityHandler.TAMING_DATA).ifPresent(data -> {
            if (!data.isTamed() || data.getZoneId() == null) return;

            int RECALC_INTERVAL = com.lex3d.ultimatezootaming.config.ZooServerConfig.WELFARE_RECALC_INTERVAL.get();
            int MISERY_TO_SICK = com.lex3d.ultimatezootaming.config.ZooServerConfig.MISERY_TO_SICK_TICKS.get();
            long time = level.getGameTime() + mob.getId(); // decale par mob (pas de pic de charge)

            // --- Recalcul periodique ---
            if (time % RECALC_INTERVAL == 0) {
                ZooZone zone = ZooSavedData.get(level).getZone(data.getZoneId());
                if (zone == null) {
                    data.setZoneId(null); // enclos supprime -> familier libere
                    return;
                }
                int raw = WelfareCalculator.compute(level, mob, zone);
                if (data.isSick()) raw = Math.min(raw, 40); // plafond tant que malade
                data.setSatisfaction(raw);

                // Malheur prolonge -> tombe malade (HARDY : bien plus resistant)
                if (raw < 25) {
                    com.lex3d.ultimatezootaming.capability.TamingData.Trait trait = data.getTrait();
                    int miseryGain = trait == com.lex3d.ultimatezootaming.capability.TamingData.Trait.HARDY
                            ? RECALC_INTERVAL / 3 : RECALC_INTERVAL;
                    data.setMiseryTimer(data.getMiseryTimer() + miseryGain);
                    if (com.lex3d.ultimatezootaming.config.ZooServerConfig.ENABLE_SICKNESS.get() && data.getMiseryTimer() >= MISERY_TO_SICK && !data.isSick()) {
                        data.setSick(true);
                    }
                } else {
                    data.setMiseryTimer(Math.max(0, data.getMiseryTimer() - RECALC_INTERVAL));
                }
            }

            // --- Effets doux (desactivables via config) ---
            if (com.lex3d.ultimatezootaming.config.ZooServerConfig.ENABLE_WELFARE_EFFECTS.get()) {
                applyEffects(level, mob, data, time);
            }
        });
    }

    private static void applyEffects(ServerLevel level, LivingEntity mob, TamingData data, long time) {
        double x = mob.getX(), y = mob.getY() + mob.getBbHeight() + 0.2, z = mob.getZ();

        switch (data.getMood()) {
            case HAPPY -> {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, true, false));
                if (time % EFFECT_INTERVAL == 0) {
                    level.sendParticles(ParticleTypes.HEART, x, y, z, 1, 0.2, 0.1, 0.2, 0.0);
                }
            }
            case MISERABLE -> {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, true, false));
                if (time % EFFECT_INTERVAL == 0) {
                    level.sendParticles(ParticleTypes.SMOKE, x, y, z, 2, 0.2, 0.1, 0.2, 0.0);
                }
            }

            default -> { /* neutre : rien */ }
        }

        // Trait ENERGETIC : toujours un peu plus rapide (cumulable avec le bonus "heureux")
        if (data.getTrait() == com.lex3d.ultimatezootaming.capability.TamingData.Trait.ENERGETIC) {
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, true, false));
        }
    }
}
