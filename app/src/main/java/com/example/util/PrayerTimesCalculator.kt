package com.example.util

import com.example.data.model.CalculationMethod
import com.example.data.model.PrayerType
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.*

data class PrayerSchedule(
    val timesMinutes: Map<PrayerType, Int>,
    val nextPrayer: PrayerType,
    val minutesUntilNext: Int,
    val secondsUntilNext: Int
)

data class HijriDateInfo(
    val day: Int,
    val month: Int,
    val year: Int,
    val monthNameAr: String,
    val formattedAr: String,
    val fastingBadge: String?
)

object PrayerTimesCalculator {
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LON = 39.8262

    private val hijriMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    fun tzOffsetHours(timeZoneId: String, calendar: Calendar = Calendar.getInstance()): Double {
        val tz = TimeZone.getTimeZone(timeZoneId)
        return tz.getOffset(calendar.timeInMillis) / 3_600_000.0
    }

    fun calculate(
        lat: Double,
        lon: Double,
        tzOffsetHours: Double,
        method: CalculationMethod,
        calendar: Calendar = Calendar.getInstance()
    ): PrayerSchedule {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        // Include longitude correction on Julian Date for accurate solar noon & equation of time
        val jd = julianDate(year, month, day) - lon / (15.0 * 24.0)
        val d = jd - 2451545.0

        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0

        // Normalize equation of time strictly to [-12, +12] hours so it never wraps around ±24h
        var eqt = q / 15.0 - fixHour(ra)
        while (eqt > 12.0) eqt -= 24.0
        while (eqt < -12.0) eqt += 24.0

        val decl = asinDeg(sinDeg(e) * sinDeg(l))

        val noon = fixHour(12.0 + tzOffsetHours - lon / 15.0 - eqt)

        val sunriseAngle = 0.833
        val fajrOffset = sunAngleTime(lat, decl, method.fajrAngle)
        val sunriseOffset = sunAngleTime(lat, decl, sunriseAngle)
        val asrOffset = asrTime(lat, decl, shadowFactor = 1.0)
        val maghribOffset = sunAngleTime(lat, decl, sunriseAngle)

        val fajr = noon - fajrOffset
        val sunrise = noon - sunriseOffset
        val dhuhr = noon + 1.0 / 60.0
        val asr = noon + asrOffset
        val maghrib = noon + maghribOffset
        val isha = if (method.ishaMinutesAfterMaghrib != null) {
            maghrib + method.ishaMinutesAfterMaghrib / 60.0
        } else {
            noon + sunAngleTime(lat, decl, method.ishaAngle)
        }

        val times = linkedMapOf(
            PrayerType.FAJR to hoursToMinutes(fajr),
            PrayerType.SUNRISE to hoursToMinutes(sunrise),
            PrayerType.DHUHR to hoursToMinutes(dhuhr),
            PrayerType.ASR to hoursToMinutes(asr),
            PrayerType.MAGHRIB to hoursToMinutes(maghrib),
            PrayerType.ISHA to hoursToMinutes(isha)
        )

        val nowSeconds = calendar.get(Calendar.HOUR_OF_DAY) * 3600 +
            calendar.get(Calendar.MINUTE) * 60 +
            calendar.get(Calendar.SECOND)

        val order = listOf(
            PrayerType.FAJR, PrayerType.DHUHR, PrayerType.ASR, PrayerType.MAGHRIB, PrayerType.ISHA
        )
        var next = PrayerType.FAJR
        var diffSeconds = (times.getValue(PrayerType.FAJR) * 60 + 24 * 3600) - nowSeconds
        for (p in order) {
            val targetSec = times.getValue(p) * 60
            if (targetSec > nowSeconds) {
                next = p
                diffSeconds = targetSec - nowSeconds
                break
            }
        }

        return PrayerSchedule(
            timesMinutes = times,
            nextPrayer = next,
            minutesUntilNext = diffSeconds / 60,
            secondsUntilNext = diffSeconds
        )
    }

    fun formatMinutes12h(totalMinutes: Int): String {
        val m = ((totalMinutes % 1440) + 1440) % 1440
        val h24 = m / 60
        val min = m % 60
        val suffix = if (h24 >= 12) "م" else "ص"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, min, suffix)
    }

    fun formatCountdown(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        val hh = s / 3600
        val mm = (s % 3600) / 60
        val ss = s % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hh, mm, ss)
    }

    fun qiblaBearing(lat: Double, lon: Double): Double {
        val phiK = Math.toRadians(KAABA_LAT)
        val lambdaK = Math.toRadians(KAABA_LON)
        val phi = Math.toRadians(lat)
        val lambda = Math.toRadians(lon)
        val dLambda = lambdaK - lambda
        val y = sin(dLambda)
        val x = cos(phi) * tan(phiK) - sin(phi) * cos(dLambda)
        val bearing = Math.toDegrees(atan2(y, x))
        return (bearing + 360.0) % 360.0
    }

    fun distanceToKaabaKm(lat: Double, lon: Double): Int {
        val r = 6371.0
        val dLat = Math.toRadians(KAABA_LAT - lat)
        val dLon = Math.toRadians(KAABA_LON - lon)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat)) * cos(Math.toRadians(KAABA_LAT)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (r * c).roundToInt()
    }

    fun getHijriDate(cal: Calendar = Calendar.getInstance()): HijriDateInfo {
        val (day, month, year) = try {
            val tzId = cal.timeZone.id
            val icuTz = android.icu.util.TimeZone.getTimeZone(tzId)
            val islamicCal = android.icu.util.IslamicCalendar(icuTz).apply {
                calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                timeInMillis = cal.timeInMillis
            }
            Triple(
                islamicCal.get(android.icu.util.Calendar.DAY_OF_MONTH),
                islamicCal.get(android.icu.util.Calendar.MONTH) + 1,
                islamicCal.get(android.icu.util.Calendar.YEAR)
            )
        } catch (_: Throwable) {
            // Fallback tabular calculation (only if ICU is unavailable in a restricted host JVM)
            val jd = julianDate(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            ).toInt()
            val l = jd - 1948440 + 10632
            val n = (l - 1) / 10631
            val l2 = l - 10631 * n + 354
            val j = ((10985 - l2) / 5316) * ((50 * l2) / 17719) +
                (l2 / 5670) * ((43 * l2) / 15238)
            val l3 = l2 - ((30 - j) / 15) * ((17719 * j) / 50) -
                (j / 16) * ((15238 * j) / 43) + 29
            val m = (24 * l3) / 709
            val d = l3 - (709 * m) / 24
            val y = 30 * n + j - 30
            Triple(d, m, y)
        }
        val safeMonth = month.coerceIn(1, 12)
        val monthName = hijriMonths[safeMonth - 1]
        val dow = cal.get(Calendar.DAY_OF_WEEK)

        val fastingBadge = when {
            safeMonth == 9 -> "شهر رمضان المبارك"
            safeMonth == 12 && day == 9 -> "يوم عرفة"
            safeMonth == 1 && day == 10 -> "يوم عاشوراء"
            day in 13..15 -> "الأيام البيض"
            safeMonth == 10 && day in 2..7 -> "الست من شوال"
            dow == Calendar.MONDAY -> "صيام الإثنين (سنة)"
            dow == Calendar.THURSDAY -> "صيام الخميس (سنة)"
            else -> null
        }

        return HijriDateInfo(
            day = day,
            month = safeMonth,
            year = year,
            monthNameAr = monthName,
            formattedAr = "$day $monthName $year هـ",
            fastingBadge = fastingBadge
        )
    }

    private fun sunAngleTime(lat: Double, decl: Double, angle: Double): Double {
        val term = (-sinDeg(angle) - sinDeg(lat) * sinDeg(decl)) / (cosDeg(lat) * cosDeg(decl))
        return acosDeg(term.coerceIn(-1.0, 1.0)) / 15.0
    }

    private fun asrTime(lat: Double, decl: Double, shadowFactor: Double): Double {
        val angle = -atanDeg(1.0 / (shadowFactor + tanDeg(abs(lat - decl))))
        return sunAngleTime(lat, decl, angle)
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun hoursToMinutes(hours: Double): Int = (((fixHour(hours) * 60.0).roundToInt()) % 1440)
    private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
    private fun fixHour(a: Double): Double = a - 24.0 * floor(a / 24.0)
    private fun sinDeg(d: Double) = sin(Math.toRadians(d))
    private fun cosDeg(d: Double) = cos(Math.toRadians(d))
    private fun tanDeg(d: Double) = tan(Math.toRadians(d))
    private fun asinDeg(x: Double) = Math.toDegrees(asin(x))
    private fun acosDeg(x: Double) = Math.toDegrees(acos(x))
    private fun atanDeg(x: Double) = Math.toDegrees(atan(x))
    private fun atan2Deg(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
}
