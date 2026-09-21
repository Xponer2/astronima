package play.xponer.astronima.client.codex;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan (rule 12): design/codex-disclosure.md §12. The {@code :::locked} fence — the one piece of
 * the disclosure mechanism that lives entirely in Minecraft-free code, so it is the one piece a
 * plain JUnit test can actually exercise directly rather than only by source inspection.
 */
class CodexMarkupTest {

    @Nested
    class UnaffectedPages {

        @Test
        void aPageWithNoLockedBlocksParsesExactlyAsBefore() {
            CodexMarkup.Parsed parsed = CodexMarkup.parse("""
                    A paragraph.

                    - a bullet
                    """);
            assertEquals(2, parsed.blocks().size());
            assertInstanceOf(CodexMarkup.Block.Paragraph.class, parsed.blocks().get(0));
            assertInstanceOf(CodexMarkup.Block.Bullet.class, parsed.blocks().get(1));
        }
    }

    @Nested
    class TheFence {

        @Test
        void anEntirePageCanBeOneLockedBlock() {
            CodexMarkup.Parsed parsed = CodexMarkup.parse("""
                    :::locked crafted:astronima:cold_forge
                    The precise numbers live here.
                    :::
                    """);
            assertEquals(1, parsed.blocks().size());
            CodexMarkup.Block.Locked locked = assertInstanceOf(CodexMarkup.Block.Locked.class, parsed.blocks().get(0));
            assertEquals("crafted:astronima:cold_forge", locked.unlockId());
            assertEquals(1, locked.inner().size());
            assertInstanceOf(CodexMarkup.Block.Paragraph.class, locked.inner().get(0));
        }

        @Test
        void lockedAndUnlockedBlocksCanSitInEitherOrder() {
            CodexMarkup.Parsed before = CodexMarkup.parse("""
                    The general idea.

                    :::locked studied:sounded-the-rim
                    The exact radius.
                    :::
                    """);
            assertEquals(2, before.blocks().size());
            assertInstanceOf(CodexMarkup.Block.Paragraph.class, before.blocks().get(0));
            assertInstanceOf(CodexMarkup.Block.Locked.class, before.blocks().get(1));

            CodexMarkup.Parsed after = CodexMarkup.parse("""
                    :::locked studied:sounded-the-rim
                    The exact radius.
                    :::

                    The general idea.
                    """);
            assertInstanceOf(CodexMarkup.Block.Locked.class, after.blocks().get(0));
            assertInstanceOf(CodexMarkup.Block.Paragraph.class, after.blocks().get(1));
        }

        @Test
        void twoLocksOnOnePageKeepIndependentIds() {
            CodexMarkup.Parsed parsed = CodexMarkup.parse("""
                    :::locked crafted:astronima:seismic_probe
                    First fact.
                    :::

                    :::locked studied:surveyed-a-seam
                    Second fact.
                    :::
                    """);
            assertEquals(2, parsed.blocks().size());
            CodexMarkup.Block.Locked first = assertInstanceOf(CodexMarkup.Block.Locked.class, parsed.blocks().get(0));
            CodexMarkup.Block.Locked second = assertInstanceOf(CodexMarkup.Block.Locked.class, parsed.blocks().get(1));
            assertEquals("crafted:astronima:seismic_probe", first.unlockId());
            assertEquals("studied:surveyed-a-seam", second.unlockId());
        }

        /**
         * design/codex-disclosure.md §4: "a run of blocks, not a tag on one" — a locked section
         * can hold several real blocks (a heading, two paragraphs), not just one.
         */
        @Test
        void aLockCanWrapSeveralBlocksAtOnce() {
            CodexMarkup.Parsed parsed = CodexMarkup.parse("""
                    :::locked crafted:astronima:cold_forge
                    ## The precise numbers

                    First paragraph.

                    Second paragraph.
                    :::
                    """);
            CodexMarkup.Block.Locked locked =
                    assertInstanceOf(CodexMarkup.Block.Locked.class, parsed.blocks().get(0));
            assertEquals(3, locked.inner().size());
            assertInstanceOf(CodexMarkup.Block.Heading.class, locked.inner().get(0));
            assertInstanceOf(CodexMarkup.Block.Paragraph.class, locked.inner().get(1));
            assertInstanceOf(CodexMarkup.Block.Paragraph.class, locked.inner().get(2));
        }
    }

    @Nested
    class Malformed {

        /**
         * design/codex-disclosure.md §12: "a :::locked fence left unclosed must degrade to a
         * visible, harmless paragraph — CodexMarkup's own stated rule, 'nothing here throws'."
         * Extended here to "nothing here disappears": the content must still be there, simply
         * not gated, rather than silently dropped.
         */
        @Test
        void anUnclosedFenceStaysVisibleRatherThanVanishing() {
            CodexMarkup.Parsed parsed = CodexMarkup.parse("""
                    Before the fence.

                    :::locked crafted:astronima:cold_forge
                    This never got a closing fence.
                    """);
            assertFalse(parsed.blocks().stream().anyMatch(b -> b instanceof CodexMarkup.Block.Locked),
                    "an unclosed fence must not produce a locked block - it has no proven end");
            boolean sawTheOrphanedText = parsed.blocks().stream()
                    .anyMatch(b -> b instanceof CodexMarkup.Block.Paragraph p
                            && plain(p).contains("never got a closing fence"));
            assertTrue(sawTheOrphanedText,
                    "the unclosed fence's content must still be visible, not silently dropped");
        }

        /**
         * design/codex-disclosure.md §4: "nesting is not supported... flattened into the outer
         * one at parse time." Two gates on the same words collapse to one.
         */
        @Test
        void aNestedFenceFlattensIntoTheOuterOne() {
            CodexMarkup.Parsed parsed = CodexMarkup.parse("""
                    :::locked crafted:astronima:cold_forge
                    Outer text.

                    :::locked studied:something-else
                    Inner text.
                    :::

                    More outer text.
                    :::
                    """);
            assertEquals(1, parsed.blocks().size(),
                    "a nested lock must not produce two Locked blocks on the page");
            CodexMarkup.Block.Locked outer =
                    assertInstanceOf(CodexMarkup.Block.Locked.class, parsed.blocks().get(0));
            assertEquals("crafted:astronima:cold_forge", outer.unlockId(),
                    "the outer gate must be the one that survives");
            assertFalse(outer.inner().stream().anyMatch(b -> b instanceof CodexMarkup.Block.Locked),
                    "the inner gate must have been unwrapped, not merely relabelled");
            assertEquals(3, outer.inner().size(), "all three real paragraphs must still be present");
        }
    }

    private static String plain(CodexMarkup.Block.Paragraph paragraph) {
        StringBuilder text = new StringBuilder();
        for (CodexMarkup.Span span : paragraph.spans()) {
            if (span instanceof CodexMarkup.Span.Text t) {
                text.append(t.value());
            }
        }
        return text.toString();
    }
}
