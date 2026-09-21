package play.xponer.astronima.sim.gravity;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the game actually consults this phase's physics, asserted as source facts.
 *
 * <p><strong>What could not be staged, and why</strong> (rule 14). Every scenario this phase
 * would want to run needs a player who moves and then gets hurt, and the harness gives neither:
 * a gametest runs in its own test dimension rather than the asteroid, so the dimension check
 * these handlers are gated on is false throughout; and a harness player cannot take damage at
 * all (`hurtServer` needs a `ServerPlayer`, and `makeMockServerPlayerInLevel` is deprecated and
 * throws — see PLAN rule 14's table).
 *
 * <p><strong>Where the assertions went instead.</strong> The curve, the thresholds and the
 * distances are asserted in {@link MicrogravityTest}. That the world is wired to that curve is
 * asserted here, in the same shape as {@code PhysiologyWiringTest}: not that the numbers are
 * right, but that something in the game reads them and that vanilla's competing answer is
 * gone.
 */
class MicrogravityWiringTest {

    private static final Path MAIN = Path.of("src/main/java/play/xponer/astronima");

    private static String sourcesOutside(String excludedPackage) throws IOException {
        try (var files = Files.walk(MAIN)) {
            return files.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !p.toString().replace('\\', '/').contains(excludedPackage))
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

    /**
     * <em>"The damage curve is perfect and nothing ever calls it."</em>
     *
     * <p>The failure this project has shipped three times: a model written, unit-tested and
     * consumed by nobody. A player cannot tell that apart from a model that does not exist.
     */
    @Test
    void somethingInTheGameConsultsTheImpactCurve() throws IOException {
        String world = sourcesOutside("/sim/gravity/");

        assertTrue(world.contains("Microgravity.impactDamage"),
                "nothing outside sim/gravity turns a speed into damage, so no player will"
                        + " ever be hurt by moving however good the curve is");
        assertTrue(world.contains("Microgravity.GRAVITY_MULTIPLIER"),
                "nothing applies the gravity multiplier, so the asteroid still weighs what"
                        + " the Overworld does");
        assertTrue(world.contains("Microgravity.gauge"),
                "nothing draws the closure rate - the hazard would ship without the"
                        + " instrument rule 7 requires");
    }

    /**
     * <em>"Why did I take fall damage AND impact damage?"</em>
     *
     * <p>One hazard, one authority. Vanilla measures distance dropped and this phase measures
     * speed carried, and the two disagree most exactly where it matters — in a deep shaft,
     * where vanilla's curve has flattened and the physics has not. Leaving both in would
     * double-charge the player for the same event and make the readout a liar.
     */
    @Test
    void vanillaFallDamageIsTurnedOffWhereImpactDamageApplies() throws IOException {
        String impact = Files.readString(
                MAIN.resolve("gravity/KineticImpactEvents.java"));

        assertTrue(impact.contains("LivingFallEvent"),
                "nothing listens for vanilla's fall damage, so it is still being applied"
                        + " alongside this phase's own");
        assertTrue(impact.contains("setCanceled(true)"),
                "the fall handler does not cancel the vanilla damage, so a deep shaft charges"
                        + " the player twice by two different reckonings");
    }

    /**
     * The measurement has to be the speed carried <em>into</em> the collision.
     *
     * <p>By the time a collision is visible the velocity that caused it is already zero, so
     * anything reading the current tick finds a stationary player and concludes nothing
     * happened. This is the single subtlety in the wiring and it fails silently — everything
     * compiles, nothing ever hurts.
     */
    @Test
    void theImpactIsMeasuredFromTheSpeedRememberedNotTheSpeedNow() throws IOException {
        String impact = Files.readString(
                MAIN.resolve("gravity/KineticImpactEvents.java"));

        assertTrue(impact.contains("LAST_SPEED"),
                "the impact handler keeps no memory of last tick's speed, so it can only ever"
                        + " measure a player who has already been stopped - which is zero");
        // Prefix only, deliberately: design/microgravity.md §8 added a second argument
        // (whether the suit is sealed) to the same call, and this guard must not go stale
        // just because the call grew a parameter without changing which speed it reads.
        int remembered = impact.indexOf("Microgravity.impactDamage(carried");
        assertTrue(remembered > 0,
                "impact damage is not computed from the remembered speed; whatever it is"
                        + " computed from, it is not what hit the wall");
    }

    /**
     * <em>"The deep shaft is the one new danger of this phase" — except vanilla's own
     * movement code caps fall speed at about 0.88 blocks/tick, comfortably under
     * {@code FATAL_SPEED}, no matter how deep the shaft is (PLAN.md rule 71).</em>
     *
     * <p>Nothing in this package can exercise {@code LivingEntity.travelInAir} directly — it
     * is vanilla's own private method, only reachable through a live, ticking entity, which is
     * the same harness gap this class's own doc already names. So this is a source-level check
     * that rule 71's fix is actually wired: the mixin exists, is registered, targets the right
     * method and constant, and removes drag only in the one dimension it should.
     */
    @Test
    void vacuumHasNoTerminalVelocity() throws IOException {
        String mixinsJson = Files.readString(Path.of("src/main/resources/astronima.mixins.json"));
        assertTrue(mixinsJson.contains("VacuumFallMixin"),
                "the mixin exists but is not registered in astronima.mixins.json, so Mixin"
                        + " never loads it and vanilla's drag is still there");

        String mixin = Files.readString(
                Path.of("src/main/java/play/xponer/astronima/mixin/VacuumFallMixin.java"));
        assertTrue(mixin.contains("travelInAir"),
                "the mixin does not target travelInAir, so it is modifying the wrong method");
        assertTrue(mixin.contains("0.98F"),
                "the mixin does not name vanilla's vertical drag constant, so it cannot be"
                        + " the thing removing it");
        assertTrue(mixin.contains("ModDimensions.ASTEROID_LEVEL"),
                "the mixin is not gated on the asteroid dimension - it would remove air"
                        + " resistance everywhere, including the Overworld");
        assertTrue(mixin.contains("1.0F"),
                "the mixin does not replace the drag with a no-op multiplier, so it may be"
                        + " weakening rather than actually removing terminal velocity");
    }

    /**
     * §7's fix, wired the same way §6's is proven: the mixin exists, is registered, targets
     * the one method vanilla's own air-control speed lives behind, is gated on the asteroid
     * dimension, and actually cancels the return rather than merely reading it.
     */
    @Test
    void airControlIsCancelledInMicrogravity() throws IOException {
        String mixinsJson = Files.readString(Path.of("src/main/resources/astronima.mixins.json"));
        assertTrue(mixinsJson.contains("AirControlMixin"),
                "the mixin exists but is not registered in astronima.mixins.json, so Mixin"
                        + " never loads it and vanilla's air steering is still there");

        String mixin = Files.readString(
                Path.of("src/main/java/play/xponer/astronima/mixin/AirControlMixin.java"));
        assertTrue(mixin.contains("getFlyingSpeed"),
                "the mixin does not target getFlyingSpeed, so it is modifying the wrong method"
                        + " and vanilla's air-control speed is still added every tick");
        assertTrue(mixin.contains("ModDimensions.ASTEROID_LEVEL"),
                "the mixin is not gated on the asteroid dimension - it would remove air"
                        + " control everywhere, including the Overworld");
        assertTrue(mixin.contains("Microgravity.hasAirControl"),
                "the mixin does not consult the shared fact, so its condition could drift"
                        + " from the one place this decision is supposed to live");
        assertTrue(mixin.contains("cir.setReturnValue(0.0F)") || mixin.contains("setReturnValue(0.0F)"),
                "the mixin does not actually cancel the return value, so it is reading vanilla's"
                        + " air-control speed rather than replacing it");
    }
}
