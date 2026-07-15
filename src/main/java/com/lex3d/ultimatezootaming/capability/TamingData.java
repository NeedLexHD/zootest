package com.lex3d.ultimatezootaming.capability;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Attachee a TOUT LivingEntity (sauf Player) via AttachCapEventHandler.
 * C'est la source de verite pour : qui possede ce mob, sa confiance actuelle,
 * son rayon d'errance et son etat assis/suivi/garde.
 */
public class TamingData {

    private UUID ownerUUID;
    private float trust;
    private double wanderRadius = 16.0D;
    private boolean sitting;
    private boolean forcedTame; // true = tamed via Croquettes+RNG, false = taming natif du mob

    /** Point autour duquel le mob erre librement en mode "Garder ici" (voir ZooGuardGoal). Null = mode inactif. */
    @Nullable
    private BlockPos guardPos;

    /** Enclos auquel ce familier est assigne (voir ZooZoneGoal). Null = aucun. */
    @Nullable
    private UUID zoneId;

    /** Bien-etre 0-100 (voir WelfareHandler). Recalcule periodiquement en enclos. */
    private int satisfaction = 60;
    /** Malade : satisfaction plafonnee tant que pas soigne. */
    private boolean sick;
    /** Compteur de temps passe malheureux (pour declencher la maladie). */
    private int miseryTimer;

    /** Trait de personnalite, tire une seule fois a la capture. */
    private Trait trait = Trait.NONE;

    /**
     * Traits de personnalite (inspire d'Animal Husbandry). Chacun module legerement
     * le bien-etre ou le comportement. NONE = ordinaire (pas d'effet).
     */
    public enum Trait {
        NONE(0),
        GLUTTON(0),      // Glouton : la Mangeoire compte double, mais se vide plus vite (gere ailleurs)
        CUDDLY(6),       // Calin : +bien-etre pres du joueur/soigneur
        GRUMPY(-4),      // Grognon : -bien-etre de base, plus dur a contenter
        ENERGETIC(0),    // Energique : bouge vite, se reproduit plus volontiers
        HARDY(0),        // Robuste : tombe malade bien moins souvent
        SOCIAL(5);       // Sociable : bonus quand des congeneres sont la

        private final int welfareModifier;
        Trait(int mod) { this.welfareModifier = mod; }
        public int getWelfareModifier() { return welfareModifier; }
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public void setOwnerUUID(UUID ownerUUID) {
        this.ownerUUID = ownerUUID;
    }

    public float getTrust() {
        return trust;
    }

    public void setTrust(float trust) {
        this.trust = Math.max(0f, Math.min(100f, trust));
    }

    public void addTrust(float amount) {
        setTrust(this.trust + amount);
    }

    public double getWanderRadius() {
        return wanderRadius;
    }

    public void setWanderRadius(double wanderRadius) {
        this.wanderRadius = Math.max(2.0, Math.min(64.0, wanderRadius));
    }

    public boolean isSitting() {
        return sitting;
    }

    public void setSitting(boolean sitting) {
        this.sitting = sitting;
        if (sitting) {
            this.guardPos = null; // Assis, Garder et Enclos sont mutuellement exclusifs
            this.zoneId = null;
        }
    }

    public boolean isForcedTame() {
        return forcedTame;
    }

    public void setForcedTame(boolean forcedTame) {
        this.forcedTame = forcedTame;
    }

    public boolean isTamed() {
        return ownerUUID != null;
    }

    @Nullable
    public BlockPos getGuardPos() {
        return guardPos;
    }

    public void setGuardPos(@Nullable BlockPos guardPos) {
        this.guardPos = guardPos;
        if (guardPos != null) {
            this.sitting = false;
            this.zoneId = null;
        }
    }

    public boolean isGuarding() {
        return guardPos != null;
    }

    @Nullable
    public UUID getZoneId() {
        return zoneId;
    }

    public void setZoneId(@Nullable UUID zoneId) {
        this.zoneId = zoneId;
        if (zoneId != null) {
            this.sitting = false;
            this.guardPos = null; // l'enclos remplace le mode "Garder ici"
        }
    }

    public boolean isInZoneMode() {
        return zoneId != null;
    }

    // ---- Bien-etre (Phase C) ----

    public int getSatisfaction() {
        return satisfaction;
    }

    public void setSatisfaction(int satisfaction) {
        this.satisfaction = Math.max(0, Math.min(100, satisfaction));
    }

    public boolean isSick() {
        return sick;
    }

    public void setSick(boolean sick) {
        this.sick = sick;
    }

    public int getMiseryTimer() {
        return miseryTimer;
    }

    public void setMiseryTimer(int miseryTimer) {
        this.miseryTimer = miseryTimer;
    }

    /** Humeur lisible derivee de la satisfaction. */
    public Mood getMood() {
        if (sick) return Mood.SICK;
        if (satisfaction > 75) return Mood.HAPPY;
        if (satisfaction < 25) return Mood.MISERABLE;
        return Mood.NEUTRAL;
    }

    public enum Mood { HAPPY, NEUTRAL, MISERABLE, SICK }

    public Trait getTrait() {
        return trait;
    }

    public void setTrait(Trait trait) {
        this.trait = trait;
    }

    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        if (ownerUUID != null) tag.putUUID("OwnerUUID", ownerUUID);
        tag.putFloat("Trust", trust);
        tag.putDouble("WanderRadius", wanderRadius);
        tag.putBoolean("Sitting", sitting);
        tag.putBoolean("ForcedTame", forcedTame);
        if (guardPos != null) {
            tag.putInt("GuardX", guardPos.getX());
            tag.putInt("GuardY", guardPos.getY());
            tag.putInt("GuardZ", guardPos.getZ());
        }
        if (zoneId != null) tag.putUUID("ZoneId", zoneId);
        tag.putInt("Satisfaction", satisfaction);
        tag.putBoolean("Sick", sick);
        tag.putInt("MiseryTimer", miseryTimer);
        tag.putString("Trait", trait.name());
        return tag;
    }

    public void deserializeNBT(CompoundTag tag) {
        this.ownerUUID = tag.hasUUID("OwnerUUID") ? tag.getUUID("OwnerUUID") : null;
        this.trust = tag.getFloat("Trust");
        this.wanderRadius = tag.contains("WanderRadius") ? tag.getDouble("WanderRadius") : 16.0D;
        this.sitting = tag.getBoolean("Sitting");
        this.forcedTame = tag.getBoolean("ForcedTame");
        this.guardPos = tag.contains("GuardX")
                ? new BlockPos(tag.getInt("GuardX"), tag.getInt("GuardY"), tag.getInt("GuardZ"))
                : null;
        this.zoneId = tag.hasUUID("ZoneId") ? tag.getUUID("ZoneId") : null;
        this.satisfaction = tag.contains("Satisfaction") ? tag.getInt("Satisfaction") : 60;
        this.sick = tag.getBoolean("Sick");
        this.miseryTimer = tag.getInt("MiseryTimer");
        try {
            this.trait = Trait.valueOf(tag.getString("Trait"));
        } catch (IllegalArgumentException e) {
            this.trait = Trait.NONE;
        }
    }

    public void copyFrom(TamingData other) {
        this.ownerUUID = other.ownerUUID;
        this.trust = other.trust;
        this.wanderRadius = other.wanderRadius;
        this.sitting = other.sitting;
        this.forcedTame = other.forcedTame;
        this.guardPos = other.guardPos;
        this.zoneId = other.zoneId;
        this.satisfaction = other.satisfaction;
        this.sick = other.sick;
        this.miseryTimer = other.miseryTimer;
        this.trait = other.trait;
    }
}
