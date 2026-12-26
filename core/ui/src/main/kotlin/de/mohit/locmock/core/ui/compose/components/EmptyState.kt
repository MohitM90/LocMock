package de.mohit.locmock.core.ui.compose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.mohit.locmock.core.ui.R
import de.mohit.locmock.core.ui.compose.theme.LocMockTheme

/**
 * Explains why a screen has no content yet and what the user can do about it.
 *
 * @param icon The icon that illustrates the missing content.
 * @param title A short statement of what is missing.
 * @param description What the user can do to add content.
 * @param modifier The modifier for the empty state.
 */
@Composable
fun EmptyState(icon: Painter, title: String, description: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .widthIn(max = 400.dp)
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Box(modifier = Modifier.size(80.dp), contentAlignment = Alignment.Center) {
                Icon(painter = icon, contentDescription = null, modifier = Modifier.size(36.dp))
            }
        }
        Text(text = title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyStatePreview() {
    LocMockTheme {
        EmptyState(
            icon = painterResource(R.drawable.ic_info),
            title = "No simulations yet",
            description = "Create a simulation to move along a route or to stay at a single place.",
        )
    }
}
