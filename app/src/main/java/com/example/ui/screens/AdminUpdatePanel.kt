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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.cloud.AppUpdatePolicy
import com.example.data.cloud.CloudConstants
import com.example.ui.CloudSyncViewModel
import com.example.ui.components.PillTag
import com.example.ui.theme.MosqueEmerald

@Composable
fun AdminUpdatePanel(
    cloudVm: CloudSyncViewModel?,
    isLiveCloudAdmin: Boolean,
    onPreview: (AppUpdatePolicy) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val currentPolicy by (cloudVm?.appUpdatePolicy?.collectAsState()
        ?: remember { mutableStateOf(AppUpdatePolicy()) })
    val loadedFromCloud by (cloudVm?.updatePolicyLoadedFromCloud?.collectAsState()
        ?: remember { mutableStateOf(false) })
    val hasSavedPolicy by (cloudVm?.hasSavedUpdatePolicy?.collectAsState()
        ?: remember { mutableStateOf(false) })
    val isSaving by (cloudVm?.updatePolicySaving?.collectAsState()
        ?: remember { mutableStateOf(false) })
    val saveStatus by (cloudVm?.updatePolicyStatus?.collectAsState()
        ?: remember { mutableStateOf<Pair<Boolean, String>?>(null) })

    val suggestedNextName = remember { AppUpdatePolicy.nextSuggestedVersionName(BuildConfig.VERSION_NAME) }
    val suggestedNextCode = remember { (BuildConfig.VERSION_CODE + 1).toString() }

    // Form fields are initialized ONCE from cloud (never overwritten mid-edit when snapshots emit!)
    var initializedFromCloud by remember { mutableStateOf(false) }
    var userEdited by remember { mutableStateOf(false) }

    var enabled by remember { mutableStateOf(currentPolicy.enabled) }
    var forceUpdate by remember { mutableStateOf(currentPolicy.forceUpdate) }
    var versionName by remember {
        mutableStateOf(currentPolicy.latestVersionName.ifBlank { suggestedNextName })
    }
    var versionCodeStr by remember {
        mutableStateOf(
            if (currentPolicy.latestVersionCode > 0) currentPolicy.latestVersionCode.toString()
            else suggestedNextCode
        )
    }
    var title by remember { mutableStateOf(currentPolicy.title) }
    var message by remember { mutableStateOf(currentPolicy.message) }
    var primaryUrl by remember { mutableStateOf(currentPolicy.primaryStoreUrl) }
    var galaxyUrl by remember { mutableStateOf(currentPolicy.galaxyStoreUrl) }
    var uptodownUrl by remember { mutableStateOf(currentPolicy.uptodownUrl) }
    var appGalleryUrl by remember { mutableStateOf(currentPolicy.appGalleryUrl) }
    var directApkUrl by remember { mutableStateOf(currentPolicy.directApkUrl) }

    fun applyPolicyToForm(p: AppUpdatePolicy) {
        enabled = p.enabled
        forceUpdate = p.forceUpdate
        versionName = p.latestVersionName.ifBlank { suggestedNextName }
        versionCodeStr = if (p.latestVersionCode > 0) p.latestVersionCode.toString() else suggestedNextCode
        title = p.title
        message = p.message
        primaryUrl = p.primaryStoreUrl
        galaxyUrl = p.galaxyStoreUrl
        uptodownUrl = p.uptodownUrl
        appGalleryUrl = p.appGalleryUrl
        directApkUrl = p.directApkUrl
    }

    LaunchedEffect(cloudVm) {
        cloudVm?.refreshAppConfigNow(showToast = false)
    }

    LaunchedEffect(loadedFromCloud, hasSavedPolicy) {
        if (!initializedFromCloud && !userEdited && loadedFromCloud && hasSavedPolicy) {
            applyPolicyToForm(currentPolicy)
            initializedFromCloud = true
        }
    }

    fun buildDraft(): AppUpdatePolicy = AppUpdatePolicy(
        enabled = enabled,
        forceUpdate = forceUpdate,
        latestVersionCode = AppUpdatePolicy.normalizeDigits(versionCodeStr).toIntOrNull() ?: 0,
        latestVersionName = AppUpdatePolicy.normalizeDigits(versionName).trim(),
        title = title.trim().ifBlank { AppUpdatePolicy.DEFAULT_TITLE },
        message = message.trim().ifBlank { AppUpdatePolicy.DEFAULT_MESSAGE },
        primaryStoreUrl = AppUpdatePolicy.normalizeUrl(primaryUrl),
        galaxyStoreUrl = AppUpdatePolicy.normalizeUrl(galaxyUrl),
        uptodownUrl = AppUpdatePolicy.normalizeUrl(uptodownUrl),
        appGalleryUrl = AppUpdatePolicy.normalizeUrl(appGalleryUrl),
        directApkUrl = AppUpdatePolicy.normalizeUrl(directApkUrl)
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "حالة التحديث على كل الهواتف",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "نسختك المثبتة الآن: v${BuildConfig.VERSION_NAME} (كود ${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PillTag(
                                text = if (currentPolicy.enabled) {
                                    if (currentPolicy.forceUpdate) "إجباري مفعّل" else "اختياري مفعّل"
                                } else "متوقف",
                                containerColor = if (currentPolicy.enabled) MosqueEmerald
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (currentPolicy.enabled) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(
                                onClick = {
                                    userEdited = false
                                    initializedFromCloud = false
                                    cloudVm?.refreshAppConfigNow(showToast = true)
                                },
                                modifier = Modifier.testTag("admin_update_refresh_cloud_btn")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "تحديث الحالة من السحابة")
                            }
                        }
                    }

                    val cloudLine = when {
                        !loadedFromCloud && cloudVm != null -> "جاري الاتصال بفايربيز للتحقق من آخر إعداد محفوظ..."
                        cloudVm == null -> "وضع محلي فقط (غير مسجل بـ Google)"
                        !hasSavedPolicy -> "السحابة: لا يوجد تحديث منشور بعد"
                        currentPolicy.enabled -> {
                            val blocksCurrent = currentPolicy.isUpdateRequired(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)
                            "السحابة: مفعّل v${currentPolicy.latestVersionName.ifBlank { "?" }} (كود ${currentPolicy.latestVersionCode}) • " +
                                if (blocksCurrent) "يوقف النسخة الحالية وأقدم ✓" else "لا يوقف النسخة الحالية"
                        }
                        else -> "السحابة: التحديث متوقف حالياً"
                    }
                    Text(
                        cloudLine,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (currentPolicy.enabled) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!isLiveCloudAdmin) {
            item(key = "upd_not_admin_warning") {
                val activeEmail = cloudVm?.userEmail.orEmpty()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "الحفظ السحابي غير مفعّل لهذا الدخول",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            if (activeEmail.isBlank()) {
                                "أنت داخل بدون حساب Google. سجّل بحساب Google وبعدها المشرف الأساسي (${CloudConstants.ADMIN_BOOTSTRAP_EMAIL}) يفعّل لك «الإشراف العالمي» مرة واحدة من تبويب «الحسابات»."
                            } else {
                                "الحساب الحالي: $activeEmail\nهذا الحساب غير مفعّل كمشرف عالمي بعد. يقدر المشرف الأساسي (${CloudConstants.ADMIN_BOOTSTRAP_EMAIL}) يفعّله مرة واحدة من تبويب «الحسابات» ليعمل النشر العالمي مباشرةً."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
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
                            onCheckedChange = {
                                userEdited = true
                                enabled = it
                                cloudVm?.clearUpdatePolicyStatus()
                            },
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
                            onCheckedChange = {
                                userEdited = true
                                forceUpdate = it
                            },
                            modifier = Modifier.testTag("admin_update_force_switch")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = versionName,
                            onValueChange = {
                                userEdited = true
                                versionName = AppUpdatePolicy.normalizeDigits(it)
                            },
                            label = { Text("الإصدار (مثال: $suggestedNextName)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_update_version_name")
                        )
                        OutlinedTextField(
                            value = versionCodeStr,
                            onValueChange = {
                                userEdited = true
                                versionCodeStr = AppUpdatePolicy.normalizeDigits(it).filter { c -> c.isDigit() }
                            },
                            label = { Text("الكود (مثال: $suggestedNextCode)") },
                            singleLine = true,
                            modifier = Modifier
                                .width(130.dp)
                                .testTag("admin_update_version_code")
                        )
                    }

                    TextButton(
                        onClick = {
                            userEdited = true
                            versionName = suggestedNextName
                            versionCodeStr = suggestedNextCode
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ضبط تلقائي للإصدار الأعلى: v$suggestedNextName (كود $suggestedNextCode)")
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { userEdited = true; title = it },
                        label = { Text("عنوان رسالة التحديث") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = message,
                        onValueChange = { userEdited = true; message = it },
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
                        onValueChange = { userEdited = true; primaryUrl = it },
                        label = { Text("الرابط الرئيسي (زر «تحديث الآن»)") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_update_primary_url")
                    )

                    OutlinedTextField(
                        value = galaxyUrl,
                        onValueChange = { userEdited = true; galaxyUrl = it },
                        label = { Text("رابط متجر سامسونج Galaxy Store") },
                        placeholder = { Text("https://galaxystore.samsung.com/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uptodownUrl,
                        onValueChange = { userEdited = true; uptodownUrl = it },
                        label = { Text("رابط متجر Uptodown") },
                        placeholder = { Text("https://...en.uptodown.com/android") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = appGalleryUrl,
                        onValueChange = { userEdited = true; appGalleryUrl = it },
                        label = { Text("رابط متجر هواوي AppGallery") },
                        placeholder = { Text("https://appgallery.huawei.com/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = directApkUrl,
                        onValueChange = { userEdited = true; directApkUrl = it },
                        label = { Text("رابط تحميل APK مباشر (اختياري)") },
                        placeholder = { Text("https://.../sohba.apk") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val draft = buildDraft()
                    val willTriggerOnCurrent = draft.isUpdateRequired(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)
                    val hasAnyLink = draft.availableStoreLinks().isNotEmpty()

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            !enabled -> MaterialTheme.colorScheme.surfaceContainerHigh
                            willTriggerOnCurrent && hasAnyLink -> MosqueEmerald.copy(alpha = 0.14f)
                            else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                !enabled -> "المفتاح مغلق حالياً: لن تظهر شاشة التحديث للمستخدمين عند النشر."
                                !willTriggerOnCurrent -> "تنبيه مهم: الإصدار (${draft.latestVersionName} / كود ${draft.latestVersionCode}) ليس أكبر من النسخة الحالية (v${BuildConfig.VERSION_NAME} / كود ${BuildConfig.VERSION_CODE}) — ارفع الرقم أو الكود عشان تظهر الشاشة للناس!"
                                !hasAnyLink -> "تنبيه: فعّلت نافذة التحديث بدون وضع رابط متجر أو تحميل صحيح."
                                else -> "جاهز ✓ ستظهر شاشة التحديث فوراً لكل من يستخدم v${BuildConfig.VERSION_NAME} (كود ${BuildConfig.VERSION_CODE}) أو أقدم."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                                willTriggerOnCurrent && hasAnyLink -> MosqueEmerald
                                else -> MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    saveStatus?.let { (ok, msg) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (ok) MosqueEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth().testTag("admin_update_save_status")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (ok) MosqueEmerald else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ok) MosqueEmerald else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            userEdited = false
                            initializedFromCloud = true
                            cloudVm?.adminSaveUpdatePolicy(draft)
                        },
                        enabled = isLiveCloudAdmin && cloudVm != null && !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("admin_update_publish_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("جارٍ النشر لكل الهواتف...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("نشر إعدادات التحديث لكل المستخدمين فوراً", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                onPreview(draft.copy(enabled = true))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("admin_update_preview_button")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("معاينة")
                        }
                        if (currentPolicy.enabled || enabled) {
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    enabled = false
                                    userEdited = false
                                    initializedFromCloud = true
                                    cloudVm?.adminSaveUpdatePolicy(draft.copy(enabled = false))
                                },
                                enabled = isLiveCloudAdmin && cloudVm != null && !isSaving,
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
    }
}
