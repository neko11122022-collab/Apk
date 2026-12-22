package com.riseup.smartalarm.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sound_items")
data class SoundItemEntity(
    @PrimaryKey val uri: String,
    val title: String,
    val subtitle: String,
    val isBuiltIn: Boolean,
    val addedAt: Long = System.currentTimeMillis()
)
