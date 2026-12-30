package app.glose.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [RecordingEntity::class, SegmentEntity::class, ModeEntity::class, SpeakerEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
abstract class GloseDatabase : RoomDatabase() {
    abstract fun recordingDao(): RecordingDao

    abstract fun segmentDao(): SegmentDao

    abstract fun modeDao(): ModeDao

    abstract fun speakerDao(): SpeakerDao

    companion object {
        const val NAME = "glose.db"
    }
}
