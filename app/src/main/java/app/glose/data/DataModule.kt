package app.glose.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.work.WorkManager
import app.glose.data.db.AiAnswerDao
import app.glose.data.db.GloseDatabase
import app.glose.data.db.ModeDao
import app.glose.data.db.RecordingDao
import app.glose.data.db.SegmentDao
import app.glose.data.db.SpeakerDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.time.Clock
import javax.inject.Qualifier
import javax.inject.Singleton

/** The private files directory of the app; audio paths are relative to it. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AppFilesDir

/** Base URL the speech models are downloaded from; ends with a slash. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ModelBaseUrl

/** Base URL the speaker-embedding model is downloaded from; ends with a slash. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SpeakerModelBaseUrl

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
    ): GloseDatabase = Room.databaseBuilder(context, GloseDatabase::class.java, GloseDatabase.NAME).build()

    @Provides
    fun recordingDao(db: GloseDatabase): RecordingDao = db.recordingDao()

    @Provides
    fun segmentDao(db: GloseDatabase): SegmentDao = db.segmentDao()

    @Provides
    fun modeDao(db: GloseDatabase): ModeDao = db.modeDao()

    @Provides
    fun speakerDao(db: GloseDatabase): SpeakerDao = db.speakerDao()

    @Provides
    fun aiAnswerDao(db: GloseDatabase): AiAnswerDao = db.aiAnswerDao()

    @Provides
    @AppFilesDir
    fun filesDir(
        @ApplicationContext context: Context,
    ): File = context.filesDir

    @Provides
    @ModelBaseUrl
    fun modelBaseUrl(): String = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/"

    @Provides
    @SpeakerModelBaseUrl
    fun speakerModelBaseUrl(): String = "https://github.com/k2-fsa/sherpa-onnx/releases/download/speaker-recongition-models/"

    @Provides
    @Singleton
    fun workManager(
        @ApplicationContext context: Context,
    ): WorkManager = WorkManager.getInstance(context)

    @Provides
    fun clock(): Clock = Clock.systemDefaultZone()

    @Provides
    @Singleton
    fun settingsDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }
}
