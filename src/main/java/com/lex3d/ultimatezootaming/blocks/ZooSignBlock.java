package com.lex3d.ultimatezootaming.blocks;

import com.lex3d.ultimatezootaming.saveddata.ZooSavedData;
import com.lex3d.ultimatezootaming.welfare.WelfareDiagnostic;
import com.lex3d.ultimatezootaming.zones.ZooZone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Panneau d'enclos : pose-le dans (ou au bord d') un enclos, clic droit = le
 * diagnostic complet de l'enclos (le meme rapport que le soigneur), meme quand
 * le soigneur est en pause au vestiaire.
 */
public class ZooSignBlock extends HorizontalDirectionalBlock {

    private static final VoxelShape SHAPE = Block.box(2, 0, 6, 14, 16, 10);

    public ZooSignBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.PASS;

        // Trouve l'enclos qui contient (ou borde) le panneau
        for (ZooZone zone : ZooSavedData.get(serverLevel).getAllZones()) {
            if (zone.containsNear(pos)) {
                WelfareDiagnostic.report(serverLevel, zone, player);
                return InteractionResult.CONSUME;
            }
        }
        player.displayClientMessage(Component.translatable(
                "message.ultimatezootaming.sign_no_zone"), true);
        return InteractionResult.CONSUME;
    }
}
