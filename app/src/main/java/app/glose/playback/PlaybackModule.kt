package app.glose.playback

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Unscoped, so every `Provider.get()` is a new player. */
@Module
@InstallIn(SingletonComponent::class)
abstract class PlaybackModule {
    @Binds
    abstract fun audioPlayer(impl: MediaAudioPlayer): AudioPlayer
}
