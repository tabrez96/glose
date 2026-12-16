package app.glose.ui.welcome

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.glose.domain.model.ModelStatus
import app.glose.domain.model.SpeechModel
import app.glose.ui.theme.GloseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WelcomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var continued = false
    private var reminder: Boolean? = null
    private var settingsOpened = false
    private var notNow = false
    private var selected: SpeechModel? = null
    private var retried = false
    private var finished = false

    private fun show(state: WelcomeUiState) =
        composeRule.setContent {
            GloseTheme {
                WelcomeScreen(
                    state = state,
                    onConsentReminderChange = { reminder = it },
                    onContinue = { continued = true },
                    onOpenSettings = { settingsOpened = true },
                    onNotNow = { notNow = true },
                    onBack = {},
                    onSelectModel = { selected = it },
                    onRetry = { retried = true },
                    onFinish = { finished = true },
                )
            }
        }

    @Test
    fun continueCallsOnContinue() {
        show(WelcomeUiState())
        composeRule.onNodeWithText("I understand, continue").performScrollTo().performClick()
        assertTrue(continued)
    }

    @Test
    fun switchTogglesReminder() {
        show(WelcomeUiState(consentReminder = true))
        composeRule.onNodeWithText("Remind me each time I start recording").performClick()
        assertEquals(false, reminder)
    }

    @Test
    fun micDeniedButtonsCallBack() {
        show(WelcomeUiState(step = WelcomeStep.MIC_DENIED))
        composeRule.onNodeWithText("Open phone settings").performClick()
        composeRule.onNodeWithText("Not now").performClick()
        assertTrue(settingsOpened)
        assertTrue(notNow)
    }

    @Test
    fun modelCardsSelect() {
        show(WelcomeUiState(step = WelcomeStep.MODEL))
        composeRule.onNodeWithText("Small").performScrollTo().performClick()
        assertEquals(SpeechModel.SMALL, selected)
    }

    @Test
    fun failedCardRetries() {
        show(WelcomeUiState(step = WelcomeStep.MODEL, modelStatus = ModelStatus.Failed))
        composeRule.onNodeWithText("Download stopped. Try again").performScrollTo().performClick()
        assertTrue(retried)
    }

    @Test
    fun startUsingIsEnabledWhileDownloading() {
        show(WelcomeUiState(step = WelcomeStep.MODEL, modelStatus = ModelStatus.Downloading(1, 10)))
        composeRule
            .onNodeWithText("Start using Glose")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        assertTrue(finished)
        assertFalse(retried)
    }
}
