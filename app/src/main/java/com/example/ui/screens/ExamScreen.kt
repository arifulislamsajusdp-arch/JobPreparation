package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import com.example.data.local.Difficulty
import com.example.data.local.NetTopic
import com.example.data.local.QuestionEntity
import com.example.data.local.QuestionType
import com.example.domain.SkillLevelCalculator
import com.example.domain.StudentSkillLevel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.viewmodel.ExamMode
import com.example.ui.viewmodel.ExamStage
import com.example.ui.viewmodel.ExamUiState
import java.util.Locale

@Composable
fun ExamScreen(
    displayName: String,
    studentLevel: StudentSkillLevel,
    examState: ExamUiState,
    unseenCountForConfig: Int,
    attemptedTotalCount: Int,
    onUpdateConfig: (String?, String?, ExamMode?, Int?, Int?) -> Unit,
    onStartExam: () -> Unit,
    onSelectAnswer: (String, Int) -> Unit,
    onUpdateWrittenAnswer: (String, String) -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onSubmitExam: () -> Unit,
    onToggleResultOutcome: (String, Boolean) -> Unit,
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
                ExamStage.SETUP -> ExamSetupView(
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
                ExamStage.RESULT -> ExamResultView(
                    displayName = displayName,
                    studentLevel = studentLevel,
                    state = examState,
                    onToggleOutcome = onToggleResultOutcome,
                    onRetakeExam = onResetExam,
                    onOpenProgressReport = onOpenProgressReport
                )
            }
        }
    }
}

private fun isMcqModeForQuestion(state: ExamUiState, q: QuestionEntity): Boolean {
    return state.configExamMode == ExamMode.MCQ ||
        (state.configExamMode == ExamMode.MIXED && QuestionType.fromKey(q.questionType) == QuestionType.MCQ)
}

@Composable
private fun ExamSetupView(
    state: ExamUiState,
    unseenCountForConfig: Int,
    attemptedTotalCount: Int,
    onUpdateConfig: (String?, String?, ExamMode?, Int?, Int?) -> Unit,
    onStartExam: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = "টাইমড এক্সাম",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "টাইমড নেটওয়ার্কিং এক্সাম",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "MCQ, লিখিত ও ভাইভা — এক্সাম শেষে উত্তর, ব্যাখ্যা ও রেজাল্ট শীট পান",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 1. Exam Mode Selector
                    Text("১. পরীক্ষার ধরন (Exam Mode)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExamMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.configExamMode == mode,
                                onClick = { onUpdateConfig(null, null, mode, null, null) },
                                label = { Text(mode.labelBn) },
                                modifier = Modifier.testTag("exam_mode_${mode.key.lowercase()}")
                            )
                        }
                    }

                    // 2. Topic Selector
                    Text("২. টপিক নির্বাচন করুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.configTopic == "ALL",
                            onClick = { onUpdateConfig("ALL", null, null, null, null) },
                            label = { Text("সব টপিক (মিক্সড)") }
                        )
                        NetTopic.entries.forEach { topic ->
                            FilterChip(
                                selected = state.configTopic == topic.key,
                                onClick = { onUpdateConfig(topic.key, null, null, null, null) },
                                label = { Text(topic.shortEn) }
                            )
                        }
                    }

                    // 3. Difficulty Selector
                    Text("৩. প্রশ্নের মান (Difficulty)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.configDifficulty == "ALL",
                            onClick = { onUpdateConfig(null, "ALL", null, null, null) },
                            label = { Text("সব মান") }
                        )
                        Difficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = state.configDifficulty == diff.key,
                                onClick = { onUpdateConfig(null, diff.key, null, null, null) },
                                label = { Text(diff.labelBn) }
                            )
                        }
                    }

                    // 4. Question Count
                    Text("৪. প্রশ্নের সংখ্যা", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 20).forEach { count ->
                            FilterChip(
                                selected = state.configQuestionCount == count,
                                onClick = { onUpdateConfig(null, null, null, count, null) },
                                label = { Text("$count প্রশ্ন") }
                            )
                        }
                    }

                    // 5. Time Limit
                    Text("৫. সময়সীমা (মিনিট)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 25).forEach { mins ->
                            FilterChip(
                                selected = state.configDurationMinutes == mins,
                                onClick = { onUpdateConfig(null, null, null, null, mins) },
                                label = { Text("$mins মিনিট") }
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exam_unseen_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "এই ফিল্টারে বাকি নতুন প্রশ্ন: ${unseenCountForConfig}টি • মোট দেওয়া হয়েছে: ${attemptedTotalCount}টি",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = if (unseenCountForConfig < state.configQuestionCount) {
                                    "বাকি প্রশ্ন কম থাকায় প্রয়োজনীয় ${state.configQuestionCount - unseenCountForConfig}টি নতুন প্রশ্ন স্বয়ংক্রিয়ভাবে তৈরি করা হবে — একই প্রশ্ন পুনরাবৃত্তি হবে না।"
                                } else {
                                    "একবার দেওয়া প্রশ্ন আর পুনরাবৃত্তি হবে না; সব প্রশ্ন শেষ হলে স্বয়ংক্রিয়ভাবে নতুন প্রশ্ন তৈরি হবে।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }

                    state.errorMessageBn?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = onStartExam,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_timed_exam_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("এক্সাম শুরু করুন", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamRunningView(
    state: ExamUiState,
    onSelectAnswer: (String, Int) -> Unit,
    onUpdateWrittenAnswer: (String, String) -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onSubmitExam: () -> Unit,
    onAbortExam: () -> Unit
) {
    var showExitDialog by remember { mutableStateOf(false) }
    BackHandler { showExitDialog = true }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("এক্সাম থেকে বের হবেন?") },
            text = { Text("এখন বের হয়ে গেলে চলমান এক্সামের উত্তর সংরক্ষিত হবে না।") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onAbortExam()
                }) {
                    Text("বের হোন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("এক্সাম চালিয়ে যান")
                }
            }
        )
    }

    val currentQuestion = state.questions.getOrNull(state.currentIndex) ?: return
    val isMcq = isMcqModeForQuestion(state, currentQuestion)
    val options = currentQuestion.optionsList()
    val selectedOption = state.selectedAnswers[currentQuestion.id]
    val writtenText = state.writtenAnswers[currentQuestion.id].orEmpty()

    val mins = state.remainingSeconds / 60
    val secs = state.remainingSeconds % 60
    val timerText = String.format(Locale.US, "%02d:%02d", mins, secs)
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
        // Timer & Progress Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "প্রশ্ন ${state.currentIndex + 1} / ${state.questions.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "উত্তর লুকানো",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "উত্তর লুকানো — সাবমিট শেষে মিলিয়ে দেখবেন",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = timerColor.copy(alpha = 0.14f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "বাকি সময়",
                        tint = timerColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoCodeFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = timerColor,
                        modifier = Modifier.testTag("exam_timer_text")
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { (state.currentIndex + 1).toFloat() / state.questions.size.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )

        if (state.autoGeneratedCount > 0) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auto_generated_exam_chip")
            ) {
                Text(
                    text = "নতুন প্রশ্ন তৈরি: এই এক্সামে ${state.autoGeneratedCount}টি স্বয়ংক্রিয়ভাবে তৈরি নতুন প্রশ্ন যুক্ত হয়েছে",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Question Navigator Dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            state.questions.forEachIndexed { idx, q ->
                val answered = state.selectedAnswers.containsKey(q.id) ||
                    !state.writtenAnswers[q.id].isNullOrBlank()
                val active = idx == state.currentIndex
                Surface(
                    shape = CircleShape,
                    color = when {
                        active -> MaterialTheme.colorScheme.primary
                        answered -> EmeraldSuccess.copy(alpha = 0.22f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onGoToQuestion(idx) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Question & Answer Input Area (NO answer or explanation shown!)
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
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = NetTopic.fromKey(currentQuestion.topic).shortEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = if (isMcq) "MCQ কুইজ" else QuestionType.fromKey(currentQuestion.questionType).labelBn,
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
                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                item {
                    val isViva = QuestionType.fromKey(currentQuestion.questionType) == QuestionType.VIVA ||
                        state.configExamMode == ExamMode.VIVA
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
                                        "ভাইভার উত্তর মনে মনে বা সংক্ষেপে লিখুন"
                                    } else {
                                        "আপনার লিখিত উত্তর / সমাধান লিখুন"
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
                                        if (isViva) {
                                            "মূল পয়েন্ট বা কীওয়ার্ড এখানে নোট করুন (সাবমিট করার পর আসল উত্তর মিলিয়ে নেবেন)..."
                                        } else {
                                            "বিস্তারিত উত্তর, ফর্মুলা বা হিসাব এখানে লিখুন..."
                                        }
                                    )
                                },
                                minLines = 4,
                                maxLines = 8,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("exam_written_input")
                            )
                            Text(
                                text = "নোট: পরীক্ষার সময় সঠিক উত্তর ও ব্যাখ্যা লুকানো থাকবে। সাবমিট করার পর রেজাল্ট শীটে উত্তর মিলিয়ে নিতে পারবেন।",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { onGoToQuestion(state.currentIndex - 1) },
                enabled = state.currentIndex > 0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("পূর্ববর্তী")
            }

            if (state.currentIndex < state.questions.size - 1) {
                Button(
                    onClick = { onGoToQuestion(state.currentIndex + 1) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("পরবর্তী")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            } else {
                Button(
                    onClick = onSubmitExam,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("submit_exam_button")
                ) {
                    Text("সাবমিট করুন", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ExamResultView(
    displayName: String,
    studentLevel: StudentSkillLevel,
    state: ExamUiState,
    onToggleOutcome: (String, Boolean) -> Unit,
    onRetakeExam: () -> Unit,
    onOpenProgressReport: () -> Unit
) {
    val examLevel = SkillLevelCalculator.fromScore(state.scorePercent, 1)
    val gradeText = SkillLevelCalculator.gradeLabel(state.scorePercent)
    val minsUsed = state.elapsedSeconds / 60
    val secsUsed = state.elapsedSeconds % 60
    val timeUsedStr = String.format(Locale.US, "%d মি. %02d সে.", minsUsed, secsUsed)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Formal Result Sheet Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exam_result_sheet_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "অফিসিয়াল রেজাল্ট শীট",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "রেজাল্ট",
                            tint = if (state.scorePercent >= 60) EmeraldSuccess else AmberWarning,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${state.scorePercent}%",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "গ্রেড: $gradeText",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "সঠিক: ${state.correctCount} / ${state.questions.size}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${state.configExamMode.shortBn} • সময়: $timeUsedStr",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Student Level Badge + Progress
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "এই পরীক্ষায় পারফরম্যান্স: Level ${examLevel.levelNumber} (${examLevel.titleBn})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "সামগ্রিক প্রোফাইল লেভেল: Level ${studentLevel.levelNumber} — ${studentLevel.titleBn}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LinearProgressIndicator(
                                progress = { studentLevel.progressToNext },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                            Text(
                                text = studentLevel.nextLevelHintBn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldSuccess.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attempted_saved_notice")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "সংরক্ষিত",
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = buildString {
                                    append("সব প্রশ্ন 'দেওয়া হয়েছে' হিসেবে সংরক্ষিত হয়েছে — ভবিষ্যতে এগুলো আর আসবে না।")
                                    if (state.autoGeneratedCount > 0) {
                                        append(" (${state.autoGeneratedCount}টি নতুন তৈরি প্রশ্ন প্রশ্নব্যাংকে যুক্ত হয়েছে)")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRetakeExam,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("retake_exam_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("নতুন এক্সাম")
                        }
                        Button(
                            onClick = onOpenProgressReport,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("view_report_after_exam_button")
                        ) {
                            Text("বিস্তারিত চার্ট")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "প্রশ্ন-ভিত্তিক উত্তর মিলানো ও বিস্তারিত ব্যাখ্যা",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        itemsIndexed(state.questions) { idx, q ->
            val isMcq = isMcqModeForQuestion(state, q)
            val options = q.optionsList()
            val chosenIdx = state.selectedAnswers[q.id]
            val writtenAnswer = state.writtenAnswers[q.id].orEmpty()
            val isCorrect = state.questionOutcomes[q.id] == true

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                            contentDescription = if (isCorrect) "সঠিক" else "ভুল বা চর্চা প্রয়োজন",
                            tint = if (isCorrect) EmeraldSuccess else CrimsonError,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${idx + 1}. ${q.questionBn}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isMcq) {
                        val chosenText = chosenIdx?.let { options.getOrNull(it) } ?: "উত্তর দেওয়া হয়নি"
                        val correctText = options.getOrNull(q.correctOptionIndex) ?: q.answerBn
                        Text(
                            text = "আপনার উত্তর: $chosenText",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCorrect) EmeraldSuccess else CrimsonError
                        )
                        if (!isCorrect) {
                            Text(
                                text = "সঠিক উত্তর: $correctText",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            text = "আপনার লিখিত উত্তর: ${writtenAnswer.ifBlank { "কোনো লেখা যোগ করা হয়নি" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCorrect) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "আদর্শ উত্তর: ${q.answerBn}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            if (q.explanationBn.isNotBlank()) {
                                Text(
                                    text = "ব্যাখ্যা: ${q.explanationBn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (q.englishFormulaOrCli.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = q.englishFormulaOrCli,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoCodeFamily),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    if (!isMcq) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "সেল্ফ-চেক:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilterChip(
                                selected = isCorrect,
                                onClick = { onToggleOutcome(q.id, true) },
                                label = { Text("সঠিক হয়েছে") },
                                modifier = Modifier.testTag("self_check_correct_${q.id}")
                            )
                            FilterChip(
                                selected = !isCorrect,
                                onClick = { onToggleOutcome(q.id, false) },
                                label = { Text("আবার চর্চা") },
                                modifier = Modifier.testTag("self_check_practice_${q.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}
