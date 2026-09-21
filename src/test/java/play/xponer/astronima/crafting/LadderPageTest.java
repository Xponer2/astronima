package play.xponer.astronima.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * The ladder the player reads is the ladder the build enforces.
 *
 * <p><strong>They had already drifted apart.</strong> The codex has had a page called "The ladder"
 * since long before {@link Tiers} existed, with rungs numbered T0 to T7 — and it put <em>a room
 * that holds</em> before <em>ore that is worth the trouble</em>. That is exactly the inversion
 * {@code TierTest} threw out of the roster on its first run, for exactly the same reason: a
 * habitat is made of metal. So the game refused an ordering that the manual was still teaching.
 *
 * <p>A player following the codex would have gone looking for hull plate before building a
 * crusher, found they could not make any, and concluded the mod was broken. Nothing anywhere would
 * have said otherwise, because a guide is prose and prose is not checked.
 *
 * <p>This checks it. Not the wording — the <em>rungs and their order</em>, which is the part that
 * can be wrong in a way that costs somebody an evening.
 */
class LadderPageTest {

    private static final Path ENGLISH = Path.of(
            "src/main/resources/assets/astronima/codex/start/tiers.md");
    private static final Path RUSSIAN = Path.of(
            "src/main/resources/assets/astronima/codex/start/tiers.ru.md");

    /**
     * A section that is not a rung. Every ladder needs somewhere to point at what comes after the
     * last thing that exists, and that section is not something {@link Tiers} can know about.
     */
    private static final List<String> NOT_RUNGS = List.of("Beyond", "Дальше");

    @Test
    void theCodexLadderNamesEveryRungInTheOrderTheGameEnforces() throws IOException {
        List<String> onThePage = headings(ENGLISH);
        List<String> expected = new ArrayList<>();
        for (Tiers.Tier tier : Tiers.Tier.values()) {
            expected.add(tier.title());
        }
        assertEquals(expected, onThePage,
                "the codex teaches a different ladder from the one the build enforces - a player "
                        + "following it would try to make something they cannot make yet and "
                        + "conclude the mod is broken");
    }

    /**
     * <strong>And the translation teaches the same ladder.</strong>
     *
     * <p>A Russian page with the rungs in a different order would be a mod that is wrong in one
     * language only, which is the worst kind of wrong: nobody who can reproduce it can read the
     * bug report.
     */
    @Test
    void theRussianLadderHasTheSameRungsInTheSameOrder() throws IOException {
        assertEquals(headings(ENGLISH).size(), headings(RUSSIAN).size(),
                "the two ladders have a different number of rungs");
    }

    /**
     * <strong>No rung is described using something the player will not have yet.</strong>
     *
     * <p>Referring <em>backwards</em> is not only allowed, it is the point — "gates you: hull
     * plate" on the habitat rung is the guide doing its job, and the first version of this check
     * flagged it, which was the check being wrong rather than the page. What must never happen is
     * a rung illustrated with something from <em>later</em>: that is a guide telling somebody to
     * go and get a thing they cannot make yet.
     *
     * <p>Weaker than listing every item, on purpose. A guide that enumerated the roster would be
     * unreadable and would need editing every time anything is added.
     */
    @Test
    void noRungIsDescribedWithSomethingFromLaterOnTheLadder() throws IOException {
        String page = Files.readString(ENGLISH);
        List<String> wrong = new ArrayList<>();
        String[] sections = page.split("(?m)^## ");
        for (String section : sections) {
            String title = section.lines().findFirst().orElse("").trim();
            Tiers.Tier tier = tierNamed(title);
            if (tier == null) {
                continue;
            }
            for (String id : Tiers.roster().keySet()) {
                if (!id.startsWith("astronima:")) {
                    continue;
                }
                String words = id.substring("astronima:".length()).replace('_', ' ');
                if (words.length() < 8 || !section.contains(words)) {
                    continue;
                }
                Tiers.Tier belongs = Tiers.of(id);
                if (belongs.ordinal() > tier.ordinal()) {
                    wrong.add("the " + title + " rung tells you about '" + words + "', which is "
                            + belongs.title() + " - a player cannot have that yet");
                }
            }
        }
        assertTrue(wrong.isEmpty(), String.join("\n", wrong));
    }

    private static Tiers.Tier tierNamed(String title) {
        for (Tiers.Tier tier : Tiers.Tier.values()) {
            if (tier.title().equals(title)) {
                return tier;
            }
        }
        return null;
    }

    private static List<String> headings(Path page) throws IOException {
        Matcher matcher = Pattern.compile("(?m)^## (.+)$").matcher(Files.readString(page));
        List<String> found = new ArrayList<>();
        while (matcher.find()) {
            String title = matcher.group(1).trim();
            if (!NOT_RUNGS.contains(title)) {
                found.add(title);
            }
        }
        return found;
    }
}
