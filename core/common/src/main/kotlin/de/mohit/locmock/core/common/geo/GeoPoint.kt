package de.mohit.locmock.core.common.geo

/**
 * A position on the earth's surface in WGS 84 coordinates.
 *
 * This is the platform-independent location primitive shared by all layers. Provider-specific
 * types (e.g. Mapbox's `Point`) are converted to and from it at the module boundaries.
 *
 * @property latitude Latitude in degrees, from -90 (south pole) to 90 (north pole).
 * @property longitude Longitude in degrees, from -180 to 180.
 * @throws IllegalArgumentException If a coordinate is out of range or not a number.
 */
data class GeoPoint(val latitude: Double, val longitude: Double) {

    init {
        require(latitude in MIN_LATITUDE..MAX_LATITUDE) {
            "Latitude must be in [$MIN_LATITUDE, $MAX_LATITUDE] but was $latitude"
        }
        require(longitude in MIN_LONGITUDE..MAX_LONGITUDE) {
            "Longitude must be in [$MIN_LONGITUDE, $MAX_LONGITUDE] but was $longitude"
        }
    }

    companion object {
        const val MIN_LATITUDE = -90.0
        const val MAX_LATITUDE = 90.0
        const val MIN_LONGITUDE = -180.0
        const val MAX_LONGITUDE = 180.0
    }
}