package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NetTopic
import com.example.data.remote.ExamAttempt
import com.example.domain.StudentSkillLevel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.tr
import com.example.ui.viewmodel.ExamMode
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ProgressReportScreen(
    attemptsState: UiState<List<ExamAttempt>>,
    studentLevel: StudentSkillLevel,
    isOnline: Boolean = true,
    pendingSyncCount: Int = 0,
    onStartExamClick: () -> Unit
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
            when (attemptsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = attemptsState.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                is UiState.Success -> {
                    val attempts = attemptsState.data
                    if (attempts.isEmpty()) {
                        EmptyReportState(onStartExamClick = onStartExamClick)
                    } else {
                        ReportDashboardContent(
                            attempts = attempts,
                            studentLevel = studentLevel,
                            isOnline = isOnline,
                            pendingSyncCount = pendingSyncCount
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyReportState(onStartExamClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_state),
                contentDescription = tr("কোনো এক্সাম রিপোর্ট নেই", "No exam reports"),
                modifier = Modifier
                    .size(160.dp)
                    .clip(RoundedCornerShape(26.dp))
            )
            Text(
                text = tr("এখনো কোনো এক্সাম রিপোর্ট নেই", "No Exam Reports Yet"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(
                    "টাইমড এক্সাম দিলে এখানে আপনার বিস্তারিত স্কোর ট্রেন্ড ও টপিক-ভিত্তিক অ্যানালাইসিস চার্ট দেখাবে।",
                    "Take a timed exam to see your score trend and topic-wise mastery charts here."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onStartExamClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("empty_report_start_exam_button")
            ) {
                Text(tr("প্রথম এক্সাম দিন", "Take First Exam"))
            }
        }
    }
}

@Composable
private fun ReportDashboardContent(
    attempts: List<ExamAttempt>,
    studentLevel: StudentSkillLevel,
    isOnline: Boolean,
    pendingSyncCount: Int
) {
    val lang = LocalAppLanguage.current
    val totalExams = attempts.size
    val avgScore = attempts.map { it.scorePercent.toInt() }.average().toInt()
    val bestScore = attempts.maxOf { it.scorePercent.toInt() }
    val totalCorrect = attempts.sumOf { it.correctCount }
    val totalQuestions = attempts.sumOf { it.totalQuestions }

    // Aggregate topic mastery from all attempts
    val topicScoreSums = mutableMapOf<String, MutableList<Int>>()
    attempts.forEach { att ->
        att.topicBreakdown.forEach { (topic, pct) ->
            topicScoreSums.getOrPut(topic) { mutableListOf() }.add(pct.toInt())
        }
    }
    val topicMasteryList = topicScoreSums.map { (topic, list) ->
        topic to list.average().toInt()
    }.sortedByDescending { it.second }

    // Chronological last 10 attempts for trend line chart
    val trendPoints = attempts.take(10).reversed()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!isOnline || pendingSyncCount > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberWarning.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reports_sync_status_banner")
                ) {
                    Text(
                        text = if (!isOnline) {
                            tr(
                                "অফলাইন মোডে রিপোর্ট ও চার্ট চালু আছে (${pendingSyncCount}টি সিঙ্ক বাকি)",
                                "Reports active offline ($pendingSyncCount pending cloud sync)"
                            )
                        } else {
                            tr(
                                "জিমেইল ক্লাউডে $pendingSyncCount টি অফলাইন আপডেট সিঙ্ক হচ্ছে...",
                                "Syncing $pendingSyncCount offline updates to Gmail cloud..."
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberWarning,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Student Level Banner Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_student_level_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = tr(
                                    "আপনার বর্তমান লেভেল: Level ${studentLevel.levelNumber}",
                                    "Current Level: Level ${studentLevel.levelNumber}"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${studentLevel.title(lang)} (${studentLevel.titleEn})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = tr("লেভেল ব্যাজ", "Level badge"),
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { studentLevel.progressToNext },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = studentLevel.nextLevelHint(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // KPI Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReportKpiCard(
                    label = tr("মোট এক্সাম", "Total Exams"),
                    value = "$totalExams",
                    icon = Icons.Rounded.Assessment,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                ReportKpiCard(
                    label = tr("গড় স্কোর", "Avg Score"),
                    value = "$avgScore%",
                    icon = Icons.Rounded.CheckCircle,
                    color = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
                ReportKpiCard(
                    label = tr("সেরা স্কোর", "Best Score"),
                    value = "$bestScore%",
                    icon = Icons.Rounded.EmojiEvents,
                    color = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Trend Line Chart (Canvas)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = tr("স্কোর পারফরম্যান্স ট্রেন্ড চার্ট", "Score Performance Trend"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr(
                            "সাম্প্রতিক পরীক্ষাগুলোর ধারাবাহিক ফলাফল (সঠিক: $totalCorrect/$totalQuestions)",
                            "Recent exam score trajectory (Correct: $totalCorrect/$totalQuestions)"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ScoreTrendCanvasChart(
                        scores = trendPoints.map { it.scorePercent.toInt() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .testTag("score_trend_chart")
                    )
                }
            }
        }

        // Topic Mastery Horizontal Bar Chart (Canvas)
        if (topicMasteryList.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = tr("টপিক-ভিত্তিক দক্ষতা অ্যানালাইসিস", "Topic-Wise Mastery Analysis"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        topicMasteryList.forEach { (topicKey, pct) ->
                            val label = NetTopic.fromKey(topicKey).shortEn
                            val barColor = when {
                                pct >= 80 -> EmeraldSuccess
                                pct >= 55 -> CyanAccent
                                else -> AmberWarning
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = label, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoCodeFamily),
                                        color = barColor
                                    )
                                }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                ) {
                                    drawRoundRect(
                                        color = barColor.copy(alpha = 0.16f),
                                        size = size,
                                        cornerRadius = CornerRadius(12f, 12f)
                                    )
                                    val filledWidth = size.width * (pct.coerceIn(0, 100) / 100f)
                                    drawRoundRect(
                                        color = barColor,
                                        size = Size(filledWidth, size.height),
                                        cornerRadius = CornerRadius(12f, 12f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Exam History List
        item {
            Text(
                text = tr("পূর্ববর্তী এক্সাম ইতিহাস", "Exam History"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(attempts, key = { it.id }) { attempt ->
            val dateText = attempt.completedAt?.toDate()?.let { date ->
                SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(date)
            } ?: tr("সদ্য সম্পন্ন", "Just completed")

            val scoreColor = when {
                attempt.scorePercent >= 80 -> EmeraldSuccess
                attempt.scorePercent >= 60 -> CyanAccent
                else -> CrimsonError
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val topicLabel = if (attempt.topicFilter == "ALL") {
                            tr("মিক্সড টপিক এক্সাম", "Mixed Topic Exam")
                        } else {
                            NetTopic.fromKey(attempt.topicFilter).label(lang)
                        }
                        val modeLabel = ExamMode.fromKey(attempt.examMode).short(lang)
                        Text(
                            text = "$topicLabel ($modeLabel)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(
                                    "${attempt.correctCount}/${attempt.totalQuestions} সঠিক",
                                    "${attempt.correctCount}/${attempt.totalQuestions} correct"
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = " ${attempt.durationSeconds}s • $dateText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = scoreColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${attempt.scorePercent}%",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoCodeFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = scoreColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreTrendCanvasChart(
    scores: List<Int>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val pointColor = BrightCyan

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padH = 16.dp.toPx()
        val padV = 18.dp.toPx()
        val plotW = (w - padH * 2).coerceAtLeast(1f)
        val plotH = (h - padV * 2).coerceAtLeast(1f)

        // Horizontal reference lines (0%, 50%, 100%)
        listOf(0f, 0.5f, 1f).forEach { ratio ->
            val y = padV + plotH * (1f - ratio)
            drawLine(
                color = gridColor,
                start = Offset(padH, y),
                end = Offset(w - padH, y),
                strokeWidth = 2f
            )
        }

        if (scores.isEmpty()) return@Canvas

        val points = scores.mapIndexed { idx, score ->
            val x = if (scores.size == 1) {
                padH + plotW / 2f
            } else {
                padH + (idx.toFloat() / (scores.size - 1)) * plotW
            }
            val y = padV + plotH * (1f - (score.coerceIn(0, 100) / 100f))
            Offset(x, y)
        }

        if (points.size >= 2) {
            val fillPath = Path().apply {
                moveTo(points.first().x, padV + plotH)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, padV + plotH)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.32f), Color.Transparent)
                )
            )

            val strokePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = strokePath,
                color = lineColor,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
        }

        points.forEach { pt ->
            drawCircle(
                color = lineColor,
                radius = 10f,
                center = pt
            )
            drawCircle(
                color = pointColor,
                radius = 5f,
                center = pt
            )
        }
    }
}

@Composable
private fun ReportKpiCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoCodeFamily),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
