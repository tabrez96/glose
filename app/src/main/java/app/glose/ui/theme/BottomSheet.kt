package app.glose.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SheetSurface(
    modifier: Modifier = Modifier,
    showHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier = modifier, shape = GloseShapes.Sheet, color = GloseTheme.colors.surface) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            if (showHandle) {
                Box(Modifier.align(Alignment.CenterHorizontally)) { SheetDragHandle() }
            }
            content()
        }
    }
}

@Composable
fun SheetDragHandle() {
    Box(
        Modifier
            .padding(vertical = 12.dp)
            .size(width = 36.dp, height = 4.dp)
            .background(GloseTheme.colors.line, GloseShapes.Pill),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GloseBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = GloseShapes.Sheet,
        containerColor = GloseTheme.colors.surface,
        dragHandle = { SheetDragHandle() },
    ) {
        SheetSurface(showHandle = false, content = content)
    }
}
