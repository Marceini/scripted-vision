package net.dem0.scriptedvision.client.effect;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;

import net.dem0.scriptedvision.util.SVColors;

/**
 * A brief, full-screen flash: the colour ramps up to full opacity very quickly, then decays slowly back to
 * transparent, producing the "visual shock / afterglow" used for explosions or sudden revelations.
 */
public class FlashEffect implements SVEffect {
    private enum Phase { PEAK, DECAY, DONE }

    private final int rgb;
    private final float peakSpeed;
    private final float decaySpeed;

    private Phase phase = Phase.PEAK;
    private float elapsed;
    private float alpha;

    public FlashEffect(int rgb, float peakSpeed, float decaySpeed) {
        this.rgb = rgb;
        this.peakSpeed = Math.max(0.0f, peakSpeed);
        this.decaySpeed = Math.max(0.0f, decaySpeed);
        this.alpha = 0.0f;
    }

    @Override
    public void update(float dt) {
        if (phase == Phase.DONE) {
            return;
        }
        elapsed += dt;

        switch (phase) {
            case PEAK -> {
                alpha = SVColors.progress(elapsed, peakSpeed);
                if (elapsed >= peakSpeed) {
                    alpha = 1.0f;
                    elapsed = 0.0f;
                    phase = Phase.DECAY;
                }
            }
            case DECAY -> {
                alpha = 1.0f - SVColors.progress(elapsed, decaySpeed);
                if (elapsed >= decaySpeed) {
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
