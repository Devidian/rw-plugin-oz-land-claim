package de.omegazirkel.risingworld.landclaim;

import static org.junit.Assert.*;
import static de.omegazirkel.risingworld.landclaim.ClaimMapDetails.*;
import java.util.Map;
import org.junit.Test;
import de.omegazirkel.risingworld.landclaim.db.LeaseholdRecord;

public class ClaimMapDetailsTest {
    @Test public void restrictToAdminViewingForeignClaims() {
        assertTrue(allowed(true, "foreign"));
        assertFalse(allowed(false, "foreign"));
        assertFalse(allowed(true, "own"));
        assertFalse(allowed(true, "admin"));
        assertFalse(allowed(true, null));
    }

    @Test public void resolveOnlyUnambiguousOwnership() {
        var s = PluginSettings.getInstance();
        assertEquals(7, owner(Map.of(7, s.ownerAreaPermission)));
        assertEquals(8, owner(Map.of(8, s.landlordAreaPermission, 9, s.tenantAreaPermission)));
        assertEquals(0, owner(Map.of(9, s.tenantAreaPermission)));
        assertEquals(0, owner(Map.of(7, s.ownerAreaPermission, 8, s.landlordAreaPermission)));
        assertEquals(0, owner(null));
    }

    @Test public void activeRentalSaleAndMissingNames() {
        assertEquals("Claim\nowner: Jo\ntenant: ‹Lee› Test\nprice: 500 Coin",
                format("Claim", new Parties(3, 5), 500L, "Coin", k -> k,
                        id -> id == 3 ? "Jo" : "<Lee>\nTest"));
        assertEquals("Claim\nprice: 0", format("Claim", new Parties(3, 0), 0L, "", k -> k, id -> null));
        assertEquals("Claim\ntenant: Lee", format("Claim", new Parties(0, 5), null, "", k -> k, id -> "Lee"));
        assertEquals("Claim", format("Claim", new Parties(0, 0), null, "", k -> k,
                id -> { throw new AssertionError("Unexpected player lookup"); }));
    }

    @Test public void cityRentersAreNotOwners() {
        assertEquals(new Parties(0, 9), cityParties(lease("RENTED")));
        assertEquals(new Parties(9, 0), cityParties(lease("PURCHASED")));
    }

    private LeaseholdRecord lease(String type) {
        return new LeaseholdRecord(1, 2, 0, 0, true, true, "uid", 9, type, 0, "");
    }
}
