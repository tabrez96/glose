package app.glose.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = GloseTheme.colors.muted)
}

@Composable
internal fun ComponentGallery() {
    val colors = GloseTheme.colors
    val type = MaterialTheme.typography
    Column(
        Modifier.fillMaxSize().background(colors.paper).padding(Spacing.Screen),
        verticalArrangement = Arrangement.spacedBy(Spacing.CardGap),
    ) {
        SectionLabel("BUTTONS")
        PrimaryButton("Save", onClick = {})
        SecondaryButton("Share…", onClick = {})
        GloseTextButton("Cancel", onClick = {})
        RecordButton("Yes, start recording", onClick = {}, modifier = Modifier.fillMaxWidth())

        SectionLabel("CHIPS")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GloseChip("Learn", tone = ChipTone.Selected, onClick = {})
            GloseChip("Meeting", onClick = {})
            GloseChip("Ready", tone = ChipTone.Success)
            GloseChip("Transcribing 38%", tone = ChipTone.Progress)
        }

        SectionLabel("CARD")
        GloseCard(Modifier.fillMaxWidth()) {
            Text("Mortgage meeting with adviser", style = type.titleSmall)
            Text("10:15 · 48 min · Learn · 2 speakers", style = type.bodySmall, color = colors.muted)
            HighlightedText(
                "“…a tracker with no ERC after year two…”",
                listOf("tracker", "ERC"),
                style = type.bodyMedium,
            )
            GloseProgressBar(0.38f)
        }

        SectionLabel("SHEET")
        SheetSurface(Modifier.fillMaxWidth()) {
            Text("Has everyone agreed?", style = type.titleSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                GloseSwitch(checked = false, onCheckedChange = {})
                GloseSwitch(checked = true, onCheckedChange = {})
            }
        }

        SectionLabel("TIMER")
        Text("12:48", style = type.displayLarge)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            ExtendedRecordButton(onClick = {})
        }
        GloseNavigationBar(
            listOf(
                NavItem("Recordings") { RecordDot() },
                NavItem("People") { RecordDot() },
                NavItem("Settings") { RecordDot() },
            ),
            selectedIndex = 0,
            onSelect = {},
        )
    }
}
