package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DailyInspiration
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.TajawalFontFamily
import com.example.util.ShareHelper

@Composable
fun SohbaDrawableImage(
    resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

fun prayerImageRes(prayer: com.example.data.model.PrayerType): Int = when (prayer) {
    com.example.data.model.PrayerType.FAJR -> R.drawable.img_prayer_hero
    com.example.data.model.PrayerType.SUNRISE -> R.drawable.img_adhkar_morning
    com.example.data.model.PrayerType.DHUHR -> R.drawable.img_prayer_daylight
    com.example.data.model.PrayerType.ASR -> R.drawable.img_adhkar_evening
    com.example.data.model.PrayerType.MAGHRIB -> R.drawable.img_missed_prayers_banner
    com.example.data.model.PrayerType.ISHA -> R.drawable.img_prayer_night
}

fun prayerAccentColor(prayer: com.example.data.model.PrayerType): Color = when (prayer) {
    com.example.data.model.PrayerType.FAJR -> Color(0xFF0A4A3E)
    com.example.data.model.PrayerType.SUNRISE -> Color(0xFF8C5E1A)
    com.example.data.model.PrayerType.DHUHR -> Color(0xFF0C5F5B)
    com.example.data.model.PrayerType.ASR -> Color(0xFF7B4F1B)
    com.example.data.model.PrayerType.MAGHRIB -> Color(0xFF5D2D1E)
    com.example.data.model.PrayerType.ISHA -> Color(0xFF1A2546)
}

fun prayerMoodSubtitleAr(prayer: com.example.data.model.PrayerType): String = when (prayer) {
    com.example.data.model.PrayerType.FAJR -> "نور الصباح وبداية البركة"
    com.example.data.model.PrayerType.SUNRISE -> "وقت الضحى والإشراق"
    com.example.data.model.PrayerType.DHUHR -> "استراحة القلب في منتصف اليوم"
    com.example.data.model.PrayerType.ASR -> "الصلاة الوسطى • حافظوا عليها"
    com.example.data.model.PrayerType.MAGHRIB -> "طمأنينة الغروب وإجابة الدعاء"
    com.example.data.model.PrayerType.ISHA -> "سكينة الليل وختام اليوم"
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = ArefRuqaaFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun WeeklyPrayerChartCard(
    history: List<com.example.data.local.PrayerLogEntity>,
    modifier: Modifier = Modifier
) {
    val fmt = remember { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US) }
    val dayNames = listOf("ح", "ن", "ث", "ر", "خ", "ج", "س")
    val stats = remember(history) {
        val grouped = history.groupBy { it.dateKey }
        (6 downTo 0).map { ago ->
            val cal = java.util.Calendar.getInstance()
            cal.add(java.util.Calendar.DAY_OF_YEAR, -ago)
            val key = fmt.format(cal.time)
            val count = grouped[key].orEmpty().count {
                it.statusKey == com.example.data.model.PrayerStatus.ON_TIME.key ||
                    it.statusKey == com.example.data.model.PrayerStatus.IN_MOSQUE.key
            }
            val label = dayNames[(cal.get(java.util.Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            label to count
        }
    }
    val totalLogged = stats.sumOf { it.second }
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val gold = MaterialTheme.colorScheme.secondary

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("إحصائيات الأسبوع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("$totalLogged من ٣٥ صلاة مسجّلة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val pct = ((totalLogged / 35f) * 100).toInt()
                PillTag(text = "$pct% التزام", containerColor = MaterialTheme.colorScheme.primaryContainer)
            }
            Spacer(Modifier.height(14.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                val barCount = stats.size
                val slotWidth = size.width / barCount
                val barWidth = (slotWidth * 0.42f).coerceAtMost(28.dp.toPx())
                stats.forEachIndexed { idx, (_, count) ->
                    val x = slotWidth * idx + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = track,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                    val ratio = (count / 5f).coerceIn(0f, 1f)
                    if (ratio > 0f) {
                        val h = size.height * ratio
                        drawRoundRect(
                            color = if (count == 5) gold else primary,
                            topLeft = Offset(x, size.height - h),
                            size = Size(barWidth, h),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                stats.forEach { (label, _) ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    size: Dp = 84.dp,
    strokeWidth: Dp = 8.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    indicatorColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2f
            val arcSize = Size(this.size.width - stroke.width, this.size.height - stroke.width)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = stroke
            )
            drawArc(
                color = indicatorColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = stroke
            )
        }
        content()
    }
}

@Composable
fun AvatarBadge(
    index: Int,
    name: String,
    size: Dp = 44.dp
) {
    val palette = listOf(
        MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary,
        MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.onSecondary,
        MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.onTertiary,
        Color(0xFF2D6A4F) to Color.White,
        Color(0xFF8C5E22) to Color.White
    )
    val (bg, fg) = palette[index.coerceAtLeast(0) % palette.size]
    val initial = name.trim().firstOrNull()?.toString() ?: "ص"
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            color = fg,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun PillTag(
    text: String,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun DailyCardDialog(
    inspiration: DailyInspiration,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 3.8f)
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                ) {
                    SohbaDrawableImage(
                        resId = R.drawable.img_daily_card_bg,
                        contentDescription = "خلفية بطاقة اليوم",
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 28.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        PillTag(
                            text = inspiration.typeLabel,
                            icon = Icons.Rounded.AutoAwesome,
                            containerColor = Color(0xFF0B5D4B),
                            contentColor = Color.White
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = inspiration.text,
                            fontFamily = AmiriFontFamily,
                            fontSize = 23.sp,
                            lineHeight = 40.sp,
                            color = Color(0xFF142A23),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(2.dp)
                                .background(Color(0xFFB58328))
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = inspiration.source,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF425951)
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "الصُحْبَة الصَّالِحَة",
                            fontFamily = AmiriFontFamily,
                            fontSize = 15.sp,
                            color = Color(0xFF0B5D4B),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("إغلاق")
                    }
                    Button(
                        onClick = {
                            ShareHelper.shareText(
                                context,
                                inspiration.typeLabel,
                                "${inspiration.text}\n(${inspiration.source})"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مشاركة")
                    }
                }
            }
        }
    }
}

@Composable
fun CertificateDialog(
    userName: String,
    achievementTitle: String,
    subtitle: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF07493B), Color(0xFF0E6D58), Color(0xFF083F33))
                            )
                        )
                        .border(2.dp, Color(0xFFE7BE6A), RoundedCornerShape(20.dp))
                        .padding(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Rounded.WorkspacePremium,
                            contentDescription = "وسام الإنجاز",
                            tint = Color(0xFFE7BE6A),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "شهادة إنجاز مباركة",
                            fontFamily = ArefRuqaaFontFamily,
                            fontSize = 26.sp,
                            color = Color(0xFFE7BE6A),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "يشهد تطبيق «الصحبة الصالحة» بأن",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            userName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            achievementTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFFF6E6C3),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text("إغلاق")
                    }
                    Button(
                        onClick = {
                            ShareHelper.shareText(
                                context,
                                "شهادة إنجاز",
                                "الحمد لله! أتممت $achievementTitle في تطبيق الصحبة الصالحة.\n$subtitle"
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مشاركة")
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedFeatureImageCard(
    title: String,
    subtitle: String,
    imageRes: Int,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 420f),
        label = "feature_card_bounce"
    )
    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (pressed) 2.dp else 5.dp),
        modifier = modifier
            .scale(scale)
            .height(126.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SohbaDrawableImage(
                resId = imageRes,
                contentDescription = title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accentColor.copy(alpha = 0.42f),
                                Color(0xCC04241C)
                            )
                        )
                    )
            )
            if (pressed) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(2.5.dp, Color(0xFFE7BE6A), RoundedCornerShape(22.dp))
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color(0xFFFCE6B5), modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(
                        text = title,
                        fontFamily = ArefRuqaaFontFamily,
                        fontSize = 21.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontFamily = TajawalFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFF6E6C3),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
