package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.MuezzinProfile
import com.example.domain.model.PrayerType
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPrayerSettings
import com.example.system.alarm.PrayerAlarmScheduler
import com.example.system.location.DeviceLocationHelper

@Composable
fun SettingsPermissionsScreen(
    settings: UserPrayerSettings,
    onRequestNotificationPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onUpdateCalculationMethod: (CalculationMethod) -> Unit,
    onUpdateAsrMadhab: (AsrMadhab) -> Unit,
    onAdjustHijriOffset: (Int) -> Unit,
    onUpdateMuezzinProfile: (MuezzinProfile) -> Unit,
    onUpdateVolumeFadeIn: (Boolean) -> Unit,
    onUpdateRespectDnd: (Boolean) -> Unit,
    onUpdateUseAlarmStream: (Boolean) -> Unit,
    onUpdateTtsSpeechRate: (Float) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onPreviewAdhan: (PrayerType) -> Unit,
    onPreviewVoiceOver: (PrayerType, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionRefreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationsGranted = remember(permissionRefreshTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
    val exactAlarmsGranted = remember(permissionRefreshTick) {
        PrayerAlarmScheduler.canScheduleExactAlarms(context)
    }
    val locationGranted = remember(permissionRefreshTick) {
        DeviceLocationHelper.hasLocationPermission(context)
    }
    val batteryOptimizedIgnored = remember(permissionRefreshTick) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "الإعدادات والموثوقية",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // 1. Android 13/14/15 Permissions & Reliability Center
        item {
            SettingsSectionCard(title = "أذونات الأذان الدقيق ومقاومة وضع السكون (Doze)") {
                PermissionRow(
                    icon = Icons.Filled.NotificationsActive,
                    title = "إشعارات الأذان والتذكير",
                    subtitle = if (notificationsGranted) "مفعّل — ستصلك التنبيهات في وقتها" else "مطلوب لإظهار تنبيهات الأذان (Android 13+)",
                    isGranted = notificationsGranted,
                    actionLabel = "تفعيل",
                    onAction = onRequestNotificationPermission
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PermissionRow(
                    icon = Icons.Filled.Schedule,
                    title = "المنبهات الدقيقة (SCHEDULE_EXACT_ALARM)",
                    subtitle = if (exactAlarmsGranted) "مفعّل — يضمن إطلاق الأذان في الدقيقة الصحيحة" else "افتح الإعدادات للسماح بالمنبهات الدقيقة",
                    isGranted = exactAlarmsGranted,
                    actionLabel = "فتح الإعدادات",
                    onAction = { openExactAlarmSettings(context) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PermissionRow(
                    icon = Icons.Filled.LocationOn,
                    title = "الموقع الجغرافي (GPS)",
                    subtitle = if (locationGranted) "مفعّل — يحدد مواقيت مدينتك تلقائيًا" else "لتحديد مواقيت الصلاة والقبلة حسب موقعك",
                    isGranted = locationGranted,
                    actionLabel = "سماح",
                    onAction = onRequestLocationPermission
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PermissionRow(
                    icon = Icons.Filled.BatteryChargingFull,
                    title = "استثناء تحسين البطارية",
                    subtitle = if (batteryOptimizedIgnored) "مستثنى — الأذان يعمل بثبات في الخلفية" else "افتح إعدادات البطارية واختر (غير مقيّد) لضمان عدم توقف الأذان",
                    isGranted = batteryOptimizedIgnored,
                    actionLabel = "إعدادات البطارية",
                    onAction = { openBatterySettings(context) }
                )
            }
        }

        // 2. Live Adhan & Voice-Over Testing
        item {
            SettingsSectionCard(title = "صوت الأذان والتنبيه الصوتي قبل الصلاة") {
                Text(
                    text = "نغمة ومقام الأذان (تعمل بدون إنترنت)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                MuezzinProfile.entries.forEach { profile ->
                    Surface(
                        onClick = { onUpdateMuezzinProfile(profile) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (settings.muezzinProfile == profile) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.muezzinProfile == profile,
                                onClick = { onUpdateMuezzinProfile(profile) }
                            )
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(profile.arabicName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    profile.descriptionAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                SettingsToggleRow(
                    title = "تدرج ارتفاع الصوت (Fade-in)",
                    subtitle = "يرتفع صوت الأذان تدريجيًا بهدوء",
                    checked = settings.volumeFadeIn,
                    onCheckedChange = onUpdateVolumeFadeIn
                )
                SettingsToggleRow(
                    title = "احترام وضع عدم الإزعاج (DND)",
                    subtitle = "الاكتفاء بالاهتزاز عند تفعيل وضع عدم الإزعاج بالهاتف",
                    checked = settings.respectDnd,
                    onCheckedChange = onUpdateRespectDnd
                )
                SettingsToggleRow(
                    title = "تشغيل التذكير الصوتي على قناة المنبه",
                    subtitle = "ينطق التذكير حتى لو كان صوت الإشعارات منخفضًا",
                    checked = settings.useAlarmStreamForVoiceOver,
                    onCheckedChange = onUpdateUseAlarmStream
                )

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "سرعة النطق الصوتي العربي (TTS)",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = settings.ttsSpeechRate,
                    onValueChange = onUpdateTtsSpeechRate,
                    valueRange = 0.7f..1.25f,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onPreviewVoiceOver(PrayerType.DHUHR, 5) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_test_voiceover"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تجربة الصوتي")
                    }

                    Button(
                        onClick = { onPreviewAdhan(PrayerType.DHUHR) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_test_adhan"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تجربة الأذان")
                    }
                }
            }
        }

        // 3. Calculation Method, Asr Madhab & Hijri Offset
        item {
            SettingsSectionCard(title = "طريقة الحساب الفلكي والمذهب") {
                CalculationMethod.entries.forEach { method ->
                    Surface(
                        onClick = { onUpdateCalculationMethod(method) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (settings.calculationMethod == method) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.calculationMethod == method,
                                onClick = { onUpdateCalculationMethod(method) }
                            )
                            Text(
                                text = method.arabicName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (settings.calculationMethod == method) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "حساب وقت صلاة العصر",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AsrMadhab.entries.forEach { madhab ->
                        FilterChip(
                            selected = settings.asrMadhab == madhab,
                            onClick = { onUpdateAsrMadhab(madhab) },
                            label = { Text(if (madhab == AsrMadhab.SHAFII) "الجمهور (الشافعي)" else "الحنفي") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("تعديل التاريخ الهجري يدويًا", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "التعديل الحالي: ${settings.hijriOffsetDays} يوم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onAdjustHijriOffset(-1) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص يوم")
                        }
                        Text(
                            text = "${settings.hijriOffsetDays}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = { onAdjustHijriOffset(1) }) {
                            Icon(Icons.Filled.Add, contentDescription = "زيادة يوم")
                        }
                    }
                }
            }
        }

        // 4. Theme Appearance
        item {
            SettingsSectionCard(title = "المظهر والوضع الليلي") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateThemeMode(mode) },
                            label = { Text(mode.arabicLabel) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_mode_${mode.id}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isGranted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isGranted) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "مفعّل",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(start = 8.dp)
            )
        } else {
            TextButton(onClick = onAction) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            openAppDetailsSettings(context)
        }
    }
}

private fun openBatterySettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        openAppDetailsSettings(context)
    }
}

private fun openAppDetailsSettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}
