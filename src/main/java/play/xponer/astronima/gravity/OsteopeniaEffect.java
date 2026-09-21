package play.xponer.astronima.gravity;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import play.xponer.astronima.Astronima;
import play.xponer.astronima.physio.Chronics;

/**
 * Real, accumulated osteopenia lowers how much harm a body can absorb before it gives out
 * (design/gravity-debt.md §2) — applied as a real vanilla {@code Attributes.MAX_HEALTH} modifier,
 * re-derived and reapplied every tick, the identical pattern {@link AsteroidGravity#onTick} already
 * proves for {@code Attributes.GRAVITY} (a fixed {@link Identifier}, {@code ADD_MULTIPLIED_BASE}, an
 * epsilon-guarded resync) rather than a second attribute-modifier shape invented for this one case.
 *
 * <p>Only players carry a {@link play.xponer.astronima.sim.physio.Chronic} body at all — nothing in
 * this mod ever calls {@link Chronics#tick} for a mob — so unlike gravity, this does not apply to
 * every {@code LivingEntity}.
 */
@EventBusSubscriber(modid = Astronima.MODID)
public final class OsteopeniaEffect {

    private static final Identifier MODIFIER_ID =
            Identifier.fromNamespaceAndPath(Astronima.MODID, "osteopenia");

    /** As {@link AsteroidGravity}'s own epsilon — skip a resync the change is too small to matter. */
    private static final double VALUE_EPSILON = 1.0e-3;

    @SubscribeEvent
    private static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Player player) {
            apply(player);
        }
    }

    /**
     * The real per-tick decision, pulled out of {@link #onTick} so a gametest can call the exact
     * same door real ticking does — a {@code GameTestHelper} mock player is a bare, unspawned
     * {@code Player} that never receives a real {@code EntityTickEvent} (verified against the real
     * decompiled source, rule 2), so this is the only door proving the real attribute actually
     * moves, the same "test-access door" shape {@code HydroponicCropBlock.simulateTick} already
     * uses.
     */
    public static void apply(Player player) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) {
            return;
        }
        double amount = Chronics.maxHealthFactor(player) - 1.0;
        AttributeModifier applied = maxHealth.getModifier(MODIFIER_ID);
        if (applied != null && Math.abs(applied.amount() - amount) < VALUE_EPSILON) {
            return; // already close enough - no resync needed
        }
        if (applied != null) {
            maxHealth.removeModifier(MODIFIER_ID);
        }
        if (amount != 0.0) {
            maxHealth.addPermanentModifier(new AttributeModifier(
                    MODIFIER_ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    /** Exposed for the wiring guard: which attribute this phase actually touches. */
    public static Holder<Attribute> attribute() {
        return Attributes.MAX_HEALTH;
    }

    private OsteopeniaEffect() {}
}
