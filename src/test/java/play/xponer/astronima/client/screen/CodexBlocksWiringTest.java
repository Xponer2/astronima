package play.xponer.astronima.client.screen;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code CodexBlocks} draws real Minecraft UI elements ({@code Label}, {@code ItemSlot}, LDLib2's
 * {@code UIElement}) and cannot be exercised from this sourceset — the same MC-classpath gap
 * {@code UnlockTriggersWiringTest}'s own class doc already names. Checked as source facts instead,
 * one per reported bug this class exists to guard against regressing.
 */
class CodexBlocksWiringTest {

    private static final Path FILE =
            Path.of("src/main/java/play/xponer/astronima/client/screen/CodexBlocks.java");

    private static String source() throws IOException {
        return Files.readString(FILE);
    }

    /**
     * <strong>An inline {@code {item:...}} is a real item texture, not bracketed text.</strong>
     * Reported directly: an inline reference that used to look like an item now reads as literal
     * text, e.g. "[Spectral plate]". A real texture needs a real {@link
     * com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot}, which one {@code Label} cannot host
     * mid-string - so the unlocked paragraph/bullet/callout path has to build its content out of
     * real sibling elements (words and slots) rather than one flattened {@code Component}.
     */
    @Test
    void anInlineIconInUnlockedTextIsARealItemSlotNotBracketedText() throws IOException {
        String source = source();
        int iconStart = source.indexOf("private static UIElement inlineIcon(");
        assertTrue(iconStart >= 0, "no method builds a real inline icon element at all");
        // The very next method declared after inlineIcon in the file, so this scan cannot run
        // past it into spansToComponent's own, unrelated Icon case - that one legitimately still
        // builds bracketed text, for the separate locked-content flattening path.
        int iconEnd = source.indexOf("static void wrapped(Label label)", iconStart);
        assertTrue(iconEnd > iconStart, "could not find the end of inlineIcon's body");
        String iconBody = source.substring(iconStart, iconEnd);
        assertTrue(iconBody.contains("new ItemSlot()") && iconBody.contains("setItem("),
                "inlineIcon does not actually construct a real ItemSlot with a real item on it - "
                        + "it must not fall back to bracketed text again");
        assertFalse(iconBody.contains("\"[\" +"),
                "inlineIcon still builds the old bracketed-text placeholder instead of a real slot");
        assertTrue(source.contains("case CodexMarkup.Span.Icon icon -> flow.addChild(inlineIcon(icon.id()))"),
                "richText's Icon case does not route through the real inline icon element");
    }

    /**
     * <strong>The unlocked text path is built of real sibling elements, not one flattened
     * Component.</strong> A single {@code Label} cannot mix wrapped text with a real item texture
     * mid-line, so paragraph/bullet/callout all have to go through the same word-and-icon flow.
     */
    @Test
    void paragraphAndBulletBuildRichTextNotAFlattenedLabel() throws IOException {
        String source = source();
        assertTrue(source.contains("return richText(book, spans, styleClass, \"\");"),
                "paragraph no longer builds its content through richText");
        assertTrue(source.contains("return richText(book, bullet.spans(), \"codex_bullet\", \"-\");"),
                "bullet no longer builds its content through richText");
    }

    /**
     * <strong>A bare {@code [[id]]} link shows the target page's real title, never the raw path
     * id.</strong> Reported directly: working links across the book showed raw ids like
     * "medical/bench" in blue text instead of the article's actual name. {@code CodexMarkup}'s
     * parser fills a bare link's label with the id itself just so the record has something
     * non-null in it - {@code linkLabel} is what resolves that against the real page title
     * instead of ever showing the reader that raw string.
     */
    @Test
    void aBareLinkResolvesToTheRealPageTitleNotTheRawId() throws IOException {
        String source = source();
        assertTrue(source.contains("private static String linkLabel("),
                "no method resolves a link's real display label at all");
        assertTrue(source.contains("book.page(link.page())") && source.contains(".title()"),
                "linkLabel does not actually look up the target page's real title");
        assertTrue(source.contains("if (!link.label().equals(link.page())) {"),
                "linkLabel does not tell an explicit |label apart from the parser's own raw-id "
                        + "default, so an author's deliberate label could be silently overridden too");
    }

    /**
     * <strong>A recipe diagram is sized to its own content, not stretched across the page.</strong>
     * Reported directly: the crafting-grid diagram stretched horizontally across the full page
     * width instead of reading as a compact 3x3 grid and a result. That came from two things
     * together - a {@code widthPercent(100)} row and a {@code flex(1)} spacer pushing the result
     * to the far edge of whatever width the row was given - and both have to be gone, not just one.
     */
    @Test
    void theRecipeDiagramIsNotStretchedToTheFullPageWidth() throws IOException {
        String source = source();
        int recipeStart = source.indexOf("private static UIElement recipe(String itemId)");
        int recipeEnd = source.indexOf("private static UIElement craftingGrid(");
        assertTrue(recipeStart >= 0 && recipeEnd > recipeStart, "could not locate recipe()'s body");
        String recipeBody = source.substring(recipeStart, recipeEnd);
        assertFalse(recipeBody.contains("graph.layout(l -> l.widthPercent(100)"),
                "the recipe row still stretches to 100% of the page width");
        assertFalse(recipeBody.contains("CodexNav.spacer()"),
                "the recipe row still has a flex(1) spacer pushing the result to the far edge");
    }

    /**
     * <strong>A recipe node is just its slot - no redundant name label underneath.</strong>
     * Reported directly: the result's own cell read as oversized, and repeated the item's name in
     * text under the icon when hovering the slot already shows it.
     */
    @Test
    void aRecipeNodeHasNoRedundantNameLabel() throws IOException {
        String source = source();
        int nodeStart = source.indexOf("private static UIElement recipeNode(");
        int nodeEnd = source.indexOf("private static final class RecipeGraph");
        assertTrue(nodeStart >= 0 && nodeEnd > nodeStart, "could not locate recipeNode()'s body");
        String nodeBody = source.substring(nodeStart, nodeEnd);
        assertFalse(nodeBody.contains("new Label()"),
                "recipeNode still builds a name label under the slot, duplicating what hovering "
                        + "the slot already shows");
    }
}
