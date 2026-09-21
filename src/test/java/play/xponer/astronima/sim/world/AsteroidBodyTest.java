package play.xponer.astronima.sim.world;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static play.xponer.astronima.sim.world.AsteroidBody.CENTRE_Y;
import static play.xponer.astronima.sim.world.AsteroidBody.EQUATORIAL_RADIUS;
import static play.xponer.astronima.sim.world.AsteroidBody.POLAR_RADIUS;

/**
 * Plan (rule 12): {@code design/asteroid-body-b1.md} §4. The arithmetic half of that leaf's test
 * plan — pure geometry, no world needed. The other half — that real generated chunks show no
 * terrain past the rim and that ore actually gets richer toward the centre — needs a bootstrapped
 * {@code ChunkGenerator}, which nothing in this codebase does yet from a plain JUnit test; that
 * half is a named gap, checked by hand until it has its own harness, not silently skipped.
 *
 * <p><strong>{@link AsteroidBody} is direction-agnostic by construction</strong>: every function
 * here takes a scalar {@code r}, already reduced from {@code (x, z)}. That is deliberate — it is
 * what makes the eight-direction mutation named in the leaf plan ("the radial term written
 * against {@code x} alone") a bug that can only live in the caller's {@code Math.hypot(x, z)}
 * call, never in this class. {@link #hypotCollapsesDirectionToOneNumber()} pins that contract
 * directly rather than leaving it implicit.
 */
class AsteroidBodyTest {

    private static final double TOLERANCE = 1.0e-9;

    @Nested
    class HalfHeightAndTheRim {

        @Test
        void atTheCentreHalfHeightIsThePolarRadius() {
            assertEquals(POLAR_RADIUS, AsteroidBody.halfHeight(0), TOLERANCE,
                    "r=0 is the spin axis: the body's full polar radius, unshortened");
        }

        @Test
        void atTheEquatorialRadiusHalfHeightIsExactlyZero() {
            assertEquals(0.0, AsteroidBody.halfHeight(EQUATORIAL_RADIUS), TOLERANCE,
                    "the rim itself has zero thickness — floor and surface coincide there");
        }

        @Test
        void pastTheRimHalfHeightStaysZeroRatherThanGoingNegative() {
            // The mutation this guards against: dropping the ratio >= 1.0 clamp lets
            // sqrt(1 - ratio^2) go complex (NaN in double arithmetic) for r > R. A NaN
            // half-height would make every downstream comparison silently false, not throw -
            // which is worse than being wrong loudly.
            assertEquals(0.0, AsteroidBody.halfHeight(EQUATORIAL_RADIUS + 1), TOLERANCE);
            assertEquals(0.0, AsteroidBody.halfHeight(2 * (double) EQUATORIAL_RADIUS), TOLERANCE);
            assertFalse(Double.isNaN(AsteroidBody.halfHeight(2 * (double) EQUATORIAL_RADIUS)));
        }

        @Test
        void halfHeightIsMonotonicallyDecreasingFromCentreToRim() {
            double atCentre = AsteroidBody.halfHeight(0);
            double atQuarter = AsteroidBody.halfHeight(EQUATORIAL_RADIUS / 4.0);
            double atHalf = AsteroidBody.halfHeight(EQUATORIAL_RADIUS / 2.0);
            double atThreeQuarters = AsteroidBody.halfHeight(3 * EQUATORIAL_RADIUS / 4.0);
            double atRimMinusOne = AsteroidBody.halfHeight(EQUATORIAL_RADIUS - 1);

            assertTrue(atCentre > atQuarter, "quarter-way out should already be thinner than the centre");
            assertTrue(atQuarter > atHalf, "half-way out thinner still");
            assertTrue(atHalf > atThreeQuarters, "three-quarters out thinner still");
            assertTrue(atThreeQuarters > atRimMinusOne, "and thinnest just before the rim");
        }

        @Test
        void insideOutsideAndOnTheRimItself() {
            assertTrue(AsteroidBody.isInside(0), "the centre is obviously inside");
            assertTrue(AsteroidBody.isInside(EQUATORIAL_RADIUS - 1), "one block short of the rim: still inside");
            assertFalse(AsteroidBody.isInside(EQUATORIAL_RADIUS), "the rim's own radius: outside, not on an edge case");
            assertFalse(AsteroidBody.isInside(EQUATORIAL_RADIUS + 1), "past the rim: outside");
            assertFalse(AsteroidBody.isInside(2 * (double) EQUATORIAL_RADIUS), "far past the rim: outside");
        }
    }

    @Nested
    class FloorAndSurface {

        @Test
        void atTheCentreTheBareFloorMatchesTheOldFlatGeneratorsMinY() {
            // CENTRE_Y - POLAR_RADIUS = 16 - 80 = -64, the old getMinY() — not a coincidence,
            // see the class javadoc: the old flat generator's constants were already this
            // spheroid's poles.
            assertEquals(-64, AsteroidBody.floorHeight(0));
        }

        @Test
        void atTheCentreZeroReliefMatchesTheOldFlatGeneratorsSurfaceBaseY() {
            // CENTRE_Y + POLAR_RADIUS = 16 + 80 = 96, the old SURFACE_BASE_Y.
            assertEquals(96, AsteroidBody.surfaceHeight(0, 0.0, 24));
        }

        @Test
        void atTheCentreFullPositiveReliefMatchesTheOldGeneratorsHighestPossibleSurface() {
            // Old: SURFACE_BASE_Y + round(1.0 * SURFACE_RELIEF) = 96 + 24 = 120.
            // reliefScale at r=0 is half/POLAR_RADIUS = 80/80 = 1.0, so it should carry
            // exactly as much relief here as the old, unscaled formula did.
            assertEquals(120, AsteroidBody.surfaceHeight(0, 1.0, 24));
        }

        @Test
        void atTheCentreFullNegativeReliefMatchesTheOldGeneratorsLowestPossibleSurface() {
            assertEquals(72, AsteroidBody.surfaceHeight(0, -1.0, 24)); // 96 - 24
        }

        @Test
        void reliefFadesTowardTheRimRatherThanStayingFullStrength() {
            double nearRim = EQUATORIAL_RADIUS - 1;
            double half = AsteroidBody.halfHeight(nearRim); // ~10.3 blocks this close to the rim
            double expectedScale = half / POLAR_RADIUS; // ~0.13: most of the ±24 is cut away

            int baseline = AsteroidBody.surfaceHeight(nearRim, 0.0, 24);
            int fullRelief = AsteroidBody.surfaceHeight(nearRim, 1.0, 24);
            int reliefApplied = fullRelief - baseline;
            int expectedRelief = (int) Math.round(24 * expectedScale);

            // Two independent round()s (with and without the relief term) can disagree by one
            // rounding step from the expected scaled value; that is bookkeeping noise, not the
            // thing under test.
            assertTrue(Math.abs(reliefApplied - expectedRelief) <= 1,
                    "relief this close to the rim should scale to about " + expectedRelief
                            + " blocks, not the unscaled amplitude — was " + reliefApplied);
            assertTrue(reliefApplied < 24,
                    "must be strictly less than the unscaled ±24 amplitude this close to the rim");
        }

        @Test
        void atAndPastTheRimFloorAndSurfaceCoincideAtCentreY() {
            // This is the trap named in the class javadoc: floorHeight/surfaceHeight alone do
            // not know they are "empty" here - they both collapse to CENTRE_Y. A caller that
            // forgets to check isInside(r) first would place one block of terrain at y=16
            // everywhere outside the body, in a ring around the whole rim, which is exactly
            // the bug the generator's isEmpty() guard exists to prevent.
            assertEquals(CENTRE_Y, AsteroidBody.floorHeight(EQUATORIAL_RADIUS));
            assertEquals(CENTRE_Y, AsteroidBody.surfaceHeight(EQUATORIAL_RADIUS, 1.0, 24));
            assertEquals(CENTRE_Y, AsteroidBody.floorHeight(EQUATORIAL_RADIUS + 50));
            assertEquals(CENTRE_Y, AsteroidBody.surfaceHeight(EQUATORIAL_RADIUS + 50, -1.0, 24));
        }
    }

    @Nested
    class ShellCoordinate {

        @Test
        void theCentreIsZero() {
            assertEquals(0.0, AsteroidBody.shellCoordinate(0, CENTRE_Y), TOLERANCE);
        }

        @Test
        void theTopPoleIsOne() {
            assertEquals(1.0, AsteroidBody.shellCoordinate(0, CENTRE_Y + POLAR_RADIUS), TOLERANCE);
        }

        @Test
        void theBottomPoleIsOne() {
            assertEquals(1.0, AsteroidBody.shellCoordinate(0, CENTRE_Y - POLAR_RADIUS), TOLERANCE);
        }

        @Test
        void theEquatorAtTheRimIsOne() {
            assertEquals(1.0, AsteroidBody.shellCoordinate(EQUATORIAL_RADIUS, CENTRE_Y), TOLERANCE);
        }

        @Test
        void halfwayOutOnTheEquatorIsOneHalf() {
            assertEquals(0.5, AsteroidBody.shellCoordinate(EQUATORIAL_RADIUS / 2.0, CENTRE_Y), TOLERANCE);
        }

        @Test
        void isNotClampedPastTheShell() {
            // Deliberately unclamped: a caller asking about y = -65 at r = 0 (one block below
            // the world's own floor, which the fill loop never actually reaches) should get an
            // honest answer past 1, not a silently clamped 1.0 hiding the fact that this point
            // is outside the body altogether.
            double t = AsteroidBody.shellCoordinate(0, -65);
            assertTrue(t > 1.0, "one block below the bottom pole must read past the shell, not clamp to it");
        }

        @Test
        void isMonotonicAlongTheEquatorFromCentreToRim() {
            double atCentre = AsteroidBody.shellCoordinate(0, CENTRE_Y);
            double atQuarter = AsteroidBody.shellCoordinate(EQUATORIAL_RADIUS / 4.0, CENTRE_Y);
            double atHalf = AsteroidBody.shellCoordinate(EQUATORIAL_RADIUS / 2.0, CENTRE_Y);
            double atRim = AsteroidBody.shellCoordinate(EQUATORIAL_RADIUS, CENTRE_Y);

            assertTrue(atCentre < atQuarter);
            assertTrue(atQuarter < atHalf);
            assertTrue(atHalf < atRim);
        }

        @Test
        void isMonotonicGoingUpFromTheCentreAlongTheAxis() {
            double atCentre = AsteroidBody.shellCoordinate(0, CENTRE_Y);
            double aQuarterUp = AsteroidBody.shellCoordinate(0, CENTRE_Y + POLAR_RADIUS / 4);
            double halfUp = AsteroidBody.shellCoordinate(0, CENTRE_Y + POLAR_RADIUS / 2);
            double atPole = AsteroidBody.shellCoordinate(0, CENTRE_Y + POLAR_RADIUS);

            assertTrue(atCentre < aQuarterUp);
            assertTrue(aQuarterUp < halfUp);
            assertTrue(halfUp < atPole);
        }

        /**
         * The claim every ore-band gate in {@code AsteroidChunkGenerator} depends on:
         * "closer to the centre" is a single honest number, not a per-direction guess. This is
         * asteroid-body.md §4.3's whole load-bearing statement, pinned at the geometry level
         * rather than only at the ore-frequency level (which needs a bootstrapped world to test
         * at all — see the class javadoc's named gap).
         */
        @Test
        void closerToCentreAlwaysMeansASmallerShellCoordinate() {
            double core = AsteroidBody.shellCoordinate(10, CENTRE_Y + 5);
            double rim = AsteroidBody.shellCoordinate(230, CENTRE_Y + 5);
            assertTrue(core < rim, "a point near the centre must read as shallower than a point near the rim");
        }
    }

    @Nested
    class DirectionAgnosticism {

        /**
         * Pins the contract the whole class rests on: two different {@code (x, z)} pairs with
         * the same {@code hypot(x, z)} must be treated identically. If a caller ever passes
         * something other than a true Euclidean {@code r} — the exact mutation named in the
         * leaf plan, "the radial term written against x alone" — this test cannot catch it,
         * because the bug would live in the caller, not here. What it does pin is that
         * {@link AsteroidBody} itself has no hidden axis preference for a real {@code r} to
         * leak through.
         */
        @Test
        void hypotCollapsesDirectionToOneNumber() {
            double straightOut = Math.hypot(200, 0);
            double diagonal = Math.hypot(141.4213562, 141.4213562); // 200/sqrt(2) each way

            assertEquals(AsteroidBody.halfHeight(straightOut), AsteroidBody.halfHeight(diagonal), 1.0e-3,
                    "the same distance from the axis must give the same half-height, whichever way it points");
            assertEquals(AsteroidBody.shellCoordinate(straightOut, CENTRE_Y),
                    AsteroidBody.shellCoordinate(diagonal, CENTRE_Y), 1.0e-6,
                    "and the same shell coordinate");
        }
    }

    /**
     * Plan (rule 12): design/asteroid-body-resources.md §3. Volume has to be exact, not merely
     * plausible - every ore's real total supply is computed directly from it.
     */
    @Nested
    class Volume {

        @Test
        void matchesTheClosedFormEllipsoidFormula() {
            double expected = (4.0 / 3.0) * Math.PI * EQUATORIAL_RADIUS * EQUATORIAL_RADIUS * POLAR_RADIUS;
            assertEquals(expected, AsteroidBody.totalVolume(), 1.0,
                    "the whole-body volume drifted from the textbook ellipsoid formula");
        }

        @Test
        void theWholeBandEqualsTheWholeVolume() {
            assertEquals(AsteroidBody.totalVolume(), AsteroidBody.bandVolume(0.0, 1.0), 1.0,
                    "bandVolume(0,1) should be the entire body, not a fraction of it");
        }

        @Test
        void anEmptyBandHasNoVolume() {
            assertEquals(0.0, AsteroidBody.bandVolume(0.4, 0.4), 1.0e-9);
            assertEquals(0.0, AsteroidBody.bandVolume(1.0, 1.0), 1.0e-9);
        }

        /**
         * The claim every ore-floor computation in the generator rests on: splitting the body
         * into two adjoining shells and adding their volumes must equal the volume of the whole
         * span - not approximately, since {@code T³} scaling is a real geometric identity
         * (design/asteroid-body-resources.md §1.1), not a sampled estimate.
         */
        @Test
        void adjoiningBandsAddUpExactly() {
            double lower = AsteroidBody.bandVolume(0.0, 0.5);
            double upper = AsteroidBody.bandVolume(0.5, 1.0);
            double whole = AsteroidBody.bandVolume(0.0, 1.0);

            assertEquals(whole, lower + upper, 1.0,
                    "splitting [0,1] at 0.5 and summing the two halves must reproduce the whole");
        }

        /**
         * <strong>The test the mutation proof above turned up a real gap in.</strong>
         * Additivity across adjoining bands ({@link #adjoiningBandsAddUpExactly}) is a
         * telescoping difference - {@code (f(b)-f(a)) + (f(c)-f(b)) = f(c)-f(a)} - and holds for
         * <em>any</em> power law, not only the cube. Mutating {@code T³} to {@code T²} left every
         * other test in this class green, because none of them actually pinned the exponent -
         * they only ever compared {@code T=0} or {@code T=1}, where every power agrees. This one
         * checks a real fractional value against the closed-form cube law directly, which a
         * squared (or any other) exponent gets numerically wrong by a factor the tolerance
         * cannot hide.
         */
        @Test
        void aFractionalBandMatchesTheCubeLawExactly() {
            double half = AsteroidBody.bandVolume(0.0, 0.5);
            double expected = Math.pow(0.5, 3) * AsteroidBody.totalVolume(); // 0.125 · total
            assertEquals(expected, half, 1.0,
                    "bandVolume(0, 0.5) must be exactly 0.125 of the total (T³), not some other power");
        }

        @Test
        void outOfRangeInputsClampRatherThanGoingNegative() {
            assertTrue(AsteroidBody.bandVolume(-0.5, 1.5) > 0,
                    "a band asked for outside [0,1] must clamp, not produce nonsense");
            assertEquals(AsteroidBody.bandVolume(0.0, 1.0), AsteroidBody.bandVolume(-1.0, 2.0), 1.0,
                    "clamping [-1,2] to [0,1] should reproduce exactly the whole-body volume");
        }

        @Test
        void aRealOreBandIsASmallGenuineFractionOfTheWhole() {
            // Metal-rich's own band, t < 0.62 - a real sanity bound: neither the whole body
            // (the gate would be meaningless) nor vanishingly small (the ore would not exist).
            double band = AsteroidBody.bandVolume(0.0, 0.62);
            assertTrue(band > 0 && band < AsteroidBody.totalVolume(),
                    "a real interior band must be a proper, nonzero fraction of the whole body");
        }
    }
}
