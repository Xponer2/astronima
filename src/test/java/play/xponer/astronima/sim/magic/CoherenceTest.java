package play.xponer.astronima.sim.magic;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.GasMixture;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoherenceTest {

    private static Map<Coherence.Term, Double> everyTermAtItsBestExceptVibration() {
        // Cold, no dose, shielded, vacuum, alone: every term but vibration is unbounded.
        // Vibration never is (there is no dB for "total silence"), which is the point of the
        // test this backs - see everyTermExceptVibrationAtItsBestLeavesVibrationTheOnlyLimit.
        return Coherence.breakdown(0.0, 0.0, 0.0, 0.0, 0.0, false);
    }

    @Test
    void everyTermAloneAtItsBestIsUnbounded() {
        // Vibration is deliberately the exception: 0 dB is a reference level, not silence
        // itself, so its own "best" is finite by design - covered in namedReferencePoints.
        assertTrue(Double.isInfinite(Coherence.thermalSeconds(0.0)));
        assertTrue(Double.isInfinite(Coherence.radiationSeconds(0.0)));
        assertTrue(Double.isInfinite(Coherence.fieldSeconds(0.0)));
        assertTrue(Double.isInfinite(Coherence.gasSeconds(0.0)));
        assertTrue(Double.isInfinite(Coherence.observerSeconds(false)));
    }

    @Test
    void namedReferencePoints() {
        // These are the exact numbers this class's own javadoc states - if they drift, the
        // comment above the constants is now lying about what the constants produce.
        assertEquals(1.0, Coherence.thermalSeconds(4.0), 1e-9, "4 K should give 1 s");
        assertEquals(10.0, Coherence.vibrationSeconds(0.0), 1e-9, "0 dB should give 10 s");
        assertEquals(1.0e-4, Coherence.gasSeconds(GasMixture.EARTH_PRESSURE_KPA), 1e-9,
                "cabin pressure should give 100 microseconds");
    }

    @Test
    void loudRoomDevastatesVibrationCoherence() {
        // Acoustics.REST_BLOCKED_ABOVE_DB is 60.0 - the same threshold that stops sleep.
        double at60db = Coherence.vibrationSeconds(60.0);
        assertTrue(at60db < 1.0e-4, "60 dB should already be well under cabin-pressure gas, was "
                + at60db);
    }

    @Test
    void aVacuumHasNoGasTermAtAll() {
        assertTrue(Double.isInfinite(Coherence.gasSeconds(0.0)));
        assertTrue(Coherence.gasSeconds(0.001) > Coherence.gasSeconds(GasMixture.EARTH_PRESSURE_KPA),
                "a thin trace of gas should still beat cabin pressure");
    }

    @Test
    void ratesAddSoTheWorstTermDominatesTheTotal() {
        // Everything good except one bad gas reading: the total should sit close to the gas
        // term alone, not be dragged down further by the (infinite, i.e. zero-rate) others.
        Map<Coherence.Term, Double> mostlyGood = Coherence.breakdown(
                0.0, 0.0, 0.0, 0.0, GasMixture.EARTH_PRESSURE_KPA, false);
        double total = Coherence.totalSeconds(mostlyGood);
        assertEquals(Coherence.gasSeconds(GasMixture.EARTH_PRESSURE_KPA), total, 1e-9,
                "one finite term among five infinite ones should set the total exactly");
    }

    @Test
    void twoFiniteTermsCombineToSomethingShorterThanEither() {
        Map<Coherence.Term, Double> twoBad = Coherence.breakdown(
                0.0, 0.0, 0.0, 0.0, GasMixture.EARTH_PRESSURE_KPA, false);
        double gasOnly = Coherence.totalSeconds(twoBad);

        Map<Coherence.Term, Double> alsoLoud = Coherence.breakdown(
                0.0, 60.0, 0.0, 0.0, GasMixture.EARTH_PRESSURE_KPA, false);
        double both = Coherence.totalSeconds(alsoLoud);

        assertTrue(both < gasOnly, "adding a second real limit can only shorten the total, "
                + "was " + both + " vs gas-only " + gasOnly);
    }

    @Test
    void anObserverInTheRoomClampsEverythingRegardlessOfHowGoodTheSiteIs() {
        // The best possible site on every other axis, plus a player standing in it.
        Map<Coherence.Term, Double> perfectSiteButWatched = Coherence.breakdown(
                0.0, 0.0, 0.0, 0.0, 0.0, true);
        double total = Coherence.totalSeconds(perfectSiteButWatched);
        assertEquals(1.0e-6, total, 1e-12,
                "presence alone should set the total, whatever else is true");
    }

    @Test
    void worstFirstNamesTheActualBottleneck() {
        // Gas is the only finite term, so it must be first (shortest tau) in the ordering.
        Map<Coherence.Term, Double> mostlyGood = Coherence.breakdown(
                0.0, 0.0, 0.0, 0.0, GasMixture.EARTH_PRESSURE_KPA, false);
        List<Coherence.Term> order = Coherence.worstFirst(mostlyGood);
        assertEquals(Coherence.Term.GAS, order.get(0));
        assertEquals(6, order.size(), "every term should be named, not just the bad ones");
    }

    @Test
    void everyTermExceptVibrationAtItsBestLeavesVibrationTheOnlyLimit() {
        // Not infinite: vibrationSeconds(0.0) is a real, finite reference point, because "zero
        // dB" is not "no sound" - it is the quietest level the model names at all. The total
        // with every other term unbounded has to equal that reference exactly.
        double total = Coherence.totalSeconds(everyTermAtItsBestExceptVibration());
        assertTrue(!Double.isInfinite(total),
                "vibration alone should still cap the total - there is no dB for total silence");
        assertEquals(Coherence.vibrationSeconds(0.0), total, 1e-9);
    }
}
