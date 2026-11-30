package net.dem0.scriptedvision.client.effect;

import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import net.dem0.scriptedvision.util.SVColors;

/**
 * Fixed-position camera that looks at an entity. DIRECT looks at the entity immediately;
 * FOLLOW looks at a smoothed trail of the entity position.
 */
public class TrackEffect {
    public enum Mode { DIRECT, FOLLOW }

    private final double x;
    private final double y;
    private final double z;
    private final UUID targetUuid;
    private final Mode mode;
    private final float targetFov;
    private final float zoomTime;
    private final float duration;
    private final boolean cinemaBars;
    private final float baseFov;

    private float currentFov;
    private float barAlpha;
    private boolean inputLocked = true;
    private boolean zoomingIn = true;
    private boolean zoomingOut;
    private float zoomElapsed;
    private float holdElapsed;
    private float zoomOutStartFov;
    private float zoomOutStartBarAlpha;

    private Vec3 delayedTargetEye;
    private float yaw;
    private float pitch;
    private static final float FOLLOW_LERP_SPEED = 3.0f;

    public TrackEffect(double x, double y, double z, UUID targetUuid, float zoomLevel, float zoomTime, float duration,
                       boolean cinemaBars, boolean followMode, float baseFov) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.targetUuid = targetUuid;
        this.mode = followMode ? Mode.FOLLOW : Mode.DIRECT;
        this.targetFov = zoomToFov(zoomLevel, baseFov);
        this.zoomTime = Math.max(0.01f, zoomTime);
        this.duration = Math.max(0.0f, duration);
        this.cinemaBars = cinemaBars;
        this.baseFov = baseFov;
        this.currentFov = baseFov;
        this.barAlpha = 0.0f;
    }

    private static float zoomToFov(float zoomLevel, float baseFov) {
        float clamped = Math.max(0.0f, Math.min(100.0f, zoomLevel));
        float minFov = 10.0f;
        return minFov + (baseFov - minFov) * (1.0f - clamped / 100.0f);
    }

    public void update(float dt) {
        if (!inputLocked) {
            return;
        }
        Entity target = getTarget();
        if (target == null || !target.isAlive()) {
            startZoomOut();
        }

        if (zoomingIn) {
            zoomIn(dt);
        } else if (zoomingOut) {
            zoomOut(dt);
        } else {
            holdElapsed += dt;
            if (holdElapsed >= duration) {
                startZoomOut();
            }
        }
    }

    public void updateRotation(float partialTick, float dt) {
        Entity target = getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }

        Vec3 targetEye = target.getEyePosition(partialTick);
        Vec3 lookAt = targetEye;
        if (mode == Mode.FOLLOW) {
            if (delayedTargetEye == null) {
                delayedTargetEye = targetEye;
            } else {
                float factor = (float) (1.0 - Math.exp(-FOLLOW_LERP_SPEED * Math.max(0.0f, Math.min(dt, 0.05f))));
                delayedTargetEye = delayedTargetEye.lerp(targetEye, factor);
            }
            lookAt = delayedTargetEye;
        }

        float[] rot = lookAt(new Vec3(x, y, z), lookAt);
        yaw = rot[0];
        pitch = rot[1];
    }

    private Entity getTarget() {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return null;
        }
        for (Entity entity : level.entitiesForRendering()) {
            if (targetUuid.equals(entity.getUUID())) {
                return entity;
            }
        }
        return null;
    }

    private void zoomIn(float dt) {
        zoomElapsed += dt;
        float eased = easeOut(SVColors.progress(zoomElapsed, zoomTime));
        currentFov = lerp(baseFov, targetFov, eased);
        if (cinemaBars) {
            barAlpha = eased;
        }
        if (zoomElapsed >= zoomTime) {
            currentFov = targetFov;
            barAlpha = cinemaBars ? 1.0f : 0.0f;
            zoomingIn = false;
            zoomElapsed = 0.0f;
        }
    }

    private void startZoomOut() {
        if (zoomingOut) {
            return;
        }
        zoomingIn = false;
        zoomingOut = true;
        zoomElapsed = 0.0f;
        zoomOutStartFov = currentFov;
        zoomOutStartBarAlpha = barAlpha;
    }

    private void zoomOut(float dt) {
        zoomElapsed += dt;
        float eased = easeOut(SVColors.progress(zoomElapsed, zoomTime));
        currentFov = lerp(zoomOutStartFov, baseFov, eased);
        if (cinemaBars) {
            barAlpha = lerp(zoomOutStartBarAlpha, 0.0f, eased);
        }
        if (zoomElapsed >= zoomTime) {
            currentFov = baseFov;
            barAlpha = 0.0f;
            inputLocked = false;
        }
    }

    private static float[] lookAt(Vec3 cameraPos, Vec3 targetEye) {
        double dx = targetEye.x - cameraPos.x;
        double dy = targetEye.y - cameraPos.y;
        double dz = targetEye.z - cameraPos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        return new float[] {
                (float) Math.toDegrees(Math.atan2(-dx, dz)),
                (float) -Math.toDegrees(Math.atan2(dy, dist))
        };
    }

    public boolean isDone() {
        return !inputLocked && barAlpha <= 0.001f && Float.compare(currentFov, baseFov) == 0;
    }

    public boolean isInputLocked() { return inputLocked; }
    public float getCurrentFov() { return currentFov; }
    public float getBarAlpha() { return barAlpha; }
    public double getCamX() { return x; }
    public double getCamY() { return y; }
    public double getCamZ() { return z; }
    public float getCamYaw() { return yaw; }
    public float getCamPitch() { return pitch; }

    private static float easeOut(float t) {
        return 1.0f - (1.0f - t) * (1.0f - t);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
