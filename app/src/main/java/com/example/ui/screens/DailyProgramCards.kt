package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DailyProgramPostEntity
import com.example.ui.components.PillTag
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.TajawalFontFamily
import com.example.util.ShareHelper

data class DailyProgramTabItem(
    val index: Int,
    val numberAr: String,
    val shortTitle: String,
    val fullTitle: String,
    val subtitle: String,
    val imageRes: Int,
    val overlayColor: Color,
    val icon: ImageVector
)

@Composable
fun IllustratedTabCard(
    item: DailyProgramTabItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 6.dp else 2.dp),
        modifier = modifier
            .width(126.dp)
            .height(98.dp)
            .then(
                if (selected) Modifier.border(2.5.dp, Color(0xFFE7BE6A), RoundedCornerShape(18.dp))
                else Modifier
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("daily_tab_${item.index}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SohbaDrawableImage(
                resId = item.imageRes,
                contentDescription = item.fullTitle,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                item.overlayColor.copy(alpha = if (selected) 0.58f else 0.72f),
                                Color(0xDE04241C)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (selected) Color(0xFFE7BE6A) else Color.White.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = item.numberAr,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selected) Color(0xFF2B1C00) else Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (selected) Color(0xFFFCE6B5) else Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = item.shortTitle,
                    fontFamily = TajawalFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    lineHeight = 16.sp,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DailyHeroHeader(item: DailyProgramTabItem, badgeText: String? = null) {
    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
        ) {
            SohbaDrawableImage(
                resId = item.imageRes,
                contentDescription = item.fullTitle,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(item.overlayColor.copy(alpha = 0.88f), Color(0xCC04241C))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillTag(
                        text = "البند ${item.numberAr} من ١٥",
                        icon = item.icon,
                        containerColor = Color(0xFFE7BE6A),
                        contentColor = Color(0xFF2B1C00)
                    )
                    if (!badgeText.isNullOrBlank()) {
                        PillTag(
                            text = badgeText,
                            containerColor = Color.White.copy(alpha = 0.22f),
                            contentColor = Color.White
                        )
                    }
                }
                Column {
                    Text(
                        text = item.fullTitle,
                        fontFamily = ArefRuqaaFontFamily,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = item.subtitle,
                        fontFamily = TajawalFontFamily,
                        fontSize = 13.sp,
                        color = Color(0xFFF6E6C3),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun DailyQuestionCard(
    post: DailyProgramPostEntity,
    onSelectOption: (Int) -> Unit,
    onShare: () -> Unit
) {
    val options = post.optionsPipe.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    val answered = post.answeredIndex != -1
    val isCorrect = post.answeredIndex == post.correctIndex

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillTag(
                    text = post.title,
                    icon = Icons.Rounded.Quiz,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = "مشاركة السؤال")
                }
            }
            Text(
                text = post.content,
                fontFamily = TajawalFontFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 26.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            options.forEachIndexed { idx, optText ->
                val bg = when {
                    !answered -> MaterialTheme.colorScheme.surfaceContainerLow
                    idx == post.correctIndex -> MosqueEmerald.copy(alpha = 0.16f)
                    idx == post.answeredIndex && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.6f)
                }
                val fg = when {
                    answered && idx == post.correctIndex -> MosqueEmerald
                    answered && idx == post.answeredIndex && !isCorrect -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectOption(idx) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = optText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = fg,
                            modifier = Modifier.weight(1f)
                        )
                        if (answered && idx == post.correctIndex) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "إجابة صحيحة", tint = MosqueEmerald)
                        } else if (answered && idx == post.answeredIndex && !isCorrect) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "إجابة خاطئة", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            if (answered && post.secondaryText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isCorrect) "✓ أحسنت! ${post.secondaryText}" else "معلومة مفيدة: ${post.secondaryText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ShareAndCopyRow(
    shareTitle: String,
    shareBody: String,
    onCopied: () -> Unit,
    primaryLabel: String? = null,
    primaryIcon: ImageVector? = null,
    onPrimary: (() -> Unit)? = null,
    onListen: (() -> Unit)? = null
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (primaryLabel != null && onPrimary != null) {
            Button(
                onClick = onPrimary,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                if (primaryIcon != null) {
                    Icon(primaryIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(primaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (onListen != null) {
            FilledTonalIconButton(
                onClick = onListen,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(Icons.Rounded.VolumeUp, contentDescription = "استمع بصوت عربي بالتشكيل")
            }
        }
        FilledTonalIconButton(
            onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(shareTitle, shareBody))
                onCopied()
            },
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ النص")
        }
        FilledTonalIconButton(
            onClick = { ShareHelper.shareText(context, shareTitle, shareBody) },
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Icon(Icons.Rounded.Share, contentDescription = "مشاركة")
        }
    }
}

@Composable
fun SacredTextCard(
    badge: String,
    arabicText: String,
    footnote: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFCF8EF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.5.dp, Color(0xFFDFC48A), RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PillTag(
                text = badge,
                icon = Icons.Rounded.AutoAwesome,
                containerColor = Color(0xFF0A4E3E),
                contentColor = Color(0xFFFCE6B5)
            )
            Text(
                text = arabicText,
                fontFamily = AmiriFontFamily,
                fontSize = 22.sp,
                lineHeight = 44.sp,
                color = Color(0xFF163228),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider(color = Color(0xFFDFC48A))
            Text(
                text = footnote,
                fontFamily = TajawalFontFamily,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = Color(0xFF3E5A4E),
                textAlign = TextAlign.Center
            )
        }
    }
}
