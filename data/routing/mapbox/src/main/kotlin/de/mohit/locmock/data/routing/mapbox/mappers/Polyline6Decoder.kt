package de.mohit.locmock.data.routing.mapbox.mappers

import de.mohit.locmock.core.common.geo.GeoPoint

/** Decodes geometries encoded in the polyline format with six decimal places (`polyline6`). */
internal object Polyline6Decoder {

    private const val PRECISION = 1e6
    private const val ASCII_OFFSET = 63
    private const val CHUNK_BITS = 5
    private const val CHUNK_MASK = 0x1f
    private const val CONTINUATION_BIT = 0x20

    /**
     * Decodes an encoded polyline.
     *
     * @param encoded The encoded polyline; each point is a latitude and longitude delta.
     * @return The decoded points in order.
     * @throws IllegalArgumentException If the input is truncated or a coordinate is out of range.
     */
    fun decode(encoded: String): List<GeoPoint> {
        val points = mutableListOf<GeoPoint>()
        var index = 0
        var latitude = 0L
        var longitude = 0L
        while (index < encoded.length) {
            val latitudeDelta = decodeValue(encoded, index)
            index = latitudeDelta.second
            val longitudeDelta = decodeValue(encoded, index)
            index = longitudeDelta.second
            latitude += latitudeDelta.first
            longitude += longitudeDelta.first
            points += GeoPoint(latitude / PRECISION, longitude / PRECISION)
        }
        return points
    }

    /** Decodes one signed value starting at [start] and returns it with the index after it. */
    private fun decodeValue(encoded: String, start: Int): Pair<Long, Int> {
        var index = start
        var result = 0L
        var shift = 0
        do {
            require(index < encoded.length) { "Truncated polyline" }
            val chunk = encoded[index++].code - ASCII_OFFSET
            result = result or ((chunk and CHUNK_MASK).toLong() shl shift)
            shift += CHUNK_BITS
        } while (chunk >= CONTINUATION_BIT)
        val value = if (result and 1L != 0L) (result shr 1).inv() else result shr 1
        return value to index
    }
}
