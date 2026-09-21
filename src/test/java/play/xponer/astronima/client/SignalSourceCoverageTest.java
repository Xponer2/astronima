package play.xponer.astronima.client;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Everything that can drive a control line is asked by <strong>both</strong> walks.
 *
 * <p>There are two of them and they must agree. The server's {@code WireSignal} decides what is
 * actually live; the client's {@code WireLive} decides what the player <em>sees</em> — the charge
 * marching along a carrying run, which is the mod's only answer to "is this circuit doing
 * anything". A kind of source that only one of them knows about is the worst possible state:
 * either the wire works and looks dead, or it looks alive and does nothing.
 *
 * <p><strong>That is exactly what shipped.</strong> Logic moved into the wire layer as parts,
 * `WireSignal` learned to ask them, and `WireLive` did not — so pressing a button really did drive
 * the line and nothing whatsoever was drawn. Reported as <em>"нажимаю ПКМ по кнопке, по проводам
 * ничего не течёт"</em>, and the animation exists precisely to stop that class of confusion.
 *
 * <p>Read as source text, and honest about its limits: this cannot see whether the walk is
 * <em>correct</em>, only whether the kind of source is consulted at all. That is the half a third
 * kind of source would get wrong, because adding one means touching two files and forgetting one
 * of them has no symptom in any other gate.
 */
class SignalSourceCoverageTest {

    private static final Path MAIN = Path.of("src/main/java/play/xponer/astronima");

    /** The kinds of thing that drive a line, and the token each walk must name to consult it. */
    private static final String[][] KINDS = {
            // a block, through its synced state
            {"blocks", "SignalView", "SignalSource"},
            // a wire-layer part, through the outputs bitfield in the chunk data
            {"wire-layer parts", "driving(", "PartLogic"},
    };

    @Test
    void bothWalksConsultEveryKindOfSource() throws IOException {
        String seen = Files.readString(MAIN.resolve("client/render/WireLive.java"));
        String live = Files.readString(MAIN.resolve("wire/WireSignal.java"));

        List<String> blind = new ArrayList<>();
        for (String[] kind : KINDS) {
            if (!seen.contains(kind[1])) {
                blind.add("the charge animation never asks " + kind[0]
                        + " — a circuit they drive will look dead");
            }
            if (!live.contains(kind[2])) {
                blind.add("the signal walk never asks " + kind[0]
                        + " — a circuit they drive will not work");
            }
        }
        assertTrue(blind.isEmpty(),
                "a kind of source is invisible to one of the two walks, so what the wire does and"
                        + " what it looks like have come apart: " + blind);
    }

    /**
     * And the animation must read the <em>published</em> answer rather than recomputing one.
     *
     * <p>The client has no server level. A version that tried to work out what a gate is doing
     * would be a second implementation of the logic, on the side that cannot see half the world —
     * which is the constraint that made a part carry its outputs in the first place.
     */
    @Test
    void theAnimationReadsWhatTheServerPublished() throws IOException {
        String seen = Files.readString(MAIN.resolve("client/render/WireLive.java"));
        assertTrue(!seen.contains("PartLogic"),
                "the charge animation is evaluating parts itself instead of reading the outputs"
                        + " the server synced — it has no ServerLevel and cannot be right");
    }
}
