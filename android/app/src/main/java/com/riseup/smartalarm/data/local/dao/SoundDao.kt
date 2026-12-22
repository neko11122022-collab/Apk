package com.riseup.smartalarm.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.riseup.smartalarm.data.local.entity.SoundItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SoundDao {
    @Query("SELECT * FROM sound_items WHERE isBuiltIn = 0 ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<SoundItemEntity>>

    @Query("SELECT COUNT(*) FROM sound_items WHERE isBuiltIn = 0")
    suspend fun count(): Int

    @Query("DELETE FROM sound_items WHERE isBuiltIn = 1")
    suspend fun deleteLegacyBuiltInSounds()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<SoundItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SoundItemEntity)

    @Delete
    suspend fun delete(item: SoundItemEntity)
}
