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
import org.lumio.data.database.dao.FavoriteDao
import org.lumio.data.database.dao.FolderDao
import org.lumio.data.database.dao.HistoryDao
import org.lumio.data.database.dao.MediaDao
import org.lumio.data.database.dao.PlaybackPositionDao
import org.lumio.data.database.dao.PlaylistDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `trash_items` (
                    `mediaItemId` TEXT NOT NULL,
                    `trashedAt` INTEGER NOT NULL,
                    `originalPath` TEXT,
                    PRIMARY KEY(`mediaItemId`),
                    FOREIGN KEY(`mediaItemId`) REFERENCES `media_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_trash_items_mediaItemId` ON `trash_items` (`mediaItemId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_trash_items_trashedAt` ON `trash_items` (`trashedAt`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `vault_items` (
                    `mediaItemId` TEXT NOT NULL,
                    `addedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`mediaItemId`),
                    FOREIGN KEY(`mediaItemId`) REFERENCES `media_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_vault_items_mediaItemId` ON `vault_items` (`mediaItemId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_vault_items_addedAt` ON `vault_items` (`addedAt`)")
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP TABLE IF EXISTS `vault_items`")
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `search_history` (
                    `query` TEXT NOT NULL,
                    `searchedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`query`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_items_title` ON `media_items` (`title`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_items_artist` ON `media_items` (`artist`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_items_album` ON `media_items` (`album`)")
        }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Index uri/path so the `updateLastPlayed` lookup (id OR uri OR path) is an
            // index lookup instead of a full table scan on every track start.
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_items_uri` ON `media_items` (`uri`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_items_path` ON `media_items` (`path`)")
        }
    }

    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP TABLE IF EXISTS `bookmarks`")
            db.execSQL("DROP TABLE IF EXISTS `scan_locations`")
        }
    }

    @Provides
    @Singleton
    fun provideLumioDatabase(
        @ApplicationContext context: Context,
    ): LumioDatabase = Room.databaseBuilder(
        context,
        LumioDatabase::class.java,
        "lumio.db",
    )
        .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
        .fallbackToDestructiveMigrationOnDowngrade()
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
    fun provideTrashDao(database: LumioDatabase): org.lumio.data.database.dao.TrashDao = database.trashDao()

    @Provides
    fun provideSearchHistoryDao(database: LumioDatabase): org.lumio.data.database.dao.SearchHistoryDao = database.searchHistoryDao()
}
