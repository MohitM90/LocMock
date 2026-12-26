package de.mohit.locmock.feature.onboarding.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SystemSettingsTest {

    private val targetContext = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun opens_the_main_settings_when_the_screen_is_missing() {
        // Prepare
        val context = RecordingContext(targetContext, failingAttempts = 1)

        // Act
        SystemSettings.openDeviceInfo(context)

        // Assert
        assertEquals(
            listOf(Settings.ACTION_DEVICE_INFO_SETTINGS, Settings.ACTION_SETTINGS),
            context.startedActions,
        )
    }

    @Test
    fun does_not_crash_when_no_settings_screen_can_be_opened() {
        // Prepare
        val context = RecordingContext(targetContext, failingAttempts = 2)

        // Act
        SystemSettings.openAppDetails(context)

        // Assert
        assertEquals(
            listOf(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Settings.ACTION_SETTINGS),
            context.startedActions,
        )
    }

    /** Records the started intents and fails the first [failingAttempts] as if no app handled them. */
    private class RecordingContext(base: Context, private var failingAttempts: Int) : ContextWrapper(base) {

        val startedActions = mutableListOf<String?>()

        override fun startActivity(intent: Intent) {
            startedActions += intent.action
            if (failingAttempts-- > 0) throw ActivityNotFoundException()
        }
    }
}
