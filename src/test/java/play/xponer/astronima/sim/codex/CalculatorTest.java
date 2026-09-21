package play.xponer.astronima.sim.codex;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * {@link Calculator#parseTyped} — the one place a player-typed number is read, and the one place
 * {@code ru_ru}'s own comma decimal has to be handled (codex-calculator-c4a.md §4, trap 2).
 */
class CalculatorTest {

    @Test
    void aPointDecimalParses() {
        assertEquals(0.5, Calculator.parseTyped("0.5"), 1e-9);
    }

    @Test
    void aCommaDecimalParsesTheSameWay() {
        assertEquals(0.5, Calculator.parseTyped("0,5"), 1e-9);
    }

    @Test
    void aNegativeNumberParses() {
        assertEquals(-1.0, Calculator.parseTyped("-1"), 1e-9);
    }

    @Test
    void surroundingWhitespaceIsIgnored() {
        assertEquals(2.0, Calculator.parseTyped("  2  "), 1e-9);
    }

    @Test
    void nonsenseTextIsNotANumber() {
        assertNull(Calculator.parseTyped("abc"));
    }

    @Test
    void blankAndNullAreNotNumbers() {
        assertNull(Calculator.parseTyped(""));
        assertNull(Calculator.parseTyped("   "));
        assertNull(Calculator.parseTyped(null));
    }

    @Test
    void infinityAndNanAreRejected() {
        // Double.parseDouble happily reads "Infinity" and "NaN" - a typed number field is not
        // the place either belongs, so these are treated the same as unparsable text.
        assertNull(Calculator.parseTyped("Infinity"));
        assertNull(Calculator.parseTyped("-Infinity"));
        assertNull(Calculator.parseTyped("NaN"));
    }

    @Test
    void formatUsesInvariantLocaleNotThePlayers() {
        // Locale.ROOT always, regardless of the default JVM locale a stray test elsewhere might
        // have changed - shown text is a precision/unit decision (parent design), not a
        // translation, so it must never grow a locale-dependent decimal separator of its own.
        assertEquals("0.50", Calculator.format("%.2f", 0.5));
    }
}
