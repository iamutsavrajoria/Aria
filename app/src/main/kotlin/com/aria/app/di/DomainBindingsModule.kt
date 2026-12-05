package com.aria.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import com.aria.core.repository.PlaylistRepositoryImpl
import com.aria.core.repository.SongRepositoryImpl
import com.aria.domain.repositories.PlaylistRepository
import com.aria.domain.repositories.SongRepository
import com.aria.music.musicflow.MusicFlowFeedSource
import com.aria.music.musicflow.MusicFlowRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DomainBindingsModule {

  @Binds
  @Singleton
  abstract fun bindSongRepository(
    impl: SongRepositoryImpl,
  ): SongRepository

  @Binds
  @Singleton
  abstract fun bindPlaylistRepository(
    impl: PlaylistRepositoryImpl,
  ): PlaylistRepository

  @Binds
  @Singleton
  abstract fun bindMusicFlowFeedSource(
    impl: MusicFlowRepository,
  ): MusicFlowFeedSource
}
