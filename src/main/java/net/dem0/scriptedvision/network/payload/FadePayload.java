package net.dem0.scriptedvision.network.payload;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server → client instruction to run a full-screen colour fade.
 *
 * @param rgb       packed RGB colour (0xRRGGBB) the screen fades toward
 * @param inSpeed   seconds to fade from transparent to opaque
 * @param duration  seconds to hold at full opacity
 * @param outSpeed  seconds to fade from opaque to transparent
 */
public record FadePayload(int rgb, float inSpeed, float duration, float outSpeed) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<FadePayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("scriptedvision", "fade"));

    public static final StreamCodec<FriendlyByteBuf, FadePayload> STREAM_CODEC =
            StreamCodec.ofMember(FadePayload::write, FadePayload::new);

    public FadePayload(FriendlyByteBuf buf) {
        this(buf.readInt(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeInt(rgb);
        buf.writeFloat(inSpeed);
        buf.writeFloat(duration);
        buf.writeFloat(outSpeed);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
