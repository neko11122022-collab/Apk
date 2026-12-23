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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.riseup.smartalarm.alarm.AlarmConstants
import com.riseup.smartalarm.ui.components.FloatingBottomNavBar
import com.riseup.smartalarm.ui.motion.LiquidAmbientBackdrop
import com.riseup.smartalarm.ui.motion.ProvideRiseUpMotionContext
import com.riseup.smartalarm.ui.motion.RiseUpMotion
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
                ProvideRiseUpMotionContext(hapticsEnabled = settings.hapticsEnabled) {
                    AnimatedContent(
                        targetState = showSplash,
                        transitionSpec = {
                            (fadeIn(tween(380, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.96f, animationSpec = tween(420, easing = FastOutSlowInEasing))) togetherWith
                                (fadeOut(tween(260)) + scaleOut(targetScale = 1.04f, animationSpec = tween(260)))
                        },
                        label = "splash_to_app"
                    ) { splashing ->
                        if (splashing) {
                            SplashScreen(onFinished = { showSplash = false })
                        } else {
                            RiseUpAppRoot(viewModel = vm)
                        }
                    }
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

    Box(modifier = Modifier.fillMaxSize()) {
        // Single hardware-blurred ambient backdrop behind all translucent Liquid Glass cards
        LiquidAmbientBackdrop(intensity = if (overlay == RiseUpOverlay.NONE) 1f else 0.78f)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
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
                    transitionSpec = {
                        val (fromOverlay, fromTab) = initialState
                        val (toOverlay, toTab) = targetState

                        when {
                            // Opening an overlay (Settings, Motivation, Routine): smooth upward glass sheet reveal
                            fromOverlay == RiseUpOverlay.NONE && toOverlay != RiseUpOverlay.NONE -> {
                                (slideInVertically(
                                    animationSpec = RiseUpMotion.PageOffset,
                                    initialOffsetY = { (it * 0.14f).toInt() }
                                ) + fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.96f, animationSpec = RiseUpMotion.MorphFloat)) togetherWith
                                    (fadeOut(tween(180)) + scaleOut(targetScale = 0.95f, animationSpec = tween(220)))
                            }
                            // Closing an overlay back to main tabs
                            fromOverlay != RiseUpOverlay.NONE && toOverlay == RiseUpOverlay.NONE -> {
                                (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.96f, animationSpec = RiseUpMotion.MorphFloat)) togetherWith
                                    (slideOutVertically(
                                        animationSpec = RiseUpMotion.PageOffset,
                                        targetOffsetY = { (it * 0.12f).toInt() }
                                    ) + fadeOut(tween(180)))
                            }
                            // Switching between the 4 main tabs: directional spring glide + depth fade
                            else -> {
                                val direction = if (toTab.ordinal >= fromTab.ordinal) 1 else -1
                                (slideInHorizontally(
                                    animationSpec = RiseUpMotion.PageOffset,
                                    initialOffsetX = { (it * 0.18f * direction).toInt() }
                                ) + fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.97f, animationSpec = RiseUpMotion.MorphFloat)) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = RiseUpMotion.PageOffset,
                                        targetOffsetX = { -(it * 0.12f * direction).toInt() }
                                    ) + fadeOut(tween(170)))
                            }
                        }
                    },
                    label = "riseup_liquid_screen_transition"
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

                // Morphing slide/fade floating navigation capsule
                AnimatedVisibility(
                    visible = overlay == RiseUpOverlay.NONE,
                    enter = slideInVertically(
                        animationSpec = RiseUpMotion.MorphOffset,
                        initialOffsetY = { it }
                    ) + fadeIn(tween(220)),
                    exit = slideOutVertically(
                        animationSpec = RiseUpMotion.MorphOffset,
                        targetOffsetY = { it }
                    ) + fadeOut(tween(180)),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    FloatingBottomNavBar(
                        currentTab = currentTab,
                        onSelectTab = { viewModel.selectTab(it) }
                    )
                }
            }
        }
    }
}
