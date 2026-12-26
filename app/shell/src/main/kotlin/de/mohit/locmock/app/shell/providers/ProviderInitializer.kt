package de.mohit.locmock.app.shell.providers

/**
 * Extension point for work the map provider must finish before the start-up gate opens, for
 * example applying a stored access token to the SDK before any map is created. A provider app
 * contributes any number of them to a set.
 */
fun interface ProviderInitializer {

    /**
     * Prepares the provider.
     *
     * @return A success, or the failure that keeps the app from starting.
     */
    suspend fun initialize(): Result<Unit>
}
