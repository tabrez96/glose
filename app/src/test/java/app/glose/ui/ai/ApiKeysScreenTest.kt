package app.glose.ui.ai

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.glose.data.ai.ProviderConfig
import app.glose.domain.ai.AiModel
import app.glose.domain.ai.AiProvider
import app.glose.ui.theme.GloseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class ApiKeysScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val saved = mutableListOf<Triple<AiProvider, String, AiModel>>()
    private val models = mutableListOf<Pair<AiProvider, AiModel>>()
    private val removed = mutableListOf<AiProvider>()

    private val empty =
        AiProvider.entries.map { ProviderConfig(it, null, it.defaultModel, false) }
    private val claudeSaved =
        listOf(
            ProviderConfig(AiProvider.CLAUDE, "sk-ant-••••••••Q7xk", AiProvider.CLAUDE.defaultModel, true),
            ProviderConfig(AiProvider.OPENAI, null, AiProvider.OPENAI.defaultModel, false),
        )

    private fun show(providers: List<ProviderConfig>) =
        composeRule.setContent {
            GloseTheme {
                ApiKeysScreen(
                    providers,
                    onBack = {},
                    onSaveKey = { p, k, m -> saved += Triple(p, k, m) },
                    onSelectModel = { p, m -> models += p to m },
                    onRemove = { removed += it },
                )
            }
        }

    @Test
    fun emptyStateOffersToAddEitherKey() {
        show(empty)
        composeRule.onAllNodesWithText("No key yet").assertCountEquals(2)
        composeRule.onAllNodesWithText("Add key").assertCountEquals(2)
        composeRule
            .onNodeWithText(
                "Keys are encrypted on this phone and never shared. Glose only goes online when you tap Send.",
            ).assertIsDisplayed()
    }

    @Test
    fun savedKeyIsShownMaskedWithItsModel() {
        show(claudeSaved)
        composeRule.onNodeWithText("sk-ant-••••••••Q7xk").assertIsDisplayed()
        composeRule.onNodeWithText("Saved").assertIsDisplayed()
        composeRule.onNodeWithText("Sonnet 5.5").assertIsDisplayed()
        composeRule.onNodeWithText("Opus 5.5").performClick()
        assertEquals(listOf(AiProvider.CLAUDE to AiProvider.CLAUDE.models[1]), models)
    }

    @Test
    fun savingNeedsAKeyAndDoesNotContactTheProvider() {
        show(empty)
        composeRule.onAllNodesWithText("Add key")[1].performClick()
        composeRule.onNodeWithText("Add your OpenAI key").assertIsDisplayed()
        composeRule.onNodeWithText("Save key").assertIsNotEnabled()
        composeRule.onNodeWithText("API key").performTextInput("sk-proj-abcdefghijkl")
        composeRule.onNodeWithText("Save key").assertIsEnabled().performClick()
        assertEquals(listOf(Triple(AiProvider.OPENAI, "sk-proj-abcdefghijkl", AiProvider.OPENAI.defaultModel)), saved)
    }

    @Test
    fun removeAsksFirst() {
        show(claudeSaved)
        composeRule.onNodeWithText("Remove").performClick()
        composeRule.onNodeWithText("Remove your Claude key?").assertIsDisplayed()
        assertEquals(emptyList<AiProvider>(), removed)
        composeRule.onAllNodesWithText("Remove").onLast().performClick()
        assertEquals(listOf(AiProvider.CLAUDE), removed)
    }
}
