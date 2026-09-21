package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The mirror aims itself now ({@code SolarRetortBlockEntity#focus()}) - {@link RetortProcess#targetK()}
 * plus {@link SolarConcentrator#focusFor} replace what a careful player used to do by hand. These are
 * the two claims that removing the dial has to keep true with nobody at the wheel any more: the
 * charge never gets cooked into its own spoil zone, and the reaction still actually finishes
 * whenever there is enough sun to.
 */
class RetortAutoFocusTest {

    private static final double[] SUNLIGHT_SWEEP = {
            0.02, 0.05, 0.1, 0.2, 0.3, 0.5, 0.7, 0.85, 1.0
    };

    /**
     * <em>"The dial is gone, so the target itself is the only safety net left."</em>
     *
     * <p>Before this, a target sitting outside the band would just have shown up as bad advice
     * on the panel - a player would notice a marker sitting on top of the spoil line and back
     * off. Now it is the machine's own aim, so the band has to hold on its own.
     */
    @Test
    void theTargetItselfSitsStrictlyInsideTheSafeBandForBothProcesses() {
        for (RetortProcess process : RetortProcess.values()) {
            assertTrue(process.targetK() > process.completeK(),
                    process + ": target " + process.targetK() + " K is not even past completion "
                            + process.completeK() + " K");
            assertTrue(process.targetK() < process.spoilK(),
                    process + ": target " + process.targetK() + " K already reaches the spoil"
                            + " ceiling " + process.spoilK() + " K - there is no margin left for"
                            + " the sun to vary at all");
        }
    }

    /**
     * <em>"I left it where I had it for the rock."</em> used to be a mistake a player could make.
     * The whole point of automating the mirror is that this sentence stops making sense: there is
     * no "where I had it" any more, only what the sun and the loaded process say right now. This
     * sweeps the sun from barely-lit to full daylight and asserts the auto-aim never overshoots.
     */
    @Test
    void theAutoAimNeverCooksEitherChargeIntoItsOwnSpoilZone() {
        for (RetortProcess process : RetortProcess.values()) {
            for (double sunlight : SUNLIGHT_SWEEP) {
                double focus = SolarConcentrator.focusFor(sunlight, process.targetK());
                double reached = SolarConcentrator.temperatureK(sunlight, focus);
                assertTrue(reached < process.spoilK(),
                        process + " at sunlight=" + sunlight + ": auto-focus reached " + reached
                                + " K, at or past the " + process.spoilK() + " K spoil ceiling -"
                                + " the one hazard this whole mechanic exists to avoid, and"
                                + " nobody is at the wheel to notice any more");
            }
        }
    }

    /** A mirror that only ever plays it safe and never finishes a batch is not automatic, it is
     * broken. Full sun has to actually clear completeK for both processes. */
    @Test
    void fullSunActuallyFinishesTheReactionForBothProcesses() {
        for (RetortProcess process : RetortProcess.values()) {
            double focus = SolarConcentrator.focusFor(1.0, process.targetK());
            double reached = SolarConcentrator.temperatureK(1.0, focus);
            assertTrue(reached >= process.completeK(),
                    process + " at full sun only reached " + reached + " K, short of the "
                            + process.completeK() + " K needed to finish - the automatic mirror"
                            + " would leave a batch stalled PARTIAL forever even with the best"
                            + " sun the game ever gives it");
        }
    }
}
