package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.engine.AstronomicalPrayerCalculator
import com.example.domain.engine.QiblaCalculator
import com.example.domain.model.CityLocation
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaCompassScreen(
    city: CityLocation,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val qiblaBearing = remember(city.latitude, city.longitude) {
        QiblaCalculator.calculateQiblaBearing(city.latitude, city.longitude)
    }
    val distanceKm = remember(city.latitude, city.longitude) {
        QiblaCalculator.calculateDistanceToKaabaKm(city.latitude, city.longitude)
    }
    val cardinalAr = remember(qiblaBearing) { QiblaCalculator.cardinalDirectionAr(qiblaBearing) }

    var headingDeg by remember { mutableDoubleStateOf(0.0) }
    var sensorAccuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }
    var hasCompassHardware by remember { mutableStateOf(true) }
    var wasAligned by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationVector == null && (accelerometer == null || magnetometer == null)) {
            hasCompassHardware = false
        }

        val accelReading = FloatArray(3)
        val magnetReading = FloatArray(3)
        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        var hasAccel = false
        var hasMagnet = false
        var filteredSin = 0.0
        var filteredCos = 1.0
        var initialized = false

        fun pushAzimuth(rawDeg: Double) {
            val rad = Math.toRadians(rawDeg)
            val alpha = 0.14
            if (!initialized) {
                filteredSin = sin(rad)
                filteredCos = cos(rad)
                initialized = true
            } else {
                filteredSin = (1.0 - alpha) * filteredSin + alpha * sin(rad)
                filteredCos = (1.0 - alpha) * filteredCos + alpha * cos(rad)
            }
            val smoothed = (Math.toDegrees(kotlin.math.atan2(filteredSin, filteredCos)) + 360.0) % 360.0
            headingDeg = smoothed
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        val deg = (Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0
                        pushAzimuth(deg)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, accelReading, 0, 3)
                        hasAccel = true
                        if (hasMagnet) {
                            if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magnetReading)) {
                                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                                val deg = (Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0
                                pushAzimuth(deg)
                            }
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magnetReading, 0, 3)
                        hasMagnet = true
                        if (hasAccel) {
                            if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magnetReading)) {
                                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                                val deg = (Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0
                                pushAzimuth(deg)
                            }
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                    sensorAccuracy = accuracy
                }
            }
        }

        if (rotationVector != null) {
            sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
        } else if (accelerometer != null && magnetometer != null) {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    val isAligned = hasCompassHardware && QiblaCalculator.isAlignedWithQibla(headingDeg, qiblaBearing)
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    val ringGlowColor by animateColorAsState(
        targetValue = if (isAligned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        label = "qibla_glow"
    )
    val needsCalibration = !hasCompassHardware ||
        sensorAccuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
        sensorAccuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "اتجاه القبلة",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${city.nameAr}، ${city.countryAr}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Calibration warning if magnetometer accuracy is low or absent
        if (needsCalibration) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qibla_calibration_banner"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = "تنبيه معايرة البوصلة",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (!hasCompassHardware) "المستشعر المغناطيسي غير متوفر على هذا الجهاز"
                                else "يرجى معايرة البوصلة لدقة أعلى",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (!hasCompassHardware) {
                                    "تُعرض زاوية القبلة الفلكية الثابتة من الشمال الجغرافي (${AstronomicalPrayerCalculator.toArabicDigits(qiblaBearing.roundToInt().toString())}° نحو $cardinalAr)."
                                } else {
                                    "حرّك هاتفك في الهواء على شكل رقم (8) بعيدًا عن المعادن والأجهزة المغناطيسية."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Alignment status pill
        item {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isAligned) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (isAligned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.testTag("qibla_status_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isAligned) Icons.Filled.CheckCircle else Icons.Filled.Explore,
                        contentDescription = null,
                        tint = if (isAligned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    val delta = QiblaCalculator.shortestAngleDelta(headingDeg, qiblaBearing)
                    val guidance = when {
                        !hasCompassHardware -> "الزاوية من الشمال: ${AstronomicalPrayerCalculator.toArabicDigits(qiblaBearing.roundToInt().toString())}°"
                        isAligned -> "أنت مواجه للقبلة الشريفة الآن"
                        delta > 0 -> "أدِر الهاتف لليمين ${AstronomicalPrayerCalculator.toArabicDigits(delta.roundToInt().toString())}°"
                        else -> "أدِر الهاتف لليسار ${AstronomicalPrayerCalculator.toArabicDigits((-delta).roundToInt().toString())}°"
                    }
                    Text(
                        text = guidance,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isAligned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Custom Compass Dial Canvas
        item {
            val dialBg = MaterialTheme.colorScheme.surface
            val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
            val primaryColor = MaterialTheme.colorScheme.primary
            val secondaryColor = MaterialTheme.colorScheme.secondary
            val errorColor = MaterialTheme.colorScheme.error

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .aspectRatio(1f)
                    .semantics { contentDescription = "بوصلة اتجاه القبلة" }
                    .testTag("qibla_compass_dial"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 12f

                    // Outer sanctuary disc
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(dialBg.copy(alpha = 0.95f), dialBg),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )

                    // Outer luminous border
                    drawCircle(
                        color = ringGlowColor,
                        radius = radius,
                        center = center,
                        style = Stroke(width = if (isAligned) 6f else 3f)
                    )

                    // Inner geometric azimuth circles (vector map overlay grid)
                    drawCircle(
                        color = tickColor.copy(alpha = 0.16f),
                        radius = radius * 0.72f,
                        center = center,
                        style = Stroke(width = 1.5f)
                    )
                    drawCircle(
                        color = tickColor.copy(alpha = 0.14f),
                        radius = radius * 0.44f,
                        center = center,
                        style = Stroke(width = 1.5f)
                    )

                    // Rotating compass rose (counter-rotates by device heading so North matches real world)
                    val dialRotation = if (hasCompassHardware) -headingDeg.toFloat() else 0f
                    rotate(degrees = dialRotation, pivot = center) {
                        for (deg in 0 until 360 step 5) {
                            val isMajor = deg % 90 == 0
                            val isMedium = deg % 30 == 0
                            val tickLen = when {
                                isMajor -> 22f
                                isMedium -> 14f
                                else -> 7f
                            }
                            val angleRad = Math.toRadians(deg.toDouble() - 90.0)
                            val start = Offset(
                                center.x + (radius - tickLen - 8f) * cos(angleRad).toFloat(),
                                center.y + (radius - tickLen - 8f) * sin(angleRad).toFloat()
                            )
                            val end = Offset(
                                center.x + (radius - 8f) * cos(angleRad).toFloat(),
                                center.y + (radius - 8f) * sin(angleRad).toFloat()
                            )
                            drawLine(
                                color = if (deg == 0) errorColor else tickColor.copy(alpha = if (isMajor) 0.85f else 0.4f),
                                start = start,
                                end = end,
                                strokeWidth = if (isMajor) 4f else 2f,
                                cap = StrokeCap.Round
                            )
                        }

                        // Qibla directional vector arrow pointing to Kaaba bearing on the compass rose
                        rotate(degrees = qiblaBearing.toFloat(), pivot = center) {
                            val needleTop = Offset(center.x, center.y - radius * 0.74f)
                            val needleBottom = Offset(center.x, center.y + radius * 0.25f)

                            // Glowing sightline
                            drawLine(
                                color = ringGlowColor.copy(alpha = 0.4f),
                                start = center,
                                end = Offset(center.x, center.y - radius * 0.90f),
                                strokeWidth = 5f,
                                cap = StrokeCap.Round
                            )

                            // Ornate pointer head
                            val arrowPath = Path().apply {
                                moveTo(needleTop.x, needleTop.y)
                                lineTo(center.x - 18f, center.y - 10f)
                                lineTo(center.x, center.y - 26f)
                                lineTo(center.x + 18f, center.y - 10f)
                                close()
                            }
                            drawPath(path = arrowPath, color = ringGlowColor)

                            // Tail counterweight
                            drawLine(
                                color = tickColor.copy(alpha = 0.45f),
                                start = center,
                                end = needleBottom,
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )

                            // Golden Kaaba emblem cube at the perimeter
                            val kaabaCenter = Offset(center.x, center.y - radius * 0.86f)
                            drawCircle(
                                color = Color(0xFF0A0A0A),
                                radius = 16f,
                                center = kaabaCenter
                            )
                            drawCircle(
                                color = primaryColor,
                                radius = 16f,
                                center = kaabaCenter,
                                style = Stroke(width = 3f)
                            )
                            drawLine(
                                color = primaryColor,
                                start = Offset(kaabaCenter.x - 10f, kaabaCenter.y - 3f),
                                end = Offset(kaabaCenter.x + 10f, kaabaCenter.y - 3f),
                                strokeWidth = 3f
                            )
                        }
                    }

                    // Center pivot
                    drawCircle(color = primaryColor, radius = 10f, center = center)
                    drawCircle(color = dialBg, radius = 4f, center = center)

                    // Fixed top reference notch (phone top edge)
                    drawLine(
                        color = if (isAligned) secondaryColor else primaryColor,
                        start = Offset(center.x, 0f),
                        end = Offset(center.x, 18f),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Qibla Metrics Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QiblaInfoCard(
                    label = "زاوية القبلة",
                    value = "${AstronomicalPrayerCalculator.toArabicDigits(qiblaBearing.roundToInt().toString())}°",
                    subLabel = cardinalAr,
                    modifier = Modifier.weight(1f)
                )
                QiblaInfoCard(
                    label = "المسافة لمكة",
                    value = "${AstronomicalPrayerCalculator.toArabicDigits(distanceKm.roundToInt().toString())} كم",
                    subLabel = "الكعبة المشرفة",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QiblaInfoCard(
    label: String,
    value: String,
    subLabel: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
