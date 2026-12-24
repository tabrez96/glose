package app.glose.data.model

import app.glose.data.SettingsRepository
import app.glose.domain.model.SpeechModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Switches the speech model without a gap: the one in use stays on the device and is used until the new one has
 * downloaded.
 */
@Singleton
class ModelSwitcher
    @Inject
    constructor(
        private val settings: SettingsRepository,
        private val models: ModelRepository,
    ) {
        private val mutex = Mutex()

        suspend fun switchTo(model: SpeechModel) =
            mutex.withLock {
                val s = settings.settings.first()
                val pending = s.pendingSpeechModel
                when {
                    model == s.speechModel -> {
                        if (pending != null) {
                            models.delete(pending)
                            settings.setPendingSpeechModel(null)
                        }
                        models.download(model)
                    }

                    !models.isDownloaded(s.speechModel) -> {
                        // Nothing worth keeping: switch at once.
                        models.delete(s.speechModel)
                        settings.setSpeechModel(model)
                        settings.setPendingSpeechModel(null)
                        models.download(model)
                    }

                    models.isDownloaded(model) -> {
                        settings.setPendingSpeechModel(model)
                        promote()
                    }

                    else -> {
                        settings.setPendingSpeechModel(model)
                        models.download(model)
                    }
                }
            }

        suspend fun completeSwitch(downloaded: SpeechModel) =
            mutex.withLock {
                if (settings.settings.first().pendingSpeechModel == downloaded) promote()
            }

        private suspend fun promote() {
            val old = settings.promotePendingModel() ?: return
            models.delete(old)
        }
    }
