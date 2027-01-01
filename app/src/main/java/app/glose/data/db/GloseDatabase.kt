package app.glose.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [RecordingEntity::class, SegmentEntity::class, ModeEntity::class, SpeakerEntity::class, AiAnswerEntity::class],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
    exportSchema = true,
)
abstract class GloseDatabase : RoomDatabase() {
    abstract fun recordingDao(): RecordingDao

    abstract fun segmentDao(): SegmentDao

    abstract fun modeDao(): ModeDao

    abstract fun speakerDao(): SpeakerDao

    abstract fun aiAnswerDao(): AiAnswerDao

    companion object {
        const val NAME = "glose.db"
    }
}
