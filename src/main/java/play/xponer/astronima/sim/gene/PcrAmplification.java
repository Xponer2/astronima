package play.xponer.astronima.sim.gene;

/**
 * Real PCR denaturation: a timed hold at temperature, the same real "too short / safe window /
 * too long" shape {@code sim.lab.GramStain}'s own decolorizing wash already proves
 * (design/gene-sequencer.md §0). Too short a hold and the target strand never fully separates;
 * too long and the heat-tolerant polymerase itself degrades.
 *
 * <p>Minecraft-free (rule 1): a real held duration in, a real outcome out.
 */
public final class PcrAmplification {

    public static final double MINIMUM_HOLD_SECONDS = 2.0;
    public static final double SAFE_HOLD_SECONDS = 6.0;

    public enum Result { UNDER_DENATURED, AMPLIFIED, DEGRADED }

    public static Result run(double holdSeconds) {
        if (holdSeconds < MINIMUM_HOLD_SECONDS) {
            return Result.UNDER_DENATURED;
        }
        if (holdSeconds > SAFE_HOLD_SECONDS) {
            return Result.DEGRADED;
        }
        return Result.AMPLIFIED;
    }

    private PcrAmplification() {}
}
