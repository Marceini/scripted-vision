package net.dem0.scriptedvision.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.dem0.scriptedvision.client.ClientEffectManager;
import net.dem0.scriptedvision.client.effect.CameraEffect;
import net.dem0.scriptedvision.client.effect.TrackEffect;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow protected abstract void setRotation(float yRot, float xRot);
    @Shadow protected abstract void setPosition(double x, double y, double z);
    @Shadow private Quaternionf rotation;

    @Inject(method = "setup", at = @At("RETURN"))
    private void scriptedvision$overrideCamera(BlockGetter level, Entity entity, boolean detached,
                                               boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        ClientEffectManager manager = ClientEffectManager.get();
        CameraEffect cam = manager.getActiveCamera();
        TrackEffect track = manager.getActiveTrack();

        float shakeYaw = manager.getShakeYaw();
        float shakePitch = manager.getShakePitch();
        float shakeRoll = manager.getShakeRoll();

        if (cam != null && !cam.isDone()) {
            setPosition(cam.getCamX(), cam.getCamY(), cam.getCamZ());
            setRotation(cam.getCamYaw() + shakeYaw, cam.getCamPitch() + shakePitch);
            applyRoll(shakeRoll);
            return;
        }
        if (track != null && !track.isDone()) {
            float dt = net.minecraft.client.Minecraft.getInstance().getTimer().getRealtimeDeltaTicks() / 20.0f;
            track.updateRotation(partialTick, dt);
            setPosition(track.getCamX(), track.getCamY(), track.getCamZ());
            setRotation(track.getCamYaw() + shakeYaw, track.getCamPitch() + shakePitch);
            applyRoll(shakeRoll);
        }
    }

    private void applyRoll(float rollDegrees) {
        if (rollDegrees == 0.0f) return;
        this.rotation.mul(new Quaternionf().rotateZ((float) Math.toRadians(rollDegrees)));
    }
}
