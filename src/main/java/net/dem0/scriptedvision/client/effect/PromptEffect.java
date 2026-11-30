package net.dem0.scriptedvision.client.effect;

import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import net.dem0.scriptedvision.util.SVColors;

/**
 * An atmospheric title prompt: the text fades in, holds, then fades out, rendered in the upper quarter
 * of the screen.
 *
 * <p>Behind the text a {@code prompt_background.png} panel is rendered — stretched to fit the wrapped text — whose
 * opacity tracks the text opacity so background and text fade in/out together.</p>
 */
public class PromptEffect implements SVEffect {
    private enum Phase { FADE_IN, HOLD, FADE_OUT, DONE }

    private static final ResourceLocation BG_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("scriptedvision", "textures/gui/prompt_background.png");
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int PADDING_X = 24;
    private static final int PADDING_Y = 14;
    private static final int MAX_TEXT_WIDTH_RATIO = 70; // wrap at ~70% of screen width
    private static final int TEXTURE_W = 256;
    private static final int TEXTURE_H = 64;

    private final Component text;
    private final float speedIn;
    private final float holdDuration;
    private final float speedOut;

    private Phase phase = Phase.FADE_IN;
    private float elapsed;
    private float alpha;

    public PromptEffect(String rawText, float speedIn, float duration, float speedOut) {
        this.text = Component.literal(rawText);
        this.speedIn = Math.max(0.0f, speedIn);
        this.holdDuration = Math.max(0.0f, duration);
        this.speedOut = Math.max(0.0f, speedOut);
        this.alpha = 0.0f;
    }

    @Override
    public void update(float dt) {
        if (phase == Phase.DONE) {
            return;
        }
        elapsed += dt;

        switch (phase) {
            case FADE_IN -> {
                alpha = SVColors.progress(elapsed, speedIn);
                if (elapsed >= speedIn) {
                    alpha = 1.0f;
                    elapsed = 0.0f;
                    phase = Phase.HOLD;
                }
            }
            case HOLD -> {
                alpha = 1.0f;
                if (elapsed >= holdDuration) {
                    elapsed = 0.0f;
                    phase = Phase.FADE_OUT;
                }
            }
            case FADE_OUT -> {
                alpha = 1.0f - SVColors.progress(elapsed, speedOut);
                if (elapsed >= speedOut) {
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

        Font font = net.minecraft.client.Minecraft.getInstance().font;
        int maxTextWidth = Math.max(80, width * MAX_TEXT_WIDTH_RATIO / 100);
        List<FormattedCharSequence> lines = font.split(text, maxTextWidth);

        int lineHeight = font.lineHeight;
        int lineGap = 2;
        int textBlockHeight = lines.size() * lineHeight + (lines.size() - 1) * lineGap;
        int widest = 0;
        for (FormattedCharSequence line : lines) {
            widest = Math.max(widest, font.width(line));
        }

        int panelWidth = widest + PADDING_X * 2;
        int panelHeight = textBlockHeight + PADDING_Y * 2;
        int centerX = width / 2;
        // Text sits in the upper quarter of the screen — about 1/4 from the top.
        int centerY = height / 4;
        int left = centerX - panelWidth / 2;
        int top = centerY - panelHeight / 2;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        PoseStack pose = gg.pose();
        pose.pushPose();

        // Tint the texture with the current alpha so it fades together with the text.
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);
        // Stretch the full 256x64 texture to cover the computed panel area (blitOffset=0, full-region blit).
        gg.blit(BG_TEXTURE, left, top, panelWidth, panelHeight, 0.0f, 0.0f, TEXTURE_W, TEXTURE_H, TEXTURE_W, TEXTURE_H);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        int textAlpha = (int) (alpha * 255.0f + 0.5f);
        int textColor = (textAlpha << 24) | TEXT_COLOR;
        int y = top + PADDING_Y;
        for (FormattedCharSequence line : lines) {
            gg.drawString(font, line, centerX - font.width(line) / 2, y, textColor, true);
            y += lineHeight + lineGap;
        }

        pose.popPose();
        RenderSystem.disableBlend();
    }

    @Override
    public boolean isDone() {
        return phase == Phase.DONE;
    }
}
