package play.xponer.astronima.client.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * design/data-cells.md §26's own test plan: every boundary a player could actually see in the
 * terminal's list - the last plain three-digit number, the first abbreviated one, a value that
 * needs a decimal, one that doesn't, and the k/M/B rollover points.
 */
class CompactCountTest {

    @Test
    void countsUnderOneThousandAreShownInFull() {
        assertEquals("0", CompactCount.format(0));
        assertEquals("64", CompactCount.format(64));
        assertEquals("999", CompactCount.format(999));
    }

    @Test
    void fourDigitCountsAbbreviateToK() {
        assertEquals("1k", CompactCount.format(1000));
        assertEquals("1.5k", CompactCount.format(1500));
        assertEquals("9.9k", CompactCount.format(9949));
    }

    @Test
    void doubleDigitKCountsDropTheDecimal() {
        assertEquals("12k", CompactCount.format(12_000));
        assertEquals("999k", CompactCount.format(999_000));
    }

    @Test
    void millionAndBillionRolloverUseTheNextSuffix() {
        assertEquals("1M", CompactCount.format(1_000_000));
        assertEquals("1.5M", CompactCount.format(1_500_000));
        assertEquals("999M", CompactCount.format(999_000_000));
        assertEquals("1B", CompactCount.format(1_000_000_000));
    }

    @Test
    void billionIsTheHighestSuffixEvenNearIntegerMax() {
        assertEquals("2.1B", CompactCount.format(Integer.MAX_VALUE));
    }
}
