package app.glose.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal val Ink = Color(0xFF1D2440)
internal val Navy = Color(0xFF1D2B4F)
internal val Paper = Color(0xFFFBF8F3)
internal val White = Color(0xFFFFFFFF)
internal val Line = Color(0xFFE6E0D6)
internal val Muted = Color(0xFF5B6178)
internal val Highlighter = Color(0xFFF2B544)
internal val HighlightSoft = Color(0xFFFCEBC4)
internal val RecordRed = Color(0xFFC8442F)
internal val Danger = Color(0xFFB3261E)
internal val SuccessSoft = Color(0xFFDDF1E4)
internal val SuccessText = Color(0xFF14532D)
internal val SpeakerColors =
    listOf(Color(0xFF3B6E8F), Color(0xFF8A5A2B), Color(0xFF6B4FA0), Color(0xFF2F7A5B))

@Immutable
data class GloseColors(
    val paper: Color,
    val surface: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val primary: Color,
    val onPrimary: Color,
    val highlightedWord: Color,
    val highlightedWordText: Color,
    val playingSegment: Color,
    val playingSegmentBorder: Color,
    val neutral: Color,
    val highlighter: Color,
    val record: Color,
    val onRecord: Color,
    val danger: Color,
    val dangerSoft: Color,
    val dangerText: Color,
    val successSoft: Color,
    val successText: Color,
    val voicesSoft: Color,
    val voicesText: Color,
    val speakers: List<Color>,
    val isDark: Boolean,
)

val LightGloseColors =
    GloseColors(
        paper = Paper,
        surface = White,
        line = Line,
        ink = Ink,
        muted = Muted,
        primary = Navy,
        onPrimary = White,
        highlightedWord = HighlightSoft,
        highlightedWordText = Ink,
        playingSegment = Color(0xFFFFF4DA),
        playingSegmentBorder = Highlighter,
        neutral = Color(0xFFEEF0F6),
        highlighter = Highlighter,
        record = RecordRed,
        onRecord = White,
        danger = Danger,
        dangerSoft = Color(0xFFFBE4E1),
        dangerText = Danger,
        successSoft = SuccessSoft,
        successText = SuccessText,
        // Not in ux.md; taken from the "Name 1 new voice" chip in S02 screen.png.
        voicesSoft = Color(0xFFE9E1F7),
        voicesText = Color(0xFF4B2E83),
        speakers = SpeakerColors,
        isDark = false,
    )

val DarkGloseColors =
    GloseColors(
        paper = Color(0xFF14182A),
        surface = Color(0xFF1E2338),
        line = Color(0xFF343A55),
        ink = Color(0xFFF2EFE8),
        muted = Color(0xFFB7BBCC),
        primary = Highlighter,
        onPrimary = Ink,
        highlightedWord = Color(0xFF5A4414),
        highlightedWordText = Color(0xFFFFF3D6),
        playingSegment = Color(0xFF3A3118),
        playingSegmentBorder = Highlighter,
        neutral = Color(0xFF2A3050),
        highlighter = Highlighter,
        record = RecordRed,
        onRecord = White,
        danger = Danger,
        // Not in ux.md; Failed chip, matching the dark success chip approach.
        dangerSoft = Color(0xFF4A2220),
        dangerText = Color(0xFFF7C6C0),
        // Not in ux.md; taken from the Ready chip in S02 states/dark.png.
        successSoft = Color(0xFF1F3A2A),
        successText = Color(0xFFBFE5CC),
        // Not in ux.md; dark pair for the violet chip, matching the dark success chip approach.
        voicesSoft = Color(0xFF382C5A),
        voicesText = Color(0xFFDDD0F7),
        speakers = SpeakerColors,
        isDark = true,
    )

val LocalGloseColors = staticCompositionLocalOf { LightGloseColors }

internal fun GloseColors.toColorScheme(): ColorScheme =
    (if (isDark) darkColorScheme() else lightColorScheme()).copy(
        primary = primary,
        onPrimary = onPrimary,
        background = paper,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = neutral,
        onSurfaceVariant = muted,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        outline = line,
        outlineVariant = line,
        secondaryContainer = highlightedWord,
        onSecondaryContainer = ink,
        error = danger,
        onError = Color.White,
    )
