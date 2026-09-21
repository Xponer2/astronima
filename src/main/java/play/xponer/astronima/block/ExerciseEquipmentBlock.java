package play.xponer.astronima.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import play.xponer.astronima.physio.Chronics;
import play.xponer.astronima.registry.ModAttachments;

/**
 * Real countermeasure exercise: a real, timed session credited against accumulated osteopenia
 * insult alone (design/gravity-debt.md §3) — the "slow" counter PLAN.md names, an active claw-back
 * a player has to keep doing, not a passive shield. Real ISS crews exercise roughly two real hours
 * daily specifically to slow (not stop) bone and muscle loss; this is the same real fact, at a
 * game-pace cooldown rather than the honest 24-hour one (rule 41: named, not derived).
 *
 * <p>The cooldown lives on the player, not the block — real fatigue tires the body, not the
 * machine, so a second, different piece of equipment used back to back must not bypass it.
 */
public class ExerciseEquipmentBlock extends Block {

    /** One real session's own recovery credit, in the same real seconds {@link Chronics#exercise}
     *  spends against accumulated insult — a real, fixed amount per use, not a continuous rate. */
    public static final double SESSION_RECOVERY_SECONDS = 600.0;

    /** A game-pace stand-in for the real ~24 hours between real countermeasure sessions astronauts
     *  actually keep to — named per rule 41, not derived, since making a player wait a real day
     *  between right-clicks would make this mechanic invisible rather than merely slow. */
    public static final long COOLDOWN_GAME_TICKS = 6000L; // 5 real minutes

    public ExerciseEquipmentBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        long now = level.getGameTime();
        long last = player.getData(ModAttachments.LAST_EXERCISE_GAME_TIME.get());
        if (now - last < COOLDOWN_GAME_TICKS) {
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(
                        Component.literal("Still tired from the last session"), true);
            }
            return InteractionResult.SUCCESS;
        }
        player.setData(ModAttachments.LAST_EXERCISE_GAME_TIME.get(), now);
        Chronics.exercise(player, SESSION_RECOVERY_SECONDS);
        level.playSound(null, pos, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.6f, 1.4f);
        return InteractionResult.SUCCESS;
    }
}
