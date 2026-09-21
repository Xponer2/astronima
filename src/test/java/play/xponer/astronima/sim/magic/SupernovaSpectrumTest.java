package play.xponer.astronima.sim.magic;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.sky.SupernovaSchedule;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupernovaSpectrumTest {

    @Test
    void temperatureStartsAtTheRealBreakoutValue() {
        assertEquals(SupernovaSpectrum.BREAKOUT_TEMPERATURE_K, SupernovaSpectrum.temperatureKAt(0), 1.0e-9);
    }

    @Test
    void temperatureReachesThePlateauValueByTheEndOfTheRamp() {
        assertEquals(SupernovaSpectrum.PLATEAU_TEMPERATURE_K,
                SupernovaSpectrum.temperatureKAt(SupernovaSchedule.RAMP_TICKS), 1.0e-6);
    }

    @Test
    void temperatureReachesTheNebularValueByTheEndOfTheHold() {
        assertEquals(SupernovaSpectrum.NEBULAR_TEMPERATURE_K,
                SupernovaSpectrum.temperatureKAt(SupernovaSchedule.RAMP_TICKS + SupernovaSchedule.HOLD_TICKS),
                1.0e-6);
    }

    @Test
    void temperatureStaysAtTheNebularValueThroughoutTheDecline() {
        long midDecay = SupernovaSchedule.RAMP_TICKS + SupernovaSchedule.HOLD_TICKS + SupernovaSchedule.DECAY_TICKS / 2;
        assertEquals(SupernovaSpectrum.NEBULAR_TEMPERATURE_K, SupernovaSpectrum.temperatureKAt(midDecay), 1.0e-9);
    }

    @Test
    void temperatureNeverRisesAcrossTheWholeEvent() {
        double previous = Double.POSITIVE_INFINITY;
        long total = SupernovaSchedule.DURATION_TICKS;
        for (long elapsed = 0; elapsed < total; elapsed += 37_000) {
            double current = SupernovaSpectrum.temperatureKAt(elapsed);
            assertTrue(current <= previous + 1.0e-9,
                    "temperature rose from " + previous + " to " + current + " at elapsed=" + elapsed);
            previous = current;
        }
    }

    @Test
    void noLinesAreVisibleDuringTheHotFeaturelessBreakout() {
        assertTrue(SupernovaSpectrum.linesAt(0).isEmpty());
        assertTrue(SupernovaSpectrum.linesAt(SupernovaSchedule.RAMP_TICKS - 1).isEmpty());
    }

    @Test
    void plateauLinesAppearOnceTheRampEnds() {
        Set<SpectralLine> lines = SupernovaSpectrum.linesAt(SupernovaSchedule.RAMP_TICKS);
        assertTrue(lines.contains(SpectralLine.H_ALPHA));
        assertTrue(lines.contains(SpectralLine.HELIUM_I));
        assertTrue(lines.contains(SpectralLine.CALCIUM_H));
        assertTrue(lines.contains(SpectralLine.CALCIUM_K));
        assertFalse(lines.contains(SpectralLine.FORBIDDEN_OIII), "the nebular line must not appear this early");
    }

    @Test
    void theForbiddenLineOnlyAppearsOnceTheNebularPhaseBegins() {
        long justBeforeDecay = SupernovaSchedule.RAMP_TICKS + SupernovaSchedule.HOLD_TICKS - 1;
        long justAfterDecayBegins = SupernovaSchedule.RAMP_TICKS + SupernovaSchedule.HOLD_TICKS;
        assertFalse(SupernovaSpectrum.linesAt(justBeforeDecay).contains(SpectralLine.FORBIDDEN_OIII));
        assertTrue(SupernovaSpectrum.linesAt(justAfterDecayBegins).contains(SpectralLine.FORBIDDEN_OIII));
    }

    @Test
    void nebularPhaseKeepsThePlateauLinesToo() {
        long midDecay = SupernovaSchedule.RAMP_TICKS + SupernovaSchedule.HOLD_TICKS + SupernovaSchedule.DECAY_TICKS / 2;
        Set<SpectralLine> lines = SupernovaSpectrum.linesAt(midDecay);
        assertTrue(lines.contains(SpectralLine.H_ALPHA));
        assertTrue(lines.contains(SpectralLine.FORBIDDEN_OIII));
    }
}
