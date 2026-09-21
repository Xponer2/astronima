package play.xponer.astronima.sim.suit.repair;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Finding a pinhole in a glove, as the player experiences it.
 *
 * <p>This is the only repair in the suit where the work happens <em>before</em> the fix, so these
 * scenarios are about the search: can you find it by listening, does guessing cost you, and does
 * the job stay winnable when it goes badly.
 */
class GloveLeakHuntTest {

    /** Sweeps until the predicate is happy or the search has plainly failed. */
    private static boolean sweepUntil(GloveLeakHunt glove, java.util.function.Predicate<GloveLeakHunt> done) {
        for (int step = 0; step < 400; step++) {
            if (done.test(glove)) {
                return true;
            }
            glove.tick(0.05);
            if (glove.pressure() < 0.3) {
                glove.repressurise();
            }
        }
        return false;
    }

    /**
     * <strong>You can find it by listening, without being told where it is.</strong>
     *
     * <p>The whole procedure rests on this. If the bubbling did not actually lead anywhere, the
     * only winning move would be to patch at random until something stuck.
     */
    @Test
    void theBubblingLeadsYouToTheHole() {
        GloveLeakHunt glove = new GloveLeakHunt(0.63);
        assertTrue(sweepUntil(glove, g -> g.bubbling() > 0),
                "sweeping the whole seam never made a sound - then there is nothing to search by");

        // Close in the way a person actually would: keep going while it gets louder, turn round
        // when it stops, and patch once you are sitting on the peak.
        //
        // The first draft of this loop waited for a reading above 0.9 and never got one - the
        // bubbling is closeness TIMES the pressure left, so the absolute number keeps sagging
        // while you hunt. That was the test assuming a scale the player does not have. What a
        // player can see is that this reading is the best one yet, and that is what to steer by.
        double loudest = glove.bubbling();
        int reversals = 0;
        for (int step = 0; step < 600 && !glove.isComplete(); step++) {
            glove.tick(0.02);
            if (glove.pressure() < 0.5) {
                glove.repressurise();
            }
            double now = glove.bubbling();
            if (now < loudest) {
                glove.reverse();
                reversals++;
            } else {
                loudest = now;
            }
            if (reversals >= 4 && now >= loudest * 0.98) {
                glove.patch();
            }
        }
        assertTrue(glove.isComplete(),
                "following the sound to its loudest point did not find the leak - then the "
                        + "gradient is decoration and the job is guesswork");
    }

    /**
     * <strong>Patching where you first hear something puts the patch in the wrong place.</strong>
     *
     * <p>The trap the procedure is built around, and a real one: a patch laid over the edge of a
     * hole holds on the bench and splits the first time you grip something.
     */
    @Test
    void patchingAtTheFirstSoundMissesTheHole() {
        GloveLeakHunt glove = new GloveLeakHunt(0.63);
        sweepUntil(glove, g -> g.bubbling() > 0);
        glove.patch();

        assertFalse(glove.isComplete(),
                "patching at the very edge of the audible zone sealed it - then closing in "
                        + "carefully buys nothing and the search is theatre");
        assertTrue(glove.missedPatches() > 0, "and the miss should be on the record");
    }

    /**
     * <strong>A bad job is still a finished job.</strong>
     *
     * <p>{@link RepairTask} forbids stranding anybody: failure costs time and quality, never the
     * part. A player who keeps trying always gets their glove back.
     */
    @Test
    void aPlayerWhoKeepsMissingStillGetsTheGloveBackEventually() {
        GloveLeakHunt glove = new GloveLeakHunt(0.63);
        for (int attempt = 0; attempt < 6; attempt++) {
            sweepUntil(glove, g -> g.bubbling() > 0.2);
            glove.patch();
        }
        sweepUntil(glove, g -> g.bubbling() > 0.99);
        glove.patch();

        assertTrue(glove.isComplete(), "six misses left the job unwinnable");
        assertTrue(glove.quality() >= 0.4f,
                "a badly done glove fell below the usable floor, so a player could repair "
                        + "themselves into something worse than no glove at all");
    }

    /**
     * <strong>The signal fades while you hunt by it.</strong>
     *
     * <p>That is the clock on this job. Nothing stops a player searching forever; it just gets
     * quieter until they stop and re-inflate, which costs the time the whole procedure is priced
     * in.
     */
    @Test
    void searchingForeverGoesQuietUntilYouReinflate() {
        GloveLeakHunt glove = new GloveLeakHunt(0.5);
        for (int step = 0; step < 400; step++) {
            glove.tick(0.05);
        }
        assertTrue(glove.pressure() <= 0.01, "the glove never went flat, so there is no clock");
        assertTrue(sweepUntil(glove, g -> g.bubbling() > 0.5),
                "a flat glove could not be brought back, so running it down would strand you");
    }
}
