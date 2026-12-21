package de.omegazirkel.risingworld;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import de.omegazirkel.risingworld.landclaim.Area3DUtils;
import de.omegazirkel.risingworld.landclaim.ClaimCleanupService;
import de.omegazirkel.risingworld.landclaim.ChunkClaimUtil;
import de.omegazirkel.risingworld.landclaim.DiscordConnect;
import de.omegazirkel.risingworld.landclaim.EconomyIntegration;
import de.omegazirkel.risingworld.landclaim.LandClaimGUI;
import de.omegazirkel.risingworld.landclaim.LandClaimPluginInfoStatusProvider;
import de.omegazirkel.risingworld.landclaim.PermissionFileUtil;
import de.omegazirkel.risingworld.landclaim.PluginSettings;
import de.omegazirkel.risingworld.landclaim.PropertyClearanceService;
import de.omegazirkel.risingworld.landclaim.PlayerLeaseRentService;
import de.omegazirkel.risingworld.landclaim.UnclaimedLeaseRentService;
import de.omegazirkel.risingworld.landclaim.RenewZoneResetService;
import de.omegazirkel.risingworld.landclaim.CityRentService;
import de.omegazirkel.risingworld.landclaim.db.ClaimSaleListingService;
import de.omegazirkel.risingworld.landclaim.db.ExtraClaimCapacityService;
import de.omegazirkel.risingworld.landclaim.db.LandClaimChunkService;
import de.omegazirkel.risingworld.landclaim.db.LandClaimChunkStore;
import de.omegazirkel.risingworld.landclaim.db.PlayerMapVisitStore;
import de.omegazirkel.risingworld.landclaim.db.PlayerLeaseService;
import de.omegazirkel.risingworld.landclaim.db.UnclaimedLeaseService;
import de.omegazirkel.risingworld.landclaim.db.RenewZoneConfigService;
import de.omegazirkel.risingworld.landclaim.db.LandPriceService;
import de.omegazirkel.risingworld.landclaim.db.CityService;
import de.omegazirkel.risingworld.landclaim.exports.ClaimSaleExportService;
import de.omegazirkel.risingworld.landclaim.exports.RenewZoneExportService;
import de.omegazirkel.risingworld.landclaim.exports.PlayerMapVisitExportService;
import de.omegazirkel.risingworld.landclaim.ui.ClaimSaleIndicatorProvider;
import de.omegazirkel.risingworld.landclaim.ui.ChunkInfoManager;
import de.omegazirkel.risingworld.landclaim.ui.LandClaimPlayerPluginData;
import de.omegazirkel.risingworld.landclaim.ui.LandClaimPlayerPluginSettings;
import de.omegazirkel.risingworld.landclaim.ui.UIDialogFactory;
import de.omegazirkel.risingworld.landclaim.web.LandClaimExportRoute;
import de.omegazirkel.risingworld.landclaim.web.PlayerMapVisitsExportRoute;
import net.risingworld.api.ui.UIElement;
import net.risingworld.api.ui.UITarget;
import de.omegazirkel.risingworld.tools.Colors;
import de.omegazirkel.risingworld.tools.I18n;
import de.omegazirkel.risingworld.tools.OZLogger;
import de.omegazirkel.risingworld.tools.PlayerSettings;
import de.omegazirkel.risingworld.tools.db.SQLiteConnectionFactory;
import de.omegazirkel.risingworld.tools.settings.PlayerPluginAdminSettings;
import de.omegazirkel.risingworld.tools.ui.AssetManager;
import de.omegazirkel.risingworld.tools.ui.MenuItem;
import de.omegazirkel.risingworld.tools.ui.PlayerPluginSettingsOverlay;
import de.omegazirkel.risingworld.tools.ui.PluginInfoStatusProviders;
import de.omegazirkel.risingworld.tools.ui.PluginMenuManager;
import de.omegazirkel.risingworld.tools.ui.PluginShortcutVisibility;
import de.omegazirkel.risingworld.tools.ui.SharedIndicators;
import net.risingworld.api.Timer;
import net.risingworld.api.Plugin;
import net.risingworld.api.Server;
import net.risingworld.api.World;
import net.risingworld.api.events.player.PlayerCommandEvent;
import net.risingworld.api.events.player.PlayerConnectEvent;
import net.risingworld.api.events.player.PlayerDeathEvent;
import net.risingworld.api.events.player.PlayerDisconnectEvent;
import net.risingworld.api.events.player.PlayerEnterChunkEvent;
import net.risingworld.api.events.player.PlayerSpawnEvent;
import net.risingworld.api.events.player.ui.PlayerToggleInventoryEvent;
import net.risingworld.api.objects.Area;
import net.risingworld.api.objects.Player;
import net.risingworld.api.utils.Vector3i;
import net.risingworld.api.utils.Vector3f;
import net.risingworld.api.utils.Quaternion;
import net.risingworld.api.utils.SpawnPointType;
import net.risingworld.api.worldelements.Area3D;

class LandClaimRuntime extends Plugin {
    static final String pluginCMD = "lc";
    private static final String WEBSERVER_CLAIM_SALES_ROUTE = "claim-sales";
    private static final String WEBSERVER_RENEW_ZONES_ROUTE = "renew-zones";
    private static final String WEBSERVER_PLAYER_MAP_ROUTE = "player-map";
    private static LandClaim instance;
    private ChunkInfoManager chunkInfoManager;
    private AutoCloseable mapLayers;
    private LandClaimExportRoute webserverClaimSalesRoute;
    private LandClaimExportRoute webserverRenewZonesRoute;
    private PlayerMapVisitsExportRoute webserverPlayerMapRoute;

    static final Colors c = Colors.getInstance();
    private static I18n t = null;
    private static PluginSettings s;
    private static LandClaimGUI gui;
    private static ChunkClaimUtil chunkClaimUtil;
    private static ClaimCleanupService cleanupService;
    private static PropertyClearanceService propertyClearanceService;
    private static EconomyIntegration economyIntegration;
    private static ExtraClaimCapacityService extraClaimCapacityService;
    private static ClaimSaleListingService claimSaleListingService;
    private static RenewZoneConfigService renewZoneConfigService;
    private static RenewZoneResetService renewZoneResetService;
    private static LandPriceService landPriceService;
    private static CityService cityService;
    private static PlayerLeaseService playerLeaseService;
    private static UnclaimedLeaseService unclaimedLeaseService;
    private Timer renewZoneTimer;
    private Timer cityRentTimer;
    private CityRentService cityRentService;
    private PlayerLeaseRentService playerLeaseRentService;
    private UnclaimedLeaseRentService unclaimedLeaseRentService;
    private LocalDate nextCityRentBillingDate;
    private long nextRenewZoneCheckMs;
    public static String name;
    // only for workaround with area bugs
    // public static WorldDatabase wdbAreas;
    // public static WorldDatabase wdbPlayers;
    public static Connection sqliteCon;
    public static PlayerSettings ps;

    public static LandClaimChunkService llcs;
    public static LandClaimChunkStore lccStore;
    private PlayerMapVisitStore playerMapVisitStore;
    private de.omegazirkel.risingworld.tools.privacy.PlayerErasureService.Registration erasureRegistration;
    private final Map<Integer, PrisonerRespawn> prisonerRespawns = new ConcurrentHashMap<>();

    public static OZLogger logger() {
        return OZLogger.getInstance("OZ.LandClaim");
    }

    public static OZLogger eventLogger() {
        return logger();
    }

    public static LandClaim getInstance() {
        return instance;
    }

    public Long satelliteFrameVersion(net.risingworld.api.objects.Player player) {
        return de.omegazirkel.risingworld.landclaim.SatelliteFrameStatus.snapshot(player);
    }

    public boolean withSatelliteFrameVersion(net.risingworld.api.objects.Player player, long version, Runnable action) {
        return de.omegazirkel.risingworld.landclaim.SatelliteFrameStatus.runIfCurrent(player, version, action);
    }

    @Override
    public void onEnable() {
        instance = (LandClaim) this;
        name = this.getDescription("name");
        t = I18n.getInstance(this);
        s = PluginSettings.getInstance(this);
        sqliteCon = SQLiteConnectionFactory.open(this);
        ps = new PlayerSettings(sqliteCon);
        try {
            lccStore = new LandClaimChunkStore(sqliteCon);
            playerMapVisitStore = new PlayerMapVisitStore(sqliteCon);
            extraClaimCapacityService = new ExtraClaimCapacityService(sqliteCon);
            claimSaleListingService = new ClaimSaleListingService(sqliteCon);
            renewZoneConfigService = new RenewZoneConfigService(sqliteCon);
            renewZoneResetService = new RenewZoneResetService(renewZoneConfigService, s);
            landPriceService = new LandPriceService(sqliteCon);
            cityService = new CityService(sqliteCon);
            playerLeaseService = new PlayerLeaseService(sqliteCon);
            unclaimedLeaseService = new UnclaimedLeaseService(sqliteCon);
        } catch (Exception e) {
            logger().error(e.getMessage());
            e.printStackTrace();
            return; // we cant proceed without sqlite here
        }
        llcs = new LandClaimChunkService(lccStore);
        registerWebserverExportRoutes();

        // wdbAreas = this.getWorldDatabase(Target.Areas);
        // wdbPlayers = this.getWorldDatabase(Target.Players);
        chunkClaimUtil = new ChunkClaimUtil(llcs);
        s.initSettings();
        economyIntegration = new EconomyIntegration(this);
        propertyClearanceService = new PropertyClearanceService(s, economyIntegration);
        cleanupService = new ClaimCleanupService(llcs, s, propertyClearanceService);
        gui = LandClaimGUI.getInstance(chunkClaimUtil, cleanupService, this);
        ensureDefaultPermissionFiles();

        // Load Plugin Menu into Main Plugin Menu
        PluginMenuManager
                .registerPluginMenu(new MenuItem(name, "oz-land-claim", "Land Claim", (Player p) -> {
                    gui.openMainMenu(p);
                }));
        PluginShortcutVisibility.register(name, LandClaimPlayerPluginSettings::shortcutVisible);
        // connect plugins
        DiscordConnect.init(this);
        economyIntegration.logStatus();
        economyIntegration.registerExtraClaimOffer(s);
        landPriceService.refresh();
        cityRentService = new CityRentService(cityService, economyIntegration, s);
        playerLeaseRentService = new PlayerLeaseRentService(playerLeaseService, economyIntegration, chunkClaimUtil, s);
        unclaimedLeaseRentService = new UnclaimedLeaseRentService(unclaimedLeaseService, economyIntegration,
                chunkClaimUtil, s);
        normalizeUnclaimedLeasePermissions();
        normalizePlayerLeasePermissions();
        scheduleCityRentBilling();
        int unresolvedEconomyOperations = cityService.countUnresolvedEconomyOperations();
        if (unresolvedEconomyOperations > 0) logger().warn("LandClaim has " + unresolvedEconomyOperations
                + " unresolved economy operations requiring reconciliation.");

        // init Chunk Info overlay timer
        chunkInfoManager = new ChunkInfoManager(chunkClaimUtil);
        chunkInfoManager.start();

        // register plugin settings
        PlayerPluginSettingsOverlay.registerPlayerPluginSettings(new LandClaimPlayerPluginSettings(getDescription("version")));
        PlayerPluginSettingsOverlay.registerPlayerPluginData(new LandClaimPlayerPluginData(getDescription("version")));
        PlayerPluginSettingsOverlay.registerPlayerPluginAdminSettings(
                new PlayerPluginAdminSettings(name, getDescription("version"), () -> s.adminSettingsEntries(),
                        s::initSettings));
        PluginInfoStatusProviders
                .registerProvider(new LandClaimPluginInfoStatusProvider((LandClaim) this, getDescription("version")));
        SharedIndicators.registerProvider(name, new ClaimSaleIndicatorProvider());

        scheduleAutoClaimRemoval();
        var erasureStore = new de.omegazirkel.risingworld.landclaim.db.LandClaimErasureStore(sqliteCon);
        erasureRegistration = de.omegazirkel.risingworld.tools.privacy.PlayerErasureService.register(
                "land-claim", erasureStore::ready, request -> {
                    int dbId = request.playerDbId();
                    String uid = Server.getPlayerUID(dbId);
                    if (uid == null || uid.isBlank() || !erasureStore.erase(dbId)
                            || !chunkClaimUtil.neutralizePlayerAreas(uid, dbId)) return false;
                    llcs.erasePlayerChunks(uid);
                    playerMapVisitStore.erasePlayer(uid);
                    extraClaimCapacityService.erasePlayer(uid);
                    ps.erasePlayer(dbId);
                    return true;
                });

        for (Player player : Server.getAllPlayers()) {
            de.omegazirkel.risingworld.landclaim.SatelliteFrameStatus.initialize(player);
        }

        try {
            mapLayers = de.omegazirkel.risingworld.landclaim.ClaimMapProvider.register(this, t);
            logger().info("Registered OZ map layers: land-claim own, foreign, admin");
        } catch (LinkageError | RuntimeException unavailable) {
            logger().warn("Optional claim map layers unavailable: " + unavailable);
        }

        logger().info("✅ " + this.getName() + " Plugin is enabled version:" + this.getDescription("version"));
    }

    /** Restores tenant-only permissions for leases created by an early build. */
    private void normalizeUnclaimedLeasePermissions() {
        for (var lease : unclaimedLeaseService.active()) {
            Area area = Server.getArea(lease.areaId());
            if (area != null) area.setPlayerPermission(lease.tenantDbId(), s.tenantAreaPermission);
        }
    }

    /** Restores the distinct landlord and tenant roles for active player rentals. */
    private void normalizePlayerLeasePermissions() {
        for (var lease : playerLeaseService.occupied()) {
            Area area = Server.getArea(lease.areaId());
            if (area != null) {
                area.setPlayerPermission(lease.landlordDbId(), s.landlordAreaPermission);
                area.setPlayerPermission(lease.tenantDbId(), s.tenantAreaPermission);
            }
        }
    }

    @Override
    public void onDisable() {
        if (mapLayers != null) {
            try {
                mapLayers.close();
            } catch (Exception | LinkageError failure) {
                logger().warn("Could not remove claim map layers: " + failure);
            }
            mapLayers = null;
        }
        if (economyIntegration != null) economyIntegration.stopExtraClaimOfferRegistration();
        if (erasureRegistration != null) erasureRegistration.close();
        logger().warn("⚠️ Disabling " + this.getName() + " ...");
        unregisterWebserverExportRoutes();
        if (chunkInfoManager != null)
            chunkInfoManager.stop();
        if (renewZoneTimer != null) {
            renewZoneTimer.kill();
            renewZoneTimer = null;
        }
        if (cityRentTimer != null) {
            cityRentTimer.kill();
            cityRentTimer = null;
        }
        if (name != null) {
            PluginShortcutVisibility.unregister(name);
            PluginInfoStatusProviders.unregisterProvider(name);
            SharedIndicators.unregisterProvider(name);
        }
        try {
            if (lccStore != null) lccStore.shutdown();
        } catch (RuntimeException ex) {
            logger().error("Failed to persist cached claim chunks during shutdown: " + ex.getMessage());
        }
        if (sqliteCon != null) {
            try {
                sqliteCon.close();
            } catch (SQLException ex) {
                logger().warn("Failed to close Land Claim database connection: " + ex.getMessage());
            }
        }

        logger().warn("❌ " + this.getName() + " disabled.");
    }

    private void registerWebserverExportRoutes() {
        String world = World.getName();
        webserverClaimSalesRoute = new LandClaimExportRoute(
                () -> Boolean.TRUE.equals(s.exposeClaimSales),
                new ClaimSaleExportService(sqliteCon), null, world);
        webserverRenewZonesRoute = new LandClaimExportRoute(
                () -> Boolean.TRUE.equals(s.exposeRenewZones),
                null, new RenewZoneExportService(sqliteCon, s), world);
        webserverPlayerMapRoute = new PlayerMapVisitsExportRoute(
                () -> Boolean.TRUE.equals(s.exposePlayerMap),
                new PlayerMapVisitExportService(sqliteCon), world);
        registerWebserverHandler(WEBSERVER_CLAIM_SALES_ROUTE, webserverClaimSalesRoute);
        registerWebserverHandler(WEBSERVER_RENEW_ZONES_ROUTE, webserverRenewZonesRoute);
        registerWebserverHandler(WEBSERVER_PLAYER_MAP_ROUTE, webserverPlayerMapRoute);
        logger().info("Native Land Claim export routes registered: /" + WEBSERVER_CLAIM_SALES_ROUTE
                + ", /" + WEBSERVER_RENEW_ZONES_ROUTE + ", /" + WEBSERVER_PLAYER_MAP_ROUTE);
    }

    private void unregisterWebserverExportRoutes() {
        if (webserverClaimSalesRoute != null) {
            unregisterWebserverHandler(WEBSERVER_CLAIM_SALES_ROUTE);
            webserverClaimSalesRoute = null;
        }
        if (webserverRenewZonesRoute != null) {
            unregisterWebserverHandler(WEBSERVER_RENEW_ZONES_ROUTE);
            webserverRenewZonesRoute = null;
        }
        if (webserverPlayerMapRoute != null) {
            unregisterWebserverHandler(WEBSERVER_PLAYER_MAP_ROUTE);
            webserverPlayerMapRoute = null;
        }
    }

    public void onSettingsChanged(Path settingsPath) {
        s.initSettings(settingsPath.toString());
        if (economyIntegration != null) {
            economyIntegration.logStatus();
            economyIntegration.registerExtraClaimOffer(s);
        }
        scheduleCityRentBilling();
        if (landPriceService != null) landPriceService.refresh();
        Area3DUtils.updateAreaFramesForAllPlayers();
    }

    public static ExtraClaimCapacityService extraClaimCapacityService() {
        return extraClaimCapacityService;
    }

    public static ClaimSaleListingService claimSaleListingService() {
        return claimSaleListingService;
    }

    public static RenewZoneConfigService renewZoneConfigService() {
        return renewZoneConfigService;
    }

    public static RenewZoneResetService renewZoneResetService() {
        return renewZoneResetService;
    }

    public static EconomyIntegration economyIntegration() {
        return economyIntegration;
    }

    public static PropertyClearanceService propertyClearanceService() {
        return propertyClearanceService;
    }

    public static LandPriceService landPriceService() {
        return landPriceService;
    }

    public static CityService cityService() {
        return cityService;
    }

    public static PlayerLeaseService playerLeaseService() { return playerLeaseService; }
    public static UnclaimedLeaseService unclaimedLeaseService() { return unclaimedLeaseService; }

    private void recordPlayerMapVisit(Player player, Vector3i chunk) {
        if (playerMapVisitStore == null || player == null || chunk == null) return;
        try {
            int imported = playerMapVisitStore.initializeFromChunkData(
                    player.getUID(), player.getDbID(), World.getName());
            if (imported > 0) logger().info("Initialized " + imported + " player-map chunk visits for " + player.getUID());
            playerMapVisitStore.recordVisit(player.getUID(), player.getDbID(), World.getName(), chunk.x, chunk.z);
        } catch (SQLException e) {
            logger().warn("Could not record player map visit: " + e.getMessage());
        }
    }

    public int playerClaimCount(Player player) {
        return chunkClaimUtil == null ? 0 : chunkClaimUtil.getPlayerClaimCount(player);
    }

    public long playerMaxClaims(Player player) {
        return chunkClaimUtil == null ? 0 : chunkClaimUtil.getPlayerMaxClaims(player);
    }

    private void scheduleAutoClaimRemoval() {
        if (!s.enableAutoClaimRemoval) {
            return;
        }
        float delaySeconds = Math.max(0, s.autoClaimRemovalDelaySeconds);
        executeDelayed(delaySeconds, () -> {
            ClaimCleanupService.AutoRemovalResult result = cleanupService
                    .removeInactiveOwners(Math.max(0, s.autoClaimRemovalInactiveDays));
            if (result.ownersRemoved() > 0) {
                Area3DUtils.updateAreaFramesForAllPlayers();
            }
            logger().info("Auto claim removal checked inactive owners. Owners removed: "
                    + result.ownersRemoved() + ", claims removed: " + result.claimsRemoved());
            s.eventLogs.publish("area.auto.removal", () -> de.omegazirkel.risingworld.tools.bridge.AuditEvent.create(null,
                    de.omegazirkel.risingworld.tools.bridge.EventMessage.localized(t, "tc.discord.auto.claim.removal", java.util.Map.of(
                            "PH_OWNER_COUNT", String.valueOf(result.ownersRemoved()),
                            "PH_CLAIM_COUNT", String.valueOf(result.claimsRemoved()),
                            "PH_DAYS", String.valueOf(result.inactiveDays()))),
                    "area.auto.removal", "oz-land-claim", "cleanup"));
        });
    }

    private void scheduleRenewZoneReset() {
        if (renewZoneTimer != null) {
            renewZoneTimer.kill();
        }
        float delaySeconds = secondsUntilNextFullHour();
        nextRenewZoneCheckMs = System.currentTimeMillis() + Math.round(delaySeconds * 1000f);
        renewZoneTimer = new Timer(1f, 1f, -1, () -> {
            if (renewZoneResetService == null || !Boolean.TRUE.equals(s.enableRenewZones)) {
                return;
            }
            long nowMs = System.currentTimeMillis();
            if (nowMs < nextRenewZoneCheckMs) {
                return;
            }
            RenewZoneResetService.RenewZoneResetResult result = renewZoneResetService
                    .resetNextDueZone(nowMs);
            if (result.zonesChecked() > 0) {
                logger().info("Renew zone reset check completed. Checked: " + result.zonesChecked()
                        + ", reset: " + result.zonesReset()
                        + ", chunk parts reset: " + result.chunksReset()
                        + ", stale configs removed: " + result.staleConfigsRemoved());
                nextRenewZoneCheckMs = nowMs + renewZoneResetDelayMs(result.chunksReset());
            } else if (result.zonesWaitingForChunks() == 0) {
                nextRenewZoneCheckMs = nextFullHourMs(nowMs);
            }
        });
        renewZoneTimer.start();
        logger().info("Renew zone hourly check scheduled in " + Math.round(delaySeconds) + " seconds.");
    }

    private void ensureRenewZoneResetScheduled() {
        if (renewZoneTimer != null) {
            return;
        }
        scheduleRenewZoneReset();
    }

    private float secondsUntilNextFullHour() {
        long nowMs = System.currentTimeMillis();
        long nextHourMs = nextFullHourMs(nowMs);
        return Math.max(1f, (nextHourMs - nowMs) / 1000f);
    }

    private long nextFullHourMs(long nowMs) {
        return ((nowMs / 3_600_000L) + 1L) * 3_600_000L;
    }

    private long renewZoneResetDelayMs(int chunksReset) {
        long baseDelayMs = Math.max(0, s.renewZoneResetBaseDelaySeconds) * 1000L;
        long chunkDelayMs = Math.max(0, s.renewZoneResetDelayPerChunkMillis) * (long) Math.max(0, chunksReset);
        long maxDelayMs = Math.max(baseDelayMs, Math.max(0, s.renewZoneResetMaxDelaySeconds) * 1000L);
        return Math.min(maxDelayMs, baseDelayMs + chunkDelayMs);
    }

    public void onPlayerCommand(PlayerCommandEvent event) {
        Player player = event.getPlayer();
        String lang = de.omegazirkel.risingworld.OZTools.getPlayerLanguage(player);
        String commandLine = event.getCommand();
        // Vector3f pos = player.getPosition();

        String[] cmdParts = commandLine.split(" ", 2);
        String command = cmdParts[0].toLowerCase();

        if (command.equals("/" + pluginCMD)) {
            // no arguments = fallback and open menu
            if (cmdParts.length < 2) {
                gui.openMainMenu(player);
                return;
            }
            String option = cmdParts[1].toLowerCase();
            switch (option) {
                case "info":
                case "status":
                    PluginInfoStatusProviders.show(player, name);
                    break;
                case "stats":
                    String statsMessage = t.get("tc.cmd.stats", player)
                            .replace("PH_PLAYER_CLAIMS", chunkClaimUtil.getPlayerClaimCount(player) + "")
                            .replace("PH_PLAYER_MAX_CLAIMS", chunkClaimUtil.getPlayerMaxClaims(player) + "")
                            .replace("PH_PLAYER_CLAIM_TIME", chunkClaimUtil.getPlayerNextClaimTime(player) + "");
                    player.sendTextMessage(c.okay + this.getName() + ":> " + c.endTag + statsMessage);
                    break;
                case "help":
                    String helpMessage = t.get("tc.cmd.help", player).replaceAll("PH_PLUGIN_CMD", pluginCMD);
                    player.sendTextMessage(c.okay + this.getName() + ":> " + c.endTag + helpMessage);
                    break;
                case "devmode":
                    if (player.isAdmin()) {
                        boolean currentValue = LandClaimPlayerPluginSettings.booleanValue(player,
                                LandClaimPlayerPluginSettings.DEVELOPER_MODE_KEY, false);
                        LandClaimPlayerPluginSettings.setBooleanValue(player,
                                LandClaimPlayerPluginSettings.DEVELOPER_MODE_KEY, !currentValue);
                    }
                    break;
                case "open":
                    gui.openMainMenu(player);
                    break;
                case "config":
                    gui.openCurrentAreaConfig(player, (Player p) -> gui.openMainMenu(p));
                    break;
                default:
                    player.sendTextMessage(t.get("tc.err.cmd.unknown").replace("PH_PLUGIN_CMD", pluginCMD));
                    break;
            }
        }
    }

    public void updatecurrentAreaFrameForPlayer(Player player) {
        updatecurrentAreaFrameForPlayer(player, player.getChunkPosition());
    }

    public void updatecurrentAreaFrameForPlayer(Player player, Vector3i chunkPosition) {
        Area area = ChunkClaimUtil.getVirtualAreaFromChunkVector(chunkPosition);
        Area3DUtils.updateCurrentChunkFrameForPlayer(player, area);
    }

    public void onPlayerEnterChunkEvent(PlayerEnterChunkEvent event) {
        Player player = event.getPlayer();
        Vector3i oldChunkPos = event.getOldChunkCoordinates();
        Vector3i chunkPos = event.getNewChunkCoordinates();

        recordPlayerMapVisit(player, chunkPos);

        logger().debug("Player " + player.getName() + " entered chunk " + chunkPos.toString()
                + " from chunk " + oldChunkPos.toString());

        chunkClaimUtil.leaveChunk(player, oldChunkPos);
        chunkClaimUtil.enterChunk(player, chunkPos);
        // Player#getCurrentArea() is updated after this event. Pass the event's
        // destination explicitly so entering a special zone refreshes its frame
        // immediately as well as leaving it.
        Area3DUtils.updateAreaFramesForPlayer(player, chunkPos);
        enqueue(() -> {
            if (chunkInfoManager != null) {
                chunkInfoManager.refresh(player);
            }
        });

        // if player has "oz.landclaim.showCurrentChunkFrame" enabled, show chunk area
        if (player.hasAttribute(LandClaimPlayerPluginSettings.SHOW_CURRENT_CHUNK_FRAME_KEY)
                && (Boolean) player.getAttribute(LandClaimPlayerPluginSettings.SHOW_CURRENT_CHUNK_FRAME_KEY)) {
            Area area = ChunkClaimUtil.getVirtualAreaFromChunkVector(chunkPos);
            Area3DUtils.updateCurrentChunkFrameForPlayer(player, area);
        }
    }

    public void onPlayerDisconnectEvent(PlayerDisconnectEvent event) {
        if (chunkInfoManager != null) {
            chunkInfoManager.onPlayerDisconnectEvent(event);
        }
        Player player = event.getPlayer();
        Vector3i chunkPos = player.getChunkPosition();
        chunkClaimUtil.leaveChunk(player, chunkPos);
        if (player.hasAttribute("oz.landclaim.areaFrames")) {

            @SuppressWarnings("unchecked")
            Map<Long, Area3D> frames = (Map<Long, Area3D>) player.getAttribute("oz.landclaim.areaFrames");
            if (frames != null) {
                for (Area3D a3d : frames.values()) {
                    player.removeGameObject(a3d);
                }
            }
        }

        eventLogger().debug("Player " + player.getName() + " disconnected from the server. Last chunk position: "
                + chunkPos.toString());
    }

    public void onPlayerConnectEvent(PlayerConnectEvent event) {
        if (chunkInfoManager != null) {
            chunkInfoManager.onPlayerConnectEvent(event);
        }
        Player player = event.getPlayer();
        recordPlayerMapVisit(player, player.getChunkPosition());
        if (cityService != null) {
            cityService.rememberPlayerLanguage(player.getDbID(),
                    de.omegazirkel.risingworld.OZTools.getPlayerLanguage(player));
        }
        showPendingCityNotifications(player);
        Vector3i chunkPos = player.getChunkPosition();
        eventLogger().debug("Player " + player.getName() + " connected to the server. Current chunk position: "
                + chunkPos.toString());
        ensureRenewZoneResetScheduled();
        Integer dbId = player.getDbID();
        // ensure values are set
        if (!player.hasAttribute(LandClaimPlayerPluginSettings.DEVELOPER_MODE_KEY))
            player.setAttribute(LandClaimPlayerPluginSettings.DEVELOPER_MODE_KEY,
                    ps.getBoolean(dbId, LandClaimPlayerPluginSettings.DEVELOPER_MODE_KEY).orElse(false));
        if (!player.hasAttribute(LandClaimPlayerPluginSettings.SHOW_CURRENT_CHUNK_FRAME_KEY))
            player.setAttribute(LandClaimPlayerPluginSettings.SHOW_CURRENT_CHUNK_FRAME_KEY,
                    ps.getBoolean(dbId, LandClaimPlayerPluginSettings.SHOW_CURRENT_CHUNK_FRAME_KEY).orElse(false));
        if (!player.hasAttribute(LandClaimPlayerPluginSettings.SHOW_OWNED_AREA_FRAMES_KEY))
            player.setAttribute(LandClaimPlayerPluginSettings.SHOW_OWNED_AREA_FRAMES_KEY,
                    ps.getBoolean(dbId, LandClaimPlayerPluginSettings.SHOW_OWNED_AREA_FRAMES_KEY).orElse(false));
        if (!player.hasAttribute(LandClaimPlayerPluginSettings.SHOW_OTHER_AREA_FRAMES_KEY))
            player.setAttribute(LandClaimPlayerPluginSettings.SHOW_OTHER_AREA_FRAMES_KEY,
                    ps.getBoolean(dbId, LandClaimPlayerPluginSettings.SHOW_OTHER_AREA_FRAMES_KEY).orElse(false));
        LandClaimPlayerPluginSettings.areaFrameChunkRadius(player);
        if (!player.hasAttribute(LandClaimPlayerPluginSettings.ENABLE_CLAIM_INFO_OVERLAY_KEY))
            player.setAttribute(LandClaimPlayerPluginSettings.ENABLE_CLAIM_INFO_OVERLAY_KEY,
                    ps.getBoolean(dbId, LandClaimPlayerPluginSettings.ENABLE_CLAIM_INFO_OVERLAY_KEY).orElse(true));
        if (!player.hasAttribute(LandClaimPlayerPluginSettings.ENABLE_TIME_MEASUREMENT_OVERLAY_KEY))
            player.setAttribute(LandClaimPlayerPluginSettings.ENABLE_TIME_MEASUREMENT_OVERLAY_KEY,
                    ps.getBoolean(dbId, LandClaimPlayerPluginSettings.ENABLE_TIME_MEASUREMENT_OVERLAY_KEY).orElse(false));
        if (!player.hasAttribute("oz.landclaim.areaFrames"))
            player.setAttribute("oz.landclaim.areaFrames", new ConcurrentHashMap<Long, Area3D>());
        if (!player.hasAttribute("oz.landclaim.currentAreaFrame"))
            player.setAttribute("oz.landclaim.currentAreaFrame", null);

        de.omegazirkel.risingworld.landclaim.SatelliteFrameStatus.initialize(player);

        // updated Area3D frames if needed
        if ((Boolean) player.getAttribute(LandClaimPlayerPluginSettings.SHOW_CURRENT_CHUNK_FRAME_KEY))
            updatecurrentAreaFrameForPlayer(player);
        Area3DUtils.updateAreaFramesForPlayer(player);
        enqueue(() -> {
            if (chunkInfoManager != null) {
                chunkInfoManager.refresh(player);
            }
        });
    }

    private void scheduleCityRentBilling() {
        if (cityRentTimer != null) cityRentTimer.kill();
        int hour = Math.max(0, Math.min(23, s.cityRentBillingHour));
        LocalDateTime now = LocalDateTime.now();
        nextCityRentBillingDate = now.toLocalTime().isBefore(LocalTime.of(hour, 0))
                ? now.toLocalDate() : now.toLocalDate().plusDays(1);
        cityRentTimer = new Timer(30f, 60f, -1, () -> {
            LocalDateTime current = LocalDateTime.now();
            if (current.toLocalDate().isBefore(nextCityRentBillingDate)
                    || current.getHour() < Math.max(0, Math.min(23, s.cityRentBillingHour))) return;
            CityRentService.RentRunResult result = cityRentService.bill(nextCityRentBillingDate);
            logger().info("City rent billing checked " + result.checked() + " leaseholds, paid=" + result.paid()
                    + ", evicted=" + result.evicted() + ", warned=" + result.warned());
            PlayerLeaseRentService.RentRunResult playerResult = playerLeaseRentService.bill(nextCityRentBillingDate);
            logger().info("Player rent billing checked " + playerResult.checked() + " leaseholds, paid="
                    + playerResult.paid() + ", evicted=" + playerResult.evicted() + ", purchased="
                    + playerResult.purchased());
            UnclaimedLeaseRentService.RentRunResult unclaimedResult = unclaimedLeaseRentService
                    .bill(nextCityRentBillingDate);
            logger().info("Unclaimed rent billing checked " + unclaimedResult.checked() + " leaseholds, paid="
                    + unclaimedResult.paid() + ", revoked=" + unclaimedResult.revoked() + ", purchased="
                    + unclaimedResult.purchased());
            nextCityRentBillingDate = current.toLocalDate().plusDays(1);
        });
        cityRentTimer.start();
    }

    private void showPendingCityNotifications(Player player) {
        if (cityService == null) return;
        var notices = cityService.pendingNotifications(player.getDbID());
        if (notices.isEmpty()) return;
        var notice = notices.get(0);
        String[] arguments = notice.arguments().split("\\t", 2);
        String message = t.get(notice.messageKey(), player).replace("PH_AREA_NAME", arguments[0]);
        if (arguments.length > 1) message = message.replace("PH_RENT", arguments[1]);
        UIElement dialog = UIDialogFactory.getWarningDialog(player, t.get("tc.city.notice.title", player), message,
                closed -> {
                    cityService.deletePendingNotification(notice.id());
                    showPendingCityNotifications(closed);
                });
        player.addUIElement(dialog, UITarget.Modal);
    }

    public void onPlayerSpawnEvent(PlayerSpawnEvent event) {
        Player player = event.getPlayer();
        restorePrisonerSpawns(player);
        Vector3i chunkPos = player.getChunkPosition();
        recordPlayerMapVisit(player, chunkPos);
        eventLogger().debug("Player " + player.getName() + " spawned. Current chunk position: "
                + chunkPos.toString());
        chunkClaimUtil.enterChunk(player, chunkPos);
        enqueue(() -> {
            if (chunkInfoManager != null) {
                chunkInfoManager.refresh(player);
            }
        });

        if (s.enableWelcomeMessage) {
            // Player player = event.getPlayer();
            String lang = de.omegazirkel.risingworld.OZTools.getPlayerLanguage(player);
            player.sendTextMessage(t.get("tc.msg.plugin.welcome", lang)
                    .replace("PH_PLUGIN_NAME", getDescription("name"))
                    .replace("PH_PLUGIN_CMD", pluginCMD)
                    .replace("PH_PLUGIN_VERSION", getDescription("version")));
        }
    }

    public void onPlayerDeathEvent(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        preparePrisonerRespawn(player, event.getDeathPosition());
        Vector3i chunkPos = player.getChunkPosition();
        eventLogger().debug("Player " + player.getName() + " died. Current chunk position: "
                + chunkPos.toString());
        chunkClaimUtil.leaveChunk(player, chunkPos);
    }

    private void preparePrisonerRespawn(Player player, Vector3f deathPosition) {
        if (player == null || deathPosition == null || !isPrisonerInCurrentArea(player)) return;
        Vector3f primary = player.getSpawnPosition(SpawnPointType.Primary);
        Vector3f secondary = player.getSpawnPosition(SpawnPointType.Secondary);
        prisonerRespawns.put(player.getDbID(), new PrisonerRespawn(copy(primary), copy(secondary)));
        Vector3f temporary = copy(deathPosition);
        player.setSpawnPoint(SpawnPointType.Primary, temporary, Quaternion.IDENTITY, "Prison death");
        player.setSpawnPoint(SpawnPointType.Secondary, temporary, Quaternion.IDENTITY, "Prison death");
    }

    private void restorePrisonerSpawns(Player player) {
        if (player == null) return;
        PrisonerRespawn previous = prisonerRespawns.remove(player.getDbID());
        if (previous == null) return;
        if (previous.primary() != null) player.setSpawnPoint(SpawnPointType.Primary, previous.primary(), Quaternion.IDENTITY, "Primary spawn");
        if (previous.secondary() != null) player.setSpawnPoint(SpawnPointType.Secondary, previous.secondary(), Quaternion.IDENTITY, "Secondary spawn");
    }

    private boolean isPrisonerInCurrentArea(Player player) {
        Area area = player.getCurrentArea();
        Map<Integer, String> permissions = area == null ? null : area.getAllPlayerPermissions();
        return permissions != null && s.prisonerAreaPermission.equals(permissions.get(player.getDbID()));
    }

    private static Vector3f copy(Vector3f value) {
        return value == null ? null : new Vector3f(value.x, value.y, value.z);
    }

    private record PrisonerRespawn(Vector3f primary, Vector3f secondary) { }

    public void ensureDefaultPermissionFiles() {
        String[] files = {
                "ozlc-owner.json",
                "ozlc-landlord.json",
                "ozlc-tenant.json",
                "ozlc-friend.json",
                "ozlc-guest.json",
                "ozlc-resident.json",
                "ozlc-prisoner.json",
                "ozlc-exiled.json",
                "ozlc-special-rest.json",
                "ozlc-special-pvp.json",
                "ozlc-special-static.json",
                "ozlc-special-trap.json",
                "ozlc-special-renew.json",
                "ozlc-special-city-core.json",
                "ozlc-special-city-leasehold.json",
                "ozlc-special.json"
        };

        PermissionFileUtil fileUtil = new PermissionFileUtil(this);
        if (fileUtil.copyPermissionFiles(false, files)) {
            Server.sendInputCommand("reloadpermissions");
            logger().info("Permission files reloaded.");
        } else {
            logger().warn("No permission files were copied, skipping reload.");
        }

    }

    public void onPlayerToggleInventoryEvent(PlayerToggleInventoryEvent event) {
        if (chunkInfoManager != null) {
            chunkInfoManager.onPlayerToggleInventoryEvent(event);
        }
    }

}
