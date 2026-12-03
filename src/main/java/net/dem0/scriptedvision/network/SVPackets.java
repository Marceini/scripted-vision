package net.dem0.scriptedvision.network;

import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import net.dem0.scriptedvision.network.payload.*;

public final class SVPackets {
    private SVPackets() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        if (!FMLEnvironment.dist.isDedicatedServer()) return;
        PayloadRegistrar registrar = new PayloadRegistrar("1");
        registrar.playToClient(FadePayload.TYPE, FadePayload.STREAM_CODEC, SVPackets::noop);
        registrar.playToClient(PromptPayload.TYPE, PromptPayload.STREAM_CODEC, SVPackets::noop);
        registrar.playToClient(FlashPayload.TYPE, FlashPayload.STREAM_CODEC, SVPackets::noop);
        registrar.playToClient(CameraPayload.TYPE, CameraPayload.STREAM_CODEC, SVPackets::noop);
        registrar.playToClient(TrackPayload.TYPE, TrackPayload.STREAM_CODEC, SVPackets::noop);
        registrar.playToClient(ShakePayload.TYPE, ShakePayload.STREAM_CODEC, SVPackets::noop);
    }

    public static void registerClientHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = new PayloadRegistrar("1");
        registrar.playToClient(FadePayload.TYPE, FadePayload.STREAM_CODEC, ClientPayloadHandler::handleFade);
        registrar.playToClient(PromptPayload.TYPE, PromptPayload.STREAM_CODEC, ClientPayloadHandler::handlePrompt);
        registrar.playToClient(FlashPayload.TYPE, FlashPayload.STREAM_CODEC, ClientPayloadHandler::handleFlash);
        registrar.playToClient(CameraPayload.TYPE, CameraPayload.STREAM_CODEC, ClientPayloadHandler::handleCamera);
        registrar.playToClient(TrackPayload.TYPE, TrackPayload.STREAM_CODEC, ClientPayloadHandler::handleTrack);
        registrar.playToClient(ShakePayload.TYPE, ShakePayload.STREAM_CODEC, ClientPayloadHandler::handleShake);
    }

    private static <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> void noop(T p, IPayloadContext c) {}
}
