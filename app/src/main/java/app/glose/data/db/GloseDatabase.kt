package app.glose.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [RecordingEntity::class, SegmentEntity::class, ModeEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class GloseDatabase : RoomDatabase() {
    abstract fun recordingDao(): RecordingDao

    abstract fun segmentDao(): SegmentDao

    abstract fun modeDao(): ModeDao

    companion object {
        const val NAME = "glose.db"
    }
}
