package play.xponer.astronima.sim.optics;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.magic.ObservationTarget;
import play.xponer.astronima.sim.magic.SpectralLine;
import play.xponer.astronima.sim.magic.Spectrum;

import java.util.SortedSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NamedSkyObjectsTest {

    @Test
    void lookingStraightAtItAtTimeZeroFindsIt() {
        SkyRotation.Vec3 exact = NamedSkyObjects.ORION_NEBULA.fixedDirection();
        assertEquals(NamedSkyObjects.ORION_NEBULA, NamedSkyObjects.lookedAt(exact, 0L));
    }

    @Test
    void lookingStraightAtItAfterItHasRotatedStillFindsIt() {
        // The whole point of routing this through SkyRotation rather than comparing against the
        // fixed direction directly: the object has moved by this game time, and a look direction
        // that does not account for that would miss it even while aimed exactly at it.
        long gameTime = 5000L;
        SkyRotation.Vec3 current = SkyRotation.currentDirection(
                NamedSkyObjects.ORION_NEBULA.fixedDirection(), gameTime);
        assertEquals(NamedSkyObjects.ORION_NEBULA, NamedSkyObjects.lookedAt(current, gameTime));
    }

    @Test
    void wellOutsideToleranceFindsNothing() {
        SkyRotation.Vec3 exact = NamedSkyObjects.ORION_NEBULA.fixedDirection();
        SkyRotation.Vec3 opposite = new SkyRotation.Vec3(-exact.x(), -exact.y(), -exact.z());
        assertNull(NamedSkyObjects.lookedAt(opposite, 0L));
    }

    /** Unlike {@code lookedAt}, {@code nearest} answers even when nothing is in tolerance — the
     * reticle's "getting warmer" reading needs a target to compare against at every aim, not only
     * once the player happens to already be close. */
    @Test
    void nearestFindsTheClosestPlacementEvenWellOutsideTolerance() {
        SkyRotation.Vec3 exact = NamedSkyObjects.ORION_NEBULA.fixedDirection();
        SkyRotation.Vec3 opposite = new SkyRotation.Vec3(-exact.x(), -exact.y(), -exact.z());
        assertNull(NamedSkyObjects.lookedAt(opposite, 0L), "sanity check: this is outside tolerance");
        assertEquals(NamedSkyObjects.ORION_NEBULA, NamedSkyObjects.nearest(exact, 0L));
    }

    @Test
    void justInsideToleranceFindsItJustOutsideDoesNot() {
        NamedSkyObjects.Placement placement = NamedSkyObjects.ORION_NEBULA;
        SkyRotation.Vec3 exact = placement.fixedDirection();
        // Perturb by rotating slightly about an arbitrary perpendicular-ish axis, then confirm
        // the boundary behaves as a real angular cutoff rather than some other proxy for it.
        SkyRotation.Vec3 perpendicular = new SkyRotation.Vec3(-exact.y(), exact.x(), 0.0).normalize();
        double insideAngle = Math.toRadians(placement.angularToleranceDegrees() - 0.5);
        double outsideAngle = Math.toRadians(placement.angularToleranceDegrees() + 0.5);

        SkyRotation.Vec3 justInside = SkyRotation.rotate(exact, perpendicular, insideAngle);
        SkyRotation.Vec3 justOutside = SkyRotation.rotate(exact, perpendicular, outsideAngle);

        assertEquals(placement, NamedSkyObjects.lookedAt(justInside, 0L));
        assertNull(NamedSkyObjects.lookedAt(justOutside, 0L));
    }

    /**
     * The reason this target exists at all (its own doc comment): it is the first one whose
     * line set reaches the forbidden-line threshold {@link Spectrum} modelled long before
     * anything could show it. Held against the physics directly, not just checked for presence
     * in the enum, so a future edit that drops the line from the set fails here, not silently.
     */
    @Test
    void orionNebulasForbiddenLineActuallyShowsUpInRealVacuum() {
        ObservationTarget target = NamedSkyObjects.ORION_NEBULA.target();
        SortedSet<SpectralLine> captured =
                Spectrum.capture(target.temperatureK(), target.lines(), 0.0);
        assertTrue(captured.contains(SpectralLine.FORBIDDEN_OIII),
                "0.0 kPa is real vacuum - well under the forbidden-line threshold");
        assertTrue(captured.contains(SpectralLine.H_ALPHA));
    }

    /** A reflection nebula's own real content: no forbidden line at all, since there is no
     * ionised gas here to produce one - a bare continuum source (the embedded hot stars) plus
     * whichever ordinary line stands in for their own signature. */
    @Test
    void pleiadesCarriesNoForbiddenLineUnlikeTheEmissionNebulae() {
        ObservationTarget target = NamedSkyObjects.PLEIADES.target();
        SortedSet<SpectralLine> captured =
                Spectrum.capture(target.temperatureK(), target.lines(), 0.0);
        assertTrue(captured.contains(SpectralLine.HELIUM_I));
        assertTrue(captured.stream().noneMatch(SpectralLine::forbidden),
                "a reflection nebula has no ionised gas to produce a forbidden line");
    }

    /** The Helix Nebula is the second emission-family target, the same real physics as Orion
     * (recombination plus the forbidden line) from a wholly different kind of source. */
    @Test
    void helixNebulasForbiddenLineActuallyShowsUpInRealVacuum() {
        ObservationTarget target = NamedSkyObjects.HELIX_NEBULA.target();
        SortedSet<SpectralLine> captured =
                Spectrum.capture(target.temperatureK(), target.lines(), 0.0);
        assertTrue(captured.contains(SpectralLine.FORBIDDEN_OIII));
        assertTrue(captured.contains(SpectralLine.H_ALPHA));
    }

    /** Andromeda's real content: an old-population absorption forest, the same physics as the
     * Sun's own spectrum (a galaxy's bulge is spectrally many Sun-like and cooler giants
     * superimposed), plus a real emission line the Sun does not carry - its disc's own star
     * formation - and no forbidden line, since nothing here is one tightly-ionised nearby region. */
    @Test
    void andromedaCarriesTheSunsOwnAbsorptionForestPlusRealDiscEmission() {
        ObservationTarget target = NamedSkyObjects.ANDROMEDA_GALAXY.target();
        SortedSet<SpectralLine> captured =
                Spectrum.capture(target.temperatureK(), target.lines(), 0.0);
        assertTrue(captured.contains(SpectralLine.CALCIUM_H));
        assertTrue(captured.contains(SpectralLine.CALCIUM_K));
        assertTrue(captured.contains(SpectralLine.SODIUM_D1));
        assertTrue(captured.contains(SpectralLine.H_ALPHA),
                "unlike the Sun, a galaxy's own disc really does show star-forming emission");
        assertTrue(captured.stream().noneMatch(SpectralLine::forbidden));
    }

    /** M32's real content, and its deliberate contrast with Andromeda: the identical old-star
     *  absorption suite (design/astra-research.md §3.3.1 — this is why the two pair for a claim),
     *  but with no H_ALPHA at all - a compact elliptical has essentially no cold gas left to form
     *  stars from, unlike Andromeda's own star-forming disc. */
    @Test
    void m32CarriesTheOldStarSuiteButNoStarFormingEmission() {
        ObservationTarget target = NamedSkyObjects.M32.target();
        SortedSet<SpectralLine> captured =
                Spectrum.capture(target.temperatureK(), target.lines(), 0.0);
        assertTrue(captured.contains(SpectralLine.IRON_I));
        assertTrue(captured.contains(SpectralLine.CALCIUM_H));
        assertTrue(captured.contains(SpectralLine.CALCIUM_K));
        assertTrue(captured.contains(SpectralLine.SODIUM_D1));
        assertTrue(captured.stream().noneMatch(line -> line == SpectralLine.H_ALPHA),
                "a compact elliptical with no ongoing star formation must show no Balmer emission,"
                        + " unlike Andromeda's own disc");
    }

    /** Every placement must be independently findable - not just the first one in the list,
     * which a bug in {@link NamedSkyObjects#lookedAt}'s own iteration could hide. */
    @Test
    void everyPlacementIsFindableAtItsOwnExactDirection() {
        for (NamedSkyObjects.Placement placement : NamedSkyObjects.ALL) {
            SkyRotation.Vec3 exact = placement.fixedDirection();
            assertEquals(placement, NamedSkyObjects.lookedAt(exact, 0L),
                    placement.target() + " must be found looking straight at its own direction");
        }
    }

    /** The placements must not sit so close together that aiming at one also finds
     * another - each is meant to read as a separate, individually findable object. */
    @Test
    void noTwoPlacementsAreCloserThanTheirCombinedTolerance() {
        for (NamedSkyObjects.Placement a : NamedSkyObjects.ALL) {
            for (NamedSkyObjects.Placement b : NamedSkyObjects.ALL) {
                if (a == b) {
                    continue;
                }
                double angle = SkyRotation.angleBetweenDegrees(a.fixedDirection(), b.fixedDirection());
                double combinedTolerance = a.angularToleranceDegrees() + b.angularToleranceDegrees();
                assertTrue(angle > combinedTolerance,
                        a.target() + " and " + b.target() + " are only " + angle + " degrees apart");
            }
        }
    }
}
