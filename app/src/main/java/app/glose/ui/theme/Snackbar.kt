package app.glose.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun GloseSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val colors = GloseTheme.colors
    SnackbarHost(hostState, modifier) { data ->
        Snackbar(shape = GloseShapes.Card, containerColor = colors.ink, contentColor = colors.paper) {
            Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
