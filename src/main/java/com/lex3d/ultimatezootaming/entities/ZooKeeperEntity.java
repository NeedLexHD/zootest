package com.lex3d.ultimatezootaming.entities;

import com.lex3d.ultimatezootaming.ai.KeeperCareGoal;
import com.lex3d.ultimatezootaming.ai.KeeperRefillGoal;
import com.lex3d.ultimatezootaming.ai.KeeperStrollGoal;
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
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Le Soigneur : PNJ humanoide anime (GeckoLib) qu'on assigne a un enclos avec le
 * Baton d'arpenteur. Il y patrouille (KeeperCareGoal), remonte le bien-etre des
 * animaux qu'il croise et guerit les malades. Look premium (modele custom).
 */
public class ZooKeeperEntity extends PathfinderMob implements GeoEntity {

    private static final EntityDataAccessor<Boolean> WORKING =
            SynchedEntityData.defineId(ZooKeeperEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SKIN =
            SynchedEntityData.defineId(ZooKeeperEntity.class, EntityDataSerializers.INT);
    /** Action en cours : 0 = aucune, 1 = soin, 2 = remplissage de mangeoire. */
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(ZooKeeperEntity.class, EntityDataSerializers.INT);
    /** Metier : 0 = Polyvalent, 1 = Veterinaire, 2 = Nourrisseur, 3 = Gardien. */
    private static final EntityDataAccessor<Integer> JOB =
            SynchedEntityData.defineId(ZooKeeperEntity.class, EntityDataSerializers.INT);
    /** Impaye : l'employe se met en greve. */
    private static final EntityDataAccessor<Boolean> STRIKE =
            SynchedEntityData.defineId(ZooKeeperEntity.class, EntityDataSerializers.BOOLEAN);

    /** Nombre de skins disponibles : textures/entity/keeper/zookeeper_1.png .. zookeeper_4.png */
    public static final int SKIN_COUNT = 4;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.zookeeper.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.zookeeper.walk");
    private static final RawAnimation CARE = RawAnimation.begin().thenLoop("animation.zookeeper.care");
    private static final RawAnimation REFILL = RawAnimation.begin().thenLoop("animation.zookeeper.refill");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    private UUID assignedZone;
    @Nullable
    private UUID ownerUUID;

    public ZooKeeperEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(
            net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty,
            net.minecraft.world.entity.MobSpawnType reason,
            @Nullable net.minecraft.world.entity.SpawnGroupData spawnData,
            @Nullable net.minecraft.nbt.CompoundTag dataTag) {
        // Chaque soigneur tire un skin au hasard a l'apparition, garde a vie
        this.setSkin(this.random.nextInt(SKIN_COUNT));
        return super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);
    }

    private static final String[] MALE_NAMES = {
            "Lucas", "Hugo", "Nathan", "Louis", "Jules", "Arthur", "Gabriel",
            "Raphael", "Theo", "Paul", "Antoine", "Maxime", "Nicolas", "Thomas", "Adam"
    };
    private static final String[] FEMALE_NAMES = {
            "Emma", "Lea", "Chloe", "Manon", "Camille", "Zoe", "Ines",
            "Jade", "Louise", "Alice", "Juliette", "Clara", "Eva", "Nina", "Rose"
    };
    /** Skins feminins (index 0-based) : zookeeper_2 et zookeeper_4. */
    private static final java.util.Set<Integer> FEMALE_SKINS = java.util.Set.of(1, 3);

    private boolean skinRolled = false;

    public int getSkin() {
        return this.entityData.get(SKIN);
    }

    public void setSkin(int skin) {
        this.entityData.set(SKIN, Math.floorMod(skin, SKIN_COUNT));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(net.minecraftforge.common.ForgeMod.STEP_HEIGHT_ADDITION.get(), 1.4) // 0.6 + 1.4 = grimpe 2 blocs
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // Gardien (job 3) uniquement : combat les monstres proches
        this.goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(this, 1.2, true) {
            @Override public boolean canUse() { return getJob() == 3 && super.canUse(); }
            @Override public boolean canContinueToUse() { return getJob() == 3 && super.canContinueToUse(); }
        });
        this.targetSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(
                this, net.minecraft.world.entity.LivingEntity.class, 10, true, false,
                e -> getJob() == 3 && e instanceof net.minecraft.world.entity.monster.Enemy
                        && !(e instanceof net.minecraft.world.entity.monster.Creeper)));
        this.goalSelector.addGoal(1, new KeeperRefillGoal(this)); // ravitaille la mangeoire depuis les coffres
        this.goalSelector.addGoal(2, new KeeperCareGoal(this)); // soin dans l'enclos
        this.goalSelector.addGoal(2, new com.lex3d.ultimatezootaming.ai.KeeperShopGoal(this)); // Vendeur : tenir la boutique
        this.goalSelector.addGoal(4, new KeeperStrollGoal(this)); // patrouille DANS l'enclos assigne
        this.goalSelector.addGoal(3, new com.lex3d.ultimatezootaming.ai.KeeperRestGoal(this)); // repos au vestiaire (sans enclos OU enclos sans travail)
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.5)); // fallback si non assigne
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(WORKING, false);
        this.entityData.define(SKIN, 0);
        this.entityData.define(ACTION, 0);
        this.entityData.define(JOB, 0);
        this.entityData.define(STRIKE, false);
    }

    public void setWorking(boolean working) {
        this.entityData.set(WORKING, working);
        // compat : "working" simple = soin
        this.entityData.set(ACTION, working ? 1 : 0);
    }

    public boolean isWorking() {
        return this.entityData.get(WORKING);
    }

    /** Definit l'action animee : 0 = aucune, 1 = soin, 2 = remplissage. */
    public void setAction(int action) {
        this.entityData.set(ACTION, action);
        this.entityData.set(WORKING, action != 0);
    }

    public int getAction() {
        return this.entityData.get(ACTION);
    }

    @Override
    public void tick() {
        super.tick();
        // Filet de securite : garantit un skin aleatoire meme si finalizeSpawn
        // n'a pas ete appele (transformation, invocation par commande, etc.)
        if (!level().isClientSide() && !skinRolled) {
            skinRolled = true;
            setSkin(this.random.nextInt(SKIN_COUNT));
            // Nom francais aleatoire si pas deja nomme
            if (!hasCustomName()) {
                String[] pool = FEMALE_SKINS.contains(getSkin()) ? FEMALE_NAMES : MALE_NAMES;
                setCustomName(net.minecraft.network.chat.Component.literal(
                        pool[this.random.nextInt(pool.length)]));
                setCustomNameVisible(true);
            }
        }
    }

    @Nullable
    public UUID getAssignedZone() {
        return assignedZone;
    }

    public void setAssignedZone(@Nullable UUID zoneId) {
        this.assignedZone = zoneId;
    }

    @Nullable
    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public void setOwnerUUID(@Nullable UUID ownerUUID) {
        this.ownerUUID = ownerUUID;
    }

    // Ne despawn jamais (c'est un PNJ pose volontairement)
    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** Clic droit sur le Soigneur : diagnostic de l'enclos (que faut-il pour 100% ?). */
    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        if (level().isClientSide()) return net.minecraft.world.InteractionResult.SUCCESS;
        if (!(level() instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return net.minecraft.world.InteractionResult.PASS;
        }

        // Sneak + main vide : changer de metier
        if (player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
            setJob(getJob() + 1);
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "message.ultimatezootaming.keeper_job_changed",
                    getName().getString(),
                    net.minecraft.network.chat.Component.translatable(
                            "job.ultimatezootaming." + jobKey(getJob()))), false);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }

        if (assignedZone == null) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "message.ultimatezootaming.keeper_no_zone"), false);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }

        com.lex3d.ultimatezootaming.zones.ZooZone zone =
                com.lex3d.ultimatezootaming.saveddata.ZooSavedData.get(serverLevel).getZone(assignedZone);
        if (zone == null) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "message.ultimatezootaming.keeper_no_zone"), false);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }

        com.lex3d.ultimatezootaming.welfare.WelfareDiagnostic.report(serverLevel, zone, player);
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (assignedZone != null) tag.putUUID("AssignedZone", assignedZone);
        if (ownerUUID != null) tag.putUUID("Owner", ownerUUID);
        tag.putInt("Skin", getSkin());
        tag.putBoolean("SkinRolled", skinRolled);
        tag.putInt("Job", getJob());
        tag.putBoolean("Strike", isOnStrike());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.assignedZone = tag.hasUUID("AssignedZone") ? tag.getUUID("AssignedZone") : null;
        this.ownerUUID = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        if (tag.contains("Skin")) this.entityData.set(SKIN, tag.getInt("Skin"));
        if (tag.contains("Job")) this.entityData.set(JOB, tag.getInt("Job"));
        if (tag.contains("Strike")) this.entityData.set(STRIKE, tag.getBoolean("Strike"));
    }

    public int getJob() { return this.entityData.get(JOB); }

    public void setJob(int job) { this.entityData.set(JOB, Math.floorMod(job, 5)); }

    public static String jobKey(int job) {
        return switch (job) {
            case 1 -> "vet";
            case 2 -> "feeder";
            case 3 -> "guard";
            case 4 -> "vendor";
            default -> "generalist";
        };
    }

    /** En greve : employe impaye, il ne travaille plus. */
    public boolean isOnStrike() { return this.entityData.get(STRIKE); }

    public void setOnStrike(boolean strike) { this.entityData.set(STRIKE, strike); }

    // ---- GeckoLib ----
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, this::animController));
    }

    private PlayState animController(AnimationState<ZooKeeperEntity> state) {
        int action = getAction();
        if (action == 2) {
            return state.setAndContinue(REFILL);
        }
        if (action == 1) {
            return state.setAndContinue(CARE);
        }
        if (state.isMoving()) {
            return state.setAndContinue(WALK);
        }
        return state.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
