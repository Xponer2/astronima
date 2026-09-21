package play.xponer.astronima.client.screen;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/astra-atlas-redesign.md §9's own test plan: the projection-&gt;pixel mapping, and the
 * stroke-segmentation arithmetic — including its degenerate case at the chart's poles.
 */
class AtlasGeometryTest {

    private static final double EPSILON = 1.0e-9;

    @Test
    void projectedPixelMapsCornersAndCenterAgainstTheInset() {
        AtlasGeometry.Pixel topLeft = AtlasGeometry.projectedPixel(0.0, 0.0, 340.0, 210.0, 14.0);
        assertEquals(14.0, topLeft.x(), EPSILON);
        assertEquals(14.0, topLeft.y(), EPSILON);

        AtlasGeometry.Pixel bottomRight = AtlasGeometry.projectedPixel(1.0, 1.0, 340.0, 210.0, 14.0);
        assertEquals(340.0 - 14.0, bottomRight.x(), EPSILON);
        assertEquals(210.0 - 14.0, bottomRight.y(), EPSILON);

        AtlasGeometry.Pixel center = AtlasGeometry.projectedPixel(0.5, 0.5, 340.0, 210.0, 14.0);
        assertEquals(14.0 + (340.0 - 28.0) / 2.0, center.x(), EPSILON);
        assertEquals(14.0 + (210.0 - 28.0) / 2.0, center.y(), EPSILON);
    }

    /**
     * §10's first mutation: "drop the half-icon-radius inset, so the stroke stops at the centres
     * instead of the rims" must go red against this - it is the exact arithmetic the original
     * "какая-то линия" complaint (§6a.3) was about.
     */
    @Test
    void strokeSegmentsTouchBothIconRimsNotTheirBareCentres() {
        List<AtlasGeometry.Segment> segments = AtlasGeometry.strokeSegments(0.0, 0.0, 100.0, 0.0, 3.0, 12);
        assertEquals(12, segments.size());

        AtlasGeometry.Segment first = segments.get(0);
        AtlasGeometry.Segment last = segments.get(segments.size() - 1);

        // Touches the rim (inset by the icon radius), not the bare anchor centre at x=0.
        assertEquals(3.0, first.x1(), EPSILON, "first segment does not start at icon A's rim");
        assertEquals(0.0, first.y1(), EPSILON);
        assertEquals(97.0, last.x2(), EPSILON, "last segment does not end at icon B's rim");
        assertEquals(0.0, last.y2(), EPSILON);
    }

    @Test
    void strokeSegmentsAreContiguousAndCoverTheFullInsetSpan() {
        List<AtlasGeometry.Segment> segments = AtlasGeometry.strokeSegments(0.0, 0.0, 120.0, 0.0, 4.0, 12);
        double totalLength = 0.0;
        for (int i = 0; i < segments.size(); i++) {
            AtlasGeometry.Segment segment = segments.get(i);
            totalLength += segment.length();
            if (i > 0) {
                AtlasGeometry.Segment previous = segments.get(i - 1);
                assertEquals(previous.x2(), segment.x1(), EPSILON, "segment " + i + " is disconnected from the previous one");
                assertEquals(previous.y2(), segment.y1(), EPSILON);
            }
        }
        assertEquals(120.0 - 2 * 4.0, totalLength, EPSILON, "segments do not cover exactly the inset span");
    }

    /** §9's named degenerate case: two anchors that project to the same pixel (real at the
     *  chart's poles) must not divide by zero, and must not produce NaN. */
    @Test
    void coincidentAnchorsCollapseToAPointInsteadOfDividingByZero() {
        List<AtlasGeometry.Segment> segments = AtlasGeometry.strokeSegments(50.0, 60.0, 50.0, 60.0, 3.0, 12);
        assertEquals(12, segments.size());
        for (AtlasGeometry.Segment segment : segments) {
            assertEquals(50.0, segment.x1(), EPSILON);
            assertEquals(60.0, segment.y1(), EPSILON);
            assertEquals(50.0, segment.x2(), EPSILON);
            assertEquals(60.0, segment.y2(), EPSILON);
            assertFalse(Double.isNaN(segment.length()), "a coincident-anchor segment produced NaN");
            assertEquals(0.0, segment.length(), EPSILON);
        }
    }

    /** Icons closer together than twice their own radius must not cross past each other into a
     *  negative or inverted stroke - the inset clamps to the midpoint instead. */
    @Test
    void closeIconsClampTheInsetToTheMidpointRatherThanCrossing() {
        List<AtlasGeometry.Segment> segments = AtlasGeometry.strokeSegments(0.0, 0.0, 4.0, 0.0, 3.0, 12);
        AtlasGeometry.Segment first = segments.get(0);
        AtlasGeometry.Segment last = segments.get(segments.size() - 1);
        assertEquals(2.0, first.x1(), EPSILON);
        assertEquals(2.0, last.x2(), EPSILON);
        for (AtlasGeometry.Segment segment : segments) {
            assertTrue(segment.length() >= -EPSILON, "a segment came out with an inverted (negative) length");
        }
    }

    @Test
    void segmentCountMustBeAtLeastOne() {
        assertThrows(IllegalArgumentException.class,
                () -> AtlasGeometry.strokeSegments(0.0, 0.0, 10.0, 0.0, 1.0, 0));
    }

    /**
     * The claim-line pivot bug, found live in play: rotating {@link AtlasGeometry.StrokeBox}
     * about its own {@code (anchorX, anchorY)} by {@code angleDegrees} must land its far corner
     * exactly on B's own inset endpoint — the property that failed whenever {@code AtlasUi}'s
     * opening animation (pivoted at this same left-middle point) disagreed with its resting
     * frame (which used to be pivoted at the box's centre instead).
     *
     * <p>Deliberately diagonal, not axis-aligned: a horizontal pair (dy = 0) cannot distinguish
     * a left-middle pivot from a centre one at all, which is exactly why the original bug went
     * unnoticed — every axis-aligned case already looked correct.
     */
    @Test
    void strokeBoxRotatesAboutItsOwnAnchorOntoTheFarEndpoint() {
        double ax = 20.0, ay = 30.0, bx = 260.0, by = 140.0;
        double iconRadius = 7.0;
        int segmentCount = 12;

        AtlasGeometry.StrokeBox box =
                AtlasGeometry.strokeBox(ax, ay, bx, by, iconRadius, segmentCount);
        List<AtlasGeometry.Segment> segments =
                AtlasGeometry.strokeSegments(ax, ay, bx, by, iconRadius, segmentCount);
        AtlasGeometry.Segment first = segments.get(0);
        AtlasGeometry.Segment last = segments.get(segments.size() - 1);

        assertEquals(first.x1(), box.anchorX(), EPSILON);
        assertEquals(first.y1(), box.anchorY(), EPSILON);

        double radians = Math.toRadians(box.angleDegrees());
        double farX = box.anchorX() + box.width() * Math.cos(radians);
        double farY = box.anchorY() + box.width() * Math.sin(radians);
        assertEquals(last.x2(), farX, EPSILON);
        assertEquals(last.y2(), farY, EPSILON);
    }

    /**
     * Proves the mutation this fix exists to catch: rotating about the box's *centre* instead
     * of its own anchor — the resting frame's old behaviour — must NOT land on B for a diagonal
     * pair. If this assertion ever started passing, {@link #strokeBoxRotatesAboutItsOwnAnchorOntoTheFarEndpoint}
     * would no longer be distinguishing the two pivots and would be worth nothing.
     */
    @Test
    void rotatingAboutTheCentreInsteadOfTheAnchorMissesTheFarEndpoint() {
        double ax = 20.0, ay = 30.0, bx = 260.0, by = 140.0;
        AtlasGeometry.StrokeBox box = AtlasGeometry.strokeBox(ax, ay, bx, by, 7.0, 12);

        double midX = box.anchorX() + box.width() / 2.0;
        double midY = box.anchorY();
        double radians = Math.toRadians(box.angleDegrees());
        // The old, wrong shape: centre-anchored layout, rotated about the box's own
        // left-middle (as the opening animation always did) rather than about that layout's
        // own centre.
        double farX = midX + box.width() / 2.0 * Math.cos(radians);
        double farY = midY + box.width() / 2.0 * Math.sin(radians);

        List<AtlasGeometry.Segment> segments = AtlasGeometry.strokeSegments(ax, ay, bx, by, 7.0, 12);
        AtlasGeometry.Segment last = segments.get(segments.size() - 1);
        double miss = Math.hypot(farX - last.x2(), farY - last.y2());
        assertTrue(miss > 1.0, "the old centre-anchored/left-pivoted shape should visibly miss"
                + " B, not land on it - if it lands, this test stopped proving anything");
    }

    /**
     * Round-4 feedback: "неоновая молния которая изгибается... либо линия магии которая
     * закручивается" — {@link AtlasGeometry#curledStrokePoints}'s own plan.
     *
     * <ul>
     *   <li>Degenerate (coincident) anchors collapse to one point, the same rule
     *       {@link AtlasGeometry#strokeSegments} already keeps for the chart's own poles.</li>
     *   <li>The path actually passes through A and through B — the two real anchors a stroke
     *       that does not touch its own endpoints would be a claim line pointing at nothing.</li>
     *   <li>Arc-length fraction is monotonically non-decreasing along the whole path — what a
     *       travelling pulse needs to walk it in one direction without doubling back.</li>
     *   <li>A pair far apart gets a visibly bigger curl than a pair close together — the "scales
     *       with real distance" claim, not a fixed pixel radius regardless of distance.</li>
     *   <li>However far apart, the curl never exceeds its own hard cap — a whole-chart-spanning
     *       pair must not draw a curl that dwarfs the icons themselves.</li>
     * </ul>
     */
    @Test
    void coincidentAnchorsCollapseToOnePointRatherThanDividingByZero() {
        List<AtlasGeometry.CurlPoint> points = AtlasGeometry.curledStrokePoints(40.0, 40.0, 40.0, 40.0, 7.0, 1L);
        assertEquals(2, points.size());
        for (AtlasGeometry.CurlPoint p : points) {
            assertEquals(40.0, p.x(), EPSILON);
            assertEquals(40.0, p.y(), EPSILON);
        }
    }

    @Test
    void theCurledPathActuallyPassesThroughBothRealAnchors() {
        double ax = 30.0, ay = 50.0, bx = 220.0, by = 140.0;
        List<AtlasGeometry.CurlPoint> points = AtlasGeometry.curledStrokePoints(ax, ay, bx, by, 8.0, 42L);

        double closestToA = Double.POSITIVE_INFINITY;
        double closestToB = Double.POSITIVE_INFINITY;
        for (AtlasGeometry.CurlPoint p : points) {
            closestToA = Math.min(closestToA, Math.hypot(p.x() - ax, p.y() - ay));
            closestToB = Math.min(closestToB, Math.hypot(p.x() - bx, p.y() - by));
        }
        assertTrue(closestToA < 0.01, "no point in the curled path lands on A itself - a claim "
                + "line that does not touch its own evidence icon points at nothing");
        assertTrue(closestToB < 0.01, "no point in the curled path lands on B itself");
    }

    @Test
    void arcFractionNeverDecreasesAlongThePath() {
        List<AtlasGeometry.CurlPoint> points =
                AtlasGeometry.curledStrokePoints(10.0, 10.0, 300.0, 260.0, 8.0, 7L);
        assertEquals(0.0, points.get(0).arcFraction(), EPSILON);
        assertEquals(1.0, points.get(points.size() - 1).arcFraction(), EPSILON);
        for (int i = 1; i < points.size(); i++) {
            assertTrue(points.get(i).arcFraction() >= points.get(i - 1).arcFraction() - EPSILON,
                    "arcFraction went backwards at index " + i + " - a travelling pulse walking "
                            + "this path would visibly jump backward");
        }
    }

    @Test
    void aFarPairGetsAVisiblyBiggerCurlThanACloseOne() {
        // Same direction and icon radius both times - only the distance changes, so any curl-
        // size difference is genuinely about distance, not some other varying input.
        double closeSpan = curlSpan(0, 0, 40, 0, 8.0);
        double farSpan = curlSpan(0, 0, 400, 0, 8.0);
        assertTrue(farSpan > closeSpan * 2, "a pair ten times further apart should draw a "
                + "meaningfully bigger curl, not the same fixed size regardless of distance");
    }

    @Test
    void aCurlNeverExceedsItsOwnHardCapNoMatterHowFarThePairIs() {
        double veryFarSpan = curlSpan(0, 0, 4000, 0, 8.0);
        // Twice the documented cap is a generous ceiling for "how far can the farthest point on
        // the curl itself be from the icon it curls around" - if this ever fails, the cap in
        // AtlasGeometry itself was raised or removed, and this assertion should be re-argued
        // against the new number, not deleted.
        assertTrue(veryFarSpan < 90.0, "a curl on a whole-chart-spanning pair grew past a "
                + "reasonable ceiling (" + veryFarSpan + "px) - it would dwarf the 16px icons "
                + "themselves");
    }

    /**
     * Round-4 correction: "оставить только линию... не добавлять вихри" (keep only the line, no
     * curls) plus "сделай так же" against the reviewed artifact, whose own crossing braided
     * several overlapping jagged strands rather than drawing one. {@link
     * AtlasGeometry#braidedStrokeStrands}'s own plan:
     * <ul>
     *   <li>Every strand actually starts near A and ends near B (inset by the icon radius, the
     *       same rim rule {@link AtlasGeometry#strokeSegments} already keeps) - no spiral, so
     *       unlike the curled version a strand must not converge on the bare centre.</li>
     *   <li>The strands are genuinely different paths, not the same one drawn four times - a
     *       braid that traces one line four times is not a braid.</li>
     *   <li>Calling it twice with the same seed reproduces the exact same braid - deterministic,
     *       so the DynamicTexture supplier that redraws this every frame never reflickers.</li>
     * </ul>
     */
    @Test
    void everyStrandRunsFromNearAToNearBInsetByTheIconRadius() {
        double ax = 20.0, ay = 30.0, bx = 260.0, by = 190.0;
        double iconRadius = 8.0;
        List<List<AtlasGeometry.CurlPoint>> strands =
                AtlasGeometry.braidedStrokeStrands(ax, ay, bx, by, iconRadius, 5L);
        for (List<AtlasGeometry.CurlPoint> strand : strands) {
            AtlasGeometry.CurlPoint first = strand.get(0);
            AtlasGeometry.CurlPoint last = strand.get(strand.size() - 1);
            double distFromA = Math.hypot(first.x() - ax, first.y() - ay);
            double distFromB = Math.hypot(last.x() - bx, last.y() - by);
            assertTrue(Math.abs(distFromA - iconRadius) < 0.5,
                    "a strand's own start should sit right on A's rim (radius " + iconRadius
                            + " from centre), not converge on the bare centre the way the curled "
                            + "version safely could");
            assertTrue(Math.abs(distFromB - iconRadius) < 0.5,
                    "a strand's own end should sit right on B's rim");
        }
    }

    @Test
    void theBraidedStrandsAreGenuinelyDifferentPathsNotOneStrandDrawnFourTimes() {
        List<List<AtlasGeometry.CurlPoint>> strands =
                AtlasGeometry.braidedStrokeStrands(10.0, 10.0, 300.0, 240.0, 8.0, 3L);
        assertTrue(strands.size() >= 3, "a braid of one or two strands is not what a braided "
                + "crossing was asked for");
        List<AtlasGeometry.CurlPoint> first = strands.get(0);
        List<AtlasGeometry.CurlPoint> second = strands.get(1);
        // Compare a real interior point (not an endpoint, which every strand shares by design)
        // - if the two strands' own random walks actually differ, their midpoints should too.
        AtlasGeometry.CurlPoint midFirst = first.get(first.size() / 2);
        AtlasGeometry.CurlPoint midSecond = second.get(second.size() / 2);
        double drift = Math.hypot(midFirst.x() - midSecond.x(), midFirst.y() - midSecond.y());
        assertTrue(drift > 1.0, "strand 0 and strand 1's own interior points landed almost "
                + "identically - a braid needs genuinely different random walks per strand, not "
                + "the same one seen four times");
    }

    @Test
    void theSameSeedAlwaysDrawsTheSameBraidNoPerFrameReflicker() {
        List<List<AtlasGeometry.CurlPoint>> first =
                AtlasGeometry.braidedStrokeStrands(15.0, 25.0, 210.0, 170.0, 8.0, 77L);
        List<List<AtlasGeometry.CurlPoint>> second =
                AtlasGeometry.braidedStrokeStrands(15.0, 25.0, 210.0, 170.0, 8.0, 77L);
        assertEquals(first.size(), second.size());
        for (int s = 0; s < first.size(); s++) {
            assertEquals(first.get(s).size(), second.get(s).size());
            for (int i = 0; i < first.get(s).size(); i++) {
                assertEquals(first.get(s).get(i).x(), second.get(s).get(i).x(), EPSILON,
                        "the same seed produced a different point on a re-run - this would show "
                                + "up as the claim line's own shape reflickering every frame, "
                                + "exactly the mockup's own mulberry32-reseeded-every-220ms look "
                                + "this correction exists to keep out of the real game");
            }
        }
    }

    /** How far the curl's own farthest point strays from its anchor - a real, measurable proxy
     *  for "how big did the curl actually draw", read off the first CURL_STEPS+1 points of the
     *  path (curl A's own portion, before the crossing begins). */
    private static double curlSpan(double ax, double ay, double bx, double by, double iconRadius) {
        List<AtlasGeometry.CurlPoint> points = AtlasGeometry.curledStrokePoints(ax, ay, bx, by, iconRadius, 99L);
        double maxDist = 0.0;
        // The curl itself is the leading ~12 points (CURL_STEPS=11, +1); reading a fixed prefix
        // rather than importing the private constant keeps this test honest about what it can
        // see from outside the class, the same boundary every other test in this file respects.
        int curlPointCount = Math.min(12, points.size());
        for (int i = 0; i < curlPointCount; i++) {
            maxDist = Math.max(maxDist, Math.hypot(points.get(i).x() - ax, points.get(i).y() - ay));
        }
        return maxDist;
    }
}
