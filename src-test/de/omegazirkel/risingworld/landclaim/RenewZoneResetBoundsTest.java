package de.omegazirkel.risingworld.landclaim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;
import net.risingworld.api.utils.Vector3f;
import net.risingworld.api.utils.Vector3i;

public class RenewZoneResetBoundsTest {
    private static final Vector3i PART_SIZE = new Vector3i(32, 64, 32);

    @Test
    public void requiresCompleteThreeDimensionalContainment() {
        Vector3f start = new Vector3f(-32, -64, 0);
        Vector3f end = new Vector3f(32, 64, 32);
        assertTrue(RenewZoneResetService.fullyContained(start, end, new Vector3i(-1, -1, 0), PART_SIZE));
        assertTrue(RenewZoneResetService.fullyContained(end, start, new Vector3i(0, 0, 0), PART_SIZE));
        assertFalse(RenewZoneResetService.fullyContained(start, end, new Vector3i(0, 1, 0), PART_SIZE));
        assertFalse(RenewZoneResetService.fullyContained(start, end, new Vector3i(0, 0, 1), PART_SIZE));
    }

    @Test
    public void acceptsTheStoredDevelopmentZoneWithTheStandardInset() {
        Vector3f start = new Vector3f(3104, 128, 864);
        Vector3f end = new Vector3f(3167.99f, 191.99f, 927.99f);
        for (int x = 97; x <= 98; x++) {
            for (int z = 27; z <= 28; z++) {
                assertTrue(RenewZoneResetService.fullyContained(start, end, new Vector3i(x, 2, z), PART_SIZE));
            }
        }
        assertFalse(RenewZoneResetService.fullyContained(start, end, new Vector3i(99, 2, 28), PART_SIZE));
        assertFalse(RenewZoneResetService.fullyContained(start, end, new Vector3i(98, 1, 28), PART_SIZE));
        assertFalse(RenewZoneResetService.fullyContained(start, end, new Vector3i(98, 3, 28), PART_SIZE));
    }

    @Test
    public void acceptsReversedNegativeCoordinatesAndRejectsLargerInsets() {
        Vector3f upper = new Vector3f(-32.01f, -64.01f, -32.01f);
        Vector3f lower = new Vector3f(-63.99f, -127.99f, -63.99f);
        Vector3i chunk = new Vector3i(-2, -2, -2);
        assertTrue(RenewZoneResetService.fullyContained(upper, lower, chunk, PART_SIZE));
        assertFalse(RenewZoneResetService.fullyContained(upper, new Vector3f(-63.98f, -127.99f, -63.99f), chunk, PART_SIZE));
        assertFalse(RenewZoneResetService.fullyContained(new Vector3f(-32.01f, -64.02f, -32.01f), lower, chunk, PART_SIZE));
        assertFalse(RenewZoneResetService.fullyContained(upper, new Vector3f(-63.99f, -127.99f, -63.98f), chunk, PART_SIZE));
    }

    @Test
    public void resetPlanWaitsForEveryTargetChunkAndIgnoresUnloadedBoundaryChunks() {
        var plan = RenewZoneResetService.planReset(new Vector3f(0, 0, 0), new Vector3f(65, 64, 32),
                new Vector3i(0, 0, 0), new Vector3i(2, 1, 1), PART_SIZE);

        assertEquals(List.of(new Vector3i(0, 0, 0), new Vector3i(1, 0, 0)), plan.parts());
        assertEquals(List.of(new Vector3i(2, 0, 0)), plan.boundary());
        assertFalse(plan.allChunksLoaded(part -> part.x == 0));
        assertTrue(plan.allChunksLoaded(part -> part.x < 2));
    }
}
