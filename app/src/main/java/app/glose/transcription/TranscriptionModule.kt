package app.glose.transcription

import app.glose.whisper.NativeWhisperEngine
import app.glose.whisper.WhisperEngine
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class TranscriptionModule {
    @Binds
    abstract fun audioDecoder(impl: MediaCodecAudioDecoder): AudioDecoder

    companion object {
        /** Unscoped: each transcription gets its own engine and releases it when done. */
        @Provides
        fun whisperEngine(): WhisperEngine = NativeWhisperEngine()
    }
}
