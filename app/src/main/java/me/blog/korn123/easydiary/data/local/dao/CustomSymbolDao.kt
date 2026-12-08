package me.blog.korn123.easydiary.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import me.blog.korn123.easydiary.data.local.entity.CustomSymbolEntity

/**
 * Stores the pictures the user added as diary symbols (issue #352).
 *
 * A row is read by its [CustomSymbolEntity.sequence], the value a diary stores in `diary.symbolSequence`, so
 * [selectBySequence] is the lookup the renderers use. [insert] does not replace a row of the same sequence: a number
 * is handed out once, and a second row on it would change the picture of diaries the user never edited.
 * [insertAll] is the migration path, where an existing row wins and the copy is dropped. A restore empties the table
 * with [deleteAll] first, so the symbols of the backup are exactly what is left.
 */
@Dao
interface CustomSymbolDao {
    @Query("SELECT * FROM custom_symbols ORDER BY sequence ASC")
    fun observeAll(): Flow<List<CustomSymbolEntity>>

    @Query("SELECT * FROM custom_symbols ORDER BY sequence ASC")
    suspend fun selectAll(): List<CustomSymbolEntity>

    @Query("SELECT * FROM custom_symbols WHERE category = :category ORDER BY sequence ASC")
    suspend fun selectByCategory(category: String): List<CustomSymbolEntity>

    @Query("SELECT * FROM custom_symbols WHERE sequence = :sequence LIMIT 1")
    suspend fun selectBySequence(sequence: Int): CustomSymbolEntity?

    @Query("SELECT sequence FROM custom_symbols")
    suspend fun selectSequences(): List<Int>

    @Query("SELECT MAX(sequence) FROM custom_symbols")
    suspend fun getMaxSequence(): Int?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: CustomSymbolEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entities: List<CustomSymbolEntity>)

    @Update
    suspend fun update(entity: CustomSymbolEntity)

    @Query("DELETE FROM custom_symbols WHERE sequence = :sequence")
    suspend fun deleteBySequence(sequence: Int)

    /** Empties the table, which is what a restore does before it writes the symbols of a backup. */
    @Query("DELETE FROM custom_symbols")
    suspend fun deleteAll()
}
