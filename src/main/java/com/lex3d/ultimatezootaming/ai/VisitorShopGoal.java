package com.lex3d.ultimatezootaming.ai;

import com.lex3d.ultimatezootaming.blocks.ShopBlock;
import com.lex3d.ultimatezootaming.blocks.ShopBlockEntity;
import com.lex3d.ultimatezootaming.entities.VisitorEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * Un visiteur content (joie >= 30) va faire un achat dans une boutique en stock.
 * L'emeraude part dans la Caisse du Zoo (gere par ShopBlockEntity.sellOne()).
 */
public class VisitorShopGoal extends Goal {

    private final VisitorEntity visitor;
    private BlockPos shop;
    private int travelTicks;
    private int cooldown;

    public VisitorShopGoal(VisitorEntity visitor) {
        this.visitor = visitor;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (visitor.isLeaving() || visitor.getJoy() < 30) return false;
        if (--cooldown > 0) return false;
        cooldown = 100;
        if (!(visitor.level() instanceof ServerLevel level)) return false;

        BlockPos p = ShopBlock.nearestShop(level, visitor.blockPosition(), 80);
        if (p == null) return false;
        if (!(level.getBlockEntity(p) instanceof ShopBlockEntity shopBe) || !shopBe.hasStock()) return false;
        shop = p;
        travelTicks = 0;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !visitor.isLeaving() && shop != null && travelTicks < 600;
    }

    @Override
    public void tick() {
        if (shop == null) return;
        double d = visitor.blockPosition().distSqr(shop);
        if (d > 4.0) {
            travelTicks++;
            if (visitor.getNavigation().isDone()) {
                visitor.getNavigation().moveTo(shop.getX() + 0.5, shop.getY(), shop.getZ() + 0.5, 1.0);
            }
            return;
        }
        visitor.getNavigation().stop();
        visitor.getLookControl().setLookAt(shop.getX() + 0.5, shop.getY() + 1.0, shop.getZ() + 0.5);
        if (visitor.level() instanceof ServerLevel level
                && level.getBlockEntity(shop) instanceof ShopBlockEntity shopBe) {
            int paid = shopBe.sellOne();
            if (paid > 0) {
                visitor.spendJoy(30);
                level.playSound(null, shop, net.minecraft.sounds.SoundEvents.VILLAGER_YES,
                        net.minecraft.sounds.SoundSource.NEUTRAL, 0.5f, 1.2f);
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                        visitor.getX(), visitor.getEyeY(), visitor.getZ(), 4, 0.3, 0.3, 0.3, 0.0);
            }
        }
        shop = null;
        cooldown = 400; // il ne rachete pas tout de suite
    }

    @Override
    public void stop() {
        shop = null;
        visitor.getNavigation().stop();
    }
}
