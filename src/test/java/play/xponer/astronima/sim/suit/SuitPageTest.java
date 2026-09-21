package play.xponer.astronima.sim.suit;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The suit's guide lists every subsystem the suit actually has.
 *
 * <p>Written straight after adding the seventh one. The sealed gloves went into the enum, into the
 * repair dispatcher, into the wear table and into a new procedure — and a guide page listing six
 * parts would have stayed green through all of it, because prose is not checked. A player reading
 * that page would have concluded the glove fault they were looking at did not exist.
 *
 * <p>This is the same shape as {@code LadderPageTest} and for the same reason (rule 29): a
 * document that names things has to be checked against the things.
 */
class SuitPageTest {

    private static final Path ENGLISH = Path.of(
            "src/main/resources/assets/astronima/codex/start/suit.md");
    private static final Path RUSSIAN = Path.of(
            "src/main/resources/assets/astronima/codex/start/suit.ru.md");

    @Test
    void theGuideNamesEverySubsystemAndTheThingThatFixesIt() throws IOException {
        // The TABLE, not the page. The first version asked whether the name appeared anywhere,
        // and deleting the gloves row left it green - because the page also names the gloves in
        // the list of repair procedures further down. "Mentioned somewhere" is not the claim
        // worth making; "has a row saying what breaks and what fixes it" is.
        List<String> rows = Files.readString(ENGLISH).lines()
                .filter(line -> line.startsWith("| **"))
                .toList();
        List<String> missing = new ArrayList<>();
        for (SuitSubsystem subsystem : SuitSubsystem.values()) {
            String row = rows.stream()
                    .filter(line -> line.startsWith("| **" + subsystem.displayName() + "**"))
                    .findFirst().orElse(null);
            if (row == null) {
                missing.add(subsystem.displayName() + " (no row at all)");
            } else if (!row.contains(subsystem.repairPart())) {
                missing.add(subsystem.displayName() + " (its row does not name the "
                        + subsystem.repairPart() + ")");
            }
        }
        assertTrue(missing.isEmpty(),
                "the suit page does not mention these, so a player reading it would conclude the "
                        + "fault in front of them does not exist: " + missing);
    }

    /**
     * <strong>And the count in the opening line is the real count.</strong>
     *
     * <p>"Seven separate machines strapped to a person" is the sentence that sets a player's
     * expectation of how much work the suit is. It was six until recently, and a sentence with the
     * wrong number in it is worse than no number: it reads as authoritative.
     */
    @Test
    void theGuideSaysHowManyPartsThereActuallyAre() throws IOException {
        String spelled = switch (SuitSubsystem.values().length) {
            case 5 -> "five";
            case 6 -> "six";
            case 7 -> "seven";
            case 8 -> "eight";
            default -> String.valueOf(SuitSubsystem.values().length);
        };
        assertTrue(Files.readString(ENGLISH).contains(spelled + " separate machines"),
                "the suit page does not say there are " + spelled + " parts, which is how many "
                        + "there are");
    }

    /** The Russian page has to list them all too, or the mod is wrong in one language only. */
    @Test
    void theRussianGuideHasARowForEverySubsystemAsWell() throws IOException {
        long rows = Files.readString(RUSSIAN).lines()
                .filter(line -> line.startsWith("| **") && !line.contains("Часть"))
                .count();
        assertTrue(rows == SuitSubsystem.values().length,
                "the Russian suit page has " + rows + " parts listed and the suit has "
                        + SuitSubsystem.values().length);
    }
}
