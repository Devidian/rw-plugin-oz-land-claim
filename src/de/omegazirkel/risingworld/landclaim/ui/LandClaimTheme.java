package de.omegazirkel.risingworld.landclaim.ui;

import java.lang.reflect.Method;

import de.omegazirkel.risingworld.OZTools;
import net.risingworld.api.ui.UIElement;

/** Optional access to the public Tools theme API when the installed provider supplies it. */
final class LandClaimTheme {
    private static final Method COLOR;
    private static final Method BACKGROUND;

    static {
        Method color = null;
        Method background = null;
        try {
            Class<?> theme = Class.forName(
                    "de.omegazirkel.risingworld.tools.ui.theme.UITheme", false, OZTools.class.getClassLoader());
            color = theme.getMethod("color", String.class, int.class);
            background = theme.getMethod("applyBackground", UIElement.class, String.class, int.class);
        } catch (ReflectiveOperationException | LinkageError | SecurityException ignored) {
            // Older Tools installations keep the original Land Claim palette.
        }
        COLOR = color;
        BACKGROUND = background;
    }

    private LandClaimTheme() {
    }

    static int color(String role, int fallback) {
        if (COLOR != null) {
            try {
                return (Integer) COLOR.invoke(null, role, fallback);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                // Use the original color when the optional provider is unavailable.
            }
        }
        return fallback;
    }

    static void applyBackground(UIElement element, String role, int fallback) {
        if (BACKGROUND != null) {
            try {
                BACKGROUND.invoke(null, element, role, fallback);
                return;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                // Fall back to the solid color if a provider or image fails.
            }
        }
        element.setBackgroundColor(color(role, fallback));
    }
}
