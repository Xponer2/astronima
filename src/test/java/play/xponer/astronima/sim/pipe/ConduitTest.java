package play.xponer.astronima.sim.pipe;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Poiseuille's law, and the composition rules that let a network be made of it.
 */
class ConduitTest {

    /**
     * The exponent the whole system is built on. Doubling the radius must give sixteen
     * times the flow — not twice, not four times.
     */
    @Test
    void flowGoesAsTheFourthPowerOfRadius() {
        double narrow = Conduit.conductance(0.02, 1.0);
        double wide = Conduit.conductance(0.04, 1.0);
        assertEquals(16.0, wide / narrow, 1e-6,
                "doubling radius must give 16x the flow, or Poiseuille is not modelled");
    }

    /** Length is only linear, which is what makes a long wide run beat a short narrow one. */
    @Test
    void flowIsInverselyProportionalToLength() {
        double shortRun = Conduit.conductance(0.05, 1.0);
        double longRun = Conduit.conductance(0.05, 4.0);
        assertEquals(4.0, shortRun / longRun, 1e-6);
    }

    /** And that trade has to actually come out the way the design claims. */
    @Test
    void aLongWideRunBeatsAShortNarrowOne() {
        double longWide = Conduit.conductance(0.05, 20.0);
        double shortNarrow = Conduit.conductance(0.02, 1.0);
        assertTrue(longWide > shortNarrow,
                "twenty metres of wide pipe should still beat one metre of narrow: "
                        + longWide + " vs " + shortNarrow);
    }

    @Test
    void aPipeWithNoBorePassesNothing() {
        assertEquals(0.0, Conduit.conductance(0, 1.0), 1e-12);
        assertEquals(0.0, Conduit.conductance(0.05, 0), 1e-12);
        assertEquals(0.0, Conduit.conductance(-1, 1.0), 1e-12);
    }

    // ------------------------------------------------------------- composition

    /**
     * Series composition against a hand-computed value: two equal conductances in
     * series give half of one.
     */
    @Test
    void twoEqualRunsInSeriesGiveHalfTheConductance() {
        double one = Conduit.conductance(0.05, 1.0);
        assertEquals(one / 2, Conduit.inSeries(one, one), one * 1e-9);
    }

    /** And a long run is the same as its segments in series. */
    @Test
    void seriesCompositionAgreesWithASingleLongerPipe() {
        double segment = Conduit.conductance(0.05, 1.0);
        double composed = Conduit.inSeries(Conduit.inSeries(segment, segment), segment);
        double direct = Conduit.conductance(0.05, 3.0);
        assertEquals(direct, composed, direct * 1e-9,
                "three one-metre pipes in series must equal one three-metre pipe");
    }

    /** A blockage anywhere throttles the whole run, like a kinked hose. */
    @Test
    void aBlockageAnywhereBlocksTheRun() {
        assertEquals(0.0, Conduit.inSeries(Conduit.conductance(0.05, 1.0), 0), 1e-12);
    }

    /** Parallel routes add, which is why two thin pipes can replace one thicker one. */
    @Test
    void parallelRoutesAdd() {
        double one = Conduit.conductance(0.03, 2.0);
        assertEquals(one * 2, Conduit.inParallel(one, one), one * 1e-9);
    }

    /**
     * But not efficiently: because of r⁴, replacing one pipe with two of half the
     * radius costs you seven eighths of the flow. Worth asserting because it is the
     * counterintuitive consequence players will run into.
     */
    @Test
    void twoHalfWidthPipesAreFarWorseThanOneFullWidthPipe() {
        double full = Conduit.conductance(0.04, 1.0);
        double twoHalves = Conduit.inParallel(
                Conduit.conductance(0.02, 1.0), Conduit.conductance(0.02, 1.0));
        assertEquals(8.0, full / twoHalves, 1e-6,
                "two half-radius pipes should carry an eighth of one full-radius pipe");
    }

    // --------------------------------------------------------------- block runs

    @Test
    void longerBlockRunsConductLess() {
        assertTrue(Conduit.ofBlocks(1) > Conduit.ofBlocks(10));
    }

    /** A zero or negative run is still one block, not a division by zero. */
    @Test
    void aDegenerateRunIsStillOneBlock() {
        assertEquals(Conduit.ofBlocks(1), Conduit.ofBlocks(0), 1e-12);
        assertEquals(Conduit.ofBlocks(1), Conduit.ofBlocks(-5), 1e-12);
    }

    // -------------------------------------------------------------- relaxation

    /** The relaxation fraction must stay in range whatever it is handed. */
    @Test
    void relaxationNeverOvershoots() {
        double huge = Conduit.conductance(1.0, 0.01);
        assertTrue(Conduit.relaxationPerSecond(huge, 0.001) <= 1.0,
                "a fraction above 1 would overshoot equilibrium");
        assertEquals(0.0, Conduit.relaxationPerSecond(0, 10), 1e-12);
        assertEquals(0.0, Conduit.relaxationPerSecond(10, 0), 1e-12);
    }

    /** A bigger volume takes proportionally longer to fill through the same pipe. */
    @Test
    void biggerVolumesRelaxMoreSlowly() {
        double conductance = Conduit.conductance(0.005, 50.0);
        double small = Conduit.relaxationPerSecond(conductance, 10);
        double large = Conduit.relaxationPerSecond(conductance, 40);
        assertEquals(4.0, small / large, 1e-9);
    }
}
