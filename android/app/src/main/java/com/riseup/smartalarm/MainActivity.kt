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
import androidx.compose.runtime.remember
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
import com.riseup.smartalarm.ui.screens.SoundLibraryScreen
import com.riseup.smartalarm.ui.screens.WorldClockScreen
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

            LaunchedEffect(initialTab) {
                if (initialTab == "routine") {
                    vm.selectTab(RiseUpTab.ROUTINE)
                }
            }

            RiseUpTheme(darkTheme = settings.isDarkMode) {
                RiseUpAppRoot(viewModel = vm)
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
    val previewingUri by viewModel.previewingUri.collectAsStateWithLifecycle()
    val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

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
                    RiseUpOverlay.WORLD_CLOCK -> WorldClockScreen(
                        settings = settings,
                        onBack = { viewModel.closeOverlay() },
                        onToggleCity = { viewModel.toggleWorldCity(it) }
                    )

                    RiseUpOverlay.MOTIVATION -> MotivationScreen(
                        quotes = quotes,
                        onBack = { viewModel.closeOverlay() },
                        onAddQuote = { text, author -> viewModel.addCustomQuote(text, author) },
                        onToggleFavorite = { viewModel.toggleQuoteFavorite(it) },
                        onDeleteQuote = { viewModel.deleteQuote(it) }
                    )

                    RiseUpOverlay.NONE -> when (tab) {
                        RiseUpTab.CLOCK -> HomeClockScreen(
                            settings = settings,
                            alarms = alarms,
                            quotes = quotes,
                            onOpenWorldClock = { viewModel.openOverlay(RiseUpOverlay.WORLD_CLOCK) },
                            onOpenMotivation = { viewModel.openOverlay(RiseUpOverlay.MOTIVATION) },
                            onOpenAlarms = { viewModel.selectTab(RiseUpTab.ALARMS) }
                        )

                        RiseUpTab.ALARMS -> AlarmsScreen(
                            settings = settings,
                            alarms = alarms,
                            quotes = quotes,
                            sounds = sounds,
                            onSaveAlarm = { viewModel.saveAlarm(it) },
                            onToggleAlarm = { alarm, enabled -> viewModel.toggleAlarm(alarm, enabled) },
                            onDeleteAlarm = { viewModel.deleteAlarm(it) }
                        )

                        RiseUpTab.ROUTINE -> RoutineScreen(
                            settings = settings,
                            tasks = tasks,
                            completedTaskIds = completedTodayIds,
                            onAddTask = { title, reminderEnabled, h, m ->
                                viewModel.addRoutineTask(title, reminderEnabled, h, m)
                            },
                            onToggleCompleted = { id, done -> viewModel.toggleTaskCompleted(id, done) },
                            onDeleteTask = { viewModel.deleteRoutineTask(it) }
                        )

                        RiseUpTab.SOUNDS -> SoundLibraryScreen(
                            settings = settings,
                            sounds = sounds,
                            previewingUri = previewingUri,
                            onTogglePreview = { viewModel.togglePreviewSound(it) },
                            onSelectDefault = { viewModel.setDefaultSound(it) },
                            onImportAudio = { uri, title -> viewModel.addImportedSound(uri, title) },
                            onDeleteImported = { viewModel.deleteImportedSound(it) },
                            onToggleVibration = { viewModel.setVibrationEnabled(it) },
                            onTestVibration = { viewModel.testVibration() }
                        )

                        RiseUpTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            permissionStatus = permissionStatus,
                            onLanguageChange = { viewModel.setLanguage(it) },
                            onDarkModeChange = { viewModel.setDarkMode(it) },
                            on24HourChange = { viewModel.set24HourFormat(it) },
                            onVibrationChange = { viewModel.setVibrationEnabled(it) },
                            onNotificationsChange = { viewModel.setNotificationsEnabled(it) },
                            onVolumeChange = { viewModel.setAlarmVolume(it) },
                            onTestVolume = { viewModel.togglePreviewSound(settings.defaultSoundUri) },
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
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
