package net.dem0.scriptedvision.client.effect;

import net.dem0.scriptedvision.util.SVColors;

/**
 * Cinematic camera effect. Locks the camera at a specific world position/angle, interpolates the field of view
 * to a target value, and optionally renders letterbox (cinema) bars. After the duration expires, FOV smoothly
 * returns to normal and input is restored.
 *
 * <h3>Zoom semantics</h3>
 * The {@code zoom} parameter is a <b>magnification level</b>, not a raw FOV: higher = more zoomed in.
 * {@code zoom = 0} maps to the player's normal FOV (no zoom), {@code zoom = 100} is the strongest zoom.
 * Internally it is converted to an FOV value via {@link #zoomToFov(float)} — small FOV = high zoom.
 *
 * <h3>Animation</h3>
 * The zoom interpolation uses an <i>ease-out</i> curve so the camera races toward the target early and decelerates
 * near the end, giving a smooth, cinematic feel. The zoom-out back to base uses the same curve in reverse.
 *
 * <p>This class does <b>not</b> implement {@link SVEffect}; its state is consumed by event subscribers in
 * {@link net.dem0.scriptedvision.client.SVCameraEvents} and the camera-position Mixin.</p>
 */
public class CameraEffect {
    private enum Phase { ZOOM_IN, HOLD, ZOOM_OUT, DONE }

    /** Player's normal FOV, captured when the effect starts. */
    private final float baseFov;
    /** Target FOV derived from the requested zoom level. */
    private final float targetFov;

    private final double targetX;
    private final double targetY;
    private final double targetZ;
    private final float targetYaw;
    private final float targetPitch;
    private final float zoomTime;
    private final float holdDuration;
    private final boolean cinemaBars;

    private Phase phase = Phase.ZOOM_IN;
    private float elapsed;
    private float currentFov;
    private float barAlpha;
    private boolean inputLocked = true;

    public CameraEffect(double x, double y, double z, float yaw, float pitch, float zoomLevel,
                       float zoomTime, float duration, boolean cinemaBars, float baseFov) {
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
        this.targetYaw = yaw;
        this.targetPitch = pitch;
        this.baseFov = baseFov;
        this.targetFov = zoomToFov(zoomLevel, baseFov);
        this.zoomTime = Math.max(0.01f, zoomTime);
        this.holdDuration = Math.max(0.0f, duration);
        this.cinemaBars = cinemaBars;
        this.currentFov = baseFov;
        this.barAlpha = 0.0f;
    }

    /**
     * Convert a zoom level (0..100, higher = more zoom) to an FOV value.
     * At level 0 the result equals {@code baseFov}; at level 100 the FOV is clamped down to ~10°.
     */
    private static float zoomToFov(float zoomLevel, float baseFov) {
        float clamped = Math.max(0.0f, Math.min(100.0f, zoomLevel));
        // Linearly map 0 → baseFov, 100 → 10°.
        float minFov = 10.0f;
        return minFov + (baseFov - minFov) * (1.0f - clamped / 100.0f);
    }

    public void update(float dt) {
        if (phase == Phase.DONE) {
            return;
        }
        elapsed += dt;

        switch (phase) {
            case ZOOM_IN -> {
                float linear = SVColors.progress(elapsed, zoomTime);
                float eased = easeOut(linear);
                currentFov = lerp(baseFov, targetFov, eased);
                if (cinemaBars) {
                    barAlpha = eased;
                }
                if (elapsed >= zoomTime) {
                    currentFov = targetFov;
                    barAlpha = cinemaBars ? 1.0f : 0.0f;
                    elapsed = 0.0f;
                    phase = Phase.HOLD;
                }
            }
            case HOLD -> {
                currentFov = targetFov;
                barAlpha = cinemaBars ? 1.0f : 0.0f;
                if (elapsed >= holdDuration) {
                    elapsed = 0.0f;
                    phase = Phase.ZOOM_OUT;
                }
            }
            case ZOOM_OUT -> {
                float linear = SVColors.progress(elapsed, zoomTime);
                float eased = easeOut(linear);
                currentFov = lerp(targetFov, baseFov, eased);
                if (cinemaBars) {
                    barAlpha = 1.0f - eased;
                }
                if (elapsed >= zoomTime) {
                    currentFov = baseFov;
                    barAlpha = 0.0f;
                    inputLocked = false;
                    phase = Phase.DONE;
                }
            }
            default -> { }
        }
    }

    /**
     * Quadratic ease-out: starts fast, decelerates toward 1.
     * {@code f(t) = 1 - (1 - t)^2}
     */
    private static float easeOut(float t) {
        return 1.0f - (1.0f - t) * (1.0f - t);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public boolean isDone() {
        return phase == Phase.DONE;
    }

    // ---- getters consumed by event subscribers ----

    public boolean isInputLocked() { return inputLocked; }
    public double getCamX() { return targetX; }
    public double getCamY() { return targetY; }
    public double getCamZ() { return targetZ; }
    public float getCamYaw() { return targetYaw; }
    public float getCamPitch() { return targetPitch; }
    public float getCurrentFov() { return currentFov; }
    public float getBarAlpha() { return barAlpha; }
}
