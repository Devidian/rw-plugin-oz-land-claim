# Claim acquisition, protection and area permissions
<!-- codemap-id: rw-plugin-oz-land-claim/claims -->

## Responsibility

Claim acquisition, protection and area permissions. Claim records and permission behavior belong to Land Claim. Verify protection event paths and claim boundaries in source.

## Source and tests
- [Map provider](../../src/de/omegazirkel/risingworld/landclaim/ClaimMapProvider.java) projects native claim footprints using [viewer roles](../../src/de/omegazirkel/risingworld/landclaim/ClaimViewer.java) and [frame rules](../../src/de/omegazirkel/risingworld/landclaim/Area3DUtils.java). [Tests](../../src-test/de/omegazirkel/risingworld/landclaim/ClaimMapProviderTest.java) check roles, visibility and coordinates.
- [Claim tooltip details](../../src/de/omegazirkel/risingworld/landclaim/ClaimMapDetails.java) resolves admin-only names and prices per foreign-layer query. [Tests](../../src-test/de/omegazirkel/risingworld/landclaim/ClaimMapDetailsTest.java) check access, rental roles and missing names.

- [ChunkInfoController](../../src/de/omegazirkel/risingworld/landclaim/ui/ChunkInfoController.java) uses ChunkClaimUtil for effective prices, limits and waits. [ChunkInfoOverlay](../../src/de/omegazirkel/risingworld/landclaim/ui/ChunkInfoOverlay.java) provides the optional Tools zone indicator host above native bars. It reserves the native location line and exposes `tools.ui.zoneIndicatorColumn` for vertical icons.

- [`LandClaimRuntime`](../../src/de/omegazirkel/risingworld/LandClaimRuntime.java)
- [`ChunkClaimUtil`](../../src/de/omegazirkel/risingworld/landclaim/ChunkClaimUtil.java) checks whole-chunk intersections, excluding explicitly marked Stargate horizon sensors. [`ClaimAreaOverlap`](../../src/de/omegazirkel/risingworld/landclaim/ClaimAreaOverlap.java) provides the guarded area and current-player lookup.
- [`SatelliteFrameStatus`](../../src/de/omegazirkel/risingworld/landclaim/SatelliteFrameStatus.java) exposes a versioned per-player frame status to optional satellite capture consumers.
- [`ClaimModePolicy`](../../src/de/omegazirkel/risingworld/landclaim/ClaimModePolicy.java)
- [`ClaimChatNotifications`](../../src/de/omegazirkel/risingworld/landclaim/ClaimChatNotifications.java) applies the configured audience to public claim chat and the land release HUD announcement. Actor feedback, renewal failures and structured event publication have independent paths.
- [`LandClaimChunkStore`](../../src/de/omegazirkel/risingworld/landclaim/db/LandClaimChunkStore.java)
- [`AreaPermissionPanel`](../../src/de/omegazirkel/risingworld/landclaim/ui/AreaPermissionPanel.java)
- [`PermissionFileUtil`](../../src/de/omegazirkel/risingworld/landclaim/PermissionFileUtil.java) delegates copying to Tools. Land Claim owns the packaged templates and selects which files to install.

- [`RenewZoneResetService`](../../src/de/omegazirkel/risingworld/landclaim/RenewZoneResetService.java) resets fully contained three-dimensional chunk parts and accepts the 0.01-unit inset used by shared area creation. It checks that every target chunk is loaded before setting the review guard. The scheduler retries unloaded zones on the next timer tick, and the guard pauses incomplete or interrupted runs.
- [`RenewZoneConfigService`](../../src/de/omegazirkel/risingworld/landclaim/db/RenewZoneConfigService.java) owns zone scheduling and review guards per world. [`RenewZoneManagementPanel`](../../src/de/omegazirkel/risingworld/landclaim/ui/RenewZoneManagementPanel.java) can resume paused zones individually or in bulk.

## Dependencies

- `rw-plugin-oz-stargate/presentation` — optional named, minimum-priority horizon sensors are excluded from claim occupancy. [Evidence](../../src/de/omegazirkel/risingworld/landclaim/ClaimAreaOverlap.java)

- `rw-plugin-oz-tools/shared-api` — shared area permission template copying. [Evidence](../../src/de/omegazirkel/risingworld/landclaim/PermissionFileUtil.java)

## See also

See the [repository index](../README.md) for lifecycle, build and cross-repository dependencies.
