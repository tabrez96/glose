package app.glose.data.ai

import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.glose.domain.ai.AiModel
import app.glose.domain.ai.AiProvider
import app.glose.domain.ai.maskKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class ProviderConfig(
    val provider: AiProvider,
    /** Like "sk-ant-••••••••Q7xk", or null when no key is saved. */
    val maskedKey: String?,
    val model: AiModel,
    /** The user has agreed once that requests go to this provider. */
    val sendConfirmed: Boolean,
) {
    val hasKey: Boolean get() = maskedKey != null
}

/** API keys, stored only as Keystore-encrypted text; the plain key exists just while it is saved or sent. */
@Singleton
class ApiKeyStore
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
        private val cipher: KeyCipher,
    ) {
        fun observe(): Flow<List<ProviderConfig>> = dataStore.data.map { prefs -> AiProvider.entries.map { config(prefs, it) } }

        suspend fun config(provider: AiProvider): ProviderConfig = observe().first().first { it.provider == provider }

        suspend fun save(
            provider: AiProvider,
            key: String,
        ) {
            val encrypted = Base64.encodeToString(cipher.encrypt(key.trim().toByteArray()), Base64.NO_WRAP)
            dataStore.edit { it[keyOf(provider)] = encrypted }
        }

        /** Removing also forgets the one-time confirmation, so a new key is confirmed again. */
        suspend fun remove(provider: AiProvider) {
            dataStore.edit {
                it.remove(keyOf(provider))
                it.remove(confirmedOf(provider))
            }
        }

        suspend fun setModel(
            provider: AiProvider,
            model: AiModel,
        ) {
            dataStore.edit { it[modelOf(provider)] = model.id }
        }

        suspend fun confirmSend(provider: AiProvider) {
            dataStore.edit { it[confirmedOf(provider)] = true }
        }

        /** The plain key, or null if none is saved or it can no longer be decrypted. */
        suspend fun key(provider: AiProvider): String? = decrypt(dataStore.data.first()[keyOf(provider)])

        private fun config(
            prefs: Preferences,
            provider: AiProvider,
        ): ProviderConfig =
            ProviderConfig(
                provider,
                decrypt(prefs[keyOf(provider)])?.let(::maskKey),
                provider.model(prefs[modelOf(provider)]),
                prefs[confirmedOf(provider)] == true,
            )

        private fun decrypt(stored: String?): String? =
            stored?.let {
                runCatching { String(cipher.decrypt(Base64.decode(it, Base64.NO_WRAP))) }.getOrNull()
            }

        private fun keyOf(provider: AiProvider) = stringPreferencesKey("ai.key.${provider.name}")

        private fun modelOf(provider: AiProvider) = stringPreferencesKey("ai.model.${provider.name}")

        private fun confirmedOf(provider: AiProvider) = booleanPreferencesKey("ai.confirmed.${provider.name}")
    }
