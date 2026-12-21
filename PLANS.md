# PLANS.md

- [M5 · Map layers accepted on Development](docs/archive/2026-12-21-map-m5.md)
- [x] Development player accepted fixed zone HUD placement and the left indicator column on 2026-12-19.

- [x] Bound time-based claim and expansion waits with configurable factors and targeted tests.
- [ ] Validate the next-300926 change on Development with a controlled player check.

Planning is stored in repository-local docs.

- Active implementation tasks: [docs/active/](docs/active/)
- Roadmaps and larger plans: [docs/roadmaps/](docs/roadmaps/)
- Completed phase summaries: [docs/phase-archive.md](docs/phase-archive.md)
- Planning and documentation standards: [docs/policies/repository-policy.md](docs/policies/repository-policy.md)

Every implementation plan must include objective, ownership, dependencies, risks, validation strategy, affected repositories/plugins, rollback considerations, and a markdown checkbox checklist.

## Player erasure

- [x] Add local deletion of player claim indexes, map visits, and purchased claim capacity.
- [x] Convert owned native areas to special zones without deleting other player permissions.
- [ ] Remove or anonymize the player's sale, lease, city, notification, and economy links; then connect an idempotent coordinator.
- [ ] Validate native area conversion and claim access on Development with a backup and rollback point.

The conversion uses the configured special-zone permission. Area changes are native game state; the Java suite validates compilation only, so a runtime check is required before enabling player deletion.

Discord event thread routing is installed on Development. A controlled Discord event test and the separately authorized release remain open. Configuration is documented in README.md.

## Claim availability

- [x] Align the claim menu and overlay with whole-chunk intersection checks.
- [ ] Verify claiming on Development near existing zones and Stargate horizons.

## Renew zone reset safety

- [x] Limit resets to contained chunk parts, account for the standard Land Claim edge inset, and persist a review guard for incomplete runs.
- [x] Defer zones with unloaded target chunks to the next timer tick and let ready zones proceed. Add a confirmed bulk resume action scoped to the current world.
- [x] Verify bulk resume and the button layout on Development. On 2026-12-08, the review flag for the overdue Banditenlager (#8800482) cleared without moving its scheduled time. At 11:00 CET, the automatic run reset all four chunk parts and advanced the next due time to 14:00 CET.
- [ ] Validate boundary, vertical and adjacent preservation on a backed-up Development world.
- [ ] Observe a due zone with confirmed unloaded chunks waiting across timer ticks. Verify a second loaded zone can renew, then load the first zone and confirm it renews. The Banditenlager run completed at the first hourly check, so the logs do not establish that it waited.

The change is local to OZ Land Claim and uses the existing Rising World 0.9.4 API and review table. For rollback, restore the previous plugin JAR and preserve the current zone database. Restoring the previous behavior reintroduces the risk of pausing unloaded zones.

## Maintenance

- [x] Confirm one successful extra-claim offer registration after automatic Development reload with Shop starting first.
- [x] Confirm the extra-claim offer registers after a Development reload where Shop starts after Land Claim. On 2026-12-08, the initial call hit an uninitialized Shop service and the retry registered the offer after both plugins enabled.

City lease confirmation checks stored terms and journals payment before assigning ownership. Shutdown reports failed final claim-cache writes.

- [x] Verify the two-player city lease confirmation on V80 Development.
- [x] Verify the native occupied-plot dialog on Development.
- [x] Verify native city rent prompt wording on Development.
- [ ] Verify native city rent cancellation and acceptance separately on Development.
- [x] Verify the active City Management expansion on V80 Development and remove the unused radial expansion handler.

- [x] Verify compact HUD readability and included claim display on Development.
