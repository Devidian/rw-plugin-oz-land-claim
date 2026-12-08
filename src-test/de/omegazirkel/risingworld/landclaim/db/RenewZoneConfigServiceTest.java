package de.omegazirkel.risingworld.landclaim.db;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;

import org.junit.Test;

public class RenewZoneConfigServiceTest {

    @Test
    public void savesAndUpdatesRenewZoneConfig() throws Exception {
        try (Connection connection = database()) {
            RenewZoneConfigService service = new RenewZoneConfigService(connection, "world");

            RenewZoneConfig created = service.save(42L, 12, 1000L);
            RenewZoneConfig updated = service.save(42L, 24, 2000L);

            assertEquals(42L, created.areaId());
            assertEquals(12, created.intervalHours());
            assertEquals(1000L, created.lastResetAt());
            assertEquals(24, updated.intervalHours());
            assertEquals(2000L, updated.lastResetAt());
            assertEquals(1, service.list().size());
        }
    }

    @Test
    public void listsDueRenewZones() throws Exception {
        try (Connection connection = database()) {
            RenewZoneConfigService service = new RenewZoneConfigService(connection, "world");
            service.save(1L, 1, 0L);
            service.save(2L, 2, 1L);
            service.save(3L, 2, 7_200_001L);

            List<RenewZoneConfig> due = service.dueAt(7_200_001L);

            assertEquals(2, due.size());
            assertEquals(1L, due.get(0).areaId());
            assertEquals(2L, due.get(1).areaId());
        }
    }

    @Test
    public void isolatesConfigsByWorld() throws Exception {
        try (Connection connection = database()) {
            RenewZoneConfigService world = new RenewZoneConfigService(connection, "world");
            RenewZoneConfigService otherWorld = new RenewZoneConfigService(connection, "other-world");

            world.save(42L, 12, 1000L);
            otherWorld.save(42L, 48, 4000L);

            assertEquals(12, world.find(42L).orElseThrow().intervalHours());
            assertEquals(48, otherWorld.find(42L).orElseThrow().intervalHours());
            assertTrue(world.delete(42L));
            assertFalse(world.find(42L).isPresent());
            assertTrue(otherWorld.find(42L).isPresent());
        }
    }

    @Test
    public void updatesAllIntervalsOnlyInCurrentWorldAndPreservesDueTime() throws Exception {
        try (Connection connection = database()) {
            RenewZoneConfigService world = new RenewZoneConfigService(connection, "world");
            RenewZoneConfigService otherWorld = new RenewZoneConfigService(connection, "other-world");
            world.save(1L, 12, 1_000L);
            world.save(2L, 24, 2_000L);
            otherWorld.save(1L, 48, 3_000L);

            assertEquals(2, world.updateAllIntervals(6));
            assertEquals(6, world.find(1L).orElseThrow().intervalHours());
            assertEquals(2_000L, world.find(2L).orElseThrow().lastResetAt());
            assertEquals(48, otherWorld.find(1L).orElseThrow().intervalHours());
        }
    }

    @Test
    public void interruptedResetRequiresReviewAcrossServiceRestart() throws Exception {
        try (Connection connection = database()) {
            RenewZoneConfigService service = new RenewZoneConfigService(connection, "world");
            service.save(42L, 1, 0L);
            assertTrue(service.beginReset(42L));
            assertFalse(service.beginReset(42L));

            RenewZoneConfigService restarted = new RenewZoneConfigService(connection, "world");
            assertTrue(restarted.requiresReview(42L));
            assertTrue(restarted.dueAt(10_000_000L).isEmpty());
            assertTrue(restarted.clearReview(42L));
            assertEquals(1, restarted.dueAt(10_000_000L).size());
        }
    }

    @Test
    public void resumesConfiguredZonesOnlyInCurrentWorldWithoutChangingTheirSchedule() throws Exception {
        try (Connection connection = database()) {
            RenewZoneConfigService world = new RenewZoneConfigService(connection, "world");
            RenewZoneConfigService otherWorld = new RenewZoneConfigService(connection, "other-world");
            world.save(42L, 1, 1_000L);
            world.save(43L, 2, 2_000L);
            otherWorld.save(42L, 1, 3_000L);
            assertTrue(world.beginReset(42L));
            assertTrue(world.beginReset(43L));
            assertTrue(otherWorld.beginReset(42L));
            assertTrue(world.dueAt(3_601_000L).isEmpty());

            assertEquals(2, world.clearAllReviews());
            assertEquals(List.of(new RenewZoneConfig(42L, 1, 1_000L)), world.dueAt(3_601_000L));
            assertEquals(new RenewZoneConfig(43L, 2, 2_000L), world.find(43L).orElseThrow());
            assertTrue(otherWorld.requiresReview(42L));
            assertEquals(0, world.clearAllReviews());
        }
    }

    private static Connection database() throws Exception {
        return DriverManager.getConnection("jdbc:sqlite::memory:");
    }
}
