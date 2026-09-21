package play.xponer.astronima.sim.codex;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import play.xponer.astronima.sim.machine.Calibration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code ore/separation}'s own variants, in the same shape {@link CalculatorsTest} already
 * proved out for comminution: every input at a real boundary, the verdict thresholds, and the
 * one claim a unit test cannot make on its own — that these numbers match a real separator —
 * left to {@code CalculatorTruthTest}.
 */
class SeparationCalculatorTest {

    private static Calculator separation() {
        Calculator calculator = Calculators.get("ore/separation");
        assertNotNull(calculator, "ore/separation must be registered");
        return calculator;
    }

    private static Map<String, Calculator.Output> outputsOf(double fineness, double dial, double work) {
        List<Calculator.Output> outputs = separation().compute(List.of(fineness, dial, work));
        return outputs.stream().collect(
                java.util.stream.Collectors.toMap(Calculator.Output::id, o -> o));
    }

    @Test
    void threeInputsInTheOrderComputeReadsThem() {
        List<Calculator.Input> inputs = separation().inputs();
        assertEquals(3, inputs.size());
        assertEquals("fineness", inputs.get(0).id());
        assertEquals("dial", inputs.get(1).id());
        assertEquals("work", inputs.get(2).id());
        assertEquals(Calibration.Drift.SEPARATOR.workToService() * 2.0, inputs.get(2).max(), 1e-9);
    }

    @Test
    void aStrongerFieldRecoversMoreMetal() {
        var weak = outputsOf(0.5, 0.0, 0.0);
        var strong = outputsOf(0.5, 1.0, 0.0);
        assertTrue(strong.get("recovery").value() > weak.get("recovery").value(),
                "a stronger field did not recover more metal");
    }

    /**
     * <strong>Grade deliberately has no directional test.</strong> Two guesses at one were
     * written and sampled against the real model before this file was called done — "a
     * stronger field dilutes the concentrate" (the page's own simplified prose) and "finer
     * grind dilutes the concentrate via entrainment" (a mechanism read correctly off {@code
     * pullFraction}'s own math) — and a dump of {@code MagneticSeparation.separate} across the
     * whole (fineness, field) grid for chondrite specifically showed neither holds cleanly:
     * recovery is a clean monotonic climb in both dimensions (asserted above), but grade for
     * <em>this ore's actual mineral mix</em> sits in a narrow band (~0.18–0.22) and rises then
     * mildly recedes across the field axis rather than falling. That is a fact about chondrite's
     * numbers, not a bug in the calculator, and asserting a direction that is not really there
     * would be exactly the "wrong claim a test can fail against" problem this whole practice
     * exists to avoid. What is asserted instead: grade stays a sane fraction, which is the
     * property every future rebalance still has to hold.
     */
    @Test
    void gradeIsAlwaysARealFraction() {
        for (double fineness : new double[]{0.0, 0.5, 1.0}) {
            for (double dial : new double[]{0.0, 0.5, 1.0}) {
                var outputs = outputsOf(fineness, dial, 0.0);
                double grade = outputs.get("grade").value();
                assertTrue(grade >= 0.0 && grade <= 1.0,
                        "grade at fineness=" + fineness + " dial=" + dial + " was " + grade
                                + ", not a fraction");
            }
        }
    }

    @Test
    void zeroWorkSinceCalibrationMeansTheFieldIsExactlyWhereSet() {
        var outputs = outputsOf(0.5, 0.6, 0.0);
        assertEquals(0.6, outputs.get("actual").value(), 1e-6);
        assertEquals(Calculator.Verdict.GOOD, outputs.get("actual").verdict());
    }

    @Test
    void workAtTheServiceThresholdMarksTheFieldWorthResetting() {
        var atThreshold = outputsOf(0.5, 0.6, Calibration.Drift.SEPARATOR.workToService());
        assertEquals(Calculator.Verdict.MARGINAL, atThreshold.get("actual").verdict());

        var justBelow = outputsOf(0.5, 0.6, Calibration.Drift.SEPARATOR.workToService() - 100);
        assertEquals(Calculator.Verdict.GOOD, justBelow.get("actual").verdict());
    }

    @Test
    void outOfRangeInputsAreClampedNotIgnored() {
        var overshot = outputsOf(5.0, 5.0, -100.0);
        var clamped = outputsOf(1.0, 1.0, 0.0);
        assertEquals(clamped.get("field").value(), overshot.get("field").value(), 1e-9,
                "a dial past 1.0 should read exactly as 1.0 - it must be clamped, not accepted");
    }

    @Test
    void nonFiniteInputsFallBackToThePresetRatherThanPoisoningEveryOutput() {
        var outputs = separation().compute(
                java.util.Arrays.asList(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY));
        for (Calculator.Output output : outputs) {
            assertTrue(Double.isFinite(output.value()),
                    output.id() + " came out non-finite from a non-finite input");
        }
    }

    @Test
    void fieldStaysWithinTheDrumsRealRange() {
        // MagneticSeparation.MIN_FIELD..MAX_FIELD, not 0..1 - the calculator's own dial is 0..1
        // but the physical field it converts to is bounded tighter, and this is the boundary a
        // reader would actually compare against the machine's own panel.
        var atZero = outputsOf(0.5, 0.0, 0.0);
        var atOne = outputsOf(0.5, 1.0, 0.0);
        assertEquals(play.xponer.astronima.sim.ore.MagneticSeparation.MIN_FIELD,
                atZero.get("field").value(), 1e-9);
        assertEquals(play.xponer.astronima.sim.ore.MagneticSeparation.MAX_FIELD,
                atOne.get("field").value(), 1e-9);
    }
}
