package com.lex3d.ultimatezootaming.items;

import com.lex3d.ultimatezootaming.blocks.ShopBlock;
import com.lex3d.ultimatezootaming.capability.CapabilityHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * Peluche : vierge au craft, elle prend l'EMPREINTE d'une espece quand on clique
 * un animal apprivoise ("Peluche de Cochon"). Sa couleur derive de l'espece, donc
 * une seule texture couvre tous les animaux du modpack. Se vend en boutique souvenir.
 */
public class PlushItem extends ShopProductItem {

    private static final String TAG_SPECIES = "PlushSpecies";

    public PlushItem(Properties properties) {
        super(ShopBlock.ShopType.SOUVENIR, 4, properties);
    }

    /** L'espece imprimee, ou null si la peluche est vierge. */
    public static EntityType<?> getSpecies(ItemStack stack) {
        if (!stack.hasTag() || !stack.getTag().contains(TAG_SPECIES)) return null;
        ResourceLocation id = ResourceLocation.tryParse(stack.getTag().getString(TAG_SPECIES));
        return id == null ? null : ForgeRegistries.ENTITY_TYPES.getValue(id);
    }

    public static void setSpecies(ItemStack stack, EntityType<?> type) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(type);
        if (id != null) stack.getOrCreateTag().putString(TAG_SPECIES, id.toString());
    }

    /** Couleur stable derivee du nom d'enregistrement de l'espece. */
    public static int colorOf(ItemStack stack) {
        EntityType<?> type = getSpecies(stack);
        if (type == null) return 0xD8D8D8; // vierge : blanc casse
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(type);
        int h = (id == null ? 0 : id.toString().hashCode());
        // Teinte pastel : on garde des composantes claires et chaudes
        int r = 120 + Math.floorMod(h, 110);
        int g = 100 + Math.floorMod(h >> 8, 120);
        int b = 90 + Math.floorMod(h >> 16, 120);
        return (r << 16) | (g << 8) | b;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player,
                                                  LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        if (getSpecies(stack) != null) return InteractionResult.PASS; // deja imprimee
        if (!(target instanceof Animal)) return InteractionResult.PASS;

        boolean tamed = target.getCapability(CapabilityHandler.TAMING_DATA)
                .resolve().map(d -> d.isTamed()).orElse(false);
        if (!tamed) {
            player.displayClientMessage(Component.translatable(
                    "message.ultimatezootaming.plush_needs_tamed"), true);
            return InteractionResult.CONSUME;
        }

        ItemStack one = stack.split(1);
        setSpecies(one, target.getType());
        player.getInventory().placeItemBackInInventory(one);
        player.displayClientMessage(Component.translatable(
                "message.ultimatezootaming.plush_made",
                Component.translatable(target.getType().getDescriptionId())), true);
        player.level().playSound(null, player.blockPosition(),
                net.minecraft.sounds.SoundEvents.WOOL_PLACE,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.3f);
        return InteractionResult.CONSUME;
    }

    @Override
    public Component getName(ItemStack stack) {
        EntityType<?> type = getSpecies(stack);
        if (type == null) return Component.translatable("item.ultimatezootaming.plush");
        return Component.translatable("item.ultimatezootaming.plush_of",
                Component.translatable(type.getDescriptionId()));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        if (getSpecies(stack) == null) {
            tooltip.add(Component.translatable("tooltip.ultimatezootaming.plush_blank"));
        } else {
            super.appendHoverText(stack, level, tooltip, flag);
        }
    }
}
