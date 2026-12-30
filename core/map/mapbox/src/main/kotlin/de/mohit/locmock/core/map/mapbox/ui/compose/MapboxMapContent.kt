package de.mohit.locmock.core.map.mapbox.ui.compose

import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.google.gson.JsonPrimitive
import com.mapbox.android.gestures.MoveGestureDetector
import com.mapbox.android.gestures.RotateGestureDetector
import com.mapbox.android.gestures.ShoveGestureDetector
import com.mapbox.android.gestures.StandardScaleGestureDetector
import com.mapbox.geojson.MultiPoint
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraState
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.MapboxMapComposable
import com.mapbox.maps.extension.compose.animation.viewport.MapViewportState
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.generated.CircleAnnotation
import com.mapbox.maps.extension.compose.annotation.generated.PointAnnotationGroup
import com.mapbox.maps.extension.compose.annotation.generated.PolylineAnnotation
import com.mapbox.maps.extension.compose.style.standard.MapboxStandardStyle
import com.mapbox.maps.plugin.animation.CameraAnimationsLifecycleListener
import com.mapbox.maps.plugin.animation.CameraAnimatorType
import com.mapbox.maps.plugin.animation.MapAnimationOwnerRegistry
import com.mapbox.maps.plugin.animation.camera
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationOptions
import com.mapbox.maps.plugin.gestures.OnMapLongClickListener
import com.mapbox.maps.plugin.gestures.OnMoveListener
import com.mapbox.maps.plugin.gestures.OnRotateListener
import com.mapbox.maps.plugin.gestures.OnScaleListener
import com.mapbox.maps.plugin.gestures.OnShoveListener
import com.mapbox.maps.plugin.gestures.gestures
import com.mapbox.maps.plugin.viewport.ViewportStatus
import com.mapbox.maps.plugin.viewport.data.DefaultViewportTransitionOptions
import com.mapbox.maps.plugin.viewport.data.OverviewViewportStateOptions
import com.mapbox.maps.plugin.viewport.data.ViewportStatusChangeReason
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.map.api.models.CameraTarget
import de.mohit.locmock.core.map.api.models.MapContentState
import de.mohit.locmock.core.map.api.models.MapMarker
import de.mohit.locmock.core.map.api.models.MarkerType
import de.mohit.locmock.core.map.api.models.SimulatedPosition
import de.mohit.locmock.core.map.api.ui.MapContent
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * [MapContent] of the Mapbox app, rendered with the Mapbox Maps SDK.
 *
 * Markers differ in shape as well as color (green circle source, amber diamond waypoints, red
 * square target), so they stay distinguishable with color-vision deficiencies. The route is a blue
 * line, and the simulated position is an arrow that points in its bearing, or a dot without one.
 * The Mapbox logo, attribution, compass and scale bar are placed inside the ornament padding, so
 * overlaying controls never cover them.
 */
class MapboxMapContent @Inject constructor() : MapContent {

    @Composable
    override fun Map(
        state: MapContentState,
        onLongPress: (GeoPoint) -> Unit,
        onMarkerClick: (MapMarker) -> Unit,
        onCameraMove: () -> Unit,
        contentPadding: PaddingValues,
        ornamentPadding: PaddingValues,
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
            compass = { Compass(contentPadding = ornamentPadding) },
            scaleBar = { ScaleBar(contentPadding = ornamentPadding) },
            logo = { Logo(contentPadding = ornamentPadding) },
            attribution = { Attribution(contentPadding = ornamentPadding) },
            mapViewportState = viewportState,
            onMapLongClickListener = longClickListener,
            style = { MapboxStandardStyle() }
        ) {
            CameraGestureEffect(onCameraMove)
            state.route?.let { route ->
                PolylineAnnotation(points = route.points.map { it.toPoint() }) {
                    lineColor = ROUTE_COLOR
                    lineWidth = ROUTE_WIDTH
                    lineBorderColor = Color.White
                    lineBorderWidth = ROUTE_BORDER_WIDTH
                }
            }
            Markers(state.markers, onMarkerClick)
            state.simulatedPosition?.let { position ->
                SimulatedPositionMarker(position, viewportState)
            }
        }
    }

    /**
     * Renders all markers in one symbol layer and reports taps on them. Each [MarkerType] has its
     * own shape as well as its own color, so the roles stay distinguishable without color vision.
     * The markers always show, even where they overlap each other or map labels.
     */
    @Composable
    @MapboxMapComposable
    private fun Markers(markers: List<MapMarker>, onMarkerClick: (MapMarker) -> Unit) {
        val currentMarkers by rememberUpdatedState(markers)
        val currentOnMarkerClick by rememberUpdatedState(onMarkerClick)
        val density = LocalDensity.current
        val icons = remember(density) { MarkerType.entries.associateWith { createMarkerBitmap(it, density) } }
        val annotations = remember(markers, icons) {
            markers.map { marker ->
                PointAnnotationOptions()
                    .withPoint(marker.position.toPoint())
                    .withIconImage(icons.getValue(marker.type))
                    .withSymbolSortKey(marker.type.sortKey())
                    .withData(JsonPrimitive(marker.id))
            }
        }
        PointAnnotationGroup(annotations = annotations) {
            iconAllowOverlap = true
            iconIgnorePlacement = true
            interactionsState.onClicked { annotation ->
                val id = annotation.getData()?.asString
                val marker = currentMarkers.firstOrNull { it.id == id } ?: return@onClicked false
                currentOnMarkerClick(marker)
                true
            }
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
                circleStrokeWidth = POSITION_STROKE_WIDTH
            }
            return
        }
        val density = LocalDensity.current
        val arrow = remember(density) { createArrowBitmap(density) }
        val mapBearing = viewportState.cameraState?.bearing ?: 0.0
        val annotation = PointAnnotationOptions()
            .withPoint(position.position.toPoint())
            .withIconImage(arrow)
            .withIconRotate(bearing - mapBearing)
        PointAnnotationGroup(annotations = listOf(annotation)) {
            iconAllowOverlap = true
            iconIgnorePlacement = true
        }
    }

    /**
     * Reports the start of every camera gesture to [onCameraMove]: panning, pinching, rotating, and
     * tilting the map, as well as the animated gestures such as a double tap or a fling.
     */
    @Composable
    @MapboxMapComposable
    private fun CameraGestureEffect(onCameraMove: () -> Unit) {
        val currentOnCameraMove by rememberUpdatedState(onCameraMove)
        MapEffect(Unit) { mapView ->
            val gestures = mapView.gestures
            val camera = mapView.camera
            val moveListener = object : OnMoveListener {
                override fun onMoveBegin(detector: MoveGestureDetector) = currentOnCameraMove()
                override fun onMove(detector: MoveGestureDetector): Boolean = false
                override fun onMoveEnd(detector: MoveGestureDetector) = Unit
            }
            val scaleListener = object : OnScaleListener {
                override fun onScaleBegin(detector: StandardScaleGestureDetector) = currentOnCameraMove()
                override fun onScale(detector: StandardScaleGestureDetector) = Unit
                override fun onScaleEnd(detector: StandardScaleGestureDetector) = Unit
            }
            val rotateListener = object : OnRotateListener {
                override fun onRotateBegin(detector: RotateGestureDetector) = currentOnCameraMove()
                override fun onRotate(detector: RotateGestureDetector) = Unit
                override fun onRotateEnd(detector: RotateGestureDetector) = Unit
            }
            val shoveListener = object : OnShoveListener {
                override fun onShoveBegin(detector: ShoveGestureDetector) = currentOnCameraMove()
                override fun onShove(detector: ShoveGestureDetector) = Unit
                override fun onShoveEnd(detector: ShoveGestureDetector) = Unit
            }
            val animationListener = object : CameraAnimationsLifecycleListener {
                override fun onAnimatorStarting(type: CameraAnimatorType, animator: ValueAnimator, owner: String?) {
                    if (owner == MapAnimationOwnerRegistry.GESTURES) currentOnCameraMove()
                }

                override fun onAnimatorInterrupting(
                    type: CameraAnimatorType,
                    runningAnimator: ValueAnimator,
                    runningAnimatorOwner: String?,
                    newAnimator: ValueAnimator,
                    newAnimatorOwner: String?,
                ) = Unit

                override fun onAnimatorEnding(type: CameraAnimatorType, animator: ValueAnimator, owner: String?) = Unit

                override fun onAnimatorCancelling(type: CameraAnimatorType, animator: ValueAnimator, owner: String?) = Unit
            }
            gestures.addOnMoveListener(moveListener)
            gestures.addOnScaleListener(scaleListener)
            gestures.addOnRotateListener(rotateListener)
            gestures.addOnShoveListener(shoveListener)
            camera.addCameraAnimationsLifecycleListener(animationListener)
            try {
                awaitCancellation()
            } finally {
                gestures.removeOnMoveListener(moveListener)
                gestures.removeOnScaleListener(scaleListener)
                gestures.removeOnRotateListener(rotateListener)
                gestures.removeOnShoveListener(shoveListener)
                camera.removeCameraAnimationsLifecycleListener(animationListener)
            }
        }
    }

    /**
     * Applies the [MapContentState.cameraUpdate] once per new id. The applied id survives
     * configuration changes, so rotating the device does not move the camera back.
     *
     * The target is shown through the SDK's overview viewport state, which keeps it within the area
     * the overlays leave visible. Every target moves the camera within [CAMERA_TRANSITION_MILLIS],
     * so a far jump such as the route overview is as quick as centering on a nearby location. The
     * overlays can change their size after the update, e.g. when the editor panel is measured,
     * shows more content, or the device is rotated, so the target is fitted again whenever the
     * [contentPadding] changes, until the user moves the map. Whether the fitting is still active
     * survives configuration changes too, so it resumes after a rotation.
     */
    @Composable
    private fun CameraUpdateEffect(
        state: MapContentState,
        viewportState: MapViewportState,
        contentPadding: PaddingValues,
    ) {
        val cameraUpdate = state.cameraUpdate
        var appliedId by rememberSaveable { mutableStateOf<Long?>(null) }
        var fittingId by rememberSaveable { mutableStateOf<Long?>(null) }
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val currentPadding by rememberUpdatedState(contentPadding)
        LaunchedEffect(cameraUpdate?.id) {
            if (cameraUpdate == null) return@LaunchedEffect
            if (cameraUpdate.id == appliedId && cameraUpdate.id != fittingId) return@LaunchedEffect
            appliedId = cameraUpdate.id
            fittingId = cameraUpdate.id
            val currentCamera = viewportState.cameraState
            val fitting = launch {
                snapshotFlow { currentPadding }.collect { padding ->
                    val options = cameraUpdate.target.toOverviewOptions(
                        currentCamera = currentCamera,
                        overlays = padding.toEdgeInsets(density, layoutDirection),
                        fitMargin = with(density) { FIT_MARGIN.toPx().toDouble() },
                    )
                    viewportState.transitionToOverviewState(options, TRANSITION_OPTIONS)
                }
            }
            // The first value is the status before this update, which may stem from an earlier gesture.
            snapshotFlow { viewportState.mapViewportStatus to viewportState.mapViewportStatusChangedReason }
                .drop(1)
                .first { (status, reason) ->
                    status == ViewportStatus.Idle && reason == ViewportStatusChangeReason.USER_INTERACTION
                }
            fittingId = null
            fitting.cancel()
        }
    }

    /**
     * Describes how the overview viewport state shows this target. The overlays become the camera
     * padding, so the target is centered in the visible area rather than on the whole map. Several
     * points are fitted with a margin to the overlays, facing north and without tilt. A single point
     * is centered at a street-level zoom, and a centered point keeps the current bearing and tilt.
     *
     * @param currentCamera The camera when the update arrived, or `null` if the map is not ready.
     * @param overlays The insets of the overlays on top of the map, in pixels.
     * @param fitMargin The margin between fitted points and the overlays, in pixels.
     */
    private fun CameraTarget.toOverviewOptions(
        currentCamera: CameraState?,
        overlays: EdgeInsets,
        fitMargin: Double,
    ): OverviewViewportStateOptions {
        val builder = OverviewViewportStateOptions.Builder()
            .padding(overlays)
            .geometryPadding(NO_PADDING)
            .animationDurationMs(CAMERA_TRANSITION_MILLIS)
        return when (this) {
            is CameraTarget.Center -> builder
                .geometry(point.toPoint())
                .maxZoom(zoom ?: currentCamera?.zoom ?: SINGLE_POINT_ZOOM)
                .bearing(currentCamera?.bearing ?: 0.0)
                .pitch(currentCamera?.pitch ?: 0.0)
            is CameraTarget.Fit -> if (points.size == 1) {
                builder
                    .geometry(points.single().toPoint())
                    .maxZoom(SINGLE_POINT_ZOOM)
            } else {
                builder
                    .geometry(MultiPoint.fromLngLats(points.map { it.toPoint() }))
                    .geometryPadding(EdgeInsets(fitMargin, fitMargin, fitMargin, fitMargin))
                    .maxZoom(MAX_FIT_ZOOM)
            }.bearing(0.0).pitch(0.0)
        }.build()
    }

    private fun PaddingValues.toEdgeInsets(density: Density, layoutDirection: LayoutDirection): EdgeInsets =
        with(density) {
            EdgeInsets(
                calculateTopPadding().toPx().toDouble(),
                calculateLeftPadding(layoutDirection).toPx().toDouble(),
                calculateBottomPadding().toPx().toDouble(),
                calculateRightPadding(layoutDirection).toPx().toDouble(),
            )
        }

    private fun MarkerType.color(): Color = when (this) {
        MarkerType.SOURCE -> SOURCE_COLOR
        MarkerType.WAYPOINT -> WAYPOINT_COLOR
        MarkerType.TARGET -> TARGET_COLOR
    }

    /** Draws source and target above waypoints where markers overlap. */
    private fun MarkerType.sortKey(): Double = when (this) {
        MarkerType.WAYPOINT -> 0.0
        MarkerType.SOURCE, MarkerType.TARGET -> 1.0
    }

    /**
     * Draws the marker of [type] in its color and shape, with a white outline so it stays visible
     * on any map: a circle for the source, a diamond for waypoints and a square for the target.
     */
    private fun createMarkerBitmap(type: MarkerType, density: Density): Bitmap {
        val size = with(density) { MARKER_SIZE.toPx() }
        val stroke = with(density) { MARKER_STROKE_WIDTH.toPx() }
        val bitmap = createBitmap(size.toInt(), size.toInt())
        val center = size / 2
        val extent = center - stroke
        val path = Path().apply {
            when (type) {
                MarkerType.SOURCE -> addCircle(center, center, extent, Path.Direction.CW)
                MarkerType.WAYPOINT -> {
                    moveTo(center, center - extent)
                    lineTo(center + extent, center)
                    lineTo(center, center + extent)
                    lineTo(center - extent, center)
                    close()
                }
                MarkerType.TARGET -> {
                    val half = extent * SQUARE_EXTENT_RATIO
                    addRect(center - half, center - half, center + half, center + half, Path.Direction.CW)
                }
            }
        }
        val canvas = Canvas(bitmap)
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = type.color().toArgb() })
        canvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
                strokeWidth = stroke
                color = android.graphics.Color.WHITE
            },
        )
        return bitmap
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
        val NO_PADDING = EdgeInsets(0.0, 0.0, 0.0, 0.0)
        val TRANSITION_OPTIONS: DefaultViewportTransitionOptions = DefaultViewportTransitionOptions.Builder()
            .maxDurationMs(CAMERA_TRANSITION_MILLIS)
            .build()
        val MARKER_SIZE = 24.dp
        val MARKER_STROKE_WIDTH = 2.dp
        const val ARROW_STROKE_RATIO = 0.06f
        const val POSITION_STROKE_WIDTH = 2.0
        const val POSITION_DOT_RADIUS = 8.0
        const val SQUARE_EXTENT_RATIO = 0.8f
        const val ROUTE_WIDTH = 5.0
        const val ROUTE_BORDER_WIDTH = 1.5
        const val SINGLE_POINT_ZOOM = 15.0
        const val MAX_FIT_ZOOM = 17.0
        const val CAMERA_TRANSITION_MILLIS = 1000L
    }
}
