package com.riseup.smartalarm.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val repeatDaysBitmask: Int = 0,
    val isEnabled: Boolean = true,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 9,
    val soundUri: String = "builtin://horizon_pulse",
    val soundName: String = "Horizon Pulse",
    val motivationQuoteId: Long? = null,
    val nextTriggerMillis: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)
