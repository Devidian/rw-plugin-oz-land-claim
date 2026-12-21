package de.omegazirkel.risingworld.landclaim;

import de.omegazirkel.risingworld.LandClaim;
import net.risingworld.api.objects.Area;
import net.risingworld.api.objects.Player;

/** Shared HUD and map ownership display. Does not grant building permissions. */
public final class ClaimViewer {
    private ClaimViewer() {}

    public static boolean owns(Player player, Area currentArea) {
        if (currentArea == null) return false;
        return owns(currentArea.getPlayerPermission(player), () -> activeTenant(player, currentArea));
    }

    static boolean owns(String role, java.util.function.BooleanSupplier activeTenant) {
        PluginSettings s = PluginSettings.getInstance();
        if (role == null) return false;
        return role.equals(s.ownerAreaPermission) || role.equals(s.landlordAreaPermission)
                || (role.equals(s.tenantAreaPermission) && activeTenant.getAsBoolean());
    }

    private static boolean activeTenant(Player player, Area currentArea) {
        return LandClaim.playerLeaseService() != null
                && LandClaim.playerLeaseService().find(currentArea.getID())
                        .map(lease -> lease.occupied() && lease.tenantDbId() == player.getDbID())
                        .orElse(false)
                || LandClaim.unclaimedLeaseService() != null
                        && LandClaim.unclaimedLeaseService().find(currentArea.getID())
                                .map(lease -> lease.tenantDbId() == player.getDbID())
                                .orElse(false);
    }
}
