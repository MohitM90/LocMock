package de.mohit.locmock.core.ui.compose.components

import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.window.core.layout.WindowSizeClass

/**
 * The top app bar of a top-level destination. It shows the title large while the window is tall
 * enough and switches to a small top app bar in short windows, e.g. a phone in landscape, so the
 * content keeps enough room.
 *
 * @param title The destination's title.
 * @param scrollBehavior The scroll behavior that collapses the large top app bar while the content
 * is scrolled.
 * @param modifier The modifier for the top app bar.
 */
@Composable
fun TopLevelTopAppBar(title: String, scrollBehavior: TopAppBarScrollBehavior, modifier: Modifier = Modifier) {
    val isTallWindow = currentWindowAdaptiveInfoV2().windowSizeClass
        .isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)
    if (isTallWindow) {
        LargeTopAppBar(title = { Text(title) }, modifier = modifier, scrollBehavior = scrollBehavior)
    } else {
        TopAppBar(title = { Text(title) }, modifier = modifier, scrollBehavior = scrollBehavior)
    }
}