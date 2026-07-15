package com.lex3d.ultimatezootaming.events;

import com.lex3d.ultimatezootaming.UltimateZooTame;
import com.lex3d.ultimatezootaming.capability.CapabilityHandler;
import com.lex3d.ultimatezootaming.core.network.BirthToastS2CPacket;
import com.lex3d.ultimatezootaming.core.network.NetworkHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/**
 * "Quand un bebe nait de parents dont l'un est tame, une Toast Notification s'affiche."
 * La touche [K] ouvre ensuite le MaternityScreen pour nommer/adopter (voir ClientSetup).
 */
@Mod.EventBusSubscriber(modid = UltimateZooTame.MODID)
public class BirthEventHandler {

    @SubscribeEvent
    public static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (event.getParentA().level().isClientSide()) return;

        AgeableMob child = event.getChild();
        if (child == null) return;

        // Recupere l'UUID du proprietaire (via taming natif OU notre capability)
        java.util.UUID ownerId = findOwnerUUID(event.getParentA());
        if (ownerId == null) ownerId = findOwnerUUID(event.getParentB());
        if (ownerId == null) return;

        // --- Genetique legere : le bebe herite d'un trait d'un parent ---
        inheritTraits(event.getParentA(), event.getParentB(), child, ownerId);

        // Cherche le joueur sur TOUT le serveur (pas seulement a proximite) : les
        // naissances se produisent souvent dans un enclos loin du joueur.
        if (!(event.getParentA().level().getServer() != null)) return;
        // Multi-zoo : previent TOUS les joueurs en ligne
        for (ServerPlayer p : event.getParentA().level().getServer().getPlayerList().getPlayers()) {
            notifyBirth(p, child);
        }
        ServerPlayer serverPlayer = null; // legacy court-circuite
        if (serverPlayer == null) return; // hors ligne : rien a notifier

        NetworkHandler.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> serverPlayer),
                new BirthToastS2CPacket(child.getUUID(), child.getType().getDescriptionId())
        );
        // Message + son en plus du toast, pour ne pas rater la naissance
        serverPlayer.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "message.ultimatezootaming.birth",
                net.minecraft.network.chat.Component.translatable(child.getType().getDescriptionId())), false);
        serverPlayer.level().playSound(null, serverPlayer.blockPosition(),
                net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.NEUTRAL, 0.5f, 1.6f);
    }

    /**
     * Le bebe herite d'un trait : 40% de chance de prendre le trait d'un parent
     * (au hasard entre les deux), sinon reste ordinaire. Le bebe est aussi
     * automatiquement apprivoise au meme proprietaire (il naît dans le zoo).
     */
    private static void inheritTraits(Mob parentA, Mob parentB, AgeableMob child, java.util.UUID ownerId) {
        com.lex3d.ultimatezootaming.capability.TamingData.Trait traitA = traitOf(parentA);
        com.lex3d.ultimatezootaming.capability.TamingData.Trait traitB = traitOf(parentB);

        child.getCapability(CapabilityHandler.TAMING_DATA).ifPresent(data -> {
            // Le bebe appartient au proprietaire des parents
            data.setOwnerUUID(ownerId);
            data.setTrust(100f);

            java.util.Random rng = new java.util.Random();
            if (rng.nextFloat() < 0.4f) {
                // Herite d'un parent (celui qui a un trait, ou l'un des deux au hasard)
                var chosen = rng.nextBoolean() ? traitA : traitB;
                if (chosen == com.lex3d.ultimatezootaming.capability.TamingData.Trait.NONE) {
                    chosen = (traitA != com.lex3d.ultimatezootaming.capability.TamingData.Trait.NONE) ? traitA : traitB;
                }
                data.setTrait(chosen);
            }
        });
        child.setPersistenceRequired();
    }

    private static com.lex3d.ultimatezootaming.capability.TamingData.Trait traitOf(Mob parent) {
        return parent.getCapability(CapabilityHandler.TAMING_DATA).resolve()
                .map(com.lex3d.ultimatezootaming.capability.TamingData::getTrait)
                .orElse(com.lex3d.ultimatezootaming.capability.TamingData.Trait.NONE);
    }

    private static void notifyBirth(ServerPlayer p, AgeableMob child) {
        p.sendSystemMessage(net.minecraft.network.chat.Component.literal("\ud83d\udc23 ")
                .append(net.minecraft.network.chat.Component.translatable(
                        "message.ultimatezootaming.birth",
                        net.minecraft.network.chat.Component.translatable(child.getType().getDescriptionId()))
                        .withStyle(net.minecraft.ChatFormatting.GREEN)));
        p.level().playSound(null, p.blockPosition(),
                net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,
                net.minecraft.sounds.SoundSource.NEUTRAL, 0.5f, 1.6f);
    }

    private static java.util.UUID findOwnerUUID(Mob parent) {
        if (parent instanceof TamableAnimal tamable && tamable.getOwnerUUID() != null) {
            return tamable.getOwnerUUID();
        }
        final java.util.UUID[] result = {null};
        parent.getCapability(CapabilityHandler.TAMING_DATA).ifPresent(data -> {
            if (data.isTamed()) result[0] = data.getOwnerUUID();
        });
        return result[0];
    }
}
