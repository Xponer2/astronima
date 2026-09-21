package play.xponer.astronima.sim.cryo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The cryocooler's own physics, independent of any block (design/cryogenics.md §1.1/§6). A
 * reversed heat engine's cost has a real floor (Carnot) and this mod declares a real fraction of
 * it, not a tuned number — every claim here is checked against a hand-derived value.
 */
class LiquefactionTest {

    /** No temperature gradient, no refrigeration needed — the honest answer is zero COP, not a
     *  divide-by-zero or a negative one. */
    @Test
    void carnotCopIsZeroWhenRoomIsAtOrBelowTheBoilingPoint() {
        assertEquals(0.0, Liquefaction.carnotCop(77.36, 77.36));
        assertEquals(0.0, Liquefaction.carnotCop(50.0, 77.36));
    }

    /** Matches the textbook Carnot formula by hand, for a normal room-temperature case. */
    @Test
    void carnotCopMatchesTheTextbookFormulaByHand() {
        double hot = 280.0;
        double cold = Cryogen.LN2.boilingPointK();
        double expected = cold / (hot - cold);
        assertEquals(expected, Liquefaction.carnotCop(hot, cold), 1e-9);
    }

    /** Gas already at its own boiling point needs no sensible-heat removal — only the latent
     *  heat of condensing it. */
    @Test
    void heatToRemoveIsPureLatentHeatWhenGasStartsAtTheBoilingPoint() {
        double heat = Liquefaction.heatToRemoveJPerMol(Cryogen.LOX, Cryogen.LOX.boilingPointK());
        assertEquals(Cryogen.LOX.latentHeatVaporizationJPerMol(), heat, 1e-6);
    }

    /** A hotter room costs strictly more sensible heat to remove before condensation can even
     *  start — never less, never the same. */
    @Test
    void heatToRemoveIncreasesWithRoomTemperature() {
        double cooler = Liquefaction.heatToRemoveJPerMol(Cryogen.LN2, 250.0);
        double hotter = Liquefaction.heatToRemoveJPerMol(Cryogen.LN2, 300.0);
        assertTrue(hotter > cooler, "a hotter room should cost more heat to remove per mole");
    }

    /** The declared electrical cost matches Carnot-floor-over-real-efficiency, hand-computed
     *  independently for a concrete room temperature rather than by re-deriving the same
     *  expression the production code uses. */
    @Test
    void electricalEnergyPerMoleMatchesTheDeclaredEfficiencyByHand() {
        double hotK = 280.0;
        Cryogen ln2 = Cryogen.LN2;
        double sensible = ln2.gasMolarHeatCapacityJPerMolK() * (hotK - ln2.boilingPointK());
        double heatToRemove = sensible + ln2.latentHeatVaporizationJPerMol();
        double carnot = ln2.boilingPointK() / (hotK - ln2.boilingPointK());
        double realCop = carnot * Liquefaction.REAL_EFFICIENCY_FRACTION;
        double expected = heatToRemove / realCop;

        assertEquals(expected, Liquefaction.electricalEnergyPerMoleJ(ln2, hotK), expected * 1e-9);
    }

    /** No temperature gradient means an infinite (never zero) cost — liquefying "for free" would
     *  be the actual exploit this guards against. */
    @Test
    void electricalEnergyIsInfiniteWithNoTemperatureGradient() {
        double perMole = Liquefaction.electricalEnergyPerMoleJ(Cryogen.LH2, Cryogen.LH2.boilingPointK());
        assertTrue(Double.isInfinite(perMole));
    }

    /** Feeding zero or negative joules liquefies nothing. */
    @Test
    void noElectricalEnergyLiquefiesNothing() {
        assertEquals(0.0, Liquefaction.molesLiquefiedFor(Cryogen.LOX, 280.0, 0.0));
        assertEquals(0.0, Liquefaction.molesLiquefiedFor(Cryogen.LOX, 280.0, -50.0));
    }

    /** An infinite per-mole cost (no gradient) must not divide out to a nonzero mole count. */
    @Test
    void moleLiquefiedIsZeroWhenThereIsNoGradientToRefrigerateAgainst() {
        double moles = Liquefaction.molesLiquefiedFor(Cryogen.LH2, Cryogen.LH2.boilingPointK(), 1e9);
        assertEquals(0.0, moles);
    }

    /** Real energy in yields real moles out, matching the inverse of the per-mole cost. */
    @Test
    void molesLiquefiedIsTheInverseOfTheElectricalCostPerMole() {
        double hotK = 290.0;
        double joules = 500_000.0;
        double perMole = Liquefaction.electricalEnergyPerMoleJ(Cryogen.LN2, hotK);
        double expectedMoles = joules / perMole;

        assertEquals(expectedMoles, Liquefaction.molesLiquefiedFor(Cryogen.LN2, hotK, joules), 1e-6);
    }

    /** The player-facing claim: a colder room liquefies more per watt, never less — both the
     *  smaller temperature drop and the better Carnot COP push the same direction. */
    @Test
    void aColderRoomLiquefiesMorePerJouleThanAWarmerOne() {
        double joules = 1_000_000.0;
        double inAWarmRoom = Liquefaction.molesLiquefiedFor(Cryogen.LN2, 300.0, joules);
        double inACoolerRoom = Liquefaction.molesLiquefiedFor(Cryogen.LN2, 200.0, joules);

        assertTrue(inACoolerRoom > inAWarmRoom,
                "a cooler room should need less energy per mole, never more");
    }
}
