package com.riseup.smartalarm.data.local.entity

import androidx.room.Entity

@Entity(
    tableName = "routine_completions",
    primaryKeys = ["taskId", "dateIso"]
)
data class RoutineCompletionEntity(
    val taskId: Long,
    /** Local ISO date string e.g. "2026-12-22" */
    val dateIso: String,
    val completedAt: Long = System.currentTimeMillis()
)
