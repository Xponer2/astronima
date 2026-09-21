package play.xponer.astronima.block.entity;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.machine.WorkState;
import play.xponer.astronima.sim.metal.CentrifugalBed;
import play.xponer.astronima.sim.metal.FluidizedBedControl;
import play.xponer.astronima.sim.metal.IlmeniteReduction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The fluidized-bed reactor's control logic: the drum speed, the regime it lands, and what that
 * costs in recovered iron. The chemistry and fluidization physics have their own tests
 * ({@code CentrifugalBedTest}, {@code IlmeniteReductionTest}); this covers the machine glue in
 * {@link FluidizedBedControl} — the 0..1 dial-to-rpm map and the {@link WorkState} the regime
 * maps to — and the fact the whole machine turns on: <em>spun too slow, you recover less because
 * the bed left the vent.</em>
 *
 * <p>{@code FluidizedBedBlockEntity#setting()} no longer takes that dial position from a player —
 * it computes {@link FluidizedBedControl#matchedDialFor} itself from whatever grind is in the
 * feed. The dial-space tests below (still real: {@code rpmFor} and the regime it produces are
 * unchanged) are joined by ones that guard the automatic policy directly.
 *
 * <p>Room hydrogen being drawn down needs a live level and is proven in
 * {@code scenario_a_fluidized_bed_must_match_the_spin_to_the_grind}.
 */
class FluidizedBedTest {

    /** A grind whose good band sits comfortably in the middle of the dial. */
    private static final double GRIND_MICRONS = 120.0;

    // ----------------------------------------------------------------- the spin dial

    /**
     * The dial spans the whole useful drum-speed range, and — crucially — the good band for a
     * grain-size feed sits in the <em>middle</em> of it, with a failure at each end. If the band
     * sat at one extreme the dial would be a formality; this pins that it does not.
     */
    @Test
    void theSpinDialBracketsTheGoodBandBetweenTwoOppositeFailures() {
        assertEquals(FluidizedBedControl.MIN_RPM, FluidizedBedControl.rpmFor(0.0), 1e-6);
        assertEquals(FluidizedBedControl.MAX_RPM, FluidizedBedControl.rpmFor(1.0), 1e-6);
        // Monotonic, so turning the dial one way only ever speeds the drum up.
        assertTrue(FluidizedBedControl.rpmFor(0.6) > FluidizedBedControl.rpmFor(0.4));

        assertEquals(CentrifugalBed.Regime.BLOWING_OUT, regimeAtDial(0.15),
                "low on the dial the drum turns too slow to pin the bed against the flow");
        assertEquals(CentrifugalBed.Regime.BOILING, regimeAtDial(0.5),
                "the middle of the dial is the good band — the whole point of a dial");
        assertEquals(CentrifugalBed.Regime.PACKED, regimeAtDial(0.85),
                "high on the dial the drum packs the bed to the wall");
    }

    /** The window slides with the grind: a finer feed must be spun faster to reach the band. */
    @Test
    void theWindowSlidesWithTheGrindSoFinerMeansFaster() {
        double coarseBandDial = firstBoilingDial(500.0);
        double fineBandDial = firstBoilingDial(30.0);
        assertTrue(fineBandDial > coarseBandDial,
                "a fine dust must be spun higher on the dial than a coarse grind to boil: "
                        + "fine=" + fineBandDial + " coarse=" + coarseBandDial);
    }

    // ------------------------------------------------------------- the automatic match

    /**
     * <em>"Trim the spin to match the grind"</em> used to be the player's job every time the
     * feed changed. It is now {@link FluidizedBedControl#matchedDialFor}'s, and this is the one
     * claim that job absolutely has to keep true: across the whole range a crusher can actually
     * produce ({@code Comminution.FINEST_MICRONS}..{@code COARSEST_MICRONS}), the dial it picks
     * must land in {@link CentrifugalBed.Regime#BOILING} — never packed, never blowing out.
     */
    @Test
    void matchedDialAlwaysLandsInTheBoilingBand() {
        double[] microns = {20.0, 35.0, 60.0, 120.0, 250.0, 500.0, 1000.0, 2000.0};
        for (double micron : microns) {
            double dial = FluidizedBedControl.matchedDialFor(micron);
            CentrifugalBed.Regime regime = CentrifugalBed.regimeAt(micron,
                    FluidizedBedControl.rpmFor(dial));
            assertEquals(CentrifugalBed.Regime.BOILING, regime,
                    "a " + micron + " um grind matched to dial " + dial + " landed in " + regime
                            + " instead of boiling - the automatic drum is not matching the feed"
                            + " it was actually given");
        }
    }

    /**
     * Not merely inside the band — centred in it. A match pinned to either edge would be one
     * dust mote of drift away from packing or blowing out, which is exactly the fragility a
     * player trimming by hand used to avoid by not parking on the line either.
     */
    @Test
    void matchedDialSitsAwayFromBothEdgesOfItsOwnBand() {
        double micron = 120.0;
        double dial = FluidizedBedControl.matchedDialFor(micron);

        double lowEdge = firstBoilingDial(micron);
        double highEdge = lastBoilingDial(micron);
        assertTrue(highEdge > lowEdge,
                "no boiling band at all at " + micron + " um - the fixture grind has to have one"
                        + " for this test to mean anything");

        double margin = Math.min(dial - lowEdge, highEdge - dial);
        double bandWidth = highEdge - lowEdge;
        assertTrue(margin > bandWidth * 0.25,
                "matched dial " + dial + " sits only " + margin + " off the nearest edge of a "
                        + bandWidth + "-wide band [" + lowEdge + ", " + highEdge + "] - that is"
                        + " pinned to an edge, not centred in the window");
    }

    // --------------------------------------------------------------- regime -> WorkState

    /**
     * The regime the player sees on the block, and the two stalls a bed has that no other machine
     * does. Mutation guard: dropping either the {@code PACKED} or the {@code BLOWING_OUT} arm of
     * the mapping — the very thing the design says the player must be able to read — turns this
     * red.
     */
    @Test
    void theRegimeIsReadableAsAWorkState() {
        WorkState running = WorkState.CREEPING; // fed, room, and turning
        // A boiling bed is just working: the run passes straight through, no special label.
        assertEquals(running,
                FluidizedBedControl.workStateFor(running, true, CentrifugalBed.Regime.BOILING));
        assertEquals(WorkState.PACKED,
                FluidizedBedControl.workStateFor(running, true, CentrifugalBed.Regime.PACKED));
        assertEquals(WorkState.BLOWING_OUT,
                FluidizedBedControl.workStateFor(running, true, CentrifugalBed.Regime.BLOWING_OUT));
        // No hydrogen is its own stall, ahead of the spin, because the remedy is a supply.
        assertEquals(WorkState.NO_REAGENT,
                FluidizedBedControl.workStateFor(running, false, CentrifugalBed.Regime.BOILING));
        // A slot stall (no feed) is reported unchanged — the spin is irrelevant with nothing in it.
        assertEquals(WorkState.STARVED,
                FluidizedBedControl.workStateFor(WorkState.STARVED, true,
                        CentrifugalBed.Regime.BLOWING_OUT));
    }

    /** Blowing out reads as a warning, never as a healthy run, even though the bar advances. */
    @Test
    void blowingOutIsAWarningNotAHealthyRun() {
        assertTrue(!WorkState.BLOWING_OUT.isWorking(),
                "a bed pouring out the vent must not colour green");
        assertTrue(!WorkState.PACKED.isWorking());
        assertTrue(!WorkState.NO_REAGENT.isWorking());
    }

    // ------------------------------------------------------ the lesson: slow spin loses the bed

    /**
     * The row the whole machine turns on: run a full batch at each of the three spins and the
     * matched one recovers nearly all the iron, the slow one only a fraction — because the bed
     * left the vent before it finished reducing — and the packed one recovers nothing.
     *
     * <p>Driven through the same two-call path the block's tick uses ({@link CentrifugalBed} →
     * {@link IlmeniteReduction}). Mutation guard: make entrainment lose nothing and the slow run
     * stops recovering strictly less than the matched one.
     */
    @Test
    void spunTooSlowRecoversLessBecauseTheBedLeftTheVent() {
        double matched = recoveredFraction(0.5);   // boiling
        double slow = recoveredFraction(0.15);      // blowing out
        double fast = recoveredFraction(0.85);      // packed

        assertTrue(matched > 0.8,
                "a matched spin should reduce nearly the whole charge, got " + matched);
        assertTrue(slow < matched,
                "spun too slow must recover strictly less than matched (the bed blows out): "
                        + "slow=" + slow + " matched=" + matched);
        assertTrue(slow > 0.0, "but a slow spin still recovers something, got " + slow);
        assertTrue(fast < 0.01,
                "a bed packed to the wall reduces essentially nothing, got " + fast);
    }

    // ------------------------------------------------------------------------- helpers

    private static CentrifugalBed.Regime regimeAtDial(double dial) {
        return CentrifugalBed.regimeAt(GRIND_MICRONS, FluidizedBedControl.rpmFor(dial));
    }

    /** The lowest dial position at which a given grind boils, sampled fine. */
    private static double firstBoilingDial(double microns) {
        for (int i = 0; i <= 1000; i++) {
            double dial = i / 1000.0;
            if (CentrifugalBed.regimeAt(microns, FluidizedBedControl.rpmFor(dial))
                    == CentrifugalBed.Regime.BOILING) {
                return dial;
            }
        }
        return Double.NaN;
    }

    /** The highest dial position at which a given grind still boils, sampled fine. */
    private static double lastBoilingDial(double microns) {
        for (int i = 1000; i >= 0; i--) {
            double dial = i / 1000.0;
            if (CentrifugalBed.regimeAt(microns, FluidizedBedControl.rpmFor(dial))
                    == CentrifugalBed.Regime.BOILING) {
                return dial;
            }
        }
        return Double.NaN;
    }

    /**
     * Iron recovered as a fraction of the charge, running a cranked-length batch at one dial
     * position — the same rate and step count the block advances at, exactly the door the player
     * uses (rule 13), minus only the room the gametest supplies.
     */
    private static double recoveredFraction(double dial) {
        double rpm = FluidizedBedControl.rpmFor(dial);
        double contact = CentrifugalBed.contactQuality(GRIND_MICRONS, rpm);
        double entrainment = CentrifugalBed.entrainmentSeverity(GRIND_MICRONS, rpm);
        double charge = FluidizedBedControl.CHARGE_ILMENITE_MOL;
        IlmeniteReduction.Charge bed = IlmeniteReduction.Charge.ofIlmenite(charge);
        // A cranked batch is 100 ticks (BATCH_WORK 400 / CRANK_RATE 4), one reduction step apiece.
        for (int i = 0; i < 100; i++) {
            bed = IlmeniteReduction.step(bed, 1e9, contact, entrainment,
                    FluidizedBedControl.STEP_RATE).charge();
        }
        return charge <= 0 ? 0 : bed.ironMol() / charge;
    }
}
