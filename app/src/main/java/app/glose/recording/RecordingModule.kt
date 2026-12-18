package app.glose.recording

import android.os.SystemClock
import app.glose.transcription.TranscriptionScheduler
import app.glose.transcription.WorkManagerTranscriptionScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RecordingModule {
    @Binds
    abstract fun recorder(impl: MediaRecorderController): RecorderController

    @Binds
    abstract fun scheduler(impl: WorkManagerTranscriptionScheduler): TranscriptionScheduler

    @Binds
    abstract fun commands(impl: ServiceRecordingCommands): RecordingCommands

    companion object {
        @Provides
        fun elapsedClock(): ElapsedClock = ElapsedClock { SystemClock.elapsedRealtime() }
    }
}
