package play.xponer.astronima.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Lower Body Negative Pressure bag — a real, documented spaceflight countermeasure that draws
 * blood toward the legs, simulating part of what real standing gravity does to fluid
 * distribution (design/gravity-debt.md §3). Sleeping in it halts new osteopenia strain for that
 * stretch; it is real vanilla sleep repurposed exactly the way {@link SleepingBagBlock} already
 * does, not a second interaction language invented for the same real gesture (rule 2's own
 * "verify, don't reinvent" — {@code AtmosphereEvents} reads which bag a sleeping player is in by
 * the real {@code getSleepingPos()} block, not a parallel proximity check).
 *
 * <p>A real, separate device from the plain sleeping bag — same shape, different fictional
 * identity and recipe — so a player still needs the dedicated item, not any old bedding, to get
 * the real countermeasure effect.
 */
public class LbnpSleepingBagBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<LbnpSleepingBagBlock> CODEC = simpleCodec(LbnpSleepingBagBlock::new);

    private static final VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.box(
            0.0, 0.0, 0.0, 1.0, 0.1875, 1.0);

    public LbnpSleepingBagBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                  BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /**
     * Vanilla's own sleep flow, exactly as {@link SleepingBagBlock#useWithoutItem} uses it —
     * duplicating the distance/obstruction/monster-safety checks here is how they would drift
     * from the ones vanilla actually enforces.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSleeping()) {
            return InteractionResult.SUCCESS;
        }
        serverPlayer.startSleepInBed(pos).ifLeft(problem -> {
            if (problem.message() != null) {
                player.sendSystemMessage(problem.message());
            }
        });
        return InteractionResult.SUCCESS;
    }
}
