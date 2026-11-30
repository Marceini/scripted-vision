package net.dem0.scriptedvision.client.effect;

import net.minecraft.client.gui.GuiGraphics;

/**
 * A self-contained visual effect managed by {@link net.dem0.scriptedvision.client.ClientEffectManager}.
 *
 * <p>Each effect owns its own state machine: {@link #update(float)} advances that state by the per-frame delta time
 * (in seconds), and {@link #render(GuiGraphics, int, int)} draws itself to the screen. Once {@link #isDone()} returns
 * {@code true} the manager drops the effect.</p>
 */
public interface SVEffect {
    /** Advance the effect's state by {@code dtSeconds}. */
    void update(float dtSeconds);

    /** Draw the effect. {@code width}/{@code height} are the GUI-scaled screen dimensions. */
    void render(GuiGraphics guiGraphics, int width, int height);

    /** {@code true} once the effect has fully played out and can be discarded. */
    boolean isDone();
}
