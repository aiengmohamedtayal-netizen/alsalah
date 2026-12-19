package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.datasets.OfflineCityDataset
import com.example.data.datasets.OfflineQuranDataset
import com.example.domain.engine.AstronomicalPrayerCalculator
import com.example.domain.model.AdhanMode
import com.example.domain.model.CityLocation
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.PerPrayerAlertConfig
import com.example.domain.model.PrayerTimeEntry
import com.example.domain.model.PrayerType
import com.example.domain.model.UserPrayerSettings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.DeepObsidianEmerald
import com.example.ui.theme.LuminousGold
import com.example.ui.theme.MintJade
import com.example.ui.theme.WarmIvory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerHubScreen(
    settings: UserPrayerSettings,
    schedule: DailyPrayerSchedule,
    isDetectingLocation: Boolean,
    onRequestGpsLocation: () -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onAdjustHijriOffset: (Int) -> Unit,
    onUpdatePrayerAlert: (PerPrayerAlertConfig) -> Unit,
    onPreviewAdhan: (PrayerType) -> Unit,
    onPreviewVoiceOver: (PrayerType, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPrayerForSheet by remember { mutableStateOf<PrayerType?>(null) }
    var showCityPicker by remember { mutableStateOf(false) }
    val todayVerse = remember { OfflineQuranDataset.todayVerse() }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SanctuaryHeroCard(
                    settings = settings,
                    schedule = schedule,
                    isDetectingLocation = isDetectingLocation,
                    onCityClick = { showCityPicker = true },
                    onGpsClick = onRequestGpsLocation,
                    onAdjustHijri = onAdjustHijriOffset
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مواقيت اليوم",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = settings.calculationMethod.shortArabicName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            items(schedule.entries, key = { it.type.id }) { entry ->
                val alertConfig = settings.prayerAlerts[entry.type] ?: PerPrayerAlertConfig(entry.type)
                PrayerScheduleRow(
                    entry = entry,
                    alertConfig = alertConfig,
                    onClick = { selectedPrayerForSheet = entry.type }
                )
            }

            item {
                Spacer(Modifier.height(4.dp))
                DailyVerseReflectionCard(
                    verseText = todayVerse.textUthmani,
                    referenceAr = todayVerse.referenceAr
                )
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (selectedPrayerForSheet != null) {
        val prayer = selectedPrayerForSheet!!
        val currentConfig = settings.prayerAlerts[prayer] ?: PerPrayerAlertConfig(prayer)
        PrayerAlertConfigSheet(
            config = currentConfig,
            onDismiss = { selectedPrayerForSheet = null },
            onSave = { updated ->
                onUpdatePrayerAlert(updated)
            },
            onPreviewAdhan = { onPreviewAdhan(prayer) },
            onPreviewVoiceOver = { mins -> onPreviewVoiceOver(prayer, mins) }
        )
    }

    if (showCityPicker) {
        CityPickerSheet(
            currentCity = settings.city,
            onDismiss = { showCityPicker = false },
            onSelectCity = {
                onSelectCity(it)
                showCityPicker = false
            },
            onDetectGps = {
                showCityPicker = false
                onRequestGpsLocation()
            }
        )
    }
}

@Composable
private fun SanctuaryHeroCard(
    settings: UserPrayerSettings,
    schedule: DailyPrayerSchedule,
    isDetectingLocation: Boolean,
    onCityClick: () -> Unit,
    onGpsClick: () -> Unit,
    onAdjustHijri: (Int) -> Unit
) {
    val nextPrayer = schedule.nextPrayer
    val countdownClock = AstronomicalPrayerCalculator.formatCountdownClock(schedule.remainingMillis)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_hero_card"),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, LuminousGold.copy(alpha = 0.42f)),
        colors = CardDefaults.cardColors(containerColor = DeepObsidianEmerald),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(264.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_sanctuary_1797632635132),
                contentDescription = stringResource(R.string.cd_app_hero),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                DeepObsidianEmerald.copy(alpha = 0.65f),
                                DeepObsidianEmerald.copy(alpha = 0.58f),
                                DeepObsidianEmerald.copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: City Picker + GPS Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onCityClick,
                        shape = RoundedCornerShape(50),
                        color = DeepObsidianEmerald.copy(alpha = 0.72f),
                        border = BorderStroke(0.8.dp, LuminousGold.copy(alpha = 0.4f)),
                        modifier = Modifier.testTag("city_picker_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = stringResource(R.string.cd_city_picker),
                                tint = LuminousGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${settings.city.nameAr}، ${settings.city.countryAr}",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmIvory
                            )
                        }
                    }

                    IconButton(
                        onClick = onGpsClick,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(DeepObsidianEmerald.copy(alpha = 0.72f))
                            .border(0.8.dp, LuminousGold.copy(alpha = 0.4f), CircleShape)
                            .testTag("gps_detect_button")
                    ) {
                        if (isDetectingLocation) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = LuminousGold,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = stringResource(R.string.cd_gps_refresh),
                                tint = LuminousGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Middle: Next Prayer + Live Ticking Countdown
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (schedule.isNextPrayerTomorrow) {
                            "الصلاة القادمة (غدًا) • ${nextPrayer?.type?.arabicName ?: "الفجر"}"
                        } else {
                            "الصلاة القادمة • ${nextPrayer?.type?.arabicName ?: "الفجر"}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = LuminousGold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = countdownClock,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 44.sp,
                            letterSpacing = 1.5.sp
                        ),
                        color = WarmIvory,
                        modifier = Modifier.testTag("next_prayer_countdown")
                    )
                    Text(
                        text = "موعد الأذان ${nextPrayer?.formattedTimeAr ?: "--:--"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MintJade,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Bottom Row: Hijri Date with ± adjustment & Gregorian date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = schedule.hijriDate.formattedAr,
                            style = MaterialTheme.typography.labelLarge,
                            color = WarmIvory
                        )
                        Text(
                            text = schedule.gregorianDateAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmIvory.copy(alpha = 0.72f)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onAdjustHijri(-1) },
                            modifier = Modifier.testTag("hijri_minus_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "إنقاص التاريخ الهجري يومًا",
                                tint = LuminousGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (settings.hijriOffsetDays == 0) "هجري"
                            else if (settings.hijriOffsetDays > 0) "+${settings.hijriOffsetDays}"
                            else "${settings.hijriOffsetDays}",
                            style = MaterialTheme.typography.labelSmall,
                            color = LuminousGold
                        )
                        IconButton(
                            onClick = { onAdjustHijri(1) },
                            modifier = Modifier.testTag("hijri_plus_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "زيادة التاريخ الهجري يومًا",
                                tint = LuminousGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerScheduleRow(
    entry: PrayerTimeEntry,
    alertConfig: PerPrayerAlertConfig,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (entry.isNext) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = spring(),
        label = "prayer_row_bg"
    )
    val borderColor = if (entry.isNext) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_row_${entry.type.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (entry.isNext) 1.4.dp else 0.8.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (entry.isNext) 4.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (entry.isNext) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = prayerIcon(entry.type),
                        contentDescription = entry.type.arabicName,
                        tint = if (entry.isNext) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.type.arabicName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (entry.isNext) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (entry.isNext) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                        if (entry.isNext) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "القادمة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (entry.type.isObligatory) {
                        val reminderSubtitle = buildString {
                            append(alertConfig.adhanMode.arabicLabel)
                            if (alertConfig.preReminderMinutes > 0) {
                                append(" • قبل ")
                                append(AstronomicalPrayerCalculator.toArabicDigits(alertConfig.preReminderMinutes.toString()))
                                append(" د")
                                if (alertConfig.voiceOverEnabled) append(" (صوتي)")
                            }
                        }
                        Text(
                            text = reminderSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "بداية وقت الضحى بعد ١٥ دقيقة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.formattedTimeAr,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (entry.isNext) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface
                )
                if (entry.type.isObligatory) {
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        imageVector = when (alertConfig.adhanMode) {
                            AdhanMode.FULL_ADHAN -> Icons.Filled.NotificationsActive
                            AdhanMode.VIBRATE -> Icons.Filled.Vibration
                            AdhanMode.SILENT -> Icons.Filled.NotificationsOff
                        },
                        contentDescription = stringResource(R.string.cd_prayer_alert_settings),
                        tint = if (alertConfig.adhanMode == AdhanMode.SILENT) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyVerseReflectionCard(
    verseText: String,
    referenceAr: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "آية اليوم",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "﴿ $verseText ﴾",
                fontFamily = AmiriFontFamily,
                fontSize = 21.sp,
                lineHeight = 38.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = referenceAr,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrayerAlertConfigSheet(
    config: PerPrayerAlertConfig,
    onDismiss: () -> Unit,
    onSave: (PerPrayerAlertConfig) -> Unit,
    onPreviewAdhan: () -> Unit,
    onPreviewVoiceOver: (Int) -> Unit
) {
    var mode by remember(config) { mutableStateOf(config.adhanMode) }
    var preMinutes by remember(config) { mutableStateOf(config.preReminderMinutes) }
    var voiceOver by remember(config) { mutableStateOf(config.voiceOverEnabled) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "إعدادات تنبيه صلاة ${config.prayer.arabicName}",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "وضع الأذان عند دخول الوقت",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdhanMode.entries.forEach { option ->
                    FilterChip(
                        selected = mode == option,
                        onClick = {
                            mode = option
                            onSave(config.copy(adhanMode = option, preReminderMinutes = preMinutes, voiceOverEnabled = voiceOver))
                        },
                        label = { Text(option.arabicLabel) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "التذكير الصوتي قبل الأذان",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            val offsets = listOf(0, 5, 10, 15, 30)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                offsets.forEach { mins ->
                    FilterChip(
                        selected = preMinutes == mins,
                        onClick = {
                            preMinutes = mins
                            onSave(config.copy(adhanMode = mode, preReminderMinutes = mins, voiceOverEnabled = voiceOver))
                        },
                        label = {
                            Text(
                                if (mins == 0) "إيقاف"
                                else "${AstronomicalPrayerCalculator.toArabicDigits(mins.toString())} د"
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (preMinutes > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "نطق التنبيه صوتيًا بالعربية (TTS)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "«${config.prayer.spokenPrePrayerPhrase(preMinutes)}»",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Switch(
                        checked = voiceOver,
                        onCheckedChange = {
                            voiceOver = it
                            onSave(config.copy(adhanMode = mode, preReminderMinutes = preMinutes, voiceOverEnabled = it))
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onPreviewVoiceOver(if (preMinutes > 0) preMinutes else 5) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_test_voiceover_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تجربة التذكير")
                }

                Button(
                    onClick = onPreviewAdhan,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_test_adhan_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تجربة الأذان")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CityPickerSheet(
    currentCity: CityLocation,
    onDismiss: () -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onDetectGps: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) { OfflineCityDataset.search(query) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "اختر المدينة أو استخدم GPS",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Button(
                onClick = onDetectGps,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("city_sheet_gps_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("تحديد الموقع تلقائيًا عبر GPS")
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("city_search_input"),
                placeholder = { Text("ابحث عن مدينة (القاهرة، مكة، الرياض...)") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { city ->
                    val isSelected = city.id == currentCity.id
                    Surface(
                        onClick = { onSelectCity(city) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = city.nameAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = city.countryAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "محدد",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun prayerIcon(type: PrayerType): ImageVector = when (type) {
    PrayerType.FAJR -> Icons.Filled.WbTwilight
    PrayerType.SUNRISE -> Icons.Outlined.LightMode
    PrayerType.DHUHR -> Icons.Filled.WbSunny
    PrayerType.ASR -> Icons.Outlined.LightMode
    PrayerType.MAGHRIB -> Icons.Outlined.NightsStay
    PrayerType.ISHA -> Icons.Outlined.Bedtime
}
