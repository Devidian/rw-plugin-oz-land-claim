package de.omegazirkel.risingworld.landclaim;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Map;
import org.junit.Test;

public class SatelliteFrameStatusTest {
    @Test
    public void requiresEveryViewDisabledAndEveryFrameRemoved() {
        assertTrue(SatelliteFrameStatus.clear(false, false, false, null, Map.of()));
        assertFalse(SatelliteFrameStatus.clear(true, false, false, null, Map.of()));
        assertFalse(SatelliteFrameStatus.clear(false, true, false, null, Map.of()));
        assertFalse(SatelliteFrameStatus.clear(false, false, true, null, Map.of()));
        assertFalse(SatelliteFrameStatus.clear(false, false, false, new Object(), Map.of()));
        assertFalse(SatelliteFrameStatus.clear(false, false, false, null, Map.of(1, new Object())));
        assertFalse(SatelliteFrameStatus.clear(null, false, false, null, Map.of()));
        assertFalse(SatelliteFrameStatus.clear(false, false, false, null, null));
    }
}
