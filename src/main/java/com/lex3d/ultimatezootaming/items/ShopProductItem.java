package com.lex3d.ultimatezootaming.items;

import com.lex3d.ultimatezootaming.blocks.ShopBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Produit vendu en boutique : type de boutique + prix en emeraudes. */
public class ShopProductItem extends Item {

    private final ShopBlock.ShopType shopType;
    private final int price;

    public ShopProductItem(ShopBlock.ShopType shopType, int price, Properties properties) {
        super(properties);
        this.shopType = shopType;
        this.price = price;
    }

    public ShopBlock.ShopType getShopType() { return shopType; }

    public int getPrice() { return price; }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ultimatezootaming.product_price", price));
        tooltip.add(Component.translatable("tooltip.ultimatezootaming.product_shop",
                Component.translatable("shop.ultimatezootaming." + shopType.name().toLowerCase())));
    }
}
