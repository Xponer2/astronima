package play.xponer.astronima.sim.lab;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.pathogen.Contamination;
import play.xponer.astronima.sim.pathogen.Strain;

/** Sampling a surface, and the negative results that make it a decision. */
class SwabTest {

    private static final Strain.Source BUG = Strain.Source.COMMENSAL;

    /**
     * <strong>Anything that could hurt you is findable.</strong>
     *
     * <p>If a surface at an infectious load could come back blank, the goggles and the laboratory
     * would disagree about the same bench and the player would have no way to tell which was lying.
     */
    @Test
    void aSurfaceDirtyEnoughToInfectYouAlwaysGrowsSomething() {
        assertTrue(Swab.willGrow(Contamination.INFECTIOUS_DOSE),
                "a bench at exactly the dose came back sterile - then the instrument that says "
                        + "'dangerous' and the plate that says 'nothing here' contradict each "
                        + "other and neither can be trusted");
        assertTrue(Swab.willGrow(1.0), "a filthy bench came back sterile");
    }

    /**
     * <strong>And a nearly clean one comes back with nothing.</strong>
     *
     * <p>This is the whole point. A blank plate is the price of guessing where to sample, and it is
     * what makes finding the worst surface a skill rather than a formality. A model where every
     * swab grew something would make knowing <em>where</em> the contamination is worthless.
     */
    @Test
    void swabbingAnAlmostCleanBenchCostsYouAPlateAndTeachesYouNothing() {
        assertFalse(Swab.willGrow(0.02),
                "a trace grew a colony - then every swab is positive, a blank plate is "
                        + "impossible, and choosing where to sample stops mattering");
        assertFalse(Swab.willGrow(0), "a spotless surface grew something out of nowhere");
    }

    /**
     * <strong>Swabbing is not cleaning.</strong>
     *
     * <p>It takes a little away because it really is a transfer onto real agar. If it took most of
     * it, a player would sanitise their habitat one Petri dish at a time and the decontamination
     * station would have no reason to exist.
     */
    @Test
    void samplingASurfaceLeavesItAlmostAsDirtyAsItWas() {
        Contamination bench = new Contamination(BUG, 0.8);
        Contamination after = Swab.remaining(bench);

        assertTrue(after.load() < bench.load(), "the swab took nothing at all off the bench");
        assertTrue(after.isInfectious(),
                "one swab made an infectious bench safe - then a box of plates is a cleaning "
                        + "kit and the decon station is pointless");
    }

    /**
     * <strong>An environmental plate arrives unstreaked.</strong>
     *
     * <p>A swab is a smear, not a four-quadrant streak. Every plate off a surface therefore has to
     * be worked at the bench before it can give single colonies — which is the step that teaches
     * what a streak is <em>for</em>, on a plate the player collected themselves.
     */
    @Test
    void aSwabbedPlateStillHasToBeStreakedBeforeItIsAnyUse() {
        Culture plate = Culture.freshly("C-9", Swab.SWAB_STREAK);
        Culture grown = plate.incubated(Culture.READY_HOURS, Culture.IDEAL_K);

        assertTrue(grown.isConfluent(),
                "a smeared plate grew separable colonies - then streaking is decoration and the "
                        + "one technique the bench exists to teach can be skipped");
        assertFalse(grown.hasColonies(),
                "and there should be nothing pickable on it until it has been streaked out");
    }
}
