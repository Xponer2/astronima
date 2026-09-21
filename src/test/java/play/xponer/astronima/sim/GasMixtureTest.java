package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GasMixtureTest {
    private static final double ROOM_27M3 = 27.0;
    private static final double COMFORT_K = 293.0;

    @Test
    void earthAirReproducesSeaLevelPressure() {
        GasMixture air = GasMixture.earthAir(ROOM_27M3, GasMixture.EARTH_PRESSURE_KPA, COMFORT_K);
        assertEquals(GasMixture.EARTH_PRESSURE_KPA, air.pressureKPa(ROOM_27M3, COMFORT_K), 1e-9);
    }

    /**
     * design/halogens.md §32 (Part C3): the cleanroom controller's own blower injects a molar
     * amount directly, so this must share {@link GasMixture#earthAir}'s own real 21/79 split
     * rather than a second, separately-typed copy of it (rule 16).
     */
    @Test
    void earthAirMolesSharesTheRealCompositionWithEarthAir() {
        GasMixture byVolume = GasMixture.earthAir(ROOM_27M3, GasMixture.EARTH_PRESSURE_KPA, COMFORT_K);
        double totalMol = GasMixture.totalMolesFor(GasMixture.EARTH_PRESSURE_KPA, ROOM_27M3, COMFORT_K);
        GasMixture byMoles = GasMixture.earthAirMoles(totalMol);
        assertEquals(byVolume.get(Gas.OXYGEN), byMoles.get(Gas.OXYGEN), 1e-9);
        assertEquals(byVolume.get(Gas.NITROGEN), byMoles.get(Gas.NITROGEN), 1e-9);
    }

    @Test
    void earthAirMolesNeverGoesNegativeFromANegativeInput() {
        GasMixture air = GasMixture.earthAirMoles(-5.0);
        assertEquals(0.0, air.get(Gas.OXYGEN), 1e-12);
        assertEquals(0.0, air.get(Gas.NITROGEN), 1e-12);
    }

    @Test
    void earthAirOxygenPartialPressureIsBreathable() {
        GasMixture air = GasMixture.earthAir(ROOM_27M3, GasMixture.EARTH_PRESSURE_KPA, COMFORT_K);
        double ppO2 = air.partialPressureKPa(Gas.OXYGEN, ROOM_27M3, COMFORT_K);
        assertEquals(21.28, ppO2, 0.01);
        assertEquals(O2Status.NORMAL, O2Status.classify(ppO2));
    }

    @Test
    void removeIsClampedToWhatExists() {
        GasMixture mix = new GasMixture();
        mix.add(Gas.OXYGEN, 5.0);
        assertEquals(5.0, mix.remove(Gas.OXYGEN, 100.0), 1e-12);
        assertEquals(0.0, mix.get(Gas.OXYGEN), 1e-12);
    }

    @Test
    void extractFractionConservesMassAndComposition() {
        GasMixture mix = new GasMixture();
        mix.add(Gas.OXYGEN, 10.0);
        mix.add(Gas.NITROGEN, 30.0);
        GasMixture out = mix.extractFraction(0.25);
        assertEquals(2.5, out.get(Gas.OXYGEN), 1e-9);
        assertEquals(7.5, out.get(Gas.NITROGEN), 1e-9);
        assertEquals(7.5, mix.get(Gas.OXYGEN), 1e-9);
        assertEquals(22.5, mix.get(Gas.NITROGEN), 1e-9);
        assertEquals(0.25, out.fraction(Gas.OXYGEN), 1e-9);
    }

    @Test
    void negativeAmountsAreRejected() {
        GasMixture mix = new GasMixture();
        assertThrows(IllegalArgumentException.class, () -> mix.add(Gas.OXYGEN, -1));
        assertThrows(IllegalArgumentException.class, () -> mix.remove(Gas.OXYGEN, -1));
    }

    @Test
    void doublingTemperatureDoublesPressure() {
        GasMixture air = GasMixture.earthAir(ROOM_27M3, 100.0, 300.0);
        assertTrue(Math.abs(air.pressureKPa(ROOM_27M3, 600.0) - 200.0) < 1e-9);
    }
}
