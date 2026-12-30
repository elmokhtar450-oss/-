package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QuranOfflineStore
import com.example.data.local.WirdPageAyah
import com.example.ui.components.PillTag
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.StreakGold
import com.example.ui.theme.TajawalFontFamily

/**
 * Focused Daily Wird reader displaying STRICTLY the Ayahs within [startPage..endPage].
 * Nothing outside the assigned page range is shown.
 * Highlights the final Ayah as "هذه آخر آية في وردك اليومي ✨", and locks the
 * "تم انتهاء الورد اليومي" completion button until the user saves an Ayah bookmark.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WirdReaderOverlay(
    startPage: Int,
    endPage: Int,
    fontScale: Float,
    khatmahJuz: Int? = null,
    onDismiss: () -> Unit,
    onSaveAyah: (WirdPageAyah) -> Unit,
    onCompleteWird: (WirdPageAyah) -> Unit
) {
    val isKhatmahJuz = khatmahJuz != null
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val safeStart = startPage.coerceIn(1, 604)
    val safeEnd = endPage.coerceIn(safeStart, 604)
    val totalPages = (safeEnd - safeStart + 1).coerceAtLeast(1)

    var loading by remember(safeStart, safeEnd) { mutableStateOf(true) }
    var ayahs by remember(safeStart, safeEnd) { mutableStateOf<List<WirdPageAyah>>(emptyList()) }
    var savedAyah by remember(safeStart, safeEnd) { mutableStateOf<WirdPageAyah?>(null) }

    LaunchedEffect(safeStart, safeEnd) {
        loading = true
        ayahs = QuranOfflineStore.loadWirdRangeAyahs(context, safeStart, safeEnd)
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (khatmahJuz != null) "الجزء $khatmahJuz من الختمة الجماعية ($totalPages صفحة)"
                            else "وردك اليومي ($totalPages ${if (totalPages == 1) "صفحة" else "صفحات"})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            if (khatmahJuz != null) "الجزء كامل: من صفحة $safeStart إلى صفحة $safeEnd"
                            else "من صفحة $safeStart إلى صفحة $safeEnd فقط",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    PillTag(
                        text = if (savedAyah != null) "تم الحفظ ✓" else "احفظ آخر آية",
                        containerColor = if (savedAyah != null) MosqueEmerald else StreakGold.copy(alpha = 0.25f),
                        contentColor = if (savedAyah != null) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(8.dp))
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val saved = savedAyah
                    Text(
                        text = when {
                            saved != null -> "تم حفظ علامة الوقف عند: سورة ${saved.surahNameAr} • آية ${saved.ayah.numberInSurah} (صفحة ${saved.page}) ✓"
                            isKhatmahJuz -> "اقرأ الجزء $khatmahJuz كاملاً ثم اضغط «أتممت قراءة الجزء» لإغلاقه في الختمة الجماعية وإيقاف التذكير."
                            else -> "اقرأ الصفحات المحددة ثم اضغط «حفظ الآية» على آخر آية لتفعيل زر انتهاء الورد اليومي."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (saved != null) FontWeight.Bold else FontWeight.Normal,
                        color = if (saved != null) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val canComplete = saved != null || isKhatmahJuz
                    Button(
                        onClick = {
                            val target = saved ?: ayahs.lastOrNull()
                            if (target != null) onCompleteWird(target)
                        },
                        enabled = canComplete && ayahs.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MosqueEmerald,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("complete_daily_wird_button")
                    ) {
                        Icon(
                            if (canComplete) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                khatmahJuz != null -> "أتممت قراءة الجزء $khatmahJuz بالكامل ✓"
                                saved != null -> "تم انتهاء الورد اليومي (+٤٠ نقطة)"
                                else -> "احفظ آية أولاً لإتمام الورد"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    ) { padding ->
        when {
            loading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator()
                    Text("جارٍ تجهيز صفحات وردك اليومي...", style = MaterialTheme.typography.bodySmall)
                }
            }
            ayahs.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("تعذر تحميل صفحات الورد حالياً", style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                item(key = "wird_scope_banner") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                "معروض لك صفحات وردك اليومي فقط (صفحة $safeStart إلى $safeEnd • ${ayahs.size} آية).",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = ayahs,
                    key = { _, item -> "wp_${item.surahNumber}_${item.ayah.numberInSurah}" }
                ) { index, item ->
                    val prev = ayahs.getOrNull(index - 1)
                    val isNewSurah = prev == null || prev.surahNumber != item.surahNumber
                    val isNewPage = prev == null || prev.page != item.page
                    val isLastAyahInWird = index == ayahs.lastIndex
                    val isSavedHere = savedAyah?.surahNumber == item.surahNumber &&
                        savedAyah?.ayah?.numberInSurah == item.ayah.numberInSurah

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isNewPage) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = if (index == 0) 0.dp else 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f))
                                PillTag(
                                    text = "صفحة ${item.page} من $safeEnd",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                HorizontalDivider(modifier = Modifier.weight(1f))
                            }
                        }

                        if (isNewSurah) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFF0A4E3E),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "سورة ${item.surahNameAr}",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFCE6B5)
                                    )
                                    if (item.surahNumber != 1 && item.surahNumber != 9 && item.ayah.numberInSurah == 1) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 19.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        if (isLastAyahInWird) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = StreakGold.copy(alpha = 0.24f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Flag, contentDescription = null, tint = Color(0xFF7A4B0E))
                                    Text(
                                        "هذه آخر آية في وردك اليومي ✨ — اضغط «حفظ الآية» بالأسفل ثم «تم انتهاء الورد اليومي»",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF5D3A08)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = when {
                                isSavedHere -> MosqueEmerald.copy(alpha = 0.13f)
                                isLastAyahInWird -> StreakGold.copy(alpha = 0.12f)
                                else -> MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    when {
                                        isSavedHere -> Modifier.border(2.dp, MosqueEmerald, RoundedCornerShape(18.dp))
                                        isLastAyahInWird -> Modifier.border(2.dp, StreakGold, RoundedCornerShape(18.dp))
                                        else -> Modifier
                                    }
                                )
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${item.ayah.numberInSurah}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Text(
                                            "سورة ${item.surahNameAr} • ص ${item.page}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isLastAyahInWird) {
                                        PillTag("آخر آية بالورد", containerColor = Color(0xFF7A4B0E), contentColor = Color.White)
                                    }
                                }
                                Text(
                                    text = "${item.ayah.text} ﴿${item.ayah.numberInSurah}﴾",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = (23f * fontScale).sp,
                                    lineHeight = (40f * fontScale).sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    if (isSavedHere) {
                                        FilledTonalButton(
                                            onClick = { },
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MosqueEmerald,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("تم حفظ الآية ✓", fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                savedAyah = item
                                                onSaveAyah(item)
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag(
                                                    if (isLastAyahInWird) "save_last_wird_ayah_btn"
                                                    else "save_wird_ayah_${item.surahNumber}_${item.ayah.numberInSurah}"
                                                )
                                        ) {
                                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (isLastAyahInWird) "حفظ آخر آية (علامة الوقف)" else "حفظ الآية",
                                                fontFamily = TajawalFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
