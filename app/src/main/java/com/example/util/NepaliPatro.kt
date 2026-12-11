package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class BsDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..32
) : Comparable<BsDate> {
    override fun compareTo(other: BsDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun format(ne: Boolean = false): String {
        val mName = NepaliPatro.monthName(month, ne)
        return if (ne) {
            "${NepaliPatro.toDevanagariDigits(day.toString())} $mName ${NepaliPatro.toDevanagariDigits(year.toString())}"
        } else {
            "$day $mName $year BS"
        }
    }
}

data class PatroEventInfo(
    val titleEn: String,
    val titleNe: String,
    val isPublicHoliday: Boolean = false,
    val category: PatroEventCategory = PatroEventCategory.FESTIVAL
)

enum class PatroEventCategory {
    FESTIVAL,
    DAIRY_CULTURAL,
    NATIONAL,
    CUSTOM
}

data class PatroDayCell(
    val bsDate: BsDate,
    val adDateStr: String,
    val adDayOfMonth: Int,
    val adMonthShort: String,
    val dayOfWeek: Int, // Calendar.SUNDAY..Calendar.SATURDAY
    val isToday: Boolean,
    val events: List<PatroEventInfo>,
    val tithiLabelNe: String,
    val tithiLabelEn: String
)

object NepaliPatro {
    // Verified BS month day counts (Baisakh..Chaitra) from BS 2075 to BS 2090
    // Anchor: BS 2075-01-01 = 2018-04-14 (AD)
    private val BS_MONTH_DAYS: Map<Int, IntArray> = mapOf(
        2075 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2076 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2077 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2078 to intArrayOf(31, 31, 31, 32, 31, 31, 30, 29, 30, 29, 30, 30),
        2079 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2080 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2081 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2082 to intArrayOf(31, 32, 31, 31, 31, 31, 29, 30, 29, 30, 29, 31),
        2083 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2084 to intArrayOf(31, 31, 32, 31, 31, 30, 30, 30, 29, 30, 30, 30),
        2085 to intArrayOf(31, 32, 31, 32, 30, 31, 30, 29, 30, 29, 30, 30),
        2086 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2087 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2088 to intArrayOf(31, 31, 31, 32, 31, 31, 29, 30, 29, 30, 30, 30),
        2089 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2090 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 29, 30, 29, 30, 30),
    )

    const val MIN_BS_YEAR = 2075
    const val MAX_BS_YEAR = 2090

    private val MONTH_NAMES_EN = listOf(
        "Baisakh", "Jestha", "Ashadh", "Shrawan", "Bhadra", "Ashwin",
        "Kartik", "Mangsir", "Poush", "Magh", "Falgun", "Chaitra"
    )
    private val MONTH_NAMES_NE = listOf(
        "बैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज",
        "कात्तिक", "मंसिर", "पुष", "माघ", "फागुन", "चैत"
    )
    private val AD_MONTH_SHORT = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val WEEKDAYS_SHORT_EN = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    private val WEEKDAYS_SHORT_NE = listOf("आइत", "सोम", "मंगल", "बुध", "बिही", "शुक्र", "शनि")
    private val WEEKDAYS_FULL_NE = listOf("आइतबार", "सोमबार", "मंगलबार", "बुधबार", "बिहीबार", "शुक्रबार", "शनिबार")
    private val WEEKDAYS_FULL_EN = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")

    private val TITHI_NAMES_NE = listOf(
        "प्रतिपदा", "द्वितीया", "तृतीया", "चतुर्थी", "पञ्चमी",
        "षष्ठी", "सप्तमी", "अष्टमी", "नवमी", "दशमी",
        "एकादशी", "द्वादशी", "त्रयोदशी", "चतुर्दशी", "पूर्णिमा",
        "प्रतिपदा", "द्वितीया", "तृतीया", "चतुर्थी", "पञ्चमी",
        "षष्ठी", "सप्तमी", "अष्टमी", "नवमी", "दशमी",
        "एकादशी", "द्वादशी", "त्रयोदशी", "चतुर्दशी", "औंसी"
    )
    private val TITHI_NAMES_EN = listOf(
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Purnima",
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Aaunsi"
    )

    private val DEVANAGARI_DIGITS = charArrayOf('०', '१', '२', '३', '४', '५', '६', '७', '८', '९')

    fun toDevanagariDigits(input: String): String = buildString {
        for (ch in input) {
            if (ch in '0'..'9') append(DEVANAGARI_DIGITS[ch - '0']) else append(ch)
        }
    }

    fun monthName(month: Int, ne: Boolean): String {
        val idx = (month - 1).coerceIn(0, 11)
        return if (ne) MONTH_NAMES_NE[idx] else MONTH_NAMES_EN[idx]
    }

    fun weekdayLabelsShort(ne: Boolean): List<String> =
        if (ne) WEEKDAYS_SHORT_NE else WEEKDAYS_SHORT_EN

    fun weekdayFull(dayOfWeek: Int, ne: Boolean): String {
        val idx = (dayOfWeek - 1).coerceIn(0, 6)
        return if (ne) WEEKDAYS_FULL_NE[idx] else WEEKDAYS_FULL_EN[idx]
    }

    fun daysInBsMonth(year: Int, month: Int): Int {
        val arr = BS_MONTH_DAYS[year] ?: return 30
        return arr[(month - 1).coerceIn(0, 11)]
    }

    private fun utcCalendar(year: Int, monthZeroBased: Int, day: Int): Calendar {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            clear()
            set(year, monthZeroBased, day, 12, 0, 0)
        }
    }

    private fun anchorUtcMillis(): Long = utcCalendar(2018, Calendar.APRIL, 14).timeInMillis

    fun bsToAdCalendar(bs: BsDate): Calendar {
        var totalDays = 0L
        for (y in MIN_BS_YEAR until bs.year.coerceIn(MIN_BS_YEAR, MAX_BS_YEAR)) {
            totalDays += (BS_MONTH_DAYS[y] ?: IntArray(12) { 30 }).sum()
        }
        val yearDays = BS_MONTH_DAYS[bs.year.coerceIn(MIN_BS_YEAR, MAX_BS_YEAR)] ?: IntArray(12) { 30 }
        for (m in 0 until (bs.month - 1).coerceIn(0, 11)) {
            totalDays += yearDays[m]
        }
        totalDays += (bs.day - 1).coerceIn(0, 31)
        return Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            timeInMillis = anchorUtcMillis() + totalDays * 86_400_000L
        }
    }

    fun bsToAdDateString(bs: BsDate): String {
        val cal = bsToAdCalendar(bs)
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun adToBs(year: Int, monthOneBased: Int, day: Int): BsDate {
        val targetMillis = utcCalendar(year, monthOneBased - 1, day).timeInMillis
        var diffDays = ((targetMillis - anchorUtcMillis()) / 86_400_000L).toInt()
        if (diffDays < 0) return BsDate(MIN_BS_YEAR, 1, 1)

        var bsYear = MIN_BS_YEAR
        while (bsYear <= MAX_BS_YEAR) {
            val months = BS_MONTH_DAYS[bsYear] ?: break
            val yearTotal = months.sum()
            if (diffDays < yearTotal) {
                for (mIdx in 0..11) {
                    val mDays = months[mIdx]
                    if (diffDays < mDays) {
                        return BsDate(bsYear, mIdx + 1, diffDays + 1)
                    }
                    diffDays -= mDays
                }
            }
            diffDays -= yearTotal
            bsYear++
        }
        return BsDate(MAX_BS_YEAR, 12, 30)
    }

    fun adDateStringToBs(yyyyMmDd: String): BsDate {
        val parts = yyyyMmDd.split("-")
        if (parts.size != 3) return todayBs()
        val y = parts[0].toIntOrNull() ?: return todayBs()
        val m = parts[1].toIntOrNull() ?: return todayBs()
        val d = parts[2].toIntOrNull() ?: return todayBs()
        return adToBs(y, m, d)
    }

    fun nepalCalendarNow(): Calendar {
        return Calendar.getInstance(TimeZone.getTimeZone("Asia/Kathmandu"), Locale.US)
    }

    fun todayBs(): BsDate {
        val cal = nepalCalendarNow()
        return adToBs(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formattedLiveTime(): String {
        val fmt = SimpleDateFormat("hh:mm:ss a", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Kathmandu")
        }
        return fmt.format(Date())
    }

    // Approximate lunar tithi (1..30) from synodic cycle epoch (new moon ~ 2024-04-08 UTC)
    private fun estimateTithiIndex(adCal: Calendar): Int {
        val newMoonEpoch = utcCalendar(2024, Calendar.APRIL, 8).timeInMillis
        val synodicDays = 29.53058867
        val elapsedDays = (adCal.timeInMillis - newMoonEpoch) / 86_400_000.0
        val phase = ((elapsedDays % synodicDays) + synodicDays) % synodicDays
        val idx = ((phase / synodicDays) * 30.0).toInt().coerceIn(0, 29)
        return idx
    }

    fun tithiForAd(adCal: Calendar, ne: Boolean): String {
        val idx = estimateTithiIndex(adCal)
        val paksha = if (idx < 15) {
            if (ne) "शुक्ल " else "Shukla "
        } else {
            if (ne) "कृष्ण " else "Krishna "
        }
        val name = if (ne) TITHI_NAMES_NE[idx] else TITHI_NAMES_EN[idx]
        return paksha + name
    }

    fun buildMonthGrid(bsYear: Int, bsMonth: Int): List<PatroDayCell> {
        val totalDays = daysInBsMonth(bsYear, bsMonth)
        val today = todayBs()
        return (1..totalDays).map { day ->
            val bs = BsDate(bsYear, bsMonth, day)
            val adCal = bsToAdCalendar(bs)
            val adY = adCal.get(Calendar.YEAR)
            val adM = adCal.get(Calendar.MONTH) + 1
            val adD = adCal.get(Calendar.DAY_OF_MONTH)
            val adStr = String.format(Locale.US, "%04d-%02d-%02d", adY, adM, adD)
            val idx = estimateTithiIndex(adCal)
            PatroDayCell(
                bsDate = bs,
                adDateStr = adStr,
                adDayOfMonth = adD,
                adMonthShort = AD_MONTH_SHORT[(adM - 1).coerceIn(0, 11)],
                dayOfWeek = adCal.get(Calendar.DAY_OF_WEEK),
                isToday = bs == today,
                events = eventsForBsDate(bs, adCal.get(Calendar.DAY_OF_WEEK)),
                tithiLabelNe = (if (idx < 15) "शुक्ल " else "कृष्ण ") + TITHI_NAMES_NE[idx],
                tithiLabelEn = (if (idx < 15) "Shukla " else "Krishna ") + TITHI_NAMES_EN[idx]
            )
        }
    }

    fun eventsForBsDate(bs: BsDate, dayOfWeek: Int = bsToAdCalendar(bs).get(Calendar.DAY_OF_WEEK)): List<PatroEventInfo> {
        val list = mutableListOf<PatroEventInfo>()
        // Fixed annual BS solar festivals & Nepal public/dairy events
        FIXED_BS_EVENTS[bs.month to bs.day]?.let { list.addAll(it) }
        // Year-specific lunar festivals (2081..2085)
        YEARLY_LUNAR_EVENTS[Triple(bs.year, bs.month, bs.day)]?.let { list.addAll(it) }
        if (dayOfWeek == Calendar.SATURDAY) {
            list.add(
                PatroEventInfo(
                    titleEn = "Saturday Weekly Holiday",
                    titleNe = "शनिबार साप्ताहिक बिदा",
                    isPublicHoliday = true,
                    category = PatroEventCategory.NATIONAL
                )
            )
        }
        return list
    }

    fun monthHighlights(bsYear: Int, bsMonth: Int): List<Pair<BsDate, PatroEventInfo>> {
        val days = daysInBsMonth(bsYear, bsMonth)
        val out = mutableListOf<Pair<BsDate, PatroEventInfo>>()
        for (d in 1..days) {
            val bs = BsDate(bsYear, bsMonth, d)
            val events = eventsForBsDate(bs)
                .filterNot { it.titleEn == "Saturday Weekly Holiday" }
            for (ev in events) {
                out.add(bs to ev)
            }
        }
        return out
    }

    private val FIXED_BS_EVENTS: Map<Pair<Int, Int>, List<PatroEventInfo>> = mapOf(
        (1 to 1) to listOf(PatroEventInfo("Nepali New Year (Nawa Barsha)", "नयाँ वर्ष", true, PatroEventCategory.NATIONAL)),
        (1 to 11) to listOf(PatroEventInfo("Loktantra Diwas", "लोकतन्त्र दिवस", false, PatroEventCategory.NATIONAL)),
        (1 to 18) to listOf(PatroEventInfo("International Labour Day", "अन्तर्राष्ट्रिय श्रमिक दिवस", true, PatroEventCategory.NATIONAL)),
        (2 to 15) to listOf(PatroEventInfo("Republic Day (Ganatantra Diwas)", "गणतन्त्र दिवस", false, PatroEventCategory.NATIONAL)),
        (3 to 15) to listOf(PatroEventInfo("National Paddy Day & Dahi-Chiura (Asar 15)", "राष्ट्रिय धान दिवस तथा दही चिउरा खाने दिन", false, PatroEventCategory.DAIRY_CULTURAL)),
        (4 to 1) to listOf(PatroEventInfo("Saune Sankranti", "साउने संक्रान्ति", false, PatroEventCategory.FESTIVAL)),
        (4 to 15) to listOf(PatroEventInfo("Kheer Khane Din (Shrawan 15)", "खीर खाने दिन", false, PatroEventCategory.DAIRY_CULTURAL)),
        (6 to 3) to listOf(PatroEventInfo("Constitution Day (Sambidhan Diwas)", "संविधान दिवस", true, PatroEventCategory.NATIONAL)),
        (10 to 1) to listOf(PatroEventInfo("Maghe Sankranti (Ghiu Chaku)", "माघे संक्रान्ति (घ्यू चाकु खाने दिन)", true, PatroEventCategory.DAIRY_CULTURAL)),
        (10 to 16) to listOf(PatroEventInfo("Martyrs' Day (Shahid Diwas)", "शहीद दिवस", false, PatroEventCategory.NATIONAL)),
        (11 to 7) to listOf(PatroEventInfo("Democracy Day (Prajatantra Diwas)", "राष्ट्रिय प्रजातन्त्र दिवस", true, PatroEventCategory.NATIONAL)),
        (11 to 24) to listOf(PatroEventInfo("International Women's Day", "अन्तर्राष्ट्रिय महिला दिवस", true, PatroEventCategory.NATIONAL)),
    )

    private val YEARLY_LUNAR_EVENTS: Map<Triple<Int, Int, Int>, List<PatroEventInfo>> = mapOf(
        // BS 2082
        Triple(2082, 1, 29) to listOf(PatroEventInfo("Buddha Jayanti", "बुद्ध जयन्ती", true, PatroEventCategory.FESTIVAL)),
        Triple(2082, 4, 24) to listOf(PatroEventInfo("Janai Purnima / Raksha Bandhan", "जनै पूर्णिमा / रक्षा बन्धन", true, PatroEventCategory.FESTIVAL)),
        Triple(2082, 4, 25) to listOf(PatroEventInfo("Gai Jatra", "गाईजात्रा", false, PatroEventCategory.DAIRY_CULTURAL)),
        Triple(2082, 5, 10) to listOf(PatroEventInfo("Haritalika Teej", "हरितालिका तीज", true, PatroEventCategory.FESTIVAL)),
        Triple(2082, 6, 6) to listOf(PatroEventInfo("Ghatasthapana (Dashain Begins)", "घटस्थापना", true, PatroEventCategory.FESTIVAL)),
        Triple(2082, 6, 13) to listOf(PatroEventInfo("Fulpati", "फूलपाती", true, PatroEventCategory.FESTIVAL)),
        Triple(2082, 6, 14) to listOf(PatroEventInfo("Maha Ashtami", "महाअष्टमी", true, PatroEventCategory.FESTIVAL)),
        Triple(2082, 6, 15) to listOf(PatroEventInfo("Maha Navami", "महानवमी", true, PatroEventCategory.FESTIVAL)),
        Triple(2082, 6, 16) to listOf(PatroEventInfo("Vijaya Dashami", "विजया दशमी", true, PatroEventCategory.FESTIVAL)),
        Triple(2082, 7, 3) to listOf(PatroEventInfo("Gai Tihar / Laxmi Puja", "गाई तिहार / लक्ष्मी पूजा", true, PatroEventCategory.DAIRY_CULTURAL)),
        Triple(2082, 7, 4) to listOf(PatroEventInfo("Govardhan Puja / Mha Puja", "गोवर्धन पूजा / म्ह पूजा", true, PatroEventCategory.DAIRY_CULTURAL)),
        Triple(2082, 7, 6) to listOf(PatroEventInfo("Bhai Tika", "भाइटीका", true, PatroEventCategory.FESTIVAL)),
        Triple(2082, 7, 10) to listOf(PatroEventInfo("Chhath Parva", "छठ पर्व", true, PatroEventCategory.FESTIVAL)),
        Triple(2082, 11, 3) to listOf(PatroEventInfo("Maha Shivaratri", "महाशिवरात्रि", true, PatroEventCategory.FESTIVAL)),
        Triple(2082, 11, 18) to listOf(PatroEventInfo("Fagu Purnima (Holi)", "फागु पूर्णिमा (होली)", true, PatroEventCategory.FESTIVAL)),

        // BS 2083 (Current year 2026-2027)
        Triple(2083, 1, 18) to listOf(PatroEventInfo("Buddha Jayanti", "बुद्ध जयन्ती", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 5, 11) to listOf(PatroEventInfo("Janai Purnima / Raksha Bandhan", "जनै पूर्णिमा", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 5, 12) to listOf(PatroEventInfo("Gai Jatra", "गाईजात्रा", false, PatroEventCategory.DAIRY_CULTURAL)),
        Triple(2083, 5, 19) to listOf(PatroEventInfo("Krishna Janmashtami", "श्रीकृष्ण जन्माष्टमी", true, PatroEventCategory.DAIRY_CULTURAL)),
        Triple(2083, 5, 29) to listOf(PatroEventInfo("Haritalika Teej", "हरितालिका तीज", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 6, 25) to listOf(PatroEventInfo("Ghatasthapana (Dashain Begins)", "घटस्थापना", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 7, 1) to listOf(PatroEventInfo("Fulpati", "फूलपाती", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 7, 2) to listOf(PatroEventInfo("Maha Ashtami", "महाअष्टमी", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 7, 3) to listOf(PatroEventInfo("Maha Navami", "महानवमी", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 7, 4) to listOf(PatroEventInfo("Vijaya Dashami", "विजया दशमी", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 7, 22) to listOf(PatroEventInfo("Gai Tihar / Laxmi Puja", "गाई तिहार / लक्ष्मी पूजा", true, PatroEventCategory.DAIRY_CULTURAL)),
        Triple(2083, 7, 23) to listOf(PatroEventInfo("Govardhan Puja / Nepal Sambat", "गोवर्धन पूजा / नेपाल संवत्", true, PatroEventCategory.DAIRY_CULTURAL)),
        Triple(2083, 7, 25) to listOf(PatroEventInfo("Bhai Tika", "भाइटीका", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 7, 29) to listOf(PatroEventInfo("Chhath Parva", "छठ पर्व", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 8, 25) to listOf(PatroEventInfo("Udhauli Parva / Yomari Punhi", "उधौली पर्व / योमरी पुन्हि", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 9, 10) to listOf(PatroEventInfo("Christmas Day", "क्रिसमस डे", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 9, 15) to listOf(PatroEventInfo("Tamu Lhosar", "तमु ल्होसार", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 10, 12) to listOf(PatroEventInfo("Sonam Lhosar", "सोनाम ल्होसार", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 10, 28) to listOf(PatroEventInfo("Saraswati Puja (Basanta Panchami)", "सरस्वती पूजा", false, PatroEventCategory.FESTIVAL)),
        Triple(2083, 11, 22) to listOf(PatroEventInfo("Maha Shivaratri", "महाशिवरात्रि", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 12, 8) to listOf(PatroEventInfo("Fagu Purnima (Holi)", "फागु पूर्णिमा (होली)", true, PatroEventCategory.FESTIVAL)),
        Triple(2083, 12, 23) to listOf(PatroEventInfo("Ghode Jatra", "घोडे जात्रा", false, PatroEventCategory.FESTIVAL)),

        // BS 2084
        Triple(2084, 2, 6) to listOf(PatroEventInfo("Buddha Jayanti", "बुद्ध जयन्ती", true, PatroEventCategory.FESTIVAL)),
        Triple(2084, 5, 1) to listOf(PatroEventInfo("Janai Purnima", "जनै पूर्णिमा", true, PatroEventCategory.FESTIVAL)),
        Triple(2084, 5, 19) to listOf(PatroEventInfo("Haritalika Teej", "हरितालिका तीज", true, PatroEventCategory.FESTIVAL)),
        Triple(2084, 6, 15) to listOf(PatroEventInfo("Ghatasthapana", "घटस्थापना", true, PatroEventCategory.FESTIVAL)),
        Triple(2084, 6, 24) to listOf(PatroEventInfo("Vijaya Dashami", "विजया दशमी", true, PatroEventCategory.FESTIVAL)),
        Triple(2084, 7, 14) to listOf(PatroEventInfo("Bhai Tika", "भाइटीका", true, PatroEventCategory.FESTIVAL)),
        Triple(2084, 11, 12) to listOf(PatroEventInfo("Maha Shivaratri", "महाशिवरात्रि", true, PatroEventCategory.FESTIVAL)),
        Triple(2084, 11, 27) to listOf(PatroEventInfo("Fagu Purnima (Holi)", "फागु पूर्णिमा (होली)", true, PatroEventCategory.FESTIVAL)),
    )
}
