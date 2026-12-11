package de.omegazirkel.risingworld.landclaim.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LandClaimThemeTest {
    @Test
    public void usesOriginalColorWhenOptionalThemeRoleIsUnavailable() {
        assertEquals(0xF2BF3F9E, LandClaimTheme.color("landClaim.chunk.border", 0xF2BF3F9E));
    }
}
