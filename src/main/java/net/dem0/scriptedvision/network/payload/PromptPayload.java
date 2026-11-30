package net.dem0.scriptedvision.network.payload;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server → client instruction to display an atmospheric title prompt.
 *
 * @param text     the prompt text (plain string; rendered with the default font)
 * @param speedIn  fade-in duration in seconds
 * @param duration full-opacity hold duration in seconds
 * @param speedOut fade-out duration in seconds
 */
public record PromptPayload(String text, float speedIn, float duration, float speedOut) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PromptPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("scriptedvision", "prompt"));

    public static final StreamCodec<FriendlyByteBuf, PromptPayload> STREAM_CODEC =
            StreamCodec.ofMember(PromptPayload::write, PromptPayload::new);

    public PromptPayload(FriendlyByteBuf buf) {
        this(buf.readUtf(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(text);
        buf.writeFloat(speedIn);
        buf.writeFloat(duration);
        buf.writeFloat(speedOut);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
