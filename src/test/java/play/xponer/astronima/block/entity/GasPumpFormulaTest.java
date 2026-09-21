package play.xponer.astronima.block.entity;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code GasPumpBlockEntity} used to restate {@code Valve.flowFraction}'s bore^4 law by
 * hand — {@code restriction * restriction * restriction * restriction} — instead of
 * calling it. Both computed the identical number the day this was found, so nothing
 * disagreed and no scenario test could have told the difference; the bug was dormant, not
 * live. It is exactly the trap PLAN.md's "a literal or formula repeated in two places is
 * how they stop agreeing" describes: the day {@link play.xponer.astronima.sim.pipe.Valve}
 * changes its exponent (turbulent flow, a different valve shape, anything), one of the two
 * copies moves and the other does not, and nothing would have said so.
 *
 * <p>{@code GasPumpBlockEntity} has {@code net.minecraft} imports and cannot be loaded in
 * this test module at all (this module has no Minecraft classes on its classpath — see
 * {@code TelescopeMountEntityTest}), so this is a source scan, in the same style
 * {@code ArchitectureRulesTest} already uses for the same reason.
 */
class GasPumpFormulaTest {

    private static final Path SOURCE = Path.of(
            "src/main/java/play/xponer/astronima/block/entity/GasPumpBlockEntity.java");

    @Test
    void thePumpAsksValveForTheFourthPowerRatherThanRestatingIt() throws IOException {
        String source = Files.readString(SOURCE);
        assertTrue(source.contains("Valve.flowFraction("),
                "GasPumpBlockEntity should ask Valve.flowFraction for the bore^4 law rather"
                        + " than computing it independently, or the two will disagree the"
                        + " day either one changes");
        assertFalse(source.contains("restriction * restriction * restriction * restriction"),
                "the hand-rolled fourth power is back - this is the exact duplicate of"
                        + " Valve.flowFraction the fix removed");
    }
}
