package play.xponer.astronima.sim.pathogen;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.physio.Ailment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The organisms themselves, and the one rule that keeps a disease from being a debuff bar. */
class StrainTest {

    private static final Path MAIN = Path.of("src/main/java/play/xponer/astronima");

    /**
     * <strong>Every symptom is borrowed from something the environment can also do.</strong>
     *
     * <p>This is the hook the whole tier hangs on. An infection has to first read as <em>"the room
     * is doing something to me"</em>, so the player checks the atmosphere, finds nothing wrong, and
     * has to work out that the thing wrong with them is not the room.
     *
     * <p>A symptom that only ever comes from a disease would be a label saying <em>you are ill</em>
     * — which is the debuff bar wearing a costume, and it would hand the player the diagnosis the
     * medical tier exists to make them earn.
     *
     * <p>{@code UNKNOWN_INFECTION} is the deliberate exception: it is the readout admitting it does
     * not know, which is the opposite of naming the cause.
     */
    @Test
    void everySymptomIsOneSomethingElseCanAlsoCause() throws IOException {
        List<String> elsewhere = new ArrayList<>();
        try (Stream<Path> found = Files.walk(MAIN)) {
            for (Path file : found.filter(at -> at.toString().endsWith(".java")).toList()) {
                if (file.toString().replace('\\', '/').contains("/sim/pathogen/")) {
                    continue;                   // a pathogen citing itself proves nothing
                }
                elsewhere.add(Files.readString(file));
            }
        }
        List<String> invented = new ArrayList<>();
        for (Strain strain : Pathogens.all()) {
            for (Ailment symptom : strain.everySymptom()) {
                if (symptom == Ailment.UNKNOWN_INFECTION) {
                    continue;
                }
                boolean caused = elsewhere.stream()
                        .anyMatch(source -> source.contains("Ailment." + symptom.name()));
                if (!caused) {
                    invented.add(strain.designator() + " shows " + symptom.name()
                            + ", which nothing else in the game causes");
                }
            }
        }
        assertTrue(invented.isEmpty(),
                "these symptoms exist only as a sign of infection, so they tell the player they"
                        + " are ill instead of making them find out: " + invented);
    }

    /** Worsening adds; it never swaps. A swapped symptom reads as a second illness. */
    @Test
    void aWorseStageKeepsWhatTheEarlierOnesShowed() {
        for (Strain strain : Pathogens.all()) {
            List<Ailment> early = strain.showing(Strain.Stage.EARLY);
            List<Ailment> late = strain.showing(Strain.Stage.SEVERE);
            assertTrue(late.containsAll(early),
                    strain.designator() + " drops " + early + " on the way to " + late);
            assertTrue(late.size() > early.size(),
                    strain.designator() + " gets no worse as it progresses, so there is no reason"
                            + " to treat it early");
        }
    }

    @Test
    void nothingIsShowingWhileAStrainIsHidden() {
        for (Strain strain : Pathogens.all()) {
            assertTrue(strain.showing(Strain.Stage.HIDDEN).isEmpty(),
                    strain.designator() + " shows something while it is supposed to be hidden");
        }
    }

    /**
     * The three sources have to behave differently, or there is one disease with three names.
     *
     * <p>Asserted as an ordering rather than as figures: the wreck contaminant is the aggressive
     * one and the cryophile is the slow one, and that relationship is the design (§1) rather than
     * any particular number.
     */
    @Test
    void theThreeSourcesAreActuallyDifferentDiseases() {
        assertTrue(Pathogens.WRECK.virulence() > Pathogens.COMMENSAL.virulence(),
                "a failed bio-payload is no worse than your own flora turning");
        assertTrue(Pathogens.COMMENSAL.virulence() > Pathogens.CRYOPHILE.virulence());
        assertTrue(Pathogens.COMMENSAL.incubationSeconds()
                        > Pathogens.WRECK.incubationSeconds(),
                "the one that grew in your habitat announces itself faster than the one you were"
                        + " stabbed with, which is backwards");
        assertTrue(Pathogens.CRYOPHILE.virulence() < Immunity.RESTED,
                "the first strain a player meets beats a rested body, so 'sometimes do nothing' is"
                        + " never the right answer and the immune system is decoration");
        assertTrue(Pathogens.WRECK.virulence() > Immunity.RESTED,
                "a wreck contaminant loses to rest, so there is no reason to build a medical bay");
    }

    /** Two strains must not share a designator, or the readout names two things the same. */
    @Test
    void everyStrainHasItsOwnName() {
        List<String> seen = new ArrayList<>();
        for (Strain strain : Pathogens.all()) {
            assertTrue(!seen.contains(strain.designator()),
                    "two organisms are both called " + strain.designator());
            seen.add(strain.designator());
        }
    }
}
