# AGENTS.md

## Project Overview

LocMock is an Android app that mocks the device location for testing location-aware apps: it moves a mocked position along real driving or walking routes and can be controlled from the app, a notification, or ADB. The first release is the Mapbox app (`:app:mapbox`) and needs no Google Play Services. Guidance in this file describes the structure and shared conventions for all work.

- **Language / UI:** Kotlin, Jetpack Compose, Material 3
- **DI:** Hilt (via KSP)
- **Networking:** Retrofit + OkHttp, kotlinx.serialization
- **Navigation:** Navigation 3 (back stack owned by `:app:shell`)
- **Maps / routing:** Mapbox Maps SDK (Compose extension) and Mapbox Directions API in the Mapbox app
- **Persistence:** Room for saved simulations, DataStore for settings and tokens
- **Concurrency:** Kotlin Coroutines / Flow
- **SDK:** Follow the SDK and JVM values in `libs.versions.toml` and the convention plugins
- **Quality tooling:** JaCoCo (aggregated coverage), SonarQube Cloud, OWASP Dependency-Check, license report

## Architecture

Multi-module Gradle project (`settings.gradle.kts`):

| Module | Type | Purpose |
|---|---|---|
| `:app:shell` | Android library | App shell shared by every provider app: `MainActivity`, base `LocMockApplication`, Navigation 3 back stack, shared manifest entries and resources; wires the shared modules together |
| `:app:mapbox` | Android application (mapbox) | Mapbox app (`de.mohit.locmock.mapbox`): `@HiltAndroidApp` class, app name and icon; binds the Mapbox modules to the shared extension points |
| `:feature:onboarding` | Android library | Common onboarding steps (permissions, mock location app) |
| `:feature:simulations` | Android library | Simulation list |
| `:feature:editor` | Android library | Map editor for source, target, and waypoints |
| `:feature:settings` | Android library | Settings, with a slot for the provider's settings section |
| `:feature:remote-control` | Android library | Foreground service, notification, ADB receiver |
| `:feature:mapbox-setup` | Android library (mapbox) | Mapbox token onboarding and token settings section |
| `:core:common` | Kotlin/JVM library | Platform-independent shared code: DI modules (Retrofit, dispatchers, qualifiers), `Logger`, `GeoPoint`, serializers, utilities |
| `:core:framework` | Android library | Android-specific implementations of `core:common` abstractions (e.g. `LogcatSink`) |
| `:core:ui` | Android library | Compose theme and reusable UI components |
| `:core:simulation` | Android library | Simulation engine and session, shared by the features that run simulations |
| `:core:map:api` | Android library | Map composable contract and its models |
| `:core:map:mapbox` | Android library (mapbox) | Mapbox implementation of the map contract |
| `:data:simulations` | Android library | Saved simulations (Room) |
| `:data:settings` | Android library | App settings (DataStore) |
| `:data:setup` | Android library | Device setup checks and provider setup requirements |
| `:data:mock-location` | Android library | Mock location injection through `LocationManager` test providers and reading the device's current location |
| `:data:routing:api` | Kotlin/JVM library | Routing contract and models |
| `:data:routing:mapbox` | Android library (mapbox) | Routing through the Mapbox Directions API |
| `:data:mapbox-token` | Android library (mapbox) | Mapbox token storage and validation |
| `build-logic` | Included build | Convention plugins that share Gradle configuration |

### Module structure

- **`:feature:*`** modules contain screens, ViewModels, and feature-specific services. Features never
  depend on each other; `:app:shell` mediates between them.
- **`:core:*`** modules contain code shared by several features: platform-independent basics
  (`:core:common`), UI components, the simulation engine, and the map contract.
- **`:data:*`** modules contain repositories and data sources. Data sources are `internal`;
  repositories are the module's public API.
- **API and implementation split:** where a provider can be swapped, an `:api` module holds the
  contract and its models (`:core:map:api`, `:data:routing:api`) and a provider module implements it
  (`:core:map:mapbox`, `:data:routing:mapbox`). Shared modules depend only on the `:api` module.
- **Models are owned by their modules.** There is no shared model module; a type lives in the
  module that owns the concept (e.g. `GeoPoint` in `:core:common`, `Route` in `:data:routing:api`,
  `SimulationDefinition` in `:data:simulations`).
- **One application module per map provider.** There are no product flavors. `:app:shell` holds
  everything the apps share; each provider app (e.g. `:app:mapbox`) depends on `:app:shell` and its
  provider modules, and is the only module that references them. Shared modules expose extension
  points (e.g. Hilt multibindings) that the provider app binds. A new provider is a new
  `:app:<provider>` module, not a change to the existing apps.
- **Navigation 3:** each feature declares its destinations as `@Serializable` `NavKey`s and exposes
  an `EntryProviderScope` extension that registers its entries, taking navigation callbacks as
  parameters. `:app:shell` owns the back stack and passes lambdas that push or pop keys. Only IDs travel
  between destinations. ViewModels are scoped to their entries and obtained with `hiltViewModel()`.

All production code is organized into
**layers by package** (Google's recommended UI → Domain → Data layering).

**Dependency direction:** `ui` → `domain` → `data`. Never depend "upward" (data must not depend on
ui). For feature work, the intended call chain is:

```
Activity/Fragment → Screen/Composable → ViewModel → Service → Repository → DataSource → External Source (API, DB, file, etc.)
```

Use the names and abstractions that fit the feature. Keep `Screen` / `ViewModel` classes in
`ui/`, `Service` classes in `domain/`, and `Repository` / `DataSource` classes in
`data/`.

### Layer Responsibilities & Separation of Concerns

- **UI is MVVM.** `Activity` / `Screen` handle UI only (rendering, user input,
  lifecycle) and reference one or more ViewModels. They must contain **no business logic**.
- **ViewModels** hold UI state and expose it via observables (e.g. `StateFlow`); they never reference a UI class directly. Some business logic in a ViewModel is
  acceptable, but the bulk belongs in **services**. If a ViewModel grows too large, extract logic
  into a dedicated service.
- **Services** (domain) implement business logic and orchestrate **repositories**; they decide
  *what* to do, not *where* data lives.
- **Repositories** decide *where* to read/write data and how to aggregate multiple sources; they
  are the **single source of truth** and enable unidirectional data flow.
- **DataSources** perform the actual access (network, files, database, content provider, preferences). Each
  DataSource handles exactly **one** kind of source.
- **Never reference upward.** A lower layer must not depend on a higher one (e.g. a repository or
  data source must not reference a service or ViewModel).

### Build logic (`build-logic/convention`)

Convention plugins (IDs defined in `gradle/libs.versions.toml`):

- `android-application-convention`, `android-library-convention`, `kotlin-jvm-convention`: SDK levels, Kotlin, JUnit Platform, JaCoCo per module.
- `jacoco-aggregated-report-convention`, `sonarqube-convention`, `dependency-check-convention`: applied to the root project.
- `license-report-convention`: applied to every application module (`:app:<provider>`).

The convention plugins do not enable Compose. A module that uses Compose applies the `kotlin-compose`
plugin, sets `buildFeatures { compose = true }`, and imports the Compose BOM
(`implementation(platform(libs.androidx.compose.bom))`), so transitive Compose dependencies resolve to
the BOM's versions. All other modules leave Compose disabled.

All modules have only the `debug` and `release` variants. APKs are named
`LocMock-<App>-<variant>-<version>.apk` (e.g. `LocMock-Mapbox-release-1.0.0.apk`). SonarQube analyzes
the variant given by the Gradle property `sonar.androidVariant` in every module (default `release` in
`gradle.properties`; override with `-Psonar.androidVariant=<variant>`).

Coverage counts only code that unit tests can cover. JaCoCo and SonarQube exclude generated code
(Hilt, Room, Compose) and everything in `ui/compose` packages (`**/ui/compose/**`), because composables
are only covered by instrumented tests. Put every file that declares a `@Composable` into the module's
`ui/compose` package (sub-packages allowed, e.g. `ui/compose/settings`) and keep logic out of it
(e.g. in the ViewModel). Annotate data classes and data objects
without logic (no `init` block, computed property, or function) and Hilt modules with
`@ExcludeFromJacocoGeneratedReport` from `:core:common`. Other code that unit tests cannot reasonably
cover (e.g. navigation entry registration, Android intent launching) may use it too, with a
`// <reason>` comment next to it. Navigation files annotate the whole file
(`@file:ExcludeFromJacocoGeneratedReport`), because their entry lambdas compile into the file class.

App versioning is read from `version.properties` (`major`/`minor`/`patch`). The version name is `major.minor.patch` on `main`/`master`, `major.minor.patch-<shortHash>` on other branches in CI and `major.minor.patch-dev` for local builds; commit hash and branch come from `-P` properties or GitHub Actions environment variables. Release signing requires `keystore.properties` in the project root.

## Key Conventions

### Package Naming

Use **plural** names for layer packages: `models/`, `repositories/`, `datasources/`,
`services/` — not singular.

### Naming Conventions

- **Classes / interfaces / enums**: `PascalCase`, nouns or noun phrases.
- **Functions / properties**: `camelCase`, verbs or verb phrases for functions.
- **Constants** (`const val` / `static final`): `UPPER_SNAKE_CASE`.
- Follow Google's Kotlin / Java style guides for anything not stated here.

### Source File Layout & Member Ordering

Lay out every source file consistently:

1. `package` statement
2. static imports, then non-static imports

Order members within a class as follows — and **within each group** order `public` → `internal`
→ `private` (methods are the exception, see below):

1. static constants
2. instance (non-static) constants
3. static variables
4. instance (non-static) variables
5. properties
6. init blocks
7. constructors
8. methods — order **logically/semantically** (e.g. by feature), **not** by scope
9. nested classes / interfaces
10. companion object (exception: in unit tests it goes at the top — see *Unit Tests → Naming & Structure*)

Within a group, place **annotated members before non-annotated** ones.

### Data Source Naming

Follow Google's guideline: `[DataType][SourceType]DataSource`
(for example, `UserRemoteDataSource` or `SettingsLocalDataSource`).

### Coroutines & Async

- **Never hardcode `Dispatchers`.** Inject via `@IoDispatcher` / `@DefaultDispatcher` /
  `@MainDispatcher` qualifiers from `.../core/common/di/Qualifiers.kt` (provided by `DispatcherModule`).
- **Keep long-running work off the main thread** (network, file I/O, DB) so the UI never freezes.
  Use coroutines with the appropriate injected `Dispatcher`. **Never** create `Thread` instances or subclasses directly.

### Hilt / DI

- Use **KSP**, never KAPT.
- Use `@Binds` (in `abstract class` modules) to map interfaces to `@Inject`-constructed
  implementations; use `@Provides` (in `object` modules) for manual instantiation or third-party
  classes (Retrofit, DataStore, etc.).
- `@Qualifier` annotations live in the `di/` package that provides the binding.
- Module-wide bindings → `di/`. Feature/API-specific bindings → a `di/` sub-package next to the code.
- **Prefer constructor injection.** Use field injection only where constructor injection is
  impossible (e.g. `Application`, `Activity`, `BroadcastReceiver`).
- **Scope deliberately.** Don't make everything `@Singleton` — that keeps objects in memory for the
  whole process lifetime. Match the scope to the lifetime that's actually needed (e.g.
  `@ActivityRetainedScoped` / `@ViewModelScoped` for screen-bound dependencies) so they're released
  when no longer used.

### Logging

- Use the shared **`Logger`** implementation (`.../core/common/logging/`).
- Do not use raw `android.util.Log` or `println`.
- Always **log** caught errors with `Logger` so they can be debugged.

### Documentation

Every production class and every non-trivial method/function gets **KDoc** (`/** … */`). 
The description should make the responsibility clear without reading the implementation; document parameters and return values.

## Unit Tests (.../src/test/)

> ✅ New unit tests are written with **JUnit 6 (Jupiter)** and use **MockK** as the **only** mocking
> framework.
>
> ⛔ **JUnit 4, Robolectric, Mockito, and Powermock** should never be used for Unit Tests

**What to cover:** write unit tests for **all business logic**, especially in **Services,
ViewModels, and Repositories**, covering the meaningful cases (success, failure, edge cases). Focus
on critical paths rather than chasing a coverage number — don't write tests that exist only to bump
coverage.

### Frameworks & Annotations
- **JUnit 6 (Jupiter)**: `@Test`, `@BeforeEach`, `@AfterEach`, `@BeforeAll`, `@Nested`, etc.
- **MockK** for all mocking (`mockk`, `every`/`coEvery`, `verify`/`coVerify`, `just Runs`).
- Prefer constructing the SUT directly with MockK collaborators over spinning up Hilt/Android.

### Naming & Structure
- Use **backtick notation** with a natural-language description for test names:
  `` fun `loadItems returns items from the data source`() ``.
- Add `// Prepare`, `// Act`, `// Assert` comments to each test.
- Mirror the main source package structure in `src/test/`.
- **Exception to the member ordering:** in test classes, place the `companion object` (with
  `@BeforeAll` / `@AfterAll`) **at the top**, directly after the property declarations (incl. `sut`)
  and before `setup()` and the test functions, so class-level setup/teardown is visible at a glance.
  In production code the `companion object` stays last.

### Mocks
- Define mocks **globally** as class properties and **initialize them inline where they are
  declared** (not in `setup()`), without `lateinit`: `private val serviceMock = mockk<ExampleService>()`.
- Suffix every mock with `Mock`.
- Do **not** use the `@MockK` annotation.
- Use `relaxed = true` **only** for classes from third-party libraries — never for classes
  implemented in this app.
- Do **not** mock or verify on **`Logger`**. Logs change frequently and asserting on them is usually not
  meaningful.
- If the tested class depends on `File`, use the JUnit **`@TempDir`** API instead of mocking `File`.

### SUT
- Name the tested instance `sut`.
- Initialize `sut` in the `@BeforeEach`-annotated `setup()` method.
- **Important:** declare `sut` **after** all mock declarations.

### `mockkStatic`
- Do **not** call `mockkStatic` in the `@BeforeEach` method — call it in `@BeforeAll` or inside the
  individual `@Test` methods.
- Whenever `mockkStatic` is used, unmock it after use.

### Teardown
- Only add an `@AfterEach`/`@AfterAll` `teardown()` method when there is something to tear down
  (e.g. to unmock). If there is nothing to clean up, do **not** implement `teardown()`.

### Coroutines in Tests
- Do **not** use `runBlocking`. For code that just calls `suspend` functions, make the **test
  function itself `suspend`** instead.
- Use `runTest` **only** when you need more control over the `TestScope` (e.g. `advanceUntilIdle()`).
- If a `UnconfinedTestDispatcher` is needed, declare a single `dispatcher` property **above** the
  mocks: `private val dispatcher = UnconfinedTestDispatcher()`.
- When `runTest` is used, pass `dispatcher` as its argument: `runTest(dispatcher) { ... }`.
- If a `CoroutineScope` is required, use `TestScope(dispatcher)` and name it `scope`.
- If the tested method is **not** suspendable and uses no coroutines, do **not** make the test
  function `suspend` and do **not** use `runTest`.
- Annotate with `@OptIn(ExperimentalCoroutinesApi::class)` where needed.

### Example

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class ExampleRepositoryTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val localDataSourceMock = mockk<ExampleLocalDataSource>()

    private lateinit var sut: ExampleRepository

    @BeforeEach
    fun setup() {
        sut = ExampleRepository(localDataSourceMock)
    }

    @Test
    suspend fun `loadItems returns items from local storage`() {
        // Prepare
        val expected = listOf(ExampleItem("item-1"))
        coEvery { localDataSourceMock.loadItems() } returns Result.success(expected)

        // Act
        val result = sut.loadItems()

        // Assert
        assertEquals(expected, result.getOrNull())
    }
}
```

## Instrumented Tests (.../src/androidTest)

Use **Compose UI Testing** (`ui-test-junit4`) for Compose screens. Tests run via Android Test Orchestrator on a device/emulator.

> Instrumented tests use **JUnit 4** — this is the one place JUnit 4 is still approved, because
> frameworks like Espresso and the Compose test rules are tightly coupled to it.

- **Stateless composable tests**: `createAndroidComposeRule<ComponentActivity>()`, `setContent`
  with a hand-crafted `UiState`, assert via semantics finders (`onNodeWithText`, `onNodeWithTag`,
  `assertIsDisplayed`, `performClick`). No real ViewModel/Hilt needed.
- **Hilt instrumented tests**: add `@HiltAndroidTest` + `HiltAndroidRule` + the `HiltTestRunner`
  only when you need to replace real DI bindings.
- Naming: instrumented tests use **underscore notation** (`opens_settings_dialog`).
- Add `// Prepare`, `// Act`, `// Assert` comments; mirror the main package structure.


## Commands

Use `gradlew.bat` on Windows and `./gradlew` on macOS/Linux.

| Task | Command |
|---|---|
| Build debug APK | `./gradlew :app:mapbox:assembleDebug` |
| Build release APK (needs `keystore.properties`) | `./gradlew :app:mapbox:assembleRelease` |
| Run all unit tests | `./gradlew test` |
| Run unit tests of one module | `./gradlew :<module>:testDebugUnitTest` or `./gradlew :<module>:test` |
| Run a single test class | `./gradlew :<module>:testDebugUnitTest --tests "*ExampleServiceTest"` |
| Run instrumented tests (device/emulator required) | `./gradlew connectedDebugAndroidTest` |
| Android Lint | `./gradlew lintRelease` |
| Aggregated coverage report | `./gradlew jacocoAggregatedReportRelease` (output: `build/reports/jacoco/jacocoAggregatedReportRelease/`) |
| SonarQube analysis | `./gradlew sonar -Psonar.androidVariant=release` (requires `SONAR_TOKEN`) |
| OWASP dependency check | `./gradlew dependencyCheckAggregate --no-parallel` |
| License report | `./gradlew :app:mapbox:licenseReleaseReport` |
| Clean | `./gradlew clean` |
