package de.omegazirkel.risingworld.landclaim;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import net.risingworld.api.utils.Vector3d;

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
        var start = new Vector3d(-32, -64, 0);
        var end = new Vector3d(0, 0, 32);
        assertTrue(ClaimAreaOverlap.boundsMayOverlap(start, end,
                new Vector3d(-1, -1, 31), new Vector3d(-2, -2, 30)));
        assertFalse(ClaimAreaOverlap.boundsMayOverlap(start, end,
                new Vector3d(32, 0, 32), new Vector3d(0.01f, -64, 0)));
        assertFalse(ClaimAreaOverlap.boundsMayOverlap(start, end,
                new Vector3d(-32, 0.01f, 0), new Vector3d(0, 64, 32)));
        assertFalse(ClaimAreaOverlap.boundsMayOverlap(start, end,
                new Vector3d(-32, -64, 32.01f), new Vector3d(0, 0, 64)));
    }

    @Test
    public void preservesSubBlockGapsInDistantAreas() {
        for (double coordinate : new double[] {-33_554_432.0, 33_554_432.0}) {
            assertFalse(ClaimAreaOverlap.boundsMayOverlap(
                    new Vector3d(coordinate, 0, 0), new Vector3d(coordinate + 1, 1, 1),
                    new Vector3d(coordinate + 1.01, 0, 0), new Vector3d(coordinate + 2, 1, 1)));
        }
    }

    @Test
    public void unknownAndTouchingBoundsAreCheckedByTheNativeApi() {
        var start = new Vector3d(0, 0, 0);
        var end = new Vector3d(32, 64, 32);
        assertTrue(ClaimAreaOverlap.boundsMayOverlap(start, end,
                new Vector3d(32, 0, 0), new Vector3d(64, 64, 32)));
        assertTrue(ClaimAreaOverlap.boundsMayOverlap(start, end,
                new Vector3d(Double.NaN, 0, 0), new Vector3d(64, 64, 32)));
        assertTrue(ClaimAreaOverlap.boundsMayOverlap(start, end, null, end));
    }
}
