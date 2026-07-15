package com.lex3d.ultimatezootaming.ai;

import com.lex3d.ultimatezootaming.blocks.ShopBlock;
import com.lex3d.ultimatezootaming.entities.ZooKeeperEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Vendeur (metier 4) : se poste DERRIERE la boutique la plus proche et y reste. */
public class KeeperShopGoal extends Goal {

    private static final double SEARCH = 128.0;
    private final ZooKeeperEntity keeper;
    private BlockPos shop;
    private BlockPos standPos;
    private int cooldown;

    public KeeperShopGoal(ZooKeeperEntity keeper) {
        this.keeper = keeper;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (keeper.getJob() != 4 || keeper.isOnStrike()) return false;
        if (--cooldown > 0) return false;
        cooldown = 60;
        shop = ShopBlock.nearestShop(keeper.level(), keeper.blockPosition(), SEARCH);
        if (shop == null) {
            cooldown = 200;
            shop = ShopBlock.scanForShop(keeper.level(), keeper.blockPosition(), 24);
        }
        if (shop == null) return false;
        // Se poste derriere le comptoir (cote oppose a la face avant)
        var state = keeper.level().getBlockState(shop);
        Direction facing = state.hasProperty(ShopBlock.FACING) ? state.getValue(ShopBlock.FACING) : Direction.NORTH;
        standPos = shop.relative(facing.getOpposite());
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return keeper.getJob() == 4 && !keeper.isOnStrike() && shop != null;
    }

    @Override
    public void tick() {
        if (standPos == null) return;
        double d = keeper.blockPosition().distSqr(standPos);
        if (d > 2.5) {
            if (keeper.getNavigation().isDone()) {
                keeper.getNavigation().moveTo(standPos.getX() + 0.5, standPos.getY(), standPos.getZ() + 0.5, 1.0);
            }
        } else {
            keeper.getNavigation().stop();
            // Regarde vers le comptoir (donc vers les clients)
            keeper.getLookControl().setLookAt(shop.getX() + 0.5, shop.getY() + 1.0, shop.getZ() + 0.5);
        }
    }

    @Override
    public void stop() {
        shop = null;
        standPos = null;
        keeper.getNavigation().stop();
    }
}
