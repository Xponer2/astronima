package play.xponer.astronima.sim.magic;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpectrumTest {

    @Test
    void peakWavelengthMatchesTheSunsRealColour() {
        // Wien's law at 5778 K (the Sun's photosphere): lambda_max ~ 501.5 nm, green-yellow -
        // the textbook check for this formula, and the reason the Sun looks white rather than
        // any one colour: its peak sits in the middle of the visible band.
        assertEquals(501.5, Spectrum.peakWavelengthNm(ObservationTarget.SUN.temperatureK()), 0.1);
    }

    @Test
    void coldAndDarkHasNoContinuumAtAll() {
        assertTrue(Double.isInfinite(Spectrum.peakWavelengthNm(0.0)));
        assertTrue(Double.isInfinite(Spectrum.peakWavelengthNm(-5.0)));
    }

    @Test
    void theSunsRealLinesAreCapturedAtCabinPressure() {
        SortedSet<SpectralLine> captured = Spectrum.capture(
                ObservationTarget.SUN.temperatureK(), ObservationTarget.SUN.lines(), 101.325);
        assertEquals(ObservationTarget.SUN.lines(), captured);
        // Sorted by wavelength, ascending: the forbidden line would sit here too if present.
        assertEquals(SpectralLine.CALCIUM_K, captured.first(), "393.4 nm is the shortest");
        assertEquals(SpectralLine.H_ALPHA, captured.last(), "656.3 nm is the longest");
    }

    @Test
    void coldTargetsShowNothingWhateverLinesTheyCarry() {
        SortedSet<SpectralLine> captured = Spectrum.capture(
                0.0, EnumSet.allOf(SpectralLine.class), 101.325);
        assertTrue(captured.isEmpty(), "no light source means nothing to disperse");
    }

    @Test
    void aTargetWithNoLinesCapturesAnEmptySetNotNull() {
        SortedSet<SpectralLine> captured = Spectrum.capture(
                ObservationTarget.RTG_GLOW.temperatureK(), ObservationTarget.RTG_GLOW.lines(),
                101.325);
        assertTrue(captured.isEmpty());
    }

    @Test
    void theForbiddenLineNeedsABetterVacuumThanAnyLaboratory() {
        Set<SpectralLine> justTheForbiddenLine = EnumSet.of(SpectralLine.FORBIDDEN_OIII);

        // Cabin pressure, and even a fairly good technical vacuum: absent.
        assertFalse(Spectrum.capture(5000.0, justTheForbiddenLine, 101.325)
                .contains(SpectralLine.FORBIDDEN_OIII));
        assertFalse(Spectrum.capture(5000.0, justTheForbiddenLine, 0.01)
                .contains(SpectralLine.FORBIDDEN_OIII));

        // Right at the boundary and below it: present.
        assertTrue(Spectrum.capture(5000.0, justTheForbiddenLine, Spectrum.FORBIDDEN_LINE_MAX_KPA)
                .contains(SpectralLine.FORBIDDEN_OIII));
        assertTrue(Spectrum.capture(5000.0, justTheForbiddenLine, 0.0)
                .contains(SpectralLine.FORBIDDEN_OIII));
    }

    @Test
    void theForbiddenLineDoesNotHideItsNeighboursAndViceVersa() {
        // A mixed set at a middling vacuum: the ordinary lines still come through even though
        // the forbidden one does not - one line's condition must not gate any other's.
        Set<SpectralLine> mixed = EnumSet.of(SpectralLine.H_ALPHA, SpectralLine.FORBIDDEN_OIII);
        SortedSet<SpectralLine> captured = Spectrum.capture(5000.0, mixed, 50.0);
        assertTrue(captured.contains(SpectralLine.H_ALPHA));
        assertFalse(captured.contains(SpectralLine.FORBIDDEN_OIII));
    }

    // --- decode (design/astra-research-m4b.md §3/§4) ---

    @Test
    void decodeMatchesTheRightFilterAtTheShiftedPosition() {
        // Orion's real H-alpha at 656.3 nm, shifted by its own +4.0 nm: 660.3 nm.
        var result = Spectrum.decode(ObservationTarget.ORION_NEBULA, 660.3, SpectralLine.H_ALPHA);
        assertEquals(Spectrum.DecodeOutcome.MATCH, result.outcome());
        assertEquals(SpectralLine.H_ALPHA, result.matchedLine());
    }

    @Test
    void decodeRefusesTheWrongFilterOnARealPeak() {
        var result = Spectrum.decode(ObservationTarget.ORION_NEBULA, 660.3, SpectralLine.HELIUM_I);
        assertEquals(Spectrum.DecodeOutcome.WRONG_FILTER, result.outcome());
        assertNull(result.matchedLine());
    }

    @Test
    void decodeCallsEmptySpaceNoiseRegardlessOfFilter() {
        // Nowhere near any of Orion's three real (shifted) lines.
        var result = Spectrum.decode(ObservationTarget.ORION_NEBULA, 450.0, SpectralLine.H_ALPHA);
        assertEquals(Spectrum.DecodeOutcome.NOT_ABOVE_NOISE, result.outcome());
        assertNull(result.matchedLine());
    }

    @Test
    void decodeAtRestWavelengthMissesAShiftedObject() {
        // The catalogue (rest) position, un-shifted — must not match once an object has moved.
        var result = Spectrum.decode(ObservationTarget.ORION_NEBULA, 656.3, SpectralLine.H_ALPHA);
        assertEquals(Spectrum.DecodeOutcome.NOT_ABOVE_NOISE, result.outcome());
    }

    @Test
    void decodeToleranceBoundaryIsInclusiveThenExcludesJustPastIt() {
        double shifted = SpectralLine.H_ALPHA.wavelengthNm() + ObservationTarget.ORION_NEBULA.dopplerShiftNm();
        double atEdge = shifted + Spectrum.DOPPLER_MATCH_TOLERANCE_NM;
        double justPast = atEdge + 0.01;

        assertEquals(Spectrum.DecodeOutcome.MATCH,
                Spectrum.decode(ObservationTarget.ORION_NEBULA, atEdge, SpectralLine.H_ALPHA).outcome(),
                "exactly at the tolerance boundary still counts as found");
        assertEquals(Spectrum.DecodeOutcome.NOT_ABOVE_NOISE,
                Spectrum.decode(ObservationTarget.ORION_NEBULA, justPast, SpectralLine.H_ALPHA).outcome(),
                "a hair past the boundary is noise, not a wrong filter on a real peak");
    }

    /** design/astra-research.md §4a.6: the same real line, on two different objects, sitting at
     *  two different (oppositely shifted) positions — each is its own honest read, not a shared
     *  pixel a player could memorise once and reuse blindly. */
    @Test
    void sameLineIdentifiesBothSharedObjectsAtTheirOwnDifferentShiftedPositions() {
        double orionShifted = SpectralLine.H_ALPHA.wavelengthNm() + ObservationTarget.ORION_NEBULA.dopplerShiftNm();
        double helixShifted = SpectralLine.H_ALPHA.wavelengthNm() + ObservationTarget.HELIX_NEBULA.dopplerShiftNm();
        assertTrue(Math.abs(orionShifted - helixShifted) > 2 * Spectrum.DOPPLER_MATCH_TOLERANCE_NM,
                "the two objects' own shifts must actually put the shared line in different places");

        assertEquals(Spectrum.DecodeOutcome.MATCH,
                Spectrum.decode(ObservationTarget.ORION_NEBULA, orionShifted, SpectralLine.H_ALPHA).outcome());
        assertEquals(Spectrum.DecodeOutcome.MATCH,
                Spectrum.decode(ObservationTarget.HELIX_NEBULA, helixShifted, SpectralLine.H_ALPHA).outcome());
        // Orion's own shifted position is not Helix's — clicking Orion's spot on Helix must miss.
        assertEquals(Spectrum.DecodeOutcome.NOT_ABOVE_NOISE,
                Spectrum.decode(ObservationTarget.HELIX_NEBULA, orionShifted, SpectralLine.H_ALPHA).outcome());
    }

    @Test
    void aColdTargetWithNoRealLinesNeverMatchesAnything() {
        var result = Spectrum.decode(ObservationTarget.ICE_LENS, 500.0, SpectralLine.H_ALPHA);
        assertEquals(Spectrum.DecodeOutcome.NOT_ABOVE_NOISE, result.outcome());
    }

    // --- decoys (design/astra-research-m4b.md §3/§4) ---

    @Test
    void decoysAreDeterministicPerObject() {
        assertEquals(Spectrum.decoys(ObservationTarget.ORION_NEBULA),
                Spectrum.decoys(ObservationTarget.ORION_NEBULA));
    }

    @Test
    void decoyCountIsWithinTheDesignedRange() {
        for (ObservationTarget target : ObservationTarget.values()) {
            int count = Spectrum.decoys(target).size();
            assertTrue(count >= 3 && count <= 5,
                    target + " produced " + count + " decoys, expected 3..5");
        }
    }

    /** A decoy must never sit close enough to a real (shifted) line to read as one — a decoy's
     *  whole job is to be tellable apart by shape, not to become a second, unintended, ambiguous
     *  outcome (design/astra-research-m4b.md §3's rejection-sampling rule). */
    @Test
    void noDecoyEverMasqueradesAsARealLineOnAnyTarget() {
        for (ObservationTarget target : ObservationTarget.values()) {
            List<Double> realShiftedNm = new java.util.ArrayList<>();
            for (SpectralLine line : Spectrum.capture(target.temperatureK(), target.lines(), 0.0)) {
                realShiftedNm.add(line.wavelengthNm() + target.dopplerShiftNm());
            }
            for (Spectrum.NoiseBump bump : Spectrum.decoys(target)) {
                for (double realNm : realShiftedNm) {
                    assertTrue(Math.abs(realNm - bump.centerNm()) >= 2 * Spectrum.DOPPLER_MATCH_TOLERANCE_NM,
                            target + ": a decoy at " + bump.centerNm()
                                    + " nm sits too close to a real line at " + realNm + " nm");
                }
            }
        }
    }
}
