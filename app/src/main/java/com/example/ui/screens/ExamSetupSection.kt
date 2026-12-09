package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.Difficulty
import com.example.data.local.NetTopic
import com.example.data.local.StudyTrack
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.tr
import com.example.ui.viewmodel.ExamUiState
import com.example.ui.viewmodel.trackDisplayName
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun ExamSetupSection(
    state: ExamUiState,
    unseenCountForConfig: Int,
    attemptedTotalCount: Int,
    onUpdateConfig: (
        track: String?,
        topic: String?,
        difficulty: String?,
        mcqCount: Int?,
        writtenCount: Int?,
        vivaCount: Int?,
        durationMinutes: Int?
    ) -> Unit,
    onStartExam: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val visibleTopics = remember(state.configTrack) { NetTopic.topicsForTrack(state.configTrack) }
    val numFormatter = remember { NumberFormat.getIntegerInstance(Locale.US) }

    var mcqText by remember { mutableStateOf(state.configMcqCount.toString()) }
    var writtenText by remember { mutableStateOf(state.configWrittenCount.toString()) }
    var vivaText by remember { mutableStateOf(state.configVivaCount.toString()) }
    var minsText by remember { mutableStateOf(state.configDurationMinutes.toString()) }

    LaunchedEffect(state.configMcqCount) {
        if (mcqText.toIntOrNull() != state.configMcqCount && !(mcqText.isEmpty() && state.configMcqCount == 0)) {
            mcqText = state.configMcqCount.toString()
        }
    }
    LaunchedEffect(state.configWrittenCount) {
        if (writtenText.toIntOrNull() != state.configWrittenCount && !(writtenText.isEmpty() && state.configWrittenCount == 0)) {
            writtenText = state.configWrittenCount.toString()
        }
    }
    LaunchedEffect(state.configVivaCount) {
        if (vivaText.toIntOrNull() != state.configVivaCount && !(vivaText.isEmpty() && state.configVivaCount == 0)) {
            vivaText = state.configVivaCount.toString()
        }
    }
    LaunchedEffect(state.configDurationMinutes) {
        if (minsText.toIntOrNull() != state.configDurationMinutes && minsText.isNotEmpty()) {
            minsText = state.configDurationMinutes.toString()
        }
    }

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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                    contentDescription = tr("কাস্টম টাইমড এক্সাম", "Custom Timed Exam"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column {
                            Text(
                                text = tr("কাস্টম প্রশ্ন সংখ্যা এক্সাম", "Custom-Count Exam Builder"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "MCQ, লিখিত ও ভাইভা — আপনার ইচ্ছামতো ১ থেকে ৬,০০,০০,০০,০০০+ প্রশ্ন দিয়ে তাৎক্ষণিক পরীক্ষা দিন",
                                    "Enter any custom count for MCQ, Written & Viva (1 to 6,000,000,000+) — answers stay hidden during the test"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 1. Track Selector
                    Text(
                        tr("১. বিভাগ (Job Track)", "1. Job Track"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ALL", StudyTrack.NETWORKING.key, StudyTrack.COMPUTER_OPERATOR.key).forEach { tk ->
                            FilterChip(
                                selected = state.configTrack == tk,
                                onClick = { onUpdateConfig(tk, null, null, null, null, null, null) },
                                label = { Text(trackDisplayName(tk, lang)) },
                                modifier = Modifier.testTag("exam_track_${tk.lowercase()}")
                            )
                        }
                    }

                    // 2. Topic Selector
                    Text(
                        tr("২. টপিক", "2. Select Topic"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.configTopic == "ALL",
                            onClick = { onUpdateConfig(null, "ALL", null, null, null, null, null) },
                            label = { Text(tr("সব টপিক", "All Topics")) }
                        )
                        visibleTopics.forEach { topic ->
                            FilterChip(
                                selected = state.configTopic == topic.key,
                                onClick = { onUpdateConfig(null, topic.key, null, null, null, null, null) },
                                label = { Text(topic.shortEn) }
                            )
                        }
                    }

                    // 3. Difficulty
                    Text(
                        tr("৩. প্রশ্নের মান (Difficulty)", "3. Difficulty"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.configDifficulty == "ALL",
                            onClick = { onUpdateConfig(null, null, "ALL", null, null, null, null) },
                            label = { Text(tr("সব মান", "All Levels")) }
                        )
                        Difficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = state.configDifficulty == diff.key,
                                onClick = { onUpdateConfig(null, null, diff.key, null, null, null, null) },
                                label = { Text(diff.label(lang)) }
                            )
                        }
                    }

                    // 4. Separate Custom Counts for MCQ, Written, Viva
                    Text(
                        tr("৪. কাস্টম প্রশ্ন সংখ্যা (MCQ, Written ও Viva)", "4. Question Counts (MCQ, Written & Viva)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = mcqText,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() }.take(10)
                                mcqText = clean
                                onUpdateConfig(null, null, null, clean.toIntOrNull() ?: 0, null, null, null)
                            },
                            label = { Text("MCQ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("exam_mcq_count_input")
                        )
                        OutlinedTextField(
                            value = writtenText,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() }.take(10)
                                writtenText = clean
                                onUpdateConfig(null, null, null, null, clean.toIntOrNull() ?: 0, null, null)
                            },
                            label = { Text(tr("লিখিত", "Written")) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("exam_written_count_input")
                        )
                        OutlinedTextField(
                            value = vivaText,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() }.take(10)
                                vivaText = clean
                                onUpdateConfig(null, null, null, null, null, clean.toIntOrNull() ?: 0, null)
                            },
                            label = { Text(tr("ভাইভা", "Viva")) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("exam_viva_count_input")
                        )
                    }

                    // Quick Custom Count Presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PresetCountChip(
                            label = tr("২০ (১০+৫+৫)", "20 (10+5+5)"),
                            onClick = {
                                mcqText = "10"; writtenText = "5"; vivaText = "5"; minsText = "20"
                                onUpdateConfig(null, null, null, 10, 5, 5, 20)
                            }
                        )
                        PresetCountChip(
                            label = tr("১,০০০ (৬০০+২০০+২০০)", "1,000 Qs"),
                            onClick = {
                                mcqText = "600"; writtenText = "200"; vivaText = "200"; minsText = "180"
                                onUpdateConfig(null, null, null, 600, 200, 200, 180)
                            }
                        )
                        PresetCountChip(
                            label = tr("৮০,০০০ (৫০K+১০K+২০K)", "80,000 Qs"),
                            onClick = {
                                mcqText = "50000"; writtenText = "10000"; vivaText = "20000"; minsText = "720"
                                onUpdateConfig(null, null, null, 50000, 10000, 20000, 720)
                            }
                        )
                        PresetCountChip(
                            label = tr("২ বিলিয়ন (2B+2B+2B)", "2 Billion Qs"),
                            onClick = {
                                mcqText = "2000000000"; writtenText = "2000000000"; vivaText = "2000000000"; minsText = "1440"
                                onUpdateConfig(null, null, null, 2000000000, 2000000000, 2000000000, 1440)
                            }
                        )
                        PresetCountChip(
                            label = tr("৬ বিলিয়ন (2B+2B+2B)", "6 Billion Qs"),
                            onClick = {
                                mcqText = "2000000000"; writtenText = "2000000000"; vivaText = "2000000000"; minsText = "1440"
                                onUpdateConfig(null, null, null, 2000000000, 2000000000, 2000000000, 1440)
                            }
                        )
                        PresetCountChip(
                            label = tr("রিসেট ০", "Clear 0"),
                            onClick = {
                                mcqText = "0"; writtenText = "0"; vivaText = "0"
                                onUpdateConfig(null, null, null, 0, 0, 0, null)
                            }
                        )
                    }

                    // 5. Time Limit (Minutes)
                    Text(
                        tr("৫. সময়সীমা (মিনিট)", "5. Time Limit (Minutes)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = minsText,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() }.take(4)
                                minsText = clean
                                val parsed = clean.toIntOrNull()
                                if (parsed != null && parsed >= 1) {
                                    onUpdateConfig(null, null, null, null, null, null, parsed)
                                }
                            },
                            label = { Text(tr("মিনিট", "Minutes")) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .width(120.dp)
                                .testTag("exam_duration_input")
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(10, 30, 60, 180, 720).forEach { mins ->
                                FilterChip(
                                    selected = state.configDurationMinutes == mins,
                                    onClick = {
                                        minsText = mins.toString()
                                        onUpdateConfig(null, null, null, null, null, null, mins)
                                    },
                                    label = { Text(tr("${mins}মি", "${mins}m")) }
                                )
                            }
                        }
                    }

                    // Live Total & Infinite Pool Summary
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exam_unseen_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tr(
                                        "মোট এক্সাম প্রশ্ন: ${numFormatter.format(state.configTotalCount)}টি (MCQ: ${numFormatter.format(state.configMcqCount)}, লিখিত: ${numFormatter.format(state.configWrittenCount)}, ভাইভা: ${numFormatter.format(state.configVivaCount)})",
                                        "Total Questions: ${numFormatter.format(state.configTotalCount)} (MCQ: ${numFormatter.format(state.configMcqCount)}, Written: ${numFormatter.format(state.configWrittenCount)}, Viva: ${numFormatter.format(state.configVivaCount)})"
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                text = tr(
                                    "নতুন বাকি: $unseenCountForConfig • পূর্বে দেওয়া হয়েছে: $attemptedTotalCount • অতিরিক্ত প্রশ্ন অসীম পুল থেকে ইনস্ট্যান্ট তৈরি হবে এবং লিখিত উত্তর হাইব্রিড AI দিয়ে মূল্যায়ন হবে।",
                                    "Curated unseen: $unseenCountForConfig • Attempted: $attemptedTotalCount • Extra slots generate instantaneously without delay, with Hybrid AI + keyword scoring."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f)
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
                        enabled = state.configTotalCount > 0,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_timed_exam_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            tr(
                                "${numFormatter.format(state.configTotalCount)} প্রশ্নের এক্সাম শুরু করুন",
                                "Start ${numFormatter.format(state.configTotalCount)} Question Exam"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetCountChip(
    label: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = false,
        onClick = onClick,
        label = { Text(label) }
    )
}
