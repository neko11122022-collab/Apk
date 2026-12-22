package com.riseup.smartalarm.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.riseup.smartalarm.data.local.dao.AlarmDao
import com.riseup.smartalarm.data.local.dao.MotivationDao
import com.riseup.smartalarm.data.local.dao.RoutineDao
import com.riseup.smartalarm.data.local.dao.SoundDao
import com.riseup.smartalarm.data.local.entity.AlarmEntity
import com.riseup.smartalarm.data.local.entity.MotivationQuoteEntity
import com.riseup.smartalarm.data.local.entity.RoutineCompletionEntity
import com.riseup.smartalarm.data.local.entity.RoutineTaskEntity
import com.riseup.smartalarm.data.local.entity.SoundItemEntity

@Database(
    entities = [
        AlarmEntity::class,
        MotivationQuoteEntity::class,
        RoutineTaskEntity::class,
        RoutineCompletionEntity::class,
        SoundItemEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class RiseUpDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun motivationDao(): MotivationDao
    abstract fun routineDao(): RoutineDao
    abstract fun soundDao(): SoundDao

    companion object {
        @Volatile
        private var instance: RiseUpDatabase? = null

        fun getInstance(context: Context): RiseUpDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RiseUpDatabase::class.java,
                    "riseup_smart_alarm.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
