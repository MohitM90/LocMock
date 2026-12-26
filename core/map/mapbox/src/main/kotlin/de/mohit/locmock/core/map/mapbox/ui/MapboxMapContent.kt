package de.mohit.locmock.core.map.mapbox.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.MapViewportState
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.IconImage
import com.mapbox.maps.extension.compose.annotation.generated.CircleAnnotation
import com.mapbox.maps.extension.compose.annotation.generated.PointAnnotation
import com.mapbox.maps.extension.compose.annotation.generated.PolylineAnnotation
import com.mapbox.maps.plugin.gestures.OnMapLongClickListener
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.map.api.models.CameraTarget
import de.mohit.locmock.core.map.api.models.MapContentState
import de.mohit.locmock.core.map.api.models.MapMarker
import de.mohit.locmock.core.map.api.models.MarkerType
import de.mohit.locmock.core.map.api.models.SimulatedPosition
import de.mohit.locmock.core.map.api.ui.MapContent
import javax.inject.Inject
import androidx.core.graphics.createBitmap

/**
 * [MapContent] of the Mapbox app, rendered with the Mapbox Maps SDK.
 *
 * Markers are colored circles (green source, amber waypoints, red target), the route is a blue
 * line, and the simulated position is an arrow that points in its bearing, or a dot without one.
 * The Mapbox logo, attribution, compass and scale bar are placed inside the content padding, so
 * overlaying controls never cover them.
 */
class MapboxMapContent @Inject constructor() : MapContent {

    @Composable
    override fun Map(
        state: MapContentState,
        onLongPress: (GeoPoint) -> Unit,
        onMarkerClick: (MapMarker) -> Unit,
        contentPadding: PaddingValues,
        modifier: Modifier,
    ) {
        val viewportState = rememberMapViewportState()
        val currentOnLongPress by rememberUpdatedState(onLongPress)
        val longClickListener = remember {
            OnMapLongClickListener { point ->
                currentOnLongPress(point.toGeoPoint())
                true
            }
        }

        CameraUpdateEffect(state, viewportState, contentPadding)

        MapboxMap(
            modifier = modifier,
            compass = { Compass(contentPadding = contentPadding) },
            scaleBar = { ScaleBar(contentPadding = contentPadding) },
            logo = { Logo(contentPadding = contentPadding) },
            attribution = { Attribution(contentPadding = contentPadding) },
            mapViewportState = viewportState,
            onMapLongClickListener = longClickListener,
        ) {
            state.route?.let { route ->
                PolylineAnnotation(points = route.points.map { it.toPoint() }) {
                    lineColor = ROUTE_COLOR
                    lineWidth = ROUTE_WIDTH
                    lineBorderColor = Color.White
                    lineBorderWidth = ROUTE_BORDER_WIDTH
                }
            }
            state.markers.forEach { marker ->
                key(marker.id) {
                    Marker(marker, onMarkerClick)
                }
            }
            state.simulatedPosition?.let { position ->
                SimulatedPositionMarker(position, viewportState)
            }
        }
    }

    /** Renders one marker and reports taps on it. */
    @Composable
    private fun Marker(marker: MapMarker, onMarkerClick: (MapMarker) -> Unit) {
        val currentMarker by rememberUpdatedState(marker)
        val currentOnMarkerClick by rememberUpdatedState(onMarkerClick)
        CircleAnnotation(point = marker.position.toPoint()) {
            interactionsState.onClicked {
                currentOnMarkerClick(currentMarker)
                true
            }
            circleColor = marker.type.color()
            circleRadius = MARKER_RADIUS
            circleStrokeColor = Color.White
            circleStrokeWidth = MARKER_STROKE_WIDTH
        }
    }

    /**
     * Renders the simulated position as an arrow rotated to its bearing relative to the map's
     * current bearing, or as a dot if it has no bearing.
     */
    @Composable
    private fun SimulatedPositionMarker(position: SimulatedPosition, viewportState: MapViewportState) {
        val bearing = position.bearingDegrees
        if (bearing == null) {
            CircleAnnotation(point = position.position.toPoint()) {
                circleColor = POSITION_COLOR
                circleRadius = POSITION_DOT_RADIUS
                circleStrokeColor = Color.White
                circleStrokeWidth = MARKER_STROKE_WIDTH
            }
            return
        }
        val density = LocalDensity.current
        val arrow = remember(density) { IconImage(createArrowBitmap(density)) }
        val mapBearing = viewportState.cameraState?.bearing ?: 0.0
        PointAnnotation(point = position.position.toPoint()) {
            iconImage = arrow
            iconRotate = bearing - mapBearing
        }
    }

    /**
     * Applies the [MapContentState.cameraUpdate] once per new id. The applied id survives
     * configuration changes, so rotating the device does not move the camera back.
     */
    @Composable
    private fun CameraUpdateEffect(
        state: MapContentState,
        viewportState: MapViewportState,
        contentPadding: PaddingValues,
    ) {
        val cameraUpdate = state.cameraUpdate
        var appliedId by rememberSaveable { mutableStateOf<Long?>(null) }
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val currentPadding by rememberUpdatedState(contentPadding)
        LaunchedEffect(cameraUpdate?.id) {
            if (cameraUpdate == null || cameraUpdate.id == appliedId) return@LaunchedEffect
            appliedId = cameraUpdate.id
            val camera = when (val target = cameraUpdate.target) {
                is CameraTarget.Center -> CameraOptions.Builder()
                    .center(target.point.toPoint())
                    .apply { target.zoom?.let { zoom(it) } }
                    .build()
                is CameraTarget.Fit -> if (target.points.size == 1) {
                    CameraOptions.Builder().center(target.points.single().toPoint()).zoom(SINGLE_POINT_ZOOM).build()
                } else {
                    viewportState.cameraForCoordinates(
                        coordinates = target.points.map { it.toPoint() },
                        camera = CameraOptions.Builder().bearing(0.0).pitch(0.0).build(),
                        coordinatesPadding = currentPadding.toEdgeInsets(density, layoutDirection),
                        maxZoom = MAX_FIT_ZOOM,
                        offset = null,
                    )
                }
            }
            viewportState.easeTo(camera)
        }
    }

    private fun PaddingValues.toEdgeInsets(density: Density, layoutDirection: LayoutDirection): EdgeInsets =
        with(density) {
            val margin = FIT_MARGIN.toPx().toDouble()
            EdgeInsets(
                calculateTopPadding().toPx() + margin,
                calculateLeftPadding(layoutDirection).toPx() + margin,
                calculateBottomPadding().toPx() + margin,
                calculateRightPadding(layoutDirection).toPx() + margin,
            )
        }

    private fun MarkerType.color(): Color = when (this) {
        MarkerType.SOURCE -> SOURCE_COLOR
        MarkerType.WAYPOINT -> WAYPOINT_COLOR
        MarkerType.TARGET -> TARGET_COLOR
    }

    /** Draws an arrow that points north, with a white outline so it stays visible on any map. */
    private fun createArrowBitmap(density: Density): Bitmap {
        val size = with(density) { ARROW_SIZE.toPx() }.toInt()
        val bitmap = createBitmap(size, size)
        val path = Path().apply {
            moveTo(size * 0.5f, size * 0.08f)
            lineTo(size * 0.88f, size * 0.9f)
            lineTo(size * 0.5f, size * 0.7f)
            lineTo(size * 0.12f, size * 0.9f)
            close()
        }
        val canvas = Canvas(bitmap)
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = POSITION_COLOR.toArgb() })
        canvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeWidth = size * ARROW_STROKE_RATIO
                color = android.graphics.Color.WHITE
            },
        )
        return bitmap
    }

    private fun GeoPoint.toPoint(): Point = Point.fromLngLat(longitude, latitude)

    private fun Point.toGeoPoint(): GeoPoint = GeoPoint(latitude = latitude(), longitude = longitude())

    private companion object {
        val SOURCE_COLOR = Color(0xFF2E7D32)
        val WAYPOINT_COLOR = Color(0xFFFFA000)
        val TARGET_COLOR = Color(0xFFC62828)
        val ROUTE_COLOR = Color(0xFF1E88E5)
        val POSITION_COLOR = Color(0xFF0D47A1)
        val ARROW_SIZE = 32.dp
        val FIT_MARGIN = 48.dp
        const val ARROW_STROKE_RATIO = 0.06f
        const val MARKER_RADIUS = 9.0
        const val MARKER_STROKE_WIDTH = 2.0
        const val POSITION_DOT_RADIUS = 8.0
        const val ROUTE_WIDTH = 5.0
        const val ROUTE_BORDER_WIDTH = 1.5
        const val SINGLE_POINT_ZOOM = 15.0
        const val MAX_FIT_ZOOM = 17.0
    }
}
