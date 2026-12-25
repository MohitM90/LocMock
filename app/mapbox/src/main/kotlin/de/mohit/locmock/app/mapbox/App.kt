package de.mohit.locmock.app.mapbox

import dagger.hilt.android.HiltAndroidApp
import de.mohit.locmock.app.shell.LocMockApplication
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport

/**
 * Application entry point of the Mapbox app.
 *
 * Triggers Hilt's dependency injection code generation, which combines the shared modules of
 * `:app:shell` with the Mapbox implementations. The process-wide setup is in [LocMockApplication].
 */
@ExcludeFromJacocoGeneratedReport
@HiltAndroidApp
class App : LocMockApplication()
