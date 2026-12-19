package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.datasets.AzkarCategory
import com.example.data.datasets.OfflineAzkarDataset
import com.example.data.datasets.TasbihPreset
import com.example.data.datasets.ZikrItem
import com.example.data.local.TasbihStatsEntity
import com.example.domain.engine.AstronomicalPrayerCalculator
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AzkarTextStyle

private enum class AzkarTab(val titleAr: String) {
    MORNING("الصباح"),
    EVENING("المساء"),
    POST_PRAYER("بعد الصلاة"),
    SLEEP("النوم"),
    TASBIH("السبحة")
}

@Composable
fun AzkarTasbihScreen(
    azkarProgress: Map<String, Int>,
    tasbihStats: Map<String, TasbihStatsEntity>,
    onIncrementZikr: (String, Int) -> Unit,
    onResetZikr: (String) -> Unit,
    onTapTasbih: (String, Int) -> Unit,
    onResetTasbih: (String) -> Unit,
    onSetTasbihTarget: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(AzkarTab.MORNING) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
    ) {
        // Header + Category Chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "حصن المسلم والسبحة",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AzkarTab.entries) { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.titleAr) },
                        modifier = Modifier.testTag("azkar_tab_${tab.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        if (selectedTab == AzkarTab.TASBIH) {
            DigitalTasbihSection(
                tasbihStats = tasbihStats,
                onTapTasbih = onTapTasbih,
                onResetTasbih = onResetTasbih,
                onSetTasbihTarget = onSetTasbihTarget
            )
        } else {
            val category = when (selectedTab) {
                AzkarTab.MORNING -> AzkarCategory.MORNING
                AzkarTab.EVENING -> AzkarCategory.EVENING
                AzkarTab.POST_PRAYER -> AzkarCategory.POST_PRAYER
                AzkarTab.SLEEP -> AzkarCategory.SLEEP
                AzkarTab.TASBIH -> AzkarCategory.MORNING
            }
            val itemsList = remember(category) { OfflineAzkarDataset.byCategory(category) }
            val completedCount = itemsList.count { (azkarProgress[it.id] ?: 0) >= it.targetCount }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = category.titleAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = AstronomicalPrayerCalculator.toArabicDigits("$completedCount / ${itemsList.size} مكتمل"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = {
                                    if (itemsList.isEmpty()) 0f else completedCount.toFloat() / itemsList.size
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surface
                            )
                        }
                    }
                }

                items(itemsList, key = { it.id }) { zikr ->
                    val current = azkarProgress[zikr.id] ?: 0
                    ZikrCard(
                        item = zikr,
                        currentCount = current,
                        onTap = { onIncrementZikr(zikr.id, zikr.targetCount) },
                        onReset = { onResetZikr(zikr.id) }
                    )
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun ZikrCard(
    item: ZikrItem,
    currentCount: Int,
    onTap: () -> Unit,
    onReset: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isDone = currentCount >= item.targetCount
    val progress = (currentCount.toFloat() / item.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)

    Card(
        onClick = {
            if (!isDone) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onTap()
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("zikr_card_${item.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isDone) 1.2.dp else 0.8.dp,
            color = if (isDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.titleAr,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (currentCount > 0) {
                        IconButton(onClick = onReset) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "إعادة الذكر",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) {
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxSize(),
                            color = if (isDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeWidth = 3.5.dp
                        )
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "مكتمل",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text(
                                text = AstronomicalPrayerCalculator.toArabicDigits("${item.targetCount - currentCount}"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = item.textAr,
                style = AzkarTextStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = item.virtueAr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DigitalTasbihSection(
    tasbihStats: Map<String, TasbihStatsEntity>,
    onTapTasbih: (String, Int) -> Unit,
    onResetTasbih: (String) -> Unit,
    onSetTasbihTarget: (String, Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val presets = OfflineAzkarDataset.tasbihPresets
    var selectedPreset by remember { mutableStateOf<TasbihPreset>(presets.first()) }
    val stats = tasbihStats[selectedPreset.id] ?: TasbihStatsEntity(
        presetId = selectedPreset.id,
        targetCount = selectedPreset.defaultTarget
    )
    val totalToday = tasbihStats.values.sumOf { it.todayCount }
    val maxStreak = tasbihStats.values.maxOfOrNull { it.streakDays } ?: 0

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "tasbih_scale"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Streak & Daily Totals Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatBadgeCard(
                    title = "تسبيحات اليوم",
                    value = AstronomicalPrayerCalculator.toArabicDigits(totalToday.toString()),
                    modifier = Modifier.weight(1f)
                )
                StatBadgeCard(
                    title = "سلسلة الالتزام",
                    value = "${AstronomicalPrayerCalculator.toArabicDigits(maxStreak.toString())} يوم",
                    showFlame = true,
                    modifier = Modifier.weight(1f)
                )
                StatBadgeCard(
                    title = "الإجمالي",
                    value = AstronomicalPrayerCalculator.toArabicDigits(stats.lifetimeCount.toString()),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Preset selector
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(presets, key = { it.id }) { preset ->
                    FilterChip(
                        selected = preset.id == selectedPreset.id,
                        onClick = { selectedPreset = preset },
                        label = { Text(preset.phraseAr, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        // Active Phrase Card
        item {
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
                    Text(
                        text = selectedPreset.phraseAr,
                        fontFamily = AmiriFontFamily,
                        fontSize = 26.sp,
                        lineHeight = 42.sp,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = selectedPreset.subtitleAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Interactive Radial Bead Counter
        item {
            val target = stats.targetCount
            val ringProgress = if (target > 0) (stats.currentCount.toFloat() / target).coerceIn(0f, 1f) else 1f

            Box(
                modifier = Modifier.padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { ringProgress },
                    modifier = Modifier.size(216.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeWidth = 8.dp
                )

                Box(
                    modifier = Modifier
                        .size(184.dp)
                        .scale(buttonScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(bounded = true),
                            onClickLabel = stringResource(R.string.cd_tasbih_button)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTapTasbih(selectedPreset.id, selectedPreset.defaultTarget)
                        }
                        .testTag("tasbih_tap_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = AstronomicalPrayerCalculator.toArabicDigits(stats.currentCount.toString()),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (target > 0) "من ${AstronomicalPrayerCalculator.toArabicDigits(target.toString())}"
                            else "عدّ مفتوح",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Target selector & Reset row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(33, 99, 100, 0).forEach { targetVal ->
                    FilterChip(
                        selected = stats.targetCount == targetVal,
                        onClick = { onSetTasbihTarget(selectedPreset.id, targetVal) },
                        label = {
                            Text(
                                if (targetVal == 0) "مفتوح"
                                else AstronomicalPrayerCalculator.toArabicDigits(targetVal.toString())
                            )
                        },
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = { onResetTasbih(selectedPreset.id) },
                    modifier = Modifier.testTag("tasbih_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_reset_tasbih),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun StatBadgeCard(
    title: String,
    value: String,
    showFlame: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showFlame) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
