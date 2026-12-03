package net.dem0.scriptedvision.client.effect;

/**
 * Camera shake effect (earthquake-style).
 *
 * <p>Produces oscillating yaw/pitch/roll offsets that decay over the effect's duration. Does not implement
 * {@link SVEffect} — it is not rendered as a screen overlay; instead it is consumed by the camera mixin every frame
 * and combined with the active {@link CameraEffect} or {@link TrackEffect}.</p>
 *
 * <p>Three independent oscillators (yaw, pitch, roll) use different frequencies so the motion does not look like
 * a simple sine wave. Amplitude decays linearly to zero at the end of the duration.</p>
 */
public class ShakeEffect {
    private final float amplitude;      // degrees of yaw/pitch shake at the start
    private final float rollAmplitude;  // degrees of roll shake at the start
    private final float duration;       // total seconds
    private final float frequency;      // Hz (oscillations per second)

    private float elapsed;
    private float offsetYaw;
    private float offsetPitch;
    private float offsetRoll;

    public ShakeEffect(float amplitude, float rollAmplitude, float duration, float frequency) {
        this.amplitude = Math.max(0.0f, amplitude);
        this.rollAmplitude = Math.max(0.0f, rollAmplitude);
        this.duration = Math.max(0.01f, duration);
        this.frequency = Math.max(0.1f, frequency);
    }

    public void update(float dt) {
        elapsed += dt;
        float t = Math.min(1.0f, elapsed / duration);
        float decay = 1.0f - t;  // linear fade to zero
        float phase = elapsed * frequency * (float) (Math.PI * 2.0);
        // Different multipliers per axis so the motion isn't a perfectly regular oscillation.
        offsetYaw   = (float) Math.sin(phase)         * amplitude     * decay;
        offsetPitch = (float) Math.cos(phase * 1.37f) * amplitude     * decay;
        offsetRoll  = (float) Math.sin(phase * 0.83f) * rollAmplitude * decay;
    }

    public boolean isDone() {
        return elapsed >= duration;
    }

    public float getOffsetYaw()   { return offsetYaw; }
    public float getOffsetPitch() { return offsetPitch; }
    public float getOffsetRoll()  { return offsetRoll; }
}
