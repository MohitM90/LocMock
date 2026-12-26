# Proposal

## Why

Developers testing location-aware apps need a reliable way to fake the device location, including realistic driving and walking along real routes, and to control that simulation while their own app is in the foreground. LocMock is currently an empty scaffold; this change delivers its first usable release, built on Mapbox and with no dependency on Google Play Services, so it runs on any Android device.

## What Changes

- Add a common onboarding flow (shared by every provider app) that guides the user through granting location and notification permissions and selecting LocMock as the mock location app in the developer options, plus a setup check on every app start.
- Add a provider-specific setup step contract; the Mapbox app uses it to collect, validate, and persist the user's own Mapbox public access token (no token is bundled with the build).
- Add a simulation list screen where the user creates, opens, starts, renames, duplicates, and deletes saved simulations. Only user input is persisted; nothing returned by Mapbox APIs is stored.
- Add a map screen (Mapbox Maps SDK) for placing the source, target, and waypoints by long-pressing, choosing driving or walking, and previewing the route computed by the Mapbox Directions API. A simulation with only a source is a static location: the device is mocked at that point without movement.
- Add a simulation engine that moves a mocked position along the route with realistic speeds, a speed multiplier, pause/resume, and loop or back-and-forth modes. The simulation never ends by itself; at the destination it holds the final position until it is stopped.
- Add mock location injection through Android test providers that works without Google Play Services.
- Add a foreground service hosting the simulation, controllable through notification actions and an ADB broadcast interface (enabled by default, can be disabled in the settings). The service runs only while a simulation is active; for automation it can be started via ADB without opening the UI, with a saved simulation or coordinates as parameters.
- Build one application module per map provider on top of a shared app shell, starting with the Mapbox app (`:app:mapbox`, application ID `de.mohit.locmock.mapbox`), so future provider apps (Google Maps, OSM) can be installed side by side.
- Add an MIT license.

Out of scope for this change: floating overlay window, GPX/KML import, GPS noise and realism settings, address search, and the Google Maps and OSM provider apps.

## Capabilities

### New Capabilities
- `app-setup`: Common onboarding steps, the startup setup check, and the contract through which a provider app contributes its own setup steps.
- `mapbox-access-token`: Collecting, validating, persisting, and changing the user's Mapbox public access token as the provider-specific setup of the Mapbox app.
- `simulation-library`: Persisting user-defined simulations and the list screen for managing and starting them.
- `route-planning`: Map-based editing of a simulation's source, target, waypoints, and travel mode, and computing routes through the routing provider of the installed app.
- `route-simulation`: Advancing a simulated position along a route over time, including speed, multiplier, pause/resume, end-of-route behavior, and loop modes.
- `mock-location-injection`: Publishing simulated positions to the system as mock locations and cleaning up when the simulation stops.
- `simulation-remote-control`: The foreground service hosting a simulation and its control surfaces: notification actions and the ADB broadcast interface with its settings toggle.

### Modified Capabilities
<!-- None: no specs exist yet. -->

## Impact

- **Modules:** new `:feature:*`, `:data:*`, and `:core:*` modules following the Android modularization guide, with API and implementation splits for routing and the map. The former `:app` becomes the library module `:app:shell` (root navigation, `MainActivity`, shared manifest and resources), and each map provider gets its own application module (`:app:mapbox`) that selects the provider's implementation modules. There are no product flavors. AGENTS.md is updated to describe the new module structure.
- **Existing code:** the shared network client in `:core:common` is reworked (no browser-impersonation headers or cookie jar, secrets redacted in logs, logging only in debug builds).
- **Dependencies:** Mapbox Maps SDK for Android (public Mapbox Maven repository, no download token), Room, DataStore, Navigation 3, and AndroidX lifecycle service. No Google Play Services in the Mapbox app.
- **External APIs:** Mapbox Directions API and a token validation request, both called with the user's token through Retrofit.
- **Android platform:** `ACCESS_FINE_LOCATION`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_LOCATION`, `ACCESS_MOCK_LOCATION`, an exported broadcast receiver, and a foreground service of type `location`.
- **Distribution and legal:** an MIT `LICENSE` file; the map must keep the Mapbox logo and attribution visible.
