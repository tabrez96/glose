package app.glose.transcription

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class TranscriptionModule {
    @Binds
    abstract fun audioDecoder(impl: MediaCodecAudioDecoder): AudioDecoder
}
