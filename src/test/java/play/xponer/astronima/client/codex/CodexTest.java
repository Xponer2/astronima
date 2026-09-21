package play.xponer.astronima.client.codex;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The guide format, and the guides that ship with it.
 *
 * <p>Both halves matter and they fail differently. The <strong>format</strong> has to survive
 * whatever somebody types into a file, because guides are edited by hand between play sessions and
 * a typo that crashed the book would make the book the most dangerous thing in the mod. The
 * <strong>content</strong> has to actually load and its links have to go somewhere — a guide that
 * points at a page which is not there is the same failure as a crafting dead end.
 */
class CodexTest {
    /**
     * <p><strong>The nine per-picture overlap tests that used to live here are gone.</strong> They
     * were a list, plus a tenth test whose whole job was noticing when somebody forgot to extend
     * the list — a list maintaining a list. {@code GuiLayoutTest} now walks the client package,
     * finds every declared layout and checks it, so a panel written next month is covered the day
     * it is written rather than the day somebody remembers.
     */


    private static final char FOLDER = java.io.File.separatorChar;
    private static final Path GUIDES = Path.of("src/main/resources/assets/astronima/codex");

    @Test
    void aHeaderNamesThePageAndAMissingOneDoesNotStopIt() {
        var withHeader = CodexMarkup.parse("""
                ---
                title: Sizing a conductor
                section: Electrical
                order: 20
                ---

                A wire has three properties.
                """);
        assertEquals("Sizing a conductor", withHeader.field("title", "?"));
        assertEquals(20, withHeader.number("order", 0));

        // The cheapest possible guide is a filename and a paragraph, and it has to work.
        CodexPage bare = CodexPage.of("electrical/notes_on_wire",
                CodexMarkup.parse("Just a sentence."));
        assertEquals("notes on wire", bare.title());
        assertEquals(1, bare.blocks().size());
    }

    @Test
    void headingsBulletsAndCalloutsAreTheirOwnThing() {
        var parsed = CodexMarkup.parse("""
                ## A heading

                A paragraph that runs
                across two lines in the file.

                - a bullet
                > a callout
                ---
                """);
        List<CodexMarkup.Block> blocks = parsed.blocks();
        assertTrue(blocks.get(0) instanceof CodexMarkup.Block.Heading heading
                && heading.level() == 2 && heading.text().equals("A heading"));
        assertTrue(blocks.get(1) instanceof CodexMarkup.Block.Paragraph);
        assertTrue(blocks.get(2) instanceof CodexMarkup.Block.Bullet);
        assertTrue(blocks.get(3) instanceof CodexMarkup.Block.Callout);
        assertTrue(blocks.get(4) instanceof CodexMarkup.Block.Rule);
    }

    /**
     * <strong>A hard line break in the file must not become one on screen.</strong> The screen
     * wraps to its own width; keeping the author's line endings would put a ragged edge wherever
     * their editor happened to be.
     */
    @Test
    void linesOfOneParagraphAreJoined() {
        var parsed = CodexMarkup.parse("one\ntwo\nthree");
        assertEquals(1, parsed.blocks().size());
        assertTrue(CodexMarkup.plainText(parsed).contains("one two three"));
    }

    @Test
    void inlineRunsKeepTheOrderTheyWereWrittenIn() {
        List<CodexMarkup.Span> spans = CodexMarkup.spans(
                "A **fuse** {item:astronima:power_fuse} see [[electrical/sizing|the gauges]].");
        assertTrue(spans.get(0) instanceof CodexMarkup.Span.Text first && !first.bold());
        assertTrue(spans.get(1) instanceof CodexMarkup.Span.Text bold && bold.bold()
                && bold.value().equals("fuse"));
        assertTrue(spans.get(3) instanceof CodexMarkup.Span.Icon icon
                && icon.id().equals("astronima:power_fuse"));
        CodexMarkup.Span.Link link = (CodexMarkup.Span.Link) spans.get(5);
        assertEquals("electrical/sizing", link.page());
        assertEquals("the gauges", link.label());
    }

    /**
     * <strong>Nothing a person can type may throw.</strong> Not an unclosed link, not a stray
     * brace, not an empty file. A guide is content; the cost of a mistake in it is a line that
     * looks wrong, never a crash.
     */
    @Test
    void nothingAnAuthorCanTypeBreaksTheParser() {
        for (String awkward : new String[] {"", "---", "---\ntitle: x", "[[", "]]", "{item:",
                "{item:}", "[[|]]", "**", "***unclosed", "#", "> ", "- ",
                "[[a]][[b]]{item:c}**d**"}) {
            var parsed = CodexMarkup.parse(awkward);
            assertTrue(parsed.blocks() != null, "parsing " + awkward + " produced nothing at all");
            CodexPage.of("test/page", parsed).links();
        }
    }

    @Test
    void picturesAndRecipesAreTheirOwnBlocks() {
        var parsed = CodexMarkup.parse("""
                ![a wiring diagram](astronima:textures/codex/run.png 160x90)
                {recipe:astronima:power_fuse}
                """);
        var image = (CodexMarkup.Block.Image) parsed.blocks().get(0);
        assertEquals("astronima:textures/codex/run.png", image.figure().texture());
        assertEquals(160, image.figure().width());
        assertEquals(90, image.figure().height());
        assertEquals("a wiring diagram", image.figure().caption());
        assertEquals("astronima:power_fuse",
                ((CodexMarkup.Block.Recipe) parsed.blocks().get(1)).item());

        // And a picture with no size still loads, because a guide is hand-edited.
        var loose = CodexMarkup.parse("![x](astronima:textures/codex/run.png)");
        assertTrue(loose.blocks().get(0) instanceof CodexMarkup.Block.Image);
    }

    /** A real multiblock's own footprint, read out of the model at draw time (design/
     *  astra-ritual-grammar.md §1) - the same "id in braces" shape {@code {recipe:...}} already
     *  uses, for a structure instead of a crafting grid. */
    @Test
    void structuresAreTheirOwnBlock() {
        var parsed = CodexMarkup.parse("{structure:astra_altar}");
        assertEquals("astra_altar",
                ((CodexMarkup.Block.Structure) parsed.blocks().get(0)).id());
    }

    /**
     * A markdown table is real rows and columns, not one paragraph with the pipes and dashes
     * still in it — the actual shape design/terminals.ru.md's own stud table was rendering as,
     * reported directly as "текстовая таблица... отрисовывается плохо" before this existed.
     */
    @Test
    void aTableParsesIntoRealRowsAndColumns() {
        var parsed = CodexMarkup.parse("""
                | Stud | Does |
                |---|---|
                | `enable` | listens |
                | `power` | both ways |
                """);
        assertEquals(1, parsed.blocks().size(),
                "the header, the rule row and both body rows should be one Table block, not four");
        var table = (CodexMarkup.Block.Table) parsed.blocks().get(0);
        assertEquals(2, table.header().size());
        assertEquals("Stud", plainOf(table.header().get(0)));
        assertEquals("Does", plainOf(table.header().get(1)));
        assertEquals(2, table.rows().size(), "the rule row must not become a third, empty row");
        assertEquals("enable", plainOf(table.rows().get(0).get(0)));
        assertEquals("both ways", plainOf(table.rows().get(1).get(1)));
    }

    /**
     * A line that merely starts and ends with {@code |} — with nothing that reads as a rule row
     * after it — is not a one-row table nobody meant to write. It stays a paragraph.
     */
    @Test
    void aPipeLineWithNoRuleRowIsJustAParagraph() {
        var parsed = CodexMarkup.parse("|not a table, just a line that starts and ends oddly|");
        assertTrue(parsed.blocks().get(0) instanceof CodexMarkup.Block.Paragraph,
                "a single | line with no rule row underneath it is not a table");
    }

    private static String plainOf(java.util.List<CodexMarkup.Span> spans) {
        StringBuilder out = new StringBuilder();
        for (CodexMarkup.Span span : spans) {
            if (span instanceof CodexMarkup.Span.Text text) {
                out.append(text.value());
            }
        }
        return out.toString();
    }

    // ---------------------------------------------------------------- the guides that ship

    /**
     * The book as one language sees it.
     *
     * <p>A translation lives beside its page - {@code sizing.md} and {@code sizing.ru.md} - because
     * a guide is a file, and translating a file means writing another file. A page of prose inside
     * a lang-key JSON string is a page nobody will ever edit.
     */
    private static CodexBook shipped(String language) throws IOException {
        java.util.Map<String, CodexPage> best = new java.util.LinkedHashMap<>();
        try (Stream<Path> found = Files.walk(GUIDES)) {
            for (Path file : found.filter(at -> at.toString().endsWith(".md")).sorted().toList()) {
                String path = GUIDES.relativize(file).toString().replace(FOLDER, '/');
                path = path.substring(0, path.length() - 3);
                int dot = path.lastIndexOf('.');
                String tag = dot < 0 ? "" : path.substring(dot + 1);
                String id = dot < 0 ? path : path.substring(0, dot);
                if (!tag.isEmpty() && !tag.equals(language)) {
                    continue;
                }
                if (tag.isEmpty() && best.containsKey(id)) {
                    continue;
                }
                best.put(id, CodexPage.of(id, CodexMarkup.parse(Files.readString(file))));
            }
        }
        return CodexBook.of(new ArrayList<>(best.values()));
    }

    private static CodexBook shipped() throws IOException {
        return shipped("");
    }

    /**
     * <strong>A translation must be of a page that exists, and must load.</strong>
     *
     * <p>Otherwise a renamed English page leaves a Russian orphan that never appears and nobody
     * notices - the same rot the link check exists for, one directory over.
     */
    @Test
    void everyTranslationBelongsToAPage() throws IOException {
        CodexBook english = shipped();
        List<String> orphans = new ArrayList<>();
        try (Stream<Path> found = Files.walk(GUIDES)) {
            for (Path file : found.filter(at -> at.toString().endsWith(".md")).toList()) {
                String path = GUIDES.relativize(file).toString().replace(FOLDER, '/');
                path = path.substring(0, path.length() - 3);
                int dot = path.lastIndexOf('.');
                if (dot < 0) {
                    continue;
                }
                String id = path.substring(0, dot);
                if (english.page(id) == null) {
                    orphans.add(path + " translates a page that does not exist");
                    continue;
                }
                CodexPage page = CodexPage.of(id, CodexMarkup.parse(Files.readString(file)));
                if (page.title().isBlank() || page.blocks().isEmpty()) {
                    orphans.add(path + " has no title or no content");
                }
            }
        }
        assertTrue(orphans.isEmpty(), "these translations are stranded: " + orphans);
    }

    /**
     * <strong>A picture that is not there is worse than no picture.</strong>
     *
     * <p>The page draws a labelled gap rather than crashing, which is right — and it means a
     * missing diagram is invisible to everything except somebody looking at that page. Same failure
     * as a dead link, in a different medium.
     */
    @Test
    void everyDiagramNamesATextureThatExists() throws IOException {
        List<String> missing = new ArrayList<>();
        try (Stream<Path> found = Files.walk(GUIDES)) {
            for (Path file : found.filter(at -> at.toString().endsWith(".md")).toList()) {
                for (CodexMarkup.Block block
                        : CodexMarkup.parse(Files.readString(file)).blocks()) {
                    if (!(block instanceof CodexMarkup.Block.Image image)) {
                        continue;
                    }
                    String id = image.figure().texture();
                    int colon = id.indexOf(':');
                    Path texture = Path.of("src/main/resources/assets",
                            colon < 0 ? "astronima" : id.substring(0, colon),
                            colon < 0 ? id : id.substring(colon + 1));
                    if (!Files.exists(texture)) {
                        missing.add(file.getFileName() + " draws " + id
                                + ", which is not a file");
                    }
                }
            }
        }
        assertTrue(missing.isEmpty(), "these pages have a hole where a diagram should be: "
                + missing);
    }

    /** And the translated book must hold together on its own: no dead links in Russian either. */
    @Test
    void theRussianBookHasNoDeadLinks() throws IOException {
        assertTrue(shipped("ru").brokenLinks().isEmpty(),
                "the Russian codex sends the player nowhere: " + shipped("ru").brokenLinks());
    }

    @Test
    void everyShippedGuideLoadsAndIsFiled() throws IOException {
        CodexBook book = shipped();
        assertTrue(!book.isEmpty(), "no guides shipped at all");
        List<String> unfiled = new ArrayList<>();
        for (CodexBook.Section section : book.sections()) {
            for (CodexPage page : section.pages()) {
                if (page.title().isBlank() || page.blocks().isEmpty()) {
                    unfiled.add(page.id() + " has no title or no content");
                }
                if (page.section().equals("Field notes")) {
                    unfiled.add(page.id() + " declares no section, so it lands in the drawer"
                            + " nobody opens");
                }
            }
        }
        assertTrue(unfiled.isEmpty(), "these guides are not properly filed: " + unfiled);
    }

    /**
     * <strong>A link that goes nowhere is a crafting dead end with words.</strong> The book sends
     * the player somewhere and there is nothing there, and hand-edited cross-references rot the
     * moment a file is renamed.
     */
    @Test
    void noGuidePointsAtAPageThatIsNotThere() throws IOException {
        assertTrue(shipped().brokenLinks().isEmpty(),
                "the codex sends the player to pages that do not exist: "
                        + shipped().brokenLinks());
    }

    /**
     * <strong>This codex's own link syntax is {@code [[id]]} / {@code [[id|label]]}, never
     * markdown's {@code [text](target)}.</strong> {@code CodexMarkup.spans()} does not recognize
     * the second form at all, so it never becomes a {@code Span.Link} - it falls straight through
     * as inert plain text, with no colour, no related-page pill at the foot of the page, and no
     * click target. Reported directly: a page said "see 'Things that happen up there' (sky/events)"
     * with the parenthesised target sitting right next to the words, and there was still no real
     * link, because {@code (sky/events)} was never parsed as anything but four more words.
     *
     * <p>The exclusion for a leading {@code !} keeps this off {@code ![caption](namespace:path)}
     * image syntax, which is real, recognized markup elsewhere in this same parser and always
     * carries a {@code :} in its target - unlike an internal page id, which never does.
     */
    private static final Pattern MARKDOWN_STYLE_LINK =
            Pattern.compile("(?<!!)\\[[^\\[\\]]+]\\([a-z_]+(?:/[a-z_]+)+\\)");

    @Test
    void theMarkdownLinkDetectorActuallyCatchesTheBrokenSyntax() {
        assertTrue(MARKDOWN_STYLE_LINK.matcher(
                        "See [Every light has a fingerprint](spectroscopy/lines) for what that means.")
                        .find(),
                "the detector the next test relies on does not even catch its own textbook "
                        + "example of the bug it exists to find");
        assertTrue(!MARKDOWN_STYLE_LINK.matcher(
                        "![a wiring diagram](astronima:textures/codex/run.png)").find(),
                "the detector must not flag real image syntax as a broken link");
    }

    @Test
    void noGuideUsesMarkdownStyleLinksInsteadOfDoubleBrackets() throws IOException {
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> found = Files.walk(GUIDES)) {
            for (Path file : found.filter(at -> at.toString().endsWith(".md")).toList()) {
                if (MARKDOWN_STYLE_LINK.matcher(Files.readString(file)).find()) {
                    offenders.add(GUIDES.relativize(file).toString());
                }
            }
        }
        assertTrue(offenders.isEmpty(),
                "these pages use markdown's [text](target) link syntax, which this codex's own "
                        + "parser never recognizes as a link at all - it renders as plain text with "
                        + "no click target and no related-page pill. Use [[id|label]] instead: "
                        + offenders);
    }

    /**
     * <strong>The mod has not shipped yet, so no player has ever seen an earlier version of
     * anything.</strong> A page explaining what changed since a version nobody has played is not
     * lore, it is a dev note that leaked into the book - reported directly against a page titled
     * "Calibration, and why the dial went away", which spent several paragraphs explaining that a
     * slider "used to" be there and an "early version" of the mechanic worked differently.
     */
    private static final List<String> HISTORICAL_PHRASES =
            List.of("used to be", "early version of this", "stopped being", "went away");

    @Test
    void noGuideReferencesARemovedMechanicNoPlayerEverSaw() throws IOException {
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> found = Files.walk(GUIDES)) {
            for (Path file : found.filter(at -> at.toString().endsWith(".md")).toList()) {
                String source = Files.readString(file).toLowerCase(java.util.Locale.ROOT);
                for (String phrase : HISTORICAL_PHRASES) {
                    if (source.contains(phrase)) {
                        offenders.add(GUIDES.relativize(file) + " contains \"" + phrase + "\"");
                    }
                }
            }
        }
        assertTrue(offenders.isEmpty(),
                "these pages talk about the mod's own development history (a control that "
                        + "\"used to\" exist, an \"early version\" that worked differently) instead "
                        + "of describing the one version that has ever shipped: " + offenders);
    }

    @Test
    void searchFindsAPageByItsTitleBeforeItsBody() throws IOException {
        CodexBook book = shipped();
        List<CodexPage> hits = book.search("sizing");
        assertTrue(!hits.isEmpty(), "searching for a word in a title found nothing");
        assertTrue(hits.get(0).title().toLowerCase(java.util.Locale.ROOT).contains("sizing"),
                "a body match outranked the page actually called that");
    }
}
