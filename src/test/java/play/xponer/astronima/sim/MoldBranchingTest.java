package play.xponer.astronima.sim;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoldBranchingTest {

    private static final long[] SAMPLE_SEEDS = {0L, 1L, 42L, -7L, 123_456_789L};

    @Test
    void everySegmentStaysWithinTheBlock() {
        for (long seed : SAMPLE_SEEDS) {
            for (int age = 0; age <= MoldBranching.MAX_AGE; age++) {
                for (MoldBranching.Segment segment : MoldBranching.forAge(seed, age)) {
                    assertInBounds(segment.loX(), segment.hiX(), "x", seed, age);
                    assertInBounds(segment.loZ(), segment.hiZ(), "z", seed, age);
                    assertTrue(segment.loY() >= -0.01f,
                            "seed " + seed + " age " + age + ": segment dips below the attached"
                                    + " surface (loY=" + segment.loY() + ")");
                    assertTrue(segment.hiY() <= 16.0f,
                            "seed " + seed + " age " + age + ": segment taller than the block");
                }
            }
        }
    }

    private static void assertInBounds(float lo, float hi, String axis, long seed, int age) {
        assertTrue(lo >= -0.01f && hi <= 16.01f,
                "seed " + seed + " age " + age + ": " + axis + " out of [0,16] (" + lo + ".." + hi + ")");
    }

    @Test
    void higherAgesGrowFromTheSameShapeRatherThanReplacingIt() {
        for (long seed : SAMPLE_SEEDS) {
            for (int age = 0; age < MoldBranching.MAX_AGE; age++) {
                List<MoldBranching.Segment> smaller = MoldBranching.forAge(seed, age);
                List<MoldBranching.Segment> bigger = MoldBranching.forAge(seed, age + 1);
                assertTrue(bigger.size() >= smaller.size(),
                        "seed " + seed + ": age " + (age + 1) + " has fewer segments than age " + age);
                assertEquals(smaller, bigger.subList(0, smaller.size()),
                        "seed " + seed + ": age " + age + "'s shape should be exactly a prefix of"
                                + " age " + (age + 1) + "'s - growth should extend the colony, not"
                                + " reroll an unrelated one");
            }
        }
    }

    @Test
    void sameSeedAlwaysRegrowsTheSameShape() {
        for (long seed : SAMPLE_SEEDS) {
            List<MoldBranching.Segment> first = MoldBranching.forAge(seed, MoldBranching.MAX_AGE);
            List<MoldBranching.Segment> second = MoldBranching.forAge(seed, MoldBranching.MAX_AGE);
            assertEquals(first, second, "seed " + seed + ": regrowing should reproduce the exact"
                    + " same colony, not merely a similar-looking one");
        }
    }

    @Test
    void differentSeedsUsuallyProduceDifferentShapes() {
        List<MoldBranching.Segment> a = MoldBranching.forAge(1L, MoldBranching.MAX_AGE);
        List<MoldBranching.Segment> b = MoldBranching.forAge(2L, MoldBranching.MAX_AGE);
        assertFalse(a.equals(b), "two different world positions should not grow identical colonies");
    }

    @Test
    void everyAgeProducesAtLeastOneSegment() {
        for (int age = 0; age <= MoldBranching.MAX_AGE; age++) {
            assertFalse(MoldBranching.forAge(99L, age).isEmpty(),
                    "age " + age + " grew nothing - a placed colony must always be visible");
        }
    }

    @Test
    void everyTuftsFirstStepIsHorizontal() {
        // Age 0's budget (6) is small enough that the very first element appended is reliably
        // the first tuft's root step - a vertical root would report a tall height span instead
        // of a thin one, the exact "может расти в воздухе" symptom this guards against.
        for (long seed : SAMPLE_SEEDS) {
            MoldBranching.Segment root = MoldBranching.forAge(seed, 0).get(0);
            float heightSpan = root.hiY() - root.loY();
            assertTrue(heightSpan <= 1.3f, "seed " + seed + ": a colony's very first growth should"
                    + " hug the surface, not rise from it (height span " + heightSpan + ")");
        }
    }

    @Test
    void aBiasedEdgeGrowsSomethingNearThatEdge() {
        for (var bias : List.of(
                new MoldBranching.EdgeBias(false, true, false, false),
                new MoldBranching.EdgeBias(true, false, false, false),
                new MoldBranching.EdgeBias(false, false, false, true),
                new MoldBranching.EdgeBias(false, false, true, false))) {
            List<MoldBranching.Segment> segments = MoldBranching.forAge(5L, MoldBranching.MAX_AGE, bias);
            boolean reachesTheBiasedEdge = segments.stream().anyMatch(s ->
                    (bias.posX() && s.hiX() > 12.0f) || (bias.negX() && s.loX() < 4.0f)
                            || (bias.posZ() && s.hiZ() > 12.0f) || (bias.negZ() && s.loZ() < 4.0f));
            assertTrue(reachesTheBiasedEdge, "bias " + bias + " should grow a tuft starting near"
                    + " that edge, to visibly reach the neighbour on the other side of it");
        }
    }

    @Test
    void higherAgesStillGrowFromTheSameShapeUnderAFixedBias() {
        var bias = new MoldBranching.EdgeBias(true, false, true, false);
        for (long seed : SAMPLE_SEEDS) {
            for (int age = 0; age < MoldBranching.MAX_AGE; age++) {
                List<MoldBranching.Segment> smaller = MoldBranching.forAge(seed, age, bias);
                List<MoldBranching.Segment> bigger = MoldBranching.forAge(seed, age + 1, bias);
                assertEquals(smaller, bigger.subList(0, smaller.size()),
                        "seed " + seed + " bias " + bias + ": the prefix property must hold for a"
                                + " fixed bias the same way it does with no bias at all");
            }
        }
    }
}
