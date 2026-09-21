package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AcousticsTest {
    @Test
    void decibelsAddLogarithmically() {
        assertEquals(58.0, Acoustics.combineDb(55, 55), 0.05, "doubling adds ~3 dB");
        assertEquals(55.0, Acoustics.combineDb(55), 1e-9);
        assertEquals(0.0, Acoustics.combineDb(), 1e-9, "silence");
        // A loud source dominates a quiet one almost completely.
        assertEquals(85.0, Acoustics.combineDb(85, 45), 0.05);
    }

    @Test
    void restThreshold() {
        assertFalse(Acoustics.blocksRest(Acoustics.combineDb(55)), "one fan is livable");
        assertTrue(Acoustics.blocksRest(Acoustics.combineDb(55, 55, 55, 55)),
                "a wall of machines is not");
    }

    @Test
    void soundFallsOffSixDbPerDoubling() {
        assertEquals(62.0, Acoustics.attenuatedDb(62, 1), 1e-9, "rated at the reference distance");
        // A doubling costs 20*log10(2) = 6.02 dB, not exactly 6.
        assertEquals(62 - 6.0206, Acoustics.attenuatedDb(62, 2), 1e-3);
        assertEquals(62 - 12.0412, Acoustics.attenuatedDb(62, 4), 1e-3);
        // Closer than the reference distance cannot amplify the source.
        assertEquals(62.0, Acoustics.attenuatedDb(62, 0.1), 1e-9);
    }

    /**
     * The bug this models: without distance falloff every machine in a connected
     * base summed at full strength, so no bunk anywhere could ever be quiet.
     */
    @Test
    void distanceMakesAQuietBunkPossible() {
        double compressorDb = 62;
        double atTheMachine = Acoustics.combineDb(Acoustics.attenuatedDb(compressorDb, 1));
        assertTrue(Acoustics.blocksRest(atTheMachine), "sleeping against the compressor fails");

        double downTheCorridor = Acoustics.combineDb(Acoustics.attenuatedDb(compressorDb, 10));
        assertFalse(Acoustics.blocksRest(downTheCorridor),
                "ten metres away should be restful, was " + downTheCorridor);

        // Even a machine room full of them is survivable at a distance.
        double roomful = Acoustics.combineDb(
                Acoustics.attenuatedDb(62, 12), Acoustics.attenuatedDb(55, 13),
                Acoustics.attenuatedDb(55, 14), Acoustics.attenuatedDb(50, 15));
        assertFalse(Acoustics.blocksRest(roomful), "was " + roomful);
    }

    // ------------------------------------------------------------ pressure carries sound

    @Test
    void fullPressureCarriesSoundAtFullVolume() {
        assertEquals(1.0, Acoustics.pressureVolumeFactor(GasMixture.EARTH_PRESSURE_KPA), 1e-9);
        // Over-pressurised (a leak into a sealed tank, say) is not louder than normal.
        assertEquals(1.0, Acoustics.pressureVolumeFactor(GasMixture.EARTH_PRESSURE_KPA * 2), 1e-9);
    }

    @Test
    void vacuumCarriesNoSound() {
        assertEquals(0.0, Acoustics.pressureVolumeFactor(0.0), 1e-9, "hard vacuum");
        assertEquals(0.0, Acoustics.pressureVolumeFactor(Acoustics.INAUDIBLE_BELOW_KPA), 1e-9,
                "the floor itself is already silent");
        // Defensive: a negative reading should never occur, but must not read as audible.
        assertEquals(0.0, Acoustics.pressureVolumeFactor(-5.0), 1e-9);
    }

    @Test
    void thinAirIsQuietAndDistant() {
        // design/presentation.md §4.1's own example: 20 kPa reads "thin and distant".
        double at20kPa = Acoustics.pressureVolumeFactor(20.0);
        assertTrue(at20kPa > 0.0 && at20kPa < 0.3,
                "20 kPa should read as noticeably attenuated, was " + at20kPa);
    }

    @Test
    void pressureInterpolatesLinearlyBetweenTheFloorAndFull() {
        double midpoint = (Acoustics.INAUDIBLE_BELOW_KPA + GasMixture.EARTH_PRESSURE_KPA) / 2.0;
        assertEquals(0.5, Acoustics.pressureVolumeFactor(midpoint), 1e-9);
    }

    @Test
    void pressureVolumeIsMonotonic() {
        double[] kPa = {0.0, 1.0, 5.0, 20.0, 50.0, 101.325, 200.0};
        for (int i = 1; i < kPa.length; i++) {
            double lower = Acoustics.pressureVolumeFactor(kPa[i - 1]);
            double higher = Acoustics.pressureVolumeFactor(kPa[i]);
            assertTrue(higher >= lower,
                    kPa[i] + " kPa (" + higher + ") should not be quieter than "
                            + kPa[i - 1] + " kPa (" + lower + ")");
        }
    }
}
