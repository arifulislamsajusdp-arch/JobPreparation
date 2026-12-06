package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.SyncState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncAndProfileSheet(
    displayName: String,
    email: String,
    currentThemeMode: ThemeMode,
    currentGithubUrl: String,
    syncedVersion: Int,
    syncState: SyncState,
    onDismiss: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSyncNow: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var urlInput by remember(currentGithubUrl) { mutableStateOf(currentGithubUrl) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "প্রোফাইল ও GitHub অটো-সিঙ্ক",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(text = email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "বর্তমান লোকাল প্রশ্নভাণ্ডার ভার্সন: v$syncedVersion (Offline Ready)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // Theme Mode Switcher
            Text("অ্যাপ থিম নির্বাচন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = currentThemeMode == ThemeMode.SYSTEM,
                    onClick = { onSelectTheme(ThemeMode.SYSTEM) },
                    label = { Text("সিস্টেম") }
                )
                FilterChip(
                    selected = currentThemeMode == ThemeMode.LIGHT,
                    onClick = { onSelectTheme(ThemeMode.LIGHT) },
                    label = { Text("লাইট") }
                )
                FilterChip(
                    selected = currentThemeMode == ThemeMode.DARK,
                    onClick = { onSelectTheme(ThemeMode.DARK) },
                    label = { Text("ডার্ক") }
                )
            }

            HorizontalDivider()

            // GitHub Auto-Sync Config
            Text("GitHub Raw JSON অটো-সিঙ্ক লিংক", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "ভবিষ্যতে আপনার GitHub রিপোজিটরিতে questions.json পুশ করলে অ্যাপ চালুর সাথে সাথেই নতুন প্রশ্ন স্বয়ংক্রিয়ভাবে সিঙ্ক হয়ে যাবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                label = { Text("Raw GitHub JSON URL") },
                placeholder = { Text("https://raw.githubusercontent.com/<user>/<repo>/main/docs/questions_sync_template.json") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_sync_url_input")
            )

            AnimatedVisibility(visible = syncState is SyncState.Success || syncState is SyncState.Error) {
                val isOk = syncState is SyncState.Success
                val msg = when (syncState) {
                    is SyncState.Success -> syncState.messageBn
                    is SyncState.Error -> syncState.messageBn
                    else -> ""
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isOk) EmeraldSuccess.copy(alpha = 0.16f) else CrimsonError.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOk) EmeraldSuccess else CrimsonError,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = { onSyncNow(urlInput) },
                enabled = syncState !is SyncState.Syncing,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sync_github_now_button")
            ) {
                Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (syncState is SyncState.Syncing) "সিঙ্ক হচ্ছে..." else "এখনই GitHub থেকে আপডেট করুন")
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(12.dp)
            ) {
                Text(
                    text = "GitHub JSON ফরম্যাট (docs/questions_sync_template.json):\n{\"version\": 2, \"questions\": [...], \"formulas\": [...]}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoCodeFamily)
                )
            }

            HorizontalDivider()

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Gmail অ্যাকাউন্ট থেকে লগআউট করুন")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
