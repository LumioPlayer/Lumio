package org.lumio.data.database.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import org.lumio.data.database.LumioDatabase
import org.lumio.data.database.dao.BookmarkDao
import org.lumio.data.database.dao.FavoriteDao
import org.lumio.data.database.dao.FolderDao
import org.lumio.data.database.dao.HistoryDao
import org.lumio.data.database.dao.MediaDao
import org.lumio.data.database.dao.PlaybackPositionDao
import org.lumio.data.database.dao.PlaylistDao
import org.lumio.data.database.dao.ScanLocationDao
import javax.inject.Singleton

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE vault_items ADD COLUMN originalPath TEXT")
        db.execSQL("ALTER TABLE vault_items ADD COLUMN vaultPath TEXT")
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideLumioDatabase(
        @ApplicationContext context: Context,
    ): LumioDatabase = Room.databaseBuilder(
        context,
        LumioDatabase::class.java,
        "lumio.db",
    )
        .addMigrations(MIGRATION_3_4)
        .fallbackToDestructiveMigration()
        .build()

    @Provides
    fun provideMediaDao(database: LumioDatabase): MediaDao = database.mediaDao()

    @Provides
    fun providePlaybackPositionDao(database: LumioDatabase): PlaybackPositionDao = database.playbackPositionDao()

    @Provides
    fun providePlaylistDao(database: LumioDatabase): PlaylistDao = database.playlistDao()

    @Provides
    fun provideHistoryDao(database: LumioDatabase): HistoryDao = database.historyDao()

    @Provides
    fun provideFolderDao(database: LumioDatabase): FolderDao = database.folderDao()

    @Provides
    fun provideFavoriteDao(database: LumioDatabase): FavoriteDao = database.favoriteDao()

    @Provides
    fun provideBookmarkDao(database: LumioDatabase): BookmarkDao = database.bookmarkDao()

    @Provides
    fun provideScanLocationDao(database: LumioDatabase): ScanLocationDao = database.scanLocationDao()

    @Provides
    fun provideTrashDao(database: LumioDatabase): org.lumio.data.database.dao.TrashDao = database.trashDao()

    @Provides
    fun provideVaultDao(database: LumioDatabase): org.lumio.data.database.dao.VaultDao = database.vaultDao()
}
