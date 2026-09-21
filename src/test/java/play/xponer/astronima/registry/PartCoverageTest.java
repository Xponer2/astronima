package play.xponer.astronima.registry;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.logic.PartType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every wire-layer part is registered, drawn, named and documented — and by walking the set.
 *
 * <p>Rule 20 says a hand-written list of registrations is a checklist and checklists get missed,
 * and it says the guard has <strong>two halves</strong>: does the list hold everything it should,
 * <em>and</em> does the registration still go through the list. Guarding only the first passes
 * happily after somebody replaces the loop with hand-written lines and then adds one more thing,
 * which is the exact failure it exists for.
 *
 * <p>So both are checked here. Eight parts across six registration sites is precisely the shape
 * that has bitten this project three times.
 *
 * <p>Read as source text rather than through the registries, for the reason
 * {@link CreativeTabCoverageTest} gives: a running Minecraft is not available at the moment these
 * mistakes are made.
 */
class PartCoverageTest {

    private static final Path REGISTRY = Path.of("src/main/java/play/xponer/astronima/registry");
    private static final Path DATAGEN = Path.of("src/main/java/play/xponer/astronima/datagen");
    private static final Path TEXTURES =
            Path.of("src/main/resources/assets/astronima/textures/item");

    /**
     * An item with no icon renders as the missing-texture chequerboard, and nothing but a person
     * standing in front of it can see that — which is the whole argument of
     * {@code TextureCoverageTest}, applied to the set that generates its own models.
     */
    @Test
    void everyPartHasAnIcon() {
        List<String> missing = new ArrayList<>();
        for (PartType type : PartType.values()) {
            if (!Files.exists(TEXTURES.resolve(type.id() + ".png"))) {
                missing.add(type.id() + ".png");
            }
        }
        assertTrue(missing.isEmpty(),
                "these parts have no item icon, so they draw as the missing-texture"
                        + " chequerboard: " + missing);
    }

    /**
     * The second half of rule 20: the registrations still <em>iterate</em>.
     *
     * <p>Each of these was a hand-written line per part before this pass. If one of them goes back
     * to being a list, adding a ninth part will compile, run, and be invisible in exactly one
     * place — which is how the solar retort and the winnowing table shipped with no JEI page at
     * all.
     */
    @Test
    void everyRegistrationSiteStillWalksTheSet() throws IOException {
        Map<Path, String> sites = Map.of(
                REGISTRY.resolve("ModItems.java"), "for (PartType type : PartType.values())",
                REGISTRY.resolve("ModCreativeTabs.java"), "ModItems.PARTS.values()",
                DATAGEN.resolve("ModModelProvider.java"), "ModItems.PARTS.values()",
                DATAGEN.resolve("ModLanguageProvider.java"), "ModItems.PARTS.entrySet()",
                DATAGEN.resolve("ModRecipeProvider.java"), "ModItems.PARTS.entrySet()");

        List<String> broken = new ArrayList<>();
        for (var site : sites.entrySet()) {
            if (!Files.readString(site.getKey()).contains(site.getValue())) {
                broken.add(site.getKey().getFileName() + " no longer walks the part set ("
                        + site.getValue() + ")");
            }
        }
        assertTrue(broken.isEmpty(),
                "a registration that used to iterate the set is a hand-written list again, so the"
                        + " next part added will be missing from exactly one place: " + broken);
    }

    /**
     * Every part is documented where the player will look.
     *
     * <p>{@code JeiCoverageTest} already refuses any item with no page at all; this is the
     * narrower claim that each part's note describes the part rather than the block it used to be,
     * checked by the one word that could only be true of a part.
     */
    @Test
    void everyPartsManualPageDescribesAPartAndNotABlock() throws IOException {
        String tree = Files.readString(
                Path.of("src/main/java/play/xponer/astronima/crafting/CraftingTree.java"));
        List<String> stale = new ArrayList<>();
        for (PartType type : PartType.values()) {
            int at = tree.indexOf("\"astronima:" + type.id() + "\"");
            if (at < 0) {
                stale.add(type.id() + " has no manual entry at all");
                continue;
            }
            String note = tree.substring(at, Math.min(tree.length(), at + 3000));
            int end = note.indexOf("Map.entry(", 12);
            if (end > 0) {
                note = note.substring(0, end);
            }
            if (!note.contains("pad") && !note.contains("PADS")) {
                stale.add(type.id() + " still describes studs on the sides of a block");
            }
        }
        assertTrue(stale.isEmpty(),
                "these manual pages describe the blocks these parts replaced, so a player"
                        + " following them looks for terminals that are not there: " + stale);
    }
}
