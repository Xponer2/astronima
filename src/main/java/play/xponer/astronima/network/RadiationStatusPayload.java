package play.xponer.astronima.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → client snapshot of the real gamma dose rate and accumulated body dose at the geiger
 * counter, sent on the atmosphere cadence while one is held — the same "compute server-side,
 * publish, read on the client" shape {@code CoherenceStatusPayload} already uses (rule 26).
 * Severity is derived client-side from {@code bodyDoseSv} via the shared, Minecraft-free
 * {@code sim.rad.RadiationDose.Severity.classify}, not transmitted separately.
 */
public record RadiationStatusPayload(float rateSvPerH, float bodyDoseSv) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RadiationStatusPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("astronima", "radiation_status"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RadiationStatusPayload> STREAM_CODEC =
            StreamCodec.of(RadiationStatusPayload::write, RadiationStatusPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, RadiationStatusPayload payload) {
        buf.writeFloat(payload.rateSvPerH);
        buf.writeFloat(payload.bodyDoseSv);
    }

    private static RadiationStatusPayload read(RegistryFriendlyByteBuf buf) {
        return new RadiationStatusPayload(buf.readFloat(), buf.readFloat());
    }

    @Override
    public CustomPacketPayload.Type<RadiationStatusPayload> type() {
        return TYPE;
    }
}
