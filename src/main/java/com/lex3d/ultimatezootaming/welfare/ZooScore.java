package com.lex3d.ultimatezootaming.welfare;

import com.lex3d.ultimatezootaming.capability.CapabilityHandler;
import com.lex3d.ultimatezootaming.capability.TamingData;
import com.lex3d.ultimatezootaming.saveddata.ZooSavedData;
import com.lex3d.ultimatezootaming.zones.ZooZone;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;

import java.util.HashSet;
import java.util.Set;

/** Note globale du zoo (0-100) : bien-etre moyen, especes, malades. */
public final class ZooScore {

    private ZooScore() {}

    public static int compute(ServerLevel level) {
        int totalAnimals = 0, weighted = 0, totalSick = 0;
        Set<EntityType<?>> species = new HashSet<>();
        for (ZooZone zone : ZooSavedData.get(level).getAllZones()) {
            if (!zone.isAnimalZone()) continue; // zones employes : pas d'animaux
            for (Animal a : level.getEntitiesOfClass(Animal.class, zone.boundingBox(),
                    an -> an.isAlive() && zone.contains(an.blockPosition())
                            && an.getCapability(CapabilityHandler.TAMING_DATA)
                                .resolve().map(TamingData::isTamed).orElse(false))) {
                species.add(a.getType());
                totalAnimals++;
                TamingData d = a.getCapability(CapabilityHandler.TAMING_DATA).resolve().orElse(null);
                if (d != null) {
                    weighted += d.getSatisfaction();
                    if (d.isSick()) totalSick++;
                }
            }
        }
        if (totalAnimals == 0) return 0;
        int avg = weighted / totalAnimals;
        int speciesBonus = Math.min(20, species.size());
        int sickMalus = Math.min(20, totalSick * 4);
        return Math.max(0, Math.min(100, (int) (avg * 0.8) + speciesBonus - sickMalus));
    }

    /** Prix du billet : plus le zoo est repute, plus les gens paient. */
    public static int ticketPrice(int score) {
        return Math.max(1, score / 20);
    }
}
