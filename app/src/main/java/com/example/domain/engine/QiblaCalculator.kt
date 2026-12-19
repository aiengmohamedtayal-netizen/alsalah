package com.example.domain.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Computes exact great-circle Qibla bearing (clockwise from True North)
 * and geodesic distance to the Holy Kaaba in Makkah.
 */
object QiblaCalculator {
    const val KAABA_LATITUDE = 21.422487
    const val KAABA_LONGITUDE = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LATITUDE)
        val deltaLambda = Math.toRadians(KAABA_LONGITUDE - longitude)

        val y = sin(deltaLambda)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val bearingRad = atan2(y, x)
        return ((Math.toDegrees(bearingRad) + 360.0) % 360.0)
    }

    fun calculateDistanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val dLat = Math.toRadians(KAABA_LATITUDE - latitude)
        val dLon = Math.toRadians(KAABA_LONGITUDE - longitude)
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LATITUDE)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_KM * c
    }

    /**
     * Shortest signed angular difference from [currentHeading] to [targetBearing] in [-180, +180].
     */
    fun shortestAngleDelta(currentHeading: Double, targetBearing: Double): Double {
        var diff = (targetBearing - currentHeading) % 360.0
        if (diff > 180.0) diff -= 360.0
        if (diff < -180.0) diff += 360.0
        return diff
    }

    fun isAlignedWithQibla(currentHeading: Double, qiblaBearing: Double, toleranceDeg: Double = 3.5): Boolean {
        return abs(shortestAngleDelta(currentHeading, qiblaBearing)) <= toleranceDeg
    }

    fun cardinalDirectionAr(bearing: Double): String {
        val normalized = ((bearing % 360.0) + 360.0) % 360.0
        return when {
            normalized < 22.5 || normalized >= 337.5 -> "الشمال"
            normalized < 67.5 -> "الشمال الشرقي"
            normalized < 112.5 -> "الشرق"
            normalized < 157.5 -> "الجنوب الشرقي"
            normalized < 202.5 -> "الجنوب"
            normalized < 247.5 -> "الجنوب الغربي"
            normalized < 292.5 -> "الغرب"
            else -> "الشمال الغربي"
        }
    }
}
