package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.QuestionEntity
import com.example.domain.SkillLevelCalculator
import com.example.domain.StudentSkillLevel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.tr
import com.example.ui.viewmodel.ExamUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun ExamResultSection(
    displayName: String,
    studentLevel: StudentSkillLevel,
    state: ExamUiState,
    readIds: Set<String>,
    isOnline: Boolean = true,
    pendingSyncCount: Int = 0,
    onToggleOutcome: (String, Boolean) -> Unit,
    onGradeWithAi: (QuestionEntity) -> Unit,
    onRegradeAllWithAi: () -> Unit = {},
    onToggleRead: (QuestionEntity) -> Unit,
    onRetakeExam: () -> Unit,
    onOpenProgressReport: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val examLevel = SkillLevelCalculator.fromScore(state.scorePercent, 1)
    val gradeText = SkillLevelCalculator.gradeLabel(state.scorePercent, lang)
    val minsUsed = state.elapsedSeconds / 60
    val secsUsed = state.elapsedSeconds % 60
    val timeUsedStr = tr(
        String.format(Locale.US, "%d মি. %02d সে.", minsUsed, secsUsed),
        String.format(Locale.US, "%dm %02ds", minsUsed, secsUsed)
    )
    val numFormatter = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val hasPendingAiQuestions = remember(state.reviewItems, state.writtenAnswers, state.writtenGrades) {
        state.reviewItems.any { entry ->
            !entry.isMcq &&
                state.writtenAnswers[entry.question.id].orEmpty().trim().length >= 3 &&
                state.writtenGrades[entry.question.id]?.gradedByAi != true
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
                                text = tr("অফিসিয়াল রেজাল্ট শীট", "Official Result Sheet"),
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
                            contentDescription = tr("রেজাল্ট", "Result"),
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
                                text = tr("গ্রেড: $gradeText", "Grade: $gradeText"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = tr(
                                    "সঠিক: ${numFormatter.format(state.correctCount)} / ${numFormatter.format(state.totalQuestionCount)}",
                                    "Correct: ${numFormatter.format(state.correctCount)} / ${numFormatter.format(state.totalQuestionCount)}"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (state.writtenMarksPossible > 0) {
                                Text(
                                    text = tr(
                                        "লিখিত/ভাইভা নম্বর: ${state.writtenMarksEarned} / ${state.writtenMarksPossible}",
                                        "Written/Viva Marks: ${state.writtenMarksEarned} / ${state.writtenMarksPossible}"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = tr(
                                    "${state.configExamMode.short(lang)} • সময়: $timeUsedStr",
                                    "${state.configExamMode.short(lang)} • Time: $timeUsedStr"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (state.isAiGradingInProgress || !state.aiStatusMessage.isNullOrBlank() || hasPendingAiQuestions) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_grading_status_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (state.isAiGradingInProgress) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = state.aiStatusMessage ?: if (isOnline) {
                                            tr(
                                                "লিখিত/ভাইভা উত্তরগুলো ১-ট্যাপে AI দিয়ে মূল্যায়ন করতে পারেন।",
                                                "Grade your written/viva answers with AI in one tap."
                                            )
                                        } else {
                                            tr(
                                                "অফলাইন স্কোরিং সম্পন্ন। অনলাইন হলে ১-ট্যাপে AI মূল্যায়ন করতে পারবেন।",
                                                "Offline scoring complete. One-tap AI re-grade is available once online."
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }

                                if (!state.isAiGradingInProgress && hasPendingAiQuestions) {
                                    Button(
                                        onClick = onRegradeAllWithAi,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("regrade_all_ai_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isOnline) {
                                                tr("১-ট্যাপে সব উত্তর AI দিয়ে মূল্যায়ন", "One-Tap AI Re-grade All")
                                            } else {
                                                tr("অনলাইন হলে AI মূল্যায়ন (অফলাইন)", "AI Re-grade (Currently Offline)")
                                            },
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tr(
                                    "এই পরীক্ষায় পারফরম্যান্স: Level ${examLevel.levelNumber} (${examLevel.title(lang)})",
                                    "Exam Performance: Level ${examLevel.levelNumber} (${examLevel.title(lang)})"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "সামগ্রিক প্রোফাইল লেভেল: Level ${studentLevel.levelNumber} — ${studentLevel.title(lang)}",
                                    "Overall Profile: Level ${studentLevel.levelNumber} — ${studentLevel.title(lang)}"
                                ),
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
                                text = studentLevel.nextLevelHint(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isOnline) EmeraldSuccess.copy(alpha = 0.14f) else AmberWarning.copy(alpha = 0.16f),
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
                                contentDescription = null,
                                tint = if (isOnline) EmeraldSuccess else AmberWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    state.totalQuestionCount > state.reviewItems.size -> tr(
                                        "উত্তর দেওয়া প্রশ্ন ও প্রথম নমুনা মিলিয়ে ${state.reviewItems.size}টি রিভিউ কার্ড দেখানো হচ্ছে।",
                                        "Showing ${state.reviewItems.size} answered & sample review cards out of ${numFormatter.format(state.totalQuestionCount)} questions."
                                    )
                                    !isOnline || pendingSyncCount > 0 -> tr(
                                        "অফলাইনে ফলাফল লোকাল ডেটাবেসে সেভ হয়েছে — অনলাইন হলে জিমেইল প্রোফাইলে সিঙ্ক হবে।",
                                        "Results saved locally offline — will auto-sync to your Gmail profile when online."
                                    )
                                    else -> tr(
                                        "ফলাফল আপনার জিমেইল প্রোফাইলে সংরক্ষিত হয়েছে।",
                                        "Results saved privately to your Gmail profile."
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOnline) EmeraldSuccess else AmberWarning,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                            Text(tr("নতুন এক্সাম", "New Exam"))
                        }
                        Button(
                            onClick = onOpenProgressReport,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("view_report_after_exam_button")
                        ) {
                            Text(tr("বিস্তারিত চার্ট", "Detailed Chart"))
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = tr("প্রশ্ন-ভিত্তিক উত্তর মিলানো ও নম্বর", "Question-by-Question Review & Marks"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(state.reviewItems, key = { it.question.id }) { entry ->
            val q = entry.question
            val options = q.optionsList()
            val chosenIdx = state.selectedAnswers[q.id]
            val writtenAnswer = state.writtenAnswers[q.id].orEmpty()
            val grade = state.writtenGrades[q.id]
            val isCorrect = state.questionOutcomes[q.id] == true
            val safeId = q.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            val isRead = q.id in readIds || safeId in readIds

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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                                contentDescription = if (isCorrect) tr("সঠিক", "Correct") else tr("ভুল", "Incorrect"),
                                tint = if (isCorrect) EmeraldSuccess else CrimsonError,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Text(
                                text = "${entry.index + 1}. ${q.questionBn}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (!entry.isMcq && grade != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (grade.isCorrect) EmeraldSuccess.copy(alpha = 0.16f) else AmberWarning.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = if (grade.gradedByAi) {
                                        "AI: ${grade.scoreOutOf10}/10"
                                    } else {
                                        tr("অফলাইন: ${grade.scoreOutOf10}/10", "Offline: ${grade.scoreOutOf10}/10")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (grade.isCorrect) EmeraldSuccess else AmberWarning,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (entry.isMcq) {
                        val chosenText = chosenIdx?.let { options.getOrNull(it) } ?: tr("উত্তর দেওয়া হয়নি", "Not answered")
                        val correctText = options.getOrNull(q.correctOptionIndex) ?: q.answerBn
                        Text(
                            text = tr("আপনার উত্তর: $chosenText", "Your answer: $chosenText"),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCorrect) EmeraldSuccess else CrimsonError
                        )
                        if (!isCorrect) {
                            Text(
                                text = tr("সঠিক উত্তর: $correctText", "Correct answer: $correctText"),
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            text = tr(
                                "আপনার লিখিত উত্তর: ${writtenAnswer.ifBlank { "কোনো লেখা যোগ করা হয়নি" }}",
                                "Your answer: ${writtenAnswer.ifBlank { "No answer written" }}"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCorrect) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (grade != null) {
                            Text(
                                text = grade.aiErrorMessage ?: grade.feedbackBn,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (grade.gradedByAi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                        }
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
                                text = tr("আদর্শ উত্তর: ${q.answerBn}", "Model answer: ${q.answerBn}"),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            if (q.explanationBn.isNotBlank()) {
                                Text(
                                    text = tr("ব্যাখ্যা: ${q.explanationBn}", "Explanation: ${q.explanationBn}"),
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!entry.isMcq) {
                            FilterChip(
                                selected = isCorrect,
                                onClick = { onToggleOutcome(q.id, true) },
                                label = { Text(tr("সঠিক", "Correct")) },
                                modifier = Modifier.testTag("self_check_correct_${q.id}")
                            )
                            if (writtenAnswer.trim().length >= 3 && grade?.gradedByAi != true) {
                                FilterChip(
                                    selected = false,
                                    enabled = grade?.isAiPending != true,
                                    onClick = { onGradeWithAi(q) },
                                    leadingIcon = {
                                        if (grade?.isAiPending == true) {
                                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                        }
                                    },
                                    label = { Text(tr("AI মূল্যায়ন", "AI Grade")) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        FilterChip(
                            selected = isRead,
                            onClick = { onToggleRead(q) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldSuccess.copy(alpha = 0.18f),
                                selectedLabelColor = EmeraldSuccess,
                                selectedLeadingIconColor = EmeraldSuccess
                            ),
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isRead) Icons.Rounded.DoneAll else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text(if (isRead) tr("পড়া হয়েছে ✓", "Read ✓") else tr("পড়া হয়েছে", "Mark Read")) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }
        }
    }
}
