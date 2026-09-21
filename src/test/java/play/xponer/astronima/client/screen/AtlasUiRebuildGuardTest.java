package play.xponer.astronima.client.screen;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code AtlasUi} draws real Minecraft/LDLib2 UI elements and cannot be exercised from this
 * sourceset — the same MC-classpath gap {@code CodexBlocksWiringTest}'s own class doc names.
 * Checked as source facts instead, guarding the two structural rules design/astra-atlas-
 * redesign.md rests on: §1.1 (motion never rebuilds the element tree) and §7.1 (a claim's figure
 * needs both evidence objects captured, not identified, to appear at all).
 */
class AtlasUiRebuildGuardTest {

    private static final Path FILE =
            Path.of("src/main/java/play/xponer/astronima/client/screen/AtlasUi.java");

    private static String source() throws IOException {
        return Files.readString(FILE);
    }

    /**
     * <strong>design/astra-atlas-redesign.md §1.1's rule, guarded rather than trusted.</strong>
     * §10's own fourth mutation: rebuilding the dynamic layer on every {@code UIEvents.TICK}
     * (instead of only when {@code ResearchState} actually changes) must be caught. A screen the
     * player leaves open while reading is the worst possible place to silently start rebuilding a
     * Taffy layout tree twenty times a second.
     */
    @Test
    void dynamicLayerRebuildsOnlyOnResearchStateChangeNotPerTick() throws IOException {
        String source = source();
        int tickStart = source.indexOf("card.addEventListener(UIEvents.TICK,");
        assertTrue(tickStart >= 0, "no per-tick live-refresh listener found on the card at all");
        int blockEnd = source.indexOf("root.addChild(row);", tickStart);
        assertTrue(blockEnd > tickStart,
                "could not find the end of the tick listener before the card is attached to root");
        String tickBlock = source.substring(tickStart, blockEnd);

        int refreshCalls = countOccurrences(tickBlock, "refresh[0].run();");
        assertEquals(1, refreshCalls,
                "the tick listener calls refresh[0].run() " + refreshCalls + " times - it must call it "
                        + "exactly once, and only from inside the state-changed guard, or animation risks "
                        + "rebuilding the whole dynamic layer every tick (design/astra-atlas-redesign.md §1.1)");

        int ifAt = tickBlock.indexOf("if (!current.equals(state.research))");
        int callAt = tickBlock.indexOf("refresh[0].run();");
        assertTrue(ifAt >= 0 && ifAt < callAt,
                "refresh[0].run() in the tick listener is not guarded by a ResearchState-changed check - "
                        + "every tick would rebuild the dynamic layer, exactly the mistake design/astra-atlas-"
                        + "redesign.md §1.1 exists to forbid");
    }

    /**
     * <strong>Every node/claim icon animates through a {@code DynamicTexture} supplier, never a
     * rebuilt element.</strong> A supplier is the only per-frame hook that does not touch the
     * Taffy tree (design/astra-atlas-redesign.md §1's own researched table) - if the motion code
     * stopped using it, animation would have to come from rebuilding instead, which is exactly
     * what the previous test forbids on the tick path.
     */
    @Test
    void nodesAndClaimsAnimateThroughADynamicTextureSupplier() throws IOException {
        String source = source();
        assertTrue(source.contains("marker.style(s -> s.background(DynamicTexture.of(() -> {"),
                "object markers no longer animate through a DynamicTexture supplier");
        assertTrue(source.contains("s.background(DynamicTexture.of(() ->\n                        claimStrokeFrame("),
                "claim strokes no longer animate through a DynamicTexture supplier");
    }

    /**
     * <strong>design/astra-atlas-s5-presentation.md §S5b: a claim ready to complete right now
     * pulses; nothing else does.</strong> The same {@code DynamicTexture} discipline as the test
     * above, checked at the rail marker's own call site specifically — a static, one-time
     * {@code markerBox.style(s -> s.background(railMarker(...)))} (what this line looked like
     * before this leaf) would compile and run without error, and simply never pulse, which is
     * exactly the kind of silent regression a source scan exists to catch that a screenshot
     * would not.
     */
    @Test
    void theRailsReadyMarkerAnimatesThroughADynamicTextureSupplierToo() throws IOException {
        String source = source();
        assertTrue(source.contains(
                "markerBox.style(s -> s.background(DynamicTexture.of(() -> railMarker(progress, open, nowSeconds()))));"),
                "the rail marker no longer animates through a DynamicTexture supplier - a static "
                        + "assignment here would silently stop the READY pulse without any other "
                        + "test noticing");
        int markerStart = source.indexOf("private static IGuiTexture railMarker(");
        assertTrue(markerStart >= 0, "railMarker is gone or renamed");
        int markerEnd = source.indexOf("\n    }\n", markerStart);
        assertTrue(markerEnd > markerStart, "could not find the end of railMarker's body");
        String body = source.substring(markerStart, markerEnd);
        assertTrue(body.contains("progress == ClaimProgress.READY"),
                "railMarker no longer special-cases READY - the pulse condition itself is gone");
        assertTrue(body.contains("AtlasMotion.breathingBrightnessFraction"),
                "railMarker no longer drives its pulse from AtlasMotion - a hand-rolled sine "
                        + "here would be a second, undocumented copy of the same model (rule 46)");
    }

    /**
     * <strong>round-4 feedback, 2026-08-28: "мало движения в целом" &mdash; opening a node/claim
     * pane used to be an instant swap, the one interaction on this whole screen with no motion
     * at all.</strong> Each of the three pane builders must set its own element hidden and
     * slightly scaled down, then animate it to full opacity and scale via {@code StyleAnimation}.
     * A {@code StyleAnimation} targeting a value the element already starts at (dropping the
     * initial hidden style, the mistake this guards against) would compile, run, and visibly do
     * nothing &mdash; the same silent-regression shape the rail marker's own {@code
     * DynamicTexture} guard above catches for a different property.
     */
    @Test
    void everyPaneSwitchAnimatesFromHiddenRatherThanSwappingInstantly() throws IOException {
        String source = source();
        assertPaneCallsSharedAnimation(source, "private static UIElement claimInfoPane(", "return pane;");
        assertPaneCallsSharedAnimation(source, "private static UIElement objectInfoPane(", "return pane;");
        assertPaneCallsSharedAnimation(source, "private static UIElement spectrumStrip(", "return strip;");

        // applyPaneSwitchAnimation itself: real navigation (samePane false) must still animate
        // from hidden - found live, round 4 ("вкладка как-будто бы перезагружается"): the three
        // methods above used to inline this pattern directly, which is what let arming a filter
        // (a same-pane rebuild, not a navigation) replay it every time with no way to tell the
        // two cases apart. The fix pulled it into one shared method gated on samePane; this half
        // of the test guards that the real navigation path this method exists for still works.
        int helperStart = source.indexOf("private static void applyPaneSwitchAnimation(");
        assertTrue(helperStart >= 0, "applyPaneSwitchAnimation is gone or renamed");
        String helperBody = source.substring(helperStart);
        assertTrue(helperBody.contains("if (samePane) {"),
                "applyPaneSwitchAnimation no longer branches on samePane - a same-pane rebuild "
                        + "(arming a filter) would animate in again, the exact regression this "
                        + "guards");
        assertTrue(helperBody.contains("s.opacity(0f).transform2D(new Transform2D().scale(PANE_SWITCH_START_SCALE))"),
                "applyPaneSwitchAnimation no longer starts a genuinely new pane hidden and scaled "
                        + "down - the switch-in animation below would have nothing to animate from");
        assertTrue(helperBody.contains(".style(PropertyRegistry.OPACITY, 1.0f)")
                        && helperBody.contains(".duration(PANE_SWITCH_DURATION_S)"),
                "applyPaneSwitchAnimation no longer animates a genuinely new pane's opacity back "
                        + "to visible");
        assertTrue(helperBody.contains(".style(PropertyRegistry.TRANSFORM_2D, new Transform2D().scale(1.0f))"),
                "applyPaneSwitchAnimation no longer animates a genuinely new pane's scale back to "
                        + "1.0");
    }

    private static void assertPaneCallsSharedAnimation(String source, String methodSignaturePrefix,
                                                        String returnStatement) {
        int start = source.indexOf(methodSignaturePrefix);
        assertTrue(start >= 0, methodSignaturePrefix + " is gone or renamed");
        int end = source.indexOf(returnStatement, start);
        assertTrue(end > start, "could not find " + returnStatement + " after " + methodSignaturePrefix);
        String body = source.substring(start, end);
        assertTrue(body.contains("applyPaneSwitchAnimation("),
                methodSignaturePrefix + " no longer calls applyPaneSwitchAnimation - either it "
                        + "lost its switch-in animation entirely, or it went back to inlining the "
                        + "pattern directly (the exact shape that caused round 4's "
                        + "\"перезагружается\" regression, since an inlined copy has no samePane "
                        + "gate)");
    }

    /**
     * <strong>round-4 feedback, 2026-08-29: "хитбокс маленький" &mdash; the hover highlight
     * glitching on and off as the pointer crossed from a button's own padding onto its label.
     * </strong> {@code CodexBlocks.clickableRow}'s own comment already names the trap:
     * mouse-enter/leave do not bubble from a child to its parent, so a listener on only the
     * outer element leaves every label-sized area inside it reading as hover-dead. Checked at
     * the three sites this file had that bug: {@code atlasLinkButton}, {@code railRow}, and
     * {@code claimInfoPane}'s Complete button &mdash; each must attach the hover listeners to
     * every one of its own real hit targets, not just the outer element.
     */
    @Test
    void everyHoverableRowListensOnEveryChildHitTargetNotJustItsOwnElement() throws IOException {
        String source = source();
        assertTrue(source.contains("for (UIElement target : List.of(link, label)) {"),
                "atlasLinkButton no longer attaches hover to both link and its label - the "
                        + "label's own area would read as hover-dead again");
        assertTrue(source.contains("for (UIElement target : List.of(row, markerBox, labelBox, label)) {"),
                "railRow no longer attaches hover to every one of its own children - the marker "
                        + "and label areas, most of the row, would read as hover-dead again");
        assertTrue(source.contains("for (UIElement target : List.of(complete, completeLabel)) {"),
                "claimInfoPane's Complete button no longer attaches hover to its own label - the "
                        + "label's own area would read as hover-dead again");
    }

    /**
     * <strong>round-4 feedback, 2026-08-28: "снизу атлас обрезается", still true after the
     * widthPercent(100) fix.</strong> That fix only stopped an unconditional percent-based
     * shrink; it did nothing for a screen whose real GUI area is genuinely smaller than
     * RAIL_WIDTH+PANEL_WIDTH x PANEL_HEIGHT to begin with, which Minecraft's own Auto GUI-scale
     * floor (320x240, {@code Window#calculateScale}) allows for completely ordinary hardware.
     * Checked directly: {@code row} must compute a real {@code fitScale} from the window's own
     * current {@code getGuiScaledWidth()}/{@code getGuiScaledHeight()}, capped so it only ever
     * shrinks (never grows past 1.0), and apply it as row's own transform - a value that could
     * silently stop being read (the mistake this guards against) would leave the panel exactly
     * as clip-prone on a small screen as before this fix.
     */
    @Test
    void rowShrinksToFitAScreenGenuinelySmallerThanTheDesignedSize() throws IOException {
        String source = source();
        assertTrue(source.contains("window.getGuiScaledWidth() / (RAIL_WIDTH + PANEL_WIDTH)")
                        && source.contains("window.getGuiScaledHeight() / PANEL_HEIGHT"),
                "fitScale is no longer computed from the real window's own GUI-scaled size");
        assertTrue(source.contains("float fitScale = Math.min(1f,"),
                "fitScale no longer caps at 1.0 - it would grow the panel past its designed size "
                        + "on a large screen instead of only ever shrinking it on a small one");
        assertTrue(source.contains(".transform2D(new Transform2D().scale(fitScale))"),
                "row no longer applies fitScale as its own transform - a screen smaller than "
                        + "the designed size would clip again exactly as before this fix");
    }

    /**
     * <strong>round-4 regression, 2026-08-29: "и справа и снизу всё обрезается" - worse than
     * before, from a fix attempt that moved {@code fitScale} off {@code row} and onto
     * {@code rail}/{@code card} individually.</strong> The regression's exact mechanism: card's
     * opening pop-in animates its own {@code TRANSFORM_2D} to a hardcoded {@code 1.0f}, so a
     * scale baked into card's own initial style (rather than row's, its parent) got silently
     * overwritten back to full size the moment that animation finished. Checked directly: the
     * fitScale transform lives on {@code row} alone; {@code card}'s own scale style and its
     * opening-animation target both stay the plain {@code 0.94f}/{@code 1.0f} this file always
     * had before fitScale existed, with no {@code fitScale} multiplied into either.
     */
    @Test
    void fitScaleLivesOnRowAloneNotOnCardsOwnAnimatedTransform() throws IOException {
        String source = source();
        assertTrue(source.contains(
                "row.style(s -> s.clip(com.lowdragmc.lowdraglib2.gui.ui.data.Clip.SCISSOR)\n"
                        + "                .transform2D(new Transform2D().scale(fitScale)));"),
                "row no longer carries the fitScale transform directly - if it moved onto a "
                        + "child instead, check that child's own opening-animation target too, "
                        + "the exact trap that caused this regression");
        assertTrue(source.contains("card.style(s -> s.opacity(0f).transform2D(new Transform2D().scale(0.94f)));"),
                "card's own initial transform is no longer the plain 0.94f - if fitScale got "
                        + "folded into it, its opening-animation target below must change too, "
                        + "or the animation silently overwrites the shrink back to full size");
        assertTrue(source.contains(".style(PropertyRegistry.TRANSFORM_2D, new Transform2D().scale(1.0f))"),
                "card's opening-animation target is no longer the plain 1.0f - this is only "
                        + "safe if card's own initial scale (above) is also plain, with fitScale "
                        + "applied to row instead");
    }

    /**
     * <strong>round-4 feedback: "что оно открывает" &mdash; a held claim's own real reward (the
     * {@code research:<id>} grant, consumed by a {@code :::locked} section in
     * {@code codex/spectroscopy/lines.md}) was never named anywhere the player could see it, so
     * completing a claim looked like it did nothing.</strong> Checked directly: the held branch
     * looks the reward page up and, when one exists, adds a line naming it - a silently-removed
     * lookup or display line here is exactly the regression this guards.
     */
    @Test
    void heldClaimNamesItsOwnRewardCodexPage() throws IOException {
        String source = source();
        assertTrue(source.contains("private static String rewardCodexPageTitle(CodexBook book, String unlockId)"),
                "rewardCodexPageTitle is gone or renamed - claimInfoPane's held branch has no way "
                        + "to name a claim's real reward any more");
        int paneStart = source.indexOf("private static UIElement claimInfoPane(");
        assertTrue(paneStart >= 0, "claimInfoPane is gone or renamed");
        // "if (held) {" also occurs inside claimLine, elsewhere in this file - scoped to start
        // the search from claimInfoPane's own method so that earlier, unrelated block is never
        // the one matched.
        int heldStart = source.indexOf("if (held) {", paneStart);
        assertTrue(heldStart >= 0, "claimInfoPane's held branch is gone or restructured");
        int heldEnd = source.indexOf("} else {", heldStart);
        assertTrue(heldEnd > heldStart, "could not find the end of the held branch");
        String heldBody = source.substring(heldStart, heldEnd);
        assertTrue(heldBody.contains("rewardCodexPageTitle(book, \"research:\" + claim.id())"),
                "the held branch no longer looks up this claim's own reward page - a completed "
                        + "claim would go back to visibly doing nothing");
        assertTrue(heldBody.contains("pane.addChild(rewardEl);"),
                "the held branch looks the reward up but no longer adds it to the pane - the "
                        + "lookup would run for nothing");
    }

    /**
     * <strong>round-4 feedback: "объекты в атласе выглядят очень плохо" &mdash; confirmed via
     * LDLib2's own source ({@code SpriteTexture#setColor} multiplies per channel), the sheet's
     * own real colour was being tinted at full strength by the object's representative colour
     * (its own reddest spectral line), and for Helix Nebula specifically that is H-alpha red
     * multiplying against the planetary shader's own non-red-dominant colour &mdash; verified
     * arithmetically to crush toward black.</strong> Checked directly: the tint blends toward
     * white first via {@code lerpColor}, at a strength below 1.0, so the sheet's own real colour
     * can never be fully overridden by a clashing per-object cast again.
     */
    @Test
    void sheetTintBlendsTowardWhiteRatherThanMultiplyingAtFullStrength() throws IOException {
        String source = source();
        assertTrue(source.contains("cell.setColor(lerpColor(0xFFFFFFFF, litColor, SHEET_TINT_STRENGTH));"),
                "sheetFrame no longer blends litColor toward white before tinting the sheet - a "
                        + "full-strength multiply here is what crushed Helix Nebula's own icon "
                        + "toward black");
        assertTrue(source.contains("private static final float SHEET_TINT_STRENGTH = "),
                "SHEET_TINT_STRENGTH is gone or renamed");
        int constAt = source.indexOf("private static final float SHEET_TINT_STRENGTH = ");
        int semiAt = source.indexOf(";", constAt);
        String declared = source.substring(constAt, semiAt);
        assertTrue(!declared.contains("1.0f") && !declared.contains("1f"),
                "SHEET_TINT_STRENGTH looks like it was set back to full strength (1.0) - that is "
                        + "exactly the crushing value this test exists to keep out");
    }

    /**
     * <strong>round-4 feedback: "визуально высота в одном месте а нажать надо на 1 полосу от
     * неё" &mdash; a click on the spectrum strip must resolve to the wavelength the clicked bar
     * was actually drawn at, not a raw continuous position.</strong> A bar is roughly as wide as
     * the server's own match tolerance either side, so the old continuous mapping could miss even
     * when the click visibly landed inside the tall bar's own rectangle.
     */
    @Test
    void spectrumStripClickSnapsToTheSameBarCentreTheBarWasDrawnAt() throws IOException {
        String source = source();
        assertTrue(source.contains(
                "int barIndex = Math.clamp((int) ((local.x - STRIP_LEFT) / (STRIP_WIDTH / (double) STRIP_SAMPLE_COUNT)),"),
                "the strip's click handler no longer snaps to a bar index - a raw continuous "
                        + "local.x here is exactly the mismatch this test exists to catch");
        assertTrue(source.contains("+ (barIndex + 0.5) / STRIP_SAMPLE_COUNT * (Spectrum.VISIBLE_MAX_NM - Spectrum.VISIBLE_MIN_NM);"),
                "the click's candidateNm formula no longer matches the bar-drawing loop's own "
                        + "(i + 0.5) / STRIP_SAMPLE_COUNT centre formula - the two would disagree "
                        + "again about which wavelength a given bar actually represents");
    }

    /**
     * <strong>round-4 feedback: "почему в атласе если просит предмет не отрисовывается сама
     * картинка предмета как это сделано в кодексе" &mdash; {@code {item:...}} markup drew nothing
     * in atlas prose.</strong> Checked directly: the paragraph switch now dispatches
     * {@code CodexMarkup.Span.Icon} to a real drawing call rather than an empty case.
     */
    @Test
    void atlasProseDrawsInlineItemIconsLikeTheCodexDoes() throws IOException {
        String source = source();
        assertTrue(source.contains("case CodexMarkup.Span.Icon icon -> flow.addChild(atlasInlineIcon(icon.id()));"),
                "atlasProseParagraph no longer dispatches Span.Icon to atlasInlineIcon - {item:...} "
                        + "markup in atlas content would draw nothing again");
        assertTrue(source.contains("private static UIElement atlasInlineIcon(String itemId)"),
                "atlasInlineIcon is gone or renamed");
    }

    /**
     * <strong>round-4 feedback: "каждый раз когда нажимаю на фильтр вкладка как-будто бы
     * перезагружается" &mdash; arming a filter rebuilds the same spectrum strip, which used to
     * play the whole "just opened" animation again every time.</strong> Checked directly: {@code
     * refresh[0]} computes a pane identity key before and after, and only the version that
     * changed identity should be treated as a real navigation.
     */
    @Test
    void armingAFilterIsNotTreatedAsNavigatingToADifferentPane() throws IOException {
        String source = source();
        assertTrue(source.contains("private static String paneKey(String openClaimId, String openObjectId, ResearchState research)"),
                "paneKey is gone or renamed - refresh[0] would have no way to tell a same-pane "
                        + "rebuild (arming a filter) from a real navigation");
        int refreshStart = source.indexOf("refresh[0] = () -> {");
        assertTrue(refreshStart >= 0, "the refresh[0] assignment is gone or restructured");
        int refreshEnd = source.indexOf("card.addEventListener(UIEvents.TICK,", refreshStart);
        assertTrue(refreshEnd > refreshStart, "could not find the end of refresh[0]'s own body");
        String refreshBody = source.substring(refreshStart, refreshEnd);
        assertTrue(refreshBody.contains("String newPaneKey = paneKey(state.openClaimId, state.openObjectId, state.research);")
                        && refreshBody.contains("boolean samePane = Objects.equals(state.openPaneKey, newPaneKey);"),
                "refresh[0] no longer computes samePane from the pane key before rebuilding - "
                        + "onArmFilter's own refresh would go back to always looking like a fresh "
                        + "navigation");
        assertTrue(refreshBody.contains("state.openPaneKey = newPaneKey;"),
                "refresh[0] no longer records the new pane key after rebuilding - every "
                        + "subsequent refresh would compare against a stale key");
    }

    /**
     * <strong>round-4 feedback: "вместо того чтобы быстро меняться как-будто молния оно просто
     * изгибается" &mdash; the braid must keep re-jittering into a new shape, not settle once and
     * only wander in place.</strong> Checked directly: {@code claimStrokeFrame} reseeds {@code
     * AtlasGeometry.braidedStrokeStrands} from a coarse time bucket every call, rather than
     * {@code claimLine} computing the strands once and capturing a fixed shape in the closure -
     * the exact regression an earlier version of this file had, and the reason a static shape
     * was mistaken for the request in the first place.
     */
    @Test
    void theBraidReshufflesOnATimeBucketRatherThanSettlingIntoOneFixedShape() throws IOException {
        String source = source();
        assertTrue(source.contains("private static final double RESHUFFLE_INTERVAL_S = "),
                "RESHUFFLE_INTERVAL_S is gone or renamed");
        int frameStart = source.indexOf("private static IGuiTexture claimStrokeFrame(");
        assertTrue(frameStart >= 0, "claimStrokeFrame is gone or renamed");
        int frameEnd = source.indexOf("\n    }\n", frameStart);
        assertTrue(frameEnd > frameStart, "could not find the end of claimStrokeFrame's body");
        String frameBody = source.substring(frameStart, frameEnd);
        assertTrue(frameBody.contains("long timeBucket = (long) Math.floor(t / RESHUFFLE_INTERVAL_S);"),
                "claimStrokeFrame no longer derives a time bucket from RESHUFFLE_INTERVAL_S - "
                        + "the braid would stop re-jittering and settle into one fixed shape "
                        + "again");
        assertTrue(frameBody.contains("AtlasGeometry.braidedStrokeStrands(\n                start.x, start.y, end.x, end.y, ICON_RADIUS, seed + timeBucket);"),
                "claimStrokeFrame no longer reseeds braidedStrokeStrands with the time bucket - "
                        + "the same static-shape regression");
    }

    /**
     * <strong>design/astra-atlas-redesign.md §7.1: a claim's figure needs both evidence objects
     * captured, not identified.</strong> The file this replaced had no gate at all (worse than
     * §7.1 itself assumed) - the claim line was added to the dynamic layer unconditionally. This
     * guards the fixed condition directly: {@code requiredEvidence()} checked against
     * {@code research::captured}, not {@code research::identified}, and not unconditional.
     */
    @Test
    void claimFigureRequiresBothEvidenceObjectsCapturedNotIdentified() throws IOException {
        String source = source();
        int rebuildStart = source.indexOf("private static void rebuildDynamicLayer(");
        assertTrue(rebuildStart >= 0, "rebuildDynamicLayer is gone or renamed");
        int rebuildEnd = source.indexOf("private static Vector2f pixelCenter(", rebuildStart);
        assertTrue(rebuildEnd > rebuildStart, "could not find the end of rebuildDynamicLayer's body");
        String body = source.substring(rebuildStart, rebuildEnd);

        assertTrue(body.contains("requiredEvidence().stream().allMatch(research::captured)"),
                "the claim figure's visibility gate no longer checks that every required-evidence "
                        + "object is captured - it must, per §7.1, and must not check ::identified instead");
        assertTrue(body.contains("if (Claims.SAME_ELEMENTS.requiredEvidence().stream().allMatch(research::captured)) {"),
                "the claimLine addChild call is not actually wrapped in the captured-evidence gate - "
                        + "a claim would draw unconditionally again, the exact bug this fixes");
    }

    /**
     * <strong>design/astra-atlas-redesign-v2.md §2, the bug that started that document:</strong>
     * every atlas node must always be clickable. A prior version attached
     * {@code objectMarker}'s {@code UIEvents.CLICK} listener only inside
     * {@code if (research.captured(objectId))} — an uncaptured node drew identically to a
     * clickable one and silently did nothing when clicked, worse than having no listener at all
     * because nothing told the player it was inert. Checked directly: the listener attachment
     * must appear in {@code objectMarker}'s body with nothing between the method's start and the
     * {@code addEventListener} call that could gate it on {@code captured}.
     */
    @Test
    void everyObjectMarkerIsAlwaysClickableRegardlessOfCaptureState() throws IOException {
        String source = source();
        int markerStart = source.indexOf("private static UIElement objectMarker(");
        assertTrue(markerStart >= 0, "objectMarker is gone or renamed");
        int markerEnd = source.indexOf("private static UIElement objectInfoPane(", markerStart);
        assertTrue(markerEnd > markerStart, "could not find the end of objectMarker's body");
        String body = source.substring(markerStart, markerEnd);

        assertTrue(body.contains("marker.addEventListener(UIEvents.CLICK, event -> onSelect.accept(objectId));"),
                "objectMarker no longer attaches a plain, unconditional CLICK listener");
        int captureCheckAt = body.indexOf("research.captured(objectId)");
        int clickAt = body.indexOf("marker.addEventListener(UIEvents.CLICK,");
        assertTrue(captureCheckAt < 0 || captureCheckAt > clickAt,
                "objectMarker checks research.captured(objectId) before attaching its CLICK "
                        + "listener - the click is conditional on capture state again, exactly "
                        + "the dead-button bug this test exists to catch");
    }

    private static int countOccurrences(String haystack, String needle) {
        int count = 0;
        int at = 0;
        while ((at = haystack.indexOf(needle, at)) >= 0) {
            count++;
            at += needle.length();
        }
        return count;
    }
}
