package com.example.data.datasets

import com.example.domain.model.CityLocation
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object OfflineCityDataset {

    val cities: List<CityLocation> = listOf(
        CityLocation("cairo", "القاهرة", "مصر", 30.0444, 31.2357, "Africa/Cairo"),
        CityLocation("alexandria", "الإسكندرية", "مصر", 31.2001, 29.9187, "Africa/Cairo"),
        CityLocation("giza", "الجيزة", "مصر", 30.0131, 31.2089, "Africa/Cairo"),
        CityLocation("mansoura", "المنصورة", "مصر", 31.0409, 31.3785, "Africa/Cairo"),
        CityLocation("aswan", "أسوان", "مصر", 24.0889, 32.8998, "Africa/Cairo"),
        CityLocation("makkah", "مكة المكرمة", "السعودية", 21.4225, 39.8262, "Asia/Riyadh"),
        CityLocation("madinah", "المدينة المنورة", "السعودية", 24.4672, 39.6111, "Asia/Riyadh"),
        CityLocation("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
        CityLocation("jeddah", "جدة", "السعودية", 21.4858, 39.1925, "Asia/Riyadh"),
        CityLocation("dammam", "الدمام", "السعودية", 26.4207, 50.0888, "Asia/Riyadh"),
        CityLocation("dubai", "دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
        CityLocation("abudhabi", "أبوظبي", "الإمارات", 24.4539, 54.3773, "Asia/Dubai"),
        CityLocation("doha", "الدوحة", "قطر", 25.2854, 51.5310, "Asia/Qatar"),
        CityLocation("kuwait", "مدينة الكويت", "الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        CityLocation("manama", "المنامة", "البحرين", 26.2285, 50.5860, "Asia/Bahrain"),
        CityLocation("muscat", "مسقط", "عُمان", 23.5880, 58.3829, "Asia/Muscat"),
        CityLocation("amman", "عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        CityLocation("jerusalem", "القدس", "فلسطين", 31.7683, 35.2137, "Asia/Jerusalem"),
        CityLocation("beirut", "بيروت", "لبنان", 33.8938, 35.5018, "Asia/Beirut"),
        CityLocation("damascus", "دمشق", "سوريا", 33.5138, 36.2765, "Asia/Damascus"),
        CityLocation("baghdad", "بغداد", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        CityLocation("sanaa", "صنعاء", "اليمن", 15.3694, 44.1910, "Asia/Aden"),
        CityLocation("khartoum", "الخرطوم", "السودان", 15.5007, 32.5599, "Africa/Khartoum"),
        CityLocation("tripoli", "طرابلس", "ليبيا", 32.8872, 13.1913, "Africa/Tripoli"),
        CityLocation("tunis", "تونس", "تونس", 36.8065, 10.1815, "Africa/Tunis"),
        CityLocation("algiers", "الجزائر", "الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        CityLocation("rabat", "الرباط", "المغرب", 34.0209, -6.8416, "Africa/Casablanca"),
        CityLocation("casablanca", "الدار البيضاء", "المغرب", 33.5731, -7.5898, "Africa/Casablanca"),
        CityLocation("istanbul", "إسطنبول", "تركيا", 41.0082, 28.9784, "Europe/Istanbul"),
        CityLocation("kualalumpur", "كوالالمبور", "ماليزيا", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        CityLocation("london", "لندن", "المملكة المتحدة", 51.5072, -0.1276, "Europe/London"),
        CityLocation("newyork", "نيويورك", "الولايات المتحدة", 40.7128, -74.0060, "America/New_York")
    )

    fun search(query: String): List<CityLocation> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return cities
        return cities.filter {
            it.nameAr.contains(trimmed, ignoreCase = true) ||
                it.countryAr.contains(trimmed, ignoreCase = true) ||
                it.id.contains(trimmed, ignoreCase = true)
        }
    }

    fun nearestCityOrCustom(lat: Double, lon: Double): CityLocation {
        var best: CityLocation? = null
        var bestDist = Double.MAX_VALUE
        for (city in cities) {
            val d = haversineKm(lat, lon, city.latitude, city.longitude)
            if (d < bestDist) {
                bestDist = d
                best = city
            }
        }
        return if (best != null && bestDist <= 80.0) {
            best.copy(latitude = lat, longitude = lon)
        } else {
            CityLocation(
                id = "gps_custom",
                nameAr = "موقعك الحالي (GPS)",
                countryAr = String.format("%.2f°, %.2f°", lat, lon),
                latitude = lat,
                longitude = lon,
                timeZoneId = TimeZone.getDefault().id
            )
        }
    }

    fun findTimeZoneForCityId(cityId: String): String {
        return cities.firstOrNull { it.id == cityId }?.timeZoneId ?: TimeZone.getDefault().id
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}
