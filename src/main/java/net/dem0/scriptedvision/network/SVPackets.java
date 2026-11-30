package net.dem0.scriptedvision.network;

import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import net.dem0.scriptedvision.network.payload.CameraPayload;
import net.dem0.scriptedvision.network.payload.FadePayload;
import net.dem0.scriptedvision.network.payload.FlashPayload;
import net.dem0.scriptedvision.network.payload.PromptPayload;
import net.dem0.scriptedvision.network.payload.TrackPayload;

public final class SVPackets {
    private SVPackets() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        if (!FMLEnvironment.dist.isDedicatedServer()) {
            return;
        }
        PayloadRegistrar registrar = new PayloadRegistrar("1");
        registrar.playToClient(FadePayload.TYPE, FadePayload.STREAM_CODEC, SVPackets::noopFade);
        registrar.playToClient(PromptPayload.TYPE, PromptPayload.STREAM_CODEC, SVPackets::noopPrompt);
        registrar.playToClient(FlashPayload.TYPE, FlashPayload.STREAM_CODEC, SVPackets::noopFlash);
        registrar.playToClient(CameraPayload.TYPE, CameraPayload.STREAM_CODEC, SVPackets::noopCamera);
        registrar.playToClient(TrackPayload.TYPE, TrackPayload.STREAM_CODEC, SVPackets::noopTrack);
    }

    public static void registerClientHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = new PayloadRegistrar("1");
        registrar.playToClient(FadePayload.TYPE, FadePayload.STREAM_CODEC, ClientPayloadHandler::handleFade);
        registrar.playToClient(PromptPayload.TYPE, PromptPayload.STREAM_CODEC, ClientPayloadHandler::handlePrompt);
        registrar.playToClient(FlashPayload.TYPE, FlashPayload.STREAM_CODEC, ClientPayloadHandler::handleFlash);
        registrar.playToClient(CameraPayload.TYPE, CameraPayload.STREAM_CODEC, ClientPayloadHandler::handleCamera);
        registrar.playToClient(TrackPayload.TYPE, TrackPayload.STREAM_CODEC, ClientPayloadHandler::handleTrack);
    }

    private static void noopFade(FadePayload p, IPayloadContext c) {}
    private static void noopPrompt(PromptPayload p, IPayloadContext c) {}
    private static void noopFlash(FlashPayload p, IPayloadContext c) {}
    private static void noopCamera(CameraPayload p, IPayloadContext c) {}
    private static void noopTrack(TrackPayload p, IPayloadContext c) {}
}
