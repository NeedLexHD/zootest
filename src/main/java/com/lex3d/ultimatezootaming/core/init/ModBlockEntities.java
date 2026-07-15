package com.lex3d.ultimatezootaming.core.init;

import com.lex3d.ultimatezootaming.UltimateZooTame;
import com.lex3d.ultimatezootaming.blocks.FeederBlockEntity;
import com.lex3d.ultimatezootaming.blocks.NetTrapBlockEntity;
import com.lex3d.ultimatezootaming.blocks.TrappingCageBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, UltimateZooTame.MODID);

    public static final RegistryObject<BlockEntityType<TrappingCageBlockEntity>> TRAPPING_CAGE =
            BLOCK_ENTITIES.register("trapping_cage", () -> BlockEntityType.Builder.of(
                    TrappingCageBlockEntity::new,
                    ModBlocks.TRAPPING_CAGE_SMALL.get(),
                    ModBlocks.TRAPPING_CAGE_MEDIUM.get(),
                    ModBlocks.TRAPPING_CAGE_LARGE.get(),
                    ModBlocks.TRAPPING_CAGE_UNBREAKABLE.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<FeederBlockEntity>> FEEDER =
            BLOCK_ENTITIES.register("feeder", () -> BlockEntityType.Builder.of(
                    FeederBlockEntity::new,
                    ModBlocks.FEEDER.get(),
                    ModBlocks.FEEDER_STONE.get(),
                    ModBlocks.FEEDER_ICE.get(),
                    ModBlocks.FEEDER_SANDSTONE.get(),
                    ModBlocks.FEEDER_JUNGLE.get(),
                    ModBlocks.FEEDER_NETHER.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<com.lex3d.ultimatezootaming.blocks.KeeperLockerBlockEntity>> KEEPER_LOCKER =
            BLOCK_ENTITIES.register("keeper_locker", () -> BlockEntityType.Builder.of(
                    com.lex3d.ultimatezootaming.blocks.KeeperLockerBlockEntity::new,
                    ModBlocks.KEEPER_LOCKER.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<com.lex3d.ultimatezootaming.blocks.ZooVaultBlockEntity>> ZOO_VAULT =
            BLOCK_ENTITIES.register("zoo_vault", () -> BlockEntityType.Builder.of(
                    com.lex3d.ultimatezootaming.blocks.ZooVaultBlockEntity::new,
                    ModBlocks.ZOO_VAULT.get()).build(null));

    public static final RegistryObject<BlockEntityType<com.lex3d.ultimatezootaming.blocks.ShopBlockEntity>> SHOP =
            BLOCK_ENTITIES.register("shop", () -> BlockEntityType.Builder.of(
                    com.lex3d.ultimatezootaming.blocks.ShopBlockEntity::new,
                    ModBlocks.SHOP_SOUVENIR.get(), ModBlocks.SHOP_MEAL.get(),
                    ModBlocks.SHOP_ICECREAM.get(), ModBlocks.SHOP_DRINK.get()).build(null));

    public static final RegistryObject<BlockEntityType<NetTrapBlockEntity>> NET_TRAP =
            BLOCK_ENTITIES.register("net_trap", () -> BlockEntityType.Builder.of(
                    NetTrapBlockEntity::new,
                    ModBlocks.NET_SMALL.get(),
                    ModBlocks.NET_REINFORCED.get(),
                    ModBlocks.NET_POOL.get()
            ).build(null));
}
