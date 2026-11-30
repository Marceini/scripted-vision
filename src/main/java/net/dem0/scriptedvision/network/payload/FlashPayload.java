package net.dem0.scriptedvision.network.payload;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server → client instruction to fire a momentary flash effect.
 *
 * @param rgb           packed RGB colour (0xRRGGBB) of the flash
 * @param peakSpeed     time in seconds to ramp from transparent up to full opacity
 * @param fadeOutSpeed  time in seconds for the flash to fade back to transparent
 */
public record FlashPayload(int rgb, float peakSpeed, float fadeOutSpeed) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<FlashPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("scriptedvision", "flash"));

    public static final StreamCodec<FriendlyByteBuf, FlashPayload> STREAM_CODEC =
            StreamCodec.ofMember(FlashPayload::write, FlashPayload::new);

    public FlashPayload(FriendlyByteBuf buf) {
        this(buf.readInt(), buf.readFloat(), buf.readFloat());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeInt(rgb);
        buf.writeFloat(peakSpeed);
        buf.writeFloat(fadeOutSpeed);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
