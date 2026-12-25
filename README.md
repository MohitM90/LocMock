# LocMock

LocMock is an Android app that mocks the device location for testing location-aware apps. It moves
a mocked position along real driving or walking routes with realistic speeds, or holds a static
location, and can be controlled from the app, its notification, or ADB. Mock locations are injected
through Android test providers, so no Google Play Services are required.

## Provider apps

LocMock is built as one app per map provider. Each provider app is its own Gradle application module
on top of the shared app shell (`:app:shell`) and has its own application ID, so several provider
apps can be installed side by side.

| Module | Application ID | Maps and routing |
|---|---|---|
| `:app:mapbox` | `de.mohit.locmock.mapbox` | Mapbox Maps SDK and Mapbox Directions API |

Further providers (e.g. Google Maps, OpenStreetMap) are planned as additional app modules.

Build the Mapbox app with:

```shell
./gradlew :app:mapbox:assembleDebug     # gradlew.bat on Windows
```

## Mapbox token

The Mapbox app requires your **own Mapbox account and public access token** (starting with
`pk.`). No token is bundled with the app or needed to build it: the Mapbox SDK is downloaded from
the public Mapbox Maven repository without credentials. On first start, the app asks for the token,
validates it, and stores it on the device only. Create a token at
[account.mapbox.com/access-tokens](https://account.mapbox.com/access-tokens/).

Map tiles and routes are requested from Mapbox with your token and count towards your Mapbox
account's usage. Your use of Mapbox services is subject to the
[Mapbox Terms of Service](https://www.mapbox.com/legal/tos).

## Development

See [AGENTS.md](AGENTS.md) for the architecture, coding conventions, and Gradle commands.

## License

LocMock is licensed under the [MIT License](LICENSE). Third-party libraries, including the Mapbox
SDKs, are subject to their own licenses and terms.
