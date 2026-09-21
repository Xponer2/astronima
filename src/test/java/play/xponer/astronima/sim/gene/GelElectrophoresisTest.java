package play.xponer.astronima.sim.gene;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GelElectrophoresisTest {

    /** <em>"Did the formula get inverted somewhere - does a bigger fragment now travel farther
     *  than a smaller one?"</em> The real relationship itself, not just the marker's own number. */
    @Test
    void smallerFragmentsTravelFartherThanLargerOnes() {
        double small = GelElectrophoresis.travelMm(150);
        double large = GelElectrophoresis.travelMm(1500);
        assertTrue(small > large, "a real gel separates by size - smaller travels farther");
    }

    @Test
    void theMarkersOwnRealPositionReadsCorrect() {
        assertTrue(GelElectrophoresis.isMarkerBand(GelElectrophoresis.markerTravelMm()));
    }

    @Test
    void everyRealDecoyIsDistinguishableFromTheMarker() {
        double markerMm = GelElectrophoresis.markerTravelMm();
        for (int decoyBp : GelElectrophoresis.DECOY_SIZES_BP) {
            double decoyMm = GelElectrophoresis.travelMm(decoyBp);
            assertTrue(Math.abs(decoyMm - markerMm) > 3.0,
                    "a real decoy at " + decoyBp + " bp should not read as the marker");
            assertTrue(!GelElectrophoresis.isMarkerBand(decoyMm),
                    "clicking exactly on a real decoy must never be read as the marker");
        }
    }
}
