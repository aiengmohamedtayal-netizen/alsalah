package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AdhanMode
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.domain.model.MuezzinProfile
import com.example.domain.model.PerPrayerAlertConfig
import com.example.domain.model.PrayerType
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPrayerSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.prayerSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "alsalah_settings"
)

class PrayerSettingsDataStore(private val context: Context) {

    private object Keys {
        val CITY_ID = stringPreferencesKey("city_id")
        val CITY_NAME_AR = stringPreferencesKey("city_name_ar")
        val COUNTRY_NAME_AR = stringPreferencesKey("country_name_ar")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
        val USE_AUTO_GPS = booleanPreferencesKey("use_auto_gps")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val ASR_MADHAB = stringPreferencesKey("asr_madhab")
        val HIJRI_OFFSET = intPreferencesKey("hijri_offset")
        val MUEZZIN_PROFILE = stringPreferencesKey("muezzin_profile")
        val VOLUME_FADE_IN = booleanPreferencesKey("volume_fade_in")
        val RESPECT_DND = booleanPreferencesKey("respect_dnd")
        val USE_ALARM_STREAM = booleanPreferencesKey("use_alarm_stream")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val THEME_MODE = stringPreferencesKey("theme_mode")

        fun adhanModeKey(prayer: PrayerType) = stringPreferencesKey("prayer_${prayer.id}_adhan_mode")
        fun preMinutesKey(prayer: PrayerType) = intPreferencesKey("prayer_${prayer.id}_pre_minutes")
        fun voiceOverKey(prayer: PrayerType) = booleanPreferencesKey("prayer_${prayer.id}_voice_over")
    }

    val settingsFlow: Flow<UserPrayerSettings> = context.prayerSettingsDataStore.data.map { prefs ->
        val defaultSettings = UserPrayerSettings()
        val resolvedCityId = prefs[Keys.CITY_ID] ?: defaultSettings.city.id
        val city = CityLocation(
            id = resolvedCityId,
            nameAr = prefs[Keys.CITY_NAME_AR] ?: defaultSettings.city.nameAr,
            countryAr = prefs[Keys.COUNTRY_NAME_AR] ?: defaultSettings.city.countryAr,
            latitude = prefs[Keys.LATITUDE] ?: defaultSettings.city.latitude,
            longitude = prefs[Keys.LONGITUDE] ?: defaultSettings.city.longitude,
            timeZoneId = prefs[Keys.TIMEZONE_ID]
                ?: com.example.data.datasets.OfflineCityDataset.findTimeZoneForCityId(resolvedCityId)
        )

        val alertMap = PrayerType.entries.associateWith { prayer ->
            val defaultCfg = PerPrayerAlertConfig(prayer)
            PerPrayerAlertConfig(
                prayer = prayer,
                adhanMode = AdhanMode.fromId(prefs[Keys.adhanModeKey(prayer)] ?: defaultCfg.adhanMode.id),
                preReminderMinutes = prefs[Keys.preMinutesKey(prayer)] ?: defaultCfg.preReminderMinutes,
                voiceOverEnabled = prefs[Keys.voiceOverKey(prayer)] ?: defaultCfg.voiceOverEnabled
            )
        }

        UserPrayerSettings(
            city = city,
            useAutoGps = prefs[Keys.USE_AUTO_GPS] ?: defaultSettings.useAutoGps,
            calculationMethod = CalculationMethod.fromId(prefs[Keys.CALC_METHOD]),
            asrMadhab = AsrMadhab.fromId(prefs[Keys.ASR_MADHAB]),
            hijriOffsetDays = (prefs[Keys.HIJRI_OFFSET] ?: 0).coerceIn(-2, 2),
            muezzinProfile = MuezzinProfile.fromId(prefs[Keys.MUEZZIN_PROFILE]),
            volumeFadeIn = prefs[Keys.VOLUME_FADE_IN] ?: true,
            respectDnd = prefs[Keys.RESPECT_DND] ?: true,
            useAlarmStreamForVoiceOver = prefs[Keys.USE_ALARM_STREAM] ?: false,
            ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 0.95f,
            themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
            prayerAlerts = alertMap
        )
    }

    suspend fun getSnapshot(): UserPrayerSettings = settingsFlow.first()

    suspend fun updateCity(city: CityLocation, fromGps: Boolean) {
        context.prayerSettingsDataStore.edit { prefs ->
            prefs[Keys.CITY_ID] = city.id
            prefs[Keys.CITY_NAME_AR] = city.nameAr
            prefs[Keys.COUNTRY_NAME_AR] = city.countryAr
            prefs[Keys.LATITUDE] = city.latitude
            prefs[Keys.LONGITUDE] = city.longitude
            prefs[Keys.TIMEZONE_ID] = city.timeZoneId
            prefs[Keys.USE_AUTO_GPS] = fromGps
        }
    }

    suspend fun updateCalculationMethod(method: CalculationMethod) {
        context.prayerSettingsDataStore.edit { it[Keys.CALC_METHOD] = method.id }
    }

    suspend fun updateAsrMadhab(madhab: AsrMadhab) {
        context.prayerSettingsDataStore.edit { it[Keys.ASR_MADHAB] = madhab.id }
    }

    suspend fun updateHijriOffset(offsetDays: Int) {
        context.prayerSettingsDataStore.edit { it[Keys.HIJRI_OFFSET] = offsetDays.coerceIn(-2, 2) }
    }

    suspend fun updateMuezzinProfile(profile: MuezzinProfile) {
        context.prayerSettingsDataStore.edit { it[Keys.MUEZZIN_PROFILE] = profile.id }
    }

    suspend fun updateVolumeFadeIn(enabled: Boolean) {
        context.prayerSettingsDataStore.edit { it[Keys.VOLUME_FADE_IN] = enabled }
    }

    suspend fun updateRespectDnd(enabled: Boolean) {
        context.prayerSettingsDataStore.edit { it[Keys.RESPECT_DND] = enabled }
    }

    suspend fun updateUseAlarmStream(enabled: Boolean) {
        context.prayerSettingsDataStore.edit { it[Keys.USE_ALARM_STREAM] = enabled }
    }

    suspend fun updateTtsSpeechRate(rate: Float) {
        context.prayerSettingsDataStore.edit { it[Keys.TTS_SPEECH_RATE] = rate.coerceIn(0.65f, 1.35f) }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.prayerSettingsDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun updatePerPrayerConfig(config: PerPrayerAlertConfig) {
        context.prayerSettingsDataStore.edit { prefs ->
            prefs[Keys.adhanModeKey(config.prayer)] = config.adhanMode.id
            prefs[Keys.preMinutesKey(config.prayer)] = config.preReminderMinutes
            prefs[Keys.voiceOverKey(config.prayer)] = config.voiceOverEnabled
        }
    }
}
