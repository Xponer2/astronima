package play.xponer.astronima.sim.chem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnaerobicDigestionTest {

    @Test
    void methaneAndCo2FractionsSumToOne() {
        assertEquals(1.0, AnaerobicDigestion.METHANE_FRACTION + AnaerobicDigestion.CO2_FRACTION, 1e-9);
    }

    /** <em>"Is this actually biogas, or did the majority gas get swapped for CO2?"</em> Real
     *  biogas is majority methane, not majority CO2. */
    @Test
    void methaneIsTheRealMajorityShare() {
        assertTrue(AnaerobicDigestion.METHANE_FRACTION > 0.5,
                "real biogas is majority methane (50-70% by volume), not majority CO2");
    }

    @Test
    void oneBatchYieldsTheNamedRealSplit() {
        AnaerobicDigestion.Batch batch = AnaerobicDigestion.run();
        assertEquals(AnaerobicDigestion.METHANE_MOL_PER_WASTE_ITEM, batch.methaneMol(), 1e-9);
        assertEquals(AnaerobicDigestion.CO2_MOL_PER_WASTE_ITEM, batch.co2Mol(), 1e-9);
        assertEquals(AnaerobicDigestion.BIOGAS_MOL_PER_WASTE_ITEM,
                batch.methaneMol() + batch.co2Mol(), 1e-9);
    }
}
