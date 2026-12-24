package de.mohit.locmock.core.common.serialization.json

import kotlinx.serialization.json.Json

/**
 * Provides a default [Json] instance with common configuration for serialization and deserialization.
 *
 * This instance is configured to:
 * - Encode default values
 * - Exclude null values from the serialized JSON
 * - Ignore unknown keys during deserialization
 * - Be lenient with non-standard JSON formats
 * - Coerce input values to the expected type when possible
 * - Decode enums in a case-insensitive manner
 * - Allow trailing commas in JSON arrays and objects
 */
val defaultJson by lazy {
    Json {
        encodeDefaults = true
        explicitNulls = false // Do not include null values in the serialized JSON
        ignoreUnknownKeys = true // Ignore extra fields in the JSON
        isLenient = true // Accept non-standard JSON (e.g., unquoted keys, single quotes)
        coerceInputValues = true // Coerce input values to the expected type when possible
        decodeEnumsCaseInsensitive = true
        allowTrailingComma = true
    }
}