package app.glose.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.glose.ui.theme.GloseNavigationBar
import app.glose.ui.theme.GloseTheme
import app.glose.ui.theme.NavItem

object Routes {
    const val RECORDINGS = "recordings"
    const val PEOPLE = "people"
    const val SETTINGS = "settings"
    const val RECORDING = "recording" // S03
    const val TRANSCRIPT = "transcript/{recordingId}" // S04
    const val SPEAKERS = "speakers/{recordingId}" // S08
    const val MODE_EDITOR = "modes/{modeId}" // S06

    fun transcript(id: Long) = "transcript/$id"

    fun speakers(id: Long) = "speakers/$id"

    fun modeEditor(id: Long) = "modes/$id"
}

private data class Tab(
    val route: String,
    val label: String,
    val glyph: String,
)

private val tabs =
    listOf(
        Tab(Routes.RECORDINGS, "Recordings", "●"),
        Tab(Routes.PEOPLE, "People", "◐"),
        Tab(Routes.SETTINGS, "Settings", "⚙"),
    )

@Composable
fun GloseApp(
    recordings: @Composable (onOpenTranscript: (Long) -> Unit, onRecord: () -> Unit) -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val route =
        navController
            .currentBackStackEntryAsState()
            .value
            ?.destination
            ?.route
    val selected = tabs.indexOfFirst { it.route == route }
    val back: () -> Unit = { navController.popBackStack() }
    Scaffold(
        containerColor = GloseTheme.colors.paper,
        bottomBar = {
            if (selected >= 0) {
                GloseNavigationBar(
                    items = tabs.map { tab -> NavItem(tab.label, { Text(tab.glyph) }) },
                    selectedIndex = selected,
                    onSelect = { i ->
                        navController.navigate(tabs[i].route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(navController, startDestination = Routes.RECORDINGS, modifier = Modifier.padding(innerPadding)) {
            composable(Routes.RECORDINGS) {
                recordings(
                    { id -> navController.navigate(Routes.transcript(id)) },
                    { navController.navigate(Routes.RECORDING) },
                )
            }
            composable(Routes.PEOPLE) { PlaceholderScreen("People") }
            composable(Routes.SETTINGS) { PlaceholderScreen("Settings") }
            composable(Routes.RECORDING) { PlaceholderScreen("Recording", back) }
            composable(Routes.TRANSCRIPT, listOf(navArgument("recordingId") { type = NavType.LongType })) {
                PlaceholderScreen("Transcript", back)
            }
            composable(Routes.SPEAKERS, listOf(navArgument("recordingId") { type = NavType.LongType })) {
                PlaceholderScreen("Name speakers", back)
            }
            composable(Routes.MODE_EDITOR, listOf(navArgument("modeId") { type = NavType.LongType })) {
                PlaceholderScreen("Mode", back)
            }
        }
    }
}
