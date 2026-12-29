package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.SohbaViewModel
import com.example.ui.components.GlobalRefreshContainer
import com.example.ui.components.GlobalRefreshIconButton
import com.example.ui.components.PillTag
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.StreakGold
import com.example.util.PrayerTimesCalculator
import kotlin.math.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(
    vm: SohbaViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isRefreshing by vm.isRefreshing.collectAsState()
    val (lat, lon) = vm.currentCoordinates()
    val qiblaBearing = remember(lat, lon) { PrayerTimesCalculator.qiblaBearing(lat, lon) }
    val distanceKm = remember(lat, lon) { PrayerTimesCalculator.distanceToKaabaKm(lat, lon) }

    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var sensorAvailable by remember { mutableStateOf(true) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val rotationSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magSensor == null)) {
            sensorAvailable = false
            onDispose { }
        } else {
            val accel = FloatArray(3)
            val mag = FloatArray(3)
            var hasAccel = false
            var hasMag = false
            val rotMatrix = FloatArray(9)
            val remapped = FloatArray(9)
            val orientation = FloatArray(3)

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val computed = when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                            true
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, accel, 0, 3)
                            hasAccel = true
                            hasAccel && hasMag && SensorManager.getRotationMatrix(rotMatrix, null, accel, mag)
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, mag, 0, 3)
                            hasMag = true
                            hasAccel && hasMag && SensorManager.getRotationMatrix(rotMatrix, null, accel, mag)
                        }
                        else -> false
                    }
                    if (!computed) return

                    val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                    val (axisX, axisY) = when (rotation) {
                        Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                        Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                        Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                        else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                    }
                    SensorManager.remapCoordinateSystem(rotMatrix, axisX, axisY, remapped)
                    SensorManager.getOrientation(remapped, orientation)
                    val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                    azimuthDeg = deg
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }

            if (rotationSensor != null) {
                sm.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else {
                sm.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
                sm.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
            }
            onDispose { sm.unregisterListener(listener) }
        }
    }

    val diff = ((qiblaBearing - azimuthDeg + 540.0) % 360.0) - 180.0
    val isAligned = abs(diff) <= 5.0
    var lastAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !lastAligned) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        lastAligned = isAligned
    }

    val animatedArrow by animateFloatAsState(
        targetValue = diff.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 200f),
        label = "qibla_arrow"
    )
    val animatedDial by animateFloatAsState(
        targetValue = -azimuthDeg,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 220f),
        label = "qibla_dial"
    )

    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val dialRingColor = if (isAligned) StreakGold else primary

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("اتجاه القبلة الشريفة", fontFamily = ArefRuqaaFontFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    GlobalRefreshIconButton(
                        isRefreshing = isRefreshing,
                        onRefresh = { vm.refreshAppData() },
                        testTag = "qibla_refresh_button"
                    )
                }
            )
        }
    ) { padding ->
        GlobalRefreshContainer(
            isRefreshing = isRefreshing,
            onRefresh = { vm.refreshAppData() },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().height(98.dp)) {
                    SohbaDrawableImage(resId = R.drawable.img_adhkar_tasbih, contentDescription = "", modifier = Modifier.fillMaxSize())
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xD2052E23)))
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        PillTag(
                            text = vm.currentLocationLabel(),
                            icon = Icons.Rounded.LocationOn,
                            containerColor = Color.White.copy(alpha = 0.2f),
                            contentColor = Color.White
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isAligned) "أنت متجه نحو الكعبة المشرفة" else "حرّك هاتفك حتى يشير السهم الذهبي للأعلى",
                            fontFamily = AmiriFontFamily,
                            fontSize = 19.sp,
                            color = if (isAligned) Color(0xFFFCE6B5) else Color.White,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Compass Canvas
            Box(
                modifier = Modifier.size(280.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    drawCircle(
                        color = dialRingColor.copy(alpha = 0.08f),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = dialRingColor,
                        radius = radius - 6.dp.toPx(),
                        center = center,
                        style = Stroke(width = 4.dp.toPx())
                    )
                    drawCircle(
                        color = dialRingColor.copy(alpha = 0.3f),
                        radius = radius - 24.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    rotate(degrees = animatedDial, pivot = center) {
                        for (i in 0 until 72) {
                            val angle = Math.toRadians((i * 5).toDouble())
                            val inner = if (i % 18 == 0) radius - 34.dp.toPx()
                            else if (i % 6 == 0) radius - 22.dp.toPx()
                            else radius - 14.dp.toPx()
                            val outer = radius - 8.dp.toPx()
                            drawLine(
                                color = if (i == 0) Color(0xFFC25B47) else onSurface.copy(alpha = 0.45f),
                                start = Offset(
                                    center.x + (inner * sin(angle)).toFloat(),
                                    center.y - (inner * cos(angle)).toFloat()
                                ),
                                end = Offset(
                                    center.x + (outer * sin(angle)).toFloat(),
                                    center.y - (outer * cos(angle)).toFloat()
                                ),
                                strokeWidth = if (i % 18 == 0) 3.dp.toPx() else 1.2.dp.toPx()
                            )
                        }
                    }

                    rotate(degrees = animatedArrow, pivot = center) {
                        val tipY = center.y - radius + 40.dp.toPx()
                        val path = Path().apply {
                            moveTo(center.x, tipY)
                            lineTo(center.x - 16.dp.toPx(), center.y + 12.dp.toPx())
                            lineTo(center.x, center.y - 6.dp.toPx())
                            lineTo(center.x + 16.dp.toPx(), center.y + 12.dp.toPx())
                            close()
                        }
                        drawPath(path, color = if (isAligned) MosqueEmerald else StreakGold)
                        drawCircle(color = Color.White, radius = 7.dp.toPx(), center = center)
                        drawCircle(color = primary, radius = 4.dp.toPx(), center = center)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Explore, contentDescription = null, tint = primary)
                        Spacer(Modifier.height(4.dp))
                        Text("${qiblaBearing.roundToInt()}°", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("زاوية القبلة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = StreakGold)
                        Spacer(Modifier.height(4.dp))
                        Text("$distanceKm كم", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("المسافة للكعبة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (!sensorAvailable) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "حساس البوصلة غير متوفر على هذا الجهاز — زاوية القبلة من الشمال الحقيقي هي ${qiblaBearing.roundToInt()}°.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        }
    }
}
