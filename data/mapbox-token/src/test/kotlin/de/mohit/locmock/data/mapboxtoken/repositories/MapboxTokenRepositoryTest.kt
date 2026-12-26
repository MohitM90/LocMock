package de.mohit.locmock.data.mapboxtoken.repositories

import de.mohit.locmock.data.mapboxtoken.datasources.MapboxTokenLocalDataSource
import de.mohit.locmock.data.mapboxtoken.datasources.MapboxTokenRemoteDataSource
import de.mohit.locmock.data.mapboxtoken.datasources.MapboxTokenSdkDataSource
import de.mohit.locmock.data.mapboxtoken.models.MapboxTokenError
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MapboxTokenRepositoryTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val localDataSourceMock = mockk<MapboxTokenLocalDataSource>()
    private val remoteDataSourceMock = mockk<MapboxTokenRemoteDataSource>()
    private val sdkDataSourceMock = mockk<MapboxTokenSdkDataSource>()

    private lateinit var sut: MapboxTokenRepository

    @BeforeEach
    fun setup() {
        every { sdkDataSourceMock.applyToken(any()) } just Runs
        sut = MapboxTokenRepository(localDataSourceMock, remoteDataSourceMock, sdkDataSourceMock)
    }

    @Test
    suspend fun `setToken rejects a secret token without contacting Mapbox`() {
        // Act
        val result = sut.setToken("sk.secret")

        // Assert
        assertInstanceOf(MapboxTokenError.SecretToken::class.java, result.exceptionOrNull())
        coVerify(exactly = 0) { remoteDataSourceMock.validateToken(any()) }
        coVerify(exactly = 0) { localDataSourceMock.setToken(any()) }
    }

    @Test
    suspend fun `setToken rejects malformed input without contacting Mapbox`() {
        // Act
        val results = listOf("hello", "", "pk.", "PK.abc").map { sut.setToken(it) }

        // Assert
        results.forEach { assertInstanceOf(MapboxTokenError.NotPublicToken::class.java, it.exceptionOrNull()) }
        coVerify(exactly = 0) { remoteDataSourceMock.validateToken(any()) }
        coVerify(exactly = 0) { localDataSourceMock.setToken(any()) }
    }

    @Test
    suspend fun `setToken stores a valid token trimmed and applies it to the SDK`() {
        // Prepare
        coEvery { remoteDataSourceMock.validateToken("pk.valid") } returns true
        coEvery { localDataSourceMock.setToken("pk.valid") } just Runs

        // Act
        val result = sut.setToken("  pk.valid\n")

        // Assert
        assertTrue(result.isSuccess)
        coVerify { localDataSourceMock.setToken("pk.valid") }
        verify { sdkDataSourceMock.applyToken("pk.valid") }
    }

    @Test
    suspend fun `setToken does not store a token that Mapbox reports as invalid`() {
        // Prepare
        coEvery { remoteDataSourceMock.validateToken("pk.invalid") } returns false

        // Act
        val result = sut.setToken("pk.invalid")

        // Assert
        assertInstanceOf(MapboxTokenError.Invalid::class.java, result.exceptionOrNull())
        coVerify(exactly = 0) { localDataSourceMock.setToken(any()) }
        verify(exactly = 0) { sdkDataSourceMock.applyToken(any()) }
    }

    @Test
    suspend fun `setToken reports a network error and does not store the token`() {
        // Prepare
        val error = IOException("offline")
        coEvery { remoteDataSourceMock.validateToken("pk.valid") } throws error

        // Act
        val result = sut.setToken("pk.valid")

        // Assert
        val failure = result.exceptionOrNull()
        assertInstanceOf(MapboxTokenError.Network::class.java, failure)
        assertSame(error, failure?.cause)
        coVerify(exactly = 0) { localDataSourceMock.setToken(any()) }
    }

    @Test
    suspend fun `setToken reports Mapbox as unavailable on an HTTP error`() {
        // Prepare
        val error = HttpException(Response.error<Any>(503, "".toResponseBody()))
        coEvery { remoteDataSourceMock.validateToken("pk.valid") } throws error

        // Act
        val result = sut.setToken("pk.valid")

        // Assert
        assertInstanceOf(MapboxTokenError.Unavailable::class.java, result.exceptionOrNull())
        coVerify(exactly = 0) { localDataSourceMock.setToken(any()) }
    }

    @Test
    suspend fun `setToken reports a storage error when the valid token cannot be written`() {
        // Prepare
        coEvery { remoteDataSourceMock.validateToken("pk.valid") } returns true
        coEvery { localDataSourceMock.setToken("pk.valid") } throws IOException("disk full")

        // Act
        val result = sut.setToken("pk.valid")

        // Assert
        assertInstanceOf(MapboxTokenError.Storage::class.java, result.exceptionOrNull())
        verify(exactly = 0) { sdkDataSourceMock.applyToken(any()) }
    }

    @Test
    suspend fun `getToken returns the stored token without changing the SDK token`() {
        // Prepare
        every { localDataSourceMock.observeToken() } returns flowOf("pk.stored")

        // Act
        val result = sut.getToken()

        // Assert
        assertEquals("pk.stored", result)
        verify(exactly = 0) { sdkDataSourceMock.applyToken(any()) }
    }

    @Test
    suspend fun `initialize applies the stored token to the SDK`() {
        // Prepare
        every { localDataSourceMock.observeToken() } returns flowOf("pk.stored")

        // Act
        val result = sut.initialize()

        // Assert
        assertTrue(result.isSuccess)
        verify(exactly = 1) { sdkDataSourceMock.applyToken("pk.stored") }
    }

    @Test
    suspend fun `initialize reports a storage error and leaves the SDK token unset when the token cannot be read`() {
        // Prepare
        every { localDataSourceMock.observeToken() } returns flow { throw IOException("read failed") }

        // Act
        val result = sut.initialize()

        // Assert
        assertInstanceOf(MapboxTokenError.Storage::class.java, result.exceptionOrNull())
        verify(exactly = 0) { sdkDataSourceMock.applyToken(any()) }
    }

    @Test
    suspend fun `observeToken fails with a storage error instead of reporting no token when the token cannot be read`() {
        // Prepare
        every { localDataSourceMock.observeToken() } returns flow { throw IOException("read failed") }

        // Act
        val result = runCatching { sut.observeToken().toList() }

        // Assert
        assertInstanceOf(MapboxTokenError.Storage::class.java, result.exceptionOrNull())
    }

    @Test
    fun `removeToken waits for a running initialize so the SDK ends without a token`() = runTest(dispatcher) {
        // Prepare
        val storedRead = CompletableDeferred<String?>()
        every { localDataSourceMock.observeToken() } returns flow { emit(storedRead.await()) }
        coEvery { localDataSourceMock.removeToken() } just Runs
        val initializing = launch { sut.initialize() }
        val removing = async { sut.removeToken() }
        val removedBeforeReadCompleted = removing.isCompleted

        // Act
        storedRead.complete("pk.old")
        initializing.join()
        val result = removing.await()

        // Assert
        assertFalse(removedBeforeReadCompleted)
        assertTrue(result.isSuccess)
        verifyOrder {
            sdkDataSourceMock.applyToken("pk.old")
            sdkDataSourceMock.applyToken(null)
        }
    }

    @Test
    suspend fun `getToken returns null while no token is stored`() {
        // Prepare
        every { localDataSourceMock.observeToken() } returns flowOf(null)

        // Act
        val result = sut.getToken()

        // Assert
        assertNull(result)
    }

    @Test
    suspend fun `removeToken removes the stored token and clears it from the SDK`() {
        // Prepare
        coEvery { localDataSourceMock.removeToken() } just Runs

        // Act
        val result = sut.removeToken()

        // Assert
        assertTrue(result.isSuccess)
        verify { sdkDataSourceMock.applyToken(null) }
    }

    @Test
    suspend fun `removeToken reports a storage error`() {
        // Prepare
        coEvery { localDataSourceMock.removeToken() } throws IOException("disk full")

        // Act
        val result = sut.removeToken()

        // Assert
        assertInstanceOf(MapboxTokenError.Storage::class.java, result.exceptionOrNull())
        verify(exactly = 0) { sdkDataSourceMock.applyToken(any()) }
    }
}
