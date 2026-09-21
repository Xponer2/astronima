package play.xponer.astronima.sim.optics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkyRotationTest {

    @Test
    void zeroTicksIsNoRotationAtAll() {
        SkyRotation.Vec3 fixed = new SkyRotation.Vec3(0.35, 0.55, -0.75).normalize();
        SkyRotation.Vec3 current = SkyRotation.currentDirection(fixed, 0L);
        assertEquals(fixed.x(), current.x(), 1.0e-9);
        assertEquals(fixed.y(), current.y(), 1.0e-9);
        assertEquals(fixed.z(), current.z(), 1.0e-9);
    }

    @Test
    void aFullPeriodReturnsToTheStart() {
        SkyRotation.Vec3 fixed = new SkyRotation.Vec3(0.2, 0.9, -0.4).normalize();
        SkyRotation.Vec3 current =
                SkyRotation.currentDirection(fixed, (long) SkyRotation.ROTATION_PERIOD_TICKS);
        assertEquals(0.0, SkyRotation.angleBetweenDegrees(fixed, current), 1.0e-6,
                "one full turn must land back where it started");
    }

    @Test
    void rotationPreservesLength() {
        SkyRotation.Vec3 fixed = new SkyRotation.Vec3(0.1, 0.2, 0.3);
        SkyRotation.Vec3 current = SkyRotation.currentDirection(fixed, 3000L);
        double originalLen = Math.sqrt(fixed.x() * fixed.x() + fixed.y() * fixed.y() + fixed.z() * fixed.z());
        double rotatedLen = Math.sqrt(current.x() * current.x() + current.y() * current.y() + current.z() * current.z());
        assertEquals(originalLen, rotatedLen, 1.0e-9, "a rotation must not stretch or shrink a vector");
    }

    @Test
    void angleBetweenIdenticalDirectionsIsZero() {
        SkyRotation.Vec3 v = new SkyRotation.Vec3(1.0, 2.0, 3.0);
        assertEquals(0.0, SkyRotation.angleBetweenDegrees(v, v), 1.0e-9);
    }

    @Test
    void angleBetweenOppositeDirectionsIsAHundredEighty() {
        SkyRotation.Vec3 v = new SkyRotation.Vec3(1.0, 0.0, 0.0);
        SkyRotation.Vec3 opposite = new SkyRotation.Vec3(-1.0, 0.0, 0.0);
        assertEquals(180.0, SkyRotation.angleBetweenDegrees(v, opposite), 1.0e-6);
    }

    @Test
    void angleBetweenPerpendicularDirectionsIsNinety() {
        assertEquals(90.0, SkyRotation.angleBetweenDegrees(
                new SkyRotation.Vec3(1.0, 0.0, 0.0), new SkyRotation.Vec3(0.0, 1.0, 0.0)), 1.0e-6);
    }

    /**
     * A textbook case, worked by hand rather than trusted to the implementation: rotating
     * (1,0,0) by 90° about +Z is exactly the ordinary 2D counterclockwise rotation of the X axis
     * within the XY plane, which lands on +Y — no library, no approximation, a fact checkable on
     * paper. {@code sim/} deliberately has no JOML/Minecraft dependency on its test classpath
     * (confirmed while building the sky renderer this same session — no GPU or render-library
     * access from a unit test), so this is the from-scratch guard against a sign or axis-order
     * mistake in the Rodrigues formula rather than a cross-check against the renderer's own
     * {@code Matrix4f#rotate}, which the renderer's own {@code runGameTestServer} boot check and
     * the user's own `runClient` look are what actually exercise end to end.
     */
    @Test
    void ninetyDegreesAboutZTurnsPlusXIntoPlusY() {
        SkyRotation.Vec3 result = SkyRotation.rotate(
                new SkyRotation.Vec3(1.0, 0.0, 0.0), new SkyRotation.Vec3(0.0, 0.0, 1.0),
                Math.PI / 2.0);
        assertEquals(0.0, result.x(), 1.0e-9);
        assertEquals(1.0, result.y(), 1.0e-9);
        assertEquals(0.0, result.z(), 1.0e-9);
    }

    @Test
    void oneHundredEightyDegreesInvertsTheComponentsOutsideTheAxis() {
        SkyRotation.Vec3 result = SkyRotation.rotate(
                new SkyRotation.Vec3(1.0, 0.5, 0.0), new SkyRotation.Vec3(0.0, 0.0, 1.0), Math.PI);
        assertEquals(-1.0, result.x(), 1.0e-9);
        assertEquals(-0.5, result.y(), 1.0e-9);
        assertEquals(0.0, result.z(), 1.0e-9, "the axis's own component is untouched by rotation about it");
    }

    @Test
    void poleAxisIsUnitLength() {
        SkyRotation.Vec3 axis = SkyRotation.poleAxis();
        double len = Math.sqrt(axis.x() * axis.x() + axis.y() * axis.y() + axis.z() * axis.z());
        assertTrue(Math.abs(len - 1.0) < 1.0e-9);
    }
}
