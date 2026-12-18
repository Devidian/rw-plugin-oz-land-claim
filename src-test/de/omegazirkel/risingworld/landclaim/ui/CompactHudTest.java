package de.omegazirkel.risingworld.landclaim.ui;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class CompactHudTest {
    @Test
    public void effectivePriceSelectsTheLocalizedClaimStatus() {
        assertEquals("tc.chunkinfo.claim.possible", ChunkInfoController.priceStatusKey(0));
        assertEquals("tc.chunkinfo.land.price", ChunkInfoController.priceStatusKey(30));
    }

    @Test
    public void roundsUpWithoutLosingHours() {
        assertEquals("00:01", ChunkInfoController.countdown(1));
        assertEquals("05:00", ChunkInfoController.countdown(300000));
        assertEquals("01:01:01", ChunkInfoController.countdown(3661000));
    }

    @Test
    public void namesCannotCreateExtraRowsOrRichText() {
        assertEquals("‹b› x", ChunkInfoController.compactName("<b>\nx"));
        assertEquals("a".repeat(29) + "…", ChunkInfoController.compactName("a".repeat(31)));
    }
}
