package play.xponer.astronima.sim.pathogen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Surfaces that hold a load, and the traffic between them and a pair of hands.
 *
 * <p>The scenarios here are the ones {@code design/transmission.md} could not stage before: the
 * habitat itself getting dirty, and staying dirty.
 */
class SurfaceLoadsTest {

    private static final Strain.Source BUG = Strain.Source.COMMENSAL;
    private static final long BENCH = 12345L;
    private static final long DOOR = 999L;

    private static Contamination clean() {
        return Contamination.clean(BUG);
    }

    /**
     * <strong>The half everybody forgets: it goes the other way too.</strong>
     *
     * <p>Touching a dirty bench dirties your gloves — obvious. Working at a <em>clean</em> bench
     * with a dirty glove makes the bench the problem, and it will still be the problem tomorrow
     * when you come back without gloves. That is what turns a habitat into something you can ruin
     * rather than a backdrop.
     */
    @Test
    void workingAtACleanBenchWithADirtyGloveLeavesTheBenchDirty() {
        SurfaceLoads surfaces = new SurfaceLoads();
        Contamination glove = new Contamination(BUG, 0.8);

        surfaces.work(BENCH, glove, clean(), true);

        assertFalse(surfaces.at(BENCH).isClean(),
                "the bench stayed clean - then contamination only ever flows towards the player "
                        + "and a habitat cannot be ruined by working badly in it");
        assertTrue(surfaces.at(BENCH).load() > 0.15,
                "barely anything came off, so the bench is a formality rather than a hazard");
    }

    /**
     * <strong>And coming back to it later without gloves is how it gets you.</strong>
     *
     * <p>The whole reason the surface half exists: the mistake and the consequence are separated
     * in time, which is exactly how contamination works and exactly what a dice roll cannot model.
     */
    @Test
    void theBenchYouDirtiedYesterdayInfectsYouTomorrow() {
        SurfaceLoads surfaces = new SurfaceLoads();
        // An evening's work with a plate in one hand: the glove keeps being re-dirtied, and a
        // little of it goes onto the bench every time.
        for (int pass = 0; pass < 5; pass++) {
            surfaces.work(BENCH, new Contamination(BUG, 1.0), clean(), true);
        }
        assertTrue(surfaces.at(BENCH).isInfectious(),
                "a whole session of gloved work left a bench nobody could catch anything from");

        // Overnight, indoors. It is still there.
        surfaces.decay(3600, Contamination.HABITAT_HALF_LIFE);
        assertFalse(surfaces.at(BENCH).isClean(), "an hour indoors and the bench cleaned itself");

        // Back the next morning, bare-handed. Four touches of a bench left dirty overnight, and
        // the third one is 0.34 - just under. That margin is exactly what the biomonitor exists
        // to show, so the test is specific about it rather than touching ten times to be safe.
        Contamination skin = clean();
        for (int touch = 0; touch < 4; touch++) {
            skin = surfaces.work(BENCH, clean(), skin, false).skin();
        }
        assertTrue(skin.isInfectious(),
                "working bare-handed at a bench you contaminated yesterday did nothing - then "
                        + "the mistake and the consequence can never be separated in time, which "
                        + "is the only thing that makes this a hazard rather than a dice roll");
    }

    /**
     * <strong>Gloves work both ways: they also stop you dirtying the room.</strong>
     */
    @Test
    void cleanGlovesKeepACleanRoomClean() {
        SurfaceLoads surfaces = new SurfaceLoads();
        Contamination skin = clean();
        for (int touch = 0; touch < 10; touch++) {
            skin = surfaces.work(DOOR, clean(), skin, true).skin();
        }
        assertTrue(surfaces.isEmpty(),
                "ten touches with clean gloves dirtied the door anyway - then nothing a player "
                        + "does keeps a room clean and the whole loadout is pointless");
        assertTrue(skin.isClean(), "and nothing should have reached them either");
    }

    /**
     * <strong>A surface that has weathered clean is forgotten, not remembered as zero.</strong>
     *
     * <p>A habitat is thousands of blocks and a player brushes against them constantly. Keeping an
     * entry for every position anybody ever touched would grow the save forever with information
     * nobody can act on.
     */
    @Test
    void aSurfaceThatWeatheredCleanStopsBeingStoredAtAll() {
        SurfaceLoads surfaces = new SurfaceLoads();
        surfaces.set(BENCH, new Contamination(BUG, 0.6));
        assertEquals(1, surfaces.size(), "a dirtied surface was not recorded");

        assertTrue(surfaces.decay(1800, Contamination.VACUUM_HALF_LIFE),
                "half an hour of vacuum changed nothing on an exposed surface");
        assertTrue(surfaces.isEmpty(),
                "the entry survived after weathering clean - a habitat would accumulate a "
                        + "permanent map of every surface anyone has ever touched");
    }

    /** <strong>Wiping a surface forgets it too</strong> — a sparse map goes dense one zero at a time. */
    @Test
    void wipingASurfaceRemovesItRatherThanStoringAZero() {
        SurfaceLoads surfaces = new SurfaceLoads();
        surfaces.set(BENCH, new Contamination(BUG, 0.9));
        surfaces.set(BENCH, clean());

        assertTrue(surfaces.isEmpty(), "a wiped surface is still taking up room in the save");
        assertTrue(surfaces.at(BENCH).isClean(), "and it should read clean");
    }

    /**
     * <strong>An unrecorded surface is clean, not an error.</strong>
     *
     * <p>Every block in the world is a legal question and almost none of them have an entry. If
     * asking cost a null check at every call site, one of them would eventually be missed.
     */
    @Test
    void askingAboutASurfaceNobodyHasTouchedAnswersClean() {
        assertTrue(new SurfaceLoads().at(-4_000_000L).isClean(),
                "an untouched surface did not come back clean");
    }

    /**
     * <strong>The habitat keeps what the vacuum takes away.</strong>
     *
     * <p>Same spill, same time, two places — which is what makes <em>where</em> you do your dirty
     * work a decision rather than scenery.
     */
    @Test
    void theSameSpillOutlivesYouIndoorsAndNotOutside() {
        SurfaceLoads outside = new SurfaceLoads();
        SurfaceLoads inside = new SurfaceLoads();
        outside.set(BENCH, new Contamination(BUG, 1.0));
        inside.set(BENCH, new Contamination(BUG, 1.0));

        outside.decay(600, Contamination.VACUUM_HALF_LIFE);
        inside.decay(600, Contamination.HABITAT_HALF_LIFE);

        assertFalse(outside.at(BENCH).isInfectious(),
                "ten minutes outside left an infectious surface - then doing dirty work outside "
                        + "buys nothing and there is no cheap answer at all");
        assertTrue(inside.at(BENCH).isInfectious(),
                "the indoor bench cleaned itself, so keeping a tidy habitat is worth nothing");
    }
}
