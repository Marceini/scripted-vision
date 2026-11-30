package net.dem0.scriptedvision.client.effect;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;

import net.dem0.scriptedvision.util.SVColors;

/**
 * Full-screen colour fade: ramp up, hold, ramp down.
 */
public class FadeEffect implements SVEffect {
    private enum Phase { RAMP_UP, HOLD, RAMP_DOWN, DONE }

    private final int rgb;
    private final float inDuration;
    private final float holdDuration;
    private final float outDuration;

    private Phase phase = Phase.RAMP_UP;
    private float elapsed;
    private float alpha;

    public FadeEffect(int rgb, float inSpeed, float duration, float outSpeed) {
        this.rgb = rgb;
        this.inDuration = Math.max(0.0f, inSpeed);
        this.holdDuration = Math.max(0.0f, duration);
        this.outDuration = Math.max(0.0f, outSpeed);
    }

    @Override
    public void update(float dt) {
        if (phase == Phase.DONE) {
            return;
        }
        elapsed += dt;

        switch (phase) {
            case RAMP_UP -> {
                alpha = SVColors.progress(elapsed, inDuration);
                if (elapsed >= inDuration) {
                    alpha = 1.0f;
                    elapsed = 0.0f;
                    phase = Phase.HOLD;
                }
            }
            case HOLD -> {
                alpha = 1.0f;
                if (elapsed >= holdDuration) {
                    elapsed = 0.0f;
                    phase = Phase.RAMP_DOWN;
                }
            }
            case RAMP_DOWN -> {
                alpha = 1.0f - SVColors.progress(elapsed, outDuration);
                if (elapsed >= outDuration) {
                    alpha = 0.0f;
                    phase = Phase.DONE;
                }
            }
            default -> { }
        }
    }

    @Override
    public void render(GuiGraphics gg, int width, int height) {
        if (phase == Phase.DONE || alpha <= 0.001f) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gg.fill(0, 0, width, height, SVColors.argb(rgb, alpha));
        RenderSystem.disableBlend();
    }

    @Override
    public boolean isDone() {
        return phase == Phase.DONE;
    }
}
