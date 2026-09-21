package play.xponer.astronima.sim.metal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VacuumChamberTest {
    @Test
    void pumpingRemovesAFractionRatherThanAnAmount() {
        double fromHigh = VacuumChamber.HABITAT_PRESSURE_KPA
                - VacuumChamber.pump(VacuumChamber.HABITAT_PRESSURE_KPA);
        double fromLow = 10.0 - VacuumChamber.pump(10.0);

        assertTrue(fromHigh > fromLow * 5,
                "a displacement pump takes a fixed volume, so it removes far more "
                        + "gas per stroke when there is more of it");
    }

    /** No pump reaches zero, and the weld threshold is a pressure rather than nothing. */
    @Test
    void pumpingApproachesButNeverReachesVacuum() {
        double pressure = VacuumChamber.HABITAT_PRESSURE_KPA;
        for (int stroke = 0; stroke < 200; stroke++) {
            pressure = VacuumChamber.pump(pressure);
        }
        assertTrue(pressure >= 0, "pressure must never go negative");
        assertTrue(pressure < VacuumChamber.WELD_PRESSURE_KPA,
                "but it must comfortably clear the welding threshold");
    }

    /**
     * The number the whole design turns on: pumping down from a habitat is real work,
     * and doing it where the air already is not is free.
     */
    @Test
    void aVacuumTunnelNeedsNoPumpingAndAHabitatNeedsSome() {
        assertEquals(0, VacuumChamber.strokesToWeld(0.0),
                "a chamber already in vacuum is ready immediately");
        assertEquals(0, VacuumChamber.strokesToWeld(VacuumChamber.WELD_PRESSURE_KPA));

        int fromHabitat = VacuumChamber.strokesToWeld(VacuumChamber.HABITAT_PRESSURE_KPA);
        assertTrue(fromHabitat > 10 && fromHabitat < 60,
                "pumping down a habitat should be a real chore but not a punishment, got "
                        + fromHabitat);
    }

    /** Working somewhere thin has to be worth it, or the choice is decorative. */
    @Test
    void thinnerAirIsMeaningfullyCheaperToPump() {
        int habitat = VacuumChamber.strokesToWeld(VacuumChamber.HABITAT_PRESSURE_KPA);
        int thin = VacuumChamber.strokesToWeld(5.0);
        assertTrue(thin * 2 < habitat,
                "a low-pressure workshop should roughly halve the pumping or better");
    }

    @Test
    void weldingNeedsTheChamberBelowThreshold() {
        assertTrue(VacuumChamber.canWeld(0.0));
        assertTrue(VacuumChamber.canWeld(VacuumChamber.WELD_PRESSURE_KPA));
        assertFalse(VacuumChamber.canWeld(VacuumChamber.WELD_PRESSURE_KPA + 0.1));
        assertFalse(VacuumChamber.canWeld(VacuumChamber.HABITAT_PRESSURE_KPA));
    }

    // -------------------------------------------------------------------- leaking

    @Test
    void aSealedChamberCreepsBackTowardTheRoom() {
        double chamber = 0.0;
        for (int second = 0; second < 60; second++) {
            chamber = VacuumChamber.leak(chamber, VacuumChamber.HABITAT_PRESSURE_KPA, 1.0);
        }
        assertTrue(chamber > VacuumChamber.WELD_PRESSURE_KPA,
                "an abandoned chamber should lose its vacuum, got " + chamber);
        assertTrue(chamber < VacuumChamber.HABITAT_PRESSURE_KPA,
                "but not instantly equalise");
    }

    /**
     * A forge standing in vacuum never needs pumping and never loses its chamber,
     * because there is nothing outside to leak in. That is the reward for siting it
     * well, and it falls out of the physics rather than being a special case.
     */
    @Test
    void aChamberInVacuumStaysEvacuatedForever() {
        double chamber = 0.0;
        for (int second = 0; second < 600; second++) {
            chamber = VacuumChamber.leak(chamber, 0.0, 1.0);
        }
        assertTrue(VacuumChamber.canWeld(chamber),
                "nothing outside means nothing to leak in");
    }

    @Test
    void leakingNeverOvershootsTheRoom() {
        double chamber = VacuumChamber.leak(90.0, 100.0, 1000.0);
        assertTrue(chamber <= 100.0, "a chamber cannot end up above the room around it");
    }

    @Test
    void aChamberAboveTheRoomSettlesToIt() {
        assertEquals(10.0, VacuumChamber.leak(50.0, 10.0, 1.0), 1e-9,
                "a chamber holding more than the room simply vents to it");
    }

    // ------------------------------------------------------------------- the gauge

    @Test
    void theGaugeReadsFullAtVacuumAndEmptyAtHabitat() {
        assertEquals(1f, VacuumChamber.evacuation(0.0), 1e-6);
        assertEquals(0f, VacuumChamber.evacuation(VacuumChamber.HABITAT_PRESSURE_KPA), 1e-6);
        assertTrue(VacuumChamber.evacuation(50.0) > 0.4f
                && VacuumChamber.evacuation(50.0) < 0.6f);
    }
}
