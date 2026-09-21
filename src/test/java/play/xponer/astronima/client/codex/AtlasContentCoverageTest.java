package play.xponer.astronima.client.codex;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The atlas content coverage guard (design/astra-atlas-s2-entry.md section 4.4): "an entry
 * has no information" becomes a build failure, permanently, before the writing (S2c) starts —
 * so that emptiness is never again discovered in play for the fourth time.
 *
 * <h2>What the guard asserts</h2>
 * <ol>
 *   <li>Every node the atlas can draw — every {@code NamedSkyObjects.Placement}, every claim
 *       in {@code Claims.ALL}, every {@code SpectralLine} — has exactly one codex page
 *       carrying its {@code atlas:} key. Walked over the registries, not listed (rule 29).</li>
 *   <li>The mirror direction: every {@code atlas:} key names something that exists —
 *       object/&lt;id&gt; resolves into {@code ObservationTarget}, claim/&lt;id&gt; into
 *       {@code Claims.ALL}, line/&lt;id&gt; into {@code SpectralLine} (rule 29's own rule).</li>
 *   <li>Every such page has a non-empty body beyond its front matter, and an {@code .ru.md}
 *       counterpart (atlas pages are required to be translated; the codex-wide test only
 *       checks what exists, not what must).</li>
 *   <li>The no-lying-unlock rule: a page's authored prose may not name an unlock id in a
 *       {@code :::locked} fence that the model does not grant — walkable here because grants
 *       are data ({@code Claims.staged}'s stage tables), so "research:&lt;claim_id&gt;" and
 *       the two UnlockTriggers namespaces are the whole truth of what can ever open. Rule 33
 *       stated plainly: this catches named ids, not paraphrase — prose that says "opens the
 *       way to a better lens" without an id is a review item, and this guard is honest about
 *       that limit rather than pretending otherwise.</li>
 *   <li>Every claim stage's own prose key ({@code ResearchStage.textKey}) exists in the
 *       English lang file — S2c-2's per-stage text is required, and a stage whose text was
 *       quietly skipped is exactly the failure this key exists to prevent.</li>
 * </ol>
 *
 * <h2>Mutations that must go red (planted and watched)</h2>
 * <ul>
 *   <li>Delete one object's page → guard 1 red.</li>
 *   <li>Point a page's {@code atlas:} key at {@code object/does_not_exist} → guard 2 red.</li>
 *   <li>Empty a page's body → guard 3 red; delete only its {@code .ru.md} → guard 3 red by a
 *       different assertion.</li>
 *   <li>Add a {@code :::locked research:not_a_claim} fence → guard 4 red.</li>
 *   <li>Remove a stage's lang entry → guard 5 red.</li>
 * </ul>
 */
class AtlasContentCoverageTest {
    private static final Path CODEX = Path.of("src/main/resources/assets/astronima/codex");
    private static final Path EN_LANG =
            Path.of("src/generated/resources/assets/astronima/lang/en_us.json");
    private static final Path MAGIC =
            Path.of("src/main/java/play/xponer/astronima/sim/magic");
    private static final Path OPTICS =
            Path.of("src/main/java/play/xponer/astronima/sim/optics");

    /** The atlas key line, as S2 section 3.2 defines it. */
    private static final Pattern ATLAS_KEY =
            Pattern.compile("^atlas:\\s*(\\S+)\\s*$", Pattern.MULTILINE);

    private static final Pattern LOCKED_FENCE =
            Pattern.compile("^:::locked\\s+(\\S+)", Pattern.MULTILINE);

    /** Unlock ids the model can ever grant: research grants from the stage tables, and the
     *  two authored namespaces UnlockTriggers reads. Crafted ids are validated against
     *  CraftingTree's recipe ids; studied is the single rim trigger. */
    private static final Set<String> KNOWN_UNLOCK_NAMESPACES =
            Set.of("research:", "crafted:", "studied:");

    @Test
    void everyAtlasNodeHasExactlyOnePage() throws IOException {
        Map<String, List<Path>> pagesByNode = atlasPagesByNode();
        List<String> missing = new ArrayList<>();
        List<String> duplicated = new ArrayList<>();

        for (String objectId : objectIds()) {
            requirePage(pagesByNode, "object/" + objectId, missing, duplicated);
        }
        for (String claimId : claimIds()) {
            requirePage(pagesByNode, "claim/" + claimId, missing, duplicated);
        }
        for (String lineId : lineIds()) {
            requirePage(pagesByNode, "line/" + lineId, missing, duplicated);
        }

        assertTrue(missing.isEmpty(),
                "atlas nodes with no page - a click that opens nothing is the round-2"
                        + " failure again: " + missing);
        assertTrue(duplicated.isEmpty(),
                "atlas nodes with two pages claiming the same atlas: key - which one is the"
                        + " node's page is then a coin flip: " + duplicated);
    }

    /** The mirror direction: an atlas: key that names nothing is a dangling link (rule 29). */
    @Test
    void everyAtlasKeyNamesSomethingThatExists() throws IOException {
        Set<String> objects = objectIds();
        Set<String> claims = claimIds();
        Set<String> lines = lineIds();
        List<String> dangling = new ArrayList<>();

        for (Map.Entry<String, List<Path>> entry : atlasPagesByNode().entrySet()) {
            String key = entry.getKey();
            String id = key.substring(key.indexOf('/') + 1);
            boolean real = (key.startsWith("object/") && objects.contains(id))
                    || (key.startsWith("claim/") && claims.contains(id))
                    || (key.startsWith("line/") && lines.contains(id));
            if (!real) {
                dangling.add(key + " (on " + entry.getValue() + ")");
            }
        }
        assertTrue(dangling.isEmpty(),
                "atlas: keys pointing at nothing - the entry would open and name a node"
                        + " that does not exist: " + dangling);
    }

    @Test
    void everyAtlasPageHasABodyAndARussianCounterpart() throws IOException {
        List<String> empty = new ArrayList<>();
        List<String> untranslated = new ArrayList<>();
        for (Map.Entry<String, List<Path>> entry : atlasPagesByNode().entrySet()) {
            for (Path page : entry.getValue()) {
                if (bodyLength(page) < 200) {
                    empty.add(page.toString());
                }
                Path ru = Path.of(page.toString().replace(".md", ".ru.md"));
                if (!page.toString().endsWith(".ru.md") && !Files.exists(ru)) {
                    untranslated.add(page.toString());
                }
            }
        }
        assertTrue(empty.isEmpty(),
                "atlas pages whose body is empty or a stub - front matter alone is the"
                        + " 'no information in the entries' complaint, guarded now: " + empty);
        assertTrue(untranslated.isEmpty(),
                "atlas pages with no .ru.md counterpart - rule 31, atlas pages required"
                        + " rather than checked-if-present: " + untranslated);
    }

    /**
     * A locked fence on an atlas page names an unlock id, so its id is checkable here —
     * the one place rule 33's limit does not apply, because the id is structured data, not
     * prose. A prose *mention* of an unlock without the fence is deliberately not caught:
     * that is paraphrase, and the guard says so.
     */
    @Test
    void everyLockedFenceOnAnAtlasPageNamesAGrantTheModelCanGive() throws IOException {
        Set<String> grantable = grantableUnlockIds();
        List<String> liars = new ArrayList<>();
        for (Map.Entry<String, List<Path>> entry : atlasPagesByNode().entrySet()) {
            for (Path page : entry.getValue()) {
                String source = Files.readString(page);
                Matcher m = LOCKED_FENCE.matcher(source);
                while (m.find()) {
                    String id = m.group(1);
                    if (!grantable.contains(id)) {
                        liars.add(page + " locks " + id);
                    }
                }
            }
        }
        assertTrue(liars.isEmpty(),
                "atlas pages lock content behind unlocks the model never grants - a player"
                        + " would complete the whole tree and still see the plate: " + liars);
    }

    /** S2c-2's per-stage prose: every stage's textKey is required in the English lang. */
    @Test
    void everyClaimStageCarriesItsOwnTranslatedText() throws IOException {
        Map<String, String> lang = enLang();
        List<String> missing = new ArrayList<>();
        for (String stageKey : stageTextKeys()) {
            if (!lang.containsKey(stageKey)) {
                missing.add(stageKey);
            }
        }
        assertTrue(missing.isEmpty(),
                "claim stages whose prose key was never written - a stage whose entry says"
                        + " the same thing at stage 1 and stage 3 has failed demand 3's point: "
                        + missing);
    }

    // ------------------------------------------------------------------ source walks

    /** Guard 1's own per-node check: exactly one page must carry {@code key} — none is
     *  {@code missing}, more than one is {@code duplicated} (which page wins the node's
     *  click is then a coin flip, so both directions are real failures, not just the
     *  zero case). */
    private static void requirePage(Map<String, List<Path>> pagesByNode, String key,
                                    List<String> missing, List<String> duplicated) {
        List<Path> pages = pagesByNode.get(key);
        if (pages == null || pages.isEmpty()) {
            missing.add(key);
            return;
        }
        if (pages.size() > 1) {
            duplicated.add(key + " (" + pages + ")");
        }
    }

    private static Map<String, List<Path>> atlasPagesByNode() throws IOException {
        Map<String, List<Path>> byNode = new HashMap<>();
        try (var walk = Files.walk(CODEX)) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".md")
                            && !p.toString().endsWith(".ru.md")).toList()) {
                Matcher m = ATLAS_KEY.matcher(Files.readString(file));
                if (m.find()) {
                    byNode.computeIfAbsent(m.group(1), k -> new ArrayList<>()).add(file);
                }
            }
        }
        return byNode;
    }

    private static long bodyLength(Path page) throws IOException {
        String source = Files.readString(page);
        int end = source.indexOf("---", 3);
        String body = end < 0 ? source : source.substring(end + 3);
        return body.strip().length();
    }

    /**
     * Lowercased, matching {@code Claims.objectId(ObservationTarget)} — the one real spelling
     * every production consumer (ResearchState, ClaimResolvePayload, AtlasUi, the debug command)
     * already reads an object by. Found live, writing the first real content against this guard:
     * an earlier version of this method returned the enum's own raw uppercase name, which no
     * production code anywhere actually looks an object up by — a page keyed the way this method
     * used to want it would have passed the guard and been unreachable from the real atlas.
     */
    private static Set<String> objectIds() throws IOException {
        Set<String> lower = new HashSet<>();
        for (String id : enumConstants(
                OPTICS.resolve("../magic/ObservationTarget.java").normalize(),
                "([A-Z][A-Z0-9_]+)\\(").keySet()) {
            lower.add(id.toLowerCase(Locale.ROOT));
        }
        return lower;
    }

    private static Set<String> claimIds() throws IOException {
        return enumConstants(MAGIC.resolve("Claims.java"), "\"([a-z0-9_]+)\"").keySet();
    }

    /** Lowercased for the same reason {@link #objectIds()} is — no production code reads a line
     *  by its raw enum name either; {@code SpectralLine.id()} itself is built from the lowercase
     *  form. */
    private static Set<String> lineIds() throws IOException {
        Set<String> lower = new HashSet<>();
        for (String id : enumConstants(MAGIC.resolve("SpectralLine.java"),
                "([A-Z][A-Z0-9_]+)\\(").keySet()) {
            lower.add(id.toLowerCase(Locale.ROOT));
        }
        return lower;
    }

    private static List<String> stageTextKeys() throws IOException {
        String claims = Files.readString(MAGIC.resolve("Claims.java"));
        List<String> keys = new ArrayList<>();
        Matcher m = Pattern.compile("(astronima\\.research\\.[a-z0-9_.]+)").matcher(claims);
        while (m.find()) {
            keys.add(m.group(1));
        }
        return keys;
    }

    private static Set<String> grantableUnlockIds() throws IOException {
        Set<String> ids = new HashSet<>();
        for (String claim : claimIds()) {
            ids.add("research:" + claim);
        }
        ids.add("studied:reached-the-rim");
        // crafted: ids — every recipe id CraftingTree can emit, read out of the tree itself.
        Path tree = Path.of("src/main/java/play/xponer/astronima/crafting/CraftingTree.java");
        String source = Files.readString(tree);
        Matcher m = Pattern.compile("(?:Shaped|Shapeless|Cooking|WorldSource|Transformation)"
                        + "\\(\\s*\"([a-z0-9_:]+)\"", Pattern.MULTILINE).matcher(source);
        while (m.find()) {
            ids.add("crafted:" + m.group(1));
        }
        return ids;
    }

    private static Map<String, String> enumConstants(Path file, String pattern)
            throws IOException {
        String source = Files.readString(file);
        Map<String, String> found = new HashMap<>();
        Matcher m = Pattern.compile(pattern).matcher(source);
        while (m.find()) {
            found.put(m.group(1), file.toString());
        }
        return found;
    }

    private static Map<String, String> enLang() throws IOException {
        String source = Files.readString(EN_LANG);
        Map<String, String> lang = new HashMap<>();
        Matcher m = Pattern.compile("\"([a-z0-9_.]+)\\s*\":").matcher(source);
        while (m.find()) {
            lang.put(m.group(1), "");
        }
        return lang;
    }
}
