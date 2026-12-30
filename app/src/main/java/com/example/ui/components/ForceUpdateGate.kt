package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.AppUpdatePolicy
import com.example.data.cloud.StoreLinkOption
import com.example.ui.theme.MosqueEmerald

@Composable
fun ForceUpdateGate(
    policy: AppUpdatePolicy,
    installedVersionName: String,
    installedVersionCode: Int,
    isAdmin: Boolean,
    onOpenUrlFailed: () -> Unit,
    onDismissOptional: () -> Unit = {},
    onAdminBypass: () -> Unit = {}
) {
    val context = LocalContext.current
    val links = policy.availableStoreLinks()
    var urlOpenError by remember(policy) { mutableStateOf<String?>(null) }

    // Block hardware/gesture back press when update is mandatory
    if (policy.forceUpdate) {
        BackHandler(enabled = true) { /* Mandatory update — cannot bypass */ }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
                        )
                    )
                )
                .safeDrawingPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(30.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MosqueEmerald
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = "تحديث التطبيق",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(42.dp)
                        )
                    }

                    PillTag(
                        text = if (policy.forceUpdate) "تحديث إجباري للمتابعة" else "تحديث جديد متاح",
                        containerColor = if (policy.forceUpdate) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = if (policy.forceUpdate) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )

                    Text(
                        text = policy.title.ifBlank { AppUpdatePolicy.DEFAULT_TITLE },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = policy.message.ifBlank { AppUpdatePolicy.DEFAULT_MESSAGE },
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 24.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Version comparison strip
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "نسختك الحالية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "v$installedVersionName ($installedVersionCode)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MosqueEmerald
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "الإصدار الجديد",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MosqueEmerald
                                )
                                val newLabel = buildString {
                                    if (policy.latestVersionName.isNotBlank()) {
                                        append("v${policy.latestVersionName}")
                                    } else {
                                        append("تحديث")
                                    }
                                    if (policy.latestVersionCode > 0) {
                                        append(" (${policy.latestVersionCode})")
                                    }
                                }
                                Text(
                                    newLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MosqueEmerald
                                )
                            }
                        }
                    }

                    // Store / Download action buttons
                    if (links.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "جاري تجهيز رابط المتجر الآن — يرجى المحاولة بعد قليل.",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        links.forEachIndexed { idx, link ->
                            val icon = iconForStore(link)
                            if (idx == 0) {
                                Button(
                                    onClick = {
                                        urlOpenError = null
                                        val ok = AppUpdatePolicy.openStoreUrl(context, link.url)
                                        if (!ok) {
                                            urlOpenError = "تعذر فتح الرابط — تأكد من تثبيت المتجر أو صحة الرابط."
                                            onOpenUrlFailed()
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("force_update_primary_button")
                                ) {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (link.id == "primary") "تحديث الآن" else "تحديث عبر ${link.labelAr}",
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        urlOpenError = null
                                        val ok = AppUpdatePolicy.openStoreUrl(context, link.url)
                                        if (!ok) {
                                            urlOpenError = "تعذر فتح رابط ${link.labelAr} — جرّب رابطاً آخر."
                                            onOpenUrlFailed()
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("force_update_store_${link.id}")
                                ) {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(link.labelAr, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        urlOpenError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Reassurance note about preserving user data
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MosqueEmerald.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MosqueEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "لا تمسح التطبيق القديم: التحديث ينزل فوقه ويحفظ حسابك وصلواتك ونقاطك بالكامل.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (!policy.forceUpdate) {
                        TextButton(
                            onClick = onDismissOptional,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("optional_update_later_button")
                        ) {
                            Text("تحديث لاحقاً", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (isAdmin) {
                        TextButton(
                            onClick = onAdminBypass,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_bypass_update_button")
                        ) {
                            Icon(
                                Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "دخول مؤقت للمشرف لتعديل الإعدادات",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun iconForStore(link: StoreLinkOption): ImageVector = when (link.id) {
    "apk" -> Icons.Rounded.Download
    "galaxy" -> Icons.Rounded.Storefront
    "uptodown" -> Icons.Rounded.ShopTwo
    "huawei" -> Icons.Rounded.Apps
    else -> Icons.Rounded.SystemUpdate
}
