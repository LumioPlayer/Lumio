package org.lumio.data.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.lumio.data.database.entity.PlaybackPositionEntity

@Dao
interface PlaybackPositionDao {

    @Query("SELECT * FROM playback_positions WHERE mediaItemId = :mediaItemId")
    fun getPosition(mediaItemId: String): Flow<PlaybackPositionEntity?>

    @Query("SELECT * FROM playback_positions")
    fun getAllPositions(): Flow<List<PlaybackPositionEntity>>

    @Upsert
    suspend fun upsertPosition(position: PlaybackPositionEntity)

    @Query("DELETE FROM playback_positions WHERE mediaItemId = :mediaItemId")
    suspend fun deletePosition(mediaItemId: String)

    @Query("DELETE FROM playback_positions")
    suspend fun clearAllPositions()
}

