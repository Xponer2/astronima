package play.xponer.astronima.sim.metal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColdWorkingTest {
    private static ColdWorking.Piece workUntil(double blowStrength, double nickel,
                                               java.util.function.Predicate<ColdWorking.Piece> stop) {
        ColdWorking.Piece piece = ColdWorking.Piece.fresh();
        for (int blow = 0; blow < 500 && !stop.test(piece); blow++) {
            piece = ColdWorking.strike(piece, blowStrength, nickel);
        }
        return piece;
    }

    @Test
    void aFreshBilletIsSoftAndFullyDuctile() {
        ColdWorking.Piece fresh = ColdWorking.Piece.fresh();
        assertFalse(fresh.isUsable(), "you cannot make a tool from unworked metal");
        assertEquals(ColdWorking.Verdict.SOFT, ColdWorking.verdict(fresh));
        assertEquals(ColdWorking.FRESH_DUCTILITY, fresh.ductility(), 1e-9);
    }

    /** The two things a blow does, and they go in opposite directions. */
    @Test
    void everyBlowHardensAndSpendsDuctility() {
        ColdWorking.Piece before = ColdWorking.Piece.fresh();
        ColdWorking.Piece after = ColdWorking.strike(before, 0.5, ColdWorking.BASE_NICKEL);

        assertTrue(after.hardness() > before.hardness(), "a blow must harden the metal");
        assertTrue(after.ductility() < before.ductility(), "and must spend its give");
    }

    /** Hardening saturates: dislocations already there obstruct the new ones. */
    @Test
    void hardeningHasDiminishingReturns() {
        ColdWorking.Piece piece = ColdWorking.Piece.fresh();
        ColdWorking.Piece afterFirst = ColdWorking.strike(piece, 0.6, ColdWorking.BASE_NICKEL);
        double firstGain = afterFirst.hardness() - piece.hardness();

        ColdWorking.Piece worked = afterFirst;
        for (int i = 0; i < 5; i++) {
            worked = ColdWorking.strike(worked, 0.6, ColdWorking.BASE_NICKEL);
        }
        ColdWorking.Piece afterLate = ColdWorking.strike(worked, 0.6, ColdWorking.BASE_NICKEL);
        double lateGain = afterLate.hardness() - worked.hardness();

        assertTrue(lateGain < firstGain,
                "later blows must buy less hardness than the first, got "
                        + lateGain + " vs " + firstGain);
    }

    /** Working a piece far enough with no way to anneal must break it. */
    @Test
    void relentlessWorkingCracksThePiece() {
        ColdWorking.Piece piece = workUntil(1.0, ColdWorking.BASE_NICKEL,
                ColdWorking.Piece::cracked);
        assertTrue(piece.cracked(), "with no annealing, cold work has to have a limit");
        assertEquals(ColdWorking.Verdict.CRACKED, ColdWorking.verdict(piece));
    }

    /**
     * A cracked piece is salvage, not scrap.
     *
     * <p>It used to be worth literally nothing, which cost the player a whole billet
     * for one blow too many. Living with a tool that chips teaches the same lesson and
     * takes nothing away, so a crack is now a heavy penalty rather than a total loss.
     */
    @Test
    void aCrackedPieceIsWorthMarkedlyLessButNotNothing() {
        ColdWorking.Piece cracked = workUntil(1.0, ColdWorking.BASE_NICKEL,
                ColdWorking.Piece::cracked);
        ColdWorking.Piece sound = workUntil(0.35, ColdWorking.BASE_NICKEL,
                p -> p.isSound() || p.cracked());

        double crackedQuality = ColdWorking.quality(cracked);
        assertTrue(crackedQuality > 0, "a cracked piece must still be worth making a tool from");
        assertTrue(crackedQuality < ColdWorking.quality(sound) * 0.75,
                "but it must be clearly worse than sound metal: " + crackedQuality
                        + " vs " + ColdWorking.quality(sound));
    }

    /** Sound and merely usable are different questions, and the forge asks both. */
    @Test
    void soundnessIsSeparateFromUsability() {
        ColdWorking.Piece hardAndCracked =
                new ColdWorking.Piece(ColdWorking.USABLE_HARDNESS + 0.1, 0.01, true);
        assertTrue(hardAndCracked.isUsable(),
                "hard enough to be a head is a question about hardness alone");
        assertFalse(hardAndCracked.isSound(),
                "but it is not sound, and the tool made from it will chip");

        ColdWorking.Piece softAndCracked =
                new ColdWorking.Piece(ColdWorking.ANNEALED_HARDNESS, 0.01, true);
        assertFalse(softAndCracked.isUsable(),
                "a piece that cracked before it ever hardened is genuinely scrap");
    }

    /** But a careful smith can always reach a usable head without cracking it. */
    @Test
    void lightWorkReachesAUsableHeadSafely() {
        ColdWorking.Piece piece = workUntil(0.35, ColdWorking.BASE_NICKEL,
                p -> p.isUsable() || p.cracked());
        assertTrue(piece.isUsable(), "patient work must succeed, or the tier is a coin flip");
        assertFalse(piece.cracked());
    }

    /**
     * The trade that makes the blow-strength control real: heavy blows get there
     * faster and leave less in reserve, so speed costs quality rather than being free.
     */
    @Test
    void heavyBlowsAreFasterAndWorse() {
        ColdWorking.Piece gentle = workUntil(0.3, ColdWorking.BASE_NICKEL,
                p -> p.isUsable() || p.cracked());
        ColdWorking.Piece brutal = workUntil(0.9, ColdWorking.BASE_NICKEL,
                p -> p.isUsable() || p.cracked());

        assertTrue(gentle.isUsable() && brutal.isUsable(), "both routes should reach usable");
        assertTrue(gentle.ductility() > brutal.ductility(),
                "gentle work should leave more give in the metal");
        assertTrue(ColdWorking.quality(gentle) > ColdWorking.quality(brutal),
                "and therefore make a better head");
    }

    /** Stopping right at the edge must not score best, or "hit it more" wins again. */
    @Test
    void takingItToTheEdgeIsNotOptimal() {
        ColdWorking.Piece stoppedEarly = workUntil(0.4, ColdWorking.BASE_NICKEL,
                ColdWorking.Piece::isUsable);
        ColdWorking.Piece pushedOn = stoppedEarly;
        for (int i = 0; i < 40 && !pushedOn.cracked() && !pushedOn.isRisky(); i++) {
            pushedOn = ColdWorking.strike(pushedOn, 0.4, ColdWorking.BASE_NICKEL);
        }
        assertTrue(pushedOn.isRisky() || pushedOn.cracked(), "should have reached the edge");
        if (!pushedOn.cracked()) {
            assertTrue(ColdWorking.quality(pushedOn) < 1.0,
                    "a head taken to the brink must not be a perfect head");
        }
    }

    // ------------------------------------------------------------------ composition

    /**
     * Nickel carries the prospecting decision through to the tool: seam metal hardens
     * faster and is correspondingly less forgiving.
     */
    @Test
    void nickelMakesMetalHarderToWorkAndFasterToHarden() {
        assertTrue(ColdWorking.hardeningRate(ColdWorking.SEAM_NICKEL)
                        > ColdWorking.hardeningRate(ColdWorking.BASE_NICKEL),
                "higher nickel should work-harden faster");

        int plainBlows = blowsToCrack(ColdWorking.BASE_NICKEL);
        int seamBlows = blowsToCrack(ColdWorking.SEAM_NICKEL);
        assertTrue(seamBlows < plainBlows,
                "seam metal should run out of give sooner: " + seamBlows + " vs " + plainBlows);
    }

    private static int blowsToCrack(double nickel) {
        ColdWorking.Piece piece = ColdWorking.Piece.fresh();
        int blows = 0;
        while (!piece.cracked() && blows < 500) {
            piece = ColdWorking.strike(piece, 0.8, nickel);
            blows++;
        }
        return blows;
    }

    /**
     * What high nickel actually buys, and what it costs.
     *
     * <p>My first assertion here was that seam metal costs <em>more</em> give to reach
     * a given hardness. The model disagreed and the model was right: a faster
     * work-hardening rate means less strain is needed for the same strength, so seam
     * metal gets there in fewer blows and with more left in reserve.
     *
     * <p>The cost is elsewhere and is real — a shorter total runway before fracture,
     * which {@link #nickelMakesMetalHarderToWorkAndFasterToHarden} covers. So seam
     * metal is better metal that punishes over-working harder, rather than metal that
     * is simply harder to work.
     */
    @Test
    void seamMetalReachesHardnessSoonerAndWithMoreInReserve() {
        ColdWorking.Piece plain = workUntil(0.3, ColdWorking.BASE_NICKEL,
                p -> p.hardness() >= 0.7 || p.cracked());
        ColdWorking.Piece seam = workUntil(0.3, ColdWorking.SEAM_NICKEL,
                p -> p.hardness() >= 0.7 || p.cracked());

        assertFalse(seam.cracked(), "careful work on seam metal should still succeed");
        assertTrue(seam.ductility() > plain.ductility(),
                "hardening faster means reaching the target with more give left");
        assertTrue(ColdWorking.quality(seam) >= ColdWorking.quality(plain),
                "so a well-worked seam head should be at least as good");
    }

    // ---------------------------------------------------------------------- verdicts

    @Test
    void verdictsTrackTheState() {
        assertEquals(ColdWorking.Verdict.SOFT,
                ColdWorking.verdict(ColdWorking.Piece.fresh()));
        assertEquals(ColdWorking.Verdict.READY, ColdWorking.verdict(
                new ColdWorking.Piece(0.7, 0.6, false)));
        assertEquals(ColdWorking.Verdict.RISKY, ColdWorking.verdict(
                new ColdWorking.Piece(0.7, 0.1, false)));
        assertEquals(ColdWorking.Verdict.CRACKED, ColdWorking.verdict(
                new ColdWorking.Piece(0.7, 0.5, true)));
    }

    @Test
    void everyVerdictSaysSomethingUseful() {
        for (ColdWorking.Verdict verdict : ColdWorking.Verdict.values()) {
            assertTrue(verdict.advice().length() > 10, verdict + " has no advice");
        }
    }

    /** A cracked piece is inert: further blows must not resurrect or worsen it. */
    @Test
    void aCrackedPieceStaysCracked() {
        ColdWorking.Piece cracked = new ColdWorking.Piece(0.8, 0.0, true);
        ColdWorking.Piece after = ColdWorking.strike(cracked, 1.0, ColdWorking.BASE_NICKEL);
        assertEquals(cracked, after);
    }
}
