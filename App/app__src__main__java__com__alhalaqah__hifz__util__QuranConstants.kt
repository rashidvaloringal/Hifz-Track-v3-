package com.alhalaqah.hifz.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MushafConfig(
    val id: String,
    val name: String,
    val shortName: String,
    val pages: Int
)

data class ReciterOption(
    val id: String,
    val label: String
)

object QuranConstants {
    val MADANI = MushafConfig("madani", "Madinah 1405H", "Madani 1405H", 604)
    val INDOPAK = MushafConfig("indopak", "Indo-Pak Qudratullah", "Qudratullah 15L", 610)
    val MUSHAFS = mapOf("madani" to MADANI, "indopak" to INDOPAK)

    val RECITERS = listOf(
        ReciterOption("Alafasy_128kbps", "Mishary Alafasy"),
        ReciterOption("Husary_128kbps", "Mahmoud Khalil Al-Husary"),
        ReciterOption("Minshawy_Murattal_128kbps", "Al-Minshawi (Murattal)"),
        ReciterOption("Abdul_Basit_Murattal_192kbps", "Abdul Basit"),
        ReciterOption("Ghamadi_40kbps", "Saad Al-Ghamdi")
    )

    val SURAH_NAMES = listOf(
        "", "الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام", "الأعراف", "الأنفال", "التوبة", "يونس",
        "هود", "يوسف", "الرعد", "إبراهيم", "الحجر", "النحل", "الإسراء", "الكهف", "مريم", "طه",
        "الأنبياء", "الحج", "المؤمنون", "النور", "الفرقان", "الشعراء", "النمل", "القصص", "العنكبوت", "الروم",
        "لقمان", "السجدة", "الأحزاب", "سبأ", "فاطر", "يس", "الصافات", "ص", "الزمر", "غافر",
        "فصلت", "الشورى", "الزخرف", "الدخان", "الجاثية", "الأحقاف", "محمد", "الفتح", "الحجرات", "ق",
        "الذاريات", "الطور", "النجم", "القمر", "الرحمن", "الواقعة", "الحديد", "المجادلة", "الحشر", "الممتحنة",
        "الصف", "الجمعة", "المنافقون", "التغابن", "الطلاق", "التحريم", "الملك", "القلم", "الحاقة", "المعارج",
        "نوح", "الجن", "المزمل", "المدثر", "القيامة", "الإنسان", "المرسلات", "النبأ", "النازعات", "عبس",
        "التكوير", "الانفطار", "المطففين", "الانشقاق", "البروج", "الطارق", "الأعلى", "الغاشية", "الفجر", "البلد",
        "الشمس", "الليل", "الضحى", "الشرح", "التين", "العلق", "القدر", "البينة", "الزلزلة", "العاديات",
        "القارعة", "التكاثر", "العصر", "الهمزة", "الفيل", "قريش", "الماعون", "الكوثر", "الكافرون", "النصر",
        "المسد", "الإخلاص", "الفلق", "الناس"
    )

    val SURAH_AYAH_COUNT = intArrayOf(
        0, 7, 286, 200, 176, 120, 165, 206, 75, 129, 109,
        123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
        112, 78, 118, 64, 77, 227, 93, 88, 69, 60,
        34, 30, 73, 54, 45, 83, 182, 88, 75, 85,
        54, 53, 89, 59, 37, 35, 38, 29, 18, 45,
        60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
        14, 11, 11, 18, 12, 12, 30, 52, 52, 44,
        28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
        29, 19, 36, 25, 22, 17, 19, 26, 30, 20,
        15, 21, 11, 8, 8, 19, 5, 8, 8, 11,
        11, 8, 3, 9, 5, 4, 7, 3, 6, 3,
        5, 4, 5, 6
    )

    val JUZ_NAMES = listOf(
        "الم", "سيقول السفهاء", "تلك الرسل", "لن تنالوا البر", "والمحصنات",
        "لا يحب الله", "وإذا سمعوا", "ولو أننا", "قال الملأ", "واعلموا",
        "يعتذرون", "وما من دابة", "وما أبرئ", "ربما", "سبحان الذي",
        "قال ألم", "اقترب للناس", "قد أفلح", "وقال الذين", "أمن خلق",
        "اتل ما أوحي", "ومن يقنت", "وما لي", "فمن أظلم", "إليه يرد",
        "حم", "قال فما خطبكم", "قد سمع الله", "تبارك الذي", "عمّ"
    )

    val JUZ_STARTS = listOf(
        1 to 1, 2 to 142, 2 to 253, 3 to 93, 4 to 24,
        4 to 148, 5 to 82, 6 to 111, 7 to 88, 8 to 41,
        9 to 93, 11 to 6, 12 to 53, 15 to 1, 17 to 1,
        18 to 75, 21 to 1, 23 to 1, 25 to 21, 27 to 56,
        29 to 46, 33 to 31, 36 to 28, 39 to 32, 41 to 47,
        46 to 1, 51 to 31, 58 to 1, 67 to 1, 78 to 1
    )

    private val DIACRITICS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u06E5\\u06E6]")
    private val ALEF_REGEX = Regex("[ٱإأآء]")
    private val JALALAH_PREFIX_REGEX = Regex("^(و|ف|ب|ت|ك|ل|لل)?(الله|لله|اللهم)$")
    private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun surahAyahCount(surah: Int): Int = SURAH_AYAH_COUNT.getOrElse(surah) { 0 }

    fun toArabicDigits(value: Int): String = toArabicDigits(value.toString())

    fun toArabicDigits(value: String): String = buildString(value.length) {
        for (ch in value) {
            if (ch in '0'..'9') append(ARABIC_DIGITS[ch - '0']) else append(ch)
        }
    }

    /** Exact port of legacy U.isJalalah(t). */
    fun isJalalah(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        var x = DIACRITICS_REGEX.replace(text, "").trim()
        x = ALEF_REGEX.replace(x, "ا")
        x = JALALAH_PREFIX_REGEX.replace(x, "$2")
        return x == "الله" || x == "لله" || x == "اللهم"
    }

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun nowIso(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).format(Date())

    fun formatDate(isoDate: String?, format: String): String {
        if (isoDate.isNullOrBlank()) return ""
        if (format == "YYYY-MM-DD") return isoDate
        val parts = isoDate.split("-")
        return if (parts.size == 3) "${parts[2]}-${parts[1]}-${parts[0]}" else isoDate
    }

    fun newId(prefix: String): String = "${prefix}_${System.currentTimeMillis()}_${(100000..999999).random()}"

    fun surahNumberByName(name: String?): Int {
        if (name.isNullOrBlank()) return -1
        return SURAH_NAMES.indexOf(name.trim())
    }
}
