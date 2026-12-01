package de.omegazirkel.risingworld.landclaim;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import de.omegazirkel.risingworld.landclaim.ui.LandClaimPlayerPluginSettings;
import net.risingworld.api.objects.Player;

/** Player-local version and visibility guard for client-rendered map images. */
public final class SatelliteFrameStatus {
    private static final String VERSION = "oz.landclaim.satelliteFrameVersion";
    private static final AtomicLong NEXT_VERSION = new AtomicLong();

    private SatelliteFrameStatus() { }

    public static void initialize(Player player) {
        synchronized (player) {
            player.setAttribute(VERSION, new AtomicLong(NEXT_VERSION.incrementAndGet()));
        }
    }

    public static void setVisibility(Player player, String key, boolean value) {
        synchronized (player) {
            Object attribute = player.getAttribute(VERSION);
            if (attribute instanceof AtomicLong version) {
                version.set(NEXT_VERSION.incrementAndGet());
            }
            player.setAttribute(key, value);
        }
    }

    public static boolean isVisibilityKey(String key) {
        return LandClaimPlayerPluginSettings.SHOW_CURRENT_CHUNK_FRAME_KEY.equals(key)
                || LandClaimPlayerPluginSettings.SHOW_OWNED_AREA_FRAMES_KEY.equals(key)
                || LandClaimPlayerPluginSettings.SHOW_OTHER_AREA_FRAMES_KEY.equals(key);
    }

    public static Long snapshot(Player player) {
        synchronized (player) {
            Object attribute = player.getAttribute(VERSION);
            if (!(attribute instanceof AtomicLong version)) return null;
            return clear(player) ? version.get() : null;
        }
    }

    public static boolean runIfCurrent(Player player, long expected, Runnable action) {
        synchronized (player) {
            Object attribute = player.getAttribute(VERSION);
            if (!(attribute instanceof AtomicLong version)) return false;
            if (version.get() != expected || !clear(player)) return false;
            action.run();
            return true;
        }
    }

    private static boolean clear(Player player) {
        if (!player.isConnected()) return false;
        Object current = player.getAttribute(LandClaimPlayerPluginSettings.SHOW_CURRENT_CHUNK_FRAME_KEY);
        Object owned = player.getAttribute(LandClaimPlayerPluginSettings.SHOW_OWNED_AREA_FRAMES_KEY);
        Object other = player.getAttribute(LandClaimPlayerPluginSettings.SHOW_OTHER_AREA_FRAMES_KEY);
        Object frames = player.getAttribute("oz.landclaim.areaFrames");
        return clear(current, owned, other, player.getAttribute("oz.landclaim.currentAreaFrame"), frames);
    }

    static boolean clear(Object current, Object owned, Object other, Object currentFrame, Object frames) {
        return Boolean.FALSE.equals(current) && Boolean.FALSE.equals(owned) && Boolean.FALSE.equals(other)
                && currentFrame == null && frames instanceof Map<?, ?> map && map.isEmpty();
    }
}
