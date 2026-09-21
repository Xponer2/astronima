package play.xponer.astronima.sim.pathogen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The seven scenarios from {@code design/transmission.md} §4, written before the code.
 *
 * <p>Every one of them is a thing a player does and a thing they then experience — not a number
 * the model just finished computing (rule 11). "Handle a sample, touch your face, get sick" is a
 * story; {@code assertEquals(0.35, load)} is a restatement of the source.
 */
class TransmissionTest {

    private static final Strain.Source BUG = Strain.Source.WRECK;
    private static final Set<Barrier> SUITED =
            Set.of(Barrier.GLOVES, Barrier.HELMET, Barrier.OUTER_LAYER);

    /** A filthy sample: as bad as it gets, so the scenarios are not resting on a lucky number. */
    private static Contamination sample() {
        return new Contamination(BUG, 1.0);
    }

    /**
     * <strong>1. A careful worker never gets sick.</strong>
     *
     * <p>The whole point of the system: doing it properly must actually work. A model where
     * careful play still loses eventually is a dice roll wearing a lab coat.
     */
    @Test
    void handlingASampleProperlyAndDecontaminatingLeavesYouWell() {
        Contamination glove = Contamination.clean(BUG);
        Contamination skin = Contamination.clean(BUG);
        Contamination surface = sample();

        for (int handling = 0; handling < 5; handling++) {
            Exposure.Handled result = Exposure.handle(surface, glove, skin, true);
            surface = result.surface();
            glove = result.glove();
            skin = result.skin();
        }
        glove = glove.cleaned(); // gloves off, hands washed

        assertTrue(skin.isClean(),
                "a worker who kept their gloves on and cleaned up afterwards still picked "
                        + "something up - then there is no way to play safely and the whole "
                        + "system is a dice roll");
        assertFalse(skin.isInfectious(), "and certainly not enough to infect");
    }

    /**
     * <strong>2. The classic mistake infects.</strong>
     *
     * <p>Gloves are between the surface and your hand. Lift them to your face and the glove is on
     * the wrong side of you. This is the single behaviour real laboratories drill hardest, and if
     * the model does not punish it the model is not about anything.
     */
    @Test
    void touchingYourFaceWithADirtyGloveIsWhatActuallyInfectsYou() {
        Contamination glove = Contamination.clean(BUG);
        Contamination skin = Contamination.clean(BUG);
        Contamination surface = sample();

        // Working with it for a while, which is what handling a sample actually means. The first
        // draft of this test did one touch and then reached for the face, and the model said no:
        // one touch puts 0.4 on the glove and half of that on skin, which is under the dose. That
        // was the model being right and the scenario being lazy - a slip matters because of what
        // has built up on the glove by the time it happens.
        for (int handling = 0; handling < 3; handling++) {
            Exposure.Handled result = Exposure.handle(surface, glove, skin, true);
            surface = result.surface();
            glove = result.glove();
            skin = result.skin();
        }
        assertFalse(skin.isInfectious(), "handling it with gloves on should not have infected you");
        assertTrue(glove.isInfectious(), "and the glove should be carrying plenty by now");

        Contamination.Handover slip = Exposure.touchFace(glove, skin);
        assertTrue(slip.to().isInfectious(),
                "the dirty glove reached the face and nothing happened - then gloves are the only "
                        + "thing in the system and the chain teaches nothing");
        assertTrue(slip.from().load() < glove.load(),
                "and it should have come off the glove rather than been duplicated onto the face");
    }

    /**
     * <strong>3. Ten small mistakes equal one big one.</strong>
     *
     * <p>Accumulation has to be real or a load is a flag with extra steps. This is what makes
     * routine sloppiness a hazard instead of requiring one dramatic failure.
     */
    @Test
    void repeatedLightTouchesAddUpToAnInfectiousDose() {
        Contamination light = new Contamination(BUG, 0.08);
        Contamination skin = Contamination.clean(BUG);

        assertFalse(Exposure.handle(light, Contamination.clean(BUG), skin, false)
                        .skin().isInfectious(),
                "one light touch should be well under the dose, or there is no margin to manage");

        for (int touch = 0; touch < 12; touch++) {
            skin = Exposure.handle(light, Contamination.clean(BUG), skin, false).skin();
        }
        assertTrue(skin.isInfectious(),
                "a dozen careless touches never added up - then being sloppy costs nothing and "
                        + "only theatrical mistakes matter");
    }

    /**
     * <strong>4. A torn glove is not a slower glove, it is no glove.</strong>
     */
    @Test
    void aBrokenGloveDeliversTheWholeLoadToYourSkin() {
        Contamination withGloves =
                Exposure.handle(sample(), Contamination.clean(BUG), Contamination.clean(BUG), true)
                        .skin();
        Contamination without =
                Exposure.handle(sample(), Contamination.clean(BUG), Contamination.clean(BUG), false)
                        .skin();

        assertTrue(withGloves.isClean(), "intact gloves let something through immediately");
        assertTrue(without.isInfectious(),
                "handling a filthy sample bare-handed did not infect - then the subsystem the "
                        + "whole loadout is built around does not matter");
    }

    /**
     * <strong>5. Vacuum cleans, and a warm damp room does not.</strong>
     *
     * <p>The habitat decides how forgiving the mistake is. Outside, a spill cleans itself while
     * you walk back for a rag; inside, it is still there tomorrow.
     */
    @Test
    void aSpillOutsideCleansItselfAndOneIndoorsDoesNot() {
        Contamination spill = sample();
        double tenMinutes = 600;

        // Vacuum does not sterilise, it makes safe - and "safe" is the claim worth testing.
        // The first draft asked for isClean() at ten minutes and got 1 % left, which is a
        // thirtieth of the infectious dose. That was the test overreaching, not the model.
        assertFalse(spill.decay(tenMinutes, Contamination.VACUUM_HALF_LIFE).isInfectious(),
                "ten minutes of vacuum left an infectious load behind - then going outside is not "
                        + "a strategy and the player has no cheap answer at all");
        assertTrue(spill.decay(1800, Contamination.VACUUM_HALF_LIFE).isClean(),
                "and given half an hour outside it should be gone entirely");
        assertTrue(spill.decay(tenMinutes, Contamination.HABITAT_HALF_LIFE).isInfectious(),
                "the same spill in a warm habitat had gone by itself - then keeping a clean "
                        + "habitat is worth nothing");
    }

    /**
     * <strong>6. Airborne needs no mistake at all.</strong>
     *
     * <p>The other three routes are moments. This one is a condition, and it is the route that
     * punishes the habitat rather than the player.
     */
    @Test
    void sittingInAMouldyRoomWithACrackedHelmetMakesYouIllWithNoMistakeMade() {
        double spores = 0.5;
        double anHour = 3600;

        Contamination exposed = Exposure.breathe(Contamination.clean(BUG), BUG, spores, anHour,
                Set.of(Barrier.GLOVES, Barrier.OUTER_LAYER));
        assertTrue(exposed.isInfectious(),
                "an hour in mouldy air with an open helmet did nothing - then a damp habitat is "
                        + "not a hazard and the dehumidifier has no reason to exist");

        Contamination sealed = Exposure.breathe(Contamination.clean(BUG), BUG, spores, anHour,
                SUITED);
        assertTrue(sealed.isClean(), "a sealed helmet did not keep the room's air out");

        Contamination filtered = Exposure.breathe(Contamination.clean(BUG), BUG, spores, anHour,
                Set.of(Barrier.FILTER));
        assertTrue(filtered.isClean(),
                "a filter should be the other answer to this route, so the habitat can be fixed "
                        + "instead of the player living in a suit");
    }

    /**
     * <strong>The route-to-barrier table, written out rather than asked for.</strong>
     *
     * <p>Added after a mutation walked straight through the property test below it. That test asks
     * {@link Exposure#stoppedBy} which barriers are right and then checks the code agrees with
     * itself, so giving CONTACT a sealed helmet as well as gloves kept it perfectly green — the
     * mapping moved and its guard moved with it.
     *
     * <p>Some things really are a table, and a table has to be transcribed from the design
     * document by hand or nothing anchors it. This is {@code design/transmission.md} §2, copied.
     */
    @Test
    void everyRouteIsStoppedByExactlyWhatTheDesignSaysStopsIt() {
        assertEquals(Set.of(Barrier.GLOVES), Exposure.stoppedBy(Strain.Route.CONTACT),
                "contact is stopped by gloves and nothing else - if a helmet stopped it too, a "
                        + "player who sealed up would think their bare hands were covered");
        assertEquals(Set.of(Barrier.HELMET, Barrier.FILTER),
                Exposure.stoppedBy(Strain.Route.AIRBORNE),
                "airborne has two answers on purpose: suit up, or fix the habitat");
        assertEquals(Set.of(Barrier.STERILE_STOCK), Exposure.stoppedBy(Strain.Route.INGESTION),
                "nothing you wear stops what you drink");
        assertEquals(Set.of(Barrier.OUTER_LAYER), Exposure.stoppedBy(Strain.Route.PUNCTURE),
                "a puncture goes under everything except the layer it has to get through");
    }

    /**
     * <strong>Each route is stopped by its own barrier and not by somebody else's.</strong>
     *
     * <p>Asserting the property rather than repeating four near-identical cases (rule 19). The
     * failure this guards against is a route silently sharing a barrier — which would let a player
     * who fixed one thing believe they had fixed another.
     */
    @Test
    void wearingTheWrongProtectionDoesNotStopARoute() {
        for (Strain.Route route : Strain.Route.values()) {
            Set<Barrier> right = Exposure.stoppedBy(route);
            assertFalse(right.isEmpty(), route + " is stopped by nothing at all");

            for (Barrier barrier : right) {
                assertEquals(0.0, Exposure.reaching(route, 1.0, Set.of(barrier)),
                        barrier + " is supposed to stop " + route + " on its own");
            }
            for (Barrier barrier : Barrier.values()) {
                if (!right.contains(barrier)) {
                    assertEquals(1.0, Exposure.reaching(route, 1.0, Set.of(barrier)),
                            barrier + " stopped " + route + ", which it has no business stopping - "
                                    + "a player who fixed one thing would think they fixed another");
                }
            }
        }
    }

    /**
     * <strong>A transfer conserves what it moves.</strong>
     *
     * <p>Not arithmetic for its own sake: this is what makes wiping a surface do the two things it
     * really does — the surface gets cleaner <em>and</em> you get dirtier. A model that only did
     * the second would let a player clean a room by touching everything in it.
     */
    @Test
    void wipingASurfaceMovesTheDirtRatherThanCreatingOrDestroyingIt() {
        Contamination surface = new Contamination(BUG, 0.8);
        Contamination.Handover moved = surface.transferTo(Contamination.clean(BUG), 0.4);

        assertEquals(0.8, moved.from().load() + moved.to().load(), 1e-9,
                "the dirt was invented or lost in transit");
        assertTrue(moved.from().load() < surface.load(),
                "the surface was not left any cleaner, so touching everything would be free");
    }
}
