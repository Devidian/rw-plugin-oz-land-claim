package de.omegazirkel.risingworld.landclaim;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.IntFunction;

import de.omegazirkel.risingworld.LandClaim;
import de.omegazirkel.risingworld.landclaim.db.ClaimSaleListing;
import de.omegazirkel.risingworld.landclaim.db.LeaseholdRecord;
import net.risingworld.api.Server;
import net.risingworld.api.objects.Area;

/** Admin-only, scoped to one foreign-layer query. Never retain player data across refreshes. */
final class ClaimMapDetails {
    record Parties(int owner, int tenant) {}

    private final Map<Long, Parties> rentals = new HashMap<>();
    private final Map<Integer, String> names = new HashMap<>();
    private final Function<String, String> text;
    private final String currency;

    static boolean allowed(boolean admin, String layer) {
        return admin && "foreign".equals(layer);
    }

    ClaimMapDetails(Function<String, String> text) {
        this.text = text;
        var economy = LandClaim.economyIntegration();
        currency = economy == null ? "" : economy.defaultCurrencyIdentifier();
        var leases = LandClaim.playerLeaseService();
        if (leases != null) {
            for (var lease : leases.occupied())
                if (lease.occupied()) rentals.put(lease.areaId(), new Parties(lease.landlordDbId(), lease.tenantDbId()));
        }
        var world = LandClaim.unclaimedLeaseService();
        if (world != null) {
            for (var lease : world.active()) rentals.put(lease.areaId(), new Parties(0, lease.tenantDbId()));
        }
    }

    String append(String base, Area area, LeaseholdRecord city, ClaimSaleListing listing) {
        Parties parties = city == null ? rentals.get(area.getID()) : cityParties(city);
        if (parties == null) parties = new Parties(owner(area.getAllPlayerPermissions()), 0);
        Long price = listing != null && listing.isActive() ? listing.price() : null;
        return format(base, parties, price, currency, text,
                id -> names.computeIfAbsent(id, key -> Server.getLastKnownPlayerName(key.intValue())));
    }

    static Parties cityParties(LeaseholdRecord lease) {
        if (!lease.occupied()) return new Parties(0, 0);
        return lease.rented() ? new Parties(0, lease.ownerDbId()) : new Parties(lease.ownerDbId(), 0);
    }

    static int owner(Map<Integer, String> permissions) {
        if (permissions == null) return 0;
        var settings = PluginSettings.getInstance();
        int owner = 0;
        for (var entry : permissions.entrySet()) {
            if (settings.ownerAreaPermission.equals(entry.getValue())
                    || settings.landlordAreaPermission.equals(entry.getValue())) {
                if (owner != 0) return 0;
                owner = entry.getKey();
            }
        }
        return owner;
    }

    static String format(String base, Parties parties, Long price, String currency,
            Function<String, String> text, IntFunction<String> names) {
        var result = new StringBuilder(base);
        if (parties.owner() > 0) line(result, text.apply("owner"), names.apply(parties.owner()));
        if (parties.tenant() > 0) line(result, text.apply("tenant"), names.apply(parties.tenant()));
        if (price != null && price >= 0)
            line(result, text.apply("price"), price + (currency == null || currency.isBlank() ? "" : " " + currency));
        return result.toString();
    }

    private static void line(StringBuilder result, String label, String value) {
        if (value != null && !value.isBlank())
            result.append('\n').append(label).append(": ").append(ClaimMapProvider.plain(value));
    }
}
