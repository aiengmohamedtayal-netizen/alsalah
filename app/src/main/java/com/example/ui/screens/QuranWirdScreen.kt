package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.datasets.OfflineQuranDataset
import com.example.data.datasets.QuranSurah
import com.example.data.local.KhatmahJuzEntity
import com.example.data.local.QuranBookmarkEntity
import com.example.domain.engine.AstronomicalPrayerCalculator
import com.example.ui.theme.AmiriFontFamily

private enum class QuranTab(val titleAr: String) {
    READER("المصحف المصغّر"),
    KHATMAH("متتبع الختمة")
}

@Composable
fun QuranWirdScreen(
    khatmahJuz: List<KhatmahJuzEntity>,
    bookmarks: List<QuranBookmarkEntity>,
    onToggleJuzCompletion: (Int, Int) -> Unit,
    onAdjustJuzPages: (Int, Int, Int) -> Unit,
    onResetKhatmah: () -> Unit,
    onToggleBookmark: (Int, Int, String, String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(QuranTab.READER) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "القرآن والورد اليومي",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuranTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.titleAr) },
                        modifier = Modifier.testTag("quran_tab_${tab.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        if (activeTab == QuranTab.READER) {
            OfflineQuranReaderSection(
                bookmarks = bookmarks,
                onToggleBookmark = onToggleBookmark
            )
        } else {
            KhatmahTrackerSection(
                khatmahJuz = khatmahJuz,
                onToggleJuzCompletion = onToggleJuzCompletion,
                onAdjustJuzPages = onAdjustJuzPages,
                onResetKhatmah = onResetKhatmah
            )
        }
    }
}

@Composable
private fun OfflineQuranReaderSection(
    bookmarks: List<QuranBookmarkEntity>,
    onToggleBookmark: (Int, Int, String, String, Boolean) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSurahNumber by remember { mutableStateOf(OfflineQuranDataset.bundledSurahs.first().number) }
    var fontSizeSp by remember { mutableFloatStateOf(24f) }

    val searchResults = remember(searchQuery) {
        OfflineQuranDataset.searchSurahsAndAyahs(searchQuery)
    }
    val activePair = remember(searchResults, selectedSurahNumber) {
        searchResults.firstOrNull { it.first.number == selectedSurahNumber }
            ?: searchResults.firstOrNull()
    }
    val bookmarkIds = remember(bookmarks) { bookmarks.map { it.bookmarkId }.toSet() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Offline Search & Font size toolbar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quran_search_input"),
                    placeholder = { Text("ابحث في الآيات أو السور...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(18f) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "تصغير الخط", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(36f) }) {
                            Icon(Icons.Filled.Add, contentDescription = "تكبير الخط", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Surah Selector Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(searchResults, key = { it.first.number }) { (surah, _) ->
                    FilterChip(
                        selected = activePair?.first?.number == surah.number,
                        onClick = { selectedSurahNumber = surah.number },
                        label = { Text(surah.nameAr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        // Saved Bookmarks Strip (if any)
        if (bookmarks.isNotEmpty() && searchQuery.isBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "العلامات المحفوظة",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(bookmarks, key = { it.bookmarkId }) { bm ->
                            Surface(
                                onClick = { selectedSurahNumber = bm.surahNumber },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bookmark,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${bm.surahNameAr} • آية ${AstronomicalPrayerCalculator.toArabicDigits(bm.ayahNumber.toString())}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activePair == null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "لا توجد نتائج مطابقة للبحث في السور المدمجة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp)
                    )
                }
            }
        } else {
            val (surah, ayahs) = activePair
            item {
                SurahHeaderBanner(surah)
            }

            items(ayahs, key = { "${surah.number}_${it.numberInSurah}" }) { ayah ->
                val bmId = "${surah.number}_${ayah.numberInSurah}"
                val isBookmarked = bmId in bookmarkIds
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${ayah.textUthmani}  ﴿${AstronomicalPrayerCalculator.toArabicDigits(ayah.numberInSurah.toString())}﴾",
                            fontFamily = AmiriFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.92f).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    onToggleBookmark(
                                        surah.number,
                                        ayah.numberInSurah,
                                        surah.nameAr,
                                        ayah.textUthmani.take(40),
                                        isBookmarked
                                    )
                                },
                                modifier = Modifier.testTag("bookmark_ayah_${surah.number}_${ayah.numberInSurah}")
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = stringResource(R.string.cd_bookmark),
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SurahHeaderBanner(surah: QuranSurah) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = surah.nameAr,
                fontFamily = AmiriFontFamily,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${surah.revelationTypeAr} • ${surah.subtitleAr}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (surah.showBismillah) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                    fontFamily = AmiriFontFamily,
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun KhatmahTrackerSection(
    khatmahJuz: List<KhatmahJuzEntity>,
    onToggleJuzCompletion: (Int, Int) -> Unit,
    onAdjustJuzPages: (Int, Int, Int) -> Unit,
    onResetKhatmah: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }
    val progressByJuz = remember(khatmahJuz) { khatmahJuz.associateBy { it.juzNumber } }
    val totalPages = OfflineQuranDataset.allJuzInfo.sumOf { it.totalPages }
    val pagesRead = OfflineQuranDataset.allJuzInfo.sumOf { info ->
        progressByJuz[info.juzNumber]?.pagesRead ?: 0
    }
    val completedJuzCount = OfflineQuranDataset.allJuzInfo.count { info ->
        progressByJuz[info.juzNumber]?.isCompleted == true
    }
    val progressFraction = if (totalPages > 0) (pagesRead.toFloat() / totalPages).coerceIn(0f, 1f) else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("khatmah_summary_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "تقدم الختمة الحالية",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = AstronomicalPrayerCalculator.toArabicDigits(
                                    "$completedJuzCount من ٣٠ جزء • $pagesRead / $totalPages صفحة"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { showResetDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "بدء ختمة جديدة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surface
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "الورد اليومي المقترح: جزء واحد (٢٠ صفحة) لإتمام الختمة خلال ٣٠ يومًا",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(OfflineQuranDataset.allJuzInfo, key = { it.juzNumber }) { info ->
            val entity = progressByJuz[info.juzNumber]
            val isCompleted = entity?.isCompleted == true
            val currentPages = entity?.pagesRead ?: 0

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("khatmah_juz_${info.juzNumber}"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isCompleted) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    width = if (isCompleted) 1.2.dp else 0.8.dp,
                    color = if (isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onToggleJuzCompletion(info.juzNumber, info.totalPages) },
                            modifier = Modifier.testTag("toggle_juz_${info.juzNumber}")
                        ) {
                            Icon(
                                imageVector = if (isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = "تحديد ${info.nameAr}",
                                tint = if (isCompleted) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column {
                            Text(
                                text = info.nameAr,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = info.rangeAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onAdjustJuzPages(info.juzNumber, -2, info.totalPages) }
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص الصفحات", modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = AstronomicalPrayerCalculator.toArabicDigits("$currentPages/${info.totalPages}"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = { onAdjustJuzPages(info.juzNumber, 2, info.totalPages) }
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "زيادة الصفحات", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("بدء ختمة جديدة؟") },
            text = { Text("سيتم تصفير تقدم الأجزاء الحالية لتبدأ ختمة جديدة للقرآن الكريم.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetKhatmah()
                    }
                ) {
                    Text("نعم، ابدأ من جديد")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}
