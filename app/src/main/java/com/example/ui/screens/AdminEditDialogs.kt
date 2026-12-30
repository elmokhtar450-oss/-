package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun EditQuizMetadataDialog(
    dialogTitle: String,
    initialTitle: String,
    initialCategory: String,
    initialRewardXp: Int,
    initialSecondsPerQuestion: Int,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, rewardXp: Int, secondsPerQuestion: Int) -> Unit
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var rewardStr by remember(initialRewardXp) { mutableStateOf(initialRewardXp.toString()) }
    var secondsStr by remember(initialSecondsPerQuestion) { mutableStateOf(initialSecondsPerQuestion.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Rounded.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = {
            Text(dialogTitle, fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان المسابقة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_quiz_title_input")
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("التصنيف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_quiz_category_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rewardStr,
                        onValueChange = { rewardStr = it.filter { c -> c.isDigit() } },
                        label = { Text("النقاط") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("edit_quiz_xp_input")
                    )
                    OutlinedTextField(
                        value = secondsStr,
                        onValueChange = { secondsStr = it.filter { c -> c.isDigit() } },
                        label = { Text("ث/سؤال") },
                        singleLine = true,
                        modifier = Modifier.width(100.dp).testTag("edit_quiz_seconds_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeXp = (rewardStr.toIntOrNull() ?: initialRewardXp).coerceIn(1, 5000)
                    val safeSec = (secondsStr.toIntOrNull() ?: initialSecondsPerQuestion).coerceIn(5, 300)
                    onSave(title.trim(), category.trim().ifBlank { "مسابقة دينية" }, safeXp, safeSec)
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp).testTag("edit_quiz_save_btn")
            ) {
                Text("حفظ التعديل", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun EditDailyProgramPostDialog(
    dialogTitle: String,
    typeKey: String,
    initialTitle: String,
    initialContent: String,
    initialSecondary: String,
    initialOptions: List<String>,
    initialCorrectIndex: Int,
    initialTargetCount: Int = 33,
    showTargetCount: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        content: String,
        secondary: String,
        options: List<String>,
        correctIndex: Int,
        targetCount: Int
    ) -> Unit
) {
    val isQuestion = typeKey == "quiz_religion" || typeKey == "quiz_general"
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var content by remember(initialContent) { mutableStateOf(initialContent) }
    var secondary by remember(initialSecondary) { mutableStateOf(initialSecondary) }
    var optA by remember(initialOptions) { mutableStateOf(initialOptions.getOrElse(0) { "" }) }
    var optB by remember(initialOptions) { mutableStateOf(initialOptions.getOrElse(1) { "" }) }
    var optC by remember(initialOptions) { mutableStateOf(initialOptions.getOrElse(2) { "" }) }
    var optD by remember(initialOptions) { mutableStateOf(initialOptions.getOrElse(3) { "" }) }
    var correctIdx by remember(initialCorrectIndex) {
        mutableIntStateOf(initialCorrectIndex.coerceIn(0, 3))
    }
    var targetStr by remember(initialTargetCount) { mutableStateOf(initialTargetCount.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Rounded.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = {
            Text(dialogTitle, fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (typeKey == "allah_name") "اسم الله" else "العنوان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_post_title_input")
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(if (isQuestion) "نص السؤال" else "المحتوى الرئيسي") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("edit_post_content_input")
                )
                OutlinedTextField(
                    value = secondary,
                    onValueChange = { secondary = it },
                    label = { Text(if (isQuestion) "شرح الإجابة" else "المصدر / الدعاء / الفضل") },
                    minLines = 1,
                    modifier = Modifier.fillMaxWidth().testTag("edit_post_secondary_input")
                )
                if (isQuestion) {
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("الخيار ١") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("الخيار ٢") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("الخيار ٣ (اختياري)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("الخيار ٤ (اختياري)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (0..3).forEach { i ->
                            FilterChip(
                                selected = correctIdx == i,
                                onClick = { correctIdx = i },
                                label = { Text("${i + 1}") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                if (showTargetCount) {
                    OutlinedTextField(
                        value = targetStr,
                        onValueChange = { targetStr = it.filter { c -> c.isDigit() } },
                        label = { Text("العدد المطلوب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val opts = if (isQuestion) listOf(optA, optB, optC, optD).map { it.trim() }.filter { it.isNotEmpty() } else emptyList()
                    val safeCorrect = if (isQuestion) correctIdx.coerceIn(0, (opts.size - 1).coerceAtLeast(0)) else -1
                    onSave(
                        title.trim(),
                        content.trim(),
                        secondary.trim(),
                        opts,
                        safeCorrect,
                        (targetStr.toIntOrNull() ?: initialTargetCount).coerceIn(1, 1000)
                    )
                },
                enabled = title.isNotBlank() && content.isNotBlank() && (!isQuestion || (optA.isNotBlank() && optB.isNotBlank())),
                modifier = Modifier.heightIn(min = 48.dp).testTag("edit_post_save_btn")
            ) {
                Text("حفظ التعديل", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إلغاء")
            }
        }
    )
}
