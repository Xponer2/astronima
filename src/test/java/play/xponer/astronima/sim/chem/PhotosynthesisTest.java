package play.xponer.astronima.sim.chem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import play.xponer.astronima.sim.chem.Photosynthesis.Batch;

/** The algae bioreactor's own real hazard-free chemistry: does the CO2 it spends really match
 *  the O2 it makes, and does it hold rather than run on a shortfall. */
class PhotosynthesisTest {

    /** <em>"I breathe in the room while it runs - does the O2 it makes match the CO2 I gave up,
     *  or is this a black box making air from nothing?"</em> */
    @Test
    void aMatchedBatchMakesRealOxygenFromRealCo2OneToOne() {
        Batch batch = Photosynthesis.run(Photosynthesis.CO2_PER_BOTTLE_MOL);

        assertTrue(batch.ran());
        assertEquals(Photosynthesis.CO2_PER_BOTTLE_MOL, batch.co2ConsumedMol(), 1e-9);
        assertEquals(batch.co2ConsumedMol(), batch.o2ProducedMol(), 1e-9,
                "real photosynthesis is 1:1 CO2 in to O2 out");
    }

    /** <em>"I sealed it in a freshly-scrubbed room with no CO2 at all - does it still somehow
     *  make food and air, or does it wait like every other reagent-gated machine?"</em> */
    @Test
    void noCo2AtAllMeansNoBatchAtAll() {
        Batch batch = Photosynthesis.run(0);

        assertFalse(batch.ran());
        assertEquals(0, batch.co2ConsumedMol(), 1e-9);
        assertEquals(0, batch.o2ProducedMol(), 1e-9);
    }

    /** <em>"There's a little CO2 in the room, but not the full bottle's worth - does it run a
     *  partial batch, quietly making less food than it charged the player for?"</em>
     *
     * <p>No: a bottle is one real, discrete charge. Running it on a shortfall would be the
     * black-box failure the first test above exists to catch, from the other direction. */
    @Test
    void aPartialCo2SupplyRunsNoBatchRatherThanARationedOne() {
        Batch batch = Photosynthesis.run(Photosynthesis.CO2_PER_BOTTLE_MOL * 0.5);

        assertFalse(batch.ran());
        assertEquals(0, batch.co2ConsumedMol(), 1e-9);
        assertEquals(0, batch.o2ProducedMol(), 1e-9);
    }
}
