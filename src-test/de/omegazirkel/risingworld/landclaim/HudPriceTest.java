package de.omegazirkel.risingworld.landclaim;

import de.omegazirkel.risingworld.landclaim.db.LandPriceService;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class HudPriceTest {
    @Test
    public void increasingAllowanceWaivesTheEntireClusterPriceForExistingOwners() {
        long regular = LandPriceService.calculatePrice(10, 0.05, 39);
        assertEquals(30, regular);
        assertEquals(30, ChunkClaimUtil.effectivePrice(regular, 61, 5, true));
        assertEquals(0, ChunkClaimUtil.effectivePrice(regular, 61, 500, true));
        assertEquals(30, ChunkClaimUtil.effectivePrice(regular, 61, 500, false));
    }

    @Test
    public void lastIncludedChunkIsFreeAndNextChunkCostsFullPrice() {
        assertEquals(0, ChunkClaimUtil.effectivePrice(125, 499, 500, true));
        assertEquals(125, ChunkClaimUtil.effectivePrice(125, 500, 500, true));
        assertEquals(100, ChunkClaimUtil.effectivePrice(100, 0, 0, true));
        assertEquals(0, ChunkClaimUtil.effectivePrice(100, 0, 1, true));
    }
}
