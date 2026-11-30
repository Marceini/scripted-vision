package net.dem0.scriptedvision.network.payload;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server → client instruction to start a cinematic camera sequence.
 *
 * @param x           target camera X position
 * @param y           target camera Y position
 * @param z           target camera Z position
 * @param yaw         target yaw (degrees)
 * @param pitch       target pitch (degrees)
 * @param fov         target zoom level (0 = no zoom / player's normal FOV, 100 = strongest zoom)
 * @param zoomTime    seconds to interpolate from current FOV to target FOV
 * @param duration    total seconds to hold the camera in place (after zoom completes)
 * @param cinemaBars  whether to show letterbox bars (cinematic black bars top/bottom)
 */
public record CameraPayload(double x, double y, double z, float yaw, float pitch, float fov,
                            float zoomTime, float duration, boolean cinemaBars) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CameraPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("scriptedvision", "camera"));

    public static final StreamCodec<FriendlyByteBuf, CameraPayload> STREAM_CODEC =
            StreamCodec.ofMember(CameraPayload::write, CameraPayload::new);

    public CameraPayload(FriendlyByteBuf buf) {
        this(buf.readDouble(), buf.readDouble(), buf.readDouble(),
             buf.readFloat(), buf.readFloat(), buf.readFloat(),
             buf.readFloat(), buf.readFloat(), buf.readBoolean());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
        buf.writeFloat(fov);
        buf.writeFloat(zoomTime);
        buf.writeFloat(duration);
        buf.writeBoolean(cinemaBars);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
