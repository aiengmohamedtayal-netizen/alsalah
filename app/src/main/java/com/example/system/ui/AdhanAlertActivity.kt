package com.example.system.ui

import android.app.KeyguardManager
import android.content.Context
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PrayerType
import com.example.domain.model.ThemeMode
import com.example.system.alarm.PrayerAlarmScheduler
import com.example.system.service.AdhanForegroundService
import com.example.ui.theme.AlSalahTheme
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.DeepObsidianEmerald
import com.example.ui.theme.LuminousGold
import com.example.ui.theme.SanctuarySurfaceHigh
import com.example.ui.theme.WarmIvory

/**
 * Full-screen / lock-screen Adhan notification Activity.
 * Wakes the screen over keyguard with immediate Stop and Mute actions.
 */
class AdhanAlertActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenFlags()

        val prayer = PrayerType.fromId(intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID))
        val formattedTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME_FORMATTED).orEmpty()
        val muezzinName = intent.getStringExtra(AdhanForegroundService.EXTRA_MUEZZIN_NAME)
            ?: "أذان الحرم المكي — الشيخ علي أحمد ملا"

        setContent {
            AlSalahTheme(themeMode = ThemeMode.DARK) {
                AdhanFullScreenOverlay(
                    prayer = prayer,
                    formattedTime = formattedTime,
                    muezzinName = muezzinName,
                    onMute = { AdhanForegroundService.muteActiveAlert(this) },
                    onStop = {
                        AdhanForegroundService.stopActiveAlert(this)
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
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }
}

@Composable
private fun AdhanFullScreenOverlay(
    prayer: PrayerType,
    formattedTime: String,
    muezzinName: String,
    onMute: () -> Unit,
    onStop: () -> Unit
) {
    val isPlaying by AdhanForegroundService.isAdhanPlaying.collectAsStateWithLifecycle()
    val isMuted by AdhanForegroundService.isAdhanMuted.collectAsStateWithLifecycle()

    val pulse = rememberInfiniteTransition(label = "adhan_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepObsidianEmerald, SanctuarySurfaceHigh, DeepObsidianEmerald)
                )
            )
            .safeDrawingPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(16.dp))
                androidx.compose.material3.Surface(
                    shape = RoundedCornerShape(50),
                    color = LuminousGold.copy(alpha = 0.14f),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, LuminousGold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = when {
                            isMuted -> "تم كتم الصوت"
                            isPlaying -> "جاري رفع الأذان الآن..."
                            else -> "حان وقت الصلاة"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = LuminousGold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "اللَّهُ أَكْبَرُ • اللَّهُ أَكْبَرُ",
                    fontFamily = AmiriFontFamily,
                    fontSize = 26.sp,
                    color = LuminousGold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "أَشْهَدُ أَنْ لَا إِلَٰهَ إِلَّا اللَّهُ • حَيَّ عَلَى الصَّلَاةِ",
                    fontFamily = AmiriFontFamily,
                    fontSize = 19.sp,
                    color = WarmIvory.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(184.dp)
                            .scale(if (isPlaying && !isMuted) ringScale else 1f)
                            .clip(CircleShape)
                            .background(LuminousGold.copy(alpha = 0.10f))
                            .border(1.dp, LuminousGold.copy(alpha = 0.35f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .clip(CircleShape)
                            .background(LuminousGold.copy(alpha = 0.16f))
                            .border(1.5.dp, LuminousGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mosque,
                            contentDescription = "أذان ${prayer.arabicName}",
                            tint = LuminousGold,
                            modifier = Modifier.size(58.dp)
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "صلاة ${prayer.arabicName}",
                    style = MaterialTheme.typography.displayMedium,
                    color = WarmIvory,
                    textAlign = TextAlign.Center
                )
                if (formattedTime.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.headlineMedium,
                        color = LuminousGold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = muezzinName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmIvory.copy(alpha = 0.72f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = onMute,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("adhan_mute_button"),
                    shape = RoundedCornerShape(18.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LuminousGold.copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "كتم الصوت",
                        tint = LuminousGold
                    )
                    Spacer(Modifier.size(8.dp))
                    Text("كتم الصوت", color = LuminousGold, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onStop,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("adhan_stop_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LuminousGold,
                        contentColor = DeepObsidianEmerald
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.StopCircle,
                        contentDescription = "إيقاف الأذان"
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (isPlaying) "إيقاف الأذان" else "العودة للتطبيق",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
