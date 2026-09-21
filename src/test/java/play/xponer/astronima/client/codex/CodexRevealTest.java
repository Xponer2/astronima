package play.xponer.astronima.client.codex;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan (rule 12): design/codex-disclosure.md §6 — "the toast fires from the exact call site
 * that grants the unlock and reads the same page/id it just wrote." This is the read half of
 * that promise: given an id, find the one real page and the one real sentence it reveals.
 */
class CodexRevealTest {

    private static CodexBook bookWith(String pageId, String markdown) {
        CodexPage page = CodexPage.of(pageId, CodexMarkup.parse(markdown));
        return CodexBook.of(List.of(page));
    }

    @Test
    void findsThePageAndTheFirstRealLineALockHides() {
        CodexBook book = bookWith("survey/shape", """
                ---
                title: The shape of the rock
                ---

                General idea, always visible.

                :::locked studied:reached-the-rim
                The exact radius is 240 blocks.
                :::
                """);

        Optional<CodexReveal> found = CodexReveal.find(book, "studied:reached-the-rim");
        assertTrue(found.isPresent());
        assertEquals("The shape of the rock", found.get().pageTitle());
        assertEquals("The exact radius is 240 blocks.", found.get().snippet());
    }

    @Test
    void anUnknownIdIsNotFound() {
        CodexBook book = bookWith("survey/shape", """
                ---
                title: The shape of the rock
                ---

                :::locked studied:reached-the-rim
                Hidden.
                :::
                """);

        assertTrue(CodexReveal.find(book, "crafted:astronima:nothing_like_this").isEmpty());
    }

    @Test
    void picksTheFirstBlockWithRealTextRatherThanAnEmptyOne() {
        CodexBook book = bookWith("survey/shape", """
                ---
                title: The shape of the rock
                ---

                :::locked crafted:astronima:hematite_ore
                ---

                Real content, after a rule with nothing in it.
                :::
                """);

        Optional<CodexReveal> found = CodexReveal.find(book, "crafted:astronima:hematite_ore");
        assertTrue(found.isPresent());
        assertEquals("Real content, after a rule with nothing in it.", found.get().snippet());
    }

    @Test
    void searchesEveryPageInTheBookNotJustTheFirst() {
        CodexPage first = CodexPage.of("a", CodexMarkup.parse("""
                ---
                title: First page
                ---

                Nothing locked here.
                """));
        CodexPage second = CodexPage.of("b", CodexMarkup.parse("""
                ---
                title: Second page
                ---

                :::locked crafted:astronima:ilmenite_ore
                Found on the second page.
                :::
                """));
        CodexBook book = CodexBook.of(List.of(first, second));

        Optional<CodexReveal> found = CodexReveal.find(book, "crafted:astronima:ilmenite_ore");
        assertTrue(found.isPresent());
        assertEquals("Second page", found.get().pageTitle());
    }
}
