package com.lex3d.ultimatezootaming.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Boutique du zoo (souvenir / repas / glace / boisson). Le joueur y depose le
 * STOCK, un Vendeur (soigneur metier Vendeur) se poste derriere, et les
 * visiteurs achetent : l'emeraude part dans la Caisse du Zoo.
 */
public class ShopBlock extends BaseEntityBlock {

    /** Type de boutique : 0 souvenir, 1 repas, 2 glace, 3 boisson. */
    public enum ShopType { SOUVENIR, MEAL, ICECREAM, DRINK }

    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING =
            HorizontalDirectionalBlock.FACING;

    private static final Map<ResourceKey<Level>, Set<BlockPos>> SHOPS = new ConcurrentHashMap<>();
    private final ShopType type;

    public ShopBlock(ShopType type, Properties properties) {
        super(properties);
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public ShopType getShopType() { return type; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShopBlockEntity(pos, state);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide()) {
            SHOPS.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide() && !state.is(next.getBlock())) {
            Set<BlockPos> s = SHOPS.get(level.dimension());
            if (s != null) s.remove(pos);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof ShopBlockEntity shop)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);

        if (!held.isEmpty()) {
            if (!shop.accepts(held)) {
                player.displayClientMessage(Component.translatable(
                        "message.ultimatezootaming.shop_wrong_item"), true);
                return InteractionResult.CONSUME;
            }
            ItemStack rest = shop.insert(held.copy());
            held.shrink(held.getCount() - rest.getCount());
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_FRAME_ADD_ITEM,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, 1.2f);
        }
        player.displayClientMessage(Component.translatable(
                "message.ultimatezootaming.shop_stock", shop.countStock(),
                Component.translatable("shop.ultimatezootaming." + type.name().toLowerCase())), true);
        return InteractionResult.CONSUME;
    }

    /** La boutique la plus proche (pour le Vendeur). */
    @Nullable
    public static BlockPos nearestShop(Level level, BlockPos from, double maxDist) {
        Set<BlockPos> set = SHOPS.get(level.dimension());
        if (set == null || set.isEmpty()) return null;
        BlockPos best = null;
        double bd = maxDist * maxDist;
        for (BlockPos p : set) {
            if (!(level.getBlockState(p).getBlock() instanceof ShopBlock)) { set.remove(p); continue; }
            double d = from.distSqr(p);
            if (d < bd) { bd = d; best = p; }
        }
        return best;
    }

    /** Scan de secours apres un redemarrage. */
    @Nullable
    public static BlockPos scanForShop(Level level, BlockPos center, int radius) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, -6, -radius), center.offset(radius, 6, radius))) {
            if (level.getBlockState(p).getBlock() instanceof ShopBlock) return p.immutable();
        }
        return null;
    }
}
