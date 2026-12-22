# History / Changelog / Commitlog

<https://www.conventionalcommits.org/en/v1.0.0/>

## [0.27.0] - 2026-12-22

Toggle your own claims, other claims and administrative zones separately on OZ Map. Administrators can see owners, active tenants and sale prices on other claims.

Requires Rising World 0.9.4.5 and OZ Tools 0.42.0 or later. OZ Map is optional.

## [0.26.1] - 2026-12-19

- The lower-left HUD stays in place when switching tools and building blocks. Zone icons stack on the left, leaving space for the native location name and tool hints.
- Requires Rising World 0.9.4.5 and OZ Tools 0.38.2.

## [0.26.0] - 2026-12-18

- A compact HUD above the health bar shows zone details, zone icons and optional times. The claim countdown stays visible with timers disabled.
- The HUD and radial menu show the effective claim price. With landPriceIncludeBaseClaimsFree enabled, included normal chunks now waive the entire price including cluster surcharges. This also applies per added expansion chunk. Additional chunks cost the full price when capacity permits.
- Requires Rising World 0.9.4.5 and OZ Tools 0.38.0.

## [0.25.1] - 2026-12-18

- Claim boundaries, overlaps and teleport destinations now use greater precision at large positive and negative coordinates.
- Requires Rising World 0.9.4.5 and OZ Tools 0.37.0.

## [0.25.0] - 2026-12-13

- Choose who receives public claim announcements and land release notifications with `claimChatNotifications` (ON, ADMINS or OFF). Direct feedback and event delivery are unchanged.

## [0.24.4] - 2026-12-11 | OZ UI theme support

- Apply the active OZ Tools UI theme to claim information, the time indicator and Land Claim management interfaces. Older Tools versions retain the previous colors.

## [0.24.3] - 2026-12-08 | Renew zone and Shop reload fixes

- Defer automatic renewals until the target chunks are loaded while allowing other ready zones to proceed.
- Add a confirmed admin action to resume all paused renew zones in the current world.
- Retry extra claim capacity offer registration when OZ Shop is still starting after a plugin reload.

## [0.24.2] - 2026-12-04 | Localized action tooltips

- Add German and English tooltips to city pagination, renew-zone actions and administrator cleanup controls.

## [0.24.1] - 2026-12-01 | Rising World 0.9.4

- Build for Rising World Plugin API 0.9.4.
- Align claim availability and purchase checks and exclude temporary Stargate horizon sensors from occupancy.
- Reset fully contained three-dimensional chunk parts in renew zones, including the standard area edge inset. Partial or interrupted runs remain paused for administrator review.
- Report Land Claim frame visibility to Admin Utils so satellite captures avoid active overlays.

## [0.24.0] - 2026-11-28 | OZ Events integration

- Claim, cleanup and renewal events are available through OZ Events with per-event controls. Previous Discord event channel settings are ignored.
- Requires OZ Tools 0.31.0 or later. OZ Events is optional.

## [0.23.1] - 2026-11-27 | OZ Land Claim city lease recovery

- City lease confirmation checks current terms and journals payment before assigning the area. Stale confirmations report that the plot is occupied. The native confirmation includes daily rent and currency.
- Claim shutdown reports cache write failures. Packaged permission templates use the shared Tools copier and preserve local files by default.
- Keep correlated lease and Wallet journal records when reviewing rollback.

Requires OZ Tools 0.30.0.

## [0.22.2] - 2026-10-15 | Discord event threads

- feat: Route claim and cleanup Discord events into configurable threads, preserving image attachments.
- ui: group all Discord channel and thread settings and translate the new controls in German and English.

## [0.22.1] - 2026-10-13 | Bounded claim wait times

- fix: bound each time-based claim wait to configurable minimum and maximum multiples of the base time, including area expansions.

## [0.22.0] - 2026-10-06 | Native zone naming

- change: ask for a zone name in a native dialog before creating player claims, unclaimed rentals, or special zones, and use native dialogs for renaming.
- fix: title the native name dialog for the selected claim, purchase, rental, or special-zone action.
- build: move the plugin baseline to Java 25 and refresh the bundled PluginAPI 0.9.3.2 JAR.

## [0.21.3] - 2026-09-30 | Offline owner claim release

- fix: clear claims for offline owners during administrative area release without dereferencing an online Player.

## [0.21.2] - 2026-09-25 | Localized claim mode

- fix: provide direct localized labels for all claim-mode choices in the admin selection grid.

## [0.21.1] - 2026-09-25 | Claim menu actions

- fix: execute each Land Claim dialog action once even when its delayed close callback fires more than once; this prevents duplicate renames and expansions.
- change: require OZ Tools 0.26.2 for single-dispatch radial-menu selections.

## [0.21.0] - 2026-09-23 | JSON-only settings runtime

- change: use world-scoped JSON settings only; transfer legacy Properties values manually.

## [0.20.0] - 2026-09-23 | Renew management and rental purchase

- feat: add administration of renew zones, including individual and bulk
  actions, plus a scheduler enable gate that preserves due timestamps.
- feat: add persistent player and unclaimed-claim rental purchase, daily Wallet
  settlement, tenant and landlord permission groups, and safe eviction after a
  failed payment.
- change: route administrative claim removal through the automatic-cleanup
  safety path and require OZ Tools 0.25.0 for the player-transfer capability.

## [0.19.5] - 2026-09-19 | Automatic property-safe claim cleanup

- change: automatic inactive-claim removal now clears unresolved hosts first, then returns resources by Mail or recycles their value to the former owner or world treasury before removing the claim.
- change: add optional `discord.channelId.cleanupEvent` for automatic claim-cleanup logs.

## [0.19.3] - 2026-09-18 | Release pipeline compatibility

- fix: install PluginAPI 0.9.3.2 in release validation and publishing workflows.

## [0.19.2] - 2026-09-18 | Prisoner claim respawn

- fix: players explicitly assigned the configured prisoner permission in their current claim respawn at their death position once, then regain their previous spawn points.

## [0.19.1] - 2026-09-15 | Bridge boundaries

- fix: route Shop price lookup and extra-claim offer registration through the LandClaim Shop bridge; route legacy Wallet calls through WalletBridge.

## [0.19.0] - 2026-09-15 | Property clearance

- feat: add opt-in property clearance with anchored-area previews, disposal, safe material mail, and configurable Shop-price recycling.
- feat: let administrators clear every claim free of charge, including unresolved placed objects, while recycling to the claim owner.

## [0.18.3] - 2026-09-11 | Plugin-setting localization

- fix: localize the player-map export setting in German and English.

## [0.18.2] - 2026-09-09 | Default permission profiles

- fix: correct the bundled permission defaults for NPC editing, mount access, and object or vehicle use.

## [0.18.1] - 2026-09-08 | Existing player history

- fix: initialize a player's map bitmap from their existing chunkData visits on first login.

## [0.18.0] - 2026-09-08 | Player map history

- feat: record player visited chunks as compact sector bitmaps and expose an opt-in, paginated native player-map export for Manager.
- change: require OZ Tools 0.24.1 for authenticated Manager route access.

## [0.17.0] - 2026-09-05 | Native claim exports

- feat: expose opt-in native claim-sale and renew-zone exports for Manager integration.
- change: migrate Claim settings and translations to JSON while keeping existing claim data and configuration compatible.

## [0.16.2] - 2026-08-12 | Claim time feedback

- fix: render the remaining claim time in every insufficient-time claim response.

## [0.16.1] - 2026-08-10 | Expansion with owned chunks

- fix: count and charge only newly acquired perimeter chunks when merging an expansion with adjacent chunks already owned by the player.

## [0.16.0] - 2026-08-08 | Included land-price claims

- feat: optionally waive the base land price for claims inside a player's included normal-claim limit while retaining cluster surcharges.

## [0.15.2] - 2026-08-07 | Expansion pricing

- fix: charge the persisted claim owner for land-price expansions and exclude already-owned perimeter chunks
- fix: keep special-zone expansion confirmations free in land-price mode

## [0.15.1] - 2026-08-06 | Claim dialogs and audit entries

- fix: wrap city and leasehold deletion dialogs, highlight leasehold names, and show deletion errors natively
- fix: make special-zone admin expansions free in land-pricing mode and shorten the paid expansion label
- fix: localize extra-claim purchase confirmation and include the buyer in land-purchase audit entries
- fix: use Wallet's configured audit language for city and world-account transaction reasons

## [0.15.0] - 2026-08-05 | Claim modes and cities

- feat: add global time-based, administrative, land-pricing, and city claim modes
- feat: add persisted 26-neighbor geometric land prices with Wallet world-account settlement
- feat: add city cores, city treasuries, private city claims, leasehold purchase/rent/rent-to-own, daily billing, and fallback notices
- feat: add city and leasehold administration overlays, search/pagination, generated icons, and permission baselines
- change: update the shared OZ Tools dependency to version 0.23.11
- fix: pass the Wallet default currency for land, expansion, and city transfers
- fix: restore city-core creation and show the city-only claim hint before Wallet availability errors
- fix: localize and regroup mode-specific admin settings with a claim-mode dropdown
- fix: show paid claim and expansion wording, prices, currencies, and a distinct sale-withdraw action
- fix: let admins split and expand player claims in administrative mode while enforcing the owner's persisted claim limit

> Corrects the semantic version of the already published `0.14.2` build; its feature set is superseded by this minor release.

## [0.14.1] - 2026-07-26 | Stable claim-information overlay

- fix: stabilize the upper claim-information overlay with targeted event refreshes, idempotent visibility changes, and isolated per-player timer failures

## [0.14.0] - 2026-07-25 | Configurable area-frame visibility

- feat: add a persisted per-player area-frame chunk radius with a default of 15 chunks
- perf: replace coarse sector visibility transitions with bounded chunk intersection and differential frame updates

## [0.13.9] - 2026-07-24 | Shared runtime bridges

- refactor: use the synchronized optional Discord bridge for configured bot-language messages
- refactor: keep the plugin entry point limited to lifecycle wiring and event delegation
- change: update the shared OZ Tools dependency to version 0.23.8

## [0.13.8] - 2026-07-24 | Dialog button interaction

- fix: restore clickable dimensions for land-claim dialog footer buttons
- change: update the shared OZ Tools dependency to version 0.23.7

## [0.13.6] - 2026-07-21 | Standalone Discord bridge

- fix: remove the Discord Connect build dependency while preserving optional bridge behavior
- change: update the shared OZ Tools dependency to version 0.23.1

## [0.13.5] - 2026-07-20 | Shared claim administration

- refactor: move claim cleanup administration to the shared tabbed overlay layout

## [0.13.4] - 2026-07-20 | Advanced button controls

- change: use the stable shared OZ button controls in claim and administration overlays

## [0.13.3] - 2026-07-20 | Settings completion

- change: Discord announcements use their configured channel IDs directly
- feat: expose decimal claim timing and sale settings in the admin UI

## [0.13.2] - 2026-07-20 | Update metadata

- change: publish the canonical GitHub release source for OZ Tools update management

## [0.13.1] - 2026-07-17 | Localized economy integration

- feat: expose localized Shop offer data through the updated Wallet integration

## [0.13.0] - 2026-07-15 | Special-zone visibility controls

- feat: add per-zone frame visibility controls for neutral, static, PvP, rest, trap, and renew areas
- feat: keep the frame of a player's current special zone visible and allow an explicit administrator override
- fix: refresh special-zone frames when settings change and when players enter or leave an area

## [0.12.1] - 2026-07-14 | Icon set and renew-zone stability

- change: use shared OZTools ownership for debug and tools menu icons
- change: rename LandClaim icon keys to their final semantic names
- change: regenerate all Classic Land Claim icons with brighter fills and high-contrast navy contours for dark in-game backgrounds
- fix: process due renew zones one at a time and delay subsequent resets based on the number of reset chunk columns

## [0.12.0] - 2026-07-06 | Renew zones

- feat: add configurable renew zones with persisted interval, hourly reset scheduler, announcements, Discord logging, and manager map export metadata
- fix: start the renew-zone hourly scheduler after the first player joins a server session to avoid pre-world-load reset checks
- feat: add route-ready active claim-sale export DTOs, service, and exposure setting for manager bridges

## [0.11.2] - 2026-06-13 | Permission UI and claim icon

- refactor: align area permissions with the shared plugin overlay layout
- fix: move area owner status to the footer and use the inherited top-right close button
- fix: improve special-area name contrast on the dark chunk-info overlay
- fix: use the available owned-claim icon for the extra-claim Shop offer

## [0.11.1] - 2026-06-11 | Restore deleted icon

- fix: restore deleted icon

## [0.11.0] - 2026-06-10 | Static area support and new icons

- feat: new special area "static" added, like "visitors only" area
- change: exchanged all flat icons with AI created icons to align with other plugins

## [0.10.0] - 2026-06-08 | Shortcut visibility and shutdown cleanup

- feat: add LandClaim player shortcut visibility setting for `/ozt` and inventory shortcuts
- change: remove obsolete shared escape-close registrations pending future API support
- change: close LandClaim SQLite connection on plugin shutdown

## [0.9.0] - 2026-05-26 | Claim economy and shared indicators

- feat: add a shared Tools indicator for active claim-sale areas
- feat: limit area-frame rendering to the current and neighboring sectors when sector/chunk coordinates are safely derivable
- feat: refresh LandClaim area frames when players enter a new sector
- feat: add LandClaim radial Info/Status menu action with the shared Tools info icon
- feat: add shared Tools Info/Status panel content for LandClaim and route `/lc status` to it
- feat: complete grouped admin settings metadata and i18n labels for LandClaim settings
- refactor: keep LandClaim settings reload logging on the main `OZ.LandClaim` logger only
- feat: add optional Wallet/Shop economy integration detection for claim economy work
- feat: persist purchased extra-claim capacity and include it in player claim limits
- feat: register an extra-claim capacity Shop offer with per-player linear pricing
- feat: add additive claim-sale listing persistence with active, withdrawn, and sold status tracking
- feat: add owner radial actions to list an owned area for sale or withdraw its active sale listing
- feat: show listed-for-sale areas to buyers and add a buyer radial entry for the upcoming purchase flow
- feat: implement Wallet-backed claim purchases with ownership transfer, permission reset, seller credit, and rollback handling
- feat: show listed-for-sale areas with configurable sale frame colors
- docs: document claim economy settings, install scope, and automatic migration behavior

## [0.8.0] - 2026-05-18 | Player data tab and claim visibility refresh

- feat: add a special properties tab to admin cleanup for non-claim server areas
- fix: shorten admin cleanup owner rows without narrowing the table
- fix: restore colored one-line plugin welcome message
- feat: add admin claim cleanup overlay with owner and area cleanup tabs
- fix: rename and tighten the admin property management UI, action colors, table labels, and teleport targets
- feat: add optional delayed auto-removal for claims owned by inactive players
- fix: show the selected player name in the fixed permission dropdown and increase its height so all options fit
- fix: align the area permission overlay frame with wallet styling, reduce the permission table height, and keep permission dropdowns above table rows
- fix: anchor permission dropdowns at a fixed scroll-independent Y position so they no longer drift down after scrolling
- fix: align confirm and text-input dialogs with the LandClaim panel styling
- feat: restyle the current-chunk overlay as a top-screen permission-style panel with area names and inventory-open hiding
- fix: make the current-chunk overlay more compact and move it closer to the top edge
- build: require OZTools `0.18.0`
- feat: show persisted player visibility and overlay settings in the shared player plugin data tab
- fix: persist shared player plugin settings changes through the same PlayerSettings table as the radial visibility menu
- fix: refresh existing visible area frames when a claimed area is expanded

## [0.7.3] - 2026-05-10 | PluginAPI alignment and area workaround cleanup

- build: align bundled PluginAPI jar and Maven dependency version
- refactor: remove obsolete area update and direct SQL workarounds

## [0.7.2] - 2026-03-13 | Fix special areas and expanding areas

- fix: special zones are marked as owned for admins (they must not)
  - existing areas will be cleaned when expanded again.
- fix: expanding an area is not returning to the expand menu again (player.getCurrentArea()=null)

## [0.7.1] - 2026-03-11 | Patch release

- fix: admins can create special zones again even when no current area exists in the selected chunk

## [0.7.0] - 2026-03-11 | Area permission activity list

- docs: standardize agent prompts, PR checklist, and runtime smoke-test guidance
- build: add API verification helper and stricter CI/release validation flow
- feat: include recently online players in the area permission list via configurable Players-DB lookup
- feat: show online or offline status in the area permission table
- build: package only `README.md` and `HISTORY.md` into release artifacts

- refactor: used `player.getCurrentArea();` where possible [0.6.1]
  - this will reduce Server.getAllAreas calls
- fix: impossible to claim because `null` area results in false for singleChunkCheck [0.6.2]
- fix: wrong area used for claim method (`null` area from `uiPlayer.getCurrentArea();`)

BREAKING: this release requires OZTools `>= 0.17.0`

## [0.6.0] - 2026-02-05 | Moved utility methods to OZTools

- refactor: ChunkClaimUtil internally using `OZTools.AreaUtils`
  - `chunksToArea` redirected to `AreaUtils.chunksToArea`
  - `isAreaIntersecting` redirected to `AreaUtils.isAreaIntersecting`
  - `getVirtualAreaFromChunkVector` redirected to `AreaUtils.getVirtualAreaFromChunkVector`
  - this is done because these methods can now be used in other plugins
- refactor: changed default permissions [0.5.2]
  - ozlc-owner.general.editnpc is now `true`
  - ozlc-resident.general.editnpc is now `true`
  - ozlc-prisoner.general_ridemounts is now `false`
- fix: no db entry was created for new chunks [0.5.2]
- fix: cache was cleared before indexing [0.5.1]

BREAKING: due to refactoring it is mandatory to install OZTools `>= 0.16.0`

## [0.5.0] - 2026-01-27 | Database interface refactoring

- refactor: now using new database interface from OZTools with caching
  - to prevent sql exceptions due to closed statements for example
- fix: rs / result = null error message.
- fix: expand areas with negative x/z
- fix: prevent expand area to claim special areas

## [0.4.0] - 2026-01-05 | Player plugin settings implemented

- feat: player plugin settings implemented
- fix: botLang is null when Discord Connect is not found [0.3.1]

## [0.3.0] - 2025-12-28 | Changed Consumer to Callback

[BREAKING]

- build: needs OZ Tools v0.13.0+
- refactor: added PermissionOverlay (fixes issue with permission selector stay open)
- refactor: replaced Consumer with Callback (java -> rw api)

## [0.2.0] - 2025-12-24 | Persisting settings to SQLite

- feat: settings are now persisted to SQLite [0.2.0]
- feat: player gets message if area is renamed [0.1.4]
- refactor: now `/lc` opens the menu too (instead of doing nothing) [0.1.2]
- refactor: default area permissions adjusted [0.1.4]
- refactor: moved area3d methods to dedicated class [0.1.5]
- fix: missing translation for changing player permissions of a zone [0.1.1]
- fix: expanding area did not take origin permisssions into account [0.1.3]
- fix: Dropdown z-index issue workaround in PermissionPanel [0.1.3]
- fix: rename area now using direct SQL to Area db [0.1.5]
- fix: default-permissions in permissions panel from other area types are hidden now [0.1.5]
- fix: use `area.setName` before `Server.addArea`, `area.setPlayerPermission` after [0.1.5]
- fix: some more possible null pointer exceptions with area names [0.1.5]
- fix: if x or z were negative area was miscalculated [0.1.6]
- fix: possible null pointer exceptions [0.1.7]

## [0.1.0] - 2025-12-18 | Initial release
## Unreleased
- Show owners, active tenants and sale prices to admins on the Other claims layer.
- Show personal, foreign and administrative claims as optional layers on OZ Map.

- fix: charge the private-claim owner for land-price expansion even when an administrator performs it
- fix: size long confirmation labels, including paid expansion, to their text
- fix: keep special-zone expansion confirmations free in land-price mode
