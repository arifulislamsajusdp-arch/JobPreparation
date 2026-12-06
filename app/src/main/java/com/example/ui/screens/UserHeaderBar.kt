package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepBluePrimary
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DisplaySansFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.tr
import com.example.ui.viewmodel.SyncState

@Composable
fun UserHeaderBar(
    displayName: String,
    email: String,
    photoUrl: String?,
    themeMode: ThemeMode,
    appLanguage: AppLanguage,
    syncState: SyncState,
    hasUpdateNotification: Boolean = false,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenSyncAndProfile: () -> Unit
) {
    val initials = rememberInitials(displayName, email)

    Surface(
        shadowElevation = 6.dp,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(DeepNavy, DeepBluePrimary)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Brand Logo + User Gmail Profile Info
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenSyncAndProfile)
                        .padding(end = 8.dp)
                        .testTag("header_profile_button")
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "ব্যবহারকারীর Gmail প্রোফাইল ছবি",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, BrightCyan, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(CyanAccent.copy(alpha = 0.25f))
                                .border(1.5.dp, BrightCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = displayName.ifBlank { "NetViva শিক্ষার্থী" },
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BrightCyan.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_app_icon_fg),
                                        contentDescription = "NetViva Pro ব্যাজ",
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "NetViva Pro",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = DisplaySansFamily
                                        ),
                                        color = BrightCyan
                                    )
                                }
                            }
                        }
                        Text(
                            text = email.ifBlank { "Offline Ready • Gmail Synced" },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB5D8F5),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right: Language, Sync & Theme Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BrightCyan.copy(alpha = 0.18f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleLanguage)
                            .testTag("header_language_toggle_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = tr("ভাষা পরিবর্তন (বাংলা/English)", "Switch language (Bangla/English)"),
                                tint = BrightCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (appLanguage == AppLanguage.BN) "EN" else "বাং",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSyncAndProfile,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("header_sync_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (hasUpdateNotification) {
                                    Badge(
                                        containerColor = Color(0xFFFF5252),
                                        modifier = Modifier.testTag("header_update_badge")
                                    )
                                }
                            }
                        ) {
                            when (syncState) {
                                is SyncState.Syncing -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = BrightCyan,
                                        strokeWidth = 2.dp
                                    )
                                }
                                is SyncState.Success -> {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = tr("GitHub সিঙ্ক সফল", "GitHub Sync Successful"),
                                        tint = BrightCyan
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudSync,
                                        contentDescription = tr("GitHub অটো-সিঙ্ক ও প্রোফাইল সেটিংস", "GitHub Sync & Profile Settings"),
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("header_theme_toggle_button")
                    ) {
                        val isDarkIcon = themeMode != ThemeMode.DARK
                        Icon(
                            imageVector = if (isDarkIcon) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = tr("লাইট বা ডার্ক থিম পরিবর্তন", "Toggle Light/Dark theme"),
                            tint = BrightCyan
                        )
                    }
                }
            }
        }
    }
}

private fun rememberInitials(name: String, email: String): String {
    val source = name.ifBlank { email }.trim()
    if (source.isEmpty()) return "NV"
    val parts = source.split(" ").filter { it.isNotBlank() }
    return if (parts.size >= 2) {
        "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
    } else {
        source.take(2).uppercase()
    }
}
