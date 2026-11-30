package net.dem0.scriptedvision.util;

/**
 * Colour helpers for parsing user-supplied HEX strings and packing RGB + alpha into a single ARGB int.
 *
 * <p>The command layer accepts colours as {@code #RRGGBB} / {@code RRGGBB} strings; the rendering layer works with
 * packed ARGB ints (0xAARRGGBB), which is the format expected by {@code GuiGraphics#fill}.</p>
 */
public final class SVColors {
    private SVColors() {}

    /** Parse a HEX colour string ({@code #RRGGBB} or {@code RRGGBB}) into an RGB int (0x00RRGGBB). */
    public static int parseRgb(String input) {
        String hex = input.trim();
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        }
        if (hex.length() != 6) {
            throw new IllegalArgumentException("Colour must be in #RRGGBB format, got: " + input);
        }
        try {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid HEX colour: " + input, e);
        }
    }

    /** Combine an RGB int with an alpha in [0,255] into a packed ARGB int. */
    public static int argb(int rgb, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    /** Combine an RGB int with a normalised alpha in [0.0,1.0] into a packed ARGB int. */
    public static int argb(int rgb, float alpha) {
        return argb(rgb, (int) (Math.max(0.0f, Math.min(1.0f, alpha)) * 255.0f + 0.5f));
    }

    /** A soft, non-clamped lerp between 0 and 1 driven by elapsed time over a duration. */
    public static float progress(float elapsed, float duration) {
        if (duration <= 0.0f) {
            return 1.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, elapsed / duration));
    }
}
