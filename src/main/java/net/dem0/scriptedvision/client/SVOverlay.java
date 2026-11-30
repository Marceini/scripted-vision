package net.dem0.scriptedvision.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;

/**
 * The single Scripted Vision GUI layer, registered above every vanilla HUD layer.
 *
 * <p>The layer advances and draws the active effects. Using {@code DeltaTracker#getRealtimeDeltaTicks} (which keeps
 * ticking during a pause, unlike the game-time delta) means a fade keeps resolving smoothly even while the pause menu
 * is open. Coordinates passed to the manager are GUI-scaled, so the overlay adapts to any GUI Scale and resolution.</p>
 */
public enum SVOverlay implements LayeredDraw.Layer {
    INSTANCE;

    @Override
    public void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
        ClientEffectManager manager = ClientEffectManager.get();
        if (!manager.hasAnything()) {
            return;
        }
        // Realtime delta keeps animating while the game is paused; convert ticks (20/s) to seconds.
        float dtSeconds = deltaTracker.getRealtimeDeltaTicks() / 20.0f;
        if (dtSeconds > 0.0f) {
            manager.update(dtSeconds);
        }
        // guiWidth/guiHeight are already GUI-scaled dimensions.
        manager.render(guiGraphics, guiGraphics.guiWidth(), guiGraphics.guiHeight());
    }
}
