package de.omegazirkel.risingworld.landclaim;

import static org.junit.Assert.*;
import static de.omegazirkel.risingworld.landclaim.ClaimMapProvider.*;
import de.omegazirkel.risingworld.tools.bridge.MapLayers.*;
import net.risingworld.api.utils.Vector3i;
import org.junit.Test;

public class ClaimMapProviderTest {
    private final PluginSettings settings = PluginSettings.getInstance();

    @Test public void ownershipAndTenantRevocationFollowHud() {
        assertTrue(ClaimViewer.owns(settings.ownerAreaPermission, () -> false));
        assertTrue(ClaimViewer.owns(settings.landlordAreaPermission, () -> false));
        assertTrue(ClaimViewer.owns(settings.tenantAreaPermission, () -> true));
        assertFalse(ClaimViewer.owns(settings.tenantAreaPermission, () -> false));
        assertFalse(ClaimViewer.owns(null, () -> true));
        assertFalse(ClaimViewer.owns(settings.defaultAreaPermission, () -> true));
        assertEquals("own", layer("claim", true, false));
        assertEquals("foreign", layer("claim", false, false));
    }

    @Test public void administrativeAreasAreDistinctFromPlayerClaims() {
        assertNull(type(null, settings));
        assertNull(type("different-plugin", settings));
        assertEquals("claim", type(settings.defaultAreaPermission, settings));
        assertEquals("admin", layer(type(settings.specialPvPAreaPermission, settings), true, false));
        assertEquals("admin", layer("city", false, false));
        assertEquals("admin", layer("leasehold", false, false));
        assertEquals("own", layer("leasehold", true, true));
        assertEquals("foreign", layer("leasehold", false, true));
    }

    @Test public void preserveFrameVisibilityAndSaleColorPriority() {
        String renew = settings.specialRenewAreaPermission;
        assertFalse(Area3DUtils.specialVisible(renew, false, false));
        assertFalse(Area3DUtils.specialVisible(renew, false, true));
        assertTrue(Area3DUtils.specialVisible(renew, true, false));
        assertEquals(settings.renewAreaFrameColor, Area3DUtils.playerOrZoneColors(renew, false, false).frame());
        assertEquals(settings.forSaleAreaFrameColor,
                Area3DUtils.playerOrZoneColors(settings.defaultAreaPermission, true, true).frame());
        assertEquals(settings.ownedAreaFrameColor,
                Area3DUtils.playerOrZoneColors(settings.defaultAreaPermission, true, false).frame());
        assertEquals(settings.otherAreaFrameColor,
                Area3DUtils.playerOrZoneColors(settings.defaultAreaPermission, false, false).frame());
    }

    @Test public void signedChunkBoundsAreInclusiveAndIgnoreHeight() {
        var view = new Viewport(-32, -32, 32, 32, 1);
        var a = new Vector3i(-1, -3, -1);
        assertEquals(new Chunk(-1, -1), geometry(a, new Vector3i(-1, 4, -1), view));
        assertEquals(new Rectangle(-32, -32, 64, 32), geometry(new Vector3i(1, 0, 0), a, view));
        var b = new Vector3i(-2, 0, -2);
        assertNull(geometry(b, b, view));
    }

    @Test public void hideNamesAndDoNotInterpretMarkup() {
        assertEquals("Zone", tooltip("Zone", false, "Secret"));
        assertEquals("Zone\n‹tag› Test", tooltip("Zone", true, "<tag>\nTest"));
    }
}
