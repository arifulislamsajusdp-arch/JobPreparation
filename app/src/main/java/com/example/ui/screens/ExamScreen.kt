package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.NetTopic
import com.example.data.local.QuestionEntity
import com.example.data.local.QuestionType
import com.example.domain.StudentSkillLevel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.tr
import com.example.ui.viewmodel.ExamStage
import com.example.ui.viewmodel.ExamUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ExamScreen(
    displayName: String,
    studentLevel: StudentSkillLevel,
    examState: ExamUiState,
    unseenCountForConfig: Int,
    attemptedTotalCount: Int,
    readIds: Set<String> = emptySet(),
    isOnline: Boolean = true,
    pendingSyncCount: Int = 0,
    onUpdateConfig: (String?, String?, String?, Int?, Int?, Int?, Int?) -> Unit,
    onStartExam: () -> Unit,
    onSelectAnswer: (String, Int) -> Unit,
    onUpdateWrittenAnswer: (String, String) -> Unit,
    onGoToQuestion: (Long) -> Unit,
    onSubmitExam: () -> Unit,
    onToggleResultOutcome: (String, Boolean) -> Unit,
    onGradeWithAi: (QuestionEntity) -> Unit = {},
    onRegradeAllWithAi: () -> Unit = {},
    onToggleRead: (QuestionEntity) -> Unit = {},
    onResetExam: () -> Unit,
    onOpenProgressReport: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            when (examState.stage) {
                ExamStage.SETUP -> ExamSetupSection(
                    state = examState,
                    unseenCountForConfig = unseenCountForConfig,
                    attemptedTotalCount = attemptedTotalCount,
                    onUpdateConfig = onUpdateConfig,
                    onStartExam = onStartExam
                )
                ExamStage.RUNNING -> ExamRunningView(
                    state = examState,
                    onSelectAnswer = onSelectAnswer,
                    onUpdateWrittenAnswer = onUpdateWrittenAnswer,
                    onGoToQuestion = onGoToQuestion,
                    onSubmitExam = onSubmitExam,
                    onAbortExam = onResetExam
                )
                ExamStage.RESULT -> ExamResultSection(
                    displayName = displayName,
                    studentLevel = studentLevel,
                    state = examState,
                    readIds = readIds,
                    isOnline = isOnline,
                    pendingSyncCount = pendingSyncCount,
                    onToggleOutcome = onToggleResultOutcome,
                    onGradeWithAi = onGradeWithAi,
                    onRegradeAllWithAi = onRegradeAllWithAi,
                    onToggleRead = onToggleRead,
                    onRetakeExam = onResetExam,
                    onOpenProgressReport = onOpenProgressReport
                )
            }
        }
    }
}

@Composable
private fun ExamRunningView(
    state: ExamUiState,
    onSelectAnswer: (String, Int) -> Unit,
    onUpdateWrittenAnswer: (String, String) -> Unit,
    onGoToQuestion: (Long) -> Unit,
    onSubmitExam: () -> Unit,
    onAbortExam: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var showExitDialog by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var jumpInput by remember { mutableStateOf((state.currentIndex + 1).toString()) }
    val numFormatter = remember { NumberFormat.getIntegerInstance(Locale.US) }

    BackHandler { showExitDialog = true }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(tr("এক্সাম থেকে বের হবেন?", "Exit Exam?")) },
            text = {
                Text(
                    tr(
                        "এখন বের হয়ে গেলে চলমান এক্সামের উত্তর সংরক্ষিত হবে না।",
                        "If you exit now, your answers for the current exam will not be saved."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onAbortExam()
                }) {
                    Text(tr("বের হোন", "Exit"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(tr("এক্সাম চালিয়ে যান", "Continue"))
                }
            }
        )
    }

    if (showSubmitDialog) {
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text(tr("এক্সাম সাবমিট করবেন?", "Submit Exam?")) },
            text = {
                Text(
                    tr(
                        "আপনি ${numFormatter.format(state.answeredIndices.size)}টি প্রশ্নের উত্তর দিয়েছেন। এখন সাবমিট করলে উত্তর ও Hybrid AI মূল্যায়ন দেখানো হবে।",
                        "You answered ${numFormatter.format(state.answeredIndices.size)} questions. Submit now to reveal answers and run Hybrid AI grading?"
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    showSubmitDialog = false
                    onSubmitExam()
                }) {
                    Text(tr("সাবমিট করুন", "Submit Now"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) {
                    Text(tr("ফিরে যান", "Cancel"))
                }
            }
        )
    }

    if (showJumpDialog) {
        val deck = state.deck
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text(tr("সরাসরি প্রশ্নে যান", "Jump to Question")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = jumpInput,
                        onValueChange = { raw -> jumpInput = raw.filter { it.isDigit() }.take(10) },
                        label = { Text(tr("প্রশ্ন নম্বর (১ - ${numFormatter.format(state.totalQuestionCount)})", "Question # (1 - ${numFormatter.format(state.totalQuestionCount)})")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (deck != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (deck.mcqCount > 0) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        showJumpDialog = false
                                        onGoToQuestion(0L)
                                    },
                                    label = { Text("MCQ #1") }
                                )
                            }
                            if (deck.writtenCount > 0) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        showJumpDialog = false
                                        onGoToQuestion(deck.writtenStartIndex)
                                    },
                                    label = { Text(tr("Written শুরু (#${numFormatter.format(deck.writtenStartIndex + 1L)})", "Written (#${numFormatter.format(deck.writtenStartIndex + 1L)})")) }
                                )
                            }
                            if (deck.vivaCount > 0) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        showJumpDialog = false
                                        onGoToQuestion(deck.vivaStartIndex)
                                    },
                                    label = { Text(tr("Viva শুরু (#${numFormatter.format(deck.vivaStartIndex + 1L)})", "Viva (#${numFormatter.format(deck.vivaStartIndex + 1L)})")) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = (jumpInput.toLongOrNull() ?: 1L) - 1L
                    showJumpDialog = false
                    onGoToQuestion(target)
                }) {
                    Text(tr("যান", "Go"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text(tr("বাতিল", "Cancel"))
                }
            }
        )
    }

    val currentQuestion = state.currentQuestion ?: return
    val isMcq = state.currentIsMcq
    val options = currentQuestion.optionsList()
    val selectedOption = state.selectedAnswers[currentQuestion.id]
    val writtenText = state.writtenAnswers[currentQuestion.id].orEmpty()

    val hrs = state.remainingSeconds / 3600
    val mins = (state.remainingSeconds % 3600) / 60
    val secs = state.remainingSeconds % 60
    val timerText = if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
    val timerColor = when {
        state.remainingSeconds <= 60 -> CrimsonError
        state.remainingSeconds <= 180 -> AmberWarning
        else -> MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header: Question counter + Hidden Lock + Timer + Submit shortcut
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(
                        "প্রশ্ন ${numFormatter.format(state.currentIndex + 1)} / ${numFormatter.format(state.totalQuestionCount)}",
                        "Question ${numFormatter.format(state.currentIndex + 1)} / ${numFormatter.format(state.totalQuestionCount)}"
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = tr("উত্তর লুকানো", "Answers hidden"),
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = tr(
                            "উত্তর লুকানো — সাবমিট শেষে উত্তর দেখবেন",
                            "Answers hidden until submit"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            jumpInput = (state.currentIndex + 1).toString()
                            showJumpDialog = true
                        }
                        .testTag("exam_jump_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Numbers, contentDescription = tr("জাম্প", "Jump"), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(tr("জাম্প", "Jump"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = timerColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = timerText,
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoCodeFamily, fontWeight = FontWeight.Bold),
                            color = timerColor,
                            modifier = Modifier.testTag("exam_timer_text")
                        )
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { ((state.currentIndex + 1L).toDouble() / state.totalQuestionCount.coerceAtLeast(1L).toDouble()).toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )

        // Windowed Question Navigator (O(1) safe up to 6,000,000,000 questions offline!)
        val windowStart = (state.currentIndex - 6L).coerceAtLeast(0L)
        val windowEnd = (windowStart + 14L).coerceAtMost((state.totalQuestionCount - 1L).coerceAtLeast(0L))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (idx in windowStart..windowEnd) {
                val answered = idx in state.answeredIndices
                val active = idx == state.currentIndex
                Surface(
                    shape = CircleShape,
                    color = when {
                        active -> MaterialTheme.colorScheme.primary
                        answered -> EmeraldSuccess.copy(alpha = 0.22f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { onGoToQuestion(idx) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${idx + 1L}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Question + Inline Answer Area (ZERO answers or explanations revealed)
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    text = NetTopic.fromKey(currentQuestion.topic).shortEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                Text(
                                    text = if (isMcq) tr("MCQ কুইজ", "MCQ") else QuestionType.fromKey(currentQuestion.questionType).label(lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = currentQuestion.questionBn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (isMcq && options.isNotEmpty()) {
                itemsIndexed(options) { optIdx, optionText ->
                    val isSelected = selectedOption == optIdx
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectAnswer(currentQuestion.id, optIdx) }
                            .testTag("exam_option_$optIdx")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ('A' + optIdx).toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Text(text = optionText, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                item {
                    val isViva = QuestionType.fromKey(currentQuestion.questionType) == QuestionType.VIVA
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isViva) Icons.Rounded.RecordVoiceOver else Icons.Rounded.EditNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isViva) {
                                        tr("ভাইভার উত্তর নিচে লিখুন", "Write your Viva answer below")
                                    } else {
                                        tr("লিখিত উত্তর নিচে লিখুন", "Write your Written answer below")
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedTextField(
                                value = writtenText,
                                onValueChange = { onUpdateWrittenAnswer(currentQuestion.id, it) },
                                placeholder = {
                                    Text(
                                        tr(
                                            "আপনার উত্তর, সূত্র বা কীওয়ার্ড এখানে লিখুন — সাবমিট শেষে Hybrid AI ও কীওয়ার্ড মিলিয়ে নম্বর দেওয়া হবে...",
                                            "Type your answer here — after submit, Hybrid AI + keyword scoring will grade it..."
                                        )
                                    )
                                },
                                minLines = 5,
                                maxLines = 10,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("exam_written_input")
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls: Previous, Next, and direct Submit button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onGoToQuestion(state.currentIndex - 1L) },
                enabled = state.currentIndex > 0L,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(tr("আগে", "Prev"))
            }

            if (state.currentIndex < state.totalQuestionCount - 1L) {
                Button(
                    onClick = { onGoToQuestion(state.currentIndex + 1L) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(tr("পরবর্তী", "Next"))
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            Button(
                onClick = {
                    if (state.currentIndex >= state.totalQuestionCount - 1L) {
                        onSubmitExam()
                    } else {
                        showSubmitDialog = true
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                modifier = Modifier
                    .weight(1f)
                    .testTag("submit_exam_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(tr("সাবমিট", "Submit"), fontWeight = FontWeight.Bold)
            }
        }
    }
}
