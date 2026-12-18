package de.omegazirkel.risingworld.landclaim.ui;

import java.util.Map;

import de.omegazirkel.risingworld.LandClaim;
import de.omegazirkel.risingworld.landclaim.ChunkClaimUtil;
import de.omegazirkel.risingworld.landclaim.ClaimAreaOverlap;
import de.omegazirkel.risingworld.landclaim.ClaimModePolicy;
import de.omegazirkel.risingworld.landclaim.ClaimMode;
import de.omegazirkel.risingworld.landclaim.PluginSettings;
import de.omegazirkel.risingworld.landclaim.db.ClaimSaleListing;
import de.omegazirkel.risingworld.landclaim.db.LeaseholdRecord;
import de.omegazirkel.risingworld.tools.I18n;
import net.risingworld.api.Server;
import net.risingworld.api.objects.Area;
import net.risingworld.api.objects.Player;
import net.risingworld.api.utils.Vector3i;

public class ChunkInfoController {
    public static final String INVENTORY_VISIBLE_KEY = "oz.landclaim.inventoryVisible";

    private final Player player;
    private final ChunkInfoOverlay overlay;
    private final PluginSettings s = PluginSettings.getInstance();
    private final ChunkClaimUtil ccu;
    private Vector3i checkedChunk;
    private long checkedAt;
    private ClaimMode checkedMode;
    private boolean areaOccupied;
    private boolean cityPrivateClaim;

    private final I18n t() {
        return I18n.getInstance(LandClaim.name);
    }

    public ChunkInfoController(Player player, ChunkClaimUtil chunkClaimUtil) {
        this.player = player;
        this.ccu = chunkClaimUtil;
        this.overlay = new ChunkInfoOverlay();
    }

    public Vector3i getChunkPos() {
        return player.getChunkPosition();
    }

    public boolean update() {
        // overlay is opt-out by default
        Boolean enabled = player.hasAttribute(LandClaimPlayerPluginSettings.ENABLE_CLAIM_INFO_OVERLAY_KEY)
                ? (Boolean) player.getAttribute(LandClaimPlayerPluginSettings.ENABLE_CLAIM_INFO_OVERLAY_KEY)
                : true;
        boolean timer = LandClaimPlayerPluginSettings.booleanValue(player,
                LandClaimPlayerPluginSettings.ENABLE_TIME_MEASUREMENT_OVERLAY_KEY, false);
        if (isInventoryVisible() || (!enabled && !timer)) {
            hide();
            return enabled;
        }
        Area area = ClaimAreaOverlap.currentClaimArea(player);
        String heading = "";
        String primary = "";
        if (enabled) {
            if (area == null) {
                heading = t().get("tc.chunkinfo.unclaimed", player);
                primary = claimStatus();
            } else {
                checkedChunk = null;
                String[] rows = computeDisplay().split("\n", 2);
                heading = rows[0];
                if (rows.length > 1) primary = rows[1];
            }
        }
        overlay.update(player, heading, primary, timer ? measurement() : "");
        return enabled;
    }

    public void hide() {
        overlay.hide(player);
    }

    private String measurement() {
        long chunkTime = ccu.playerTimeInChunkInMs(player, getChunkPos())
                + ccu.currentTimeinChunkMs(player, getChunkPos());
        String text = t().get("tc.time.measurement.chunk", player) + ": " + formatElapsed(chunkTime);
        if (isOwner()) {
            text += "   " + t().get("tc.time.measurement.zone", player) + ": "
                    + formatElapsed(ccu.playerTimeInOwnedAreaMs(player, ClaimAreaOverlap.currentClaimArea(player)));
        }
        return text;
    }

    static String formatElapsed(long milliseconds) {
        long seconds = Math.max(0L, milliseconds / 1000L);
        long days = seconds / 86_400L;
        long hours = (seconds % 86_400L) / 3_600L;
        long minutes = (seconds % 3_600L) / 60L;
        return String.format("%d:%02d:%02d:%02d", days, hours, minutes, seconds % 60L);
    }

    private String computeDisplay() {
        String specialArea = handleSpecialArea();
        if (specialArea != null) {
            return specialArea;
        }
        // check if owner
        if (isOwner()) {
            return t().get("tc.chunkinfo.owned", player)
                    .replace("PH_AREA_NAME", getAreaName());
        }
        // check if someone else is owner
        ClaimSaleListing listing = activeSaleListing();
        if (listing != null) {
            return t().get("tc.chunkinfo.for.sale", player)
                    .replace("PH_PLAYER_NAME", getOwnerName())
                    .replace("PH_AREA_NAME", getAreaName())
                    .replace("PH_PRICE", String.valueOf(listing.price()))
                    .replace("PH_CURRENCY", defaultCurrency());
        }
        return t().get("tc.chunkinfo.owned.by", player)
                .replace("PH_PLAYER_NAME", getOwnerName())
                .replace("PH_AREA_NAME", getAreaName());
    }

    private String claimStatus() {
        refreshClaimAvailability();
        if (areaOccupied) return t().get("tc.chunkinfo.occupied", player);
        ClaimMode mode = ClaimModePolicy.current();
        if (mode == ClaimMode.CITY && !player.isAdmin() && !cityPrivateClaim) {
            return t().get("tc.chunkinfo.city.only", player);
        }
        boolean wallet = ccu.walletAvailable();
        if (!ClaimModePolicy.mayCreatePlayerClaim(player.isAdmin(), wallet) && !(cityPrivateClaim && wallet)) {
            return t().get(ClaimModePolicy.requiresWallet()
                    ? "tc.chunkinfo.wallet.required" : "tc.chunkinfo.claim.blocked", player);
        }
        long limit = ccu.getPlayerMaxClaims(player);
        if (ccu.claimLimitReached(player, ccu.getPlayerClaimCount(player), limit)) {
            return t().get("tc.chunkinfo.claim.limit", player).replace("PH_MAX_CLAIMS", String.valueOf(limit));
        }
        if (mode == ClaimMode.LAND_PRICING) {
            if (LandClaim.landPriceService() == null) return t().get("tc.chunkinfo.unavailable", player);
            return priceStatus(ccu.landClaimPrice(player, getChunkPos()));
        }
        if (mode == ClaimMode.CITY) {
            var city = LandClaim.cityService() == null ? null
                    : LandClaim.cityService().containingCity(getChunkPos()).orElse(null);
            if (!cityPrivateClaim || city == null) return t().get("tc.chunkinfo.city.only", player);
            return priceStatus(ccu.cityClaimPrice(city));
        }
        if (ClaimModePolicy.usesClaimTime()) {
            long remaining = ccu.claimWaitMillis(player, getChunkPos());
            if (remaining > 0) {
                return t().get("tc.chunkinfo.claim.wait", player)
                        .replace("PH_TIME", countdown(remaining));
            }
        }
        return priceStatus(0);
    }

    private String priceStatus(long price) {
        String text = t().get(priceStatusKey(price), player);
        if (price == 0) return text;
        return text
                .replace("PH_PRICE", String.valueOf(price)).replace("PH_CURRENCY", defaultCurrency());
    }

    static String priceStatusKey(long price) {
        return price == 0 ? "tc.chunkinfo.claim.possible" : "tc.chunkinfo.land.price";
    }

    static String countdown(long millis) {
        long seconds = Math.max(1, Math.ceilDiv(millis, 1000L));
        return seconds >= 3600
                ? String.format("%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
                : String.format("%02d:%02d", seconds / 60, seconds % 60);
    }

    static String compactName(String name) {
        String clean = name.replace('\n', ' ').replace('\r', ' ').replace('<', '‹').replace('>', '›');
        return clean.codePointCount(0, clean.length()) <= 30 ? clean
                : clean.substring(0, clean.offsetByCodePoints(0, 29)) + "…";
    }

    private String getOwnerName() {
        String ownerName = null;
        Area currentArea = ClaimAreaOverlap.currentClaimArea(player);
        if (currentArea == null)
            return "—";
        Map<Integer, String> areaPermissions = currentArea.getAllPlayerPermissions();
        if (areaPermissions != null)
            for (Map.Entry<Integer, String> entry : areaPermissions.entrySet()) {
                if (s.ownerAreaPermission.equals(entry.getValue()) || s.landlordAreaPermission.equals(entry.getValue())) {
                    ownerName = Server.getLastKnownPlayerName(entry.getKey());
                    break;
                }
            }
        if (ownerName != null)
            return compactName(ownerName);
        else
            return "—";
    }

    private String getAreaName() {
        Area currentArea = ClaimAreaOverlap.currentClaimArea(player);
        if (currentArea == null || currentArea.getName() == null || currentArea.getName().isBlank()) {
            return "—";
        }
        return compactName(currentArea.getName());
    }

    private void refreshClaimAvailability() {
        Vector3i chunk = getChunkPos();
        long now = System.currentTimeMillis();
        if (checkedMode == ClaimModePolicy.current() && checkedChunk != null
                && checkedChunk.equals(chunk) && now >= checkedAt && now - checkedAt < 3_000) {
            return;
        }
        Area target = ChunkClaimUtil.getVirtualAreaFromChunkVector(chunk);
        try {
            areaOccupied = ccu.isAreaIntersecting(target) != null;
            cityPrivateClaim = ClaimModePolicy.current() == ClaimMode.CITY
                    && ccu.isCityPrivateClaimLocationAllowed(target);
            checkedMode = ClaimModePolicy.current();
            checkedChunk = chunk.copy();
            checkedAt = now;
        } finally {
            target.destroy();
        }
    }

    private boolean isOwner() {
        Area currentArea = ClaimAreaOverlap.currentClaimArea(player);
        String areaPermission = currentArea == null ? null : currentArea.getPlayerPermission(player);
        if (areaPermission == null || currentArea == null) {
            return false;
        }
        if (areaPermission.equals(s.ownerAreaPermission) || areaPermission.equals(s.landlordAreaPermission)) {
            return true;
        }
        if (!areaPermission.equals(s.tenantAreaPermission)) {
            return false;
        }
        return LandClaim.playerLeaseService() != null
                && LandClaim.playerLeaseService().find(currentArea.getID())
                        .map(lease -> lease.occupied() && lease.tenantDbId() == player.getDbID())
                        .orElse(false)
                || LandClaim.unclaimedLeaseService() != null
                        && LandClaim.unclaimedLeaseService().find(currentArea.getID())
                                .map(lease -> lease.tenantDbId() == player.getDbID())
                                .orElse(false);
    }

    private ClaimSaleListing activeSaleListing() {
        Area currentArea = ClaimAreaOverlap.currentClaimArea(player);
        if (!ClaimModePolicy.salesAvailable(s.allowClaimSale, ccu.walletAvailable()) || currentArea == null
                || LandClaim.claimSaleListingService() == null) {
            return null;
        }
        return LandClaim.claimSaleListingService().activeListing(currentArea.getID()).orElse(null);
    }

    private String defaultCurrency() {
        return LandClaim.economyIntegration() == null ? ""
                : LandClaim.economyIntegration().defaultCurrencyIdentifier();
    }

    private String handleSpecialArea() {
        Area currentArea = ClaimAreaOverlap.currentClaimArea(player);
        if (currentArea == null)
            return null;
        String areaName = getAreaName();
        String defaultPermission = currentArea.getDefaultPermission();

        if (defaultPermission == null || defaultPermission.equals(s.defaultAreaPermission)) {
            // no special area
            return null;
        }
        // we have a special area
        if (defaultPermission.equals(s.specialAreaPermission)) {
            return t().get("tc.chunkinfo.special.area", player)
                    .replace("PH_AREA_NAME", areaName);
        }
        if (defaultPermission.equals(s.specialPvPAreaPermission)) {
            return t().get("tc.chunkinfo.special.pvp.area", player)
                    .replace("PH_AREA_NAME", areaName);
        }
        if (defaultPermission.equals(s.specialStaticAreaPermission)) {
            return t().get("tc.chunkinfo.special.static.area", player)
                    .replace("PH_AREA_NAME", areaName);
        }
        if (defaultPermission.equals(s.specialRestAreaPermission)) {
            return t().get("tc.chunkinfo.special.rest.area", player)
                    .replace("PH_AREA_NAME", areaName);
        }
        if (defaultPermission.equals(s.specialTrapAreaPermission)) {
            return t().get("tc.chunkinfo.special.trap.area", player)
                    .replace("PH_AREA_NAME", areaName);
        }
        if (defaultPermission.equals(s.specialRenewAreaPermission)) {
            return t().get("tc.chunkinfo.special.renew.area", player)
                    .replace("PH_AREA_NAME", areaName);
        }
        if (defaultPermission.equals(s.specialCityCorePermission)) {
            return t().get("tc.chunkinfo.city.core", player).replace("PH_AREA_NAME", areaName);
        }
        if (defaultPermission.equals(s.specialCityLeaseholdPermission)) {
            LeaseholdRecord leasehold = LandClaim.cityService() == null ? null
                    : LandClaim.cityService().findLeasehold(currentArea.getID()).orElse(null);
            if (leasehold == null || !leasehold.occupied()) {
                return t().get("tc.chunkinfo.city.leasehold.free", player).replace("PH_AREA_NAME", areaName);
            }
            if (leasehold.ownerDbId() == player.getDbID()) {
                return t().get("tc.chunkinfo.city.leasehold.owned", player).replace("PH_AREA_NAME", areaName);
            }
            String ownerName = Server.getLastKnownPlayerName(leasehold.ownerDbId());
            return t().get("tc.chunkinfo.city.leasehold.occupied", player)
                    .replace("PH_AREA_NAME", areaName)
                    .replace("PH_PLAYER_NAME", ownerName == null ? String.valueOf(leasehold.ownerDbId()) : compactName(ownerName));
        }
        return null;
    }

    public void setInventoryVisible(boolean visible) {
        player.setAttribute(INVENTORY_VISIBLE_KEY, visible);
        if (visible) {
            overlay.hide(player);
        } else {
            update();
        }
    }

    private boolean isInventoryVisible() {
        if (!player.hasAttribute(INVENTORY_VISIBLE_KEY)) {
            return false;
        }
        Object value = player.getAttribute(INVENTORY_VISIBLE_KEY);
        return value instanceof Boolean && (Boolean) value;
    }

}
