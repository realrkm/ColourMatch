package com.colourmatch.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for mood boards and their saved swatches.
 */
@Dao
interface MoodBoardDao {

    @Transaction
    @Query("SELECT * FROM mood_boards ORDER BY createdAt DESC")
    fun observeBoards(): Flow<List<MoodBoardWithSwatches>>

    @Transaction
    @Query("SELECT * FROM mood_boards WHERE id = :boardId")
    fun observeBoard(boardId: Long): Flow<MoodBoardWithSwatches?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBoard(board: MoodBoardEntity): Long

    @Query("UPDATE mood_boards SET name = :name WHERE id = :boardId")
    suspend fun renameBoard(boardId: Long, name: String)

    @Query("DELETE FROM mood_boards WHERE id = :boardId")
    suspend fun deleteBoard(boardId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSwatch(swatch: SavedSwatchEntity): Long

    @Query("DELETE FROM saved_swatches WHERE id = :swatchId")
    suspend fun deleteSwatch(swatchId: Long)
}
