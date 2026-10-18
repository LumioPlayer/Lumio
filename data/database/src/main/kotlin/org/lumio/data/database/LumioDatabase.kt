package org.lumio.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import org.lumio.data.database.dao.BookmarkDao
import org.lumio.data.database.dao.FavoriteDao
import org.lumio.data.database.dao.FolderDao
import org.lumio.data.database.dao.HistoryDao
import org.lumio.data.database.dao.MediaDao
import org.lumio.data.database.dao.PlaybackPositionDao
import org.lumio.data.database.dao.PlaylistDao
import org.lumio.data.database.dao.ScanLocationDao
import org.lumio.data.database.dao.SearchHistoryDao
import org.lumio.data.database.dao.TrashDao
import org.lumio.data.database.entity.BookmarkEntity
import org.lumio.data.database.entity.FavoriteEntity
import org.lumio.data.database.entity.FolderEntity
import org.lumio.data.database.entity.MediaFileEntity
import org.lumio.data.database.entity.MediaItemEntity
import org.lumio.data.database.entity.PlaybackPositionEntity
import org.lumio.data.database.entity.PlaylistEntity
import org.lumio.data.database.entity.PlaylistEntryEntity
import org.lumio.data.database.entity.ScanLocationEntity
import org.lumio.data.database.entity.SearchHistoryEntity
import org.lumio.data.database.entity.TrashEntity
import org.lumio.data.database.entity.WatchHistoryEntity

@Database(
    entities = [
        MediaItemEntity::class,
        MediaFileEntity::class,
        FolderEntity::class,
        PlaybackPositionEntity::class,
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        FavoriteEntity::class,
        WatchHistoryEntity::class,
        BookmarkEntity::class,
        ScanLocationEntity::class,
        TrashEntity::class,
        SearchHistoryEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class LumioDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun playbackPositionDao(): PlaybackPositionDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun historyDao(): HistoryDao
    abstract fun folderDao(): FolderDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun scanLocationDao(): ScanLocationDao
    abstract fun trashDao(): TrashDao
    abstract fun searchHistoryDao(): SearchHistoryDao
}
