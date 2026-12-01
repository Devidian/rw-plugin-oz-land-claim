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
    private final TimeMeasurementOverlay timeMeasurementOverlay;
    private final PluginSettings s = PluginSettings.getInstance();
    private final ChunkClaimUtil ccu;
    private Vector3i checkedChunk;
    private long checkedAt;
    private boolean areaOccupied;
    private boolean cityPrivateClaim;

    private final I18n t() {
        return I18n.getInstance(LandClaim.name);
    }

    public ChunkInfoController(Player player, ChunkClaimUtil chunkClaimUtil) {
        this.player = player;
        this.ccu = chunkClaimUtil;
        this.overlay = new ChunkInfoOverlay();
        this.timeMeasurementOverlay = new TimeMeasurementOverlay();
    }

    public Vector3i getChunkPos() {
        return player.getChunkPosition();
    }

    public boolean update() {
        updateTimeMeasurement();
        // overlay is opt-out by default
        Boolean enabled = player.hasAttribute(LandClaimPlayerPluginSettings.ENABLE_CLAIM_INFO_OVERLAY_KEY)
                ? (Boolean) player.getAttribute(LandClaimPlayerPluginSettings.ENABLE_CLAIM_INFO_OVERLAY_KEY)
                : true;
        if (!enabled) {
            overlay.hide(player);
            return enabled;
        }
        if (isInventoryVisible()) {
            overlay.hide(player);
            return enabled;
        }

        String text = computeDisplay();
        overlay.updateText(text);
        overlay.show(player);

        return enabled;
    }

    public void hide() {
        overlay.hide(player);
        timeMeasurementOverlay.hide(player);
    }

    private void updateTimeMeasurement() {
        if (!LandClaimPlayerPluginSettings.booleanValue(player,
                LandClaimPlayerPluginSettings.ENABLE_TIME_MEASUREMENT_OVERLAY_KEY, false) || isInventoryVisible()) {
            timeMeasurementOverlay.hide(player);
            return;
        }
        long chunkTime = ccu.playerTimeInChunkInMs(player, getChunkPos())
                + ccu.currentTimeinChunkMs(player, getChunkPos());
        String text = "<b>" + t().get("tc.time.measurement.title", player) + "</b>\n"
                + "<b>" + t().get("tc.time.measurement.chunk", player) + ":</b> " + formatElapsed(chunkTime);
        if (isOwner()) {
            text += "\n<b>" + t().get("tc.time.measurement.zone", player) + ":</b> "
                    + formatElapsed(ccu.playerTimeInOwnedAreaMs(player, ClaimAreaOverlap.currentClaimArea(player)));
        }
        timeMeasurementOverlay.update(player, text);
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
        if (isClaimed()) {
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
        refreshClaimAvailability();
        if (areaOccupied) return t().get("tc.claim.error.occupied", player);
        if (ClaimModePolicy.current() == ClaimMode.CITY && !player.isAdmin() && !cityPrivateClaim) {
            return t().get("tc.chunkinfo.city.only", player);
        }
        // check claim limit
        if (!ClaimModePolicy.mayCreatePlayerClaim(player.isAdmin(), walletAvailable()) && !cityPrivateClaim) {
            return t().get(ClaimModePolicy.requiresWallet()
                    ? "tc.chunkinfo.wallet.required"
                    : "tc.chunkinfo.claim.blocked", player);
        }
        if (ClaimModePolicy.current() == ClaimMode.CITY && !walletAvailable()) {
            return t().get("tc.chunkinfo.wallet.required", player);
        }
        long maxClaims = ccu.getPlayerMaxClaims(player);
        Integer claimCount = ccu.getPlayerClaimCount(player);
        if (claimCount >= maxClaims) {
            return t().get("tc.chunkinfo.claim.limit", player)
                    .replace("PH_MAX_CLAIMS", maxClaims + "")
                    .replace("PH_CLAIM_COUNT", claimCount + "");
        }
        if (!ClaimModePolicy.usesClaimTime()) {
            if (ClaimModePolicy.current() == de.omegazirkel.risingworld.landclaim.ClaimMode.LAND_PRICING
                    && LandClaim.landPriceService() != null) {
                long price = LandClaim.landPriceService().price(getChunkPos(), s.landPriceBase);
                return t().get("tc.chunkinfo.land.price", player).replace("PH_PRICE", String.valueOf(price))
                        .replace("PH_CURRENCY", defaultCurrency());
            }
            if (ClaimModePolicy.current() == ClaimMode.CITY && cityPrivateClaim) {
                de.omegazirkel.risingworld.landclaim.db.CityRecord city = LandClaim.cityService()
                        .containingCity(getChunkPos()).orElse(null);
                long price = city == null || city.privateClaimPriceOverride() == null ? s.cityPrivateClaimPrice
                        : city.privateClaimPriceOverride();
                return t().get("tc.chunkinfo.city.price", player).replace("PH_PRICE", String.valueOf(price))
                        .replace("PH_CURRENCY", defaultCurrency());
            }
            return t().get("tc.chunkinfo.claim.possible", player);
        }
        // calculate time left to claim and show time or claimable message

        long timeSpentBeforeEntry = ccu.playerTimeInChunkInMs(player, getChunkPos());
        long timeSpentThisVisit = ccu.currentTimeinChunkMs(player, getChunkPos());

        long minTimeToClaimSeconds = ccu.getPlayerNextClaimTime(player);

        long timeLeftMs = (minTimeToClaimSeconds * 1000) - (timeSpentBeforeEntry + timeSpentThisVisit);

        if (timeSpentThisVisit > 10000) {
            ccu.idleChunk(player);
        }

        // player.showStatusMessage("timeleft: " + timeLeft + "ms" + "| totalSpentMs: "
        // + totalSpentMs + "ms", 1);

        // Spezialchecks

        if (timeLeftMs <= 0) {
            return t().get("tc.chunkinfo.claim.possible", player);
        }

        // Formatierung m:s
        long sec = timeLeftMs / 1000;
        long hours = sec / 60000;
        long minutes = (sec % 60000) / 60;
        long seconds = sec % 60;

        return t().get("tc.chunkinfo.claim.wait", player)
                .replace("PH_TIME", String.format("%02d:%02d:%02d", hours, minutes, seconds));
    }

    private String getOwnerName() {
        String ownerName = null;
        Area currentArea = ClaimAreaOverlap.currentClaimArea(player);
        if (currentArea == null)
            return "No area found";
        Map<Integer, String> areaPermissions = currentArea.getAllPlayerPermissions();
        if (areaPermissions != null)
            for (Map.Entry<Integer, String> entry : areaPermissions.entrySet()) {
                if (s.ownerAreaPermission.equals(entry.getValue()) || s.landlordAreaPermission.equals(entry.getValue())) {
                    ownerName = Server.getLastKnownPlayerName(entry.getKey());
                    break;
                }
            }
        if (ownerName != null)
            return ownerName;
        else
            return "No owner found";
    }

    private String getAreaName() {
        Area currentArea = ClaimAreaOverlap.currentClaimArea(player);
        if (currentArea == null || currentArea.getName() == null || currentArea.getName().isBlank()) {
            return "N/A";
        }
        return currentArea.getName();
    }

    private boolean isClaimed() {
        Area currentArea = ClaimAreaOverlap.currentClaimArea(player);
        return currentArea != null;
    }

    private void refreshClaimAvailability() {
        Vector3i chunk = getChunkPos();
        long now = System.currentTimeMillis();
        if (checkedChunk != null && checkedChunk.equals(chunk) && now >= checkedAt && now - checkedAt < 3_000) {
            return;
        }
        Area target = ChunkClaimUtil.getVirtualAreaFromChunkVector(chunk);
        try {
            areaOccupied = ccu.isAreaIntersecting(target) != null;
            cityPrivateClaim = ClaimModePolicy.current() == ClaimMode.CITY && !player.isAdmin()
                    && ccu.isCityPrivateClaimLocationAllowed(target);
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
        if (!ClaimModePolicy.salesAvailable(s.allowClaimSale, walletAvailable()) || currentArea == null
                || LandClaim.claimSaleListingService() == null) {
            return null;
        }
        return LandClaim.claimSaleListingService().activeListing(currentArea.getID()).orElse(null);
    }

    private boolean walletAvailable() {
        return LandClaim.economyIntegration() != null && LandClaim.economyIntegration().isWalletAvailable()
                && LandClaim.economyIntegration().hasSystemAccountApi();
    }

    private String defaultCurrency() {
        return LandClaim.economyIntegration() == null ? ""
                : LandClaim.economyIntegration().defaultCurrencyIdentifier();
    }

    private String handleSpecialArea() {
        Area currentArea = ClaimAreaOverlap.currentClaimArea(player);
        if (currentArea == null)
            return null;
        String areaName = currentArea.getName();
        if (areaName == null)
            areaName = "N/A";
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
                    .replace("PH_PLAYER_NAME", ownerName == null ? String.valueOf(leasehold.ownerDbId()) : ownerName);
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
