package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.cloud.AppUpdatePolicy
import com.example.ui.CloudSyncViewModel
import com.example.ui.components.PillTag
import com.example.ui.theme.MosqueEmerald

@Composable
fun AdminUpdatePanel(
    cloudVm: CloudSyncViewModel?,
    isLiveCloudAdmin: Boolean,
    onPreview: (AppUpdatePolicy) -> Unit
) {
    val currentPolicy by (cloudVm?.appUpdatePolicy?.collectAsState()
        ?: remember { mutableStateOf(AppUpdatePolicy()) })

    var enabled by remember(currentPolicy) { mutableStateOf(currentPolicy.enabled) }
    var forceUpdate by remember(currentPolicy) { mutableStateOf(currentPolicy.forceUpdate) }
    var versionName by remember(currentPolicy) {
        mutableStateOf(currentPolicy.latestVersionName.ifBlank { BuildConfig.VERSION_NAME })
    }
    var versionCodeStr by remember(currentPolicy) {
        mutableStateOf(
            if (currentPolicy.latestVersionCode > 0) currentPolicy.latestVersionCode.toString()
            else BuildConfig.VERSION_CODE.toString()
        )
    }
    var title by remember(currentPolicy) { mutableStateOf(currentPolicy.title) }
    var message by remember(currentPolicy) { mutableStateOf(currentPolicy.message) }
    var primaryUrl by remember(currentPolicy) { mutableStateOf(currentPolicy.primaryStoreUrl) }
    var galaxyUrl by remember(currentPolicy) { mutableStateOf(currentPolicy.galaxyStoreUrl) }
    var uptodownUrl by remember(currentPolicy) { mutableStateOf(currentPolicy.uptodownUrl) }
    var appGalleryUrl by remember(currentPolicy) { mutableStateOf(currentPolicy.appGalleryUrl) }
    var directApkUrl by remember(currentPolicy) { mutableStateOf(currentPolicy.directApkUrl) }

    fun buildDraft(): AppUpdatePolicy = AppUpdatePolicy(
        enabled = enabled,
        forceUpdate = forceUpdate,
        latestVersionCode = versionCodeStr.toIntOrNull() ?: 0,
        latestVersionName = versionName.trim(),
        title = title.trim().ifBlank { AppUpdatePolicy.DEFAULT_TITLE },
        message = message.trim().ifBlank { AppUpdatePolicy.DEFAULT_MESSAGE },
        primaryStoreUrl = primaryUrl.trim(),
        galaxyStoreUrl = galaxyUrl.trim(),
        uptodownUrl = uptodownUrl.trim(),
        appGalleryUrl = appGalleryUrl.trim(),
        directApkUrl = directApkUrl.trim()
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "upd_status_card") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (currentPolicy.enabled) MosqueEmerald.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "حالة التحديث على كل الهواتف",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        PillTag(
                            text = if (currentPolicy.enabled) {
                                if (currentPolicy.forceUpdate) "إجباري مفعّل" else "اختياري مفعّل"
                            } else "متوقف",
                            containerColor = if (currentPolicy.enabled) MosqueEmerald
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (currentPolicy.enabled) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "نسختك المثبتة الآن: v${BuildConfig.VERSION_NAME} (كود ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (currentPolicy.enabled) {
                        Text(
                            "المنشور للناس: v${currentPolicy.latestVersionName.ifBlank { "?" }} (كود ${currentPolicy.latestVersionCode})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MosqueEmerald
                        )
                    }
                }
            }
        }

        if (!isLiveCloudAdmin) {
            item(key = "upd_not_admin_warning") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "لازم تسجّل دخولك بحساب Google المعتمد للمطور عشان تنشر التحديث الإجباري لكل المستخدمين في العالم.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item(key = "upd_form_card") {
            Card(shape = RoundedCornerShape(22.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "إعدادات التحديث والمتاجر",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تفعيل نافذة التحديث", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text("تظهر فوراً لكل من يملك إصداراً أقدم", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { enabled = it },
                            modifier = Modifier.testTag("admin_update_enabled_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تحديث إجباري", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text("يمنع دخول التطبيق حتى يثبّت التحديث", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = forceUpdate,
                            onCheckedChange = { forceUpdate = it },
                            modifier = Modifier.testTag("admin_update_force_switch")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = versionName,
                            onValueChange = { versionName = it },
                            label = { Text("الإصدار (مثال: 1.2)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_update_version_name")
                        )
                        OutlinedTextField(
                            value = versionCodeStr,
                            onValueChange = { versionCodeStr = it.filter { c -> c.isDigit() } },
                            label = { Text("الكود (مثال: 3)") },
                            singleLine = true,
                            modifier = Modifier
                                .width(130.dp)
                                .testTag("admin_update_version_code")
                        )
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان رسالة التحديث") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("نص الرسالة للمستخدم") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        "روابط المتاجر والتحميل",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "ضع رابط متجر واحد أو أكثر — أي حقل تتركه فارغاً لن يظهر للمستخدم.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = primaryUrl,
                        onValueChange = { primaryUrl = it },
                        label = { Text("الرابط الرئيسي (زر «تحديث الآن»)") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_update_primary_url")
                    )

                    OutlinedTextField(
                        value = galaxyUrl,
                        onValueChange = { galaxyUrl = it },
                        label = { Text("رابط متجر سامسونج Galaxy Store") },
                        placeholder = { Text("https://galaxystore.samsung.com/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uptodownUrl,
                        onValueChange = { uptodownUrl = it },
                        label = { Text("رابط متجر Uptodown") },
                        placeholder = { Text("https://...en.uptodown.com/android") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = appGalleryUrl,
                        onValueChange = { appGalleryUrl = it },
                        label = { Text("رابط متجر هواوي AppGallery") },
                        placeholder = { Text("https://appgallery.huawei.com/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = directApkUrl,
                        onValueChange = { directApkUrl = it },
                        label = { Text("رابط تحميل APK مباشر (اختياري)") },
                        placeholder = { Text("https://.../sohba.apk") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val draft = buildDraft()
                    val hasAnyLink = draft.availableStoreLinks().isNotEmpty()
                    if (enabled && !hasAnyLink) {
                        Text(
                            "تنبيه: فعّلت نافذة التحديث بدون وضع رابط متجر أو تحميل.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = { cloudVm?.adminSaveUpdatePolicy(draft) },
                        enabled = isLiveCloudAdmin && cloudVm != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("admin_update_publish_button")
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("نشر إعدادات التحديث لكل المستخدمين فوراً", fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onPreview(draft.copy(enabled = true)) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("admin_update_preview_button")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("معاينة")
                        }
                        if (currentPolicy.enabled) {
                            OutlinedButton(
                                onClick = {
                                    enabled = false
                                    cloudVm?.adminSaveUpdatePolicy(draft.copy(enabled = false))
                                },
                                enabled = isLiveCloudAdmin && cloudVm != null,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_update_disable_button")
                            ) {
                                Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إيقاف التحديث")
                            }
                        }
                    }
                }
            }
        }

        item(key = "upd_steps_tip") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "خطوات إصدار أي تحديث جديد:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text("١. ارفع الإصدار الجديد بنفس مفتاح التوقيع (Keystore) على سامسونج / Uptodown / هواوي.", style = MaterialTheme.typography.bodySmall)
                    Text("٢. ادخل هنا واكتب رقم الإصدار والكود الجديدين ورابط المتجر وفعّل «تحديث إجباري».", style = MaterialTheme.typography.bodySmall)
                    Text("٣. أي مستخدم بنسخة قديمة هيظهرله فوراً شاشة التحديث ومش هيقدر يدخل غير لما يحدّث، وبياناته محفوظة 100%.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
