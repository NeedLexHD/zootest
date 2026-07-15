package com.lex3d.ultimatezootaming.blocks;

import com.lex3d.ultimatezootaming.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Tresorerie du zoo. */
public class ZooVaultBlockEntity extends BlockEntity {

    private int balance = 0;

    public ZooVaultBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ZOO_VAULT.get(), pos, state);
    }

    public int getBalance() { return balance; }

    public void deposit(int amount) {
        balance += amount;
        setChanged();
    }

    /** Retire si possible, retourne false si fonds insuffisants. */
    public boolean withdraw(int amount) {
        if (balance < amount) return false;
        balance -= amount;
        setChanged();
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Balance", balance);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        balance = tag.getInt("Balance");
    }
}
