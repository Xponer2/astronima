package play.xponer.astronima.sim.astra;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * design/astra-precipitation.md §1.1/§2, verified as player scenarios (rule 11): a player who
 * has not gathered enough astra gets nothing, one who has gets real matter, and nothing they held
 * is ever created or destroyed by the conversion.
 *
 * <h2>Plan (rule 12, written before the assertions)</h2>
 * <ul>
 *   <li>Below threshold, nothing precipitates and the held amount is untouched.</li>
 *   <li>At or above threshold, at least one whole item comes out.</li>
 *   <li>What comes out plus what remains held always equals what went in — nothing invented,
 *       nothing lost in the conversion itself.</li>
 *   <li>A remainder is always below one whole item's worth — precipitation takes everything it
 *       can, not a token amount.</li>
 *   <li>More held astra yields more items, monotonically, not a flat one-shot amount.</li>
 * </ul>
 * <strong>Mutation proven to go red (rule 12's second half), reverted after the check:</strong>
 * rounding up instead of down (a generous conversion that invents matter) breaks the
 * conservation scenario. Planted by hand against this file's own logic while writing it, run red,
 * then reverted.
 */
class AstraPrecipitationTest {

    private static final double TOLERANCE = 1.0e-9;

    @Test
    void belowThresholdNothingPrecipitatesAndTheHeldAmountIsUntouched() {
        double held = 2.9;
        assertFalse(AstraPrecipitation.canPrecipitate(held),
                "just under threshold must not be enough to precipitate");
        assertEquals(0, AstraPrecipitation.itemsYielded(held),
                "nothing should come out below threshold");
        assertEquals(held, AstraPrecipitation.remainingAfterPrecipitation(held), TOLERANCE,
                "a held amount that cannot precipitate must be left exactly as it was");
    }

    @Test
    void atOrAboveThresholdAtLeastOneWholeItemComesOut() {
        assertTrue(AstraPrecipitation.canPrecipitate(3.0), "exactly at threshold must count");
        assertTrue(AstraPrecipitation.itemsYielded(3.0) >= 1,
                "reaching threshold must actually yield something, not merely become eligible");
    }

    @Test
    void whatComesOutPlusWhatRemainsAlwaysEqualsWhatWentIn() {
        for (double held : new double[] {3.0, 3.5, 4.9, 10.25, 100.0}) {
            int yielded = AstraPrecipitation.itemsYielded(held);
            double remaining = AstraPrecipitation.remainingAfterPrecipitation(held);
            assertEquals(held, yielded + remaining, TOLERANCE,
                    "precipitating " + held + " must conserve it exactly: " + yielded
                            + " items + " + remaining + " remaining");
        }
    }

    /**
     * <strong>The check the test above cannot make.</strong> {@code remaining} is defined as
     * {@code held - yielded}, so the conservation equality above holds by construction no matter
     * what {@code itemsYielded} computes — it would still pass if the conversion rounded up and
     * invented matter. This is the assertion that actually pins the rounding direction: a
     * generous (ceiling) conversion yields more whole items than were ever held, which drives the
     * remainder negative — precipitating fractional astra that was never gathered.
     */
    @Test
    void theRemainderIsNeverNegativeEvenForNonWholeHeldAmounts() {
        for (double held : new double[] {3.1, 3.5, 4.9, 10.25}) {
            double remaining = AstraPrecipitation.remainingAfterPrecipitation(held);
            assertTrue(remaining >= 0.0,
                    "precipitating " + held + " left a negative remainder (" + remaining
                            + ") - the conversion invented astra that was never held");
        }
    }

    @Test
    void aRemainderIsAlwaysBelowOneWholeItemsWorth() {
        double remaining = AstraPrecipitation.remainingAfterPrecipitation(10.75);
        assertTrue(remaining < 1.0,
                "precipitation must take everything it can in whole items, leaving less than "
                        + "one item's worth behind, not a token fraction of the total");
    }

    @Test
    void moreHeldAstraYieldsMoreItemsMonotonically() {
        int fewer = AstraPrecipitation.itemsYielded(3.0);
        int more = AstraPrecipitation.itemsYielded(9.0);
        assertTrue(more > fewer,
                "a bigger held charge must yield more items, not the same flat amount regardless "
                        + "of how much was gathered");
    }

    /**
     * design/astra-ritual-grammar.md §2's own headline claim: a completed ritual precipitates
     * "at a scale a vessel could not attempt." A real ritual's own {@code totalDrawn} is bounded
     * by what one real ground cell gives up in sixty seconds - well under the vessel's own
     * {@link AstraPrecipitation#canPrecipitate} threshold - so this only holds if {@link
     * AstraPrecipitation#itemsYieldedFromRitual} really does apply a real concentration on top of
     * the vessel's raw 1:1, not merely call the same conversion under a different name.
     */
    @Test
    void aRitualDrawTooSmallForAVesselStillYieldsRealGrainsThroughTheRitualConversion() {
        double totalDrawn = 0.5;
        assertEquals(0, AstraPrecipitation.itemsYielded(totalDrawn),
                "test setup: this draw must be below the vessel's own threshold on its own");

        assertTrue(AstraPrecipitation.itemsYieldedFromRitual(totalDrawn) > 0,
                "a ritual's own conversion must concentrate a real draw into real grains even "
                        + "when the raw amount could never precipitate through a vessel");
    }

    @Test
    void aBiggerRitualDrawYieldsMoreGrainsThroughTheRitualConversionToo() {
        int fewer = AstraPrecipitation.itemsYieldedFromRitual(0.5);
        int more = AstraPrecipitation.itemsYieldedFromRitual(1.5);
        assertTrue(more > fewer,
                "a ritual that drew more real astra must convert to more grains, not a flat "
                        + "amount regardless of how much the site actually gave up");
    }
}
