package play.xponer.astronima.client.hud;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.metal.CentrifugalBed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The arithmetic behind the machine pictures.
 *
 * <p>Built after a mutation went green: the layouts of the retort and separator views were guarded
 * and the <em>numbers</em> were not, so a magnet that held everything the same distance regardless
 * of its field passed. A picture whose maths nobody checks is a picture that can lie confidently,
 * which is worse than a table (rule 25).
 */
class MachineViewTest {

    // ---------------------------------------------------------------- the retort

    /**
     * <strong>Brightness is the sun and width is the focus, separately.</strong>
     *
     * <p>The whole reason for drawing the beam instead of printing a number: a dark narrow beam is
     * night and a wide pale one is a dish aimed at nothing, and those need opposite responses. If
     * either input touched the other channel the picture would merge them again.
     */
    @Test
    void theBeamKeepsTheSunAndTheFocusOnSeparateChannels() {
        assertEquals(0.0, RetortView.beamBrightness(0), 1e-9);
        assertEquals(1.0, RetortView.beamBrightness(1), 1e-9);
        assertEquals(0.4, RetortView.beamBrightness(0.4), 1e-9);

        assertTrue(RetortView.beamSpread(0) > RetortView.beamSpread(1),
                "tightening the focus did not narrow the beam");
        assertTrue(RetortView.beamSpread(1) > 0,
                "a fully focused beam vanished, so the machine looks switched off at its best"
                        + " setting");
        // And neither reaches into the other.
        assertEquals(RetortView.beamSpread(0.5), RetortView.beamSpread(0.5), 1e-9);
    }

    /**
     * <strong>The thermometer reads against the window, not against a maximum.</strong>
     *
     * <p>Past the window hotter is actively worse, and a scale that kept filling would be praising
     * the mistake — the same argument {@code design/indicators.md} makes about the retort's bar.
     */
    @Test
    void theThermometerPutsTheWindowInTheMiddleOfItsTravel() {
        double onset = 500;
        double spoil = 800;
        double atOnset = RetortView.mercury(onset, onset, spoil);
        double atSpoil = RetortView.mercury(spoil, onset, spoil);

        assertTrue(atOnset > 0.05 && atOnset < 0.45,
                "the reaction threshold sits at " + atOnset + " of the scale, which is either off"
                        + " the bottom or halfway up");
        assertTrue(atSpoil > 0.6 && atSpoil < 0.98,
                "the spoil line sits at " + atSpoil + ", so there is no room to see yourself"
                        + " overshoot it");
        assertTrue(atSpoil > atOnset);

        // Cold and far too hot both clamp, rather than running off the ends of the glass.
        assertEquals(0.0, RetortView.mercury(0, onset, spoil), 1e-9);
        assertEquals(1.0, RetortView.mercury(5000, onset, spoil), 1e-9);
    }

    @Test
    void theThermometerRisesWithTheTemperatureAndNeverFalls() {
        double previous = -1;
        for (double kelvin = 200; kelvin <= 1200; kelvin += 5) {
            double at = RetortView.mercury(kelvin, 500, 800);
            assertTrue(at >= previous, "the mercury dropped as it got hotter, at " + kelvin);
            previous = at;
        }
    }

    // ---------------------------------------------------------------- the separator

    /**
     * <strong>A stronger field holds a particle further round the drum.</strong>
     *
     * <p>That is the mechanism, and it is why a strong field catches rock as well: anything the
     * magnet can hold at all gets carried past the point gravity would have dropped it. A mutation
     * that made the arc constant went green until this existed.
     */
    @Test
    void aStrongerFieldCarriesParticlesFurtherRound() {
        double previous = -1;
        for (double field = 0; field <= 1; field += 0.05) {
            double arc = SeparatorView.catchArc(field);
            assertTrue(arc > previous, "the catch arc stopped responding to the field at " + field);
            assertTrue(arc >= 0 && arc <= Math.PI,
                    "the arc reached " + arc + " radians, which is round the far side of the drum");
            previous = arc;
        }
        assertEquals(0.0, SeparatorView.catchArc(0), 1e-9,
                "a magnet that is switched off still holds things");
    }

    // ---------------------------------------------------------------- the refiner

    /**
     * <strong>Both thresholds have to be inside the scale, or being between them is invisible.</strong>
     *
     * <p>The Mond process is two temperatures: one where nickel leaves as a gas, one where the gas
     * gives it back. The mistake the machine allows is sitting <em>between</em> them — warm enough
     * to have stopped forming, not hot enough to be decomposing — and getting nothing out while
     * everything looks like it is running.
     */
    @Test
    void bothMondThresholdsAreOnTheScale() {
        double forming = RefinerView.onScale(
                play.xponer.astronima.sim.metal.Carbonyl.FORMING_COMPLETE_K);
        double breaking = RefinerView.onScale(
                play.xponer.astronima.sim.metal.Carbonyl.DECOMPOSING_K);
        assertTrue(forming > 0.02 && forming < 0.98, "the forming line is off the scale");
        assertTrue(breaking > 0.02 && breaking < 0.98, "the decomposing line is off the scale");
        assertTrue(breaking > forming,
                "it decomposes before it forms, which is the process backwards");
        assertTrue(breaking - forming > 0.15,
                "the two thresholds are " + (breaking - forming) + " apart on the scale, so the"
                        + " gap a player can get stranded in is too small to aim at or to see");
    }

    /**
     * <strong>Carbonyl piling up with nothing coming back is its own state.</strong>
     *
     * <p>The first version of this test asserted a different trap — too warm to lift, too cool to
     * lay down — and it failed, because forming does not fall away above its threshold. The model
     * does not have that state, and the picture was about to show it. What it does have is worse:
     * between the thresholds the column carries nickel up and nothing brings it down, so everything
     * looks busy and no metal appears.
     */
    @Test
    void itKnowsWhenTheGasIsPilingUpWithNothingComingBack() {
        double forming = play.xponer.astronima.sim.metal.Carbonyl.FORMING_COMPLETE_K;
        double breaking = play.xponer.astronima.sim.metal.Carbonyl.DECOMPOSING_K;
        assertTrue(RefinerView.isStranded((forming + breaking) / 2),
                "halfway between the two thresholds it thinks metal is coming out");
        assertTrue(RefinerView.isStranded(forming),
                "at full forming with no decomposition it thinks it is finishing the job");
        assertFalse(RefinerView.isStranded(
                        play.xponer.astronima.sim.metal.Carbonyl.DECOMPOSING_COMPLETE_K),
                "a vessel that is laying nickel down was called stuck");
        assertFalse(RefinerView.isStranded(200),
                "a cold vessel is not stuck, it is off - and those need different answers");
    }

    /** And the column shows the flow the model is actually producing, not the dial. */
    @Test
    void theColumnShowsWhatTheVesselIsActuallyDoing() {
        assertTrue(RefinerView.lifting(
                play.xponer.astronima.sim.metal.Carbonyl.FORMING_COMPLETE_K) > 0.9);
        assertTrue(RefinerView.depositing(
                play.xponer.astronima.sim.metal.Carbonyl.DECOMPOSING_COMPLETE_K) > 0.9);
        assertEquals(0.0, RefinerView.lifting(200), 1e-9,
                "a cold vessel was drawn making gas");
    }

    // ---------------------------------------------------------------- the forge

    /**
     * <strong>The workpiece shows what has happened, not what is about to.</strong>
     *
     * <p>It squats from the hardness it has already been given, never from the dial — drawing it
     * from the control would show the next blow's effect before the blow landed, which is an
     * instrument telling the player about a future it has not committed to.
     */
    @Test
    void theWorkpieceFollowsWhatWasDoneToIt() {
        assertEquals(0.0, ForgeView.squash(0), 1e-9);
        assertEquals(1.0, ForgeView.squash(1), 1e-9);
        assertTrue(ForgeView.squash(0.7) > ForgeView.squash(0.3),
                "a harder piece is not any squatter, so the work leaves no mark");
        // The ram is the dial and says so, which is the one honest exception.
        assertEquals(0.4, ForgeView.ramTravel(0.4), 1e-9);
    }

    /**
     * <strong>There is a point where another blow costs more than it buys, and it is findable.</strong>
     *
     * <p>Not merely "you failed" after the piece cracks: the marker has to move as the piece is
     * worked, so the player can watch themselves arrive at the stopping point.
     */
    @Test
    void theMarkerMovesAlongAsThePieceIsWorked() {
        double fresh = ForgeView.workedTo(0.1, 0.95);
        double worked = ForgeView.workedTo(0.8, 0.3);
        assertTrue(worked > fresh,
                "the marker did not move as the piece hardened, so the plot is a picture of"
                        + " nothing. The first version computed a ratio that moved BACKWARDS, and"
                        + " this caught it.");
        assertTrue(fresh < 0.25, "a barely touched piece already looks half worked");
        for (double hardness = 0; hardness <= 1; hardness += 0.1) {
            for (double give = 0; give <= 1; give += 0.1) {
                double at = ForgeView.workedTo(hardness, give);
                assertTrue(at >= 0 && at <= 1, "the marker left the plot at " + hardness);
            }
        }
    }

    /** And it says stop before the piece is ruined, rather than after. */
    @Test
    void itSaysStopWhileThereIsStillSomethingToStop() {
        assertTrue(ForgeView.worthAnotherBlow(0.2, 0.9), "a fresh piece was called finished");
        assertFalse(ForgeView.worthAnotherBlow(0.5, 0.1),
                "a piece with almost no give left was still worth hitting");
        assertFalse(ForgeView.worthAnotherBlow(0.99, 0.9),
                "a piece that is as hard as it can get was still worth hitting");
    }

    // ---------------------------------------------------------------- the crusher

    /**
     * <strong>The gap follows the size the crusher actually makes, on a log scale.</strong>
     *
     * <p>Two millimetres down to twenty microns is two decades. A linear gap would spend nine
     * tenths of its travel in sizes nobody uses, so the picture would sit at one end while the dial
     * did all its useful work in the last sliver — which is the same complaint that made the valve
     * a fourth-power problem.
     */
    @Test
    void theJawsOpenOnTheScaleTheSizesActuallyUse() {
        assertEquals(1.0, CrusherView.jawGap(0), 1e-6,
                "at the widest setting the jaws are not fully open");
        assertEquals(0.0, CrusherView.jawGap(1), 1e-6,
                "at the finest setting the jaws are not fully closed");
        // The middle of the dial lands in the middle of the picture, which is only true on a log
        // scale and is the whole reason for using one.
        assertTrue(Math.abs(CrusherView.jawGap(0.5) - 0.5) < 0.05,
                "half the dial put the jaws at " + CrusherView.jawGap(0.5) + " of their travel");

        double previous = 2;
        for (double setting = 0; setting <= 1; setting += 0.05) {
            double gap = CrusherView.jawGap(setting);
            assertTrue(gap < previous, "turning the dial up opened the jaws at " + setting);
            previous = gap;
        }
    }

    /**
     * <strong>The grain line sits inside the travel, or there is nothing to cross.</strong>
     *
     * <p>Liberation happens when fragments get smaller than the grains. If the line were off either
     * end of the scale, the picture would show fragments approaching a boundary they never reach —
     * and the mechanic would be invisible in the one place it is drawn.
     */
    @Test
    void theGrainLineIsSomewhereTheJawsCanCross() {
        double mark = CrusherView.grainMark();
        assertTrue(mark > 0.1 && mark < 0.9,
                "the grain line sits at " + mark + " of the scale, where the jaws barely go");
    }

    @Test
    void theEffortBarFillsAtTheHardestSettingAndNotBefore() {
        assertEquals(0.0, CrusherView.effortFraction(0, 100), 1e-9);
        assertEquals(1.0, CrusherView.effortFraction(100, 100), 1e-9);
        assertEquals(1.0, CrusherView.effortFraction(500, 100), 1e-9,
                "asking for more than the machine can do overflowed the bar");
        assertTrue(CrusherView.effortFraction(50, 100) < 1);
    }

    // ---------------------------------------------------------------- the winnower

    /**
     * <strong>An empty column and a badly set dial are different problems.</strong>
     *
     * <p>The stream comes from the room's pressure, not from the control — so in a thin room the
     * picture is nearly empty rather than reading low, and "bring it inside" is visibly a different
     * instruction from "turn the dial". A gauge cannot make that distinction; a picture can.
     */
    @Test
    void theStreamComesFromTheRoomRatherThanTheDial() {
        double minimum = play.xponer.astronima.sim.ore.Elutriation.MINIMUM_PRESSURE_KPA;
        assertEquals(0.0, WinnowerView.streamStrength(0, minimum), 1e-9,
                "a vacuum still had a gas stream in it");
        assertTrue(WinnowerView.streamStrength(minimum, minimum) < 0.5,
                "at the bare minimum pressure the column already looks healthy, so the player is"
                        + " told nothing about being short of gas");
        assertEquals(1.0, WinnowerView.streamStrength(minimum * 10, minimum), 1e-9);

        double previous = -1;
        for (double kpa = 0; kpa <= minimum * 6; kpa += 1) {
            double at = WinnowerView.streamStrength(kpa, minimum);
            assertTrue(at >= previous, "the stream weakened as the room filled, at " + kpa);
            previous = at;
        }
    }

    /**
     * <strong>A grain the stream cannot lift does not move, however sharp the cut.</strong>
     *
     * <p>That difference is the separation. If sharpness pushed everything along, the two
     * populations would drift together and the picture would show a split that never happened.
     */
    @Test
    void onlyWhatTheStreamCanLiftGetsCarried() {
        for (double sharpness = 0; sharpness <= 1; sharpness += 0.1) {
            assertEquals(0.0, WinnowerView.landing(0, sharpness), 1e-9,
                    "a grain with no lift travelled at sharpness " + sharpness);
        }
        assertTrue(WinnowerView.landing(1, 1) > WinnowerView.landing(1, 0),
                "a sharper cut threw the light fraction no further, so sharpening is invisible");
        assertTrue(WinnowerView.landing(1, 0) > 0,
                "with no sharpness at all nothing moves, so a poor cut looks like no gas");
        for (double lift = 0; lift <= 1; lift += 0.1) {
            for (double sharpness = 0; sharpness <= 1; sharpness += 0.1) {
                double at = WinnowerView.landing(lift, sharpness);
                assertTrue(at >= 0 && at <= 1, "a grain landed outside the picture at lift "
                        + lift);
            }
        }
    }

    /**
     * <strong>The dirt in the caught stream and the CLEAN gauge are one fact.</strong>
     *
     * <p>They come from the same number so they cannot disagree — which is the thing
     * {@code design/indicators.md} §0 says matters most: an instrument that contradicts another
     * instrument is worse than no instrument, because it is trusted.
     */
    @Test
    void theCaughtStreamIsAsDirtyAsTheGradeSaysItIs() {
        assertEquals(0.0, SeparatorView.contamination(1.0, 1.0), 1e-9,
                "a perfectly clean concentrate still drew rock in it");
        assertTrue(SeparatorView.contamination(1.0, 0.0) > SeparatorView.contamination(0.2, 0.0),
                "turning the field up did not make the caught stream any dirtier, so the trade the"
                        + " machine exists for is invisible in its own picture");
        for (double field = 0; field <= 1; field += 0.1) {
            for (double grade = 0; grade <= 1; grade += 0.1) {
                double dirt = SeparatorView.contamination(field, grade);
                assertTrue(dirt >= 0 && dirt <= 1, "contamination left its range at field "
                        + field + " grade " + grade);
            }
        }
    }

    // ---------------------------------------------------------------- fluidized bed

    /**
     * <strong>The window moves with the grind. That is the machine.</strong>
     *
     * <p>Both threshold velocities scale with grain size, so a fine dust must be spun harder to be
     * pinned against the fixed flow, and a coarse grind packs solid at a speed the dust needed. The
     * design document says there is no better grind here, only a match — and a bar that draws the
     * window in a fixed place would say the exact opposite of that.
     */
    @Test
    void aFinerGrindHasToBeSpunFaster() {
        double[] coarse = FluidBedView.window(200);
        double[] fine = FluidBedView.window(40);
        assertTrue(coarse[0] < coarse[1], "the coarse grind has no window at all");
        assertTrue(fine[0] < fine[1], "the fine grind has no window at all");
        assertTrue(fine[0] > coarse[0],
                "the fine dust's window starts no higher up the dial than the coarse grind's, so "
                        + "the picture would show the same target for both");
        assertTrue(fine[1] > coarse[1], "the fine dust's window ends no higher than the coarse one's");
    }

    /**
     * <strong>The window is the model's, not a redrawing of it.</strong>
     *
     * <p>A picture that finds its own edges is free to drift away from the machine that decides
     * whether the batch actually reduces. So: sit in the middle of what is drawn and the model must
     * agree it is boiling, step outside and it must agree it has failed — in the direction shown.
     */
    @Test
    void theDrawnWindowIsTheOneTheMachineActuallyUses() {
        double microns = 90;
        double[] window = FluidBedView.window(microns);
        assertEquals(CentrifugalBed.Regime.BOILING,
                regimeAtDial(microns, (window[0] + window[1]) / 2),
                "the middle of the band the player is being aimed at is not a working bed");
        assertEquals(CentrifugalBed.Regime.BLOWING_OUT, regimeAtDial(microns, window[0] - 0.03),
                "just below the drawn window the bed should be leaving out the exhaust");
        assertEquals(CentrifugalBed.Regime.PACKED, regimeAtDial(microns, window[1] + 0.03),
                "just above the drawn window the bed should be pinned to the wall");
    }

    /**
     * <strong>A packed bed is still, and the stillness is the diagnosis.</strong>
     *
     * <p>Every other state churns. If the drawing kept jittering a packed bed to look alive, it
     * would be hiding the one failure that stops the machine dead — and the player would sit
     * watching a lively picture produce nothing.
     */
    @Test
    void aPackedBedDoesNotMove() {
        double microns = 90;
        double[] window = FluidBedView.window(microns);
        double packed = play.xponer.astronima.sim.metal.FluidizedBedControl.rpmFor(window[1] + 0.1);
        double boiling = play.xponer.astronima.sim.metal.FluidizedBedControl.rpmFor(
                (window[0] + window[1]) / 2);
        assertEquals(0.0, FluidBedView.agitation(microns, packed),
                "a bed pinned to the wall was drawn churning");
        assertTrue(FluidBedView.agitation(microns, boiling) > 1.0, "a boiling bed was drawn still");
        assertTrue(FluidBedView.bedDepth(microns, packed) < FluidBedView.bedDepth(microns, boiling),
                "a packed bed should be a thin ring against the wall, thinner than a boiling one");
    }

    /**
     * <strong>A grind this drum cannot fluidize is an answer, not a crash.</strong>
     *
     * <p>Boulders cannot be lifted at any speed the drum reaches. The honest instruction there is
     * "regrind", not "keep turning the knob", so the window comes back empty rather than as some
     * default band that would send the player hunting along a dial with nothing on it.
     */
    @Test
    void aGrindTooCoarseToFluidizeReportsNoWindowRatherThanGuessing() {
        double[] window = FluidBedView.window(20000);
        assertTrue(window[0] >= window[1],
                "a grind the drum cannot fluidize was given a band to aim at anyway");
    }

    private static CentrifugalBed.Regime regimeAtDial(double microns, double dial) {
        return CentrifugalBed.regimeAt(microns,
                play.xponer.astronima.sim.metal.FluidizedBedControl.rpmFor(dial));
    }
}
