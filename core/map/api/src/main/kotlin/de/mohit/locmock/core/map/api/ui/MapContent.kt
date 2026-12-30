package de.mohit.locmock.core.map.api.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.map.api.models.CameraUpdate
import de.mohit.locmock.core.map.api.models.MapContentState
import de.mohit.locmock.core.map.api.models.MapMarker

/**
 * The map of the installed app's map provider, as a stateless composable.
 *
 * Shared screens render the map only through this contract, so they never depend on a provider.
 * Each provider app binds its implementation through Hilt; tests can bind a fake.
 *
 * Implementations render exactly what [MapContentState] describes, report user input through the
 * callbacks, and always keep the logo and attribution required by the provider's terms visible.
 */
fun interface MapContent {

    /**
     * Renders the map.
     *
     * @param state The markers, route, simulated position, and camera instruction to render.
     * @param onLongPress Called with the pressed coordinate when the user long-presses the map.
     * @param onMarkerClick Called with the marker the user tapped.
     * @param onCameraMove Called when the user starts to move the camera with a gesture, e.g.
     * panning, zooming, rotating, or tilting the map. Camera moves by [CameraUpdate]s are not
     * reported.
     * @param contentPadding The insets of the controls that permanently overlay the map.
     * [CameraUpdate]s keep the fitted points clear of them and center points in the area they leave
     * visible.
     * @param ornamentPadding The insets of all controls that overlay the map, including temporary
     * ones such as messages. The logo, attribution, and other ornaments are placed inside them so
     * they are never covered.
     * @param modifier The modifier applied to the map.
     */
    @Composable
    fun Map(
        state: MapContentState,
        onLongPress: (GeoPoint) -> Unit,
        onMarkerClick: (MapMarker) -> Unit,
        onCameraMove: () -> Unit,
        contentPadding: PaddingValues,
        ornamentPadding: PaddingValues,
        modifier: Modifier,
    )
}
