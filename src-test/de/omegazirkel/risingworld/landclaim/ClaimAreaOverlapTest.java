package de.omegazirkel.risingworld.landclaim;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import net.risingworld.api.utils.Vector3f;

public class ClaimAreaOverlapTest {
    @Test
    public void onlyExcludesTheExplicitStargateSensor() {
        assertTrue(ClaimAreaOverlap.isEventSensor("oz.stargate.horizon", Integer.MIN_VALUE));
        assertFalse(ClaimAreaOverlap.isEventSensor("oz.stargate.horizon", 0));
        assertFalse(ClaimAreaOverlap.isEventSensor("player area", Integer.MIN_VALUE));
        assertFalse(ClaimAreaOverlap.isEventSensor(null, Integer.MIN_VALUE));
    }

    @Test
    public void detectsDisjointBoundsWithReversedAndNegativeCoordinates() {
        var start = new Vector3f(-32, -64, 0);
        var end = new Vector3f(0, 0, 32);
        assertTrue(ClaimAreaOverlap.boundsMayOverlap(start, end,
                new Vector3f(-1, -1, 31), new Vector3f(-2, -2, 30)));
        assertFalse(ClaimAreaOverlap.boundsMayOverlap(start, end,
                new Vector3f(32, 0, 32), new Vector3f(0.01f, -64, 0)));
        assertFalse(ClaimAreaOverlap.boundsMayOverlap(start, end,
                new Vector3f(-32, 0.01f, 0), new Vector3f(0, 64, 32)));
        assertFalse(ClaimAreaOverlap.boundsMayOverlap(start, end,
                new Vector3f(-32, -64, 32.01f), new Vector3f(0, 0, 64)));
    }

    @Test
    public void unknownAndTouchingBoundsAreCheckedByTheNativeApi() {
        var start = new Vector3f(0, 0, 0);
        var end = new Vector3f(32, 64, 32);
        assertTrue(ClaimAreaOverlap.boundsMayOverlap(start, end,
                new Vector3f(32, 0, 0), new Vector3f(64, 64, 32)));
        assertTrue(ClaimAreaOverlap.boundsMayOverlap(start, end,
                new Vector3f(Float.NaN, 0, 0), new Vector3f(64, 64, 32)));
        assertTrue(ClaimAreaOverlap.boundsMayOverlap(start, end, null, end));
    }
}
