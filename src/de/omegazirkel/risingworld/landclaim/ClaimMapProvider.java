package de.omegazirkel.risingworld.landclaim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.omegazirkel.risingworld.LandClaim;
import de.omegazirkel.risingworld.landclaim.db.ClaimSaleListing;
import de.omegazirkel.risingworld.landclaim.db.LeaseholdRecord;
import de.omegazirkel.risingworld.tools.I18n;
import de.omegazirkel.risingworld.tools.bridge.MapLayers;
import de.omegazirkel.risingworld.tools.bridge.MapLayers.*;
import net.risingworld.api.Plugin;
import net.risingworld.api.Server;
import net.risingworld.api.objects.Player;
import net.risingworld.api.utils.Vector3i;

/** Read-only projection. Map calls this on the game thread for each enabled layer. */
public final class ClaimMapProvider implements Provider {
    private final I18n language;
    private final PluginSettings settings = PluginSettings.getInstance();

    private ClaimMapProvider(I18n language) {
        this.language = language;
    }

    public static AutoCloseable register(Plugin owner, I18n language) {
        return MapLayers.register(owner, "land-claim", new ClaimMapProvider(language));
    }

    private String text(Player viewer, String key) {
        return language.get("tc.claimmap." + key, viewer);
    }

    @Override public List<Layer> layers(Player viewer) {
        return List.of(new Layer("own", text(viewer, "own"), Visibility.ALWAYS_VISIBLE),
                new Layer("foreign", text(viewer, "foreign"), Visibility.EXPLORED_ONLY),
                new Layer("admin", text(viewer, "admin"), Visibility.EXPLORED_ONLY));
    }

    static String type(String permission, PluginSettings s) {
        if (permission == null || permission.isBlank()) return null;
        if (permission.equals(s.defaultAreaPermission)) return "claim";
        if (permission.equals(s.specialAreaPermission)) return "special";
        if (permission.equals(s.specialRestAreaPermission)) return "rest";
        if (permission.equals(s.specialStaticAreaPermission)) return "static";
        if (permission.equals(s.specialPvPAreaPermission)) return "pvp";
        if (permission.equals(s.specialTrapAreaPermission)) return "trap";
        if (permission.equals(s.specialRenewAreaPermission)) return "renew";
        if (permission.equals(s.specialCityCorePermission)) return "city";
        if (permission.equals(s.specialCityLeaseholdPermission)) return "leasehold";
        return null;
    }

    static String layer(String type, boolean own, boolean occupied) {
        if ("claim".equals(type) || ("leasehold".equals(type) && occupied))
            return own ? "own" : "foreign";
        return "admin";
    }

    // Adjacent chunks in one native area form one rectangle, even across Y levels.
    static Geometry geometry(Vector3i a, Vector3i b, Viewport view) {
        if (a == null || b == null) return null;
        double left = Math.min(a.x, b.x) * 32d, south = Math.min(a.z, b.z) * 32d;
        double right = Math.max(a.x, b.x) * 32d + 32, north = Math.max(a.z, b.z) * 32d + 32;
        if (right <= view.minX() || left >= view.maxX() || north <= view.minZ() || south >= view.maxZ())
            return null;
        return a.x == b.x && a.z == b.z ? new Chunk(a.x, a.z) : new Rectangle(left, south, right, north);
    }

    static String tooltip(String title, boolean visible, String name) {
        if (!visible || name == null || name.isBlank()) return title;
        return title + "\n" + plain(name);
    }

    static String plain(String name) {
        return name.replace('<', '‹').replace('>', '›').replace('\n', ' ').replace('\r', ' ');
    }

    private Map<Long, ClaimSaleListing> listings() {
        var sales = LandClaim.claimSaleListingService();
        var economy = LandClaim.economyIntegration();
        if (sales == null || !ClaimModePolicy.salesAvailable(settings.allowClaimSale,
                economy != null && economy.hasSystemAccountApi())) return Map.of();
        Map<Long, ClaimSaleListing> byArea = new HashMap<>();
        for (var sale : sales.listActiveListings()) byArea.putIfAbsent(sale.areaId(), sale);
        return byArea;
    }

    @Override public List<Element> elements(Player viewer, String requested, Viewport view) {
        var areas = Server.getAllAreas();
        if (areas == null) return List.of();
        var result = new ArrayList<Element>();
        var here = viewer.getChunkPosition();
        Map<Long, ClaimSaleListing> sales = null;
        boolean admin = viewer.isAdmin();
        ClaimMapDetails details = null;
        for (var area : areas) {
            if (area == null || !area.isValid() || area.getID() <= 0 || ClaimAreaOverlap.isEventSensor(area)) continue;
            String permission = area.getDefaultPermission();
            String type = type(permission, settings);
            if (type == null) continue;
            Geometry shape = geometry(area.getStartChunkPosition(), area.getEndChunkPosition(), view);
            if (shape == null) continue;

            LeaseholdRecord lease = null;
            boolean own = false, occupied = false;
            if ("claim".equals(type)) {
                if ("admin".equals(requested)) continue;
                own = ClaimViewer.owns(viewer, area);
            } else {
                if (!"leasehold".equals(type) && !"admin".equals(requested)) continue;
                if (!Area3DUtils.specialAreaVisibleTo(viewer, here, area)) continue;
                if ("leasehold".equals(type)) {
                    var cities = LandClaim.cityService();
                    lease = cities == null ? null : cities.findLeasehold(area.getID()).orElse(null);
                    occupied = lease != null && lease.occupied();
                    own = occupied && lease.ownerDbId() == viewer.getDbID();
                }
            }
            if (!layer(type, own, occupied).equals(requested)) continue;
            if ("claim".equals(type) && sales == null) sales = listings();
            var listing = "claim".equals(type) && sales != null ? sales.get(area.getID()) : null;
            boolean listed = listing != null;
            int rgba = switch (type) {
                case "city" -> settings.cityCoreFrameColor.toIntRGBA();
                case "leasehold" -> (occupied ? settings.cityLeaseholdOccupiedFrameColor
                        : settings.cityLeaseholdAvailableFrameColor).toIntRGBA();
                default -> Area3DUtils.playerOrZoneColors(permission, own, listed).frame().toIntRGBA();
            };
            String title = text(viewer, listed ? "sale" : "claim".equals(type) ? requested : type);
            boolean named = area.isNameVisible() || admin;
            String tooltip = tooltip(title, named, named ? area.getName() : null);
            if (ClaimMapDetails.allowed(admin, requested)) {
                if (details == null) details = new ClaimMapDetails(key -> text(viewer, key));
                tooltip = details.append(tooltip, area, lease, listing);
            }
            result.add(new Element(Long.toString(area.getID()), shape, (rgba & 0xFFFFFF00) | 0x60,
                    null, tooltip, false));
        }
        result.sort(Comparator.comparing(Element::id));
        return result;
    }
}
