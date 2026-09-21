package play.xponer.astronima.sim.progression;

import org.junit.jupiter.api.Test;
import play.xponer.astronima.sim.Gas;
import play.xponer.astronima.sim.HabitatStandard;
import play.xponer.astronima.sim.O2Status;
import play.xponer.astronima.sim.Scrubber;
import play.xponer.astronima.sim.physio.Consciousness;
import play.xponer.astronima.sim.physio.Hypothermia;
import play.xponer.astronima.sim.suit.SuitSubsystem;
import play.xponer.astronima.sim.suit.SuitWear;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan (rule 12): the two variants that matter are the move {@code SpawnHandler}'s own
 * comment describes as correct (repair the suit for free, seal the vestibule, mine on
 * tank air) versus the trap it names in the same comment (mine straight from the sealed
 * module). A model that cannot tell these apart is not proving anything. Mutation: the
 * only difference between the two tests below is {@code sealBehindMe()} — removing that
 * one call from the first test must reproduce the second test's own failure, which is
 * exactly what {@link #withoutSealingBehindYouTheModuleDilutesInstead()} checks by
 * construction rather than by a separate revert-and-rerun.
 *
 * <p>Numbers: the crew module is 196 blocks of sea-level Earth air ({@code SpawnHandler}
 * §MODULE_MIN..MODULE_MAX), the kit's tank holds {@link Expedition#TANK_O2_MOL} mol
 * (~11 real minutes sealed), and the pry bar's mining pace is approximated at 1.5
 * s/block (vanilla stone-hardness math for its 2.0 efficiency rating) — a documented
 * estimate, not a byte-exact port; it only needs to be the right order of magnitude for
 * this model to answer "does the tank outlast the tunnel."
 */
class ExpeditionTest {
    private static final int MODULE_VOLUME_BLOCKS = 196;
    private static final double SECONDS_PER_BLOCK = 1.5;

    @Test
    void theIntendedSpawnLoopSurvivesAndLeavesTheModuleUntouched() {
        Expedition trip = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                .repairSuit()
                .startWithFullTank()
                .sealBehindMe()
                .sealHelmet()
                .mine(100, SECONDS_PER_BLOCK);

        assertTrue(trip.failure().isEmpty(),
                () -> "the intended loop should not black the player out, but failed at "
                        + trip.failure().orElseThrow());
        assertTrue(trip.reserve() > Consciousness.HYPOXIC_BELOW,
                "mining 100 blocks on a full tank should not even reach hypoxia, reserve was "
                        + trip.reserve());
        assertEqualsWithin(21.28, trip.room().partialPressureKPa(play.xponer.astronima.sim.Gas.OXYGEN),
                0.05, "sealing behind you must leave the module's own air completely alone");
    }

    @Test
    void withoutSealingBehindYouTheModuleDilutesInstead() {
        Expedition trip = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                .repairSuit()
                .startWithFullTank()
                .sealHelmet()
                // No sealBehindMe(): the trap SpawnHandler's own comment names — "digging
                // your own way out is, quite literally, digging your own grave."
                .mine(100, SECONDS_PER_BLOCK);

        double dilutedPpO2 = trip.room().partialPressureKPa(play.xponer.astronima.sim.Gas.OXYGEN);
        assertTrue(dilutedPpO2 < 20.0,
                "mining without sealing behind you should measurably dilute the module, was "
                        + dilutedPpO2 + " kPa");
    }

    @Test
    void aFullTankAloneCannotReachTheOreLayerOnFootWithNoEnclosureAndNoSuit() {
        // The other trap: walking out with an unrepaired suit, tank in hand but not
        // mounted (canHoldPressure false), straight into vacuum. No repairSuit() call.
        Expedition trip = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                .startWithFullTank()
                .sealBehindMe()
                .sealHelmet()
                .mine(20, SECONDS_PER_BLOCK);

        assertTrue(trip.failure().isPresent(),
                "an unrepaired suit cannot hold pressure, so the tank is not in the loop at "
                        + "all and vacuum should black the player out well inside 20 blocks");
    }

    @Test
    void theTankRefillCostsTheModuleTwelveMolNotItsWholeReserve() {
        Expedition trip = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                .repairSuit();
        double before = trip.room().gases().get(play.xponer.astronima.sim.Gas.OXYGEN);
        trip.fillTank();
        double after = trip.room().gases().get(play.xponer.astronima.sim.Gas.OXYGEN);

        assertEqualsWithin(Expedition.TANK_O2_MOL, before - after, 1.0e-6,
                "a refill must remove exactly one tank's worth from the room, not a fraction of it");
        assertFalse(after < 0, "the module holds roughly 1700 mol; one refill should barely register");
    }

    /**
     * PLAN.md rule 118: a second {@code eva_suit} is a real craft now, not a permanently
     * unobtainable {@code WorldSource}. Checked against the real ingredient cost {@link
     * Expedition#craft} pulls straight from {@code CraftingTree} — the same data the recipe JSON
     * datagen emits from — so a future edit to the recipe's own materials changes this test's
     * required inventory too, rather than this test silently drifting from the real recipe.
     */
    @Test
    void aSecondEvaSuitIsARealCraftWithARealIngredientCost() {
        Expedition trip = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                .withItems("astronima:hull_plate", 6)
                .withItems("astronima:salvaged_circuit", 1)
                .withItems("astronima:iron_rod", 2)
                .craft("astronima:eva_suit", 1);

        assertEqualsWithin(1, trip.count("astronima:eva_suit"), 0,
                "crafting with exactly the real ingredient cost should yield exactly one suit");
        assertEqualsWithin(0, trip.count("astronima:hull_plate"), 0,
                "the real recipe should consume every plate it costs, not leave a surplus");
        assertEqualsWithin(0, trip.count("astronima:salvaged_circuit"), 0,
                "the real recipe should consume the circuit it costs");
        assertEqualsWithin(0, trip.count("astronima:iron_rod"), 0,
                "the real recipe should consume both rods it costs");
    }

    private static void assertEqualsWithin(double expected, double actual, double tolerance, String message) {
        assertTrue(Math.abs(expected - actual) <= tolerance,
                message + " (expected ~" + expected + ", was " + actual + ")");
    }

    /**
     * Plan (rule 12): "much further" than the spawn loop — chase the real question this
     * whole model was built to answer. {@code airlock_controller}'s own JEI page says to
     * "run port, pipe, pump and tank" off a chamber; the real ingredient graph
     * ({@code CraftingTree}) says that costs 22 hull_plate (the kit's own 24 covers it),
     * 13 iron_rod (the kit's 4 do not — 9 more, from smelted iron_ingot), and 2
     * salvaged_circuit (0 in the kit — crafted from more iron_ingot and chlorate_powder).
     * None of that is mineable rock; it is ore, specifically {@code hematite_ore} and
     * {@code chlorate_ore}.
     *
     * <p>The ore density itself is a real, readable fact, not a guess:
     * {@code worldgen/AsteroidChunkGenerator.selectBlock} rolls a flat per-block chance
     * for each ore (independent of veins or clustering — "cheap positional hash keeps
     * generation stateless," the class's own comment says), so expected barren blocks
     * per ore is exactly {@code 1 / chance}: {@link #HEMATITE_BLOCKS_PER_ORE} from its
     * {@code 0.012f} roll, {@link #CHLORATE_BLOCKS_PER_ORE} from its {@code 0.010f} roll.
     *
     * <p><strong>Two corrections found while building this class, both worth stating
     * plainly rather than quietly fixing.</strong> First: every scenario here originally
     * repaired only {@code HELMET_SEAL}+{@code TANK_MOUNT} (what {@code canHoldPressure}
     * needs) and never touched {@code REGULATOR} — but {@code SuitLifeSupport
     * .drawFromTank}'s own doc comment says plainly, "doubled when the regulator is
     * faulty." A tank that actually lasts 330 s, not 660 s, changes which of the "fits
     * in one tank" claims below are true.
     *
     * <p>Second, reported directly against the first correction's own optimism: the
     * regulator's fix, {@code calibrated_valve}, needs {@code mineral_salts}, which
     * needs {@code regolith} — and this class first assumed that was free and nearby.
     * It is free (no ore roll), but nowhere near the mining site: {@code SpawnHandler
     * .MODULE_MIN/MAX} put the crew module at {@code y ≈ 24-27}, while regolith only
     * exists at {@code y > surface - 3} and {@code AsteroidChunkGenerator
     * .SURFACE_BASE_Y = 96} — a dedicated vertical shaft of roughly {@link
     * #SURFACE_CLIMB_BLOCKS} blocks, straight up, away from the ore band entirely, not
     * a detour on the way to it. Folding that in turns the "cheap regulator-prep trip"
     * into two of its own real trips, for four total rather than three.
     */
    @org.junit.jupiter.api.Nested
    class BuildingTheRealAirlock {
        /** {@code AsteroidChunkGenerator.selectBlock}'s own {@code 0.012f} hematite roll. */
        private static final int HEMATITE_BLOCKS_PER_ORE = 84; // 1 / 0.012, rounded up
        /** {@code AsteroidChunkGenerator.selectBlock}'s own {@code 0.010f} chlorate roll. */
        private static final int CHLORATE_BLOCKS_PER_ORE = 100; // 1 / 0.010
        /** Regolith is the literal topsoil layer - every block in range is regolith. */
        private static final int REGOLITH_BLOCKS_PER_UNIT = 1;
        /**
         * {@code AsteroidChunkGenerator.SURFACE_BASE_Y (96) - 3} (top of the regolith
         * band) minus {@code SpawnHandler.MODULE_MAX.getY()} (27, the module's own
         * ceiling) - the real one-way vertical distance a player digs to reach
         * regolith at all, straight up and away from the ore band.
         */
        private static final int SURFACE_CLIMB_BLOCKS = (96 - 3) - 27;

        // 2 hematite -> 2 iron_ingot -> the calibrated_valve's own share; 5 more
        // hematite for the rest of the chain (3 rod-crafting, 2 salvaged_circuit) - 7
        // total, same accounting rule-6 already established, just with the valve's
        // own cost folded in honestly instead of assumed away.
        private static final int HEMATITE_FOR_REGULATOR = 2;
        private static final int HEMATITE_FOR_REST_OF_CHAIN = 5;
        private static final int CHLORATE_ORE_NEEDED = 2;
        private static final int REGOLITH_NEEDED = 4;

        private Expedition kitted() {
            return Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                    .withItems("astronima:hull_plate", 24)
                    .withItems("astronima:iron_rod", 4)
                    .repairSuit()
                    .startWithFullTank();
        }

        /**
         * Trip A of the regulator prep: the vertical shaft to the surface and the
         * regolith it's for — its own dedicated trip, not folded into the hematite
         * run, because it is a real ~66-block climb in the opposite direction from
         * the ore band, not a detour on the way to it (the correction found against
         * this class's own first, wrong assumption — see the class javadoc).
         */
        private Expedition climbToRegolith(Expedition trip) {
            return trip.sealBehindMe().sealHelmet()
                    .mine(SURFACE_CLIMB_BLOCKS, SECONDS_PER_BLOCK)
                    .mineForOre("astronima:regolith", REGOLITH_NEEDED, SECONDS_PER_BLOCK,
                            REGOLITH_BLOCKS_PER_UNIT)
                    .returnToRoom().openHelmet();
        }

        /**
         * Trip B of the regulator prep: just enough hematite for the
         * calibrated_valve's own 2 iron_ingot, still at the faulty (2x) drain rate —
         * then the actual repair, once both trips' materials are in hand.
         */
        private Expedition mineHematiteAndRepairRegulator(Expedition trip) {
            trip.fillTank().sealBehindMe().sealHelmet()
                    .mineForOre("astronima:hematite_ore", HEMATITE_FOR_REGULATOR, SECONDS_PER_BLOCK,
                            HEMATITE_BLOCKS_PER_ORE)
                    .returnToRoom().openHelmet();
            if (trip.failure().isPresent()) {
                return trip;
            }
            return trip.craftFrom("minecraft:iron_ingot", "astronima:hematite_ore", HEMATITE_FOR_REGULATOR)
                    .craft("astronima:mineral_salts", 1)
                    .craft("astronima:calibrated_valve", 1)
                    .repairRegulator()
                    .fillTank();
        }

        private Expedition craftTheRestOfTheChain(Expedition trip) {
            return trip.craftFrom("minecraft:iron_ingot", "astronima:hematite_ore",
                            HEMATITE_FOR_REST_OF_CHAIN)
                    .craft("astronima:chlorate_powder", CHLORATE_ORE_NEEDED)
                    .craft("astronima:iron_rod", 3)
                    .craft("astronima:salvaged_circuit", 2)
                    .craft("astronima:gas_pipe", 1)
                    .craft("astronima:gas_pump", 1)
                    .craft("astronima:gas_tank", 1)
                    .craft("astronima:gas_port", 2)
                    .craft("astronima:airlock_controller", 1);
        }

        private void assertWholeAirlockPresent(Expedition trip) {
            assertEqualsWithin(1, trip.count("astronima:airlock_controller"), 0, "the controller");
            assertEqualsWithin(1, trip.count("astronima:gas_pump"), 0, "the pump");
            assertEqualsWithin(1, trip.count("astronima:gas_tank"), 0, "the tank");
            assertEqualsWithin(2, trip.count("astronima:gas_port"), 0, "both ports");
            assertTrue(trip.count("astronima:gas_pipe") >= 2, "at least a short pipe run");
        }

        @Test
        void bothOreTypesInOneContinuousTripGenuinelyOverrunsOneTank() {
            // Even with a WORKING regulator this overruns one tank (930 s vs 660 s) -
            // with the real, unrepaired 2x default it is worse still. Real number,
            // not a chosen-to-fail one.
            Expedition trip = kitted().sealBehindMe().sealHelmet()
                    .mineForOre("astronima:hematite_ore",
                            HEMATITE_FOR_REGULATOR + HEMATITE_FOR_REST_OF_CHAIN, SECONDS_PER_BLOCK,
                            HEMATITE_BLOCKS_PER_ORE)
                    .mineForOre("astronima:chlorate_ore", CHLORATE_ORE_NEEDED, SECONDS_PER_BLOCK,
                            CHLORATE_BLOCKS_PER_ORE);

            assertTrue(trip.failure().isPresent(),
                    "at the real ore density, one tank should not stretch across both ore"
                            + " hunts back to back — if this passes, the density numbers above"
                            + " changed and this test's own math needs re-deriving");
        }

        @Test
        void hematiteAloneDoesNotFitOneTankWithoutARepairedRegulator() {
            // The corrected version of what this class used to call a "tight margin":
            // 5*84*1.5 = 630 s needed, but an unrepaired regulator halves the tank to
            // ~330 s. This is the real trap - not a hypothetical one.
            Expedition trip = kitted().sealBehindMe().sealHelmet()
                    .mineForOre("astronima:hematite_ore", HEMATITE_FOR_REST_OF_CHAIN, SECONDS_PER_BLOCK,
                            HEMATITE_BLOCKS_PER_ORE);

            assertTrue(trip.failure().isPresent(),
                    "without repairing the regulator first, 5 hematite's worth of mining"
                            + " should genuinely overrun the halved tank - if this passes, the"
                            + " 2x drain multiplier stopped applying somewhere");
        }

        @Test
        void climbingToRegolithAloneFitsOneTankAtTheFaultyDrainRate() {
            // 66 (climb) + 4 (regolith) = 70 blocks * 1.5 s = 105 s - the honest cost
            // of the corrected assumption, tested in isolation before folding it into
            // the bigger scenario below.
            Expedition trip = kitted();
            climbToRegolith(trip);

            assertTrue(trip.failure().isEmpty(),
                    () -> "the surface climb alone should fit one tank, but failed at "
                            + trip.failure().orElseThrow());
            assertEqualsWithin(4, trip.count("astronima:regolith"), 0,
                    "should have come back with exactly the regolith needed");
        }

        /**
         * The real strategy, once both corrections are folded in honestly: four real
         * trips through the same vestibule door — climb to regolith, mine hematite
         * for the regulator fix, mine the rest of the hematite at the now-undamaged
         * tank budget, mine the chlorate — with every refill and every craft a real
         * call, ending with the complete real airlock and a comfortable reserve.
         */
        @Test
        void theFullChainFitsInFourRealTripsOnceBothCorrectionsAreFoldedIn() {
            Expedition trip = kitted();

            climbToRegolith(trip);
            assertTrue(trip.failure().isEmpty(),
                    () -> "trip 1 (surface climb) should not fail, but failed at "
                            + trip.failure().orElseThrow());

            mineHematiteAndRepairRegulator(trip);
            assertTrue(trip.failure().isEmpty(),
                    () -> "trip 2 (regulator-fixing hematite) should not fail, but failed at "
                            + trip.failure().orElseThrow());

            trip.sealBehindMe().sealHelmet()
                    .mineForOre("astronima:hematite_ore", HEMATITE_FOR_REST_OF_CHAIN, SECONDS_PER_BLOCK,
                            HEMATITE_BLOCKS_PER_ORE)
                    .returnToRoom().openHelmet();
            assertTrue(trip.failure().isEmpty(),
                    () -> "trip 3 (rest of the hematite, regulator now fixed) should not fail,"
                            + " but failed at " + trip.failure().orElseThrow());

            trip.fillTank()
                    .sealBehindMe().sealHelmet()
                    .mineForOre("astronima:chlorate_ore", CHLORATE_ORE_NEEDED, SECONDS_PER_BLOCK,
                            CHLORATE_BLOCKS_PER_ORE)
                    .returnToRoom().openHelmet();
            assertTrue(trip.failure().isEmpty(),
                    () -> "trip 4 (chlorate) should not fail, but failed at "
                            + trip.failure().orElseThrow());

            craftTheRestOfTheChain(trip);
            assertWholeAirlockPresent(trip);
            assertTrue(trip.reserve() > Consciousness.HYPOXIC_BELOW,
                    "after four real trips, a regulator repair, and a full crafting"
                            + " session, reserve should still be comfortably above hypoxia,"
                            + " was " + trip.reserve());
        }
    }

    /**
     * Plan (rule 12): everything above tests the oxygen half of the loop; nothing yet
     * touches CO2, even though {@code Breathing.breathe} has been adding it to the room
     * on every indoor breath since the very first test in this file. {@code Scrubber}'s
     * own formula (first-order absorption, {@code RATE_MOL_PER_S_PER_KPA = 0.05}) settles
     * at equilibrium where absorption matches production — computed once, by hand, before
     * any test here was written: resting CO2 production is
     * {@code O2_CONSUMPTION_MOL_PER_S * METABOLISM_SCALE * RESPIRATORY_QUOTIENT ≈ 0.0155
     * mol/s}, so equilibrium ppCO2 solves {@code 0.05 * x = 0.0155}, i.e. {@code x ≈ 0.31
     * kPa} — comfortably under {@link HabitatStandard#MAX_PPCO2_KPA}'s 1.0 kPa.
     *
     * <p>Cartridge life is deliberately <em>not</em> hand-derived the same way: capacity
     * depletes by cumulative moles actually absorbed, and early on — before the room's
     * own CO2 has climbed to its ~25 mol equilibrium headspace — absorption runs below
     * the equilibrium rate, so a naive "capacity ÷ equilibrium rate" estimate
     * undercounts real life by roughly that headspace's own mol count. Rather than carry
     * a second hand-derived number that would need re-deriving if the equilibrium moved,
     * the swap test below simply runs long enough to observe the real depletion and
     * asserts the safety property that actually matters — CO2 never crosses the
     * threshold across a swap — not a specific duration.
     *
     * <p>Three scenarios: does the equilibrium genuinely stay under the safe threshold
     * over a real extended session (not just an instant), does a spent cartridge swap
     * cleanly from the kit's own spares without the room ever crossing the threshold in
     * between, and — the edge this model exists to find — what happens once every spare
     * is actually gone.
     */
    @org.junit.jupiter.api.Nested
    class TheCo2Scrubber {
        // 3000 s of continuous resting occupancy - comfortably past the time constant
        // (capacity/rate at equilibrium ≈ 2581 s) so the curve has actually settled,
        // not just started climbing.
        private static final double LONG_SESSION_SECONDS = 3000.0;

        @Test
        void thePreloadedScrubberSettlesWellUnderTheSafeThreshold() {
            Expedition base = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                    .preloadScrubber()
                    .waitSeconds(LONG_SESSION_SECONDS);

            assertTrue(base.co2KPa() < HabitatStandard.MAX_PPCO2_KPA,
                    "CO2 should settle at equilibrium, not climb toward the safety limit,"
                            + " was " + base.co2KPa() + " kPa after " + LONG_SESSION_SECONDS + " s");
            assertEqualsWithin(0.31, base.co2KPa(), 0.05,
                    "should have settled near the hand-computed equilibrium of ~0.31 kPa");
        }

        @Test
        void aSpentCartridgeSwapsFromTheKitsOwnSparesWithoutCo2EverCrossingSafe() {
            Expedition base = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                    .withItems(Expedition.LIOH_CARTRIDGE_ID, 2) // the kit's own two spares
                    .preloadScrubber();
            int startingSpares = base.count(Expedition.LIOH_CARTRIDGE_ID);
            int swaps = 0;

            // Run a full 3x LONG_SESSION_SECONDS (9000 s) in short laps, well past
            // wherever the first cartridge's real depletion point turns out to be,
            // checking CO2 at every stop rather than only at the end.
            for (int lap = 0; lap < 12; lap++) {
                base.waitSeconds(LONG_SESSION_SECONDS / 4);
                assertTrue(base.co2KPa() < HabitatStandard.MAX_PPCO2_KPA,
                        "CO2 crossed the safe threshold mid-session at lap " + lap + ": "
                                + base.co2KPa() + " kPa");
                if (Scrubber.needsSwap(base.scrubberCapacityMol())
                        && base.count(Expedition.LIOH_CARTRIDGE_ID) > 0) {
                    base.swapCartridge();
                    swaps++;
                }
            }

            assertTrue(swaps >= 1,
                    "9000 s should be long enough that at least one real swap was needed -"
                            + " if this never fires, the cartridge lasts longer than this"
                            + " whole test and the duration should grow to actually exercise it");
            assertEqualsWithin(startingSpares - swaps, base.count(Expedition.LIOH_CARTRIDGE_ID), 0,
                    "each swap should consume exactly one spare, no more");
        }

        @Test
        void withNoCartridgesLeftAtAllCo2GenuinelyClimbsPastSafe() {
            // The edge this model exists to find, not just the middle it's built to
            // reassure: run out the one preloaded cartridge with zero spares in
            // inventory and confirm CO2 is not secretly capped somewhere.
            Expedition base = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                    .preloadScrubber()
                    .waitSeconds(LONG_SESSION_SECONDS); // exhausts the one cartridge partway through
            double afterOneCartridge = base.co2KPa();
            assertTrue(afterOneCartridge < HabitatStandard.MAX_PPCO2_KPA,
                    "the single preloaded cartridge should still be covering this stretch");

            base.waitSeconds(LONG_SESSION_SECONDS * 3); // long past every cartridge's life
            assertTrue(base.co2KPa() > HabitatStandard.MAX_PPCO2_KPA,
                    "with the cartridge spent and none to swap in, CO2 should genuinely"
                            + " climb past the safe threshold rather than plateau on its own -"
                            + " was " + base.co2KPa() + " kPa");
        }
    }

    /**
     * Plan (rule 12): a third hazard nothing above touches at all. Every scenario in
     * this file runs with {@code THERMAL_LAYER} unrepaired — the kit gives no
     * {@code insulation_weave} — so {@code AtmosphereEvents.applyHypothermia} would be
     * running the bare-skin conductance the whole time a real player did any of this,
     * independent of whether they were breathing fine. Hand-computed once, before any
     * test here: at {@link Expedition#AMBIENT_ROCK_TEMP_K} (213 K) with a bare
     * conductance, net heat loss while working is about 320 W, so a 2 K drop to
     * {@code Hypothermia.MILD_K} takes roughly 1530 s (~25.5 min) — comfortably past
     * this design's own longest single detached stretch (the 630 s hematite-remainder
     * trip). Not trusted on the hand math alone, though — the regulator multiplier and
     * the regolith distance were both wrong the same way, so this gets the same real
     * test the other two got.
     *
     * <p>Three scenarios: the worst single real trip from {@code BuildingTheRealAirlock}
     * stays clear of even mild hypothermia; the core recovers once back in the sealed
     * room despite the thermal layer still being broken (293 K room air still nets
     * positive against 100 W resting metabolism); and — the edge, not just the middle —
     * a genuinely long continuous exposure does eventually cross into real hypothermia,
     * proving the model can find that failure mode too, not just clear every scenario by
     * construction.
     */
    @org.junit.jupiter.api.Nested
    class TheHypothermiaRisk {
        // The worst single detached stretch in BuildingTheRealAirlock's own four-trip
        // plan: 5 hematite * 84 blocks/ore = 420 blocks.
        private static final int WORST_TRIP_BLOCKS = 420;

        @Test
        void theWorstSingleTripStaysClearOfEvenMildHypothermia() {
            // repairRegulator() matters here for a reason that has nothing to do with
            // heat: without it, the 2x tank-drain penalty blacks the player out on
            // oxygen partway through these 420 blocks, and Expedition.tick() stops
            // touching anything - including hypothermia - the instant failure is set.
            // A passing assertion below without this call would be silently testing
            // an aborted trip, not the real one.
            Expedition trip = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                    .repairSuit().repairRegulator().startWithFullTank()
                    .sealBehindMe().sealHelmet()
                    .mine(WORST_TRIP_BLOCKS, SECONDS_PER_BLOCK);

            assertTrue(trip.failure().isEmpty(),
                    () -> "the oxygen side of this trip should not fail with the regulator"
                            + " fixed - if it does, the hypothermia assertions below would be"
                            + " silently meaningless, failed at " + trip.failure().orElseThrow());
            assertEquals(Hypothermia.Severity.NONE, trip.hypothermiaSeverity(),
                    "the longest single real trip should not even reach mild hypothermia,"
                            + " core was " + trip.coreTemperatureK() + " K (mild threshold "
                            + Hypothermia.MILD_K + " K)");
            assertTrue(trip.coreTemperatureK() < Hypothermia.NORMAL_CORE_K,
                    "some real heat loss should still show up - this should not read as"
                            + " exactly untouched");
        }

        @Test
        void theCoreRecoversIndoorsEvenWithTheThermalLayerStillBroken() {
            Expedition trip = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                    .repairSuit().repairRegulator().startWithFullTank()
                    .sealBehindMe().sealHelmet()
                    .mine(WORST_TRIP_BLOCKS, SECONDS_PER_BLOCK)
                    .returnToRoom().openHelmet();
            assertTrue(trip.failure().isEmpty(),
                    () -> "the oxygen side of this trip should not fail, or the recovery"
                            + " phase below would silently never run - failed at "
                            + trip.failure().orElseThrow());
            double afterTrip = trip.coreTemperatureK();

            trip.waitSeconds(3000); // back in the sealed 293 K room for a while
            assertTrue(trip.coreTemperatureK() > afterTrip,
                    "resting in the room's own air should warm the core back up even"
                            + " without a working thermal layer, was " + afterTrip
                            + " K, now " + trip.coreTemperatureK() + " K");
        }

        /**
         * The edge, found directly against {@code Hypothermia.step} rather than
         * through {@code Expedition} — a continuous vacuum exposure this long is not
         * reachable through this model's own tank mechanic (see the finding below),
         * so this confirms the underlying formula genuinely can cross into real
         * hypothermia, without needing an artificially oversized tank just to get
         * there.
         */
        @Test
        void theUnderlyingFormulaGenuinelyCrossesIntoRealHypothermiaGivenEnoughTime() {
            double core = Hypothermia.NORMAL_CORE_K;
            for (int second = 0; second < 4600; second++) {
                core = Hypothermia.step(core, Expedition.AMBIENT_ROCK_TEMP_K, false,
                        Expedition.RESTING_ACTIVITY, 1.0);
            }
            assertTrue(Hypothermia.classify(core) != Hypothermia.Severity.NONE,
                    "4600 s of continuous bare exposure to the rock should cross into real"
                            + " hypothermia - if this stays NONE, the formula itself changed,"
                            + " core was " + core + " K");
        }

        /**
         * The actual finding for this game's own numbers, not a hypothetical: within
         * the tank-based expedition model, oxygen is always the tighter constraint.
         * Mild hypothermia takes roughly 940-1530 s depending on exertion; even the
         * faulty (2x-drain) tank runs dry at ~330 s and the fixed one at ~660 s — both
         * comfortably shorter. A player using a tank at all is forced back (or blacks
         * out) on air before the cold ever becomes the reason. Confirmed by running an
         * expedition to its own oxygen failure and checking hypothermia never got
         * there first, rather than asserted from the arithmetic alone.
         */
        @Test
        void oxygenAlwaysRunsOutBeforeHypothermiaBecomesTheRealConstraint() {
            Expedition trip = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                    .repairSuit().startWithFullTank() // regulator deliberately NOT fixed:
                    .sealBehindMe().sealHelmet()      // the worse (faster-draining) case
                    .mine(1000, SECONDS_PER_BLOCK);   // far more than any tank affords

            assertTrue(trip.failure().isPresent(),
                    "this run is deliberately long enough that oxygen must fail first");
            assertEquals(Hypothermia.Severity.NONE, trip.hypothermiaSeverity(),
                    "oxygen should always fail before hypothermia becomes real, for this"
                            + " game's own numbers - core was " + trip.coreTemperatureK()
                            + " K when the blackout happened at "
                            + trip.failure().orElseThrow().elapsedSeconds() + " s");
        }
    }

    /**
     * Plan (rule 12): every scenario above implicitly assumes a repair is permanent —
     * {@code repairSuit()}/{@code repairRegulator()} just flip a boolean and never
     * clear it. The real suit does not work that way: {@code EvaSuitItem.repair}'s own
     * doc comment says "quality becomes the subsystem's starting life," and
     * {@code SuitLifeSupport.tickWear} spends that life on real seconds of sealed time
     * — {@code HELMET_SEAL}, {@code TANK_MOUNT} and {@code REGULATOR} all stress
     * together whenever the suit is actually holding pressure. If the four-trip plan's
     * own total sealed time burned through a full-quality repair's life, every
     * scenario in {@code BuildingTheRealAirlock} would be quietly wrong the same way
     * the missing 2x multiplier was.
     *
     * <p>One scenario: replay the same four trips (same block counts as {@code
     * BuildingTheRealAirlock}), and check the real {@code SuitWear.applyStress} against
     * the accumulated {@code sealedSeconds()} for all three subsystems that share the
     * "sealed" stress gate. Checked against the actual formula, not hand-derived — the
     * regulator multiplier and the regolith distance were both wrong exactly when this
     * class trusted arithmetic instead of running it.
     */
    @org.junit.jupiter.api.Nested
    class TheSuitWearBudget {
        @Test
        void aFullQualityRepairComfortablyOutlastsTheWholeFourTripPlan() {
            int hematiteBlocksPerOre = 84;
            int chlorateBlocksPerOre = 100;
            int surfaceClimbBlocks = (96 - 3) - 27;

            Expedition trip = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                    .repairSuit().startWithFullTank()
                    // Trip 1: climb + regolith, still faulty regulator.
                    .sealBehindMe().sealHelmet()
                    .mine(surfaceClimbBlocks + 4, SECONDS_PER_BLOCK)
                    .returnToRoom().openHelmet()
                    // Trip 2: hematite for the regulator fix, still faulty.
                    .fillTank().sealBehindMe().sealHelmet()
                    .mine(2 * hematiteBlocksPerOre, SECONDS_PER_BLOCK)
                    .returnToRoom().openHelmet()
                    .repairRegulator() // from here on, real (1x) drain
                    // Trip 3: the rest of the hematite.
                    .fillTank().sealBehindMe().sealHelmet()
                    .mine(5 * hematiteBlocksPerOre, SECONDS_PER_BLOCK)
                    .returnToRoom().openHelmet()
                    // Trip 4: chlorate.
                    .fillTank().sealBehindMe().sealHelmet()
                    .mine(2 * chlorateBlocksPerOre, SECONDS_PER_BLOCK)
                    .returnToRoom().openHelmet();

            assertTrue(trip.failure().isEmpty(),
                    () -> "the oxygen side of this replay should not fail, or the sealed-time"
                            + " total below would be short - failed at "
                            + trip.failure().orElseThrow());

            int sealedSeconds = (int) trip.sealedSeconds();
            for (SuitSubsystem subsystem : new SuitSubsystem[] {
                    SuitSubsystem.HELMET_SEAL, SuitSubsystem.TANK_MOUNT, SuitSubsystem.REGULATOR}) {
                SuitWear.Stressed result = SuitWear.applyStress(SuitWear.intact(), SuitWear.NO_STRESS,
                        subsystem, sealedSeconds);
                assertFalse(SuitWear.isWornOut(result.life(), subsystem),
                        subsystem + " should not wear out over " + sealedSeconds
                                + " s of real sealed time (its own lifetime is "
                                + SuitWear.lifetimeSeconds(subsystem) + " s), life left: "
                                + SuitWear.lifeOf(result.life(), subsystem));
            }
        }

        /**
         * Second audit (per session request): the check above replays the real four-trip
         * plan exactly <strong>once</strong> and confirms a full-quality repair comfortably
         * survives it — a real result, but a single data point against a game with no
         * natural end to a save. {@code design/progression-economy.md} §9 says as much
         * itself: "worth having run rather than assumed," about that one replay. This asks
         * the question a real long session actually needs answered: replaying the *same*
         * real cycle again and again — not a hypothetical harder one — how many times does
         * one full-quality repair actually last before the most-stressed subsystem
         * genuinely wears out, in real sealed seconds, against the real
         * {@code SuitWear.applyStress} formula rather than a linear guess (wear is not
         * necessarily linear in this model, so "budget ÷ cost" is exactly the kind of
         * arithmetic rule 12 says not to trust unrun)?
         */
        @Test
        void findsHowManyRealCyclesOneFullQualityRepairActuallyLasts() {
            int hematiteBlocksPerOre = 84;
            int chlorateBlocksPerOre = 100;
            int surfaceClimbBlocks = (96 - 3) - 27;

            Expedition trip = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                    .repairSuit().repairRegulator().startWithFullTank();

            int cyclesCompleted = 0;
            SuitSubsystem wornFirst = null;
            int sealedSecondsAtWornFirst = -1;
            // A real cap, not an infinite loop: comfortably past where every subsystem's
            // own lifetime (10800-15000 s) must have worn out at ~1287 s/cycle, so a
            // formula change that stops wearing the suit out at all still terminates this
            // test with a clear failure rather than hanging it.
            for (int cycle = 0; cycle < 50 && wornFirst == null; cycle++) {
                // Four separate sub-trips through the same vestibule door, refilling the
                // tank between each - exactly BuildingTheRealAirlock's own real shape.
                // Merging them into one continuous mining stretch with a single fill is
                // precisely the trap bothOreTypesInOneContinuousTripGenuinelyOverrunsOneTank
                // exists to catch, and an earlier draft of this test walked straight into
                // it (confirmed the trap is real by accident, not by design).
                trip.fillTank().sealBehindMe().sealHelmet()
                        .mine(surfaceClimbBlocks + 4, SECONDS_PER_BLOCK)
                        .returnToRoom().openHelmet();
                trip.fillTank().sealBehindMe().sealHelmet()
                        .mine(2 * hematiteBlocksPerOre, SECONDS_PER_BLOCK)
                        .returnToRoom().openHelmet();
                trip.fillTank().sealBehindMe().sealHelmet()
                        .mine(5 * hematiteBlocksPerOre, SECONDS_PER_BLOCK)
                        .returnToRoom().openHelmet();
                trip.fillTank().sealBehindMe().sealHelmet()
                        .mine(2 * chlorateBlocksPerOre, SECONDS_PER_BLOCK)
                        .returnToRoom().openHelmet();
                if (trip.failure().isPresent()) {
                    throw new IllegalStateException("cycle " + cycle + " ran out of air with the"
                            + " regulator already repaired the whole time - the tank/room budget"
                            + " assumed by this test no longer matches Expedition's real formulas,"
                            + " failed at " + trip.failure().orElseThrow());
                }
                cyclesCompleted++;

                int sealedSeconds = (int) trip.sealedSeconds();
                for (SuitSubsystem subsystem : new SuitSubsystem[] {
                        SuitSubsystem.HELMET_SEAL, SuitSubsystem.TANK_MOUNT,
                        SuitSubsystem.REGULATOR}) {
                    SuitWear.Stressed result = SuitWear.applyStress(SuitWear.intact(),
                            SuitWear.NO_STRESS, subsystem, sealedSeconds);
                    if (SuitWear.isWornOut(result.life(), subsystem)) {
                        wornFirst = subsystem;
                        sealedSecondsAtWornFirst = sealedSeconds;
                        break;
                    }
                }
            }

            assertTrue(wornFirst != null,
                    "50 real cycles never wore out any subsystem at all - either the wear"
                            + " formula or this test's own numbers have drifted apart from"
                            + " each other");
            // Documented, not merely asserted positive: the actual number a future session
            // can compare against, the same way asteroid-body-resources.md §0 wrote its own
            // real numbers down before deciding whether they were a problem.
            assertEquals(SuitSubsystem.REGULATOR, wornFirst,
                    "expected the regulator to be the first subsystem to wear out (it has the"
                            + " shortest lifetime of the three), but it was " + wornFirst
                            + " after " + cyclesCompleted + " cycles (" + sealedSecondsAtWornFirst
                            + " s sealed) - the relative ordering of the three lifetimes changed,"
                            + " which changes which repair a player needs to plan around");
            assertTrue(cyclesCompleted >= 5 && cyclesCompleted <= 15,
                    "one full-quality repair lasted " + cyclesCompleted + " real four-trip"
                            + " cycles before wearing out - if this is genuinely outside the"
                            + " 5-15 range this test was written against, that is real new"
                            + " information about how often a long-running player needs to"
                            + " revisit the regulator, worth a deliberate look rather than a"
                            + " silently widened range");
        }
    }

    /**
     * Plan (rule 12): the question this whole file was actually built to answer, closing
     * the loop on the original report — <em>"свечка даёт кислорода как в реальной жизни,
     * но его не достаточно чтобы копать."</em> True, and already answered: the tank
     * handles mining, not the candle. What was never actually tested is the candle's own
     * real job — keeping the <em>room</em> breathable — because every scenario above
     * used {@code sealBehindMe()} specifically so mining wouldn't touch the room at all.
     *
     * <p>Two scenarios, planned before either was written: do the kit's four candles,
     * lit together, keep the room safe on their own over a long idle stretch (no mining,
     * the simplest possible claim); and does the room stay safe through the real,
     * busy version — candles lit, then the entire four-trip ore run from {@code
     * BuildingTheRealAirlock} played on top, scrubber and tank refills included — since
     * a room that is fine sitting still and a room that is fine while its owner is
     * actually living in it are two different claims, and only the second one is the
     * real early game.
     */
    @org.junit.jupiter.api.Nested
    class TheCandlesRealJob {
        @Test
        void fourLitCandlesKeepTheRoomSafeOverAFullIdleSession() {
            // The kit's real scrubber loadout, not a stripped-down one: one cartridge
            // preloaded plus the two spares SpawnHandler actually gives. Omitting the
            // spares here first (an early draft of this test did) just reproduces
            // TheCo2Scrubber's own already-proven finding that one cartridge alone
            // cannot cover a session this long - swapping in the real spares is the
            // point of this test, not something to leave out for simplicity.
            Expedition base = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                    .withItems(Expedition.OXYGEN_CANDLE_ID, 4)
                    .withItems(Expedition.LIOH_CARTRIDGE_ID, 2)
                    .preloadScrubber()
                    .lightCandle().lightCandle().lightCandle().lightCandle();

            double peakPpO2 = 0;
            for (int lap = 0; lap < 20; lap++) {
                base.waitSeconds(500); // 20 * 500 s = 10,000 s (~2.8 h) of real occupancy
                if (Scrubber.needsSwap(base.scrubberCapacityMol())
                        && base.count(Expedition.LIOH_CARTRIDGE_ID) > 0) {
                    base.swapCartridge();
                }
                double ppO2 = base.room().partialPressureKPa(Gas.OXYGEN);
                peakPpO2 = Math.max(peakPpO2, ppO2);
                O2Status status = O2Status.classify(ppO2);
                assertTrue(status == O2Status.NORMAL,
                        "the room should read NORMAL the whole session, was " + status
                                + " (" + ppO2 + " kPa) at lap " + lap);
                assertTrue(base.co2KPa() < HabitatStandard.MAX_PPCO2_KPA,
                        "CO2 should stay safe throughout with the kit's real spares in play,"
                                + " was " + base.co2KPa() + " kPa at lap " + lap);
            }
            assertTrue(peakPpO2 < 30.0,
                    "four candles firing together should not push the room anywhere near"
                            + " oxygen toxicity, peak was " + peakPpO2 + " kPa");
        }

        /**
         * The real, busy version: light the candles, then live the actual four-trip ore
         * run on top of it — the same block counts {@code BuildingTheRealAirlock} proved
         * survivable for the player, now checked from the room's own side at the same
         * time, with the scrubber and candles running throughout exactly as
         * {@code OxygenCandleBlockEntity}/{@code ScrubberBlockEntity} would in the real
         * game (world-ticked, not gated on where the player happens to be standing).
         */
        @Test
        void theRoomStaysSafeThroughTheRealFourTripOreRunWithCandlesLit() {
            int hematiteBlocksPerOre = 84;
            int chlorateBlocksPerOre = 100;
            int surfaceClimbBlocks = (96 - 3) - 27;

            Expedition trip = Expedition.fromPressurizedRoom(MODULE_VOLUME_BLOCKS)
                    .withItems(Expedition.OXYGEN_CANDLE_ID, 4)
                    .withItems("astronima:hull_plate", 24)
                    .withItems("astronima:iron_rod", 4)
                    .preloadScrubber()
                    .lightCandle().lightCandle()
                    .repairSuit().startWithFullTank()
                    // Trip 1: climb + regolith.
                    .sealBehindMe().sealHelmet()
                    .mine(surfaceClimbBlocks + 4, SECONDS_PER_BLOCK)
                    .returnToRoom().openHelmet()
                    // Trip 2: hematite for the regulator fix.
                    .fillTank().sealBehindMe().sealHelmet()
                    .mine(2 * hematiteBlocksPerOre, SECONDS_PER_BLOCK)
                    .returnToRoom().openHelmet()
                    .repairRegulator()
                    // Trip 3: the rest of the hematite.
                    .fillTank().sealBehindMe().sealHelmet()
                    .mine(5 * hematiteBlocksPerOre, SECONDS_PER_BLOCK)
                    .returnToRoom().openHelmet()
                    // Trip 4: chlorate.
                    .fillTank().sealBehindMe().sealHelmet()
                    .mine(2 * chlorateBlocksPerOre, SECONDS_PER_BLOCK)
                    .returnToRoom().openHelmet();

            assertTrue(trip.failure().isEmpty(),
                    () -> "the real four-trip run should not fail on oxygen, but failed at "
                            + trip.failure().orElseThrow());
            double finalPpO2 = trip.room().partialPressureKPa(Gas.OXYGEN);
            assertTrue(O2Status.classify(finalPpO2) == O2Status.NORMAL,
                    "the room should still read NORMAL after the whole real run, was "
                            + finalPpO2 + " kPa");
            assertTrue(trip.co2KPa() < HabitatStandard.MAX_PPCO2_KPA,
                    "CO2 should still be safe after the whole real run, was "
                            + trip.co2KPa() + " kPa");
        }
    }
}
