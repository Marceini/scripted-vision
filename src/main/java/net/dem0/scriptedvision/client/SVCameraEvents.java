package net.dem0.scriptedvision.client;

import net.minecraft.client.player.Input;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import net.dem0.scriptedvision.ScriptedVision;
import net.dem0.scriptedvision.client.effect.CameraEffect;
import net.dem0.scriptedvision.client.effect.ShakeEffect;
import net.dem0.scriptedvision.client.effect.TrackEffect;

/**
 * NeoForge game-bus event subscribers that inject the active {@link CameraEffect} into the client render/input loop.
 */
@EventBusSubscriber(value = Dist.CLIENT, modid = ScriptedVision.MODID, bus = EventBusSubscriber.Bus.GAME)
public class SVCameraEvents {

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        ShakeEffect shake = ClientEffectManager.get().getActiveShake();
        if (shake != null && !shake.isDone()) {
            ClientEffectManager manager = ClientEffectManager.get();
            event.setYaw(event.getYaw() + manager.getShakeYaw());
            event.setPitch(event.getPitch() + manager.getShakePitch());
            event.setRoll(event.getRoll() + manager.getShakeRoll());
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        CameraEffect cam = ClientEffectManager.get().getActiveCamera();
        TrackEffect track = ClientEffectManager.get().getActiveTrack();
        if (cam != null && !cam.isDone()) {
            event.setFOV(cam.getCurrentFov());
        } else if (track != null && !track.isDone()) {
            event.setFOV(track.getCurrentFov());
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        CameraEffect cam = ClientEffectManager.get().getActiveCamera();
        TrackEffect track = ClientEffectManager.get().getActiveTrack();
        if ((cam != null && cam.isInputLocked()) || (track != null && track.isInputLocked())) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0f;
            input.leftImpulse = 0.0f;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }

    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        CameraEffect cam = ClientEffectManager.get().getActiveCamera();
        TrackEffect track = ClientEffectManager.get().getActiveTrack();
        if ((cam != null && !cam.isDone()) || (track != null && !track.isDone())) {
            if (!event.getName().getNamespace().equals(ScriptedVision.MODID)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        CameraEffect cam = ClientEffectManager.get().getActiveCamera();
        TrackEffect track = ClientEffectManager.get().getActiveTrack();
        if ((cam != null && !cam.isDone()) || (track != null && !track.isDone())) {
            event.setCanceled(true);
        }
    }
}
