package com.riseup.smartalarm.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riseup.smartalarm.R
import com.riseup.smartalarm.RiseUpApplication
import com.riseup.smartalarm.domain.TimeFormatting
import com.riseup.smartalarm.ui.theme.ElectricBlue
import com.riseup.smartalarm.ui.theme.RiseUpTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenFlags()

        val alarmId = intent.getLongExtra(AlarmConstants.EXTRA_ALARM_ID, -1L)
        val label = intent.getStringExtra(AlarmConstants.EXTRA_ALARM_LABEL).orEmpty()
        val initialQuote = intent.getStringExtra(AlarmConstants.EXTRA_QUOTE_TEXT).orEmpty()
        val snoozeMinutes = intent.getIntExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, 9)
        val soundUri = intent.getStringExtra(AlarmConstants.EXTRA_SOUND_URI) ?: "builtin://horizon_pulse"
        val vibrate = intent.getBooleanExtra(AlarmConstants.EXTRA_VIBRATE, true)

        setContent {
            val app = application as RiseUpApplication
            var is24Hour by remember { mutableStateOf(false) }
            var language by remember { mutableStateOf("en") }
            var resolvedQuote by remember { mutableStateOf(initialQuote) }

            LaunchedEffect(Unit) {
                val settings = app.repository.settings.first()
                is24Hour = settings.is24HourFormat
                language = settings.language
                if (resolvedQuote.isBlank()) {
                    val alarm = if (alarmId > 0L) app.repository.getAlarmById(alarmId) else null
                    resolvedQuote = alarm?.motivationQuoteId?.let { app.repository.getQuoteById(it)?.text }
                        ?: if (language == "my") {
                            "မနက်ခင်းကို အနိုင်ယူနိုင်သူဟာ တစ်နေ့တာလုံးကို အနိုင်ယူနိုင်ပါတယ်။"
                        } else {
                            "Win the first hour of the morning and you win the day."
                        }
                }
            }

            RiseUpTheme(darkTheme = true) {
                FullScreenAlarmContent(
                    label = label.ifBlank { stringResource(R.string.app_name) },
                    quoteText = resolvedQuote,
                    is24Hour = is24Hour,
                    language = language,
                    snoozeMinutes = snoozeMinutes,
                    onSnooze = {
                        val snoozeIntent = Intent(this, AlarmForegroundService::class.java).apply {
                            action = AlarmConstants.ACTION_ALARM_SNOOZE
                            putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
                            putExtra(AlarmConstants.EXTRA_ALARM_LABEL, label)
                            putExtra(AlarmConstants.EXTRA_QUOTE_TEXT, resolvedQuote)
                            putExtra(AlarmConstants.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                            putExtra(AlarmConstants.EXTRA_SOUND_URI, soundUri)
                            putExtra(AlarmConstants.EXTRA_VIBRATE, vibrate)
                        }
                        startService(snoozeIntent)
                        finish()
                    },
                    onDismiss = {
                        val dismissIntent = Intent(this, AlarmForegroundService::class.java).apply {
                            action = AlarmConstants.ACTION_ALARM_DISMISS
                        }
                        startService(dismissIntent)
                        finish()
                    }
                )
            }
        }
    }

    private fun configureLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
private fun FullScreenAlarmContent(
    label: String,
    quoteText: String,
    is24Hour: Boolean,
    language: String,
    snoozeMinutes: Int,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    var now by remember { mutableStateOf(ZonedDateTime.now(ZoneId.systemDefault())) }
    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now(ZoneId.systemDefault())
            delay(1000L)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val ringAlpha by pulseTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Box(
            modifier = Modifier
                .size(300.dp)
                .align(Alignment.TopCenter)
                .alpha(ringAlpha)
                .background(
                    Brush.radialGradient(
                        colors = listOf(ElectricBlue.copy(alpha = 0.45f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "RISEUP",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = ElectricBlue,
                        letterSpacing = 4.sp
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge.copy(color = Color.White),
                    textAlign = TextAlign.Center
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = TimeFormatting.formatClock(now, is24Hour = is24Hour),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 76.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        fontFeatureSettings = "tnum"
                    )
                )
                if (!is24Hour) {
                    Text(
                        text = TimeFormatting.formatAmPm(now, language),
                        style = MaterialTheme.typography.titleMedium.copy(color = ElectricBlue)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = TimeFormatting.formatDateHeading(now, language),
                    style = MaterialTheme.typography.bodyLarge.copy(color = Color(0xFFB5BAC6))
                )
                Spacer(modifier = Modifier.height(28.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x1FFFFFFF), RoundedCornerShape(24.dp))
                        .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(24.dp))
                        .padding(horizontal = 22.dp, vertical = 20.dp)
                ) {
                    Text(
                        text = quoteText,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = Color.White,
                            lineHeight = 26.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.AlarmOff, contentDescription = null)
                    Spacer(modifier = Modifier.size(10.dp))
                    Text(
                        text = stringResource(R.string.dismiss),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                OutlinedButton(
                    onClick = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(27.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.Rounded.Snooze, contentDescription = null)
                    Spacer(modifier = Modifier.size(10.dp))
                    val snoozeLabel = if (language == "my") {
                        "${stringResource(R.string.snooze)} · ${snoozeMinutes} မိနစ်"
                    } else {
                        "${stringResource(R.string.snooze)} · ${snoozeMinutes} min"
                    }
                    Text(
                        text = snoozeLabel,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF7D8596))
                    )
                }
            }
        }
    }
}
