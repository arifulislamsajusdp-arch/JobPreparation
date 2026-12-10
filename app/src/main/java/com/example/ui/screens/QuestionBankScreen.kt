package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.Difficulty
import com.example.data.local.NetTopic
import com.example.data.local.QuestionEntity
import com.example.data.local.QuestionType
import com.example.data.local.StudyTrack
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.tr
import java.text.NumberFormat
import java.util.Locale

@Composable
fun QuestionBankScreen(
    track: StudyTrack = StudyTrack.NETWORKING,
    questions: List<QuestionEntity>,
    totalMatchedCount: Int,
    searchQuery: String,
    selectedTopic: String,
    selectedType: String,
    selectedDifficulty: String,
    attemptedFilter: String,
    readFilter: String = "ALL",
    bookmarkedOnly: Boolean,
    bookmarkedIds: Set<String>,
    attemptedIds: Set<String>,
    readIds: Set<String> = emptySet(),
    pageStart: Int = 0,
    onSearchChange: (String) -> Unit,
    onSelectTopic: (String) -> Unit,
    onSelectType: (String) -> Unit,
    onSelectDifficulty: (String) -> Unit,
    onSelectAttemptedFilter: (String) -> Unit,
    onSelectReadFilter: (String) -> Unit = {},
    onToggleBookmarkedOnly: () -> Unit,
    onToggleBookmark: (QuestionEntity) -> Unit,
    onToggleRead: (QuestionEntity) -> Unit = {},
    onLoadMore: () -> Unit,
    onJumpToQuestionNumber: (Int) -> Unit = {},
    onPrevPage: () -> Unit = {},
    onNextPage: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val trackTopics = remember(track) { NetTopic.topicsForTrack(track.key) }
    val numFormatter = remember { NumberFormat.getIntegerInstance(Locale.US) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var jumpInput by remember(pageStart) { mutableStateOf((pageStart + 1).toString()) }

    if (showJumpDialog) {
        val maxQuestionNum = totalMatchedCount.coerceAtLeast(1)
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text(tr("সরাসরি প্রশ্নে যান (অফলাইন)", "Jump to Question (Offline)")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = jumpInput,
                        onValueChange = { raw -> jumpInput = raw.filter { it.isDigit() }.take(10) },
                        label = {
                            Text(
                                tr(
                                    "প্রশ্ন নম্বর (১ - ${numFormatter.format(maxQuestionNum)})",
                                    "Question # (1 - ${numFormatter.format(maxQuestionNum)})"
                                )
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 1000, 1_000_000, 1_000_000_000, 1_999_999_971).forEach { preset ->
                            if (preset <= maxQuestionNum) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        showJumpDialog = false
                                        onJumpToQuestionNumber(preset)
                                    },
                                    label = { Text("#${numFormatter.format(preset)}") }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = (jumpInput.toLongOrNull() ?: 1L)
                        .coerceIn(1L, maxQuestionNum.toLong())
                        .toInt()
                    showJumpDialog = false
                    onJumpToQuestionNumber(target)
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

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = tr("সার্চ", "Search")
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = tr("সার্চ মুছুন", "Clear search")
                                )
                            }
                        }
                    },
                    placeholder = {
                        Text(
                            if (track == StudyTrack.COMPUTER_OPERATOR) {
                                tr(
                                    "MS Word, Excel ফর্মুলা, বিজয় টাইপিং বা শর্টকাট খুঁজুন...",
                                    "Search MS Word, Excel formulas, typing or shortcuts..."
                                )
                            } else {
                                tr(
                                    "প্রোটোকল, পোর্ট নম্বর (Telnet, FTP, TCP/UDP), OSPF বা CLI খুঁজুন...",
                                    "Search protocols, ports (Telnet, FTP, TCP/UDP), OSPF or CLI..."
                                )
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("question_search_input")
                )

                // Track-Scoped Topic Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTopic == "ALL",
                        onClick = { onSelectTopic("ALL") },
                        label = { Text(tr("সব টপিক", "All Topics")) }
                    )
                    trackTopics.forEach { topic ->
                        FilterChip(
                            selected = selectedTopic == topic.key,
                            onClick = { onSelectTopic(topic.key) },
                            label = { Text(topic.shortEn) }
                        )
                    }
                }

                // Read + Attempted + Bookmark + Type + Difficulty Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = readFilter == "UNREAD",
                        onClick = {
                            onSelectReadFilter(if (readFilter == "UNREAD") "ALL" else "UNREAD")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(tr("পড়া বাকি", "Unread")) },
                        modifier = Modifier.testTag("filter_unread_chip")
                    )
                    FilterChip(
                        selected = readFilter == "READ",
                        onClick = {
                            onSelectReadFilter(if (readFilter == "READ") "ALL" else "READ")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(tr("পড়া হয়েছে", "Read")) },
                        modifier = Modifier.testTag("filter_read_chip")
                    )
                    FilterChip(
                        selected = attemptedFilter == "UNSEEN",
                        onClick = {
                            onSelectAttemptedFilter(if (attemptedFilter == "UNSEEN") "ALL" else "UNSEEN")
                        },
                        label = { Text(tr("নতুন (এক্সাম বাকি)", "Unseen")) },
                        modifier = Modifier.testTag("filter_unseen_chip")
                    )
                    FilterChip(
                        selected = attemptedFilter == "ATTEMPTED",
                        onClick = {
                            onSelectAttemptedFilter(if (attemptedFilter == "ATTEMPTED") "ALL" else "ATTEMPTED")
                        },
                        label = { Text(tr("দেওয়া হয়েছে", "Attempted")) },
                        modifier = Modifier.testTag("filter_attempted_chip")
                    )
                    FilterChip(
                        selected = bookmarkedOnly,
                        onClick = onToggleBookmarkedOnly,
                        leadingIcon = {
                            Icon(
                                imageVector = if (bookmarkedOnly) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(tr("বুকমার্ক", "Bookmarks")) },
                        modifier = Modifier.testTag("filter_bookmarked_chip")
                    )
                    FilterChip(
                        selected = selectedType == "ALL",
                        onClick = { onSelectType("ALL") },
                        label = { Text(tr("সব ধরন", "All Types")) }
                    )
                    QuestionType.entries.forEach { qType ->
                        FilterChip(
                            selected = selectedType == qType.key,
                            onClick = { onSelectType(qType.key) },
                            label = { Text(qType.label(lang)) }
                        )
                    }
                    Difficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = selectedDifficulty == diff.key,
                            onClick = {
                                onSelectDifficulty(if (selectedDifficulty == diff.key) "ALL" else diff.key)
                            },
                            label = { Text(diff.label(lang)) }
                        )
                    }
                }

                Text(
                    text = tr(
                        "ফলাফল: ${questions.size}টি দেখানো হচ্ছে (মোট মিল: $totalMatchedCount)",
                        "Showing ${questions.size} questions (Total matched: $totalMatchedCount)"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (questions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_state),
                            contentDescription = tr("কোনো প্রশ্ন পাওয়া যায়নি", "No questions found"),
                            modifier = Modifier
                                .size(140.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                        Text(
                            text = tr("এই ফিল্টারে কোনো প্রশ্ন পাওয়া যায়নি", "No questions found for this filter"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr(
                                "অন্য কীওয়ার্ড দিয়ে সার্চ করুন অথবা ফিল্টার রিসেট করুন।",
                                "Try searching another keyword or reset your filters."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                if (!bookmarkedOnly && searchQuery.isBlank() && attemptedFilter == "ALL" && readFilter == "ALL" && totalMatchedCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(
                                    "#${numFormatter.format(pageStart + 1)}–#${numFormatter.format(pageStart + questions.size)} / ${numFormatter.format(totalMatchedCount)} (অফলাইন)",
                                    "#${numFormatter.format(pageStart + 1)}–#${numFormatter.format(pageStart + questions.size)} of ${numFormatter.format(totalMatchedCount)} (Offline)"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        jumpInput = (pageStart + 1).toString()
                                        showJumpDialog = true
                                    }
                                    .testTag("question_bank_jump_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Numbers,
                                        contentDescription = tr("প্রশ্ন নম্বরে যান", "Jump"),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = tr("প্রশ্নে যান", "Jump #"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(questions, key = { it.id }) { question ->
                        val safeId = question.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
                        QuestionExpandableCard(
                            question = question,
                            isBookmarked = question.id in bookmarkedIds,
                            isAttempted = question.id in attemptedIds || safeId in attemptedIds,
                            isRead = question.id in readIds || safeId in readIds,
                            onToggleBookmark = { onToggleBookmark(question) },
                            onToggleRead = { onToggleRead(question) }
                        )
                    }

                    if (!bookmarkedOnly && (pageStart > 0 || pageStart + questions.size < totalMatchedCount)) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (questions.size < 150 && pageStart + questions.size < totalMatchedCount) {
                                    OutlinedButton(
                                        onClick = onLoadMore,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("load_more_questions_button")
                                    ) {
                                        Text(
                                            tr(
                                                "আরও ৩০টি লোড করুন (${numFormatter.format(totalMatchedCount - (pageStart + questions.size))}টি বাকি)",
                                                "Load 30 More (${numFormatter.format(totalMatchedCount - (pageStart + questions.size))} remaining)"
                                            )
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (pageStart > 0) {
                                        OutlinedButton(
                                            onClick = onPrevPage,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(tr("আগের পাতা", "Prev Page"))
                                        }
                                    }
                                    if (pageStart + questions.size < totalMatchedCount) {
                                        OutlinedButton(
                                            onClick = onNextPage,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(tr("পরবর্তী পাতা", "Next Page"))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionExpandableCard(
    question: QuestionEntity,
    isBookmarked: Boolean,
    isAttempted: Boolean,
    isRead: Boolean,
    onToggleBookmark: () -> Unit,
    onToggleRead: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var expanded by remember { mutableStateOf(false) }
    val topicObj = NetTopic.fromKey(question.topic)
    val qTypeObj = QuestionType.fromKey(question.questionType)
    val diffObj = Difficulty.fromKey(question.difficulty)
    val isAutoGenerated = remember(question.tags) { question.tags.contains("Auto-Generated") }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { expanded = !expanded }
            .testTag("question_card_${question.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TagBadge(
                        text = topicObj.shortEn,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    TagBadge(
                        text = qTypeObj.label(lang),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    TagBadge(
                        text = diffObj.label(lang),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isRead) {
                        TagBadge(
                            text = tr("পড়া হয়েছে", "Read"),
                            containerColor = EmeraldSuccess.copy(alpha = 0.18f),
                            contentColor = EmeraldSuccess
                        )
                    }
                    if (isAttempted) {
                        TagBadge(
                            text = tr("দেওয়া হয়েছে", "Attempted"),
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (isAutoGenerated) {
                        TagBadge(
                            text = tr("অটো তৈরি", "Auto-Gen"),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bookmark_button_${question.id}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isBookmarked) {
                            tr("বুকমার্ক সরান", "Remove bookmark")
                        } else {
                            tr("বুকমার্ক করুন", "Bookmark")
                        },
                        tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = question.questionBn,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) tr("উত্তর লুকান", "Hide answer") else tr("উত্তর দেখুন", "Show answer"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (expanded) {
                            tr("উত্তর ও ব্যাখ্যা লুকান", "Hide answer")
                        } else {
                            tr("উত্তর ও ফর্মুলা দেখতে ট্যাপ করুন", "Tap to reveal answer")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                FilterChip(
                    selected = isRead,
                    onClick = onToggleRead,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldSuccess.copy(alpha = 0.18f),
                        selectedLabelColor = EmeraldSuccess,
                        selectedLeadingIconColor = EmeraldSuccess
                    ),
                    leadingIcon = {
                        Icon(
                            imageVector = if (isRead) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = tr("পড়া হয়েছে চিহ্নিত করুন", "Mark as read"),
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (isRead) tr("পড়া হয়েছে ✓", "Read ✓") else tr("পড়া হয়েছে", "Mark Read"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mark_read_button_${question.id}")
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = question.answerBn,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    if (question.englishFormulaOrCli.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = question.englishFormulaOrCli,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = MonoCodeFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    if (question.explanationBn.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TipsAndUpdates,
                                contentDescription = tr("ভাইভা টিপস", "Viva Tips"),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = tr("ভাইভা টিপস: ${question.explanationBn}", "Viva Tips: ${question.explanationBn}"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TagBadge(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
