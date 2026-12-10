package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.data.local.FormulaEntity
import com.example.data.local.NetTopic
import com.example.data.local.QuestionEntity
import com.example.data.local.StudyTrack
import com.example.data.local.TopicCountRow
import com.example.domain.DelayResult
import com.example.domain.StudentSkillLevel
import com.example.domain.SubnetResult
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepBluePrimary
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.tr
import com.example.ui.viewmodel.TrackBrowseFilter

private enum class TrackSubMode {
    OVERVIEW,
    QUESTIONS,
    LAB
}

@Composable
fun TrackHubScreen(
    track: StudyTrack,
    displayName: String,
    totalTrackQuestions: Int,
    trackReadCount: Int,
    bookmarkCount: Int,
    studentLevel: StudentSkillLevel,
    topicCounts: List<TopicCountRow>,
    filterState: TrackBrowseFilter,
    questions: List<QuestionEntity>,
    filteredMatchedCount: Int,
    bookmarkedIds: Set<String>,
    attemptedIds: Set<String>,
    readIds: Set<String>,
    formulas: List<FormulaEntity>,
    formulaTopic: String,
    formulaQuery: String,
    subnetIp: String = "192.168.10.25",
    subnetPrefix: Int = 26,
    subnetResult: SubnetResult = SubnetResult(isValid = false),
    packetBytes: String = "1500",
    bandwidthMbps: String = "10",
    distanceKm: String = "10",
    delayResult: DelayResult = DelayResult(0.0, 0.0, 0.0, 0.0),
    onUpdateFilter: ((TrackBrowseFilter) -> TrackBrowseFilter) -> Unit,
    onToggleBookmark: (QuestionEntity) -> Unit,
    onToggleRead: (QuestionEntity) -> Unit,
    onIpChange: (String) -> Unit = {},
    onPrefixChange: (Int) -> Unit = {},
    onDelayInputChange: (String?, String?, String?) -> Unit = { _, _, _ -> },
    onFormulaTopicChange: (String) -> Unit,
    onFormulaQueryChange: (String) -> Unit,
    onStartTrackExam: (String) -> Unit
) {
    var subMode by rememberSaveable(track.key) { mutableStateOf(TrackSubMode.OVERVIEW) }

    BackHandler(enabled = subMode != TrackSubMode.OVERVIEW) {
        subMode = TrackSubMode.OVERVIEW
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                val modes = listOf(
                    TrackSubMode.OVERVIEW to tr("টপিক ও ড্যাশবোর্ড", "Overview"),
                    TrackSubMode.QUESTIONS to tr("প্রশ্নব্যাংক", "Questions"),
                    TrackSubMode.LAB to if (track == StudyTrack.NETWORKING) {
                        tr("সাবনেট ও CLI", "Subnet & CLI")
                    } else {
                        tr("ফর্মুলা ও ল্যাব", "Formulas & Lab")
                    }
                )
                modes.forEachIndexed { idx, (mode, label) ->
                    SegmentedButton(
                        selected = subMode == mode,
                        onClick = { subMode = mode },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                        modifier = Modifier.testTag("track_${track.key.lowercase()}_submode_${mode.name.lowercase()}")
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (subMode) {
                TrackSubMode.OVERVIEW -> TrackOverviewContent(
                    track = track,
                    displayName = displayName,
                    totalTrackQuestions = totalTrackQuestions,
                    trackReadCount = trackReadCount,
                    bookmarkCount = bookmarkCount,
                    studentLevel = studentLevel,
                    topicCounts = topicCounts,
                    onOpenTopicQuestions = { topicKey ->
                        onUpdateFilter { it.copy(selectedTopic = topicKey, pageStart = 0, limit = 30) }
                        subMode = TrackSubMode.QUESTIONS
                    },
                    onOpenLab = { subMode = TrackSubMode.LAB },
                    onStartTrackExam = { onStartTrackExam(track.key) }
                )

                TrackSubMode.QUESTIONS -> QuestionBankScreen(
                    track = track,
                    questions = questions,
                    totalMatchedCount = filteredMatchedCount,
                    searchQuery = filterState.searchQuery,
                    selectedTopic = filterState.selectedTopic,
                    selectedType = filterState.selectedType,
                    selectedDifficulty = filterState.selectedDifficulty,
                    attemptedFilter = filterState.attemptedFilter,
                    readFilter = filterState.readFilter,
                    bookmarkedOnly = filterState.bookmarkedOnly,
                    bookmarkedIds = bookmarkedIds,
                    attemptedIds = attemptedIds,
                    readIds = readIds,
                    pageStart = filterState.pageStart,
                    onSearchChange = { q -> onUpdateFilter { it.copy(searchQuery = q, pageStart = 0, limit = 30) } },
                    onSelectTopic = { t -> onUpdateFilter { it.copy(selectedTopic = t, pageStart = 0, limit = 30) } },
                    onSelectType = { t -> onUpdateFilter { it.copy(selectedType = t, pageStart = 0, limit = 30) } },
                    onSelectDifficulty = { d -> onUpdateFilter { it.copy(selectedDifficulty = d, pageStart = 0, limit = 30) } },
                    onSelectAttemptedFilter = { f -> onUpdateFilter { it.copy(attemptedFilter = f, pageStart = 0, limit = 30) } },
                    onSelectReadFilter = { rf -> onUpdateFilter { it.copy(readFilter = rf, pageStart = 0, limit = 30) } },
                    onToggleBookmarkedOnly = { onUpdateFilter { it.copy(bookmarkedOnly = !it.bookmarkedOnly, pageStart = 0) } },
                    onToggleBookmark = onToggleBookmark,
                    onToggleRead = onToggleRead,
                    onLoadMore = { onUpdateFilter { it.copy(limit = (it.limit + 30).coerceAtMost(150)) } },
                    onJumpToQuestionNumber = { qNum ->
                        onUpdateFilter {
                            val targetStart = (qNum - 1).coerceIn(0, 1_999_999_970)
                            it.copy(pageStart = targetStart, limit = 30)
                        }
                    },
                    onPrevPage = {
                        onUpdateFilter {
                            val prevStart = (it.pageStart - 30).coerceAtLeast(0)
                            it.copy(pageStart = prevStart, limit = 30)
                        }
                    },
                    onNextPage = {
                        onUpdateFilter {
                            val nextStart = (it.pageStart + it.limit).coerceAtMost(1_999_999_970)
                            it.copy(pageStart = nextStart, limit = 30)
                        }
                    }
                )

                TrackSubMode.LAB -> FormulaLabScreen(
                    track = track,
                    subnetIp = subnetIp,
                    subnetPrefix = subnetPrefix,
                    subnetResult = subnetResult,
                    packetBytes = packetBytes,
                    bandwidthMbps = bandwidthMbps,
                    distanceKm = distanceKm,
                    delayResult = delayResult,
                    formulas = formulas,
                    formulaTopic = formulaTopic,
                    formulaQuery = formulaQuery,
                    onIpChange = onIpChange,
                    onPrefixChange = onPrefixChange,
                    onDelayInputChange = onDelayInputChange,
                    onFormulaTopicChange = onFormulaTopicChange,
                    onFormulaQueryChange = onFormulaQueryChange
                )
            }
        }
    }
}

@Composable
private fun TrackOverviewContent(
    track: StudyTrack,
    displayName: String,
    totalTrackQuestions: Int,
    trackReadCount: Int,
    bookmarkCount: Int,
    studentLevel: StudentSkillLevel,
    topicCounts: List<TopicCountRow>,
    onOpenTopicQuestions: (String) -> Unit,
    onOpenLab: () -> Unit,
    onStartTrackExam: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val countMap = remember(topicCounts) { topicCounts.associate { it.topic to it.count } }
    val trackTopics = remember(track) { NetTopic.topicsForTrack(track.key) }
    val firstName = displayName.substringBefore(" ").ifBlank { tr("শিক্ষার্থী", "Learner") }

    val gradientColors = if (track == StudyTrack.NETWORKING) {
        listOf(DeepNavy.copy(alpha = 0.94f), DeepBluePrimary.copy(alpha = 0.78f))
    } else {
        listOf(DeepNavy.copy(alpha = 0.95f), RoyalBlue.copy(alpha = 0.80f))
    }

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
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_auth_hero),
                            contentDescription = track.label(lang),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .background(Brush.horizontalGradient(gradientColors))
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (track == StudyTrack.NETWORKING) {
                                    tr("নেটওয়ার্কিং হাব • স্বাগতম, $firstName", "Networking Hub • Welcome, $firstName")
                                } else {
                                    tr("কম্পিউটার অপারেটর • স্বাগতম, $firstName", "Computer Operator • Welcome, $firstName")
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = BrightCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (track == StudyTrack.NETWORKING) {
                                    tr(
                                        "সাবনেটিং, OSI, রাউটিং, সুইচিং, CLI ও লিখিত/ভাইভা প্রস্তুতি।",
                                        "Subnetting, OSI, routing, switching, CLI & written/viva preparation."
                                    )
                                } else {
                                    tr(
                                        "MS Word, Excel ফর্মুলা, PowerPoint, বিজয়/অভ্র টাইপিং ও সরকারি-ব্যাংক অপারেটর ভাইভা।",
                                        "MS Word, Excel formulas, PowerPoint, Bijoy/Avro typing & govt/bank operator viva."
                                    )
                                },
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
                                    onClick = onStartTrackExam,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BrightCyan,
                                        contentColor = DeepNavy
                                    ),
                                    modifier = Modifier.testTag("track_start_exam_${track.key.lowercase()}")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("এক্সাম দিন", "Start Exam"), fontWeight = FontWeight.Bold)
                                }
                                FilledTonalButton(
                                    onClick = onOpenLab,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (track == StudyTrack.NETWORKING) {
                                            tr("সাবনেট ল্যাব", "Subnet Lab")
                                        } else {
                                            tr("ফর্মুলা ও ল্যাব", "Formula Lab")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubStatCard(
                        title = tr("অফলাইন প্রশ্ন", "Offline Qs"),
                        value = if (totalTrackQuestions >= 2_000_000_000) {
                            tr("২০০ কোটি", "2B+")
                        } else {
                            "$totalTrackQuestions+"
                        },
                        icon = if (track == StudyTrack.NETWORKING) Icons.Rounded.Hub else Icons.Rounded.Computer,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenTopicQuestions("ALL") }
                    )
                    HubStatCard(
                        title = tr("পড়া হয়েছে", "Read"),
                        value = "$trackReadCount",
                        icon = Icons.Rounded.DoneAll,
                        accent = EmeraldSuccess,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenTopicQuestions("ALL") }
                    )
                    HubStatCard(
                        title = tr("বুকমার্ক", "Saved"),
                        value = "$bookmarkCount",
                        icon = Icons.Rounded.Bookmark,
                        accent = CyanAccent,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenTopicQuestions("ALL") }
                    )
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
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
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = EmeraldSuccess)
                                Text(
                                    text = "Level ${studentLevel.levelNumber}: ${studentLevel.title(lang)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = tr("২,০০,০০,০০,০০০ অফলাইন প্রশ্ন", "2,000,000,000 Offline Qs"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { studentLevel.progressToNext },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (track == StudyTrack.NETWORKING) {
                            tr("নেটওয়ার্কিং টপিকসমূহ", "Networking Topics")
                        } else {
                            tr("অপারেটর টপিকসমূহ", "Operator Topics")
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FilledTonalButton(
                        onClick = { onOpenTopicQuestions("ALL") },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("সব প্রশ্ন", "All"))
                    }
                }
            }

            val pairs = trackTopics.chunked(2)
            items(pairs.size) { rowIdx ->
                val pair = pairs[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { topic ->
                        HubTopicCard(
                            topic = topic,
                            questionCount = countMap[topic.key] ?: 0,
                            icon = hubTopicIcon(topic),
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
private fun HubStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(text = title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HubTopicCard(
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
                        text = tr("২B+ অফলাইন", "2B+ Offline"),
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = topic.shortEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

private fun hubTopicIcon(topic: NetTopic): ImageVector = when (topic) {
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
    NetTopic.MS_WORD -> Icons.Rounded.Description
    NetTopic.MS_EXCEL -> Icons.Rounded.TableChart
    NetTopic.MS_POWERPOINT -> Icons.Rounded.Slideshow
    NetTopic.TYPING_BANGLA -> Icons.Rounded.Keyboard
    NetTopic.OS_WINDOWS -> Icons.Rounded.Window
    NetTopic.HARDWARE_PRINTER -> Icons.Rounded.Print
    NetTopic.INTERNET_CYBER -> Icons.Rounded.Public
    NetTopic.OPERATOR_VIVA -> Icons.Rounded.RecordVoiceOver
}
