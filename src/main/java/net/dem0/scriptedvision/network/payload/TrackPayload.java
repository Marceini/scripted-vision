package net.dem0.scriptedvision.network.payload;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Server → client instruction to start an entity-tracking camera effect.
 *
 * @param x            fixed camera X position
 * @param y            fixed camera Y position
 * @param z            fixed camera Z position
 * @param targetUuid   UUID of the entity to track
 * @param zoom         magnification level (0 = normal, 100 = max zoom)
 * @param zoomTime     seconds for the ease-out zoom interpolation
 * @param duration     seconds to watch the entity before zooming out
 * @param cinemaBars   whether to show letterbox bars
 * @param followMode   {@code false} = direct look at entity; {@code true} = delayed look at entity trail
 */
public record TrackPayload(double x, double y, double z, UUID targetUuid, float zoom, float zoomTime, float duration,
                            boolean cinemaBars, boolean followMode) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<TrackPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("scriptedvision", "track"));

    public static final StreamCodec<FriendlyByteBuf, TrackPayload> STREAM_CODEC =
            StreamCodec.ofMember(TrackPayload::write, TrackPayload::new);

    public TrackPayload(FriendlyByteBuf buf) {
        this(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readUUID(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readBoolean(), buf.readBoolean());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeUUID(targetUuid);
        buf.writeFloat(zoom);
        buf.writeFloat(zoomTime);
        buf.writeFloat(duration);
        buf.writeBoolean(cinemaBars);
        buf.writeBoolean(followMode);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
