package com.riseup.smartalarm

import android.app.Application
import com.riseup.smartalarm.alarm.AlarmScheduler
import com.riseup.smartalarm.alarm.BootReceiver
import com.riseup.smartalarm.alarm.NotificationHelper
import com.riseup.smartalarm.data.local.RiseUpDatabase
import com.riseup.smartalarm.data.preferences.SettingsDataStore
import com.riseup.smartalarm.data.repository.RiseUpRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RiseUpApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: RiseUpDatabase
        private set

    lateinit var settingsDataStore: SettingsDataStore
        private set

    lateinit var repository: RiseUpRepository
        private set

    lateinit var alarmScheduler: AlarmScheduler
        private set

    override fun onCreate() {
        super.onCreate()
        database = RiseUpDatabase.getInstance(this)
        settingsDataStore = SettingsDataStore(this)
        repository = RiseUpRepository(database, settingsDataStore)
        alarmScheduler = AlarmScheduler(this)

        NotificationHelper.createChannels(this)

        applicationScope.launch {
            repository.ensureSeeded()
            // Keep AlarmManager synchronized after cold launch in case OS cleared state
            runCatching { BootReceiver.rescheduleAll(this@RiseUpApplication) }
        }
    }
}
