package play.xponer.astronima.sim.codex;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import play.xponer.astronima.client.codex.CodexMarkup;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * codex-calculator.md §5's coverage claim, re-scoped (codex-calculator-c4a.md §1.2 argues why):
 * not "every {@code ProcessingMenu.Kind} has one" — that fails the day it is written, since
 * several kinds have no player dial at all — but the claim that is actually checkable today:
 * every registered calculator is reachable on a real shipped page, and every {@code {calc:}}
 * block in every shipped guide names a calculator that really exists. Both directions matter —
 * one is a dead {@code {calc:}} id drawing a loud error nobody meant to ship, the other is a
 * calculator built and reachable by nothing, which is rule 13's own trap one layer up.
 */
class CalculatorCoverageTest {
    private static final Path GUIDES = Path.of("src/main/resources/assets/astronima/codex");

    @Test
    void everyCalcBlockNamesACalculatorThatExists() throws IOException {
        List<String> unknown = new ArrayList<>();
        for (String id : referencedCalculatorIds()) {
            if (Calculators.get(id) == null) {
                unknown.add(id);
            }
        }
        assertTrue(unknown.isEmpty(),
                "these {calc:} blocks name a calculator nothing registers, so the page would"
                        + " draw a loud error instead of an instrument: " + unknown);
    }

    @Test
    void everyRegisteredCalculatorIsEmbeddedOnARealPage() throws IOException {
        Set<String> referenced = referencedCalculatorIds();
        List<String> unreachable = new ArrayList<>();
        for (Calculator calculator : Calculators.all()) {
            if (!referenced.contains(calculator.id())) {
                unreachable.add(calculator.id());
            }
        }
        assertTrue(unreachable.isEmpty(),
                "these calculators are registered and nothing in the shipped codex embeds them,"
                        + " so no player will ever open one: " + unreachable);
    }

    /** Every {@code {calc:id}} id named anywhere in the shipped guides, any language — a
     *  calculator's reachability does not depend on which translation a player reads. */
    private static Set<String> referencedCalculatorIds() throws IOException {
        Set<String> ids = new LinkedHashSet<>();
        try (Stream<Path> found = Files.walk(GUIDES)) {
            for (Path file : found.filter(at -> at.toString().endsWith(".md")).toList()) {
                for (CodexMarkup.Block block
                        : CodexMarkup.parse(Files.readString(file)).blocks()) {
                    if (block instanceof CodexMarkup.Block.Calc calc) {
                        ids.add(calc.id());
                    }
                }
            }
        }
        return ids;
    }
}
