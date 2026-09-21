package play.xponer.astronima.compat.jei;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JEI is this mod's manual, so anything a player can hold has to have a page in it.
 *
 * <p><strong>Written after two machines went missing from it in silence.</strong> The solar
 * retort and the winnowing table were built, registered, modelled, screened and shipped — and
 * neither appeared in JEI, because adding a machine meant three hand-written registrations in
 * three separate methods and nobody made them. Every gate passed. The only way to find out was
 * to open the game, press the key, and notice an absence.
 *
 * <p>This asks the question no other gate asks: <em>for every single item this mod registers,
 * what would JEI say if a player looked it up?</em> An item with no recipe, no use, no
 * ingredient note and no machine page shows an empty screen, which to a player is
 * indistinguishable from the item being a mistake.
 *
 * <h2>Why it reads files rather than the registries</h2>
 * The same reason {@code CreativeTabCoverageTest} does: registries need a running Minecraft,
 * and a guard that only works inside the game is no use at the point the mistake gets made.
 * Datagen writes its output into the repository, so the item list, the recipes and the tags
 * are all sitting there as data — which is a stronger source than parsing Java, because it is
 * what the game will actually load.
 */
class JeiCoverageTest {

    private static final Path GENERATED = Path.of("src/generated/resources");
    private static final Path ITEM_MODELS = GENERATED.resolve("assets/astronima/items");
    private static final Path RECIPES = GENERATED.resolve("data/astronima/recipe");
    private static final Path MAIN = Path.of("src/main/java/play/xponer/astronima");

    /**
     * Items JEI is deliberately silent about, each with the reason.
     *
     * <p>Kept short on purpose. Every entry here is a player who looks something up and finds
     * nothing, so an entry is a decision rather than a way of quieting the test.
     */
    private static final Set<String> DELIBERATELY_BARE = Set.of(
            // The spent shell of a tank. You meet it by emptying a tank, and the full tank's
            // page is where the explanation belongs.
            "oxygen_tank_empty",
            // design/astra-research.md's ritual note: earned in-world by a ritual system that
            // does not exist yet. Adding a WorldSource would tell CraftingTree's reachability
            // guard it is minable today, which is false; adding a usage note would need a
            // Source to be "known" by rule 6's own guard, which is exactly what is missing.
            // An empty JEI page is the honest answer until the ritual is built - not a gap to
            // paper over.
            "celestial_atlas",
            // design/platinum-group.md: a real mineral and a real item, ahead of its own
            // extraction path. The winnowing table's real mechanic for it hits a live,
            // already-known GUI gap (menu/ProcessingMenu's winnower slot count) that this mod's
            // interface rework is the right place to fix, not a side effect of one item. The
            // same honest state celestial_atlas is already in, for a different pending system.
            "platinum_group_grains",
            // design/astra-telescope.md §8, open question 1: craft cost and tier gate are not
            // decided yet, on purpose - inventing one blind would be exactly the guessed recipe
            // rule 9's reachability discipline exists to catch. Reachable today only via
            // /astronima kit or creative, the same honest state celestial_atlas is already in.
            "telescope");

    /**
     * <em>"I clicked it in JEI and the page was empty."</em>
     *
     * <p>The check the whole class exists for. "Covered" is generous on purpose — a recipe, a
     * use, a source note, a usage note or a machine page all count — because the failure being
     * caught is <strong>nothing at all</strong>, not imperfect documentation.
     */
    @Test
    void everyItemHasSomethingToShowInJei() throws IOException {
        Set<String> items = registeredItems();
        assertTrue(items.size() > 40,
                "found only " + items.size() + " items - has datagen been run?");

        String recipes = allRecipeText();
        String craftingTree = Files.readString(MAIN.resolve("crafting/CraftingTree.java"));
        String jeiPages = Files.readString(
                MAIN.resolve("compat/jei/ProcessingRecipe.java"));

        List<String> bare = new ArrayList<>();
        for (String item : items) {
            if (DELIBERATELY_BARE.contains(item)) {
                continue;
            }
            String id = "astronima:" + item;
            boolean hasRecipeOrUse = recipes.contains(id);
            boolean hasNote = craftingTree.contains('"' + id + '"');
            boolean onAMachinePage = jeiPages.contains(constantOf(item));
            if (!hasRecipeOrUse && !hasNote && !onAMachinePage) {
                bare.add(item);
            }
        }

        assertTrue(bare.isEmpty(),
                "these items show an EMPTY page in JEI - no recipe, no use, no note and no"
                        + " machine page. To a player that is indistinguishable from the item"
                        + " being a mistake: " + bare);
    }

    /**
     * <em>"The machine works and it is not in the book."</em>
     *
     * <p>Every machine with a screen must have a page. The set of machines is
     * {@code ProcessingMenu.Kind}, which is the same enum that decides a machine <em>has</em> a
     * screen — so a machine cannot be given one without this noticing.
     */
    @Test
    void everyProcessingMachineHasAJeiPage() throws IOException {
        String menu = Files.readString(MAIN.resolve("menu/ProcessingMenu.java"));
        Matcher kinds = Pattern.compile("enum Kind \\{([^}]*)}").matcher(menu);
        assertTrue(kinds.find(), "could not find ProcessingMenu.Kind - has it been restructured?");

        List<String> machines = List.of(kinds.group(1).split(",")).stream()
                .map(String::trim).filter(k -> !k.isEmpty()).toList();
        assertTrue(machines.size() >= 5,
                "found only " + machines.size() + " machine kinds - wrong pattern?");

        // The BODY of all(), not the file. The first draft searched the whole source, and
        // deleting a machine from the list left its RecipeType constant declared above — so
        // the check passed against exactly the bug it was written for. Caught by mutating.
        String pages = Files.readString(MAIN.resolve("compat/jei/MachinePages.java"));
        Matcher list = Pattern.compile("List<MachinePages> all\\(\\) \\{(.*?)\\n    }",
                Pattern.DOTALL).matcher(pages);
        assertTrue(list.find(), "could not find MachinePages.all() - has it been restructured?");
        String published = list.group(1);

        List<String> missing = machines.stream()
                .filter(kind -> !published.contains(pageNameFor(kind)))
                .toList();

        assertTrue(missing.isEmpty(),
                "these machines have a screen and no page in JEI, so a player can operate them"
                        + " and has nowhere to learn what the dial does: " + missing);
    }

    /**
     * <strong>A machine's note teaches the controls the machine actually has.</strong>
     *
     * <p>The crusher's note told players to <em>"use it empty-handed to change the jaw gap"</em>
     * for a long time after the jaw gap stopped being something you could change that way. It was
     * true when it was written, the machine changed underneath it, and nothing in the build had an
     * opinion — so the one place a player looks to learn how to operate a machine was teaching a
     * control that does not exist.
     *
     * <p>The set is read from the machines themselves: any block entity that declares a drift set
     * by a wrench must say so where a player will look, and a machine that starts drifting gets
     * checked the moment it names one.
     */
    @Test
    void everyWrenchSetMachineSaysSoWhereThePlayerLooks() throws IOException {
        Map<String, String> notes = play.xponer.astronima.crafting.CraftingTree.usageNotes();
        List<String> silent = new ArrayList<>();

        try (var found = Files.walk(MAIN.resolve("block/entity"))) {
            for (Path file : found.filter(at -> at.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                Matcher drift = Pattern.compile("Calibration\\.Drift\\.([A-Z_]+)").matcher(source);
                if (!drift.find()) {
                    continue;
                }
                if (!play.xponer.astronima.sim.machine.Calibration.Drift
                        .valueOf(drift.group(1)).isSetByWrench()) {
                    continue;
                }
                String id = "astronima:" + registryNameOf(file);
                String note = notes.get(id);
                if (note == null) {
                    silent.add(id + " has no note at all, so nothing tells a player how it is set");
                } else if (!note.toLowerCase(java.util.Locale.ROOT).contains("wrench")) {
                    silent.add(id + " is set with a wrench and its note never says the word, so a"
                            + " player looking up how to operate it is told something else");
                }
            }
        }
        assertTrue(silent.isEmpty(), String.join("\n", silent));
    }

    /** The registry name a block entity's class implies, e.g. OreCrusherBlockEntity -> ore_crusher. */
    private static String registryNameOf(Path blockEntity) {
        String name = blockEntity.getFileName().toString()
                .replace("BlockEntity.java", "");
        return name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * <strong>A note nobody finishes reading is a note nobody read.</strong>
     *
     * <p>Reported as <em>"there is literally a book written for every machine"</em>, and there was:
     * 37,000 characters of JEI info text across 86 items, with the wire coil alone at 3,064 — five
     * hundred words in a tooltip panel. Every word of it was true and most of it was in the wrong
     * place.
     *
     * <p>The split is now stated and enforced: <strong>JEI answers "how do I use this"; the codex
     * answers "why is it like that".</strong> An item's note keeps the hook and every operational
     * label — {@code TO USE:}, {@code PADS:}, {@code TERMINALS:}, {@code WHEN NOTHING HAPPENS:} —
     * and points at the codex page that carries the reasoning.
     *
     * <p>The cap is where it bites. A generous one would be decoration, which is the lesson the
     * five-second timing guard taught in the electrical tier: a limit above the thing it is
     * limiting catches nothing.
     */
    private static final int LONGEST_NOTE = 560;

    @Test
    void noJeiNoteIsLongerThanSomebodyWillRead() throws IOException {
        List<String> essays = new ArrayList<>();
        play.xponer.astronima.crafting.CraftingTree.usageNotes().forEach((id, note) -> {
            if (note.length() > LONGEST_NOTE) {
                essays.add(id + " is " + note.length() + " characters");
            }
        });
        assertTrue(essays.isEmpty(),
                "these notes are essays in a tooltip panel - keep the hook and the operational"
                        + " labels here and move the reasoning to a codex page: " + essays);
    }

    /**
     * A note that had to be shortened must say where the rest went.
     *
     * <p>Otherwise trimming is just deletion: the player loses the depth and is not told it exists.
     */
    @Test
    void everyShortenedNotePointsAtTheCodex() throws IOException {
        List<String> orphaned = new ArrayList<>();
        play.xponer.astronima.crafting.CraftingTree.usageNotes().forEach((id, note) -> {
            if (note.length() > 380 && !note.contains("CODEX")) {
                orphaned.add(id);
            }
        });
        assertTrue(orphaned.isEmpty(),
                "these notes are long enough to have lost something and do not say where it went: "
                        + orphaned);
    }

    /**
     * <strong>A pointer to a page that is not there is worse than no pointer.</strong>
     *
     * <p>Trimming a note is only honest if the depth went somewhere. Every note that says
     * "MORE IN THE CODEX" names a page, and that page has to exist — a title that does not is the
     * crafting dead end again, in prose.
     */
    @Test
    void everyCodexPointerNamesAPageThatExists() throws IOException {
        java.util.Set<String> titles = new java.util.HashSet<>();
        try (var found = Files.walk(Path.of("src/main/resources/assets/astronima/codex"))) {
            for (Path file : found.filter(at -> at.toString().endsWith(".md")).toList()) {
                String source = Files.readString(file);
                Matcher section = Pattern.compile("(?m)^section:\\s*(.+)$").matcher(source);
                Matcher name = Pattern.compile("(?m)^title:\\s*(.+)$").matcher(source);
                if (section.find() && name.find()) {
                    titles.add((section.group(1).strip() + " / " + name.group(1).strip())
                            .toLowerCase(java.util.Locale.ROOT));
                }
            }
        }
        List<String> nowhere = new ArrayList<>();
        Pattern points = Pattern.compile("MORE IN THE CODEX \\(press K\\): ([^.]+)\\.");
        play.xponer.astronima.crafting.CraftingTree.usageNotes().forEach((id, note) -> {
            Matcher at = points.matcher(note);
            while (at.find()) {
                if (!titles.contains(at.group(1).strip().toLowerCase(java.util.Locale.ROOT))) {
                    nowhere.add(id + " -> " + at.group(1).strip());
                }
            }
        });
        assertTrue(nowhere.isEmpty(),
                "these notes send the player to a codex page that does not exist: " + nowhere);
    }

    /**
     * <strong>Machines without a screen were the ones with no page at all.</strong>
     *
     * <p>{@link #everyProcessingMachineHasAJeiPage} walks {@code ProcessingMenu.Kind}, which is the
     * set of machines that have a <em>screen</em> — so the six that make power, air and water
     * instead of items were outside every guard there was. Reported as <em>"some machines have no
     * usage when I look them up"</em>, and they had none: the generator, the fuel cell, the candle,
     * the scrubber, the condenser and the array all showed a player a blank.
     *
     * <p>A table of intent, like the one below it, because no walk of the code can know which
     * blocks are machines. A block entity that converts something belongs in the first list; one
     * that only stores or moves belongs in the second, <em>with the reason written down</em>.
     */
    private static final List<String> CONVERTS = List.of(
            "SOLAR_ARRAY", "COMBUSTION_GENERATOR", "FUEL_CELL", "OXYGEN_CANDLE",
            "SCRUBBER", "DEHUMIDIFIER");

    /** Blocks that hold or move rather than convert, and why each is not a page. */
    private static final java.util.Map<String, String> NOT_MACHINES = java.util.Map.of(
            "GAS_TANK", "a vessel: what goes in comes out",
            "GAS_PUMP", "moves gas between volumes and changes none of it",
            "GAS_VALVE", "a setting, not a process",
            "GAS_PORT", "a hole with a fitting on it",
            "PURGE_VALVE", "dumps to vacuum; the loss is the point and there is no product",
            "POWER_CELL", "stores joules and returns them",
            "CARGO_CRATE", "a box",
            "AIRLOCK_CONTROLLER", "sequences other blocks and makes nothing",
            "ALARM", "an output device");

    @Test
    void everyMachineThatConvertsSomethingHasAPage() throws IOException {
        String pages = Files.readString(MAIN.resolve("compat/jei/MachinePages.java"));
        Matcher list = Pattern.compile("List<MachinePages> all\\(\\) \\{(.*?)\\n    }",
                Pattern.DOTALL).matcher(pages);
        assertTrue(list.find(), "could not find MachinePages.all() - has it been restructured?");
        String published = list.group(1);

        List<String> blank = CONVERTS.stream()
                .filter(machine -> !published.contains("ModBlocks." + machine + "::get"))
                .toList();
        assertTrue(blank.isEmpty(),
                "these machines turn something into something else and JEI shows a player nothing"
                        + " at all for them: " + blank);

        // And the exemption list may not rot: a block named there that no longer exists is a
        // reason nobody will ever re-read, hiding a machine that has since been added.
        String blocks = Files.readString(MAIN.resolve("registry/ModBlocks.java"));
        List<String> stale = NOT_MACHINES.keySet().stream()
                .filter(name -> !blocks.contains(" " + name + " ="))
                .sorted()
                .toList();
        assertTrue(stale.isEmpty(),
                "these blocks are excused from having a page and no longer exist: " + stale);
    }

    /**
     * Each machine's page must actually <em>show</em> the items it takes and makes — not leave a
     * processed item to prose alone.
     *
     * <p>The gap {@link #everyItemHasSomethingToShowInJei} leaves: an item passes that check on a
     * usage note by itself, so ilmenite ore had a note and appeared on <em>no</em> crusher page and
     * a player looking it up could not see it goes in the crusher. Reported as
     * <em>"ilmenite ore / titania / pure nickel — непонятно куда сувать"</em>.
     *
     * <p>This is the modular fix the report asked for: one row per machine below, listing the feed
     * and products its JEI page must display. Add a machine, add its row; a page that forgets an
     * input or a product then fails here rather than in the game. It is deliberately a table of
     * <em>intent</em> — what a player must be able to look up — because that is the thing no
     * automatic walk of the code can know.
     */
    private static final java.util.Map<String, List<String>> MACHINE_PAGE_ITEMS =
            java.util.Map.of(
                    "crusher", List.of("ASTEROID_ROCK", "METAL_RICH_ORE", "CRUSHED_ORE",
                            "ILMENITE_ORE", "CRUSHED_ILMENITE"),
                    "separator", List.of("CRUSHED_ORE", "IRON_NICKEL_GRAINS", "TAILINGS"),
                    "winnower", List.of("CRUSHED_ORE", "IRON_NICKEL_GRAINS", "TAILINGS"),
                    "forge", List.of("IRON_NICKEL_GRAINS", "PURE_NICKEL", "TOOL_HEAD"),
                    "retort", List.of("TAILINGS", "CHLORATE_POWDER", "BAKED_SILICATE",
                            "MINERAL_SALTS"),
                    "refiner", List.of("IRON_NICKEL_GRAINS", "PURE_NICKEL"),
                    "fluidbed", List.of("CRUSHED_ILMENITE", "IRON_POWDER", "TITANIA"),
                    "electrolysis", List.of("TAILINGS", "SILICON_ELECTRODE", "ALUMINUM_ELECTRODE",
                            "SILICON", "ALUMINUM"),
                    "sls", List.of("IRON_POWDER", "SINTERED_FRAME"));

    @Test
    void everyMachinePageShowsItsFeedAndProducts() throws IOException {
        String pages = Files.readString(MAIN.resolve("compat/jei/ProcessingRecipe.java"));
        List<String> missing = new ArrayList<>();
        MACHINE_PAGE_ITEMS.forEach((machine, items) -> {
            for (String item : items) {
                if (!pages.contains(item)) {
                    missing.add(machine + " -> " + item);
                }
            }
        });
        assertTrue(missing.isEmpty(),
                "these machine feed/product items are on no JEI page at all, so a player holding"
                        + " one has only prose to tell them where it goes: " + missing);
    }

    /**
     * And the registration must still go <em>through</em> the list.
     *
     * <p>Rule 20's second half, and the half that is always forgotten: guarding only that the
     * set is complete passes happily after someone replaces the loop with hand-written lines
     * and then adds one more machine — which is the exact failure the list was introduced for.
     */
    @Test
    void theJeiPluginStillIteratesThePublishedSet() throws IOException {
        String plugin = Files.readString(MAIN.resolve("compat/jei/AstronimaJeiPlugin.java"));

        assertTrue(count(plugin, "MachinePages.all()") >= 3,
                "the JEI plugin no longer walks MachinePages.all() in all three registration"
                        + " methods - categories, catalysts and recipes have gone back to being"
                        + " hand-written, which is how two machines were lost last time");
        assertTrue(!plugin.contains("ProcessingRecipe.crushing()"),
                "a machine's recipes are registered by hand again alongside the loop, so the"
                        + " list has stopped being the single source it exists to be");
    }

    /** A silence list that outlives the item it excused is a lie about the design. */
    @Test
    void theDeliberatelyBareListHasNoStaleEntries() throws IOException {
        Set<String> items = registeredItems();
        List<String> ghosts = DELIBERATELY_BARE.stream()
                .filter(item -> !items.contains(item))
                .toList();

        assertTrue(ghosts.isEmpty(),
                "these are excused from having a JEI page and no longer exist: " + ghosts);
    }

    // ------------------------------------------------------------------ plumbing

    /** Every item the mod registers, from the models datagen wrote for them. */
    private static Set<String> registeredItems() throws IOException {
        try (var files = Files.list(ITEM_MODELS)) {
            return files.map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(".json"))
                    .map(name -> name.substring(0, name.length() - ".json".length()))
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }
    }

    /** Every recipe as one blob, so "appears anywhere" is one contains-check. */
    private static String allRecipeText() throws IOException {
        try (var files = Files.walk(RECIPES)) {
            return files.filter(p -> p.toString().endsWith(".json"))
                    .map(p -> {
                        try {
                            return Files.readString(p);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    })
                    .collect(Collectors.joining("\n"));
        }
    }

    /** {@code magnetic_boots} → {@code MAGNETIC_BOOTS}, as the registry constants are named. */
    private static String constantOf(String itemId) {
        return itemId.toUpperCase();
    }

    /** {@code WINNOWER} → the token a page for it would contain. */
    private static String pageNameFor(String kind) {
        return switch (kind) {
            case "CRUSHER" -> "CRUSHING";
            case "SEPARATOR" -> "SEPARATION";
            case "WINNOWER" -> "WINNOWING";
            case "FORGE" -> "FORGING";
            default -> kind;
        };
    }

    private static int count(String haystack, String needle) {
        int found = 0;
        for (int at = haystack.indexOf(needle); at >= 0;
                at = haystack.indexOf(needle, at + needle.length())) {
            found++;
        }
        return found;
    }
}
