package com.colourmatch.app.data.local

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository managing mood boards and saved swatches in local Room storage.
 */
@Singleton
class MoodBoardRepository @Inject constructor(
    private val dao: MoodBoardDao
) {
    fun observeBoards(): Flow<List<MoodBoardWithSwatches>> = dao.observeBoards()

    fun observeBoard(boardId: Long): Flow<MoodBoardWithSwatches?> = dao.observeBoard(boardId)

    suspend fun createBoard(name: String, roomType: String): Long =
        dao.insertBoard(
            MoodBoardEntity(
                name = name.trim(),
                roomType = roomType.trim(),
                createdAt = System.currentTimeMillis()
            )
        )

    suspend fun renameBoard(boardId: Long, name: String) {
        dao.renameBoard(boardId = boardId, name = name.trim())
    }

    suspend fun deleteBoard(boardId: Long) {
        dao.deleteBoard(boardId)
    }

    suspend fun addSwatch(
        boardId: Long,
        hex: String,
        name: String,
        brand: String? = null,
        code: String? = null,
        role: String? = null
    ): Long = dao.insertSwatch(
        SavedSwatchEntity(
            boardId = boardId,
            hex = hex,
            name = name,
            brand = brand,
            code = code,
            role = role,
            createdAt = System.currentTimeMillis()
        )
    )

    suspend fun removeSwatch(swatchId: Long) {
        dao.deleteSwatch(swatchId)
    }
}
