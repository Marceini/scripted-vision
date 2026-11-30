package net.dem0.scriptedvision.network;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.dem0.scriptedvision.client.ClientEffectManager;
import net.dem0.scriptedvision.network.payload.CameraPayload;
import net.dem0.scriptedvision.network.payload.FadePayload;
import net.dem0.scriptedvision.network.payload.FlashPayload;
import net.dem0.scriptedvision.network.payload.PromptPayload;
import net.dem0.scriptedvision.network.payload.TrackPayload;

@OnlyIn(Dist.CLIENT)
public final class ClientPayloadHandler {
    private ClientPayloadHandler() {}

    public static void handleFade(FadePayload payload, IPayloadContext context) {
        ClientEffectManager.get().startFade(payload.rgb(), payload.inSpeed(), payload.duration(), payload.outSpeed());
    }

    public static void handlePrompt(PromptPayload payload, IPayloadContext context) {
        ClientEffectManager.get().startPrompt(payload.text(), payload.speedIn(), payload.duration(), payload.speedOut());
    }

    public static void handleFlash(FlashPayload payload, IPayloadContext context) {
        ClientEffectManager.get().startFlash(payload.rgb(), payload.peakSpeed(), payload.fadeOutSpeed());
    }

    public static void handleCamera(CameraPayload payload, IPayloadContext context) {
        ClientEffectManager.get().startCamera(payload.x(), payload.y(), payload.z(),
                payload.yaw(), payload.pitch(), payload.fov(),
                payload.zoomTime(), payload.duration(), payload.cinemaBars());
    }

    public static void handleTrack(TrackPayload payload, IPayloadContext context) {
        ClientEffectManager.get().startTrack(payload.x(), payload.y(), payload.z(), payload.targetUuid(),
                payload.zoom(), payload.zoomTime(), payload.duration(), payload.cinemaBars(), payload.followMode());
    }
}
