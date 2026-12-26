# Design

## Context

LocMock is a scaffold. It has `:app`, `:core:common` (Hilt modules, `Logger`, Retrofit and OkHttp, dispatcher qualifiers), `:core:framework` (`LogcatSink`), `:core:ui` (theme), and convention plugins in `build-logic`. It sets minSdk 28 and targetSdk 37, and has no product flavors yet. Requirements are in the specs of this change. Motivation and scope are in proposal.md.

Constraints that shape the design:
- Future provider apps must not leak dependencies into each other. In particular, nothing outside the Google app may depend on Google Play Services.
- The shared `OkHttpClient` in `RetrofitModule` is left over from the project the scaffold came from. It logs full request bodies and URLs, sends browser-impersonation headers, and uses a cookie jar. Mapbox puts the access token in the query string, so the client must change before any Mapbox call goes through it.
- Nothing returned by a Mapbox API is persisted.
- The module structure follows the Android modularization guide (https://developer.android.com/topic/modularization/patterns):
  - data modules are organized per domain and expose repositories while keeping their data sources `internal`;
  - feature modules depend on data modules;
  - the app module owns the root navigation and mediates between features (here the shared `:app:shell`);
  - variable parts are split into an API module and implementation modules.

## Goals / Non-Goals

**Goals:**
- Keep the simulation engine, injection, service, ADB interface, storage, and common onboarding independent of any map provider.
- Put everything provider-specific in implementation modules that only the provider's application module references.
- Make the simulation engine testable without Android, using an injectable clock.

**Non-Goals:**
- Turn-by-turn navigation, offline maps, and route caching.
- Supporting more than one simulation at a time.
- Authenticating ADB callers. The interface toggle is the only protection; see Risks.

## Decisions

### 1. Module layout

```
:app:mapbox  (application, de.mohit.locmock.mapbox; later :app:google, :app:osm)
 |  @HiltAndroidApp application class, app name and icon, Hilt bindings and
 |  Nav3 entries that adapt the Mapbox modules to the shared extension points
 |
 |-- :app:shell                 (library) MainActivity, Navigation 3 back stack,
 |                              start-up gate, shared manifest and resources;
 |                              mediates between features
 |-- :feature:mapbox-setup      token onboarding and token settings section   (mapbox)
 |-- :core:map:mapbox           Mapbox map implementation                     (mapbox)
 |-- :data:routing:mapbox       Mapbox Directions API                         (mapbox)
 +-- :data:mapbox-token         token storage and validation                  (mapbox)

:app:shell
 |-- :feature:onboarding        common onboarding steps
 |-- :feature:simulations       simulation list
 |-- :feature:editor            map editor
 |-- :feature:settings          settings with a slot for the provider section
 |-- :feature:remote-control    foreground service, notification, ADB receiver
 |
 |-- :core:simulation           simulation engine and session (shared runtime behavior)
 |-- :core:map:api              map composable contract and its models
 |-- :core:common  :core:framework  :core:ui   (existing)
 |
 |-- :data:simulations          saved simulations (Room)
 |-- :data:settings             app settings (DataStore)
 |-- :data:setup                device setup checks plus provider requirements
 |-- :data:mock-location        LocationManager test providers
 +-- :data:routing:api          routing contract and models
```

Dependency direction:

```
:feature:*  -->  :core:simulation  -->  :data:simulations  -->  :data:routing:api
                       |                                              |
                       +-->  :data:mock-location                      v
                       +-->  :data:routing:api  ----------------> :core:common
```

- `:app:mapbox` depends on `:app:shell` and on the Mapbox modules (`:feature:mapbox-setup`, `:core:map:mapbox`, `:data:routing:mapbox`, `:data:mapbox-token`). No other module depends on the Mapbox modules. A new provider adds its own implementation modules and its own application module (for example `:app:google`).
- The Mapbox modules never depend on the shared feature modules or on `:app:shell`. The shared modules expose extension points (see 2), and `:app:mapbox` binds the Mapbox implementations to them. This keeps the application module as the only place that knows both sides. A missing binding fails that application module's build.
- Data sources are `internal` to their data module; repositories are the public API, as the guide requires.
- `:core:simulation` is shared runtime behavior used by `:feature:simulations`, `:feature:editor`, and `:feature:remote-control`, so it cannot live in one feature.
  - *Alternative:* a `:feature:simulation:api` and `:feature:simulation:impl` split, as Now in Android does. Rejected as less clear for logic that has no UI.
- `:app:shell` is an Android library with what used to be `:app`: `MainActivity`, the Navigation 3 shell and start-up gate, the shared manifest entries (activity, service, receiver, permissions), the theme, the default backup rules (an application module can override them), and shared resources. Its manifest is merged into every application module.
- Each application module sets its own application ID (`de.mohit.locmock.mapbox`), app name, and `@HiltAndroidApp` application class. The application convention plugin applies versioning, release signing, and the license report to every application module. There are no product flavors, so every module has only the `debug` and `release` variants, and the aggregated coverage, SonarQube, and lint tasks use plain build type names.
  - *Alternative:* a `provider` product flavor dimension in a single `:app`. Rejected because:
    - every report and CI task has to know the flavored variant names;
    - flavor source sets are only compiled for the selected variant, so contracts between `src/main` and `src/<flavor>` are not checked for every provider and the IDE indexes only the active flavor;
    - isolation depends on using the right `<flavor>Implementation` configuration instead of on the module graph.
  - *Alternative:* product flavors in every module. Rejected because every module would need the flavor dimension, and accidentally adding a provider dependency to a shared source set becomes easy.

### 2. Models and extension points, by owner

Models live in the module that owns the concept; there is no shared model module.

| Type | Owner | Notes |
|---|---|---|
| `GeoPoint` | `:core:common` (`geo` package) | A platform-independent primitive used by every layer. Any higher owner would create a dependency cycle. |
| `TravelMode`, `Route`, `RoutingError`, `RoutingRepository` | `:data:routing:api` | `Route` is a polyline plus a speed in m/s for each segment, the total distance, and the duration. Errors are typed (`NoRoute`, `Network`, `Unauthorized`, `Provider`). The repository also exposes `maxPoints`. |
| `SimulationDefinition`, `RepeatMode`, `SpeedMultiplier`, `SimulationRepository` | `:data:simulations` | A definition has an optional id (`null` for unsaved and ad-hoc simulations), a source, and an optional target. Waypoints require a target; without a target the definition is a static location. `:data:simulations` depends on `:data:routing:api` only for `TravelMode`. |
| `SetupState`, `SetupRequirement`, `SetupRepository` | `:data:setup` | `SetupRequirement` is the extension point: each provider app contributes requirements through a Hilt `@Multibinds` set, which is empty for provider apps without setup. |
| `SimulationState`, `SimulationService` | `:core:simulation` | |
| `MapContent`, markers, camera | `:core:map:api` | |
| `ProviderCommandHandler` | `:feature:remote-control` | Extension point for provider-specific ADB commands (multibound map from action to handler). |
| `ProviderSettingsSection` | `:feature:settings` | Extension point for a composable settings section (nullable binding: each provider app provides `ProviderSettingsSection?`, `null` if it has none). |
| `ProviderOnboarding` | `:app:shell` | Extension point for the provider's onboarding: the `NavKey` of its first step and a function that registers its Nav3 entries. Every application module binds it; a provider app without setup steps binds one without entries. |

`:core:simulation` accepts a complete `SimulationDefinition` and never reads storage. Callers resolve saved simulations through `SimulationRepository` first: the list, the editor, and the ADB receiver when started by name or ID. This keeps the engine independent of Room.

### 3. Navigation 3

- The keys of each feature's destinations are `@Serializable` `NavKey`s in that feature module. Each feature also exposes an `EntryProviderScope` extension that registers its entries, taking navigation callbacks as parameters (for example `onOpenSimulation(id)`).
- `:app:shell` holds the back stack through `rememberNavBackStack` and calls each feature's registration with lambdas that push or pop keys. Features never reference each other, which follows the guide's mediator pattern. Only IDs travel between destinations, never objects.
- The provider's onboarding entries are registered through the `ProviderOnboarding` binding, which `MainActivity` in `:app:shell` injects. `:app:mapbox` binds it to the token onboarding of `:feature:mapbox-setup`.
- Start-up gate: before the first frame is drawn, the splash screen keeps itself on screen until `SetupRepository` has produced its first state. `:app:shell` then builds the initial back stack from that state: common onboarding, provider onboarding, or the list.
- ViewModels are scoped to their entries with the Navigation 3 ViewModel decorator and are obtained with `hiltViewModel()`.

### 4. Network client (`:core:common`)

- The existing `RetrofitModule` is reworked:
  - the browser-impersonation headers and the cookie jar (`CookieJarModule`, `CookieJar`) are removed;
  - no HTTP cache is installed, so no API response is written to disk;
  - logging is enabled only in debug builds, at the `BASIC` level, and an interceptor redacts the query parameters `access_token`, `key`, and `token`;
  - the client gets connect, read, and call timeouts, with an 8 s call timeout. That keeps the ADB set-token command within the broadcast time limit.
- The existing tests are adjusted to match.
- Modules that call an API derive their own Retrofit instance from the shared one with `newBuilder().baseUrl(...)`. `:data:routing:mapbox` and `:data:mapbox-token` both use `https://api.mapbox.com/`.

### 5. Mapbox implementation

- **Maps (`:core:map:mapbox`):** Mapbox Maps SDK with its Compose extension, from the Mapbox Maven repository. The repository is limited to `com.mapbox.*` through `content { includeGroupByRegex(...) }`, and no download credentials are needed. The `MapContent` implementation is stateless: it renders markers, the route polyline, and the simulated position, applies camera instructions, reports long-press and marker-tap events, and keeps the Mapbox logo and attribution visible.
- **Routing (`:data:routing:mapbox`):** Directions API v5. Profiles `mapbox/driving` and `mapbox/walking`, `geometries=polyline6`, `overview=full`, `annotations=speed,distance`. `maxPoints` is 25, Mapbox's coordinate limit. Driving uses the speed annotation per segment and falls back to the leg's distance divided by its duration. The `mapbox/driving-traffic` profile is deliberately not used, so routes do not depend on live traffic. The token is read from `MapboxTokenRepository`.
- **Token (`:data:mapbox-token`):**
  - Storage: DataStore Preferences, excluded from backup and device transfer in the `backup_rules.xml` and `data_extraction_rules.xml` of `:app:mapbox`, which override the shell's defaults.
  - Validation: the `pk.` prefix is checked first; then `GET tokens/v2?access_token=...`, where a response with `code == "TokenValid"` means the token is valid.
  - The repository sets `MapboxOptions.accessToken` on one serialized path: `initialize()` applies the stored token once at start-up, before any map is created, and every change of the stored token updates storage and SDK together under one process-wide lock. Reading the token has no side effects, so a slow reader cannot apply an outdated token. `:app:mapbox` calls `initialize()` before the start-up gate opens.
  - A failed read of the stored token is reported as an error and never treated as "no token": `observeToken()` and `getToken()` fail with `MapboxTokenError.Storage` without retrying, `initialize()` returns that failure and leaves the SDK token unset, routing reports it as a provider error, and the token settings section shows a read error instead of the token actions.
- **Provider wiring (`:app:mapbox`):**
  - a `SetupRequirement` that is satisfied when a token is stored;
  - the `ProviderOnboarding` binding with the Nav3 entry for the token onboarding from `:feature:mapbox-setup`;
  - the `ProviderSettingsSection` showing the token settings;
  - a `ProviderCommandHandler` for `SET_TOKEN`;
  - the `RoutingRepository` binding to the Mapbox implementation;
  - the `MapContent` binding to the Mapbox map.

### 6. Common onboarding (`:feature:onboarding`, `:data:setup`)

- The mock location app check uses `AppOpsManager.unsafeCheckOpNoThrow(OPSTR_MOCK_LOCATION, myUid, packageName) == MODE_ALLOWED`. This also covers granting it with `adb shell appops set <pkg> android:mock_location allow`.
- Developer options are detected through `Settings.Global.DEVELOPMENT_SETTINGS_ENABLED`. They are opened with `Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS`.
- The device checks are data sources in `:data:setup`, except the mock location app check: `:data:mock-location` owns it and `SetupRepository` reads it through `MockLocationRepository.isMockLocationAllowed()`. The onboarding re-checks the setup when the app returns from the settings screens (`ON_RESUME`).

### 7. Persistence

- **`:data:simulations` (Room):** a `SimulationEntity` table with id, name, normalized name (unique index), source latitude/longitude, nullable target latitude/longitude, travel mode, speed multiplier, repeat mode, and timestamps for creation and last modification. A `WaypointEntity` table holds simulationId, position, latitude, and longitude, with cascading delete. No route data is stored.
- **`:data:settings` (DataStore):** the ADB interface switch, enabled by default.
- **Separate data per provider app:** each provider app has its own application ID, so each has its own database. Saved simulations are not shared across provider apps.

### 8. Simulation engine (`:core:simulation`)

- The route math is pure Kotlin with no Android types:
  - a `Route` is converted into a cumulative distance table along its polyline;
  - `positionAt(distance)` interpolates the coordinates and the bearing;
  - back-and-forth reverses the direction and the bearing.
- `SimulationEngine` runs a tick loop in a coroutine on the injected `@DefaultDispatcher` with a 1 s period. Each tick it advances `distance += segmentSpeed * multiplier * elapsed`, where `elapsed` is measured with an injected monotonic `TimeSource`, so ticks that arrive late do not slow the simulation down.
- `SimulationService` is a domain service and `@Singleton`, justified because a single simulation session exists for the whole process. It:
  - computes the route through `RoutingRepository` when the definition has a target;
  - drives the engine;
  - publishes positions through `MockLocationRepository`;
  - exposes `StateFlow<SimulationState>`;
  - stops the running simulation before starting a new one.
- **Static locations:** a definition without a target skips routing. The engine emits the source every tick with speed 0 and no bearing, in state `Stationary`. Pause, resume, faster and slower return a `NotApplicable` result.
- The session keeps the last start failure in memory for the `STATUS` command.
- Multiplier steps: `[0.25, 0.5, 1, 2, 4, 8, 16]`.

### 9. Mock injection (`:data:mock-location`)

- An internal `MockLocationDataSource` wraps `LocationManager`. Before adding test providers it calls `removeTestProvider` and ignores errors (spec: recovery from stale providers). It then calls `addTestProvider` and `setTestProviderEnabled` for `gps` and `network`, and for `fused` on API 31 and later, which is where `FUSED_PROVIDER` became public. On API 28 to 30, `fused` is attempted and skipped if the platform rejects it.
- Each published position is a `Location` with accuracy 5 m, speed and bearing, speed and bearing accuracy, `time = System.currentTimeMillis()`, and `elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()`.
- A `SecurityException` is mapped to a `MockPermissionMissing` failure; the session stops and reports it.
- On stop, the providers are removed. `MockLocationRepository` is the public API.

### 10. Foreground service, notification, and ADB (`:feature:remote-control`)

- **`SimulationForegroundService`:** a `LifecycleService` with `foregroundServiceType="location"`, exported so the shell can start it. The class name avoids confusion with domain services. It runs only while a simulation is active.
- **Background start from ADB (spike result, task 1.1):** the service type stays `location`; neither fallback is needed. Verified on an API 37 emulator with a fresh install that was never opened:
  - `am start-foreground-service` from the shell is allowed (`SYSTEM_ALLOW_LISTED`), and `startForeground(..., FOREGROUND_SERVICE_TYPE_LOCATION)` succeeds. The process even gets the while-in-use location capability.
  - The extras arrive, including on a repeated start while the service is running.
  - The precondition is that a location permission is granted (`FOREGROUND_SERVICE_LOCATION` plus `ACCESS_FINE_LOCATION` or `ACCESS_COARSE_LOCATION`). Without one, `startForeground` throws a `SecurityException`. The service therefore catches it, records it as a setup-incomplete failure, posts the error notification as a regular notification, and calls `stopSelf()`. Stopping that way caused no "did not call startForeground" crash or ANR.
- **Start paths:** every start calls `startForeground` first (Android requires it after `startForegroundService`) and then:
  - *Internal* (from the app): action `ACTION_HOST_INTERNAL`, sent from within the app process. The UI has already passed the definition, including unsaved drafts with waypoints, to `SimulationService.start(...)`; the service only hosts the running session.
  - *External* (from ADB): any other intent. The service checks the ADB interface switch, then `SetupRepository`, then parses the extras and resolves a saved simulation through `SimulationRepository`. Finally it calls `SimulationService.start(...)`.
  - Extras: `--es simulation <name>` or `--el id <id>`, or `--ed srcLat --ed srcLng` with optional `--ed dstLat --ed dstLng --es mode driving|walking`; optional `--ef multiplier` and `--es repeat none|loop|back_and_forth`. Source coordinates alone start a static location.
- **While running:** `onStartCommand` handles repeated starts; a new external start replaces the running simulation through the session.
- **Stopping:** the service observes `SimulationService.state` and calls `stopSelf` when the session returns to idle or fails. The mock providers are removed in `onDestroy`.
- **Failures:** a failure (interface disabled, setup incomplete, not found, invalid parameters, routing failed, mock permission missing) is logged and stored as the session's last failure. Except when the interface is disabled, it is also posted as a separate, dismissible error notification. Then the service stops.
- **Notification:** a `NotificationCompat` ongoing notification with `PendingIntent` actions to the service: pause or resume, slower, faster, and stop, or only stop for a static location. It is updated from the session's `StateFlow`, at most once per second.
- **`ControlReceiver`:** exported, no permission, with an explicit component. Actions are `<applicationId>.action.STOP|PAUSE|RESUME|FASTER|SLOWER|STATUS`; other actions are looked up in the `ProviderCommandHandler` map. It answers with `setResultCode` and `setResultData`, which `am broadcast` prints:
  - `-1` (`RESULT_OK`): success
  - `1`: interface disabled
  - `2`: no simulation running
  - `3`: setup incomplete
  - `4`: invalid parameters
  - `5`: not found
  - `6`: failed or not applicable, for example a speed command on a static location or an invalid token
- Whether a simulation is active is read from `SimulationService`. If the receiver's process was just created to deliver the broadcast, no simulation can be active.
- Provider commands run under `goAsync()` so `SET_TOKEN` can finish its validation before the result is returned. That validation is bounded by the 8 s call timeout.
- The service start and the commands are documented in a new `docs/adb.md`, linked from the README.

Example:
```
adb shell am start-foreground-service -n de.mohit.locmock.mapbox/de.mohit.locmock.feature.remotecontrol.SimulationForegroundService \
    --es simulation "Commute"
adb shell am start-foreground-service -n de.mohit.locmock.mapbox/de.mohit.locmock.feature.remotecontrol.SimulationForegroundService \
    --ed srcLat 52.52 --ed srcLng 13.405
adb shell am broadcast -n de.mohit.locmock.mapbox/de.mohit.locmock.feature.remotecontrol.ControlReceiver \
    -a de.mohit.locmock.mapbox.action.FASTER
```

### 11. Editor state

- The editor ViewModel keeps the draft `SimulationDefinition` and the computed `Route` in memory only. Changes are debounced by 300 ms before routing is requested again.
- **Long-press sequence:** the first press sets the source, the second the target, and every further press appends the previous target to the waypoints and sets the new target. A press is ignored once source, waypoints and target together reach `RoutingRepository.maxPoints`.
- **Removing a point by tapping its marker:**
  - removing a waypoint closes the gap;
  - removing the target promotes the last waypoint to target, or with none, leaves a static location;
  - removing the source promotes the first waypoint, or with none, the target.
- These rules are pure functions on the draft, so they can be unit-tested without the map.

### 12. Documentation and license

- AGENTS.md: the module table and the architecture section are updated to describe the `:feature:*`, `:core:*`, and `:data:*` structure, the API and implementation split, models owned by their modules, the app shell with one application module per map provider, and Navigation 3.
- An MIT `LICENSE` is added. It is compatible with the Mapbox SDK's terms because those terms govern the SDK, not LocMock's own code. The README mentions that the Mapbox app requires the user's own Mapbox account and token.

## Risks / Trade-offs

- **[Android may block a background start of a `location` foreground service from ADB]** Android's restrictions on while-in-use permissions could reject `startForeground` when the app was never in the foreground. → The first implementation task is a spike on an Android 14+ device. Fallbacks, in order: `adb shell cmd deviceidle tempwhitelist <pkg>` before the start; switching the service type to `specialUse` for external starts. Mock location injection itself does not require the `location` type. *Resolved by the spike (task 1.1):* the start is allowed while a location permission is granted, so the `location` type is kept (see decision 10).
- **[Any installed app can send ADB broadcasts]** The receiver must be exported for the shell. → The settings toggle lets users disable it; the risk is documented. Commands can only influence the mocked location, which already requires the user to opt in to LocMock as the mock location app.
- **[Routes can differ between runs because they are not stored]** → Accepted. The alternative is storing Mapbox results, which the user ruled out.
- **[Some apps ignore test providers or detect mock locations]** For example, apps that check `Location.isMock()` or use the Play Services fused provider on GMS devices. → Out of scope for the Mapbox app. The Google app will add fused provider mock mode later.
- **[The Mapbox SDK's own tile cache]** The Maps SDK caches tiles under its own terms. That is the SDK's built-in behavior and not persistence by LocMock, so it is left at its defaults.
- **[Typing a token on a phone]** → The ADB set-token command and pasting from the clipboard mitigate it.
- **[The number of modules adds configuration overhead]** → All modules use the existing convention plugins, so per-module build files stay minimal.

## Open Questions

- Whether the Mapbox Compose extension and AGP 9 / Kotlin 2.4 are compatible at the versions available when implementation starts. Check while adding dependencies; the fallback is wrapping `MapView` in `AndroidView`.
