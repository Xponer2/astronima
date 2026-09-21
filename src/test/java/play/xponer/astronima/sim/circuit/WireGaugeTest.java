package play.xponer.astronima.sim.circuit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The second axis of the conductor ladder, and the trade it creates.
 *
 * <p>{@code design/electrical.md} §3.2: <em>"cross-section is a property of the wire type, and it is
 * the second axis of the ladder: thicker wire costs more metal and loses less."</em> What makes
 * that a decision rather than a slider is that the three consequences move at <strong>different
 * rates</strong> — and if they ever stop doing so, the choice collapses into "always pick the
 * thickest you can afford", which is not a decision at all.
 */
class WireGaugeTest {

    /** Resistance goes as 1/A: double the copper, halve the loss. */
    @Test
    void aThickerWireResistsLessInProportionToItsArea() {
        double thin = WireGauge.SIGNAL.over(ConductorMaterial.IRON, 10)
                .resistance(ConductorMaterial.REFERENCE_K);
        double standard = WireGauge.STANDARD.over(ConductorMaterial.IRON, 10)
                .resistance(ConductorMaterial.REFERENCE_K);

        double areaRatio = WireGauge.STANDARD.squareMillimetres()
                / WireGauge.SIGNAL.squareMillimetres();
        assertEquals(areaRatio, thin / standard, areaRatio * 0.01,
                "resistance must follow rho L over A and nothing else");
    }

    /**
     * <strong>But the current it may carry does not.</strong>
     *
     * <p>Cooling is a surface, and surface goes as √A — so eight times the metal buys eight times
     * less resistance and only about three times the ampacity. That gap is the whole reason the
     * choice is interesting: you do not size a wire for one thing.
     */
    @Test
    void ampacityGrowsMuchMoreSlowlyThanArea() {
        double thin = Ampacity.limitAmps(WireGauge.SIGNAL.metre(ConductorMaterial.IRON),
                Cooling.VACUUM_AMBIENT_K, 0);
        double standard = Ampacity.limitAmps(WireGauge.STANDARD.metre(ConductorMaterial.IRON),
                Cooling.VACUUM_AMBIENT_K, 0);

        double areaRatio = WireGauge.STANDARD.squareMillimetres()
                / WireGauge.SIGNAL.squareMillimetres();
        double ampsRatio = standard / thin;
        assertTrue(ampsRatio > 1.5,
                "a thicker wire has to carry meaningfully more, and reads " + ampsRatio);
        assertTrue(ampsRatio < areaRatio * 0.6,
                "ampacity is tracking area too closely (" + ampsRatio + " against an area ratio of "
                        + areaRatio + ") - if it scaled with the metal there would be no trade");
    }

    /** And the metal goes straight up with area, which is the price of the other two. */
    @Test
    void thickerWireCostsMetalInProportionToItsArea() {
        assertEquals(WireGauge.STANDARD_PIXELS_PER_ITEM,
                WireGauge.STANDARD.pixelsPerItem(),
                "the standard gauge must still cost exactly what it always did");

        assertTrue(WireGauge.SIGNAL.pixelsPerItem() > WireGauge.STANDARD.pixelsPerItem(),
                "thin wire has to go further per item");
        assertTrue(WireGauge.BUSBAR.pixelsPerItem() < WireGauge.HEAVY.pixelsPerItem(),
                "a busbar has to be the dearest thing to lay");

        // Same metal either way: half the area, twice the length.
        assertEquals(WireGauge.STANDARD.pixelsPerItem()
                        * (WireGauge.STANDARD.squareMillimetres()
                        / WireGauge.SIGNAL.squareMillimetres()),
                WireGauge.SIGNAL.pixelsPerItem(), 1.0);
    }

    /** Nothing is ever free, however absurd. */
    @Test
    void everyGaugeCostsAtLeastSomething() {
        for (WireGauge gauge : WireGauge.values()) {
            assertTrue(gauge.pixelsPerItem() >= 1, gauge + " draws an infinite length from an item");
            assertTrue(gauge.squareMillimetres() > 0);
        }
    }

    /**
     * A run is limited by its narrowest part.
     *
     * <p>The same rule the metal already follows — <em>"a chain is its weakest link, and a player
     * who splices one pixel of iron into an aluminium bus has made an iron bus with expensive
     * ends"</em>. Spliced thin wire into a heavy trunk is a trunk with a fuse in it that nobody
     * meant to install.
     */
    @Test
    void aRunIsAsThinAsItsThinnestPart() {
        assertSame(WireGauge.SIGNAL, WireGauge.BUSBAR.thinnerOf(WireGauge.SIGNAL));
        assertSame(WireGauge.SIGNAL, WireGauge.SIGNAL.thinnerOf(WireGauge.BUSBAR));
        assertSame(WireGauge.STANDARD, WireGauge.STANDARD.thinnerOf(WireGauge.STANDARD));
    }

    /**
     * <strong>And this is what finally makes a wire overloadable.</strong>
     *
     * <p>{@code design/electrical.md} records the reason E7's burn-out was not built: a machine
     * draws 250 W, which at 48 V is 5.2 A against a 13.7 A standard-gauge rating, so nothing a
     * player could build got near its limit.
     *
     * <p><strong>Signal wire will not take one machine, and that is the design rather than a
     * trap.</strong> Writing this test the other way round — "the thinnest rung must survive one
     * machine" — is what made the decision explicit: it is called <em>signal</em> wire because a
     * control contact carries milliamps, and putting a quarter-kilowatt down half a square
     * millimetre is sizing the conductor for the wrong job. Real electricians do it and it starts
     * fires.
     *
     * <p>It is not a trap because it is instrumented at <em>both</em> ends before anything can
     * happen (rule 7): the coil's own panel quotes the rating before a metre is laid, and the
     * goggles quote it again, in this room, with the wire's temperature beside it.
     */
    @Test
    void signalWireIsForSignalsAndSaysSoInAmps() {
        double signal = Ampacity.limitAmps(WireGauge.SIGNAL.metre(ConductorMaterial.IRON),
                Cooling.VACUUM_AMBIENT_K, 0);
        double standard = Ampacity.limitAmps(WireGauge.STANDARD.metre(ConductorMaterial.IRON),
                Cooling.VACUUM_AMBIENT_K, 0);
        double oneMachine = Delivery.amps(250, Delivery.BUS_VOLTS);

        assertTrue(signal < oneMachine,
                "signal wire is rated " + signal + " A and one machine draws " + oneMachine
                        + " - if the thinnest rung in the ladder still shrugs off a machine then"
                        + " E7's hazard has nothing to bite on and the gauge is decoration");
        assertTrue(standard > oneMachine * 2,
                "the standard gauge is the machine bus and has to carry a machine with room to"
                        + " spare, or every base in the game is a fire");
        assertTrue(signal > Delivery.amps(20, Delivery.BUS_VOLTS),
                "signal wire must still comfortably carry a control contact - a rung that cannot"
                        + " do its own job is not a rung");
    }

    /** An unknown gauge off a save reads as the one everything is costed against. */
    @Test
    void anUnknownGaugeDegradesToTheStandardOne() {
        assertSame(WireGauge.STANDARD, WireGauge.byId("nonsense"));
        assertSame(WireGauge.HEAVY, WireGauge.byId("HEAVY"));
        for (WireGauge gauge : WireGauge.values()) {
            assertSame(gauge, WireGauge.byId(gauge.id()), "an id must round-trip");
        }
    }
}
