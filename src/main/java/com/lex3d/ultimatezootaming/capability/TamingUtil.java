package com.lex3d.ultimatezootaming.capability;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * Centralise la logique "ce mob devient un familier de ce joueur", utilisee partout
 * (croquette main-a-main, cage, filet, capture natif, adoption bebe) pour etre sur
 * que TOUT taming applique systematiquement les 2 memes choses :
 * 1) Les donnees de possession (TamingData)
 * 2) persistenceRequired(true) pour empecher le despawn naturel -- un familier ne
 *    doit JAMAIS disparaitre tout seul, meme laisse loin du joueur longtemps.
 */
public final class TamingUtil {

    private TamingUtil() {}

    private static final java.util.Random TRAIT_RNG = new java.util.Random();

    public static void tame(Mob mob, UUID ownerUUID, boolean forcedTame) {
        mob.getCapability(CapabilityHandler.TAMING_DATA).ifPresent(data -> {
            boolean wasWild = data.getOwnerUUID() == null;
            data.setOwnerUUID(ownerUUID);
            data.setForcedTame(forcedTame);
            data.setTrust(100f);
            // Tire un trait de personnalite UNE SEULE FOIS, a la premiere capture
            // (~55% ordinaire, le reste reparti entre les traits speciaux).
            if (wasWild && data.getTrait() == TamingData.Trait.NONE) {
                data.setTrait(rollTrait());
            }
        });
        mob.setPersistenceRequired();
    }

    private static TamingData.Trait rollTrait() {
        float r = TRAIT_RNG.nextFloat();
        if (r < 0.55f) return TamingData.Trait.NONE;
        TamingData.Trait[] specials = {
                TamingData.Trait.GLUTTON, TamingData.Trait.CUDDLY, TamingData.Trait.GRUMPY,
                TamingData.Trait.ENERGETIC, TamingData.Trait.HARDY, TamingData.Trait.SOCIAL
        };
        return specials[TRAIT_RNG.nextInt(specials.length)];
    }

    public static void tame(Mob mob, Player owner, boolean forcedTame) {
        tame(mob, owner.getUUID(), forcedTame);
    }
}
