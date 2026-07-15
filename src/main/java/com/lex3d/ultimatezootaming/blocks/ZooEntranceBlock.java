package com.lex3d.ultimatezootaming.blocks;

import com.lex3d.ultimatezootaming.welfare.ZooScore;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Entree du Zoo : point d'arrivee et de depart des visiteurs. Pose-la au bout de
 * ton allee principale. Clic droit = infos (note du zoo, prix du billet, affluence).
 */
public class ZooEntranceBlock extends Block {

    private static final Map<ResourceKey<Level>, Set<BlockPos>> ENTRANCES = new ConcurrentHashMap<>();

    public ZooEntranceBlock(Properties properties) { super(properties); }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide()) {
            ENTRANCES.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide() && !state.is(next.getBlock())) {
            Set<BlockPos> s = ENTRANCES.get(level.dimension());
            if (s != null) s.remove(pos);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.PASS;
        int score = ZooScore.compute(serverLevel);
        int visitors = serverLevel.getEntitiesOfClass(
                com.lex3d.ultimatezootaming.entities.VisitorEntity.class,
                new net.minecraft.world.phys.AABB(pos).inflate(200)).size();
        player.displayClientMessage(Component.translatable(
                "message.ultimatezootaming.entrance_info", score,
                ZooScore.ticketPrice(score), visitors), false);
        return InteractionResult.CONSUME;
    }

    /** Toutes les entrees d'un monde (pour le spawn des visiteurs). */
    public static Set<BlockPos> entrancesIn(Level level) {
        Set<BlockPos> set = ENTRANCES.get(level.dimension());
        if (set == null) return Set.of();
        set.removeIf(p -> !(level.getBlockState(p).getBlock() instanceof ZooEntranceBlock));
        return set;
    }

    /** Enregistre une entree trouvee au chargement (scan de secours). */
    public static void remember(Level level, BlockPos pos) {
        ENTRANCES.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
    }
}
