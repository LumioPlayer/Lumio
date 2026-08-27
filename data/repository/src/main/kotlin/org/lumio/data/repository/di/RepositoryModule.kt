package org.lumio.data.repository.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.lumio.data.repository.DefaultMediaRepository
import org.lumio.data.repository.DefaultUserDataRepository
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMediaRepository(
        impl: DefaultMediaRepository,
    ): MediaRepository

    @Binds
    @Singleton
    abstract fun bindUserDataRepository(
        impl: DefaultUserDataRepository,
    ): UserDataRepository
}
