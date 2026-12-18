package de.omegazirkel.risingworld.landclaim;

import net.risingworld.api.objects.Area;
import net.risingworld.api.utils.Quaternion;
import net.risingworld.api.utils.Vector3d;

/** Filters definitively disjoint axis-aligned areas before the native intersection check. */
public final class ClaimAreaOverlap {
    private ClaimAreaOverlap() { }

    /** Stargate's temporary event horizon is an event sensor, rather than a land claim. */
    public static boolean isEventSensor(Area area) {
        return area != null && isEventSensor(area.getName(), area.getPriority());
    }

    static boolean isEventSensor(String name, int priority) {
        return priority == Integer.MIN_VALUE && "oz.stargate.horizon".equals(name);
    }

    public static Area currentClaimArea(net.risingworld.api.objects.Player player) {
        Area current = player.getCurrentArea();
        if (!isEventSensor(current)) return current;
        Area result = null;
        Area[] areas = player.getCurrentAreas();
        if (areas != null) {
            for (Area area : areas) {
                if (area != null && !isEventSensor(area)
                        && (result == null || area.getPriority() > result.getPriority())) result = area;
            }
        }
        return result;
    }

    static boolean mayIntersect(Area first, Area second) {
        Quaternion a = first.getRotation();
        Quaternion b = second.getRotation();
        if (!axisAligned(a) || !axisAligned(b)) return true;
        return boundsMayOverlap(first.getStartPosition64(), first.getEndPosition64(),
                second.getStartPosition64(), second.getEndPosition64());
    }

    private static boolean axisAligned(Quaternion rotation) {
        return rotation != null && rotation.x == 0f && rotation.y == 0f && rotation.z == 0f
                && Math.abs(rotation.w) == 1f;
    }

    static boolean boundsMayOverlap(Vector3d aStart, Vector3d aEnd, Vector3d bStart, Vector3d bEnd) {
        if (aStart == null || aEnd == null || bStart == null || bEnd == null) return true;
        return axesMayOverlap(aStart.x, aEnd.x, bStart.x, bEnd.x)
                && axesMayOverlap(aStart.y, aEnd.y, bStart.y, bEnd.y)
                && axesMayOverlap(aStart.z, aEnd.z, bStart.z, bEnd.z);
    }

    private static boolean axesMayOverlap(double aStart, double aEnd, double bStart, double bEnd) {
        if (!Double.isFinite(aStart) || !Double.isFinite(aEnd)
                || !Double.isFinite(bStart) || !Double.isFinite(bEnd)) return true;
        return Math.min(aStart, aEnd) <= Math.max(bStart, bEnd)
                && Math.min(bStart, bEnd) <= Math.max(aStart, aEnd);
    }
}
