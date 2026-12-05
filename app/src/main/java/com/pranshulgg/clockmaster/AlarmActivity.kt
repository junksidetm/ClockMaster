package com.pranshulgg.clockmaster

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pranshulgg.clockmaster.expressive.ui.rememberWallTicker
import com.pranshulgg.clockmaster.expressive.ui.screens.WidePill
import com.pranshulgg.clockmaster.expressive.ui.theme.ClockFace
import com.pranshulgg.clockmaster.expressive.ui.theme.Numerals
import com.pranshulgg.clockmaster.helpers.PreferencesHelper
import com.pranshulgg.clockmaster.services.AlarmServiceForeground
import com.pranshulgg.clockmaster.services.TimerAlarmService
import com.pranshulgg.clockmaster.ui.theme.ClockMasterTheme
import java.time.LocalTime

class AlarmActivity : ComponentActivity() {

    private var ringMode by mutableStateOf(MODE_ALARM)
    private var ringLabel by mutableStateOf("Alarm")
    private var alarmIdState by mutableStateOf(-1)
    private var alarmSoundState by mutableStateOf<String?>(null)
    private var alarmVibrateState by mutableStateOf(false)
    private var snoozeMinutesState by mutableStateOf(10)
    private var timerIdState by mutableStateOf<String?>(null)

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        PreferencesHelper.init(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        readIntent(intent)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })

        setContent {
            val darkTheme = PreferencesHelper.getBool("dark_theme") ?: true
            val colorSeed = PreferencesHelper.getString("seed_color") ?: "0xFF6750A4"
            val useDynamic = PreferencesHelper.getBool("dynamic_colors") ?: false
            val useExpressive = PreferencesHelper.getBool("use_expressive") ?: true

            ClockMasterTheme(
                darkTheme = darkTheme,
                seedColor = Color(colorSeed.removePrefix("0x").toLong(16).toInt()),
                dynamicColor = useDynamic,
                useExpressive = useExpressive
            ) {
                Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
                    if (ringMode == MODE_TIMER) {
                        RingingContent(
                            title = ringLabel.ifBlank { "Timer" },
                            subtitle = "Time's up",
                            primaryLabel = "Stop",
                            secondaryLabel = "+1 min",
                            onPrimary = {
                                timerIdState?.let { TimerAlarmService.stopAlarm(this@AlarmActivity, it) }
                                finish()
                            },
                            onSecondary = {
                                timerIdState?.let { TimerAlarmService.addOneMinute(this@AlarmActivity, it) }
                                finish()
                            }
                        )
                    } else {
                        RingingContent(
                            title = ringLabel.ifBlank { "Alarm" },
                            subtitle = null,
                            primaryLabel = "Dismiss",
                            secondaryLabel = "Snooze $snoozeMinutesState min",
                            onPrimary = {
                                val stop = Intent(this@AlarmActivity, AlarmServiceForeground::class.java).apply {
                                    action = AlarmServiceForeground.ACTION_STOP
                                    putExtra("id", alarmIdState)
                                }
                                startService(stop)
                                finish()
                            },
                            onSecondary = {
                                val snooze = Intent(this@AlarmActivity, AlarmServiceForeground::class.java).apply {
                                    action = AlarmServiceForeground.ACTION_SNOOZE
                                    putExtra("id", alarmIdState)
                                    putExtra("label", ringLabel)
                                    putExtra("vibrate", alarmVibrateState)
                                    putExtra("sound", alarmSoundState)
                                    putExtra("snoozeTime", snoozeMinutesState)
                                }
                                ContextCompat.startForegroundService(this@AlarmActivity, snooze)
                                finish()
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(i: Intent?) {
        ringMode = i?.getStringExtra(EXTRA_MODE) ?: MODE_ALARM
        ringLabel = i?.getStringExtra("label") ?: if (ringMode == MODE_TIMER) "Timer" else "Alarm"
        alarmIdState = i?.getIntExtra("id", -1) ?: -1
        alarmSoundState = i?.getStringExtra("sound")
        alarmVibrateState = i?.getBooleanExtra("vibrate", false) ?: false
        snoozeMinutesState = i?.getIntExtra("snoozeTime", 10) ?: 10
        timerIdState = i?.getStringExtra(TimerAlarmService.EXTRA_TIMER_ID)
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val MODE_ALARM = "alarm"
        const val MODE_TIMER = "timer"

        fun createAlarmIntent(
            context: Context,
            alarmId: Int,
            label: String,
            soundUri: String?,
            vibrate: Boolean,
            snoozeTime: Int
        ): Intent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_MODE, MODE_ALARM)
            putExtra("id", alarmId)
            putExtra("label", label)
            putExtra("sound", soundUri)
            putExtra("vibrate", vibrate)
            putExtra("snoozeTime", snoozeTime)
        }

        fun createTimerIntent(
            context: Context,
            timerId: String,
            label: String
        ): Intent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_MODE, MODE_TIMER)
            putExtra(TimerAlarmService.EXTRA_TIMER_ID, timerId)
            putExtra("label", label)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RingingContent(
    title: String,
    subtitle: String?,
    primaryLabel: String,
    secondaryLabel: String,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
) {
    val wallNow by rememberWallTicker()
    val time = LocalTime.now()
    val context = LocalContext.current
    val is24Hour = DateFormat.is24HourFormat(context)
    val formattedTime = if (is24Hour) {
        "%02d:%02d".format(time.hour, time.minute)
    } else {
        "%02d:%02d".format((time.hour % 12).takeIf { it != 0 } ?: 12, time.minute)
    }

    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val compact = maxHeight < 600.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = if (compact) 12.dp else 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (subtitle != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Spacer(Modifier.height(if (compact) 8.dp else 28.dp))
                Numerals(
                    text = formattedTime,
                    capHeight = if (compact) 64.dp else 132.dp,
                    color = MaterialTheme.colorScheme.primary,
                    width = ClockFace.CONDENSED,
                    weight = ClockFace.WEIGHT_ON,
                    tracking = ClockFace.CONDENSED_TRACKING,
                )
            }
            Spacer(Modifier.height(if (compact) 12.dp else 56.dp))
            WidePill(
                text = primaryLabel,
                onClick = onPrimary,
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer,
                height = if (compact) 56.dp else 96.dp,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = primaryLabel },
            )
            Spacer(Modifier.height(12.dp))
            WidePill(
                text = secondaryLabel,
                onClick = onSecondary,
                outlined = true,
                content = MaterialTheme.colorScheme.onSurface,
                height = if (compact) 56.dp else 72.dp,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = secondaryLabel },
            )
        }
    }
}
