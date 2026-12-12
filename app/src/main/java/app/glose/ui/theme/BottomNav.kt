package app.glose.ui.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight

data class NavItem(
    val label: String,
    val icon: @Composable () -> Unit,
)

@Composable
fun GloseNavigationBar(
    items: List<NavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GloseTheme.colors
    Column(modifier) {
        HorizontalDivider(color = colors.line)
        NavigationBar(containerColor = colors.surface) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(index) },
                    icon = item.icon,
                    label = {
                        Text(
                            item.label,
                            style =
                                MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                        )
                    },
                    alwaysShowLabel = true,
                    colors =
                        NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.ink,
                            selectedTextColor = colors.ink,
                            indicatorColor = colors.highlightedWord,
                            unselectedIconColor = colors.muted,
                            unselectedTextColor = colors.muted,
                        ),
                )
            }
        }
    }
}
