package com.riseup.smartalarm.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.riseup.smartalarm.data.local.entity.RoutineCompletionEntity
import com.riseup.smartalarm.data.local.entity.RoutineTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine_tasks ORDER BY sortOrder ASC, id ASC")
    fun observeTasks(): Flow<List<RoutineTaskEntity>>

    @Query("SELECT * FROM routine_tasks WHERE reminderEnabled = 1")
    suspend fun getTasksWithReminders(): List<RoutineTaskEntity>

    @Query("SELECT * FROM routine_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): RoutineTaskEntity?

    @Query("SELECT COUNT(*) FROM routine_tasks")
    suspend fun taskCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: RoutineTaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<RoutineTaskEntity>)

    @Update
    suspend fun updateTask(task: RoutineTaskEntity)

    @Delete
    suspend fun deleteTask(task: RoutineTaskEntity)

    @Query("SELECT taskId FROM routine_completions WHERE dateIso = :dateIso")
    fun observeCompletedTaskIdsForDate(dateIso: String): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markCompleted(completion: RoutineCompletionEntity)

    @Query("DELETE FROM routine_completions WHERE taskId = :taskId AND dateIso = :dateIso")
    suspend fun unmarkCompleted(taskId: Long, dateIso: String)

    @Query("DELETE FROM routine_completions WHERE taskId = :taskId")
    suspend fun deleteCompletionsForTask(taskId: Long)
}
