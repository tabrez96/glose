package app.glose.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import app.glose.domain.vocabulary.highlightRanges

/** Text with the vocabulary [words] marked by the soft highlighter. */
@Composable
fun HighlightedText(
    text: String,
    words: Collection<String>,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = Int.MAX_VALUE,
) {
    val colors = GloseTheme.colors
    val annotated =
        remember(text, words, colors) {
            buildAnnotatedString {
                append(text)
                highlightRanges(text, words).forEach {
                    addStyle(
                        SpanStyle(background = colors.highlightedWord, color = colors.highlightedWordText),
                        it.first,
                        it.last + 1,
                    )
                }
            }
        }
    Text(
        annotated,
        modifier,
        style = style,
        color = colors.ink,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}
