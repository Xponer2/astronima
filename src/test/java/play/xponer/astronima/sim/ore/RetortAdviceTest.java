package play.xponer.astronima.sim.ore;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The retort's panel, read as the player reads it: <em>which side of the window am I on, and
 * what happens if I stay here?</em>
 *
 * <p>The machine now cooks two completely different things, so every row here is really the
 * same question twice — does the panel answer for the charge that is actually in the vessel,
 * or for the one it was built for first?
 */
class RetortAdviceTest {

    /**
     * <em>"I had it set for rock, I dropped chlorate in, and nothing on screen changed."</em>
     *
     * <p><strong>The row the whole wiring turns on.</strong> The chlorate window is a narrow
     * slice sitting <em>inside</em> the water one, so the two are not simply far apart — and
     * a dial parked where rock actually bakes dry is well past where chlorate starts throwing
     * halogen. If the panel keeps reporting the water window, it is telling the player they
     * are fine at the exact moment they are poisoning the room, which is worse than no
     * instrument at all because they will believe it.
     */
    @Test
    void theSameDialReadsDifferentlyForRockAndForChlorate() {
        // Where a player actually leaves it: the setting at which rock bakes properly, not
        // some midpoint they would have moved off. Rock is only fully dry above COMPLETE_K,
        // and that is already well past the point chlorate starts throwing halogen.
        double dialSetForWater = Dehydroxylation.COMPLETE_K + 10;

        RetortAdvice.Verdict onRock =
                RetortAdvice.read(1.0, dialSetForWater, RetortProcess.DEHYDROXYLATION);
        RetortAdvice.Verdict onChlorate =
                RetortAdvice.read(1.0, dialSetForWater, RetortProcess.CHLORATE);

        assertTrue(onRock.isGood(), "the chosen rock setting is not even a good one for rock,"
                + " so this scenario is not the mistake a player makes");
        assertNotEquals(onRock, onChlorate,
                "the panel gave the same verdict for rock and for chlorate at " + dialSetForWater
                        + " K, so loading chlorate at the rock setting looks safe");
        assertEquals(RetortAdvice.Verdict.SPOILING, onChlorate,
                "a chlorate charge at the water setting is throwing chlorine and the panel"
                        + " did not say so");
    }

    /**
     * And when it does say so, it has to say <em>what</em>. "Too hot" is true of both charges
     * and useful for neither: one costs a batch, the other costs the room.
     */
    @Test
    void theWarningNamesTheHazardOfTheChargeInTheVessel() {
        String rock = RetortAdvice.Verdict.SPOILING.advice(RetortProcess.DEHYDROXYLATION);
        String chlorate = RetortAdvice.Verdict.SPOILING.advice(RetortProcess.CHLORATE);

        assertTrue(chlorate.toLowerCase().contains("chlorine"),
                "the chlorate overshoot warning does not mention chlorine: " + chlorate);
        assertTrue(rock.toLowerCase().contains("water"),
                "the rock overshoot warning does not mention the water it traps: " + rock);
    }

    /** Hunting the window has to work: somewhere in it the panel says you got it right. */
    @Test
    void everyProcessHasASettingThatReadsAsIdeal() {
        for (RetortProcess process : RetortProcess.values()) {
            double justInside = process.completeK() + 1;
            assertTrue(RetortAdvice.read(1.0, justInside, process).isGood(),
                    process + " has no temperature that reads as being in the window - then"
                            + " the dial cannot be got right, only less wrong");
        }
    }

    /**
     * <em>"It warned me the whole time, so I stopped reading it."</em>
     *
     * <p>The approach warning has to be a slice of the window, not most of it. A fixed margin
     * in kelvin was the first draft and it ate half the chlorate band, because that band is a
     * third the width of the water one.
     */
    @Test
    void theApproachWarningNeverSwallowsMostOfTheWindow() {
        for (RetortProcess process : RetortProcess.values()) {
            double band = process.safeBandK();
            int ideal = 0;
            int steps = 200;
            for (int i = 0; i < steps; i++) {
                double t = process.completeK() + band * i / steps;
                if (RetortAdvice.read(1.0, t, process).isGood()) {
                    ideal++;
                }
            }
            assertTrue(ideal > steps / 2,
                    process + " reads as merely acceptable across " + (steps - ideal) + " of "
                            + steps + " settings inside its own window, so the warning is"
                            + " background noise");
        }
    }

    /**
     * The night case, which is neither end of the dial and needs its own answer: a mirror
     * with no sun is not a cold mirror, it is not a heater at all.
     */
    @Test
    void noSunIsReportedAsNoSunRatherThanAsTooCold() {
        for (RetortProcess process : RetortProcess.values()) {
            assertEquals(RetortAdvice.Verdict.DARK, RetortAdvice.read(0.0, 0, process));
        }
    }

    /**
     * One bar, one scale. If the track rescaled per charge, "about a third along" would mean
     * two different temperatures and the reading a player builds up over a hundred batches
     * would quietly become wrong the day they load chlorate.
     */
    @Test
    void bothWindowsArePaintedOnTheSameTemperatureScale() {
        double chlorateComplete = RetortAdvice.barFraction(RetortProcess.CHLORATE.completeK());
        double waterComplete =
                RetortAdvice.barFraction(RetortProcess.DEHYDROXYLATION.completeK());

        assertTrue(chlorateComplete < waterComplete,
                "the chlorate window does not sit visibly lower on the track than the water"
                        + " one, so the panel hides the one thing that distinguishes them");
        assertTrue(chlorateComplete > 0 && waterComplete < 1,
                "a window fell off the end of the bar");
    }
}
