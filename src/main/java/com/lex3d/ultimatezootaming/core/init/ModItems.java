package com.lex3d.ultimatezootaming.core.init;

import com.lex3d.ultimatezootaming.UltimateZooTame;
import com.lex3d.ultimatezootaming.items.KibbleItem;
import com.lex3d.ultimatezootaming.items.OccupiedContainerItem;
import com.lex3d.ultimatezootaming.core.init.ModEntities;
import com.lex3d.ultimatezootaming.items.AnimalRemedyItem;
import com.lex3d.ultimatezootaming.items.SurveyorStaffItem;
import com.lex3d.ultimatezootaming.items.WhistleItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, UltimateZooTame.MODID);

    // ---- Les 9 Croquettes (3 Regimes x 3 Tiers) ----
    public static final RegistryObject<Item> KIBBLE_CARNIVORE_BASIQUE = registerKibble(
            "kibble_carnivore_basique", KibbleItem.Diet.CARNIVORE, KibbleItem.Tier.BASIQUE);
    public static final RegistryObject<Item> KIBBLE_CARNIVORE_SUPERIEUR = registerKibble(
            "kibble_carnivore_superieur", KibbleItem.Diet.CARNIVORE, KibbleItem.Tier.SUPERIEUR);
    public static final RegistryObject<Item> KIBBLE_CARNIVORE_APEX = registerKibble(
            "kibble_carnivore_apex", KibbleItem.Diet.CARNIVORE, KibbleItem.Tier.APEX);

    public static final RegistryObject<Item> KIBBLE_HERBIVORE_BASIQUE = registerKibble(
            "kibble_herbivore_basique", KibbleItem.Diet.HERBIVORE, KibbleItem.Tier.BASIQUE);

    public static final RegistryObject<Item> PLUSH = ITEMS.register("plush",
            () -> new com.lex3d.ultimatezootaming.items.PlushItem(new Item.Properties()));
    public static final RegistryObject<Item> ZOO_CAP = registerProduct("zoo_cap",
            com.lex3d.ultimatezootaming.blocks.ShopBlock.ShopType.SOUVENIR, 3);
    public static final RegistryObject<Item> ZOO_BADGE = registerProduct("zoo_badge",
            com.lex3d.ultimatezootaming.blocks.ShopBlock.ShopType.SOUVENIR, 2);
    public static final RegistryObject<Item> POPCORN = registerProduct("popcorn",
            com.lex3d.ultimatezootaming.blocks.ShopBlock.ShopType.MEAL, 2);
    public static final RegistryObject<Item> ICE_CREAM = registerProduct("ice_cream",
            com.lex3d.ultimatezootaming.blocks.ShopBlock.ShopType.ICECREAM, 2);
    public static final RegistryObject<Item> LEMONADE = registerProduct("lemonade",
            com.lex3d.ultimatezootaming.blocks.ShopBlock.ShopType.DRINK, 1);

    private static RegistryObject<Item> registerProduct(String name,
            com.lex3d.ultimatezootaming.blocks.ShopBlock.ShopType type, int price) {
        return ITEMS.register(name, () -> new com.lex3d.ultimatezootaming.items.ShopProductItem(
                type, price, new Item.Properties()));
    }

    public static final RegistryObject<Item> ZOO_GUIDE = ITEMS.register("zoo_guide",
            () -> new com.lex3d.ultimatezootaming.items.ZooGuideItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> FODDER = ITEMS.register("fodder",
            () -> new com.lex3d.ultimatezootaming.items.FodderItem(
                    com.lex3d.ultimatezootaming.items.KibbleItem.Diet.HERBIVORE, new Item.Properties()));

    public static final RegistryObject<Item> FODDER_MEAT = ITEMS.register("fodder_meat",
            () -> new com.lex3d.ultimatezootaming.items.FodderItem(
                    com.lex3d.ultimatezootaming.items.KibbleItem.Diet.CARNIVORE, new Item.Properties()));

    public static final RegistryObject<Item> FODDER_FISH = ITEMS.register("fodder_fish",
            () -> new com.lex3d.ultimatezootaming.items.FodderItem(
                    com.lex3d.ultimatezootaming.items.KibbleItem.Diet.PISCIVORE, new Item.Properties()));
    public static final RegistryObject<Item> KIBBLE_HERBIVORE_SUPERIEUR = registerKibble(
            "kibble_herbivore_superieur", KibbleItem.Diet.HERBIVORE, KibbleItem.Tier.SUPERIEUR);
    public static final RegistryObject<Item> KIBBLE_HERBIVORE_APEX = registerKibble(
            "kibble_herbivore_apex", KibbleItem.Diet.HERBIVORE, KibbleItem.Tier.APEX);

    public static final RegistryObject<Item> KIBBLE_PISCIVORE_BASIQUE = registerKibble(
            "kibble_piscivore_basique", KibbleItem.Diet.PISCIVORE, KibbleItem.Tier.BASIQUE);
    public static final RegistryObject<Item> KIBBLE_PISCIVORE_SUPERIEUR = registerKibble(
            "kibble_piscivore_superieur", KibbleItem.Diet.PISCIVORE, KibbleItem.Tier.SUPERIEUR);
    public static final RegistryObject<Item> KIBBLE_PISCIVORE_APEX = registerKibble(
            "kibble_piscivore_apex", KibbleItem.Diet.PISCIVORE, KibbleItem.Tier.APEX);

    // ---- Sifflet ----
    public static final RegistryObject<Item> WHISTLE = ITEMS.register("whistle",
            () -> new WhistleItem(new Item.Properties().stacksTo(1)));

    // ---- Conteneur generique (cage/filet plein) ----
    public static final RegistryObject<Item> ZOO_KEEPER_SPAWN = ITEMS.register("zoo_keeper_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.ZOO_KEEPER,
                    0x4E844A, 0x3C6E3C, new Item.Properties()));

    public static final RegistryObject<Item> ANIMAL_REMEDY = ITEMS.register("animal_remedy",
            () -> new AnimalRemedyItem(new Item.Properties()));

    public static final RegistryObject<Item> SURVEYOR_STAFF = ITEMS.register("surveyor_staff",
            () -> new SurveyorStaffItem(new Item.Properties()));

    public static final RegistryObject<Item> OCCUPIED_CONTAINER = ITEMS.register("occupied_container",
            () -> new OccupiedContainerItem(new Item.Properties()));

    private static RegistryObject<Item> registerKibble(String name, KibbleItem.Diet diet, KibbleItem.Tier tier) {
        return ITEMS.register(name, () -> new KibbleItem(diet, tier, new Item.Properties()));
    }
}
