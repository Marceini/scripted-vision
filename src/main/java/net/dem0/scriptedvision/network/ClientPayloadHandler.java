package net.dem0.scriptedvision.network;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.dem0.scriptedvision.client.ClientEffectManager;
import net.dem0.scriptedvision.network.payload.*;

@OnlyIn(Dist.CLIENT)
public final class ClientPayloadHandler {
    private ClientPayloadHandler() {}

    public static void handleFade(FadePayload p, IPayloadContext c) {
        ClientEffectManager.get().startFade(p.rgb(), p.inSpeed(), p.duration(), p.outSpeed());
    }
    public static void handlePrompt(PromptPayload p, IPayloadContext c) {
        ClientEffectManager.get().startPrompt(p.text(), p.speedIn(), p.duration(), p.speedOut());
    }
    public static void handleFlash(FlashPayload p, IPayloadContext c) {
        ClientEffectManager.get().startFlash(p.rgb(), p.peakSpeed(), p.fadeOutSpeed());
    }
    public static void handleCamera(CameraPayload p, IPayloadContext c) {
        ClientEffectManager.get().startCamera(p.x(), p.y(), p.z(), p.yaw(), p.pitch(), p.fov(),
                p.zoomTime(), p.duration(), p.cinemaBars());
    }
    public static void handleTrack(TrackPayload p, IPayloadContext c) {
        ClientEffectManager.get().startTrack(p.x(), p.y(), p.z(), p.targetUuid(),
                p.zoom(), p.zoomTime(), p.duration(), p.cinemaBars(), p.followMode());
    }
    public static void handleShake(ShakePayload p, IPayloadContext c) {
        ClientEffectManager.get().startShake(p.amplitude(), p.rollAmplitude(), p.duration(), p.frequency());
    }
}
