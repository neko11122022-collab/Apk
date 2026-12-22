package com.riseup.smartalarm.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.riseup.smartalarm.data.local.entity.MotivationQuoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MotivationDao {
    @Query("SELECT * FROM motivation_quotes ORDER BY isFavorite DESC, isCustom DESC, createdAt DESC")
    fun observeAll(): Flow<List<MotivationQuoteEntity>>

    @Query("SELECT COUNT(*) FROM motivation_quotes")
    suspend fun count(): Int

    @Query("SELECT * FROM motivation_quotes WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MotivationQuoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(quotes: List<MotivationQuoteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(quote: MotivationQuoteEntity): Long

    @Update
    suspend fun update(quote: MotivationQuoteEntity)

    @Delete
    suspend fun delete(quote: MotivationQuoteEntity)
}
