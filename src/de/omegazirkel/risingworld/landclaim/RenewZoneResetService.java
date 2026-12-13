package de.omegazirkel.risingworld.landclaim;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import de.omegazirkel.risingworld.LandClaim;
import de.omegazirkel.risingworld.landclaim.db.RenewZoneConfig;
import de.omegazirkel.risingworld.landclaim.db.RenewZoneConfigService;
import de.omegazirkel.risingworld.tools.I18n;
import net.risingworld.api.Server;
import net.risingworld.api.World;
import net.risingworld.api.objects.Area;
import net.risingworld.api.objects.Player;
import net.risingworld.api.objects.world.Chunk;
import net.risingworld.api.utils.Utils.ChunkUtils;
import net.risingworld.api.utils.Vector3i;
import net.risingworld.api.utils.Vector3f;

public class RenewZoneResetService {

    // OZ Tools' AreaUtils.chunksToArea leaves this gap to prevent adjacent claims from overlapping.
    private static final float CHUNK_AREA_EDGE_INSET = 0.01f;
    private static final RenewZoneResetResult NO_RESET = new RenewZoneResetResult(0, 0, 0, 0, 0);
    private static final RenewZoneResetResult WAITING_FOR_CHUNKS = new RenewZoneResetResult(0, 0, 0, 0, 1);

    private final RenewZoneConfigService configService;
    private final PluginSettings settings;

    public RenewZoneResetService(RenewZoneConfigService configService, PluginSettings settings) {
        this.configService = configService;
        this.settings = settings;
    }

    public synchronized RenewZoneResetResult resetNextDueZone(long nowMs) {
        if (configService == null) {
            return NO_RESET;
        }
        RenewZoneResetResult result = NO_RESET;
        for (RenewZoneConfig config : configService.dueAt(nowMs)) {
            result = reset(config, nowMs);
            if (result.zonesWaitingForChunks() == 0) {
                return result;
            }
        }
        return result;
    }

    public synchronized RenewZoneResetResult resetArea(long areaId, long nowMs) {
        if (configService == null) return NO_RESET;
        RenewZoneConfig config = configService.find(areaId).orElse(null);
        return config == null ? NO_RESET : reset(config, nowMs);
    }

    public synchronized RenewZoneResetResult resetAll(long nowMs) {
        if (configService == null) return NO_RESET;
        int checked = 0, reset = 0, chunks = 0, stale = 0, waiting = 0;
        for (RenewZoneConfig config : configService.list()) {
            RenewZoneResetResult result = reset(config, nowMs);
            checked += result.zonesChecked(); reset += result.zonesReset();
            chunks += result.chunksReset(); stale += result.staleConfigsRemoved();
            waiting += result.zonesWaitingForChunks();
        }
        return new RenewZoneResetResult(checked, reset, chunks, stale, waiting);
    }

    public synchronized int resumeAll() {
        return configService == null ? -1 : configService.clearAllReviews();
    }

    private RenewZoneResetResult reset(RenewZoneConfig config, long nowMs) {
        Area area = Server.getArea(config.areaId());
        if (area == null || !settings.specialRenewAreaPermission.equals(area.getDefaultPermission())) {
            boolean removed = configService.delete(config.areaId());
            if (removed) {
                Area3DUtils.updateAreaFramesForAllPlayers();
            }
            return new RenewZoneResetResult(1, 0, 0, removed ? 1 : 0);
        }
        if (configService.requiresReview(config.areaId())) {
            LandClaim.logger().warn("Renew zone #" + config.areaId() + " requires review or could not be guarded; reset skipped");
            return new RenewZoneResetResult(1, 0, 0, 0);
        }
        ResetPlan plan;
        try {
            Vector3i partSize = new Vector3i(ChunkUtils.CHUNK_SIZE_X, ChunkUtils.CHUNK_SIZE_Y, ChunkUtils.CHUNK_SIZE_Z);
            plan = planReset(area.getStartPosition(), area.getEndPosition(),
                    area.getStartChunkPosition(), area.getEndChunkPosition(), partSize);
            if (!plan.allChunksLoaded(RenewZoneResetService::isChunkLoaded)) {
                return WAITING_FOR_CHUNKS;
            }
        } catch (RuntimeException ex) {
            configService.beginReset(config.areaId());
            return interrupted(config.areaId(), ex);
        }
        if (!configService.beginReset(config.areaId())) {
            LandClaim.logger().warn("Renew zone #" + config.areaId() + " could not be guarded; reset skipped");
            return new RenewZoneResetResult(1, 0, 0, 0);
        }
        ResetParts result;
        try {
            result = resetAreaParts(area.getID(), plan);
        } catch (RuntimeException ex) {
            return interrupted(config.areaId(), ex);
        }
        if (result.skipped() > 0 || result.failed() > 0) {
            LandClaim.logger().warn("Renew zone #" + config.areaId() + " reset incomplete: "
                    + result.reset() + " parts reset, " + result.skipped() + " boundary parts skipped, "
                    + result.failed() + " failed. Automatic renewal is paused pending review.");
            notifyIncomplete(config.areaId());
            return new RenewZoneResetResult(1, 0, result.reset(), 0);
        }
        if (!configService.markReset(config.areaId(), nowMs) || !configService.clearReview(config.areaId())) {
            LandClaim.logger().error("Renew zone #" + config.areaId() + " reset completed but scheduling state could not be saved; review required");
            return new RenewZoneResetResult(1, 0, result.reset(), 0);
        }
        LandClaim.logger().info("Renew zone reset completed for area " + areaName(area)
                + " (#" + area.getID() + "), reset chunk parts: " + result.reset());
        announceReset(area, result.reset());
        Area3DUtils.updateAreaFramesForAllPlayers();
        return new RenewZoneResetResult(1, 1, result.reset(), 0);
    }

    private RenewZoneResetResult interrupted(long areaId, RuntimeException error) {
        LandClaim.logger().error("Renew zone #" + areaId
                + " reset interrupted; automatic renewal is paused pending review: " + error);
        notifyIncomplete(areaId);
        return new RenewZoneResetResult(1, 0, 0, 0);
    }

    private void notifyIncomplete(long areaId) {
        for (Player player : Server.getAllPlayers()) {
            if (player.isAdmin()) {
                player.sendTextMessage(I18n.getInstance(LandClaim.name).get("tc.renew.zone.management.incomplete", player)
                        .replace("PH_AREA_ID", String.valueOf(areaId)));
            }
        }
    }

    static ResetPlan planReset(Vector3f start, Vector3f end, Vector3i first, Vector3i last, Vector3i partSize) {
        List<Vector3i> parts = new ArrayList<>();
        List<Vector3i> boundary = new ArrayList<>();
        for (long x = Math.min(first.x, last.x); x <= Math.max(first.x, last.x); x++) {
            for (long y = Math.min(first.y, last.y); y <= Math.max(first.y, last.y); y++) {
                for (long z = Math.min(first.z, last.z); z <= Math.max(first.z, last.z); z++) {
                    Vector3i chunk = new Vector3i((int) x, (int) y, (int) z);
                    if (!overlaps(start, end, chunk, partSize)) {
                        continue;
                    }
                    (fullyContained(start, end, chunk, partSize) ? parts : boundary).add(chunk);
                }
            }
        }
        return new ResetPlan(parts, boundary);
    }

    private static boolean isChunkLoaded(Vector3i part) {
        Chunk chunk = World.getChunk(part.x, part.z);
        return chunk != null && chunk.isValid();
    }

    private ResetParts resetAreaParts(long areaId, ResetPlan plan) {
        for (Vector3i chunk : plan.boundary()) {
            LandClaim.logger().warn("Renew zone #" + areaId + " skipped boundary chunk part " + chunk);
        }
        int reset = 0;
        int failed = 0;
        for (Vector3i chunk : plan.parts()) {
            if (World.resetChunkPart(chunk.x, chunk.y, chunk.z)) {
                reset++;
            } else {
                failed++;
                LandClaim.logger().warn("Renew zone #" + areaId + " failed to reset chunk part " + chunk);
            }
        }
        if (plan.parts().isEmpty() && plan.boundary().isEmpty()) {
            LandClaim.logger().warn("Renew zone #" + areaId + " has no resettable volume");
            failed++;
        }
        return new ResetParts(reset, plan.boundary().size(), failed);
    }

    record ResetPlan(List<Vector3i> parts, List<Vector3i> boundary) {
        boolean allChunksLoaded(Predicate<Vector3i> loaded) {
            return parts.stream().allMatch(loaded);
        }
    }

    private static boolean overlaps(Vector3f start, Vector3f end, Vector3i chunk, Vector3i size) {
        return overlapsAxis(start.x, end.x, chunk.x, size.x)
                && overlapsAxis(start.y, end.y, chunk.y, size.y)
                && overlapsAxis(start.z, end.z, chunk.z, size.z);
    }

    private static boolean overlapsAxis(float start, float end, int chunk, int size) {
        return Math.min(start, end) < ((double) chunk + 1) * size
                && Math.max(start, end) > (double) chunk * size;
    }

    static boolean fullyContained(Vector3f start, Vector3f end, Vector3i chunk, Vector3i size) {
        return containsAxis(start.x, end.x, chunk.x, size.x)
                && containsAxis(start.y, end.y, chunk.y, size.y)
                && containsAxis(start.z, end.z, chunk.z, size.z);
    }

    private static boolean containsAxis(float start, float end, int chunk, int size) {
        float lowerBound = (float) ((double) chunk * size);
        float upperBound = (float) (((double) chunk + 1) * size);
        return Float.isFinite(start) && Float.isFinite(end)
                && Math.min(start, end) <= lowerBound + CHUNK_AREA_EDGE_INSET
                && Math.max(start, end) >= upperBound - CHUNK_AREA_EDGE_INSET;
    }

    private record ResetParts(int reset, int skipped, int failed) { }

    private void announceReset(Area area, int resetCount) {
        I18n t = I18n.getInstance(LandClaim.name);
        settings.eventLogs.publish("renew.zone.reset", () -> de.omegazirkel.risingworld.tools.bridge.AuditEvent.create(null,
                de.omegazirkel.risingworld.tools.bridge.EventMessage.localized(t, "tc.discord.renew.zone.reset", java.util.Map.of(
                        "PH_AREA_NAME", "Area", "PH_AREA_ID", String.valueOf(area.getID()),
                        "PH_RESET_COUNT", String.valueOf(resetCount))),
                "renew.zone.reset", "oz-land-claim", "cleanup"));

        String target = settings.renewZoneResetAnnouncementTarget == null
                ? "none"
                : settings.renewZoneResetAnnouncementTarget.trim().toLowerCase();
        if (!target.equals("all") && !target.equals("admins")) {
            return;
        }
        ClaimChatNotifications audience = settings.claimChatNotifications;
        if (target.equals("admins") && audience == ClaimChatNotifications.ON) {
            audience = ClaimChatNotifications.ADMINS;
        }
        audience.send(null, recipient -> t.get("tc.announcement.renew.zone.reset", recipient)
                .replace("PH_AREA_NAME", areaName(area))
                .replace("PH_RESET_COUNT", String.valueOf(resetCount)));
    }

    private String areaName(Area area) {
        return area.getName() == null || area.getName().isBlank() ? "Area #" + area.getID() : area.getName();
    }

    public record RenewZoneResetResult(
            int zonesChecked,
            int zonesReset,
            int chunksReset,
            int staleConfigsRemoved,
            int zonesWaitingForChunks) {
        public RenewZoneResetResult(int zonesChecked, int zonesReset, int chunksReset, int staleConfigsRemoved) {
            this(zonesChecked, zonesReset, chunksReset, staleConfigsRemoved, 0);
        }
    }
}
