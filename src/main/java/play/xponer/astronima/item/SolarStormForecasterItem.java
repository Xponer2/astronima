package play.xponer.astronima.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import play.xponer.astronima.sim.sky.FlareSchedule;
import play.xponer.astronima.sim.sky.SkyEventOverride;

import java.util.Locale;

/**
 * Real advance notice of the next scheduled flare (design/hostile-rock-2.md §1) — the sky's own
 * visible ramp already warns once a flare is under way (design/sky.md §S5.1: "the sky becomes the
 * warning instrument"), so this instrument's whole real value is the time *before* that ramp
 * starts: real advance notice, the same real gap NOAA/NASA space-weather forecasts fill for actual
 * mission planning.
 *
 * <p>Reads {@code sim.sky.FlareSchedule.nextFlareStart} directly — the exact real schedule the sky
 * itself renders from, not a second guess at when a flare is coming.
 *
 * <p>The live readout is {@code client.SolarStormHud} while held, and a right-click prints the
 * same reading to chat as a fallback — the same shape {@code GeigerCounterItem} already
 * established.
 */
public class SolarStormForecasterItem extends Item {

    /** Must match {@code AtmosphereEvents.FLARE_SEED} / {@code AsteroidSkyRenderer.FLARE_SEED}
     *  exactly — one real flare schedule read from several places. */
    private static final long FLARE_SEED = 20260810L;

    public SolarStormForecasterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel) {
            report(serverLevel, player);
        }
        return InteractionResult.SUCCESS;
    }

    private static void report(ServerLevel level, Player player) {
        long gameTime = level.getGameTime();
        double intensity = SkyEventOverride.resolveFlareIntensity(gameTime, FLARE_SEED);
        long ticksUntilNext = FlareSchedule.nextFlareStart(gameTime, FLARE_SEED) - gameTime;

        player.sendSystemMessage(Component.translatable("astronima.solar_storm.header")
                .withStyle(ChatFormatting.GOLD));
        if (intensity > 0) {
            player.sendSystemMessage(Component.literal(
                            String.format(Locale.ROOT, "  FLARE IN PROGRESS: %.0f%%", intensity * 100))
                    .withStyle(ChatFormatting.RED));
        }
        player.sendSystemMessage(Component.literal(
                        "  next flare: " + ticksToClock(ticksUntilNext))
                .withStyle(ticksUntilNext < FlareSchedule.PERIOD_TICKS / 4
                        ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
    }

    /** Real ticks to a real mm:ss clock, at vanilla's real 20 ticks/second — the same real unit a
     *  player already reads their own furnace/potion timers in. Exposed so {@code SolarStormHud}
     *  formats the identical live countdown, not a second implementation of the same conversion. */
    public static String ticksToClock(long ticks) {
        long totalSeconds = ticks / 20;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format(Locale.ROOT, "%d:%02d", minutes, seconds);
    }
}
