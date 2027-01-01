package app.glose.data.ai

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.glose.domain.ai.AiProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLog
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ApiKeyStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val key = "sk-ant-api03-VERYSECRETVALUEQ7xk"
    private val cipher = FakeKeyCipher()

    private fun TestScope.dataStore() = PreferenceDataStoreFactory.create(scope = backgroundScope) { File(tmp.root, "keys.preferences_pb") }

    @Test
    fun keyIsEncryptedAtRest() =
        runTest {
            val store = dataStore()
            ApiKeyStore(store, cipher).save(AiProvider.CLAUDE, "  $key ")
            assertEquals(listOf(key), cipher.seen)
            val stored =
                store.data
                    .first()
                    .asMap()
                    .values
                    .joinToString { it.toString() }
            assertFalse(stored.contains("VERYSECRET"))
            assertFalse(stored.contains(key))
            val onDisk =
                tmp.root
                    .walk()
                    .filter { it.isFile }
                    .joinToString { String(it.readBytes(), Charsets.ISO_8859_1) }
            assertFalse(onDisk.contains("VERYSECRET"))
        }

    @Test
    fun keyComesBackPlainAndIsShownMasked() =
        runTest {
            val keys = ApiKeyStore(dataStore(), cipher)
            keys.save(AiProvider.CLAUDE, key)
            assertEquals(key, keys.key(AiProvider.CLAUDE))
            val claude = keys.config(AiProvider.CLAUDE)
            assertEquals("sk-ant-••••••••Q7xk", claude.maskedKey)
            assertTrue(claude.hasKey)
            assertFalse(keys.config(AiProvider.OPENAI).hasKey)
            assertNull(keys.key(AiProvider.OPENAI))
        }

    @Test
    fun nothingIsLogged() =
        runTest {
            val keys = ApiKeyStore(dataStore(), cipher)
            keys.save(AiProvider.CLAUDE, key)
            keys.key(AiProvider.CLAUDE)
            keys.observe().first()
            keys.remove(AiProvider.CLAUDE)
            assertTrue(
                ShadowLog.getLogs().none {
                    it.msg.orEmpty().contains("VERYSECRET") ||
                        it.throwable
                            ?.message
                            .orEmpty()
                            .contains("VERYSECRET")
                },
            )
        }

    @Test
    fun removeDeletesTheKeyAndTheConfirmation() =
        runTest {
            val keys = ApiKeyStore(dataStore(), cipher)
            keys.save(AiProvider.OPENAI, "sk-proj-abcdefghijklmnop")
            keys.confirmSend(AiProvider.OPENAI)
            assertTrue(keys.config(AiProvider.OPENAI).sendConfirmed)
            keys.remove(AiProvider.OPENAI)
            assertNull(keys.key(AiProvider.OPENAI))
            assertFalse(keys.config(AiProvider.OPENAI).sendConfirmed)
        }

    @Test
    fun modelDefaultsAndPersists() =
        runTest {
            val keys = ApiKeyStore(dataStore(), cipher)
            assertEquals(AiProvider.CLAUDE.defaultModel, keys.config(AiProvider.CLAUDE).model)
            val opus = AiProvider.CLAUDE.models[1]
            keys.setModel(AiProvider.CLAUDE, opus)
            assertEquals(opus, keys.config(AiProvider.CLAUDE).model)
        }

    @Test
    fun aKeyThatCannotBeDecryptedCountsAsMissing() =
        runTest {
            val keys = ApiKeyStore(dataStore(), cipher)
            keys.save(AiProvider.CLAUDE, key)
            cipher.broken = true
            assertNull(keys.key(AiProvider.CLAUDE))
            assertFalse(keys.config(AiProvider.CLAUDE).hasKey)
        }
}
