package play.xponer.astronima.compat;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.client.hud.Layout;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <strong>Rule 27 — nothing is drawn on top of anything else, and nothing runs off the page.</strong>
 *
 * <p>Reported as <em>"objects in machine interfaces and JEI clip into each other, literally
 * everywhere"</em>, and the code agreed: the machine page positioned itself with literals at each
 * call site, so nothing knew what they added up to. Two faults were sitting there in plain sight —
 * a product column that stepped twenty pixels with no bound on a 144-pixel page, and a title drawn
 * at full length straight into that column.
 *
 * <p>Boxes rather than pixels, so this can be checked without rendering a frame. {@code runClient}
 * cannot run in this environment, which is exactly why the geometry has to be arithmetic that a
 * test can reach (rule 25).
 */
class JeiPageLayoutTest {

    /** A page's worth of boxes, checked the way a person would check a printed sheet. */
    private static List<String> faultsIn(Layout layout) {
        List<String> found = new ArrayList<>();
        layout.faults().forEach(fault -> found.add(fault.what()));
        return found;
    }

    @Test
    void noPageDrawsTwoThingsInOnePlace() {
        List<String> broken = new ArrayList<>();
        for (int outputs = 1; outputs <= 8; outputs++) {
            broken.addAll(faultsIn(play.xponer.astronima.client.hud.MachinePageLayout
                    .plan("a machine with " + outputs + " products", outputs)));
        }
        assertTrue(broken.isEmpty(),
                "these pages draw one thing over another, or off the edge, and the only way to"
                        + " find out used to be to look at them: " + broken);
    }

    /**
     * <strong>A machine that grows a fourth product must not lose it off the bottom.</strong>
     *
     * <p>Asserted against a page that does not exist yet, on purpose: the fluidized bed already has
     * three products and the next recipe anybody adds is the one that used to walk off the page.
     * A guard that only covers today's content is a guard that fires after the damage.
     */
    @Test
    void aPageWithMoreProductsThanAnybodyHasBuiltStillFits() {
        Layout layout = new Layout("six products", 168, 144);
        for (int i = 0; i < 6; i++) {
            layout.reserve("output " + i,
                    play.xponer.astronima.client.hud.MachinePageLayout.outputX(i),
                    play.xponer.astronima.client.hud.MachinePageLayout.outputY(i), 18, 18);
        }
        assertTrue(layout.faults().isEmpty(),
                "six products do not fit on the page: " + faultsIn(layout));
    }

    @Test
    void aBoxKnowsWhenItIsSittingOnAnother() {
        Layout layout = new Layout("test", 100, 100);
        layout.reserve("first", 0, 0, 20, 20);
        layout.reserve("clear", 30, 0, 20, 20);
        assertTrue(layout.faults().isEmpty(), "two boxes that do not touch were called a clash");
        layout.reserve("overlapping", 10, 10, 20, 20);
        assertTrue(layout.faults().size() == 1, "an overlap went unnoticed");
        layout.reserve("off the edge", 90, 90, 20, 20);
        assertTrue(layout.faults().size() == 2, "a box hanging off the page went unnoticed");
    }
}
