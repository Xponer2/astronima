package play.xponer.astronima.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → client snapshot of the real, already-scheduled solar activity — the current flare
 * intensity (0 outside any window) and real ticks until the next flare's own start
 * ({@code sim.sky.FlareSchedule.nextFlareStart}) — sent on the atmosphere cadence while a solar
 * storm forecaster is held, the same "compute server-side, publish, read on the client" shape
 * {@code RadiationStatusPayload} already uses (rule 26). Real advance notice is the whole point
 * (design/hostile-rock-2.md §1): the sky's own visible ramp already warns during a flare, so this
 * is only useful for the time before that ramp starts.
 */
public record SolarStormStatusPayload(float currentIntensity, long ticksUntilNextFlare)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<SolarStormStatusPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("astronima", "solar_storm_status"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SolarStormStatusPayload> STREAM_CODEC =
            StreamCodec.of(SolarStormStatusPayload::write, SolarStormStatusPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, SolarStormStatusPayload payload) {
        buf.writeFloat(payload.currentIntensity);
        buf.writeLong(payload.ticksUntilNextFlare);
    }

    private static SolarStormStatusPayload read(RegistryFriendlyByteBuf buf) {
        return new SolarStormStatusPayload(buf.readFloat(), buf.readLong());
    }

    @Override
    public CustomPacketPayload.Type<SolarStormStatusPayload> type() {
        return TYPE;
    }
}
