package com.example.data.datasets

enum class AzkarCategory(val id: String, val titleAr: String) {
    MORNING("morning", "أذكار الصباح"),
    EVENING("evening", "أذكار المساء"),
    POST_PRAYER("post_prayer", "بعد الصلاة"),
    SLEEP("sleep", "أذكار النوم")
}

data class ZikrItem(
    val id: String,
    val category: AzkarCategory,
    val titleAr: String,
    val textAr: String,
    val virtueAr: String,
    val targetCount: Int
)

data class TasbihPreset(
    val id: String,
    val phraseAr: String,
    val subtitleAr: String,
    val defaultTarget: Int
)

object OfflineAzkarDataset {

    val tasbihPresets: List<TasbihPreset> = listOf(
        TasbihPreset("subhanallah", "سُبْحَانَ اللَّهِ", "تنزيه الله وتعظيمه", 33),
        TasbihPreset("alhamdulillah", "الْحَمْدُ لِلَّهِ", "الشكر والثناء لله", 33),
        TasbihPreset("allahuakbar", "اللَّهُ أَكْبَرُ", "تكبير الله عز وجل", 33),
        TasbihPreset("tahlil", "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ", "كلمة التوحيد", 100),
        TasbihPreset("istighfar", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ", "الاستغفار والتوبة", 100),
        TasbihPreset("salawat", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", "الصلاة على النبي ﷺ", 100),
        TasbihPreset("hawqala", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "كنز من كنوز الجنة", 33)
    )

    val azkarList: List<ZikrItem> = listOf(
        // Morning Azkar
        ZikrItem(
            id = "m_kursi",
            category = AzkarCategory.MORNING,
            titleAr = "آية الكرسي",
            textAr = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ.",
            virtueAr = "من قالها حين يصبح أُجير من الجن حتى يمسي.",
            targetCount = 1
        ),
        ZikrItem(
            id = "m_sayyid_istighfar",
            category = AzkarCategory.MORNING,
            titleAr = "سيد الاستغفار",
            textAr = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
            virtueAr = "من قالها موقنًا بها حين يصبح فمات من يومه دخل الجنة.",
            targetCount = 1
        ),
        ZikrItem(
            id = "m_asbahna",
            category = AzkarCategory.MORNING,
            titleAr = "ذكر الإصباح",
            textAr = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَٰذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَٰذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ.",
            virtueAr = "رواه مسلم في أذكار الصباح.",
            targetCount = 1
        ),
        ZikrItem(
            id = "m_bismillah",
            category = AzkarCategory.MORNING,
            titleAr = "التحصين بسم الله",
            textAr = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
            virtueAr = "لم يضره شيء بإذن الله.",
            targetCount = 3
        ),
        ZikrItem(
            id = "m_raditu",
            category = AzkarCategory.MORNING,
            titleAr = "الرضا بالله",
            textAr = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا وَرَسُولًا.",
            virtueAr = "كان حقًّا على الله أن يرضيه يوم القيامة.",
            targetCount = 3
        ),
        ZikrItem(
            id = "m_subhan",
            category = AzkarCategory.MORNING,
            titleAr = "التسبيح والتحميد",
            textAr = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.",
            virtueAr = "أذكار عظيمة الأجر رواها مسلم.",
            targetCount = 3
        ),

        // Evening Azkar
        ZikrItem(
            id = "e_amsayna",
            category = AzkarCategory.EVENING,
            titleAr = "ذكر الإمساء",
            textAr = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَٰذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَٰذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا.",
            virtueAr = "من أذكار المساء الثابتة في صحيح مسلم.",
            targetCount = 1
        ),
        ZikrItem(
            id = "e_kalimat",
            category = AzkarCategory.EVENING,
            titleAr = "الاستعاذة بكلمات الله التامات",
            textAr = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
            virtueAr = "حفظ من الشرور والهوام في المساء.",
            targetCount = 3
        ),
        ZikrItem(
            id = "e_bismillah",
            category = AzkarCategory.EVENING,
            titleAr = "التحصين المسائي",
            textAr = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
            virtueAr = "من قالها ثلاثًا حين يمسي لم يضره شيء.",
            targetCount = 3
        ),
        ZikrItem(
            id = "e_afiyah",
            category = AzkarCategory.EVENING,
            titleAr = "سؤال العفو والعافية",
            textAr = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي وَآمِنْ رَوْعَاتِي.",
            virtueAr = "لم يكن النبي ﷺ يدع هؤلاء الدعوات حين يمسي وحين يصبح.",
            targetCount = 1
        ),
        ZikrItem(
            id = "e_hayy",
            category = AzkarCategory.EVENING,
            titleAr = "دعاء يا حي يا قيوم",
            textAr = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.",
            virtueAr = "دعاء جامع لخيري الدنيا والآخرة.",
            targetCount = 1
        ),

        // Post-Prayer Azkar
        ZikrItem(
            id = "p_istighfar",
            category = AzkarCategory.POST_PRAYER,
            titleAr = "الاستغفار بعد التسليم",
            textAr = "أَسْتَغْفِرُ اللَّهَ، أَسْتَغْفِرُ اللَّهَ، أَسْتَغْفِرُ اللَّهَ. اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.",
            virtueAr = "كان النبي ﷺ إذا انصرف من صلاته استغفر ثلاثًا وقالها.",
            targetCount = 1
        ),
        ZikrItem(
            id = "p_tahlil",
            category = AzkarCategory.POST_PRAYER,
            titleAr = "التهليل بعد الصلاة",
            textAr = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ، وَلَا مُعْطِيَ لِمَا مَنَعْتَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ.",
            virtueAr = "متفق عليه.",
            targetCount = 1
        ),
        ZikrItem(
            id = "p_subhan",
            category = AzkarCategory.POST_PRAYER,
            titleAr = "التسبيح دبر الصلاة",
            textAr = "سُبْحَانَ اللَّهِ",
            virtueAr = "ثلاثًا وثلاثين مرة دبر كل صلاة مكتوبة.",
            targetCount = 33
        ),
        ZikrItem(
            id = "p_hamd",
            category = AzkarCategory.POST_PRAYER,
            titleAr = "التحميد دبر الصلاة",
            textAr = "الْحَمْدُ لِلَّهِ",
            virtueAr = "ثلاثًا وثلاثين مرة دبر كل صلاة مكتوبة.",
            targetCount = 33
        ),
        ZikrItem(
            id = "p_takbir",
            category = AzkarCategory.POST_PRAYER,
            titleAr = "التكبير دبر الصلاة",
            textAr = "اللَّهُ أَكْبَرُ",
            virtueAr = "ثلاثًا وثلاثين مرة وتمام المائة: لا إله إلا الله وحده لا شريك له.",
            targetCount = 33
        ),
        ZikrItem(
            id = "p_muadh",
            category = AzkarCategory.POST_PRAYER,
            titleAr = "دعاء الإعانة على الذكر",
            textAr = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ.",
            virtueAr = "وصية النبي ﷺ لمعاذ بن جبل رضي الله عنه دبر كل صلاة.",
            targetCount = 1
        ),

        // Sleep Azkar
        ZikrItem(
            id = "s_bismika",
            category = AzkarCategory.SLEEP,
            titleAr = "دعاء النوم",
            textAr = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.",
            virtueAr = "رواه البخاري.",
            targetCount = 1
        ),
        ZikrItem(
            id = "s_aslamtu",
            category = AzkarCategory.SLEEP,
            titleAr = "تفويض الأمر لله",
            textAr = "اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ.",
            virtueAr = "من قالها عند منامه ومات من ليلته مات على الفطرة.",
            targetCount = 1
        ),
        ZikrItem(
            id = "s_qini",
            category = AzkarCategory.SLEEP,
            titleAr = "الوقاية من العذاب",
            textAr = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ.",
            virtueAr = "ثلاث مرات عند وضع اليد اليمنى تحت الخد.",
            targetCount = 3
        )
    )

    fun byCategory(category: AzkarCategory): List<ZikrItem> =
        azkarList.filter { it.category == category }
}
