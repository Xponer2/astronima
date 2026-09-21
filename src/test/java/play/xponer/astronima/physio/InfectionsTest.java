package play.xponer.astronima.physio;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.pathogen.Strain;
import play.xponer.astronima.sim.pathogen.Treatment;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The real door (rule 13): not the sim mechanism in isolation, but the production list a player
 * actually gets a dose from — {@link Infections#KNOWN}, built off {@link
 * play.xponer.astronima.sim.lab.Antibiotic#all()}.
 *
 * <p>PLAN.md rule 117: three of six {@link Strain.Source} values (DUST, RECYCLER, SUIT) shipped
 * with zero coverage here for as long as the source enum itself has existed — nothing in this
 * codebase ever asked the question this file asks, the same shape rule 110/113/115/116 already
 * found for other pairs of things that were supposed to agree with each other but were never
 * actually checked against each other.
 */
class InfectionsTest {

    @Test
    void everySourceHasAtLeastOneRealTreatment() {
        List<Treatment> known = Infections.KNOWN;
        List<Strain.Source> uncovered = List.of(Strain.Source.values()).stream()
                .filter(source -> known.stream().noneMatch(treatment -> treatment.against()
                        .contains(source)))
                .toList();

        assertTrue(uncovered.isEmpty(),
                "these pathogen sources have no drug that answers them at all, so an infection "
                        + "from one of them can never be cured, only outlasted by natural immunity "
                        + "if it is even weak enough to lose to that: " + uncovered);
    }

    /**
     * Game-design audit #2, finding F: DUST/RECYCLER/SUIT/WRECK each had exactly one working
     * drug, contradicting design/pathogens.md §3.2's own stated reason for having more than one
     * antibiotic at all — "a strain that shrugged off one antimicrobial is still answerable to
     * another." One wrong guess or one missed redose ({@code Infection.stop()} marks a course
     * resistant for the rest of the bout) permanently foreclosed a cure for any single-drug
     * source. Every source now needs a real second line, not merely one.
     */
    @Test
    void everySourceIsAnsweredByAtLeastTwoRealTreatments() {
        List<Treatment> known = Infections.KNOWN;
        List<Strain.Source> singleDrug = List.of(Strain.Source.values()).stream()
                .filter(source -> known.stream().filter(treatment -> treatment.against()
                        .contains(source)).count() < 2)
                .toList();

        assertTrue(singleDrug.isEmpty(),
                "these pathogen sources have only one working drug, so one wrong guess or one "
                        + "missed redose (which marks that drug resistant for the rest of the "
                        + "bout) leaves nothing else to try, contradicting design/pathogens.md "
                        + "§3.2's own 'answerable to another' principle: " + singleDrug);
    }
}
