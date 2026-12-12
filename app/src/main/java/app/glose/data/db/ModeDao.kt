package app.glose.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import app.glose.domain.model.BuiltInMode
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ModeDao {
    @Insert
    abstract suspend fun insert(mode: ModeEntity): Long

    @Insert
    abstract suspend fun insertAll(modes: List<ModeEntity>)

    @Query("SELECT * FROM mode ORDER BY sortOrder, id")
    abstract fun observeAll(): Flow<List<ModeEntity>>

    @Query("SELECT * FROM mode WHERE id = :id")
    abstract suspend fun get(id: Long): ModeEntity?

    @Query("SELECT * FROM mode WHERE isDefault = 1 LIMIT 1")
    abstract suspend fun getDefault(): ModeEntity?

    @Query("SELECT * FROM mode WHERE builtIn = :builtIn")
    abstract suspend fun getBuiltIn(builtIn: BuiltInMode): ModeEntity?

    @Query("SELECT COUNT(*) FROM mode WHERE builtIn IS NOT NULL")
    abstract suspend fun countBuiltIn(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM mode")
    abstract suspend fun maxSortOrder(): Int

    @Query("UPDATE mode SET name = :name, template = :template WHERE id = :id")
    abstract suspend fun updateNameAndTemplate(
        id: Long,
        name: String,
        template: String,
    )

    @Query("UPDATE mode SET isDefault = (id = :id)")
    abstract suspend fun markOnlyDefault(id: Long)

    @Query("UPDATE recording SET modeId = :toId WHERE modeId = :fromId")
    abstract suspend fun reassignRecordings(
        fromId: Long,
        toId: Long,
    )

    @Query("DELETE FROM mode WHERE id = :id")
    abstract suspend fun delete(id: Long)

    /** Inserts the built-in modes only when none exist yet. */
    @Transaction
    open suspend fun seedIfEmpty(modes: List<ModeEntity>) {
        if (countBuiltIn() == 0) insertAll(modes)
    }

    /** Makes [id] the only default mode. Does nothing if [id] does not exist. */
    @Transaction
    open suspend fun setDefault(id: Long) {
        if (get(id) != null) markOnlyDefault(id)
    }

    /**
     * Deletes a custom mode. Built-in modes are never deleted. If it was the default, Learn becomes
     * the default; recordings that used it move to the default mode. Returns true if a row was deleted.
     */
    @Transaction
    open suspend fun deleteCustom(id: Long): Boolean {
        val mode = get(id) ?: return false
        if (mode.builtIn != null) return false
        if (mode.isDefault) markOnlyDefault(getBuiltIn(BuiltInMode.LEARN)!!.id)
        reassignRecordings(fromId = id, toId = getDefault()!!.id)
        delete(id)
        return true
    }
}
