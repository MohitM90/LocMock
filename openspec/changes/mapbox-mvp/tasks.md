# Tasks

## 1. Feasibility spike

- [x] 1.1 Build a throwaway foreground service of type `location` that reads extras and verify on an Android 14+ device or emulator that `adb shell am start-foreground-service ... --ed srcLat .. --ed srcLng ..` can start it and deliver the extras while the app was never in the foreground; if blocked, verify the fallbacks from design.md (deviceidle temp allowlist, then `specialUse`) and record the chosen approach in design.md

## 2. Build setup and shared foundations

- [x] 2.1 Split `:app` into the library module `:app:shell` (`MainActivity`, manifest, theme, default backup rules, shared resources) and the application module `:app:mapbox` (`@HiltAndroidApp` application class, application ID `de.mohit.locmock.mapbox`, app name, launcher icon), let the application convention plugin apply versioning, release signing, and an APK name with the module name to every application module, and verify `gradlew.bat :app:mapbox:assembleDebug` produces `LocMock-Mapbox-debug-*.apk` and the reports and CI use plain build type names again
- [x] 2.2 Create the modules from design.md decision 1 (`:feature:*`, `:core:simulation`, `:core:map:api`, `:core:map:mapbox`, `:data:*`), wire the shared ones into `:app:shell` and `:app:shell` plus the Mapbox modules into `:app:mapbox`, and verify `gradlew.bat assembleDebug` succeeds
- [x] 2.3 Add the Mapbox Maven repository restricted to `com.mapbox.*` groups and the Mapbox Maps SDK (with Compose extension), Room, Navigation 3 (runtime, UI, ViewModel decorator), Lifecycle service and Splashscreen to `libs.versions.toml`, and verify the build resolves them without credentials
- [x] 2.4 Rework the network client in `:core:common` (remove browser headers and the cookie jar, no HTTP cache, debug-only `BASIC` logging with `access_token`, `key` and `token` redacted, connect/read/call timeouts with an 8 s call timeout), adjust `RetrofitModuleTest` and remove `CookieJarTest`, and verify `gradlew.bat :core:common:test` passes including a test that a logged URL contains no token
- [x] 2.5 Add `GeoPoint` to `:core:common` (`geo` package) with KDoc and verify unit tests cover coordinate range validation
- [x] 2.6 Update AGENTS.md (module table, architecture section: `:feature:*`/`:core:*`/`:data:*`, API and implementation split, models owned by their modules, `:app:shell` with one application module per map provider, Navigation 3), add the MIT `LICENSE`, and add a README section on the provider apps and the Mapbox token requirement; verify `gradlew.bat :app:mapbox:licenseReleaseReport` still runs

## 3. Routing API and saved simulations (`:data:routing:api`, `:data:simulations`)

- [x] 3.1 Add `TravelMode`, `Route`, `RoutingError` and the `RoutingRepository` interface to `:data:routing:api` with KDoc, and verify the module compiles
- [x] 3.2 Add `SimulationDefinition` (optional target, waypoints only with a target), `RepeatMode` and `SpeedMultiplier` (steps 0.25x to 16x) to `:data:simulations`, and verify unit tests cover the faster and slower steps and their bounds and the rejection of waypoints without a target
- [x] 3.3 Implement the Room database (`SimulationEntity` with nullable target, `WaypointEntity`, unique normalized name, cascade delete) with an internal local data source and `SimulationRepository` (save, rename, duplicate with a unique copy name, delete, find by id or name ignoring case, observe ordered by last modified), and verify repository unit tests cover name uniqueness ignoring case and whitespace, blank names, the naming of duplicates, and round-tripping a static location

## 4. Settings and setup data (`:data:settings`, `:data:setup`)

- [x] 4.1 Implement `SettingsRepository` on DataStore with the ADB interface toggle defaulting to enabled, and verify a unit test for the default and the toggle
- [x] 4.2 Implement `SetupRepository` with internal data sources for the common checks (precise location, notifications on API 33+, mock location app op, developer options) combined with the multibound `SetupRequirement` set, and verify unit tests cover complete, revoked, empty-provider-set, and missing-provider-requirement states

## 5. Mock location injection (`:data:mock-location`)

- [x] 5.1 Implement the internal `MockLocationDataSource` (stale provider removal, `gps` and `network` plus `fused` where supported, complete `Location` fields, removal on stop, `SecurityException` mapped to `MockPermissionMissing`) and `MockLocationRepository`, and verify unit tests with a mocked `LocationManager` cover add, publish, cleanup, and the permission failure

## 6. Simulation engine and session (`:core:simulation`)

- [x] 6.1 Implement the route math (cumulative distance table, position and bearing interpolation, reversal) and verify unit tests cover interpolation within and at segment boundaries, bearings, and zero-length segments
- [x] 6.2 Implement `SimulationEngine` with an injected `TimeSource`, the 1 s tick, driving speeds per segment with the average-speed fallback, walking at 5 km/h, multiplier changes without jumps, pause and resume, holding the destination, loop and back-and-forth, and the stationary mode for static locations (speed 0, speed commands not applicable), and verify each route-simulation spec scenario with `runTest` unit tests
- [x] 6.3 Implement `SimulationService` (route computed at start only when a target is set, typed failures, last-failure record, single active session where starting replaces the running one, publishing through `MockLocationRepository`, stop on `MockPermissionMissing`, `StateFlow<SimulationState>`), and verify unit tests cover replacing a running simulation, a static location starting without a routing call, a start failing on a routing error, and stopping on a lost mock permission

## 7. Map API and Mapbox implementations

- [x] 7.1 Add the `MapContent` contract with its marker, polyline, position and camera models to `:core:map:api` with KDoc, and verify the module compiles
- [x] 7.2 Implement `:data:mapbox-token` (DataStore storage, `pk.` prefix check, validation through `tokens/v2`, `MapboxOptions.accessToken` kept in sync) and exclude the token file in the `backup_rules.xml` and `data_extraction_rules.xml` of `:app:mapbox`, and verify unit tests cover `sk.` and malformed rejection, valid, invalid, and network-error outcomes
- [x] 7.3 Implement the Mapbox `RoutingRepository` in `:data:routing:mapbox` (driving and walking profiles, polyline6, speed annotations, mapping to `Route` and typed errors, `maxPoints = 25`), and verify unit tests with recorded JSON fixtures cover success, missing speed annotations, `NoRoute`, `401`, and network errors
- [x] 7.4 Implement the Mapbox `MapContent` in `:core:map:mapbox` (markers, route line, simulated position, long-press and marker tap events, camera fit, visible logo and attribution), and verify the module compiles without warnings; the manual device check that markers, the route, and the attribution render is part of 10.2, because the editor is the first screen that shows the map
- [x] 7.5 Implement `:feature:mapbox-setup` (token onboarding screen with a link to the Mapbox account and paste support, settings section with masked token, replace, and remove, with their ViewModels), and verify ViewModel unit tests plus a Compose UI instrumented test of the token onboarding using a mocked repository

## 8. App shell, navigation, and common onboarding

- [x] 8.1 Implement `:feature:onboarding` (precise location with a permanently-denied fallback to app settings, notifications on API 33+, developer options guidance, mock location app selection with re-check on resume) with its `NavKey`s and entry registration, and verify ViewModel unit tests plus a Compose UI instrumented test of step progression
- [x] 8.2 Implement the Navigation 3 shell in `:app:shell` (back stack, entry registration of all features with navigation callbacks, the `ProviderOnboarding` extension point, ViewModel entry decorator, splash-screen start-up gate building the initial back stack from `SetupRepository`), and verify on a device that a revoked permission, mock location app, or token leads back to the right step
- [x] 8.3 Implement the provider wiring in `:app:mapbox` (`SetupRequirement`, `ProviderOnboarding`, `ProviderSettingsSection`, `RoutingRepository` and `MapContent` bindings, and calling `MapboxTokenRepository.initialize()` before the start-up gate opens and showing an error instead of opening it when `initialize()` fails; the `ProviderCommandHandler` follows in 11.3), and verify `gradlew.bat :app:mapbox:assembleDebug` succeeds and onboarding shows the token step after the common steps

## 9. Simulation list (`:feature:simulations`)

- [ ] 9.1 Implement the list screen and ViewModel (empty state, ordering, running indicator, create, open, start from the list, rename, duplicate, delete with confirmation) with its `NavKey` and entry registration, and verify ViewModel unit tests for each action and a Compose UI instrumented test of the empty state and delete confirmation

## 10. Map editor (`:feature:editor`)

- [ ] 10.1 Implement the editor ViewModel (in-memory draft, the long-press sequence source, target, then previous target to waypoint, point limit from `maxPoints`, marker removal with the promotion rules from design.md, static-location state, travel mode, debounced route recomputation, typed routing error messages, multiplier and repeat mode, save with name validation, unsaved-changes detection, start from the draft), and verify unit tests cover each route-planning scenario
- [ ] 10.2 Implement the editor screen with `MapContent`, the current-location control, the route summary (distance and duration) or static-location hint, the playback controls hidden for static locations, and the save and discard dialogs, with its `NavKey` (optional simulation id) and entry registration, and verify a Compose UI instrumented test of the unsaved-changes dialog using a fake `MapContent`, and verify manually on a device with the Mapbox app that markers (a distinct shape per type), the route, the simulated position, and the Mapbox logo and attribution render

## 11. Foreground service, notification, and ADB (`:feature:remote-control`)

- [ ] 11.1 Implement `SimulationForegroundService` (type `location`, internal hosting vs. external start with interface check, setup check, extras parsing for saved simulations by name or id, source/target coordinates and source-only static locations, replacement on repeated starts, stop when the session ends, error notification and last-failure recording, cleanup in `onDestroy`) using the approach chosen in 1.1, and verify unit tests for extras parsing and on a device that each start path behaves as specified
- [ ] 11.2 Implement the ongoing notification (name, state, multiplier, pause or resume, slower, faster, stop; only stop for a static location; tap opens the app; updates at most once per second) and verify on a device that each action changes the simulation
- [ ] 11.3 Implement `ControlReceiver` (stop, pause, resume, faster, slower, status with last failure, explicit component, result codes and texts from design.md, not-applicable handling for static locations, toggle check, `ProviderCommandHandler` map with `goAsync`) and the Mapbox `SET_TOKEN` handler in `:app:mapbox`, and verify unit tests cover each command's success and rejection paths
- [ ] 11.4 Write `docs/adb.md` with every way to start a simulation through the service (saved by name or id, source and target, source only, overrides), every broadcast command with its parameters, an example, and the result codes, link it from the README, and verify every documented invocation on a device

## 12. Settings (`:feature:settings`)

- [ ] 12.1 Implement the settings screen with the ADB interface toggle and the optional `ProviderSettingsSection`, with its `NavKey` and entry registration, and verify a ViewModel unit test for the toggle and manually that disabling it rejects ADB commands and that the Mapbox token section appears

## 13. Integration checks

- [ ] 13.1 On a device without Google Play Services (for example an AOSP emulator image), complete onboarding, create and save a driving simulation, a walking simulation, and a static location, run each, and verify another app receives the mocked positions, that faster, slower, and pause work from the notification, and that stopping restores real locations
- [ ] 13.2 Run the automation flow from `docs/adb.md` end to end with the app never opened (set the token, start a saved simulation by name, start with source and target, start with a single coordinate, replace a running simulation, status, stop, and a failing start with an unknown name) and verify each result matches the documentation
- [ ] 13.3 Run `gradlew.bat test lintRelease jacocoAggregatedReportRelease` and verify all pass, then confirm with `gradlew.bat :app:mapbox:dependencies --configuration releaseRuntimeClasspath` that no `com.google.android.gms` artifact is present
