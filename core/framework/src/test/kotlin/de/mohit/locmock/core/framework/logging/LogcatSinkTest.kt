package de.mohit.locmock.core.framework.logging

import android.util.Log
import de.mohit.locmock.core.common.logging.LogLevel
import io.mockk.clearStaticMockk
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class LogcatSinkTest {

    private lateinit var sut: LogcatSink

    companion object {

        @BeforeAll
        @JvmStatic
        fun setupAll() {
            mockkStatic(Log::class)
            every { Log.v(any(), any(), any()) } returns 0
            every { Log.d(any(), any(), any()) } returns 0
            every { Log.i(any(), any(), any()) } returns 0
            every { Log.w(any(), any<String>(), any()) } returns 0
            every { Log.e(any(), any(), any()) } returns 0
            every { Log.wtf(any(), any<String>(), any()) } returns 0
        }

        @AfterAll
        @JvmStatic
        fun teardown() {
            unmockkStatic(Log::class)
        }
    }

    @BeforeEach
    fun setup() {
        clearStaticMockk(Log::class, answers = false)
        sut = LogcatSink()
    }

    @ParameterizedTest
    @EnumSource(LogLevel::class)
    fun `log writes message with tag to matching logcat level`(level: LogLevel) {
        // Prepare
        // Act
        sut.log(level, "Tag", "message", null)

        // Assert
        verify(exactly = 1) {
            when (level) {
                LogLevel.VERBOSE -> Log.v("Tag", "message", null)
                LogLevel.DEBUG -> Log.d("Tag", "message", null)
                LogLevel.INFO -> Log.i("Tag", "message", null)
                LogLevel.WARN -> Log.w("Tag", "message", null)
                LogLevel.ERROR -> Log.e("Tag", "message", null)
                LogLevel.ASSERT -> Log.wtf("Tag", "message", null)
            }
        }
    }

    @Test
    fun `log passes throwable to logcat`() {
        // Prepare
        val throwable = IllegalStateException("error")

        // Act
        sut.log(LogLevel.ERROR, "Tag", "message", throwable)

        // Assert
        verify(exactly = 1) { Log.e("Tag", "message", throwable) }
    }

    @Test
    fun `log writes only to logcat level matching priority`() {
        // Prepare
        // Act
        sut.log(LogLevel.WARN, "Tag", "message", null)

        // Assert
        verify(exactly = 0) { Log.e(any(), any(), any()) }
        verify(exactly = 0) { Log.i(any(), any(), any()) }
    }
}
