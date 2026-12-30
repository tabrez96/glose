package app.glose.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import app.glose.ui.welcome.MicDeniedScreen

object Routes {
    const val WELCOME = "welcome" // S01
    const val RECORDINGS = "recordings"
    const val PEOPLE = "people"
    const val SETTINGS = "settings"
    const val RECORDING = "recording" // S03
    const val MIC_DENIED = "mic-denied"
    const val TRANSCRIPT = "transcript/{recordingId}" // S04
    const val SPEAKERS = "speakers/{recordingId}" // S08
    const val MODE_EDITOR = "modes/{modeId}" // S06

    fun transcript(id: Long) = "transcript/$id"

    fun speakers(id: Long) = "speakers/$id"

    fun modeEditor(id: Long) = "modes/$id"

    fun newMode() = modeEditor(0L) // 0: S06 opens empty, as a new mode
}

fun startDestination(onboardingDone: Boolean): String = if (onboardingDone) Routes.RECORDINGS else Routes.WELCOME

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
    recordings: @Composable (
        onOpenTranscript: (Long) -> Unit,
        onOpenRecording: () -> Unit,
        onMicDenied: () -> Unit,
        onNameSpeakers: (Long) -> Unit,
    ) -> Unit,
    recording: @Composable (onClose: () -> Unit) -> Unit = { PlaceholderScreen("Recording", it) },
    welcome: @Composable (onDone: () -> Unit) -> Unit = {},
    transcript: @Composable (
        recordingId: Long,
        onBack: () -> Unit,
        onNameSpeakers: (Long) -> Unit,
    ) -> Unit = { _, onBack, _ -> PlaceholderScreen("Transcript", onBack) },
    settings: @Composable (
        onOpenMode: (Long) -> Unit,
        onNewMode: () -> Unit,
        onOpenPeople: () -> Unit,
    ) -> Unit = { _, _, _ -> PlaceholderScreen("Settings") },
    modeEditor: @Composable (modeId: Long, onBack: () -> Unit) -> Unit = { _, onBack -> PlaceholderScreen("Mode", onBack) },
    startDestination: String = Routes.RECORDINGS,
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
    val selectTab: (String) -> Unit = { tabRoute ->
        navController.navigate(tabRoute) {
            popUpTo(Routes.RECORDINGS) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    Scaffold(
        containerColor = GloseTheme.colors.paper,
        bottomBar = {
            if (selected >= 0) {
                GloseNavigationBar(
                    items = tabs.map { tab -> NavItem(tab.label, { Text(tab.glyph) }) },
                    selectedIndex = selected,
                    onSelect = { i -> selectTab(tabs[i].route) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(navController, startDestination = startDestination, modifier = Modifier.padding(innerPadding)) {
            composable(Routes.WELCOME) {
                welcome { navController.navigate(Routes.RECORDINGS) { popUpTo(Routes.WELCOME) { inclusive = true } } }
            }
            composable(Routes.RECORDINGS) {
                recordings(
                    { id -> navController.navigate(Routes.transcript(id)) },
                    { navController.navigate(Routes.RECORDING) { launchSingleTop = true } },
                    { navController.navigate(Routes.MIC_DENIED) },
                    { id -> navController.navigate(Routes.speakers(id)) },
                )
            }
            composable(Routes.PEOPLE) { PlaceholderScreen("People") }
            composable(Routes.SETTINGS) {
                settings(
                    { navController.navigate(Routes.modeEditor(it)) },
                    { navController.navigate(Routes.newMode()) },
                    { selectTab(Routes.PEOPLE) },
                )
            }
            composable(Routes.RECORDING) {
                recording {
                    if (!navController.popBackStack(
                            Routes.RECORDINGS,
                            inclusive = false,
                        )
                    ) {
                        navController.navigate(Routes.RECORDINGS)
                    }
                }
            }
            composable(Routes.MIC_DENIED) { MicDeniedScreen(back) }
            composable(Routes.TRANSCRIPT, listOf(navArgument("recordingId") { type = NavType.LongType })) { entry ->
                transcript(entry.arguments?.getLong("recordingId") ?: 0L, back) { id -> navController.navigate(Routes.speakers(id)) }
            }
            composable(Routes.SPEAKERS, listOf(navArgument("recordingId") { type = NavType.LongType })) {
                PlaceholderScreen("Name speakers", back)
            }
            composable(Routes.MODE_EDITOR, listOf(navArgument("modeId") { type = NavType.LongType })) { entry ->
                modeEditor(entry.arguments?.getLong("modeId") ?: 0L, back)
            }
        }
    }
}
