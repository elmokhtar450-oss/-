package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QuizEntity
import com.example.data.local.QuizQuestionEntity
import com.example.ui.SohbaViewModel
import com.example.ui.components.GlobalRefreshContainer
import com.example.ui.components.GlobalRefreshIconButton
import com.example.ui.components.ProgressRing
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.MissedAmber
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.StreakGold
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizPlayScreen(
    vm: SohbaViewModel,
    quiz: QuizEntity,
    questions: List<QuizQuestionEntity>,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)
    val isRefreshing by vm.isRefreshing.collectAsState()

    var qIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember(qIndex) { mutableStateOf<Int?>(null) }
    var locked by remember(qIndex) { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var timeLeft by remember(qIndex) { mutableIntStateOf(quiz.durationSecondsPerQuestion) }
    var finished by remember { mutableStateOf(false) }
    var earnedXp by remember { mutableIntStateOf(0) }

    val currentQ = questions.getOrNull(qIndex)

    LaunchedEffect(qIndex, locked, finished) {
        if (locked || finished || currentQ == null) return@LaunchedEffect
        while (timeLeft > 0) {
            delay(1000L)
            timeLeft -= 1
        }
        locked = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(quiz.title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "خروج من المسابقة")
                    }
                },
                actions = {
                    GlobalRefreshIconButton(
                        isRefreshing = isRefreshing,
                        onRefresh = { vm.refreshAppData() },
                        testTag = "quiz_refresh_button"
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
        if (finished || currentQ == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = StreakGold, modifier = Modifier.size(84.dp))
                Spacer(Modifier.height(16.dp))
                Text("أحسنت! انتهت المسابقة", fontFamily = AmiriFontFamily, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("النتيجة: $score من ${questions.size}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text("حصلت على +$earnedXp نقطة أُضيفت لترتيبك", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(28.dp))
                Button(onClick = onExit, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("العودة إلى المسابقات")
                }
            }
        } else {
            val options = listOf(currentQ.optionA, currentQ.optionB, currentQ.optionC, currentQ.optionD)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "السؤال ${qIndex + 1} من ${questions.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        ProgressRing(
                            progress = timeLeft / quiz.durationSecondsPerQuestion.toFloat().coerceAtLeast(1f),
                            size = 54.dp,
                            strokeWidth = 6.dp,
                            indicatorColor = if (timeLeft <= 5) MissedAmber else MaterialTheme.colorScheme.primary
                        ) {
                            Text("$timeLeft", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = currentQ.questionText,
                            fontFamily = AmiriFontFamily,
                            fontSize = 24.sp,
                            lineHeight = 40.sp,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth().padding(22.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        options.forEachIndexed { idx, optText ->
                            val isSelected = selectedOption == idx
                            val isCorrect = idx == currentQ.correctIndex
                            val bg = when {
                                locked && isCorrect -> MosqueEmerald.copy(alpha = 0.2f)
                                locked && isSelected && !isCorrect -> MissedAmber.copy(alpha = 0.2f)
                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLowest
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = bg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(enabled = !locked) {
                                        selectedOption = idx
                                        locked = true
                                        if (idx == currentQ.correctIndex) score += 1
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(optText, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    if (locked && isCorrect) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MosqueEmerald)
                                    } else if (locked && isSelected && !isCorrect) {
                                        Icon(Icons.Rounded.Cancel, contentDescription = null, tint = MissedAmber)
                                    }
                                }
                            }
                        }
                    }

                    if (locked && currentQ.explanation.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "الإجابة والتوضيح: ${currentQ.explanation}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (qIndex < questions.lastIndex) {
                            qIndex += 1
                        } else {
                            vm.finishQuiz(quiz, score, questions.size) { xp ->
                                earnedXp = xp
                                finished = true
                            }
                        }
                    },
                    enabled = locked,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) {
                    Text(if (qIndex < questions.lastIndex) "السؤال التالي" else "عرض النتيجة")
                }
            }
        }
        }
    }
}
