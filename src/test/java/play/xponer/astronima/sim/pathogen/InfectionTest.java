package play.xponer.astronima.sim.pathogen;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.physio.Ailment;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An illness, as the person having it experiences it.
 *
 * <p>Written from {@code design/pathogens.md} §4 before the model was, and every case here is a
 * thing a player does rather than a number the code produced (rule 11): leave it alone, rest,
 * guess at a treatment, stop taking it because you feel better.
 */
class InfectionTest {

    private static final double HEALTHY = 0.85;
    private static final double EXHAUSTED = 0.15;

    private static Strain mild() {
        return new Strain("B-2", Strain.Source.CRYOPHILIC, Strain.Route.CONTACT,
                60, 25, 0.35,
                Map.of(Strain.Stage.EARLY, List.of(Ailment.UNKNOWN_INFECTION),
                        Strain.Stage.ESTABLISHED, List.of(Ailment.NOISE_FATIGUE),
                        Strain.Stage.SEVERE, List.of(Ailment.HYPOXIA)));
    }

    private static Strain aggressive() {
        return new Strain("W-1", Strain.Source.WRECK, Strain.Route.AIRBORNE,
                20, 25, 0.95,
                Map.of(Strain.Stage.EARLY, List.of(Ailment.UNKNOWN_INFECTION),
                        Strain.Stage.SEVERE, List.of(Ailment.HYPOXIA)));
    }

    private static void run(Infection infection, double seconds, double immunity) {
        for (double at = 0; at < seconds; at += 1) {
            infection.step(1, immunity);
        }
    }

    /**
     * <strong>Silent, so the cause is not obviously the thing you just did.</strong>
     *
     * <p>A timer starts when you can see it start. This is the whole opening move of the tier: by
     * the time you feel anything you have done a hundred other things, and working out which one it
     * was is the game.
     */
    @Test
    void anInfectionShowsNothingWhileItIsIncubating() {
        // A strain that would tear through its stages in seconds, given a long time to hide in.
        // The first version of this used the mild strain over a minute - which could not have
        // advanced a stage in that time anyway, so deleting the incubation check left it green.
        // A guard that passes against the code being wrong is measuring something else (rule 12).
        Strain sneaky = new Strain("C-9", Strain.Source.COMMENSAL, Strain.Route.AIRBORNE,
                300, 2, 0.95,
                Map.of(Strain.Stage.EARLY, List.of(Ailment.UNKNOWN_INFECTION),
                        Strain.Stage.SEVERE, List.of(Ailment.HYPOXIA)));
        Infection infection = new Infection(sneaky);
        run(infection, 299, EXHAUSTED);
        assertTrue(infection.isIncubating());
        assertEquals(Strain.Stage.HIDDEN, infection.stage(),
                "it advanced through its stages while it was supposed to be hiding");
        assertTrue(infection.symptoms().isEmpty(),
                "it started showing before its incubation was up, so the player can name the cause"
                        + " by remembering what they just touched");

        // And once the window is over, the same strain moves fast - so this is a hidden period,
        // not a slow one.
        run(infection, 20, EXHAUSTED);
        assertTrue(infection.stage().isShowing());
    }

    /** Left alone in a body that cannot fight it, it gets worse, and it keeps what it had. */
    @Test
    void leftAloneItWorsensAndEachStageAddsToTheLast() {
        Infection infection = new Infection(mild());
        run(infection, 200, EXHAUSTED);
        assertTrue(infection.stage().ordinal() >= Strain.Stage.ESTABLISHED.ordinal(),
                "three minutes untreated and it is only at " + infection.stage());
        assertTrue(infection.symptoms().contains(Ailment.UNKNOWN_INFECTION),
                "it dropped its first symptom on the way, so it reads as a different illness"
                        + " rather than a worse one");
        assertTrue(infection.symptoms().size() > 1);
    }

    /**
     * <strong>Sometimes the correct answer is nothing</strong>, and knowing that is knowledge.
     */
    @Test
    void aRestedBodyThrowsOffAMildStrainUnaided() {
        Infection infection = new Infection(mild());
        run(infection, 400, HEALTHY);
        assertTrue(infection.isCleared(),
                "a healthy person could not shake a mild infection, so the only answer to any"
                        + " illness is a dose and the immune system is decoration");
    }

    /** The same strain, the same time, an exhausted body: the opposite outcome from one number. */
    @Test
    void theSameStrainBeatsAnExhaustedBody() {
        Infection infection = new Infection(mild());
        run(infection, 400, EXHAUSTED);
        assertFalse(infection.isCleared());
        assertTrue(infection.stage().isShowing());
    }

    /** And immunity is not a get-out: an aggressive strain beats a healthy body. */
    @Test
    void beingHealthyIsNotImmunity() {
        Infection infection = new Infection(aggressive());
        run(infection, 200, HEALTHY);
        assertFalse(infection.isCleared(),
                "a wreck contaminant lost to a well-rested person, so rest is a shield and there is"
                        + " no reason to build a medical bay");
    }

    @Test
    void theRightTreatmentTakenToTheEndClearsIt() {
        Strain strain = mild();
        Treatment right = new Treatment("cryophile antimicrobial", 0.9, 60,
                Set.of(Strain.Source.CRYOPHILIC));
        Infection infection = new Infection(strain);
        run(infection, 120, EXHAUSTED);
        infection.begin(right);
        run(infection, 300, EXHAUSTED);
        assertTrue(infection.isCleared(), "the right treatment, finished, did not clear it");
        assertTrue(infection.resistances().isEmpty(), "a cure bred resistance");
    }

    /**
     * <strong>The trap that punishes a guess.</strong>
     *
     * <p>A wrong course is a full course of selection pressure with no kill at all, and it costs
     * that treatment for ever against this organism. This is what makes the assay bench worth
     * building rather than guessing twice.
     */
    @Test
    void theWrongTreatmentBreedsResistanceToItself() {
        Strain strain = mild();
        Treatment wrong = new Treatment("wreck antiviral", 0.9, 60, Set.of(Strain.Source.WRECK));
        Infection infection = new Infection(strain);
        run(infection, 120, EXHAUSTED);
        infection.begin(wrong);
        run(infection, 90, EXHAUSTED);
        infection.stop();
        assertTrue(infection.isResistantTo(wrong));

        // And it stays useless afterwards, even if you were somehow right about it later.
        infection.begin(wrong);
        Strain.Stage before = infection.stage();
        run(infection, 120, EXHAUSTED);
        assertTrue(infection.stage().ordinal() >= before.ordinal(),
                "a treatment the organism has already shrugged off started working again");
    }

    /** Stopping a course that <em>was</em> working, because you felt better, does the same. */
    @Test
    void stoppingEarlyBreedsResistanceToo() {
        Strain strain = mild();
        Treatment right = new Treatment("cryophile antimicrobial", 0.9, 120,
                Set.of(Strain.Source.CRYOPHILIC));
        Infection infection = new Infection(strain);
        run(infection, 120, EXHAUSTED);
        infection.begin(right);
        run(infection, 30, EXHAUSTED);
        assertFalse(infection.courseFinished());
        infection.stop();
        assertTrue(infection.isResistantTo(right),
                "abandoning a course halfway cost nothing, so there is no reason to finish one");
    }

    /**
     * <strong>Resistance belongs to the pair, not to the organism.</strong>
     *
     * <p>A strain that shrugged off one antimicrobial is still answerable to another — which is the
     * entire reason for having more than one.
     */
    @Test
    void aResistantStrainIsStillAnswerableToSomethingElse() {
        Strain strain = mild();
        Treatment wrong = new Treatment("wreck antiviral", 0.9, 60, Set.of(Strain.Source.WRECK));
        Treatment right = new Treatment("cryophile antimicrobial", 0.9, 60,
                Set.of(Strain.Source.CRYOPHILIC));
        Infection infection = new Infection(strain);
        run(infection, 120, EXHAUSTED);
        infection.begin(wrong);
        run(infection, 90, EXHAUSTED);
        infection.stop();

        infection.begin(right);
        run(infection, 400, EXHAUSTED);
        assertFalse(infection.isResistantTo(right));
        assertTrue(infection.isCleared(),
                "one failed guess made the organism untreatable, so a mistake is a death sentence"
                        + " rather than a lesson");
    }

    /**
     * <strong>A drug does not need the immune system's permission.</strong>
     *
     * <p>{@code Chronic.MARROW_IMMUNITY_FACTOR} (0.45) can put a scarred body's best possible
     * natural immunity (0.85 rested) at 0.3825 - below even {@code Pathogens.DUST}'s own 0.5
     * virulence, so a scarred player can never win that fight on rest and food alone (proven
     * below). {@code Infection.step}'s {@code help} term comes from the treatment, added
     * separately from {@code immunity} rather than multiplied through it, so a real course still
     * works at full strength regardless of how damaged the marrow is - the drug does not route
     * through the immune system it is compensating for. PLAN.md rule 117 closed the matching real
     * gap: before it, no drug's {@code against} set actually named {@code Strain.Source.DUST} at
     * all, so this mechanism being sound was never enough by itself.
     */
    @Test
    void aMarrowScarredBodyStillLosesTheFightUnaidedButADrugStillWorks() {
        play.xponer.astronima.sim.physio.Chronic chronic =
                new play.xponer.astronima.sim.physio.Chronic();
        chronic.strain(play.xponer.astronima.sim.physio.Chronic.Condition.MARROW_DAMAGE,
                5000); // 5000 * INSULT_PER_SECOND (0.00033) = 1.65, past SCARRING_THRESHOLD (1.0)
        assertTrue(chronic.hasScarred(
                play.xponer.astronima.sim.physio.Chronic.Condition.MARROW_DAMAGE));
        double scarredBestImmunity = HEALTHY * chronic.immunityFactor();

        Infection unaided = new Infection(Pathogens.DUST);
        run(unaided, 2000, scarredBestImmunity);
        assertFalse(unaided.isCleared(),
                "a scarred body beat dust unaided, so the marrow scar (PLAN.md rule around "
                        + "design/chronic.md) does nothing and was never really permanent");

        Infection treated = new Infection(Pathogens.DUST);
        run(treated, 120, scarredBestImmunity); // let it establish first, same as every other case
        Treatment narrowSpectrum = new Treatment("narrow-spectrum", 0.9, 120,
                Set.of(Strain.Source.CRYOPHILIC, Strain.Source.DUST));
        treated.begin(narrowSpectrum);
        run(treated, 400, scarredBestImmunity);
        assertTrue(treated.isCleared(),
                "the right drug, finished, did not clear an infection a scarred body cannot beat "
                        + "on its own - which would make marrow damage a life sentence for any "
                        + "strain sharing this shape, not a moved line");
    }

    /** A cleared infection stays cleared; nothing keeps ticking on a person who is well. */
    @Test
    void aClearedInfectionStaysGone() {
        Infection infection = new Infection(mild());
        run(infection, 400, HEALTHY);
        assertTrue(infection.isCleared());
        run(infection, 400, EXHAUSTED);
        assertTrue(infection.isCleared());
        assertTrue(infection.symptoms().isEmpty());
    }
}
