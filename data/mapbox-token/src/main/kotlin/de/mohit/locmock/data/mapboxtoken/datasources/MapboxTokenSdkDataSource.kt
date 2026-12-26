package de.mohit.locmock.data.mapboxtoken.datasources

import com.mapbox.common.MapboxOptions
import javax.inject.Inject

/** Hands the Mapbox access token to the Mapbox SDKs, which read it from [MapboxOptions]. */
internal class MapboxTokenSdkDataSource @Inject constructor() {

    /**
     * Sets the token that the Mapbox SDKs use for their requests.
     *
     * @param token The token, or `null` to clear it.
     */
    fun applyToken(token: String?) {
        MapboxOptions.accessToken = token.orEmpty()
    }
}
