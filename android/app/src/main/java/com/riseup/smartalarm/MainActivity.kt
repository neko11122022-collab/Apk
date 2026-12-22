package com.riseup.smartalarm

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.riseup.smartalarm.alarm.AlarmConstants
import com.riseup.smartalarm.ui.components.FloatingBottomNavBar
import com.riseup.smartalarm.ui.navigation.RiseUpOverlay
import com.riseup.smartalarm.ui.navigation.RiseUpTab
import com.riseup.smartalarm.ui.screens.AlarmsScreen
import com.riseup.smartalarm.ui.screens.HomeClockScreen
import com.riseup.smartalarm.ui.screens.MotivationScreen
import com.riseup.smartalarm.ui.screens.RoutineScreen
import com.riseup.smartalarm.ui.screens.SettingsScreen
import com.riseup.smartalarm.ui.screens.SplashScreen
import com.riseup.smartalarm.ui.screens.StopwatchScreen
import com.riseup.smartalarm.ui.screens.TimerScreen
import com.riseup.smartalarm.ui.theme.LocalGlassTokens
import com.riseup.smartalarm.ui.theme.RiseUpTheme
import com.riseup.smartalarm.viewmodel.MainViewModel

class MainActivity : AppCompatActivity() {

    private var mainViewModel: MainViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialTab = intent.getStringExtra(AlarmConstants.EXTRA_OPEN_TAB)

        setContent {
            val vm: MainViewModel = viewModel()
            mainViewModel = vm
            val settings by vm.settings.collectAsStateWithLifecycle()
            var showSplash by remember { mutableStateOf(savedInstanceState == null && initialTab == null) }

            LaunchedEffect(initialTab) {
                when (initialTab) {
                    "clock" -> vm.selectTab(RiseUpTab.CLOCK)
                    "alarm" -> vm.selectTab(RiseUpTab.ALARM)
                    "timer" -> vm.selectTab(RiseUpTab.TIMER)
                    "stopwatch" -> vm.selectTab(RiseUpTab.STOPWATCH)
                    "routine" -> vm.openOverlay(RiseUpOverlay.ROUTINE)
                    "settings" -> vm.openOverlay(RiseUpOverlay.SETTINGS)
                }
            }

            RiseUpTheme(darkTheme = settings.isDarkMode) {
                if (showSplash) {
                    SplashScreen(onFinished = { showSplash = false })
                } else {
                    RiseUpAppRoot(viewModel = vm)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        mainViewModel?.refreshPermissions()
    }
}

@Composable
private fun RiseUpAppRoot(viewModel: MainViewModel) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val quotes by viewModel.quotes.collectAsStateWithLifecycle()
    val tasks by viewModel.routineTasks.collectAsStateWithLifecycle()
    val completedTodayIds by viewModel.completedTodayIds.collectAsStateWithLifecycle()
    val sounds by viewModel.sounds.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val overlay by viewModel.overlay.collectAsStateWithLifecycle()
    val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val stopwatchState by viewModel.stopwatchState.collectAsStateWithLifecycle()

    val previewActiveUri by viewModel.previewActiveUri.collectAsStateWithLifecycle()
    val previewIsPlaying by viewModel.previewIsPlaying.collectAsStateWithLifecycle()
    val previewPositionMs by viewModel.previewPositionMs.collectAsStateWithLifecycle()
    val previewDurationMs by viewModel.previewDurationMs.collectAsStateWithLifecycle()
    val audioProcessing by viewModel.audioProcessing.collectAsStateWithLifecycle()
    val audioProgress by viewModel.audioProgress.collectAsStateWithLifecycle()
    val audioError by viewModel.audioError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionStatus.notificationsGranted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearBanner()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background),
        containerColor = tokens.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            AnimatedContent(
                targetState = overlay to currentTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "riseup_screen_transition"
            ) { (activeOverlay, tab) ->
                when (activeOverlay) {
                    RiseUpOverlay.SETTINGS -> SettingsScreen(
                        settings = settings,
                        sounds = sounds,
                        permissionStatus = permissionStatus,
                        previewActiveUri = previewActiveUri,
                        previewIsPlaying = previewIsPlaying,
                        previewPositionMs = previewPositionMs,
                        previewDurationMs = previewDurationMs,
                        audioProcessing = audioProcessing,
                        audioProgress = audioProgress,
                        audioError = audioError,
                        onBack = { viewModel.closeOverlay() },
                        onLanguageChange = { viewModel.setLanguage(it) },
                        onDarkModeChange = { viewModel.setDarkMode(it) },
                        on24HourChange = { viewModel.set24HourFormat(it) },
                        onHapticsChange = { viewModel.setHapticsEnabled(it) },
                        onVibrationChange = { viewModel.setVibrationEnabled(it) },
                        onNotificationsChange = { viewModel.setNotificationsEnabled(it) },
                        onVolumeChange = { viewModel.setAlarmVolume(it) },
                        onPlayPausePreview = { viewModel.playPausePreview(it) },
                        onPlayRegionPreview = { uri, sMs, eMs -> viewModel.playRegionPreview(uri, sMs, eMs) },
                        onPausePreview = { viewModel.pausePreview() },
                        onStopPreview = { viewModel.stopPreview() },
                        onSeekPreview = { viewModel.seekPreview(it) },
                        onSetDefaultSound = { viewModel.setDefaultSound(it) },
                        onDeleteSound = { viewModel.deleteCustomSound(it) },
                        onImportDirectAudio = { uri, name -> viewModel.importDirectAudio(uri, name) },
                        onSaveTrimmedMp3 = { uri, name, sMs, eMs ->
                            viewModel.saveTrimmedOrConvertedMp3(uri, name, sMs, eMs)
                        },
                        onClearAudioError = { viewModel.clearAudioError() },
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )

                    RiseUpOverlay.MOTIVATION -> MotivationScreen(
                        quotes = quotes,
                        onBack = { viewModel.closeOverlay() },
                        onAddQuote = { text, author -> viewModel.addCustomQuote(text, author) },
                        onToggleFavorite = { viewModel.toggleQuoteFavorite(it) },
                        onDeleteQuote = { viewModel.deleteQuote(it) }
                    )

                    RiseUpOverlay.ROUTINE -> RoutineScreen(
                        settings = settings,
                        tasks = tasks,
                        completedTaskIds = completedTodayIds,
                        onBack = { viewModel.closeOverlay() },
                        onAddTask = { title, reminderEnabled, h, m ->
                            viewModel.addRoutineTask(title, reminderEnabled, h, m)
                        },
                        onToggleCompleted = { id, done -> viewModel.toggleTaskCompleted(id, done) },
                        onDeleteTask = { viewModel.deleteRoutineTask(it) }
                    )

                    RiseUpOverlay.NONE -> when (tab) {
                        RiseUpTab.CLOCK -> HomeClockScreen(
                            settings = settings,
                            alarms = alarms,
                            onSelectClockFace = { viewModel.setClockFaceStyle(it) },
                            onToggleCity = { viewModel.toggleWorldCity(it) },
                            onOpenAlarms = { viewModel.selectTab(RiseUpTab.ALARM) },
                            onOpenSettings = { viewModel.openOverlay(RiseUpOverlay.SETTINGS) }
                        )

                        RiseUpTab.ALARM -> AlarmsScreen(
                            settings = settings,
                            alarms = alarms,
                            quotes = quotes,
                            sounds = sounds,
                            onSaveAlarm = { viewModel.saveAlarm(it) },
                            onToggleAlarm = { alarm, enabled -> viewModel.toggleAlarm(alarm, enabled) },
                            onDeleteAlarm = { viewModel.deleteAlarm(it) },
                            onOpenMotivation = { viewModel.openOverlay(RiseUpOverlay.MOTIVATION) },
                            onOpenRoutine = { viewModel.openOverlay(RiseUpOverlay.ROUTINE) },
                            onOpenSettings = { viewModel.openOverlay(RiseUpOverlay.SETTINGS) }
                        )

                        RiseUpTab.TIMER -> TimerScreen(
                            state = timerState,
                            onPickerChange = { h, m, s -> viewModel.updateTimerPicker(h, m, s) },
                            onLabelChange = { viewModel.updateTimerLabel(it) },
                            onSoundToggle = { viewModel.updateTimerSoundEnabled(it) },
                            onVibrateToggle = { viewModel.updateTimerVibrateEnabled(it) },
                            onStart = { viewModel.startTimer() },
                            onPause = { viewModel.pauseTimer() },
                            onResume = { viewModel.resumeTimer() },
                            onReset = { viewModel.resetTimer() },
                            onOpenSettings = { viewModel.openOverlay(RiseUpOverlay.SETTINGS) }
                        )

                        RiseUpTab.STOPWATCH -> StopwatchScreen(
                            state = stopwatchState,
                            onStart = { viewModel.startStopwatch() },
                            onPause = { viewModel.pauseStopwatch() },
                            onReset = { viewModel.resetStopwatch() },
                            onLap = { viewModel.recordStopwatchLap() },
                            onOpenSettings = { viewModel.openOverlay(RiseUpOverlay.SETTINGS) }
                        )
                    }
                }
            }

            if (overlay == RiseUpOverlay.NONE) {
                FloatingBottomNavBar(
                    currentTab = currentTab,
                    onSelectTab = { viewModel.selectTab(it) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
