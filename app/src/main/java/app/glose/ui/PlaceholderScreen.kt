package app.glose.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import app.glose.ui.theme.GloseTextButton
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.Spacing

/** Stands in for a screen a later ticket builds. */
@Composable
fun PlaceholderScreen(
    title: String,
    onBack: (() -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(GloseTheme.colors.paper)
            .padding(Spacing.Screen)
            .testTag("screen:$title"),
    ) {
        if (onBack != null) GloseTextButton("Back", onBack)
        Text(title, style = MaterialTheme.typography.titleMedium, color = GloseTheme.colors.ink)
    }
}
