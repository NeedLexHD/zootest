package com.lex3d.ultimatezootaming.blocks;

import com.lex3d.ultimatezootaming.core.init.ModBlockEntities;
import com.lex3d.ultimatezootaming.core.init.ModItems;
import com.lex3d.ultimatezootaming.items.ShopProductItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Stock d'une boutique (9 slots) + vente aux visiteurs. */
public class ShopBlockEntity extends BlockEntity {

    private final NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);

    public ShopBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SHOP.get(), pos, state);
    }

    private ShopBlock.ShopType type() {
        return getBlockState().getBlock() instanceof ShopBlock s ? s.getShopType() : ShopBlock.ShopType.SOUVENIR;
    }

    /** N'accepte que les produits du bon type de boutique. */
    public boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof ShopProductItem p && p.getShopType() == type();
    }

    public ItemStack insert(ItemStack incoming) {
        if (!accepts(incoming)) return incoming;
        for (int i = 0; i < items.size() && !incoming.isEmpty(); i++) {
            ItemStack slot = items.get(i);
            if (slot.isEmpty()) {
                items.set(i, incoming.copy());
                incoming.setCount(0);
            } else if (ItemStack.isSameItemSameTags(slot, incoming)) {
                int move = Math.min(incoming.getCount(), slot.getMaxStackSize() - slot.getCount());
                slot.grow(move);
                incoming.shrink(move);
            }
        }
        setChanged();
        return incoming;
    }

    public int countStock() {
        int n = 0;
        for (ItemStack s : items) n += s.getCount();
        return n;
    }

    public boolean hasStock() { return countStock() > 0; }

    /**
     * Un visiteur achete un produit : retire 1 du stock et verse le prix dans la
     * Caisse du Zoo la plus proche. Retourne le prix encaisse (0 si echec).
     */
    public int sellOne() {
        if (level == null) return 0;
        for (int i = 0; i < items.size(); i++) {
            ItemStack slot = items.get(i);
            if (slot.isEmpty()) continue;
            int price = slot.getItem() instanceof ShopProductItem p ? p.getPrice() : 1;
            ZooVaultBlockEntity vault = ZooVaultBlock.nearestVault(level, worldPosition, 128);
            if (vault == null) vault = ZooVaultBlock.scanForVault(level, worldPosition, 32);
            if (vault == null) return 0; // pas de caisse : pas de vente
            slot.shrink(1);
            setChanged();
            vault.deposit(price);
            if (level instanceof net.minecraft.server.level.ServerLevel sl) {
                com.lex3d.ultimatezootaming.saveddata.ZooLedger.get(sl).addSales(price);
            }
            return price;
        }
        return 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
    }
}
