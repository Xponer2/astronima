package play.xponer.astronima.sim.metal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import play.xponer.astronima.sim.metal.CentrifugalBed.Regime;

/**
 * Spinning the bed, as the player trims the one dial and either boils it or wastes the charge.
 *
 * <p>The regime boundaries here are absolute drum speeds computed independently in Python from
 * the Wen–Yu and Haider–Levenspiel correlations — 14.9 and 142 rpm at 120 µm, 59.5 and 568 rpm
 * at 30 µm — so a constant nudged silently moves one of these assertions off its point.
 */
class CentrifugalBedTest {

    /**
     * <em>"One speed, three grinds — and it does three different things."</em>
     *
     * <p>The whole machine in one bed. At a single drum speed the coarse grind is pinned to the
     * wall, the middling grind boils, and the fine dust blows out the exhaust — because the
     * fluidization window slides with how finely the ore was crushed. The lesson is the winnowing
     * table's inverted: there is no best grind, only a grind the spin has to match.
     */
    @Test
    void oneSpeedDoesThreeThingsAcrossThreeGrinds() {
        assertEquals(Regime.PACKED, CentrifugalBed.regimeAt(500, 50),
                "coarse grain at 50 rpm should pin to the wall — its defluidize ceiling is 34 rpm");
        assertEquals(Regime.BOILING, CentrifugalBed.regimeAt(120, 50),
                "grain-size feed at 50 rpm sits in the middle of its 15–142 rpm window");
        assertEquals(Regime.BLOWING_OUT, CentrifugalBed.regimeAt(30, 50),
                "fine dust at 50 rpm blows out — it needs 60 rpm just to be pinned");
    }

    /**
     * <em>"Finer needs faster."</em>
     *
     * <p>The blow-out floor — the slowest spin that still holds the bed — rises as the grind gets
     * finer, because a lighter grain reaches terminal velocity under weaker artificial gravity. A
     * player who grinds to dust and forgets to spin up loses it.
     */
    @Test
    void finerGrindMustBeSpunFasterToStayInTheBed() {
        // At 30 rpm: coarse boils, grain-size boils, fine dust has already blown out.
        assertEquals(Regime.BOILING, CentrifugalBed.regimeAt(500, 30));
        assertEquals(Regime.BOILING, CentrifugalBed.regimeAt(120, 30));
        assertEquals(Regime.BLOWING_OUT, CentrifugalBed.regimeAt(30, 30));
    }

    /**
     * The 120 µm window from below to above, so changing the spin changes the regime — the guard
     * against artificial gravity being left out of the velocities, which would freeze the window
     * and make the machine a button.
     */
    @Test
    void theSameBedWalksThroughAllThreeRegimesAsItIsSpunUp() {
        assertEquals(Regime.BLOWING_OUT, CentrifugalBed.regimeAt(120, 10),
                "below the 14.9 rpm floor");
        assertEquals(Regime.BOILING, CentrifugalBed.regimeAt(120, 50),
                "inside the 15–142 rpm window");
        assertEquals(Regime.PACKED, CentrifugalBed.regimeAt(120, 300),
                "above the 142 rpm ceiling");
    }

    /** Artificial gravity is {@code ω²r}, and it is what every velocity below rides on. */
    @Test
    void artificialGravityIsOmegaSquaredR() {
        double rpm = 100;
        double omega = 2 * Math.PI * rpm / 60.0;
        assertEquals(omega * omega * CentrifugalBed.DRUM_RADIUS_M,
                CentrifugalBed.artificialGravity(rpm), 1e-9);
        // Spinning faster raises it, which is the whole point of substituting it for g.
        assertTrue(CentrifugalBed.artificialGravity(200) > CentrifugalBed.artificialGravity(100));
    }

    /** A window exists at every spin: terminal velocity is always above minimum fluidization. */
    @Test
    void thereIsAlwaysABandBetweenFluidizingAndBlowingOut() {
        for (double rpm : new double[] {5, 30, 100, 300}) {
            double a = CentrifugalBed.artificialGravity(rpm);
            double umf = CentrifugalBed.minFluidizationVelocity(120, a);
            double ut = CentrifugalBed.terminalVelocity(120, a);
            assertTrue(ut > umf,
                    "no window at " + rpm + " rpm: Umf=" + umf + " Ut=" + ut);
        }
    }

    /**
     * Contact is what feeds the reduction, so it must be dead when packed and full when boiling
     * well — the packed edge is where a fast-spun bed quietly stops reacting.
     */
    @Test
    void contactIsZeroWhenPackedAndFullWhenBoiling() {
        assertEquals(0.0, CentrifugalBed.contactQuality(120, 300), 1e-9,
                "a bed packed to the wall channels the gas past itself and reduces nothing");
        assertEquals(1.0, CentrifugalBed.contactQuality(120, 50), 1e-9,
                "well inside the window the bed is vigorously mixed");
    }

    /**
     * Entrainment is the cost the reduction pays for a slow spin: nothing while the bed is held,
     * but real the moment it starts blowing out.
     */
    @Test
    void entrainmentIsZeroUntilTheBedBlowsOut() {
        assertEquals(0.0, CentrifugalBed.entrainmentSeverity(120, 50), 1e-9,
                "a boiling bed loses nothing out the top");
        assertTrue(CentrifugalBed.entrainmentSeverity(120, 10) > 0,
                "below the floor the bed is leaving the vent");
    }
}
