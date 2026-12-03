package net.dem0.scriptedvision.network.payload;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server → client instruction to start a camera shake / earthquake effect.
 *
 * @param amplitude      degrees of yaw/pitch oscillation at the start (decays to zero)
 * @param rollAmplitude  degrees of roll oscillation at the start (decays to zero)
 * @param duration       total duration in seconds
 * @param frequency      oscillation frequency in Hz
 */
public record ShakePayload(float amplitude, float rollAmplitude, float duration, float frequency)
        implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ShakePayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("scriptedvision", "shake"));

    public static final StreamCodec<FriendlyByteBuf, ShakePayload> STREAM_CODEC =
            StreamCodec.ofMember(ShakePayload::write, ShakePayload::new);

    public ShakePayload(FriendlyByteBuf buf) {
        this(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeFloat(amplitude);
        buf.writeFloat(rollAmplitude);
        buf.writeFloat(duration);
        buf.writeFloat(frequency);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
