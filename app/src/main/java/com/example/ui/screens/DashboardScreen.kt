package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NetTopic
import com.example.data.local.TopicCountRow
import com.example.data.remote.ExamAttempt
import com.example.domain.StudentSkillLevel
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepBluePrimary
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.tr

@Composable
fun DashboardScreen(
    displayName: String,
    totalQuestions: Int,
    attemptedCount: Int,
    bookmarkCount: Int,
    examAttempts: List<ExamAttempt>,
    studentLevel: StudentSkillLevel,
    topicCounts: List<TopicCountRow>,
    onOpenTopicQuestions: (String) -> Unit,
    onStartQuickExam: () -> Unit,
    onOpenSubnetLab: () -> Unit,
    onOpenReports: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val countMap = topicCounts.associate { it.topic to it.count }
    val avgScore = if (examAttempts.isEmpty()) 0 else examAttempts.map { it.scorePercent.toInt() }.average().toInt()
    val fallbackName = tr("শিক্ষার্থী", "Learner")
    val firstName = displayName.substringBefore(" ").ifBlank { fallbackName }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Readiness Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_auth_hero),
                            contentDescription = tr("ড্যাশবোর্ড নেটওয়ার্ক ব্যানার", "Dashboard network banner"),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(176.dp),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(176.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            DeepNavy.copy(alpha = 0.94f),
                                            DeepBluePrimary.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = tr("স্বাগতম, $firstName!", "Welcome, $firstName!"),
                                style = MaterialTheme.typography.headlineSmall,
                                color = BrightCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "আজকের নেটওয়ার্কিং ভাইভা ও ইন্টারভিউ প্রস্তুতি শুরু করুন—সাবনেটিং, রাউটিং ও টাইমড এক্সাম একসাথে।",
                                    "Start today's networking viva & interview prep—subnetting, routing & timed exams in one place."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Button(
                                    onClick = onStartQuickExam,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BrightCyan,
                                        contentColor = DeepNavy
                                    ),
                                    modifier = Modifier.testTag("dashboard_start_exam_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = tr("এক্সাম শুরু", "Start Exam"),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("টাইমড এক্সাম", "Timed Exam"), fontWeight = FontWeight.Bold)
                                }
                                FilledTonalButton(
                                    onClick = onOpenSubnetLab,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("dashboard_subnet_lab_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Calculate,
                                        contentDescription = tr("সাবনেট ল্যাব", "Subnet Lab"),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("সাবনেট ল্যাব", "Subnet Lab"))
                                }
                            }
                        }
                    }
                }
            }

            // KPI Summary Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardStatCard(
                        title = tr("মোট প্রশ্ন", "Total Questions"),
                        value = "$totalQuestions+",
                        icon = Icons.Rounded.Hub,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenTopicQuestions("ALL") }
                    )
                    DashboardStatCard(
                        title = tr("বুকমার্ক", "Bookmarks"),
                        value = "$bookmarkCount",
                        icon = Icons.Rounded.Bookmark,
                        accent = CyanAccent,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenTopicQuestions("ALL") }
                    )
                    DashboardStatCard(
                        title = tr("গড় স্কোর", "Avg Score"),
                        value = if (examAttempts.isEmpty()) "—" else "$avgScore%",
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        accent = EmeraldSuccess,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenReports)
                    )
                }
            }

            // Student Skill Level Banner
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenReports)
                        .testTag("dashboard_skill_level_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = tr("স্কিল লেভেল", "Skill Level"),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Level ${studentLevel.levelNumber}: ${studentLevel.title(lang)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = tr(
                                            "${studentLevel.titleEn} • ${studentLevel.totalExams}টি এক্সাম • দেওয়া হয়েছে: ${attemptedCount}টি",
                                            "${studentLevel.totalExams} exams • Attempted: $attemptedCount"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldSuccess.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "L${studentLevel.levelNumber}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldSuccess,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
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

            // Topic Mastery Grid Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = tr("টপিক অনুযায়ী পড়াশোনা", "Study by Topic"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr("বেসিক থেকে অ্যাডভান্সড নেটওয়ার্কিং মডিউল", "Basic to advanced networking modules"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { onOpenTopicQuestions("ALL") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("dashboard_view_all_questions_button")
                    ) {
                        Text(tr("সব প্রশ্ন", "All Questions"))
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = tr("সব প্রশ্ন দেখুন", "View all questions"),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 2-Column Topic Cards
            val topicPairs = NetTopic.entries.chunked(2)
            items(topicPairs.size) { rowIdx ->
                val pair = topicPairs[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { topic ->
                        TopicGridCard(
                            topic = topic,
                            questionCount = countMap[topic.key] ?: 0,
                            icon = topicIcon(topic),
                            onClick = { onOpenTopicQuestions(topic.key) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("topic_card_${topic.key.lowercase()}")
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TopicGridCard(
    topic: NetTopic,
    questionCount: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = topic.label(lang),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = tr("$questionCount প্রশ্ন", "$questionCount Qs"),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = topic.label(lang),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = topic.shortEn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

private fun topicIcon(topic: NetTopic): ImageVector = when (topic) {
    NetTopic.PHYSICAL -> Icons.Rounded.Cable
    NetTopic.OSI -> Icons.Rounded.Layers
    NetTopic.TCP_IP -> Icons.Rounded.SettingsEthernet
    NetTopic.SUBNETTING -> Icons.Rounded.Calculate
    NetTopic.ROUTING -> Icons.Rounded.Router
    NetTopic.SWITCHING -> Icons.Rounded.Hub
    NetTopic.PROTOCOLS -> Icons.Rounded.Dns
    NetTopic.SECURITY -> Icons.Rounded.Security
    NetTopic.CLOUD_SDN -> Icons.Rounded.CloudQueue
    NetTopic.CLI_TOOLS -> Icons.Rounded.Terminal
}
