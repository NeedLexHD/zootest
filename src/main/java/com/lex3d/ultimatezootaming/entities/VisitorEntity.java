package com.lex3d.ultimatezootaming.entities;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Visiteur du zoo : entre par l'Entree, va admirer les enclos, achete en
 * boutique, puis repart. Duree de vie limitee (anti-lag).
 */
public class VisitorEntity extends PathfinderMob implements GeoEntity {

    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(VisitorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LEAVING =
            SynchedEntityData.defineId(VisitorEntity.class, EntityDataSerializers.BOOLEAN);
    /** Pseudo dont on emprunte le skin en ligne. Vide = skin Minecraft par defaut. */
    private static final EntityDataAccessor<String> SKIN_NAME =
            SynchedEntityData.defineId(VisitorEntity.class, EntityDataSerializers.STRING);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    /** Position de l'entree par laquelle il est arrive (pour repartir). */
    private BlockPos entrance;
    /** Ticks de vie restants avant depart force. */
    private int visitTicks = 4800; // ~4 min
    /** Satisfaction accumulee en regardant les animaux (pour les achats). */
    private int joy = 0;
    /** Besoins 0-100 : au-dela de 60 il cherche une solution, sinon il rale. */
    private int hunger = 0, thirst = 0, fatigue = 0;
    /** Il a un dechet en main apres un achat. */
    private boolean litter = false;
    private boolean skinRolled = false;

    public VisitorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired(); // gere par le mod, pas par le despawn vanilla
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new com.lex3d.ultimatezootaming.ai.VisitorLeaveGoal(this));
        this.goalSelector.addGoal(2, new com.lex3d.ultimatezootaming.ai.VisitorNeedsGoal(this));
        this.goalSelector.addGoal(3, new com.lex3d.ultimatezootaming.ai.VisitorShopGoal(this));
        this.goalSelector.addGoal(4, new com.lex3d.ultimatezootaming.ai.VisitorViewGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0f));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SKIN, 0);
        this.entityData.define(LEAVING, false);
        this.entityData.define(SKIN_NAME, "");
    }

    public int getSkin() { return this.entityData.get(SKIN); }

    public String getSkinName() { return this.entityData.get(SKIN_NAME); }

    public void setSkinName(String name) { this.entityData.set(SKIN_NAME, name); }

    public boolean isLeaving() { return this.entityData.get(LEAVING); }

    public void setLeaving(boolean leaving) { this.entityData.set(LEAVING, leaving); }

    public BlockPos getEntrance() { return entrance; }

    public void setEntrance(BlockPos pos) { this.entrance = pos; }

    public int getJoy() { return joy; }

    public void addJoy(int amount) { this.joy = Math.min(100, joy + amount); }

    public void spendJoy(int amount) { this.joy = Math.max(0, joy - amount); }

    public int getHunger() { return hunger; }
    public int getThirst() { return thirst; }
    public int getFatigue() { return fatigue; }

    public void satisfyHunger() { hunger = 0; }
    public void satisfyThirst() { thirst = 0; }
    public void rest() { fatigue = Math.max(0, fatigue - 70); }

    public boolean hasLitter() { return litter; }
    public void setLitter(boolean litter) { this.litter = litter; }

    /** Le besoin le plus urgent : 0 rien, 1 faim, 2 soif, 3 fatigue. */
    public int urgentNeed() {
        int max = Math.max(hunger, Math.max(thirst, fatigue));
        if (max < 60) return 0;
        if (max == hunger) return 1;
        if (max == thirst) return 2;
        return 3;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            if (!skinRolled) {
                this.entityData.set(SKIN, this.random.nextInt(4));
                java.util.List<? extends String> pool =
                        com.lex3d.ultimatezootaming.config.ZooServerConfig.VISITOR_SKINS.get();
                if (pool != null && !pool.isEmpty()) {
                    setSkinName(pool.get(this.random.nextInt(pool.size())));
                }
                skinRolled = true;
            }
            if (--visitTicks <= 0) setLeaving(true);
            // Les besoins montent doucement pendant la visite
            if (tickCount % 100 == 0) {
                hunger = Math.min(100, hunger + 3);
                thirst = Math.min(100, thirst + 4);
                fatigue = Math.min(100, fatigue + 2);
                // Besoin non satisfait trop longtemps : il perd patience
                if (hunger > 85 || thirst > 85 || fatigue > 90) spendJoy(3);
            }
            // Filet anti-lag : trop loin de l'entree = il disparait
            if (entrance != null && blockPosition().distSqr(entrance) > 200 * 200) discard();
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Skin", getSkin());
        tag.putString("SkinName", getSkinName());
        tag.putBoolean("SkinRolled", skinRolled);
        tag.putBoolean("Leaving", isLeaving());
        tag.putInt("VisitTicks", visitTicks);
        tag.putInt("Joy", joy);
        tag.putInt("Hunger", hunger);
        tag.putInt("Thirst", thirst);
        tag.putInt("Fatigue", fatigue);
        tag.putBoolean("Litter", litter);
        if (entrance != null) {
            tag.putInt("EntX", entrance.getX());
            tag.putInt("EntY", entrance.getY());
            tag.putInt("EntZ", entrance.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Skin")) this.entityData.set(SKIN, tag.getInt("Skin"));
        if (tag.contains("SkinName")) this.entityData.set(SKIN_NAME, tag.getString("SkinName"));
        skinRolled = tag.getBoolean("SkinRolled");
        setLeaving(tag.getBoolean("Leaving"));
        if (tag.contains("VisitTicks")) visitTicks = tag.getInt("VisitTicks");
        joy = tag.getInt("Joy");
        hunger = tag.getInt("Hunger");
        thirst = tag.getInt("Thirst");
        fatigue = tag.getInt("Fatigue");
        litter = tag.getBoolean("Litter");
        if (tag.contains("EntX")) {
            entrance = new BlockPos(tag.getInt("EntX"), tag.getInt("EntY"), tag.getInt("EntZ"));
        }
    }

    // ---- GeckoLib : reutilise le modele et les animations du soigneur ----
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> {
            if (state.isMoving()) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("animation.zookeeper.walk"));
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop("animation.zookeeper.idle"));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
