package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.KhatmahJuzEntity
import com.example.data.local.QuranBookmarkEntity
import com.example.data.local.TasbihStatsEntity
import com.example.data.repository.IslamicSuiteRepository
import com.example.domain.engine.AstronomicalPrayerCalculator
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.MuezzinProfile
import com.example.domain.model.PerPrayerAlertConfig
import com.example.domain.model.PrayerType
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPrayerSettings
import com.example.system.alarm.PrayerAlarmScheduler
import com.example.system.location.DeviceLocationHelper
import com.example.system.service.AdhanForegroundService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlSalahViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = IslamicSuiteRepository(appContext)

    val settings: StateFlow<UserPrayerSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPrayerSettings()
    )

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }

    val schedule: StateFlow<DailyPrayerSchedule> = combine(settings, tickerFlow) { cfg, now ->
        AstronomicalPrayerCalculator.calculateDailySchedule(
            latitude = cfg.city.latitude,
            longitude = cfg.city.longitude,
            method = cfg.calculationMethod,
            madhab = cfg.asrMadhab,
            hijriOffsetDays = cfg.hijriOffsetDays,
            nowMillis = now,
            timeZone = java.util.TimeZone.getTimeZone(cfg.city.timeZoneId)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AstronomicalPrayerCalculator.calculateDailySchedule(
            latitude = 30.0444,
            longitude = 31.2357,
            method = CalculationMethod.EGYPTIAN,
            madhab = AsrMadhab.SHAFII,
            hijriOffsetDays = 0,
            timeZone = java.util.TimeZone.getTimeZone("Africa/Cairo")
        )
    )

    val azkarProgress: StateFlow<Map<String, Int>> = repository.observeTodayAzkarProgress().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    val tasbihStats: StateFlow<Map<String, TasbihStatsEntity>> = repository.observeTasbihStats().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    val khatmahJuz: StateFlow<List<KhatmahJuzEntity>> = repository.observeKhatmahJuz().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val bookmarks: StateFlow<List<QuranBookmarkEntity>> = repository.observeBookmarks().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _isDetectingLocation = MutableStateFlow(false)
    val isDetectingLocation: StateFlow<Boolean> = _isDetectingLocation.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _promptOpenLocationSettings = MutableStateFlow(false)
    val promptOpenLocationSettings: StateFlow<Boolean> = _promptOpenLocationSettings.asStateFlow()

    init {
        AdhanForegroundService.ensureNotificationChannels(appContext)
        viewModelScope.launch {
            repository.ensureDefaultPresetsSeeded()
            val current = repository.getSettingsSnapshot()
            PrayerAlarmScheduler.rescheduleAll(appContext, current)
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
        _promptOpenLocationSettings.value = false
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private fun rescheduleNow() {
        viewModelScope.launch {
            val latest = repository.getSettingsSnapshot()
            PrayerAlarmScheduler.rescheduleAll(appContext, latest)
        }
    }

    fun selectCity(city: CityLocation) {
        viewModelScope.launch {
            repository.updateCity(city, fromGps = false)
            rescheduleNow()
            _snackbarMessage.value = "تم تحديث المدينة إلى ${city.nameAr}"
        }
    }

    fun detectGpsLocation() {
        viewModelScope.launch {
            _isDetectingLocation.value = true
            try {
                when (val result = DeviceLocationHelper.fetchCurrentCityLocation(appContext)) {
                    is com.example.system.location.LocationFetchResult.Success -> {
                        repository.updateCity(result.city, fromGps = true)
                        rescheduleNow()
                        _snackbarMessage.value = "تم تحديد الموقع بنجاح: ${result.city.nameAr}"
                    }
                    com.example.system.location.LocationFetchResult.LocationServicesOff -> {
                        _promptOpenLocationSettings.value = true
                        _snackbarMessage.value = "خدمة الموقع (GPS) مغلقة على الهاتف — يرجى تفعيلها"
                    }
                    com.example.system.location.LocationFetchResult.PermissionDenied -> {
                        _snackbarMessage.value = "يرجى منح إذن الموقع الجغرافي أولاً"
                    }
                    com.example.system.location.LocationFetchResult.Unavailable -> {
                        _snackbarMessage.value = "لم يتم التقاط إشارة GPS حاليًا — تأكد من تفعيل الموقع أو اختر مدينتك من القائمة"
                    }
                }
            } finally {
                _isDetectingLocation.value = false
            }
        }
    }

    fun updateCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch {
            repository.updateCalculationMethod(method)
            rescheduleNow()
        }
    }

    fun updateAsrMadhab(madhab: AsrMadhab) {
        viewModelScope.launch {
            repository.updateAsrMadhab(madhab)
            rescheduleNow()
        }
    }

    fun adjustHijriOffset(delta: Int) {
        viewModelScope.launch {
            val next = (settings.value.hijriOffsetDays + delta).coerceIn(-2, 2)
            repository.updateHijriOffset(next)
            rescheduleNow()
        }
    }

    fun updatePerPrayerConfig(config: PerPrayerAlertConfig) {
        viewModelScope.launch {
            repository.updatePerPrayerConfig(config)
            rescheduleNow()
        }
    }

    fun updateMuezzinProfile(profile: MuezzinProfile) {
        viewModelScope.launch { repository.updateMuezzinProfile(profile) }
    }

    fun updateVolumeFadeIn(enabled: Boolean) {
        viewModelScope.launch { repository.updateVolumeFadeIn(enabled) }
    }

    fun updateRespectDnd(enabled: Boolean) {
        viewModelScope.launch { repository.updateRespectDnd(enabled) }
    }

    fun updateUseAlarmStream(enabled: Boolean) {
        viewModelScope.launch { repository.updateUseAlarmStream(enabled) }
    }

    fun updateTtsSpeechRate(rate: Float) {
        viewModelScope.launch { repository.updateTtsSpeechRate(rate) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.updateThemeMode(mode) }
    }

    fun previewAdhan(prayer: PrayerType) {
        val time = schedule.value.entries.firstOrNull { it.type == prayer }?.formattedTimeAr ?: ""
        AdhanForegroundService.triggerPreviewAdhan(appContext, prayer, time)
        _snackbarMessage.value = "جاري تجربة أذان ${prayer.arabicName}"
    }

    fun previewVoiceOver(prayer: PrayerType, minutes: Int) {
        val safeMinutes = if (minutes > 0) minutes else 5
        AdhanForegroundService.triggerPreviewVoiceOver(appContext, prayer, safeMinutes)
        _snackbarMessage.value = prayer.spokenPrePrayerPhrase(safeMinutes)
    }

    // --- Azkar & Tasbih ---
    fun incrementZikr(zikrId: String, targetCount: Int) {
        viewModelScope.launch { repository.incrementZikrProgress(zikrId, targetCount) }
    }

    fun resetZikr(zikrId: String) {
        viewModelScope.launch { repository.resetZikrProgress(zikrId) }
    }

    fun tapTasbih(presetId: String, defaultTarget: Int) {
        viewModelScope.launch { repository.incrementTasbih(presetId, defaultTarget) }
    }

    fun resetTasbih(presetId: String) {
        viewModelScope.launch { repository.resetTasbihCurrent(presetId) }
    }

    fun setTasbihTarget(presetId: String, target: Int) {
        viewModelScope.launch { repository.setTasbihTarget(presetId, target) }
    }

    // --- Khatmah & Bookmarks ---
    fun toggleJuzCompletion(juzNumber: Int, totalPages: Int) {
        viewModelScope.launch { repository.toggleJuzCompletion(juzNumber, totalPages) }
    }

    fun adjustJuzPages(juzNumber: Int, delta: Int, maxPages: Int) {
        viewModelScope.launch { repository.adjustJuzPages(juzNumber, delta, maxPages) }
    }

    fun resetKhatmah() {
        viewModelScope.launch {
            repository.resetKhatmah()
            _snackbarMessage.value = "تم بدء ختمة جديدة بفضل الله"
        }
    }

    fun toggleBookmark(surahNumber: Int, ayahNumber: Int, surahNameAr: String, excerptAr: String, isBookmarked: Boolean) {
        viewModelScope.launch {
            repository.toggleBookmark(surahNumber, ayahNumber, surahNameAr, excerptAr, isBookmarked)
        }
    }
}
