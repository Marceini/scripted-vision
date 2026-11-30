package net.dem0.scriptedvision.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import net.dem0.scriptedvision.client.effect.CameraEffect;
import net.dem0.scriptedvision.client.effect.FadeEffect;
import net.dem0.scriptedvision.client.effect.FlashEffect;
import net.dem0.scriptedvision.client.effect.PromptEffect;
import net.dem0.scriptedvision.client.effect.SVEffect;
import net.dem0.scriptedvision.client.effect.TrackEffect;

/**
 * Single client-side repository for the currently active Scripted Vision effects.
 */
public final class ClientEffectManager {
    private static final ClientEffectManager INSTANCE = new ClientEffectManager();

    private FadeEffect activeFade;
    private PromptEffect activePrompt;
    private CameraEffect activeCamera;
    private TrackEffect activeTrack;
    private final List<FlashEffect> flashes = new ArrayList<>();

    private ClientEffectManager() { }

    public static ClientEffectManager get() {
        return INSTANCE;
    }

    // ---- effect control (called from payload handlers) ----

    public void startFade(int rgb, float inSpeed, float duration, float outSpeed) {
        activeFade = new FadeEffect(rgb, inSpeed, duration, outSpeed);
    }

    public void startPrompt(String text, float speedIn, float duration, float speedOut) {
        activePrompt = new PromptEffect(text, speedIn, duration, speedOut);
    }

    public void startFlash(int rgb, float peakSpeed, float fadeOutSpeed) {
        flashes.add(new FlashEffect(rgb, peakSpeed, fadeOutSpeed));
    }

    public void startCamera(double x, double y, double z, float yaw, float pitch, float zoomLevel,
                            float zoomTime, float duration, boolean cinemaBars) {
        // Capture the player's current FOV as the baseline the zoom interpolates from and returns to.
        float baseFov = Minecraft.getInstance().options.fov().get();
        activeTrack = null;
        activeCamera = new CameraEffect(x, y, z, yaw, pitch, zoomLevel, zoomTime, duration, cinemaBars, baseFov);
    }

    public void startTrack(double x, double y, double z, UUID targetUuid, float zoomLevel, float zoomTime,
                           float duration, boolean cinemaBars, boolean followMode) {
        float baseFov = Minecraft.getInstance().options.fov().get();
        activeCamera = null;
        activeTrack = new TrackEffect(x, y, z, targetUuid, zoomLevel, zoomTime, duration, cinemaBars, followMode, baseFov);
    }

    // ---- frame lifecycle (called from the GUI layer) ----

    public void update(float dt) {
        if (activeFade != null) {
            activeFade.update(dt);
            if (activeFade.isDone()) {
                activeFade = null;
            }
        }
        if (activePrompt != null) {
            activePrompt.update(dt);
            if (activePrompt.isDone()) {
                activePrompt = null;
            }
        }
        if (activeCamera != null) {
            activeCamera.update(dt);
            if (activeCamera.isDone()) {
                activeCamera = null;
            }
        }
        if (activeTrack != null) {
            activeTrack.update(dt);
            if (activeTrack.isDone()) {
                activeTrack = null;
            }
        }
        Iterator<FlashEffect> it = flashes.iterator();
        while (it.hasNext()) {
            FlashEffect flash = it.next();
            flash.update(dt);
            if (flash.isDone()) {
                it.remove();
            }
        }
    }

    public void render(GuiGraphics gg, int width, int height) {
        // Flashes first so a fade/prompt can sit on top.
        for (FlashEffect flash : flashes) {
            flash.render(gg, width, height);
        }
        if (activeFade != null) {
            activeFade.render(gg, width, height);
        }
        if (activePrompt != null) {
            activePrompt.render(gg, width, height);
        }
        // Letterbox bars render on top of everything else when the camera is active.
        float barAlpha = activeCamera != null ? activeCamera.getBarAlpha()
                : activeTrack != null ? activeTrack.getBarAlpha() : 0.0f;
        if (barAlpha > 0.001f) {
            renderCinemaBars(gg, width, height, barAlpha);
        }
    }

    private static void renderCinemaBars(GuiGraphics gg, int width, int height, float alpha) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        int barHeight = Math.max(20, height / 8);
        int color = net.dem0.scriptedvision.util.SVColors.argb(0x000000, alpha);
        gg.fill(0, 0, width, barHeight, color);                                  // top bar
        gg.fill(0, height - barHeight, width, height, color);                    // bottom bar
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    public boolean hasAnything() {
        return activeFade != null || activePrompt != null || activeCamera != null || activeTrack != null || !flashes.isEmpty();
    }

    public CameraEffect getActiveCamera() {
        return activeCamera;
    }

    public TrackEffect getActiveTrack() {
        return activeTrack;
    }
}
