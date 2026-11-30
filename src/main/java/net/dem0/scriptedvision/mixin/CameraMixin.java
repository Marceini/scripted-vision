package net.dem0.scriptedvision.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.dem0.scriptedvision.client.ClientEffectManager;
import net.dem0.scriptedvision.client.effect.CameraEffect;
import net.dem0.scriptedvision.client.effect.TrackEffect;

/**
 * Overrides the vanilla camera position and rotation when a Scripted Vision camera effect is active.
 *
 * <p>{@link Camera#setup} is called every frame to position the camera at the player. We let vanilla run, then
 * overwrite the result on RETURN so the camera snaps to the effect's target position and angles.</p>
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Inject(method = "setup", at = @At("RETURN"))
    private void scriptedvision$overrideCamera(BlockGetter level, Entity entity, boolean detached,
                                               boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        CameraEffect cam = ClientEffectManager.get().getActiveCamera();
        if (cam != null && !cam.isDone()) {
            setPosition(cam.getCamX(), cam.getCamY(), cam.getCamZ());
            setRotation(cam.getCamYaw(), cam.getCamPitch());
            return;
        }
        TrackEffect track = ClientEffectManager.get().getActiveTrack();
        if (track != null && !track.isDone()) {
            float dt = net.minecraft.client.Minecraft.getInstance().getTimer().getRealtimeDeltaTicks() / 20.0f;
            track.updateRotation(partialTick, dt);
            setPosition(track.getCamX(), track.getCamY(), track.getCamZ());
            setRotation(track.getCamYaw(), track.getCamPitch());
        }
    }
}
