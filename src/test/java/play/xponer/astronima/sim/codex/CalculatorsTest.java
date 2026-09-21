package play.xponer.astronima.sim.codex;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import play.xponer.astronima.sim.machine.Calibration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The comminution calculator's own variants — codex-calculator-c4a.md §5, the part of the test
 * plan that does not need a real world: every input at min/max/preset/below/above/non-finite,
 * the verdict boundaries, and that the panel's honest deferral of prefill (§1.1) has left no
 * {@code IMPOSSIBLE} case unhandled for a machine that genuinely has none.
 *
 * <p>The one claim this file cannot make — that these numbers match a real crusher — is
 * {@code CalculatorTruthTest}'s, not this one's (rule 13: enter through the door the player
 * uses; a gametest, not a unit test, is that door).
 */
class CalculatorsTest {

    private static Calculator comminution() {
        Calculator calculator = Calculators.get("ore/comminution");
        assertNotNull(calculator, "ore/comminution must be registered for any of this to mean"
                + " anything");
        return calculator;
    }

    private static Map<String, Calculator.Output> outputsOf(double dial, double work) {
        Calculator calculator = comminution();
        List<Calculator.Output> outputs = calculator.compute(List.of(dial, work));
        return outputs.stream().collect(
                java.util.stream.Collectors.toMap(Calculator.Output::id, o -> o));
    }

    @Test
    void theRegistryHoldsExactlyOneComminutionEntry() {
        Calculator calculator = comminution();
        assertEquals("ore/comminution", calculator.id());
        assertTrue(Calculators.all().contains(calculator));
    }

    @Test
    void twoInputsInTheOrderComputeReadsThem() {
        List<Calculator.Input> inputs = comminution().inputs();
        assertEquals(2, inputs.size());
        assertEquals("dial", inputs.get(0).id());
        assertEquals("work", inputs.get(1).id());
        assertEquals(0.0, inputs.get(0).min(), 1e-9);
        assertEquals(1.0, inputs.get(0).max(), 1e-9);
        assertEquals(0.0, inputs.get(1).min(), 1e-9);
        // Twice the service threshold, as the leaf plan states - past that the jaws are already
        // pinned by Calibration.after's own clamp, so a bigger max would only add dead track.
        assertEquals(Calibration.Drift.CRUSHER.workToService() * 2.0, inputs.get(1).max(), 1e-9);
    }

    @Test
    void zeroWorkSinceCalibrationMeansTheJawsAreExactlyWhereSet() {
        var outputs = outputsOf(0.4, 0.0);
        assertEquals(0.4, outputs.get("actual").value(), 1e-6);
        assertEquals(Calculator.Verdict.GOOD, outputs.get("actual").verdict());
    }

    @Test
    void workAtTheServiceThresholdMarksTheJawsWorthResetting() {
        // At exactly Drift.CRUSHER.workToService() the jaws have moved by exactly
        // Calibration.WORTH_RESETTING, and isWorthResetting's own ">=" makes that the boundary -
        // proven directly here rather than trusted, since a boundary test that only checks one
        // side of a ">=" is testing nothing (rule 45's shape).
        var atThreshold = outputsOf(0.4, Calibration.Drift.CRUSHER.workToService());
        assertEquals(Calculator.Verdict.MARGINAL, atThreshold.get("actual").verdict());

        var justBelow = outputsOf(0.4, Calibration.Drift.CRUSHER.workToService() - 50);
        assertEquals(Calculator.Verdict.GOOD, justBelow.get("actual").verdict());
    }

    @Test
    void narrowingTheGapRaisesLiberationAndCost() {
        // §5.1's own claim, the one the whole page is built to teach: narrower gap, more freed,
        // more work - both move, and they move the same direction.
        var wide = outputsOf(0.1, 0.0);
        var narrow = outputsOf(0.9, 0.0);
        assertTrue(narrow.get("liberation").value() > wide.get("liberation").value(),
                "narrowing the gap did not free more mineral");
        assertTrue(narrow.get("work_per_kg").value() > wide.get("work_per_kg").value(),
                "narrowing the gap did not cost more work");
    }

    @Test
    void outOfRangeInputsAreClampedNotIgnored() {
        var overshot = outputsOf(5.0, -100.0);
        var clamped = outputsOf(1.0, 0.0);
        assertEquals(clamped.get("actual").value(), overshot.get("actual").value(), 1e-9,
                "a dial past 1.0 should read exactly as 1.0 - it must be clamped, not accepted");
    }

    @Test
    void nonFiniteInputsFallBackToThePresetRatherThanPoisoningEveryOutput() {
        var outputs = comminution().compute(
                java.util.Arrays.asList(Double.NaN, Double.POSITIVE_INFINITY));
        for (Calculator.Output output : outputs) {
            assertTrue(Double.isFinite(output.value()),
                    output.id() + " came out non-finite from a non-finite input");
        }
    }

    @Test
    void thisMachineHasNoImpossibleSetting() {
        // Stated, not silently missing (codex-calculator-c4a.md §2.3): a jaw crusher has no
        // unreachable position, every dial setting produces some grind.
        for (double dial = 0.0; dial <= 1.0; dial += 0.1) {
            for (Calculator.Output output : outputsOf(dial, 0.0).values()) {
                assertTrue(output.verdict() != Calculator.Verdict.IMPOSSIBLE,
                        output.id() + " reported IMPOSSIBLE, which this calculator should never"
                                + " produce");
            }
        }
    }

    @Test
    void shownStringsAreLocaleInvariant() {
        // Locale.ROOT, not the default JVM locale - a stray earlier test that flipped
        // Locale.setDefault would otherwise make this test order-dependent.
        var outputs = outputsOf(0.5, 0.0);
        assertTrue(outputs.get("actual").shown().matches("[0-9.]+"),
                "shown() used a decimal separator other than '.' - " + outputs.get("actual").shown());
    }
}
