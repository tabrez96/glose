package app.glose.domain.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class AiDomainTest {
    @Test
    fun `mask keeps the prefix and the last four characters only`() {
        assertEquals("sk-ant-••••••••Q7xk", maskKey("sk-ant-api03-abcdefghijklmnopQ7xk"))
        assertEquals("sk-proj-••••••••m2Rf", maskKey(" sk-proj-SECRETSECRETSECRETm2Rf "))
        assertFalse(maskKey("sk-proj-SECRETSECRETSECRETm2Rf").contains("SECRET"))
    }

    @Test
    fun `short keys are fully hidden`() {
        assertEquals("••••••••", maskKey("abc"))
    }

    @Test
    fun `an unknown model id falls back to the provider default`() {
        assertEquals(AiProvider.CLAUDE.defaultModel, AiProvider.CLAUDE.model("gone"))
        assertEquals("Opus 5.5", AiProvider.CLAUDE.model("claude-opus-5-5").label)
    }

    @Test
    fun `http statuses map to failures`() {
        assertEquals(AiFailure.BAD_KEY, AiFailure.fromHttpStatus(401))
        assertEquals(AiFailure.BAD_KEY, AiFailure.fromHttpStatus(403))
        assertEquals(AiFailure.RATE_LIMIT, AiFailure.fromHttpStatus(429))
        assertEquals(AiFailure.TOO_LONG, AiFailure.fromHttpStatus(413))
        assertEquals(AiFailure.SERVER, AiFailure.fromHttpStatus(529))
        assertEquals(AiFailure.BAD_REQUEST, AiFailure.fromHttpStatus(400))
        assertEquals(AiFailure.OTHER, AiFailure.fromHttpStatus(418))
        assertEquals(AiFailure.OTHER, AiFailure.fromName("nope"))
    }

    @Test
    fun `every failure says nothing is lost and names the provider`() {
        AiFailure.entries.forEach {
            assertTrue(it.reassurance.contains("Nothing is lost"))
            assertTrue(it.title(AiProvider.CLAUDE).isNotBlank() && it.detail(AiProvider.OPENAI).isNotBlank())
        }
        assertEquals("Claude didn't accept your key", AiFailure.BAD_KEY.title(AiProvider.CLAUDE))
    }

    @Test
    fun `answer time is relative to today`() {
        val zone = ZoneId.of("UTC")
        val now = Instant.parse("2027-01-01T12:00:00Z")
        val morning = Instant.parse("2027-01-01T10:52:00Z").toEpochMilli()
        val earlier = Instant.parse("2026-12-30T09:05:00Z").toEpochMilli()
        assertEquals("today 10:52", answerTime(morning, now, zone, Locale.UK))
        assertEquals("30 Dec 09:05", answerTime(earlier, now, zone, Locale.UK))
        assertEquals("1 AI answer", answersCountText(1))
        assertEquals("2 AI answers", answersCountText(2))
    }
}
