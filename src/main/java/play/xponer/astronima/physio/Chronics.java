package play.xponer.astronima.physio;

import net.minecraft.world.entity.player.Player;
import play.xponer.astronima.registry.ModAttachments;
import play.xponer.astronima.sim.physio.Ailment;
import play.xponer.astronima.sim.physio.Chronic;

/** Accumulating lasting damage, and the two lines it moves. */
public final class Chronics {

    public static Chronic of(Player player) {
        return player.getData(ModAttachments.CHRONIC.get()).revive();
    }

    private static void save(Player player, Chronic body) {
        player.setData(ModAttachments.CHRONIC.get(), CarriedChronic.of(body));
    }

    /**
     * One step of living.
     *
     * <p>Which insults count is deliberately narrow. Spores and low oxygen scar lungs because both
     * are things the player can see coming and can fix; marrow damage has two real causes — a
     * severe infection (the one consequence of ignoring the laboratory that should outlive the
     * illness) and severe accumulated radiation dose (design/radiation.md) — folded into one
     * boolean at the call site rather than two separate strains, since both scar the same
     * condition the same way. Anything wider would make chronic damage a background tax rather
     * than a consequence.
     */
    public static void tick(Player player, double seconds,
                            java.util.Map<Ailment, Ailment.Severity> diagnosis, boolean marrowStress,
                            boolean lowGravity, boolean lbnpCountered) {
        Chronic body = of(player);
        java.util.EnumSet<Chronic.Condition> strained = java.util.EnumSet.noneOf(Chronic.Condition.class);

        if (diagnosis.containsKey(Ailment.MOLD_SPORES) || diagnosis.containsKey(Ailment.HYPOXIA)
                || diagnosis.containsKey(Ailment.TOXIC_GAS)) {
            body.strain(Chronic.Condition.SCARRED_LUNGS, seconds);
            strained.add(Chronic.Condition.SCARRED_LUNGS);
        }
        if (marrowStress) {
            body.strain(Chronic.Condition.MARROW_DAMAGE, seconds);
            strained.add(Chronic.Condition.MARROW_DAMAGE);
        }
        if (lowGravity) {
            // The LBNP bag compensates for low gravity, it does not put the body back into real
            // standing gravity - so a countered tick earns no new strain, but it does not earn
            // real recovery either, the same real distinction design/gravity-debt.md §3 draws
            // between "halts progression" and real recovery. Excluded from rest either way: the
            // real cause is still present, whether or not it is compensated for this tick.
            if (!lbnpCountered) {
                body.strain(Chronic.Condition.OSTEOPENIA, seconds);
            }
            strained.add(Chronic.Condition.OSTEOPENIA);
        }
        // A condition straining this exact tick must not also be rested away by the same call -
        // the real bug design/gravity-debt.md §2 names now that a second, independent real cause
        // (gravity) exists alongside the room-hazard-driven ones above.
        body.rest(seconds, strained);
        save(player, body);
    }

    /** The oxygen pressure this particular body needs, which is not always the standard one. */
    public static double ppO2FloorKPa(Player player) {
        return of(player).ppO2FloorKPa(
                play.xponer.astronima.sim.HabitatStandard.BREATHABLE_PPO2_KPA);
    }

    /** What is left of the immune rate. */
    public static double immunityFactor(Player player) {
        return of(player).immunityFactor();
    }

    /** What is left of real max health - design/gravity-debt.md §2's own continuous effect. */
    public static double maxHealthFactor(Player player) {
        return of(player).maxHealthFactor();
    }

    /** A real, timed exercise session's own targeted recovery credit against accumulated
     *  osteopenia insult alone (design/gravity-debt.md §3) - the "slow" counter, an active claw-back
     *  a player has to keep doing rather than a passive shield. */
    public static void exercise(Player player, double sessionSeconds) {
        Chronic body = of(player);
        body.restCondition(Chronic.Condition.OSTEOPENIA, sessionSeconds);
        save(player, body);
    }

    private Chronics() {}
}
