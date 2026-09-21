package play.xponer.astronima.client;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.client.MusicSelection.Bucket;
import play.xponer.astronima.client.MusicSelection.Situation;
import play.xponer.astronima.client.MusicSelection.Track;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MusicSelectionTest {

    @Test
    void theMenuWinsOverEverythingElse() {
        assertEquals(Bucket.MENU, MusicSelection.bucketFor(
                new Situation(true, false, false, true, true)),
                "in the menu, nothing about a world in progress should matter");
    }

    @Test
    void aMagicVeinWinsOverBeingDeepAndDark() {
        // The exact situation a real ice lens sits in: no sky, genuinely deep. It still reads
        // as the vein, because that is the more specific fact about the place (rule 16 - an
        // identifier names one thing, and here the more specific one has to win consistently).
        assertEquals(Bucket.MAGIC_VEIN, MusicSelection.bucketFor(
                new Situation(false, false, true, true, true)));
    }

    @Test
    void deepWithNoSkyIsDangerousDepth() {
        assertEquals(Bucket.DANGEROUS_DEPTH, MusicSelection.bucketFor(
                new Situation(false, false, true, false, true)));
    }

    @Test
    void shallowWithNoSkyIsStillDayOrNight() {
        // A sealed base with no open sky but not "deep" - an ordinary habitat, not a hazard.
        assertEquals(Bucket.DAY, MusicSelection.bucketFor(
                new Situation(false, false, true, false, false)));
        assertEquals(Bucket.NIGHT, MusicSelection.bucketFor(
                new Situation(false, false, false, false, false)));
    }

    @Test
    void openSkyIsDayOrNightRegardlessOfDepth() {
        assertEquals(Bucket.DAY, MusicSelection.bucketFor(
                new Situation(false, true, true, false, true)));
        assertEquals(Bucket.NIGHT, MusicSelection.bucketFor(
                new Situation(false, true, false, false, true)));
    }

    @Test
    void everyBucketHasAtLeastOneTrackAndTheRightOnes() {
        assertEquals(List.of(Track.DEEP_SPACE_DRIFT, Track.QUIET_SPACE_VOID, Track.VAST_SILENCE),
                MusicSelection.tracksFor(Bucket.MENU));
        assertEquals(List.of(Track.CRYSTAL_CAVE), MusicSelection.tracksFor(Bucket.MAGIC_VEIN));
        assertEquals(List.of(Track.COSMIC_VOID), MusicSelection.tracksFor(Bucket.DANGEROUS_DEPTH));
        assertEquals(List.of(Track.COSMIC_SURVIVAL, Track.QUIET_COSMIC_PADS),
                MusicSelection.tracksFor(Bucket.DAY));
        assertEquals(List.of(Track.NIGHT_SPACE_AMBIENT, Track.QUIET_COSMIC_PADS),
                MusicSelection.tracksFor(Bucket.NIGHT));
    }

    @Test
    void pickIsStableForTheSameIndexAndWrapsAroundThePool() {
        assertEquals(Track.DEEP_SPACE_DRIFT, MusicSelection.pick(Bucket.MENU, 0));
        assertEquals(Track.QUIET_SPACE_VOID, MusicSelection.pick(Bucket.MENU, 1));
        assertEquals(Track.VAST_SILENCE, MusicSelection.pick(Bucket.MENU, 2));
        // Wraps rather than throwing - a session-length counter should never be able to crash
        // this, whatever value it has accumulated.
        assertEquals(Track.DEEP_SPACE_DRIFT, MusicSelection.pick(Bucket.MENU, 3));
        assertEquals(Track.VAST_SILENCE, MusicSelection.pick(Bucket.MENU, -1),
                "negative indices wrap too, rather than throwing");
    }

    @Test
    void aSingleTrackBucketAlwaysPicksItsOneTrack() {
        for (int i = -3; i <= 3; i++) {
            assertTrue(MusicSelection.pick(Bucket.MAGIC_VEIN, i) == Track.CRYSTAL_CAVE);
        }
    }
}
