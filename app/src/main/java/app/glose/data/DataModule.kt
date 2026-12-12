package app.glose.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import app.glose.data.db.GloseDatabase
import app.glose.data.db.ModeDao
import app.glose.data.db.RecordingDao
import app.glose.data.db.SegmentDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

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
    @Singleton
    fun settingsDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }
}
