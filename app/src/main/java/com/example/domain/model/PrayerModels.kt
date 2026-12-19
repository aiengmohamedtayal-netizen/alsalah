package com.example.domain.model

enum class PrayerType(
    val id: String,
    val arabicName: String,
    val isObligatory: Boolean,
    val alarmRequestCode: Int,
    val preReminderRequestCode: Int
) {
    FAJR("fajr", "الفجر", true, 1001, 2001),
    SUNRISE("sunrise", "الشروق", false, 1002, 2002),
    DHUHR("dhuhr", "الظهر", true, 1003, 2003),
    ASR("asr", "العصر", true, 1004, 2004),
    MAGHRIB("maghrib", "المغرب", true, 1005, 2005),
    ISHA("isha", "العشاء", true, 1006, 2006);

    fun spokenPrePrayerPhrase(minutesRemaining: Int): String {
        val minutePhrase = when (minutesRemaining) {
            1 -> "دقيقة واحدة"
            2 -> "دقيقتان"
            5 -> "خمس دقائق"
            10 -> "عشر دقائق"
            15 -> "خمس عشرة دقيقة"
            20 -> "عشرون دقيقة"
            30 -> "ثلاثون دقيقة"
            else -> "$minutesRemaining دقيقة"
        }
        return "باقي على صلاة $arabicName $minutePhrase"
    }

    fun spokenAdhanIntro(): String = "حان الآن موعد أذان $arabicName"

    companion object {
        val obligatoryPrayers: List<PrayerType> = entries.filter { it.isObligatory }
        fun fromId(id: String?): PrayerType = entries.firstOrNull { it.id == id } ?: DHUHR
    }
}

enum class CalculationMethod(
    val id: String,
    val arabicName: String,
    val shortArabicName: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null
) {
    EGYPTIAN(
        id = "egyptian",
        arabicName = "الهيئة المصرية العامة للمساحة",
        shortArabicName = "المصرية للمساحة",
        fajrAngle = 19.5,
        ishaAngle = 17.5
    ),
    UMM_AL_QURA(
        id = "umm_al_qura",
        arabicName = "جامعة أم القرى (مكة المكرمة)",
        shortArabicName = "أم القرى",
        fajrAngle = 18.5,
        ishaAngle = 0.0,
        ishaMinutesAfterMaghrib = 90
    ),
    MWL(
        id = "mwl",
        arabicName = "رابطة العالم الإسلامي",
        shortArabicName = "رابطة العالم الإسلامي",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    ISNA(
        id = "isna",
        arabicName = "الجمعية الإسلامية لأمريكا الشمالية (ISNA)",
        shortArabicName = "ISNA",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    ),
    KARACHI(
        id = "karachi",
        arabicName = "جامعة العلوم الإسلامية بكراتشي",
        shortArabicName = "كراتشي",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    );

    companion object {
        fun fromId(id: String?): CalculationMethod =
            entries.firstOrNull { it.id == id } ?: EGYPTIAN
    }
}

enum class AsrMadhab(
    val id: String,
    val arabicName: String,
    val shadowFactor: Int
) {
    SHAFII("shafii", "الجمهور (الشافعي والمالكي والحنبلي)", 1),
    HANAFI("hanafi", "المذهب الحنفي", 2);

    companion object {
        fun fromId(id: String?): AsrMadhab =
            entries.firstOrNull { it.id == id } ?: SHAFII
    }
}

enum class AdhanMode(val id: String, val arabicLabel: String) {
    FULL_ADHAN("full_adhan", "أذان كامل"),
    VIBRATE("vibrate", "اهتزاز فقط"),
    SILENT("silent", "صامت");

    companion object {
        fun fromId(id: String?): AdhanMode =
            entries.firstOrNull { it.id == id } ?: FULL_ADHAN
    }
}

enum class MuezzinProfile(
    val id: String,
    val arabicName: String,
    val descriptionAr: String,
    val baseFrequencyHz: Double,
    val maqamIntervals: List<Double>
) {
    MAKKAH(
        id = "makkah",
        arabicName = "أذان الحرم المكي — الشيخ علي أحمد ملا",
        descriptionAr = "تسجيل صوتي حقيقي عالي الجودة من مكة المكرمة (مع أذان الفجر المخصص)",
        baseFrequencyHz = 293.66,
        maqamIntervals = listOf(1.0, 1.067, 1.25, 1.333, 1.5, 1.333, 1.25, 1.067, 1.0)
    ),
    MADINAH(
        id = "madinah",
        arabicName = "أذان المسجد النبوي الشريف",
        descriptionAr = "تسجيل صوتي حقيقي من المسجد النبوي بالمدينة المنورة",
        baseFrequencyHz = 261.63,
        maqamIntervals = listOf(1.0, 1.09, 1.189, 1.333, 1.498, 1.333, 1.189, 1.0)
    ),
    AQSA(
        id = "aqsa",
        arabicName = "أذان المسجد الأقصى المبارك",
        descriptionAr = "تسجيل صوتي حقيقي من المسجد الأقصى بالقدس الشريف",
        baseFrequencyHz = 277.18,
        maqamIntervals = listOf(1.0, 1.122, 1.224, 1.335, 1.498, 1.335, 1.122, 1.0)
    ),
    GENTLE_TAKBIR(
        id = "gentle_takbir",
        arabicName = "تنبيه نغمي هادئ قصير",
        descriptionAr = "نغمة تنبيه قصيرة ولطيفة لدخول وقت الصلاة",
        baseFrequencyHz = 329.63,
        maqamIntervals = listOf(1.0, 1.25, 1.5, 1.25, 1.0)
    );

    companion object {
        fun fromId(id: String?): MuezzinProfile =
            entries.firstOrNull { it.id == id } ?: MAKKAH
    }
}

enum class ThemeMode(val id: String, val arabicLabel: String) {
    DARK("dark", "الوضع الداكن"),
    LIGHT("light", "الوضع الفاتح"),
    SYSTEM("system", "تلقائي حسب النظام");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id == id } ?: DARK
    }
}

data class PerPrayerAlertConfig(
    val prayer: PrayerType,
    val adhanMode: AdhanMode = if (prayer.isObligatory) AdhanMode.FULL_ADHAN else AdhanMode.SILENT,
    val preReminderMinutes: Int = if (prayer.isObligatory) 10 else 0,
    val voiceOverEnabled: Boolean = prayer.isObligatory
)

data class CityLocation(
    val id: String,
    val nameAr: String,
    val countryAr: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String = "Africa/Cairo"
)

data class HijriDate(
    val day: Int,
    val month: Int,
    val year: Int,
    val monthNameAr: String,
    val formattedAr: String
)

data class PrayerTimeEntry(
    val type: PrayerType,
    val timeMillis: Long,
    val formattedTimeAr: String,
    val isNext: Boolean = false,
    val isPassed: Boolean = false
)

data class DailyPrayerSchedule(
    val entries: List<PrayerTimeEntry>,
    val nextPrayer: PrayerTimeEntry?,
    val isNextPrayerTomorrow: Boolean,
    val remainingMillis: Long,
    val hijriDate: HijriDate,
    val gregorianDateAr: String
)

data class UserPrayerSettings(
    val city: CityLocation = CityLocation(
        id = "cairo",
        nameAr = "القاهرة",
        countryAr = "مصر",
        latitude = 30.0444,
        longitude = 31.2357,
        timeZoneId = "Africa/Cairo"
    ),
    val useAutoGps: Boolean = false,
    val calculationMethod: CalculationMethod = CalculationMethod.EGYPTIAN,
    val asrMadhab: AsrMadhab = AsrMadhab.SHAFII,
    val hijriOffsetDays: Int = 0,
    val muezzinProfile: MuezzinProfile = MuezzinProfile.MAKKAH,
    val volumeFadeIn: Boolean = true,
    val respectDnd: Boolean = true,
    val useAlarmStreamForVoiceOver: Boolean = false,
    val ttsSpeechRate: Float = 0.95f,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val prayerAlerts: Map<PrayerType, PerPrayerAlertConfig> = PrayerType.entries.associateWith {
        PerPrayerAlertConfig(it)
    }
)
