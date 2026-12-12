package app.glose.data

import app.glose.data.db.ModeDao
import app.glose.data.db.ModeEntity
import app.glose.data.db.toDomain
import app.glose.domain.model.BuiltInMode
import app.glose.domain.model.Mode
import app.glose.domain.prompt.BuiltInTemplates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

fun originalName(mode: BuiltInMode): String =
    when (mode) {
        BuiltInMode.LEARN -> "Learn"
        BuiltInMode.MEETING -> "Meeting"
    }

internal fun builtInModes(): List<ModeEntity> =
    listOf(
        ModeEntity(name = "Learn", template = BuiltInTemplates.LEARN, builtIn = BuiltInMode.LEARN, isDefault = true, sortOrder = 0),
        ModeEntity(name = "Meeting", template = BuiltInTemplates.MEETING, builtIn = BuiltInMode.MEETING, isDefault = false, sortOrder = 1),
    )

@Singleton
class ModeRepository
    @Inject
    constructor(
        private val modeDao: ModeDao,
    ) {
        /** Seeds Learn (default) and Meeting the first time; later calls do nothing. */
        suspend fun ensureSeeded() = modeDao.seedIfEmpty(builtInModes())

        fun observeModes(): Flow<List<Mode>> =
            flow {
                ensureSeeded()
                emitAll(modeDao.observeAll().map { list -> list.map { it.toDomain() } })
            }

        suspend fun getMode(id: Long): Mode? = modeDao.get(id)?.toDomain()

        suspend fun getDefault(): Mode {
            ensureSeeded()
            return modeDao.getDefault()!!.toDomain()
        }

        /** New custom mode, never the default, placed last. Returns its id. */
        suspend fun createCustom(
            name: String,
            template: String,
        ): Long {
            ensureSeeded()
            return modeDao.insert(
                ModeEntity(
                    name = name,
                    template = template,
                    builtIn = null,
                    isDefault = false,
                    sortOrder = modeDao.maxSortOrder() + 1,
                ),
            )
        }

        suspend fun updateNameAndTemplate(
            id: Long,
            name: String,
            template: String,
        ) = modeDao.updateNameAndTemplate(id, name, template)

        suspend fun setDefault(id: Long) = modeDao.setDefault(id)

        /** Restores a built-in mode's original name and template. Does nothing for custom modes. */
        suspend fun resetToOriginal(id: Long) {
            val mode = modeDao.get(id) ?: return
            val builtIn = mode.builtIn ?: return
            modeDao.updateNameAndTemplate(id, originalName(builtIn), BuiltInTemplates.forMode(builtIn))
        }

        suspend fun deleteCustom(id: Long): Boolean = modeDao.deleteCustom(id)
    }
